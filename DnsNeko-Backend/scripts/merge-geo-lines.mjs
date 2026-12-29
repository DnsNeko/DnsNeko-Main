import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import { createRequire } from 'module'
import { continents, countrySubregionSupplement } from './geo-lines-supplement.mjs'
import { countryLabelOverrides, skipAutoSubdivision } from './country-overrides.mjs'

const require = createRequire(import.meta.url)
const i18nCountries = require('i18n-iso-countries')
i18nCountries.registerLocale(require('i18n-iso-countries/langs/zh.json'))
const iso3166 = require('iso-3166-2')

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const targetPath = path.join(__dirname, '../src/main/resources/powerdns-geo-lines.json')

const region = (cc, code, labelZh, labelEn, extraKeywords = []) => ({
  value: `region:${cc}-${code}`,
  labelZh,
  labelEn,
  keywords: [labelZh, labelEn, code, cc, ...extraKeywords]
})

const countryWide = (cc) => ({
  value: `country:${cc}`,
  labelZh: '全部地区',
  labelEn: 'All Regions',
  keywords: ['全部地区', 'All Regions', 'Nationwide', '全国', cc]
})

const buildCountryEntry = (code, existing) => {
  const override = countryLabelOverrides[code]
  const labelZh = override?.labelZh ?? i18nCountries.getName(code, 'zh') ?? code
  const labelEn = override?.labelEn ?? i18nCountries.getName(code, 'en') ?? code
  const keywords = override?.keywords ?? [code, labelZh, labelEn]

  const subregions = existing?.subregions?.length
    ? [...existing.subregions]
    : [countryWide(code)]

  if (!subregions.some(item => item.value === `country:${code}`)) {
    subregions.unshift(countryWide(code))
  }

  return {
    code,
    labelZh,
    labelEn,
    keywords: [...new Set(keywords)],
    subregions
  }
}

const mergeSubregionSupplement = (country) => {
  const supplement = countrySubregionSupplement[country.code]
  if (!supplement?.length) {
    return
  }
  const existing = new Set((country.subregions || []).map(item => item.value))
  for (const item of supplement) {
    if (!existing.has(item.value)) {
      country.subregions.push(item)
      existing.add(item.value)
    }
  }
}

const autoSubdivisionsFromIso3166 = (code) => {
  if (skipAutoSubdivision.has(code)) {
    return []
  }
  const country = iso3166.country(code)
  if (!country?.sub) {
    return []
  }
  return Object.entries(country.sub).map(([fullCode, info]) => {
    const subCode = fullCode.split('-').slice(1).join('-')
    const name = info.name
    return region(code, subCode, name, name)
  })
}

const mergeAutoSubdivisions = (country) => {
  if (countrySubregionSupplement[country.code]) {
    return
  }
  const autoItems = autoSubdivisionsFromIso3166(country.code)
  if (!autoItems.length) {
    return
  }
  const existing = new Set((country.subregions || []).map(item => item.value))
  for (const item of autoItems) {
    if (!existing.has(item.value)) {
      country.subregions.push(item)
      existing.add(item.value)
    }
  }
}

const sortSubregions = (country) => {
  country.subregions.sort((a, b) => {
    const aCountry = a.value.startsWith('country:')
    const bCountry = b.value.startsWith('country:')
    if (aCountry !== bCountry) {
      return aCountry ? -1 : 1
    }
    return a.labelZh.localeCompare(b.labelZh, 'zh-CN')
  })
}

const data = JSON.parse(fs.readFileSync(targetPath, 'utf8'))
const existingByCode = new Map((data.regions || []).map(item => [item.code, item]))
const allCodes = Object.keys(i18nCountries.getAlpha2Codes()).sort()

data.continents = continents
data.regions = allCodes.map(code => {
  const country = buildCountryEntry(code, existingByCode.get(code))
  mergeSubregionSupplement(country)
  mergeAutoSubdivisions(country)
  sortSubregions(country)
  return country
})

fs.writeFileSync(targetPath, `${JSON.stringify(data, null, 2)}\n`, 'utf8')

const regionCount = data.regions.reduce(
  (sum, c) => sum + (c.subregions?.filter(s => s.value.startsWith('region:')).length || 0),
  0
)
const countryOnlyCount = data.regions.filter(
  c => (c.subregions?.filter(s => s.value.startsWith('region:')).length || 0) === 0
).length

console.log(`Updated ${targetPath}`)
console.log(`Continents: ${data.continents.length}`)
console.log(`Countries: ${data.regions.length}`)
console.log(`Subregions: ${regionCount}`)
console.log(`Countries without subdivisions: ${countryOnlyCount}`)

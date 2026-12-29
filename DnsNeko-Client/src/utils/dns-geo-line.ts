import { ref } from 'vue'
import type { GeoLineApiScope, GeoLineCatalog, GeoLineOption, GeoRegionGroup } from '@/api/geo-line'
import { getGeoLineCatalog } from '@/api/geo-line'

interface GeoLineLabelMeta {
  option: GeoLineOption
  group?: GeoRegionGroup
}

const labelMetaMap = new Map<string, GeoLineLabelMeta>()
let labelMapCatalog: GeoLineCatalog | null = null
let labelMapPromise: Promise<GeoLineCatalog> | null = null

/** 线路标签映射是否已就绪，用于触发列表重新渲染 */
export const geoLineLabelReady = ref(false)

const flattenSubregions = (catalog: GeoLineCatalog) => {
  const items: Array<{ option: GeoLineOption; group?: GeoRegionGroup }> = []
  for (const category of catalog.categories) {
    for (const group of category.groups || []) {
      for (const option of group.subregions || []) {
        items.push({ option, group })
      }
    }
    for (const option of category.options || []) {
      items.push({ option })
    }
  }
  return items
}

export const isCountryWideGeoLine = (value?: string | null) =>
  typeof value === 'string' && value.startsWith('country:')

export const isContinentGeoLine = (value?: string | null) =>
  typeof value === 'string' && value.startsWith('continent:')

const CN_MUNICIPALITIES = new Set(['北京', '天津', '上海', '重庆'])
const CN_AUTONOMOUS_REGIONS: Record<string, string> = {
  内蒙古: '内蒙古自治区',
  广西: '广西壮族自治区',
  西藏: '西藏自治区',
  宁夏: '宁夏回族自治区',
  新疆: '新疆维吾尔自治区'
}

const hasChineseAdminSuffix = (label: string) =>
  /(省|市|自治区|特别行政区|区)$/.test(label)

/** 为中国大陆子级地区补全行政单位，英文与其它国家保持不变 */
export const formatChineseSubregionLabel = (
  label: string,
  groupCode?: string,
  value?: string
) => {
  if (!label || hasChineseAdminSuffix(label)) {
    return label
  }
  const isCnRegion = groupCode === 'CN' || (value?.startsWith('region:CN-') ?? false)
  if (!isCnRegion || label === '全部地区') {
    return label
  }
  if (CN_MUNICIPALITIES.has(label)) {
    return `${label}市`
  }
  const autonomous = CN_AUTONOMOUS_REGIONS[label]
  if (autonomous) {
    return autonomous
  }
  return `${label}省`
}

export const getGeoOptionDisplayLabel = (
  option: GeoLineOption,
  locale: string,
  group?: GeoRegionGroup
) => {
  if (locale.startsWith('zh')) {
    return formatChineseSubregionLabel(option.labelZh, group?.code, option.value)
  }
  return option.labelEn
}

const buildLabelMetaMap = (data: GeoLineCatalog) => {
  labelMetaMap.clear()
  labelMetaMap.set(data.defaultOption.value, { option: data.defaultOption })
  for (const { option, group } of flattenSubregions(data)) {
    labelMetaMap.set(option.value, { option, group })
  }
  labelMapCatalog = data
  geoLineLabelReady.value = true
}

export const ensureGeoLineLabelMap = async (catalog?: GeoLineCatalog, scope: GeoLineApiScope = 'user') => {
  if (catalog) {
    buildLabelMetaMap(catalog)
    return catalog
  }
  if (labelMapCatalog && labelMetaMap.size > 0) {
    geoLineLabelReady.value = true
    return labelMapCatalog
  }
  if (labelMapPromise) {
    return labelMapPromise
  }
  labelMapPromise = getGeoLineCatalog(false, scope).then((data) => {
    buildLabelMetaMap(data)
    return data
  }).finally(() => {
    labelMapPromise = null
  })
  return labelMapPromise
}

export const findGeoLineOption = (value: string) => labelMetaMap.get(value)?.option

export const getGeoLineFullLabel = (value: string, locale: string) => {
  if (!value || value === 'default') {
    const meta = labelMetaMap.get('default')
    if (!meta) {
      return value || 'default'
    }
    return locale.startsWith('zh') ? meta.option.labelZh : meta.option.labelEn
  }

  const meta = labelMetaMap.get(value)
  if (!meta) {
    return value
  }

  const isZh = locale.startsWith('zh')
  if (meta.group) {
    const groupLabel = isZh ? meta.group.labelZh : meta.group.labelEn
    const optionLabel = getGeoOptionDisplayLabel(meta.option, locale, meta.group)
    return `${groupLabel} / ${optionLabel}`
  }
  return getGeoOptionDisplayLabel(meta.option, locale)
}

export const getGeoLineShortLabel = (value: string, locale: string) => {
  if (!value || value === 'default') {
    return getGeoLineFullLabel(value || 'default', locale)
  }

  const meta = labelMetaMap.get(value)
  if (!meta) {
    return value
  }

  const isZh = locale.startsWith('zh')
  if (meta.group && isCountryWideGeoLine(value)) {
    return isZh ? meta.group.labelZh : meta.group.labelEn
  }
  return getGeoOptionDisplayLabel(meta.option, locale, meta.group)
}

/** @deprecated Use getGeoLineShortLabel or getGeoLineFullLabel explicitly */
export const getGeoLineLabel = getGeoLineShortLabel

export const shouldShowGeoLineTooltip = (value: string, locale = 'zh-CN') => {
  if (!value || value === 'default') {
    return false
  }
  const meta = labelMetaMap.get(value)
  if (!meta?.group) {
    return false
  }
  return getGeoLineShortLabel(value, locale) !== getGeoLineFullLabel(value, locale)
}

export const buildGeoLineSearchText = (
  option: GeoLineOption,
  group?: GeoRegionGroup,
  locale = 'zh-CN'
) => {
  const isZh = locale.startsWith('zh')
  const groupLabel = group ? (isZh ? group.labelZh : group.labelEn) : ''
  const displayZh = isZh ? formatChineseSubregionLabel(option.labelZh, group?.code, option.value) : ''
  return [
    option.value,
    option.labelZh,
    option.labelEn,
    displayZh,
    groupLabel,
    group?.code,
    ...(option.keywords || []),
    ...(group?.keywords || [])
  ].join(' ').toLowerCase()
}

export const flattenGeoLineOptions = (catalog: GeoLineCatalog, locale: string) => {
  const isZh = locale.startsWith('zh')
  const options: Array<{ label: string; value: string }> = [{
    label: isZh ? catalog.defaultOption.labelZh : catalog.defaultOption.labelEn,
    value: catalog.defaultOption.value
  }]
  for (const { option, group } of flattenSubregions(catalog)) {
    const shortLabel = group && isCountryWideGeoLine(option.value)
      ? (isZh ? group.labelZh : group.labelEn)
      : getGeoOptionDisplayLabel(option, locale, group)
    options.push({
      label: shortLabel,
      value: option.value
    })
  }
  return options
}

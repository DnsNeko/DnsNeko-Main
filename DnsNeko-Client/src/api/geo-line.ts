import request from './request'

export interface GeoLineOption {
  value: string
  labelZh: string
  labelEn: string
  category?: string
  keywords?: string[]
}

export interface GeoRegionGroup {
  code: string
  labelZh: string
  labelEn: string
  keywords?: string[]
  subregions: GeoLineOption[]
}

export interface GeoLineCategory {
  key: string
  labelZh: string
  labelEn: string
  options: GeoLineOption[]
  groups: GeoRegionGroup[]
}

export interface GeoLineCatalog {
  defaultOption: GeoLineOption
  categories: GeoLineCategory[]
}

export type GeoLineApiScope = 'user' | 'admin'

const catalogCache = new Map<GeoLineApiScope, GeoLineCatalog>()

const resolveGeoLineUrl = (scope: GeoLineApiScope) =>
  scope === 'admin' ? '/api/admin/dns/geo-lines' : '/api/dns/geo-lines'

export const getGeoLineCatalog = async (force = false, scope: GeoLineApiScope = 'user'): Promise<GeoLineCatalog> => {
  const cachedCatalog = catalogCache.get(scope)
  if (cachedCatalog && !force) {
    return cachedCatalog
  }
  const res = await request.get<any>(resolveGeoLineUrl(scope))
  const catalog = {
    defaultOption: res.defaultOption,
    categories: (res.categories || []).map((category: GeoLineCategory) => ({
      ...category,
      options: category.options || [],
      groups: category.groups || []
    }))
  }
  catalogCache.set(scope, catalog)
  return catalog
}

export const clearGeoLineCatalogCache = (scope?: GeoLineApiScope) => {
  if (scope) {
    catalogCache.delete(scope)
    return
  }
  catalogCache.clear()
}

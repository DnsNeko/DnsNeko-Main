import request from './request'
import type { GeoLineCatalog } from '@/api/geo-line'

export interface DnsApiStatus {
  systemEnabled: boolean
  userEnabled: boolean
  hasApiKey: boolean
  keyPrefix?: string
  plainApiKey?: string
  accountLimit: number
  ipLimit: number
  windowSeconds: number
  lastUsedAt?: string
  lastUsedIp?: string
}

export interface DnsApiDomainListItem {
  id: number
  domain: string
  domainType?: 'internal' | 'external'
  nsStatus?: number | null
  status: number
  expired?: boolean
  expireTime?: string
  recordCount: number
}

export interface DnsApiDomainListResult {
  domains: DnsApiDomainListItem[]
  total: number
  size: number
  current: number
  pages: number
}

export const getDnsApiStatus = () => {
  return request.get<DnsApiStatus>('/api/user/dns-api/status')
}

export const generateDnsApiKey = () => {
  return request.post<DnsApiStatus>('/api/user/dns-api/generate')
}

export const updateDnsApiEnabled = (enabled: boolean) => {
  return request.post<DnsApiStatus>('/api/user/dns-api/enabled', { enabled })
}

export const testDnsApiKey = (username: string, apiKey: string) => {
  return request.post<boolean>('/api/user/dns-api/test', { username, apiKey })
}

export const queryDnsApiDomains = (username: string, apiKey: string) => {
  return request.get<DnsApiDomainListResult>('/api/v1/dns/domains?page=1&size=20&domainType=all', {
    headers: {
      'X-DNSNEKO-USERNAME': username,
      'X-DNSNEKO-API-KEY': apiKey
    }
  })
}

export const queryDnsApiGeoLines = (username: string, apiKey: string) => {
  return request.get<GeoLineCatalog>('/api/v1/dns/geo-lines', {
    headers: {
      'X-DNSNEKO-USERNAME': username,
      'X-DNSNEKO-API-KEY': apiKey
    }
  })
}

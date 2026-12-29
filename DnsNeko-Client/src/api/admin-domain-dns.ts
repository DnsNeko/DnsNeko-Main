import request from './request'

export interface DnsRecord {
  id: string
  domainId: string
  name: string // Host record
  type: string // A, CNAME, TXT, etc.
  value: string
  line: string // Line
  ttl: number
  priority?: number
  remark?: string
  status: number // 1: Enable, 0: Disable
  updateTime: string
  recordSet?: boolean
  loadBalance?: string
  healthCheckEnabled?: boolean
  healthCheckPort?: number
}

export interface DnsListParams {
  domainId: string
  page: number
  size: number
  type?: string
  line?: string
  status?: number
  keyword?: string
  domainType?: 'internal' | 'external'
}

export interface DnsRecordData {
  domainId: string
  name: string
  type: string
  value: string
  line: string
  ttl: number
  priority?: number
  remark?: string
  recordMode?: number
  loadBalance?: string
  healthCheckEnabled?: number
  healthCheckPort?: number
}

type DomainType = 'internal' | 'external'

const withDomainType = (domainType?: DomainType) => ({
  domainType: domainType || 'internal'
})

/**
 * Get DNS record list (Admin)
 */
export const getDnsList = (params: DnsListParams) => {
  return request.get<any>('/api/admin/dns/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * Add DNS record (Admin)
 */
export const addDnsRecord = (data: DnsRecordData, domainType?: DomainType) => {
  return request.post('/api/admin/dns/add', data, { params: withDomainType(domainType) })
}

/**
 * Update DNS record (Admin)
 */
export const updateDnsRecord = (id: string, data: DnsRecordData, domainType?: DomainType) => {
  return request.put(`/api/admin/dns/update/${id}`, data, { params: withDomainType(domainType) })
}

/**
 * Update DNS record remark only (Admin)
 */
export const updateDnsRemark = (id: string, remark: string, domainType?: DomainType) => {
  return request.put(`/api/admin/dns/remark/${id}`, { remark }, { params: withDomainType(domainType) })
}

/**
 * Delete DNS record (Admin)
 */
export const deleteDnsRecord = (id: string, domainType?: DomainType) => {
  return request.delete(`/api/admin/dns/delete/${id}`, { params: withDomainType(domainType) })
}

/**
 * Set DNS record status (Admin)
 */
export const setDnsStatus = (id: string, status: number, domainType?: DomainType) => {
  return request.post(`/api/admin/dns/status/${id}`, { status }, { params: withDomainType(domainType) })
}

/**
 * Batch set DNS record status (Admin)
 */
export const batchSetDnsStatus = (domainId: string, ids: Array<string | number>, status: number, domainType?: DomainType) => {
  return request.post('/api/admin/dns/batch/status', { domainId, ids, status }, { params: withDomainType(domainType) })
}

/**
 * Batch update TTL (Admin)
 */
export const batchUpdateDnsTtl = (domainId: string, ids: Array<string | number>, ttl: number, domainType?: DomainType) => {
  return request.post('/api/admin/dns/batch/ttl', { domainId, ids, ttl }, { params: withDomainType(domainType) })
}

/**
 * Batch update line (Admin)
 */
export const batchUpdateDnsLine = (domainId: string, ids: Array<string | number>, line: string, domainType?: DomainType) => {
  return request.post('/api/admin/dns/batch/line', { domainId, ids, line }, { params: withDomainType(domainType) })
}

/**
 * Batch delete DNS records (Admin)
 */
export const batchDeleteDnsRecords = (domainId: string, ids: Array<string | number>, domainType?: DomainType) => {
  return request.post('/api/admin/dns/batch/delete', { domainId, ids }, { params: withDomainType(domainType) })
}

export interface DsNsCheckResult {
  hasNs: boolean
  nsCount: number
}

export const checkDsNsDelegation = (domainId: string, hostRecord: string, domainType?: DomainType) => {
  return request.get<DsNsCheckResult>('/api/admin/dns/ds-ns-check', {
    params: { domainId, hostRecord, domainType: domainType || 'internal' }
  })
}

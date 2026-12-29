import request from './request'

export interface DnsRecord {
  id: string
  domainId: string
  name: string // 主机记录
  type: string // A, CNAME, TXT, etc.
  value: string
  line: string // 线路
  ttl: number
  priority?: number
  remark?: string
  status: number // 1: 启用, 0: 暂停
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
  domainType?: string
}

export interface DnsListResponse {
  total: number
  list: DnsRecord[]
}

export interface DnsRecordData {
  domainId: string
  domainType?: string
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

/**
 * 获取DNS记录列表
 */
export const getDnsList = (params: DnsListParams) => {
  return request.get<any>('/api/dns/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 添加DNS记录
 */
export const addDnsRecord = (data: DnsRecordData) => {
  return request.post('/api/dns/add', data)
}

/**
 * 修改DNS记录
 */
export const updateDnsRecord = (id: string, data: DnsRecordData) => {
  return request.put(`/api/dns/update/${id}`, data)
}

/**
 * 仅更新DNS记录备注
 */
export const updateDnsRemark = (id: string, remark: string, domainType?: string) => {
  return request.put(`/api/dns/remark/${id}`, { remark }, { params: domainType ? { domainType } : undefined })
}

/**
 * 删除DNS记录
 */
export const deleteDnsRecord = (id: string, domainType?: string) => {
  return request.delete(`/api/dns/delete/${id}`, { params: domainType ? { domainType } : undefined })
}

/**
 * 设置DNS记录状态
 */
export const setDnsStatus = (id: string, status: number, domainType?: string) => {
  return request.post(`/api/dns/status/${id}`, { status }, { params: domainType ? { domainType } : undefined })
}

/**
 * 批量设置DNS记录状态
 */
export const batchSetDnsStatus = (domainId: string, ids: Array<string | number>, status: number, domainType?: string) => {
  return request.post('/api/dns/batch/status', { domainId, ids, status, domainType })
}

export const batchUpdateDnsTtl = (domainId: string, ids: Array<string | number>, ttl: number, domainType?: string) => {
  return request.post('/api/dns/batch/ttl', { domainId, ids, ttl, domainType })
}

export const batchUpdateDnsLine = (domainId: string, ids: Array<string | number>, line: string, domainType?: string) => {
  return request.post('/api/dns/batch/line', { domainId, ids, line, domainType })
}

export const batchDeleteDnsRecords = (domainId: string, ids: Array<string | number>, domainType?: string) => {
  return request.post('/api/dns/batch/delete', { domainId, ids, domainType })
}

export interface DsNsCheckResult {
  hasNs: boolean
  nsCount: number
}

export const checkDsNsDelegation = (domainId: string, hostRecord: string, domainType?: string) => {
  return request.get<DsNsCheckResult>('/api/dns/ds-ns-check', {
    params: { domainId, hostRecord, domainType: domainType || 'internal' }
  })
}

import request from './request'

export interface ExternalDomainPreview {
  domain: string
  verifyHost: string
  verifyValue: string
  expectedNs: string[]
  requiresParentNs: boolean
  verifyCooldownSeconds?: number
}

export interface ExternalDomainDetail {
  id: string
  domain: string
  status: number
  nsStatus: number
  nsStatusText: string
  userRemark?: string
  notice?: string
  createTime: string
  expectedNs: string[]
  nsRefreshCooldownSeconds?: number
  dnssecEnabled?: number
}

export interface ExternalDomainDnssecInfo {
  enabled: boolean
  dsRecords: string[]
}

export const getExternalDomainRecoveryPreview = (domain: string) => {
  return request.get<ExternalDomainPreview>('/api/external-domain/recovery-preview', { params: { domain } })
}

export const addExternalDomain = (domain: string) => {
  return request.post('/api/external-domain/add', { domain })
}

export const recoverExternalDomain = (domain: string) => {
  return request.post('/api/external-domain/recover', { domain })
}

export const verifyExternalDomainRecovery = (domain: string) => {
  return request.post('/api/external-domain/verify-recovery', { domain })
}

export const getExternalDomainDetail = (id: string) => {
  return request.get<ExternalDomainDetail>(`/api/external-domain/detail/${id}`)
}

export const refreshExternalDomainNs = (id: string) => {
  return request.post(`/api/external-domain/refresh-ns/${id}`)
}

export const deleteExternalDomain = (id: string, confirmDomain: string) => {
  return request.post(`/api/external-domain/delete/${id}`, { confirmDomain })
}

export const updateExternalDomainRemark = (id: string, userRemark: string) => {
  return request.post(`/api/domain/remark/${id}`, { userRemark }, { params: { domainType: 'external' } })
}

export const getExternalDomainDnssec = (id: string) => {
  return request.get<ExternalDomainDnssecInfo>(`/api/external-domain/dnssec/${id}`)
}

export const toggleExternalDomainDnssec = (id: string, enabled: boolean) => {
  return request.post<ExternalDomainDnssecInfo>(`/api/external-domain/dnssec/${id}`, { enabled })
}

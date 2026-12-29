import request from './request'

export interface AdminExternalDomain {
  id: string
  userId: string
  username?: string
  email?: string
  domain: string
  status: number
  nsStatus: number
  notice?: string
  userRemark?: string
  createdAt: string
  recordCount?: number
}

export interface AdminExternalDomainDetail {
  id: string
  domain: string
  fullDomain: string
  status: number
  nsStatus: number
  notice?: string
  dnsProvider?: string
  providerMinTtl?: number
  providerMaxTtl?: number
  providerDefaultTtl?: number
  providerMaxLoadBalance?: number
  providerMaxSubdomainLevel?: number
  createdAt?: string
}

export const getAdminExternalDomainDetail = (id: string) => {
  return request.get<AdminExternalDomainDetail>(`/api/admin/external-domain/detail/${id}`)
}

export const getAdminExternalDomainList = (params: {
  page: number
  size: number
  keyword?: string
  status?: number
}) => {
  return request.get<any>('/api/admin/external-domain/list', { params }).then(res => ({
    total: res.total,
    list: res.records
  }))
}

export const updateAdminExternalDomainStatus = (id: string, data: { status: number; notice?: string }) => {
  return request.post(`/api/admin/external-domain/status/${id}`, data)
}

export const refreshAdminExternalDomainNs = (id: string) => {
  return request.post(`/api/admin/external-domain/refresh-ns/${id}`)
}

export const deleteAdminExternalDomain = (id: string) => {
  return request.delete(`/api/admin/external-domain/delete/${id}`)
}

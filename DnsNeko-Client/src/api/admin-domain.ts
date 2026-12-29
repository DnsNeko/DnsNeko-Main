import request from './request'

export interface DomainAudit {
  id: string
  userId: string
  username: string
  email: string
  /** 申请用户的管理员备注 */
  adminNote?: string
  domain: string
  applyReason: string
  registerTime: string
  status: number // 0: 审核中, 1: 已注册(通过), 2: 拒绝
  registerTier?: number
}

export interface AdminSubdomain {
  id: string
  userId: string
  username: string
  email: string
  fullDomain: string
  rootDomain: string
  status: number // 0: 审核中, 1: 正常, 2: 禁止操作, 3: 冻结, 4: 封禁, 6: 已注销
  applyReason?: string // 申请理由（仅管理员可见）
  notice?: string
  registerTime: string
  expireTime?: string
  expired?: boolean
  expiredNotice?: string
  rootStatus?: number
  rootNotice?: string
  allowOperation?: number
  allowRegister?: number
  allowTransfer?: number
  recordCount?: number
  registerTier?: number
}

export interface AuditListParams {
  page: number
  size: number
  keyword?: string
}

export interface SubdomainListParams {
  page: number
  size: number
  keyword?: string
  status?: number
  remainingDaysMin?: number
  remainingDaysMax?: number
}

export interface AuditListResponse {
  total: number
  records: DomainAudit[]
}

export interface SubdomainListResponse {
  total: number
  records: AdminSubdomain[]
}

export interface AuditActionData {
  status: number // 1: 通过, 2: 拒绝
  rejectReason?: string
  adminNote?: string
}

export interface DomainStatusData {
  status: number
  notice?: string
}

export interface DomainRenewData {
  years: number
}

/**
 * 获取待审核域名列表
 */
export const getPendingAudits = (params: AuditListParams) => {
  return request.get<any>('/api/admin/domain/audit/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 审核域名
 */
export const auditDomain = (id: string, data: AuditActionData) => {
  return request.post(`/api/admin/domain/audit/${id}`, data)
}

/**
 * 获取子域名列表
 */
export const getSubdomainList = (params: SubdomainListParams) => {
  return request.get<any>('/api/admin/domain/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * Update Subdomain Status
 */
export const updateSubdomainStatus = (id: string, data: DomainStatusData) => {
  return request.post(`/api/admin/domain/status/${id}`, data)
}

export const renewSubdomain = (id: string, data: DomainRenewData) => {
  return request.post(`/api/admin/domain/renew/${id}`, data)
}

export interface AdminAddDomainData {
  rootDomainId: number
  prefix: string
  uid: string
  durationYears: number
}

/**
 * 检查域名是否被注册
 */
export const checkDomainRegistered = (rootDomainId: number, prefix: string) => {
  return request.get<boolean>('/api/admin/domain/check', { params: { rootDomainId, prefix } })
}

/**
 * 后台手动添加域名
 */
export const adminAddDomain = (data: AdminAddDomainData) => {
  return request.post('/api/admin/domain/add', data)
}

/**
 * Get Subdomain Detail (Admin)
 */
export const getSubdomainDetail = (id: string) => {
  return request.get<any>(`/api/admin/domain/${id}`)
}

export interface AdminSubdomainTransferPreview {
  subdomainId: string
  fullDomain: string
  status: number
  recordCount?: number
  registerTime?: string
  expireTime?: string
  fromUserId: string
  fromUid: string
  fromUsername: string
  toUserId: string
  toUid: string
  toUsername: string
}

export interface AdminSubdomainTransferExecuteData {
  subdomainId: string
  targetUid: string
  notifyUsers?: boolean
}

export interface AdminSubdomainTransferData {
  subdomainId: string
  targetUid: string
}

/**
 * 后台预览子域名转移
 */
export const previewSubdomainTransfer = (data: AdminSubdomainTransferData) => {
  return request.post<AdminSubdomainTransferPreview>('/api/admin/domain/transfer/preview', data)
}

/**
 * 后台执行子域名转移
 */
export const executeSubdomainTransfer = (data: AdminSubdomainTransferExecuteData) => {
  return request.post('/api/admin/domain/transfer/execute', data)
}


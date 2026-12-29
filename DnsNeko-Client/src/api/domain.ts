import request from './request'

export interface Domain {
  id: string
  domain: string
  rootDomain: string
  status: number // 0: 审核中, 1: 已注册, 2: 禁止操作, 3: 冻结, 4: 封禁, 6: 已注销
  createTime: string
  expireTime?: string
  expired?: boolean
  expiredNotice?: string
  applyReason?: string // 申请理由（仅管理员可见）
  userRemark?: string // 用户备注（用户可见可编辑）
  notice?: string
  rootStatus?: number
  rootNotice?: string
  rootIntroduction?: string // 根域名介绍
  allowOperation?: number
  dnsProvider?: string
  providerPlanCode?: string
  providerPlanName?: string
  providerMinTtl?: number
  providerMaxTtl?: number
  providerMaxLoadBalance?: number
  providerMaxSubdomainLevel?: number
  providerDefaultTtl?: number
  providerCapabilitySnapshot?: string
  registerDuration?: number
  renewDays?: number
  recordCount?: number
  domainType?: 'internal' | 'external'
  nsStatus?: number
  registerTier?: number
}

export interface DomainListParams {
  page: number
  size: number
  keyword?: string
  status?: number
  scope?: 'all' | 'internal' | 'external'
}

export interface DomainListResponse {
  total: number
  records: Domain[] // MyBatis Plus IPage uses 'records'
}

export interface DomainApplyData {
  prefix: string
  rootDomainId: string
  remark?: string
}

export interface RootDomainOption {
  id: string
  domain: string
  introduction?: string
  allowRegister?: number
  registerDuration?: number
  renewDays?: number
  registerTier?: number
}

export interface DomainRenewData {
  years: number
}

export interface DomainAvailabilityResult {
  rootDomainId: string
  rootDomain: string
  fullDomain: string
  available: boolean
  reason: string
  allowRegister?: number
  /** 注册层级：0-免费, 1-高级 */
  registerTier?: number
  registerDuration?: number
  renewDays?: number
}

export interface DomainAvailabilitySearchResponse {
  prefix: string
  results: DomainAvailabilityResult[]
}

export interface TransferableDomainOption {
  id: string
  domain: string
  status: number
  disabled?: boolean
  disabledReason?: string
}

export interface DomainTransferTarget {
  userId: string
  username: string
  email: string
  maskedEmail: string
  avatar?: string
}

export interface DomainTransferCreateData {
  domainIds: string[]
  targetKeyword: string
  emailCode: string
}

export interface DomainTransferListItem {
  id: string
  status: number
  statusText: string
  domainCount: number
  domains: string[]
  counterpartUsername: string
  counterpartAvatar?: string
  counterpartMaskedEmail?: string
  createTime: string
  expireAt?: string
  handledAt?: string
}

export interface DomainTransferDetail {
  id: string
  status: number
  statusText: string
  domainCount: number
  targetKeyword?: string
  handleReason?: string
  fromUserId: string
  fromUsername: string
  fromAvatar?: string
  toUserId: string
  toUsername: string
  toAvatar?: string
  toMaskedEmail?: string
  createTime: string
  expireAt?: string
  handledAt?: string
  cancelledAt?: string
  remainingDays?: number
  canCancel?: boolean
  canAccept?: boolean
  canReject?: boolean
  domains: string[]
  domainDetails?: Array<{
    id: string
    domain: string
    registerTime?: string
    expireTime?: string
    recordCount?: number
  }>
}

/**
 * 获取域名列表
 */
export const getDomainList = (params: DomainListParams) => {
  return request.get<any>('/api/domain/list', { params }).then(res => {
    // Adapter for MyBatis Plus IPage structure if needed, or if backend returns specific structure
    // Our Result<T> wrapper returns T data. T is IPage<DomainVO>.
    // IPage JSON structure usually has 'records', 'total', 'size', 'current', etc.
    // Let's assume the standard IPage structure
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 检查域名是否可用
 */
export const checkDomain = (data: DomainApplyData) => {
  return request.post('/api/domain/check', data)
}

/**
 * 申请域名
 */
export const applyDomain = (data: DomainApplyData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/domain/apply', data, config)
}
/**
 * 续期域名
 */
export const renewDomain = (id: string, data?: DomainRenewData) => {
  return request.post(`/api/domain/renew/${id}`, data)
}

/**
 * 获取可用根域名列表
 * @param registerTier 0-免费, 1-高级
 */
export const getRootDomains = (registerTier?: number) => {
  return request.get<any[]>('/api/domain/roots', {
    params: registerTier === undefined ? undefined : { registerTier }
  })
}

export const searchDomainAvailability = (prefix: string, language?: string) => {
  return request.post<DomainAvailabilitySearchResponse>('/api/public/domain/search', { prefix, language })
}

/**
 * 获取域名详情
 */
export const getDomainDetail = (id: string, domainType?: string) => {
  return request.get<Domain>(`/api/domain/detail/${id}`, {
    params: domainType ? { domainType } : undefined
  })
}

/**
 * 更新域名备注
 */
export const updateDomainRemark = (id: string, userRemark: string) => {
  return request.post(`/api/domain/remark/${id}`, { userRemark })
}

export const getTransferableDomains = () => {
  return request.get<TransferableDomainOption[]>('/api/domain/transfer/domains')
}

export const findTransferTarget = (keyword: string) => {
  return request.post<DomainTransferTarget>('/api/domain/transfer/target', { keyword })
}

export const sendDomainTransferCode = () => {
  return request.post('/api/domain/transfer/code')
}

export const createDomainTransfer = (data: DomainTransferCreateData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post<string>('/api/domain/transfer/create', data, config)
}

export const getTransferOutList = (params: DomainListParams) => {
  return request.get<any>('/api/domain/transfer/out/list', { params }).then(res => ({
    total: res.total,
    list: res.records
  }))
}

export const getTransferInList = (params: DomainListParams) => {
  return request.get<any>('/api/domain/transfer/in/list', { params }).then(res => ({
    total: res.total,
    list: res.records
  }))
}

export const getTransferOutDetail = (id: string) => {
  return request.get<DomainTransferDetail>(`/api/domain/transfer/out/${id}`)
}

export const getTransferInDetail = (id: string) => {
  return request.get<DomainTransferDetail>(`/api/domain/transfer/in/${id}`)
}

export const cancelTransferOut = (id: string, reason?: string) => {
  return request.post(`/api/domain/transfer/out/${id}/cancel`, { reason })
}

export const rejectTransferIn = (id: string, reason?: string) => {
  return request.post(`/api/domain/transfer/in/${id}/reject`, { reason })
}

export const acceptTransferIn = (id: string) => {
  return request.post(`/api/domain/transfer/in/${id}/accept`)
}

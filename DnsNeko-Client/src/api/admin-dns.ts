import request from './request'

// --- DNS Provider Account ---

export interface DnsProviderAccount {
  id?: string
  name: string
  provider: string // 'aliyun' | 'tencentcloud'
  accessKey: string
  secretKey: string
  remark?: string
  domainCount?: number
  rootDomainCount?: number
  status?: number // 0: Normal, 1: Error
  createTime?: string
}

export interface DnsProviderAccountPage {
  records: DnsProviderAccount[]
  total: number
  size: number
  current: number
}

export const getDnsAccounts = (params: { page: number; size: number }) => {
  return request.get<DnsProviderAccountPage>('/api/admin/dns-account/list', { params })
}

export const getAllDnsAccounts = () => {
  return request.get<DnsProviderAccount[]>('/api/admin/dns-account/all')
}

export const saveDnsAccount = (data: DnsProviderAccount) => {
  return request.post('/api/admin/dns-account/save', data)
}

export const updateDnsAccount = (data: DnsProviderAccount) => {
  return request.post('/api/admin/dns-account/update', data)
}

export const deleteDnsAccount = (id: string) => {
  return request.delete(`/api/admin/dns-account/${id}`)
}

export const syncDnsAccount = (id: string) => {
  return request.post(`/api/admin/dns-account/sync/${id}`)
}

export const getProviderDomains = (id: string, params: { page: number; size: number }) => {
  return request.get<any>(`/api/admin/dns-account/${id}/domains`, { params })
}

export interface ProviderDomainOption {
  domainName: string
  domainId?: string | number
  grade?: string
  gradeTitle?: string
  defaultTtl?: number
}

// --- Root Domain ---

export interface RootDomain {
  id?: string
  domain: string
  accountId: string
  type: number // 1: Public, 2: Private
  status: number // 0: Enable, 1: Disable
  isHidden: number // 0: Visible, 1: Hidden
  allowRegister: number // 0: Disable, 1: Enable
  allowOperation: number // 0: Disable, 1: Enable
  allowTransfer: number // 0: Disable, 1: Enable
  allowSelfServiceVerification?: number // 0: Disable, 1: Enable
  introduction?: string // 域名介绍（前台域名申请页面显示）
  remark?: string
  notice?: string // DNS管理页面公告
  dnsProvider?: string
  providerPlanCode?: string
  providerPlanName?: string
  providerMinTtl?: number
  providerMaxTtl?: number
  providerMaxLoadBalance?: number
  providerMaxSubdomainLevel?: number
  providerDefaultTtl?: number
  providerCapabilitySnapshot?: string
  transferStatus?: number
  transferSnapshot?: string
  registerDuration?: number
  renewDays?: number
  registerTier?: number
  nsServers?: string
  createTime?: string
  subdomainCount?: number
  accountName?: string // Optional, for display if joined
}

export interface RootDomainPage {
  records: RootDomain[]
  total: number
  size: number
  current: number
}

export interface AdminRootDomainTransferFailure {
  recordId?: string
  fullDomain?: string
  rr?: string
  type?: string
  line?: string
  value?: string
  reason?: string
}

export interface AdminRootDomainTransferInfo {
  step: number
  rootDomainId: string | number
  rootDomain: string
  sourceAccountId?: string | number
  sourceAccountName?: string
  targetAccountId?: string | number
  targetAccountName?: string
  targetAccountRootDomainCount?: number
  targetDomainExists?: boolean
  targetDomainCreated?: boolean
  subdomainCount?: number
  dnsRecordCount?: number
  successCount?: number
  failedCount?: number
  transferStatus?: number
  prompt?: string
  availableActions?: string[]
  failures?: AdminRootDomainTransferFailure[]
}

export const getRootDomains = (params: { page: number; size: number; keyword?: string }) => {
  return request.get<RootDomainPage>('/api/admin/root-domain/list', { params })
}

export const saveRootDomain = (data: RootDomain) => {
  return request.post('/api/admin/root-domain/save', data)
}

export const deleteRootDomain = (id: string) => {
  return request.delete(`/api/admin/root-domain/${id}`)
}

export const previewRootDomainTransfer = (data: { rootDomainId: string; targetAccountId: string }) => {
  return request.post<AdminRootDomainTransferInfo>('/api/admin/root-domain/transfer/preview', data)
}

export const executeRootDomainTransfer = (data: { rootDomainId: string; targetAccountId: string }) => {
  return request.post<AdminRootDomainTransferInfo>('/api/admin/root-domain/transfer/execute', data, { timeout: 120000 })
}

export const finalizeRootDomainTransfer = (data: { rootDomainId: string; action: string }) => {
  return request.post<AdminRootDomainTransferInfo>('/api/admin/root-domain/transfer/finalize', data, { timeout: 120000 })
}

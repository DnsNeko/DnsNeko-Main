import request from './request'

/** GitHub OAuth 账号绑定（高级域名验证） */
export interface AdminGithubBinding {
  bound: boolean
  valid: boolean
  githubId?: string
  githubLogin?: string
  githubName?: string
  githubEmail?: string
  githubAvatarUrl?: string
  githubProfileUrl?: string
  githubBio?: string
  githubCompany?: string
  githubLocation?: string
  githubBlog?: string
  githubType?: string
  githubPublicRepos?: number
  githubFollowers?: number
  githubFollowing?: number
  githubCreatedAt?: string
  boundAt?: string
}

export interface AdminUser {
  id: string
  uid: string
  username: string
  email: string
  status: number // 0: 正常, 1: 冻结, 2: 封禁
  banReason?: string
  registerTime: string
  registerIp?: string
  lastLoginTime?: string
  lastLoginIp?: string
  lastLoginLocation?: string
  domainLimit?: number
  domainCount?: number
  dnsRecordCount?: number
  ticketCount?: number
  openTicketCount?: number
  registeredDays?: number
  lastEmailChangeTime?: string
  nextEmailChangeTime?: string
  avatar?: string
  realName?: string
  phone?: string
  country?: string
  occupation?: string
  githubUsername?: string
  socialUrl?: string
  mailPushPreference?: number
  otherInfo?: string
  twoFactorEnabled?: number
  restrictRegisterDomain?: number
  restrictTransferDomain?: number
  restrictSubmitTicket?: number
  restrictModifyDns?: number
  restrictAddDeleteDns?: number
  restrictModifyProfile?: number
  adminNote?: string
  githubBinding?: AdminGithubBinding
}

export interface UserListParams {
  page: number
  size: number
  keyword?: string
  status?: number
  restrictions?: string[]
}

export interface UserListResponse {
  total: number
  records: AdminUser[]
}

export interface UserStatusData {
  status: number
  banReason?: string
  domainLimit?: number
  restrictRegisterDomain?: number
  restrictTransferDomain?: number
  restrictSubmitTicket?: number
  restrictDnsOperation?: number
  restrictModifyProfile?: number
  adminNote?: string
}

export interface UserRestrictionData {
  restrictRegisterDomain: number
  restrictTransferDomain: number
  restrictSubmitTicket: number
  restrictDnsOperation?: number
  restrictModifyDns: number
  restrictAddDeleteDns: number
  restrictModifyProfile: number
  adminNote?: string
}

/**
 * 获取用户列表
 */
export const getUserList = (params: UserListParams) => {
  return request.get<any>('/api/admin/user/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 更新用户状态
 */
export const updateUserStatus = (id: string, data: UserStatusData) => {
  return request.post(`/api/admin/user/status/${id}`, data)
}

/**
 * 获取用户限制
 */
export const getUserRestriction = (id: string) => {
  return request.get<UserRestrictionData>(`/api/admin/user/restriction/${id}`)
}

/**
 * 更新用户限制
 */
export const updateUserRestriction = (id: string, data: UserRestrictionData) => {
  return request.post(`/api/admin/user/restriction/${id}`, data)
}

/**
 * 获取用户详情
 */
export const getUserDetail = (id: string) => {
  return request.get<AdminUser>(`/api/admin/user/detail/${id}`)
}

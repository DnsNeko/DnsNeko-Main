import request from './request'

export interface DashboardMessage {
  id: string
  title: string
  type?: string
  time: string
  read: boolean
}

export interface DashboardDomain {
  id: string
  domain: string
  time: string
  expireTime?: string
  /** 注册层级：0-免费, 1-高级 */
  registerTier?: number
}

export interface UserDashboardVO {
  domainCount: number
  dnsRecordCount: number
  unreadMessageCount: number
  pendingTicketCount: number
  pendingTransferInCount: number
  pendingReplyTicketCount: number
  recentMessages: DashboardMessage[]
  recentDomains: DashboardDomain[]
  announcements: DashboardMessage[]
}

export interface DnsAnalyticsDomain {
  id: string
  domain: string
  supported: boolean
}

export interface DnsAnalyticsPoint {
  date: string
  value: number
}

export interface DnsAnalyticsVO {
  subdomainId: string
  domain: string
  startDate: string
  endDate: string
  total: number
  points: DnsAnalyticsPoint[]
}

/**
 * 获取用户仪表盘数据 */
export const getDashboardStats = () => {
  return request.get<UserDashboardVO>('/api/user/dashboard/stats')
}

export const getDashboardDnsAnalyticsDomains = () => {
  return request.get<DnsAnalyticsDomain[]>('/api/user/dashboard/dns-analytics/domains')
}

export const getDashboardDnsAnalytics = (subdomainId: string, days: number) => {
  return request.get<DnsAnalyticsVO>(`/api/user/dashboard/dns-analytics/${subdomainId}`, { params: { days } })
}

import request from './request'

export interface AdminDashboardStats {
  totalUsers: number
  normalUsers: number
  abnormalUsers: number
  totalSubdomains: number
  normalSubdomains: number
  abnormalSubdomains: number
  totalDnsRecords: number
  totalRootDomains: number
  pendingTickets: number
  pendingAudits: number
}

export interface DashboardNsHubPoint {
  id: string
  hostname: string
  name: string
  country: string
  province: string
  city: string
  isp: string
  lon: number
  lat: number
  rootDomains: string[]
}

export interface DashboardGeoPoint {
  id: string
  name: string
  country: string
  province: string
  city: string
  isp: string
  lon: number
  lat: number
  ipCount: number
  domainCount: number
  domainSamples: string[]
  websiteRecordCount: number
  mailRecordCount: number
  txtRecordCount: number
  nsRecordCount: number
  otherRecordCount: number
}

export interface AdminDashboardOverview extends AdminDashboardStats {
  totalGeoPoints: number
  resolvedIpCount: number
  totalIspCount: number
  totalMappedDomains: number
  lastUpdatedAt: string | null
  nextUpdatedAt: string | null
  latestTaskStatus: number | null
  latestTaskMessage: string | null
  latestProgressPercent: number
  geoPoints: DashboardGeoPoint[]
  nsHubPoints: DashboardNsHubPoint[]
  logs: string[]
}

export interface StatisticsNameValueItem {
  name: string
  value: number
}

export interface StatisticsTrendItem {
  date: string
  value: number
}

export interface AdminStatisticsOverview {
  totalUsers: number
  twoFactorEnabledUsers: number
  restrictedUsers: number
  totalSubdomains: number
  expiringSoonSubdomains: number
  totalDnsRecords: number
  enabledDnsRecords: number
  totalRootDomains: number
  enabledRootDomains: number
  totalTickets: number
  urgentTickets: number
  totalMessages: number
  publishedMessages: number
  totalContentReviewTasks: number
  pendingContentReviewTasks: number
  totalContentScanRecords: number
  unhandledRiskScans: number
  totalAbuseReports: number
  totalTransfers: number
  activeTransfers: number
  totalLoginLogs: number
  failedLoginCount: number
  unreadUserMessages: number
}

export interface AdminStatistics {
  overview: AdminStatisticsOverview
  userStatusDistribution: StatisticsNameValueItem[]
  userRestrictionDistribution: StatisticsNameValueItem[]
  subdomainStatusDistribution: StatisticsNameValueItem[]
  rootDomainProviderDistribution: StatisticsNameValueItem[]
  rootDomainTypeDistribution: StatisticsNameValueItem[]
  dnsRecordTypeDistribution: StatisticsNameValueItem[]
  dnsRecordSyncDistribution: StatisticsNameValueItem[]
  ticketStatusDistribution: StatisticsNameValueItem[]
  ticketPriorityDistribution: StatisticsNameValueItem[]
  messageTypeDistribution: StatisticsNameValueItem[]
  contentReviewTaskStatusDistribution: StatisticsNameValueItem[]
  contentScanResultDistribution: StatisticsNameValueItem[]
  domainTransferStatusDistribution: StatisticsNameValueItem[]
  loginResultDistribution: StatisticsNameValueItem[]
  userRegistrationTrend: StatisticsTrendItem[]
  subdomainCreationTrend: StatisticsTrendItem[]
  ticketCreationTrend: StatisticsTrendItem[]
  contentScanTrend: StatisticsTrendItem[]
}

/**
 * 获取后台仪表盘统计数据
 */
export const getAdminDashboardStats = () => {
  return request.get<AdminDashboardStats>('/api/admin/dashboard/stats')
}

export const getAdminDashboardOverview = () => {
  return request.get<AdminDashboardOverview>('/api/admin/dashboard/overview')
}

export const getAdminStatistics = () => {
  return request.get<AdminStatistics>('/api/admin/dashboard/statistics')
}

export const triggerAdminDashboardGeoRefresh = () => {
  return request.post<{ taskId: number }>('/api/admin/dashboard/geo/refresh')
}

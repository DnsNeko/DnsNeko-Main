import request from './request'

export interface ContentReviewTaskItem {
  id: number
  subdomainId: number
  fullDomain: string
  nsTask?: boolean
  targetPrefixes?: string
  currentUrl?: string
  taskStatus: number
  scannedPages: number
  scannedBytes: number
  queuedAt?: string
  nextScanAt?: string
  startedAt?: string
  finishedAt?: string
  lastError?: string
  elapsedSeconds?: number
}

export interface ContentReviewStatisticItem {
  date: string
  domainCount: number
  pageCount: number
  passCount: number
  errorCount: number
  suspiciousCount: number
  violationCount: number
  trafficBytes: number
}

export interface ContentReviewStatus {
  scannerEnabled: number
  runtimeStatus: number
  runningTaskCount: number
  pendingTaskCount: number
  progressPercent: number
  estimatedRemainingSeconds: number
  currentDomain?: string
  currentUrl?: string
  recentScannedDomainCount: number
  recentScannedPageCount: number
  recentPassCount: number
  recentErrorCount: number
  recentSuspiciousCount: number
  recentViolationCount: number
  recentTrafficBytes: number
  statistics: ContentReviewStatisticItem[]
  tasks: ContentReviewTaskItem[]
}

export interface ContentScanHit {
  id: number
  keyword: string
  snippetContent?: string
  extendedContent?: string
  hitCount: number
}

export interface ContentScanRecord {
  id: number
  subdomainId: number
  userId: number
  username?: string
  fullDomain: string
  scanUrl: string
  httpStatus?: number
  scanResult: number
  keywordHitCount: number
  pageCount: number
  trafficBytes: number
  pageTitle?: string
  plainTextContent?: string
  errorMessage?: string
  handled: number
  handledAt?: string
  scanTime: string
  hits: ContentScanHit[]
}

export interface ContentScanRecordPage {
  total: number
  records: ContentScanRecord[]
}

export interface ContentReviewSettingsPayload {
  scanTimeoutSeconds: number
  passRecordRetentionPerSubdomain: number
  scanMode: number
  nsScanMode: number
  nsCrtRequestMode: number
  subdomainPrefixes: string[]
  operationDelaySeconds: number
  nsOperationDelayMinutes: number
  nsDelayedRescanEnabled: number
  regularDelayedRescanEnabled: number
  nsCrtProxyEnabled: number
  nsCrtRetryCount: number
  nsCrtMaxDomainCount: number
  minTaskCount: number
  minTaskIntervalSeconds: number
  autoScanPaths: string[]
  suspiciousKeywordThreshold: number
  violationKeywordThreshold: number
  violationAction: number
  redirectFollowEnabled: number
  urlFollowEnabled: number
  maxUrlFollowCount: number
  redirectMaxCount: number
  proxyEnabled: number
  proxyProvider: string
  proxyHost: string
  proxyPort: number
  proxyUsername: string
  proxyPassword: string
  keywordsText: string
  domainWhitelistText: string
  proxyTestUrl?: string
  crtTestDomain?: string
}

export const getContentReviewStatus = (params?: { startDate?: string; endDate?: string }) => {
  return request.get<ContentReviewStatus>('/api/admin/content-review/status', { params })
}

export const getContentReviewRecords = (params: { page: number; size: number; keyword?: string; result?: number; pendingOnly?: number; startDate?: string; endDate?: string }) => {
  return request.get<ContentScanRecordPage>('/api/admin/content-review/records', { params })
}

export const getContentReviewSettings = () => {
  return request.get<Record<string, string>>('/api/admin/content-review/settings')
}

export const saveContentReviewSettings = (data: ContentReviewSettingsPayload) => {
  return request.post('/api/admin/content-review/settings', data)
}

export const testContentReviewProxy = (data: ContentReviewSettingsPayload) => {
  return request.post<Record<string, any>>('/api/admin/content-review/settings/test-proxy', data)
}

export const testContentReviewCrt = (data: ContentReviewSettingsPayload) => {
  return request.post<Record<string, any>>('/api/admin/content-review/settings/test-crt', data, {
    timeout: 45000
  })
}

export const toggleContentReviewScanner = (enabled: boolean) => {
  return request.post('/api/admin/content-review/toggle', null, { params: { enabled } })
}

export const enqueueContentReviewTask = (subdomainId: string | number) => {
  return request.post('/api/admin/content-review/task/enqueue', null, { params: { subdomainId } })
}

export const deleteContentReviewTask = (id: number) => {
  return request.post(`/api/admin/content-review/task/${id}/delete`)
}

export const handleContentReviewRecord = (id: number) => {
  return request.post(`/api/admin/content-review/record/${id}/handle`)
}

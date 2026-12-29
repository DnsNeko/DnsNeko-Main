import request from './request'

export interface AbuseReportEmailCodeRequest {
  email: string
}

export interface AbuseReportSubmitRequest {
  domains: string[]
  content: string
  email: string
  emailCode: string
}

export const sendAbuseReportEmailCode = (data: AbuseReportEmailCodeRequest, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/abuse-report/email-code', data, config)
}

export const submitAbuseReport = (data: AbuseReportSubmitRequest, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/abuse-report/submit', data, config)
}

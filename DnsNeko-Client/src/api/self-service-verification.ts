import request from './request'

export interface SelfServiceVerificationDomainOption {
  domainId: string
  domain: string
  selfServiceVerificationAllowed?: boolean
}

export interface SelfServiceVerificationRequest {
  purpose: string
  platform: string
  accessKey: string
  secretKey: string
  domainId?: string
  customDomain?: string
  projectId?: string
}

export interface SelfServiceVerificationTxtRecord {
  domain: string
  rr: string
  type: string
  value: string
  parentDomain?: string
}

export interface SelfServiceVerificationProject {
  id: string
  name: string
}

export interface SelfServiceVerificationValidation {
  domain: string
  platform: string
  platformName: string
  manageUrl: string
  txtRecord?: SelfServiceVerificationTxtRecord
  projects?: SelfServiceVerificationProject[]
  requiresProjectSelection?: boolean
}

export interface SelfServiceVerificationFlow {
  flowId: string
  userId: string
  domainId: string
  domain: string
  platform: string
  platformName: string
  manageUrl: string
  status: 'pending' | 'running' | 'success' | 'failed' | 'cancelled'
  step: number
  progress: number
  message: string
  errorMessage?: string
  cancellable: boolean
  createdAt: string
  updatedAt: string
  projectId?: string
  txtVerificationTriggered?: boolean | null
}

export interface SelfServiceVerificationStatus {
  featureEnabled: boolean
  unlocked: boolean
}

export const getSelfServiceVerificationStatus = () => {
  return request.get<SelfServiceVerificationStatus>('/api/self-service-verification/status', { silent: true })
}

export const getSelfServiceVerificationDomains = () => {
  return request.get<SelfServiceVerificationDomainOption[]>('/api/self-service-verification/domains')
}

export const validateSelfServiceVerification = (data: SelfServiceVerificationRequest) => {
  return request.post<SelfServiceVerificationValidation>('/api/self-service-verification/validate', data)
}

export const createSelfServiceVerificationFlow = (data: SelfServiceVerificationRequest) => {
  return request.post<SelfServiceVerificationFlow>('/api/self-service-verification/create', data)
}

export const getCurrentSelfServiceVerificationFlow = () => {
  return request.get<SelfServiceVerificationFlow | null>('/api/self-service-verification/current', { silent: true })
}

export const getSelfServiceVerificationFlow = (flowId: string) => {
  return request.get<SelfServiceVerificationFlow>(`/api/self-service-verification/flow/${flowId}`, { silent: true })
}

export const cancelSelfServiceVerificationFlow = (flowId: string) => {
  return request.post(`/api/self-service-verification/flow/${flowId}/cancel`)
}

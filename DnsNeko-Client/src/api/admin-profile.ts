import request from './request'

export interface AdminProfile {
  id: string
  username: string
  email: string
  role: number
  status: number
  twoFactorEnabled: number
  lastLoginTime?: string
  lastLoginIp?: string
  createdAt?: string
}

export interface AdminChangePasswordRequest {
  emailCode: string
  newPassword: string
}

export interface AdminChangeEmailRequest {
  newEmail: string
  newEmailCode: string
}

export interface TwoFactorSetup {
  secret: string
  otpAuthUrl: string
}

export interface TwoFactorEnableRequest {
  code: string
}

export interface TwoFactorDisableRequest {
  emailCode?: string
  otpCode?: string
}

export const getAdminProfile = () => {
  return request.get<AdminProfile>('/api/admin/profile')
}

export const changeAdminUsername = (username: string) => {
  return request.patch('/api/admin/profile/username', { username })
}

export const sendAdminChangePasswordCode = () => {
  return request.post('/api/admin/profile/password/code')
}

export const changeAdminPassword = (data: AdminChangePasswordRequest) => {
  return request.post('/api/admin/profile/password', data)
}

export const sendAdminNewEmailChangeCode = (newEmail: string) => {
  return request.post('/api/admin/profile/email-change/new/code', { newEmail })
}

export const changeAdminEmail = (data: AdminChangeEmailRequest) => {
  return request.post('/api/admin/profile/email-change', data)
}

export const setupAdminTwoFactor = () => {
  return request.post<TwoFactorSetup>('/api/admin/profile/2fa/setup')
}

export const enableAdminTwoFactor = (data: TwoFactorEnableRequest) => {
  return request.post('/api/admin/profile/2fa/enable', data)
}

export const sendDisableAdminTwoFactorCode = () => {
  return request.post('/api/admin/profile/2fa/disable/code')
}

export const disableAdminTwoFactor = (data: TwoFactorDisableRequest) => {
  return request.post('/api/admin/profile/2fa/disable', data)
}

import request from './request'
import type { UserInfo } from './auth'

export interface UserProfile extends UserInfo {
  avatar?: string
  realName?: string
  phone?: string
  country?: string
  occupation?: string
  githubUsername?: string
  socialUrl?: string
  mailPushPreference?: number
  otherInfo?: string
  whoisPublic?: number
  whoisContactName?: string
  whoisContactCountry?: string
  whoisContactEmail?: string
  whoisContactLinks?: string
  lastEmailChangeTime?: string
  domainCount?: number
  domainLimit?: number
  registeredDays?: number
  restrictRegisterDomain?: number
  restrictTransferDomain?: number
  restrictSubmitTicket?: number
  restrictModifyDns?: number
  restrictAddDeleteDns?: number
  restrictModifyProfile?: number
}

export interface UpdateProfileData {
  avatar?: string
  realName?: string
  phone?: string
  country?: string
  occupation?: string
  githubUsername?: string
  socialUrl?: string
  mailPushPreference?: number
  otherInfo?: string
}

export interface UpdateWhoisContactData {
  whoisPublic?: number
  whoisContactName?: string
  whoisContactCountry?: string
  whoisContactEmail?: string
  whoisContactLinks?: string
}

export interface ChangePasswordData {
  emailCode: string
  newPassword: string
}

export interface EmailChangeStatus {
  intervalDays: number
  canChange: boolean
  remainingDays: number
  currentEmail: string
}

export interface NewEmailCodeData {
  newEmail: string
}

export interface ChangeEmailData {
  currentEmailCode: string
  newEmail: string
  newEmailCode: string
}

export interface TwoFactorSetupResponse {
  secret: string
  otpAuthUrl: string
}

export interface TwoFactorCodeData {
  code: string
}

export interface DisableTwoFactorData {
  emailCode?: string
  otpCode?: string
}

/**
 * 获取个人资料
 */
export const getUserProfile = () => {
  return request.get<UserProfile>('/api/user/profile')
}

/**
 * 更新个人资料
 */
export const updateProfile = (data: UpdateProfileData) => {
  return request.put('/api/user/profile', data)
}

/**
 * 更新 Whois 域名联系人
 */
export const updateWhoisContact = (data: UpdateWhoisContactData) => {
  return request.put('/api/user/profile/whois-contact', data)
}

/**
 * 修改密码
 */
export const sendChangePasswordCode = () => {
  return request.post('/api/user/profile/password/code')
}

export const changePassword = (data: ChangePasswordData) => {
  return request.post('/api/user/profile/password', data)
}

export const getEmailChangeStatus = () => {
  return request.get<EmailChangeStatus>('/api/user/profile/email-change/status')
}

export const sendCurrentEmailChangeCode = () => {
  return request.post('/api/user/profile/email-change/current/code')
}

export const sendNewEmailChangeCode = (data: NewEmailCodeData) => {
  return request.post('/api/user/profile/email-change/new/code', data)
}

export const changeEmail = (data: ChangeEmailData) => {
  return request.post('/api/user/profile/email-change', data)
}

export const setupTwoFactor = () => {
  return request.post<TwoFactorSetupResponse>('/api/user/profile/2fa/setup')
}

export const enableTwoFactor = (data: TwoFactorCodeData) => {
  return request.post('/api/user/profile/2fa/enable', data)
}

export const sendDisableTwoFactorCode = () => {
  return request.post('/api/user/profile/2fa/disable/code')
}

export const disableTwoFactor = (data: DisableTwoFactorData) => {
  return request.post('/api/user/profile/2fa/disable', data)
}

/**
 * 获取系统预置头像列表
 */
export const getAvatars = () => {
  return request.get<string[]>('/api/user/profile/avatars')
}

export interface LoginLog {
  id: string
  userId: number
  username: string
  loginResult: number // 0:成功 1:失败
  failReason: string
  loginIp: string
  loginLocation: string
  userAgent: string
  loginTime: string
}

export interface LoginLogParams {
  page: number
  size: number
}

/**
 * 获取登录日志
 */
export const getLoginLogs = (params: LoginLogParams) => {
  return request.get<{ records: LoginLog[], total: number }>('/api/user/profile/logs', { params })
}

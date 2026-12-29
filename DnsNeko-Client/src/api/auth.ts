import request from './request'

export interface RegisterData {
  username: string
  email: string
  password: string
  emailCode: string
  inviteCode?: string
}

export interface RegisterEmailCodeData {
  username: string
  email: string
}

export interface LoginData {
  account: string
  password?: string
  emailCode?: string
  otpCode?: string
}

export interface LoginEmailCodeData {
  account: string
  password?: string
}

export interface UserInfo {
  id: string
  uid: string
  username: string
  email: string
  role: string // user, admin
  status: number
  avatar?: string
  banReason?: string
  twoFactorEnabled: number
  lastLoginTime?: string
  lastLoginIp?: string
  lastLoginLocation?: string
  mailPushPreference?: number
  registerTime: string
  domainCount?: number
  registeredDays?: number
  restrictTransferDomain?: number
  restrictModifyProfile?: number
}

export interface LoginResponse {
  token?: string | null
  user: UserInfo
}

/**
 * 用户注册
 */
export const register = (data: RegisterData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post<LoginResponse>('/api/auth/register', data, config)
}

export const sendRegisterEmailCode = (data: RegisterEmailCodeData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/auth/register/email-code', data, config)
}

export interface VerifyRegisterEmailCodeData {
  username: string
  email: string
  emailCode: string
}

export const verifyRegisterEmailCode = (data: VerifyRegisterEmailCodeData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/auth/register/verify-email-code', data, config)
}

export const sendLoginEmailCode = (data: LoginEmailCodeData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/auth/login/email-code', data, config)
}

/**
 * 用户登录
 */
export const login = (data: LoginData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post<LoginResponse>('/api/auth/login', data, config)
}

export const logout = () => {
  return request.post('/api/auth/logout')
}

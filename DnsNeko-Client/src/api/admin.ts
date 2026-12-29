import request from './request'
import type { LoginData, LoginEmailCodeData, LoginResponse } from './auth'

export interface AdminLoginData extends LoginData {}

export interface AdminLoginEmailCodeData extends LoginEmailCodeData {}

export interface AdminLoginResponse extends LoginResponse {}

/**
 * 管理员登录
 */
export const adminLogin = (data: AdminLoginData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post<AdminLoginResponse>('/api/admin/auth/login', data, config)
}

export const sendAdminLoginEmailCode = (data: AdminLoginEmailCodeData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/admin/auth/login/email-code', data, config)
}

export const adminLogout = () => {
  return request.post('/api/admin/auth/logout')
}

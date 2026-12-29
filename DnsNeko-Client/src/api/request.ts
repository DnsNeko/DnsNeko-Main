import axios, { type AxiosInstance, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import i18n from '@/locales'

const rawApiBaseUrl = (import.meta.env.VITE_API_BASE_URL || '').trim()
const apiBaseUrl = rawApiBaseUrl.endsWith('/') ? rawApiBaseUrl.slice(0, -1) : rawApiBaseUrl

const FORCED_USER_LOGOUT_ERROR_CODES = new Set([
  'AUTH_UNAUTHORIZED',
  'AUTH_SESSION_TIMEOUT',
  'AUTH_TOKEN_EXPIRED',
  'AUTH_TOKEN_INVALID',
  'AUTH_USER_NOT_FOUND',
  'USER_FROZEN',
  'USER_BANNED'
])

const handleForcedLogout = (message: string, isAdminRequest: boolean) => {
  const currentPath = `${window.location.pathname}${window.location.search}${window.location.hash}`
  if (isAdminRequest) {
    localStorage.removeItem('adminInfo')
    if (!currentPath.startsWith('/admin/login')) {
      window.location.href = `/admin/login?message=${encodeURIComponent(message)}`
    }
    return
  }
  // 后台页面可能调用前台接口，避免误跳转到前台登录页
  if (currentPath.startsWith('/admin')) {
    return
  }
  localStorage.removeItem('userInfo')
  if (!currentPath.startsWith('/login')) {
    window.location.href = `/login?message=${encodeURIComponent(message)}`
  }
}

const shouldForceUserLogout = (url: string, code?: number, errorCode?: string) => {
  if (!url || url.includes('/admin')) {
    return false
  }
  if (url.startsWith('/api/auth/login') || url.startsWith('/api/auth/register') || url.startsWith('/api/common/') || url.startsWith('/api/abuse-report/')) {
    return false
  }
  if (code !== 401 && code !== 403) {
    return false
  }
  if (code === 401 && !errorCode) {
    return true
  }
  return !!errorCode && FORCED_USER_LOGOUT_ERROR_CODES.has(errorCode)
}

const shouldForceAdminLogout = (url: string, code?: number, errorCode?: string) => {
  if (!url || !url.includes('/admin')) {
    return false
  }
  if (url.startsWith('/api/admin/login')) {
    return false
  }
  if (code !== 401 && code !== 403) {
    return false
  }
  if (code === 401 && !errorCode) {
    return true
  }
  return !!errorCode && FORCED_USER_LOGOUT_ERROR_CODES.has(errorCode)
}

interface Result<T = any> {
  code: number
  errorCode?: string
  message: string
  data: T
}

const service: AxiosInstance = axios.create({
  baseURL: apiBaseUrl,
  timeout: 15000,
  withCredentials: true
})

const isPublicRequest = (url: string) => {
  return url.startsWith('/api/auth/login')
    || url.startsWith('/api/auth/register')
    || url.startsWith('/api/common/')
    || url.startsWith('/api/abuse-report/')
}

const resolveAcceptLanguage = () => {
  const fromStorage = localStorage.getItem('language')
  const fromI18n = typeof i18n.global.locale === 'object'
    ? (i18n.global.locale as { value: string }).value
    : String(i18n.global.locale || '')
  return fromStorage || fromI18n || 'zh-CN'
}

service.interceptors.request.use(
  (config) => {
    config.headers = config.headers || {}
    // 与前端页面语言同步，供后端按 Accept-Language 返回多语言响应文案
    config.headers['Accept-Language'] = resolveAcceptLanguage()
    const url = config.url || ''
    if (isPublicRequest(url)) {
      return config
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

service.interceptors.response.use(
  (response: AxiosResponse<Result>) => {
    const res = response.data
    const requestUrl = response.config.url || ''
    const shouldUserLogout = shouldForceUserLogout(requestUrl, res.code, res.errorCode)
    const shouldAdminLogout = shouldForceAdminLogout(requestUrl, res.code, res.errorCode)
    
    if (res.code !== 200) {
      if (shouldUserLogout || shouldAdminLogout) {
        handleForcedLogout(res.message, shouldAdminLogout)
      }
      // Allow silencing error messages via config
      if (!shouldUserLogout && !shouldAdminLogout && !(response.config as any).silent) {
        ElMessage.error(res.message || i18n.global.t('request.fail'))
      }
      return Promise.reject(new Error(res.message || i18n.global.t('request.fail')))
    }
    
    return res.data
  },
  (error) => {
    const requestUrl = error.config?.url || ''
    const responseCode = error.response?.data?.code ?? error.response?.status
    const responseErrorCode = error.response?.data?.errorCode
    const message = error.response?.data?.message || error.message || i18n.global.t('request.networkError')
    const shouldUserLogout = shouldForceUserLogout(requestUrl, responseCode, responseErrorCode)
    const shouldAdminLogout = shouldForceAdminLogout(requestUrl, responseCode, responseErrorCode)
    if (shouldUserLogout || shouldAdminLogout) {
      handleForcedLogout(message, shouldAdminLogout)
    }
    // Allow silencing error messages via config
    if (!shouldUserLogout && !shouldAdminLogout && !(error.config as any)?.silent) {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

const request = {
  get<T = any>(url: string, config?: any): Promise<T> {
    return service.get(url, config) as unknown as Promise<T>
  },
  post<T = any>(url: string, data?: any, config?: any): Promise<T> {
    return service.post(url, data, config) as unknown as Promise<T>
  },
  patch<T = any>(url: string, data?: any, config?: any): Promise<T> {
    return service.patch(url, data, config) as unknown as Promise<T>
  },
  put<T = any>(url: string, data?: any, config?: any): Promise<T> {
    return service.put(url, data, config) as unknown as Promise<T>
  },
  delete<T = any>(url: string, config?: any): Promise<T> {
    return service.delete(url, config) as unknown as Promise<T>
  }
}

export default request

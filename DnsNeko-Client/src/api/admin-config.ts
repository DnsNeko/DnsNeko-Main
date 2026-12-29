import request from './request'

export interface SystemConfig {
  id: string
  configKey: string
  configValue: string
  configType: string // string, number, boolean, json
  category: string
  description: string
  updateTime: string
}

/**
 * 配置列表 */
export const getAllConfigs = () => {
  return request.get<SystemConfig[]>('/api/admin/config/list')
}

/**
 * 更新配置
 */
export const updateConfigs = (data: Record<string, string>) => {
  return request.post('/api/admin/config/update', data)
}

export interface EmailTestRequest {
  email: string
}

export const testEmail = (data: EmailTestRequest) => {
  return request.post<string>('/api/admin/config/test-email', data)
}

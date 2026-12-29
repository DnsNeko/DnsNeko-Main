import request from './request'

export interface Ticket {
  id: string
  title: string
  category: string
  status: number // 0: 待处理, 1: 处理中, 2: 待回复, 3: 已关闭
  createTime: string
  lastReplyTime?: string
  priority: number // 0: 普通, 1: 紧急
}

export interface TicketListParams {
  page: number
  size: number
  status?: number
}

export interface TicketListResponse {
  total: number
  list: Ticket[]
}

export interface TicketCreateData {
  title: string
  category: string
  content: string
  priority: number
}

/**
 * 获取工单列表
 */
export const getTicketList = (params: TicketListParams) => {
  return request.get<any>('/api/ticket/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

export interface TicketReply {
  id: string
  userId: string
  username: string
  userType: number // 0: 用户, 1: 管理员
  content: string
  createTime?: string
}

export interface TicketDetail extends Ticket {
  content: string
  username?: string
  replies: TicketReply[]
}

/**
 * 获取工单详情
 */
export const getTicketDetail = (id: string) => {
  return request.get<TicketDetail>(`/api/ticket/detail/${id}`)
}

/**
 * 回复工单
 */
export const replyTicket = (id: string, content: string, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post(`/api/ticket/reply/${id}`, { content }, config)
}

/**
 * 关闭工单
 */
export const closeTicket = (id: string) => {
  return request.post(`/api/ticket/close/${id}`)
}

/**
 * 提交工单
 */
export const createTicket = (data: TicketCreateData, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post('/api/ticket/create', data, config)
}

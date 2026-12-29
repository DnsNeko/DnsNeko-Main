import request from './request'

export interface AdminTicket {
  id: string
  userId: number
  username: string
  title: string
  category: string
  priority: number
  status: number
  createTime: string
  lastReplyTime?: string
}

export interface TicketReplyItem {
  id: string
  userId?: number
  userType: number
  username?: string
  avatar?: string
  content: string
  createTime?: string
  createdAt?: string
  updateTime?: string
  updatedAt?: string
}

export interface TicketDetail {
  id: string
  userId: number
  username: string
  avatar?: string
  title: string
  content: string
  category: string
  priority: number
  status: number
  createTime?: string
  createdAt?: string
  updateTime?: string
  updatedAt?: string
  replies: TicketReplyItem[]
}

export interface TicketListParams {
  page: number
  size: number
  keyword?: string
  status?: number
  priority?: number
}

export interface TicketListResponse {
  total: number
  list: AdminTicket[]
}

export interface TicketReplyData {
  content: string
}

/**
 * 获取工单列表
 */
export const getAdminTicketList = (params: TicketListParams) => {
  return request.get<any>('/api/admin/ticket/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 获取工单详情
 */
export const getAdminTicketDetail = (id: string) => {
  return request.get<TicketDetail>(`/api/admin/ticket/detail/${id}`)
}

/**
 * 回复工单
 */
export const replyTicket = (id: string, data: TicketReplyData) => {
  return request.post(`/api/admin/ticket/reply/${id}`, data)
}

/**
 * 关闭工单
 */
export const closeTicket = (id: string) => {
  return request.post(`/api/admin/ticket/close/${id}`)
}

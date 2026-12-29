import request from './request'

export interface Message {
  id: string
  title: string
  content: string
  type: string // 公告, 系统通知, etc.
  read: boolean
  createTime: string
}

export interface MessageListParams {
  page: number
  size: number
  read?: boolean // true: 已读, false: 未读, undefined: 全部
}

export interface MessageListResponse {
  total: number
  list: Message[]
}

/**
 * 获取消息列表
 */
export const getMessageList = (params: MessageListParams) => {
  return request.get<any>('/api/message/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 标记消息为已读 */
export const markMessageRead = (id: string) => {
  return request.post(`/api/message/read/${id}`)
}

/**
 * 标记所有消息为已读
 */
export const markAllMessageRead = () => {
  return request.post('/api/message/read/all')
}

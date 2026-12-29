import request from './request'

export interface AdminMessage {
  id: string
  title: string
  content?: string
  type: string
  targetType: number // 0: 全体, 1: 指定
  targetUsername?: string
  targetEmail?: string
  publishTime: string
  createdAt: string
}

export interface MessageListParams {
  page: number
  size: number
  type?: string
  keyword?: string
}

export interface MessageSendRequest {
  title: string
  content: string
  type: string
  targetType: number // 0: 全体, 1: 指定
  targetUserIds?: number[]
  sendEmail: number // 0: 否, 1: 是
}

export interface MessageListResponse {
  total: number
  records: AdminMessage[]
}

/**
 * 获取消息列表
 */
export const getMessageList = (params: MessageListParams) => {
  return request.get<any>('/api/admin/message/list', { params }).then(res => {
    return {
      total: res.total,
      list: res.records
    }
  })
}

/**
 * 发送消息
 */
export const sendMessage = (data: MessageSendRequest) => {
  return request.post('/api/admin/message/send', data)
}

/**
 * 删除消息
 */
export const deleteMessage = (id: String) => {
  return request.delete(`/api/admin/message/delete/${id}`)
}

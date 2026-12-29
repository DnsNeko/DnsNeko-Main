import request from './request'
import type { StarTransaction, TransactionListParams, TransactionListResult } from './shop'

export interface PromotionSubmission {
  id: number
  userId: number
  username: string
  workUrl: string
  status: number
  starsAwarded?: number
  rejectReason?: string
  transactionId?: number
  createdAt: string
  reviewedAt?: string
}

export interface PromotionListParams {
  page?: number
  size?: number
  status?: number
  username?: string
}

export interface PromotionListResult {
  records: PromotionSubmission[]
  total: number
  size: number
  current: number
  pages: number
}

export interface PromotionReviewPayload {
  approved: boolean
  starsAmount?: number
  rejectReason?: string
}

export interface AdminTransactionListParams extends TransactionListParams {
  username?: string
  minAmount?: number
  maxAmount?: number
}

export const getAdminPromotionList = (params: PromotionListParams) => {
  return request.get<PromotionListResult>('/api/admin/shop/promotion/list', { params })
}

export const reviewPromotionSubmission = (id: number, data: PromotionReviewPayload) => {
  return request.post<void>(`/api/admin/shop/promotion/${id}/review`, data)
}

export const getAdminShopTransactions = (params: AdminTransactionListParams) => {
  return request.get<TransactionListResult>('/api/admin/shop/transactions', { params })
}

export type { StarTransaction }

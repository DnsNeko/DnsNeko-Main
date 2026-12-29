import request from './request'

export interface ShopProduct {
  id: string
  name?: string
  description?: string
  price: number
  priceUnit: 'per_slot' | 'per_domain_year' | 'once'
  disabled?: boolean
  disabledReason?: string
}

export interface ShopOverview {
  stars: number
  starsSpent: number
  domainLimit?: number
  domainCount?: number
  selfVerificationUnlocked?: boolean
  shopEnabled: boolean
  promotionEnabled: boolean
  promotionStarsMin: number
  promotionStarsMax: number
  inviteEnabled?: boolean
  inviteCode?: string
  inviteCount?: number
  inviteStarsEarned?: number
  inviteStarsInviter?: number
  inviteStarsInvitee?: number
  products: ShopProduct[]
}

export interface ShopRenewableDomain {
  id: number
  domain: string
  status: number
  expireTime?: string
}

export interface StarTransaction {
  id: number
  userId: number
  username?: string
  transactionType: number
  status: number
  amount: number
  amountDisplay: 'pending' | 'rejected' | 'increase' | 'decrease' | 'other'
  title: string
  description?: string
  refType?: string
  rejectReason?: string
  workUrl?: string
  createdAt: string
}

export interface TransactionListParams {
  page?: number
  size?: number
  filterType?: string
}

export interface TransactionListResult {
  records: StarTransaction[]
  total: number
  size: number
  current: number
  pages: number
}

export interface InviteRecord {
  id: number
  inviteeUsername: string
  invitedAt: string
  starsEarned: number
}

export interface InviteRecordListResult {
  totalInvited: number
  totalStarsEarned: number
  records: InviteRecord[]
  total: number
  current: number
  size: number
  pages: number
}

export const getShopOverview = () => {
  return request.get<ShopOverview>('/api/user/shop/overview')
}

export const getShopRenewableDomains = () => {
  return request.get<ShopRenewableDomain[]>('/api/user/shop/renewable-domains')
}

export const getShopTransactions = (params: TransactionListParams) => {
  return request.get<TransactionListResult>('/api/user/shop/transactions', { params })
}

export const submitPromotionWork = (workUrl: string, token?: string) => {
  const config = token ? { headers: { 'X-Turnstile-Token': token } } : undefined
  return request.post<void>('/api/user/shop/promotion/submit', { workUrl }, config)
}

export const purchaseDomainQuota = (quantity: number) => {
  return request.post<void>('/api/user/shop/purchase/domain-quota', { quantity })
}

export const purchaseDomainRenew = (domainIds: number[], years: number) => {
  return request.post<void>('/api/user/shop/purchase/domain-renew', { domainIds, years })
}

export const purchaseSelfVerificationUnlock = () => {
  return request.post<void>('/api/user/shop/purchase/self-verification-unlock')
}

export const getInviteRecords = (params: { page?: number; size?: number }) => {
  return request.get<InviteRecordListResult>('/api/user/shop/invite/records', { params })
}

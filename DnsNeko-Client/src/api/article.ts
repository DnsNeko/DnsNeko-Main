import request from './request'

export interface Article {
  id: string
  title: string
  summary?: string
  content?: string
  category: string
  visibility: number
  pinned: number
  publishTime: string
  createdAt: string
  updatedAt: string
}

export interface ArticleListParams {
  page: number
  size: number
  category?: string
  visibility?: number
  keyword?: string
}

export interface ArticleSaveRequest {
  title: string
  summary?: string
  content: string
  category: string
  visibility: number
  pinned: number
}

const normalizePage = (res: any) => ({
  total: Number(res.total),
  list: res.records || []
})

export const getPublicArticleList = (params: ArticleListParams) => {
  return request.get<any>('/api/article/list', { params }).then(normalizePage)
}

export const getPublicArticleDetail = (id: string | number) => {
  return request.get<Article>(`/api/article/${id}`)
}

export const getAdminArticleList = (params: ArticleListParams) => {
  return request.get<any>('/api/admin/article/list', { params }).then(normalizePage)
}

export const getAdminArticleDetail = (id: string | number) => {
  return request.get<Article>(`/api/admin/article/${id}`)
}

export const createArticle = (data: ArticleSaveRequest) => {
  return request.post('/api/admin/article', data)
}

export const updateArticle = (id: string | number, data: ArticleSaveRequest) => {
  return request.put(`/api/admin/article/${id}`, data)
}

export const deleteArticle = (id: string | number) => {
  return request.delete(`/api/admin/article/${id}`)
}

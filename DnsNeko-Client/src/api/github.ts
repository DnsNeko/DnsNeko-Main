import request from './request'

export interface GithubBindingStatus {
  bound: boolean
  valid: boolean
  verifyEnabled: boolean
  minAccountYears: number
  requiredCreatedBefore?: string
  githubLogin?: string
  githubName?: string
  githubAvatarUrl?: string
  githubProfileUrl?: string
  githubCreatedAt?: string
  boundAt?: string
  message?: string
}

export interface GithubAuthorizeResponse {
  authorizeUrl: string
}

export const getGithubBindingStatus = () => {
  return request.get<GithubBindingStatus>('/api/github/binding/status')
}

export const startGithubBinding = () => {
  return request.post<GithubAuthorizeResponse>('/api/github/binding/authorize')
}

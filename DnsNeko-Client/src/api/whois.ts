import request from './request'

export interface WhoisQueryResult {
  domain: string
  status?: string
  contactName?: string
  contactCountry?: string
  contactEmail?: string
  contactLinks?: string
  nameServers?: string[]
  registerTime?: string
  expireTime?: string
}

/**
 * 公共 Whois 查询接口
 */
export const queryWhois = (domain: string) => {
  return request.get<WhoisQueryResult>('/api/public/whois/query', {
    params: { domain },
    silent: true
  })
}

import request from './request'

export interface PublicConfig {
  site_name?: string
  site_url?: string
  site_description?: string
  allow_register?: string
  login_verification_enabled?: string
  allow_user_two_factor?: string
  admin_login_verification_enabled?: string
  allow_all_email_register?: string
  allowed_email_suffixes?: string
  email_change_interval_days?: string
  require_application_reason?: string
  prefix_length_range?: string
  allow_special_chars?: string
  subdomain_dns_record_limit?: string
  turnstile_enabled?: string
  captcha_provider?: string
  turnstile_site_key?: string
  turnstile_pages?: string
  frontend_abuse_report_enabled?: string
  frontend_abuse_report_available?: string
  frontend_login_notice_enabled?: string
  frontend_login_notice_content?: string
  frontend_scroll_notice_enabled?: string
  frontend_scroll_notice_content?: string
  frontend_dns_query_stats_enabled?: string
  self_service_verification_enabled?: string
  shop_enabled?: string
  shop_promotion_enabled?: string
  shop_promotion_stars_min?: string
  shop_promotion_stars_max?: string
  shop_invite_enabled?: string
  shop_invite_stars_inviter?: string
  shop_invite_stars_invitee?: string
  [key: string]: string | undefined
}

/**
 * 获取公开系统配置
 */
export const getPublicConfig = () => {
  return request.get<PublicConfig>('/api/common/config', { silent: true })
}

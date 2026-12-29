/** 高级域名主题色：桃红偏粉 */
export const ADVANCED_DOMAIN_COLOR = '#F86B9A'

export function isAdvancedDomain(registerTier?: number | null): boolean {
  return registerTier === 1
}

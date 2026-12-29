/** 注册邮箱本地部分含 + 或含 2 个及以上 . 时视为批量/临时邮箱 */
export function isRegisterEmailRestricted(email: string): boolean {
  const atIndex = email.indexOf('@')
  if (atIndex <= 0) {
    return false
  }
  const localPart = email.substring(0, atIndex)
  if (localPart.includes('+')) {
    return true
  }
  let dotCount = 0
  for (const char of localPart) {
    if (char === '.') {
      dotCount++
      if (dotCount >= 2) {
        return true
      }
    }
  }
  return false
}

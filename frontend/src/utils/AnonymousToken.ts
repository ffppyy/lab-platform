/**
 * 匿名令牌工具
 * 用于在匿名发帖/评论时标识同一用户
 */

const ANONYMOUS_TOKEN_KEY = 'anonymous_token'

/**
 * 生成一个随机的匿名令牌
 */
function generateToken(): string {
  const timestamp = Date.now().toString(36)
  const randomPart = Math.random().toString(36).substring(2, 15)
  const randomPart2 = Math.random().toString(36).substring(2, 15)
  return `${timestamp}-${randomPart}-${randomPart2}`
}

/**
 * 获取或创建匿名令牌
 * 如果本地存储中已有令牌则返回，否则创建新令牌并存储
 */
export function getAnonymousToken(): string {
  let token = localStorage.getItem(ANONYMOUS_TOKEN_KEY)

  if (!token) {
    token = generateToken()
    localStorage.setItem(ANONYMOUS_TOKEN_KEY, token)
  }

  return token
}

/**
 * 重新生成匿名令牌
 * 用户可以选择更换匿名身份
 */
export function regenerateAnonymousToken(): string {
  const token = generateToken()
  localStorage.setItem(ANONYMOUS_TOKEN_KEY, token)
  return token
}

/**
 * 清除匿名令牌
 */
export function clearAnonymousToken(): void {
  localStorage.removeItem(ANONYMOUS_TOKEN_KEY)
}

/**
 * 检查是否已有匿名令牌
 */
export function hasAnonymousToken(): boolean {
  return !!localStorage.getItem(ANONYMOUS_TOKEN_KEY)
}

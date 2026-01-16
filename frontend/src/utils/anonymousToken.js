/**
 * 匿名令牌管理工具
 * 用于保护匿名发布和评论的真实作者身份
 */

const ANONYMOUS_TOKENS_KEY = 'lab_anonymous_tokens'

/**
 * 获取所有匿名令牌
 * @returns {Object} - { momentId: token, commentId: token, quoteId: token, quoteCommentId: token }
 */
export function getAnonymousTokens() {
  const tokens = localStorage.getItem(ANONYMOUS_TOKENS_KEY)
  return tokens ? JSON.parse(tokens) : {}
}

/**
 * 保存匿名令牌
 * @param {string} type - 'moment', 'comment', 'quote', 'quoteComment'
 * @param {number} id - 内容ID
 * @param {string} token - 匿名令牌
 */
export function saveAnonymousToken(type, id, token) {
  const tokens = getAnonymousTokens()
  const key = `${type}_${id}`
  tokens[key] = token
  localStorage.setItem(ANONYMOUS_TOKENS_KEY, JSON.stringify(tokens))
}

/**
 * 获取指定内容的匿名令牌
 * @param {string} type - 'moment', 'comment', 'quote', 'quoteComment'
 * @param {number} id - 内容ID
 * @returns {string|null} - 匿名令牌
 */
export function getAnonymousToken(type, id) {
  const tokens = getAnonymousTokens()
  const key = `${type}_${id}`
  return tokens[key] || null
}

/**
 * 删除指定内容的匿名令牌
 * @param {string} type - 'moment', 'comment', 'quote', 'quoteComment'
 * @param {number} id - 内容ID
 */
export function removeAnonymousToken(type, id) {
  const tokens = getAnonymousTokens()
  const key = `${type}_${id}`
  delete tokens[key]
  localStorage.setItem(ANONYMOUS_TOKENS_KEY, JSON.stringify(tokens))
}

/**
 * 清空所有匿名令牌
 */
export function clearAnonymousTokens() {
  localStorage.removeItem(ANONYMOUS_TOKENS_KEY)
}

/**
 * 生成新的匿名令牌
 * @returns {string} - UUID 格式的令牌
 */
export function generateAnonymousToken() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
    const r = Math.random() * 16 | 0
    const v = c === 'x' ? r : (r & 0x3 | 0x8)
    return v.toString(16)
  })
}

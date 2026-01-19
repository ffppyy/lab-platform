/**
 * 浏览器指纹生成工具
 * 用于匿名用户识别（匿名树洞投票等功能）
 */

const FINGERPRINT_KEY = 'user_fingerprint'

/**
 * 生成浏览器指纹
 * 基于浏览器特征生成相对稳定的指纹
 */
export function generateFingerprint() {
  let fingerprint = localStorage.getItem(FINGERPRINT_KEY)

  if (!fingerprint) {
    // 基于浏览器特征生成指纹
    const components = [
      navigator.userAgent,
      navigator.language,
      screen.width + 'x' + screen.height,
      screen.colorDepth,
      new Date().getTimezoneOffset(),
      navigator.platform,
      !!window.sessionStorage,
      !!window.localStorage,
      navigator.hardwareConcurrency || 0
    ]

    // 简单哈希生成
    const str = components.join('|||')
    let hash = 0
    for (let i = 0; i < str.length; i++) {
      const char = str.charCodeAt(i)
      hash = ((hash << 5) - hash) + char
      hash = hash & hash // 转为32位整数
    }

    // 转为正数并转base64
    fingerprint = btoa(Math.abs(hash).toString() + Date.now()).substring(0, 32)
    localStorage.setItem(FINGERPRINT_KEY, fingerprint)
  }

  return fingerprint
}

/**
 * 获取当前用户指纹
 */
export function getFingerprint() {
  return localStorage.getItem(FINGERPRINT_KEY) || generateFingerprint()
}

/**
 * 重置指纹（谨慎使用）
 */
export function resetFingerprint() {
  localStorage.removeItem(FINGERPRINT_KEY)
  return generateFingerprint()
}

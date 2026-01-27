/**
 * 设备指纹工具
 * 用于匿名投票等场景的设备识别
 */

import FingerprintJS from '@fingerprintjs/fingerprintjs'

let fpPromise: Promise<string> | null = null
let cachedFingerprint: string | null = null

const FINGERPRINT_KEY = 'device_fingerprint'

/**
 * 获取设备指纹
 * 使用 FingerprintJS 库生成唯一的设备标识
 */
export async function getFingerprint(): Promise<string> {
  // 如果已缓存，直接返回
  if (cachedFingerprint) {
    return cachedFingerprint
  }

  // 尝试从本地存储获取
  const stored = localStorage.getItem(FINGERPRINT_KEY)
  if (stored) {
    cachedFingerprint = stored
    return stored
  }

  // 如果正在获取中，等待完成
  if (fpPromise) {
    return fpPromise
  }

  // 生成新的指纹
  fpPromise = (async () => {
    try {
      const fp = await FingerprintJS.load()
      const result = await fp.get()
      const fingerprint = result.visitorId

      // 存储到本地
      localStorage.setItem(FINGERPRINT_KEY, fingerprint)
      cachedFingerprint = fingerprint

      return fingerprint
    } catch (error) {
      console.error('获取设备指纹失败:', error)
      // 如果 FingerprintJS 失败，使用备用方案
      const fallback = generateFallbackFingerprint()
      localStorage.setItem(FINGERPRINT_KEY, fallback)
      cachedFingerprint = fallback
      return fallback
    } finally {
      fpPromise = null
    }
  })()

  return fpPromise
}

/**
 * 备用指纹生成方案
 * 当 FingerprintJS 不可用时使用
 */
function generateFallbackFingerprint(): string {
  const components = [
    navigator.userAgent,
    navigator.language,
    screen.width,
    screen.height,
    screen.colorDepth,
    new Date().getTimezoneOffset(),
    navigator.hardwareConcurrency || 'unknown',
    navigator.platform
  ]

  // 简单的哈希函数
  let hash = 0
  const str = components.join('|')
  for (let i = 0; i < str.length; i++) {
    const char = str.charCodeAt(i)
    hash = ((hash << 5) - hash) + char
    hash = hash & hash // Convert to 32bit integer
  }

  // 添加随机部分确保唯一性
  const random = Math.random().toString(36).substring(2, 15)
  return `fb-${Math.abs(hash).toString(36)}-${random}`
}

/**
 * 清除缓存的指纹
 */
export function clearFingerprint(): void {
  localStorage.removeItem(FINGERPRINT_KEY)
  cachedFingerprint = null
}

/**
 * 检查是否已有指纹
 */
export function hasFingerprint(): boolean {
  return !!localStorage.getItem(FINGERPRINT_KEY)
}

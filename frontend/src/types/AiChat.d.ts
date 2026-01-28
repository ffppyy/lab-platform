/**
 * AI聊天相关类型定义
 */

/**
 * 聊天消息
 */
export interface ChatMessage {
  id: string
  role: 'user' | 'assistant' | 'system'
  content: string
  timestamp: number
  loading?: boolean
}

/**
 * 聊天请求消息
 */
export interface ChatRequestMessage {
  role: 'user' | 'assistant' | 'system'
  content: string
}

/**
 * 聊天会话（后端存储）
 */
export interface ChatSession {
  id: number
  userId: number
  title: string
  messages: string  // JSON字符串
  createdAt: string
  updatedAt: string
}

import type { ChatRequestMessage, ChatSession } from '@/types/AiChat'
import Request from '@/utils/Request'

const BASE_URL = '/api'

/**
 * AI聊天API
 */
export const aiChatAPI = {
  /**
   * 获取会话列表
   */
  getSessions(): Promise<{ code: number; data: ChatSession[]; message?: string }> {
    return Request.instance.request({
      url: '/ai/chat/sessions',
      method: 'GET'
    })
  },

  /**
   * 获取单个会话
   */
  getSession(id: number): Promise<{ code: number; data: ChatSession; message?: string }> {
    return Request.instance.request({
      url: `/ai/chat/sessions/${id}`,
      method: 'GET'
    })
  },

  /**
   * 创建新会话
   */
  createSession(title?: string): Promise<{ code: number; data: ChatSession; message?: string }> {
    return Request.instance.request({
      url: '/ai/chat/sessions',
      method: 'POST',
      data: { title }
    })
  },

  /**
   * 更新会话
   */
  updateSession(id: number, data: { title?: string; messages?: string }): Promise<{ code: number; message?: string }> {
    return Request.instance.request({
      url: `/ai/chat/sessions/${id}`,
      method: 'PUT',
      data
    })
  },

  /**
   * 删除会话
   */
  deleteSession(id: number): Promise<{ code: number; message?: string }> {
    return Request.instance.request({
      url: `/ai/chat/sessions/${id}`,
      method: 'DELETE'
    })
  },

  /**
   * 流式聊天
   * @param messages 消息列表
   * @param onMessage 接收消息回调
   * @param onDone 完成回调
   * @param onError 错误回调
   * @returns AbortController 用于取消请求
   */
  streamChat(
    messages: ChatRequestMessage[],
    onMessage: (content: string) => void,
    onDone: () => void,
    onError: (error: string) => void
  ): AbortController {
    const controller = new AbortController()

    fetch(`${BASE_URL}/ai/chat/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      },
      body: JSON.stringify(messages),
      signal: controller.signal
    })
      .then(async response => {
        if (!response.ok) {
          throw new Error(`HTTP error! status: ${response.status}`)
        }

        const reader = response.body?.getReader()
        if (!reader) {
          throw new Error('No reader available')
        }

        const decoder = new TextDecoder()

        while (true) {
          const { done, value } = await reader.read()
          if (done) {
            onDone()
            break
          }

          const text = decoder.decode(value, { stream: true })
          // 解析SSE格式
          const lines = text.split('\n')
          for (const line of lines) {
            if (line.startsWith('data:')) {
              const data = line.slice(5).trim()
              if (data === '[DONE]') {
                onDone()
                return
              }
              if (data) {
                onMessage(data)
              }
            } else if (line.startsWith('event:error')) {
              // 下一行是错误数据
              continue
            }
          }
        }
      })
      .catch(error => {
        if (error.name === 'AbortError') {
          console.log('Request aborted')
          return
        }
        console.error('Stream chat error:', error)
        onError(error.message || '请求失败')
      })

    return controller
  }
}

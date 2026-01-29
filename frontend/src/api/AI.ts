import Request from '@/utils/Request'
import type { http } from '@/types/Response'

const request = Request.instance.request

// ==================== 类型定义 ====================

// 论文分析请求
export interface PaperAnalyzeRequest {
  title: string
  abstractText: string
  methodDescription?: string
  venue?: string
  year?: number
}

// 论文信息
export interface PaperInfo {
  id: number
  title: string
  methodName?: string
  methodCategory?: string
  methodDescription?: string
  venue?: string
  year?: number
}

// 代码分析请求
export interface CodeAnalyzeRequest {
  files: File[]
  paperId: number
}

// 超级智能体对话请求
export interface AgentChatRequest {
  message: string
  fileIds?: string[]
  sessionId?: string
}

// 继续改进请求
export interface ContinueImproveRequest {
  sessionId: string
  paperId: number
  message?: string
}

// SSE 事件类型
export type SSEEventType = 'step_start' | 'step_progress' | 'step_complete' | 'step_message' | 'content_chunk' | 'done' | 'error'

export interface SSEEvent {
  type: SSEEventType
  step?: string
  data?: any
  content?: string
  message?: string
}

// ==================== 论文分析 API ====================

/**
 * 手动输入论文分析（SSE 流式）
 */
export const analyzePaper = (
  data: PaperAnalyzeRequest,
  onEvent: (event: SSEEvent) => void
): Promise<void> => {
  return new Promise((resolve, reject) => {
    fetch(`${Request.baseURL}/ai/stream/paper/analyze`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      },
      body: JSON.stringify(data)
    }).then(response => {
      if (!response.ok) {
        throw new Error('请求失败')
      }

      const reader = response.body?.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      const processStream = async (): Promise<void> => {
        if (!reader) return reject(new Error('读取响应失败'))

        while (true) {
          const { done, value } = await reader.read()
          if (done) {
            console.log('[analyzePaper] 流读取结束')
            break
          }

          buffer += decoder.decode(value, { stream: true })
          const lines = buffer.split('\n')
          buffer = lines.pop() || ''

          for (const line of lines) {
            // 处理 data: 行，支持 "data: {...}" 和 "data:{...}" 两种格式
            if (line.startsWith('data:')) {
              try {
                // 根据是否有空格来决定切片位置
                const jsonStr = line.startsWith('data: ') ? line.slice(6) : line.slice(5)
                if (jsonStr.trim() === '') continue // 跳过空的 data 行

                const eventData = JSON.parse(jsonStr)
                // 后端发送的 type 是大写，需要转为小写
                const event: SSEEvent = { ...eventData, type: eventData.type?.toLowerCase() }
                onEvent(event)

                if (event.type === 'done') {
                  resolve()
                } else if (event.type === 'error') {
                  reject(new Error(event.message || '分析失败'))
                }
              } catch (err) {
                console.log('[analyzePaper] 解析失败:', err, '行内容:', line)
              }
            } else if (line.startsWith('event:')) {
              // SSE 事件名，暂时忽略
            }
            // 空行直接忽略
          }
        }
      }

      processStream().catch(reject)
    }).catch(reject)
  })
}

// ==================== 代码分析 API ====================

/**
 * 获取所有论文列表
 */
export const getPapersList = (): http<PaperInfo[]> => {
  return request.get('/ai/stream/papers/list')
}

// 上传文件响应
export interface UploadedFile {
  fileId: string
  name: string
  extension: string
  size: number
}

export interface UploadFilesResponse {
  count: number
  files: UploadedFile[]
}

/**
 * 上传文件到临时存储
 */
export const uploadAgentFiles = (files: File[]): http<UploadFilesResponse> => {
  const formData = new FormData()
  files.forEach(file => formData.append('files', file))
  return request.post('/ai/agent/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/**
 * 删除临时文件
 */
export const deleteAgentFile = (fileId: string): http<void> => {
  return request.delete(`/ai/agent/files/${fileId}`)
}

/**
 * 文件夹上传并分析代码（SSE 流式）
 */
export const analyzeCodeFolder = (
  files: File[],
  paperId: number,
  onEvent: (event: SSEEvent) => void
): Promise<void> => {
  return new Promise((resolve, reject) => {
    const formData = new FormData()
    files.forEach(file => formData.append('files', file))
    formData.append('paperId', paperId.toString())

    fetch(`${Request.baseURL}/ai/stream/folder/upload`, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      },
      body: formData
    }).then(response => {
      if (!response.ok) {
        throw new Error('上传失败')
      }

      const reader = response.body?.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      const processStream = async (): Promise<void> => {
        if (!reader) return reject(new Error('读取响应失败'))

        while (true) {
          const { done, value } = await reader.read()
          if (done) break

          buffer += decoder.decode(value, { stream: true })
          const lines = buffer.split('\n')
          buffer = lines.pop() || ''

          for (const line of lines) {
            if (line.startsWith('data:')) {
              try {
                const jsonStr = line.startsWith('data: ') ? line.slice(6) : line.slice(5)
                if (jsonStr.trim() === '') continue

                const eventData = JSON.parse(jsonStr)
                const event: SSEEvent = { ...eventData, type: eventData.type?.toLowerCase() }
                onEvent(event)

                if (event.type === 'done') {
                  resolve()
                } else if (event.type === 'error') {
                  reject(new Error(event.message || '分析失败'))
                }
              } catch (err) {
                // Ignore parse errors
              }
            }
          }
        }
      }

      processStream().catch(reject)
    }).catch(reject)
  })
}

// ==================== 超级智能体 API ====================

/**
 * 超级智能体对话（SSE 流式）
 */
export const agentChat = (
  data: AgentChatRequest,
  onEvent: (event: SSEEvent) => void,
  onComplete: () => void,
  onError: (error: string) => void
): (() => void) => {
  const controller = new AbortController()

  fetch(`${Request.baseURL}/ai/agent/chat`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
    },
    body: JSON.stringify(data),
    signal: controller.signal
  }).then(async (response) => {
    if (!response.ok) {
      throw new Error('请求失败')
    }

    const reader = response.body?.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader?.read() || { done: true, value: undefined }
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (line.startsWith('data:')) {
          try {
            const jsonStr = line.startsWith('data: ') ? line.slice(6) : line.slice(5)
            if (jsonStr.trim() === '') continue
            const data = JSON.parse(jsonStr)
            // 转换 type 为小写
            if (data.type) data.type = data.type.toLowerCase()
            onEvent(data)
          } catch (err) {
            // Ignore parse errors
          }
        }
      }
    }

    onComplete()
  }).catch((err) => {
    if (err.name !== 'AbortError') {
      onError(err.message || '请求失败')
    }
  })

  return () => controller.abort()
}

/**
 * 选择论文后继续改进（SSE 流式）
 */
export const continueImprove = (
  data: ContinueImproveRequest,
  onEvent: (event: SSEEvent) => void
): Promise<void> => {
  return new Promise((resolve, reject) => {
    fetch(`${Request.baseURL}/ai/agent/improve/continue`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      },
      body: JSON.stringify(data)
    }).then(response => {
      if (!response.ok) {
        throw new Error('请求失败')
      }

      const reader = response.body?.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      const processStream = async (): Promise<void> => {
        if (!reader) return reject(new Error('读取响应失败'))

        while (true) {
          const { done, value } = await reader.read()
          if (done) break

          buffer += decoder.decode(value, { stream: true })
          const lines = buffer.split('\n')
          buffer = lines.pop() || ''

          for (const line of lines) {
            if (line.startsWith('data:')) {
              try {
                const jsonStr = line.startsWith('data: ') ? line.slice(6) : line.slice(5)
                if (jsonStr.trim() === '') continue

                const eventData = JSON.parse(jsonStr)
                const event: SSEEvent = { ...eventData, type: eventData.type?.toLowerCase() }
                onEvent(event)

                if (event.type === 'done') {
                  resolve()
                } else if (event.type === 'error') {
                  reject(new Error(event.message || '改进失败'))
                }
              } catch (err) {
                // Ignore parse errors
              }
            }
          }
        }
      }

      processStream().catch(reject)
    }).catch(reject)
  })
}

// ==================== 大模型配置 API ====================

// 提供商选项
export interface ProviderOption {
  value: string
  label: string
  defaultModel: string
  defaultBaseUrl: string
}

// 用户模型配置
export interface UserModelConfig {
  provider?: string
  apiKey?: string
  baseUrl?: string
  modelName?: string
  temperature?: number
  maxTokens?: number
  enabled?: number
}

// 测试连接请求
export interface TestConnectionRequest {
  provider: string
  apiKey: string
  baseUrl?: string
  modelName?: string
}

/**
 * 获取提供商选项
 */
export const getProviders = (): http<ProviderOption[]> => {
  return request.get('/ai/user/config/providers')
}

/**
 * 获取用户模型配置
 */
export const getUserConfig = (): http<UserModelConfig> => {
  return request.get('/ai/user/config')
}

/**
 * 保存用户模型配置
 */
export const saveUserConfig = (config: UserModelConfig): http<void> => {
  return request.post('/ai/user/config', config)
}

/**
 * 删除用户模型配置
 */
export const deleteUserConfig = (): http<void> => {
  return request.delete('/ai/user/config')
}

/**
 * 测试API连接
 */
export const testConnection = (testRequest: TestConnectionRequest): http<boolean> => {
  return request.post('/ai/user/config/test', testRequest)
}

/**
 * 切换配置启用状态
 */
export const toggleConfig = (enabled: number): http<void> => {
  return request.post('/ai/user/config/toggle?enabled=' + enabled)
}

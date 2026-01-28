/**
 * SSE (Server-Sent Events) 客户端封装
 * 用于接收 AI 流式输出
 */
export class SSEClient {
  constructor(url, options = {}) {
    this.url = url
    this.options = {
      onMessage: null,      // 内容分块回调 (content, type)
      onStep: null,         // 步骤回调 (stepData)
      onComplete: null,     // 完成回调 (resultData)
      onError: null,        // 错误回调 (errorMessage)
      onOpen: null,         // 连接成功回调
      ...options
    }
    this.eventSource = null
    this.isAborted = false
    this.retryCount = 0
    this.maxRetries = 3
  }

  connect() {
    const token = localStorage.getItem('token')
    const fullUrl = this.url + (token ? '?token=' + token : '')

    try {
      this.eventSource = new EventSource(fullUrl)
      this.isAborted = false
    } catch (e) {
      this.options.onError?.('无法建立连接: ' + e.message)
      return this
    }

    this.eventSource.onopen = () => {
      this.retryCount = 0
      this.options.onOpen?.()
    }

    this.eventSource.addEventListener('step_start', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'start', ...data })
      } catch (e) {
        console.error('解析 step_start 消息失败', e)
      }
    })

    this.eventSource.addEventListener('step_progress', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'progress', ...data })
      } catch (e) {
        console.error('解析 step_progress 消息失败', e)
      }
    })

    this.eventSource.addEventListener('step_complete', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'complete', ...data })
      } catch (e) {
        console.error('解析 step_complete 消息失败', e)
      }
    })

    this.eventSource.addEventListener('content_chunk', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onMessage?.(data.content, 'chunk')
      } catch (e) {
        console.error('解析 content_chunk 消息失败', e)
      }
    })

    this.eventSource.addEventListener('done', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onComplete?.(data)
        this.close()
      } catch (e) {
        console.error('解析 done 消息失败', e)
      }
    })

    this.eventSource.addEventListener('error', (event) => {
      try {
        const data = event.data ? JSON.parse(event.data) : {}
        const errorMsg = data.content || data.message || '服务器错误'
        this.options.onError?.(errorMsg)
      } catch (e) {
        this.options.onError?.('未知错误')
      }
      this.close()
    })

    this.eventSource.onerror = (error) => {
      if (!this.isAborted) {
        console.warn('SSE 连接中断，正在重连...')
        this.retryCount++
        if (this.retryCount > this.maxRetries) {
          this.options.onError?.('连接失败，请检查网络')
          this.close()
        }
      }
    }

    return this
  }

  abort() {
    this.isAborted = true
    this.close()
  }

  close() {
    if (this.eventSource) {
      this.eventSource.close()
      this.eventSource = null
    }
  }

  getReadyState() {
    return this.eventSource ? this.eventSource.readyState : 0
  }

  isConnected() {
    return this.eventSource && this.eventSource.readyState === 1
  }
}

export function createSSEConnection(url, options) {
  return new SSEClient(url, options).connect()
}

/**
 * POST 请求的 SSE 流式处理
 * EventSource 只支持 GET，这个函数使用 fetch 处理 POST 请求的流式响应
 *
 * @param {string} url - POST SSE 端点 URL
 * @param {object} data - POST 数据
 * @param {object} options - 配置选项
 * @returns {object} 包含 abort 方法的控制器
 *
 * @example
 * const controller = postStream('/api/ai/stream/rag/ask', { question: 'xxx' }, {
 *   onStep: (step) => console.log('步骤:', step),
 *   onMessage: (content) => console.log('内容:', content),
 *   onComplete: (result) => console.log('完成:', result),
 *   onError: (error) => console.error('错误:', error)
 * })
 */
export function postStream(url, data, options = {}) {
  const {
    onStep = null,
    onMessage = null,
    onComplete = null,
    onError = null,
    onOpen = null
  } = options

  let aborted = false
  let reader = null

  const token = localStorage.getItem('token')
  const fullUrl = url + (token ? '?token=' + token : '')

  fetch(fullUrl, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': token ? 'Bearer ' + token : ''
    },
    body: JSON.stringify(data)
  })
  .then(async response => {
    if (!response.ok) {
      throw new Error('请求失败: ' + response.status)
    }

    onOpen?.()

    reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (!aborted) {
      const { done, value } = await reader.read()

      if (done) break

      buffer += decoder.decode(value, { stream: true })

      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (!line.trim() || !line.startsWith('data:')) continue

        try {
          const jsonStr = line.substring(5).trim()
          if (!jsonStr) continue

          const eventData = JSON.parse(jsonStr)
          const type = eventData.type

          switch (type) {
            case 'STEP_START':
            case 'STEP_PROGRESS':
            case 'STEP_COMPLETE':
              onStep?.(eventData)
              break
            case 'STEP_MESSAGE':
              onStep?.({ type: 'message', ...eventData })
              break
            case 'CONTENT_CHUNK':
              onMessage?.(eventData.content, 'chunk')
              break
            case 'DONE':
              onComplete?.(eventData.data || eventData)
              aborted = true
              break
            case 'ERROR':
              onError?.(eventData.content || eventData.message || '服务器错误')
              aborted = true
              break
          }
        } catch (e) {
          console.error('解析 SSE 消息失败:', line, e)
        }
      }
    }
  })
  .catch(error => {
    if (!aborted && onError) {
      onError(error.message || '网络错误')
    }
  })
  .finally(() => {
    reader?.cancel()
  })

  return {
    abort: () => {
      aborted = true
      reader?.cancel()
    }
  }
}

export default SSEClient

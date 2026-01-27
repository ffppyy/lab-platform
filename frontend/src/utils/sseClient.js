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

  /**
   * 建立连接
   */
  connect() {
    // 从 localStorage 获取 token
    const token = localStorage.getItem('token')
    const fullUrl = `${this.url}${token ? `?token=${token}` : ''}`

    try {
      this.eventSource = new EventSource(fullUrl)
      this.isAborted = false
    } catch (e) {
      this.options.onError?.('无法建立连接: ' + e.message)
      return this
    }

    // 连接成功
    this.eventSource.onopen = () => {
      this.retryCount = 0
      this.options.onOpen?.()
    }

    // 监听步骤开始事件
    this.eventSource.addEventListener('step_start', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'start', ...data })
      } catch (e) {
        console.error('解析 step_start 消息失败', e)
      }
    })

    // 监听步骤进度事件
    this.eventSource.addEventListener('step_progress', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'progress', ...data })
      } catch (e) {
        console.error('解析 step_progress 消息失败', e)
      }
    })

    // 监听步骤完成事件
    this.eventSource.addEventListener('step_complete', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onStep?.({ type: 'complete', ...data })
      } catch (e) {
        console.error('解析 step_complete 消息失败', e)
      }
    })

    // 监听内容分块事件
    this.eventSource.addEventListener('content_chunk', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onMessage?.(data.content, 'chunk')
      } catch (e) {
        console.error('解析 content_chunk 消息失败', e)
      }
    })

    // 监听完成事件
    this.eventSource.addEventListener('done', (event) => {
      try {
        const data = JSON.parse(event.data)
        this.options.onComplete?.(data)
        this.close()
      } catch (e) {
        console.error('解析 done 消息失败', e)
      }
    })

    // 监听错误事件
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

    // 通用错误处理
    this.eventSource.onerror = (error) => {
      if (!this.isAborted) {
        // EventSource 会自动重连，这里只记录日志
        console.warn('SSE 连接中断，正在重连...')

        // 如果重连次数过多，则报告错误
        this.retryCount++
        if (this.retryCount > this.maxRetries) {
          this.options.onError?.('连接失败，请检查网络')
          this.close()
        }
      }
    }

    return this
  }

  /**
   * 中断连接
   */
  abort() {
    this.isAborted = true
    this.close()
  }

  /**
   * 关闭连接
   */
  close() {
    if (this.eventSource) {
      this.eventSource.close()
      this.eventSource = null
    }
  }

  /**
   * 获取连接状态
   */
  getReadyState() {
    return this.eventSource ? this.eventSource.readyState : 0 // 0=CONNECTING, 1=OPEN, 2=CLOSED
  }

  /**
   * 是否已连接
   */
  isConnected() {
    return this.eventSource && this.eventSource.readyState === 1
  }
}

/**
 * 创建 SSE 连接的工厂函数
 *
 * @param {string} url - SSE 端点 URL
 * @param {object} options - 配置选项
 * @returns {SSEClient} SSE 客户端实例
 *
 * @example
 * const client = createSSEConnection('/api/ai/stream/code/improve', {
 *   onStep: (step) => console.log('步骤:', step),
 *   onMessage: (content) => console.log('内容:', content),
 *   onComplete: (result) => console.log('完成:', result),
 *   onError: (error) => console.error('错误:', error)
 * })
 */
export function createSSEConnection(url, options) {
  return new SSEClient(url, options).connect()
}

/**
 * 发送 POST 请求并建立 SSE 连接的组合方法
 * 用于需要先发送请求数据再接收流式响应的场景
 *
 * @param {string} postUrl - POST 请求 URL
 * @param {object} data - POST 数据
 * @param {string} sseUrl - SSE 端点 URL
 * @param {object} sseOptions - SSE 配置选项
 * @returns {Promise<SSEClient>} SSE 客户端实例
 */
export async function postWithStream(postUrl, data, sseUrl, sseOptions) {
  // 先发送 POST 请求
  const response = await fetch(postUrl, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${localStorage.getItem('token')}`
    },
    body: JSON.stringify(data)
  })

  if (!response.ok) {
    throw new Error(`请求失败: ${response.status}`)
  }

  // 然后建立 SSE 连接
  const client = new SSEClient(sseUrl, sseOptions)
  return client.connect()
}

export default SSEClient

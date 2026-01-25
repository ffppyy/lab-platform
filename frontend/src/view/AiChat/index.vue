<script setup lang="ts">
/**
 * AI助手 - 聊天界面
 * 支持多会话管理、系统prompt、流式输出
 */
import { ref, reactive, nextTick, onMounted, onUnmounted, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ChatDotRound,
  Delete,
  Plus,
  Loading,
  Clock,
  Document,
  Close,
  Edit,
  Check,
  Cpu
} from '@element-plus/icons-vue'
import { aiChatAPI } from '@/api/AiChat'
import { useUserStore } from '@/stores/User'
import type { ChatMessage, ChatRequestMessage } from '@/types/AiChat'

// 用户信息
const userStore = useUserStore()
const userAvatar = computed(() => userStore.userInfo?.avatar || '')

// Hero 背景图 - AI/科技风格
const heroImage = 'https://images.unsplash.com/photo-1677442136019-21780ecad995?w=1920&q=80'

// 系统Prompt预设
const SYSTEM_PROMPT = `你是一个友好、专业的AI助手，隶属于实验室协作平台。你的职责是：
1. 帮助用户解答技术问题、编程问题
2. 协助撰写文档、论文摘要
3. 提供学术研究建议
4. 解释复杂的科学概念

请用简洁、专业的语言回答问题。如果不确定答案，请诚实说明。`

// 本地会话类型（前端使用）
interface LocalSession {
  id: number
  title: string
  messages: ChatMessage[]
  createdAt: string
  updatedAt: string
}

// 当前会话ID
const currentSessionId = ref<number>(0)

// 会话列表
const sessions = ref<LocalSession[]>([])

// 当前会话的消息
const messages = computed(() => {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  return session?.messages || []
})

// 输入内容
const inputContent = ref('')

// 是否正在加载
const loading = ref(false)

// 会话列表加载中
const sessionsLoading = ref(false)

// 消息容器引用
const messagesContainer = ref<HTMLElement | null>(null)

// 当前请求控制器
let currentController: AbortController | null = null

// 打字机效果相关
let typewriterBuffer: string[] = []  // 待显示字符缓冲区
let typewriterTimer: number | null = null  // 打字机定时器
let currentAiMessage: ChatMessage | null = null  // 当前正在输出的AI消息
const TYPEWRITER_SPEED = 30  // 打字速度（毫秒/字符）

// 打字机效果：逐字显示
const startTypewriter = () => {
  if (typewriterTimer) return  // 已经在运行

  typewriterTimer = window.setInterval(() => {
    if (typewriterBuffer.length > 0 && currentAiMessage) {
      // 每次取出1-2个字符，让效果更自然
      const chars = typewriterBuffer.splice(0, Math.random() > 0.7 ? 2 : 1).join('')
      currentAiMessage.content += chars
      scrollToBottom()
    } else if (!loading.value && typewriterBuffer.length === 0) {
      // 响应结束且缓冲区为空，停止定时器
      stopTypewriter()
    }
  }, TYPEWRITER_SPEED)
}

// 停止打字机
const stopTypewriter = () => {
  if (typewriterTimer) {
    clearInterval(typewriterTimer)
    typewriterTimer = null
  }
}

// 快速输出剩余内容
const flushTypewriterBuffer = () => {
  if (currentAiMessage && typewriterBuffer.length > 0) {
    currentAiMessage.content += typewriterBuffer.join('')
    typewriterBuffer = []
    scrollToBottom()
  }
  stopTypewriter()
}

// 正在编辑的会话
const editingSessionId = ref<number | null>(null)
const editingTitle = ref('')

// 侧边栏折叠状态
const sidebarCollapsed = ref(false)

// 生成唯一ID
const generateId = () => `${Date.now()}_${Math.random().toString(36).substr(2, 9)}`

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 加载会话列表（从后端）
const loadSessions = async () => {
  sessionsLoading.value = true
  try {
    const res = await aiChatAPI.getSessions()
    if (res.code === 200 && res.data) {
      sessions.value = res.data.map(s => ({
        id: s.id,
        title: s.title,
        messages: s.messages ? JSON.parse(s.messages) : [],
        createdAt: s.createdAt,
        updatedAt: s.updatedAt
      }))
      // 加载最近的会话
      if (sessions.value.length > 0 && !currentSessionId.value) {
        currentSessionId.value = sessions.value[0].id
      }
    }
  } catch (e) {
    console.error('Failed to load sessions:', e)
  } finally {
    sessionsLoading.value = false
  }
}

// 保存当前会话到后端
const saveCurrentSession = async () => {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  if (!session) return

  try {
    await aiChatAPI.updateSession(session.id, {
      title: session.title,
      messages: JSON.stringify(session.messages)
    })
  } catch (e) {
    console.error('Failed to save session:', e)
  }
}

// 创建新会话
const createSession = async () => {
  try {
    const res = await aiChatAPI.createSession('新对话')
    if (res.code === 200 && res.data) {
      const newSession: LocalSession = {
        id: res.data.id,
        title: res.data.title,
        messages: [],
        createdAt: res.data.createdAt,
        updatedAt: res.data.updatedAt
      }
      sessions.value.unshift(newSession)
      currentSessionId.value = newSession.id
    }
  } catch (e) {
    console.error('Failed to create session:', e)
    ElMessage.error('创建对话失败')
  }
}

// 切换会话
const switchSession = (sessionId: number) => {
  if (loading.value) {
    ElMessage.warning('请等待当前对话完成')
    return
  }
  currentSessionId.value = sessionId
  scrollToBottom()
}

// 删除会话
const deleteSession = async (sessionId: number) => {
  try {
    await ElMessageBox.confirm('确定删除这个对话吗？', '提示', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await aiChatAPI.deleteSession(sessionId)
    if (res.code === 200) {
      const index = sessions.value.findIndex(s => s.id === sessionId)
      if (index > -1) {
        sessions.value.splice(index, 1)
        // 如果删除的是当前会话，切换到第一个会话
        if (currentSessionId.value === sessionId) {
          currentSessionId.value = sessions.value[0]?.id || 0
        }
        ElMessage.success('已删除')
      }
    }
  } catch {
    // 取消删除
  }
}

// 开始编辑会话标题
const startEditTitle = (session: LocalSession) => {
  editingSessionId.value = session.id
  editingTitle.value = session.title
}

// 保存会话标题
const saveTitle = async () => {
  if (!editingSessionId.value) return
  const session = sessions.value.find(s => s.id === editingSessionId.value)
  if (session && editingTitle.value.trim()) {
    session.title = editingTitle.value.trim()
    await saveCurrentSession()
  }
  editingSessionId.value = null
}

// 取消编辑
const cancelEditTitle = () => {
  editingSessionId.value = null
}

// 根据第一条消息自动生成标题
const autoGenerateTitle = async (content: string) => {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  if (session && session.title === '新对话') {
    session.title = content.slice(0, 20) + (content.length > 20 ? '...' : '')
  }
}

// 发送消息
const sendMessage = async () => {
  const content = inputContent.value.trim()
  if (!content || loading.value) return

  // 确保有当前会话
  if (!currentSessionId.value) {
    await createSession()
  }

  const session = sessions.value.find(s => s.id === currentSessionId.value)
  if (!session) return

  // 自动生成标题
  if (session.messages.length === 0) {
    await autoGenerateTitle(content)
  }

  // 添加用户消息
  const userMessage: ChatMessage = {
    id: generateId(),
    role: 'user',
    content,
    timestamp: Date.now()
  }
  session.messages.push(userMessage)
  inputContent.value = ''
  scrollToBottom()

  // 添加AI消息占位
  const aiMessage: ChatMessage = {
    id: generateId(),
    role: 'assistant',
    content: '',
    timestamp: Date.now(),
    loading: true
  }
  session.messages.push(aiMessage)
  scrollToBottom()

  loading.value = true
  session.updatedAt = new Date().toISOString()

  // 准备请求消息（包含系统prompt和历史上下文）
  const requestMessages: ChatRequestMessage[] = [
    { role: 'system', content: SYSTEM_PROMPT },
    ...session.messages
      .filter(m => !m.loading)
      .slice(-10)
      .map(m => ({
        role: m.role,
        content: m.content
      }))
  ]

  // 初始化打字机
  currentAiMessage = aiMessage
  typewriterBuffer = []
  startTypewriter()

  // 发起流式请求
  currentController = aiChatAPI.streamChat(
    requestMessages,
    (chunk) => {
      // 将收到的内容加入缓冲区
      typewriterBuffer.push(...chunk.split(''))
    },
    async () => {
      // 等待打字机输出完成
      await new Promise<void>(resolve => {
        const checkBuffer = setInterval(() => {
          if (typewriterBuffer.length === 0) {
            clearInterval(checkBuffer)
            resolve()
          }
        }, 50)
        // 最多等待3秒，然后强制输出
        setTimeout(() => {
          clearInterval(checkBuffer)
          flushTypewriterBuffer()
          resolve()
        }, 3000)
      })

      aiMessage.loading = false
      loading.value = false
      currentController = null
      currentAiMessage = null
      stopTypewriter()
      await saveCurrentSession()
    },
    (error) => {
      flushTypewriterBuffer()
      aiMessage.content = `抱歉，发生了错误：${error}`
      aiMessage.loading = false
      loading.value = false
      currentController = null
      currentAiMessage = null
      ElMessage.error('AI响应失败，请重试')
    }
  )
}

// 停止生成
const stopGeneration = async () => {
  if (currentController) {
    currentController.abort()
    currentController = null
    loading.value = false

    // 停止打字机并输出剩余内容
    flushTypewriterBuffer()
    currentAiMessage = null

    const session = sessions.value.find(s => s.id === currentSessionId.value)
    if (session) {
      const lastMessage = session.messages[session.messages.length - 1]
      if (lastMessage && lastMessage.loading) {
        lastMessage.loading = false
        if (!lastMessage.content) {
          lastMessage.content = '（已停止生成）'
        }
      }
      await saveCurrentSession()
    }
  }
}

// 清空当前对话
const clearCurrentChat = async () => {
  if (loading.value) {
    await stopGeneration()
  }

  const session = sessions.value.find(s => s.id === currentSessionId.value)
  if (session) {
    session.messages = []
    session.title = '新对话'
    await saveCurrentSession()
    ElMessage.success('对话已清空')
  }
}

// 格式化时间
const formatTime = (timestamp: string | number): string => {
  const date = new Date(timestamp)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
  return date.toLocaleDateString('zh-CN')
}

const formatMessageTime = (timestamp: number): string => {
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

// 初始化
onMounted(async () => {
  await loadSessions()
  if (sessions.value.length === 0) {
    await createSession()
  }
  scrollToBottom()
})

// 组件卸载时清理
onUnmounted(() => {
  if (currentController) {
    currentController.abort()
  }
  stopTypewriter()
})

// 按键处理
const handleKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">AI 助手</div>
      <div class="info">
        <span><el-icon><ChatDotRound /></el-icon> 智能对话</span>
        <span><el-icon><Cpu /></el-icon> DeepSeek 驱动</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="ai-chat-page">
    <!-- 侧边栏 - 会话列表 -->
    <div class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-header">
        <div class="sidebar-title" v-show="!sidebarCollapsed">
          <el-icon><ChatDotRound /></el-icon>
          <span>对话历史</span>
        </div>
        <el-button
          type="primary"
          size="small"
          @click="createSession"
        >
          <span v-show="!sidebarCollapsed">新对话</span>
        </el-button>
      </div>

      <div class="session-list" v-show="!sidebarCollapsed" v-loading="sessionsLoading">
        <div
          v-for="session in sessions"
          :key="session.id"
          class="session-item"
          :class="{ active: session.id === currentSessionId }"
          @click="switchSession(session.id)"
        >
          <div class="session-content">
            <!-- 编辑模式 -->
            <template v-if="editingSessionId === session.id">
              <el-input
                v-model="editingTitle"
                size="small"
                @click.stop
                @keyup.enter="saveTitle"
                @keyup.esc="cancelEditTitle"
              />
              <div class="edit-actions">
                <el-icon class="action-icon save" @click.stop="saveTitle"><Check /></el-icon>
                <el-icon class="action-icon cancel" @click.stop="cancelEditTitle"><Close /></el-icon>
              </div>
            </template>
            <!-- 显示模式 -->
            <template v-else>
              <div class="session-info">
                <el-icon class="session-icon"><Document /></el-icon>
                <span class="session-title">{{ session.title }}</span>
              </div>
              <div class="session-meta">
                <el-icon><Clock /></el-icon>
                <span>{{ formatTime(session.updatedAt) }}</span>
              </div>
              <div class="session-actions">
                <el-icon class="action-icon" @click.stop="startEditTitle(session)"><Edit /></el-icon>
                <el-icon class="action-icon delete" @click.stop="deleteSession(session.id)"><Delete /></el-icon>
              </div>
            </template>
          </div>
        </div>

        <div v-if="sessions.length === 0" class="empty-sessions">
          <p>暂无对话记录</p>
        </div>
      </div>

      <!-- 折叠按钮 -->
      <div class="collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
        <el-icon :style="{ transform: sidebarCollapsed ? 'rotate(180deg)' : '' }">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M15 18l-6-6 6-6"/>
          </svg>
        </el-icon>
      </div>
    </div>

    <!-- 主聊天区域 -->
    <div class="chat-main">
      <!-- 聊天容器 -->
      <div class="chat-container">
        <!-- 头部 -->
        <div class="chat-header">
          <div class="header-left">
            <div class="header-title">
              <el-icon :size="24" color="#539dfd"><ChatDotRound /></el-icon>
              <span>AI 智能助手</span>
            </div>
            <div class="header-subtitle">由 DeepSeek 驱动 · 支持多轮对话</div>
          </div>
          <el-button
            type="danger"
            :icon="Delete"
            size="small"
            plain
            @click="clearCurrentChat"
          >
            清空对话
          </el-button>
        </div>

        <!-- 消息列表 -->
        <div ref="messagesContainer" class="messages-container">
          <!-- 欢迎消息 -->
          <div v-if="messages.length === 0" class="welcome-message">
            <div class="welcome-title">你好，我是实验室 AI 助手</div>
            <div class="welcome-desc">我可以帮你解答技术问题、撰写文档、提供研究建议</div>
            <div class="welcome-tips">
              <div class="tip-item" @click="inputContent = '帮我解释一下机器学习的基本原理'">
                <iconpark-icon name="brain" />
                <span>解释机器学习原理</span>
              </div>
              <div class="tip-item" @click="inputContent = '帮我写一段Python代码实现快速排序'">
                <iconpark-icon name="code" />
                <span>编写代码示例</span>
              </div>
              <div class="tip-item" @click="inputContent = '如何撰写一篇高质量的学术论文？'">
                <iconpark-icon name="paper" />
                <span>学术写作建议</span>
              </div>
            </div>
          </div>

          <!-- 消息列表 -->
          <template v-else>
            <div
              v-for="message in messages"
              :key="message.id"
              class="message-item"
              :class="message.role"
            >
              <div class="message-avatar">
                <el-avatar v-if="message.role === 'user'" :size="38" :src="userAvatar" class="user-avatar">
                  {{ userStore.userInfo?.nickname?.charAt(0) || '我' }}
                </el-avatar>
                <div v-else class="ai-avatar-emoji">🤖</div>
              </div>
              <div class="message-content">
                <div class="message-header">
                  <span class="message-role">{{ message.role === 'user' ? '我' : 'AI助手' }}</span>
                  <span class="message-time">{{ formatMessageTime(message.timestamp) }}</span>
                </div>
                <div class="message-bubble">
                  <template v-if="message.loading && !message.content">
                    <span class="loading-dots">
                      <span></span>
                      <span></span>
                      <span></span>
                    </span>
                  </template>
                  <template v-else>
                    <div class="message-text">
                      <span v-html="message.content.replace(/\n/g, '<br>')"></span>
                      <span v-if="message.loading && message.role === 'assistant'" class="typing-cursor">|</span>
                    </div>
                  </template>
                </div>
              </div>
            </div>
          </template>
        </div>

        <!-- 输入区域 -->
        <div class="input-container">
          <div class="input-wrapper">
            <el-input
              v-model="inputContent"
              type="textarea"
              :rows="1"
              :autosize="{ minRows: 1, maxRows: 5 }"
              placeholder="输入你的问题，按 Enter 发送..."
              :disabled="loading"
              @keydown="handleKeydown"
            />
            <el-button
              v-if="loading"
              type="danger"
              @click="stopGeneration"
              class="send-btn"
            >
              <el-icon><Close /></el-icon>
              <span>停止</span>
            </el-button>
            <el-button
              v-else
              type="primary"
              :disabled="!inputContent.trim()"
              @click="sendMessage"
              class="send-btn"
            >
              <span>发送</span>
            </el-button>
          </div>
          <div class="input-hint">
            <span>Enter 发送 · Shift+Enter 换行</span>
            <span v-if="loading" class="generating">
              <el-icon class="is-loading"><Loading /></el-icon> 正在生成...
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner样式（与其他页面保持一致）
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.35);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 12px;
    font-weight: 400;

    span {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      margin: 0 10px;
      color: #fff;

      .el-icon {
        padding: 4px;
        border-radius: 50%;
        color: #fff;
        font-size: 14px;
      }

      &:nth-child(1) .el-icon {
        background-color: #539dfd;
      }

      &:nth-child(2) .el-icon {
        background-color: #22c55e;
      }
    }
  }
}

.ai-chat-page {
  display: flex;
  height: 650px;
  background: #f5f7fa;
  padding: 20px 40px;
  gap: 20px;
  max-width: 1400px;
  margin: 0 auto;
}

// 侧边栏
.sidebar {
  width: 280px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  transition: width 0.3s ease;
  position: relative;
  overflow: hidden;

  &.collapsed {
    width: 60px;

    .sidebar-header {
      padding: 15px 10px;
      justify-content: center;
    }
  }
}

.sidebar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px;
  border-bottom: 1px solid $borderColor;

  .sidebar-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 600;
    color: $textColor;

    .el-icon {
      color: $color;
    }
  }
}

.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
}

.session-item {
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 6px;

  &:hover {
    background: #f5f7fa;

    .session-actions {
      opacity: 1;
    }
  }

  &.active {
    background: rgba(83, 157, 253, 0.1);
    border-left: 3px solid $color;

    .session-title {
      color: $color;
    }
  }

  .session-content {
    position: relative;
  }

  .session-info {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 4px;

    .session-icon {
      color: #999;
      font-size: 14px;
    }

    .session-title {
      font-size: 14px;
      color: $textColor;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      flex: 1;
    }
  }

  .session-meta {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #999;
    padding-left: 22px;

    .el-icon {
      font-size: 12px;
    }
  }

  .session-actions {
    position: absolute;
    right: 0;
    top: 0;
    display: flex;
    gap: 8px;
    opacity: 0;
    transition: opacity 0.2s;

    .action-icon {
      font-size: 14px;
      color: #999;
      cursor: pointer;
      padding: 4px;
      border-radius: 4px;
      transition: all 0.2s;

      &:hover {
        color: $color;
        background: rgba(83, 157, 253, 0.1);
      }

      &.delete:hover {
        color: #e74c3c;
        background: rgba(231, 76, 60, 0.1);
      }

      &.save {
        color: #22c55e;
      }

      &.cancel {
        color: #999;
      }
    }
  }

  .edit-actions {
    display: flex;
    gap: 4px;
    margin-top: 8px;
    justify-content: flex-end;
  }
}

.empty-sessions {
  text-align: center;
  color: #999;
  padding: 30px;
  font-size: 14px;
}

.collapse-btn {
  position: absolute;
  right: -12px;
  top: 50%;
  transform: translateY(-50%);
  width: 24px;
  height: 24px;
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 10;
  transition: all 0.2s;

  &:hover {
    background: $color;
    border-color: $color;
    color: #fff;
  }

  .el-icon {
    font-size: 14px;
    transition: transform 0.3s;
  }
}

// 主聊天区域
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-container {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  height: 100%;
}

// 头部
.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid $borderColor;
  background: rgba(83, 157, 253, 0.05);

  .header-left {
    .header-title {
      display: flex;
      align-items: center;
      gap: 10px;
      font-size: 18px;
      font-weight: 600;
      color: $textColor;
    }

    .header-subtitle {
      font-size: 12px;
      color: #999;
      margin-top: 4px;
      padding-left: 34px;
    }
  }
}

// 消息容器
.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #fafbfc;
}

// 欢迎消息
.welcome-message {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  padding: 40px;

  .welcome-icon {
    width: 80px;
    height: 80px;
    background: $color;
    border-radius: 20px;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 24px;
    color: #fff;
    box-shadow: 0 8px 24px rgba(83, 157, 253, 0.3);
  }

  .welcome-title {
    font-size: 24px;
    font-weight: 600;
    color: $textColor;
    margin-bottom: 8px;
  }

  .welcome-desc {
    font-size: 14px;
    color: #666;
    margin-bottom: 32px;
  }

  .welcome-tips {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
    justify-content: center;

    .tip-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 20px;
      background: #fff;
      border: 1px solid $borderColor;
      border-radius: 25px;
      font-size: 14px;
      color: #666;
      cursor: pointer;
      transition: all 0.3s;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);

      .el-icon {
        color: $color;
      }

      &:hover {
        color: $color;
        border-color: $color;
        background: rgba(83, 157, 253, 0.05);
        transform: translateY(-2px);
        box-shadow: 0 4px 12px rgba(83, 157, 253, 0.15);
      }
    }
  }
}

// 消息项
.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;

  &.user {
    flex-direction: row-reverse;

    .message-content {
      align-items: flex-end;
    }

    .message-header {
      flex-direction: row-reverse;
    }

    .message-bubble {
      background: $color;
      color: #fff;
      border-radius: 18px 18px 4px 18px;
    }
  }

  &.assistant {
    .message-bubble {
      background: #fff;
      color: $textColor;
      border-radius: 18px 18px 18px 4px;
      border: 1px solid $borderColor;
    }
  }
}

.message-avatar {
  flex-shrink: 0;

  .user-avatar {
    background: $color;
    color: #fff;
    font-weight: 600;
    font-size: 14px;
  }

  .ai-avatar-emoji {
    width: 38px;
    height: 38px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
  }
}

.message-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-width: 70%;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 4px;

  .message-role {
    font-size: 13px;
    font-weight: 500;
    color: $textColor;
  }

  .message-time {
    font-size: 12px;
    color: #999;
  }
}

.message-bubble {
  padding: 14px 18px;
  font-size: 14px;
  line-height: 1.7;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

  .message-text {
    word-break: break-word;
    white-space: pre-wrap;

    .typing-cursor {
      display: inline-block;
      color: $color;
      font-weight: bold;
      animation: blink 0.8s infinite;
      margin-left: 2px;
    }
  }
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

// 加载动画
.loading-dots {
  display: inline-flex;
  gap: 4px;
  padding: 4px 0;

  span {
    width: 8px;
    height: 8px;
    background: #999;
    border-radius: 50%;
    animation: bounce 1.4s infinite ease-in-out both;

    &:nth-child(1) { animation-delay: -0.32s; }
    &:nth-child(2) { animation-delay: -0.16s; }
  }
}

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
}

// 输入区域
.input-container {
  padding: 16px 20px;
  border-top: 1px solid $borderColor;
  background: #fff;
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;

  .el-textarea {
    flex: 1;

    :deep(.el-textarea__inner) {
      border-radius: 24px;
      padding: 12px 20px;
      resize: none;
      box-shadow: none;
      border: 2px solid $borderColor;
      font-size: 14px;
      transition: all 0.2s;

      &:focus {
        border-color: $color;
        box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.1);
      }
    }
  }

  .send-btn {
    flex-shrink: 0;
    height: 40px;
    padding: 0 20px;
    border-radius: 20px;
    font-size: 14px;

    .el-icon {
      margin-right: 4px;
    }
  }
}

.input-hint {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #999;
  margin-top: 8px;
  padding: 0 8px;

  .generating {
    display: flex;
    align-items: center;
    gap: 4px;
    color: $color;
  }
}

// 响应式
@media (max-width: 900px) {
  .ai-chat-page {
    padding: 10px;
  }

  .sidebar {
    display: none;
  }

  .message-content {
    max-width: 85%;
  }

  .welcome-tips {
    flex-direction: column;

    .tip-item {
      width: 100%;
      justify-content: center;
    }
  }
}
</style>

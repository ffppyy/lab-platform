<template>
  <div class="agent-panel">
    <div class="panel-header">
      <el-icon :size="24" color="#409eff"><MagicStick /></el-icon>
      <span class="title">超级智能体</span>
      <span class="subtitle">统一问答 + 代码改进</span>
    </div>

    <div class="chat-container">
      <div ref="messagesRef" class="messages-list">
        <div v-for="(msg, index) in messages" :key="index" class="message-item" :class="msg.role">
          <div v-if="msg.role === 'user'" class="user-message">
            <div class="message-avatar">
              <el-avatar :size="36" :src="userInfo?.avatar">{{ userInfo?.nickname?.charAt(0) || '?' }}</el-avatar>
            </div>
            <div class="message-content">
              <div class="message-bubble">{{ msg.content }}</div>
              <div v-if="msg.files?.length" class="message-files">
                <el-tag v-for="file in msg.files" :key="file.fileId" size="small" type="info">
                  <el-icon><Document /></el-icon>{{ file.name }}
                </el-tag>
              </div>
            </div>
          </div>

          <div v-else class="ai-message">
            <div class="message-avatar">
              <el-avatar :size="36" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%)">
                <el-icon><MagicStick /></el-icon>
              </el-avatar>
            </div>
            <div class="message-content">
              <div class="message-bubble">
                <div v-if="msg.loading && !msg.content" class="loading-content">
                  <span>AI 正在思考</span>
                  <el-icon class="loading-icon"><Loading /></el-icon>
                </div>
                <div v-else class="text-content" v-html="formatMessage(msg.content)"></div>
                <span v-if="msg.streaming" class="streaming-cursor"></span>

                <!-- 论文选择 -->
                <div v-if="msg.awaitingPaperSelection" class="paper-selection">
                  <div class="selection-title">
                    <el-icon><DocumentChecked /></el-icon>
                    <span>请选择一篇论文作为改进参考：</span>
                  </div>
                  <div class="paper-list">
                    <div
                      v-for="(paper, idx) in msg.papers"
                      :key="paper.id"
                      class="paper-item"
                      :class="{ selected: selectedPaperId === paper.localId }"
                      @click="selectPaper(paper)"
                    >
                      <span class="paper-index">{{ idx + 1 }}</span>
                      <div class="paper-info">
                        <div class="paper-title">{{ paper.title }}</div>
                        <div class="paper-meta">
                          <el-tag size="small" type="info">{{ paper.methodName || '未分类' }}</el-tag>
                          <span class="similarity">相似度 {{ Math.round(paper.similarity * 100) }}%</span>
                        </div>
                      </div>
                      <el-icon v-if="selectedPaperId === paper.localId" class="check-icon" color="#67c23a"><CircleCheck /></el-icon>
                    </div>
                  </div>
                  <el-button type="primary" :disabled="!selectedPaperId" @click="confirmPaperSelection" :loading="confirming">
                    确认选择并继续
                  </el-button>
                </div>

                <!-- 参考来源 -->
                <div v-if="msg.sources?.length && !msg.awaitingPaperSelection" class="message-sources">
                  <div class="sources-title">
                    <el-icon><Document /></el-icon>
                    <span>参考来源</span>
                  </div>
                  <div class="sources-list">
                    <div v-for="(source, idx) in msg.sources" :key="idx" class="source-item">
                      <span class="source-index">{{ idx + 1 }}</span>
                      <span class="source-title">{{ source.title }}</span>
                      <el-tag size="small" type="info">{{ Math.round(source.similarity * 100) }}%</el-tag>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-if="messages.length === 0" class="empty-state">
          <div class="empty-icon"><el-icon :size="64"><ChatDotRound /></el-icon></div>
          <h3>你好，我是超级智能体</h3>
          <p>我可以帮你回答问题、分析代码、改进代码</p>
          <div class="suggestions">
            <div class="suggestion-item" @click="sendSuggestion('什么是注意力机制？')">
              <el-icon><QuestionFilled /></el-icon>
              <span>什么是注意力机制？</span>
            </div>
            <div class="suggestion-item" @click="sendSuggestion('ResNet 的核心创新是什么？')">
              <el-icon><QuestionFilled /></el-icon>
              <span>ResNet 的核心创新是什么？</span>
            </div>
            <div class="suggestion-item">
              <el-icon><Upload /></el-icon>
              <span>上传代码文件，让我帮你改进</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 文件附件区域 -->
      <div v-if="uploadedFiles.length > 0" class="file-attachments">
        <div class="file-list">
          <div v-for="file in uploadedFiles" :key="file.fileId" class="file-item">
            <el-icon class="file-icon"><Document /></el-icon>
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">({{ formatFileSize(file.size) }})</span>
            <el-icon class="file-remove" @click="removeFile(file.fileId)"><Close /></el-icon>
          </div>
        </div>
        <el-button size="small" text @click="clearFiles">清空全部</el-button>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <div class="input-wrapper">
          <input
            ref="fileInputRef"
            type="file"
            multiple
            accept=".py,.js,.ts,.java,.cpp,.c,.h,.cs,.go,.rs"
            style="display: none"
            @change="handleFileSelect"
          >
          <el-button
            :icon="DocumentAdd"
            circle
            size="large"
            class="upload-btn"
            @click="fileInputRef?.click()"
          />
          <el-input
            v-model="inputMessage"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            placeholder="输入问题或上传代码文件..."
            @keydown.enter.exact="sendMessage"
            @keydown.enter.shift.prevent="inputMessage += '\n'"
            :disabled="sending"
          />
          <el-button
            type="primary"
            circle
            size="large"
            :loading="sending"
            :disabled="!inputMessage.trim() && uploadedFiles.length === 0"
            @click="sendMessage"
          >
            <el-icon v-if="!sending"><Promotion /></el-icon>
          </el-button>
        </div>
        <div class="input-hint">按 Enter 发送，Shift + Enter 换行 | 支持 .py, .js, .ts 等代码文件</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, onUnmounted } from 'vue'
import {
  ChatDotRound, MagicStick, Document, Loading, Promotion,
  DocumentAdd, Close, DocumentChecked, CircleCheck, QuestionFilled, Upload
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { postStream } from '@/utils/sseClient'
import axios from 'axios'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)

const messagesRef = ref(null)
const fileInputRef = ref(null)
const inputMessage = ref('')
const sending = ref(false)
const messages = ref([])
const uploadedFiles = ref([])
const selectedPaperId = ref(null)
const confirming = ref(false)
let currentStreamController = null
let currentSessionId = null

// 发送消息
const sendMessage = async () => {
  const message = inputMessage.value.trim()
  if ((!message && uploadedFiles.value.length === 0) || sending.value) return

  // 添加用户消息
  const userMsg = {
    role: 'user',
    content: message || '（上传了代码文件）',
    files: uploadedFiles.value.length > 0 ? [...uploadedFiles.value] : undefined
  }
  messages.value.push(userMsg)

  inputMessage.value = ''
  sending.value = true
  const fileIds = uploadedFiles.value.map(f => f.fileId)

  // 清空已上传文件（它们已经随消息发送）
  uploadedFiles.value = []

  const aiMsgIndex = messages.value.length
  const aiMessage = { role: 'assistant', content: '', loading: true, streaming: true }
  messages.value.push(aiMessage)
  await scrollToBottom()

  try {
    const token = localStorage.getItem('token')
    const url = `/api/ai/agent/chat${token ? '?token=' + token : ''}`

    currentStreamController = postStream(url, {
      message: userMsg.content,
      fileIds: fileIds,
      sessionId: currentSessionId
    }, {
      onStep: (step) => {
        const msg = messages.value[aiMsgIndex]
        if (msg && step.type === 'STEP_START') {
          msg.step = step.step
          msg.stepTitle = step.content
        }
      },
      onMessage: (content) => {
        const msg = messages.value[aiMsgIndex]
        if (msg) {
          msg.loading = false
          msg.streaming = true
          // 使用数组更新确保 Vue 响应式追踪
          const updatedMsg = { ...msg, content: (msg.content || '') + content }
          messages.value[aiMsgIndex] = updatedMsg
        }
        scrollToBottom()
      },
      onComplete: (result) => {
        const msg = messages.value[aiMsgIndex]
        if (msg) {
          msg.loading = false
          msg.streaming = false

          // 检查是否需要用户选择论文
          if (result.awaitingPaperSelection) {
            msg.awaitingPaperSelection = true
            msg.papers = result.papers
            currentSessionId = result.sessionId
            selectedPaperId.value = null
          } else {
            msg.sources = result.sources || []
            msg.referencePaper = result.referencePaper
          }
        }
        sending.value = false
        currentStreamController = null
        scrollToBottom()
      },
      onError: (error) => {
        messages.value[aiMsgIndex] = {
          role: 'assistant',
          content: '抱歉，回答失败: ' + error,
          loading: false,
          streaming: false
        }
        sending.value = false
        currentStreamController = null
      }
    })
  } catch (error) {
    console.error('Send error:', error)
    messages.value[aiMsgIndex] = {
      role: 'assistant',
      content: '网络错误，请稍后重试',
      loading: false,
      streaming: false
    }
    sending.value = false
    currentStreamController = null
  }
}

// 处理文件选择
const handleFileSelect = async (event) => {
  const files = Array.from(event.target.files || [])
  if (files.length === 0) return

  const formData = new FormData()
  files.forEach(file => formData.append('files', file))

  try {
    const token = localStorage.getItem('token')
    const response = await axios.post('/api/ai/agent/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    if (response.data.code === 200) {
      uploadedFiles.value.push(...response.data.data.files)
      ElMessage.success(`成功上传 ${response.data.data.count} 个文件`)
    }
  } catch (error) {
    console.error('Upload error:', error)
    ElMessage.error('文件上传失败')
  }

  // 重置 input
  event.target.value = ''
}

// 移除文件
const removeFile = (fileId) => {
  uploadedFiles.value = uploadedFiles.value.filter(f => f.fileId !== fileId)
}

// 清空文件
const clearFiles = () => {
  uploadedFiles.value = []
}

// 选择论文
const selectPaper = (paper) => {
  selectedPaperId.value = paper.localId
}

// 确认论文选择
const confirmPaperSelection = async () => {
  if (!selectedPaperId.value || confirming.value) return

  confirming.value = true

  try {
    const token = localStorage.getItem('token')
    const url = `/api/ai/agent/improve/continue${token ? '?token=' + token : ''}`

    // 移除论文选择的消息，添加新的AI消息
    const aiMsgIndex = messages.value.length
    messages.value.push({
      role: 'assistant',
      content: '',
      loading: true,
      streaming: true
    })
    await scrollToBottom()

    currentStreamController = postStream(url, {
      sessionId: currentSessionId,
      paperId: selectedPaperId.value
    }, {
      onMessage: (content) => {
        const msg = messages.value[aiMsgIndex]
        if (msg) {
          msg.loading = false
          msg.streaming = true
          // 使用数组更新确保 Vue 响应式追踪
          const updatedMsg = { ...msg, content: (msg.content || '') + content }
          messages.value[aiMsgIndex] = updatedMsg
        }
        scrollToBottom()
      },
      onComplete: (result) => {
        const msg = messages.value[aiMsgIndex]
        if (msg) {
          msg.loading = false
          msg.streaming = false
          msg.referencePaper = result.referencePaper
        }
        sending.value = false
        confirming.value = false
        selectedPaperId.value = null
        currentSessionId = null
        currentStreamController = null
        scrollToBottom()
      },
      onError: (error) => {
        messages.value[aiMsgIndex] = {
          role: 'assistant',
          content: '处理失败: ' + error,
          loading: false,
          streaming: false
        }
        sending.value = false
        confirming.value = false
        selectedPaperId.value = null
        currentStreamController = null
      }
    })
  } catch (error) {
    console.error('Confirm error:', error)
    ElMessage.error('确认失败')
    confirming.value = false
  }
}

// 发送建议问题
const sendSuggestion = (text) => {
  inputMessage.value = text
  sendMessage()
}

// 格式化消息
const formatMessage = (content) => {
  if (!content) return ''
  return content
    .replace(/```(\w+)?\n([\s\S]*?)```/g, '<pre><code>$2</code></pre>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/=== ([\s\S]*?) ===/g, '<h4>$1</h4>')
    .replace(/\n/g, '<br>')
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

// 滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

onUnmounted(() => {
  if (currentStreamController) {
    currentStreamController.abort()
    currentStreamController = null
  }
})

onMounted(() => {
  // 初始化
})
</script>

<style scoped lang="scss">
.agent-panel {
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-lg);
  padding: 20px;
  height: 750px;
  display: flex;
  flex-direction: column;
}

.panel-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--vp-c-border);

  .title {
    font-size: 18px;
    font-weight: 600;
    color: var(--vp-c-text-1);
  }

  .subtitle {
    font-size: 13px;
    color: var(--vp-c-text-3);
    margin-left: auto;
  }
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding-top: 16px;
}

.messages-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
  margin-bottom: 12px;
}

.message-item {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }
}

.user-message, .ai-message {
  display: flex;
  gap: 12px;
}

.user-message {
  flex-direction: row-reverse;

  .message-bubble {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: white;
  }
}

.ai-message {
  flex-direction: row;

  .message-bubble {
    background: var(--vp-c-bg-soft);
    border: 1px solid var(--vp-c-border);
  }
}

.message-content {
  max-width: 70%;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;

  .loading-content {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--vp-c-text-2);
  }

  .loading-icon {
    animation: spin 1s linear infinite;
  }

  .text-content {
    color: var(--vp-c-text-1);

    pre {
      background: #1e1e1e;
      color: #d4d4d4;
      padding: 12px;
      border-radius: 6px;
      overflow-x: auto;
      margin: 8px 0;

      code {
        font-family: 'Consolas', 'Monaco', monospace;
        font-size: 13px;
      }
    }

    code {
      background: rgba(0, 0, 0, 0.05);
      padding: 2px 6px;
      border-radius: 4px;
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 13px;
    }

    h4 {
      font-size: 14px;
      font-weight: 600;
      color: var(--vp-c-text-1);
      margin: 12px 0 8px 0;
    }
  }

  .streaming-cursor {
    display: inline-block;
    width: 2px;
    height: 1em;
    background: #667eea;
    margin-left: 2px;
    animation: blink 1s infinite;
    vertical-align: text-bottom;
  }
}

.message-files {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

// 论文选择
.paper-selection {
  margin-top: 16px;
  padding: 16px;
  background: var(--vp-c-bg);
  border-radius: 8px;
  border: 1px solid var(--vp-c-brand-1);

  .selection-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin-bottom: 12px;
  }

  .paper-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-bottom: 12px;
  }

  .paper-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    background: var(--vp-c-bg-soft);
    border-radius: 8px;
    border: 2px solid transparent;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      background: var(--vp-c-brand-soft);
    }

    &.selected {
      border-color: var(--vp-c-brand-1);
      background: var(--vp-c-brand-soft);
    }

    .paper-index {
      width: 24px;
      height: 24px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: var(--vp-c-brand-1);
      color: white;
      border-radius: 50%;
      font-size: 12px;
      font-weight: 600;
      flex-shrink: 0;
    }

    .paper-info {
      flex: 1;
      min-width: 0;
    }

    .paper-title {
      font-size: 13px;
      font-weight: 500;
      color: var(--vp-c-text-1);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .paper-meta {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 4px;

      .similarity {
        font-size: 12px;
        color: var(--vp-c-text-3);
      }
    }

    .check-icon {
      flex-shrink: 0;
    }
  }
}

// 参考来源
.message-sources {
  margin-top: 12px;
  padding: 12px;
  background: var(--vp-c-bg);
  border-radius: 8px;

  .sources-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    font-weight: 600;
    color: var(--vp-c-text-2);
    margin-bottom: 8px;
  }

  .sources-list {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .source-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px;
    background: var(--vp-c-bg-soft);
    border-radius: 6px;

    .source-index {
      width: 20px;
      height: 20px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: var(--vp-c-brand-1);
      color: white;
      border-radius: 50%;
      font-size: 11px;
      font-weight: 600;
    }

    .source-title {
      flex: 1;
      font-size: 12px;
      color: var(--vp-c-text-2);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

// 空状态
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  color: var(--vp-c-text-3);

  .empty-icon {
    margin-bottom: 16px;
    opacity: 0.3;
    color: #667eea;
  }

  h3 {
    font-size: 18px;
    font-weight: 600;
    margin: 0 0 8px 0;
    color: var(--vp-c-text-2);
  }

  p {
    font-size: 14px;
    margin: 0 0 24px 0;
  }

  .suggestions {
    display: flex;
    flex-direction: column;
    gap: 12px;
    align-items: center;
  }

  .suggestion-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 20px;
    background: var(--vp-c-bg-soft);
    border-radius: 24px;
    cursor: pointer;
    transition: all 0.2s ease;
    color: var(--vp-c-text-2);
    font-size: 14px;

    &:hover {
      background: var(--vp-c-brand-soft);
      color: var(--vp-c-brand-1);
      transform: translateY(-2px);
    }
  }
}

// 文件附件区域
.file-attachments {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: var(--vp-c-bg-soft);
  border-radius: 12px;
  margin-bottom: 8px;

  .file-list {
    flex: 1;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .file-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 10px;
    background: var(--vp-c-bg);
    border-radius: 6px;
    font-size: 12px;
    color: var(--vp-c-text-2);

    .file-icon {
      color: #409eff;
    }

    .file-name {
      max-width: 120px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .file-size {
      color: var(--vp-c-text-3);
    }

    .file-remove {
      cursor: pointer;
      color: var(--vp-c-text-3);

      &:hover {
        color: #f56c6c;
      }
    }
  }
}

// 输入区域
.input-area {
  .input-wrapper {
    display: flex;
    gap: 12px;
    align-items: flex-end;

    .upload-btn {
      flex-shrink: 0;
      background: var(--vp-c-bg-soft);

      &:hover {
        background: var(--vp-c-brand-soft);
        color: var(--vp-c-brand-1);
      }
    }

    .el-textarea {
      flex: 1;
    }

    :deep(.el-textarea__inner) {
      border-radius: 24px;
      padding: 12px 16px;
      resize: none;
    }
  }

  .input-hint {
    text-align: right;
    font-size: 12px;
    color: var(--vp-c-text-3);
    margin-top: 6px;
  }
}
</style>

<template>
  <div class="rag-chat-panel">
    <!-- 说明区域 -->
    <div class="panel-intro">
      <el-icon><ChatDotRound /></el-icon>
      <p>
        基于论文库的智能问答系统。AI 会从你上传的论文中检索相关内容，给出准确答案。
        <span v-if="paperCount > 0" class="paper-count">当前库中有 {{ paperCount }} 篇论文</span>
        <span v-else class="no-papers">请先在"论文库"标签页上传论文</span>
      </p>
    </div>

    <!-- 聊天区域 -->
    <div class="chat-container">
      <!-- 消息列表 -->
      <div ref="messagesRef" class="messages-list">
        <div
          v-for="(message, index) in messages"
          :key="index"
          class="message-item"
          :class="message.role"
        >
          <!-- 用户消息 -->
          <div v-if="message.role === 'user'" class="user-message">
            <div class="message-avatar">
              <el-avatar :size="32" :src="userInfo?.avatar">
                {{ userInfo?.nickname?.charAt(0) || '?' }}
              </el-avatar>
            </div>
            <div class="message-content">
              <div class="message-bubble">{{ message.content }}</div>
            </div>
          </div>

          <!-- AI 消息 -->
          <div v-else class="ai-message">
            <div class="message-avatar">
              <el-avatar :size="32" style="background: var(--vp-c-brand-1)">
                <el-icon><MagicStick /></el-icon>
              </el-avatar>
            </div>
            <div class="message-content">
              <div class="message-bubble">
                <div v-if="message.loading" class="loading-content">
                  <span>AI 正在思考</span>
                  <el-icon class="loading-icon"><Loading /></el-icon>
                </div>
                <div v-else class="text-content" v-html="formatMessage(message.content)"></div>
              </div>

              <!-- 引用来源 -->
              <div v-if="message.sources?.length" class="message-sources">
                <div class="sources-title">
                  <el-icon><Document /></el-icon>
                  <span>参考来源</span>
                </div>
                <div class="sources-list">
                  <div
                    v-for="(source, idx) in message.sources"
                    :key="idx"
                    class="source-item"
                    @click="viewSource(source)"
                  >
                    <span class="source-index">{{ idx + 1 }}</span>
                    <span class="source-title">{{ source.title }}</span>
                    <el-tag size="small" type="info">{{ source.similarity }}%</el-tag>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-if="messages.length === 0" class="empty-state">
          <div class="empty-icon">
            <el-icon :size="60"><ChatDotRound /></el-icon>
          </div>
          <h3>开始提问</h3>
          <p>试试问这些问题：</p>
          <div class="suggested-questions">
            <el-button
              v-for="(q, index) in suggestedQuestions"
              :key="index"
              size="small"
              @click="askQuestion(q)"
            >
              {{ q }}
            </el-button>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="chat-input-area">
        <div class="input-wrapper">
          <el-input
            v-model="inputQuestion"
            type="textarea"
            :rows="2"
            :autosize="{ minRows: 1, maxRows: 4 }"
            placeholder="输入你的问题..."
            @keydown.enter.exact="sendMessage"
            @keydown.enter.shift.prevent="inputQuestion += '\n'"
            :disabled="paperCount === 0"
          />
          <el-button
            type="primary"
            circle
            :loading="sending"
            :disabled="!inputQuestion.trim() || paperCount === 0"
            @click="sendMessage"
          >
            <el-icon><Promotion /></el-icon>
          </el-button>
        </div>
        <div class="input-hint">
          按 Enter 发送，Shift + Enter 换行
        </div>
      </div>
    </div>

    <!-- 来源详情对话框 -->
    <el-dialog
      v-model="sourceVisible"
      :title="currentSource?.title"
      width="700px"
    >
      <div v-if="currentSource" class="source-detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="作者">{{ currentSource.authors }}</el-descriptions-item>
          <el-descriptions-item label="发表场所">{{ currentSource.venue }} · {{ currentSource.year }}</el-descriptions-item>
          <el-descriptions-item label="方法">{{ currentSource.methodName }}</el-descriptions-item>
        </el-descriptions>
        <div class="source-abstract">
          <h4>摘要</h4>
          <p>{{ currentSource.abstractText }}</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  MagicStick,
  Document,
  Loading,
  Promotion
} from '@element-plus/icons-vue'
import { aiAPI } from '@/api'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)

const messagesRef = ref(null)
const inputQuestion = ref('')
const sending = ref(false)
const messages = ref([])
const paperCount = ref(0)
const sourceVisible = ref(false)
const currentSource = ref(null)

const suggestedQuestions = [
  '什么是注意力机制？',
  'ResNet 的核心创新是什么？',
  'Transformer 模型有哪些优势？',
  '如何解决梯度消失问题？'
]

// 加载论文数量
const loadPaperCount = async () => {
  try {
    const res = await aiAPI.getPapers()
    if (res.code === 200) {
      paperCount.value = res.data?.length || 0
    }
  } catch (error) {
    console.error('获取论文数量失败:', error)
  }
}

// 发送消息
const sendMessage = async () => {
  const question = inputQuestion.value.trim()
  if (!question || sending.value) return

  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: question
  })

  inputQuestion.value = ''
  sending.value = true

  // 添加 AI 加载消息
  const loadingMsg = {
    role: 'assistant',
    content: '',
    loading: true,
    sources: []
  }
  messages.value.push(loadingMsg)

  await scrollToBottom()

  try {
    const res = await aiAPI.askQuestion(question)

    // 移除加载消息
    messages.value.pop()

    if (res.code === 200) {
      messages.value.push({
        role: 'assistant',
        content: res.data.answer || res.data,
        loading: false,
        sources: res.data.sources || []
      })
    } else {
      messages.value.push({
        role: 'assistant',
        content: '抱歉，回答问题失败：' + (res.msg || '未知错误'),
        loading: false,
        sources: []
      })
    }
  } catch (error) {
    messages.value.pop()
    messages.value.push({
      role: 'assistant',
      content: '抱歉，网络错误，请稍后重试。',
      loading: false,
      sources: []
    })
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

// 快速提问
const askQuestion = (question) => {
  inputQuestion.value = question
  sendMessage()
}

// 滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

// 格式化消息内容
const formatMessage = (content) => {
  if (!content) return ''
  // 简单的换行处理
  return content.replace(/\n/g, '<br>')
}

// 查看来源
const viewSource = async (source) => {
  currentSource.value = source
  sourceVisible.value = true
}

onMounted(() => {
  loadPaperCount()
})
</script>

<style scoped lang="scss">
.rag-chat-panel {
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-lg);
  padding: 24px;
  height: 700px;
  display: flex;
  flex-direction: column;
}

.panel-intro {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);
  margin-bottom: 16px;

  .el-icon {
    font-size: 24px;
    color: var(--vp-c-brand-1);
  }

  p {
    flex: 1;
    margin: 0;
    font-size: 14px;
    color: var(--vp-c-text-2);

    .paper-count {
      color: var(--vp-c-brand-1);
      font-weight: 500;
    }

    .no-papers {
      color: var(--vp-c-warning);
    }
  }
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.messages-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);
  margin-bottom: 16px;
}

.message-item {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }
}

.user-message,
.ai-message {
  display: flex;
  gap: 12px;
}

.user-message {
  flex-direction: row-reverse;

  .message-bubble {
    background: var(--vp-c-brand-1);
    color: white;
  }
}

.ai-message {
  flex-direction: row;

  .message-bubble {
    background: var(--vp-c-bg);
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
  }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.message-sources {
  margin-top: 12px;
  padding: 12px;
  background: var(--vp-c-bg-soft);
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
    background: var(--vp-c-bg);
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      background: var(--vp-c-brand-soft);
    }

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
    opacity: 0.5;
  }

  h3 {
    font-size: 18px;
    font-weight: 600;
    margin: 0 0 8px 0;
    color: var(--vp-c-text-2);
  }

  p {
    font-size: 14px;
    margin: 0 0 20px 0;
  }

  .suggested-questions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    justify-content: center;
  }
}

.chat-input-area {
  .input-wrapper {
    display: flex;
    gap: 12px;
    align-items: flex-end;

    .el-input {
      flex: 1;
    }

    :deep(.el-textarea__inner) {
      border-radius: 24px;
      padding: 12px 16px;
    }
  }

  .input-hint {
    text-align: right;
    font-size: 12px;
    color: var(--vp-c-text-3);
    margin-top: 6px;
  }
}

.source-detail {
  .source-abstract {
    margin-top: 16px;

    h4 {
      font-size: 14px;
      font-weight: 600;
      color: var(--vp-c-text-1);
      margin: 0 0 8px 0;
    }

    p {
      font-size: 13px;
      color: var(--vp-c-text-2);
      line-height: 1.8;
      margin: 0;
    }
  }
}
</style>

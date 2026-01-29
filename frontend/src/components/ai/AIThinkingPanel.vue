<template>
  <div class="ai-thinking-panel" :class="{ 'is-minimized': isMinimized, 'is-complete': isComplete }">
    <!-- 头部：状态和控制 -->
    <div class="thinking-header">
      <div class="status-indicator">
        <div class="spinner" :class="{ 'is-active': isActive, 'is-complete': isComplete }">
          <div class="dot"></div>
        </div>
        <span class="status-text">{{ statusText }}</span>
      </div>
      <div class="header-actions">
        <el-button
          size="small"
          text
          @click="toggleMinimize"
          :icon="isMinimized ? ArrowDown : ArrowUp"
        />
        <el-button
          v-if="canStop && isStreaming"
          size="small"
          type="danger"
          text
          @click="handleStop"
        >
          停止
        </el-button>
        <el-button
          v-if="isComplete"
          size="small"
          text
          @click="handleClose"
        >
          关闭
        </el-button>
      </div>
    </div>

    <!-- 步骤进度 -->
    <div v-if="!isMinimized && currentStep" class="step-progress">
      <div class="step-info">
        <el-icon class="step-icon" :class="{ 'is-spinning': isActive }"><Loading /></el-icon>
        <span class="step-name">{{ currentStep.name }}</span>
        <span v-if="currentStep.description" class="step-desc">
          {{ currentStep.description }}
        </span>
      </div>
      <el-progress
        v-if="currentStep.showProgress"
        :percentage="currentStep.progress || 0"
        :status="currentStep.status"
      />
    </div>

    <!-- 思考内容展示 -->
    <div v-if="!isMinimized && (completedSteps.length || streamingContent || stepMessages.length)" class="thinking-content">
      <!-- 步骤列表 -->
      <div class="steps-timeline">
        <div
          v-for="(step, index) in completedSteps"
          :key="index"
          class="timeline-item completed"
        >
          <div class="timeline-dot"></div>
          <div class="timeline-content">
            <div class="step-header">
              <span class="step-title">{{ step.title }}</span>
              <span v-if="step.description" class="step-desc">{{ step.description }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 步骤消息（如提取文本的字符数等） -->
      <div v-if="stepMessages.length" class="step-messages">
        <div
          v-for="(msg, index) in stepMessages"
          :key="index"
          class="step-message-item"
        >
          <el-icon><InfoFilled /></el-icon>
          <span>{{ msg }}</span>
        </div>
      </div>

      <!-- 流式输出内容 -->
      <div v-if="streamingContent" class="streaming-content">
        <div class="content-header">
          <el-icon><Document /></el-icon>
          <span>AI 分析结果</span>
        </div>
        <div class="content-body">
          <pre class="markdown-body">{{ streamingContent }}</pre>
          <span v-if="isStreaming" class="cursor"></span>
        </div>
      </div>
    </div>

    <!-- 错误提示 -->
    <div v-if="error" class="error-message">
      <el-icon class="error-icon"><Warning /></el-icon>
      <span>{{ error }}</span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ArrowDown, ArrowUp, Loading, Document, Warning, InfoFilled } from '@element-plus/icons-vue'

const props = defineProps({
  // 流式内容
  streamingContent: {
    type: String,
    default: ''
  },
  // 是否正在流式接收
  isStreaming: {
    type: Boolean,
    default: false
  },
  // 当前步骤
  currentStep: {
    type: Object,
    default: null
  },
  // 已完成的步骤列表
  completedSteps: {
    type: Array,
    default: () => []
  },
  // 步骤消息（如"已提取 8234 个字符"）
  stepMessages: {
    type: Array,
    default: () => []
  },
  // 错误信息
  error: {
    type: String,
    default: ''
  },
  // 是否可以停止
  canStop: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['stop', 'close', 'toggle-minimize'])

const isMinimized = ref(false)

const isComplete = computed(() => {
  return !props.isStreaming && !props.error && (props.streamingContent || props.completedSteps.length > 0)
})

const statusText = computed(() => {
  if (props.error) return '处理失败'
  if (props.isStreaming) return 'AI 处理中...'
  if (isComplete.value) return '处理完成'
  return '准备就绪'
})

const isActive = computed(() => props.isStreaming)

const toggleMinimize = () => {
  isMinimized.value = !isMinimized.value
  emit('toggle-minimize', isMinimized.value)
}

const handleStop = () => {
  emit('stop')
}

const handleClose = () => {
  emit('close')
}
</script>

<style scoped lang="scss">
.ai-thinking-panel {
  background: var(--vp-c-bg-soft);
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-lg);
  padding: 16px;
  margin-bottom: 16px;
  transition: all 0.3s ease;

  &.is-minimized {
    .thinking-content,
    .step-progress,
    .error-message {
      display: none;
    }
  }

  &.is-complete {
    border-color: var(--vp-c-brand-1);
    background: linear-gradient(135deg, var(--vp-c-bg-soft) 0%, rgba(var(--vp-c-brand-rgb), 0.05) 100%);
  }
}

.thinking-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--vp-c-divider);
  margin-bottom: 12px;

  .status-indicator {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .status-text {
    font-size: 14px;
    font-weight: 500;
    color: var(--vp-c-text-1);
  }
}

.spinner {
  width: 20px;
  height: 20px;
  position: relative;

  .dot {
    width: 8px;
    height: 8px;
    background: var(--vp-c-brand-1);
    border-radius: 50%;
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
  }

  &.is-active .dot {
    animation: pulse 1.5s ease-in-out infinite;
  }

  &.is-complete .dot {
    background: #67c23a;
  }
}

@keyframes pulse {
  0%,
  100% {
    box-shadow: 0 0 0 0 rgba(var(--vp-c-brand-rgb), 0.7);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(var(--vp-c-brand-rgb), 0);
  }
}

.header-actions {
  display: flex;
  gap: 4px;
}

.step-progress {
  margin-bottom: 16px;

  .step-info {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    font-size: 14px;

    .step-icon {
      color: var(--vp-c-brand-1);

      &.is-spinning {
        animation: spin 1s linear infinite;
      }
    }

    .step-name {
      font-weight: 500;
      color: var(--vp-c-text-1);
    }

    .step-desc {
      color: var(--vp-c-text-3);
      font-size: 13px;
    }
  }
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.thinking-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.steps-timeline {
  position: relative;
  padding-left: 20px;

  &::before {
    content: '';
    position: absolute;
    left: 6px;
    top: 8px;
    bottom: 8px;
    width: 2px;
    background: var(--vp-c-divider);
  }

  .timeline-item {
    position: relative;
    padding-bottom: 12px;

    .timeline-dot {
      position: absolute;
      left: -20px;
      top: 4px;
      width: 12px;
      height: 12px;
      border-radius: 50%;
      background: var(--vp-c-brand-1);
      border: 2px solid var(--vp-c-brand-1);
      z-index: 1;
    }

    .step-header {
      display: flex;
      align-items: center;
      gap: 8px;

      .step-title {
        font-weight: 500;
        font-size: 14px;
        color: var(--vp-c-text-1);
      }

      .step-desc {
        font-size: 13px;
        color: var(--vp-c-text-3);
      }
    }
  }
}

.step-messages {
  display: flex;
  flex-direction: column;
  gap: 8px;

  .step-message-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    background: rgba(var(--vp-c-brand-rgb), 0.08);
    border-radius: var(--vp-border-radius-md);
    font-size: 13px;
    color: var(--vp-c-text-2);

    .el-icon {
      color: var(--vp-c-brand-1);
      font-size: 16px;
    }
  }
}

.streaming-content {
  margin-top: 8px;
  padding: 12px;
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-md);
  border: 1px solid var(--vp-c-border);

  .content-header {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 500;
    margin-bottom: 8px;
    color: var(--vp-c-brand-1);
  }

  .content-body {
    position: relative;
    font-size: 14px;
    line-height: 1.8;
    color: var(--vp-c-text-1);

    .markdown-body {
      margin: 0;
      white-space: pre-wrap;
      word-break: break-word;
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 13px;
    }

    .cursor {
      display: inline-block;
      width: 6px;
      height: 16px;
      background: var(--vp-c-brand-1);
      animation: blink 1s infinite;
      vertical-align: text-bottom;
      margin-left: 2px;
    }
  }
}

@keyframes blink {
  0%,
  50% {
    opacity: 1;
  }
  51%,
  100% {
    opacity: 0;
  }
}

.error-message {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  background: rgba(var(--vp-c-warning-rgb), 0.1);
  border: 1px solid var(--vp-c-warning);
  border-radius: var(--vp-border-radius-md);
  color: var(--vp-c-warning);

  .error-icon {
    font-size: 18px;
  }
}
</style>

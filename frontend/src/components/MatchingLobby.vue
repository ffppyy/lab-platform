<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="400px"
    :close-on-click-modal="false"
    :show-close="!matched"
    class="matching-dialog"
    @close="handleClose"
  >
    <div class="matching-content">
      <!-- 等待状态 -->
      <div v-if="!matched && !countingDown" class="waiting-state">
        <div class="loading-spinner">
          <span class="snowflake">❄️</span>
        </div>
        <p class="waiting-text">正在寻找对手...</p>
        <p class="waiting-time">已等待: {{ formatWaitTime }}</p>
      </div>

      <!-- 匹配成功 -->
      <div v-if="matched && countingDown" class="matched-state">
        <div class="success-icon">✨</div>
        <p class="matched-text">匹配成功！</p>

        <!-- 双方信息 -->
        <div class="players-info">
          <div class="player-info" :class="{ 'you': yourSide === 'left' }">
            <el-avatar :size="60" :src="yourSide === 'left' ? userAvatar : opponent?.avatar">
              {{ (yourSide === 'left' ? userName : opponent?.nickname || '?').charAt(0) }}
            </el-avatar>
            <div class="player-name">{{ yourSide === 'left' ? userName : opponent?.nickname }}</div>
            <div class="player-side">{{ yourSide === 'left' ? '左侧' : '' }}</div>
          </div>

          <div class="vs-text">VS</div>

          <div class="player-info" :class="{ 'you': yourSide === 'right' }">
            <el-avatar :size="60" :src="yourSide === 'right' ? userAvatar : opponent?.avatar">
              {{ (yourSide === 'right' ? userName : opponent?.nickname || '?').charAt(0) }}
            </el-avatar>
            <div class="player-name">{{ yourSide === 'right' ? userName : opponent?.nickname }}</div>
            <div class="player-side">{{ yourSide === 'right' ? '右侧' : '' }}</div>
          </div>
        </div>

        <!-- 倒计时 -->
        <div class="countdown">
          <div class="countdown-number">{{ countdown }}</div>
          <div class="countdown-label">秒后开始</div>
        </div>
      </div>
    </div>

    <template #footer v-if="!matched">
      <el-button @click="handleCancel">取消匹配</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, onUnmounted } from 'vue'
import { useUserStore } from '@/store/user'

const emit = defineEmits(['cancel'])

const userStore = useUserStore()

const visible = ref(false)
const matched = ref(false)
const countingDown = ref(false)
const opponent = ref(null)
const yourSide = ref(null)
const countdown = ref(3)
const waitStartTime = ref(0)
const waitTimer = ref(null)
const countdownTimer = ref(null)

const userName = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.username || '')
const userAvatar = computed(() => userStore.userInfo?.avatar)

const title = computed(() => {
  if (matched.value && countingDown.value) {
    return '匹配成功！'
  }
  return '匹配中...'
})

const formatWaitTime = computed(() => {
  const seconds = Math.floor((Date.now() - waitStartTime.value) / 1000)
  return `${seconds} 秒`
})

const open = () => {
  visible.value = true
  matched.value = false
  countingDown.value = false
  opponent.value = null
  yourSide.value = null
  waitStartTime.value = Date.now()
}

const close = () => {
  visible.value = false
  clearTimers()
}

const handleClose = () => {
  if (!matched.value) {
    handleCancel()
  } else {
    close()
  }
}

const handleCancel = () => {
  emit('cancel')
  close()
}

const onMatched = (data) => {
  matched.value = true
  opponent.value = data.opponent
  yourSide.value = data.yourSide

  // 3秒倒计时
  setTimeout(() => {
    countingDown.value = true
    startCountdown()
  }, 500)
}

const startCountdown = () => {
  countdown.value = 3
  countdownTimer.value = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(countdownTimer.value)
      // 游戏开始
      setTimeout(() => {
        emit('start', { opponent: opponent.value, yourSide: yourSide.value })
        close()
      }, 500)
    }
  }, 1000)
}

const clearTimers = () => {
  if (waitTimer.value) {
    clearInterval(waitTimer.value)
    waitTimer.value = null
  }
  if (countdownTimer.value) {
    clearInterval(countdownTimer.value)
    countdownTimer.value = null
  }
}

onUnmounted(() => {
  clearTimers()
})

defineExpose({ open, close, onMatched })
</script>

<style scoped lang="scss">
.matching-dialog {
  :deep(.el-dialog__body) {
    padding: 30px 20px;
  }
}

.matching-content {
  min-height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.waiting-state {
  text-align: center;

  .loading-spinner {
    position: relative;
    width: 80px;
    height: 80px;
    margin: 0 auto 20px;

    .snowflake {
      font-size: 40px;
      position: absolute;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      animation: spin 2s linear infinite;
    }

    &::before,
    &::after {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      border: 3px solid transparent;
      border-top-color: #667eea;
      border-radius: 50%;
      animation: spin 1.5s linear infinite;
    }

    &::after {
      border-top-color: #764ba2;
      animation: spin 1s linear infinite reverse;
    }
  }

  .waiting-text {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin: 0 0 8px 0;
  }

  .waiting-time {
    font-size: 14px;
    color: #999;
    margin: 0;
  }
}

.matched-state {
  text-align: center;
  width: 100%;

  .success-icon {
    font-size: 48px;
    margin-bottom: 12px;
    animation: pop 0.5s ease;
  }

  .matched-text {
    font-size: 20px;
    font-weight: 600;
    color: #667eea;
    margin: 0 0 20px 0;
  }

  .players-info {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 20px;
    margin-bottom: 24px;

    .player-info {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 12px;
      border-radius: 12px;
      background: rgba(102, 126, 234, 0.05);
      transition: all 0.3s ease;

      &.you {
        background: rgba(102, 126, 234, 0.15);
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.2);
      }

      .player-name {
        font-size: 14px;
        font-weight: 600;
        color: #333;
        margin: 8px 0 4px;
        max-width: 100px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .player-side {
        font-size: 12px;
        color: #999;
      }
    }

    .vs-text {
      font-size: 20px;
      font-weight: 700;
      color: #667eea;
    }
  }

  .countdown {
    .countdown-number {
      font-size: 48px;
      font-weight: 700;
      color: #667eea;
      line-height: 1;
      animation: pulse 1s ease-in-out infinite;
    }

    .countdown-label {
      font-size: 14px;
      color: #999;
      margin-top: 4px;
    }
  }
}

@keyframes spin {
  from { transform: translate(-50%, -50%) rotate(0deg); }
  to { transform: translate(-50%, -50%) rotate(360deg); }
}

@keyframes pop {
  0% { transform: scale(0); opacity: 0; }
  50% { transform: scale(1.2); }
  100% { transform: scale(1); opacity: 1; }
}

@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.1); }
}
</style>

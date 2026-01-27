<script setup lang="ts">
/**
 * 二维码上传组件
 * 支持手机扫码上传图片
 */
import { ref, computed, onUnmounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { mobileUploadAPI, type MobileUploadImage, type MobileUploadSession } from '@/api/MobileUpload'
import QRCode from 'qrcode'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'success', images: MobileUploadImage[]): void
}>()

// 会话状态
const session = ref<MobileUploadSession | null>(null)
const sessionId = ref('')
const qrcodeUrl = ref('')
const loading = ref(false)
const polling = ref(false)

// WebSocket
let ws: WebSocket | null = null
let pollTimer: number | null = null

// 计算属性
const uploadedImages = computed(() => session.value?.images || [])
const isExpired = computed(() => session.value?.status === 'expired')
const isCompleted = computed(() => session.value?.status === 'completed')

// 生成二维码
const generateQrcode = async (url: string) => {
  try {
    // 构建完整URL
    const fullUrl = `${window.location.origin}${url}`
    qrcodeUrl.value = await QRCode.toDataURL(fullUrl, {
      width: 200,
      margin: 2,
      color: {
        dark: '#333333',
        light: '#ffffff'
      }
    })
  } catch (e) {
    console.error('生成二维码失败:', e)
  }
}

// 创建上传会话
const createSession = async () => {
  loading.value = true
  try {
    const res = await mobileUploadAPI.createSession()
    if (res.code === 200 && res.data) {
      sessionId.value = res.data.sessionId
      session.value = {
        sessionId: res.data.sessionId,
        createTime: Date.now(),
        expireTime: res.data.expireTime,
        images: [],
        status: 'active',
        maxImages: res.data.maxImages
      }

      // 生成二维码
      await generateQrcode(res.data.uploadUrl)

      // 连接 WebSocket
      connectWebSocket()

      // 同时启动轮询作为备选
      startPolling()
    }
  } catch (e) {
    console.error('创建会话失败:', e)
    ElMessage.error('创建上传会话失败')
  } finally {
    loading.value = false
  }
}

// 连接 WebSocket
const connectWebSocket = () => {
  if (!sessionId.value) return

  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const wsUrl = `${protocol}//${window.location.host}/ws/mobile-upload`

  try {
    ws = new WebSocket(wsUrl)

    ws.onopen = () => {
      console.log('WebSocket 已连接')
      // 订阅会话
      ws?.send(JSON.stringify({
        type: 'subscribe',
        sessionId: sessionId.value
      }))
    }

    ws.onmessage = (event) => {
      try {
        const msg = JSON.parse(event.data)
        handleWebSocketMessage(msg)
      } catch (e) {
        console.error('解析 WebSocket 消息失败:', e)
      }
    }

    ws.onerror = (error) => {
      console.error('WebSocket 错误:', error)
    }

    ws.onclose = () => {
      console.log('WebSocket 已关闭')
    }
  } catch (e) {
    console.error('WebSocket 连接失败:', e)
  }
}

// 处理 WebSocket 消息
const handleWebSocketMessage = (msg: any) => {
  const { type, data } = msg

  switch (type) {
    case 'session_state':
      if (session.value && data.images) {
        session.value.images = data.images
        session.value.status = data.status
      }
      break

    case 'image_uploaded':
      if (session.value && data.image) {
        // 检查是否已存在
        const exists = session.value.images.some(img => img.imageId === data.image.imageId)
        if (!exists) {
          session.value.images.push(data.image)
          ElMessage.success('收到新图片')
        }
      }
      break

    case 'image_deleted':
      if (session.value && data.imageId) {
        session.value.images = session.value.images.filter(img => img.imageId !== data.imageId)
      }
      break

    case 'session_completed':
      if (session.value) {
        session.value.status = 'completed'
        if (data.images) {
          session.value.images = data.images
        }
        handleComplete()
      }
      break
  }
}

// 轮询会话状态（WebSocket 备选方案）
const startPolling = () => {
  if (pollTimer) return

  polling.value = true
  pollTimer = window.setInterval(async () => {
    if (!sessionId.value || isCompleted.value || isExpired.value) {
      stopPolling()
      return
    }

    try {
      const res = await mobileUploadAPI.getSession(sessionId.value)
      if (res.code === 200 && res.data) {
        const prevCount = session.value?.images.length || 0
        session.value = res.data

        // 如果有新图片，提示
        if (res.data.images.length > prevCount) {
          ElMessage.success('收到新图片')
        }

        // 检查是否完成
        if (res.data.status === 'completed') {
          handleComplete()
        }
      }
    } catch (e) {
      // 会话可能已过期
      if (session.value) {
        session.value.status = 'expired'
      }
    }
  }, 2000)
}

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  polling.value = false
}

// 处理完成
const handleComplete = () => {
  stopPolling()
  closeWebSocket()

  if (uploadedImages.value.length > 0) {
    emit('success', [...uploadedImages.value])
    ElMessage.success(`成功接收 ${uploadedImages.value.length} 张图片`)
  }

  closeDialog()
}

// 手动确认完成
const confirmComplete = () => {
  if (uploadedImages.value.length === 0) {
    ElMessage.warning('还没有上传任何图片')
    return
  }
  handleComplete()
}

// 关闭 WebSocket
const closeWebSocket = () => {
  if (ws) {
    if (sessionId.value) {
      ws.send(JSON.stringify({
        type: 'unsubscribe',
        sessionId: sessionId.value
      }))
    }
    ws.close()
    ws = null
  }
}

// 删除图片
const deleteImage = async (imageId: string) => {
  if (!sessionId.value) return

  try {
    await mobileUploadAPI.deleteImage(sessionId.value, imageId)
    if (session.value) {
      session.value.images = session.value.images.filter(img => img.imageId !== imageId)
    }
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

// 刷新会话
const refreshSession = async () => {
  // 清理旧会话
  if (sessionId.value) {
    try {
      await mobileUploadAPI.deleteSession(sessionId.value)
    } catch (e) {
      // ignore
    }
  }

  closeWebSocket()
  stopPolling()
  session.value = null
  sessionId.value = ''
  qrcodeUrl.value = ''

  // 创建新会话
  await createSession()
}

// 关闭弹窗
const closeDialog = () => {
  emit('update:modelValue', false)
}

// 清理资源
const cleanup = () => {
  closeWebSocket()
  stopPolling()

  // 删除未完成的会话
  if (sessionId.value && !isCompleted.value) {
    mobileUploadAPI.deleteSession(sessionId.value).catch(() => {})
  }

  session.value = null
  sessionId.value = ''
  qrcodeUrl.value = ''
}

// 监听弹窗显示
watch(() => props.modelValue, (visible) => {
  if (visible) {
    createSession()
  } else {
    cleanup()
  }
})

onUnmounted(() => {
  cleanup()
})
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="emit('update:modelValue', $event)"
    title="手机扫码上传"
    width="480px"
    :close-on-click-modal="false"
    @closed="cleanup"
  >
    <div class="qrcode-upload">
      <!-- 二维码区域 -->
      <div class="qrcode-section" v-loading="loading">
        <div v-if="qrcodeUrl && !isExpired" class="qrcode-wrapper">
          <img :src="qrcodeUrl" alt="扫码上传" class="qrcode-img" />
          <p class="qrcode-tip">使用手机扫描二维码上传图片</p>
        </div>

        <div v-else-if="isExpired" class="expired-tip">
          <span class="expired-icon">⏰</span>
          <p>会话已过期</p>
          <el-button type="primary" @click="refreshSession" round>重新生成</el-button>
        </div>
      </div>

      <!-- 已上传图片预览 -->
      <div class="uploaded-section" v-if="uploadedImages.length > 0">
        <div class="section-header">
          <span class="section-title">📷 已上传 {{ uploadedImages.length }} 张</span>
          <span class="max-tip">最多 {{ session?.maxImages || 9 }} 张</span>
        </div>

        <div class="image-grid">
          <div
            v-for="img in uploadedImages"
            :key="img.imageId"
            class="image-item"
          >
            <el-image
              :src="img.imageUrl"
              fit="cover"
              :preview-src-list="uploadedImages.map(i => i.imageUrl)"
            />
            <span class="delete-btn" @click="deleteImage(img.imageId)">×</span>
          </div>
        </div>
      </div>

      <!-- 等待上传提示 -->
      <div v-else class="waiting-tip">
        <div class="waiting-icon">
          <span class="dot"></span>
          <span class="dot"></span>
          <span class="dot"></span>
        </div>
        <p>等待手机上传图片...</p>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="closeDialog" round>取消</el-button>
        <el-button @click="refreshSession" round>刷新二维码</el-button>
        <el-button
          type="primary"
          @click="confirmComplete"
          round
          :disabled="uploadedImages.length === 0"
        >
          确认完成 ({{ uploadedImages.length }})
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.qrcode-upload {
  .qrcode-section {
    text-align: center;
    padding: 20px 0;
    min-height: 250px;
    display: flex;
    align-items: center;
    justify-content: center;

    .qrcode-wrapper {
      .qrcode-img {
        width: 200px;
        height: 200px;
        border-radius: 12px;
        box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
      }

      .qrcode-tip {
        margin-top: 16px;
        color: #6b7280;
        font-size: 14px;
      }
    }

    .expired-tip {
      text-align: center;

      .expired-icon {
        font-size: 48px;
        display: block;
        margin-bottom: 12px;
      }

      p {
        color: #9ca3af;
        margin-bottom: 16px;
      }
    }
  }

  .uploaded-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid $borderColor;

    .section-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .section-title {
        font-weight: 600;
        color: $textColor;
      }

      .max-tip {
        font-size: 12px;
        color: #9ca3af;
      }
    }

    .image-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 10px;

      .image-item {
        position: relative;
        aspect-ratio: 1;
        border-radius: 10px;
        overflow: hidden;

        :deep(.el-image) {
          width: 100%;
          height: 100%;
        }

        .delete-btn {
          position: absolute;
          top: 4px;
          right: 4px;
          width: 22px;
          height: 22px;
          display: flex;
          align-items: center;
          justify-content: center;
          background: rgba(0, 0, 0, 0.6);
          color: #fff;
          border-radius: 50%;
          cursor: pointer;
          font-size: 14px;
          line-height: 1;
          opacity: 0;
          transition: opacity $move;

          &:hover {
            background: #ef4444;
          }
        }

        &:hover .delete-btn {
          opacity: 1;
        }
      }
    }
  }

  .waiting-tip {
    text-align: center;
    padding: 30px 0;
    color: #9ca3af;

    .waiting-icon {
      display: flex;
      justify-content: center;
      gap: 6px;
      margin-bottom: 12px;

      .dot {
        width: 8px;
        height: 8px;
        background: $color;
        border-radius: 50%;
        animation: bounce 1.4s ease-in-out infinite;

        &:nth-child(1) { animation-delay: 0s; }
        &:nth-child(2) { animation-delay: 0.2s; }
        &:nth-child(3) { animation-delay: 0.4s; }
      }
    }

    p {
      font-size: 14px;
      margin: 0;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@keyframes bounce {
  0%, 80%, 100% {
    transform: scale(0.6);
    opacity: 0.5;
  }
  40% {
    transform: scale(1);
    opacity: 1;
  }
}

// 暗色模式
:global(.dark) .qrcode-upload {
  .qrcode-section .qrcode-wrapper .qrcode-img {
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
  }

  .uploaded-section {
    border-color: rgba(255, 255, 255, 0.1);
  }
}
</style>

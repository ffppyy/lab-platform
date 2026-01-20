<template>
  <el-dialog
    v-model="visible"
    title="手机扫码上传"
    width="500px"
    :close-on-click-modal="false"
    @open="handleDialogOpen"
    @close="handleClose"
  >
    <div class="qrcode-upload-container">
      <!-- 加载中 -->
      <div v-if="loading" class="step-content">
        <div class="step-title">正在生成二维码...</div>
        <div class="qrcode-wrapper">
          <div class="qrcode-loading">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span>生成中...</span>
          </div>
        </div>
      </div>

      <!-- 步骤1: 显示二维码等待上传 -->
      <div v-if="!loading && step === 1" class="step-content">
        <div class="step-title">请使用手机扫描二维码</div>
        <div class="qrcode-wrapper">
          <div v-if="qrcodeDataUrl" class="qrcode">
            <img :src="qrcodeDataUrl" alt="二维码" />
          </div>
          <div v-else class="qrcode-loading">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span>生成中...</span>
          </div>
        </div>
        <div class="step-desc">
          <p>1. 打开手机微信或浏览器扫描二维码</p>
          <p>2. 在手机上选择图片上传（最多9张）</p>
          <p>3. 上传完成后点击下方"我已完成上传"按钮</p>
        </div>
        <div class="session-info">
          <el-tag type="info" size="small">会话有效期: {{ expireMinutes }} 分钟</el-tag>
        </div>

        <!-- 已上传的图片预览 -->
        <div v-if="images.length > 0" class="uploaded-section">
          <div class="uploaded-title">已上传 {{ images.length }} / {{ maxImages }} 张</div>
          <div class="image-grid">
            <div
              v-for="(img, idx) in images"
              :key="img.imageId"
              class="image-item"
            >
              <img :src="getImageUrl(img.imageUrl)" alt="上传的图片" />
            </div>
          </div>
        </div>
      </div>

      <!-- 步骤2: 上传完成 -->
      <div v-if="step === 2" class="step-content">
        <div class="success-icon">
          <el-icon color="#67C23A" :size="60"><CircleCheck /></el-icon>
        </div>
        <div class="step-title">上传完成！</div>
        <div class="uploaded-section">
          <div class="image-grid">
            <div
              v-for="(img, idx) in images"
              :key="img.imageId"
              class="image-item"
            >
              <img :src="getImageUrl(img.imageUrl)" alt="上传的图片" />
            </div>
          </div>
        </div>
        <div class="final-tip">
          点击"确认添加"将图片添加到发布动态中
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ step === 2 ? '取消' : '关闭' }}</el-button>
        <el-button
          v-if="step === 1 && qrcodeUrl"
          type="primary"
          @click="refreshQrcode"
          :loading="loading"
        >
          刷新二维码
        </el-button>
        <el-button
          v-if="step === 1"
          type="primary"
          @click="handleConfirmUpload"
          :disabled="images.length === 0"
        >
          我已完成上传 ({{ images.length }}张)
        </el-button>
        <el-button
          v-if="step === 2"
          type="primary"
          @click="handleConfirmAdd"
        >
          确认添加 ({{ images.length }}张)
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed, onUnmounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Loading, Warning, CircleCheck } from '@element-plus/icons-vue'
import QRCode from 'qrcode'
import request from '@/utils/request'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

const visible = ref(false)
const step = ref(1)
const loading = ref(false)
const sessionId = ref('')
const qrcodeUrl = ref('')
const qrcodeDataUrl = ref('')
const images = ref([])
const maxImages = ref(9)
const expireMinutes = ref(30)

let ws = null
let pollingTimer = null

// 监听 modelValue 变化
watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    init()
  } else {
    cleanup()
  }
})

watch(visible, (val) => {
  if (!val) {
    emit('update:modelValue', false)
    cleanup()
  }
})

// 初始化
const init = () => {
  step.value = 1
  images.value = []
  qrcodeUrl.value = ''
  qrcodeDataUrl.value = ''
  sessionId.value = ''
}

// dialog 打开时的回调
const handleDialogOpen = async () => {
  // 等待 DOM 渲染
  await nextTick()
  setTimeout(async () => {
    await createSession()
    await connectWebSocket()
  }, 100)
}

// 创建上传会话
const createSession = async () => {
  loading.value = true
  try {
    const res = await request.post('/mobile-upload/session/create')
    if (res.code === 200) {
      sessionId.value = res.data.sessionId
      maxImages.value = res.data.maxImages || 9

      // 计算过期分钟数
      const expireTime = new Date(res.data.expireTime)
      const now = new Date()
      expireMinutes.value = Math.max(1, Math.ceil((expireTime - now) / 60000))

      // 生成二维码
      await generateQrcode(res.data.uploadUrl)
    } else {
      ElMessage.error('创建会话失败')
    }
  } catch (error) {
    console.error('创建会话失败:', error)
    ElMessage.error('创建会话失败: ' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

// 生成二维码
const generateQrcode = async (url) => {
  // 构建完整URL（使用当前域名）
  const baseUrl = window.location.origin
  const fullUrl = baseUrl + '/' + url

  console.log('生成二维码:', fullUrl)

  try {
    const dataUrl = await QRCode.toDataURL(fullUrl, {
      width: 200,
      margin: 2,
      color: {
        dark: '#333333',
        light: '#ffffff'
      }
    })
    qrcodeDataUrl.value = dataUrl
    qrcodeUrl.value = fullUrl
    console.log('二维码生成成功')
  } catch (error) {
    console.error('生成二维码失败:', error)
    ElMessage.error('生成二维码失败')
  }
}

// 连接 WebSocket
const connectWebSocket = () => {
  const wsUrl = `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host}/ws/mobile-upload`

  try {
    ws = new WebSocket(wsUrl)

    ws.onopen = () => {
      console.log('WebSocket 连接成功')
      // 订阅会话
      ws.send(JSON.stringify({
        type: 'subscribe',
        sessionId: sessionId.value
      }))
    }

    ws.onmessage = (event) => {
      try {
        const msg = JSON.parse(event.data)
        handleWebSocketMessage(msg)
      } catch (error) {
        console.error('解析 WebSocket 消息失败:', error)
      }
    }

    ws.onerror = (error) => {
      console.error('WebSocket 错误:', error)
      // 降级到轮询
      startPolling()
    }

    ws.onclose = () => {
      console.log('WebSocket 连接关闭')
      // 如果不是主动关闭，则使用轮询
      if (visible.value) {
        startPolling()
      }
    }
  } catch (error) {
    console.error('创建 WebSocket 失败:', error)
    // 降级到轮询
    startPolling()
  }
}

// 处理 WebSocket 消息
const handleWebSocketMessage = (msg) => {
  console.log('收到 WebSocket 消息:', msg)

  switch (msg.type) {
    case 'session_state':
      // 初始会话状态
      if (msg.data.images) {
        images.value = msg.data.images
      }
      break
    case 'image_uploaded':
      // 新图片上传
      if (msg.data.image) {
        images.value.push(msg.data.image)
        ElMessage.success('收到新图片')
      }
      break
    case 'image_deleted':
      // 图片被删除
      const idx = images.value.findIndex(img => img.imageId === msg.data.imageId)
      if (idx > -1) {
        images.value.splice(idx, 1)
      }
      break
    case 'session_completed':
      // 会话完成
      step.value = 2
      break
    case 'error':
      ElMessage.error(msg.message || '发生错误')
      break
  }
}

// 开始轮询（WebSocket 失败时的降级方案）
const startPolling = () => {
  if (pollingTimer) return

  pollingTimer = setInterval(async () => {
    try {
      const res = await request.get(`/mobile-upload/session/${sessionId.value}`)
      if (res.code === 200 && res.data) {
        images.value = res.data.images || []
        if (res.data.status === 'completed') {
          step.value = 2
          stopPolling()
        }
      }
    } catch (error) {
      console.error('轮询状态失败:', error)
    }
  }, 2000)
}

// 停止轮询
const stopPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
  }
}

// 刷新二维码
const refreshQrcode = async () => {
  cleanup()
  await init()
}

// 用户确认已完成上传
const handleConfirmUpload = async () => {
  try {
    const res = await request.post(`/mobile-upload/${sessionId.value}/complete`)
    if (res.code === 200) {
      step.value = 2
    }
  } catch (error) {
    console.error('确认上传失败:', error)
    ElMessage.error('操作失败')
  }
}

// 确认添加图片
const handleConfirmAdd = () => {
  const imageUrls = images.value.map(img => getImageUrl(img.imageUrl))
  emit('confirm', imageUrls)
  handleClose()
}

// 获取完整图片URL
const getImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return url.startsWith('/') ? url : '/' + url
}

// 关闭弹窗
const handleClose = async () => {
  visible.value = false
  emit('update:modelValue', false)
  cleanup()
}

// 清理资源
const cleanup = () => {
  // 关闭 WebSocket
  if (ws) {
    ws.close()
    ws = null
  }
  // 停止轮询
  stopPolling()
  // 删除会话
  if (sessionId.value) {
    request.delete(`/mobile-upload/session/${sessionId.value}`).catch(() => {})
  }
}

onUnmounted(() => {
  cleanup()
})
</script>

<style scoped lang="scss">
.qrcode-upload-container {
  text-align: center;

  .step-content {
    padding: 20px 0;
  }

  .step-title {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin-bottom: 20px;
  }

  // 二维码区域
  .qrcode-wrapper {
    display: flex;
    justify-content: center;
    align-items: center;
    height: 220px;
    margin-bottom: 20px;

    .qrcode {
      width: 200px;
      height: 200px;

      img {
        width: 100%;
        height: 100%;
        border-radius: 12px;
        box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
      }
    }

    .qrcode-loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
      color: #999;

      .el-icon {
        font-size: 32px;
      }
    }

    .qrcode-error {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
      color: #f56c6c;

      .el-icon {
        font-size: 32px;
      }
    }
  }

  .step-desc {
    text-align: left;
    background: linear-gradient(135deg, #f8f9fa 0%, #f0f2f5 100%);
    padding: 15px 20px;
    border-radius: 10px;
    margin-bottom: 15px;

    p {
      margin: 5px 0;
      font-size: 14px;
      color: #666;
      line-height: 1.6;
    }
  }

  .session-info {
    margin-bottom: 15px;
  }

  // 已上传图片区域
  .uploaded-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid #eee;

    .uploaded-title {
      font-size: 14px;
      color: #666;
      margin-bottom: 10px;
    }

    .image-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 10px;
      padding: 10px;

      .image-item {
        position: relative;
        aspect-ratio: 1;
        border-radius: 8px;
        overflow: hidden;
        background: #f0f0f0;

        img {
          width: 100%;
          height: 100%;
          object-fit: cover;
        }
      }
    }
  }

  // 成功状态
  .success-icon {
    margin-bottom: 15px;

    .el-icon {
      animation: scaleIn 0.5s ease-out;
    }
  }

  .final-tip {
    margin-top: 15px;
    padding: 12px;
    background: linear-gradient(135deg, rgba(103, 194, 58, 0.1) 0%, rgba(103, 194, 58, 0.05) 100%);
    border-radius: 8px;
    color: #67C23A;
    font-size: 14px;
  }
}

.dialog-footer {
  display: flex;
  justify-content: center;
  gap: 15px;
}

@keyframes scaleIn {
  from {
    transform: scale(0);
  }
  to {
    transform: scale(1);
  }
}
</style>

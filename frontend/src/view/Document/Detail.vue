<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Star,
  StarFilled,
  Clock,
  Edit,
  Delete,
  Back,
  Top,
  Bottom,
  Timer,
  View,
  PriceTag,
  User,
  MagicStick,
  Document as DocumentIcon,
  Loading
} from '@element-plus/icons-vue'
import moment from 'moment'
import { documentAPI } from '@/api/Document'
import { useUserStore } from '@/stores/User'
import type { Document, DocumentVersion, DocumentVote } from '@/types/Document'
import DocComment from './components/DocComment.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 阅读进度和时长
const readingProgress = ref(0)
const readingTime = ref(0)
const readingTimerId = ref<number | null>(null)

// 计算格式化的阅读时长
const formattedReadingTime = computed(() => {
  const minutes = Math.floor(readingTime.value / 60)
  const seconds = readingTime.value % 60
  if (minutes > 0) {
    return `${minutes}分${seconds}秒`
  }
  return `${seconds}秒`
})

// 监听滚动更新阅读进度
const updateReadingProgress = () => {
  const doc = window.document
  const scrollTop = window.scrollY || doc.documentElement.scrollTop
  const docHeight = doc.documentElement.scrollHeight
  const winHeight = window.innerHeight
  const scrollHeight = docHeight - winHeight

  if (scrollHeight > 0) {
    const progress = Math.round((scrollTop / scrollHeight) * 100)
    readingProgress.value = Math.min(100, Math.max(0, progress))
  } else {
    // 页面内容不足以滚动时，直接设为100%
    readingProgress.value = 100
  }
}

// 开始计时
const startReadingTimer = () => {
  if (readingTimerId.value !== null) return

  readingTimerId.value = window.setInterval(() => {
    readingTime.value = readingTime.value + 1
  }, 1000)
}

// 停止计时
const stopReadingTimer = () => {
  if (readingTimerId.value !== null) {
    window.clearInterval(readingTimerId.value)
    readingTimerId.value = null
  }
}

// 根据文档 ID 获取稳定的 Hero 背景图
const getDocHero = (docId: number): string => {
  return `https://picsum.photos/seed/doc${docId}/1600/400`
}

// 状态
const loading = ref(true)
const document = ref<Document | null>(null)
const versions = ref<DocumentVersion[]>([])
const userVote = ref<DocumentVote | null>(null)
const isFavorited = ref(false)

// 版本查看状态
const viewingVersion = ref(false)
const currentVersion = ref<DocumentVersion | null>(null)
const versionDialogVisible = ref(false)

// 摘要相关状态
const summaryLoading = ref(false)
const summaryError = ref('')

// 计算属性
const currentUserId = computed(() => userStore.userInfo?.id)
const isAuthor = computed(() => {
  return document.value && currentUserId.value === document.value.authorId
})

// 当前版本号显示
const currentVersionNumber = computed(() => {
  if (!currentVersion.value) return '未知'
  return currentVersion.value.versionNumber || '未知'
})

// 计算文章字数（中文按字符，英文按单词）
const wordCount = computed(() => {
  if (!document.value?.content) return 0
  const content = document.value.content
  // 移除Markdown语法
  const plainText = content
    .replace(/```[\s\S]*?```/g, '') // 移除代码块
    .replace(/`[^`]*`/g, '') // 移除行内代码
    .replace(/!\[.*?\]\(.*?\)/g, '') // 移除图片
    .replace(/\[.*?\]\(.*?\)/g, '') // 移除链接
    .replace(/[#*_~>`-]/g, '') // 移除Markdown符号
    .replace(/\s+/g, ' ') // 合并空白
    .trim()

  // 中文字符数
  const chineseChars = (plainText.match(/[\u4e00-\u9fa5]/g) || []).length
  // 英文单词数
  const englishWords = (plainText.replace(/[\u4e00-\u9fa5]/g, ' ').match(/[a-zA-Z]+/g) || []).length

  return chineseChars + englishWords
})

// 格式化字数显示
const formattedWordCount = computed(() => {
  const count = wordCount.value
  if (count >= 10000) {
    return (count / 10000).toFixed(1) + '万字'
  }
  return count + '字'
})

// 打字机效果相关
const typedSummary = ref('')
const isTyping = ref(false)
const typewriterTimer = ref<number | null>(null)

// 打字机效果
const startTypewriter = (text: string) => {
  if (!text || isTyping.value) return

  isTyping.value = true
  typedSummary.value = ''
  let index = 0

  const type = () => {
    if (index < text.length) {
      typedSummary.value += text[index]
      index++
      typewriterTimer.value = window.setTimeout(type, 30) // 30ms per char
    } else {
      isTyping.value = false
    }
  }

  type()
}

// 停止打字机
const stopTypewriter = () => {
  if (typewriterTimer.value) {
    clearTimeout(typewriterTimer.value)
    typewriterTimer.value = null
  }
  isTyping.value = false
}

// 加载文档
const loadDocument = async () => {
  try {
    const id = Number(route.params.id)
    const res = await documentAPI.getDocument(id)
    if (res.code === 200 && res.data) {
      document.value = res.data
      // 标记为已读
      documentAPI.markAsRead(id).catch(() => {})
    } else {
      ElMessage.error('文档不存在')
      router.push('/lab/docs')
    }
  } catch (error) {
    console.error('加载文档失败:', error)
    ElMessage.error('加载文档失败')
  }
}

// 加载版本历史
const loadVersions = async () => {
  try {
    const id = Number(route.params.id)
    const res = await documentAPI.getDocumentVersions(id)
    if (res.code === 200) {
      versions.value = res.data || []
    }
  } catch (error) {
    console.error('加载版本失败:', error)
  }
}

// 加载用户投票状态
const loadUserVote = async () => {
  if (!userStore.isLoggedIn()) return

  try {
    const id = Number(route.params.id)
    const res = await documentAPI.getUserVote(id)
    if (res.code === 200) {
      userVote.value = res.data
    }
  } catch {
    userVote.value = null
  }
}

// 加载收藏状态
const loadFavoriteStatus = async () => {
  if (!userStore.isLoggedIn()) return

  try {
    const id = Number(route.params.id)
    const res = await documentAPI.checkFavorited(id)
    if (res.code === 200) {
      isFavorited.value = res.data === true
    }
  } catch {
    isFavorited.value = false
  }
}

// 投票处理
const handleVote = async (voteType: 'up' | 'down') => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const id = Number(route.params.id)

    if (userVote.value?.voteType === voteType) {
      // 取消投票
      await documentAPI.cancelVote(id)
      userVote.value = null

      if (document.value) {
        if (voteType === 'up') {
          document.value.likeCount = Math.max(0, (document.value.likeCount || 0) - 1)
        } else {
          document.value.dislikeCount = Math.max(0, (document.value.dislikeCount || 0) - 1)
        }
      }
      ElMessage.success('已取消')
    } else {
      const oldVoteType = userVote.value?.voteType

      const res = await documentAPI.vote(id, voteType)
      if (res.code === 200) {
        userVote.value = { documentId: id, userId: currentUserId.value!, voteType }

        if (document.value) {
          if (oldVoteType) {
            if (oldVoteType === 'up') {
              document.value.likeCount = Math.max(0, (document.value.likeCount || 0) - 1)
            } else {
              document.value.dislikeCount = Math.max(0, (document.value.dislikeCount || 0) - 1)
            }
          }

          if (voteType === 'up') {
            document.value.likeCount = (document.value.likeCount || 0) + 1
          } else {
            document.value.dislikeCount = (document.value.dislikeCount || 0) + 1
          }
        }
        ElMessage.success(voteType === 'up' ? '已点赞' : '已踩')
      }
    }
  } catch (error) {
    console.error('投票失败:', error)
    ElMessage.error('操作失败')
  }
}

// 切换收藏
const toggleFavorite = async () => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const id = Number(route.params.id)

    if (isFavorited.value) {
      await documentAPI.removeFavorite(id)
      isFavorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await documentAPI.addFavorite(id)
      isFavorited.value = true
      ElMessage.success('已收藏')
    }
  } catch (error) {
    console.error('收藏操作失败:', error)
    ElMessage.error('操作失败')
  }
}

// 显示版本历史
const showVersionHistory = () => {
  versionDialogVisible.value = true
}

// 查看指定版本
const viewVersion = (version: DocumentVersion) => {
  currentVersion.value = version
  viewingVersion.value = true
  versionDialogVisible.value = false
}

// 退出版本查看
const exitVersionView = () => {
  viewingVersion.value = false
  currentVersion.value = null
}

// 编辑文档 - 跳转到编辑页面
const editDocument = () => {
  router.push(`/lab/docs/${route.params.id}/edit`)
}

// 删除文档
const deleteDocument = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文档吗？此操作不可恢复。', '删除文档', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const id = Number(route.params.id)
    const res = await documentAPI.deleteDocument(id)
    if (res.code === 200) {
      ElMessage.success('已删除')
      router.push('/lab/docs')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 返回列表
const goBack = () => {
  router.push('/lab/docs')
}

// 生成AI摘要
const generateSummary = async () => {
  if (summaryLoading.value || !document.value) return

  summaryLoading.value = true
  summaryError.value = ''

  try {
    const res = await documentAPI.generateSummary(document.value.id)
    if (res.code === 200 && res.data) {
      document.value.summary = res.data
      ElMessage.success('摘要生成成功')
      // 触发打字机效果
      nextTick(() => {
        startTypewriter(res.data)
      })
    } else {
      summaryError.value = res.message || '生成失败'
      ElMessage.error(summaryError.value)
    }
  } catch (error) {
    console.error('生成摘要失败:', error)
    summaryError.value = '生成摘要失败，请稍后重试'
    ElMessage.error(summaryError.value)
  } finally {
    summaryLoading.value = false
  }
}

// 初始化
onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([
      loadDocument(),
      loadVersions(),
      loadUserVote(),
      loadFavoriteStatus()
    ])
  } finally {
    loading.value = false
  }

  // 确保 DOM 渲染完成后再启动阅读功能
  await nextTick()

  // 启动打字机效果（如果有摘要）
  if (document.value?.summary) {
    setTimeout(() => {
      startTypewriter(document.value!.summary!)
    }, 300)
  }

  // 添加滚动监听
  window.addEventListener('scroll', updateReadingProgress, { passive: true })

  // 延迟一点时间确保页面完全加载
  setTimeout(() => {
    updateReadingProgress()
    // 开始计时
    startReadingTimer()
  }, 100)
})

// 清理
onUnmounted(() => {
  window.removeEventListener('scroll', updateReadingProgress)
  stopReadingTimer()
  stopTypewriter()
})
</script>

<template>
  <div class="page_">
    <!-- 阅读进度条 -->
    <div class="reading-progress-bar" :style="{ width: readingProgress + '%' }"></div>

    <!-- 阅读统计浮动框 -->
    <div class="reading-stats" v-if="!loading && document">
      <div class="stat-item">
        <el-icon><Timer /></el-icon>
        <span>{{ formattedReadingTime }}</span>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-item progress">
        <span class="progress-text">{{ readingProgress }}%</span>
      </div>
    </div>

    <!-- 页面 Banner -->
    <Swiper :src="getDocHero(Number(route.params.id))" :Ripple="true">
      <div class="box">
        <!-- 文档标题 -->
        <div class="title">{{ document?.title || '加载中...' }}</div>

        <!-- 文档信息 -->
        <div class="info" v-if="document">
          <span>
            <el-icon><Clock /></el-icon> {{ moment(document.createdAt).format('YYYY-MM-DD HH:mm') }}
          </span>
          <span>
            <el-icon><View /></el-icon> {{ document.viewCount }}
          </span>
          <span>
            <el-icon><DocumentIcon /></el-icon> {{ formattedWordCount }}
          </span>
          <span v-if="document.categoryName">
            <el-icon><PriceTag /></el-icon> {{ document.categoryName }}
          </span>
          <span>
            <el-icon><User /></el-icon> {{ document.authorRealName || document.authorNickname || document.authorName }}
          </span>
        </div>
      </div>
    </Swiper>

    <!-- 主体内容 -->
    <Frame>
      <!-- AI摘要卡片 -->
      <div class="summary-card" v-if="document && !viewingVersion">
        <div class="summary-header">
          <div class="summary-title">
            <el-icon><DocumentIcon /></el-icon>
            <span>文章摘要</span>
          </div>
          <div class="summary-badge">
            <el-icon><MagicStick /></el-icon>
            <span>DeepSeek R1</span>
          </div>
        </div>
        <div class="summary-content">
          <template v-if="document.summary">
            <p class="typewriter-text">
              {{ typedSummary }}<span class="cursor" v-if="isTyping">|</span>
            </p>
          </template>
          <template v-else-if="summaryLoading">
            <div class="summary-loading">
              <el-icon class="is-loading"><Loading /></el-icon>
              <span>正在生成摘要...</span>
            </div>
          </template>
          <template v-else>
            <div class="summary-empty">
              <p>暂无摘要</p>
              <el-button type="primary" size="small" @click="generateSummary" :loading="summaryLoading">
                <span>AI 生成摘要</span>
              </el-button>
            </div>
          </template>
        </div>
      </div>

      <div class="article" v-loading="loading">
        <!-- 版本提示 -->
        <div class="version-tip" v-if="viewingVersion && currentVersion">
          <span>📌 当前查看：历史版本 {{ currentVersionNumber }}</span>
          <a @click="exitVersionView">← 返回最新版本</a>
        </div>

        <!-- Markdown 内容 -->
        <v-md-preview
          :text="viewingVersion && currentVersion ? currentVersion.content : (document?.content || '')"
          class="content"
          v-if="document"
        />

        <!-- 操作区域 -->
        <div class="doc-actions" v-if="document && !viewingVersion">
          <!-- 投票按钮 -->
          <div class="vote-btns">
            <div
              class="vote-item like"
              :class="{ active: userVote?.voteType === 'up' }"
              @click="handleVote('up')"
            >
              <el-icon><Top /></el-icon>
              <span>点赞 {{ document.likeCount || 0 }}</span>
            </div>
            <div
              class="vote-item dislike"
              :class="{ active: userVote?.voteType === 'down' }"
              @click="handleVote('down')"
            >
              <el-icon><Bottom /></el-icon>
              <span>踩 {{ document.dislikeCount || 0 }}</span>
            </div>
          </div>

          <!-- 功能按钮 -->
          <div class="action-btns">
            <div class="action-item" :class="{ active: isFavorited }" @click="toggleFavorite">
              <el-icon><component :is="isFavorited ? StarFilled : Star" /></el-icon>
              <span>{{ isFavorited ? '已收藏' : '收藏' }}</span>
            </div>
            <div class="action-item" @click="showVersionHistory">
              <el-icon><Clock /></el-icon>
              <span>版本历史</span>
            </div>
            <div class="action-item" v-if="isAuthor" @click="editDocument">
              <el-icon><Edit /></el-icon>
              <span>编辑</span>
            </div>
            <div class="action-item danger" v-if="isAuthor" @click="deleteDocument">
              <el-icon><Delete /></el-icon>
              <span>删除</span>
            </div>
            <div class="action-item" @click="goBack">
              <el-icon><Back /></el-icon>
              <span>返回</span>
            </div>
          </div>
        </div>

        <!-- 评论区 -->
        <DocComment :documentId="Number(route.params.id)" v-if="!viewingVersion" />
      </div>
    </Frame>

    <!-- 版本历史对话框 -->
    <el-dialog v-model="versionDialogVisible" title="版本历史" width="600px">
      <el-timeline v-if="versions.length > 0">
        <el-timeline-item
          v-for="version in versions"
          :key="version.id"
          :timestamp="moment(version.createdAt).format('YYYY-MM-DD HH:mm')"
          placement="top"
        >
          <div class="version-item">
            <div class="version-info">
              <el-tag size="small">版本 {{ version.versionNumber }}</el-tag>
              <span class="editor-name" v-if="version.editorName">
                {{ version.editorName }}
              </span>
            </div>
            <el-button type="primary" size="small" @click="viewVersion(version)">
              查看此版本
            </el-button>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无版本历史" />
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// 阅读进度条
.reading-progress-bar {
  position: fixed;
  top: 60px;
  left: 0;
  height: 3px;
  background: linear-gradient(90deg, $color, #8b5cf6);
  z-index: 1000;
  transition: width 0.1s ease-out;
  box-shadow: 0 0 10px rgba(83, 157, 253, 0.5);
}

// 阅读统计浮动框
.reading-stats {
  position: fixed;
  bottom: 30px;
  right: 30px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1), 0 0 0 1px rgba(83, 157, 253, 0.1);
  z-index: 100;
  animation: float-in 0.4s ease-out;

  .stat-item {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    color: #666;
    font-weight: 500;

    .el-icon {
      font-size: 16px;
      color: $color;
    }

    &.progress {
      .progress-text {
        font-size: 14px;
        font-weight: 600;
        color: $color;
        min-width: 40px;
        text-align: center;
      }
    }
  }

  .stat-divider {
    width: 1px;
    height: 20px;
    background: #e5e5e5;
  }

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 6px 25px rgba(0, 0, 0, 0.12), 0 0 0 1px rgba(83, 157, 253, 0.2);
  }

  transition: all 0.3s ease;
}

@keyframes float-in {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// AI摘要卡片
.summary-card {
  background: #f8f9fa;
  border-radius: $round;
  padding: 20px 24px;
  margin-bottom: 20px;
  border: 1px solid $borderColor;

  .summary-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .summary-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 15px;
      font-weight: 600;
      color: $textColor;

      .el-icon {
        font-size: 18px;
        color: $color;
      }
    }

    .summary-badge {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 4px 10px;
      background: #fff;
      border: 1px solid $borderColor;
      border-radius: 20px;
      font-size: 12px;
      color: #666;

      .el-icon {
        font-size: 14px;
        color: $color;
      }
    }
  }

  .summary-content {
    p {
      margin: 0;
      font-size: 14px;
      line-height: 1.8;
      color: #555;
    }

    .typewriter-text {
      .cursor {
        display: inline-block;
        color: $color;
        font-weight: 600;
        animation: cursor-blink 0.8s infinite;
        margin-left: 2px;
      }
    }

    @keyframes cursor-blink {
      0%, 100% { opacity: 1; }
      50% { opacity: 0; }
    }

    .summary-loading {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 10px;
      padding: 15px;
      font-size: 14px;
      color: #666;

      .el-icon {
        font-size: 18px;
        color: $color;
      }
    }

    .summary-empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 10px;

      p {
        margin: 0;
        font-size: 14px;
        color: #999;
      }

      .el-button {
        .el-icon {
          margin-right: 4px;
        }
      }
    }
  }
}

.page_ {
  :deep(.directory) {
    margin-top: 0;
  }

  // Banner 样式
  .box {
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
    height: 100%;
    background: rgba(0, 0, 0, 0.3);

    .title {
      color: #fff;
      font-size: 40px;
      margin-bottom: 40px;
      text-align: center;
      max-width: 80%;
      text-shadow: 0 0.1875rem 0.5rem #1c1f21;
    }

    .info {
      font-size: 14px;
      font-weight: 400;
      display: flex;
      gap: 20px;

      span {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        color: #fff;

        .el-icon {
          padding: 5px;
          border-radius: 50%;
          color: #fff;
          font-size: 14px;
        }

        &:nth-child(1) .el-icon { background-color: #539dfd; } // 时间
        &:nth-child(2) .el-icon { background-color: #eb373a; } // 阅读量
        &:nth-child(3) .el-icon { background-color: #22c55e; } // 字数
        &:nth-child(4) .el-icon { background-color: #f5a630; } // 分类
        &:nth-child(5) .el-icon { background-color: #b335ec; } // 作者
      }
    }
  }
}

// 文章内容
.article {
  overflow: hidden;
  position: relative;
  padding: 30px;
  line-height: 2.3;
  background-color: #fff;
  border-radius: $round;
  box-shadow: $boxShadow;

  // 版本提示
  .version-tip {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 8px 16px;
    margin-bottom: 20px;
    background: #fff8e6;
    border: 1px solid #f5a630;
    border-radius: $round;
    font-size: 13px;
    color: #b45309;

    span {
      font-weight: 500;
    }

    a {
      color: $color;
      cursor: pointer;
      font-size: 13px;
      text-decoration: none;
      transition: all $move;

      &:hover {
        text-decoration: underline;
        opacity: 0.8;
      }
    }
  }

  // Markdown 内容
  .content {
    font-size: 15px;
    transition: color $move;

    :deep(.github-markdown-body) { padding: 0; }

    :deep(img) {
      display: block;
      width: 65%;
      margin: 15px auto;
      border-radius: $round;
      cursor: pointer;
    }

    :deep(p a) {
      display: inline-block;
      border-radius: 5px;
      padding: 0 5px;
      color: $color;
      transition: all $move;
      &:hover {
        color: #fff;
        background-color: $color;
      }
    }

    :deep(pre) {
      margin: 10px 0;
      border-radius: 5px;
      overflow: hidden;
      line-height: normal;
    }

    :deep(p code) {
      padding: 2px 5px;
      border-radius: 3px;
      color: $color;
      font-family: "Consolas";
      background-color: #fafafa;
      transition: background-color $move;
    }

    :deep(.hljs) { font-family: 'Consolas'; }

    :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
      scroll-margin-top: 80px;
      transition: color $move;
    }

    :deep(h1) {
      padding-bottom: 20px;
      border-bottom: 1px dashed $underBorderColor;
      font-weight: 700;
      text-align: center;
      transition: border-bottom $move;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    :deep(h2) {
      position: relative;
      padding-left: 20px;
      border-bottom: none;
      font-size: 22px;
    }

    :deep(h2::before) {
      content: "";
      position: absolute;
      left: 0;
      top: 50%;
      transform: translateY(-60%);
      width: 5px;
      height: 70%;
      border-radius: $round;
      background-color: $color;
    }

    :deep(h3) {
      display: inline-block;
      position: relative;
      margin: 10px 0;
      transition: border-bottom $move;
    }

    :deep(h3::before) {
      content: "";
      position: absolute;
      bottom: 5px;
      width: 80%;
      height: 35%;
      border-radius: $round;
      background-color: $color;
      opacity: 0.4;
    }

    :deep(h4) {
      display: flex;
      align-items: center;
    }

    :deep(h4::before) {
      content: "#";
      color: $color;
      padding-right: 5px;
      font-size: 25px;
      vertical-align: middle;
    }

    :deep(blockquote) {
      padding: 20px;
      border-radius: $round;
      background-color: #fafafa;
      transition: background-color $move;
    }

    :deep(strong) { color: #333; }
  }

  // 操作区域
  .doc-actions {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: 15px;
    padding-top: 30px;
    margin-top: 30px;
    border-top: 1px dashed $borderColor;

    // 投票按钮
    .vote-btns {
      display: flex;
      gap: 8px;

      .vote-item {
        display: flex;
        align-items: center;
        gap: 4px;
        padding: 8px 15px;
        font-size: 13px;
        border: 1px solid $borderColor;
        border-radius: 20px;
        color: #666;
        cursor: pointer;
        transition: all $move;

        .el-icon { font-size: 16px; }

        &.like:hover, &.like.active {
          border-color: #22c55e;
          color: #22c55e;
          background: rgba(34, 197, 94, 0.05);
        }

        &.dislike:hover, &.dislike.active {
          border-color: #ef4444;
          color: #ef4444;
          background: rgba(239, 68, 68, 0.05);
        }
      }
    }

    // 功能按钮
    .action-btns {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;

      .action-item {
        display: flex;
        align-items: center;
        gap: 4px;
        padding: 8px 15px;
        font-size: 13px;
        color: #666;
        cursor: pointer;
        border-radius: 20px;
        border: 1px solid transparent;
        transition: all $move;

        .el-icon { font-size: 16px; }

        &:hover {
          color: $color;
          background: rgba(83, 157, 253, 0.08);
          border-color: rgba(83, 157, 253, 0.3);
        }

        &.active {
          color: #f5a630;
          background: rgba(245, 166, 48, 0.08);
          border-color: rgba(245, 166, 48, 0.3);
        }

        &.danger:hover {
          color: #ef4444;
          background: rgba(239, 68, 68, 0.08);
          border-color: rgba(239, 68, 68, 0.3);
        }
      }
    }
  }
}

// 版本项
.version-item {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .version-info {
    display: flex;
    align-items: center;
    gap: 10px;

    .editor-name {
      font-size: 13px;
      color: #666;
    }
  }
}

// 响应式
@media (max-width: 768px) {
  .page_ .box {
    .title {
      font-size: 24px;
      margin-bottom: 20px;
      padding: 0 16px;
    }
    .info {
      flex-wrap: wrap;
      justify-content: center;
      gap: 8px;

      span {
        margin: 0;
        font-size: 12px;
      }
    }
  }

  .reading-stats {
    bottom: 80px;
    right: 16px;
    padding: 10px 16px;
    gap: 10px;

    .stat-item {
      font-size: 12px;

      .el-icon {
        font-size: 14px;
      }
    }
  }

  .summary-card {
    padding: 16px;
    margin-bottom: 16px;

    .summary-header {
      flex-direction: column;
      align-items: flex-start;
      gap: 10px;

      .summary-title {
        font-size: 14px;
      }
    }

    .summary-content p {
      font-size: 13px;
    }
  }

  .article {
    padding: 20px 16px;

    .content {
      font-size: 14px;

      :deep(img) {
        width: 100%;
      }

      :deep(h1) {
        font-size: 20px;
      }

      :deep(h2) {
        font-size: 18px;
        padding-left: 14px;
      }

      :deep(h3) {
        font-size: 16px;
      }
    }

    .doc-actions {
      flex-direction: column;
      align-items: stretch;
      gap: 12px;

      .vote-btns {
        justify-content: center;

        .vote-item {
          padding: 10px 20px;
          flex: 1;
          justify-content: center;
        }
      }

      .action-btns {
        justify-content: center;
        flex-wrap: wrap;

        .action-item {
          padding: 8px 12px;
          font-size: 12px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .page_ .box {
    .title {
      font-size: 20px;
      margin-bottom: 16px;
    }

    .info span {
      font-size: 11px;

      .el-icon {
        padding: 4px;
        font-size: 12px;
      }
    }
  }

  .reading-stats {
    bottom: 75px;
    right: 12px;
    left: 12px;
    justify-content: center;
    padding: 8px 12px;
  }

  .summary-card {
    padding: 14px;
    border-radius: 12px;
  }

  .article {
    padding: 16px 12px;
    border-radius: 12px;

    .version-tip {
      padding: 8px 12px;
      font-size: 12px;
      flex-direction: column;
      gap: 6px;
      text-align: center;

      span {
        font-size: 12px;
      }

      a {
        font-size: 12px;
      }
    }

    .doc-actions {
      .vote-btns .vote-item {
        padding: 8px 16px;
        font-size: 12px;
      }

      .action-btns .action-item {
        padding: 6px 10px;
        font-size: 11px;

        .el-icon {
          font-size: 14px;
        }
      }
    }
  }
}

@media (max-width: 375px) {
  .page_ .box .title {
    font-size: 18px;
  }

  .article {
    padding: 14px 10px;

    .content {
      font-size: 13px;
      line-height: 2;

      :deep(h1) {
        font-size: 18px;
        padding-bottom: 14px;
      }

      :deep(h2) {
        font-size: 16px;
      }
    }
  }
}

// 底部导航时的额外间距
@media (max-width: 900px) {
  .page_ {
    padding-bottom: 70px;
  }
}
</style>

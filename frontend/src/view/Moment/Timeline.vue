<script setup lang="ts">
/**
 * Moment Timeline - 动态墙
 * 社交流设计风格
 */
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type UploadFile, type UploadFiles } from 'element-plus'
import { Star, Picture, User, ChatDotRound, Plus, Top, Document, ChatLineSquare, StarFilled, Iphone } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/User'
import QrcodeUpload from '@/components/QrcodeUpload/index.vue'
import type { MobileUploadImage } from '@/api/MobileUpload'
import { momentAPI } from '@/api/Moment'
import { fileAPI } from '@/api/File'
import { getAnonymousToken } from '@/utils/AnonymousToken'
import type {
  Moment,
  MomentComment,
  PublishMomentData,
  AddMomentCommentData
} from '@/types/Moment'
import moment from 'moment'

const router = useRouter()
const userStore = useUserStore()

// Hero 背景图
const heroImage = 'https://4kwallpapers.com/images/walls/thumbs_2t/11466.jpg'

// ==================== State ====================

const moments = ref<Moment[]>([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)
const size = ref(20)
const hasMore = ref(true)
const loadingMore = ref(false)

// Comments
const commentsMap = ref<Record<number, MomentComment[]>>({})
const commentCountsMap = ref<Record<number, number>>({})
const expandedComments = ref<Set<number>>(new Set())
const commentInputs = ref<Record<number, string>>({})
const commentLoading = ref(false)

// Reactions
const likesMap = ref<Record<number, number>>({})
const likedMap = ref<Record<number, boolean>>({})

// Favorites
const favoritedIds = ref<Set<number>>(new Set())

// Publish
const showPublishDialog = ref(false)
const publishing = ref(false)
const uploadedImages = ref<string[]>([])
const imageFileList = ref<UploadFile[]>([])
const uploadingImage = ref(false)

// 二维码上传
const showQrcodeUpload = ref(false)

const publishForm = reactive<{
  content: string
  isAnonymous: boolean
}>({
  content: '',
  isAnonymous: false
})

// ==================== Computed ====================

const isLoggedIn = computed(() => userStore.isLoggedIn())

// ==================== Methods ====================

const fetchTimeline = async (isLoadMore = false) => {
  if (isLoadMore) {
    loadingMore.value = true
  } else {
    loading.value = true
  }

  try {
    const res = await momentAPI.getTimeline({
      pageNum: page.value,
      pageSize: size.value
    })

    if (res.code === 200) {
      const newMoments = res.data.records || res.data.result || []
      total.value = res.data.total || 0

      if (isLoadMore) {
        moments.value = [...moments.value, ...newMoments]
      } else {
        moments.value = newMoments
      }

      hasMore.value = moments.value.length < total.value

      if (newMoments.length > 0) {
        await Promise.all([
          fetchReactionsForMoments(newMoments),
          fetchCommentCountsForMoments(newMoments),
          checkFavoritedForMoments(newMoments)
        ])
      }
    }
  } catch (error) {
    console.error('加载动态失败:', error)
    ElMessage.error('加载动态失败')
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const fetchReactionsForMoments = async (momentsList: Moment[]) => {
  const promises = momentsList.map(async (m) => {
    try {
      const res = await momentAPI.getReactionStats(m.id)
      if (res.code === 200 && res.data) {
        const stats = res.data as Array<{reaction_type: string, count: number}>
        const totalCount = stats.reduce((sum, item) => sum + (item.count || 0), 0)
        likesMap.value[m.id] = totalCount
      }
    } catch {
      likesMap.value[m.id] = 0
    }
  })
  await Promise.all(promises)

  if (isLoggedIn.value) {
    await fetchMyReactionsForMoments(momentsList)
  }
}

const fetchMyReactionsForMoments = async (momentsList: Moment[]) => {
  if (!isLoggedIn.value) return

  const promises = momentsList.map(async (m) => {
    try {
      const res = await momentAPI.getMyReaction(m.id)
      if (res.code === 200) {
        likedMap.value[m.id] = res.data?.reactionType != null
      }
    } catch {
      likedMap.value[m.id] = false
    }
  })
  await Promise.all(promises)
}

const fetchCommentCountsForMoments = async (momentsList: Moment[]) => {
  try {
    const momentIds = momentsList.map((m) => m.id)
    const res = await momentAPI.getCommentCounts(momentIds)
    if (res.code === 200) {
      Object.assign(commentCountsMap.value, res.data || {})
    }
  } catch {
    // Silent fail
  }
}

const checkFavoritedForMoments = async (momentsList: Moment[]) => {
  if (!isLoggedIn.value) return

  try {
    const momentIds = momentsList.map((m) => m.id)
    const res = await momentAPI.checkFavorited(momentIds)
    if (res.code === 200) {
      const favorited = res.data || []
      if (Array.isArray(favorited)) {
        favorited.forEach(id => favoritedIds.value.add(Number(id)))
      }
    }
  } catch {
    // Silent fail
  }
}

const loadMore = () => {
  if (loadingMore.value || !hasMore.value) return
  page.value++
  fetchTimeline(true)
}

const formatTime = (time: string): string => {
  return moment(time).format('YYYY-MM-DD HH:mm')
}

const formatRelativeTime = (time: string): string => {
  const date = new Date(time)
  const now = new Date()
  const diff = Math.floor((now.getTime() - date.getTime()) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)}分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}小时前`
  if (diff < 604800) return `${Math.floor(diff / 86400)}天前`
  return moment(time).format('MM-DD')
}

const getDisplayName = (m: Moment): string => {
  if (m.isAnonymous === 1) return '匿名用户'
  return m.realName || m.nickname || m.username || '未知用户'
}

const getAvatar = (m: Moment): string => {
  if (m.isAnonymous === 1) return ''
  return m.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${m.username}`
}

const goToUserHomepage = (m: Moment) => {
  if (m.isAnonymous === 1 || !m.userId) return
  router.push(`/lab/homepage/${m.userId}`)
}

const parseImages = (images: string | undefined): string[] => {
  if (!images) return []
  try {
    const parsed = JSON.parse(images)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

// ==================== Reactions ====================

const handleLike = async (momentId: number) => {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后点赞')
    return
  }

  try {
    const res = await momentAPI.toggleReaction(momentId, 'like')
    if (res.code === 200) {
      const wasLiked = likedMap.value[momentId]
      likedMap.value[momentId] = !wasLiked

      if (wasLiked) {
        likesMap.value[momentId] = Math.max(0, (likesMap.value[momentId] || 1) - 1)
        ElMessage({
          message: '取消点赞',
          type: 'info',
          duration: 1500
        })
      } else {
        likesMap.value[momentId] = (likesMap.value[momentId] || 0) + 1
        ElMessage({
          message: '点赞成功',
          type: 'success',
          duration: 1500
        })
      }
    }
  } catch {
    ElMessage.error('操作失败，请稍后重试')
  }
}

// ==================== Comments ====================

const toggleComments = async (momentId: number) => {
  if (expandedComments.value.has(momentId)) {
    expandedComments.value.delete(momentId)
  } else {
    expandedComments.value.add(momentId)
    await fetchComments(momentId)
  }
}

const fetchComments = async (momentId: number) => {
  commentLoading.value = true
  try {
    const res = await momentAPI.getComments(momentId)
    if (res.code === 200) {
      commentsMap.value[momentId] = res.data || []
    }
  } catch {
    ElMessage.error('加载评论失败')
  } finally {
    commentLoading.value = false
  }
}

const handleAddComment = async (momentId: number) => {
  const content = commentInputs.value[momentId]?.trim()
  if (!content) {
    ElMessage.warning('请输入评论内容')
    return
  }

  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后评论')
    return
  }

  try {
    const data: AddMomentCommentData = {
      content,
      isAnonymous: 0
    }

    const res = await momentAPI.addComment(momentId, data)
    if (res.code === 200) {
      ElMessage.success('评论发表成功')
      commentInputs.value[momentId] = ''
      await fetchComments(momentId)
      if (commentCountsMap.value[momentId] !== undefined) {
        commentCountsMap.value[momentId]++
      }
    }
  } catch {
    ElMessage.error('评论失败，请稍后重试')
  }
}

const getCommentDisplayName = (comment: MomentComment): string => {
  if (comment.isAnonymous === 1) return '匿名用户'
  return comment.realName || comment.nickname || comment.username || '用户'
}

// ==================== Favorites ====================

const toggleFavorite = async (momentId: number) => {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录后收藏')
    return
  }

  try {
    if (favoritedIds.value.has(momentId)) {
      await momentAPI.removeFavorite(momentId)
      favoritedIds.value.delete(momentId)
      ElMessage({
        message: '已取消收藏',
        type: 'info',
        duration: 1500
      })
    } else {
      await momentAPI.addFavorite(momentId)
      favoritedIds.value.add(momentId)
      ElMessage({
        message: '收藏成功',
        type: 'success',
        duration: 1500
      })
    }
  } catch {
    ElMessage.error('操作失败，请稍后重试')
  }
}

// ==================== Publish ====================

const openPublishDialog = () => {
  if (!isLoggedIn.value) {
    ElMessage.warning('请先登录')
    return
  }
  showPublishDialog.value = true
}

const handleImageChange = async (file: UploadFile, fileList: UploadFiles) => {
  if (!file.raw) return

  const isImage = file.raw.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片')
    imageFileList.value = fileList.filter((f) => f.uid !== file.uid)
    return
  }

  uploadingImage.value = true
  try {
    const res = await fileAPI.uploadImage(file.raw)
    if (res.code === 200) {
      uploadedImages.value.push(res.data.url)
    }
  } catch {
    ElMessage.error('上传失败')
    imageFileList.value = fileList.filter((f) => f.uid !== file.uid)
  } finally {
    uploadingImage.value = false
  }
}

const handleImageRemove = (file: UploadFile) => {
  const index = imageFileList.value.findIndex((f) => f.uid === file.uid)
  if (index > -1 && uploadedImages.value[index]) {
    uploadedImages.value.splice(index, 1)
  }
}

// 手机扫码上传成功回调
const handleQrcodeUploadSuccess = (images: MobileUploadImage[]) => {
  // 将图片 URL 添加到已上传列表
  const newUrls = images.map(img => img.imageUrl)
  uploadedImages.value.push(...newUrls)

  // 同时添加到 fileList 用于显示
  images.forEach((img, index) => {
    imageFileList.value.push({
      uid: Date.now() + index,
      name: img.filename,
      status: 'success',
      url: img.imageUrl
    } as UploadFile)
  })

  ElMessage.success(`已添加 ${images.length} 张图片`)
}

const cancelPublish = () => {
  showPublishDialog.value = false
  publishForm.content = ''
  publishForm.isAnonymous = false
  uploadedImages.value = []
  imageFileList.value = []
}

const handlePublish = async () => {
  if (!publishForm.content.trim()) {
    ElMessage.warning('请输入内容')
    return
  }

  publishing.value = true
  try {
    const data: PublishMomentData = {
      content: publishForm.content.trim(),
      images: uploadedImages.value.length > 0 ? JSON.stringify(uploadedImages.value) : undefined,
      isAnonymous: publishForm.isAnonymous ? 1 : 0,
      anonymousToken: publishForm.isAnonymous ? getAnonymousToken() : undefined
    }

    const res = await momentAPI.publishMoment(data)
    if (res.code === 200) {
      ElMessage.success('发布成功')
      cancelPublish()
      page.value = 1
      await fetchTimeline()
    }
  } catch {
    ElMessage.error('发布失败')
  } finally {
    publishing.value = false
  }
}

// ==================== Delete ====================

const canDelete = (m: Moment): boolean => {
  if (!isLoggedIn.value && m.isAnonymous !== 1) return false
  if (m.isAnonymous === 1) return true
  return m.userId === userStore.userInfo?.id
}

const handleDelete = async (momentId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这条动态吗？', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const m = moments.value.find((item) => item.id === momentId)
    const anonymousToken = m?.isAnonymous === 1 ? getAnonymousToken() : undefined

    const res = await momentAPI.deleteMoment(momentId, anonymousToken)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      moments.value = moments.value.filter((item) => item.id !== momentId)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// ==================== Lifecycle ====================

onMounted(() => {
  fetchTimeline()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">动态墙</div>
      <div class="info">
        <span><el-icon><Document /></el-icon> {{ total }} 条动态</span>
        <span><el-icon><User /></el-icon> 分享日常与心得</span>
        <span><el-icon><ChatLineSquare /></el-icon> 互动交流</span>
      </div>
    </div>
  </Swiper>

  <!-- 主内容区 -->
  <div class="moments-page">
    <div class="moments-main">
      <!-- 页面标题区 -->
      <div class="page-header">
        <span class="section-badge">Moments</span>
        <h2 class="section-title">实验室动态</h2>
        <p class="section-desc">分享你的日常与心得体会</p>
      </div>

      <!-- 发布入口卡片 -->
      <div class="publish-card" v-if="isLoggedIn">
        <div class="publish-header">
          <div class="avatar-glow">
            <img
              :src="userStore.userInfo?.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userStore.userInfo?.username}`"
              class="user-avatar"
            />
          </div>
          <div class="publish-input-area" @click="openPublishDialog">
            <span class="placeholder">{{ userStore.userInfo?.realName || userStore.userInfo?.nickname }}，分享你的想法...</span>
          </div>
        </div>
        <div class="publish-actions">
          <div class="action-btns">
            <span class="action-btn" @click="openPublishDialog">
              <el-icon><Picture /></el-icon> 图片
            </span>
          </div>
          <el-button type="primary" round class="publish-btn" @click="openPublishDialog">
            发布动态
          </el-button>
        </div>
      </div>

      <!-- 未登录提示 -->
      <div class="login-prompt" v-else>
        <div class="prompt-icon">💬</div>
        <p>登录后即可发布动态、点赞和评论</p>
      </div>

      <!-- 动态流 -->
      <div class="moments-feed" v-loading="loading" element-loading-text="加载中...">
        <TransitionGroup name="moment-list">
          <div
            v-for="m in moments"
            :key="m.id"
            class="moment-card"
            :class="{ pinned: m.isPinned === 1 }"
          >
            <!-- 置顶标记 -->
            <div v-if="m.isPinned === 1" class="pinned-badge">
              <el-icon><Top /></el-icon> 置顶
            </div>

            <!-- 卡片头部 -->
            <div class="card-header">
              <div class="author-info" @click="goToUserHomepage(m)">
                <div class="avatar-wrapper">
                  <img v-if="getAvatar(m)" :src="getAvatar(m)" class="avatar" />
                  <div v-else class="avatar avatar-anonymous">
                    <el-icon><User /></el-icon>
                  </div>
                  <div class="avatar-ring"></div>
                </div>
                <div class="author-detail">
                  <span class="author-name">
                    {{ getDisplayName(m) }}
                    <span v-if="m.isAnonymous === 1" class="badge anonymous">匿名</span>
                  </span>
                  <span class="post-time" :title="formatTime(m.createdAt)">
                    {{ formatRelativeTime(m.createdAt) }}
                  </span>
                </div>
              </div>

              <!-- 删除按钮 -->
              <span v-if="canDelete(m)" class="delete-btn" @click="handleDelete(m.id)" title="删除">
                ×
              </span>
            </div>

            <!-- 内容区域 -->
            <div class="card-body">
              <p class="content-text">{{ m.content }}</p>

              <!-- 图片展示 -->
              <div v-if="parseImages(m.images).length > 0" class="image-grid" :class="`grid-${Math.min(parseImages(m.images).length, 3)}`">
                <el-image
                  v-for="(img, idx) in parseImages(m.images)"
                  :key="idx"
                  :src="img"
                  :preview-src-list="parseImages(m.images)"
                  :initial-index="idx"
                  fit="cover"
                  class="grid-image"
                  lazy
                />
              </div>
            </div>

            <!-- 互动栏 -->
            <div class="card-footer">
              <div class="interaction-bar">
                <span
                  class="interact-btn like-btn"
                  :class="{ active: likedMap[m.id] }"
                  @click="handleLike(m.id)"
                >
                  <span class="btn-icon">{{ likedMap[m.id] ? '❤️' : '🤍' }}</span>
                  <span class="btn-text">{{ likesMap[m.id] || 0 }}</span>
                </span>

                <span
                  class="interact-btn comment-btn"
                  :class="{ active: expandedComments.has(m.id) }"
                  @click="toggleComments(m.id)"
                >
                  <span class="btn-icon">💬</span>
                  <span class="btn-text">{{ commentCountsMap[m.id] || 0 }}</span>
                </span>

                <span
                  class="interact-btn favorite-btn"
                  :class="{ active: favoritedIds.has(m.id) }"
                  @click="toggleFavorite(m.id)"
                >
                  <el-icon v-if="favoritedIds.has(m.id)"><StarFilled /></el-icon>
                  <el-icon v-else><Star /></el-icon>
                  <span class="btn-text">{{ favoritedIds.has(m.id) ? '已收藏' : '收藏' }}</span>
                </span>
              </div>
            </div>

            <!-- 评论区域 -->
            <Transition name="slide-fade">
              <div v-if="expandedComments.has(m.id)" class="comments-section">
                <div class="comments-wrapper" v-loading="commentLoading">
                  <!-- 评论列表 -->
                  <div v-if="(commentsMap[m.id] || []).length > 0" class="comments-list">
                    <div
                      v-for="comment in commentsMap[m.id]"
                      :key="comment.id"
                      class="comment-item"
                    >
                      <div class="comment-header">
                        <span class="commenter-name">{{ getCommentDisplayName(comment) }}</span>
                        <span class="comment-time">{{ formatRelativeTime(comment.createdAt) }}</span>
                      </div>
                      <p class="comment-content">{{ comment.content }}</p>
                    </div>
                  </div>

                  <!-- 无评论 -->
                  <div v-else class="no-comments">
                    <span>💭 暂无评论，来说两句吧~</span>
                  </div>

                  <!-- 评论输入 -->
                  <div v-if="isLoggedIn" class="comment-input-box">
                    <el-input
                      v-model="commentInputs[m.id]"
                      placeholder="写下你的评论..."
                      size="default"
                      @keyup.enter="handleAddComment(m.id)"
                    >
                      <template #append>
                        <el-button type="primary" @click="handleAddComment(m.id)">发送</el-button>
                      </template>
                    </el-input>
                  </div>
                  <div v-else class="comment-login-tip">
                    🔒 登录后即可评论
                  </div>
                </div>
              </div>
            </Transition>
          </div>
        </TransitionGroup>

        <!-- 空状态 -->
        <Empty info="暂无动态" v-if="!loading && moments.length === 0" />

        <!-- 加载更多 -->
        <div v-if="moments.length > 0" class="load-more-section">
          <el-button
            v-if="hasMore"
            :loading="loadingMore"
            round
            @click="loadMore"
          >
            {{ loadingMore ? '加载中...' : '加载更多' }}
          </el-button>
          <span v-else class="no-more">—— 已经到底了 ——</span>
        </div>
      </div>
    </div>
  </div>

  <!-- 发布弹窗 -->
  <el-dialog
    v-model="showPublishDialog"
    title="发布动态"
    width="520px"
    :close-on-click-modal="false"
    class="publish-dialog"
  >
    <div class="publish-form">
      <el-input
        v-model="publishForm.content"
        type="textarea"
        :rows="5"
        placeholder="此刻的想法..."
        maxlength="1000"
        show-word-limit
        resize="none"
      />

      <div class="upload-section">
        <div class="upload-actions">
          <el-upload
            v-model:file-list="imageFileList"
            :auto-upload="false"
            :on-change="handleImageChange"
            :on-remove="handleImageRemove"
            :limit="9"
            list-type="picture-card"
            accept="image/*"
          >
            <el-icon><Picture /></el-icon>
          </el-upload>
          <div class="qrcode-upload-btn" @click="showQrcodeUpload = true">
            <el-icon><Iphone /></el-icon>
            <span>手机上传</span>
          </div>
        </div>
        <p class="upload-tip">最多可上传 9 张图片，支持手机扫码上传</p>
      </div>

      <el-checkbox v-model="publishForm.isAnonymous">
        <el-icon><User /></el-icon> 匿名发布
      </el-checkbox>
    </div>

    <template #footer>
      <el-button @click="cancelPublish" round>取消</el-button>
      <el-button
        type="primary"
        :loading="publishing || uploadingImage"
        @click="handlePublish"
        round
      >
        {{ uploadingImage ? '上传中...' : '发布' }}
      </el-button>
    </template>
  </el-dialog>

  <!-- 二维码上传组件 -->
  <QrcodeUpload
    v-model="showQrcodeUpload"
    @success="handleQrcodeUploadSuccess"
  />
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// ==================== 动画定义 ====================
@keyframes pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.1);
  }
}

// ==================== Banner 样式 ====================
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);

  .title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin-bottom: 30px;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
    letter-spacing: 4px;
  }

  .info {
    font-size: 14px;
    span {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      margin: 0 16px;
      color: #fff;
      font-weight: 500;

      .el-icon {
        padding: 8px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #539dfd; }
      &:nth-child(2) .el-icon { background-color: #22c55e; }
      &:nth-child(3) .el-icon { background-color: #f59e0b; }
    }
  }
}

// ==================== 页面主体 ====================
.moments-page {
  position: relative;
  background: #f8fafc;
  min-height: 100vh;
}

.page-bg-decor {
  display: none;
}

.moments-main {
  position: relative;
  max-width: 860px;
  margin: 0 auto;
  padding: 50px 20px 80px;
  z-index: 1;
}

// ==================== 页面标题 ====================
.page-header {
  text-align: center;
  margin-bottom: 40px;
}

.section-badge {
  display: inline-block;
  padding: 6px 16px;
  background: rgba($color, 0.1);
  color: $color;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1px;
  text-transform: uppercase;
  border-radius: 20px;
  margin-bottom: 12px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: $textColor;
  margin: 0 0 8px;
  letter-spacing: 2px;
  transition: color $move;
}

.section-desc {
  font-size: 14px;
  color: #9ca3af;
  margin: 0;
}

// ==================== 发布卡片 ====================
.publish-card {
  background: #fff;
  border-radius: 20px;
  padding: 24px;
  margin-bottom: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba($borderColor, 0.5);
  transition: all 0.4s ease;

  &:hover {
    box-shadow: 0 8px 30px rgba($color, 0.1);
    border-color: rgba($color, 0.15);
  }

  .publish-header {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 20px;

    .avatar-glow {
      position: relative;

      &::after {
        content: '';
        position: absolute;
        inset: -3px;
        border-radius: 50%;
        background: linear-gradient(135deg, $color 0%, #22c55e 100%);
        z-index: 0;
        opacity: 0.6;
      }

      .user-avatar {
        position: relative;
        width: 50px;
        height: 50px;
        border-radius: 50%;
        object-fit: cover;
        border: 3px solid #fff;
        z-index: 1;
      }
    }

    .publish-input-area {
      flex: 1;
      padding: 14px 20px;
      background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
      border-radius: 25px;
      cursor: pointer;
      transition: all $move;
      border: 1px solid transparent;

      &:hover {
        background: #fff;
        border-color: rgba($color, 0.3);
        box-shadow: 0 4px 15px rgba($color, 0.1);
      }

      .placeholder {
        color: #9ca3af;
        font-size: 14px;
      }
    }
  }

  .publish-actions {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-top: 16px;
    border-top: 1px solid rgba($borderColor, 0.5);

    .action-btns {
      display: flex;
      gap: 8px;
    }

    .action-btn {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 10px 18px;
      color: #6b7280;
      font-size: 14px;
      cursor: pointer;
      border-radius: 12px;
      transition: all $move;

      .el-icon {
        font-size: 18px;
      }

      &:hover {
        background: rgba($color, 0.08);
        color: $color;
      }
    }

    .publish-btn {
      padding: 10px 24px;
    }
  }
}

// ==================== 未登录提示 ====================
.login-prompt {
  background: #fff;
  border-radius: 20px;
  padding: 40px;
  margin-bottom: 30px;
  text-align: center;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba($borderColor, 0.5);

  .prompt-icon {
    font-size: 40px;
    margin-bottom: 12px;
  }

  p {
    color: #9ca3af;
    font-size: 14px;
    margin: 0;
  }
}

// ==================== 动态卡片 ====================
.moment-card {
  position: relative;
  background: #fff;
  border-radius: 20px;
  margin-bottom: 20px;
  padding: 24px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba($borderColor, 0.5);
  transition: all 0.3s ease;

  &:hover {
    box-shadow: 0 12px 35px rgba($color, 0.1);
    border-color: rgba($color, 0.15);
    transform: translateY(-2px);
  }

  &.pinned {
    border-color: rgba(239, 68, 68, 0.3);
    background: linear-gradient(135deg, #fff 0%, #fef2f2 100%);

    &:hover {
      border-color: rgba(239, 68, 68, 0.5);
    }
  }

  .pinned-badge {
    position: absolute;
    top: 16px;
    right: 16px;
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 4px 12px;
    background: linear-gradient(135deg, #ef4444 0%, #f97316 100%);
    color: #fff;
    font-size: 11px;
    font-weight: 600;
    border-radius: 12px;
    box-shadow: 0 2px 8px rgba(239, 68, 68, 0.3);

    .el-icon {
      font-size: 12px;
    }
  }

  // 头部
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 16px;

    .author-info {
      display: flex;
      align-items: center;
      gap: 14px;
      cursor: pointer;

      .avatar-wrapper {
        position: relative;

        .avatar {
          width: 48px;
          height: 48px;
          border-radius: 50%;
          object-fit: cover;
          border: 2px solid #fff;
          box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
        }

        .avatar-anonymous {
          display: flex;
          align-items: center;
          justify-content: center;
          background: linear-gradient(135deg, #94a3b8 0%, #64748b 100%);
          color: #fff;

          .el-icon {
            font-size: 22px;
          }
        }

        .avatar-ring {
          position: absolute;
          inset: -3px;
          border-radius: 50%;
          border: 2px solid transparent;
          background: linear-gradient(135deg, $color, #22c55e) border-box;
          -webkit-mask: linear-gradient(#fff 0 0) padding-box, linear-gradient(#fff 0 0);
          mask: linear-gradient(#fff 0 0) padding-box, linear-gradient(#fff 0 0);
          -webkit-mask-composite: xor;
          mask-composite: exclude;
          opacity: 0;
          transition: opacity $move;
        }
      }

      &:hover .avatar-ring {
        opacity: 1;
      }

      .author-detail {
        display: flex;
        flex-direction: column;
        gap: 4px;

        .author-name {
          display: flex;
          align-items: center;
          gap: 8px;
          font-size: 15px;
          font-weight: 600;
          color: $textColor;
          transition: color $move;

          .badge {
            padding: 2px 10px;
            font-size: 10px;
            font-weight: 500;
            border-radius: 10px;

            &.anonymous {
              background: rgba(100, 116, 139, 0.12);
              color: #64748b;
            }
          }
        }

        .post-time {
          font-size: 12px;
          color: #9ca3af;
        }
      }

      &:hover .author-name {
        color: $color;
      }
    }

    .delete-btn {
      width: 32px;
      height: 32px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #d1d5db;
      cursor: pointer;
      border-radius: 10px;
      transition: all $move;
      font-size: 20px;
      line-height: 1;

      &:hover {
        background: #fef2f2;
        color: #ef4444;
      }
    }
  }

  // 内容
  .card-body {
    .content-text {
      font-size: 15px;
      line-height: 1.8;
      color: $textColor;
      white-space: pre-wrap;
      word-break: break-word;
      margin: 0 0 16px;
      transition: color $move;
    }

    // 图片网格
    .image-grid {
      display: grid;
      gap: 8px;
      border-radius: 16px;
      overflow: hidden;

      &.grid-1 {
        grid-template-columns: 1fr;

        .grid-image {
          max-height: 400px;
          border-radius: 16px;
        }
      }

      &.grid-2 {
        grid-template-columns: repeat(2, 1fr);

        .grid-image {
          height: 200px;
        }
      }

      &.grid-3 {
        grid-template-columns: repeat(3, 1fr);

        .grid-image {
          height: 150px;
        }
      }

      .grid-image {
        width: 100%;
        object-fit: cover;
        cursor: zoom-in;
        border-radius: 12px;
        transition: transform $move;

        &:hover {
          transform: scale(1.02);
        }
      }
    }
  }

  // 互动栏
  .card-footer {
    padding-top: 16px;
    margin-top: 16px;
    border-top: 1px solid rgba($borderColor, 0.5);

    .interaction-bar {
      display: flex;
      gap: 12px;

      .interact-btn {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 10px 18px;
        background: #f8fafc;
        color: #6b7280;
        font-size: 13px;
        border-radius: 25px;
        cursor: pointer;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
        border: 1px solid transparent;

        .btn-icon {
          font-size: 16px;
          line-height: 1;
        }

        .el-icon {
          font-size: 16px;
        }

        &:hover {
          transform: translateY(-2px);
        }

        &.like-btn {
          &:hover, &.active {
            background: #fef2f2;
            color: #ef4444;
            border-color: rgba(239, 68, 68, 0.2);
          }

          &.active .btn-icon {
            animation: pulse 0.3s ease;
          }
        }

        &.comment-btn {
          &:hover, &.active {
            background: #eff6ff;
            color: $color;
            border-color: rgba($color, 0.2);
          }
        }

        &.favorite-btn {
          &:hover, &.active {
            background: #fefce8;
            color: #f59e0b;
            border-color: rgba(245, 158, 11, 0.2);
          }
        }
      }
    }
  }

  // 评论区域
  .comments-section {
    margin-top: 16px;
    padding-top: 16px;
    border-top: 1px solid rgba($borderColor, 0.5);

    .comments-wrapper {
      min-height: 50px;
    }

    .comments-list {
      margin-bottom: 16px;

      .comment-item {
        padding: 14px 16px;
        margin-bottom: 10px;
        background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
        border-radius: 14px;
        transition: all $move;

        &:hover {
          background: linear-gradient(135deg, #eff6ff 0%, #e0f2fe 100%);
        }

        .comment-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 6px;

          .commenter-name {
            font-weight: 600;
            color: $color;
            font-size: 13px;
          }

          .comment-time {
            font-size: 11px;
            color: #9ca3af;
          }
        }

        .comment-content {
          color: $textColor;
          font-size: 14px;
          line-height: 1.6;
          margin: 0;
          transition: color $move;
        }
      }
    }

    .no-comments {
      padding: 30px;
      text-align: center;
      color: #9ca3af;
      font-size: 14px;
      background: #f8fafc;
      border-radius: 14px;
    }

    .comment-input-box {
      margin-top: 12px;

      :deep(.el-input-group__append) {
        background: $color;
        border-color: $color;

        .el-button {
          color: #fff;
        }
      }
    }

    .comment-login-tip {
      padding: 20px;
      text-align: center;
      color: #9ca3af;
      font-size: 13px;
      background: #f8fafc;
      border-radius: 14px;
    }
  }
}

// ==================== 加载更多 ====================
.load-more-section {
  padding: 30px 0;
  text-align: center;

  .el-button {
    padding: 12px 32px;
  }

  .no-more {
    color: #d1d5db;
    font-size: 13px;
  }
}

// ==================== 发布表单 ====================
.publish-form {
  .upload-section {
    margin: 24px 0;

    .upload-actions {
      display: flex;
      align-items: flex-start;
      gap: 12px;
    }

    .qrcode-upload-btn {
      width: 148px;
      height: 148px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 8px;
      border: 1px dashed #c0ccda;
      border-radius: 8px;
      cursor: pointer;
      transition: all $move;
      color: #9ca3af;
      background: #fafafa;

      .el-icon {
        font-size: 32px;
      }

      span {
        font-size: 14px;
      }

      &:hover {
        border-color: $color;
        color: $color;
        background: rgba($color, 0.05);
      }
    }

    .upload-tip {
      margin: 10px 0 0;
      font-size: 12px;
      color: #9ca3af;
    }

    :deep(.el-upload--picture-card),
    :deep(.el-upload-list--picture-card .el-upload-list__item) {
      width: 148px;
      height: 148px;
      border-radius: 8px;
      border-style: dashed;

      .el-icon {
        font-size: 32px;
        color: #9ca3af;
      }
    }
  }

  .el-checkbox {
    .el-icon {
      margin-right: 6px;
    }
  }
}

// ==================== 动画 ====================
.moment-list-enter-active,
.moment-list-leave-active {
  transition: all 0.3s ease;
}

.moment-list-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.moment-list-leave-to {
  opacity: 0;
  transform: scale(0.95);
}

.slide-fade-enter-active,
.slide-fade-leave-active {
  transition: all 0.3s ease;
}

.slide-fade-enter-from,
.slide-fade-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

// ==================== 响应式 ====================
@media (max-width: 768px) {
  .banner-box {
    .title {
      font-size: 32px;
      margin-bottom: 20px;
    }

    .info {
      flex-wrap: wrap;
      justify-content: center;
      gap: 12px;

      span {
        margin: 0;
        font-size: 12px;
      }
    }
  }

  .moments-main {
    padding: 30px 16px 80px;
  }

  .page-header {
    margin-bottom: 30px;

    .section-title {
      font-size: 24px;
    }
  }

  .publish-card {
    padding: 20px;
    border-radius: 16px;

    .publish-header {
      gap: 12px;

      .avatar-glow .user-avatar {
        width: 44px;
        height: 44px;
      }

      .publish-input-area {
        padding: 12px 16px;
      }
    }

    .publish-actions {
      flex-direction: column;
      gap: 14px;

      .action-btns {
        width: 100%;
      }

      .publish-btn {
        width: 100%;
      }
    }
  }

  .login-prompt {
    padding: 30px;
    border-radius: 16px;

    .prompt-icon {
      font-size: 32px;
    }
  }

  .moment-card {
    padding: 18px;
    border-radius: 16px;
    margin-bottom: 16px;

    .pinned-badge {
      top: 12px;
      right: 12px;
      padding: 3px 10px;
      font-size: 10px;
    }

    .card-header .author-info {
      gap: 12px;

      .avatar-wrapper .avatar {
        width: 42px;
        height: 42px;
      }

      .author-detail {
        .author-name {
          font-size: 14px;

          .badge {
            padding: 2px 8px;
            font-size: 9px;
          }
        }

        .post-time {
          font-size: 11px;
        }
      }
    }

    .card-body {
      .content-text {
        font-size: 14px;
      }

      .image-grid {
        border-radius: 12px;

        &.grid-1 .grid-image {
          max-height: 300px;
        }

        &.grid-2, &.grid-3 {
          .grid-image {
            height: 100px;
          }
        }
      }
    }

    .card-footer .interaction-bar {
      flex-wrap: wrap;
      gap: 8px;

      .interact-btn {
        padding: 8px 14px;
        font-size: 12px;
        border-radius: 20px;

        .btn-icon {
          font-size: 14px;
        }
      }
    }

    .comments-section {
      .comments-list .comment-item {
        padding: 12px 14px;
        border-radius: 12px;

        .comment-header .commenter-name {
          font-size: 12px;
        }

        .comment-content {
          font-size: 13px;
        }
      }

      .comment-input-box {
        :deep(.el-input) {
          font-size: 14px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .banner-box {
    .title {
      font-size: 28px;
      margin-bottom: 16px;
    }

    .info span {
      font-size: 11px;

      .el-icon {
        padding: 6px;
        font-size: 12px;
      }
    }
  }

  .moments-main {
    padding: 20px 12px 80px;
  }

  .page-header {
    margin-bottom: 24px;

    .section-badge {
      padding: 4px 12px;
      font-size: 11px;
    }

    .section-title {
      font-size: 22px;
    }

    .section-desc {
      font-size: 13px;
    }
  }

  .publish-card {
    padding: 16px;

    .publish-header {
      margin-bottom: 16px;

      .avatar-glow .user-avatar {
        width: 40px;
        height: 40px;
      }

      .publish-input-area {
        padding: 10px 14px;

        .placeholder {
          font-size: 13px;
        }
      }
    }
  }

  .moment-card {
    padding: 14px;
    margin-bottom: 12px;

    .card-header .author-info {
      gap: 10px;

      .avatar-wrapper .avatar {
        width: 38px;
        height: 38px;
      }

      .author-detail .author-name {
        font-size: 13px;
      }
    }

    .card-body .content-text {
      font-size: 13px;
      line-height: 1.7;
    }

    .card-footer .interaction-bar .interact-btn {
      padding: 6px 12px;
      font-size: 11px;
    }
  }

  .load-more-section {
    padding: 20px 0;

    .el-button {
      padding: 10px 24px;
      font-size: 13px;
    }
  }
}

@media (max-width: 375px) {
  .banner-box .title {
    font-size: 24px;
  }

  .moments-main {
    padding: 16px 10px 80px;
  }

  .page-header .section-title {
    font-size: 20px;
  }

  .publish-card {
    padding: 14px;

    .publish-header .avatar-glow .user-avatar {
      width: 36px;
      height: 36px;
    }
  }

  .moment-card {
    padding: 12px;

    .card-header .author-info .avatar-wrapper .avatar {
      width: 34px;
      height: 34px;
    }

    .card-footer .interaction-bar {
      gap: 6px;

      .interact-btn {
        padding: 5px 10px;
        font-size: 10px;
      }
    }
  }
}

// 发布弹窗移动端适配
@media (max-width: 600px) {
  .publish-dialog {
    :deep(.el-dialog) {
      width: 90% !important;
      margin: 5vh auto !important;
    }
  }
}

// ==================== 暗色模式适配 ====================
:global(.dark) {
  .moments-page {
    background: #0f172a;
  }

  .publish-card,
  .login-prompt,
  .moment-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba(255, 255, 255, 0.05);
    }
  }

  .publish-card .publish-header .publish-input-area {
    background: rgba(255, 255, 255, 0.05);

    &:hover {
      background: rgba(255, 255, 255, 0.08);
    }
  }

  .moment-card {
    .card-footer .interaction-bar .interact-btn {
      background: rgba(255, 255, 255, 0.05);
    }

    .comments-section {
      .comments-list .comment-item {
        background: rgba(255, 255, 255, 0.05);
      }

      .no-comments,
      .comment-login-tip {
        background: rgba(255, 255, 255, 0.05);
      }
    }
  }
}
</style>

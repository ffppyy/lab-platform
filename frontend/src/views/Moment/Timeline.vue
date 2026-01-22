<template>
  <div class="timeline-page">
    <div class="header">
      <h1>动态墙</h1>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索动态..."
          style="width: 300px"
          @keyup.enter="handleSearch"
          clearable
        >
          <template #suffix>
            <el-icon @click="handleSearch"><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" @click="showPublishDialog = true">
          <el-icon><Plus /></el-icon>
          发布动态
        </el-button>
      </div>
    </div>

    <!-- 图片预览遮罩 -->
    <div v-if="previewImage" class="image-preview-mask" @click="closePreview">
      <img :src="previewImage" @click.stop />
    </div>

    <div class="content" v-loading="loading" element-loading-text="加载中...">
      <div class="moments">
        <div
          v-for="moment in moments"
          :key="moment.id"
          class="moment-card"
        >
          <div class="moment-header">
            <el-avatar
              :size="50"
              :src="moment.avatar"
              :style="'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);'"
              :class="{ clickable: moment.isAnonymous !== 1 && moment.userId }"
              @click="goToUserHomepage(moment)"
            >
              {{ (moment.nickname || moment.username || '匿').charAt(0) }}
            </el-avatar>
            <div class="user-info">
              <div
                class="username"
                :class="{ clickable: moment.isAnonymous !== 1 && moment.userId }"
                @click="goToUserHomepage(moment)"
              >{{ moment.nickname || moment.username || '未知用户' }}</div>
              <div class="time">{{ formatTime(moment.createdAt) }}</div>
            </div>
          </div>

          <div class="moment-content">
            {{ moment.content }}
          </div>

          <div v-if="moment.images" class="moment-images">
            <img
              v-for="(img, idx) in parseImages(moment.images)"
              :key="idx"
              :src="img"
              alt="图片"
              @click="openPreview(img)"
            />
          </div>

          <div v-if="moment.topic" class="moment-topic">
            <el-tag>#{{ moment.topic }}</el-tag>
          </div>

          <!-- 表情反应栏 -->
          <div class="moment-reactions">
            <div class="reactions-bar">
              <div
                v-for="reaction in reactionTypes"
                :key="reaction.type"
                class="reaction-item"
                :class="{ active: isReactionActive(moment.id, reaction.type) }"
                @click="handleReaction(moment.id, reaction.type)"
              >
                <span class="emoji">{{ reaction.emoji }}</span>
                <span class="count">{{ getReactionCount(moment.id, reaction.type) }}</span>
              </div>
            </div>
          </div>

          <div class="moment-actions">
            <span @click="toggleComments(moment.id)">
              <el-icon><ChatDotRound /></el-icon>
              {{ getMomentCommentCount(moment.id) }} 评论
            </span>
            <span
              @click="toggleFavorite(moment.id)"
              :class="{ favorited: isFavorited(moment.id) }"
            >
              <el-icon><Star /></el-icon>
              {{ isFavorited(moment.id) ? '已收藏' : '收藏' }}
            </span>
            <!-- 删除按钮 - 只对作者可见 -->
            <span
              v-if="canDeleteMoment(moment)"
              class="delete-action"
              @click="handleDeleteMoment(moment.id)"
            >
              <el-icon><Delete /></el-icon>
              删除
            </span>
          </div>

          <!-- 评论区 -->
          <div v-if="expandedComments.has(moment.id)" class="comments-section">
            <div v-loading="commentLoading" class="comments-list">
              <div
                v-for="comment in getMomentComments(moment.id)"
                :key="comment.id"
                class="comment-item"
              >
                <div class="comment-header">
                  <el-avatar
                    :size="32"
                    :src="comment.avatar"
                    :style="'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);'"
                  >
                    {{ (comment.nickname || comment.username || '匿').charAt(0) }}
                  </el-avatar>
                  <span class="comment-user">{{ comment.nickname || comment.username }}</span>
                  <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                </div>
                <div class="comment-content">{{ comment.content }}</div>
                <div class="comment-actions">
                  <span
                    class="reply-btn"
                    @click="toggleReplyInput(moment.id, comment.id)"
                  >
                    <el-icon><ChatDotRound /></el-icon>
                    回复
                  </span>
                  <el-icon
                    class="delete-icon"
                    @click="handleDeleteComment(comment.id)"
                  >
                    <Delete />
                  </el-icon>
                </div>

                <!-- 回复输入框 -->
                <div
                  v-if="showReplyInput[`${moment.id}-${comment.id}`]"
                  class="reply-input"
                >
                  <el-input
                    v-model="replyInputs[`${moment.id}-${comment.id}`]"
                    :placeholder="`回复 ${comment.nickname || comment.username}...`"
                    @keyup.enter="handleAddReply(moment.id, comment.id, comment.userId)"
                  >
                    <template #append>
                      <el-button @click="handleAddReply(moment.id, comment.id, comment.userId)">发送</el-button>
                    </template>
                  </el-input>
                  <div class="reply-anonymous-option">
                    <el-checkbox v-model="replyAnonymousInputs[`${moment.id}-${comment.id}`]">匿名回复</el-checkbox>
                  </div>
                </div>

                <!-- 显示回复列表 -->
                <div v-if="comment.replyComments && comment.replyComments.length > 0" class="replies-list">
                  <div
                    v-for="reply in comment.replyComments"
                    :key="reply.id"
                    class="reply-item"
                  >
                    <div class="reply-header">
                      <el-avatar
                        :size="24"
                        :src="reply.avatar"
                        :style="'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);'"
                      >
                        {{ (reply.nickname || reply.username || '匿').charAt(0) }}
                      </el-avatar>
                      <span class="reply-user">
                        {{ reply.nickname || reply.username }}
                        <span v-if="reply.replyToUsername" class="reply-to">
                          回复 {{ reply.replyToUsername }}
                        </span>
                      </span>
                      <span class="reply-time">{{ formatTime(reply.createdAt) }}</span>
                    </div>
                    <div class="reply-content">{{ reply.content }}</div>
                    <div class="reply-actions">
                      <span
                        class="reply-btn"
                        @click="toggleReplyInput(moment.id, reply.id)"
                      >
                        <el-icon><ChatDotRound /></el-icon>
                        回复
                      </span>
                      <el-icon
                        class="delete-icon"
                        @click="handleDeleteComment(reply.id)"
                      >
                        <Delete />
                      </el-icon>
                    </div>

                    <!-- 回复的回复输入框 -->
                    <div
                      v-if="showReplyInput[`${moment.id}-${reply.id}`]"
                      class="reply-input"
                    >
                      <el-input
                        v-model="replyInputs[`${moment.id}-${reply.id}`]"
                        :placeholder="`回复 ${reply.nickname || reply.username}...`"
                        @keyup.enter="handleAddReply(moment.id, reply.id, reply.userId)"
                      >
                        <template #append>
                          <el-button @click="handleAddReply(moment.id, reply.id, reply.userId)">发送</el-button>
                        </template>
                      </el-input>
                      <div class="reply-anonymous-option">
                        <el-checkbox v-model="replyAnonymousInputs[`${moment.id}-${reply.id}`]">匿名回复</el-checkbox>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 主评论输入框 -->
            <div class="comment-input">
              <el-input
                v-model="commentInputs[moment.id]"
                placeholder="写下你的评论..."
                @keyup.enter="handleAddComment(moment.id)"
              >
                <template #append>
                  <el-button @click="handleAddComment(moment.id)">发送</el-button>
                </template>
              </el-input>
              <div class="anonymous-option">
                <el-checkbox v-model="anonymousInputs[moment.id]">匿名评论</el-checkbox>
              </div>
            </div>
          </div>
        </div>
      </div>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[20, 40, 60]"
        layout="total, sizes, prev, pager, next"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>

    <!-- 发布对话框 -->
    <el-dialog v-model="showPublishDialog" title="发布动态" width="600px">
      <el-form :model="publishForm" label-width="80px">
        <el-form-item label="内容">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="5"
            placeholder="分享你的想法..."
          />
        </el-form-item>

        <!-- 图片上传 -->
        <el-form-item label="图片">
          <div class="upload-actions">
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :on-change="handleImageChange"
              :on-remove="handleImageRemove"
              :limit="9"
              list-type="picture-card"
              :file-list="imageFileList"
              accept="image/*"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
            <el-button
              class="mobile-upload-btn"
              @click="showMobileUploadDialog = true"
              :disabled="imageFileList.length >= 9"
            >
              <el-icon><Iphone /></el-icon>
              手机上传
            </el-button>
          </div>
          <div class="image-upload-tip">
            最多上传9张图片，支持jpg、png、gif格式。也可以使用手机扫码上传。
          </div>
        </el-form-item>

        <el-form-item label="话题">
          <el-input v-model="publishForm.topic" placeholder="#话题" />
        </el-form-item>
        <el-form-item label="匿名发布">
          <el-checkbox v-model="publishForm.isAnonymous">匿名发布动态</el-checkbox>
          <div v-if="publishForm.isAnonymous" class="anonymous-tip">
            <el-icon><Warning /></el-icon>
            <span>匿名发布后，只能在本浏览器中删除。换设备或清除浏览器数据后将无法删除。</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelPublish">取消</el-button>
        <el-button type="primary" @click="handlePublish" :loading="publishing">发布</el-button>
      </template>
    </el-dialog>

    <!-- 手机扫码上传对话框 -->
    <QrcodeUploadDialog
      v-model="showMobileUploadDialog"
      @confirm="handleMobileUploadConfirm"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { momentAPI, fileAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, ChatDotRound, Star, Warning, Search, Iphone } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { generateAnonymousToken, saveAnonymousToken, getAnonymousToken } from '@/utils/anonymousToken'
import QrcodeUploadDialog from '@/components/QrcodeUploadDialog.vue'

const router = useRouter()
const userStore = useUserStore()

// 表情反应类型配置
const reactionTypes = [
  { type: 'like', emoji: '👍', label: '赞' },
  { type: 'love', emoji: '❤️', label: '喜欢' },
  { type: 'fire', emoji: '🔥', label: '火' },
  { type: 'celebrate', emoji: '🎉', label: '庆祝' },
  { type: 'surprised', emoji: '😮', label: '惊讶' }
]

const moments = ref([])
const commentsMap = ref({})
const commentCountsMap = ref({})
const favoritedIds = ref(new Set())
const expandedComments = ref(new Set())
const commentInputs = ref({})
const replyInputs = ref({})
const showReplyInput = ref({})
const anonymousInputs = ref({})
const replyAnonymousInputs = ref({})
const reactionStatsMap = ref({})
const myReactionsMap = ref({})
const loading = ref(false)
const commentLoading = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const searchKeyword = ref('')
const showPublishDialog = ref(false)
const showMobileUploadDialog = ref(false)
const publishing = ref(false)
const uploadRef = ref(null)
const imageFileList = ref([]) // 存储上传的文件对象
const uploadingImages = ref(false) // 是否正在上传图片
const previewImage = ref('') // 当前预览的图片URL

const publishForm = ref({
  content: '',
  topic: '',
  isAnonymous: false,
  images: [] // 存储图片URL数组
})

onMounted(() => {
  fetchMoments()
})

const fetchMoments = async () => {
  loading.value = true
  try {
    const res = await momentAPI.getTimeline({
      keyword: searchKeyword.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    moments.value = res.data.records || []
    total.value = res.data.total || 0

    // 异步获取附加数据（不阻塞列表显示）
    if (moments.value.length > 0) {
      Promise.all([
        checkAllFavorited(),
        fetchAllCommentCounts(),
        fetchAllReactionStats(),
        fetchAllMyReactions()
      ])
    }
  } catch (error) {
    console.error('获取动态失败:', error)
    ElMessage.error('获取动态失败')
  } finally {
    loading.value = false
  }
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchMoments()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1
  fetchMoments()
}

const handleSearch = async () => {
  pageNum.value = 1
  await fetchMoments()
}

const checkAllFavorited = async () => {
  if (moments.value.length === 0) return
  const momentIds = moments.value.map(m => m.id)
  try {
    const res = await momentAPI.checkFavorited(momentIds)
    favoritedIds.value = new Set(res.data || [])
  } catch (error) {
    // 静默处理
    favoritedIds.value = new Set()
  }
}

const fetchAllCommentCounts = async () => {
  if (moments.value.length === 0) return
  const momentIds = moments.value.map(m => m.id)
  try {
    const res = await momentAPI.getCommentCounts(momentIds)
    commentCountsMap.value = res.data || {}
  } catch (error) {
    // 接口可能不存在，静默处理
    commentCountsMap.value = {}
  }
}

const fetchAllReactionStats = async () => {
  if (moments.value.length === 0) return

  // 并行获取所有动态的反应统计
  await Promise.all(moments.value.map(async (moment) => {
    try {
      const res = await momentAPI.getReactionStats(moment.id)
      const stats = {}
      ;(res.data || []).forEach(item => {
        stats[item.reaction_type] = item.count
      })
      reactionStatsMap.value[moment.id] = stats
    } catch (error) {
      reactionStatsMap.value[moment.id] = {}
    }
  }))
}

const fetchAllMyReactions = async () => {
  if (moments.value.length === 0) return

  // 并行获取所有动态的我的反应
  await Promise.all(moments.value.map(async (moment) => {
    try {
      const res = await momentAPI.getMyReaction(moment.id)
      myReactionsMap.value[moment.id] = res.data
    } catch (error) {
      myReactionsMap.value[moment.id] = null
    }
  }))
}

const getReactionCount = (momentId, reactionType) => {
  const stats = reactionStatsMap.value[momentId] || {}
  return stats[reactionType] || 0
}

const isReactionActive = (momentId, reactionType) => {
  const myReaction = myReactionsMap.value[momentId]
  return myReaction && myReaction.reactionType === reactionType
}

// 点击头像或用户名跳转到个人主页
const goToUserHomepage = (moment) => {
  // 如果是匿名动态或没有用户ID，不跳转
  if (moment.isAnonymous === 1 || !moment.userId) {
    return
  }
  // 跳转到用户个人主页
  router.push(`/app/homepage/${moment.userId}`)
}

const handleReaction = async (momentId, reactionType) => {
  try {
    await momentAPI.toggleReaction(momentId, reactionType)

    // 更新我的反应
    const myReaction = myReactionsMap.value[momentId]
    if (myReaction && myReaction.reactionType === reactionType) {
      // 取消反应
      myReactionsMap.value[momentId] = null
      if (reactionStatsMap.value[momentId]) {
        const currentCount = reactionStatsMap.value[momentId][reactionType] || 0
        reactionStatsMap.value[momentId][reactionType] = Math.max(0, currentCount - 1)
      }
    } else if (myReaction) {
      // 更换反应
      const oldType = myReaction.reactionType
      myReactionsMap.value[momentId] = {
        momentId,
        userId: userStore.userInfo?.id,
        reactionType
      }
      if (reactionStatsMap.value[momentId]) {
        const oldCount = reactionStatsMap.value[momentId][oldType] || 0
        reactionStatsMap.value[momentId][oldType] = Math.max(0, oldCount - 1)

        const newCount = reactionStatsMap.value[momentId][reactionType] || 0
        reactionStatsMap.value[momentId][reactionType] = newCount + 1
      }
    } else {
      // 添加反应
      myReactionsMap.value[momentId] = {
        momentId,
        userId: userStore.userInfo?.id,
        reactionType
      }
      if (reactionStatsMap.value[momentId]) {
        const currentCount = reactionStatsMap.value[momentId][reactionType] || 0
        reactionStatsMap.value[momentId][reactionType] = currentCount + 1
      }
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 图片上传相关方法
const handleImageChange = async (file, fileList) => {
  // 验证文件类型
  const isImage = file.raw.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }

  // 验证文件大小（10MB）
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('图片大小不能超过 10MB！')
    return false
  }

  // 上传图片
  try {
    uploadingImages.value = true
    const res = await fileAPI.uploadImage(file.raw)
    if (res.code === 200 && res.data) {
      // 将图片URL添加到表单
      publishForm.value.images.push(res.data.url)
      ElMessage.success('图片上传成功')
    }
  } catch (error) {
    ElMessage.error('图片上传失败')
    // 移除失败的文件
    const index = imageFileList.value.findIndex(f => f.uid === file.uid)
    if (index > -1) {
      imageFileList.value.splice(index, 1)
    }
  } finally {
    uploadingImages.value = false
  }
}

const handleImageRemove = (file, fileList) => {
  // 从表单中移除图片URL
  const index = publishForm.value.images.findIndex(url => url === file.url)
  if (index > -1) {
    publishForm.value.images.splice(index, 1)
  }
}

// 处理手机上传确认
const handleMobileUploadConfirm = (imageUrls) => {
  // 将手机上传的图片URL添加到表单
  publishForm.value.images.push(...imageUrls)

  // 创建虚拟文件列表用于显示
  imageUrls.forEach((url, idx) => {
    imageFileList.value.push({
      name: `mobile_${Date.now()}_${idx}.jpg`,
      url: url,
      uid: Date.now() + idx
    })
  })

  ElMessage.success(`已添加 ${imageUrls.length} 张图片`)
}

const cancelPublish = () => {
  showPublishDialog.value = false
  publishForm.value = { content: '', topic: '', isAnonymous: false, images: [] }
  imageFileList.value = []
}

const handlePublish = async () => {
  if (!publishForm.value.content) {
    ElMessage.warning('请输入内容')
    return
  }

  if (uploadingImages.value) {
    ElMessage.warning('图片正在上传中，请稍候...')
    return
  }

  publishing.value = true
  try {
    // 如果是匿名发布，生成匿名令牌
    let anonymousToken = null
    if (publishForm.value.isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const data = {
      content: publishForm.value.content,
      topic: publishForm.value.topic,
      isAnonymous: publishForm.value.isAnonymous ? 1 : 0,
      anonymousToken: anonymousToken,
      images: publishForm.value.images.length > 0 ? JSON.stringify(publishForm.value.images) : null
    }

    const res = await momentAPI.publishMoment(data)

    // 保存匿名令牌（后端返回的是 moment 对象）
    if (publishForm.value.isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('moment', res.data.id, anonymousToken)
    }

    ElMessage.success('发布成功')
    showPublishDialog.value = false
    publishForm.value = { content: '', topic: '', isAnonymous: false, images: [] }
    imageFileList.value = []
    fetchMoments()
  } catch (error) {
    ElMessage.error('发布失败')
  } finally {
    publishing.value = false
  }
}

const parseImages = (images) => {
  try {
    return JSON.parse(images || '[]')
  } catch {
    return []
  }
}

const formatTime = (time) => {
  const date = new Date(time)
  const now = new Date()
  const diff = Math.floor((now - date) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)}分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}小时前`
  return date.toLocaleDateString('zh-CN')
}

// 打开图片预览
const openPreview = (imageUrl) => {
  previewImage.value = imageUrl
}

// 关闭图片预览
const closePreview = () => {
  previewImage.value = ''
}

// 评论相关方法
const toggleComments = async (momentId) => {
  if (expandedComments.value.has(momentId)) {
    expandedComments.value.delete(momentId)
  } else {
    expandedComments.value.add(momentId)
    await fetchComments(momentId)
  }
}

const fetchComments = async (momentId) => {
  // 移除缓存检查，强制重新加载
  // if (commentsMap.value[momentId]) return

  commentLoading.value = true
  try {
    const res = await momentAPI.getMomentComments(momentId)
    console.log(`动态${momentId}的评论数据:`, res.data)
    commentsMap.value[momentId] = res.data || []

    // 检查每条评论的回复
    commentsMap.value[momentId].forEach(comment => {
      console.log(`评论${comment.id}的回复:`, comment.replyComments)
    })

    console.log(`加载后commentsMap[${momentId}]:`, commentsMap.value[momentId])
  } catch (error) {
    console.error('获取评论失败:', error)
    ElMessage.error('获取评论失败')
  } finally {
    commentLoading.value = false
  }
}

const getMomentComments = (momentId) => {
  return commentsMap.value[momentId] || []
}

const getMomentCommentCount = (momentId) => {
  // 优先使用从后端获取的实际评论数
  if (commentCountsMap.value[momentId] !== undefined) {
    return commentCountsMap.value[momentId]
  }
  // 如果还没有加载，返回0
  return 0
}

const handleAddComment = async (momentId) => {
  const content = commentInputs.value[momentId]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  try {
    const isAnonymous = anonymousInputs.value[momentId] ? 1 : 0

    // 如果是匿名评论，生成匿名令牌
    let anonymousToken = null
    if (isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const res = await momentAPI.addComment(momentId, {
      content: content.trim(),
      isAnonymous: isAnonymous,
      anonymousToken: anonymousToken
    })

    // 保存匿名令牌
    if (isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('comment', res.data.id, anonymousToken)
    }

    ElMessage.success('评论成功')
    commentInputs.value[momentId] = ''

    // 重新加载评论列表以获取最新的评论和回复
    await fetchComments(momentId)

    // 更新评论数
    if (commentCountsMap.value[momentId] !== undefined) {
      commentCountsMap.value[momentId]++
    }
  } catch (error) {
    ElMessage.error('评论失败')
  }
}

// 切换回复输入框显示
const toggleReplyInput = (momentId, commentId) => {
  const key = `${momentId}-${commentId}`
  if (showReplyInput.value[key]) {
    showReplyInput.value[key] = false
    replyInputs.value[key] = ''
  } else {
    showReplyInput.value[key] = true
  }
}

// 添加回复
const handleAddReply = async (momentId, parentId, replyToUserId) => {
  const key = `${momentId}-${parentId}`
  const content = replyInputs.value[key]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  try {
    const isAnonymous = replyAnonymousInputs.value[key] ? 1 : 0

    // 如果是匿名回复，生成匿名令牌
    let anonymousToken = null
    if (isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const res = await momentAPI.addComment(momentId, {
      content: content.trim(),
      parentId: parentId,
      replyToUserId: replyToUserId,
      isAnonymous: isAnonymous,
      anonymousToken: anonymousToken
    })

    // 保存匿名令牌
    if (isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('comment', res.data.id, anonymousToken)
    }

    ElMessage.success('回复成功')

    // 关闭回复输入框
    showReplyInput.value[key] = false
    replyInputs.value[key] = ''

    // 重新加载评论列表
    await fetchComments(momentId)

    // 更新评论数
    if (commentCountsMap.value[momentId] !== undefined) {
      commentCountsMap.value[momentId]++
    }
  } catch (error) {
    ElMessage.error('回复失败')
  }
}

const canDeleteComment = (comment) => {
  // 非匿名评论：检查是否是作者
  if (!comment.isAnonymous || comment.isAnonymous !== 1) {
    return comment.userId === userStore.userInfo?.id
  }
  // 匿名评论：检查是否有匿名令牌
  const token = getAnonymousToken('comment', comment.id)
  return token !== null
}

const handleDeleteComment = async (commentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    // 查找评论以检查是否是匿名的
    let comment = null
    for (const momentId in commentsMap.value) {
      const idx = commentsMap.value[momentId].findIndex(c => c.id === commentId)
      if (idx !== -1) {
        comment = commentsMap.value[momentId][idx]
        break
      }
    }

    // 获取匿名令牌
    const anonymousToken = comment && comment.isAnonymous === 1
      ? getAnonymousToken('comment', commentId)
      : null

    await momentAPI.deleteComment(commentId, anonymousToken)
    ElMessage.success('删除成功')

    // 从本地列表移除，并更新评论数
    for (const momentId in commentsMap.value) {
      const idx = commentsMap.value[momentId].findIndex(c => c.id === commentId)
      if (idx !== -1) {
        commentsMap.value[momentId].splice(idx, 1)
        // 更新评论数
        if (commentCountsMap.value[momentId] !== undefined) {
          commentCountsMap.value[momentId]--
        }
        break
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 收藏相关方法
const isFavorited = (momentId) => {
  return favoritedIds.value.has(momentId)
}

const toggleFavorite = async (momentId) => {
  try {
    if (isFavorited(momentId)) {
      await momentAPI.removeFavorite(momentId)
      favoritedIds.value.delete(momentId)
      ElMessage.success('取消收藏成功')
    } else {
      await momentAPI.addFavorite(momentId)
      favoritedIds.value.add(momentId)
      ElMessage.success('收藏成功')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 判断是否可以删除动态（只有作者可以删除）
const canDeleteMoment = (moment) => {
  // 非匿名动态：检查是否是作者
  if (!moment.isAnonymous || moment.isAnonymous !== 1) {
    return moment.userId === userStore.userInfo?.id
  }
  // 匿名动态：检查是否有匿名令牌
  const token = getAnonymousToken('moment', moment.id)
  return token !== null
}

// 删除动态
const handleDeleteMoment = async (momentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条动态吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    // 获取动态信息，判断是否是匿名
    const moment = moments.value.find(m => m.id === momentId)
    const anonymousToken = moment && moment.isAnonymous === 1
      ? getAnonymousToken('moment', momentId)
      : null

    // 调用删除 API，如果是匿名动态则传递匿名令牌
    await momentAPI.deleteMoment(momentId, anonymousToken)
    ElMessage.success('删除成功')

    // 从列表中移除已删除的动态
    const index = moments.value.findIndex(m => m.id === momentId)
    if (index !== -1) {
      moments.value.splice(index, 1)
    }

    // 重新获取动态列表以更新分页
    await fetchMoments()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}
</script>

<style scoped lang="scss">
/**
 * Timeline Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.timeline-page {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  padding: 32px 24px;
  max-width: 1400px;
  margin: 0 auto;
  min-height: calc(100vh - 100px);
  background: transparent;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  padding: 28px 32px;
  background: linear-gradient(135deg, var(--scholarly-paper) 0%, var(--scholarly-paper-dark) 100%);
  border-radius: 20px;
  box-shadow: var(--scholarly-shadow);
  position: relative;

  &::after {
    content: '';
    position: absolute;
    bottom: 0;
    left: 32px;
    width: 60px;
    height: 3px;
    background: linear-gradient(90deg, var(--scholarly-gold), transparent);
    border-radius: 2px;
  }

  h1 {
    font-family: var(--scholarly-serif);
    font-size: 28px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0;
    display: flex;
    align-items: center;
    gap: 12px;

    &::before {
      content: '📝';
      font-size: 26px;
    }
  }

  .header-actions {
    display: flex;
    gap: 15px;
    align-items: center;
    position: relative;
    z-index: 1;
  }

  .el-button {
    padding: 12px 24px;
    font-weight: 600;
    border-radius: 20px;
    background: var(--scholarly-gold);
    border-color: var(--scholarly-gold);
    box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

    &:hover {
      background: #d4af37;
      border-color: #d4af37;
      transform: translateY(-2px);
    }
  }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 32px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
}

.moments {
  .moment-card {
    padding: 24px 0;
    border-bottom: 1px solid var(--scholarly-border);
    transition: all 0.3s ease;

    &:last-child {
      border-bottom: none;
    }

    &:hover {
      background: var(--scholarly-gold-soft);
      border-radius: 16px;
      padding-left: 20px;
      padding-right: 20px;
    }
  }

  .moment-header {
    display: flex;
    gap: 16px;
    margin-bottom: 16px;

    .el-avatar {
      border: 3px solid var(--scholarly-gold);
      transition: all 0.3s ease;
      flex-shrink: 0;

      &.clickable {
        cursor: pointer;
      }

      &:hover {
        border-color: #d4af37;
        transform: scale(1.05);
        box-shadow: 0 4px 12px rgba(201, 169, 98, 0.3);
      }
    }

    .user-info {
      .username {
        font-family: var(--scholarly-serif);
        font-weight: 600;
        color: var(--scholarly-ink);
        font-size: 16px;

        &.clickable {
          cursor: pointer;
          transition: all 0.3s ease;

          &:hover {
            color: var(--scholarly-gold);
          }
        }
      }

      .time {
        font-size: 13px;
        color: var(--vp-c-text-3);
        margin-top: 4px;
      }
    }
  }

  .moment-content {
    color: var(--scholarly-ink);
    line-height: 1.8;
    margin-bottom: 16px;
    font-size: 15px;
  }

  .moment-images {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
    margin-bottom: 16px;

    img {
      width: 100%;
      height: 180px;
      object-fit: cover;
      border-radius: 12px;
      cursor: pointer;
      transition: all 0.3s ease;
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);

      &:hover {
        transform: scale(1.03);
        box-shadow: 0 8px 20px rgba(201, 169, 98, 0.2);
      }
    }
  }

  .moment-topic {
    margin-bottom: 16px;

    .el-tag {
      padding: 6px 14px;
      font-weight: 500;
      border-radius: 16px;
      background: var(--scholarly-gold-soft);
      color: var(--scholarly-gold);
      border-color: rgba(201, 169, 98, 0.2);
    }
  }

  .moment-reactions {
    margin: 16px 0;
    padding: 14px 16px;
    background: var(--scholarly-paper);
    border-radius: 12px;
    border: 1px solid var(--scholarly-border);

    .reactions-bar {
      display: flex;
      gap: 12px;
      flex-wrap: wrap;

      .reaction-item {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: 8px 14px;
        border-radius: 20px;
        background: #fff;
        cursor: pointer;
        transition: all 0.3s ease;
        border: 1px solid var(--scholarly-border);

        &:hover {
          background: var(--scholarly-gold);
          border-color: var(--scholarly-gold);
          transform: translateY(-2px);

          .count {
            color: #fff;
          }
        }

        &.active {
          background: var(--scholarly-gold);
          border-color: var(--scholarly-gold);
          box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

          .count {
            color: #fff;
          }
        }

        .emoji {
          font-size: 20px;
          line-height: 1;
        }

        .count {
          font-size: 13px;
          font-weight: 600;
          color: var(--scholarly-ink);
          min-width: 16px;
          text-align: center;
          transition: color 0.3s ease;
        }
      }
    }
  }

  .moment-actions {
    display: flex;
    gap: 24px;
    color: var(--vp-c-text-3);

    span {
      display: flex;
      align-items: center;
      gap: 6px;
      cursor: pointer;
      transition: all 0.3s ease;
      font-weight: 500;
      font-size: 14px;
      padding: 6px 12px;
      border-radius: 8px;

      &:hover {
        color: var(--scholarly-gold);
        background: var(--scholarly-gold-soft);
      }

      &.favorited {
        color: #e74c3c;

        &:hover {
          background: rgba(231, 76, 60, 0.1);
        }
      }

      &.delete-action {
        color: #e74c3c;

        &:hover {
          background: rgba(231, 76, 60, 0.1);
        }
      }

      .el-icon {
        font-size: 16px;
      }
    }
  }

  .comments-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid var(--scholarly-border);

    .comments-list {
      margin-bottom: 16px;

      .comment-item {
        display: flex;
        flex-direction: column;
        gap: 10px;
        margin-bottom: 14px;
        padding: 16px;
        background: var(--scholarly-paper);
        border-radius: 12px;
        transition: all 0.3s ease;
        border: 1px solid var(--scholarly-border);

        &:hover {
          border-color: var(--scholarly-gold);
          box-shadow: 0 4px 12px rgba(201, 169, 98, 0.1);
        }

        .comment-header {
          display: flex;
          align-items: center;
          gap: 12px;

          .el-avatar {
            border: 2px solid var(--scholarly-gold);
            flex-shrink: 0;
          }

          .comment-user {
            font-family: var(--scholarly-serif);
            font-weight: 600;
            color: var(--scholarly-ink);
            font-size: 14px;
          }

          .comment-time {
            font-size: 12px;
            color: var(--vp-c-text-3);
            margin-left: auto;
          }
        }

        .comment-content {
          color: var(--scholarly-ink);
          font-size: 14px;
          line-height: 1.7;
          padding-left: 48px;
        }

        .comment-actions {
          display: flex;
          align-items: center;
          gap: 16px;
          padding-left: 48px;

          .reply-btn {
            display: flex;
            align-items: center;
            gap: 4px;
            font-size: 13px;
            color: var(--vp-c-text-3);
            cursor: pointer;
            transition: all 0.3s ease;
            font-weight: 500;
            padding: 6px 10px;
            border-radius: 6px;

            &:hover {
              color: var(--scholarly-gold);
              background: var(--scholarly-gold-soft);
            }
          }

          .delete-icon {
            cursor: pointer;
            color: var(--vp-c-text-3);
            font-size: 15px;
            transition: all 0.3s ease;

            &:hover {
              color: #e74c3c;
            }
          }
        }

        .reply-input {
          margin-top: 12px;
          margin-left: 48px;
        }

        .replies-list {
          margin-top: 12px;
          margin-left: 48px;
          padding-left: 16px;
          border-left: 3px solid var(--scholarly-gold);

          .reply-item {
            padding: 12px;
            margin-bottom: 10px;
            background: #fff;
            border-radius: 10px;
            transition: all 0.3s ease;
            border: 1px solid var(--scholarly-border);

            &:hover {
              border-color: var(--scholarly-gold);
            }

            &:last-child {
              margin-bottom: 0;
            }

            .reply-header {
              display: flex;
              align-items: center;
              gap: 10px;
              margin-bottom: 8px;

              .el-avatar {
                border: 2px solid var(--scholarly-gold);
                flex-shrink: 0;
              }

              .reply-user {
                font-family: var(--scholarly-serif);
                font-weight: 600;
                color: var(--scholarly-ink);
                font-size: 13px;

                .reply-to {
                  font-weight: 400;
                  font-size: 12px;
                  color: var(--vp-c-text-3);
                }
              }

              .reply-time {
                font-size: 11px;
                color: var(--vp-c-text-3);
                margin-left: auto;
              }
            }

            .reply-content {
              color: var(--scholarly-ink);
              font-size: 13px;
              line-height: 1.7;
              padding-left: 38px;
            }

            .reply-actions {
              display: flex;
              align-items: center;
              gap: 12px;
              padding-left: 38px;
              margin-top: 8px;

              .reply-btn {
                display: flex;
                align-items: center;
                gap: 4px;
                font-size: 12px;
                color: var(--vp-c-text-3);
                cursor: pointer;
                transition: all 0.3s ease;
                font-weight: 500;
                padding: 4px 8px;
                border-radius: 6px;

                &:hover {
                  color: var(--scholarly-gold);
                  background: var(--scholarly-gold-soft);
                }
              }

              .delete-icon {
                cursor: pointer;
                color: var(--vp-c-text-3);
                font-size: 14px;
                transition: all 0.3s ease;

                &:hover {
                  color: #e74c3c;
                }
              }
            }

            .reply-input {
              margin-top: 10px;
            }
          }
        }
      }
    }

    .comment-input {
      margin-top: 16px;

      .anonymous-option {
        margin-top: 8px;
        font-size: 13px;

        :deep(.el-checkbox__label) {
          color: var(--vp-c-text-2);
        }
      }
    }

    .reply-input {
      .reply-anonymous-option {
        margin-top: 6px;
        font-size: 12px;

        :deep(.el-checkbox__label) {
          color: var(--vp-c-text-3);
        }
      }
    }
  }
}

.el-pagination {
  margin-top: 28px;
  justify-content: center;
  padding: 16px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all 0.3s ease;
    margin: 0 3px;

    &:hover {
      color: var(--scholarly-gold);
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.2);
    }

    &.is-active {
      background: var(--scholarly-gold);
      color: #fff;
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
    }
  }
}

.anonymous-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding: 12px 16px;
  background: linear-gradient(135deg, rgba(230, 162, 60, 0.1) 0%, rgba(245, 108, 108, 0.1) 100%);
  border-left: 4px solid #e6a23c;
  border-radius: 8px;
  font-size: 13px;
  color: #e6a23c;
  line-height: 1.6;

  .el-icon {
    font-size: 18px;
    flex-shrink: 0;
  }

  span {
    flex: 1;
  }
}

.upload-actions {
  display: flex;
  align-items: flex-start;
  gap: 15px;

  .mobile-upload-btn {
    margin-top: 80px;
    height: 120px;
    min-width: 148px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    border: 2px dashed #d9d9d9;
    border-radius: 6px;
    background: #fafafa;
    color: #666;
    transition: all 0.3s ease;

    &:hover:not(:disabled) {
      border-color: #667eea;
      color: #667eea;
      background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
    }

    &:disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }

    .el-icon {
      font-size: 24px;
    }
  }
}

.image-upload-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #999;
  line-height: 1.5;
}

// 图片预览遮罩
.image-preview-mask {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  cursor: pointer;

  img {
    max-width: 90%;
    max-height: 90%;
    object-fit: contain;
    cursor: default;
  }
}

// 自定义加载动画样式
.content {
  :deep(.el-loading-mask) {
    background-color: rgba(250, 248, 245, 0.9);
    border-radius: 20px;
  }

  :deep(.el-loading-spinner) {
    .path {
      stroke: var(--scholarly-gold);
    }

    .el-loading-text {
      color: var(--scholarly-ink);
      font-family: var(--scholarly-serif);
      font-size: 14px;
      margin-top: 10px;
    }
  }
}
</style>

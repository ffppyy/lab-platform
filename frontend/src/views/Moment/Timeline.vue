<template>
  <div class="timeline-page">
    <div class="header">
      <h1>动态墙</h1>
      <el-button type="primary" @click="showPublishDialog = true">
        <el-icon><Plus /></el-icon>
        发布动态
      </el-button>
    </div>

    <div class="content">
      <div v-loading="loading" class="moments">
        <div
          v-for="moment in moments"
          :key="moment.id"
          class="moment-card"
        >
          <div class="moment-header">
            <el-avatar :size="50" :src="moment.avatar" />
            <div class="user-info">
              <div class="username">{{ moment.realName || moment.username || '未知用户' }}</div>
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
                  <el-avatar :size="32" :src="comment.avatar" />
                  <span class="comment-user">{{ comment.realName || comment.username }}</span>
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
                    v-if="canDeleteComment(comment)"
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
                    :placeholder="`回复 ${comment.realName || comment.username}...`"
                    @keyup.enter="handleAddReply(moment.id, comment.id, comment.userId)"
                  >
                    <template #append>
                      <el-button @click="handleAddReply(moment.id, comment.id, comment.userId)">发送</el-button>
                    </template>
                  </el-input>
                </div>

                <!-- 显示回复列表 -->
                <div v-if="comment.replyComments && comment.replyComments.length > 0" class="replies-list">
                  <div
                    v-for="reply in comment.replyComments"
                    :key="reply.id"
                    class="reply-item"
                  >
                    <div class="reply-header">
                      <el-avatar :size="24" :src="reply.avatar" />
                      <span class="reply-user">
                        {{ reply.realName || reply.username }}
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
                        v-if="canDeleteComment(reply)"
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
                        :placeholder="`回复 ${reply.realName || reply.username}...`"
                        @keyup.enter="handleAddReply(moment.id, reply.id, reply.userId)"
                      >
                        <template #append>
                          <el-button @click="handleAddReply(moment.id, reply.id, reply.userId)">发送</el-button>
                        </template>
                      </el-input>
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
            </div>
          </div>
        </div>
      </div>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchMoments"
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
        <el-form-item label="话题">
          <el-input v-model="publishForm.topic" placeholder="#话题" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPublishDialog = false">取消</el-button>
        <el-button type="primary" @click="handlePublish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { momentAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, ChatDotRound, Star } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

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
const reactionStatsMap = ref({})
const myReactionsMap = ref({})
const loading = ref(false)
const commentLoading = ref(false)
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const showPublishDialog = ref(false)

const publishForm = ref({
  content: '',
  topic: ''
})

onMounted(async () => {
  await fetchMoments()
  await checkAllFavorited()
  await fetchAllCommentCounts()
  await fetchAllReactionStats()
  await fetchAllMyReactions()
})

const fetchMoments = async () => {
  loading.value = true
  try {
    const res = await momentAPI.getTimeline({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    console.log('获取动态成功:', res)
    moments.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error('获取动态失败:', error)
    ElMessage.error('获取动态失败')
  } finally {
    loading.value = false
  }
}

const checkAllFavorited = async () => {
  if (moments.value.length === 0) return
  const momentIds = moments.value.map(m => m.id)
  try {
    const res = await momentAPI.checkFavorited(momentIds)
    favoritedIds.value = new Set(res.data)
  } catch (error) {
    console.error('检查收藏状态失败', error)
  }
}

const fetchAllCommentCounts = async () => {
  if (moments.value.length === 0) return
  const momentIds = moments.value.map(m => m.id)
  try {
    const res = await momentAPI.getCommentCounts(momentIds)
    commentCountsMap.value = res.data || {}
    console.log('获取评论数统计:', commentCountsMap.value)
  } catch (error) {
    console.error('获取评论数失败', error)
  }
}

const fetchAllReactionStats = async () => {
  if (moments.value.length === 0) return

  for (const moment of moments.value) {
    try {
      const res = await momentAPI.getReactionStats(moment.id)
      const stats = {}
      res.data.forEach(item => {
        stats[item.reaction_type] = item.count
      })
      reactionStatsMap.value[moment.id] = stats
    } catch (error) {
      console.error(`获取动态 ${moment.id} 反应统计失败`, error)
      reactionStatsMap.value[moment.id] = {}
    }
  }
}

const fetchAllMyReactions = async () => {
  if (moments.value.length === 0) return

  for (const moment of moments.value) {
    try {
      const res = await momentAPI.getMyReaction(moment.id)
      myReactionsMap.value[moment.id] = res.data
    } catch (error) {
      console.error(`获取动态 ${moment.id} 我的反应失败`, error)
      myReactionsMap.value[moment.id] = null
    }
  }
}

const getReactionCount = (momentId, reactionType) => {
  const stats = reactionStatsMap.value[momentId] || {}
  return stats[reactionType] || 0
}

const isReactionActive = (momentId, reactionType) => {
  const myReaction = myReactionsMap.value[momentId]
  return myReaction && myReaction.reactionType === reactionType
}

const handleReaction = async (momentId, reactionType) => {
  try {
    await momentAPI.toggleReaction(momentId, reactionType)
    ElMessage.success('操作成功')

    // 更新我的反应
    const myReaction = myReactionsMap.value[momentId]
    if (myReaction && myReaction.reactionType === reactionType) {
      // 取消反应
      myReactionsMap.value[momentId] = null
      if (reactionStatsMap.value[momentId]) {
        reactionStatsMap.value[momentId][reactionType]--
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
        reactionStatsMap.value[momentId][oldType]--
        reactionStatsMap.value[momentId][reactionType] =
          (reactionStatsMap.value[momentId][reactionType] || 0) + 1
      }
    } else {
      // 添加反应
      myReactionsMap.value[momentId] = {
        momentId,
        userId: userStore.userInfo?.id,
        reactionType
      }
      if (reactionStatsMap.value[momentId]) {
        reactionStatsMap.value[momentId][reactionType] =
          (reactionStatsMap.value[momentId][reactionType] || 0) + 1
      }
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const handlePublish = async () => {
  if (!publishForm.value.content) {
    ElMessage.warning('请输入内容')
    return
  }

  try {
    await momentAPI.publishMoment(publishForm.value)
    ElMessage.success('发布成功')
    showPublishDialog.value = false
    publishForm.value = { content: '', topic: '' }
    fetchMoments()
  } catch (error) {
    ElMessage.error('发布失败')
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
    const res = await momentAPI.addComment(momentId, { content: content.trim() })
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
    const res = await momentAPI.addComment(momentId, {
      content: content.trim(),
      parentId: parentId,
      replyToUserId: replyToUserId
    })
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
  return comment.userId === userStore.userInfo?.id
}

const handleDeleteComment = async (commentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await momentAPI.deleteComment(commentId)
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
</script>

<style scoped lang="scss">
.timeline-page {
  padding: 35px;
  max-width: 850px;
  margin: 0 auto;
  animation: fadeIn 0.6s ease-out;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 35px;
  padding: 30px;
  background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
  border-radius: 20px;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);
  position: relative;
  overflow: hidden;

  // 添加装饰性背景
  &::before {
    content: '';
    position: absolute;
    top: -50%;
    right: -10%;
    width: 250px;
    height: 250px;
    background: radial-gradient(circle, rgba(102, 126, 234, 0.1) 0%, transparent 70%);
    border-radius: 50%;
    pointer-events: none;
  }

  h1 {
    font-size: 32px;
    font-weight: 800;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    position: relative;
    z-index: 1;
    letter-spacing: 1px;
    margin: 0;
  }

  .el-button {
    padding: 14px 28px;
    font-weight: 700;
    font-size: 15px;
    border-radius: 12px;
    box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    letter-spacing: 0.5px;
    border: none;
    position: relative;
    z-index: 1;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 8px 25px rgba(102, 126, 234, 0.4);
    }

    &:active {
      transform: translateY(-1px);
    }
  }
}

.content {
  background: linear-gradient(135deg, #fff 0%, #fafbfc 100%);
  border-radius: 20px;
  padding: 35px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  animation: slideInRight 0.6s ease-out;
}

.moments {
  .moment-card {
    padding: 25px 0;
    border-bottom: 2px solid #f0f0f0;
    transition: all 0.3s ease;

    &:last-child {
      border-bottom: none;
    }

    &:hover {
      background: linear-gradient(135deg, rgba(102, 126, 234, 0.02) 0%, rgba(118, 75, 162, 0.02) 100%);
      border-radius: 12px;
      padding-left: 15px;
      padding-right: 15px;
    }
  }

  .moment-header {
    display: flex;
    gap: 18px;
    margin-bottom: 18px;

    .el-avatar {
      border: 3px solid #f0f0f0;
      transition: all 0.3s ease;

      &:hover {
        border-color: #667eea;
        transform: scale(1.05);
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
      }
    }

    .user-info {
      .username {
        font-weight: 700;
        color: #333;
        font-size: 16px;
        letter-spacing: 0.5px;
      }

      .time {
        font-size: 13px;
        color: #999;
        margin-top: 6px;
        font-weight: 500;
      }
    }
  }

  .moment-content {
    color: #333;
    line-height: 1.8;
    margin-bottom: 18px;
    font-size: 15px;
    letter-spacing: 0.3px;
  }

  .moment-images {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
    margin-bottom: 18px;

    img {
      width: 100%;
      height: 180px;
      object-fit: cover;
      border-radius: 12px;
      cursor: pointer;
      transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);

      &:hover {
        transform: scale(1.05);
        box-shadow: 0 8px 20px rgba(102, 126, 234, 0.3);
      }
    }
  }

  .moment-topic {
    margin-bottom: 18px;

    .el-tag {
      padding: 8px 16px;
      font-weight: 600;
      border-radius: 20px;
      font-size: 13px;
      letter-spacing: 0.5px;
    }
  }

  .moment-reactions {
    margin: 18px 0;
    padding: 12px 0;
    border-top: 2px solid #f5f5f5;
    border-bottom: 2px solid #f5f5f5;
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.02) 0%, rgba(118, 75, 162, 0.02) 100%);
    border-radius: 12px;
    padding: 12px 18px;

    .reactions-bar {
      display: flex;
      gap: 18px;
      flex-wrap: wrap;

      .reaction-item {
        display: flex;
        align-items: center;
        gap: 6px;
        padding: 8px 16px;
        border-radius: 25px;
        background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
        cursor: pointer;
        transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
        border: 2px solid transparent;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);

        &:hover {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          transform: translateY(-2px) scale(1.05);
          box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);

          .emoji, .count {
            color: #fff;
          }
        }

        &.active {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          border-color: #667eea;
          box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
          transform: scale(1.05);

          .emoji, .count {
            color: #fff;
          }
        }

        .emoji {
          font-size: 22px;
          line-height: 1;
          transition: color 0.3s ease;
        }

        .count {
          font-size: 14px;
          font-weight: 700;
          color: #666;
          min-width: 20px;
          text-align: center;
          transition: color 0.3s ease;
        }
      }
    }
  }

  .moment-actions {
    display: flex;
    gap: 35px;
    color: #999;

    span {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      font-weight: 600;
      font-size: 14px;
      padding: 8px 12px;
      border-radius: 8px;

      &:hover {
        color: #667eea;
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
        transform: translateY(-2px);
      }

      &.favorited {
        color: #f56c6c;

        &:hover {
          color: #f56c6c;
          background: linear-gradient(135deg, rgba(245, 108, 108, 0.1) 0%, rgba(245, 108, 108, 0.05) 100%);
        }
      }

      .el-icon {
        font-size: 18px;
      }
    }
  }

  .comments-section {
    margin-top: 25px;
    padding-top: 25px;
    border-top: 2px solid #f0f0f0;

    .comments-list {
      margin-bottom: 20px;

      .comment-item {
        display: flex;
        flex-direction: column;
        gap: 10px;
        margin-bottom: 18px;
        padding: 16px;
        background: linear-gradient(135deg, #f8f9fa 0%, #f0f2f5 100%);
        border-radius: 12px;
        position: relative;
        transition: all 0.3s ease;
        border: 2px solid transparent;

        &:hover {
          border-color: rgba(102, 126, 234, 0.2);
          box-shadow: 0 4px 15px rgba(102, 126, 234, 0.1);
        }

        .comment-header {
          display: flex;
          align-items: center;
          gap: 12px;

          .el-avatar {
            border: 2px solid #fff;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
          }

          .comment-user {
            font-weight: 700;
            color: #333;
            font-size: 14px;
            letter-spacing: 0.5px;
          }

          .comment-time {
            font-size: 12px;
            color: #999;
            margin-left: auto;
            font-weight: 500;
          }
        }

        .comment-content {
          color: #666;
          font-size: 14px;
          line-height: 1.7;
          padding-left: 48px;
          font-weight: 500;
        }

        .comment-actions {
          display: flex;
          align-items: center;
          gap: 18px;
          padding-left: 48px;

          .reply-btn {
            display: flex;
            align-items: center;
            gap: 5px;
            font-size: 13px;
            color: #999;
            cursor: pointer;
            transition: all 0.3s ease;
            font-weight: 600;
            padding: 6px 12px;
            border-radius: 6px;

            &:hover {
              color: #667eea;
              background: rgba(102, 126, 234, 0.1);
            }
          }

          .delete-icon {
            cursor: pointer;
            color: #999;
            font-size: 18px;
            transition: all 0.3s ease;
            padding: 6px;

            &:hover {
              color: #f56c6c;
              transform: scale(1.1);
            }
          }
        }

        .reply-input {
          margin-top: 12px;
          margin-left: 48px;
        }

        .replies-list {
          margin-top: 15px;
          margin-left: 48px;
          padding-left: 20px;
          border-left: 3px solid;
          border-image: linear-gradient(180deg, #667eea 0%, #764ba2 100%) 1;

          .reply-item {
            padding: 12px;
            margin-bottom: 10px;
            background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
            border-radius: 10px;
            position: relative;
            transition: all 0.3s ease;
            border: 2px solid transparent;

            &:hover {
              border-color: rgba(102, 126, 234, 0.15);
              box-shadow: 0 3px 12px rgba(102, 126, 234, 0.1);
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
                border: 2px solid #fff;
                box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
              }

              .reply-user {
                font-weight: 700;
                color: #333;
                font-size: 13px;
                letter-spacing: 0.5px;

                .reply-to {
                  font-weight: 500;
                  font-size: 12px;
                  color: #999;
                }
              }

              .reply-time {
                font-size: 11px;
                color: #999;
                margin-left: auto;
              }
            }

            .reply-content {
              color: #666;
              font-size: 13px;
              line-height: 1.7;
              padding-left: 38px;
              font-weight: 500;
            }

            .reply-actions {
              display: flex;
              align-items: center;
              gap: 15px;
              padding-left: 38px;
              margin-top: 8px;

              .reply-btn {
                display: flex;
                align-items: center;
                gap: 4px;
                font-size: 12px;
                color: #999;
                cursor: pointer;
                transition: all 0.3s ease;
                font-weight: 600;
                padding: 5px 10px;
                border-radius: 6px;

                &:hover {
                  color: #667eea;
                  background: rgba(102, 126, 234, 0.1);
                }
              }

              .delete-icon {
                cursor: pointer;
                color: #999;
                font-size: 16px;
                transition: all 0.3s ease;

                &:hover {
                  color: #f56c6c;
                  transform: scale(1.1);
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
      margin-top: 18px;
    }
  }
}

.el-pagination {
  margin-top: 35px;
  justify-content: center;
  padding: 20px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 10px;
    font-weight: 700;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    margin: 0 4px;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
    }

    &.is-active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
    }
  }
}
</style>

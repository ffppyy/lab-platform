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
  padding: 30px;
  max-width: 800px;
  margin: 0 auto;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;

  h1 {
    font-size: 28px;
    color: #333;
  }
}

.content {
  background: #fff;
  border-radius: 12px;
  padding: 30px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.moments {
  .moment-card {
    padding: 20px 0;
    border-bottom: 1px solid #eee;

    &:last-child {
      border-bottom: none;
    }
  }

  .moment-header {
    display: flex;
    gap: 15px;
    margin-bottom: 15px;

    .user-info {
      .username {
        font-weight: 600;
        color: #333;
      }

      .time {
        font-size: 12px;
        color: #999;
        margin-top: 5px;
      }
    }
  }

  .moment-content {
    color: #333;
    line-height: 1.6;
    margin-bottom: 15px;
  }

  .moment-images {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 10px;
    margin-bottom: 15px;

    img {
      width: 100%;
      height: 150px;
      object-fit: cover;
      border-radius: 8px;
      cursor: pointer;
    }
  }

  .moment-topic {
    margin-bottom: 15px;
  }

  .moment-reactions {
    margin: 15px 0;
    padding: 10px 0;
    border-top: 1px solid #f0f0f0;
    border-bottom: 1px solid #f0f0f0;

    .reactions-bar {
      display: flex;
      gap: 15px;

      .reaction-item {
        display: flex;
        align-items: center;
        gap: 5px;
        padding: 6px 12px;
        border-radius: 20px;
        background: #f5f7fa;
        cursor: pointer;
        transition: all 0.3s ease;
        border: 2px solid transparent;

        &:hover {
          background: #e6f7ff;
          transform: scale(1.05);
        }

        &.active {
          background: #e6f7ff;
          border-color: #1890ff;
          box-shadow: 0 2px 8px rgba(24, 144, 255, 0.3);
        }

        .emoji {
          font-size: 20px;
          line-height: 1;
        }

        .count {
          font-size: 14px;
          font-weight: 600;
          color: #666;
          min-width: 20px;
          text-align: center;
        }
      }
    }
  }

  .moment-actions {
    display: flex;
    gap: 30px;
    color: #999;

    span {
      display: flex;
      align-items: center;
      gap: 5px;
      cursor: pointer;
      transition: color 0.3s ease;

      &:hover {
        color: #409eff;
      }

      &.favorited {
        color: #f56c6c;
      }
    }
  }

  .comments-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid #eee;

    .comments-list {
      margin-bottom: 15px;

      .comment-item {
        display: flex;
        flex-direction: column;
        gap: 8px;
        margin-bottom: 15px;
        padding: 12px;
        background: #f5f7fa;
        border-radius: 8px;
        position: relative;

        .comment-header {
          display: flex;
          align-items: center;
          gap: 10px;

          .comment-user {
            font-weight: 600;
            color: #333;
            font-size: 14px;
          }

          .comment-time {
            font-size: 12px;
            color: #999;
            margin-left: auto;
          }
        }

        .comment-content {
          color: #666;
          font-size: 14px;
          line-height: 1.5;
          padding-left: 42px;
        }

        .comment-actions {
          display: flex;
          align-items: center;
          gap: 15px;
          padding-left: 42px;

          .reply-btn {
            display: flex;
            align-items: center;
            gap: 4px;
            font-size: 12px;
            color: #999;
            cursor: pointer;
            transition: color 0.3s ease;

            &:hover {
              color: #409eff;
            }
          }

          .delete-icon {
            cursor: pointer;
            color: #999;
            font-size: 16px;

            &:hover {
              color: #f56c6c;
            }
          }
        }

        .reply-input {
          margin-top: 10px;
          margin-left: 42px;
        }

        .replies-list {
          margin-top: 12px;
          margin-left: 42px;
          padding-left: 15px;
          border-left: 2px solid #e4e7ed;

          .reply-item {
            padding: 10px;
            margin-bottom: 8px;
            background: #fafafa;
            border-radius: 6px;
            position: relative;

            &:last-child {
              margin-bottom: 0;
            }

            .reply-header {
              display: flex;
              align-items: center;
              gap: 8px;
              margin-bottom: 6px;

              .reply-user {
                font-weight: 600;
                color: #333;
                font-size: 13px;

                .reply-to {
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
              line-height: 1.5;
              padding-left: 32px;
            }

            .reply-actions {
              display: flex;
              align-items: center;
              gap: 12px;
              padding-left: 32px;
              margin-top: 6px;

              .reply-btn {
                display: flex;
                align-items: center;
                gap: 4px;
                font-size: 11px;
                color: #999;
                cursor: pointer;
                transition: color 0.3s ease;

                &:hover {
                  color: #409eff;
                }
              }

              .delete-icon {
                cursor: pointer;
                color: #999;
                font-size: 14px;

                &:hover {
                  color: #f56c6c;
                }
              }
            }

            .reply-input {
              margin-top: 8px;
            }
          }
        }
      }
    }

    .comment-input {
      margin-top: 15px;
    }
  }
}

.el-pagination {
  margin-top: 30px;
  justify-content: center;
}
</style>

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
            <el-avatar :size="50" :src="getUserAvatar(moment.userId)" />
            <div class="user-info">
              <div class="username">{{ getUserName(moment.userId) }}</div>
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
                <el-icon
                  v-if="canDeleteComment(comment)"
                  class="delete-icon"
                  @click="handleDeleteComment(comment.id)"
                >
                  <Delete />
                </el-icon>
              </div>
            </div>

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
import { Delete } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const moments = ref([])
const commentsMap = ref({})
const favoritedIds = ref(new Set())
const expandedComments = ref(new Set())
const commentInputs = ref({})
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
})

const fetchMoments = async () => {
  loading.value = true
  try {
    const res = await momentAPI.getTimeline({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    moments.value = res.data.records
    total.value = res.data.total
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

const getUserName = (userId) => {
  return `用户${userId}`
}

const getUserAvatar = (userId) => {
  return null // TODO: 从用户信息获取头像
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
  if (commentsMap.value[momentId]) return

  commentLoading.value = true
  try {
    const res = await momentAPI.getMomentComments(momentId)
    commentsMap.value[momentId] = res.data || []
  } catch (error) {
    ElMessage.error('获取评论失败')
  } finally {
    commentLoading.value = false
  }
}

const getMomentComments = (momentId) => {
  return commentsMap.value[momentId] || []
}

const getMomentCommentCount = (momentId) => {
  return getMomentComments(momentId).length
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

    // 添加到本地评论列表
    if (!commentsMap.value[momentId]) {
      commentsMap.value[momentId] = []
    }
    commentsMap.value[momentId].push(res.data)
  } catch (error) {
    ElMessage.error('评论失败')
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

    // 从本地列表移除
    for (const momentId in commentsMap.value) {
      const idx = commentsMap.value[momentId].findIndex(c => c.id === commentId)
      if (idx !== -1) {
        commentsMap.value[momentId].splice(idx, 1)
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

        .delete-icon {
          position: absolute;
          top: 12px;
          right: 12px;
          cursor: pointer;
          color: #999;
          font-size: 16px;

          &:hover {
            color: #f56c6c;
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

<template>
  <div class="treehole-page">
    <div class="header">
      <h1>匿名树洞</h1>
      <el-button type="primary" @click="showPublishDialog = true">
        <el-icon><Plus /></el-icon>
        发布
      </el-button>
    </div>

    <div class="content">
      <!-- 类型筛选 -->
      <div class="filter-bar">
        <el-radio-group v-model="type" @change="fetchPosts">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="question">提问</el-radio-button>
          <el-radio-button label="venting">吐槽</el-radio-button>
          <el-radio-button label="suggestion">建议</el-radio-button>
        </el-radio-group>

        <el-radio-group v-model="sortBy" @change="fetchPosts">
          <el-radio-button label="time">按时间</el-radio-button>
          <el-radio-button label="hot">按热度</el-radio-button>
        </el-radio-group>
      </div>

      <div v-loading="loading" class="posts">
        <div
          v-for="post in posts"
          :key="post.id"
          class="post-card"
        >
          <div class="post-type">
            <el-tag :type="getTypeColor(post.type)">
              {{ getTypeName(post.type) }}
            </el-tag>
          </div>

          <div class="post-content">
            {{ post.content }}
          </div>

          <div class="post-actions">
            <span @click="handleVote(post.id, 1)">
              <el-icon><Select /></el-icon>
              {{ post.upvoteCount }}
            </span>
            <span @click="handleVote(post.id, 2)">
              <el-icon><CloseBold /></el-icon>
              {{ post.downvoteCount }}
            </span>
            <span @click="toggleComments(post.id)">
              <el-icon><ChatDotRound /></el-icon>
              {{ post.commentCount }}
            </span>
            <span @click="handleReport(post.id)">
              <el-icon><Warning /></el-icon>
              举报
            </span>
          </div>

          <!-- 评论区 -->
          <div v-if="expandedPosts.has(post.id)" class="comments-section">
            <div v-loading="loadingComments[post.id]" class="comments-container">
              <div v-if="topLevelComments[post.id] && topLevelComments[post.id].length > 0">
                <!-- 顶级评论 -->
                <div v-for="comment in topLevelComments[post.id]" :key="comment.id" class="comment-thread">
                  <div class="comment-item top-level">
                    <div class="comment-header">
                      <span class="comment-nickname">{{ comment.nickname || '匿名' }}</span>
                      <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                    </div>
                    <div class="comment-content">{{ comment.content }}</div>
                    <div class="comment-actions">
                      <span class="reply-btn" @click="showReplyInput(post.id, comment.id, comment.nickname || '匿名')">
                        <el-icon><ChatDotRound /></el-icon>
                        回复
                      </span>
                    </div>
                  </div>

                  <!-- 回复列表 -->
                  <div v-if="comment.replyComments && comment.replyComments.length > 0" class="replies-list">
                    <div v-for="reply in comment.replyComments" :key="reply.id" class="comment-item reply">
                      <div class="comment-header">
                        <span class="comment-nickname">
                          {{ reply.nickname || '匿名' }}
                          <span v-if="reply.replyToNickname" class="reply-to">
                            回复 {{ reply.replyToNickname }}
                          </span>
                        </span>
                        <span class="comment-time">{{ formatTime(reply.createdAt) }}</span>
                      </div>
                      <div class="comment-content">{{ reply.content }}</div>
                      <div class="comment-actions">
                        <span class="reply-btn" @click="showReplyInput(post.id, comment.id, reply.nickname || '匿名')">
                          <el-icon><ChatDotRound /></el-icon>
                          回复
                        </span>
                      </div>
                    </div>
                  </div>

                  <!-- 回复输入框 -->
                  <div v-if="replyInputs[`${post.id}-${comment.id}`]" class="reply-input-area">
                    <div class="reply-to-hint" v-if="replyToInfo[`${post.id}-${comment.id}`]">
                      回复 @{{ replyToInfo[`${post.id}-${comment.id}`] }}：
                      <span class="cancel-reply" @click="cancelReply(post.id, comment.id)">×</span>
                    </div>
                    <el-input
                      v-model="replyContents[`${post.id}-${comment.id}`]"
                      type="textarea"
                      :rows="2"
                      placeholder="说点什么..."
                      class="reply-textarea"
                    />
                    <div class="reply-actions-row">
                      <el-input
                        v-model="replyNicknames[`${post.id}-${comment.id}`]"
                        placeholder="昵称（可选）"
                        style="width: 200px;"
                      />
                      <el-button type="primary" size="small" @click="submitReply(post.id, comment.id)">
                        发送
                      </el-button>
                      <el-button size="small" @click="cancelReply(post.id, comment.id)">取消</el-button>
                    </div>
                  </div>
                </div>
              </div>
              <el-empty v-else description="还没有评论，快来抢沙发吧！" :image-size="80" />
            </div>

            <!-- 主评论输入框 -->
            <div class="main-comment-input">
              <el-input
                v-model="mainCommentInputs[post.id]"
                placeholder="发表你的评论..."
                @keyup.enter="submitMainComment(post.id)"
              >
                <template #append>
                  <el-button @click="submitMainComment(post.id)">发送</el-button>
                </template>
              </el-input>
              <el-input
                v-model="mainCommentNicknames[post.id]"
                placeholder="昵称（可选）"
                style="margin-top: 10px; max-width: 200px;"
              />
            </div>
          </div>
        </div>
      </div>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchPosts"
      />
    </div>

    <!-- 发布对话框 -->
    <el-dialog v-model="showPublishDialog" title="发布帖子" width="600px">
      <el-form :model="publishForm" label-width="80px">
        <el-form-item label="类型">
          <el-radio-group v-model="publishForm.type">
            <el-radio label="question">提问</el-radio>
            <el-radio label="venting">吐槽</el-radio>
            <el-radio label="suggestion">建议</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="6"
            placeholder="请输入内容..."
          />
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
import { ref, onMounted } from 'vue'
import { treeHoleAPI } from '@/api'
import { ElMessage } from 'element-plus'

const posts = ref([])
const loading = ref(false)
const type = ref('')
const sortBy = ref('time')
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const showPublishDialog = ref(false)

// 评论相关
const topLevelComments = ref({})
const expandedPosts = ref(new Set())
const loadingComments = ref({})

// 回复相关
const replyInputs = ref({})
const replyContents = ref({})
const replyNicknames = ref({})
const replyToInfo = ref({})

// 主评论相关
const mainCommentInputs = ref({})
const mainCommentNicknames = ref({})

const publishForm = ref({
  type: 'question',
  content: ''
})

onMounted(() => {
  fetchPosts()
})

const fetchPosts = async () => {
  loading.value = true
  try {
    const res = await treeHoleAPI.getPosts({
      type: type.value,
      sortBy: sortBy.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res && res.data) {
      posts.value = res.data.records || []
      total.value = res.data.total || 0
    } else {
      posts.value = []
      total.value = 0
    }
  } catch (error) {
    console.error('获取匿名树洞失败：', error)
    ElMessage.error('获取帖子列表失败')
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handlePublish = async () => {
  if (!publishForm.value.content) {
    ElMessage.warning('请输入内容')
    return
  }

  try {
    await treeHoleAPI.publishPost(publishForm.value)
    ElMessage.success('发布成功')
    showPublishDialog.value = false
    publishForm.value = { type: 'question', content: '' }
    fetchPosts()
  } catch (error) {
    ElMessage.error('发布失败')
  }
}

const handleVote = async (id, voteType) => {
  try {
    await treeHoleAPI.vote(id, voteType)
    ElMessage.success('投票成功')
    fetchPosts()
  } catch (error) {
    ElMessage.error('投票失败')
  }
}

const handleReport = async (id) => {
  try {
    await treeHoleAPI.report(id)
    ElMessage.success('举报成功')
  } catch (error) {
    ElMessage.error('举报失败')
  }
}

// 切换评论区显示
const toggleComments = async (postId) => {
  if (expandedPosts.value.has(postId)) {
    expandedPosts.value.delete(postId)
  } else {
    expandedPosts.value.add(postId)
    // 如果还没加载评论，则加载
    if (!topLevelComments.value[postId]) {
      await loadComments(postId)
    }
  }
}

// 加载评论
const loadComments = async (postId) => {
  loadingComments.value[postId] = true
  try {
    const res = await treeHoleAPI.getComments(postId)
    if (res.code === 200) {
      topLevelComments.value[postId] = res.data || []
    }
  } catch (error) {
    ElMessage.error('获取评论失败')
  } finally {
    loadingComments.value[postId] = false
  }
}

// 显示回复输入框
const showReplyInput = (postId, topLevelCommentId, replyToNickname) => {
  // 使用顶级评论ID作为parentId，而不是子回复的ID
  const key = `${postId}-${topLevelCommentId}`
  replyInputs.value[key] = true
  replyToInfo.value[key] = replyToNickname || '匿名'
}

// 取消回复
const cancelReply = (postId, commentId) => {
  const key = `${postId}-${commentId}`
  replyInputs.value[key] = false
  replyContents.value[key] = ''
  replyNicknames.value[key] = ''
}

// 提交回复
const submitReply = async (postId, topLevelCommentId) => {
  const key = `${postId}-${topLevelCommentId}`
  const content = replyContents.value[key]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  const nickname = replyNicknames.value[key] || '匿名'
  const replyToNickname = replyToInfo.value[key]

  try {
    const res = await treeHoleAPI.addComment(postId, {
      content: content.trim(),
      nickname: nickname,
      parentId: topLevelCommentId,
      replyToNickname: replyToNickname
    })

    if (res.code === 200) {
      ElMessage.success('回复成功')
      // 清空输入框
      cancelReply(postId, topLevelCommentId)
      // 重新加载评论
      await loadComments(postId)
      // 更新帖子列表以显示新的评论数
      await fetchPosts()
    }
  } catch (error) {
    ElMessage.error('回复失败')
  }
}

// 提交主评论（顶级评论）
const submitMainComment = async (postId) => {
  const content = mainCommentInputs.value[postId]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  const nickname = mainCommentNicknames.value[postId] || '匿名'

  try {
    const res = await treeHoleAPI.addComment(postId, {
      content: content.trim(),
      nickname: nickname
    })

    if (res.code === 200) {
      ElMessage.success('评论成功')
      mainCommentInputs.value[postId] = ''
      // 重新加载评论
      await loadComments(postId)
      // 更新帖子列表以显示新的评论数
      await fetchPosts()
    }
  } catch (error) {
    ElMessage.error('评论失败')
  }
}

const formatTime = (dateTimeStr) => {
  if (!dateTimeStr) return ''
  const date = new Date(dateTimeStr)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  return dateTimeStr.replace('T', ' ').substring(0, 16)
}

const getTypeName = (type) => {
  const map = {
    question: '提问',
    venting: '吐槽',
    suggestion: '建议'
  }
  return map[type] || type
}

const getTypeColor = (type) => {
  const map = {
    question: 'primary',
    venting: 'warning',
    suggestion: 'success'
  }
  return map[type] || 'info'
}
</script>

<style scoped lang="scss">
.treehole-page {
  padding: 30px;
  max-width: 900px;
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

.filter-bar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.posts {
  .post-card {
    padding: 20px;
    border-bottom: 1px solid #eee;

    &:last-child {
      border-bottom: none;
    }
  }

  .post-type {
    margin-bottom: 10px;
  }

  .post-content {
    color: #333;
    line-height: 1.8;
    margin-bottom: 15px;
    white-space: pre-wrap;
  }

  .post-actions {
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
    }
  }

  .comments-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid #f0f0f0;

    .comments-container {
      margin-bottom: 15px;
    }

    .comment-thread {
      margin-bottom: 20px;

      &:last-child {
        margin-bottom: 0;
      }
    }

    .comment-item {
      padding: 12px;
      border-radius: 8px;
      margin-bottom: 10px;

      &.top-level {
        background: #f8f9fa;
      }

      &.reply {
        background: #fafafa;
        margin-left: 40px;
        border-left: 2px solid #e0e0e0;
      }

      .comment-header {
        display: flex;
        align-items: center;
        gap: 10px;
        margin-bottom: 8px;
        flex-wrap: wrap;

        .comment-nickname {
          font-weight: 600;
          color: #667eea;
          font-size: 14px;

          .reply-to {
            font-weight: normal;
            color: #999;
            font-size: 13px;
          }
        }

        .comment-time {
          font-size: 12px;
          color: #999;
          margin-left: auto;
        }
      }

      .comment-content {
        color: #333;
        line-height: 1.6;
        font-size: 14px;
        white-space: pre-wrap;
        margin-bottom: 8px;
      }

      .comment-actions {
        .reply-btn {
          display: inline-flex;
          align-items: center;
          gap: 4px;
          font-size: 13px;
          color: #666;
          cursor: pointer;
          transition: color 0.3s;

          &:hover {
            color: #667eea;
          }
        }
      }
    }

    .replies-list {
      margin-top: 10px;
    }

    .reply-input-area {
      margin-top: 10px;
      padding: 12px;
      background: #f5f7fa;
      border-radius: 8px;

      .reply-to-hint {
        display: flex;
        justify-content: space-between;
        font-size: 13px;
        color: #667eea;
        margin-bottom: 8px;

        .cancel-reply {
          cursor: pointer;
          font-weight: 600;

          &:hover {
            color: #f5222d;
          }
        }
      }

      .reply-textarea {
        margin-bottom: 10px;
      }

      .reply-actions-row {
        display: flex;
        gap: 10px;
        align-items: center;
      }
    }

    .main-comment-input {
      margin-top: 15px;
    }
  }
}

.el-pagination {
  margin-top: 30px;
  justify-content: center;
}
</style>

<template>
  <div class="treehole-page">
    <div class="header">
      <h1>匿名树洞</h1>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索树洞..."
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
          发布
        </el-button>
      </div>
    </div>

    <div class="content" v-loading="loading" element-loading-text="加载中...">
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

      <div class="posts">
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
            <span @click="handleVote(post.id, 1)" :class="{ voted: post.userVoteType === 1 }">
              <span class="emoji-icon">👍</span>
              {{ post.upvoteCount }}
            </span>
            <span @click="handleVote(post.id, 2)" :class="{ voted: post.userVoteType === 2 }">
              <span class="emoji-icon">👎</span>
              {{ post.downvoteCount }}
            </span>
            <span @click="toggleComments(post.id)">
              <el-icon><ChatDotRound /></el-icon>
              {{ post.commentCount }}
            </span>
            <span @click="handleFavorite(post.id)" :class="{ favorited: post.favorited }">
              <el-icon><Star /></el-icon>
              {{ post.favorited ? '已收藏' : '收藏' }}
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
        :page-sizes="[20, 40, 60]"
        layout="total, sizes, prev, pager, next"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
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
import { ref, onMounted, computed } from 'vue'
import { treeHoleAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { Star, ChatDotRound, Plus, Warning, Search } from '@element-plus/icons-vue'
import { getFingerprint } from '@/utils/fingerprint'

const fingerprint = getFingerprint()

const posts = ref([])
const loading = ref(false)
const type = ref('')
const sortBy = ref('time')
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const searchKeyword = ref('')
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
      keyword: searchKeyword.value,
      type: type.value,
      sortBy: sortBy.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res && res.data) {
      posts.value = (res.data.records || []).map(post => ({
        ...post,
        userVoteType: null
      }))
      total.value = res.data.total || 0

      // 异步获取投票状态（不阻塞列表显示）
      const postIds = posts.value.map(p => p.id)
      if (postIds.length > 0) {
        fetchVoteStatus(postIds)
      }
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

// 异步获取投票状态
const fetchVoteStatus = async (postIds) => {
  try {
    const voteRes = await treeHoleAPI.getVoteStatus(postIds, fingerprint)
    if (voteRes.code === 200 && voteRes.data) {
      const voteStatus = voteRes.data
      posts.value.forEach(post => {
        post.userVoteType = voteStatus[post.id] || null
      })
    }
  } catch (voteError) {
    console.error('获取投票状态失败：', voteError)
  }
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchPosts()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1
  fetchPosts()
}

const handleSearch = async () => {
  pageNum.value = 1
  await fetchPosts()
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
    const res = await treeHoleAPI.voteWithRecord(id, voteType, fingerprint)

    if (res.code === 200 && res.data) {
      const { result, message, upvoteCount, downvoteCount, voteType: newVoteType } = res.data
      const post = posts.value.find(p => p.id === id)

      if (post) {
        // 更新计数
        if (upvoteCount !== undefined) post.upvoteCount = upvoteCount
        if (downvoteCount !== undefined) post.downvoteCount = downvoteCount
        // 更新投票状态
        post.userVoteType = newVoteType
      }

      ElMessage.success(message)
    }
  } catch (error) {
    console.error('投票失败：', error)
    ElMessage.error('操作失败')
  }
}

const handleFavorite = async (id) => {
  const post = posts.value.find(p => p.id === id)
  if (!post) return

  try {
    if (post.favorited) {
      await treeHoleAPI.removeFavorite(id)
      post.favorited = false
      ElMessage.success('取消收藏成功')
    } else {
      await treeHoleAPI.addFavorite(id)
      post.favorited = true
      ElMessage.success('收藏成功')
    }
  } catch (error) {
    ElMessage.error('操作失败')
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
/**
 * TreeHole Page - Scholarly Elegance Style
 * Refined academic aesthetic with warm gold tones
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.treehole-page {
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
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    right: 0;
    width: 120px;
    height: 120px;
    background: linear-gradient(135deg, transparent 50%, var(--scholarly-gold-soft) 50%);
    opacity: 0.6;
  }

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
    position: relative;
    z-index: 1;
    margin: 0;
    display: flex;
    align-items: center;
    gap: 12px;

    &::before {
      content: '🌳';
      font-size: 28px;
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
    font-size: 14px;
    border-radius: 20px;
    box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    border: none;
    position: relative;
    z-index: 1;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 16px rgba(201, 169, 98, 0.4);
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

.filter-bar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 28px;
  padding-bottom: 20px;
  border-bottom: 2px solid transparent;
  border-image: linear-gradient(90deg, var(--scholarly-gold), transparent) 1;
  flex-wrap: wrap;
  gap: 15px;

  .el-radio-group {
    :deep(.el-radio-button) {
      .el-radio-button__inner {
        padding: 10px 20px;
        font-weight: 600;
        border-radius: 20px;
        border: 1px solid var(--scholarly-border);
        background: var(--scholarly-paper);
        transition: all 0.3s ease;

        &:hover {
          color: var(--scholarly-gold);
          border-color: var(--scholarly-gold);
        }
      }

      &.is-active {
        .el-radio-button__inner {
          background: linear-gradient(135deg, var(--scholarly-gold) 0%, #d4af37 100%);
          border-color: var(--scholarly-gold);
          color: #fff;
          box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
        }
      }
    }
  }
}

.posts {
  .post-card {
    padding: 24px;
    margin-bottom: 16px;
    background: linear-gradient(135deg, #fff, var(--scholarly-paper));
    border-radius: 16px;
    border: 1px solid var(--scholarly-border);
    transition: all 0.3s ease;

    &:last-child {
      margin-bottom: 0;
    }

    &:hover {
      border-color: var(--scholarly-gold);
      box-shadow: 0 4px 20px rgba(201, 169, 98, 0.12);
      transform: translateY(-2px);
    }
  }

  .post-type {
    margin-bottom: 14px;

    .el-tag {
      padding: 6px 16px;
      font-weight: 600;
      border-radius: 20px;
      font-size: 12px;
    }
  }

  .post-content {
    color: var(--scholarly-ink);
    line-height: 1.8;
    margin-bottom: 18px;
    white-space: pre-wrap;
    font-size: 15px;
  }

  .post-actions {
    display: flex;
    gap: 24px;
    color: var(--vp-c-text-3);
    padding: 12px 16px;
    background: var(--scholarly-paper);
    border-radius: 12px;
    margin-top: 16px;

    span {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      transition: all 0.3s ease;
      font-weight: 500;
      font-size: 14px;
      padding: 8px 14px;
      border-radius: 20px;

      &:hover {
        color: var(--scholarly-gold);
        background: var(--scholarly-gold-soft);
      }

      &.voted {
        color: var(--scholarly-gold);
        font-weight: 600;
        background: var(--scholarly-gold-soft);
      }

      &.favorited {
        color: var(--scholarly-gold);
        font-weight: 600;
      }

      .el-icon, .emoji-icon {
        font-size: 18px;
      }
    }
  }

  .comments-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px dashed var(--scholarly-border);

    .comments-container {
      margin-bottom: 16px;
    }

    .comment-thread {
      margin-bottom: 20px;

      &:last-child {
        margin-bottom: 0;
      }
    }

    .comment-item {
      padding: 16px;
      border-radius: 12px;
      margin-bottom: 12px;
      transition: all 0.3s ease;
      border: 1px solid transparent;

      &:hover {
        border-color: var(--scholarly-gold);
        box-shadow: 0 2px 12px rgba(201, 169, 98, 0.1);
      }

      &.top-level {
        background: var(--scholarly-paper);
      }

      &.reply {
        background: rgba(255, 255, 255, 0.8);
        margin-left: 40px;
        border-left: 3px solid var(--scholarly-gold);
      }

      .comment-header {
        display: flex;
        align-items: center;
        gap: 12px;
        margin-bottom: 10px;
        flex-wrap: wrap;

        .comment-nickname {
          font-family: var(--scholarly-serif);
          font-weight: 600;
          color: var(--scholarly-gold);
          font-size: 14px;

          .reply-to {
            font-weight: 400;
            color: var(--vp-c-text-3);
            font-size: 12px;
          }
        }

        .comment-time {
          font-size: 12px;
          color: var(--vp-c-text-3);
          margin-left: auto;
        }
      }

      .comment-content {
        color: var(--scholarly-ink);
        line-height: 1.7;
        font-size: 14px;
        white-space: pre-wrap;
        margin-bottom: 10px;
      }

      .comment-actions {
        .reply-btn {
          display: inline-flex;
          align-items: center;
          gap: 5px;
          font-size: 12px;
          color: var(--vp-c-text-3);
          cursor: pointer;
          transition: all 0.3s ease;
          font-weight: 500;
          padding: 6px 12px;
          border-radius: 16px;

          &:hover {
            color: var(--scholarly-gold);
            background: var(--scholarly-gold-soft);
          }
        }
      }
    }

    .replies-list {
      margin-top: 12px;
    }

    .reply-input-area {
      margin-top: 12px;
      padding: 16px;
      background: var(--scholarly-paper);
      border-radius: 12px;
      border: 1px solid var(--scholarly-border);
      transition: all 0.3s ease;

      &:hover {
        border-color: var(--scholarly-gold);
      }

      .reply-to-hint {
        display: flex;
        justify-content: space-between;
        font-size: 13px;
        color: var(--scholarly-gold);
        margin-bottom: 10px;
        font-weight: 600;

        .cancel-reply {
          cursor: pointer;
          font-weight: 700;
          padding: 4px 8px;
          border-radius: 4px;
          transition: all 0.3s ease;

          &:hover {
            color: #e74c3c;
            background: rgba(231, 76, 60, 0.1);
          }
        }
      }

      .reply-textarea {
        margin-bottom: 12px;
      }

      .reply-actions-row {
        display: flex;
        gap: 12px;
        align-items: center;
      }
    }

    .main-comment-input {
      margin-top: 16px;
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
    border-radius: 10px;
    font-weight: 600;
    transition: all 0.3s ease;
    margin: 0 4px;

    &:hover {
      color: var(--scholarly-gold);
      border-color: var(--scholarly-gold);
    }

    &.is-active {
      background: linear-gradient(135deg, var(--scholarly-gold) 0%, #d4af37 100%);
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
    }
  }
}

// Element Plus 适配
:deep(.el-button--primary) {
  --el-button-bg-color: var(--scholarly-gold);
  --el-button-border-color: var(--scholarly-gold);
  --el-button-hover-bg-color: #d4af37;
  --el-button-hover-border-color: #d4af37;
}

:deep(.el-tag--primary) {
  background: var(--scholarly-gold-soft);
  color: var(--scholarly-gold);
  border-color: var(--scholarly-gold);
}

:deep(.el-tag--warning) {
  background: rgba(230, 162, 60, 0.15);
  color: #e6a23c;
}

:deep(.el-tag--success) {
  background: rgba(39, 174, 96, 0.15);
  color: #27ae60;
}

:deep(.el-input__wrapper) {
  border-radius: 12px;
  box-shadow: 0 0 0 1px var(--scholarly-border) inset;

  &:hover {
    box-shadow: 0 0 0 1px var(--scholarly-gold) inset;
  }
}

:deep(.el-dialog) {
  border-radius: 20px;
  overflow: hidden;

  .el-dialog__header {
    background: linear-gradient(135deg, var(--scholarly-paper), var(--scholarly-paper-dark));
    border-bottom: 1px solid var(--scholarly-border);
  }

  .el-dialog__title {
    font-family: var(--scholarly-serif);
    color: var(--scholarly-ink);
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

<template>
  <div class="user-homepage">
    <!-- 用户信息卡片 -->
    <div class="user-card">
      <el-avatar :size="80" :src="user.avatar || defaultAvatar" />
      <div class="user-info">
        <h2>{{ user.nickname || user.username }}</h2>
        <p v-if="user.realName" class="real-name">真名：{{ user.realName }}</p>
        <p v-if="user.bio" class="bio">{{ user.bio }}</p>
        <div class="stats">
          <span class="stat-item">
            <strong>{{ stats.postsCount }}</strong> 帖子
          </span>
          <span class="stat-item">
            <strong>{{ stats.momentsCount }}</strong> 动态
          </span>
          <span class="stat-item">
            <strong>{{ stats.commentsCount }}</strong> 评论
          </span>
          <span class="stat-item">
            <strong>{{ stats.favoritesCount }}</strong> 收藏
          </span>
          <span class="stat-item">
            <strong>{{ stats.publicationsCount || 0 }}</strong> 论文
          </span>
        </div>
      </div>
    </div>

    <!-- 内容标签页 -->
    <el-tabs v-model="activeTab" class="content-tabs" @tab-change="handleTabChange">
      <!-- 帖子（文档） -->
      <el-tab-pane label="帖子" name="posts">
        <div v-if="loading.posts" v-loading="loading.posts" class="loading-container"></div>
        <el-empty v-else-if="posts.length === 0" description="还没有发布过帖子" />
        <div v-else class="content-list">
          <div
            v-for="post in posts"
            :key="post.id"
            class="content-item document-item"
            @click="goToDocument(post.id)"
          >
            <div class="document-header">
              <h3 class="document-title">{{ post.title }}</h3>
              <span class="document-time">{{ formatTime(post.createdAt) }}</span>
            </div>
            <p class="document-preview">
              {{ stripMarkdown(post.content) }}
            </p>
            <div class="document-meta">
              <span class="meta-item">
                <el-icon><View /></el-icon>
                {{ post.viewCount || 0 }} 浏览
              </span>
              <span class="meta-item">
                <el-icon><ChatDotRound /></el-icon>
                {{ post.commentCount || 0 }} 评论
              </span>
            </div>
          </div>
        </div>
        <el-pagination
          v-if="postsTotal > 0"
          v-model:current-page="postsPageNum"
          :page-size="pageSize"
          :total="postsTotal"
          layout="prev, pager, next"
          @current-change="loadPosts"
          class="pagination"
        />
      </el-tab-pane>

      <!-- 动态 -->
      <el-tab-pane label="动态" name="moments">
        <div v-if="loading.moments" v-loading="loading.moments" class="loading-container"></div>
        <el-empty v-else-if="moments.length === 0" description="还没有发布过动态" />
        <div v-else class="content-list">
          <div v-for="moment in moments" :key="moment.id" class="content-item">
            <div class="post-header">
              <el-avatar :size="40" :src="moment.avatar || defaultAvatar" />
              <div class="post-meta">
                <span class="post-author">{{ moment.nickname || moment.username }}</span>
                <span class="post-time">{{ formatTime(moment.createdAt) }}</span>
              </div>
            </div>
            <div class="post-content">{{ moment.content }}</div>
            <div class="post-actions">
              <span class="action-item">
                <el-icon><ChatDotRound /></el-icon>
                {{ moment.commentCount || 0 }} 评论
              </span>
            </div>
          </div>
        </div>
        <el-pagination
          v-if="momentsTotal > 0"
          v-model:current-page="momentsPageNum"
          :page-size="pageSize"
          :total="momentsTotal"
          layout="prev, pager, next"
          @current-change="loadMoments"
          class="pagination"
        />
      </el-tab-pane>

      <!-- 评论（动态评论 + 文档评论） -->
      <el-tab-pane label="评论" name="comments">
        <div v-if="loading.comments" v-loading="loading.comments" class="loading-container"></div>
        <el-empty v-else-if="allComments.length === 0" description="还没有发表过评论" />
        <div v-else class="content-list">
          <div v-for="comment in allComments" :key="comment.id" class="content-item comment-item">
            <div class="comment-header">
              <el-avatar :size="40" :src="comment.avatar || defaultAvatar" />
              <div class="comment-meta">
                <span class="comment-author">{{ comment.realName || comment.username }}</span>
                <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
              </div>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
            <div class="comment-target">
              <span v-if="comment.type === 'document'" class="target-label">评论了文档《</span>
              <span v-else class="target-label">评论了动态：</span>
              <span v-if="comment.type === 'document'" class="target-content">{{ comment.targetTitle }}</span>
              <span v-else class="target-content">{{
                comment.targetContent ? (comment.targetContent.length > 50
                  ? comment.targetContent.substring(0, 50) + '...'
                  : comment.targetContent)
                : '该动态已被删除'
              }}</span>
              <el-link
                v-if="comment.type === 'document' && comment.documentId"
                type="primary"
                :underline="false"
                @click="goToDocument(comment.documentId)"
                class="view-link"
              >
                查看文档
              </el-link>
            </div>
          </div>
        </div>
        <el-pagination
          v-if="commentsTotal > 0"
          v-model:current-page="commentsPageNum"
          :page-size="pageSize"
          :total="commentsTotal"
          layout="prev, pager, next"
          @current-change="loadComments"
          class="pagination"
        />
      </el-tab-pane>

      <!-- 收藏（动态收藏 + 文档收藏 + 匿名树洞收藏） -->
      <el-tab-pane label="收藏" name="favorites">
        <div v-if="loading.favorites" v-loading="loading.favorites" class="loading-container"></div>
        <el-empty v-else-if="allFavorites.length === 0" description="还没有收藏过内容" />
        <div v-else class="content-list">
          <!-- 动态收藏 -->
          <div
            v-for="item in allFavorites.filter(f => f.type === 'moment')"
            :key="`moment-${item.id}`"
            class="content-item"
          >
            <div class="post-header">
              <el-avatar :size="40" :src="item.avatar || defaultAvatar" />
              <div class="post-meta">
                <span class="post-author">{{ item.realName || item.username }}</span>
                <span class="post-time">{{ formatTime(item.createdAt) }}</span>
              </div>
            </div>
            <div class="post-content">{{ item.content }}</div>
            <div class="post-actions">
              <span class="action-item">
                <el-icon><ChatDotRound /></el-icon>
                {{ item.commentCount || 0 }} 评论
              </span>
              <span class="action-item favorited">
                <el-icon><Star /></el-icon>
                已收藏动态
              </span>
            </div>
          </div>
          <!-- 文档收藏 -->
          <div
            v-for="item in allFavorites.filter(f => f.type === 'document')"
            :key="`document-${item.id}`"
            class="content-item document-item"
            @click="goToDocument(item.id)"
          >
            <div class="document-header">
              <h3 class="document-title">{{ item.title }}</h3>
              <span class="document-time">{{ formatTime(item.createdAt) }}</span>
            </div>
            <p class="document-preview">
              {{ stripMarkdown(item.content) }}
            </p>
            <div class="document-meta">
              <span class="meta-item">
                <el-icon><View /></el-icon>
                {{ item.viewCount || 0 }} 浏览
              </span>
              <span class="meta-item favorited">
                <el-icon><Star /></el-icon>
                已收藏文档
              </span>
            </div>
          </div>
          <!-- 匿名树洞收藏 -->
          <div
            v-for="item in allFavorites.filter(f => f.type === 'treehole')"
            :key="`treehole-${item.id}`"
            class="content-item treehole-item"
          >
            <div class="treehole-header">
              <el-tag :type="getTreeHoleTypeColor(item.type)" size="small">
                {{ getTreeHoleTypeName(item.type) }}
              </el-tag>
              <span class="treehole-time">{{ formatTime(item.createdAt) }}</span>
            </div>
            <div class="treehole-content">{{ item.content }}</div>
            <div class="treehole-stats">
              <span class="stat-item">
                <el-icon><Select /></el-icon>
                {{ item.upvoteCount || 0 }} 赞同
              </span>
              <span class="stat-item">
                <el-icon><CloseBold /></el-icon>
                {{ item.downvoteCount || 0 }} 反对
              </span>
              <span class="stat-item">
                <el-icon><ChatDotRound /></el-icon>
                {{ item.commentCount || 0 }} 评论
              </span>
              <span class="stat-item favorited">
                <el-icon><Star /></el-icon>
                已收藏树洞
              </span>
            </div>
          </div>
        </div>
        <el-pagination
          v-if="favoritesTotal > 0"
          v-model:current-page="favoritesPageNum"
          :page-size="pageSize"
          :total="favoritesTotal"
          layout="prev, pager, next"
          @current-change="loadFavorites"
          class="pagination"
        />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Star, View, Select, CloseBold, User, Calendar, Reading } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { spaceAPI, momentAPI, docAPI, treeHoleAPI } from '@/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => parseInt(route.params.id))

const user = ref({})
const activeTab = ref('posts')
const pageSize = 10

// 数据列表
const posts = ref([]) // 文档
const moments = ref([]) // 动态
const allComments = ref([]) // 所有评论（动态+文档）
const allFavorites = ref([]) // 所有收藏（动态+文档）

// 分页
const postsPageNum = ref(1)
const momentsPageNum = ref(1)
const commentsPageNum = ref(1)
const favoritesPageNum = ref(1)

// 总数
const postsTotal = ref(0)
const momentsTotal = ref(0)
const commentsTotal = ref(0)
const favoritesTotal = ref(0)

// 统计数据
const stats = ref({
  postsCount: 0,
  momentsCount: 0,
  commentsCount: 0,
  favoritesCount: 0
})

// 加载状态
const loading = ref({
  posts: false,
  moments: false,
  comments: false,
  favorites: false
})

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

// 格式化时间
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

// 去除Markdown标记，提取纯文本预览
const stripMarkdown = (content) => {
  if (!content) return ''
  let text = content
    .replace(/#{1,6}\s+/g, '')
    .replace(/\*\*/g, '')
    .replace(/\*/g, '')
    .replace(/```[\s\S]*?```/g, '[代码块]')
    .replace(/`([^`]+)`/g, '$1')
    .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
    .replace(/!\[([^\]]*)\]\([^)]+\)/g, '[图片]')
    .replace(/^\s*[-*+]\s+/gm, '')
    .replace(/^\s*\d+\.\s+/gm, '')
    .replace(/\n+/g, ' ')
    .trim()
  return text.length > 100 ? text.substring(0, 100) + '...' : text
}

// 跳转到文档详情
const goToDocument = (documentId) => {
  router.push({ name: 'DocumentDetail', params: { id: documentId } })
}

// 获取树洞类型名称
const getTreeHoleTypeName = (type) => {
  const map = {
    question: '提问',
    venting: '吐槽',
    suggestion: '建议'
  }
  return map[type] || type
}

// 获取树洞类型颜色
const getTreeHoleTypeColor = (type) => {
  const map = {
    question: 'primary',
    venting: 'warning',
    suggestion: 'success'
  }
  return map[type] || 'info'
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return dateStr.split('T')[0]
}

// 标签页切换处理
const handleTabChange = (tabName) => {
  switch (tabName) {
    case 'posts':
      if (posts.value.length === 0) loadPosts()
      break
    case 'moments':
      if (moments.value.length === 0) loadMoments()
      break
    case 'comments':
      if (allComments.value.length === 0) loadComments()
      break
    case 'favorites':
      if (allFavorites.value.length === 0) loadFavorites()
      break
  }
}

// 加载用户信息
const loadUserInfo = async () => {
  try {
    const res = await spaceAPI.getUserProfile(userId.value)
    if (res.code === 200) {
      user.value = res.data
    }
  } catch (error) {
    ElMessage.error('获取用户信息失败')
  }
}

// 加载帖子列表（文档）
const loadPosts = async () => {
  loading.value.posts = true
  try {
    const res = await docAPI.getUserDocuments(userId.value, {
      pageNum: postsPageNum.value,
      pageSize
    })
    if (res.code === 200) {
      posts.value = res.data.records || []
      postsTotal.value = res.data.total || 0
      stats.value.postsCount = res.data.total || 0
    }
  } catch (error) {
    ElMessage.error('获取帖子列表失败')
  } finally {
    loading.value.posts = false
  }
}

// 加载动态列表
const loadMoments = async () => {
  loading.value.moments = true
  try {
    const res = await momentAPI.getUserMoments(userId.value, {
      pageNum: momentsPageNum.value,
      pageSize
    })
    if (res.code === 200) {
      moments.value = res.data.records || []
      momentsTotal.value = res.data.total || 0
      stats.value.momentsCount = res.data.total || 0
    }
  } catch (error) {
    ElMessage.error('获取动态列表失败')
  } finally {
    loading.value.moments = false
  }
}

// 加载评论列表（动态评论 + 文档评论）
const loadComments = async () => {
  loading.value.comments = true
  try {
    const [momentCommentsRes, docCommentsRes] = await Promise.all([
      momentAPI.getUserComments(userId.value, { pageNum: 1, pageSize: 100 }),
      docAPI.getUserDocComments(userId.value, { pageNum: 1, pageSize: 100 })
    ])

    let momentComments = []
    let docComments = []

    if (momentCommentsRes.code === 200) {
      momentComments = (momentCommentsRes.data.records || []).map(c => ({
        ...c,
        type: 'moment',
        targetContent: c.momentContent
      }))
    }

    if (docCommentsRes.code === 200) {
      docComments = (docCommentsRes.data.records || []).map(c => ({
        ...c,
        type: 'document',
        targetTitle: c.documentTitle,
        documentId: c.documentId
      }))
    }

    // 合并并按时间排序
    allComments.value = [...momentComments, ...docComments].sort((a, b) => {
      return new Date(b.createdAt) - new Date(a.createdAt)
    })

    // 分页处理
    const fromIndex = (commentsPageNum.value - 1) * pageSize
    const toIndex = fromIndex + pageSize
    allComments.value = allComments.value.slice(fromIndex, toIndex)

    commentsTotal.value = momentComments.length + docComments.length
    stats.value.commentsCount = commentsTotal.value
  } catch (error) {
    ElMessage.error('获取评论列表失败')
  } finally {
    loading.value.comments = false
  }
}

// 加载收藏列表（动态收藏 + 文档收藏 + 匿名树洞收藏）
const loadFavorites = async () => {
  loading.value.favorites = true
  try {
    const [momentFavRes, docFavRes, treeHoleFavRes] = await Promise.all([
      momentAPI.getUserFavorites(userId.value, { pageNum: 1, pageSize: 100 }),
      docAPI.getUserDocFavorites(userId.value, { pageNum: 1, pageSize: 100 }),
      treeHoleAPI.getUserFavorites({ pageNum: 1, pageSize: 100 }).catch(() => ({ code: 500, data: { records: [] } }))
    ])

    let momentFavorites = []
    let docFavorites = []
    let treeHoleFavorites = []

    if (momentFavRes.code === 200) {
      momentFavorites = (momentFavRes.data.records || []).map(item => ({
        ...item,
        type: 'moment'
      }))
    }

    if (docFavRes.code === 200) {
      docFavorites = (docFavRes.data.records || []).map(item => ({
        ...item,
        type: 'document'
      }))
    }

    if (treeHoleFavRes.code === 200) {
      // 获取收藏的树洞帖子详情
      const favoriteIds = (treeHoleFavRes.data || []).map(fav => fav.postId)
      if (favoriteIds.length > 0) {
        // 批量获取帖子详情
        const postDetails = await Promise.all(
          favoriteIds.map(postId =>
            treeHoleAPI.getPost(postId).catch(() => null)
          )
        )

        treeHoleFavorites = postDetails
          .filter(post => post !== null && post.code === 200)
          .map(item => ({
            ...item.data,
            type: 'treehole',
            createdAt: treeHoleFavRes.data.find(fav => fav.postId === item.data.id)?.createdAt || item.data.createdAt
          }))
      }
    }

    // 合并并按时间排序
    allFavorites.value = [...momentFavorites, ...docFavorites, ...treeHoleFavorites].sort((a, b) => {
      return new Date(b.createdAt) - new Date(a.createdAt)
    })

    // 分页处理
    const fromIndex = (favoritesPageNum.value - 1) * pageSize
    const toIndex = fromIndex + pageSize
    allFavorites.value = allFavorites.value.slice(fromIndex, toIndex)

    favoritesTotal.value = momentFavorites.length + docFavorites.length + treeHoleFavorites.length
    stats.value.favoritesCount = favoritesTotal.value
  } catch (error) {
    ElMessage.error('获取收藏列表失败')
  } finally {
    loading.value.favorites = false
  }
}

onMounted(async () => {
  await loadUserInfo()
  // 默认加载帖子列表
  await loadPosts()
})
</script>

<style scoped lang="scss">
// Scholarly Elegance Design System
.user-homepage {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-gold-glow: rgba(201, 169, 98, 0.4);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  max-width: 900px;
  margin: 0 auto;
  padding: 32px;
  background: var(--scholarly-paper);
  min-height: 100vh;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 用户信息卡片 - Scholarly Elegance Style
.user-card {
  background: linear-gradient(135deg, var(--scholarly-ink) 0%, #1a252f 100%);
  border-radius: 20px;
  padding: 36px;
  display: flex;
  gap: 28px;
  color: var(--scholarly-paper);
  margin-bottom: 32px;
  box-shadow: 0 12px 40px rgba(44, 62, 80, 0.2);
  position: relative;
  overflow: hidden;
  animation: fadeInUp 0.6s ease-out;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    right: 0;
    width: 200px;
    height: 200px;
    background: radial-gradient(circle, var(--scholarly-gold-soft) 0%, transparent 70%);
    opacity: 0.6;
  }

  :deep(.el-avatar) {
    border: 3px solid var(--scholarly-gold);
    box-shadow: 0 0 20px var(--scholarly-gold-glow);
    flex-shrink: 0;
  }

  .user-info {
    flex: 1;
    position: relative;
    z-index: 1;

    h2 {
      margin: 0 0 12px 0;
      font-family: var(--scholarly-serif);
      font-size: 28px;
      font-weight: 600;
      color: var(--scholarly-paper);
      text-shadow: 0 2px 10px rgba(0, 0, 0, 0.2);
    }

    .real-name {
      margin: 0 0 10px 0;
      font-size: 14px;
      color: var(--scholarly-gold);
      font-weight: 500;
    }

    .bio {
      margin: 0 0 18px 0;
      opacity: 0.9;
      line-height: 1.7;
      font-size: 15px;
      color: rgba(250, 248, 245, 0.85);
    }

    .stats {
      display: flex;
      gap: 28px;
      padding-top: 18px;
      border-top: 1px solid rgba(201, 169, 98, 0.2);

      .stat-item {
        font-size: 14px;
        color: rgba(250, 248, 245, 0.8);

        strong {
          font-size: 22px;
          font-weight: 600;
          margin-right: 6px;
          color: var(--scholarly-gold);
        }
      }
    }
  }
}

// 内容标签页 - Scholarly Elegance Style
.content-tabs {
  background: var(--scholarly-paper);
  border-radius: 18px;
  padding: 24px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
  animation: fadeInUp 0.6s ease-out 0.1s backwards;

  :deep(.el-tabs__header) {
    margin-bottom: 24px;
    border-bottom: 1px solid rgba(44, 62, 80, 0.08);
  }

  :deep(.el-tabs__item) {
    font-family: var(--scholarly-serif);
    font-size: 16px;
    font-weight: 500;
    color: rgba(44, 62, 80, 0.6);
    transition: all 0.3s ease;

    &:hover {
      color: var(--scholarly-gold);
    }

    &.is-active {
      color: var(--scholarly-gold);
    }
  }

  :deep(.el-tabs__active-bar) {
    background: var(--scholarly-gold);
  }
}

.loading-container {
  min-height: 200px;
}

.content-list {
  .content-item {
    padding: 22px;
    border-radius: 14px;
    background: var(--scholarly-paper-dark);
    margin-bottom: 16px;
    transition: all 0.3s ease;
    border: 1px solid transparent;

    &:hover {
      background: #fff;
      box-shadow: 0 6px 20px rgba(44, 62, 80, 0.08);
      border-color: rgba(201, 169, 98, 0.2);
    }

    &.document-item {
      cursor: pointer;

      &:hover {
        border-left: 3px solid var(--scholarly-gold);
        padding-left: 19px;
      }
    }
  }
}

// 文档项目样式 - Scholarly Elegance
.document-item {
  .document-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 12px;

    .document-title {
      margin: 0;
      font-family: var(--scholarly-serif);
      font-size: 18px;
      font-weight: 600;
      color: var(--scholarly-ink);
      flex: 1;
      line-height: 1.5;
      transition: color 0.3s ease;
    }

    .document-time {
      font-size: 13px;
      color: rgba(44, 62, 80, 0.5);
      margin-left: 16px;
      white-space: nowrap;
    }
  }

  &:hover .document-title {
    color: var(--scholarly-gold);
  }

  .document-preview {
    color: rgba(44, 62, 80, 0.7);
    line-height: 1.7;
    font-size: 14px;
    margin-bottom: 14px;
  }

  .document-meta {
    display: flex;
    gap: 22px;
    padding-top: 12px;
    border-top: 1px solid rgba(44, 62, 80, 0.06);

    .meta-item {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: rgba(44, 62, 80, 0.5);

      &.favorited {
        color: var(--scholarly-gold);
      }
    }
  }
}

// 树洞项目样式 - Scholarly Elegance
.treehole-item {
  .treehole-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    :deep(.el-tag) {
      background: var(--scholarly-gold-soft);
      border-color: rgba(201, 169, 98, 0.3);
    }
  }

  .treehole-time {
    font-size: 13px;
    color: rgba(44, 62, 80, 0.5);
  }

  .treehole-content {
    color: var(--scholarly-ink);
    line-height: 1.85;
    font-size: 15px;
    white-space: pre-wrap;
    word-break: break-word;
    margin-bottom: 14px;
  }

  .treehole-stats {
    display: flex;
    gap: 22px;
    padding-top: 14px;
    border-top: 1px solid rgba(44, 62, 80, 0.06);

    .stat-item {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: rgba(44, 62, 80, 0.6);

      &.favorited {
        color: var(--scholarly-gold);
      }
    }
  }
}

// 帖子和评论头部样式 - Scholarly Elegance
.post-header,
.comment-header {
  display: flex;
  gap: 14px;
  margin-bottom: 14px;

  :deep(.el-avatar) {
    border: 2px solid rgba(201, 169, 98, 0.3);
  }

  .post-meta,
  .comment-meta {
    display: flex;
    flex-direction: column;
    justify-content: center;

    .post-author,
    .comment-author {
      font-weight: 600;
      color: var(--scholarly-ink);
      font-size: 15px;
    }

    .post-time,
    .comment-time {
      font-size: 13px;
      color: rgba(44, 62, 80, 0.5);
      margin-top: 3px;
    }
  }
}

.post-content,
.comment-content {
  color: var(--scholarly-ink);
  line-height: 1.85;
  font-size: 15px;
  white-space: pre-wrap;
  word-break: break-word;
  margin-bottom: 14px;
}

.post-actions {
  display: flex;
  gap: 22px;
  padding-top: 14px;
  border-top: 1px solid rgba(44, 62, 80, 0.06);

  .action-item {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
    color: rgba(44, 62, 80, 0.6);
    cursor: pointer;
    transition: color 0.3s ease;

    &:hover {
      color: var(--scholarly-gold);
    }

    &.favorited {
      color: var(--scholarly-gold);
    }
  }
}

// 评论项目样式 - Scholarly Elegance
.comment-item {
  .comment-target {
    margin-top: 14px;
    padding: 14px;
    background: #fff;
    border-radius: 10px;
    border-left: 3px solid var(--scholarly-gold);
    font-size: 14px;
    box-shadow: 0 2px 8px rgba(44, 62, 80, 0.04);

    .target-label {
      color: rgba(44, 62, 80, 0.5);
    }

    .target-content {
      color: rgba(44, 62, 80, 0.7);
      margin-right: 12px;
    }

    .view-link {
      font-size: 13px;
      color: var(--scholarly-gold);

      &:hover {
        color: #b8963e;
      }
    }
  }
}

// 分页样式 - Scholarly Elegance
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid rgba(44, 62, 80, 0.06);

  :deep(.el-pagination) {
    .el-pager li {
      &.is-active {
        background: var(--scholarly-gold);
        color: #fff;
      }

      &:hover:not(.is-active) {
        color: var(--scholarly-gold);
      }
    }

    .btn-prev,
    .btn-next {
      &:hover {
        color: var(--scholarly-gold);
      }
    }
  }
}

// 空状态样式
:deep(.el-empty) {
  .el-empty__description {
    color: rgba(44, 62, 80, 0.5);
  }
}
</style>

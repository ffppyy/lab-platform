<script setup lang="ts">
import { ref, computed, onMounted, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Star, View, Document, Collection } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/User'
import { spaceAPI } from '@/api/Space'
import { momentAPI } from '@/api/Moment'
import { documentAPI } from '@/api/Document'
import { treeHoleAPI } from '@/api/TreeHole'
import type { UserProfile } from '@/types/Space'
import type { Moment, MomentComment } from '@/types/Moment'
import type { Document as DocType, DocumentComment } from '@/types/Document'
import type { TreeHolePost } from '@/types/TreeHole'
import { randomImage } from '@/utils/RandomImage'

interface ExtendedUserProfile extends UserProfile {
  realName?: string
}

interface ExtendedMoment extends Moment {
  avatar?: string
  nickname?: string
  username?: string
}

interface ExtendedDocument extends DocType {
  viewCount?: number
  commentCount?: number
}

interface MergedComment {
  id: number
  content: string
  createdAt: string
  avatar?: string
  realName?: string
  username?: string
  type: 'moment' | 'document'
  targetTitle?: string
  targetContent?: string
  documentId?: number
}

interface MergedFavorite {
  id: number
  content?: string
  title?: string
  createdAt: string
  avatar?: string
  realName?: string
  username?: string
  type: 'moment' | 'document' | 'treehole'
  commentCount?: number
  viewCount?: number
  upvoteCount?: number
  downvoteCount?: number
  treeHoleType?: string
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => parseInt(route.params.id as string))

const user: Ref<Partial<ExtendedUserProfile>> = ref({})
const activeTab = ref('posts')
const pageSize = 10

// Data lists
const posts: Ref<ExtendedDocument[]> = ref([])
const moments: Ref<ExtendedMoment[]> = ref([])
const allComments: Ref<MergedComment[]> = ref([])
const allFavorites: Ref<MergedFavorite[]> = ref([])

// Pagination
const postsPageNum = ref(1)
const momentsPageNum = ref(1)
const commentsPageNum = ref(1)
const favoritesPageNum = ref(1)

// Totals
const postsTotal = ref(0)
const momentsTotal = ref(0)
const commentsTotal = ref(0)
const favoritesTotal = ref(0)

// Stats
const stats = ref({
  postsCount: 0,
  momentsCount: 0,
  commentsCount: 0,
  favoritesCount: 0,
  publicationsCount: 0
})

// Loading states
const loading = ref({
  posts: false,
  moments: false,
  comments: false,
  favorites: false
})

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23539dfd"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

// Format time
const formatTime = (dateTimeStr: string | undefined): string => {
  if (!dateTimeStr) return ''
  const date = new Date(dateTimeStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  return dateTimeStr.replace('T', ' ').substring(0, 10)
}

// Strip Markdown for preview
const stripMarkdown = (content: string | undefined): string => {
  if (!content) return ''
  let text = content
    .replace(/#{1,6}\s+/g, '')
    .replace(/\*\*/g, '')
    .replace(/\*/g, '')
    .replace(/```[\s\S]*?```/g, '[代码]')
    .replace(/`([^`]+)`/g, '$1')
    .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
    .replace(/!\[([^\]]*)\]\([^)]+\)/g, '[图片]')
    .replace(/^\s*[-*+]\s+/gm, '')
    .replace(/^\s*\d+\.\s+/gm, '')
    .replace(/\n+/g, ' ')
    .trim()
  return text.length > 120 ? text.substring(0, 120) + '...' : text
}

// Navigate to document detail
const goToDocument = (documentId: number): void => {
  router.push({ name: 'DocumentDetail', params: { id: documentId } })
}

// Tab change handler
const handleTabChange = (tabName: string | number): void => {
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

// Load user info
const loadUserInfo = async (): Promise<void> => {
  try {
    const res = await spaceAPI.getUserProfile(userId.value)
    if (res.code === 200) {
      user.value = res.data as ExtendedUserProfile
    }
  } catch {
    ElMessage.error('加载用户信息失败')
  }
}

// Load posts (documents)
const loadPosts = async (): Promise<void> => {
  loading.value.posts = true
  try {
    const res = await documentAPI.getUserDocuments(userId.value, {
      pageNum: postsPageNum.value,
      pageSize
    })
    if (res.code === 200) {
      posts.value = (res.data.records || []) as ExtendedDocument[]
      postsTotal.value = res.data.total || 0
      stats.value.postsCount = res.data.total || 0
    }
  } catch {
    ElMessage.error('加载文章失败')
  } finally {
    loading.value.posts = false
  }
}

// Load moments
const loadMoments = async (): Promise<void> => {
  loading.value.moments = true
  try {
    const res = await momentAPI.getUserMoments(userId.value, {
      pageNum: momentsPageNum.value,
      pageSize
    })
    if (res.code === 200) {
      moments.value = (res.data.records || []) as ExtendedMoment[]
      momentsTotal.value = res.data.total || 0
      stats.value.momentsCount = res.data.total || 0
    }
  } catch {
    ElMessage.error('加载动态失败')
  } finally {
    loading.value.moments = false
  }
}

// Load comments
const loadComments = async (): Promise<void> => {
  loading.value.comments = true
  try {
    const [momentCommentsRes, docCommentsRes] = await Promise.all([
      momentAPI.getUserComments(userId.value, { page: 1, size: 100 }),
      documentAPI.getUserComments(userId.value, { page: 1, size: 100 })
    ])

    let momentComments: MergedComment[] = []
    let docComments: MergedComment[] = []

    if (momentCommentsRes.code === 200) {
      momentComments = ((momentCommentsRes.data.records || []) as (MomentComment & { momentContent?: string })[]).map(c => ({
        id: c.id,
        content: c.content,
        createdAt: c.createdAt,
        avatar: (c as { avatar?: string }).avatar,
        realName: (c as { realName?: string }).realName,
        username: (c as { username?: string }).username,
        type: 'moment' as const,
        targetContent: c.momentContent
      }))
    }

    if (docCommentsRes.code === 200) {
      docComments = ((docCommentsRes.data.records || []) as (DocumentComment & { documentTitle?: string; documentId?: number })[]).map(c => ({
        id: c.id,
        content: c.content,
        createdAt: c.createdAt,
        avatar: (c as { avatar?: string }).avatar,
        realName: (c as { realName?: string }).realName,
        username: (c as { username?: string }).username,
        type: 'document' as const,
        targetTitle: c.documentTitle,
        documentId: c.documentId
      }))
    }

    const merged = [...momentComments, ...docComments].sort((a, b) => {
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    })

    const fromIndex = (commentsPageNum.value - 1) * pageSize
    const toIndex = fromIndex + pageSize
    allComments.value = merged.slice(fromIndex, toIndex)

    commentsTotal.value = momentComments.length + docComments.length
    stats.value.commentsCount = commentsTotal.value
  } catch {
    ElMessage.error('加载评论失败')
  } finally {
    loading.value.comments = false
  }
}

// Load favorites
const loadFavorites = async (): Promise<void> => {
  loading.value.favorites = true
  try {
    const [momentFavRes, docFavRes] = await Promise.all([
      momentAPI.getUserFavorites(userId.value, { page: 1, size: 100 }),
      documentAPI.getUserFavorites(userId.value, { page: 1, size: 100 })
    ])

    let momentFavorites: MergedFavorite[] = []
    let docFavorites: MergedFavorite[] = []

    if (momentFavRes.code === 200) {
      momentFavorites = ((momentFavRes.data.records || []) as Moment[]).map(item => ({
        id: item.id,
        content: item.content,
        createdAt: item.createdAt,
        avatar: (item as { avatar?: string }).avatar,
        realName: (item as { realName?: string }).realName,
        username: (item as { username?: string }).username,
        type: 'moment' as const,
        commentCount: item.commentCount
      }))
    }

    if (docFavRes.code === 200) {
      docFavorites = ((docFavRes.data.records || []) as DocType[]).map(item => ({
        id: item.id,
        title: item.title,
        content: item.content,
        createdAt: item.createdAt,
        type: 'document' as const,
        viewCount: (item as ExtendedDocument).viewCount
      }))
    }

    const merged = [...momentFavorites, ...docFavorites].sort((a, b) => {
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    })

    const fromIndex = (favoritesPageNum.value - 1) * pageSize
    const toIndex = fromIndex + pageSize
    allFavorites.value = merged.slice(fromIndex, toIndex)

    favoritesTotal.value = momentFavorites.length + docFavorites.length
    stats.value.favoritesCount = favoritesTotal.value
  } catch {
    ElMessage.error('加载收藏失败')
  } finally {
    loading.value.favorites = false
  }
}

onMounted(async () => {
  await loadUserInfo()
  // Load all data in parallel to populate stats immediately
  await Promise.all([
    loadPosts(),
    loadMoments(),
    loadComments(),
    loadFavorites()
  ])
})
</script>

<template>
  <Swiper :src="randomImage()">
    <div class="swiper-title">
      <img :src="user.avatar || defaultAvatar" class="user-avatar" />
      <div class="user-info">
        <h1 class="user-name">{{ user.nickname || user.username }}</h1>
        <p class="user-bio">{{ user.bio || '这个人很懒，什么都没写~' }}</p>
      </div>
    </div>
  </Swiper>

  <div class="main">
    <!-- 统计卡片 -->
    <div class="stats-card">
      <div class="stat-item">
        <el-icon><Document /></el-icon>
        <div class="stat-content">
          <span class="stat-num">{{ stats.postsCount }}</span>
          <span class="stat-label">文章</span>
        </div>
      </div>
      <div class="stat-item">
        <el-icon><ChatDotRound /></el-icon>
        <div class="stat-content">
          <span class="stat-num">{{ stats.momentsCount }}</span>
          <span class="stat-label">动态</span>
        </div>
      </div>
      <div class="stat-item">
        <el-icon><Collection /></el-icon>
        <div class="stat-content">
          <span class="stat-num">{{ stats.commentsCount }}</span>
          <span class="stat-label">评论</span>
        </div>
      </div>
      <div class="stat-item">
        <el-icon><Star /></el-icon>
        <div class="stat-content">
          <span class="stat-num">{{ stats.favoritesCount }}</span>
          <span class="stat-label">收藏</span>
        </div>
      </div>
    </div>

    <!-- 内容标签页 -->
    <div class="content-card">
      <div class="tabs-header">
        <div
          class="tab-item"
          :class="{ active: activeTab === 'posts' }"
          @click="activeTab = 'posts'; handleTabChange('posts')"
        >
          文章
        </div>
        <div
          class="tab-item"
          :class="{ active: activeTab === 'moments' }"
          @click="activeTab = 'moments'; handleTabChange('moments')"
        >
          动态
        </div>
        <div
          class="tab-item"
          :class="{ active: activeTab === 'comments' }"
          @click="activeTab = 'comments'; handleTabChange('comments')"
        >
          评论
        </div>
        <div
          class="tab-item"
          :class="{ active: activeTab === 'favorites' }"
          @click="activeTab = 'favorites'; handleTabChange('favorites')"
        >
          收藏
        </div>
      </div>

      <div class="tabs-content">
        <!-- 文章列表 -->
        <div v-if="activeTab === 'posts'" class="tab-pane">
          <div v-if="loading.posts" v-loading="loading.posts" class="loading-box"></div>
          <div v-else-if="posts.length === 0" class="empty-box">
            <el-icon><Document /></el-icon>
            <p>暂无文章</p>
          </div>
          <div v-else class="list">
            <div
              v-for="post in posts"
              :key="post.id"
              class="list-item post-item"
              @click="goToDocument(post.id)"
            >
              <h3 class="post-title">{{ post.title }}</h3>
              <p class="post-preview">{{ stripMarkdown(post.content) }}</p>
              <div class="post-meta">
                <span><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
                <span><el-icon><ChatDotRound /></el-icon> {{ post.commentCount || 0 }}</span>
                <span class="time">{{ formatTime(post.createdAt) }}</span>
              </div>
            </div>
          </div>
          <el-pagination
            v-if="postsTotal > pageSize"
            v-model:current-page="postsPageNum"
            :page-size="pageSize"
            :total="postsTotal"
            layout="prev, pager, next"
            @current-change="loadPosts"
            class="pagination"
          />
        </div>

        <!-- 动态列表 -->
        <div v-if="activeTab === 'moments'" class="tab-pane">
          <div v-if="loading.moments" v-loading="loading.moments" class="loading-box"></div>
          <div v-else-if="moments.length === 0" class="empty-box">
            <el-icon><ChatDotRound /></el-icon>
            <p>暂无动态</p>
          </div>
          <div v-else class="list">
            <div v-for="moment in moments" :key="moment.id" class="list-item moment-item">
              <p class="moment-content">{{ moment.content }}</p>
              <div class="moment-meta">
                <span><el-icon><ChatDotRound /></el-icon> {{ moment.commentCount || 0 }} 评论</span>
                <span class="time">{{ formatTime(moment.createdAt) }}</span>
              </div>
            </div>
          </div>
          <el-pagination
            v-if="momentsTotal > pageSize"
            v-model:current-page="momentsPageNum"
            :page-size="pageSize"
            :total="momentsTotal"
            layout="prev, pager, next"
            @current-change="loadMoments"
            class="pagination"
          />
        </div>

        <!-- 评论列表 -->
        <div v-if="activeTab === 'comments'" class="tab-pane">
          <div v-if="loading.comments" v-loading="loading.comments" class="loading-box"></div>
          <div v-else-if="allComments.length === 0" class="empty-box">
            <el-icon><Collection /></el-icon>
            <p>暂无评论</p>
          </div>
          <div v-else class="list">
            <div v-for="comment in allComments" :key="comment.id" class="list-item comment-item">
              <p class="comment-content">{{ comment.content }}</p>
              <div class="comment-target">
                <span class="label">{{ comment.type === 'document' ? '评论文章：' : '评论动态：' }}</span>
                <span class="target" @click="comment.documentId && goToDocument(comment.documentId)">
                  {{ comment.type === 'document' ? comment.targetTitle : (comment.targetContent?.substring(0, 30) + '...') }}
                </span>
              </div>
              <div class="comment-meta">
                <span class="time">{{ formatTime(comment.createdAt) }}</span>
              </div>
            </div>
          </div>
          <el-pagination
            v-if="commentsTotal > pageSize"
            v-model:current-page="commentsPageNum"
            :page-size="pageSize"
            :total="commentsTotal"
            layout="prev, pager, next"
            @current-change="loadComments"
            class="pagination"
          />
        </div>

        <!-- 收藏列表 -->
        <div v-if="activeTab === 'favorites'" class="tab-pane">
          <div v-if="loading.favorites" v-loading="loading.favorites" class="loading-box"></div>
          <div v-else-if="allFavorites.length === 0" class="empty-box">
            <el-icon><Star /></el-icon>
            <p>暂无收藏</p>
          </div>
          <div v-else class="list">
            <div
              v-for="item in allFavorites"
              :key="`${item.type}-${item.id}`"
              class="list-item favorite-item"
              :class="{ clickable: item.type === 'document' }"
              @click="item.type === 'document' && goToDocument(item.id)"
            >
              <div class="fav-type">
                <el-tag size="small" :type="item.type === 'document' ? 'primary' : 'success'">
                  {{ item.type === 'document' ? '文章' : '动态' }}
                </el-tag>
              </div>
              <h4 v-if="item.title" class="fav-title">{{ item.title }}</h4>
              <p v-else class="fav-content">{{ item.content?.substring(0, 100) }}{{ (item.content?.length || 0) > 100 ? '...' : '' }}</p>
              <div class="fav-meta">
                <span class="time">{{ formatTime(item.createdAt) }}</span>
              </div>
            </div>
          </div>
          <el-pagination
            v-if="favoritesTotal > pageSize"
            v-model:current-page="favoritesPageNum"
            :page-size="pageSize"
            :total="favoritesTotal"
            layout="prev, pager, next"
            @current-change="loadFavorites"
            class="pagination"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.swiper-title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  background-color: rgba(0, 0, 0, 0.3);
  width: 100%;
  height: 100%;
  padding-bottom: 60px;

  .user-avatar {
    width: 100px;
    height: 100px;
    border-radius: 50%;
    border: 4px solid rgba(255, 255, 255, 0.8);
    object-fit: cover;
  }

  .user-info {
    color: #fff;
    text-shadow: 0 2px 10px rgba(0, 0, 0, 0.3);

    .user-name {
      font-size: 32px;
      font-weight: 600;
      margin: 0 0 8px;
    }

    .user-bio {
      font-size: 15px;
      margin: 0;
      opacity: 0.9;
    }
  }
}

.main {
  width: $w;
  margin: 0 auto;
  padding: 30px;
}

// 统计卡片
.stats-card {
  display: flex;
  justify-content: space-around;
  background: #fff;
  border-radius: $round;
  padding: 25px;
  margin-bottom: 25px;
  box-shadow: $shadeColor;
  border: 1px solid $borderColor;
  transition: all $move;

  .stat-item {
    display: flex;
    align-items: center;
    gap: 12px;

    .el-icon {
      font-size: 28px;
      color: $color;
    }

    .stat-content {
      display: flex;
      flex-direction: column;

      .stat-num {
        font-size: 24px;
        font-weight: 600;
        color: $textColor;
        transition: color $move;
      }

      .stat-label {
        font-size: 13px;
        color: #999;
      }
    }
  }
}

// 内容卡片
.content-card {
  background: #fff;
  border-radius: $round;
  box-shadow: $shadeColor;
  border: 1px solid $borderColor;
  overflow: hidden;
  transition: all $move;
}

// 标签页头部
.tabs-header {
  display: flex;
  border-bottom: 1px solid $borderColor;
  transition: border $move;

  .tab-item {
    flex: 1;
    text-align: center;
    padding: 16px 20px;
    font-size: 15px;
    color: #666;
    cursor: pointer;
    position: relative;
    transition: all $move;

    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 50%;
      transform: translateX(-50%);
      width: 0;
      height: 3px;
      background: $color;
      transition: width $move;
    }

    &:hover {
      color: $color;
    }

    &.active {
      color: $color;
      font-weight: 500;

      &::after {
        width: 40px;
      }
    }
  }
}

// 标签页内容
.tabs-content {
  padding: 20px;
}

.tab-pane {
  min-height: 300px;
}

.loading-box {
  min-height: 200px;
}

.empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
  color: #ccc;

  .el-icon {
    font-size: 50px;
    margin-bottom: 15px;
  }

  p {
    font-size: 14px;
    margin: 0;
  }
}

// 列表项
.list-item {
  padding: 18px;
  margin-bottom: 15px;
  border: 1px solid $borderColor;
  border-radius: $round;
  background: #fafbfc;
  transition: all $move;

  &:last-child {
    margin-bottom: 0;
  }

  &:hover {
    border-color: $color;
    box-shadow: 0 4px 12px rgba(83, 157, 253, 0.1);
  }
}

// 文章项
.post-item {
  cursor: pointer;

  .post-title {
    font-size: 17px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 10px;
    transition: color $move;
  }

  &:hover .post-title {
    color: $color;
  }

  .post-preview {
    font-size: 14px;
    color: #666;
    line-height: 1.6;
    margin: 0 0 12px;
  }

  .post-meta {
    display: flex;
    gap: 20px;
    font-size: 13px;
    color: #999;

    span {
      display: flex;
      align-items: center;
      gap: 4px;
    }

    .time {
      margin-left: auto;
    }
  }
}

// 动态项
.moment-item {
  .moment-content {
    font-size: 15px;
    color: $textColor;
    line-height: 1.7;
    margin: 0 0 12px;
    transition: color $move;
  }

  .moment-meta {
    display: flex;
    justify-content: space-between;
    font-size: 13px;
    color: #999;

    span {
      display: flex;
      align-items: center;
      gap: 4px;
    }
  }
}

// 评论项
.comment-item {
  .comment-content {
    font-size: 15px;
    color: $textColor;
    line-height: 1.6;
    margin: 0 0 12px;
    transition: color $move;
  }

  .comment-target {
    padding: 10px 12px;
    background: #f0f2f5;
    border-radius: 4px;
    font-size: 13px;
    margin-bottom: 10px;

    .label {
      color: #999;
    }

    .target {
      color: $color;
      cursor: pointer;

      &:hover {
        text-decoration: underline;
      }
    }
  }

  .comment-meta {
    font-size: 13px;
    color: #999;
  }
}

// 收藏项
.favorite-item {
  &.clickable {
    cursor: pointer;
  }

  .fav-type {
    margin-bottom: 10px;
  }

  .fav-title {
    font-size: 16px;
    font-weight: 500;
    color: $textColor;
    margin: 0 0 8px;
    transition: color $move;
  }

  &.clickable:hover .fav-title {
    color: $color;
  }

  .fav-content {
    font-size: 14px;
    color: #666;
    line-height: 1.6;
    margin: 0 0 10px;
  }

  .fav-meta {
    font-size: 13px;
    color: #999;
  }
}

// 分页
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 25px;
  padding-top: 20px;
  border-top: 1px solid $borderColor;
  transition: border $move;
}

// 响应式
@media (max-width: 768px) {
  .main {
    padding: 15px;
  }

  .stats-card {
    flex-wrap: wrap;
    gap: 20px;
    padding: 20px;

    .stat-item {
      width: 45%;
      justify-content: center;
    }
  }

  .swiper-title {
    flex-direction: column;
    text-align: center;

    .user-avatar {
      width: 80px;
      height: 80px;
    }

    .user-info .user-name {
      font-size: 24px;
    }
  }
}
</style>

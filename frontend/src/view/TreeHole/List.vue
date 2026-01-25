<script setup lang="ts">
/**
 * TreeHole List - 匿名树洞
 * 博客模板风格
 */
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  Clock,
  Search,
  Edit,
  Star,
  StarFilled,
  Close,
  ChatLineRound,
  CollectionTag,
  Pointer,
  SortDown,
  TrendCharts
} from '@element-plus/icons-vue'
import { treeHoleAPI, type TreeHoleCategory } from '@/api/TreeHole'
import { useUserStore } from '@/stores/User'
import { getFingerprint } from '@/utils/Fingerprint'
import type {
  TreeHolePost,
  TreeHoleComment,
  TreeHoleQueryParams,
  TreeHoleVoteStatus,
  PublishTreeHoleData,
  AddTreeHoleCommentData
} from '@/types/TreeHole'

// Store
const userStore = useUserStore()

// 树洞专用 Hero 背景图 - 森林/神秘氛围
const heroImage = 'https://images.unsplash.com/photo-1448375240586-882707db888b?w=1920&q=80'

// Fingerprint for anonymous identification
const fingerprint = ref<string>('')

// Loading states
const loading = ref(false)
const loadingComments = reactive<Record<number, boolean>>({})

// Posts data
const posts = ref<(TreeHolePost & { userVoteType?: 'up' | 'down' | null; favorited?: boolean })[]>([])
const total = ref(0)

// Query params
const queryParams = reactive<TreeHoleQueryParams>({
  page: 1,
  size: 20,
  sortBy: 'latest',
  tag: ''
})

// Search
const searchKeyword = ref('')

// Expanded posts (showing comments)
const expandedPosts = ref<Set<number>>(new Set())

// Comments data
const commentsMap = reactive<Record<number, TreeHoleComment[]>>({})

// Comment input
const commentInputs = reactive<Record<number, string>>({})
const replyInputs = reactive<Record<string, boolean>>({})
const replyContents = reactive<Record<string, string>>({})
const replyToFloor = reactive<Record<string, number | undefined>>({})
const replyToName = reactive<Record<string, string>>({})

// Publish dialog
const showPublishDialog = ref(false)
const publishForm = reactive<{ content: string; selectedTags: string[] }>({
  content: '',
  selectedTags: []
})
const publishing = ref(false)

// 已有标签（从分类接口获取，排除"全部"）
const existingTags = computed(() => {
  return categories.value
    .filter(c => c.value !== '')
    .map(c => c.label)
})

// 动态分类列表
const categories = ref<TreeHoleCategory[]>([])

// 获取分类列表
const fetchCategories = async () => {
  try {
    const res = await treeHoleAPI.getCategories()
    if (res.code === 200 && res.data) {
      categories.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch categories:', error)
  }
}

// 统计数据
const stats = computed(() => ({
  postCount: total.value,
  todayCount: posts.value.filter(p => {
    const today = new Date().toDateString()
    return new Date(p.createdAt).toDateString() === today
  }).length
}))

// Initialize fingerprint
onMounted(async () => {
  fingerprint.value = await getFingerprint()
  fetchCategories()
  fetchPosts()
})

/**
 * Fetch posts list
 */
// 生成匿名名称
const generateAnonymousName = (id: number): string => {
  const adjectives = ['快乐的', '神秘的', '可爱的', '勇敢的', '温柔的', '聪明的', '活泼的', '安静的']
  const nouns = ['小猫', '小狗', '兔子', '熊猫', '狐狸', '松鼠', '海豚', '企鹅']
  const adjIndex = id % adjectives.length
  const nounIndex = Math.floor(id / adjectives.length) % nouns.length
  return adjectives[adjIndex] + nouns[nounIndex]
}

// 当前选中的标签
const currentTag = ref('')

// 切换标签筛选
const handleTagChange = (tag: string) => {
  currentTag.value = tag
  queryParams.tag = tag
  queryParams.page = 1
  fetchPosts()
}

// 标签颜色
const tagColors = [
  { color: '#6610f2', bg: 'rgba(102, 16, 242, 0.1)' },   // 紫色
  { color: '#dc3545', bg: 'rgba(220, 53, 69, 0.1)' },    // 红色
  { color: '#20c997', bg: 'rgba(32, 201, 151, 0.1)' },   // 青色
  { color: '#fd7e14', bg: 'rgba(253, 126, 20, 0.1)' },   // 橙色
  { color: '#0d6efd', bg: 'rgba(13, 110, 253, 0.1)' },   // 蓝色
  { color: '#d63384', bg: 'rgba(214, 51, 132, 0.1)' },   // 粉色
  { color: '#198754', bg: 'rgba(25, 135, 84, 0.1)' },    // 绿色
]

// 获取筛选栏标签颜色
const getTagColor = (index: number) => {
  return tagColors[index % tagColors.length]
}

// 获取帖子标签样式
const getTagStyle = (index: number) => {
  const color = tagColors[index % tagColors.length]
  return {
    color: color.color,
    background: color.bg
  }
}

const fetchPosts = async () => {
  loading.value = true
  try {
    const res = await treeHoleAPI.getPosts({
      ...queryParams,
      keyword: searchKeyword.value || undefined
    })
    if (res.code === 200 && res.data) {
      // 兼容 records 和 result 两种字段名
      const records = res.data.records || res.data.result || []
      posts.value = records.map((post: TreeHolePost) => {
        // 解析 tags（后端返回 JSON 字符串）
        let parsedTags: string[] = []
        if (post.tags) {
          if (typeof post.tags === 'string') {
            try {
              parsedTags = JSON.parse(post.tags)
            } catch {
              parsedTags = []
            }
          } else if (Array.isArray(post.tags)) {
            parsedTags = post.tags
          }
        }

        return {
          ...post,
          tags: parsedTags,
          // 如果没有匿名名称，根据ID生成一个
          anonymousName: post.anonymousName || generateAnonymousName(post.id),
          userVoteType: null,
          favorited: false
        }
      })
      total.value = res.data.total || 0

      // Fetch vote status for all posts (non-blocking)
      const postIds = posts.value.map(p => p.id)
      if (postIds.length > 0 && fingerprint.value) {
        // 这些是增强功能，失败不影响主要显示
        fetchVoteStatus(postIds).catch(() => {})
        fetchFavoriteStatus(postIds).catch(() => {})
      }
    }
  } catch (error) {
    console.error('Failed to fetch posts:', error)
    ElMessage.error('加载失败')
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/**
 * Fetch vote status for posts
 * 后端返回格式: { postId: voteType } 其中 voteType: 1=赞同 2=反对
 */
const fetchVoteStatus = async (postIds: number[]) => {
  try {
    const res = await treeHoleAPI.getVoteStatus(postIds, fingerprint.value)
    if (res.code === 200 && res.data) {
      // 转换函数：1='up', 2='down'
      const convertVoteType = (v: number | string | null): 'up' | 'down' | null => {
        if (v === 1 || v === 'up') return 'up'
        if (v === 2 || v === 'down') return 'down'
        return null
      }

      // 兼容数组和对象两种返回格式
      if (Array.isArray(res.data)) {
        res.data.forEach((status: { postId: number; voteType: number | string | null }) => {
          const post = posts.value.find(p => p.id === status.postId)
          if (post) {
            post.userVoteType = convertVoteType(status.voteType)
          }
        })
      } else if (typeof res.data === 'object') {
        // 对象格式: { postId: voteType }
        Object.entries(res.data).forEach(([id, voteType]) => {
          const post = posts.value.find(p => p.id === Number(id))
          if (post) {
            post.userVoteType = convertVoteType(voteType as number | string | null)
          }
        })
      }
    }
  } catch (error) {
    console.error('Failed to fetch vote status:', error)
  }
}

/**
 * Fetch favorite status for posts
 */
const fetchFavoriteStatus = async (postIds: number[]) => {
  if (!userStore.isLoggedIn()) return

  try {
    const res = await treeHoleAPI.checkFavorited(postIds)
    if (res.code === 200 && res.data) {
      // 兼容数组和对象两种返回格式
      if (Array.isArray(res.data)) {
        res.data.forEach((item: { postId: number; favorited: boolean }) => {
          const post = posts.value.find(p => p.id === item.postId)
          if (post) {
            post.favorited = item.favorited
          }
        })
      } else if (typeof res.data === 'object') {
        Object.entries(res.data).forEach(([id, favorited]) => {
          const post = posts.value.find(p => p.id === Number(id))
          if (post) {
            post.favorited = favorited as boolean
          }
        })
      }
    }
  } catch (error) {
    console.error('Failed to fetch favorite status:', error)
  }
}

/**
 * Handle search
 */
const handleSearch = () => {
  queryParams.page = 1
  fetchPosts()
}

/**
 * Handle sort change
 */
const handleSortChange = (sort: 'latest' | 'hot' | 'controversial') => {
  queryParams.sortBy = sort
  queryParams.page = 1
  fetchPosts()
}

/**
 * Handle page change
 */
const handlePageChange = (page: number) => {
  queryParams.page = page
  fetchPosts()
}

/**
 * Publish a new post
 */
const handlePublish = async () => {
  if (!publishForm.content.trim()) {
    ElMessage.warning('请输入内容')
    return
  }

  publishing.value = true
  try {
    const data: PublishTreeHoleData = {
      content: publishForm.content.trim(),
      tags: publishForm.selectedTags.length > 0 ? publishForm.selectedTags : undefined
    }

    const res = await treeHoleAPI.publishPost(data)
    if (res.code === 200) {
      ElMessage.success(res.data || '发布成功')
      showPublishDialog.value = false
      publishForm.content = ''
      publishForm.selectedTags = []
      // 刷新分类统计
      fetchCategories()
      // 发布后回到第一页并按时间排序，显示最新帖子
      queryParams.page = 1
      queryParams.sortBy = 'latest'
      fetchPosts()
    }
  } catch (error) {
    console.error('Failed to publish:', error)
    ElMessage.error('发布失败')
  } finally {
    publishing.value = false
  }
}

/**
 * Handle vote
 */
const handleVote = async (postId: number, voteType: 'up' | 'down') => {
  if (!fingerprint.value) {
    ElMessage.warning('请稍候')
    return
  }

  try {
    const res = await treeHoleAPI.voteWithRecord(postId, voteType, fingerprint.value)
    if (res.code === 200 && res.data) {
      const post = posts.value.find(p => p.id === postId)
      if (post) {
        // 更新投票数 - 使用后端返回的字段名
        post.upvoteCount = res.data.upvoteCount ?? res.data.upvotes ?? post.upvoteCount
        post.downvoteCount = res.data.downvoteCount ?? res.data.downvotes ?? post.downvoteCount

        // 根据返回的 result 判断投票状态
        if (res.data.result === 'cancelled') {
          post.userVoteType = null
        } else {
          post.userVoteType = voteType
        }
      }
      ElMessage.success(res.data.message || '操作成功')
    }
  } catch (error) {
    console.error('Failed to vote:', error)
    ElMessage.error('操作失败')
  }
}

/**
 * Handle favorite
 */
const handleFavorite = async (postId: number) => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }

  const post = posts.value.find(p => p.id === postId)
  if (!post) return

  try {
    if (post.favorited) {
      await treeHoleAPI.removeFavorite(postId)
      post.favorited = false
      post.favoriteCount = Math.max(0, post.favoriteCount - 1)
      ElMessage.success('已取消收藏')
    } else {
      await treeHoleAPI.addFavorite(postId)
      post.favorited = true
      post.favoriteCount = post.favoriteCount + 1
      ElMessage.success('已收藏')
    }
  } catch (error) {
    console.error('Failed to toggle favorite:', error)
    ElMessage.error('操作失败')
  }
}

/**
 * Toggle comments section
 */
const toggleComments = async (postId: number) => {
  if (expandedPosts.value.has(postId)) {
    expandedPosts.value.delete(postId)
  } else {
    expandedPosts.value.add(postId)
    if (!commentsMap[postId]) {
      await loadComments(postId)
    }
  }
}

/**
 * Load comments for a post
 */
const loadComments = async (postId: number) => {
  loadingComments[postId] = true
  try {
    const res = await treeHoleAPI.getComments(postId)
    if (res.code === 200) {
      commentsMap[postId] = res.data || []
    }
  } catch (error) {
    console.error('Failed to load comments:', error)
    ElMessage.error('加载评论失败')
  } finally {
    loadingComments[postId] = false
  }
}

/**
 * Show reply input for a comment
 */
const showReplyInput = (postId: number, floor: number, name: string) => {
  const key = `${postId}-${floor}`
  replyInputs[key] = true
  replyToFloor[key] = floor
  replyToName[key] = name
}

/**
 * Cancel reply
 */
const cancelReply = (postId: number, floor: number) => {
  const key = `${postId}-${floor}`
  replyInputs[key] = false
  replyContents[key] = ''
  delete replyToFloor[key]
  delete replyToName[key]
}

/**
 * Submit a comment
 */
const submitComment = async (postId: number, replyFloor?: number) => {
  const key = replyFloor ? `${postId}-${replyFloor}` : `main-${postId}`
  const content = replyFloor ? replyContents[key] : commentInputs[postId]

  if (!content?.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  try {
    const data: AddTreeHoleCommentData = {
      content: content.trim(),
      fingerprint: fingerprint.value,
      replyToFloor: replyFloor
    }

    const res = await treeHoleAPI.addComment(postId, data)
    if (res.code === 200) {
      ElMessage.success('评论成功')

      // Clear input
      if (replyFloor) {
        cancelReply(postId, replyFloor)
      } else {
        commentInputs[postId] = ''
      }

      // Reload comments
      await loadComments(postId)

      // Update comment count
      const post = posts.value.find(p => p.id === postId)
      if (post) {
        post.commentCount++
      }
    }
  } catch (error) {
    console.error('Failed to submit comment:', error)
    ElMessage.error('评论失败')
  }
}

/**
 * Format time
 */
const formatTime = (dateStr: string): string => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)} 天前`
  return dateStr.replace('T', ' ').substring(0, 16)
}
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">匿名树洞</div>
      <div class="info">
        <span><el-icon><ChatDotRound /></el-icon> {{ stats.postCount }} 条树洞</span>
        <span><el-icon><Clock /></el-icon> 今日 {{ stats.todayCount }} 条</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="treehole-main">
    <!-- 分类标签筛选 - 参考知识库样式 -->
    <div class="category-tags">
      <div class="tags-header">
        <div class="tags-title">
          <iconpark-icon name="tag-one" />
          <span>标签筛选</span>
        </div>
        <div class="header-right">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索树洞..."
            style="width: 180px"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="showPublishDialog = true" class="publish-btn">
            发布树洞
          </el-button>
        </div>
      </div>
      <div class="tags-wrapper">
        <span
          v-for="(cat, index) in categories"
          :key="cat.value"
          class="tag-item"
          :class="{ active: currentTag === cat.value }"
          :style="index > 0 ? {
            '--tag-color': getTagColor(index - 1).color,
            '--tag-bg': getTagColor(index - 1).bg
          } : {}"
          @click="handleTagChange(cat.value)"
        >
          {{ cat.label }}
          <span class="tag-count">{{ cat.count }}</span>
        </span>
      </div>
    </div>

    <!-- 树洞列表 -->
    <div class="post-list" v-loading="loading">
      <template v-if="posts.length > 0">
        <div
          v-for="post in posts"
          :key="post.id"
          class="post-card"
        >
          <!-- 帖子头部 -->
          <div class="post-header">
            <div class="user-info">
              <el-avatar :size="40" class="avatar">
                {{ post.anonymousName?.charAt(0) || '匿' }}
              </el-avatar>
              <div class="info">
                <span class="name">{{ post.anonymousName }}</span>
                <span class="time">{{ formatTime(post.createdAt) }}</span>
              </div>
            </div>
            <div class="header-tags" v-if="post.tags && post.tags.length > 0">
              <span v-for="(tag, idx) in post.tags" :key="tag" class="tag" :style="getTagStyle(idx)">{{ tag }}</span>
            </div>
          </div>

          <!-- 帖子内容 -->
          <div class="post-content">{{ post.content }}</div>

          <!-- 帖子图片 -->
          <div v-if="post.images && post.images.length > 0" class="post-images">
            <el-image
              v-for="(img, idx) in post.images"
              :key="idx"
              :src="img"
              :preview-src-list="post.images"
              fit="cover"
              class="image-item"
            />
          </div>

          <!-- 操作栏 -->
          <div class="post-actions">
            <span
              :class="{ active: post.userVoteType === 'up' }"
              @click="handleVote(post.id, 'up')"
            >
              <el-icon><Pointer /></el-icon> {{ post.upvoteCount ?? post.upvotes ?? 0 }}
            </span>
            <span
              :class="{ active: post.userVoteType === 'down', down: true }"
              @click="handleVote(post.id, 'down')"
            >
              <el-icon><SortDown /></el-icon> {{ post.downvoteCount ?? post.downvotes ?? 0 }}
            </span>
            <span @click="toggleComments(post.id)">
              <el-icon><ChatDotRound /></el-icon> {{ post.commentCount }}
            </span>
            <span
              :class="{ active: post.favorited }"
              @click="handleFavorite(post.id)"
            >
              <el-icon><component :is="post.favorited ? StarFilled : Star" /></el-icon>
              {{ post.favorited ? '已收藏' : '收藏' }}
            </span>
          </div>

          <!-- 评论区域 -->
          <div v-if="expandedPosts.has(post.id)" class="comments-section">
            <div v-loading="loadingComments[post.id]" class="comments-list">
              <template v-if="commentsMap[post.id] && commentsMap[post.id].length > 0">
                <div
                  v-for="comment in commentsMap[post.id]"
                  :key="comment.id"
                  class="comment-item"
                  :class="{ 'is-reply': comment.replyToFloor }"
                >
                  <div class="comment-header">
                    <span class="floor">#{{ comment.floor }}</span>
                    <span class="name">{{ comment.anonymousName }}</span>
                    <span v-if="comment.replyToFloor" class="reply-to">
                      回复 #{{ comment.replyToFloor }} {{ comment.replyToName }}
                    </span>
                    <span class="time">{{ formatTime(comment.createdAt) }}</span>
                  </div>
                  <div class="comment-content">{{ comment.content }}</div>
                  <div class="comment-actions">
                    <span
                      class="reply-btn"
                      @click="showReplyInput(post.id, comment.floor, comment.anonymousName)"
                    >
                      <el-icon><ChatLineRound /></el-icon> 回复
                    </span>
                  </div>

                  <!-- 回复输入框 -->
                  <div v-if="replyInputs[`${post.id}-${comment.floor}`]" class="reply-input">
                    <div class="reply-hint">
                      回复 #{{ comment.floor }} @{{ replyToName[`${post.id}-${comment.floor}`] }}
                      <el-icon class="close-icon" @click="cancelReply(post.id, comment.floor)"><Close /></el-icon>
                    </div>
                    <el-input
                      v-model="replyContents[`${post.id}-${comment.floor}`]"
                      type="textarea"
                      :rows="2"
                      placeholder="写下你的回复..."
                    />
                    <div class="reply-actions">
                      <el-button size="small" @click="cancelReply(post.id, comment.floor)">取消</el-button>
                      <el-button
                        type="primary"
                        size="small"
                        @click="submitComment(post.id, comment.floor)"
                      >
                        发送
                      </el-button>
                    </div>
                  </div>
                </div>
              </template>
              <el-empty v-else description="暂无评论，来抢沙发吧~" :image-size="80" />
            </div>

            <!-- 主评论输入框 -->
            <div class="main-comment">
              <el-input
                v-model="commentInputs[post.id]"
                placeholder="写下你的评论..."
                @keyup.enter="submitComment(post.id)"
              >
                <template #append>
                  <el-button type="primary" @click="submitComment(post.id)">发送</el-button>
                </template>
              </el-input>
            </div>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && posts.length === 0" description="暂无树洞，来发布第一条吧~" />
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper" v-if="total > queryParams.size">
      <el-pagination
        v-model:current-page="queryParams.page"
        :page-size="queryParams.size"
        :total="total"
        layout="prev, pager, next"
        @current-change="handlePageChange"
      />
    </div>
  </div>

  <!-- 发布弹窗 -->
  <el-dialog
    v-model="showPublishDialog"
    title="发布树洞"
    width="550px"
    :close-on-click-modal="false"
  >
    <div class="publish-form">
      <el-input
        v-model="publishForm.content"
        type="textarea"
        :rows="6"
        placeholder="在这里倾诉你的心声，完全匿名，没人知道你是谁..."
        maxlength="1000"
        show-word-limit
      />
      <!-- 标签选择 -->
      <div class="tags-select" style="margin-top: 15px">
        <span class="label"><el-icon><CollectionTag /></el-icon> 添加标签：</span>
        <el-select
          v-model="publishForm.selectedTags"
          multiple
          filterable
          allow-create
          default-first-option
          placeholder="选择或输入标签"
          style="flex: 1"
        >
          <el-option
            v-for="tag in existingTags"
            :key="tag"
            :label="tag"
            :value="tag"
          />
        </el-select>
      </div>
    </div>
    <template #footer>
      <el-button @click="showPublishDialog = false">取消</el-button>
      <el-button type="primary" :loading="publishing" @click="handlePublish">
        发布
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.35);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 12px;
    font-weight: 400;

    span {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      margin: 0 10px;
      color: #fff;

      .el-icon {
        padding: 4px;
        border-radius: 50%;
        color: #fff;
        font-size: 14px;
      }

      &:nth-child(1) .el-icon {
        background-color: #539dfd;
      }

      &:nth-child(2) .el-icon {
        background-color: #22c55e;
      }
    }
  }
}

// 主体内容
.treehole-main {
  width: 850px;
  margin: 0 auto;
  margin-bottom: 15px;
  padding: 20px 0;
}

// 分类标签筛选 - 参考知识库样式
.category-tags {
  margin-bottom: 20px;
  padding: 20px;
  background: #fff;
  border-radius: $round;
  box-shadow: $boxShadow;

  .tags-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 15px;
    padding-bottom: 15px;
    border-bottom: 1px dashed $borderColor;

    .tags-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 600;
      color: $textColor;

      iconpark-icon {
        color: $color;
        font-size: 18px;
      }
    }

    .header-right {
      display: flex;
      align-items: center;
      gap: 12px;

      :deep(.el-input__wrapper) {
        border-radius: 20px;
      }

      .publish-btn {
        border-radius: 20px;
      }
    }
  }

  .tags-wrapper {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }

  .tag-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 6px 14px;
    font-size: 13px;
    border-radius: 20px;
    cursor: pointer;
    transition: all $move;
    color: var(--tag-color, #666);
    background: var(--tag-bg, #f5f5f5);

    .tag-count {
      font-size: 11px;
      padding: 1px 6px;
      background: rgba(0, 0, 0, 0.08);
      border-radius: 10px;
      color: inherit;
      opacity: 0.8;
    }

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    }

    &:first-child {
      color: #666;
      background: #f5f5f5;

      &.active {
        color: #fff;
        background: $color;

        .tag-count {
          background: rgba(255, 255, 255, 0.3);
        }
      }
    }

    &.active {
      color: #fff !important;
      background: var(--tag-color, $color) !important;

      .tag-count {
        background: rgba(255, 255, 255, 0.3);
      }
    }
  }
}

// 排序栏
.sort-bar {
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px dashed $borderColor;

  .sort-tabs {
    display: flex;
    gap: 8px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      padding: 8px 16px;
      font-size: 14px;
      color: #666;
      background: #f5f5f5;
      border-radius: 20px;
      cursor: pointer;
      transition: all $move;

      &:hover {
        color: $color;
        background: rgba(83, 157, 253, 0.1);
      }

      &.active {
        color: #fff;
        background: $color;
      }

      .el-icon {
        font-size: 14px;
      }
    }
  }
}

// 帖子列表
.post-list {
  min-height: 300px;
}

// 帖子卡片
.post-card {
  background: #fff;
  border-radius: $round;
  padding: 20px 25px;
  margin-bottom: 15px;
  border: 1px solid $borderColor;
  transition: all $move;

  &:hover {
    border-color: $color;
    box-shadow: 0 4px 15px rgba(83, 157, 253, 0.12);
  }

  .post-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 15px;

    .user-info {
      display: flex;
      align-items: center;
      gap: 12px;

      .avatar {
        background: linear-gradient(135deg, $color, #6366f1);
        color: #fff;
        font-weight: 600;
      }

      .info {
        display: flex;
        flex-direction: column;
        gap: 4px;

        .name {
          font-weight: 600;
          color: $textColor;
          font-size: 15px;
        }

        .time {
          font-size: 12px;
          color: #999;
        }
      }
    }

    .header-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;

      .tag {
        padding: 3px 10px;
        font-size: 12px;
        border-radius: 10px;
        font-weight: 500;
      }
    }
  }

  .post-content {
    color: $textColor;
    line-height: 1.8;
    font-size: 15px;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .post-images {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    margin-top: 15px;

    .image-item {
      width: 120px;
      height: 120px;
      border-radius: 8px;
      cursor: pointer;
      object-fit: cover;
    }
  }

  .post-actions {
    display: flex;
    gap: 20px;
    margin-top: 18px;
    padding-top: 15px;
    border-top: 1px dashed $borderColor;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 6px 14px;
      font-size: 13px;
      color: #666;
      border-radius: 20px;
      cursor: pointer;
      transition: all $move;

      &:hover {
        color: $color;
        background: rgba(83, 157, 253, 0.08);
      }

      &.active {
        color: $color;
        background: rgba(83, 157, 253, 0.12);
        font-weight: 500;
      }

      &.down.active {
        color: #e74c3c;
        background: rgba(231, 76, 60, 0.1);
      }

      .el-icon {
        font-size: 16px;
      }
    }
  }

  // 评论区域
  .comments-section {
    margin-top: 20px;
    padding-top: 20px;
    border-top: 1px solid $borderColor;

    .comments-list {
      margin-bottom: 15px;
    }

    .comment-item {
      padding: 15px;
      margin-bottom: 10px;
      background: #f9f9f9;
      border-radius: 10px;
      transition: all $move;

      &:hover {
        background: #f5f5f5;
      }

      &.is-reply {
        margin-left: 30px;
        border-left: 3px solid $color;
        background: rgba(83, 157, 253, 0.03);
      }

      .comment-header {
        display: flex;
        align-items: center;
        gap: 10px;
        flex-wrap: wrap;
        margin-bottom: 8px;

        .floor {
          font-size: 12px;
          font-weight: 600;
          color: $color;
          background: rgba(83, 157, 253, 0.1);
          padding: 2px 8px;
          border-radius: 10px;
        }

        .name {
          font-weight: 600;
          color: $textColor;
          font-size: 14px;
        }

        .reply-to {
          font-size: 12px;
          color: #999;
        }

        .time {
          font-size: 12px;
          color: #999;
          margin-left: auto;
        }
      }

      .comment-content {
        color: $textColor;
        line-height: 1.7;
        font-size: 14px;
        white-space: pre-wrap;
      }

      .comment-actions {
        margin-top: 10px;

        .reply-btn {
          display: inline-flex;
          align-items: center;
          gap: 5px;
          font-size: 12px;
          color: #999;
          cursor: pointer;
          padding: 4px 10px;
          border-radius: 12px;
          transition: all $move;

          &:hover {
            color: $color;
            background: rgba(83, 157, 253, 0.08);
          }
        }
      }

      .reply-input {
        margin-top: 12px;
        padding: 12px;
        background: #fff;
        border-radius: 8px;
        border: 1px solid $borderColor;

        .reply-hint {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 13px;
          color: $color;
          margin-bottom: 10px;
          font-weight: 500;

          .close-icon {
            cursor: pointer;
            padding: 4px;
            border-radius: 4px;
            transition: all $move;

            &:hover {
              color: #e74c3c;
              background: rgba(231, 76, 60, 0.1);
            }
          }
        }

        .reply-actions {
          display: flex;
          justify-content: flex-end;
          gap: 10px;
          margin-top: 10px;
        }
      }
    }

    .main-comment {
      :deep(.el-input-group__append) {
        background: $color;
        border-color: $color;

        .el-button {
          color: #fff;
        }
      }
    }
  }
}

// 分页
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;

  :deep(.el-pagination) {
    .el-pager li,
    .btn-prev,
    .btn-next {
      border-radius: 8px;
      font-weight: 500;
      transition: all $move;
      margin: 0 3px;

      &:hover {
        color: $color;
      }

      &.is-active {
        background: $color;
        color: #fff;
      }
    }
  }
}

// 发布弹窗
.publish-form {
  .tags-select {
    display: flex;
    align-items: center;
    gap: 12px;

    .label {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      color: #666;
      white-space: nowrap;

      .el-icon {
        color: $color;
      }
    }

    :deep(.el-select) {
      .el-input__wrapper {
        border-radius: 10px;
      }
    }

    :deep(.el-tag) {
      border-radius: 10px;
    }
  }

  :deep(.el-textarea__inner) {
    border-radius: 10px;
    resize: none;
  }

  :deep(.el-input__wrapper) {
    border-radius: 10px;
  }
}

// 响应式
@media (max-width: 900px) {
  .banner-box {
    .title {
      font-size: 32px;
      margin-bottom: 30px;
    }

    .info {
      flex-wrap: wrap;
      justify-content: center;
      gap: 8px;

      span {
        margin: 0 8px;
        font-size: 12px;
      }
    }
  }

  .treehole-main {
    width: 100%;
    padding: 20px 16px 80px;
  }

  .category-tags {
    padding: 15px;

    .tags-header {
      flex-direction: column;
      align-items: flex-start;
      gap: 12px;

      .header-right {
        width: 100%;

        .el-input {
          flex: 1;
        }
      }
    }

    .tags-wrapper {
      gap: 8px;
    }

    .tag-item {
      padding: 6px 12px;
      font-size: 12px;
    }
  }

  .sort-bar {
    .sort-tabs {
      flex-wrap: wrap;
      gap: 6px;

      span {
        padding: 6px 12px;
        font-size: 13px;
      }
    }
  }

  .post-card {
    padding: 15px;
    border-radius: 14px;

    .post-header {
      flex-direction: column;
      gap: 12px;

      .header-tags {
        align-self: flex-start;
      }
    }

    .post-content {
      font-size: 14px;
    }

    .post-actions {
      flex-wrap: wrap;
      gap: 10px;

      span {
        padding: 5px 12px;
        font-size: 12px;
      }
    }

    .comments-section .comment-item.is-reply {
      margin-left: 15px;
    }
  }

  .publish-form {
    .tags-select {
      flex-direction: column;
      align-items: flex-start;
      gap: 8px;
    }
  }
}

@media (max-width: 600px) {
  .banner-box {
    .title {
      font-size: 28px;
      margin-bottom: 24px;
    }

    .info span {
      font-size: 11px;
      margin: 0 6px;

      .el-icon {
        padding: 5px;
        font-size: 12px;
      }
    }
  }

  .treehole-main {
    padding: 16px 12px 80px;
  }

  .category-tags {
    padding: 12px;
    border-radius: 12px;

    .tags-header {
      margin-bottom: 12px;
      padding-bottom: 12px;

      .tags-title {
        font-size: 14px;

        iconpark-icon {
          font-size: 16px;
        }
      }
    }

    .tag-item {
      padding: 5px 10px;
      font-size: 11px;

      .tag-count {
        font-size: 10px;
      }
    }
  }

  .sort-bar {
    padding: 12px 14px;
    margin-bottom: 16px;

    .sort-tabs span {
      padding: 5px 10px;
      font-size: 12px;
    }
  }

  .post-card {
    padding: 14px;
    margin-bottom: 12px;
    border-radius: 12px;

    .post-header {
      gap: 10px;

      .anonymous-info {
        .anonymous-name {
          font-size: 13px;
        }

        .post-time {
          font-size: 11px;
        }
      }

      .header-tags .tag {
        padding: 2px 8px;
        font-size: 10px;
      }
    }

    .post-content {
      font-size: 13px;
      line-height: 1.7;
      margin-bottom: 12px;
    }

    .post-actions {
      gap: 8px;

      span {
        padding: 4px 10px;
        font-size: 11px;
        border-radius: 14px;

        .el-icon {
          font-size: 13px;
        }
      }
    }

    .comments-section {
      margin-top: 14px;
      padding-top: 14px;

      .comment-item {
        padding: 10px 12px;
        margin-bottom: 8px;

        .comment-header {
          margin-bottom: 6px;

          .commenter-name {
            font-size: 12px;
          }

          .comment-time {
            font-size: 10px;
          }
        }

        .comment-content {
          font-size: 12px;
        }

        &.is-reply {
          margin-left: 12px;
        }
      }

      .comment-input-box {
        margin-top: 10px;

        :deep(.el-input) {
          font-size: 13px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .banner-box .title {
    font-size: 24px;
  }

  .treehole-main {
    padding: 12px 10px 80px;
  }

  .post-card {
    padding: 12px;

    .post-header .anonymous-info .anonymous-name {
      font-size: 12px;
    }

    .post-content {
      font-size: 12px;
    }

    .post-actions span {
      padding: 3px 8px;
      font-size: 10px;
    }

    .comments-section .comment-item {
      padding: 8px 10px;

      .comment-content {
        font-size: 11px;
      }
    }
  }
}

// 发布弹窗移动端适配
@media (max-width: 600px) {
  .publish-dialog {
    :deep(.el-dialog) {
      width: 95% !important;
      margin: 5vh auto !important;

      .el-dialog__header {
        padding: 16px;
      }

      .el-dialog__body {
        padding: 16px;
      }
    }
  }

  .publish-form {
    .content-area {
      font-size: 14px;

      :deep(.el-textarea__inner) {
        min-height: 150px !important;
      }
    }

    .tags-select {
      gap: 6px;

      .tag-option {
        padding: 5px 10px;
        font-size: 12px;
      }
    }

    .form-tips {
      font-size: 11px;
    }
  }
}
</style>

<template>
  <div class="profile-page">
    <!-- Hero Banner -->
    <Swiper :src="heroImage" :Ripple="true">
      <div class="banner-box">
        <div class="title">个人名片</div>
        <div class="info">
          <span><el-icon><User /></el-icon> {{ user.nickname || user.username || '加载中...' }}</span>
          <span v-if="user.groupName"><el-icon><OfficeBuilding /></el-icon> {{ user.groupName }}</span>
        </div>
        <p class="subtitle">探索学术之路，记录成长足迹</p>
      </div>
    </Swiper>

    <div class="user-profile">
    <!-- User info card -->
    <div class="header">
      <div class="avatar-wrapper" v-if="isCurrentUser">
        <el-avatar :size="120" :src="user.avatar || defaultAvatar" />
        <el-upload
          class="avatar-uploader-overlay"
          :show-file-list="false"
          :before-upload="beforeAvatarUpload"
          action=""
          accept="image/*"
        >
          <div class="avatar-mask">
            <el-icon><Camera /></el-icon>
            <span>更换头像</span>
          </div>
        </el-upload>
      </div>
      <el-avatar v-else :size="120" :src="user.avatar || defaultAvatar" />
      <div class="info">
        <h1>{{ user.nickname || user.username }}</h1>
        <p class="meta">
          <span v-if="user.realName" class="real-name-tag">{{ user.realName }}</span>
          <span v-if="user.grade">{{ user.grade }}</span>
          <span v-if="user.groupName"> - {{ user.groupName }}</span>
          <span v-if="user.researchDirection"> - {{ user.researchDirection }}</span>
        </p>
        <p v-if="user.bio" class="bio">{{ user.bio }}</p>
        <div v-if="skills.length > 0" class="skills">
          <el-tag v-for="skill in skills" :key="skill" type="info">{{ skill }}</el-tag>
        </div>
        <div v-if="user.entryDate" class="dates">
          <span>入学时间: {{ formatDate(user.entryDate) }}</span>
          <span v-if="user.graduationDate">预计毕业: {{ formatDate(user.graduationDate) }}</span>
        </div>
      </div>
      <div class="actions">
        <el-button type="success" plain @click="goToHomepage">
          查看完整主页
        </el-button>
        <el-button v-if="isCurrentUser" type="primary" @click="showEditDialog = true">
          编辑资料
        </el-button>
      </div>
    </div>

    <div class="content">
      <el-tabs v-model="activeTab">
        <!-- 成长时间线 -->
        <el-tab-pane label="时间线" name="timeline">
          <div class="timeline-header">
            <h3>成长时间线</h3>
            <el-button v-if="isCurrentUser" type="primary" size="small" @click="showTimelineDialog = true">
              添加记录
            </el-button>
          </div>

          <el-empty v-if="timeline.length === 0" description="暂无时间线记录" />

          <el-timeline v-else>
            <el-timeline-item
              v-for="item in timeline"
              :key="item.id"
              :timestamp="formatDate(item.eventDate)"
              placement="top"
            >
              <el-card>
                <div class="timeline-item-header">
                  <h4>{{ item.title }}</h4>
                  <div v-if="isCurrentUser" class="timeline-actions">
                    <el-button type="primary" text size="small" @click="editTimeline(item)">编辑</el-button>
                    <el-button type="danger" text size="small" @click="deleteTimeline(item.id)">删除</el-button>
                  </div>
                </div>
                <p v-if="item.description">{{ item.description }}</p>
              </el-card>
            </el-timeline-item>
          </el-timeline>
        </el-tab-pane>

        <!-- 语录 -->
        <el-tab-pane label="语录" name="quotes">
          <div class="quotes-header">
            <h3>经典语录</h3>
            <el-button type="primary" size="small" @click="showQuoteDialog = true">
              添加语录
            </el-button>
          </div>

          <el-empty v-if="quotes.length === 0" description="暂无语录，快来添加吧！" />

          <div v-else class="quotes">
            <div v-for="quote in quotes" :key="quote.id" class="quote-item">
              <p class="quote-content">{{ quote.content }}</p>
              <div class="quote-meta">
                <span class="quote-date">{{ formatDateTime(quote.createdAt) }}</span>
                <span v-if="quote.isAnonymous" class="anonymous-badge">匿名</span>
              </div>

              <!-- Comment button -->
              <div class="quote-actions">
                <span class="comment-toggle" @click="toggleQuoteComments(quote.id)">
                  <el-icon><ChatDotRound /></el-icon>
                  {{ getQuoteCommentCount(quote.id) }} 条评论
                </span>
              </div>

              <!-- Comments section -->
              <div v-if="expandedQuoteComments.has(quote.id)" class="quote-comments-section">
                <div v-loading="quoteCommentLoading" class="comments-list">
                  <div
                    v-for="comment in getQuoteComments(quote.id)"
                    :key="comment.id"
                    class="comment-item"
                  >
                    <div class="comment-header">
                      <el-avatar :size="32" :src="comment.avatar" :style="!comment.avatar ? 'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);' : ''">
                        {{ !comment.avatar ? 'A' : '' }}
                      </el-avatar>
                      <span class="comment-user">{{ comment.nickname || comment.username }}</span>
                      <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                    </div>
                    <div class="comment-content">{{ comment.content }}</div>
                    <div class="comment-actions">
                      <span
                        class="reply-btn"
                        @click="toggleQuoteReplyInput(quote.id, comment.id)"
                      >
                        <el-icon><ChatDotRound /></el-icon>
                        回复
                      </span>
                      <el-icon
                        v-if="canDeleteQuoteComment(comment)"
                        class="delete-icon"
                        @click="handleDeleteQuoteComment(comment.id, quote.id)"
                      >
                        <Delete />
                      </el-icon>
                    </div>

                    <!-- Reply input -->
                    <div
                      v-if="showQuoteReplyInput[`${quote.id}-${comment.id}`]"
                      class="reply-input"
                    >
                      <el-input
                        v-model="quoteReplyInputs[`${quote.id}-${comment.id}`]"
                        :placeholder="`回复 ${comment.nickname || comment.username}...`"
                        @keyup.enter="handleAddQuoteReply(quote.id, comment.id, comment.userId)"
                      >
                        <template #append>
                          <el-button @click="handleAddQuoteReply(quote.id, comment.id, comment.userId)">发送</el-button>
                        </template>
                      </el-input>
                      <div class="reply-anonymous-option">
                        <el-checkbox v-model="quoteReplyAnonymousInputs[`${quote.id}-${comment.id}`]">
                          匿名回复
                        </el-checkbox>
                      </div>
                    </div>

                    <!-- Replies list -->
                    <div v-if="comment.replyComments && comment.replyComments.length > 0" class="replies-list">
                      <div
                        v-for="reply in comment.replyComments"
                        :key="reply.id"
                        class="reply-item"
                      >
                        <div class="reply-header">
                          <el-avatar :size="24" :src="reply.avatar" :style="!reply.avatar ? 'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);' : ''">
                            {{ !reply.avatar ? 'A' : '' }}
                          </el-avatar>
                          <span class="reply-user">
                            {{ reply.realName || reply.username }}
                            <span v-if="reply.replyToUsername" class="reply-to">
                              回复了 {{ reply.replyToUsername }}
                            </span>
                          </span>
                          <span class="reply-time">{{ formatTime(reply.createdAt) }}</span>
                        </div>
                        <div class="reply-content">{{ reply.content }}</div>
                        <div class="reply-actions">
                          <span
                            class="reply-btn"
                            @click="toggleQuoteReplyInput(quote.id, reply.id)"
                          >
                            <el-icon><ChatDotRound /></el-icon>
                            回复
                          </span>
                          <el-icon
                            v-if="canDeleteQuoteComment(reply)"
                            class="delete-icon"
                            @click="handleDeleteQuoteComment(reply.id, quote.id)"
                          >
                            <Delete />
                          </el-icon>
                        </div>

                        <!-- Reply to reply input -->
                        <div
                          v-if="showQuoteReplyInput[`${quote.id}-${reply.id}`]"
                          class="reply-input"
                        >
                          <el-input
                            v-model="quoteReplyInputs[`${quote.id}-${reply.id}`]"
                            :placeholder="`回复 ${reply.realName || reply.username}...`"
                            @keyup.enter="handleAddQuoteReply(quote.id, reply.id, reply.userId)"
                          >
                            <template #append>
                              <el-button @click="handleAddQuoteReply(quote.id, reply.id, reply.userId)">发送</el-button>
                            </template>
                          </el-input>
                          <div class="reply-anonymous-option">
                            <el-checkbox v-model="quoteReplyAnonymousInputs[`${quote.id}-${reply.id}`]">
                              匿名回复
                            </el-checkbox>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>

                <!-- 评论输入框 -->
                <div class="comment-input">
                  <el-input
                    v-model="quoteCommentInputs[quote.id]"
                    placeholder="写下你的评论..."
                    @keyup.enter="handleAddQuoteComment(quote.id)"
                  >
                    <template #append>
                      <el-button @click="handleAddQuoteComment(quote.id)">发送</el-button>
                    </template>
                  </el-input>
                  <div class="comment-anonymous-option">
                    <el-checkbox v-model="quoteAnonymousInputs[quote.id]">
                      匿名评论
                    </el-checkbox>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <!-- 论文成果 -->
        <el-tab-pane label="论文成果" name="publications">
          <div v-if="loading.publications" v-loading="loading.publications" class="loading-container"></div>
          <el-empty v-else-if="publications.length === 0" description="暂无论文成果" />
          <div v-else class="publications-list">
            <div
              v-for="pub in publications"
              :key="pub.id"
              class="publication-item"
            >
              <div class="publication-header">
                <h3 class="publication-title">{{ pub.title }}</h3>
                <div class="publication-badges">
                  <el-tag type="info" size="small">第{{ pub.authorOrder || 1 }}作者</el-tag>
                  <el-tag v-if="pub.isFirstAuthor" type="success" size="small">一作</el-tag>
                  <el-tag v-if="pub.isCorrespondingAuthor" type="warning" size="small">通讯作者</el-tag>
                </div>
              </div>

              <div class="publication-meta">
                <span v-if="pub.authors" class="authors">
                  {{ formatAuthors(pub.authors) }}
                </span>
                <span v-if="pub.venue" class="venue">{{ pub.venue }}</span>
                <span v-if="pub.publicationDate" class="date">{{ formatDate(pub.publicationDate) }}</span>
              </div>

              <el-collapse v-if="pub.abstractContent" class="publication-abstract">
                <el-collapse-item title="摘要" name="abstract">
                  <p>{{ pub.abstractContent }}</p>
                </el-collapse-item>
              </el-collapse>

              <div class="publication-actions">
                <a v-if="pub.doi" :href="`https://doi.org/${pub.doi}`" target="_blank" class="action-link">
                  DOI
                </a>
                <a v-if="pub.pdfUrl" :href="pub.pdfUrl" target="_blank" class="action-link">
                  PDF
                </a>
                <el-button
                  v-if="isCurrentUser"
                  type="danger"
                  size="small"
                  @click="handleCancelClaim(pub)"
                  :loading="canceling"
                >
                  取消认领
                </el-button>
              </div>
            </div>
          </div>
          <el-pagination
            v-if="publicationsTotal > 0"
            v-model:current-page="publicationsPageNum"
            :page-size="pageSize"
            :total="publicationsTotal"
            layout="prev, pager, next"
            @current-change="loadPublications"
            class="pagination"
          />
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 添加/编辑时间线对话框 -->
    <el-dialog
      v-model="showTimelineDialog"
      :title="editingTimeline ? '编辑时间线' : '添加时间线'"
      width="500px"
    >
      <el-form :model="timelineForm" label-width="100px">
        <el-form-item label="标题">
          <el-input v-model="timelineForm.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="timelineForm.eventDate"
            type="date"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="timelineForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showTimelineDialog = false">取消</el-button>
        <el-button type="primary" @click="saveTimeline" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 添加语录对话框 -->
    <el-dialog v-model="showQuoteDialog" title="添加语录" width="500px">
      <el-form :model="quoteForm" label-width="100px">
        <el-form-item label="内容">
          <el-input
            v-model="quoteForm.content"
            type="textarea"
            :rows="4"
            placeholder="记录一句难忘的话或瞬间..."
          />
        </el-form-item>
        <el-form-item label="匿名">
          <el-switch v-model="quoteForm.isAnonymous" />
          <span class="form-tip">匿名发布不会显示作者信息</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showQuoteDialog = false">取消</el-button>
        <el-button type="primary" @click="saveQuote" :loading="saving">发布</el-button>
      </template>
    </el-dialog>

    <!-- 编辑资料对话框 -->
    <el-dialog v-model="showEditDialog" title="编辑资料" width="600px">
      <el-form :model="editForm" label-width="120px">
        <el-form-item label="真实姓名">
          <el-input v-model="editForm.realName" />
        </el-form-item>
        <el-form-item label="年级">
          <el-input v-model="editForm.grade" placeholder="例如：2023级硕士" />
        </el-form-item>
        <el-form-item label="研究方向">
          <el-input v-model="editForm.researchDirection" placeholder="例如：自然语言处理" />
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="editForm.bio" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="技能标签">
          <el-input v-model="editForm.skills" placeholder="用逗号分隔，例如：Python, NLP, BERT" />
        </el-form-item>
        <el-form-item label="入学日期">
          <el-date-picker v-model="editForm.entryDate" type="date" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="毕业日期">
          <el-date-picker v-model="editForm.graduationDate" type="date" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="saveProfile" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type UploadRawFile } from 'element-plus'
import { Camera, Delete, ChatDotRound, User, OfficeBuilding } from '@element-plus/icons-vue'
import Swiper from '@/components/Swiper/index.vue'
import { useUserStore } from '@/stores/User'
import { spaceAPI } from '@/api/Space'
import { authAPI } from '@/api/Auth'
import { publicationAPI } from '@/api/Publication'
import type { UserProfile, UserQuote, QuoteComment, TimelineEvent } from '@/types/Space'
import type { Publication } from '@/types/Publication'
import { randomImage } from '@/utils/RandomImage'

interface ExtendedQuoteComment extends QuoteComment {
  avatar?: string
  nickname?: string
  username?: string
  userId?: number
  replyComments?: ExtendedQuoteComment[]
  replyToUsername?: string
  realName?: string
}

interface ExtendedPublication extends Publication {
  authorOrder?: number
  isFirstAuthor?: boolean
  isCorrespondingAuthor?: boolean
  venue?: string
  publicationDate?: string
  abstractContent?: string
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => parseInt(route.params.id as string))
const currentUserId = computed(() => userStore.userInfo?.id)
const isCurrentUser = computed(() => userId.value === currentUserId.value)

// Hero 背景图 - 使用随机图片
const heroImage = randomImage()

const user: Ref<Partial<UserProfile>> = ref({})
const skills: Ref<string[]> = ref([])
const timeline: Ref<TimelineEvent[]> = ref([])
const quotes: Ref<UserQuote[]> = ref([])
const publications: Ref<ExtendedPublication[]> = ref([])
const activeTab = ref('timeline')
const saving = ref(false)
const canceling = ref(false)

// Publication pagination
const publicationsPageNum = ref(1)
const publicationsTotal = ref(0)
const pageSize = 10

// Loading states
const loading = ref({
  timeline: false,
  quotes: false,
  publications: false
})

// Quote comments related
const quoteCommentsMap: Ref<Record<number, ExtendedQuoteComment[]>> = ref({})
const quoteCommentCountsMap: Ref<Record<number, number>> = ref({})
const expandedQuoteComments = ref(new Set<number>())
const quoteCommentInputs: Ref<Record<number, string>> = ref({})
const quoteReplyInputs: Ref<Record<string, string>> = ref({})
const showQuoteReplyInput: Ref<Record<string, boolean>> = ref({})
const quoteCommentLoading = ref(false)
const quoteAnonymousInputs: Ref<Record<number, boolean>> = ref({})
const quoteReplyAnonymousInputs: Ref<Record<string, boolean>> = ref({})

// Dialog controls
const showTimelineDialog = ref(false)
const showQuoteDialog = ref(false)
const showEditDialog = ref(false)

// Form data
const timelineForm = ref({
  title: '',
  eventDate: null as Date | null,
  description: ''
})

const quoteForm = ref({
  content: '',
  isAnonymous: false
})

const editForm = ref({
  realName: '',
  grade: '',
  researchDirection: '',
  bio: '',
  skills: '',
  entryDate: null as Date | null,
  graduationDate: null as Date | null
})

const editingTimeline: Ref<TimelineEvent | null> = ref(null)

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

// Format date
const formatDate = (dateStr: string | undefined | null): string => {
  if (!dateStr) return ''
  return String(dateStr).split('T')[0]
}

// Format datetime
const formatDateTime = (dateTimeStr: string | undefined): string => {
  if (!dateTimeStr) return ''
  return dateTimeStr.replace('T', ' ').substring(0, 16)
}

// Format authors list
const formatAuthors = (authorsStr: string | undefined): string => {
  if (!authorsStr) return 'Unknown authors'

  try {
    const authors = JSON.parse(authorsStr)
    if (Array.isArray(authors)) {
      const names = authors.map((a: { name?: string }) => a.name || a).filter(Boolean)
      if (names.length <= 3) {
        return names.join(', ')
      } else {
        return names.slice(0, 3).join(', ') + ' et al.'
      }
    }
  } catch {
    return authorsStr
  }

  return 'Unknown authors'
}

// Load user profile
const loadUserProfile = async (): Promise<void> => {
  try {
    const res = await spaceAPI.getUserProfile(userId.value)
    if (res.code === 200) {
      user.value = res.data
      // Parse skills
      if (res.data.researchInterests) {
        skills.value = res.data.researchInterests
      }
    }
  } catch {
    ElMessage.error('加载用户信息失败')
  }
}

// Load timeline
const loadTimeline = async (): Promise<void> => {
  try {
    const res = await spaceAPI.getUserTimeline(userId.value)
    if (res.code === 200) {
      timeline.value = res.data
    }
  } catch {
    ElMessage.error('加载时间线失败')
  }
}

// Load quotes
const loadQuotes = async (): Promise<void> => {
  try {
    const res = await spaceAPI.getUserQuotes(userId.value)
    if (res.code === 200) {
      quotes.value = res.data
    }
  } catch {
    ElMessage.error('加载语录失败')
  }
}

// Load publications
const loadPublications = async (): Promise<void> => {
  loading.value.publications = true
  try {
    const res = await publicationAPI.getUserPublications(userId.value, {
      pageNum: publicationsPageNum.value,
      pageSize: pageSize
    })
    if (res.code === 200) {
      publications.value = res.data.records || []
      publicationsTotal.value = res.data.total || 0
    }
  } catch {
    ElMessage.error('加载论文失败')
  } finally {
    loading.value.publications = false
  }
}

// Cancel publication claim
const handleCancelClaim = async (pub: ExtendedPublication): Promise<void> => {
  try {
    await ElMessageBox.confirm(
      '确定要取消认领吗？这将同时扣除相应的活跃度积分。',
      '取消认领确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    canceling.value = true
    try {
      const res = await publicationAPI.cancelClaim(pub.id, currentUserId.value!)
      if (res.code === 200) {
        ElMessage.success('取消认领成功')
        await loadPublications()
      } else {
        ElMessage.error(res.message || '取消认领失败')
      }
    } catch (error: unknown) {
      const err = error as { response?: { data?: { message?: string } } }
      ElMessage.error(err.response?.data?.message || '取消认领失败')
    } finally {
      canceling.value = false
    }
  } catch {
    // User cancelled
  }
}

// Save timeline
const saveTimeline = async (): Promise<void> => {
  if (!timelineForm.value.title) {
    ElMessage.warning('请输入标题')
    return
  }

  saving.value = true
  try {
    let eventDate: string | null = null
    if (timelineForm.value.eventDate) {
      const date = new Date(timelineForm.value.eventDate)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      eventDate = `${year}-${month}-${day}`
    }

    const data = {
      title: timelineForm.value.title,
      date: eventDate || '',
      description: timelineForm.value.description || '',
      type: 'other' as const
    }

    let res
    if (editingTimeline.value) {
      res = await spaceAPI.updateUserTimeline(userId.value, editingTimeline.value.id, data)
    } else {
      res = await spaceAPI.addUserTimeline(userId.value, data)
    }

    if (res.code === 200) {
      ElMessage.success(editingTimeline.value ? '更新成功' : '添加成功')
      showTimelineDialog.value = false
      timelineForm.value = { title: '', eventDate: null, description: '' }
      editingTimeline.value = null
      await loadTimeline()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error: unknown) {
    const err = error as { message?: string }
    ElMessage.error(err.message || '操作失败')
  } finally {
    saving.value = false
  }
}

// Edit timeline
const editTimeline = (item: TimelineEvent): void => {
  editingTimeline.value = item
  timelineForm.value = {
    title: item.title,
    eventDate: item.date ? new Date(item.date) : null,
    description: item.description || ''
  }
  showTimelineDialog.value = true
}

// Delete timeline
const deleteTimeline = async (id: number): Promise<void> => {
  try {
    await ElMessageBox.confirm('确定要删除这条记录吗？', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await spaceAPI.deleteUserTimeline(userId.value, id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      await loadTimeline()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// Generate anonymous token
const generateAnonymousToken = (): string => {
  return 'anon_' + Math.random().toString(36).substr(2, 9) + Date.now().toString(36)
}

// Save quote
const saveQuote = async (): Promise<void> => {
  if (!quoteForm.value.content) {
    ElMessage.warning('请输入内容')
    return
  }

  saving.value = true
  try {
    const anonymousToken = quoteForm.value.isAnonymous ? generateAnonymousToken() : undefined

    const data = {
      content: quoteForm.value.content,
      isAnonymous: quoteForm.value.isAnonymous,
      anonymousToken
    }

    const res = await spaceAPI.addUserQuote(userId.value, data)

    if (res.code === 200) {
      ElMessage.success('发布成功')
      showQuoteDialog.value = false
      quoteForm.value = { content: '', isAnonymous: false }
      await loadQuotes()
    }
  } catch {
    ElMessage.error('发布失败')
  } finally {
    saving.value = false
  }
}

// Save profile
const saveProfile = async (): Promise<void> => {
  saving.value = true
  try {
    const skillsArray = editForm.value.skills
      .split(',')
      .map(s => s.trim())
      .filter(s => s)

    const formatDateForAPI = (date: Date | null): string | null => {
      if (!date) return null
      const d = new Date(date)
      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }

    const data = {
      realName: editForm.value.realName,
      grade: editForm.value.grade,
      researchDirection: editForm.value.researchDirection,
      bio: editForm.value.bio,
      skills: JSON.stringify(skillsArray),
      entryDate: formatDateForAPI(editForm.value.entryDate),
      graduationDate: formatDateForAPI(editForm.value.graduationDate)
    }

    const res = await authAPI.updateUserInfo(data)
    if (res.code === 200) {
      ElMessage.success('保存成功')
      showEditDialog.value = false
      await loadUserProfile()
    }
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// Initialize edit form
const initEditForm = (): void => {
  editForm.value = {
    realName: (user.value as { realName?: string }).realName || '',
    grade: (user.value as { grade?: string }).grade || '',
    researchDirection: (user.value as { researchDirection?: string }).researchDirection || '',
    bio: user.value.bio || '',
    skills: Array.isArray(skills.value) ? skills.value.join(', ') : '',
    entryDate: (user.value as { entryDate?: string }).entryDate ? new Date((user.value as { entryDate?: string }).entryDate!) : null,
    graduationDate: (user.value as { graduationDate?: string }).graduationDate ? new Date((user.value as { graduationDate?: string }).graduationDate!) : null
  }
}

// Avatar upload validation
const beforeAvatarUpload = (file: UploadRawFile): boolean => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB！')
    return false
  }

  uploadAvatar(file)
  return false
}

// Upload avatar
const uploadAvatar = async (file: File): Promise<void> => {
  try {
    const res = await authAPI.uploadAvatar(file)
    if (res.code === 200) {
      const avatarUrl = res.data.url
      const updateRes = await authAPI.updateUserInfo({ avatar: avatarUrl })
      if (updateRes.code === 200) {
        user.value.avatar = avatarUrl
        ElMessage.success('头像更新成功')
        if (userStore.userInfo?.id === userId.value) {
          userStore.userInfo.avatar = avatarUrl
          localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
        }
      }
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch {
    ElMessage.error('上传失败')
  }
}

// Format time
const formatTime = (time: string | undefined): string => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = Math.floor((now.getTime() - date.getTime()) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)}分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}小时前`
  return date.toLocaleDateString()
}

// Get all quote comment counts
const fetchAllQuoteCommentCounts = async (): Promise<void> => {
  if (quotes.value.length === 0) return
  const quoteIds = quotes.value.map(q => q.id)
  try {
    const res = await spaceAPI.getQuoteCommentCounts(quoteIds)
    quoteCommentCountsMap.value = res.data || {}
  } catch (error) {
    console.error('Failed to get comment counts', error)
  }
}

// Toggle comments display
const toggleQuoteComments = async (quoteId: number): Promise<void> => {
  if (expandedQuoteComments.value.has(quoteId)) {
    expandedQuoteComments.value.delete(quoteId)
  } else {
    expandedQuoteComments.value.add(quoteId)
    await fetchQuoteComments(quoteId)
  }
}

// Fetch quote comments
const fetchQuoteComments = async (quoteId: number): Promise<void> => {
  quoteCommentLoading.value = true
  try {
    const res = await spaceAPI.getQuoteComments(quoteId)
    quoteCommentsMap.value[quoteId] = res.data as ExtendedQuoteComment[] || []
  } catch (error) {
    console.error('Failed to fetch comments:', error)
    ElMessage.error('获取评论失败')
  } finally {
    quoteCommentLoading.value = false
  }
}

// Get quote comments
const getQuoteComments = (quoteId: number): ExtendedQuoteComment[] => {
  return quoteCommentsMap.value[quoteId] || []
}

// Get quote comment count
const getQuoteCommentCount = (quoteId: number): number => {
  return quoteCommentCountsMap.value[quoteId] || 0
}

// Add quote comment
const handleAddQuoteComment = async (quoteId: number): Promise<void> => {
  const content = quoteCommentInputs.value[quoteId]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  try {
    const isAnonymous = quoteAnonymousInputs.value[quoteId] ? true : false
    const anonymousToken = isAnonymous ? generateAnonymousToken() : undefined

    await spaceAPI.addQuoteComment(userId.value, quoteId, {
      content: content.trim(),
      isAnonymous,
      anonymousToken
    })

    ElMessage.success('评论成功')
    quoteCommentInputs.value[quoteId] = ''
    await fetchQuoteComments(quoteId)
    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId]++
    }
  } catch {
    ElMessage.error('评论失败')
  }
}

// Toggle reply input
const toggleQuoteReplyInput = (quoteId: number, commentId: number): void => {
  const key = `${quoteId}-${commentId}`
  if (showQuoteReplyInput.value[key]) {
    showQuoteReplyInput.value[key] = false
    quoteReplyInputs.value[key] = ''
  } else {
    showQuoteReplyInput.value[key] = true
  }
}

// Add reply
const handleAddQuoteReply = async (quoteId: number, parentId: number, replyToUserId?: number): Promise<void> => {
  const key = `${quoteId}-${parentId}`
  const content = quoteReplyInputs.value[key]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  try {
    const isAnonymous = quoteReplyAnonymousInputs.value[key] ? true : false
    const anonymousToken = isAnonymous ? generateAnonymousToken() : undefined

    await spaceAPI.addQuoteComment(userId.value, quoteId, {
      content: content.trim(),
      isAnonymous,
      anonymousToken
    })

    ElMessage.success('回复成功')
    showQuoteReplyInput.value[key] = false
    quoteReplyInputs.value[key] = ''
    await fetchQuoteComments(quoteId)
    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId]++
    }
  } catch {
    ElMessage.error('回复失败')
  }
}

// Check if can delete comment
const canDeleteQuoteComment = (comment: ExtendedQuoteComment): boolean => {
  if (!comment.isAnonymous) {
    return comment.userId === currentUserId.value
  }
  return false
}

// Delete comment
const handleDeleteQuoteComment = async (commentId: number, quoteId: number): Promise<void> => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await spaceAPI.deleteQuoteComment(commentId)
    ElMessage.success('删除成功')

    await fetchQuoteComments(quoteId)

    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId]--
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// Navigate to homepage
const goToHomepage = (): void => {
  router.push({ name: 'UserHomepage', params: { id: userId.value } })
}

// Watch tab changes
watch(activeTab, (newTab) => {
  if (newTab === 'publications' && publications.value.length === 0) {
    loadPublications()
  }
})

onMounted(async () => {
  await Promise.all([
    loadUserProfile(),
    loadTimeline(),
    loadQuotes()
  ])
  initEditForm()
  await fetchAllQuoteCommentCounts()
})
</script>

<style scoped lang="scss">
/**
 * User Profile Card
 * Clean modern design matching platform style
 */

@import '@/styles/global.scss';

// 页面容器
.profile-page {
  position: relative;
  background: #f8fafc;
  min-height: 100vh;
}

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.45);

  .title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin-bottom: 20px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
    letter-spacing: 8px;
  }

  .info {
    display: flex;
    gap: 30px;
    font-size: 14px;
    margin-bottom: 20px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        background: $color;
        color: #fff;
        font-size: 16px;
      }
    }
  }

  .subtitle {
    color: rgba(255, 255, 255, 0.85);
    font-size: 16px;
    letter-spacing: 2px;
    margin: 0;
  }
}

// 主题变量
.user-profile {
  --profile-primary: #{$color};
  --profile-primary-soft: rgba(83, 157, 253, 0.12);
  --profile-ink: #333;
  --profile-paper: #fff;
  --profile-paper-soft: #fafbfc;
  --profile-shadow: #{$shadeColor};
  --profile-shadow-hover: 0 8px 24px rgba(83, 157, 253, 0.15);
  --profile-border: #{$borderColor};

  max-width: 960px;
  margin: 0 auto;
  padding: 32px 24px;
  min-height: calc(100vh - 500px);
}

.header {
  background: linear-gradient(135deg, var(--profile-paper) 0%, var(--profile-paper-soft) 100%);
  border-radius: 20px;
  padding: 40px;
  display: flex;
  align-items: flex-start;
  gap: 32px;
  border: 1px solid var(--profile-border);
  margin-bottom: 28px;
  position: relative;
  box-shadow: var(--profile-shadow);
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);

  // Decorative corner ornament
  &::before {
    content: '';
    position: absolute;
    top: 0;
    right: 0;
    width: 120px;
    height: 120px;
    background: linear-gradient(135deg, transparent 50%, var(--profile-primary-soft) 50%);
    opacity: 0.6;
  }

  &:hover {
    box-shadow: var(--profile-shadow-hover);
    transform: translateY(-2px);
  }

  > .avatar-wrapper,
  > .el-avatar {
    flex-shrink: 0;
    position: relative;
    z-index: 1;
  }

  .info {
    flex: 1;
    min-width: 0;
    position: relative;
    z-index: 1;

    h1 {
            font-size: 28px;
      font-weight: 600;
      margin: 0 0 14px 0;
      color: var(--profile-ink);
      line-height: 1.3;
      letter-spacing: 0.02em;
      position: relative;

      &::after {
        content: '';
        position: absolute;
        bottom: -6px;
        left: 0;
        width: 48px;
        height: 3px;
        background: linear-gradient(90deg, var(--profile-primary), transparent);
        border-radius: 2px;
      }
    }

    .meta {
      color: #666;
      margin-bottom: 14px;
      margin-top: 18px;
      font-size: 14px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;

      .real-name-tag {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        padding: 4px 12px;
        background: linear-gradient(135deg, var(--profile-primary-soft), rgba(83, 157, 253, 0.08));
        color: var(--profile-primary);
        border-radius: 20px;
        font-size: 12px;
        font-weight: 600;
        border: 1px solid rgba(83, 157, 253, 0.2);
        letter-spacing: 0.03em;
      }
    }

    .bio {
      color: #666;
      line-height: 1.75;
      margin-bottom: 18px;
      font-size: 14px;
      padding: 14px 18px;
      background: rgba(255, 255, 255, 0.6);
      border-radius: 12px;
      border-left: 3px solid var(--profile-primary);
      font-style: italic;
    }

    .skills {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
      margin-bottom: 14px;
    }

    .dates {
      color: #999;
      font-size: 12px;
      display: flex;
      gap: 20px;
      flex-wrap: wrap;
      padding-top: 12px;
      border-top: 1px dashed var(--profile-border);
    }
  }

  .actions {
    position: absolute;
    top: 40px;
    right: 40px;
    display: flex;
    gap: 10px;
    z-index: 2;
  }

  @media (max-width: 768px) {
    flex-direction: column;
    align-items: center;
    text-align: center;
    padding: 32px 24px;

    .info {
      h1::after {
        left: 50%;
        transform: translateX(-50%);
      }

      .meta, .skills, .dates {
        justify-content: center;
      }

      .bio {
        text-align: center;
        border-left: none;
        border-top: 2px solid var(--profile-primary);
      }
    }

    .actions {
      position: static;
      margin-top: 20px;
      justify-content: center;
    }
  }
}

.content {
  background: linear-gradient(180deg, var(--profile-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 28px;
  border: 1px solid var(--profile-border);
  box-shadow: var(--profile-shadow);
}

.timeline-header,
.quotes-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 14px;
  border-bottom: 2px solid transparent;
  border-image: linear-gradient(90deg, var(--profile-primary), transparent) 1;

  h3 {
    margin: 0;
        font-size: 18px;
    font-weight: 600;
    color: var(--profile-ink);
  }
}

.timeline-item-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;

  h4 {
    margin: 0 0 8px 0;
        font-size: 15px;
    font-weight: 600;
    color: var(--profile-ink);
  }

  .timeline-actions {
    display: flex;
    gap: 8px;
  }
}

.quotes {
  .quote-item {
    padding: 20px 24px;
    border-radius: 16px;
    background: linear-gradient(135deg, rgba(255,255,255,0.9), var(--profile-paper));
    margin-bottom: 16px;
    border-left: 4px solid var(--profile-primary);
    position: relative;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    box-shadow: 0 2px 12px rgba(44, 62, 80, 0.04);

    &:hover {
      transform: translateX(4px);
      box-shadow: 0 4px 20px rgba(44, 62, 80, 0.08);
    }

    .quote-content {
      font-size: 15px;
      color: var(--profile-ink);
      line-height: 1.75;
      margin-bottom: 14px;
      font-style: italic;
    }

    .quote-meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 12px;
      color: #999;
    }

    .anonymous-badge {
      background: linear-gradient(135deg, var(--profile-primary-soft), rgba(83, 157, 253, 0.05));
      color: var(--profile-primary);
      padding: 3px 10px;
      border-radius: 12px;
      font-size: 11px;
      font-weight: 500;
      border: 1px solid rgba(83, 157, 253, 0.15);
    }

    .quote-actions {
      margin-top: 14px;
      padding-top: 14px;
      border-top: 1px dashed var(--profile-border);
      display: flex;
      gap: 14px;

      .comment-toggle {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 12px;
        color: #999;
        cursor: pointer;
        transition: all 0.3s ease;
        font-weight: 500;
        padding: 6px 12px;
        border-radius: 20px;
        background: transparent;

        &:hover {
          color: var(--profile-primary);
          background: var(--profile-primary-soft);
        }
      }
    }
  }
}

.quote-comments-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed var(--profile-border);

  .comments-list {
    margin-bottom: 14px;

    .comment-item {
      display: flex;
      flex-direction: column;
      gap: 8px;
      margin-bottom: 14px;
      padding: 14px 16px;
      background: rgba(255, 255, 255, 0.7);
      border-radius: 12px;
      border: 1px solid var(--profile-border);
      transition: all 0.3s ease;

      &:hover {
        background: rgba(255, 255, 255, 0.9);
        box-shadow: 0 2px 12px rgba(44, 62, 80, 0.06);
      }

      .comment-header {
        display: flex;
        align-items: center;
        gap: 10px;

        .comment-user {
          font-weight: 600;
          color: var(--profile-ink);
          font-size: 13px;
        }

        .comment-time {
          font-size: 11px;
          color: #999;
          margin-left: auto;
        }
      }

      .comment-content {
        color: #666;
        font-size: 13px;
        padding-left: 42px;
        line-height: 1.6;
      }

      .comment-actions {
        display: flex;
        align-items: center;
        gap: 14px;
        padding-left: 42px;

        .reply-btn {
          display: flex;
          align-items: center;
          gap: 5px;
          font-size: 11px;
          color: #999;
          cursor: pointer;
          transition: all 0.3s ease;
          padding: 4px 10px;
          border-radius: 16px;

          &:hover {
            color: var(--profile-primary);
            background: var(--profile-primary-soft);
          }
        }

        .delete-icon {
          cursor: pointer;
          color: #999;
          font-size: 14px;
          transition: all 0.3s ease;
          padding: 4px;
          border-radius: 50%;

          &:hover {
            color: #e74c3c;
            background: rgba(231, 76, 60, 0.1);
          }
        }
      }

      .reply-input {
        margin-left: 42px;
        margin-top: 8px;
      }

      .replies-list {
        margin-left: 42px;
        padding-left: 14px;
        border-left: 2px solid var(--profile-primary);
        margin-top: 10px;

        .reply-item {
          padding: 10px 12px;
          margin-bottom: 8px;
          background: var(--profile-paper);
          border-radius: 10px;
          transition: all 0.3s ease;

          &:last-child {
            margin-bottom: 0;
          }

          &:hover {
            background: var(--profile-paper-soft);
          }

          .reply-header {
            display: flex;
            align-items: center;
            gap: 8px;
            margin-bottom: 6px;

            .reply-user {
              font-weight: 600;
              color: var(--profile-ink);
              font-size: 12px;

              .reply-to {
                font-weight: 400;
                font-size: 10px;
                color: #999;
                margin-left: 4px;
              }
            }

            .reply-time {
              font-size: 10px;
              color: #999;
              margin-left: auto;
            }
          }

          .reply-content {
            color: #666;
            font-size: 12px;
            padding-left: 32px;
            line-height: 1.6;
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
              font-size: 10px;
              color: #999;
              cursor: pointer;
              padding: 3px 8px;
              border-radius: 12px;
              transition: all 0.3s ease;

              &:hover {
                color: var(--profile-primary);
                background: var(--profile-primary-soft);
              }
            }

            .delete-icon {
              cursor: pointer;
              color: #999;
              font-size: 12px;
              transition: all 0.3s ease;

              &:hover {
                color: #e74c3c;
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
    margin-top: 12px;
  }

  .comment-anonymous-option,
  .reply-anonymous-option {
    margin-top: 8px;
    padding: 4px 0;
    font-size: 12px;
    color: #999;
  }
}

.form-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #999;
  font-style: italic;
}

:deep(.el-timeline-item__timestamp) {
  color: var(--profile-primary);
  font-weight: 600;
  font-size: 12px;
  }

:deep(.el-timeline-item__tail) {
  border-left: 2px dashed var(--profile-primary);
  opacity: 0.4;
}

:deep(.el-timeline-item__node) {
  background: $color;
  box-shadow: 0 2px 8px rgba(83, 157, 253, 0.3);
  width: 14px;
  height: 14px;
}

:deep(.el-card) {
  border: 1px solid var(--profile-border);
  border-radius: 14px;
  background: linear-gradient(135deg, #fff, var(--profile-paper));
  box-shadow: 0 2px 12px rgba(44, 62, 80, 0.04);
  transition: all 0.3s ease;

  &:hover {
    box-shadow: 0 4px 20px rgba(44, 62, 80, 0.08);
    transform: translateY(-2px);
  }

  .el-card__body {
    padding: 16px;
  }
}

.avatar-wrapper {
  position: relative;
  width: 120px;
  height: 120px;
  flex-shrink: 0;

  &:hover {
    .avatar-uploader-overlay {
      opacity: 1;
    }

    :deep(.el-avatar) {
      transform: scale(1.02);
    }
  }

  :deep(.el-avatar) {
    border: 4px solid var(--profile-primary);
    box-shadow:
      0 0 0 2px var(--profile-paper),
      0 8px 24px rgba(83, 157, 253, 0.25);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  }
}

.header > :deep(.el-avatar) {
  border: 4px solid var(--profile-primary);
  box-shadow:
    0 0 0 2px var(--profile-paper),
    0 8px 24px rgba(83, 157, 253, 0.25);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    transform: scale(1.02);
  }
}

.avatar-uploader-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  opacity: 0;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
  z-index: 10;

  :deep(.el-upload) {
    width: 100%;
    height: 100%;
    display: block;
  }
}

.avatar-mask {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(44, 62, 80, 0.7), rgba(83, 157, 253, 0.6));
  backdrop-filter: blur(2px);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 12px;

  .el-icon {
    font-size: 24px;
    margin-bottom: 4px;
    filter: drop-shadow(0 2px 4px rgba(0,0,0,0.2));
  }

  span {
    font-size: 11px;
    font-weight: 500;
    text-shadow: 0 1px 2px rgba(0,0,0,0.2);
  }
}

// Publications list styling
.publications-list {
  display: flex;
  flex-direction: column;
  gap: 18px;

  .publication-item {
    padding: 22px 26px;
    background: linear-gradient(135deg, #fff, var(--profile-paper));
    border-radius: 16px;
    border: 1px solid var(--profile-border);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    position: relative;
    overflow: hidden;

    &:hover {
      border-color: var(--profile-primary);
      box-shadow: 0 6px 24px rgba(83, 157, 253, 0.15);
      transform: translateY(-3px);
    }

    .publication-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 14px;
      gap: 14px;

      .publication-title {
        flex: 1;
        margin: 0;
                font-size: 16px;
        font-weight: 600;
        color: var(--profile-ink);
        line-height: 1.5;
        letter-spacing: 0.01em;
      }

      .publication-badges {
        display: flex;
        gap: 8px;
        flex-shrink: 0;
        flex-wrap: wrap;
      }
    }

    .publication-meta {
      display: flex;
      flex-wrap: wrap;
      gap: 14px;
      margin-bottom: 14px;
      font-size: 13px;
      color: #666;
      padding-bottom: 14px;
      border-bottom: 1px dashed var(--profile-border);

      .authors {
        font-weight: 600;
        color: var(--profile-ink);
      }

      .venue {
        color: var(--profile-primary);
        font-weight: 500;
        font-style: italic;
      }

      .date {
        color: #999;
      }
    }

    .publication-abstract {
      margin-bottom: 14px;

      p {
        margin: 0;
        font-size: 13px;
        line-height: 1.7;
        color: #666;
        font-style: italic;
      }
    }

    .publication-actions {
      display: flex;
      gap: 14px;
      align-items: center;
      padding-top: 10px;

      .action-link {
        font-size: 13px;
        color: var(--profile-primary);
        text-decoration: none;
        font-weight: 600;
        padding: 6px 14px;
        border-radius: 20px;
        background: var(--profile-primary-soft);
        border: 1px solid rgba(83, 157, 253, 0.2);
        transition: all 0.3s ease;

        &:hover {
          background: var(--profile-primary);
          color: white;
          transform: translateY(-1px);
        }
      }
    }
  }
}

.pagination {
  margin-top: 24px;
  display: flex;
  justify-content: center;
}

.loading-container {
  min-height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
}

// Element Plus theme adaptation
:deep(.el-button) {
  border-radius: 20px;
  font-weight: 500;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &.el-button--primary {
    --el-button-bg-color: var(--profile-primary);
    --el-button-border-color: var(--profile-primary);
    --el-button-hover-bg-color: $color;
    --el-button-hover-border-color: $color;
    box-shadow: 0 2px 8px rgba(83, 157, 253, 0.3);

    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 4px 12px rgba(83, 157, 253, 0.4);
    }
  }

  &.el-button--success {
    --el-button-bg-color: #27ae60;
    --el-button-border-color: #27ae60;
    box-shadow: 0 2px 8px rgba(39, 174, 96, 0.3);
  }

  &.is-plain {
    &.el-button--primary {
      color: var(--profile-primary);
      border-color: var(--profile-primary);
      background: var(--profile-primary-soft);

      &:hover {
        background: var(--profile-primary);
        color: white;
      }
    }

    &.el-button--success {
      color: #27ae60;
      border-color: #27ae60;
      background: rgba(39, 174, 96, 0.1);

      &:hover {
        background: #27ae60;
        color: white;
      }
    }
  }
}

:deep(.el-tabs) {
  .el-tabs__header {
    margin-bottom: 24px;
  }

  .el-tabs__item {
    color: #666;
    font-weight: 500;
    font-size: 14px;
    padding: 0 24px;
    height: 44px;
    line-height: 44px;
    transition: all 0.3s ease;

    &:hover {
      color: var(--profile-primary);
    }

    &.is-active {
      color: var(--profile-primary);
      font-weight: 600;
    }
  }

  .el-tabs__active-bar {
    background: $color;
    height: 3px;
    border-radius: 2px;
  }

  .el-tabs__nav-wrap::after {
    background: var(--profile-border);
  }
}

:deep(.el-tag) {
  border-radius: 16px;
  font-weight: 500;
  padding: 0 12px;
  height: 26px;
  line-height: 24px;

  &.el-tag--info {
    background: linear-gradient(135deg, var(--profile-paper), var(--profile-paper-soft));
    color: var(--profile-ink);
    border: 1px solid var(--profile-border);
  }

  &.el-tag--success {
    background: linear-gradient(135deg, rgba(39, 174, 96, 0.15), rgba(39, 174, 96, 0.08));
    color: #27ae60;
    border: 1px solid rgba(39, 174, 96, 0.2);
  }

  &.el-tag--warning {
    background: linear-gradient(135deg, var(--profile-primary-soft), rgba(83, 157, 253, 0.08));
    color: var(--profile-primary);
    border: 1px solid rgba(83, 157, 253, 0.2);
  }
}

:deep(.el-dialog) {
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(44, 62, 80, 0.15);

  .el-dialog__header {
    background: linear-gradient(135deg, var(--profile-paper), var(--profile-paper-soft));
    border-bottom: 1px solid var(--profile-border);
    padding: 20px 24px;
  }

  .el-dialog__title {
        font-weight: 600;
    font-size: 18px;
    color: var(--profile-ink);
  }

  .el-dialog__body {
    padding: 24px;
  }

  .el-dialog__footer {
    padding: 16px 24px 24px;
    border-top: 1px solid var(--profile-border);
  }
}

:deep(.el-collapse) {
  border: none;

  .el-collapse-item__header {
    background: transparent;
    border-bottom: 1px dashed var(--profile-border);
    color: var(--profile-primary);
    font-weight: 500;
    font-size: 13px;

    &:hover {
      color: $color;
    }
  }

  .el-collapse-item__content {
    padding-top: 12px;
  }
}

:deep(.el-empty) {
  padding: 48px 0;

  .el-empty__description {
    color: #999;
    font-style: italic;
  }
}
</style>

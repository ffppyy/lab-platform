<template>
  <div class="user-profile">
    <!-- 用户信息卡片 -->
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
          <span v-if="user.groupName">· {{ user.groupName }}</span>
          <span v-if="user.researchDirection">· {{ user.researchDirection }}</span>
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
        <!-- 成长轨迹 -->
        <el-tab-pane label="成长轨迹" name="timeline">
          <div class="timeline-header">
            <h3>成长轨迹</h3>
            <el-button v-if="isCurrentUser" type="primary" size="small" @click="showTimelineDialog = true">
              添加记录
            </el-button>
          </div>

          <el-empty v-if="timeline.length === 0" description="暂无成长轨迹" />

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
                    <el-button type="text" size="small" @click="editTimeline(item)">编辑</el-button>
                    <el-button type="text" size="small" @click="deleteTimeline(item.id)">删除</el-button>
                  </div>
                </div>
                <p v-if="item.description">{{ item.description }}</p>
              </el-card>
            </el-timeline-item>
          </el-timeline>
        </el-tab-pane>

        <!-- 名场面/语录 -->
        <el-tab-pane label="名场面/语录" name="quotes">
          <div class="quotes-header">
            <h3>名场面/语录</h3>
            <el-button type="primary" size="small" @click="showQuoteDialog = true">
              添加语录
            </el-button>
          </div>

          <el-empty v-if="quotes.length === 0" description="暂无语录，快来添加第一条吧！" />

          <div v-else class="quotes">
            <div v-for="quote in quotes" :key="quote.id" class="quote-item">
              <p class="quote-content">{{ quote.content }}</p>
              <div class="quote-meta">
                <span class="quote-date">{{ formatDateTime(quote.createdAt) }}</span>
                <span v-if="quote.isAnonymous" class="anonymous-badge">匿名</span>
              </div>

              <!-- 评论按钮 -->
              <div class="quote-actions">
                <span class="comment-toggle" @click="toggleQuoteComments(quote.id)">
                  <el-icon><ChatDotRound /></el-icon>
                  {{ getQuoteCommentCount(quote.id) }} 评论
                </span>
              </div>

              <!-- 评论区 -->
              <div v-if="expandedQuoteComments.has(quote.id)" class="quote-comments-section">
                <div v-loading="quoteCommentLoading" class="comments-list">
                  <div
                    v-for="comment in getQuoteComments(quote.id)"
                    :key="comment.id"
                    class="comment-item"
                  >
                    <div class="comment-header">
                      <el-avatar :size="32" :src="comment.avatar" :style="!comment.avatar ? 'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);' : ''">
                        {{ !comment.avatar ? '匿' : '' }}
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

                    <!-- 回复输入框 -->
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

                    <!-- 显示回复列表 -->
                    <div v-if="comment.replyComments && comment.replyComments.length > 0" class="replies-list">
                      <div
                        v-for="reply in comment.replyComments"
                        :key="reply.id"
                        class="reply-item"
                      >
                        <div class="reply-header">
                          <el-avatar :size="24" :src="reply.avatar" :style="!reply.avatar ? 'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);' : ''">
                            {{ !reply.avatar ? '匿' : '' }}
                          </el-avatar>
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

                        <!-- 回复的回复输入框 -->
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

                <!-- 主评论输入框 -->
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
          <el-empty v-else-if="publications.length === 0" description="还没有发表论文成果" />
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
                  <el-tag v-if="pub.isFirstAuthor" type="success" size="small">第一作者</el-tag>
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

    <!-- 添加/编辑成长轨迹对话框 -->
    <el-dialog
      v-model="showTimelineDialog"
      :title="editingTimeline ? '编辑成长轨迹' : '添加成长轨迹'"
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
        <el-form-item label="语录内容">
          <el-input
            v-model="quoteForm.content"
            type="textarea"
            :rows="4"
            placeholder="记录一句有趣的话、经典语录或难忘的瞬间..."
          />
        </el-form-item>
        <el-form-item label="匿名发布">
          <el-switch v-model="quoteForm.isAnonymous" />
          <span class="form-tip">匿名后不显示发布者信息</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showQuoteDialog = false">取消</el-button>
        <el-button type="primary" @click="saveQuote" :loading="saving">发布</el-button>
      </template>
    </el-dialog>

    <!-- 编辑资料对话框 -->
    <el-dialog v-model="showEditDialog" title="编辑个人资料" width="600px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="真实姓名">
          <el-input v-model="editForm.realName" />
        </el-form-item>
        <el-form-item label="年级">
          <el-input v-model="editForm.grade" placeholder="如：2023级硕士" />
        </el-form-item>
        <el-form-item label="研究方向">
          <el-input v-model="editForm.researchDirection" placeholder="如：自然语言处理" />
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="editForm.bio" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="技能标签">
          <el-input v-model="editForm.skills" placeholder="多个技能用逗号分隔，如：Python, NLP, BERT" />
        </el-form-item>
        <el-form-item label="入学时间">
          <el-date-picker v-model="editForm.entryDate" type="date" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预计毕业">
          <el-date-picker v-model="editForm.graduationDate" type="date" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="saveProfile" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Camera, Delete, ChatDotRound, Warning } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { spaceAPI, authAPI, publicationAPI } from '@/api'
import { generateAnonymousToken, saveAnonymousToken, getAnonymousToken } from '@/utils/anonymousToken'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => parseInt(route.params.id))
const currentUserId = computed(() => userStore.userInfo?.id)
const isCurrentUser = computed(() => userId.value === currentUserId.value)

const user = ref({})
const skills = ref([])
const timeline = ref([])
const quotes = ref([])
const publications = ref([])
const activeTab = ref('timeline')
const saving = ref(false)
const canceling = ref(false)

// 论文分页
const publicationsPageNum = ref(1)
const publicationsTotal = ref(0)
const pageSize = 10

// 加载状态
const loading = ref({
  timeline: false,
  quotes: false,
  publications: false
})

// 语录评论相关
const quoteCommentsMap = ref({})
const quoteCommentCountsMap = ref({})
const expandedQuoteComments = ref(new Set())
const quoteCommentInputs = ref({})
const quoteReplyInputs = ref({})
const showQuoteReplyInput = ref({})
const quoteCommentLoading = ref(false)
const quoteAnonymousInputs = ref({}) // 主评论匿名选项
const quoteReplyAnonymousInputs = ref({}) // 回复匿名选项

// 对话框控制
const showTimelineDialog = ref(false)
const showQuoteDialog = ref(false)
const showEditDialog = ref(false)

// 表单数据
const timelineForm = ref({
  title: '',
  eventDate: '',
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
  entryDate: '',
  graduationDate: ''
})

const editingTimeline = ref(null)

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return dateStr.split('T')[0]
}

// 格式化日期时间
const formatDateTime = (dateTimeStr) => {
  if (!dateTimeStr) return ''
  return dateTimeStr.replace('T', ' ').substring(0, 16)
}

// 格式化作者列表
const formatAuthors = (authorsStr) => {
  if (!authorsStr) return '未知作者'

  try {
    const authors = JSON.parse(authorsStr)
    if (Array.isArray(authors)) {
      const names = authors.map(a => a.name || a).filter(Boolean)
      if (names.length <= 3) {
        return names.join(', ')
      } else {
        return names.slice(0, 3).join(', ') + ' 等'
      }
    }
  } catch (e) {
    return authorsStr
  }

  return '未知作者'
}

// 加载用户资料
const loadUserProfile = async () => {
  try {
    const res = await spaceAPI.getUserProfile(userId.value)
    if (res.code === 200) {
      user.value = res.data
      // 解析技能标签
      if (res.data.skills) {
        try {
          skills.value = JSON.parse(res.data.skills)
        } catch {
          skills.value = res.data.skills.split(',').map(s => s.trim()).filter(s => s)
        }
      }
    }
  } catch (error) {
    ElMessage.error('获取用户信息失败')
  }
}

// 加载成长轨迹
const loadTimeline = async () => {
  try {
    const res = await spaceAPI.getUserTimeline(userId.value)
    if (res.code === 200) {
      timeline.value = res.data
    }
  } catch (error) {
    ElMessage.error('获取成长轨迹失败')
  }
}

// 加载语录
const loadQuotes = async () => {
  try {
    const res = await spaceAPI.getUserQuotes(userId.value, isCurrentUser.value)
    if (res.code === 200) {
      quotes.value = res.data
    }
  } catch (error) {
    ElMessage.error('获取语录失败')
  }
}

// 加载论文成果
const loadPublications = async () => {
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
  } catch (error) {
    ElMessage.error('获取论文成果失败')
  } finally {
    loading.value.publications = false
  }
}

// 取消认领论文
const handleCancelClaim = async (pub) => {
  try {
    await ElMessageBox.confirm(
      '确定要取消认领这篇论文吗？这将同时扣除相应的活跃度。',
      '取消认领确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    canceling.value = true
    try {
      const res = await publicationAPI.cancelClaim(pub.id, currentUserId.value)
      if (res.code === 200) {
        ElMessage.success('取消认领成功')
        // 刷新论文列表
        await loadPublications()
      } else {
        ElMessage.error(res.message || '取消认领失败')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '取消认领失败')
    } finally {
      canceling.value = false
    }
  } catch {
    // 用户取消操作
  }
}

// 保存成长轨迹
const saveTimeline = async () => {
  if (!timelineForm.value.title) {
    ElMessage.warning('请输入标题')
    return
  }

  saving.value = true
  try {
    // 处理日期格式
    let eventDate = null
    if (timelineForm.value.eventDate) {
      // 将 Date 对象转换为 YYYY-MM-DD 格式
      const date = new Date(timelineForm.value.eventDate)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      eventDate = `${year}-${month}-${day}`
    }

    const data = {
      title: timelineForm.value.title,
      eventDate: eventDate,
      description: timelineForm.value.description || '',
      eventType: 'milestone'
    }

    console.log('保存成长轨迹，数据：', data)

    let res
    if (editingTimeline.value) {
      res = await spaceAPI.updateUserTimeline(userId.value, editingTimeline.value.id, data)
    } else {
      res = await spaceAPI.addUserTimeline(userId.value, data)
    }

    console.log('保存结果：', res)

    if (res.code === 200) {
      ElMessage.success(editingTimeline.value ? '更新成功' : '添加成功')
      showTimelineDialog.value = false
      timelineForm.value = { title: '', eventDate: null, description: '' }
      editingTimeline.value = null
      await loadTimeline()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    console.error('保存成长轨迹失败：', error)
    ElMessage.error(error.message || '操作失败')
  } finally {
    saving.value = false
  }
}

// 编辑成长轨迹
const editTimeline = (item) => {
  editingTimeline.value = item
  timelineForm.value = {
    title: item.title,
    eventDate: item.eventDate,
    description: item.description
  }
  showTimelineDialog.value = true
}

// 删除成长轨迹
const deleteTimeline = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这条成长轨迹吗？', '提示', {
      confirmButtonText: '确定',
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

// 保存语录
const saveQuote = async () => {
  if (!quoteForm.value.content) {
    ElMessage.warning('请输入语录内容')
    return
  }

  saving.value = true
  try {
    // 如果是匿名发布，生成匿名令牌
    let anonymousToken = null
    if (quoteForm.value.isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const data = {
      content: quoteForm.value.content,
      isAnonymous: quoteForm.value.isAnonymous ? 1 : 0,
      anonymousToken: anonymousToken
    }

    const res = await spaceAPI.addUserQuote(userId.value, data)

    // 保存匿名令牌
    if (quoteForm.value.isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('quote', res.data.id, anonymousToken)
    }

    if (res.code === 200) {
      ElMessage.success('发布成功')
      showQuoteDialog.value = false
      quoteForm.value = { content: '', isAnonymous: false }
      await loadQuotes()
    }
  } catch (error) {
    ElMessage.error('发布失败')
  } finally {
    saving.value = false
  }
}

// 保存个人资料
const saveProfile = async () => {
  saving.value = true
  try {
    // 将技能转换为JSON数组
    const skillsArray = editForm.value.skills
      .split(',')
      .map(s => s.trim())
      .filter(s => s)

    // 格式化日期为 YYYY-MM-DD
    const formatDateForAPI = (date) => {
      if (!date) return null
      const d = new Date(date)
      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }

    const data = {
      ...editForm.value,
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
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// 初始化编辑表单
const initEditForm = () => {
  editForm.value = {
    realName: user.value.realName || '',
    grade: user.value.grade || '',
    researchDirection: user.value.researchDirection || '',
    bio: user.value.bio || '',
    skills: Array.isArray(skills.value) ? skills.value.join(', ') : '',
    entryDate: user.value.entryDate || '',
    graduationDate: user.value.graduationDate || ''
  }
}

// 头像上传前验证
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB!')
    return false
  }

  // 手动上传
  uploadAvatar(file)
  return false // 阻止自动上传
}

// 上传头像
const uploadAvatar = async (file) => {
  try {
    const res = await authAPI.uploadAvatar(file)
    if (res.code === 200) {
      const avatarUrl = res.data.url
      // 保存到数据库
      const updateRes = await authAPI.updateUserInfo({ avatar: avatarUrl })
      if (updateRes.code === 200) {
        user.value.avatar = avatarUrl
        ElMessage.success('头像更新成功')
        // 更新本地store和localStorage
        if (userStore.userInfo?.id === userId.value) {
          userStore.userInfo.avatar = avatarUrl
          // 同步更新localStorage
          localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
        }
      }
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    ElMessage.error('上传失败')
  }
}

// 格式化时间
const formatTime = (time) => {
  const date = new Date(time)
  const now = new Date()
  const diff = Math.floor((now - date) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)}分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}小时前`
  return date.toLocaleDateString('zh-CN')
}

// 获取所有语录的评论数
const fetchAllQuoteCommentCounts = async () => {
  if (quotes.value.length === 0) return
  const quoteIds = quotes.value.map(q => q.id)
  try {
    const res = await spaceAPI.getQuoteCommentCounts(quoteIds)
    quoteCommentCountsMap.value = res.data || {}
  } catch (error) {
    console.error('获取语录评论数失败', error)
  }
}

// 切换评论显示
const toggleQuoteComments = async (quoteId) => {
  if (expandedQuoteComments.value.has(quoteId)) {
    expandedQuoteComments.value.delete(quoteId)
  } else {
    expandedQuoteComments.value.add(quoteId)
    await fetchQuoteComments(quoteId)
  }
}

// 获取语录评论
const fetchQuoteComments = async (quoteId) => {
  quoteCommentLoading.value = true
  try {
    const res = await spaceAPI.getQuoteComments(quoteId)
    quoteCommentsMap.value[quoteId] = res.data || []
  } catch (error) {
    console.error('获取评论失败:', error)
    ElMessage.error('获取评论失败')
  } finally {
    quoteCommentLoading.value = false
  }
}

// 获取语录评论列表
const getQuoteComments = (quoteId) => {
  return quoteCommentsMap.value[quoteId] || []
}

// 获取语录评论数
const getQuoteCommentCount = (quoteId) => {
  return quoteCommentCountsMap.value[quoteId] || 0
}

// 添加语录评论
const handleAddQuoteComment = async (quoteId) => {
  const content = quoteCommentInputs.value[quoteId]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  try {
    const isAnonymous = quoteAnonymousInputs.value[quoteId] ? 1 : 0

    // 如果是匿名评论，生成匿名令牌
    let anonymousToken = null
    if (isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const res = await spaceAPI.addQuoteComment(userId.value, quoteId, {
      content: content.trim(),
      isAnonymous: isAnonymous,
      anonymousToken: anonymousToken
    })

    // 保存匿名令牌
    if (isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('quoteComment', res.data.id, anonymousToken)
    }

    ElMessage.success('评论成功')
    quoteCommentInputs.value[quoteId] = ''
    await fetchQuoteComments(quoteId)
    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId]++
    }
  } catch (error) {
    ElMessage.error('评论失败')
  }
}

// 切换回复输入框
const toggleQuoteReplyInput = (quoteId, commentId) => {
  const key = `${quoteId}-${commentId}`
  if (showQuoteReplyInput.value[key]) {
    showQuoteReplyInput.value[key] = false
    quoteReplyInputs.value[key] = ''
  } else {
    showQuoteReplyInput.value[key] = true
  }
}

// 添加回复
const handleAddQuoteReply = async (quoteId, parentId, replyToUserId) => {
  const key = `${quoteId}-${parentId}`
  const content = quoteReplyInputs.value[key]
  if (!content || !content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  try {
    const isAnonymous = quoteReplyAnonymousInputs.value[key] ? 1 : 0

    // 如果是匿名回复，生成匿名令牌
    let anonymousToken = null
    if (isAnonymous) {
      anonymousToken = generateAnonymousToken()
    }

    const res = await spaceAPI.addQuoteComment(userId.value, quoteId, {
      content: content.trim(),
      parentId: parentId,
      replyToUserId: replyToUserId,
      isAnonymous: isAnonymous,
      anonymousToken: anonymousToken
    })

    // 保存匿名令牌
    if (isAnonymous && res.data && res.data.id) {
      saveAnonymousToken('quoteComment', res.data.id, anonymousToken)
    }

    ElMessage.success('回复成功')
    showQuoteReplyInput.value[key] = false
    quoteReplyInputs.value[key] = ''
    await fetchQuoteComments(quoteId)
    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId]++
    }
  } catch (error) {
    ElMessage.error('回复失败')
  }
}

// 判断是否可以删除评论
const canDeleteQuoteComment = (comment) => {
  // 非匿名评论：检查是否是作者
  if (!comment.isAnonymous || comment.isAnonymous !== 1) {
    return comment.userId === currentUserId.value
  }
  // 匿名评论：检查是否有匿名令牌
  const token = getAnonymousToken('quoteComment', comment.id)
  return token !== null
}

// 删除评论
const handleDeleteQuoteComment = async (commentId, quoteId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    // 查找评论以检查是否是匿名的
    let comment = null
    const comments = quoteCommentsMap.value[quoteId] || []
    for (const c of comments) {
      if (c.id === commentId) {
        comment = c
        break
      }
      // 也检查回复列表
      if (c.replyComments) {
        for (const r of c.replyComments) {
          if (r.id === commentId) {
            comment = r
            break
          }
        }
      }
      if (comment) break
    }

    // 获取匿名令牌
    const anonymousToken = comment && comment.isAnonymous === 1
      ? getAnonymousToken('quoteComment', commentId)
      : null

    const res = await spaceAPI.deleteQuoteComment(commentId, anonymousToken)
    ElMessage.success('删除成功')

    // 使用后端返回的删除数量来更新评论数
    const deletedCount = res.data?.deletedCount || 1

    // 重新获取评论列表
    await fetchQuoteComments(quoteId)

    // 更新评论数
    if (quoteCommentCountsMap.value[quoteId] !== undefined) {
      quoteCommentCountsMap.value[quoteId] -= deletedCount
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 跳转到个人主页
const goToHomepage = () => {
  router.push({ name: 'UserHomepage', params: { id: userId.value } })
}

// 监听标签页切换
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
.user-profile {
  max-width: 1000px;
  margin: 0 auto;
  padding: 30px;
}

.header {
  background: #fff;
  border-radius: 16px;
  padding: 40px;
  display: flex;
  gap: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  margin-bottom: 30px;
  position: relative;

  .info {
    flex: 1;

    h1 {
      font-size: 28px;
      margin-bottom: 10px;
      color: #333;
    }

    .meta {
      color: #666;
      margin-bottom: 15px;

      span {
        margin-right: 10px;
      }

      .real-name-tag {
        display: inline-block;
        padding: 2px 8px;
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
        color: #667eea;
        border-radius: 4px;
        font-size: 13px;
        font-weight: 500;
        border: 1px solid rgba(102, 126, 234, 0.2);
      }
    }

    .bio {
      color: #555;
      line-height: 1.8;
      margin-bottom: 20px;
      font-size: 15px;
    }

    .skills {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
      margin-bottom: 15px;
    }

    .dates {
      color: #999;
      font-size: 14px;

      span {
        margin-right: 20px;
      }
    }
  }

  .actions {
    position: absolute;
    top: 40px;
    right: 40px;
  }
}

.content {
  background: #fff;
  border-radius: 16px;
  padding: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

.timeline-header,
.quotes-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;

  h3 {
    margin: 0;
    font-size: 18px;
    color: #333;
  }
}

.timeline-item-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;

  h4 {
    margin: 0 0 10px 0;
    font-size: 16px;
    color: #333;
  }

  .timeline-actions {
    display: flex;
    gap: 10px;
  }
}

.quotes {
  .quote-item {
    padding: 20px;
    border-radius: 12px;
    background: #f8f9fa;
    margin-bottom: 15px;
    border-left: 4px solid #667eea;

    .quote-content {
      font-size: 16px;
      color: #333;
      line-height: 1.8;
      margin-bottom: 12px;
      font-style: italic;
    }

    .quote-meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 13px;
      color: #999;
    }

    .anonymous-badge {
      background: #e0e0e0;
      color: #666;
      padding: 2px 8px;
      border-radius: 4px;
      font-size: 12px;
    }

    .quote-actions {
      margin-top: 10px;
      padding-top: 10px;
      border-top: 1px solid #e0e0e0;
      display: flex;
      gap: 15px;

      .comment-toggle {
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
    }
  }
}

.quote-comments-section {
  margin-top: 15px;
  padding-top: 15px;
  border-top: 2px solid #e0e0e0;

  .comments-list {
    margin-bottom: 15px;

    .comment-item {
      display: flex;
      flex-direction: column;
      gap: 8px;
      margin-bottom: 15px;
      padding: 12px;
      background: #f8f9fa;
      border-radius: 8px;

      .comment-header {
        display: flex;
        align-items: center;
        gap: 10px;

        .comment-user {
          font-weight: 600;
          color: #333;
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
        gap: 15px;
        padding-left: 42px;

        .reply-btn {
          display: flex;
          align-items: center;
          gap: 4px;
          font-size: 12px;
          color: #999;
          cursor: pointer;
          transition: all 0.3s ease;
          padding: 4px 8px;
          border-radius: 4px;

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
        margin-left: 42px;
        margin-top: 8px;
      }

      .replies-list {
        margin-left: 42px;
        padding-left: 15px;
        border-left: 2px solid #667eea;
        margin-top: 10px;

        .reply-item {
          padding: 10px;
          margin-bottom: 8px;
          background: #fff;
          border-radius: 6px;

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
              font-size: 12px;

              .reply-to {
                font-weight: 400;
                font-size: 11px;
                color: #999;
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
            line-height: 1.5;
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
              gap: 3px;
              font-size: 11px;
              color: #999;
              cursor: pointer;
              padding: 3px 6px;
              border-radius: 4px;

              &:hover {
                color: #667eea;
                background: rgba(102, 126, 234, 0.1);
              }
            }

            .delete-icon {
              cursor: pointer;
              color: #999;
              font-size: 14px;

              &:hover {
                color: #f56c6c;
                transform: scale(1.1);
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
    font-size: 13px;
    color: #666;

    :deep(.el-checkbox__label) {
      color: #666;
    }
  }
}

.form-tip {
  margin-left: 10px;
  font-size: 13px;
  color: #999;
}

:deep(.el-timeline-item__timestamp) {
  color: #667eea;
  font-weight: 500;
}

.avatar-wrapper {
  position: relative;
  width: 120px;
  height: 120px;

  &:hover {
    .avatar-uploader-overlay {
      opacity: 1;
    }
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
  transition: opacity 0.3s;
  cursor: pointer;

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
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 14px;

  .el-icon {
    font-size: 24px;
    margin-bottom: 4px;
  }

  span {
    font-size: 12px;
  }
}

// 论文成果样式
.publications-list {
  display: flex;
  flex-direction: column;
  gap: 20px;

  .publication-item {
    padding: 20px;
    background: #f9f9f9;
    border-radius: 8px;
    transition: all 0.3s ease;

    &:hover {
      background: #f0f0f0;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    }

    .publication-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 12px;
      gap: 10px;

      .publication-title {
        flex: 1;
        margin: 0;
        font-size: 18px;
        font-weight: 600;
        color: #333;
        line-height: 1.4;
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
      gap: 15px;
      margin-bottom: 12px;
      font-size: 14px;
      color: #666;

      .authors {
        font-weight: 500;
      }

      .venue {
        color: #409eff;
      }

      .date {
        color: #999;
      }
    }

    .publication-abstract {
      margin-bottom: 12px;

      p {
        margin: 0;
        font-size: 14px;
        line-height: 1.6;
        color: #666;
        text-align: justify;
      }
    }

    .publication-actions {
      display: flex;
      gap: 15px;

      .action-link {
        font-size: 14px;
        color: #409eff;
        text-decoration: none;
        transition: all 0.3s ease;

        &:hover {
          color: #66b1ff;
          text-decoration: underline;
        }
      }
    }
  }
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

.loading-container {
  min-height: 200px;
}
</style>

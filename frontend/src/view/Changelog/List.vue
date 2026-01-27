<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { Calendar, Plus, Clock, Promotion, Tools, Star } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { changelogAPI, type Changelog } from '@/api/Changelog'
import { useUserStore } from '@/stores/User'

const userStore = useUserStore()

// 判断是否为管理员
const isAdmin = computed(() => userStore.userInfo?.role === 'admin')

// Hero 背景图
const heroImage = 'https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=1600&q=80'

// 更新类型
const types = [
  { id: 'all', name: '全部', icon: '📋', color: '#6b7280' },
  { id: 'feature', name: '新功能', icon: '✨', color: '#22c55e' },
  { id: 'fix', name: 'Bug修复', icon: '🐛', color: '#ef4444' },
  { id: 'improve', name: '优化改进', icon: '🚀', color: '#3b82f6' },
  { id: 'security', name: '安全更新', icon: '🔒', color: '#f59e0b' },
]

const activeType = ref('all')
const activeYear = ref<number | null>(null)
const loading = ref(false)
const addDialogVisible = ref(false)
const submitting = ref(false)

// 数据
const changelogs = ref<Changelog[]>([])
const years = ref<number[]>([])
const stats = ref({ total: 0, majorUpdates: 0, features: 0, fixes: 0, latestVersion: '' })

// 添加表单
const addForm = ref({
  version: '',
  title: '',
  content: '',
  type: 'feature',
  releaseDate: '',
  isMajor: 0
})

// 按年份分组
const groupedChangelogs = computed(() => {
  const groups: Record<number, Changelog[]> = {}

  changelogs.value.forEach(c => {
    const year = new Date(c.releaseDate).getFullYear()
    if (!groups[year]) {
      groups[year] = []
    }
    groups[year].push(c)
  })

  return Object.entries(groups)
    .sort(([a], [b]) => Number(b) - Number(a))
    .map(([year, items]) => ({
      year: Number(year),
      items: items.sort((a, b) => new Date(b.releaseDate).getTime() - new Date(a.releaseDate).getTime())
    }))
})

// 获取更新日志列表
const fetchChangelogs = async () => {
  loading.value = true
  try {
    const params: any = {}
    if (activeType.value !== 'all') {
      params.type = activeType.value
    }
    if (activeYear.value) {
      params.year = activeYear.value
    }

    const res = await changelogAPI.getAllChangelogs(params)
    if (res.code === 200) {
      changelogs.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch changelogs:', error)
  } finally {
    loading.value = false
  }
}

// 获取年份列表
const fetchYears = async () => {
  try {
    const res = await changelogAPI.getAllYears()
    if (res.code === 200) {
      years.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch years:', error)
  }
}

// 获取统计信息
const fetchStats = async () => {
  try {
    const res = await changelogAPI.getStats()
    if (res.code === 200 && res.data) {
      stats.value.total = res.data.total || 0
      stats.value.majorUpdates = res.data.majorUpdates || 0
      const typeStats = res.data.typeStats || []
      stats.value.features = typeStats.find(t => t.type === 'feature')?.count || 0
      stats.value.fixes = typeStats.find(t => t.type === 'fix')?.count || 0
      stats.value.latestVersion = res.data.latestVersion?.version || '-'
    }
  } catch (error) {
    console.error('Failed to fetch stats:', error)
  }
}

// 添加更新日志
const handleAdd = async () => {
  if (!addForm.value.version || !addForm.value.title || !addForm.value.releaseDate) {
    ElMessage.warning('请填写必要信息')
    return
  }

  submitting.value = true
  try {
    const res = await changelogAPI.addChangelog(addForm.value)
    if (res.code === 200) {
      ElMessage.success('添加成功')
      addDialogVisible.value = false
      resetAddForm()
      fetchChangelogs()
      fetchStats()
      fetchYears()
    } else {
      ElMessage.error(res.message || '添加失败')
    }
  } catch (error: any) {
    ElMessage.error(error.message || '添加失败')
  } finally {
    submitting.value = false
  }
}

// 重置表单
const resetAddForm = () => {
  addForm.value = {
    version: '',
    title: '',
    content: '- ',
    type: 'feature',
    releaseDate: '',
    isMajor: 0
  }
}

// 处理更新内容输入框的回车事件，自动添加 "- " 前缀
const handleContentKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Enter') {
    e.preventDefault()
    const target = e.target as HTMLTextAreaElement
    const start = target.selectionStart
    const end = target.selectionEnd
    const value = addForm.value.content

    // 在光标位置插入换行和 "- "
    const newValue = value.substring(0, start) + '\n- ' + value.substring(end)
    addForm.value.content = newValue

    // 设置光标位置到新行的 "- " 之后
    nextTick(() => {
      target.selectionStart = target.selectionEnd = start + 3
    })
  }
}

// 处理更新内容输入框聚焦，如果为空则自动填充 "- "
const handleContentFocus = () => {
  if (!addForm.value.content || addForm.value.content.trim() === '') {
    addForm.value.content = '- '
  }
}

// 获取类型颜色
const getTypeColor = (typeId: string) => {
  return types.find(t => t.id === typeId)?.color || '#6b7280'
}

// 获取类型名称
const getTypeName = (typeId: string) => {
  return types.find(t => t.id === typeId)?.name || '其他'
}

// 获取类型图标
const getTypeIcon = (typeId: string) => {
  return types.find(t => t.id === typeId)?.icon || '📋'
}

// 格式化日期
const formatDate = (dateStr: string) => {
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' })
}

// 渲染 Markdown 内容（简单处理）
const renderContent = (content: string) => {
  if (!content) return ''
  // 简单的列表处理
  return content
    .split('\n')
    .map(line => {
      if (line.startsWith('- ')) {
        return `<li>${line.slice(2)}</li>`
      }
      if (line.startsWith('* ')) {
        return `<li>${line.slice(2)}</li>`
      }
      return line ? `<p>${line}</p>` : ''
    })
    .join('')
}

onMounted(async () => {
  // 刷新用户信息，确保获取最新的role字段
  if (userStore.isLoggedIn()) {
    await userStore.getUserInfo()
  }
  fetchChangelogs()
  fetchYears()
  fetchStats()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">📝 更新日志</div>
      <div class="info">
        <span><el-icon><Clock /></el-icon> {{ stats.total }} 次更新</span>
        <span><el-icon><Promotion /></el-icon> {{ stats.features }} 个新功能</span>
        <span><el-icon><Tools /></el-icon> {{ stats.fixes }} 个修复</span>
      </div>
      <div class="version-badge" v-if="stats.latestVersion !== '-'">
        当前版本: {{ stats.latestVersion }}
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="changelog-main">
    <!-- 筛选区域 -->
    <div class="filter-section">
      <!-- 类型筛选 -->
      <div class="type-filter">
        <div
          v-for="t in types"
          :key="t.id"
          class="type-item"
          :class="{ active: activeType === t.id }"
          :style="{ '--type-color': t.color }"
          @click="activeType = t.id; fetchChangelogs()"
        >
          <span class="type-icon">{{ t.icon }}</span>
          <span class="type-name">{{ t.name }}</span>
        </div>
      </div>

      <!-- 浮动添加按钮（仅管理员可见） -->
      <div class="float-add-btn" v-if="isAdmin" @click="addDialogVisible = true">
        <el-icon><Plus /></el-icon>
      </div>

      <!-- 年份筛选 -->
      <div class="year-filter" v-if="years.length > 0">
        <el-button
          :type="activeYear === null ? 'primary' : 'default'"
          round
          size="small"
          @click="activeYear = null; fetchChangelogs()"
        >
          全部年份
        </el-button>
        <el-button
          v-for="year in years"
          :key="year"
          :type="activeYear === year ? 'primary' : 'default'"
          round
          size="small"
          @click="activeYear = year; fetchChangelogs()"
        >
          {{ year }}
        </el-button>
      </div>
    </div>

    <!-- 时间轴内容 -->
    <div class="timeline-content" v-loading="loading">
      <div class="year-group" v-for="group in groupedChangelogs" :key="group.year">
        <!-- 年份标题 -->
        <div class="year-title">
          <span class="year-badge">{{ group.year }}</span>
        </div>

        <!-- 时间轴 -->
        <el-timeline>
          <el-timeline-item
            v-for="item in group.items"
            :key="item.id"
            :color="getTypeColor(item.type)"
            size="large"
            :hollow="item.isMajor !== 1"
          >
            <div class="changelog-card" :class="{ major: item.isMajor === 1 }">
              <div class="card-header">
                <span class="version-tag">{{ item.version }}</span>
                <span class="type-tag" :style="{ background: getTypeColor(item.type) + '15', color: getTypeColor(item.type) }">
                  {{ getTypeIcon(item.type) }} {{ getTypeName(item.type) }}
                </span>
                <span class="date-tag">
                  <el-icon><Calendar /></el-icon>
                  {{ formatDate(item.releaseDate) }}
                </span>
                <el-icon v-if="item.isMajor === 1" class="star-icon"><Star /></el-icon>
              </div>
              <h3 class="card-title">{{ item.title }}</h3>
              <div class="card-content" v-if="item.content" v-html="renderContent(item.content)"></div>

              <!-- 发布者信息 -->
              <div class="card-footer" v-if="item.creatorName">
                <div class="creator-info">
                  <img v-if="item.creatorAvatar" :src="item.creatorAvatar" class="creator-avatar" alt="">
                  <span v-else class="creator-avatar-placeholder">{{ item.creatorName?.charAt(0) }}</span>
                  <span class="creator-name">{{ item.creatorName }}</span>
                  <span class="creator-label">发布</span>
                </div>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 空状态 -->
      <Empty info="暂无更新日志" v-if="!loading && changelogs.length === 0" />

      <!-- 起点标记 -->
      <div class="timeline-origin" v-if="groupedChangelogs.length > 0">
        <div class="origin-dot"></div>
        <span>项目启动</span>
      </div>
    </div>
  </div>

  <!-- 添加对话框 -->
  <el-dialog v-model="addDialogVisible" title="添加更新日志" width="560px" destroy-on-close>
    <el-form :model="addForm" label-width="80px">
      <el-form-item label="版本号" required>
        <el-input v-model="addForm.version" placeholder="如 v2.1.0" />
      </el-form-item>

      <el-form-item label="标题" required>
        <el-input v-model="addForm.title" placeholder="请输入更新标题" />
      </el-form-item>

      <el-form-item label="类型">
        <el-select v-model="addForm.type" style="width: 100%">
          <el-option
            v-for="t in types.filter(t => t.id !== 'all')"
            :key="t.id"
            :label="t.icon + ' ' + t.name"
            :value="t.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="发布日期" required>
        <el-date-picker
          v-model="addForm.releaseDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
          value-format="YYYY-MM-DD"
        />
      </el-form-item>

      <el-form-item label="更新内容">
        <el-input
          v-model="addForm.content"
          type="textarea"
          :rows="6"
          placeholder="回车自动添加列表符号"
          @keydown="handleContentKeydown"
          @focus="handleContentFocus"
        />
      </el-form-item>

      <el-form-item label="重大更新">
        <el-switch v-model="addForm.isMajor" :active-value="1" :inactive-value="0" />
        <span class="switch-tip">标记为重大更新将会高亮显示</span>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleAdd">添加</el-button>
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
  background: rgba(0, 0, 0, 0.5);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 30px;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
  }

  .info {
    font-size: 14px;
    margin-bottom: 20px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      margin: 0 15px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #6b7280; }
      &:nth-child(2) .el-icon { background-color: #22c55e; }
      &:nth-child(3) .el-icon { background-color: #ef4444; }
    }
  }

  .version-badge {
    padding: 8px 20px;
    background: rgba(255, 255, 255, 0.15);
    backdrop-filter: blur(10px);
    border-radius: 20px;
    color: #fff;
    font-size: 14px;
    font-weight: 500;
  }
}

// 主体内容
.changelog-main {
  max-width: 900px;
  margin: 0 auto;
  padding: 40px 20px 80px;
}

// 筛选区域
.filter-section {
  margin-bottom: 50px;
}

.type-filter {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 24px;
  background: #fff;
  border-radius: 16px;
  box-shadow: $boxShadow;

  .type-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 10px 18px;
    border-radius: 25px;
    background: #f5f7fa;
    cursor: pointer;
    transition: all $move;

    .type-icon { font-size: 18px; }
    .type-name { font-size: 14px; color: #666; font-weight: 500; }

    &:hover {
      background: #e8f4ff;
      transform: translateY(-2px);
    }

    &.active {
      background: var(--type-color);
      box-shadow: 0 4px 15px rgba(0, 0, 0, 0.15);
      .type-name { color: #fff; }
    }
  }
}

// 浮动添加按钮
.float-add-btn {
  position: fixed;
  right: 40px;
  bottom: 80px;
  width: 56px;
  height: 56px;
  background: #6b7280;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(107, 114, 128, 0.4);
  transition: all $move;
  z-index: 100;

  .el-icon {
    font-size: 24px;
    color: #fff;
  }

  &:hover {
    transform: scale(1.1);
    box-shadow: 0 6px 25px rgba(107, 114, 128, 0.5);
  }
}

.year-filter {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
}

// 时间轴内容
.timeline-content {
  min-height: 300px;
}

.year-group {
  margin-bottom: 50px;
}

.year-title {
  text-align: center;
  margin-bottom: 30px;

  .year-badge {
    display: inline-block;
    padding: 12px 40px;
    background: #374151;
    color: #fff;
    font-size: 26px;
    font-weight: 700;
    border-radius: 35px;
    box-shadow: 0 4px 15px rgba(55, 65, 81, 0.3);
  }
}

// Element Plus 时间轴样式覆盖
:deep(.el-timeline) {
  padding-left: 10px;

  .el-timeline-item {
    padding-bottom: 30px;

    &:last-child {
      padding-bottom: 0;
    }
  }

  .el-timeline-item__node--large {
    width: 18px;
    height: 18px;
    left: -4px;
  }

  .el-timeline-item__tail {
    left: 4px;
    border-left-width: 3px;
  }

  .el-timeline-item__wrapper {
    padding-left: 30px;
  }
}

// 更新日志卡片
.changelog-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  border: 1px solid #f0f0f0;
  transition: all $move;

  &:hover {
    transform: translateX(5px);
    box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);
    border-color: #e0e0e0;
  }

  &.major {
    background: linear-gradient(135deg, #f0fdf4 0%, #fff 100%);
    border-left: 4px solid #22c55e;
  }

  .card-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
    flex-wrap: wrap;
  }

  .version-tag {
    display: inline-block;
    padding: 4px 12px;
    background: #374151;
    color: #fff;
    border-radius: 6px;
    font-size: 13px;
    font-weight: 600;
    font-family: 'Monaco', 'Menlo', monospace;
  }

  .type-tag {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 4px 12px;
    border-radius: 12px;
    font-size: 12px;
    font-weight: 600;
  }

  .date-tag {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 13px;
    color: #999;
    margin-left: auto;

    .el-icon { font-size: 14px; }
  }

  .star-icon {
    color: #22c55e;
    font-size: 18px;
    animation: twinkle 1.5s ease-in-out infinite;
  }

  .card-title {
    font-size: 17px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 12px;
    line-height: 1.5;
  }

  .card-content {
    font-size: 14px;
    color: #666;
    line-height: 1.8;

    :deep(p) {
      margin: 0 0 8px;
    }

    :deep(li) {
      margin: 6px 0;
      padding-left: 8px;
      position: relative;

      &::before {
        content: '•';
        position: absolute;
        left: -8px;
        color: #9ca3af;
      }
    }
  }

  .card-footer {
    margin-top: 16px;
    padding-top: 12px;
    border-top: 1px solid #f0f0f0;
  }

  .creator-info {
    display: flex;
    align-items: center;
    gap: 8px;

    .creator-avatar {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      object-fit: cover;
    }

    .creator-avatar-placeholder {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 12px;
      font-weight: 600;
    }

    .creator-name {
      font-size: 13px;
      color: #374151;
      font-weight: 500;
    }

    .creator-label {
      font-size: 12px;
      color: #9ca3af;
    }
  }
}

// 起点标记
.timeline-origin {
  text-align: center;
  padding-top: 30px;

  .origin-dot {
    width: 20px;
    height: 20px;
    background: linear-gradient(135deg, #6b7280 0%, #374151 100%);
    border-radius: 50%;
    margin: 0 auto 12px;
    box-shadow: 0 4px 15px rgba(107, 114, 128, 0.4);
  }

  span {
    font-size: 14px;
    color: #999;
    font-weight: 500;
  }
}

.switch-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #999;
}

@keyframes twinkle {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.6; transform: scale(1.1); }
}

// 响应式
@media (max-width: 768px) {
  .banner-box {
    .title {
      font-size: 28px;
      margin-bottom: 20px;
    }

    .info {
      font-size: 12px;

      span {
        margin: 0 8px;
      }
    }

    .version-badge {
      padding: 6px 16px;
      font-size: 12px;
    }
  }

  .changelog-main {
    padding: 20px 15px 60px;
  }

  .filter-section {
    margin-bottom: 30px;
  }

  .type-filter {
    padding: 16px;
    gap: 8px;

    .type-item {
      padding: 8px 12px;
      .type-icon { font-size: 16px; }
      .type-name { font-size: 12px; }
    }
  }

  .float-add-btn {
    right: 20px;
    bottom: 60px;
    width: 48px;
    height: 48px;

    .el-icon {
      font-size: 20px;
    }
  }

  .year-filter {
    gap: 6px;

    .el-button {
      padding: 6px 12px;
      font-size: 12px;
    }
  }

  .year-title .year-badge {
    font-size: 22px;
    padding: 10px 30px;
  }

  :deep(.el-timeline) {
    .el-timeline-item__wrapper {
      padding-left: 20px;
    }
  }

  .changelog-card {
    padding: 16px;

    .card-header {
      gap: 8px;
    }

    .version-tag {
      font-size: 12px;
      padding: 3px 10px;
    }

    .type-tag {
      font-size: 11px;
      padding: 3px 10px;
    }

    .date-tag {
      margin-left: 0;
      width: 100%;
      margin-top: 5px;
      font-size: 12px;
    }

    .card-title {
      font-size: 15px;
    }

    .card-content {
      font-size: 13px;
    }

    .card-footer {
      margin-top: 12px;
      padding-top: 10px;
    }

    .creator-info {
      .creator-avatar, .creator-avatar-placeholder {
        width: 20px;
        height: 20px;
        font-size: 10px;
      }

      .creator-name {
        font-size: 12px;
      }

      .creator-label {
        font-size: 11px;
      }
    }
  }

  .timeline-origin {
    padding-top: 20px;

    .origin-dot {
      width: 16px;
      height: 16px;
    }

    span {
      font-size: 12px;
    }
  }
}

// 对话框移动端适配
@media (max-width: 768px) {
  :deep(.el-dialog) {
    width: 95% !important;
    margin: 5vh auto !important;

    .el-dialog__header {
      padding: 15px;
    }

    .el-dialog__body {
      padding: 15px;
    }

    .el-dialog__footer {
      padding: 10px 15px 15px;
    }
  }

  :deep(.el-form-item) {
    margin-bottom: 15px;

    .el-form-item__label {
      font-size: 13px;
    }
  }

  .switch-tip {
    display: block;
    margin-left: 0;
    margin-top: 5px;
  }
}
</style>

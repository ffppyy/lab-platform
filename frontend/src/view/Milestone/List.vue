<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Calendar, Trophy, Plus, Clock, Document, Star } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { milestoneAPI, type Milestone } from '@/api/Milestone'

// Hero 背景图
const heroImage = 'https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=1600&q=80'

// 里程碑分类
const categories = [
  { id: 'all', name: '全部', icon: '📋', color: '#539dfd' },
  { id: 'award', name: '荣誉奖项', icon: '🏆', color: '#f59e0b' },
  { id: 'paper', name: '论文发表', icon: '📄', color: '#22c55e' },
  { id: 'project', name: '项目立项', icon: '🚀', color: '#8b5cf6' },
  { id: 'member', name: '人才培养', icon: '🎓', color: '#ec4899' },
  { id: 'event', name: '重大事件', icon: '⭐', color: '#06b6d4' },
]

const activeCategory = ref('all')
const activeYear = ref<number | null>(null)
const loading = ref(false)
const addDialogVisible = ref(false)
const submitting = ref(false)

// 数据
const milestones = ref<Milestone[]>([])
const years = ref<number[]>([])
const stats = ref({ total: 0, awards: 0, papers: 0, highlights: 0 })

// 添加表单
const addForm = ref({
  title: '',
  description: '',
  category: 'event',
  eventDate: '',
  icon: '⭐',
  isHighlight: 0
})

// 按年份分组
const groupedMilestones = computed(() => {
  const groups: Record<number, Milestone[]> = {}

  milestones.value.forEach(m => {
    const year = new Date(m.eventDate).getFullYear()
    if (!groups[year]) {
      groups[year] = []
    }
    groups[year].push(m)
  })

  return Object.entries(groups)
    .sort(([a], [b]) => Number(b) - Number(a))
    .map(([year, items]) => ({
      year: Number(year),
      items: items.sort((a, b) => new Date(b.eventDate).getTime() - new Date(a.eventDate).getTime())
    }))
})

// 获取里程碑列表
const fetchMilestones = async () => {
  loading.value = true
  try {
    const params: any = {}
    if (activeCategory.value !== 'all') {
      params.category = activeCategory.value
    }
    if (activeYear.value) {
      params.year = activeYear.value
    }

    const res = await milestoneAPI.getAllMilestones(params)
    if (res.code === 200) {
      milestones.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch milestones:', error)
  } finally {
    loading.value = false
  }
}

// 获取年份列表
const fetchYears = async () => {
  try {
    const res = await milestoneAPI.getAllYears()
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
    const res = await milestoneAPI.getStats()
    if (res.code === 200 && res.data) {
      stats.value.total = res.data.total || 0
      stats.value.highlights = res.data.highlights || 0
      const categoryStats = res.data.categoryStats || []
      stats.value.awards = categoryStats.find(c => c.category === 'award')?.count || 0
      stats.value.papers = categoryStats.find(c => c.category === 'paper')?.count || 0
    }
  } catch (error) {
    console.error('Failed to fetch stats:', error)
  }
}

// 添加里程碑
const handleAdd = async () => {
  if (!addForm.value.title || !addForm.value.eventDate) {
    ElMessage.warning('请填写必要信息')
    return
  }

  submitting.value = true
  try {
    const res = await milestoneAPI.addMilestone(addForm.value)
    if (res.code === 200) {
      ElMessage.success('添加成功')
      addDialogVisible.value = false
      resetAddForm()
      fetchMilestones()
      fetchStats()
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
    title: '',
    description: '',
    category: 'event',
    eventDate: '',
    icon: '⭐',
    isHighlight: 0
  }
}

// 获取分类颜色
const getCategoryColor = (categoryId: string) => {
  return categories.find(c => c.id === categoryId)?.color || '#539dfd'
}

// 获取分类名称
const getCategoryName = (categoryId: string) => {
  return categories.find(c => c.id === categoryId)?.name || '其他'
}

// 格式化日期
const formatDate = (dateStr: string) => {
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' })
}

// 获取图标
const getIcon = (milestone: Milestone) => {
  if (milestone.icon) return milestone.icon
  const cat = categories.find(c => c.id === milestone.category)
  return cat?.icon || '⭐'
}

onMounted(() => {
  fetchMilestones()
  fetchYears()
  fetchStats()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">📅 实验室大事记</div>
      <div class="info">
        <span><el-icon><Clock /></el-icon> {{ stats.total }} 个里程碑</span>
        <span><el-icon><Trophy /></el-icon> {{ stats.awards }} 项荣誉</span>
        <span><el-icon><Document /></el-icon> {{ stats.papers }} 篇论文</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="milestone-main">
    <!-- 筛选区域 -->
    <div class="filter-section">
      <!-- 分类筛选 -->
      <div class="category-filter">
        <div
          v-for="cat in categories"
          :key="cat.id"
          class="category-item"
          :class="{ active: activeCategory === cat.id }"
          @click="activeCategory = cat.id; fetchMilestones()"
        >
          <span class="cat-icon">{{ cat.icon }}</span>
          <span class="cat-name">{{ cat.name }}</span>
        </div>
      </div>

      <!-- 浮动添加按钮 -->
      <div class="float-add-btn" @click="addDialogVisible = true">
        <el-icon><Plus /></el-icon>
      </div>

      <!-- 年份筛选 -->
      <div class="year-filter" v-if="years.length > 0">
        <el-button
          :type="activeYear === null ? 'primary' : 'default'"
          round
          size="small"
          @click="activeYear = null; fetchMilestones()"
        >
          全部年份
        </el-button>
        <el-button
          v-for="year in years"
          :key="year"
          :type="activeYear === year ? 'primary' : 'default'"
          round
          size="small"
          @click="activeYear = year; fetchMilestones()"
        >
          {{ year }}
        </el-button>
      </div>
    </div>

    <!-- 时间轴内容 -->
    <div class="timeline-content" v-loading="loading">
      <div class="year-group" v-for="group in groupedMilestones" :key="group.year">
        <!-- 年份标题 -->
        <div class="year-title">
          <span class="year-badge">{{ group.year }}</span>
        </div>

        <!-- Element Plus 时间轴 -->
        <el-timeline>
          <el-timeline-item
            v-for="item in group.items"
            :key="item.id"
            :color="getCategoryColor(item.category)"
            size="large"
            :hollow="item.isHighlight !== 1"
          >
            <div class="milestone-card" :class="{ highlight: item.isHighlight === 1 }">
              <div class="card-header">
                <span class="milestone-icon">{{ getIcon(item) }}</span>
                <span class="category-tag" :style="{ background: getCategoryColor(item.category) + '15', color: getCategoryColor(item.category) }">
                  {{ getCategoryName(item.category) }}
                </span>
                <span class="date-tag">
                  <el-icon><Calendar /></el-icon>
                  {{ formatDate(item.eventDate) }}
                </span>
                <el-icon v-if="item.isHighlight === 1" class="star-icon"><Star /></el-icon>
              </div>
              <h3 class="card-title">{{ item.title }}</h3>
              <p class="card-desc" v-if="item.description">{{ item.description }}</p>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 空状态 -->
      <Empty info="暂无里程碑记录" v-if="!loading && milestones.length === 0" />

      <!-- 起点标记 -->
      <div class="timeline-origin" v-if="groupedMilestones.length > 0">
        <div class="origin-dot"></div>
        <span>实验室成立</span>
      </div>
    </div>
  </div>

  <!-- 添加对话框 -->
  <el-dialog v-model="addDialogVisible" title="添加里程碑" width="500px" destroy-on-close>
    <el-form :model="addForm" label-width="80px">
      <el-form-item label="标题" required>
        <el-input v-model="addForm.title" placeholder="请输入里程碑标题" />
      </el-form-item>

      <el-form-item label="描述">
        <el-input v-model="addForm.description" type="textarea" :rows="3" placeholder="请输入详细描述" />
      </el-form-item>

      <el-form-item label="分类">
        <el-select v-model="addForm.category" style="width: 100%">
          <el-option
            v-for="cat in categories.filter(c => c.id !== 'all')"
            :key="cat.id"
            :label="cat.icon + ' ' + cat.name"
            :value="cat.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="日期" required>
        <el-date-picker
          v-model="addForm.eventDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
          value-format="YYYY-MM-DD"
        />
      </el-form-item>

      <el-form-item label="高亮显示">
        <el-switch v-model="addForm.isHighlight" :active-value="1" :inactive-value="0" />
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
  background: rgba(0, 0, 0, 0.4);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 30px;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
  }

  .info {
    font-size: 14px;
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

      &:nth-child(1) .el-icon { background-color: #539dfd; }
      &:nth-child(2) .el-icon { background-color: #f5a630; }
      &:nth-child(3) .el-icon { background-color: #22c55e; }
    }
  }
}

// 主体内容
.milestone-main {
  max-width: 900px;
  margin: 0 auto;
  padding: 40px 20px 80px;
}

// 筛选区域
.filter-section {
  margin-bottom: 50px;
}

.category-filter {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 24px;
  background: #fff;
  border-radius: 16px;
  box-shadow: $boxShadow;

  .category-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 10px 18px;
    border-radius: 25px;
    background: #f5f7fa;
    cursor: pointer;
    transition: all $move;

    .cat-icon { font-size: 18px; }
    .cat-name { font-size: 14px; color: #666; font-weight: 500; }

    &:hover {
      background: #e8f4ff;
      transform: translateY(-2px);
    }

    &.active {
      background: $color;
      box-shadow: 0 4px 15px rgba(83, 157, 253, 0.3);
      .cat-name { color: #fff; }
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
  background: $color;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 4px 20px rgba(83, 157, 253, 0.4);
  transition: all $move;
  z-index: 100;

  .el-icon {
    font-size: 24px;
    color: #fff;
  }

  &:hover {
    transform: scale(1.1);
    box-shadow: 0 6px 25px rgba(83, 157, 253, 0.5);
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
    background: $color;
    color: #fff;
    font-size: 26px;
    font-weight: 700;
    border-radius: 35px;
    box-shadow: 0 4px 15px rgba(83, 157, 253, 0.3);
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

// 里程碑卡片
.milestone-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  border: 1px solid #f0f0f0;
  transition: all $move;

  &:hover {
    transform: translateX(5px);
    box-shadow: 0 8px 25px rgba(83, 157, 253, 0.12);
    border-color: #e0e0e0;
  }

  &.highlight {
    background: linear-gradient(135deg, #fffbeb 0%, #fff 100%);
    border-left: 4px solid #f59e0b;
  }

  .card-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
    flex-wrap: wrap;
  }

  .milestone-icon {
    font-size: 24px;
  }

  .category-tag {
    display: inline-block;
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
    color: #f59e0b;
    font-size: 18px;
    animation: twinkle 1.5s ease-in-out infinite;
  }

  .card-title {
    font-size: 17px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 8px;
    line-height: 1.5;
  }

  .card-desc {
    font-size: 14px;
    color: #666;
    line-height: 1.7;
    margin: 0;
  }
}

// 起点标记
.timeline-origin {
  text-align: center;
  padding-top: 30px;

  .origin-dot {
    width: 20px;
    height: 20px;
    background: linear-gradient(135deg, #f59e0b 0%, #ec4899 100%);
    border-radius: 50%;
    margin: 0 auto 12px;
    box-shadow: 0 4px 15px rgba(245, 158, 11, 0.4);
  }

  span {
    font-size: 14px;
    color: #999;
    font-weight: 500;
  }
}

@keyframes twinkle {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.6; transform: scale(1.1); }
}

// 响应式
@media (max-width: 768px) {
  .milestone-main {
    padding: 20px 15px 60px;
  }

  .category-filter {
    padding: 16px;
    gap: 8px;

    .category-item {
      padding: 8px 12px;
      .cat-icon { font-size: 16px; }
      .cat-name { font-size: 12px; }
    }

    .add-btn {
      width: 100%;
      margin-left: 0;
      margin-top: 10px;
    }
  }

  .year-title .year-badge {
    font-size: 22px;
    padding: 10px 30px;
  }

  .milestone-card {
    padding: 16px;

    .card-header {
      gap: 8px;
    }

    .milestone-icon {
      font-size: 20px;
    }

    .date-tag {
      margin-left: 0;
      width: 100%;
      margin-top: 5px;
    }

    .card-title {
      font-size: 15px;
    }
  }
}
</style>

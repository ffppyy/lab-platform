<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { TrendCharts, Document, User, Calendar, DataLine, PieChart, FolderOpened } from '@element-plus/icons-vue'
import {
  statsAPI,
  type OverviewStats,
  type YearlyPublicationStats,
  type MemberComposition,
  type ResearchDirections,
  type ActivityTrend,
  type RecentActivity
} from '@/api/Stats'

// Hero 背景图
const heroImage = 'https://4kwallpapers.com/images/walls/thumbs_2t/1653.jpg'

// 加载状态
const loading = ref(true)

// 图表 refs
const paperChartRef = ref<HTMLElement>()
const memberChartRef = ref<HTMLElement>()
const categoryChartRef = ref<HTMLElement>()
const contentChartRef = ref<HTMLElement>()
const trendChartRef = ref<HTMLElement>()

let paperChart: echarts.ECharts
let memberChart: echarts.ECharts
let categoryChart: echarts.ECharts
let contentChart: echarts.ECharts
let trendChart: echarts.ECharts

// API 数据
const overviewData = ref<OverviewStats | null>(null)
const publicationYearlyData = ref<YearlyPublicationStats[]>([])
const memberCompositionData = ref<MemberComposition[]>([])
const researchDirectionsData = ref<ResearchDirections | null>(null)
const activityTrendData = ref<ActivityTrend | null>(null)
const recentActivities = ref<RecentActivity[]>([])

// 统计卡片数据（从API数据计算）
const statsCards = ref([
  { title: '论文总数', value: 0, icon: '📄', color: '#539dfd', desc: '累计发表' },
  { title: '成员总数', value: 0, icon: '👥', color: '#22c55e', desc: '全部成员' },
  { title: '获奖数量', value: 0, icon: '🏆', color: '#f59e0b', desc: '累计荣誉' },
  { title: '项目数量', value: 0, icon: '🚀', color: '#8b5cf6', desc: '累计项目' },
])

// 加载所有统计数据
const loadAllStats = async () => {
  loading.value = true
  try {
    // 并行请求所有数据
    const [overview, yearlyPubs, memberComp, researchDirs, activityTrend, activities] = await Promise.all([
      statsAPI.getOverview(),
      statsAPI.getPublicationYearlyStats(),
      statsAPI.getMemberComposition(),
      statsAPI.getResearchDirections(),
      statsAPI.getActivityTrend(),
      statsAPI.getRecentActivities()
    ])

    // 更新数据
    overviewData.value = overview.data
    publicationYearlyData.value = yearlyPubs.data || []
    memberCompositionData.value = memberComp.data || []
    researchDirectionsData.value = researchDirs.data
    activityTrendData.value = activityTrend.data
    recentActivities.value = activities.data || []

    // 更新统计卡片
    if (overview.data) {
      statsCards.value = [
        { title: '论文总数', value: overview.data.publicationCount, icon: '📄', color: '#539dfd', desc: '累计发表' },
        { title: '成员总数', value: overview.data.userCount, icon: '👥', color: '#22c55e', desc: '全部成员' },
        { title: '获奖数量', value: overview.data.awardCount, icon: '🏆', color: '#f59e0b', desc: '累计荣誉' },
        { title: '项目数量', value: overview.data.projectCount, icon: '🚀', color: '#8b5cf6', desc: '累计项目' },
      ]
    }

    // 初始化图表
    initPaperChart()
    initMemberChart()
    initCategoryChart()
    initContentChart()
    initTrendChart()
  } catch (error) {
    console.error('加载统计数据失败:', error)
  } finally {
    loading.value = false
  }
}

// 初始化论文统计图表
const initPaperChart = () => {
  if (!paperChartRef.value) return

  paperChart = echarts.init(paperChartRef.value)

  // 从API数据构建图表数据
  const years = publicationYearlyData.value.map(d => String(d.year))
  const journalData = publicationYearlyData.value.map(d => d.journal)
  const conferenceData = publicationYearlyData.value.map(d => d.conference)

  const option = {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#eee',
      textStyle: { color: '#333' }
    },
    legend: {
      data: ['期刊论文', '会议论文'],
      bottom: 0,
      textStyle: { color: '#666' },
      icon: 'roundRect'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: years.length > 0 ? years : ['暂无数据'],
      axisLine: { lineStyle: { color: '#e0e0e0' } },
      axisLabel: { color: '#666' }
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      splitLine: { lineStyle: { color: '#f0f0f0', type: 'dashed' } },
      axisLabel: { color: '#666' }
    },
    series: [
      {
        name: '期刊论文',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: journalData,
        lineStyle: { color: '#539dfd', width: 3 },
        itemStyle: { color: '#539dfd', borderWidth: 2, borderColor: '#fff' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(83, 157, 253, 0.35)' },
            { offset: 1, color: 'rgba(83, 157, 253, 0.05)' }
          ])
        }
      },
      {
        name: '会议论文',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: conferenceData,
        lineStyle: { color: '#22c55e', width: 3 },
        itemStyle: { color: '#22c55e', borderWidth: 2, borderColor: '#fff' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(34, 197, 94, 0.35)' },
            { offset: 1, color: 'rgba(34, 197, 94, 0.05)' }
          ])
        }
      }
    ]
  }

  paperChart.setOption(option)
}

// 初始化成员分布图表
const initMemberChart = () => {
  if (!memberChartRef.value) return

  memberChart = echarts.init(memberChartRef.value)

  // 颜色映射
  const colorMap: Record<string, string> = {
    '硕士研究生': '#539dfd',
    '博士研究生': '#8b5cf6',
    '教师': '#22c55e',
    '博士后': '#f59e0b'
  }

  // 从API数据构建饼图数据
  const pieData = memberCompositionData.value.map(item => ({
    value: item.value,
    name: item.name,
    itemStyle: { color: colorMap[item.name] || '#94a3b8' }
  }))

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}人 ({d}%)',
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#eee',
      textStyle: { color: '#333' }
    },
    legend: {
      bottom: '5%',
      left: 'center',
      textStyle: { color: '#666' }
    },
    series: [
      {
        name: '成员分布',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 18,
            fontWeight: 'bold'
          }
        },
        labelLine: { show: false },
        data: pieData.length > 0 ? pieData : [{ value: 0, name: '暂无数据' }]
      }
    ]
  }

  memberChart.setOption(option)
}

// 初始化研究方向分布图表
const initCategoryChart = () => {
  if (!categoryChartRef.value) return

  categoryChart = echarts.init(categoryChartRef.value)

  // 从API数据构建雷达图数据
  const indicators = researchDirectionsData.value?.indicators || []
  const values = researchDirectionsData.value?.values || []
  const maxValue = Math.max(...values, 10)

  const option = {
    tooltip: {
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#eee',
      textStyle: { color: '#333' }
    },
    radar: {
      indicator: indicators.length > 0
        ? indicators.map(name => ({ name, max: Math.ceil(maxValue * 1.2) }))
        : [{ name: '暂无数据', max: 100 }],
      axisName: {
        color: '#666',
        fontSize: 12
      },
      splitArea: {
        areaStyle: {
          color: ['rgba(83, 157, 253, 0.02)', 'rgba(83, 157, 253, 0.04)']
        }
      }
    },
    series: [
      {
        name: '研究方向',
        type: 'radar',
        data: [
          {
            value: values.length > 0 ? values : [0],
            name: '论文数量',
            areaStyle: {
              color: new echarts.graphic.RadialGradient(0.5, 0.5, 1, [
                { offset: 0, color: 'rgba(83, 157, 253, 0.4)' },
                { offset: 1, color: 'rgba(83, 157, 253, 0.1)' }
              ])
            },
            lineStyle: { color: '#539dfd', width: 2 },
            itemStyle: { color: '#539dfd' }
          }
        ]
      }
    ]
  }

  categoryChart.setOption(option)
}

// 初始化平台内容统计图表
const initContentChart = () => {
  if (!contentChartRef.value || !overviewData.value) return

  contentChart = echarts.init(contentChartRef.value)

  const data = [
    { value: overviewData.value.documentCount || 0, name: '知识文档', itemStyle: { color: '#539dfd' } },
    { value: overviewData.value.momentCount || 0, name: '动态发布', itemStyle: { color: '#22c55e' } },
    { value: overviewData.value.photoCount || 0, name: '相册照片', itemStyle: { color: '#f59e0b' } },
    { value: overviewData.value.milestoneCount || 0, name: '大事记录', itemStyle: { color: '#8b5cf6' } },
  ]

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)',
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#eee',
      textStyle: { color: '#333' }
    },
    legend: {
      bottom: '5%',
      left: 'center',
      textStyle: { color: '#666' }
    },
    series: [
      {
        name: '内容分布',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 18,
            fontWeight: 'bold'
          }
        },
        labelLine: { show: false },
        data: data
      }
    ]
  }

  contentChart.setOption(option)
}

// 初始化趋势图表
const initTrendChart = () => {
  if (!trendChartRef.value) return

  trendChart = echarts.init(trendChartRef.value)

  // 从API数据获取趋势数据
  const months = activityTrendData.value?.months || ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']
  const documentReads = activityTrendData.value?.documentReads || []
  const momentPosts = activityTrendData.value?.momentPosts || []
  const docContributions = activityTrendData.value?.docContributions || []

  const option = {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#eee',
      textStyle: { color: '#333' }
    },
    legend: {
      data: ['文档阅读', '动态发布', '知识库贡献'],
      bottom: 0,
      textStyle: { color: '#666' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: months,
      axisLine: { lineStyle: { color: '#e0e0e0' } },
      axisLabel: { color: '#666' }
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      splitLine: { lineStyle: { color: '#f0f0f0' } },
      axisLabel: { color: '#666' }
    },
    series: [
      {
        name: '文档阅读',
        type: 'line',
        smooth: true,
        data: documentReads,
        lineStyle: { color: '#539dfd', width: 3 },
        itemStyle: { color: '#539dfd' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(83, 157, 253, 0.3)' },
            { offset: 1, color: 'rgba(83, 157, 253, 0.05)' }
          ])
        }
      },
      {
        name: '动态发布',
        type: 'line',
        smooth: true,
        data: momentPosts,
        lineStyle: { color: '#22c55e', width: 3 },
        itemStyle: { color: '#22c55e' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(34, 197, 94, 0.3)' },
            { offset: 1, color: 'rgba(34, 197, 94, 0.05)' }
          ])
        }
      },
      {
        name: '知识库贡献',
        type: 'line',
        smooth: true,
        data: docContributions,
        lineStyle: { color: '#f59e0b', width: 3 },
        itemStyle: { color: '#f59e0b' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(245, 158, 11, 0.3)' },
            { offset: 1, color: 'rgba(245, 158, 11, 0.05)' }
          ])
        }
      }
    ]
  }

  trendChart.setOption(option)
}

// 窗口resize处理
const handleResize = () => {
  paperChart?.resize()
  memberChart?.resize()
  categoryChart?.resize()
  contentChart?.resize()
  trendChart?.resize()
}

onMounted(() => {
  loadAllStats()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  paperChart?.dispose()
  memberChart?.dispose()
  categoryChart?.dispose()
  contentChart?.dispose()
  trendChart?.dispose()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">数据统计</div>
      <div class="info">
        <span><el-icon><DataLine /></el-icon> 实时数据</span>
        <span><el-icon><TrendCharts /></el-icon> 趋势分析</span>
        <span><el-icon><PieChart /></el-icon> 深度洞察</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="stats-page">
    <!-- 装饰性背景 -->
    <div class="page-bg-decor">
      <div class="floating-shape shape-1"></div>
      <div class="floating-shape shape-2"></div>
    </div>

    <div class="stats-main" v-loading="loading" element-loading-text="加载统计数据...">
      <!-- 统计卡片 -->
      <section class="stats-section">
        <div class="section-header">
          <span class="section-badge">Overview</span>
          <h2 class="section-title">数据概览</h2>
        </div>

        <div class="stats-cards">
          <div
            v-for="(card, index) in statsCards"
            :key="card.title"
            class="stat-card"
            :style="{ animationDelay: `${index * 0.1}s` }"
          >
            <div class="card-icon" :style="{ background: card.color + '15' }">
              <span>{{ card.icon }}</span>
            </div>
            <div class="card-content">
              <div class="card-value">{{ card.value }}</div>
              <div class="card-title">{{ card.title }}</div>
              <div class="card-desc">{{ card.desc }}</div>
            </div>
            <div class="card-decoration" :style="{ background: card.color }"></div>
          </div>
        </div>
      </section>

      <!-- 图表区域 -->
      <section class="charts-section">
        <div class="section-header">
          <span class="section-badge">Analytics</span>
          <h2 class="section-title">数据分析</h2>
        </div>

        <div class="charts-grid">
          <!-- 论文统计 -->
          <div class="chart-card" style="animation-delay: 0s">
            <div class="card-header">
              <div class="header-left">
                <el-icon class="header-icon"><Document /></el-icon>
                <h3>论文发表趋势</h3>
              </div>
              <el-tag size="small" effect="plain">年度统计</el-tag>
            </div>
            <div class="chart-container" ref="paperChartRef"></div>
          </div>

          <!-- 成员分布 -->
          <div class="chart-card" style="animation-delay: 0.1s">
            <div class="card-header">
              <div class="header-left">
                <el-icon class="header-icon"><User /></el-icon>
                <h3>成员构成分布</h3>
              </div>
              <el-tag size="small" effect="plain" type="success">当前数据</el-tag>
            </div>
            <div class="chart-container" ref="memberChartRef"></div>
          </div>

          <!-- 研究方向 -->
          <div class="chart-card" style="animation-delay: 0.2s">
            <div class="card-header">
              <div class="header-left">
                <el-icon class="header-icon"><TrendCharts /></el-icon>
                <h3>研究方向分布</h3>
              </div>
              <el-tag size="small" effect="plain" type="warning">论文数量</el-tag>
            </div>
            <div class="chart-container" ref="categoryChartRef"></div>
          </div>

          <!-- 平台内容统计 -->
          <div class="chart-card" style="animation-delay: 0.3s">
            <div class="card-header">
              <div class="header-left">
                <el-icon class="header-icon"><FolderOpened /></el-icon>
                <h3>平台内容统计</h3>
              </div>
              <el-tag size="small" effect="plain" type="info">内容分布</el-tag>
            </div>
            <div class="chart-container" ref="contentChartRef"></div>
          </div>
        </div>

        <!-- 活跃度趋势 - 单独一行 -->
        <div class="trend-card" style="animation-delay: 0.4s">
          <div class="card-header">
            <div class="header-left">
              <el-icon class="header-icon"><Calendar /></el-icon>
              <h3>平台活跃度趋势</h3>
            </div>
            <el-tag size="small" effect="plain">{{ new Date().getFullYear() }}年度</el-tag>
          </div>
          <div class="chart-container tall" ref="trendChartRef"></div>
        </div>
      </section>

      <!-- 最近动态 -->
      <section class="activity-section">
        <div class="section-header">
          <span class="section-badge">Recent</span>
          <h2 class="section-title">最近动态</h2>
        </div>

        <div class="activity-list">
          <div
            v-for="(activity, index) in recentActivities"
            :key="index"
            class="activity-item"
            :style="{ animationDelay: `${index * 0.05}s` }"
          >
            <span class="activity-icon">{{ activity.icon }}</span>
            <div class="activity-content">
              <span class="activity-title">{{ activity.title }}</span>
              <span class="activity-time">{{ activity.time }}</span>
            </div>
          </div>
          <div v-if="recentActivities.length === 0" class="activity-empty">
            暂无最近动态
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// ==================== 动画定义 ====================
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes float {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-20px) rotate(5deg);
  }
}

// ==================== Banner 样式 ====================
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);

  .title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin-bottom: 30px;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
    letter-spacing: 4px;
  }

  .info {
    font-size: 14px;
    span {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      margin: 0 16px;
      color: #fff;
      font-weight: 500;

      .el-icon {
        padding: 8px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #539dfd; }
      &:nth-child(2) .el-icon { background-color: #f59e0b; }
      &:nth-child(3) .el-icon { background-color: #22c55e; }
    }
  }
}

// ==================== 页面主体 ====================
.stats-page {
  position: relative;
  background: linear-gradient(180deg, #fafbfc 0%, #fff 100%);
  min-height: 100vh;
}

.page-bg-decor {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;

  .floating-shape {
    position: absolute;
    border-radius: 50%;
    background: linear-gradient(135deg, rgba($color, 0.06) 0%, rgba($color, 0.02) 100%);
    animation: float 10s ease-in-out infinite;

    &.shape-1 {
      width: 500px;
      height: 500px;
      top: 100px;
      right: -150px;
    }

    &.shape-2 {
      width: 400px;
      height: 400px;
      bottom: 200px;
      left: -100px;
      animation-delay: -5s;
    }
  }
}

.stats-main {
  position: relative;
  max-width: 1200px;
  margin: 0 auto;
  padding: 60px 20px 80px;
  z-index: 1;
}

// ==================== 通用样式 ====================
.section-header {
  text-align: center;
  margin-bottom: 40px;
}

.section-badge {
  display: inline-block;
  padding: 6px 16px;
  background: rgba($color, 0.1);
  color: $color;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1px;
  text-transform: uppercase;
  border-radius: 20px;
  margin-bottom: 12px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: $textColor;
  margin: 0;
  letter-spacing: 2px;
  transition: color $move;
}

// ==================== 统计卡片 ====================
.stats-section {
  margin-bottom: 60px;
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;

  @media (max-width: 1000px) {
    grid-template-columns: repeat(2, 1fr);
  }

  @media (max-width: 600px) {
    grid-template-columns: 1fr;
  }
}

.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 28px;
  background: #fff;
  border-radius: 20px;
  border: 1px solid rgba($borderColor, 0.5);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.6s ease-out both;
  overflow: hidden;

  &:hover {
    transform: translateY(-6px);
    box-shadow: 0 20px 40px rgba($color, 0.12);
    border-color: rgba($color, 0.2);

    .card-icon {
      transform: scale(1.1) rotate(5deg);
    }

    .card-decoration {
      transform: translateX(0);
    }
  }

  .card-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 18px;
    font-size: 28px;
    flex-shrink: 0;
    transition: transform 0.4s ease;
  }

  .card-content {
    flex: 1;

    .card-value {
      font-size: 32px;
      font-weight: 700;
      color: $textColor;
      line-height: 1.2;
      transition: color $move;
    }

    .card-title {
      font-size: 15px;
      color: #666;
      margin-top: 6px;
      font-weight: 500;
    }

    .card-desc {
      font-size: 12px;
      color: #999;
      margin-top: 2px;
    }
  }

  .card-decoration {
    position: absolute;
    top: 0;
    right: 0;
    width: 4px;
    height: 100%;
    transform: translateX(4px);
    transition: transform 0.4s ease;
    border-radius: 0 20px 20px 0;
  }
}

// ==================== 图表区域 ====================
.charts-section {
  margin-bottom: 60px;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  margin-bottom: 20px;

  @media (max-width: 900px) {
    grid-template-columns: 1fr;
  }
}

.chart-card, .trend-card {
  background: #fff;
  border-radius: 20px;
  border: 1px solid rgba($borderColor, 0.5);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  padding: 24px;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.6s ease-out both;

  &:hover {
    box-shadow: 0 12px 30px rgba($color, 0.1);
    border-color: rgba($color, 0.15);
  }

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    .header-left {
      display: flex;
      align-items: center;
      gap: 10px;

      .header-icon {
        font-size: 22px;
        color: $color;
      }

      h3 {
        font-size: 16px;
        font-weight: 600;
        color: $textColor;
        margin: 0;
        transition: color $move;
      }
    }
  }

  .chart-container {
    width: 100%;
    height: 280px;

    &.tall {
      height: 320px;
    }
  }
}

// ==================== 最近动态 ====================
.activity-section {
  .activity-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;

    @media (max-width: 800px) {
      grid-template-columns: 1fr;
    }
  }

  .activity-item {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 20px;
    background: #fff;
    border-radius: 16px;
    border: 1px solid rgba($borderColor, 0.5);
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.03);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    animation: fadeInUp 0.6s ease-out both;

    &:hover {
      transform: translateX(6px);
      background: linear-gradient(135deg, rgba($color, 0.03) 0%, rgba($color, 0.01) 100%);
      border-color: rgba($color, 0.15);
    }

    .activity-icon {
      font-size: 28px;
      flex-shrink: 0;
    }

    .activity-content {
      flex: 1;
      display: flex;
      justify-content: space-between;
      align-items: center;
      min-width: 0;

      @media (max-width: 500px) {
        flex-direction: column;
        align-items: flex-start;
        gap: 6px;
      }

      .activity-title {
        font-size: 14px;
        color: $textColor;
        font-weight: 500;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        transition: color $move;
      }

      .activity-time {
        font-size: 12px;
        color: #999;
        flex-shrink: 0;
        margin-left: 12px;

        @media (max-width: 500px) {
          margin-left: 0;
        }
      }
    }
  }

  .activity-empty {
    grid-column: span 2;
    text-align: center;
    padding: 40px;
    color: #999;
    font-size: 14px;

    @media (max-width: 800px) {
      grid-column: span 1;
    }
  }
}

// ==================== 暗色模式适配 ====================
:global(.dark) {
  .stats-page {
    background: linear-gradient(180deg, #1a1a2e 0%, #0f172a 100%);
  }

  .page-bg-decor .floating-shape {
    background: linear-gradient(135deg, rgba($color, 0.1) 0%, rgba($color, 0.03) 100%);
  }

  .stat-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba(255, 255, 255, 0.05);
      border-color: rgba($color, 0.3);
    }
  }

  .chart-card, .trend-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba(255, 255, 255, 0.05);
    }
  }

  .activity-item {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba($color, 0.08);
    }
  }
}
</style>

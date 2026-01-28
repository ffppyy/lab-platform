<script setup lang='ts'>
import { ArrowRight, Refresh } from '@element-plus/icons-vue'
import { useConfigStore } from '@/stores/Config'
import { statsAPI } from '@/api/Stats'
import { announcementAPI, type Announcement } from '@/api/Announcement'

const store = useConfigStore()
const { layout } = storeToRefs(store)

// 使用默认值，确保首页 Swiper 显示
const swiperText = ref<string[]>(store.layout.swiperText || ['欢迎来到实验室平台', '探索 · 创新 · 协作'])

// 页面加载动画状态
const isLoaded = ref(false)

// 实验室功能模块 - 添加渐变色彩
const labModules = [
  { name: "星际空间", icon: "🌌", url: "/lab/space", desc: "探索实验室成员的星球", gradient: "linear-gradient(135deg, #667eea 0%, #764ba2 100%)" },
  { name: "知识库", icon: "📚", url: "/lab/docs", desc: "共享学习资料与文档", gradient: "linear-gradient(135deg, #f093fb 0%, #f5576c 100%)" },
  { name: "动态墙", icon: "📝", url: "/lab/moments", desc: "分享日常与心得体会", gradient: "linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)" },
  { name: "论文成果", icon: "📄", url: "/lab/publications", desc: "展示学术研究成果", gradient: "linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)" },
  { name: "名人堂", icon: "🏆", url: "/lab/hall-of-fame", desc: "历届优秀毕业生风采", gradient: "linear-gradient(135deg, #fa709a 0%, #fee140 100%)" },
  { name: "匿名树洞", icon: "🕳️", url: "/lab/treehole", desc: "倾诉心事的秘密角落", gradient: "linear-gradient(135deg, #a8edea 0%, #fed6e3 100%)" },
]

// 快捷入口
const quickLinks = [
  { name: "实验室相册", icon: "📸", url: "/lab/photos" },
  { name: "大事记", icon: "📅", url: "/lab/milestones" },
  { name: "数据统计", icon: "📊", url: "/lab/stats" },
  { name: "资源导航", icon: "🔗", url: "/lab/links" },
  { name: "生日祝福", icon: "🎂", url: "/lab/birthday" },
  { name: "AI助手", icon: "🤖", url: "/lab/ai-chat" },
]

// 站点运行时间
const siteStartDate = ref<Date | null>(null)
const runningTime = ref({ years: 0, months: 0, days: 0, hours: 0, minutes: 0, seconds: 0 })

const calcRunningTime = () => {
  if (!siteStartDate.value) return

  const now = new Date()
  const diff = now.getTime() - siteStartDate.value.getTime()

  const seconds = Math.floor(diff / 1000) % 60
  const minutes = Math.floor(diff / (1000 * 60)) % 60
  const hours = Math.floor(diff / (1000 * 60 * 60)) % 24

  let years = now.getFullYear() - siteStartDate.value.getFullYear()
  let months = now.getMonth() - siteStartDate.value.getMonth()
  let days = now.getDate() - siteStartDate.value.getDate()

  if (days < 0) {
    months--
    const lastMonth = new Date(now.getFullYear(), now.getMonth(), 0)
    days += lastMonth.getDate()
  }
  if (months < 0) {
    years--
    months += 12
  }

  runningTime.value = { years, months, days, hours, minutes, seconds }
}

// 站点统计数据
const siteStats = ref({
  userCount: 0,
  documentCount: 0,
  publicationCount: 0,
  momentCount: 0
})

// 获取站点统计
const fetchSiteStats = async () => {
  try {
    const res: any = await statsAPI.getOverview()
    if (res.code === 200) {
      siteStats.value = {
        userCount: res.data.userCount || 0,
        documentCount: res.data.documentCount || 0,
        publicationCount: res.data.publicationCount || 0,
        momentCount: res.data.momentCount || 0
      }
      // 获取建站日期
      if (res.data.siteStartDate) {
        siteStartDate.value = new Date(res.data.siteStartDate)
        calcRunningTime()
      }
    }
  } catch (e) {
    console.error('获取站点统计失败', e)
  }
}

// 公告数据
const announcements = ref<Announcement[]>([])

// 获取公告
const fetchAnnouncements = async () => {
  try {
    const res: any = await announcementAPI.getHomeAnnouncements(5)
    if (res.code === 200) {
      announcements.value = res.data || []
    }
  } catch (e) {
    console.error('获取公告失败', e)
  }
}

// 格式化公告时间
const formatAnnouncementTime = (dateStr: string) => {
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  if (days < 30) return `${Math.floor(days / 7)}周前`
  if (days < 365) return `${Math.floor(days / 30)}个月前`
  return `${Math.floor(days / 365)}年前`
}

// 随机推荐模块
const randomModules = ref<typeof labModules>([])
const isRefreshing = ref(false)
const refreshRandom = () => {
  isRefreshing.value = true
  setTimeout(() => {
    const shuffled = [...labModules, ...quickLinks].sort(() => Math.random() - 0.5)
    randomModules.value = shuffled.slice(0, 4)
    isRefreshing.value = false
  }, 300)
}

// 定时器引用
let runningTimeTimer: number | null = null

onMounted(async () => {
  refreshRandom()
  // 先获取站点统计（包含建站日期）
  await fetchSiteStats()
  fetchAnnouncements()
  // 每秒更新运行时间（显示实时秒数）
  runningTimeTimer = window.setInterval(calcRunningTime, 1000)
  // 触发入场动画
  setTimeout(() => {
    isLoaded.value = true
  }, 100)
})

onUnmounted(() => {
  if (runningTimeTimer) {
    clearInterval(runningTimeTimer)
  }
})
</script>

<template>
  <!-- 首页 Banner -->
  <Swiper :data="swiperText" :src="layout.swiperImage"></Swiper>

  <!-- 主内容区：左右布局 -->
  <div class="home-main" :class="{ 'is-loaded': isLoaded }">
    <div class="home-container">
      <!-- 左侧主内容 -->
      <div class="home-left">
        <!-- 核心功能 -->
        <section class="card-section modules-section" :style="{ '--delay': '0.1s' }">
          <div class="section-header">
            <div class="section-title-wrapper">
              <span class="section-icon">🚀</span>
              <h2 class="section-title">核心功能</h2>
            </div>
            <span class="section-subtitle">探索实验室的各项服务</span>
          </div>
          <div class="modules-grid">
            <RouterLink
              v-for="(item, index) in labModules"
              :key="item.name"
              :to="item.url"
              class="module-card"
              :style="{ '--index': index, '--gradient': item.gradient }"
            >
              <div class="module-glow"></div>
              <div class="module-icon-wrapper">
                <span class="module-icon">{{ item.icon }}</span>
              </div>
              <div class="module-info">
                <span class="module-name">{{ item.name }}</span>
                <span class="module-desc">{{ item.desc }}</span>
              </div>
              <div class="module-arrow-wrapper">
                <el-icon class="module-arrow"><ArrowRight /></el-icon>
              </div>
            </RouterLink>
          </div>
        </section>

        <!-- 快捷入口 -->
        <section class="card-section quick-section" :style="{ '--delay': '0.2s' }">
          <div class="section-header">
            <div class="section-title-wrapper">
              <span class="section-icon">⚡</span>
              <h2 class="section-title">快捷入口</h2>
            </div>
            <span class="section-subtitle">常用功能一键直达</span>
          </div>
          <div class="quick-grid">
            <RouterLink
              v-for="item in quickLinks"
              :key="item.name"
              :to="item.url"
              class="quick-item"
            >
              <span class="quick-icon">{{ item.icon }}</span>
              <span class="quick-name">{{ item.name }}</span>
            </RouterLink>
          </div>
        </section>
      </div>

      <!-- 右侧边栏 -->
      <div class="home-right">
        <!-- 站点信息卡片 -->
        <div class="sidebar-card site-info-card" :style="{ '--delay': '0.15s' }">
          <div class="card-header">
            <span class="card-title">🔬 站点信息</span>
          </div>
          <div class="running-time-display">
            <div class="time-label">已稳定运行</div>
            <div class="time-numbers">
              <div class="time-block">
                <span class="time-value">{{ runningTime.years }}</span>
                <span class="time-unit">年</span>
              </div>
              <div class="time-block">
                <span class="time-value">{{ runningTime.months }}</span>
                <span class="time-unit">月</span>
              </div>
              <div class="time-block">
                <span class="time-value">{{ runningTime.days }}</span>
                <span class="time-unit">天</span>
              </div>
            </div>
            <div class="time-seconds">
              <span class="seconds-value">{{ String(runningTime.hours).padStart(2, '0') }}:{{ String(runningTime.minutes).padStart(2, '0') }}:{{ String(runningTime.seconds).padStart(2, '0') }}</span>
            </div>
          </div>
          <div class="site-stats">
            <div class="stat-item">
              <span class="stat-icon">👥</span>
              <div class="stat-content">
                <span class="stat-value">{{ siteStats.userCount }}</span>
                <span class="stat-label">实验室成员</span>
              </div>
            </div>
            <div class="stat-item">
              <span class="stat-icon">📄</span>
              <div class="stat-content">
                <span class="stat-value">{{ siteStats.documentCount }}</span>
                <span class="stat-label">知识文档</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 公告卡片 -->
        <div class="sidebar-card announcement-card" :style="{ '--delay': '0.25s' }">
          <div class="card-header">
            <span class="card-title">📢 公告</span>
          </div>
          <div class="announcement-list" v-if="announcements.length > 0">
            <div
              v-for="(item, index) in announcements"
              :key="item.id"
              class="announcement-item"
              :class="{ 'is-top': item.isTop }"
              :style="{ '--index': index }"
            >
              <span class="announcement-badge" v-if="item.isTop">置顶</span>
              <span class="announcement-dot" v-else></span>
              <span class="announcement-text">{{ item.content }}</span>
              <span class="announcement-time" v-if="!item.isTop">{{ formatAnnouncementTime(item.createdAt) }}</span>
            </div>
          </div>
          <div class="announcement-empty" v-else>
            <span>暂无公告</span>
          </div>
        </div>

        <!-- 随机推荐 -->
        <div class="sidebar-card random-card" :style="{ '--delay': '0.35s' }">
          <div class="card-header">
            <span class="card-title">🎲 随机推荐</span>
            <button class="refresh-btn" :class="{ 'is-spinning': isRefreshing }" @click="refreshRandom">
              <el-icon><Refresh /></el-icon>
              <span>换一批</span>
            </button>
          </div>
          <div class="random-list" :class="{ 'is-refreshing': isRefreshing }">
            <RouterLink
              v-for="(item, index) in randomModules"
              :key="item.name"
              :to="item.url"
              class="random-item"
              :style="{ '--index': index }"
            >
              <span class="random-icon">{{ item.icon }}</span>
              <span class="random-name">{{ item.name }}</span>
              <el-icon class="random-arrow"><ArrowRight /></el-icon>
            </RouterLink>
          </div>
        </div>

        <!-- 友情提示 -->
        <div class="sidebar-card tip-card" :style="{ '--delay': '0.45s' }">
          <div class="tip-content">
            <div class="tip-icon-wrapper">
              <span class="tip-icon">💡</span>
            </div>
            <div class="tip-text-wrapper">
              <p class="tip-text">让科研更有温度</p>
              <p class="tip-text">让协作更加高效</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// 入场动画关键帧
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

@keyframes scaleIn {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@keyframes shimmer {
  0% { background-position: -200% 0; }
  100% { background-position: 200% 0; }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-4px); }
}

// 主内容区
.home-main {
  padding: 40px 20px 80px;
  background: #fafbfc;
  min-height: calc(100vh - 400px);
  position: relative;
}

.home-container {
  display: flex;
  gap: 28px;
  max-width: $w;
  margin: 0 auto;
  position: relative;
}

// 左侧主内容
.home-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 28px;
}

// 右侧边栏
.home-right {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

// 通用卡片区块
.card-section {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  border: 1px solid $borderColor;
  opacity: 0;
  transform: translateY(20px);
  transition: box-shadow 0.3s ease;

  .is-loaded & {
    animation: fadeInUp 0.6s ease forwards;
    animation-delay: var(--delay, 0s);
  }

  &:hover {
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  }
}

.section-header {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;

  .section-title-wrapper {
    display: flex;
    align-items: center;
    gap: 8px;

    .section-icon {
      font-size: 20px;
      line-height: 1;
    }

    .section-title {
      font-size: 18px;
      font-weight: 600;
      color: $textColor;
      margin: 0;
    }
  }

  .section-subtitle {
    font-size: 13px;
    color: #999;
  }
}

// 功能模块网格 - 增强卡片效果
.modules-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
}

.module-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  background: #fafbfc;
  border: 1px solid transparent;
  border-radius: 12px;
  text-decoration: none;
  transition: all 0.3s ease;
  overflow: hidden;

  // 光晕效果
  .module-glow {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: var(--gradient);
    opacity: 0;
    transition: opacity 0.3s ease;
    border-radius: 12px;
  }

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
    border-color: rgba(83, 157, 253, 0.2);

    .module-glow {
      opacity: 0.06;
    }

    .module-icon-wrapper {
      transform: scale(1.05);
    }

    .module-arrow-wrapper {
      opacity: 1;
      transform: translateX(0);
    }

    .module-name {
      color: $color;
    }
  }

  .module-icon-wrapper {
    position: relative;
    z-index: 1;
    width: 48px;
    height: 48px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #fff;
    border-radius: 12px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
    transition: transform 0.3s ease;
    flex-shrink: 0;

    .module-icon {
      font-size: 26px;
      line-height: 1;
    }
  }

  .module-info {
    position: relative;
    z-index: 1;
    flex: 1;
    min-width: 0;

    .module-name {
      display: block;
      font-size: 15px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 4px;
      transition: color 0.3s ease;
    }

    .module-desc {
      display: block;
      font-size: 12px;
      color: #999;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      line-height: 1.4;
    }
  }

  .module-arrow-wrapper {
    position: relative;
    z-index: 1;
    width: 26px;
    height: 26px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(83, 157, 253, 0.1);
    border-radius: 6px;
    opacity: 0;
    transform: translateX(-8px);
    transition: all 0.3s ease;
    flex-shrink: 0;

    .module-arrow {
      color: $color;
      font-size: 13px;
    }
  }
}

// 快捷入口 - 更有趣的交互
.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 20px 12px;
  background: #fafbfc;
  border-radius: 12px;
  text-decoration: none;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-2px);
    background: rgba(83, 157, 253, 0.08);

    .quick-icon {
      transform: scale(1.1);
    }

    .quick-name {
      color: $color;
    }
  }

  .quick-icon {
    font-size: 28px;
    line-height: 1;
    transition: transform 0.3s ease;
  }

  .quick-name {
    font-size: 13px;
    color: $textColor;
    font-weight: 500;
    transition: color 0.3s ease;
    text-align: center;
  }
}

// 侧边栏卡片
.sidebar-card {
  background: #fff;
  border-radius: 14px;
  padding: 18px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  border: 1px solid $borderColor;
  opacity: 0;
  transform: translateY(20px);
  transition: all 0.3s ease;

  .is-loaded & {
    animation: fadeInUp 0.6s ease forwards;
    animation-delay: var(--delay, 0s);
  }

  &:hover {
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 1px dashed $borderColor;

    .card-title {
      font-size: 15px;
      font-weight: 600;
      color: $textColor;
    }

    .refresh-btn {
      display: flex;
      align-items: center;
      gap: 4px;
      padding: 5px 10px;
      font-size: 12px;
      color: $color;
      background: rgba(83, 157, 253, 0.08);
      border: none;
      border-radius: 14px;
      cursor: pointer;
      transition: all 0.3s ease;

      .el-icon {
        font-size: 13px;
        transition: transform 0.3s ease;
      }

      &.is-spinning .el-icon {
        animation: spin 0.6s ease;
      }

      &:hover {
        background: rgba(83, 157, 253, 0.15);
      }
    }
  }
}

// 站点信息卡片 - 运行时间显示增强
.site-info-card {
  background: #fff;
  overflow: hidden;
  position: relative;
}

.running-time-display {
  text-align: center;
  padding: 16px 0 20px;
  position: relative;
  z-index: 1;

  .time-label {
    font-size: 13px;
    color: #888;
    margin-bottom: 12px;
    font-weight: 500;
  }

  .time-numbers {
    display: flex;
    justify-content: center;
    gap: 8px;
    margin-bottom: 10px;

    .time-block {
      display: flex;
      flex-direction: column;
      align-items: center;
      min-width: 48px;
      padding: 8px 12px;
      background: #f5f7fa;
      border-radius: 12px;

      .time-value {
        font-size: 24px;
        font-weight: 700;
        color: $textColor;
        line-height: 1.2;
        font-variant-numeric: tabular-nums;
      }

      .time-unit {
        font-size: 11px;
        color: #888;
        margin-top: 2px;
      }
    }
  }

  .time-seconds {
    .seconds-value {
      font-size: 14px;
      color: #999;
      font-family: 'SF Mono', 'Menlo', 'Monaco', monospace;
      font-variant-numeric: tabular-nums;
      letter-spacing: 0.05em;
    }
  }
}

.site-stats {
  display: flex;
  gap: 10px;
  padding-top: 14px;
  border-top: 1px solid $borderColor;

  .stat-item {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px;
    background: #f5f7fa;
    border-radius: 10px;

    .stat-icon {
      font-size: 16px;
      line-height: 1;
    }

    .stat-content {
      display: flex;
      flex-direction: column;

      .stat-value {
        font-size: 15px;
        font-weight: 600;
        color: $textColor;
        line-height: 1.2;
      }

      .stat-label {
        font-size: 11px;
        color: #999;
        margin-top: 2px;
      }
    }
  }
}

// 公告列表 - 增强样式
.announcement-list {
  display: flex;
  flex-direction: column;
  gap: 14px;

  .announcement-item {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 10px 12px;
    background: rgba(0, 0, 0, 0.01);
    border-radius: 10px;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(83, 157, 253, 0.04);
    }

    &.is-top {
      background: linear-gradient(135deg, rgba(83, 157, 253, 0.06) 0%, rgba(83, 157, 253, 0.02) 100%);
      border: 1px solid rgba(83, 157, 253, 0.1);
    }

    .announcement-badge {
      flex-shrink: 0;
      padding: 2px 8px;
      font-size: 10px;
      font-weight: 600;
      color: #fff;
      background: linear-gradient(135deg, $color 0%, #7bb8ff 100%);
      border-radius: 10px;
      margin-top: 1px;
    }

    .announcement-dot {
      width: 6px;
      height: 6px;
      background: $color;
      border-radius: 50%;
      margin-top: 6px;
      flex-shrink: 0;
      opacity: 0.6;
    }

    .announcement-text {
      flex: 1;
      font-size: 13px;
      color: $textColor;
      line-height: 1.5;
    }

    .announcement-time {
      font-size: 11px;
      color: #bbb;
      white-space: nowrap;
      flex-shrink: 0;
    }
  }
}

.announcement-empty {
  text-align: center;
  padding: 20px 0;
  color: #999;
  font-size: 13px;
}

// 随机推荐
.random-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  transition: opacity 0.3s ease;

  &.is-refreshing {
    opacity: 0.5;
  }

  .random-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    background: #fafbfc;
    border-radius: 10px;
    text-decoration: none;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(83, 157, 253, 0.08);

      .random-name {
        color: $color;
      }

      .random-arrow {
        opacity: 1;
        transform: translateX(0);
      }
    }

    .random-icon {
      font-size: 18px;
      line-height: 1;
    }

    .random-name {
      flex: 1;
      font-size: 13px;
      color: $textColor;
      transition: color 0.3s ease;
    }

    .random-arrow {
      font-size: 12px;
      color: $color;
      opacity: 0;
      transform: translateX(-6px);
      transition: all 0.3s ease;
    }
  }
}

// 提示卡片
.tip-card {
  background: rgba(83, 157, 253, 0.05);
  border-color: rgba(83, 157, 253, 0.12);

  .tip-content {
    display: flex;
    align-items: center;
    gap: 12px;

    .tip-icon-wrapper {
      width: 42px;
      height: 42px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: #fff;
      border-radius: 10px;
      flex-shrink: 0;

      .tip-icon {
        font-size: 22px;
        line-height: 1;
      }
    }

    .tip-text-wrapper {
      flex: 1;

      .tip-text {
        margin: 0;
        font-size: 13px;
        color: #666;
        line-height: 1.6;

        &:first-child {
          color: $color;
          font-weight: 500;
        }
      }
    }
  }
}

// 响应式
@media (max-width: 1100px) {
  .home-right {
    width: 280px;
  }

  .module-card {
    padding: 16px;

    .module-icon-wrapper {
      width: 44px;
      height: 44px;

      .module-icon {
        font-size: 24px;
      }
    }
  }
}

@media (max-width: 900px) {
  .home-container {
    flex-direction: column;
  }

  .home-right {
    width: 100%;
  }

  .modules-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
  }

  .site-stats {
    flex-direction: row;
  }
}

@media (max-width: 600px) {
  .home-main {
    padding: 20px 12px 100px;
  }

  .home-container {
    gap: 20px;
  }

  .home-left {
    gap: 20px;
  }

  .card-section {
    padding: 18px;
    border-radius: 14px;
  }

  .sidebar-card {
    border-radius: 14px;
    padding: 16px;
  }

  .modules-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .module-card {
    padding: 14px;
    gap: 12px;

    .module-icon-wrapper {
      width: 40px;
      height: 40px;

      .module-icon {
        font-size: 22px;
      }
    }

    .module-info {
      .module-name {
        font-size: 14px;
      }

      .module-desc {
        font-size: 12px;
      }
    }

    .module-arrow-wrapper {
      display: none;
    }
  }

  .quick-grid {
    grid-template-columns: repeat(3, 1fr);
    gap: 10px;
  }

  .quick-item {
    padding: 16px 10px;
    gap: 8px;

    .quick-icon {
      font-size: 26px;
    }

    .quick-name {
      font-size: 12px;
    }
  }

  .running-time-display {
    padding: 12px 0 16px;

    .time-numbers {
      gap: 6px;

      .time-block {
        min-width: 40px;
        padding: 6px 8px;

        .time-value {
          font-size: 20px;
        }

        .time-unit {
          font-size: 10px;
        }
      }
    }

    .time-seconds .seconds-value {
      font-size: 12px;
    }
  }

  .site-stats {
    gap: 8px;
    padding-top: 12px;

    .stat-item {
      padding: 10px;
      gap: 8px;

      .stat-icon {
        font-size: 16px;
      }

      .stat-content {
        .stat-value {
          font-size: 14px;
        }

        .stat-label {
          font-size: 10px;
        }
      }
    }
  }

  .announcement-list {
    gap: 10px;

    .announcement-item {
      padding: 8px 10px;
      gap: 8px;

      .announcement-text {
        font-size: 12px;
      }

      .announcement-time {
        font-size: 10px;
      }
    }
  }

  .random-list {
    gap: 8px;

    .random-item {
      padding: 10px 12px;

      .random-icon {
        font-size: 18px;
      }

      .random-name {
        font-size: 12px;
      }

      .random-arrow {
        display: none;
      }
    }
  }

  .tip-card {
    padding: 16px;

    .tip-content {
      gap: 12px;

      .tip-icon-wrapper {
        width: 40px;
        height: 40px;

        .tip-icon {
          font-size: 20px;
        }
      }

      .tip-text-wrapper .tip-text {
        font-size: 13px;
      }
    }
  }

  .section-header {
    margin-bottom: 16px;

    .section-title-wrapper {
      gap: 8px;

      .section-icon {
        font-size: 18px;
      }

      .section-title {
        font-size: 16px;
      }
    }

    .section-subtitle {
      font-size: 12px;
    }
  }

  .card-header {
    margin-bottom: 14px;
    padding-bottom: 12px;

    .card-title {
      font-size: 14px;
    }

    .refresh-btn {
      padding: 4px 10px;
      font-size: 11px;
    }
  }
}

@media (max-width: 400px) {
  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .random-list {
    grid-template-columns: 1fr;
  }
}

// 暗色模式
:global(.dark) {
  .home-main {
    background: #0f172a;
  }

  .card-section,
  .sidebar-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);
  }

  .module-card,
  .quick-item,
  .random-item {
    background: rgba(255, 255, 255, 0.03);

    &:hover {
      background: rgba(83, 157, 253, 0.1);
    }
  }

  .module-icon-wrapper {
    background: rgba(255, 255, 255, 0.05);
  }

  .site-info-card {
    background: rgba(255, 255, 255, 0.03);
  }

  .running-time-display .time-numbers .time-block {
    background: rgba(255, 255, 255, 0.05);
  }

  .site-stats .stat-item {
    background: rgba(255, 255, 255, 0.03);

    &:hover {
      background: rgba(255, 255, 255, 0.06);
    }
  }

  .tip-card {
    background: rgba(83, 157, 253, 0.08);
    border-color: rgba(83, 157, 253, 0.15);

    .tip-icon-wrapper {
      background: rgba(255, 255, 255, 0.05);
    }

    .tip-text {
      color: #aaa;

      &:first-child {
        color: #7bb8ff;
      }
    }
  }

  .announcement-item {
    background: rgba(255, 255, 255, 0.02);

    &:hover {
      background: rgba(83, 157, 253, 0.06);
    }

    &.is-top {
      background: rgba(83, 157, 253, 0.08);
      border-color: rgba(83, 157, 253, 0.15);
    }
  }
}
</style>

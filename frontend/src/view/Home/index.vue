<script setup lang='ts'>
import { ArrowRight } from '@element-plus/icons-vue'
import { useConfigStore } from '@/stores/Config'

const store = useConfigStore()
const { layout } = storeToRefs(store)

// 使用默认值，确保首页 Swiper 显示
const swiperText = ref<string[]>(store.layout.swiperText || ['欢迎来到实验室平台', '探索 · 创新 · 协作'])

// 实验室功能模块
const labModules = [
  {
    name: "星际空间",
    icon: "🌌",
    url: "/lab/space",
    desc: "探索实验室成员的星球",
    color: "#6366f1",
    gradient: "linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%)"
  },
  {
    name: "知识库",
    icon: "📚",
    url: "/lab/docs",
    desc: "共享学习资料与文档",
    color: "#0ea5e9",
    gradient: "linear-gradient(135deg, #0ea5e9 0%, #38bdf8 100%)"
  },
  {
    name: "动态墙",
    icon: "📝",
    url: "/lab/moments",
    desc: "分享日常与心得体会",
    color: "#ec4899",
    gradient: "linear-gradient(135deg, #ec4899 0%, #f472b6 100%)"
  },
  {
    name: "论文成果",
    icon: "📄",
    url: "/lab/publications",
    desc: "展示学术研究成果",
    color: "#14b8a6",
    gradient: "linear-gradient(135deg, #14b8a6 0%, #2dd4bf 100%)"
  },
  {
    name: "名人堂",
    icon: "🏆",
    url: "/lab/hall-of-fame",
    desc: "历届优秀毕业生风采",
    color: "#f59e0b",
    gradient: "linear-gradient(135deg, #f59e0b 0%, #fbbf24 100%)"
  },
  {
    name: "匿名树洞",
    icon: "🕳️",
    url: "/lab/treehole",
    desc: "倾诉心事的秘密角落",
    color: "#64748b",
    gradient: "linear-gradient(135deg, #64748b 0%, #94a3b8 100%)"
  },
]

// 快捷入口
const quickLinks = [
  { name: "实验室相册", icon: "📸", url: "/lab/photos" },
  { name: "大事记", icon: "📅", url: "/lab/milestones" },
  { name: "数据统计", icon: "📊", url: "/lab/stats" },
  { name: "资源导航", icon: "🔗", url: "/lab/links" },
  { name: "生日祝福", icon: "🎂", url: "/lab/birthday" },
  { name: "消息通知", icon: "🔔", url: "/lab/notifications" },
]

// 平台特色
const features = [
  {
    icon: "🚀",
    title: "高效协作",
    desc: "知识共享、实时交流，提升团队研究效率"
  },
  {
    icon: "🎯",
    title: "成果展示",
    desc: "论文管理、项目追踪，记录每一个里程碑"
  },
  {
    icon: "🌟",
    title: "传承发展",
    desc: "名人堂、校友录，延续实验室优良传统"
  },
  {
    icon: "💬",
    title: "情感交流",
    desc: "动态墙、树洞，构建温馨的实验室氛围"
  }
]
</script>

<template>
  <!-- 首页 Banner -->
  <Swiper :data="swiperText" :src="layout.swiperImage"></Swiper>

  <!-- 平台介绍 -->
  <section class="intro-section">
    <!-- 装饰性背景元素 -->
    <div class="intro-bg-decor">
      <div class="floating-shape shape-1"></div>
      <div class="floating-shape shape-2"></div>
      <div class="floating-shape shape-3"></div>
    </div>

    <div class="intro-container">
      <div class="intro-header">
        <span class="section-badge">Laboratory Platform</span>
        <h2 class="section-title">实验室协作平台</h2>
        <p class="section-desc">一站式实验室管理与协作解决方案，连接过去与未来</p>
      </div>

      <!-- 平台特色 -->
      <div class="features-grid">
        <div
          class="feature-item"
          v-for="(item, index) in features"
          :key="item.title"
          :style="{ animationDelay: `${index * 0.1}s` }"
        >
          <div class="feature-icon-wrapper">
            <span class="feature-icon">{{ item.icon }}</span>
          </div>
          <h3 class="feature-title">{{ item.title }}</h3>
          <p class="feature-desc">{{ item.desc }}</p>
          <div class="feature-line"></div>
        </div>
      </div>
    </div>
  </section>

  <!-- 功能模块 -->
  <section class="modules-section">
    <div class="modules-container">
      <div class="section-header">
        <span class="section-badge">Core Features</span>
        <h2 class="section-title">核心功能</h2>
      </div>

      <div class="modules-grid">
        <RouterLink
          v-for="(item, index) in labModules"
          :key="item.name"
          :to="item.url"
          class="module-card"
          :style="{ animationDelay: `${index * 0.08}s` }"
        >
          <div class="module-glow" :style="{ background: item.gradient }"></div>
          <div class="module-content">
            <div class="module-icon" :style="{ background: item.gradient }">
              <span>{{ item.icon }}</span>
            </div>
            <div class="module-info">
              <h3 class="module-name">{{ item.name }}</h3>
              <p class="module-desc">{{ item.desc }}</p>
            </div>
            <div class="module-arrow">
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
        </RouterLink>
      </div>
    </div>
  </section>

  <!-- 快捷入口 -->
  <section class="quick-section">
    <div class="quick-container">
      <div class="section-header">
        <span class="section-badge">Quick Access</span>
        <h2 class="section-title">快捷入口</h2>
      </div>

      <div class="quick-grid">
        <RouterLink
          v-for="(item, index) in quickLinks"
          :key="item.name"
          :to="item.url"
          class="quick-card"
          :style="{ animationDelay: `${index * 0.06}s` }"
        >
          <div class="quick-icon-wrapper">
            <span class="quick-icon">{{ item.icon }}</span>
          </div>
          <span class="quick-name">{{ item.name }}</span>
          <div class="quick-hover-effect"></div>
        </RouterLink>
      </div>
    </div>
  </section>

  <!-- 底部装饰 -->
  <section class="bottom-section">
    <div class="bottom-container">
      <div class="slogan-wrapper">
        <div class="slogan-decoration left"></div>
        <p class="slogan">让科研更有温度，让协作更加高效</p>
        <div class="slogan-decoration right"></div>
      </div>
    </div>
  </section>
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

@keyframes pulse {
  0%, 100% {
    opacity: 0.4;
    transform: scale(1);
  }
  50% {
    opacity: 0.6;
    transform: scale(1.05);
  }
}

@keyframes shimmer {
  0% {
    background-position: -200% 0;
  }
  100% {
    background-position: 200% 0;
  }
}

// ==================== 通用样式 ====================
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
  margin-bottom: 16px;
}

.section-title {
  font-size: 32px;
  font-weight: 700;
  color: $textColor;
  text-align: center;
  margin-bottom: 12px;
  letter-spacing: 2px;
  transition: color $move;
}

.section-desc {
  font-size: 16px;
  color: #6b7280;
  text-align: center;
  margin-bottom: 0;
  line-height: 1.8;
}

.section-header {
  text-align: center;
  margin-bottom: 50px;
}

// ==================== 平台介绍区域 ====================
.intro-section {
  position: relative;
  padding: 100px 20px;
  background: linear-gradient(180deg, #fafbfc 0%, #fff 100%);
  overflow: hidden;
}

.intro-bg-decor {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;

  .floating-shape {
    position: absolute;
    border-radius: 50%;
    background: linear-gradient(135deg, rgba($color, 0.08) 0%, rgba($color, 0.02) 100%);
    animation: float 8s ease-in-out infinite;

    &.shape-1 {
      width: 400px;
      height: 400px;
      top: -100px;
      right: -100px;
      animation-delay: 0s;
    }

    &.shape-2 {
      width: 300px;
      height: 300px;
      bottom: -50px;
      left: -50px;
      animation-delay: -3s;
    }

    &.shape-3 {
      width: 200px;
      height: 200px;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      animation-delay: -5s;
    }
  }
}

.intro-container {
  position: relative;
  max-width: $w;
  margin: 0 auto;
  z-index: 1;
}

.intro-header {
  text-align: center;
  margin-bottom: 60px;
}

// 特色功能网格
.features-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;

  @media (max-width: 1000px) {
    grid-template-columns: repeat(2, 1fr);
  }

  @media (max-width: 600px) {
    grid-template-columns: 1fr;
  }
}

.feature-item {
  position: relative;
  text-align: center;
  padding: 40px 24px 32px;
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba($borderColor, 0.5);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.6s ease-out both;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: $color;
    transform: scaleX(0);
    transition: transform 0.4s ease;
  }

  &:hover {
    transform: translateY(-8px);
    box-shadow: 0 20px 40px rgba($color, 0.12);
    border-color: rgba($color, 0.2);

    &::before {
      transform: scaleX(1);
    }

    .feature-icon-wrapper {
      transform: scale(1.1);
    }

    .feature-line {
      width: 60px;
    }
  }

  .feature-icon-wrapper {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 72px;
    height: 72px;
    background: linear-gradient(135deg, rgba($color, 0.1) 0%, rgba($color, 0.05) 100%);
    border-radius: 20px;
    margin-bottom: 20px;
    transition: transform 0.4s ease;
  }

  .feature-icon {
    font-size: 36px;
    line-height: 1;
  }

  .feature-title {
    font-size: 18px;
    font-weight: 600;
    color: $textColor;
    margin-bottom: 12px;
    transition: color $move;
  }

  .feature-desc {
    font-size: 14px;
    color: #6b7280;
    line-height: 1.7;
    margin-bottom: 20px;
  }

  .feature-line {
    width: 40px;
    height: 3px;
    background: $color;
    border-radius: 2px;
    margin: 0 auto;
    transition: width 0.4s ease;
  }
}

// ==================== 功能模块区域 ====================
.modules-section {
  padding: 100px 20px;
  background: #fff;
}

.modules-container {
  max-width: $w;
  margin: 0 auto;
}

.modules-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;

  @media (max-width: 800px) {
    grid-template-columns: 1fr;
  }
}

.module-card {
  position: relative;
  display: block;
  padding: 28px;
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: 20px;
  text-decoration: none;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.6s ease-out both;
  overflow: hidden;

  .module-glow {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    opacity: 0;
    transition: opacity 0.4s ease;
    filter: blur(40px);
    transform: scale(0.8);
  }

  .module-content {
    position: relative;
    display: flex;
    align-items: center;
    z-index: 1;
  }

  &:hover {
    transform: translateY(-4px) scale(1.01);
    border-color: transparent;
    box-shadow: 0 20px 40px rgba(0, 0, 0, 0.08);

    .module-glow {
      opacity: 0.15;
    }

    .module-arrow {
      opacity: 1;
      transform: translateX(0);
    }

    .module-icon {
      transform: scale(1.1) rotate(5deg);

      span {
        animation: pulse 1s ease infinite;
      }
    }

    .module-name {
      color: $color;
    }
  }

  .module-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 18px;
    flex-shrink: 0;
    transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    box-shadow: 0 8px 20px rgba(0, 0, 0, 0.15);

    span {
      font-size: 28px;
      line-height: 1;
    }
  }

  .module-info {
    flex: 1;
    margin-left: 20px;

    .module-name {
      font-size: 18px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 6px;
      transition: color $move;
    }

    .module-desc {
      font-size: 14px;
      color: #9ca3af;
      margin: 0;
      line-height: 1.5;
    }
  }

  .module-arrow {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    background: rgba($color, 0.1);
    border-radius: 10px;
    opacity: 0;
    transform: translateX(-10px);
    transition: all 0.4s ease;
    color: $color;
    font-size: 18px;
  }
}

// ==================== 快捷入口区域 ====================
.quick-section {
  padding: 100px 20px;
  background: linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent 0%, $borderColor 50%, transparent 100%);
  }
}

.quick-container {
  max-width: $w;
  margin: 0 auto;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 16px;

  @media (max-width: 900px) {
    grid-template-columns: repeat(3, 1fr);
  }

  @media (max-width: 500px) {
    grid-template-columns: repeat(2, 1fr);
  }
}

.quick-card {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px 16px;
  background: #fff;
  border-radius: 20px;
  text-decoration: none;
  border: 1px solid transparent;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.6s ease-out both;
  overflow: hidden;

  .quick-hover-effect {
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, rgba($color, 0.05) 0%, rgba($color, 0.02) 100%);
    opacity: 0;
    transition: opacity 0.4s ease;
  }

  &:hover {
    transform: translateY(-8px);
    border-color: rgba($color, 0.2);
    box-shadow: 0 20px 40px rgba($color, 0.12);

    .quick-hover-effect {
      opacity: 1;
    }

    .quick-icon-wrapper {
      transform: scale(1.15) rotate(-5deg);
    }

    .quick-name {
      color: $color;
    }
  }

  .quick-icon-wrapper {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    background: linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%);
    border-radius: 16px;
    margin-bottom: 14px;
    transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .quick-icon {
    font-size: 28px;
    line-height: 1;
  }

  .quick-name {
    position: relative;
    z-index: 1;
    font-size: 14px;
    font-weight: 500;
    color: $textColor;
    transition: color $move;
  }
}

// ==================== 底部区域 ====================
.bottom-section {
  padding: 80px 20px;
  background: #fff;
}

.bottom-container {
  max-width: $w;
  margin: 0 auto;
}

.slogan-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;

  .slogan-decoration {
    width: 60px;
    height: 2px;
    background: linear-gradient(90deg, transparent 0%, $color 100%);
    border-radius: 1px;

    &.right {
      background: linear-gradient(90deg, $color 0%, transparent 100%);
    }
  }
}

.slogan {
  font-size: 22px;
  color: $textColor;
  font-weight: 500;
  margin: 0;
  letter-spacing: 2px;
  position: relative;

  &::before {
    content: '🌈';
    margin-right: 12px;
  }
}

// ==================== 移动端适配 ====================
@media (max-width: 768px) {
  .section-title {
    font-size: 24px;
  }

  .section-badge {
    font-size: 11px;
    padding: 4px 12px;
  }

  .intro-section {
    padding: 60px 16px;
  }

  .intro-header {
    margin-bottom: 40px;
  }

  .feature-item {
    padding: 28px 18px 24px;

    .feature-icon-wrapper {
      width: 60px;
      height: 60px;
    }

    .feature-icon {
      font-size: 28px;
    }

    .feature-title {
      font-size: 16px;
    }

    .feature-desc {
      font-size: 13px;
    }
  }

  .modules-section {
    padding: 60px 16px;
  }

  .section-header {
    margin-bottom: 30px;
  }

  .module-card {
    padding: 20px;

    .module-icon {
      width: 52px;
      height: 52px;

      span {
        font-size: 24px;
      }
    }

    .module-info {
      margin-left: 14px;

      .module-name {
        font-size: 16px;
      }

      .module-desc {
        font-size: 13px;
      }
    }

    .module-arrow {
      display: none;
    }
  }

  .quick-section {
    padding: 60px 16px;
  }

  .quick-card {
    padding: 24px 12px;

    .quick-icon-wrapper {
      width: 48px;
      height: 48px;
    }

    .quick-icon {
      font-size: 24px;
    }

    .quick-name {
      font-size: 12px;
    }
  }

  .bottom-section {
    padding: 50px 16px 100px;
  }

  .slogan-wrapper {
    flex-direction: column;
    gap: 16px;

    .slogan-decoration {
      width: 40px;

      &.left {
        background: linear-gradient(180deg, transparent 0%, $color 100%);
        width: 2px;
        height: 30px;
      }

      &.right {
        background: linear-gradient(180deg, $color 0%, transparent 100%);
        width: 2px;
        height: 30px;
      }
    }
  }

  .slogan {
    font-size: 18px;
    text-align: center;
  }
}

@media (max-width: 480px) {
  .section-title {
    font-size: 20px;
  }

  .intro-section {
    padding: 40px 12px;
  }

  .features-grid {
    gap: 16px;
  }

  .feature-item {
    padding: 24px 14px 20px;
  }

  .modules-section,
  .quick-section {
    padding: 40px 12px;
  }

  .quick-grid {
    gap: 10px;
  }

  .quick-card {
    padding: 18px 8px;
    border-radius: 14px;

    .quick-icon-wrapper {
      width: 42px;
      height: 42px;
      border-radius: 12px;
      margin-bottom: 10px;
    }

    .quick-icon {
      font-size: 20px;
    }

    .quick-name {
      font-size: 11px;
    }
  }

  .bottom-section {
    padding: 40px 12px 90px;
  }

  .slogan {
    font-size: 16px;
    letter-spacing: 1px;
  }
}

@media (max-width: 375px) {
  .section-title {
    font-size: 18px;
  }

  .feature-item .feature-title {
    font-size: 14px;
  }

  .module-card {
    padding: 16px;

    .module-icon {
      width: 46px;
      height: 46px;

      span {
        font-size: 20px;
      }
    }

    .module-info .module-name {
      font-size: 14px;
    }
  }
}

// ==================== 暗色模式适配 ====================
:global(.dark) {
  .intro-section {
    background: linear-gradient(180deg, #1a1a2e 0%, #16213e 100%);
  }

  .intro-bg-decor .floating-shape {
    background: linear-gradient(135deg, rgba($color, 0.15) 0%, rgba($color, 0.05) 100%);
  }

  .feature-item {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba(255, 255, 255, 0.05);
      border-color: rgba($color, 0.3);
    }

    .feature-icon-wrapper {
      background: linear-gradient(135deg, rgba($color, 0.2) 0%, rgba($color, 0.1) 100%);
    }

    .feature-desc {
      color: #9ca3af;
    }
  }

  .modules-section {
    background: #0f172a;
  }

  .module-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      background: rgba(255, 255, 255, 0.05);
    }
  }

  .quick-section {
    background: linear-gradient(180deg, #1e293b 0%, #0f172a 100%);

    &::before {
      background: linear-gradient(90deg, transparent 0%, rgba(255, 255, 255, 0.1) 50%, transparent 100%);
    }
  }

  .quick-card {
    background: rgba(255, 255, 255, 0.03);

    &:hover {
      border-color: rgba($color, 0.3);
    }

    .quick-icon-wrapper {
      background: linear-gradient(135deg, rgba(255, 255, 255, 0.08) 0%, rgba(255, 255, 255, 0.04) 100%);
    }
  }

  .bottom-section {
    background: #0f172a;
  }
}
</style>

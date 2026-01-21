<template>
  <div class="landing-wrapper">
    <!-- 背景层 - 轮播 -->
    <div class="landing-bg">
      <div
        v-for="(bg, index) in backgrounds"
        :key="index"
        class="landing-bg-inner"
        :class="{ active: activeIndex === index, animation: activeIndex === index || nextIndex === index }"
        :style="{ backgroundImage: `url(${bg})`, zIndex: backgrounds.length - index }"
      ></div>
    </div>

    <!-- 主内容容器 -->
    <div class="landing-container">
      <div class="landing-container-inner">
        <!-- 左侧：实验室信息 -->
        <div class="landing-left">
          <!-- 实验室 Logo 和名称 -->
          <div class="landing-profile">
            <div class="landing-card profile-avatar">
              <img src="/src/assets/image/logo.png" alt="Lab Logo">
            </div>
            <div class="profile-info">
              <h2 class="profile-name">实验室协作平台</h2>
              <!-- 社交链接图标 -->
              <div class="social-links">
                <a href="#" class="social-link" title="GitHub">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M12 0c-6.626 0-12 5.373-12 12 0 5.302 3.438 9.8 8.207 11.387.599.111.793-.261.793-.577v-2.234c-3.338.726-4.033-1.416-4.033-1.416-.546-1.387-1.333-1.756-1.333-1.756-1.089-.745.083-.729.083-.729 1.205.084 1.839 1.237 1.839 1.237 1.07 1.834 2.807 1.304 3.492.997.107-.775.418-1.305.762-1.604-2.665-.305-5.467-1.334-5.467-5.931 0-1.311.469-2.381 1.236-3.221-.124-.303-.535-1.524.117-3.176 0 0 1.008-.322 3.301 1.23.957-.266 1.983-.399 3.003-.404 1.02.005 2.047.138 3.006.404 2.291-1.552 3.297-1.23 3.297-1.23.653 1.653.242 2.874.118 3.176.77.84 1.235 1.911 1.235 3.221 0 4.609-2.807 5.624-5.479 5.921.43.372.823 1.102.823 2.222v3.293c0 .319.192.694.801.576 4.765-1.589 8.199-6.086 8.199-11.386 0-6.627-5.373-12-12-12z"/></svg>
                </a>
                <a href="#" class="social-link" title="Email">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M12 12.713l-11.985-9.713h23.97l-11.985 9.713zm0 2.574l-12-9.725v15.438h24v-15.438l-12 9.725z"/></svg>
                </a>
                <a href="#" class="social-link" title="联系方式">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M12 0c-6.627 0-12 5.373-12 12s5.373 12 12 12 12-5.373 12-12-5.373-12-12-12zm3 8h-1.35c-.538 0-.65.221-.65.778v1.222h2l-.209 2h-1.791v7h-3v-7h-2v-2h2v-2.308c0-1.769.931-2.692 3.029-2.692h1.971v3z"/></svg>
                </a>
              </div>
            </div>
          </div>

          <!-- 标语卡片 -->
          <div class="landing-card tagline">
            让科研协作更简单，让知识分享更高效
          </div>
        </div>

        <!-- 右侧：功能导航 -->
        <div class="landing-right">
          <!-- 顶部：一言 + 日期时间（两列） -->
          <div class="landing-extra">
            <!-- 一言卡片 -->
            <div class="landing-card landing-hitokoto" @click="refreshQuote">
              <p class="quote-content">{{ quote.content }}</p>
              <p class="quote-from">「 {{ quote.from }} 」</p>
            </div>

            <!-- 日期时间卡片 -->
            <div class="landing-card landing-today">
              <p class="today-date">
                <span>{{ date.year }}</span><span>年</span>
                <span>{{ date.month }}</span><span>月</span>
                <span>{{ date.day }}</span><span>日</span>
                <span>星期{{ date.week }}</span>
              </p>
              <p class="today-time">
                <span>{{ time }}</span>
              </p>
              <p class="today-weather">
                <span>杭州市</span>
                <span>阴</span>
                <span>1°C</span>
                <span>北风</span>
                <span>≤3级</span>
              </p>
            </div>
          </div>

          <!-- 导航卡片 - 3列2行 -->
          <div class="landing-nav">
            <div
              v-for="item in navItems"
              :key="item.path"
              class="landing-card nav-item"
            >
              <router-link :to="item.path" class="nav-item-link">
                <el-icon class="nav-icon">
                  <component :is="item.icon" />
                </el-icon>
                <span>{{ item.text }}</span>
              </router-link>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部版权 -->
    <footer class="landing-footer">
      <p>
        Copyright © 2024-present 实验室协作平台 |
        Powered by Vue 3 & VuePress Theme Plume
      </p>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { Star, Document, ChatLineRound, View, Reading, Present } from '@element-plus/icons-vue'

// 导航配置（3列2行 = 6个）
const navItems = [
  { path: '/app/space', text: '星际空间', icon: Star },
  { path: '/app/docs', text: '知识库', icon: Document },
  { path: '/app/moments', text: '动态墙', icon: ChatLineRound },
  { path: '/app/treehole', text: '匿名树洞', icon: View },
  { path: '/app/publications', text: '论文成果', icon: Reading },
  { path: '/app/birthday', text: '生日祝福', icon: Present }
]

// 背景图片轮换
const backgrounds = [
  'https://images.unsplash.com/photo-1462331940025-496dfbfc7564?w=1920&q=80', // 星空
  'https://images.unsplash.com/photo-1419242902214-272b3f66ee7a?w=1920&q=80', // 银河
  'https://images.unsplash.com/photo-1464802686167-b939a6910659?w=1920&q=80', // 星云
  'https://images.unsplash.com/photo-1516339901601-2e1b62dc0c45?w=1920&q=80'  // 深空
]

const activeIndex = ref(0)
const nextIndex = ref(0)

// 一言/名句
const quotes = [
  { content: '即使慢，驰而不息，终会落后，终会失败，但一定可以达到他所向的目标。', from: '鲁迅' },
  { content: '生活不能等待别人来安排，要自己去争取和奋斗。', from: '路遥《平凡的世界》' },
  { content: '人生的价值，并不是用时间，而是用深度去衡量的。', from: '列夫·托尔斯泰' },
  { content: '科学的每一项巨大成就，都是以大胆的幻想为出发点的。', from: '杜威' },
  { content: '知识是珍贵宝石的结晶，文化是宝石放出的光泽。', from: '泰戈尔' }
]

const quote = ref(quotes[0])

const refreshQuote = () => {
  const randomIndex = Math.floor(Math.random() * quotes.length)
  quote.value = quotes[randomIndex]
}

// 日期时间
const currentDate = ref(new Date())
const weekDays = ['日', '一', '二', '三', '四', '五', '六']

const date = computed(() => {
  const d = currentDate.value
  return {
    year: d.getFullYear(),
    month: String(d.getMonth() + 1).padStart(2, '0'),
    day: String(d.getDate()).padStart(2, '0'),
    week: weekDays[d.getDay()]
  }
})

const time = computed(() => {
  const d = currentDate.value
  const h = String(d.getHours()).padStart(2, '0')
  const m = String(d.getMinutes()).padStart(2, '0')
  const s = String(d.getSeconds()).padStart(2, '0')
  return `${h}:${m}:${s}`
})

let timer = null
let bgTimer = null

onMounted(() => {
  // 每秒更新时间
  timer = setInterval(() => {
    currentDate.value = new Date()
  }, 1000)

  // 背景图片轮换（每10秒切换）
  bgTimer = setInterval(() => {
    activeIndex.value = (activeIndex.value + 1) % backgrounds.length
    setTimeout(() => {
      nextIndex.value = activeIndex.value
    }, 1000)
  }, 10000)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
  if (bgTimer) {
    clearInterval(bgTimer)
  }
})
</script>

<style scoped lang="scss">
/**
 * Landing Page - pengzhanbo.cn Style (Exact Match)
 */

.landing-wrapper {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  min-height: 100vh;
  overflow: hidden;
}

// ========================================
// Background Layer
// ========================================
.landing-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
  pointer-events: none;
  background: linear-gradient(to bottom, rgba(255,255,255,0.15) 0%, rgba(0,0,0,0.15) 100%),
    radial-gradient(at top center, rgba(255,255,255,0.40) 0%, rgba(0,0,0,0.40) 120%) #989898;
  background-blend-mode: multiply, multiply;
}

.landing-bg-inner {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-repeat: no-repeat;
  background-size: cover;
  background-position: center;
  opacity: 0;
  transition: opacity 1s ease-in-out;

  &.active {
    opacity: 1;
  }

  &.animation {
    transform: scale(1);
    animation: landing-bg-ani 12s ease-in-out infinite;
  }
}

@keyframes landing-bg-ani {
  0% { transform: scale(1); }
  50% { transform: scale(1.15); }
  100% { transform: scale(1); }
}

.landing-bg::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.1);
  transition: background-color var(--vp-t-color);
}

[data-theme="dark"] .landing-bg::before {
  background-color: rgba(0, 0, 0, 0.3);
}

// ========================================
// Main Container
// ========================================
.landing-container {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-direction: column;
  position: relative;
  z-index: 2;
  max-width: 1440px;
  height: 100vh;
  margin: 0 auto;
  padding: 0 var(--vp-space-lg) 80px;
}

.landing-container-inner {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 48px;

  @media (max-width: 960px) {
    flex-direction: column;
    gap: 32px;
  }
}

.landing-left {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.landing-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--vp-space-lg);
}

// ========================================
// Profile Section
// ========================================
.landing-profile {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  gap: var(--vp-space-lg);

  @media (max-width: 767px) {
    flex-direction: column;
    text-align: center;
  }
}

.landing-card.profile-avatar {
  width: 128px;
  height: 128px;
  padding: 4px;
  border-radius: 100%;
  overflow: hidden;
  position: relative;
  flex-shrink: 0;

  img {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
  }

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    z-index: -1;
    width: 100%;
    height: 100%;
    border: 6px solid transparent;
    border-radius: 100%;
    background-repeat: no-repeat;
    background-size: 200% 200%;
    background-position: center;
    background-image: var(--landing-card-conic);
    mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff -100% 200%);
    mask-composite: subtract;
    opacity: 0;
    transition: opacity var(--vp-t-color);
    pointer-events: none;
  }

  &:hover::before {
    opacity: 1;
    animation: landing-card-avatar-ani 1s ease-in-out;
  }
}

@keyframes landing-card-avatar-ani {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.profile-info {
  flex: 1;
}

.profile-name {
  flex: 1 2;
  color: var(--landing-c-text);
  font-size: 48px;
  font-family: 'Ma Shan Zheng', sans-serif;
  font-weight: 400;
  text-shadow: 1px 1px 2px var(--landing-card-bg);
  line-height: 1;
  width: fit-content;
  margin: 0 auto 16px;

  @media (min-width: 768px) {
    font-size: 56px;
    margin: 0 0 16px 0;
  }
}

.social-links {
  display: flex;
  gap: 12px;
  align-items: center;

  @media (max-width: 767px) {
    justify-content: center;
  }
}

.social-link {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  color: var(--landing-c-text);
  transition: all var(--vp-t-color);
  opacity: 0.8;

  &:hover {
    opacity: 1;
    transform: translateY(-2px);
  }

  svg {
    width: 20px;
    height: 20px;
  }
}

// ========================================
// Tagline Card
// ========================================
.landing-card.tagline {
  width: fit-content;
  padding: 24px 32px;
  font-family: 'Ma Shan Zheng', sans-serif;
  font-weight: 400;
  font-size: 20px;
  margin-top: 48px;

  &::before,
  &::after {
    position: absolute;
    color: var(--landing-c-text);
    content: '';
    display: inline-block;
    width: 20px;
    height: 20px;
    opacity: 0.5;
    mask: var(--icon);
    mask-size: 100% 100%;
    mask-repeat: no-repeat;
    mask-position: center;
    background-color: currentColor;
    transition: background-color var(--vp-t-color);
  }

  &::before {
    --icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='34' height='24' viewBox='0 0 34 24'%3E%3Cpath fill='%23000' d='M31.2 0H24l-4.8 9.6V24h14.4V9.6h-7.2zM12 0H4.8L0 9.6V24h14.4V9.6H7.2z'/%3E%3C/svg%3E");
    top: 8px;
    left: 8px;
  }

  &::after {
    --icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='34' height='24' viewBox='0 0 34 24'%3E%3Cpath fill='%23000' d='M2.4 24h7.2l4.8-9.6V0H0v14.4h7.2zm19.2 0h7.2l4.8-9.6V0H19.2v14.4h7.2z'/%3E%3C/svg%3E");
    bottom: 8px;
    right: 8px;
  }
}

// ========================================
// Top Section: 一言 + 日期时间（两列）
// ========================================
.landing-extra {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--vp-space-lg);

  @media (max-width: 960px) {
    grid-template-columns: 1fr;
  }
}

// 一言卡片
.landing-card.landing-hitokoto {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  padding: 24px;
  font-weight: 600;
  font-size: 18px;
  line-height: 1.5;
  gap: 8px;
  cursor: pointer;
  transition: all var(--vp-t-color);

  &:hover {
    transform: scale(1.02);
  }

  p {
    margin: 0;
    width: 100%;
  }

  .quote-content {
    font-size: 16px;
    line-height: 1.6;
  }

  .quote-from {
    margin-top: 8px;
    text-align: right;
    font-size: 14px;
    opacity: 0.8;
  }
}

// 日期时间卡片
.landing-card.landing-today {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px;
  font-weight: 600;
  font-size: 16px;
  line-height: 1.5;
  gap: 8px;

  p {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 4px;
    margin: 0;
    justify-content: center;
  }

  .today-date {
    font-size: 16px;
  }

  .today-time {
    font-size: 56px;
    line-height: 1;
    font-family: 'Londrina Sketch', sans-serif;
    letter-spacing: 2px;
    font-weight: 500;

    @media (max-width: 767px) {
      font-size: 42px;
    }
  }

  .today-weather {
    font-size: 14px;
    opacity: 0.9;
  }
}

// ========================================
// Navigation Cards (3列) - 完全匹配模板
// ========================================
.landing-nav {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.landing-card.nav-item {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}

.landing-card .nav-item-link {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  text-align: center;
  font-size: 18px;
  font-weight: 500;
  gap: 8px 16px;
  width: 100%;
  padding: 24px 16px;
  color: var(--landing-c-text);
  text-decoration: none;
}

.landing-card .nav-item-link .nav-icon {
  margin: 0;
  width: 1.5em;
  height: 1.5em;
}

@media (max-width: 767px) {
  .landing-card .nav-item-link {
    gap: 8px;
    font-size: 14px;
    padding: 16px 8px;
  }

  .landing-card .nav-item-link .nav-icon {
    width: 1.25em;
    height: 1.25em;
  }
}

// ========================================
// Footer
// ========================================
.landing-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  width: 100%;
  padding: 12px 0;
  text-align: center;
  z-index: 10;
  background-color: var(--landing-card-bg);
  backdrop-filter: var(--landing-card-backdrop);
  border-top: none;

  p {
    margin: 0;
    color: var(--landing-c-text);
    font-size: 14px;
    opacity: 0.8;
  }
}
</style>

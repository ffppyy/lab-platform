<template>
  <div class="app-layout">
    <!-- 顶部导航栏 -->
    <header class="navbar">
      <div class="navbar-container">
        <!-- Logo 和标题 -->
        <div class="navbar-brand">
          <router-link to="/" class="brand-link">
            <h1 class="brand-title">实验室协作平台</h1>
          </router-link>
        </div>

        <!-- 导航菜单 -->
        <nav class="navbar-menu">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ 'is-active': isActive(item.path) }"
          >
            <el-icon class="nav-icon">
              <component :is="item.icon" />
            </el-icon>
            <span class="nav-text">{{ item.text }}</span>
          </router-link>
        </nav>

        <!-- 右侧操作区 -->
        <div class="navbar-actions">
          <!-- 主题切换 -->
          <button class="action-btn theme-toggle" @click="themeStore.toggleTheme()">
            <el-icon>
              <Moon v-if="!themeStore.isDark" />
              <Sunny v-else />
            </el-icon>
          </button>

          <!-- 通知 -->
          <router-link to="/app/notifications" class="action-btn notification-btn">
            <el-badge :value="unreadCount" :hidden="unreadCount === 0">
              <el-icon>
                <Bell />
              </el-icon>
            </el-badge>
          </router-link>

          <!-- 用户菜单 -->
          <el-dropdown @command="handleCommand" trigger="click" class="user-dropdown">
            <div class="user-trigger">
              <el-avatar :size="32" :src="userInfo?.avatar" class="user-avatar">
                {{ userInfo?.nickname ? userInfo.nickname.charAt(0) : (userInfo?.username ? userInfo.username.charAt(0) : '?') }}
              </el-avatar>
              <span class="user-name">{{ userInfo?.nickname || userInfo?.username }}</span>
              <el-icon class="dropdown-icon">
                <ArrowDown />
              </el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="myHomepage">
                  <el-icon><HomeFilled /></el-icon>
                  <span>我的主页</span>
                </el-dropdown-item>
                <el-dropdown-item command="myProfile">
                  <el-icon><User /></el-icon>
                  <span>个人名片</span>
                </el-dropdown-item>
                <el-dropdown-item command="profile">
                  <el-icon><Setting /></el-icon>
                  <span>设置</span>
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主内容区 -->
    <main class="main-container">
      <div class="content-wrapper">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNotificationStore } from '@/store/notification'
import { useThemeStore } from '@/store/theme'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  HomeFilled,
  User,
  Setting,
  SwitchButton,
  ArrowDown,
  Bell,
  Moon,
  Sunny,
  Star,
  Document,
  ChatLineRound,
  View,
  Reading,
  Present,
  Trophy
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
const themeStore = useThemeStore()

const userInfo = computed(() => userStore.userInfo)
const unreadCount = computed(() => notificationStore.unreadCount)

// 导航菜单配置
const navItems = [
  { path: '/', text: '首页', icon: HomeFilled },
  { path: '/app/space', text: '星际空间', icon: Star },
  { path: '/app/docs', text: '知识库', icon: Document },
  { path: '/app/moments', text: '动态墙', icon: ChatLineRound },
  { path: '/app/treehole', text: '匿名树洞', icon: View },
  { path: '/app/publications', text: '论文成果', icon: Reading },
  { path: '/app/hall-of-fame', text: '名人堂', icon: Trophy },
  { path: '/app/birthday', text: '生日祝福', icon: Present }
]

// 判断导航项是否激活
const isActive = (path) => {
  // 首页需要精确匹配
  if (path === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(path)
}

let pollingTimer = null

// 页面可见性变化时刷新
const handleVisibilityChange = () => {
  if (!document.hidden) {
    notificationStore.fetchUnreadCount()
  }
}

onMounted(() => {
  notificationStore.fetchUnreadCount()
  pollingTimer = setInterval(() => {
    notificationStore.fetchUnreadCount()
  }, 10000)
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onUnmounted(() => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
  }
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})

const handleCommand = async (command) => {
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await userStore.logout()
      ElMessage.success('退出成功')
      router.push('/login')
    } catch {
      // 取消退出
    }
  } else if (command === 'myHomepage') {
    if (userStore.userInfo?.id) {
      router.push(`/app/homepage/${userStore.userInfo.id}`)
    } else {
      ElMessage.warning('请先登录')
    }
  } else if (command === 'myProfile') {
    if (userStore.userInfo?.id) {
      router.push(`/app/user/${userStore.userInfo.id}`)
    } else {
      ElMessage.warning('请先登录')
    }
  } else if (command === 'profile') {
    router.push('/app/profile')
  }
}
</script>

<style scoped lang="scss">
/**
 * Top Navigation Layout
 * Based on VuePress Theme Plume design (pengzhanbo.cn style)
 */

.app-layout {
  min-height: 100vh;
  background: var(--vp-c-bg);
  transition: background-color var(--vp-t-color);
}

// ========================================
// Navbar Styles
// ========================================
.navbar {
  position: sticky;
  top: 0;
  left: 0;
  right: 0;
  z-index: var(--vp-z-index-nav);
  height: var(--vp-nav-height);
  background: var(--vp-c-bg);
  border-bottom: 1px solid var(--vp-c-divider);
  backdrop-filter: blur(8px);
  transition: all var(--vp-t-color);
}

[data-theme="dark"] .navbar {
  background: rgb(27 27 31 / 0.85);
}

.navbar-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  max-width: var(--vp-layout-max-width);
  height: 100%;
  margin: 0 auto;
  padding: 0 var(--vp-space-lg);
  gap: var(--vp-space-lg);
}

// Logo & Brand
.navbar-brand {
  display: flex;
  align-items: center;
  flex-shrink: 0;

  .brand-link {
    display: flex;
    align-items: center;
    text-decoration: none;
    transition: transform var(--vp-t-transform);

    &:hover {
      transform: translateX(2px);
    }
  }

  .brand-title {
    font-size: 20px;
    font-weight: 700;
    background: linear-gradient(135deg,
      #667eea 0%,
      #764ba2 50%,
      #f093fb 100%
    );
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    background-size: 200% 200%;
    letter-spacing: 1px;
    margin: 0;

    // 添加发光效果
    filter: drop-shadow(0 0 8px rgba(102, 126, 234, 0.3));

    // 渐变流动动画
    animation: nav-gradient-flow 6s ease infinite;
  }
}

// Navigation Menu
.navbar-menu {
  display: flex;
  align-items: center;
  gap: var(--vp-space-xs);
  flex: 1;
  max-width: 800px;

  .nav-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 16px;
    color: var(--vp-c-text-2);
    text-decoration: none;
    font-size: 14px;
    font-weight: 500;
    border-radius: var(--vp-border-radius-md);
    transition: all var(--vp-t-color);
    white-space: nowrap;
    position: relative;

    .nav-icon {
      font-size: 18px;
      transition: transform var(--vp-t-transform);
    }

    &:hover {
      color: var(--vp-c-brand-1);
      background: var(--vp-c-brand-soft);

      .nav-icon {
        transform: scale(1.1);
      }
    }

    &.is-active {
      color: var(--vp-c-brand-1);
      font-weight: 600;

      &::after {
        content: '';
        position: absolute;
        bottom: 0;
        left: 50%;
        transform: translateX(-50%);
        width: 20px;
        height: 2px;
        background: var(--vp-c-brand-1);
        border-radius: 2px;
      }
    }
  }
}

// Navbar Actions
.navbar-actions {
  display: flex;
  align-items: center;
  gap: var(--vp-space-sm);
  flex-shrink: 0;

  .action-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border: none;
    background: transparent;
    color: var(--vp-c-text-2);
    border-radius: var(--vp-border-radius-md);
    cursor: pointer;
    transition: all var(--vp-t-color);
    text-decoration: none;

    .el-icon {
      font-size: 20px;
    }

    &:hover {
      color: var(--vp-c-brand-1);
      background: var(--vp-c-brand-soft);
    }

    &.theme-toggle .el-icon {
      transition: transform 0.5s ease;
    }

    &.theme-toggle:active .el-icon {
      transform: rotate(360deg);
    }
  }
}

// User Dropdown
.user-dropdown {
  .user-trigger {
    display: flex;
    align-items: center;
    gap: var(--vp-space-sm);
    padding: 6px 12px 6px 6px;
    border-radius: var(--vp-border-radius-lg);
    cursor: pointer;
    transition: all var(--vp-t-color);

    &:hover {
      background: var(--vp-c-brand-soft);
    }

    .user-avatar {
      border: 2px solid var(--vp-c-brand-soft);
    }

    .user-name {
      font-size: 14px;
      font-weight: 500;
      color: var(--vp-c-text-1);
      max-width: 120px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .dropdown-icon {
      font-size: 14px;
      color: var(--vp-c-text-3);
      transition: transform var(--vp-t-transform);
    }

    &:hover .dropdown-icon {
      transform: rotate(180deg);
    }
  }
}

// Dropdown Menu Styles
:deep(.el-dropdown-menu) {
  background: var(--vp-c-bg-elv);
  backdrop-filter: blur(20px);
  border: 1px solid var(--vp-c-border);
  box-shadow: var(--vp-shadow-4);
  min-width: 160px;

  .el-dropdown-menu__item {
    color: var(--vp-c-text-2);
    padding: var(--vp-space-sm) var(--vp-space-lg);
    display: flex;
    align-items: center;
    gap: var(--vp-space-sm);
    transition: all var(--vp-t-color);

    .el-icon {
      font-size: 16px;
      color: var(--vp-c-brand-1);
    }

    span {
      font-size: 14px;
    }

    &:hover {
      background: var(--vp-c-brand-soft);
      color: var(--vp-c-text-1);
    }
  }

  .el-dropdown-menu__item--divided {
    border-top: 1px solid var(--vp-c-divider);
    margin-top: var(--vp-space-xs);
  }
}

// ========================================
// Main Content Area
// ========================================
.main-container {
  min-height: calc(100vh - var(--vp-nav-height));
  padding: var(--vp-space-xl) 0;
}

.content-wrapper {
  max-width: var(--vp-layout-max-width);
  margin: 0 auto;
  padding: 0 var(--vp-space-lg);
}

// ========================================
// Responsive Design
// ========================================
@media (max-width: 960px) {
  .navbar-menu {
    display: none; // 移动端隐藏导航菜单，可以后续添加汉堡菜单
  }

  .user-trigger .user-name {
    display: none;
  }
}

@media (max-width: 640px) {
  .navbar-container {
    padding: 0 var(--vp-space-md);
  }

  .brand-title {
    font-size: 16px;
  }

  .content-wrapper {
    padding: 0 var(--vp-space-md);
  }
}

// ========================================
// Animations
// ========================================
@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.navbar {
  animation: slideDown 0.3s ease-out;
}
</style>

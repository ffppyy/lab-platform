<template>
  <el-container class="main-layout">
    <!-- 侧边栏 -->
    <el-aside :width="sidebarWidth" class="sidebar">
      <div class="logo">
        <h2>实验室协作平台</h2>
        <el-button
          class="theme-toggle"
          circle
          size="small"
          @click="themeStore.toggleTheme()"
        >
          <el-icon>
            <Moon v-if="!themeStore.isDark" />
            <Sunny v-else />
          </el-icon>
        </el-button>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        class="nav-menu"
      >
        <el-menu-item index="/space">
          <el-icon><Galaxy /></el-icon>
          <span>星际空间</span>
        </el-menu-item>
        <el-menu-item index="/docs">
          <el-icon><Document /></el-icon>
          <span>知识库</span>
        </el-menu-item>
        <el-menu-item index="/moments">
          <el-icon><ChatDotRound /></el-icon>
          <span>动态墙</span>
        </el-menu-item>
        <el-menu-item index="/treehole">
          <el-icon><Hide /></el-icon>
          <span>匿名树洞</span>
        </el-menu-item>
        <el-menu-item index="/publications">
          <el-icon><Notebook /></el-icon>
          <span>论文成果</span>
        </el-menu-item>
        <el-menu-item index="/birthday">
          <el-icon><Present /></el-icon>
          <span>生日祝福</span>
        </el-menu-item>
        <el-menu-item index="/snowball" style="display: none !important;">
          <el-icon><IceCream /></el-icon>
          <span>打雪仗</span>
        </el-menu-item>
      </el-menu>

      <!-- 用户信息区域 -->
      <div class="user-section">
        <el-dropdown @command="handleCommand" placement="right">
          <div class="user-info">
            <el-avatar :size="40" :src="userInfo?.avatar" class="user-avatar">
              {{ userInfo?.nickname ? userInfo.nickname.charAt(0) : (userInfo?.username ? userInfo.username.charAt(0) : '?') }}
            </el-avatar>
            <div class="user-details">
              <div class="user-name">{{ userInfo?.nickname || userInfo?.username }}</div>
              <div class="user-role">个人中心</div>
            </div>
            <el-icon class="dropdown-icon"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="myHomepage">
                <el-icon><HomeFilled /></el-icon>
                <span>主页</span>
              </el-dropdown-item>
              <el-dropdown-item command="myProfile">
                <el-icon><User /></el-icon>
                <span>名片</span>
              </el-dropdown-item>
              <el-dropdown-item command="notifications">
                <el-icon><Bell /></el-icon>
                <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="dropdown-badge">
                  <span>通知</span>
                </el-badge>
              </el-dropdown-item>
              <el-dropdown-item command="profile">
                <el-icon><Setting /></el-icon>
                <span>信息</span>
              </el-dropdown-item>
              <el-dropdown-item command="logout" divided>
                <el-icon><SwitchButton /></el-icon>
                <span>退出登录</span>
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-aside>

    <!-- 主内容区 -->
    <el-container>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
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
  IceCream
  Bell,
  Moon,
  Sunny
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
const themeStore = useThemeStore()

const activeMenu = computed(() => route.path)
const userInfo = computed(() => userStore.userInfo)
const unreadCount = computed(() => notificationStore.unreadCount)

// 动态计算侧边栏宽度（基于昵称长度）
const sidebarWidth = computed(() => {
  const nickname = userInfo.value?.nickname || userInfo.value?.username || ''
  // 基础宽度 240px
  const baseWidth = 240
  // 计算昵称需要的宽度（每个字符约 14px，中文字符更宽）
  const charWidth = 14
  const estimatedWidth = nickname.length * charWidth
  // 可用宽度 = 侧边栏宽度 - 头像(44px) - gap(12px) - 箭头(20px) - padding(30px)
  const availableForName = 240 - 44 - 12 - 20 - 30
  // 如果昵称超出可用宽度，增加侧边栏宽度
  const extraWidth = Math.max(0, estimatedWidth - availableForName)
  // 限制最大宽度 400px
  const finalWidth = Math.min(baseWidth + extraWidth, 400)
  return `${finalWidth}px`
})

let pollingTimer = null

// 页面可见性变化时刷新（从其他标签页切换回来时立即刷新）
const handleVisibilityChange = () => {
  if (!document.hidden) {
    notificationStore.fetchUnreadCount()
  }
}

// 监听路由变化，重置滚动位置
watch(() => route.path, async () => {
  await nextTick()
  setTimeout(() => {
    const mainContent = document.querySelector('.main-content')
    if (mainContent) {
      mainContent.scrollTop = 0
    }
  }, 100)
})

onMounted(() => {
  notificationStore.fetchUnreadCount()
  // 每10秒轮询一次未读数量（从30秒改为10秒，更及时）
  pollingTimer = setInterval(() => {
    notificationStore.fetchUnreadCount()
  }, 10000)

  // 监听页面可见性变化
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
    // 跳转到当前用户的个人主页
    if (userStore.userInfo?.id) {
      router.push(`/homepage/${userStore.userInfo.id}`)
    } else {
      ElMessage.warning('请先登录')
    }
  } else if (command === 'myProfile') {
    // 跳转到当前用户的个人名片
    if (userStore.userInfo?.id) {
      router.push(`/user/${userStore.userInfo.id}`)
    } else {
      ElMessage.warning('请先登录')
    }
  } else if (command === 'notifications') {
    // 跳转到通知页面
    router.push('/notifications')
  } else if (command === 'profile') {
    router.push('/profile')
  }
}
</script>

<style scoped lang="scss">
.main-layout {
  height: 100vh;
  animation: fadeIn 0.5s ease-out;
}

.sidebar {
  background: linear-gradient(180deg, #0f0c29 0%, #302b63 50%, #24243e 100%);
  color: #fff;
  box-shadow: 4px 0 20px rgba(0, 0, 0, 0.1);
  position: relative;
  overflow: hidden;

  // 添加动态背景效果
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background:
      radial-gradient(circle at 20% 50%, rgba(102, 126, 234, 0.1) 0%, transparent 50%),
      radial-gradient(circle at 80% 80%, rgba(118, 75, 162, 0.1) 0%, transparent 50%);
    animation: pulse 8s ease-in-out infinite;
    pointer-events: none;
  }

  .logo {
    padding: 30px 20px;
    text-align: center;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
    position: relative;
    z-index: 1;

    h2 {
      font-size: 22px;
      font-weight: 700;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%, #f093fb 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      letter-spacing: 1px;
      text-shadow: 0 2px 10px rgba(102, 126, 234, 0.3);
      animation: shimmer 3s ease-in-out infinite;
      background-size: 200% 100%;
    }

    .theme-toggle {
      margin-top: 12px;
      background: rgba(255, 255, 255, 0.1);
      border: 1px solid rgba(255, 255, 255, 0.2);
      color: rgba(255, 255, 255, 0.9);
      transition: all 0.3s ease;

      &:hover {
        background: rgba(255, 255, 255, 0.2);
        transform: rotate(180deg);
      }

      .el-icon {
        color: rgba(255, 255, 255, 0.9);
      }
    }
  }

  .nav-menu {
    border: none;
    background: transparent;
    padding: 20px 0;
    position: relative;
    z-index: 1;

    :deep(.el-menu-item) {
      color: rgba(255, 255, 255, 0.7);
      margin: 5px 15px;
      border-radius: 12px;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      position: relative;
      overflow: hidden;

      &::before {
        content: '';
        position: absolute;
        left: 0;
        top: 0;
        bottom: 0;
        width: 3px;
        background: linear-gradient(180deg, #667eea 0%, #764ba2 100%);
        transform: scaleY(0);
        transition: transform 0.3s ease;
      }

      .el-icon {
        transition: transform 0.3s ease;
      }

      &:hover {
        background: rgba(255, 255, 255, 0.1);
        color: #fff;
        transform: translateX(5px);

        .el-icon {
          transform: scale(1.2);
        }

        &::before {
          transform: scaleY(1);
        }
      }

      &.is-active {
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        color: #fff;
        box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
        transform: translateX(5px);

        &::before {
          transform: scaleY(1);
        }
      }

      span {
        font-weight: 500;
        letter-spacing: 0.5px;
      }
    }
  }

  // 用户信息区域
  .user-section {
    position: absolute;
    bottom: 20px;
    left: 0;
    right: 0;
    padding: 0 15px;
    z-index: 1;

    .user-info {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px;
      background: rgba(255, 255, 255, 0.08);
      backdrop-filter: blur(10px);
      border: 1px solid rgba(255, 255, 255, 0.15);
      border-radius: 12px;
      cursor: pointer;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

      &:hover {
        background: rgba(255, 255, 255, 0.12);
        transform: translateY(-2px);
        box-shadow: 0 6px 20px rgba(0, 0, 0, 0.3);
      }

      .user-avatar {
        border: 2px solid rgba(255, 255, 255, 0.3);
        flex-shrink: 0;
      }

      .user-details {
        flex: 1;
        min-width: 0;
      }

      .user-name {
        font-size: 14px;
        font-weight: 600;
        color: white;
        margin-bottom: 2px;
        white-space: nowrap;
      }

      .user-role {
        font-size: 12px;
        color: rgba(255, 255, 255, 0.6);
      }

      .dropdown-icon {
        color: rgba(255, 255, 255, 0.7);
        font-size: 14px;
        flex-shrink: 0;
        transition: transform 0.3s ease;
      }

      &:hover .dropdown-icon {
        transform: rotate(180deg);
      }
    }
  }
}

.main-content {
  background: linear-gradient(135deg, #f5f7fa 0%, #e8eef5 100%);
  padding: 0;
  overflow-y: auto;
  position: relative;

  // 添加装饰性背景
  &::before {
    content: '';
    position: fixed;
    top: 0;
    right: 0;
    width: 500px;
    height: 500px;
    background: radial-gradient(circle, rgba(102, 126, 234, 0.03) 0%, transparent 70%);
    pointer-events: none;
    z-index: 0;
  }

  &::after {
    content: '';
    position: fixed;
    bottom: 0;
    left: 0;
    width: 400px;
    height: 400px;
    background: radial-gradient(circle, rgba(118, 75, 162, 0.03) 0%, transparent 70%);
    pointer-events: none;
    z-index: 0;
  }
}

// 用户下拉菜单样式
:deep(.el-dropdown-menu) {
  background: rgba(30, 30, 50, 0.95);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);

  .el-dropdown-menu__item {
    color: rgba(255, 255, 255, 0.8);
    padding: 10px 20px;
    display: flex;
    align-items: center;
    gap: 10px;
    transition: all 0.3s ease;

    .el-icon {
      font-size: 16px;
      color: #667eea;
    }

    span {
      font-size: 14px;
    }

    // 下拉菜单中的徽章样式
    .dropdown-badge {
      :deep(.el-badge__content) {
        background-color: #f56c6c;
        border-color: rgba(30, 30, 50, 0.95);
        font-size: 11px;
        height: 16px;
        line-height: 16px;
        padding: 0 5px;
        right: -8px;
        top: -8px;
      }

      span {
        position: relative;
      }
    }

    &:hover {
      background: rgba(102, 126, 234, 0.2);
      color: #fff;

      .el-icon {
        color: #764ba2;
      }
    }
  }

  .el-dropdown-menu__item--divided {
    border-top: 1px solid rgba(255, 255, 255, 0.1);
    margin-top: 4px;
    padding-top: 12px;
  }
}
</style>

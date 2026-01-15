<template>
  <el-container class="main-layout">
    <!-- 侧边栏 -->
    <el-aside width="240px" class="sidebar">
      <div class="logo">
        <h2>实验室协作平台</h2>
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
      </el-menu>
    </el-aside>

    <!-- 主内容区 -->
    <el-container>
      <!-- 头部 -->
      <el-header class="header">
        <div class="header-left">
          <h2>{{ pageTitle }}</h2>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userInfo?.avatar" />
              <span class="username">{{ userInfo?.realName || userInfo?.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="myHomepage">主页</el-dropdown-item>
                <el-dropdown-item command="myProfile">名片</el-dropdown-item>
                <el-dropdown-item command="profile">信息</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)
const userInfo = computed(() => userStore.userInfo)

const pageTitle = computed(() => {
  return route.meta.title || '实验室协作平台'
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
  } else if (command === 'profile') {
    router.push('/profile')
  }
}
</script>

<style scoped lang="scss">
.main-layout {
  height: 100vh;
}

.sidebar {
  background: linear-gradient(180deg, #1a1a2e 0%, #16213e 100%);
  color: #fff;

  .logo {
    padding: 30px 20px;
    text-align: center;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);

    h2 {
      font-size: 20px;
      font-weight: 600;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
    }
  }

  .nav-menu {
    border: none;
    background: transparent;
    padding: 20px 0;

    :deep(.el-menu-item) {
      color: rgba(255, 255, 255, 0.7);
      margin: 5px 15px;
      border-radius: 8px;

      &:hover {
        background: rgba(255, 255, 255, 0.1);
        color: #fff;
      }

      &.is-active {
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        color: #fff;
      }
    }
  }
}

.header {
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 30px;

  .header-left {
    h2 {
      font-size: 18px;
      font-weight: 600;
      color: #333;
      margin: 0;
    }
  }

  .header-right {
    .user-info {
      display: flex;
      align-items: center;
      gap: 10px;
      cursor: pointer;
      padding: 8px 12px;
      border-radius: 8px;
      transition: background 0.3s;

      &:hover {
        background: #f5f7fa;
      }

      .username {
        font-size: 14px;
        color: #333;
        font-weight: 500;
      }
    }
  }
}

.main-content {
  background: #f5f7fa;
  padding: 0;
  overflow-y: auto;
}
</style>

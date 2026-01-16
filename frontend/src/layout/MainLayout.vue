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
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const activeMenu = computed(() => route.path)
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
</style>

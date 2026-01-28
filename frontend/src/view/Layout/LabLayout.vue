<template>
  <div class="app-layout">
    <!-- 主内容区 -->
    <main class="main-container">
      <div class="content-wrapper">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
// 简化后的 LabLayout，导航栏已移至博客 Header
</script>

<style scoped lang="scss">
.app-layout {
  position: relative;
  min-height: 100vh;
}

.main-container {
  padding: 20px 0;
  margin-top: 60px; // 留出顶部导航栏的空间
}

.content-wrapper {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
}

@media (max-width: 640px) {
  .content-wrapper {
    padding: 0 16px;
  }
}
</style>

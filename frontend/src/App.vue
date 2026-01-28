<script setup lang='ts'>
import Live2D from '@/components/Live2D/index.vue'
</script>

<template>
  <!-- 星空颗粒效果 -->
  <div class="StarrySky">
    <StarrySky style="width: 100%; height: 700px;" />
  </div>

  <!-- 视图组件 -->
  <RouterView />

  <teleport to='#ToolBar'>
    <ToolBar />
  </teleport>

  <!-- Live2D 看板娘 -->
  <Live2D />

  <!-- 编辑器组件 -->
  <!-- <Editor /> -->
</template>

<style scoped>
.StarrySky {
  position: absolute;
  top: 0;
  overflow: hidden;
  width: 100%;
  height: 500px;
}
</style>

<style>
/* 移动端底部导航栏适配 */
@media (max-width: 900px) {
  body {
    padding-bottom: calc(60px + 16px + env(safe-area-inset-bottom, 0px)) !important;
  }
}
</style>
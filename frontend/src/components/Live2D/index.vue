<script setup lang="ts">
/**
 * Live2D 看板娘组件
 * 在网页左下角显示一个符合实验室主题的卡通人物
 */
import { onMounted, onUnmounted } from 'vue'

declare global {
  interface Window {
    L2Dwidget: {
      init: (config: object) => void
    }
  }
}

/**
 * 模型选择 - 选择适合实验室/学术风格的
 *
 * 推荐模型：
 * - Pio (bilibili-22) - 穿着校服的女学生，非常适合实验室
 * - Pio (bilibili-33) - 学院风女生
 * - hijiki - 可爱黑猫（萌宠风格）
 * - tororo - 可爱白猫
 * - koharu - 可爱女生
 * - haruto - 男生
 * - epsilon2_1 - 科技感机器人
 */

// 萌系 - 小春 (koharu) 可爱女生
const selectedModel = 'https://unpkg.com/live2d-widget-model-koharu@1.0.5/assets/koharu.model.json'

onMounted(() => {
  setTimeout(() => {
    initLive2D()
  }, 500)
})

const initLive2D = () => {
  if (!window.L2Dwidget) {
    console.warn('L2Dwidget 未加载')
    return
  }

  window.L2Dwidget.init({
    model: {
      jsonPath: selectedModel,
      scale: 1
    },
    display: {
      position: 'left',
      width: 120,
      height: 240,
      hOffset: 5,
      vOffset: -10
    },
    mobile: {
      show: true,
      scale: 0.5
    },
    react: {
      opacityDefault: 0.9,
      opacityOnHover: 1
    }
  })
}

onUnmounted(() => {
  const widget = document.getElementById('live2d-widget')
  if (widget) {
    widget.remove()
  }
})
</script>

<template>
  <div class="live2d-wrapper"></div>
</template>

<style lang="scss">
@import '@/styles/global.scss';

// Live2D 容器样式
#live2d-widget {
  position: fixed !important;
  left: 0 !important;
  bottom: 0 !important;
  z-index: 999 !important;
  pointer-events: none !important;

  canvas {
    border: none !important;
    pointer-events: auto !important;
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover {
      filter: drop-shadow(0 0 12px rgba($color, 0.6));
      transform: scale(1.02);
    }
  }
}

// 移动端适配 - 调整位置避免遮挡底部导航
@media (max-width: 900px) {
  #live2d-widget {
    bottom: 70px !important;

    canvas {
      width: 80px !important;
      height: 160px !important;
    }
  }
}
</style>


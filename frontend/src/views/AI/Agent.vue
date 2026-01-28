<template>
  <div class="ai-agent-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">
        <el-icon><MagicStick /></el-icon>
        AI 研究助手
      </h1>
      <p class="page-description">
        基于 GLM-4.6 大模型，提供论文解析、代码分析、智能改进等 AI 辅助功能
      </p>
    </div>

    <!-- 功能标签页 -->
    <el-tabs v-model="activeTab" class="ai-tabs">
      <!-- 超级智能体 -->
      <el-tab-pane label="超级智能体" name="agent">
        <AgentPanel />
      </el-tab-pane>

      <!-- 论文管理 -->
      <el-tab-pane label="论文库" name="papers">
        <PaperPanel />
      </el-tab-pane>

      <!-- 代码分析 -->
      <el-tab-pane label="代码分析" name="code-analysis">
        <CodeAnalysisPanel />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { MagicStick } from '@element-plus/icons-vue'
import PaperPanel from '@/components/ai/PaperPanel.vue'
import CodeAnalysisPanel from '@/components/ai/CodeAnalysisPanel.vue'
import AgentPanel from '@/components/ai/AgentPanel.vue'

const activeTab = ref('agent')
</script>

<style scoped lang="scss">
.ai-agent-page {
  max-width: 1400px;
  margin: 0 auto;
}

.page-header {
  text-align: center;
  margin-bottom: 32px;
  padding: 24px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-lg);
}

.page-title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 28px;
  font-weight: 700;
  color: var(--vp-c-text-1);
  margin: 0 0 12px 0;

  .el-icon {
    font-size: 32px;
    color: var(--vp-c-brand-1);
  }
}

.page-description {
  font-size: 14px;
  color: var(--vp-c-text-2);
  margin: 0;
  max-width: 600px;
  margin: 0 auto;
}

.ai-tabs {
  :deep(.el-tabs__header) {
    background: var(--vp-c-bg);
    border-radius: var(--vp-border-radius-lg);
    padding: 0 16px;
    margin-bottom: 16px;
  }

  :deep(.el-tabs__nav-wrap::after) {
    display: none;
  }

  :deep(.el-tabs__item) {
    font-size: 15px;
    font-weight: 500;
    color: var(--vp-c-text-2);
    padding: 0 20px;
    height: 48px;
    line-height: 48px;

    &:hover {
      color: var(--vp-c-brand-1);
    }

    &.is-active {
      color: var(--vp-c-brand-1);
      font-weight: 600;
    }
  }

  :deep(.el-tabs__active-bar) {
    background: var(--vp-c-brand-1);
    height: 3px;
    border-radius: 2px;
  }

  :deep(.el-tabs__content) {
    overflow: visible;
  }
}
</style>

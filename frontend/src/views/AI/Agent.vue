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

    <!-- AI 模型配置提醒 -->
    <el-alert
      v-if="!hasUserConfig && !dismissed"
      type="warning"
      :closable="true"
      @close="dismissed = true"
      class="config-reminder"
    >
      <template #title>
        <span style="display: flex; align-items: center; gap: 8px;">
          <el-icon><WarningFilled /></el-icon>
          建议配置自己的 AI 模型
        </span>
      </template>
      <template #default>
        <p>当前使用平台默认配置，可能存在配额限制。配置你自己的 API Key 可以：</p>
        <ul style="margin: 8px 0; padding-left: 20px;">
          <li>使用自己的 API 配额，不受平台限制</li>
          <li>选择更多模型提供商（智谱、通义千问、DeepSeek、豆包）</li>
          <li>保护数据隐私，API Key 加密存储</li>
        </ul>
        <el-button type="primary" size="small" @click="goToConfig">
          立即配置
        </el-button>
        <el-button size="small" @click="dismissed = true">
          暂不配置
        </el-button>
      </template>
    </el-alert>

    <!-- 功能标签页 -->
    <el-tabs v-model="activeTab" class="ai-tabs">
      <!-- 超级智能体 -->
      <el-tab-pane label="超级智能体" name="agent">
        <AgentPanel @check-config="checkUserConfig" />
      </el-tab-pane>

      <!-- 论文管理 -->
      <el-tab-pane label="论文库" name="papers">
        <PaperPanel />
      </el-tab-pane>

      <!-- 代码分析 -->
      <el-tab-pane label="代码分析" name="code-analysis">
        <CodeAnalysisPanel />
      </el-tab-pane>

      <!-- 模型配置 -->
      <el-tab-pane label="模型配置" name="model-config">
        <AIModelConfig @config-saved="handleConfigSaved" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { MagicStick, WarningFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import PaperPanel from '@/components/ai/PaperPanel.vue'
import CodeAnalysisPanel from '@/components/ai/CodeAnalysisPanel.vue'
import AgentPanel from '@/components/ai/AgentPanel.vue'
import AIModelConfig from '@/components/user/AIModelConfig.vue'

const activeTab = ref('agent')
const hasUserConfig = ref(false)
const dismissed = ref(false)

// 检查用户是否配置了自己的 AI 模型
const checkUserConfig = async () => {
  try {
    const token = localStorage.getItem('token')
    const response = await axios.get('/api/ai/user/config', {
      headers: { Authorization: token ? `Bearer ${token}` : '' }
    })

    if (response.data.code === 200) {
      const config = response.data.data
      // 检查是否有配置且启用
      hasUserConfig.value = config && config.enabled === 1
    }
  } catch (error) {
    console.error('获取用户配置失败:', error)
  }
}

// 配置保存后的回调
const handleConfigSaved = () => {
  checkUserConfig()
  ElMessage.success('配置已保存')
}

// 跳转到配置页
const goToConfig = () => {
  activeTab.value = 'model-config'
}

onMounted(() => {
  checkUserConfig()
})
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

.config-reminder {
  margin-bottom: 24px;

  :deep(.el-alert__content) {
    p {
      margin: 8px 0;
    }

    ul {
      margin: 8px 0;
      padding-left: 20px;

      li {
        margin: 4px 0;
      }
    }

    .el-button {
      margin-right: 8px;
    }
  }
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

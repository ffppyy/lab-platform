<template>
  <div class="code-analysis-panel">
    <div class="panel-content">
      <!-- 左侧输入区 -->
      <div class="input-section">
        <div class="section-header">
          <h3>代码输入</h3>
          <div class="header-actions">
            <el-button size="small" @click="clearCode">清空</el-button>
            <el-button size="small" type="primary" @click="analyzeCode" :loading="analyzing">
              <el-icon><MagicStick /></el-icon>
              分析代码
            </el-button>
          </div>
        </div>

        <div class="code-input-wrapper">
          <el-input
            v-model="codeInput"
            type="textarea"
            :rows="20"
            placeholder="请粘贴需要分析的 Python 代码..."
            class="code-textarea"
          />
        </div>

        <div class="file-path-input">
          <el-input
            v-model="filePath"
            placeholder="可选：输入文件路径（如 models/resnet.py）"
            clearable
          >
            <template #prefix>
              <el-icon><Folder /></el-icon>
            </template>
          </el-input>
        </div>
      </div>

      <!-- 右侧结果区 -->
      <div class="result-section">
        <div class="section-header">
          <h3>分析结果</h3>
          <div v-if="analysisResult" class="header-actions">
            <el-button size="small" @click="copyResult">复制结果</el-button>
          </div>
        </div>

        <div v-loading="analyzing" class="result-content">
          <el-empty v-if="!analyzing && !analysisResult" description="请输入代码并点击分析">
            <template #image>
              <el-icon :size="60" color="var(--vp-c-text-3)"><Code /></el-icon>
            </template>
          </el-empty>

          <div v-else-if="analysisResult" class="analysis-result">
            <!-- 基本信息 -->
            <div class="result-card">
              <h4>基本信息</h4>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">模型类型</span>
                  <el-tag type="primary">{{ analysisResult.modelType || '未识别' }}</el-tag>
                </div>
                <div class="info-item">
                  <span class="label">任务类型</span>
                  <el-tag type="success">{{ analysisResult.taskType || '未识别' }}</el-tag>
                </div>
                <div class="info-item">
                  <span class="label">框架</span>
                  <el-tag type="info">{{ analysisResult.framework || '未识别' }}</el-tag>
                </div>
              </div>
            </div>

            <!-- 组件分析 -->
            <div v-if="analysisResult.components?.length" class="result-card">
              <h4>识别的组件</h4>
              <div class="components-list">
                <el-tag
                  v-for="(comp, index) in analysisResult.components"
                  :key="index"
                  class="component-tag"
                >
                  {{ comp }}
                </el-tag>
              </div>
            </div>

            <!-- 改进建议 -->
            <div v-if="suggestion" class="result-card suggestion-card">
              <h4>改进建议</h4>
              <div class="suggestion-content">
                <div class="suggestion-item">
                  <span class="suggestion-label">推荐类别</span>
                  <el-tag type="warning">{{ suggestion.recommendedCategory }}</el-tag>
                </div>
                <div class="suggestion-item">
                  <span class="suggestion-label">原因</span>
                  <p>{{ suggestion.reason }}</p>
                </div>
                <div v-if="suggestion.specificMethods?.length" class="suggestion-item">
                  <span class="suggestion-label">推荐方法</span>
                  <ul>
                    <li v-for="(method, index) in suggestion.specificMethods" :key="index">
                      {{ method }}
                    </li>
                  </ul>
                </div>
                <div v-if="suggestion.expectedImprovement" class="suggestion-item">
                  <span class="suggestion-label">预期效果</span>
                  <p>{{ suggestion.expectedImprovement }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick, Code, Folder } from '@element-plus/icons-vue'
import { aiAPI } from '@/api'

const codeInput = ref('')
const filePath = ref('')
const analyzing = ref(false)
const analysisResult = ref(null)
const suggestion = ref(null)

const analyzeCode = async () => {
  if (!codeInput.value.trim()) {
    ElMessage.warning('请先输入代码')
    return
  }

  analyzing.value = true
  analysisResult.value = null
  suggestion.value = null

  try {
    const res = await aiAPI.analyzeCode({
      code: codeInput.value,
      filePath: filePath.value || undefined
    })

    if (res.code === 200) {
      analysisResult.value = res.data
      suggestion.value = res.data.suggestion
      ElMessage.success('分析完成')
    } else {
      ElMessage.error(res.msg || '分析失败')
    }
  } catch (error) {
    console.error('代码分析失败:', error)
    ElMessage.error('分析失败，请重试')
  } finally {
    analyzing.value = false
  }
}

const clearCode = () => {
  codeInput.value = ''
  filePath.value = ''
  analysisResult.value = null
  suggestion.value = null
}

const copyResult = () => {
  const text = JSON.stringify(analysisResult.value, null, 2)
  navigator.clipboard.writeText(text).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}
</script>

<style scoped lang="scss">
.code-analysis-panel {
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-lg);
  padding: 24px;
}

.panel-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  min-height: 600px;
}

.input-section,
.result-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--vp-c-divider);

  h3 {
    font-size: 16px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0;
  }

  .header-actions {
    display: flex;
    gap: 8px;
  }
}

.code-input-wrapper {
  flex: 1;

  :deep(.code-textarea) {
    .el-textarea__inner {
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 13px;
      line-height: 1.6;
      background: var(--vp-c-bg-soft);
    }
  }
}

.file-path-input {
  :deep(.el-input__wrapper) {
    background: var(--vp-c-bg-soft);
  }
}

.result-content {
  flex: 1;
  overflow-y: auto;
}

.analysis-result {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.result-card {
  background: var(--vp-c-bg-soft);
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-md);
  padding: 16px;

  h4 {
    font-size: 14px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0 0 12px 0;
  }
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;

  .info-item {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .label {
      font-size: 12px;
      color: var(--vp-c-text-3);
    }
  }
}

.components-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  .component-tag {
    font-size: 12px;
  }
}

.suggestion-card {
  border-color: var(--vp-c-brand-1);
  background: linear-gradient(135deg, var(--vp-c-bg-soft) 0%, rgba(var(--vp-c-brand-rgb), 0.05) 100%);
}

.suggestion-content {
  display: flex;
  flex-direction: column;
  gap: 12px;

  .suggestion-item {
    .suggestion-label {
      font-size: 12px;
      color: var(--vp-c-text-3);
      font-weight: 500;
    }

    p {
      font-size: 13px;
      color: var(--vp-c-text-2);
      margin: 4px 0 0 0;
      line-height: 1.6;
    }

    ul {
      margin: 4px 0 0 16px;
      padding: 0;

      li {
        font-size: 13px;
        color: var(--vp-c-text-2);
        margin-bottom: 4px;
      }
    }
  }
}

@media (max-width: 1024px) {
  .panel-content {
    grid-template-columns: 1fr;
  }
}
</style>

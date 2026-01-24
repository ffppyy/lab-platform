<template>
  <div class="code-improve-panel">
    <div class="panel-content">
      <!-- 左侧输入区 -->
      <div class="input-section">
        <div class="section-header">
          <h3>原始代码</h3>
          <div class="header-actions">
            <el-button size="small" @click="loadExample">加载示例</el-button>
            <el-button size="small" @click="clearAll">清空</el-button>
          </div>
        </div>

        <div class="code-input-wrapper">
          <el-input
            v-model="originalCode"
            type="textarea"
            :rows="18"
            placeholder="请粘贴需要改进的代码..."
            class="code-textarea"
          />
        </div>

        <div class="action-buttons">
          <el-button
            type="primary"
            size="large"
            @click="analyzeForImprovement"
            :loading="analyzing"
          >
            <el-icon><Search /></el-icon>
            分析并推荐论文
          </el-button>
          <el-button
            type="success"
            size="large"
            @click="runImprovement"
            :loading="improving"
          >
            <el-icon><MagicStick /></el-icon>
            一键智能改进
          </el-button>
        </div>
      </div>

      <!-- 中间：推荐论文 -->
      <div class="papers-section">
        <div class="section-header">
          <h3>相关论文推荐</h3>
          <el-badge :value="recommendedPapers.length" :hidden="recommendedPapers.length === 0">
            <el-icon><Document /></el-icon>
          </el-badge>
        </div>

        <div v-loading="analyzing" class="papers-list">
          <el-empty v-if="!analyzing && recommendedPapers.length === 0" description="先分析代码获取推荐论文">
            <template #image>
              <el-icon :size="50" color="var(--vp-c-text-3)"><Document /></el-icon>
            </template>
          </el-empty>

          <div v-else class="paper-cards">
            <div
              v-for="paper in recommendedPapers"
              :key="paper.id"
              class="paper-card"
              :class="{ selected: selectedPaper?.id === paper.id }"
              @click="selectPaper(paper)"
            >
              <h4 class="paper-title">{{ paper.title }}</h4>
              <p class="paper-method">{{ paper.methodName }}</p>
              <div class="paper-meta">
                <el-tag size="small" type="info">{{ paper.methodCategory || '未分类' }}</el-tag>
                <span class="similarity">相似度: {{ (paper.similarity * 100).toFixed(1) }}%</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：改进结果 -->
      <div class="result-section">
        <div class="section-header">
          <h3>改进后的代码</h3>
          <div v-if="improveResult" class="header-actions">
            <el-button size="small" @click="copyResult">复制</el-button>
            <el-button size="small" type="primary" @click="downloadResult">下载</el-button>
          </div>
        </div>

        <div v-loading="improving" class="result-content">
          <el-empty v-if="!improving && !improveResult" description="选择论文并点击改进按钮">
            <template #image>
              <el-icon :size="50" color="var(--vp-c-text-3)"><Code /></el-icon>
            </template>
          </el-empty>

          <div v-else-if="improveResult" class="improve-result">
            <!-- 参考论文 -->
            <div v-if="improveResult.referencePaper" class="ref-paper">
              <el-icon><Reading /></el-icon>
              <span>参考: {{ improveResult.referencePaper }}</span>
            </div>

            <!-- 改进说明 -->
            <div v-if="improveResult.explanation" class="explanation">
              <h4>改进说明</h4>
              <p>{{ improveResult.explanation }}</p>
            </div>

            <!-- 代码对比 -->
            <div class="code-comparison">
              <div class="code-block">
                <div class="code-header">
                  <span>原始代码</span>
                </div>
                <pre class="code-content">{{ originalCode }}</pre>
              </div>

              <div class="code-block improved">
                <div class="code-header">
                  <span>改进代码</span>
                  <el-tag size="small" type="success">AI 生成</el-tag>
                </div>
                <pre class="code-content">{{ improveResult.improvedCode }}</pre>
              </div>
            </div>

            <!-- 变更说明 -->
            <div v-if="improveResult.changes?.length" class="changes-list">
              <h4>主要变更</h4>
              <ul>
                <li v-for="(change, index) in improveResult.changes" :key="index">
                  {{ change }}
                </li>
              </ul>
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
import {
  Search,
  MagicStick,
  Document,
  Code,
  Reading
} from '@element-plus/icons-vue'
import { aiAPI } from '@/api'

const originalCode = ref('')
const analyzing = ref(false)
const improving = ref(false)
const recommendedPapers = ref([])
const selectedPaper = ref(null)
const improveResult = ref(null)

// 示例代码
const exampleCode = `import torch
import torch.nn as nn

class ResNet(nn.Module):
    def __init__(self, num_classes=10):
        super(ResNet, self).__init__()
        self.conv1 = nn.Conv2d(3, 64, kernel_size=3, stride=1, padding=1)
        self.bn1 = nn.BatchNorm2d(64)
        self.relu = nn.ReLU(inplace=True)
        self.layer1 = self._make_layer(64, 64, 2)
        self.layer2 = self._make_layer(64, 128, 2, stride=2)
        self.layer3 = self._make_layer(128, 256, 2, stride=2)
        self.layer4 = self._make_layer(256, 512, 2, stride=2)
        self.avgpool = nn.AdaptiveAvgPool2d((1, 1))
        self.fc = nn.Linear(512, num_classes)

    def _make_layer(self, in_channels, out_channels, blocks, stride=1):
        layers = []
        layers.append(nn.Conv2d(in_channels, out_channels, 3, stride, 1))
        layers.append(nn.BatchNorm2d(out_channels))
        layers.append(nn.ReLU(inplace=True))
        for _ in range(1, blocks):
            layers.append(nn.Conv2d(out_channels, out_channels, 3, 1, 1))
            layers.append(nn.BatchNorm2d(out_channels))
            layers.append(nn.ReLU(inplace=True))
        return nn.Sequential(*layers)

    def forward(self, x):
        x = self.conv1(x)
        x = self.bn1(x)
        x = self.relu(x)
        x = self.layer1(x)
        x = self.layer2(x)
        x = self.layer3(x)
        x = self.layer4(x)
        x = self.avgpool(x)
        x = torch.flatten(x, 1)
        x = self.fc(x)
        return x`

const loadExample = () => {
  originalCode.value = exampleCode
  ElMessage.success('示例代码已加载')
}

const clearAll = () => {
  originalCode.value = ''
  recommendedPapers.value = []
  selectedPaper.value = null
  improveResult.value = null
}

const analyzeForImprovement = async () => {
  if (!originalCode.value.trim()) {
    ElMessage.warning('请先输入代码')
    return
  }

  analyzing.value = true
  recommendedPapers.value = []
  improveResult.value = null

  try {
    const res = await aiAPI.improveAnalyze({ code: originalCode.value })
    if (res.code === 200) {
      recommendedPapers.value = res.data.recommendedPapers || []
      if (recommendedPapers.value.length > 0) {
        selectedPaper.value = recommendedPapers.value[0]
        ElMessage.success(`找到 ${recommendedPapers.value.length} 篇相关论文`)
      } else {
        ElMessage.warning('未找到相关论文，请先上传论文库')
      }
    } else {
      ElMessage.error(res.msg || '分析失败')
    }
  } catch (error) {
    console.error('分析失败:', error)
    ElMessage.error('分析失败，请重试')
  } finally {
    analyzing.value = false
  }
}

const selectPaper = (paper) => {
  selectedPaper.value = paper
}

const runImprovement = async () => {
  if (!originalCode.value.trim()) {
    ElMessage.warning('请先输入代码')
    return
  }

  improving.value = true
  improveResult.value = null

  try {
    const res = await aiAPI.improveRun({
      code: originalCode.value,
      paperId: selectedPaper.value?.id
    })

    if (res.code === 200) {
      improveResult.value = res.data
      ElMessage.success('代码改进完成')
    } else {
      ElMessage.error(res.msg || '改进失败')
    }
  } catch (error) {
    console.error('改进失败:', error)
    ElMessage.error('改进失败，请重试')
  } finally {
    improving.value = false
  }
}

const copyResult = () => {
  const text = improveResult.value?.improvedCode || ''
  navigator.clipboard.writeText(text).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

const downloadResult = () => {
  const text = improveResult.value?.improvedCode || ''
  const blob = new Blob([text], { type: 'text/plain' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'improved_code.py'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('下载成功')
}
</script>

<style scoped lang="scss">
.code-improve-panel {
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-lg);
  padding: 24px;
}

.panel-content {
  display: grid;
  grid-template-columns: 1fr 300px 1fr;
  gap: 20px;
  min-height: 650px;
}

.input-section,
.papers-section,
.result-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--vp-c-divider);

  h3 {
    font-size: 15px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0;
  }

  .header-actions {
    display: flex;
    gap: 6px;
  }
}

.code-input-wrapper {
  flex: 1;

  :deep(.code-textarea) {
    height: 100%;

    .el-textarea__inner {
      height: 100% !important;
      font-family: 'Consolas', 'Monaco', monospace;
      font-size: 12px;
      line-height: 1.5;
      background: var(--vp-c-bg-soft);
      resize: none;
    }
  }
}

.action-buttons {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.papers-list {
  flex: 1;
  overflow-y: auto;
}

.paper-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.paper-card {
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-md);
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: var(--vp-c-brand-1);
    background: var(--vp-c-brand-soft);
  }

  &.selected {
    border-color: var(--vp-c-brand-1);
    background: rgba(var(--vp-c-brand-rgb), 0.1);
  }

  .paper-title {
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0 0 6px 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .paper-method {
    font-size: 12px;
    color: var(--vp-c-text-2);
    margin: 0 0 8px 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .paper-meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 11px;

    .similarity {
      color: var(--vp-c-brand-1);
      font-weight: 500;
    }
  }
}

.result-content {
  flex: 1;
  overflow-y: auto;
}

.improve-result {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ref-paper {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  background: var(--vp-c-brand-soft);
  border-radius: var(--vp-border-radius-md);
  font-size: 12px;
  color: var(--vp-c-brand-1);

  span {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.explanation {
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  h4 {
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0 0 8px 0;
  }

  p {
    font-size: 12px;
    color: var(--vp-c-text-2);
    margin: 0;
    line-height: 1.6;
  }
}

.code-comparison {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.code-block {
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-md);
  overflow: hidden;

  &.improved {
    border-color: var(--vp-c-brand-1);
  }

  .code-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 12px;
    background: var(--vp-c-bg-soft);
    border-bottom: 1px solid var(--vp-c-border);
    font-size: 12px;
    font-weight: 500;
    color: var(--vp-c-text-2);
  }

  .code-content {
    margin: 0;
    padding: 12px;
    background: #1e1e1e;
    color: #d4d4d4;
    font-family: 'Consolas', 'Monaco', monospace;
    font-size: 11px;
    line-height: 1.5;
    overflow-x: auto;
    white-space: pre-wrap;
    word-break: break-all;
  }
}

.changes-list {
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  h4 {
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0 0 8px 0;
  }

  ul {
    margin: 0;
    padding-left: 20px;

    li {
      font-size: 12px;
      color: var(--vp-c-text-2);
      margin-bottom: 4px;
    }
  }
}

@media (max-width: 1280px) {
  .panel-content {
    grid-template-columns: 1fr;
    grid-template-rows: auto auto auto;
  }

  .action-buttons {
    grid-template-columns: 1fr;
  }

  .papers-list {
    max-height: 300px;
  }
}
</style>

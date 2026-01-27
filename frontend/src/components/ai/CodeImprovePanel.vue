<template>
  <div class="code-improve-panel">
    <!-- AI 思考展示面板 -->
    <AIThinkingPanel
      v-if="isStreaming || streamingContent || error"
      :streaming-content="streamingContent"
      :is-streaming="isStreaming"
      :current-step="currentStep"
      :completed-steps="completedSteps"
      :error="error"
      :can-stop="isStreaming"
      @stop="handleStop"
    />

    <div class="panel-content">
      <!-- 左侧输入区 -->
      <div class="input-section">
        <div class="section-header">
          <h3>原始代码</h3>
          <div class="header-actions">
            <el-button size="small" @click="selectFolder">
              <el-icon><Folder /></el-icon>
              上传文件夹
            </el-button>
            <el-button size="small" @click="loadExample">加载示例</el-button>
            <el-button size="small" @click="clearAll">清空</el-button>
          </div>
        </div>

        <!-- 文件树展示（上传文件夹后显示） -->
        <div v-if="folderFiles.length > 0" class="file-tree">
          <div class="file-tree-header">
            <span class="file-count">{{ folderFiles.length }} 个文件</span>
            <el-button size="small" text @click="clearFolder">清除</el-button>
          </div>
          <div class="file-list">
            <div
              v-for="file in folderFiles"
              :key="file.name"
              class="file-item"
              :class="{ active: selectedFile?.name === file.name }"
              @click="selectFile(file)"
            >
              <el-icon><Document /></el-icon>
              <span class="file-name">{{ file.name }}</span>
              <span v-if="file.isMain" class="main-badge">主文件</span>
            </div>
          </div>
        </div>

        <!-- 隐藏的文件夹输入 -->
        <input
          ref="folderInput"
          type="file"
          webkitdirectory
          directory
          multiple
          style="display: none"
          @change="handleFolderSelect"
        />

        <div class="code-input-wrapper">
          <el-input
            v-model="originalCode"
            type="textarea"
            :rows="16"
            placeholder="请粘贴需要改进的代码，或点击【上传文件夹】选择代码文件夹..."
            class="code-textarea"
          />
        </div>

        <!-- 配置选项 -->
        <div class="config-section">
          <el-form :inline="true" size="small">
            <el-form-item label="语言">
              <el-select v-model="language" placeholder="选择语言" style="width: 120px">
                <el-option label="Python" value="python" />
                <el-option label="Java" value="java" />
                <el-option label="C++" value="cpp" />
                <el-option label="JavaScript" value="javascript" />
              </el-select>
            </el-form-item>
            <el-form-item label="框架">
              <el-select v-model="framework" placeholder="选择框架" style="width: 140px">
                <el-option label="PyTorch" value="pytorch" />
                <el-option label="TensorFlow" value="tensorflow" />
                <el-option label="Keras" value="keras" />
                <el-option label="PaddlePaddle" value="paddlepaddle" />
                <el-option label="无" value="none" />
              </el-select>
            </el-form-item>
            <el-form-item label="改进方向">
              <el-select v-model="improveTarget" placeholder="自动" style="width: 140px" clearable>
                <el-option label="注意力机制" value="attention" />
                <el-option label="损失函数" value="loss" />
                <el-option label="架构改进" value="architecture" />
                <el-option label="训练策略" value="training" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>

        <div class="action-buttons">
          <el-button
            type="primary"
            size="large"
            @click="runImprovement"
            :loading="improving && !useStreaming"
            :disabled="!originalCode.trim() || (isStreaming && useStreaming)"
          >
            <el-icon><MagicStick /></el-icon>
            {{ isStreaming ? 'AI 分析中...' : 'AI 智能改进' }}
          </el-button>
        </div>
      </div>

      <!-- 右侧：改进结果 -->
      <div class="result-section">
        <div class="section-header">
          <h3>改进结果</h3>
          <div v-if="improveResult" class="header-actions">
            <el-button size="small" @click="copyResult">复制</el-button>
            <el-button size="small" type="primary" @click="downloadResult">下载</el-button>
          </div>
        </div>

        <div v-loading="improving && !useStreaming" class="result-content">
          <el-empty v-if="!improving && !isStreaming && !improveResult" description="输入代码后点击改进按钮">
            <template #image>
              <el-icon :size="50" color="var(--vp-c-text-3)"><Memo /></el-icon>
            </template>
          </el-empty>

          <div v-else-if="improveResult" class="improve-result">
            <!-- 改进说明 -->
            <div v-if="improveResult.explanation" class="explanation">
              <h4><el-icon><InfoFilled /></el-icon> 改进说明</h4>
              <p>{{ improveResult.explanation }}</p>
            </div>

            <!-- 参考论文 -->
            <div v-if="improveResult.references?.length" class="references">
              <h4><el-icon><Reading /></el-icon> 参考论文</h4>
              <div class="reference-list">
                <div
                  v-for="ref in improveResult.references"
                  :key="ref.paperId"
                  class="reference-item"
                >
                  <span class="ref-title">{{ ref.title }}</span>
                  <el-tag size="small" type="info">{{ ref.year }}</el-tag>
                </div>
              </div>
            </div>

            <!-- 变更列表 -->
            <div v-if="improveResult.changes?.length" class="changes">
              <h4><el-icon><Edit /></el-icon> 主要变更</h4>
              <div class="change-list">
                <div v-for="(change, index) in improveResult.changes" :key="index" class="change-item">
                  <el-tag size="small" :type="getChangeTypeTag(change.type)">
                    {{ getChangeTypeLabel(change.type) }}
                  </el-tag>
                  <span>{{ change.description }}</span>
                </div>
              </div>
            </div>

            <!-- 代码对比 -->
            <div class="code-comparison">
              <div class="code-tabs">
                <div
                  class="tab"
                  :class="{ active: activeTab === 'diff' }"
                  @click="activeTab = 'diff'"
                >
                  对比视图
                </div>
                <div
                  class="tab"
                  :class="{ active: activeTab === 'improved' }"
                  @click="activeTab = 'improved'"
                >
                  改进代码
                </div>
              </div>

              <div v-show="activeTab === 'diff'" class="diff-view">
                <div class="code-block original">
                  <div class="code-header"><span>原始代码</span></div>
                  <pre class="code-content">{{ originalCode }}</pre>
                </div>
                <div class="code-block improved">
                  <div class="code-header"><span>改进后</span><el-tag size="small" type="success">AI</el-tag></div>
                  <pre class="code-content">{{ improveResult.improvedCode }}</pre>
                </div>
              </div>

              <div v-show="activeTab === 'improved'" class="full-code-view">
                <pre class="code-content">{{ improveResult.improvedCode }}</pre>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  MagicStick,
  Memo,
  InfoFilled,
  Reading,
  Edit,
  Folder,
  Document
} from '@element-plus/icons-vue'
import { aiAPI } from '@/api'
import AIThinkingPanel from './AIThinkingPanel.vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

// 调试日志
onMounted(() => {
  console.log("CodeImprovePanel mounted")
  console.log("folderInput:", folderInput.value)
})

const originalCode = ref('')
const language = ref('python')
const framework = ref('pytorch')
const improveTarget = ref('')
const improving = ref(false)
const improveResult = ref(null)
const activeTab = ref('diff')
const useStreaming = ref(true)

// 文件夹上传相关
const folderInput = ref(null)
const folderFiles = ref([])
const selectedFile = ref(null)

// 流式相关状态
const isStreaming = ref(false)
const streamingContent = ref('')
const currentStep = ref(null)
const completedSteps = ref([])
const error = ref('')
let sseClient = null

// 示例代码
const exampleCode = `import torch
import torch.nn as nn

class SimpleCNN(nn.Module):
    def __init__(self, num_classes=10):
        super(SimpleCNN, self).__init__()
        self.conv1 = nn.Conv2d(3, 64, kernel_size=3, padding=1)
        self.conv2 = nn.Conv2d(64, 128, kernel_size=3, padding=1)
        self.conv3 = nn.Conv2d(128, 256, kernel_size=3, padding=1)
        self.pool = nn.MaxPool2d(2, 2)
        self.fc = nn.Linear(256 * 4 * 4, num_classes)
        self.relu = nn.ReLU()

    def forward(self, x):
        x = self.pool(self.relu(self.conv1(x)))
        x = self.pool(self.relu(self.conv2(x)))
        x = self.pool(self.relu(self.conv3(x)))
        x = x.view(-1, 256 * 4 * 4)
        x = self.fc(x)
        return x`

const loadExample = () => {
  originalCode.value = exampleCode
  ElMessage.success('示例代码已加载')
}

const clearAll = () => {
  originalCode.value = ''
  improveResult.value = null
  activeTab.value = 'diff'
  clearFolder()
  resetStreamingState()
}

// 文件夹上传功能
const selectFolder = () => {
  folderInput.value?.click()
}

const handleFolderSelect = async (event) => {
  const files = event.target.files
  if (!files || files.length === 0) return

  // 筛选 Python 文件
  const pythonFiles = Array.from(files).filter(f => f.name.endsWith('.py'))

  if (pythonFiles.length === 0) {
    ElMessage.warning('未找到 Python 文件')
    return
  }

  // 查找主文件
  const mainKeywords = ['train', 'main', 'model']
  let mainFile = pythonFiles[0]
  let mainFileIndex = 0

  for (let i = 0; i < pythonFiles.length; i++) {
    const name = pythonFiles[i].name.toLowerCase()
    for (const keyword of mainKeywords) {
      if (name.includes(keyword)) {
        mainFile = pythonFiles[i]
        mainFileIndex = i
        break
      }
    }
  }

  // 构建文件列表
  folderFiles.value = pythonFiles.map((f, index) => ({
    name: f.webkitRelativePath || f.name,
    raw: f,
    isMain: index === mainFileIndex
  }))

  ElMessage.success(`已选择 ${pythonFiles.length} 个 Python 文件`)

  // 自动选择主文件并读取代码
  await selectFile(folderFiles.value[mainFileIndex])
}

const selectFile = async (file) => {
  selectedFile.value = file

  try {
    const code = await file.raw.text()
    originalCode.value = code
  } catch (err) {
    ElMessage.error('读取文件失败')
  }
}

const clearFolder = () => {
  folderFiles.value = []
  selectedFile.value = null
  if (folderInput.value) {
    folderInput.value.value = ''
  }
}

const resetStreamingState = () => {
  isStreaming.value = false
  streamingContent.value = ''
  currentStep.value = null
  completedSteps.value = []
  error.value = ''
  if (sseClient) {
    sseClient.abort()
    sseClient = null
  }
}

const handleStop = () => {
  if (sseClient) {
    sseClient.abort()
    sseClient = null
  }
  isStreaming.value = false
  currentStep.value = null
  ElMessage.info('已停止分析')
}

const runImprovement = async () => {
  if (!originalCode.value.trim()) {
    ElMessage.warning('请先输入代码')
    return
  }

  // 如果是从文件夹上传的，使用文件夹上传接口
  if (folderFiles.value.length > 0) {
    await runFolderAnalysis()
  } else {
    // 使用流式输出
    if (useStreaming.value) {
      runImprovementStream()
    } else {
      await runImprovementNormal()
    }
  }
}

// 文件夹流式分析
const runFolderAnalysis = async () => {
  resetStreamingState()
  isStreaming.value = true
  improveResult.value = null

  const formData = new FormData()
  folderFiles.value.forEach(f => {
    formData.append('files', f.raw)
  })

  try {
    const response = await fetch('/api/ai/stream/folder/upload', {
      method: 'POST',
      headers: {
        'Authorization': 'Bearer ' + userStore.token
      },
      body: formData
    })

    if (!response.ok) throw new Error('上传失败')

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    const readStream = () => {
      reader.read().then(({ done, value }) => {
        if (done) {
          isStreaming.value = false
          return
        }
        const chunk = decoder.decode(value, { stream: true })
        buffer += chunk
        const lines = buffer.split('\n\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (!line.trim()) continue
          processSSELine(line)
        }
        readStream()
      })
    }
    readStream()

  } catch (err) {
    error.value = '上传失败: ' + err.message
    isStreaming.value = false
    ElMessage.error('上传失败')
  }
}

const runImprovementStream = () => {
  resetStreamingState()
  isStreaming.value = true
  improveResult.value = null

  fetch('/api/ai/stream/code/improve', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${userStore.token}`
    },
    body: JSON.stringify({
      userCode: originalCode.value,
      language: language.value,
      framework: framework.value,
      improveTarget: improveTarget.value || undefined,
      taskDescription: ''
    })
  }).then(response => {
    if (!response.ok) throw new Error('请求失败')

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    const readStream = () => {
      reader.read().then(({ done, value }) => {
        if (done) {
          isStreaming.value = false
          return
        }
        const chunk = decoder.decode(value, { stream: true })
        buffer += chunk
        const lines = buffer.split('\n\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (!line.trim()) continue
          processSSELine(line)
        }
        readStream()
      })
    }
    readStream()

  }).catch(err => {
    error.value = '请求失败: ' + err.message
    isStreaming.value = false
    ElMessage.error('改进失败')
  })
}

const processSSELine = (line) => {
  const eventMatch = line.match(/^event:\\s*(.+)(?:\\n|$)/m)
  const dataMatch = line.match(/^data:\\s*(.+)(?:\\n|$)/m)

  if (dataMatch) {
    try {
      const data = JSON.parse(dataMatch[1])
      handleSSEMessage(eventMatch ? eventMatch[1] : 'message', data)
    } catch (e) {
      console.error('解析 SSE 消息失败:', e)
    }
  }
}

const handleSSEMessage = (event, data) => {
  switch (event) {
    case 'step_start':
      currentStep.value = {
        name: formatStepName(data.step),
        description: data.content || formatStepName(data.step)
      }
      break
    case 'step_progress':
      if (currentStep.value) {
        currentStep.value.progress = data.progress
        currentStep.value.showProgress = true
      }
      break
    case 'step_complete':
      completedSteps.value.push({
        title: formatStepName(data.step),
        description: data.content || formatStepName(data.step) + '完成'
      })
      if (currentStep.value) {
        currentStep.value.showProgress = false
      }
      currentStep.value = null
      break
    case 'content_chunk':
      streamingContent.value += data.content || ''
      break
    case 'done':
      isStreaming.value = false
      currentStep.value = null
      if (data.data?.result) {
        improveResult.value = data.data.result
      }
      ElMessage.success('代码改进完成')
      break
    case 'error':
      error.value = data.content || data.message || '处理失败'
      isStreaming.value = false
      ElMessage.error('改进失败')
      break
  }
}

const runImprovementNormal = async () => {
  improving.value = true
  improveResult.value = null

  try {
    const res = await aiAPI.improveCode({
      userCode: originalCode.value,
      language: language.value,
      framework: framework.value,
      improveTarget: improveTarget.value || undefined,
      taskDescription: ''
    })

    if (res.code === 200) {
      improveResult.value = res.data
      ElMessage.success('代码改进完成')
    } else {
      ElMessage.error(res.msg || '改进失败')
    }
  } catch (err) {
    console.error('改进失败:', err)
    ElMessage.error('改进失败，请重试')
  } finally {
    improving.value = false
  }
}

const formatStepName = (step) => {
  const stepNames = {
    'analyze_code': '分析代码',
    'search_papers': '检索论文',
    'generate_code': '生成方案',
    'analyze_structure': '分析文件结构',
    'find_main': '查找主文件',
    'init': '初始化'
  }
  return stepNames[step] || step
}

const copyResult = () => {
  const text = improveResult.value?.improvedCode || ''
  navigator.clipboard.writeText(text).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

const downloadResult = () => {
  const text = improveResult.value?.improvedCode || ''
  const ext = language.value === 'python' ? 'py' : language.value
  const blob = new Blob([text], { type: 'text/plain' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `improved_code.${ext}`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('下载成功')
}

const getChangeTypeTag = (type) => {
  const map = {
    attention: 'warning',
    loss: 'success',
    architecture: 'primary',
    training: 'info'
  }
  return map[type] || ''
}

const getChangeTypeLabel = (type) => {
  const map = {
    attention: '注意力',
    loss: '损失函数',
    architecture: '架构',
    training: '训练'
  }
  return map[type] || type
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
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  min-height: 600px;
}

.input-section,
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

// 文件树样式
.file-tree {
  margin-bottom: 12px;
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);
  border: 1px solid var(--vp-c-border);
}

.file-tree-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--vp-c-divider);

  .file-count {
    font-size: 12px;
    color: var(--vp-c-text-2);
  }
}

.file-list {
  max-height: 150px;
  overflow-y: auto;
}

.file-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  cursor: pointer;
  border-radius: var(--vp-border-radius-sm);
  transition: background 0.2s;

  &:hover {
    background: var(--vp-c-bg);
  }

  &.active {
    background: var(--vp-c-brand-soft);
    color: var(--vp-c-brand-1);
  }

  .file-name {
    flex: 1;
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .main-badge {
    font-size: 10px;
    padding: 2px 6px;
    background: var(--vp-c-brand-1);
    color: white;
    border-radius: 4px;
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

.config-section {
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  :deep(.el-form) {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  :deep(.el-form-item) {
    margin-bottom: 0;
  }
}

.action-buttons {
  display: flex;
  gap: 10px;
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

.explanation {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: rgba(var(--vp-c-brand-rgb), 0.1);
  border: 1px solid var(--vp-c-brand-1);
  border-radius: var(--vp-border-radius-md);

  h4 {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-brand-1);
    margin: 0;
  }

  p {
    font-size: 12px;
    color: var(--vp-c-text-2);
    margin: 0;
    line-height: 1.6;
  }
}

.references {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  h4 {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0;
  }

  .reference-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .reference-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px;
    background: var(--vp-c-bg);
    border-radius: var(--vp-border-radius-sm);

    .ref-title {
      font-size: 12px;
      color: var(--vp-c-text-2);
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

.changes {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  h4 {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0;
  }

  .change-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .change-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px;
    background: var(--vp-c-bg);
    border-radius: var(--vp-border-radius-sm);

    span {
      font-size: 12px;
      color: var(--vp-c-text-2);
    }
  }
}

.code-comparison {
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-md);
  overflow: hidden;
}

.code-tabs {
  display: flex;
  background: var(--vp-c-bg-soft);
  border-bottom: 1px solid var(--vp-c-border);

  .tab {
    padding: 10px 20px;
    font-size: 13px;
    color: var(--vp-c-text-2);
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;

    &:hover {
      color: var(--vp-c-brand-1);
    }

    &.active {
      color: var(--vp-c-brand-1);
      border-bottom-color: var(--vp-c-brand-1);
    }
  }
}

.diff-view {
  display: flex;
  flex-direction: column;
}

.code-block {
  border-bottom: 1px solid var(--vp-c-border);

  &:last-child {
    border-bottom: none;
  }

  &.improved {
    .code-header {
      background: rgba(var(--vp-c-brand-rgb), 0.1);
    }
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

.full-code-view {
  .code-content {
    margin: 0;
    padding: 12px;
    background: #1e1e1e;
    color: #d4d4d4;
    font-family: 'Consolas', 'Monaco', monospace;
    font-size: 12px;
    line-height: 1.5;
    overflow-x: auto;
    white-space: pre-wrap;
    word-break: break-all;
  }
}

@media (max-width: 1024px) {
  .panel-content {
    grid-template-columns: 1fr;
  }
}
</style>

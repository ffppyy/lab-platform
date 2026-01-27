<template>
  <div class="code-analysis-panel">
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
          <h3>代码输入</h3>
          <div class="header-actions">
            <el-button size="small" @click="selectFolder">
              <el-icon><Folder /></el-icon>
              上传文件夹
            </el-button>
            <el-button size="small" @click="clearCode">清空</el-button>
            <el-button size="small" type="primary" @click="analyzeCode" :loading="analyzing" :disabled="!canAnalyze">
              <el-icon><MagicStick /></el-icon>
              {{ isStreaming ? 'AI 分析中...' : '分析代码' }}
            </el-button>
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
            >
              <el-icon><Document /></el-icon>
              <span class="file-name">{{ file.name }}</span>
            </div>
          </div>
        </div>

        <!-- 论文选择 -->
        <div v-if="folderFiles.length > 0" class="paper-selector">
          <div class="selector-header">
            <span class="selector-label">选择关联论文</span>
            <span class="selector-required">*</span>
          </div>
          <el-select
            v-model="selectedPaperId"
            placeholder="请选择论文"
            filterable
            @change="handlePaperChange"
            style="width: 100%">
            <el-option
              v-for="paper in papers"
              :key="paper.id"
              :label="paper.title"
              :value="paper.id">
              <div class="paper-option">
                <span class="paper-title">{{ paper.title }}</span>
                <span class="paper-method">{{ paper.methodName || '-' }}</span>
              </div>
            </el-option>
          </el-select>
          <div v-if="selectedPaper" class="selected-paper-info">
            <div class="info-item"><span class="label">方法类别:</span>{{ selectedPaper.methodCategory || '-' }}</div>
            <div class="info-item"><span class="label">方法描述:</span>{{ (selectedPaper.methodDescription || '-').substring(0, 100) }}...</div>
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
            v-model="codeInput"
            type="textarea"
            :rows="20"
            placeholder="请粘贴需要分析的 Python 代码，或点击【上传文件夹】选择代码文件夹（需先选择关联论文）..."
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

        <!-- 调试信息 -->
        <div style="background: #f0f0f0; padding: 10px; margin-bottom: 10px; font-size: 12px;">
          <div><strong>调试信息:</strong></div>
          <div>isStreaming: {{ isStreaming }}</div>
          <div>streamingContent length: {{ streamingContent.length }}</div>
          <div>currentStep: {{ currentStep ? currentStep.name : 'null' }}</div>
          <div>completedSteps: {{ completedSteps.length }}</div>
          <div>folderFiles: {{ folderFiles.length }}</div>
          <div v-if="error" style="color: red;">Error: {{ error }}</div>
        </div>

        <div v-loading="analyzing && !useStreaming" class="result-content">
          <el-empty v-if="!analyzing && !isStreaming && !analysisResult && !streamingContent" description="请输入代码并点击分析">
            <template #image>
              <el-icon :size="60" color="var(--vp-c-text-3)"><Document /></el-icon>
            </template>
          </el-empty>

          <!-- 流式分析结果 -->
          <div v-if="isStreaming || streamingContent" class="analysis-result streaming-result">
            <div class="result-card">
              <h4>AI 分析中... {{ isStreaming ? '(进行中)' : '(完成)' }}</h4>
              <div v-if="currentStep" class="debug-step">
                当前步骤: {{ currentStep.name }} - {{ currentStep.description }}
              </div>
              <div v-if="completedSteps.length" class="debug-steps">
                已完成步骤: {{ completedSteps.map(s => s.title).join(', ') }}
              </div>
              <div class="streaming-content">
                <pre>{{ streamingContent || '(等待AI输出...)' }}</pre>
              </div>
            </div>
          </div>

          <!-- 最终分析结果 -->
          <div v-else-if="analysisResult" class="analysis-result">
            <!-- 基本信息 -->
            <div class="result-card">
              <h4>基本信息</h4>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">模型/论文</span>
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

            <!-- 完整分析文本 -->
            <div v-if="analysisResult.fullAnalysis" class="result-card">
              <h4>完整分析</h4>
              <div class="full-analysis">{{ analysisResult.fullAnalysis }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick, Document, Folder } from '@element-plus/icons-vue'
import { aiAPI } from '@/api'
import AIThinkingPanel from './AIThinkingPanel.vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const codeInput = ref('')
const filePath = ref('')
const analyzing = ref(false)
const analysisResult = ref(null)
const suggestion = ref(null)

// 文件夹上传相关
const folderInput = ref(null)
const folderFiles = ref([])

// 论文选择相关
const papers = ref([])
const selectedPaperId = ref(null)
const selectedPaper = ref(null)

// 流式相关状态
const isStreaming = ref(false)
const streamingContent = ref('')
const currentStep = ref(null)
const completedSteps = ref([])
const error = ref('')
const useStreaming = ref(true)
let sseClient = null

// 加载论文列表
const fetchPapers = async () => {
  try {
    const res = await aiAPI.getPapersList()
    if (res.code === 200) {
      papers.value = res.data || []
    }
  } catch (err) {
    console.error('获取论文列表失败:', err)
  }
}

const handlePaperChange = (paperId) => {
  selectedPaperId.value = paperId
  selectedPaper.value = papers.value.find(p => p.id === paperId)
}

// 组件挂载时加载论文列表
onMounted(() => {
  fetchPapers()
})

// 是否可以开始分析
const canAnalyze = computed(() => {
  if (folderFiles.value.length > 0) {
    return selectedPaperId.value !== null
  }
  return codeInput.value.trim() !== ''
})

const analyzeCode = async () => {
  // 如果有文件夹上传，使用流式分析整个文件夹
  if (folderFiles.value.length > 0) {
    await runFolderAnalysis()
    return
  }

  // 单个代码分析
  if (!codeInput.value.trim()) {
    ElMessage.warning('请先输入代码')
    return
  }

  analyzing.value = true
  analysisResult.value = null
  streamingContent.value = ''
  resetStreamingState()

  try {
    const res = await aiAPI.analyzeCode({
      code: codeInput.value,
      filePath: filePath.value || undefined
    })

    if (res.code === 200) {
      analysisResult.value = {
        ...res.data,
        fullAnalysis: res.data.suggestion?.reason || ''
      }
      suggestion.value = res.data.suggestion
      ElMessage.success('分析完成')
    } else {
      ElMessage.error(res.msg || '分析失败')
    }
  } catch (err) {
    console.error('代码分析失败:', err)
    ElMessage.error('分析失败，请重试')
  } finally {
    analyzing.value = false
  }
}

// 文件夹流式分析
const runFolderAnalysis = async () => {
  // 验证是否选择了论文
  if (!selectedPaperId.value) {
    ElMessage.warning('请先选择关联论文')
    return
  }
  console.log('=== runFolderAnalysis called ===')
  console.log('folderFiles:', folderFiles.value.length)
  console.log('userToken:', userStore.token ? 'exists' : 'MISSING')
  resetStreamingState()
  isStreaming.value = true
  analysisResult.value = null
  streamingContent.value = ''
  console.log('isStreaming set to true')

  const formData = new FormData()
  formData.append('paperId', selectedPaperId.value)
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
    let currentEvent = null
    let currentData = null

    // Process a single SSE line - defined inside runFolderAnalysis to access currentEvent/currentData via closure
    const processSSELineRaw = (line, dispatchCallback) => {
      const trimmed = line.trim()
      if (!trimmed) {
        // Empty line - dispatch accumulated event
        dispatchCallback()
        return
      }

      if (trimmed.startsWith('event:')) {
        currentEvent = trimmed.substring(6).trim()
      } else if (trimmed.startsWith('data:')) {
        currentData = trimmed.substring(5).trim()
      }
    }

    console.log('Starting to read stream...')

    const readStream = () => {
      reader.read().then(({ done, value }) => {
        if (done) {
          console.log('Stream done, processing remaining buffer')
          // Process remaining buffer content
          if (buffer) {
            const remainingLines = buffer.split('\n')
            for (const line of remainingLines) {
              processSSELineRaw(line, () => {
                if (currentEvent && currentData) {
                  handleSSEEvent(currentEvent, currentData)
                  currentEvent = null
                  currentData = null
                }
              })
            }
          }
          // Dispatch final pending event
          if (currentEvent && currentData) {
            handleSSEEvent(currentEvent, currentData)
          }
          isStreaming.value = false
          console.log('Stream complete')
          return
        }

        const chunk = decoder.decode(value, { stream: true })
        console.log('Received chunk:', chunk.length, 'chars')
        buffer += chunk

        // Split by single newline and process
        const lines = buffer.split('\n')
        // Keep last incomplete line
        buffer = lines.pop() || ''

        for (const line of lines) {
          processSSELineRaw(line, () => {
            if (currentEvent && currentData) {
              handleSSEEvent(currentEvent, currentData)
              currentEvent = null
              currentData = null
            }
          })
        }

        readStream()
      }).catch(err => {
        console.error('Stream error:', err)
        isStreaming.value = false
        error.value = 'Stream error: ' + err.message
      })
    }

    readStream()

  } catch (err) {
    error.value = '上传失败: ' + err.message
    isStreaming.value = false
    ElMessage.error('分析失败')
  }
}

const handleSSEEvent = (eventName, dataStr) => {
  console.log('SSE Event:', eventName, 'Data:', dataStr.substring(0, 100))
  try {
    const data = JSON.parse(dataStr)
    handleSSEMessage(eventName, data)
  } catch (e) {
    console.error('Failed to parse SSE data:', e)
  }
}

const processSSELine = (line) => {
  console.log('SSE Line:', line)
  const eventMatch = line.match(/^event:\s*(.+)(?:\n|$)/m)
  const dataMatch = line.match(/^data:\s*(.+)(?:\n|$)/m)
  console.log('Event match:', eventMatch)
  console.log('Data match:', dataMatch)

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
    case 'step_message':
      if (currentStep.value) {
        currentStep.value.message = data.content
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
      // 解析分析结果
      if (data.data) {
        parseAnalysisResult(data.data)
      }
      ElMessage.success('代码分析完成')
      break
    case 'error':
      error.value = data.content || data.message || '分析失败'
      isStreaming.value = false
      ElMessage.error('分析失败')
      break
  }
}

const parseAnalysisResult = (data) => {
  // 从AI分析文本中提取结构化信息
  const fullText = data.aiAnalysis || streamingContent.value || ''

  analysisResult.value = {
    modelType: extractModelType(fullText),
    taskType: extractTaskType(fullText),
    framework: extractFramework(fullText),
    components: extractComponents(fullText),
    fullAnalysis: fullText,
    fileCount: data.fileCount || folderFiles.value.length,
    mainFile: data.mainFile || ''
  }
}

const extractModelType = (text) => {
  const patterns = [
    /(?:implements?|represents?|based on|is\s+a)\s+(?:the\s+)?([A-Z][a-zA-Z0-9]+)(?:\s+architecture|\s+model|\s+network)?/i,
    /(?:Model|Architecture|Network)\s*:?\s*([A-Z][a-z0-9]+)/i,
    /identified\s+as\s+([A-Z][a-zA-Z0-9]+)/i
  ]
  for (const p of patterns) {
    const match = text.match(p)
    if (match) return match[1]
  }
  return '未知模型'
}

const extractTaskType = (text) => {
  const tasks = ['classification', 'detection', 'segmentation', 'generation', 'recognition', 'NLP']
  for (const task of tasks) {
    if (text.toLowerCase().includes(task)) {
      return task.charAt(0).toUpperCase() + task.slice(1)
    }
  }
  return '未知任务'
}

const extractFramework = (text) => {
  if (text.toLowerCase().includes('pytorch') || text.includes('torch.')) return 'PyTorch'
  if (text.toLowerCase().includes('tensorflow') || text.includes('tf.')) return 'TensorFlow'
  if (text.toLowerCase().includes('keras')) return 'Keras'
  if (text.toLowerCase().includes('paddle')) return 'PaddlePaddle'
  return '未知框架'
}

const extractComponents = (text) => {
  const components = []
  const keywords = ['Attention', 'Conv', 'Linear', 'LSTM', 'Transformer', 'ResNet', 'BN', 'ReLU', 'Dropout', 'Pool']
  for (const kw of keywords) {
    if (text.includes(kw)) {
      components.push(kw)
    }
  }
  return components
}

const formatStepName = (step) => {
  const stepNames = {
    'analyze_structure': '分析文件结构',
    'find_main': '查找主文件',
    'collect_code': '收集代码文件',
    'analyze_code': 'AI分析代码'
  }
  return stepNames[step] || step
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

const clearCode = () => {
  codeInput.value = ''
  filePath.value = ''
  analysisResult.value = null
  suggestion.value = null
  streamingContent.value = ''
  clearFolder()
  resetStreamingState()
}

const copyResult = () => {
  const text = analysisResult.value?.fullAnalysis || JSON.stringify(analysisResult.value, null, 2)
  navigator.clipboard.writeText(text).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

// 文件夹上传功能
const selectFolder = () => {
  folderInput.value?.click()
}

const handleFolderSelect = async (event) => {
  const files = event.target.files
  if (!files || files.length === 0) return

  const pythonFiles = Array.from(files).filter(f => f.name.endsWith('.py'))

  if (pythonFiles.length === 0) {
    ElMessage.warning('未找到 Python 文件')
    return
  }

  folderFiles.value = pythonFiles.map(f => ({
    name: f.webkitRelativePath || f.name,
    raw: f
  }))

  ElMessage.success(`已选择 ${pythonFiles.length} 个 Python 文件，点击分析按钮开始AI分析`)
}

const clearFolder = () => {
  folderFiles.value = []
  if (folderInput.value) {
    folderInput.value.value = ''
  }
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

.paper-selector {
  margin-bottom: 12px;
  padding: 12px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);
  border: 1px solid var(--vp-c-border);

  .selector-header {
    display: flex;
    align-items: center;
    gap: 4px;
    margin-bottom: 8px;

    .selector-label {
      font-size: 13px;
      font-weight: 500;
      color: var(--vp-c-text-1);
    }

    .selector-required {
      color: #f56c6c;
    }
  }

  .paper-option {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .paper-title {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .paper-method {
      color: #409eff;
      font-size: 12px;
      margin-left: 8px;
    }
  }

  .selected-paper-info {
    margin-top: 8px;
    padding: 8px;
    background: var(--vp-c-bg);
    border-radius: 4px;

    .info-item {
      font-size: 12px;
      margin-bottom: 4px;

      .label {
        color: var(--vp-c-text-2);
        margin-right: 4px;
      }
    }
  }
}

.file-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: var(--vp-border-radius-sm);
  transition: background 0.2s;

  &:hover {
    background: var(--vp-c-bg);
  }

  .file-name {
    flex: 1;
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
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

.full-analysis {
  font-size: 13px;
  color: var(--vp-c-text-2);
  line-height: 1.6;
  white-space: pre-wrap;
}

.streaming-result {
  .streaming-content {
    font-size: 13px;
  color: var(--vp-c-text-2);
  line-height: 1.6;
}
}

@media (max-width: 1024px) {
  .panel-content {
    grid-template-columns: 1fr;
  }
}
</style>
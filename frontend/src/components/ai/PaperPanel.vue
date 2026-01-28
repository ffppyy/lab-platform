<template>
  <div class="paper-panel">
    <!-- AI 思考展示面板 -->
    <AIThinkingPanel
      v-if="showThinkingPanel"
      :streaming-content="aiAnalysisResult"
      :is-streaming="isStreaming"
      :current-step="currentStepObj"
      :completed-steps="completedSteps"
      :step-messages="stepMessages"
      :error="streamError"
      :can-stop="false"
      @close="closeThinkingPanel"
    />

    <!-- 步骤 1: 输入论文信息 -->
    <div v-if="workflowStep === 1" class="step-section">
      <div class="step-header">
        <h3>步骤 1: 输入论文信息</h3>
        <p class="step-desc">请填写论文的基本信息，这些信息将用于 AI 分析</p>
      </div>

      <el-form :model="paperForm" label-position="top" class="paper-form">
        <el-form-item label="论文标题" required>
          <el-input v-model="paperForm.title" placeholder="请输入论文标题" />
        </el-form-item>

        <el-form-item label="摘要" required>
          <el-input
            v-model="paperForm.abstractText"
            type="textarea"
            :rows="8"
            placeholder="请输入论文摘要（可以是复制粘贴的文本）"
          />
        </el-form-item>

        <el-form-item label="方法描述" required>
          <el-input
            v-model="paperForm.methodDescription"
            type="textarea"
            :rows="8"
            placeholder="请输入方法描述（可以是复制粘贴的文本）"
          />
        </el-form-item>

        <el-form-item>
          <el-col :span="12">
            <el-form-item label="会议/期刊">
              <el-input v-model="paperForm.venue" placeholder="如: NeurIPS, CVPR" />
            </el-form-item>
          </el-col>
          <el-col :span="12" style="padding-left: 10px;">
            <el-form-item label="年份">
              <el-input-number v-model="paperForm.year" :min="1990" :max="2030" placeholder="年份" />
            </el-form-item>
          </el-col>
        </el-form-item>
      </el-form>

      <div class="form-actions">
        <el-button type="primary" @click="startAIAnalysis" :loading="analyzing">
          开始 AI 分析
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
    </div>

    <!-- 步骤 2: AI 分析结果确认 -->
    <div v-if="workflowStep === 2" class="step-section">
      <div class="step-header">
        <h3>步骤 2: 分析结果</h3>
        <p class="step-desc">AI 已完成分析并保存到数据库</p>
      </div>

      <div class="analysis-result" >
        <div class="result-header">
          <h4>论文信息</h4>
        </div>
        <el-descriptions :column="2" border class="info-table">
          <el-descriptions-item label="标题">{{ uploadedPaperData?.title || paperForm.title }}</el-descriptions-item>
          <el-descriptions-item label="方法名称">{{ uploadedPaperData?.methodName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="方法类别">{{ uploadedPaperData?.methodCategory || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="result-section" v-if="uploadedPaperData?.methodDescription">
          <h4>核心方法描述</h4>
          <p class="result-text">{{ uploadedPaperData?.methodDescription }}</p>
        </div>

        <div class="result-section">
          <h4>AI 分析结果</h4>
          <div class="ai-result-content">
            <p class="ai-text">{{ aiAnalysisResult || '暂无分析结果' }}</p>
          </div>
        </div>
      </div>

      <div class="form-actions">
        <el-button @click="resetForm(); workflowStep = 1">
          <el-icon><ArrowLeft /></el-icon>
          上传新论文
        </el-button>
        <el-button type="primary" @click="saveToDatabase" :loading="saving">
          <el-icon><Check /></el-icon>
          完成
        </el-button>
      </div>
    </div>

    <!-- 论文列表 -->
    <div class="papers-section">
      <div class="section-header">
        <h3>已保存的论文</h3>
        <div class="search-box">
          <el-input
            v-model="searchCategory"
            placeholder="搜索..."
            clearable
            @clear="loadPapers"
            @keyup.enter="loadPapers"
          >
            <template #append>
              <el-button @click="loadPapers">
                <el-icon><Search /></el-icon>
              </el-button>
            </template>
          </el-input>
        </div>
      </div>

      <div v-loading="loading" class="paper-list">
        <el-empty v-if="!loading && papers.length === 0" description="暂无论文">
          <template #image>
            <el-icon :size="80" color="var(--vp-c-text-3)"><Document /></el-icon>
          </template>
        </el-empty>

        <div v-else class="paper-grid">
          <div
            v-for="paper in papers"
            :key="paper.id"
            class="paper-card"
            @click="viewPaper(paper)"
          >
            <div class="paper-icon">
              <el-icon :size="32"><Document /></el-icon>
            </div>
            <div class="paper-content">
              <h3 class="paper-title">{{ paper.title }}</h3>
              <div class="paper-meta">
                <span class="paper-venue">{{ paper.venue }} · {{ paper.year }}</span>
              </div>
              <p class="paper-abstract">{{ paper.abstractText }}</p>
              <div class="paper-stats">
                <span><el-icon><View /></el-icon> {{ paper.usageCount || 0 }}</span>
              </div>
            </div>
            <div class="paper-actions" @click.stop>
              <el-button
                type="danger"
                size="small"
                circle
                @click="deletePaper(paper.id)"
              >
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 论文详情对话框 -->
    <el-dialog
      v-model="detailVisible"
      :title="currentPaper?.title"
      width="800px"
      class="paper-detail-dialog"
    >
      <div v-if="currentPaper" class="paper-detail">
        <div class="detail-section">
          <h4>基本信息</h4>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="发表场所">{{ currentPaper.venue }}</el-descriptions-item>
            <el-descriptions-item label="年份">{{ currentPaper.year }}</el-descriptions-item>
            <el-descriptions-item label="使用次数">{{ currentPaper.usageCount }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="detail-section">
          <h4>摘要</h4>
          <p class="abstract-text">{{ currentPaper.abstractText }}</p>
        </div>

        <div class="detail-section">
          <h4>方法描述</h4>
          <p class="abstract-text">{{ currentPaper.methodDescription }}</p>
        </div>

        <!-- AI 分析结果 -->
        <div v-if="currentPaper.aiAnalysis" class="detail-section">
          <h4>AI 分析</h4>
          <div class="ai-analysis-content">
            <p>{{ currentPaper.aiAnalysis }}</p>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  Document,
  Delete,
  View,
  ArrowLeft,
  ArrowRight,
  Edit,
  Check
} from '@element-plus/icons-vue'
import { aiAPI } from '@/api'
import { useUserStore } from '@/store/user'
import AIThinkingPanel from './AIThinkingPanel.vue'

const userStore = useUserStore()

// 工作流步骤：1=输入信息，2=确认AI分析
const workflowStep = ref(1)
const uploadRef = ref(null)
const fileList = ref([])
const selectedFile = ref(null)
const uploadedPaperData = ref(null)
const loading = ref(false)
const analyzing = ref(false)
const saving = ref(false)

// 表单数据
const paperForm = ref({
  title: '',
  abstractText: '',
  methodDescription: '',
  venue: '',
  year: new Date().getFullYear()
})

// 论文列表
const papers = ref([])
const searchCategory = ref('')
const detailVisible = ref(false)
const currentPaper = ref(null)

// AI 思考面板
const showThinkingPanel = ref(false)
const isStreaming = ref(false)
const currentStepObj = ref(null)
const completedSteps = ref([])
const aiAnalysisResult = ref('')
const streamError = ref('')
const stepMessages = ref([])

// 加载论文列表
const loadPapers = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchCategory.value) {
      params.category = searchCategory.value
    }
    const res = await aiAPI.getPapersList()
    if (res.code === 200) {
      papers.value = res.data || []
    }
  } catch (error) {
    console.error('加载论文列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 跳转到指定步骤
const goToStep = (step) => {
  workflowStep.value = step
  if (step === 1) {
    // 重置分析状态
    aiAnalysisResult.value = ''
    completedSteps.value = []
    stepMessages.value = []
  }
}

// 开始 AI 分析
const startAIAnalysis = () => {
  // 验证必填字段
  if (!paperForm.value.title?.trim()) {
    ElMessage.warning('请输入论文标题')
    return
  }
  if (!paperForm.value.abstractText?.trim()) {
    ElMessage.warning('请输入摘要')
    return
  }
  if (!paperForm.value.methodDescription?.trim()) {
    ElMessage.warning('请输入方法描述')
    return
  }

  analyzing.value = true
  showThinkingPanel.value = true
  isStreaming.value = true
  aiAnalysisResult.value = ''
  completedSteps.value = []
  currentStepObj.value = null
  streamError.value = ''
  stepMessages.value = []

  fetch('/api/ai/stream/paper/analyze', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + userStore.token,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(paperForm.value)
  }).then(response => {
    if (!response.ok) throw new Error('分析失败')
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    const readStream = () => {
      reader.read().then(({ done, value }) => {
        if (done) {
          isStreaming.value = false
          analyzing.value = false
          // 分析完成，跳转到步骤2让用户确认
          if (!streamError.value) {
            workflowStep.value = 2
          }
          return
        }
        const chunk = decoder.decode(value, { stream: true })
        buffer += chunk
        const lines = buffer.split('\n\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (!line.trim()) continue
          const eventMatch = line.match(/^event:\s*(.+)(?:\n|$)/m)
          const dataMatch = line.match(/^data:\s*(.+)(?:\n|$)/m)
          if (dataMatch) {
            try {
              const data = JSON.parse(dataMatch[1])
              handleSSEMessage(eventMatch ? eventMatch[1] : 'message', data)
            } catch (e) {
              console.error('解析 SSE 消息失败:', e)
            }
          }
        }
        readStream()
      })
    }
    readStream()
  }).catch(error => {
    console.error('AI 分析失败:', error)
    streamError.value = error.message || '分析失败，请重试'
    isStreaming.value = false
    analyzing.value = false
  })
}

// 处理 SSE 消息
const handleSSEMessage = (event, data) => {
  switch (event) {
    case 'step_start':
      const stepNames = {
    'validate_input': '验证输入',
    'analyze_paper': 'AI 分析',
    'parse_analysis': '解析分析结果',
    'generate_embeddings': '生成向量',
    'save_database': '保存数据'
  }
      currentStepObj.value = {
        name: stepNames[data.step] || data.step,
        description: data.content || '',
        showProgress: false,
        progress: 0
      }
      break
    case 'step_progress':
      if (currentStepObj.value) {
        currentStepObj.value.showProgress = true
        currentStepObj.value.progress = data.progress || 0
      }
      break
    case 'step_message':
      if (currentStepObj.value) {
        currentStepObj.value.message = data.content
      }
      if (data.content) {
        stepMessages.value.push(data.content)
      }
      break
    case 'step_complete':
      if (currentStepObj.value) {
        completedSteps.value.push({
          title: currentStepObj.value.name,
          description: data.content || ''
        })
      }
      currentStepObj.value = null
      break
    case 'content_chunk':
      aiAnalysisResult.value += data.content || ''
      break
    case 'done':
      if (data.data) {
        // Data saved by backend
      }
      break
    case 'error':
      streamError.value = data.content || data.message || '处理失败'
      isStreaming.value = false
      analyzing.value = false
      break
  }
}

// 关闭思考面板
const closeThinkingPanel = () => {
  showThinkingPanel.value = false
  stepMessages.value = []
}

// 完成按钮（后端已自动保存）
const saveToDatabase = () => {
  ElMessage.success('论文已保存')
  loadPapers()
  resetForm()
  showThinkingPanel.value = false
  workflowStep.value = 1
}

// 重置表单
const resetForm = () => {
  fileList.value = []
  selectedFile.value = null
  uploadedPaperData.value = null
  paperForm.value = {
    title: '',
    abstractText: '',
    methodDescription: '',
    venue: '',
    year: new Date().getFullYear()
  }
  aiAnalysisResult.value = ''
  completedSteps.value = []
  stepMessages.value = []
}

// 查看论文详情
const viewPaper = async (paper) => {
  try {
    const res = await aiAPI.getPaperDetail(paper.id)
    if (res.code === 200) {
      currentPaper.value = res.data
      detailVisible.value = true
    }
  } catch (error) {
    console.error('获取论文详情失败:', error)
  }
}

// 删除论文
const deletePaper = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇论文吗？', '提示', {
      type: 'warning'
    })
    await aiAPI.deletePaper(id)
    ElMessage.success('删除成功')
    loadPapers()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除论文失败:', error)
    }
  }
}

onMounted(() => {
  loadPapers()
})
</script>

<style scoped lang="scss">
.paper-panel {
  background: var(--vp-c-bg);
  border-radius: var(--vp-border-radius-lg);
  padding: 24px;
}

.step-section {
  margin-bottom: 32px;
  padding: 24px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-lg);
  border: 1px solid var(--vp-c-border);
}

.step-header {
  margin-bottom: 20px;

  h3 {
    font-size: 18px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0 0 8px 0;
  }

  .step-desc {
    font-size: 14px;
    color: var(--vp-c-text-3);
    margin: 0;
  }
}

.upload-area {
      max-width: 800px;
      margin: 0 auto 20px;

      .upload-demo {
        width: 100%;
      }

      .el-icon--upload {
        font-size: 48px;
        color: var(--vp-c-text-3);
        margin-bottom: 16px;
      }

      .el-upload__text {
        font-size: 14px;
        color: var(--vp-c-text-2);

        em {
          color: var(--vp-c-brand-1);
          font-style: normal;
        }
      }

      .el-upload__tip {
        font-size: 12px;
        color: var(--vp-c-text-3);
        margin-top: 8px;
      }
    }

    .paper-form {
  max-width: 800px;

  :deep(.el-form-item__label) {
    font-weight: 500;
    color: var(--vp-c-text-1);
  }

  :deep(.el-textarea__inner) {
    font-family: inherit;
    line-height: 1.6;
  }
}

.form-actions {
  display: flex;
  justify-content: space-between;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--vp-c-divider);
}

.analysis-result {
  .result-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    h4 {
      font-size: 16px;
      font-weight: 600;
      color: var(--vp-c-text-1);
      margin: 0;
    }
  }

  .info-table {
    margin-bottom: 20px;
  }

  .result-section {
    margin-bottom: 20px;

    h4 {
      font-size: 15px;
      font-weight: 500;
      color: var(--vp-c-text-1);
      margin: 0 0 10px 0;
    }

    .result-text {
      font-size: 14px;
      color: var(--vp-c-text-2);
      line-height: 1.7;
      margin: 0;
      white-space: pre-wrap;
    }

    .ai-result-content {
      padding: 16px;
      background: var(--vp-c-bg);
      border-radius: var(--vp-border-radius-md);
      border: 1px solid var(--vp-c-border);

      .ai-text {
        font-size: 14px;
        color: var(--vp-c-text-1);
        line-height: 1.8;
        margin: 0;
        white-space: pre-wrap;
      }
    }
  }
}

.papers-section {
  margin-top: 32px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 16px;

  h3 {
    font-size: 18px;
    font-weight: 600;
    color: var(--vp-c-text-1);
    margin: 0;
  }

  .search-box {
    max-width: 300px;
  }
}

.paper-list {
  min-height: 200px;
}

.paper-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 16px;
}

.paper-card {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: var(--vp-c-bg-soft);
  border: 1px solid var(--vp-c-border);
  border-radius: var(--vp-border-radius-md);
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;

  &:hover {
    border-color: var(--vp-c-brand-1);
    box-shadow: var(--vp-shadow-2);
    transform: translateY(-2px);
  }

  .paper-icon {
    flex-shrink: 0;
    width: 48px;
    height: 48px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--vp-c-brand-soft);
    border-radius: var(--vp-border-radius-md);
    color: var(--vp-c-brand-1);
  }

  .paper-content {
    flex: 1;
    min-width: 0;

    .paper-title {
      font-size: 16px;
      font-weight: 600;
      color: var(--vp-c-text-1);
      margin: 0 0 8px 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .paper-meta {
      margin-bottom: 8px;

      .paper-venue {
        font-size: 12px;
        color: var(--vp-c-text-3);
      }
    }

    .paper-abstract {
      font-size: 13px;
      color: var(--vp-c-text-2);
      margin: 0 0 12px 0;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .paper-stats {
      display: flex;
      gap: 16px;
      font-size: 12px;
      color: var(--vp-c-text-3);

      span {
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }
  }

  .paper-actions {
    position: absolute;
    top: 16px;
    right: 16px;
    opacity: 0;
    transition: opacity 0.3s ease;
  }

  &:hover .paper-actions {
    opacity: 1;
  }
}

:deep(.paper-detail-dialog) {
  .paper-detail {
    .detail-section {
      margin-bottom: 24px;

      &:last-child {
        margin-bottom: 0;
      }

      h4 {
        font-size: 16px;
        font-weight: 600;
        color: var(--vp-c-text-1);
        margin: 0 0 12px 0;
      }

      .abstract-text {
        font-size: 14px;
        color: var(--vp-c-text-2);
        line-height: 1.8;
        margin: 0;
      }

      .ai-analysis-content {
        padding: 12px;
        background: var(--vp-c-bg-soft);
        border-radius: var(--vp-border-radius-md);
        border: 1px solid var(--vp-c-border);

        p {
          font-size: 14px;
          color: var(--vp-c-text-2);
          line-height: 1.8;
          margin: 0;
          white-space: pre-wrap;
        }
      }
    }
  }
}
</style>

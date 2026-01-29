<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, FolderOpened, ChatDotRound, Upload, Delete, Check, Connection, Files, Close, Setting, SuccessFilled, WarningFilled, ArrowDown } from '@element-plus/icons-vue'
import { analyzePaper, getPapersList, uploadAgentFiles, deleteAgentFile, analyzeCodeFolder, agentChat, continueImprove, getProviders, getUserConfig, saveUserConfig, deleteUserConfig, testConnection, toggleConfig } from '@/api/AI'
import type { PaperInfo, SSEEvent, UserModelConfig, ProviderOption } from '@/api/AI'

const activeTab = ref('paper')
const paperForm = reactive({ title: '', abstractText: '', methodDescription: '', venue: '', year: null as number | null })
const paperAnalyzing = ref(false)
const paperProgress = ref<string[]>([])
const paperAnalysis = ref('')
const codeAnalyzing = ref(false)
const codeProgress = ref<string[]>([])
const codeAnalysis = ref('')
const papersList = ref<PaperInfo[]>([])
const selectedPaperId = ref<number | null>(null)
const codeFiles = ref<File[]>([])
const codeFileInput = ref<HTMLInputElement | null>(null)
const agentMessages = ref<Array<{ role: 'user' | 'assistant' | 'system', content: string, papers?: PaperInfo[] }>>([])
const agentInput = ref('')
const agentChatting = ref(false)
const agentSessionId = ref('')
const agentUploadedFiles = ref<Array<{ id: string, name: string }>>([])
const agentUploading = ref(false)

// 大模型配置状态
const providers = ref<ProviderOption[]>([])
const userConfig = ref<UserModelConfig>({ enabled: 0 })
const configLoading = ref(false)
const configSaving = ref(false)
const testing = ref(false)

// 是否已配置模型（后端不返回 apiKey，用 enabled 判断）
const hasConfig = computed(() => userConfig.value.enabled === 1)

// 使用说明展开状态
const showUsageGuide = ref(true)

const handlePaperAnalyze = async () => {
  if (!paperForm.title.trim()) { ElMessage.warning('请输入论文标题'); return }
  if (!paperForm.abstractText.trim()) { ElMessage.warning('请输入论文摘要'); return }
  paperAnalyzing.value = true; paperProgress.value = []; paperAnalysis.value = ''
  try {
    await analyzePaper(paperForm, (event: SSEEvent) => {
      switch (event.type) {
        case 'step_message': if (event.message) paperProgress.value.push(event.message); break
        case 'content_chunk': paperAnalysis.value += event.content || ''; break
        case 'done': paperProgress.value.push('分析完成'); ElMessage.success('论文分析完成'); loadPapersList(); break
        case 'error': paperProgress.value.push('[错误] ' + event.message); break
      }
    })
  } catch (err: any) { ElMessage.error(err.message || '分析失败') } finally { paperAnalyzing.value = false }
}

const resetPaperForm = () => { Object.assign(paperForm, { title: '', abstractText: '', methodDescription: '', venue: '', year: null }); paperProgress.value = []; paperAnalysis.value = '' }
const loadPapersList = async () => { try { const res = await getPapersList(); if (res.code === 200 && res.data) papersList.value = res.data } catch {} }
const handleCodeFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const files = Array.from(input.files || [])
  const pyFiles = files.filter(f => f.name.endsWith('.py'))

  if (pyFiles.length === 0) {
    ElMessage.warning('所选文件夹中没有 Python 文件')
    return
  }

  // 选择新文件夹时，替换之前的文件
  codeFiles.value = pyFiles
  console.log('[handleCodeFileChange] codeFiles:', codeFiles.value.length, 'selectedPaperId:', selectedPaperId.value)
  ElMessage.success(`已加载 ${pyFiles.length} 个 Python 文件`)

  // 清空 input
  input.value = ''
}
const handleCodeAnalyze = async () => {
  console.log('[handleCodeAnalyze] codeFiles:', codeFiles.value.length, 'selectedPaperId:', selectedPaperId.value, 'type:', typeof selectedPaperId.value)
  if (!codeFiles.value.length) { ElMessage.warning('请先上传代码文件'); return }
  if (!selectedPaperId.value && selectedPaperId.value !== 0) { ElMessage.warning('请先选择关联的论文'); return }
  codeAnalyzing.value = true; codeProgress.value = []; codeAnalysis.value = ''
  try {
    await analyzeCodeFolder(codeFiles.value, selectedPaperId.value, (event: SSEEvent) => {
      switch (event.type) {
        case 'step_message': if (event.message) codeProgress.value.push(event.message); break
        case 'content_chunk': codeAnalysis.value += event.content || ''; break
        case 'done': codeProgress.value.push('分析完成'); ElMessage.success('代码分析完成'); break
      }
    })
  } catch (err: any) { ElMessage.error(err.message || '分析失败') } finally { codeAnalyzing.value = false }
}
const removeCodeFile = (index: number) => { codeFiles.value.splice(index, 1) }
const resetCodeAnalysis = () => { codeFiles.value = []; selectedPaperId.value = null; codeProgress.value = []; codeAnalysis.value = '' }
const handleAgentUpload = async () => {
  const input = document.createElement('input')
  input.type = 'file'
  input.multiple = true
  input.accept = '.py,.js,.ts,.java,.cpp'
  input.onchange = async (e: any) => {
    const files = Array.from(e.target.files || []) as File[]
    if (files.length === 0) return

    agentUploading.value = true
    try {
      const res = await uploadAgentFiles(files)
      console.log('[handleAgentUpload] 响应:', res)

      if (res.code === 200 && res.data) {
        const uploadedFiles = res.data.files || []
        uploadedFiles.forEach((file: any) => {
          agentUploadedFiles.value.push({ id: file.fileId, name: file.name })
        })
        ElMessage.success('上传 ' + uploadedFiles.length + ' 个文件')
        console.log('[handleAgentUpload] agentUploadedFiles:', agentUploadedFiles.value)
      } else {
        console.error('[handleAgentUpload] 上传失败:', res)
        ElMessage.error(res.message || '上传失败')
      }
    } catch (err: any) {
      console.error('[handleAgentUpload] 异常:', err)
      ElMessage.error(err.message || '上传失败')
    } finally {
      agentUploading.value = false
    }
  }
  input.click()
}
const handleRemoveAgentFile = async (file: { id: string, name: string }) => { try { await deleteAgentFile(file.id); agentUploadedFiles.value = agentUploadedFiles.value.filter(f => f.id !== file.id); ElMessage.success('文件已删除') } catch { ElMessage.error('删除失败') } }
const handleAgentSend = async () => {
  const message = agentInput.value.trim(); if (!message) return
  agentMessages.value.push({ role: 'user', content: message })
  agentInput.value = ''; agentChatting.value = true
  const aiMessageIndex = agentMessages.value.push({ role: 'assistant', content: '' }) - 1
  const fileIds = agentUploadedFiles.value.map(f => f.id)
  agentChat({ message, fileIds: fileIds.length > 0 ? fileIds : undefined, sessionId: agentSessionId.value || undefined }, (event: any) => {
    console.log('[agentChat] 收到事件:', event)
    if ((event.type === 'content' || event.type === 'content_chunk') && event.content) {
      agentMessages.value[aiMessageIndex].content += event.content
    }
    else if (event.type === 'session_id') agentSessionId.value = event.data
    else if (event.type === 'done' && event.data?.awaitingPaperSelection && event.data?.papers) {
      console.log('[agentChat] 收到论文列表，显示选择器:', event.data.papers)
      // 保存 sessionId（如果存在）
      if (event.data.sessionId) {
        agentSessionId.value = event.data.sessionId
        console.log('[agentChat] 保存 sessionId:', event.data.sessionId)
      }
      // 直接使用后端返回的数据，id 就是数据库 ID
      agentMessages.value[aiMessageIndex].papers = event.data.papers
    }
  }, () => { agentChatting.value = false }, (error: string) => { agentMessages.value[aiMessageIndex].content = '抱歉，发生了错误：' + error; agentChatting.value = false })
}
const handleSelectPaper = async (paper: PaperInfo) => {
  console.log('[handleSelectPaper] 选择论文:', paper)
  
  // 找到显示论文选择器的消息，清除 papers 字段以隐藏选择器
  const msgWithPapers = agentMessages.value.find(m => m.papers && m.papers.length > 0)
  if (msgWithPapers) {
    msgWithPapers.papers = undefined
  }
  
  // 添加系统消息显示已选择
  agentMessages.value.push({ role: 'system', content: '已选择论文：' + paper.title })
  
  // 创建 AI 响应消息
  const aiMsgIndex = agentMessages.value.push({ role: 'assistant', content: '' }) - 1
  agentChatting.value = true
  
  try {
    const requestData = { sessionId: agentSessionId.value, paperId: paper.localId || paper.id, message: '请根据选中的论文帮我改进代码' }
    console.log('[continueImprove] 发送请求:', JSON.stringify(requestData, null, 2))
    await continueImprove(
      requestData,
      (event: SSEEvent) => {
        console.log('[continueImprove] 事件:', event)
        // 处理内容块
        if (event.type === 'content' && event.content) {
          agentMessages.value[aiMsgIndex].content += event.content
        }
        // 处理内容分块
        else if (event.type === 'content_chunk' && event.content) {
          agentMessages.value[aiMsgIndex].content += event.content
        }
        // 处理步骤完成事件
        else if (event.type === 'step_complete' && event.content) {
          agentMessages.value[aiMsgIndex].content += event.content
        }
        // 处理步骤消息
        else if (event.type === 'step_message' && event.message) {
          agentMessages.value[aiMsgIndex].content += event.message
        }
      }
    )
  } catch (err: any) {
    console.error('[continueImprove] 错误:', err)
    agentMessages.value[aiMsgIndex].content = '抱歉，发生了错误：' + (err.message || '改进失败')
    ElMessage.error(err.message || '改进失败')
  } finally {
    agentChatting.value = false
  }
}

// ==================== 大模型配置函数 ====================

const loadProviders = async () => {
  try {
    const res = await getProviders()
    if (res.code === 200 && res.data) {
      providers.value = res.data
    }
  } catch (err) {
    console.log('加载提供商失败:', err)
  }
}

const loadUserConfig = async () => {
  try {
    const res = await getUserConfig()
    if (res.code === 200 && res.data) {
      userConfig.value = res.data
    }
  } catch (err) {
    console.log('加载用户配置失败:', err)
  }
}

const handleSaveConfig = async () => {
  if (!userConfig.value.provider) { ElMessage.warning('请选择提供商'); return }
  if (!userConfig.value.apiKey) { ElMessage.warning('请输入 API Key'); return }

  configSaving.value = true
  try {
    userConfig.value.enabled = 1 // 启用配置
    const res = await saveUserConfig(userConfig.value)
    if (res.code === 200) {
      ElMessage.success('配置保存成功')
      loadUserConfig()
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } catch (err: any) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    configSaving.value = false
  }
}

const handleDeleteConfig = async () => {
  ElMessageBox.confirm('删除后需要使用平台默认模型，确定要删除吗？', '提示', { type: 'warning' })
    .then(async () => {
      try {
        const res = await deleteUserConfig()
        if (res.code === 200) {
          ElMessage.success('配置已删除')
          loadUserConfig()
        } else {
          ElMessage.error(res.message || '删除失败')
        }
      } catch {
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

const handleTestConnection = async () => {
  if (!userConfig.value.provider || !userConfig.value.apiKey) {
    ElMessage.warning('请先填写配置信息')
    return
  }

  testing.value = true
  try {
    const res = await testConnection({
      provider: userConfig.value.provider,
      apiKey: userConfig.value.apiKey,
      baseUrl: userConfig.value.baseUrl,
      modelName: userConfig.value.modelName
    })
    if (res.code === 200 && res.data) {
      ElMessage.success('连接测试成功')
    } else {
      ElMessage.error('连接测试失败，请检查配置')
    }
  } catch {
    ElMessage.error('连接测试失败')
  } finally {
    testing.value = false
  }
}

const handleProviderChange = () => {
  const provider = providers.value.find(p => p.value === userConfig.value.provider)
  if (provider) {
    userConfig.value.baseUrl = provider.defaultBaseUrl
    userConfig.value.modelName = provider.defaultModel
  }
}

onMounted(() => { loadPapersList(); loadProviders(); loadUserConfig() })
</script>

<template>
  <Swiper src="https://images.unsplash.com/photo-1677442136019-21780ecad995?w=1920&q=80" :Ripple="true">
    <div class="banner-box"><div class="title">AI 助手</div><div class="info"><span><el-icon><ChatDotRound /></el-icon> 论文分析</span><span><el-icon><Document /></el-icon> 代码分析</span><span><el-icon><Connection /></el-icon> 超级智能体</span><span><el-icon><Setting /></el-icon> 模型配置</span></div></div>
  </Swiper>
<!-- 使用说明 -->  <div class="usage-guide-section">    <div class="guide-header" @click="showUsageGuide = !showUsageGuide">      <div class="guide-title">        <el-icon><Document /></el-icon>        <span>使用说明</span>      </div>      <el-icon class="toggle-icon" :class="{ expanded: showUsageGuide }"><ArrowDown /></el-icon>    </div>    <div v-show="showUsageGuide" class="guide-content">      <div class="guide-item">        <div class="guide-item-title">1. 论文分析</div>        <div class="guide-item-text">输入论文信息（标题、摘要等）后点击「开始分析」，系统将自动分析并保存到数据库。</div>      </div>      <div class="guide-item">        <div class="guide-item-title">2. 代码分析</div>        <div class="guide-item-text">上传论文相关的代码文件夹，选择关联论文后点击「开始分析」。建议只上传核心代码（模型、训练部分）。系统将自动分析并保存到数据库。</div>      </div>      <div class="guide-item">        <div class="guide-item-title">3. 异步执行</div>        <div class="guide-item-text">论文分析和代码分析都是异步执行，点击按钮后即可关闭网页，后台会继续处理，不影响结果保存。</div>      </div>      <div class="guide-item">        <div class="guide-item-title">4. 超级智能体</div>        <div class="guide-item-text">上传参考资料后可调用超级智能体，它会检索论文库中的相关论文，并根据相似度选择最合适的论文进行代码修改。如果论文没有参考代码，会根据论文思想直接编写模型。提示：描述时尽量说明代码功能及期望的修改效果，检索会更精准。</div>      </div>    </div>  </div>
  <!-- 未配置警告横幅 -->
  <div v-if="!hasConfig" class="config-warning-banner">
    <el-icon class="warning-icon"><WarningFilled /></el-icon>
    <span class="warning-text">您尚未配置大模型，请前往「模型配置」标签页进行配置</span>
    <el-button size="small" type="primary" @click="activeTab = 'config'">立即配置</el-button>
  </div>
  <div class="ai-assistant-page">
    <el-tabs v-model="activeTab" class="ai-tabs">
      <el-tab-pane label="论文分析" name="paper">
        <div class="tab-content">
          <div class="content-layout">
            <div class="form-panel">
              <div class="panel-header"><el-icon><Document /></el-icon><span>论文信息输入</span></div>
              <el-form :model="paperForm" label-position="top">
                <el-form-item label="论文标题 *" required><el-input v-model="paperForm.title" placeholder="请输入论文标题" :disabled="paperAnalyzing" /></el-form-item>
                <el-form-item label="摘要 *" required><el-input v-model="paperForm.abstractText" type="textarea" :rows="6" placeholder="请输入论文摘要" :disabled="paperAnalyzing" /></el-form-item>
                <el-form-item label="方法描述"><el-input v-model="paperForm.methodDescription" type="textarea" :rows="4" placeholder="请描述论文中使用的方法" :disabled="paperAnalyzing" /></el-form-item>
                <el-row :gutter="16">
                  <el-col :span="12"><el-form-item label="会议/期刊"><el-input v-model="paperForm.venue" placeholder="如 CVPR, ICML" :disabled="paperAnalyzing" /></el-form-item></el-col>
                  <el-col :span="12"><el-form-item label="年份"><el-input-number v-model="paperForm.year" :min="1990" :max="2030" class="full-width" :disabled="paperAnalyzing" /></el-form-item></el-col>
                </el-row>
                <el-form-item><div class="form-actions"><el-button type="primary" :loading="paperAnalyzing" @click="handlePaperAnalyze">开始分析</el-button><el-button @click="resetPaperForm" :disabled="paperAnalyzing">重置</el-button></div></el-form-item>
              </el-form>
            </div>
            <div class="result-panel">
              <div class="panel-header"><el-icon><ChatDotRound /></el-icon><span>AI 分析结果</span></div>
              <div v-if="paperProgress.length > 0" class="progress-log"><div v-for="(log,i) in paperProgress" :key="i" class="log-item">{{ log }}</div></div>
              <div v-if="paperAnalysis" class="analysis-content" v-html="paperAnalysis.replace(/\n/g, '<br>')"></div>
              <div v-if="!paperAnalyzing && paperProgress.length === 0" class="empty-state"><el-icon><Document /></el-icon><p>输入论文信息后，AI 将分析并提取方法的核心架构描述</p><p class="hint-text">分析完成后将自动保存到数据库，供后续代码分析使用</p></div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="代码分析" name="code">
        <div class="tab-content">
          <div class="content-layout">
            <div class="form-panel">
              <div class="panel-header"><el-icon><FolderOpened /></el-icon><span>代码上传</span></div>
              <div class="section">
                <div class="section-title">选择关联论文 *</div>
                <el-select v-model="selectedPaperId" placeholder="请选择关联的论文" class="full-width" :disabled="codeAnalyzing"><el-option v-for="paper in papersList" :key="paper.id" :label="paper.title" :value="paper.id" /></el-select>
                <div v-if="papersList.length === 0" class="hint-text">暂无论文，请先在「论文分析」标签页添加论文</div>
              </div>
              <div class="section">
                <div class="section-title">上传代码文件夹</div>
                <input ref="codeFileInput" type="file" webkitdirectory @change="handleCodeFileChange" style="display: none">
                <div class="code-upload" @click="($refs.codeFileInput as HTMLInputElement)?.click()">
                  <el-icon class="upload-icon"><FolderOpened /></el-icon>
                  <div class="upload-text">点击选择代码文件夹</div>
                  <div class="upload-hint">自动提取文件夹中的所有 .py 文件</div>
                </div>
                <div v-if="codeFiles.length > 0" class="file-list-header">
                  <span>已选择 {{ codeFiles.length }} 个 Python 文件</span>
                  <el-button link type="danger" @click="codeFiles = []">清空</el-button>
                </div>
                <div v-if="codeFiles.length > 0" class="file-list">
                  <div v-for="(file, i) in codeFiles" :key="i" class="file-item">
                    <el-icon><Files /></el-icon>
                    <span class="file-name" :title="file.webkitRelativePath">{{ file.webkitRelativePath }}</span>
                    <el-icon @click="removeCodeFile(i)"><Delete /></el-icon>
                  </div>
                </div>
              </div>
              <div class="form-actions"><el-button type="primary" :loading="codeAnalyzing" :disabled="!codeFiles.length || !selectedPaperId" @click="handleCodeAnalyze">开始分析</el-button><el-button @click="resetCodeAnalysis" :disabled="codeAnalyzing">重置</el-button></div>
            </div>
            <div class="result-panel">
              <div class="panel-header"><el-icon><ChatDotRound /></el-icon><span>代码分析结果</span></div>
              <div v-if="codeProgress.length > 0" class="progress-log"><div v-for="(log,i) in codeProgress" :key="i" class="log-item">{{ log }}</div></div>
              <div v-if="codeAnalysis" class="analysis-content"><pre class="code-block">{{ codeAnalysis }}</pre></div>
              <div v-if="!codeAnalyzing && codeProgress.length === 0" class="empty-state"><el-icon><FolderOpened /></el-icon><p>上传代码文件夹并选择关联论文后，AI 将分析代码实现</p><p class="hint-text">分析完成后将自动保存到数据库，供后续查阅使用</p></div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="超级智能体" name="agent">
        <div class="tab-content agent-tab">
          <div class="messages-container">
            <div v-if="agentMessages.length === 0" class="welcome-message">
              <div class="welcome-icon"><el-icon><Connection /></el-icon></div>
              <div class="welcome-title">你好，我是超级智能体</div>
              <div class="welcome-desc">我可以帮你：</div>
              <ul class="welcome-list"><li>根据你的问题查找相关论文</li><li>根据论文分析你的代码</li><li>提供改进建议</li></ul>
            </div>
            <div v-else class="message-list">
              <div v-for="(msg,i) in agentMessages" :key="i" class="message-item" :class="msg.role">
                <div v-if="msg.role === 'system'" class="system-message"><el-icon><Check /></el-icon>{{ msg.content }}</div>
                <template v-else>
                  <div class="message-avatar"><div v-if="msg.role === 'user'" class="user-avatar">我</div><div v-else class="ai-avatar">🤖</div></div>
                  <div class="message-content">
                    <div v-if="msg.papers && msg.papers.length > 0" class="paper-selector">
                      <div class="selector-title">请选择相关论文：</div>
                      <div class="paper-options">
                        <div v-for="paper in msg.papers" :key="paper.id" class="paper-option" @click="handleSelectPaper(paper)">
                          <div class="paper-header">
                            <div class="paper-title">{{ paper.title }}</div>
                            <div v-if="paper.similarity !== undefined" class="paper-similarity">
                              相似度: {{ (paper.similarity * 100).toFixed(1) }}%
                            </div>
                          </div>
                          <div class="paper-meta">{{ paper.methodName }} · {{ paper.venue }}</div>
                        </div>
                      </div>
                    </div>
                    <div v-else class="message-text" v-html="msg.content.replace(/\n/g, '<br>')"></div>
                  </div>
                </template>
              </div>
            </div>
            <div v-if="agentChatting" class="typing-indicator">
              <div class="thinking-content">
                <el-icon class="thinking-icon"><Loading /></el-icon>
                <span class="thinking-text">AI 正在思考中，请稍候...</span>
                <span class="dots"><span></span><span></span><span></span></span>
              </div>
            </div>
          </div>
          <div class="input-area">
            <div v-if="agentUploadedFiles.length > 0" class="uploaded-files"><div v-for="file in agentUploadedFiles" :key="file.id" class="uploaded-file"><el-icon><Files /></el-icon><span>{{ file.name }}</span><el-icon @click="handleRemoveAgentFile(file)"><Close /></el-icon></div></div>
            <div class="input-wrapper">
              <el-input v-model="agentInput" type="textarea" :rows="2" :autosize="{ minRows: 2, maxRows: 6 }" placeholder="描述你的问题或需要改进的代码..." :disabled="agentChatting" @keydown.ctrl.enter="handleAgentSend" />
              <div class="input-actions"><el-button :loading="agentUploading" :disabled="agentChatting" @click="handleAgentUpload"><el-icon><Upload /></el-icon>上传文件</el-button><el-button type="primary" :disabled="!agentInput.trim() || agentChatting" @click="handleAgentSend">发送</el-button></div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="模型配置" name="config">
        <div class="tab-content config-tab-content">
          <div v-if="hasConfig" class="config-status success">
            <el-icon class="status-icon"><SuccessFilled /></el-icon>
            <div class="status-info">
              <div class="status-title">已配置自定义模型</div>
              <div class="status-detail">{{ providers.find(p => p.value === userConfig.provider)?.label || userConfig.provider }} - {{ userConfig.modelName }}</div>
            </div>
            <el-button type="danger" @click="handleDeleteConfig">删除配置</el-button>
          </div>
          <div v-else class="config-status info">
            <el-icon class="status-icon"><Setting /></el-icon>
            <div class="status-info">
              <div class="status-title">使用平台默认模型</div>
              <div class="status-detail">配置自定义模型以获得更好的效果</div>
            </div>
          </div>

          <el-form :model="userConfig" label-position="top" class="config-form">
            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="AI 提供商">
                  <el-select v-model="userConfig.provider" placeholder="请选择提供商" @change="handleProviderChange" class="full-width">
                    <el-option v-for="p in providers" :key="p.value" :label="p.label" :value="p.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="模型名称">
                  <el-input v-model="userConfig.modelName" placeholder="默认自动填充" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="API Key" required>
              <el-input v-model="userConfig.apiKey" type="password" show-password placeholder="请输入 API Key" />
            </el-form-item>

            <el-form-item label="API Base URL（可选）">
              <el-input v-model="userConfig.baseUrl" placeholder="默认自动填充" />
              <div class="form-hint">如需使用自定义端点，请输入完整的 Base URL</div>
            </el-form-item>

            <el-row :gutter="24">
              <el-col :span="12">
                <el-form-item label="温度 (0-2)">
                  <el-input-number v-model="userConfig.temperature" :min="0" :max="2" :step="0.1" :precision="1" class="full-width" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="最大 Token 数">
                  <el-input-number v-model="userConfig.maxTokens" :min="100" :max="128000" :step="100" class="full-width" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item>
              <div class="form-actions">
                <el-button type="primary" :loading="configSaving" @click="handleSaveConfig">
                  <el-icon v-if="hasConfig"><SuccessFilled /></el-icon>
                  {{ hasConfig ? '更新配置' : '保存配置' }}
                </el-button>
                <el-button :loading="testing" @click="handleTestConnection">
                  <el-icon><Connection /></el-icon> 测试连接
                </el-button>
              </div>
            </el-form-item>
          </el-form>

          <div class="config-help">
            <div class="help-title">支持的提供商</div>
            <div class="provider-list">
              <div v-for="p in providers" :key="p.value" class="provider-item">
                <div class="provider-name">{{ p.label }}</div>
                <div class="provider-model">默认模型: {{ p.defaultModel }}</div>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';
.banner-box{display:flex;flex-direction:column;justify-content:center;align-items:center;height:100%;background:rgba(0,0,0,0.35);.title{color:#fff;font-size:40px;margin-bottom:40px;text-shadow:0 .1875rem .5rem #1c1f21;}.info span{display:inline-flex;align-items:center;gap:5px;margin:0 10px;color:#fff;.el-icon{padding:4px;border-radius:50%;color:#fff;font-size:14px;background-color:#539dfd;}}}
.ai-assistant-page{max-width:1400px;margin:0 auto;padding:20px 40px;}
.ai-tabs :deep(.el-tabs__header){background:#fff;border-radius:12px 12px 0 0;padding:0 20px;box-shadow:0 2px 12px rgba(0,0,0,0.08);}
.ai-tabs :deep(.el-tabs__nav-wrap::after){display:none;}
.ai-tabs :deep(.el-tabs__item){font-size:16px;padding:0 30px;height:60px;line-height:60px;}
.ai-tabs :deep(.el-tabs__item.is-active){color:$color;font-weight:600;}
.ai-tabs :deep(.el-tabs__active-bar){background-color:$color;height:3px;}
.tab-content{background:#fff;border-radius:0 0 12px 12px;padding:24px;box-shadow:0 2px 12px rgba(0,0,0,0.08);min-height:600px;}
.content-layout{display:grid;grid-template-columns:400px 1fr;gap:24px;}
.panel-header{display:flex;align-items:center;gap:8px;font-size:18px;font-weight:600;color:$textColor;margin-bottom:20px;padding-bottom:12px;border-bottom:2px solid #f5f7fa;.el-icon{color:$color;font-size:22px;}}
.section{margin-bottom:24px;.section-title{font-size:14px;font-weight:500;color:$textColor;margin-bottom:8px;}.hint-text{font-size:12px;color:#f59e0b;margin-top:8px;}}
.full-width{width:100%;}
.form-actions{display:flex;gap:12px;margin-top:8px;}
.code-upload{padding:30px;border:2px dashed #dcdfe6;border-radius:8px;background:#fafbfc;text-align:center;cursor:pointer;transition:border-color 0.3s;&:hover{border-color:$color;}.upload-icon{font-size:48px;color:#999;}.upload-text{font-size:14px;color:$textColor;margin-top:12px;}.upload-hint{font-size:12px;color:#999;margin-top:4px;}}
.file-list-header{display:flex;justify-content:space-between;align-items:center;padding:8px 12px;background:#f5f7fa;border-radius:6px;margin-top:12px;font-size:13px;color:$textColor;}
.file-list{margin-top:12px;max-height:200px;overflow-y:auto;.file-item{display:flex;align-items:center;gap:8px;padding:8px 12px;background:#f5f7fa;border-radius:6px;margin-bottom:6px;.file-name{flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;}.el-icon:last-child{cursor:pointer;color:#999;&:hover{color:#e74c3c;}}}}
.result-panel{background:#fafbfc;border-radius:12px;padding:20px;display:flex;flex-direction:column;max-height:600px;}
.progress-log{margin-bottom:16px;max-height:150px;overflow-y:auto;.log-item{padding:6px 12px;margin-bottom:4px;border-radius:4px;font-size:13px;font-family:'Consolas',monospace;}}
.analysis-content{flex:1;overflow-y:auto;padding:16px;background:#fff;border-radius:8px;font-size:14px;line-height:1.8;white-space:pre-wrap;}
.code-block{margin:0;padding:12px;background:#2d2d2d;color:#f8f8f2;border-radius:6px;font-family:'Consolas',monospace;font-size:13px;}
.empty-state{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#999;.el-icon{font-size:64px;margin-bottom:16px;color:#ddd;}.hint-text{font-size:12px;color:#67c23a;margin-top:4px;}}
.agent-tab{display:flex;flex-direction:column;height:800px;}
.messages-container{flex:1;overflow-y:auto;padding:16px;background:#fafbfc;border-radius:8px;margin-bottom:16px;}
.welcome-message{display:flex;flex-direction:column;align-items:center;justify-content:center;height:100%;text-align:center;.welcome-icon{width:80px;height:80px;background:$color;border-radius:50%;display:flex;align-items:center;justify-content:center;margin-bottom:20px;.el-icon{font-size:40px;color:#fff;}}.welcome-title{font-size:20px;font-weight:600;color:$textColor;margin-bottom:8px;}.welcome-desc{font-size:14px;color:#666;margin-bottom:16px;}.welcome-list{text-align:left;color:#666;li{padding:4px 0;&:before{content:'✓ ';color:$color;font-weight:bold;}}}}
.message-list .message-item{display:flex;gap:12px;margin-bottom:20px;&.user{flex-direction:row-reverse;.message-text{background:$color;color:#fff;border-radius:18px 18px 4px 18px;}}&.assistant .message-text{background:#fff;color:$textColor;border-radius:18px 18px 18px 4px;border:1px solid $borderColor;}}
.system-message{display:flex;align-items:center;justify-content:center;padding:8px 16px;background:#e8f5e9;color:#388e3c;border-radius:20px;font-size:13px;gap:6px;margin:0 auto;}
.message-avatar{flex-shrink:0;width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;.user-avatar{background:$color;color:#fff;font-size:14px;font-weight:600;}.ai-avatar{font-size:20px;background:#f5f7fa;}}
.paper-selector{margin-bottom:12px;.selector-title{font-size:14px;font-weight:500;color:$textColor;margin-bottom:12px;}.paper-option{padding:12px 16px;background:#fff;border:2px solid $borderColor;border-radius:8px;cursor:pointer;margin-bottom:8px;&:hover{border-color:$color;background:rgba(83,157,253,0.05);}}.paper-header{display:flex;justify-content:space-between;align-items:start;gap:8px;margin-bottom:6px}.paper-title{flex:1;font-size:14px;font-weight:500;color:$textColor;line-height:1.4}.paper-similarity{flex-shrink:0;padding:2px 8px;background:#e8f5e9;color:#388e3c;border-radius:12px;font-size:12px;font-weight:500}}
.message-text{padding:12px 16px;font-size:14px;line-height:1.6;word-break:break-word;white-space:pre-wrap;}
.typing-indicator{display:flex;padding:12px 20px;background:#fff;border-radius:18px;width:fit-content;margin-left:48px;border:1px solid $borderColor;box-shadow:0 2px 8px rgba(0,0,0,0.08);.thinking-content{display:flex;align-items:center;gap:10px;.thinking-icon{font-size:18px;color:$color;animation:spin 1s linear infinite;}.thinking-text{font-size:14px;color:$textColor;}.dots{display:flex;gap:4px;span{width:6px;height:6px;background:$color;border-radius:50%;animation:bounce 1.4s infinite;}span:nth-child(2){animation-delay:0.2s;}span:nth-child(3){animation-delay:0.4s;}}}}
@keyframes spin{from{transform:rotate(0deg);}to{transform:rotate(360deg);}}
@keyframes bounce{0%,80%,100%{transform:scale(0);}40%{transform:scale(1);}}
.uploaded-files{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px;.uploaded-file{display:flex;align-items:center;gap:6px;padding:6px 12px;background:#f5f7fa;border-radius:20px;font-size:13px;}}
.input-actions{display:flex;justify-content:flex-end;gap:12px;}
@media (max-width:1200px){.content-layout{grid-template-columns:1fr;}.result-panel{max-height:400px;}}
.config-warning-banner{display:flex;align-items:center;gap:12px;padding:12px 40px;background:#fff3cd;border:1px solid #ffe58f;border-radius:8px;margin-bottom:20px;.warning-icon{font-size:20px;color:#e6a23c}.warning-text{flex:1;font-size:14px;color:#e6a23c}}
.config-tab-content{display:grid;grid-template-columns:2fr 1fr;gap:24px}
.config-status{display:flex;align-items:center;gap:16px;padding:20px;border-radius:12px;border:1px solid $borderColor;&.success{background:#f0f9ff;border-color:#67c23a;.status-icon{color:#67c23a;font-size:32px}}&.info{background:#f5f7fa;border-color:#dcdfe6;.status-icon{color:#909399;font-size:32px}}.status-info{flex:1}.status-title{font-size:16px;font-weight:600;color:$textColor;margin-bottom:4px}.status-detail{font-size:13px;color:#666}}
.config-form{padding:24px;background:#fff;border-radius:12px;border:1px solid $borderColor}.form-hint{font-size:12px;color:#999;margin-top:4px}
.config-help{padding:20px;background:#fff;border-radius:12px;border:1px solid $borderColor}.help-title{font-size:14px;font-weight:600;color:$textColor;margin-bottom:12px}.provider-list{display:flex;flex-direction:column;gap:8px}.provider-item{display:flex;justify-content:space-between;align-items:center;padding:10px 12px;background:#f5f7fa;border-radius:6px;.provider-name{font-size:14px;color:$textColor}.provider-model{font-size:12px;color:#999}}
@media (max-width:1200px){.config-tab-content{grid-template-columns:1fr}}

// 使用说明样式
.usage-guide-section{margin:20px auto;background:#fff;border-radius:12px;border:1px solid $borderColor;overflow:hidden}.guide-header{display:flex;align-items:center;justify-content:space-between;padding:16px 20px;cursor:pointer;background:#f8f9fa;transition:background 0.3s;&:hover{background:#f0f1f2}.guide-title{display:flex;align-items:center;gap:10px;font-size:16px;font-weight:600;color:$textColor}.toggle-icon{transition:transform 0.3s;&.expanded{transform:rotate(180deg)}}}.guide-content{padding:20px;background:#fff}.guide-item{margin-bottom:20px;&:last-child{margin-bottom:0}.guide-item-title{font-size:15px;font-weight:600;color:$textColor;margin-bottom:8px}.guide-item-text{font-size:14px;color:#666;line-height:1.6;padding-left:12px;border-left:3px solid $color}}

</style>
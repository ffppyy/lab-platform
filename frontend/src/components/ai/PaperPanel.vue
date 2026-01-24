<template>
  <div class="paper-panel">
    <!-- 操作栏 -->
    <div class="panel-toolbar">
      <el-upload
        ref="uploadRef"
        :action="uploadUrl"
        :headers="uploadHeaders"
        :on-success="handleUploadSuccess"
        :on-error="handleUploadError"
        :on-progress="handleUploadProgress"
        :before-upload="beforeUpload"
        :show-file-list="false"
        accept=".pdf"
        :auto-upload="true"
      >
        <el-button type="primary" :loading="uploading">
          <el-icon><Upload /></el-icon>
          {{ uploading ? '上传中...' : '上传论文' }}
        </el-button>
      </el-upload>

      <div class="search-box">
        <el-input
          v-model="searchCategory"
          placeholder="按方法类别搜索..."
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

    <!-- 上传进度 -->
    <div v-if="uploadProgress > 0 && uploadProgress < 100" class="upload-progress">
      <el-progress :percentage="uploadProgress" :status="uploadStatus" />
      <p class="progress-text">AI 正在解析论文内容，请稍候...</p>
    </div>

    <!-- 论文列表 -->
    <div v-loading="loading" class="paper-list">
      <el-empty v-if="!loading && papers.length === 0" description="暂无论文，请上传论文 PDF">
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
              <span class="paper-author">{{ paper.authors }}</span>
              <span class="paper-venue">{{ paper.venue }} · {{ paper.year }}</span>
            </div>
            <p class="paper-abstract">{{ paper.abstractText }}</p>
            <div class="paper-method">
              <el-tag size="small" type="primary">{{ paper.methodCategory || '未分类' }}</el-tag>
              <span class="method-name">{{ paper.methodName }}</span>
            </div>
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
            <el-descriptions-item label="作者">{{ currentPaper.authors }}</el-descriptions-item>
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
          <h4>方法信息</h4>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="方法名称">{{ currentPaper.methodName }}</el-descriptions-item>
            <el-descriptions-item label="方法类别">
              <el-tag>{{ currentPaper.methodCategory || '未分类' }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="方法描述">{{ currentPaper.methodDescription }}</el-descriptions-item>
            <el-descriptions-item label="创新点">{{ currentPaper.keyInnovations }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" @click="usePaperInCode">用于代码改进</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Upload,
  Search,
  Document,
  Delete,
  View
} from '@element-plus/icons-vue'
import { aiAPI } from '@/api'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const uploadUrl = computed(() => {
  return '/api/ai/papers/upload'
})

const uploadHeaders = computed(() => {
  return {
    Authorization: `Bearer ${userStore.token}`
  }
})

const loading = ref(false)
const uploading = ref(false)
const uploadProgress = ref(0)
const uploadStatus = ref('success')
const papers = ref([])
const searchCategory = ref('')
const detailVisible = ref(false)
const currentPaper = ref(null)

// 加载论文列表
const loadPapers = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchCategory.value) {
      params.category = searchCategory.value
    }
    const res = await aiAPI.getPapers(params)
    if (res.code === 200) {
      papers.value = res.data || []
    }
  } catch (error) {
    console.error('加载论文列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 上传前校验
const beforeUpload = (file) => {
  const isPDF = file.type === 'application/pdf'
  if (!isPDF) {
    ElMessage.error('只能上传 PDF 格式的论文')
    return false
  }
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('论文大小不能超过 10MB')
    return false
  }
  uploading.value = true
  uploadProgress.value = 0
  uploadStatus.value = 'success'
  return true
}

// 上传进度
const handleUploadProgress = (event) => {
  uploadProgress.value = Math.floor(event.percent)
}

// 上传成功
const handleUploadSuccess = (response) => {
  uploading.value = false
  uploadProgress.value = 100
  if (response.code === 200) {
    ElMessage.success('论文上传并解析成功')
    loadPapers()
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

// 上传失败
const handleUploadError = () => {
  uploading.value = false
  uploadStatus.value = 'exception'
  ElMessage.error('上传失败，请重试')
}

// 查看论文详情
const viewPaper = async (paper) => {
  try {
    const res = await aiAPI.getPaper(paper.id)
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

// 用于代码改进
const usePaperInCode = () => {
  detailVisible.value = false
  // 可以跳转到代码改进页面并传递论文ID
  ElMessage.info('请在"智能改进"标签页中使用此论文')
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

.panel-toolbar {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;

  .search-box {
    flex: 1;
    max-width: 400px;
  }
}

.upload-progress {
  margin-bottom: 24px;
  padding: 16px;
  background: var(--vp-c-bg-soft);
  border-radius: var(--vp-border-radius-md);

  .progress-text {
    margin: 8px 0 0 0;
    font-size: 13px;
    color: var(--vp-c-text-2);
    text-align: center;
  }
}

.paper-list {
  min-height: 300px;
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
      display: flex;
      flex-direction: column;
      gap: 4px;
      margin-bottom: 8px;

      .paper-author, .paper-venue {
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

    .paper-method {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;

      .method-name {
        font-size: 12px;
        color: var(--vp-c-text-2);
      }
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

// 论文详情对话框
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
    }
  }
}
</style>

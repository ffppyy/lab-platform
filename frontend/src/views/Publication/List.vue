<template>
  <div class="publications-page">
    <div class="header">
      <h1>论文成果</h1>
      <el-button type="primary" @click="showAddDialog = true">
        <el-icon><Plus /></el-icon>
        添加论文
      </el-button>
    </div>

    <div class="content" v-loading="loading" element-loading-text="加载中...">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="网格视图" name="grid">
          <div class="grid-view">
            <div
              v-for="pub in publications"
              :key="pub.id"
              class="pub-card"
              @click="viewDetail(pub)"
            >
              <div class="pub-type">
                <el-tag :type="getTypeColor(pub.type)">
                  {{ getTypeName(pub.type) }}
                </el-tag>
              </div>
              <div class="pub-title">{{ pub.title }}</div>
              <div class="pub-authors">
                <el-icon><User /></el-icon>
                {{ formatAuthors(pub.authors) }}
              </div>
              <div class="pub-venue">{{ pub.venue }}</div>
              <div class="pub-date">
                <el-icon><Calendar /></el-icon>
                {{ formatDate(pub.publicationDate) }}
              </div>
              <div class="pub-citation">
                被引: {{ pub.citationCount }}
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="列表视图" name="list">
          <el-table :data="publications" @row-click="row => viewDetail(row)">
            <el-table-column prop="title" label="标题" width="300" />
            <el-table-column label="作者" width="200">
              <template #default="{ row }">
                {{ formatAuthors(row.authors) }}
              </template>
            </el-table-column>
            <el-table-column prop="venue" label="期刊/会议" width="180" />
            <el-table-column prop="publicationDate" label="发表日期" width="110">
              <template #default="{ row }">
                {{ formatDate(row.publicationDate) }}
              </template>
            </el-table-column>
            <el-table-column prop="type" label="类型" width="90">
              <template #default="{ row }">
                <el-tag :type="getTypeColor(row.type)" size="small">
                  {{ getTypeName(row.type) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="citationCount" label="被引次数" width="90" />
          </el-table>
        </el-tab-pane>
      </el-tabs>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[12, 24, 36]"
        layout="total, sizes, prev, pager, next"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>

    <!-- 添加论文对话框 -->
    <el-dialog v-model="showAddDialog" title="添加论文" width="700px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="论文标题" required>
          <el-input v-model="form.title" placeholder="请输入论文标题" />
        </el-form-item>

        <el-form-item label="作者">
          <el-input
            v-model="form.authors"
            type="textarea"
            :rows="2"
            placeholder='JSON格式，例如：[{"name":"张三","isLabMember":true},{"name":"李四","isLabMember":false}]'
          />
        </el-form-item>

        <el-form-item label="摘要">
          <el-input
            v-model="form.abstractContent"
            type="textarea"
            :rows="4"
            placeholder="请输入论文摘要"
          />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="期刊/会议">
              <el-input v-model="form.venue" placeholder="例如：Nature, CVPR" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发表日期">
              <el-date-picker
                v-model="form.publicationDate"
                type="date"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="DOI">
              <el-input
                v-model="form.doi"
                placeholder="例如：10.1000/xyz123"
                @blur="checkDoiExists"
              >
                <template #append>
                  <el-button @click="fetchByDoi" :loading="fetching" :disabled="!form.doi">
                    自动填充
                  </el-button>
                </template>
              </el-input>
              <div v-if="doiExistsWarning" class="doi-warning">
                <el-icon><Warning /></el-icon>
                该DOI已存在，请勿重复添加
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="arXiv ID">
              <el-input v-model="form.arxivId" placeholder="例如：arXiv:1234.5678" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型">
              <el-select v-model="form.type" placeholder="选择类型" style="width: 100%">
                <el-option label="期刊" value="journal" />
                <el-option label="会议" value="conference" />
                <el-option label="预印本" value="preprint" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" placeholder="选择状态" style="width: 100%">
                <el-option label="已发表" value="published" />
                <el-option label="在审" value="in_review" />
                <el-option label="准备中" value="prepared" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="被引次数">
          <el-input-number v-model="form.citationCount" :min="0" style="width: 100%" />
        </el-form-item>

        <el-form-item label="关键词">
          <el-input v-model="form.keywords" placeholder="用逗号分隔，例如：深度学习, 计算机视觉" />
        </el-form-item>

        <el-form-item label="PDF链接">
          <el-input v-model="form.pdfUrl" placeholder="https://..." />
        </el-form-item>

        <el-form-item label="代码链接">
          <el-input v-model="form.codeUrl" placeholder="GitHub仓库地址" />
        </el-form-item>

        <el-form-item label="数据集链接">
          <el-input v-model="form.datasetUrl" placeholder="数据集下载地址" />
        </el-form-item>

        <el-form-item label="项目主页">
          <el-input v-model="form.projectUrl" placeholder="项目主页URL" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAdd">添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { publicationAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { Plus, Calendar, User, Warning } from '@element-plus/icons-vue'

const router = useRouter()
const publications = ref([])
const loading = ref(false)
const fetching = ref(false)
const activeTab = ref('grid')
const pageNum = ref(1)
const pageSize = ref(12)
const total = ref(0)
const showAddDialog = ref(false)
const doiExistsWarning = ref(false)

const form = ref({
  title: '',
  authors: '[{"name":"","isLabMember":true}]',
  abstractContent: '',
  venue: '',
  publicationDate: null,
  doi: '',
  arxivId: '',
  citationCount: 0,
  pdfUrl: '',
  codeUrl: '',
  datasetUrl: '',
  projectUrl: '',
  type: 'other',
  status: 'prepared',
  keywords: ''
})

onMounted(() => {
  fetchPublications()
})

const fetchPublications = async () => {
  loading.value = true
  try {
    const res = await publicationAPI.getPublications({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res.code === 200 && res.data) {
      publications.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取论文列表失败:', error)
    publications.value = []
  } finally {
    loading.value = false
  }
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchPublications()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1 // 切换每页数量时回到第一页
  fetchPublications()
}

const viewDetail = (pub) => {
  router.push(`/app/publications/${pub.id}`)
}

const handleAdd = async () => {
  if (!form.value.title) {
    ElMessage.warning('请输入论文标题')
    return
  }

  try {
    // 处理作者JSON
    let authors = form.value.authors
    try {
      const parsed = JSON.parse(authors)
      if (!Array.isArray(parsed)) {
        throw new Error('作者格式错误')
      }
      authors = JSON.stringify(parsed)
    } catch {
      // 如果不是JSON格式，尝试简单处理
      const names = authors.split(/[,，]/).map(name => name.trim()).filter(name => name)
      authors = JSON.stringify(names.map(name => ({ name, isLabMember: true })))
    }

    const data = {
      ...form.value,
      authors,
      publicationDate: form.value.publicationDate ? new Date(form.value.publicationDate).toISOString().split('T')[0] : null
    }

    await publicationAPI.addPublication(data)
    ElMessage.success('添加成功')
    showAddDialog.value = false
    // 重置表单
    resetForm()
    await fetchPublications()
  } catch (error) {
    // 显示后端返回的具体错误信息
    const errorMessage = error.response?.data?.message || error.message || '添加失败'
    ElMessage.error(errorMessage)
  }
}

const fetchByDoi = async () => {
  if (!form.value.doi) {
    ElMessage.warning('请先输入DOI')
    return
  }

  fetching.value = true
  try {
    const res = await publicationAPI.fetchByDoi({ doi: form.value.doi })
    if (res.code === 200 && res.data) {
      const data = res.data

      // 填充表单
      if (data.title) form.value.title = data.title
      if (data.authors && data.authors.length > 0) {
        form.value.authors = JSON.stringify(data.authors.map(author => ({
          name: author.name,
          isLabMember: false
        })))
      }
      if (data.abstract) form.value.abstractContent = data.abstract
      if (data.venue) form.value.venue = data.venue
      if (data.publicationDate) form.value.publicationDate = data.publicationDate
      if (data.type) form.value.type = data.type
      // 默认设置为已发表状态
      form.value.status = 'published'
      if (data.url && !form.value.pdfUrl) form.value.pdfUrl = data.url

      ElMessage.success('自动填充成功')
    } else {
      ElMessage.error(res.message || '自动填充失败')
    }
  } catch (error) {
    console.error('DOI解析失败:', error)
    ElMessage.error('DOI解析失败，请检查DOI是否正确')
  } finally {
    fetching.value = false
  }
}

const formatAuthors = (authorsStr) => {
  if (!authorsStr) return '未知作者'

  try {
    const authors = JSON.parse(authorsStr)
    if (Array.isArray(authors)) {
      const names = authors.map(a => a.name || a).filter(Boolean)
      if (names.length <= 3) {
        return names.join(', ')
      } else {
        return names.slice(0, 3).join(', ') + ' 等'
      }
    }
  } catch (e) {
    // 如果解析失败，直接返回字符串
    return authorsStr
  }

  return '未知作者'
}

// 检查DOI是否已存在
const checkDoiExists = async () => {
  const doi = form.value.doi?.trim()

  // 清空警告
  doiExistsWarning.value = false

  // 如果DOI为空，不做检查
  if (!doi) {
    return
  }

  try {
    // 遍历当前论文列表，检查DOI是否已存在
    const exists = publications.value.some(pub => pub.doi === doi)

    if (exists) {
      doiExistsWarning.value = true
    }
  } catch (error) {
    console.error('检查DOI失败:', error)
  }
}

const resetForm = () => {
  // 清空DOI警告
  doiExistsWarning.value = false

  form.value = {
    title: '',
    authors: '[{"name":"","isLabMember":true}]',
    abstractContent: '',
    venue: '',
    publicationDate: null,
    doi: '',
    arxivId: '',
    citationCount: 0,
    pdfUrl: '',
    codeUrl: '',
    datasetUrl: '',
    projectUrl: '',
    type: 'other',
    status: 'prepared',
    keywords: ''
  }
}

const formatDate = (date) => {
  return date ? new Date(date).toLocaleDateString('zh-CN') : '-'
}

const getTypeName = (type) => {
  const map = {
    journal: '期刊',
    conference: '会议',
    preprint: '预印本',
    other: '其他'
  }
  return map[type] || type
}

const getTypeColor = (type) => {
  const map = {
    journal: 'primary',
    conference: 'success',
    preprint: 'warning',
    other: 'info'
  }
  return map[type] || 'info'
}
</script>

<style scoped lang="scss">
/**
 * Publications Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.publications-page {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  padding: 32px 24px;
  max-width: 1300px;
  margin: 0 auto;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  padding: 28px 32px;
  background: linear-gradient(135deg, var(--scholarly-paper) 0%, var(--scholarly-paper-dark) 100%);
  border-radius: 20px;
  box-shadow: var(--scholarly-shadow);
  position: relative;

  &::after {
    content: '';
    position: absolute;
    bottom: 0;
    left: 32px;
    width: 60px;
    height: 3px;
    background: linear-gradient(90deg, var(--scholarly-gold), transparent);
    border-radius: 2px;
  }

  h1 {
    font-family: var(--scholarly-serif);
    font-size: 28px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0;
    display: flex;
    align-items: center;
    gap: 12px;

    &::before {
      content: '📄';
      font-size: 26px;
    }
  }

  .el-button {
    padding: 12px 24px;
    font-weight: 600;
    border-radius: 20px;
    background: var(--scholarly-gold);
    border-color: var(--scholarly-gold);
    box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

    &:hover {
      background: #d4af37;
      border-color: #d4af37;
      transform: translateY(-2px);
    }
  }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 32px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
}

.grid-view {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.pub-card {
  padding: 24px;
  border: 1px solid var(--scholarly-border);
  border-radius: 16px;
  transition: all 0.3s ease;
  cursor: pointer;
  background: linear-gradient(135deg, #fff, var(--scholarly-paper));
  position: relative;

  &:hover {
    border-color: var(--scholarly-gold);
    box-shadow: 0 4px 20px rgba(201, 169, 98, 0.12);
    transform: translateY(-4px);
  }

  .pub-type {
    margin-bottom: 12px;

    .el-tag {
      padding: 6px 14px;
      font-weight: 500;
      border-radius: 16px;
      font-size: 12px;
    }
  }

  .pub-title {
    font-family: var(--scholarly-serif);
    font-size: 16px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin-bottom: 12px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    line-height: 1.6;
  }

  .pub-authors {
    font-size: 13px;
    color: var(--vp-c-text-2);
    margin-bottom: 10px;
    display: flex;
    align-items: center;
    gap: 6px;
    line-height: 1.5;
  }

  .pub-venue {
    font-size: 13px;
    color: var(--scholarly-gold);
    margin-bottom: 10px;
    font-weight: 500;
    font-style: italic;
  }

  .pub-date {
    font-size: 12px;
    color: var(--vp-c-text-3);
    display: flex;
    align-items: center;
    gap: 6px;
    margin-bottom: 8px;
  }

  .pub-citation {
    font-size: 13px;
    color: var(--scholarly-gold);
    font-weight: 600;
  }
}

.el-pagination {
  margin-top: 28px;
  justify-content: center;
  padding: 16px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all 0.3s ease;
    margin: 0 3px;

    &:hover {
      color: var(--scholarly-gold);
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.2);
    }

    &.is-active {
      background: var(--scholarly-gold);
      color: #fff;
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
    }
  }
}

:deep(.el-table__row) {
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    background: var(--scholarly-gold-soft);
  }
}

.doi-warning {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  color: #e6a23c;
  font-size: 13px;
}

// 自定义加载动画样式
.content {
  :deep(.el-loading-mask) {
    background-color: rgba(250, 248, 245, 0.9);
    border-radius: 20px;
  }

  :deep(.el-loading-spinner) {
    .path {
      stroke: var(--scholarly-gold);
    }

    .el-loading-text {
      color: var(--scholarly-ink);
      font-family: var(--scholarly-serif);
      font-size: 14px;
      margin-top: 10px;
    }
  }
}

// 列表为空时的提示
.grid-view:empty::after {
  content: '暂无论文数据';
  display: block;
  text-align: center;
  padding: 60px 20px;
  color: var(--vp-c-text-3);
  font-size: 15px;
}
</style>

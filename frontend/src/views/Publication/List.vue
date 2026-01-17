<template>
  <div class="publications-page">
    <div class="header">
      <h1>论文成果</h1>
      <el-button type="primary" @click="showAddDialog = true">
        <el-icon><Plus /></el-icon>
        添加论文
      </el-button>
    </div>

    <div class="content">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="网格视图" name="grid">
          <div v-loading="loading" class="grid-view">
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
          <el-table :data="publications" v-loading="loading" @row-click="row => viewDetail(row)">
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
        layout="prev, pager, next"
        @current-change="fetchPublications"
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
    publications.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

const viewDetail = (pub) => {
  router.push(`/publications/${pub.id}`)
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
.publications-page {
  padding: 35px;
  max-width: 1300px;
  margin: 0 auto;
  animation: fadeIn 0.6s ease-out;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 35px;
  padding: 30px;
  background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
  border-radius: 20px;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -50%;
    right: -10%;
    width: 250px;
    height: 250px;
    background: radial-gradient(circle, rgba(102, 126, 234, 0.1) 0%, transparent 70%);
    border-radius: 50%;
    pointer-events: none;
  }

  h1 {
    font-size: 32px;
    font-weight: 800;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    position: relative;
    z-index: 1;
    letter-spacing: 1px;
    margin: 0;
  }

  .el-button {
    padding: 14px 28px;
    font-weight: 700;
    font-size: 15px;
    border-radius: 12px;
    box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    letter-spacing: 0.5px;
    border: none;
    position: relative;
    z-index: 1;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 8px 25px rgba(102, 126, 234, 0.4);
    }

    &:active {
      transform: translateY(-1px);
    }
  }
}

.content {
  background: linear-gradient(135deg, #fff 0%, #fafbfc 100%);
  border-radius: 20px;
  padding: 35px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  animation: slideInRight 0.6s ease-out;
}

.grid-view {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 25px;
}

.pub-card {
  padding: 25px;
  border: 2px solid #e8e8e8;
  border-radius: 16px;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
  background: linear-gradient(135deg, #fff 0%, #fafbfc 100%);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 4px;
    background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
    transform: scaleX(0);
    transition: transform 0.4s ease;
  }

  &:hover {
    box-shadow: 0 12px 35px rgba(102, 126, 234, 0.2);
    transform: translateY(-6px);
    border-color: transparent;

    &::before {
      transform: scaleX(1);
    }
  }

  .pub-type {
    margin-bottom: 12px;

    .el-tag {
      padding: 8px 16px;
      font-weight: 700;
      border-radius: 20px;
      font-size: 13px;
      letter-spacing: 0.5px;
    }
  }

  .pub-title {
    font-size: 17px;
    font-weight: 700;
    color: #333;
    margin-bottom: 12px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    line-height: 1.6;
    letter-spacing: 0.3px;
  }

  .pub-authors {
    font-size: 13px;
    color: #666;
    margin-bottom: 12px;
    display: flex;
    align-items: center;
    gap: 6px;
    line-height: 1.5;
    font-weight: 500;
  }

  .pub-venue {
    font-size: 14px;
    color: #666;
    margin-bottom: 12px;
    font-weight: 500;
  }

  .pub-date {
    font-size: 13px;
    color: #999;
    display: flex;
    align-items: center;
    gap: 6px;
    margin-bottom: 8px;
    font-weight: 500;
  }

  .pub-citation {
    font-size: 13px;
    color: #667eea;
    font-weight: 700;
  }
}

.el-pagination {
  margin-top: 35px;
  justify-content: center;
  padding: 20px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 10px;
    font-weight: 700;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    margin: 0 4px;

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
    }

    &.is-active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
    }
  }
}

:deep(.el-table__row) {
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.03) 0%, rgba(118, 75, 162, 0.03) 100%);
  }
}
</style>

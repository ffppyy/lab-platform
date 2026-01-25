<template>
  <!-- 页面 Banner - 参考 Document/List.vue -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">论文成果</div>
      <div class="info">
        <span><el-icon><Document /></el-icon> {{ total }} 篇论文</span>
        <span><el-icon><Folder /></el-icon> {{ yearOptions.length }} 个年份</span>
        <span><el-icon><Star /></el-icon> {{ publications.filter(p => p.isHighlight).length }} 篇精选</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="pubs-main">
    <!-- 筛选器 -->
    <div class="filter-section">
      <div class="filter-row">
        <el-select
          v-model="filters.year"
          placeholder="选择年份"
          clearable
          class="filter-select"
          @change="handleFilterChange"
        >
          <el-option
            v-for="year in yearOptions"
            :key="year"
            :label="year"
            :value="year"
          />
        </el-select>

        <el-select
          v-model="filters.type"
          placeholder="选择类型"
          clearable
          class="filter-select"
          @change="handleFilterChange"
        >
          <el-option label="期刊论文" value="journal" />
          <el-option label="会议论文" value="conference" />
          <el-option label="Arxiv" value="preprint" />
          <el-option label="其他" value="other" />
        </el-select>

        <el-input
          v-model="filters.keyword"
          placeholder="关键词搜索..."
          clearable
          class="filter-input"
          @keyup.enter="handleFilterChange"
          @clear="handleFilterChange"
        >
          <template #prefix>
            <iconpark-icon name="search" />
          </template>
          <template #append>
            <el-button @click="handleFilterChange">
              搜索
            </el-button>
          </template>
        </el-input>

        <el-button type="primary" @click="showAddDialog = true" class="add-btn">
          <el-icon><Plus /></el-icon>
          添加论文
        </el-button>
      </div>
    </div>

    <!-- 论文列表 -->
    <div class="publications-list" v-loading="loading">
      <!-- 经典论文列表风格 -->
      <div class="classics" v-if="publications.length > 0">
        <div
          class="item"
          v-for="(pub, index) in publications"
          :key="pub.id"
          @click="viewDetail(pub)"
        >
          <!-- 封面（左侧） -->
          <div
            class="cover"
            :style="{ backgroundImage: `url(${getPublicationCover(pub)})` }"
            v-if="index % 2 === 0"
          ></div>

          <!-- 论文信息 -->
          <div class="info">
            <div class="content-box">
              <!-- 标题 -->
              <h3 class="title-container">
                <span class="status-tag highlight" v-if="pub.citation_count && pub.citation_count > 50">高引</span>
                <span class="title-text" :title="pub.title">{{ pub.title }}</span>
              </h3>

              <!-- 作者信息 -->
              <p class="author">
                <el-icon><User /></el-icon>
                {{ formatAuthors(pub.authors) }}
              </p>

<!--              &lt;!&ndash; 摘要 &ndash;&gt;-->
<!--              <p class="abstract" v-if="pub.abstractContent">-->
<!--                {{ truncateText(pub.abstractContent, 150) }}-->
<!--              </p>-->

              <!-- 期刊/会议信息 -->
              <p class="venue" v-if="pub.venue">
                <el-icon><Document /></el-icon>
                {{ pub.venue }}
              </p>

              <!-- 统计信息 -->
              <div class="fun" :style="{ textAlign: index % 2 === 0 ? 'end' : 'start' }">
                <span :style="{ paddingLeft: index % 2 !== 0 ? '0' : '30px' }" v-if="pub.year || pub.publication_date">
                  <iconpark-icon name="alarm-clock" /> {{ pub.year || new Date(pub.publication_date).getFullYear() }}
                </span>
                <span><iconpark-icon name="tag-one" /> {{ getTypeName(pub.type) }}</span>
                <span v-if="pub.citation_count"><iconpark-icon name="like" /> {{ pub.citation_count }}</span>
                <span v-if="pub.doi"><iconpark-icon name="link" /> DOI</span>
              </div>
            </div>
          </div>

          <!-- 背景虚化 -->
          <div class="bg" :style="{ backgroundImage: `url(${getPublicationCover(pub)})` }"></div>

          <!-- 封面（右侧） -->
          <div
            class="cover right"
            :style="{ backgroundImage: `url(${getPublicationCover(pub)})` }"
            v-if="index % 2 !== 0"
          ></div>
        </div>
      </div>

      <!-- 空状态 -->
      <Empty info="暂无论文" v-if="!loading && publications.length === 0" />

      <!-- 分页 -->
      <el-pagination
        v-if="total > 0"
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
    <el-dialog v-model="showAddDialog" title="添加论文" width="700px" destroy-on-close>
      <el-form :model="form" label-width="100px" :rules="formRules" ref="formRef">
        <!-- DOI 自动获取 -->
        <el-form-item label="DOI">
          <el-input
            v-model="form.doi"
            placeholder="例如: 10.1000/xyz123"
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
            该 DOI 已存在
          </div>
        </el-form-item>

        <el-divider content-position="center">论文信息</el-divider>

        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="论文标题" />
        </el-form-item>

        <el-form-item label="作者" prop="authors">
          <el-input
            v-model="form.authors"
            type="textarea"
            :rows="2"
            placeholder="作者姓名，用逗号分隔"
          />
        </el-form-item>

        <el-form-item label="摘要">
          <el-input
            v-model="form.abstractContent"
            type="textarea"
            :rows="4"
            placeholder="论文摘要"
          />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="类型" prop="type">
              <el-select v-model="form.type" placeholder="选择类型" style="width: 100%">
                <el-option label="期刊" value="journal" />
                <el-option label="会议" value="conference" />
                <el-option label="预印本" value="preprint" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年份" prop="year">
              <el-input-number v-model="form.year" :min="1900" :max="2100" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="期刊/会议">
          <el-input v-model="form.venue" placeholder="发表期刊或会议名称" />
        </el-form-item>

        <el-form-item label="关键词">
          <el-input v-model="form.keywords" placeholder="关键词，用逗号分隔" />
        </el-form-item>

        <el-form-item label="引用数">
          <el-input-number v-model="form.citationCount" :min="0" style="width: 100%" />
        </el-form-item>

        <el-divider content-position="center">相关链接</el-divider>

        <el-form-item label="代码链接">
          <el-input v-model="form.code_url" placeholder="代码仓库地址" />
        </el-form-item>

        <el-form-item label="数据集链接">
          <el-input v-model="form.dataset_url" placeholder="数据集地址" />
        </el-form-item>

        <el-form-item label="项目主页">
          <el-input v-model="form.project_url" placeholder="项目主页地址" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAdd" :loading="submitting">添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { publicationAPI } from '@/api/Publication'
import { useUserStore } from '@/stores/User'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Document, Folder, Star, User, Warning } from '@element-plus/icons-vue'
import type { Publication } from '@/types/Publication'

const router = useRouter()
const userStore = useUserStore()

// 论文页面专用 Hero 背景图
const heroImage = 'https://images.unsplash.com/photo-1481627834876-b7833e8f5570?w=1600&q=80'

// State
const publications = ref<Publication[]>([])
const loading = ref(false)
const fetching = ref(false)
const submitting = ref(false)
const pageNum = ref(1)
const pageSize = ref(12)
const total = ref(0)
const showAddDialog = ref(false)
const doiExistsWarning = ref(false)
const formRef = ref<FormInstance>()

// Filters
const filters = ref({
  year: null as number | null,
  type: '' as string,
  keyword: ''
})

// Form data
const form = ref({
  title: '',
  authors: '',
  abstractContent: '',
  venue: '',
  publication_date: '',
  year: new Date().getFullYear(),
  doi: '',
  arxiv_id: '',
  pdf_url: '',
  code_url: '',
  dataset_url: '',
  project_url: '',
  type: 'journal' as Publication['type'],
  status: 'prepared' as Publication['status'],
  keywords: '',
  citationCount: 0
})

const keywordsInput = ref('')

// Form validation rules
const formRules: FormRules = {
  title: [{ required: true, message: '请输入论文标题', trigger: 'blur' }],
  authors: [{ required: true, message: '请输入作者信息', trigger: 'blur' }],
  type: [{ required: true, message: '请选择论文类型', trigger: 'change' }],
  year: [{ required: true, message: '请输入年份', trigger: 'blur' }]
}

// Computed
const yearOptions = computed(() => {
  const currentYear = new Date().getFullYear()
  const years: number[] = []
  for (let i = currentYear; i >= 1990; i--) {
    years.push(i)
  }
  return years
})

// Methods
onMounted(() => {
  fetchPublications()
})

const fetchPublications = async () => {
  loading.value = true
  try {
    const params: Record<string, any> = {
      page: pageNum.value,
      size: pageSize.value
    }

    // 添加筛选条件
    if (filters.value.year) {
      params.year = filters.value.year
    }
    if (filters.value.type) {
      params.type = filters.value.type
    }
    if (filters.value.keyword && filters.value.keyword.trim()) {
      params.keyword = filters.value.keyword.trim()
    }

    console.log('发送请求参数:', params)

    const res = await publicationAPI.getPublications(params)
    if (res.code === 200 && res.data) {
      publications.value = res.data.records || res.data.result || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('Failed to fetch publications:', error)
    publications.value = []
  } finally {
    loading.value = false
  }
}

const handleFilterChange = () => {
  pageNum.value = 1
  fetchPublications()
}

const handlePageChange = (page: number) => {
  pageNum.value = page
  fetchPublications()
}

const handleSizeChange = (size: number) => {
  pageSize.value = size
  pageNum.value = 1
  fetchPublications()
}

const viewDetail = (pub: Publication) => {
  router.push(`/lab/publications/${pub.id}`)
}

const handleAdd = async () => {
  if (!formRef.value) return

  await formRef.value.validate()
  submitting.value = true

  try {
    const data: Partial<Publication> = {
      title: form.value.title,
      authors: form.value.authors,
      abstractContent: form.value.abstractContent,
      venue: form.value.venue,
      publication_date: form.value.publication_date,
      year: form.value.year,
      doi: form.value.doi,
      arxiv_id: form.value.arxiv_id,
      pdf_url: form.value.pdf_url,
      code_url: form.value.code_url,
      dataset_url: form.value.dataset_url,
      project_url: form.value.project_url,
      type: form.value.type,
      status: form.value.status,
      keywords: form.value.keywords,
      citation_count: form.value.citationCount
    }

    const res = await publicationAPI.addPublication(data)
    if (res.code === 200) {
      ElMessage.success('添加成功')
      showAddDialog.value = false
      resetForm()
      await fetchPublications()
    } else {
      ElMessage.error(res.message || '添加失败')
    }
  } catch (error: unknown) {
    const err = error as { response?: { data?: { message?: string } }; message?: string }
    const errorMessage = err.response?.data?.message || err.message || '添加失败'
    ElMessage.error(errorMessage)
  } finally {
    submitting.value = false
  }
}

const fetchByDoi = async () => {
  if (!form.value.doi) {
    ElMessage.warning('请先输入 DOI')
    return
  }

  fetching.value = true
  try {
    const res = await publicationAPI.fetchByDoi(form.value.doi)
    if (res.code === 200 && res.data) {
      const data = res.data

      if (data.title) form.value.title = data.title
      if (data.authors) form.value.authors = data.authors
      if (data.abstract) form.value.abstractContent = data.abstract
      if (data.journal) form.value.venue = data.journal
      if (data.year) form.value.year = data.year
      if (data.type) form.value.type = data.type as Publication['type']

      ElMessage.success('自动填充成功')
    } else {
      ElMessage.error(res.message || '获取 DOI 信息失败')
    }
  } catch (error) {
    console.error('DOI fetch failed:', error)
    ElMessage.error('获取 DOI 信息失败，请检查 DOI 是否正确')
  } finally {
    fetching.value = false
  }
}

const checkDoiExists = async () => {
  const doi = form.value.doi?.trim()
  doiExistsWarning.value = false

  if (!doi) return

  try {
    const exists = publications.value.some(pub => pub.doi === doi)
    if (exists) {
      doiExistsWarning.value = true
    }
  } catch (error) {
    console.error('Failed to check DOI:', error)
  }
}

const resetForm = () => {
  doiExistsWarning.value = false
  form.value = {
    title: '',
    authors: '',
    abstractContent: '',
    venue: '',
    publication_date: '',
    year: new Date().getFullYear(),
    doi: '',
    arxiv_id: '',
    pdf_url: '',
    code_url: '',
    dataset_url: '',
    project_url: '',
    type: 'journal',
    status: 'prepared',
    keywords: '',
    citationCount: 0
  }
}

const formatAuthors = (authorsStr: string): string => {
  if (!authorsStr) return 'Unknown'

  try {
    const authors = JSON.parse(authorsStr)
    if (Array.isArray(authors)) {
      const names = authors.map((a: { name?: string } | string) =>
        typeof a === 'string' ? a : a.name
      ).filter(Boolean)
      if (names.length <= 3) {
        return names.join(', ')
      } else {
        return names.slice(0, 3).join(', ') + ' et al.'
      }
    }
  } catch {
    // If parsing fails, treat as plain string
    const names = authorsStr.split(/[,，]/).map(n => n.trim()).filter(n => n)
    if (names.length <= 3) {
      return names.join(', ')
    }
    return names.slice(0, 3).join(', ') + ' et al.'
  }

  return authorsStr
}

const getTypeName = (type: string): string => {
  const map: Record<string, string> = {
    journal: '期刊论文',
    conference: '会议论文',
    preprint: '预印本',
    other: '其他'
  }
  return map[type] || type
}

const getTypeColor = (type: string): string => {
  const map: Record<string, string> = {
    journal: 'primary',
    conference: 'success',
    preprint: 'warning',
    other: 'info'
  }
  return map[type] || 'info'
}

const getPublicationCover = (pub: Publication): string => {
  // 使用论文ID生成固定的随机封面图片，确保每篇论文有唯一但稳定的封面
  return `https://picsum.photos/seed/pub${pub.id}/600/400`
}

const truncateText = (text: string, maxLength: number): string => {
  if (text.length <= maxLength) return text
  return text.substring(0, maxLength) + '...'
}
</script>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式 - 参考 Document/List.vue
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.3);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 14px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      margin: 0 12px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #539dfd; }
      &:nth-child(2) .el-icon { background-color: #f5a630; }
      &:nth-child(3) .el-icon { background-color: #22c55e; }
    }
  }
}

// 主体内容
.pubs-main {
  width: 850px;
  margin: 0 auto;
  margin-bottom: 15px;
  padding: 20px 0;
}

// 筛选器
.filter-section {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px dashed $borderColor;

  .filter-row {
    display: flex;
    gap: 16px;
    align-items: center;
    flex-wrap: wrap;
  }

  .filter-select {
    width: 150px;
  }

  .filter-input {
    flex: 1;
    min-width: 200px;
    max-width: 400px;

    iconpark-icon {
      color: #999;
    }

    :deep(.el-input-group__append) {
      background: $color;
      border-color: $color;
      color: #fff;
      padding: 0 15px;
      cursor: pointer;
      transition: all $move;

      &:hover {
        background: darken(#539dfd, 10%);
      }

      .el-button {
        color: #fff;
        margin: 0;
        padding: 0;
      }
    }
  }

  .add-btn {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 6px;

    :deep(.el-icon) {
      color: white !important;
      font-size: 16px;
    }
  }
}

// 论文列表容器
.publications-list {
  margin-top: 20px;
}

// 经典论文列表风格 - 参考 Document/List.vue
.classics {
  // 论文项
  .item {
    position: relative;
    overflow: hidden;
    display: flex;
    height: 230px;
    margin-bottom: 15px;
    background-color: #333;
    border-radius: $round;
    cursor: pointer;

    &:hover {
      .cover {
        transform: scale(1.2);
      }
    }

    // 封面
    .cover {
      position: relative;
      width: 45%;
      background: url("") no-repeat center;
      background-size: cover;
      transition: all $move;
      transform: scale(1);
      clip-path: polygon(0 0, 100% 0, 90% 100%, 0 100%);
      z-index: 1;

      &.right {
        clip-path: polygon(10% 0, 100% 0, 100% 100%, 0 100%);
      }
    }

    // 论文信息
    .info {
      position: relative;
      width: 65%;
      padding: 20px 40px;
      z-index: 2;

      .content-box {
        display: flex;
        flex-direction: column;
        justify-content: space-between;
        height: 100%;
      }

      // 标题容器
      h3.title-container {
        position: relative;
        width: 100%;
        padding-top: 10px;
        padding-bottom: 10px;
        color: #fff;
        font-size: 22px;
        line-height: 1.4;
        overflow: hidden;
        white-space: nowrap;
        display: flex;
        align-items: center;

        // 右侧渐变遮罩
        &::after {
          content: '';
          position: absolute;
          right: 0;
          top: 0;
          width: 60px;
          height: 100%;
          background: linear-gradient(to right, transparent, rgba(51, 51, 51, 0.9));
          pointer-events: none;
          opacity: 1;
          transition: opacity 0.3s ease;
        }

        &:hover::after {
          opacity: 0;
        }

        // 状态标签
        .status-tag {
          flex-shrink: 0;
          display: inline-block;
          padding: 2px 8px;
          margin-right: 8px;
          font-size: 12px;
          font-weight: 500;
          border-radius: 10px;

          &.highlight {
            background: rgba(245, 158, 11, 0.3);
            color: #f59e0b;
          }
        }

        // 标题文本 - 带hover滚动效果
        .title-text {
          display: inline-block;
          white-space: nowrap;
          padding-right: 50px;
        }

        // hover时触发滚动动画
        &:hover .title-text {
          animation: marquee-scroll 10s linear infinite;
        }
      }

      // 标题滚动动画 - 从右到左循环滚动
      @keyframes marquee-scroll {
        0% {
          transform: translateX(0);
        }
        5% {
          transform: translateX(0);
        }
        45% {
          transform: translateX(-50%);
        }
        50% {
          transform: translateX(-50%);
        }
        95% {
          transform: translateX(0);
        }
        100% {
          transform: translateX(0);
        }
      }

      // 作者信息
      .author {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #dfdfdf;
        font-size: 14px;

        .el-icon {
          font-size: 16px;
        }
      }

      // 摘要
      .abstract {
        color: #cccccc;
        font-size: 14px;
        line-height: 1.6;
        margin: 10px 0;

        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
      }

      // 期刊/会议信息
      .venue {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #f0f0f0;
        font-size: 14px;
        font-weight: 500;

        .el-icon {
          font-size: 16px;
        }
      }

      // 统计信息
      .fun {
        padding-top: 15px;

        span {
          padding-left: 30px;
          font-size: 12px;
          color: #ffffff;

          iconpark-icon {
            padding: 4px;
            margin-top: -2px;
            margin-right: 3px;
            color: #fff;
            border-radius: 50%;
            vertical-align: middle;
          }

          &:nth-child(1) iconpark-icon {
            background-color: #539dfd;
          }

          &:nth-child(2) iconpark-icon {
            background-color: #f5a630;
          }

          &:nth-child(3) iconpark-icon {
            background-color: #22c55e;
          }

          &:nth-child(4) iconpark-icon {
            background-color: #b335ec;
          }
        }
      }
    }

    // 背景虚化
    .bg {
      position: absolute;
      width: 100%;
      height: 250px;
      background-position-x: center;
      background-position-y: center;
      background-size: cover;
      filter: blur(2.5rem) brightness(0.6);
    }
  }

  // 最后一个取消下边距
  & .item:last-of-type {
    margin-bottom: 0;
  }
}

// 分页
.el-pagination {
  margin-top: 40px;
  justify-content: center;
  padding: 20px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all $move;
    margin: 0 3px;

    &:hover {
      color: #539dfd;
      box-shadow: 0 2px 8px rgba(83, 157, 253, 0.2);
    }

    &.is-active {
      background: #539dfd;
      color: #fff;
      box-shadow: 0 2px 8px rgba(83, 157, 253, 0.3);
    }
  }
}

// 对话框样式
.doi-warning {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  color: #e6a23c;
  font-size: 13px;
}

.form-tip {
  margin-left: 12px;
  font-size: 13px;
  color: #999;
}

:deep(.el-dialog) {
  border-radius: 16px;

  .el-dialog__header {
    padding: 20px 24px;

    .el-dialog__title {
      font-size: 18px;
      font-weight: 600;
      color: #333;
    }
  }

  .el-dialog__body {
    padding: 24px;
  }

  .el-dialog__footer {
    padding: 16px 24px;
  }
}

:deep(.el-divider__text) {
  font-size: 13px;
  color: #999;
  background: #fff;
}

// 响应式
@media (max-width: 900px) {
  .banner-box {
    .title {
      font-size: 32px;
      margin-bottom: 30px;
    }

    .info {
      flex-wrap: wrap;
      justify-content: center;
      gap: 8px;

      span {
        margin: 0 8px;
        font-size: 12px;
      }
    }
  }

  .pubs-main {
    width: 100%;
    padding: 20px 16px 80px;
  }

  .filter-section {
    margin-bottom: 24px;
    padding: 16px;

    .filter-row {
      flex-direction: column;
      gap: 10px;

      .filter-select,
      .filter-input {
        width: 100% !important;
      }

      .add-btn {
        width: 100%;
      }
    }
  }

  .classics .item {
    height: auto;
    min-height: 200px;
    flex-direction: column;

    .cover {
      width: 100%;
      height: 150px;
      clip-path: none !important;
    }

    .info {
      width: 100%;
      padding: 15px 20px;

      h3 {
        font-size: 16px;

        .status-tag {
          font-size: 10px;
        }
      }

      .author {
        font-size: 12px;
      }

      .fun {
        text-align: start !important;

        span {
          padding-left: 0 !important;
          padding-right: 16px;
          font-size: 11px;
        }
      }
    }
  }
}

@media (max-width: 600px) {
  .banner-box {
    .title {
      font-size: 28px;
      margin-bottom: 24px;
    }

    .info span {
      font-size: 11px;
      margin: 0 6px;

      .el-icon {
        padding: 5px;
        font-size: 12px;
      }
    }
  }

  .pubs-main {
    padding: 16px 12px 80px;
  }

  .filter-section {
    padding: 14px;
    border-radius: 12px;

    .filter-row {
      gap: 8px;
    }
  }

  .classics .item {
    margin-bottom: 12px;
    border-radius: 12px;

    .cover {
      height: 120px;
    }

    .info {
      padding: 12px 14px;

      h3 {
        font-size: 14px;
        line-height: 1.5;
      }

      .author {
        font-size: 11px;
      }

      .fun span {
        padding-right: 12px;
        font-size: 10px;

        .el-icon {
          padding: 3px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .banner-box .title {
    font-size: 24px;
  }

  .pubs-main {
    padding: 12px 10px 80px;
  }

  .classics .item .info {
    padding: 10px 12px;

    h3 {
      font-size: 13px;

      .status-tag {
        font-size: 9px;
        padding: 1px 5px;
      }
    }
  }
}

// 弹窗移动端适配
@media (max-width: 750px) {
  .publication-dialog,
  .add-dialog {
    :deep(.el-dialog) {
      width: 95% !important;
      margin: 2vh auto !important;

      .el-dialog__body {
        padding: 16px;
        max-height: 75vh;
        overflow-y: auto;
      }
    }
  }
}
</style>


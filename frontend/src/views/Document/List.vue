<template>
  <div class="documents-page">
    <div class="header">
      <h1>知识库</h1>
      <el-input
        v-model="keyword"
        placeholder="搜索文档..."
        style="width: 300px"
        @keyup.enter="handleSearch"
      >
        <template #suffix>
          <el-icon @click="handleSearch"><Search /></el-icon>
        </template>
      </el-input>
    </div>

    <div class="content">
      <!-- 分类导航 -->
      <div class="categories">
        <el-tag
          v-for="cat in categories"
          :key="cat.id"
          :type="selectedCategory === cat.id ? 'primary' : 'info'"
          @click="selectCategory(cat.id)"
          style="cursor: pointer; margin-right: 10px"
        >
          {{ cat.name }}
        </el-tag>
      </div>

      <!-- 文档列表 -->
      <div class="doc-list">
        <div
          v-for="doc in documents"
          :key="doc.id"
          class="doc-item"
          @click="goToDetail(doc.id)"
        >
          <div class="doc-title">{{ doc.title }}</div>
          <div class="doc-meta">
            <span><el-icon><View /></el-icon> {{ doc.viewCount }}</span>
            <span><el-icon><Clock /></el-icon> {{ formatDate(doc.createdAt) }}</span>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchDocuments"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { docAPI } from '@/api'

const router = useRouter()
const documents = ref([])
const categories = ref([
  { id: null, name: '全部' },
  { id: 1, name: '新人入门' },
  { id: 2, name: '开发实践' },
  { id: 3, name: '算法模型' }
])
const selectedCategory = ref(null)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

onMounted(() => {
  fetchDocuments()
})

const fetchDocuments = async () => {
  const res = await docAPI.getDocuments({
    categoryId: selectedCategory.value,
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })
  documents.value = res.data.records
  total.value = res.data.total
}

const selectCategory = (id) => {
  selectedCategory.value = id
  pageNum.value = 1
  fetchDocuments()
}

const handleSearch = async () => {
  if (!keyword.value) {
    fetchDocuments()
    return
  }

  const res = await docAPI.searchDocuments({
    keyword: keyword.value,
    pageNum: pageNum.value,
    pageSize: pageSize.value
  })
  documents.value = res.data.records
  total.value = res.data.total
}

const goToDetail = (id) => {
  router.push(`/docs/${id}`)
}

const formatDate = (date) => {
  return new Date(date).toLocaleDateString('zh-CN')
}
</script>

<style scoped lang="scss">
.documents-page {
  padding: 30px;
  max-width: 1200px;
  margin: 0 auto;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;

  h1 {
    font-size: 28px;
    color: #333;
  }
}

.content {
  background: #fff;
  border-radius: 12px;
  padding: 30px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.categories {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.doc-list {
  .doc-item {
    padding: 20px;
    border-bottom: 1px solid #eee;
    cursor: pointer;
    transition: background 0.3s ease;

    &:hover {
      background: #f5f7fa;
    }

    &:last-child {
      border-bottom: none;
    }
  }

  .doc-title {
    font-size: 18px;
    font-weight: 600;
    color: #333;
    margin-bottom: 10px;
  }

  .doc-meta {
    display: flex;
    gap: 20px;
    color: #999;
    font-size: 14px;

    span {
      display: flex;
      align-items: center;
      gap: 5px;
    }
  }
}

.el-pagination {
  margin-top: 30px;
  justify-content: center;
}
</style>

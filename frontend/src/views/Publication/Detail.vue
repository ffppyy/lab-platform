<template>
  <div class="publication-detail-page">
    <div v-loading="loading" class="content">
      <!-- 返回按钮 -->
      <el-button @click="goBack" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
        返回列表
      </el-button>

      <!-- 论文头部 -->
      <div class="paper-header">
        <el-tag :type="getTypeColor(publication.type)" size="large" class="type-tag">
          {{ getTypeName(publication.type) }}
        </el-tag>
        <h1 class="title">{{ publication.title }}</h1>

        <div class="meta-info">
          <div class="venue" v-if="publication.venue">
            <el-icon><Document /></el-icon>
            {{ publication.venue }}
          </div>
          <div class="date" v-if="publication.publicationDate">
            <el-icon><Calendar /></el-icon>
            {{ formatDate(publication.publicationDate) }}
          </div>
          <div class="status">
            <el-tag :type="getStatusColor(publication.status)" size="small">
              {{ getStatusName(publication.status) }}
            </el-tag>
          </div>
        </div>
      </div>

      <!-- 作者信息 -->
      <div class="authors-section" v-if="authorsList.length > 0">
        <h3>作者</h3>
        <div class="authors-list">
          <el-tag
            v-for="(author, idx) in authorsList"
            :key="idx"
            :type="author.isLabMember ? 'success' : 'info'"
            effect="plain"
            size="large"
            class="author-tag"
          >
            {{ author.name }}
            <span v-if="author.isLabMember" class="lab-badge">实验室成员</span>
          </el-tag>
        </div>
      </div>

      <!-- 摘要 -->
      <div class="abstract-section" v-if="publication.abstractContent">
        <h3>摘要</h3>
        <p class="abstract">{{ publication.abstractContent }}</p>
      </div>

      <!-- 关键词 -->
      <div class="keywords-section" v-if="publication.keywords">
        <h3>关键词</h3>
        <div class="keywords">
          <el-tag
            v-for="(keyword, idx) in keywordList"
            :key="idx"
            class="keyword-tag"
          >
            {{ keyword }}
          </el-tag>
        </div>
      </div>

      <!-- 链接资源 -->
      <div class="links-section">
        <h3>资源链接</h3>
        <div class="links-grid">
          <a
            v-if="publication.pdfUrl"
            :href="publication.pdfUrl"
            target="_blank"
            class="link-item"
          >
            <el-icon><Document /></el-icon>
            <span>PDF</span>
          </a>
          <a
            v-if="publication.codeUrl"
            :href="publication.codeUrl"
            target="_blank"
            class="link-item"
          >
            <el-icon><Link /></el-icon>
            <span>代码</span>
          </a>
          <a
            v-if="publication.datasetUrl"
            :href="publication.datasetUrl"
            target="_blank"
            class="link-item"
          >
            <el-icon><FolderOpened /></el-icon>
            <span>数据集</span>
          </a>
          <a
            v-if="publication.projectUrl"
            :href="publication.projectUrl"
            target="_blank"
            class="link-item"
          >
            <el-icon><HomeFilled /></el-icon>
            <span>项目主页</span>
          </a>
          <a
            v-if="publication.doi"
            :href="`https://doi.org/${publication.doi}`"
            target="_blank"
            class="link-item"
          >
            <el-icon><Link /></el-icon>
            <span>DOI: {{ publication.doi }}</span>
          </a>
          <a
            v-if="publication.arxivId"
            :href="`https://arxiv.org/abs/${publication.arxivId}`"
            target="_blank"
            class="link-item"
          >
            <el-icon><Link /></el-icon>
            <span>arXiv: {{ publication.arxivId }}</span>
          </a>
        </div>
      </div>

      <!-- 统计信息 -->
      <div class="stats-section">
        <div class="stat-item">
          <el-icon class="stat-icon"><View /></el-icon>
          <span class="stat-value">{{ publication.citationCount }}</span>
          <span class="stat-label">被引次数</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { publicationAPI } from '@/api'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const publication = ref({})
const loading = ref(false)

const authorsList = computed(() => {
  try {
    const parsed = JSON.parse(publication.value.authors || '[]')
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
})

const keywordList = computed(() => {
  if (!publication.value.keywords) return []
  return publication.value.keywords.split(/[,，]/).map(k => k.trim()).filter(k => k)
})

onMounted(async () => {
  await fetchPublication()
})

const fetchPublication = async () => {
  loading.value = true
  try {
    const id = route.params.id
    const res = await publicationAPI.getPublication(id)
    if (res.code === 200) {
      publication.value = res.data
    } else {
      ElMessage.error('论文不存在')
      goBack()
    }
  } catch (error) {
    ElMessage.error('加载失败')
    goBack()
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/publications')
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

const getStatusName = (status) => {
  const map = {
    published: '已发表',
    in_review: '在审',
    prepared: '准备中'
  }
  return map[status] || status
}

const getStatusColor = (status) => {
  const map = {
    published: 'success',
    in_review: 'warning',
    prepared: 'info'
  }
  return map[status] || 'info'
}
</script>

<style scoped lang="scss">
.publication-detail-page {
  padding: 30px;
  max-width: 900px;
  margin: 0 auto;
}

.content {
  background: #fff;
  border-radius: 12px;
  padding: 40px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.back-btn {
  margin-bottom: 20px;
}

.paper-header {
  margin-bottom: 40px;
  padding-bottom: 30px;
  border-bottom: 1px solid #eee;

  .type-tag {
    margin-bottom: 20px;
  }

  .title {
    font-size: 32px;
    font-weight: 700;
    color: #333;
    margin: 0 0 20px 0;
    line-height: 1.4;
  }

  .meta-info {
    display: flex;
    flex-wrap: wrap;
    gap: 20px;
    align-items: center;
    font-size: 14px;
    color: #666;

    > div {
      display: flex;
      align-items: center;
      gap: 5px;
    }
  }
}

.authors-section {
  margin-bottom: 40px;

  h3 {
    font-size: 18px;
    color: #333;
    margin-bottom: 15px;
  }

  .authors-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .author-tag {
      padding: 8px 15px;
      font-size: 14px;

      .lab-badge {
        margin-left: 5px;
        font-size: 12px;
        opacity: 0.8;
      }
    }
  }
}

.abstract-section {
  margin-bottom: 40px;

  h3 {
    font-size: 18px;
    color: #333;
    margin-bottom: 15px;
  }

  .abstract {
    font-size: 16px;
    line-height: 1.8;
    color: #555;
    text-align: justify;
  }
}

.keywords-section {
  margin-bottom: 40px;

  h3 {
    font-size: 18px;
    color: #333;
    margin-bottom: 15px;
  }

  .keywords {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .keyword-tag {
      background: #f0f9ff;
      border-color: #b3d8ff;
      color: #409eff;
    }
  }
}

.links-section {
  margin-bottom: 40px;

  h3 {
    font-size: 18px;
    color: #333;
    margin-bottom: 15px;
  }

  .links-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 15px;

    .link-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      border: 1px solid #ddd;
      border-radius: 8px;
      text-decoration: none;
      color: #333;
      transition: all 0.3s ease;
      font-size: 14px;

      &:hover {
        border-color: #409eff;
        color: #409eff;
        background: #f0f9ff;
      }
    }
  }
}

.stats-section {
  display: flex;
  gap: 30px;
  padding-top: 30px;
  border-top: 1px solid #eee;

  .stat-item {
    display: flex;
    align-items: center;
    gap: 10px;

    .stat-icon {
      font-size: 24px;
      color: #409eff;
    }

    .stat-value {
      font-size: 24px;
      font-weight: 700;
      color: #333;
    }

    .stat-label {
      font-size: 14px;
      color: #999;
    }
  }
}
</style>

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

          <!-- 认领按钮 -->
          <div class="claim-actions" v-if="currentUserId">
            <button
              v-if="!hasClaimed"
              class="claim-btn"
              @click="openClaimDialog"
            >
              <span class="claim-btn-bg"></span>
              <span class="claim-btn-content">
                <svg class="claim-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/>
                  <circle cx="9" cy="7" r="4"/>
                  <path d="M19 8v6M22 11h-6"/>
                </svg>
                认领这篇论文
              </span>
            </button>
            <el-button
              v-else
              type="danger"
              @click="handleCancelClaim"
              plain
              class="cancel-claim-btn"
            >
              取消认领
            </el-button>
          </div>
        </div>
      </div>

      <!-- 认领者列表 -->
      <div class="claims-section" v-if="claims.length > 0">
        <h3>认领者</h3>
        <div class="claims-list">
          <el-tag
            v-for="(claim, idx) in claims"
            :key="claim.id"
            type="success"
            size="large"
            class="claim-tag"
          >
            第{{ claim.authorOrder }}作者
            <span v-if="claim.isFirstAuthor" class="claim-badge">（第一作者）</span>
            <span v-if="claim.isCorrespondingAuthor" class="claim-badge">（通讯作者）</span>
          </el-tag>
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
            class="link-item link-item-doi"
          >
            <el-icon><Link /></el-icon>
            <span class="doi-text">DOI: {{ publication.doi }}</span>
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
    </div>

    <!-- 认领对话框 -->
    <el-dialog
      v-model="claimDialogVisible"
      title="认领论文"
      width="500px"
    >
      <el-form :model="claimForm" label-width="120px">
        <el-form-item label="你是第几位作者">
          <el-input-number
            v-model="claimForm.authorOrder"
            :min="1"
            :max="authorsList.length || 10"
          />
          <span class="form-tip">（从1开始，表示第几作者）</span>
        </el-form-item>

        <el-form-item label="是否第一作者">
          <el-switch v-model="claimForm.isFirstAuthor" />
          <span class="form-tip">（如果排第一，建议开启）</span>
        </el-form-item>

        <el-form-item label="是否通讯作者">
          <el-switch v-model="claimForm.isCorrespondingAuthor" />
          <span class="form-tip">（通讯作者通常负责联系）</span>
        </el-form-item>

        <el-form-item label="贡献类型">
          <el-select v-model="claimForm.contributionType" style="width: 100%">
            <el-option label="作者" value="author" />
            <el-option label="导师" value="supervisor" />
            <el-option label="合作者" value="collaborator" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="claimDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleClaim">确认认领</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { publicationAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const publication = ref({})
const loading = ref(false)
const hasClaimed = ref(false)
const claims = ref([])
const claimDialogVisible = ref(false)
const claimForm = ref({
  authorOrder: 1,
  isFirstAuthor: false,
  isCorrespondingAuthor: false,
  contributionType: 'author'
})

const currentUserId = computed(() => userStore.userInfo?.id)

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
  await checkClaimStatus()
  await fetchClaims()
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

const checkClaimStatus = async () => {
  if (!currentUserId.value) return

  try {
    const id = route.params.id
    const res = await publicationAPI.checkClaimStatus(id, currentUserId.value)
    if (res.code === 200) {
      hasClaimed.value = res.data
    }
  } catch (error) {
    console.error('检查认领状态失败', error)
  }
}

const fetchClaims = async () => {
  try {
    const id = route.params.id
    const res = await publicationAPI.getPublicationClaims(id)
    if (res.code === 200) {
      claims.value = res.data || []
    }
  } catch (error) {
    console.error('获取认领列表失败', error)
  }
}

const openClaimDialog = () => {
  claimForm.value = {
    authorOrder: 1,
    isFirstAuthor: false,
    isCorrespondingAuthor: false,
    contributionType: 'author'
  }
  claimDialogVisible.value = true
}

const handleClaim = async () => {
  if (!currentUserId.value) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const id = route.params.id
    const data = {
      userId: currentUserId.value,
      ...claimForm.value
    }
    const res = await publicationAPI.claimPublication(id, data)
    if (res.code === 200) {
      ElMessage.success('认领成功')
      claimDialogVisible.value = false
      hasClaimed.value = true
      await fetchClaims()
    } else {
      ElMessage.error(res.message || '认领失败')
    }
  } catch (error) {
    ElMessage.error('认领失败')
  }
}

const handleCancelClaim = async () => {
  if (!currentUserId.value) return

  try {
    await ElMessageBox.confirm('确定要取消认领这篇论文吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const id = route.params.id
    const res = await publicationAPI.cancelClaim(id, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('已取消认领')
      hasClaimed.value = false
      await fetchClaims()
    } else {
      ElMessage.error(res.message || '取消失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('取消失败')
    }
  }
}

const goBack = () => {
  router.push('/app/publications')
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

// 添加User图标导入
const User = {
  template: '<svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg"><path fill="currentColor" d="M512 512a192 192 0 1 0 0-384 192 192 0 0 0 0 384zm0 64a256 256 0 1 1 0-512 256 256 0 0 1 0 512zm320 320v-96a96 96 0 0 0-96-96H288a96 96 0 0 0-96 96v96a32 32 0 1 1-64 0v-96a160 160 0 0 1 160-160h448a160 160 0 0 1 160 160v96a32 32 0 1 1-64 0z"/></svg>'
}
</script>

<style scoped lang="scss">
/**
 * Publication Detail Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.publication-detail-page {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  padding: 32px 24px;
  max-width: 1400px;
  margin: 0 auto;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 40px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
}

.back-btn {
  margin-bottom: 20px;
  border-radius: 20px;
  border-color: var(--scholarly-border);
  color: var(--scholarly-ink);

  &:hover {
    color: var(--scholarly-gold);
    border-color: var(--scholarly-gold);
  }
}

.paper-header {
  margin-bottom: 32px;
  padding-bottom: 28px;
  border-bottom: 1px solid var(--scholarly-border);
  position: relative;

  &::after {
    content: '';
    position: absolute;
    bottom: -1px;
    left: 0;
    width: 60px;
    height: 3px;
    background: linear-gradient(90deg, var(--scholarly-gold), transparent);
    border-radius: 2px;
  }

  .type-tag {
    margin-bottom: 16px;
  }

  .title {
    font-family: var(--scholarly-serif);
    font-size: 28px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0 0 20px 0;
    line-height: 1.5;
  }

  .meta-info {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
    align-items: center;
    font-size: 14px;
    color: var(--vp-c-text-2);

    > div {
      display: flex;
      align-items: center;
      gap: 5px;
    }

    .claim-actions {
      margin-left: auto;

      .claim-btn {
        position: relative;
        padding: 12px 24px;
        border: none;
        border-radius: 50px;
        cursor: pointer;
        overflow: hidden;
        background: transparent;
        isolation: isolate;

        .claim-btn-bg {
          position: absolute;
          inset: 0;
          background: linear-gradient(135deg, #c9a962 0%, #e8d5a3 50%, #c9a962 100%);
          background-size: 200% 200%;
          border-radius: 50px;
          z-index: -1;
          animation: shimmer 3s ease-in-out infinite;
          box-shadow:
            0 4px 15px rgba(201, 169, 98, 0.4),
            inset 0 1px 0 rgba(255, 255, 255, 0.3);
        }

        .claim-btn-content {
          display: flex;
          align-items: center;
          gap: 8px;
          font-size: 14px;
          font-weight: 600;
          color: #2c3e50;
          text-shadow: 0 1px 0 rgba(255, 255, 255, 0.3);
        }

        .claim-icon {
          width: 18px;
          height: 18px;
          stroke: #2c3e50;
        }

        &:hover {
          transform: translateY(-2px);

          .claim-btn-bg {
            box-shadow:
              0 8px 25px rgba(201, 169, 98, 0.5),
              inset 0 1px 0 rgba(255, 255, 255, 0.4);
            animation: shimmer 1.5s ease-in-out infinite;
          }
        }

        &:active {
          transform: translateY(0);

          .claim-btn-bg {
            box-shadow:
              0 2px 10px rgba(201, 169, 98, 0.3),
              inset 0 2px 4px rgba(0, 0, 0, 0.1);
          }
        }

        transition: transform 0.2s ease;
      }

      @keyframes shimmer {
        0%, 100% { background-position: 0% 50%; }
        50% { background-position: 100% 50%; }
      }

      .cancel-claim-btn {
        border-radius: 50px;
        padding: 10px 20px;
      }
    }
  }
}

.claims-section {
  margin-bottom: 32px;
  padding: 20px;
  background: var(--scholarly-gold-soft);
  border-radius: 12px;
  border: 1px solid rgba(201, 169, 98, 0.2);

  h3 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    color: var(--scholarly-ink);
    margin-bottom: 14px;
  }

  .claims-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .claim-tag {
      padding: 8px 14px;
      font-size: 14px;
      border-radius: 16px;

      .claim-badge {
        margin-left: 5px;
        font-size: 12px;
        opacity: 0.8;
      }
    }
  }
}

.form-tip {
  margin-left: 10px;
  font-size: 12px;
  color: var(--vp-c-text-3);
}

.authors-section {
  margin-bottom: 32px;

  h3 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    color: var(--scholarly-ink);
    margin-bottom: 14px;
  }

  .authors-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .author-tag {
      padding: 8px 14px;
      font-size: 14px;
      border-radius: 16px;

      .lab-badge {
        margin-left: 5px;
        font-size: 12px;
        opacity: 0.8;
      }
    }
  }
}

.abstract-section {
  margin-bottom: 32px;

  h3 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    color: var(--scholarly-ink);
    margin-bottom: 14px;
  }

  .abstract {
    font-size: 15px;
    line-height: 1.9;
    color: var(--scholarly-ink);
    text-align: justify;
    padding: 20px;
    background: var(--scholarly-paper);
    border-radius: 12px;
    border-left: 3px solid var(--scholarly-gold);
  }
}

.keywords-section {
  margin-bottom: 32px;

  h3 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    color: var(--scholarly-ink);
    margin-bottom: 14px;
  }

  .keywords {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .keyword-tag {
      background: var(--scholarly-gold-soft);
      border-color: rgba(201, 169, 98, 0.2);
      color: var(--scholarly-gold);
      border-radius: 16px;
      padding: 6px 14px;
    }
  }
}

.links-section {
  margin-bottom: 32px;

  h3 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    color: var(--scholarly-ink);
    margin-bottom: 14px;
  }

  .links-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 12px;

    .link-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      border: 1px solid var(--scholarly-border);
      border-radius: 12px;
      text-decoration: none;
      color: var(--scholarly-ink);
      transition: all 0.3s ease;
      font-size: 14px;
      background: #fff;

      &:hover {
        border-color: var(--scholarly-gold);
        color: var(--scholarly-gold);
        background: var(--scholarly-gold-soft);
      }

      &.link-item-doi {
        min-width: 300px;
        flex: 1 1 300px;

        .doi-text {
          word-break: break-all;
          line-height: 1.4;
        }
      }
    }
  }
}

.stats-section {
  display: flex;
  gap: 30px;
  padding-top: 24px;
  border-top: 1px solid var(--scholarly-border);

  .stat-item {
    display: flex;
    align-items: center;
    gap: 10px;

    .stat-icon {
      font-size: 24px;
      color: var(--scholarly-gold);
    }

    .stat-value {
      font-size: 24px;
      font-weight: 600;
      color: var(--scholarly-ink);
    }

    .stat-label {
      font-size: 14px;
      color: var(--vp-c-text-3);
    }
  }
}
</style>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">{{ publication.title || '加载中...' }}</div>
      <div class="info" v-if="publication.id">
        <span v-if="publication.year || publication.publication_date">
          <iconpark-icon name="alarm-clock" /> {{ publication.year || getYearFromDate(publication.publication_date) }}
        </span>
        <span>
          <iconpark-icon name="tag-one" /> {{ getTypeName(publication.type) }}
        </span>
        <span v-if="publication.citation_count">
          <iconpark-icon name="like" /> {{ publication.citation_count }} 引用
        </span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 (不显示右侧目录) -->
  <Frame :modules="['none']">
    <div class="publication-content" v-loading="loading">
      <!-- 返回按钮 -->
      <div class="back-row">
        <el-button @click="goBack" type="primary" plain>
          <el-icon><ArrowLeft /></el-icon>
          返回列表
        </el-button>
      </div>

      <!-- 论文标签 -->
      <div class="paper-tags">
        <el-tag :type="getTypeColor(publication.type)" size="large">
          {{ getTypeName(publication.type) }}
        </el-tag>
        <el-tag v-if="publication.citation_count && publication.citation_count > 50" type="warning" size="large">
          高引论文
        </el-tag>
      </div>

      <!-- 期刊/会议信息 -->
      <div class="venue-info" v-if="publication.venue">
        <el-icon><Document /></el-icon>
        <span>{{ publication.venue }}</span>
      </div>

      <!-- 认领操作 -->
      <div class="claim-section" v-if="currentUserId">
        <el-button
          v-if="!hasClaimed"
          type="primary"
          @click="openClaimDialog"
        >
          认领此论文
        </el-button>
        <el-button
          v-else
          type="danger"
          plain
          @click="handleCancelClaim"
        >
          取消认领
        </el-button>
      </div>

      <!-- 认领用户列表 -->
<!--      <div class="claims-list" v-if="claims.length > 0">-->
<!--        <h3><iconpark-icon name="peoples" /> 论文作者</h3>-->
<!--        <div class="claims-grid">-->
<!--          <div-->
<!--            v-for="claim in claims"-->
<!--            :key="claim.id"-->
<!--            class="claim-item"-->
<!--          >-->
<!--            <el-avatar :src="claim.userAvatar" :size="40">-->
<!--              {{ claim.userName?.charAt(0) || 'None' }}-->
<!--            </el-avatar>-->
<!--            <div class="claim-info">-->
<!--              <span class="claim-name">{{ claim.userName }}</span>-->
<!--              <div class="claim-badges">-->
<!--                <el-tag v-if="claim.authorOrder" type="info" size="small">-->
<!--                  第 {{ claim.authorOrder }} 作者-->
<!--                </el-tag>-->
<!--                <el-tag v-if="claim.isCorresponding" type="success" size="small">-->
<!--                  通讯作者-->
<!--                </el-tag>-->
<!--              </div>-->
<!--            </div>-->
<!--          </div>-->
<!--        </div>-->
<!--      </div>-->

      <!-- 作者列表 -->
      <div class="authors-section" v-if="authorsList.length > 0">
        <h3><iconpark-icon name="user" /> 作者</h3>
        <div class="authors-list">
          <div
            v-for="(author, idx) in authorsList"
            :key="idx"
            class="author-item"
            :class="{ 'first-author': idx === 0, 'corresponding-author': isCorrespondingAuthor(author, idx) }"
          >
            <span class="author-name">{{ getAuthorDisplayName(author) }}</span>
            <span v-if="idx === 0" class="author-badge first">第一作者</span>
            <span v-if="isCorrespondingAuthor(author, idx)" class="author-badge corresponding">通讯作者</span>
            <span v-if="author.isLabMember" class="author-badge lab">实验室成员</span>
          </div>
        </div>
      </div>

      <!-- 摘要 -->
      <div class="abstract-section" v-if="publication.abstractContent">
        <h3><iconpark-icon name="align-text-left-one" /> 摘要</h3>
        <p class="abstract">{{ publication.abstractContent }}</p>
      </div>

      <!-- 关键词 -->
      <div class="keywords-section" v-if="keywordsList.length > 0">
        <h3><iconpark-icon name="tag" /> 关键词</h3>
        <div class="keywords-list">
          <el-tag v-for="(keyword, idx) in keywordsList" :key="idx">
            {{ keyword }}
          </el-tag>
        </div>
      </div>

      <!-- 相关链接 -->
      <div class="links-section">
        <h3><iconpark-icon name="link" /> 相关链接</h3>
        <div class="links-grid">
          <a
            v-if="publication.pdf_url"
            :href="publication.pdf_url"
            target="_blank"
            class="link-item"
          >
            <iconpark-icon name="file-pdf" />
            <span>PDF 下载</span>
          </a>
          <a
            v-if="publication.code_url"
            :href="publication.code_url"
            target="_blank"
            class="link-item"
          >
            <iconpark-icon name="code" />
            <span>代码仓库</span>
          </a>
          <a
            v-if="publication.dataset_url"
            :href="publication.dataset_url"
            target="_blank"
            class="link-item"
          >
            <iconpark-icon name="data" />
            <span>数据集</span>
          </a>
          <a
            v-if="publication.project_url"
            :href="publication.project_url"
            target="_blank"
            class="link-item"
          >
            <iconpark-icon name="home" />
            <span>项目主页</span>
          </a>
          <a
            v-if="publication.doi"
            :href="`https://doi.org/${publication.doi}`"
            target="_blank"
            class="link-item doi"
          >
            <iconpark-icon name="link-cloud" />
            <span>DOI: {{ publication.doi }}</span>
          </a>
        </div>
      </div>

      <!-- 引用统计 -->
      <div class="stats-section" v-if="publication.citation_count">
        <div class="stat-item">
          <iconpark-icon name="chart-histogram" />
          <div class="stat-content">
            <span class="stat-value">{{ publication.citation_count }}</span>
            <span class="stat-label">引用次数</span>
          </div>
        </div>
      </div>
    </div>
  </Frame>

  <!-- 认领对话框 -->
  <el-dialog v-model="claimDialogVisible" title="认领论文" width="500px">
    <el-form :model="claimForm" label-width="100px">
      <el-form-item label="作者顺序">
        <el-input-number
          v-model="claimForm.authorOrder"
          :min="1"
          :max="authorsList.length || 10"
        />
        <span class="form-tip">（您在作者列表中的位置）</span>
      </el-form-item>

      <el-form-item label="通讯作者">
        <el-switch v-model="claimForm.isCorresponding" />
        <span class="form-tip">（是否为通讯作者）</span>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="claimDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleClaim" :loading="claimLoading">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { publicationAPI } from '@/api/Publication'
import { useUserStore } from '@/stores/User'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Publication, PublicationClaim, ClaimPublicationData } from '@/types/Publication'
import { ArrowLeft, Document, Plus } from '@element-plus/icons-vue'

interface Author {
  name?: string
  isLabMember?: boolean
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 根据论文 ID 获取稳定的 Hero 背景图
const getPublicationHero = (pubId: number): string => {
  return `https://picsum.photos/seed/pub${pubId}/1600/400`
}

// Hero 背景图（动态）
const heroImage = computed(() => getPublicationHero(Number(route.params.id)))

// State
const publication = ref<Publication>({} as Publication)
const loading = ref(false)
const hasClaimed = ref(false)
const claims = ref<PublicationClaim[]>([])
const claimDialogVisible = ref(false)
const claimLoading = ref(false)
const claimForm = ref<ClaimPublicationData>({
  authorOrder: 1,
  isCorresponding: false
})

// Computed
const currentUserId = computed(() => userStore.userInfo?.id)

const authorsList = computed((): Author[] => {
  if (!publication.value.authors) return []

  try {
    const parsed = JSON.parse(publication.value.authors)
    if (Array.isArray(parsed)) {
      return parsed.map((a: Author | string) =>
        typeof a === 'string' ? { name: a, isLabMember: false } : a
      )
    }
  } catch {
    // If parsing fails, split by comma
    return publication.value.authors
      .split(/[,，]/)
      .map(name => ({ name: name.trim(), isLabMember: false }))
      .filter(a => a.name)
  }

  return []
})

const keywordsList = computed((): string[] => {
  if (!publication.value.keywords) return []
  if (typeof publication.value.keywords === 'string') {
    return publication.value.keywords.split(/[,，]/).map(k => k.trim()).filter(k => k)
  }
  return []
})

// Methods
onMounted(async () => {
  await fetchPublication()
  await checkClaimStatus()
  await fetchClaims()
})

const fetchPublication = async () => {
  loading.value = true
  try {
    const id = Number(route.params.id)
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
    const id = Number(route.params.id)
    const res = await publicationAPI.checkClaimStatus(id, currentUserId.value)
    if (res.code === 200) {
      hasClaimed.value = res.data
    }
  } catch (error) {
    console.error('Failed to check claim status:', error)
  }
}

const fetchClaims = async () => {
  try {
    const id = Number(route.params.id)
    const res = await publicationAPI.getPublicationClaims(id)
    if (res.code === 200) {
      claims.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch claims:', error)
  }
}

const openClaimDialog = () => {
  claimForm.value = {
    authorOrder: 1,
    isCorresponding: false
  }
  claimDialogVisible.value = true
}

const handleClaim = async () => {
  if (!currentUserId.value) {
    ElMessage.warning('请先登录')
    return
  }

  claimLoading.value = true
  try {
    const id = Number(route.params.id)
    const res = await publicationAPI.claimPublication(id, {
      ...claimForm.value,
      userId: currentUserId.value
    })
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
  } finally {
    claimLoading.value = false
  }
}

const handleCancelClaim = async () => {
  if (!currentUserId.value) return

  try {
    await ElMessageBox.confirm('确定要取消认领吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const id = Number(route.params.id)
    const res = await publicationAPI.cancelClaim(id, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('已取消认领')
      hasClaimed.value = false
      await fetchClaims()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

const goBack = () => {
  router.push('/lab/publications')
}

const getYearFromDate = (dateStr?: string): string => {
  if (!dateStr) return ''
  return new Date(dateStr).getFullYear().toString()
}

const getTypeName = (type?: string): string => {
  const map: Record<string, string> = {
    journal: '期刊论文',
    conference: '会议论文',
    preprint: '预印本',
    other: '其他'
  }
  return map[type || ''] || type || '未知'
}

const getTypeColor = (type?: string): string => {
  const map: Record<string, string> = {
    journal: 'primary',
    conference: 'success',
    preprint: 'warning',
    other: 'info'
  }
  return map[type || ''] || 'info'
}

// 判断是否为通讯作者（通常用*标记或是最后一位作者）
const isCorrespondingAuthor = (author: Author, idx: number): boolean => {
  const name = author.name || (author as unknown as string)
  // 如果作者名以*结尾，表示是通讯作者
  if (typeof name === 'string' && name.endsWith('*')) return true
  // 或者最后一位作者通常是通讯作者（可选逻辑）
  // return idx === authorsList.value.length - 1
  return false
}

// 获取作者显示名称（去除*标记）
const getAuthorDisplayName = (author: Author): string => {
  const name = author.name || (author as unknown as string)
  if (typeof name === 'string') {
    return name.replace(/\*$/, '')
  }
  return String(name)
}
</script>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.3);

  .title {
    color: #fff;
    font-size: 32px;
    margin-bottom: 40px;
    text-align: center;
    max-width: 80%;
    line-height: 1.5;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 12px;
    font-weight: 400;

    span {
      display: inline-block;
      margin: 0 10px;
      color: #fff;

      iconpark-icon {
        padding: 3px;
        border-radius: 50%;
        color: #fff;
      }

      &:nth-child(1) iconpark-icon { background-color: #539dfd; }
      &:nth-child(2) iconpark-icon { background-color: #f5a630; }
      &:nth-child(3) iconpark-icon { background-color: #22c55e; }
    }
  }
}

// 主体内容
.publication-content {
  background: #fff;
  border-radius: $round;
  box-shadow: $boxShadow;
  padding: 30px;
}

// 返回按钮
.back-row {
  margin-bottom: 24px;
}

// 论文标签
.paper-tags {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;

  .el-tag {
    padding: 8px 16px;
    border-radius: 20px;
  }
}

// 期刊信息
.venue-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 20px;
  margin-bottom: 24px;
  background: #f8f9fa;
  border-radius: $round;
  border-left: 4px solid $color;
  color: $textColor;
  font-style: italic;
  font-size: 15px;
  transition: all $move;
}

// 认领操作
.claim-section {
  margin-bottom: 24px;
}

// 认领列表
.claims-list {
  margin-bottom: 30px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: $round;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 16px 0;
    transition: color $move;

    iconpark-icon {
      color: $color;
    }
  }

  .claims-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .claim-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 16px;
    background: #fff;
    border-radius: $round;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

    .el-avatar {
      background: linear-gradient(135deg, $color, #8b5cf6);
      color: #fff;
    }

    .claim-info {
      .claim-name {
        font-weight: 600;
        color: $textColor;
        display: block;
        margin-bottom: 4px;
        transition: color $move;
      }

      .claim-badges {
        display: flex;
        gap: 6px;
      }
    }
  }
}

// 作者列表
.authors-section {
  margin-bottom: 30px;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 16px 0;
    transition: color $move;

    iconpark-icon {
      color: $color;
    }
  }

  .authors-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .author-item {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 8px 16px;
      background: #f5f7fa;
      border: 1px solid $borderColor;
      border-radius: 20px;
      font-size: 14px;
      color: $textColor;
      transition: all $move;

      &:hover {
        border-color: $color;
        background: rgba(83, 157, 253, 0.05);
      }

      &.first-author {
        border-color: #f5a630;
        background: rgba(245, 166, 48, 0.08);

        .author-name {
          color: #b37a1a;
          font-weight: 600;
        }
      }

      &.corresponding-author {
        border-color: #22c55e;
        background: rgba(34, 197, 94, 0.08);
      }

      .author-name {
        color: $textColor;
      }

      .author-badge {
        font-size: 11px;
        padding: 2px 8px;
        border-radius: 10px;
        font-weight: 500;

        &.first {
          color: #fff;
          background: linear-gradient(135deg, #f5a630, #e89f27);
        }

        &.corresponding {
          color: #fff;
          background: linear-gradient(135deg, #22c55e, #16a34a);
        }

        &.lab {
          color: $color;
          background: rgba(83, 157, 253, 0.15);
        }
      }
    }
  }
}

// 摘要
.abstract-section {
  margin-bottom: 30px;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 16px 0;
    transition: color $move;

    iconpark-icon {
      color: $color;
    }
  }

  .abstract {
    font-size: 15px;
    line-height: 1.9;
    color: $textColor;
    text-align: justify;
    padding: 20px;
    background: #f8f9fa;
    border-radius: $round;
    border-left: 4px solid $color;
    margin: 0;
    transition: all $move;
  }
}

// 关键词
.keywords-section {
  margin-bottom: 30px;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 16px 0;
    transition: color $move;

    iconpark-icon {
      color: $color;
    }
  }

  .keywords-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .el-tag {
      border-radius: 20px;
      padding: 6px 16px;
    }
  }
}

// 相关链接
.links-section {
  margin-bottom: 30px;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 16px 0;
    transition: color $move;

    iconpark-icon {
      color: $color;
    }
  }

  .links-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;

    .link-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 20px;
      border: 1px solid $borderColor;
      border-radius: $round;
      text-decoration: none;
      color: $textColor;
      transition: all $move;
      font-size: 14px;
      background: #fff;

      iconpark-icon {
        font-size: 18px;
        color: $color;
      }

      &:hover {
        border-color: $color;
        color: $color;
        background: rgba(83, 157, 253, 0.05);
        transform: translateY(-2px);
      }

      &.doi {
        flex: 1;
        min-width: 200px;
      }
    }
  }
}

// 引用统计
.stats-section {
  display: flex;
  gap: 20px;
  padding-top: 24px;
  border-top: 1px dashed $borderColor;

  .stat-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px 24px;
    background: #f8f9fa;
    border-radius: $round;

    iconpark-icon {
      font-size: 28px;
      color: $color;
    }

    .stat-content {
      display: flex;
      flex-direction: column;
    }

    .stat-value {
      font-size: 24px;
      font-weight: 700;
      color: $textColor;
      transition: color $move;
    }

    .stat-label {
      font-size: 13px;
      color: #999;
    }
  }
}

// 表单提示
.form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: #999;
}

// 响应式
@media (max-width: 768px) {
  .publication-content {
    padding: 20px;
  }

  .banner-box .title {
    font-size: 24px;
    margin-bottom: 20px;
  }

  .claims-list .claims-grid .claim-item {
    width: 100%;
  }

  .authors-section .authors-list .author-item {
    padding: 6px 12px;
    font-size: 13px;

    .author-badge {
      font-size: 10px;
      padding: 2px 6px;
    }
  }

  .links-section .links-grid {
    flex-direction: column;

    .link-item {
      width: 100%;
    }
  }
}
</style>

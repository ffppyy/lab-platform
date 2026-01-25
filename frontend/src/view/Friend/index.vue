<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Link, Search, Position, Plus, Delete, Edit } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { resourceLinkAPI, type ResourceLink, type ResourceLinkCategory } from '@/api/ResourceLink'
import { randomImage } from '@/utils/RandomImage'
import { useUserStore } from '@/stores/User'

const userStore = useUserStore()

// 数据状态
const links = ref<ResourceLink[]>([])
const categories = ref<ResourceLinkCategory[]>([])
const myLinks = ref<ResourceLink[]>([])
const loading = ref(true)
const searchKeyword = ref('')
const activeCategory = ref('all')

// 提交对话框
const submitDialogVisible = ref(false)
const submitLoading = ref(false)
const submitForm = ref<Partial<ResourceLink>>({
  title: '',
  description: '',
  url: '',
  icon: '',
  categoryId: undefined
})

// 我的链接对话框
const myLinksDialogVisible = ref(false)
const myLinksLoading = ref(false)

// 过滤后的链接
const filteredLinks = computed(() => {
  let result = links.value

  if (activeCategory.value !== 'all') {
    const categoryId = parseInt(activeCategory.value)
    result = result.filter(link => link.categoryId === categoryId)
  }

  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(link =>
      link.title.toLowerCase().includes(keyword) ||
      link.description?.toLowerCase().includes(keyword)
    )
  }

  return result
})

// 按分类分组的链接
const groupedLinks = computed(() => {
  const groups: { category: ResourceLinkCategory, links: ResourceLink[] }[] = []

  categories.value.forEach(cat => {
    const catLinks = links.value.filter(link => link.categoryId === cat.id)
    if (catLinks.length > 0) {
      groups.push({ category: cat, links: catLinks })
    }
  })

  return groups
})

// 统计数据
const totalLinks = computed(() => links.value.length)
const totalCategories = computed(() => categories.value.length)

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const res = await resourceLinkAPI.getAllLinks()
    if (res.code === 200 && res.data) {
      links.value = res.data.links || []
      categories.value = res.data.categories || []
    }
  } catch (error) {
    console.error('加载数据失败:', error)
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

// 加载我的链接
const loadMyLinks = async () => {
  myLinksLoading.value = true
  try {
    const res = await resourceLinkAPI.getMyLinks()
    if (res.code === 200) {
      myLinks.value = res.data || []
    }
  } catch (error) {
    console.error('加载我的链接失败:', error)
  } finally {
    myLinksLoading.value = false
  }
}

// 打开链接
const openLink = async (link: ResourceLink) => {
  // 记录点击
  if (link.id) {
    resourceLinkAPI.recordClick(link.id).catch(() => {})
  }
  window.open(link.url, '_blank', 'noopener,noreferrer')
}

// 提交链接
const handleSubmit = async () => {
  if (!submitForm.value.title?.trim()) {
    ElMessage.warning('请输入链接标题')
    return
  }
  if (!submitForm.value.url?.trim()) {
    ElMessage.warning('请输入链接地址')
    return
  }
  if (!submitForm.value.categoryId) {
    ElMessage.warning('请选择分类')
    return
  }

  submitLoading.value = true
  try {
    const res = await resourceLinkAPI.submitLink(submitForm.value)
    if (res.code === 200) {
      ElMessage.success('提交成功，等待管理员审核')
      submitDialogVisible.value = false
      resetSubmitForm()
    } else {
      ElMessage.error(res.msg || '提交失败')
    }
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage.error('提交失败')
  } finally {
    submitLoading.value = false
  }
}

// 重置表单
const resetSubmitForm = () => {
  submitForm.value = {
    title: '',
    description: '',
    url: '',
    icon: '',
    categoryId: undefined
  }
}

// 打开提交对话框
const openSubmitDialog = () => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }
  submitDialogVisible.value = true
}

// 打开我的链接
const openMyLinks = async () => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }
  myLinksDialogVisible.value = true
  await loadMyLinks()
}

// 删除我的链接
const handleDeleteMyLink = async (link: ResourceLink) => {
  try {
    await ElMessageBox.confirm('确定要删除这个链接吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await resourceLinkAPI.deleteLink(link.id!)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadMyLinks()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 获取状态文本
const getStatusText = (status: number | undefined) => {
  switch (status) {
    case 0: return '待审核'
    case 1: return '已通过'
    case 2: return '已拒绝'
    default: return '未知'
  }
}

// 获取状态类型
const getStatusType = (status: number | undefined) => {
  switch (status) {
    case 0: return 'warning'
    case 1: return 'success'
    case 2: return 'danger'
    default: return 'info'
  }
}

// 处理图片加载失败
const handleImageError = (e: Event) => {
  const target = e.target as HTMLImageElement
  target.src = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Crect fill="%23539dfd" width="100" height="100" rx="20"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white"%3E🔗%3C/text%3E%3C/svg%3E'
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <div class="friend-page">
    <!-- Hero Banner -->
    <Swiper :src="randomImage()" :Ripple="true">
      <div class="banner-box">
        <div class="title">资源导航</div>
        <p class="subtitle">常用工具、学术网站与友情链接</p>
        <div class="banner-stats">
          <span><el-icon><Link /></el-icon> {{ totalLinks }} 个链接</span>
          <span><el-icon><Position /></el-icon> {{ totalCategories }} 个分类</span>
        </div>
      </div>
    </Swiper>

    <!-- 主内容区 -->
    <div class="main-content">
      <!-- 操作区域 -->
      <div class="action-bar">
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索资源..."
            :prefix-icon="Search"
            size="large"
            clearable
          />
        </div>

        <div class="action-btns">
          <el-button type="primary" @click="openSubmitDialog">
            提交资源
          </el-button>
          <el-button :icon="Edit" @click="openMyLinks" v-if="userStore.isLoggedIn()">
            我的提交
          </el-button>
        </div>
      </div>

      <!-- 分类筛选 -->
      <div class="category-tabs">
        <div
          class="tab-item"
          :class="{ active: activeCategory === 'all' }"
          @click="activeCategory = 'all'"
        >
          <span class="tab-icon">🌐</span>
          <span class="tab-name">全部</span>
        </div>
        <div
          v-for="cat in categories"
          :key="cat.id"
          class="tab-item"
          :class="{ active: activeCategory === String(cat.id) }"
          @click="activeCategory = String(cat.id)"
        >
          <span class="tab-icon">{{ cat.icon }}</span>
          <span class="tab-name">{{ cat.name }}</span>
          <span class="tab-count" v-if="cat.linkCount">{{ cat.linkCount }}</span>
        </div>
      </div>

      <!-- 加载状态 -->
      <div class="loading-wrapper" v-if="loading">
        <el-skeleton :rows="6" animated />
      </div>

      <!-- 搜索结果 / 筛选结果 -->
      <div class="resources-section" v-else-if="searchKeyword || activeCategory !== 'all'">
        <div class="section-header">
          <span class="section-badge">{{ searchKeyword ? 'Search Results' : categories.find(c => c.id === parseInt(activeCategory))?.icon }}</span>
          <h2 class="section-title">{{ searchKeyword ? '搜索结果' : categories.find(c => c.id === parseInt(activeCategory))?.name }}</h2>
        </div>

        <div class="resources-grid" v-if="filteredLinks.length > 0">
          <div
            v-for="(link, index) in filteredLinks"
            :key="link.id"
            class="resource-card"
            :style="{ animationDelay: `${index * 0.05}s` }"
            @click="openLink(link)"
          >
            <div class="card-icon">
              <img :src="link.icon" :alt="link.title" @error="handleImageError" />
            </div>
            <div class="card-content">
              <h3 class="card-title">{{ link.title }}</h3>
              <p class="card-desc">{{ link.description }}</p>
            </div>
            <div class="card-meta" v-if="link.isFeatured">
              <el-tag type="warning" size="small">精选</el-tag>
            </div>
            <div class="card-arrow">
              <el-icon><Link /></el-icon>
            </div>
            <div class="card-hover-bg"></div>
          </div>
        </div>

        <el-empty v-else description="没有找到相关资源" />
      </div>

      <!-- 分类展示 -->
      <template v-else>
        <div v-for="group in groupedLinks" :key="group.category.id" class="category-section">
          <div class="category-header">
            <div class="category-title-wrapper">
              <span class="category-icon" :style="{ background: group.category.color }">{{ group.category.icon }}</span>
              <h3 class="category-title">{{ group.category.name }}</h3>
            </div>
            <span class="category-count">{{ group.links.length }} 个链接</span>
          </div>

          <div class="category-grid">
            <div
              v-for="(link, index) in group.links"
              :key="link.id"
              class="resource-card"
              :style="{ animationDelay: `${index * 0.05}s` }"
              @click="openLink(link)"
            >
              <div class="card-icon">
                <img :src="link.icon" :alt="link.title" @error="handleImageError" />
              </div>
              <div class="card-content">
                <h3 class="card-title">{{ link.title }}</h3>
                <p class="card-desc">{{ link.description }}</p>
              </div>
              <div class="card-meta" v-if="link.isFeatured">
                <el-tag type="warning" size="small">精选</el-tag>
              </div>
              <div class="card-arrow">
                <el-icon><Link /></el-icon>
              </div>
              <div class="card-hover-bg"></div>
            </div>
          </div>
        </div>

        <el-empty v-if="groupedLinks.length === 0" description="暂无资源链接" />
      </template>

      <!-- 底部提示 -->
      <div class="bottom-tip">
        <p>💡 点击卡片即可访问对应网站 | 欢迎提交优质资源</p>
      </div>
    </div>

    <!-- 提交资源对话框 -->
    <el-dialog
      v-model="submitDialogVisible"
      title="提交新资源"
      width="500px"
    >
      <el-form :model="submitForm" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="submitForm.title" placeholder="请输入资源名称" maxlength="100" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="submitForm.description"
            type="textarea"
            :rows="2"
            placeholder="简短描述这个资源"
            maxlength="500"
          />
        </el-form-item>
        <el-form-item label="链接" required>
          <el-input v-model="submitForm.url" placeholder="https://example.com" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="submitForm.icon" placeholder="图标URL（可选，不填则显示默认图标）" />
        </el-form-item>
        <el-form-item label="分类" required>
          <el-select v-model="submitForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="`${cat.icon} ${cat.name}`"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">提交</el-button>
      </template>
    </el-dialog>

    <!-- 我的提交对话框 -->
    <el-dialog
      v-model="myLinksDialogVisible"
      title="我提交的资源"
      width="600px"
    >
      <div v-loading="myLinksLoading">
        <el-table :data="myLinks" v-if="myLinks.length > 0">
          <el-table-column prop="title" label="标题" min-width="120" />
          <el-table-column prop="categoryName" label="分类" width="100" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="getStatusType(row.status)" size="small">
                {{ getStatusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ row }">
              <el-button
                type="danger"
                size="small"
                :icon="Delete"
                circle
                @click.stop="handleDeleteMyLink(row)"
              />
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无提交记录" />
      </div>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.friend-page {
  min-height: 100vh;
  background: #f8fafc;
}

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  text-align: center;

  .title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin-bottom: 16px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
    letter-spacing: 6px;
  }

  .subtitle {
    color: rgba(255, 255, 255, 0.9);
    font-size: 18px;
    margin-bottom: 24px;
    letter-spacing: 2px;
  }

  .banner-stats {
    display: flex;
    gap: 30px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      color: #fff;
      font-size: 14px;
      padding: 8px 20px;
      background: rgba(255, 255, 255, 0.15);
      backdrop-filter: blur(10px);
      border-radius: 25px;
      border: 1px solid rgba(255, 255, 255, 0.2);

      .el-icon {
        font-size: 16px;
      }
    }
  }
}

// 主内容
.main-content {
  max-width: $w;
  margin: 0 auto;
  padding: 40px 20px 80px;
}

// 操作区域
.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 30px;
  flex-wrap: wrap;

  .search-box {
    flex: 1;
    max-width: 400px;

    :deep(.el-input__wrapper) {
      border-radius: 30px;
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
      padding: 4px 20px;
      border: 1px solid transparent;
      transition: all $move;

      &:hover, &.is-focus {
        border-color: $color;
        box-shadow: 0 4px 20px rgba(83, 157, 253, 0.15);
      }
    }
  }

  .action-btns {
    display: flex;
    gap: 10px;
  }
}

// 分类标签
.category-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 40px;

  .tab-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 20px;
    background: #fff;
    border: 1px solid $borderColor;
    border-radius: 25px;
    cursor: pointer;
    transition: all $move;

    .tab-icon {
      font-size: 18px;
    }

    .tab-name {
      font-size: 14px;
      font-weight: 500;
      color: #666;
    }

    .tab-count {
      font-size: 12px;
      color: #999;
      background: #f0f0f0;
      padding: 2px 8px;
      border-radius: 10px;
    }

    &:hover {
      border-color: $color;
      background: rgba(83, 157, 253, 0.05);

      .tab-name {
        color: $color;
      }
    }

    &.active {
      background: $color;
      border-color: $color;

      .tab-name {
        color: #fff;
      }

      .tab-count {
        background: rgba(255, 255, 255, 0.2);
        color: #fff;
      }
    }
  }
}

// 加载状态
.loading-wrapper {
  padding: 40px;
  background: #fff;
  border-radius: 16px;
}

// 通用样式
.section-badge {
  display: inline-block;
  padding: 6px 16px;
  background: rgba(83, 157, 253, 0.1);
  color: $color;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1px;
  text-transform: uppercase;
  border-radius: 20px;
  margin-bottom: 12px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: $textColor;
  margin: 0;
  letter-spacing: 2px;
  transition: color $move;
}

.section-header {
  text-align: center;
  margin-bottom: 40px;
}

// 资源网格
.resources-section {
  margin-bottom: 60px;
}

.resources-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.resource-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeInUp 0.5s ease-out both;
  overflow: hidden;

  &:hover {
    transform: translateY(-4px);
    border-color: $color;
    box-shadow: 0 12px 30px rgba(83, 157, 253, 0.15);

    .card-hover-bg {
      opacity: 1;
    }

    .card-arrow {
      opacity: 1;
      transform: translateX(0);
    }

    .card-icon img {
      transform: scale(1.1);
    }

    .card-title {
      color: $color;
    }
  }

  .card-hover-bg {
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, rgba(83, 157, 253, 0.03) 0%, rgba(83, 157, 253, 0.01) 100%);
    opacity: 0;
    transition: opacity 0.4s ease;
    pointer-events: none;
  }

  .card-icon {
    width: 48px;
    height: 48px;
    flex-shrink: 0;
    border-radius: 12px;
    overflow: hidden;
    background: #f5f5f5;
    display: flex;
    align-items: center;
    justify-content: center;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      transition: transform 0.4s ease;
    }
  }

  .card-content {
    flex: 1;
    min-width: 0;
    position: relative;
    z-index: 1;

    .card-title {
      font-size: 16px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 4px;
      transition: color $move;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .card-desc {
      font-size: 13px;
      color: #999;
      margin: 0;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  .card-meta {
    position: relative;
    z-index: 1;
  }

  .card-arrow {
    position: relative;
    z-index: 1;
    width: 32px;
    height: 32px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(83, 157, 253, 0.1);
    border-radius: 8px;
    color: $color;
    font-size: 16px;
    opacity: 0;
    transform: translateX(-10px);
    transition: all 0.4s ease;
  }
}

// 分类区域
.category-section {
  margin-bottom: 50px;
}

.category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid $borderColor;

  .category-title-wrapper {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .category-icon {
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 12px;
    font-size: 20px;
  }

  .category-title {
    font-size: 20px;
    font-weight: 600;
    color: $textColor;
    margin: 0;
    transition: color $move;
  }

  .category-count {
    font-size: 13px;
    color: #999;
    padding: 4px 12px;
    background: #f5f5f5;
    border-radius: 15px;
  }
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

// 底部提示
.bottom-tip {
  text-align: center;
  margin-top: 60px;
  padding-top: 40px;
  border-top: 1px dashed $borderColor;

  p {
    font-size: 14px;
    color: #999;
    margin: 0;
  }
}

// 动画
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 响应式
@media (max-width: 768px) {
  .banner-box {
    .title {
      font-size: 28px;
      letter-spacing: 4px;
    }

    .subtitle {
      font-size: 14px;
    }

    .banner-stats {
      flex-direction: column;
      gap: 12px;
    }
  }

  .action-bar {
    flex-direction: column;
    align-items: stretch;

    .search-box {
      max-width: none;
    }

    .action-btns {
      justify-content: center;
    }
  }

  .category-tabs {
    justify-content: center;

    .tab-item {
      padding: 8px 14px;

      .tab-name {
        font-size: 13px;
      }
    }
  }

  .resources-grid,
  .category-grid {
    grid-template-columns: 1fr;
  }
}

// 暗色模式
:global(.dark) {
  .friend-page {
    background: #0f172a;
  }

  .action-bar .search-box {
    :deep(.el-input__wrapper) {
      background: rgba(255, 255, 255, 0.05);
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.2);
    }
  }

  .category-tabs .tab-item {
    background: rgba(255, 255, 255, 0.05);
    border-color: rgba(255, 255, 255, 0.1);

    .tab-name {
      color: #ccc;
    }

    .tab-count {
      background: rgba(255, 255, 255, 0.1);
      color: #aaa;
    }

    &.active {
      background: $color;
    }
  }

  .loading-wrapper {
    background: rgba(255, 255, 255, 0.03);
  }

  .resource-card {
    background: rgba(255, 255, 255, 0.03);
    border-color: rgba(255, 255, 255, 0.08);

    &:hover {
      border-color: $color;
      background: rgba(255, 255, 255, 0.05);
    }
  }

  .category-header {
    border-bottom-color: rgba(255, 255, 255, 0.1);

    .category-count {
      background: rgba(255, 255, 255, 0.08);
      color: #aaa;
    }
  }

  .bottom-tip {
    border-top-color: rgba(255, 255, 255, 0.1);
  }
}
</style>

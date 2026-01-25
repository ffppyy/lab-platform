<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Folder, Document, CircleCheck } from '@element-plus/icons-vue'
import moment from 'moment'
import { documentAPI } from '@/api/Document'
import type { GroupedCategory, GroupedDocumentItem } from '@/types/Document'

const router = useRouter()

// 知识库专用 Hero 背景图（图书馆/书籍主题）
const heroImage = 'https://images.unsplash.com/photo-1481627834876-b7833e8f5570?w=1600&q=80'

// 获取文档封面图片
// 优先使用文档内容中的第一张图片，否则使用默认图片
const getDocCover = (doc: GroupedDocumentItem): string => {
  if (doc.coverImage) {
    return doc.coverImage
  }
  // 使用 picsum 的 seed 功能作为默认图片，确保同一文档每次获取相同图片
  return `https://picsum.photos/seed/doc${doc.id}/600/400`
}

// 加载状态
const loading = ref(false)

// 分组文档数据
const groupedCategories = ref<GroupedCategory[]>([])

// 当前选中的分类ID（null表示全部）
const selectedCategoryId = ref<number | null>(null)

// 阅读统计
const readStats = ref({
  readCount: 0,
  totalCount: 0,
  readRate: 0
})

// 获取分组文档
const fetchGroupedDocuments = async () => {
  loading.value = true
  try {
    const res = await documentAPI.getDocumentsGrouped(6)
    if (res.code === 200 && res.data) {
      groupedCategories.value = res.data
    }
  } catch (error) {
    console.error('获取文档失败:', error)
    ElMessage.error('获取文档列表失败')
  } finally {
    loading.value = false
  }
}

// 获取阅读统计
const fetchReadStats = async () => {
  try {
    const res = await documentAPI.getReadStats()
    if (res.code === 200 && res.data) {
      readStats.value = res.data
    }
  } catch (error) {
    console.error('获取阅读统计失败:', error)
  }
}

// 跳转到详情页
const goToDetail = (id: number) => {
  router.push(`/lab/docs/${id}`)
}

// 查看分类下的所有文档
const viewCategory = (categoryId: number) => {
  router.push(`/lab/docs?categoryId=${categoryId}`)
}

// 选择分类标签
const selectCategory = (categoryId: number | null) => {
  selectedCategoryId.value = categoryId
}

// 获取分类标签颜色
const getTagColor = (index: number) => {
  const colors = [
    { color: '#0d6efd', bg: 'rgba(13, 110, 253, 0.1)' },   // 蓝色
    { color: '#6610f2', bg: 'rgba(102, 16, 242, 0.1)' },   // 紫色
    { color: '#20c997', bg: 'rgba(32, 201, 151, 0.1)' },   // 青色
    { color: '#dc3545', bg: 'rgba(220, 53, 69, 0.1)' },    // 红色
    { color: '#fd7e14', bg: 'rgba(253, 126, 20, 0.1)' },   // 橙色
    { color: '#198754', bg: 'rgba(25, 135, 84, 0.1)' },    // 绿色
    { color: '#0dcaf0', bg: 'rgba(13, 202, 240, 0.1)' },   // 青蓝
    { color: '#d63384', bg: 'rgba(214, 51, 132, 0.1)' }    // 粉色
  ]
  return colors[index % colors.length]
}

// 计算所有文档数量
const totalDocs = computed(() => {
  return groupedCategories.value.reduce((sum, cat) => sum + cat.documentCount, 0)
})

// 筛选后的分类列表
const filteredCategories = computed(() => {
  if (selectedCategoryId.value === null) {
    return groupedCategories.value
  }
  return groupedCategories.value.filter(cat => cat.id === selectedCategoryId.value)
})

// 跳转到新建文档页面
const createDocument = () => {
  router.push('/lab/docs/create')
}

// 初始化
onMounted(() => {
  fetchGroupedDocuments()
  fetchReadStats()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">知识库</div>
      <div class="info">
        <span><el-icon><Folder /></el-icon> {{ groupedCategories.length }} 个分类</span>
        <span><el-icon><Document /></el-icon> {{ totalDocs }} 篇文档</span>
        <span><el-icon><CircleCheck /></el-icon> 已读 {{ readStats.readCount }}/{{ readStats.totalCount }}</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="docs-main">
    <!-- 分类标签筛选 -->
    <div class="category-tags" v-if="groupedCategories.length > 0">
      <div class="tags-header">
        <div class="tags-title">
          <iconpark-icon name="tag-one" />
          <span>分类筛选</span>
        </div>
        <el-button type="primary" @click="createDocument" class="create-btn">
          新建文档
        </el-button>
      </div>
      <div class="tags-wrapper">
        <span
          class="tag-item all"
          :class="{ active: selectedCategoryId === null }"
          @click="selectCategory(null)"
        >
          全部
          <span class="tag-count">{{ totalDocs }}</span>
        </span>
        <span
          v-for="(cat, index) in groupedCategories"
          :key="cat.id"
          class="tag-item"
          :class="{ active: selectedCategoryId === cat.id }"
          :style="{
            '--tag-color': getTagColor(index).color,
            '--tag-bg': getTagColor(index).bg
          }"
          @click="selectCategory(cat.id)"
        >
          {{ cat.name }}
          <span class="tag-count">{{ cat.documentCount }}</span>
        </span>
      </div>
    </div>

    <!-- 分类文档列表 -->
    <div class="category-list" v-loading="loading">
      <template v-if="filteredCategories.length > 0">
        <div
          v-for="category in filteredCategories"
          :key="category.id"
          class="category-section"
        >
          <!-- 分类标题 -->
          <div class="category-header">
            <h2>{{ category.name }}</h2>
            <span class="count">{{ category.documentCount }} 篇文档</span>
            <a class="more" @click="viewCategory(category.id)">
              查看全部 <iconpark-icon name="right" />
            </a>
          </div>

          <!-- 文档列表 - 经典风格 -->
          <div class="classics">
            <div
              class="item"
              v-for="(doc, index) in category.documents"
              :key="doc.id"
              @click="goToDetail(doc.id)"
            >
              <!-- 封面（左侧） -->
              <div
                class="cover"
                :style="{ backgroundImage: `url(${getDocCover(doc)})` }"
                v-if="index % 2 === 0"
              ></div>

              <!-- 文档信息 -->
              <div class="info">
                <div class="content-box">
                  <!-- 标题 -->
                  <h3>
                    <span class="status-tag read" v-if="doc.isRead">已读</span>
                    <span class="status-tag unread" v-else>未读</span>
                    <span class="status-tag top" v-if="doc.isTop">置顶</span>
                    {{ doc.title }}
                  </h3>

                  <!-- 作者信息 -->
                  <p class="author">
                    <img :src="doc.authorAvatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${doc.authorName}`" />
                    {{ doc.authorName }}
                  </p>

                  <!-- 统计信息 -->
                  <div class="fun" :style="{ textAlign: index % 2 === 0 ? 'end' : 'start' }">
                    <span :style="{ paddingLeft: index % 2 !== 0 ? '0' : '30px' }">
                      <iconpark-icon name="alarm-clock" /> {{ moment(doc.createdAt).format('YYYY-MM-DD') }}
                    </span>
                    <span><iconpark-icon name="preview-open" /> {{ doc.viewCount }}</span>
                    <span><iconpark-icon name="like" /> {{ doc.likeCount }}</span>
                    <span><iconpark-icon name="comment" /> {{ doc.commentCount }}</span>
                  </div>
                </div>
              </div>

              <!-- 背景虚化 -->
              <div class="bg" :style="{ backgroundImage: `url(${getDocCover(doc)})` }"></div>

              <!-- 封面（右侧） -->
              <div
                class="cover right"
                :style="{ backgroundImage: `url(${getDocCover(doc)})` }"
                v-if="index % 2 !== 0"
              ></div>
            </div>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <Empty info="暂无文档" v-if="!loading && filteredCategories.length === 0" />
    </div>
  </div>

</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式 - 参考博客 Article/index.vue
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
.docs-main {
  width: 850px;
  margin: 0 auto;
  margin-bottom: 15px;
  padding: 20px 0;
}

// 分类标签筛选
.category-tags {
  margin-bottom: 30px;
  padding: 20px;
  background: #fff;
  border-radius: $round;
  box-shadow: $boxShadow;

  .tags-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 15px;
    padding-bottom: 15px;
    border-bottom: 1px dashed $borderColor;

    .tags-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 600;
      color: $textColor;

      iconpark-icon {
        color: $color;
        font-size: 18px;
      }
    }

    .create-btn {
      display: flex;
      align-items: center;
      gap: 6px;

      iconpark-icon {
        font-size: 16px;
        color: #fff;
      }
    }
  }

  .tags-wrapper {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }

  .tag-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 6px 14px;
    font-size: 13px;
    border-radius: 20px;
    cursor: pointer;
    transition: all $move;
    color: var(--tag-color, #666);
    background: var(--tag-bg, #f5f5f5);

    .tag-count {
      font-size: 11px;
      padding: 1px 6px;
      background: rgba(0, 0, 0, 0.08);
      border-radius: 10px;
      color: inherit;
      opacity: 0.8;
    }

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    }

    &.all {
      color: #666;
      background: #f5f5f5;

      &.active {
        color: #fff;
        background: $color;
      }
    }

    &.active {
      color: #fff !important;
      background: var(--tag-color, $color) !important;

      .tag-count {
        background: rgba(255, 255, 255, 0.3);
      }
    }
  }
}

// 分类区块
.category-section {
  margin-bottom: 50px;
}

.category-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px dashed $borderColor;

  h2 {
    font-size: 22px;
    font-weight: 600;
    color: $textColor;
    margin: 0;
    transition: color $move;
  }

  .count {
    margin-left: 15px;
    font-size: 13px;
    color: #999;
    padding: 2px 10px;
    background: #f5f5f5;
    border-radius: 10px;
  }

  .more {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 13px;
    color: $color;
    cursor: pointer;
    transition: all $move;

    &:hover {
      color: darken(#539dfd, 10%);
      iconpark-icon {
        transform: translateX(3px);
      }
    }

    iconpark-icon {
      transition: transform $move;
    }
  }
}

// 经典文章列表风格 - 完全复用 Classics.vue 样式
.classics {
  // 文档项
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

    // 文档信息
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

      // 标题
      h3 {
        position: relative;
        width: 100%;
        padding-top: 10px;
        padding-bottom: 10px;
        color: #fff;
        font-size: 22px;
        line-height: 1.4;

        // 防止超长文本溢出
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;

        // 状态标签
        .status-tag {
          display: inline-block;
          padding: 2px 8px;
          margin-right: 8px;
          font-size: 12px;
          font-weight: 500;
          border-radius: 10px;
          vertical-align: middle;

          &.read {
            background: rgba(34, 197, 94, 0.3);
            color: #22c55e;
          }

          &.unread {
            background: rgba(239, 68, 68, 0.3);
            color: #ef4444;
          }

          &.top {
            background: rgba(245, 158, 11, 0.3);
            color: #f59e0b;
          }
        }
      }

      // 作者信息
      .author {
        display: flex;
        align-items: center;
        gap: 8px;
        color: #dfdfdf;
        font-size: 14px;

        img {
          width: 24px;
          height: 24px;
          border-radius: 50%;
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
            background-color: #eb373a;
          }

          &:nth-child(3) iconpark-icon {
            background-color: #f5a630;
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

  .docs-main {
    width: 100%;
    padding: 20px 16px 80px;
  }

  .category-tags {
    padding: 15px;

    .tags-header {
      flex-direction: column;
      align-items: flex-start;
      gap: 12px;

      .create-btn {
        width: 100%;
      }
    }

    .tags-wrapper {
      gap: 8px;
    }

    .tag-item {
      padding: 5px 10px;
      font-size: 12px;
    }
  }

  .category-header {
    h2 {
      font-size: 18px;
    }

    .count {
      font-size: 11px;
    }

    .more {
      font-size: 12px;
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
        font-size: 18px;
        padding-top: 5px;
        padding-bottom: 8px;

        .status-tag {
          font-size: 10px;
          padding: 2px 6px;
        }
      }

      .author {
        font-size: 13px;

        img {
          width: 20px;
          height: 20px;
        }
      }

      .fun {
        text-align: start !important;
        padding-top: 10px;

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

  .docs-main {
    padding: 16px 12px 80px;
  }

  .category-tags {
    padding: 12px;
    border-radius: 12px;

    .tags-header {
      margin-bottom: 12px;
      padding-bottom: 12px;

      .tags-title {
        font-size: 14px;

        iconpark-icon {
          font-size: 16px;
        }
      }
    }

    .tag-item {
      padding: 4px 8px;
      font-size: 11px;

      .tag-count {
        font-size: 10px;
        padding: 1px 4px;
      }
    }
  }

  .category-section {
    margin-bottom: 30px;
  }

  .category-header {
    margin-bottom: 14px;
    padding-bottom: 10px;

    h2 {
      font-size: 16px;
    }

    .count {
      margin-left: 10px;
      padding: 2px 8px;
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
        font-size: 16px;

        .status-tag {
          margin-right: 5px;
        }
      }

      .fun span {
        padding-right: 12px;
        font-size: 10px;

        iconpark-icon {
          padding: 3px;
          font-size: 10px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .banner-box .title {
    font-size: 24px;
  }

  .docs-main {
    padding: 12px 10px 80px;
  }

  .category-header h2 {
    font-size: 15px;
  }

  .classics .item .info {
    padding: 10px 12px;

    h3 {
      font-size: 14px;
      line-height: 1.5;

      .status-tag {
        font-size: 9px;
        padding: 1px 5px;
        margin-right: 4px;
      }
    }

    .author {
      font-size: 12px;

      img {
        width: 18px;
        height: 18px;
      }
    }

    .fun {
      flex-wrap: wrap;
      gap: 6px;

      span {
        padding-right: 10px;
      }
    }
  }
}

</style>

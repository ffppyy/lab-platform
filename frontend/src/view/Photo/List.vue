<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { CircleCheck, Loading, Plus, Picture, ZoomIn, Upload, User, Reading, Iphone, ArrowLeft, ArrowRight, Close, Calendar } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { photoAPI, type Photo } from '@/api/Photo'
import QrcodeUpload from '@/components/QrcodeUpload/index.vue'
import type { MobileUploadImage } from '@/api/MobileUpload'

// Hero 背景图
const heroImage = 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=1600&q=80'

// 相册分类
const categories = [
  { id: 'all', name: '全部', icon: '📷' },
  { id: 'activity', name: '团建活动', icon: '🎉' },
  { id: 'seminar', name: '学术研讨', icon: '📚' },
  { id: 'graduation', name: '毕业季', icon: '🎓' },
  { id: 'daily', name: '日常瞬间', icon: '☀️' },
  { id: 'award', name: '荣誉时刻', icon: '🏆' },
]

const activeCategory = ref('all')
const loading = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')
const previewIndex = ref(0)
const uploadDialogVisible = ref(false)
const uploading = ref(false)
const showQrcodeUpload = ref(false)

// 分页
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)

// 照片数据
const photos = ref<Photo[]>([])

// 上传表单
const uploadForm = ref({
  title: '',
  description: '',
  category: 'daily',
  photoDate: ''
})
const uploadFile = ref<File | null>(null)
const compressing = ref(false)

// 图片压缩函数
const compressImage = (file: File, maxWidth = 1920, quality = 0.8): Promise<File> => {
  return new Promise((resolve, reject) => {
    // 如果文件小于500KB，不压缩
    if (file.size < 500 * 1024) {
      resolve(file)
      return
    }

    const reader = new FileReader()
    reader.onload = (e) => {
      const img = new Image()
      img.onload = () => {
        const canvas = document.createElement('canvas')
        let width = img.width
        let height = img.height

        // 按比例缩放
        if (width > maxWidth) {
          height = (height * maxWidth) / width
          width = maxWidth
        }

        canvas.width = width
        canvas.height = height

        const ctx = canvas.getContext('2d')
        ctx?.drawImage(img, 0, 0, width, height)

        canvas.toBlob(
          (blob) => {
            if (blob) {
              const compressedFile = new File([blob], file.name, {
                type: 'image/jpeg',
                lastModified: Date.now()
              })
              console.log(`压缩: ${(file.size / 1024).toFixed(0)}KB -> ${(compressedFile.size / 1024).toFixed(0)}KB`)
              resolve(compressedFile)
            } else {
              resolve(file)
            }
          },
          'image/jpeg',
          quality
        )
      }
      img.onerror = () => reject(new Error('图片加载失败'))
      img.src = e.target?.result as string
    }
    reader.onerror = () => reject(new Error('文件读取失败'))
    reader.readAsDataURL(file)
  })
}

// 统计信息
const stats = ref({
  total: 0,
  activities: 0,
  seminars: 0
})

// 筛选后的照片（用于预览导航）
const filteredPhotos = computed(() => photos.value)

// 获取照片列表
const fetchPhotos = async () => {
  loading.value = true
  try {
    const category = activeCategory.value === 'all' ? undefined : activeCategory.value
    const res = await photoAPI.getPhotos({
      category,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res.code === 200 && res.data) {
      photos.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('Failed to fetch photos:', error)
  } finally {
    loading.value = false
  }
}

// 获取统计信息
const fetchStats = async () => {
  try {
    const res = await photoAPI.getStats()
    if (res.code === 200 && res.data) {
      stats.value.total = res.data.total || 0
      const categoryStats = res.data.categoryStats || []
      stats.value.activities = categoryStats.find(c => c.category === 'activity')?.count || 0
      stats.value.seminars = categoryStats.find(c => c.category === 'seminar')?.count || 0
    }
  } catch (error) {
    console.error('Failed to fetch stats:', error)
  }
}

// 切换分类
const handleCategoryChange = (category: string) => {
  activeCategory.value = category
  pageNum.value = 1
  fetchPhotos()
}

// 预览图片
const handlePreview = (photo: Photo, index: number) => {
  previewUrl.value = photo.url
  previewIndex.value = index
  previewVisible.value = true
}

// 上一张/下一张
const prevPhoto = () => {
  if (previewIndex.value > 0) {
    previewIndex.value--
    previewUrl.value = filteredPhotos.value[previewIndex.value].url
  }
}

const nextPhoto = () => {
  if (previewIndex.value < filteredPhotos.value.length - 1) {
    previewIndex.value++
    previewUrl.value = filteredPhotos.value[previewIndex.value].url
  }
}

// 键盘导航
const handleKeydown = (e: KeyboardEvent) => {
  if (!previewVisible.value) return
  switch (e.key) {
    case 'Escape':
      previewVisible.value = false
      break
    case 'ArrowLeft':
      prevPhoto()
      break
    case 'ArrowRight':
      nextPhoto()
      break
  }
}

// 监听预览状态，添加/移除键盘事件
watch(previewVisible, (visible) => {
  if (visible) {
    document.addEventListener('keydown', handleKeydown)
    document.body.style.overflow = 'hidden'
  } else {
    document.removeEventListener('keydown', handleKeydown)
    document.body.style.overflow = ''
  }
})

// 处理文件选择（自动压缩）
const handleFileChange = async (file: any) => {
  const rawFile = file.raw as File

  // 检查文件类型
  if (!rawFile.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }

  // 压缩图片
  compressing.value = true
  try {
    const compressedFile = await compressImage(rawFile)
    uploadFile.value = compressedFile
    ElMessage.success(`图片已压缩: ${(compressedFile.size / 1024).toFixed(0)}KB`)
  } catch (error) {
    console.error('压缩失败:', error)
    uploadFile.value = rawFile
  } finally {
    compressing.value = false
  }
}

// 上传照片
const handleUpload = async () => {
  if (!uploadFile.value) {
    ElMessage.warning('请选择要上传的图片')
    return
  }
  if (!uploadForm.value.title) {
    ElMessage.warning('请输入照片标题')
    return
  }

  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', uploadFile.value)
    formData.append('title', uploadForm.value.title)
    formData.append('description', uploadForm.value.description)
    formData.append('category', uploadForm.value.category)
    if (uploadForm.value.photoDate) {
      formData.append('photoDate', uploadForm.value.photoDate)
    }

    const res = await photoAPI.uploadPhoto(formData)
    if (res.code === 200) {
      ElMessage.success('上传成功')
      uploadDialogVisible.value = false
      resetUploadForm()
      fetchPhotos()
      fetchStats()
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error: any) {
    ElMessage.error(error.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

// 重置上传表单
const resetUploadForm = () => {
  uploadForm.value = {
    title: '',
    description: '',
    category: 'daily',
    photoDate: ''
  }
  uploadFile.value = null
}

// 手机扫码上传成功回调
const handleQrcodeUploadSuccess = async (images: MobileUploadImage[]) => {
  if (images.length === 0) return

  // 取第一张图片，转换为 File 对象用于上传
  const firstImage = images[0]

  try {
    // 从 URL 获取图片并转换为 File
    const response = await fetch(firstImage.imageUrl)
    const blob = await response.blob()
    const file = new File([blob], firstImage.filename, { type: blob.type })

    uploadFile.value = file
    ElMessage.success('已选择手机上传的图片')

    // 如果有多张图片，提示用户
    if (images.length > 1) {
      ElMessage.info(`已选择第 1 张图片，其余 ${images.length - 1} 张请分次上传`)
    }
  } catch (error) {
    console.error('处理手机上传图片失败:', error)
    ElMessage.error('处理图片失败')
  }
}

// 格式化日期
const formatDate = (dateStr: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

onMounted(() => {
  fetchPhotos()
  fetchStats()
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">📸 实验室相册</div>
      <div class="info">
        <span><el-icon><Picture /></el-icon> {{ stats.total }} 张照片</span>
        <span><el-icon><User /></el-icon> {{ stats.activities }} 次活动</span>
        <span><el-icon><Reading /></el-icon> {{ stats.seminars }} 场研讨</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="photo-main">
    <!-- 分类筛选 -->
    <div class="category-filter">
      <div
        v-for="cat in categories"
        :key="cat.id"
        class="category-item"
        :class="{ active: activeCategory === cat.id }"
        @click="handleCategoryChange(cat.id)"
      >
        <span class="cat-icon">{{ cat.icon }}</span>
        <span class="cat-name">{{ cat.name }}</span>
      </div>

      <el-button type="primary" class="upload-btn" @click="uploadDialogVisible = true">
        上传照片
      </el-button>
    </div>

    <!-- 瀑布流相册 -->
    <div class="waterfall-gallery" v-loading="loading">
      <masonry :cols="{ default: 4, 1260: 3, 1020: 2, 530: 1 }" :gutter="16">
        <div
          v-for="(photo, index) in photos"
          :key="photo.id"
          class="photo-item"
          @click="handlePreview(photo, index)"
        >
          <div class="photo-cover">
            <img :src="photo.thumbnailUrl || photo.url" :alt="photo.title" loading="lazy" />
            <div class="photo-overlay">
              <el-icon class="zoom-icon"><ZoomIn /></el-icon>
            </div>
          </div>
          <div class="photo-info">
            <h4>{{ photo.title }}</h4>
            <p>{{ photo.description }}</p>
            <span class="photo-date">📅 {{ formatDate(photo.photoDate) }}</span>
          </div>
        </div>
      </masonry>

      <!-- 空状态 -->
      <Empty info="暂无照片" v-if="!loading && photos.length === 0" />

      <!-- 分页 -->
      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchPhotos"
        class="pagination"
      />
    </div>
  </div>

  <!-- 上传对话框 -->
  <el-dialog v-model="uploadDialogVisible" title="上传照片" width="500px" destroy-on-close>
    <el-form :model="uploadForm" label-width="80px">
      <el-form-item label="选择图片" required>
        <div class="upload-options">
          <el-upload
            class="upload-area"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleFileChange"
            accept="image/*"
          >
            <div class="upload-trigger" v-if="!uploadFile && !compressing">
              <el-icon class="upload-icon"><Upload /></el-icon>
              <span>点击选择图片</span>
            </div>
            <div class="upload-trigger" v-else-if="compressing">
              <el-icon class="upload-icon is-loading"><Loading /></el-icon>
              <span>压缩中...</span>
            </div>
            <div class="upload-preview" v-else>
              <span>{{ uploadFile.name }} ({{ (uploadFile.size / 1024).toFixed(0) }}KB)</span>
            </div>
          </el-upload>

          <div class="qrcode-upload-btn" @click="showQrcodeUpload = true">
            <el-icon><Iphone /></el-icon>
            <span>手机上传</span>
          </div>
        </div>
      </el-form-item>

      <el-form-item label="标题" required>
        <el-input v-model="uploadForm.title" placeholder="请输入照片标题" />
      </el-form-item>

      <el-form-item label="描述">
        <el-input v-model="uploadForm.description" type="textarea" :rows="2" placeholder="请输入照片描述" />
      </el-form-item>

      <el-form-item label="分类">
        <el-select v-model="uploadForm.category" style="width: 100%">
          <el-option
            v-for="cat in categories.filter(c => c.id !== 'all')"
            :key="cat.id"
            :label="cat.icon + ' ' + cat.name"
            :value="cat.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="拍摄日期">
        <el-date-picker
          v-model="uploadForm.photoDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
          value-format="YYYY-MM-DD"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="uploadDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="uploading" @click="handleUpload">上传</el-button>
    </template>
  </el-dialog>

  <!-- 全屏图片预览 -->
  <Teleport to="body">
    <Transition name="fade">
      <div class="lightbox" v-if="previewVisible" @click.self="previewVisible = false">
        <!-- 关闭按钮 -->
        <button class="lightbox-close" @click="previewVisible = false">
          <el-icon><Close /></el-icon>
        </button>

        <!-- 左箭头 -->
        <button
          class="lightbox-arrow lightbox-prev"
          :disabled="previewIndex === 0"
          @click="prevPhoto"
        >
          <el-icon><ArrowLeft /></el-icon>
        </button>

        <!-- 图片主体 -->
        <div class="lightbox-content">
          <img :src="previewUrl" class="lightbox-image" @click.stop />

          <!-- 图片信息 -->
          <div class="lightbox-info" v-if="filteredPhotos[previewIndex]">
            <h3>{{ filteredPhotos[previewIndex].title }}</h3>
            <p v-if="filteredPhotos[previewIndex].description">
              {{ filteredPhotos[previewIndex].description }}
            </p>
            <div class="lightbox-meta">
              <span class="date">
                <el-icon><Calendar /></el-icon>
                {{ formatDate(filteredPhotos[previewIndex].photoDate) }}
              </span>
              <span class="counter">{{ previewIndex + 1 }} / {{ filteredPhotos.length }}</span>
            </div>
          </div>
        </div>

        <!-- 右箭头 -->
        <button
          class="lightbox-arrow lightbox-next"
          :disabled="previewIndex === filteredPhotos.length - 1"
          @click="nextPhoto"
        >
          <el-icon><ArrowRight /></el-icon>
        </button>
      </div>
    </Transition>
  </Teleport>

  <!-- 二维码上传组件 -->
  <QrcodeUpload
    v-model="showQrcodeUpload"
    @success="handleQrcodeUploadSuccess"
  />
</template>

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
.photo-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 20px;
}

// 分类筛选
.category-filter {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 40px;
  padding: 20px;
  background: #fff;
  border-radius: 16px;
  box-shadow: $boxShadow;

  .category-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 20px;
    border-radius: 25px;
    background: #f5f7fa;
    cursor: pointer;
    transition: all $move;

    .cat-icon { font-size: 18px; }
    .cat-name { font-size: 14px; color: #666; font-weight: 500; }

    &:hover {
      background: #e8f4ff;
      transform: translateY(-2px);
    }

    &.active {
      background: linear-gradient(135deg, #539dfd 0%, #6366f1 100%);
      box-shadow: 0 4px 15px rgba(83, 157, 253, 0.4);
      .cat-name { color: #fff; }
    }
  }

  .upload-btn {
    margin-left: auto;
  }
}

// 瀑布流相册
.waterfall-gallery {
  min-height: 400px;
}

.photo-item {
  width: 100%;
  margin-bottom: 16px;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: $boxShadow;
  cursor: pointer;
  transition: all $move;

  &:hover {
    transform: translateY(-8px);
    box-shadow: 0 12px 30px rgba(83, 157, 253, 0.2);

    .photo-cover img { transform: scale(1.1); }
    .photo-overlay { opacity: 1; }
    .photo-info h4 { color: $color; }
  }

  .photo-cover {
    position: relative;
    overflow: hidden;

    img {
      width: 100%;
      height: auto;
      display: block;
      transition: transform 0.5s ease;
    }

    .photo-overlay {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      background: rgba(0, 0, 0, 0.4);
      display: flex;
      align-items: center;
      justify-content: center;
      opacity: 0;
      transition: opacity $move;

      .zoom-icon { font-size: 36px; color: #fff; }
    }
  }

  .photo-info {
    padding: 15px;

    h4 {
      font-size: 15px;
      font-weight: 600;
      color: $textColor;
      margin: 0 0 8px;
      transition: color $move;
      display: -webkit-box;
      -webkit-line-clamp: 1;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    p {
      font-size: 13px;
      color: #888;
      margin: 0 0 10px;
      line-height: 1.5;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .photo-date { font-size: 12px; color: #aaa; }
  }
}

// 分页
.pagination {
  margin-top: 40px;
  justify-content: center;
}

// 上传区域
.upload-options {
  display: flex;
  gap: 12px;
  width: 100%;

  // 覆盖 el-upload 默认宽度
  :deep(.el-upload) {
    width: 100%;
  }
}

.upload-area {
  flex: 1;
  min-width: 0;

  .upload-trigger, .upload-preview {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 120px;
    border: 2px dashed #ddd;
    border-radius: 8px;
    cursor: pointer;
    transition: all $move;

    &:hover { border-color: $color; }

    .upload-icon { font-size: 32px; color: #999; margin-bottom: 10px; }
    span { color: #999; font-size: 14px; }
  }

  .upload-preview { border-style: solid; border-color: $color; }
}

.qrcode-upload-btn {
  flex: 1;
  min-width: 0;
  height: 120px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 2px dashed #ddd;
  border-radius: 8px;
  cursor: pointer;
  transition: all $move;
  color: #999;

  .el-icon {
    font-size: 32px;
  }

  span {
    font-size: 14px;
  }

  &:hover {
    border-color: $color;
    color: $color;
    background: rgba($color, 0.05);
  }
}

// 全屏灯箱预览
.lightbox {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  background: rgba(0, 0, 0, 0.95);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 80px;

  @media (max-width: 768px) {
    padding: 50px 20px;
  }

  // 关闭按钮
  .lightbox-close {
    position: absolute;
    top: 20px;
    right: 20px;
    width: 44px;
    height: 44px;
    border: none;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.1);
    color: #fff;
    font-size: 20px;
    cursor: pointer;
    transition: all 0.3s;
    display: flex;
    align-items: center;
    justify-content: center;

    &:hover {
      background: rgba(255, 255, 255, 0.2);
      transform: rotate(90deg);
    }
  }

  // 箭头按钮
  .lightbox-arrow {
    position: absolute;
    top: 50%;
    transform: translateY(-50%);
    width: 50px;
    height: 50px;
    border: none;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.1);
    color: #fff;
    font-size: 24px;
    cursor: pointer;
    transition: all 0.3s;
    display: flex;
    align-items: center;
    justify-content: center;

    &:hover:not(:disabled) {
      background: rgba(255, 255, 255, 0.25);
      transform: translateY(-50%) scale(1.1);
    }

    &:disabled {
      opacity: 0.3;
      cursor: not-allowed;
    }

    &.lightbox-prev { left: 20px; }
    &.lightbox-next { right: 20px; }

    @media (max-width: 768px) {
      width: 40px;
      height: 40px;
      font-size: 18px;

      &.lightbox-prev { left: 10px; }
      &.lightbox-next { right: 10px; }
    }
  }

  // 内容区
  .lightbox-content {
    max-width: 100%;
    max-height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  // 图片
  .lightbox-image {
    max-width: 100%;
    max-height: calc(100vh - 200px);
    object-fit: contain;
    border-radius: 8px;
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
  }

  // 信息区
  .lightbox-info {
    margin-top: 20px;
    text-align: center;
    color: #fff;
    max-width: 600px;

    h3 {
      font-size: 20px;
      font-weight: 600;
      margin: 0 0 10px;
    }

    p {
      font-size: 14px;
      opacity: 0.8;
      margin: 0 0 12px;
      line-height: 1.6;
    }

    .lightbox-meta {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 20px;
      font-size: 13px;
      opacity: 0.6;

      .date {
        display: flex;
        align-items: center;
        gap: 6px;
      }

      .counter {
        background: rgba(255, 255, 255, 0.15);
        padding: 4px 12px;
        border-radius: 12px;
      }
    }
  }
}

// 过渡动画
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>

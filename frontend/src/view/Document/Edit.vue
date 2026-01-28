<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Upload } from '@element-plus/icons-vue'
import { documentAPI } from '@/api/Document'
import { fileAPI } from '@/api/File'
import type { DocumentCategory } from '@/types/Document'

// 单独导入编辑器组件
// @ts-ignore
import VMdEditor from '@kangc/v-md-editor'
import '@kangc/v-md-editor/lib/style/base-editor.css'
// @ts-ignore
import githubTheme from '@kangc/v-md-editor/lib/theme/github.js'
import '@kangc/v-md-editor/lib/theme/style/github.css'
import hljs from 'highlight.js'

// 配置编辑器
VMdEditor.use(githubTheme, {
  Hljs: hljs,
  codeHighlightExtensionMap: {
    vue: 'html',
  },
  extend(md: any) {
    // 修改图片渲染规则，添加 referrerpolicy 属性以支持外部图片
    const defaultRender = md.renderer.rules.image || function(tokens: any, idx: any, options: any, env: any, self: any) {
      return self.renderToken(tokens, idx, options);
    };

    md.renderer.rules.image = function(tokens: any, idx: any, options: any, env: any, self: any) {
      const token = tokens[idx];
      // 添加 referrerpolicy 属性避免 referrer 检查
      token.attrSet('referrerpolicy', 'no-referrer');
      // 添加懒加载
      token.attrSet('loading', 'lazy');
      return defaultRender(tokens, idx, options, env, self);
    };
  },
})

const route = useRoute()
const router = useRouter()

// 处理图片上传
const handleUploadImage = async (
  event: any,
  insertImage: (options: { url: string; desc: string }) => void,
  files: File[]
) => {
  for (const file of files) {
    try {
      ElMessage.info('正在上传图片...')
      const res = await fileAPI.uploadImage(file)
      if (res.code === 200 && res.data) {
        insertImage({
          url: res.data.url,
          desc: file.name.replace(/\.[^/.]+$/, '') // 移除文件扩展名作为描述
        })
        ElMessage.success('图片上传成功')
      } else {
        ElMessage.error(`上传失败: ${res.message || '未知错误'}`)
      }
    } catch (error) {
      console.error('图片上传失败:', error)
      ElMessage.error('图片上传失败')
    }
  }
}

// 编辑状态
const isEdit = computed(() => !!route.params.id)
const docId = computed(() => route.params.id ? Number(route.params.id) : null)

// 表单数据
const loading = ref(false)
const saving = ref(false)
const categories = ref<DocumentCategory[]>([])

// MD文件导入
const fileInputRef = ref<HTMLInputElement | null>(null)

const triggerFileInput = () => {
  fileInputRef.value?.click()
}

const handleFileImport = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  // 检查文件类型
  if (!file.name.endsWith('.md') && !file.name.endsWith('.markdown')) {
    ElMessage.warning('请选择 Markdown 文件（.md 或 .markdown）')
    target.value = ''
    return
  }

  // 检查文件大小（限制 5MB）
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('文件大小不能超过 5MB')
    target.value = ''
    return
  }

  try {
    const content = await file.text()

    // 如果已有内容，询问是否覆盖
    if (form.value.content.trim()) {
      try {
        await ElMessageBox.confirm(
          '当前编辑器中已有内容，导入将会覆盖现有内容，是否继续？',
          '导入确认',
          {
            confirmButtonText: '确定导入',
            cancelButtonText: '取消',
            type: 'warning'
          }
        )
      } catch {
        target.value = ''
        return
      }
    }

    // 尝试从内容中提取标题
    let title = ''
    let bodyContent = content

    // 匹配第一个 # 开头的标题
    const titleMatch = content.match(/^#\s+(.+)$/m)
    if (titleMatch) {
      title = titleMatch[1].trim()
      // 从内容中移除标题行
      bodyContent = content.replace(/^#\s+.+\n?/, '').trim()
    } else {
      // 如果没有 # 标题，使用文件名作为标题
      title = file.name.replace(/\.(md|markdown)$/i, '')
    }

    // 填充表单
    if (!form.value.title) {
      form.value.title = title
    }
    form.value.content = bodyContent

    ElMessage.success(`成功导入文件: ${file.name}`)
  } catch (error) {
    console.error('文件读取失败:', error)
    ElMessage.error('文件读取失败')
  }

  // 重置 input，允许再次选择同一文件
  target.value = ''
}

const form = ref({
  title: '',
  content: '',
  categoryId: null as number | null,
  isTop: false
})

// 新建分类
const showCategoryDialog = ref(false)
const newCategoryName = ref('')
const creatingCategory = ref(false)

const openCategoryDialog = () => {
  newCategoryName.value = ''
  showCategoryDialog.value = true
}

const createCategory = async () => {
  if (!newCategoryName.value.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }

  creatingCategory.value = true
  try {
    const res = await documentAPI.createCategory({ name: newCategoryName.value.trim() })
    if (res.code === 200 && res.data) {
      ElMessage.success('分类创建成功')
      // 重新加载分类列表
      await loadCategories()
      // 自动选中新创建的分类
      form.value.categoryId = res.data.id
      showCategoryDialog.value = false
    } else {
      ElMessage.error(res.message || '创建失败')
    }
  } catch (error) {
    console.error('创建分类失败:', error)
    ElMessage.error('创建分类失败')
  } finally {
    creatingCategory.value = false
  }
}

// 字数统计
const wordCount = computed(() => form.value.content.length)

// 分类颜色
const getTagColor = (index: number) => {
  const colors = [
    { color: '#0d6efd', bg: 'rgba(13, 110, 253, 0.1)' },
    { color: '#6610f2', bg: 'rgba(102, 16, 242, 0.1)' },
    { color: '#20c997', bg: 'rgba(32, 201, 151, 0.1)' },
    { color: '#dc3545', bg: 'rgba(220, 53, 69, 0.1)' },
    { color: '#fd7e14', bg: 'rgba(253, 126, 20, 0.1)' },
    { color: '#198754', bg: 'rgba(25, 135, 84, 0.1)' },
    { color: '#0dcaf0', bg: 'rgba(13, 202, 240, 0.1)' },
    { color: '#d63384', bg: 'rgba(214, 51, 132, 0.1)' }
  ]
  return colors[index % colors.length]
}

// 加载分类列表
const loadCategories = async () => {
  try {
    const res = await documentAPI.getCategories()
    if (res.code === 200 && res.data) {
      categories.value = res.data
    }
  } catch (error) {
    console.error('加载分类失败:', error)
  }
}

// 加载文档数据（编辑模式）
const loadDocument = async () => {
  if (!docId.value) return

  loading.value = true
  try {
    const res = await documentAPI.getDocument(docId.value)
    if (res.code === 200 && res.data) {
      form.value = {
        title: res.data.title || '',
        content: res.data.content || '',
        categoryId: res.data.categoryId || null,
        isTop: res.data.isTop === 1
      }
    } else {
      ElMessage.error('文档不存在')
      router.push('/lab/docs')
    }
  } catch (error) {
    console.error('加载文档失败:', error)
    ElMessage.error('加载文档失败')
  } finally {
    loading.value = false
  }
}

// 保存文档
const saveDocument = async () => {
  if (!form.value.title.trim()) {
    ElMessage.warning('请输入文档标题')
    return
  }
  if (!form.value.content.trim()) {
    ElMessage.warning('请输入文档内容')
    return
  }
  if (!form.value.categoryId) {
    ElMessage.warning('请选择文档分类')
    return
  }

  saving.value = true
  try {
    const data = {
      title: form.value.title.trim(),
      content: form.value.content,
      categoryId: form.value.categoryId,
      isTop: form.value.isTop ? 1 : 0
    }

    let res
    if (isEdit.value && docId.value) {
      res = await documentAPI.updateDocument(docId.value, data)
    } else {
      res = await documentAPI.createDocument(data)
    }

    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '保存成功' : '创建成功')
      // 跳转到文档详情或列表
      if (res.data?.id) {
        router.push(`/lab/docs/${res.data.id}`)
      } else if (docId.value) {
        router.push(`/lab/docs/${docId.value}`)
      } else {
        router.push('/lab/docs')
      }
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// 取消编辑
const cancelEdit = async () => {
  if (form.value.title || form.value.content) {
    try {
      await ElMessageBox.confirm('确定要放弃当前编辑的内容吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
  }
  router.back()
}

// 返回
const goBack = () => {
  router.back()
}

// 快捷键保存
const handleKeydown = (e: KeyboardEvent) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 's') {
    e.preventDefault()
    saveDocument()
  }
}

// 初始化
onMounted(async () => {
  window.addEventListener('keydown', handleKeydown)
  await loadCategories()
  if (isEdit.value) {
    await loadDocument()
  }
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<template>
  <div class="doc-edit-page">
    <!-- 顶部工具栏 -->
    <div class="edit-header">
      <div class="header-left">
        <span class="back-btn" @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          <span>返回</span>
        </span>
        <span class="divider"></span>
        <span class="page-title">{{ isEdit ? '编辑文档' : '新建文档' }}</span>
      </div>
      <div class="header-center">
        <input
          v-model="form.title"
          class="title-input"
          placeholder="请输入文档标题..."
          maxlength="100"
        />
      </div>
      <div class="header-right">
        <span class="word-count">{{ wordCount }} 字</span>
        <el-button @click="triggerFileInput" v-if="!isEdit">
          <el-icon><Upload /></el-icon>
          导入 MD
        </el-button>
        <input
          ref="fileInputRef"
          type="file"
          accept=".md,.markdown"
          style="display: none"
          @change="handleFileImport"
        />
        <el-button @click="cancelEdit">取消</el-button>
        <el-button type="primary" @click="saveDocument" :loading="saving">
          {{ isEdit ? '保存修改' : '发布文档' }}
        </el-button>
      </div>
    </div>

    <!-- 编辑区域 -->
    <div class="edit-body" v-loading="loading">
      <!-- 左侧：Markdown 编辑器 -->
      <div class="editor-main">
        <v-md-editor
          v-model="form.content"
          height="100%"
          placeholder="开始编写文档内容，支持 Markdown 语法...

提示：
- 可以直接粘贴或拖拽图片到编辑器上传
- 点击工具栏的图片按钮选择本地图片
- 支持常用 Markdown 语法"
          :disabled-menus="[]"
          left-toolbar="undo redo clear | h bold italic strikethrough quote | ul ol table hr | link image code"
          right-toolbar="preview toc sync-scroll fullscreen"
          @upload-image="handleUploadImage"
        />
      </div>

      <!-- 右侧：设置面板 -->
      <div class="editor-sidebar">
        <div class="sidebar-section">
          <h4><iconpark-icon name="folder" /> 文档分类</h4>
          <div class="category-select-wrapper">
            <el-select
              v-model="form.categoryId"
              placeholder="选择分类"
              class="category-select"
            >
              <el-option
                v-for="(cat, index) in categories"
                :key="cat.id"
                :label="cat.name"
                :value="cat.id"
              >
                <span class="category-option">
                  <span class="cat-dot" :style="{ background: getTagColor(index).color }"></span>
                  {{ cat.name }}
                  <span class="cat-count">{{ cat.documentCount || 0 }}</span>
                </span>
              </el-option>
            </el-select>
            <el-button class="add-category-btn" @click="openCategoryDialog">
              新增
            </el-button>
          </div>
        </div>

        <div class="sidebar-section">
          <h4><iconpark-icon name="setting-one" /> 文档设置</h4>
          <div class="setting-item">
            <el-checkbox v-model="form.isTop">
              <span class="setting-label">
                <iconpark-icon name="to-top" />
                置顶文档
              </span>
            </el-checkbox>
            <p class="setting-desc">置顶后将显示在分类顶部</p>
          </div>
        </div>

        <div class="sidebar-section tips">
          <h4><iconpark-icon name="tips" /> 写作提示</h4>
          <ul>
            <li>使用 <code>##</code> 创建二级标题</li>
            <li>使用 <code>**文字**</code> 加粗</li>
            <li>使用 <code>```语言</code> 插入代码块</li>
            <li>支持拖拽上传图片</li>
            <li>Ctrl+S 可快速保存</li>
            <li v-if="!isEdit">点击「导入 MD」可导入现有文档</li>
          </ul>
        </div>

        <div class="sidebar-section preview-info" v-if="form.title">
          <h4><iconpark-icon name="preview-open" /> 预览信息</h4>
          <div class="preview-card">
            <div class="preview-title">{{ form.title }}</div>
            <div class="preview-meta">
              <span v-if="form.categoryId">
                {{ categories.find(c => c.id === form.categoryId)?.name }}
              </span>
              <span v-if="form.isTop" class="top-badge">置顶</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新建分类弹窗 -->
    <el-dialog
      v-model="showCategoryDialog"
      title="新建分类"
      width="400px"
      :close-on-click-modal="false"
    >
      <el-input
        v-model="newCategoryName"
        placeholder="请输入分类名称"
        maxlength="20"
        show-word-limit
        @keyup.enter="createCategory"
      />
      <template #footer>
        <el-button @click="showCategoryDialog = false">取消</el-button>
        <el-button type="primary" @click="createCategory" :loading="creatingCategory">
          创建
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.doc-edit-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 1000;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

// 顶部工具栏
.edit-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  padding: 0 20px;
  background: #fff;
  border-bottom: 1px solid $borderColor;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

  .header-left {
    display: flex;
    align-items: center;
    gap: 15px;

    .back-btn {
      display: flex;
      align-items: center;
      gap: 5px;
      padding: 8px 12px;
      font-size: 14px;
      color: #666;
      border-radius: $round;
      cursor: pointer;
      transition: all $move;

      &:hover {
        color: $color;
        background: rgba(83, 157, 253, 0.08);
      }
    }

    .divider {
      width: 1px;
      height: 20px;
      background: $borderColor;
    }

    .page-title {
      font-size: 16px;
      font-weight: 600;
      color: $textColor;
    }
  }

  .header-center {
    flex: 1;
    max-width: 600px;
    margin: 0 20px;

    .title-input {
      width: 100%;
      height: 40px;
      padding: 0 15px;
      font-size: 16px;
      font-weight: 500;
      color: $textColor;
      border: 1px solid transparent;
      border-radius: $round;
      background: #f5f7fa;
      outline: none;
      transition: all $move;

      &::placeholder {
        color: #aaa;
        font-weight: 400;
      }

      &:focus {
        border-color: $color;
        background: #fff;
        box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.1);
      }
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;

    .word-count {
      padding: 4px 10px;
      font-size: 12px;
      color: #999;
      background: #f5f7fa;
      border-radius: 10px;
    }

    .el-button {
      display: flex;
      align-items: center;
      gap: 5px;

      iconpark-icon {
        font-size: 14px;
      }
    }
  }
}

// 编辑区域
.edit-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

// 左侧编辑器
.editor-main {
  flex: 1;
  overflow: hidden;

  :deep(.v-md-editor) {
    height: 100%;
    border: none;
    box-shadow: none;

    .v-md-editor__toolbar {
      border-bottom: 1px solid $borderColor;
      background: #fafbfc;
      flex-wrap: wrap;
    }

    .v-md-editor__editor-wrapper,
    .v-md-editor__preview-wrapper {
      background: #fff;
    }

    // 编辑器文本样式
    .CodeMirror {
      font-family: 'Consolas', 'Monaco', 'Menlo', monospace;
      font-size: 14px;
      line-height: 1.8;
    }

    // 预览区域标题样式优化
    .github-markdown-body {
      padding: 20px;

      h1, h2, h3, h4, h5, h6 {
        margin-top: 24px;
        margin-bottom: 16px;
        font-weight: 600;
        line-height: 1.25;
      }

      h1 {
        font-size: 2em;
        border-bottom: 1px solid #eaecef;
        padding-bottom: 0.3em;
      }

      h2 {
        font-size: 1.5em;
        border-bottom: 1px solid #eaecef;
        padding-bottom: 0.3em;
      }

      h3 {
        font-size: 1.25em;
      }

      // 确保数字和特殊字符正确显示
      code {
        font-family: 'Consolas', 'Monaco', 'Menlo', monospace;
      }
    }
  }
}

// 右侧设置面板
.editor-sidebar {
  width: 280px;
  padding: 20px;
  background: #fff;
  border-left: 1px solid $borderColor;
  overflow-y: auto;

  .sidebar-section {
    margin-bottom: 24px;

    h4 {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 12px;
      font-size: 14px;
      font-weight: 600;
      color: $textColor;

      iconpark-icon {
        color: $color;
        font-size: 16px;
      }
    }

    .w-full {
      width: 100%;
    }

    .category-select-wrapper {
      display: flex;
      gap: 8px;

      .category-select {
        flex: 1;
      }

      .add-category-btn {
        flex-shrink: 0;
        padding: 8px 10px;

        iconpark-icon {
          font-size: 14px;
        }
      }
    }

    .category-option {
      display: flex;
      align-items: center;
      gap: 8px;

      .cat-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
      }

      .cat-count {
        margin-left: auto;
        font-size: 12px;
        color: #999;
      }
    }

    &.tips {
      ul {
        margin: 0;
        padding-left: 18px;

        li {
          font-size: 13px;
          color: #666;
          line-height: 2;

          code {
            padding: 2px 6px;
            font-size: 12px;
            color: $color;
            background: rgba(83, 157, 253, 0.1);
            border-radius: 3px;
          }
        }
      }
    }
  }

  .setting-item {
    .setting-label {
      display: inline-flex;
      align-items: center;
      gap: 6px;

      iconpark-icon {
        color: #f5a630;
      }
    }

    .setting-desc {
      margin: 5px 0 0 24px;
      font-size: 12px;
      color: #999;
    }
  }

  .preview-info {
    .preview-card {
      padding: 12px;
      background: #f9fafb;
      border: 1px solid $borderColor;
      border-radius: $round;

      .preview-title {
        font-size: 14px;
        font-weight: 500;
        color: $textColor;
        margin-bottom: 8px;
        line-height: 1.4;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
      }

      .preview-meta {
        display: flex;
        gap: 8px;
        font-size: 12px;
        color: #999;

        .top-badge {
          padding: 1px 6px;
          color: #f5a630;
          background: rgba(245, 166, 48, 0.1);
          border-radius: 8px;
        }
      }
    }
  }
}

// 响应式
@media (max-width: 900px) {
  .edit-header {
    padding: 0 15px;

    .header-left .page-title {
      display: none;
    }

    .header-center {
      margin: 0 15px;
    }

    .header-right .word-count {
      display: none;
    }
  }

  .editor-sidebar {
    display: none;
  }
}
</style>

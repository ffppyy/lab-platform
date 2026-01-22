<template>
  <div class="documents-page">
    <div class="header">
      <h1>知识库</h1>
      <div class="actions">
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
        <el-button type="primary" @click="createDocument">
          <el-icon><Plus /></el-icon>
          新建文档
        </el-button>
      </div>
    </div>

    <div class="content" v-loading="loading" element-loading-text="加载中...">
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
        >
          <div class="doc-main" @click="goToDetail(doc.id)">
            <div class="doc-title">
              {{ doc.title }}
              <el-tag v-if="doc.isTop" type="warning" size="small" style="margin-left: 10px">置顶</el-tag>
            </div>
            <div class="doc-meta">
              <span><el-icon><View /></el-icon> {{ doc.viewCount || 0 }}</span>
              <span><el-icon><Star /></el-icon> {{ doc.likeCount || 0 }}</span>
              <span><el-icon><ChatDotRound /></el-icon> {{ doc.commentCount || 0 }}</span>
              <span><el-icon><Clock /></el-icon> {{ formatDate(doc.createdAt) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 30]"
        layout="total, sizes, prev, pager, next"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>

    <!-- 创建/编辑文档对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :show-close="false"
      fullscreen
      class="edit-dialog"
    >
      <!-- 自定义头部 -->
      <template #header>
        <div class="dialog-header">
          <el-button @click="showEditDialog = false" circle class="back-btn">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <h1 class="dialog-title">{{ isEdit ? '编辑文档' : '新建文档' }}</h1>
        </div>
      </template>

      <el-form :model="documentForm" label-width="100px">
        <el-form-item label="文档标题">
          <el-input v-model="documentForm.title" placeholder="请输入文档标题" />
        </el-form-item>
        <el-form-item label="所属分类">
          <el-select v-model="documentForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option label="新人入门" :value="1" />
            <el-option label="开发实践" :value="2" />
            <el-option label="算法模型" :value="3" />
            <el-option label="项目代码" :value="4" />
            <el-option label="实用资源" :value="5" />
            <el-option label="面经分享" :value="6" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否公开">
          <el-switch v-model="documentForm.isPublic" :active-value="1" :inactive-value="0" />
          <span style="margin-left: 10px; color: #999;">关闭后仅自己可见</span>
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-switch v-model="documentForm.isTop" :active-value="1" :inactive-value="0" />
        </el-form-item>

        <!-- Markdown 工具栏 -->
        <el-form-item label="内容">
          <div class="markdown-toolbar">
            <div class="toolbar-row">
              <el-button-group size="small">
                <el-button @click="insertMarkdown('**粗体**')">粗体</el-button>
                <el-button @click="insertMarkdown('*斜体*')">斜体</el-button>
                <el-button @click="insertMarkdown('~~删除线~~')">删除线</el-button>
                <el-button @click="insertMarkdown('# ')">标题</el-button>
                <el-button @click="insertMarkdown('- ')">列表</el-button>
                <el-button @click="insertMarkdown('1. ')">有序列表</el-button>
                <el-button @click="insertMarkdown('- [ ] ')">任务列表</el-button>
              </el-button-group>
            </div>
            <div class="toolbar-row">
              <el-button-group size="small">
                <el-button @click="insertMarkdown('`代码`')">行内代码</el-button>
                <el-button @click="insertMarkdown('```')">代码块</el-button>
                <el-button @click="insertMarkdown('> ')">引用</el-button>
                <el-button @click="insertMarkdown('---')">分割线</el-button>
              </el-button-group>
            </div>
            <div class="toolbar-row">
              <el-button-group size="small">
                <el-button @click="insertTable()">表格</el-button>
                <el-button @click="insertMarkdown('[链接]')">链接</el-button>
                <el-button @click="insertMarkdown('![图片](url)')">图片</el-button>
              </el-button-group>
            </div>

            <!-- 快捷键提示 -->
            <div class="shortcut-hint">
              <span class="hint-text">⌨️ 快捷键：</span>
              <span class="hint-item"><kbd>Ctrl</kbd>+<kbd>B</kbd> 粗体</span>
              <span class="hint-item"><kbd>Ctrl</kbd>+<kbd>I</kbd> 斜体</span>
              <span class="hint-item"><kbd>Ctrl</kbd>+<kbd>K</kbd> 链接</span>
              <span class="hint-item"><kbd>Ctrl</kbd>+<kbd>1~6</kbd> 标题</span>
              <span class="hint-item"><kbd>Ctrl</kbd>+<kbd>Shift+K</kbd> 代码块</span>
              <!-- 夜间模式切换 -->
              <div class="theme-toggle-wrapper">
                <el-button
                  :icon="darkMode ? Moon : Sunny"
                  @click="toggleDarkMode"
                  size="small"
                  :type="darkMode ? 'primary' : 'default'"
                  class="theme-toggle-btn"
                >
                  {{ darkMode ? '夜间模式' : '日间模式' }}
                </el-button>
              </div>
            </div>
          </div>

          <div class="markdown-editor-container" :class="{ 'dark-mode': darkMode }">
            <div class="editor-pane">
              <div class="pane-header">
                <span>📝 编辑区</span>
              </div>
              <el-input
                v-model="documentForm.content"
                type="textarea"
                placeholder="请输入Markdown格式的文档内容... 支持直接粘贴图片（Ctrl+V）"
                @input="updatePreview"
                @keydown="handleKeydown"
                @paste="handlePaste"
                class="editor-textarea"
                ref="editorTextarea"
              />
            </div>
            <div class="preview-pane">
              <div class="pane-header">
                <span>👁️ 实时预览</span>
              </div>
              <div class="preview-content markdown-body" v-html="renderedContent"></div>
            </div>
          </div>

          <div class="markdown-tips">
            <el-collapse>
              <el-collapse-item title="⌨️ 快捷键（点击展开）" name="2">
                <div class="syntax-help">
                  <h4>🎯 文本格式化</h4>
                  <table class="shortcut-table">
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>B</kbd></td><td>粗体</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>I</kbd></td><td>斜体</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>U</kbd></td><td>下划线</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>Shift</kbd> + <kbd>`</kbd></td><td>行内代码</td></tr>
                  </table>

                  <h4>📑 块级元素</h4>
                  <table class="shortcut-table">
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>1</kbd> ~ <kbd>6</kbd></td><td>标题（1-6级）</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>0</kbd></td><td>段落（清除标题）</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>Shift</kbd> + <kbd>K</kbd></td><td>代码块</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>Shift</kbd> + <kbd>Q</kbd></td><td>引用</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>Shift</kbd> + <kbd>]</kbd></td><td>无序列表</td></tr>
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>Shift</kbd> + <kbd>[</kbd></td><td>有序列表</td></tr>
                  </table>

                  <h4>🔗 其他</h4>
                  <table class="shortcut-table">
                    <tr><td><kbd>Ctrl/Cmd</kbd> + <kbd>K</kbd></td><td>插入链接</td></tr>
                  </table>

                  <p style="color: #666; font-size: 12px; margin-top: 10px;">
                    💡 提示：Windows 使用 Ctrl，Mac 使用 Cmd
                  </p>
                </div>
              </el-collapse-item>

              <el-collapse-item title="💡 Markdown 语法支持（点击展开）" name="1">
                <div class="syntax-help">
                  <h4>📝 基础语法</h4>
                  <ul>
                    <li><code># 标题</code> - 一级标题到六级标题（# - ######）</li>
                    <li><code>**粗体**</code> - <strong>粗体文字</strong></li>
                    <li><code>*斜体*</code> - <em>斜体文字</em></li>
                    <li><code>~~删除线~~</code> - <del>删除线文字</del></li>
                    <li><code>`行内代码`</code> - <code>行内代码</code></li>
                  </ul>

                  <h4>📊 表格</h4>
                  <pre>表头1 | 表头2 | 表头3
-----|-------|------
内容1 | 内容2 | 内容3
内容4 | 内容5 | 内容6</pre>

                  <h4>✅ 任务列表</h4>
                  <pre>- [x] 已完成任务
- [ ] 待办任务</pre>

                  <h4>🔗 链接与图片</h4>
                  <ul>
                    <li><code>[链接文字](https://example.com)</code></li>
                    <li><code>![图片描述](image.jpg)</code></li>
                  </ul>

                  <h4>💻 代码块</h4>
                  <pre>```javascript
console.log('Hello World');
```</pre>

                  <h4>📌 引用</h4>
                  <ul>
                    <li><code>> 引用文字</code></li>
                    <li><code>> > 嵌套引用</code></li>
                  </ul>

                  <h4>🎨 其他</h4>
                  <ul>
                    <li><code>---</code> 或 <code>***</code> - 水平分割线</li>
                    <li><code>^[上标]</code> - 上标：X^2^</li>
                    <li><code>~[下标]~</code> - 下标：H~2~O</li>
                    <li><code>==高亮==</code> - 高亮文字（需支持）</li>
                  </ul>
                </div>
              </el-collapse-item>
            </el-collapse>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="saveDocument" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { docAPI, fileAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, View, Star, ChatDotRound, Clock, ArrowLeft, Moon, Sunny } from '@element-plus/icons-vue'
import MarkdownIt from 'markdown-it'
import markdownItTaskLists from 'markdown-it-task-lists'
import markdownItSub from 'markdown-it-sub'
import markdownItSup from 'markdown-it-sup'
import markdownItMark from 'markdown-it-mark'
import markdownItIns from 'markdown-it-ins'
import markdownItAbbr from 'markdown-it-abbr'
import markdownItFootnote from 'markdown-it-footnote'
import markdownItDeflist from 'markdown-it-deflist'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'

const router = useRouter()
const documents = ref([])
const categories = ref([
  { id: null, name: '全部' },
  { id: 1, name: '新人入门' },
  { id: 2, name: '开发实践' },
  { id: 3, name: '算法模型' },
  { id: 4, name: '项目代码' },
  { id: 5, name: '实用资源' },
  { id: 6, name: '面经分享' }
])
const selectedCategory = ref(null)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loading = ref(false)

// 编辑相关
const showEditDialog = ref(false)
const isEdit = ref(false)
const saving = ref(false)
const documentForm = ref({
  id: null,
  title: '',
  content: '',
  categoryId: null,
  isPublic: 1,
  isTop: 0
})
const renderedContent = ref('')
const md = ref(null)
const editorTextarea = ref(null)

// 夜间模式
const darkMode = ref(false)
const toggleDarkMode = () => {
  darkMode.value = !darkMode.value
}

// 初始化 Markdown-it（带表格支持）
const initMarkdown = async () => {
  try {
    // 动态导入表格插件
    const tableModule = await import('markdown-it-table')

    const instance = new MarkdownIt({
      html: true,
      linkify: true,
      typographer: true,
      langPrefix: 'language-',
      highlight: function (str, lang) {
        if (lang && hljs.getLanguage(lang)) {
          try {
            return hljs.highlight(str, { language: lang }).value
          } catch (__) {}
        }
        return ''
      }
    })

    // 使用命名导出的 markdownItTable
    if (tableModule.markdownItTable) {
      instance.use(tableModule.markdownItTable)
      console.log('表格插件加载成功')
    }

    // 添加其他插件
    instance
      .use(markdownItTaskLists, { enabled: true, lineNumber: true })
      .use(markdownItSub)
      .use(markdownItSup)
      .use(markdownItMark)
      .use(markdownItIns)
      .use(markdownItAbbr)
      .use(markdownItFootnote)
      .use(markdownItDeflist)

    // 过滤本地 file:// 图片链接，防止加载错误
    const defaultRender = instance.renderer.rules.image || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.image = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const srcIndex = token.attrIndex('src')
      if (srcIndex >= 0) {
        const src = token.attrs[srcIndex][1]
        if (src.startsWith('file://')) {
          return ''
        }
      }
      return defaultRender(tokens, idx, options, env, self)
    }

    md.value = instance
  } catch (error) {
    console.error('加载表格插件失败，使用基础配置:', error)

    // 如果表格插件加载失败，使用不带表格的配置
    const instance = new MarkdownIt({
      html: true,
      linkify: true,
      typographer: true,
      langPrefix: 'language-',
      highlight: function (str, lang) {
        if (lang && hljs.getLanguage(lang)) {
          try {
            return hljs.highlight(str, { language: lang }).value
          } catch (__) {}
        }
        return ''
      }
    })
    .use(markdownItTaskLists, { enabled: true, lineNumber: true })
    .use(markdownItSub)
    .use(markdownItSup)
    .use(markdownItMark)
    .use(markdownItIns)
    .use(markdownItAbbr)
    .use(markdownItFootnote)
    .use(markdownItDeflist)

    // 过滤本地 file:// 图片链接
    const defaultRender2 = instance.renderer.rules.image || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.image = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const srcIndex = token.attrIndex('src')
      if (srcIndex >= 0) {
        const src = token.attrs[srcIndex][1]
        if (src.startsWith('file://')) {
          return ''
        }
      }
      return defaultRender2(tokens, idx, options, env, self)
    }

    md.value = instance
  }
}

onMounted(() => {
  // 并行执行：立即获取文档列表，同时初始化 Markdown
  fetchDocuments()
  initMarkdown()
})

const fetchDocuments = async () => {
  loading.value = true
  try {
    const res = await docAPI.getDocuments({
      categoryId: selectedCategory.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    documents.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (error) {
    ElMessage.error('获取文档列表失败')
    documents.value = []
  } finally {
    loading.value = false
  }
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchDocuments()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1
  fetchDocuments()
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

  try {
    const res = await docAPI.searchDocuments({
      keyword: keyword.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    documents.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    ElMessage.error('搜索失败')
  }
}

const createDocument = () => {
  isEdit.value = false
  documentForm.value = {
    id: null,
    title: '',
    content: '',
    categoryId: null,
    isPublic: 1,
    isTop: 0
  }
  renderedContent.value = ''
  showEditDialog.value = true
}

const saveDocument = async () => {
  if (!documentForm.value.title) {
    ElMessage.warning('请输入文档标题')
    return
  }
  if (!documentForm.value.content) {
    ElMessage.warning('请输入文档内容')
    return
  }
  if (!documentForm.value.categoryId) {
    ElMessage.warning('请选择文档分类')
    return
  }

  saving.value = true
  try {
    if (isEdit.value) {
      await docAPI.updateDocument(documentForm.value.id, documentForm.value)
      ElMessage.success('更新成功')
    } else {
      await docAPI.createDocument(documentForm.value)
      ElMessage.success('创建成功')
    }
    showEditDialog.value = false
    fetchDocuments()
  } catch (error) {
    ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
  } finally {
    saving.value = false
  }
}

const goToDetail = (id) => {
  router.push(`/app/docs/${id}`)
}

const updatePreview = () => {
  if (!md.value) return
  renderedContent.value = md.value.render(documentForm.value.content || '')
}

// 处理快捷键
const handleKeydown = (event) => {
  const { ctrlKey, metaKey, shiftKey, key, altKey } = event
  const cmdOrCtrl = ctrlKey || metaKey // Windows: Ctrl, Mac: Cmd

  // Tab 键：插入 2 个空格缩进
  if (key === 'Tab' && !ctrlKey && !metaKey && !altKey) {
    event.preventDefault()
    const textarea = event.target
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const text = documentForm.value.content

    // 插入 2 个空格
    const newText = text.substring(0, start) + '  ' + text.substring(end)
    documentForm.value.content = newText

    // 恢复焦点并设置光标位置
    setTimeout(() => {
      textarea.focus()
      textarea.setSelectionRange(start + 2, start + 2)
    }, 0)
    updatePreview()
    return
  }

  // 如果没有按 Ctrl/Cmd，不处理其他键
  if (!cmdOrCtrl) return

  // Ctrl/Cmd + B: 粗体
  if (key === 'b' && !shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('**粗体**')
    return
  }

  // Ctrl/Cmd + I: 斜体
  if (key === 'i' && !shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('*斜体*')
    return
  }

  // Ctrl/Cmd + U: 下划线
  if (key === 'u' && !shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('<u>下划线</u>')
    return
  }

  // Ctrl/Cmd + K: 插入链接
  if (key === 'k' && !shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('[链接]')
    return
  }

  // Ctrl/Cmd + Shift + K: 代码块
  if (key === 'k' && shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('```')
    return
  }

  // Ctrl/Cmd + Shift + `: 行内代码
  if (key === '`' && shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('`代码`')
    return
  }

  // Ctrl/Cmd + Shift + Q: 引用
  if (key === 'q' && shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('> ')
    return
  }

  // Ctrl/Cmd + Shift + ]: 无序列表
  if (key === ']' && shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('- ')
    return
  }

  // Ctrl/Cmd + Shift + [: 有序列表
  if (key === '[' && shiftKey && !altKey) {
    event.preventDefault()
    insertMarkdown('1. ')
    return
  }

  // Ctrl/Cmd + 1-6: 标题（应用到整行，类似 Typora）
  if (!shiftKey && !altKey && key >= '1' && key <= '6') {
    event.preventDefault()
    const level = parseInt(key)
    const textarea = event.target
    const start = textarea.selectionStart
    const text = documentForm.value.content
    const lineStart = text.lastIndexOf('\n', start - 1) + 1
    const lineEnd = text.indexOf('\n', start)
    const line = text.substring(lineStart, lineEnd === -1 ? text.length : lineEnd)

    // 移除行首现有的标题格式
    let newLine = line.replace(/^#{1,6}\s*/, '')

    // 添加新的标题格式
    newLine = '#'.repeat(level) + ' ' + newLine

    const newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd === -1 ? text.length : lineEnd)
    documentForm.value.content = newText
    updatePreview()

    // 恢复光标到行尾
    setTimeout(() => {
      const newCursorPos = lineStart + newLine.length
      textarea.focus()
      textarea.setSelectionRange(newCursorPos, newCursorPos)
    }, 0)
    return
  }

  // Ctrl/Cmd + 0: 段落（清除标题格式）
  if (key === '0' && !shiftKey && !altKey) {
    event.preventDefault()
    // 将当前行的标题格式清除
    const textarea = event.target
    const start = textarea.selectionStart
    const text = documentForm.value.content
    const lineStart = text.lastIndexOf('\n', start - 1) + 1
    const lineEnd = text.indexOf('\n', start)
    const line = text.substring(lineStart, lineEnd === -1 ? text.length : lineEnd)

    // 如果行首有#，清除它
    const newLine = line.replace(/^#{1,6}\s*/, '')
    const newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd === -1 ? text.length : lineEnd)
    documentForm.value.content = newText
    updatePreview()
    return
  }
}

// 插入 Markdown 语法
const insertMarkdown = (syntax) => {
  // 尝试多种选择器来找到 textarea
  let textarea = window.document.querySelector('.editor-textarea textarea')
  if (!textarea) {
    textarea = window.document.querySelector('.el-textarea__inner')
  }

  if (!textarea) {
    console.error('无法找到 textarea 元素')
    ElMessage.warning('无法找到编辑器，请重试')
    return
  }

  const start = textarea.selectionStart
  const end = textarea.selectionEnd
  const text = documentForm.value.content
  const selectedText = text.substring(start, end)

  let newText = ''
  let cursorPosition = 0

  // 判断语法类型，决定如何插入
  if (syntax.includes('**') && syntax === '**粗体**') {
    // 粗体：**文本**（行内元素，不需要额外换行）
    if (selectedText) {
      newText = text.substring(0, start) + `**${selectedText}**` + text.substring(end)
      cursorPosition = end + 4
    } else {
      newText = text.substring(0, start) + '****' + text.substring(end)
      cursorPosition = start + 2
    }
  } else if (syntax.includes('*') && syntax === '*斜体*') {
    // 斜体：*文本*（行内元素）
    if (selectedText) {
      newText = text.substring(0, start) + `*${selectedText}*` + text.substring(end)
      cursorPosition = end + 2
    } else {
      newText = text.substring(0, start) + '**' + text.substring(end)
      cursorPosition = start + 1
    }
  } else if (syntax.includes('~~') && syntax === '~~删除线~~') {
    // 删除线：~~文本~~（行内元素）
    if (selectedText) {
      newText = text.substring(0, start) + `~~${selectedText}~~` + text.substring(end)
      cursorPosition = end + 4
    } else {
      newText = text.substring(0, start) + '~~~~' + text.substring(end)
      cursorPosition = start + 2
    }
  } else if (syntax.startsWith('# ')) {
    // 标题：# 文本（Typora：单个换行即可）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    if (selectedText) {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        `# ${selectedText}\n` +
        after
      cursorPosition = newText.length - after.length
    } else {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        '# ' +
        after
      cursorPosition = newText.length - after.length
    }
  } else if (syntax === '- ') {
    // 列表：- 文本（块级元素）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    if (selectedText) {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        `- ${selectedText}\n` +
        after
      cursorPosition = newText.length - after.length
    } else {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        '- ' +
        after
      cursorPosition = newText.length - after.length
    }
  } else if (syntax === '1. ') {
    // 有序列表：1. 文本（块级元素）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    if (selectedText) {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        `1. ${selectedText}\n` +
        after
      cursorPosition = newText.length - after.length
    } else {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        '1. ' +
        after
      cursorPosition = newText.length - after.length
    }
  } else if (syntax === '- [ ] ') {
    // 任务列表：- [ ] 文本（块级元素）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    if (selectedText) {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        `- [ ] ${selectedText}\n` +
        after
      cursorPosition = newText.length - after.length
    } else {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        '- [ ] ' +
        after
      cursorPosition = newText.length - after.length
    }
  } else if (syntax === '`代码`') {
    // 行内代码：`文本`（行内元素）
    if (selectedText) {
      newText = text.substring(0, start) + `\`${selectedText}\`` + text.substring(end)
      cursorPosition = end + 2
    } else {
      newText = text.substring(0, start) + '``' + text.substring(end)
      cursorPosition = start + 1
    }
  } else if (syntax.startsWith('```')) {
    // 代码块（Typora：单个换行即可）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const selected = selectedText || ''
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    newText = before +
      (needsBeforeNewline ? '\n' : '') +
      '```\n' + selected + '\n```\n' +
      after
    cursorPosition = newText.length - after.length - 5
  } else if (syntax === '> ') {
    // 引用：> 文本（块级元素）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    if (selectedText) {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        `> ${selectedText}\n` +
        after
      cursorPosition = newText.length - after.length
    } else {
      newText = before +
        (needsBeforeNewline ? '\n' : '') +
        '> ' +
        after
      cursorPosition = newText.length - after.length
    }
  } else if (syntax === '---') {
    // 分割线（Typora：单个换行即可）
    const before = text.substring(0, start)
    const after = text.substring(end)
    const needsBeforeNewline = start > 0 && !before.endsWith('\n')

    newText = before +
      (needsBeforeNewline ? '\n' : '') +
      '---\n' +
      after
    cursorPosition = newText.length - after.length
  } else if (syntax.startsWith('[链接]')) {
    // 链接：[文本](url)（行内元素）
    if (selectedText) {
      newText = text.substring(0, start) + `[${selectedText}](url)` + text.substring(end)
      cursorPosition = end + selectedText.length + 3
    } else {
      newText = text.substring(0, start) + '[链接文字](url)' + text.substring(end)
      cursorPosition = start + 1
    }
  } else if (syntax.startsWith('![')) {
    // 图片：![文本](url)（行内元素）
    if (selectedText) {
      newText = text.substring(0, start) + `![${selectedText}](url)` + text.substring(end)
      cursorPosition = end + selectedText.length + 4
    } else {
      newText = text.substring(0, start) + '![图片描述](url)' + text.substring(end)
      cursorPosition = start + 2
    }
  } else {
    // 默认直接插入
    newText = text.substring(0, start) + syntax + text.substring(end)
    cursorPosition = start + syntax.length
  }

  documentForm.value.content = newText
  updatePreview()

  // 设置光标位置
  setTimeout(() => {
    textarea.focus()
    textarea.setSelectionRange(cursorPosition, cursorPosition)
  }, 0)
}

// 插入表格模板
const insertTable = () => {
  const tableTemplate = `
| 表头1 | 表头2 | 表头3 |
|-------|-------|-------|
| 内容1 | 内容2 | 内容3 |
| 内容4 | 内容5 | 内容6 |
`
  insertMarkdown(tableTemplate)
}

// 处理粘贴事件 - 支持粘贴图片自动上传
const handlePaste = async (event) => {
  const items = event.clipboardData?.items
  if (!items) return

  // 检查剪贴板中是否有图片
  let imageFile = null
  for (const item of items) {
    if (item.type.indexOf('image') !== -1) {
      imageFile = item.getAsFile()
      break
    }
  }

  // 如果有图片，阻止默认粘贴行为，改为上传图片
  if (imageFile) {
    event.preventDefault()

    // 获取光标位置
    const textarea = event.target
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const text = documentForm.value.content

    // 在光标位置插入上传中的提示
    const placeholder = `![上传中...](${Date.now()})`
    documentForm.value.content = text.substring(0, start) + placeholder + text.substring(end)

    try {
      // 上传图片
      const res = await fileAPI.uploadImage(imageFile)
      if (res.code === 200) {
        // 替换为实际的图片 URL
        const imageMarkdown = `![图片](${res.data.url})`
        documentForm.value.content = documentForm.value.content.replace(placeholder, imageMarkdown)
        updatePreview()

        // 移动光标到图片后面
        setTimeout(() => {
          const newPosition = start + imageMarkdown.length
          textarea.focus()
          textarea.setSelectionRange(newPosition, newPosition)
        }, 0)
      } else {
        throw new Error(res.msg || '上传失败')
      }
    } catch (error) {
      console.error('图片上传失败:', error)
      ElMessage.error('图片上传失败: ' + (error.message || '未知错误'))
      // 移除上传中的占位符
      documentForm.value.content = documentForm.value.content.replace(placeholder, '')
      updatePreview()
    }
    return
  }

  // 检查粘贴的文本是否包含本地文件路径（Typora 等编辑器）
  const textData = event.clipboardData?.getData('text')
  if (textData && textData.includes('file://')) {
    // 阻止默认粘贴，我们自己处理
    event.preventDefault()

    const textarea = event.target
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const currentText = documentForm.value.content

    // 过滤掉所有 file:// 协议的链接
    const cleanedText = textData.replace(/!\[([^\]]*)\]\(file:\/\/[^\)]+\)/gi, '')
                               .replace(/\[([^\]]+)\]\(file:\/\/[^\)]+\)/gi, '$1')

    // 插入清理后的文本
    const newText = currentText.substring(0, start) + cleanedText + currentText.substring(end)
    documentForm.value.content = newText

    // 更新预览
    updatePreview()

    // 恢复光标位置
    setTimeout(() => {
      const newPosition = start + cleanedText.length
      textarea.focus()
      textarea.setSelectionRange(newPosition, newPosition)
    }, 0)

    // 如果有内容被过滤，提示用户
    if (cleanedText !== textData) {
      ElMessage.warning({
        message: '本地图片路径已被过滤。请直接复制图片后粘贴（Ctrl+V），图片会自动上传。',
        duration: 4000,
        showClose: true
      })
    }
  }
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}
</script>

<style scoped lang="scss">
/**
 * Documents Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.documents-page {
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
  min-height: calc(100vh - 100px);
  background: transparent;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  padding: 28px 32px;
  background: linear-gradient(135deg, var(--scholarly-paper) 0%, var(--scholarly-paper-dark) 100%);
  border-radius: 20px;
  box-shadow: var(--scholarly-shadow);
  position: relative;

  &::after {
    content: '';
    position: absolute;
    bottom: 0;
    left: 32px;
    width: 60px;
    height: 3px;
    background: linear-gradient(90deg, var(--scholarly-gold), transparent);
    border-radius: 2px;
  }

  h1 {
    font-family: var(--scholarly-serif);
    font-size: 28px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0;
    display: flex;
    align-items: center;
    gap: 12px;

    &::before {
      content: '📚';
      font-size: 26px;
    }
  }

  .actions {
    display: flex;
    gap: 15px;
    align-items: center;

    .el-input {
      border-radius: 20px;
      transition: all 0.3s ease;
      border: 1px solid var(--scholarly-border);

      &:focus-within {
        border-color: var(--scholarly-gold);
        box-shadow: 0 2px 8px rgba(201, 169, 98, 0.2);
      }
    }

    .el-button {
      padding: 12px 24px;
      font-weight: 600;
      border-radius: 20px;
      background: var(--scholarly-gold);
      border-color: var(--scholarly-gold);
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

      &:hover {
        background: #d4af37;
        border-color: #d4af37;
        transform: translateY(-2px);
      }
    }
  }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 32px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
}

.categories {
  margin-bottom: 28px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--scholarly-border);
  display: flex;
  flex-wrap: wrap;
  gap: 10px;

  .el-tag {
    padding: 8px 18px;
    font-size: 14px;
    font-weight: 500;
    border-radius: 20px;
    transition: all 0.3s ease;
    cursor: pointer;
    border: 1px solid var(--scholarly-border);
    background: #fff;
    color: var(--scholarly-ink);

    &:hover {
      transform: translateY(-2px);
      border-color: var(--scholarly-gold);
      color: var(--scholarly-gold);
    }

    &.el-tag--primary {
      background: var(--scholarly-gold);
      border-color: var(--scholarly-gold);
      color: #fff;
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
    }
  }
}

.doc-list {
  .doc-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 24px;
    margin-bottom: 16px;
    background: linear-gradient(135deg, #fff, var(--scholarly-paper));
    border: 1px solid var(--scholarly-border);
    border-radius: 16px;
    transition: all 0.3s ease;
    position: relative;

    &:hover {
      border-color: var(--scholarly-gold);
      box-shadow: 0 4px 20px rgba(201, 169, 98, 0.12);
      transform: translateX(4px);
    }

    &:last-child {
      margin-bottom: 0;
    }
  }

  .doc-main {
    flex: 1;
    cursor: pointer;

    .doc-title {
      font-family: var(--scholarly-serif);
      font-size: 20px;
      font-weight: 600;
      color: var(--scholarly-ink);
      margin-bottom: 12px;
      display: flex;
      align-items: center;
      transition: all 0.3s ease;

      &:hover {
        color: var(--scholarly-gold);
      }
    }

    .doc-meta {
      display: flex;
      gap: 24px;
      color: var(--vp-c-text-3);
      font-size: 14px;

      span {
        display: flex;
        align-items: center;
        gap: 6px;
        transition: all 0.3s ease;

        &:hover {
          color: var(--scholarly-gold);
        }

        .el-icon {
          font-size: 16px;
        }
      }
    }
  }
}

.markdown-toolbar {
  margin-bottom: 20px;
  padding: 18px 24px;
  background: linear-gradient(135deg, var(--vp-c-brand-1) 0%, var(--vp-c-brand-2) 100%);
  border-radius: 12px;
  width: 100%;
  box-shadow: 0 4px 16px rgba(80, 134, 161, 0.3);

  .toolbar-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 8px;

    &:last-child {
      margin-bottom: 0;
    }

    .el-button-group {
      display: inline-flex;

      :deep(.el-button) {
        min-width: 70px;
        background: rgba(255, 255, 255, 0.1);
        border: 1px solid rgba(255, 255, 255, 0.3);
        color: #fff;
        font-weight: 600;

        &:hover {
          background: rgba(255, 255, 255, 0.2);
          border-color: rgba(255, 255, 255, 0.5);
        }
      }
    }
  }

  .shortcut-hint {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid rgba(255, 255, 255, 0.3);
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 15px;
    color: rgba(255, 255, 255, 0.95);
    font-size: 13px;

    .hint-text {
      font-weight: 600;
      color: #fff;
    }

    .hint-item {
      display: flex;
      align-items: center;
      gap: 4px;
      white-space: nowrap;

      kbd {
        background: rgba(255, 255, 255, 0.2);
        border: 1px solid rgba(255, 255, 255, 0.4);
        border-radius: 3px;
        padding: 2px 6px;
        font-size: 11px;
        font-family: 'Courier New', monospace;
        font-weight: 600;
        color: #fff;
        box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
      }
    }
  }
}

.markdown-editor-container {
  display: flex;
  gap: 28px;
  height: calc(100vh - 320px);
  min-height: 750px;
  border: 2px solid var(--vp-c-border);
  border-radius: 20px;
  overflow: visible; // 改为 visible，让下拉菜单可以显示
  width: 100%;
  box-shadow: 0 8px 30px rgba(80, 134, 161, 0.1);
  background: var(--vp-c-bg-soft);

  .editor-pane {
    flex: 1;
    display: flex;
    flex-direction: column;
    border: 2px solid var(--vp-c-border);
    border-radius: 16px;
    overflow: hidden;
    min-width: 0;
    background: var(--vp-c-bg);
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
    transition: box-shadow 0.3s ease;
    position: relative;

    &:hover {
      box-shadow: 0 6px 25px rgba(80, 134, 161, 0.15);
    }

    .pane-header {
      padding: 16px 24px;
      background: linear-gradient(135deg, var(--vp-c-brand-1) 0%, var(--vp-c-brand-2) 100%);
      border-bottom: none;
      font-weight: 700;
      font-size: 16px;
      color: #fff;
      flex-shrink: 0;
      letter-spacing: 1px;
      box-shadow: 0 2px 10px rgba(80, 134, 161, 0.3);
    }

    :deep(.el-textarea) {
      flex: 1;
      display: flex;

      .el-textarea__inner {
        height: 100% !important;
        border: none;
        border-radius: 0;
        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
        font-size: 14px;
        line-height: 1.8;
        resize: none;
        padding: 24px;
        background: var(--vp-c-bg-soft);
        color: var(--vp-c-text-1);
        transition: background 0.3s ease;

        &:focus {
          background: var(--vp-c-bg);
        }
      }
    }
  }

  .preview-pane {
    flex: 1;
    display: flex;
    flex-direction: column;
    border: 2px solid var(--vp-c-border);
    border-radius: 16px;
    overflow: hidden;
    min-width: 0;
    background: var(--vp-c-bg);
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
    transition: box-shadow 0.3s ease;

    &:hover {
      box-shadow: 0 6px 25px rgba(80, 134, 161, 0.15);
    }

    .pane-header {
      padding: 16px 24px;
      background: linear-gradient(135deg, var(--vp-c-brand-2) 0%, var(--vp-c-brand-3) 100%);
      border-bottom: none;
      font-weight: 700;
      font-size: 16px;
      color: #fff;
      flex-shrink: 0;
      letter-spacing: 1px;
      box-shadow: 0 2px 10px rgba(106, 161, 183, 0.3);
    }

    .preview-content {
      flex: 1;
      padding: 28px;
      overflow-y: auto;
      background: var(--vp-c-bg);
    }
  }
}

.markdown-tips {
  margin-top: 25px;

  .syntax-help {
    padding: 25px;
    background: linear-gradient(135deg, var(--vp-c-bg-soft) 0%, var(--vp-c-bg-alt) 100%);
    border-radius: 16px;
    border: 2px solid var(--vp-c-border);
    box-shadow: 0 4px 15px rgba(80, 134, 161, 0.08);

    h4 {
      margin-top: 24px;
      margin-bottom: 14px;
      color: var(--vp-c-text-1);
      font-size: 16px;
      font-weight: 700;

      &:first-child {
        margin-top: 0;
      }
    }

    ul {
      margin: 10px 0;
      padding-left: 24px;

      li {
        margin: 6px 0;
        color: var(--vp-c-text-2);
        font-size: 14px;
        line-height: 1.8;

        code {
          background: var(--vp-c-bg);
          padding: 3px 8px;
          border-radius: 4px;
          font-family: 'Courier New', monospace;
          font-weight: 600;
          color: var(--vp-c-brand-1);
        }
      }
    }

    pre {
      background: #282c34;
      color: #abb2bf;
      padding: 18px;
      border-radius: 8px;
      overflow-x: auto;
      margin: 12px 0;
      font-size: 13px;
      line-height: 1.7;
      box-shadow: 0 4px 15px rgba(0, 0, 0, 0.2);
    }
  }
}

.markdown-body {
  color: var(--vp-c-text-1);
  line-height: 1.9;
  font-size: 15px;

  /* 保留换行和空格 */
  :deep(*) {
    white-space: pre-wrap;
  }

  /* 图片自适应大小 */
  :deep(img) {
    max-width: 100%;
    height: auto;
    display: block;
    margin: 16px auto;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    cursor: pointer;
    transition: transform 0.2s ease;

    &:hover {
      transform: scale(1.02);
    }
  }

  /* 标题 */
  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4),
  :deep(h5),
  :deep(h6) {
    margin-top: 28px;
    margin-bottom: 18px;
    font-weight: 700;
    line-height: 1.3;
    letter-spacing: 0.5px;
  }

  :deep(h1) {
    font-size: 2.2em;
    border-bottom: 2px solid var(--vp-c-divider);
    padding-bottom: 12px;
    background: linear-gradient(135deg, var(--vp-c-brand-1) 0%, var(--vp-c-brand-2) 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
  }

  :deep(h2) {
    font-size: 1.7em;
    border-bottom: 2px solid #eee;
    padding-bottom: 10px;
  }

  :deep(h3) {
    font-size: 1.35em;
  }

  /* 段落 */
  :deep(p) {
    margin-bottom: 18px;
    line-height: 1.9;
  }

  /* 代码 */
  :deep(code) {
    background: linear-gradient(135deg, #f5f5f5 0%, #fafafa 100%);
    padding: 3px 8px;
    border-radius: 6px;
    font-size: 0.9em;
    font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
    border: 1px solid #e8e8e8;
  }

  :deep(pre) {
    background: #282c34;
    color: #abb2bf;
    padding: 20px;
    border-radius: 12px;
    overflow-x: auto;
    margin-bottom: 20px;
    box-shadow: 0 6px 20px rgba(0, 0, 0, 0.2);

    code {
      background: transparent;
      padding: 0;
      color: inherit;
      border: none;
    }
  }

  /* 引用 */
  :deep(blockquote) {
    margin: 20px 0;
    padding: 16px 20px;
    color: var(--vp-c-text-2);
    border-left: 4px solid var(--vp-c-brand-1);
    background: var(--vp-c-brand-soft);
    border-radius: 0 8px 8px 0;

    p {
      margin: 0;
      line-height: 1.8;
    }
  }

  /* 列表 */
  :deep(ul),
  :deep(ol) {
    margin-bottom: 20px;
    padding-left: 2.5em;
  }

  :deep(li) {
    margin: 6px 0;
    line-height: 1.8;
  }

  /* 任务列表 */
  :deep(input[type="checkbox"]) {
    margin-right: 10px;
    accent-color: var(--vp-c-brand-1);
    width: 18px;
    height: 18px;
  }

  /* 链接 */
  :deep(a) {
    color: var(--vp-c-brand-1);
    text-decoration: none;
    font-weight: 600;
    transition: all 0.3s ease;
    border-bottom: 1px solid transparent;

    &:hover {
      color: var(--vp-c-brand-2);
      border-bottom-color: var(--vp-c-brand-2);
    }
  }

  /* 表格 */
  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 20px;
    font-size: 14px;
    box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);
    border-radius: 8px;
    overflow: hidden;
  }

  :deep(th),
  :deep(td) {
    border: 1px solid #e8e8e8;
    padding: 12px 16px;
    text-align: left;
  }

  :deep(th) {
    background: linear-gradient(135deg, var(--vp-c-brand-1) 0%, var(--vp-c-brand-2) 100%);
    color: #fff;
    font-weight: 700;
    letter-spacing: 0.5px;
  }

  :deep(tr) {
    &:nth-child(even) {
      background: var(--vp-c-bg-soft);
    }

    &:hover {
      background: var(--vp-c-brand-soft);
    }
  }

  /* 分割线 */
  :deep(hr) {
    border: none;
    border-top: 2px solid var(--vp-c-divider);
    margin: 30px 0;
    background: linear-gradient(90deg, transparent 0%, var(--vp-c-brand-1) 50%, transparent 100%);
    height: 2px;
  }

  /* 删除线 */
  :deep(del) {
    color: #999;
    background: linear-gradient(transparent 50%, rgba(255, 0, 0, 0.1) 50%);
  }

  /* 标记 */
  :deep(mark) {
    background: linear-gradient(135deg, #fff8c5 0%, #ffeaa7 100%);
    padding: 3px 6px;
    border-radius: 4px;
  }

  /* 上标下标 */
  :deep(sup),
  :deep(sub) {
    font-size: 0.83em;
    line-height: 0;
    position: relative;
    vertical-align: baseline;
  }

  :deep(sup) {
    top: -0.5em;
  }

  :deep(sub) {
    bottom: -0.25em;
  }

  /* 脚注 */
  :deep(.footnote-ref) {
    color: var(--vp-c-brand-1);
    font-size: 0.8em;
    vertical-align: super;
    font-weight: 700;
  }

  /* 定义列表 */
  :deep(dl) {
    margin-bottom: 20px;
  }

  :deep(dt) {
    font-weight: 700;
    margin-top: 12px;
    color: #333;
  }

  :deep(dd) {
    margin-left: 24px;
    color: #666;
    line-height: 1.8;
  }
}

:deep(.edit-dialog) {
  .el-dialog__header {
    padding: 0;
    margin: 0;
    background: transparent;
  }

  .el-dialog__body {
    padding-top: 24px;
    padding-bottom: 35px;
    max-height: none;
    overflow: visible;
  }

  .el-form {
    .el-form-item {
      margin-bottom: 26px;
    }

    .el-form-item__content {
      width: 100%;
    }
  }
}

// 全局：确保下拉菜单能够正确显示
:deep(.el-select-dropdown) {
  z-index: 9999 !important;
  max-height: 274px !important;
}

:deep(.el-popper) {
  z-index: 9999 !important;
}

.dialog-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background: linear-gradient(135deg, var(--vp-c-brand-1) 0%, var(--vp-c-brand-2) 100%);

  .back-btn {
    background: rgba(255, 255, 255, 0.2);
    border: 1px solid rgba(255, 255, 255, 0.3);
    color: white;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.3);
      transform: scale(1.1);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
    }
  }

  .dialog-title {
    font-size: 24px;
    font-weight: 700;
    color: white;
    margin: 0;
  }
}

// 分页样式 - Scholarly Elegance
.el-pagination {
  margin-top: 40px;
  justify-content: center;
  padding: 24px;
  border-top: 1px solid var(--scholarly-border);

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all 0.3s ease;
    margin: 0 4px;
    color: var(--scholarly-ink);

    &:hover:not(.is-active) {
      color: var(--scholarly-gold);
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(201, 169, 98, 0.2);
    }

    &.is-active {
      background: var(--scholarly-gold);
      color: #fff;
      box-shadow: 0 4px 12px rgba(201, 169, 98, 0.35);
    }
  }

  :deep(.btn-prev),
  :deep(.btn-next) {
    &:hover {
      color: var(--scholarly-gold);
    }
  }
}

/* 快捷键样式 */
:deep(kbd) {
  background: linear-gradient(135deg, #f5f5f5 0%, #fafafa 100%);
  border: 1px solid #ddd;
  border-radius: 6px;
  padding: 3px 10px;
  font-size: 12px;
  font-family: 'Courier New', monospace;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1), inset 0 1px 0 #fff;
  margin: 0 3px;
  display: inline-block;
  font-weight: 700;
}

.shortcut-table {
  width: 100%;
  border-collapse: collapse;
  margin: 12px 0;
  font-size: 14px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);

  td {
    padding: 14px 20px;
    border-bottom: 1px solid #eee;
    transition: background 0.3s ease;

    &:first-child {
      width: 60%;
      white-space: nowrap;
      font-weight: 600;
    }

    &:last-child {
      color: #666;
    }
  }

  tr:last-child td {
    border-bottom: none;
  }

  tr:hover td {
    background: var(--vp-c-brand-soft);
  }
}

// 主题切换按钮样式
.shortcut-hint {
  .theme-toggle-wrapper {
    margin-left: auto;
  }

  .theme-toggle-btn {
    display: flex;
    align-items: center;
    gap: 6px;
  }
}

// 夜间模式样式 - 参考 Typora Night 主题
.markdown-editor-container.dark-mode {
  background: #252526;
  border-color: #3E3E42;

  .editor-pane {
    background: #1E1E1E;
    border-color: #3E3E42;

    .pane-header {
      background: linear-gradient(135deg, #2D2D30 0%, #1E1E1E 100%);
      color: #E8E8E8;
    }

    :deep(.el-textarea__inner) {
      background: #252526 !important;
      color: #D4D4D4 !important;
      caret-color: #E8E8E8;

      &::placeholder {
        color: #6E6E6E !important;
      }

      &:focus {
        background: #1E1E1E !important;
      }
    }
  }

  .preview-pane {
    background: #1E1E1E;
    border-color: #3E3E42;

    .pane-header {
      background: linear-gradient(135deg, #2D2D30 0%, #1E1E1E 100%);
      color: #E8E8E8;
    }

    .preview-content {
      background: #252526;
      color: #D4D4D4;

      // 标题
      :deep(h1) {
        color: #E8E8E8;
        border-bottom-color: #3E3E42;
      }

      :deep(h2) {
        color: #E8E8E8;
        border-bottom-color: #3E3E42;
      }

      :deep(h3),
      :deep(h4),
      :deep(h5),
      :deep(h6) {
        color: #DCDCDC;
      }

      :deep(p) {
        color: #D4D4D4;
      }

      :deep(code) {
        background: #1E1E1E;
        color: #D7BA7D;
        border: 1px solid #3E3E42;
      }

      :deep(pre) {
        background: #1E1E1E;
        border: 1px solid #3E3E42;

        code {
          background: transparent;
          color: #D4D4D4;
        }
      }

      :deep(blockquote) {
        border-left-color: #6B8E23;
        color: #808080;
        background: rgba(107, 142, 35, 0.1);
      }

      :deep(table) {
        border-color: #3E3E42;

        th, td {
          border-color: #3E3E42;
          color: #D4D4D4;
        }

        th {
          background: #2D2D30;
          color: #E8E8E8;
        }

        tr:nth-child(even) {
          background: rgba(255, 255, 255, 0.03);
        }

        tr:hover {
          background: rgba(255, 255, 255, 0.06);
        }
      }

      :deep(a) {
        color: #4A90E2;

        &:hover {
          color: #5DA3F0;
          text-decoration: underline;
        }
      }

      :deep(ul),
      :deep(ol) {
        color: #D4D4D4;
      }

      :deep(li) {
        color: #D4D4D4;

        &::marker {
          color: #808080;
        }
      }

      :deep(hr) {
        border-color: #3E3E42;
      }

      :deep(strong) {
        color: #E8E8E8;
        font-weight: 600;
      }

      :deep(em) {
        color: #DCDCDC;
      }

      :deep(img) {
        background: #1E1E1E;
        max-width: 100%;
        height: auto;
        display: block;
        margin: 16px auto;
        border-radius: 4px;
        cursor: pointer;
        transition: transform 0.2s ease;

        &:hover {
          transform: scale(1.02);
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.4);
        }
      }

      :deep(del),
      :deep(s) {
        color: #808080;
      }

      :deep(.task-list-item-checkbox) {
        background-color: #3E3E42;
        border-color: #6E6E6E;

        &:checked {
          background-color: #4A90E2;
          border-color: #4A90E2;
        }
      }
    }
  }
}

// 自定义加载动画样式
.content {
  :deep(.el-loading-mask) {
    background-color: rgba(250, 248, 245, 0.9);
    border-radius: 20px;
  }

  :deep(.el-loading-spinner) {
    .path {
      stroke: var(--scholarly-gold);
    }

    .el-loading-text {
      color: var(--scholarly-ink);
      font-family: var(--scholarly-serif);
      font-size: 14px;
      margin-top: 10px;
    }
  }
}
</style>

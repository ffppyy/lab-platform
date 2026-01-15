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
        layout="prev, pager, next"
        @current-change="fetchDocuments"
      />
    </div>

    <!-- 创建/编辑文档对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :title="isEdit ? '编辑文档' : '新建文档'"
      width="1200px"
      fullscreen
      class="edit-dialog"
    >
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
            </div>
          </div>

          <div class="markdown-editor-container">
            <div class="editor-pane">
              <div class="pane-header">
                <span>📝 编辑区</span>
              </div>
              <el-input
                v-model="documentForm.content"
                type="textarea"
                placeholder="请输入Markdown格式的文档内容..."
                @input="updatePreview"
                @keydown="handleKeydown"
                class="editor-textarea"
                :rows="30"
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
import { docAPI } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, View, Star, ChatDotRound, Clock } from '@element-plus/icons-vue'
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
  { id: 5, name: '实用资源' }
])
const selectedCategory = ref(null)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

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

    md.value = instance
  }
}

onMounted(async () => {
  await initMarkdown()
  fetchDocuments()
})

const fetchDocuments = async () => {
  try {
    const res = await docAPI.getDocuments({
      categoryId: selectedCategory.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    documents.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    ElMessage.error('获取文档列表失败')
  }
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
  router.push(`/docs/${id}`)
}

const updatePreview = () => {
  if (!md.value) return
  renderedContent.value = md.value.render(documentForm.value.content || '')
}

// 处理快捷键
const handleKeydown = (event) => {
  const { ctrlKey, metaKey, shiftKey, key, altKey } = event
  const cmdOrCtrl = ctrlKey || metaKey // Windows: Ctrl, Mac: Cmd

  // 如果没有按 Ctrl/Cmd，不处理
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

  // Ctrl/Cmd + 1-6: 标题
  if (!shiftKey && !altKey && key >= '1' && key <= '6') {
    event.preventDefault()
    const level = parseInt(key)
    insertMarkdown('#'.repeat(level) + ' ')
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

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}
</script>

<style scoped lang="scss">
.documents-page {
  padding: 40px;
  max-width: 1400px;
  margin: 0 auto;
  min-height: calc(100vh - 100px);
  background: linear-gradient(135deg, #f5f7fa 0%, #e8eef5 100%);
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 40px;
  padding: 30px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);

  h1 {
    font-size: 32px;
    font-weight: 700;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    margin: 0;
  }

  .actions {
    display: flex;
    gap: 15px;
    align-items: center;

    .el-input {
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      border-radius: 8px;
      transition: all 0.3s ease;

      &:hover {
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.2);
      }

      &:focus-within {
        box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
      }
    }

    .el-button {
      padding: 12px 24px;
      font-weight: 600;
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
      transition: all 0.3s ease;

      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 6px 16px rgba(102, 126, 234, 0.4);
      }
    }
  }
}

.content {
  background: #fff;
  border-radius: 16px;
  padding: 40px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
}

.categories {
  margin-bottom: 30px;
  padding-bottom: 25px;
  border-bottom: 2px solid #f0f0f0;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;

  .el-tag {
    padding: 8px 16px;
    font-size: 14px;
    font-weight: 500;
    border-radius: 20px;
    transition: all 0.3s ease;
    cursor: pointer;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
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
    background: #fff;
    border: 1px solid #e8e8e8;
    border-radius: 12px;
    transition: all 0.3s ease;

    &:hover {
      border-color: #667eea;
      box-shadow: 0 8px 24px rgba(102, 126, 234, 0.15);
      transform: translateY(-2px);
    }

    &:last-child {
      margin-bottom: 0;
    }
  }

  .doc-main {
    flex: 1;
    cursor: pointer;

    .doc-title {
      font-size: 20px;
      font-weight: 600;
      color: #333;
      margin-bottom: 12px;
      display: flex;
      align-items: center;
      transition: color 0.3s ease;

      &:hover {
        color: #667eea;
      }
    }

    .doc-meta {
      display: flex;
      gap: 24px;
      color: #999;
      font-size: 14px;

      span {
        display: flex;
        align-items: center;
        gap: 6px;
        transition: color 0.3s ease;

        &:hover {
          color: #667eea;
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
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  width: 100%;
  box-shadow: 0 4px 16px rgba(102, 126, 234, 0.3);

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

      .el-button {
        min-width: 70px;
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
  gap: 24px;
  height: calc(100vh - 450px);
  min-height: 650px;
  border: 1px solid #e8e8e8;
  border-radius: 16px;
  overflow: hidden;
  width: 100%;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  background: #fafbfc;

  .editor-pane {
    flex: 0 0 55%;
    display: flex;
    flex-direction: column;
    border: 1px solid #e8e8e8;
    border-radius: 12px;
    overflow: hidden;
    min-width: 0;
    background: #fff;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);

    .pane-header {
      padding: 14px 20px;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border-bottom: none;
      font-weight: 600;
      font-size: 15px;
      color: #fff;
      flex-shrink: 0;
      letter-spacing: 0.5px;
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
        padding: 20px;
        background: #fafbfc;

        &:focus {
          background: #fff;
        }
      }
    }
  }

  .preview-pane {
    flex: 1;
    display: flex;
    flex-direction: column;
    border: 1px solid #e8e8e8;
    border-radius: 12px;
    overflow: hidden;
    min-width: 0;
    background: #fff;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);

    .pane-header {
      padding: 14px 20px;
      background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
      border-bottom: none;
      font-weight: 600;
      font-size: 15px;
      color: #fff;
      flex-shrink: 0;
      letter-spacing: 0.5px;
    }

    .preview-content {
      flex: 1;
      padding: 24px;
      overflow-y: auto;
      background: #fff;
    }
  }
}

.markdown-tips {
  margin-top: 20px;

  .syntax-help {
    padding: 20px;
    background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
    border-radius: 12px;
    border: 1px solid #e8e8e8;

    h4 {
      margin-top: 20px;
      margin-bottom: 12px;
      color: #333;
      font-size: 15px;

      &:first-child {
        margin-top: 0;
      }
    }

    ul {
      margin: 8px 0;
      padding-left: 20px;

      li {
        margin: 5px 0;
        color: #555;
        font-size: 14px;

        code {
          background: #e8e8e8;
          padding: 2px 6px;
          border-radius: 3px;
          font-family: 'Courier New', monospace;
        }
      }
    }

    pre {
      background: #282c34;
      color: #abb2bf;
      padding: 15px;
      border-radius: 6px;
      overflow-x: auto;
      margin: 10px 0;
      font-size: 13px;
      line-height: 1.6;
    }
  }
}

.markdown-body {
  color: #333;
  line-height: 1.8;
  font-size: 15px;

  /* 标题 */
  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4),
  :deep(h5),
  :deep(h6) {
    margin-top: 24px;
    margin-bottom: 16px;
    font-weight: 600;
    line-height: 1.25;
  }

  :deep(h1) {
    font-size: 2em;
    border-bottom: 1px solid #eee;
    padding-bottom: 10px;
  }

  :deep(h2) {
    font-size: 1.5em;
    border-bottom: 1px solid #eee;
    padding-bottom: 8px;
  }

  :deep(h3) {
    font-size: 1.25em;
  }

  /* 段落 */
  :deep(p) {
    margin-bottom: 16px;
  }

  /* 代码 */
  :deep(code) {
    background: #f5f5f5;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 0.9em;
    font-family: 'Courier New', monospace;
  }

  :deep(pre) {
    background: #282c34;
    color: #abb2bf;
    padding: 16px;
    border-radius: 8px;
    overflow-x: auto;
    margin-bottom: 16px;

    code {
      background: transparent;
      padding: 0;
      color: inherit;
    }
  }

  /* 引用 */
  :deep(blockquote) {
    margin: 16px 0;
    padding: 0 16px;
    color: #666;
    border-left: 4px solid #ddd;

    p {
      margin: 0;
    }
  }

  /* 列表 */
  :deep(ul),
  :deep(ol) {
    margin-bottom: 16px;
    padding-left: 2em;
  }

  :deep(li) {
    margin: 4px 0;
  }

  /* 任务列表 */
  :deep(input[type="checkbox"]) {
    margin-right: 8px;
  }

  /* 链接 */
  :deep(a) {
    color: #409eff;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }

  /* 表格 */
  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 16px;
    font-size: 14px;
  }

  :deep(th),
  :deep(td) {
    border: 1px solid #ddd;
    padding: 8px 12px;
    text-align: left;
  }

  :deep(th) {
    background: #f5f7fa;
    font-weight: 600;
  }

  :deep(tr) {
    &:nth-child(even) {
      background: #f9f9f9;
    }
  }

  /* 分割线 */
  :deep(hr) {
    border: none;
    border-top: 2px solid #eee;
    margin: 24px 0;
  }

  /* 删除线 */
  :deep(del) {
    color: #999;
  }

  /* 标记 */
  :deep(mark) {
    background: #fff8c5;
    padding: 2px 4px;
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
    color: #409eff;
    font-size: 0.8em;
    vertical-align: super;
  }

  /* 定义列表 */
  :deep(dl) {
    margin-bottom: 16px;
  }

  :deep(dt) {
    font-weight: 600;
    margin-top: 10px;
  }

  :deep(dd) {
    margin-left: 20px;
    color: #666;
  }
}

:deep(.edit-dialog) {
  .el-dialog__body {
    padding-top: 20px;
    padding-bottom: 30px;
  }

  .el-form {
    .el-form-item {
      margin-bottom: 22px;
    }

    .el-form-item__content {
      width: 100%;
    }
  }
}

.el-pagination {
  margin-top: 40px;
  justify-content: center;
  padding: 20px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all 0.3s ease;

    &:hover {
      transform: translateY(-2px);
    }

    &.is-active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    }
  }
}

/* 快捷键样式 */
:deep(kbd) {
  background: #f5f5f5;
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 2px 8px;
  font-size: 12px;
  font-family: 'Courier New', monospace;
  box-shadow: 0 1px 1px rgba(0, 0, 0, 0.1);
  margin: 0 2px;
  display: inline-block;
  font-weight: 600;
}

.shortcut-table {
  width: 100%;
  border-collapse: collapse;
  margin: 10px 0;
  font-size: 14px;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

  td {
    padding: 10px 16px;
    border-bottom: 1px solid #eee;

    &:first-child {
      width: 60%;
      white-space: nowrap;
      font-weight: 500;
    }

    &:last-child {
      color: #666;
    }
  }

  tr:last-child td {
    border-bottom: none;
  }

  tr:hover td {
    background: #f8f9fa;
  }
}
</style>

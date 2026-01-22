<template>
  <div class="document-detail" v-loading="loading" element-loading-text="加载文档中...">
    <div class="header">
      <el-button @click="goToList" :icon="ArrowLeft">返回列表</el-button>
      <h1>{{ document.title || '加载中...' }}</h1>
      <div class="header-actions">
        <el-button
          @click="toggleFavorite"
          :type="isFavorited ? 'warning' : 'default'"
          :icon="isFavorited ? StarFilled : Star"
        >
          {{ isFavorited ? '已收藏' : '收藏' }}
        </el-button>
        <el-button type="primary" @click="editDocument" :icon="Edit">编辑文档</el-button>
        <el-button type="danger" @click="deleteDocument" :icon="Delete">删除文档</el-button>
        <el-button @click="showVersionHistory" :icon="Clock">版本历史</el-button>
      </div>
    </div>

    <!-- 投票区域 -->
    <div class="vote-section" v-if="!viewingVersion">
      <div class="vote-buttons">
        <div
          class="vote-btn"
          :class="{ active: userVote?.voteType === 'up' }"
          @click="handleVote('up')"
        >
          <span class="vote-icon">👍</span>
          <span class="vote-label">有用</span>
          <span class="vote-count">{{ document.likeCount || 0 }}</span>
        </div>
        <div
          class="vote-btn"
          :class="{ active: userVote?.voteType === 'down' }"
          @click="handleVote('down')"
        >
          <span class="vote-icon">👎</span>
          <span class="vote-label">没用</span>
          <span class="vote-count">{{ document.dislikeCount || 0 }}</span>
        </div>
      </div>
      <div class="vote-hint" v-if="!userVote">
        这篇文章对您有帮助吗？
      </div>
    </div>

    <div class="content" v-if="!viewingVersion">
      <div class="meta">
        <div class="author-info" v-if="document.authorNickname || document.authorUsername">
          <el-avatar :size="32" :src="document.authorAvatar">
            {{ (document.authorNickname || document.authorUsername || '?').charAt(0) }}
          </el-avatar>
          <span class="author-name">{{ document.authorNickname || document.authorUsername }}</span>
        </div>
        <span><el-icon><View /></el-icon> {{ document.viewCount }}</span>
        <span><el-icon><Calendar /></el-icon> {{ formatDate(document.createdAt) }}</span>
        <span><el-icon><Edit /></el-icon> 更新于 {{ formatDate(document.updatedAt) }}</span>
      </div>

      <div class="markdown-body" v-html="renderedContent"></div>
    </div>

    <!-- 评论区域 -->
    <div class="comments-section" v-if="!viewingVersion">
      <div class="comments-header">
        <h3>评论 ({{ comments.length }})</h3>
      </div>

      <!-- 评论输入 -->
      <div class="comment-input-wrapper">
        <el-input
          v-model="commentContent"
          type="textarea"
          :rows="3"
          placeholder="写下你的评论..."
          maxlength="500"
          show-word-limit
        />
        <div class="comment-actions">
          <el-button type="primary" @click="submitComment" :loading="submitting">发表评论</el-button>
        </div>
      </div>

      <!-- 评论列表 -->
      <div v-if="comments.length > 0" class="comments-list">
        <div v-for="comment in comments" :key="comment.id" class="comment-item">
          <el-avatar :size="40" :src="comment.avatar">
            {{ (comment.nickname || comment.username || '?').charAt(0) }}
          </el-avatar>
          <div class="comment-content">
            <div class="comment-header">
              <span class="comment-author">{{ comment.nickname || comment.username }}</span>
              <span class="comment-time">{{ formatDateTime(comment.createdAt) }}</span>
            </div>
            <div class="comment-text">{{ comment.content }}</div>
          </div>
          <el-icon
            v-if="comment.userId === currentUserId"
            class="delete-comment-icon"
            @click="deleteComment(comment.id)"
          >
            <Delete />
          </el-icon>
        </div>
      </div>

      <el-empty v-else description="暂无评论，快来发表第一条评论吧！" />
    </div>

    <!-- 查看历史版本 -->
    <div class="content version-view" v-else>
      <div class="version-header">
        <el-tag type="warning">历史版本 {{ currentVersion.versionNumber }}</el-tag>
        <el-button type="primary" @click="exitVersionView">返回最新版本</el-button>
      </div>
      <div class="meta">
        <span><el-icon><User /></el-icon> 编辑人: {{ currentVersion.creatorName || '未知用户' }}</span>
        <span><el-icon><Clock /></el-icon> {{ formatDateTime(currentVersion.createdAt) }}</span>
        <span v-if="currentVersion.changeLog"><el-icon><DocumentCopy /></el-icon> {{ currentVersion.changeLog }}</span>
      </div>
      <div class="markdown-body" v-html="renderedVersionContent"></div>
    </div>

    <!-- 版本历史对话框 -->
    <el-dialog
      v-model="versionDialogVisible"
      title="版本历史"
      width="800px"
      class="version-dialog"
    >
      <div class="version-toolbar">
        <div class="toolbar-info">
          <span class="version-count">共 {{ displayVersions.length }} 个版本</span>
        </div>
        <el-button
          type="primary"
          @click="startCompare"
          :icon="Operation"
          :disabled="displayVersions.length < 1"
          size="default"
        >
          对比版本
        </el-button>
      </div>

      <el-timeline>
        <el-timeline-item
          v-for="version in displayVersions"
          :key="version.id"
          :timestamp="formatDateTime(version.createdAt)"
          placement="top"
          :type="version.isEditing ? 'warning' : (version.isCurrent ? 'success' : 'info')"
        >
          <div class="version-item">
            <div class="version-header">
              <el-tag
                :type="version.isEditing ? 'warning' : (version.isCurrent ? 'success' : 'info')"
                size="small"
              >
                {{ version.isEditing ? '编辑中' : (version.isCurrent ? '当前版本' : `版本 ${version.versionNumber}`) }}
              </el-tag>
              <span class="editor-name" v-if="version.creatorName">
                <el-icon><User /></el-icon> {{ version.creatorName }}
              </span>
              <el-tag v-if="version.isEditing" type="warning" size="small" effect="plain">未保存</el-tag>
            </div>
            <div class="version-diff" v-if="version.diffSummary">
              <el-icon><Edit /></el-icon> {{ version.diffSummary }}
            </div>
            <div class="version-actions">
              <el-button
                type="primary"
                size="small"
                @click="viewVersion(version)"
                :icon="View"
              >
                查看此版本
              </el-button>
            </div>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-dialog>

    <!-- 版本对比对话框 -->
    <el-dialog
      v-model="compareDialogVisible"
      title="版本对比"
      width="1400px"
      fullscreen
      class="compare-dialog"
    >
      <div class="compare-controls">
        <div class="compare-selectors">
          <div class="selector-item">
            <label>旧版本：</label>
            <el-select
              v-model="compareVersions.old"
              placeholder="选择旧版本"
              @change="(v) => selectCompareVersion('old', v)"
              value-key="id"
              style="width: 250px"
            >
              <el-option
                v-for="version in displayVersions"
                :key="version.id"
                :label="getVersionLabel(version)"
                :value="version"
              />
            </el-select>
          </div>
          <div class="selector-item">
            <label>新版本：</label>
            <el-select
              v-model="compareVersions.new"
              placeholder="选择新版本"
              @change="(v) => selectCompareVersion('new', v)"
              value-key="id"
              style="width: 250px"
            >
              <el-option
                v-for="version in displayVersions"
                :key="version.id"
                :label="getVersionLabel(version)"
                :value="version"
              />
            </el-select>
          </div>
        </div>
        <div class="compare-stats">
          <el-tag type="success" size="small">
            <span style="color: #67c23a">+{{ diffResult.stats.added }}</span> 字符
          </el-tag>
          <el-tag type="danger" size="small">
            <span style="color: #f56c6c">-{{ diffResult.stats.removed }}</span> 字符
          </el-tag>
          <el-tag type="info" size="small">
            {{ diffResult.stats.oldLength }} → {{ diffResult.stats.newLength }} 字符
          </el-tag>
        </div>
      </div>

      <!-- 版本预览和差异对比 -->
      <div class="compare-container">
        <!-- 左侧：旧版本预览 -->
        <div class="version-preview old-preview">
          <div class="preview-header">
            <span class="version-tag">
              {{ getVersionLabel(compareVersions.old) }}
            </span>
            <span class="version-author">{{ compareVersions.old?.creatorName || '未知' }}</span>
          </div>
          <div class="preview-content markdown-body" v-html="renderVersionPreview(compareVersions.old)"></div>
        </div>

        <!-- 右侧：差异对比 -->
        <div class="diff-container">
          <div class="preview-header">
            <span>📝 差异对比</span>
          </div>
          <div class="diff-view">
            <div
              v-for="(part, index) in diffResult.parts"
              :key="index"
              :class="['diff-part', `diff-${part.type}`]"
            >
              {{ part.value }}
            </div>
          </div>
        </div>

        <!-- 右侧：新版本预览 -->
        <div class="version-preview new-preview">
          <div class="preview-header">
            <span class="version-tag">
              {{ getVersionLabel(compareVersions.new) }}
            </span>
            <span class="version-author">{{ compareVersions.new?.creatorName || '未知' }}</span>
          </div>
          <div class="preview-content markdown-body" v-html="renderVersionPreview(compareVersions.new)"></div>
        </div>
      </div>
    </el-dialog>

    <!-- 编辑文档对话框 -->
    <el-dialog
      v-model="showEditDialog"
      :show-close="false"
      fullscreen
      class="edit-document-dialog"
    >
      <!-- 自定义头部 -->
      <template #header>
        <div class="dialog-header">
          <el-button @click="showEditDialog = false" circle class="back-btn">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <h1 class="dialog-title">编辑文档</h1>
        </div>
      </template>

      <el-form :model="editingDocument" label-width="100px">
        <el-form-item label="文档标题">
          <el-input v-model="editingDocument.title" placeholder="请输入文档标题" />
        </el-form-item>
        <el-form-item label="所属分类">
          <el-select v-model="editingDocument.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option label="新人入门" :value="1" />
            <el-option label="开发实践" :value="2" />
            <el-option label="算法模型" :value="3" />
            <el-option label="项目代码" :value="4" />
            <el-option label="实用资源" :value="5" />
            <el-option label="面经分享" :value="6" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否公开">
          <el-switch v-model="editingDocument.isPublic" :active-value="1" :inactive-value="0" />
          <span style="margin-left: 10px; color: #999;">关闭后仅自己可见</span>
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-switch v-model="editingDocument.isTop" :active-value="1" :inactive-value="0" />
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
                v-model="editingDocument.content"
                type="textarea"
                placeholder="请输入Markdown格式的文档内容... 支持直接粘贴图片（Ctrl+V）"
                @input="updateEditPreview"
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
              <div class="preview-content markdown-body" v-html="renderedEditContent"></div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="saveEditedDocument" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { docAPI, fileAPI } from '@/api'
import { useUserStore } from '@/store/user'
import MarkdownIt from 'markdown-it'
import markdownItTaskLists from 'markdown-it-task-lists'
import markdownItSub from 'markdown-it-sub'
import markdownItSup from 'markdown-it-sup'
import markdownItMark from 'markdown-it-mark'
import markdownItIns from 'markdown-it-ins'
import markdownItAbbr from 'markdown-it-abbr'
import markdownItFootnote from 'markdown-it-footnote'
import markdownItDeflist from 'markdown-it-deflist'
import * as diff from 'diff'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { ArrowLeft, View, Clock, Calendar, Edit, User, DocumentCopy, Delete, Operation, Star, StarFilled, Moon, Sunny } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const currentUserId = computed(() => userStore.userInfo?.id)

const document = ref({})
const versions = ref([])
const currentVersion = ref(null)
const viewingVersion = ref(false)
const versionDialogVisible = ref(false)
const compareDialogVisible = ref(false)
const compareVersions = ref({ old: null, new: null })
const diffResult = ref({ parts: [], stats: { added: 0, removed: 0 } })

// 编辑相关
const showEditDialog = ref(false)
const editingDocument = ref({
  id: null,
  title: '',
  content: '',
  categoryId: null,
  isPublic: 1,
  isTop: 0
})

// 夜间模式
const darkMode = ref(false)
const toggleDarkMode = () => {
  darkMode.value = !darkMode.value
}

// 编辑器引用
const editorTextarea = ref(null)

// 计算所有可对比的版本（包括当前版本和历史版本）
// 必须在 showEditDialog 和 editingDocument 之后定义，以确保响应式
const allCompareVersions = computed(() => {
  // 当前版本（数据库中保存的最新版本）
  const currentVersion = {
    id: 'current',
    versionNumber: versions.value.length > 0 ? (versions.value[0].versionNumber + 1) : 1,
    content: document.value.content || '',
    creatorName: document.value.creatorName || userStore.userInfo?.nickname || userStore.userInfo?.username || '当前用户',
    createdAt: document.value.createdAt || new Date().toISOString(),
    isCurrent: true  // 标记为当前版本
  }

  // 如果编辑对话框打开，添加一个临时编辑版本
  if (showEditDialog.value) {
    const editingVersion = {
      id: 'editing',
      versionNumber: currentVersion.versionNumber + 1,
      content: editingDocument.value.content || '',
      creatorName: userStore.userInfo?.nickname || userStore.userInfo?.username || '当前用户',
      createdAt: new Date().toISOString(),
      isEditing: true  // 标记为正在编辑的版本
    }
    return [editingVersion, currentVersion, ...versions.value]
  }

  return [currentVersion, ...versions.value]
})

// 显示在版本历史时间线中的版本列表
const displayVersions = computed(() => allCompareVersions.value)
const renderedEditContent = ref('')
const saving = ref(false)

const loading = ref(true)
const userVote = ref(null)
const isFavorited = ref(false)
const comments = ref([])
const commentContent = ref('')
const submitting = ref(false)
const renderedContent = ref('')
const renderedVersionContent = ref('')

// 改为 ref 以支持异步加载
const md = ref(null)

// 初始化 Markdown（包含表格插件）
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

    // 使用表格插件
    if (tableModule.markdownItTable) {
      instance.use(tableModule.markdownItTable)
      console.log('详情页表格插件加载成功')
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
    const defaultImageRender = instance.renderer.rules.image || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.image = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const srcIndex = token.attrIndex('src')
      if (srcIndex >= 0) {
        const src = token.attrs[srcIndex][1]
        // 跳过本地 file:// 协议的图片
        if (src && src.toLowerCase().startsWith('file://')) {
          return ''  // 返回空字符串，不渲染此图片
        }
      }
      return defaultImageRender(tokens, idx, options, env, self)
    }

    // 同时过滤本地 file:// 链接
    const defaultLinkOpenRender = instance.renderer.rules.link_open || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.link_open = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const hrefIndex = token.attrIndex('href')
      if (hrefIndex >= 0) {
        const href = token.attrs[hrefIndex][1]
        // 跳过本地 file:// 协议的链接，显示为纯文本
        if (href && href.toLowerCase().startsWith('file://')) {
          return href  // 直接返回 URL 作为纯文本
        }
      }
      return defaultLinkOpenRender(tokens, idx, options, env, self)
    }

    md.value = instance
  } catch (error) {
    console.error('加载表格插件失败，使用基础配置:', error)
    // 降级方案：不使用表格插件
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
    instance
      .use(markdownItTaskLists, { enabled: true, lineNumber: true })
      .use(markdownItSub)
      .use(markdownItSup)
      .use(markdownItMark)
      .use(markdownItIns)
      .use(markdownItAbbr)
      .use(markdownItFootnote)
      .use(markdownItDeflist)

    // 过滤本地 file:// 图片链接
    const defaultImageRender2 = instance.renderer.rules.image || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.image = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const srcIndex = token.attrIndex('src')
      if (srcIndex >= 0) {
        const src = token.attrs[srcIndex][1]
        if (src && src.toLowerCase().startsWith('file://')) {
          return ''
        }
      }
      return defaultImageRender2(tokens, idx, options, env, self)
    }

    // 同时过滤本地 file:// 链接
    const defaultLinkOpenRender2 = instance.renderer.rules.link_open || function(tokens, idx, options, env, self) {
      return self.renderToken(tokens, idx, options)
    }
    instance.renderer.rules.link_open = function (tokens, idx, options, env, self) {
      const token = tokens[idx]
      const hrefIndex = token.attrIndex('href')
      if (hrefIndex >= 0) {
        const href = token.attrs[hrefIndex][1]
        if (href && href.toLowerCase().startsWith('file://')) {
          return href
        }
      }
      return defaultLinkOpenRender2(tokens, idx, options, env, self)
    }

    md.value = instance
  }
}

onMounted(async () => {
  loading.value = true
  try {
    // 先初始化 markdown
    await initMarkdown()
    await loadDocument()
    await loadVersions()
    await loadUserVote()
    await loadFavoriteStatus()
    await loadComments()
  } finally {
    loading.value = false
  }
})

const loadDocument = async () => {
  try {
    const id = route.params.id
    const res = await docAPI.getDocument(id)

    // 确保数据存在
    if (!res.data) {
      console.error('文档数据为空')
      ElMessage.error('文档不存在或已被删除')
      return
    }

    document.value = res.data

    // 等待 DOM 更新
    await nextTick()

    // 渲染 markdown
    if (md.value && document.value) {
      const content = document.value.content || ''
      const rendered = md.value.render(content)
      renderedContent.value = rendered
    }

    // 再次等待 DOM 更新
    await nextTick()
  } catch (error) {
    console.error('加载文档失败:', error)
    ElMessage.error('加载文档失败: ' + (error.message || '未知错误'))
  }
}

const loadVersions = async () => {
  try {
    const id = route.params.id
    const res = await docAPI.getDocumentVersions(id)
    versions.value = res.data
  } catch (error) {
    ElMessage.error('加载版本历史失败')
  }
}

const loadUserVote = async () => {
  try {
    const id = route.params.id
    const res = await docAPI.getUserVote(id)
    userVote.value = res.data
  } catch (error) {
    // 用户未投票或未登录
    userVote.value = null
  }
}

const loadFavoriteStatus = async () => {
  try {
    const id = route.params.id
    const res = await docAPI.checkDocFavorited(id)
    isFavorited.value = res.code === 200 && res.data === true
  } catch (error) {
    // 接口可能不存在，静默处理，默认为未收藏
    isFavorited.value = false
  }
}

const toggleFavorite = async () => {
  try {
    const id = route.params.id
    if (isFavorited.value) {
      await docAPI.removeDocFavorite(id)
      isFavorited.value = false
      ElMessage.success('取消收藏成功')
    } else {
      await docAPI.addDocFavorite(id)
      isFavorited.value = true
      ElMessage.success('收藏成功')
    }
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

const loadComments = async () => {
  try {
    const id = route.params.id
    const res = await docAPI.getDocComments(id)
    comments.value = res.data || []
  } catch (error) {
    console.error('加载评论失败', error)
  }
}

const handleVote = async (voteType) => {
  try {
    // 如果已经投了同样的票，取消投票
    if (userVote.value?.voteType === voteType) {
      await docAPI.cancelVote(route.params.id)
      userVote.value = null

      // 更新本地计数
      if (voteType === 'up') {
        document.value.likeCount = Math.max(0, (document.value.likeCount || 0) - 1)
      } else {
        document.value.dislikeCount = Math.max(0, (document.value.dislikeCount || 0) - 1)
      }

      ElMessage.success('已取消投票')
    } else {
      // 投票或更换投票
      const oldVoteType = userVote.value?.voteType

      await docAPI.vote(route.params.id, voteType)
      userVote.value = {
        documentId: route.params.id,
        userId: null, // 不需要在前端存储
        voteType
      }

      // 更新本地计数
      if (oldVoteType) {
        // 更换投票：减去旧的，加上新的
        if (oldVoteType === 'up') {
          document.value.likeCount = Math.max(0, (document.value.likeCount || 0) - 1)
        } else {
          document.value.dislikeCount = Math.max(0, (document.value.dislikeCount || 0) - 1)
        }
      }

      if (voteType === 'up') {
        document.value.likeCount = (document.value.likeCount || 0) + 1
      } else {
        document.value.dislikeCount = (document.value.dislikeCount || 0) + 1
      }

      ElMessage.success('投票成功')
    }
  } catch (error) {
    ElMessage.error('操作失败，请先登录')
  }
}

const submitComment = async () => {
  if (!commentContent.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  submitting.value = true
  try {
    const res = await docAPI.addDocComment(route.params.id, {
      content: commentContent.value.trim()
    })

    if (res.code === 200) {
      ElMessage.success('评论成功')
      commentContent.value = ''
      await loadComments()
    }
  } catch (error) {
    ElMessage.error('评论失败，请先登录')
  } finally {
    submitting.value = false
  }
}

const deleteComment = async (commentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await docAPI.deleteDocComment(route.params.id, commentId)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      await loadComments()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const showVersionHistory = () => {
  versionDialogVisible.value = true
}

// 开始版本对比
const startCompare = () => {
  if (displayVersions.value.length < 1) {
    ElMessage.warning('没有可对比的内容')
    return
  }

  // 默认对比逻辑：
  // 如果在编辑中：对比"当前版本" vs "编辑中版本"
  // 如果没在编辑：对比"上一个历史版本" vs "当前版本"
  let oldVersion, newVersion

  if (showEditDialog.value) {
    // 编辑对话框打开：对比当前版本 vs 编辑中版本
    oldVersion = displayVersions.value[1] // 当前版本
    newVersion = displayVersions.value[0] // 编辑中版本
  } else {
    // 编辑对话框关闭：对比上一个历史版本 vs 当前版本
    if (displayVersions.value.length > 1) {
      oldVersion = displayVersions.value[1] // 上一个历史版本
      newVersion = displayVersions.value[0] // 当前版本
    } else {
      // 没有历史版本，对比空文档 vs 当前版本
      oldVersion = { content: '', versionNumber: 0, creatorName: '空文档' }
      newVersion = displayVersions.value[0]
    }
  }

  compareVersions.value = {
    old: oldVersion,
    new: newVersion
  }

  calculateDiff()
  compareDialogVisible.value = true
}

// 计算两个版本的差异
const calculateDiff = () => {
  const oldContent = compareVersions.value.old?.content || ''
  const newContent = compareVersions.value.new?.content || ''

  // 使用 diff 库计算字符级别的差异
  const changes = diff.diffChars(oldContent, newContent)

  let added = 0
  let removed = 0
  const parts = changes.map(change => {
    if (change.added) {
      added += change.value.length
      return { type: 'added', value: change.value }
    } else if (change.removed) {
      removed += change.value.length
      return { type: 'removed', value: change.value }
    } else {
      return { type: 'unchanged', value: change.value }
    }
  })

  diffResult.value = {
    parts,
    stats: {
      added,
      removed,
      oldLength: oldContent.length,
      newLength: newContent.length
    }
  }
}

// 切换对比的版本
const selectCompareVersion = (type, version) => {
  if (type === 'old') {
    compareVersions.value.old = version
  } else {
    compareVersions.value.new = version
  }
  calculateDiff()
}

// 渲染指定版本的预览
const renderVersionPreview = (version) => {
  if (!version || !md.value) return ''
  return md.value.render(version.content || '')
}

const viewVersion = async (version) => {
  try {
    // 如果是当前版本，退出版本查看模式，显示当前内容
    if (version.isCurrent) {
      versionDialogVisible.value = false
      viewingVersion.value = false
      currentVersion.value = null
      renderedVersionContent.value = ''
      ElMessage.info('已切换到当前版本')
      return
    }

    // 如果是编辑中的版本，关闭版本历史，打开编辑对话框
    if (version.isEditing) {
      versionDialogVisible.value = false
      ElMessage.info('请切换到编辑对话框查看')
      return
    }

    versionDialogVisible.value = false
    currentVersion.value = version
    // 等待 markdown 初始化完成
    if (md.value) {
      renderedVersionContent.value = md.value.render(version.content || '')
    }
    viewingVersion.value = true
  } catch (error) {
    ElMessage.error('加载版本失败')
  }
}

// 获取版本标签文本
const getVersionLabel = (version) => {
  if (!version) return '未知版本'
  if (version.isEditing) return `编辑中 - ${version.creatorName || '未知'} (${formatDateTime(version.createdAt)})`
  if (version.isCurrent) return `当前版本 - ${version.creatorName || '未知'} (${formatDateTime(version.createdAt)})`
  return `版本 ${version.versionNumber} - ${version.creatorName || '未知'} (${formatDateTime(version.createdAt)})`
}

const exitVersionView = () => {
  viewingVersion.value = false
  currentVersion.value = null
  renderedVersionContent.value = ''
}

const goToList = () => {
  router.push('/docs')
}

const editDocument = () => {
  // 打开编辑对话框
  editingDocument.value = {
    id: document.value.id,
    title: document.value.title,
    content: document.value.content || '',
    categoryId: document.value.categoryId,
    isPublic: document.value.isPublic,
    isTop: document.value.isTop
  }

  // 更新预览
  if (md.value) {
    renderedEditContent.value = md.value.render(document.value.content || '')
  }

  showEditDialog.value = true
}

// 保存编辑的文档
const saveEditedDocument = async () => {
  if (!editingDocument.value.title) {
    ElMessage.warning('请输入文档标题')
    return
  }
  if (!editingDocument.value.content) {
    ElMessage.warning('请输入文档内容')
    return
  }
  if (!editingDocument.value.categoryId) {
    ElMessage.warning('请选择文档分类')
    return
  }

  saving.value = true
  try {
    await docAPI.updateDocument(editingDocument.value.id, editingDocument.value)
    ElMessage.success('更新成功')
    showEditDialog.value = false

    // 重新加载文档
    await loadDocument()
    await loadVersions()
  } catch (error) {
    ElMessage.error('更新失败')
  } finally {
    saving.value = false
  }
}

// 更新编辑预览
const updateEditPreview = () => {
  if (md.value) {
    renderedEditContent.value = md.value.render(editingDocument.value.content || '')
  }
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
    const text = editingDocument.value.content

    // 插入 2 个空格
    const newText = text.substring(0, start) + '  ' + text.substring(end)
    editingDocument.value.content = newText

    // 恢复焦点并设置光标位置
    setTimeout(() => {
      textarea.focus()
      textarea.setSelectionRange(start + 2, start + 2)
    }, 0)
    updateEditPreview()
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
    const text = editingDocument.value.content
    const lineStart = text.lastIndexOf('\n', start - 1) + 1
    const lineEnd = text.indexOf('\n', start)
    const line = text.substring(lineStart, lineEnd === -1 ? text.length : lineEnd)

    // 移除行首现有的标题格式
    let newLine = line.replace(/^#{1,6}\s*/, '')

    // 添加新的标题格式
    newLine = '#'.repeat(level) + ' ' + newLine

    const newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd === -1 ? text.length : lineEnd)
    editingDocument.value.content = newText
    updateEditPreview()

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
    const text = editingDocument.value.content
    const lineStart = text.lastIndexOf('\n', start - 1) + 1
    const lineEnd = text.indexOf('\n', start)
    const line = text.substring(lineStart, lineEnd === -1 ? text.length : lineEnd)

    // 如果行首有#，清除它
    const newLine = line.replace(/^#{1,6}\s*/, '')
    const newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd === -1 ? text.length : lineEnd)
    editingDocument.value.content = newText
    updateEditPreview()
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
  const text = editingDocument.value.content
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

  editingDocument.value.content = newText
  updateEditPreview()

  // 设置光标位置
  setTimeout(() => {
    textarea.focus()
    textarea.setSelectionRange(cursorPosition, cursorPosition)
  }, 0)
}

// 插入表格
const insertTable = () => {
  const table = `
| 列1 | 列2 | 列3 |
|-----|-----|-----|
| 内容1 | 内容2 | 内容3 |
| 内容4 | 内容5 | 内容6 |
`
  insertMarkdown(table)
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
    const text = editingDocument.value.content

    // 在光标位置插入上传中的提示
    const placeholder = `![上传中...](${Date.now()})`
    editingDocument.value.content = text.substring(0, start) + placeholder + text.substring(end)

    try {
      // 上传图片
      const res = await fileAPI.uploadImage(imageFile)
      if (res.code === 200) {
        // 替换为实际的图片 URL
        const imageMarkdown = `![图片](${res.data.url})`
        editingDocument.value.content = editingDocument.value.content.replace(placeholder, imageMarkdown)
        updateEditPreview()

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
      editingDocument.value.content = editingDocument.value.content.replace(placeholder, '')
      updateEditPreview()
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
    const currentText = editingDocument.value.content

    // 过滤掉所有 file:// 协议的链接
    const cleanedText = textData.replace(/!\[([^\]]*)\]\(file:\/\/[^\)]+\)/gi, '')
                               .replace(/\[([^\]]+)\]\(file:\/\/[^\)]+\)/gi, '$1')

    // 插入清理后的文本
    const newText = currentText.substring(0, start) + cleanedText + currentText.substring(end)
    editingDocument.value.content = newText

    // 更新预览
    updateEditPreview()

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

// 删除文档
const deleteDocument = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文档吗？删除后无法恢复！', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await docAPI.deleteDocument(route.params.id)
    ElMessage.success('删除成功')
    router.push('/docs')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

const formatDateTime = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}
</script>

<style scoped lang="scss">
/**
 * Document Detail Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.document-detail {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px;
  min-height: calc(100vh - 100px);
  background: transparent;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.header {
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: center;
  gap: 24px;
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
    font-size: 26px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0;
    text-align: center;
  }

  .header-actions {
    display: flex;
    gap: 12px;

    .el-button {
      font-weight: 600;
      border-radius: 20px;
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.2);
      transition: all 0.3s ease;

      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 4px 12px rgba(201, 169, 98, 0.3);
      }
    }
  }
}

.vote-section {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 16px;
  padding: 24px 32px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);
  margin-bottom: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;

  .vote-buttons {
    display: flex;
    gap: 24px;

    .vote-btn {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 12px 24px;
      border: 1px solid var(--scholarly-border);
      border-radius: 25px;
      background: #fff;
      cursor: pointer;
      transition: all 0.3s ease;
      user-select: none;

      &:hover {
        border-color: var(--scholarly-gold);
        background: var(--scholarly-gold-soft);
        transform: translateY(-2px);
      }

      &.active {
        border-color: var(--scholarly-gold);
        background: var(--scholarly-gold-soft);
        box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

        .vote-icon {
          transform: scale(1.2);
        }
      }

      .vote-icon {
        font-size: 24px;
        transition: transform 0.3s ease;
      }

      .vote-label {
        font-size: 15px;
        font-weight: 600;
        color: var(--scholarly-ink);
      }

      .vote-count {
        font-size: 14px;
        font-weight: 600;
        color: var(--scholarly-gold);
        background: #fff;
        padding: 3px 10px;
        border-radius: 12px;
        min-width: 30px;
        text-align: center;
      }
    }
  }

  .vote-hint {
    font-size: 14px;
    color: var(--vp-c-text-3);
    font-style: italic;
  }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 48px;
  box-shadow: var(--scholarly-shadow);
  border: 1px solid var(--scholarly-border);

  &.version-view {
    border: 2px solid #e6a23c;
  }
}

.version-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--scholarly-border);
}

.meta {
  display: flex;
  gap: 24px;
  padding-bottom: 24px;
  margin-bottom: 24px;
  border-bottom: 1px solid var(--scholarly-border);
  color: var(--vp-c-text-3);
  font-size: 14px;
  flex-wrap: wrap;
  align-items: center;

  .author-info {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 6px 14px;
    background: var(--scholarly-gold-soft);
    border-radius: 20px;
    border: 1px solid rgba(201, 169, 98, 0.2);
    transition: all 0.3s ease;

    &:hover {
      background: rgba(201, 169, 98, 0.2);
      transform: translateY(-1px);
    }

    .author-name {
      font-weight: 600;
      color: var(--scholarly-gold);
      font-size: 14px;
    }
  }

  span {
    display: flex;
    align-items: center;
    gap: 6px;
    transition: color 0.3s ease;

    &:hover {
      color: var(--scholarly-gold);
    }

    .el-icon {
      font-size: 16px;
    }
  }
}

.markdown-body {
  color: #333;
  line-height: 1.8;

  // 保留换行和空格
  :deep(*) {
    white-space: pre-wrap;
  }

  // 图片自适应大小，避免超出容器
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

  :deep(h1),
  :deep(h2),
  :deep(h3) {
    margin-top: 36px;
    margin-bottom: 18px;
    color: #333;
    font-weight: 700;
  }

  :deep(h1) {
    font-size: 2em;
    padding-bottom: 12px;
    border-bottom: 3px solid #667eea;
  }

  :deep(h2) {
    font-size: 1.5em;
    padding-bottom: 10px;
    border-bottom: 2px solid #e8e8e8;
  }

  :deep(p) {
    margin-bottom: 16px;
    font-size: 16px;
  }

  :deep(code) {
    background: linear-gradient(135deg, #f5f7fa 0%, #e8eef5 100%);
    padding: 3px 8px;
    border-radius: 6px;
    font-size: 14px;
    border: 1px solid #e8e8e8;
  }

  :deep(pre) {
    background: #282c34;
    color: #abb2bf;
    padding: 20px;
    border-radius: 12px;
    overflow-x: auto;
    margin-bottom: 20px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);

    code {
      background: transparent;
      border: none;
      padding: 0;
      color: inherit;
    }
  }

  // 列表样式（使用 !important 覆盖全局样式）
  :deep(ul),
  :deep(ol) {
    margin: 18px 0 !important;
    padding-left: 32px !important;
    list-style-position: outside !important;
  }

  :deep(ul) {
    list-style-type: disc !important;
  }

  :deep(ol) {
    list-style-type: decimal !important;
  }

  :deep(li) {
    margin-bottom: 10px !important;
    line-height: 1.8;

    > p {
      margin: 0;
    }
  }

  // 嵌套列表样式
  :deep(ul ul) {
    list-style-type: circle !important;
    margin: 10px 0 !important;
  }

  :deep(ul ul ul) {
    list-style-type: square !important;
  }

  // 表格样式
  :deep(table) {
    width: 100%;
    border-collapse: collapse;
    margin: 20px 0;
    font-size: 14px;
  }

  :deep(th),
  :deep(td) {
    border: 1px solid #ddd;
    padding: 12px 15px;
    text-align: left;
  }

  :deep(th) {
    background-color: #f5f7fa;
    font-weight: 600;
    color: #333;
  }

  :deep(tr) {
    &:hover {
      background-color: #f9f9f9;
    }

    &:nth-child(even) {
      background-color: #fafafa;
    }
  }

  :deep(thead tr) {
    background-color: #f5f7fa;

    &:hover {
      background-color: #f5f7fa;
    }
  }
}

.comments-section {
  background: #fff;
  border-radius: 16px;
  padding: 36px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
  margin-top: 24px;

  .comments-header {
    margin-bottom: 24px;
    padding-bottom: 16px;
    border-bottom: 2px solid #f0f0f0;

    h3 {
      font-size: 20px;
      color: #333;
      margin: 0;
      font-weight: 700;
    }
  }

  .comment-input-wrapper {
    margin-bottom: 32px;
    padding: 24px;
    background: linear-gradient(135deg, #f8f9fa 0%, #e9ecef 100%);
    border-radius: 12px;
    border: 1px solid #e8e8e8;

    .comment-actions {
      margin-top: 12px;
      display: flex;
      justify-content: flex-end;

      .el-button {
        font-weight: 600;
        padding: 10px 24px;
        border-radius: 8px;
      }
    }
  }

  .comments-list {
    .comment-item {
      display: flex;
      gap: 16px;
      padding: 20px 0;
      border-bottom: 1px solid #f0f0f0;
      position: relative;
      transition: background 0.3s ease;

      &:hover {
        background: #fafbfc;
        margin: 0 -24px;
        padding: 20px 24px;
        border-radius: 8px;
      }

      &:last-child {
        border-bottom: none;
      }

      .comment-content {
        flex: 1;

        .comment-header {
          display: flex;
          align-items: center;
          gap: 12px;
          margin-bottom: 10px;

          .comment-author {
            font-weight: 600;
            color: #333;
            font-size: 15px;
          }

          .comment-time {
            font-size: 13px;
            color: #999;
          }
        }

        .comment-text {
          color: #555;
          line-height: 1.7;
          font-size: 15px;
        }
      }

      .delete-comment-icon {
        position: absolute;
        top: 20px;
        right: 0;
        cursor: pointer;
        color: #999;
        font-size: 18px;
        transition: all 0.3s ease;

        &:hover {
          color: #f56c6c;
          transform: scale(1.1);
        }
      }
    }
  }
}

.version-item {
  .version-header {
    border-bottom: none;
    margin-bottom: 10px;
    padding-bottom: 10px;
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .editor-name {
    color: #409eff;
    font-size: 14px;
    display: flex;
    align-items: center;
    gap: 4px;

    .el-icon {
      font-size: 16px;
    }
  }

  .version-diff {
    margin: 8px 0;
    padding: 8px 12px;
    background: #f0f9ff;
    border-left: 3px solid #409eff;
    border-radius: 4px;
    font-size: 13px;
    color: #666;
    line-height: 1.6;
    display: flex;
    align-items: center;
    gap: 6px;

    .el-icon {
      color: #409eff;
      font-size: 14px;
      flex-shrink: 0;
    }
  }

  .change-log {
    margin-left: 0;
    color: #666;
    font-style: italic;
    font-size: 13px;
  }

  .version-actions {
    display: flex;
    gap: 10px;
  }
}

:deep(.version-dialog) {
  .el-timeline-item__timestamp {
    color: #999;
    font-size: 13px;
  }
}

.version-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 15px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: #fff;

  .toolbar-info {
    .version-count {
      font-size: 15px;
      font-weight: 600;
    }
  }

  .el-button {
    &:disabled {
      opacity: 0.5;
    }
  }
}

// 版本对比对话框样式
.compare-dialog {
  :deep(.el-dialog__body) {
    padding: 20px;
    height: calc(100vh - 120px);
    overflow-y: auto;
  }

  .compare-controls {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    padding: 15px 20px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border-radius: 8px;

    .compare-selectors {
      display: flex;
      gap: 20px;

      .selector-item {
        display: flex;
        align-items: center;
        gap: 10px;

        label {
          font-weight: 600;
          color: #fff;
          white-space: nowrap;
        }
      }
    }

    .compare-stats {
      display: flex;
      gap: 10px;
    }
  }

  .compare-container {
    display: grid;
    grid-template-columns: 1fr 1fr 1fr;
    gap: 20px;
    height: calc(100vh - 300px);
    min-height: 600px;

    .version-preview {
      display: flex;
      flex-direction: column;
      border: 1px solid #e8e8e8;
      border-radius: 8px;
      overflow: hidden;
      background: #fff;

      .preview-header {
        padding: 12px 15px;
        background: #f5f7fa;
        border-bottom: 1px solid #e8e8e8;
        display: flex;
        align-items: center;
        gap: 10px;

        .version-tag {
          font-weight: 600;
          font-size: 14px;
          color: #333;
        }

        .version-author {
          font-size: 13px;
          color: #666;
        }
      }

      .preview-content {
        flex: 1;
        padding: 20px;
        overflow-y: auto;
      }
    }

    .diff-container {
      display: flex;
      flex-direction: column;
      border: 2px solid #e8e8e8;
      border-radius: 8px;
      overflow: hidden;
      background: #fff;

      .preview-header {
        padding: 12px 15px;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        border-bottom: 2px solid #e8e8e8;
        font-weight: 600;
        font-size: 14px;
        color: #fff;
      }

      .diff-view {
        flex: 1;
        padding: 20px;
        overflow-y: auto;
        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
        font-size: 13px;
        line-height: 1.6;
        white-space: pre-wrap;
        word-break: break-all;
        background: #fafafa;

        .diff-part {
          display: inline;

          &.diff-added {
            background-color: #e6ffed;
            color: #24292e;
            padding: 2px 0;
          }

          &.diff-removed {
            background-color: #ffeef0;
            color: #24292e;
            text-decoration: line-through;
            padding: 2px 0;
          }

          &.diff-unchanged {
            color: #24292e;
          }
        }
      }
    }
  }
}

// 编辑文档对话框样式
.edit-document-dialog {
  :deep(.el-dialog__body) {
    padding: 20px;
    padding-top: 10px;
    height: calc(100vh - 120px);
    overflow-y: auto;
  }

  :deep(.el-form) {
    .el-form-item {
      margin-bottom: 18px;
    }

    // 让编辑器容器的 form-item 占据全部宽度
    .el-form-item__content {
      width: 100%;
    }
  }

  // 工具栏样式 - 与新建文档页面一致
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

      .theme-toggle-wrapper {
        margin-left: auto;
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

  // 编辑器容器样式 - 与新建文档页面一致
  .markdown-editor-container {
    display: flex;
    gap: 24px;
    height: calc(100vh - 320px);
    min-height: 750px;
    border: none;
    border-radius: 0;
    overflow: hidden;
    width: 100%;
    background: transparent;

    .editor-pane {
      flex: 1;
      display: flex;
      flex-direction: column;
      border: 2px solid #e8e8e8;
      border-radius: 16px;
      overflow: hidden;
      min-width: 0;
      background: #fff;
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
      transition: box-shadow 0.3s ease;
      position: relative;

      &:hover {
        box-shadow: 0 6px 25px rgba(0, 0, 0, 0.1);
      }

      .pane-header {
        padding: 16px 24px;
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        border-bottom: none;
        font-weight: 700;
        font-size: 16px;
        color: #fff;
        flex-shrink: 0;
        letter-spacing: 1px;
        box-shadow: 0 2px 10px rgba(102, 126, 234, 0.3);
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
      border: 2px solid #e8e8e8;
      border-radius: 16px;
      overflow: hidden;
      min-width: 0;
      background: #fff;
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
      transition: box-shadow 0.3s ease;

      &:hover {
        box-shadow: 0 6px 25px rgba(0, 0, 0, 0.1);
      }

      .pane-header {
        padding: 16px 24px;
        background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
        border-bottom: none;
        font-weight: 700;
        font-size: 16px;
        color: #fff;
        flex-shrink: 0;
        letter-spacing: 1px;
        box-shadow: 0 2px 10px rgba(240, 147, 251, 0.3);
      }

      .preview-content {
        flex: 1;
        padding: 28px;
        overflow-y: auto;
        background: #fff;
      }
    }
  }
}

.dialog-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);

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

:deep(.edit-document-dialog) {
  .el-dialog__header {
    padding: 0;
    margin: 0;
    background: transparent;
  }

  .el-dialog__body {
    padding-top: 24px;
    padding-bottom: 35px;
    max-height: calc(100vh - 150px);
    overflow-y: auto;
  }

  .el-form {
    .el-form-item {
      margin-bottom: 18px;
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

      // 选中文本样式
      &::selection {
        background: #264F78;
        color: #FFF;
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

      // 标题 - 明亮的颜色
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

      // 段落
      :deep(p) {
        color: #D4D4D4;
      }

      // 行内代码 - VS Code 风格
      :deep(code) {
        background: #1E1E1E;
        color: #D7BA7D;
        border: 1px solid #3E3E42;
      }

      // 代码块
      :deep(pre) {
        background: #1E1E1E;
        border: 1px solid #3E3E42;

        code {
          background: transparent;
          color: #D4D4D4;
        }
      }

      // 引用
      :deep(blockquote) {
        border-left-color: #6B8E23;
        color: #808080;
        background: rgba(107, 142, 35, 0.1);
      }

      // 表格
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

      // 链接 - Typora 蓝色
      :deep(a) {
        color: #4A90E2;

        &:hover {
          color: #5DA3F0;
          text-decoration: underline;
        }
      }

      // 列表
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

      // 分隔线
      :deep(hr) {
        border-color: #3E3E42;
      }

      // 强调
      :deep(strong) {
        color: #E8E8E8;
        font-weight: 600;
      }

      :deep(em) {
        color: #DCDCDC;
      }

      // 图片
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

      // 删除线
      :deep(del),
      :deep(s) {
        color: #808080;
      }

      // 任务列表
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
</style>

<template>
  <div class="document-detail">
    <div class="header">
      <el-button @click="$router.back()" circle>
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <h1>{{ document.title }}</h1>
    </div>

    <div class="content">
      <div class="meta">
        <span><el-icon><View /></el-icon> {{ document.viewCount }}</span>
        <span><el-icon><Clock /></el-icon> {{ formatDate(document.createdAt) }}</span>
      </div>

      <div class="markdown-body" v-html="renderedContent"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { docAPI } from '@/api'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'

const route = useRoute()
const document = ref({})
const renderedContent = ref('')

const md = new MarkdownIt({
  highlight: function (str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return hljs.highlight(str, { language: lang }).value
      } catch (__) {}
    }
    return ''
  }
})

onMounted(async () => {
  const id = route.params.id
  const res = await docAPI.getDocument(id)
  document.value = res.data
  renderedContent.value = md.render(document.value.content)
})

const formatDate = (date) => {
  return new Date(date).toLocaleDateString('zh-CN')
}
</script>

<style scoped lang="scss">
.document-detail {
  max-width: 900px;
  margin: 0 auto;
  padding: 30px;
}

.header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 30px;

  h1 {
    font-size: 28px;
    color: #333;
  }
}

.content {
  background: #fff;
  border-radius: 12px;
  padding: 40px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.meta {
  display: flex;
  gap: 30px;
  padding-bottom: 20px;
  margin-bottom: 20px;
  border-bottom: 1px solid #eee;
  color: #999;

  span {
    display: flex;
    align-items: center;
    gap: 5px;
  }
}

.markdown-body {
  color: #333;
  line-height: 1.8;

  :deep(h1),
  :deep(h2),
  :deep(h3) {
    margin-top: 30px;
    margin-bottom: 15px;
    color: #333;
  }

  :deep(p) {
    margin-bottom: 15px;
  }

  :deep(code) {
    background: #f5f5f5;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 14px;
  }

  :deep(pre) {
    background: #f5f5f5;
    padding: 15px;
    border-radius: 8px;
    overflow-x: auto;
    margin-bottom: 15px;
  }
}
</style>

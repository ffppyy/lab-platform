<template>
  <div class="treehole-page">
    <div class="header">
      <h1>匿名树洞</h1>
      <el-button type="primary" @click="showPublishDialog = true">
        <el-icon><Plus /></el-icon>
        发布
      </el-button>
    </div>

    <div class="content">
      <!-- 类型筛选 -->
      <div class="filter-bar">
        <el-radio-group v-model="type" @change="fetchPosts">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="question">提问</el-radio-button>
          <el-radio-button label="venting">吐槽</el-radio-button>
          <el-radio-button label="suggestion">建议</el-radio-button>
        </el-radio-group>

        <el-radio-group v-model="sortBy" @change="fetchPosts">
          <el-radio-button label="time">按时间</el-radio-button>
          <el-radio-button label="hot">按热度</el-radio-button>
        </el-radio-group>
      </div>

      <div v-loading="loading" class="posts">
        <div
          v-for="post in posts"
          :key="post.id"
          class="post-card"
        >
          <div class="post-type">
            <el-tag :type="getTypeColor(post.type)">
              {{ getTypeName(post.type) }}
            </el-tag>
          </div>

          <div class="post-content">
            {{ post.content }}
          </div>

          <div class="post-actions">
            <span @click="handleVote(post.id, 1)">
              <el-icon><Select /></el-icon>
              {{ post.upvoteCount }}
            </span>
            <span @click="handleVote(post.id, 2)">
              <el-icon><CloseBold /></el-icon>
              {{ post.downvoteCount }}
            </span>
            <span>
              <el-icon><ChatDotRound /></el-icon>
              {{ post.commentCount }}
            </span>
            <span @click="handleReport(post.id)">
              <el-icon><Warning /></el-icon>
              举报
            </span>
          </div>
        </div>
      </div>

      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchPosts"
      />
    </div>

    <!-- 发布对话框 -->
    <el-dialog v-model="showPublishDialog" title="发布帖子" width="600px">
      <el-form :model="publishForm" label-width="80px">
        <el-form-item label="类型">
          <el-radio-group v-model="publishForm.type">
            <el-radio label="question">提问</el-radio>
            <el-radio label="venting">吐槽</el-radio>
            <el-radio label="suggestion">建议</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="6"
            placeholder="请输入内容..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPublishDialog = false">取消</el-button>
        <el-button type="primary" @click="handlePublish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { treeHoleAPI } from '@/api'
import { ElMessage } from 'element-plus'

const posts = ref([])
const loading = ref(false)
const type = ref('')
const sortBy = ref('time')
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const showPublishDialog = ref(false)

const publishForm = ref({
  type: 'question',
  content: ''
})

onMounted(() => {
  fetchPosts()
})

const fetchPosts = async () => {
  loading.value = true
  try {
    const res = await treeHoleAPI.getPosts({
      type: type.value,
      sortBy: sortBy.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    console.log('匿名树洞响应：', res)
    if (res && res.data) {
      posts.value = res.data.records || []
      total.value = res.data.total || 0
    } else {
      posts.value = []
      total.value = 0
    }
  } catch (error) {
    console.error('获取匿名树洞失败：', error)
    ElMessage.error('获取帖子列表失败')
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handlePublish = async () => {
  if (!publishForm.value.content) {
    ElMessage.warning('请输入内容')
    return
  }

  try {
    await treeHoleAPI.publishPost(publishForm.value)
    ElMessage.success('发布成功')
    showPublishDialog.value = false
    publishForm.value = { type: 'question', content: '' }
    fetchPosts()
  } catch (error) {
    ElMessage.error('发布失败')
  }
}

const handleVote = async (id, voteType) => {
  try {
    await treeHoleAPI.vote(id, voteType)
    ElMessage.success('投票成功')
    fetchPosts()
  } catch (error) {
    ElMessage.error('投票失败')
  }
}

const handleReport = async (id) => {
  try {
    await treeHoleAPI.report(id)
    ElMessage.success('举报成功')
  } catch (error) {
    ElMessage.error('举报失败')
  }
}

const getTypeName = (type) => {
  const map = {
    question: '提问',
    venting: '吐槽',
    suggestion: '建议'
  }
  return map[type] || type
}

const getTypeColor = (type) => {
  const map = {
    question: 'primary',
    venting: 'warning',
    suggestion: 'success'
  }
  return map[type] || 'info'
}
</script>

<style scoped lang="scss">
.treehole-page {
  padding: 30px;
  max-width: 900px;
  margin: 0 auto;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;

  h1 {
    font-size: 28px;
    color: #333;
  }
}

.content {
  background: #fff;
  border-radius: 12px;
  padding: 30px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.posts {
  .post-card {
    padding: 20px;
    border-bottom: 1px solid #eee;

    &:last-child {
      border-bottom: none;
    }
  }

  .post-type {
    margin-bottom: 10px;
  }

  .post-content {
    color: #333;
    line-height: 1.8;
    margin-bottom: 15px;
    white-space: pre-wrap;
  }

  .post-actions {
    display: flex;
    gap: 30px;
    color: #999;

    span {
      display: flex;
      align-items: center;
      gap: 5px;
      cursor: pointer;
      transition: color 0.3s ease;

      &:hover {
        color: #409eff;
      }
    }
  }
}

.el-pagination {
  margin-top: 30px;
  justify-content: center;
}
</style>

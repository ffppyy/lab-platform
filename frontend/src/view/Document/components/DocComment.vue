<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { documentAPI } from '@/api/Document'
import { useUserStore } from '@/stores/User'
import type { DocumentComment } from '@/types/Document'
import moment from 'moment'

const props = defineProps<{
  documentId: number
}>()

const userStore = useUserStore()

// 评论列表
const comments = ref<DocumentComment[]>([])
const loading = ref(false)

// 新评论内容
const newComment = ref('')
const submitting = ref(false)

// 加载评论
const loadComments = async () => {
  loading.value = true
  try {
    const res = await documentAPI.getComments(props.documentId)
    if (res.code === 200) {
      comments.value = res.data || []
    }
  } catch (error) {
    console.error('加载评论失败:', error)
  } finally {
    loading.value = false
  }
}

// 发表评论
const submitComment = async () => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请先登录')
    return
  }

  const content = newComment.value.trim()
  if (!content) {
    ElMessage.warning('请输入评论内容')
    return
  }

  if (content.length > 500) {
    ElMessage.warning('评论内容不能超过500字')
    return
  }

  submitting.value = true
  try {
    const res = await documentAPI.addComment(props.documentId, content)
    if (res.code === 200) {
      ElMessage.success('评论发表成功')
      newComment.value = ''
      // 重新加载评论
      await loadComments()
    }
  } catch (error) {
    console.error('发表评论失败:', error)
    ElMessage.error('发表评论失败')
  } finally {
    submitting.value = false
  }
}

// 删除评论
const deleteComment = async (commentId: number) => {
  try {
    const res = await documentAPI.deleteComment(props.documentId, commentId)
    if (res.code === 200) {
      ElMessage.success('已删除')
      await loadComments()
    }
  } catch (error) {
    console.error('删除评论失败:', error)
    ElMessage.error('删除失败')
  }
}

// 初始化
onMounted(() => {
  loadComments()
})
</script>

<template>
  <div class="doc-comment">
    <!-- 标题 -->
    <div class="comment-header">
      <span class="title">评论区</span>
      <span class="count">{{ comments.length }} 条评论</span>
    </div>

    <!-- 评论输入框 -->
    <div class="comment-input" v-if="userStore.isLoggedIn()">
      <div class="user-info">
        <img
          :src="userStore.userInfo?.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userStore.userInfo?.username}`"
          class="avatar"
        />
        <span class="name">{{ userStore.userInfo?.realName || userStore.userInfo?.nickname || userStore.userInfo?.username }}</span>
      </div>
      <el-input
        v-model="newComment"
        type="textarea"
        :rows="3"
        placeholder="写下你的评论..."
        maxlength="500"
        show-word-limit
      />
      <div class="submit-row">
        <el-button type="primary" @click="submitComment" :loading="submitting">
          发表评论
        </el-button>
      </div>
    </div>

    <!-- 未登录提示 -->
    <div class="login-tip" v-else>
      <span>登录后即可发表评论</span>
    </div>

    <!-- 评论列表 -->
    <div class="comment-list" v-loading="loading">
      <template v-if="comments.length > 0">
        <div class="comment-item" v-for="comment in comments" :key="comment.id">
          <img
            :src="comment.userAvatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${comment.userName}`"
            class="avatar"
          />
          <div class="comment-body">
            <div class="comment-meta">
              <span class="name">{{ comment.userName }}</span>
              <span class="time">{{ moment(comment.createdAt).format('YYYY-MM-DD HH:mm') }}</span>
              <a
                class="delete"
                v-if="userStore.userInfo?.id === comment.userId"
                @click="deleteComment(comment.id)"
              >删除</a>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <div class="empty" v-if="!loading && comments.length === 0">
        <span>暂无评论，来发表第一条评论吧~</span>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.doc-comment {
  margin-top: 50px;
  padding-top: 30px;
  border-top: 1px dashed $borderColor;

  // 标题
  .comment-header {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 20px;

    .title {
      font-size: 18px;
      font-weight: 600;
      color: $textColor;
    }

    .count {
      font-size: 13px;
      color: #999;
    }
  }

  // 评论输入框
  .comment-input {
    margin-bottom: 30px;
    padding: 20px;
    background: #f9fafb;
    border-radius: $round;

    .user-info {
      display: flex;
      align-items: center;
      gap: 10px;
      margin-bottom: 15px;

      .avatar {
        width: 32px;
        height: 32px;
        border-radius: 50%;
      }

      .name {
        font-size: 14px;
        font-weight: 500;
        color: $textColor;
      }
    }

    :deep(.el-textarea__inner) {
      background: #fff;
      border-radius: $round;
    }

    .submit-row {
      display: flex;
      justify-content: flex-end;
      margin-top: 15px;
    }
  }

  // 未登录提示
  .login-tip {
    padding: 30px;
    text-align: center;
    color: #999;
    background: #f9fafb;
    border-radius: $round;
    margin-bottom: 30px;
  }

  // 评论列表
  .comment-list {
    min-height: 100px;

    .comment-item {
      display: flex;
      gap: 15px;
      padding: 20px 0;
      border-bottom: 1px solid #f0f0f0;

      &:last-child {
        border-bottom: none;
      }

      .avatar {
        width: 40px;
        height: 40px;
        border-radius: 50%;
        flex-shrink: 0;
      }

      .comment-body {
        flex: 1;

        .comment-meta {
          display: flex;
          align-items: center;
          gap: 10px;
          margin-bottom: 8px;

          .name {
            font-size: 14px;
            font-weight: 500;
            color: $textColor;
          }

          .time {
            font-size: 12px;
            color: #999;
          }

          .delete {
            margin-left: auto;
            font-size: 12px;
            color: #999;
            cursor: pointer;

            &:hover {
              color: #ef4444;
            }
          }
        }

        .comment-content {
          font-size: 14px;
          line-height: 1.6;
          color: #555;
          word-break: break-word;
        }
      }
    }

    .empty {
      padding: 40px;
      text-align: center;
      color: #999;
      font-size: 14px;
    }
  }
}
</style>

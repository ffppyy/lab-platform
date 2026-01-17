<template>
  <div class="notifications-page">
    <div class="header">
      <h1>消息通知</h1>
      <el-button v-if="unreadCount > 0" type="primary" @click="markAllRead">
        全部已读
      </el-button>
    </div>

    <div class="content">
      <div v-loading="loading" class="notifications-list">
        <div v-if="notifications.length === 0" class="empty-state">
          <el-icon class="icon"><Bell /></el-icon>
          <p>暂无消息通知</p>
        </div>

        <div v-else>
          <div
            v-for="notification in notifications"
            :key="notification.id"
            class="notification-item"
            :class="{ unread: !notification.isRead }"
            @click="handleNotificationClick(notification)"
          >
            <div class="notification-avatar">
              <el-avatar
                v-if="notification.senderAvatar"
                :size="50"
                :src="notification.senderAvatar"
              />
              <el-icon v-else class="system-icon" :size="30"><Bell /></el-icon>
            </div>

            <div class="notification-content">
              <div class="notification-header">
                <span class="notification-type">
                  <el-tag v-if="notification.type === 'like'" type="danger" size="small">
                    <el-icon><Star /></el-icon> 点赞
                  </el-tag>
                  <el-tag v-else-if="notification.type === 'reply'" type="primary" size="small">
                    <el-icon><ChatDotRound /></el-icon> 回复
                  </el-tag>
                  <el-tag v-else-if="notification.type === 'birthday'" type="success" size="small">
                    <el-icon><Calendar /></el-icon> 生日
                  </el-tag>
                </span>
                <span class="notification-time">{{ formatTime(notification.createdAt) }}</span>
              </div>

              <div class="notification-text">
                {{ notification.content }}
              </div>

              <div v-if="notification.sourceContent" class="notification-source">
                "{{ notification.sourceContent }}"
              </div>
            </div>

            <div class="notification-status">
              <div v-if="!notification.isRead" class="unread-dot"></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { notificationAPI } from '@/api'
import { useNotificationStore } from '@/store/notification'
import { ElMessage } from 'element-plus'
import { Bell, Star, ChatDotRound, Calendar } from '@element-plus/icons-vue'

const notificationStore = useNotificationStore()

const loading = ref(false)
const notifications = ref([])

// 从 store 获取未读数量
const unreadCount = computed(() => notificationStore.unreadCount)

onMounted(async () => {
  await fetchNotifications()
})

const fetchNotifications = async () => {
  loading.value = true
  try {
    const res = await notificationAPI.getNotifications()
    if (res.code === 200) {
      notifications.value = res.data || []
    }
  } catch (error) {
    ElMessage.error('获取通知失败')
  } finally {
    loading.value = false
  }
}

const handleNotificationClick = async (notification) => {
  if (!notification.isRead) {
    try {
      await notificationAPI.markAsRead(notification.id)
      notification.isRead = true
      // 立即更新store中的未读数量
      notificationStore.fetchUnreadCount()
    } catch (error) {
      console.error('标记已读失败', error)
    }
  }

  // 如果有来源内容，可以跳转到相应页面
  if (notification.sourceId && notification.sourceType) {
    // TODO: 实现跳转逻辑
    console.log('跳转到:', notification.sourceType, notification.sourceId)
  }
}

const markAllRead = async () => {
  try {
    await notificationAPI.markAllAsRead()
    notifications.value.forEach(n => n.isRead = true)
    // 立即清空store中的未读数量
    notificationStore.clearUnreadCount()
    ElMessage.success('已全部标记为已读')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const formatTime = (time) => {
  if (!time) return ''

  const date = new Date(time)
  const now = new Date()
  const diff = now - date

  // 小于1分钟
  if (diff < 60000) {
    return '刚刚'
  }

  // 小于1小时
  if (diff < 3600000) {
    const minutes = Math.floor(diff / 60000)
    return `${minutes}分钟前`
  }

  // 小于24小时
  if (diff < 86400000) {
    const hours = Math.floor(diff / 3600000)
    return `${hours}小时前`
  }

  // 小于7天
  if (diff < 604800000) {
    const days = Math.floor(diff / 86400000)
    return `${days}天前`
  }

  // 显示具体日期
  return `${date.getMonth() + 1}月${date.getDate()}日`
}
</script>

<style scoped lang="scss">
.notifications-page {
  padding: 35px;
  max-width: 900px;
  margin: 0 auto;
  animation: fadeIn 0.6s ease-out;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 35px;
  padding: 30px;
  background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
  border-radius: 20px;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);

  h1 {
    font-size: 32px;
    font-weight: 800;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    margin: 0;
  }

  .el-button {
    padding: 12px 24px;
    font-weight: 700;
  }
}

.content {
  background: linear-gradient(135deg, #fff 0%, #fafbfc 100%);
  border-radius: 20px;
  padding: 35px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

.notifications-list {
  min-height: 400px;
}

.empty-state {
  text-align: center;
  padding: 80px 20px;
  color: #999;

  .icon {
    font-size: 80px;
    margin-bottom: 20px;
    opacity: 0.5;
  }

  p {
    font-size: 18px;
    font-weight: 500;
  }
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 20px;
  border-bottom: 1px solid #f0f0f0;
  transition: all 0.3s ease;
  cursor: pointer;
  position: relative;

  &:last-child {
    border-bottom: none;
  }

  &:hover {
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.03) 0%, rgba(118, 75, 162, 0.03) 100%);
  }

  &.unread {
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
  }

  .notification-avatar {
    flex-shrink: 0;

    .system-icon {
      width: 50px;
      height: 50px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border-radius: 50%;
      color: #fff;
    }
  }

  .notification-content {
    flex: 1;
    min-width: 0;

    .notification-header {
      display: flex;
      align-items: center;
      gap: 10px;
      margin-bottom: 8px;

      .notification-type {
        .el-tag {
          display: inline-flex;
          align-items: center;
          gap: 4px;
        }
      }

      .notification-time {
        font-size: 12px;
        color: #999;
        margin-left: auto;
      }
    }

    .notification-text {
      font-size: 15px;
      color: #333;
      line-height: 1.6;
      margin-bottom: 6px;
      font-weight: 500;
    }

    .notification-source {
      font-size: 13px;
      color: #666;
      background: #f5f5f5;
      padding: 6px 10px;
      border-radius: 6px;
      display: inline-block;
      font-style: italic;
    }
  }

  .notification-status {
    flex-shrink: 0;
    padding-left: 10px;

    .unread-dot {
      width: 10px;
      height: 10px;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border-radius: 50%;
      box-shadow: 0 2px 8px rgba(102, 126, 234, 0.4);
    }
  }
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>

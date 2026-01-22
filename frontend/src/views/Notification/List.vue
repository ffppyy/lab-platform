<template>
  <div class="notifications-page">
    <div class="header">
      <h1>消息通知</h1>
      <div class="header-actions">
        <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="unread-badge">
          <span class="unread-text">{{ unreadCount }} 条未读</span>
        </el-badge>
        <el-button v-if="unreadCount > 0" type="primary" @click="markAllRead">
          <el-icon><Check /></el-icon>
          全部已读
        </el-button>
      </div>
    </div>

    <div class="content" v-loading="loading" element-loading-text="加载中...">
      <div class="notifications-list">
        <div v-if="notifications.length === 0 && !loading" class="empty-state">
          <div class="empty-icon">
            <el-icon><Bell /></el-icon>
          </div>
          <p class="empty-title">暂无消息通知</p>
          <p class="empty-desc">有新消息时会在这里显示</p>
        </div>

        <TransitionGroup name="notification" tag="div" v-else>
          <div
            v-for="notification in notifications"
            :key="notification.id"
            class="notification-item"
            :class="{ unread: !notification.isRead }"
            @click="handleNotificationClick(notification)"
          >
            <div class="notification-avatar">
              <el-avatar
                :size="50"
                :src="notification.senderAvatar"
                :style="'background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);'"
              >
                {{ getAvatarText(notification) }}
              </el-avatar>
              <div class="type-badge" :class="notification.type">
                <el-icon v-if="notification.type === 'like'"><Star /></el-icon>
                <el-icon v-else-if="notification.type === 'reply'"><ChatDotRound /></el-icon>
                <el-icon v-else-if="notification.type === 'birthday'"><Present /></el-icon>
                <el-icon v-else><Bell /></el-icon>
              </div>
            </div>

            <div class="notification-content">
              <div class="notification-header">
                <span class="sender-name">{{ notification.senderName || '系统通知' }}</span>
                <span class="notification-action">{{ getActionText(notification.type) }}</span>
                <span class="notification-time">{{ formatTime(notification.createdAt) }}</span>
              </div>

              <div class="notification-text">
                {{ notification.content }}
              </div>

              <div v-if="notification.sourceContent" class="notification-source">
                <el-icon><Document /></el-icon>
                <span>{{ notification.sourceContent }}</span>
              </div>
            </div>

            <div class="notification-status">
              <div v-if="!notification.isRead" class="unread-dot">
                <span class="dot-ring"></span>
              </div>
              <el-icon v-else class="read-icon"><Check /></el-icon>
            </div>
          </div>
        </TransitionGroup>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { notificationAPI } from '@/api'
import { useNotificationStore } from '@/store/notification'
import { ElMessage } from 'element-plus'
import { Bell, Star, ChatDotRound, Calendar, Check, Present, Document } from '@element-plus/icons-vue'

const notificationStore = useNotificationStore()

const getAvatarText = (notification) => {
  if (notification.senderName) {
    return notification.senderName.charAt(0)
  }
  return '系'
}

const getActionText = (type) => {
  const actionMap = {
    like: '赞了你的内容',
    reply: '回复了你',
    birthday: '生日祝福',
    comment: '评论了你',
    follow: '关注了你',
    mention: '提到了你'
  }
  return actionMap[type] || '发来通知'
}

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
/**
 * Notifications Page - Scholarly Elegance Style
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.notifications-page {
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
      content: '🔔';
      font-size: 26px;
    }
  }

  .header-actions {
    display: flex;
    align-items: center;
    gap: 20px;

    .unread-badge {
      .unread-text {
        font-size: 14px;
        color: var(--scholarly-gold);
        font-weight: 600;
      }
    }

    .el-button {
      padding: 12px 24px;
      font-weight: 600;
      border-radius: 20px;
      background: var(--scholarly-gold);
      border-color: var(--scholarly-gold);
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);
      display: flex;
      align-items: center;
      gap: 6px;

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

.notifications-list {
  min-height: 400px;
}

.empty-state {
  text-align: center;
  padding: 100px 20px;

  .empty-icon {
    width: 120px;
    height: 120px;
    margin: 0 auto 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(135deg, var(--scholarly-gold-soft), rgba(201, 169, 98, 0.05));
    border-radius: 50%;
    border: 2px dashed rgba(201, 169, 98, 0.3);

    .el-icon {
      font-size: 48px;
      color: var(--scholarly-gold);
      opacity: 0.6;
    }
  }

  .empty-title {
    font-family: var(--scholarly-serif);
    font-size: 20px;
    color: var(--scholarly-ink);
    margin-bottom: 8px;
  }

  .empty-desc {
    font-size: 14px;
    color: var(--vp-c-text-3);
  }
}

// 列表过渡动画
.notification-enter-active,
.notification-leave-active {
  transition: all 0.3s ease;
}

.notification-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.notification-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 24px;
  margin-bottom: 16px;
  background: linear-gradient(135deg, #fff, var(--scholarly-paper));
  border-radius: 16px;
  border: 1px solid var(--scholarly-border);
  transition: all 0.3s ease;
  cursor: pointer;
  position: relative;

  &:last-child {
    margin-bottom: 0;
  }

  &:hover {
    border-color: var(--scholarly-gold);
    box-shadow: 0 8px 32px rgba(201, 169, 98, 0.15);
    transform: translateY(-2px);
  }

  &.unread {
    border-left: 4px solid var(--scholarly-gold);
    background: linear-gradient(135deg, var(--scholarly-gold-soft), rgba(255,255,255,0.95));

    &::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 3px;
      background: linear-gradient(90deg, var(--scholarly-gold), transparent);
      border-radius: 16px 16px 0 0;
    }
  }

  .notification-avatar {
    flex-shrink: 0;
    position: relative;

    .el-avatar {
      border: 3px solid var(--scholarly-gold);
      box-shadow: 0 4px 12px rgba(201, 169, 98, 0.2);
    }

    .type-badge {
      position: absolute;
      bottom: -4px;
      right: -4px;
      width: 24px;
      height: 24px;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 50%;
      color: #fff;
      font-size: 12px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
      border: 2px solid #fff;

      &.like {
        background: linear-gradient(135deg, #e74c3c, #c0392b);
      }

      &.reply {
        background: linear-gradient(135deg, var(--scholarly-gold), #d4af37);
      }

      &.birthday {
        background: linear-gradient(135deg, #27ae60, #1e8449);
      }

      &.comment {
        background: linear-gradient(135deg, #3498db, #2980b9);
      }

      &.follow {
        background: linear-gradient(135deg, #9b59b6, #8e44ad);
      }

      &.mention {
        background: linear-gradient(135deg, #f39c12, #d68910);
      }
    }
  }

  .notification-content {
    flex: 1;
    min-width: 0;

    .notification-header {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px;
      margin-bottom: 10px;

      .sender-name {
        font-weight: 600;
        color: var(--scholarly-ink);
        font-size: 15px;
      }

      .notification-action {
        font-size: 14px;
        color: var(--vp-c-text-2);
      }

      .notification-time {
        font-size: 12px;
        color: var(--vp-c-text-3);
        margin-left: auto;
        white-space: nowrap;
      }
    }

    .notification-text {
      font-size: 15px;
      color: var(--scholarly-ink);
      line-height: 1.7;
      margin-bottom: 12px;
    }

    .notification-source {
      display: flex;
      align-items: flex-start;
      gap: 8px;
      font-size: 13px;
      color: var(--vp-c-text-2);
      background: var(--scholarly-paper);
      padding: 12px 16px;
      border-radius: 12px;
      border-left: 3px solid var(--scholarly-gold);

      .el-icon {
        flex-shrink: 0;
        margin-top: 2px;
        color: var(--scholarly-gold);
      }

      span {
        line-height: 1.6;
        overflow: hidden;
        text-overflow: ellipsis;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
      }
    }
  }

  .notification-status {
    flex-shrink: 0;
    width: 40px;
    display: flex;
    justify-content: center;
    padding-top: 4px;

    .unread-dot {
      position: relative;
      width: 12px;
      height: 12px;
      background: linear-gradient(135deg, var(--scholarly-gold) 0%, #d4af37 100%);
      border-radius: 50%;
      box-shadow: 0 2px 8px rgba(201, 169, 98, 0.4);

      .dot-ring {
        position: absolute;
        inset: -4px;
        border: 2px solid var(--scholarly-gold);
        border-radius: 50%;
        opacity: 0.3;
        animation: ring-pulse 2s infinite;
      }
    }

    .read-icon {
      color: var(--vp-c-text-3);
      font-size: 16px;
    }
  }
}

@keyframes ring-pulse {
  0%, 100% { transform: scale(1); opacity: 0.3; }
  50% { transform: scale(1.3); opacity: 0; }
}
</style>

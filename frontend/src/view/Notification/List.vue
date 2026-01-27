<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { notificationAPI } from '@/api/Notification'
import { useNotificationStore } from '@/stores/Notification'
import type { Notification, NotificationType } from '@/types/Notification'
import { randomImage } from '@/utils/RandomImage'
import {
  Star, ChatDotRound, User, Bell, Document,
  Check, Calendar, Reading, Promotion
} from '@element-plus/icons-vue'

// 图标映射
const iconComponents: Record<string, any> = {
  like: Star,
  reply: ChatDotRound,
  birthday: Calendar,
  comment: ChatDotRound,
  follow: User,
  mention: User,
  system: Bell,
  document: Document,
  publication: Reading,
  claim: Check,
  changelog: Promotion
}

const notificationStore = useNotificationStore()

const loading = ref(false)
const notifications = ref<Notification[]>([])

const unreadCount = computed(() => notificationStore.unreadCount)

const getActionText = (type: NotificationType): string => {
  const actionMap: Record<NotificationType, string> = {
    like: '赞了你的内容',
    reply: '回复了你',
    birthday: '生日祝福',
    comment: '评论了你的文章',
    follow: '关注了你',
    mention: '提到了你',
    system: '系统通知',
    document: '文档更新',
    publication: '论文更新',
    claim: '认领通知',
    changelog: '系统更新'
  }
  return actionMap[type] || '发送了一条通知'
}

const getAvatarText = (notification: Notification): string => {
  if (notification.senderName) {
    return notification.senderName.charAt(0).toUpperCase()
  }
  return 'S'
}

const getTypeIcon = (type: NotificationType) => {
  return iconComponents[type] || Bell
}

// 判断 content 是否是动作描述（与 actionText 重复）
const isActionContent = (notification: Notification): boolean => {
  if (!notification.content) return false
  // 如果 content 包含"赞了"、"回复了"、"评论了"等动作词，说明是动作描述
  const actionKeywords = ['赞了', '回复了', '评论了', '关注了', '提到了']
  return actionKeywords.some(keyword => notification.content.includes(keyword))
}

onMounted(async () => {
  await fetchNotifications()
})

const fetchNotifications = async () => {
  loading.value = true
  try {
    const res = await notificationAPI.getNotifications()
    if (res.code === 200) {
      // 后端直接返回列表，不是分页对象
      notifications.value = Array.isArray(res.data) ? res.data : (res.data?.result || [])
    }
  } catch (error) {
    ElMessage.error('加载通知失败')
  } finally {
    loading.value = false
  }
}

const router = useRouter()

const handleNotificationClick = async (notification: Notification) => {
  if (!notification.isRead) {
    try {
      await notificationAPI.markAsRead(notification.id)
      notification.isRead = true
      notificationStore.decrementUnread()
    } catch (error) {
      console.error('Failed to mark as read', error)
    }
  }

  // 根据 sourceType 跳转到对应页面
  if (notification.sourceType) {
    switch (notification.sourceType) {
      case 'changelog':
        router.push('/lab/changelog')
        break
      case 'moment':
        router.push('/lab/moments')
        break
      case 'document':
        if (notification.sourceId) {
          router.push(`/lab/docs/${notification.sourceId}`)
        }
        break
      case 'birthday':
        router.push('/lab/birthday')
        break
      default:
        console.log('Navigate to:', notification.sourceType, notification.sourceId)
    }
  }
}

const markAllRead = async () => {
  try {
    await notificationStore.markAllAsRead()
    notifications.value.forEach(n => n.isRead = true)
    ElMessage.success('已全部标记为已读')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const formatTime = (time: string): string => {
  if (!time) return ''

  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return `${date.getMonth() + 1}/${date.getDate()}`
}
</script>

<template>
  <Swiper :src="randomImage()">
    <div class="swiper-title">
      消息通知
      <span class="count" v-if="unreadCount > 0">{{ unreadCount }} 条未读</span>
    </div>
  </Swiper>

  <div class="main">
    <!-- Header -->
    <div class="header">
      <div class="header-left">
        <span class="title">全部消息</span>
      </div>
      <div class="header-right">
        <el-button v-if="unreadCount > 0" type="primary" size="small" @click="markAllRead">
            全部已读
        </el-button>
      </div>
    </div>

    <!-- Notification List -->
    <div class="list" v-loading="loading">
      <!-- Empty State -->
      <div v-if="notifications.length === 0 && !loading" class="empty">
        <el-icon class="empty-icon"><Bell /></el-icon>
        <p class="empty-title">暂无消息通知</p>
        <p class="empty-desc">新消息将会在这里显示</p>
      </div>

      <!-- Notification Items -->
      <TransitionGroup name="fade" tag="div">
        <div
          v-for="notification in notifications"
          :key="notification.id"
          class="item"
          :class="{ unread: !notification.isRead }"
          @click="handleNotificationClick(notification)"
        >
          <div class="avatar">
            <img v-if="notification.senderAvatar" :src="notification.senderAvatar" alt="">
            <span v-else class="avatar-text">{{ getAvatarText(notification) }}</span>
            <div class="type-badge" :class="notification.type">
              <el-icon><component :is="getTypeIcon(notification.type)" /></el-icon>
            </div>
          </div>

          <div class="content">
            <div class="content-header">
              <span class="sender">{{ notification.senderName || '系统' }}</span>
              <span class="action">{{ getActionText(notification.type) }}</span>
              <span class="time">{{ formatTime(notification.createdAt) }}</span>
            </div>

            <!-- 显示来源内容（原始动态/评论内容） -->
            <div v-if="notification.sourceContent" class="text quote">
              "{{ notification.sourceContent }}"
            </div>
            <!-- 如果没有来源内容，显示通知内容 -->
            <div v-else-if="notification.content && !isActionContent(notification)" class="text">
              {{ notification.content }}
            </div>
          </div>

          <div class="status">
            <span v-if="!notification.isRead" class="dot"></span>
            <el-icon v-else class="read-icon"><Check /></el-icon>
          </div>
        </div>
      </TransitionGroup>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import "@/styles/public.scss";

.swiper-title {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  background-color: rgba(0, 0, 0, 0.2);
  width: 100%;
  height: 100%;
  padding-bottom: 60px;
  color: #fff;
  font-size: 40px;
  text-shadow: 0 0.1875rem 0.5rem #1c1f21;

  .count {
    font-size: 16px;
    padding: 4px 12px;
    background-color: rgba(255, 255, 255, 0.2);
    border-radius: 20px;
    margin-left: 10px;
  }
}

.main {
  width: $w;
  margin: 0 auto;
  padding: 30px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 20px;
    border-bottom: 1px solid $borderColor;
    margin-bottom: 20px;
    transition: border $move;

    .header-left {
      .title {
        font-size: 18px;
        font-weight: 500;
        color: $textColor;
        transition: color $move;
      }
    }

    .header-right {
      .el-button {
        display: flex;
        align-items: center;
        gap: 5px;
        border-radius: 20px;

        .el-icon {
          font-size: 14px;
        }
      }
    }
  }

  .list {
    min-height: 400px;
  }

  .empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 100px 0;

    .empty-icon {
      font-size: 60px;
      margin-bottom: 20px;
      color: #ccc;
    }

    .empty-title {
      font-size: 18px;
      color: $textColor;
      margin-bottom: 10px;
      transition: color $move;
    }

    .empty-desc {
      font-size: 14px;
      color: #999;
    }
  }

  .item {
    display: flex;
    align-items: flex-start;
    gap: 15px;
    padding: 20px;
    margin-bottom: 15px;
    border: 1px solid $borderColor;
    border-radius: $round;
    background-color: #fff;
    cursor: pointer;
    transition: all $move;

    &:last-child {
      margin-bottom: 0;
    }

    &:hover {
      border-color: $color;
      box-shadow: $shadeColor;
    }

    &.unread {
      border-left: 3px solid $color;
      background-color: rgba(83, 157, 253, 0.03);
    }

    .avatar {
      position: relative;
      flex-shrink: 0;

      img {
        width: 50px;
        height: 50px;
        border-radius: 50%;
        border: 2px solid $borderColor;
        transition: border $move;
      }

      .avatar-text {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 50px;
        height: 50px;
        border-radius: 50%;
        background: $color;
        color: #fff;
        font-size: 20px;
        font-weight: 600;
      }

      .type-badge {
        position: absolute;
        bottom: -2px;
        right: -2px;
        width: 22px;
        height: 22px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 50%;
        border: 2px solid #fff;
        background-color: #fff;
        box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);

        .el-icon {
          font-size: 12px;
          color: $color;
        }

        &.like .el-icon { color: #eb373a; }
        &.birthday .el-icon { color: #f5a630; }
        &.follow .el-icon { color: #22c55e; }
        &.changelog .el-icon { color: #6366f1; }
      }
    }

    .content {
      flex: 1;
      min-width: 0;

      .content-header {
        display: flex;
        align-items: center;
        flex-wrap: wrap;
        gap: 8px;
        margin-bottom: 8px;

        .sender {
          font-weight: 600;
          color: $textColor;
          font-size: 15px;
          transition: color $move;
        }

        .action {
          font-size: 14px;
          color: #666;
          transition: color $move;
        }

        .time {
          font-size: 12px;
          color: #999;
          margin-left: auto;
        }
      }

      .text {
        font-size: 14px;
        color: #666;
        line-height: 1.6;
        margin-top: 8px;
        transition: color $move;

        &.quote {
          padding: 10px 14px;
          background-color: #f9f9f9;
          border-left: 3px solid $color;
          border-radius: $round;
          color: #555;
          font-style: italic;
        }
      }

    }

    .status {
      flex-shrink: 0;
      width: 30px;
      display: flex;
      justify-content: center;
      padding-top: 5px;

      .dot {
        width: 10px;
        height: 10px;
        background-color: $color;
        border-radius: 50%;
        box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.2);
      }

      .read-icon {
        color: #22c55e;
        font-size: 16px;
      }
    }
  }
}

// Transition animation
.fade-enter-active,
.fade-leave-active {
  transition: all $move;
}

.fade-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.fade-leave-to {
  opacity: 0;
  transform: translateX(20px);
}
</style>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Present, Sugar } from '@element-plus/icons-vue'
import { birthdayAPI } from '@/api/Birthday'
import { useUserStore } from '@/stores/User'
import type { BirthdayUser, BirthdayWish, SendWishData } from '@/types/Birthday'

const userStore = useUserStore()

// 生日页面专属背景图 - 星空夜景
const bannerImage = 'https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1920&q=80'

// Today's birthdays
const todayBirthdays = ref<BirthdayUser[]>([])
const wishes = ref<BirthdayWish[]>([])
const currentYear = new Date().getFullYear()
const showDialog = ref(false)
const currentBirthdayUser = ref<BirthdayUser | null>(null)
const sending = ref(false)
const loading = ref(false)

// Wish form
const wishForm = ref<SendWishData>({
  content: '',
  isAnonymous: false
})

onMounted(async () => {
  await Promise.all([
    fetchTodayBirthdays(),
    fetchMyWishes()
  ])
})

const fetchTodayBirthdays = async () => {
  loading.value = true
  try {
    const res = await birthdayAPI.getTodayBirthdays()
    if (res.code === 200) {
      todayBirthdays.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch today birthdays', error)
  } finally {
    loading.value = false
  }
}

const fetchMyWishes = async () => {
  if (!userStore.userInfo?.id) return

  try {
    const res = await birthdayAPI.getUserWishes(userStore.userInfo.id, currentYear)
    if (res.code === 200) {
      wishes.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch wishes', error)
  }
}

const showWishDialog = (user: BirthdayUser) => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('请登录后发送祝福')
    return
  }
  currentBirthdayUser.value = user
  wishForm.value = { content: '', isAnonymous: false }
  showDialog.value = true
}

const handleSendWish = async () => {
  if (!wishForm.value.content.trim()) {
    ElMessage.warning('请输入祝福内容')
    return
  }

  if (!currentBirthdayUser.value) return

  sending.value = true
  try {
    const res = await birthdayAPI.sendWish(currentBirthdayUser.value.userId, wishForm.value)
    if (res.code === 200) {
      ElMessage.success('祝福发送成功！')
      showDialog.value = false
      wishForm.value = { content: '', isAnonymous: false }
      await fetchMyWishes()
    }
  } catch (error: any) {
    const errorMsg = error.response?.data?.message || error.message || '发送祝福失败'
    ElMessage.error(errorMsg)
  } finally {
    sending.value = false
  }
}

const formatTime = (time: string): string => {
  if (!time) return ''
  const date = new Date(time)
  return `${date.getMonth() + 1}/${date.getDate()} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

// 获取用户显示名称
const getUserName = (user: BirthdayUser) => {
  return user.realName || user.nickname || user.username || user.userName || '用户'
}

// 获取用户头像
const getUserAvatar = (user: BirthdayUser) => {
  return user.avatar || user.userAvatar
}
</script>

<template>
  <!-- Banner -->
  <Swiper :src="bannerImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">生日祝福</div>
      <div class="info">
        <span><el-icon><Sugar /></el-icon> {{ todayBirthdays.length }} 位寿星</span>
        <span><el-icon><Present /></el-icon> {{ wishes.length }} 条祝福</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="birthday-main" v-loading="loading">
    <!-- 今日寿星 -->
    <div class="section">
      <div class="section-header">
        <h2>今日寿星</h2>
        <span class="count">{{ todayBirthdays.length }} 人</span>
      </div>

      <div v-if="todayBirthdays.length > 0" class="birthday-list">
        <div
          v-for="user in todayBirthdays"
          :key="user.userId"
          class="birthday-item"
          @click="showWishDialog(user)"
        >
          <img class="avatar" :src="getUserAvatar(user)" />
          <div class="user-info">
            <div class="name">{{ getUserName(user) }}</div>
            <div class="action">点击送祝福</div>
          </div>
        </div>
      </div>

      <Empty info="今天没有寿星哦~" v-else />
    </div>

    <!-- 收到的祝福 -->
    <div class="section" v-if="wishes.length > 0">
      <div class="section-header">
        <h2>收到的祝福</h2>
        <span class="count">{{ currentYear }} 年 · {{ wishes.length }} 条</span>
      </div>

      <div class="wish-list">
        <div v-for="wish in wishes" :key="wish.id" class="wish-item">
          <img class="avatar" :src="wish.fromUserAvatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${wish.fromUserName}`" />
          <div class="wish-content">
            <div class="wish-header">
              <span class="sender">{{ wish.isAnonymous ? (wish.anonymousName || '匿名好友') : wish.fromUserName }}</span>
              <span class="time">{{ formatTime(wish.createdAt) }}</span>
            </div>
            <div class="wish-text">{{ wish.content }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>

  <!-- 发送祝福弹窗 -->
  <el-dialog v-model="showDialog" title="发送生日祝福" width="400px">
    <div class="dialog-user" v-if="currentBirthdayUser">
      <img class="avatar" :src="getUserAvatar(currentBirthdayUser)" />
      <span>向 <strong>{{ getUserName(currentBirthdayUser) }}</strong> 送上祝福</span>
    </div>

    <el-input
      v-model="wishForm.content"
      type="textarea"
      :rows="4"
      placeholder="写下你的生日祝福..."
    />

    <div class="dialog-options">
      <el-checkbox v-model="wishForm.isAnonymous">匿名发送</el-checkbox>
    </div>

    <template #footer>
      <el-button @click="showDialog = false">取消</el-button>
      <el-button type="primary" @click="handleSendWish" :loading="sending">
        {{ sending ? '发送中...' : '发送祝福' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式 - 参考 Document/List.vue
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.3);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 14px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      margin: 0 12px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #f5a630; }
      &:nth-child(2) .el-icon { background-color: #b335ec; }
    }
  }
}

// 主体内容 - 850px 居中
.birthday-main {
  width: 850px;
  margin: 0 auto;
  margin-bottom: 15px;
  padding: 20px 0;
}

// 区块样式
.section {
  margin-bottom: 50px;

  &:last-child {
    margin-bottom: 0;
  }
}

.section-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px dashed $borderColor;

  h2 {
    font-size: 22px;
    font-weight: 600;
    color: $textColor;
    margin: 0;
    transition: color $move;
  }

  .count {
    margin-left: 15px;
    font-size: 13px;
    color: #999;
    padding: 2px 10px;
    background: #f5f5f5;
    border-radius: 10px;
  }
}

// 今日寿星列表
.birthday-list {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
}

.birthday-item {
  display: flex;
  align-items: center;
  width: calc(50% - 8px);
  padding: 15px;
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: $round;
  cursor: pointer;
  transition: all $move;

  &:hover {
    border-color: $color;
    box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);

    .user-info .name {
      color: $color;
    }

    .user-info .action {
      color: $color;
    }
  }

  .avatar {
    width: 50px;
    height: 50px;
    border-radius: 50%;
    margin-right: 15px;
    object-fit: cover;
  }

  .user-info {
    .name {
      font-size: 16px;
      font-weight: 500;
      color: $textColor;
      margin-bottom: 5px;
      transition: color $move;
    }

    .action {
      font-size: 12px;
      color: #999;
      transition: color $move;
    }
  }
}

// 祝福列表
.wish-list {
  .wish-item {
    display: flex;
    gap: 15px;
    padding: 20px;
    margin-bottom: 15px;
    background: #fff;
    border: 1px solid $borderColor;
    border-radius: $round;
    transition: all $move;

    &:last-child {
      margin-bottom: 0;
    }

    &:hover {
      border-color: $color;
      box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);
    }

    .avatar {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      flex-shrink: 0;
      object-fit: cover;
    }

    .wish-content {
      flex: 1;
      min-width: 0;

      .wish-header {
        display: flex;
        align-items: center;
        gap: 12px;
        margin-bottom: 8px;

        .sender {
          font-size: 15px;
          font-weight: 500;
          color: $textColor;
          transition: color $move;
        }

        .time {
          font-size: 12px;
          color: #999;
        }
      }

      .wish-text {
        font-size: 14px;
        color: #666;
        line-height: 1.6;
        transition: color $move;
      }
    }
  }
}

// 弹窗样式
.dialog-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px;
  margin-bottom: 15px;
  background: #f9f9f9;
  border-radius: $round;

  .avatar {
    width: 48px;
    height: 48px;
    border-radius: 50%;
    object-fit: cover;
  }

  span {
    color: #666;

    strong {
      color: $textColor;
    }
  }
}

.dialog-options {
  margin-top: 12px;
}

// 响应式
@media (max-width: 900px) {
  .birthday-main {
    width: 100%;
    padding: 20px;
  }

  .birthday-item {
    width: 100%;
  }
}
</style>

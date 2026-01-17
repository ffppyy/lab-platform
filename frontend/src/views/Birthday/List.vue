<template>
  <div class="birthday-page">
    <div class="header">
      <h1>生日祝福</h1>
    </div>

    <div class="content">
      <!-- 今日寿星 -->
      <div v-if="todayBirthdays.length > 0" class="today-section">
        <h2>🎉 今日寿星</h2>
        <div class="birthday-cards">
          <div
            v-for="user in todayBirthdays"
            :key="user.userId"
            class="birthday-card"
          >
            <el-avatar :size="80" :src="user.avatar" />
            <div class="name">{{ user.nickname || user.username || `用户${user.userId}` }}</div>
            <el-button
              type="primary"
              @click="showWishDialog(user)"
              :disabled="!userStore.userInfo?.id"
            >
              {{ userStore.userInfo?.id ? '送祝福' : '请先登录' }}
            </el-button>
          </div>
        </div>
      </div>

      <!-- 今日无寿星 -->
      <div v-else class="today-section">
        <div class="no-birthday">
          <el-icon class="icon"><Calendar /></el-icon>
          <p>今天没有寿星</p>
        </div>
      </div>

      <!-- 我的生日设置 -->
      <div class="settings-section">
        <h2>我的生日设置</h2>
        <el-form :model="birthdayForm" label-width="120px" style="max-width: 500px">
          <el-form-item label="生日日期">
            <div class="birthday-selectors">
              <el-select
                v-model="birthdayForm.birthdayMonth"
                placeholder="月"
                style="width: 120px"
              >
                <el-option
                  v-for="month in 12"
                  :key="month"
                  :label="`${month}月`"
                  :value="month"
                />
              </el-select>
              <span class="separator">-</span>
              <el-select
                v-model="birthdayForm.birthdayDay"
                placeholder="日"
                style="width: 120px"
              >
                <el-option
                  v-for="day in daysInMonth"
                  :key="day"
                  :label="`${day}日`"
                  :value="day"
                />
              </el-select>
            </div>
          </el-form-item>
          <el-form-item label="公开生日">
            <el-switch v-model="birthdayForm.isPublic" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="接收祝福">
            <el-switch v-model="birthdayForm.acceptWishes" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveBirthday">保存设置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 历史祝福 -->
      <div v-if="wishes.length > 0" class="history-section">
        <h2>历史祝福 ({{ currentYear }})</h2>
        <div class="wish-list">
          <div
            v-for="wish in wishes"
            :key="wish.id"
            class="wish-item"
          >
            <div class="wish-header">
              <el-avatar :size="40" :src="wish.senderAvatar" />
              <div class="wish-info">
                <span class="wish-sender">{{ wish.senderName || '匿名祝福' }}</span>
                <span class="wish-time">{{ formatTime(wish.createdAt) }}</span>
              </div>
            </div>
            <div class="wish-content">{{ wish.content }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 祝福对话框 -->
    <el-dialog v-model="showDialog" title="发送祝福" width="500px">
      <el-form :model="wishForm">
        <el-form-item label="祝福内容">
          <el-input
            v-model="wishForm.content"
            type="textarea"
            :rows="4"
            placeholder="写下你的祝福..."
          />
        </el-form-item>
        <el-form-item label="匿名发送">
          <el-switch v-model="wishForm.isAnonymous" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button
          type="primary"
          @click="handleSendWish"
          :loading="sending"
          :disabled="sending"
        >
          {{ sending ? '发送中...' : '发送' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { birthdayAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { Calendar } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const todayBirthdays = ref([])
const wishes = ref([])
const currentYear = new Date().getFullYear()
const showDialog = ref(false)
const currentUser = ref(null)
const sending = ref(false)

const birthdayForm = ref({
  birthdayMonth: null,
  birthdayDay: null,
  isPublic: 1,
  acceptWishes: 1
})

// 根据选择的月份动态计算该月的天数
const daysInMonth = computed(() => {
  if (!birthdayForm.value.birthdayMonth) return 31
  const month = birthdayForm.value.birthdayMonth
  const daysPerMonth = [31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]
  return daysPerMonth[month - 1]
})

const wishForm = ref({
  content: '',
  isAnonymous: false
})

onMounted(async () => {
  await Promise.all([
    fetchTodayBirthdays(),
    fetchMyBirthday(),
    fetchMyWishes()
  ])
})

const fetchTodayBirthdays = async () => {
  try {
    const res = await birthdayAPI.getTodayBirthdays()
    todayBirthdays.value = res.data || []
  } catch (error) {
    console.error('获取今日寿星失败', error)
  }
}

const fetchMyBirthday = async () => {
  try {
    const res = await birthdayAPI.getMyBirthday()
    if (res.data) {
      // 只提取需要的字段，避免覆盖其他字段
      birthdayForm.value.birthdayMonth = res.data.birthdayMonth
      birthdayForm.value.birthdayDay = res.data.birthdayDay
      birthdayForm.value.isPublic = res.data.isPublic ?? 1
      birthdayForm.value.acceptWishes = res.data.acceptWishes ?? 1
    }
  } catch (error) {
    console.error('获取生日设置失败', error)
  }
}

const fetchMyWishes = async () => {
  if (!userStore.userInfo?.id) return

  try {
    const res = await birthdayAPI.getUserWishes(userStore.userInfo.id, currentYear)
    wishes.value = res.data || []
  } catch (error) {
    console.error('获取祝福列表失败', error)
  }
}

const saveBirthday = async () => {
  if (!birthdayForm.value.birthdayMonth || !birthdayForm.value.birthdayDay) {
    ElMessage.warning('请选择生日日期')
    return
  }

  try {
    await birthdayAPI.updateMyBirthday(birthdayForm.value)
    ElMessage.success('保存成功')
    await fetchTodayBirthdays()
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

const showWishDialog = (user) => {
  // 检查用户是否登录
  if (!userStore.userInfo?.id) {
    ElMessage.warning('请先登录后再发送祝福')
    return
  }

  currentUser.value = user
  showDialog.value = true
}

const handleSendWish = async () => {
  if (!wishForm.value.content) {
    ElMessage.warning('请输入祝福内容')
    return
  }

  sending.value = true
  try {
    const data = {
      content: wishForm.value.content,
      senderId: wishForm.value.isAnonymous ? null : userStore.userInfo?.id
    }
    await birthdayAPI.sendWish(currentUser.value.userId, data)
    ElMessage.success('祝福发送成功')
    showDialog.value = false
    wishForm.value = { content: '', isAnonymous: false }
    // 刷新祝福列表
    await fetchMyWishes()
  } catch (error) {
    console.error('发送祝福失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '发送失败'
    ElMessage.error(errorMsg)
  } finally {
    sending.value = false
  }
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return `${date.getMonth() + 1}月${date.getDate()}日 ${date.getHours()}:${String(date.getMinutes()).padStart(2, '0')}`
}
</script>

<style scoped lang="scss">
.birthday-page {
  padding: 35px;
  max-width: 950px;
  margin: 0 auto;
  animation: fadeIn 0.6s ease-out;
}

.header {
  margin-bottom: 35px;
  padding: 30px;
  background: linear-gradient(135deg, #fff 0%, #f8f9fa 100%);
  border-radius: 20px;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -50%;
    right: -10%;
    width: 250px;
    height: 250px;
    background: radial-gradient(circle, rgba(102, 126, 234, 0.1) 0%, transparent 70%);
    border-radius: 50%;
    pointer-events: none;
  }

  h1 {
    font-size: 32px;
    font-weight: 800;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    position: relative;
    z-index: 1;
    letter-spacing: 1px;
    margin: 0;
  }
}

.content {
  background: linear-gradient(135deg, #fff 0%, #fafbfc 100%);
  border-radius: 20px;
  padding: 35px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  animation: slideInRight 0.6s ease-out;
}

.today-section, .settings-section, .history-section {
  margin-bottom: 45px;

  &:last-child {
    margin-bottom: 0;
  }

  h2 {
    font-size: 24px;
    font-weight: 700;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    margin-bottom: 25px;
    letter-spacing: 1px;
  }
}

.today-section {
  .birthday-cards {
    display: flex;
    gap: 25px;
    justify-content: center;
    flex-wrap: wrap;
  }

  .birthday-card {
    text-align: center;
    padding: 40px 30px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
    border-radius: 20px;
    color: #fff;
    min-width: 220px;
    box-shadow: 0 8px 25px rgba(102, 126, 234, 0.4);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    position: relative;
    overflow: hidden;

    &::before {
      content: '';
      position: absolute;
      top: -50%;
      left: -50%;
      width: 200%;
      height: 200%;
      background: radial-gradient(circle, rgba(255, 255, 255, 0.1) 0%, transparent 70%);
      opacity: 0;
      transition: opacity 0.4s ease;
      pointer-events: none;
      z-index: 0;
    }

    &:hover {
      transform: translateY(-8px) scale(1.05);
      box-shadow: 0 12px 35px rgba(102, 126, 234, 0.5);

      &::before {
        opacity: 1;
      }
    }

    .name {
      font-size: 20px;
      font-weight: 700;
      margin: 18px 0;
      letter-spacing: 1px;
      position: relative;
      z-index: 1;
    }

    .avatar {
      font-size: 60px;
      position: relative;
      z-index: 1;
    }

    // 确保按钮可点击
    .el-button {
      position: relative;
      z-index: 10 !important;
      pointer-events: auto !important;
    }
  }

  .no-birthday {
    text-align: center;
    padding: 50px;
    color: #999;

    .icon {
      font-size: 72px;
      margin-bottom: 15px;
      opacity: 0.5;
    }

    p {
      font-size: 17px;
      font-weight: 500;
    }
  }
}

.settings-section {
  padding: 25px;
  background: linear-gradient(135deg, #f8f9fa 0%, #f0f2f5 100%);
  border-radius: 16px;
  border: 2px solid #e8e8e8;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(102, 126, 234, 0.3);
    box-shadow: 0 4px 15px rgba(102, 126, 234, 0.1);
  }

  .birthday-selectors {
    display: flex;
    align-items: center;
    gap: 12px;

    .separator {
      font-size: 18px;
      font-weight: 600;
      color: #667eea;
    }
  }
}

.wish-list {
  .wish-item {
    padding: 25px;
    border-bottom: 2px solid #f0f0f0;
    transition: all 0.3s ease;

    &:last-child {
      border-bottom: none;
    }

    &:hover {
      background: linear-gradient(135deg, rgba(102, 126, 234, 0.02) 0%, rgba(118, 75, 162, 0.02) 100%);
      border-radius: 12px;
      padding-left: 30px;
      padding-right: 30px;
      margin-left: -5px;
      margin-right: -5px;
    }

    .wish-header {
      display: flex;
      gap: 15px;
      margin-bottom: 15px;

      .el-avatar {
        border: 3px solid #f0f0f0;
        transition: all 0.3s ease;

        &:hover {
          border-color: #667eea;
          transform: scale(1.05);
        }
      }

      .wish-info {
        display: flex;
        flex-direction: column;
        gap: 6px;

        .wish-sender {
          font-weight: 700;
          color: #333;
          font-size: 15px;
          letter-spacing: 0.5px;
        }

        .wish-time {
          font-size: 13px;
          color: #999;
          font-weight: 500;
        }
      }
    }

    .wish-content {
      padding-left: 57px;
      color: #666;
      line-height: 1.8;
      font-size: 15px;
      font-weight: 500;
    }
  }
}

:deep(.el-button) {
  &.el-button--primary {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border: none;
    box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 6px 20px rgba(102, 126, 234, 0.4);
    }
  }
}
</style>

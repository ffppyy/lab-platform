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
            <el-avatar :size="80" />
            <div class="name">用户{{ user.userId }}</div>
            <el-button type="primary" @click="showWishDialog(user)">送祝福</el-button>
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
            <el-date-picker
              v-model="birthdayDate"
              type="date"
              placeholder="选择生日"
              format="MM-dd"
              value-format="MM-DD"
              style="width: 100%"
            />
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
        <el-button type="primary" @click="handleSendWish">发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { birthdayAPI } from '@/api'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const todayBirthdays = ref([])
const wishes = ref([])
const currentYear = new Date().getFullYear()
const showDialog = ref(false)
const currentUser = ref(null)

const birthdayForm = ref({
  birthdayMonth: null,
  birthdayDay: null,
  isPublic: 1,
  acceptWishes: 1
})

const birthdayDate = computed({
  get: () => {
    if (birthdayForm.value.birthdayMonth && birthdayForm.value.birthdayDay) {
      const month = String(birthdayForm.value.birthdayMonth).padStart(2, '0')
      const day = String(birthdayForm.value.birthdayDay).padStart(2, '0')
      return `${month}-${day}`
    }
    return null
  },
  set: (value) => {
    if (value) {
      const [month, day] = value.split('-')
      birthdayForm.value.birthdayMonth = parseInt(month)
      birthdayForm.value.birthdayDay = parseInt(day)
    } else {
      birthdayForm.value.birthdayMonth = null
      birthdayForm.value.birthdayDay = null
    }
  }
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
      birthdayForm.value = res.data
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
  currentUser.value = user
  showDialog.value = true
}

const handleSendWish = async () => {
  if (!wishForm.value.content) {
    ElMessage.warning('请输入祝福内容')
    return
  }

  try {
    const data = {
      content: wishForm.value.content,
      senderId: wishForm.value.isAnonymous ? null : userStore.userInfo?.id
    }
    await birthdayAPI.sendWish(currentUser.value.userId, data)
    ElMessage.success('祝福发送成功')
    showDialog.value = false
    wishForm.value = { content: '', isAnonymous: false }
  } catch (error) {
    ElMessage.error('发送失败')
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
  padding: 30px;
  max-width: 900px;
  margin: 0 auto;
}

.header {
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

.today-section, .settings-section, .history-section {
  margin-bottom: 40px;

  &:last-child {
    margin-bottom: 0;
  }

  h2 {
    font-size: 20px;
    color: #333;
    margin-bottom: 20px;
  }
}

.today-section {
  .birthday-cards {
    display: flex;
    gap: 20px;
    justify-content: center;
    flex-wrap: wrap;
  }

  .birthday-card {
    text-align: center;
    padding: 30px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border-radius: 16px;
    color: #fff;
    min-width: 200px;

    .name {
      font-size: 18px;
      font-weight: 600;
      margin: 15px 0;
    }
  }

  .no-birthday {
    text-align: center;
    padding: 40px;
    color: #999;

    .icon {
      font-size: 64px;
      margin-bottom: 10px;
    }

    p {
      font-size: 16px;
    }
  }
}

.settings-section {
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
}

.wish-list {
  .wish-item {
    padding: 20px;
    border-bottom: 1px solid #eee;

    &:last-child {
      border-bottom: none;
    }

    .wish-header {
      display: flex;
      gap: 12px;
      margin-bottom: 12px;

      .wish-info {
        display: flex;
        flex-direction: column;
        gap: 4px;

        .wish-sender {
          font-weight: 600;
          color: #333;
          font-size: 14px;
        }

        .wish-time {
          font-size: 12px;
          color: #999;
        }
      }
    }

    .wish-content {
      padding-left: 52px;
      color: #666;
      line-height: 1.6;
    }
  }
}
</style>

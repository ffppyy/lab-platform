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
/**
 * Birthday Page - Scholarly Elegance Style
 * Refined academic aesthetic with warm gold tones
 */

@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.birthday-page {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-ink: #2c3e50;
  --scholarly-paper: #faf8f5;
  --scholarly-paper-dark: #f5f2ed;
  --scholarly-shadow: 0 4px 24px rgba(44, 62, 80, 0.08);
  --scholarly-border: rgba(44, 62, 80, 0.08);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;

  padding: 32px 24px;
  max-width: 960px;
  margin: 0 auto;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.header {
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
      content: '🎂';
      font-size: 28px;
    }
  }
}

.content {
  background: linear-gradient(180deg, var(--scholarly-paper) 0%, #fff 100%);
  border-radius: 20px;
  padding: 32px;
  border: 1px solid var(--scholarly-border);
  box-shadow: var(--scholarly-shadow);
}

.today-section, .settings-section, .history-section {
  margin-bottom: 36px;

  &:last-child {
    margin-bottom: 0;
  }

  h2 {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin: 0 0 24px 0;
    padding-bottom: 14px;
    border-bottom: 2px solid transparent;
    border-image: linear-gradient(90deg, var(--scholarly-gold), transparent) 1;
    display: flex;
    align-items: center;
    gap: 10px;

    &::before {
      content: '§';
      color: var(--scholarly-gold);
      font-size: 20px;
      font-weight: 400;
    }
  }
}

.today-section {
  .birthday-cards {
    display: flex;
    gap: 24px;
    flex-wrap: wrap;
  }

  .birthday-card {
    text-align: center;
    padding: 28px 24px;
    background: linear-gradient(135deg, #fff, var(--scholarly-paper));
    border: 1px solid var(--scholarly-border);
    border-radius: 20px;
    min-width: 200px;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    position: relative;
    overflow: hidden;

    &::before {
      content: '✨';
      position: absolute;
      top: 12px;
      right: 12px;
      font-size: 20px;
      opacity: 0.5;
    }

    &:hover {
      border-color: var(--scholarly-gold);
      box-shadow: 0 8px 32px rgba(201, 169, 98, 0.2);
      transform: translateY(-4px);
    }

    .el-avatar {
      border: 4px solid var(--scholarly-gold);
      box-shadow: 0 4px 16px rgba(201, 169, 98, 0.25);
    }

    .name {
      font-family: var(--scholarly-serif);
      font-size: 18px;
      font-weight: 600;
      color: var(--scholarly-ink);
      margin: 16px 0;
    }
  }

  .no-birthday {
    text-align: center;
    padding: 60px 24px;
    color: var(--vp-c-text-3);
    background: var(--scholarly-paper);
    border-radius: 16px;

    .icon {
      font-size: 56px;
      margin-bottom: 16px;
      color: var(--scholarly-gold);
      opacity: 0.6;
    }

    p {
      font-size: 15px;
      margin: 0;
      font-style: italic;
    }
  }
}

.settings-section {
  padding: 28px;
  background: linear-gradient(135deg, var(--scholarly-paper), var(--scholarly-paper-dark));
  border-radius: 20px;
  border: 1px solid var(--scholarly-border);

  h2 {
    margin-top: 0;
    padding-top: 0;
  }

  .birthday-selectors {
    display: flex;
    align-items: center;
    gap: 12px;

    .separator {
      font-size: 16px;
      color: var(--scholarly-gold);
      font-weight: 600;
    }
  }
}

.wish-list {
  .wish-item {
    padding: 20px;
    margin-bottom: 16px;
    background: linear-gradient(135deg, #fff, var(--scholarly-paper));
    border-radius: 16px;
    border-left: 4px solid var(--scholarly-gold);
    transition: all 0.3s ease;

    &:last-child {
      margin-bottom: 0;
    }

    &:hover {
      box-shadow: 0 4px 20px rgba(44, 62, 80, 0.08);
      transform: translateX(4px);
    }

    .wish-header {
      display: flex;
      gap: 14px;
      margin-bottom: 14px;

      .el-avatar {
        border: 3px solid var(--scholarly-gold);
        flex-shrink: 0;
      }

      .wish-info {
        display: flex;
        flex-direction: column;
        gap: 6px;

        .wish-sender {
          font-family: var(--scholarly-serif);
          font-weight: 600;
          color: var(--scholarly-ink);
          font-size: 15px;
        }

        .wish-time {
          font-size: 12px;
          color: var(--vp-c-text-3);
        }
      }
    }

    .wish-content {
      padding-left: 54px;
      color: var(--vp-c-text-2);
      line-height: 1.75;
      font-size: 14px;
      font-style: italic;
      position: relative;

      &::before {
        content: '"';
        position: absolute;
        left: 40px;
        top: -8px;
        font-family: var(--scholarly-serif);
        font-size: 28px;
        color: var(--scholarly-gold);
        opacity: 0.4;
      }
    }
  }
}

// Element Plus 适配 Scholarly 主题
:deep(.el-button) {
  border-radius: 20px;
  font-weight: 500;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &.el-button--primary {
    --el-button-bg-color: var(--scholarly-gold);
    --el-button-border-color: var(--scholarly-gold);
    --el-button-hover-bg-color: #d4af37;
    --el-button-hover-border-color: #d4af37;
    box-shadow: 0 2px 8px rgba(201, 169, 98, 0.3);

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 16px rgba(201, 169, 98, 0.4);
    }
  }
}

:deep(.el-form-item__label) {
  font-family: var(--scholarly-serif);
  font-weight: 600;
  color: var(--scholarly-ink);
}

:deep(.el-input__wrapper),
:deep(.el-select__wrapper) {
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.8);
  box-shadow: 0 0 0 1px var(--scholarly-border) inset;
  transition: all 0.3s ease;

  &:hover {
    box-shadow: 0 0 0 1px var(--scholarly-gold) inset;
  }
}

:deep(.el-switch.is-checked .el-switch__core) {
  background-color: var(--scholarly-gold);
  border-color: var(--scholarly-gold);
}

:deep(.el-dialog) {
  border-radius: 20px;
  overflow: hidden;

  .el-dialog__header {
    background: linear-gradient(135deg, var(--scholarly-paper), var(--scholarly-paper-dark));
    border-bottom: 1px solid var(--scholarly-border);
    padding: 20px 24px;
  }

  .el-dialog__title {
    font-family: var(--scholarly-serif);
    font-weight: 600;
    color: var(--scholarly-ink);
  }
}
</style>

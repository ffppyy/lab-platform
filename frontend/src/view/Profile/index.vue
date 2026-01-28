<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/User'
import { authAPI } from '@/api/Auth'
import { spaceAPI } from '@/api/Space'
import type { UserInfo, ChangePasswordData } from '@/types/Auth'
import type { FormInstance, FormRules } from 'element-plus'
import { User, EditPen, Message, Calendar, Clock, Lock, Key, InfoFilled, Setting } from '@element-plus/icons-vue'

const userStore = useUserStore()

// Hero 背景图
const heroImage = 'https://4kwallpapers.com/images/walls/thumbs_2t/24949.jpg'
const activeTab = ref('basic')
const loading = ref(false)
const passwordLoading = ref(false)

const profileFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()

interface Group {
  id: number
  name: string
  memberCount?: number
}
const groups = ref<Group[]>([])

const profileForm = reactive({
  username: '',
  nickname: '',
  email: '',
  avatar: '',
  bio: '',
  birthday: '',
  groupId: null as number | null,
  createdAt: '',
  updatedAt: ''
})

const passwordForm = reactive<ChangePasswordData & { confirmPassword: string }>({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const profileRules: FormRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为2-20个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ]
}

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules: FormRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6-20个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const formatDate = (dateStr: string): string => {
  if (!dateStr) return '暂无'
  try {
    const date = new Date(dateStr)
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  } catch (error) {
    return dateStr
  }
}

const loadUserInfo = async () => {
  try {
    const res = await authAPI.getUserInfo()
    if (res.code === 200) {
      Object.assign(profileForm, res.data)
    }
  } catch (error) {
    ElMessage.error('加载用户信息失败')
  }
}

const loadGroups = async () => {
  try {
    const res = await spaceAPI.getGalaxy()
    if (res.code === 200 && Array.isArray(res.data)) {
      groups.value = res.data.map((group: any) => ({
        id: group.id,
        name: group.name,
        memberCount: group.studentCount || 0
      }))
    }
  } catch (error) {
    console.error('Failed to load groups', error)
  }
}

const handleUpdateProfile = async () => {
  if (!profileFormRef.value) return
  await profileFormRef.value.validate()

  loading.value = true
  try {
    const updateData: Partial<UserInfo> = {
      nickname: profileForm.nickname,
      email: profileForm.email,
      bio: profileForm.bio,
      birthday: profileForm.birthday,
      groupId: profileForm.groupId || undefined
    }

    const res = await authAPI.updateUserInfo(updateData)
    if (res.code === 200) {
      ElMessage.success('资料更新成功')
      await userStore.getUserInfo()
      Object.assign(profileForm, userStore.userInfo)
    }
  } catch (error: any) {
    ElMessage.error(error.message || '更新失败')
  } finally {
    loading.value = false
  }
}

const handleReset = () => {
  if (userStore.userInfo) {
    Object.assign(profileForm, userStore.userInfo)
  }
}

const beforeAvatarUpload = (file: File): boolean => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB!')
    return false
  }

  uploadAvatar(file)
  return false
}

const uploadAvatar = async (file: File) => {
  try {
    const res = await authAPI.uploadAvatar(file)
    if (res.code === 200) {
      profileForm.avatar = res.data.url
      ElMessage.success('头像上传成功')
      await authAPI.updateUserInfo({ avatar: res.data.url } as Partial<UserInfo>)
      if (userStore.userInfo) {
        userStore.userInfo.avatar = res.data.url
        localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
      }
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    ElMessage.error('上传失败')
  }
}

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  await passwordFormRef.value.validate()

  passwordLoading.value = true
  try {
    const res = await authAPI.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      ElMessage.success('密码修改成功，请重新登录')
      handleResetPassword()
      setTimeout(async () => {
        await userStore.logout()
        window.location.href = '/login'
      }, 1500)
    }
  } catch (error: any) {
    ElMessage.error(error.message || '修改失败')
  } finally {
    passwordLoading.value = false
  }
}

const handleResetPassword = () => {
  passwordFormRef.value?.resetFields()
}

onMounted(() => {
  loadUserInfo()
  loadGroups()
})
</script>

<template>
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">个人设置</div>
      <div class="info">
        <span><el-icon><User /></el-icon> {{ profileForm.nickname || profileForm.username || '用户' }}</span>
        <span><el-icon><Setting /></el-icon> 账户管理</span>
      </div>
    </div>
  </Swiper>

  <div class="profile-main">
    <div class="profile-container">
      <!-- 左侧：用户信息卡片 -->
      <div class="user-side">
        <div class="user-card">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            action=""
            accept="image/*"
          >
            <img v-if="profileForm.avatar" :src="profileForm.avatar" class="avatar" />
            <div v-else class="avatar-placeholder">
              <span>+</span>
            </div>
            <div class="avatar-overlay">
              <span>更换头像</span>
            </div>
          </el-upload>

          <h3 class="user-name">{{ profileForm.nickname || profileForm.username || '未设置' }}</h3>
          <p class="user-bio">{{ profileForm.bio || '这个人很懒，什么都没写~' }}</p>

          <div class="user-meta">
            <div class="meta-item">
              <el-icon><Message /></el-icon>
              <span class="meta-text">{{ profileForm.email || '未设置邮箱' }}</span>
            </div>
            <div class="meta-item">
              <el-icon><Calendar /></el-icon>
              <span class="meta-text">{{ profileForm.birthday || '未设置生日' }}</span>
            </div>
            <div class="meta-item">
              <el-icon><Clock /></el-icon>
              <span class="meta-text">加入于 {{ formatDate(profileForm.createdAt) }}</span>
            </div>
          </div>
        </div>

        <div class="tips-card">
          <div class="tip-item">
            <el-icon><InfoFilled /></el-icon>
            <span>建议使用真实头像，方便辨认</span>
          </div>
          <div class="tip-item">
            <el-icon><Lock /></el-icon>
            <span>定期修改密码，保护账户安全</span>
          </div>
        </div>
      </div>

      <!-- 右侧：设置表单 -->
      <div class="settings-card">
        <!-- Tab 切换 -->
        <div class="settings-tabs">
          <div
            class="tab-item"
            :class="{ active: activeTab === 'basic' }"
            @click="activeTab = 'basic'"
          >
            <el-icon><User /></el-icon> 基本信息
          </div>
          <div
            class="tab-item"
            :class="{ active: activeTab === 'password' }"
            @click="activeTab = 'password'"
          >
            <el-icon><Lock /></el-icon> 修改密码
          </div>
        </div>

        <!-- 基本信息表单 -->
        <Transition name="fade" mode="out-in">
          <div v-if="activeTab === 'basic'" key="basic" class="form-wrapper">
            <el-form
              ref="profileFormRef"
              :model="profileForm"
              :rules="profileRules"
              label-position="top"
            >
              <el-form-item label="用户名">
                <el-input
                  v-model="profileForm.username"
                  disabled
                  size="large"
                  placeholder="用户名不可修改"
                >
                  <template #prefix><el-icon><User /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item label="昵称" prop="nickname">
                <el-input
                  v-model="profileForm.nickname"
                  size="large"
                  placeholder="请输入昵称"
                  maxlength="20"
                  show-word-limit
                >
                  <template #prefix><el-icon><EditPen /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item label="邮箱" prop="email">
                <el-input
                  v-model="profileForm.email"
                  size="large"
                  placeholder="请输入邮箱"
                >
                  <template #prefix><el-icon><Message /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item label="所属分组">
                <el-select
                  v-model="profileForm.groupId"
                  placeholder="请选择分组"
                  size="large"
                  style="width: 100%"
                  clearable
                >
                  <el-option
                    v-for="group in groups"
                    :key="group.id"
                    :label="`${group.name} (${group.memberCount || 0}人)`"
                    :value="group.id"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="个人简介">
                <el-input
                  v-model="profileForm.bio"
                  type="textarea"
                  :rows="3"
                  size="large"
                  placeholder="介绍一下自己..."
                  maxlength="200"
                  show-word-limit
                />
              </el-form-item>

              <el-form-item label="生日">
                <el-date-picker
                  v-model="profileForm.birthday"
                  type="date"
                  placeholder="选择生日"
                  format="YYYY-MM-DD"
                  value-format="YYYY-MM-DD"
                  size="large"
                  style="width: 100%"
                />
              </el-form-item>

              <el-form-item class="form-actions">
                <el-button
                  type="primary"
                  size="large"
                  :loading="loading"
                  class="submit-btn"
                  @click="handleUpdateProfile"
                >
                  保存修改
                </el-button>
                <el-button size="large" @click="handleReset">重置</el-button>
              </el-form-item>
            </el-form>
          </div>

          <!-- 修改密码表单 -->
          <div v-else key="password" class="form-wrapper">
            <div class="password-header">
              <el-icon class="password-icon"><Lock /></el-icon>
              <div class="password-info">
                <h4>修改登录密码</h4>
                <p>为了账户安全，请设置一个复杂度较高的密码</p>
              </div>
            </div>

            <el-form
              ref="passwordFormRef"
              :model="passwordForm"
              :rules="passwordRules"
              label-position="top"
            >
              <el-form-item label="当前密码" prop="oldPassword">
                <el-input
                  v-model="passwordForm.oldPassword"
                  type="password"
                  size="large"
                  placeholder="请输入当前密码"
                  show-password
                >
                  <template #prefix><el-icon><Key /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item label="新密码" prop="newPassword">
                <el-input
                  v-model="passwordForm.newPassword"
                  type="password"
                  size="large"
                  placeholder="请输入新密码（6-20位）"
                  show-password
                >
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item label="确认密码" prop="confirmPassword">
                <el-input
                  v-model="passwordForm.confirmPassword"
                  type="password"
                  size="large"
                  placeholder="请再次输入新密码"
                  show-password
                >
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
              </el-form-item>

              <el-form-item class="form-actions">
                <el-button
                  type="primary"
                  size="large"
                  :loading="passwordLoading"
                  class="submit-btn"
                  @click="handleChangePassword"
                >
                  确认修改
                </el-button>
                <el-button size="large" @click="handleResetPassword">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </Transition>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.35);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 12px;
    font-weight: 400;

    span {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      margin: 0 10px;
      color: #fff;

      .el-icon {
        padding: 4px;
        border-radius: 50%;
        color: #fff;
        font-size: 14px;
      }

      &:nth-child(1) .el-icon {
        background-color: #539dfd;
      }

      &:nth-child(2) .el-icon {
        background-color: #22c55e;
      }
    }
  }
}

// 主体内容
.profile-main {
  padding: 60px 20px;
  min-height: 600px;
}

.profile-container {
  display: flex;
  gap: 30px;
  max-width: 1000px;
  margin: 0 auto;
}

// 左侧用户卡片
.user-side {
  width: 280px;
  flex-shrink: 0;
}

.user-card {
  background: #fff;
  border-radius: 16px;
  padding: 30px;
  text-align: center;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  margin-bottom: 20px;
  transition: box-shadow $move;

  &:hover {
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.1);
  }

  .avatar-uploader {
    position: relative;
    display: inline-block;
    margin-bottom: 20px;
    cursor: pointer;

    .avatar {
      width: 100px;
      height: 100px;
      border-radius: 50%;
      object-fit: cover;
      border: 4px solid #fff;
      box-shadow: 0 4px 15px rgba(83, 157, 253, 0.2);
      transition: all $move;
    }

    .avatar-placeholder {
      width: 100px;
      height: 100px;
      border-radius: 50%;
      background: $color;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 36px;
      box-shadow: 0 4px 15px rgba(83, 157, 253, 0.2);
    }

    .avatar-overlay {
      position: absolute;
      top: 0;
      left: 50%;
      transform: translateX(-50%);
      width: 100px;
      height: 100px;
      border-radius: 50%;
      background: rgba(0, 0, 0, 0.5);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 12px;
      opacity: 0;
      transition: opacity $move;
    }

    &:hover {
      .avatar-overlay {
        opacity: 1;
      }

      .avatar {
        transform: scale(1.05);
      }
    }
  }

  .user-name {
    font-size: 20px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 10px;
    transition: color $move;
  }

  .user-bio {
    font-size: 14px;
    color: #888;
    margin: 0 0 20px;
    line-height: 1.5;
  }

  .user-meta {
    text-align: left;
    border-top: 1px solid $borderColor;
    padding-top: 20px;
    transition: border $move;

    .meta-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 8px 0;
      font-size: 13px;
      color: #666;

      .el-icon {
        font-size: 16px;
        color: $color;
      }
    }
  }
}

.tips-card {
  background: $color;
  border-radius: 16px;
  padding: 20px;

  .tip-item {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #fff;
    font-size: 13px;
    padding: 8px 0;

    .el-icon {
      font-size: 16px;
    }

    &:not(:last-child) {
      border-bottom: 1px solid rgba(255, 255, 255, 0.2);
    }
  }
}

// 右侧设置卡片
.settings-card {
  flex: 1;
  background: #fff;
  border-radius: 16px;
  padding: 30px 40px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  transition: box-shadow $move;

  &:hover {
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.1);
  }
}

// Tab 切换
.settings-tabs {
  display: flex;
  margin-bottom: 30px;
  border-bottom: 1px solid $borderColor;
  transition: border $move;

  .tab-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 15px 25px;
    font-size: 15px;
    color: #999;
    cursor: pointer;
    position: relative;
    transition: all $move;

    .el-icon {
      font-size: 16px;
    }

    &:hover {
      color: $color;
    }

    &.active {
      color: $color;
      font-weight: 600;

      &::after {
        content: '';
        position: absolute;
        bottom: -1px;
        left: 50%;
        transform: translateX(-50%);
        width: 60px;
        height: 3px;
        background: $color;
        border-radius: 3px;
      }
    }
  }
}

// 密码修改头部
.password-header {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  margin-bottom: 30px;

  .password-icon {
    font-size: 36px;
    color: $color;
  }

  .password-info {
    h4 {
      font-size: 16px;
      font-weight: 600;
      color: $textColor;
      margin: 0 0 5px;
      transition: color $move;
    }

    p {
      font-size: 13px;
      color: #888;
      margin: 0;
    }
  }
}

// 表单样式
.form-wrapper {
  :deep(.el-form-item) {
    margin-bottom: 24px;
  }

  :deep(.el-form-item__label) {
    font-weight: 500;
    color: $textColor;
    padding-bottom: 8px;
    transition: color $move;
  }

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    box-shadow: none;
    border: 1px solid $borderColor;
    padding: 4px 15px;
    transition: all $move;

    &:hover {
      border-color: #b4d5fe;
    }

    &.is-focus {
      border-color: $color;
      box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.1);
    }
  }

  :deep(.el-input__prefix) {
    margin-right: 8px;

    .el-icon {
      font-size: 16px;
      color: #999;
    }
  }

  :deep(.el-textarea__inner) {
    border-radius: 10px;
    border: 1px solid $borderColor;
    padding: 12px 15px;
    transition: all $move;

    &:hover {
      border-color: #b4d5fe;
    }

    &:focus {
      border-color: $color;
      box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.1);
    }
  }

  :deep(.el-select__wrapper) {
    border-radius: 10px;
    box-shadow: none;
    border: 1px solid $borderColor;
    padding: 4px 15px;
    transition: all $move;

    &:hover {
      border-color: #b4d5fe;
    }

    &.is-focus {
      border-color: $color;
      box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.1);
    }
  }

  :deep(.el-date-editor) {
    width: 100%;

    .el-input__wrapper {
      width: 100%;
    }
  }

  .form-actions {
    margin-top: 35px;
    padding-top: 25px;
    border-top: 1px dashed $borderColor;
    transition: border $move;

    :deep(.el-form-item__content) {
      justify-content: flex-start;
      gap: 15px;
    }
  }

  .submit-btn {
    min-width: 120px;
    height: 44px;
    font-size: 15px;
    font-weight: 600;
    border-radius: 10px;
    background: $color;
    border: none;
    transition: all $move;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 8px 25px rgba(83, 157, 253, 0.35);
    }
  }

  :deep(.el-button--default) {
    height: 44px;
    border-radius: 10px;
    font-weight: 500;

    &:hover {
      color: $color;
      border-color: $color;
    }
  }
}


// 过渡动画
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateY(15px);
}

.fade-leave-to {
  opacity: 0;
  transform: translateY(-15px);
}

// 响应式
@media (max-width: 800px) {
  .profile-container {
    flex-direction: column;
  }

  .user-side {
    width: 100%;
  }

  .settings-card {
    padding: 25px 20px;
  }

  .settings-tabs {
    .tab-item {
      flex: 1;
      text-align: center;
      padding: 12px 15px;
      font-size: 14px;
    }
  }
}
</style>


<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span>个人信息</span>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <!-- 基本信息标签页 -->
        <el-tab-pane label="基本信息" name="basic">
          <el-form
            ref="profileFormRef"
            :model="profileForm"
            :rules="profileRules"
            label-width="100px"
            class="profile-form"
          >
            <el-form-item label="头像">
              <div class="avatar-upload">
                <el-upload
                  class="avatar-uploader"
                  :show-file-list="false"
                  :before-upload="beforeAvatarUpload"
                  :on-success="handleAvatarSuccess"
                  action=""
                  accept="image/*"
                >
                  <img v-if="profileForm.avatar" :src="profileForm.avatar" class="avatar" />
                  <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
                </el-upload>
                <div class="avatar-upload-tip">
                  <p>💡 建议使用真实的个人照片，让朋友更容易认出你</p>
                  <p>支持 jpg、png 格式，文件大小不超过 5MB</p>
                </div>
              </div>
            </el-form-item>

            <el-form-item label="用户名">
              <el-input v-model="profileForm.username" disabled />
            </el-form-item>

            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="profileForm.nickname" placeholder="请输入昵称（将显示在个人主页）" maxlength="20" show-word-limit />
            </el-form-item>

            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="profileForm.realName" placeholder="请输入真实姓名" />
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>

            <el-form-item label="手机号" prop="phone">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>

            <el-form-item label="所属星系" prop="groupId">
              <el-select
                v-model="profileForm.groupId"
                placeholder="请选择您的星系"
                style="width: 100%"
                @change="handleGroupChange"
              >
                <el-option
                  v-for="group in groups"
                  :key="group.id"
                  :label="`${group.name} (${group.studentCount || 0}人)`"
                  :value="group.id"
                >
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span>{{ group.name }}</span>
                    <el-tag size="small" type="info">{{ group.studentCount || 0 }}人</el-tag>
                  </div>
                </el-option>
              </el-select>
              <div style="margin-top: 8px; font-size: 12px; color: #999;">
                💡 选择您想要加入的星系团队
              </div>
            </el-form-item>

            <el-form-item label="个人简介" prop="bio">
              <el-input
                v-model="profileForm.bio"
                type="textarea"
                :rows="3"
                placeholder="介绍一下自己..."
                maxlength="200"
                show-word-limit
              />
            </el-form-item>

            <el-form-item label="个人语录" prop="motto">
              <el-input
                v-model="profileForm.motto"
                type="textarea"
                :rows="2"
                placeholder="写一句你的座右铭..."
                maxlength="100"
                show-word-limit
              />
            </el-form-item>

            <el-form-item label="研究方向" prop="researchDirection">
              <el-input v-model="profileForm.researchDirection" placeholder="您的研究方向是什么？" />
            </el-form-item>

            <el-form-item label="注册时间">
              <el-input :value="formatDate(profileForm.createdAt)" disabled />
            </el-form-item>

            <el-form-item label="最后登录">
              <el-input :value="formatDate(profileForm.lastLoginTime)" disabled />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleUpdateProfile" :loading="loading">
                保存修改
              </el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 修改密码标签页 -->
        <el-tab-pane label="修改密码" name="password">
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-width="100px"
            class="password-form"
          >
            <el-form-item label="原密码" prop="oldPassword">
              <el-input
                v-model="passwordForm.oldPassword"
                type="password"
                placeholder="请输入原密码"
                show-password
              />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="passwordForm.newPassword"
                type="password"
                placeholder="请输入新密码（6-20位）"
                show-password
              />
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                show-password
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleChangePassword" :loading="passwordLoading">
                修改密码
              </el-button>
              <el-button @click="handleResetPassword">重置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { authAPI, spaceAPI } from '@/api'

const userStore = useUserStore()
const activeTab = ref('basic')
const loading = ref(false)
const passwordLoading = ref(false)

const profileFormRef = ref(null)
const passwordFormRef = ref(null)

const groups = ref([])

const profileForm = reactive({
  username: '',
  nickname: '',
  realName: '',
  email: '',
  phone: '',
  avatar: '',
  createdAt: '',
  lastLoginTime: '',
  groupId: null,
  bio: '',
  motto: '',
  researchDirection: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const profileRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度在2到20个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '暂无'

  try {
    const date = new Date(dateStr)
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    const seconds = String(date.getSeconds()).padStart(2, '0')

    return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
  } catch (error) {
    console.error('日期格式化失败:', error)
    return dateStr
  }
}

// 加载用户信息
const loadUserInfo = async () => {
  try {
    const res = await authAPI.getUserInfo()
    if (res.code === 200) {
      Object.assign(profileForm, res.data)
    }
  } catch (error) {
    ElMessage.error('获取用户信息失败')
  }
}

// 加载星系列表
const loadGroups = async () => {
  try {
    const res = await spaceAPI.getGalaxy()
    if (res.code === 200) {
      // 为每个组获取成员数量
      const groupsWithMembers = await Promise.all(
        res.data.map(async (group) => {
          try {
            const membersRes = await spaceAPI.getPlanetMembers(group.id)
            return {
              ...group,
              studentCount: membersRes.code === 200 ? membersRes.data.length : 0
            }
          } catch (error) {
            console.error(`获取组 ${group.id} 成员数量失败`, error)
            return {
              ...group,
              studentCount: 0
            }
          }
        })
      )
      groups.value = groupsWithMembers
    }
  } catch (error) {
    console.error('获取星系列表失败', error)
  }
}

// 处理星系选择变更
const handleGroupChange = (value) => {
  const selectedGroup = groups.value.find(g => g.id === value)
  if (selectedGroup) {
    ElMessage.info(`您选择了：${selectedGroup.name}`)
  }
}

// 更新个人信息
const handleUpdateProfile = async () => {
  await profileFormRef.value.validate()

  loading.value = true
  try {
    const res = await authAPI.updateUserInfo(profileForm)
    if (res.code === 200) {
      ElMessage.success('更新成功')
      // 更新 store 中的用户信息
      await userStore.getUserInfo()
      // 同步更新本地表单数据
      Object.assign(profileForm, userStore.userInfo)
    }
  } catch (error) {
    ElMessage.error(error.message || '更新失败')
  } finally {
    loading.value = false
  }
}

// 重置表单
const handleReset = () => {
  Object.assign(profileForm, userStore.userInfo)
}

// 头像上传前验证
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB!')
    return false
  }

  // 手动上传
  uploadAvatar(file)
  return false // 阻止自动上传
}

// 上传头像
const uploadAvatar = async (file) => {
  try {
    const res = await authAPI.uploadAvatar(file)
    if (res.code === 200) {
      profileForm.avatar = res.data.url
      ElMessage.success('头像上传成功')
      // 保存到服务器
      await authAPI.updateUserInfo({ avatar: res.data.url })
      // 更新本地store和localStorage
      userStore.userInfo.avatar = res.data.url
      localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    ElMessage.error('上传失败')
  }
}

// 修改密码
const handleChangePassword = async () => {
  await passwordFormRef.value.validate()

  passwordLoading.value = true
  try {
    const res = await authAPI.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      ElMessage.success('修改密码成功，请重新登录')
      // 清空表单
      handleResetPassword()
      // 跳转到登录页
      setTimeout(() => {
        userStore.logout()
        window.location.href = '/login'
      }, 1500)
    }
  } catch (error) {
    ElMessage.error(error.message || '修改密码失败')
  } finally {
    passwordLoading.value = false
  }
}

// 重置密码表单
const handleResetPassword = () => {
  passwordFormRef.value?.resetFields()
}

onMounted(() => {
  loadUserInfo()
  loadGroups()
})
</script>

<style scoped lang="scss">
.profile-container {
  padding: 30px;
  max-width: 900px;
  margin: 0 auto;
  animation: fadeIn 0.6s ease-out;
}

.profile-card {
  border-radius: 20px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  border: none;
  overflow: hidden;
  animation: slideInRight 0.6s ease-out;

  :deep(.el-card__header) {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    padding: 25px 30px;
    border-bottom: none;

    .card-header {
      font-size: 22px;
      font-weight: 700;
      color: #fff;
      letter-spacing: 1px;
    }
  }

  :deep(.el-card__body) {
    padding: 35px;
  }
}

:deep(.el-tabs) {
  .el-tabs__header {
    margin-bottom: 35px;
  }

  .el-tabs__item {
    font-size: 17px;
    font-weight: 600;
    color: #666;
    padding: 0 25px;
    height: 50px;
    line-height: 50px;
    transition: all 0.3s ease;

    &:hover {
      color: #667eea;
    }

    &.is-active {
      color: #667eea;
      font-weight: 700;
    }
  }

  .el-tabs__active-bar {
    height: 3px;
    background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
    border-radius: 3px;
  }
}

.profile-form,
.password-form {
  max-width: 600px;
  margin-top: 25px;

  :deep(.el-form-item__label) {
    font-weight: 700;
    color: #333;
    font-size: 15px;
    letter-spacing: 0.5px;
  }

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    padding: 10px 15px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
    transition: all 0.3s ease;

    &:hover {
      box-shadow: 0 4px 12px rgba(102, 126, 234, 0.2);
    }

    &.is-focus {
      box-shadow: 0 4px 20px rgba(102, 126, 234, 0.3);
    }
  }

  :deep(.el-input__inner) {
    &::placeholder {
      color: #c0c4cc;
      font-weight: 500;
    }
  }

  :deep(.el-button) {
    padding: 12px 30px;
    font-weight: 700;
    font-size: 15px;
    border-radius: 10px;
    letter-spacing: 0.5px;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);

    &.el-button--primary {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      border: none;
      box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);

      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 6px 20px rgba(102, 126, 234, 0.4);
      }

      &:active {
        transform: translateY(0);
      }
    }

    &:not(.el-button--primary) {
      &:hover {
        background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
        border-color: #667eea;
        color: #667eea;
      }
    }
  }
}

.avatar-upload {
  display: flex;
  align-items: center;
  gap: 25px;
}

.avatar-uploader {
  width: 140px;
  height: 140px;
  border: 3px dashed #d9d9d9;
  border-radius: 16px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  background: linear-gradient(135deg, #fafafa 0%, #f5f5f5 100%);

  &:hover {
    border-color: #667eea;
    transform: scale(1.05);
    box-shadow: 0 6px 20px rgba(102, 126, 234, 0.3);

    .avatar-uploader-icon {
      color: #667eea;
      transform: scale(1.1);
    }
  }
}

.avatar-uploader-icon {
  font-size: 40px;
  color: #8c939d;
  width: 140px;
  height: 140px;
  line-height: 140px;
  text-align: center;
  transition: all 0.3s ease;
}

.avatar {
  width: 140px;
  height: 140px;
  display: block;
  object-fit: cover;
  border-radius: 12px;
}

.avatar-upload-tip {
  p {
    margin: 0;
    font-size: 13px;
    color: #999;
    line-height: 1.8;
    font-weight: 500;
    padding: 8px 12px;
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.05) 0%, rgba(118, 75, 162, 0.05) 100%);
    border-radius: 8px;
    border-left: 3px solid #667eea;
  }
}

:deep(.el-switch) {
  &.is-checked {
    .el-switch__core {
      background-color: #667eea;
      border-color: #667eea;
    }
  }

  .el-switch__core {
    border-color: #dcdfe6;
    transition: all 0.3s ease;
  }
}
</style>

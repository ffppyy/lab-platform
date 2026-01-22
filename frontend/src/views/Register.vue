<template>
  <div class="login-wrapper">
    <!-- 背景层 - 轮播 -->
    <div class="login-bg">
      <div
        v-for="(bg, index) in backgrounds"
        :key="index"
        class="login-bg-inner"
        :class="{ active: activeIndex === index, animation: activeIndex === index }"
        :style="{ backgroundImage: `url(${bg})` }"
      ></div>
    </div>

    <!-- 主内容容器 -->
    <div class="login-container">
      <!-- 左侧：品牌信息 -->
      <div class="login-brand">
        <div class="brand-logo">
          <img src="@/assets/image/logo.png" alt="Lab Logo">
        </div>
        <h1 class="brand-title">实验室协作平台</h1>
        <p class="brand-tagline">让科研协作更简单，让知识分享更高效</p>
        <div class="brand-features">
          <div class="feature-item">
            <span class="feature-icon">🌟</span>
            <span>星际空间 - 探索导师与成员</span>
          </div>
          <div class="feature-item">
            <span class="feature-icon">📚</span>
            <span>知识库 - 共享学习资源</span>
          </div>
          <div class="feature-item">
            <span class="feature-icon">💬</span>
            <span>动态墙 - 分享科研日常</span>
          </div>
          <div class="feature-item">
            <span class="feature-icon">🎓</span>
            <span>名人堂 - 校友风采展示</span>
          </div>
        </div>
      </div>

      <!-- 右侧：登录/注册表单 -->
      <div class="login-form-wrapper">
        <div class="login-card">
          <!-- Tab 切换 -->
          <div class="form-tabs">
            <button
              class="tab-btn"
              :class="{ active: activeTab === 'login' }"
              @click="activeTab = 'login'"
            >
              登录
            </button>
            <button
              class="tab-btn"
              :class="{ active: activeTab === 'register' }"
              @click="activeTab = 'register'"
            >
              注册
            </button>
            <div class="tab-indicator" :class="{ 'register': activeTab === 'register' }"></div>
          </div>

          <!-- 登录表单 -->
          <Transition name="fade" mode="out-in">
            <div v-if="activeTab === 'login'" key="login" class="form-content">
              <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" class="auth-form">
                <el-form-item prop="username">
                  <el-input
                    v-model="loginForm.username"
                    placeholder="用户名"
                    size="large"
                    :prefix-icon="User"
                  />
                </el-form-item>
                <el-form-item prop="password">
                  <el-input
                    v-model="loginForm.password"
                    type="password"
                    placeholder="密码"
                    size="large"
                    :prefix-icon="Lock"
                    show-password
                    @keyup.enter="handleLogin"
                  />
                </el-form-item>
                <el-form-item>
                  <button
                    type="button"
                    class="submit-btn"
                    :class="{ loading: loading }"
                    :disabled="loading"
                    @click="handleLogin"
                  >
                    <span v-if="!loading">登 录</span>
                    <span v-else class="loading-text">
                      <span class="dot"></span>
                      <span class="dot"></span>
                      <span class="dot"></span>
                    </span>
                  </button>
                </el-form-item>
              </el-form>
              <p class="form-tip">还没有账号？<a @click="activeTab = 'register'">立即注册</a></p>
            </div>

            <!-- 注册表单 -->
            <div v-else key="register" class="form-content">
              <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" class="auth-form">
                <el-form-item prop="username">
                  <el-input
                    v-model="registerForm.username"
                    placeholder="用户名"
                    size="large"
                    :prefix-icon="User"
                  />
                </el-form-item>
                <el-form-item prop="password">
                  <el-input
                    v-model="registerForm.password"
                    type="password"
                    placeholder="密码"
                    size="large"
                    :prefix-icon="Lock"
                    show-password
                  />
                </el-form-item>
                <el-form-item prop="confirmPassword">
                  <el-input
                    v-model="registerForm.confirmPassword"
                    type="password"
                    placeholder="确认密码"
                    size="large"
                    :prefix-icon="Lock"
                    show-password
                  />
                </el-form-item>
                <el-form-item prop="nickname">
                  <el-input
                    v-model="registerForm.nickname"
                    placeholder="昵称（显示在个人主页）"
                    size="large"
                    :prefix-icon="UserFilled"
                  />
                </el-form-item>
                <el-form-item prop="realName">
                  <el-input
                    v-model="registerForm.realName"
                    placeholder="真实姓名（仅身份识别）"
                    size="large"
                    :prefix-icon="Postcard"
                  />
                </el-form-item>
                <el-form-item prop="email">
                  <el-input
                    v-model="registerForm.email"
                    placeholder="邮箱（可选）"
                    size="large"
                    :prefix-icon="Message"
                  />
                </el-form-item>
                <el-form-item prop="inviteCode">
                  <el-input
                    v-model="registerForm.inviteCode"
                    type="password"
                    placeholder="注册口令（联系管理员获取）"
                    size="large"
                    :prefix-icon="Key"
                    show-password
                  />
                </el-form-item>
                <el-form-item>
                  <button
                    type="button"
                    class="submit-btn"
                    :class="{ loading: loading }"
                    :disabled="loading"
                    @click="handleRegister"
                  >
                    <span v-if="!loading">注 册</span>
                    <span v-else class="loading-text">
                      <span class="dot"></span>
                      <span class="dot"></span>
                      <span class="dot"></span>
                    </span>
                  </button>
                </el-form-item>
              </el-form>
              <p class="form-tip">已有账号？<a @click="activeTab = 'login'">返回登录</a></p>
            </div>
          </Transition>
        </div>
      </div>
    </div>

    <!-- 底部版权 -->
    <footer class="login-footer">
      <p>Copyright © 2024-present 实验室协作平台 | Powered by Vue 3</p>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'
import { User, Lock, UserFilled, Postcard, Message, Key } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const loading = ref(false)

const loginFormRef = ref()
const registerFormRef = ref()

// 背景图片轮换
const backgrounds = [
  'https://images.unsplash.com/photo-1462331940025-496dfbfc7564?w=1920&q=80',
  'https://images.unsplash.com/photo-1419242902214-272b3f66ee7a?w=1920&q=80',
  'https://images.unsplash.com/photo-1464802686167-b939a6910659?w=1920&q=80',
  'https://images.unsplash.com/photo-1516339901601-2e1b62dc0c45?w=1920&q=80'
]

const activeIndex = ref(0)
let bgTimer = null

onMounted(() => {
  bgTimer = setInterval(() => {
    activeIndex.value = (activeIndex.value + 1) % backgrounds.length
  }, 8000)
})

onUnmounted(() => {
  if (bgTimer) {
    clearInterval(bgTimer)
  }
})

const loginForm = ref({
  username: '',
  password: ''
})

const registerForm = ref({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  nickname: '',
  realName: '',
  inviteCode: ''
})

const validatePass = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请输入密码'))
  } else {
    if (registerForm.value.confirmPassword !== '') {
      registerFormRef.value.validateField('confirmPassword')
    }
    callback()
  }
}

const validatePass2 = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.value.password) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度在3到20个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, validator: validatePass, trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validatePass2, trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度在2到20个字符', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' }
  ],
  inviteCode: [
    { required: true, message: '请输入注册口令', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  await loginFormRef.value.validate()
  loading.value = true

  try {
    await userStore.login(loginForm.value)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  await registerFormRef.value.validate()
  loading.value = true

  try {
    await userStore.register(registerForm.value)
    ElMessage.success('注册成功，请登录')
    activeTab.value = 'login'
    loginForm.value.username = registerForm.value.username
  } catch (error) {
    ElMessage.error(error.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
/**
 * Login Page - pengzhanbo.cn Style
 */

.login-wrapper {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  min-height: 100vh;
  overflow: hidden;
}

// ========================================
// Background Layer
// ========================================
.login-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
  pointer-events: none;
  background: linear-gradient(to bottom, rgba(255,255,255,0.15) 0%, rgba(0,0,0,0.15) 100%),
    radial-gradient(at top center, rgba(255,255,255,0.40) 0%, rgba(0,0,0,0.40) 120%) #989898;
  background-blend-mode: multiply, multiply;
}

.login-bg-inner {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-repeat: no-repeat;
  background-size: cover;
  background-position: center;
  opacity: 0;
  transition: opacity 1.5s ease-in-out;

  &.active {
    opacity: 1;
  }

  &.animation {
    animation: login-bg-ani 10s ease-in-out infinite;
  }
}

@keyframes login-bg-ani {
  0% { transform: scale(1); }
  50% { transform: scale(1.1); }
  100% { transform: scale(1); }
}

.login-bg::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.25);
  z-index: 1;
}

// ========================================
// Main Container
// ========================================
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  z-index: 2;
  max-width: 1200px;
  min-height: 100vh;
  margin: 0 auto;
  padding: 40px 24px 80px;
  gap: 80px;

  @media (max-width: 960px) {
    flex-direction: column;
    gap: 40px;
    padding: 60px 24px 100px;
  }
}

// ========================================
// Brand Section (Left)
// ========================================
.login-brand {
  flex: 1;
  max-width: 480px;
  color: rgba(255, 255, 255, 0.95);
  text-align: center;

  @media (min-width: 961px) {
    text-align: left;
  }
}

.brand-logo {
  width: 100px;
  height: 100px;
  margin: 0 auto 24px;
  padding: 4px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  border: 2px solid rgba(255, 255, 255, 0.2);
  overflow: hidden;

  @media (min-width: 961px) {
    margin: 0 0 24px 0;
  }

  img {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
  }
}

.brand-title {
  font-size: 42px;
  font-weight: 700;
  margin: 0 0 16px;
  font-family: 'Ma Shan Zheng', sans-serif;
  text-shadow: 2px 2px 8px rgba(0, 0, 0, 0.3);
  letter-spacing: 2px;

  @media (max-width: 640px) {
    font-size: 32px;
  }
}

.brand-tagline {
  font-size: 18px;
  margin: 0 0 32px;
  opacity: 0.9;
  font-weight: 300;
  letter-spacing: 1px;
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 16px;

  @media (max-width: 960px) {
    display: none;
  }
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  transition: all 0.3s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.15);
    transform: translateX(4px);
  }

  .feature-icon {
    font-size: 20px;
  }

  span:last-child {
    font-size: 14px;
    opacity: 0.9;
  }
}

// ========================================
// Login Card (Right)
// ========================================
.login-form-wrapper {
  flex-shrink: 0;
  width: 100%;
  max-width: 420px;
}

.login-card {
  background: rgba(0, 0, 0, 0.35);
  backdrop-filter: blur(20px);
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  padding: 40px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);

  @media (max-width: 480px) {
    padding: 32px 24px;
  }
}

// ========================================
// Tab Styles
// ========================================
.form-tabs {
  display: flex;
  position: relative;
  margin-bottom: 32px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.15);
}

.tab-btn {
  flex: 1;
  padding: 12px 0;
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.6);
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;

  &.active {
    color: rgba(255, 255, 255, 0.95);
  }

  &:hover:not(.active) {
    color: rgba(255, 255, 255, 0.8);
  }
}

.tab-indicator {
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 50%;
  height: 2px;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 2px;
  transition: transform 0.3s ease;

  &.register {
    transform: translateX(100%);
  }
}

// ========================================
// Form Styles
// ========================================
.form-content {
  min-height: 300px;
}

.auth-form {
  :deep(.el-form-item) {
    margin-bottom: 20px;
  }

  :deep(.el-input) {
    --el-input-bg-color: rgba(255, 255, 255, 0.08);
    --el-input-border-color: rgba(255, 255, 255, 0.15);
    --el-input-hover-border-color: rgba(255, 255, 255, 0.3);
    --el-input-focus-border-color: rgba(255, 255, 255, 0.6);
    --el-input-text-color: rgba(255, 255, 255, 0.95);
    --el-input-placeholder-color: rgba(255, 255, 255, 0.5);
  }

  :deep(.el-input__wrapper) {
    background-color: rgba(255, 255, 255, 0.08);
    border-radius: 8px;
    box-shadow: none;
    border: 1px solid rgba(255, 255, 255, 0.15);
    transition: all 0.3s ease;

    &:hover {
      border-color: rgba(255, 255, 255, 0.3);
    }

    &.is-focus {
      border-color: rgba(255, 255, 255, 0.6);
      box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.1);
    }
  }

  :deep(.el-input__prefix) {
    color: rgba(255, 255, 255, 0.6);
  }

  :deep(.el-input__suffix) {
    color: rgba(255, 255, 255, 0.6);
  }

  :deep(.el-form-item__error) {
    color: #ff6b6b;
    font-size: 12px;
    padding-top: 4px;
  }
}

// ========================================
// Submit Button
// ========================================
.submit-btn {
  width: 100%;
  height: 48px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(10px);
  color: rgba(255, 255, 255, 0.95);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 4px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: -100%;
    width: 100%;
    height: 100%;
    background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.15), transparent);
    transition: left 0.5s ease;
  }

  &:hover:not(:disabled) {
    background: rgba(255, 255, 255, 0.25);
    border-color: rgba(255, 255, 255, 0.5);
    transform: translateY(-2px);
    box-shadow: 0 8px 25px rgba(0, 0, 0, 0.2);

    &::before {
      left: 100%;
    }
  }

  &:active:not(:disabled) {
    transform: translateY(0);
  }

  &:disabled {
    cursor: not-allowed;
    opacity: 0.6;
  }
}

.loading-text {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;

  .dot {
    width: 8px;
    height: 8px;
    background: white;
    border-radius: 50%;
    animation: loading-bounce 1.4s infinite ease-in-out both;

    &:nth-child(1) {
      animation-delay: -0.32s;
    }

    &:nth-child(2) {
      animation-delay: -0.16s;
    }
  }
}

@keyframes loading-bounce {
  0%, 80%, 100% {
    transform: scale(0);
  }
  40% {
    transform: scale(1);
  }
}

// ========================================
// Form Tip
// ========================================
.form-tip {
  text-align: center;
  margin-top: 20px;
  color: rgba(255, 255, 255, 0.6);
  font-size: 14px;

  a {
    color: rgba(255, 255, 255, 0.9);
    cursor: pointer;
    transition: all 0.3s ease;
    border-bottom: 1px solid transparent;

    &:hover {
      color: white;
      border-bottom-color: rgba(255, 255, 255, 0.5);
    }
  }
}

// ========================================
// Footer
// ========================================
.login-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  width: 100%;
  padding: 16px 0;
  text-align: center;
  z-index: 10;
  background: rgba(0, 0, 0, 0.3);
  backdrop-filter: blur(10px);

  p {
    margin: 0;
    color: rgba(255, 255, 255, 0.7);
    font-size: 13px;
  }
}

// ========================================
// Transitions
// ========================================
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateX(10px);
}

.fade-leave-to {
  opacity: 0;
  transform: translateX(-10px);
}
</style>

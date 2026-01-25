<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/User'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { User, Lock, EditPen, Postcard, Message, Key } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

// 登录页背景图 - 星空
const bannerImage = 'https://images.unsplash.com/photo-1419242902214-272b3f66ee7a?w=1920&q=80'

const activeTab = ref<'login' | 'register'>('login')
const loading = ref(false)

const loginFormRef = ref<FormInstance>()
const registerFormRef = ref<FormInstance>()

// 平台特色
const features = [
  { icon: "🌌", title: "星际空间", desc: "探索实验室成员的星球" },
  { icon: "📚", title: "知识库", desc: "共享学习资料与文档" },
  { icon: "🏆", title: "名人堂", desc: "历届优秀毕业生风采" },
  { icon: "💬", title: "动态墙", desc: "分享日常与心得体会" }
]

interface LoginForm {
  username: string
  password: string
}

interface RegisterForm {
  username: string
  password: string
  confirmPassword: string
  email: string
  nickname: string
  realName: string
  inviteCode: string
}

const loginForm = ref<LoginForm>({
  username: '',
  password: ''
})

const registerForm = ref<RegisterForm>({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  nickname: '',
  realName: '',
  inviteCode: ''
})

const validatePass = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (value === '') {
    callback(new Error('请输入密码'))
  } else {
    if (registerForm.value.confirmPassword !== '') {
      registerFormRef.value?.validateField('confirmPassword')
    }
    callback()
  }
}

const validatePass2 = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.value.password) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const loginRules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules: FormRules = {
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
  if (!loginFormRef.value) return
  await loginFormRef.value.validate()
  loading.value = true

  try {
    await userStore.login(loginForm.value)
    // 等待 DOM 更新
    await nextTick()
    ElMessage.success('登录成功')
    // 获取重定向地址或默认跳转到首页
    const redirect = (router.currentRoute.value.query.redirect as string) || '/'
    // 使用 window.location 确保完整刷新，解决跨布局跳转时的状态同步问题
    window.location.href = redirect
  } catch (error) {
    ElMessage.error((error as Error).message || '登录失败')
    loading.value = false
  }
}

const handleRegister = async () => {
  if (!registerFormRef.value) return
  await registerFormRef.value.validate()
  loading.value = true

  try {
    await userStore.register({
      username: registerForm.value.username,
      password: registerForm.value.password,
      nickname: registerForm.value.nickname,
      email: registerForm.value.email
    }, registerForm.value.inviteCode)
    ElMessage.success('注册成功，请登录')
    activeTab.value = 'login'
    loginForm.value.username = registerForm.value.username
  } catch (error) {
    ElMessage.error((error as Error).message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page" :style="{ backgroundImage: `url(${bannerImage})` }">
    <!-- 背景遮罩 -->
    <div class="bg-overlay"></div>

    <!-- 星星动画 -->
    <div class="stars">
      <div class="star" v-for="i in 50" :key="i"></div>
    </div>

    <!-- 主体内容 -->
    <div class="auth-wrapper">
      <!-- 标题区域 -->
      <div class="auth-header">
        <h1 class="main-title">实验室协作平台</h1>
        <p class="main-subtitle">探索 · 创新 · 协作 · 传承</p>
      </div>

      <!-- 毛玻璃卡片容器 -->
      <div class="glass-container">
        <!-- 左侧：品牌信息 -->
        <div class="brand-side">
          <div class="brand-header">
            <div class="brand-logo">🔬</div>
            <h2 class="brand-title">欢迎加入</h2>
            <p class="brand-desc">开启您的科研协作之旅</p>
          </div>

          <div class="features-list">
            <div class="feature-item" v-for="item in features" :key="item.title">
              <span class="feature-icon">{{ item.icon }}</span>
              <div class="feature-info">
                <span class="feature-title">{{ item.title }}</span>
                <span class="feature-desc">{{ item.desc }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧：登录/注册表单 -->
        <div class="auth-card">
          <!-- Tab 切换 -->
          <div class="auth-tabs">
            <div
              class="tab-item"
              :class="{ active: activeTab === 'login' }"
              @click="activeTab = 'login'"
            >
              登录
            </div>
            <div
              class="tab-item"
              :class="{ active: activeTab === 'register' }"
              @click="activeTab = 'register'"
            >
              注册
            </div>
          </div>

          <!-- 登录表单 -->
          <Transition name="fade" mode="out-in">
            <div v-if="activeTab === 'login'" key="login" class="form-wrapper">
              <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules">
                <el-form-item prop="username">
                  <el-input
                    v-model="loginForm.username"
                    placeholder="用户名"
                    size="large"
                  >
                    <template #prefix>
                      <el-icon><User /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="password">
                  <el-input
                    v-model="loginForm.password"
                    type="password"
                    placeholder="密码"
                    size="large"
                    show-password
                    @keyup.enter="handleLogin"
                  >
                    <template #prefix>
                      <el-icon><Lock /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item>
                  <el-button
                    type="primary"
                    size="large"
                    :loading="loading"
                    class="submit-btn"
                    @click="handleLogin"
                  >
                    登 录
                  </el-button>
                </el-form-item>
              </el-form>

              <p class="form-tip">还没有账号？<a @click="activeTab = 'register'">立即注册</a></p>
            </div>

            <!-- 注册表单 -->
            <div v-else key="register" class="form-wrapper register-form">
              <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules">
                <el-form-item prop="username">
                  <el-input
                    v-model="registerForm.username"
                    placeholder="用户名"
                    size="large"
                  >
                    <template #prefix>
                      <el-icon><User /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="password">
                  <el-input
                    v-model="registerForm.password"
                    type="password"
                    placeholder="密码"
                    size="large"
                    show-password
                  >
                    <template #prefix>
                      <el-icon><Lock /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="confirmPassword">
                  <el-input
                    v-model="registerForm.confirmPassword"
                    type="password"
                    placeholder="确认密码"
                    size="large"
                    show-password
                  >
                    <template #prefix>
                      <el-icon><Lock /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="nickname">
                  <el-input
                    v-model="registerForm.nickname"
                    placeholder="昵称（显示在个人主页）"
                    size="large"
                  >
                    <template #prefix>
                      <el-icon><EditPen /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="realName">
                  <el-input
                    v-model="registerForm.realName"
                    placeholder="真实姓名（仅身份识别）"
                    size="large"
                  >
                    <template #prefix>
                      <el-icon><Postcard /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="email">
                  <el-input
                    v-model="registerForm.email"
                    placeholder="邮箱（可选）"
                    size="large"
                  >
                    <template #prefix>
                      <el-icon><Message /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item prop="inviteCode">
                  <el-input
                    v-model="registerForm.inviteCode"
                    type="password"
                    placeholder="注册口令（联系管理员获取）"
                    size="large"
                    show-password
                  >
                    <template #prefix>
                      <el-icon><Key /></el-icon>
                    </template>
                  </el-input>
                </el-form-item>

                <el-form-item>
                  <el-button
                    type="primary"
                    size="large"
                    :loading="loading"
                    class="submit-btn"
                    @click="handleRegister"
                  >
                    注 册
                  </el-button>
                </el-form-item>
              </el-form>

              <p class="form-tip">已有账号？<a @click="activeTab = 'login'">返回登录</a></p>
            </div>
          </Transition>
        </div>
      </div>

      <!-- 底部版权 -->
      <div class="auth-footer">
        <p>Lab Platform © 2024 - Present</p>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// 全屏背景页面
.auth-page {
  position: relative;
  min-height: 100vh;
  background-size: cover;
  background-position: center;
  background-attachment: fixed;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

// 背景遮罩
.bg-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    135deg,
    rgba(10, 15, 30, 0.85) 0%,
    rgba(20, 30, 60, 0.75) 50%,
    rgba(30, 40, 80, 0.85) 100%
  );
  z-index: 1;
}

// 星星动画
.stars {
  position: absolute;
  inset: 0;
  z-index: 2;
  pointer-events: none;
  overflow: hidden;

  .star {
    position: absolute;
    width: 3px;
    height: 3px;
    background: #fff;
    border-radius: 50%;
    opacity: 0;
    animation: twinkle 4s infinite;

    @for $i from 1 through 50 {
      &:nth-child(#{$i}) {
        left: random(100) * 1%;
        top: random(100) * 1%;
        animation-delay: random(40) * 0.1s;
        animation-duration: 3s + random(20) * 0.1s;
      }
    }
  }
}

@keyframes twinkle {
  0%, 100% {
    opacity: 0;
    transform: scale(0.5);
  }
  50% {
    opacity: 0.8;
    transform: scale(1);
  }
}

// 主体内容
.auth-wrapper {
  position: relative;
  z-index: 10;
  width: 100%;
  max-width: 950px;
  padding: 40px 20px;
}

// 标题区域
.auth-header {
  text-align: center;
  margin-bottom: 40px;
  animation: fadeInDown 0.8s ease;

  .main-title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin: 0 0 15px;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
    letter-spacing: 6px;
  }

  .main-subtitle {
    color: rgba(255, 255, 255, 0.8);
    font-size: 16px;
    margin: 0;
    letter-spacing: 10px;
  }
}

@keyframes fadeInDown {
  from {
    opacity: 0;
    transform: translateY(-30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 毛玻璃容器
.glass-container {
  display: flex;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  box-shadow:
    0 25px 50px rgba(0, 0, 0, 0.3),
    inset 0 1px 1px rgba(255, 255, 255, 0.1);
  overflow: hidden;
  animation: fadeInUp 0.8s ease 0.2s both;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

// 左侧品牌信息
.brand-side {
  flex: 1;
  padding: 50px 40px;
  background: linear-gradient(
    135deg,
    rgba(83, 157, 253, 0.3) 0%,
    rgba(99, 102, 241, 0.3) 100%
  );
  border-right: 1px solid rgba(255, 255, 255, 0.1);

  .brand-header {
    text-align: center;
    margin-bottom: 35px;
  }

  .brand-logo {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 70px;
    height: 70px;
    font-size: 36px;
    background: rgba(255, 255, 255, 0.15);
    backdrop-filter: blur(10px);
    border-radius: 20px;
    margin-bottom: 20px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  }

  .brand-title {
    font-size: 26px;
    font-weight: 600;
    margin: 0 0 10px;
    color: #fff;
  }

  .brand-desc {
    font-size: 14px;
    color: rgba(255, 255, 255, 0.8);
    margin: 0;
  }
}

.features-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 14px 18px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 14px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  transition: all 0.3s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.15);
    transform: translateX(5px);
    border-color: rgba(255, 255, 255, 0.15);
  }

  .feature-icon {
    font-size: 24px;
    flex-shrink: 0;
  }

  .feature-info {
    display: flex;
    flex-direction: column;
    gap: 4px;

    .feature-title {
      font-size: 15px;
      font-weight: 500;
      color: #fff;
    }

    .feature-desc {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.6);
    }
  }
}

// 右侧登录卡片
.auth-card {
  width: 420px;
  padding: 45px 40px;
  background: rgba(255, 255, 255, 0.05);
}

// Tab 切换
.auth-tabs {
  display: flex;
  margin-bottom: 30px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  padding: 5px;

  .tab-item {
    flex: 1;
    text-align: center;
    padding: 12px 0;
    font-size: 15px;
    color: rgba(255, 255, 255, 0.6);
    cursor: pointer;
    border-radius: 10px;
    transition: all 0.3s ease;

    &:hover {
      color: rgba(255, 255, 255, 0.9);
    }

    &.active {
      color: #fff;
      font-weight: 600;
      background: rgba(83, 157, 253, 0.5);
      box-shadow: 0 4px 15px rgba(83, 157, 253, 0.3);
    }
  }
}

// 表单样式
.form-wrapper {
  &.register-form {
    max-height: 420px;
    overflow-y: auto;
    padding-right: 5px;

    &::-webkit-scrollbar {
      width: 4px;
    }

    &::-webkit-scrollbar-track {
      background: rgba(255, 255, 255, 0.05);
      border-radius: 2px;
    }

    &::-webkit-scrollbar-thumb {
      background: rgba(255, 255, 255, 0.2);
      border-radius: 2px;
    }
  }

  :deep(.el-form-item) {
    margin-bottom: 20px;
  }

  :deep(.el-input__wrapper) {
    border-radius: 12px;
    box-shadow: none;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.1);
    padding: 4px 15px;
    transition: all 0.3s ease;

    .el-input__inner {
      color: #fff;

      &::placeholder {
        color: rgba(255, 255, 255, 0.4);
      }
    }

    &:hover {
      border-color: rgba(255, 255, 255, 0.25);
      background: rgba(255, 255, 255, 0.12);
    }

    &.is-focus {
      border-color: rgba(83, 157, 253, 0.6);
      background: rgba(255, 255, 255, 0.12);
      box-shadow: 0 0 0 3px rgba(83, 157, 253, 0.15);
    }
  }

  :deep(.el-input__prefix) {
    color: rgba(255, 255, 255, 0.5);
    margin-right: 10px;
  }

  :deep(.el-input__suffix) {
    color: rgba(255, 255, 255, 0.5);
  }

  :deep(.el-form-item__error) {
    color: #ff6b6b;
  }

  .submit-btn {
    width: 100%;
    height: 48px;
    font-size: 16px;
    font-weight: 600;
    letter-spacing: 6px;
    border-radius: 12px;
    background: linear-gradient(135deg, #539dfd 0%, #6366f1 100%);
    border: none;
    transition: all 0.3s ease;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 10px 30px rgba(83, 157, 253, 0.4);
    }

    &:active {
      transform: translateY(0);
    }
  }
}

// 表单提示
.form-tip {
  text-align: center;
  margin-top: 20px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 14px;

  a {
    color: #539dfd;
    cursor: pointer;
    font-weight: 500;
    transition: all 0.3s ease;

    &:hover {
      color: #6366f1;
      text-decoration: underline;
    }
  }
}

// 底部版权
.auth-footer {
  text-align: center;
  margin-top: 30px;
  animation: fadeInUp 0.8s ease 0.4s both;

  p {
    color: rgba(255, 255, 255, 0.4);
    font-size: 13px;
    margin: 0;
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
@media (max-width: 900px) {
  .auth-page {
    align-items: flex-start;
    padding-top: 20px;
  }

  .auth-wrapper {
    padding: 20px 15px;
  }

  .auth-header {
    margin-bottom: 25px;
  }

  .glass-container {
    flex-direction: column;
  }

  .brand-side {
    padding: 30px 25px;
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);

    .brand-header {
      margin-bottom: 20px;
    }

    .brand-logo {
      width: 55px;
      height: 55px;
      font-size: 28px;
    }

    .brand-title {
      font-size: 20px;
    }
  }

  .features-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 10px;
  }

  .feature-item {
    padding: 10px 12px;

    .feature-info .feature-desc {
      display: none;
    }
  }

  .auth-card {
    width: 100%;
    padding: 30px 25px;
  }

  // 减少星星数量提升性能
  .stars .star:nth-child(n+30) {
    display: none;
  }
}

@media (max-width: 480px) {
  .auth-page {
    min-height: 100vh;
    min-height: 100dvh; // 动态视口高度，解决移动端地址栏问题
  }

  .auth-wrapper {
    padding: 15px 12px;
  }

  .auth-header {
    margin-bottom: 20px;

    .main-title {
      font-size: 24px;
      letter-spacing: 2px;
    }

    .main-subtitle {
      font-size: 12px;
      letter-spacing: 4px;
    }
  }

  .glass-container {
    border-radius: 16px;
  }

  .brand-side {
    padding: 20px 18px;

    .brand-header {
      margin-bottom: 15px;
    }

    .brand-logo {
      width: 50px;
      height: 50px;
      font-size: 24px;
      border-radius: 14px;
      margin-bottom: 12px;
    }

    .brand-title {
      font-size: 18px;
      margin-bottom: 6px;
    }

    .brand-desc {
      font-size: 13px;
    }
  }

  .features-list {
    grid-template-columns: 1fr 1fr;
    gap: 8px;
  }

  .feature-item {
    padding: 10px 8px;
    flex-direction: column;
    text-align: center;
    gap: 6px;
    border-radius: 10px;

    .feature-icon {
      font-size: 20px;
    }

    .feature-info .feature-title {
      font-size: 12px;
    }
  }

  .auth-card {
    padding: 22px 18px;
  }

  .auth-tabs {
    margin-bottom: 20px;
    padding: 4px;

    .tab-item {
      padding: 10px 0;
      font-size: 14px;
    }
  }

  .form-wrapper {
    &.register-form {
      max-height: 350px;
    }

    :deep(.el-form-item) {
      margin-bottom: 16px;
    }

    :deep(.el-input__wrapper) {
      padding: 2px 12px;
    }

    .submit-btn {
      height: 44px;
      font-size: 15px;
      letter-spacing: 4px;
    }
  }

  .form-tip {
    margin-top: 15px;
    font-size: 13px;
  }

  .auth-footer {
    margin-top: 20px;

    p {
      font-size: 12px;
    }
  }

  // 进一步减少星星
  .stars .star:nth-child(n+20) {
    display: none;
  }
}

// 超小屏幕（如 iPhone SE）
@media (max-width: 375px) {
  .auth-header {
    .main-title {
      font-size: 20px;
    }

    .main-subtitle {
      font-size: 11px;
      letter-spacing: 3px;
    }
  }

  .brand-side {
    padding: 16px 14px;

    .brand-logo {
      width: 45px;
      height: 45px;
      font-size: 22px;
    }

    .brand-title {
      font-size: 16px;
    }
  }

  .feature-item {
    padding: 8px 6px;

    .feature-icon {
      font-size: 18px;
    }

    .feature-info .feature-title {
      font-size: 11px;
    }
  }

  .auth-card {
    padding: 18px 14px;
  }
}

// 横屏模式优化
@media (max-height: 500px) and (orientation: landscape) {
  .auth-page {
    align-items: flex-start;
    padding: 10px 0;
  }

  .auth-header {
    margin-bottom: 15px;

    .main-title {
      font-size: 22px;
    }

    .main-subtitle {
      display: none;
    }
  }

  .brand-side {
    display: none;
  }

  .auth-card {
    padding: 20px;
  }

  .form-wrapper.register-form {
    max-height: 200px;
  }

  .auth-footer {
    display: none;
  }
}
</style>

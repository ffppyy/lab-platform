import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Register.vue'),
    meta: { title: '登录/注册', requiresAuth: false }
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页', requiresAuth: true }
  },
  {
    path: '/app',
    component: () => import('@/layout/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: 'space',
        name: 'Space',
        component: () => import('@/views/Space/Galaxy.vue'),
        meta: { title: '星际空间' }
      },
      {
        path: 'planet/:id',
        name: 'PlanetDetail',
        component: () => import('@/views/Space/PlanetDetail.vue'),
        meta: { title: '导师星球' }
      },
      {
        path: 'user/:id',
        name: 'UserProfile',
        component: () => import('@/views/Space/UserProfile.vue'),
        meta: { title: '个人名片' }
      },
      {
        path: 'homepage/:id',
        name: 'UserHomepage',
        component: () => import('@/views/Space/UserHomepage.vue'),
        meta: { title: '个人主页' }
      },
      {
        path: 'docs',
        name: 'Documents',
        component: () => import('@/views/Document/List.vue'),
        meta: { title: '知识库' }
      },
      {
        path: 'docs/:id',
        name: 'DocumentDetail',
        component: () => import('@/views/Document/Detail.vue'),
        meta: { title: '文档详情' }
      },
      {
        path: 'moments',
        name: 'Moments',
        component: () => import('@/views/Moment/Timeline.vue'),
        meta: { title: '动态墙' }
      },
      {
        path: 'treehole',
        name: 'TreeHole',
        component: () => import('@/views/TreeHole/List.vue'),
        meta: { title: '匿名树洞' }
      },
      {
        path: 'publications',
        name: 'Publications',
        component: () => import('@/views/Publication/List.vue'),
        meta: { title: '论文成果' }
      },
      {
        path: 'publications/:id',
        name: 'PublicationDetail',
        component: () => import('@/views/Publication/Detail.vue'),
        meta: { title: '论文详情' }
      },
      {
        path: 'hall-of-fame',
        name: 'HallOfFame',
        component: () => import('@/views/HallOfFame/List.vue'),
        meta: { title: '名人堂' }
      },
      {
        path: 'birthday',
        name: 'Birthday',
        component: () => import('@/views/Birthday/List.vue'),
        meta: { title: '生日祝福' }
      },
      {
        path: 'snowball',
        name: 'Snowball',
        component: () => import('@/views/Game/Snowball.vue'),
        meta: { title: '打雪仗' }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/Notification/List.vue'),
        meta: { title: '消息通知' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人信息' }
      },
      {
        path: 'ai',
        name: 'AI',
        component: () => import('@/views/AI/Agent.vue'),
        meta: { title: 'AI 研究助手' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 如果有保存的位置（比如通过浏览器后退按钮），则返回到该位置
    if (savedPosition) {
      return savedPosition
    }
    // 否则滚动到顶部
    return { top: 0, behavior: 'smooth' }
  }
})

// 路由守卫
router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  if (to.meta.title) {
    document.title = `${to.meta.title} - 实验室协作平台`
  }

  // 检查是否需要认证
  const requiresAuth = to.matched.some(record => record.meta.requiresAuth !== false)

  if (requiresAuth) {
    const userStore = useUserStore()
    
    // 如果没有token，跳转到登录页
    if (!userStore.token) {
      next('/login')
      return
    }

    // 如果有token但没有用户信息，尝试获取
    if (!userStore.userInfo) {
      try {
        await userStore.getUserInfo()
      } catch (error) {
        // 获取用户信息失败，跳转到登录页
        next('/login')
        return
      }
    }
  }

  next()
})

export default router

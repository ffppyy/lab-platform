import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

// 声明路由元信息类型
declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    requiresAuth?: boolean
  }
}

const routes: RouteRecordRaw[] = [
  // 登录页
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/view/Auth/Login.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  // 统一使用博客布局（Header + Footer）
  {
    path: '/',
    component: () => import('@/view/Layout/index.vue'),
    children: [
      // 首页
      {
        path: '',
        name: 'home',
        component: () => import('@/view/Home/index.vue'),
        meta: { title: '首页', requiresAuth: true }
      },
      // 实验室模块
      {
        path: 'lab',
        redirect: '/lab/space'
      },
      {
        path: 'lab/space',
        name: 'Space',
        component: () => import('@/view/Space/Galaxy.vue'),
        meta: { title: '星际空间', requiresAuth: true }
      },
      {
        path: 'lab/planet/:id',
        name: 'PlanetDetail',
        component: () => import('@/view/Space/PlanetDetail.vue'),
        meta: { title: '导师星球', requiresAuth: true }
      },
      {
        path: 'lab/user/:id',
        name: 'UserProfile',
        component: () => import('@/view/Space/UserProfile.vue'),
        meta: { title: '个人名片', requiresAuth: true }
      },
      {
        path: 'lab/homepage/:id',
        name: 'UserHomepage',
        component: () => import('@/view/Space/UserHomepage.vue'),
        meta: { title: '个人主页', requiresAuth: true }
      },
      {
        path: 'lab/docs',
        name: 'Documents',
        component: () => import('@/view/Document/List.vue'),
        meta: { title: '知识库', requiresAuth: true }
      },
      {
        path: 'lab/docs/create',
        name: 'DocumentCreate',
        component: () => import('@/view/Document/Edit.vue'),
        meta: { title: '新建文档', requiresAuth: true }
      },
      {
        path: 'lab/docs/:id/edit',
        name: 'DocumentEdit',
        component: () => import('@/view/Document/Edit.vue'),
        meta: { title: '编辑文档', requiresAuth: true }
      },
      {
        path: 'lab/docs/:id',
        name: 'DocumentDetail',
        component: () => import('@/view/Document/Detail.vue'),
        meta: { title: '文档详情', requiresAuth: true }
      },
      {
        path: 'lab/moments',
        name: 'Moments',
        component: () => import('@/view/Moment/Timeline.vue'),
        meta: { title: '动态墙', requiresAuth: true }
      },
      {
        path: 'lab/treehole',
        name: 'TreeHole',
        component: () => import('@/view/TreeHole/List.vue'),
        meta: { title: '匿名树洞', requiresAuth: true }
      },
      {
        path: 'lab/publications',
        name: 'Publications',
        component: () => import('@/view/Publication/List.vue'),
        meta: { title: '论文成果', requiresAuth: true }
      },
      {
        path: 'lab/publications/:id',
        name: 'PublicationDetail',
        component: () => import('@/view/Publication/Detail.vue'),
        meta: { title: '论文详情', requiresAuth: true }
      },
      {
        path: 'lab/hall-of-fame',
        name: 'HallOfFame',
        component: () => import('@/view/HallOfFame/List.vue'),
        meta: { title: '名人堂', requiresAuth: true }
      },
      {
        path: 'lab/birthday',
        name: 'Birthday',
        component: () => import('@/view/Birthday/List.vue'),
        meta: { title: '生日祝福', requiresAuth: true }
      },
      {
        path: 'lab/snowball',
        name: 'Snowball',
        component: () => import('@/view/Game/Snowball.vue'),
        meta: { title: '打雪仗', requiresAuth: true }
      },
      {
        path: 'lab/profile',
        name: 'Profile',
        component: () => import('@/view/Profile/index.vue'),
        meta: { title: '个人设置', requiresAuth: true }
      },
      {
        path: 'lab/notifications',
        name: 'Notifications',
        component: () => import('@/view/Notification/List.vue'),
        meta: { title: '消息通知', requiresAuth: true }
      },
      {
        path: 'lab/photos',
        name: 'Photos',
        component: () => import('@/view/Photo/List.vue'),
        meta: { title: '实验室相册', requiresAuth: true }
      },
      {
        path: 'lab/milestones',
        name: 'Milestones',
        component: () => import('@/view/Milestone/List.vue'),
        meta: { title: '大事记', requiresAuth: true }
      },
      {
        path: 'lab/my',
        name: 'TechStack',
        component: () => import('@/view/My/index.vue'),
        meta: { title: '关于我们', requiresAuth: true }
      },
      {
        path: 'lab/stats',
        name: 'Stats',
        component: () => import('@/view/Stats/Dashboard.vue'),
        meta: { title: '数据统计', requiresAuth: true }
      },
      {
        path: 'lab/ai-chat',
        name: 'AiChat',
        component: () => import('@/view/AiChat/index.vue'),
        meta: { title: 'AI助手', requiresAuth: true }
      },
      {
        path: 'lab/links',
        name: 'Links',
        component: () => import('@/view/Friend/index.vue'),
        meta: { title: '资源导航', requiresAuth: true }
      },
      {
        path: 'lab/changelog',
        name: 'Changelog',
        component: () => import('@/view/Changelog/List.vue'),
        meta: { title: '更新日志', requiresAuth: true }
      },
      {
        path: 'lab/games',
        name: 'Games',
        component: () => import('@/view/Game/List.vue'),
        meta: { title: '游戏中心', requiresAuth: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: (to, from, savedPosition) => {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0, behavior: 'smooth' }
  },
  routes
})

// 路由守卫
router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  if (to.meta.title) {
    document.title = to.meta.title
  }

  // 处理文章页的工具栏显示
  const toolBarItem = document.querySelector('.toolBar .item') as HTMLElement | null
  if (toolBarItem) {
    toolBarItem.style.display = to.path.includes('/article') ? 'block' : 'none'
  }

  // 检查当前路由是否需要认证（默认需要，除非明确设置 requiresAuth: false）
  const requiresAuth = to.meta.requiresAuth !== false

  if (requiresAuth) {
    const token = localStorage.getItem('token')

    // 如果没有token，跳转到登录页
    if (!token) {
      next({ path: '/login', query: { redirect: to.fullPath } })
      return
    }
  }

  // 如果已登录且访问登录页，重定向到首页
  if (to.path === '/login') {
    const token = localStorage.getItem('token')
    if (token) {
      next('/')
      return
    }
  }

  next()
})

export default router
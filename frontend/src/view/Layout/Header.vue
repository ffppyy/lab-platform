<script setup lang='ts'>
import { ref, watch, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Close } from '@element-plus/icons-vue'

// 导入相关API
import { getCateListAPI } from '@/api/Cate'
import { weatherAPI, type WeatherInfo } from '@/api/Weather'
import { useUserStore } from '@/stores/User'
import { useNotificationStore } from '@/stores/Notification'

// 获取页面滚动的距离
import { useScroll } from '@/utils';
const top = useScroll()

const router = useRouter()
const userStore = useUserStore()
const notificationStore = useNotificationStore()

// 天气数据
const weather = ref<WeatherInfo | null>(null)
const weatherEnabled = ref(false)

// 获取天气
const fetchWeather = async () => {
  try {
    const configRes = await weatherAPI.getConfig()
    if (configRes.code === 200 && configRes.data?.enabled) {
      weatherEnabled.value = true
      const res = await weatherAPI.getWeather()
      if (res.code === 200 && res.data) {
        weather.value = res.data
      }
    }
  } catch (error) {
    console.error('获取天气失败:', error)
  }
}

// 获取未读消息数量
onMounted(() => {
  if (userStore.token) {
    notificationStore.fetchUnreadCount()
  }
  fetchWeather()
})

// 监听登录状态变化
watch(() => userStore.token, (newToken) => {
  if (newToken) {
    notificationStore.fetchUnreadCount()
  } else {
    notificationStore.resetUnread()
  }
})

// 是否已登录
const isLoggedIn = computed(() => !!userStore.token)

let cateList = ref<Cate[]>()

// 获取分类导航信息
// TODO: 后端接口暂未实现，暂时注释
const getCateList = async () => {
  // const { data } = await getCateListAPI()
  // cateList.value = data.result
}
// getCateList()

const route = useRoute()
// 在这个数组中的路由导航栏默认高亮效果, 否则默认透明效果
const pages = ["/lab"]
const is = ref<boolean>(false)
// 监听整个route对象的变化
watch(() => route, r => {
  const c = "/" + r.fullPath.split("/")[1]

  // 查询pages数组中是否包含对应路由的信息
  pages.includes(c) ? is.value = true : is.value = false
}, { immediate: true, deep: true })


import { useConfigStore } from '@/stores'
const store = useConfigStore()

const light_logo = ref<string>(store.web.light_logo)
const dark_logo = ref<string>(store.web.dark_logo)

// 实验室导航菜单
const labNavList = [
  { name: "星际空间", icon: "🌌", url: "/lab/space" },
  { name: "知识库", icon: "📚", url: "/lab/docs" },
  { name: "动态墙", icon: "📝", url: "/lab/moments" },
  { name: "树洞", icon: "🕳️", url: "/lab/treehole" },
  { name: "论文", icon: "📄", url: "/lab/publications" },
  { name: "名人堂", icon: "🏆", url: "/lab/hall-of-fame" },
  { name: "AI助手", icon:"🤖" , url: "/lab/ai-chat" },
]

const ExtendPage = {
  name: "更多",
  icon: "💡",
  url: "",
  children: [
    { id: 1, name: "🎮 游戏中心", url: "/lab/games" },
    { id: 2, name: "🎂 生日", url: "/lab/birthday" },
    { id: 3, name: "📸 相册", url: "/lab/photos" },
    { id: 4, name: "📅 大事记", url: "/lab/milestones" },
    { id: 5, name: "📊 统计", url: "/lab/stats" },
    { id: 6, name: "🔗 资源导航", url: "/lab/links" },
    { id: 7, name: "📝 更新日志", url: "/lab/changelog" },
    { id: 8, name: "💻 关于我们", url: "/lab/my" },
  ]
}

// 移动端菜单显示状态
const showMobileMenu = ref(false)

// 移动端底部导航（核心4个 + 更多）
const mobileNavList = [
  { name: "首页", icon: "💎", url: "/" },
  { name: "空间", icon: "🌌", url: "/lab/space" },
  { name: "知识库", icon: "📚", url: "/lab/docs" },
  { name: "动态", icon: "📝", url: "/lab/moments" },
]

// 移动端"更多"菜单中的所有页面
// 移动端菜单列表（动态生成，包含个人主页）
const mobileMenuList = computed(() => {
  const baseList = [
    { name: "首页", icon: "💎", url: "/" },
    { name: "星际空间", icon: "🌌", url: "/lab/space" },
    { name: "知识库", icon: "📚", url: "/lab/docs" },
    { name: "动态墙", icon: "📝", url: "/lab/moments" },
    { name: "树洞", icon: "🕳️", url: "/lab/treehole" },
    { name: "论文成果", icon: "📄", url: "/lab/publications" },
    { name: "名人堂", icon: "🏆", url: "/lab/hall-of-fame" },
    { name: "游戏中心", icon: "🎮", url: "/lab/games" },
    { name: "AI助手", icon: "🤖", url: "/lab/ai-chat" },
    { name: "消息通知", icon: "🔔", url: "/lab/notifications" },
    { name: "生日祝福", icon: "🎂", url: "/lab/birthday" },
    { name: "实验室相册", icon: "📸", url: "/lab/photos" },
    { name: "大事记", icon: "📅", url: "/lab/milestones" },
    { name: "数据统计", icon: "📊", url: "/lab/stats" },
    { name: "资源导航", icon: "🔗", url: "/lab/links" },
    { name: "更新日志", icon: "📋", url: "/lab/changelog" },
    { name: "关于我们", icon: "💻", url: "/lab/my" },
  ]

  // 如果已登录，添加个人主页和设置
  if (isLoggedIn.value && userStore.userInfo?.id) {
    baseList.push(
      { name: "个人主页", icon: "🏠", url: `/lab/homepage/${userStore.userInfo.id}` },
      { name: "个人设置", icon: "⚙️", url: "/lab/profile" }
    )
  }

  return baseList
})

// 打开/关闭移动端菜单
const toggleMobileMenu = () => {
  showMobileMenu.value = !showMobileMenu.value
}

// 关闭移动端菜单
const closeMobileMenu = () => {
  showMobileMenu.value = false
}

// 点击菜单项导航
const navigateTo = (url: string) => {
  router.push(url)
  closeMobileMenu()
}

// 路由变化时关闭菜单
watch(() => route.path, () => {
  closeMobileMenu()
})

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await userStore.logout()
    closeMobileMenu()
    router.push('/login')
  }).catch(() => {})
}
</script>

<template>
  <div :class="top > 100 || is ? 'header borderColor gradient' : 'header'">
    <div class="w" style="width: 1500px;">
      <!-- 一级导航 -->
      <ul class="one">
        <!-- LOGO -->
        <li class="one_item">
          <!-- 图片LOGO模式 -->
          <RouterLink to="/" class="one_item_nav" v-if="light_logo && dark_logo">
            <!-- 白天 -->
            <template v-if="!store.isTheme">
              <img :src="top > 100 || is ? light_logo : dark_logo" alt="">
            </template>

            <!-- 黑夜 -->
            <template v-else>
              <img :src="dark_logo" alt="">
            </template>
          </RouterLink>

          <!-- 文字LOGO模式 -->
          <RouterLink to="/" class="one_item_nav"
            :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }" v-else>
            <b>🔬 实验室协作平台</b>
          </RouterLink>
        </li>

        <!-- 首页 -->
        <li class="one_item">
          <RouterLink to="/" class="one_item_nav"
            :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }">
            💎 首页</RouterLink>
        </li>

        <!-- 实验室导航列表 -->
        <li class="one_item" v-for="item in labNavList" :key="item.name">
          <RouterLink :to="item.url" class="one_item_nav"
            :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }">
            {{ item.icon }} {{ item.name }}
          </RouterLink>
        </li>

        <!-- 扩展页面 -->
        <li class="one_item">
          <RouterLink :to="ExtendPage.url" class="one_item_nav"
            :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }">
            {{ ExtendPage.icon }} {{ ExtendPage.name }}

            <!-- 判断有没有二级分类，有就显示下拉箭头 -->
            <iconpark-icon name="down" v-if="ExtendPage.children.length"></iconpark-icon>
          </RouterLink>

          <!-- 二级导航 -->
          <ul class="two">
            <li class="two_item" v-for="two in ExtendPage.children" :key="two.id">
              <RouterLink :to="two.url" class="two_item_nav">{{ two.name }}</RouterLink>
            </li>
          </ul>
        </li>

        <!-- 右侧功能区 -->
        <li class="one_item right-section">
          <!-- 天气 -->
          <div class="weather-mini" v-if="weatherEnabled && weather" :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }">
            <span class="weather-icon">{{ weather.icon }}</span>
            <span class="weather-temp">{{ weather.temperature }}°</span>
            <span class="weather-city">{{ weather.city }}</span>
          </div>

          <!-- 通知铃铛 -->
          <RouterLink to="/lab/notifications" class="bell-link">
            <el-badge :value="notificationStore.unreadCount" :hidden="notificationStore.unreadCount === 0" :max="99">
              <span class="bell-emoji">🔔</span>
            </el-badge>
          </RouterLink>

          <!-- 用户头像下拉菜单 -->
          <div class="user-dropdown-wrap" v-if="isLoggedIn">
          <div class="user-avatar-btn">
            <div
              class="avatar-img"
              :style="{ backgroundImage: `url(${userStore.userInfo?.avatar || 'https://api.dicebear.com/7.x/avataaars/svg?seed=user'})` }"
              :title="userStore.userInfo?.nickname || '用户头像'"
            ></div>
            <iconpark-icon name="down" class="dropdown-arrow"></iconpark-icon>
          </div>
          <!-- 下拉菜单 -->
          <ul class="user-menu">
            <li class="user-menu-item">
              <RouterLink :to="`/lab/homepage/${userStore.userInfo?.id}`" class="menu-link">
                <span class="menu-icon">🏠</span>
                <span>个人主页</span>
              </RouterLink>
            </li>
            <li class="user-menu-item">
              <RouterLink to="/lab/profile" class="menu-link">
                <span class="menu-icon">⚙️</span>
                <span>个人设置</span>
              </RouterLink>
            </li>
            <li class="user-menu-item divider">
              <a class="menu-link logout" @click="handleLogout">
                <span class="menu-icon">🚪</span>
                <span>退出登录</span>
              </a>
            </li>
          </ul>
          </div>
        </li>
      </ul>

      <!-- 移动端顶部导航 -->
      <div class="top">
        <!-- 左侧 LOGO -->
        <div class="top-left">
          <!-- 图片LOGO模式 -->
          <RouterLink to="/" class="one_item_nav" v-if="light_logo && dark_logo">
            <template v-if="!store.isTheme">
              <img :src="top > 100 || is ? light_logo : dark_logo" alt="">
            </template>
            <template v-else>
              <img :src="dark_logo" alt="">
            </template>
          </RouterLink>

          <!-- 文字LOGO模式 -->
          <RouterLink to="/" class="one_item_nav"
            :style="{ color: top > 100 || is ? 'var(--textColor, #333)' : '#fff' }" v-else>
            <b>🔬 实验室</b>
          </RouterLink>
        </div>

        <!-- 右侧：通知 + 用户头像 -->
        <div class="top-right">
          <!-- 通知铃铛 -->
          <RouterLink to="/lab/notifications" class="top-bell">
            <el-badge :value="notificationStore.unreadCount" :hidden="notificationStore.unreadCount === 0" :max="99">
              <span class="bell-emoji" :style="{ filter: top > 100 || is ? 'none' : 'brightness(10)' }">🔔</span>
            </el-badge>
          </RouterLink>

          <!-- 用户头像 -->
          <div
            v-if="isLoggedIn"
            class="top-avatar"
            :style="{ backgroundImage: `url(${userStore.userInfo?.avatar || 'https://api.dicebear.com/7.x/avataaars/svg?seed=user'})` }"
            @click="toggleMobileMenu"
            :title="userStore.userInfo?.nickname || '用户头像'"
          ></div>
        </div>
      </div>
    </div>
  </div>

  <!-- 移动端底部导航 -->
  <nav class="mobile-nav">
    <RouterLink
      v-for="item in mobileNavList"
      :key="item.url"
      :to="item.url"
      class="nav-item"
      :class="{ active: item.url === '/' ? route.path === '/' : route.path.includes(item.url.replace('/lab', '')) }"
    >
      <span class="nav-icon">{{ item.icon }}</span>
      <span class="nav-label">{{ item.name }}</span>
    </RouterLink>
    <!-- 更多按钮 -->
    <div class="nav-item more-btn" :class="{ active: showMobileMenu }" @click="toggleMobileMenu">
      <span class="nav-icon">{{ showMobileMenu ? '✕' : '☰' }}</span>
      <span class="nav-label">更多</span>
    </div>
  </nav>

  <!-- 移动端全屏菜单 -->
  <Transition name="menu-slide">
    <div class="mobile-menu-overlay" v-if="showMobileMenu" @click="closeMobileMenu">
      <div class="mobile-menu" @click.stop>
        <!-- 菜单头部 -->
        <div class="menu-header">
          <span class="menu-title">🔬 导航菜单</span>
          <button class="close-btn" @click="closeMobileMenu">
            <el-icon><Close /></el-icon>
          </button>
        </div>

        <!-- 用户信息（如果已登录） -->
        <div class="user-section" v-if="isLoggedIn" @click="navigateTo(`/lab/homepage/${userStore.userInfo?.id}`)">
          <div
            class="user-avatar"
            :style="{ backgroundImage: `url(${userStore.userInfo?.avatar || 'https://api.dicebear.com/7.x/avataaars/svg?seed=user'})` }"
            :title="userStore.userInfo?.nickname || '用户头像'"
          ></div>
          <div class="user-info">
            <span class="user-name">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</span>
            <span class="user-hint">点击查看个人主页</span>
          </div>
          <span class="user-arrow">›</span>
        </div>

        <!-- 菜单列表 -->
        <div class="menu-list">
          <div
            v-for="item in mobileMenuList"
            :key="item.url"
            class="menu-item"
            :class="{ active: item.url === '/' ? route.path === '/' : route.path.includes(item.url.replace('/lab', '')) }"
            @click="navigateTo(item.url)"
          >
            <span class="menu-icon">{{ item.icon }}</span>
            <span class="menu-name">{{ item.name }}</span>
            <span class="menu-arrow">›</span>
          </div>
        </div>

        <!-- 底部操作 -->
        <div class="menu-footer">
          <button v-if="isLoggedIn" class="logout-btn" @click="handleLogout">
            退出登录
          </button>
          <RouterLink v-else to="/login" class="login-btn" @click="closeMobileMenu">
            登录 / 注册
          </RouterLink>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.header {
  position: fixed;
  top: 0;
  width: 100%;
  height: 60px;
  backdrop-filter: blur(5px);
  transition: background-color $move;
  z-index: 999;

  &::after {
    content: "";
    display: block;
    width: 100%;
    height: 0;
    background: linear-gradient(#fff, transparent 70%);
    transition: background $move;
  }

  .w {
    width: $w;
    height: 60px;
    margin: 0 auto;

    // 一级导航
    .one {
      display: flex;
      align-items: center;
      height: 60px;

      // 导航列表
      .one_item {
        position: relative;

        img {
          // width: 145px;
          height: 40px;
          padding-right: 20px;
          transition: all $move;
        }

        &:hover img {
          transition: transform $move;
          transform: scale(0.9);
        }

        &:hover .one_item_nav {
          color: $color !important;
        }

        // 导航
        .one_item_nav {
          display: inline-block;
          padding: 20px 18px;
          color: #333;
          font-size: 15px;
          transition: color $move;
          white-space: nowrap;

          // 文字模式
          b {
            font-size: 20px;
            padding-right: 30px;
          }

          // 导航与图标颜色
          span,
          iconpark-icon {
            vertical-align: middle
          }

          iconpark-icon {
            padding-right: 5px;
            font-size: 18px;
          }
        }

        // 二级导航
        .two {
          display: none;
          overflow: hidden;
          position: absolute;
          top: 50px;
          min-width: 150px;
          border-radius: $round;
          background-color: #f9f9f9;
          box-shadow: 0 12px 32px rgba(0, 0, 0, .1), 0 2px 6px rgba(0, 0, 0, .08);

          .two_item {
            .two_item_nav {
              position: relative;
              display: inline-block;
              width: 100%;
              padding: 10px;
              padding-left: 10px;
              font-size: 15px;
              box-sizing: border-box;
              color: #666;
              transition: all $move;

              // 鼠标经过的小横线
              &::after {
                content: "";
                position: absolute;
                left: 10px;
                top: 50%;
                transform: translateY(-50%);
                width: 0;
                height: 3px;
                background-color: $color;
                transition: width $move;
              }
            }

            // 鼠标经过二级导航的效果
            &:hover .two_item_nav {
              color: $color !important;
              background-color: #f2f2f2;
              padding-left: 30px;

              &:hover::after {
                width: 10px;
              }
            }

            // 退出登录样式
            &.logout {
              border-top: 1px solid #eee;
              margin-top: 5px;
              padding-top: 5px;

              .two_item_nav {
                color: #e74c3c;
                cursor: pointer;

                &::after {
                  background-color: #e74c3c;
                }
              }

              &:hover .two_item_nav {
                color: #c0392b !important;
                background-color: #fdf2f2;
              }
            }
          }
        }

        // 鼠标经过哪个，就让哪个二级导航显示
        &:hover .two {
          display: block;
        }

        // 右侧功能区样式
        &.right-section {
          margin-left: auto;
          display: flex;
          align-items: center;
          height: 60px;
          gap: 12px;
          padding-right: 20px;

          .weather-mini {
            display: flex;
            align-items: center;
            gap: 6px;
            padding: 6px 12px;
            background: rgba(255, 255, 255, 0.15);
            backdrop-filter: blur(8px);
            border-radius: 20px;
            font-size: 13px;
            cursor: default;
            transition: all $move;

            .weather-icon {
              font-size: 16px;
              line-height: 1;
            }

            .weather-temp {
              font-weight: 600;
            }

            .weather-city {
              font-size: 12px;
              opacity: 0.85;
            }

            &:hover {
              background: rgba(255, 255, 255, 0.25);
            }
          }

          .bell-link {
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 8px;
            border-radius: 50%;
            transition: all $move;
            cursor: pointer;

            .bell-emoji {
              font-size: 18px;
              display: inline-block;
              transition: transform 0.3s ease;
            }

            &:hover {
              background: rgba(83, 157, 253, 0.1);

              .bell-emoji {
                animation: bell-shake 0.5s ease-in-out;
              }
            }

            :deep(.el-badge__content) {
              background: #e74c3c;
              border: none;
              font-size: 10px;
              height: 16px;
              line-height: 16px;
              padding: 0 4px;
            }
          }

          // 用户头像下拉菜单
          .user-dropdown-wrap {
            position: relative;
            display: flex;
            align-items: center;
            flex-shrink: 0;

            .user-avatar-btn {
              display: flex;
              align-items: center;
              gap: 6px;
              padding: 4px;
              cursor: pointer;
              transition: all $move;
              flex-shrink: 0;

              .avatar-img {
                display: block;
                width: 36px;
                height: 36px;
                min-width: 36px;
                min-height: 36px;
                border-radius: 50%;
                background-size: cover;
                background-position: center;
                background-repeat: no-repeat;
                border: 2px solid rgba(255, 255, 255, 0.4);
                transition: all $move;
                flex-shrink: 0;
                aspect-ratio: 1 / 1;
              }

              .dropdown-arrow {
                display: none;
              }

              &:hover {
                .avatar-img {
                  border-color: $color;
                  transform: scale(1.05);
                }
              }
            }

            .user-menu {
              display: none;
              position: absolute;
              top: 45px;
              right: 0;
              left: auto;
              width: 130px;
              background: #fff;
              border-radius: $round;
              box-shadow: 0 12px 32px rgba(0, 0, 0, 0.1), 0 2px 6px rgba(0, 0, 0, 0.08);
              overflow: hidden;
              z-index: 100;

              .user-menu-item {
                .menu-link {
                  display: flex;
                  align-items: center;
                  gap: 8px;
                  padding: 10px 12px;
                  color: #333;
                  font-size: 13px;
                  transition: all $move;
                  cursor: pointer;

                  .menu-icon {
                    font-size: 14px;
                  }

                  &:hover {
                    background: #f5f7fa;
                    color: $color;
                  }

                  &.logout {
                    color: #e74c3c;

                    &:hover {
                      background: #fdf2f2;
                      color: #c0392b;
                    }
                  }
                }

                &.divider {
                  border-top: 1px solid #eee;
                  margin-top: 4px;
                  padding-top: 4px;
                }
              }
            }

            &:hover .user-menu {
              display: block;
            }
          }
        }
      }
    }

    @keyframes bell-shake {
      0%, 100% { transform: rotate(0); }
      25% { transform: rotate(15deg); }
      50% { transform: rotate(-15deg); }
      75% { transform: rotate(10deg); }
    }

    .top {
      display: none;
      justify-content: space-between;
      align-items: center;
      height: 60px;
      width: 100%;

      .top-left {
        display: flex;
        align-items: center;

        img {
          height: 40px;
          transition: all $move;
        }

        &:hover img {
          transform: scale(0.95);
        }
      }

      .top-right {
        display: flex;
        align-items: center;
        gap: 12px;
        flex-shrink: 0;

        .top-bell {
          display: flex;
          align-items: center;
          padding: 8px;

          .bell-emoji {
            font-size: 18px;
          }

          :deep(.el-badge__content) {
            background: #e74c3c;
            border: none;
            font-size: 10px;
            height: 16px;
            line-height: 16px;
            padding: 0 4px;
          }
        }

        .top-avatar {
          display: block;
          width: 32px;
          height: 32px;
          min-width: 32px;
          min-height: 32px;
          border-radius: 50%;
          background-size: cover;
          background-position: center;
          background-repeat: no-repeat;
          border: 2px solid rgba(255, 255, 255, 0.3);
          cursor: pointer;
          transition: all $move;
          flex-shrink: 0;
          aspect-ratio: 1 / 1;

          &:active {
            transform: scale(0.95);
          }
        }
      }
    }
  }
}

// 下边框
.borderColor {
  border-bottom: 1px solid #eee;
  background-color: rgba(255, 255, 255, 0.9);
  transition: all $move;

  // 滚动后右侧功能区样式调整
  .right-section {
    .weather-mini {
      background: rgba(83, 157, 253, 0.1) !important;

      &:hover {
        background: rgba(83, 157, 253, 0.15) !important;
      }
    }

    .user-avatar-btn {
      .avatar-img {
        border-color: #ddd !important;
      }

      &:hover .avatar-img {
        border-color: $color !important;
      }
    }
  }

  // 滚动后移动端头像样式
  .top .top-right .top-avatar {
    border-color: #eee;
  }
}

// 渐变
.gradient {
  &::after {
    content: "";
    height: 30px;
    transition: height $move;
  }
}

// ==================== 移动端适配 ====================
@media (max-width: 1200px) {
  .header .w {
    width: 100% !important;
    padding: 0 20px;
    box-sizing: border-box;

    .one .one_item {
      .one_item_nav {
        padding: 18px 14px;
        font-size: 14px;
      }

      &.right-section .weather-mini .weather-city {
        display: none;
      }
    }
  }
}

@media (max-width: 1000px) {
  .header .w .one .one_item.right-section {
    .weather-mini {
      display: none;
    }

    .user-dropdown-wrap .dropdown-arrow {
      display: none;
    }
  }
}

@media (max-width: 900px) {
  .header {
    .w {
      width: 100% !important;
      padding: 0 16px;

      .one {
        display: none;
      }

      .top {
        display: flex;
      }
    }
  }
}

// 移动端底部导航
.mobile-nav {
  display: none;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 60px;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(10px);
  border-top: 1px solid #eee;
  z-index: 9999;
  padding: 8px 0;
  padding-bottom: calc(8px + env(safe-area-inset-bottom, 0px));
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.08);

  @media (max-width: 900px) {
    display: flex;
    justify-content: space-around;
    align-items: center;
  }

  .nav-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    flex: 1;
    text-decoration: none;
    color: #666;
    font-size: 10px;
    transition: all 0.3s ease;
    cursor: pointer;

    .nav-icon {
      font-size: 20px;
      margin-bottom: 2px;
    }

    .nav-label {
      font-size: 10px;
      font-weight: 500;
    }

    &.active,
    &:hover {
      color: $color;
    }

    &:active {
      transform: scale(0.95);
    }

    &.more-btn {
      .nav-icon {
        font-size: 18px;
        font-weight: bold;
      }
    }
  }
}

// 移动端全屏菜单
.mobile-menu-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 1001;
  display: flex;
  justify-content: flex-end;
}

.mobile-menu {
  width: 80%;
  max-width: 320px;
  height: 100%;
  background: #fff;
  display: flex;
  flex-direction: column;
  box-shadow: -4px 0 20px rgba(0, 0, 0, 0.15);

  .menu-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 20px 16px;
    border-bottom: 1px solid #eee;
    background: linear-gradient(135deg, rgba($color, 0.05) 0%, rgba($color, 0.02) 100%);

    .menu-title {
      font-size: 18px;
      font-weight: 600;
      color: $textColor;
    }

    .close-btn {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 32px;
      height: 32px;
      border: none;
      background: #f5f5f5;
      border-radius: 50%;
      cursor: pointer;
      transition: all 0.3s ease;

      .el-icon {
        font-size: 16px;
        color: #666;
      }

      &:hover {
        background: #eee;
      }
    }
  }

  .user-section {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px;
    background: #fafbfc;
    border-bottom: 1px solid #eee;
    cursor: pointer;
    transition: background 0.2s ease;
    flex-shrink: 0;

    &:hover {
      background: #f5f7fa;
    }

    &:active {
      background: #eef2f7;
    }

    .user-avatar {
      display: block;
      width: 48px;
      height: 48px;
      min-width: 48px;
      min-height: 48px;
      border-radius: 50%;
      background-size: cover;
      background-position: center;
      background-repeat: no-repeat;
      border: 2px solid #fff;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      flex-shrink: 0;
      aspect-ratio: 1 / 1;
    }

    .user-info {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 4px;

      .user-name {
        font-size: 15px;
        font-weight: 600;
        color: $textColor;
      }

      .user-hint {
        font-size: 12px;
        color: #999;
      }
    }

    .user-arrow {
      font-size: 20px;
      color: #ccc;
      transition: transform 0.2s ease;
    }

    &:hover .user-arrow {
      transform: translateX(3px);
      color: $color;
    }
  }

  .menu-list {
    flex: 1;
    overflow-y: auto;
    padding: 8px 0;

    .menu-item {
      position: relative;
      display: flex;
      align-items: center;
      padding: 14px 16px;
      cursor: pointer;
      transition: all 0.2s ease;

      .menu-icon {
        font-size: 20px;
        width: 32px;
      }

      .menu-name {
        flex: 1;
        font-size: 15px;
        color: $textColor;
        font-weight: 500;
      }

      .menu-arrow {
        font-size: 18px;
        color: #ccc;
        transition: transform 0.2s ease;
      }

      &:hover {
        background: #f5f7fa;

        .menu-arrow {
          transform: translateX(3px);
          color: $color;
        }
      }

      &:active {
        background: #eef2f7;
      }

      &.active {
        background: rgba($color, 0.08);

        .menu-name {
          color: $color;
        }

        .menu-arrow {
          color: $color;
        }

        &::before {
          content: '';
          position: absolute;
          left: 0;
          top: 50%;
          transform: translateY(-50%);
          width: 3px;
          height: 24px;
          background: $color;
          border-radius: 0 3px 3px 0;
        }
      }
    }
  }

  .menu-footer {
    padding: 16px;
    border-top: 1px solid #eee;
    background: #fafbfc;
    padding-bottom: calc(16px + env(safe-area-inset-bottom, 0px));

    .logout-btn,
    .login-btn {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 100%;
      padding: 12px;
      border-radius: 10px;
      font-size: 15px;
      font-weight: 500;
      cursor: pointer;
      transition: all 0.3s ease;
    }

    .logout-btn {
      background: #fff;
      border: 1px solid #e74c3c;
      color: #e74c3c;

      &:hover {
        background: #fdf2f2;
      }
    }

    .login-btn {
      background: $color;
      border: none;
      color: #fff;
      text-decoration: none;

      &:hover {
        background: darken(#539dfd, 8%);
      }
    }
  }
}

// 菜单滑入动画
.menu-slide-enter-active {
  transition: opacity 0.3s ease;

  .mobile-menu {
    transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  }
}

.menu-slide-leave-active {
  transition: opacity 0.25s ease;

  .mobile-menu {
    transition: transform 0.25s ease-in;
  }
}

.menu-slide-enter-from,
.menu-slide-leave-to {
  opacity: 0;

  .mobile-menu {
    transform: translateX(100%);
  }
}

// 暗色模式
:global(.dark) {
  // 用户下拉菜单暗色模式
  .user-dropdown-wrap .user-menu {
    background: #1a1a2e;
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.3);

    .user-menu-item {
      .menu-link {
        color: #e5e7eb;

        &:hover {
          background: rgba(255, 255, 255, 0.08);
          color: $color;
        }

        &.logout {
          color: #e74c3c;

          &:hover {
            background: rgba(231, 76, 60, 0.15);
          }
        }
      }

      &.divider {
        border-top-color: rgba(255, 255, 255, 0.1);
      }
    }
  }

  // 移动端导航暗色模式
  .mobile-nav {
    background: rgba(15, 23, 42, 0.98);
    border-top-color: rgba(255, 255, 255, 0.1);

    .nav-item {
      color: #9ca3af;

      &.active,
      &:hover {
        color: $color;
      }
    }
  }

  .mobile-menu {
    background: #1a1a2e;

    .menu-header {
      border-bottom-color: rgba(255, 255, 255, 0.1);
      background: linear-gradient(135deg, rgba($color, 0.1) 0%, rgba($color, 0.05) 100%);

      .close-btn {
        background: rgba(255, 255, 255, 0.1);

        .el-icon {
          color: #ccc;
        }

        &:hover {
          background: rgba(255, 255, 255, 0.15);
        }
      }
    }

    .user-section {
      background: rgba(255, 255, 255, 0.03);
      border-bottom-color: rgba(255, 255, 255, 0.1);

      .user-info .user-hint {
        color: #666;
      }
    }

    .menu-list .menu-item {
      &:hover {
        background: rgba(255, 255, 255, 0.05);
      }

      &:active {
        background: rgba(255, 255, 255, 0.08);
      }

      &.active {
        background: rgba($color, 0.15);
      }

      .menu-arrow {
        color: #555;
      }
    }

    .menu-footer {
      background: rgba(255, 255, 255, 0.03);
      border-top-color: rgba(255, 255, 255, 0.1);

      .logout-btn {
        background: transparent;
        border-color: #e74c3c;
      }
    }
  }
}
</style>
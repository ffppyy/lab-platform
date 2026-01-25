<script setup lang='ts'>
import { useConfigStore } from '@/stores'
const store = useConfigStore()

const currentYear = new Date().getFullYear()

const navLinks = [
  { name: '星际空间', url: '/lab/space' },
  { name: '知识库', url: '/lab/docs' },
  { name: '动态墙', url: '/lab/moments' },
  { name: '树洞', url: '/lab/treehole' },
  { name: '论文', url: '/lab/publications' },
  { name: '名人堂', url: '/lab/hall-of-fame' },
]
</script>

<template>
  <div class="footer-wrapper">
    <!-- 装饰图片 -->
    <img src="/animals.png" alt="Animals" class="footer-image">

    <footer class="footer">
      <!-- 导航链接 -->
      <nav class="footer-nav">
        <RouterLink
          v-for="link in navLinks"
          :key="link.name"
          :to="link.url"
          class="nav-link"
        >
          {{ link.name }}
        </RouterLink>
      </nav>

      <!-- 分割线 -->
      <div class="divider"></div>

      <!-- 版权信息 -->
      <div class="footer-info">
        <p class="brand">🔬 实验室协作平台</p>
        <p class="copyright">© {{ currentYear }} Lab Platform · 连接知识，共创未来</p>
        <p class="custom" v-if="store.web.footer">{{ store.web.footer }}</p>
      </div>
    </footer>
  </div>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.footer-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  margin-top: 80px;
}

.footer-image {
  max-width: 55%;
  height: auto;
  opacity: 0.9;
  transition: opacity $move;

  &:hover {
    opacity: 1;
  }
}

.footer {
  width: 100%;
  padding: 40px 20px 30px;
  background-color: #fafbfc;
  border-top: 1px solid $borderColor;
  transition: all $move;
}

// 导航链接
.footer-nav {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px 30px;
  max-width: $w;
  margin: 0 auto;

  .nav-link {
    font-size: 14px;
    color: #666;
    padding: 6px 0;
    position: relative;
    transition: color $move;

    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 50%;
      transform: translateX(-50%);
      width: 0;
      height: 2px;
      background-color: $color;
      transition: width $move;
    }

    &:hover {
      color: $color;

      &::after {
        width: 100%;
      }
    }
  }
}

// 分割线
.divider {
  width: 60px;
  height: 3px;
  background: $color;
  border-radius: 3px;
  margin: 30px auto;
}

// 底部信息
.footer-info {
  text-align: center;

  .brand {
    font-size: 16px;
    font-weight: 500;
    color: $textColor;
    margin: 0 0 10px;
    transition: color $move;
  }

  .copyright {
    font-size: 13px;
    color: #999;
    margin: 0;
  }

  .custom {
    font-size: 12px;
    color: #bbb;
    margin: 10px 0 0;
  }
}

// 响应式
@media (max-width: 900px) {
  .footer-wrapper {
    margin-top: 40px;
    // 给底部导航留出空间
    padding-bottom: 70px;
  }

  .footer {
    padding: 30px 16px 20px;
  }

  .footer-nav {
    gap: 6px 20px;
    padding: 0 10px;

    .nav-link {
      font-size: 13px;
      padding: 4px 0;
    }
  }

  .divider {
    margin: 20px auto;
    width: 50px;
  }

  .footer-info {
    .brand {
      font-size: 15px;
    }

    .copyright {
      font-size: 12px;
    }
  }
}

@media (max-width: 600px) {
  .footer-wrapper {
    margin-top: 30px;
  }

  .footer {
    padding: 24px 12px 16px;
  }

  .footer-nav {
    gap: 5px 16px;

    .nav-link {
      font-size: 12px;
    }
  }

  .footer-image {
    max-width: 280px;
  }

  .divider {
    margin: 16px auto;
    width: 40px;
    height: 2px;
  }

  .footer-info {
    .brand {
      font-size: 14px;
      margin-bottom: 8px;
    }

    .copyright {
      font-size: 11px;
    }

    .custom {
      font-size: 11px;
      margin-top: 8px;
    }
  }
}

@media (max-width: 480px) {
  .footer-nav {
    gap: 4px 12px;

    .nav-link {
      font-size: 11px;
    }
  }

  .footer-image {
    max-width: 220px;
  }

  .footer-info {
    .brand {
      font-size: 13px;
    }

    .copyright {
      font-size: 10px;
    }
  }
}
</style>
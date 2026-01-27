<script setup lang="ts">
import { svg } from '@/utils'

const route = useRoute()
const loading = ref(true)
const doms = ref<any[]>([])
const directory = ref<HTMLElement>()
const hasContent = ref(false)

// 提取页面内容中的标题或列表结构
const extractHeadings = () => {
  loading.value = true

  // 延迟执行，确保页面内容已渲染
  nextTick(() => {
    setTimeout(() => {
      // 查找 Markdown 渲染后的内容区域
      // v-md-preview 渲染后结构: .content > .github-markdown-body > 实际内容
      let contentEl = document.querySelector('.github-markdown-body')
      if (!contentEl) {
        contentEl = document.querySelector('.content') || document.querySelector('.article .content')
      }

      console.log('[Directory] 找到内容区域:', contentEl?.className)

      if (contentEl) {
        const tocItems: any[] = []

        // 1. 首先尝试获取 h1, h2, h3, h4 标题
        const headings = Array.from(contentEl.querySelectorAll('h1, h2, h3, h4'))
        console.log('[Directory] 找到标题数量:', headings.length)

        headings.forEach((item: Element, index: number) => {
          const text = item.textContent?.trim()
          if (text) {
            if (!item.id) {
              item.id = `heading-${index}-${encodeURIComponent(text.substring(0, 20))}`
            }
            tocItems.push({
              id: item.id,
              text: text.length > 50 ? text.substring(0, 47) + '...' : text,
              level: item.tagName.toLowerCase()
            })
          }
        })

        // 2. 如果没有标题，尝试提取有序列表
        if (tocItems.length === 0) {
          // 查找所有有序列表（不限制层级）
          const allOls = contentEl.querySelectorAll('ol')
          console.log('[Directory] 找到有序列表数量:', allOls.length)

          // 找到最外层的有序列表
          const topLevelOls: Element[] = []
          allOls.forEach((ol: Element) => {
            // 检查父元素是否也是 ol 或 li（排除嵌套的）
            const parent = ol.parentElement
            if (parent && !parent.closest('ol')) {
              topLevelOls.push(ol)
            } else if (!parent?.closest('ol')) {
              topLevelOls.push(ol)
            }
          })

          // 如果没找到顶级的，就用第一个
          const targetOls = topLevelOls.length > 0 ? topLevelOls : (allOls.length > 0 ? [allOls[0]] : [])
          console.log('[Directory] 顶级有序列表数量:', targetOls.length)

          targetOls.forEach((ol: Element, olIndex: number) => {
            // 获取直接子级的 li 元素
            const items = Array.from(ol.children).filter(child => child.tagName === 'LI')

            items.forEach((li: Element, liIndex: number) => {
              const text = getListItemText(li)

              if (text) {
                const itemId = `toc-list-${olIndex}-${liIndex}`
                li.id = itemId

                tocItems.push({
                  id: itemId,
                  text: `${liIndex + 1}. ${text}`,
                  level: 'li'
                })

                // 检查嵌套列表
                const nestedOl = li.querySelector('ol')
                if (nestedOl) {
                  const nestedItems = Array.from(nestedOl.children).filter(child => child.tagName === 'LI')
                  nestedItems.forEach((nestedLi: Element, nestedIndex: number) => {
                    const nestedText = getListItemText(nestedLi)
                    if (nestedText) {
                      const nestedId = `toc-list-${olIndex}-${liIndex}-${nestedIndex}`
                      nestedLi.id = nestedId
                      tocItems.push({
                        id: nestedId,
                        text: nestedText,
                        level: 'nested-li'
                      })
                    }
                  })
                }
              }
            })
          })
        }

        // 3. 如果还没有，尝试提取加粗文本作为伪标题
        if (tocItems.length === 0) {
          // 查找段落开头的加粗文本 (常见的伪标题格式: **标题**)
          const paragraphs = contentEl.querySelectorAll('p')
          console.log('[Directory] 尝试从段落中提取加粗标题, 段落数:', paragraphs.length)

          paragraphs.forEach((p: Element, index: number) => {
            const firstChild = p.firstElementChild
            // 检查段落是否以 strong 开头
            if (firstChild && firstChild.tagName === 'STRONG') {
              const text = firstChild.textContent?.trim()
              if (text && text.length > 2) {
                const itemId = `toc-bold-${index}`
                p.id = itemId
                tocItems.push({
                  id: itemId,
                  text: text.length > 50 ? text.substring(0, 47) + '...' : text,
                  level: 'bold'
                })
              }
            }
          })
        }

        // 4. 最后尝试无序列表
        if (tocItems.length === 0) {
          const uls = contentEl.querySelectorAll('ul')
          console.log('[Directory] 尝试从无序列表提取, 数量:', uls.length)

          if (uls.length > 0) {
            const ul = uls[0]
            const items = Array.from(ul.children).filter(child => child.tagName === 'LI')

            items.forEach((li: Element, liIndex: number) => {
              const text = getListItemText(li)
              if (text) {
                const itemId = `toc-ul-${liIndex}`
                li.id = itemId
                tocItems.push({
                  id: itemId,
                  text: `• ${text}`,
                  level: 'li'
                })
              }
            })
          }
        }

        console.log('[Directory] 最终目录项数量:', tocItems.length)
        doms.value = tocItems
        hasContent.value = tocItems.length > 0

        // 调整左侧内容区域宽度
        const left = document.querySelector('.main .left') as HTMLElement
        if (left && directory.value) {
          if (!doms.value.length) {
            left.style.width = '100%'
            directory.value.style.display = 'none'
          } else {
            left.style.width = '73%'
            directory.value.style.display = 'block'
          }
        }
      } else {
        console.log('[Directory] 未找到内容区域')
        doms.value = []
        hasContent.value = false
      }

      loading.value = false
    }, 800) // 增加等待时间确保内容渲染完成
  })
}

// 获取列表项的文本（排除子列表）
const getListItemText = (li: Element): string => {
  // 克隆节点以便操作
  const clone = li.cloneNode(true) as Element

  // 移除嵌套的列表
  clone.querySelectorAll('ol, ul').forEach(el => el.remove())

  // 尝试获取 strong 标签内容
  const strong = clone.querySelector('strong')
  if (strong) {
    const text = strong.textContent?.trim() || ''
    if (text) return text.length > 45 ? text.substring(0, 42) + '...' : text
  }

  // 获取第一行文本
  let text = clone.textContent?.trim() || ''
  // 只取第一行
  text = text.split('\n')[0]?.trim() || ''

  return text.length > 45 ? text.substring(0, 42) + '...' : text
}

// 点击滚动到对应标题
const scrollToHeading = (id: string) => {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

// 监听路由变化
watch(() => route.params, () => {
  extractHeadings()
}, { immediate: true })

// 组件挂载后再次尝试提取
onMounted(() => {
  extractHeadings()
})
</script>

<template>
  <div class="directory" ref="directory">
    <div class="title">
      <img src="@/assets/svg/other/directory.svg" alt="">
      <span>文章目录</span>
    </div>

    <!-- 文章目录 -->
    <div class="list">
      <ul class="one" v-if="!loading && doms.length > 0">
        <li v-for="item in doms" :key="item.id" :class="item.level">
          <a
            :href="`#${item.id}`"
            :class="['toc-link', item.level]"
            @click.prevent="scrollToHeading(item.id)"
          >
            {{ item.text }}
          </a>
        </li>
      </ul>

      <!-- 无目录提示 -->
      <div class="empty" v-if="!loading && doms.length === 0">
        <span>暂无目录</span>
      </div>

      <!-- 加载效果 -->
      <div class="loading" v-loading="loading" :element-loading-svg="svg" v-if="loading"></div>
    </div>
  </div>
</template>

<style scoped lang="scss">
.directory {
  position: static;
  top: 100px;
  width: 300px;
  padding: 20px 0;
  margin-top: 20px;
  background-color: #fff;
  @include container;

  // 文章模块标题
  @include titleRight;

  .title {
    color: $textColor;
    transition: all $move;

    img {
      width: 40px;
      height: 30px;
    }
  }

  // 目录
  .list {
    overflow: auto;
    margin-top: 10px;
    height: 560px;

    .loading {
      height: 200px;
    }

    .empty {
      display: flex;
      justify-content: center;
      align-items: center;
      height: 100px;
      color: #999;
      font-size: 14px;
    }

    li {
      padding: 0 10px;

      a {
        display: inline-block;
        width: 100%;
        padding: 10px;
        padding-left: 10px;
        color: $textColor;
        transition: all $move;

        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        box-sizing: border-box;

        &:hover {
          color: $color;
          background-color: #f7f9fa;
        }

        // h1 标题样式
        &.h1 {
          font-weight: 600;
          font-size: 15px;
          color: #333;
        }

        // h2 标题样式
        &.h2 {
          font-weight: 500;
        }

        // h3/h4 标题缩进
        &.h3 {
          padding-left: 20px;
          font-size: 14px;
        }

        &.h4 {
          padding-left: 35px;
          font-size: 13px;
          color: #666;
        }

        // 列表项样式
        &.li {
          font-weight: 500;
        }

        // 嵌套列表项缩进
        &.nested-li {
          padding-left: 25px;
          font-size: 13px;
          color: #666;
        }

        // 加粗伪标题样式
        &.bold {
          font-weight: 500;
          color: #444;
        }
      }
    }

    // 二级目录
    .two > li a {
      font-size: 15px;
    }
  }
}
</style>

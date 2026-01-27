import { getRandom } from "./index";

import { useConfigStore } from '@/stores'

// 默认封面图片列表（使用高质量在线图片服务）
const defaultCovers = [
  'https://picsum.photos/seed/lab1/1200/400',
  'https://picsum.photos/seed/lab2/1200/400',
  'https://picsum.photos/seed/lab3/1200/400',
  'https://picsum.photos/seed/lab4/1200/400',
  'https://picsum.photos/seed/lab5/1200/400',
  'https://picsum.photos/seed/lab6/1200/400',
  'https://picsum.photos/seed/lab7/1200/400',
  'https://picsum.photos/seed/lab8/1200/400',
  'https://picsum.photos/seed/lab9/1200/400',
  'https://picsum.photos/seed/lab10/1200/400'
]

// 随机预览图
export function randomImage(): string {
  let covers: string[] = []

  try {
    const store = useConfigStore()
    covers = store.web.covers || []
  } catch {
    // store 可能未初始化
  }

  // 如果没有配置封面，使用默认封面
  if (!covers || covers.length === 0) {
    covers = defaultCovers
  }

  return covers[getRandom(0, covers.length - 1)]
}

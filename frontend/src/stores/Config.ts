import { getLayoutDataAPI, getWebDataAPI } from '@/api/Project'
import { defineStore } from 'pinia'

// 网站配置
export const useConfigStore = defineStore('config', () => {
    // 暗黑还是光亮
    const isTheme = ref<boolean>(false)

    // 首页布局
    const layout = ref<Layout>({
        // 选择文章布局方式
        isArticleLayout: "classics",
        // 选择显示的侧边栏模块
        rightSidebar: ["author", "hotArticle", "randomArticle", "newComments"],
        // 首页背景图
        swiperImage: "https://bu.dusays.com/2023/11/10/654e2cf6055b0.jpg",
        // 打字机文本
        swiperText: ['欢迎来到实验室协作平台', '探索 · 创新 · 协作 · 传承']
    })

    const web = ref<WebConfig>({
        url: "",
        favicon: "/favicon.ico",
        title: "实验室协作平台",
        subhead: "探索 · 创新 · 协作 · 传承",
        light_logo: "",
        dark_logo: "",
        description: "一站式实验室管理与协作解决方案",
        keyword: "",
        footer: "",
        font: '',
        covers: [],
        social: []
    })

    const updateIsTheme = (data: boolean) => {
        isTheme.value = data
    }

    // 获取首页布局配置
    // TODO: 后端接口暂未实现，暂时注释
    const getLayoutData = async () => {
        // const { data } = await getLayoutDataAPI()
        // layout.value = data;
    }

    // 获取网站配置
    // TODO: 后端接口暂未实现，暂时注释
    const getWebData = async () => {
        // const { data } = await getWebDataAPI()
        // web.value = data;
    }
    // getWebData()

    return { isTheme, updateIsTheme, layout, getLayoutData, web, getWebData }
})
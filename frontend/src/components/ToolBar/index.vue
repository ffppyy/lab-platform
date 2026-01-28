<script setup lang="ts">
import { ElNotification, ElMessageBox } from 'element-plus';
import { configAPI, type MusicItem } from '@/api/Config';

// 音乐播放相关
const isPlaying = ref(false)
const audioRef = ref<HTMLAudioElement | null>(null)
const musicDialogVisible = ref(false)

// 播放列表
const playlist = ref<MusicItem[]>([])
const currentIndex = ref(0)

// 当前播放的音乐URL
const currentMusicUrl = computed(() => {
  if (playlist.value.length > 0 && currentIndex.value < playlist.value.length) {
    return playlist.value[currentIndex.value].url
  }
  return ''
})

// 当前歌曲名
const currentMusicName = computed(() => {
  if (playlist.value.length > 0 && currentIndex.value < playlist.value.length) {
    return playlist.value[currentIndex.value].name
  }
  return '未知歌曲'
})

// 是否启用自动播放
const autoPlay = ref(false)

// 歌词相关
interface LyricLine {
  time: number  // 秒
  text: string
}
const showLyric = ref(false)
const configLoaded = ref(false)

// 当前歌词文本
const currentLyricText = computed(() => {
  if (playlist.value.length > 0 && currentIndex.value < playlist.value.length) {
    return playlist.value[currentIndex.value].lyric || ''
  }
  return ''
})

// 从服务器加载音乐配置
const loadMusicConfig = async () => {
  try {
    const res = await configAPI.getMusicConfig()
    if (res.code === 200 && res.data) {
      // 兼容旧格式：如果有 musicUrl 但没有 playlist，自动转换
      if (res.data.musicUrl && (!res.data.playlist || res.data.playlist.length === 0)) {
        playlist.value = [{
          name: '背景音乐',
          url: res.data.musicUrl,
          lyric: res.data.lyric || ''
        }]
      } else {
        playlist.value = res.data.playlist || []
      }
      currentIndex.value = res.data.currentIndex || 0
      autoPlay.value = res.data.autoPlay || false
      showLyric.value = res.data.showLyric || false
    }
  } catch (e) {
    console.error('加载音乐配置失败:', e)
  } finally {
    configLoaded.value = true
  }
}

// 添加歌曲表单
const addMusicForm = ref<MusicItem>({ name: '', url: '', lyric: '' })

const parsedLyrics = ref<LyricLine[]>([])
const currentLyricIndex = ref(-1)
const currentLyric = ref('')

// 解析LRC歌词
const parseLyric = (lrc: string): LyricLine[] => {
  if (!lrc) return []
  const lines = lrc.split('\n')
  const result: LyricLine[] = []
  const timeRegex = /\[(\d{2}):(\d{2})\.?(\d{0,3})\]/g

  for (const line of lines) {
    const matches = [...line.matchAll(timeRegex)]
    if (matches.length === 0) continue

    const text = line.replace(timeRegex, '').trim()
    if (!text) continue

    for (const match of matches) {
      const minutes = parseInt(match[1])
      const seconds = parseInt(match[2])
      const ms = match[3] ? parseInt(match[3].padEnd(3, '0')) : 0
      const time = minutes * 60 + seconds + ms / 1000
      result.push({ time, text })
    }
  }

  return result.sort((a, b) => a.time - b.time)
}

// 更新当前歌词
const updateCurrentLyric = () => {
  if (!audioRef.value || parsedLyrics.value.length === 0) {
    currentLyric.value = ''
    return
  }

  const currentTime = audioRef.value.currentTime
  let index = -1

  for (let i = 0; i < parsedLyrics.value.length; i++) {
    if (parsedLyrics.value[i].time <= currentTime) {
      index = i
    } else {
      break
    }
  }

  if (index !== currentLyricIndex.value) {
    currentLyricIndex.value = index
    currentLyric.value = index >= 0 ? parsedLyrics.value[index].text : ''
  }
}

// 监听歌词变化，重新解析
watch(currentLyricText, (newVal) => {
  parsedLyrics.value = parseLyric(newVal)
  currentLyricIndex.value = -1
  currentLyric.value = ''
}, { immediate: true })

// 切换播放状态
const toggleMusic = () => {
  if (!audioRef.value || playlist.value.length === 0) {
    ElNotification({ title: '提示', message: '播放列表为空，请先添加歌曲', type: 'warning' })
    openMusicSettings()
    return
  }

  if (isPlaying.value) {
    audioRef.value.pause()
    isPlaying.value = false
  } else {
    playMusic()
  }
}

// 播放音乐
const playMusic = () => {
  if (!audioRef.value || playlist.value.length === 0) return

  audioRef.value.play()
    .then(() => {
      isPlaying.value = true
    })
    .catch((err) => {
      console.error('播放失败:', err)
    })
}

// 播放上一首
const playPrev = () => {
  if (playlist.value.length === 0) return
  currentIndex.value = currentIndex.value > 0 ? currentIndex.value - 1 : playlist.value.length - 1
  nextTick(() => {
    if (audioRef.value) {
      audioRef.value.load()
      playMusic()
    }
  })
}

// 播放下一首
const playNext = () => {
  if (playlist.value.length === 0) return
  currentIndex.value = currentIndex.value < playlist.value.length - 1 ? currentIndex.value + 1 : 0
  nextTick(() => {
    if (audioRef.value) {
      audioRef.value.load()
      playMusic()
    }
  })
}

// 播放指定歌曲
const playAt = (index: number) => {
  if (index < 0 || index >= playlist.value.length) return
  currentIndex.value = index
  nextTick(() => {
    if (audioRef.value) {
      audioRef.value.load()
      playMusic()
    }
  })
}

// 歌曲播放结束，自动下一首
const handleMusicEnded = () => {
  isPlaying.value = false
  playNext()
}

// 尝试自动播放
const tryAutoPlay = () => {
  if (autoPlay.value && audioRef.value && playlist.value.length > 0) {
    playMusic()
  }
}

// 标记是否已尝试过自动播放
const hasTriedAutoPlay = ref(false)

// 打开音乐设置
const openMusicSettings = () => {
  addMusicForm.value = { name: '', url: '', lyric: '' }
  musicDialogVisible.value = true
}

// 添加歌曲
const handleAddMusic = async () => {
  if (!addMusicForm.value.name || !addMusicForm.value.url) {
    ElNotification({ title: '提示', message: '请填写歌曲名和链接', type: 'warning' })
    return
  }

  try {
    const res = await configAPI.addMusic(addMusicForm.value)
    if (res.code === 200) {
      playlist.value.push({ ...addMusicForm.value })
      addMusicForm.value = { name: '', url: '', lyric: '' }
      ElNotification({ title: '成功', message: '歌曲已添加', type: 'success' })
    }
  } catch (e) {
    console.error('添加歌曲失败:', e)
  }
}

// 删除歌曲
const handleRemoveMusic = async (index: number) => {
  try {
    await ElMessageBox.confirm('确定删除这首歌曲吗？', '提示', { type: 'warning' })
    const res = await configAPI.removeMusic(index)
    if (res.code === 200) {
      playlist.value.splice(index, 1)
      if (currentIndex.value >= playlist.value.length) {
        currentIndex.value = Math.max(0, playlist.value.length - 1)
      }
      ElNotification({ title: '成功', message: '歌曲已删除', type: 'success' })
    }
  } catch (e) {
    // 用户取消
  }
}

// 保存设置
const saveSettings = async () => {
  try {
    const res = await configAPI.saveMusicConfig({
      autoPlay: autoPlay.value,
      showLyric: showLyric.value,
      playlist: playlist.value,
      currentIndex: currentIndex.value
    })

    if (res.code === 200) {
      ElNotification({ title: '成功', message: '设置已保存', type: 'success' })
    }
  } catch (e) {
    console.error('保存设置失败:', e)
  }
  musicDialogVisible.value = false
}

// 监听用户首次交互，尝试自动播放
onMounted(async () => {
  // 先加载配置
  await loadMusicConfig()

  // 处理用户首次交互
  const handleFirstInteraction = () => {
    if (configLoaded.value && autoPlay.value && !isPlaying.value && !hasTriedAutoPlay.value && playlist.value.length > 0) {
      hasTriedAutoPlay.value = true
      tryAutoPlay()
    }
    document.removeEventListener('click', handleFirstInteraction)
    document.removeEventListener('keydown', handleFirstInteraction)
    document.removeEventListener('touchstart', handleFirstInteraction)
  }

  // 配置加载完成后，先直接尝试自动播放
  if (autoPlay.value && audioRef.value && playlist.value.length > 0) {
    hasTriedAutoPlay.value = true
    // 等待音频源加载
    await nextTick()
    audioRef.value.play()
      .then(() => {
        isPlaying.value = true
        console.log('自动播放成功')
      })
      .catch((err) => {
        // 浏览器阻止自动播放，等待用户首次交互
        console.log('自动播放被阻止，等待用户交互:', err.message)
        hasTriedAutoPlay.value = false
        document.addEventListener('click', handleFirstInteraction)
        document.addEventListener('keydown', handleFirstInteraction)
        document.addEventListener('touchstart', handleFirstInteraction)
      })
  }

  // 监听音频时间更新，同步歌词
  if (audioRef.value) {
    audioRef.value.addEventListener('timeupdate', updateCurrentLyric)
  }
})

onUnmounted(() => {
  if (audioRef.value) {
    audioRef.value.removeEventListener('timeupdate', updateCurrentLyric)
  }
})

// 是否显示目录
const isDirectory = () => {
    const essay = document.querySelector(".main .left") as HTMLElement
    const directory = document.querySelector(".main .directory") as HTMLElement

    let essayWidth = essay.style.width

    if (essayWidth === "100%") {
        essay.style.width = "73%"
        directory.style.display = "block"
    } else {
        essay.style.width = "100%"
        directory.style.display = "none"
    }
}

// 简化写法
const $css = document.documentElement.style

// 白天黑夜切换
const isTheme = ref<boolean>(false)


import { useConfigStore } from '@/stores'
const store = useConfigStore()

watch(isTheme, is => {
    const root: HTMLHtmlElement = document.querySelector("html")!

    // 主题切换
    if (is) {
        // 暗黑主题
        root.className = "dark"

        $css.setProperty("--borderColor", "#2b333e")
        $css.setProperty("--shadeColor", "0px 4px 15px 0px rgba(255,255,255,0.05)")
        $css.setProperty("--underBorderColor", "#464646")
        $css.setProperty("--textColor", "#fff")
    } else {
        // 光亮主题
        root.className = "light"

        $css.setProperty("--borderColor", "#eee")
        $css.setProperty("--shadeColor", "0 2px 8px rgba(186, 186, 186, 0.15)")
        $css.setProperty("--underBorderColor", "#eee")
        $css.setProperty("--textColor", "#333")
    }

    store.updateIsTheme(is)
})






// 颜色弹出框
const topicDialog = ref(false)

// 自定义主题颜色
const localColor = localStorage.getItem("topicColor")
const color = ref(localColor || "#539dfd")

$css.setProperty("--color", color.value)

// 更新主题色
const updateColor = () => {
    topicDialog.value = false

    // 更改css变量--color的值
    $css.setProperty("--color", color.value)

    // 将主题色存储在本地
    localStorage.setItem("topicColor", color.value)

    ElNotification({
        title: '通知',
        message: '更改主题色成功',
        type: 'success',
    })
}
</script>

<template>
    <div class="toolBar">
        <!-- 文章目录 -->
        <img src="@/assets/svg/other/directory.svg" alt="" class="item" @click="isDirectory" />

        <!-- 黑夜 -->
        <iconpark-icon name="sun" class="item" style="color: #f5a630;" @click="isTheme = !isTheme" v-if="isTheme" />

        <!-- 白天 -->
        <iconpark-icon name="dark-mode-9dj2acj3" class="item" style="color: #62acf9;" @click="isTheme = !isTheme"
            v-else />

        <!-- 个性化 -->
        <img src="@/assets/svg/other/custom.svg" alt="" class="item" @click="topicDialog = true" />

        <!-- 播放音乐 -->
        <div
            class="item music-btn"
            :class="{ playing: isPlaying }"
            @click="toggleMusic"
            @contextmenu.prevent="openMusicSettings"
            title="左键播放/暂停，右键设置"
        >
            <span class="music-icon">{{ isPlaying ? '⏸️' : '🎵' }}</span>
        </div>

        <!-- 返回顶部 -->
        <img src="@/assets/svg/other/top.svg" alt="" class="item" />

        <!-- 返回顶部核心代码 -->
        <el-backtop class="backtop" :right="85" :bottom="155" style="z-index: 999;">
            <img src="@/assets/svg/other/top.svg" alt="" style="width: 30px;" />
        </el-backtop>
    </div>

    <!-- 弹出框：自定义颜色 -->
    <el-dialog v-model="topicDialog" title="Tips" width="30%">
        <!-- 自定义头部标题 -->
        <template #header style="display: flex; align-items: center;">
            <img src="@/assets/svg/other/custom.svg" style="width: 30px; margin-right: 10px;" />
            <span>不止一种色彩！</span>
        </template>

        <!-- 颜色列表 -->
        <div class="list">
            <div class="item" style="backgroundColor: #539DFD;" @click="color = '#539DFD'"></div>
            <div class="item" style="backgroundColor: #42b983;" @click="color = '#42b983'"></div>
            <div class="item" style="backgroundColor: #727cf5;" @click="color = '#727cf5'"></div>
            <div class="item" style="backgroundColor: #fa6946;" @click="color = '#fa6946'"></div>
            <div class="item" style="backgroundColor: #fab64f;" @click="color = '#fab64f'"></div>
            <div class="item" style="backgroundColor: #44b6a0;" @click="color = '#44b6a0'"></div>
            <div class="item" style="backgroundColor: #30362f;" @click="color = '#30362f'"></div>
            <div class="item" style="backgroundColor: #dc382f;" @click="color = '#dc382f'"></div>
            <div class="item" style="backgroundColor: #a18acd;" @click="color = '#a18acd'"></div>
        </div>

        <!-- 自定义颜色 -->
        <div style="margin: 30px 10px -10px;">
            <span>自定义主题色：</span>
            <el-color-picker v-model="color" />
        </div>

        <template #footer>
            <span class="dialog-footer">
                <el-button @click="topicDialog = false">取消更改</el-button>

                <el-button type="primary" @click="updateColor">更改色彩</el-button>
            </span>
        </template>
    </el-dialog>

    <!-- 背景音乐 -->
    <audio ref="audioRef" :src="currentMusicUrl" preload="auto" @ended="handleMusicEnded" @timeupdate="updateCurrentLyric"></audio>

    <!-- 歌词显示 -->
    <Transition name="lyric-fade">
        <div v-if="isPlaying && showLyric" class="lyric-float">
            <div class="lyric-avatar">
                <span class="avatar-char">🎧</span>
                <span class="music-note note-1">♪</span>
                <span class="music-note note-2">♫</span>
            </div>
            <div class="music-wave">
                <span></span><span></span><span></span><span></span><span></span>
            </div>
            <span class="lyric-text">{{ currentLyric || currentMusicName }}</span>
            <div class="music-wave">
                <span></span><span></span><span></span><span></span><span></span>
            </div>
            <!-- 上下曲按钮 -->
            <div class="lyric-controls" v-if="playlist.length > 1">
                <span class="control-btn" @click="playPrev">⏮</span>
                <span class="control-btn" @click="playNext">⏭</span>
            </div>
        </div>
    </Transition>

    <!-- 音乐设置弹窗 -->
    <el-dialog v-model="musicDialogVisible" title="音乐设置" width="600px">
        <template #header>
            <div style="display: flex; align-items: center; gap: 10px;">
                <span style="font-size: 24px;">🎵</span>
                <span>背景音乐设置</span>
            </div>
        </template>

        <div class="music-settings">
            <!-- 播放设置 -->
            <div class="setting-section">
                <div class="section-title">播放设置</div>
                <el-checkbox v-model="autoPlay">进入网站自动播放</el-checkbox>
                <el-checkbox v-model="showLyric" style="margin-left: 20px;">显示歌词</el-checkbox>
            </div>

            <!-- 播放列表 -->
            <div class="setting-section">
                <div class="section-title">播放列表 ({{ playlist.length }} 首)</div>
                <div class="playlist" v-if="playlist.length > 0">
                    <div
                        v-for="(item, index) in playlist"
                        :key="index"
                        class="playlist-item"
                        :class="{ active: index === currentIndex && isPlaying }"
                    >
                        <span class="item-index">{{ index + 1 }}</span>
                        <span class="item-name" @click="playAt(index)">{{ item.name }}</span>
                        <span class="item-actions">
                            <el-button link type="primary" size="small" @click="playAt(index)">播放</el-button>
                            <el-button link type="danger" size="small" @click="handleRemoveMusic(index)">删除</el-button>
                        </span>
                    </div>
                </div>
                <div v-else class="empty-playlist">暂无歌曲，请添加</div>
            </div>

            <!-- 添加歌曲 -->
            <div class="setting-section">
                <div class="section-title">添加歌曲</div>
                <el-form :model="addMusicForm" label-position="top" size="small">
                    <el-row :gutter="12">
                        <el-col :span="8">
                            <el-form-item label="歌曲名">
                                <el-input v-model="addMusicForm.name" placeholder="歌曲名称" />
                            </el-form-item>
                        </el-col>
                        <el-col :span="16">
                            <el-form-item label="音乐链接">
                                <el-input v-model="addMusicForm.url" placeholder="MP3直链 URL" />
                            </el-form-item>
                        </el-col>
                    </el-row>
                    <el-form-item label="LRC歌词（可选）">
                        <el-input
                            v-model="addMusicForm.lyric"
                            type="textarea"
                            :rows="3"
                            placeholder="粘贴LRC格式歌词"
                        />
                    </el-form-item>
                    <el-button type="primary" size="small" @click="handleAddMusic">添加到列表</el-button>
                </el-form>
            </div>

            <!-- 提示 -->
            <div class="tips">
                <p>• 网易云音乐外链：https://music.163.com/song/media/outer/url?id=歌曲ID.mp3</p>
                <p>• 自动播放需要用户首次点击页面后生效（浏览器限制）</p>
            </div>
        </div>

        <template #footer>
            <el-button @click="musicDialogVisible = false">关闭</el-button>
            <el-button type="primary" @click="saveSettings">保存设置</el-button>
        </template>
    </el-dialog>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

.toolBar {
    display: flex;
    flex-direction: column;
    position: fixed;
    right: 80px;
    bottom: 150px;
    width: 50px;
    border: 1px solid #eee;
    background-color: #fff;
    user-select: none;
    z-index: 999;
    @include container;

    .item {
        padding: 10px;
        font-size: 30px;
        border-radius: 5px;
        border-bottom: 1px solid #eee;
        transition: all $move;
        cursor: pointer;

        &:hover {
            background-color: #f7f4f4;
        }

        &:last-child {
            border-bottom: none;
        }
    }

    .music-btn {
        display: flex;
        align-items: center;
        justify-content: center;

        .music-icon {
            font-size: 24px;
            line-height: 1;
        }

        &.playing {
            background-color: rgba(34, 197, 94, 0.1);

            .music-icon {
                animation: pulse 1.5s ease-in-out infinite;
            }
        }
    }
}

@keyframes pulse {
    0%, 100% {
        transform: scale(1);
    }
    50% {
        transform: scale(1.1);
    }
}

.list {
    display: flex;
    justify-content: center;

    .item {
        width: 30px;
        height: 30px;
        margin-right: 20px;
        border-radius: $round;
        cursor: pointer;
    }
}

// 自定义element-plus 弹框样式
.dialog-footer button:first-child {
    margin-right: 10px;
}

.dialog-footer button {
    padding: 10px;
}

// 自定义颜色的宽度
:deep(.el-color-picker__trigger) {
    width: 330px;
}

// 音乐设置样式
.music-settings {
    .setting-section {
        margin-bottom: 20px;

        .section-title {
            font-weight: 600;
            margin-bottom: 10px;
            color: #333;
            font-size: 14px;
        }
    }

    .playlist {
        max-height: 200px;
        overflow-y: auto;
        border: 1px solid #eee;
        border-radius: 8px;

        .playlist-item {
            display: flex;
            align-items: center;
            padding: 10px 12px;
            border-bottom: 1px solid #f5f5f5;
            transition: all 0.2s;

            &:last-child {
                border-bottom: none;
            }

            &:hover {
                background: #f9f9f9;
            }

            &.active {
                background: linear-gradient(135deg, rgba(83, 157, 253, 0.1), rgba(83, 157, 253, 0.05));

                .item-name {
                    color: $color;
                    font-weight: 500;
                }

                .item-index {
                    background: $color;
                    color: #fff;
                }
            }

            .item-index {
                width: 24px;
                height: 24px;
                border-radius: 50%;
                background: #f0f0f0;
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 12px;
                color: #999;
                margin-right: 10px;
                flex-shrink: 0;
            }

            .item-name {
                flex: 1;
                font-size: 14px;
                color: #333;
                cursor: pointer;
                overflow: hidden;
                text-overflow: ellipsis;
                white-space: nowrap;

                &:hover {
                    color: $color;
                }
            }

            .item-actions {
                flex-shrink: 0;
            }
        }
    }

    .empty-playlist {
        padding: 30px;
        text-align: center;
        color: #999;
        background: #f9f9f9;
        border-radius: 8px;
    }

    .tips {
        margin-top: 15px;
        padding: 10px;
        background: #f9f9f9;
        border-radius: 6px;
        font-size: 12px;
        color: #999;

        p {
            margin: 4px 0;
        }
    }
}

// 歌词浮动显示
.lyric-float {
    position: fixed;
    bottom: 30px;
    left: 50%;
    transform: translateX(-50%);
    z-index: 998;
    display: flex;
    align-items: center;
    gap: 14px;
    background: rgba(255, 255, 255, 0.65);
    backdrop-filter: blur(20px);
    padding: 12px 24px 12px 16px;
    border-radius: 50px;
    box-shadow: $shadeColor, 0 8px 32px rgba(0, 0, 0, 0.08);
    border: 1px solid $borderColor;
    animation: float 3s ease-in-out infinite;

    // 可爱头像区域
    .lyric-avatar {
        position: relative;
        width: 42px;
        height: 42px;
        background: linear-gradient(135deg, rgba(var(--color-rgb, 83, 157, 253), 0.15) 0%, rgba(var(--color-rgb, 83, 157, 253), 0.05) 100%);
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        .avatar-char {
            font-size: 22px;
            animation: bounce 1s ease-in-out infinite;
        }

        // 飘动的音符
        .music-note {
            position: absolute;
            font-size: 12px;
            color: $color;
            animation: float-note 2s ease-in-out infinite;
            opacity: 0.8;

            &.note-1 {
                top: -2px;
                right: -2px;
                animation-delay: 0s;
            }

            &.note-2 {
                top: 2px;
                right: -8px;
                animation-delay: 0.5s;
                font-size: 10px;
            }
        }
    }

    .lyric-text {
        color: $textColor;
        font-size: 15px;
        font-weight: 500;
        white-space: nowrap;
        letter-spacing: 0.5px;
        max-width: 300px;
        overflow: hidden;
        text-overflow: ellipsis;
    }

    .lyric-controls {
        display: flex;
        gap: 8px;
        margin-left: 8px;

        .control-btn {
            cursor: pointer;
            font-size: 16px;
            opacity: 0.7;
            transition: all 0.2s;

            &:hover {
                opacity: 1;
                transform: scale(1.2);
            }
        }
    }

    // 音乐波形动画
    .music-wave {
        display: flex;
        align-items: center;
        gap: 2px;
        height: 16px;

        span {
            display: block;
            width: 3px;
            height: 100%;
            background: $color;
            border-radius: 3px;
            animation: wave 1s ease-in-out infinite;

            &:nth-child(1) { animation-delay: 0s; height: 60%; }
            &:nth-child(2) { animation-delay: 0.1s; height: 100%; }
            &:nth-child(3) { animation-delay: 0.2s; height: 40%; }
            &:nth-child(4) { animation-delay: 0.3s; height: 80%; }
            &:nth-child(5) { animation-delay: 0.4s; height: 50%; }
        }
    }
}

@keyframes bounce {
    0%, 100% {
        transform: translateY(0);
    }
    50% {
        transform: translateY(-3px);
    }
}

@keyframes float-note {
    0%, 100% {
        transform: translateY(0) rotate(0deg);
        opacity: 0.8;
    }
    50% {
        transform: translateY(-6px) rotate(10deg);
        opacity: 1;
    }
}

// 暗色模式适配
:global(.dark) .lyric-float {
    background: rgba(30, 41, 59, 0.7);
    border-color: rgba(255, 255, 255, 0.1);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);

    .lyric-avatar {
        background: linear-gradient(135deg, rgba(255, 255, 255, 0.1) 0%, rgba(255, 255, 255, 0.05) 100%);
    }
}

@keyframes float {
    0%, 100% {
        transform: translateX(-50%) translateY(0);
    }
    50% {
        transform: translateX(-50%) translateY(-5px);
    }
}

@keyframes wave {
    0%, 100% {
        transform: scaleY(0.5);
        opacity: 0.7;
    }
    50% {
        transform: scaleY(1);
        opacity: 1;
    }
}

@keyframes glow-rotate {
    0% {
        background-position: 0% 50%;
    }
    50% {
        background-position: 100% 50%;
    }
    100% {
        background-position: 0% 50%;
    }
}

// 歌词过渡动画
.lyric-fade-enter-active,
.lyric-fade-leave-active {
    transition: all 0.5s cubic-bezier(0.4, 0, 0.2, 1);
}

.lyric-fade-enter-from {
    opacity: 0;
    transform: translateX(-50%) translateY(20px) scale(0.9);
}

.lyric-fade-leave-to {
    opacity: 0;
    transform: translateX(-50%) translateY(-10px) scale(0.9);
}

// 移动端适配
@media (max-width: 900px) {
    // 工具栏移动端样式
    .toolBar {
        right: 15px;
        bottom: 140px; // 底部导航栏60px + 安全距离

        .item {
            padding: 8px;
            font-size: 24px;
        }

        .music-btn .music-icon {
            font-size: 20px;
        }
    }

    // 歌词浮动移动端样式
    .lyric-float {
        bottom: 80px; // 底部导航栏上方
        padding: 10px 16px 10px 12px;
        border-radius: 30px;
        gap: 10px;
        max-width: calc(100vw - 40px);

        .lyric-avatar {
            width: 32px;
            height: 32px;

            .avatar-char {
                font-size: 16px;
            }

            .music-note {
                font-size: 10px;

                &.note-2 {
                    font-size: 8px;
                }
            }
        }

        .lyric-text {
            font-size: 13px;
            max-width: 150px;
        }

        .music-wave {
            height: 12px;
            gap: 1.5px;

            span {
                width: 2px;
            }
        }

        .lyric-controls {
            gap: 6px;
            margin-left: 4px;

            .control-btn {
                font-size: 14px;
            }
        }
    }

    // 返回顶部按钮移动端位置
    :deep(.el-backtop) {
        right: 20px !important;
        bottom: 140px !important;
    }
}
</style>

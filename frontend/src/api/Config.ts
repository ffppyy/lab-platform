import Request from '@/utils/Request'
import type { http } from '@/types/Response'

const request = Request.instance.request

// 单首歌曲
export interface MusicItem {
  name: string      // 歌曲名
  url: string       // 音乐链接
  lyric?: string    // LRC歌词
}

// 音乐配置
export interface MusicConfig {
  autoPlay?: boolean       // 自动播放
  showLyric?: boolean      // 显示歌词
  playlist?: MusicItem[]   // 歌曲列表
  currentIndex?: number    // 当前播放索引
}

export const configAPI = {
  /**
   * 获取音乐配置
   */
  getMusicConfig: (): http<MusicConfig> =>
    request.get('/config/music'),

  /**
   * 保存音乐配置
   */
  saveMusicConfig: (config: MusicConfig): http<void> =>
    request.post('/config/music', config),

  /**
   * 添加歌曲到播放列表
   */
  addMusic: (music: MusicItem): http<void> =>
    request.post('/config/music/add', music),

  /**
   * 删除歌曲
   */
  removeMusic: (index: number): http<void> =>
    request.delete(`/config/music/${index}`)
}

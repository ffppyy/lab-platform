import Request from '@/utils/Request'
import type { http } from '@/types/Response'

const request = Request.instance.request

export interface WeatherInfo {
  weather: string       // 天气现象
  temperature: string   // 温度
  humidity: string      // 湿度
  windDirection: string // 风向
  windPower: string     // 风力
  city: string          // 城市
  province?: string     // 省份
  icon: string          // 天气图标
  reportTime?: string   // 发布时间
  ip?: string           // IP地址
  error?: boolean       // 是否出错
}

export interface WeatherConfig {
  enabled: boolean      // 是否启用天气功能
}

export const weatherAPI = {
  /**
   * 获取天气配置
   */
  getConfig: (): http<WeatherConfig> => {
    return request.get('/weather/config')
  },

  /**
   * 根据 IP 获取天气（自动定位）
   */
  getWeather: (): http<WeatherInfo> => {
    return request.get('/weather')
  },

  /**
   * 根据城市名称获取天气
   */
  getWeatherByCity: (city: string): http<WeatherInfo> => {
    return request.get('/weather/city', { params: { city } })
  }
}

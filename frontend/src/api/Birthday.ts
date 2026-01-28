import Request from '@/utils/Request'
import type { http } from '@/types/Response'
import type {
  BirthdayUser,
  BirthdayWish,
  SendWishData
} from '@/types/Birthday'

const request = Request.instance.request

export const birthdayAPI = {
  /**
   * 获取今日过生日的用户列表
   */
  getTodayBirthdays: (): http<BirthdayUser[]> =>
    request.get('/birthday/today'),

  /**
   * 获取用户收到的祝福
   */
  getUserWishes: (userId: number, year?: number): http<BirthdayWish[]> =>
    request.get(`/birthday/user/${userId}/wishes`, { params: year ? { year } : {} }),

  /**
   * 发送生日祝福
   */
  sendWish: (userId: number, data: SendWishData): http<BirthdayWish> =>
    request.post(`/birthday/user/${userId}/wishes`, data)
}

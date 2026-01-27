import Request from '@/utils/Request'
import type { http } from '@/types/Response'

const request = Request.instance.request

export interface MobileUploadImage {
  imageId: string
  imageUrl: string
  filename: string
  fileSize: number
  uploadTime: number
}

export interface MobileUploadSession {
  sessionId: string
  createTime: number
  expireTime: number
  images: MobileUploadImage[]
  status: 'active' | 'completed' | 'expired'
  maxImages: number
}

export interface CreateSessionResponse {
  sessionId: string
  expireTime: number
  maxImages: number
  uploadUrl: string
}

export const mobileUploadAPI = {
  /**
   * 创建上传会话
   */
  createSession: (): http<CreateSessionResponse> =>
    request.post('/mobile-upload/session/create'),

  /**
   * 获取会话状态
   */
  getSession: (sessionId: string): http<MobileUploadSession> =>
    request.get(`/mobile-upload/session/${sessionId}`),

  /**
   * 删除会话
   */
  deleteSession: (sessionId: string): http<string> =>
    request.delete(`/mobile-upload/session/${sessionId}`),

  /**
   * 手机端上传图片
   */
  uploadImage: (sessionId: string, file: File): http<MobileUploadImage> => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post(`/mobile-upload/${sessionId}/upload`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  /**
   * 删除图片
   */
  deleteImage: (sessionId: string, imageId: string): http<string> =>
    request.delete(`/mobile-upload/${sessionId}/image/${imageId}`),

  /**
   * 完成上传
   */
  completeSession: (sessionId: string): http<string> =>
    request.post(`/mobile-upload/${sessionId}/complete`)
}

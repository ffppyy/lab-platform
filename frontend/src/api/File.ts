import Request from '@/utils/Request'
import type { http } from '@/types/Response'

const request = Request.instance.request

export interface UploadResult {
  url: string;
  filename: string;
  size: number;
}

export const fileAPI = {
  /**
   * 上传图片
   */
  uploadImage: (file: File): http<UploadResult> => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/file/upload/image', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  /**
   * 上传文件
   */
  uploadFile: (file: File): http<UploadResult> => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/file/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  /**
   * 上传多个图片
   */
  uploadImages: (files: File[]): http<UploadResult[]> => {
    const formData = new FormData()
    files.forEach((file, index) => {
      formData.append(`files[${index}]`, file)
    })
    return request.post('/file/upload/images', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}

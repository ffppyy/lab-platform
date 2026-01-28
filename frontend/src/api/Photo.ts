import Request from '@/utils/Request'

export interface Photo {
  id: number
  userId: number
  title: string
  description: string
  url: string
  thumbnailUrl: string
  category: string
  photoDate: string
  fileSize: number
  width: number
  height: number
  viewCount: number
  createdAt: string
  updatedAt: string
  uploaderName?: string
  uploaderAvatar?: string
}

export interface PhotoListResponse {
  page: number
  size: number
  total: number
  records: Photo[]
}

export interface PhotoStats {
  total: number
  categoryStats: Array<{ category: string; count: number }>
}

export const photoAPI = {
  // 获取照片列表
  getPhotos(params: { category?: string; pageNum?: number; pageSize?: number }) {
    return Request.instance.request<PhotoListResponse>({
      url: '/photo/list',
      method: 'get',
      params
    })
  },

  // 获取照片详情
  getPhoto(id: number) {
    return Request.instance.request<Photo>({
      url: `/photo/${id}`,
      method: 'get'
    })
  },

  // 上传照片
  uploadPhoto(formData: FormData) {
    return Request.instance.request<Photo>({
      url: '/photo/upload',
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  // 删除照片
  deletePhoto(id: number) {
    return Request.instance.request({
      url: `/photo/${id}`,
      method: 'delete'
    })
  },

  // 获取统计信息
  getStats() {
    return Request.instance.request<PhotoStats>({
      url: '/photo/stats',
      method: 'get'
    })
  }
}

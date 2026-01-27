import Request from '@/utils/Request'

export interface Game {
  id: number
  name: string
  type: string
  description: string
  coverImage: string
  minPlayers: number
  maxPlayers: number
  playTime: string
  difficulty: string
  platform: string
  tags: string
  ownedByLab: number
  ownerUserId: number
  location: string
  wantPlayCount: number
  createdBy: number
  createdAt: string
  creatorName?: string
  creatorAvatar?: string
  ownerName?: string
  isWantPlay?: boolean
}

export const gameAPI = {
  getGames(params: { type?: string; ownedByLab?: number; keyword?: string; pageNum?: number; pageSize?: number }) {
    return Request.instance.request<{ current: number; size: number; total: number; records: Game[] }>({
      url: '/game/list',
      method: 'get',
      params
    })
  },

  getGame(id: number) {
    return Request.instance.request<Game>({
      url: `/game/${id}`,
      method: 'get'
    })
  },

  addGame(data: Partial<Game>) {
    return Request.instance.request<Game>({
      url: '/game',
      method: 'post',
      data
    })
  },

  generateByAI(name: string, type: string) {
    return Request.instance.request<Game>({
      url: '/game/generate-by-ai',
      method: 'post',
      data: { name, type }
    })
  },

  updateGame(id: number, data: Partial<Game>) {
    return Request.instance.request<Game>({
      url: `/game/${id}`,
      method: 'put',
      data
    })
  },

  deleteGame(id: number) {
    return Request.instance.request({
      url: `/game/${id}`,
      method: 'delete'
    })
  },

  toggleWantPlay(id: number) {
    return Request.instance.request<{ isWantPlay: boolean; message: string }>({
      url: `/game/${id}/toggle-want`,
      method: 'post'
    })
  },

  getWantPlayUsers(id: number) {
    return Request.instance.request<{ id: number; nickname: string; avatar: string }[]>({
      url: `/game/${id}/want-users`,
      method: 'get'
    })
  }
}

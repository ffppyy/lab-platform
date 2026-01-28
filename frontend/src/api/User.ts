import Request from '@/utils/Request'

// 获取作者信息（通过 space 接口获取用户资料）
export function getAuthorAPI(id: number): http<UserInfo> {
    return Request.instance.request({
        url: `/space/user/${id}`
    })
}

// 获取用户公开资料
export function getUserProfileAPI(id: number) {
    return Request.instance.request({
        url: `/space/user/${id}`
    })
}
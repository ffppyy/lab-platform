interface Response<T> {
    code: number;
    message: string;
    data: T
}

// 简化响应类型
type http<T> = Promise<Response<T>>

interface Paginate<T> {
    current: number,
    size: number,
    pages: number,
    total: number,
    records: T[],
    // Legacy fields for backwards compatibility
    result?: T[],
    next?: boolean,
    prev?: boolean,
    page?: number
}
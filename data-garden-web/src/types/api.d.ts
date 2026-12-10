// API响应基础类型
export interface Result<T> {
    code: number
    message: string
    data: T
}

// 分页请求参数
export interface PageRequest {
    page?: number
    size?: number
}

// 分页响应
export interface PageResult<T> {
    content: T[]
    totalElements: number
    totalPages: number
    size: number
    number: number
}
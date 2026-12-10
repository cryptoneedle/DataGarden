import axios, {type AxiosInstance, type AxiosResponse, type InternalAxiosRequestConfig} from 'axios'
import {Message} from '@arco-design/web-vue'
import type {Result} from '@/types/api'

const request: AxiosInstance = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL,
    timeout: 300000,
    headers: {
        'Content-Type': 'application/json',
    },
})

// 请求拦截器
request.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
        // 可以在这里添加token等
        return config
    },
    (error) => {
        return Promise.reject(error)
    }
)

// 响应拦截器
request.interceptors.response.use(
    (response: AxiosResponse<Result<unknown>>) => {
        const {code, data, message} = response.data
        // 支持多种成功状态码: 200, 0, 20000
        if (code === 200 || code === 0 || code === 20000) {
            return data as unknown as AxiosResponse
        } else {
            Message.error(message || '请求失败')
            return Promise.reject(new Error(message))
        }
    },
    (error) => {
        if (error.response) {
            const {data} = error.response
            // 优先显示后端返回的 message
            const errorMessage = data?.message || '请求失败'
            Message.error(errorMessage)
        } else if (error.message.includes('timeout')) {
            Message.error('请求超时，请稍后重试')
        } else {
            Message.error('网络异常，请检查网络连接')
        }
        return Promise.reject(error)
    }
)

export default request
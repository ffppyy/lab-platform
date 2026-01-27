import axios from "axios";
import type { AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from "axios";
import { ElMessage } from "element-plus";
import router from "@/router";

export default class Request {
    private static _singletonInstance: Request;
    readonly request: AxiosInstance;
    private static readonly baseURL: string = "/api";

    private constructor() {
        this.request = axios.create({
            baseURL: Request.baseURL,
            timeout: 30000
        });

        // 请求拦截器 - 添加 JWT Token
        this.request.interceptors.request.use(
            (config: InternalAxiosRequestConfig) => {
                const token = localStorage.getItem('token');
                if (token && config.headers) {
                    config.headers.Authorization = `Bearer ${token}`;
                }
                return config;
            },
            (error) => {
                return Promise.reject(error);
            }
        );

        // 响应拦截器
        this.request.interceptors.response.use(
            (res: AxiosResponse) => {
                const data = res.data;

                // 如果返回的状态码不是200，说明接口有问题
                if (data.code !== 200) {
                    ElMessage.error(data.message || '请求失败');

                    // 401: 未授权 - 跳转到登录页
                    if (data.code === 401) {
                        localStorage.removeItem('token');
                        localStorage.removeItem('userInfo');
                        router.push('/login');
                    }

                    return Promise.reject(new Error(data.message || '请求失败'));
                }

                return data;
            },
            (error) => {
                // 处理401未授权错误
                if (error.response && error.response.status === 401) {
                    localStorage.removeItem('token');
                    localStorage.removeItem('userInfo');
                    router.push('/login');
                }

                ElMessage.error(error.response?.data?.message || error.message || '网络错误');
                return Promise.reject(error);
            }
        );
    }

    static get instance() {
        if (!Request._singletonInstance) Request._singletonInstance = new Request();
        return Request._singletonInstance;
    }
}
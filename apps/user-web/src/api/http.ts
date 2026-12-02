import axios from 'axios'

const TOKEN_KEY = 'nightnest_token'
const USER_KEY = 'nightnest_user'

export function getToken(): string {
    return localStorage.getItem(TOKEN_KEY) || ''
}

export function setAuth(token: string, user: unknown, remember = true) {
    if (remember) {
        localStorage.setItem(TOKEN_KEY, token)
        localStorage.setItem(USER_KEY, JSON.stringify(user || null))
    } else {
        sessionStorage.setItem(TOKEN_KEY, token)
        sessionStorage.setItem(USER_KEY, JSON.stringify(user || null))
    }
}

export function readUser(): any {
    const raw = localStorage.getItem(USER_KEY) || sessionStorage.getItem(USER_KEY)
    try {
        return raw ? JSON.parse(raw) : null
    } catch (error) {
        return null
    }
}

export function clearAuth() {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(USER_KEY)
}

export function currentToken(): string {
    return localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY) || ''
}

const http = axios.create({
    baseURL: '/api',
    timeout: 15000
})

http.interceptors.request.use((config) => {
    const token = currentToken()
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

http.interceptors.response.use(
    (response) => {
        const payload = response.data
        if (payload && typeof payload.code !== 'undefined') {
            if (payload.code === 200) {
                return payload.data
            }
            if (payload.code === 401) {
                clearAuth()
                if (window.location.pathname !== '/login') {
                    window.location.href = '/login'
                }
            }
            return Promise.reject(new Error(payload.message || '请求失败'))
        }
        return payload
    },
    (error) => {
        const status = error?.response?.status
        if (status === 401) {
            clearAuth()
            if (window.location.pathname !== '/login') {
                window.location.href = '/login'
            }
            return Promise.reject(new Error('登录已失效，请重新登录'))
        }
        const message = error?.response?.data?.message || error.message || '网络异常，请稍后重试'
        return Promise.reject(new Error(message))
    }
)

export default http

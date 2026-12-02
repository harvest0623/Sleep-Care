import http from './http'

export const authApi = {
    captcha: (phone: string) => http.post('/user/auth/captcha', { phone }),
    login: (data: { phone: string; code?: string; password?: string }) => http.post('/user/auth/login', data),
    register: (data: { phone: string; code: string; password: string }) => http.post('/user/auth/register', data),
    resetPassword: (data: { phone: string; code: string; newPassword: string }) =>
        http.post('/user/auth/reset-password', data)
}

export const sleepApi = {
    home: () => http.get('/pc/home'),
    daily: (date?: string) => http.get('/pc/sleep/daily', { params: { date } }),
    records: () => http.get('/pc/sleep/records'),
    trend: (days = 7) => http.get('/pc/sleep/trend', { params: { days } }),
    trendSummary: (days = 7) => http.get('/pc/sleep/trend/summary', { params: { days } }),
    calendar: (month?: string) => http.get('/pc/sleep/calendar', { params: { month } }),
    weekly: () => http.get('/pc/sleep/weekly'),
    saveRecord: (data: Record<string, unknown>) => http.post('/pc/sleep/records', data)
}

export const contentApi = {
    soundCategories: () => http.get('/pc/sounds/categories'),
    sounds: (params?: Record<string, unknown>) => http.get('/pc/sounds', { params }),
    sound: (id: number | string) => http.get(`/pc/sounds/${id}`),
    play: (id: number | string) => http.post(`/pc/sounds/${id}/play`),
    playHistory: () => http.get('/pc/play-history'),
    articleCategories: () => http.get('/pc/articles/categories'),
    articles: (params?: Record<string, unknown>) => http.get('/pc/articles', { params }),
    article: (id: number | string) => http.get(`/pc/articles/${id}`),
    favorites: (type?: string) => http.get('/pc/favorites', { params: { type } }),
    toggleFavorite: (type: string, targetId: number) => http.post('/pc/favorites', { type, targetId }),
    faqs: () => http.get('/pc/faqs'),
    mixes: () => http.get('/pc/mixes'),
    saveMix: (name: string, tracks: string) => http.post('/pc/mixes', { name, tracks }),
    search: (keyword: string) => http.get('/pc/search', { params: { keyword } })
}

export const planApi = {
    list: (params?: Record<string, unknown>) => http.get('/pc/plans', { params }),
    mine: () => http.get('/pc/plans/mine'),
    detail: (id: number | string) => http.get(`/pc/plans/${id}`),
    join: (id: number | string) => http.post(`/pc/plans/${id}/join`),
    checkin: (taskId: number | string) => http.post(`/pc/plans/tasks/${taskId}/checkin`)
}

export const assessmentApi = {
    list: () => http.get('/pc/assessments'),
    detail: (id: number | string) => http.get(`/pc/assessments/${id}`),
    submit: (id: number | string, answers: number[]) => http.post(`/pc/assessments/${id}/submit`, { answers }),
    records: () => http.get('/pc/assessments/records'),
    record: (recordId: number | string) => http.get(`/pc/assessments/records/${recordId}`)
}

export const therapistApi = {
    list: (params?: Record<string, unknown>) => http.get('/pc/therapists', { params }),
    detail: (id: number | string) => http.get(`/pc/therapists/${id}`),
    appointments: () => http.get('/pc/appointments'),
    create: (data: Record<string, unknown>) => http.post('/pc/appointments', data),
    reschedule: (id: number | string, data: Record<string, unknown>) =>
        http.put(`/pc/appointments/${id}/reschedule`, data),
    cancel: (id: number | string) => http.post(`/pc/appointments/${id}/cancel`),
    messages: (id: number | string) => http.get(`/pc/appointments/${id}/messages`),
    send: (id: number | string, content: string) => http.post(`/pc/appointments/${id}/messages`, { content })
}

export const shopApi = {
    products: (params?: Record<string, unknown>) => http.get('/pc/products', { params }),
    product: (id: number | string) => http.get(`/pc/products/${id}`),
    cart: () => http.get('/pc/cart'),
    addCart: (productId: number, quantity = 1) => http.post('/pc/cart', { productId, quantity }),
    updateCart: (id: number, data: Record<string, unknown>) => http.put(`/pc/cart/${id}`, data),
    removeCart: (id: number) => http.delete(`/pc/cart/${id}`),
    orders: (status?: string) => http.get('/pc/orders', { params: { status } }),
    createOrder: (data: Record<string, unknown>) => http.post('/pc/orders', data),
    order: (id: number | string) => http.get(`/pc/orders/${id}`),
    pay: (id: number | string) => http.post(`/pc/orders/${id}/pay`),
    cancelOrder: (id: number | string) => http.post(`/pc/orders/${id}/cancel`),
    refund: (id: number | string, reason: string) => http.post(`/pc/orders/${id}/refund`, { reason }),
    memberPlans: () => http.get('/pc/member/plans'),
    subscribe: (planId: number) => http.post('/pc/member/subscribe', { planId })
}

export const communityApi = {
    posts: (params?: Record<string, unknown>) => http.get('/pc/posts', { params }),
    topics: () => http.get('/pc/posts/topics'),
    post: (id: number | string) => http.get(`/pc/posts/${id}`),
    like: (id: number | string) => http.post(`/pc/posts/${id}/like`),
    comment: (id: number | string, content: string) => http.post(`/pc/posts/${id}/comments`, { content })
}

export const messageApi = {
    list: (type?: string) => http.get('/pc/messages', { params: { type } }),
    unread: () => http.get('/pc/messages/unread'),
    read: (id: number | string) => http.post(`/pc/messages/${id}/read`),
    readAll: () => http.post('/pc/messages/read-all')
}

export const profileApi = {
    get: () => http.get('/pc/profile'),
    update: (data: Record<string, unknown>) => http.put('/pc/profile', data)
}

export const workspaceApi = {
    rituals: () => http.get('/pc/workspace/rituals'),
    morningCheckin: (data: { energy: number; mood: number; note?: string }) =>
        http.post('/pc/workspace/morning-checkin', data),
    toggleRitual: (key: string) => http.post(`/pc/workspace/rituals/${key}/toggle`)
}

export const aiApi = {
    chat: (message: string, history: Array<{ role: string; content: string }>) =>
        http.post('/pc/ai/chat', { message, history }, { timeout: 60000 })
}

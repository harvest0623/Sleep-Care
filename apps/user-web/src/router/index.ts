import { createRouter, createWebHistory } from 'vue-router'
import { currentToken } from '../api/http'

const routes = [
    {
        path: '/login',
        name: 'login',
        component: () => import('../views/LoginView.vue'),
        meta: { public: true, title: '登录' }
    },
    {
        path: '/player/:id?',
        name: 'player',
        component: () => import('../views/PlayerView.vue'),
        meta: { title: '沉浸式播放器' }
    },
    {
        path: '/',
        component: () => import('../layouts/AppLayout.vue'),
        children: [
            { path: '', name: 'home', component: () => import('../views/HomeView.vue'), meta: { title: '首页工作台', group: '总览' } },
            { path: 'sleep/daily', name: 'daily', component: () => import('../views/DailyView.vue'), meta: { title: '睡眠日报', group: '睡眠' } },
            { path: 'sleep/trend', name: 'trend', component: () => import('../views/TrendView.vue'), meta: { title: '趋势分析', group: '睡眠' } },
            { path: 'sleep/calendar', name: 'calendar', component: () => import('../views/CalendarView.vue'), meta: { title: '睡眠日历', group: '睡眠' } },
            { path: 'assessments', name: 'assessments', component: () => import('../views/AssessmentsView.vue'), meta: { title: '睡眠测评', group: '睡眠' } },
            { path: 'assessments/answer/:id', name: 'assessmentAnswer', component: () => import('../views/AssessmentAnswerView.vue'), meta: { title: '测评答题', group: '睡眠' } },
            { path: 'assessments/result/:recordId', name: 'assessmentResult', component: () => import('../views/AssessmentResultView.vue'), meta: { title: '测评结果', group: '睡眠' } },
            { path: 'assessments/records', name: 'assessmentRecords', component: () => import('../views/AssessmentRecordsView.vue'), meta: { title: '历史测评记录', group: '睡眠' } },
            { path: 'sounds', name: 'sounds', component: () => import('../views/SoundsView.vue'), meta: { title: '声音库', group: '内容' } },
            { path: 'mixer', name: 'mixer', component: () => import('../views/MixerView.vue'), meta: { title: '声音混合器', group: '内容' } },
            { path: 'favorites', name: 'favorites', component: () => import('../views/FavoritesView.vue'), meta: { title: '我的收藏与播放列表', group: '内容' } },
            { path: 'plans', name: 'plans', component: () => import('../views/PlansView.vue'), meta: { title: '我的计划与打卡', group: '内容' } },
            { path: 'therapists', name: 'therapists', component: () => import('../views/TherapistsView.vue'), meta: { title: '找助眠师', group: '服务' } },
            { path: 'therapists/:id', name: 'therapistDetail', component: () => import('../views/TherapistDetailView.vue'), meta: { title: '助眠师详情与预约', group: '服务' } },
            { path: 'consult/:id', name: 'consult', component: () => import('../views/ConsultView.vue'), meta: { title: '咨询会话', group: '服务' } },
            { path: 'appointments', name: 'appointments', component: () => import('../views/AppointmentsView.vue'), meta: { title: '我的预约与改期', group: '服务' } },
            { path: 'shop', name: 'shop', component: () => import('../views/ShopView.vue'), meta: { title: '助眠商城', group: '服务' } },
            { path: 'products/:id', name: 'productDetail', component: () => import('../views/ProductDetailView.vue'), meta: { title: '商品详情', group: '服务' } },
            { path: 'cart', name: 'cart', component: () => import('../views/CartView.vue'), meta: { title: '购物车与结算', group: '服务' } },
            { path: 'checkout', name: 'checkout', component: () => import('../views/CheckoutView.vue'), meta: { title: '订单确认与支付', group: '服务' } },
            { path: 'orders', name: 'orders', component: () => import('../views/OrdersView.vue'), meta: { title: '我的订单与售后', group: '服务' } },
            { path: 'orders/:id', name: 'orderDetail', component: () => import('../views/OrderDetailView.vue'), meta: { title: '订单详情与物流', group: '服务' } },
            { path: 'member', name: 'member', component: () => import('../views/MemberView.vue'), meta: { title: '会员中心', group: '服务' } },
            { path: 'community', name: 'community', component: () => import('../views/CommunityView.vue'), meta: { title: '睡前社区', group: '服务' } },
            { path: 'posts/:id', name: 'postDetail', component: () => import('../views/PostDetailView.vue'), meta: { title: '动态详情', group: '服务' } },
            { path: 'messages', name: 'messages', component: () => import('../views/MessagesView.vue'), meta: { title: '消息中心', group: '服务' } },
            { path: 'help', name: 'help', component: () => import('../views/HelpView.vue'), meta: { title: '帮助中心与客服', group: '服务' } },
            { path: 'articles', name: 'articles', component: () => import('../views/ArticlesView.vue'), meta: { title: '睡眠知识', group: '内容' } },
            { path: 'articles/:id', name: 'articleDetail', component: () => import('../views/ArticleDetailView.vue'), meta: { title: '文章详情', group: '内容' } },
            { path: 'profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心与设置', group: '总览' } }
        ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior() {
        return { top: 0 }
    }
})

router.beforeEach((to) => {
    const logged = Boolean(currentToken())
    if (!to.meta.public && !logged) {
        return { path: '/login', query: { redirect: to.fullPath } }
    }
    if (to.path === '/login' && logged) {
        return { path: '/' }
    }
    document.title = to.meta.title ? `${to.meta.title} · 夜栖` : '夜栖 · 睡眠管理空间'
    return true
})

export default router

<template>
    <div class="shell">
        <aside class="sidebar">
            <div class="sidebar-top">
                <div class="brand">
                    <div class="brand-main">
                        <div class="brand-logo">
                            <AppIcon name="moon" :size="17" />
                        </div>
                        <span class="brand-name">夜栖</span>
                    </div>
                    <span class="brand-badge">Web</span>
                </div>
                <nav class="nav">
                    <template v-for="group in menus" :key="group.label">
                        <p class="nav-group">{{ group.label }}</p>
                        <button
                            v-for="item in group.items"
                            :key="item.path"
                            class="nav-item"
                            :class="{ active: isActive(item.path) }"
                            @click="router.push(item.path)"
                        >
                            <AppIcon :name="item.icon" :size="17" />
                            <span>{{ item.label }}</span>
                        </button>
                    </template>
                </nav>
            </div>
            <div class="member-card">
                <div class="member-head">
                    <AppIcon name="gift" :size="15" class="brand-text" />
                    <span>夜栖会员</span>
                </div>
                <p class="member-desc">全场 9 折 · 专属音频</p>
                <button class="member-btn" @click="router.push('/member')">立即开通</button>
            </div>
        </aside>

        <div class="main">
            <header class="topbar">
                <div class="topbar-left">
                    <div class="crumb">
                        <AppIcon name="home" :size="15" class="muted-2" />
                        <span class="crumb-sep">/</span>
                        <span v-if="group" class="crumb-group">{{ group }}</span>
                        <span v-if="group" class="crumb-sep">/</span>
                        <span class="crumb-current">{{ title }}</span>
                    </div>
                    <button class="search-box" @click="openSearch">
                        <span class="row gap-8">
                            <AppIcon name="search" :size="15" class="muted" />
                            <span class="search-placeholder">搜索音频、文章、助眠师</span>
                        </span>
                        <span class="kbd">⌘K</span>
                    </button>
                </div>
                <div class="topbar-right">
                    <button class="help-link" @click="router.push('/help')">
                        <AppIcon name="help" :size="17" />
                        <span>帮助</span>
                    </button>
                    <button
                        class="theme-toggle"
                        :title="theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'"
                        @click="toggleTheme"
                    >
                        <AppIcon :name="theme === 'dark' ? 'sun' : 'moon'" :size="16" />
                    </button>
                    <button class="bell" @click="router.push('/messages')">
                        <AppIcon name="bell" :size="16" />
                        <span v-if="unread > 0" class="bell-dot">{{ unread > 9 ? '9+' : unread }}</span>
                    </button>
                    <div class="user-area" @click.stop="menuOpen = !menuOpen">
                        <span class="avatar user-avatar">{{ initial }}</span>
                        <span class="user-name">{{ nickname }}</span>
                        <AppIcon name="down" :size="14" class="muted" />
                        <transition name="fade">
                            <div v-if="menuOpen" class="user-menu" @click.stop>
                                <button class="menu-item" @click="go('/profile')">
                                    <AppIcon name="user" :size="16" />个人中心
                                </button>
                                <button class="menu-item" @click="go('/orders')">
                                    <AppIcon name="package" :size="16" />我的订单
                                </button>
                                <button class="menu-item" @click="go('/appointments')">
                                    <AppIcon name="calendar" :size="16" />我的预约
                                </button>
                                <button class="menu-item" @click="go('/member')">
                                    <AppIcon name="gift" :size="16" />会员中心
                                </button>
                                <button class="menu-item" @click="go('/favorites')">
                                    <AppIcon name="heart" :size="16" />我的收藏
                                </button>
                                <div class="menu-divider" />
                                <button class="menu-item danger" @click="logout">
                                    <AppIcon name="logout" :size="16" />退出登录
                                </button>
                            </div>
                        </transition>
                    </div>
                </div>
            </header>

            <main class="content">
                <router-view v-slot="{ Component }">
                    <transition name="fade" mode="out-in">
                        <component :is="Component" :key="$route.fullPath" />
                    </transition>
                </router-view>
            </main>
        </div>

        <transition name="fade">
            <div v-if="searchOpen" class="search-overlay" @click.self="searchOpen = false">
                <div class="search-panel">
                    <div class="search-input-row">
                        <AppIcon name="search" :size="18" class="muted" />
                        <input
                            ref="searchInput"
                            v-model="keyword"
                            class="search-input"
                            placeholder="搜索音频、文章、助眠师"
                            @keyup.enter="doSearch"
                        />
                        <button class="kbd" @click="searchOpen = false">ESC</button>
                    </div>
                    <div class="search-results">
                        <p v-if="!searched" class="search-hint">输入关键词后回车搜索</p>
                        <p v-else-if="results.length === 0" class="search-hint">没有找到相关内容，换个关键词试试</p>
                        <button
                            v-for="item in results"
                            :key="`${item.resultType}-${item.id}`"
                            class="search-result"
                            @click="openResult(item)"
                        >
                            <span class="result-cover" :style="{ background: item.coverColor }">
                                <AppIcon :name="item.resultType === 'sound' ? 'wave' : 'book'" :size="16" />
                            </span>
                            <span class="result-main">
                                <span class="result-title">{{ item.title }}</span>
                                <span class="result-sub">
                                    {{ item.resultType === 'sound' ? `声音 · ${item.durationLabel}` : `文章 · ${item.readMinutes} 分钟阅读` }}
                                </span>
                            </span>
                            <AppIcon name="right" :size="16" class="muted-2" />
                        </button>
                    </div>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi, messageApi } from '../api'
import { readUser } from '../api/http'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const menus = [
    { label: '总览', items: [{ label: '首页工作台', icon: 'home', path: '/' }] },
    {
        label: '睡眠',
        items: [
            { label: '睡眠日报', icon: 'moon', path: '/sleep/daily' },
            { label: '趋势分析', icon: 'chart', path: '/sleep/trend' },
            { label: '睡眠日历', icon: 'calendar', path: '/sleep/calendar' },
            { label: '睡眠测评', icon: 'clipboard', path: '/assessments' }
        ]
    },
    {
        label: '内容',
        items: [
            { label: '声音库', icon: 'headphone', path: '/sounds' },
            { label: '我的收藏', icon: 'heart', path: '/favorites' },
            { label: '助眠计划', icon: 'target', path: '/plans' }
        ]
    },
    {
        label: '服务',
        items: [
            { label: '找助眠师', icon: 'user', path: '/therapists' },
            { label: '助眠商城', icon: 'cart', path: '/shop' },
            { label: '睡前社区', icon: 'community', path: '/community' }
        ]
    }
]

const title = computed(() => (route.meta.title as string) || '首页工作台')
const group = computed(() => (route.meta.group as string) || '总览')
const unread = ref(0)
const menuOpen = ref(false)
const searchOpen = ref(false)
const searchInput = ref<HTMLInputElement>()
const keyword = ref('')
const results = ref<any[]>([])
const searched = ref(false)
const theme = ref<'light' | 'dark'>(
    document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light'
)

function toggleTheme() {
    theme.value = theme.value === 'dark' ? 'light' : 'dark'
    document.documentElement.setAttribute('data-theme', theme.value)
    try {
        localStorage.setItem('sleep.theme', theme.value)
    } catch (error) {
        // 忽略隐私模式下的存储异常
    }
}

const nickname = computed(() => store.user?.nickname || readUser()?.nickname || '小夜猫')
const initial = computed(() => nickname.value.slice(-2, -1) || nickname.value.slice(0, 1))

function isActive(path: string) {
    if (path === '/') {
        return route.path === '/'
    }
    return route.path === path || route.path.startsWith(`${path}/`)
}

function go(path: string) {
    menuOpen.value = false
    router.push(path)
}

function logout() {
    store.logout()
    router.push('/login')
}

async function openSearch() {
    searchOpen.value = true
    await nextTick()
    searchInput.value?.focus()
}

async function doSearch() {
    if (!keyword.value.trim()) {
        return
    }
    try {
        results.value = await contentApi.search(keyword.value.trim())
        searched.value = true
    } catch (error) {
        results.value = []
    }
}

function openResult(item: any) {
    searchOpen.value = false
    keyword.value = ''
    results.value = []
    searched.value = false
    router.push(item.resultType === 'sound' ? `/player/${item.id}` : `/articles/${item.id}`)
}

function onKeydown(event: KeyboardEvent) {
    if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        openSearch()
    }
    if (event.key === 'Escape') {
        searchOpen.value = false
        menuOpen.value = false
    }
}

function closeMenu() {
    menuOpen.value = false
}

onMounted(async () => {
    window.addEventListener('keydown', onKeydown)
    document.addEventListener('click', closeMenu)
    try {
        const data: any = await messageApi.unread()
        unread.value = data?.unread || 0
    } catch (error) {
        unread.value = 0
    }
})

onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKeydown)
    document.removeEventListener('click', closeMenu)
})
</script>

<style scoped>
.shell {
    display: flex;
    height: 100vh;
    background: var(--bg);
}

.sidebar {
    width: var(--sidebar-width);
    flex-shrink: 0;
    background: var(--card);
    border-right: 1px solid var(--line);
    padding: 20px 12px 24px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    overflow-y: auto;
    transition: background 0.25s ease, border-color 0.25s ease;
}

.brand {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 0 8px 24px;
}

.brand-main {
    display: flex;
    align-items: center;
    gap: 10px;
}

.brand-logo {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    background: var(--brand);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
}

.brand-name {
    font-size: 15px;
    font-weight: 600;
}

.brand-badge {
    height: 20px;
    padding: 0 6px;
    display: inline-flex;
    align-items: center;
    border-radius: 5px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
}

.nav-group {
    padding: 20px 8px 6px;
    color: var(--muted-2);
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.1em;
}

.nav-item {
    width: 100%;
    height: 36px;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 10px;
    border-radius: 9px;
    color: var(--ink-2);
    font-size: 13px;
    transition: background 0.15s, color 0.15s;
}

.nav-item + .nav-item {
    margin-top: 2px;
}

.nav-item:hover {
    background: var(--fill-2);
}

.nav-item.active {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.member-card {
    margin-top: 28px;
    padding: 13px;
    border-radius: 14px;
    background: var(--fill-2);
    border: 1px solid var(--line);
}

.member-head {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    font-weight: 600;
}

.member-desc {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.member-btn {
    margin-top: 10px;
    width: 100%;
    height: 28px;
    border-radius: 8px;
    background: var(--brand);
    color: #fff;
    font-size: 11px;
    font-weight: 600;
}

.main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
}

.topbar {
    height: var(--topbar-height);
    flex-shrink: 0;
    background: var(--card);
    border-bottom: 1px solid var(--line);
    padding: 0 32px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    transition: background 0.25s ease, border-color 0.25s ease;
}

.topbar-left {
    display: flex;
    align-items: center;
    gap: 24px;
}

.crumb {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    white-space: nowrap;
}

.crumb-sep {
    color: var(--muted-2);
}

.crumb-group {
    color: var(--muted);
}

.crumb-current {
    color: var(--ink);
}

.search-box {
    width: 320px;
    height: 36px;
    border-radius: 10px;
    background: var(--bg);
    padding: 0 12px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
}

.search-placeholder {
    color: var(--muted-2);
    font-size: 13px;
}

.kbd {
    height: 20px;
    padding: 0 7px;
    display: inline-flex;
    align-items: center;
    border-radius: 5px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--muted-2);
    font-size: 10px;
}

.topbar-right {
    display: flex;
    align-items: center;
    gap: 16px;
}

.help-link {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 13px;
    white-space: nowrap;
    flex-shrink: 0;
}

.help-link:hover {
    color: var(--ink);
}

.theme-toggle {
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: var(--bg);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--ink);
    transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.theme-toggle:hover {
    background: var(--brand-soft);
    color: var(--brand);
    transform: rotate(-12deg);
}

.bell {
    position: relative;
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: var(--bg);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--ink);
}

.bell-dot {
    position: absolute;
    top: -3px;
    right: -4px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    border-radius: 999px;
    background: var(--danger);
    color: #fff;
    font-size: 9px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid var(--card);
}

.user-area {
    position: relative;
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    padding: 4px 0;
}

.user-avatar {
    width: 32px;
    height: 32px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 11px;
}

.user-name {
    font-size: 13px;
    white-space: nowrap;
    flex-shrink: 0;
}

.user-menu {
    position: absolute;
    top: 46px;
    right: 0;
    width: 176px;
    padding: 6px;
    background: var(--card);
    border: 1px solid var(--line);
    border-radius: 12px;
    box-shadow: var(--shadow-float);
    z-index: 30;
}

.menu-item {
    width: 100%;
    height: 36px;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 10px;
    border-radius: 8px;
    color: var(--ink-2);
    font-size: 13px;
}

.menu-item:hover {
    background: var(--fill-2);
}

.menu-item.danger {
    color: var(--danger);
}

.menu-divider {
    height: 1px;
    margin: 4px 6px;
    background: var(--line);
}

.content {
    flex: 1;
    overflow-y: auto;
}

@media (max-width: 1100px) {
    .search-box {
        display: none;
    }
}

@media (max-width: 900px) {
    .help-link {
        display: none;
    }

    .topbar {
        padding: 0 20px;
        gap: 12px;
    }

    .topbar-left {
        gap: 12px;
    }
}

.search-overlay {
    position: fixed;
    inset: 0;
    z-index: 100;
    background: rgba(11, 11, 16, 0.32);
    display: flex;
    justify-content: center;
    padding-top: 110px;
}

.search-panel {
    width: 640px;
    max-height: 540px;
    background: var(--card);
    border-radius: 18px;
    box-shadow: var(--shadow-float);
    overflow: hidden;
    display: flex;
    flex-direction: column;
}

.search-input-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px 20px;
    border-bottom: 1px solid var(--line);
}

.search-input {
    flex: 1;
    border: none;
    outline: none;
    font-size: 15px;
    background: transparent;
}

.search-results {
    padding: 8px;
    overflow-y: auto;
}

.search-hint {
    padding: 28px;
    text-align: center;
    color: var(--muted);
    font-size: 13px;
}

.search-result {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 12px;
    border-radius: 10px;
    text-align: left;
}

.search-result:hover {
    background: var(--fill-2);
}

.result-cover {
    width: 38px;
    height: 38px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.result-main {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.result-title {
    font-size: 13px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.result-sub {
    font-size: 11px;
    color: var(--muted);
}
</style>

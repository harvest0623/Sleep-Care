<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">消息中心</h1>
                <div class="page-sub">
                    <span v-if="unread > 0">{{ unread }} 条未读</span>
                    <span v-else>全部消息已读</span>
                    <span class="dot-sep" />
                    <span>按类型聚合系统通知、服务提醒与互动消息</span>
                </div>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" :disabled="unread === 0 || readingAll" @click="readAll">
                    <AppIcon name="checkCircle" :size="15" />{{ readingAll ? '处理中…' : '全部标为已读' }}
                </button>
            </div>
        </div>

        <div class="message-grid">
            <aside class="card type-card">
                <button
                    v-for="type in types"
                    :key="type.value"
                    class="type-item"
                    :class="{ active: filterType === type.value }"
                    @click="selectType(type.value)"
                >
                    <span class="type-left">
                        <AppIcon :name="type.icon" :size="16" />
                        <span>{{ type.label }}</span>
                    </span>
                    <span v-if="typeUnread(type.value) > 0" class="type-count">{{ typeUnread(type.value) }}</span>
                </button>

                <div class="type-divider" />
                <div class="type-note">
                    <span class="online-dot" />
                    <span>免打扰时段 23:00 - 07:00，期间仅保留服务与预约类通知。</span>
                </div>
            </aside>

            <section class="card list-card">
                <div class="list-toolbar">
                    <div class="row gap-8">
                        <button class="filter-chip" :class="{ active: !onlyUnread }" @click="onlyUnread = false">全部</button>
                        <button class="filter-chip" :class="{ active: onlyUnread }" @click="onlyUnread = true">仅看未读</button>
                    </div>
                    <span class="muted" style="font-size: 12px">{{ displayed.length }} 条消息</span>
                </div>

                <div v-if="loading" class="msg-list">
                    <div v-for="index in 4" :key="index" class="skeleton-row">
                        <div class="skeleton" style="width: 40px; height: 40px; border-radius: 12px" />
                        <div class="stack gap-8" style="flex: 1">
                            <div class="skeleton" style="width: 40%; height: 12px" />
                            <div class="skeleton" style="width: 75%; height: 10px" />
                        </div>
                    </div>
                </div>

                <div v-else-if="displayed.length === 0" class="empty">
                    <AppIcon name="bell" :size="28" class="muted-2" />
                    <span>{{ onlyUnread ? '太棒了，没有未读消息' : '当前分类下暂无消息' }}</span>
                </div>

                <div v-else class="msg-list">
                    <div
                        v-for="message in displayed"
                        :key="message.id"
                        class="msg-row"
                        :class="{ unread: !message.readFlag }"
                        role="button"
                        tabindex="0"
                        @click="openMessage(message)"
                    >
                        <span class="msg-icon" :class="{ dim: message.readFlag }">
                            <AppIcon :name="iconOf(message)" :size="18" />
                        </span>
                        <span class="msg-body">
                            <span class="msg-head">
                                <span class="msg-title-wrap">
                                    <strong class="msg-title">{{ message.title }}</strong>
                                    <i v-if="!message.readFlag" class="unread-dot" />
                                </span>
                                <span class="msg-time">{{ formatRelative(message.createdAt) }}</span>
                            </span>
                            <span class="msg-content">{{ message.content }}</span>
                            <span class="msg-foot">
                                <span class="type-tag">{{ message.msgType }}通知</span>
                                <button v-if="!message.readFlag" class="mini-btn" @click.stop="markRead(message)">
                                    标为已读
                                </button>
                                <span class="view-link">查看详情<AppIcon name="right" :size="13" /></span>
                            </span>
                        </span>
                    </div>
                </div>
            </section>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { messageApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const types = [
    { label: '全部消息', value: '', icon: 'message' },
    { label: '系统通知', value: '系统', icon: 'bell' },
    { label: '服务通知', value: '服务', icon: 'headset' },
    { label: '互动消息', value: '互动', icon: 'heart' }
]

const filterType = ref('')
const onlyUnread = ref(false)
const list = ref<any[]>([])
const allMessages = ref<any[]>([])
const unread = ref(0)
const loading = ref(true)
const readingAll = ref(false)

const displayed = computed(() => (onlyUnread.value ? list.value.filter((item) => !item.readFlag) : list.value))

function typeUnread(type: string) {
    return allMessages.value.filter((item) => !item.readFlag && (!type || item.msgType === type)).length
}

function iconOf(message: any) {
    if (message.msgType === '系统') return 'bell'
    if (message.msgType === '服务') return 'headset'
    return 'heart'
}

function formatRelative(value: string) {
    if (!value) return ''
    const time = new Date(value).getTime()
    if (Number.isNaN(time)) return value
    const diff = Date.now() - time
    const minutes = Math.floor(diff / 60000)
    if (minutes < 1) return '刚刚'
    if (minutes < 60) return `${minutes} 分钟前`
    const hours = Math.floor(minutes / 60)
    if (hours < 24) return `${hours} 小时前`
    const days = Math.floor(hours / 24)
    if (days < 7) return `${days} 天前`
    const date = new Date(time)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

function routeOf(message: any) {
    const bizId = message.bizId
    switch (message.bizType) {
        case 'appointment':
            return '/appointments'
        case 'post':
            return bizId ? `/posts/${bizId}` : ''
        case 'order':
            return bizId ? `/orders/${bizId}` : ''
        case 'assessment':
            return '/assessments/records'
        case 'plan':
            return '/plans'
        case 'report':
            return '/sleep/trend'
        case 'member':
            return '/member'
        default:
            return ''
    }
}

function syncReadFlag(id: number) {
    list.value.forEach((item) => {
        if (item.id === id) item.readFlag = 1
    })
    allMessages.value.forEach((item) => {
        if (item.id === id) item.readFlag = 1
    })
}

async function markRead(message: any, silent = false) {
    if (message.readFlag) return
    try {
        await messageApi.read(message.id)
        syncReadFlag(message.id)
        message.readFlag = 1
        unread.value = Math.max(0, unread.value - 1)
        if (!silent) toast.success('已标记为已读')
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function openMessage(message: any) {
    if (!message.readFlag) {
        await markRead(message, true)
    }
    const path = routeOf(message)
    if (path) {
        router.push(path)
    } else {
        toast('该消息没有可跳转的关联页面，已为你标记为已读')
    }
}

async function readAll() {
    if (unread.value === 0 || readingAll.value) return
    readingAll.value = true
    try {
        await messageApi.readAll()
        list.value.forEach((item) => { item.readFlag = 1 })
        allMessages.value.forEach((item) => { item.readFlag = 1 })
        unread.value = 0
        toast.success('全部消息已标记为已读')
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        readingAll.value = false
    }
}

function selectType(value: string) {
    if (filterType.value === value) return
    filterType.value = value
    onlyUnread.value = false
    fetchList(value)
}

async function fetchList(type: string) {
    loading.value = true
    try {
        const data: any = await messageApi.list(type || undefined)
        list.value = Array.isArray(data?.list) ? data.list : []
        unread.value = typeof data?.unread === 'number' ? data.unread : list.value.filter((item) => !item.readFlag).length
        if (!type) {
            allMessages.value = list.value.map((item: any) => ({ ...item }))
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(() => fetchList(''))
</script>

<style scoped>
.page-head {
    align-items: center;
}

.message-grid {
    display: grid;
    grid-template-columns: 260px minmax(0, 1fr);
    gap: 20px;
    align-items: start;
}

.type-card {
    padding: 16px 12px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.type-item {
    width: 100%;
    height: 40px;
    padding: 0 12px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    color: var(--ink-2);
    font-size: 13px;
    transition: background 0.15s, color 0.15s;
}

.type-item:hover {
    background: var(--fill-2);
}

.type-item.active {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.type-left {
    display: flex;
    align-items: center;
    gap: 10px;
}

.type-count {
    min-width: 20px;
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--danger);
    color: #fff;
    font-size: 10px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
}

.type-item.active .type-count {
    background: var(--brand);
}

.type-divider {
    height: 1px;
    margin: 8px 0;
    background: var(--line-2);
}

.type-note {
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    color: var(--muted);
    font-size: 11px;
    line-height: 1.7;
    display: flex;
    gap: 8px;
}

.online-dot {
    width: 6px;
    height: 6px;
    margin-top: 5px;
    border-radius: 999px;
    background: var(--success);
    flex-shrink: 0;
}

.list-card {
    padding: 17px 21px;
    border-radius: 18px;
}

.list-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 14px;
}

.filter-chip {
    height: 32px;
    padding: 0 14px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.filter-chip.active {
    background: var(--ink);
    border-color: var(--ink);
    color: #fff;
    font-weight: 600;
}

.msg-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.skeleton-row {
    display: flex;
    gap: 12px;
    padding: 12px;
}

.stack {
    display: flex;
    flex-direction: column;
}

.msg-row {
    width: 100%;
    display: flex;
    gap: 12px;
    padding: 16px 12px;
    border-radius: 12px;
    text-align: left;
    cursor: pointer;
    transition: background 0.15s;
}

.msg-row:focus-visible {
    outline: 2px solid var(--brand);
    outline-offset: -2px;
}

.msg-row:hover {
    background: var(--fill-2);
}

.msg-row.unread {
    background: var(--fill-2);
}

.msg-icon {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.msg-icon.dim {
    background: var(--fill);
    color: var(--muted);
}

.msg-body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
}

.msg-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
}

.msg-title-wrap {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
}

.msg-title {
    font-size: 13px;
    font-weight: 600;
    color: var(--ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.unread-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: var(--danger);
    flex-shrink: 0;
}

.msg-time {
    color: var(--muted-2);
    font-size: 11px;
    flex-shrink: 0;
}

.msg-content {
    margin-top: 4px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.65;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.msg-foot {
    margin-top: 10px;
    display: flex;
    align-items: center;
    gap: 10px;
}

.type-tag {
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.mini-btn {
    height: 26px;
    padding: 0 12px;
    border-radius: 8px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink);
    font-size: 11px;
}

.mini-btn:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.view-link {
    margin-left: auto;
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: var(--brand);
    font-size: 11px;
}

@media (max-width: 1280px) {
    .message-grid {
        grid-template-columns: 220px minmax(0, 1fr);
    }
}
</style>

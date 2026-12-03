<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">我的收藏</h1>
                <div class="page-sub">
                    <span>{{ favorites.length }} 个收藏</span>
                    <span class="dot-sep" />
                    <span>声音、文章与社区动态都在这里</span>
                </div>
            </div>
            <div class="row gap-12">
                <button v-if="!manageMode" class="btn btn-ghost" @click="enterManage">
                    <AppIcon name="checkCircle" :size="15" />批量管理
                </button>
                <button v-else class="btn btn-ghost" @click="exitManage">
                    <AppIcon name="check" :size="15" />完成
                </button>
            </div>
        </div>

        <div class="fav-tabs">
            <div class="row gap-24">
                <button
                    v-for="tab in tabs"
                    :key="tab.value"
                    class="tab-item"
                    :class="{ active: activeTab === tab.value }"
                    @click="selectTab(tab.value)"
                >
                    <span>{{ tab.label }}</span>
                    <span class="tab-count">{{ tabCount(tab.value) }}</span>
                </button>
            </div>
            <span v-if="manageMode" class="manage-tip">
                <AppIcon name="edit" :size="13" />已选择 {{ selected.size }} 项
            </span>
        </div>

        <div class="fav-grid">
            <section class="card list-card">
                <div class="list-head">
                    <span v-if="manageMode" class="col-check">
                        <button class="checkbox" :class="{ checked: allSelected }" @click="toggleAll">
                            <AppIcon v-if="allSelected" name="check" :size="12" />
                        </button>
                    </span>
                    <span class="col-main">名称</span>
                    <span class="col-type">类型</span>
                    <span class="col-time">收藏时间</span>
                    <span class="col-actions">操作</span>
                </div>

                <div v-if="loading" class="fav-list">
                    <div v-for="index in 4" :key="index" class="skeleton-row">
                        <div class="skeleton" style="width: 40px; height: 40px; border-radius: 8px" />
                        <div class="stack gap-6" style="flex: 1">
                            <div class="skeleton" style="width: 35%; height: 12px" />
                            <div class="skeleton" style="width: 60%; height: 10px" />
                        </div>
                    </div>
                </div>

                <div v-else-if="filtered.length === 0" class="empty">
                    <AppIcon name="heart" :size="28" class="muted-2" />
                    <span>{{ emptyText }}</span>
                    <button v-if="!activeTab" class="btn btn-soft" @click="router.push('/sounds')">去声音库逛逛</button>
                </div>

                <div v-else class="fav-list">
                    <div
                        v-for="(item, index) in filtered"
                        :key="item.favoriteId"
                        class="fav-row"
                        :class="{ selected: selected.has(item.favoriteId) }"
                        @click="openItem(item)"
                    >
                        <span v-if="manageMode" class="col-check" @click.stop="toggleSelect(item)">
                            <button class="checkbox" :class="{ checked: selected.has(item.favoriteId) }">
                                <AppIcon v-if="selected.has(item.favoriteId)" name="check" :size="12" />
                            </button>
                        </span>
                        <span v-else class="col-index">{{ index + 1 }}</span>
                        <span class="col-main">
                            <span class="item-cover" :style="{ background: coverOf(item) }">
                                <AppIcon :name="iconOf(item.type)" :size="16" />
                            </span>
                            <span class="item-info">
                                <strong>{{ item.title }}</strong>
                                <span>{{ item.subtitle }}</span>
                            </span>
                        </span>
                        <span class="col-type">{{ typeLabel(item.type) }}</span>
                        <span class="col-time">{{ formatDate(item.createdAt) }}</span>
                        <span class="col-actions" @click.stop>
                            <button class="icon-btn" :title="playLabel(item)" @click="openItem(item)">
                                <AppIcon name="play" :size="16" />
                            </button>
                            <button class="icon-btn" @click="removeOne(item)">
                                <AppIcon name="trash" :size="16" />
                            </button>
                        </span>
                    </div>
                </div>

                <div v-if="manageMode && selected.size > 0" class="manage-bar">
                    <span class="manage-count"><AppIcon name="edit" :size="14" />已选择 {{ selected.size }} 项</span>
                    <div class="row gap-10">
                        <button class="btn btn-ghost" style="height: 34px; font-size: 12px" @click="selected.clear()">
                            取消选择
                        </button>
                        <button class="btn btn-danger" style="height: 34px; font-size: 12px" :disabled="removing" @click="removeSelected">
                            <AppIcon name="trash" :size="14" />{{ removing ? '移出中…' : `移出收藏（${selected.size}）` }}
                        </button>
                    </div>
                </div>
            </section>

            <aside class="right-col">
                <section class="card side-card">
                    <div class="between">
                        <strong class="side-title">最近播放</strong>
                        <button class="link" @click="router.push('/sounds')">去声音库<AppIcon name="right" :size="13" /></button>
                    </div>
                    <div v-if="playHistory.length === 0" class="side-empty">最近没有播放记录</div>
                    <button
                        v-for="sound in playHistory.slice(0, 6)"
                        :key="sound.id"
                        class="history-row"
                        @click="router.push(`/player/${sound.id}?play=1`)"
                    >
                        <span class="history-cover" :style="{ background: sound.coverColor }">
                            <AppIcon name="wave" :size="14" />
                        </span>
                        <span class="history-info">
                            <strong>{{ sound.title }}</strong>
                            <span>{{ sound.category }} · {{ sound.durationLabel }}</span>
                        </span>
                        <AppIcon name="play" :size="14" class="play-mark" />
                    </button>
                </section>

                <section class="card side-card">
                    <strong class="side-title">收听小记</strong>
                    <p class="side-desc">
                        <AppIcon name="clock" :size="13" class="muted" />
                        最近播放保留最近 50 条记录，声音支持一键跳转播放器继续收听。
                    </p>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const tabs = [
    { label: '全部', value: '' },
    { label: '声音', value: 'sound' },
    { label: '文章', value: 'article' },
    { label: '动态', value: 'post' }
]

const favorites = ref<any[]>([])
const allFavorites = ref<any[]>([])
const playHistory = ref<any[]>([])
const activeTab = ref('')
const loading = ref(true)
const manageMode = ref(false)
const selected = ref<Set<number>>(new Set())
const removing = ref(false)

const filtered = computed(() => (activeTab.value ? favorites.value.filter((item) => item.type === activeTab.value) : favorites.value))

const allSelected = computed(() => filtered.value.length > 0 && filtered.value.every((item) => selected.value.has(item.favoriteId)))

const emptyText = computed(() => {
    if (activeTab.value === 'sound') return '还没有收藏声音，去声音库逛逛吧'
    if (activeTab.value === 'article') return '还没有收藏文章，去睡眠知识逛逛吧'
    if (activeTab.value === 'post') return '还没有收藏动态，去睡前社区逛逛吧'
    return '还没有收藏内容'
})

function tabCount(value: string) {
    if (!value) return allFavorites.value.length
    return allFavorites.value.filter((item) => item.type === value).length
}

function iconOf(type: string) {
    if (type === 'sound') return 'wave'
    if (type === 'article') return 'book'
    return 'community'
}

function coverOf(item: any) {
    if (item.coverColor) return item.coverColor
    const gradients = ['linear-gradient(135deg,#3C3A8F,#7A78E8)', 'linear-gradient(135deg,#123A4D,#3C8FA8)', 'linear-gradient(135deg,#7A4B2A,#C98B5E)']
    return gradients[(item.favoriteId || 0) % gradients.length]
}

function typeLabel(type: string) {
    if (type === 'sound') return '声音'
    if (type === 'article') return '文章'
    if (type === 'post') return '动态'
    return '其他'
}

function playLabel(item: any) {
    if (item.type === 'sound') return '播放'
    if (item.type === 'article') return '阅读'
    return '查看'
}

function formatDate(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    const now = Date.now()
    const diff = now - date.getTime()
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
    if (diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

function routeOf(item: any) {
    if (item.type === 'sound') return `/player/${item.targetId}?play=1`
    if (item.type === 'article') return `/articles/${item.targetId}`
    if (item.type === 'post') return `/posts/${item.targetId}`
    return ''
}

function openItem(item: any) {
    if (manageMode.value) {
        toggleSelect(item)
        return
    }
    const path = routeOf(item)
    if (path) {
        router.push(path)
    } else {
        toast('该收藏暂无可跳转的详情页')
    }
}

function enterManage() {
    manageMode.value = true
    selected.value = new Set()
}

function exitManage() {
    manageMode.value = false
    selected.value = new Set()
}

function toggleSelect(item: any) {
    if (selected.value.has(item.favoriteId)) {
        selected.value.delete(item.favoriteId)
    } else {
        selected.value.add(item.favoriteId)
    }
}

function toggleAll() {
    if (allSelected.value) {
        filtered.value.forEach((item) => selected.value.delete(item.favoriteId))
    } else {
        filtered.value.forEach((item) => selected.value.add(item.favoriteId))
    }
}

async function removeOne(item: any) {
    try {
        await contentApi.toggleFavorite(item.type, Number(item.targetId))
        toast.success('已移出收藏')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function removeSelected() {
    if (selected.value.size === 0) return
    removing.value = true
    try {
        const targets = filtered.value.filter((item) => selected.value.has(item.favoriteId))
        for (const item of targets) {
            await contentApi.toggleFavorite(item.type, Number(item.targetId))
        }
        toast.success(`已移出 ${targets.length} 项收藏`)
        selected.value = new Set()
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        removing.value = false
    }
}

function selectTab(value: string) {
    if (activeTab.value === value) return
    activeTab.value = value
    selected.value = new Set()
    load(value)
}

async function load(type = activeTab.value) {
    loading.value = true
    try {
        const [list, history, all] = await Promise.all([
            contentApi.favorites(type || undefined),
            contentApi.playHistory().catch(() => []),
            contentApi.favorites().catch(() => allFavorites.value)
        ])
        favorites.value = Array.isArray(list) ? list : []
        playHistory.value = Array.isArray(history) ? history : []
        allFavorites.value = Array.isArray(all) ? all : allFavorites.value
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(() => load(''))
</script>

<style scoped>
.page-head {
    align-items: center;
}

.fav-tabs {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding-bottom: 14px;
    border-bottom: 1px solid var(--line);
    margin-bottom: 20px;
}

.tab-item {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 0 2px 12px;
    font-size: 14px;
    color: var(--muted);
    border-bottom: 2px solid transparent;
}

.tab-item.active {
    color: var(--ink);
    font-weight: 600;
    border-bottom-color: var(--ink);
}

.tab-count {
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.tab-item.active .tab-count {
    background: var(--fill);
    color: var(--muted);
}

.manage-tip {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 12px;
}

.fav-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 320px;
    gap: 20px;
    align-items: start;
}

.list-card {
    padding: 17px 21px;
    border-radius: 18px;
}

.list-head,
.fav-row {
    display: flex;
    align-items: center;
    padding: 0 12px;
}

.list-head {
    height: 36px;
    border-radius: 8px;
    background: var(--fill-2);
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.col-check {
    width: 40px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
}

.col-index {
    width: 24px;
    color: var(--muted-2);
    font-size: 11px;
    flex-shrink: 0;
}

.col-main {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 12px;
}

.col-type {
    width: 100px;
    flex-shrink: 0;
    color: var(--ink-2);
    font-size: 12px;
}

.col-time {
    width: 130px;
    flex-shrink: 0;
    color: var(--muted);
    font-size: 12px;
}

.col-actions {
    width: 96px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 12px;
    justify-content: flex-end;
}

.fav-list {
    display: flex;
    flex-direction: column;
}

.skeleton-row {
    display: flex;
    gap: 12px;
    padding: 14px 12px;
    border-bottom: 1px solid var(--line-2);
}

.stack {
    display: flex;
    flex-direction: column;
}

.fav-row {
    width: 100%;
    min-height: 62px;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
    cursor: pointer;
    transition: background 0.15s;
}

.fav-row:last-child {
    border-bottom: none;
}

.fav-row:hover {
    background: var(--fill-2);
}

.fav-row.selected {
    background: var(--brand-soft-2);
}

.checkbox {
    width: 16px;
    height: 16px;
    border-radius: 5px;
    border: 1px solid var(--muted-2);
    background: var(--card);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
}

.checkbox.checked {
    background: var(--brand);
    border-color: var(--brand);
}

.item-cover {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.item-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.item-info strong {
    font-size: 13px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.item-info span {
    color: var(--muted);
    font-size: 11px;
}

.icon-btn {
    color: var(--muted-2);
    display: flex;
    align-items: center;
}

.icon-btn:hover {
    color: var(--brand);
}

.manage-bar {
    margin-top: 14px;
    padding: 14px 18px;
    border-radius: 16px;
    background: var(--dark);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
}

.manage-count {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    color: #fff;
    font-size: 13px;
}

.right-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.side-card {
    padding: 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.side-title {
    font-size: 13px;
    font-weight: 600;
}

.side-empty {
    padding: 20px 0;
    color: var(--muted-2);
    font-size: 11px;
    text-align: center;
}

.history-row {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 0;
    text-align: left;
    border-top: 1px solid var(--line-2);
}

.history-row:first-of-type {
    margin-top: 8px;
}

.history-cover {
    width: 34px;
    height: 34px;
    border-radius: 7px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    flex-shrink: 0;
}

.history-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.history-info strong {
    font-size: 12px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.history-info span {
    color: var(--muted);
    font-size: 10px;
}

.play-mark {
    color: var(--brand);
    flex-shrink: 0;
}

.side-desc {
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.8;
    display: flex;
    gap: 6px;
}

@media (max-width: 1280px) {
    .fav-grid {
        grid-template-columns: minmax(0, 1fr) 280px;
    }

    .col-time {
        width: 100px;
    }
}
</style>

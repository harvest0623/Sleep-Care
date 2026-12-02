<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">声音库</h1>
                <p class="page-sub">共 {{ total }} 个音频 · 按场景与类型快速找到今晚的声音</p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="router.push('/mixer')">
                    <AppIcon name="settings" :size="15" />声音混合
                </button>
                <button class="btn btn-primary" @click="randomPlay">
                    <AppIcon name="play" :size="14" />随机播放
                </button>
            </div>
        </div>

        <div class="scene-grid">
            <button v-for="scene in scenes" :key="scene.name" class="card scene-card" @click="applyScene(scene)">
                <div class="scene-head">
                    <span class="scene-icon"><AppIcon :name="scene.icon" :size="16" /></span>
                    <AppIcon name="right" :size="17" class="muted-2" />
                </div>
                <strong>{{ scene.name }}</strong>
                <span class="scene-desc">{{ scene.desc }}</span>
            </button>
        </div>

        <div class="filter-row">
            <div class="filter-group">
                <button
                    v-for="category in categories"
                    :key="category"
                    class="filter-chip"
                    :class="{ active: activeCategory === category }"
                    @click="selectCategory(category)"
                >
                    {{ category === '全部' ? '全部类型' : category }}
                </button>
            </div>
            <div class="sort-wrap">
                <AppIcon name="filter" :size="13" class="muted" />
                <select v-model="sort" class="sort-select">
                    <option value="hot">按热度排序</option>
                    <option value="featured">按推荐排序</option>
                    <option value="long">按时长排序</option>
                </select>
                <AppIcon name="down" :size="13" class="muted" />
            </div>
        </div>

        <section class="card list-card">
            <div class="list-head">
                <span class="col-play">播放</span>
                <span class="col-name">音频名称</span>
                <span class="col-type">类型</span>
                <span class="col-duration">时长</span>
                <span class="col-count">播放量</span>
                <span class="col-tags">标签</span>
                <span class="col-actions">操作</span>
            </div>
            <div v-if="sounds.length === 0" class="empty">没有找到对应声音，换个类型试试</div>
            <button v-for="sound in sounds" :key="sound.id" class="list-row" @click="openSound(sound)">
                <span class="col-play">
                    <span class="play-btn"><AppIcon name="play" :size="14" /></span>
                </span>
                <span class="col-name">
                    <span class="cover" :style="{ background: sound.coverColor }">
                        <AppIcon name="wave" :size="17" />
                    </span>
                    <span class="name-text">
                        <strong>{{ sound.title }}</strong>
                        <span>夜栖声场工作室</span>
                    </span>
                </span>
                <span class="col-type">{{ sound.category }}</span>
                <span class="col-duration">{{ formatDuration(sound.durationSeconds) }}</span>
                <span class="col-count">{{ formatNumber(sound.playCount) }} 次</span>
                <span class="col-tags">
                    <i v-if="sound.featured" class="mini-tag">助眠推荐</i>
                    <i v-if="sound.tags" class="mini-tag gray">{{ sound.tags.split(',')[0] }}</i>
                </span>
                <span class="col-actions" @click.stop>
                    <button class="icon-btn" :class="{ liked: sound.favorited }" @click="toggleFavorite(sound)">
                        <AppIcon name="heart" :size="15" />
                    </button>
                    <button class="icon-btn" @click="addToList(sound)">
                        <AppIcon name="plus" :size="15" />
                    </button>
                    <button class="icon-btn" @click="download(sound)">
                        <AppIcon name="download" :size="15" />
                    </button>
                </span>
            </button>
        </section>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const sounds = ref<any[]>([])
const categories = ref<string[]>(['全部', '白噪音', '自然声', '冥想', '故事', '助眠音乐'])
const activeCategory = ref('全部')
const sort = ref('hot')

const scenes = [
    { name: '入睡', icon: 'moon', desc: '42 个音频 · 平均 35 分钟', category: '自然声' },
    { name: '深睡', icon: 'sparkle', desc: '28 个音频 · 平均 60 分钟', category: '白噪音' },
    { name: '午休', icon: 'sun', desc: '16 个音频 · 平均 20 分钟', category: '助眠音乐' },
    { name: '减压', icon: 'leaf', desc: '35 个音频 · 平均 25 分钟', category: '冥想' }
]

const total = computed(() => sounds.value.length)

function formatDuration(seconds: number) {
    const minutes = Math.floor(seconds / 60)
    return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
}

function formatNumber(value: number) {
    return (value || 0).toLocaleString('zh-CN')
}

async function load() {
    try {
        const params: Record<string, unknown> = {}
        if (activeCategory.value !== '全部') {
            params.category = activeCategory.value
        }
        if (sort.value === 'hot' || sort.value === 'featured') {
            params.sort = sort.value
        }
        const data: any[] = await contentApi.sounds(params)
        sounds.value = sort.value === 'long'
            ? [...data].sort((a, b) => b.durationSeconds - a.durationSeconds)
            : data
        const cats: string[] = await contentApi.soundCategories()
        const merged = new Set([...categories.value, ...cats])
        categories.value = ['全部', ...Array.from(merged).filter((item) => item !== '全部')]
    } catch (error: any) {
        toast.error(error.message)
    }
}

function selectCategory(category: string) {
    activeCategory.value = category
    load()
}

function applyScene(scene: any) {
    activeCategory.value = scene.category
    load()
}

function openSound(sound: any) {
    router.push(`/player/${sound.id}`)
}

function randomPlay() {
    if (sounds.value.length === 0) {
        toast.info('声音库暂时为空')
        return
    }
    const index = Math.floor(Math.random() * sounds.value.length)
    router.push(`/player/${sounds.value[index].id}`)
}

async function toggleFavorite(sound: any) {
    try {
        const data: any = await contentApi.toggleFavorite('sound', sound.id)
        sound.favorited = data.favorited
        toast.success(data.favorited ? '已加入收藏' : '已取消收藏')
    } catch (error: any) {
        toast.error(error.message)
    }
}

function addToList(sound: any) {
    toast.success(`已将「${sound.title}」加入播放列表`)
}

function download(sound: any) {
    toast.info(`「${sound.title}」已加入下载队列`)
}

onMounted(load)
</script>

<style scoped>
.scene-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 24px;
}

.scene-card {
    padding: 17px 21px;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    gap: 2px;
    text-align: left;
    transition: border-color 0.15s, transform 0.15s;
}

.scene-card:hover {
    border-color: var(--brand);
    transform: translateY(-1px);
}

.scene-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;
}

.scene-icon {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
}

.scene-card strong {
    font-size: 15px;
    font-weight: 600;
}

.scene-desc {
    color: var(--muted);
    font-size: 11px;
}

.filter-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
}

.filter-group {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
}

.filter-chip {
    height: 32px;
    padding: 0 16px;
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

.sort-wrap {
    height: 32px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 6px;
}

.sort-select {
    border: none;
    outline: none;
    background: transparent;
    font-size: 12px;
    color: var(--ink);
    appearance: none;
    cursor: pointer;
    padding-right: 2px;
}

.list-card {
    padding: 16px 20px;
    border-radius: 18px;
}

.list-head,
.list-row {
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

.list-row {
    width: 100%;
    height: 60px;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
}

.list-row:hover {
    background: var(--fill-2);
}

.col-play {
    width: 56px;
    display: flex;
    align-items: center;
}

.play-btn {
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: var(--brand);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
}

.list-row:hover .play-btn {
    background: var(--brand-dark);
}

.col-name {
    width: 300px;
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.cover {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.name-text {
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.name-text strong {
    font-size: 13px;
    font-weight: 600;
}

.name-text span {
    color: var(--muted);
    font-size: 11px;
}

.col-type {
    width: 120px;
    color: var(--ink-2);
    font-size: 12px;
}

.col-duration {
    width: 110px;
    color: var(--ink-2);
    font-size: 12px;
}

.col-count {
    width: 150px;
    color: var(--muted);
    font-size: 12px;
}

.col-tags {
    flex: 1;
    display: flex;
    gap: 8px;
    min-width: 0;
}

.mini-tag {
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-style: normal;
    display: inline-flex;
    align-items: center;
    white-space: nowrap;
}

.mini-tag.gray {
    background: var(--fill);
    color: var(--muted);
}

.col-actions {
    width: 110px;
    display: flex;
    align-items: center;
    gap: 10px;
}

.icon-btn {
    color: var(--muted-2);
    display: flex;
    align-items: center;
}

.icon-btn:hover,
.icon-btn.liked {
    color: var(--brand);
}
</style>

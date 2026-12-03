<template>
    <div class="page sounds-page" :class="{ 'has-dock': currentSound }">
        <section class="hero">
            <div class="hero-copy">
                <span class="hero-eyebrow"><AppIcon name="wave" :size="13" />NIGHT SOUND LIBRARY</span>
                <h1 class="hero-title">声音库</h1>
                <p class="hero-sub">
                    共 {{ total }} 段真实音频，全部支持循环播放
                    <span class="dot-sep" />
                    按场景与类型，找到今晚适合你的声音
                </p>
                <div class="hero-actions">
                    <button class="btn btn-primary" @click="randomPlay">
                        <AppIcon name="play" :size="14" />随机播放
                    </button>
                    <button class="btn hero-ghost" @click="router.push('/mixer')">
                        <AppIcon name="settings" :size="15" />声音混合
                    </button>
                </div>
            </div>
            <div class="hero-visual" aria-hidden="true">
                <span class="hero-moon"><AppIcon name="moon" :size="22" /></span>
                <div class="hero-wave">
                    <span
                        v-for="(height, index) in heroBars"
                        :key="index"
                        class="hero-bar"
                        :style="{ height: `${height}%`, animationDelay: `${(index % 9) * 0.13}s` }"
                    />
                </div>
                <span class="hero-caption">rain · waves · piano · fire</span>
            </div>
        </section>

        <section class="scene-grid">
            <button
                v-for="scene in scenes"
                :key="scene.name"
                class="scene-card"
                :style="{ '--accent': scene.accent }"
                :class="{ active: activeCategory === scene.category }"
                @click="applyScene(scene)"
            >
                <span class="scene-icon"><AppIcon :name="scene.icon" :size="17" /></span>
                <span class="scene-info">
                    <strong>{{ scene.name }}</strong>
                    <span>{{ sceneCount(scene.category) }} 个音频 · 平均 {{ sceneAverage(scene.category) }} 分钟</span>
                </span>
                <span class="scene-go"><AppIcon name="arrowRight" :size="15" /></span>
            </button>
        </section>

        <div ref="listTop" class="toolbar">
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
            <div class="toolbar-right">
                <span class="result-count">{{ sounds.length }} 个声音</span>
                <div class="sort-wrap" :class="{ open: sortOpen }">
                    <button class="sort-trigger" @click.stop="sortOpen = !sortOpen">
                        <AppIcon name="filter" :size="13" class="muted" />
                        <span>{{ sortLabels[sort] }}</span>
                        <AppIcon name="down" :size="13" class="muted sort-caret" />
                    </button>
                    <transition name="sort-pop">
                        <div v-if="sortOpen" class="sort-menu">
                            <button
                                v-for="(label, value) in sortLabels"
                                :key="value"
                                class="sort-option"
                                :class="{ active: sort === value }"
                                @click="chooseSort(value)"
                            >
                                <span>{{ label }}</span>
                                <AppIcon v-if="sort === value" name="check" :size="14" />
                            </button>
                        </div>
                    </transition>
                </div>
            </div>
        </div>

        <div v-if="loading" class="sound-grid">
            <div v-for="index in 8" :key="index" class="sound-card skeleton-card">
                <div class="cover-skeleton skeleton" />
                <div class="skeleton-line skeleton" />
                <div class="skeleton-line short skeleton" />
            </div>
        </div>

        <div v-else-if="sounds.length === 0" class="card empty-state">
            <span class="empty-icon"><AppIcon name="wave" :size="22" /></span>
            <strong>这个类型下还没有声音</strong>
            <p>换一个类型，或者回到全部看看</p>
            <button class="btn btn-soft" @click="selectCategory('全部')">查看全部声音</button>
        </div>

        <div v-else class="sound-grid">
            <article
                v-for="sound in sounds"
                :key="sound.id"
                class="sound-card"
                :class="{ playing: playingId === sound.id }"
                @click="openSound(sound)"
            >
                <div class="cover" :style="{ background: sound.coverColor }">
                    <span class="cover-mark"><AppIcon name="wave" :size="36" /></span>
                    <span v-if="sound.featured" class="badge">助眠推荐</span>
                    <button
                        class="fav"
                        :class="{ liked: sound.favorited }"
                        :title="sound.favorited ? '取消收藏' : '收藏'"
                        @click.stop="toggleFavorite(sound)"
                    >
                        <AppIcon name="heart" :size="14" />
                    </button>
                    <div class="eq" :class="{ on: playingId === sound.id && playing }">
                        <span v-for="index in 5" :key="index" :style="{ animationDelay: `${index * 0.12}s` }" />
                    </div>
                    <button
                        class="play-fab"
                        :title="playingId === sound.id && playing ? '暂停' : '试听'"
                        @click.stop="togglePlay(sound)"
                    >
                        <AppIcon :name="playingId === sound.id && playing ? 'pause' : 'play'" :size="17" />
                    </button>
                    <span v-if="playingId === sound.id" class="cover-progress">
                        <i :style="{ width: `${progressPercent}%` }" />
                    </span>
                </div>
                <div class="sound-body">
                    <div class="title-row">
                        <strong :title="sound.title">{{ sound.title }}</strong>
                        <span class="sound-time">{{ formatMinutes(sound.durationSeconds) }}</span>
                    </div>
                    <p class="desc">{{ sound.description }}</p>
                    <div class="meta">
                        <span class="cat">{{ sound.category }}</span>
                        <span class="plays"><AppIcon name="headphone" :size="12" />{{ formatNumber(sound.playCount) }}</span>
                        <i v-if="sound.tags" class="mini-tag">{{ sound.tags.split(',')[0] }}</i>
                    </div>
                </div>
            </article>
        </div>

        <transition name="dock">
            <div v-if="currentSound" class="mini-player">
                <span class="dock-cover" :style="{ background: currentSound.coverColor }">
                    <AppIcon name="wave" :size="18" />
                </span>
                <div class="dock-info">
                    <strong :title="currentSound.title">{{ currentSound.title }}</strong>
                    <span>{{ currentSound.category }} · 循环播放中</span>
                </div>
                <button class="dock-play" :title="playing ? '暂停' : '继续播放'" @click="toggleCurrent">
                    <AppIcon :name="playing ? 'pause' : 'play'" :size="16" />
                </button>
                <div class="dock-progress">
                    <div class="dock-track" @click="seekDock">
                        <span :style="{ width: `${progressPercent}%` }" />
                    </div>
                    <div class="dock-times">
                        <span>{{ formatClock(currentTime) }}</span>
                        <span>{{ formatClock(audioDuration) }}</span>
                    </div>
                </div>
                <div class="dock-volume">
                    <AppIcon name="volume" :size="15" />
                    <input v-model.number="volume" type="range" min="0" max="1" step="0.01" @input="applyVolume" />
                </div>
                <button
                    class="dock-icon"
                    :class="{ liked: currentSound.favorited }"
                    :title="currentSound.favorited ? '取消收藏' : '收藏'"
                    @click="toggleFavorite(currentSound)"
                >
                    <AppIcon name="heart" :size="16" />
                </button>
                <button class="dock-icon" title="进入沉浸播放器" @click="openSound(currentSound)">
                    <AppIcon name="right" :size="16" />
                </button>
                <button class="dock-icon close" title="停止播放" @click="stopPlayback">
                    <AppIcon name="close" :size="15" />
                </button>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'
import { soundAudioUrl } from '../utils/soundAudio'
import {
    pauseTrack,
    playTrack,
    playerState,
    seekTrack,
    setTrackVolume,
    stopAllAudio,
    stopTrack,
    toggleTrack
} from '../utils/audioPlayer'

const router = useRouter()

const catalog = ref<any[]>([])
const categories = ref<string[]>(['全部', '白噪音', '自然声', '冥想', '故事', '助眠音乐'])
const activeCategory = ref('全部')
const sort = ref('hot')
const sortOpen = ref(false)
const sortLabels: Record<string, string> = {
    hot: '按热度排序',
    featured: '按推荐排序',
    long: '按时长排序'
}
const loading = ref(true)
const listTop = ref<HTMLElement>()

function chooseSort(value: string) {
    sort.value = value
    sortOpen.value = false
}

function closeSort() {
    sortOpen.value = false
}

const heroBars = [26, 44, 68, 36, 86, 52, 94, 42, 60, 32, 76, 50, 82, 38, 64, 28, 88, 46, 72, 34]

const scenes = [
    { name: '入睡', icon: 'moon', accent: '#6C6AE8', category: '自然声' },
    { name: '深睡', icon: 'sparkle', accent: '#4C8DFF', category: '白噪音' },
    { name: '午休', icon: 'sun', accent: '#F0A64B', category: '助眠音乐' },
    { name: '减压', icon: 'leaf', accent: '#3FBF8F', category: '冥想' }
]

const total = computed(() => catalog.value.length)

const sounds = computed(() => {
    const list = catalog.value.filter(
        (item) => activeCategory.value === '全部' || item.category === activeCategory.value
    )
    const sorted = [...list]
    if (sort.value === 'featured') {
        sorted.sort((a, b) => (b.featured || 0) - (a.featured || 0) || (b.playCount || 0) - (a.playCount || 0))
    } else if (sort.value === 'long') {
        sorted.sort((a, b) => (b.durationSeconds || 0) - (a.durationSeconds || 0))
    } else {
        sorted.sort((a, b) => (b.playCount || 0) - (a.playCount || 0))
    }
    return sorted
})

function sceneCount(category: string) {
    return catalog.value.filter((item) => item.category === category).length
}

function sceneAverage(category: string) {
    const list = catalog.value.filter((item) => item.category === category)
    if (!list.length) return 0
    const average = list.reduce((sum, item) => sum + (item.durationSeconds || 0), 0) / list.length
    return Math.round(average / 60)
}

function formatMinutes(seconds: number) {
    return `${Math.round((seconds || 0) / 60)} 分钟`
}

function formatClock(seconds: number) {
    const value = Math.max(0, Math.floor(seconds || 0))
    return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}

function formatNumber(value: number) {
    const count = value || 0
    if (count >= 10000) {
        return `${(count / 10000).toFixed(1)} 万`
    }
    return count.toLocaleString('zh-CN')
}

function selectCategory(category: string) {
    activeCategory.value = category
}

function applyScene(scene: { category: string }) {
    activeCategory.value = scene.category
    nextTick(() => listTop.value?.scrollIntoView({ behavior: 'smooth', block: 'start' }))
}

function openSound(sound: any) {
    pauseTrack()
    router.push(`/player/${sound.id}?play=1`)
}

async function load() {
    loading.value = true
    try {
        catalog.value = await contentApi.sounds({ sort: 'hot' })
        const cats: string[] = await contentApi.soundCategories()
        const merged = new Set([...categories.value, ...cats])
        categories.value = ['全部', ...Array.from(merged).filter((item) => item && item !== '全部')]
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

// ---------------- 音频播放（全局唯一播放器） ----------------
const volume = ref(playerState.volume)
const playingId = computed(() => playerState.soundId)
const playing = computed(() => playerState.playing)
const currentTime = computed(() => playerState.currentTime)
const audioDuration = computed(() => playerState.duration)

const currentSound = computed(() => catalog.value.find((item) => item.id === playerState.soundId) || null)
const progressPercent = computed(() => {
    if (!audioDuration.value) return 0
    return Math.min(100, (currentTime.value / audioDuration.value) * 100)
})

function togglePlay(sound: any) {
    if (playerState.soundId === sound.id) {
        toggleTrack()
        return
    }
    playTrack(sound.id, soundAudioUrl(sound))
    contentApi.play(sound.id).catch(() => undefined)
}

function toggleCurrent() {
    toggleTrack()
}

function seekDock(event: MouseEvent) {
    if (!audioDuration.value) return
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
    seekTrack((event.clientX - rect.left) / rect.width)
}

function applyVolume() {
    setTrackVolume(volume.value)
}

function stopPlayback() {
    stopTrack()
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

function randomPlay() {
    if (!catalog.value.length) {
        toast.info('声音库暂时为空')
        return
    }
    const sound = catalog.value[Math.floor(Math.random() * catalog.value.length)]
    togglePlay(sound)
}

onMounted(() => {
    document.addEventListener('click', closeSort)
    // 进入声音库时彻底静音：包括热更新前遗留的旧音频实例
    stopAllAudio()
    stopTrack()
    load()
})

onBeforeUnmount(() => {
    document.removeEventListener('click', closeSort)
    pauseTrack()
})
</script>

<style scoped>
.sounds-page {
    padding-bottom: 48px;
}

.sounds-page.has-dock {
    padding-bottom: 128px;
}

/* ---------------- 顶部横幅 ---------------- */
.hero {
    position: relative;
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 32px;
    padding: 28px 32px;
    margin-bottom: 20px;
    border-radius: 22px;
    background: radial-gradient(120% 180% at 88% 8%, rgba(123, 121, 242, 0.5) 0%, transparent 55%),
        linear-gradient(120deg, var(--hero-from), var(--hero-mid) 55%, var(--hero-to));
    border: 1px solid rgba(255, 255, 255, 0.06);
    color: var(--hero-text);
}

.hero::after {
    content: '';
    position: absolute;
    right: -70px;
    top: -130px;
    width: 300px;
    height: 300px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(165, 163, 245, 0.35), transparent 68%);
    pointer-events: none;
}

.hero-copy {
    position: relative;
    z-index: 1;
    max-width: 620px;
}

.hero-eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 10px;
    letter-spacing: 0.18em;
    color: var(--hero-muted);
}

.hero-title {
    margin-top: 10px;
    font-size: 28px;
    font-weight: 600;
    letter-spacing: -0.02em;
    line-height: 1.2;
}

.hero-sub {
    margin-top: 8px;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
    color: var(--hero-muted);
    font-size: 13px;
}

.hero-sub .dot-sep {
    background: rgba(255, 255, 255, 0.28);
}

.hero-actions {
    margin-top: 18px;
    display: flex;
    gap: 10px;
}

.hero-ghost {
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.16);
    color: var(--hero-text);
}

.hero-ghost:hover {
    background: rgba(255, 255, 255, 0.14);
}

.hero-visual {
    position: relative;
    z-index: 1;
    width: 260px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
}

.hero-moon {
    width: 42px;
    height: 42px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #cfcdff;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.16);
    box-shadow: 0 0 32px rgba(165, 163, 245, 0.4);
}

.hero-wave {
    width: 100%;
    height: 62px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 4px;
}

.hero-bar {
    flex: 1;
    border-radius: 999px;
    background: linear-gradient(180deg, rgba(199, 197, 255, 0.95), rgba(123, 121, 242, 0.3));
    transform-origin: bottom;
    animation: heroPulse 2.4s ease-in-out infinite alternate;
}

@keyframes heroPulse {
    from {
        transform: scaleY(0.45);
        opacity: 0.5;
    }
    to {
        transform: scaleY(1);
        opacity: 1;
    }
}

.hero-caption {
    font-size: 10px;
    letter-spacing: 0.14em;
    color: var(--hero-muted);
    text-transform: uppercase;
}

/* ---------------- 场景卡片 ---------------- */
.scene-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 14px;
    margin-bottom: 22px;
}

.scene-card {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 16px;
    border-radius: 16px;
    background: var(--card);
    border: 1px solid var(--line);
    text-align: left;
    transition: transform 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}

.scene-card:hover {
    transform: translateY(-2px);
    border-color: color-mix(in srgb, var(--accent) 45%, var(--line));
    box-shadow: var(--shadow-float);
}

.scene-card.active {
    background: color-mix(in srgb, var(--accent) 8%, var(--card));
    border-color: color-mix(in srgb, var(--accent) 55%, transparent);
}

.scene-icon {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--accent);
    background: color-mix(in srgb, var(--accent) 15%, transparent);
}

.scene-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.scene-info strong {
    font-size: 14px;
    font-weight: 600;
}

.scene-info span {
    font-size: 11px;
    color: var(--muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.scene-go {
    color: var(--muted-2);
}

/* ---------------- 筛选工具栏 ---------------- */
.toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 16px;
    scroll-margin-top: 16px;
}

.filter-group {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
}

.filter-chip {
    height: 34px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink-2);
    font-size: 12px;
    transition: background 0.15s, color 0.15s, border-color 0.15s;
}

.filter-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.filter-chip.active {
    background: var(--brand);
    border-color: var(--brand);
    color: #fff;
    font-weight: 600;
    box-shadow: 0 6px 16px rgba(94, 92, 230, 0.28);
}

.toolbar-right {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-shrink: 0;
}

.result-count {
    color: var(--muted);
    font-size: 11px;
    white-space: nowrap;
}

.sort-wrap {
    position: relative;
    height: 34px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    transition: border-color 0.15s ease;
}

.sort-wrap:hover,
.sort-wrap.open {
    border-color: var(--brand);
}

.sort-trigger {
    height: 100%;
    padding: 0 14px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: var(--ink);
    white-space: nowrap;
}

.sort-caret {
    transition: transform 0.18s ease;
}

.sort-wrap.open .sort-caret {
    transform: rotate(180deg);
}

.sort-menu {
    position: absolute;
    top: calc(100% + 8px);
    right: 0;
    z-index: 30;
    width: 150px;
    padding: 6px;
    border-radius: 12px;
    background: var(--card);
    border: 1px solid var(--line);
    box-shadow: var(--shadow-float);
}

.sort-option {
    width: 100%;
    height: 34px;
    padding: 0 10px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    color: var(--ink-2);
    text-align: left;
}

.sort-option:hover {
    background: var(--fill-2);
}

.sort-option.active {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.sort-pop-enter-active,
.sort-pop-leave-active {
    transition: opacity 0.15s ease, transform 0.15s ease;
}

.sort-pop-enter-from,
.sort-pop-leave-to {
    opacity: 0;
    transform: translateY(-6px);
}

/* ---------------- 声音卡片 ---------------- */
.sound-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
}

.sound-card {
    padding: 10px;
    border-radius: 18px;
    background: var(--card);
    border: 1px solid var(--line);
    cursor: pointer;
    transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.sound-card:hover {
    transform: translateY(-3px);
    border-color: color-mix(in srgb, var(--brand) 35%, var(--line));
    box-shadow: var(--shadow-float);
}

.sound-card.playing {
    border-color: color-mix(in srgb, var(--brand) 55%, transparent);
    box-shadow: 0 10px 28px rgba(94, 92, 230, 0.18);
}

.cover {
    position: relative;
    height: 136px;
    border-radius: 13px;
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;
}

.cover::before {
    content: '';
    position: absolute;
    inset: 0;
    background: radial-gradient(120% 90% at 18% 0%, rgba(255, 255, 255, 0.32), transparent 62%),
        linear-gradient(180deg, rgba(255, 255, 255, 0.06), rgba(0, 0, 0, 0.34));
}

.cover::after {
    content: '';
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(255, 255, 255, 0.16) 1px, transparent 1px);
    background-size: 14px 14px;
    opacity: 0.22;
}

.cover-mark {
    position: relative;
    z-index: 1;
    color: rgba(255, 255, 255, 0.42);
}

.playing .cover-mark {
    color: rgba(255, 255, 255, 0.62);
}

.badge {
    position: absolute;
    top: 10px;
    left: 10px;
    z-index: 2;
    height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    font-size: 10px;
    color: #fff;
    background: rgba(255, 255, 255, 0.18);
    border: 1px solid rgba(255, 255, 255, 0.26);
    backdrop-filter: blur(8px);
}

.fav {
    position: absolute;
    top: 8px;
    right: 8px;
    z-index: 2;
    width: 28px;
    height: 28px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.88);
    background: rgba(10, 10, 16, 0.28);
    backdrop-filter: blur(6px);
    opacity: 0;
    transform: translateY(-4px);
    transition: opacity 0.18s ease, transform 0.18s ease, color 0.18s ease;
}

.sound-card:hover .fav,
.fav.liked {
    opacity: 1;
    transform: none;
}

.fav.liked {
    color: #ff6b8a;
    background: rgba(255, 107, 138, 0.18);
}

.play-fab {
    position: absolute;
    z-index: 3;
    width: 44px;
    height: 44px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    background: rgba(255, 255, 255, 0.16);
    border: 1px solid rgba(255, 255, 255, 0.36);
    backdrop-filter: blur(10px);
    transition: transform 0.18s ease, background 0.18s ease, color 0.18s ease;
}

.sound-card:hover .play-fab,
.sound-card.playing .play-fab {
    transform: scale(1.06);
    background: #fff;
    color: #1d1d1f;
}

.sound-card.playing .play-fab {
    color: var(--brand);
}

.eq {
    position: absolute;
    left: 12px;
    bottom: 12px;
    z-index: 2;
    height: 18px;
    display: flex;
    align-items: flex-end;
    gap: 3px;
    opacity: 0;
    transition: opacity 0.2s ease;
}

.eq.on {
    opacity: 1;
}

.eq span {
    width: 3px;
    height: 100%;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.9);
    transform-origin: bottom;
    animation: equalize 0.9s ease-in-out infinite alternate;
}

.eq span:nth-child(2n) {
    animation-duration: 1.25s;
}

@keyframes equalize {
    from {
        transform: scaleY(0.22);
    }
    to {
        transform: scaleY(1);
    }
}

.cover-progress {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 2;
    height: 3px;
    background: rgba(255, 255, 255, 0.18);
}

.cover-progress i {
    display: block;
    height: 100%;
    background: rgba(255, 255, 255, 0.92);
    transition: width 0.3s linear;
}

.sound-body {
    padding: 12px 6px 4px;
}

.title-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
}

.title-row strong {
    font-size: 14px;
    font-weight: 600;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
}

.sound-time {
    flex-shrink: 0;
    font-size: 11px;
    color: var(--muted);
}

.desc {
    margin-top: 6px;
    min-height: 33px;
    font-size: 11px;
    line-height: 1.5;
    color: var(--muted);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.meta {
    margin-top: 10px;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
}

.cat {
    height: 20px;
    padding: 0 8px;
    border-radius: 6px;
    display: inline-flex;
    align-items: center;
    font-size: 10px;
    background: var(--brand-soft);
    color: var(--brand);
}

.plays {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    font-size: 10px;
    color: var(--muted);
}

.mini-tag {
    height: 20px;
    padding: 0 7px;
    border-radius: 6px;
    display: inline-flex;
    align-items: center;
    font-size: 10px;
    font-style: normal;
    background: var(--fill);
    color: var(--muted);
}

/* ---------------- 骨架与空态 ---------------- */
.skeleton-card {
    cursor: default;
}

.cover-skeleton {
    height: 136px;
    border-radius: 13px;
}

.skeleton-line {
    height: 14px;
    margin: 12px 6px 0;
    border-radius: 6px;
}

.skeleton-line.short {
    width: 55%;
    margin-top: 8px;
}

.empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 64px 0;
    color: var(--muted);
}

.empty-icon {
    width: 52px;
    height: 52px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--brand-soft);
    color: var(--brand);
    margin-bottom: 4px;
}

.empty-state strong {
    font-size: 14px;
    color: var(--ink);
}

.empty-state p {
    font-size: 12px;
}

.empty-state .btn {
    margin-top: 8px;
}

/* ---------------- 底部迷你播放器 ---------------- */
.mini-player {
    position: fixed;
    left: calc(var(--sidebar-width) + 24px);
    right: 24px;
    bottom: 20px;
    z-index: 40;
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 10px 16px;
    border-radius: 16px;
    background: color-mix(in srgb, var(--card) 88%, transparent);
    backdrop-filter: blur(18px);
    border: 1px solid var(--line);
    box-shadow: var(--shadow-float);
}

.dock-cover {
    width: 46px;
    height: 46px;
    flex-shrink: 0;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.dock-info {
    width: 170px;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.dock-info strong {
    font-size: 13px;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
}

.dock-info span {
    font-size: 10px;
    color: var(--muted);
}

.dock-play {
    width: 40px;
    height: 40px;
    flex-shrink: 0;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--brand);
    color: #fff;
}

.dock-play:hover {
    background: var(--brand-dark);
}

.dock-progress {
    flex: 1;
    min-width: 90px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.dock-track {
    height: 4px;
    border-radius: 999px;
    background: var(--fill);
    cursor: pointer;
}

.dock-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.dock-times {
    display: flex;
    justify-content: space-between;
    font-size: 10px;
    color: var(--muted);
}

.dock-volume {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
}

.dock-volume input {
    width: 80px;
    accent-color: var(--brand);
    cursor: pointer;
}

.dock-icon {
    width: 32px;
    height: 32px;
    flex-shrink: 0;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--muted);
}

.dock-icon:hover {
    background: var(--fill);
    color: var(--ink);
}

.dock-icon.liked {
    color: #ff6b8a;
}

.dock-icon.close {
    color: var(--muted-2);
}

.dock-enter-active,
.dock-leave-active {
    transition: opacity 0.22s ease, transform 0.22s ease;
}

.dock-enter-from,
.dock-leave-to {
    opacity: 0;
    transform: translateY(14px);
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 1200px) {
    .hero-visual {
        display: none;
    }

    .scene-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .sound-grid {
        grid-template-columns: repeat(3, minmax(0, 1fr));
    }
}

@media (max-width: 980px) {
    .sound-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 900px) {
    .mini-player {
        left: 16px;
        right: 16px;
    }

    .dock-volume,
    .dock-info {
        display: none;
    }
}

@media (max-width: 700px) {
    .hero {
        padding: 22px;
    }

    .sound-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .toolbar {
        flex-wrap: wrap;
    }
}
</style>

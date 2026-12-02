<template>
    <div class="player-page">
        <header class="player-top">
            <button class="back-group" @click="close">
                <span class="round-btn"><AppIcon name="down" :size="20" /></span>
                <span class="back-text">收起播放器</span>
            </button>
            <div class="top-title">
                <span>正在播放</span>
                <strong>助眠声场 · {{ sound?.category || '自然声' }}</strong>
            </div>
            <div class="top-actions">
                <button class="round-btn" @click="share"><AppIcon name="share" :size="16" /></button>
                <button class="round-btn" @click="more"><AppIcon name="more" :size="16" /></button>
            </div>
        </header>

        <div v-if="sound" class="player-main">
            <section class="cover-side">
                <div class="cover-big" :style="{ background: sound.coverColor }">
                    <span class="cover-icon"><AppIcon name="wave" :size="32" /></span>
                </div>
                <div class="cover-info">
                    <div class="cover-meta">
                        <h1>{{ sound.title }}</h1>
                        <div class="cover-sub">
                            <span>夜栖声场工作室</span>
                            <i class="dot" />
                            <span class="category-tag">{{ sound.category }}</span>
                        </div>
                    </div>
                    <button class="fav-btn" :class="{ active: sound.favorited }" @click="toggleFavorite">
                        <AppIcon name="heart" :size="18" />
                    </button>
                </div>
            </section>

            <section class="control-side">
                <div class="waveform" :class="{ playing }">
                    <span
                        v-for="(height, index) in bars"
                        :key="index"
                        class="wave-bar"
                        :style="{ height: `${height}px`, animationDelay: `${(index % 7) * 0.12}s` }"
                    />
                </div>

                <div class="progress-area">
                    <div class="progress-track" @click="seek">
                        <span :style="{ width: `${progressPercent}%` }" />
                    </div>
                    <div class="time-row">
                        <span>{{ formatTime(currentSeconds) }}</span>
                        <span class="remain">-{{ formatTime(Math.max(0, duration - currentSeconds)) }}</span>
                    </div>
                </div>

                <div class="controls">
                    <button class="ctrl-btn" :class="{ on: repeat }" @click="repeat = !repeat">
                        <AppIcon name="refresh" :size="20" />
                    </button>
                    <button class="skip-btn" @click="prev"><AppIcon name="skipBack" :size="24" /></button>
                    <button class="play-big" @click="togglePlay">
                        <AppIcon :name="playing ? 'pause' : 'play'" :size="28" />
                    </button>
                    <button class="skip-btn next" @click="next"><AppIcon name="skipBack" :size="24" /></button>
                    <button class="ctrl-btn" :class="{ on: !muted }" @click="muted = !muted">
                        <AppIcon name="volume" :size="20" />
                    </button>
                </div>

                <div class="feature-bar">
                    <button class="feature-chip" @click="cycleTimer">
                        <AppIcon name="clock" :size="15" style="color: #A5A3F5" />
                        定时 {{ timerMinutes ? `${timerMinutes} 分钟` : '关闭' }}
                    </button>
                    <button class="feature-chip" @click="cycleSpeed">{{ speed.toFixed(1) }}×</button>
                    <button class="feature-chip" @click="router.push('/mixer')">
                        <AppIcon name="settings" :size="15" />混合声场
                    </button>
                    <button class="feature-chip" @click="cacheSound">
                        <AppIcon name="download" :size="15" />缓存
                    </button>
                </div>

                <div class="queue">
                    <div class="queue-head">
                        <strong>播放队列 · 接下来 {{ queue.length }} 首</strong>
                        <button class="clear" @click="clearQueue">
                            <AppIcon name="trash" :size="13" />清空
                        </button>
                    </div>
                    <button
                        v-for="(item, index) in queue"
                        :key="item.id"
                        class="queue-item"
                        @click="playSound(item)"
                    >
                        <span class="queue-left">
                            <span class="queue-index" :class="{ first: index === 0 }">{{ index + 1 }}</span>
                            <span class="queue-cover" :style="{ background: item.coverColor }">
                                <AppIcon name="wave" :size="14" />
                            </span>
                            <span class="queue-info">
                                <strong>{{ item.title }}</strong>
                                <span>{{ item.category }} · {{ formatDuration(item.durationSeconds) }}</span>
                            </span>
                        </span>
                        <AppIcon name="more" :size="15" class="queue-more" />
                    </button>
                </div>

                <div class="buffer-tip">
                    <AppIcon name="wave" :size="14" style="color: #A5A3F5" />
                    <span>网络较弱，正在缓冲，已为你自动切换至本地缓存音轨</span>
                </div>
            </section>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const route = useRoute()

const sound = ref<any>(null)
const allSounds = ref<any[]>([])
const playing = ref(false)
const currentSeconds = ref(754)
const repeat = ref(true)
const muted = ref(false)
const speed = ref(1)
const timerMinutes = ref(30)

const bars = [
    22, 46, 68, 38, 84, 54, 96, 62, 34, 74, 52, 88, 40, 64, 28, 58, 80, 44, 92, 36, 66, 48, 76, 30
]

const duration = computed(() => sound.value?.durationSeconds || 1920)
const progressPercent = computed(() => Math.min(100, (currentSeconds.value / duration.value) * 100))
const queue = computed(() => allSounds.value.filter((item) => item.id !== sound.value?.id).slice(0, 4))

let timer: number | undefined

function formatTime(seconds: number) {
    const value = Math.max(0, Math.floor(seconds))
    return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}

function formatDuration(seconds: number) {
    const minutes = Math.floor(seconds / 60)
    return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
}

function startTimer() {
    window.clearInterval(timer)
    timer = window.setInterval(() => {
        if (!playing.value) return
        currentSeconds.value += speed.value
        if (currentSeconds.value >= duration.value) {
            if (repeat.value) {
                currentSeconds.value = 0
            } else {
                playing.value = false
                currentSeconds.value = duration.value
            }
        }
    }, 1000)
}

function togglePlay() {
    playing.value = !playing.value
    if (playing.value && sound.value) {
        contentApi.play(sound.value.id).catch(() => undefined)
    }
}

function seek(event: MouseEvent) {
    const target = event.currentTarget as HTMLElement
    const rect = target.getBoundingClientRect()
    const ratio = Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width))
    currentSeconds.value = Math.floor(duration.value * ratio)
}

function playSound(item: any) {
    router.replace(`/player/${item.id}`)
}

function prev() {
    const index = allSounds.value.findIndex((item) => item.id === sound.value?.id)
    const target = allSounds.value[(index - 1 + allSounds.value.length) % allSounds.value.length]
    if (target) playSound(target)
}

function next() {
    const index = allSounds.value.findIndex((item) => item.id === sound.value?.id)
    const target = allSounds.value[(index + 1) % allSounds.value.length]
    if (target) playSound(target)
}

function close() {
    router.push('/sounds')
}

function share() {
    const url = window.location.href
    if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => toast.success('播放链接已复制')).catch(() => toast.info(url))
    } else {
        toast.info(url)
    }
}

function more() {
    toast.info('更多功能：加入计划、设为起床铃、举报')
}

function cycleTimer() {
    timerMinutes.value = timerMinutes.value === 30 ? 60 : timerMinutes.value === 60 ? 0 : 30
    toast.info(timerMinutes.value ? `将在 ${timerMinutes.value} 分钟后自动停止` : '已关闭定时停止')
}

function cycleSpeed() {
    const options = [1, 1.25, 1.5, 0.8]
    const index = options.indexOf(speed.value)
    speed.value = options[(index + 1) % options.length]
}

function cacheSound() {
    toast.success('已加入本地缓存，断网也可播放')
}

function clearQueue() {
    toast.info('播放队列已清空')
}

async function toggleFavorite() {
    if (!sound.value) return
    try {
        const data: any = await contentApi.toggleFavorite('sound', sound.value.id)
        sound.value.favorited = data.favorited
        toast.success(data.favorited ? '已加入收藏' : '已取消收藏')
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function load(id?: string) {
    try {
        if (!allSounds.value.length) {
            allSounds.value = await contentApi.sounds({ sort: 'hot' })
        }
        const targetId = id || route.params.id || allSounds.value[0]?.id
        if (!targetId) return
        sound.value = await contentApi.sound(targetId)
        currentSeconds.value = Math.floor((sound.value.durationSeconds || 1920) * 0.3)
        playing.value = true
        contentApi.play(sound.value.id).catch(() => undefined)
    } catch (error: any) {
        toast.error(error.message)
    }
}

watch(
    () => route.params.id,
    (id) => {
        if (id) load(String(id))
    }
)

onMounted(() => {
    load()
    startTimer()
})

onBeforeUnmount(() => {
    window.clearInterval(timer)
})
</script>

<style scoped>
.player-page {
    min-height: 100vh;
    background: #0B0B10;
    color: #fff;
    padding: 32px 64px 48px;
}

.player-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 40px;
}

.back-group {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 13px;
}

.round-btn {
    width: 36px;
    height: 36px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
}

.round-btn:hover {
    background: rgba(255, 255, 255, 0.06);
}

.top-title {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
}

.top-title span {
    color: #6E6E73;
    font-size: 12px;
}

.top-title strong {
    font-size: 14px;
    font-weight: 600;
}

.top-actions {
    display: flex;
    gap: 12px;
}

.player-main {
    display: flex;
    gap: 64px;
}

.cover-side {
    width: 420px;
    flex-shrink: 0;
}

.cover-big {
    width: 420px;
    height: 420px;
    border-radius: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px solid rgba(255, 255, 255, 0.08);
}

.cover-icon {
    width: 72px;
    height: 72px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.cover-info {
    margin-top: 24px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.cover-meta h1 {
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.cover-sub {
    margin-top: 8px;
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 13px;
}

.dot {
    width: 3px;
    height: 3px;
    border-radius: 999px;
    background: #48484A;
}

.category-tag {
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    color: #A5A3F5;
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    border: 1px solid rgba(165, 163, 245, 0.28);
}

.fav-btn {
    width: 40px;
    height: 40px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #6E6E73;
}

.fav-btn.active {
    color: #FF6B6B;
}

.control-side {
    flex: 1;
    min-width: 0;
}

.waveform {
    height: 104px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 3px;
}

.wave-bar {
    width: 6px;
    border-radius: 999px;
    background: #5E5CE6;
    opacity: 0.5;
    transition: opacity 0.3s;
}

.waveform.playing .wave-bar {
    opacity: 1;
    animation: wave 1.6s ease-in-out infinite alternate;
}

@keyframes wave {
    from { transform: scaleY(0.55); }
    to { transform: scaleY(1); }
}

.progress-area {
    padding-top: 40px;
}

.progress-track {
    height: 6px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    cursor: pointer;
}

.progress-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--card);
}

.time-row {
    display: flex;
    justify-content: space-between;
    padding-top: 12px;
    font-size: 12px;
    color: var(--muted);
}

.remain {
    color: #6E6E73;
}

.controls {
    padding-top: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 32px;
}

.ctrl-btn {
    width: 40px;
    height: 40px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #6E6E73;
}

.ctrl-btn.on {
    color: #A5A3F5;
}

.skip-btn {
    width: 44px;
    height: 44px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
}

.skip-btn.next {
    transform: rotate(180deg);
}

.play-big {
    width: 68px;
    height: 68px;
    border-radius: 999px;
    background: #fff;
    color: #0B0B10;
    display: flex;
    align-items: center;
    justify-content: center;
}

.feature-bar {
    padding-top: 32px;
    display: flex;
    justify-content: space-between;
    gap: 8px;
}

.feature-chip {
    height: 36px;
    padding: 0 16px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    gap: 6px;
    color: #fff;
    font-size: 12px;
}

.feature-chip:hover {
    background: rgba(255, 255, 255, 0.05);
}

.queue {
    padding-top: 40px;
}

.queue-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 4px;
}

.queue-head strong {
    font-size: 13px;
    font-weight: 600;
}

.clear {
    display: flex;
    align-items: center;
    gap: 4px;
    color: #6E6E73;
    font-size: 11px;
}

.queue-item {
    width: 100%;
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-top: 1px solid #1C1C21;
}

.queue-left {
    display: flex;
    align-items: center;
    gap: 12px;
}

.queue-index {
    width: 16px;
    font-size: 11px;
    color: #6E6E73;
}

.queue-index.first {
    color: #5E5CE6;
}

.queue-cover {
    width: 36px;
    height: 36px;
    border-radius: 7px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.queue-info {
    display: flex;
    flex-direction: column;
    gap: 1px;
    text-align: left;
}

.queue-info strong {
    font-size: 12px;
    font-weight: 600;
}

.queue-info span {
    font-size: 10px;
    color: #6E6E73;
}

.queue-more {
    color: #48484A;
}

.buffer-tip {
    margin-top: 24px;
    padding: 10px 12px;
    border: 1px solid #232329;
    border-radius: 10px;
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 11px;
}
</style>

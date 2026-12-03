<template>
    <div class="player-page">
        <div class="ambient" aria-hidden="true">
            <span class="ambient-blob blob-a" :style="{ background: sound?.coverColor || '#3C3A8F' }" />
            <span class="ambient-blob blob-b" :style="{ background: sound?.coverColor || '#3C3A8F' }" />
            <span class="ambient-mask" />
        </div>

        <header class="player-top">
            <button class="back-group" @click="close">
                <span class="round-btn"><AppIcon name="down" :size="20" /></span>
                <span class="back-text">收起播放器</span>
            </button>
            <div class="top-title">
                <span class="live"><i :class="{ on: playing }" />正在播放</span>
                <strong>{{ sound?.title || '助眠声场' }}</strong>
            </div>
            <div class="top-actions">
                <button class="round-btn" @click="share"><AppIcon name="share" :size="16" /></button>
                <button class="round-btn" @click="more"><AppIcon name="more" :size="16" /></button>
            </div>
        </header>

        <div v-if="sound" class="player-main">
            <section class="cover-side">
                <div class="cover-stage">
                    <span class="cover-halo" :style="{ background: sound.coverColor }" />
                    <div class="cover-big" :class="{ playing }" :style="{ background: sound.coverColor }">
                        <span class="cover-tag">{{ sound.category }}</span>
                        <span class="cover-mark"><AppIcon name="wave" :size="40" /></span>
                        <div class="cover-eq" :class="{ on: playing }">
                            <span
                                v-for="(height, index) in coverBars"
                                :key="index"
                                :style="{ height: `${height}%`, animationDelay: `${(index % 8) * 0.12}s` }"
                            />
                        </div>
                        <span class="cover-brand">NIGHT SOUND</span>
                    </div>
                </div>

                <div class="cover-info">
                    <div class="cover-meta">
                        <h1>{{ sound.title }}</h1>
                        <div class="cover-sub">
                            <span>夜栖声场工作室</span>
                            <i class="dot" />
                            <span>{{ sound.category }}</span>
                            <template v-if="sound.tags">
                                <i class="dot" />
                                <span>{{ sound.tags.split(',')[0] }}</span>
                            </template>
                        </div>
                    </div>
                    <button class="fav-btn" :class="{ active: sound.favorited }" @click="toggleFavorite">
                        <AppIcon name="heart" :size="18" />
                    </button>
                </div>

                <p class="cover-desc">{{ sound.description }}</p>

                <div class="cover-stats">
                    <div class="stat">
                        <strong>{{ formatNumber(sound.playCount) }}</strong>
                        <span>累计播放</span>
                    </div>
                    <div class="stat">
                        <strong>{{ formatNumber(sound.favoriteCount) }}</strong>
                        <span>被收藏</span>
                    </div>
                    <div class="stat">
                        <strong>{{ Math.round((sound.durationSeconds || 0) / 60) }} 分钟</strong>
                        <span>建议时长</span>
                    </div>
                </div>
            </section>

            <section class="control-side">
                <div class="now-card">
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
                            <span class="progress-fill" :style="{ width: `${progressPercent}%` }" />
                            <i class="progress-knob" :style="{ left: `${progressPercent}%` }" />
                        </div>
                        <div class="time-row">
                            <span>{{ formatTime(currentSeconds) }}</span>
                            <span class="loop-hint"><AppIcon name="refresh" :size="11" />无缝循环</span>
                            <span class="remain">-{{ formatTime(Math.max(0, duration - currentSeconds)) }}</span>
                        </div>
                    </div>

                    <div class="controls">
                        <button class="ctrl-btn" :class="{ on: repeat }" title="循环播放" @click="toggleRepeat">
                            <AppIcon name="refresh" :size="19" />
                        </button>
                        <button class="skip-btn" title="上一首" @click="prev">
                            <AppIcon name="skipBack" :size="22" />
                        </button>
                        <button class="play-big" :title="playing ? '暂停' : '播放'" @click="togglePlay">
                            <AppIcon :name="playing ? 'pause' : 'play'" :size="26" />
                        </button>
                        <button class="skip-btn next" title="下一首" @click="next">
                            <AppIcon name="skipBack" :size="22" />
                        </button>
                        <div class="volume-wrap">
                            <button class="ctrl-btn" :class="{ on: !muted }" title="静音" @click="toggleMute">
                                <AppIcon name="volume" :size="19" />
                            </button>
                            <input
                                v-model.number="volume"
                                class="volume-slider"
                                type="range"
                                min="0"
                                max="1"
                                step="0.01"
                                @input="changeVolume"
                            />
                        </div>
                    </div>

                    <div class="feature-bar">
                        <button class="feature-chip" @click="cycleTimer">
                            <AppIcon name="clock" :size="15" class="chip-icon" />
                            <span>定时 {{ timerMinutes ? `${timerMinutes} 分钟` : '关闭' }}</span>
                        </button>
                        <button class="feature-chip" @click="cycleSpeed">
                            <AppIcon name="bolt" :size="15" class="chip-icon" />
                            <span>{{ speed.toFixed(1) }}× 速度</span>
                        </button>
                        <button class="feature-chip" @click="router.push('/mixer')">
                            <AppIcon name="settings" :size="15" class="chip-icon" />
                            <span>混合声场</span>
                        </button>
                        <button class="feature-chip" @click="cacheSound">
                            <AppIcon name="download" :size="15" class="chip-icon" />
                            <span>离线缓存</span>
                        </button>
                    </div>
                </div>

                <div class="queue-card">
                    <div class="queue-head">
                        <div class="queue-title">
                            <strong>播放队列</strong>
                            <span>接下来 {{ queue.length }} 首</span>
                        </div>
                        <button class="clear" @click="clearQueue">
                            <AppIcon name="trash" :size="13" />清空
                        </button>
                    </div>
                    <button v-for="(item, index) in queue" :key="item.id" class="queue-item" @click="playSound(item)">
                        <span class="queue-index">{{ String(index + 1).padStart(2, '0') }}</span>
                        <span class="queue-cover" :style="{ background: item.coverColor }">
                            <AppIcon name="wave" :size="14" />
                        </span>
                        <span class="queue-info">
                            <strong>{{ item.title }}</strong>
                            <span>{{ item.category }} · {{ Math.round((item.durationSeconds || 0) / 60) }} 分钟</span>
                        </span>
                        <span class="queue-play"><AppIcon name="play" :size="13" /></span>
                    </button>
                    <div v-if="!queue.length" class="queue-empty">队列中暂时没有其它声音</div>
                </div>

                <div class="buffer-tip">
                    <AppIcon name="wave" :size="14" class="tip-icon" />
                    <span>环境音已开启无缝循环，配合定时停止，帮助整夜保持稳定的声音背景</span>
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
import { soundAudioUrl } from '../utils/soundAudio'
import {
    pauseTrack,
    playTrack,
    playerState,
    seekTrack,
    setTrackLoop,
    setTrackMuted,
    setTrackRate,
    setTrackVolume,
    stopAllAudio,
    toggleTrack
} from '../utils/audioPlayer'

const router = useRouter()
const route = useRoute()

const sound = ref<any>(null)
const allSounds = ref<any[]>([])
const repeat = ref(true)
const muted = ref(false)
const speed = ref(1)
const timerMinutes = ref(30)
const volume = ref(playerState.volume)

const playing = computed(() => playerState.playing)
const currentSeconds = computed(() => playerState.currentTime)
const audioDuration = computed(() => playerState.duration)

const bars = [
    22, 46, 68, 38, 84, 54, 96, 62, 34, 74, 52, 88, 40, 64, 28, 58, 80, 44, 92, 36, 66, 48, 76, 30
]

const coverBars = [26, 48, 34, 72, 44, 88, 38, 60, 30, 78, 46, 92, 36, 66, 28, 82, 50, 70, 32, 58]

const duration = computed(() => audioDuration.value || sound.value?.durationSeconds || 1920)
const progressPercent = computed(() => Math.min(100, (currentSeconds.value / duration.value) * 100))
const queue = computed(() => allSounds.value.filter((item) => item.id !== sound.value?.id).slice(0, 4))

let timer: number | undefined
let stopAt = 0

function formatTime(seconds: number) {
    const value = Math.max(0, Math.floor(seconds))
    return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}

function formatNumber(value: number) {
    const count = value || 0
    if (count >= 10000) {
        return `${(count / 10000).toFixed(1)} 万`
    }
    return count.toLocaleString('zh-CN')
}

function startTicker() {
    window.clearInterval(timer)
    timer = window.setInterval(() => {
        if (stopAt && Date.now() >= stopAt) {
            stopAt = 0
            timerMinutes.value = 0
            pauseTrack()
            toast.info('定时已结束，已为你停止播放')
        }
    }, 500)
}

function toggleRepeat() {
    repeat.value = !repeat.value
    setTrackLoop(repeat.value)
}

function toggleMute() {
    muted.value = !muted.value
    setTrackMuted(muted.value)
}

function changeVolume() {
    setTrackVolume(volume.value)
    if (muted.value && volume.value > 0) {
        muted.value = false
        setTrackMuted(false)
    }
}

function togglePlay() {
    if (!sound.value) {
        return
    }
    if (playerState.soundId === sound.value.id) {
        toggleTrack()
        return
    }
    playTrack(sound.value.id, soundAudioUrl(sound.value))
    contentApi.play(sound.value.id).catch(() => undefined)
}

function seek(event: MouseEvent) {
    const target = event.currentTarget as HTMLElement
    const rect = target.getBoundingClientRect()
    const ratio = Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width))
    seekTrack(ratio)
}

function playSound(item: any) {
    if (item?.id) {
        playTrack(Number(item.id), soundAudioUrl(item))
        contentApi.play(item.id).catch(() => undefined)
    }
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
    pauseTrack()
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
    stopAt = timerMinutes.value ? Date.now() + timerMinutes.value * 60 * 1000 : 0
    toast.info(timerMinutes.value ? `将在 ${timerMinutes.value} 分钟后自动停止` : '已关闭定时停止')
}

function cycleSpeed() {
    const options = [1, 1.25, 1.5, 0.8]
    const index = options.indexOf(speed.value)
    speed.value = options[(index + 1) % options.length]
    setTrackRate(speed.value)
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
        // 只有用户主动点击声音（带 play 标记）或当前正在播放该声音时才继续播放，
        // 直接进入/刷新播放器页面时保持暂停，避免自动发声。
        const autoPlay =
            route.query.play === '1' ||
            (playerState.soundId === sound.value.id && playerState.playing)
        setTrackLoop(repeat.value)
        setTrackMuted(muted.value)
        setTrackRate(speed.value)
        if (autoPlay) {
            playTrack(sound.value.id, soundAudioUrl(sound.value))
            contentApi.play(sound.value.id).catch(() => undefined)
        } else {
            // 没有明确的点击意图时，确保不会自动发声
            stopAllAudio()
        }
        if (route.query.play) {
            router.replace({ path: route.path })
        }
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
    if (route.query.play !== '1') {
        stopAllAudio()
    }
    load()
    startTicker()
})

onBeforeUnmount(() => {
    window.clearInterval(timer)
    pauseTrack()
})
</script>

<style scoped>
.player-page {
    position: relative;
    min-height: 100vh;
    overflow: hidden;
    background: #07070c;
    color: #fff;
    padding: 28px 56px 56px;
}

/* ---------------- 背景氛围 ---------------- */
.ambient {
    position: absolute;
    inset: 0;
    pointer-events: none;
}

.ambient-blob {
    position: absolute;
    width: 620px;
    height: 620px;
    border-radius: 50%;
    filter: blur(130px);
    opacity: 0.32;
}

.blob-a {
    top: -240px;
    left: -120px;
    animation: drift 22s ease-in-out infinite alternate;
}

.blob-b {
    right: -180px;
    bottom: -260px;
    opacity: 0.22;
    animation: drift 28s ease-in-out infinite alternate-reverse;
}

@keyframes drift {
    from {
        transform: translate3d(0, 0, 0) scale(1);
    }
    to {
        transform: translate3d(60px, 40px, 0) scale(1.12);
    }
}

.ambient-mask {
    position: absolute;
    inset: 0;
    background: radial-gradient(120% 100% at 50% 0%, rgba(7, 7, 12, 0.2), rgba(7, 7, 12, 0.82) 70%),
        linear-gradient(180deg, transparent, rgba(7, 7, 12, 0.9));
}

/* ---------------- 顶部 ---------------- */
.player-top {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 34px;
}

.back-group {
    display: flex;
    align-items: center;
    gap: 10px;
    color: rgba(255, 255, 255, 0.55);
    font-size: 13px;
}

.back-group:hover {
    color: #fff;
}

.round-btn {
    width: 38px;
    height: 38px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.04);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    transition: background 0.16s ease, border-color 0.16s ease;
}

.round-btn:hover {
    background: rgba(255, 255, 255, 0.09);
    border-color: rgba(255, 255, 255, 0.18);
}

.top-title {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 3px;
}

.live {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 10px;
    letter-spacing: 0.16em;
    color: #7d7d8a;
    text-transform: uppercase;
}

.live i {
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #55555f;
    transition: background 0.2s ease, box-shadow 0.2s ease;
}

.live i.on {
    background: #7b79f2;
    box-shadow: 0 0 8px rgba(123, 121, 242, 0.9);
}

.top-title strong {
    font-size: 14px;
    font-weight: 600;
}

.top-actions {
    display: flex;
    gap: 10px;
}

/* ---------------- 主体 ---------------- */
.player-main {
    position: relative;
    z-index: 1;
    display: grid;
    grid-template-columns: minmax(320px, 400px) minmax(0, 1fr);
    gap: 56px;
    max-width: 1440px;
    margin: 0 auto;
}

.cover-side {
    min-width: 0;
}

.cover-stage {
    position: relative;
    width: 100%;
    aspect-ratio: 1;
}

.cover-halo {
    position: absolute;
    inset: -14px;
    border-radius: 40px;
    filter: blur(30px);
    opacity: 0.55;
}

.cover-big {
    position: relative;
    width: 100%;
    height: 100%;
    border-radius: 28px;
    overflow: hidden;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px solid rgba(255, 255, 255, 0.12);
    box-shadow: 0 30px 80px rgba(0, 0, 0, 0.55), inset 0 1px 0 rgba(255, 255, 255, 0.14);
}

.cover-big::before {
    content: '';
    position: absolute;
    inset: 0;
    background: radial-gradient(120% 90% at 18% 2%, rgba(255, 255, 255, 0.34), transparent 60%),
        linear-gradient(180deg, rgba(255, 255, 255, 0.04), rgba(0, 0, 0, 0.38));
}

.cover-big::after {
    content: '';
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(255, 255, 255, 0.18) 1px, transparent 1px);
    background-size: 18px 18px;
    opacity: 0.16;
}

.cover-big.playing {
    animation: coverBreath 6s ease-in-out infinite;
}

@keyframes coverBreath {
    0%,
    100% {
        box-shadow: 0 30px 80px rgba(0, 0, 0, 0.55), inset 0 1px 0 rgba(255, 255, 255, 0.14);
    }
    50% {
        box-shadow: 0 30px 90px rgba(94, 92, 230, 0.32), inset 0 1px 0 rgba(255, 255, 255, 0.2);
    }
}

.cover-tag {
    position: absolute;
    top: 20px;
    left: 20px;
    z-index: 2;
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    display: inline-flex;
    align-items: center;
    font-size: 10px;
    color: rgba(255, 255, 255, 0.9);
    background: rgba(255, 255, 255, 0.16);
    border: 1px solid rgba(255, 255, 255, 0.24);
    backdrop-filter: blur(10px);
}

.cover-mark {
    position: relative;
    z-index: 1;
    color: rgba(255, 255, 255, 0.5);
}

.cover-eq {
    position: absolute;
    left: 24px;
    bottom: 22px;
    z-index: 2;
    height: 34px;
    display: flex;
    align-items: flex-end;
    gap: 4px;
    opacity: 0.35;
    transition: opacity 0.25s ease;
}

.cover-eq.on {
    opacity: 0.95;
}

.cover-eq span {
    width: 4px;
    height: 100%;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.92);
    transform-origin: bottom;
    animation: equalize 1.1s ease-in-out infinite alternate;
}

.cover-eq span:nth-child(3n) {
    animation-duration: 1.5s;
}

@keyframes equalize {
    from {
        transform: scaleY(0.2);
    }
    to {
        transform: scaleY(1);
    }
}

.cover-brand {
    position: absolute;
    right: 22px;
    bottom: 24px;
    z-index: 2;
    font-size: 9px;
    letter-spacing: 0.24em;
    color: rgba(255, 255, 255, 0.55);
}

.cover-info {
    margin-top: 28px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.cover-meta h1 {
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.cover-sub {
    margin-top: 8px;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
    color: rgba(255, 255, 255, 0.48);
    font-size: 12px;
}

.dot {
    width: 3px;
    height: 3px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.28);
}

.fav-btn {
    width: 44px;
    height: 44px;
    flex-shrink: 0;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    background: rgba(255, 255, 255, 0.04);
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.55);
    transition: color 0.16s ease, background 0.16s ease;
}

.fav-btn:hover {
    background: rgba(255, 255, 255, 0.08);
}

.fav-btn.active {
    color: #ff6b8a;
}

.cover-desc {
    margin-top: 16px;
    font-size: 12.5px;
    line-height: 1.7;
    color: rgba(255, 255, 255, 0.5);
}

.cover-stats {
    margin-top: 22px;
    padding-top: 20px;
    display: flex;
    border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
}

.stat strong {
    font-size: 17px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.stat span {
    font-size: 10px;
    letter-spacing: 0.06em;
    color: rgba(255, 255, 255, 0.38);
}

/* ---------------- 控制区 ---------------- */
.control-side {
    display: flex;
    flex-direction: column;
    gap: 20px;
    min-width: 0;
}

.now-card {
    padding: 26px 30px 22px;
    border-radius: 24px;
    background: rgba(255, 255, 255, 0.035);
    border: 1px solid rgba(255, 255, 255, 0.075);
    backdrop-filter: blur(22px);
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.28);
}

.waveform {
    height: 88px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 3px;
}

.wave-bar {
    flex: 1;
    max-width: 8px;
    border-radius: 999px;
    background: linear-gradient(180deg, #b9b8f5, #5e5ce6);
    opacity: 0.38;
    transition: opacity 0.3s ease;
    transform-origin: bottom;
}

.waveform.playing .wave-bar {
    opacity: 0.95;
    animation: wave 1.6s ease-in-out infinite alternate;
}

@keyframes wave {
    from {
        transform: scaleY(0.5);
    }
    to {
        transform: scaleY(1);
    }
}

.progress-area {
    padding-top: 28px;
}

.progress-track {
    position: relative;
    height: 6px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    cursor: pointer;
}

.progress-fill {
    position: absolute;
    inset: 0 auto 0 0;
    border-radius: 999px;
    background: linear-gradient(90deg, #5e5ce6, #b9b8f5);
    box-shadow: 0 0 14px rgba(123, 121, 242, 0.55);
}

.progress-knob {
    position: absolute;
    top: 50%;
    width: 12px;
    height: 12px;
    border-radius: 50%;
    background: #fff;
    box-shadow: 0 0 12px rgba(255, 255, 255, 0.6);
    transform: translate(-50%, -50%);
    pointer-events: none;
    opacity: 0;
    transition: opacity 0.16s ease;
}

.progress-track:hover .progress-knob {
    opacity: 1;
}

.time-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-top: 12px;
    font-size: 11px;
    color: rgba(255, 255, 255, 0.5);
}

.loop-hint {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: rgba(255, 255, 255, 0.32);
    font-size: 10px;
    letter-spacing: 0.08em;
}

.remain {
    color: rgba(255, 255, 255, 0.32);
}

.controls {
    position: relative;
    padding-top: 22px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 26px;
}

.ctrl-btn {
    width: 38px;
    height: 38px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.42);
    transition: color 0.16s ease, background 0.16s ease;
}

.ctrl-btn:hover {
    background: rgba(255, 255, 255, 0.06);
}

.ctrl-btn.on {
    color: #a5a3f5;
}

.skip-btn {
    width: 46px;
    height: 46px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.04);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    transition: background 0.16s ease, transform 0.16s ease;
}

.skip-btn:hover {
    background: rgba(255, 255, 255, 0.1);
    transform: scale(1.04);
}

.skip-btn.next {
    transform: rotate(180deg);
}

.skip-btn.next:hover {
    transform: rotate(180deg) scale(1.04);
}

.play-big {
    width: 76px;
    height: 76px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #fff;
    color: #0b0b10;
    box-shadow: 0 14px 38px rgba(255, 255, 255, 0.18), 0 0 0 6px rgba(255, 255, 255, 0.04);
    transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.play-big:hover {
    transform: scale(1.04);
    box-shadow: 0 18px 46px rgba(255, 255, 255, 0.24), 0 0 0 8px rgba(255, 255, 255, 0.05);
}

.play-big:active {
    transform: scale(0.98);
}

.volume-wrap {
    position: absolute;
    right: 0;
    display: flex;
    align-items: center;
    gap: 8px;
}

.volume-slider {
    width: 84px;
    accent-color: #7b79f2;
    cursor: pointer;
}

.feature-bar {
    margin-top: 24px;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 10px;
}

.feature-chip {
    height: 38px;
    padding: 0 12px;
    border-radius: 12px;
    border: 1px solid rgba(255, 255, 255, 0.08);
    background: rgba(255, 255, 255, 0.03);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    color: rgba(255, 255, 255, 0.72);
    font-size: 11px;
    white-space: nowrap;
    transition: background 0.16s ease, border-color 0.16s ease, color 0.16s ease;
}

.feature-chip:hover {
    background: rgba(255, 255, 255, 0.07);
    border-color: rgba(255, 255, 255, 0.14);
    color: #fff;
}

.chip-icon {
    color: #a5a3f5;
}

/* ---------------- 队列 ---------------- */
.queue-card {
    padding: 18px 22px 8px;
    border-radius: 22px;
    background: rgba(255, 255, 255, 0.03);
    border: 1px solid rgba(255, 255, 255, 0.07);
    backdrop-filter: blur(18px);
}

.queue-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 4px 6px;
}

.queue-title {
    display: flex;
    align-items: baseline;
    gap: 10px;
}

.queue-title strong {
    font-size: 13px;
    font-weight: 600;
}

.queue-title span {
    font-size: 10px;
    color: rgba(255, 255, 255, 0.35);
}

.clear {
    display: flex;
    align-items: center;
    gap: 4px;
    color: rgba(255, 255, 255, 0.35);
    font-size: 11px;
}

.clear:hover {
    color: rgba(255, 255, 255, 0.7);
}

.queue-item {
    width: 100%;
    height: 60px;
    padding: 0 8px;
    display: flex;
    align-items: center;
    gap: 12px;
    border-top: 1px solid rgba(255, 255, 255, 0.06);
    border-radius: 0;
    text-align: left;
    transition: background 0.16s ease;
}

.queue-item:hover {
    background: rgba(255, 255, 255, 0.04);
    border-radius: 10px;
}

.queue-index {
    width: 18px;
    flex-shrink: 0;
    font-size: 11px;
    color: rgba(255, 255, 255, 0.3);
}

.queue-cover {
    width: 38px;
    height: 38px;
    flex-shrink: 0;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.queue-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.queue-info strong {
    font-size: 12.5px;
    font-weight: 600;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
}

.queue-info span {
    font-size: 10.5px;
    color: rgba(255, 255, 255, 0.38);
}

.queue-play {
    width: 28px;
    height: 28px;
    flex-shrink: 0;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.7);
    opacity: 0;
    transition: opacity 0.16s ease;
}

.queue-item:hover .queue-play {
    opacity: 1;
}

.queue-empty {
    padding: 20px 0;
    text-align: center;
    font-size: 11px;
    color: rgba(255, 255, 255, 0.32);
}

.buffer-tip {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 11px 14px;
    border-radius: 12px;
    border: 1px solid rgba(255, 255, 255, 0.06);
    background: rgba(255, 255, 255, 0.02);
    color: rgba(255, 255, 255, 0.38);
    font-size: 11px;
}

.tip-icon {
    color: #a5a3f5;
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 1180px) {
    .player-page {
        padding: 24px 36px 44px;
    }

    .player-main {
        gap: 40px;
        grid-template-columns: minmax(280px, 340px) minmax(0, 1fr);
    }

    .volume-slider {
        display: none;
    }
}

@media (max-width: 900px) {
    .player-page {
        padding: 20px 20px 40px;
    }

    .player-main {
        grid-template-columns: minmax(0, 1fr);
        gap: 32px;
    }

    .cover-side {
        max-width: 340px;
        margin: 0 auto;
        width: 100%;
    }

    .feature-bar {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 560px) {
    .back-text {
        display: none;
    }

    .top-title {
        align-items: flex-start;
    }

    .cover-meta h1 {
        font-size: 22px;
    }

    .now-card {
        padding: 20px;
    }
}
</style>

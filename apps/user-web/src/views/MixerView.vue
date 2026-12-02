<template>
    <div class="mixer-page">
        <header class="mixer-top">
            <div class="row gap-12">
                <button class="round-btn" @click="router.push('/sounds')">
                    <AppIcon name="left" :size="18" />
                </button>
                <div class="title-group">
                    <h1>声音混合</h1>
                    <p>最多同时混合 {{ MAX }} 条音轨 · 当前 {{ tracks.length }} 条 · 当前为模拟试听</p>
                </div>
            </div>
            <div class="save-group">
                <input v-model="mixName" class="name-input" maxlength="20" placeholder="给这个声场起个名字…" />
                <button class="ghost-btn" @click="resetTracks">
                    <AppIcon name="refresh" :size="15" />重置
                </button>
                <button class="primary-btn" :disabled="saving" @click="saveMix">
                    <AppIcon name="check" :size="15" />{{ saving ? '保存中…' : '保存为我的预设' }}
                </button>
            </div>
        </header>

        <div v-if="loading" class="mixer-loading">
            <span class="loading-core"><AppIcon name="wave" :size="26" /></span>
            <p>正在载入声场…</p>
        </div>

        <div v-else class="mixer-body">
            <aside class="panel tracks-panel">
                <div class="panel-head">
                    <strong>音轨列表</strong>
                    <span>已启用 {{ tracks.length }} / {{ MAX }} 条</span>
                </div>

                <div v-if="tracks.length === 0" class="dark-empty">
                    <AppIcon name="wave" :size="22" class="dim-icon" />
                    <span>还没有音轨，从下方添加一个声音</span>
                </div>

                <div v-for="track in tracks" :key="track.soundId" class="track-row">
                    <span class="track-icon" :style="{ background: track.coverColor }">
                        <AppIcon name="wave" :size="16" />
                    </span>
                    <div class="track-body">
                        <div class="track-title-row">
                            <strong>{{ track.title }}</strong>
                            <span>{{ track.category }}</span>
                        </div>
                        <div class="slider-row">
                            <input
                                v-model.number="track.volume"
                                class="slider"
                                type="range"
                                min="0"
                                max="100"
                                :style="{ background: sliderStyle(track.volume) }"
                            />
                            <span class="volume">{{ track.volume }}%</span>
                        </div>
                    </div>
                    <button class="track-remove" title="移除音轨" @click="removeTrack(track)">
                        <AppIcon name="close" :size="15" />
                    </button>
                </div>

                <div class="add-row">
                    <select v-model.number="pendingSoundId" class="sound-select">
                        <option :value="0">选择一个声音添加…</option>
                        <option v-for="sound in addableSounds" :key="sound.id" :value="sound.id">
                            {{ sound.title }} · {{ sound.category }}
                        </option>
                    </select>
                    <button class="add-btn" @click="addTrack">
                        <AppIcon name="plus" :size="14" />添加
                    </button>
                </div>

                <p class="dark-tip">
                    <AppIcon name="help" :size="13" />
                    同时最多混合 {{ MAX }} 种声音，达到上限后需先移除已有音轨。
                </p>
            </aside>

            <section class="panel stage-panel">
                <div class="stage" :class="{ playing }">
                    <div class="ring ring-outer" />
                    <div class="ring ring-middle" />
                    <div class="ring ring-inner" />
                    <div class="core">
                        <AppIcon name="wave" :size="30" />
                    </div>
                    <div class="wave-bars">
                        <span
                            v-for="(height, index) in barHeights"
                            :key="index"
                            class="bar"
                            :style="{ height: `${height}px`, animationDelay: `${(index % 8) * 0.11}s` }"
                        />
                    </div>
                </div>

                <div class="stage-tags">
                    <span v-for="track in tracks" :key="track.soundId">{{ track.title }} {{ track.volume }}%</span>
                    <span v-if="tracks.length === 0" class="dim-text">等待添加音轨</span>
                </div>

                <div class="stage-controls">
                    <button class="ghost-pill" @click="cycleTimer">
                        <AppIcon name="clock" :size="15" />{{ timerLabel }}
                    </button>
                    <button class="play-big" @click="togglePlay">
                        <AppIcon :name="playing ? 'pause' : 'play'" :size="26" />
                    </button>
                    <button class="ghost-pill" @click="shareMix">
                        <AppIcon name="share" :size="15" />分享
                    </button>
                </div>

                <p class="stage-status">
                    {{ playing ? '正在模拟播放' : '已暂停' }} · 已持续 {{ formatTime(elapsed) }} / 时长不限
                </p>

                <p class="stage-note">
                    <AppIcon name="sparkle" :size="13" />
                    当前为可视化模拟，无真实音频输出；音量变化会实时反映在声波上。
                </p>
            </section>

            <aside class="panel preset-panel">
                <div class="panel-head">
                    <strong>我的预设</strong>
                    <span>{{ presets.length }} 个</span>
                </div>

                <div v-if="presets.length === 0" class="dark-empty">
                    <AppIcon name="moon" :size="22" class="dim-icon" />
                    <span>还没有保存的预设</span>
                </div>

                <button
                    v-for="preset in presets"
                    :key="preset.id"
                    class="preset-item"
                    :class="{ active: activePreset === preset.id }"
                    @click="loadPreset(preset)"
                >
                    <div class="preset-top">
                        <AppIcon name="moon" :size="15" :style="{ color: activePreset === preset.id ? '#A5A3F5' : '#6E6E73' }" />
                        <span v-if="activePreset === preset.id" class="preset-dot" />
                    </div>
                    <strong>{{ preset.name }}</strong>
                    <span>{{ presetSummary(preset) }}</span>
                </button>

                <p class="dark-tip">
                    <AppIcon name="sparkle" :size="13" />
                    点击预设即可载入音轨与音量；保存会记录当前全部音轨。
                </p>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const MAX = 5

const sounds = ref<any[]>([])
const presets = ref<any[]>([])
const tracks = ref<any[]>([])
const loading = ref(true)
const saving = ref(false)
const playing = ref(false)
const elapsed = ref(0)
const mixName = ref('')
const pendingSoundId = ref(0)
const activePreset = ref<number | null>(null)
const timerMinutes = ref(30)

let timer: number | undefined
let playToastShown = false

const addableSounds = computed(() =>
    sounds.value.filter((sound) => !tracks.value.some((track) => track.soundId === sound.id))
)

const averageVolume = computed(() => {
    if (tracks.value.length === 0) return 0
    return tracks.value.reduce((sum, track) => sum + Number(track.volume || 0), 0) / tracks.value.length
})

const baseBars = [10, 18, 26, 34, 22, 42, 30, 48, 20, 36, 26, 44, 16, 32, 40, 24, 46, 28, 38, 18, 30, 50, 22, 34, 42, 26, 36, 20, 44, 28, 32, 24, 40, 16, 38, 30, 46, 22, 34, 26]

const barHeights = computed(() => {
    const factor = tracks.value.length === 0 ? 0.25 : 0.35 + (averageVolume.value / 100) * 0.95
    return baseBars.map((base) => Math.max(4, Math.round(base * factor)))
})

const timerLabel = computed(() => (timerMinutes.value ? `定时 ${timerMinutes.value} 分钟` : '定时关闭'))

function sliderStyle(volume: number) {
    const value = Math.min(100, Math.max(0, Number(volume) || 0))
    return `linear-gradient(90deg, #5E5CE6 ${value}%, rgba(255,255,255,0.12) ${value}%)`
}

function formatTime(seconds: number) {
    const value = Math.max(0, Math.floor(seconds))
    return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}

function soundTitle(id: number) {
    return sounds.value.find((sound) => sound.id === id)?.title || `音轨 #${id}`
}

function parseTracks(value: string) {
    try {
        const list = JSON.parse(value || '[]')
        return Array.isArray(list) ? list : []
    } catch (error) {
        return []
    }
}

function presetSummary(preset: any) {
    const list = parseTracks(preset.tracks)
    if (list.length === 0) return '空预设'
    return list
        .slice(0, 3)
        .map((item: any) => `${soundTitle(item.soundId)} ${item.volume}%`)
        .join(' + ')
}

function buildDefaultTracks() {
    const volumes = [62, 38, 26]
    tracks.value = sounds.value.slice(0, 3).map((sound, index) => ({
        soundId: sound.id,
        title: sound.title,
        category: sound.category,
        coverColor: sound.coverColor,
        volume: volumes[index] ?? 40
    }))
}

function resetTracks() {
    playing.value = false
    elapsed.value = 0
    mixName.value = ''
    activePreset.value = null
    buildDefaultTracks()
    toast('已重置为默认声场')
}

function addTrack() {
    if (tracks.value.length >= MAX) {
        toast(`最多同时混合 ${MAX} 条音轨，请先移除一条`)
        return
    }
    if (!pendingSoundId.value) {
        toast('请先选择一个声音')
        return
    }
    const sound = sounds.value.find((item) => item.id === pendingSoundId.value)
    if (!sound) {
        toast.error('声音不存在，请刷新后重试')
        return
    }
    tracks.value.push({
        soundId: sound.id,
        title: sound.title,
        category: sound.category,
        coverColor: sound.coverColor,
        volume: 50
    })
    pendingSoundId.value = 0
    activePreset.value = null
    toast.success(`已添加音轨「${sound.title}」`)
}

function removeTrack(track: any) {
    tracks.value = tracks.value.filter((item) => item.soundId !== track.soundId)
    activePreset.value = null
    if (tracks.value.length === 0) playing.value = false
    toast(`已移除音轨「${track.title}」`)
}

function loadPreset(preset: any) {
    const list = parseTracks(preset.tracks)
    const next: any[] = []
    list.forEach((item: any) => {
        const sound = sounds.value.find((row) => row.id === item.soundId)
        if (!sound) return
        next.push({
            soundId: sound.id,
            title: sound.title,
            category: sound.category,
            coverColor: sound.coverColor,
            volume: Math.min(100, Math.max(0, Number(item.volume) || 0))
        })
    })
    if (next.length === 0) {
        toast('该预设没有可用的音轨')
        return
    }
    tracks.value = next.slice(0, MAX)
    mixName.value = preset.name || ''
    activePreset.value = preset.id
    elapsed.value = 0
    toast.success(`已载入预设「${preset.name}」`)
}

function togglePlay() {
    if (tracks.value.length === 0) {
        toast('请先添加至少一条音轨')
        return
    }
    playing.value = !playing.value
    if (playing.value && !playToastShown) {
        playToastShown = true
        toast('当前为模拟试听，暂无真实音频输出')
    }
}

function cycleTimer() {
    timerMinutes.value = timerMinutes.value === 30 ? 60 : timerMinutes.value === 60 ? 0 : 30
    toast(timerMinutes.value ? `将在 ${timerMinutes.value} 分钟后自动停止` : '已关闭定时停止')
}

function shareMix() {
    const url = window.location.href
    if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => toast.success('混合器链接已复制')).catch(() => toast(url))
    } else {
        toast(url)
    }
}

async function saveMix() {
    const name = mixName.value.trim()
    if (!name) {
        toast('先给这个声场起个名字')
        return
    }
    if (tracks.value.length === 0) {
        toast('至少添加一条音轨再保存')
        return
    }
    saving.value = true
    try {
        const payload = JSON.stringify(tracks.value.map((track) => ({ soundId: track.soundId, volume: track.volume })))
        await contentApi.saveMix(name, payload)
        toast.success(`预设「${name}」已保存`)
        mixName.value = ''
        activePreset.value = null
        await loadPresets()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        saving.value = false
    }
}

async function loadPresets() {
    const data: any = await contentApi.mixes()
    presets.value = Array.isArray(data) ? data : []
}

async function load() {
    loading.value = true
    try {
        const [soundList] = await Promise.all([contentApi.sounds({ sort: 'hot' })])
        sounds.value = Array.isArray(soundList) ? soundList : []
        buildDefaultTracks()
        await loadPresets()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(() => {
    load()
    timer = window.setInterval(() => {
        if (playing.value) elapsed.value += 1
    }, 1000)
})

onBeforeUnmount(() => {
    window.clearInterval(timer)
})
</script>

<style scoped>
.mixer-page {
    min-height: calc(100vh - var(--topbar-height));
    background: #0B0B10;
    color: #fff;
    padding: 32px 40px 48px;
}

.mixer-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    padding-bottom: 28px;
    flex-wrap: wrap;
}

.round-btn {
    width: 36px;
    height: 36px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.round-btn:hover {
    background: rgba(255, 255, 255, 0.06);
}

.title-group h1 {
    font-size: 18px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.title-group p {
    margin-top: 2px;
    color: #6E6E73;
    font-size: 11px;
}

.save-group {
    display: flex;
    align-items: center;
    gap: 12px;
}

.name-input {
    width: 220px;
    height: 36px;
    padding: 0 14px;
    border-radius: 10px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    background: rgba(255, 255, 255, 0.04);
    color: #fff;
    font-size: 13px;
    outline: none;
}

.name-input::placeholder {
    color: #48484A;
}

.name-input:focus {
    border-color: var(--brand);
}

.ghost-btn {
    height: 36px;
    padding: 0 16px;
    border-radius: 10px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    color: #C7C7CC;
    font-size: 13px;
    display: inline-flex;
    align-items: center;
    gap: 6px;
}

.ghost-btn:hover {
    background: rgba(255, 255, 255, 0.05);
}

.primary-btn {
    height: 36px;
    padding: 0 16px;
    border-radius: 10px;
    background: var(--brand);
    color: #fff;
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 6px;
}

.primary-btn:hover {
    background: #6D6BF0;
}

.primary-btn[disabled] {
    opacity: 0.6;
    cursor: not-allowed;
}

.mixer-loading {
    min-height: 420px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    color: #6E6E73;
    font-size: 12px;
}

.loading-core {
    width: 64px;
    height: 64px;
    border-radius: 999px;
    border: 1px solid rgba(94, 92, 230, 0.5);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #A5A3F5;
    animation: pulse 1.6s ease-in-out infinite;
}

@keyframes pulse {
    0%, 100% { transform: scale(0.94); opacity: 0.7; }
    50% { transform: scale(1.04); opacity: 1; }
}

.mixer-body {
    display: grid;
    grid-template-columns: 380px minmax(0, 1fr) 320px;
    gap: 20px;
    align-items: start;
}

.panel {
    background: rgba(255, 255, 255, 0.04);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 20px;
    padding: 21px 25px;
    min-width: 0;
}

.panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding-bottom: 14px;
}

.panel-head strong {
    font-size: 14px;
    font-weight: 600;
}

.panel-head span {
    color: #6E6E73;
    font-size: 11px;
}

.dark-empty {
    padding: 32px 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    color: #6E6E73;
    font-size: 12px;
    text-align: center;
}

.dim-icon {
    color: #48484A;
}

.track-row {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 16px 0;
    border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.track-icon {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.track-body {
    flex: 1;
    min-width: 0;
}

.track-title-row {
    display: flex;
    align-items: baseline;
    gap: 8px;
}

.track-title-row strong {
    font-size: 13px;
    font-weight: 600;
}

.track-title-row span {
    color: #6E6E73;
    font-size: 10px;
}

.slider-row {
    margin-top: 10px;
    display: flex;
    align-items: center;
    gap: 12px;
}

.slider {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    -webkit-appearance: none;
    appearance: none;
    outline: none;
}

.slider::-webkit-slider-thumb {
    -webkit-appearance: none;
    appearance: none;
    width: 14px;
    height: 14px;
    border-radius: 999px;
    background: #fff;
    border: 2px solid #5E5CE6;
    cursor: pointer;
}

.slider::-moz-range-thumb {
    width: 12px;
    height: 12px;
    border-radius: 999px;
    background: #fff;
    border: 2px solid #5E5CE6;
    cursor: pointer;
}

.volume {
    width: 38px;
    text-align: right;
    color: #C7C7CC;
    font-size: 11px;
}

.track-remove {
    width: 26px;
    height: 26px;
    border-radius: 999px;
    color: #6E6E73;
    display: flex;
    align-items: center;
    justify-content: center;
}

.track-remove:hover {
    background: rgba(255, 59, 48, 0.14);
    color: #FF6B6B;
}

.add-row {
    margin-top: 14px;
    display: flex;
    gap: 10px;
}

.sound-select {
    flex: 1;
    min-width: 0;
    height: 38px;
    padding: 0 12px;
    border-radius: 10px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    background: #15151C;
    color: #C7C7CC;
    font-size: 12px;
    outline: none;
}

.sound-select option {
    background: #15151C;
    color: #C7C7CC;
}

.add-btn {
    height: 38px;
    padding: 0 14px;
    border-radius: 10px;
    background: rgba(94, 92, 230, 0.18);
    border: 1px solid rgba(94, 92, 230, 0.45);
    color: #A5A3F5;
    font-size: 12px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    flex-shrink: 0;
}

.add-btn:hover {
    background: rgba(94, 92, 230, 0.3);
}

.dark-tip {
    margin-top: 16px;
    display: flex;
    gap: 8px;
    color: #6E6E73;
    font-size: 11px;
    line-height: 1.6;
}

.stage-panel {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 28px 24px;
}

.stage {
    position: relative;
    width: 340px;
    max-width: 100%;
    height: 320px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.ring {
    position: absolute;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.1);
}

.ring-outer {
    width: 300px;
    height: 300px;
}

.ring-middle {
    width: 224px;
    height: 224px;
    border-color: rgba(94, 92, 230, 0.4);
}

.ring-inner {
    width: 148px;
    height: 148px;
    border-color: rgba(94, 92, 230, 0.55);
}

.stage.playing .ring-middle {
    animation: ring-pulse 3.2s ease-in-out infinite;
}

.stage.playing .ring-inner {
    animation: ring-pulse 3.2s ease-in-out infinite 0.5s;
}

@keyframes ring-pulse {
    0%, 100% { transform: scale(1); opacity: 0.7; }
    50% { transform: scale(1.06); opacity: 1; }
}

.core {
    position: relative;
    z-index: 2;
    width: 76px;
    height: 76px;
    border-radius: 999px;
    background: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    box-shadow: 0 0 40px rgba(94, 92, 230, 0.45);
}

.stage.playing .core {
    animation: core-glow 2.4s ease-in-out infinite;
}

@keyframes core-glow {
    0%, 100% { box-shadow: 0 0 24px rgba(94, 92, 230, 0.35); }
    50% { box-shadow: 0 0 52px rgba(94, 92, 230, 0.7); }
}

.wave-bars {
    position: absolute;
    bottom: 0;
    left: 50%;
    transform: translateX(-50%);
    width: 230px;
    height: 54px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 3px;
    z-index: 1;
}

.bar {
    width: 3px;
    border-radius: 999px;
    background: linear-gradient(180deg, #A5A3F5, #5E5CE6);
    opacity: 0.55;
    transform-origin: bottom;
    transition: height 0.3s ease;
}

.stage.playing .bar {
    opacity: 1;
    animation: bar-wave 1.5s ease-in-out infinite alternate;
}

@keyframes bar-wave {
    from { transform: scaleY(0.55); }
    to { transform: scaleY(1.05); }
}

.stage-tags {
    margin-top: 12px;
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;
}

.stage-tags span {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid rgba(165, 163, 245, 0.22);
    color: #A5A3F5;
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.stage-tags .dim-text {
    border-color: rgba(255, 255, 255, 0.12);
    color: #6E6E73;
}

.stage-controls {
    margin-top: 24px;
    display: flex;
    align-items: center;
    gap: 22px;
}

.ghost-pill {
    height: 36px;
    padding: 0 16px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    color: #C7C7CC;
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 6px;
}

.ghost-pill:hover {
    background: rgba(255, 255, 255, 0.05);
}

.play-big {
    width: 62px;
    height: 62px;
    border-radius: 999px;
    background: #fff;
    color: #0B0B10;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: transform 0.15s;
}

.play-big:hover {
    transform: scale(1.04);
}

.stage-status {
    margin-top: 14px;
    color: #6E6E73;
    font-size: 11px;
}

.stage-note {
    margin-top: 18px;
    padding: 10px 12px;
    border-radius: 10px;
    border: 1px solid rgba(255, 255, 255, 0.08);
    color: #6E6E73;
    font-size: 10px;
    line-height: 1.6;
    display: flex;
    gap: 8px;
    align-items: flex-start;
}

.preset-panel {
    display: flex;
    flex-direction: column;
}

.preset-item {
    width: 100%;
    text-align: left;
    padding: 13px 16px;
    border-radius: 14px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.03);
    margin-bottom: 10px;
    display: flex;
    flex-direction: column;
    gap: 3px;
    transition: border-color 0.15s, background 0.15s;
}

.preset-item:hover {
    border-color: rgba(165, 163, 245, 0.5);
}

.preset-item.active {
    border-color: var(--brand);
    background: rgba(94, 92, 230, 0.1);
}

.preset-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.preset-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: var(--brand);
}

.preset-item strong {
    margin-top: 4px;
    font-size: 12px;
    font-weight: 600;
}

.preset-item > span {
    color: #6E6E73;
    font-size: 10px;
    line-height: 1.5;
}

@media (max-width: 1360px) {
    .mixer-page {
        padding: 28px 28px 40px;
    }

    .mixer-body {
        grid-template-columns: 340px minmax(0, 1fr) 290px;
    }

    .stage {
        height: 300px;
    }
}
</style>

import { reactive } from 'vue'

/**
 * 全局唯一音频播放器
 * 整个应用只创建一个 Audio 实例，避免多个页面各自持有播放器导致「暂停了还在响」。
 */
export const playerState = reactive({
    soundId: null as number | null,
    playing: false,
    currentTime: 0,
    duration: 0,
    volume: 0.7,
    muted: false
})

let element: HTMLAudioElement | null = null

/**
 * 所有创建过的 Audio 实例都登记到 window 上。
 * 这样即使开发时热更新生成了新的模块实例，新代码也能暂停旧的音频，
 * 避免出现「页面上没人点，但有旧实例在后台发声」。
 */
const registry: Set<HTMLAudioElement> =
    (window as any).__sleepAudioRegistry || ((window as any).__sleepAudioRegistry = new Set<HTMLAudioElement>())

/**
 * 开发环境热更新可能在旧模块实例里遗留仍在播放的 Audio（旧实例无法被新代码拿到）。
 * 升级到带实例登记的版本后，每个标签页自动刷新一次，彻底清掉历史实例。
 */
if (import.meta.env.DEV) {
    try {
        const cleanupKey = '__sleep_audio_cleanup_v2'
        if (!sessionStorage.getItem(cleanupKey)) {
            sessionStorage.setItem(cleanupKey, '1')
            window.location.reload()
        }
    } catch {
        // sessionStorage 不可用则跳过，不影响正常使用
    }
}

/** 用户是否希望播放：用于拦截「暂停后仍在加载的 play() 又自动响起」 */
let playIntent = false

function ensureElement(): HTMLAudioElement {
    if (element) {
        return element
    }
    const audio = new Audio()
    audio.preload = 'auto'
    audio.loop = true
    audio.volume = playerState.volume
    audio.muted = playerState.muted
    audio.addEventListener('play', () => {
        if (!playIntent) {
            audio.pause()
            return
        }
        playerState.playing = true
    })
    audio.addEventListener('pause', () => {
        playerState.playing = false
    })
    audio.addEventListener('timeupdate', () => {
        playerState.currentTime = audio.currentTime
    })
    audio.addEventListener('loadedmetadata', () => {
        playerState.duration = Number.isFinite(audio.duration) ? audio.duration : 0
    })
    audio.addEventListener('error', () => {
        playIntent = false
        playerState.playing = false
    })
    registry.add(audio)
    element = audio
    return audio
}

function fail() {
    playIntent = false
    playerState.playing = false
}

/** 真正开始播放；若期间用户已暂停，等 play() 完成后再补一次暂停 */
function startPlayback(audio: HTMLAudioElement) {
    playIntent = true
    audio
        .play()
        .then(() => {
            if (!playIntent) {
                audio.pause()
            }
        })
        .catch(fail)
}

/** 播放指定声音；切换到其他声音时会从头开始 */
export function playTrack(id: number, url: string) {
    const audio = ensureElement()
    // 确保任何历史实例都不会同时发声
    registry.forEach((item) => {
        if (item !== audio) {
            item.pause()
        }
    })
    if (playerState.soundId !== id) {
        playIntent = false
        audio.pause()
        playerState.soundId = id
        audio.src = url
        audio.currentTime = 0
        playerState.currentTime = 0
        playerState.duration = 0
    }
    startPlayback(audio)
}

/** 播放 / 暂停切换（250ms 内重复点击忽略，避免一次操作被触发两次） */
let lastToggleAt = 0

export function toggleTrack() {
    if (playerState.soundId === null) {
        return
    }
    const now = Date.now()
    if (now - lastToggleAt < 250) {
        return
    }
    lastToggleAt = now
    const audio = ensureElement()
    if (audio.paused && !playIntent) {
        startPlayback(audio)
    } else {
        pauseTrack()
    }
}

/** 暂停当前声音，保留进度；同时兜底暂停所有历史实例 */
export function pauseTrack() {
    playIntent = false
    lastToggleAt = Date.now()
    registry.forEach((audio) => {
        try {
            audio.pause()
        } catch {
            // ignore
        }
    })
}

/** 停止并清空当前声音 */
export function stopTrack() {
    playIntent = false
    if (element) {
        element.pause()
        element.currentTime = 0
    }
    playerState.soundId = null
    playerState.playing = false
    playerState.currentTime = 0
    playerState.duration = 0
}

/** 暂停所有创建过的音频实例（含开发热更新遗留的旧实例） */
export function stopAllAudio() {
    playIntent = false
    registry.forEach((audio) => {
        try {
            audio.pause()
        } catch {
            // 忽略个别元素已被释放的情况
        }
    })
}

/** 按比例跳转进度（0 ~ 1） */
export function seekTrack(ratio: number) {
    if (!element || !playerState.duration) {
        return
    }
    const safeRatio = Math.min(1, Math.max(0, ratio))
    element.currentTime = safeRatio * playerState.duration
    playerState.currentTime = element.currentTime
}

export function setTrackVolume(volume: number) {
    playerState.volume = volume
    if (element) {
        element.volume = volume
    }
}

export function setTrackMuted(muted: boolean) {
    playerState.muted = muted
    if (element) {
        element.muted = muted
    }
}

export function setTrackLoop(loop: boolean) {
    if (element) {
        element.loop = loop
    }
}

export function setTrackRate(rate: number) {
    if (element) {
        element.playbackRate = rate
    }
}

// 开发环境下热更新替换本模块前，先把旧实例停掉，避免残留音频继续播放
if (import.meta.hot) {
    import.meta.hot.dispose(() => {
        playIntent = false
        registry.forEach((audio) => {
            try {
                audio.pause()
            } catch {
                // ignore
            }
        })
    })
}

/**
 * 生成可循环播放的环境音 WAV（16-bit 单声道 22050Hz）
 * 运行：node scratch/gen-ambient-audio.mjs
 */
import fs from 'node:fs'
import path from 'node:path'

const SR = 22050
const LOOP = 16
const FADE = 2
const TOTAL = LOOP + FADE
const OUT_DIR = path.resolve('apps/user-web/public/audio')

function mulberry32(seed) {
    return function () {
        seed |= 0
        seed = (seed + 0x6d2b79f5) | 0
        let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296
    }
}

const TAU = Math.PI * 2

function makeLowpass(freq) {
    const dt = 1 / SR
    const rc = 1 / (TAU * freq)
    const a = dt / (dt + rc)
    let y = 0
    return (x) => {
        y += a * (x - y)
        return y
    }
}

function makeHighpass(freq) {
    const low = makeLowpass(freq)
    return (x) => x - low(x)
}

function makeBandpass(freq, q) {
    const w0 = (TAU * freq) / SR
    const alpha = Math.sin(w0) / (2 * q)
    const b0 = alpha
    const b2 = -alpha
    const a0 = 1 + alpha
    const a1 = -2 * Math.cos(w0)
    const a2 = 1 - alpha
    let x1 = 0
    let x2 = 0
    let y1 = 0
    let y2 = 0
    return (x) => {
        const y = (b0 * x + b2 * x2 - a1 * y1 - a2 * y2) / a0
        x2 = x1
        x1 = x
        y2 = y1
        y1 = y
        return y
    }
}

function makePink(rng) {
    let b0 = 0
    let b1 = 0
    let b2 = 0
    let b3 = 0
    let b4 = 0
    let b5 = 0
    let b6 = 0
    return () => {
        const white = rng() * 2 - 1
        b0 = 0.99886 * b0 + white * 0.0555179
        b1 = 0.99332 * b1 + white * 0.0750759
        b2 = 0.969 * b2 + white * 0.153852
        b3 = 0.8665 * b3 + white * 0.3104856
        b4 = 0.55 * b4 + white * 0.5329522
        b5 = -0.7616 * b5 - white * 0.016898
        const out = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
        b6 = white * 0.115926
        return out * 0.11
    }
}

function makeBrown(rng) {
    let last = 0
    return () => {
        const white = rng() * 2 - 1
        last = (last + 0.02 * white) / 1.02
        return last * 3.5
    }
}

function buffer() {
    return new Float32Array(Math.round(TOTAL * SR))
}

/** 雨声：稳定雨幕 + 随机雨滴 */
function genRain(rng, intensity = 1) {
    const out = buffer()
    const pink = makePink(rng)
    const high = makeHighpass(600)
    const low = makeLowpass(260)
    for (let i = 0; i < out.length; i++) {
        const s = pink()
        out[i] = (high(s) * 0.6 + low(s) * 0.3) * intensity
    }
    let t = 0.02
    while (t < TOTAL) {
        t += 0.01 + rng() * 0.04
        const start = Math.floor(t * SR)
        const freq = 1600 + rng() * 3200
        const decay = (0.02 + rng() * 0.05) * SR
        const amp = (0.02 + rng() * 0.08) * intensity
        const length = Math.floor(decay * 3)
        for (let j = 0; j < length && start + j < out.length; j++) {
            out[start + j] += Math.sin((TAU * freq * j) / SR) * Math.exp(-j / decay) * amp
        }
    }
    return out
}

/** 城市夜雨：雨声 + 低频车流 */
function genCityRain(rng) {
    const out = genRain(rng, 0.8)
    const pink = makePink(rng)
    const low = makeLowpass(110)
    for (let i = 0; i < out.length; i++) {
        out[i] += low(pink()) * 1.6
    }
    let t = 1.5
    while (t < TOTAL) {
        const start = Math.floor(t * SR)
        const dur = (2 + rng() * 2.5) * SR
        for (let j = 0; j < dur && start + j < out.length; j++) {
            const p = j / dur
            const env = Math.sin(Math.PI * p) ** 2
            out[start + j] += (rng() * 2 - 1) * 0.05 * env
        }
        t += 3 + rng() * 4
    }
    return out
}

/** 海浪：棕噪叠加缓慢潮汐包络 */
function genOcean(rng) {
    const out = buffer()
    const brown = makeBrown(rng)
    const pink = makePink(rng)
    const low = makeLowpass(220)
    const washHigh = makeHighpass(700)
    for (let i = 0; i < out.length; i++) {
        const t = i / SR
        const swell = 0.5 + 0.3 * Math.sin(TAU * 0.075 * t) + 0.2 * Math.sin(TAU * 0.031 * t + 1.2)
        const wash = Math.max(0, Math.sin(TAU * 0.075 * t - 0.6)) ** 4
        const s = pink()
        out[i] = low(brown()) * swell * 0.75 + washHigh(s) * wash * 0.35
    }
    return out
}

/** 森林：风声 + 虫鸣 */
function genForest(rng) {
    const out = buffer()
    const pink = makePink(rng)
    const low = makeLowpass(650)
    for (let i = 0; i < out.length; i++) {
        const t = i / SR
        const gust = 0.6 + 0.4 * Math.sin(TAU * 0.043 * t + 0.4)
        out[i] = low(pink()) * 0.9 * gust
    }
    let t = 0.4
    while (t < TOTAL) {
        const start = Math.floor(t * SR)
        const length = Math.floor(0.42 * SR)
        const freq = 4000 + rng() * 900
        for (let j = 0; j < length && start + j < out.length; j++) {
            const p = j / length
            const tremolo = 0.5 - 0.5 * Math.cos(TAU * 26 * (j / SR))
            const env = Math.sin(Math.PI * p) ** 2 * tremolo
            out[start + j] += Math.sin((TAU * freq * j) / SR) * env * 0.022
        }
        t += 0.55 + rng() * 0.9
    }
    let b = 1.2
    while (b < TOTAL) {
        const start = Math.floor(b * SR)
        const base = 2200 + rng() * 900
        const length = Math.floor(0.12 * SR)
        for (let j = 0; j < length && start + j < out.length; j++) {
            const p = j / length
            const freq = base + (p * 900)
            out[start + j] += Math.sin((TAU * freq * j) / SR) * Math.sin(Math.PI * p) ** 2 * 0.028
        }
        b += 2.4 + rng() * 3.2
    }
    return out
}

/** 壁炉：低频轰鸣 + 爆裂声 */
function genFire(rng) {
    const out = buffer()
    const brown = makeBrown(rng)
    const pink = makePink(rng)
    const low = makeLowpass(260)
    const mid = makeLowpass(950)
    for (let i = 0; i < out.length; i++) {
        out[i] = low(brown()) * 0.5 + mid(pink()) * 0.35
    }
    let t = 0.02
    while (t < TOTAL) {
        t += 0.02 + rng() * 0.13
        const start = Math.floor(t * SR)
        const freq = 420 + rng() * 1500
        const decay = (0.006 + rng() * 0.028) * SR
        const amp = 0.04 + rng() * 0.22
        const length = Math.floor(decay * 4)
        for (let j = 0; j < length && start + j < out.length; j++) {
            out[start + j] += Math.sin((TAU * freq * j) / SR) * Math.exp(-j / decay) * amp
        }
    }
    return out
}

/** 溪流与湖水：带通水声 + 气泡 */
function genWater(rng) {
    const out = buffer()
    const white = () => rng() * 2 - 1
    const band = makeBandpass(1300, 0.8)
    const pink = makePink(rng)
    const low = makeLowpass(700)
    for (let i = 0; i < out.length; i++) {
        out[i] = band(white()) * 0.4 + low(pink()) * 0.55
    }
    let t = 0.05
    while (t < TOTAL) {
        t += 0.03 + rng() * 0.12
        const start = Math.floor(t * SR)
        const base = 520 + rng() * 420
        const length = Math.floor((0.04 + rng() * 0.05) * SR)
        const amp = 0.02 + rng() * 0.05
        for (let j = 0; j < length && start + j < out.length; j++) {
            const p = j / length
            const freq = base + p * 380
            out[start + j] += Math.sin((TAU * freq * j) / SR) * Math.sin(Math.PI * p) * amp
        }
    }
    return out
}

/** 月光钢琴：稀疏五声音阶 + 回声 */
function genPiano(rng) {
    const out = buffer()
    const notes = [110, 130.81, 146.83, 164.81, 196, 220, 261.63, 293.66, 329.63]
    let t = 0.3
    while (t < TOTAL) {
        const start = Math.floor(t * SR)
        const freq = notes[Math.floor(rng() * notes.length)]
        const amp = 0.07 + rng() * 0.1
        const tau = (1.4 + rng() * 1.4) * SR
        const length = Math.floor(tau * 3)
        for (let j = 0; j < length && start + j < out.length; j++) {
            const env = Math.min(1, j / (0.008 * SR)) * Math.exp(-j / tau)
            const s =
                Math.sin((TAU * freq * j) / SR) +
                0.34 * Math.sin((TAU * freq * 2 * j) / SR) +
                0.12 * Math.sin((TAU * freq * 3 * j) / SR) +
                0.05 * Math.sin((TAU * freq * 4.02 * j) / SR)
            out[start + j] += s * env * amp
        }
        t += 1.1 + rng() * 1.5
    }
    // 简易延时回声
    const delay = Math.floor(0.42 * SR)
    for (let i = delay; i < out.length; i++) {
        out[i] += out[i - delay] * 0.24
    }
    return out
}

/** 风铃：金属泛音 */
function genChimes(rng) {
    const out = buffer()
    const bells = [523.25, 659.25, 783.99, 1046.5]
    let t = 0.4
    while (t < TOTAL) {
        const start = Math.floor(t * SR)
        const freq = bells[Math.floor(rng() * bells.length)]
        const amp = 0.05 + rng() * 0.06
        const partials = [
            [1, 1, 1.6],
            [2.01, 0.5, 1.1],
            [2.76, 0.3, 0.8],
            [4.07, 0.14, 0.5]
        ]
        for (let j = 0; j < 3.2 * SR && start + j < out.length; j++) {
            let s = 0
            for (const [ratio, level, tau] of partials) {
                s += Math.sin((TAU * freq * ratio * j) / SR) * level * Math.exp(-j / (tau * SR))
            }
            out[start + j] += s * Math.min(1, j / (0.004 * SR)) * amp
        }
        t += 1.1 + rng() * 1.8
    }
    const delay = Math.floor(0.33 * SR)
    for (let i = delay; i < out.length; i++) {
        out[i] += out[i - delay] * 0.3
    }
    return out
}

/** 粉色噪音 */
function genPinkNoise(rng) {
    const out = buffer()
    const pink = makePink(rng)
    const low = makeLowpass(5200)
    for (let i = 0; i < out.length; i++) {
        out[i] = low(pink()) * 1.2
    }
    return out
}

/** 低频铺底 / 深海 */
function genDrone(rng) {
    const out = buffer()
    const pink = makePink(rng)
    const low = makeLowpass(190)
    for (let i = 0; i < out.length; i++) {
        const t = i / SR
        const mod = 0.65 + 0.35 * Math.sin(TAU * 0.031 * t)
        const pad =
            Math.sin(TAU * 55 * t) * 0.28 +
            Math.sin(TAU * 82.5 * t + 0.8) * 0.16 +
            Math.sin(TAU * 110 * t + 2.1) * 0.1 +
            Math.sin(TAU * 164.81 * t + 1.1) * 0.04
        out[i] = pad * mod + low(pink()) * 0.35
    }
    return out
}

/** 呼吸引导：4-7-8 的呼吸起伏噪声 */
function genBreath(rng) {
    const out = buffer()
    const pink = makePink(rng)
    const band = makeBandpass(650, 0.7)
    const inhale = 4
    const hold = 7
    const exhale = 5
    for (let i = 0; i < out.length; i++) {
        const t = i / SR
        const p = t % (inhale + hold + exhale)
        let env = 0
        if (p < inhale) {
            env = Math.sin((Math.PI / 2) * (p / inhale))
        } else if (p < inhale + hold) {
            env = 1 - (p - inhale) / hold * 0.35
        } else {
            env = Math.max(0, 0.65 * (1 - (p - inhale - hold) / exhale))
        }
        out[i] = band(pink()) * env * 0.9 + Math.sin(TAU * 65.4 * t) * 0.02 * env
    }
    return out
}

function crossfadeLoop(x) {
    const loopSamples = Math.round(LOOP * SR)
    const fadeSamples = Math.round(FADE * SR)
    const out = new Float32Array(loopSamples)
    for (let i = 0; i < loopSamples; i++) {
        if (i < fadeSamples) {
            const theta = (i / fadeSamples) * (Math.PI / 2)
            out[i] = x[i] * Math.sin(theta) + x[loopSamples + i] * Math.cos(theta)
        } else {
            out[i] = x[i]
        }
    }
    return out
}

function normalize(samples, targetRms = 0.13) {
    let sum = 0
    for (let i = 0; i < samples.length; i++) sum += samples[i] * samples[i]
    const rms = Math.sqrt(sum / samples.length) || 1
    let gain = targetRms / rms
    let peak = 0
    for (let i = 0; i < samples.length; i++) peak = Math.max(peak, Math.abs(samples[i] * gain))
    if (peak > 0.9) gain *= 0.9 / peak
    for (let i = 0; i < samples.length; i++) samples[i] *= gain
    return samples
}

function writeWav(file, samples) {
    const dataSize = samples.length * 2
    const buf = Buffer.alloc(44 + dataSize)
    buf.write('RIFF', 0)
    buf.writeUInt32LE(36 + dataSize, 4)
    buf.write('WAVE', 8)
    buf.write('fmt ', 12)
    buf.writeUInt32LE(16, 16)
    buf.writeUInt16LE(1, 20)
    buf.writeUInt16LE(1, 22)
    buf.writeUInt32LE(SR, 24)
    buf.writeUInt32LE(SR * 2, 28)
    buf.writeUInt16LE(2, 32)
    buf.writeUInt16LE(16, 34)
    buf.write('data', 36)
    buf.writeUInt32LE(dataSize, 40)
    for (let i = 0; i < samples.length; i++) {
        const v = Math.max(-1, Math.min(1, samples[i]))
        buf.writeInt16LE(Math.round(v * 32767), 44 + i * 2)
    }
    fs.writeFileSync(file, buf)
}

const tracks = {
    rain: genRain,
    'city-rain': genCityRain,
    ocean: genOcean,
    forest: genForest,
    fire: genFire,
    water: genWater,
    piano: genPiano,
    chimes: genChimes,
    pink: genPinkNoise,
    drone: genDrone,
    breath: genBreath
}

fs.mkdirSync(OUT_DIR, { recursive: true })
for (const [name, generator] of Object.entries(tracks)) {
    const rng = mulberry32(name.split('').reduce((acc, ch) => acc + ch.charCodeAt(0), 17))
    const samples = normalize(crossfadeLoop(generator(rng)))
    const file = path.join(OUT_DIR, `${name}.wav`)
    writeWav(file, samples)
    console.log(`generated ${name}.wav -> ${(fs.statSync(file).size / 1024).toFixed(0)} KB`)
}

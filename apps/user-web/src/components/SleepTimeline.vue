<template>
    <div class="timeline">
        <div class="timeline-body">
            <div class="axis-labels">
                <span>清醒</span>
                <span>浅睡</span>
                <span>深睡</span>
            </div>
            <svg :viewBox="`0 0 ${width} ${height}`" preserveAspectRatio="none" class="timeline-svg">
                <line
                    v-for="(line, index) in grid"
                    :key="index"
                    x1="0"
                    :x2="width"
                    :y1="line"
                    :y2="line"
                    stroke="#F2F2F7"
                    stroke-width="1"
                />
                <path :d="area" fill="url(#sleepGradient)" />
                <path :d="line" fill="none" stroke="#5E5CE6" stroke-width="2" stroke-linejoin="round" />
                <defs>
                    <linearGradient id="sleepGradient" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stop-color="#5E5CE6" stop-opacity="0.16" />
                        <stop offset="100%" stop-color="#5E5CE6" stop-opacity="0.02" />
                    </linearGradient>
                </defs>
            </svg>
        </div>
        <div class="time-axis">
            <span v-for="label in timeLabels" :key="label">{{ label }}</span>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
    bedTime: string
    wakeTime: string
    deep: number
    light: number
    rem: number
    awake: number
}>()

const width = 496
const height = 48
const levelY: Record<string, number> = { 清醒: 6, REM: 18, 浅睡: 28, 深睡: 40 }

const levels = computed(() => {
    const total = Math.max(1, props.deep + props.light + props.rem + props.awake)
    const plan = [
        ['浅睡', props.light * 0.34],
        ['深睡', props.deep * 0.55],
        ['浅睡', props.light * 0.16],
        ['REM', props.rem * 0.3],
        ['深睡', props.deep * 0.3],
        ['浅睡', props.light * 0.2],
        ['REM', props.rem * 0.42],
        ['清醒', props.awake * 0.55],
        ['浅睡', props.light * 0.2],
        ['REM', props.rem * 0.28],
        ['清醒', props.awake * 0.45],
        ['浅睡', props.light * 0.1],
        ['深睡', props.deep * 0.15]
    ]
    const sum = plan.reduce((acc, item) => acc + (item[1] as number), 0) || total
    let cursor = 0
    return plan.map((item) => {
        const ratio = (item[1] as number) / sum
        const start = cursor
        cursor += ratio
        return { level: item[0] as string, start, end: cursor }
    })
})

const points = computed(() => {
    const result: { x: number; y: number }[] = []
    for (const item of levels.value) {
        result.push({ x: item.start * width, y: levelY[item.level] })
        result.push({ x: item.end * width, y: levelY[item.level] })
    }
    return result
})

const line = computed(() => points.value.map((point, index) => `${index === 0 ? 'M' : 'L'} ${point.x.toFixed(1)} ${point.y}`).join(' '))
const area = computed(() => `${line.value} L ${width} ${height} L 0 ${height} Z`)
const grid = [10, 24, 40]
const timeLabels = computed(() => {
    const result = [props.bedTime]
    const bed = toMinutes(props.bedTime)
    const wake = toMinutes(props.wakeTime) <= bed ? toMinutes(props.wakeTime) + 1440 : toMinutes(props.wakeTime)
    const step = (wake - bed) / 3
    for (let i = 1; i <= 3; i++) {
        result.push(formatTime(bed + step * i))
    }
    return result
})

function toMinutes(time: string) {
    const [hour, minute] = time.split(':').map(Number)
    return hour * 60 + minute
}

function formatTime(minutes: number) {
    const value = Math.round(minutes) % 1440
    return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}
</script>

<style scoped>
.timeline {
    width: 100%;
}

.timeline-body {
    display: flex;
    gap: 8px;
}

.axis-labels {
    width: 18px;
    height: 48px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    font-size: 9px;
    color: var(--muted-2);
}

.timeline-svg {
    flex: 1;
    height: 56px;
}

.time-axis {
    display: flex;
    justify-content: space-between;
    margin-left: 26px;
    margin-top: 4px;
    font-size: 9px;
    color: var(--muted-2);
}
</style>

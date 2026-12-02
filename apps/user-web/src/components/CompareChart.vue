<template>
    <div class="compare-chart">
        <div class="chart-area">
            <div class="y-axis">
                <span v-for="tick in ticks" :key="tick.value">{{ tick.label }}</span>
            </div>
            <div class="plot">
                <svg :viewBox="`0 0 ${width} ${height}`" preserveAspectRatio="none" class="plot-svg">
                    <line
                        v-for="(line, index) in gridLines"
                        :key="index"
                        x1="0"
                        :x2="width"
                        :y1="line"
                        :y2="line"
                        :style="{ stroke: line === targetY ? 'var(--muted-2)' : 'var(--line-2)' }"
                        :stroke-dasharray="line === targetY ? '5 5' : undefined"
                        stroke-width="1"
                    />
                    <path :d="prevPath" fill="none" style="stroke: var(--muted-2)" stroke-width="2" stroke-linejoin="round" />
                    <path :d="areaPath" fill="url(#trendGradient)" stroke="none" />
                    <path :d="linePath" fill="none" style="stroke: var(--brand)" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round" />
                    <g v-for="(point, index) in points" :key="index">
                        <circle
                            :cx="point.x"
                            :cy="point.y"
                            :r="activeIndex === index ? 6 : showDots ? 4 : 2"
                            style="fill: var(--card); stroke: var(--brand)"
                            :stroke-width="activeIndex === index ? 3 : 2"
                        />
                    </g>
                    <line
                        v-if="activeIndex >= 0"
                        :x1="points[activeIndex]?.x"
                        :x2="points[activeIndex]?.x"
                        :y1="0"
                        :y2="height"
                        style="stroke: var(--brand)"
                        stroke-width="1"
                        stroke-dasharray="3 3"
                    />
                    <defs>
                        <linearGradient id="trendGradient" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" style="stop-color: var(--brand)" stop-opacity="0.16" />
                            <stop offset="100%" style="stop-color: var(--brand)" stop-opacity="0" />
                        </linearGradient>
                    </defs>
                </svg>
                <div class="hotspots">
                    <button
                        v-for="(point, index) in points"
                        :key="index"
                        class="hotspot"
                        @mouseenter="activeIndex = index"
                        @mouseleave="activeIndex = -1"
                    />
                </div>
                <div
                    v-if="activeItem"
                    class="tooltip"
                    :style="{ left: `${(points[activeIndex].x / width) * 100}%`, top: `${Math.max(0, points[activeIndex].y - 52)}px` }"
                >
                    <strong>{{ activeItem.display }}</strong>
                    <span>{{ activeItem.date }}</span>
                </div>
            </div>
        </div>
        <div class="x-axis">
            <span
                v-for="(item, index) in items"
                :key="index"
                :class="{ active: activeIndex === index, hidden: !showLabel(index) }"
            >
                {{ item.label }}
            </span>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

interface Item {
    label: string
    date: string
    value: number
    display: string
}

const props = withDefaults(
    defineProps<{
        items: Item[]
        previous?: number[]
        min: number
        max: number
        ticks: { value: number; label: string }[]
        target?: number
        height?: number
    }>(),
    { previous: () => [], height: 210 }
)

const width = 1000
const activeIndex = ref(-1)
const showDots = computed(() => props.items.length <= 10)

const innerHeight = computed(() => props.height)
const span = computed(() => Math.max(0.1, props.max - props.min))

function toY(value: number) {
    const ratio = (value - props.min) / span.value
    return Math.max(2, Math.min(props.height - 2, props.height - ratio * props.height))
}

function toX(index: number) {
    const count = Math.max(1, props.items.length - 1)
    return (width * index) / count
}

const points = computed(() => props.items.map((item, index) => ({ x: toX(index), y: toY(item.value) })))
const prevPoints = computed(() =>
    props.previous.map((value, index) => ({ x: toX(index), y: toY(value) }))
)

const linePath = computed(() => {
    const list = points.value
    if (!list.length) return ''
    let path = `M ${list[0].x} ${list[0].y}`
    for (let i = 1; i < list.length; i++) {
        const prev = list[i - 1]
        const current = list[i]
        const mid = (prev.x + current.x) / 2
        path += ` C ${mid} ${prev.y}, ${mid} ${current.y}, ${current.x} ${current.y}`
    }
    return path
})

const areaPath = computed(() => {
    const list = points.value
    if (!list.length) return ''
    return `${linePath.value} L ${list[list.length - 1].x} ${props.height} L ${list[0].x} ${props.height} Z`
})

const prevPath = computed(() => {
    const list = prevPoints.value
    if (!list.length) return ''
    return list.map((point, index) => `${index === 0 ? 'M' : 'L'} ${point.x} ${point.y}`).join(' ')
})

const gridLines = computed(() =>
    props.ticks.map((tick) => toY(tick.value))
)
const targetY = computed(() => (props.target ? toY(props.target) : -1))
const activeItem = computed(() => (activeIndex.value >= 0 ? props.items[activeIndex.value] : null))

function showLabel(index: number) {
    if (props.items.length <= 10) return true
    const step = Math.ceil(props.items.length / 7)
    return index % step === 0 || index === props.items.length - 1
}
</script>

<style scoped>
.compare-chart {
    width: 100%;
}

.chart-area {
    display: flex;
    gap: 10px;
    height: 220px;
}

.y-axis {
    width: 26px;
    height: 210px;
    display: flex;
    flex-direction: column-reverse;
    justify-content: space-between;
    padding-bottom: 2px;
}

.y-axis span {
    font-size: 10px;
    color: var(--muted-2);
    text-align: right;
}

.plot {
    position: relative;
    flex: 1;
    min-width: 0;
}

.plot-svg {
    width: 100%;
    height: 210px;
    display: block;
    overflow: visible;
}

.hotspots {
    position: absolute;
    inset: 0;
    display: flex;
}

.hotspot {
    flex: 1;
    height: 100%;
    background: transparent;
}

.tooltip {
    position: absolute;
    transform: translateX(-50%);
    width: 90px;
    height: 40px;
    border-radius: 8px;
    background: var(--ink);
    color: var(--bg);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
    pointer-events: none;
    z-index: 2;
}

.tooltip strong {
    font-size: 12px;
    font-weight: 600;
}

.tooltip span {
    font-size: 9px;
    color: var(--muted-2);
}

.x-axis {
    display: flex;
    justify-content: space-between;
    padding: 8px 2px 0 36px;
}

.x-axis span {
    font-size: 10px;
    color: var(--muted-2);
    text-align: center;
}

.x-axis span.hidden {
    visibility: hidden;
}

.x-axis span.active {
    color: var(--brand);
    font-weight: 600;
}
</style>

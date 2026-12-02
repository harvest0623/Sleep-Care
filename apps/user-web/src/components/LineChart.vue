<template>
    <div class="chart">
        <svg :viewBox="`0 0 ${width} ${height}`" preserveAspectRatio="none" class="chart-svg">
            <line
                v-for="(grid, index) in gridLines"
                :key="`g-${index}`"
                :x1="padLeft"
                :x2="width - padRight"
                :y1="grid.y"
                :y2="grid.y"
                :style="{ stroke: grid.dashed ? 'var(--muted-2)' : 'var(--line-2)' }"
                :stroke-dasharray="grid.dashed ? '4 4' : undefined"
                stroke-width="1"
            />
            <path :d="areaPath" fill="url(#areaGradient)" stroke="none" />
            <path :d="linePath" fill="none" stroke="#5E5CE6" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round" />
            <g v-for="(point, index) in points" :key="`p-${index}`">
                <circle
                    :cx="point.x"
                    :cy="point.y"
                    :r="hoverIndex === index ? 6 : 4.5"
                    style="fill: var(--card)"
                    stroke="#5E5CE6"
                    stroke-width="2"
                />
            </g>
            <defs>
                <linearGradient id="areaGradient" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stop-color="#5E5CE6" stop-opacity="0.14" />
                    <stop offset="100%" stop-color="#5E5CE6" stop-opacity="0" />
                </linearGradient>
            </defs>
        </svg>
        <div class="x-axis">
            <span
                v-for="(item, index) in data"
                :key="`x-${index}`"
                :class="{ active: hoverIndex === index }"
                @mouseenter="hoverIndex = index"
                @mouseleave="hoverIndex = -1"
            >
                {{ item.label }}
            </span>
        </div>
        <div
            v-if="hoverItem"
            class="tooltip"
            :style="{ left: `${tooltipLeft}px`, top: `${Math.max(4, tooltipTop - 46)}px` }"
        >
            {{ hoverItem.hours }} 小时
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

interface ChartItem {
    label: string
    hours: number
}

const props = withDefaults(
    defineProps<{ data: ChartItem[]; target?: number; height?: number }>(),
    { target: 7, height: 180 }
)
const width = 666
const padLeft = 12
const padRight = 12
const padTop = 18
const padBottom = 10
const hoverIndex = ref(-1)

const bounds = computed(() => {
    const values = props.data.map((item) => item.hours).filter((value) => value > 0)
    const max = Math.max(props.target, ...values, 8) + 0.6
    const min = Math.min(props.target, ...values, 4) - 0.6
    return { max, min }
})

const points = computed(() => {
    const count = Math.max(1, props.data.length - 1)
    const innerWidth = width - padLeft - padRight
    const innerHeight = props.height - padTop - padBottom
    return props.data.map((item, index) => {
        const x = padLeft + (innerWidth * index) / count
        const ratio = (item.hours - bounds.value.min) / (bounds.value.max - bounds.value.min)
        const y = padTop + innerHeight * (1 - ratio)
        return { x, y, item }
    })
})

const linePath = computed(() => {
    const list = points.value
    if (list.length === 0) {
        return ''
    }
    if (list.length === 1) {
        return `M ${list[0].x} ${list[0].y}`
    }
    let path = `M ${list[0].x} ${list[0].y}`
    for (let i = 1; i < list.length; i++) {
        const prev = list[i - 1]
        const current = list[i]
        const midX = (prev.x + current.x) / 2
        path += ` C ${midX} ${prev.y}, ${midX} ${current.y}, ${current.x} ${current.y}`
    }
    return path
})

const areaPath = computed(() => {
    const list = points.value
    if (list.length === 0) {
        return ''
    }
    const bottom = props.height - padBottom
    return `${linePath.value} L ${list[list.length - 1].x} ${bottom} L ${list[0].x} ${bottom} Z`
})

const gridLines = computed(() => {
    const innerHeight = props.height - padTop - padBottom
    return [0, 0.25, 0.5, 0.75, 1].map((ratio) => ({
        y: padTop + innerHeight * ratio,
        dashed: false
    }))
})

const hoverItem = computed(() => (hoverIndex.value >= 0 ? props.data[hoverIndex.value] : null))
const tooltipLeft = computed(() => (hoverIndex.value >= 0 ? points.value[hoverIndex.value]?.x - 36 : 0))
const tooltipTop = computed(() => (hoverIndex.value >= 0 ? points.value[hoverIndex.value]?.y : 0))
</script>

<style scoped>
.chart {
    position: relative;
    width: 100%;
}

.chart-svg {
    width: 100%;
    height: auto;
    display: block;
}

.x-axis {
    display: flex;
    justify-content: space-between;
    padding: 6px 4px 0;
}

.x-axis span {
    width: 16px;
    text-align: center;
    font-size: 10px;
    color: var(--muted-2);
}

.x-axis span.active {
    color: var(--brand);
    font-weight: 600;
}

.tooltip {
    position: absolute;
    width: 72px;
    height: 26px;
    border-radius: 6px;
    background: var(--ink);
    color: var(--card);
    font-size: 11px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    pointer-events: none;
}
</style>

<template>
    <div class="ring" :style="{ width: `${size}px`, height: `${size}px` }">
        <svg :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`">
            <circle
                :cx="size / 2"
                :cy="size / 2"
                :r="radius"
                fill="none"
                style="stroke: var(--line-2)"
                :stroke-width="stroke"
            />
            <circle
                :cx="size / 2"
                :cy="size / 2"
                :r="radius"
                fill="none"
                :stroke="color"
                :stroke-width="stroke"
                stroke-linecap="round"
                :stroke-dasharray="circumference"
                :stroke-dashoffset="offset"
                :transform="`rotate(-90 ${size / 2} ${size / 2})`"
                class="ring-progress"
            />
        </svg>
        <div class="ring-center">
            <strong :style="{ fontSize: `${Math.round(size / 4.1)}px`, color: centerColor }">{{ value }}</strong>
            <span>睡眠评分</span>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
    defineProps<{
        value: number
        size?: number
        stroke?: number
        color?: string
        valueColor?: string
    }>(),
    { size: 156, stroke: 10, color: '#5E5CE6' }
)

const radius = computed(() => (props.size - props.stroke) / 2)
const circumference = computed(() => 2 * Math.PI * radius.value)
const offset = computed(() => circumference.value * (1 - Math.min(100, Math.max(0, props.value)) / 100))
const centerColor = computed(() => props.valueColor || 'var(--ink)')
</script>

<style scoped>
.ring {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
}

.ring-center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
}

.ring-center strong {
    font-weight: 600;
    line-height: 1.2;
    letter-spacing: -0.02em;
}

.ring-center span {
    font-size: 11px;
    color: var(--muted);
}
</style>

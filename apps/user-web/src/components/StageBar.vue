<template>
    <div class="stage-bar" :style="{ height: `${height}px` }">
        <span
            v-for="segment in segments"
            :key="segment.name"
            :style="{ width: `${segment.percent}%`, background: segment.color }"
        />
    </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
    defineProps<{
        deep: number
        light: number
        rem: number
        awake: number
        height?: number
    }>(),
    { height: 10 }
)

const segments = computed(() => {
    const total = Math.max(1, props.deep + props.light + props.rem + props.awake)
    return [
        { name: '深睡', color: '#3C3A8F', percent: (props.deep / total) * 100 },
        { name: '浅睡', color: '#7A78E8', percent: (props.light / total) * 100 },
        { name: 'REM', color: '#B9B8F5', percent: (props.rem / total) * 100 },
        { name: '清醒', color: '#E5E5EA', percent: (props.awake / total) * 100 }
    ]
})
</script>

<style scoped>
.stage-bar {
    display: flex;
    gap: 3px;
    width: 100%;
    border-radius: 999px;
    overflow: hidden;
}

.stage-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
}
</style>

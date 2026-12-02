<template>
    <span class="brand-mark" :style="markStyle">
        <span class="mark-spark spark-a" />
        <span class="mark-spark spark-b" />
        <span class="mark-spark spark-c" />
        <svg class="mark-moon" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z" />
        </svg>
    </span>
</template>

<script setup lang="ts">
import { computed, type CSSProperties } from 'vue'

const props = withDefaults(defineProps<{ size?: number }>(), { size: 54 })

const markStyle = computed<CSSProperties>(() => ({
    width: `${props.size}px`,
    height: `${props.size}px`,
    borderRadius: `${Math.round(props.size * 0.32)}px`
}))
</script>

<style scoped>
.brand-mark {
    position: relative;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    background: #fff;
    border: 1px solid var(--line);
    box-shadow: 0 10px 22px rgba(17, 17, 26, 0.12);
}

.mark-moon {
    width: 50%;
    height: 50%;
    fill: #111114;
}

.mark-spark {
    position: absolute;
    background: var(--brand);
    clip-path: polygon(50% 0%, 61% 39%, 100% 50%, 61% 61%, 50% 100%, 39% 61%, 0% 50%, 39% 39%);
    opacity: 0.9;
    animation: markSparkle 2.6s ease-in-out infinite;
}

.spark-a {
    width: 20%;
    height: 20%;
    top: -11%;
    right: -7%;
}

.spark-b {
    width: 13%;
    height: 13%;
    bottom: -7%;
    left: -9%;
    animation-delay: 0.9s;
}

.spark-c {
    width: 11%;
    height: 11%;
    top: 17%;
    left: -17%;
    animation-delay: 1.6s;
}

@keyframes markSparkle {
    0%,
    100% {
        opacity: 0.25;
        transform: scale(0.7);
    }
    50% {
        opacity: 1;
        transform: scale(1);
    }
}

@media (prefers-reduced-motion: reduce) {
    .mark-spark {
        animation: none;
    }
}
</style>

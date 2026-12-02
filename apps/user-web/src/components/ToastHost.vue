<template>
    <div class="toast-wrap">
        <transition-group name="toast">
            <div v-for="item in toastState.list" :key="item.id" class="toast" :class="`toast-${item.type}`">
                <span class="toast-dot" />
                <span>{{ item.text }}</span>
            </div>
        </transition-group>
    </div>
</template>

<script setup lang="ts">
import { toastState } from '../utils/toast'
</script>

<style scoped>
.toast-wrap {
    position: fixed;
    top: 24px;
    right: 24px;
    z-index: 9999;
    display: flex;
    flex-direction: column;
    gap: 10px;
    pointer-events: none;
}

.toast {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 16px;
    border-radius: 12px;
    background: #1D1D1F;
    color: #fff;
    font-size: 13px;
    box-shadow: var(--shadow-float);
}

.toast-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #fff;
}

.toast-success .toast-dot {
    background: var(--success);
}

.toast-error .toast-dot {
    background: var(--danger);
}

.toast-enter-active,
.toast-leave-active {
    transition: all 0.22s ease;
}

.toast-enter-from,
.toast-leave-to {
    opacity: 0;
    transform: translateY(-8px);
}
</style>

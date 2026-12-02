<template>
    <div class="ai-assistant">
        <transition name="ai-pop">
            <section v-if="open" class="ai-panel" :style="panelStyle">
                <header class="ai-head">
                    <div class="ai-head-left">
                        <BrandMark :size="38" />
                        <div class="ai-head-text">
                            <strong>小栖 · AI 客服</strong>
                            <span class="ai-status"><i />在线 · 仅解答夜栖相关问题</span>
                        </div>
                    </div>
                    <button class="ai-close" aria-label="关闭" @click="open = false">
                        <AppIcon name="close" :size="16" />
                    </button>
                </header>

                <div ref="listRef" class="ai-body">
                    <div v-for="(item, index) in messages" :key="index" class="ai-row" :class="item.role">
                        <BrandMark v-if="item.role === 'assistant'" class="ai-mini-mark" :size="26" />
                        <div class="ai-bubble">{{ item.content }}</div>
                    </div>
                    <div v-if="loading" class="ai-row assistant">
                        <BrandMark class="ai-mini-mark" :size="26" />
                        <div class="ai-bubble ai-typing"><i /><i /><i /></div>
                    </div>
                </div>

                <div v-if="messages.length <= 1" class="ai-quick">
                    <button v-for="tip in quickTips" :key="tip" @click="send(tip)">{{ tip }}</button>
                </div>

                <footer class="ai-foot">
                    <textarea
                        v-model="input"
                        class="ai-input"
                        rows="1"
                        placeholder="问我夜栖的使用问题，或说“开始助眠”"
                        @keydown.enter.exact.prevent="send()"
                    />
                    <button class="ai-send" :disabled="loading || !input.trim()" @click="send()">
                        <AppIcon name="arrowUp" :size="16" />
                    </button>
                </footer>
            </section>
        </transition>

        <button
            v-if="!open"
            class="ai-fab"
            :class="{ dragging }"
            :style="{ left: `${pos.x}px`, top: `${pos.y}px` }"
            aria-label="打开 AI 客服"
            @pointerdown.prevent="onDragStart"
            @pointermove="onDragMove"
            @pointerup="onDragEnd"
            @pointercancel="onDragEnd"
            @keydown.enter.prevent="openPanel"
            @keydown.space.prevent="openPanel"
        >
            <span class="ai-fab-ring" />
            <svg class="ai-fab-moon" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z" />
            </svg>
            <span class="ai-fab-label">AI 客服</span>
        </button>
    </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, type CSSProperties } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from './AppIcon.vue'
import BrandMark from './BrandMark.vue'
import { aiApi } from '../api'
import { useUserStore } from '../stores/user'
import { toast } from '../utils/toast'

const router = useRouter()
const store = useUserStore()

const open = ref(false)
const input = ref('')
const loading = ref(false)
const listRef = ref<HTMLElement>()

const messages = ref<Array<{ role: 'assistant' | 'user'; content: string }>>([
    {
        role: 'assistant',
        content:
            '你好，我是夜栖 AI 客服小栖。可以解答账号、睡眠记录、助眠音频、计划打卡、预约和商城等使用问题，也可以直接让我帮你注册或开始助眠。'
    }
])

const quickTips = ['怎么开始助眠？', '如何预约助眠师？', '我要注册账号', '睡眠日报怎么看？']

const FAB_SIZE = 56
const FAB_MARGIN = 8
const PANEL_WIDTH = 384
const PANEL_GAP = 14
const POS_KEY = 'sleep.ai.fab'

const viewport = ref({ w: window.innerWidth, h: window.innerHeight })
const pos = ref({ x: 0, y: 0 })
const dragging = ref(false)

let dragStart = { x: 0, y: 0, pointerX: 0, pointerY: 0 }
let moved = false

function clamp(value: number, min: number, max: number) {
    return Math.min(Math.max(value, min), Math.max(min, max))
}

function clampPos(x: number, y: number) {
    return {
        x: clamp(x, FAB_MARGIN, viewport.value.w - FAB_SIZE - FAB_MARGIN),
        y: clamp(y, FAB_MARGIN, viewport.value.h - FAB_SIZE - FAB_MARGIN)
    }
}

function initPos() {
    let saved = {
        x: viewport.value.w - FAB_SIZE - 28,
        y: viewport.value.h - FAB_SIZE - 96
    }
    try {
        const raw = localStorage.getItem(POS_KEY)
        if (raw) {
            const parsed = JSON.parse(raw)
            if (typeof parsed?.x === 'number' && typeof parsed?.y === 'number') {
                saved = { x: parsed.x, y: parsed.y }
            }
        }
    } catch (error) {
        // 忽略隐私模式下的存储异常
    }
    pos.value = clampPos(saved.x, saved.y)
}

function savePos() {
    try {
        localStorage.setItem(POS_KEY, JSON.stringify(pos.value))
    } catch (error) {
        // 忽略隐私模式下的存储异常
    }
}

function onDragStart(event: PointerEvent) {
    if (event.pointerType === 'mouse' && event.button !== 0) {
        return
    }
    dragging.value = true
    moved = false
    dragStart = {
        x: pos.value.x,
        y: pos.value.y,
        pointerX: event.clientX,
        pointerY: event.clientY
    }
    const target = event.currentTarget as HTMLElement
    target.setPointerCapture?.(event.pointerId)
}

function onDragMove(event: PointerEvent) {
    if (!dragging.value) {
        return
    }
    const dx = event.clientX - dragStart.pointerX
    const dy = event.clientY - dragStart.pointerY
    if (Math.abs(dx) > 4 || Math.abs(dy) > 4) {
        moved = true
    }
    if (moved) {
        pos.value = clampPos(dragStart.x + dx, dragStart.y + dy)
    }
}

function onDragEnd(event: PointerEvent) {
    if (!dragging.value) {
        return
    }
    dragging.value = false
    const target = event.currentTarget as HTMLElement
    target.releasePointerCapture?.(event.pointerId)
    if (moved) {
        savePos()
    } else {
        openPanel()
    }
}

function onResize() {
    viewport.value = { w: window.innerWidth, h: window.innerHeight }
    pos.value = clampPos(pos.value.x, pos.value.y)
}

onMounted(() => {
    initPos()
    window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
})

const panelStyle = computed<CSSProperties>(() => {
    const vw = viewport.value.w
    const vh = viewport.value.h
    const width = Math.min(PANEL_WIDTH, vw - 32)
    const ballCenter = pos.value.x + FAB_SIZE / 2
    let left = ballCenter > vw / 2 ? pos.value.x + FAB_SIZE - width : pos.value.x
    left = clamp(left, 16, vw - width - 16)
    const spaceBelow = vh - (pos.value.y + FAB_SIZE + PANEL_GAP) - 16
    const spaceAbove = pos.value.y - PANEL_GAP - 16
    if (spaceBelow >= 260 || spaceBelow >= spaceAbove) {
        return {
            left: `${left}px`,
            top: `${pos.value.y + FAB_SIZE + PANEL_GAP}px`,
            width: `${width}px`,
            maxHeight: `${Math.max(220, spaceBelow)}px`
        }
    }
    return {
        left: `${left}px`,
        bottom: `${vh - pos.value.y + PANEL_GAP}px`,
        width: `${width}px`,
        maxHeight: `${Math.max(220, spaceAbove)}px`
    }
})

function openPanel() {
    open.value = true
    nextTick(scrollToBottom)
}

function scrollToBottom() {
    const el = listRef.value
    if (el) {
        el.scrollTop = el.scrollHeight
    }
}

async function send(text?: string) {
    const content = (text ?? input.value).trim()
    if (!content || loading.value) {
        return
    }
    input.value = ''
    messages.value.push({ role: 'user', content })
    loading.value = true
    await nextTick()
    scrollToBottom()
    try {
        const history = messages.value.slice(0, -1).slice(-10)
        const data: any = await aiApi.chat(content, history)
        messages.value.push({
            role: 'assistant',
            content: data?.reply || '抱歉，我没有理解，可以再具体描述一下吗？'
        })
        handleAction(data?.action)
    } catch (error: any) {
        messages.value.push({
            role: 'assistant',
            content: error?.message || 'AI 客服暂时不可用，请稍后再试。'
        })
    } finally {
        loading.value = false
        await nextTick()
        scrollToBottom()
    }
}

function handleAction(action: any) {
    if (!action) {
        return
    }
    if (action.type === 'registered' && action.token) {
        store.login(action.token, action.user)
        toast.success('注册成功，已自动登录')
        open.value = false
        router.push('/')
    } else if (action.type === 'start_sleep' && action.path) {
        toast.success(`正在播放《${action.title}》`)
        open.value = false
        router.push(action.path)
    }
}
</script>

<style scoped>
.ai-assistant {
    position: relative;
    z-index: 200;
}

.ai-fab {
    position: fixed;
    width: 56px;
    height: 56px;
    border-radius: 999px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
    color: #fff;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff 60%, #c7c5ff);
    box-shadow: 0 14px 30px rgba(94, 92, 230, 0.45);
    transition: transform 0.2s ease, box-shadow 0.2s ease;
    touch-action: none;
    user-select: none;
    cursor: grab;
    z-index: 201;
}

.ai-fab.dragging {
    cursor: grabbing;
    transition: none;
    transform: none;
    box-shadow: 0 18px 38px rgba(94, 92, 230, 0.55);
}

.ai-fab:hover {
    transform: translateY(-3px);
    box-shadow: 0 18px 38px rgba(94, 92, 230, 0.55);
}

.ai-fab-ring {
    position: absolute;
    inset: -6px;
    border-radius: 999px;
    border: 1px solid rgba(122, 120, 232, 0.45);
    animation: ai-pulse 2.6s ease-out infinite;
}

.ai-fab-label {
    font-size: 9px;
    font-weight: 600;
    letter-spacing: 0.04em;
}

.ai-fab-moon {
    width: 22px;
    height: 22px;
    fill: #fff;
}

@keyframes ai-pulse {
    0% {
        transform: scale(0.92);
        opacity: 0.85;
    }
    70% {
        transform: scale(1.18);
        opacity: 0;
    }
    100% {
        opacity: 0;
    }
}

.ai-panel {
    position: fixed;
    display: flex;
    flex-direction: column;
    background: var(--card);
    border: 1px solid var(--line);
    border-radius: 22px;
    box-shadow: 0 28px 70px rgba(20, 20, 40, 0.28);
    overflow: hidden;
}

.ai-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 18px;
    background: linear-gradient(135deg, #17142f, #2b2456 58%, #3b2e6e);
    color: #f7f6ff;
}

.ai-head-left {
    display: flex;
    align-items: center;
    gap: 11px;
}

.ai-head-text {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.ai-head-text strong {
    font-size: 14px;
    font-weight: 600;
}

.ai-status {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    color: rgba(232, 230, 255, 0.66);
}

.ai-status i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #5be59b;
    box-shadow: 0 0 0 3px rgba(91, 229, 155, 0.16);
}

.ai-close {
    width: 30px;
    height: 30px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(247, 246, 255, 0.8);
}

.ai-close:hover {
    background: rgba(255, 255, 255, 0.12);
    color: #fff;
}

.ai-body {
    flex: 1;
    min-height: 180px;
    padding: 18px 16px 8px;
    overflow-y: auto;
    background: var(--bg);
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.ai-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
}

.ai-row.user {
    justify-content: flex-end;
}

.ai-mini-mark {
    margin-top: 2px;
}

.ai-bubble {
    max-width: 82%;
    padding: 10px 13px;
    border-radius: 14px;
    font-size: 13px;
    line-height: 1.65;
    white-space: pre-wrap;
    word-break: break-word;
    background: var(--card);
    color: var(--ink);
    border: 1px solid var(--line);
}

.ai-row.user .ai-bubble {
    background: linear-gradient(135deg, #5e5ce6, #7a78e8);
    border-color: transparent;
    color: #fff;
    border-bottom-right-radius: 5px;
}

.ai-row.assistant .ai-bubble {
    border-bottom-left-radius: 5px;
}

.ai-typing {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 13px 14px;
}

.ai-typing i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: var(--muted-2);
    animation: ai-dot 1.2s ease-in-out infinite;
}

.ai-typing i:nth-child(2) {
    animation-delay: 0.15s;
}

.ai-typing i:nth-child(3) {
    animation-delay: 0.3s;
}

@keyframes ai-dot {
    0%,
    60%,
    100% {
        transform: translateY(0);
        opacity: 0.4;
    }
    30% {
        transform: translateY(-4px);
        opacity: 1;
    }
}

.ai-quick {
    display: flex;
    flex-wrap: wrap;
    gap: 7px;
    padding: 4px 16px 12px;
    background: var(--bg);
}

.ai-quick button {
    height: 28px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 11px;
    transition: all 0.18s ease;
}

.ai-quick button:hover {
    border-color: var(--brand);
    color: var(--brand);
    background: var(--brand-soft);
}

.ai-foot {
    display: flex;
    align-items: flex-end;
    gap: 8px;
    padding: 12px 14px 14px;
    background: var(--card);
    border-top: 1px solid var(--line);
}

.ai-input {
    flex: 1;
    min-height: 40px;
    max-height: 96px;
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--bg);
    color: var(--ink);
    font-size: 13px;
    line-height: 1.5;
    resize: none;
    outline: none;
}

.ai-input:focus {
    box-shadow: 0 0 0 2px var(--brand-soft);
}

.ai-send {
    flex-shrink: 0;
    width: 40px;
    height: 40px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    box-shadow: 0 8px 18px rgba(94, 92, 230, 0.35);
}

.ai-send:disabled {
    opacity: 0.4;
    box-shadow: none;
}

.ai-pop-enter-active,
.ai-pop-leave-active {
    transition: opacity 0.2s ease, transform 0.22s ease;
}

.ai-pop-enter-from,
.ai-pop-leave-to {
    opacity: 0;
    transform: translateY(12px) scale(0.98);
}
</style>

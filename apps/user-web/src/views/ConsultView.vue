<template>
    <div class="page consult-page">
        <div class="consult-head">
            <div class="row gap-12">
                <button class="back-btn" @click="router.push('/appointments')">
                    <AppIcon name="left" :size="16" />
                </button>
                <span class="avatar head-avatar" :style="{ background: appointment?.avatarColor || fallbackColor }">
                    {{ initial(appointment?.therapistName) }}
                </span>
                <div class="head-text">
                    <div class="row gap-8">
                        <strong>{{ appointment?.therapistName || '咨询会话' }}</strong>
                        <span v-if="appointment" class="status-tag" :class="statusClass(appointment.status)">
                            {{ appointment.status }}
                        </span>
                    </div>
                    <span class="head-sub">
                        {{
                            appointment
                                ? `${appointment.mode}咨询 · ${appointment.dateLabel} ${appointment.timeSlot}`
                                : '正在加载预约信息'
                        }}
                    </span>
                </div>
            </div>
            <button class="btn btn-ghost" @click="router.push('/appointments')">返回预约列表</button>
        </div>

        <div v-if="loading" class="consult-grid">
            <aside class="card info-card">
                <span class="skeleton sk-line w50" />
                <span class="skeleton sk-line" />
                <span class="skeleton sk-line" />
                <span class="skeleton sk-line w75" />
                <span class="skeleton sk-line" />
            </aside>
            <section class="card chat-card">
                <div class="sk-chat">
                    <span class="skeleton sk-bubble" />
                    <span class="skeleton sk-bubble right" />
                    <span class="skeleton sk-bubble" />
                </div>
            </section>
        </div>

        <div v-else-if="!appointment" class="card empty-card">
            <AppIcon name="message" :size="30" class="muted-2" />
            <div class="empty-text">
                <strong>无法打开这次会话</strong>
                <span>预约可能已失效，或不在当前账号下</span>
            </div>
            <button class="btn btn-primary" @click="router.push('/appointments')">返回预约列表</button>
        </div>

        <div v-else class="consult-grid">
            <aside class="card info-card">
                <span class="card-caption">会话信息</span>
                <div class="info-list">
                    <div class="info-row">
                        <span>助眠师</span>
                        <strong>{{ appointment.therapistName }}</strong>
                    </div>
                    <div class="info-row">
                        <span>职称</span>
                        <strong>{{ appointment.therapistTitle || '—' }}</strong>
                    </div>
                    <div class="info-row">
                        <span>预约时间</span>
                        <strong>{{ appointment.dateLabel }} {{ appointment.timeSlot }}</strong>
                    </div>
                    <div class="info-row">
                        <span>咨询方式</span>
                        <strong>{{ appointment.mode }}咨询</strong>
                    </div>
                    <div class="info-row">
                        <span>预约金额</span>
                        <strong>¥{{ formatPrice(appointment.price) }}</strong>
                    </div>
                    <div class="info-row">
                        <span>状态</span>
                        <span class="status-tag" :class="statusClass(appointment.status)">{{ appointment.status }}</span>
                    </div>
                    <div class="info-row">
                        <span>预约号</span>
                        <span class="appt-no">{{ appointment.appointmentNo }}</span>
                    </div>
                </div>

                <div v-if="appointment.remark" class="remark-box">
                    <span>预约备注</span>
                    <p>{{ appointment.remark }}</p>
                </div>

                <div class="info-actions">
                    <button class="quick-item" @click="router.push(`/therapists/${appointment.therapistId}`)">
                        <span class="row gap-10"><AppIcon name="user" :size="15" />查看助眠师主页</span>
                        <AppIcon name="right" :size="15" class="muted-2" />
                    </button>
                    <button class="quick-item" @click="router.push('/appointments')">
                        <span class="row gap-10"><AppIcon name="calendar" :size="15" />我的预约</span>
                        <AppIcon name="right" :size="15" class="muted-2" />
                    </button>
                </div>
            </aside>

            <section class="card chat-card">
                <div ref="scrollRef" class="message-area">
                    <div v-if="messages.length === 0" class="chat-empty">
                        <AppIcon name="message" :size="28" class="muted-2" />
                        <p>还没有消息，向助眠师打个招呼吧</p>
                    </div>
                    <div
                        v-for="message in messages"
                        :key="message.id"
                        class="msg-row"
                        :class="{ self: isSelf(message) }"
                    >
                        <span
                            v-if="!isSelf(message)"
                            class="avatar msg-avatar"
                            :style="{ background: appointment.avatarColor || fallbackColor }"
                        >
                            {{ initial(message.senderName || appointment.therapistName) }}
                        </span>
                        <div class="bubble-wrap" :class="{ self: isSelf(message) }">
                            <div class="bubble" :class="{ self: isSelf(message) }">{{ message.content }}</div>
                            <span class="msg-time">{{ formatTime(message.createdAt) }}</span>
                        </div>
                        <span v-if="isSelf(message)" class="avatar msg-avatar self-avatar">
                            {{ initial(myName) }}
                        </span>
                    </div>
                </div>

                <div class="composer">
                    <div class="quick-row">
                        <span class="quick-label">快捷回复</span>
                        <button v-for="phrase in phrases" :key="phrase" class="quick-chip" @click="draft = phrase">
                            {{ phrase }}
                        </button>
                    </div>
                    <div class="input-box">
                        <textarea
                            v-model="draft"
                            class="chat-input"
                            rows="2"
                            placeholder="输入消息，Enter 发送，Shift + Enter 换行"
                            @keydown.enter.exact="onEnter"
                        />
                        <div class="input-foot">
                            <span class="input-tip">
                                <AppIcon name="lock" :size="12" />消息将加密存储，仅你与助眠师可见
                            </span>
                            <button class="btn btn-primary btn-sm" :disabled="!draft.trim() || sending" @click="send">
                                {{ sending ? '发送中...' : '发送' }}
                                <AppIcon name="arrowUp" :size="13" />
                            </button>
                        </div>
                    </div>
                </div>
            </section>
        </div>
    </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { therapistApi } from '../api'
import { readUser } from '../api/http'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()
const id = String(route.params.id || '')

const appointment = ref<any>(null)
const messages = ref<any[]>([])
const loading = ref(true)
const draft = ref('')
const sending = ref(false)
const scrollRef = ref<HTMLElement>()

const fallbackColor = 'linear-gradient(135deg,#3C3A8F,#7A78E8)'
const phrases = ['我最近总是凌晨醒来', '今晚我会照做', '想再补充一个情况']

const myName = readUser()?.nickname || '我'

function initial(name: string) {
    return String(name || '我').slice(0, 1)
}

function formatPrice(value: number) {
    return Number(value || 0).toFixed(2)
}

function statusClass(value: string) {
    if (value === '已确认') return 'status-confirmed'
    if (value === '待确认') return 'status-pending'
    if (value === '已完成') return 'status-done'
    return 'status-cancelled'
}

function isSelf(message: any) {
    return message.senderType === 'user'
}

function formatTime(value: string) {
    if (!value) {
        return ''
    }
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) {
        return String(value)
    }
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    const today = new Date()
    if (date.toDateString() === today.toDateString()) {
        return `${hours}:${minutes}`
    }
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 ${hours}:${minutes}`
}

async function scrollToBottom() {
    await nextTick()
    const element = scrollRef.value
    if (element) {
        element.scrollTop = element.scrollHeight
    }
}

async function send() {
    const content = draft.value.trim()
    if (!content || sending.value) {
        return
    }
    sending.value = true
    try {
        const message: any = await therapistApi.send(id, content)
        if (!message.createdAt) {
            message.createdAt = new Date().toISOString()
        }
        messages.value.push(message)
        draft.value = ''
        await scrollToBottom()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        sending.value = false
    }
}

function onEnter(event: KeyboardEvent) {
    if (event.isComposing) {
        return
    }
    event.preventDefault()
    send()
}

async function load() {
    loading.value = true
    try {
        const data: any = await therapistApi.messages(id)
        appointment.value = data?.appointment || null
        messages.value = Array.isArray(data?.messages) ? data.messages : []
        await scrollToBottom()
    } catch (error: any) {
        appointment.value = null
        messages.value = []
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.consult-page {
    height: calc(100vh - var(--topbar-height));
    min-height: 0;
    padding-bottom: 24px;
    display: flex;
    flex-direction: column;
}

.consult-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 16px;
    flex-shrink: 0;
}

.back-btn {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    display: flex;
    align-items: center;
    justify-content: center;
}

.back-btn:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.head-avatar {
    width: 40px;
    height: 40px;
    font-size: 14px;
}

.head-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.head-text strong {
    font-size: 15px;
    font-weight: 600;
}

.head-sub {
    color: var(--muted);
    font-size: 11px;
}

.status-tag {
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    font-size: 10px;
    font-weight: 600;
}

.status-confirmed {
    background: var(--brand-soft);
    color: var(--brand);
}

.status-pending {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.status-done {
    background: var(--success-soft);
    color: var(--success-deep);
}

.status-cancelled {
    background: var(--fill);
    color: var(--muted);
}

.consult-grid {
    flex: 1;
    min-height: 0;
    display: grid;
    grid-template-columns: 280px minmax(0, 1fr);
    gap: 16px;
}

.info-card {
    padding: 20px;
    align-self: start;
    max-height: 100%;
    overflow-y: auto;
}

.info-list {
    margin-top: 14px;
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.info-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-size: 12px;
    line-height: 1.5;
}

.info-row > span:first-child {
    color: var(--muted);
    flex-shrink: 0;
}

.info-row strong {
    font-weight: 600;
    text-align: right;
}

.appt-no {
    color: var(--muted-2);
    font-size: 11px;
    text-align: right;
    word-break: break-all;
}

.remark-box {
    margin-top: 16px;
    padding: 12px;
    border-radius: 10px;
    background: var(--fill-2);
}

.remark-box span {
    color: var(--muted);
    font-size: 11px;
}

.remark-box p {
    margin-top: 4px;
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.65;
}

.info-actions {
    margin-top: 16px;
    padding-top: 8px;
    border-top: 1px solid var(--line-2);
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.quick-item {
    width: 100%;
    height: 36px;
    padding: 0 2px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--ink-2);
    font-size: 12px;
}

.quick-item:hover {
    background: var(--fill-2);
    color: var(--brand);
}

.chat-card {
    display: flex;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
    padding: 0;
    border-radius: 18px;
}

.message-area {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    padding: 20px 24px;
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.chat-empty {
    margin: auto;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    color: var(--muted);
    font-size: 13px;
}

.msg-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
}

.msg-row.self {
    justify-content: flex-end;
}

.msg-avatar {
    width: 32px;
    height: 32px;
    font-size: 12px;
}

.self-avatar {
    background: var(--brand);
}

.bubble-wrap {
    display: flex;
    flex-direction: column;
    gap: 6px;
    max-width: 62%;
}

.bubble-wrap.self {
    align-items: flex-end;
}

.bubble {
    padding: 11px 14px;
    border-radius: 14px;
    border-top-left-radius: 4px;
    background: var(--fill);
    color: var(--ink);
    font-size: 13px;
    line-height: 1.65;
    word-break: break-word;
    white-space: pre-wrap;
}

.bubble.self {
    background: var(--brand);
    color: #fff;
    border-top-left-radius: 14px;
    border-top-right-radius: 4px;
}

.msg-time {
    color: var(--muted-2);
    font-size: 10px;
}

.composer {
    flex-shrink: 0;
    padding: 12px 24px 18px;
    border-top: 1px solid var(--line);
}

.quick-row {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
    padding-bottom: 10px;
}

.quick-label {
    color: var(--muted-2);
    font-size: 11px;
}

.quick-chip {
    height: 26px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--ink-2);
    font-size: 11px;
}

.quick-chip:hover {
    background: var(--brand-soft);
    color: var(--brand);
}

.input-box {
    padding: 10px 12px 12px 14px;
    border-radius: 14px;
    border: 1px solid var(--line);
    background: var(--fill-2);
}

.input-box:focus-within {
    border-color: var(--brand);
    background: var(--card);
}

.chat-input {
    width: 100%;
    min-height: 44px;
    border: none;
    outline: none;
    resize: none;
    background: transparent;
    font-size: 13px;
    line-height: 1.6;
}

.chat-input::placeholder {
    color: var(--muted-2);
}

.input-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-top: 6px;
}

.input-tip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--muted-2);
    font-size: 10px;
}

.btn-sm {
    height: 32px;
    padding: 0 14px;
    border-radius: 9px;
    font-size: 12px;
}

.empty-card {
    flex: 1;
    padding: 56px 24px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
}

.empty-text {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    color: var(--muted);
    font-size: 13px;
}

.empty-text strong {
    color: var(--ink);
    font-size: 14px;
    font-weight: 600;
}

.sk-line {
    display: block;
    height: 12px;
    width: 100%;
    margin-top: 14px;
}

.sk-line.w50 {
    width: 50%;
}

.sk-line.w75 {
    width: 75%;
}

.sk-chat {
    flex: 1;
    padding: 24px;
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.sk-bubble {
    width: 42%;
    height: 56px;
    border-radius: 14px;
}

.sk-bubble.right {
    width: 34%;
    align-self: flex-end;
}

@media (max-width: 1200px) {
    .consult-grid {
        grid-template-columns: 250px minmax(0, 1fr);
    }
}
</style>

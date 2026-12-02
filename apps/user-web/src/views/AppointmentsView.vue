<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">我的预约</h1>
                <p class="page-sub">{{ summaryText }}</p>
            </div>
            <button class="btn btn-primary" @click="router.push('/therapists')">
                <AppIcon name="plus" :size="15" />新的预约
            </button>
        </div>

        <div class="tab-row">
            <div class="tab-group">
                <button
                    v-for="tab in tabs"
                    :key="tab.value"
                    class="filter-chip"
                    :class="{ active: status === tab.value }"
                    @click="status = tab.value"
                >
                    {{ tab.label }}
                    <span v-if="countOf(tab.value) > 0" class="tab-count">{{ countOf(tab.value) }}</span>
                </button>
            </div>
            <span class="tab-tip">共 {{ appointments.length }} 条预约</span>
        </div>

        <div v-if="loading" class="appt-list">
            <div v-for="index in 3" :key="index" class="card appt-card is-skeleton">
                <div class="appt-head">
                    <span class="skeleton sk-line w30" />
                    <span class="skeleton sk-line w20" />
                </div>
                <div class="appt-body">
                    <span class="skeleton sk-avatar" />
                    <div class="sk-stack">
                        <span class="skeleton sk-line w40" />
                        <span class="skeleton sk-line w70" />
                    </div>
                    <span class="skeleton sk-action" />
                </div>
            </div>
        </div>

        <div v-else-if="visibleAppointments.length === 0" class="card empty-card">
            <AppIcon name="calendar" :size="30" class="muted-2" />
            <div class="empty-text">
                <strong>{{ status ? `暂无${status}的预约` : '还没有预约记录' }}</strong>
                <span>去挑一位合适的助眠师，开始你的第一次咨询</span>
            </div>
            <button class="btn btn-primary" @click="router.push('/therapists')">去找助眠师</button>
        </div>

        <div v-else class="appt-list">
            <article
                v-for="item in visibleAppointments"
                :key="item.id"
                class="card appt-card"
                :class="{ upcoming: item.status === '已确认' }"
            >
                <div class="appt-head">
                    <div class="row gap-10">
                        <span class="status-tag" :class="statusClass(item.status)">
                            <i class="dot" />{{ item.status }}
                        </span>
                        <span class="appt-no">预约号 {{ item.appointmentNo }}</span>
                    </div>
                    <span class="head-note">{{ headNote(item.status) }}</span>
                </div>

                <div class="appt-body">
                    <span class="avatar appt-avatar" :style="{ background: item.avatarColor || fallbackColor }">
                        {{ initial(item.therapistName) }}
                    </span>
                    <div class="appt-info">
                        <div class="name-row">
                            <strong>{{ item.therapistName }}</strong>
                            <span class="title-tag" v-if="item.therapistTitle">{{ item.therapistTitle }}</span>
                        </div>
                        <div class="meta-row">
                            <span><AppIcon :name="modeIcon(item.mode)" :size="13" />{{ item.mode }}咨询</span>
                            <span><AppIcon name="calendar" :size="13" />{{ item.dateLabel }} {{ item.timeSlot }}</span>
                            <span><AppIcon name="card" :size="13" />¥{{ formatPrice(item.price) }}</span>
                        </div>
                    </div>
                    <div class="appt-actions">
                        <button
                            v-if="canJoin(item)"
                            class="btn btn-primary btn-sm"
                            @click="router.push(`/consult/${item.id}`)"
                        >
                            进入会话
                        </button>
                        <template v-if="canEdit(item)">
                            <button class="btn btn-ghost btn-sm" @click="openReschedule(item)">
                                <AppIcon name="refresh" :size="13" />改期
                            </button>
                            <button class="btn btn-ghost btn-sm danger-text" @click="askCancel(item)">取消</button>
                        </template>
                        <template v-else>
                            <button
                                class="btn btn-ghost btn-sm"
                                @click="router.push(`/therapists/${item.therapistId}`)"
                            >
                                再次预约
                            </button>
                        </template>
                    </div>
                </div>

                <div v-if="item.remark" class="remark">备注：{{ item.remark }}</div>
            </article>
        </div>

        <transition name="fade">
            <div v-if="rescheduleOpen" class="dialog-mask" @click.self="closeReschedule">
                <div class="dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>改期 · {{ activeAppointment?.therapistName }}</h3>
                            <p class="dialog-sub">
                                原时间 {{ activeAppointment?.dateLabel }} {{ activeAppointment?.timeSlot }} ·
                                {{ activeAppointment?.mode }}咨询
                            </p>
                        </div>
                        <button class="close" @click="closeReschedule">
                            <AppIcon name="close" :size="18" />
                        </button>
                    </div>
                    <div class="dialog-body">
                        <div v-if="scheduleLoading" class="dialog-loading">
                            <span class="skeleton sk-line w40" />
                            <span class="skeleton sk-block" />
                        </div>
                        <div v-else-if="schedule.length === 0" class="empty">暂时没有可改期的时段</div>
                        <template v-else>
                            <div class="field-block">
                                <span class="field-label">选择新日期</span>
                                <div class="date-grid">
                                    <button
                                        v-for="day in schedule"
                                        :key="day.date"
                                        class="date-chip"
                                        :class="{ active: newDate === day.date }"
                                        @click="selectNewDate(day)"
                                    >
                                        <span>{{ day.week }}</span>
                                        <strong>{{ day.label }}</strong>
                                    </button>
                                </div>
                            </div>
                            <div class="field-block">
                                <span class="field-label">可选时段</span>
                                <div class="slot-grid">
                                    <button
                                        v-for="slot in newSlots"
                                        :key="slot"
                                        class="time-chip"
                                        :class="{ active: newSlot === slot }"
                                        @click="newSlot = slot"
                                    >
                                        {{ slot }}
                                    </button>
                                </div>
                            </div>
                        </template>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-ghost" @click="closeReschedule">取消</button>
                        <button
                            class="btn btn-primary"
                            :disabled="!newDate || !newSlot || savingReschedule || scheduleLoading"
                            @click="confirmReschedule"
                        >
                            {{ savingReschedule ? '提交中...' : '确认改期' }}
                        </button>
                    </div>
                </div>
            </div>
        </transition>

        <transition name="fade">
            <div v-if="cancelOpen" class="dialog-mask" @click.self="closeCancel">
                <div class="dialog dialog-sm">
                    <div class="dialog-head">
                        <div>
                            <h3>取消预约</h3>
                            <p class="dialog-sub">确定取消与 {{ cancelTarget?.therapistName }} 的这次咨询吗？</p>
                        </div>
                        <button class="close" @click="closeCancel">
                            <AppIcon name="close" :size="18" />
                        </button>
                    </div>
                    <div class="cancel-info">
                        <span>{{ cancelTarget?.dateLabel }} {{ cancelTarget?.timeSlot }}</span>
                        <span>{{ cancelTarget?.mode }}咨询 · ¥{{ formatPrice(cancelTarget?.price) }}</span>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-ghost" @click="closeCancel">再想想</button>
                        <button class="btn btn-danger" :disabled="cancelling" @click="confirmCancel">
                            {{ cancelling ? '取消中...' : '确认取消' }}
                        </button>
                    </div>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { therapistApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const appointments = ref<any[]>([])
const loading = ref(true)
const status = ref('')

const rescheduleOpen = ref(false)
const activeAppointment = ref<any>(null)
const schedule = ref<any[]>([])
const scheduleLoading = ref(false)
const newDate = ref('')
const newSlot = ref('')
const savingReschedule = ref(false)

const cancelOpen = ref(false)
const cancelTarget = ref<any>(null)
const cancelling = ref(false)

const fallbackColor = 'linear-gradient(135deg,#3C3A8F,#7A78E8)'

const tabs = [
    { label: '全部', value: '' },
    { label: '待确认', value: '待确认' },
    { label: '已确认', value: '已确认' },
    { label: '已完成', value: '已完成' },
    { label: '已取消', value: '已取消' }
]

const visibleAppointments = computed(() => {
    if (!status.value) {
        return appointments.value
    }
    return appointments.value.filter((item) => item.status === status.value)
})

const counts = computed(() => {
    const result: Record<string, number> = {}
    appointments.value.forEach((item) => {
        result[item.status] = (result[item.status] || 0) + 1
    })
    return result
})

const summaryText = computed(
    () =>
        `${counts.value['待确认'] || 0} 个待确认 · ${counts.value['已确认'] || 0} 个已确认 · ${
            counts.value['已完成'] || 0
        } 个已完成`
)

const newSlots = computed<string[]>(() => {
    const day = schedule.value.find((item) => item.date === newDate.value)
    return day?.slots || []
})

function countOf(value: string) {
    return value ? counts.value[value] || 0 : appointments.value.length
}

function initial(name: string) {
    return String(name || '助').slice(0, 1)
}

function formatPrice(value: number) {
    return Number(value || 0).toFixed(2)
}

function modeIcon(mode: string) {
    if (mode === '语音') return 'phone'
    if (mode === '视频') return 'camera'
    return 'message'
}

function statusClass(value: string) {
    if (value === '已确认') return 'status-confirmed'
    if (value === '待确认') return 'status-pending'
    if (value === '已完成') return 'status-done'
    return 'status-cancelled'
}

function headNote(value: string) {
    if (value === '待确认') return '等待助眠师确认'
    if (value === '已确认') return '开始前 30 分钟提醒已开启'
    if (value === '已完成') return '本次咨询已完成'
    return '本次预约已取消'
}

function canJoin(item: any) {
    return ['待确认', '已确认', '已完成'].includes(item.status)
}

function canEdit(item: any) {
    return ['待确认', '已确认'].includes(item.status)
}

function resetReschedule() {
    activeAppointment.value = null
    schedule.value = []
    newDate.value = ''
    newSlot.value = ''
}

async function openReschedule(item: any) {
    activeAppointment.value = item
    rescheduleOpen.value = true
    schedule.value = []
    newDate.value = ''
    newSlot.value = ''
    scheduleLoading.value = true
    try {
        const detail: any = await therapistApi.detail(item.therapistId)
        schedule.value = detail?.schedule || []
        if (schedule.value.length > 0) {
            newDate.value = schedule.value[0].date
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        scheduleLoading.value = false
    }
}

function selectNewDate(day: any) {
    newDate.value = day.date
    newSlot.value = ''
}

function closeReschedule() {
    if (savingReschedule.value) {
        return
    }
    rescheduleOpen.value = false
    resetReschedule()
}

async function confirmReschedule() {
    if (!activeAppointment.value || !newDate.value || !newSlot.value || savingReschedule.value) {
        return
    }
    savingReschedule.value = true
    try {
        await therapistApi.reschedule(activeAppointment.value.id, {
            date: newDate.value,
            timeSlot: newSlot.value
        })
        toast.success('改期成功，等待助眠师确认')
        rescheduleOpen.value = false
        resetReschedule()
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        savingReschedule.value = false
    }
}

function askCancel(item: any) {
    cancelTarget.value = item
    cancelOpen.value = true
}

function closeCancel() {
    if (cancelling.value) {
        return
    }
    cancelOpen.value = false
    cancelTarget.value = null
}

async function confirmCancel() {
    if (!cancelTarget.value || cancelling.value) {
        return
    }
    cancelling.value = true
    try {
        await therapistApi.cancel(cancelTarget.value.id)
        toast.success('预约已取消')
        cancelOpen.value = false
        cancelTarget.value = null
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        cancelling.value = false
    }
}

async function load() {
    loading.value = true
    try {
        const data: any = await therapistApi.appointments()
        appointments.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        appointments.value = []
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.tab-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 16px;
}

.tab-group {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
}

.filter-chip {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.filter-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.filter-chip.active {
    background: var(--brand);
    border-color: var(--brand);
    color: #fff;
    font-weight: 600;
}

.tab-count {
    min-width: 17px;
    height: 17px;
    padding: 0 5px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.filter-chip.active .tab-count {
    background: rgba(255, 255, 255, 0.22);
    color: #fff;
}

.tab-tip {
    color: var(--muted);
    font-size: 12px;
}

.appt-list {
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.appt-card {
    padding: 18px 20px;
    border-radius: 18px;
}

.appt-card.upcoming {
    border-color: var(--brand);
}

.appt-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding-bottom: 12px;
}

.appt-no {
    color: var(--muted);
    font-size: 11px;
}

.head-note {
    color: var(--muted-2);
    font-size: 10px;
}

.status-tag {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 600;
}

.status-tag .dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: currentColor;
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

.appt-body {
    display: flex;
    align-items: center;
    gap: 16px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
}

.appt-avatar {
    width: 48px;
    height: 48px;
    font-size: 16px;
}

.appt-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.name-row {
    display: flex;
    align-items: center;
    gap: 8px;
}

.name-row strong {
    font-size: 14px;
    font-weight: 600;
}

.title-tag {
    height: 20px;
    padding: 0 6px;
    border-radius: 5px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.meta-row {
    display: flex;
    align-items: center;
    gap: 16px;
    flex-wrap: wrap;
    color: var(--muted);
    font-size: 11px;
}

.meta-row span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
}

.appt-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
}

.btn-sm {
    height: 32px;
    padding: 0 14px;
    border-radius: 9px;
    font-size: 12px;
}

.danger-text {
    color: var(--danger);
}

.remark {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid var(--line-2);
    color: var(--muted);
    font-size: 11px;
}

.empty-card {
    padding: 56px 24px;
    display: flex;
    flex-direction: column;
    align-items: center;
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

.is-skeleton {
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.sk-line {
    height: 12px;
}

.sk-line.w20 {
    width: 20%;
}

.sk-line.w30 {
    width: 30%;
}

.sk-line.w40 {
    width: 40%;
}

.sk-line.w70 {
    width: 70%;
}

.sk-avatar {
    width: 48px;
    height: 48px;
    border-radius: 999px;
}

.sk-stack {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.sk-action {
    width: 120px;
    height: 32px;
    border-radius: 9px;
}

.dialog-mask {
    position: fixed;
    inset: 0;
    z-index: 90;
    background: rgba(11, 11, 16, 0.38);
    display: flex;
    align-items: center;
    justify-content: center;
}

.dialog {
    width: 560px;
    max-height: 86vh;
    overflow-y: auto;
    background: var(--card);
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
}

.dialog-sm {
    width: 440px;
}

.dialog-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}

.dialog-head h3 {
    font-size: 19px;
    font-weight: 600;
}

.dialog-sub {
    margin-top: 5px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.close {
    color: var(--muted);
}

.dialog-body {
    margin-top: 20px;
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.dialog-loading {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding: 6px 0;
}

.sk-block {
    height: 130px;
    border-radius: 12px;
}

.field-block {
    display: flex;
    flex-direction: column;
}

.date-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 8px;
    margin-top: 8px;
}

.date-chip {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 1px;
    padding: 8px 4px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
}

.date-chip span {
    color: var(--muted);
    font-size: 10px;
}

.date-chip strong {
    font-size: 11px;
    font-weight: 600;
}

.date-chip:hover {
    border-color: var(--brand);
}

.date-chip.active {
    background: var(--brand-soft);
    border-color: var(--brand);
}

.date-chip.active span,
.date-chip.active strong {
    color: var(--brand);
}

.slot-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
    margin-top: 8px;
}

.time-chip {
    height: 36px;
    border-radius: 9px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 12px;
}

.time-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.time-chip.active {
    background: var(--brand);
    border-color: var(--brand);
    color: #fff;
    font-weight: 600;
}

.cancel-info {
    margin: 18px 0;
    padding: 14px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    display: flex;
    flex-direction: column;
    gap: 4px;
    font-size: 12px;
    color: var(--ink-2);
}

.dialog-foot {
    margin-top: 24px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}
</style>

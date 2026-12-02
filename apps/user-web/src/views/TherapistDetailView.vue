<template>
    <div class="page">
        <div class="page-head">
            <div>
                <button class="back-link" @click="router.push('/therapists')">
                    <AppIcon name="left" :size="14" />返回找助眠师
                </button>
                <h1 class="page-title">{{ therapist ? therapist.name : '助眠师详情' }}</h1>
                <p class="page-sub">
                    <template v-if="therapist">
                        {{ therapist.title }} · 从业 {{ therapist.years }} 年 · 已服务
                        {{ formatNumber(therapist.serviceCount) }} 次
                    </template>
                    <template v-else>查看助眠师资料与可预约时段</template>
                </p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/appointments')">
                <AppIcon name="calendar" :size="15" />我的预约
            </button>
        </div>

        <div v-if="loading" class="detail-grid">
            <div class="left-col">
                <section class="card profile-card">
                    <div class="profile-head">
                        <span class="skeleton sk-avatar" />
                        <div class="sk-stack">
                            <span class="skeleton sk-line w40" />
                            <span class="skeleton sk-line w60" />
                            <span class="skeleton sk-line w75" />
                        </div>
                    </div>
                    <div class="stats-row">
                        <span class="skeleton sk-stat" />
                        <span class="skeleton sk-stat" />
                        <span class="skeleton sk-stat" />
                    </div>
                    <span class="skeleton sk-line" />
                    <span class="skeleton sk-line w75" />
                </section>
                <section class="card schedule-card">
                    <span class="skeleton sk-line w30" />
                    <span class="skeleton sk-line" />
                    <span class="skeleton sk-line" />
                    <span class="skeleton sk-line w75" />
                </section>
            </div>
            <aside class="right-col">
                <section class="card booking-card">
                    <span class="skeleton sk-line w40" />
                    <span class="skeleton sk-line" />
                    <span class="skeleton sk-line" />
                    <span class="skeleton sk-line w75" />
                    <span class="skeleton sk-submit" />
                </section>
            </aside>
        </div>

        <div v-else-if="!therapist" class="card empty-card">
            <AppIcon name="user" :size="30" class="muted-2" />
            <div class="empty-text">
                <strong>没有找到这位助眠师</strong>
                <span>可能已下线，去看看其他助眠师吧</span>
            </div>
            <div class="row gap-10">
                <button class="btn btn-ghost" @click="load">重新加载</button>
                <button class="btn btn-primary" @click="router.push('/therapists')">返回列表</button>
            </div>
        </div>

        <div v-else class="detail-grid">
            <div class="left-col">
                <section class="card profile-card">
                    <div class="profile-head">
                        <span class="avatar profile-avatar" :style="{ background: therapist.avatarColor || fallbackColor }">
                            {{ initial(therapist.name) }}
                        </span>
                        <div class="profile-main">
                            <div class="name-row">
                                <strong>{{ therapist.name }}</strong>
                                <span class="state" :class="{ off: !therapist.available }">
                                    <i class="state-dot" />{{ therapist.available ? '今日可约' : '今日约满' }}
                                </span>
                            </div>
                            <span class="profile-title">{{ therapist.title }}</span>
                            <span class="profile-sub">从业 {{ therapist.years }} 年 · {{ firstCertificate }}</span>
                            <div class="specialty-row">
                                <span v-for="tag in splitList(therapist.specialties)" :key="tag">{{ tag }}</span>
                            </div>
                        </div>
                    </div>

                    <div class="stats-row">
                        <div class="stat">
                            <span class="rating"><AppIcon name="star" :size="13" />{{ therapist.rating }}</span>
                            <i>评分</i>
                        </div>
                        <i class="v-line" />
                        <div class="stat">
                            <strong>{{ formatNumber(therapist.serviceCount) }}</strong>
                            <i>咨询次数</i>
                        </div>
                        <i class="v-line" />
                        <div class="stat">
                            <strong>{{ therapist.years }} 年</strong>
                            <i>从业年限</i>
                        </div>
                    </div>

                    <div class="profile-section">
                        <span class="section-caption">个人简介</span>
                        <p>{{ therapist.intro }}</p>
                    </div>

                    <div class="profile-section">
                        <span class="section-caption">资质认证</span>
                        <div class="cert-list">
                            <span v-for="cert in splitList(therapist.certificates)" :key="cert" class="cert-row">
                                <AppIcon name="checkCircle" :size="15" class="cert-icon" />{{ cert }}
                            </span>
                            <span class="cert-row">
                                <AppIcon name="shield" :size="15" class="cert-icon" />平台实名与背景审核已通过
                            </span>
                        </div>
                    </div>

                    <div class="profile-section">
                        <span class="section-caption">支持方式</span>
                        <div class="mode-tags">
                            <span v-for="item in modeList" :key="item">
                                <AppIcon :name="modeIcon(item)" :size="14" />{{ item }}咨询
                            </span>
                        </div>
                    </div>
                </section>

                <section class="card schedule-card">
                    <div class="section-head">
                        <span class="section-title">未来 7 天排班</span>
                        <span class="text-xs muted">点击时段可直接选中</span>
                    </div>
                    <div v-if="schedule.length === 0" class="empty">暂未开放排班</div>
                    <div v-else class="schedule-list">
                        <div v-for="day in schedule" :key="day.date" class="schedule-day">
                            <div class="day-label">
                                <strong>{{ day.week }}</strong>
                                <span>{{ day.label }}</span>
                            </div>
                            <div class="slot-row">
                                <button
                                    v-for="slot in day.slots"
                                    :key="slot"
                                    class="slot-chip"
                                    :class="{ active: selectedDate === day.date && selectedSlot === slot }"
                                    @click="pickSlot(day, slot)"
                                >
                                    {{ slot }}
                                </button>
                            </div>
                        </div>
                    </div>
                </section>

                <section class="card review-card">
                    <div class="section-head">
                        <span class="section-title">用户评价</span>
                        <span class="text-xs muted">共 {{ reviews.length }} 条</span>
                    </div>
                    <div class="review-summary">
                        <strong>{{ therapist.rating }}</strong>
                        <div class="stars">
                            <AppIcon
                                v-for="n in 5"
                                :key="n"
                                name="star"
                                :size="14"
                                :class="n <= Math.round(therapist.rating) ? 'star-on' : 'star-off'"
                            />
                        </div>
                        <span class="text-xs muted">来自真实咨询用户</span>
                    </div>
                    <div v-if="reviews.length === 0" class="empty">还没有评价</div>
                    <div v-for="(review, index) in reviews" :key="index" class="review-item">
                        <span class="avatar review-avatar" :style="{ background: reviewColors[index % reviewColors.length] }">
                            {{ initial(review.name) }}
                        </span>
                        <div class="review-main">
                            <div class="review-head">
                                <strong>{{ review.name }}</strong>
                                <span class="stars small">
                                    <AppIcon
                                        v-for="n in 5"
                                        :key="n"
                                        name="star"
                                        :size="11"
                                        :class="n <= review.score ? 'star-on' : 'star-off'"
                                    />
                                </span>
                            </div>
                            <p>{{ review.content }}</p>
                        </div>
                    </div>
                </section>
            </div>

            <aside class="right-col">
                <section class="card booking-card">
                    <div class="booking-head">
                        <div>
                            <span class="section-caption">预约咨询</span>
                            <div class="booking-price"><em>¥</em>{{ therapist.price }}<i>起 / 次</i></div>
                        </div>
                        <span class="tag" :class="therapist.available ? 'tag-success' : 'tag-gray'">
                            {{ therapist.available ? '可预约' : '约满' }}
                        </span>
                    </div>

                    <div class="booking-field">
                        <span class="field-label">选择日期</span>
                        <div class="date-grid">
                            <button
                                v-for="day in schedule"
                                :key="day.date"
                                class="date-chip"
                                :class="{ active: selectedDate === day.date }"
                                @click="selectDate(day)"
                            >
                                <span>{{ day.week }}</span>
                                <strong>{{ shortDay(day) }}</strong>
                            </button>
                        </div>
                    </div>

                    <div class="booking-field">
                        <span class="field-label">选择时段</span>
                        <div class="slot-grid">
                            <button
                                v-for="slot in currentSlots"
                                :key="slot"
                                class="time-chip"
                                :class="{ active: selectedSlot === slot }"
                                @click="selectedSlot = slot"
                            >
                                {{ slot }}
                            </button>
                        </div>
                        <p v-if="!selectedDay" class="field-hint">请先选择日期</p>
                    </div>

                    <div class="booking-field">
                        <span class="field-label">咨询方式</span>
                        <div class="mode-grid">
                            <button
                                v-for="item in modeList"
                                :key="item"
                                class="mode-chip"
                                :class="{ active: selectedMode === item }"
                                @click="selectedMode = item"
                            >
                                <AppIcon :name="modeIcon(item)" :size="15" />{{ item }}
                            </button>
                        </div>
                    </div>

                    <div class="booking-field">
                        <span class="field-label">备注（选填）</span>
                        <textarea
                            v-model="remark"
                            class="input remark-input"
                            rows="3"
                            maxlength="200"
                            placeholder="简单描述你想咨询的问题"
                        />
                    </div>

                    <div v-if="selectedDay && selectedSlot && selectedMode" class="booking-summary">
                        <span>{{ selectedDay.label }} {{ selectedSlot }}</span>
                        <strong>{{ selectedMode }}咨询</strong>
                    </div>

                    <button class="btn btn-primary btn-lg btn-block" :disabled="!canSubmit" @click="submit">
                        {{ submitting ? '提交中...' : '确认预约' }}
                    </button>
                    <p class="booking-note">提交后等待助眠师确认，可在「我的预约」查看进度</p>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { therapistApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()
const id = String(route.params.id || '')

const therapist = ref<any>(null)
const loading = ref(true)
const selectedDate = ref('')
const selectedSlot = ref('')
const selectedMode = ref('')
const remark = ref('')
const submitting = ref(false)

const fallbackColor = 'linear-gradient(135deg,#3C3A8F,#7A78E8)'
const reviewColors = [
    'linear-gradient(135deg,#3C3A8F,#7A78E8)',
    'linear-gradient(135deg,#1F3D2B,#4E7D5A)',
    'linear-gradient(135deg,#7A4B2A,#C98B5E)',
    'linear-gradient(135deg,#2B2A55,#6E6BC9)'
]

const schedule = computed<any[]>(() => therapist.value?.schedule || [])
const reviews = computed<any[]>(() => therapist.value?.reviews || [])
const modeList = computed<string[]>(() => splitList(therapist.value?.modes))
const selectedDay = computed<any>(() => schedule.value.find((day) => day.date === selectedDate.value) || null)
const currentSlots = computed<string[]>(() => selectedDay.value?.slots || [])
const firstCertificate = computed(() => splitList(therapist.value?.certificates)[0] || '平台认证')
const canSubmit = computed(
    () => Boolean(selectedDate.value && selectedSlot.value && selectedMode.value) && !submitting.value
)

function initial(name: string) {
    return String(name || '助').slice(0, 1)
}

function splitList(value: string) {
    return String(value || '')
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean)
}

function formatNumber(value: number) {
    return (value || 0).toLocaleString('zh-CN')
}

function shortDay(day: any) {
    const match = String(day?.label || '').match(/(\d+)\s*日/)
    if (match) {
        return match[1]
    }
    return String(day?.date || '').slice(-2)
}

function modeIcon(mode: string) {
    if (mode === '语音') return 'phone'
    if (mode === '视频') return 'camera'
    return 'message'
}

function selectDate(day: any) {
    selectedDate.value = day.date
    if (selectedSlot.value && !(day.slots || []).includes(selectedSlot.value)) {
        selectedSlot.value = ''
    }
}

function pickSlot(day: any, slot: string) {
    selectedDate.value = day.date
    selectedSlot.value = slot
}

async function submit() {
    if (!canSubmit.value) {
        toast('请选择日期、时段与咨询方式')
        return
    }
    submitting.value = true
    try {
        await therapistApi.create({
            therapistId: therapist.value.id,
            date: selectedDate.value,
            timeSlot: selectedSlot.value,
            mode: selectedMode.value,
            remark: remark.value.trim()
        })
        toast.success('预约成功，等待助眠师确认')
        router.push('/appointments')
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        submitting.value = false
    }
}

async function load() {
    loading.value = true
    try {
        const data: any = await therapistApi.detail(id)
        therapist.value = data || null
        if (therapist.value && !selectedMode.value) {
            const modes = splitList(therapist.value.modes)
            selectedMode.value = modes[0] || ''
        }
    } catch (error: any) {
        therapist.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.back-link {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    margin-bottom: 10px;
    color: var(--muted);
    font-size: 12px;
}

.back-link:hover {
    color: var(--brand);
}

.detail-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 360px;
    gap: 20px;
    align-items: start;
}

.left-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
    min-width: 0;
}

.right-col {
    position: sticky;
    top: 20px;
}

.profile-card,
.schedule-card,
.review-card,
.booking-card {
    padding: 24px;
    border-radius: 18px;
}

.profile-head {
    display: flex;
    gap: 18px;
}

.profile-avatar {
    width: 84px;
    height: 84px;
    border-radius: 20px;
    font-size: 28px;
    flex-shrink: 0;
}

.profile-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.name-row {
    display: flex;
    align-items: center;
    gap: 10px;
}

.name-row strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.state {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 22px;
    padding: 0 9px;
    border-radius: 999px;
    background: var(--success-soft);
    color: var(--success-deep);
    font-size: 10px;
    font-weight: 600;
}

.state.off {
    background: var(--fill);
    color: var(--muted);
}

.state-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: currentColor;
}

.profile-title {
    color: var(--muted);
    font-size: 12px;
}

.profile-sub {
    color: var(--muted-2);
    font-size: 11px;
}

.specialty-row {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
    margin-top: 2px;
}

.specialty-row span {
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.stats-row {
    display: flex;
    align-items: center;
    margin-top: 20px;
    padding: 16px 0;
    border-top: 1px solid var(--line-2);
    border-bottom: 1px solid var(--line-2);
}

.stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
}

.stat strong {
    font-size: 17px;
    font-weight: 600;
}

.stat i {
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
}

.rating {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: #FF9500;
    font-weight: 600;
    font-size: 16px;
}

.v-line {
    width: 1px;
    height: 32px;
    background: var(--line-2);
}

.profile-section {
    margin-top: 18px;
}

.section-caption {
    display: block;
    color: var(--ink);
    font-size: 13px;
    font-weight: 600;
}

.profile-section p {
    margin-top: 8px;
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.85;
}

.cert-list {
    margin-top: 6px;
    display: flex;
    flex-direction: column;
}

.cert-row {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 9px 0;
    color: var(--ink-2);
    font-size: 12px;
    border-bottom: 1px solid var(--line-2);
}

.cert-row:last-child {
    border-bottom: none;
}

.cert-icon {
    color: var(--success);
}

.mode-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 10px;
}

.mode-tags span {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 28px;
    padding: 0 10px;
    border-radius: 8px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    color: var(--ink-2);
    font-size: 11px;
}

.schedule-card .section-head,
.review-card .section-head {
    padding-bottom: 6px;
}

.text-xs {
    font-size: 11px;
}

.schedule-list {
    margin-top: 6px;
}

.schedule-day {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 11px 0;
    border-bottom: 1px solid var(--line-2);
}

.schedule-day:last-child {
    border-bottom: none;
    padding-bottom: 0;
}

.day-label {
    width: 82px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    gap: 1px;
}

.day-label strong {
    font-size: 12px;
    font-weight: 600;
}

.day-label span {
    color: var(--muted);
    font-size: 11px;
}

.slot-row {
    flex: 1;
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
}

.slot-chip {
    flex: 1;
    min-width: 108px;
    height: 32px;
    border-radius: 8px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 11px;
}

.slot-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.slot-chip.active {
    background: var(--brand-soft);
    border-color: var(--brand);
    color: var(--brand);
    font-weight: 600;
}

.review-summary {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 0 16px;
    border-bottom: 1px solid var(--line-2);
}

.review-summary > strong {
    font-size: 28px;
    font-weight: 600;
    line-height: 1;
}

.stars {
    display: flex;
    gap: 3px;
}

.stars.small {
    gap: 2px;
}

.star-on {
    color: #FF9500;
}

.star-off {
    color: var(--muted-2);
}

.review-item {
    display: flex;
    gap: 12px;
    padding-top: 16px;
}

.review-avatar {
    width: 36px;
    height: 36px;
    font-size: 12px;
}

.review-main {
    flex: 1;
    min-width: 0;
}

.review-head {
    display: flex;
    align-items: center;
    gap: 10px;
}

.review-head strong {
    font-size: 12px;
    font-weight: 600;
}

.review-main p {
    margin-top: 6px;
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.75;
}

.booking-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    padding-bottom: 16px;
    border-bottom: 1px solid var(--line-2);
}

.booking-price {
    margin-top: 4px;
    font-size: 24px;
    font-weight: 600;
    line-height: 1.2;
}

.booking-price em {
    font-size: 13px;
    font-style: normal;
    font-weight: 500;
    margin-right: 1px;
}

.booking-price i {
    margin-left: 4px;
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
}

.booking-field {
    margin-top: 18px;
}

.date-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 8px;
}

.date-chip {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 1px;
    padding: 8px 2px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    transition: border-color 0.15s, background 0.15s;
}

.date-chip span {
    color: var(--muted);
    font-size: 10px;
}

.date-chip strong {
    font-size: 13px;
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

.field-hint {
    margin-top: 8px;
    color: var(--muted-2);
    font-size: 11px;
}

.mode-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
}

.mode-chip {
    height: 36px;
    border-radius: 9px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 5px;
}

.mode-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.mode-chip.active {
    background: var(--brand-soft);
    border-color: var(--brand);
    color: var(--brand);
    font-weight: 600;
}

.remark-input {
    font-size: 12px;
    min-height: 74px;
}

.booking-summary {
    margin-top: 18px;
    padding: 12px 14px;
    border-radius: 10px;
    background: var(--brand-soft-2);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
}

.booking-summary span {
    color: var(--ink-2);
    font-size: 12px;
}

.booking-summary strong {
    color: var(--brand);
    font-size: 12px;
    font-weight: 600;
}

.booking-card .btn-block {
    margin-top: 16px;
}

.booking-note {
    margin-top: 10px;
    color: var(--muted-2);
    font-size: 10px;
    line-height: 1.5;
    text-align: center;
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

.sk-avatar {
    width: 84px;
    height: 84px;
    border-radius: 20px;
}

.sk-stack {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding-top: 6px;
}

.sk-line {
    height: 12px;
    width: 100%;
}

.sk-line.w30 {
    width: 30%;
}

.sk-line.w40 {
    width: 40%;
}

.sk-line.w60 {
    width: 60%;
}

.sk-line.w75 {
    width: 75%;
}

.stats-row .sk-stat {
    flex: 1;
    height: 36px;
    margin: 0 12px;
}

.sk-submit {
    display: block;
    height: 44px;
    margin-top: 18px;
    border-radius: 12px;
}

@media (max-width: 1200px) {
    .detail-grid {
        grid-template-columns: minmax(0, 1fr) 320px;
    }
}
</style>

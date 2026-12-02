<template>
    <div class="page">
        <div class="page-head">
            <div>
                <div class="row gap-10">
                    <h1 class="page-title">{{ plan ? plan.title : '我的助眠计划' }}</h1>
                    <span v-if="plan" class="tag">进行中</span>
                </div>
                <p class="page-sub">
                    <template v-if="plan">
                        第 {{ plan.currentDay }}/{{ plan.days }} 天
                        <span class="dot-sep" />
                        每日约 20 分钟
                        <span class="dot-sep" />
                        已连续打卡 {{ streak }} 天
                    </template>
                    <template v-else>按计划完成每日任务，逐步建立稳定的入睡节律</template>
                </p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="openSwitch">
                    <AppIcon name="refresh" :size="15" />切换计划
                </button>
                <button v-if="plan" class="btn btn-ghost exit-btn" @click="exitOpen = true">
                    <AppIcon name="logout" :size="15" />退出计划
                </button>
            </div>
        </div>

        <div v-if="loading" class="three-col">
            <div class="card skeleton-card">
                <div class="skeleton" style="width: 176px; height: 176px; border-radius: 999px; margin: 0 auto" />
                <div class="skeleton" style="height: 42px; margin-top: 24px" />
            </div>
            <div class="main-col">
                <div class="card skeleton-card">
                    <div class="skeleton" style="height: 22px; width: 140px" />
                    <div class="skeleton" style="height: 56px; margin-top: 20px" />
                    <div class="skeleton" style="height: 56px; margin-top: 12px" />
                    <div class="skeleton" style="height: 56px; margin-top: 12px" />
                </div>
                <div class="card skeleton-card">
                    <div class="skeleton" style="height: 22px; width: 120px" />
                    <div class="skeleton" style="height: 44px; margin-top: 16px" />
                    <div class="skeleton" style="height: 44px; margin-top: 12px" />
                </div>
            </div>
            <div class="side-col">
                <div class="card skeleton-card">
                    <div class="skeleton" style="height: 150px" />
                </div>
                <div class="card skeleton-card">
                    <div class="skeleton" style="height: 110px" />
                </div>
            </div>
        </div>

        <section v-else-if="!plan" class="card empty-plan">
            <span class="empty-icon"><AppIcon name="target" :size="30" /></span>
            <h3>还没有加入助眠计划</h3>
            <p>选一个适合你的计划，从今晚开始，每天完成一点小任务。</p>
            <button class="btn btn-primary btn-lg" @click="openSwitch">
                <AppIcon name="plus" :size="15" />去选择计划
            </button>
        </section>

        <div v-else class="three-col">
            <aside class="left-col">
                <section class="card progress-card">
                    <div class="progress-ring" :style="{ background: `conic-gradient(#5E5CE6 ${progress}%, #F2F2F7 0)` }">
                        <div class="ring-inner">
                            <strong>{{ progress }}%</strong>
                            <span>已完成 {{ plan.currentDay }} / {{ plan.days }} 天</span>
                        </div>
                    </div>
                    <div class="divider-soft" />
                    <div class="stat-row">
                        <div class="stat">
                            <strong>{{ streak }}</strong>
                            <span>连续打卡</span>
                        </div>
                        <i class="v-divider" />
                        <div class="stat">
                            <strong>{{ plan.totalCheckins || 0 }}</strong>
                            <span>累计打卡</span>
                        </div>
                    </div>
                </section>

                <section class="card info-card">
                    <span class="card-heading">关于本计划</span>
                    <p class="info-desc">{{ plan.description }}</p>
                    <div class="tag-row">
                        <span class="mini-tag">{{ plan.goal }}</span>
                        <span class="mini-tag">{{ plan.days }} 天</span>
                        <span class="mini-tag">{{ formatParticipants(plan.participants) }}参与</span>
                    </div>
                </section>

                <section class="card badge-card">
                    <div class="section-head">
                        <span class="card-heading">我的徽章</span>
                        <span class="muted" style="font-size: 11px">{{ earnedBadges }} / {{ badges.length }}</span>
                    </div>
                    <div class="badge-row">
                        <div
                            v-for="badge in badges"
                            :key="badge.name"
                            class="badge"
                            :class="{ locked: !badge.earned }"
                            :title="badge.name"
                        >
                            <AppIcon :name="badge.icon" :size="22" />
                        </div>
                    </div>
                    <p class="badge-note">{{ nextBadgeText }}</p>
                </section>
            </aside>

            <main class="main-col">
                <section class="card task-card">
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="card-heading">今日任务</span>
                            <span class="tag">{{ todayDone }} / {{ todayTotal }} 完成</span>
                        </div>
                        <span class="muted-2" style="font-size: 11px">{{ todayLabel }}</span>
                    </div>

                    <div class="task-list">
                        <div v-if="todayTasks.length === 0" class="empty" style="padding: 24px 0">
                            今天没有安排任务，好好休息
                        </div>
                        <div v-for="task in todayTasks" :key="task.id" class="task-row">
                            <div class="task-main">
                                <button
                                    class="check-btn"
                                    :class="{ done: task.done }"
                                    :disabled="task.done || checkingId === task.id"
                                    @click="checkinTask(task)"
                                >
                                    <AppIcon :name="task.done ? 'checkCircle' : 'circle'" :size="20" />
                                </button>
                                <span class="task-icon" :class="{ done: task.done }">
                                    <AppIcon :name="taskMeta(task.type).icon" :size="16" />
                                </span>
                                <div class="task-text">
                                    <strong :class="{ done: task.done }">{{ task.title }}</strong>
                                    <span>{{ taskMeta(task.type).label }} · {{ taskMeta(task.type).hint }}</span>
                                </div>
                            </div>
                            <div class="task-action">
                                <span v-if="task.done" class="task-done-text">已完成</span>
                                <button
                                    v-else
                                    class="btn btn-soft small-btn"
                                    :disabled="checkingId === task.id"
                                    @click="checkinTask(task)"
                                >
                                    {{ checkingId === task.id ? '打卡中...' : '打卡' }}
                                </button>
                            </div>
                        </div>
                    </div>

                    <div v-if="allDone" class="all-done">
                        <AppIcon name="checkCircle" :size="17" />
                        <span>今日任务已全部完成，连续打卡 {{ streak }} 天，继续保持</span>
                    </div>
                    <div v-else-if="todayTotal > 0" class="checkin-bar">
                        <div class="checkin-disabled">
                            <AppIcon name="circle" :size="15" />
                            <span>还有 {{ remainingCount }} 项任务未完成</span>
                        </div>
                    </div>
                    <p class="task-note">
                        <AppIcon name="help" :size="12" />
                        点击任意未完成任务的「打卡」即可单独记录，完成后会自动写入打卡日历
                    </p>
                </section>

                <section class="card schedule-card">
                    <div class="section-head" style="padding-bottom: 4px">
                        <span class="card-heading">计划日程</span>
                        <div class="legend">
                            <span class="legend-item"><i class="dot done" />已完成</span>
                            <span class="legend-item"><i class="dot current" />进行中</span>
                            <span class="legend-item"><i class="dot todo" />未开始</span>
                        </div>
                    </div>
                    <div class="schedule-list">
                        <div v-if="schedule.length === 0" class="empty" style="padding: 24px 0">
                            暂无日程数据，请稍后刷新
                        </div>
                        <div
                            v-for="day in schedule"
                            :key="day.day"
                            class="schedule-row"
                            :class="{ current: day.day === plan.currentDay }"
                        >
                            <div class="day-label">
                                <strong :class="{ current: day.day === plan.currentDay }">第 {{ day.day }} 天</strong>
                                <span>{{ day.day === plan.currentDay ? '今天' : dayDate(day.day) }}</span>
                            </div>
                            <i class="dot" :class="dayStatus(day.day)" />
                            <span class="day-tasks">{{ dayTaskTitle(day) }}</span>
                            <span class="status-tag" :class="dayStatus(day.day)">{{ statusText(day.day) }}</span>
                        </div>
                    </div>
                </section>

                <section class="card calendar-card">
                    <div class="section-head">
                        <span class="card-heading">{{ calendarTitle }}</span>
                        <div class="row gap-8">
                            <button class="cal-arrow" @click="shiftMonth(-1)"><AppIcon name="left" :size="15" /></button>
                            <button class="cal-arrow" @click="shiftMonth(1)"><AppIcon name="right" :size="15" /></button>
                        </div>
                    </div>
                    <div class="calendar">
                        <div class="cal-head">
                            <span v-for="week in weekdays" :key="week">{{ week }}</span>
                        </div>
                        <div class="cal-grid">
                            <div v-for="(cell, index) in calendarDays" :key="index" class="cal-cell">
                                <span
                                    v-if="cell"
                                    class="cal-day"
                                    :class="{
                                        checked: checkinSet.has(cell.date),
                                        today: cell.date === todayString
                                    }"
                                >
                                    {{ cell.day }}
                                </span>
                            </div>
                        </div>
                    </div>
                    <div class="cal-legend">
                        <span class="legend-item"><i class="dot current" />已打卡</span>
                        <span class="legend-item"><i class="dot-ring" />今天</span>
                        <span class="cal-total">本期累计打卡 {{ plan.totalCheckins || 0 }} 天</span>
                    </div>
                </section>
            </main>

            <aside class="side-col">
                <section class="motivate-card">
                    <div class="row gap-6">
                        <AppIcon name="sparkle" :size="14" style="color: #a5a3f5" />
                        <span class="motivate-tag">今晚的小目标</span>
                    </div>
                    <h3>{{ allDone ? '今天已经圆满啦' : `再完成 ${remainingCount} 项，就完成今天` }}</h3>
                    <p>第 {{ plan.currentDay }} 天 · 连续打卡 {{ streak }} 天</p>
                    <div class="motivate-progress"><span :style="{ width: `${todayPercent}%` }" /></div>
                    <button class="motivate-btn" @click="router.push('/sounds')">去听助眠音频</button>
                </section>

                <section class="card tip-card">
                    <span class="card-heading">给你的建议</span>
                    <div v-for="(tip, index) in tips" :key="tip.title" class="tip-item">
                        <span class="tip-index">{{ index + 1 }}</span>
                        <div class="tip-text">
                            <strong>{{ tip.title }}</strong>
                            <span>{{ tip.desc }}</span>
                        </div>
                    </div>
                </section>

                <section class="card participation-card">
                    <span class="card-heading">和你一起</span>
                    <div class="participants">
                        <div class="avatar-stack">
                            <span class="avatar mini" style="background: #3c3a8f">夜</span>
                            <span class="avatar mini" style="background: #7a78e8">栖</span>
                            <span class="avatar mini" style="background: #b9b8f5">眠</span>
                        </div>
                        <p>{{ formatParticipants(plan.participants) }}人正在坚持这个计划</p>
                    </div>
                </section>
            </aside>
        </div>

        <transition name="fade">
            <div v-if="switchOpen" class="dialog-mask" @click.self="switchOpen = false">
                <div class="dialog switch-dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>切换计划</h3>
                            <p class="dialog-sub">选择另一个计划加入，当前计划不会自动退出</p>
                        </div>
                        <button class="close" @click="switchOpen = false">
                            <AppIcon name="close" :size="18" />
                        </button>
                    </div>
                    <div class="dialog-body">
                        <div v-if="plansLoading" class="empty">正在加载计划...</div>
                        <div v-else-if="otherPlans.length === 0" class="empty">暂无其它可加入的计划</div>
                        <div v-for="item in otherPlans" :key="item.id" class="plan-option">
                            <span class="plan-cover" :style="{ background: item.coverColor }">
                                <AppIcon name="target" :size="18" />
                            </span>
                            <div class="plan-option-main">
                                <div class="row gap-8">
                                    <strong>{{ item.title }}</strong>
                                    <span v-if="item.joined" class="tag tag-gray">已加入</span>
                                </div>
                                <span class="plan-option-sub">{{ item.subtitle }}</span>
                                <span class="plan-option-meta">
                                    {{ item.days }} 天 · {{ item.goal }} · {{ formatParticipants(item.participants) }}人参与
                                </span>
                            </div>
                            <button
                                class="btn btn-primary small-btn"
                                :disabled="item.joined || joiningId === item.id"
                                @click="joinPlan(item)"
                            >
                                {{ item.joined ? '已加入' : joiningId === item.id ? '加入中...' : '加入' }}
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        </transition>

        <transition name="fade">
            <div v-if="exitOpen" class="dialog-mask" @click.self="exitOpen = false">
                <div class="dialog confirm-dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>退出当前计划？</h3>
                            <p class="dialog-sub">退出后已获得的进度与徽章将无法继续累计</p>
                        </div>
                        <button class="close" @click="exitOpen = false">
                            <AppIcon name="close" :size="18" />
                        </button>
                    </div>
                    <div class="dialog-body">
                        <div class="confirm-tip">
                            <AppIcon name="help" :size="15" />
                            <span>当前版本暂不支持在线退出计划，如需帮助请联系客服。</span>
                        </div>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-ghost" @click="exitOpen = false">再坚持一下</button>
                        <button class="btn btn-danger" @click="confirmExit">确认退出</button>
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
import { planApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const loading = ref(true)
const plan = ref<any>(null)
const schedule = ref<any[]>([])
const plans = ref<any[]>([])
const plansLoading = ref(false)
const switchOpen = ref(false)
const exitOpen = ref(false)
const checkingId = ref<number | null>(null)
const joiningId = ref<number | null>(null)
const calendarMonth = ref(new Date())

const weekdays = ['一', '二', '三', '四', '五', '六', '日']

const taskMetaMap: Record<string, { icon: string; label: string; hint: string }> = {
    listen: { icon: 'headphone', label: '音频任务', hint: '约 15 分钟' },
    breath: { icon: 'wave', label: '练习任务', hint: '约 5 分钟' },
    record: { icon: 'edit', label: '记录任务', hint: '明日 08:00 前完成即可' },
    habit: { icon: 'moon', label: '习惯任务', hint: '睡前完成' },
    review: { icon: 'chart', label: '复盘任务', hint: '约 10 分钟' }
}

function taskMeta(type: string) {
    return taskMetaMap[type] || { icon: 'sparkle', label: '计划任务', hint: '约 10 分钟' }
}

const progress = computed(() => Math.min(100, Math.max(0, Math.round(plan.value?.progress || 0))))
const todayTasks = computed<any[]>(() => plan.value?.todayTasks || [])
const todayTotal = computed(() => plan.value?.todayTotal ?? todayTasks.value.length)
const todayDone = computed(() => plan.value?.todayDone ?? todayTasks.value.filter((item: any) => item.done).length)
const remainingCount = computed(() => Math.max(0, todayTotal.value - todayDone.value))
const allDone = computed(() => todayTotal.value > 0 && remainingCount.value === 0)
const todayPercent = computed(() => (todayTotal.value ? Math.round((todayDone.value * 100) / todayTotal.value) : 0))

const checkinSet = computed(() => new Set<string>(plan.value?.checkinDates || []))

const streak = computed(() => {
    const dates = plan.value?.checkinDates || []
    const set = new Set<string>(dates)
    const cursor = new Date()
    const format = (date: Date) =>
        `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
    if (!set.has(format(cursor))) {
        cursor.setDate(cursor.getDate() - 1)
    }
    let count = 0
    while (set.has(format(cursor))) {
        count += 1
        cursor.setDate(cursor.getDate() - 1)
    }
    return count
})

const badges = computed(() => {
    const totalCheckins = plan.value?.totalCheckins || 0
    return [
        { name: '初夜同行', icon: 'star', earned: totalCheckins >= 1 },
        { name: '三日不断', icon: 'fire', earned: streak.value >= 3 },
        { name: '一周之约', icon: 'moon', earned: totalCheckins >= 7 },
        { name: '坚持之盾', icon: 'shield', earned: progress.value >= 100 }
    ]
})
const earnedBadges = computed(() => badges.value.filter((item) => item.earned).length)
const nextBadgeText = computed(() => {
    if (earnedBadges.value === badges.value.length) return '全部徽章已点亮，了不起'
    const next = badges.value.find((item) => !item.earned)
    return next ? `继续坚持，解锁「${next.name}」` : '继续坚持，解锁更多徽章'
})

const otherPlans = computed(() => plans.value.filter((item: any) => item.id !== plan.value?.id))

const todayString = computed(() => {
    const date = new Date()
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
})

const todayLabel = computed(() => {
    const date = new Date()
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 周${'日一二三四五六'[date.getDay()]}`
})

const calendarTitle = computed(() => {
    const date = calendarMonth.value
    return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月`
})

const calendarDays = computed(() => {
    const date = calendarMonth.value
    const year = date.getFullYear()
    const month = date.getMonth()
    const offset = (new Date(year, month, 1).getDay() + 6) % 7
    const total = new Date(year, month + 1, 0).getDate()
    const cells: Array<{ day: number; date: string } | null> = []
    for (let index = 0; index < offset; index += 1) {
        cells.push(null)
    }
    for (let day = 1; day <= total; day += 1) {
        const value = `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`
        cells.push({ day, date: value })
    }
    while (cells.length % 7 !== 0) {
        cells.push(null)
    }
    return cells
})

const tips = computed(() => {
    const goal = plan.value?.goal || '入睡快'
    if (goal === '减压') {
        return [
            { title: '睡前留 10 分钟放空', desc: '把明天的事写在纸上，让大脑先下班。' },
            { title: '配合深呼吸练习', desc: '4-7-8 呼吸法重复三组，帮助心率慢下来。' },
            { title: '减少睡前信息刺激', desc: '提前半小时放下手机，避免情绪被内容带走。' }
        ]
    }
    if (goal === '少夜醒') {
        return [
            { title: '保持卧室温度稳定', desc: '18-20℃ 更容易维持连续睡眠。' },
            { title: '睡前两小时少喝水', desc: '减少夜间因起夜而中断睡眠。' },
            { title: '夜醒后不要看时间', desc: '避免焦虑加重，做几次缓慢呼吸再睡。' }
        ]
    }
    return [
        { title: '固定起床时间', desc: '比固定入睡时间更容易校准生物钟。' },
        { title: '睡前 20 分钟调暗灯光', desc: '给身体一个明确的“要睡了”的信号。' },
        { title: '配合助眠声音', desc: '雨声、白噪音能缩短入睡潜伏期。' }
    ]
})

function formatParticipants(value: number) {
    const count = value || 0
    if (count >= 10000) {
        return `${(count / 10000).toFixed(1)} 万`
    }
    return `${count}`
}

function pad(value: number) {
    return String(value).padStart(2, '0')
}

function dayDate(day: number) {
    if (!plan.value?.startDate) return ''
    const start = new Date(`${plan.value.startDate}T00:00:00`)
    if (Number.isNaN(start.getTime())) return ''
    start.setDate(start.getDate() + day - 1)
    return `${start.getMonth() + 1}/${start.getDate()}`
}

function dayTaskTitle(day: any) {
    const titles: string[] = (day.tasks || []).map((task: any) => task.title)
    return titles.length ? titles.join(' · ') : '自由休息，保持作息'
}

function dayStatus(day: number) {
    if (!plan.value) return 'todo'
    if (day < plan.value.currentDay) return 'done'
    if (day === plan.value.currentDay) return 'current'
    return 'todo'
}

function statusText(day: number) {
    const status = dayStatus(day)
    if (status === 'done') return '已完成'
    if (status === 'current') return '进行中'
    return '未开始'
}

function shiftMonth(delta: number) {
    const date = new Date(calendarMonth.value)
    date.setMonth(date.getMonth() + delta)
    calendarMonth.value = date
}

async function load() {
    loading.value = true
    try {
        const mine: any = await planApi.mine()
        plan.value = mine || null
        if (mine?.id) {
            const detail: any = await planApi.detail(mine.id)
            schedule.value = detail?.schedule || []
        } else {
            schedule.value = []
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

async function loadPlans() {
    plansLoading.value = true
    try {
        const data: any = await planApi.list()
        plans.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        plansLoading.value = false
    }
}

function openSwitch() {
    switchOpen.value = true
    if (plans.value.length === 0) {
        loadPlans()
    }
}

async function refreshPlan() {
    try {
        const mine: any = await planApi.mine()
        plan.value = mine || null
        if (mine?.id) {
            const detail: any = await planApi.detail(mine.id)
            schedule.value = detail?.schedule || []
        }
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function checkinTask(task: any) {
    if (task.done || checkingId.value !== null) {
        return
    }
    checkingId.value = task.id
    try {
        await planApi.checkin(task.id)
        toast.success(`已完成「${task.title}」`)
        await refreshPlan()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        checkingId.value = null
    }
}

async function joinPlan(item: any) {
    if (item.joined || joiningId.value !== null) {
        return
    }
    joiningId.value = item.id
    try {
        await planApi.join(item.id)
        toast.success(`已加入「${item.title}」`)
        switchOpen.value = false
        await Promise.all([refreshPlan(), loadPlans()])
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        joiningId.value = null
    }
}

function confirmExit() {
    exitOpen.value = false
    toast('当前版本暂不支持退出计划，请稍后再试')
}

onMounted(load)
</script>

<style scoped>
.three-col {
    display: grid;
    grid-template-columns: 300px minmax(0, 1fr) 300px;
    gap: 20px;
    align-items: flex-start;
}

.left-col,
.main-col,
.side-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
    min-width: 0;
}

.skeleton-card {
    padding: 24px;
    border-radius: 18px;
}

.progress-card {
    padding: 24px 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 20px;
}

.progress-ring {
    width: 176px;
    height: 176px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.ring-inner {
    width: 146px;
    height: 146px;
    border-radius: 999px;
    background: var(--card);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
}

.ring-inner strong {
    font-size: 32px;
    font-weight: 600;
    line-height: 1.2;
    letter-spacing: -0.02em;
}

.ring-inner span {
    color: var(--muted);
    font-size: 11px;
}

.progress-card .divider-soft {
    width: 100%;
}

.stat-row {
    width: 100%;
    display: flex;
    align-items: center;
}

.stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 1px;
}

.stat strong {
    font-size: 18px;
    font-weight: 600;
}

.stat span {
    color: var(--muted);
    font-size: 11px;
}

.v-divider {
    width: 1px;
    height: 32px;
    background: var(--line-2);
}

.card-heading {
    font-size: 13px;
    font-weight: 600;
}

.info-card,
.badge-card,
.tip-card,
.participation-card {
    padding: 20px;
    border-radius: 18px;
}

.info-desc {
    margin-top: 8px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.7;
}

.tag-row {
    display: flex;
    gap: 8px;
    margin-top: 12px;
    flex-wrap: wrap;
}

.mini-tag {
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.badge-row {
    display: flex;
    gap: 12px;
    margin-top: 16px;
}

.badge {
    width: 52px;
    height: 52px;
    border-radius: 14px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
}

.badge.locked {
    background: var(--fill);
    color: var(--muted-2);
}

.badge-note {
    margin-top: 12px;
    color: var(--muted-2);
    font-size: 11px;
}

.task-card,
.schedule-card,
.calendar-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.task-list {
    padding-top: 8px;
}

.task-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 14px 0;
    border-bottom: 1px solid var(--line-2);
}

.task-row:last-child {
    border-bottom: none;
}

.task-main {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.check-btn {
    color: var(--muted-2);
    display: flex;
    align-items: center;
    flex-shrink: 0;
}

.check-btn.done {
    color: var(--success);
    cursor: default;
}

.task-icon {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.task-icon.done {
    background: var(--fill);
    color: var(--muted);
}

.task-text {
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.task-text strong {
    font-size: 13px;
    font-weight: 600;
}

.task-text strong.done {
    color: var(--muted);
}

.task-text span {
    color: var(--muted-2);
    font-size: 11px;
}

.task-action {
    flex-shrink: 0;
}

.task-done-text {
    color: var(--success-deep);
    font-size: 11px;
}

.small-btn {
    height: 28px;
    padding: 0 12px;
    font-size: 11px;
    border-radius: 8px;
}

.all-done {
    margin-top: 16px;
    height: 46px;
    border-radius: 12px;
    background: var(--success-soft);
    color: var(--success-deep);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    font-size: 13px;
    font-weight: 600;
}

.checkin-bar {
    margin-top: 16px;
}

.checkin-disabled {
    height: 46px;
    border-radius: 12px;
    background: var(--awake);
    color: var(--muted);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
}

.task-note {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted-2);
    font-size: 11px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 12px;
}

.legend-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.dot {
    width: 7px;
    height: 7px;
    border-radius: 999px;
    display: inline-block;
    flex-shrink: 0;
}

.dot.done {
    background: var(--success);
}

.dot.current {
    background: var(--brand);
}

.dot.todo {
    background: var(--awake);
}

.dot-ring {
    width: 10px;
    height: 10px;
    border-radius: 999px;
    border: 1px solid var(--brand);
    display: inline-block;
}

.schedule-list {
    margin-top: 8px;
}

.schedule-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 8px;
    border-top: 1px solid var(--line-2);
    border-radius: 10px;
}

.schedule-row:first-child {
    border-top: none;
}

.schedule-row.current {
    background: var(--fill-2);
}

.day-label {
    width: 52px;
    display: flex;
    flex-direction: column;
    gap: 1px;
    flex-shrink: 0;
}

.day-label strong {
    font-size: 12px;
    font-weight: 600;
}

.day-label strong.current {
    color: var(--brand);
}

.day-label span {
    color: var(--muted-2);
    font-size: 10px;
}

.day-tasks {
    flex: 1;
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.5;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.schedule-row.current .day-tasks {
    color: var(--ink);
    font-weight: 600;
}

.status-tag {
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    flex-shrink: 0;
}

.status-tag.done {
    background: var(--success-soft);
    color: var(--success-deep);
}

.status-tag.current {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.status-tag.todo {
    background: var(--fill);
    color: var(--muted);
}

.cal-arrow {
    width: 24px;
    height: 24px;
    border-radius: 7px;
    color: var(--muted);
    display: flex;
    align-items: center;
    justify-content: center;
}

.cal-arrow:hover {
    background: var(--fill);
    color: var(--brand);
}

.calendar {
    margin-top: 12px;
}

.cal-head,
.cal-grid {
    display: grid;
    grid-template-columns: repeat(7, minmax(0, 1fr));
}

.cal-head span {
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--muted);
    font-size: 10px;
}

.cal-cell {
    height: 36px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.cal-day {
    width: 26px;
    height: 26px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--ink-2);
    font-size: 11px;
}

.cal-day.checked {
    background: var(--brand);
    color: #fff;
    font-weight: 600;
}

.cal-day.today:not(.checked) {
    border: 1px solid var(--brand);
    color: var(--brand);
    font-weight: 600;
}

.cal-legend {
    display: flex;
    align-items: center;
    gap: 12px;
    padding-top: 12px;
    border-top: 1px solid var(--line-2);
    margin-top: 4px;
}

.cal-total {
    margin-left: auto;
    color: var(--muted-2);
    font-size: 10px;
}

.motivate-card {
    padding: 20px;
    border-radius: 18px;
    background: var(--dark);
    color: #fff;
}

.motivate-tag {
    color: #a5a3f5;
    font-size: 10px;
}

.motivate-card h3 {
    margin-top: 8px;
    font-size: 15px;
    font-weight: 600;
    line-height: 1.45;
}

.motivate-card p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.motivate-progress {
    margin-top: 12px;
    height: 4px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
    overflow: hidden;
}

.motivate-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.motivate-btn {
    margin-top: 14px;
    width: 100%;
    height: 32px;
    border-radius: 9px;
    background: var(--brand);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.tip-item {
    display: flex;
    gap: 10px;
    padding-top: 14px;
}

.tip-index {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    margin-top: 1px;
}

.tip-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.tip-text strong {
    font-size: 12px;
    font-weight: 600;
}

.tip-text span {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.participants {
    margin-top: 14px;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.avatar-stack {
    display: flex;
}

.avatar.mini {
    width: 30px;
    height: 30px;
    font-size: 11px;
    border: 2px solid #fff;
    margin-left: -8px;
}

.avatar.mini:first-child {
    margin-left: 0;
}

.participants p {
    color: var(--muted);
    font-size: 11px;
}

.empty-plan {
    padding: 72px 32px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    text-align: center;
}

.empty-icon {
    width: 64px;
    height: 64px;
    border-radius: 18px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 4px;
}

.empty-plan h3 {
    font-size: 18px;
    font-weight: 600;
}

.empty-plan p {
    color: var(--muted);
    font-size: 13px;
}

.empty-plan .btn {
    margin-top: 10px;
}

.exit-btn {
    color: var(--danger);
}

.exit-btn:hover {
    border-color: var(--danger);
    background: var(--danger-soft);
}

.dialog-mask {
    position: fixed;
    inset: 0;
    z-index: 90;
    background: rgba(11, 11, 16, 0.38);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
}

.dialog {
    width: 540px;
    max-height: 78vh;
    display: flex;
    flex-direction: column;
    background: var(--card);
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
}

.confirm-dialog {
    width: 420px;
}

.dialog-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}

.dialog-head h3 {
    font-size: 20px;
    font-weight: 600;
}

.dialog-sub {
    margin-top: 4px;
    font-size: 12px;
    color: var(--muted);
}

.close {
    color: var(--muted);
}

.dialog-body {
    margin-top: 18px;
    overflow-y: auto;
}

.plan-option {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 14px;
    border: 1px solid var(--line);
    border-radius: 14px;
}

.plan-option + .plan-option {
    margin-top: 12px;
}

.plan-cover {
    width: 46px;
    height: 46px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.plan-option-main {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.plan-option-main strong {
    font-size: 13px;
    font-weight: 600;
}

.plan-option-sub {
    color: var(--muted);
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.plan-option-meta {
    color: var(--muted-2);
    font-size: 10px;
}

.confirm-tip {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    padding: 14px 16px;
    border-radius: 12px;
    background: var(--warn-soft);
    color: var(--warn-deep);
    font-size: 12px;
    line-height: 1.6;
}

.dialog-foot {
    margin-top: 22px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}

@media (max-width: 1400px) {
    .three-col {
        grid-template-columns: 260px minmax(0, 1fr) 280px;
    }
}

@media (max-width: 1180px) {
    .three-col {
        grid-template-columns: 1fr;
    }
}
</style>

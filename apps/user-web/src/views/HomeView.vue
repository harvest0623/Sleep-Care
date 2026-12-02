<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">{{ greeting }}，{{ data?.user?.nickname || '小夜猫' }}</h1>
                <div class="page-sub">
                    <span>{{ data?.dateLabel }}</span>
                    <span class="dot-sep" />
                    <AppIcon name="moon" :size="13" />
                    <span>{{ data?.sleepTag }}</span>
                    <span class="dot-sep" />
                    <span>已连续记录 {{ data?.streakDays || 0 }} 天</span>
                </div>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="recordOpen = true">
                    <AppIcon name="plus" :size="15" />补录睡眠
                </button>
                <button class="btn btn-primary" @click="startSleep">
                    <AppIcon name="play" :size="14" />开始助眠
                </button>
            </div>
        </div>

        <div v-if="!data" class="metrics">
            <div v-for="index in 4" :key="index" class="card metric-card">
                <div class="skeleton" style="width: 80px; height: 12px" />
                <div class="skeleton" style="width: 110px; height: 30px; margin-top: 14px" />
            </div>
        </div>

        <template v-else>
            <div class="metrics">
                <div class="card metric-card">
                    <div class="metric-label-row">
                        <span>本周平均时长</span>
                        <AppIcon name="clock" :size="15" class="muted-2" />
                    </div>
                    <div class="metric-value-row">
                        <div class="metric-value">
                            <strong>{{ data.weekly.avgHours }}</strong>
                            <span>小时</span>
                        </div>
                        <span class="delta" :class="{ down: data.weekly.hoursDelta < 0 }">
                            <AppIcon :name="data.weekly.hoursDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                            {{ Math.abs(data.weekly.hoursDelta) }}h
                        </span>
                    </div>
                </div>
                <div class="card metric-card">
                    <div class="metric-label-row">
                        <span>平均睡眠评分</span>
                        <AppIcon name="chart" :size="15" class="muted-2" />
                    </div>
                    <div class="metric-value-row">
                        <div class="metric-value">
                            <strong>{{ data.weekly.avgScore }}</strong>
                            <span>分 · {{ data.weekly.scoreLevel }}</span>
                        </div>
                    </div>
                </div>
                <div class="card metric-card">
                    <div class="metric-label-row">
                        <span>连续记录</span>
                        <AppIcon name="fire" :size="15" class="muted-2" />
                    </div>
                    <div class="metric-value-row">
                        <div class="metric-value">
                            <strong>{{ data.streakDays }}</strong>
                            <span>天</span>
                        </div>
                    </div>
                </div>
                <div class="card metric-card">
                    <div class="metric-label-row">
                        <span>今日任务进度</span>
                        <AppIcon name="checkCircle" :size="15" class="muted-2" />
                    </div>
                    <div class="metric-value-row">
                        <div class="metric-value">
                            <strong>{{ data.plan ? `${data.plan.todayDone}/${data.plan.todayTotal}` : '0/0' }}</strong>
                        </div>
                        <div class="task-progress">
                            <span :style="{ width: `${taskPercent}%` }" />
                        </div>
                    </div>
                </div>
            </div>

            <div class="main-grid">
                <div class="left-col">
                    <section class="card overview-card">
                        <div class="section-head">
                            <div class="row gap-8">
                                <h3 class="section-title">昨晚睡眠概览</h3>
                                <span v-if="night" class="tag" :class="levelClass">{{ night.scoreLevel }}</span>
                            </div>
                            <button class="link" @click="router.push('/sleep/daily')">
                                查看日报<AppIcon name="right" :size="14" />
                            </button>
                        </div>
                        <div v-if="night" class="overview-body">
                            <div class="ring-side">
                                <ProgressRing :value="night.score" :color="ringColor" :value-color="ringColor" />
                                <span class="ring-note">较上周 {{ scoreDelta >= 0 ? '+' : '' }}{{ scoreDelta }} 分</span>
                            </div>
                            <div class="overview-data">
                                <div class="time-metrics">
                                    <div class="time-item">
                                        <span class="label">入睡时间</span>
                                        <strong>{{ night.bedTime }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">起床时间</span>
                                        <strong>{{ night.wakeTime }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">总时长</span>
                                        <strong>{{ night.durationLabel }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">夜醒次数</span>
                                        <strong>{{ night.wakeCount ?? 0 }} 次</strong>
                                    </div>
                                </div>
                                <div class="stage-section">
                                    <div class="stage-head">
                                        <span>睡眠阶段构成</span>
                                        <span class="stage-hint">深睡占比 {{ night.deepRate }}%（理想 20-25%）</span>
                                    </div>
                                    <StageBar
                                        :deep="night.deepMinutes"
                                        :light="night.lightMinutes"
                                        :rem="night.remMinutes"
                                        :awake="night.awakeMinutes"
                                        :height="10"
                                    />
                                    <div class="stage-legend">
                                        <span><i style="background: #3C3A8F" />深睡 {{ duration(night.deepMinutes) }}</span>
                                        <span><i style="background: #7A78E8" />浅睡 {{ duration(night.lightMinutes) }}</span>
                                        <span><i style="background: #B9B8F5" />REM {{ duration(night.remMinutes) }}</span>
                                        <span><i style="background: #E5E5EA" />清醒 {{ duration(night.awakeMinutes) }}</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                        <div v-else class="empty">
                            <AppIcon name="moon" :size="28" class="muted-2" />
                            <span>还没有昨晚的睡眠记录</span>
                            <button class="btn btn-soft" @click="recordOpen = true">立即补录</button>
                        </div>
                    </section>

                    <section class="card chart-card">
                        <div class="section-head">
                            <h3 class="section-title">近 7 日睡眠时长</h3>
                            <div class="row gap-16">
                                <span class="legend"><i class="line-brand" />本期</span>
                                <span class="legend"><i class="line-dash" />目标 7h</span>
                            </div>
                        </div>
                        <LineChart :data="data.trend7" :target="7" :height="176" />
                    </section>

                    <section class="card records-card">
                        <div class="section-head">
                            <h3 class="section-title">最近睡眠记录</h3>
                            <button class="link link-muted" @click="router.push('/sleep/calendar')">
                                全部记录<AppIcon name="right" :size="14" />
                            </button>
                        </div>
                        <div class="record-head">
                            <span class="col-date">日期</span>
                            <span class="col-duration">时长</span>
                            <span class="col-bed">入睡</span>
                            <span class="col-score">评分</span>
                            <span class="col-stage">阶段构成</span>
                            <span class="col-action">详情</span>
                        </div>
                        <button
                            v-for="record in data.recent"
                            :key="record.id"
                            class="record-row"
                            @click="router.push(`/sleep/daily?date=${record.date}`)"
                        >
                            <span class="col-date">{{ record.dateLabel }}</span>
                            <span class="col-duration">{{ record.durationLabel }}</span>
                            <span class="col-bed">{{ record.bedTime }}</span>
                            <span class="col-score">
                                <b :style="{ color: scoreColor(record.score) }">{{ record.score }}</b>
                                <i class="level-dot" :style="{ background: levelDotColor(record.score) }" />
                            </span>
                            <span class="col-stage">
                                <StageBar
                                    :deep="record.deepMinutes"
                                    :light="record.lightMinutes"
                                    :rem="record.remMinutes"
                                    :awake="record.awakeMinutes"
                                    :height="8"
                                />
                            </span>
                            <span class="col-action">查看</span>
                        </button>
                    </section>
                </div>

                <aside class="right-col">
                    <section class="card plan-card">
                        <div class="section-head">
                            <div class="row gap-8">
                                <AppIcon name="target" :size="15" class="brand-text" />
                                <h3 class="card-title">今日计划</h3>
                            </div>
                            <span class="muted" style="font-size: 11px">
                                {{ data.plan ? `第 ${data.plan.currentDay}/${data.plan.days} 天` : '未加入计划' }}
                            </span>
                        </div>
                        <template v-if="data.plan">
                            <h4 class="plan-title">{{ data.plan.title }}</h4>
                            <div class="plan-progress">
                                <span :style="{ width: `${data.plan.progress}%` }" />
                            </div>
                            <ul class="task-list">
                                <li v-for="task in data.plan.todayTasks" :key="task.id">
                                    <AppIcon
                                        :name="task.done ? 'checkCircle' : 'circle'"
                                        :size="15"
                                        :class="task.done ? 'task-done' : 'task-todo'"
                                    />
                                    <span :class="{ done: task.done }">{{ task.title }}</span>
                                </li>
                            </ul>
                            <button class="btn btn-primary btn-block plan-btn" :disabled="planAllDone || checking" @click="checkinNext">
                                {{ planAllDone ? '今日已完成' : `打卡 · 还差 ${data.plan.todayTotal - data.plan.todayDone} 项` }}
                            </button>
                        </template>
                        <template v-else>
                            <p class="plan-empty">还没有进行中的计划，选一个适合你的节奏。</p>
                            <button class="btn btn-soft btn-block" @click="router.push('/plans')">去看看计划</button>
                        </template>
                    </section>

                    <section class="card quick-card">
                        <h3 class="card-title">快捷入口</h3>
                        <div class="quick-grid">
                            <button v-for="item in quickLinks" :key="item.label" class="quick-item" @click="router.push(item.path)">
                                <AppIcon :name="item.icon" :size="17" class="brand-text" />
                                <span>{{ item.label }}</span>
                            </button>
                        </div>
                    </section>

                    <section class="card recommend-card">
                        <div class="section-head" style="padding-bottom: 12px">
                            <h3 class="card-title">为你推荐</h3>
                            <button class="link link-muted" @click="refreshRecommend">
                                <AppIcon name="refresh" :size="12" />换一批
                            </button>
                        </div>
                        <button
                            v-for="item in recommends"
                            :key="`${item.resultType}-${item.id}`"
                            class="recommend-item"
                            @click="openRecommend(item)"
                        >
                            <div class="row gap-12" style="min-width: 0">
                                <span class="recommend-cover" :style="{ background: item.coverColor }">
                                    <AppIcon :name="item.resultType === 'sound' ? 'wave' : 'book'" :size="18" />
                                </span>
                                <span class="recommend-info">
                                    <span class="recommend-title">{{ item.title }}</span>
                                    <span class="recommend-sub">
                                        {{ item.resultType === 'sound' ? `${item.category} · ${item.durationLabel}` : `文章 · ${item.readMinutes} 分钟阅读` }}
                                    </span>
                                </span>
                            </div>
                            <AppIcon
                                :name="item.resultType === 'sound' ? 'play' : 'right'"
                                :size="18"
                                :class="item.resultType === 'sound' ? 'play-icon' : 'muted-2'"
                            />
                        </button>
                    </section>
                </aside>
            </div>
        </template>

        <SleepRecordDialog v-model:open="recordOpen" @saved="load" />
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import ProgressRing from '../components/ProgressRing.vue'
import LineChart from '../components/LineChart.vue'
import StageBar from '../components/StageBar.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { contentApi, planApi, sleepApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const data = ref<any>(null)
const recordOpen = ref(false)
const checking = ref(false)
const recommendOffset = ref(0)

const quickLinks = [
    { icon: 'clipboard', label: '睡眠测评', path: '/assessments' },
    { icon: 'user', label: '找助眠师', path: '/therapists' },
    { icon: 'cart', label: '助眠商城', path: '/shop' },
    { icon: 'community', label: '睡前社区', path: '/community' }
]

const greeting = computed(() => {
    const hour = new Date().getHours()
    if (hour < 6) return '夜深了'
    if (hour < 12) return '早上好'
    if (hour < 18) return '下午好'
    return '晚上好'
})

const night = computed(() => data.value?.lastNight || null)
const planAllDone = computed(() => {
    const plan = data.value?.plan
    return !plan || plan.todayTotal === 0 || plan.todayDone >= plan.todayTotal
})
const taskPercent = computed(() => {
    const plan = data.value?.plan
    if (!plan || plan.todayTotal === 0) return 0
    return Math.round((plan.todayDone * 100) / plan.todayTotal)
})
const scoreDelta = computed(() => {
    if (!night.value) return 0
    return night.value.score - (data.value?.weekly?.avgScore || 0)
})
const ringColor = computed(() => (night.value ? levelDotColor(night.value.score) : '#5E5CE6'))
const levelClass = computed(() => {
    const level = night.value?.scoreLevel
    if (level === '优秀' || level === '良好') return 'tag-success'
    if (level === '一般') return 'tag-warn'
    return 'tag-gray'
})
const recommends = computed(() => {
    const list = data.value?.recommends || []
    if (list.length <= 3) return list
    const start = recommendOffset.value % list.length
    return [...list.slice(start), ...list.slice(0, start)].slice(0, 3)
})

function duration(minutes: number) {
    return `${Math.floor(minutes / 60)}h${minutes % 60}m`
}

function scoreColor(score: number) {
    if (score >= 75) return '#5E5CE6'
    if (score >= 60) return '#B26A00'
    return '#FF3B30'
}

function levelDotColor(score: number) {
    if (score >= 85) return '#34C759'
    if (score >= 75) return '#5E5CE6'
    if (score >= 60) return '#FF9500'
    return '#FF3B30'
}

async function load() {
    try {
        data.value = await sleepApi.home()
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function checkinNext() {
    const plan = data.value?.plan
    if (!plan) return
    const next = plan.todayTasks.find((task: any) => !task.done)
    if (!next) {
        toast.success('今天的任务已经全部完成')
        return
    }
    checking.value = true
    try {
        await planApi.checkin(next.id)
        toast.success('打卡成功，继续保持')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        checking.value = false
    }
}

function startSleep() {
    const first = recommends.value.find((item: any) => item.resultType === 'sound')
    router.push(first ? `/player/${first.id}` : '/sounds')
}

function refreshRecommend() {
    if (!data.value?.recommends?.length) return
    recommendOffset.value = (recommendOffset.value + 1) % data.value.recommends.length
}

function openRecommend(item: any) {
    if (item.resultType === 'sound') {
        router.push(`/player/${item.id}`)
    } else {
        router.push(`/articles/${item.id}`)
    }
}

onMounted(load)
</script>

<style scoped>
.metrics {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 24px;
}

.metric-card {
    padding: 17px 20px;
    border-radius: 16px;
}

.metric-label-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 12px;
}

.metric-value-row {
    margin-top: 10px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 8px;
}

.metric-value {
    display: flex;
    align-items: baseline;
    gap: 6px;
}

.metric-value strong {
    font-size: 26px;
    font-weight: 600;
    line-height: 1.2;
    letter-spacing: -0.02em;
}

.metric-value span {
    color: var(--muted);
    font-size: 12px;
    white-space: nowrap;
}

.delta {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: var(--success-deep);
    font-size: 11px;
}

.delta.down {
    color: var(--danger);
}

.task-progress {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.task-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.main-grid {
    display: flex;
    gap: 20px;
    align-items: flex-start;
}

.left-col {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.right-col {
    width: 368px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.overview-card {
    padding: 24px;
    border-radius: 18px;
}

.overview-body {
    display: flex;
    gap: 32px;
    padding-top: 20px;
}

.ring-side {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
}

.ring-note {
    font-size: 11px;
    color: var(--muted);
}

.overview-data {
    flex: 1;
    min-width: 0;
}

.time-metrics {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
}

.time-item {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.time-item .label {
    color: var(--muted);
    font-size: 11px;
}

.time-item strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.stage-section {
    padding-top: 24px;
}

.stage-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 11px;
    margin-bottom: 12px;
}

.stage-hint {
    color: var(--muted-2);
}

.stage-legend {
    display: flex;
    align-items: center;
    gap: 20px;
    padding-top: 12px;
    flex-wrap: wrap;
}

@media (max-width: 1360px) {
    .time-metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
        row-gap: 16px;
    }
}

@media (max-width: 1100px) {
    .metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 1180px) {
    .main-grid {
        flex-direction: column;
    }

    .right-col {
        width: 100%;
    }
}

.stage-legend span {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.stage-legend i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
}

.chart-card,
.records-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.legend i {
    display: inline-block;
}

.line-brand {
    width: 16px;
    height: 2px;
    background: var(--brand);
}

.line-dash {
    width: 16px;
    height: 1px;
    background: var(--muted-2);
}

.chart-card {
    padding-bottom: 16px;
}

.record-head,
.record-row {
    display: flex;
    align-items: center;
    padding: 0 12px;
}

.record-head {
    margin-top: 12px;
    height: 36px;
    background: var(--fill-2);
    border-radius: 8px;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.record-row {
    width: 100%;
    height: 52px;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
    font-size: 13px;
}

.record-row:last-child {
    border-bottom: none;
}

.record-row:hover {
    background: var(--fill-2);
}

.col-date {
    width: 150px;
}

.col-duration {
    width: 110px;
}

.col-bed {
    width: 110px;
}

.col-score {
    width: 110px;
    display: flex;
    align-items: center;
    gap: 6px;
}

.col-score b {
    font-weight: 600;
}

.level-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
}

.col-stage {
    flex: 1;
    min-width: 0;
    max-width: 150px;
}

.col-action {
    width: 80px;
    color: var(--brand);
    font-size: 12px;
}

.plan-card {
    padding: 20px;
    border-radius: 18px;
}

.plan-title {
    margin-top: 10px;
    font-size: 16px;
    font-weight: 600;
}

.plan-progress {
    margin-top: 12px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.plan-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.task-list {
    margin-top: 16px;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.task-list li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 12px;
    color: var(--ink);
}

.task-list li span.done {
    color: var(--muted);
}

.task-done {
    color: var(--success);
}

.task-todo {
    color: var(--muted-2);
}

.plan-btn {
    margin-top: 16px;
}

.plan-empty {
    margin: 12px 0 14px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.quick-card,
.recommend-card {
    padding: 20px;
    border-radius: 18px;
}

.quick-grid {
    margin-top: 12px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
}

.quick-item {
    height: 64px;
    border-radius: 12px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    font-size: 11px;
    color: var(--ink);
}

.quick-item:hover {
    border-color: var(--brand);
    background: var(--brand-soft-2);
}

.recommend-item {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 10px 0;
    border-top: 1px solid var(--line-2);
    text-align: left;
}

.recommend-item:first-of-type {
    border-top: none;
}

.recommend-cover {
    width: 44px;
    height: 44px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.recommend-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.recommend-title {
    font-size: 12px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.recommend-sub {
    font-size: 10px;
    color: var(--muted);
}

.play-icon {
    color: var(--brand);
}

@media (max-width: 1366px) {
    .right-col {
        width: 330px;
    }
}
</style>

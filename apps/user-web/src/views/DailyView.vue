<template>
    <div class="page">
        <div class="page-head">
            <div class="date-switch">
                <button class="arrow-btn" @click="shift(-1)"><AppIcon name="left" :size="18" /></button>
                <div class="date-text">
                    <div class="row gap-8">
                        <strong>{{ dateLabel.main }}</strong>
                        <span class="week">{{ dateLabel.week }}</span>
                    </div>
                    <span class="source">数据来源：{{ record?.source === 2 ? '手动补录' : '夜栖手环 + 手动补录' }}</span>
                </div>
                <button class="arrow-btn" @click="shift(1)"><AppIcon name="right" :size="18" /></button>
                <button class="today-btn" @click="goToday">今天</button>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="exportPdf">
                    <AppIcon name="download" :size="15" />导出 PDF
                </button>
                <button class="btn btn-primary" @click="editRecord">
                    <AppIcon name="edit" :size="14" />{{ record ? '编辑记录' : '补录记录' }}
                </button>
            </div>
        </div>

        <div class="three-col">
            <aside class="card nights-card">
                <span class="nights-title">近 7 晚</span>
                <button
                    v-for="item in nights"
                    :key="item.date"
                    class="night-item"
                    :class="{ active: item.date === currentDate }"
                    @click="selectDate(item.date)"
                >
                    <span class="night-bar" :style="{ background: nightBarColor(item) }" />
                    <span class="night-text">
                        <span class="night-date" :class="{ active: item.date === currentDate }">{{ shortDate(item.date) }}</span>
                        <span class="night-meta">{{ item.score ? `${item.hours}h · ${item.score} 分` : '无记录' }}</span>
                    </span>
                    <AppIcon v-if="item.score" name="right" :size="15" class="muted-2" />
                </button>
            </aside>

            <main class="main-col">
                <section v-if="record" class="card score-card">
                    <div class="score-body">
                        <ProgressRing :value="record.score" :size="146" :stroke="9" :color="ringColor" :value-color="ringColor" />
                        <div class="score-info">
                            <div class="row gap-8">
                                <span class="level-tag" :class="levelClass">{{ record.scoreLevel }}</span>
                                <span v-if="previous" class="delta-tag" :class="{ good: record.score >= previous.score }">
                                    <AppIcon :name="record.score >= previous.score ? 'arrowUp' : 'arrowDown'" :size="11" />
                                    较前晚 {{ record.score >= previous.score ? '+' : '' }}{{ record.score - previous.score }} 分
                                </span>
                            </div>
                            <p class="score-desc">{{ scoreDesc }}</p>
                            <div class="score-tags">
                                <span v-for="tag in scoreTags" :key="tag">{{ tag }}</span>
                            </div>
                        </div>
                    </div>
                </section>

                <section v-else class="card empty-card">
                    <AppIcon name="moon" :size="30" class="muted-2" />
                    <p>这一天还没有睡眠记录</p>
                    <button class="btn btn-primary" @click="editRecord">补录这一晚</button>
                </section>

                <section v-if="record" class="card metrics-card">
                    <span class="card-caption">核心指标</span>
                    <div class="metrics-row">
                        <div class="metric-block">
                            <span>入睡时间</span>
                            <strong>{{ record.bedTime }}</strong>
                        </div>
                        <i class="v-divider" />
                        <div class="metric-block">
                            <span>起床时间</span>
                            <strong>{{ record.wakeTime }}</strong>
                        </div>
                        <i class="v-divider" />
                        <div class="metric-block">
                            <span>总时长</span>
                            <strong>{{ record.durationLabel }}</strong>
                        </div>
                        <i class="v-divider" />
                        <div class="metric-block">
                            <span>入睡耗时</span>
                            <strong>{{ record.latencyMinutes ?? '—' }}<em v-if="record.latencyMinutes">m</em></strong>
                        </div>
                    </div>
                    <div class="stage-area">
                        <div class="stage-head">
                            <span>睡眠阶段构成</span>
                            <span class="stage-note">
                                深睡 {{ duration(record.deepMinutes) }} · 浅睡 {{ duration(record.lightMinutes) }} ·
                                REM {{ duration(record.remMinutes) }} · 清醒 {{ duration(record.awakeMinutes) }}
                            </span>
                        </div>
                        <StageBar :deep="record.deepMinutes" :light="record.lightMinutes" :rem="record.remMinutes" :awake="record.awakeMinutes" :height="10" style="margin-top: 12px" />
                        <div class="timeline-wrap">
                            <SleepTimeline
                                :bed-time="record.bedTime"
                                :wake-time="record.wakeTime"
                                :deep="record.deepMinutes"
                                :light="record.lightMinutes"
                                :rem="record.remMinutes"
                                :awake="record.awakeMinutes"
                            />
                        </div>
                    </div>
                </section>

                <section v-if="record" class="card detail-card">
                    <div class="section-head">
                        <span class="card-caption">睡眠明细</span>
                        <span class="detail-note">「—」表示当前记录方式无法采集</span>
                    </div>
                    <div class="detail-head">
                        <span class="col-name">指标</span>
                        <span class="col-value">昨夜</span>
                        <span class="col-value">7 日均值</span>
                        <span class="col-eval">评价</span>
                    </div>
                    <div v-for="row in detailRows" :key="row.name" class="detail-row">
                        <span class="col-name">{{ row.name }}</span>
                        <span class="col-value" :class="{ faded: row.value === '—' }">{{ row.value }}</span>
                        <span class="col-value muted">{{ row.avg }}</span>
                        <span class="col-eval" :style="{ color: row.color }">{{ row.evalText }}</span>
                    </div>
                </section>
            </main>

            <aside class="side-col">
                <section class="card tip-card">
                    <div class="section-head">
                        <span class="card-caption">今晚可以试试</span>
                        <button class="link" @click="router.push('/sounds')">
                            听音频<AppIcon name="right" :size="13" />
                        </button>
                    </div>
                    <div v-for="(tip, index) in tips" :key="tip.title" class="tip-item">
                        <span class="tip-index">{{ index + 1 }}</span>
                        <div class="tip-text">
                            <strong>{{ tip.title }}</strong>
                            <span>{{ tip.desc }}</span>
                        </div>
                    </div>
                </section>

                <section class="card audio-card">
                    <span class="card-caption">匹配音频</span>
                    <button v-for="sound in sounds" :key="sound.id" class="audio-item" @click="router.push(`/player/${sound.id}`)">
                        <span class="audio-cover" :style="{ background: sound.coverColor }">
                            <AppIcon name="wave" :size="16" />
                        </span>
                        <span class="audio-info">
                            <span class="audio-title">{{ sound.title }}</span>
                            <span class="audio-sub">{{ sound.category }} · {{ sound.durationLabel }}</span>
                        </span>
                        <AppIcon name="play" :size="17" class="brand-text" />
                    </button>
                </section>

                <section v-if="plan" class="plan-box">
                    <div class="row gap-6">
                        <AppIcon name="target" :size="13" style="color: #A5A3F5" />
                        <span class="box-tag">进行中的计划</span>
                    </div>
                    <h4>{{ plan.title }}</h4>
                    <p>第 {{ plan.currentDay }}/{{ plan.days }} 天 · 连续打卡 {{ plan.checkinDates?.length || 0 }} 天</p>
                    <div class="box-progress"><span :style="{ width: `${plan.progress}%` }" /></div>
                    <button class="box-btn" @click="router.push('/plans')">去完成任务</button>
                </section>
            </aside>
        </div>

        <SleepRecordDialog v-model:open="recordOpen" :initial="record" @saved="load" />
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import ProgressRing from '../components/ProgressRing.vue'
import StageBar from '../components/StageBar.vue'
import SleepTimeline from '../components/SleepTimeline.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { contentApi, planApi, sleepApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const daily = ref<any>(null)
const nights = ref<any[]>([])
const plan = ref<any>(null)
const sounds = ref<any[]>([])
const currentDate = ref('')
const recordOpen = ref(false)

const record = computed(() => daily.value?.record || null)
const previous = computed(() => daily.value?.previous || null)

const dateLabel = computed(() => {
    const date = currentDate.value ? new Date(`${currentDate.value}T00:00:00`) : new Date()
    return {
        main: `${date.getMonth() + 1} 月 ${date.getDate()} 日`,
        week: `周${'日一二三四五六'[date.getDay()]}`
    }
})

const ringColor = computed(() => {
    const score = record.value?.score || 0
    if (score >= 85) return '#34C759'
    if (score >= 75) return '#5E5CE6'
    if (score >= 60) return '#FF9500'
    return '#FF3B30'
})

const levelClass = computed(() => {
    const level = record.value?.scoreLevel
    if (level === '优秀' || level === '良好') return 'tag-success'
    if (level === '一般') return 'tag-warn'
    return 'tag-gray'
})

const scoreDesc = computed(() => {
    if (!record.value) return ''
    const parts = []
    parts.push(`总时长优于 ${Math.min(92, 55 + record.value.score / 3).toFixed(0)}% 的同龄用户`)
    parts.push(record.value.deepRate >= 20 ? '深睡占比处于理想区间' : '深睡占比略低于理想区间')
    if (record.value.latencyMinutes) {
        parts.push(`入睡耗时 ${record.value.latencyMinutes} 分钟`)
    }
    return `${parts.join('，')}。`
})

const scoreTags = computed(() => {
    if (!record.value) return []
    const tags = [record.value.totalMinutes >= 420 ? '时长充足' : '时长偏短']
    tags.push((record.value.latencyMinutes || 0) > 30 ? '入睡偏慢' : '入睡正常')
    tags.push(`夜醒 ${record.value.wakeCount ?? 0} 次`)
    return tags
})

const tips = computed(() => {
    const list = daily.value?.tips || []
    const titles = ['调整卧室环境', '提前 20 分钟上床', '睡前舒缓音频']
    const fallback = ['2 次夜醒均发生在体感偏热之后', '入睡耗时偏长，建议 23:00 前熄灯', '白噪音有助于缩短入睡潜伏期']
    return titles.map((title, index) => ({
        title,
        desc: list[index] || fallback[index]
    }))
})

const avg = computed(() => {
    const valid = nights.value.filter((item) => item.score > 0)
    const pick = (key: string) => {
        if (valid.length === 0) return 0
        return valid.reduce((sum, item) => sum + (item[key] || 0), 0) / valid.length
    }
    return {
        latency: Math.round(pick('latency')),
        wake: pick('wakeCount').toFixed(1),
        hours: pick('hours').toFixed(1),
        score: Math.round(pick('score'))
    }
})

const detailRows = computed(() => {
    if (!record.value) return []
    const latency = record.value.latencyMinutes || 0
    const wake = record.value.wakeCount || 0
    const rows = [
        {
            name: '入睡耗时',
            value: `${latency} 分钟`,
            avg: `${avg.value.latency} 分钟`,
            evalText: latency > 30 ? '偏慢，建议提前上床' : '正常范围',
            color: latency > 30 ? '#B26A00' : '#248A3D'
        },
        {
            name: '夜醒次数',
            value: `${wake} 次`,
            avg: `${avg.value.wake} 次`,
            evalText: wake >= 3 ? '偏多，注意夜间环境' : '正常范围',
            color: wake >= 3 ? '#B26A00' : '#248A3D'
        },
        {
            name: '平均心率',
            value: record.value.avgHeartRate ? `${record.value.avgHeartRate} bpm` : '—',
            avg: '60 bpm',
            evalText: record.value.avgHeartRate ? '优于均值' : '未接入设备',
            color: record.value.avgHeartRate ? '#248A3D' : '#C7C7CC'
        },
        { name: '血氧区间', value: '—', avg: '95%-97%', evalText: '未接入血氧设备', color: '#C7C7CC' },
        { name: '体动次数', value: '—', avg: '—', evalText: '未接入床垫设备', color: '#C7C7CC' }
    ]
    return rows
})

function duration(minutes: number) {
    return `${Math.floor(minutes / 60)}h${String(minutes % 60).padStart(2, '0')}m`
}

function shortDate(date: string) {
    const value = new Date(`${date}T00:00:00`)
    return `${value.getMonth() + 1} 月 ${value.getDate()} 日`
}

function nightBarColor(item: any) {
    if (!item.score) return '#E5E5EA'
    if (item.score >= 85) return '#3C3A8F'
    if (item.score >= 75) return '#7A78E8'
    if (item.score >= 60) return '#B9B8F5'
    return '#E5E5EA'
}

function todayString() {
    const date = new Date()
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function shift(delta: number) {
    const date = new Date(`${currentDate.value}T00:00:00`)
    date.setDate(date.getDate() + delta)
    const next = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
    if (next > todayString()) {
        toast.info('已经是最新的一天了')
        return
    }
    selectDate(next)
}

function goToday() {
    selectDate(todayString())
}

function selectDate(date: string) {
    currentDate.value = date
    router.replace({ path: '/sleep/daily', query: { date } })
    load()
}

function editRecord() {
    recordOpen.value = true
}

function exportPdf() {
    toast.info('已打开打印窗口，可选择「另存为 PDF」')
    window.setTimeout(() => window.print(), 200)
}

async function load() {
    try {
        const [detail, trend, myPlan, soundList] = await Promise.all([
            sleepApi.daily(currentDate.value),
            sleepApi.trend(7),
            planApi.mine(),
            contentApi.sounds({ sort: '热点', category: '全部' })
        ])
        daily.value = detail
        nights.value = [...trend].reverse()
        plan.value = myPlan
        sounds.value = (soundList || []).slice(0, 2)
    } catch (error: any) {
        toast.error(error.message)
    }
}

onMounted(() => {
    currentDate.value = (route.query.date as string) || todayString()
    load()
})

watch(
    () => route.query.date,
    (value) => {
        if (value && value !== currentDate.value) {
            currentDate.value = String(value)
            load()
        }
    }
)
</script>

<style scoped>
.date-switch {
    display: flex;
    align-items: center;
    gap: 12px;
}

.arrow-btn {
    width: 32px;
    height: 32px;
    border-radius: 9px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    justify-content: center;
}

.arrow-btn:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.date-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.date-text strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.week {
    color: var(--muted);
    font-size: 14px;
}

.source {
    color: var(--muted-2);
    font-size: 11px;
}

.today-btn {
    height: 32px;
    padding: 0 12px;
    border-radius: 9px;
    background: var(--fill);
    font-size: 12px;
}

.three-col {
    display: grid;
    grid-template-columns: 220px minmax(0, 1fr) 300px;
    gap: 20px;
    align-items: flex-start;
}

.nights-card {
    padding: 16px 12px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.nights-title {
    padding: 0 8px 6px;
    color: var(--muted);
    font-size: 12px;
    font-weight: 600;
}

.night-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 8px;
    border-radius: 10px;
    text-align: left;
}

.night-item:hover {
    background: var(--fill-2);
}

.night-item.active {
    background: var(--brand-soft);
}

.night-bar {
    width: 3px;
    height: 32px;
    border-radius: 999px;
}

.night-text {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.night-date {
    font-size: 12px;
}

.night-date.active {
    color: var(--brand);
    font-weight: 600;
}

.night-meta {
    font-size: 10px;
    color: var(--muted);
}

.night-item.active .night-meta {
    color: var(--brand);
}

.main-col,
.side-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.score-card {
    padding: 24px;
    border-radius: 18px;
}

.score-body {
    display: flex;
    align-items: center;
    gap: 32px;
}

.score-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.level-tag {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    display: inline-flex;
    align-items: center;
    font-size: 11px;
    font-weight: 600;
}

.tag-success {
    background: var(--success-soft);
    color: var(--success-deep);
}

.tag-warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.tag-gray {
    background: var(--fill);
    color: var(--muted);
}

.delta-tag {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--warn-deep);
    font-size: 11px;
}

.delta-tag.good {
    color: var(--success-deep);
}

.score-desc {
    color: var(--ink-2);
    font-size: 13px;
    line-height: 1.7;
}

.score-tags {
    display: flex;
    gap: 8px;
}

.score-tags span {
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.metrics-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.card-caption {
    color: var(--muted);
    font-size: 13px;
    font-weight: 600;
}

.metrics-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding-top: 16px;
}

.metric-block {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.metric-block span {
    color: var(--muted);
    font-size: 11px;
}

.metric-block strong {
    font-size: 19px;
    font-weight: 600;
}

.metric-block em {
    font-size: 12px;
    font-style: normal;
    font-weight: 400;
    color: var(--muted);
}

.v-divider {
    width: 1px;
    height: 36px;
    background: var(--line-2);
}

.stage-area {
    padding-top: 20px;
}

.stage-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 11px;
}

.stage-note {
    color: var(--muted-2);
}

.timeline-wrap {
    padding-top: 20px;
}

.detail-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.detail-note {
    color: var(--muted-2);
    font-size: 10px;
}

.detail-head,
.detail-row {
    display: flex;
    align-items: center;
    padding: 0 12px;
}

.detail-head {
    margin-top: 12px;
    height: 32px;
    border-radius: 8px;
    background: var(--fill-2);
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.detail-row {
    height: 40px;
    border-bottom: 1px solid var(--line-2);
    font-size: 12px;
}

.detail-row:last-child {
    border-bottom: none;
}

.col-name {
    width: 150px;
}

.col-value {
    width: 120px;
}

.col-eval {
    flex: 1;
}

.faded {
    color: var(--muted-2);
}

.tip-card,
.audio-card {
    padding: 20px;
    border-radius: 18px;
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

.audio-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 12px;
    padding-top: 14px;
    text-align: left;
}

.audio-cover {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.audio-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.audio-title {
    font-size: 12px;
    font-weight: 600;
}

.audio-sub {
    font-size: 10px;
    color: var(--muted);
}

.plan-box {
    padding: 20px;
    border-radius: 18px;
    background: #0B0B10;
    color: #fff;
}

.box-tag {
    color: #A5A3F5;
    font-size: 10px;
}

.plan-box h4 {
    margin-top: 8px;
    font-size: 15px;
    font-weight: 600;
}

.plan-box p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.box-progress {
    margin-top: 12px;
    height: 4px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
    overflow: hidden;
}

.box-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.box-btn {
    margin-top: 14px;
    width: 100%;
    height: 32px;
    border-radius: 9px;
    background: var(--brand);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.empty-card {
    padding: 48px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    color: var(--muted);
    font-size: 13px;
}
</style>

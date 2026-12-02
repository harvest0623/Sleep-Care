<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">趋势分析</h1>
                <p class="page-sub">观察睡眠指标随时间的变化，识别可改善的环节</p>
            </div>
            <div class="row gap-10">
                <div class="period-switch">
                    <button
                        v-for="option in periods"
                        :key="option"
                        class="period-tab"
                        :class="{ active: period === option }"
                        @click="period = option"
                    >
                        {{ option }} 天
                    </button>
                </div>
                <button class="btn btn-ghost" @click="exportPdf">
                    <AppIcon name="download" :size="15" />导出
                </button>
            </div>
        </div>

        <div class="tab-row">
            <div class="tab-group">
                <button
                    v-for="tab in tabs"
                    :key="tab.key"
                    class="tab"
                    :class="{ active: metric === tab.key }"
                    @click="metric = tab.key"
                >
                    {{ tab.label }}
                </button>
            </div>
            <div class="sample-note">
                <AppIcon name="clock" :size="13" class="muted-2" />
                <span>样本 {{ validDays }} 天 · 更新于 {{ updatedAt }}</span>
            </div>
        </div>

        <div class="metric-cards">
            <div class="card stat-card">
                <span class="stat-label">平均时长</span>
                <div class="stat-row">
                    <strong>{{ formatDuration(avgHours) }}</strong>
                    <span class="delta" :class="{ down: hoursDelta < 0 }">
                        <AppIcon :name="hoursDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(Math.round(hoursDelta * 60)) }}m
                    </span>
                </div>
            </div>
            <div class="card stat-card">
                <span class="stat-label">平均评分</span>
                <div class="stat-row">
                    <strong>{{ avgScore }}</strong>
                    <span class="delta" :class="{ down: scoreDelta < 0 }">
                        <AppIcon :name="scoreDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(scoreDelta) }} 分
                    </span>
                </div>
            </div>
            <div class="card stat-card">
                <span class="stat-label">作息规律度</span>
                <div class="stat-row">
                    <strong>{{ regularity }}</strong>
                    <span class="delta" :class="{ down: regularityDelta < 0 }">
                        <AppIcon :name="regularityDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(regularityDelta) }} 分
                    </span>
                </div>
            </div>
            <div class="card stat-card">
                <span class="stat-label">达标天数</span>
                <div class="stat-row">
                    <strong>{{ reachDays }}/{{ validDays }}</strong>
                    <div class="reach-bar"><span :style="{ width: `${reachPercent}%` }" /></div>
                </div>
            </div>
        </div>

        <section class="card main-chart-card">
            <div class="chart-head">
                <h3 class="section-title">{{ currentTab.title }}（近 {{ period }} 天）</h3>
                <div class="legend-group">
                    <span class="legend"><i class="dot-brand" />本期</span>
                    <span class="legend"><i class="line-gray" />上期</span>
                    <span v-if="chartConfig.target" class="legend"><i class="line-dash" />目标 {{ currentTab.targetLabel }}</span>
                </div>
            </div>
            <CompareChart
                :items="chartItems"
                :previous="previousValues"
                :min="chartConfig.min"
                :max="chartConfig.max"
                :ticks="chartConfig.ticks"
                :target="chartConfig.target"
                :height="210"
            />
        </section>

        <div class="bottom-grid">
            <section class="card bar-card">
                <div class="chart-head">
                    <h3 class="section-title">每日时长分布</h3>
                    <span class="legend"><i class="line-dash" />目标 7h</span>
                </div>
                <div class="bar-area">
                    <div class="target-line" />
                    <div class="bar-group">
                        <button
                            v-for="(item, index) in barItems"
                            :key="item.date"
                            class="bar-col"
                            @mouseenter="activeBar = index"
                            @mouseleave="activeBar = -1"
                        >
                            <span class="bar-value" :class="{ active: activeBar === index }">{{ item.hours || '—' }}</span>
                            <span
                                class="bar"
                                :class="{ active: activeBar === index, empty: !item.hours }"
                                :style="{ height: `${barHeight(item.hours)}px` }"
                            />
                        </button>
                    </div>
                </div>
                <div class="bar-axis">
                    <span v-for="(item, index) in barItems" :key="item.date" :class="{ active: activeBar === index }">
                        {{ item.week }}
                    </span>
                </div>
            </section>

            <section class="insights">
                <div class="card insight-card">
                    <span class="insight-icon"><AppIcon name="clock" :size="16" /></span>
                    <div class="insight-text">
                        <strong>{{ insightOne }}</strong>
                        <p>{{ insightOneDesc }}</p>
                    </div>
                </div>
                <div class="card insight-card">
                    <span class="insight-icon"><AppIcon name="moon" :size="16" /></span>
                    <div class="insight-text">
                        <strong>{{ insightTwo }}</strong>
                        <p>{{ insightTwoDesc }}</p>
                    </div>
                </div>
                <div class="hint-card">
                    <div class="row gap-8">
                        <AppIcon name="help" :size="15" class="muted" />
                        <strong>{{ validDays < 3 ? '样本不足说明' : '数据说明' }}</strong>
                    </div>
                    <p>
                        {{ validDays < 3
                            ? '当区间内记录少于 3 天时，趋势图将以「样本不足」提示替代折线渲染。'
                            : '趋势基于夜栖手环与手动补录数据计算，缺失日期不参与均值，建议保持连续记录。' }}
                    </p>
                </div>
            </section>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import CompareChart from '../components/CompareChart.vue'
import { sleepApi } from '../api'
import { toast } from '../utils/toast'

const periods = [7, 30, 90]
const tabs = [
    { key: 'hours', label: '睡眠时长', title: '睡眠时长趋势', targetLabel: '7h' },
    { key: 'score', label: '睡眠评分', title: '睡眠评分趋势', targetLabel: '75 分' },
    { key: 'bed', label: '入睡时间', title: '入睡时间趋势', targetLabel: '23:00' },
    { key: 'wake', label: '夜醒次数', title: '夜醒次数趋势', targetLabel: '1 次' }
]

const period = ref(7)
const metric = ref<'hours' | 'score' | 'bed' | 'wake'>('hours')
const all = ref<any[]>([])
const summary = ref<any>(null)
const activeBar = ref(-1)

const valid = computed(() => all.value.filter((item) => item.score > 0))
const current = computed(() => all.value.slice(-period.value))
const previousData = computed(() => all.value.slice(0, Math.max(0, all.value.length - period.value)))
const currentTab = computed(() => tabs.find((tab) => tab.key === metric.value) || tabs[0])
const validDays = computed(() => current.value.filter((item) => item.score > 0).length)

const avgHours = computed(() => {
    const list = current.value.filter((item) => item.hours > 0)
    return list.length ? list.reduce((sum, item) => sum + item.hours, 0) / list.length : 0
})
const prevAvgHours = computed(() => {
    const list = previousData.value.filter((item) => item.hours > 0)
    return list.length ? list.reduce((sum, item) => sum + item.hours, 0) / list.length : 0
})
const hoursDelta = computed(() => avgHours.value - prevAvgHours.value)
const avgScore = computed(() => summary.value?.avgScore || 0)
const prevAvgScore = computed(() => {
    const list = previousData.value.filter((item) => item.score > 0)
    return list.length ? Math.round(list.reduce((sum, item) => sum + item.score, 0) / list.length) : 0
})
const scoreDelta = computed(() => avgScore.value - prevAvgScore.value)
const regularity = computed(() => summary.value?.regularity || 0)
const prevRegularity = computed(() => regularityOf(previousData.value))
const regularityDelta = computed(() => regularity.value - prevRegularity.value)
const reachDays = computed(() => current.value.filter((item) => item.hours >= 7).length)
const reachPercent = computed(() => (validDays.value ? Math.round((reachDays.value * 100) / validDays.value) : 0))

const updatedAt = computed(() => {
    const date = new Date()
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
})

const chartItems = computed(() =>
    current.value.map((item) => ({
        label: shortDate(item.date),
        date: shortDate(item.date),
        value: metricValue(item),
        display:
            metric.value === 'hours'
                ? `${item.hours} 小时`
                : metric.value === 'score'
                  ? `${item.score} 分`
                  : metric.value === 'bed'
                    ? item.bedTime || '—'
                    : `${item.wakeCount} 次`
    }))
)
const previousValues = computed(() => previousData.value.map((item) => metricValue(item)))

const chartConfig = computed(() => {
    if (metric.value === 'score') {
        return {
            min: 40,
            max: 100,
            target: 75,
            ticks: [
                { value: 40, label: '40' },
                { value: 60, label: '60' },
                { value: 80, label: '80' },
                { value: 100, label: '100' }
            ]
        }
    }
    if (metric.value === 'bed') {
        return {
            min: 22,
            max: 26,
            target: 23,
            ticks: [
                { value: 22, label: '22:00' },
                { value: 23, label: '23:00' },
                { value: 24, label: '00:00' },
                { value: 25, label: '01:00' },
                { value: 26, label: '02:00' }
            ]
        }
    }
    if (metric.value === 'wake') {
        return {
            min: 0,
            max: 5,
            target: 1,
            ticks: [
                { value: 0, label: '0' },
                { value: 1, label: '1' },
                { value: 2, label: '2' },
                { value: 3, label: '3' },
                { value: 4, label: '4' },
                { value: 5, label: '5' }
            ]
        }
    }
    return {
        min: 4,
        max: 9.5,
        target: 7,
        ticks: [
            { value: 4, label: '4h' },
            { value: 5, label: '5h' },
            { value: 6, label: '6h' },
            { value: 7, label: '7h' },
            { value: 8, label: '8h' },
            { value: 9, label: '9h' }
        ]
    }
})

const barItems = computed(() =>
    current.value.slice(-7).map((item) => ({
        date: item.date,
        hours: item.hours || 0,
        week: `周${'日一二三四五六'[new Date(`${item.date}T00:00:00`).getDay()]}`
    }))
)

const insightOne = computed(() => {
    const currentAvg = averageBed(current.value)
    const prevAvg = averageBed(previousData.value)
    if (!currentAvg || !prevAvg) return '继续保持规律入睡'
    const diff = Math.round((currentAvg - prevAvg) * 60)
    if (Math.abs(diff) < 5) return '入睡时间保持稳定'
    return diff > 0 ? `入睡时间整体推迟 ${diff} 分钟` : `入睡时间整体提前 ${Math.abs(diff)} 分钟`
})
const insightOneDesc = computed(() => {
    const currentAvg = averageBed(current.value)
    const prevAvg = averageBed(previousData.value)
    if (!currentAvg || !prevAvg) return '持续记录后可以看到更准确的入睡节律变化。'
    const diff = Math.round((currentAvg - prevAvg) * 60)
    if (diff > 0) {
        return '近期入睡时间后移，可能与晚间安排或压力有关。建议把最后一小时留给固定的放松流程。'
    }
    if (diff < 0) {
        return '入睡节律正在前移，身体的睡眠信号更稳定了，建议继续保持固定的起床时间。'
    }
    return '入睡节律与上期基本一致，说明当前作息已经比较稳定。'
})

const insightTwo = computed(() => {
    const list = current.value.filter((item) => item.score > 0 && item.deep)
    if (list.length === 0) return '深睡数据正在积累'
    const avgDeepRate =
        list.reduce((sum, item) => sum + (item.deep * 100) / Math.max(1, item.deep + item.light + item.rem + item.awake), 0) / list.length
    return avgDeepRate >= 20 ? `深睡占比约 ${avgDeepRate.toFixed(0)}%，处于理想区间` : `深睡占比约 ${avgDeepRate.toFixed(0)}%，仍有提升空间`
})
const insightTwoDesc = computed(() => {
    const list = current.value.filter((item) => item.score > 0 && item.deep)
    if (list.length === 0) return '继续佩戴设备或补录睡眠，即可看到深睡趋势。'
    const avgDeepRate =
        list.reduce((sum, item) => sum + (item.deep * 100) / Math.max(1, item.deep + item.light + item.rem + item.awake), 0) / list.length
    return avgDeepRate >= 20
        ? '规律运动与睡前热水泡脚有助于维持深睡，建议继续保持。'
        : '尝试固定起床时间、睡前降低室温，并减少睡前饮酒，帮助深睡占比回升。'
})

function metricValue(item: any) {
    if (metric.value === 'score') return item.score || 0
    if (metric.value === 'bed') return item.bedMinutes || 0
    if (metric.value === 'wake') return item.wakeCount || 0
    return item.hours || 0
}

function clue(item: any) {
    return item.score > 0
}

function averageBed(list: any[]) {
    const validList = list.filter((item) => item.bedMinutes > 0)
    return validList.length ? validList.reduce((sum, item) => sum + item.bedMinutes, 0) / validList.length : 0
}

function regularityOf(list: any[]) {
    const values = list.map((item) => item.hours).filter((value) => value > 0)
    if (values.length < 2) return 0
    const avg = values.reduce((sum, value) => sum + value, 0) / values.length
    const variance = values.reduce((sum, value) => sum + (value - avg) ** 2, 0) / values.length
    return Math.max(0, Math.round(100 - Math.sqrt(variance) * 18))
}

function formatDuration(hours: number) {
    const total = Math.round(hours * 60)
    return `${Math.floor(total / 60)}h${String(total % 60).padStart(2, '0')}m`
}

function shortDate(date: string) {
    const value = new Date(`${date}T00:00:00`)
    return `${value.getMonth() + 1}/${String(value.getDate()).padStart(2, '0')}`
}

function barHeight(hours: number) {
    if (!hours) return 4
    return Math.max(8, Math.round((hours / 9) * 150))
}

function exportPdf() {
    toast.info('已打开打印窗口，可选择「另存为 PDF」')
    window.setTimeout(() => window.print(), 200)
}

async function load() {
    try {
        const [trend, summaryData] = await Promise.all([
            sleepApi.trend(Math.min(180, period.value * 2)),
            sleepApi.trendSummary(period.value)
        ])
        all.value = trend
        summary.value = summaryData
    } catch (error: any) {
        toast.error(error.message)
    }
}

watch(period, load)
onMounted(load)
</script>

<style scoped>
.period-switch {
    display: flex;
    padding: 4px;
    border-radius: 10px;
    background: #ECECEF;
    gap: 2px;
}

.period-tab {
    height: 28px;
    padding: 0 12px;
    border-radius: 8px;
    color: var(--muted);
    font-size: 12px;
}

.period-tab.active {
    background: var(--card);
    color: var(--ink);
    font-weight: 600;
}

.tab-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;
}

.tab-group {
    display: flex;
    gap: 8px;
}

.tab {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.tab.active {
    background: var(--ink);
    border-color: var(--ink);
    color: #fff;
    font-weight: 600;
}

.sample-note {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted-2);
    font-size: 11px;
}

.metric-cards {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 20px;
}

.stat-card {
    padding: 17px 20px;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.stat-label {
    color: var(--muted);
    font-size: 12px;
}

.stat-row {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 8px;
}

.stat-row strong {
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.02em;
    line-height: 1.2;
}

.delta {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: var(--success-deep);
    font-size: 11px;
    padding-bottom: 3px;
}

.delta.down {
    color: var(--warn-deep);
}

.reach-bar {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
    margin-bottom: 8px;
}

.reach-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.main-chart-card {
    padding: 20px 24px;
    border-radius: 18px;
    margin-bottom: 20px;
}

.chart-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
}

.legend-group {
    display: flex;
    gap: 16px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.dot-brand {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    background: var(--brand);
}

.line-gray {
    width: 16px;
    height: 2px;
    background: #D1D1D6;
}

.line-dash {
    width: 16px;
    height: 1px;
    background: var(--muted-2);
}

.bottom-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 20px;
    align-items: start;
}

.bar-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.bar-area {
    position: relative;
    padding-top: 16px;
}

.target-line {
    position: absolute;
    left: 0;
    right: 0;
    top: 58%;
    height: 1px;
    background: var(--line);
}

.bar-group {
    position: relative;
    height: 170px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    padding: 0 8px;
    border-bottom: 1px solid var(--line);
}

.bar-col {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    gap: 4px;
    height: 100%;
}

.bar-value {
    font-size: 10px;
    color: var(--muted);
    height: 14px;
}

.bar-value.active {
    color: var(--brand);
    font-weight: 600;
}

.bar {
    width: 24px;
    border-radius: 7px 7px 0 0;
    background: var(--rem);
    transition: background 0.15s;
}

.bar.active {
    background: var(--brand);
}

.bar.empty {
    background: var(--fill);
}

.bar-axis {
    display: flex;
    justify-content: space-between;
    padding: 8px 8px 0;
}

.bar-axis span {
    flex: 1;
    text-align: center;
    font-size: 10px;
    color: var(--muted);
}

.bar-axis span.active {
    color: var(--brand);
    font-weight: 600;
}

.insights {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.insight-card {
    padding: 17px 21px;
    border-radius: 18px;
    display: flex;
    gap: 12px;
}

.insight-icon {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.insight-text {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.insight-text strong {
    font-size: 13px;
    font-weight: 600;
}

.insight-text p {
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.hint-card {
    padding: 17px 21px;
    border-radius: 18px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.hint-card strong {
    color: var(--ink-2);
    font-size: 12px;
    font-weight: 600;
}

.hint-card p {
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}
</style>

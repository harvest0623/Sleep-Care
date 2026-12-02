<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">睡眠日历</h1>
                <p class="page-sub">用分数色块回顾整月睡眠，快速定位异常夜晚</p>
            </div>
            <div class="row gap-12">
                <div class="month-switch">
                    <button class="month-arrow" @click="shiftMonth(-1)"><AppIcon name="left" :size="16" /></button>
                    <span class="month-label">{{ monthLabel }}</span>
                    <button class="month-arrow" :disabled="isCurrentMonth" @click="shiftMonth(1)">
                        <AppIcon name="right" :size="16" :class="{ 'muted-2': isCurrentMonth }" />
                    </button>
                </div>
                <button class="btn btn-ghost" @click="goCurrentMonth">本月</button>
                <button class="btn btn-primary" @click="openRecord()">
                    <AppIcon name="plus" :size="15" />补录睡眠
                </button>
            </div>
        </div>

        <div class="calendar-layout">
            <section class="card calendar-card">
                <div class="weekday-row">
                    <span v-for="week in weekdays" :key="week">{{ week }}</span>
                </div>
                <div class="weeks">
                    <div v-for="(week, index) in weeks" :key="index" class="week-row">
                        <button
                            v-for="cell in week"
                            :key="cell.key"
                            class="day-cell"
                            :class="cellClass(cell)"
                            :style="cellStyle(cell)"
                            @click="selectCell(cell)"
                        >
                            <span class="day-number" :style="{ color: cellTextColor(cell) }">{{ cell.day }}</span>
                            <template v-if="cell.score">
                                <span class="day-score" :style="{ color: cellTextColor(cell) }">{{ cell.score }}</span>
                            </template>
                            <span v-else-if="cell.currentMonth && cell.isPast && !cell.isToday" class="day-fill">
                                <AppIcon name="plus" :size="11" />补录
                            </span>
                            <span v-else-if="cell.isToday" class="day-today">待记录</span>
                        </button>
                    </div>
                </div>
                <div class="legend-row">
                    <span class="legend"><i class="block-excellent" />优秀 85+</span>
                    <span class="legend"><i class="block-good" />良好 75-84</span>
                    <span class="legend"><i class="block-normal" />一般 60-74</span>
                    <span class="legend"><i class="block-none" />无记录</span>
                </div>
            </section>

            <aside class="side-col">
                <section class="card stat-card">
                    <span class="stat-title">本月统计</span>
                    <div class="stat-row">
                        <div class="stat-item">
                            <span>记录天数</span>
                            <strong>{{ monthStats.count }} 天</strong>
                        </div>
                        <i class="stat-divider" />
                        <div class="stat-item">
                            <span>平均时长</span>
                            <strong>{{ monthStats.avgDuration }}</strong>
                        </div>
                    </div>
                    <div class="stat-row" style="padding-top: 14px">
                        <div class="stat-item">
                            <span>最佳夜晚</span>
                            <strong class="best">{{ monthStats.best }}</strong>
                        </div>
                        <i class="stat-divider" />
                        <div class="stat-item">
                            <span>最差夜晚</span>
                            <strong class="worst">{{ monthStats.worst }}</strong>
                        </div>
                    </div>
                </section>

                <section v-if="selectedRecord" class="card selected-card">
                    <div class="selected-head">
                        <div class="row gap-8">
                            <span class="score-pill">{{ selectedRecord.score }} 分</span>
                            <strong>{{ selectedLabel }}</strong>
                        </div>
                        <button class="link" @click="router.push(`/sleep/daily?date=${selectedDate}`)">
                            查看日报<AppIcon name="right" :size="14" />
                        </button>
                    </div>
                    <div class="selected-metrics">
                        <div>
                            <span>时长</span>
                            <strong>{{ selectedRecord.durationLabel }}</strong>
                        </div>
                        <div>
                            <span>入睡</span>
                            <strong>{{ selectedRecord.bedTime }}</strong>
                        </div>
                        <div>
                            <span>夜醒</span>
                            <strong>{{ selectedRecord.wakeCount ?? 0 }} 次</strong>
                        </div>
                    </div>
                    <div class="stage-wrap">
                        <StageBar
                            :deep="selectedRecord.deepMinutes"
                            :light="selectedRecord.lightMinutes"
                            :rem="selectedRecord.remMinutes"
                            :awake="selectedRecord.awakeMinutes"
                            :height="8"
                        />
                    </div>
                    <div class="selected-actions">
                        <button class="btn btn-ghost btn-block" @click="openRecord(selectedDate)">编辑记录</button>
                        <button class="btn btn-primary btn-block" @click="router.push('/sleep/trend')">查看周报</button>
                    </div>
                </section>

                <section v-else-if="selectedCell" class="card no-record-card">
                    <div class="row gap-8">
                        <AppIcon name="calendar" :size="16" class="muted-2" />
                        <strong>{{ selectedLabel }}没有记录</strong>
                    </div>
                    <p>点击无记录日期可直接补录，最多可回溯 30 天</p>
                    <button class="no-record-btn" @click="openRecord(selectedDate)">去补录</button>
                </section>

                <section class="insight-box">
                    <div class="row gap-6">
                        <AppIcon name="sparkle" :size="13" style="color: #A5A3F5" />
                        <span class="insight-tag">本月洞察</span>
                    </div>
                    <h4>{{ insightTitle }}</h4>
                    <p>{{ insightDesc }}</p>
                    <button class="insight-link" @click="router.push('/sleep/trend')">
                        查看趋势分析<AppIcon name="right" :size="14" />
                    </button>
                </section>
            </aside>
        </div>

        <SleepRecordDialog v-model:open="recordOpen" :initial="{ date: recordDate }" @saved="reload" />
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import StageBar from '../components/StageBar.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { sleepApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const weekdays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const month = ref(currentMonth())
const days = ref<any[]>([])
const selectedDate = ref('')
const selectedRecord = ref<any>(null)
const recordOpen = ref(false)
const recordDate = ref('')
const today = todayString()

const monthLabel = computed(() => {
    const [year, value] = month.value.split('-')
    return `${year} 年 ${Number(value)} 月`
})

const isCurrentMonth = computed(() => month.value >= currentMonth())

interface Cell {
    key: string
    day: number
    date: string
    score: number | null
    currentMonth: boolean
    isToday: boolean
    isPast: boolean
    isBlank: boolean
}

const weeks = computed(() => {
    if (days.value.length === 0) {
        return []
    }
    const [year, value] = month.value.split('-').map(Number)
    const first = new Date(year, value - 1, 1)
    const firstWeekday = (first.getDay() + 6) % 7
    const prevMonthDays = new Date(year, value - 1, 0).getDate()
    const cells: Cell[] = []
    for (let i = firstWeekday - 1; i >= 0; i--) {
        const day = prevMonthDays - i
        const prevMonth = new Date(year, value - 2, day)
        cells.push({
            key: `prev-${day}`,
            day,
            date: formatDate(prevMonth),
            score: null,
            currentMonth: false,
            isToday: false,
            isPast: true,
            isBlank: true
        })
    }
    for (const item of days.value) {
        cells.push({
            key: item.date,
            day: item.day,
            date: item.date,
            score: item.score,
            currentMonth: true,
            isToday: item.date === today,
            isPast: item.date < today,
            isBlank: false
        })
    }
    let nextDay = 1
    while (cells.length % 7 !== 0) {
        cells.push({
            key: `next-${nextDay}`,
            day: nextDay,
            date: '',
            score: null,
            currentMonth: false,
            isToday: false,
            isPast: false,
            isBlank: true
        })
        nextDay += 1
    }
    const result: Cell[][] = []
    for (let i = 0; i < cells.length; i += 7) {
        result.push(cells.slice(i, i + 7))
    }
    return result
})

const selectedCell = computed(() => {
    for (const week of weeks.value) {
        const found = week.find((cell) => cell.date === selectedDate.value)
        if (found) return found
    }
    return null
})

const selectedLabel = computed(() => {
    if (!selectedDate.value) return ''
    const date = new Date(`${selectedDate.value}T00:00:00`)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 周${'日一二三四五六'[date.getDay()]}`
})

const monthStats = computed(() => {
    const valid = days.value.filter((item) => item.score)
    const avgMinutes = valid.length
        ? Math.round(valid.reduce((sum, item) => sum + (item.hours || 0) * 60, 0) / valid.length)
        : 0
    const best = [...valid].sort((a, b) => b.score - a.score)[0]
    const worst = [...valid].sort((a, b) => a.score - b.score)[0]
    return {
        count: valid.length,
        avgDuration: avgMinutes ? `${Math.floor(avgMinutes / 60)}h${String(avgMinutes % 60).padStart(2, '0')}m` : '—',
        best: best ? `${Number(best.date.slice(5, 7))} 月 ${Number(best.date.slice(8))} 日 · ${best.score} 分` : '—',
        worst: worst ? `${Number(worst.date.slice(5, 7))} 月 ${Number(worst.date.slice(8))} 日 · ${worst.score} 分` : '—'
    }
})

const insightTitle = computed(() => {
    const valid = days.value.filter((item) => item.score)
    if (valid.length === 0) return '本月还没有足够的记录'
    const weekend = valid.filter((item) => [0, 6].includes(new Date(`${item.date}T00:00:00`).getDay()))
    const weekday = valid.filter((item) => ![0, 6].includes(new Date(`${item.date}T00:00:00`).getDay()))
    if (!weekend.length || !weekday.length) return '保持记录，洞察会更准确'
    const weekendAvg = weekend.reduce((sum, item) => sum + item.hours, 0) / weekend.length
    const weekdayAvg = weekday.reduce((sum, item) => sum + item.hours, 0) / weekday.length
    return weekendAvg > weekdayAvg ? '周末睡眠明显优于工作日' : '本周工作日节奏更稳定'
})

const insightDesc = computed(() => {
    const valid = days.value.filter((item) => item.score)
    const weekend = valid.filter((item) => [0, 6].includes(new Date(`${item.date}T00:00:00`).getDay()))
    const weekday = valid.filter((item) => ![0, 6].includes(new Date(`${item.date}T00:00:00`).getDay()))
    if (!weekend.length || !weekday.length) {
        return '继续记录睡眠，我们会在月底给出更完整的节律分析。'
    }
    const weekendAvg = weekend.reduce((sum, item) => sum + item.hours, 0) / weekend.length
    const weekdayAvg = weekday.reduce((sum, item) => sum + item.hours, 0) / weekday.length
    const diff = Math.round(Math.abs(weekendAvg - weekdayAvg) * 60)
    return `周末平均 ${formatHours(weekendAvg)}，工作日平均 ${formatHours(weekdayAvg)}，相差 ${diff} 分钟。`
})

function formatHours(hours: number) {
    const minutes = Math.round(hours * 60)
    return `${Math.floor(minutes / 60)}h${String(minutes % 60).padStart(2, '0')}m`
}

function pad(value: number) {
    return String(value).padStart(2, '0')
}

function formatDate(date: Date) {
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function todayString() {
    return formatDate(new Date())
}

function currentMonth() {
    const date = new Date()
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}`
}

function cellClass(cell: Cell) {
    if (cell.isBlank) return 'blank'
    if (cell.isToday) return 'today'
    if (cell.date === selectedDate.value) return 'selected'
    if (cell.score) return scoreClass(cell.score)
    if (!cell.currentMonth) return 'blank'
    return 'no-record'
}

function scoreClass(score: number) {
    if (score >= 85) return 'excellent'
    if (score >= 75) return 'good'
    return 'normal'
}

function cellStyle(cell: Cell) {
    return {}
}

function cellTextColor(cell: Cell) {
    if (cell.isBlank) return '#E5E5EA'
    if (cell.isToday) return '#5E5CE6'
    if (cell.score) {
        return cell.score >= 75 ? '#FFFFFF' : '#3C3A8F'
    }
    return '#8E8E93'
}

function shiftMonth(delta: number) {
    const [year, value] = month.value.split('-').map(Number)
    const date = new Date(year, value - 1 + delta, 1)
    month.value = `${date.getFullYear()}-${pad(date.getMonth() + 1)}`
    load()
}

function goCurrentMonth() {
    month.value = currentMonth()
    load()
}

function selectCell(cell: Cell) {
    if (!cell.currentMonth) return
    if (!cell.score) {
        if (cell.isPast) {
            openRecord(cell.date)
        }
        return
    }
    selectedDate.value = cell.date
    loadSelected(cell.date)
}

function openRecord(date?: string) {
    recordDate.value = date || (selectedDate.value || today)
    recordOpen.value = true
}

async function loadSelected(date: string) {
    try {
        const data: any = await sleepApi.daily(date)
        selectedRecord.value = data.record
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function load() {
    try {
        const data: any = await sleepApi.calendar(month.value)
        days.value = data.days || []
        const latest = [...days.value].reverse().find((item) => item.score)
        if (latest) {
            selectedDate.value = latest.date
            await loadSelected(latest.date)
        } else {
            selectedDate.value = ''
            selectedRecord.value = null
        }
    } catch (error: any) {
        toast.error(error.message)
    }
}

function reload() {
    load()
}

onMounted(load)
</script>

<style scoped>
.month-switch {
    height: 36px;
    padding: 0 9px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 8px;
}

.month-arrow {
    display: flex;
    align-items: center;
    color: var(--ink);
}

.month-label {
    min-width: 100px;
    text-align: center;
    font-size: 13px;
    font-weight: 600;
}

.calendar-layout {
    display: grid;
    grid-template-columns: 740px minmax(0, 1fr);
    gap: 20px;
    align-items: start;
}

.calendar-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.weekday-row {
    display: flex;
    padding-bottom: 8px;
}

.weekday-row span {
    flex: 1;
    text-align: center;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.week-row {
    display: flex;
    gap: 6px;
    padding-top: 6px;
}

.week-row:first-child {
    padding-top: 8px;
}

.day-cell {
    flex: 1;
    height: 78px;
    border-radius: 10px;
    padding: 8px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    align-items: flex-start;
    border: 1px solid transparent;
    transition: transform 0.12s ease;
}

.day-cell:hover {
    transform: translateY(-1px);
}

.day-number {
    font-size: 11px;
}

.day-score {
    font-size: 12px;
    font-weight: 600;
}

.day-fill,
.day-today {
    font-size: 10px;
    color: var(--muted-2);
    display: flex;
    align-items: center;
    gap: 3px;
}

.day-cell.blank {
    background: var(--fill-2);
}

.day-cell.excellent {
    background: #3C3A8F;
}

.day-cell.good {
    background: #7A78E8;
}

.day-cell.normal {
    background: #B9B8F5;
}

.day-cell.no-record {
    background: var(--fill);
}

.day-cell.today {
    background: var(--card);
    border-color: var(--brand);
}

.day-cell.selected {
    box-shadow: inset 0 0 0 2px #1D1D1F;
}

.legend-row {
    display: flex;
    gap: 20px;
    padding-top: 16px;
    border-top: 1px solid var(--line-2);
    margin-top: 16px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.legend i {
    width: 12px;
    height: 12px;
    border-radius: 4px;
}

.block-excellent {
    background: #3C3A8F;
}

.block-good {
    background: #7A78E8;
}

.block-normal {
    background: #B9B8F5;
}

.block-none {
    background: var(--fill);
    border: 1px solid var(--line);
}

.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.stat-card,
.selected-card,
.no-record-card {
    padding: 20px;
    border-radius: 18px;
}

.stat-title {
    color: var(--muted);
    font-size: 13px;
    font-weight: 600;
}

.stat-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding-top: 16px;
}

.stat-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.stat-item span {
    color: var(--muted);
    font-size: 11px;
}

.stat-item strong {
    font-size: 20px;
    font-weight: 600;
}

.stat-item strong.best {
    color: var(--success-deep);
    font-size: 14px;
}

.stat-item strong.worst {
    color: var(--warn-deep);
    font-size: 14px;
}

.stat-divider {
    width: 1px;
    height: 36px;
    background: var(--line-2);
}

.selected-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.score-pill {
    height: 24px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.selected-head strong {
    font-size: 14px;
    font-weight: 600;
}

.selected-metrics {
    display: flex;
    gap: 12px;
    padding-top: 16px;
}

.selected-metrics div {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.selected-metrics span {
    color: var(--muted);
    font-size: 11px;
}

.selected-metrics strong {
    font-size: 15px;
    font-weight: 600;
}

.stage-wrap {
    padding-top: 16px;
}

.selected-actions {
    display: flex;
    gap: 8px;
    padding-top: 16px;
}

.selected-actions .btn {
    height: 32px;
}

.no-record-card {
    border: 1px solid #D1D1D6;
    box-shadow: none;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.no-record-card strong {
    font-size: 12px;
    font-weight: 600;
}

.no-record-card p {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.no-record-btn {
    margin-top: 12px;
    height: 32px;
    border-radius: 9px;
    background: var(--ink);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.insight-box {
    padding: 20px;
    border-radius: 18px;
    background: #0B0B10;
    color: #fff;
}

.insight-tag {
    color: #A5A3F5;
    font-size: 10px;
}

.insight-box h4 {
    margin-top: 8px;
    font-size: 13px;
    font-weight: 600;
}

.insight-box p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.insight-link {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 4px;
    color: #fff;
    font-size: 11px;
}
</style>

<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">睡眠日历</h1>
                <p class="page-sub">用分数与颜色回顾整月睡眠，快速定位异常夜晚与作息规律</p>
            </div>
            <div class="row gap-10 head-actions">
                <div class="month-switch">
                    <button class="month-arrow" aria-label="上个月" @click="shiftMonth(-1)">
                        <AppIcon name="left" :size="16" />
                    </button>
                    <button class="month-label" @click="togglePicker">
                        <span>{{ monthLabel }}</span>
                        <AppIcon name="down" :size="12" class="muted-2" />
                    </button>
                    <button class="month-arrow" aria-label="下个月" :disabled="isCurrentMonth" @click="shiftMonth(1)">
                        <AppIcon name="right" :size="16" :class="{ 'muted-2': isCurrentMonth }" />
                    </button>
                    <div v-if="pickerOpen" class="picker-mask" @click="pickerOpen = false" />
                    <div v-if="pickerOpen" class="month-picker">
                        <div class="picker-head">
                            <button class="picker-arrow" @click="shiftPickerYear(-1)">
                                <AppIcon name="left" :size="14" />
                            </button>
                            <strong>{{ pickerYear }} 年</strong>
                            <button class="picker-arrow" :disabled="pickerYear >= currentYear" @click="shiftPickerYear(1)">
                                <AppIcon name="right" :size="14" />
                            </button>
                        </div>
                        <div class="picker-grid">
                            <button
                                v-for="item in 12"
                                :key="item"
                                class="picker-cell"
                                :class="{ active: pickerYear === viewedYear && item === viewedMonth }"
                                :disabled="isFutureMonth(item)"
                                @click="pickMonth(item)"
                            >
                                {{ item }} 月
                            </button>
                        </div>
                    </div>
                </div>
                <button class="btn btn-ghost" @click="goCurrentMonth">本月</button>
                <button class="btn btn-primary" @click="openRecord()">
                    <AppIcon name="plus" :size="15" />补录睡眠
                </button>
            </div>
        </div>

        <div class="kpi-grid">
            <div class="card kpi">
                <div class="kpi-head">
                    <span>记录覆盖</span>
                    <AppIcon name="calendar" :size="14" />
                </div>
                <strong class="kpi-value">{{ recordedCount }}<em>/{{ elapsedDays }} 天</em></strong>
                <div class="kpi-foot">
                    <div class="kpi-bar"><span :style="{ width: `${coverage}%` }" /></div>
                    <span>{{ coverage }}%</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>平均时长</span>
                    <AppIcon name="clock" :size="14" />
                </div>
                <strong class="kpi-value">{{ avgHours ? durationText(avgHours * 60) : '—' }}</strong>
                <div class="kpi-foot">
                    <template v-if="durationDelta !== null">
                        <span class="kpi-delta" :class="durationDelta >= 0 ? 'up' : 'down'">
                            <AppIcon :name="durationDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                            {{ Math.abs(durationDelta) }} 分钟
                        </span>
                        <span>较上月</span>
                    </template>
                    <span v-else>上期无记录</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>平均评分</span>
                    <AppIcon name="star" :size="14" />
                </div>
                <strong class="kpi-value">{{ recordedCount ? avgScore : '—' }}</strong>
                <div class="kpi-foot">
                    <template v-if="scoreDelta !== null">
                        <span class="kpi-delta" :class="scoreDelta >= 0 ? 'up' : 'down'">
                            <AppIcon :name="scoreDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                            {{ Math.abs(scoreDelta) }} 分
                        </span>
                        <span>较上月</span>
                    </template>
                    <span v-else>{{ recordedCount ? scoreLevel(avgScore) : '上期无记录' }}</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>平均入睡</span>
                    <AppIcon name="moon" :size="14" />
                </div>
                <strong class="kpi-value">{{ avgBedLabel }}</strong>
                <div class="kpi-foot">
                    <template v-if="bedDelta !== null">
                        <span class="kpi-delta" :class="bedDelta <= 0 ? 'up' : 'down'">
                            <AppIcon :name="bedDelta <= 0 ? 'arrowDown' : 'arrowUp'" :size="11" />
                            {{ Math.abs(bedDelta) }} 分钟
                        </span>
                        <span>{{ bedDelta <= 0 ? '较上月提前' : '较上月推迟' }}</span>
                    </template>
                    <span v-else>上期无记录</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>深睡占比</span>
                    <AppIcon name="wave" :size="14" />
                </div>
                <strong class="kpi-value">{{ avgDeepRate }}<em>%</em></strong>
                <div class="kpi-foot">
                    <div class="kpi-bar"><span :style="{ width: `${Math.min(100, avgDeepRate * 4)}%` }" /></div>
                    <span>目标 ≥20%</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>连续记录</span>
                    <AppIcon name="fire" :size="14" />
                </div>
                <strong class="kpi-value">{{ bestStreak }}<em>天</em></strong>
                <div class="kpi-foot">
                    <span>{{ bestStreak >= 7 ? '节律保持得不错' : '连续 7 天可解锁徽章' }}</span>
                </div>
            </div>
        </div>

        <div class="calendar-layout">
            <section class="card calendar-card">
                <div class="cal-head">
                    <div class="panel-title">
                        <h3>月度睡眠热力</h3>
                        <p>点击有记录的日期查看详情，点击空白日期可快速补录</p>
                    </div>
                    <span class="cal-chip">{{ recordedCount }} / {{ elapsedDays }} 天已记录</span>
                </div>
                <div v-if="weeks.length" class="calendar-body">
                    <div class="weekday-row">
                        <span v-for="week in weekdays" :key="week">{{ week }}</span>
                    </div>
                    <div class="weeks">
                        <div v-for="(week, index) in weeks" :key="index" class="week-row">
                            <button
                                v-for="cell in week"
                                :key="cell.key"
                                class="day-cell"
                                :class="[cellClass(cell), { selected: cell.date === selectedDate, today: cell.isToday }]"
                                :title="cellTitle(cell)"
                                @click="selectCell(cell)"
                            >
                                <div class="cell-top">
                                    <span class="day-number" :style="{ color: cellTextColor(cell) }">{{ cell.day }}</span>
                                    <i v-if="cell.isToday" class="today-dot" />
                                </div>
                                <template v-if="cell.currentMonth && cell.score">
                                    <span class="day-score" :style="{ color: cellTextColor(cell) }">{{ cell.score }}</span>
                                    <span class="day-duration" :style="{ color: cellTextColor(cell) }">
                                        {{ durationText((cell.hours || 0) * 60) }}
                                    </span>
                                    <div class="cell-stage">
                                        <i
                                            v-for="(segment, segIndex) in cellStages(cell.date)"
                                            :key="segIndex"
                                            :style="{ width: `${segment.width}%`, background: segment.color }"
                                        />
                                    </div>
                                </template>
                                <span
                                    v-else-if="cell.currentMonth && cell.isPast && cell.date"
                                    class="day-fill"
                                    :style="{ color: cellTextColor(cell) }"
                                >
                                    <AppIcon name="plus" :size="10" />补录
                                </span>
                                <span v-else-if="cell.isToday" class="day-today" :style="{ color: cellTextColor(cell) }">
                                    待记录
                                </span>
                            </button>
                        </div>
                    </div>
                    <div class="cal-foot">
                        <div class="legend-row">
                            <span class="legend"><i class="block-excellent" />优秀 85+</span>
                            <span class="legend"><i class="block-good" />良好 75-84</span>
                            <span class="legend"><i class="block-normal" />一般 60-74</span>
                            <span class="legend"><i class="block-poor" />偏差 &lt;60</span>
                            <span class="legend"><i class="block-none" />无记录</span>
                        </div>
                        <div v-if="missingDates.length" class="missing-row">
                            <span class="missing-label">可补录</span>
                            <button
                                v-for="item in missingDates"
                                :key="item.date"
                                class="missing-chip"
                                @click="openRecord(item.date)"
                            >
                                {{ item.label }}
                            </button>
                        </div>
                        <span v-else class="complete-note">
                            <AppIcon name="checkCircle" :size="13" />近 30 天已无缺失记录
                        </span>
                    </div>
                </div>
                <div v-else class="empty">本月暂无日历数据</div>
            </section>

            <aside class="side-col">
                <section v-if="selectedRecord" class="card selected-card">
                    <div class="selected-head">
                        <div class="selected-head-main">
                            <div class="row gap-8">
                                <span class="selected-date">{{ selectedLabel }}</span>
                                <span class="level-tag" :class="levelClass(selectedRecord.score)">
                                    {{ selectedRecord.scoreLevel }}
                                </span>
                            </div>
                            <p class="selected-tip">{{ selectedTips[0] || '查看完整日报，了解昨晚的睡眠结构。' }}</p>
                        </div>
                        <ProgressRing
                            :value="selectedRecord.score"
                            :size="72"
                            :stroke="7"
                            :color="ringColor(selectedRecord.score)"
                        />
                    </div>
                    <div class="selected-metrics">
                        <div>
                            <span>时长</span>
                            <strong>{{ selectedRecord.durationLabel }}</strong>
                        </div>
                        <div>
                            <span>入睡 → 起床</span>
                            <strong class="small-strong">{{ selectedRecord.bedTime }} → {{ selectedRecord.wakeTime }}</strong>
                        </div>
                        <div>
                            <span>夜醒</span>
                            <strong>{{ selectedRecord.wakeCount ?? 0 }} 次</strong>
                        </div>
                        <div>
                            <span>入睡耗时</span>
                            <strong>{{ selectedRecord.latencyMinutes ?? 0 }} 分</strong>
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
                    <p v-if="selectedRecord.note" class="selected-note">备注：{{ selectedRecord.note }}</p>
                    <div class="selected-actions">
                        <button class="btn btn-ghost btn-block" @click="openRecord(selectedDate)">编辑记录</button>
                        <button class="btn btn-primary btn-block" @click="goDaily(selectedDate)">查看日报</button>
                    </div>
                </section>

                <section v-else-if="selectedCell" class="card no-record-card">
                    <div class="row gap-8">
                        <AppIcon name="calendar" :size="16" class="muted-2" />
                        <strong>{{ selectedLabel }}还没有记录</strong>
                    </div>
                    <p>点击无记录日期可以直接补录，最多可回溯 30 天</p>
                    <button class="no-record-btn" @click="openRecord(selectedDate)">去补录</button>
                </section>

                <section v-else class="card empty-card">
                    <AppIcon name="calendar" :size="22" class="muted-2" />
                    <strong>选择一天查看详情</strong>
                    <p>有记录的日期会显示评分、时长与睡眠结构</p>
                </section>

                <section class="card overview-card">
                    <div class="side-head">
                        <h3>本月概览</h3>
                        <span>{{ monthLabel }}</span>
                    </div>
                    <div class="overview-grid">
                        <div>
                            <span>总睡眠</span>
                            <strong>{{ overview.totalLabel }}</strong>
                        </div>
                        <div>
                            <span>夜醒合计</span>
                            <strong>{{ overview.wakeTotal }} 次</strong>
                        </div>
                        <div>
                            <span>入睡耗时均值</span>
                            <strong>{{ recordedCount ? `${overview.avgLatency} 分` : '—' }}</strong>
                        </div>
                        <div>
                            <span>深睡总时长</span>
                            <strong>{{ overview.deepLabel }}</strong>
                        </div>
                    </div>
                    <div class="dist-wrap">
                        <div class="dist-bar">
                            <i
                                v-for="item in distribution"
                                :key="item.label"
                                :style="{ width: `${item.percent}%`, background: item.color }"
                            />
                        </div>
                        <div class="dist-items">
                            <span v-for="item in distribution" :key="item.label">
                                <i :style="{ background: item.color }" />{{ item.label }} {{ item.count }}
                            </span>
                        </div>
                    </div>
                </section>

                <section class="insight-box">
                    <div class="insight-head">
                        <AppIcon name="sparkle" :size="13" />
                        <span>本月洞察</span>
                    </div>
                    <h4>{{ insights[0]?.title }}</h4>
                    <p>{{ insights[0]?.desc }}</p>
                    <ul v-if="insights.length > 1" class="insight-list">
                        <li v-for="item in insights.slice(1)" :key="item.title">
                            <i />
                            <span>{{ item.title }}</span>
                        </li>
                    </ul>
                    <button class="insight-link" @click="goTrend">
                        查看趋势分析<AppIcon name="right" :size="14" />
                    </button>
                </section>
            </aside>
        </div>

        <div class="grid-row cols-2">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>周内节律</h3>
                        <p>本月各星期几的平均评分与睡眠时长</p>
                    </div>
                    <span class="panel-sub">按星期聚合</span>
                </div>
                <div class="weekday-chart">
                    <div v-for="item in weekdayStats" :key="item.label" class="wd-col">
                        <span class="wd-score">{{ item.count ? item.score : '—' }}</span>
                        <div class="wd-track">
                            <span :class="{ empty: !item.count }" :style="{ height: `${item.height}%` }" />
                        </div>
                        <span class="wd-label">{{ item.label }}</span>
                        <span class="wd-hours">{{ item.count ? durationText(item.hours * 60) : '—' }}</span>
                    </div>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠结构</h3>
                        <p>本月各睡眠阶段的总时长与占比</p>
                    </div>
                    <span class="panel-sub">{{ stageTotals.totalLabel }}</span>
                </div>
                <StageBar :deep="stageTotals.deep" :light="stageTotals.light" :rem="stageTotals.rem" :awake="stageTotals.awake" :height="12" />
                <div class="stage-list">
                    <div v-for="item in stageItems" :key="item.name" class="stage-item">
                        <span class="stage-dot" :style="{ background: item.color }" />
                        <span class="stage-name">{{ item.name }}</span>
                        <strong>{{ item.percent }}%</strong>
                        <span class="stage-min">{{ item.label }}</span>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>深睡目标 ≥ 20%</span>
                    <span :class="avgDeepRate >= 20 ? 'foot-good' : 'foot-warn'">当前 {{ avgDeepRate }}%，{{ avgDeepRate >= 20 ? '已达标' : '仍需加强' }}</span>
                </div>
            </section>
        </div>

        <div class="grid-row cols-2">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>入睡时间分布</h3>
                        <p>本月每晚入睡时间落在哪个区间</p>
                    </div>
                    <span class="panel-sub">{{ recordedCount }} 晚样本</span>
                </div>
                <div class="bucket-list">
                    <div v-for="item in bedBuckets" :key="item.label" class="bucket-row">
                        <span class="bucket-label">{{ item.label }}</span>
                        <div class="bucket-track"><span :style="{ width: `${item.width}%` }" /></div>
                        <span class="bucket-count">{{ item.count }} 晚</span>
                        <span class="bucket-percent">{{ item.percent }}%</span>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>平均入睡 <strong>{{ avgBedLabel }}</strong></span>
                    <span>平均起床 <strong>{{ avgWakeLabel }}</strong></span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>本月成就</h3>
                        <p>记录、时长与深睡目标达成情况</p>
                    </div>
                    <span class="panel-sub">{{ unlockedCount }} / {{ badges.length }} 已解锁</span>
                </div>
                <div class="badge-grid">
                    <div v-for="badge in badges" :key="badge.name" class="badge" :class="{ unlocked: badge.unlocked }">
                        <div class="badge-icon"><AppIcon :name="badge.icon" :size="15" /></div>
                        <div class="badge-info">
                            <div class="badge-top">
                                <strong>{{ badge.name }}</strong>
                                <span>{{ badge.value }}/{{ badge.target }}{{ badge.unit }}</span>
                            </div>
                            <p>{{ badge.desc }}</p>
                            <div class="badge-bar"><span :style="{ width: `${badge.progress}%` }" /></div>
                        </div>
                    </div>
                </div>
            </section>
        </div>

        <section class="card panel heatmap-card">
            <div class="panel-head">
                <div class="panel-title">
                    <h3>年度睡眠热力图</h3>
                    <p>{{ viewedYear }} 年 · 每一格代表一天，颜色越深评分越高，点击可跳转</p>
                </div>
                <div class="year-switch">
                    <button class="picker-arrow" aria-label="上一年" @click="shiftYear(-1)">
                        <AppIcon name="left" :size="14" />
                    </button>
                    <strong>{{ viewedYear }}</strong>
                    <button class="picker-arrow" aria-label="下一年" :disabled="viewedYear >= currentYear" @click="shiftYear(1)">
                        <AppIcon name="right" :size="14" />
                    </button>
                </div>
            </div>
            <div class="heat-wrap">
                <div class="heat-weekdays">
                    <span>一</span><span /><span>三</span><span /><span>五</span><span /><span>日</span>
                </div>
                <div class="heat-main">
                    <div class="heat-months" :style="{ gridTemplateColumns: `repeat(${heatWeeks.length}, minmax(0, 1fr))` }">
                        <span v-for="(label, index) in heatMonthLabels" :key="index" class="heat-month">{{ label }}</span>
                    </div>
                    <div class="heat-grid" :style="{ gridTemplateColumns: `repeat(${heatWeeks.length}, minmax(0, 1fr))` }">
                        <template v-for="(week, weekIndex) in heatWeeks" :key="weekIndex">
                            <span
                                v-for="cell in week"
                                :key="cell.date"
                                class="heat-cell"
                                :class="heatClass(cell)"
                                :title="heatTitle(cell)"
                                @click="onHeatClick(cell)"
                            />
                        </template>
                    </div>
                </div>
            </div>
            <div class="heat-foot">
                <span>全年记录 {{ yearSummary.days }} 天 · 平均 {{ yearSummary.avgScore || '—' }} 分</span>
                <span v-if="yearSummary.bestMonth">最佳月份 {{ yearSummary.bestMonth }}</span>
                <div class="heat-legend">
                    <span>少</span>
                    <i class="hg lv0" /><i class="hg lv1" /><i class="hg lv2" /><i class="hg lv3" />
                    <span>多</span>
                </div>
            </div>
        </section>

        <section class="card panel records-card">
            <div class="panel-head">
                <div class="panel-title">
                    <h3>本月记录明细</h3>
                    <p>{{ monthLabel }}共 {{ monthRecordRows.length }} 条睡眠记录</p>
                </div>
                <button v-if="monthRecordRows.length > 8" class="link" @click="showAllRecords = !showAllRecords">
                    {{ showAllRecords ? '收起' : `展开全部 ${monthRecordRows.length} 条` }}
                </button>
            </div>
            <div v-if="visibleRecords.length" class="record-table">
                <div v-for="record in visibleRecords" :key="record.date" class="record-row" @click="selectRecordDate(record.date)">
                    <span class="rec-date">{{ record.dateLabel }}</span>
                    <span class="rec-score" :class="levelClass(record.score)">{{ record.score }}</span>
                    <span class="rec-duration">{{ record.durationLabel }}</span>
                    <span class="rec-time">{{ record.bedTime }} — {{ record.wakeTime }}</span>
                    <span class="rec-meta">夜醒 {{ record.wakeCount ?? 0 }} 次 · 入睡耗时 {{ record.latencyMinutes ?? 0 }} 分</span>
                    <div class="rec-stage">
                        <StageBar
                            :deep="record.deepMinutes"
                            :light="record.lightMinutes"
                            :rem="record.remMinutes"
                            :awake="record.awakeMinutes"
                            :height="6"
                        />
                    </div>
                    <button class="link rec-link" @click.stop="goDaily(record.date)">
                        查看<AppIcon name="right" :size="12" />
                    </button>
                </div>
            </div>
            <div v-else class="empty">本月还没有睡眠记录</div>
        </section>

        <SleepRecordDialog v-model:open="recordOpen" :initial="{ date: recordDate }" @saved="reload" />
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import StageBar from '../components/StageBar.vue'
import ProgressRing from '../components/ProgressRing.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { sleepApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const weekdays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const today = todayString()
const month = ref(currentMonth())
const days = ref<any[]>([])
const allRecords = ref<any[]>([])
const selectedDate = ref('')
const selectedRecord = ref<any>(null)
const selectedTips = ref<string[]>([])
const recordOpen = ref(false)
const recordDate = ref('')
const pickerOpen = ref(false)
const pickerYear = ref(Number(currentMonth().slice(0, 4)))
const showAllRecords = ref(false)

const currentYear = Number(currentMonth().slice(0, 4))
const viewedYear = computed(() => Number(month.value.slice(0, 4)))
const viewedMonth = computed(() => Number(month.value.slice(5, 7)))
const monthLabel = computed(() => `${viewedYear.value} 年 ${viewedMonth.value} 月`)
const isCurrentMonth = computed(() => month.value >= currentMonth())

interface Cell {
    key: string
    day: number
    date: string
    score: number | null
    hours: number | null
    currentMonth: boolean
    isToday: boolean
    isPast: boolean
    isBlank: boolean
}

const recordMap = computed(() => {
    const map = new Map<string, any>()
    allRecords.value.forEach((item) => map.set(item.date, item))
    return map
})

const monthRecords = computed(() =>
    allRecords.value
        .filter((item) => item.date && item.date.slice(0, 7) === month.value)
        .slice()
        .sort((a, b) => a.date.localeCompare(b.date))
)

const prevMonthKey = computed(() => shiftMonthKey(month.value, -1))
const prevMonthRecords = computed(() =>
    allRecords.value.filter((item) => item.date && item.date.slice(0, 7) === prevMonthKey.value)
)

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
            hours: null,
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
            hours: item.hours,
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
            hours: null,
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

const recordedCount = computed(() => monthRecords.value.length)

const elapsedDays = computed(() => {
    const current = currentMonth()
    if (month.value === current) return Number(today.slice(8))
    if (month.value > current) return 0
    return daysInMonth(month.value)
})

const coverage = computed(() =>
    elapsedDays.value ? Math.min(100, Math.round((recordedCount.value * 100) / elapsedDays.value)) : 0
)

const avgHours = computed(() => mean(monthRecords.value.map((item) => Number(item.hours) || 0)))
const prevAvgHours = computed(() => mean(prevMonthRecords.value.map((item) => Number(item.hours) || 0)))
const durationDelta = computed(() =>
    recordedCount.value && prevMonthRecords.value.length ? Math.round((avgHours.value - prevAvgHours.value) * 60) : null
)

const avgScore = computed(() => Math.round(mean(monthRecords.value.map((item) => Number(item.score) || 0))))
const prevAvgScore = computed(() => Math.round(mean(prevMonthRecords.value.map((item) => Number(item.score) || 0))))
const scoreDelta = computed(() =>
    recordedCount.value && prevMonthRecords.value.length ? avgScore.value - prevAvgScore.value : null
)

const avgBedLabel = computed(() => avgClock(monthRecords.value.map((item) => item.bedTime)))
const avgWakeLabel = computed(() => avgClock(monthRecords.value.map((item) => item.wakeTime), false))
const bedDelta = computed(() => {
    if (!recordedCount.value || !prevMonthRecords.value.length) return null
    const current = mean(monthRecords.value.map((item) => bedMinutes(item.bedTime)).filter((value) => value !== null) as number[])
    const previous = mean(prevMonthRecords.value.map((item) => bedMinutes(item.bedTime)).filter((value) => value !== null) as number[])
    return Math.round(current - previous)
})

const avgDeepRate = computed(() => {
    const total = sumBy(monthRecords.value, 'totalMinutes')
    const deep = sumBy(monthRecords.value, 'deepMinutes')
    return total ? Math.round((deep * 100) / total) : 0
})

const bestStreak = computed(() => longestStreak(monthRecords.value.map((item) => item.date)))

const overview = computed(() => {
    const total = sumBy(monthRecords.value, 'totalMinutes')
    const deep = sumBy(monthRecords.value, 'deepMinutes')
    const wakeTotal = sumBy(monthRecords.value, 'wakeCount')
    const latency = mean(monthRecords.value.map((item) => Number(item.latencyMinutes) || 0))
    return {
        totalLabel: total ? durationText(total) : '—',
        deepLabel: deep ? durationText(deep) : '—',
        wakeTotal,
        avgLatency: recordedCount.value ? Math.round(latency) : 0
    }
})

const distribution = computed(() => {
    const buckets = [
        { label: '优秀', min: 85, color: 'var(--deep)', count: 0 },
        { label: '良好', min: 75, color: 'var(--light)', count: 0 },
        { label: '一般', min: 60, color: 'var(--rem)', count: 0 },
        { label: '偏差', min: 0, color: 'var(--warn)', count: 0 }
    ]
    monthRecords.value.forEach((item) => {
        const score = Number(item.score) || 0
        if (score >= 85) buckets[0].count += 1
        else if (score >= 75) buckets[1].count += 1
        else if (score >= 60) buckets[2].count += 1
        else buckets[3].count += 1
    })
    const total = recordedCount.value || 1
    return buckets.map((item) => ({ ...item, percent: (item.count * 100) / total }))
})

const weekdayStats = computed(() =>
    weekdays.map((label, index) => {
        const list = monthRecords.value.filter(
            (item) => (new Date(`${item.date}T00:00:00`).getDay() + 6) % 7 === index
        )
        const score = list.length ? Math.round(mean(list.map((item) => Number(item.score) || 0))) : 0
        const hours = list.length ? mean(list.map((item) => Number(item.hours) || 0)) : 0
        return { label, count: list.length, score, hours, height: list.length ? Math.max(6, score) : 4 }
    })
)

const stageTotals = computed(() => {
    const deep = sumBy(monthRecords.value, 'deepMinutes')
    const light = sumBy(monthRecords.value, 'lightMinutes')
    const rem = sumBy(monthRecords.value, 'remMinutes')
    const awake = sumBy(monthRecords.value, 'awakeMinutes')
    const total = Math.max(1, deep + light + rem + awake)
    return {
        deep,
        light,
        rem,
        awake,
        total,
        totalLabel: durationText(deep + light + rem + awake)
    }
})

const stageItems = computed(() => {
    const total = Math.max(1, stageTotals.value.deep + stageTotals.value.light + stageTotals.value.rem + stageTotals.value.awake)
    return [
        { name: '深睡', key: 'deep', color: 'var(--deep)', minutes: stageTotals.value.deep },
        { name: '浅睡', key: 'light', color: 'var(--light)', minutes: stageTotals.value.light },
        { name: 'REM', key: 'rem', color: 'var(--rem)', minutes: stageTotals.value.rem },
        { name: '清醒', key: 'awake', color: 'var(--awake)', minutes: stageTotals.value.awake }
    ].map((item) => ({
        ...item,
        percent: Math.round((item.minutes * 100) / total),
        label: durationText(item.minutes)
    }))
})

const bedBuckets = computed(() => {
    const defs = [
        { label: '22:00 前', from: -Infinity, to: 22 * 60 },
        { label: '22:00 - 23:00', from: 22 * 60, to: 23 * 60 },
        { label: '23:00 - 00:00', from: 23 * 60, to: 24 * 60 },
        { label: '00:00 - 01:00', from: 24 * 60, to: 25 * 60 },
        { label: '01:00 后', from: 25 * 60, to: Infinity }
    ]
    const values = monthRecords.value
        .map((item) => bedMinutes(item.bedTime))
        .filter((value) => value !== null) as number[]
    const counts = defs.map(() => 0)
    values.forEach((value) => {
        const index = defs.findIndex((item) => value >= item.from && value < item.to)
        if (index >= 0) counts[index] += 1
    })
    const max = Math.max(1, ...counts)
    return defs.map((item, index) => ({
        label: item.label,
        req: item,
        count: counts[index],
        percent: values.length ? Math.round((counts[index] * 100) / values.length) : 0,
        width: (counts[index] * 100) / max
    }))
})

const badges = computed(() => {
    const reach7 = monthRecords.value.filter((item) => (Number(item.totalMinutes) || 0) >= 420).length
    const early = monthRecords.value.filter((item) => {
        const value = bedMinutes(item.bedTime)
        return value !== null && value <= 23 * 60 + 30
    }).length
    const defs = [
        { name: '记录达人', desc: '本月记录满 15 天', icon: 'edit', value: recordedCount.value, target: 15, unit: '天' },
        { name: '连续七夜', desc: '连续记录 7 天', icon: 'fire', value: bestStreak.value, target: 7, unit: '天' },
        { name: '七小时俱乐部', desc: '睡眠 ≥7h 达 15 晚', icon: 'moon', value: reach7, target: 15, unit: '晚' },
        { name: '深睡守护', desc: '平均深睡 ≥20%', icon: 'wave', value: avgDeepRate.value, target: 20, unit: '%' },
        { name: '早睡挑战', desc: '23:30 前入睡 10 晚', icon: 'clock', value: early, target: 10, unit: '晚' },
        { name: '全月坚持', desc: '记录覆盖 ≥90%', icon: 'target', value: coverage.value, target: 90, unit: '%' }
    ]
    return defs.map((item) => ({
        ...item,
        progress: Math.min(100, Math.round((item.value * 100) / item.target)),
        unlocked: item.value >= item.target
    }))
})

const unlockedCount = computed(() => badges.value.filter((item) => item.unlocked).length)

const insights = computed(() => {
    const list: Array<{ title: string; desc: string }> = []
    if (!monthRecords.value.length) {
        return [
            {
                title: '本月还没有睡眠记录',
                desc: '点击日历中的日期或右上角"补录睡眠"，统计、周节律与结构分析会自动生成。'
            },
            {
                title: '补齐最近 30 天的记录',
                desc: '连续记录满 7 天后，趋势与洞察会更贴近真实节律。'
            }
        ]
    }
    const sorted = [...monthRecords.value].sort((a, b) => Number(b.score) - Number(a.score))
    const best = sorted[0]
    const worst = sorted[sorted.length - 1]
    list.push({
        title: `${shortDate(best.date)} 是本月最佳夜晚`,
        desc: `当晚睡满 ${best.durationLabel}，得分 ${best.score} 分；${shortDate(worst.date)} 是本月亮点最低的一晚（${worst.score} 分）。`
    })
    const weekend = monthRecords.value.filter((item) => isWeekend(item.date))
    const weekday = monthRecords.value.filter((item) => !isWeekend(item.date))
    if (weekend.length && weekday.length) {
        const weekendAvg = mean(weekend.map((item) => Number(item.hours) || 0))
        const weekdayAvg = mean(weekday.map((item) => Number(item.hours) || 0))
        const diff = Math.round(Math.abs(weekendAvg - weekdayAvg) * 60)
        list.push({
            title: weekendAvg > weekdayAvg ? '周末睡眠明显优于工作日' : '工作日作息反而更稳定',
            desc: `周末平均 ${durationText(weekendAvg * 60)}，工作日平均 ${durationText(weekdayAvg * 60)}，相差 ${diff} 分钟。`
        })
    }
    const late = monthRecords.value.filter((item) => {
        const value = bedMinutes(item.bedTime)
        return value !== null && value >= 24 * 60 + 30
    })
    if (late.length) {
        list.push({
            title: `有 ${late.length} 晚在 00:30 之后入睡`,
            desc: '晚睡会压缩前半夜的深睡窗口，尝试把上床时间提前 20 分钟。'
        })
    }
    const gap = elapsedDays.value - recordedCount.value
    if (gap > 0) {
        list.push({
            title: `还有 ${gap} 天没有记录`,
            desc: '补齐缺失日期后，可以更准确判断作息变化与异常夜晚。'
        })
    }
    if (avgDeepRate.value < 20) {
        list.push({
            title: '深睡占比略低于目标',
            desc: `本月平均深睡 ${avgDeepRate.value}%，目标为 20%，可以从固定起床时间开始调整。`
        })
    }
    return list.slice(0, 3)
})

const missingDates = computed(() => {
    const limit = new Date()
    limit.setDate(limit.getDate() - 30)
    const limitText = formatDate(limit)
    return days.value
        .filter((item) => item.date < today && !item.score && item.date >= limitText && item.date.slice(0, 7) === month.value)
        .map((item) => ({ date: item.date, label: shortDate(item.date) }))
        .slice(0, 8)
})

const heatWeeks = computed(() => {
    const year = viewedYear.value
    const start = new Date(year, 0, 1)
    const offset = (start.getDay() + 6) % 7
    const end = new Date(year, 11, 31)
    const weeksList: Array<Array<{ date: string; inYear: boolean; score: number | null }>> = []
    let cursor = new Date(year, 0, 1 - offset)
    while (cursor <= end) {
        const week = []
        for (let index = 0; index < 7; index++) {
            const date = new Date(cursor.getFullYear(), cursor.getMonth(), cursor.getDate() + index)
            const dateText = formatDate(date)
            const record = recordMap.value.get(dateText)
            week.push({
                date: dateText,
                inYear: date.getFullYear() === year,
                score: record ? Number(record.score) : null
            })
        }
        weeksList.push(week)
        cursor = new Date(cursor.getFullYear(), cursor.getMonth(), cursor.getDate() + 7)
    }
    return weeksList
})

const heatMonthLabels = computed(() =>
    heatWeeks.value.map((week) => {
        const first = week.find((cell) => cell.inYear && cell.date.slice(8) === '01')
        return first ? `${Number(first.date.slice(5, 7))}月` : ''
    })
)

const yearSummary = computed(() => {
    const list = allRecords.value.filter((item) => item.date && item.date.startsWith(`${viewedYear.value}-`))
    const avg = list.length ? Math.round(mean(list.map((item) => Number(item.score) || 0))) : 0
    const groups = new Map<string, number[]>()
    list.forEach((item) => {
        const key = item.date.slice(0, 7)
        if (!groups.has(key)) groups.set(key, [])
        groups.get(key)!.push(Number(item.score) || 0)
    })
    let bestMonth = ''
    let bestScore = 0
    groups.forEach((scores, key) => {
        const monthAvg = mean(scores)
        if (monthAvg > bestScore) {
            bestScore = monthAvg
            bestMonth = `${Number(key.slice(5, 7))} 月`
        }
    })
    return { days: list.length, avgScore: avg, bestMonth }
})

const monthRecordRows = computed(() => [...monthRecords.value].sort((a, b) => b.date.localeCompare(a.date)))
const visibleRecords = computed(() =>
    showAllRecords.value ? monthRecordRows.value : monthRecordRows.value.slice(0, 8)
)

function sumBy(list: any[], key: string) {
    return list.reduce((sum, item) => sum + (Number(item[key]) || 0), 0)
}

function mean(values: number[]) {
    if (!values.length) return 0
    return values.reduce((sum, value) => sum + value, 0) / values.length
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

function shiftMonthKey(key: string, delta: number) {
    const [year, value] = key.split('-').map(Number)
    const date = new Date(year, value - 1 + delta, 1)
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}`
}

function daysInMonth(key: string) {
    const [year, value] = key.split('-').map(Number)
    return new Date(year, value, 0).getDate()
}

function durationText(minutes: number) {
    const total = Math.max(0, Math.round(minutes))
    return `${Math.floor(total / 60)}h${pad(total % 60)}m`
}

function shortDate(date: string) {
    return `${Number(date.slice(5, 7))} 月 ${Number(date.slice(8))} 日`
}

function isWeekend(date: string) {
    return [0, 6].includes(new Date(`${date}T00:00:00`).getDay())
}

function bedMinutes(time?: string | null) {
    if (!time) return null
    const [hour, minute] = time.split(':').map(Number)
    if (Number.isNaN(hour) || Number.isNaN(minute)) return null
    const value = hour * 60 + minute
    return hour < 12 ? value + 24 * 60 : value
}

function avgClock(times: Array<string | null | undefined>, wrap = true) {
    const values = times
        .map((time) => (wrap ? bedMinutes(time) : clockMinutes(time)))
        .filter((value) => value !== null) as number[]
    if (!values.length) return '—'
    const average = Math.round(mean(values))
    const value = wrap ? average % (24 * 60) : average
    return `${pad(Math.floor(value / 60))}:${pad(value % 60)}`
}

function clockMinutes(time?: string | null) {
    if (!time) return null
    const [hour, minute] = time.split(':').map(Number)
    if (Number.isNaN(hour) || Number.isNaN(minute)) return null
    return hour * 60 + minute
}

function longestStreak(dates: string[]) {
    const unique = Array.from(new Set(dates)).sort()
    let best = 0
    let current = 0
    let previous = ''
    unique.forEach((date) => {
        if (!previous) {
            current = 1
        } else {
            const diff = (new Date(`${date}T00:00:00`).getTime() - new Date(`${previous}T00:00:00`).getTime()) / 86400000
            current = diff === 1 ? current + 1 : 1
        }
        best = Math.max(best, current)
        previous = date
    })
    return best
}

function scoreLevel(score: number) {
    if (score >= 85) return '优秀'
    if (score >= 75) return '良好'
    if (score >= 60) return '一般'
    return '偏差'
}

function levelClass(score: number) {
    if (score >= 85) return 'lv-excellent'
    if (score >= 75) return 'lv-good'
    if (score >= 60) return 'lv-normal'
    return 'lv-poor'
}

function ringColor(score: number) {
    if (score >= 85) return 'var(--brand)'
    if (score >= 75) return 'var(--light)'
    return 'var(--warn)'
}

function scoreClass(score: number) {
    if (score >= 85) return 'excellent'
    if (score >= 75) return 'good'
    if (score >= 60) return 'normal'
    return 'poor'
}

function cellClass(cell: Cell) {
    if (cell.isBlank || !cell.currentMonth) return 'blank'
    return cell.score ? scoreClass(cell.score) : 'no-record'
}

function cellTextColor(cell: Cell) {
    if (cell.isBlank || !cell.currentMonth) return 'var(--muted-2)'
    if (cell.score) {
        if (cell.score >= 75) return '#FFFFFF'
        if (cell.score >= 60) return '#3C3A8F'
        return 'var(--warn-deep)'
    }
    if (cell.isToday) return 'var(--brand)'
    return 'var(--muted)'
}

function cellStages(date: string) {
    const record = recordMap.value.get(date)
    if (!record) return []
    const total = Math.max(
        1,
        (Number(record.deepMinutes) || 0) +
            (Number(record.lightMinutes) || 0) +
            (Number(record.remMinutes) || 0) +
            (Number(record.awakeMinutes) || 0)
    )
    return [
        { width: ((Number(record.deepMinutes) || 0) * 100) / total, color: 'var(--deep)' },
        { width: ((Number(record.lightMinutes) || 0) * 100) / total, color: 'var(--light)' },
        { width: ((Number(record.remMinutes) || 0) * 100) / total, color: 'var(--rem)' },
        { width: ((Number(record.awakeMinutes) || 0) * 100) / total, color: 'var(--awake)' }
    ]
}

function cellTitle(cell: Cell) {
    if (!cell.currentMonth) return ''
    const record = recordMap.value.get(cell.date)
    if (!record) return `${shortDate(cell.date)} · 无记录`
    return `${shortDate(cell.date)} · ${record.score} 分 · ${record.durationLabel} · ${record.bedTime}-${record.wakeTime}`
}

function heatClass(cell: { inYear: boolean; score: number | null }) {
    if (!cell.inYear) return 'out'
    if (cell.score === null || cell.score === undefined) return 'none'
    if (cell.score >= 85) return 'lv3'
    if (cell.score >= 75) return 'lv2'
    if (cell.score >= 60) return 'lv1'
    return 'lv0'
}

function heatTitle(cell: { inYear: boolean; date: string; score: number | null }) {
    if (!cell.inYear) return ''
    return cell.score === null ? `${shortDate(cell.date)} · 无记录` : `${shortDate(cell.date)} · ${cell.score} 分`
}

function shiftMonth(delta: number) {
    const next = shiftMonthKey(month.value, delta)
    if (next > currentMonth()) return
    month.value = next
    loadMonth()
}

function goCurrentMonth() {
    pickerOpen.value = false
    month.value = currentMonth()
    loadMonth()
}

function togglePicker() {
    pickerYear.value = viewedYear.value
    pickerOpen.value = !pickerOpen.value
}

function shiftPickerYear(delta: number) {
    const next = pickerYear.value + delta
    if (next < 2000 || next > currentYear) return
    pickerYear.value = next
}

function pickMonth(value: number) {
    const key = `${pickerYear.value}-${pad(value)}`
    if (key > currentMonth()) return
    pickerOpen.value = false
    month.value = key
    loadMonth()
}

function isFutureMonth(value: number) {
    return `${pickerYear.value}-${pad(value)}` > currentMonth()
}

function shiftYear(delta: number) {
    const next = viewedYear.value + delta
    if (next < 2000 || next > currentYear) return
    const key = `${next}-${pad(viewedMonth.value)}`
    month.value = key > currentMonth() ? currentMonth() : key
    loadMonth()
}

async function onHeatClick(cell: { inYear: boolean; date: string }) {
    if (!cell.inYear) return
    const key = cell.date.slice(0, 7)
    if (key > currentMonth()) return
    month.value = key
    await loadMonth()
    if (recordMap.value.has(cell.date)) {
        selectedDate.value = cell.date
        await loadSelected(cell.date)
    }
}

function selectCell(cell: Cell) {
    if (!cell.currentMonth) return
    if (cell.score) {
        selectedDate.value = cell.date
        loadSelected(cell.date)
        return
    }
    if (cell.date <= today) {
        openRecord(cell.date)
    }
}

function selectRecordDate(date: string) {
    selectedDate.value = date
    loadSelected(date)
}

function openRecord(date?: string) {
    recordDate.value = date || (selectedDate.value || today)
    recordOpen.value = true
}

function goDaily(date: string) {
    router.push(`/sleep/daily?date=${date}`)
}

function goTrend() {
    router.push('/sleep/trend')
}

let monthRequestId = 0
let selectedRequestId = 0

async function loadRecords() {
    try {
        const data: any = await sleepApi.records()
        allRecords.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function loadSelected(date: string) {
    const requestId = ++selectedRequestId
    try {
        const data: any = await sleepApi.daily(date)
        if (requestId !== selectedRequestId) return
        selectedRecord.value = data.record
        selectedTips.value = data.tips || []
    } catch (error: any) {
        if (requestId !== selectedRequestId) return
        toast.error(error.message)
    }
}

async function loadMonth() {
    const requestId = ++monthRequestId
    try {
        const data: any = await sleepApi.calendar(month.value)
        if (requestId !== monthRequestId) return
        days.value = data.days || []
        const latest = [...monthRecords.value].sort((a, b) => b.date.localeCompare(a.date))[0]
        const keep = monthRecords.value.find((item) => item.date === selectedDate.value)
        const target = keep || latest
        if (target) {
            selectedDate.value = target.date
            await loadSelected(target.date)
        } else {
            selectedDate.value = ''
            selectedRecord.value = null
            selectedTips.value = []
        }
    } catch (error: any) {
        if (requestId !== monthRequestId) return
        toast.error(error.message)
    }
}

async function reload() {
    await loadRecords()
    await loadMonth()
    if (recordDate.value && recordDate.value.slice(0, 7) === month.value) {
        selectedDate.value = recordDate.value
        await loadSelected(recordDate.value)
    }
}

onMounted(async () => {
    await loadRecords()
    await loadMonth()
})
</script>

<style scoped>
.head-actions {
    flex-wrap: wrap;
}

.month-switch {
    position: relative;
    z-index: 25;
    height: 36px;
    padding: 0 9px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 4px;
}

.month-arrow {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 26px;
    border-radius: 7px;
    color: var(--ink);
}

.month-arrow:hover {
    background: var(--fill);
}

.month-arrow[disabled] {
    cursor: not-allowed;
}

.month-label {
    position: relative;
    z-index: 22;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 5px;
    min-width: 104px;
    height: 26px;
    border-radius: 7px;
    font-size: 13px;
    font-weight: 600;
}

.month-label:hover {
    background: var(--fill);
}

.picker-mask {
    position: fixed;
    inset: 0;
    z-index: 20;
    background: transparent;
}

.month-picker {
    position: absolute;
    z-index: 21;
    top: 44px;
    left: 0;
    width: 236px;
    padding: 12px;
    border-radius: 14px;
    background: var(--card);
    border: 1px solid var(--line);
    box-shadow: var(--shadow-float);
}

.picker-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 2px 10px;
}

.picker-head strong {
    font-size: 13px;
    font-weight: 600;
}

.picker-arrow {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border-radius: 7px;
    color: var(--ink-2);
}

.picker-arrow:hover {
    background: var(--fill);
}

.picker-arrow[disabled] {
    opacity: 0.35;
    cursor: not-allowed;
}

.picker-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 6px;
}

.picker-cell {
    height: 30px;
    border-radius: 8px;
    color: var(--ink-2);
    font-size: 12px;
}

.picker-cell:hover {
    background: var(--fill);
}

.picker-cell.active {
    background: var(--brand);
    color: #fff;
    font-weight: 600;
}

.picker-cell[disabled] {
    opacity: 0.32;
    cursor: not-allowed;
}

.kpi-grid {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 14px;
    margin-bottom: 20px;
}

.kpi {
    padding: 15px 16px;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    gap: 7px;
    min-width: 0;
}

.kpi-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.kpi-head svg {
    color: var(--muted-2);
}

.kpi-value {
    font-size: 22px;
    font-weight: 600;
    line-height: 1.15;
    letter-spacing: -0.02em;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
}

.kpi-value em {
    font-style: normal;
    font-size: 12px;
    font-weight: 500;
    color: var(--muted);
    margin-left: 2px;
}

.kpi-foot {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 10px;
    color: var(--muted-2);
    min-height: 14px;
}

.kpi-delta {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    font-weight: 600;
}

.kpi-delta.up {
    color: var(--success-deep);
}

.kpi-delta.down {
    color: var(--warn-deep);
}

.kpi-bar {
    flex: 1;
    height: 4px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.kpi-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
    transition: width 0.3s ease;
}

.calendar-layout {
    display: grid;
    grid-template-columns: minmax(0, 1.62fr) minmax(330px, 1fr);
    gap: 20px;
    align-items: start;
}

.calendar-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.cal-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 16px;
}

.panel-title h3 {
    font-size: 15px;
    font-weight: 600;
    letter-spacing: -0.01em;
    line-height: 1.3;
}

.panel-title p {
    margin-top: 3px;
    font-size: 11px;
    color: var(--muted);
    line-height: 1.4;
}

.cal-chip {
    flex-shrink: 0;
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    margin-top: 2px;
}

.weekday-row {
    display: flex;
    gap: 6px;
    padding-bottom: 6px;
}

.weekday-row span {
    flex: 1;
    text-align: center;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.weekday-row span:nth-last-child(1),
.weekday-row span:nth-last-child(2) {
    color: var(--brand);
}

.week-row {
    display: flex;
    gap: 6px;
    padding-top: 6px;
}

.day-cell {
    flex: 1;
    min-width: 0;
    height: 92px;
    border-radius: 11px;
    padding: 8px 9px;
    display: flex;
    flex-direction: column;
    align-items: stretch;
    gap: 2px;
    text-align: left;
    border: 1px solid transparent;
    transition: transform 0.12s ease, box-shadow 0.12s ease;
}

.day-cell:hover {
    transform: translateY(-1px);
    box-shadow: 0 6px 16px rgba(17, 17, 26, 0.1);
}

.cell-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 14px;
}

.day-number {
    font-size: 11px;
    line-height: 1;
}

.today-dot {
    width: 5px;
    height: 5px;
    border-radius: 999px;
    background: var(--brand);
}

.day-score {
    font-size: 18px;
    font-weight: 600;
    line-height: 1.05;
    letter-spacing: -0.02em;
    font-variant-numeric: tabular-nums;
}

.day-duration {
    font-size: 9px;
    opacity: 0.82;
    line-height: 1.2;
}

.cell-stage {
    display: flex;
    gap: 2px;
    height: 3px;
    margin-top: auto;
    border-radius: 999px;
    overflow: hidden;
}

.cell-stage i {
    display: block;
    height: 100%;
}

.day-fill,
.day-today {
    margin-top: auto;
    font-size: 10px;
    display: flex;
    align-items: center;
    gap: 3px;
}

.day-cell.blank {
    background: var(--fill-2);
}

.day-cell.outside {
    background: transparent;
}

.day-cell.excellent {
    background: var(--deep);
}

.day-cell.good {
    background: var(--light);
}

.day-cell.normal {
    background: var(--rem);
}

.day-cell.poor {
    background: var(--warn-soft);
}

.day-cell.no-record {
    background: var(--fill);
}

.day-cell.today {
    box-shadow: inset 0 0 0 1.5px var(--brand);
}

.day-cell.selected {
    box-shadow: inset 0 0 0 2px var(--brand), 0 6px 16px rgba(94, 92, 230, 0.18);
    transform: translateY(-1px);
}

.cal-foot {
    margin-top: 16px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 14px;
    flex-wrap: wrap;
}

.legend-row {
    display: flex;
    flex-wrap: wrap;
    gap: 14px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
    white-space: nowrap;
}

.legend i {
    width: 12px;
    height: 12px;
    border-radius: 4px;
}

.block-excellent {
    background: var(--deep);
}

.block-good {
    background: var(--light);
}

.block-normal {
    background: var(--rem);
}

.block-poor {
    background: var(--warn-soft);
    border: 1px solid var(--warn);
}

.block-none {
    background: var(--fill);
    border: 1px solid var(--line);
}

.missing-row {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
}

.missing-label {
    font-size: 10px;
    color: var(--muted-2);
}

.missing-chip {
    height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    border: 1px dashed var(--muted-2);
    color: var(--muted);
    font-size: 10px;
}

.missing-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.complete-note {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--success-deep);
    font-size: 10px;
}

.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.selected-card,
.no-record-card,
.empty-card,
.overview-card {
    padding: 20px;
    border-radius: 18px;
}

.selected-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
}

.selected-head-main {
    min-width: 0;
}

.selected-date {
    font-size: 14px;
    font-weight: 600;
}

.level-tag {
    height: 20px;
    padding: 0 7px;
    border-radius: 999px;
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.lv-excellent {
    background: var(--brand-soft);
    color: var(--brand);
}

.lv-good {
    background: var(--brand-soft-2);
    color: var(--brand);
}

.lv-normal {
    background: var(--fill);
    color: var(--muted);
}

.lv-poor {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.selected-tip {
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.5;
}

.selected-metrics {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px 14px;
    padding-top: 16px;
}

.selected-metrics div {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.selected-metrics span {
    color: var(--muted);
    font-size: 11px;
}

.selected-metrics strong {
    font-size: 15px;
    font-weight: 600;
    white-space: nowrap;
}

.selected-metrics strong.small-strong {
    font-size: 13px;
}

.stage-wrap {
    padding-top: 16px;
}

.selected-note {
    margin-top: 10px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.5;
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
    display: flex;
    flex-direction: column;
    gap: 4px;
    border: 1px solid var(--line);
    box-shadow: none;
}

.no-record-card strong {
    font-size: 13px;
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
    color: var(--bg);
    font-size: 12px;
    font-weight: 600;
}

.empty-card {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 148px;
    border-style: dashed;
    color: var(--muted);
}

.empty-card strong {
    font-size: 13px;
    color: var(--ink-2);
}

.empty-card p {
    font-size: 11px;
    text-align: center;
}

.side-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
}

.side-head h3 {
    font-size: 13px;
    font-weight: 600;
}

.side-head span {
    font-size: 10px;
    color: var(--muted-2);
}

.overview-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px 14px;
    padding-top: 14px;
}

.overview-grid div {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.overview-grid span {
    color: var(--muted);
    font-size: 10px;
}

.overview-grid strong {
    font-size: 16px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
}

.dist-wrap {
    margin-top: 16px;
    padding-top: 14px;
    border-top: 1px dashed var(--line);
}

.dist-bar {
    display: flex;
    gap: 3px;
    height: 8px;
    border-radius: 999px;
    overflow: hidden;
    background: var(--fill);
}

.dist-bar i {
    display: block;
    height: 100%;
}

.dist-items {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 12px;
    padding-top: 10px;
}

.dist-items span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--muted);
    font-size: 10px;
}

.dist-items i {
    width: 7px;
    height: 7px;
    border-radius: 2px;
}

.insight-box {
    padding: 20px;
    border-radius: 18px;
    background: var(--dark);
    color: #fff;
}

.insight-head {
    display: flex;
    align-items: center;
    gap: 6px;
    color: #a5a3f5;
    font-size: 11px;
    font-weight: 600;
}

.insight-box h4 {
    margin-top: 8px;
    font-size: 13px;
    font-weight: 600;
    line-height: 1.45;
}

.insight-box p {
    margin-top: 4px;
    color: rgba(255, 255, 255, 0.62);
    font-size: 11px;
    line-height: 1.6;
}

.insight-list {
    margin-top: 10px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.insight-list li {
    display: flex;
    align-items: flex-start;
    gap: 6px;
    color: rgba(255, 255, 255, 0.62);
    font-size: 10px;
    line-height: 1.5;
}

.insight-list li i {
    width: 4px;
    height: 4px;
    border-radius: 999px;
    background: #7b79f2;
    margin-top: 5px;
    flex-shrink: 0;
}

.insight-link {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 4px;
    color: #fff;
    font-size: 11px;
}

.grid-row {
    display: grid;
    gap: 20px;
    margin-top: 20px;
    align-items: stretch;
}

.cols-2 {
    grid-template-columns: repeat(2, minmax(0, 1fr));
}

.panel {
    display: flex;
    flex-direction: column;
    padding: 18px 20px;
    border-radius: 18px;
    min-width: 0;
}

.panel-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 16px;
    min-height: 34px;
}

.panel-sub {
    flex-shrink: 0;
    font-size: 10px;
    color: var(--muted-2);
    white-space: nowrap;
    padding-top: 3px;
}

.panel-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-top: auto;
    padding-top: 12px;
    border-top: 1px dashed var(--line);
    font-size: 10px;
    color: var(--muted);
}

.panel-foot strong {
    color: var(--ink-2);
    font-size: 11px;
}

.foot-good {
    color: var(--success-deep);
    font-weight: 600;
}

.foot-warn {
    color: var(--warn-deep);
    font-weight: 600;
}

.weekday-chart {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 8px;
    min-height: 148px;
}

.wd-col {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 5px;
    min-width: 0;
}

.wd-score {
    font-size: 10px;
    color: var(--muted);
    font-variant-numeric: tabular-nums;
}

.wd-track {
    width: 100%;
    max-width: 34px;
    height: 82px;
    border-radius: 8px;
    background: var(--fill);
    display: flex;
    align-items: flex-end;
    overflow: hidden;
}

.wd-track span {
    display: block;
    width: 100%;
    border-radius: 7px;
    background: linear-gradient(180deg, var(--light), var(--deep));
    transition: height 0.3s ease;
}

.wd-track span.empty {
    background: var(--muted-2);
    opacity: 0.35;
}

.wd-label {
    font-size: 10px;
    color: var(--ink-2);
    white-space: nowrap;
}

.wd-hours {
    font-size: 9px;
    color: var(--muted-2);
    white-space: nowrap;
}

.stage-list {
    display: flex;
    flex-direction: column;
    gap: 9px;
    padding-top: 16px;
}

.stage-item {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 11px;
}

.stage-dot {
    width: 9px;
    height: 9px;
    border-radius: 3px;
    flex-shrink: 0;
}

.stage-name {
    width: 34px;
    color: var(--ink-2);
}

.stage-item strong {
    font-size: 12px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
}

.stage-min {
    margin-left: auto;
    color: var(--muted);
    font-size: 10px;
    font-variant-numeric: tabular-nums;
}

.bucket-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.bucket-row {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 11px;
}

.bucket-label {
    width: 84px;
    flex-shrink: 0;
    color: var(--ink-2);
    white-space: nowrap;
}

.bucket-track {
    flex: 1;
    height: 8px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.bucket-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, var(--brand), var(--light));
    transition: width 0.3s ease;
}

.bucket-count {
    width: 42px;
    text-align: right;
    color: var(--muted);
    font-size: 10px;
}

.bucket-percent {
    width: 34px;
    text-align: right;
    color: var(--ink-2);
    font-size: 10px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
}

.badge-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
}

.badge {
    display: flex;
    align-items: flex-start;
    gap: 9px;
    padding: 10px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
    opacity: 0.62;
}

.badge.unlocked {
    opacity: 1;
    border-color: var(--brand-soft);
    background: var(--brand-soft-2);
}

.badge-icon {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: var(--card);
    color: var(--muted-2);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.badge.unlocked .badge-icon {
    background: var(--brand);
    color: #fff;
}

.badge-info {
    min-width: 0;
    flex: 1;
}

.badge-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
}

.badge-top strong {
    font-size: 11px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.badge-top span {
    font-size: 9px;
    color: var(--muted-2);
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
}

.badge-info p {
    margin-top: 2px;
    color: var(--muted);
    font-size: 9px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.badge-bar {
    margin-top: 6px;
    height: 3px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.badge-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--muted-2);
}

.badge.unlocked .badge-bar span {
    background: var(--brand);
}

.heatmap-card {
    margin-top: 20px;
}

.year-switch {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 3px;
    border-radius: 9px;
    background: var(--fill);
}

.year-switch strong {
    min-width: 38px;
    text-align: center;
    font-size: 12px;
    font-weight: 600;
}

.heat-wrap {
    display: flex;
    gap: 8px;
    padding: 4px 0 2px;
    overflow-x: auto;
}

.heat-weekdays {
    display: flex;
    flex-direction: column;
    gap: 3px;
    padding-top: 16px;
    flex-shrink: 0;
}

.heat-weekdays span {
    height: 11px;
    line-height: 11px;
    font-size: 9px;
    color: var(--muted-2);
}

.heat-main {
    flex: 1;
    min-width: 620px;
}

.heat-months {
    display: grid;
    height: 14px;
    gap: 3px;
}

.heat-month {
    font-size: 9px;
    color: var(--muted);
    white-space: nowrap;
}

.heat-grid {
    display: grid;
    grid-auto-flow: column;
    grid-template-rows: repeat(7, 11px);
    gap: 3px;
}

.heat-cell {
    border-radius: 2.5px;
    background: var(--fill);
    cursor: pointer;
    transition: transform 0.1s ease, box-shadow 0.1s ease;
}

.heat-cell:hover {
    transform: scale(1.25);
    box-shadow: 0 0 0 1px var(--brand);
}

.heat-cell.none {
    background: var(--fill);
}

.heat-cell.lv0 {
    background: var(--warn-soft);
}

.heat-cell.lv1 {
    background: var(--rem);
}

.heat-cell.lv2 {
    background: var(--light);
}

.heat-cell.lv3 {
    background: var(--deep);
}

.heat-cell.out {
    background: transparent;
    cursor: default;
    pointer-events: none;
}

.heat-foot {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-top: 14px;
    padding-top: 12px;
    border-top: 1px dashed var(--line);
    color: var(--muted);
    font-size: 10px;
    flex-wrap: wrap;
}

.heat-legend {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 4px;
    color: var(--muted-2);
}

.hg {
    width: 10px;
    height: 10px;
    border-radius: 2px;
}

.heat-legend .lv0 {
    background: var(--warn-soft);
}

.heat-legend .lv1 {
    background: var(--rem);
}

.heat-legend .lv2 {
    background: var(--light);
}

.heat-legend .lv3 {
    background: var(--deep);
}

.records-card {
    margin-top: 20px;
}

.record-table {
    display: flex;
    flex-direction: column;
}

.record-row {
    display: grid;
    grid-template-columns: 108px 44px 74px 116px minmax(0, 1fr) 116px 44px;
    align-items: center;
    gap: 12px;
    padding: 10px 6px;
    border-radius: 10px;
    cursor: pointer;
    transition: background 0.12s ease;
}

.record-row + .record-row {
    border-top: 1px solid var(--line-2);
}

.record-row:hover {
    background: var(--fill-2);
}

.rec-date {
    font-size: 11px;
    color: var(--ink-2);
    white-space: nowrap;
}

.rec-score {
    height: 22px;
    min-width: 34px;
    padding: 0 6px;
    border-radius: 6px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 11px;
    font-weight: 600;
}

.rec-duration {
    font-size: 11px;
    color: var(--ink);
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
}

.rec-time {
    font-size: 11px;
    color: var(--muted);
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
}

.rec-meta {
    font-size: 10px;
    color: var(--muted-2);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.rec-stage {
    width: 100%;
}

.rec-link {
    justify-content: flex-end;
    font-size: 11px;
    white-space: nowrap;
}

@media (max-width: 1320px) {
    .kpi-grid {
        grid-template-columns: repeat(3, minmax(0, 1fr));
    }
}

@media (max-width: 1100px) {
    .calendar-layout {
        grid-template-columns: minmax(0, 1fr);
    }

    .cols-2 {
        grid-template-columns: minmax(0, 1fr);
    }

    .record-row {
        grid-template-columns: 96px 40px 66px 108px minmax(0, 1fr) 84px;
    }

    .rec-meta {
        display: none;
    }

    .rec-link {
        display: none;
    }
}

@media (max-width: 820px) {
    .kpi-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .calendar-card {
        padding: 16px;
    }

    .day-cell {
        height: 70px;
        padding: 6px;
    }

    .day-score {
        font-size: 15px;
    }

    .badge-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .heat-main {
        min-width: 560px;
    }
}
</style>

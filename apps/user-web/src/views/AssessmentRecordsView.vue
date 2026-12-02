<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">历史测评记录</h1>
                <p class="page-sub">共 {{ records.length }} 条记录 · 按时间倒序排列</p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="router.push('/assessments')">
                    <AppIcon name="clipboard" :size="15" />测评列表
                </button>
                <button class="btn btn-primary" @click="router.push('/assessments')">
                    <AppIcon name="plus" :size="15" />去做测评
                </button>
            </div>
        </div>

        <div v-if="loading" class="records-page">
            <div class="card trend-card">
                <div class="skeleton" style="height: 32px; width: 220px" />
                <div class="skeleton" style="height: 200px; margin-top: 24px" />
            </div>
            <div class="card table-card">
                <div v-for="index in 4" :key="index" class="skeleton" style="height: 48px; margin-top: 12px" />
            </div>
        </div>

        <section v-else-if="records.length === 0" class="card empty-card">
            <span class="empty-icon"><AppIcon name="chart" :size="30" /></span>
            <h3>还没有测评记录</h3>
            <p>完成一次睡眠测评后，这里会记录你的分数变化与等级</p>
            <button class="btn btn-primary" @click="router.push('/assessments')">去做第一次测评</button>
        </section>

        <div v-else class="records-page">
            <div class="filter-row">
                <div class="filter-group">
                    <button
                        v-for="filter in filters"
                        :key="filter"
                        class="filter-chip"
                        :class="{ active: activeFilter === filter }"
                        @click="activeFilter = filter"
                    >
                        {{ filter === '全部' ? '全部量表' : filter }}
                    </button>
                </div>
                <span class="filter-note">按时间倒序 · 点击任意记录查看详情</span>
            </div>

            <section class="card trend-card">
                <div class="section-head">
                    <div>
                        <span class="panel-title">{{ activeFilter === '全部' ? '得分趋势' : `${activeFilter} 得分趋势` }}</span>
                        <div class="trend-sub">
                            <span v-if="latest">最近一次 {{ latest.score }} 分 · {{ latest.level }}</span>
                            <span v-if="latest" class="trend-delta" :class="{ good: trendGood, bad: !trendGood && trendDelta !== 0 }">
                                <AppIcon :name="trendDelta <= 0 ? 'arrowDown' : 'arrowUp'" :size="11" />
                                {{ trendText }}
                            </span>
                        </div>
                    </div>
                    <div class="legend">
                        <span class="legend-item"><i class="legend-line" />得分</span>
                        <span class="legend-item"><i class="legend-dot" />测评节点</span>
                    </div>
                </div>

                <div v-if="chart" class="trend-chart">
                    <svg class="trend-svg" viewBox="0 0 1000 240" role="img" aria-label="历史测评得分趋势">
                        <defs>
                            <linearGradient id="trendFill" x1="0" y1="0" x2="0" y2="1">
                                <stop offset="0%" stop-color="#5E5CE6" stop-opacity="0.18" />
                                <stop offset="100%" stop-color="#5E5CE6" stop-opacity="0" />
                            </linearGradient>
                        </defs>
                        <g v-for="tick in chart.ticks" :key="tick.y">
                            <line x1="60" :y1="tick.y" x2="960" :y2="tick.y" stroke="#F2F2F7" stroke-width="1" />
                            <text x="40" :y="tick.y + 4" text-anchor="end" font-size="10" fill="#C7C7CC">{{ tick.label }}</text>
                        </g>
                        <polygon :points="chart.area" fill="url(#trendFill)" />
                        <polyline :points="chart.points" fill="none" stroke="#5E5CE6" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round" />
                        <g v-for="(dot, index) in chart.dots" :key="index">
                            <circle :cx="dot.x" :cy="dot.y" r="4.5" fill="#fff" stroke="#5E5CE6" stroke-width="2" />
                        </g>
                        <text
                            v-for="label in chart.labels"
                            :key="`label-${label.x}`"
                            :x="label.x"
                            y="224"
                            text-anchor="middle"
                            font-size="10"
                            :fill="label.last ? '#5E5CE6' : '#C7C7CC'"
                        >{{ label.text }}</text>
                    </svg>
                </div>
            </section>

            <section class="card table-card">
                <div class="table-head">
                    <span class="col-time">测评时间</span>
                    <span class="col-title">量表</span>
                    <span class="col-score">得分</span>
                    <span class="col-level">等级</span>
                    <span class="col-action">操作</span>
                </div>
                <button
                    v-for="record in filteredRecords"
                    :key="`${record.recordId}-${record.createdAt}`"
                    class="table-row"
                    @click="openRecord(record)"
                >
                    <span class="col-time">{{ formatDateTime(record.createdAt) }}</span>
                    <span class="col-title">
                        <span class="record-cover" :style="{ background: record.coverColor }">
                            <AppIcon name="clipboard" :size="14" />
                        </span>
                        <span class="record-name">{{ record.title }}</span>
                    </span>
                    <span class="col-score">
                        <strong>{{ record.score }}</strong>
                        <em>分</em>
                    </span>
                    <span class="col-level">
                        <span class="tag" :class="levelClass(record.level)">{{ record.level }}</span>
                    </span>
                    <span class="col-action">
                        <span class="link">查看结果<AppIcon name="right" :size="12" /></span>
                    </span>
                </button>
                <div v-if="filteredRecords.length === 0" class="empty">该量表暂无测评记录</div>
            </section>

            <section class="card footer-card">
                <div class="footer-tip">
                    <AppIcon name="help" :size="16" />
                    <span>持续记录可以看到分数变化趋势，建议每 2~4 周复测一次；分数持续偏高时，可预约助眠师进一步评估。</span>
                </div>
                <button class="btn btn-ghost" @click="router.push('/therapists')">
                    <AppIcon name="user" :size="14" />预约助眠师
                </button>
            </section>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { assessmentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const loading = ref(true)
const records = ref<any[]>([])
const activeFilter = ref('全部')

const sortedRecords = computed(() =>
    [...records.value].sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))
)

const filters = computed(() => {
    const names = new Set<string>()
    records.value.forEach((record: any) => {
        const name = record.shortName || record.title
        if (name) names.add(name)
    })
    return ['全部', ...Array.from(names)]
})

const filteredRecords = computed(() => {
    if (activeFilter.value === '全部') return sortedRecords.value
    return sortedRecords.value.filter((record: any) => (record.shortName || record.title) === activeFilter.value)
})

const latest = computed(() => filteredRecords.value[0] || null)

const trendDelta = computed(() => {
    if (filteredRecords.value.length < 2) return 0
    const first = Number(filteredRecords.value[filteredRecords.value.length - 1].score) || 0
    const last = Number(filteredRecords.value[0].score) || 0
    return last - first
})

const trendGood = computed(() => trendDelta.value <= 0)

const trendText = computed(() => {
    if (filteredRecords.value.length < 2) return '再测一次即可查看变化'
    if (trendDelta.value === 0) return '与首次持平'
    return `较首次${trendDelta.value > 0 ? '上升' : '下降'} ${Math.abs(trendDelta.value)} 分`
})

const chart = computed(() => {
    const list = [...filteredRecords.value].reverse()
    if (list.length === 0) return null
    const scores = list.map((item: any) => Number(item.score) || 0)
    const top = Math.max(...scores)
    const bottom = Math.min(...scores)
    const pad = Math.max(1, (top - bottom) * 0.2)
    const hi = top + pad
    const lo = Math.max(0, bottom - pad)
    const span = Math.max(1, hi - lo)
    const xOf = (index: number) => (list.length === 1 ? 510 : 70 + (index * 880) / (list.length - 1))
    const yOf = (value: number) => 190 - ((value - lo) / span) * 150
    const dots = list.map((item: any, index: number) => ({
        x: xOf(index),
        y: yOf(Number(item.score) || 0),
        score: Number(item.score) || 0,
        text: formatMonthDay(item.createdAt),
        last: index === list.length - 1
    }))
    const points = dots.map((dot) => `${dot.x},${dot.y}`).join(' ')
    const ticks = [0, 0.5, 1].map((ratio) => ({
        y: 190 - 150 * ratio,
        label: String(Math.round(hi - span * ratio))
    }))
    const step = Math.max(1, Math.ceil(dots.length / 8))
    const labels = dots
        .filter((dot, index) => dot.last || index % step === 0)
        .map((dot) => ({ x: dot.x, text: dot.text, last: dot.last }))
    return {
        dots,
        points,
        area: `${dots[0].x},190 ${points} ${dots[dots.length - 1].x},190`,
        ticks,
        labels
    }
})

function formatMonthDay(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return String(value).slice(5, 10)
    return `${date.getMonth() + 1}/${date.getDate()}`
}

function formatDateTime(value: string) {
    if (!value) return '—'
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ').slice(0, 16)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function levelClass(level: string) {
    if (!level) return 'tag-gray'
    if (level.includes('良好') || level.includes('正常') || level.includes('无')) return 'tag-success'
    if (level.includes('重度') || level.includes('严重')) return 'tag-danger'
    if (level.includes('中度') || level.includes('偏')) return 'tag-warn'
    return ''
}

function openRecord(record: any) {
    if (!record?.recordId) {
        toast('这条记录暂时无法查看')
        return
    }
    router.push(`/assessments/result/${record.recordId}`)
}

async function load() {
    loading.value = true
    try {
        const data: any = await assessmentApi.records()
        records.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.records-page {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.filter-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.filter-group {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
}

.filter-chip {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.filter-chip.active {
    background: var(--ink);
    border-color: var(--ink);
    color: #fff;
    font-weight: 600;
}

.filter-note {
    color: var(--muted-2);
    font-size: 11px;
    white-space: nowrap;
}

.trend-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.panel-title {
    font-size: 15px;
    font-weight: 600;
}

.trend-sub {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
}

.trend-delta {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    height: 24px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    font-weight: 600;
}

.trend-delta.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.trend-delta.bad {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.legend {
    display: flex;
    align-items: center;
    gap: 16px;
}

.legend-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.legend-line {
    width: 16px;
    height: 2px;
    border-radius: 999px;
    background: var(--brand);
    display: inline-block;
}

.legend-dot {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    background: var(--card);
    border: 2px solid var(--brand);
    display: inline-block;
}

.trend-chart {
    margin-top: 16px;
}

.trend-svg {
    display: block;
    width: 100%;
    height: auto;
}

.table-card {
    padding: 8px 20px;
    border-radius: 18px;
}

.table-head,
.table-row {
    display: flex;
    align-items: center;
    padding: 0 12px;
    gap: 12px;
}

.table-head {
    height: 36px;
    margin-top: 8px;
    border-radius: 8px;
    background: var(--fill-2);
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.table-row {
    width: 100%;
    height: 62px;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
    font-size: 12px;
}

.table-row:last-of-type {
    border-bottom: none;
}

.table-row:hover {
    background: var(--fill-2);
}

.col-time {
    width: 170px;
    color: var(--ink-2);
    flex-shrink: 0;
}

.col-title {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.record-cover {
    width: 34px;
    height: 34px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.record-name {
    color: var(--ink);
    font-size: 13px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.col-score {
    width: 110px;
    display: flex;
    align-items: baseline;
    gap: 4px;
    flex-shrink: 0;
}

.col-score strong {
    font-size: 15px;
    font-weight: 600;
}

.col-score em {
    color: var(--muted-2);
    font-size: 10px;
    font-style: normal;
}

.col-level {
    width: 150px;
    flex-shrink: 0;
}

.col-action {
    width: 100px;
    display: flex;
    justify-content: flex-end;
    flex-shrink: 0;
}

.footer-card {
    padding: 16px 24px;
    border-radius: 18px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
}

.footer-tip {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.footer-tip .app-icon {
    margin-top: 1px;
}

.tag-success {
    background: var(--success-soft);
    color: var(--success-deep);
}

.tag-warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.tag-danger {
    background: var(--danger-soft);
    color: var(--danger);
}

.tag-gray {
    background: var(--fill);
    color: var(--muted);
}

.empty-card {
    padding: 72px 32px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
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

.empty-card h3 {
    font-size: 17px;
    font-weight: 600;
}

.empty-card p {
    color: var(--muted);
    font-size: 12px;
}

.empty-card .btn {
    margin-top: 8px;
}

@media (max-width: 1100px) {
    .col-time {
        width: 140px;
    }

    .col-level {
        width: 120px;
    }
}
</style>

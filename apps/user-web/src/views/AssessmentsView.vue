<template>
    <div class="page assessment-page">
        <!-- 概览头部 -->
        <section class="hero">
            <span class="hero-stars" aria-hidden="true" />
            <span class="hero-glow glow-a" aria-hidden="true" />
            <span class="hero-glow glow-b" aria-hidden="true" />
            <div class="hero-inner">
                <div class="hero-main">
                    <div class="hero-eyebrow">
                        <span class="hero-pill"><i />睡眠测评中心</span>
                        <span class="hero-line" />
                        <span>国际通用自评量表</span>
                    </div>
                    <h1 class="hero-title">了解睡眠，<span class="hero-accent">从一次科学测评开始。</span></h1>
                    <p class="hero-sub">标准化自评量表，约 3 分钟完成，即时获得分数、维度分析与改善建议。</p>
                    <div class="hero-actions">
                        <button class="hero-cta" :disabled="!heroTarget" @click="startRecommended">
                            <span class="hero-cta-icon"><AppIcon name="play" :size="12" /></span>
                            {{ heroCtaText }}
                        </button>
                        <button class="hero-ghost" @click="router.push('/assessments/records')">
                            <AppIcon name="list" :size="14" />历史测评记录
                        </button>
                    </div>
                    <div class="hero-metrics">
                        <div class="hero-metric">
                            <span class="hm-label">可用量表</span>
                            <strong class="hm-value">{{ metrics.total }}<em>项</em></strong>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">已完成</span>
                            <strong class="hm-value">{{ metrics.done }}<em>项</em></strong>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">累计测评</span>
                            <strong class="hm-value">{{ metrics.recordCount }}<em>次</em></strong>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">最近得分</span>
                            <strong class="hm-value">{{ metrics.latestScore }}<em>{{ metrics.latestScore === '—' ? '' : '分' }}</em></strong>
                        </div>
                    </div>
                </div>
                <div class="hero-side">
                    <div class="hero-ring" :style="{ background: ringStyle }">
                        <div class="hero-ring-inner">
                            <strong>{{ metrics.done }}<span> / {{ metrics.total }}</span></strong>
                            <em>量表完成度</em>
                        </div>
                    </div>
                    <div class="hero-ring-caption">
                        <span>{{ metrics.percent }}% 已完成</span>
                        <i>建议每 2~4 周复测一次</i>
                    </div>
                </div>
            </div>
        </section>

        <!-- 量表库工具栏 -->
        <section class="library-head">
            <div class="library-title">
                <div class="row gap-10">
                    <h2>量表库</h2>
                    <span class="count-pill">{{ filteredAssessments.length }} / {{ assessments.length }}</span>
                </div>
                <p>选择合适的量表，从不同维度了解你的睡眠状态</p>
            </div>
            <div class="toolbar">
                <div class="seg">
                    <button
                        v-for="tab in tabs"
                        :key="tab.key"
                        :class="{ active: activeTab === tab.key }"
                        @click="activeTab = tab.key"
                    >
                        {{ tab.label }}<em>{{ tab.count }}</em>
                    </button>
                </div>
                <label class="search">
                    <AppIcon name="search" :size="14" class="muted" />
                    <input v-model="keyword" type="text" placeholder="搜索量表名称或关键词" />
                    <button v-if="keyword" class="search-clear" @click="keyword = ''">
                        <AppIcon name="close" :size="11" />
                    </button>
                </label>
                <select v-model="sortMode" class="sort-select">
                    <option v-for="option in sortOptions" :key="option.value" :value="option.value">{{ option.label }}</option>
                </select>
            </div>
        </section>

        <!-- 量表卡片 -->
        <div v-if="loading" class="library-grid">
            <div v-for="index in 3" :key="index" class="card va-card">
                <div class="skeleton" style="height: 88px; border-radius: 0" />
                <div class="va-body">
                    <div class="skeleton" style="height: 18px; width: 62%" />
                    <div class="skeleton" style="height: 12px; width: 92%; margin-top: 12px" />
                    <div class="skeleton" style="height: 12px; width: 70%; margin-top: 8px" />
                    <div class="skeleton" style="height: 54px; margin-top: 16px" />
                    <div class="skeleton" style="height: 36px; margin-top: 16px" />
                </div>
            </div>
        </div>

        <div v-else-if="filteredAssessments.length" class="library-grid">
            <article v-for="item in filteredAssessments" :key="item.id" class="card va-card">
                <div class="va-cover" :style="{ background: item.coverColor }">
                    <div class="va-cover-left">
                        <span class="va-cover-icon"><AppIcon name="clipboard" :size="19" /></span>
                        <div class="va-cover-text">
                            <strong>{{ item.shortName }}</strong>
                            <span>{{ item.questionCount }} 题 · {{ item.durationMinutes }} 分钟</span>
                        </div>
                    </div>
                    <span class="va-cover-tag" :class="{ done: item.finished }">{{ item.finished ? '已完成' : '未完成' }}</span>
                </div>
                <div class="va-body">
                    <h3 class="va-title">{{ item.title }}</h3>
                    <p class="va-desc">{{ item.description }}</p>
                    <div class="va-meta">
                        <span><AppIcon name="list" :size="13" />{{ item.questionCount }} 题</span>
                        <span><AppIcon name="clock" :size="13" />约 {{ item.durationMinutes }} 分钟</span>
                        <span><AppIcon name="users" :size="13" />{{ formatParticipants(item.participants) }} 人参与</span>
                    </div>

                    <div v-if="item.finished" class="va-score">
                        <div class="score-main">
                            <span class="score-label">上次得分</span>
                            <strong>{{ item.lastScore ?? '—' }}<em>分</em></strong>
                        </div>
                        <span class="tag" :class="levelClass(item.lastLevel)">{{ item.lastLevel || '已测评' }}</span>
                        <span v-if="item.delta" class="delta" :class="item.delta.good ? 'good' : 'up'">
                            <AppIcon :name="item.delta.value <= 0 ? 'arrowDown' : 'arrowUp'" :size="11" />
                            {{ item.delta.text }}
                        </span>
                    </div>
                    <div v-else class="va-score empty">
                        <AppIcon name="sparkle" :size="14" class="brand-text" />
                        <span>完成测评后即可查看得分、维度分析与建议</span>
                    </div>

                    <div v-if="item.finished" class="va-retest">
                        <AppIcon name="clock" :size="12" />
                        <span>上次测评 {{ item.retestText }}</span>
                        <span v-if="item.retestDue" class="retest-pill">建议复测</span>
                    </div>

                    <div class="va-foot">
                        <button class="btn btn-primary va-btn" @click="startAnswer(item)">
                            <AppIcon name="play" :size="12" />{{ item.finished ? '重新测评' : '开始测评' }}
                        </button>
                        <button v-if="item.finished" class="btn btn-ghost va-btn" @click="viewResult(item)">查看结果</button>
                        <span v-else class="va-tip">约 {{ item.durationMinutes }} 分钟</span>
                    </div>
                </div>
            </article>
        </div>

        <section v-else class="card empty-card">
            <span class="empty-icon"><AppIcon name="clipboard" :size="28" /></span>
            <h3>{{ assessments.length ? '没有匹配的测评量表' : '当前暂无可参与的测评' }}</h3>
            <p>{{ assessments.length ? '换个关键词或筛选条件试试' : '我们正在准备新的量表，预计近期上线' }}</p>
            <button v-if="assessments.length" class="btn btn-ghost" @click="resetFilter">重置筛选条件</button>
        </section>

        <!-- 趋势与最近结果 -->
        <div class="lower-grid">
            <section class="card panel trend-card">
                <div class="panel-head">
                    <div>
                        <span class="panel-title">{{ trendFocus ? `${trendFocus.shortName} 得分变化` : '测评趋势' }}</span>
                        <div class="panel-sub">
                            <template v-if="trendRecordsAsc.length">
                                <span>最近 {{ trendRecordsAsc.length }} 次测评</span>
                                <span v-if="trendDelta" class="trend-delta" :class="trendDelta.good ? 'good' : 'up'">
                                    <AppIcon :name="trendDelta.value <= 0 ? 'arrowDown' : 'arrowUp'" :size="11" />
                                    {{ trendDelta.text }}
                                </span>
                            </template>
                            <span v-else>完成两次以上同一量表的测评，即可查看分数走势</span>
                        </div>
                    </div>
                    <div class="legend">
                        <span class="legend-item"><i class="legend-line" />得分</span>
                        <span class="legend-item"><i class="legend-dot" />测评节点</span>
                    </div>
                </div>

                <div v-if="trendChart" class="trend-chart">
                    <svg class="trend-svg" viewBox="0 0 1000 210" role="img" aria-label="测评得分趋势">
                        <defs>
                            <linearGradient id="assessmentTrendFill" x1="0" y1="0" x2="0" y2="1">
                                <stop offset="0%" stop-color="#5E5CE6" stop-opacity="0.2" />
                                <stop offset="100%" stop-color="#5E5CE6" stop-opacity="0" />
                            </linearGradient>
                        </defs>
                        <g v-for="tick in trendChart.ticks" :key="tick.y">
                            <line class="grid-line" x1="60" :y1="tick.y" x2="960" :y2="tick.y" />
                            <text class="grid-label" x="40" :y="tick.y + 4" text-anchor="end">{{ tick.label }}</text>
                        </g>
                        <polygon :points="trendChart.area" fill="url(#assessmentTrendFill)" />
                        <polyline class="trend-line" :points="trendChart.points" />
                        <g v-for="(dot, index) in trendChart.dots" :key="index">
                            <circle class="trend-dot" :cx="dot.x" :cy="dot.y" r="4.5" />
                            <circle class="trend-dot-core" :cx="dot.x" :cy="dot.y" r="1.8" />
                        </g>
                        <text
                            v-for="label in trendChart.labels"
                            :key="`label-${label.x}`"
                            class="grid-label axis-label"
                            :class="{ last: label.last }"
                            :x="label.x"
                            y="202"
                            text-anchor="middle"
                        >{{ label.text }}</text>
                    </svg>
                    <div class="trend-stats">
                        <div class="trend-stat">
                            <span>最近一次</span>
                            <strong>{{ trendRecordsAsc[trendRecordsAsc.length - 1]?.score }} 分</strong>
                        </div>
                        <div class="trend-stat">
                            <span>平均分</span>
                            <strong>{{ trendAverage }} 分</strong>
                        </div>
                        <div class="trend-stat">
                            <span>测评次数</span>
                            <strong>{{ trendRecordsAsc.length }} 次</strong>
                        </div>
                    </div>
                </div>
                <div v-else class="panel-empty">
                    <AppIcon name="chart" :size="26" class="muted-2" />
                    <p>还没有足够的测评数据</p>
                    <button class="link" @click="heroTarget && startRecommended()">立即去测一次<AppIcon name="right" :size="12" /></button>
                </div>
            </section>

            <section class="card panel latest-card">
                <div class="panel-head">
                    <span class="panel-title">最近一次结果</span>
                    <span v-if="latestRecord" class="panel-date">{{ formatDate(latestRecord.createdAt) }}</span>
                </div>
                <template v-if="latestRecord">
                    <div class="latest-body">
                        <div class="latest-score">
                            <strong>{{ latestRecord.score }}</strong>
                            <span>总分</span>
                        </div>
                        <div class="latest-info">
                            <div class="row gap-8">
                                <span class="tag" :class="levelClass(latestRecord.level)">{{ latestRecord.level }}</span>
                                <span v-if="latestDelta" class="delta" :class="latestDelta.good ? 'good' : 'up'">{{ latestDelta.text }}</span>
                            </div>
                            <p>{{ latestRecord.title }}</p>
                            <span class="latest-time">{{ formatDateTime(latestRecord.createdAt) }}</span>
                        </div>
                    </div>
                    <button class="btn btn-ghost btn-block latest-btn" @click="openLatest">查看完整结果</button>
                    <button class="link latest-more" @click="router.push('/assessments/records')">
                        查看全部历史记录<AppIcon name="right" :size="12" />
                    </button>
                </template>
                <div v-else class="panel-empty">
                    <AppIcon name="chart" :size="26" class="muted-2" />
                    <p>完成一次测评后，这里会展示你的最近结果</p>
                </div>
            </section>
        </div>

        <!-- 测评流程与分数解读 -->
        <div class="guide-grid">
            <section class="card panel">
                <div class="panel-head">
                    <div>
                        <span class="panel-title">三步完成一次测评</span>
                        <div class="panel-sub">按最近 2~4 周的真实感受作答即可，无需过度斟酌</div>
                    </div>
                </div>
                <div class="steps">
                    <div class="step">
                        <span class="step-no">01</span>
                        <h4>选择量表</h4>
                        <p>根据关心的方向选择失眠程度、睡眠习惯或节律倾向量表。</p>
                    </div>
                    <div class="step">
                        <span class="step-no">02</span>
                        <h4>如实作答</h4>
                        <p>回顾最近两周的状态，选择最贴近的一项，约 3 分钟完成。</p>
                    </div>
                    <div class="step">
                        <span class="step-no">03</span>
                        <h4>获取报告</h4>
                        <p>立即生成总分、等级、维度分析与改善建议，可随时回看。</p>
                    </div>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <span class="panel-title">分数怎么读</span>
                    <span class="panel-note">以 ISI 为例</span>
                </div>
                <div class="levels">
                    <div v-for="level in levels" :key="level.range" class="level-row">
                        <i class="level-band" :class="level.tone" />
                        <span class="level-range">{{ level.range }}</span>
                        <span class="level-name">{{ level.name }}</span>
                        <span class="level-desc">{{ level.desc }}</span>
                    </div>
                </div>
                <p class="level-note">其他量表按得分比例换算等级，具体以测评结果页说明为准。</p>
            </section>
        </div>

        <!-- 常见问题与须知 -->
        <div class="extras-grid">
            <section class="card faq-card">
                <div class="panel-head">
                    <span class="panel-title">常见问题</span>
                    <span class="panel-note">关于测评</span>
                </div>
                <div class="faq-list">
                    <div v-for="(item, index) in faqs" :key="item.q" class="faq-item" :class="{ open: openFaq === index }">
                        <button class="faq-q" @click="toggleFaq(index)">
                            <span>{{ item.q }}</span>
                            <AppIcon name="down" :size="15" class="chev" />
                        </button>
                        <p v-if="openFaq === index" class="faq-a">{{ item.a }}</p>
                    </div>
                </div>
            </section>

            <div class="extras-side">
                <section class="card notice-card">
                    <span class="panel-title">测评须知</span>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>依据最近 2~4 周的真实感受作答</span>
                    </div>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>答题时请勿反复斟酌，按第一反应选择</span>
                    </div>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>结果仅本人可见，可随时在历史记录中查看</span>
                    </div>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>测评仅供自我了解参考，不构成医疗诊断</span>
                    </div>
                </section>

                <section class="recommend-card">
                    <div class="recommend-head">
                        <AppIcon name="sparkle" :size="14" />
                        <span>测评之后，让改善更进一步</span>
                    </div>
                    <p>根据得分自动匹配 7 天入睡改善计划，或与助眠师一起制定个性化方案。</p>
                    <div class="recommend-actions">
                        <button class="recommend-btn primary" @click="router.push('/plans')">查看助眠计划</button>
                        <button class="recommend-btn" @click="router.push('/therapists')">预约助眠师</button>
                    </div>
                </section>
            </div>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { assessmentApi } from '../api'
import { toast } from '../utils/toast'

interface DeltaInfo {
    value: number
    text: string
    good: boolean
}

interface AssessmentItem {
    id: number
    title: string
    shortName: string
    description: string
    questionCount: number
    durationMinutes: number
    participants: number
    coverColor: string
    finished: boolean
    lastScore: number | null
    lastLevel: string | null
    lastRecordId: number | null
    daysSince: number | null
    retestText: string
    retestDue: boolean
    delta: DeltaInfo | null
}

const router = useRouter()

const loading = ref(true)
const assessments = ref<any[]>([])
const records = ref<any[]>([])
const keyword = ref('')
const activeTab = ref<'all' | 'todo' | 'done'>('all')
const sortMode = ref<'recommend' | 'popular' | 'quick'>('recommend')
const openFaq = ref(0)

const sortOptions = [
    { value: 'recommend', label: '推荐优先' },
    { value: 'popular', label: '人气最高' },
    { value: 'quick', label: '耗时最短' }
]

const levels = [
    { range: '0 – 7 分', name: '无临床意义失眠', desc: '睡眠状态良好', tone: 'success' },
    { range: '8 – 14 分', name: '轻度失眠', desc: '偶有困扰', tone: 'brand' },
    { range: '15 – 21 分', name: '中度失眠', desc: '建议干预', tone: 'warn' },
    { range: '22 – 28 分', name: '重度失眠', desc: '建议就医', tone: 'danger' }
]

const faqs = [
    {
        q: '测评结果准确吗？',
        a: '本测评基于国际通用的自评量表，用于反映你近期的主观睡眠感受，结果仅供自我了解与改善参考，不构成医疗诊断。如长期存在严重睡眠问题，建议前往正规医疗机构就诊。'
    },
    {
        q: '多久复测一次比较合适？',
        a: '建议每 2~4 周复测一次。过短的间隔难以体现真实变化，过长则不容易观察到改善趋势。坚持记录能在历史记录页看到完整的分数走势。'
    },
    {
        q: '测评记录会被保存吗？',
        a: '每次提交都会保存在你的个人账号下，仅本人可见。你可以随时在历史测评记录中回看每一份结果、维度分析与作答明细。'
    },
    {
        q: '可以只做一部分题目吗？',
        a: '为保证结果的有效性，需要完成全部题目后才能提交。答题过程中可以随时返回修改，但退出页面时未提交的作答不会保存。'
    }
]

function daysBetween(value: string) {
    if (!value) return null
    const date = new Date(String(value).replace(' ', 'T'))
    if (Number.isNaN(date.getTime())) return null
    const diff = Math.floor((Date.now() - date.getTime()) / 86400000)
    return Math.max(0, diff)
}

function retestTextOf(days: number | null) {
    if (days === null) return '—'
    if (days <= 0) return '今天'
    if (days === 1) return '昨天'
    return `${days} 天前`
}

const sortedRecords = computed(() =>
    [...records.value].sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))
)

const enrichedAssessments = computed<AssessmentItem[]>(() =>
    assessments.value.map((item) => {
        const own = sortedRecords.value.filter((record: any) => Number(record.id) === Number(item.id))
        const newest = own[0] || null
        const previous = own[1] || null
        let delta: DeltaInfo | null = null
        if (newest && previous) {
            const value = Number(newest.score) - Number(previous.score)
            delta = {
                value,
                text: value === 0 ? '与上次持平' : `${value > 0 ? '+' : ''}${value} 分`,
                good: value < 0
            }
        }
        const daysSince = newest ? daysBetween(newest.createdAt) : null
        return {
            id: Number(item.id),
            title: item.title || '',
            shortName: item.shortName || '',
            description: item.description || '',
            questionCount: Number(item.questionCount) || 0,
            durationMinutes: Number(item.durationMinutes) || 3,
            participants: Number(item.participants) || 0,
            coverColor: item.coverColor || 'linear-gradient(135deg,#3C3A8F,#7A78E8)',
            finished: Boolean(item.finished ?? newest),
            lastScore: newest ? Number(newest.score) : item.lastScore ?? null,
            lastLevel: newest?.level ?? item.lastLevel ?? null,
            lastRecordId: newest?.recordId ?? null,
            daysSince,
            retestText: retestTextOf(daysSince),
            retestDue: daysSince !== null && daysSince >= 14,
            delta
        }
    })
)

const tabs = computed(() => [
    { key: 'all' as const, label: '全部', count: enrichedAssessments.value.length },
    { key: 'todo' as const, label: '未完成', count: enrichedAssessments.value.filter((item) => !item.finished).length },
    { key: 'done' as const, label: '已完成', count: enrichedAssessments.value.filter((item) => item.finished).length }
])

const filteredAssessments = computed(() => {
    let list = [...enrichedAssessments.value]
    if (activeTab.value === 'todo') list = list.filter((item) => !item.finished)
    if (activeTab.value === 'done') list = list.filter((item) => item.finished)
    const query = keyword.value.trim().toLowerCase()
    if (query) {
        list = list.filter((item) =>
            [item.title, item.shortName, item.description].some((text) => String(text).toLowerCase().includes(query))
        )
    }
    if (sortMode.value === 'popular') {
        list.sort((a, b) => b.participants - a.participants)
    } else if (sortMode.value === 'quick') {
        list.sort((a, b) => a.durationMinutes - b.durationMinutes || a.questionCount - b.questionCount)
    } else {
        list.sort((a, b) => {
            if (a.finished !== b.finished) return a.finished ? 1 : -1
            if (a.finished && b.finished) return (b.daysSince ?? 0) - (a.daysSince ?? 0)
            return a.id - b.id
        })
    }
    return list
})

const latestRecord = computed(() => sortedRecords.value[0] || null)

const latestDelta = computed<DeltaInfo | null>(() => {
    const record = latestRecord.value
    if (!record) return null
    const own = sortedRecords.value.filter((item: any) => Number(item.id) === Number(record.id))
    const previous = own[1]
    if (!previous) return null
    const value = Number(record.score) - Number(previous.score)
    return {
        value,
        text: value === 0 ? '与上次持平' : `${value > 0 ? '+' : ''}${value} 分`,
        good: value < 0
    }
})

const metrics = computed(() => {
    const total = enrichedAssessments.value.length
    const done = enrichedAssessments.value.filter((item) => item.finished).length
    return {
        total,
        done,
        recordCount: records.value.length,
        latestScore: latestRecord.value ? String(latestRecord.value.score) : '—',
        percent: total ? Math.round((done * 100) / total) : 0
    }
})

const ringStyle = computed(
    () => `conic-gradient(#FFFFFF ${metrics.value.percent}%, rgba(255,255,255,0.16) 0)`
)

const heroTarget = computed<AssessmentItem | null>(() => {
    const list = enrichedAssessments.value
    if (!list.length) return null
    const todo = list.find((item) => !item.finished)
    if (todo) return todo
    return [...list].sort((a, b) => (b.daysSince ?? 0) - (a.daysSince ?? 0))[0]
})

const heroCtaText = computed(() => {
    const target = heroTarget.value
    if (!target) return '暂无可参与的测评'
    if (!target.finished) return `开始「${target.shortName}」测评`
    return `复测「${target.shortName}」`
})

const trendFocus = computed(() => {
    if (!records.value.length) return null
    const counter = new Map<number, { count: number; latest: string }>()
    for (const record of records.value as any[]) {
        const id = Number(record.id)
        const current = counter.get(id)
        const createdAt = String(record.createdAt || '')
        if (current) {
            current.count += 1
            if (createdAt > current.latest) current.latest = createdAt
        } else {
            counter.set(id, { count: 1, latest: createdAt })
        }
    }
    let focusId: number | null = null
    let best = { count: -1, latest: '' }
    counter.forEach((value, key) => {
        if (value.count > best.count || (value.count === best.count && value.latest > best.latest)) {
            best = value
            focusId = key
        }
    })
    return enrichedAssessments.value.find((item) => item.id === focusId) || null
})

const trendRecordsAsc = computed(() => {
    if (!trendFocus.value) return []
    return sortedRecords.value
        .filter((record: any) => Number(record.id) === trendFocus.value!.id)
        .slice(0, 8)
        .reverse()
})

const trendDelta = computed<DeltaInfo | null>(() => {
    const list = trendRecordsAsc.value
    if (list.length < 2) return null
    const latest = Number(list[list.length - 1].score) || 0
    const previous = Number(list[list.length - 2].score) || 0
    const value = latest - previous
    return {
        value,
        text: value === 0 ? '与上次持平' : `${value > 0 ? '+' : ''}${value} 分`,
        good: value < 0
    }
})

const trendAverage = computed(() => {
    const list = trendRecordsAsc.value
    if (!list.length) return '—'
    const sum = list.reduce((total: number, record: any) => total + (Number(record.score) || 0), 0)
    return (sum / list.length).toFixed(1)
})

const trendChart = computed(() => {
    const list = trendRecordsAsc.value
    if (!list.length) return null
    const scores = list.map((record: any) => Number(record.score) || 0)
    const top = Math.max(...scores)
    const bottom = Math.min(...scores)
    const pad = Math.max(2, (top - bottom) * 0.25)
    const hi = top + pad
    const lo = Math.max(0, bottom - pad)
    const span = Math.max(1, hi - lo)
    const xOf = (index: number) => (list.length === 1 ? 512 : 70 + (index * 880) / (list.length - 1))
    const yOf = (value: number) => 170 - ((value - lo) / span) * 128
    const dots = list.map((record: any, index: number) => ({
        x: xOf(index),
        y: yOf(Number(record.score) || 0),
        text: formatMonthDay(record.createdAt),
        last: index === list.length - 1
    }))
    const points = dots.map((dot) => `${dot.x},${dot.y}`).join(' ')
    const ticks = [0, 0.5, 1].map((ratio) => ({
        y: 170 - 128 * ratio,
        label: String(Math.round(lo + span * ratio))
    }))
    return {
        dots,
        points,
        area: `${dots[0].x},170 ${points} ${dots[dots.length - 1].x},170`,
        ticks,
        labels: dots.map((dot) => ({ x: dot.x, text: dot.text, last: dot.last }))
    }
})

function formatParticipants(value: number) {
    const count = value || 0
    if (count >= 10000) return `${(count / 10000).toFixed(1)} 万`
    return `${count}`
}

function formatMonthDay(value: string) {
    if (!value) return ''
    const date = new Date(String(value).replace(' ', 'T'))
    if (Number.isNaN(date.getTime())) return String(value).slice(5, 10)
    return `${date.getMonth() + 1}/${date.getDate()}`
}

function formatDate(value: string) {
    if (!value) return ''
    const date = new Date(String(value).replace(' ', 'T'))
    if (Number.isNaN(date.getTime())) return String(value).slice(0, 10)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

function formatDateTime(value: string) {
    if (!value) return '—'
    const date = new Date(String(value).replace(' ', 'T'))
    if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ').slice(0, 16)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function levelClass(level: string | null) {
    if (!level) return 'tag-gray'
    if (level.includes('良好') || level.includes('正常') || level.includes('无')) return 'tag-success'
    if (level.includes('重度') || level.includes('严重')) return 'tag-danger'
    if (level.includes('中度') || level.includes('偏')) return 'tag-warn'
    return ''
}

function resetFilter() {
    keyword.value = ''
    activeTab.value = 'all'
    sortMode.value = 'recommend'
}

function toggleFaq(index: number) {
    openFaq.value = openFaq.value === index ? -1 : index
}

function startAnswer(item: AssessmentItem) {
    router.push(`/assessments/answer/${item.id}`)
}

function startRecommended() {
    const target = heroTarget.value
    if (!target) {
        toast('暂无可参与的测评')
        return
    }
    startAnswer(target)
}

function viewResult(item: AssessmentItem) {
    if (item.lastRecordId) {
        router.push(`/assessments/result/${item.lastRecordId}`)
        return
    }
    toast('暂未找到该测评的历史结果，请先完成一次测评')
}

function openLatest() {
    if (latestRecord.value?.recordId) {
        router.push(`/assessments/result/${latestRecord.value.recordId}`)
    }
}

async function load() {
    loading.value = true
    try {
        const data: any = await assessmentApi.list()
        assessments.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

async function loadRecords() {
    try {
        const data: any = await assessmentApi.records()
        records.value = Array.isArray(data) ? data : []
    } catch (error) {
        records.value = []
    }
}

onMounted(() => {
    load()
    loadRecords()
})
</script>

<style scoped>
.assessment-page {
    display: flex;
    flex-direction: column;
}

/* ---------- 概览头部 ---------- */
.hero {
    position: relative;
    overflow: hidden;
    margin-bottom: 24px;
    padding: 32px 36px;
    border-radius: 26px;
    color: var(--hero-text);
    background:
        radial-gradient(900px 420px at 8% -20%, rgba(129, 122, 255, 0.55), transparent 62%),
        radial-gradient(680px 380px at 100% 0%, rgba(94, 92, 230, 0.42), transparent 60%),
        linear-gradient(135deg, var(--hero-from) 0%, var(--hero-mid) 52%, var(--hero-to) 100%);
    box-shadow: 0 24px 60px rgba(38, 33, 88, 0.35);
    animation: heroIn 0.55s cubic-bezier(0.22, 0.8, 0.32, 1) both;
}

@keyframes heroIn {
    from {
        opacity: 0;
        transform: translateY(14px);
    }
    to {
        opacity: 1;
        transform: none;
    }
}

.hero-stars {
    position: absolute;
    inset: 0;
    pointer-events: none;
    opacity: 0.85;
    background-image:
        radial-gradient(1.6px 1.6px at 12% 24%, rgba(255, 255, 255, 0.9), transparent 60%),
        radial-gradient(1.2px 1.2px at 28% 68%, rgba(255, 255, 255, 0.55), transparent 60%),
        radial-gradient(1.8px 1.8px at 44% 18%, rgba(255, 255, 255, 0.75), transparent 60%),
        radial-gradient(1.2px 1.2px at 58% 78%, rgba(255, 255, 255, 0.45), transparent 60%),
        radial-gradient(1.4px 1.4px at 71% 32%, rgba(255, 255, 255, 0.7), transparent 60%),
        radial-gradient(1px 1px at 84% 62%, rgba(255, 255, 255, 0.5), transparent 60%);
}

.hero-glow {
    position: absolute;
    border-radius: 50%;
    filter: blur(64px);
    pointer-events: none;
}

.glow-a {
    width: 320px;
    height: 320px;
    top: -160px;
    right: 20%;
    background: #6c63ff;
    opacity: 0.65;
}

.glow-b {
    width: 260px;
    height: 260px;
    bottom: -170px;
    left: 24%;
    background: #9a98ff;
    opacity: 0.32;
}

.hero-inner {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 40px;
}

.hero-main {
    flex: 1;
    min-width: 0;
}

.hero-eyebrow {
    display: flex;
    align-items: center;
    gap: 10px;
    color: var(--hero-muted);
    font-size: 12px;
}

.hero-pill {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.14);
    color: var(--hero-text);
    font-weight: 500;
}

.hero-pill i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #a8a5ff;
    box-shadow: 0 0 0 3px rgba(168, 165, 255, 0.22);
}

.hero-line {
    width: 26px;
    height: 1px;
    background: rgba(255, 255, 255, 0.22);
}

.hero-title {
    margin-top: 16px;
    font-size: 32px;
    line-height: 1.2;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.hero-accent {
    color: #a8a5ff;
}

.hero-sub {
    margin-top: 10px;
    font-size: 13px;
    color: var(--hero-muted);
}

.hero-actions {
    margin-top: 22px;
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

.hero-cta {
    height: 44px;
    padding: 0 20px;
    border-radius: 999px;
    background: #fff;
    color: #211e45;
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 9px;
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.25);
    transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.hero-cta:hover {
    transform: translateY(-1px);
    box-shadow: 0 16px 38px rgba(0, 0, 0, 0.32);
}

.hero-cta-icon {
    width: 24px;
    height: 24px;
    border-radius: 999px;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.hero-ghost {
    height: 40px;
    padding: 0 16px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    background: rgba(255, 255, 255, 0.08);
    color: var(--hero-text);
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    backdrop-filter: blur(10px);
    transition: background 0.18s ease, border-color 0.18s ease;
}

.hero-ghost:hover {
    background: rgba(255, 255, 255, 0.14);
    border-color: rgba(255, 255, 255, 0.32);
}

.hero-metrics {
    margin-top: 26px;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
    max-width: 680px;
}

.hero-metric {
    padding: 12px 14px;
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.07);
    border: 1px solid rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(8px);
}

.hm-label {
    display: block;
    color: var(--hero-muted);
    font-size: 11px;
}

.hm-value {
    display: block;
    margin-top: 5px;
    font-size: 22px;
    font-weight: 600;
    letter-spacing: -0.02em;
    line-height: 1.2;
}

.hm-value em {
    margin-left: 3px;
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
    color: var(--hero-muted);
}

.hero-side {
    width: 250px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 14px;
}

.hero-ring {
    width: 146px;
    height: 146px;
    border-radius: 999px;
    padding: 8px;
    box-shadow: 0 18px 40px rgba(0, 0, 0, 0.28);
}

.hero-ring-inner {
    width: 100%;
    height: 100%;
    border-radius: 999px;
    background: rgba(16, 14, 40, 0.78);
    border: 1px solid rgba(255, 255, 255, 0.12);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3px;
    backdrop-filter: blur(8px);
}

.hero-ring-inner strong {
    font-size: 28px;
    font-weight: 600;
    line-height: 1.1;
    letter-spacing: -0.02em;
}

.hero-ring-inner strong span {
    font-size: 13px;
    font-weight: 400;
    color: var(--hero-muted);
}

.hero-ring-inner em {
    color: var(--hero-muted);
    font-size: 10px;
    font-style: normal;
}

.hero-ring-caption {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    text-align: center;
}

.hero-ring-caption span {
    font-size: 12px;
    font-weight: 600;
}

.hero-ring-caption i {
    color: var(--hero-muted);
    font-size: 10px;
    font-style: normal;
}

/* ---------- 工具栏 ---------- */
.library-head {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 20px;
    flex-wrap: wrap;
    margin-bottom: 16px;
}

.library-title h2 {
    font-size: 19px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.library-title p {
    margin-top: 5px;
    color: var(--muted);
    font-size: 12px;
}

.count-pill {
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 9px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
}

.toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
}

.seg {
    display: inline-flex;
    gap: 2px;
    padding: 3px;
    border-radius: 10px;
    background: var(--fill);
}

.seg button {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 30px;
    padding: 0 14px;
    border-radius: 8px;
    color: var(--muted);
    font-size: 12px;
    transition: background 0.15s, color 0.15s;
}

.seg button.active {
    background: var(--card);
    color: var(--ink);
    font-weight: 600;
    box-shadow: 0 1px 3px rgba(17, 17, 26, 0.08);
}

.seg em {
    font-size: 10px;
    font-style: normal;
    opacity: 0.6;
}

.search {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 216px;
    height: 36px;
    padding: 0 12px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    transition: border-color 0.15s;
}

.search:focus-within {
    border-color: var(--brand);
}

.search input {
    flex: 1;
    min-width: 0;
    border: none;
    background: none;
    outline: none;
    font-size: 12px;
}

.search-clear {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
}

.sort-select {
    height: 36px;
    padding: 0 10px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 12px;
    outline: none;
    cursor: pointer;
}

/* ---------- 量表卡片 ---------- */
.library-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 18px;
}

.va-card {
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border-radius: 20px;
    transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.va-card:hover {
    transform: translateY(-3px);
    box-shadow: 0 16px 36px rgba(20, 18, 60, 0.1);
    border-color: var(--muted-2);
}

.va-cover {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 88px;
    padding: 0 20px;
    color: #fff;
    overflow: hidden;
}

.va-cover::after {
    content: '';
    position: absolute;
    top: -70px;
    right: -40px;
    width: 190px;
    height: 190px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.1);
}

.va-cover::before {
    content: '';
    position: absolute;
    bottom: -60px;
    right: 96px;
    width: 120px;
    height: 120px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.07);
}

.va-cover-left {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    gap: 12px;
}

.va-cover-icon {
    width: 38px;
    height: 38px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.18);
    border: 1px solid rgba(255, 255, 255, 0.24);
    backdrop-filter: blur(6px);
    display: flex;
    align-items: center;
    justify-content: center;
}

.va-cover-text strong {
    display: block;
    font-size: 16px;
    font-weight: 600;
    letter-spacing: 0.02em;
}

.va-cover-text span {
    display: block;
    margin-top: 2px;
    color: rgba(255, 255, 255, 0.72);
    font-size: 10px;
}

.va-cover-tag {
    position: relative;
    z-index: 1;
    height: 22px;
    padding: 0 10px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.18);
    border: 1px solid rgba(255, 255, 255, 0.22);
    color: rgba(255, 255, 255, 0.92);
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.va-cover-tag.done {
    background: rgba(255, 255, 255, 0.92);
    border-color: transparent;
    color: #1f3d2b;
}

.va-body {
    display: flex;
    flex-direction: column;
    flex: 1;
    padding: 18px 20px 20px;
}

.va-title {
    font-size: 16px;
    font-weight: 600;
    line-height: 1.4;
}

.va-desc {
    margin-top: 6px;
    min-height: 40px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.65;
}

.va-meta {
    display: flex;
    align-items: center;
    gap: 16px;
    flex-wrap: wrap;
    margin-top: 12px;
}

.va-meta span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--muted);
    font-size: 11px;
}

.va-score {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 16px;
    padding: 12px 14px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
}

.va-score.empty {
    gap: 8px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.5;
}

.score-main {
    display: flex;
    align-items: baseline;
    gap: 6px;
}

.score-label {
    color: var(--muted);
    font-size: 11px;
}

.score-main strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.score-main em {
    margin-left: 1px;
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
}

.va-score .tag {
    height: 22px;
    padding: 0 9px;
    font-size: 10px;
}

.delta {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    margin-left: auto;
    height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--warn-soft);
    color: var(--warn-deep);
    font-size: 10px;
    font-weight: 600;
    white-space: nowrap;
}

.delta.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.va-retest {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-top: 10px;
    color: var(--muted-2);
    font-size: 10.5px;
}

.retest-pill {
    height: 18px;
    padding: 0 7px;
    border-radius: 999px;
    background: var(--warn-soft);
    color: var(--warn-deep);
    font-size: 9.5px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.va-foot {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: auto;
    padding-top: 16px;
}

.va-btn {
    height: 36px;
    padding: 0 16px;
    border-radius: 10px;
    font-size: 12px;
}

.va-btn.btn-primary {
    flex: 1;
}

.va-tip {
    margin-left: auto;
    color: var(--muted-2);
    font-size: 10.5px;
}

/* ---------- 通用面板 ---------- */
.lower-grid,
.guide-grid,
.extras-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr);
    gap: 18px;
    margin-top: 18px;
}

.panel {
    padding: 20px 24px;
    border-radius: 20px;
}

.panel-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}

.panel-title {
    font-size: 15px;
    font-weight: 600;
}

.panel-sub {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
}

.panel-date,
.panel-note {
    color: var(--muted-2);
    font-size: 11px;
    white-space: nowrap;
}

.panel-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 34px 8px 10px;
    text-align: center;
}

.panel-empty p {
    color: var(--muted);
    font-size: 12px;
}

/* 趋势 */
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

.trend-delta {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--warn-soft);
    color: var(--warn-deep);
    font-size: 10px;
    font-weight: 600;
}

.trend-delta.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.trend-chart {
    margin-top: 14px;
}

.trend-svg {
    display: block;
    width: 100%;
    height: auto;
}

.grid-line {
    stroke: var(--line-2);
    stroke-width: 1;
}

.grid-label {
    fill: var(--muted-2);
    font-size: 10px;
}

.axis-label.last {
    fill: var(--brand);
    font-weight: 600;
}

.trend-line {
    fill: none;
    stroke: var(--brand);
    stroke-width: 2.5;
    stroke-linejoin: round;
    stroke-linecap: round;
}

.trend-dot {
    fill: var(--card);
    stroke: var(--brand);
    stroke-width: 2;
}

.trend-dot-core {
    fill: var(--brand);
}

.trend-stats {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
    margin-top: 14px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
}

.trend-stat {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.trend-stat span {
    color: var(--muted);
    font-size: 11px;
}

.trend-stat strong {
    font-size: 15px;
    font-weight: 600;
}

/* 最近结果 */
.latest-card {
    display: flex;
    flex-direction: column;
}

.latest-body {
    display: flex;
    align-items: center;
    gap: 18px;
    padding: 20px 0 18px;
}

.latest-score {
    width: 92px;
    height: 92px;
    border-radius: 22px;
    background: var(--brand-soft);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.latest-score strong {
    font-size: 30px;
    font-weight: 600;
    line-height: 1.15;
    color: var(--brand);
    letter-spacing: -0.02em;
}

.latest-score span {
    color: var(--muted);
    font-size: 10px;
}

.latest-info {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
    min-width: 0;
}

.latest-info .tag {
    height: 22px;
    padding: 0 9px;
    font-size: 10px;
}

.latest-info .delta {
    margin-left: 0;
}

.latest-info p {
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.5;
}

.latest-time {
    color: var(--muted-2);
    font-size: 10.5px;
}

.latest-btn {
    height: 36px;
    font-size: 12px;
}

.latest-more {
    justify-content: center;
    margin-top: 12px;
    color: var(--muted);
    font-size: 11px;
}

.latest-more:hover {
    color: var(--brand);
}

/* 三步流程 */
.steps {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
    margin-top: 16px;
}

.step {
    padding: 16px;
    border-radius: 14px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
}

.step-no {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    border-radius: 9px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
}

.step h4 {
    margin-top: 10px;
    font-size: 13px;
    font-weight: 600;
}

.step p {
    margin-top: 5px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.65;
}

/* 分数解读 */
.levels {
    display: flex;
    flex-direction: column;
    gap: 7px;
    margin-top: 14px;
}

.level-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 9px 12px;
    border-radius: 10px;
    background: var(--fill-2);
}

.level-band {
    width: 7px;
    height: 7px;
    border-radius: 999px;
    flex-shrink: 0;
}

.level-band.success {
    background: var(--success);
}

.level-band.brand {
    background: var(--brand);
}

.level-band.warn {
    background: var(--warn);
}

.level-band.danger {
    background: var(--danger);
}

.level-range {
    width: 66px;
    color: var(--ink-2);
    font-size: 11px;
    font-weight: 600;
    flex-shrink: 0;
}

.level-name {
    flex: 1;
    color: var(--ink-2);
    font-size: 12px;
}

.level-desc {
    color: var(--muted-2);
    font-size: 10.5px;
}

.level-note {
    margin-top: 12px;
    color: var(--muted-2);
    font-size: 10.5px;
    line-height: 1.6;
}

/* 常见问题 */
.faq-card {
    padding: 20px 24px;
    border-radius: 20px;
}

.faq-list {
    margin-top: 8px;
}

.faq-item {
    border-bottom: 1px solid var(--line-2);
}

.faq-item:last-child {
    border-bottom: none;
}

.faq-q {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 14px 0;
    text-align: left;
    color: var(--ink);
    font-size: 13px;
    font-weight: 500;
}

.faq-q .chev {
    color: var(--muted);
    transition: transform 0.2s ease;
}

.faq-item.open .chev {
    transform: rotate(180deg);
}

.faq-item.open .faq-q {
    color: var(--brand);
}

.faq-a {
    padding: 0 24px 14px 0;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.75;
}

/* 须知与推荐 */
.extras-side {
    display: flex;
    flex-direction: column;
    gap: 18px;
    min-width: 0;
}

.notice-card {
    padding: 20px 24px;
    border-radius: 20px;
}

.notice-item {
    display: flex;
    align-items: flex-start;
    gap: 9px;
    padding-top: 12px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.notice-item .app-icon {
    color: var(--success);
    margin-top: 2px;
}

.recommend-card {
    padding: 20px 22px;
    border-radius: 20px;
    background:
        radial-gradient(420px 200px at 100% -20%, rgba(129, 122, 255, 0.45), transparent 60%),
        linear-gradient(135deg, #201d45, #3c3272);
    color: #fff;
}

.recommend-head {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    font-weight: 600;
}

.recommend-head .app-icon {
    color: #a8a5ff;
}

.recommend-card p {
    margin-top: 8px;
    color: rgba(232, 230, 255, 0.68);
    font-size: 11px;
    line-height: 1.65;
}

.recommend-actions {
    display: flex;
    gap: 10px;
    margin-top: 14px;
}

.recommend-btn {
    flex: 1;
    height: 34px;
    border-radius: 9px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
    font-size: 11.5px;
    font-weight: 500;
}

.recommend-btn:hover {
    background: rgba(255, 255, 255, 0.16);
}

.recommend-btn.primary {
    background: #fff;
    border-color: #fff;
    color: #211e45;
    font-weight: 600;
}

/* 空状态 */
.empty-card {
    padding: 64px 32px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    text-align: center;
}

.empty-icon {
    width: 60px;
    height: 60px;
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

/* ---------- 响应式 ---------- */
@media (max-width: 1280px) {
    .hero {
        padding: 28px 30px;
    }

    .hero-title {
        font-size: 28px;
    }

    .hero-side {
        width: 210px;
    }

    .hero-ring {
        width: 132px;
        height: 132px;
    }
}

@media (max-width: 1180px) {
    .lower-grid,
    .guide-grid,
    .extras-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .hero-side {
        display: none;
    }

    .hero-metrics {
        max-width: none;
    }
}

@media (max-width: 980px) {
    .library-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .hero-metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .steps {
        grid-template-columns: minmax(0, 1fr);
    }

    .search {
        width: 100%;
    }

    .toolbar {
        width: 100%;
    }
}
</style>

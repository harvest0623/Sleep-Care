<template>
    <div class="page">
        <div v-if="loading" class="two-col">
            <div class="card score-card">
                <div class="skeleton" style="height: 220px; border-radius: 120px" />
                <div class="skeleton" style="height: 32px; width: 140px; margin: 24px auto 0" />
            </div>
            <div class="right-col">
                <div class="card panel">
                    <div class="skeleton" style="height: 160px" />
                </div>
                <div class="card panel">
                    <div class="skeleton" style="height: 120px" />
                </div>
            </div>
        </div>

        <section v-else-if="!record" class="card empty-card">
            <span class="empty-icon"><AppIcon name="clipboard" :size="30" /></span>
            <h3>没有找到这份测评结果</h3>
            <p>可能记录已被删除，去历史记录里看看其它结果吧</p>
            <div class="row gap-10">
                <button class="btn btn-ghost" @click="router.push('/assessments')">返回测评列表</button>
                <button class="btn btn-primary" @click="router.push('/assessments/records')">查看历史记录</button>
            </div>
        </section>

        <template v-else>
            <div class="page-head">
                <div>
                    <div class="row gap-10">
                        <h1 class="page-title">{{ assessment?.shortName || '睡眠' }} 测评结果</h1>
                        <span class="tag" :class="levelClass">{{ record.level }}</span>
                    </div>
                    <p class="page-sub">
                        {{ assessment?.title || '睡眠测评' }}
                        <span class="dot-sep" />
                        提交于 {{ formatDateTime(record.createdAt) }}
                    </p>
                </div>
                <div class="row gap-12">
                    <button class="btn btn-ghost" @click="retake">
                        <AppIcon name="refresh" :size="15" />再做一次
                    </button>
                    <button class="btn btn-ghost" @click="router.push('/assessments/records')">
                        <AppIcon name="list" :size="15" />查看历史
                    </button>
                    <button class="btn btn-primary" @click="router.push('/therapists')">
                        <AppIcon name="user" :size="15" />预约助眠师
                    </button>
                </div>
            </div>

            <div class="two-col">
                <aside class="left-col">
                    <section class="card score-card">
                        <span class="score-caption">总分</span>
                        <div class="score-ring" :style="{ background: scoreRing }">
                            <div class="score-inner">
                                <strong>{{ record.score }}</strong>
                                <span v-if="maxScore > 0">/ {{ maxScore }} 分</span>
                                <span v-else>分</span>
                            </div>
                        </div>
                        <span class="level-tag" :class="levelClass">{{ record.level }}</span>
                        <p class="score-note">分值越高，说明该量表所反映的问题越明显。</p>
                    </section>

                    <section class="card disclaimer-card">
                        <div class="disclaimer-row">
                            <AppIcon name="help" :size="14" />
                            <span>本结果基于自评量表生成，仅供自我了解参考，不作为医疗诊断依据。如持续困扰，请咨询专业医师或助眠师。</span>
                        </div>
                    </section>

                    <section class="consult-card">
                        <div class="row gap-6">
                            <AppIcon name="user" :size="13" style="color: #a5a3f5" />
                            <span class="consult-tag">建议进一步沟通</span>
                        </div>
                        <h3>{{ consultTitle }}</h3>
                        <p>和助眠师聊聊你的睡眠困扰，获得更有针对性的改善建议。</p>
                        <button class="consult-btn" @click="router.push('/therapists')">预约助眠师</button>
                    </section>
                </aside>

                <main class="right-col">
                    <section class="card panel">
                        <div class="section-head">
                            <span class="panel-title">维度分析</span>
                            <span class="muted-2" style="font-size: 11px">分数越高代表该项问题越明显</span>
                        </div>
                        <div v-if="dimensions.length === 0" class="empty" style="padding: 28px 0">本次测评暂无维度数据</div>
                        <div v-else class="dimension-list">
                            <div v-for="item in dimensions" :key="item.name" class="dimension-row">
                                <span class="dimension-name">{{ item.name }}</span>
                                <div class="dimension-track">
                                    <span :style="{ width: `${item.percent}%` }" />
                                </div>
                                <span class="dimension-value">{{ item.value }}</span>
                            </div>
                        </div>
                    </section>

                    <section class="card panel">
                        <span class="panel-title">结果解读</span>
                        <p class="suggestion">{{ record.suggestion || '暂无解读内容，可结合日常睡眠感受综合参考。' }}</p>
                        <div v-if="tips.length" class="tips">
                            <div v-for="(tip, index) in tips" :key="index" class="tip-row">
                                <span class="tip-index">{{ index + 1 }}</span>
                                <span class="tip-text">{{ tip }}</span>
                            </div>
                        </div>
                    </section>

                    <section class="card panel">
                        <div class="section-head">
                            <span class="panel-title">答案回顾</span>
                            <span class="muted-2" style="font-size: 11px">共 {{ answerRows.length }} 题</span>
                        </div>
                        <div v-if="answerRows.length === 0" class="empty" style="padding: 28px 0">暂无作答记录</div>
                        <div v-else class="answer-list">
                            <div v-for="row in answerRows" :key="row.index" class="answer-row">
                                <span class="answer-index">{{ row.index }}</span>
                                <div class="answer-main">
                                    <span class="answer-title">{{ row.title }}</span>
                                    <span class="answer-choice">{{ row.label }}</span>
                                </div>
                                <span v-if="row.score !== null" class="answer-score">{{ row.score }} 分</span>
                            </div>
                        </div>
                    </section>
                </main>
            </div>
        </template>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { assessmentApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const recordId = computed(() => String(route.params.recordId || ''))
const loading = ref(true)
const record = ref<any>(null)
const questions = ref<any[]>([])

const assessment = computed(() => record.value?.assessment || null)

const maxScore = computed(() => {
    if (questions.value.length === 0) return 0
    return questions.value.reduce((sum: number, question: any) => {
        const scores = (question.options || []).map((option: any) => Number(option.score) || 0)
        return sum + (scores.length ? Math.max(...scores) : 0)
    }, 0)
})

const scorePercent = computed(() => {
    if (!maxScore.value) return 0
    return Math.min(100, Math.max(0, Math.round((Number(record.value?.score || 0) * 100) / maxScore.value)))
})

const scoreRing = computed(() =>
    maxScore.value > 0
        ? `conic-gradient(#5E5CE6 ${scorePercent.value}%, #F2F2F7 0)`
        : '#F2F2F7'
)

const dimensions = computed(() => {
    const source = record.value?.dimensions || {}
    const entries = Object.entries(source) as Array<[string, number]>
    const max = Math.max(1, ...entries.map(([, value]) => Number(value) || 0))
    return entries.map(([name, value]) => ({
        name,
        value: Number(value) || 0,
        percent: Math.min(100, Math.round(((Number(value) || 0) * 100) / max))
    }))
})

const tips = computed<string[]>(() => {
    const list = record.value?.tips
    return Array.isArray(list) ? list : []
})

const answerRows = computed(() => {
    const answers: number[] = Array.isArray(record.value?.answers) ? record.value.answers : []
    return answers.map((answer, index) => {
        const question = questions.value[index]
        const option = question?.options?.[answer]
        return {
            index: index + 1,
            title: question?.title || `第 ${index + 1} 题`,
            label: option?.label || `选项 ${answer + 1}`,
            score: option ? Number(option.score) : null
        }
    })
})

const levelClass = computed(() => {
    const level = String(record.value?.level || '')
    if (!level) return 'tag-gray'
    if (level.includes('良好') || level.includes('正常') || level.includes('无')) return 'tag-success'
    if (level.includes('重度') || level.includes('严重')) return 'tag-danger'
    if (level.includes('中度') || level.includes('偏')) return 'tag-warn'
    return ''
})

const consultTitle = computed(() => {
    const level = String(record.value?.level || '')
    if (level.includes('重度') || level.includes('严重')) return '当前困扰较明显，建议尽快与助眠师沟通'
    if (level.includes('中度')) return '存在一定睡眠困扰，可以和助眠师聊聊'
    return '想进一步改善睡眠质量？'
})

function formatDateTime(value: string) {
    if (!value) return '—'
    return String(value).replace('T', ' ').slice(0, 16)
}

function retake() {
    const id = assessment.value?.id
    if (!id) {
        toast('暂未找到对应测评，请返回列表重新选择')
        return
    }
    router.push(`/assessments/answer/${id}`)
}

async function load() {
    loading.value = true
    try {
        const data: any = await assessmentApi.record(recordId.value)
        record.value = data || null
        if (data?.assessment?.id) {
            try {
                const detail: any = await assessmentApi.detail(data.assessment.id)
                questions.value = detail?.questions || []
            } catch (error) {
                questions.value = []
            }
        }
    } catch (error: any) {
        record.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.two-col {
    display: grid;
    grid-template-columns: 380px minmax(0, 1fr);
    gap: 20px;
    align-items: flex-start;
}

.left-col,
.right-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.score-card {
    padding: 24px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.score-caption {
    color: var(--muted);
    font-size: 13px;
    font-weight: 600;
}

.score-ring {
    width: 192px;
    height: 192px;
    border-radius: 999px;
    margin-top: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.score-inner {
    width: 164px;
    height: 164px;
    border-radius: 999px;
    background: var(--card);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
}

.score-inner strong {
    font-size: 46px;
    font-weight: 600;
    line-height: 1.15;
    letter-spacing: -0.02em;
}

.score-inner span {
    color: var(--muted);
    font-size: 11px;
}

.level-tag {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    display: inline-flex;
    align-items: center;
    font-size: 13px;
    font-weight: 600;
    margin-top: 20px;
    background: var(--brand-soft);
    color: var(--brand);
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

.score-note {
    margin-top: 16px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
    text-align: center;
}

.disclaimer-card {
    padding: 16px 20px;
    border-radius: 18px;
    background: var(--fill-2);
}

.disclaimer-row {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.disclaimer-row .app-icon {
    margin-top: 1px;
}

.consult-card {
    padding: 20px;
    border-radius: 18px;
    background: var(--dark);
    color: #fff;
}

.consult-tag {
    color: #a5a3f5;
    font-size: 10px;
}

.consult-card h3 {
    margin-top: 8px;
    font-size: 14px;
    font-weight: 600;
    line-height: 1.5;
}

.consult-card p {
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.consult-btn {
    margin-top: 14px;
    width: 100%;
    height: 36px;
    border-radius: 10px;
    background: var(--brand);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.panel {
    padding: 20px 24px;
    border-radius: 18px;
}

.panel-title {
    font-size: 15px;
    font-weight: 600;
}

.dimension-list {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-top: 12px;
}

.dimension-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 10px 0;
}

.dimension-name {
    width: 90px;
    color: var(--ink-2);
    font-size: 13px;
    flex-shrink: 0;
}

.dimension-track {
    flex: 1;
    height: 8px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.dimension-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
    transition: width 0.3s ease;
}

.dimension-value {
    width: 44px;
    text-align: right;
    font-size: 12px;
    font-weight: 600;
}

.suggestion {
    margin-top: 10px;
    color: var(--ink-2);
    font-size: 13px;
    line-height: 1.9;
}

.tips {
    margin-top: 16px;
    border-top: 1px solid var(--line-2);
}

.tip-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding-top: 12px;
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
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.7;
}

.answer-list {
    margin-top: 12px;
}

.answer-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 0;
    border-top: 1px solid var(--line-2);
}

.answer-row:first-child {
    border-top: none;
}

.answer-index {
    width: 24px;
    height: 24px;
    border-radius: 8px;
    background: var(--fill);
    color: var(--muted);
    font-size: 11px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.answer-main {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.answer-title {
    flex: 1;
    color: var(--ink-2);
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.answer-choice {
    color: var(--muted);
    font-size: 12px;
    flex-shrink: 0;
}

.answer-score {
    min-width: 44px;
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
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

.empty-card .row {
    margin-top: 8px;
}

@media (max-width: 1200px) {
    .two-col {
        grid-template-columns: 320px minmax(0, 1fr);
    }
}

@media (max-width: 980px) {
    .two-col {
        grid-template-columns: 1fr;
    }
}
</style>

<template>
    <div class="page answer-page">
        <div class="answer-head">
            <div class="row gap-12">
                <button class="back-btn" @click="requestExit"><AppIcon name="left" :size="17" /></button>
                <div>
                    <h1 class="answer-title">{{ detail ? detail.title : '睡眠测评' }}</h1>
                    <p class="answer-sub">
                        <template v-if="detail">共 {{ total }} 题 · 已答 {{ answeredCount }} 题</template>
                        <template v-else>正在加载测评内容</template>
                    </p>
                </div>
            </div>
            <div v-if="total > 0" class="head-progress">
                <div class="progress-track"><span :style="{ width: `${progressPercent}%` }" /></div>
                <span class="progress-text">{{ currentIndex + 1 }} / {{ total }}</span>
            </div>
        </div>

        <div v-if="loading" class="answer-layout">
            <div class="card question-card">
                <div class="skeleton" style="height: 24px; width: 120px" />
                <div class="skeleton" style="height: 30px; width: 75%; margin-top: 22px" />
                <div class="skeleton" style="height: 56px; margin-top: 28px" />
                <div class="skeleton" style="height: 56px; margin-top: 12px" />
                <div class="skeleton" style="height: 56px; margin-top: 12px" />
                <div class="skeleton" style="height: 56px; margin-top: 12px" />
            </div>
            <div class="side-col">
                <div class="card sheet-card">
                    <div class="skeleton" style="height: 96px" />
                </div>
            </div>
        </div>

        <section v-else-if="!detail || total === 0" class="card empty-card">
            <span class="empty-icon"><AppIcon name="clipboard" :size="30" /></span>
            <h3>{{ loadingFailed ? '测评加载失败' : '暂无可作答的题目' }}</h3>
            <p>{{ loadingFailed ? '请稍后重试，或返回测评列表选择其它量表' : '该测评暂时没有配置题目，请选择其它测评' }}</p>
            <button class="btn btn-primary" @click="router.push('/assessments')">返回测评列表</button>
        </section>

        <div v-else-if="current" class="answer-layout">
            <main class="card question-card">
                <div class="question-head">
                    <span class="q-tag">第 {{ currentIndex + 1 }} 题 / {{ total }}</span>
                    <span class="q-dim">{{ detail.shortName }}</span>
                    <span class="q-type">单选</span>
                </div>
                <h2 class="q-title">{{ current.title }}</h2>
                <p class="q-hint">请回顾最近一段时间的整体情况，选择最接近的一项。</p>

                <div class="option-list">
                    <button
                        v-for="(option, index) in current.options"
                        :key="index"
                        class="option"
                        :class="{ selected: answers[currentIndex] === index }"
                        @click="selectOption(index)"
                    >
                        <span class="radio" :class="{ selected: answers[currentIndex] === index }" />
                        <span class="option-label">{{ option.label }}</span>
                        <span class="option-score">{{ option.score }} 分</span>
                    </button>
                </div>

                <div class="nav-row">
                    <button class="btn btn-ghost prev-btn" :disabled="currentIndex === 0" @click="prevQuestion">
                        <AppIcon name="left" :size="15" />上一题
                    </button>
                    <button v-if="!isLast" class="btn btn-primary next-btn" @click="nextQuestion">
                        下一题<AppIcon name="right" :size="15" />
                    </button>
                    <button v-else class="btn btn-primary next-btn" :disabled="submitting" @click="submitAssessment">
                        {{ submitting ? '提交中...' : '提交测评' }}
                    </button>
                </div>

                <p class="exit-note">
                    <AppIcon name="help" :size="12" />
                    提交前可随时返回修改；退出时若已作答会先弹出确认
                </p>
            </main>

            <aside class="side-col">
                <section class="card sheet-card">
                    <div class="section-head">
                        <span class="card-heading">答题卡</span>
                        <span class="muted" style="font-size: 11px">已答 {{ answeredCount }} / {{ total }}</span>
                    </div>
                    <div class="sheet-grid">
                        <button
                            v-for="(question, index) in questions"
                            :key="question.id"
                            class="sheet-item"
                            :class="{ answered: answers[index] !== null, current: index === currentIndex }"
                            @click="goTo(index)"
                        >
                            {{ index + 1 }}
                        </button>
                    </div>
                    <div class="sheet-legend">
                        <span class="legend-item"><i class="legend-box current" />当前</span>
                        <span class="legend-item"><i class="legend-box answered" />已答</span>
                        <span class="legend-item"><i class="legend-box todo" />未答</span>
                    </div>
                </section>

                <section class="card tip-card">
                    <div class="row gap-8">
                        <AppIcon name="sparkle" :size="14" class="brand-text" />
                        <span class="card-heading">作答建议</span>
                    </div>
                    <p>按第一反应作答即可，不需要反复斟酌。中途离开不会保存进度，请尽量一次完成。</p>
                </section>

                <section class="exit-card">
                    <div class="exit-card-head">
                        <AppIcon name="help" :size="14" />
                        <span>退出测评</span>
                    </div>
                    <p>退出时需要确认，已选择但未提交的答案将不会保存。</p>
                    <button class="btn btn-ghost btn-block" @click="requestExit">退出并返回列表</button>
                </section>
            </aside>
        </div>

        <transition name="fade">
            <div v-if="confirmOpen" class="dialog-mask" @click.self="confirmOpen = false">
                <div class="dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>退出测评？</h3>
                            <p class="dialog-sub">当前已作答 {{ answeredCount }} / {{ total }} 题</p>
                        </div>
                        <button class="close" @click="confirmOpen = false"><AppIcon name="close" :size="18" /></button>
                    </div>
                    <div class="dialog-body">
                        <div class="confirm-tip">
                            <AppIcon name="help" :size="15" />
                            <span>退出后本次答题进度不会保存，下次需要重新开始。</span>
                        </div>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-primary" @click="confirmOpen = false">继续作答</button>
                        <button class="btn btn-ghost" @click="confirmExit">确认退出</button>
                    </div>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { assessmentApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const assessmentId = computed(() => String(route.params.id || ''))
const loading = ref(true)
const loadingFailed = ref(false)
const detail = ref<any>(null)
const answers = ref<Array<number | null>>([])
const currentIndex = ref(0)
const submitting = ref(false)
const confirmOpen = ref(false)
const bypassLeave = ref(false)
const submitted = ref(false)

const questions = computed<any[]>(() => detail.value?.questions || [])
const total = computed(() => questions.value.length)
const current = computed(() => questions.value[currentIndex.value] || null)
const isLast = computed(() => currentIndex.value >= total.value - 1)
const answeredCount = computed(() => answers.value.filter((item) => item !== null).length)
const progressPercent = computed(() => (total.value ? Math.round((answeredCount.value * 100) / total.value) : 0))

async function load() {
    loading.value = true
    loadingFailed.value = false
    try {
        const data: any = await assessmentApi.detail(assessmentId.value)
        detail.value = data || null
        answers.value = new Array(data?.questions?.length || 0).fill(null)
        currentIndex.value = 0
    } catch (error: any) {
        loadingFailed.value = true
        detail.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

function selectOption(index: number) {
    answers.value[currentIndex.value] = index
}

function prevQuestion() {
    if (currentIndex.value === 0) return
    currentIndex.value -= 1
}

function nextQuestion() {
    if (answers.value[currentIndex.value] === null) {
        toast('请先选择一个选项再继续')
        return
    }
    if (currentIndex.value < total.value - 1) {
        currentIndex.value += 1
    }
}

function goTo(index: number) {
    currentIndex.value = index
}

async function submitAssessment() {
    if (submitting.value) return
    const missing = answers.value.findIndex((item) => item === null)
    if (missing >= 0) {
        currentIndex.value = missing
        toast.error(`还有题目未作答，已定位到第 ${missing + 1} 题`)
        return
    }
    submitting.value = true
    try {
        const payload = answers.value.map((item) => Number(item))
        const result: any = await assessmentApi.submit(assessmentId.value, payload)
        submitted.value = true
        toast.success('测评已提交')
        const recordId = result?.recordId ?? result?.id
        if (recordId) {
            router.replace(`/assessments/result/${recordId}`)
        } else {
            router.replace('/assessments/records')
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        submitting.value = false
    }
}

function requestExit() {
    if (answeredCount.value === 0) {
        router.push('/assessments')
        return
    }
    confirmOpen.value = true
}

function confirmExit() {
    confirmOpen.value = false
    bypassLeave.value = true
    router.push('/assessments')
}

onBeforeRouteLeave(() => {
    if (bypassLeave.value || submitted.value || answeredCount.value === 0) {
        return true
    }
    confirmOpen.value = true
    return false
})

onMounted(load)
</script>

<style scoped>
.answer-page {
    padding-top: 24px;
}

.answer-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    margin-bottom: 24px;
}

.back-btn {
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--ink);
}

.back-btn:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.answer-title {
    font-size: 20px;
    font-weight: 600;
    line-height: 1.3;
}

.answer-sub {
    margin-top: 3px;
    color: var(--muted);
    font-size: 12px;
}

.head-progress {
    display: flex;
    align-items: center;
    gap: 12px;
    width: 360px;
}

.progress-track {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.progress-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
    transition: width 0.2s ease;
}

.progress-text {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink);
    white-space: nowrap;
}

.answer-layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 20px;
    align-items: flex-start;
}

.question-card {
    padding: 36px 40px;
    border-radius: 18px;
}

.question-head {
    display: flex;
    align-items: center;
    gap: 8px;
}

.q-tag {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.q-dim {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
}

.q-type {
    margin-left: auto;
    color: var(--muted-2);
    font-size: 11px;
}

.q-title {
    margin-top: 20px;
    font-size: 25px;
    font-weight: 600;
    line-height: 1.5;
    letter-spacing: -0.01em;
}

.q-hint {
    margin-top: 10px;
    color: var(--muted);
    font-size: 13px;
    line-height: 1.7;
}

.option-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
    margin-top: 30px;
}

.option {
    width: 100%;
    min-height: 58px;
    padding: 0 20px;
    border-radius: 14px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 16px;
    text-align: left;
    transition: border-color 0.15s, background 0.15s;
}

.option:hover {
    border-color: var(--brand);
}

.option.selected {
    background: var(--brand-soft);
    border-color: var(--brand);
}

.radio {
    width: 18px;
    height: 18px;
    border-radius: 999px;
    border: 1px solid var(--muted-2);
    background: var(--card);
    flex-shrink: 0;
    box-sizing: border-box;
}

.radio.selected {
    border: 5px solid var(--brand);
}

.option-label {
    flex: 1;
    font-size: 15px;
    color: var(--ink);
    line-height: 1.5;
}

.option.selected .option-label {
    color: var(--brand);
    font-weight: 600;
}

.option-score {
    color: var(--muted-2);
    font-size: 11px;
    flex-shrink: 0;
}

.option.selected .option-score {
    color: var(--brand);
}

.nav-row {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-top: 32px;
}

.prev-btn {
    height: 46px;
    padding: 0 20px;
    border-radius: 12px;
    font-size: 14px;
}

.next-btn {
    flex: 1;
    height: 46px;
    border-radius: 12px;
    font-size: 15px;
}

.exit-note {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-top: 14px;
    color: var(--muted-2);
    font-size: 11px;
}

.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.sheet-card,
.tip-card {
    padding: 20px;
    border-radius: 18px;
}

.card-heading {
    font-size: 13px;
    font-weight: 600;
}

.sheet-grid {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 8px;
    margin-top: 16px;
}

.sheet-item {
    height: 32px;
    border-radius: 8px;
    background: var(--fill);
    color: var(--muted-2);
    font-size: 11px;
    transition: background 0.15s, color 0.15s;
}

.sheet-item.answered {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.sheet-item.current {
    background: var(--brand);
    color: #fff;
    font-weight: 600;
}

.sheet-legend {
    display: flex;
    gap: 16px;
    margin-top: 16px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
}

.legend-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 10px;
}

.legend-box {
    width: 10px;
    height: 10px;
    border-radius: 3px;
    display: inline-block;
}

.legend-box.current {
    background: var(--brand);
}

.legend-box.answered {
    background: var(--brand-soft);
}

.legend-box.todo {
    background: var(--fill);
    border: 1px solid var(--line);
}

.tip-card p {
    margin-top: 8px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.7;
}

.exit-card {
    padding: 18px 20px;
    border-radius: 18px;
    background: var(--fill-2);
    border: 1px solid var(--line);
}

.exit-card-head {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--warn-deep);
    font-size: 12px;
    font-weight: 600;
}

.exit-card p {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.exit-card .btn {
    margin-top: 12px;
    height: 32px;
    font-size: 12px;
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
    width: 420px;
    background: var(--card);
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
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
    color: var(--muted);
    font-size: 12px;
}

.close {
    color: var(--muted);
}

.dialog-body {
    margin-top: 18px;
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

@media (max-width: 1180px) {
    .answer-layout {
        grid-template-columns: minmax(0, 1fr) 300px;
    }

    .head-progress {
        width: 260px;
    }
}

@media (max-width: 980px) {
    .answer-layout {
        grid-template-columns: 1fr;
    }

    .head-progress {
        display: none;
    }
}
</style>

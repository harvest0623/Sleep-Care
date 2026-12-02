<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">睡眠测评</h1>
                <p class="page-sub">标准化自评量表，帮助你量化当前睡眠状况</p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/assessments/records')">
                <AppIcon name="list" :size="15" />历史测评记录
            </button>
        </div>

        <div class="notice-bar">
            <AppIcon name="help" :size="16" />
            <span>测评结果仅用于自我了解与改善参考，不构成任何医疗诊断。若长期存在严重睡眠问题，建议前往正规医疗机构就诊。</span>
        </div>

        <div class="two-col">
            <section class="list-col">
                <div v-if="loading" class="card list-card">
                    <div v-for="index in 3" :key="index" class="skeleton-row">
                        <div class="skeleton" style="width: 48px; height: 48px; border-radius: 14px" />
                        <div class="skeleton-main">
                            <div class="skeleton" style="height: 16px; width: 220px" />
                            <div class="skeleton" style="height: 12px; width: 70%; margin-top: 10px" />
                            <div class="skeleton" style="height: 12px; width: 40%; margin-top: 10px" />
                        </div>
                    </div>
                </div>

                <section v-else-if="assessments.length === 0" class="card empty-card">
                    <span class="empty-icon"><AppIcon name="clipboard" :size="28" /></span>
                    <h3>当前暂无可参与的测评</h3>
                    <p>我们正在准备新的量表，预计近期上线</p>
                </section>

                <template v-else>
                    <article v-for="item in assessments" :key="item.id" class="card assessment-card">
                        <div class="assessment-body">
                            <span class="assessment-cover" :style="{ background: item.coverColor }">
                                <AppIcon name="clipboard" :size="22" />
                            </span>
                            <div class="assessment-info">
                                <div class="row gap-8">
                                    <h3>{{ item.title }}</h3>
                                    <span class="tag" :class="item.finished ? 'tag-success' : 'tag-gray'">
                                        {{ item.finished ? '已完成' : '未完成' }}
                                    </span>
                                </div>
                                <p class="assessment-desc">{{ item.description }}</p>
                                <div class="meta-row">
                                    <span class="meta-item"><AppIcon name="list" :size="13" />{{ item.questionCount }} 题</span>
                                    <span class="meta-item"><AppIcon name="clock" :size="13" />约 {{ item.durationMinutes }} 分钟</span>
                                    <span class="meta-item"><AppIcon name="users" :size="13" />{{ formatParticipants(item.participants) }}人参与</span>
                                </div>
                            </div>
                            <div class="assessment-actions">
                                <div v-if="item.finished" class="last-score">
                                    <span>上次得分</span>
                                    <strong>{{ item.lastScore }} 分</strong>
                                    <em>{{ item.lastLevel }}</em>
                                </div>
                                <div v-else class="last-score">
                                    <span class="muted-2">尚未测评</span>
                                </div>
                                <div class="row gap-8">
                                    <button class="btn btn-primary small-btn" @click="startAnswer(item)">
                                        <AppIcon name="play" :size="12" />
                                        {{ item.finished ? '重新测评' : '开始测评' }}
                                    </button>
                                    <button v-if="item.finished" class="btn btn-ghost small-btn" @click="viewResult(item)">
                                        查看结果
                                    </button>
                                </div>
                            </div>
                        </div>
                    </article>
                </template>
            </section>

            <aside class="side-col">
                <section class="card latest-card">
                    <div class="section-head">
                        <span class="card-heading">最近一次结果</span>
                        <span class="muted" style="font-size: 11px">{{ latestRecord ? formatShortDate(latestRecord.createdAt) : '' }}</span>
                    </div>
                    <template v-if="latestRecord">
                        <div class="latest-body">
                            <div class="latest-score">
                                <strong>{{ latestRecord.score }}</strong>
                                <span>总分</span>
                            </div>
                            <div class="latest-info">
                                <span class="tag" :class="levelClass(latestRecord.level)">{{ latestRecord.level }}</span>
                                <p>{{ latestRecord.title }}</p>
                                <span class="muted-2" style="font-size: 10px">{{ latestRecord.questionCount }} 题 · {{ latestRecord.durationMinutes }} 分钟</span>
                            </div>
                        </div>
                        <button class="btn btn-ghost btn-block latest-btn" @click="router.push(`/assessments/result/${latestRecord.recordId}`)">
                            查看完整结果
                        </button>
                    </template>
                    <div v-else class="latest-empty">
                        <AppIcon name="chart" :size="26" class="muted-2" />
                        <p>完成一次测评后，这里会展示你的最近结果</p>
                    </div>
                </section>

                <section class="card notice-card">
                    <span class="card-heading">测评须知</span>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>依据最近 2~4 周的真实感受作答</span>
                    </div>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>答题过程请勿反复斟酌，按第一反应选择</span>
                    </div>
                    <div class="notice-item">
                        <AppIcon name="checkCircle" :size="14" />
                        <span>结果仅本人可见，可随时在历史记录中查看</span>
                    </div>
                </section>

                <section class="card recommend-card">
                    <div class="row gap-8">
                        <AppIcon name="sparkle" :size="14" class="brand-text" />
                        <span class="card-heading">测评后推荐</span>
                    </div>
                    <p>根据得分自动匹配 7 天入睡改善计划与对应助眠音频。</p>
                    <button class="link" @click="router.push('/plans')">
                        查看助眠计划<AppIcon name="right" :size="13" />
                    </button>
                </section>
            </aside>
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
const assessments = ref<any[]>([])
const records = ref<any[]>([])

const latestRecord = computed(() => {
    if (records.value.length === 0) return null
    return [...records.value].sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))[0]
})

function formatParticipants(value: number) {
    const count = value || 0
    if (count >= 10000) {
        return `${(count / 10000).toFixed(1)} 万`
    }
    return `${count}`
}

function formatShortDate(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

function levelClass(level: string) {
    if (!level) return 'tag-gray'
    if (level.includes('良好') || level.includes('正常') || level.includes('无')) return 'tag-success'
    if (level.includes('中度') || level.includes('偏')) return 'tag-warn'
    return ''
}

function startAnswer(item: any) {
    router.push(`/assessments/answer/${item.id}`)
}

function viewResult(item: any) {
    const record = records.value.find((entry: any) => entry.id === item.id)
    if (record?.recordId) {
        router.push(`/assessments/result/${record.recordId}`)
        return
    }
    toast('暂未找到该测评的历史结果，请先完成一次测评')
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
    } catch (error: any) {
        records.value = []
    }
}

onMounted(() => {
    load()
    loadRecords()
})
</script>

<style scoped>
.notice-bar {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 14px 20px;
    border-radius: 14px;
    background: var(--brand-soft);
    color: var(--deep);
    font-size: 12px;
    line-height: 1.6;
    margin-bottom: 20px;
}

.notice-bar .app-icon {
    margin-top: 1px;
}

.two-col {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 356px;
    gap: 20px;
    align-items: flex-start;
}

.list-col,
.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.list-card {
    padding: 8px 20px;
    border-radius: 18px;
}

.skeleton-row {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 20px 0;
    border-bottom: 1px solid var(--line-2);
}

.skeleton-row:last-child {
    border-bottom: none;
}

.skeleton-main {
    flex: 1;
}

.assessment-card {
    padding: 20px 24px;
    border-radius: 18px;
    transition: border-color 0.15s;
}

.assessment-card:hover {
    border-color: var(--muted-2);
}

.assessment-body {
    display: flex;
    align-items: flex-start;
    gap: 20px;
}

.assessment-cover {
    width: 48px;
    height: 48px;
    border-radius: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.assessment-info {
    flex: 1;
    min-width: 0;
}

.assessment-info h3 {
    font-size: 17px;
    font-weight: 600;
    line-height: 1.4;
}

.assessment-desc {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.meta-row {
    display: flex;
    align-items: center;
    gap: 20px;
    margin-top: 12px;
    flex-wrap: wrap;
}

.meta-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.assessment-actions {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    justify-content: space-between;
    gap: 14px;
    flex-shrink: 0;
}

.last-score {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 1px;
}

.last-score span {
    color: var(--muted);
    font-size: 11px;
}

.last-score strong {
    font-size: 20px;
    font-weight: 600;
    line-height: 1.3;
}

.last-score em {
    color: var(--brand);
    font-size: 11px;
    font-style: normal;
}

.small-btn {
    height: 32px;
    padding: 0 14px;
    font-size: 12px;
    border-radius: 9px;
}

.latest-card,
.notice-card,
.recommend-card {
    padding: 20px;
    border-radius: 18px;
}

.card-heading {
    font-size: 13px;
    font-weight: 600;
}

.latest-body {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 20px 0 16px;
}

.latest-score {
    width: 92px;
    height: 92px;
    border-radius: 999px;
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
    line-height: 1.2;
    color: var(--brand);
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
    height: 24px;
    padding: 0 10px;
    font-size: 11px;
}

.latest-info p {
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.5;
}

.latest-btn {
    height: 34px;
    font-size: 12px;
}

.latest-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 28px 8px 12px;
    text-align: center;
}

.latest-empty p {
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.notice-item {
    display: flex;
    align-items: flex-start;
    gap: 8px;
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
    background: var(--fill-2);
}

.recommend-card p {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.recommend-card .link {
    margin-top: 12px;
    font-weight: 600;
}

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

@media (max-width: 1280px) {
    .two-col {
        grid-template-columns: minmax(0, 1fr) 300px;
    }
}

@media (max-width: 1100px) {
    .two-col {
        grid-template-columns: 1fr;
    }
}
</style>

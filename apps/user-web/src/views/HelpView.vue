<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">帮助与客服</h1>
                <div class="page-sub">
                    <span>自助查询常见问题，或转接人工客服</span>
                    <span class="dot-sep" />
                    <span>服务时间 09:00 - 22:00</span>
                </div>
            </div>
            <div class="help-search">
                <AppIcon name="search" :size="15" class="muted" />
                <input v-model="keyword" class="search-input" placeholder="搜索问题关键词，如「退款」「取消预约」" />
                <button v-if="keyword" class="clear-btn" @click="keyword = ''">
                    <AppIcon name="close" :size="13" class="muted" />
                </button>
            </div>
        </div>

        <div class="help-grid">
            <aside class="left-col">
                <section class="card category-card">
                    <p class="side-label">问题分类</p>
                    <button class="category-item" :class="{ active: activeCategory === '' }" @click="activeCategory = ''">
                        <span class="row gap-10">
                            <AppIcon name="list" :size="16" />
                            <span>全部问题</span>
                        </span>
                        <span class="category-count">{{ faqs.length }}</span>
                    </button>
                    <button
                        v-for="category in categories"
                        :key="category.name"
                        class="category-item"
                        :class="{ active: activeCategory === category.name }"
                        @click="activeCategory = category.name"
                    >
                        <span class="row gap-10">
                            <AppIcon :name="iconOf(category.name)" :size="16" />
                            <span>{{ category.name }}</span>
                        </span>
                        <span class="category-count">{{ category.count }}</span>
                    </button>
                </section>

                <section class="card support-card">
                    <div class="row gap-8">
                        <AppIcon name="headset" :size="14" class="brand-text" />
                        <strong class="side-title">在线客服</strong>
                    </div>
                    <div class="support-status">
                        <span class="online-dot" />
                        <span>在线 · 平均响应 2 分钟</span>
                    </div>
                    <button class="btn btn-primary btn-block support-btn" @click="contactSupport">立即咨询</button>
                    <p class="support-note">非服务时间可提交反馈，我们会在次日 09:00 前回复。</p>
                </section>
            </aside>

            <main class="main-col">
                <div v-if="loading" class="card faq-card">
                    <div v-for="index in 5" :key="index" class="skeleton" style="height: 18px; margin-bottom: 18px" />
                </div>

                <section v-else class="card faq-card">
                    <div class="between faq-head">
                        <strong class="faq-title">常见问题</strong>
                        <span class="muted-2" style="font-size: 11px">点击展开答案</span>
                    </div>

                    <div v-if="groups.length === 0" class="empty">
                        <AppIcon name="search" :size="26" class="muted-2" />
                        <span>未找到相关问题，试试更换关键词，或直接联系客服</span>
                        <button class="btn btn-soft" @click="contactSupport">联系客服</button>
                    </div>

                    <div v-for="group in groups" :key="group.category" class="faq-group">
                        <div class="group-label">
                            <span>{{ group.category }}</span>
                            <span class="group-count">{{ group.items.length }}</span>
                        </div>
                        <div v-for="(faq, index) in group.items" :key="faq.id" class="faq-item">
                            <button class="faq-question" @click="toggleFaq(faq.id)">
                                <span class="faq-index" :class="{ open: opened.has(faq.id) }">{{ index + 1 }}</span>
                                <span class="faq-text">{{ faq.question }}</span>
                                <AppIcon :name="opened.has(faq.id) ? 'up' : 'down'" :size="15" class="muted" />
                            </button>
                            <div v-if="opened.has(faq.id)" class="faq-answer">{{ faq.answer }}</div>
                        </div>
                    </div>
                </section>

                <section class="card feedback-card">
                    <div class="feedback-head">
                        <div>
                            <strong class="faq-title">意见反馈</strong>
                            <p class="feedback-sub">没有找到答案？把你的问题告诉我们，提交后会生成工单号。</p>
                        </div>
                        <span class="tag tag-gray">内部处理</span>
                    </div>

                    <div class="feedback-form">
                        <div class="form-row">
                            <div class="form-field">
                                <label class="field-label">反馈类型</label>
                                <select v-model="feedbackType" class="input">
                                    <option value="功能建议">功能建议</option>
                                    <option value="内容纠错">内容纠错</option>
                                    <option value="体验问题">体验问题</option>
                                    <option value="其他">其他</option>
                                </select>
                            </div>
                            <div class="form-field">
                                <label class="field-label">联系方式（选填）</label>
                                <input v-model="contact" class="input" placeholder="手机号或邮箱，便于回访" />
                            </div>
                        </div>
                        <div class="form-field">
                            <label class="field-label">问题描述</label>
                            <textarea
                                v-model="feedbackText"
                                class="input"
                                rows="4"
                                maxlength="500"
                                placeholder="请描述你遇到的问题或建议，越具体越有助于我们处理…"
                            />
                            <span class="form-tip">{{ feedbackText.length }}/500</span>
                        </div>
                        <div class="feedback-actions">
                            <span class="muted" style="font-size: 11px">我们会在 1 个工作日内通过站内消息回复</span>
                            <button class="btn btn-primary" :disabled="submitting" @click="submitFeedback">
                                {{ submitting ? '提交中…' : '提交反馈' }}
                            </button>
                        </div>
                    </div>
                </section>
            </main>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const faqs = ref<any[]>([])
const loading = ref(true)
const activeCategory = ref('')
const keyword = ref('')
const opened = ref<Set<number>>(new Set())

const feedbackType = ref('功能建议')
const feedbackText = ref('')
const contact = ref('')
const submitting = ref(false)

const categories = computed(() => {
    const map: Record<string, number> = {}
    faqs.value.forEach((faq) => {
        const key = faq.category || '其他'
        map[key] = (map[key] || 0) + 1
    })
    return Object.keys(map).map((name) => ({ name, count: map[name] }))
})

const filtered = computed(() => {
    const word = keyword.value.trim().toLowerCase()
    return faqs.value.filter((faq) => {
        if (activeCategory.value && faq.category !== activeCategory.value) return false
        if (!word) return true
        return `${faq.question || ''} ${faq.answer || ''}`.toLowerCase().includes(word)
    })
})

const groups = computed(() => {
    const map: Record<string, any[]> = {}
    filtered.value.forEach((faq) => {
        const key = faq.category || '其他'
        if (!map[key]) map[key] = []
        map[key].push(faq)
    })
    return Object.keys(map).map((category) => ({
        category,
        items: [...map[category]].sort((a, b) => (a.sort || 0) - (b.sort || 0))
    }))
})

function iconOf(category: string) {
    if (category === '账号相关') return 'user'
    if (category === '睡眠记录') return 'moon'
    if (category === '会员与订单') return 'package'
    if (category === '预约咨询') return 'calendar'
    if (category === '内容播放') return 'headphone'
    return 'folder'
}

function toggleFaq(id: number) {
    if (opened.value.has(id)) {
        opened.value.delete(id)
    } else {
        opened.value.add(id)
    }
}

function contactSupport() {
    toast('客服将在工作时间内回复')
}

function submitFeedback() {
    if (!feedbackText.value.trim()) {
        toast('请先填写问题描述')
        return
    }
    submitting.value = true
    window.setTimeout(() => {
        const ticket = `FB${Date.now().toString().slice(-8)}`
        toast.success(`反馈已提交，工单号 ${ticket}，我们会尽快处理`)
        feedbackText.value = ''
        contact.value = ''
        feedbackType.value = '功能建议'
        submitting.value = false
    }, 300)
}

async function load() {
    loading.value = true
    try {
        const data: any = await contentApi.faqs()
        faqs.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.page-head {
    align-items: center;
}

.help-search {
    width: 360px;
    height: 36px;
    padding: 0 12px;
    border-radius: 10px;
    background: var(--card);
    border: 1px solid var(--line);
    display: flex;
    align-items: center;
    gap: 8px;
}

.search-input {
    flex: 1;
    min-width: 0;
    border: none;
    outline: none;
    background: transparent;
    font-size: 13px;
}

.search-input::placeholder {
    color: var(--muted-2);
}

.clear-btn {
    display: flex;
    align-items: center;
}

.help-grid {
    display: grid;
    grid-template-columns: 260px minmax(0, 1fr);
    gap: 20px;
    align-items: start;
}

.left-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.category-card {
    padding: 17px 12px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.side-label {
    padding: 0 8px 4px;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.1em;
}

.category-item {
    width: 100%;
    height: 40px;
    padding: 0 12px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--ink-2);
    font-size: 13px;
    transition: background 0.15s, color 0.15s;
}

.category-item:hover {
    background: var(--fill-2);
}

.category-item.active {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.category-count {
    color: var(--muted-2);
    font-size: 10px;
}

.category-item.active .category-count {
    color: var(--brand);
}

.support-card {
    padding: 16px;
    border-radius: 18px;
    background: var(--fill-2);
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.side-title {
    font-size: 12px;
    font-weight: 600;
}

.support-status {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.online-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: var(--success);
}

.support-btn {
    margin-top: 4px;
    height: 32px;
    font-size: 11px;
}

.support-note {
    color: var(--muted);
    font-size: 10px;
    line-height: 1.6;
}

.main-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.faq-card {
    padding: 22px 26px;
    border-radius: 18px;
}

.faq-head {
    padding-bottom: 4px;
}

.faq-title {
    font-size: 15px;
    font-weight: 600;
}

.faq-group {
    margin-top: 10px;
}

.group-label {
    padding: 12px 0 6px;
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.04em;
}

.group-count {
    height: 16px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 9px;
    display: inline-flex;
    align-items: center;
}

.faq-item {
    border-top: 1px solid var(--line-2);
}

.faq-question {
    width: 100%;
    padding: 15px 0;
    display: flex;
    align-items: center;
    gap: 12px;
    text-align: left;
}

.faq-index {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.faq-index.open {
    background: var(--brand-soft);
    color: var(--brand);
}

.faq-text {
    flex: 1;
    font-size: 13px;
    font-weight: 600;
    color: var(--ink);
}

.faq-answer {
    margin: 0 0 16px 32px;
    padding: 12px 16px;
    border-radius: 10px;
    background: var(--fill-2);
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.85;
}

.feedback-card {
    padding: 22px 26px;
    border-radius: 18px;
}

.feedback-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    padding-bottom: 16px;
    border-bottom: 1px solid var(--line-2);
}

.feedback-sub {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
}

.feedback-form {
    padding-top: 16px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.form-row {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
}

.form-field {
    position: relative;
    display: flex;
    flex-direction: column;
}

.form-tip {
    position: absolute;
    right: 12px;
    bottom: 10px;
    color: var(--muted-2);
    font-size: 10px;
}

.feedback-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

@media (max-width: 1280px) {
    .help-grid {
        grid-template-columns: 220px minmax(0, 1fr);
    }

    .help-search {
        width: 300px;
    }
}
</style>

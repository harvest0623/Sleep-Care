<template>
    <div class="page">
        <div class="article-top">
            <button class="back-link" @click="router.push('/articles')">
                <AppIcon name="left" :size="16" />返回睡眠知识
            </button>
            <div class="row gap-12">
                <button class="btn btn-ghost" :class="{ favorited }" @click="toggleFavorite">
                    <AppIcon name="heart" :size="15" />{{ favorited ? '已收藏' : '收藏' }}
                </button>
                <button class="btn btn-ghost" @click="share">
                    <AppIcon name="share" :size="15" />分享
                </button>
            </div>
        </div>

        <div v-if="loading" class="article-grid">
            <div class="card article-card">
                <div class="skeleton" style="width: 90px; height: 20px" />
                <div class="skeleton" style="width: 78%; height: 32px; margin-top: 16px" />
                <div class="skeleton" style="width: 55%; height: 12px; margin-top: 16px" />
                <div class="skeleton" style="height: 280px; margin-top: 24px; border-radius: 16px" />
                <div class="skeleton" style="height: 12px; margin-top: 24px" />
                <div class="skeleton" style="height: 12px; margin-top: 10px" />
                <div class="skeleton" style="height: 12px; width: 70%; margin-top: 10px" />
            </div>
            <div class="side-col">
                <div class="card side-card">
                    <div class="skeleton" style="height: 44px; border-radius: 12px" />
                </div>
            </div>
        </div>

        <div v-else-if="!article" class="card empty-state">
            <AppIcon name="book" :size="30" class="muted-2" />
            <span>内容加载失败，请稍后重试</span>
            <button class="btn btn-soft" @click="load">重新加载</button>
        </div>

        <div v-else class="article-grid">
            <article class="card article-card">
                <div class="row gap-8">
                    <span class="tag">{{ article.category }}</span>
                    <span class="meta-text"><AppIcon name="clock" :size="11" />{{ article.readMinutes }} 分钟阅读</span>
                </div>

                <h1 class="article-title">{{ article.title }}</h1>

                <div class="author-row">
                    <div class="row gap-12">
                        <span class="avatar author-avatar">{{ (article.author || '夜').slice(0, 1) }}</span>
                        <div class="stack gap-2">
                            <strong class="author-name">{{ article.author }}</strong>
                            <span class="meta-text">{{ formatDate(article.publishedAt) }} · {{ formatNumber(article.viewCount) }} 阅读</span>
                        </div>
                    </div>
                    <button class="follow-btn" @click="toast('已关注夜栖睡眠研究院，新文章会第一时间通知你')">关注</button>
                </div>

                <div class="cover-block" :style="{ background: article.coverColor }">
                    <AppIcon name="book" :size="34" />
                    <span class="cover-caption">NIGHTNEST · SLEEP KNOWLEDGE</span>
                </div>

                <div class="article-body" v-html="renderedContent" />

                <div class="article-actions">
                    <div class="row gap-12">
                        <button class="pill-btn" :class="{ favorited }" @click="toggleFavorite">
                            <AppIcon name="heart" :size="16" />{{ favorited ? '已收藏' : '收藏文章' }}
                        </button>
                        <button class="pill-btn" @click="share">
                            <AppIcon name="share" :size="16" />分享
                        </button>
                    </div>
                    <span class="meta-text">内容仅供睡眠健康科普参考，不构成医疗建议</span>
                </div>
            </article>

            <aside class="side-col">
                <section class="card side-card">
                    <strong class="side-title">关于作者</strong>
                    <div class="row gap-12" style="margin-top: 12px">
                        <span class="avatar side-avatar">{{ (article.author || '夜').slice(0, 1) }}</span>
                        <div class="stack gap-2">
                            <strong class="side-name">{{ article.author }}</strong>
                            <span class="meta-text">持续输出可验证的睡眠知识</span>
                        </div>
                    </div>
                    <p class="side-desc">由睡眠医学与心理学背景的研究者组成，专注把复杂的睡眠机制讲清楚、可执行。</p>
                    <button class="btn btn-soft btn-block" style="height: 32px; font-size: 12px" @click="toast('已关注作者')">
                        关注作者
                    </button>
                </section>

                <section class="card side-card">
                    <div class="between">
                        <strong class="side-title">继续阅读</strong>
                        <button class="link" @click="router.push('/articles')">全部<AppIcon name="right" :size="13" /></button>
                    </div>
                    <div v-if="related.length === 0" class="side-empty">暂无相关文章</div>
                    <button
                        v-for="item in related"
                        :key="item.id"
                        class="related-row"
                        @click="router.push(`/articles/${item.id}`)"
                    >
                        <span class="related-cover" :style="{ background: item.coverColor }">
                            <AppIcon name="book" :size="16" />
                        </span>
                        <span class="related-info">
                            <strong>{{ item.title }}</strong>
                            <span>{{ item.category }} · {{ item.readMinutes }} 分钟</span>
                        </span>
                    </button>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const article = ref<any>(null)
const loading = ref(true)
const favorited = ref(false)
const related = ref<any[]>([])

function escapeHtml(value: string) {
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;')
}

function renderInline(value: string) {
    return escapeHtml(value).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
}

function renderMarkdown(source: string) {
    const lines = String(source || '').split(/\r?\n/)
    const blocks: string[] = []
    let listItems: string[] = []

    const flushList = () => {
        if (listItems.length) {
            blocks.push(`<ul>${listItems.map((item) => `<li>${item}</li>`).join('')}</ul>`)
            listItems = []
        }
    }

    lines.forEach((raw) => {
        const line = raw.trim()
        if (!line) {
            flushList()
            return
        }
        if (line.startsWith('### ')) {
            flushList()
            blocks.push(`<h3>${renderInline(line.slice(4))}</h3>`)
            return
        }
        if (line.startsWith('## ')) {
            flushList()
            blocks.push(`<h3>${renderInline(line.slice(3))}</h3>`)
            return
        }
        if (line.startsWith('# ')) {
            flushList()
            blocks.push(`<h3>${renderInline(line.slice(2))}</h3>`)
            return
        }
        if (line.startsWith('- ')) {
            listItems.push(renderInline(line.slice(2)))
            return
        }
        flushList()
        blocks.push(`<p>${renderInline(line)}</p>`)
    })
    flushList()
    return blocks.join('')
}

const renderedContent = computed(() => renderMarkdown(article.value?.content || ''))

function formatDate(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function formatNumber(value: number) {
    return (value || 0).toLocaleString('zh-CN')
}

async function toggleFavorite() {
    if (!article.value) return
    try {
        const data: any = await contentApi.toggleFavorite('article', Number(article.value.id))
        favorited.value = typeof data?.favorited === 'boolean' ? data.favorited : !favorited.value
        toast.success(favorited.value ? '已加入收藏' : '已取消收藏')
    } catch (error: any) {
        toast.error(error.message)
    }
}

function share() {
    const url = window.location.href
    if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => toast.success('文章链接已复制')).catch(() => toast(url))
    } else {
        toast(url)
    }
}

async function load() {
    loading.value = true
    try {
        const data: any = await contentApi.article(String(route.params.id))
        article.value = data || null
        favorited.value = Boolean(data?.favorited)
        related.value = Array.isArray(data?.related) ? data.related : []
    } catch (error: any) {
        article.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.article-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 20px;
}

.back-link {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 32px;
    padding: 0 12px;
    border-radius: 9px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.back-link:hover {
    background: var(--fill-2);
}

.btn.favorited {
    color: var(--brand);
    border-color: var(--brand);
    background: var(--brand-soft);
}

.article-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 20px;
    align-items: start;
}

.article-card {
    padding: 33px 41px;
    border-radius: 18px;
    min-width: 0;
}

.meta-text {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--muted);
    font-size: 11px;
}

.article-title {
    margin-top: 14px;
    font-size: 30px;
    font-weight: 600;
    line-height: 1.42;
    letter-spacing: -0.02em;
}

.author-row {
    margin-top: 20px;
    padding-bottom: 20px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    border-bottom: 1px solid var(--line-2);
}

.author-avatar {
    width: 36px;
    height: 36px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 12px;
}

.author-name {
    font-size: 13px;
    font-weight: 600;
}

.stack {
    display: flex;
    flex-direction: column;
}

.follow-btn {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--ink);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.cover-block {
    margin-top: 20px;
    height: 280px;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    color: rgba(255, 255, 255, 0.92);
}

.cover-caption {
    font-size: 11px;
    letter-spacing: 0.2em;
    opacity: 0.7;
}

.article-body {
    margin-top: 24px;
    color: var(--ink);
    font-size: 15px;
    line-height: 2;
}

.article-body :deep(h3) {
    margin: 26px 0 12px;
    font-size: 19px;
    font-weight: 600;
    line-height: 1.5;
}

.article-body :deep(p) {
    margin: 12px 0;
}

.article-body :deep(strong) {
    font-weight: 600;
}

.article-body :deep(ul) {
    margin: 12px 0;
    padding-left: 20px;
    list-style: disc;
}

.article-body :deep(li) {
    margin: 8px 0;
    line-height: 1.9;
}

.article-actions {
    margin-top: 28px;
    padding-top: 20px;
    border-top: 1px solid var(--line-2);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.pill-btn {
    height: 36px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--ink);
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 8px;
}

.pill-btn:hover {
    background: var(--brand-soft);
    color: var(--brand);
}

.pill-btn.favorited {
    background: var(--brand-soft);
    color: var(--brand);
}

.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.side-card {
    padding: 20px;
    border-radius: 18px;
}

.side-title {
    font-size: 13px;
    font-weight: 600;
}

.side-avatar {
    width: 44px;
    height: 44px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 15px;
}

.side-name {
    font-size: 13px;
    font-weight: 600;
}

.side-desc {
    margin: 10px 0 12px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.75;
}

.related-row {
    width: 100%;
    display: flex;
    gap: 12px;
    align-items: center;
    padding: 10px 0;
    text-align: left;
    border-top: 1px solid var(--line-2);
}

.related-row:first-of-type {
    margin-top: 8px;
}

.related-row:hover strong {
    color: var(--brand);
}

.related-cover {
    width: 48px;
    height: 48px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    flex-shrink: 0;
}

.related-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.related-info strong {
    font-size: 12px;
    font-weight: 600;
    line-height: 1.55;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.related-info span {
    color: var(--muted);
    font-size: 10px;
}

.side-empty {
    padding: 16px 0;
    color: var(--muted-2);
    font-size: 11px;
    text-align: center;
}

.empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    padding: 80px 0;
    color: var(--muted);
    font-size: 13px;
}

@media (max-width: 1360px) {
    .article-grid {
        grid-template-columns: minmax(0, 1fr) 300px;
    }

    .article-card {
        padding: 28px 32px;
    }
}
</style>

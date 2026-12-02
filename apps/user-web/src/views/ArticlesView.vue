<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">睡眠知识</h1>
                <div class="page-sub">
                    <span>由夜栖睡眠研究院撰写 · 共 {{ articles.length }} 篇科普内容</span>
                </div>
            </div>
            <div class="article-search">
                <AppIcon name="search" :size="15" class="muted" />
                <input v-model="keyword" class="search-input" placeholder="搜索文章、作者与关键词" />
                <button v-if="keyword" class="clear-btn" @click="keyword = ''">
                    <AppIcon name="close" :size="13" class="muted" />
                </button>
            </div>
        </div>

        <div class="article-grid">
            <aside class="left-col">
                <section class="card category-card">
                    <p class="side-label">分类</p>
                    <button class="category-item" :class="{ active: activeCategory === '' }" @click="activeCategory = ''">
                        <span class="row gap-10">
                            <AppIcon name="list" :size="15" />
                            <span>全部</span>
                        </span>
                        <span class="category-count">{{ articles.length }}</span>
                    </button>
                    <button
                        v-for="category in categories"
                        :key="category.name"
                        class="category-item"
                        :class="{ active: activeCategory === category.name }"
                        @click="activeCategory = category.name"
                    >
                        <span class="row gap-10">
                            <AppIcon name="book" :size="15" />
                            <span>{{ category.name }}</span>
                        </span>
                        <span class="category-count">{{ category.count }}</span>
                    </button>
                </section>

                <section class="card tag-card">
                    <p class="side-label">热门标签</p>
                    <div class="tag-wrap">
                        <button v-for="tag in hotTags" :key="tag" class="hot-tag" @click="keyword = tag"># {{ tag }}</button>
                    </div>
                </section>
            </aside>

            <main class="main-col">
                <div v-if="loading" class="stack gap-16">
                    <div class="card featured-card">
                        <div class="skeleton" style="height: 220px; border-radius: 18px 18px 0 0" />
                        <div style="padding: 20px 24px">
                            <div class="skeleton" style="height: 12px; width: 90px" />
                            <div class="skeleton" style="height: 20px; width: 60%; margin-top: 14px" />
                            <div class="skeleton" style="height: 12px; margin-top: 12px" />
                        </div>
                    </div>
                </div>

                <div v-else-if="filtered.length === 0" class="card empty">
                    <AppIcon name="book" :size="30" class="muted-2" />
                    <span>{{ keyword ? '没有找到相关文章，换个关键词试试' : '该分类下暂无文章' }}</span>
                </div>

                <template v-else>
                    <button class="card featured-card" @click="openArticle(featured)">
                        <div class="featured-cover" :style="{ background: featured.coverColor }">
                            <AppIcon name="book" :size="30" />
                            <span class="cover-text">NIGHTNEST · 睡眠知识</span>
                        </div>
                        <div class="featured-body">
                            <div class="row gap-8 meta-row">
                                <span class="tag">{{ featured.category }}</span>
                                <span class="meta-text"><AppIcon name="clock" :size="11" />{{ featured.readMinutes }} 分钟阅读</span>
                                <span class="tag tag-warn">最新发布</span>
                            </div>
                            <h2 class="featured-title">{{ featured.title }}</h2>
                            <p class="featured-summary">{{ featured.summary }}</p>
                            <div class="between featured-foot">
                                <div class="row gap-8">
                                    <span class="avatar author-avatar">{{ (featured.author || '夜').slice(0, 1) }}</span>
                                    <span class="meta-text">{{ featured.author }} · {{ formatDate(featured.publishedAt) }}</span>
                                </div>
                                <div class="row gap-16">
                                    <span class="meta-text"><AppIcon name="chart" :size="11" />{{ formatNumber(featured.viewCount) }} 阅读</span>
                                </div>
                            </div>
                        </div>
                    </button>

                    <div class="card-grid">
                        <button v-for="article in rest" :key="article.id" class="card article-card" @click="openArticle(article)">
                            <div class="article-cover" :style="{ background: article.coverColor }">
                                <AppIcon name="book" :size="22" />
                            </div>
                            <div class="article-body">
                                <div class="row gap-8">
                                    <span class="tag tag-gray">{{ article.category }}</span>
                                    <span class="meta-text">{{ article.readMinutes }} 分钟</span>
                                </div>
                                <h3 class="article-title">{{ article.title }}</h3>
                                <p class="article-summary">{{ article.summary }}</p>
                                <div class="article-foot">
                                    <span class="meta-text">{{ article.author }}</span>
                                    <span class="meta-text"><AppIcon name="chart" :size="10" />{{ formatNumber(article.viewCount) }}</span>
                                </div>
                                <span class="article-date">{{ formatDate(article.publishedAt) }}</span>
                            </div>
                        </button>
                    </div>
                </template>
            </main>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const articles = ref<any[]>([])
const activeCategory = ref('')
const keyword = ref('')
const loading = ref(true)
const categoryNames = ref<string[]>([])

const hotTags = ['深睡', '蓝光', '咖啡因', '早醒']

const categories = computed(() => {
    const map: Record<string, number> = {}
    articles.value.forEach((article) => {
        const key = article.category || '其他'
        map[key] = (map[key] || 0) + 1
    })
    const names = new Set<string>([...categoryNames.value, ...Object.keys(map)])
    return Array.from(names).map((name) => ({ name, count: map[name] || 0 }))
})

const filtered = computed(() => {
    const word = keyword.value.trim().toLowerCase()
    return articles.value.filter((article) => {
        if (activeCategory.value && article.category !== activeCategory.value) return false
        if (!word) return true
        return `${article.title || ''} ${article.summary || ''} ${article.author || ''} ${article.category || ''}`
            .toLowerCase()
            .includes(word)
    })
})

const featured = computed(() => filtered.value[0] || {})
const rest = computed(() => filtered.value.slice(1))

function formatDate(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function formatNumber(value: number) {
    return (value || 0).toLocaleString('zh-CN')
}

function openArticle(article: any) {
    if (!article?.id) return
    router.push(`/articles/${article.id}`)
}

async function load() {
    loading.value = true
    try {
        const [list, cats] = await Promise.all([
            contentApi.articles(),
            contentApi.articleCategories().catch(() => [])
        ])
        articles.value = Array.isArray(list) ? list : []
        categoryNames.value = Array.isArray(cats)
            ? cats.map((item: any) => (typeof item === 'string' ? item : item.name || item.category)).filter(Boolean)
            : []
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

.article-search {
    width: 320px;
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

.article-grid {
    display: grid;
    grid-template-columns: 220px minmax(0, 1fr);
    gap: 20px;
    align-items: start;
}

.left-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.category-card,
.tag-card {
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
    height: 36px;
    padding: 0 12px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    color: var(--ink-2);
    font-size: 12px;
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

.tag-wrap {
    padding: 4px 8px 0;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.hot-tag {
    height: 28px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--bg);
    color: var(--brand);
    font-size: 11px;
}

.hot-tag:hover {
    background: var(--brand-soft);
}

.main-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.stack {
    display: flex;
    flex-direction: column;
}

.featured-card {
    border-radius: 18px;
    overflow: hidden;
    text-align: left;
    transition: border-color 0.15s, transform 0.15s;
}

.featured-card:hover {
    border-color: var(--brand);
    transform: translateY(-1px);
}

.featured-cover {
    height: 220px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
    color: rgba(255, 255, 255, 0.92);
}

.cover-text {
    font-size: 11px;
    letter-spacing: 0.18em;
    opacity: 0.7;
}

.featured-body {
    padding: 20px 24px;
}

.meta-row {
    align-items: center;
}

.meta-text {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--muted);
    font-size: 11px;
}

.featured-title {
    margin-top: 10px;
    font-size: 20px;
    font-weight: 600;
    line-height: 1.45;
    letter-spacing: -0.01em;
}

.featured-summary {
    margin-top: 8px;
    color: var(--muted);
    font-size: 13px;
    line-height: 1.7;
}

.featured-foot {
    margin-top: 16px;
}

.author-avatar {
    width: 28px;
    height: 28px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 10px;
}

.card-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
}

.article-card {
    border-radius: 16px;
    overflow: hidden;
    text-align: left;
    display: flex;
    flex-direction: column;
    transition: border-color 0.15s, transform 0.15s;
}

.article-card:hover {
    border-color: var(--brand);
    transform: translateY(-1px);
}

.article-cover {
    height: 116px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.article-body {
    padding: 14px 16px 16px;
    display: flex;
    flex-direction: column;
    min-height: 158px;
}

.article-title {
    margin-top: 8px;
    font-size: 14px;
    font-weight: 600;
    line-height: 1.5;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.article-summary {
    margin-top: 6px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.7;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.article-foot {
    margin-top: auto;
    padding-top: 12px;
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.article-date {
    margin-top: 4px;
    color: var(--muted-2);
    font-size: 10px;
}

@media (max-width: 1360px) {
    .grid-3,
    .card-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .article-search {
        width: 260px;
    }
}
</style>

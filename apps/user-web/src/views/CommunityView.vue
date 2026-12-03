<template>
    <div class="page community-page">
        <div class="page-head">
            <div>
                <h1 class="page-title">睡前社区</h1>
                <div class="page-sub">
                    <span>{{ posts.length }} 条动态</span>
                    <span class="dot-sep" />
                    <span>友善表达 · 彼此陪伴的睡前提早空间</span>
                </div>
            </div>
            <div class="row gap-12">
                <div class="search-wrap">
                    <AppIcon name="search" :size="15" class="muted" />
                    <input v-model="keyword" class="search-input" placeholder="搜索动态、话题或用户" />
                    <button v-if="keyword" class="clear-btn" @click="keyword = ''">
                        <AppIcon name="close" :size="13" class="muted" />
                    </button>
                </div>
                <button class="btn btn-primary" @click="composeTip">
                    <AppIcon name="edit" :size="15" />发布动态
                </button>
            </div>
        </div>

        <div class="community-grid">
            <aside class="left-col">
                <section class="card side-card">
                    <p class="side-label">话题广场</p>
                    <button
                        class="topic-item"
                        :class="{ active: activeTopic === '' }"
                        @click="selectTopic('')"
                    >
                        <span class="topic-left">
                            <AppIcon name="grid" :size="15" />
                            <span>全部动态</span>
                        </span>
                        <span class="topic-count">{{ posts.length }}</span>
                    </button>
                    <button
                        v-for="topic in topics"
                        :key="topic"
                        class="topic-item"
                        :class="{ active: activeTopic === topic }"
                        @click="selectTopic(topic)"
                    >
                        <span class="topic-left">
                            <AppIcon name="community" :size="15" />
                            <span>{{ topic }}</span>
                        </span>
                        <span class="topic-count">{{ topicCounts[topic] || 0 }}</span>
                    </button>
                </section>

                <section class="card covenant-card">
                    <div class="row gap-8">
                        <AppIcon name="shield" :size="14" class="muted" />
                        <strong class="covenant-title">社区公约</strong>
                    </div>
                    <p class="covenant-text">友善表达、不发布医疗建议、不讨论处方药。违规内容将被折叠处理。</p>
                </section>
            </aside>

            <main class="main-col">
                <section class="card compose-card" @click="composeTip">
                    <span class="avatar compose-avatar">夜</span>
                    <div class="compose-input">今晚睡得怎么样？说点什么…</div>
                    <span class="compose-tool"><AppIcon name="camera" :size="16" class="muted" /></span>
                    <span class="compose-tool"><AppIcon name="book" :size="16" class="muted" /></span>
                </section>

                <div v-if="loading" class="stack">
                    <div v-for="index in 3" :key="index" class="card post-card">
                        <div class="row gap-12">
                            <div class="skeleton" style="width: 40px; height: 40px; border-radius: 999px" />
                            <div class="stack gap-6" style="flex: 1">
                                <div class="skeleton" style="width: 130px; height: 12px" />
                                <div class="skeleton" style="width: 200px; height: 10px" />
                            </div>
                        </div>
                        <div class="skeleton" style="height: 12px; margin-top: 18px" />
                        <div class="skeleton" style="height: 12px; width: 72%; margin-top: 8px" />
                    </div>
                </div>

                <div v-else-if="filteredPosts.length === 0" class="card empty">
                    <AppIcon name="community" :size="30" class="muted-2" />
                    <span>{{ keyword ? '没有找到相关动态，换个关键词试试' : '这个话题还没有动态，来发第一条吧' }}</span>
                </div>

                <template v-else>
                    <article
                        v-for="post in filteredPosts"
                        :key="post.id"
                        class="card post-card"
                        @click="router.push(`/posts/${post.id}`)"
                    >
                        <header class="post-head">
                            <div class="row gap-12">
                                <span class="avatar author-avatar" :style="{ background: post.authorColor }">
                                    {{ (post.authorName || '夜').slice(0, 1) }}
                                </span>
                                <div class="author-info">
                                    <div class="row gap-8">
                                        <strong class="author-name">{{ post.authorName }}</strong>
                                        <span v-if="post.topic" class="tag">{{ post.topic }}</span>
                                    </div>
                                    <span class="post-time">{{ formatRelative(post.createdAt) }} · 来自「{{ post.topic || '睡前社区' }}」</span>
                                </div>
                            </div>
                            <button class="follow-btn" :class="{ done: followed.has(post.id) }" @click.stop="follow(post)">
                                {{ followed.has(post.id) ? '已关注' : '关注' }}
                            </button>
                        </header>

                        <p class="post-content">{{ post.content }}</p>

                        <div v-if="post.topic" class="post-topics">
                            <span class="topic-chip" @click.stop="selectTopic(post.topic)"># {{ post.topic }}</span>
                        </div>

                        <footer class="post-actions">
                            <div class="row gap-24">
                                <button class="action-btn" :class="{ liked: post.liked }" @click.stop="like(post)">
                                    <AppIcon name="heart" :size="16" />
                                    <span>{{ post.likeCount || 0 }}</span>
                                </button>
                                <button class="action-btn" @click.stop="router.push(`/posts/${post.id}`)">
                                    <AppIcon name="message" :size="16" />
                                    <span>{{ post.commentCount || 0 }}</span>
                                </button>
                                <button class="action-btn" @click.stop="share(post)">
                                    <AppIcon name="share" :size="16" />
                                    <span>分享</span>
                                </button>
                            </div>
                            <span class="more-dots"><AppIcon name="more" :size="16" /></span>
                        </footer>
                    </article>
                </template>
            </main>

            <aside class="right-col">
                <section class="card side-card">
                    <div class="row gap-8">
                        <AppIcon name="fire" :size="14" style="color: #FF9500" />
                        <strong class="side-title">活跃话题</strong>
                    </div>
                    <div class="rank-list">
                        <button
                            v-for="(topic, index) in rankingTopics"
                            :key="topic.name"
                            class="rank-row"
                            @click="selectTopic(topic.name)"
                        >
                            <span class="rank-left">
                                <span class="rank-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
                                <span class="rank-name"># {{ topic.name }}</span>
                            </span>
                            <span class="rank-count">{{ topic.count }}</span>
                        </button>
                        <p v-if="rankingTopics.length === 0" class="rank-empty">暂无话题数据</p>
                    </div>
                </section>

                <section class="card side-card sound-card">
                    <div class="between">
                        <strong class="side-title">推荐声音</strong>
                        <button class="link" @click="router.push('/sounds')">更多<AppIcon name="right" :size="13" /></button>
                    </div>
                    <button
                        v-for="sound in sounds"
                        :key="sound.id"
                        class="sound-row"
                        @click="router.push(`/player/${sound.id}?play=1`)"
                    >
                        <span class="sound-cover" :style="{ background: sound.coverColor }">
                            <AppIcon name="wave" :size="15" />
                        </span>
                        <span class="sound-info">
                            <strong>{{ sound.title }}</strong>
                            <span>{{ sound.category }} · {{ sound.durationLabel }}</span>
                        </span>
                        <AppIcon name="play" :size="15" class="play-mark" />
                    </button>
                    <p v-if="!loading && sounds.length === 0" class="rank-empty">暂无推荐声音</p>
                </section>

                <section class="card side-card tip-card">
                    <div class="row gap-8">
                        <AppIcon name="help" :size="14" class="muted-2" />
                        <strong class="side-title">社区提示</strong>
                    </div>
                    <p class="covenant-text">被屏蔽用户的内容不会在信息流中展示，且不会给出提示，保障浏览体验的连续性。</p>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { communityApi, contentApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const posts = ref<any[]>([])
const topics = ref<string[]>([])
const sounds = ref<any[]>([])
const activeTopic = ref('')
const keyword = ref('')
const loading = ref(true)
const followed = ref<Set<number>>(new Set())

const topicCounts = computed<Record<string, number>>(() => {
    const result: Record<string, number> = {}
    posts.value.forEach((post) => {
        if (!post.topic) return
        result[post.topic] = (result[post.topic] || 0) + 1
    })
    return result
})

const rankingTopics = computed(() =>
    Object.keys(topicCounts.value)
        .map((name) => ({ name, count: topicCounts.value[name] }))
        .sort((a, b) => b.count - a.count)
        .slice(0, 5)
)

const filteredPosts = computed(() => {
    const word = keyword.value.trim().toLowerCase()
    return posts.value.filter((post) => {
        if (activeTopic.value && post.topic !== activeTopic.value) return false
        if (!word) return true
        const text = `${post.authorName || ''} ${post.content || ''} ${post.topic || ''}`.toLowerCase()
        return text.includes(word)
    })
})

function formatRelative(value: string) {
    if (!value) return ''
    const time = new Date(value).getTime()
    if (Number.isNaN(time)) return value
    const diff = Date.now() - time
    const minutes = Math.floor(diff / 60000)
    if (minutes < 1) return '刚刚'
    if (minutes < 60) return `${minutes} 分钟前`
    const hours = Math.floor(minutes / 60)
    if (hours < 24) return `${hours} 小时前`
    const days = Math.floor(hours / 24)
    if (days < 7) return `${days} 天前`
    const date = new Date(time)
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日`
}

function selectTopic(topic: string) {
    activeTopic.value = activeTopic.value === topic ? '' : topic
}

function composeTip() {
    toast('发布前请先阅读社区公约，友善表达属于你的今晚')
}

function follow(post: any) {
    if (followed.value.has(post.id)) {
        followed.value.delete(post.id)
        toast(`已取消关注「${post.authorName}」`)
    } else {
        followed.value.add(post.id)
        toast.success(`已关注「${post.authorName}」`)
    }
}

async function like(post: any) {
    try {
        const data: any = await communityApi.like(post.id)
        if (data && typeof data.liked === 'boolean') {
            post.liked = data.liked
            post.likeCount = typeof data.likeCount === 'number' ? data.likeCount : (post.likeCount || 0) + (data.liked ? 1 : -1)
        } else {
            post.liked = !post.liked
            post.likeCount = Math.max(0, (post.likeCount || 0) + (post.liked ? 1 : -1))
        }
        toast.success(post.liked ? '已点赞' : '已取消点赞')
    } catch (error: any) {
        toast.error(error.message)
    }
}

function share(post: any) {
    const url = `${window.location.origin}/posts/${post.id}`
    if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => toast.success('动态链接已复制')).catch(() => toast(url))
    } else {
        toast(url)
    }
}

async function load() {
    loading.value = true
    try {
        const [postList, topicList, soundList] = await Promise.all([
            communityApi.posts(),
            communityApi.topics(),
            contentApi.sounds({ sort: 'hot' }).catch(() => [])
        ])
        posts.value = Array.isArray(postList) ? postList : []
        topics.value = Array.isArray(topicList) ? topicList : []
        sounds.value = (Array.isArray(soundList) ? soundList : []).slice(0, 3)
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

.search-wrap {
    width: 300px;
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

.community-grid {
    display: grid;
    grid-template-columns: 220px minmax(0, 1fr) 300px;
    gap: 20px;
    align-items: start;
}

.left-col,
.right-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.side-card {
    padding: 17px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.side-label {
    color: var(--muted);
    font-size: 12px;
    font-weight: 600;
    padding-bottom: 4px;
}

.topic-item {
    width: 100%;
    height: 36px;
    padding: 0 8px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--ink-2);
    font-size: 12px;
    gap: 8px;
}

.topic-item:hover {
    background: var(--fill-2);
}

.topic-item.active {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.topic-left {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
}

.topic-left span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.topic-count {
    color: var(--muted-2);
    font-size: 10px;
}

.topic-item.active .topic-count {
    color: var(--brand);
}

.covenant-card {
    padding: 17px;
    border-radius: 18px;
    background: var(--fill-2);
}

.covenant-title {
    font-size: 12px;
    font-weight: 600;
}

.covenant-text {
    margin-top: 8px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.7;
}

.main-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.compose-card {
    padding: 17px 21px;
    border-radius: 18px;
    display: flex;
    align-items: center;
    gap: 12px;
    cursor: pointer;
    transition: border-color 0.15s;
}

.compose-card:hover {
    border-color: var(--brand);
}

.compose-avatar {
    width: 36px;
    height: 36px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 12px;
}

.compose-input {
    flex: 1;
    height: 36px;
    padding: 0 14px;
    border-radius: 9px;
    background: var(--bg);
    color: var(--muted-2);
    font-size: 12px;
    display: flex;
    align-items: center;
}

.compose-tool {
    width: 36px;
    height: 36px;
    border-radius: 9px;
    background: var(--bg);
    display: flex;
    align-items: center;
    justify-content: center;
}

.stack {
    display: flex;
    flex-direction: column;
}

.post-card {
    padding: 21px;
    border-radius: 18px;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s;
}

.post-card:hover {
    border-color: var(--muted-2);
    transform: translateY(-1px);
}

.post-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
}

.author-avatar {
    width: 40px;
    height: 40px;
    font-size: 14px;
}

.author-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.author-name {
    font-size: 13px;
    font-weight: 600;
}

.post-time {
    color: var(--muted-2);
    font-size: 11px;
}

.follow-btn {
    height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--ink);
    font-size: 11px;
    flex-shrink: 0;
}

.follow-btn:hover {
    background: var(--brand-soft);
    color: var(--brand);
}

.follow-btn.done {
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.post-content {
    margin-top: 13px;
    color: var(--ink);
    font-size: 13px;
    line-height: 1.85;
    white-space: pre-wrap;
    word-break: break-word;
}

.post-topics {
    margin-top: 12px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.topic-chip {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--bg);
    color: var(--brand);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
}

.post-actions {
    margin-top: 16px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.action-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 12px;
    transition: color 0.15s;
}

.action-btn:hover {
    color: var(--ink);
}

.action-btn.liked {
    color: #FF6B6B;
}

.more-dots {
    color: var(--muted-2);
    display: flex;
}

.side-title {
    font-size: 13px;
    font-weight: 600;
}

.rank-list {
    margin-top: 8px;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.rank-row {
    width: 100%;
    padding: 7px 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    text-align: left;
}

.rank-row:hover .rank-name {
    color: var(--brand);
}

.rank-left {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
}

.rank-index {
    width: 14px;
    color: var(--muted);
    font-size: 12px;
    font-weight: 600;
    flex-shrink: 0;
}

.rank-index.top {
    color: var(--danger);
}

.rank-name {
    color: var(--ink-2);
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.rank-count {
    color: var(--muted-2);
    font-size: 10px;
    flex-shrink: 0;
}

.rank-empty {
    padding: 12px 0;
    color: var(--muted-2);
    font-size: 11px;
    text-align: center;
}

.sound-card {
    gap: 10px;
}

.sound-row {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    text-align: left;
    padding: 4px 0;
}

.sound-cover {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.sound-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.sound-info strong {
    font-size: 12px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.sound-info span {
    color: var(--muted);
    font-size: 10px;
}

.play-mark {
    color: var(--brand);
    flex-shrink: 0;
}

.tip-card {
    border-style: dashed;
    border-color: var(--muted-2);
    background: transparent;
}

@media (max-width: 1360px) {
    .community-grid {
        grid-template-columns: 200px minmax(0, 1fr) 260px;
    }

    .search-wrap {
        width: 240px;
    }
}
</style>

<template>
    <div class="page">
        <div class="detail-top">
            <div class="page-head" style="margin-bottom: 0">
                <div>
                    <h1 class="page-title">动态详情</h1>
                    <div class="page-sub">
                        <span>睡前社区</span>
                        <span class="dot-sep" />
                        <span>友善表达，说说你的经验</span>
                    </div>
                </div>
            </div>
            <button class="btn btn-ghost" @click="back">
                <AppIcon name="left" :size="15" />返回信息流
            </button>
        </div>

        <div v-if="loading" class="detail-grid">
            <div class="main-col">
                <div class="card post-card">
                    <div class="row gap-12">
                        <div class="skeleton" style="width: 44px; height: 44px; border-radius: 999px" />
                        <div class="stack gap-6" style="flex: 1">
                            <div class="skeleton" style="width: 140px; height: 12px" />
                            <div class="skeleton" style="width: 220px; height: 10px" />
                        </div>
                    </div>
                    <div class="skeleton" style="height: 12px; margin-top: 22px" />
                    <div class="skeleton" style="height: 12px; margin-top: 10px" />
                    <div class="skeleton" style="height: 12px; width: 60%; margin-top: 10px" />
                </div>
            </div>
            <div class="side-col">
                <div class="card side-card">
                    <div class="skeleton" style="height: 44px; border-radius: 12px" />
                    <div class="skeleton" style="height: 12px; margin-top: 16px" />
                </div>
            </div>
        </div>

        <div v-else-if="!post" class="card empty-state">
            <AppIcon name="community" :size="30" class="muted-2" />
            <span>动态不存在或已被作者删除</span>
            <button class="btn btn-soft" @click="back">返回信息流</button>
        </div>

        <div v-else class="detail-grid">
            <div class="main-col">
                <article class="card post-card">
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
                                <span class="post-time">{{ formatDate(post.createdAt) }} · 来自「{{ post.topic || '睡前社区' }}」</span>
                            </div>
                        </div>
                        <button class="follow-btn" :class="{ done: followed }" @click="follow">
                            {{ followed ? '已关注' : '关注' }}
                        </button>
                    </header>

                    <p class="post-content">{{ post.content }}</p>

                    <div v-if="post.topic" class="post-topics">
                        <span class="topic-chip"># {{ post.topic }}</span>
                    </div>

                    <footer class="post-actions">
                        <div class="row gap-32">
                            <button class="action-btn" :class="{ liked: post.liked }" @click="like">
                                <AppIcon name="heart" :size="18" />
                                <span>{{ post.likeCount || 0 }}</span>
                            </button>
                            <span class="action-btn static">
                                <AppIcon name="message" :size="18" />
                                <span>{{ post.commentCount || 0 }}</span>
                            </span>
                            <button class="action-btn" @click="share">
                                <AppIcon name="share" :size="18" />
                                <span>分享</span>
                            </button>
                        </div>
                        <span class="muted-2"><AppIcon name="more" :size="17" /></span>
                    </footer>
                </article>

                <section class="card comment-input-card">
                    <div class="input-row">
                        <span class="avatar me-avatar">夜</span>
                        <input
                            v-model="commentText"
                            class="comment-input"
                            placeholder="友善表达，说说你的经验…"
                            maxlength="300"
                            @keyup.enter="submitComment"
                        />
                        <button class="btn btn-primary send-btn" :disabled="sending || !commentText.trim()" @click="submitComment">
                            {{ sending ? '发送中' : '发送' }}
                        </button>
                    </div>
                    <span class="input-hint">{{ commentText.length }}/300 · 请勿在评论中发布医疗建议或处方信息</span>
                </section>

                <section class="card comments-card">
                    <div class="between comments-head">
                        <strong class="comments-title">全部评论 {{ comments.length }}</strong>
                        <span class="muted-2" style="font-size: 11px">按时间倒序</span>
                    </div>

                    <div v-if="comments.length === 0" class="empty" style="padding: 36px 0">
                        <AppIcon name="message" :size="26" class="muted-2" />
                        <span>还没有评论，来说第一句吧</span>
                    </div>

                    <div v-for="comment in comments" :key="comment.id" class="comment-item">
                        <span class="avatar comment-avatar" :style="{ background: comment.authorColor }">
                            {{ (comment.authorName || '夜').slice(0, 1) }}
                        </span>
                        <div class="comment-body">
                            <div class="row gap-8">
                                <strong class="comment-name">{{ comment.authorName }}</strong>
                                <span class="comment-time">{{ formatRelative(comment.createdAt) }}</span>
                            </div>
                            <p class="comment-content">{{ comment.content }}</p>
                            <div class="comment-actions">
                                <button class="mini-action" :class="{ liked: likedComments.has(comment.id) }" @click="likeComment(comment)">
                                    <AppIcon name="heart" :size="13" />
                                    <span>{{ likedComments.has(comment.id) ? '已赞' : '点赞' }}</span>
                                </button>
                                <button class="mini-action" @click="quote(comment)">
                                    <AppIcon name="message" :size="13" />
                                    <span>回复</span>
                                </button>
                            </div>
                        </div>
                    </div>
                </section>
            </div>

            <aside class="side-col">
                <section class="card side-card author-card">
                    <div class="between">
                        <div class="row gap-12">
                            <span class="avatar side-avatar" :style="{ background: post.authorColor }">
                                {{ (post.authorName || '夜').slice(0, 1) }}
                            </span>
                            <div class="stack gap-2">
                                <strong class="side-name">{{ post.authorName }}</strong>
                                <span class="muted" style="font-size: 11px">分享于睡前社区</span>
                            </div>
                        </div>
                        <button class="follow-btn small" :class="{ done: followed }" @click="follow">
                            {{ followed ? '已关注' : '关注' }}
                        </button>
                    </div>
                    <div class="author-stats">
                        <div class="stat-item">
                            <strong>{{ post.likeCount || 0 }}</strong>
                            <span>点赞</span>
                        </div>
                        <div class="stat-line" />
                        <div class="stat-item">
                            <strong>{{ comments.length }}</strong>
                            <span>评论</span>
                        </div>
                        <div class="stat-line" />
                        <div class="stat-item">
                            <strong>{{ (post.content || '').length }}</strong>
                            <span>字数</span>
                        </div>
                    </div>
                </section>

                <section class="card side-card">
                    <strong class="side-title">热议中</strong>
                    <div v-if="comments.length === 0" class="rank-empty">评论区还很安静</div>
                    <div v-for="(comment, index) in comments.slice(0, 2)" :key="comment.id" class="hot-row">
                        <span class="hot-index">{{ index + 1 }}</span>
                        <p class="hot-text">{{ comment.content }}</p>
                    </div>
                </section>

                <section class="card side-card">
                    <strong class="side-title">相关音频</strong>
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
                    <p v-if="sounds.length === 0" class="rank-empty">暂无相关音频</p>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { communityApi, contentApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const post = ref<any>(null)
const sounds = ref<any[]>([])
const loading = ref(true)
const sending = ref(false)
const commentText = ref('')
const followed = ref(false)
const likedComments = ref<Set<number>>(new Set())

const comments = computed<any[]>(() => {
    const list = Array.isArray(post.value?.comments) ? [...post.value.comments] : []
    return list
        .filter((item) => !item.deleted)
        .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
})

function formatDate(value: string) {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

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
    return formatDate(value).slice(0, 10)
}

function back() {
    router.push('/community')
}

function follow() {
    followed.value = !followed.value
    toast.success(followed.value ? `已关注「${post.value?.authorName}」` : '已取消关注')
}

async function like() {
    if (!post.value) return
    try {
        const data: any = await communityApi.like(post.value.id)
        if (data && typeof data.liked === 'boolean') {
            post.value.liked = data.liked
            post.value.likeCount = typeof data.likeCount === 'number'
                ? data.likeCount
                : Math.max(0, (post.value.likeCount || 0) + (data.liked ? 1 : -1))
        } else {
            post.value.liked = !post.value.liked
            post.value.likeCount = Math.max(0, (post.value.likeCount || 0) + (post.value.liked ? 1 : -1))
        }
        toast.success(post.value.liked ? '已点赞' : '已取消点赞')
    } catch (error: any) {
        toast.error(error.message)
    }
}

function likeComment(comment: any) {
    if (likedComments.value.has(comment.id)) {
        likedComments.value.delete(comment.id)
    } else {
        likedComments.value.add(comment.id)
    }
}

function quote(comment: any) {
    commentText.value = `回复 @${comment.authorName}：`
    toast(`正在回复 ${comment.authorName}`)
}

async function submitComment() {
    const content = commentText.value.trim()
    if (!content) {
        toast('先写点什么再发送吧')
        return
    }
    if (sending.value) return
    sending.value = true
    try {
        await communityApi.comment(String(route.params.id), content)
        commentText.value = ''
        toast.success('评论成功')
        await load(true)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        sending.value = false
    }
}

function share() {
    const url = window.location.href
    if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => toast.success('动态链接已复制')).catch(() => toast(url))
    } else {
        toast(url)
    }
}

async function load(silent = false) {
    if (!silent) loading.value = true
    try {
        const [detail, soundList] = await Promise.all([
            communityApi.post(String(route.params.id)),
            sounds.value.length ? Promise.resolve(sounds.value) : contentApi.sounds({ sort: 'hot' }).catch(() => [])
        ])
        post.value = detail || null
        if (Array.isArray(soundList)) sounds.value = soundList.slice(0, 2)
    } catch (error: any) {
        if (!silent) post.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(() => load())
</script>

<style scoped>
.detail-top {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 24px;
    margin-bottom: 24px;
}

.detail-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 20px;
    align-items: start;
}

.main-col,
.side-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;
}

.stack {
    display: flex;
    flex-direction: column;
}

.post-card {
    padding: 22px 26px;
    border-radius: 18px;
}

.post-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
}

.author-avatar {
    width: 44px;
    height: 44px;
    font-size: 15px;
}

.author-info {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.author-name {
    font-size: 14px;
    font-weight: 600;
}

.post-time {
    color: var(--muted-2);
    font-size: 11px;
}

.follow-btn {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--brand);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    flex-shrink: 0;
}

.follow-btn.done {
    background: var(--brand-soft);
    color: var(--brand);
}

.follow-btn.small {
    height: 28px;
    padding: 0 12px;
    font-size: 11px;
}

.post-content {
    margin-top: 18px;
    color: var(--ink);
    font-size: 14px;
    line-height: 1.95;
    white-space: pre-wrap;
    word-break: break-word;
}

.post-topics {
    margin-top: 16px;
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
    margin-top: 20px;
    padding-top: 16px;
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
    font-size: 13px;
    transition: color 0.15s;
}

.action-btn:hover {
    color: var(--ink);
}

.action-btn.liked {
    color: #FF6B6B;
}

.action-btn.static {
    cursor: default;
}

.comment-input-card {
    padding: 17px 21px;
    border-radius: 18px;
}

.input-row {
    display: flex;
    align-items: center;
    gap: 12px;
}

.me-avatar {
    width: 28px;
    height: 28px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    font-size: 10px;
}

.comment-input {
    flex: 1;
    height: 42px;
    padding: 0 14px;
    border-radius: 12px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    outline: none;
    font-size: 13px;
}

.comment-input:focus {
    border-color: var(--brand);
    background: var(--card);
}

.send-btn {
    height: 34px;
}

.input-hint {
    display: block;
    margin-top: 8px;
    padding-left: 40px;
    color: var(--muted-2);
    font-size: 10px;
}

.comments-card {
    padding: 21px 26px;
    border-radius: 18px;
}

.comments-head {
    padding-bottom: 4px;
}

.comments-title {
    font-size: 15px;
    font-weight: 600;
}

.comment-item {
    display: flex;
    gap: 12px;
    padding: 16px 0;
    border-top: 1px solid var(--line-2);
}

.comment-item:first-of-type {
    margin-top: 8px;
}

.comment-avatar {
    width: 36px;
    height: 36px;
    font-size: 12px;
}

.comment-body {
    flex: 1;
    min-width: 0;
}

.comment-name {
    font-size: 12px;
    font-weight: 600;
}

.comment-time {
    color: var(--muted-2);
    font-size: 10px;
}

.comment-content {
    margin-top: 5px;
    color: var(--ink-2);
    font-size: 13px;
    line-height: 1.7;
    word-break: break-word;
}

.comment-actions {
    margin-top: 8px;
    display: flex;
    gap: 16px;
}

.mini-action {
    display: flex;
    align-items: center;
    gap: 4px;
    color: var(--muted);
    font-size: 11px;
}

.mini-action:hover,
.mini-action.liked {
    color: #FF6B6B;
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

.side-card {
    padding: 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.side-avatar {
    width: 48px;
    height: 48px;
    font-size: 16px;
}

.side-name {
    font-size: 14px;
    font-weight: 600;
}

.author-stats {
    margin-top: 8px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
    display: flex;
    align-items: center;
}

.stat-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
}

.stat-item strong {
    font-size: 15px;
    font-weight: 600;
}

.stat-item span {
    color: var(--muted);
    font-size: 10px;
}

.stat-line {
    width: 1px;
    height: 26px;
    background: var(--line-2);
}

.side-title {
    font-size: 13px;
    font-weight: 600;
}

.hot-row {
    display: flex;
    gap: 10px;
    padding-top: 8px;
}

.hot-index {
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
}

.hot-text {
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.65;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.rank-empty {
    padding: 10px 0;
    color: var(--muted-2);
    font-size: 11px;
    text-align: center;
}

.sound-row {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 12px;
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

@media (max-width: 1360px) {
    .detail-grid {
        grid-template-columns: minmax(0, 1fr) 300px;
    }
}
</style>

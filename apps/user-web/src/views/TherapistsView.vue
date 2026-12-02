<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">找助眠师</h1>
                <p class="page-sub">共 {{ total }} 位持证助眠师 · 平均响应 12 分钟</p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/appointments')">
                <AppIcon name="calendar" :size="15" />我的预约
            </button>
        </div>

        <div class="filter-bar">
            <div class="filter-chips">
                <button
                    v-for="item in specialtyOptions"
                    :key="`s-${item.value}`"
                    class="filter-chip"
                    :class="{ active: specialty === item.value }"
                    @click="selectSpecialty(item.value)"
                >
                    {{ item.label }}
                </button>
                <span class="chip-divider" />
                <button
                    v-for="item in modeOptions"
                    :key="`m-${item.value}`"
                    class="filter-chip"
                    :class="{ active: mode === item.value }"
                    @click="selectMode(item.value)"
                >
                    {{ item.label }}
                </button>
            </div>
            <div class="filter-right">
                <div class="search-wrap">
                    <AppIcon name="search" :size="15" class="muted" />
                    <input
                        v-model="keyword"
                        class="search-input"
                        placeholder="搜索助眠师姓名或专长"
                        @keyup.enter="load"
                    />
                    <button v-if="keyword" class="search-clear" @click="clearKeyword">
                        <AppIcon name="close" :size="13" />
                    </button>
                </div>
                <div class="sort-wrap">
                    <AppIcon name="filter" :size="13" class="muted" />
                    <select v-model="sort" class="sort-select">
                        <option value="default">综合排序</option>
                        <option value="rating">评分最高</option>
                        <option value="price">价格从低到高</option>
                    </select>
                    <AppIcon name="down" :size="13" class="muted" />
                </div>
            </div>
        </div>

        <div v-if="loading" class="therapist-grid">
            <div v-for="index in 6" :key="index" class="card therapist-card is-skeleton">
                <div class="card-head">
                    <span class="skeleton sk-avatar" />
                    <span class="skeleton sk-pill" />
                </div>
                <span class="skeleton sk-line w50" />
                <span class="skeleton sk-line w75" />
                <span class="skeleton sk-line" />
                <span class="skeleton sk-line w60" />
                <div class="card-foot">
                    <span class="skeleton sk-price" />
                    <span class="skeleton sk-btn" />
                </div>
            </div>
        </div>

        <div v-else-if="visibleTherapists.length === 0" class="card empty-card">
            <AppIcon name="users" :size="30" class="muted-2" />
            <div class="empty-text">
                <strong>暂无符合条件的助眠师</strong>
                <span>试试放宽擅长方向、咨询方式，或换一个关键词</span>
            </div>
            <button class="btn btn-primary" @click="resetFilters">重置筛选</button>
        </div>

        <div v-else class="therapist-grid">
            <article
                v-for="item in visibleTherapists"
                :key="item.id"
                class="card therapist-card"
                @click="openDetail(item)"
            >
                <div class="card-head">
                    <span class="avatar therapist-avatar" :style="{ background: item.avatarColor || fallbackColor }">
                        {{ initial(item.name) }}
                    </span>
                    <span class="state" :class="{ off: !item.available }">
                        <i class="state-dot" />{{ item.available ? '今日可约' : '今日约满' }}
                    </span>
                </div>
                <div class="name-row">
                    <strong>{{ item.name }}</strong>
                    <span class="title-tag">{{ item.title }}</span>
                </div>
                <div class="meta-row">
                    <span class="rating"><AppIcon name="star" :size="13" />{{ item.rating }}</span>
                    <span>{{ formatNumber(item.serviceCount) }} 次咨询</span>
                    <span>从业 {{ item.years }} 年</span>
                </div>
                <p class="intro subject">{{ item.intro }}</p>
                <div class="specialty-row">
                    <span v-for="tag in splitList(item.specialties)" :key="tag">{{ tag }}</span>
                </div>
                <div class="card-foot">
                    <span class="price"><em>¥</em>{{ item.price }}<i>起 / 次</i></span>
                    <span class="btn btn-primary card-btn">预约</span>
                </div>
            </article>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { therapistApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const therapists = ref<any[]>([])
const loading = ref(false)
const specialty = ref('')
const mode = ref('')
const keyword = ref('')
const sort = ref('default')

const fallbackColor = 'linear-gradient(135deg,#3C3A8F,#7A78E8)'

const specialtyOptions = [
    { label: '全部专长', value: '' },
    { label: '失眠', value: '失眠' },
    { label: '焦虑', value: '焦虑' },
    { label: '入睡困难', value: '入睡困难' },
    { label: '打鼾', value: '打鼾' },
    { label: '作息', value: '作息' }
]

const modeOptions = [
    { label: '全部方式', value: '' },
    { label: '图文', value: '图文' },
    { label: '语音', value: '语音' },
    { label: '视频', value: '视频' }
]

const total = computed(() => therapists.value.length)

const visibleTherapists = computed(() => {
    const list = [...therapists.value]
    if (sort.value === 'rating') {
        list.sort((a, b) => (b.rating || 0) - (a.rating || 0))
    } else if (sort.value === 'price') {
        list.sort((a, b) => (a.price || 0) - (b.price || 0))
    }
    return list
})

function initial(name: string) {
    return String(name || '助').slice(0, 1)
}

function splitList(value: string) {
    return String(value || '')
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean)
}

function formatNumber(value: number) {
    return (value || 0).toLocaleString('zh-CN')
}

function selectSpecialty(value: string) {
    specialty.value = value
    load()
}

function selectMode(value: string) {
    mode.value = value
    load()
}

function clearKeyword() {
    keyword.value = ''
    load()
}

function resetFilters() {
    specialty.value = ''
    mode.value = ''
    keyword.value = ''
    sort.value = 'default'
    load()
}

function openDetail(item: any) {
    router.push(`/therapists/${item.id}`)
}

async function load() {
    loading.value = true
    try {
        const params: Record<string, unknown> = {}
        if (specialty.value) {
            params.specialty = specialty.value
        }
        if (mode.value) {
            params.mode = mode.value
        }
        if (keyword.value.trim()) {
            params.keyword = keyword.value.trim()
        }
        const data: any = await therapistApi.list(params)
        therapists.value = Array.isArray(data) ? data : []
    } catch (error: any) {
        therapists.value = []
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.filter-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 20px;
    flex-wrap: wrap;
}

.filter-chips {
    display: flex;
    align-items: center;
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

.filter-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.filter-chip.active {
    background: var(--brand);
    border-color: var(--brand);
    color: #fff;
    font-weight: 600;
}

.chip-divider {
    width: 1px;
    height: 18px;
    background: var(--line);
    margin: 0 4px;
}

.filter-right {
    display: flex;
    align-items: center;
    gap: 10px;
}

.search-wrap {
    width: 250px;
    height: 32px;
    padding: 0 10px 0 12px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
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
    font-size: 12px;
}

.search-input::placeholder {
    color: var(--muted-2);
}

.search-clear {
    color: var(--muted-2);
    display: flex;
}

.search-clear:hover {
    color: var(--muted);
}

.sort-wrap {
    height: 32px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 6px;
}

.sort-select {
    border: none;
    outline: none;
    background: transparent;
    font-size: 12px;
    color: var(--ink);
    appearance: none;
    cursor: pointer;
    padding-right: 2px;
}

.therapist-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
}

.therapist-card {
    padding: 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 12px;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s, box-shadow 0.15s;
}

.therapist-card:hover {
    border-color: var(--brand);
    transform: translateY(-1px);
    box-shadow: 0 8px 24px rgba(94, 92, 230, 0.1);
}

.card-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
}

.therapist-avatar {
    width: 52px;
    height: 52px;
    border-radius: 16px;
    font-size: 18px;
}

.state {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 22px;
    padding: 0 9px;
    border-radius: 999px;
    background: var(--success-soft);
    color: var(--success-deep);
    font-size: 10px;
    font-weight: 600;
    flex-shrink: 0;
}

.state.off {
    background: var(--fill);
    color: var(--muted);
}

.state-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: currentColor;
}

.name-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
}

.name-row strong {
    font-size: 16px;
    font-weight: 600;
    flex-shrink: 0;
}

.title-tag {
    height: 20px;
    padding: 0 6px;
    border-radius: 5px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.meta-row {
    display: flex;
    align-items: center;
    gap: 12px;
    color: var(--muted);
    font-size: 11px;
    flex-wrap: wrap;
}

.rating {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: #FF9500;
    font-weight: 600;
    font-size: 12px;
}

.intro {
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.7;
    min-height: 40px;
}

.specialty-row {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
}

.specialty-row span {
    height: 24px;
    padding: 0 8px;
    border-radius: 6px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.card-foot {
    margin-top: auto;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.price {
    color: var(--ink);
    font-size: 19px;
    font-weight: 600;
}

.price em {
    font-size: 12px;
    font-style: normal;
    font-weight: 500;
    margin-right: 1px;
}

.price i {
    margin-left: 4px;
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
}

.card-btn {
    height: 32px;
    padding: 0 16px;
    border-radius: 8px;
    font-size: 12px;
    pointer-events: none;
}

.empty-card {
    padding: 56px 24px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 14px;
}

.empty-text {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    color: var(--muted);
    font-size: 13px;
}

.empty-text strong {
    color: var(--ink);
    font-size: 14px;
    font-weight: 600;
}

.is-skeleton {
    cursor: default;
    gap: 14px;
}

.is-skeleton:hover {
    border-color: var(--line);
    transform: none;
    box-shadow: var(--shadow-card);
}

.sk-avatar {
    width: 52px;
    height: 52px;
    border-radius: 16px;
}

.sk-pill {
    width: 62px;
    height: 22px;
    border-radius: 999px;
}

.sk-line {
    height: 12px;
    width: 100%;
}

.sk-line.w50 {
    width: 50%;
}

.sk-line.w60 {
    width: 60%;
}

.sk-line.w75 {
    width: 75%;
}

.sk-price {
    width: 88px;
    height: 22px;
}

.sk-btn {
    width: 66px;
    height: 32px;
    border-radius: 8px;
}

@media (max-width: 1200px) {
    .therapist-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}
</style>

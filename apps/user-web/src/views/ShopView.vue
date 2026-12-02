<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">助眠商城</h1>
                <p class="page-sub">实物好物与服务包 · 全场支持 7 天无理由退换</p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="router.push('/orders')">
                    <AppIcon name="package" :size="15" />我的订单
                </button>
                <button class="btn btn-primary cart-btn" @click="router.push('/cart')">
                    <AppIcon name="cart" :size="15" />购物车
                    <span v-if="cartCount > 0" class="cart-badge">{{ cartCount > 99 ? '99+' : cartCount }}</span>
                </button>
            </div>
        </div>

        <section class="banner">
            <div class="banner-text">
                <span class="banner-tag">3 月睡眠季</span>
                <h2>把卧室，变成一个更好的睡眠空间</h2>
                <p>香薰 / 眼罩耳塞 / 床品 / 睡眠监测 · 新客首单立减 30 元</p>
                <button class="banner-btn" @click="browse">
                    去逛逛<AppIcon name="arrowRight" :size="14" />
                </button>
            </div>
            <div class="banner-tiles">
                <span class="banner-tile" style="background: linear-gradient(135deg, #3C3A8F, #7A78E8)">
                    <AppIcon name="leaf" :size="26" />
                </span>
                <span class="banner-tile" style="background: linear-gradient(135deg, #204B3D, #6C9A72)">
                    <AppIcon name="moon" :size="26" />
                </span>
                <span class="banner-tile" style="background: linear-gradient(135deg, #7A4B2A, #C98B5E)">
                    <AppIcon name="wave" :size="26" />
                </span>
            </div>
        </section>

        <div class="category-strip">
            <button
                v-for="item in categoryList"
                :key="item.name"
                class="category-card"
                :class="{ active: activeCategory === item.name }"
                @click="activeCategory = item.name"
            >
                <span class="category-icon">
                    <AppIcon :name="item.icon" :size="17" />
                </span>
                <span class="category-name">{{ item.name }}</span>
                <span class="category-count">{{ item.count }} 件</span>
            </button>
        </div>

        <div class="member-bar">
            <div class="row gap-12">
                <AppIcon name="gift" :size="18" class="brand-text" />
                <span>开通夜栖会员，全场 9 折 · 每月 1 张咨询券 · 免运费</span>
            </div>
            <button class="link" @click="router.push('/member')">
                立即开通<AppIcon name="right" :size="14" />
            </button>
        </div>

        <div ref="listAnchor" class="sort-row">
            <div class="row gap-10">
                <h3 class="section-title">为你推荐</h3>
                <span class="muted count-text">共 {{ filteredProducts.length }} 件</span>
            </div>
            <div class="row gap-12">
                <div class="search-wrap">
                    <AppIcon name="search" :size="14" class="muted" />
                    <input v-model="keyword" class="search-input" placeholder="搜索商品名称或标签" />
                </div>
                <div class="sort-group">
                    <button
                        v-for="option in sortOptions"
                        :key="option"
                        class="sort-chip"
                        :class="{ active: sort === option }"
                        @click="pickSort(option)"
                    >
                        {{ option }}
                        <AppIcon
                            v-if="option === '价格' && sort === '价格'"
                            :name="priceAsc ? 'arrowUp' : 'arrowDown'"
                            :size="11"
                        />
                    </button>
                </div>
            </div>
        </div>

        <div v-if="loading" class="product-grid">
            <div v-for="index in 8" :key="index" class="card skeleton-card">
                <div class="skeleton" style="height: 168px" />
                <div class="skeleton" style="height: 14px; margin: 16px 16px 0" />
                <div class="skeleton" style="height: 12px; width: 60%; margin: 10px 16px" />
                <div class="skeleton" style="height: 20px; width: 45%; margin: 14px 16px 18px" />
            </div>
        </div>

        <div v-else-if="filteredProducts.length === 0" class="card empty">
            <AppIcon name="cart" :size="30" class="muted-2" />
            <p>没有找到符合条件的商品</p>
            <button class="btn btn-soft" @click="resetFilter">清空筛选条件</button>
        </div>

        <div v-else class="product-grid">
            <article
                v-for="product in filteredProducts"
                :key="product.id"
                class="product-card card"
                @click="openProduct(product)"
            >
                <div class="product-cover" :style="{ background: product.coverColor }">
                    <AppIcon :name="categoryIcon(product.category)" :size="46" />
                    <span v-if="product.stock <= 0" class="sold-out">已售罄</span>
                    <button
                        class="quick-add"
                        :disabled="product.stock <= 0"
                        title="加入购物车"
                        @click.stop="addToCart(product)"
                    >
                        <AppIcon name="plus" :size="16" />
                    </button>
                </div>
                <div class="product-body">
                    <div class="product-tags">
                        <span v-if="isMemberPrice(product)" class="tag">会员价 ¥{{ product.memberPrice }}</span>
                        <span v-if="firstTag(product)" class="tag tag-gray">{{ firstTag(product) }}</span>
                    </div>
                    <strong class="product-name">{{ product.name }}</strong>
                    <p class="product-desc">{{ product.description }}</p>
                    <div class="product-meta">
                        <span class="rating">
                            <AppIcon name="star" :size="12" />{{ product.rating }}
                        </span>
                        <span class="dot-sep" />
                        <span>已售 {{ salesLabel(product.sales) }}</span>
                    </div>
                    <div class="product-price">
                        <strong>¥ {{ priceLabel(product.currentPrice) }}</strong>
                        <s v-if="Number(product.currentPrice) < Number(product.price)">¥ {{ priceLabel(product.price) }}</s>
                        <button class="add-btn" :disabled="product.stock <= 0" @click.stop="addToCart(product)">
                            <AppIcon name="cart" :size="13" />加购
                        </button>
                    </div>
                </div>
            </article>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { shopApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const products = ref<any[]>([])
const loading = ref(true)
const keyword = ref('')
const activeCategory = ref('全部')
const sort = ref('综合')
const priceAsc = ref(true)
const cartCount = ref(0)
const listAnchor = ref<HTMLElement>()

const sortOptions = ['综合', '销量', '价格', '评分']

const categoryIcons: Record<string, string> = {
    香薰: 'leaf',
    眼罩耳塞: 'moon',
    床品: 'package',
    睡眠监测: 'chart',
    服务包: 'ticket',
    助眠礼盒: 'gift'
}

const categoryList = computed(() => {
    const names: string[] = []
    products.value.forEach((item) => {
        if (item.category && !names.includes(item.category)) {
            names.push(item.category)
        }
    })
    return [
        { name: '全部', count: products.value.length, icon: 'grid' },
        ...names.map((name) => ({
            name,
            count: products.value.filter((item) => item.category === name).length,
            icon: categoryIcons[name] || 'package'
        }))
    ]
})

const filteredProducts = computed(() => {
    const word = keyword.value.trim().toLowerCase()
    const list = products.value.filter((item) => {
        const matchCategory = activeCategory.value === '全部' || item.category === activeCategory.value
        const matchKeyword =
            !word ||
            String(item.name || '').toLowerCase().includes(word) ||
            String(item.tags || '').toLowerCase().includes(word) ||
            String(item.description || '').toLowerCase().includes(word)
        return matchCategory && matchKeyword
    })
    const sorted = [...list]
    if (sort.value === '价格') {
        sorted.sort((a, b) =>
            priceAsc.value
                ? Number(a.currentPrice) - Number(b.currentPrice)
                : Number(b.currentPrice) - Number(a.currentPrice)
        )
    } else if (sort.value === '评分') {
        sorted.sort((a, b) => Number(b.rating || 0) - Number(a.rating || 0))
    } else {
        sorted.sort((a, b) => Number(b.sales || 0) - Number(a.sales || 0))
    }
    return sorted
})

function categoryIcon(name: string) {
    return categoryIcons[name] || 'package'
}

function firstTag(product: any) {
    return String(product.tags || '').split(',')[0] || ''
}

function isMemberPrice(product: any) {
    return Number(product.memberPrice) > 0 && Number(product.memberPrice) < Number(product.price)
}

function priceLabel(value: any) {
    return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function salesLabel(value: any) {
    const num = Number(value || 0)
    if (num >= 10000) return `${(num / 10000).toFixed(1)}w`
    if (num >= 1000) return `${(num / 1000).toFixed(1)}k`
    return String(num)
}

function pickSort(value: string) {
    if (value === '价格' && sort.value === '价格') {
        priceAsc.value = !priceAsc.value
    }
    sort.value = value
}

function resetFilter() {
    keyword.value = ''
    activeCategory.value = '全部'
    sort.value = '综合'
}

function browse() {
    listAnchor.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function openProduct(product: any) {
    router.push(`/products/${product.id}`)
}

async function loadCartCount() {
    try {
        const list: any[] = await shopApi.cart()
        cartCount.value = (list || []).reduce((sum, item) => sum + Number(item.quantity || 0), 0)
    } catch (error) {
        cartCount.value = 0
    }
}

async function addToCart(product: any) {
    if (Number(product.stock) <= 0) {
        toast.error('该商品暂时缺货')
        return
    }
    try {
        await shopApi.addCart(product.id, 1)
        await loadCartCount()
        toast.success(`已将「${product.name}」加入购物车`)
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function load() {
    loading.value = true
    try {
        products.value = (await shopApi.products()) || []
        await loadCartCount()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.cart-btn {
    position: relative;
}

.cart-badge {
    min-width: 18px;
    height: 18px;
    padding: 0 5px;
    border-radius: 999px;
    background: var(--danger);
    color: #fff;
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.banner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 32px;
    padding: 30px 40px;
    border-radius: 20px;
    background: linear-gradient(120deg, #0B0B10 0%, #24225A 58%, #4B49D6 100%);
    color: #fff;
}

.banner-text {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
}

.banner-tag {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    color: #A5A3F5;
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.banner h2 {
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.banner p {
    color: rgba(255, 255, 255, 0.6);
    font-size: 13px;
}

.banner-btn {
    margin-top: 10px;
    height: 36px;
    padding: 0 16px;
    border-radius: 10px;
    background: var(--brand);
    color: #fff;
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 6px;
}

.banner-btn:hover {
    background: var(--brand-dark);
}

.banner-tiles {
    display: flex;
    gap: 12px;
}

.banner-tile {
    width: 92px;
    height: 92px;
    border-radius: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.08);
}

.category-strip {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 12px;
    margin-top: 16px;
}

.category-card {
    padding: 16px 8px;
    border-radius: 16px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    transition: border-color 0.15s, background 0.15s;
}

.category-card:hover {
    border-color: var(--brand);
}

.category-card.active {
    background: var(--brand-soft-2);
    border-color: var(--brand);
}

.category-icon {
    width: 36px;
    height: 36px;
    border-radius: 11px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 4px;
}

.category-name {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink);
}

.category-count {
    font-size: 10px;
    color: var(--muted);
}

.category-card.active .category-name,
.category-card.active .category-count {
    color: var(--brand);
}

.member-bar {
    margin-top: 16px;
    padding: 13px 20px;
    border-radius: 14px;
    background: var(--brand-soft);
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--deep);
    font-size: 13px;
    font-weight: 600;
}

.sort-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 24px 4px 16px;
    scroll-margin-top: 16px;
}

.count-text {
    font-size: 12px;
}

.search-wrap {
    height: 32px;
    width: 220px;
    padding: 0 12px;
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

.sort-group {
    display: flex;
    gap: 8px;
}

.sort-chip {
    height: 32px;
    padding: 0 14px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink);
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.sort-chip.active {
    background: var(--ink);
    border-color: var(--ink);
    color: #fff;
    font-weight: 600;
}

.product-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
}

.product-card {
    overflow: hidden;
    cursor: pointer;
    transition: transform 0.15s, border-color 0.15s;
}

.product-card:hover {
    transform: translateY(-2px);
    border-color: var(--brand);
}

.product-cover {
    position: relative;
    height: 168px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.sold-out {
    position: absolute;
    top: 12px;
    left: 12px;
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: rgba(11, 11, 16, 0.72);
    color: #fff;
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.quick-add {
    position: absolute;
    right: 12px;
    bottom: 12px;
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.92);
    color: var(--ink);
    display: flex;
    align-items: center;
    justify-content: center;
    transition: background 0.15s;
}

.quick-add:hover {
    background: var(--card);
    color: var(--brand);
}

.quick-add[disabled] {
    opacity: 0.4;
    cursor: not-allowed;
}

.product-body {
    padding: 14px 16px 16px;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.product-tags {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
    min-height: 20px;
}

.product-name {
    font-size: 14px;
    font-weight: 600;
    line-height: 1.4;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.product-desc {
    color: var(--muted);
    font-size: 11px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.product-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    padding-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.rating {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    color: var(--warn);
    font-weight: 600;
}

.product-price {
    display: flex;
    align-items: flex-end;
    gap: 8px;
    padding-top: 8px;
}

.product-price strong {
    font-size: 18px;
    font-weight: 600;
}

.product-price s {
    color: var(--muted-2);
    font-size: 11px;
    padding-bottom: 2px;
}

.add-btn {
    margin-left: auto;
    height: 28px;
    padding: 0 10px;
    border-radius: 8px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.add-btn:hover {
    background: var(--brand);
    color: #fff;
}

.add-btn[disabled] {
    opacity: 0.45;
    cursor: not-allowed;
}

.skeleton-card {
    overflow: hidden;
    padding-bottom: 2px;
}
</style>

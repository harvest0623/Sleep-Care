<template>
    <div class="page">
        <div class="back-row">
            <button class="link" @click="router.push('/shop')">
                <AppIcon name="left" :size="14" />返回助眠商城
            </button>
        </div>

        <div v-if="loading" class="detail-top">
            <div class="skeleton" style="height: 440px; border-radius: 18px" />
            <div class="card card-pad detail-info">
                <div class="skeleton" style="height: 18px; width: 40%" />
                <div class="skeleton" style="height: 30px; width: 80%; margin-top: 14px" />
                <div class="skeleton" style="height: 14px; margin-top: 14px" />
                <div class="skeleton" style="height: 46px; width: 50%; margin-top: 26px" />
                <div class="skeleton" style="height: 48px; margin-top: 32px" />
            </div>
        </div>

        <div v-else-if="!product" class="card empty">
            <AppIcon name="package" :size="30" class="muted-2" />
            <p>商品不存在或已下架</p>
            <button class="btn btn-soft" @click="router.push('/shop')">去商城看看</button>
        </div>

        <template v-else>
            <div class="detail-top">
                <div class="gallery">
                    <div class="main-image" :style="{ background: activeImage }">
                        <AppIcon :name="categoryIcon(product.category)" :size="88" />
                        <span v-if="product.stock <= 0" class="sold-out">已售罄</span>
                    </div>
                    <div class="thumbs">
                        <button
                            v-for="(image, index) in galleryImages"
                            :key="index"
                            class="thumb"
                            :class="{ active: activeIndex === index }"
                            :style="{ background: image }"
                            @click="activeIndex = index"
                        >
                            <AppIcon :name="categoryIcon(product.category)" :size="20" />
                        </button>
                    </div>
                </div>

                <div class="card card-pad detail-info">
                    <div class="tag-row">
                        <span v-if="isMemberPrice" class="tag tag-lg">会员价 ¥{{ product.memberPrice }}</span>
                        <span v-if="firstTag" class="tag tag-gray tag-lg">{{ firstTag }}</span>
                        <span class="tag tag-gray tag-lg">{{ product.category }}</span>
                    </div>
                    <h1 class="detail-name">{{ product.name }}</h1>
                    <p class="detail-desc">{{ product.description }}</p>

                    <div class="price-row">
                        <div class="price-main">
                            <strong>¥{{ priceLabel(product.currentPrice) }}</strong>
                            <s v-if="Number(product.currentPrice) < Number(product.price)">¥{{ priceLabel(product.price) }}</s>
                        </div>
                        <div class="meta-col">
                            <span class="rating"><AppIcon name="star" :size="13" />{{ product.rating }} 分</span>
                            <span>已售 {{ salesLabel(product.sales) }} 件</span>
                        </div>
                    </div>

                    <div class="divider-soft" />

                    <div class="qty-row">
                        <span class="qty-label">数量</span>
                        <div class="stepper">
                            <button :disabled="quantity <= 1" @click="changeQty(-1)">
                                <AppIcon name="minus" :size="14" />
                            </button>
                            <span>{{ quantity }}</span>
                            <button :disabled="quantity >= maxQty" @click="changeQty(1)">
                                <AppIcon name="plus" :size="14" />
                            </button>
                        </div>
                        <span class="stock-text">库存 {{ product.stock }} 件 · 48 小时内发货</span>
                    </div>

                    <div class="service-row">
                        <span><AppIcon name="refresh" :size="13" />7 天无理由</span>
                        <span><AppIcon name="package" :size="13" />满 99 包邮</span>
                        <span><AppIcon name="shield" :size="13" />正品保障</span>
                    </div>

                    <div class="action-row">
                        <button class="btn btn-ghost btn-lg buy-cart" :disabled="product.stock <= 0" @click="addToCart">
                            <AppIcon name="cart" :size="15" />加入购物车
                        </button>
                        <button class="btn btn-primary btn-lg" :disabled="product.stock <= 0" @click="buyNow">
                            立即购买<AppIcon name="arrowRight" :size="15" />
                        </button>
                    </div>
                    <div class="member-hint">
                        <AppIcon name="gift" :size="13" class="brand-text" />
                        <span>开通会员本单立省 ¥{{ memberSaving }}，并享全年 9 折</span>
                        <button class="link" @click="router.push('/member')">去开通</button>
                    </div>
                </div>
            </div>

            <div class="detail-bottom">
                <section class="card card-pad detail-card">
                    <div class="section-head">
                        <h3 class="section-title">商品详情</h3>
                        <span class="muted card-sub">产品信息与购买须知</span>
                    </div>
                    <div class="highlight-grid">
                        <div v-for="(item, index) in highlights" :key="index" class="highlight-item">
                            <span class="highlight-icon"><AppIcon name="checkCircle" :size="16" /></span>
                            <span>{{ item }}</span>
                        </div>
                    </div>
                    <p class="detail-paragraph">{{ product.description }}</p>
                    <p class="detail-paragraph">
                        夜栖严选助眠好物，所有商品均经过材质与使用场景测试。支持 7 天无理由退换，
                        香薰类商品拆封后不支持无理由退货，如有疑问可随时联系在线客服。
                    </p>
                    <div class="spec-table">
                        <div class="spec-row">
                            <span class="spec-label">商品分类</span>
                            <span>{{ product.category }}</span>
                        </div>
                        <div class="spec-row">
                            <span class="spec-label">规格标签</span>
                            <span>{{ product.tags || '—' }}</span>
                        </div>
                        <div class="spec-row">
                            <span class="spec-label">库存</span>
                            <span>{{ product.stock }} 件</span>
                        </div>
                        <div class="spec-row">
                            <span class="spec-label">用户评分</span>
                            <span>{{ product.rating }} 分 · 已售 {{ salesLabel(product.sales) }} 件</span>
                        </div>
                    </div>
                </section>

                <aside class="card card-pad side-card">
                    <h3 class="section-title">购买保障</h3>
                    <div class="side-item">
                        <span class="side-icon"><AppIcon name="shield" :size="15" /></span>
                        <div>
                            <strong>正品保障</strong>
                            <p>夜栖官方旗舰店直发，支持专柜验货</p>
                        </div>
                    </div>
                    <div class="side-item">
                        <span class="side-icon"><AppIcon name="refresh" :size="15" /></span>
                        <div>
                            <strong>7 天无理由</strong>
                            <p>签收后 7 天内可申请退换货</p>
                        </div>
                    </div>
                    <div class="side-item">
                        <span class="side-icon"><AppIcon name="package" :size="15" /></span>
                        <div>
                            <strong>48 小时发货</strong>
                            <p>满 99 元包邮，偏远地区除外</p>
                        </div>
                    </div>
                </aside>
            </div>

            <div class="related-head">
                <h3 class="section-title">看了又看</h3>
                <button class="link" @click="router.push('/shop')">全部商品<AppIcon name="right" :size="13" /></button>
            </div>
            <div v-if="related.length === 0" class="card empty">暂无关联推荐</div>
            <div v-else class="related-grid">
                <article
                    v-for="item in related"
                    :key="item.id"
                    class="related-card card"
                    @click="openRelated(item)"
                >
                    <div class="related-cover" :style="{ background: item.coverColor }">
                        <AppIcon :name="categoryIcon(item.category)" :size="34" />
                    </div>
                    <div class="related-body">
                        <strong>{{ item.name }}</strong>
                        <span class="muted">{{ item.description }}</span>
                        <span class="related-price">¥ {{ priceLabel(item.currentPrice) }}</span>
                    </div>
                </article>
            </div>
        </template>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { shopApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const product = ref<any>(null)
const loading = ref(true)
const quantity = ref(1)
const activeIndex = ref(0)

const categoryIcons: Record<string, string> = {
    香薰: 'leaf',
    眼罩耳塞: 'moon',
    床品: 'package',
    睡眠监测: 'chart',
    服务包: 'ticket',
    助眠礼盒: 'gift'
}

const galleryImages = computed(() => {
    const images = product.value?.images
    if (Array.isArray(images) && images.length > 0) {
        return images
    }
    return [product.value?.coverColor || 'linear-gradient(135deg,#3C3A8F,#7A78E8)']
})

const activeImage = computed(() => galleryImages.value[activeIndex.value] || galleryImages.value[0])

const highlights = computed(() => {
    const list = product.value?.highlights
    return Array.isArray(list) && list.length > 0 ? list : ['天然材质', '7 天无理由退换', '满 199 包邮']
})

const related = computed(() => (product.value?.related || []).slice(0, 4))

const maxQty = computed(() => Math.max(1, Number(product.value?.stock || 1)))

const isMemberPrice = computed(() => {
    if (!product.value) return false
    return (
        Number(product.value.memberPrice) > 0 &&
        Number(product.value.memberPrice) < Number(product.value.price)
    )
})

const firstTag = computed(() => String(product.value?.tags || '').split(',')[0] || '')

const memberSaving = computed(() => {
    if (!product.value) return '0'
    const saving = (Number(product.value.price) - Number(product.value.currentPrice)) * quantity.value
    if (saving > 0) return priceLabel(saving)
    const diff = Number(product.value.price) - Number(product.value.memberPrice)
    return priceLabel(Math.max(0, diff) * quantity.value)
})

function categoryIcon(name: string) {
    return categoryIcons[name] || 'package'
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

function changeQty(delta: number) {
    const next = quantity.value + delta
    if (next < 1) return
    if (next > maxQty.value) {
        toast.error('已达到库存上限')
        return
    }
    quantity.value = next
}

async function addToCart() {
    if (!product.value) return
    if (Number(product.value.stock) <= 0) {
        toast.error('该商品暂时缺货')
        return
    }
    try {
        await shopApi.addCart(product.value.id, quantity.value)
        toast.success('已加入购物车')
    } catch (error: any) {
        toast.error(error.message)
    }
}

function buyNow() {
    if (!product.value) return
    if (Number(product.value.stock) <= 0) {
        toast.error('该商品暂时缺货')
        return
    }
    const items = [
        {
            productId: product.value.id,
            name: product.value.name,
            price: product.value.currentPrice,
            quantity: quantity.value,
            coverColor: product.value.coverColor
        }
    ]
    sessionStorage.setItem('checkout-items', JSON.stringify(items))
    router.push('/checkout')
}

function openRelated(item: any) {
    router.push(`/products/${item.id}`)
}

async function load() {
    loading.value = true
    try {
        product.value = await shopApi.product(route.params.id as string)
        quantity.value = 1
        activeIndex.value = 0
    } catch (error: any) {
        product.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)

watch(
    () => route.params.id,
    (value, oldValue) => {
        if (value && value !== oldValue) {
            load()
        }
    }
)
</script>

<style scoped>
.back-row {
    margin-bottom: 14px;
}

.detail-top {
    display: grid;
    grid-template-columns: 560px minmax(0, 1fr);
    gap: 20px;
    align-items: start;
}

.gallery {
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.main-image {
    height: 440px;
    border-radius: 18px;
    border: 1px solid var(--line);
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    position: relative;
    overflow: hidden;
}

.sold-out {
    position: absolute;
    top: 16px;
    left: 16px;
    height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: rgba(11, 11, 16, 0.72);
    color: #fff;
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.thumbs {
    display: flex;
    gap: 12px;
}

.thumb {
    flex: 1;
    height: 92px;
    border-radius: 12px;
    border: 1px solid var(--line);
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    overflow: hidden;
}

.thumb.active {
    border: 2px solid var(--brand);
}

.detail-info {
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.tag-row {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
}

.tag-lg {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    font-size: 10px;
}

.detail-name {
    font-size: 24px;
    font-weight: 600;
    line-height: 1.4;
    letter-spacing: -0.01em;
}

.detail-desc {
    color: var(--muted);
    font-size: 13px;
    line-height: 1.6;
}

.price-row {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 12px;
}

.price-main {
    display: flex;
    align-items: flex-end;
    gap: 12px;
}

.price-main strong {
    font-size: 34px;
    font-weight: 600;
    line-height: 1.1;
}

.price-main s {
    color: var(--muted-2);
    font-size: 13px;
    padding-bottom: 4px;
}

.meta-col {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 4px;
    color: var(--muted);
    font-size: 12px;
}

.rating {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--warn);
    font-weight: 600;
}

.qty-row {
    display: flex;
    align-items: center;
    gap: 16px;
}

.qty-label {
    color: var(--ink-2);
    font-size: 12px;
    font-weight: 600;
}

.stepper {
    height: 36px;
    display: inline-flex;
    align-items: center;
    border: 1px solid var(--line);
    border-radius: 9px;
    overflow: hidden;
}

.stepper button {
    width: 36px;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--ink);
}

.stepper button:hover:not([disabled]) {
    background: var(--fill-2);
}

.stepper button[disabled] {
    color: var(--muted-2);
    cursor: not-allowed;
}

.stepper span {
    width: 44px;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    border-left: 1px solid var(--line);
    border-right: 1px solid var(--line);
    font-size: 13px;
    font-weight: 600;
}

.stock-text {
    color: var(--muted);
    font-size: 11px;
}

.service-row {
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 12px 16px;
    border-radius: 10px;
    background: var(--fill-2);
}

.service-row span {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.action-row {
    display: flex;
    gap: 12px;
}

.action-row .btn {
    flex: 1;
}

.buy-cart {
    border-color: var(--ink);
    font-weight: 600;
}

.member-hint {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.member-hint .link {
    font-size: 11px;
    font-weight: 600;
}

.detail-bottom {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 320px;
    gap: 20px;
    margin-top: 20px;
    align-items: start;
}

.detail-card {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.card-sub {
    font-size: 11px;
}

.highlight-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
}

.highlight-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    font-size: 12px;
    font-weight: 600;
}

.highlight-icon {
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.detail-paragraph {
    color: var(--ink-2);
    font-size: 13px;
    line-height: 1.9;
}

.spec-table {
    border-radius: 10px;
    overflow: hidden;
    border: 1px solid var(--line);
}

.spec-row {
    display: flex;
    align-items: center;
    padding: 0 16px;
    height: 40px;
    font-size: 12px;
    border-top: 1px solid var(--line-2);
}

.spec-row:first-child {
    border-top: none;
    background: var(--fill-2);
}

.spec-label {
    width: 120px;
    color: var(--muted);
}

.side-card {
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.side-item {
    display: flex;
    gap: 10px;
}

.side-icon {
    width: 32px;
    height: 32px;
    border-radius: 9px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.side-item strong {
    font-size: 12px;
    font-weight: 600;
}

.side-item p {
    margin-top: 2px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.related-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 24px 4px 16px;
}

.related-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
}

.related-card {
    overflow: hidden;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s;
}

.related-card:hover {
    border-color: var(--brand);
    transform: translateY(-2px);
}

.related-cover {
    height: 140px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.related-body {
    padding: 12px 16px 14px;
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
}

.related-body strong {
    font-size: 13px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.related-body span {
    font-size: 11px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.related-price {
    margin-top: 4px;
    color: var(--ink);
    font-size: 15px !important;
    font-weight: 600;
}

@media (max-width: 1280px) {
    .detail-top {
        grid-template-columns: 440px minmax(0, 1fr);
    }

    .detail-bottom {
        grid-template-columns: minmax(0, 1fr) 280px;
    }
}
</style>

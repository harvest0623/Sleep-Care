<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">购物车</h1>
                <p class="page-sub">共 {{ totalQuantity }} 件商品 · 已选 {{ selectedCount }} 件</p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="router.push('/orders')">
                    <AppIcon name="package" :size="15" />我的订单
                </button>
                <button class="btn btn-ghost" @click="router.push('/shop')">继续购物</button>
            </div>
        </div>

        <div v-if="loading" class="cart-layout">
            <section class="card cart-card">
                <div v-for="index in 3" :key="index" class="skeleton-row">
                    <div class="skeleton" style="width: 18px; height: 18px; border-radius: 6px" />
                    <div class="skeleton" style="width: 76px; height: 76px; border-radius: 12px" />
                    <div class="skeleton-col">
                        <div class="skeleton" style="height: 14px; width: 45%" />
                        <div class="skeleton" style="height: 12px; width: 30%; margin-top: 10px" />
                    </div>
                </div>
            </section>
            <aside class="card summary-card">
                <div class="skeleton" style="height: 16px; width: 40%" />
                <div class="skeleton" style="height: 12px; margin-top: 20px" />
                <div class="skeleton" style="height: 12px; margin-top: 12px" />
                <div class="skeleton" style="height: 40px; margin-top: 24px" />
            </aside>
        </div>

        <div v-else-if="items.length === 0" class="card empty cart-empty">
            <AppIcon name="cart" :size="34" class="muted-2" />
            <p>购物车还是空的，去挑几件助眠好物吧</p>
            <button class="btn btn-primary" @click="router.push('/shop')">去商城逛逛</button>
        </div>

        <div v-else class="cart-layout">
            <section class="card cart-card">
                <div class="list-head">
                    <button class="check" :class="{ on: allChecked }" @click="toggleAll">
                        <AppIcon v-if="allChecked" name="check" :size="12" />
                    </button>
                    <span class="head-all">全选</span>
                    <span class="head-info">商品信息</span>
                    <span class="head-unit">单价</span>
                    <span class="head-qty">数量</span>
                    <span class="head-sub">小计</span>
                    <span class="head-op" />
                </div>

                <div v-for="item in items" :key="item.cartId" class="cart-row">
                    <button class="check" :class="{ on: item.checked }" @click="toggleCheck(item)">
                        <AppIcon v-if="item.checked" name="check" :size="12" />
                    </button>
                    <span class="row-cover" :style="{ background: item.coverColor }" @click="router.push(`/products/${item.id}`)">
                        <AppIcon name="package" :size="26" />
                    </span>
                    <div class="row-info">
                        <strong class="row-name" @click="router.push(`/products/${item.id}`)">{{ item.name }}</strong>
                        <div class="row-tags">
                            <span>{{ item.category }}</span>
                            <span v-for="tag in itemTags(item)" :key="tag">{{ tag }}</span>
                        </div>
                        <span v-if="memberSaving(item) > 0" class="row-saving">
                            <AppIcon name="gift" :size="11" />会员本件再省 ¥{{ money(memberSaving(item)) }}
                        </span>
                    </div>
                    <div class="row-unit">
                        <strong>¥{{ money(item.currentPrice) }}</strong>
                        <s v-if="Number(item.currentPrice) < Number(item.price)">¥{{ money(item.price) }}</s>
                    </div>
                    <div class="stepper">
                        <button :disabled="item.quantity <= 1" @click="changeQty(item, -1)">
                            <AppIcon name="minus" :size="13" />
                        </button>
                        <span>{{ item.quantity }}</span>
                        <button :disabled="item.quantity >= Number(item.stock || 9999)" @click="changeQty(item, 1)">
                            <AppIcon name="plus" :size="13" />
                        </button>
                    </div>
                    <span class="row-sub">¥{{ money(Number(item.currentPrice) * item.quantity) }}</span>
                    <button class="remove-btn" title="删除" @click="removeItem(item)">
                        <AppIcon name="trash" :size="15" />
                    </button>
                </div>

                <div class="list-foot">
                    <span>支持 7 天无理由退换 · 全场正品保障</span>
                    <button class="link-muted link" @click="clearSelected">删除已选</button>
                </div>
            </section>

            <aside class="card summary-card">
                <h3 class="summary-title">结算明细</h3>
                <div class="summary-row">
                    <span>商品总额（{{ selectedCount }} 件）</span>
                    <span>¥{{ money(originalTotal) }}</span>
                </div>
                <div class="summary-row">
                    <span>会员优惠</span>
                    <span class="discount">-¥{{ money(memberDiscount) }}</span>
                </div>
                <div class="summary-row">
                    <span>运费</span>
                    <span>免运费</span>
                </div>
                <div class="divider-soft summary-divider" />
                <div class="summary-total">
                    <span>应付金额</span>
                    <strong>¥{{ money(payable) }}</strong>
                </div>
                <button class="btn btn-primary btn-block checkout-btn" :disabled="selectedCount === 0" @click="goCheckout">
                    去结算（{{ selectedCount }}）
                </button>
                <div class="summary-hint">
                    <AppIcon name="shield" :size="12" />
                    <span>支持 7 天无理由退换 · 全场正品保障</span>
                </div>
                <div v-if="memberDiscount > 0" class="member-tip">
                    <AppIcon name="gift" :size="14" />
                    <span>已享会员价，开通会员还可享全年 9 折</span>
                </div>
            </aside>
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

const items = ref<any[]>([])
const loading = ref(true)

const totalQuantity = computed(() =>
    items.value.reduce((sum, item) => sum + Number(item.quantity || 0), 0)
)

const selectedItems = computed(() => items.value.filter((item) => item.checked))

const selectedCount = computed(() =>
    selectedItems.value.reduce((sum, item) => sum + Number(item.quantity || 0), 0)
)

const allChecked = computed(() => items.value.length > 0 && items.value.every((item) => item.checked))

const originalTotal = computed(() =>
    selectedItems.value.reduce(
        (sum, item) => sum + Number(item.price || 0) * Number(item.quantity || 0),
        0
    )
)

const payTotal = computed(() =>
    selectedItems.value.reduce(
        (sum, item) => sum + Number(item.currentPrice || 0) * Number(item.quantity || 0),
        0
    )
)

const memberDiscount = computed(() => Math.max(0, originalTotal.value - payTotal.value))

const payable = computed(() => payTotal.value)

function money(value: any) {
    return Number(value || 0).toFixed(2)
}

function itemTags(item: any) {
    return String(item.tags || '')
        .split(',')
        .filter(Boolean)
        .slice(0, 2)
}

function memberSaving(item: any) {
    return Math.max(0, (Number(item.price) - Number(item.currentPrice)) * Number(item.quantity))
}

async function toggleCheck(item: any) {
    const next = item.checked ? 0 : 1
    item.checked = !item.checked
    try {
        await shopApi.updateCart(item.cartId, { checked: next })
    } catch (error: any) {
        item.checked = !item.checked
        toast.error(error.message)
    }
}

async function toggleAll() {
    const next = allChecked.value ? 0 : 1
    const snapshot = items.value.map((item) => item.checked)
    items.value.forEach((item) => {
        item.checked = Boolean(next)
    })
    try {
        await Promise.all(items.value.map((item) => shopApi.updateCart(item.cartId, { checked: next })))
    } catch (error: any) {
        items.value.forEach((item, index) => {
            item.checked = snapshot[index]
        })
        toast.error(error.message)
    }
}

async function changeQty(item: any, delta: number) {
    const max = Number(item.stock || 9999)
    const next = Math.min(Math.max(1, Number(item.quantity) + delta), max)
    if (next === Number(item.quantity)) {
        if (delta > 0) toast.error('已达到库存上限')
        return
    }
    const prev = Number(item.quantity)
    item.quantity = next
    try {
        await shopApi.updateCart(item.cartId, { quantity: next })
    } catch (error: any) {
        item.quantity = prev
        toast.error(error.message)
    }
}

async function removeItem(item: any) {
    try {
        await shopApi.removeCart(item.cartId)
        items.value = items.value.filter((row) => row.cartId !== item.cartId)
        toast.success('已移出购物车')
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function clearSelected() {
    const targets = selectedItems.value.slice()
    if (targets.length === 0) {
        toast.error('请先选择要删除的商品')
        return
    }
    try {
        await Promise.all(targets.map((item) => shopApi.removeCart(item.cartId)))
        const ids = targets.map((item) => item.cartId)
        items.value = items.value.filter((item) => !ids.includes(item.cartId))
        toast.success('已删除所选商品')
    } catch (error: any) {
        toast.error(error.message)
        await load()
    }
}

function goCheckout() {
    if (selectedItems.value.length === 0) {
        toast.error('请先选择要结算的商品')
        return
    }
    const payload = selectedItems.value.map((item) => ({
        productId: item.id,
        name: item.name,
        price: item.currentPrice,
        quantity: item.quantity,
        coverColor: item.coverColor
    }))
    sessionStorage.setItem('checkout-items', JSON.stringify(payload))
    router.push('/checkout')
}

async function load() {
    loading.value = true
    try {
        const list: any[] = (await shopApi.cart()) || []
        items.value = list.map((item) => ({ ...item, checked: Boolean(item.checked) }))
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.cart-layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 20px;
    align-items: start;
}

.cart-card {
    padding: 18px 20px;
    border-radius: 18px;
}

.list-head,
.cart-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 0 4px;
}

.list-head {
    height: 36px;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.head-all {
    width: 40px;
}

.head-info {
    flex: 1;
}

.head-unit {
    width: 92px;
    text-align: right;
}

.head-qty {
    width: 116px;
    text-align: center;
}

.head-sub {
    width: 90px;
    text-align: right;
}

.head-op {
    width: 28px;
}

.cart-row {
    padding: 16px 4px;
    border-top: 1px solid var(--line-2);
}

.check {
    width: 18px;
    height: 18px;
    border-radius: 6px;
    border: 1px solid #D1D1D6;
    background: var(--card);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.check.on {
    background: var(--brand);
    border-color: var(--brand);
}

.row-cover {
    width: 76px;
    height: 76px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    flex-shrink: 0;
    cursor: pointer;
}

.row-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.row-name {
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.row-name:hover {
    color: var(--brand);
}

.row-tags {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
}

.row-tags span {
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.row-saving {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--brand);
    font-size: 10px;
}

.row-unit {
    width: 92px;
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 2px;
}

.row-unit strong {
    font-size: 14px;
    font-weight: 600;
}

.row-unit s {
    color: var(--muted-2);
    font-size: 11px;
}

.stepper {
    width: 116px;
    height: 32px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border: 1px solid var(--line);
    border-radius: 8px;
    overflow: hidden;
    flex-shrink: 0;
}

.stepper button {
    width: 32px;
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
    width: 40px;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    border-left: 1px solid var(--line);
    border-right: 1px solid var(--line);
    font-size: 12px;
    font-weight: 600;
}

.row-sub {
    width: 90px;
    text-align: right;
    font-size: 14px;
    font-weight: 600;
}

.remove-btn {
    width: 28px;
    height: 28px;
    border-radius: 8px;
    color: var(--muted-2);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.remove-btn:hover {
    color: var(--danger);
    background: var(--danger-soft);
}

.list-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 4px 2px;
    border-top: 1px solid var(--line-2);
    color: var(--muted-2);
    font-size: 11px;
}

.list-foot .link {
    font-size: 11px;
}

.summary-card {
    padding: 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 12px;
}

.summary-title {
    font-size: 14px;
    font-weight: 600;
}

.summary-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 12px;
}

.summary-row span:last-child {
    color: var(--ink);
}

.summary-row .discount {
    color: var(--brand);
}

.summary-divider {
    margin: 4px 0;
}

.summary-total {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    color: var(--muted);
    font-size: 12px;
}

.summary-total strong {
    color: var(--ink);
    font-size: 26px;
    font-weight: 600;
    line-height: 1.1;
}

.checkout-btn {
    height: 46px;
    border-radius: 12px;
    font-size: 15px;
    margin-top: 4px;
}

.summary-hint {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted-2);
    font-size: 10px;
}

.member-tip {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px;
    border-radius: 10px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    line-height: 1.5;
}

.cart-empty {
    padding: 72px 0;
}

.skeleton-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 16px 4px;
    border-top: 1px solid var(--line-2);
}

.skeleton-col {
    flex: 1;
}

@media (max-width: 1280px) {
    .cart-layout {
        grid-template-columns: minmax(0, 1fr) 300px;
    }

    .head-unit,
    .row-unit {
        width: 80px;
    }
}
</style>

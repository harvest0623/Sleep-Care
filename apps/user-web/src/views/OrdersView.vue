<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">我的订单</h1>
                <p class="page-sub">共 {{ orders.length }} 笔订单 · 支持 7 天无理由退换与售后申请</p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/shop')">
                <AppIcon name="cart" :size="15" />去商城逛逛
            </button>
        </div>

        <div class="tab-row">
            <button
                v-for="tab in tabs"
                :key="tab"
                class="tab-chip"
                :class="{ active: activeTab === tab }"
                @click="selectTab(tab)"
            >
                {{ tab }}
            </button>
        </div>

        <div v-if="loading" class="order-list">
            <div v-for="index in 3" :key="index" class="card order-card">
                <div class="skeleton" style="height: 14px; width: 34%" />
                <div class="skeleton" style="height: 76px; margin-top: 20px" />
            </div>
        </div>

        <div v-else-if="orders.length === 0" class="card empty order-empty">
            <AppIcon name="package" :size="34" class="muted-2" />
            <p>该状态下暂无订单</p>
            <span class="muted empty-tip">切换「全部」查看历史订单，或前往商城逛逛助眠好物</span>
            <button class="btn btn-primary" @click="router.push('/shop')">去商城逛逛</button>
        </div>

        <div v-else class="order-list">
            <article v-for="order in orders" :key="order.id" class="card order-card">
                <div class="order-head">
                    <div class="row gap-12 head-left">
                        <span class="order-no">订单号 {{ order.orderNo }}</span>
                        <span class="dot-sep" />
                        <span>{{ formatDate(order.createdAt) }} 下单</span>
                    </div>
                    <span class="status-tag" :class="statusClass(order.status)">{{ order.status }}</span>
                </div>

                <div class="order-body">
                    <div class="thumbs">
                        <span
                            v-for="item in (order.items || []).slice(0, 3)"
                            :key="item.id || item.productId"
                            class="thumb"
                            :style="{ background: item.coverColor }"
                        >
                            <AppIcon name="package" :size="22" />
                        </span>
                    </div>
                    <div class="order-info">
                        <strong>{{ orderTitle(order) }}</strong>
                        <span class="muted">{{ order.receiver }} · {{ order.phone }}</span>
                        <span class="muted address">{{ order.address }}</span>
                    </div>
                    <div class="order-amount">
                        <span class="muted">{{ order.status === '待付款' ? '应付' : '实付' }}</span>
                        <strong>¥{{ money(order.payAmount) }}</strong>
                        <span v-if="Number(order.discountAmount) > 0" class="discount">
                            已优惠 ¥{{ money(order.discountAmount) }}
                        </span>
                    </div>
                    <div class="order-actions">
                        <button class="btn btn-ghost btn-sm" @click="openDetail(order)">查看详情</button>
                        <button
                            v-if="order.status === '待付款'"
                            class="btn btn-ghost btn-sm"
                            :disabled="busyId === order.id"
                            @click="cancelOrder(order)"
                        >
                            取消订单
                        </button>
                        <button
                            v-if="order.status === '待付款'"
                            class="btn btn-primary btn-sm"
                            :disabled="busyId === order.id"
                            @click="payOrder(order)"
                        >
                            去支付
                        </button>
                        <button
                            v-if="canRefund(order)"
                            class="btn btn-ghost btn-sm"
                            :disabled="busyId === order.id"
                            @click="openRefund(order)"
                        >
                            申请退款
                        </button>
                    </div>
                </div>
            </article>
        </div>

        <transition name="fade">
            <div v-if="refundOpen" class="dialog-mask" @click.self="closeRefund">
                <div class="dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>申请退款</h3>
                            <p class="dialog-sub">订单 {{ refundTarget?.orderNo }}</p>
                        </div>
                        <button class="close" @click="closeRefund"><AppIcon name="close" :size="18" /></button>
                    </div>
                    <div class="dialog-body">
                        <div class="reason-chips">
                            <button
                                v-for="reason in quickReasons"
                                :key="reason"
                                class="reason-chip"
                                :class="{ active: refundReason === reason }"
                                @click="refundReason = reason"
                            >
                                {{ reason }}
                            </button>
                        </div>
                        <label class="field">
                            <span class="field-label">退款原因</span>
                            <textarea
                                v-model="refundReason"
                                class="input"
                                rows="4"
                                maxlength="100"
                                placeholder="请描述退款原因，便于客服尽快处理"
                            />
                        </label>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-ghost" @click="closeRefund">取消</button>
                        <button class="btn btn-primary" :disabled="refunding" @click="submitRefund">
                            {{ refunding ? '提交中...' : '提交申请' }}
                        </button>
                    </div>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { shopApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const tabs = ['全部', '待付款', '待发货', '待收货', '已完成', '售后']
const activeTab = ref('全部')
const orders = ref<any[]>([])
const loading = ref(true)
const busyId = ref<number | string | null>(null)

const refundOpen = ref(false)
const refundTarget = ref<any>(null)
const refundReason = ref('')
const refunding = ref(false)

const quickReasons = ['商品与描述不符', '不想要了', '包装或商品破损', '物流太慢']

function money(value: any) {
    return Number(value || 0).toFixed(2)
}

function formatDate(value: any) {
    if (!value) return '—'
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) {
        return String(value).replace('T', ' ').slice(0, 16)
    }
    const pad = (num: number) => String(num).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function statusClass(status: string) {
    if (status === '待付款' || status === '退款中') return 'warn'
    if (status === '待发货' || status === '待收货') return 'brand'
    return 'gray'
}

function orderTitle(order: any) {
    const items = order.items || []
    if (items.length === 0) return '商品订单'
    const first = items[0].productName || '商品'
    return items.length > 1 ? `${first} 等 ${items.length} 件商品` : first
}

function canRefund(order: any) {
    return ['待发货', '待收货', '已完成'].includes(order.status)
}

function selectTab(tab: string) {
    if (activeTab.value === tab) return
    activeTab.value = tab
    load()
}

function openDetail(order: any) {
    router.push(`/orders/${order.id}`)
}

async function payOrder(order: any) {
    busyId.value = order.id
    try {
        await shopApi.pay(order.id)
        toast.success('支付成功，商家正在准备发货')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        busyId.value = null
    }
}

async function cancelOrder(order: any) {
    busyId.value = order.id
    try {
        await shopApi.cancelOrder(order.id)
        toast.success('订单已取消')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        busyId.value = null
    }
}

function openRefund(order: any) {
    refundTarget.value = order
    refundReason.value = ''
    refundOpen.value = true
}

function closeRefund() {
    refundOpen.value = false
    refundTarget.value = null
    refundReason.value = ''
}

async function submitRefund() {
    if (!refundTarget.value) return
    if (!refundReason.value.trim()) {
        toast.error('请填写退款原因')
        return
    }
    refunding.value = true
    try {
        await shopApi.refund(refundTarget.value.id, refundReason.value.trim())
        toast.success('售后申请已提交，客服将在 24 小时内处理')
        closeRefund()
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        refunding.value = false
    }
}

async function load() {
    loading.value = true
    try {
        const status = activeTab.value === '全部' ? undefined : activeTab.value
        orders.value = (await shopApi.orders(status)) || []
    } catch (error: any) {
        toast.error(error.message)
        orders.value = []
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.tab-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 20px;
}

.tab-chip {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink);
    font-size: 12px;
}

.tab-chip.active {
    background: var(--ink);
    border-color: var(--ink);
    color: #fff;
    font-weight: 600;
}

.order-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.order-card {
    padding: 18px 20px;
    border-radius: 18px;
}

.order-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding-bottom: 14px;
    border-bottom: 1px solid var(--line-2);
    color: var(--muted);
    font-size: 12px;
}

.head-left {
    flex-wrap: wrap;
    row-gap: 4px;
}

.order-no {
    font-variant-numeric: tabular-nums;
}

.status-tag {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    flex-shrink: 0;
}

.status-tag.warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.status-tag.brand {
    background: var(--brand-soft);
    color: var(--brand);
}

.status-tag.gray {
    background: var(--fill);
    color: var(--muted);
}

.order-body {
    display: flex;
    align-items: center;
    gap: 16px;
    padding-top: 16px;
}

.thumbs {
    display: flex;
    gap: 8px;
    flex-shrink: 0;
}

.thumb {
    width: 72px;
    height: 72px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
}

.order-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.order-info strong {
    font-size: 13px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.order-info span {
    font-size: 11px;
}

.order-info .address {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.order-amount {
    width: 130px;
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 2px;
    flex-shrink: 0;
}

.order-amount span:first-child {
    font-size: 11px;
}

.order-amount strong {
    font-size: 18px;
    font-weight: 600;
}

.order-amount .discount {
    font-size: 10px;
    color: var(--brand);
}

.order-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
}

.btn-sm {
    height: 32px;
    padding: 0 14px;
    border-radius: 9px;
    font-size: 12px;
}

.order-empty {
    padding: 64px 0;
}

.empty-tip {
    font-size: 12px;
}

.dialog-mask {
    position: fixed;
    inset: 0;
    z-index: 90;
    background: rgba(11, 11, 16, 0.38);
    display: flex;
    align-items: center;
    justify-content: center;
}

.dialog {
    width: 480px;
    background: var(--card);
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
}

.dialog-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
}

.dialog-head h3 {
    font-size: 20px;
    font-weight: 600;
}

.dialog-sub {
    margin-top: 4px;
    color: var(--muted);
    font-size: 12px;
}

.close {
    color: var(--muted);
}

.dialog-body {
    margin-top: 18px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.reason-chips {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.reason-chip {
    height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 11px;
}

.reason-chip.active {
    border-color: var(--brand);
    background: var(--brand-soft);
    color: var(--brand);
    font-weight: 600;
}

.field {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.dialog-foot {
    margin-top: 22px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}

@media (max-width: 1280px) {
    .order-body {
        flex-wrap: wrap;
    }

    .order-actions {
        margin-left: auto;
    }
}
</style>

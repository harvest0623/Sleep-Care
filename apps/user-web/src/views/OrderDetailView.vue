<template>
    <div class="page">
        <div class="back-row">
            <button class="link" @click="router.push('/orders')">
                <AppIcon name="left" :size="14" />返回我的订单
            </button>
        </div>

        <div v-if="loading" class="detail-layout">
            <div class="left-col">
                <div class="skeleton" style="height: 104px; border-radius: 18px" />
                <div class="skeleton" style="height: 260px; border-radius: 18px" />
            </div>
            <div class="right-col">
                <div class="skeleton" style="height: 160px; border-radius: 18px" />
                <div class="skeleton" style="height: 220px; border-radius: 18px" />
            </div>
        </div>

        <div v-else-if="!order" class="card empty">
            <AppIcon name="package" :size="32" class="muted-2" />
            <p>订单不存在或已被删除</p>
            <button class="btn btn-soft" @click="router.push('/orders')">返回订单列表</button>
        </div>

        <template v-else>
            <section class="status-banner">
                <div class="banner-left">
                    <div class="status-row">
                        <AppIcon name="package" :size="18" class="banner-icon" />
                        <h2>{{ statusTitle }}</h2>
                    </div>
                    <p>{{ bannerSub }}</p>
                </div>
                <div class="steps">
                    <template v-for="(step, index) in steps" :key="step">
                        <div class="step">
                            <span class="step-dot" :class="{ active: index <= stepIndex }" />
                            <span class="step-label" :class="{ active: index <= stepIndex }">{{ step }}</span>
                        </div>
                        <span
                            v-if="index < steps.length - 1"
                            class="step-line"
                            :class="{ active: index < stepIndex }"
                        />
                    </template>
                </div>
            </section>

            <div class="detail-layout">
                <div class="left-col">
                    <section class="card card-pad logistics-card">
                        <div class="section-head">
                            <h3 class="section-title">物流追踪</h3>
                            <span class="muted card-sub">{{ order.orderNo }}</span>
                        </div>
                        <div v-if="logistics.length === 0" class="logistics-empty">
                            <AppIcon name="package" :size="26" class="muted-2" />
                            <p>暂无物流信息</p>
                            <span>商家发货后将同步物流轨迹，请耐心等待</span>
                        </div>
                        <div v-else class="logistics-list">
                            <div v-for="(item, index) in logistics" :key="item.id || index" class="logistics-item">
                                <div class="logistics-axis">
                                    <span class="logistics-dot" :class="{ latest: index === 0 }" />
                                    <span v-if="index < logistics.length - 1" class="logistics-line" />
                                </div>
                                <div class="logistics-content">
                                    <strong :class="{ latest: index === 0 }">{{ item.content }}</strong>
                                    <span>{{ formatDate(item.trackTime) }}</span>
                                </div>
                            </div>
                        </div>
                    </section>

                    <section class="card card-pad goods-card">
                        <div class="section-head">
                            <h3 class="section-title">商品清单</h3>
                            <span class="muted card-sub">夜栖官方旗舰店</span>
                        </div>
                        <div class="goods-list">
                            <div v-for="item in order.items || []" :key="item.id || item.productId" class="goods-row">
                                <span class="goods-cover" :style="{ background: item.coverColor }">
                                    <AppIcon name="package" :size="24" />
                                </span>
                                <div class="goods-info">
                                    <strong>{{ item.productName }}</strong>
                                    <span>单价 ¥{{ money(item.price) }} · × {{ item.quantity }}</span>
                                </div>
                                <span class="goods-sub">¥{{ money(Number(item.price) * Number(item.quantity)) }}</span>
                            </div>
                        </div>
                        <div class="amount-list">
                            <div class="amount-row">
                                <span>商品总额</span>
                                <span>¥{{ money(order.totalAmount) }}</span>
                            </div>
                            <div class="amount-row">
                                <span>会员优惠</span>
                                <span class="discount">-¥{{ money(order.discountAmount) }}</span>
                            </div>
                            <div class="amount-row">
                                <span>运费</span>
                                <span>¥0.00</span>
                            </div>
                            <div class="amount-total">
                                <span>{{ order.status === '待付款' ? '应付金额' : '实付金额' }}</span>
                                <strong>¥{{ money(order.payAmount) }}</strong>
                            </div>
                        </div>
                    </section>
                </div>

                <aside class="right-col">
                    <section class="card card-pad action-card">
                        <h3 class="card-title">订单操作</h3>
                        <button
                            v-if="order.status === '待付款'"
                            class="btn btn-primary btn-block"
                            :disabled="busy"
                            @click="payOrder"
                        >
                            去支付
                        </button>
                        <button
                            v-if="order.status === '待付款'"
                            class="btn btn-ghost btn-block"
                            :disabled="busy"
                            @click="cancelOrder"
                        >
                            取消订单
                        </button>
                        <button
                            v-if="canRefund"
                            class="btn btn-primary btn-block"
                            :disabled="busy"
                            @click="openRefund"
                        >
                            申请退款
                        </button>
                        <button class="btn btn-ghost btn-block" @click="router.push('/orders')">返回订单列表</button>
                        <p class="action-note">确认收货后可在 15 天内申请售后</p>
                    </section>

                    <section class="card card-pad info-card">
                        <h3 class="card-title">收货信息</h3>
                        <div class="info-row">
                            <span>收货人</span>
                            <strong>{{ order.receiver }} · {{ order.phone }}</strong>
                        </div>
                        <div class="info-row">
                            <span>收货地址</span>
                            <strong>{{ order.address }}</strong>
                        </div>
                        <div class="info-row">
                            <span>订单备注</span>
                            <strong :class="{ muted: !order.remark }">{{ order.remark || '无' }}</strong>
                        </div>
                    </section>

                    <section class="card card-pad info-card">
                        <h3 class="card-title">订单信息</h3>
                        <div class="info-row">
                            <span>订单编号</span>
                            <strong>{{ order.orderNo }}</strong>
                        </div>
                        <div class="info-row">
                            <span>下单时间</span>
                            <strong>{{ formatDate(order.createdAt) }}</strong>
                        </div>
                        <div class="info-row">
                            <span>支付时间</span>
                            <strong>{{ order.payTime ? formatDate(order.payTime) : '—' }}</strong>
                        </div>
                        <div class="info-row">
                            <span>订单状态</span>
                            <strong>{{ order.status }}</strong>
                        </div>
                        <div class="info-row">
                            <span>订单类型</span>
                            <strong>{{ order.orderType || '商品' }}</strong>
                        </div>
                    </section>
                </aside>
            </div>
        </template>

        <transition name="fade">
            <div v-if="refundOpen" class="dialog-mask" @click.self="closeRefund">
                <div class="dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>申请退款</h3>
                            <p class="dialog-sub">订单 {{ order?.orderNo }}</p>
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
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { shopApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const order = ref<any>(null)
const loading = ref(true)
const busy = ref(false)

const refundOpen = ref(false)
const refundReason = ref('')
const refunding = ref(false)
const quickReasons = ['商品与描述不符', '不想要了', '包装或商品破损', '物流太慢']

const steps = ['已下单', '已付款', '已发货', '已完成']

const logistics = computed(() => order.value?.logistics || [])

const stepIndex = computed(() => {
    const status = order.value?.status
    if (status === '待付款') return 0
    if (status === '待发货') return 1
    if (status === '待收货') return 2
    if (status === '已完成') return 3
    if (status === '退款中' || status === '已退款') return 1
    return 0
})

const statusMap: Record<string, string> = {
    待付款: '等待付款',
    待发货: '商家备货中',
    待收货: '包裹运输中',
    已完成: '订单已完成',
    退款中: '售后处理中',
    已退款: '订单已退款',
    已取消: '订单已取消'
}

const statusTitle = computed(() => statusMap[order.value?.status] || order.value?.status || '订单详情')

const bannerSub = computed(() => {
    if (!order.value) return ''
    const status = order.value.status
    if (status === '待付款') return `${order.value.orderNo} · 请在 15 分钟内完成支付`
    if (status === '待发货') return `${order.value.orderNo} · 支付已完成，商家正在准备发货`
    if (status === '待收货') return `${order.value.orderNo} · 商品正在配送途中，请留意物流更新`
    if (status === '已完成') return `${order.value.orderNo} · 感谢你的购买，期待再次为你服务`
    if (status === '退款中') return `${order.value.orderNo} · 售后申请已提交，客服正在处理`
    if (status === '已退款') return `${order.value.orderNo} · 退款已完成，请留意账户到账信息`
    return `${order.value.orderNo} · 下单时间 ${formatDate(order.value.createdAt)}`
})

const canRefund = computed(() =>
    ['待发货', '待收货', '已完成'].includes(order.value?.status)
)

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

async function payOrder() {
    if (!order.value) return
    busy.value = true
    try {
        await shopApi.pay(order.value.id)
        toast.success('支付成功，商家正在准备发货')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        busy.value = false
    }
}

async function cancelOrder() {
    if (!order.value) return
    busy.value = true
    try {
        await shopApi.cancelOrder(order.value.id)
        toast.success('订单已取消')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        busy.value = false
    }
}

function openRefund() {
    refundReason.value = ''
    refundOpen.value = true
}

function closeRefund() {
    refundOpen.value = false
    refundReason.value = ''
}

async function submitRefund() {
    if (!order.value) return
    if (!refundReason.value.trim()) {
        toast.error('请填写退款原因')
        return
    }
    refunding.value = true
    try {
        await shopApi.refund(order.value.id, refundReason.value.trim())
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
        order.value = await shopApi.order(route.params.id as string)
    } catch (error: any) {
        order.value = null
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.back-row {
    margin-bottom: 14px;
}

.status-banner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 32px;
    padding: 24px 28px;
    border-radius: 18px;
    background: linear-gradient(120deg, #0B0B10 0%, #24225A 70%, #3C3A8F 100%);
    color: #fff;
}

.banner-left {
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.status-row {
    display: flex;
    align-items: center;
    gap: 8px;
}

.banner-icon {
    color: #A5A3F5;
}

.status-row h2 {
    font-size: 20px;
    font-weight: 600;
}

.banner-left p {
    color: rgba(255, 255, 255, 0.55);
    font-size: 12px;
}

.steps {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 520px;
}

.step {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
}

.step-dot {
    width: 10px;
    height: 10px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.2);
}

.step-dot.active {
    background: var(--brand);
}

.step-label {
    color: #6E6E73;
    font-size: 11px;
    white-space: nowrap;
}

.step-label.active {
    color: #fff;
}

.step-line {
    flex: 1;
    height: 2px;
    background: rgba(255, 255, 255, 0.12);
    margin-bottom: 18px;
}

.step-line.active {
    background: var(--brand);
}

.detail-layout {
    display: grid;
    grid-template-columns: 776px minmax(0, 1fr);
    gap: 20px;
    margin-top: 20px;
    align-items: start;
}

.left-col,
.right-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.card-sub {
    font-size: 11px;
}

.logistics-empty {
    padding: 36px 0 28px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 13px;
}

.logistics-empty span {
    color: var(--muted-2);
    font-size: 11px;
}

.logistics-list {
    margin-top: 18px;
    display: flex;
    flex-direction: column;
}

.logistics-item {
    display: flex;
    gap: 16px;
}

.logistics-axis {
    width: 12px;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.logistics-dot {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    background: #D1D1D6;
    margin-top: 5px;
    flex-shrink: 0;
}

.logistics-dot.latest {
    background: var(--brand);
}

.logistics-line {
    width: 1px;
    flex: 1;
    min-height: 40px;
    background: var(--line);
    margin: 4px 0;
}

.logistics-content {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 3px;
    padding-bottom: 22px;
}

.logistics-content strong {
    color: var(--ink-2);
    font-size: 13px;
    font-weight: 400;
    line-height: 1.5;
}

.logistics-content strong.latest {
    color: var(--ink);
    font-weight: 600;
}

.logistics-content span {
    color: var(--muted-2);
    font-size: 11px;
}

.goods-card {
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.goods-list {
    display: flex;
    flex-direction: column;
}

.goods-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 12px 0;
    border-top: 1px solid var(--line-2);
}

.goods-row:first-child {
    border-top: none;
    padding-top: 0;
}

.goods-cover {
    width: 68px;
    height: 68px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.9);
    flex-shrink: 0;
}

.goods-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
}

.goods-info strong {
    font-size: 13px;
    font-weight: 600;
}

.goods-info span {
    color: var(--muted);
    font-size: 11px;
}

.goods-sub {
    font-size: 13px;
    font-weight: 600;
}

.amount-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
}

.amount-row {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 24px;
    color: var(--muted);
    font-size: 12px;
}

.amount-row span:last-child {
    width: 90px;
    text-align: right;
    color: var(--ink);
}

.amount-row .discount {
    color: var(--brand);
}

.amount-total {
    display: flex;
    align-items: flex-end;
    justify-content: flex-end;
    gap: 24px;
    padding-top: 4px;
    color: var(--muted);
    font-size: 12px;
}

.amount-total span {
    padding-bottom: 3px;
}

.amount-total strong {
    width: 90px;
    text-align: right;
    color: var(--ink);
    font-size: 18px;
    font-weight: 600;
}

.action-card {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.action-card .card-title {
    margin-bottom: 2px;
}

.action-note {
    color: var(--muted-2);
    font-size: 10px;
    text-align: center;
}

.info-card {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.info-row {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    font-size: 11px;
}

.info-row span {
    color: var(--muted);
    flex-shrink: 0;
}

.info-row strong {
    color: var(--ink-2);
    font-weight: 500;
    text-align: right;
    line-height: 1.5;
    word-break: break-all;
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
    .detail-layout {
        grid-template-columns: minmax(0, 1fr) 320px;
    }

    .steps {
        width: 420px;
    }
}
</style>

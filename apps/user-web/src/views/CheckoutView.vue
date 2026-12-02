<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">确认订单</h1>
                <p class="page-sub">请确认收货信息与商品清单，提交后完成模拟支付</p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/cart')">
                <AppIcon name="left" :size="14" />返回购物车
            </button>
        </div>

        <div v-if="loading" class="checkout-layout">
            <div class="left-col">
                <div class="card card-pad">
                    <div class="skeleton" style="height: 16px; width: 30%" />
                    <div class="skeleton" style="height: 44px; margin-top: 20px" />
                    <div class="skeleton" style="height: 44px; margin-top: 14px" />
                    <div class="skeleton" style="height: 44px; margin-top: 14px" />
                </div>
                <div class="card card-pad">
                    <div class="skeleton" style="height: 64px" />
                    <div class="skeleton" style="height: 64px; margin-top: 12px" />
                </div>
            </div>
            <aside class="card card-pad">
                <div class="skeleton" style="height: 16px; width: 40%" />
                <div class="skeleton" style="height: 12px; margin-top: 22px" />
                <div class="skeleton" style="height: 12px; margin-top: 12px" />
                <div class="skeleton" style="height: 46px; margin-top: 24px" />
            </aside>
        </div>

        <div v-else class="checkout-layout">
            <div class="left-col">
                <section class="card card-pad section-card">
                    <div class="section-head">
                        <h3 class="section-title">收货信息</h3>
                        <span class="tag">默认地址</span>
                    </div>
                    <div class="form-grid">
                        <label class="field">
                            <span class="field-label">收货人</span>
                            <input v-model="form.receiver" class="input" placeholder="请填写收货人姓名" />
                        </label>
                        <label class="field">
                            <span class="field-label">手机号</span>
                            <input v-model="form.phone" class="input" maxlength="11" placeholder="请填写手机号" />
                        </label>
                        <label class="field full">
                            <span class="field-label">收货地址</span>
                            <input v-model="form.address" class="input" placeholder="请填写详细收货地址" />
                        </label>
                        <label class="field full">
                            <span class="field-label">订单备注</span>
                            <input
                                v-model="form.remark"
                                class="input"
                                maxlength="50"
                                placeholder="选填，例如：工作日送货、请勿放价格单"
                            />
                        </label>
                    </div>
                </section>

                <section class="card card-pad section-card">
                    <div class="section-head">
                        <h3 class="section-title">商品清单</h3>
                        <span class="muted card-sub">夜栖官方旗舰店</span>
                    </div>
                    <div class="goods-list">
                        <div v-for="(item, index) in items" :key="index" class="goods-row">
                            <span class="goods-cover" :style="{ background: item.coverColor }">
                                <AppIcon name="package" :size="24" />
                            </span>
                            <div class="goods-info">
                                <strong>{{ item.name }}</strong>
                                <span>数量 × {{ item.quantity }}</span>
                            </div>
                            <span class="goods-price">¥{{ money(Number(item.price) * Number(item.quantity)) }}</span>
                        </div>
                    </div>
                </section>

                <section class="card card-pad section-card">
                    <h3 class="section-title">支付方式</h3>
                    <div class="pay-list">
                        <button
                            v-for="method in payMethods"
                            :key="method.key"
                            class="pay-row"
                            @click="payMethod = method.key"
                        >
                            <span class="pay-icon" :class="method.tone">
                                <AppIcon :name="method.icon" :size="16" />
                            </span>
                            <span class="pay-name">
                                {{ method.name }}
                                <i v-if="method.tip" class="pay-tip" :class="method.tone">{{ method.tip }}</i>
                            </span>
                            <span class="radio" :class="{ on: payMethod === method.key }" />
                        </button>
                    </div>
                </section>
            </div>

            <aside class="right-col">
                <section class="card card-pad summary-card">
                    <h3 class="section-title">金额明细</h3>
                    <div class="summary-row">
                        <span>商品总额（{{ totalCount }} 件）</span>
                        <span>¥{{ money(goodsTotal) }}</span>
                    </div>
                    <div class="summary-row">
                        <span>运费</span>
                        <span>¥0.00</span>
                    </div>
                    <div class="summary-row">
                        <span>会员优惠</span>
                        <span class="discount">-¥{{ money(memberDiscount) }}</span>
                    </div>
                    <div class="divider-soft summary-divider" />
                    <div class="summary-total">
                        <span>应付金额</span>
                        <strong>¥{{ money(payable) }}</strong>
                    </div>
                    <button class="btn btn-primary btn-block submit-btn" :disabled="submitting" @click="submit">
                        {{ submitting ? '提交中...' : '提交订单并支付' }}
                    </button>
                    <p class="submit-note">提交后将模拟完成支付，并跳转至订单详情</p>
                </section>

                <section v-if="isMember" class="member-card">
                    <AppIcon name="gift" :size="15" />
                    <div>
                        <strong>本单已享会员 9 折</strong>
                        <p>会员有效期至 {{ expireLabel }}，续费可继续享受全场折扣</p>
                    </div>
                </section>

                <section class="card card-pad tip-card">
                    <h3 class="card-title">温馨提示</h3>
                    <p v-for="(tip, index) in tips" :key="index" class="tip-line">
                        <AppIcon name="checkCircle" :size="12" />{{ tip }}
                    </p>
                </section>
            </aside>
        </div>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { profileApi, shopApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const items = ref<any[]>([])
const loading = ref(true)
const submitting = ref(false)
const member = ref(false)
const expireAt = ref('')
const payMethod = ref('wechat')

const form = reactive({
    receiver: '张小夜',
    phone: '13888992046',
    address: '上海市徐汇区漕溪北路 88 号 1203 室',
    remark: ''
})

const payMethods = [
    { key: 'wechat', name: '微信支付', icon: 'wechat', tone: 'green', tip: '推荐' },
    { key: 'alipay', name: '支付宝', icon: 'bolt', tone: 'blue', tip: '' },
    { key: 'balance', name: '余额支付', icon: 'card', tone: 'gray', tip: '' }
]

const tips = [
    '提交后 15 分钟内未支付将自动取消订单',
    '香薰类商品拆封后不支持无理由退货',
    '支付过程中请勿关闭窗口，重复提交将被拦截'
]

const totalCount = computed(() =>
    items.value.reduce((sum, item) => sum + Number(item.quantity || 0), 0)
)

const goodsTotal = computed(() =>
    items.value.reduce(
        (sum, item) => sum + Number(item.price || 0) * Number(item.quantity || 0),
        0
    )
)

const isMember = computed(() => member.value)

const expireLabel = computed(() => {
    if (!expireAt.value) return '—'
    const date = new Date(expireAt.value)
    if (Number.isNaN(date.getTime())) return String(expireAt.value).slice(0, 10)
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
})

const memberDiscount = computed(() => {
    if (!isMember.value) return 0
    return Math.round(goodsTotal.value * 0.1 * 100) / 100
})

const payable = computed(() => Math.max(0, goodsTotal.value - memberDiscount.value))

function money(value: any) {
    return Number(value || 0).toFixed(2)
}

function readItems(): any[] {
    try {
        const raw = sessionStorage.getItem('checkout-items')
        const parsed = raw ? JSON.parse(raw) : []
        return Array.isArray(parsed) ? parsed : []
    } catch (error) {
        return []
    }
}

async function loadProfile() {
    try {
        const data: any = await profileApi.get()
        const level = Number(data?.memberLevel || 0)
        const expire = data?.memberExpireAt ? new Date(data.memberExpireAt).getTime() : 0
        member.value = level > 0 && (!expire || expire > Date.now())
        expireAt.value = data?.memberExpireAt || ''
    } catch (error) {
        member.value = false
    }
}

async function submit() {
    if (items.value.length === 0) {
        toast.error('订单中没有商品')
        return
    }
    if (!form.receiver.trim()) {
        toast.error('请填写收货人')
        return
    }
    if (!/^1[3-9]\d{9}$/.test(form.phone.trim())) {
        toast.error('请填写正确的手机号')
        return
    }
    if (!form.address.trim()) {
        toast.error('请填写收货地址')
        return
    }
    submitting.value = true
    try {
        const order: any = await shopApi.createOrder({
            items: items.value.map((item) => ({
                productId: item.productId,
                quantity: Number(item.quantity) || 1
            })),
            receiver: form.receiver.trim(),
            phone: form.phone.trim(),
            address: form.address.trim(),
            remark: form.remark.trim(),
            fromCart: false
        })
        let paid = false
        if (order?.id) {
            try {
                await shopApi.pay(order.id)
                paid = true
            } catch (error) {
                paid = false
            }
        }
        sessionStorage.removeItem('checkout-items')
        toast.success(paid ? '支付成功，正在前往订单详情' : '订单已提交，请尽快完成支付')
        if (order?.id) {
            router.push(`/orders/${order.id}`)
        } else {
            router.push('/orders')
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        submitting.value = false
    }
}

onMounted(async () => {
    items.value = readItems()
    if (items.value.length === 0) {
        loading.value = false
        toast.error('请先选择要结算的商品')
        router.replace('/cart')
        return
    }
    await loadProfile()
    loading.value = false
})
</script>

<style scoped>
.checkout-layout {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 340px;
    gap: 20px;
    align-items: start;
}

.left-col,
.right-col {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.section-card {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.card-sub {
    font-size: 11px;
}

.form-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 14px;
}

.field {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.field.full {
    grid-column: 1 / -1;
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
    width: 64px;
    height: 64px;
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

.goods-price {
    font-size: 13px;
    font-weight: 600;
}

.pay-list {
    display: flex;
    flex-direction: column;
}

.pay-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 4px;
    border-top: 1px solid var(--line-2);
    text-align: left;
}

.pay-row:first-child {
    border-top: none;
    padding-top: 0;
}

.pay-icon {
    width: 32px;
    height: 32px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.pay-icon.green {
    background: var(--success-soft);
    color: #07C160;
}

.pay-icon.blue {
    background: #EAF2FF;
    color: #1677FF;
}

.pay-icon.gray {
    background: var(--fill);
    color: var(--ink);
}

.pay-name {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
}

.pay-tip {
    height: 18px;
    padding: 0 6px;
    border-radius: 5px;
    font-style: normal;
    font-size: 9px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.pay-tip.green {
    background: var(--success-soft);
    color: var(--success-deep);
}

.radio {
    width: 18px;
    height: 18px;
    border-radius: 999px;
    border: 1px solid #D1D1D6;
    flex-shrink: 0;
}

.radio.on {
    border: 5px solid var(--brand);
}

.summary-card {
    display: flex;
    flex-direction: column;
    gap: 12px;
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
    font-size: 28px;
    font-weight: 600;
    line-height: 1.1;
}

.submit-btn {
    height: 46px;
    border-radius: 12px;
    font-size: 15px;
    margin-top: 4px;
}

.submit-note {
    color: var(--muted-2);
    font-size: 10px;
    text-align: center;
}

.member-card {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 16px 20px;
    border-radius: 18px;
    background: var(--brand-soft);
    color: var(--deep);
}

.member-card strong {
    font-size: 12px;
    font-weight: 600;
}

.member-card p {
    margin-top: 2px;
    color: var(--brand);
    font-size: 11px;
    line-height: 1.6;
}

.tip-card {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.tip-line {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.tip-line :deep(svg) {
    margin-top: 1px;
    color: var(--muted-2);
}

@media (max-width: 1280px) {
    .checkout-layout {
        grid-template-columns: minmax(0, 1fr) 300px;
    }
}
</style>

<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">会员中心</h1>
                <p class="page-sub">夜栖会员 · 全场 9 折 · 专属音频 · 每月咨询券</p>
            </div>
            <button class="btn btn-ghost" @click="router.push('/help')">
                <AppIcon name="help" :size="15" />会员帮助
            </button>
        </div>

        <div v-if="loading" class="loading-wrap">
            <div class="skeleton" style="height: 124px; border-radius: 20px" />
            <div class="plan-grid">
                <div v-for="index in 3" :key="index" class="skeleton" style="height: 250px; border-radius: 18px" />
            </div>
        </div>

        <template v-else>
            <section class="member-banner">
                <div class="banner-info">
                    <span class="avatar banner-avatar">{{ initial }}</span>
                    <div class="banner-text">
                        <div class="name-row">
                            <strong>{{ nickname }}</strong>
                            <span class="level-tag" :class="{ on: isMember }">{{ isMember ? '夜栖会员' : '普通用户' }}</span>
                        </div>
                        <p v-if="isMember">有效期至 {{ expireLabel }} · 剩余 {{ daysLeft }} 天</p>
                        <p v-else>尚未开通会员，开通后立即解锁全部助眠权益</p>
                    </div>
                </div>
                <div class="banner-side">
                    <div class="side-stat">
                        <strong>{{ isMember ? '生效中' : '未开通' }}</strong>
                        <span>会员状态</span>
                    </div>
                    <div class="side-stat">
                        <strong>9 折</strong>
                        <span>全场折扣</span>
                    </div>
                    <button class="renew-btn" @click="scrollToPlans">
                        {{ isMember ? '立即续费' : '立即开通' }}<AppIcon name="arrowRight" :size="15" />
                    </button>
                </div>
            </section>

            <div class="section-title-row" ref="plansAnchor">
                <h3 class="section-title">选择套餐</h3>
                <span class="muted section-note">随时可取消自动续费，权益即时生效</span>
            </div>

            <div class="plan-grid">
                <article
                    v-for="plan in plans"
                    :key="plan.id"
                    class="plan-card card"
                    :class="{ recommended: Number(plan.recommended) === 1 }"
                >
                    <div class="plan-head">
                        <strong>{{ plan.name }}</strong>
                        <span class="plan-tag" :class="{ on: Number(plan.recommended) === 1 }">
                            {{ Number(plan.recommended) === 1 ? '最省 · 推荐' : `${plan.durationDays} 天` }}
                        </span>
                    </div>
                    <div class="plan-price">
                        <strong>¥{{ plan.price }}</strong>
                        <span>{{ durationText(plan) }}</span>
                        <s v-if="savingOf(plan) > 0">¥{{ plan.originalPrice }}</s>
                    </div>
                    <div class="plan-sub">
                        折合 ¥{{ perDay(plan) }} / 天
                        <span v-if="savingOf(plan) > 0"> · 立省 ¥{{ savingOf(plan) }}</span>
                    </div>
                    <ul class="plan-benefits">
                        <li v-for="benefit in benefitsOf(plan)" :key="benefit">
                            <AppIcon name="check" :size="12" />{{ benefit }}
                        </li>
                    </ul>
                    <button
                        class="btn btn-block plan-btn"
                        :class="Number(plan.recommended) === 1 ? 'btn-primary' : 'btn-ghost'"
                        :disabled="subscribingId !== null"
                        @click="subscribe(plan)"
                    >
                        {{ subscribingId === plan.id ? '开通中...' : `${isMember ? '续费' : '开通'}${plan.name}` }}
                    </button>
                </article>
            </div>

            <div class="section-title-row benefits-title">
                <h3 class="section-title">会员权益</h3>
                <span class="muted section-note">开通后即可全部生效</span>
            </div>
            <div class="benefit-grid">
                <div v-for="item in benefitList" :key="item.title" class="benefit-card card">
                    <span class="benefit-icon"><AppIcon :name="item.icon" :size="16" /></span>
                    <div>
                        <strong>{{ item.title }}</strong>
                        <p>{{ item.desc }}</p>
                    </div>
                </div>
            </div>

            <div class="bottom-grid">
                <section class="card card-pad rules-card">
                    <h3 class="section-title">会员规则说明</h3>
                    <p v-for="(rule, index) in rules" :key="index" class="rule-line">
                        <span class="rule-index">{{ index + 1 }}</span>{{ rule }}
                    </p>
                </section>

                <section class="card card-pad faq-card">
                    <h3 class="section-title">常见问题</h3>
                    <div v-for="faq in faqs" :key="faq.q" class="faq-item">
                        <strong>Q：{{ faq.q }}</strong>
                        <p>A：{{ faq.a }}</p>
                    </div>
                </section>
            </div>
        </template>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { profileApi, shopApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()

const profile = ref<any>(null)
const plans = ref<any[]>([])
const loading = ref(true)
const subscribingId = ref<number | null>(null)
const plansAnchor = ref<HTMLElement>()

const benefitList = [
    { title: '全场 9 折', desc: '商城与服务包通用', icon: 'ticket' },
    { title: '专属助眠音频', desc: '会员限定声场内容', icon: 'headphone' },
    { title: '每月 1 张咨询券', desc: '可抵扣助眠师咨询费', icon: 'gift' },
    { title: '全场免运费', desc: '不限金额与次数', icon: 'package' }
]

const rules = [
    '会员权益自支付成功即时生效，有效期按套餐天数顺延。',
    '自动续费可随时关闭，关闭后不影响当前会员期内权益。',
    '咨询券不可转赠、不折现，有效期与会员期一致。',
    '会员折扣不可与其他满减活动叠加使用，具体以结算金额为准。'
]

const faqs = [
    { q: '会员开通后可以退款吗？', a: '虚拟权益一经开通不支持退款，如遇异常可联系在线客服处理。' },
    { q: '会员折扣如何计算？', a: '商品展示的会员价为折后价，结算时按会员价计算，具体以订单金额为准。' },
    { q: '咨询券怎么使用？', a: '预约助眠师咨询时自动抵扣，单次咨询仅可使用 1 张。' },
    { q: '到期后会自动扣费吗？', a: '会员到期前会提醒续费，可在会员中心随时关闭自动续费。' }
]

const nickname = computed(() => profile.value?.nickname || '小夜猫')

const initial = computed(() => nickname.value.slice(0, 1))

const isMember = computed(() => {
    const level = Number(profile.value?.memberLevel || 0)
    if (level <= 0) return false
    const time = profile.value?.memberExpireAt ? new Date(profile.value.memberExpireAt).getTime() : 0
    return !time || time > Date.now()
})

const expireLabel = computed(() => {
    const value = profile.value?.memberExpireAt
    if (!value) return '—'
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return String(value).slice(0, 10)
    return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月 ${date.getDate()} 日`
})

const daysLeft = computed(() => {
    const value = profile.value?.memberExpireAt
    if (!value) return 0
    const time = new Date(value).getTime()
    if (Number.isNaN(time)) return 0
    return Math.max(0, Math.ceil((time - Date.now()) / 86400000))
})

function benefitsOf(plan: any) {
    return String(plan.benefits || '')
        .split(/[,，]/)
        .map((item) => item.trim())
        .filter(Boolean)
}

function perDay(plan: any) {
    return (Number(plan.price || 0) / Math.max(1, Number(plan.durationDays || 30))).toFixed(2)
}

function durationText(plan: any) {
    const days = Number(plan.durationDays || 0)
    if (days >= 365) return '/ 年'
    if (days >= 180) return '/ 半年'
    if (days >= 90) return '/ 季'
    return `/ ${days} 天`
}

function savingOf(plan: any) {
    return Math.max(0, Number(plan.originalPrice || 0) - Number(plan.price || 0))
}

function scrollToPlans() {
    plansAnchor.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function subscribe(plan: any) {
    if (subscribingId.value !== null) return
    subscribingId.value = plan.id
    try {
        await shopApi.subscribe(plan.id)
        toast.success(`已开通「${plan.name}」，会员权益已生效`)
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        subscribingId.value = null
    }
}

async function load() {
    loading.value = true
    try {
        const [user, planList] = await Promise.all([profileApi.get(), shopApi.memberPlans()])
        profile.value = user
        plans.value = planList || []
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

onMounted(load)
</script>

<style scoped>
.loading-wrap {
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.member-banner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 32px;
    padding: 26px 32px;
    border-radius: 20px;
    background: linear-gradient(120deg, #0B0B10 0%, #24225A 62%, #3C3A8F 100%);
    color: #fff;
}

.banner-info {
    display: flex;
    align-items: center;
    gap: 20px;
}

.banner-avatar {
    width: 68px;
    height: 68px;
    font-size: 24px;
    background: linear-gradient(135deg, #5E5CE6, #A5A3F5);
}

.banner-text {
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.name-row {
    display: flex;
    align-items: center;
    gap: 8px;
}

.name-row strong {
    font-size: 20px;
    font-weight: 600;
}

.level-tag {
    height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
    color: rgba(255, 255, 255, 0.7);
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.level-tag.on {
    background: var(--brand);
    color: #fff;
}

.banner-text p {
    color: rgba(255, 255, 255, 0.55);
    font-size: 12px;
}

.banner-side {
    display: flex;
    align-items: center;
    gap: 32px;
}

.side-stat {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 2px;
}

.side-stat strong {
    font-size: 20px;
    font-weight: 600;
}

.side-stat span {
    color: rgba(255, 255, 255, 0.5);
    font-size: 11px;
}

.renew-btn {
    height: 40px;
    padding: 0 20px;
    border-radius: 11px;
    background: var(--card);
    color: var(--ink);
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 6px;
}

.renew-btn:hover {
    background: var(--brand-soft);
}

.section-title-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 24px 4px 16px;
    scroll-margin-top: 16px;
}

.section-note {
    font-size: 11px;
}

.plan-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
}

.plan-card {
    padding: 20px 22px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.plan-card.recommended {
    border: 2px solid var(--brand);
    background: var(--brand-soft-2);
    padding: 19px 21px;
}

.plan-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.plan-head strong {
    font-size: 15px;
    font-weight: 600;
}

.plan-tag {
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    background: var(--fill);
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.plan-tag.on {
    background: var(--brand);
    color: #fff;
    font-weight: 600;
}

.plan-price {
    display: flex;
    align-items: flex-end;
    gap: 8px;
    padding-top: 10px;
}

.plan-price strong {
    font-size: 30px;
    font-weight: 600;
    line-height: 1.1;
}

.plan-price span {
    color: var(--muted);
    font-size: 12px;
    padding-bottom: 3px;
}

.plan-price s {
    color: var(--muted-2);
    font-size: 11px;
    padding-bottom: 3px;
}

.plan-sub {
    color: var(--muted);
    font-size: 11px;
}

.recommended .plan-sub {
    color: var(--brand);
}

.plan-benefits {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 12px 0 4px;
    flex: 1;
}

.plan-benefits li {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--ink-2);
    font-size: 11px;
}

.plan-benefits li :deep(svg) {
    color: var(--brand);
}

.plan-btn {
    height: 36px;
    border-radius: 10px;
    margin-top: 8px;
}

.benefits-title {
    padding-top: 28px;
}

.benefit-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
}

.benefit-card {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px;
    border-radius: 14px;
}

.benefit-icon {
    width: 36px;
    height: 36px;
    border-radius: 11px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.benefit-card strong {
    font-size: 12px;
    font-weight: 600;
}

.benefit-card p {
    margin-top: 2px;
    color: var(--muted);
    font-size: 10px;
    line-height: 1.5;
}

.bottom-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
    gap: 16px;
    margin-top: 20px;
    align-items: start;
}

.rules-card,
.faq-card {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.rule-line {
    display: flex;
    gap: 8px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.7;
}

.rule-index {
    width: 16px;
    height: 16px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 9px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    margin-top: 2px;
}

.faq-item {
    padding-top: 4px;
}

.faq-item strong {
    font-size: 12px;
    font-weight: 600;
}

.faq-item p {
    margin-top: 2px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.7;
}

@media (max-width: 1280px) {
    .benefit-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}
</style>

<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">个人中心</h1>
                <p class="page-sub">管理你的资料、账号安全、隐私与通知偏好</p>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" :disabled="loading" @click="load()">
                    <AppIcon name="refresh" :size="15" />刷新
                </button>
                <button class="btn btn-primary" :disabled="!data" @click="openEdit">
                    <AppIcon name="edit" :size="14" />编辑资料
                </button>
            </div>
        </div>

        <div v-if="!data" class="profile-grid">
            <section class="card card-pad side-col loading-card">
                <div class="skeleton" style="width: 88px; height: 88px; border-radius: 999px; margin: 0 auto" />
                <div class="skeleton" style="width: 100px; height: 16px; margin: 20px auto 0" />
                <div class="skeleton" style="width: 150px; height: 11px; margin: 10px auto 0" />
                <div class="skeleton" style="width: 100%; height: 64px; margin-top: 24px" />
            </section>
            <div class="main-col">
                <section v-if="failed && !loading" class="card card-pad fail-card">
                    <AppIcon name="help" :size="26" class="muted-2" />
                    <p>个人资料加载失败，请稍后重试</p>
                    <button class="btn btn-primary" @click="load()">重新加载</button>
                </section>
                <template v-else>
                    <section class="card card-pad">
                        <div class="skeleton" style="width: 90px; height: 14px" />
                        <div class="skeleton" style="width: 100%; height: 72px; margin-top: 18px" />
                        <div class="skeleton" style="width: 100%; height: 72px; margin-top: 12px" />
                    </section>
                    <section class="card card-pad">
                        <div class="skeleton" style="width: 90px; height: 14px" />
                        <div class="skeleton" style="width: 100%; height: 180px; margin-top: 18px" />
                    </section>
                </template>
            </div>
        </div>

        <div v-else class="profile-grid">
            <aside class="side-col">
                <section class="card profile-card">
                    <span class="big-avatar">{{ initial }}</span>
                    <div class="name-row">
                        <h2>{{ data.nickname || '小夜猫' }}</h2>
                        <span class="tag" :class="{ 'tag-gray': !isMember }">
                            <AppIcon name="gift" :size="10" />{{ memberLabel }}
                        </span>
                    </div>
                    <p class="member-expire">{{ memberExpireText }}</p>
                    <p class="phone-line">
                        <AppIcon name="phone" :size="12" />{{ maskPhone(data.phone) }}
                    </p>
                    <div class="divider-soft" />
                    <p class="join-line">{{ joinText }}</p>
                    <div class="stats-grid">
                        <div v-for="item in stats" :key="item.label" class="stat-item">
                            <span class="stat-value">{{ item.value }}</span>
                            <span class="stat-label">{{ item.label }}</span>
                        </div>
                    </div>
                </section>

                <section class="card services-card">
                    <div class="section-head">
                        <h3 class="card-title">我的服务</h3>
                        <span class="muted" style="font-size: 11px">常用入口</span>
                    </div>
                    <div class="service-grid">
                        <button
                            v-for="item in services"
                            :key="item.path"
                            class="service-item"
                            @click="router.push(item.path)"
                        >
                            <span class="service-icon"><AppIcon :name="item.icon" :size="17" /></span>
                            <span class="service-label">{{ item.label }}</span>
                            <span v-if="item.count > 0" class="service-count">{{ item.count }}</span>
                        </button>
                    </div>
                </section>
            </aside>

            <div class="main-col">
                <section class="card card-pad">
                    <div class="section-head">
                        <h3 class="card-title">基本资料</h3>
                        <button class="link" @click="openEdit">编辑<AppIcon name="right" :size="14" /></button>
                    </div>
                    <div class="info-grid">
                        <div class="info-item">
                            <span>昵称</span>
                            <strong>{{ data.nickname || '未设置' }}</strong>
                        </div>
                        <div class="info-item">
                            <span>性别</span>
                            <strong>{{ genderText }}</strong>
                        </div>
                        <div class="info-item">
                            <span>出生日期</span>
                            <strong>{{ formatDate(data.birthDate) }}</strong>
                        </div>
                        <div class="info-item">
                            <span>注册时间</span>
                            <strong>{{ formatDate(data.profile?.createdAt) }}</strong>
                        </div>
                    </div>
                    <p class="hint">出生日期与注册信息仅用于展示，暂不支持在线修改。</p>
                </section>

                <section class="card card-pad">
                    <div class="section-head">
                        <h3 class="card-title">睡眠偏好</h3>
                        <span class="muted" style="font-size: 11px">部分数据来自你的睡眠测评</span>
                    </div>
                    <div class="pref-row">
                        <span class="pref-label">入睡难度</span>
                        <div class="stars">
                            <button
                                v-for="n in 5"
                                :key="n"
                                class="star-btn"
                                :class="{ active: n <= prefForm.difficulty }"
                                @click="prefForm.difficulty = n"
                            >
                                <AppIcon name="star" :size="17" />
                            </button>
                            <span class="pref-value">{{ difficultyLabels[prefForm.difficulty] }}</span>
                        </div>
                    </div>
                    <div class="pref-row">
                        <span class="pref-label">平均入睡时长</span>
                        <div class="inline-field">
                            <input v-model.number="prefForm.latency" class="mini-input" type="number" min="0" max="180" />
                            <span>分钟</span>
                        </div>
                    </div>
                    <div class="pref-row">
                        <span class="pref-label">易醒时段</span>
                        <span class="pref-static">{{ data.profile?.wakePeriods || '未记录' }}</span>
                    </div>
                    <div class="pref-row">
                        <span class="pref-label">偏好声音</span>
                        <span class="pref-static">{{ data.profile?.preferences || '未记录' }}</span>
                    </div>
                    <div class="pref-row">
                        <span class="pref-label">每日提醒时间</span>
                        <div class="inline-field">
                            <input v-model="prefForm.remindTime" class="mini-input time" type="time" />
                        </div>
                    </div>
                    <div class="pref-foot">
                        <span class="hint">易醒时段与偏好声音由测评结果生成，仅展示。</span>
                        <button class="btn btn-primary" :disabled="saving" @click="savePref">
                            {{ saving ? '保存中...' : '保存偏好' }}
                        </button>
                    </div>
                </section>

                <section class="card card-pad">
                    <h3 class="card-title">账号与安全</h3>
                    <div class="row-item">
                        <div class="row-left">
                            <AppIcon name="phone" :size="16" class="muted" />
                            <span>手机号</span>
                        </div>
                        <div class="row-right">
                            <span class="muted">{{ maskPhone(data.phone) }}</span>
                            <button class="mini-btn" @click="changePhone">更换</button>
                        </div>
                    </div>
                    <div class="row-item">
                        <div class="row-left">
                            <AppIcon name="lock" :size="16" class="muted" />
                            <span>登录密码</span>
                        </div>
                        <div class="row-right">
                            <span class="muted">已设置</span>
                            <button class="mini-btn" @click="changePassword">修改</button>
                        </div>
                    </div>
                    <div class="row-item">
                        <div class="row-left">
                            <AppIcon name="shield" :size="16" class="muted" />
                            <span>账号状态</span>
                        </div>
                        <div class="row-right">
                            <span class="tag tag-success">正常</span>
                        </div>
                    </div>
                    <button class="logout-btn" @click="logout">
                        <AppIcon name="logout" :size="16" />退出登录
                    </button>
                </section>

                <section class="card card-pad">
                    <div class="section-head">
                        <h3 class="card-title">通知设置</h3>
                        <span class="muted" style="font-size: 11px">
                            当前提醒时间 {{ data.profile?.remindTime || '未设置' }}
                        </span>
                    </div>
                    <div v-for="item in notifyItems" :key="item.key" class="notify-row">
                        <div class="notify-text">
                            <span>{{ item.label }}</span>
                            <small>{{ item.desc }}</small>
                        </div>
                        <button class="switch" :class="{ on: notify[item.key] }" @click="toggleNotify(item)">
                            <span />
                        </button>
                    </div>
                </section>
            </div>
        </div>

        <transition name="fade">
            <div v-if="editOpen" class="dialog-mask" @click.self="closeEdit">
                <div class="dialog">
                    <div class="dialog-head">
                        <div>
                            <h3>编辑资料</h3>
                            <p class="dialog-sub">保存后会同步更新你的个人资料与睡眠偏好</p>
                        </div>
                        <button class="close" @click="closeEdit"><AppIcon name="close" :size="18" /></button>
                    </div>
                    <div class="dialog-body">
                        <label class="field">
                            <span class="field-label">昵称</span>
                            <input v-model="editForm.nickname" class="input" maxlength="20" placeholder="请输入昵称" />
                        </label>
                        <div class="field">
                            <span class="field-label">性别</span>
                            <div class="row gap-8">
                                <button
                                    v-for="option in genderOptions"
                                    :key="option.value"
                                    class="chip"
                                    :class="{ active: editForm.gender === option.value }"
                                    @click="editForm.gender = option.value"
                                >
                                    {{ option.label }}
                                </button>
                            </div>
                        </div>
                        <div class="dialog-grid">
                            <label class="field">
                                <span class="field-label">每日提醒时间</span>
                                <input v-model="editForm.remindTime" class="input" type="time" />
                            </label>
                            <label class="field">
                                <span class="field-label">平均入睡时长（分钟）</span>
                                <input v-model.number="editForm.latency" class="input" type="number" min="0" max="180" />
                            </label>
                        </div>
                        <div class="field">
                            <span class="field-label">入睡难度</span>
                            <div class="stars">
                                <button
                                    v-for="n in 5"
                                    :key="n"
                                    class="star-btn"
                                    :class="{ active: n <= editForm.difficulty }"
                                    @click="editForm.difficulty = n"
                                >
                                    <AppIcon name="star" :size="18" />
                                </button>
                                <span class="pref-value">{{ difficultyLabels[editForm.difficulty] }}</span>
                            </div>
                        </div>
                        <p class="hint">出生日期、易醒时段与偏好声音仅支持展示，暂不支持在线修改。</p>
                    </div>
                    <div class="dialog-foot">
                        <button class="btn btn-ghost" @click="closeEdit">取消</button>
                        <button class="btn btn-primary" :disabled="saving" @click="saveBase">
                            {{ saving ? '保存中...' : '保存修改' }}
                        </button>
                    </div>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { profileApi } from '../api'
import { useUserStore } from '../stores/user'
import { toast } from '../utils/toast'

const router = useRouter()
const store = useUserStore()

const data = ref<any>(null)
const loading = ref(false)
const failed = ref(false)
const saving = ref(false)
const editOpen = ref(false)

const genderOptions = [
    { value: 0, label: '保密' },
    { value: 1, label: '男' },
    { value: 2, label: '女' }
]

const difficultyLabels = ['', '很轻', '较轻', '一般', '较难', '严重']

const prefForm = reactive({
    difficulty: 3,
    latency: 25,
    remindTime: '22:30'
})

const editForm = reactive({
    nickname: '',
    gender: 0,
    remindTime: '22:30',
    difficulty: 3,
    latency: 25
})

const notify = reactive<Record<string, boolean>>({
    sleepRemind: true,
    planCheckin: true,
    orderNotice: true,
    personalized: true
})

const notifyItems = [
    { key: 'sleepRemind', label: '睡眠提醒', desc: '到达提醒时间时推送入睡提示' },
    { key: 'planCheckin', label: '打卡提醒', desc: '计划任务未完成时提醒打卡' },
    { key: 'orderNotice', label: '订单通知', desc: '支付、发货与售后进度通知' },
    { key: 'personalized', label: '个性化推荐', desc: '基于睡眠数据推荐声音与计划' }
]

const initial = computed(() => {
    const name = String(data.value?.nickname || '夜').trim()
    return name.slice(0, 1) || '夜'
})

const isMember = computed(() => Number(data.value?.memberLevel || 0) > 0)

const memberLabel = computed(() => {
    const level = Number(data.value?.memberLevel || 0)
    if (level <= 0) return '普通用户'
    return level === 1 ? '年卡会员' : '夜栖会员'
})

const memberExpireText = computed(() => {
    if (!isMember.value) return '开通会员解锁更多权益'
    return `会员有效期至 ${formatDate(data.value?.memberExpireAt)}`
})

const genderText = computed(() => {
    const matched = genderOptions.find((option) => option.value === Number(data.value?.gender))
    return matched ? matched.label : '保密'
})

const joinDays = computed(() => {
    const created = data.value?.profile?.createdAt
    if (!created) return -1
    const start = new Date(String(created).replace(' ', 'T').slice(0, 19))
    if (Number.isNaN(start.getTime())) return -1
    return Math.max(0, Math.floor((Date.now() - start.getTime()) / 86400000))
})

const joinText = computed(() => {
    if (joinDays.value < 0) return '注册时长未知'
    return joinDays.value === 0 ? '今天加入夜栖' : `已加入夜栖 ${joinDays.value} 天`
})

const stats = computed(() => [
    { label: '收藏', value: data.value?.stats?.favorites ?? 0 },
    { label: '记录天数', value: data.value?.stats?.sleepDays ?? 0 },
    { label: '订单', value: data.value?.stats?.orders ?? 0 },
    { label: '测评', value: data.value?.stats?.assessments ?? 0 }
])

const services = computed(() => [
    { icon: 'clipboard', label: '测评记录', path: '/assessments/records', count: data.value?.stats?.assessments ?? 0 },
    { icon: 'package', label: '我的订单', path: '/orders', count: data.value?.stats?.orders ?? 0 },
    { icon: 'heart', label: '我的收藏', path: '/favorites', count: data.value?.stats?.favorites ?? 0 },
    { icon: 'calendar', label: '我的预约', path: '/appointments', count: 0 },
    { icon: 'gift', label: '会员中心', path: '/member', count: 0 },
    { icon: 'help', label: '帮助与客服', path: '/help', count: 0 }
])

function clamp(value: number, min: number, max: number) {
    return Math.min(max, Math.max(min, value))
}

function formatDate(value: string) {
    if (!value) return '未填写'
    const parts = String(value).slice(0, 10).split('-')
    if (parts.length !== 3) return String(value)
    return `${parts[0]} 年 ${Number(parts[1])} 月 ${Number(parts[2])} 日`
}

function maskPhone(phone: string) {
    const value = String(phone || '')
    if (!value) return '未绑定'
    if (value.length < 7) return value
    return `${value.slice(0, 3)}****${value.slice(-4)}`
}

function syncForms() {
    const profile = data.value?.profile || {}
    const difficulty = clamp(Number(profile.sleepDifficulty) || 3, 1, 5)
    const latency = clamp(Number(profile.latencyMinutes ?? 25), 0, 180)
    const remindTime = profile.remindTime || '22:30'

    prefForm.difficulty = difficulty
    prefForm.latency = latency
    prefForm.remindTime = remindTime

    editForm.nickname = data.value?.nickname || ''
    editForm.gender = Number(data.value?.gender ?? 0)
    editForm.remindTime = remindTime
    editForm.difficulty = difficulty
    editForm.latency = latency
}

async function load() {
    loading.value = true
    failed.value = false
    try {
        data.value = await profileApi.get()
        syncForms()
    } catch (error: any) {
        failed.value = true
        toast.error(error.message)
    } finally {
        loading.value = false
    }
}

function openEdit() {
    if (!data.value) return
    syncForms()
    editOpen.value = true
}

function closeEdit() {
    editOpen.value = false
}

async function saveBase() {
    const nickname = editForm.nickname.trim()
    if (!nickname) {
        toast.error('昵称不能为空')
        return
    }
    const latency = Number(editForm.latency)
    if (!Number.isFinite(latency) || latency < 0 || latency > 180) {
        toast.error('平均入睡时长请填写 0-180 分钟')
        return
    }
    saving.value = true
    try {
        await profileApi.update({
            nickname,
            gender: editForm.gender,
            remindTime: editForm.remindTime,
            difficulty: editForm.difficulty,
            latency
        })
        toast.success('资料已更新')
        editOpen.value = false
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        saving.value = false
    }
}

async function savePref() {
    const latency = Number(prefForm.latency)
    if (!Number.isFinite(latency) || latency < 0 || latency > 180) {
        toast.error('平均入睡时长请填写 0-180 分钟')
        return
    }
    saving.value = true
    try {
        await profileApi.update({
            nickname: data.value?.nickname || '',
            gender: Number(data.value?.gender ?? 0),
            remindTime: prefForm.remindTime,
            difficulty: prefForm.difficulty,
            latency
        })
        toast.success('睡眠偏好已保存')
        await load()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        saving.value = false
    }
}

function toggleNotify(item: any) {
    notify[item.key] = !notify[item.key]
    toast.success(`${item.label}已${notify[item.key] ? '开启' : '关闭'}`)
}

function changePhone() {
    toast('更换手机号需要短信验证，当前版本暂未开放，请联系客服协助处理')
}

function changePassword() {
    toast('修改密码需要验证原手机号，当前版本暂未开放，可在登录页使用「忘记密码」重置')
}

function logout() {
    store.logout()
    router.push('/login')
}

onMounted(load)
</script>

<style scoped>
.profile-grid {
    display: grid;
    grid-template-columns: 320px minmax(0, 1fr);
    gap: 20px;
    align-items: flex-start;
}

.side-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.main-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
    min-width: 0;
}

.loading-card {
    display: flex;
    flex-direction: column;
    align-items: center;
}

.fail-card {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    padding: 56px 24px;
    color: var(--muted);
    font-size: 13px;
}

.profile-card {
    padding: 24px;
    border-radius: var(--radius-xl);
    display: flex;
    flex-direction: column;
    align-items: center;
}

.big-avatar {
    width: 88px;
    height: 88px;
    border-radius: 999px;
    background: linear-gradient(135deg, #7A78E8 0%, #5E5CE6 55%, #3C3A8F 100%);
    color: #fff;
    font-size: 34px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 10px 24px rgba(94, 92, 230, 0.28);
}

.name-row {
    margin-top: 16px;
    display: flex;
    align-items: center;
    gap: 8px;
}

.name-row h2 {
    font-size: 18px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.member-expire {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
}

.phone-line {
    margin-top: 6px;
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--muted);
    font-size: 12px;
}

.profile-card .divider-soft {
    width: 100%;
    margin: 20px 0 16px;
}

.join-line {
    color: var(--ink-2);
    font-size: 12px;
}

.stats-grid {
    width: 100%;
    margin-top: 14px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
}

.stat-item {
    padding: 10px 8px;
    border-radius: var(--radius);
    background: var(--fill-2);
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
}

.stat-value {
    font-size: 18px;
    font-weight: 600;
    line-height: 1.3;
}

.stat-label {
    color: var(--muted);
    font-size: 11px;
}

.services-card {
    padding: 20px;
    border-radius: var(--radius-xl);
}

.service-grid {
    margin-top: 14px;
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
}

.service-item {
    position: relative;
    height: 72px;
    border-radius: var(--radius);
    border: 1px solid var(--line);
    background: var(--fill-2);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    transition: border-color 0.15s, background 0.15s;
}

.service-item:hover {
    border-color: var(--brand);
    background: var(--brand-soft-2);
}

.service-icon {
    color: var(--brand);
    display: flex;
}

.service-label {
    font-size: 11px;
    color: var(--ink);
    white-space: nowrap;
}

.service-count {
    position: absolute;
    top: 6px;
    right: 6px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 9px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.info-grid {
    margin-top: 16px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
}

.info-item {
    padding: 12px 14px;
    border-radius: var(--radius);
    background: var(--fill-2);
    border: 1px solid var(--line-2);
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.info-item span {
    color: var(--muted);
    font-size: 11px;
}

.info-item strong {
    font-size: 14px;
    font-weight: 600;
}

.hint {
    color: var(--muted-2);
    font-size: 11px;
}

.info-grid + .hint {
    display: block;
    margin-top: 12px;
}

.pref-row {
    display: flex;
    align-items: center;
    min-height: 46px;
    border-bottom: 1px solid var(--line-2);
}

.section-head + .pref-row {
    margin-top: 8px;
}

.pref-label {
    width: 128px;
    flex-shrink: 0;
    color: var(--muted);
    font-size: 12px;
}

.pref-static {
    color: var(--ink-2);
    font-size: 13px;
}

.stars {
    display: flex;
    align-items: center;
    gap: 2px;
}

.star-btn {
    color: var(--muted-2);
    display: inline-flex;
    transition: color 0.15s, transform 0.1s;
}

.star-btn:active {
    transform: scale(0.9);
}

.star-btn.active {
    color: var(--warn);
}

.pref-value {
    margin-left: 8px;
    color: var(--ink-2);
    font-size: 12px;
}

.inline-field {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 12px;
}

.mini-input {
    width: 90px;
    height: 34px;
    padding: 0 10px;
    border-radius: 8px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    font-size: 13px;
    outline: none;
}

.mini-input:focus {
    border-color: var(--brand);
    background: var(--card);
}

.mini-input.time {
    width: 118px;
}

.pref-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding-top: 16px;
}

.row-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    min-height: 52px;
    border-top: 1px solid var(--line-2);
}

h3 + .row-item {
    margin-top: 8px;
}

.row-left {
    display: flex;
    align-items: center;
    gap: 10px;
    color: var(--ink-2);
    font-size: 13px;
}

.row-right {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 13px;
}

.mini-btn {
    height: 28px;
    padding: 0 12px;
    border-radius: 8px;
    background: var(--fill);
    color: var(--ink);
    font-size: 11px;
}

.mini-btn:hover {
    background: var(--line);
}

.logout-btn {
    width: 100%;
    height: 44px;
    margin-top: 16px;
    border-radius: 10px;
    background: var(--danger-soft);
    color: var(--danger);
    font-size: 13px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
}

.logout-btn:hover {
    background: #FFE1DF;
}

.notify-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    min-height: 56px;
    border-top: 1px solid var(--line-2);
}

.section-head + .notify-row {
    margin-top: 8px;
}

.notify-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.notify-text span {
    color: var(--ink-2);
    font-size: 13px;
}

.notify-text small {
    color: var(--muted);
    font-size: 11px;
}

.switch {
    width: 44px;
    height: 26px;
    padding: 3px;
    border-radius: 999px;
    background: var(--awake);
    display: flex;
    align-items: center;
    justify-content: flex-start;
    transition: background 0.15s;
}

.switch span {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    background: var(--card);
    box-shadow: 0 1px 2px rgba(17, 17, 26, 0.18);
    transition: transform 0.15s;
}

.switch.on {
    background: var(--brand);
    justify-content: flex-end;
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
    max-width: calc(100vw - 32px);
    background: var(--card);
    border-radius: var(--radius-xl);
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
    font-size: 12px;
    color: var(--muted);
}

.close {
    color: var(--muted);
    display: flex;
}

.dialog-body {
    margin-top: 20px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.field {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.field-label {
    display: block;
    font-size: 12px;
    font-weight: 600;
    color: var(--ink-2);
}

.dialog-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 14px;
}

.dialog-foot {
    margin-top: 24px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}

@media (max-width: 1280px) {
    .profile-grid {
        grid-template-columns: 280px minmax(0, 1fr);
    }
}

@media (max-width: 1080px) {
    .profile-grid {
        grid-template-columns: 1fr;
    }

    .side-col {
        display: grid;
        grid-template-columns: 1fr 1fr;
        align-items: start;
    }
}
</style>

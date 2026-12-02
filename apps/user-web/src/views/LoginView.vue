<template>
    <div class="login-page">
        <section class="brand-side">
            <div class="brand-top">
                <div class="brand-mark">
                    <div class="logo">
                        <AppIcon name="moon" :size="22" />
                    </div>
                    <div class="brand-name">
                        <p class="cn">夜栖</p>
                        <p class="en">N I G H T N E S T</p>
                    </div>
                </div>
                <div class="claim">
                    <h1>夜深了<br />好梦开始的地方</h1>
                    <p class="claim-sub">记录睡眠、聆听声场、与助眠师同行。<br />一个为夜晚而生的睡眠管理空间。</p>
                </div>
                <ul class="abilities">
                    <li v-for="item in abilities" :key="item.title">
                        <span class="ability-icon"><AppIcon :name="item.icon" :size="15" /></span>
                        <span class="ability-text">
                            <strong>{{ item.title }}</strong>
                            <em>{{ item.desc }}</em>
                        </span>
                    </li>
                </ul>
            </div>
            <div class="compliance">
                <p>沪ICP备 2024010293 号 - 3A</p>
                <p>© 2024 夜栖科技 版权所有</p>
            </div>
        </section>

        <section class="form-side">
            <div class="form-wrap">
                <h2 class="form-title">{{ mode === 'register' ? '创建夜栖账号' : '登录夜栖' }}</h2>
                <p class="form-sub">使用手机号登录，同步你的睡眠数据</p>

                <div class="mode-tabs">
                    <button class="mode-tab" :class="{ active: loginType === 'code' }" @click="switchType('code')">验证码登录</button>
                    <button class="mode-tab" :class="{ active: loginType === 'password' }" @click="switchType('password')">密码登录</button>
                </div>

                <div class="fields">
                    <label class="field">
                        <span class="field-label">手机号</span>
                        <div class="phone-input" :class="{ error: errorField === 'phone' }">
                            <span>+86</span>
                            <span class="phone-divider" />
                            <input
                                v-model="phone"
                                maxlength="11"
                                inputmode="numeric"
                                placeholder="请输入手机号"
                                @input="clearError"
                            />
                        </div>
                    </label>

                    <label v-if="loginType === 'code'" class="field">
                        <span class="field-label">验证码</span>
                        <div class="code-input" :class="{ error: errorField === 'code' }">
                            <div class="code-entry">
                                <AppIcon name="shield" :size="16" class="muted" />
                                <input
                                    v-model="code"
                                    maxlength="6"
                                    inputmode="numeric"
                                    placeholder="请输入 6 位验证码"
                                    @input="clearError"
                                />
                            </div>
                            <button class="code-btn" :disabled="counting > 0 || sending" @click="sendCode">
                                {{ counting > 0 ? `${counting}s 后重发` : '获取验证码' }}
                            </button>
                        </div>
                    </label>

                    <label v-else class="field">
                        <span class="field-label">密码</span>
                        <div class="password-input" :class="{ error: errorField === 'password' }">
                            <AppIcon name="lock" :size="16" class="muted" />
                            <input
                                v-model="password"
                                :type="showPassword ? 'text' : 'password'"
                                placeholder="请输入登录密码"
                                @input="clearError"
                            />
                            <button class="eye" @click.prevent="showPassword = !showPassword">
                                <AppIcon :name="showPassword ? 'help' : 'lock'" :size="15" class="muted" />
                            </button>
                        </div>
                    </label>

                    <p v-if="errorMessage" class="error-tip">
                        <AppIcon name="close" :size="13" />{{ errorMessage }}
                    </p>

                    <div class="assist-row">
                        <label class="remember">
                            <input v-model="remember" type="checkbox" />
                            <span class="checkbox"><AppIcon v-if="remember" name="check" :size="11" /></span>
                            <span>7 天内免登录</span>
                        </label>
                        <button class="forgot" @click="openForgot">忘记密码</button>
                    </div>

                    <button class="submit" :disabled="loading || !agreed" @click="submit">
                        {{ loading ? '登录中...' : '登录' }}
                    </button>

                    <p class="register-line">
                        <span>还没有账号？</span>
                        <button @click="openRegister">立即注册</button>
                    </p>
                </div>

                <div class="third-divider">
                    <span class="line" />
                    <span class="divider-text">其他方式</span>
                    <span class="line" />
                </div>

                <div class="third-buttons">
                    <button class="third-btn" @click="thirdParty('微信')">
                        <AppIcon name="wechat" :size="17" class="wechat" />
                        微信登录
                    </button>
                    <button class="third-btn" @click="thirdParty('Apple')">
                        <AppIcon name="apple" :size="17" />
                        Apple 登录
                    </button>
                </div>

                <label class="agreement">
                    <input v-model="agreed" type="checkbox" />
                    <span class="checkbox"><AppIcon v-if="agreed" name="check" :size="11" /></span>
                    <span class="agree-text">
                        我已阅读并同意
                        <button>《用户服务协议》</button>
                        与
                        <button>《隐私政策》</button>
                    </span>
                </label>
            </div>
        </section>

        <transition name="fade">
            <div v-if="dialog" class="dialog-mask" @click.self="dialog = ''">
                <div class="dialog">
                    <div class="dialog-head">
                        <h3>{{ dialog === 'register' ? '注册夜栖' : '找回密码' }}</h3>
                        <button class="dialog-close" @click="dialog = ''"><AppIcon name="close" :size="18" /></button>
                    </div>
                    <p class="dialog-sub">
                        {{ dialog === 'register' ? '注册后将同步你的睡眠记录与计划进度' : '验证手机号后即可设置新密码' }}
                    </p>
                    <div class="dialog-fields">
                        <label class="field">
                            <span class="field-label">手机号</span>
                            <input v-model="dialogPhone" class="input" maxlength="11" placeholder="请输入手机号" />
                        </label>
                        <label class="field">
                            <span class="field-label">验证码</span>
                            <div class="dialog-code">
                                <input v-model="dialogCode" class="input" maxlength="6" placeholder="请输入验证码" />
                                <button class="btn btn-ghost" :disabled="dialogCounting > 0" @click="sendDialogCode">
                                    {{ dialogCounting > 0 ? `${dialogCounting}s` : '获取验证码' }}
                                </button>
                            </div>
                        </label>
                        <label class="field">
                            <span class="field-label">{{ dialog === 'register' ? '设置密码' : '新密码' }}</span>
                            <input v-model="dialogPassword" class="input" type="password" placeholder="至少 8 位字符" />
                        </label>
                    </div>
                    <button class="submit dialog-submit" :disabled="dialogLoading" @click="submitDialog">
                        {{ dialogLoading ? '提交中...' : dialog === 'register' ? '注册并登录' : '重置密码' }}
                    </button>
                </div>
            </div>
        </transition>
    </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { authApi } from '../api'
import { useUserStore } from '../stores/user'
import { toast } from '../utils/toast'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const abilities = [
    { icon: 'chart', title: '可视化睡眠日报与周报', desc: '深睡、REM、规律度一屏看清' },
    { icon: 'headphone', title: '2000+ 助眠音频与混音', desc: '白噪音、自然声、冥想与故事' },
    { icon: 'user', title: '1 对 1 助眠师咨询', desc: '持证助眠师，图文 / 语音 / 视频' }
]

const loginType = ref<'code' | 'password'>('code')
const phone = ref('')
const code = ref('')
const password = ref('')
const showPassword = ref(false)
const remember = ref(false)
const agreed = ref(false)
const loading = ref(false)
const sending = ref(false)
const counting = ref(0)
const errorMessage = ref('')
const errorField = ref('')

const dialog = ref<'' | 'register' | 'forgot'>('')
const dialogPhone = ref('')
const dialogCode = ref('')
const dialogPassword = ref('')
const dialogLoading = ref(false)
const dialogCounting = ref(0)

function switchType(type: 'code' | 'password') {
    loginType.value = type
    clearError()
}

function clearError() {
    errorMessage.value = ''
    errorField.value = ''
}

function startCountdown(target: typeof counting, seconds: number) {
    target.value = seconds
    const timer = window.setInterval(() => {
        target.value -= 1
        if (target.value <= 0) {
            window.clearInterval(timer)
        }
    }, 1000)
}

async function sendCode() {
    if (!/^1\d{10}$/.test(phone.value)) {
        errorField.value = 'phone'
        errorMessage.value = '请输入正确的 11 位手机号'
        return
    }
    sending.value = true
    try {
        const data: any = await authApi.captcha(phone.value)
        startCountdown(counting, 60)
        toast.success(`验证码已发送：${data?.devCode || '123456'}（开发环境）`)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        sending.value = false
    }
}

async function submit() {
    if (!/^1\d{10}$/.test(phone.value)) {
        errorField.value = 'phone'
        errorMessage.value = '请输入正确的 11 位手机号'
        return
    }
    if (loginType.value === 'code' && !code.value) {
        errorField.value = 'code'
        errorMessage.value = '请输入验证码'
        return
    }
    if (loginType.value === 'password' && !password.value) {
        errorField.value = 'password'
        errorMessage.value = '请输入密码'
        return
    }
    if (!agreed.value) {
        errorMessage.value = '请先阅读并同意用户服务协议与隐私政策'
        return
    }
    loading.value = true
    clearError()
    try {
        const payload = loginType.value === 'code'
            ? { phone: phone.value, code: code.value }
            : { phone: phone.value, password: password.value }
        const data: any = await authApi.login(payload)
        store.login(data.token, data.user, remember.value)
        toast.success('欢迎回来，好梦开始的地方')
        const redirect = (route.query.redirect as string) || '/'
        router.push(redirect)
    } catch (error: any) {
        errorField.value = loginType.value === 'code' ? 'code' : 'password'
        errorMessage.value = error.message
    } finally {
        loading.value = false
    }
}

function openRegister() {
    dialog.value = 'register'
    dialogPhone.value = phone.value
    dialogCode.value = ''
    dialogPassword.value = ''
}

function openForgot() {
    dialog.value = 'forgot'
    dialogPhone.value = phone.value
    dialogCode.value = ''
    dialogPassword.value = ''
}

async function sendDialogCode() {
    if (!/^1\d{10}$/.test(dialogPhone.value)) {
        toast.error('请输入正确的手机号')
        return
    }
    try {
        const data: any = await authApi.captcha(dialogPhone.value)
        startCountdown(dialogCounting, 60)
        toast.success(`验证码已发送：${data?.devCode || '123456'}（开发环境）`)
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function submitDialog() {
    if (!/^1\d{10}$/.test(dialogPhone.value)) {
        toast.error('请输入正确的手机号')
        return
    }
    if (!dialogCode.value) {
        toast.error('请输入验证码')
        return
    }
    if (!dialogPassword.value || dialogPassword.value.length < 8) {
        toast.error('密码至少 8 位')
        return
    }
    dialogLoading.value = true
    try {
        if (dialog.value === 'register') {
            const data: any = await authApi.register({
                phone: dialogPhone.value,
                code: dialogCode.value,
                password: dialogPassword.value
            })
            store.login(data.token, data.user, true)
            toast.success('注册成功，欢迎来到夜栖')
            router.push('/')
        } else {
            await authApi.resetPassword({
                phone: dialogPhone.value,
                code: dialogCode.value,
                newPassword: dialogPassword.value
            })
            toast.success('密码已重置，请使用新密码登录')
            dialog.value = ''
            loginType.value = 'password'
            phone.value = dialogPhone.value
            password.value = ''
        }
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        dialogLoading.value = false
    }
}

function thirdParty(name: string) {
    toast.info(`${name}登录将在后续版本开放`)
}
</script>

<style scoped>
.login-page {
    display: flex;
    min-height: 100vh;
    background: #fff;
}

.brand-side {
    width: 560px;
    flex-shrink: 0;
    background: #0B0B10;
    padding: 48px 56px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
}

.brand-mark {
    display: flex;
    align-items: center;
    gap: 12px;
}

.logo {
    width: 40px;
    height: 40px;
    border-radius: 13px;
    background: #5E5CE6;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
}

.brand-name .cn {
    font-size: 18px;
    font-weight: 600;
    color: #fff;
    line-height: 1.3;
}

.brand-name .en {
    margin-top: 1px;
    font-size: 10px;
    letter-spacing: 0.2em;
    color: #6E6E73;
}

.claim {
    padding-top: 120px;
}

.claim h1 {
    font-size: 40px;
    font-weight: 600;
    line-height: 1.35;
    letter-spacing: -0.03em;
    color: #fff;
}

.claim-sub {
    margin-top: 18px;
    font-size: 15px;
    line-height: 1.73;
    color: #8E8E93;
}

.abilities {
    padding-top: 48px;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.abilities li {
    display: flex;
    align-items: flex-start;
    gap: 12px;
}

.ability-icon {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #A5A3F5;
}

.ability-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.ability-text strong {
    font-size: 14px;
    font-weight: 600;
    color: #fff;
}

.ability-text em {
    font-size: 12px;
    font-style: normal;
    color: #6E6E73;
}

.compliance {
    padding-top: 48px;
    display: flex;
    flex-direction: column;
    gap: 4px;
    font-size: 11px;
    color: #48484A;
}

.compliance p:last-child {
    color: #3A3A60;
}

.form-side {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 64px 40px;
}

.form-wrap {
    width: 380px;
    padding-bottom: 20px;
}

.form-title {
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.023em;
    color: var(--ink);
}

.form-sub {
    margin-top: 8px;
    font-size: 14px;
    color: var(--muted);
}

.mode-tabs {
    margin-top: 28px;
    display: flex;
    padding: 4px;
    border-radius: 11px;
    background: var(--fill);
}

.mode-tab {
    flex: 1;
    height: 32px;
    border-radius: 8px;
    font-size: 13px;
    color: var(--muted);
}

.mode-tab.active {
    background: #fff;
    color: var(--ink);
    font-weight: 600;
    box-shadow: 0 1px 2px rgba(17, 17, 26, 0.05);
}

.fields {
    margin-top: 24px;
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.field {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.field-label {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink-2);
}

.phone-input,
.code-input,
.password-input {
    height: 48px;
    border-radius: 12px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 0 16px;
}

.phone-input input,
.password-input input,
.code-entry input {
    flex: 1;
    border: none;
    outline: none;
    background: transparent;
    font-size: 14px;
    min-width: 0;
}

.phone-input span:first-child {
    font-size: 14px;
    color: var(--ink);
}

.phone-divider {
    width: 1px;
    height: 16px;
    background: #E5E5EA;
}

.phone-input:focus-within,
.code-input:focus-within,
.password-input:focus-within {
    border-color: var(--brand);
    background: #fff;
}

.phone-input.error,
.code-input.error,
.password-input.error {
    border-color: var(--danger);
    background: #fff;
}

.code-entry {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
}

.code-btn {
    flex-shrink: 0;
    height: 28px;
    padding: 0 12px;
    border-radius: 8px;
    background: var(--fill);
    color: var(--muted);
    font-size: 12px;
}

.code-btn:not([disabled]):hover {
    color: var(--brand);
}

.password-input .eye {
    display: flex;
    align-items: center;
}

.error-tip {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--danger);
    font-size: 12px;
}

.assist-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.remember {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--muted);
    font-size: 12px;
    cursor: pointer;
}

.remember input,
.agreement input {
    display: none;
}

.checkbox {
    width: 16px;
    height: 16px;
    border-radius: 5px;
    border: 1px solid #D1D1D6;
    background: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    flex-shrink: 0;
}

.remember input:checked + .checkbox,
.agreement input:checked + .checkbox {
    background: var(--brand);
    border-color: var(--brand);
}

.forgot {
    font-size: 12px;
    color: var(--brand);
}

.submit {
    height: 48px;
    border-radius: 12px;
    background: var(--brand);
    color: #fff;
    font-size: 15px;
    font-weight: 600;
    transition: background 0.15s, opacity 0.15s;
}

.submit:hover:not([disabled]) {
    background: var(--brand-dark);
}

.submit[disabled] {
    opacity: 0.55;
    cursor: not-allowed;
}

.register-line {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    font-size: 12px;
    color: var(--muted);
}

.register-line button {
    color: var(--brand);
    font-size: 12px;
    font-weight: 600;
}

.third-divider {
    margin-top: 32px;
    display: flex;
    align-items: center;
    gap: 12px;
}

.third-divider .line {
    flex: 1;
    height: 1px;
    background: var(--line);
}

.divider-text {
    font-size: 11px;
    color: #C7C7CC;
}

.third-buttons {
    margin-top: 16px;
    display: flex;
    gap: 12px;
}

.third-btn {
    flex: 1;
    height: 44px;
    border: 1px solid var(--line);
    border-radius: 12px;
    background: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    font-size: 13px;
    color: var(--ink);
}

.third-btn:hover {
    background: var(--fill-2);
}

.wechat {
    color: #07C160;
}

.agreement {
    margin-top: 28px;
    display: flex;
    align-items: flex-start;
    gap: 8px;
    font-size: 12px;
    color: var(--muted);
    cursor: pointer;
}

.agreement .checkbox {
    margin-top: 2px;
}

.agree-text {
    line-height: 1.5;
}

.agree-text button {
    color: var(--brand);
    font-size: 12px;
}

.dialog-mask {
    position: fixed;
    inset: 0;
    background: rgba(11, 11, 16, 0.38);
    z-index: 100;
    display: flex;
    align-items: center;
    justify-content: center;
}

.dialog {
    width: 420px;
    background: #fff;
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
}

.dialog-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.dialog-head h3 {
    font-size: 20px;
    font-weight: 600;
}

.dialog-close {
    color: var(--muted);
}

.dialog-sub {
    margin-top: 6px;
    font-size: 12px;
    color: var(--muted);
}

.dialog-fields {
    margin-top: 20px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.dialog-code {
    display: flex;
    gap: 10px;
}

.dialog-code .input {
    flex: 1;
}

.dialog-submit {
    margin-top: 22px;
    width: 100%;
}
</style>

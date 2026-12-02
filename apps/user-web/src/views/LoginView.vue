<template>
    <div class="login-page">
        <div class="glow-layer" aria-hidden="true">
            <span class="glow glow-a" />
            <span class="glow glow-b" />
            <span class="glow glow-c" />
        </div>

        <div class="login-shell">
            <section class="brand-side">
                <div class="brand-inner">
                    <div class="claim">
                        <h1>夜深了<br />好梦开始的地方</h1>
                        <p class="claim-sub">记录睡眠、聆听声场、与助眠师同行。<br />一个为夜晚而生的睡眠管理空间。</p>
                    </div>
                    <ul class="abilities">
                        <li v-for="item in abilities" :key="item.title">
                            <span class="ability-icon"><AppIcon :name="item.icon" :size="16" /></span>
                            <span class="ability-text">
                                <strong>{{ item.title }}</strong>
                                <em>{{ item.desc }}</em>
                            </span>
                        </li>
                    </ul>
                </div>
                <div class="brand-foot">
                    <div class="brand-tags">
                        <span>睡眠监测</span>
                        <span>助眠声场</span>
                        <span>1 对 1 咨询</span>
                        <span>24 小时在线</span>
                    </div>
                    <div class="compliance">
                        <p>沪ICP备 2024010293 号 - 3A</p>
                        <p>© 2024 夜栖科技 版权所有</p>
                    </div>
                </div>
            </section>

            <section class="form-side">
                <div class="form-brand">
                    <div class="brand-logo">
                        <span class="spark spark-a" />
                        <span class="spark spark-b" />
                        <span class="spark spark-c" />
                        <svg class="moon-svg" viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z" />
                        </svg>
                    </div>
                    <div class="brand-meta">
                        <p class="form-brand-name">夜栖</p>
                        <p class="form-brand-tag">为夜晚而生的睡眠管理空间</p>
                    </div>
                </div>

                <div class="form-card">
                    <transition name="view" mode="out-in">
                        <div v-if="view === 'login'" key="login" class="view-panel">
                            <h2 class="form-title">欢迎回来</h2>
                            <p class="form-sub">登录你的夜栖账号，继续你的好眠旅程</p>

                            <div class="mode-tabs">
                                <button class="mode-tab" :class="{ active: loginType === 'code' }" @click="switchType('code')">验证码登录</button>
                                <button class="mode-tab" :class="{ active: loginType === 'password' }" @click="switchType('password')">密码登录</button>
                            </div>

                            <div class="fields">
                                <div class="input-shell" :class="{ error: errorField === 'phone' }">
                                    <AppIcon name="phone" :size="16" class="field-icon" />
                                    <input
                                        v-model="phone"
                                        maxlength="11"
                                        inputmode="numeric"
                                        placeholder="请输入手机号"
                                        @input="clearError"
                                    />
                                </div>

                                <div v-if="loginType === 'code'" class="input-shell" :class="{ error: errorField === 'code' }">
                                    <AppIcon name="shield" :size="16" class="field-icon" />
                                    <input
                                        v-model="code"
                                        maxlength="6"
                                        inputmode="numeric"
                                        placeholder="请输入 6 位验证码"
                                        @input="clearError"
                                    />
                                    <button class="code-btn" :disabled="counting > 0 || sending" @click="sendLoginCode">
                                        {{ counting > 0 ? `${counting}s 后重发` : '获取验证码' }}
                                    </button>
                                </div>

                                <div v-else class="input-shell" :class="{ error: errorField === 'password' }">
                                    <AppIcon name="lock" :size="16" class="field-icon" />
                                    <input
                                        v-model="password"
                                        :type="showPassword ? 'text' : 'password'"
                                        placeholder="请输入登录密码"
                                        @input="clearError"
                                    />
                                    <button class="eye" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">
                                        <i class="iconfont" :class="showPassword ? 'icon-biyanjing' : 'icon-yanjing_xianshi'" />
                                    </button>
                                </div>

                                <p v-if="errorMessage" class="error-tip">
                                    <AppIcon name="close" :size="13" />{{ errorMessage }}
                                </p>

                                <div class="assist-row">
                                    <label class="remember">
                                        <input v-model="remember" type="checkbox" />
                                        <span class="checkbox"><AppIcon v-if="remember" name="check" :size="11" /></span>
                                        <span>7 天内免登录</span>
                                    </label>
                                    <button class="forgot" @click="switchView('forgot')">忘记密码？</button>
                                </div>

                                <button class="submit" :disabled="loading || !agreed" @click="submitLogin">
                                    {{ loading ? '登录中...' : '登录' }}
                                </button>
                            </div>

                            <div class="third-divider">
                                <span class="line" />
                                <span class="divider-text">或使用以下方式登录</span>
                                <span class="line" />
                            </div>

                            <div class="social-row">
                                <button class="social-btn apple" aria-label="Apple 登录" @click="thirdParty('Apple')">
                                    <i class="iconfont icon-pingguo" />
                                </button>
                                <button class="social-btn wechat" aria-label="微信登录" @click="thirdParty('微信')">
                                    <i class="iconfont icon-weixin" />
                                </button>
                                <button class="social-btn qq" aria-label="QQ 登录" @click="thirdParty('QQ')">
                                    <i class="iconfont icon-QQ" />
                                </button>
                            </div>

                            <p class="register-line">
                                <span>还没有账号？</span>
                                <button @click="switchView('register')">立即注册</button>
                            </p>
                        </div>

                        <div v-else-if="view === 'register'" key="register" class="view-panel">
                            <h2 class="form-title">创建账号</h2>
                            <p class="form-sub">注册后即可同步你的睡眠记录与计划进度</p>

                            <div class="fields">
                                <div class="input-shell" :class="{ error: errorField === 'registerPhone' }">
                                    <AppIcon name="phone" :size="16" class="field-icon" />
                                    <input
                                        v-model="registerPhone"
                                        maxlength="11"
                                        inputmode="numeric"
                                        placeholder="请输入手机号"
                                        @input="clearError"
                                    />
                                </div>

                                <div class="input-shell" :class="{ error: errorField === 'registerCode' }">
                                    <AppIcon name="shield" :size="16" class="field-icon" />
                                    <input
                                        v-model="registerCode"
                                        maxlength="6"
                                        inputmode="numeric"
                                        placeholder="请输入 6 位验证码"
                                        @input="clearError"
                                    />
                                    <button class="code-btn" :disabled="registerCounting > 0 || registerSending" @click="sendRegisterCode">
                                        {{ registerCounting > 0 ? `${registerCounting}s 后重发` : '获取验证码' }}
                                    </button>
                                </div>

                                <div class="input-shell" :class="{ error: errorField === 'registerPassword' }">
                                    <AppIcon name="lock" :size="16" class="field-icon" />
                                    <input
                                        v-model="registerPassword"
                                        :type="showRegisterPassword ? 'text' : 'password'"
                                        placeholder="请设置密码（至少 8 位）"
                                        @input="clearError"
                                    />
                                    <button class="eye" :aria-label="showRegisterPassword ? '隐藏密码' : '显示密码'" @click="showRegisterPassword = !showRegisterPassword">
                                        <i class="iconfont" :class="showRegisterPassword ? 'icon-biyanjing' : 'icon-yanjing_xianshi'" />
                                    </button>
                                </div>

                                <p v-if="errorMessage" class="error-tip">
                                    <AppIcon name="close" :size="13" />{{ errorMessage }}
                                </p>

                                <button class="submit" :disabled="registerLoading || !agreed" @click="submitRegister">
                                    {{ registerLoading ? '注册中...' : '注册并登录' }}
                                </button>
                            </div>

                            <div class="third-divider">
                                <span class="line" />
                                <span class="divider-text">或使用以下方式注册</span>
                                <span class="line" />
                            </div>

                            <div class="social-row">
                                <button class="social-btn apple" aria-label="Apple 注册" @click="thirdParty('Apple')">
                                    <i class="iconfont icon-pingguo" />
                                </button>
                                <button class="social-btn wechat" aria-label="微信注册" @click="thirdParty('微信')">
                                    <i class="iconfont icon-weixin" />
                                </button>
                                <button class="social-btn qq" aria-label="QQ 注册" @click="thirdParty('QQ')">
                                    <i class="iconfont icon-QQ" />
                                </button>
                            </div>

                            <p class="register-line">
                                <span>已有账号？</span>
                                <button @click="switchView('login')">返回登录</button>
                            </p>
                        </div>

                        <div v-else key="forgot" class="view-panel">
                            <h2 class="form-title">找回密码</h2>
                            <p class="form-sub">验证手机号后，设置一个新的登录密码</p>

                            <div class="fields">
                                <div class="input-shell" :class="{ error: errorField === 'forgotPhone' }">
                                    <AppIcon name="phone" :size="16" class="field-icon" />
                                    <input
                                        v-model="forgotPhone"
                                        maxlength="11"
                                        inputmode="numeric"
                                        placeholder="请输入注册手机号"
                                        @input="clearError"
                                    />
                                </div>

                                <div class="input-shell" :class="{ error: errorField === 'forgotCode' }">
                                    <AppIcon name="shield" :size="16" class="field-icon" />
                                    <input
                                        v-model="forgotCode"
                                        maxlength="6"
                                        inputmode="numeric"
                                        placeholder="请输入 6 位验证码"
                                        @input="clearError"
                                    />
                                    <button class="code-btn" :disabled="forgotCounting > 0 || forgotSending" @click="sendForgotCode">
                                        {{ forgotCounting > 0 ? `${forgotCounting}s 后重发` : '获取验证码' }}
                                    </button>
                                </div>

                                <div class="input-shell" :class="{ error: errorField === 'forgotPassword' }">
                                    <AppIcon name="lock" :size="16" class="field-icon" />
                                    <input
                                        v-model="forgotPassword"
                                        :type="showForgotPassword ? 'text' : 'password'"
                                        placeholder="请输入新密码（至少 8 位）"
                                        @input="clearError"
                                    />
                                    <button class="eye" :aria-label="showForgotPassword ? '隐藏密码' : '显示密码'" @click="showForgotPassword = !showForgotPassword">
                                        <i class="iconfont" :class="showForgotPassword ? 'icon-biyanjing' : 'icon-yanjing_xianshi'" />
                                    </button>
                                </div>

                                <p v-if="errorMessage" class="error-tip">
                                    <AppIcon name="close" :size="13" />{{ errorMessage }}
                                </p>

                                <button class="submit" :disabled="forgotLoading" @click="submitForgot">
                                    {{ forgotLoading ? '提交中...' : '重置密码' }}
                                </button>
                            </div>

                            <p class="register-line">
                                <span>想起密码了？</span>
                                <button @click="switchView('login')">返回登录</button>
                            </p>
                        </div>
                    </transition>
                </div>

                <label v-if="view !== 'forgot'" class="agreement">
                    <input v-model="agreed" type="checkbox" />
                    <span class="checkbox"><AppIcon v-if="agreed" name="check" :size="11" /></span>
                    <span class="agree-text">
                        我已阅读并同意
                        <button>《用户服务协议》</button>
                        与
                        <button>《隐私政策》</button>
                    </span>
                </label>
            </section>
        </div>

        <AiAssistant />
    </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import AiAssistant from '../components/AiAssistant.vue'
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

const view = ref<'login' | 'register' | 'forgot'>('login')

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

const registerPhone = ref('')
const registerCode = ref('')
const registerPassword = ref('')
const showRegisterPassword = ref(false)
const registerLoading = ref(false)
const registerSending = ref(false)
const registerCounting = ref(0)

const forgotPhone = ref('')
const forgotCode = ref('')
const forgotPassword = ref('')
const showForgotPassword = ref(false)
const forgotLoading = ref(false)
const forgotSending = ref(false)
const forgotCounting = ref(0)

const errorMessage = ref('')
const errorField = ref('')

function switchView(next: 'login' | 'register' | 'forgot') {
    view.value = next
    clearError()
}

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

async function requestCode(
    targetPhone: string,
    counter: typeof counting,
    busy: typeof sending,
    field: string
) {
    if (!/^1\d{10}$/.test(targetPhone)) {
        errorField.value = field
        errorMessage.value = '请输入正确的 11 位手机号'
        return
    }
    busy.value = true
    try {
        const data: any = await authApi.captcha(targetPhone)
        startCountdown(counter, 60)
        toast.success(`验证码已发送：${data?.devCode || '123456'}（开发环境）`)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        busy.value = false
    }
}

function sendLoginCode() {
    return requestCode(phone.value, counting, sending, 'phone')
}

function sendRegisterCode() {
    return requestCode(registerPhone.value, registerCounting, registerSending, 'registerPhone')
}

function sendForgotCode() {
    return requestCode(forgotPhone.value, forgotCounting, forgotSending, 'forgotPhone')
}

async function submitLogin() {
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
        router.push((route.query.redirect as string) || '/')
    } catch (error: any) {
        errorField.value = loginType.value === 'code' ? 'code' : 'password'
        errorMessage.value = error.message
    } finally {
        loading.value = false
    }
}

async function submitRegister() {
    if (!/^1\d{10}$/.test(registerPhone.value)) {
        errorField.value = 'registerPhone'
        errorMessage.value = '请输入正确的 11 位手机号'
        return
    }
    if (!registerCode.value) {
        errorField.value = 'registerCode'
        errorMessage.value = '请输入验证码'
        return
    }
    if (!registerPassword.value || registerPassword.value.length < 8) {
        errorField.value = 'registerPassword'
        errorMessage.value = '密码至少 8 位'
        return
    }
    if (!agreed.value) {
        errorMessage.value = '请先阅读并同意用户服务协议与隐私政策'
        return
    }
    registerLoading.value = true
    clearError()
    try {
        const data: any = await authApi.register({
            phone: registerPhone.value,
            code: registerCode.value,
            password: registerPassword.value
        })
        store.login(data.token, data.user, true)
        toast.success('注册成功，欢迎来到夜栖')
        router.push((route.query.redirect as string) || '/')
    } catch (error: any) {
        errorField.value = 'registerCode'
        errorMessage.value = error.message
    } finally {
        registerLoading.value = false
    }
}

async function submitForgot() {
    if (!/^1\d{10}$/.test(forgotPhone.value)) {
        errorField.value = 'forgotPhone'
        errorMessage.value = '请输入正确的 11 位手机号'
        return
    }
    if (!forgotCode.value) {
        errorField.value = 'forgotCode'
        errorMessage.value = '请输入验证码'
        return
    }
    if (!forgotPassword.value || forgotPassword.value.length < 8) {
        errorField.value = 'forgotPassword'
        errorMessage.value = '密码至少 8 位'
        return
    }
    forgotLoading.value = true
    clearError()
    try {
        await authApi.resetPassword({
            phone: forgotPhone.value,
            code: forgotCode.value,
            newPassword: forgotPassword.value
        })
        toast.success('密码已重置，请使用新密码登录')
        phone.value = forgotPhone.value
        password.value = ''
        loginType.value = 'password'
        switchView('login')
    } catch (error: any) {
        errorField.value = 'forgotCode'
        errorMessage.value = error.message
    } finally {
        forgotLoading.value = false
    }
}

function thirdParty(name: string) {
    toast.info(`${name}${view.value === 'register' ? '注册' : '登录'}将在后续版本开放`)
}
</script>

<style scoped>
.login-page {
    position: relative;
    min-height: 100vh;
    min-height: 100dvh;
    display: flex;
    align-items: flex-start;
    justify-content: center;
    padding: clamp(16px, 4vh, 40px) 24px;
    background: var(--bg);
}

.glow-layer {
    position: absolute;
    inset: 0;
    overflow: hidden;
    pointer-events: none;
}

.glow {
    position: absolute;
    border-radius: 999px;
    filter: blur(70px);
}

.glow-a {
    width: 380px;
    height: 380px;
    top: -120px;
    left: -100px;
    background: rgba(94, 92, 230, 0.16);
}

.glow-b {
    width: 320px;
    height: 320px;
    bottom: -110px;
    right: -80px;
    background: rgba(185, 184, 245, 0.35);
}

.glow-c {
    width: 220px;
    height: 220px;
    top: 42%;
    left: 6%;
    background: rgba(94, 92, 230, 0.08);
}

.login-shell {
    position: relative;
    z-index: 1;
    display: flex;
    width: min(1040px, 100%);
    min-height: min(660px, calc(100vh - 48px));
    margin: auto;
    background: var(--card);
    border-radius: 28px;
    overflow: hidden;
    box-shadow: 0 30px 80px rgba(17, 17, 26, 0.14);
}

.brand-side {
    width: 400px;
    flex-shrink: 0;
    padding: 44px 44px 32px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    background:
        radial-gradient(circle at 15% 0%, rgba(94, 92, 230, 0.5), transparent 55%),
        radial-gradient(circle at 92% 100%, rgba(122, 120, 232, 0.35), transparent 52%),
        #0B0B10;
}

.claim h1 {
    font-size: 34px;
    font-weight: 600;
    line-height: 1.4;
    letter-spacing: -0.03em;
    color: #fff;
}

.claim-sub {
    margin-top: 16px;
    font-size: 14px;
    line-height: 1.75;
    color: #8E8E93;
}

.abilities {
    margin-top: 40px;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.abilities li {
    display: flex;
    align-items: flex-start;
    gap: 14px;
}

.ability-icon {
    width: 36px;
    height: 36px;
    border-radius: 11px;
    border: 1px solid rgba(255, 255, 255, 0.1);
    background: rgba(255, 255, 255, 0.04);
    display: flex;
    align-items: center;
    justify-content: center;
    color: #A5A3F5;
    flex-shrink: 0;
}

.ability-text {
    display: flex;
    flex-direction: column;
    gap: 3px;
    padding-top: 1px;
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

.brand-foot {
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.brand-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.brand-tags span {
    height: 26px;
    padding: 0 12px;
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.07);
    border: 1px solid rgba(255, 255, 255, 0.08);
    font-size: 11px;
    color: rgba(255, 255, 255, 0.72);
}

.compliance {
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
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 18px;
    padding: clamp(24px, 4vh, 40px) 40px;
    background: var(--fill-2);
}

.form-brand {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 14px;
}

.brand-logo {
    position: relative;
    width: 54px;
    height: 54px;
    border-radius: 17px;
    background: #fff;
    border: 1px solid var(--line);
    box-shadow: 0 10px 22px rgba(17, 17, 26, 0.12);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    animation: logoFloat 4s ease-in-out infinite;
}

.moon-svg {
    width: 27px;
    height: 27px;
    fill: #111114;
}

.spark {
    position: absolute;
    background: var(--brand);
    clip-path: polygon(50% 0%, 61% 39%, 100% 50%, 61% 61%, 50% 100%, 39% 61%, 0% 50%, 39% 39%);
    opacity: 0.9;
    animation: sparkle 2.6s ease-in-out infinite;
}

.spark-a {
    width: 11px;
    height: 11px;
    top: -6px;
    right: -4px;
}

.spark-b {
    width: 7px;
    height: 7px;
    bottom: -4px;
    left: -5px;
    animation-delay: 0.9s;
}

.spark-c {
    width: 6px;
    height: 6px;
    top: 9px;
    left: -9px;
    animation-delay: 1.6s;
}

.brand-meta {
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.form-brand-name {
    font-size: 22px;
    font-weight: 700;
    letter-spacing: 0.06em;
    line-height: 1.2;
    color: var(--ink);
}

.form-brand-tag {
    font-size: 12px;
    color: var(--muted);
}

.form-card {
    width: 100%;
    max-width: 396px;
    padding: 26px 26px 22px;
    background: var(--card);
    border: 1px solid var(--line);
    border-radius: 22px;
    box-shadow: 0 16px 40px rgba(17, 17, 26, 0.06);
}

.view-panel {
    width: 100%;
}

.form-title {
    font-size: 22px;
    font-weight: 600;
    letter-spacing: -0.02em;
    text-align: center;
    color: var(--ink);
}

.form-sub {
    margin-top: 6px;
    font-size: 13px;
    text-align: center;
    color: var(--muted);
}

.mode-tabs {
    margin-top: 18px;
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
    background: var(--card);
    color: var(--ink);
    font-weight: 600;
    box-shadow: 0 1px 2px rgba(17, 17, 26, 0.05);
}

.fields {
    margin-top: 18px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.input-shell {
    height: 46px;
    border-radius: 12px;
    border: 1px solid transparent;
    background: var(--fill);
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 14px;
    transition: border-color 0.15s, background 0.15s;
}

.field-icon {
    color: var(--muted-2);
}

.input-shell input {
    flex: 1;
    min-width: 0;
    border: none;
    outline: none;
    background: transparent;
    font-size: 14px;
}

.input-shell input::placeholder {
    color: var(--muted-2);
}

.input-shell:focus-within {
    border-color: var(--brand);
    background: var(--card);
}

.input-shell:focus-within .field-icon {
    color: var(--brand);
}

.input-shell.error {
    border-color: var(--danger);
    background: var(--card);
}

.code-btn {
    flex-shrink: 0;
    height: 28px;
    padding: 0 10px;
    border-radius: 8px;
    background: var(--card);
    color: var(--brand);
    font-size: 12px;
    border: 1px solid var(--line);
}

.code-btn:not([disabled]):hover {
    border-color: var(--brand);
}

.code-btn[disabled] {
    color: var(--muted-2);
    cursor: not-allowed;
}

.eye {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    color: var(--muted);
    transition: color 0.15s;
}

.eye:hover {
    color: var(--brand);
}

.eye .iconfont {
    font-size: 18px;
    line-height: 1;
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
    background: var(--card);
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
    width: 100%;
    height: 46px;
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

.third-divider {
    margin-top: 22px;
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
    color: var(--muted-2);
    white-space: nowrap;
}

.social-row {
    margin-top: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 18px;
}

.social-btn {
    width: 44px;
    height: 44px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    transition: transform 0.15s, box-shadow 0.15s;
}

.social-btn .iconfont {
    font-size: 22px;
    line-height: 1;
}

.social-btn:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 18px rgba(17, 17, 26, 0.16);
}

.social-btn.apple {
    background: #111114;
}

.social-btn.wechat {
    background: #09BB07;
}

.social-btn.qq {
    background: #12B7F5;
}

.register-line {
    margin-top: 18px;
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

.agreement {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    max-width: 396px;
    font-size: 11px;
    color: var(--muted);
    cursor: pointer;
}

.agreement .checkbox {
    margin-top: 1px;
}

.agree-text {
    line-height: 1.5;
}

.agree-text button {
    color: var(--brand);
    font-size: 11px;
}

.view-enter-active,
.view-leave-active {
    transition: opacity 0.18s ease, transform 0.18s ease;
}

.view-enter-from {
    opacity: 0;
    transform: translateX(10px);
}

.view-leave-to {
    opacity: 0;
    transform: translateX(-10px);
}

@keyframes logoFloat {
    0%, 100% {
        transform: translateY(0);
    }
    50% {
        transform: translateY(-5px);
    }
}

@keyframes sparkle {
    0%, 100% {
        opacity: 0.25;
        transform: scale(0.7);
    }
    50% {
        opacity: 1;
        transform: scale(1);
    }
}

@media (prefers-reduced-motion: reduce) {
    .brand-logo,
    .spark {
        animation: none;
    }
}

@media (max-height: 820px) and (min-width: 941px) {
    .login-page {
        padding: 16px 24px;
    }

    .brand-side {
        padding: 32px 40px 26px;
    }

    .claim h1 {
        font-size: 30px;
    }

    .abilities {
        margin-top: 28px;
        gap: 15px;
    }

    .brand-foot {
        gap: 14px;
    }

    .form-side {
        padding: 22px 36px;
        gap: 14px;
    }

    .form-card {
        padding: 22px 24px 20px;
    }

    .brand-logo {
        width: 48px;
        height: 48px;
        border-radius: 15px;
    }

    .moon-svg {
        width: 24px;
        height: 24px;
    }

    .form-brand-name {
        font-size: 20px;
    }
}

@media (max-width: 940px) {
    .login-page {
        padding: 20px 16px;
    }

    .login-shell {
        width: min(460px, 100%);
        min-height: 0;
        border-radius: 24px;
    }

    .brand-side {
        display: none;
    }

    .form-side {
        padding: 28px 22px 24px;
        gap: 16px;
        background: var(--card);
    }

    .form-card {
        border: none;
        box-shadow: none;
        padding: 4px 2px 0;
        max-width: 100%;
    }

    .agreement {
        max-width: 100%;
    }
}
</style>

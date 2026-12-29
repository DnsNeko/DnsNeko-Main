<template>
  <div class="login-container">
    <div class="lang-switcher">
      <el-dropdown trigger="hover" @command="handleLanguageChange">
        <span class="language-dropdown">
          {{ { 'zh-CN': '中文', 'en-US': 'English', 'ja-JP': '日本語', 'ko-KR': '한국어', 'ru-RU': 'Русский' }[locale] || 'Language' }}
          <el-icon class="el-icon--right">
            <ArrowDown />
          </el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="zh-CN">中文</el-dropdown-item>
            <el-dropdown-item command="en-US">English</el-dropdown-item>
            <el-dropdown-item command="ja-JP">日本語</el-dropdown-item>
            <el-dropdown-item command="ko-KR">한국어</el-dropdown-item>
            <el-dropdown-item command="ru-RU">Русский</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    <div class="login-box">
      <div class="login-header">
        <div class="icon-wrapper">
          <svg t="1777363972389" class="icon" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" p-id="11064" width="36" height="36"><path d="M512 71.274667l373.333333 176.362666v302.698667c0 162.048-133.034667 332.224-344.682666 392.469333l-8.853334 2.453334-19.797333 5.12-20.032-5.184C282.026667 889.045333 146.730667 724.096 138.986667 563.029333l-0.256-6.890666-0.064-308.48L512 71.253333z m-0.021333 70.784l-309.333334 146.112 0.085334 267.136c3.285333 129.6 112.789333 269.354667 288.341333 323.072l8.533333 2.538666 8.661334 2.389334 3.690666 0.96 3.541334-0.896c183.104-48.981333 298.581333-189.141333 305.493333-320.554667l0.256-6.250667 0.085333-6.229333V288.170667L511.978667 142.058667z m104.704 237.141333l45.248 45.248-203.648 203.648-143.296-143.296 45.248-45.248 98.026666 98.048 158.421334-158.4z" fill="#0891B2" p-id="11065"></path></svg>
        </div>
        <h2>{{ t('auth.loginTitle') }}</h2>
        <p>{{ t('auth.loginDesc') }}</p>
      </div>

      <div class="login-method-segmented" v-if="!loginVerificationEnabled">
        <el-segmented v-model="loginMethod" :options="loginMethodOptions" size="large" @change="handleLoginMethodChange" />
      </div>

      <el-form :model="loginForm" :rules="rules" ref="loginFormRef" class="login-form">
        <el-form-item prop="account">
          <el-input
            v-model="loginForm.account"
            :placeholder="t('auth.usernamePlaceholder')"
            size="large"
            clearable
          >
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="loginMethod === 'password'" prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            :placeholder="t('auth.passwordPlaceholder')"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          >
            <template #prefix>
              <el-icon><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="loginMethod === 'code'" prop="secondFactorCode">
          <div class="login-code-row">
            <el-input
              v-model="loginForm.secondFactorCode"
              :placeholder="secondFactorPlaceholder"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><Message /></el-icon>
              </template>
            </el-input>
            <el-button
              size="large"
              :disabled="sendingCode || countdown > 0"
              :loading="sendingCode"
              @click="handleSendLoginEmailCode"
            >
              {{ countdown > 0 ? t('auth.resendCodeCountdown', { seconds: countdown }) : t('auth.sendLoginEmailCode') }}
            </el-button>
          </div>
        </el-form-item>

        <Turnstile
          ref="turnstileRef"
          action="login"
          @success="onTurnstileSuccess"
          @error="onTurnstileError"
          @expired="onTurnstileExpired"
        />

        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            :disabled="turnstileBlocked"
            @click="handleLogin"
            class="login-button"
          >
            {{ t('auth.loginBtn') }}
          </el-button>
        </el-form-item>

        <div class="login-footer">
          <span>{{ t('auth.noAccount') }}</span>
          <el-link type="primary" @click="goToRegister">{{ t('auth.registerLink') }}</el-link>
        </div>

        <div class="back-home">
          <el-link @click="goToHome">
            <el-icon><ArrowLeft /></el-icon>
            {{ t('auth.backHome') }}
          </el-link>
        </div>
      </el-form>
    </div>
    <AuthPageFooter />
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { login, sendLoginEmailCode, type LoginData } from '@/api/auth'
import { getPublicConfig } from '@/api/common'
import { useUserStore } from '@/store/user'
import Turnstile from '@/components/Turnstile.vue'
import AuthPageFooter from '@/components/auth/AuthPageFooter.vue'
import { User, Lock, ArrowLeft, Message, ArrowDown } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const { t, locale } = useI18n()
const loginFormRef = ref<FormInstance>()
const loading = ref(false)
const sendingCode = ref(false)
const turnstileToken = ref('')
const turnstileRef = ref()
const loginVerificationEnabled = ref(false)
const allowUserTwoFactor = ref(false)
const countdown = ref(0)
let countdownTimer: number | null = null

const handleLanguageChange = (lang: string | number | object) => {
  const nextLang = String(lang)
  locale.value = nextLang
  localStorage.setItem('language', nextLang)
}

const loginForm = reactive<LoginData & { secondFactorCode: string }>({
  account: '',
  password: '',
  emailCode: '',
  otpCode: '',
  secondFactorCode: ''
})

const loginMethod = ref<'password' | 'code'>('password')

const handleLoginMethodChange = () => {
  loginFormRef.value?.clearValidate()
}

const otpLoginAvailable = computed(() => allowUserTwoFactor.value)
const loginMethodOptions = computed(() => [
  { label: t('auth.loginWithPassword'), value: 'password' },
  { label: otpLoginAvailable.value ? t('auth.loginWithOtpOrEmailCode') : t('auth.loginWithEmailCode'), value: 'code' }
])
const secondFactorPlaceholder = computed(() => otpLoginAvailable.value
  ? t('auth.loginVerifyCodePlaceholder')
  : t('auth.emailCodePlaceholder'))
const turnstileBlocked = computed(() => isTurnstileRequired() && !turnstileToken.value)

const onTurnstileSuccess = (token: string) => {
  turnstileToken.value = token
}

const onTurnstileError = () => {
  turnstileToken.value = ''
}

const onTurnstileExpired = () => {
  turnstileToken.value = ''
}

const isTurnstileRequired = () => !!turnstileRef.value?.isEnabled?.()

const fetchConfig = async () => {
  try {
    const config = await getPublicConfig()
    loginVerificationEnabled.value = config.login_verification_enabled === 'true'
    if (loginVerificationEnabled.value) {
      loginMethod.value = 'code'
    }
    allowUserTwoFactor.value = config.allow_user_two_factor === 'true'
  } catch (error) {
    console.error('Failed to fetch public config', error)
  }
}

const startCountdown = () => {
  countdown.value = 60
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0 && countdownTimer) {
      window.clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

const rules = computed<FormRules<LoginData & { secondFactorCode: string }>>(() => ({
  account: [
    { required: true, message: t('auth.validation.inputAccount'), trigger: 'blur' }
  ],
  ...(loginMethod.value === 'password' ? {
    password: [
      { required: true, message: t('auth.validation.inputPassword'), trigger: 'blur' },
      { min: 8, message: t('auth.validation.passwordLength'), trigger: 'blur' }
    ]
  } : {}),
  ...(loginMethod.value === 'code' ? {
    secondFactorCode: [
      { required: true, message: t('auth.validation.inputLoginVerifyCode'), trigger: 'blur' }
    ]
  } : {})
}))

const handleSendLoginEmailCode = async () => {
  const fields = ['account']
  const valid = await loginFormRef.value?.validateField(fields).then(() => true).catch(() => false)
  if (!valid) return

  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }

  sendingCode.value = true
  try {
    await sendLoginEmailCode({
      account: loginForm.account,
      password: loginVerificationEnabled.value || loginMethod.value === 'code' ? undefined : loginForm.password
    }, turnstileToken.value)
    ElMessage.success(t('auth.loginEmailCodeSent'))
    startCountdown()
  } catch (error) {
    console.error('Failed to send login email code:', error)
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    sendingCode.value = false
  }
}

const handleLogin = async () => {
  if (!loginFormRef.value) return

  await loginFormRef.value.validate(async (valid) => {
    if (!valid) return

    if (isTurnstileRequired() && !turnstileToken.value) {
      ElMessage.warning(t('common.completeHumanVerification'))
      return
    }

    loading.value = true
    try {
      loginForm.password = loginMethod.value === 'code' ? undefined : loginForm.password
      loginForm.emailCode = loginMethod.value === 'code' ? loginForm.secondFactorCode.trim() : undefined
      loginForm.otpCode = loginMethod.value === 'code' ? loginForm.secondFactorCode.trim() : undefined
      const data = await login(loginForm, turnstileToken.value)
      userStore.setUserInfo(data.user)
      sessionStorage.setItem('frontendLoginNoticePending', '1')
      
      ElMessage.success(t('auth.loginSuccess'))
      router.push('/user')
    } catch (error) {
      console.error('Login failed:', error)
      turnstileRef.value?.reset()
      turnstileToken.value = ''
    } finally {
      loading.value = false
    }
  })
}

const goToRegister = () => {
  router.push('/register')
}

const goToHome = () => {
  router.push('/')
}

onMounted(() => {
  fetchConfig()
  const forcedMessage = typeof route.query.message === 'string' ? route.query.message : ''
  if (forcedMessage) {
    ElMessage.error(forcedMessage)
    router.replace('/login')
  }
})

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
})
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-image: url('/picture/background.webp');
  background-size: cover;
  background-position: center;
  padding: 20px 20px 56px;
  position: relative;
}

.login-container::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  background: rgba(255, 255, 255, 0.2);
  z-index: 1;
}

.lang-switcher {
  position: absolute;
  top: 20px;
  right: 20px;
  z-index: 4;
}

.language-dropdown {
  cursor: pointer;
  color: #475569;
  display: flex;
  align-items: center;
  font-size: 14px;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 20px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05);
  padding: 8px 16px;
  transition: all 0.3s ease;
}

.language-dropdown:hover {
  background: rgba(255, 255, 255, 0.8);
  color: #0891b2;
  transform: translateY(-1px);
}

.login-box {
  width: 100%;
  max-width: 420px;
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 24px;
  padding: 40px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 2;
  transition: transform 0.3s ease;
}

.icon-wrapper {
  width: 64px;
  height: 64px;
  margin: 0 auto 20px;
  background: linear-gradient(135deg, #e0f2fe65 0%, #cffafe65 100%);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 15px rgba(8, 145, 178, 0.15);
}

.login-header {
  text-align: center;
  margin-bottom: 35px;
}

.login-header h2 {
  margin: 0 0 10px;
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.5px;
}

.login-header p {
  color: #64748b;
  font-size: 15px;
  margin: 0;
}

.login-method-segmented {
  margin-bottom: 24px;
}
.login-method-segmented :deep(.el-segmented) {
  width: 100%;
}
.login-method-segmented :deep(.el-segmented__item-label) {
  font-weight: 500;
}

.login-form {
  margin-top: 20px;
}

:deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.8) !important;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.02) !important;
  border-radius: 12px;
  padding: 4px 15px;
  transition: all 0.3s ease;
  border: 1px solid rgba(255, 255, 255, 0.5);
}

:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #0891b2, 0 4px 12px rgba(8, 145, 178, 0.1) !important;
  background: #ffffff !important;
}

:deep(.el-input__inner) {
  color: #334155;
  height: 40px;
}

:deep(.el-input__prefix) {
  color: #94a3b8;
}

.login-second-factor-tip {
  margin: -6px 0 18px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.login-code-row {
  width: 100%;
  display: flex;
  gap: 12px;
}

.login-code-row :deep(.el-input) {
  flex: 1;
}

.login-code-row .el-button {
  border-radius: 12px;
  font-weight: 500;
  height: 48px;
}

.login-button {
  width: 100%;
  margin-top: 15px;
  border-radius: 12px;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
  background: linear-gradient(135deg, #0ea5e9 0%, #0891b2 100%);
  border: none;
  box-shadow: 0 4px 15px rgba(8, 145, 178, 0.25);
  transition: all 0.3s ease;
}

.login-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(8, 145, 178, 0.35);
  background: linear-gradient(135deg, #0284c7 0%, #0e7490 100%);
}

.login-footer {
  text-align: center;
  margin-top: 25px;
  color: #64748b;
  font-size: 14px;
}

.login-footer span {
  margin-right: 8px;
}

.login-footer .el-link {
  font-weight: 500;
  color: #0891b2;
}

.login-footer .el-link:hover {
  color: #06b6d4;
}

.back-home {
  text-align: center;
  margin-top: 20px;
}

.back-home .el-link {
  color: #94a3b8;
  font-size: 14px;
  transition: color 0.3s;
}

.back-home .el-link:hover {
  color: #64748b;
}

@media (max-width: 576px) {
  .login-box {
    padding: 30px 20px;
  }

  .login-code-row {
    flex-direction: column;
  }

  .login-header h2 {
    font-size: 24px;
  }
}
</style>

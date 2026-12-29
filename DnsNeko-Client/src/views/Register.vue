<template>
  <div class="register-container">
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
    <div class="register-box">
      <div class="register-header">
        <div class="icon-wrapper">
          <el-icon :size="36" color="#0891B2"><User /></el-icon>
        </div>
        <h2>{{ t('auth.registerTitle', { siteName }) }}</h2>
        <p>{{ t('auth.registerDesc', { siteName }) }}</p>
      </div>

      <div v-if="!allowRegister" class="register-closed">
        <el-empty :description="t('auth.registerClosed')" />
        <div class="back-home">
          <el-link @click="goToHome">
            <el-icon><ArrowLeft /></el-icon>
            {{ t('auth.backHome') }}
          </el-link>
        </div>
      </div>

      <el-form v-else :model="registerForm" :rules="rules" ref="registerFormRef" class="register-form">
        <div class="register-steps">
          <div class="step" :class="{ active: currentStep === 0, done: currentStep > 0 }">
            <span class="step-index">{{ currentStep > 0 ? '✓' : '1' }}</span>
            <span class="step-label">{{ t('auth.registerStepAccount') }}</span>
          </div>
          <div class="step-line" :class="{ done: currentStep > 0 }"></div>
          <div class="step" :class="{ active: currentStep === 1 }">
            <span class="step-index">2</span>
            <span class="step-label">{{ t('auth.registerStepSecurity') }}</span>
          </div>
        </div>

        <div v-show="currentStep === 0">
        <el-form-item prop="username">
          <el-input
            v-model="registerForm.username"
            :placeholder="t('auth.usernameRegPlaceholder')"
            size="large"
            clearable
          >
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="email">
          <el-input
            v-if="allowAllEmailRegister"
            v-model="registerForm.email"
            :placeholder="t('auth.emailPlaceholder')"
            size="large"
            clearable
          >
            <template #prefix>
              <el-icon><Message /></el-icon>
            </template>
          </el-input>
          <el-input
            v-else
            v-model="registerForm.emailPrefix"
            :placeholder="t('auth.emailPrefixPlaceholder')"
            size="large"
            clearable
            class="email-prefix-input"
          >
            <template #prefix>
              <el-icon><Message /></el-icon>
            </template>
            <template #append>
              <el-select v-model="selectedEmailSuffix" class="email-suffix-select">
                <el-option
                  v-for="suffix in allowedEmailSuffixList"
                  :key="suffix"
                  :label="suffix"
                  :value="suffix"
                />
              </el-select>
            </template>
          </el-input>
        </el-form-item>

        <!-- <div v-if="!allowAllEmailRegister && allowedEmailSuffixList.length" class="email-suffix-tip">
          {{ t('auth.allowedEmailSuffixes', { suffixes: allowedEmailSuffixList.join('、') }) }}
        </div> -->

        <el-form-item prop="emailCode">
          <div class="email-code-row">
            <el-input
              v-model="registerForm.emailCode"
              :placeholder="t('auth.emailCodePlaceholder')"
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
              @click="handleSendEmailCode"
            >
              {{ countdown > 0 ? t('auth.resendCodeCountdown', { seconds: countdown }) : t('auth.sendEmailCode') }}
            </el-button>
          </div>
        </el-form-item>

        <Turnstile
          ref="turnstileRef"
          action="register"
          @success="onTurnstileSuccess"
          @error="onTurnstileError"
          @expired="onTurnstileExpired"
        />

        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="verifyingCode"
            :disabled="turnstileBlocked"
            @click="handleNext"
            class="register-button"
          >
            {{ t('auth.registerNext') }}
          </el-button>
        </el-form-item>
        </div>

        <div v-show="currentStep === 1">
        <el-form-item prop="password">
          <el-input
            v-model="registerForm.password"
            type="password"
            :placeholder="t('auth.passwordRegPlaceholder')"
            size="large"
            show-password
          >
            <template #prefix>
              <el-icon><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <el-input
            v-model="registerForm.confirmPassword"
            type="password"
            :placeholder="t('auth.confirmPasswordPlaceholder')"
            size="large"
            show-password
          >
            <template #prefix>
              <el-icon><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="inviteEnabled" prop="inviteCode">
          <el-input
            v-model="registerForm.inviteCode"
            :placeholder="t('auth.inviteCodePlaceholder')"
            size="large"
            clearable
            maxlength="32"
            @keyup.enter="handleRegister"
          >
            <template #prefix>
              <el-icon><Ticket /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <div class="step-actions">
          <el-button size="large" class="back-button" @click="handlePrev">
            {{ t('auth.registerPrev') }}
          </el-button>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            :disabled="!emailCodeVerified"
            @click="handleRegister"
            class="register-button"
          >
            {{ t('auth.registerBtn') }}
          </el-button>
        </div>
        </div>

        <div class="register-footer">
          <span>{{ t('auth.hasAccount') }}</span>
          <el-link type="primary" @click="goToLogin">{{ t('auth.loginLink') }}</el-link>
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
import { reactive, ref, onMounted, computed, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { register, sendRegisterEmailCode, verifyRegisterEmailCode, type RegisterData } from '@/api/auth'
import { isRegisterEmailRestricted } from '@/utils/email'
import { useUserStore } from '@/store/user'
import { getPublicConfig } from '@/api/common'
import { User, Message, Lock, ArrowLeft, ArrowDown, Ticket } from '@element-plus/icons-vue'
import Turnstile from '@/components/Turnstile.vue'
import AuthPageFooter from '@/components/auth/AuthPageFooter.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const { t, locale } = useI18n()
const registerFormRef = ref<FormInstance>()
const loading = ref(false)
const verifyingCode = ref(false)
const sendingCode = ref(false)
const currentStep = ref(0)
const verifiedIdentity = ref('')
const allowRegister = ref(true)
const allowAllEmailRegister = ref(true)
const allowedEmailSuffixList = ref<string[]>([])
const siteName = ref('DnsNeko')
const turnstileToken = ref('')
const turnstileRef = ref()
const countdown = ref(0)
const inviteEnabled = ref(false)
let countdownTimer: number | null = null

const handleLanguageChange = (lang: string | number | object) => {
  const nextLang = String(lang)
  locale.value = nextLang
  localStorage.setItem('language', nextLang)
}

interface RegisterForm extends RegisterData {
  confirmPassword: string
  emailPrefix: string
  inviteCode: string
}

const registerForm = reactive<RegisterForm>({
  username: '',
  email: '',
  emailPrefix: '',
  password: '',
  emailCode: '',
  confirmPassword: '',
  inviteCode: ''
})

const selectedEmailSuffix = ref('')

const composedEmail = computed(() => {
  if (allowAllEmailRegister.value) {
    return registerForm.email.trim()
  }
  return `${registerForm.emailPrefix.trim()}${selectedEmailSuffix.value}`
})
const accountIdentity = computed(() => `${registerForm.username.trim()}|${composedEmail.value}|${registerForm.emailCode.trim()}`)
const emailCodeVerified = computed(() => verifiedIdentity.value !== '' && verifiedIdentity.value === accountIdentity.value)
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
    if (config.site_name) {
      siteName.value = config.site_name
      document.title = t('auth.registerTitle', { siteName: config.site_name })
    }
    if (config.allow_register === 'false') {
      allowRegister.value = false
    }
    allowAllEmailRegister.value = config.allow_all_email_register !== 'false'
    allowedEmailSuffixList.value = (config.allowed_email_suffixes || '')
      .split(/[\n,\r]+/)
      .map(item => item.trim())
      .filter(Boolean)
    if (!allowAllEmailRegister.value) {
      selectedEmailSuffix.value = allowedEmailSuffixList.value[0] || ''
    }
    inviteEnabled.value = config.shop_enabled !== 'false' && config.shop_invite_enabled === 'true'
  } catch (error) {
    console.error('Failed to fetch public config', error)
  }
}

onMounted(() => {
  fetchConfig()
  const queryInvite = route.query.invite
  if (typeof queryInvite === 'string' && queryInvite.trim()) {
    registerForm.inviteCode = queryInvite.trim().toUpperCase()
  }
})

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
})

const validatePassword = (_rule: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error(t('auth.validation.inputPassword')))
  } else if (value.length < 8 || value.length > 32) {
    callback(new Error(t('auth.validation.passwordRange')))
  } else if (!/^(?=.*[A-Za-z])(?=.*\d).+$/.test(value)) {
    callback(new Error(t('auth.validation.passwordMustIncludeLetterAndNumber')))
  } else {
    if (registerForm.confirmPassword !== '') {
      registerFormRef.value?.validateField('confirmPassword')
    }
    callback()
  }
}

const validateConfirmPassword = (_rule: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error(t('auth.validation.inputConfirmPassword')))
  } else if (value !== registerForm.password) {
    callback(new Error(t('auth.validation.passwordMismatch')))
  } else {
    callback()
  }
}

const validateEmail = (_rule: any, value: string, callback: any) => {
  const emailValue = allowAllEmailRegister.value ? value : composedEmail.value
  if (!emailValue) {
    callback(new Error(t('auth.validation.inputEmail')))
    return
  }
  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailPattern.test(emailValue)) {
    callback(new Error(t('auth.validation.emailFormat')))
    return
  }
  if (isRegisterEmailRestricted(emailValue)) {
    callback(new Error(t('auth.validation.emailRegisterRestricted')))
    return
  }
  callback()
}

const rules = computed<FormRules<RegisterForm>>(() => ({
  username: [
    { required: true, message: t('auth.validation.inputUsername'), trigger: 'blur' },
    { min: 3, max: 20, message: t('auth.validation.usernameLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_-]+$/, message: t('auth.validation.usernamePattern'), trigger: 'blur' }
  ],
  email: [
    { required: true, validator: validateEmail, trigger: 'blur' }
  ],
  emailCode: [
    { required: true, message: t('auth.validation.inputEmailCode'), trigger: 'blur' },
    { pattern: /^\d{6}$/, message: t('auth.validation.emailCodeFormat'), trigger: 'blur' }
  ],
  password: [
    { required: true, validator: validatePassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ],
  inviteCode: [
    { max: 32, message: t('auth.validation.inviteCodeMaxLength'), trigger: 'blur' }
  ]
}))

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

const handlePrev = () => {
  currentStep.value = 0
}

const handleNext = async () => {
  if (!registerFormRef.value || verifyingCode.value) return

  const usernameValid = await registerFormRef.value.validateField('username').then(() => true).catch(() => false)
  if (!usernameValid) return
  const emailValid = await registerFormRef.value.validateField('email').then(() => true).catch(() => false)
  if (!emailValid) return
  const codeValid = await registerFormRef.value.validateField('emailCode').then(() => true).catch(() => false)
  if (!codeValid) return

  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }

  verifyingCode.value = true
  try {
    await verifyRegisterEmailCode({
      username: registerForm.username.trim(),
      email: composedEmail.value,
      emailCode: registerForm.emailCode.trim()
    }, turnstileToken.value)
    verifiedIdentity.value = accountIdentity.value
    currentStep.value = 1
  } catch (error) {
    console.error('Failed to verify register email code:', error)
    verifiedIdentity.value = ''
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    verifyingCode.value = false
  }
}

const handleSendEmailCode = async () => {
  const usernameValid = await registerFormRef.value?.validateField('username').then(() => true).catch(() => false)
  if (!usernameValid) return

  const emailValid = await registerFormRef.value?.validateField('email').then(() => true).catch(() => false)
  if (!emailValid) return

  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }

  sendingCode.value = true
  try {
    await sendRegisterEmailCode({ username: registerForm.username.trim(), email: composedEmail.value }, turnstileToken.value)
    ElMessage.success(t('auth.emailCodeSent'))
    startCountdown()
  } catch (error) {
    console.error('Failed to send register email code:', error)
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    sendingCode.value = false
  }
}

const handleRegister = async () => {
  if (!registerFormRef.value || currentStep.value !== 1) return

  if (!emailCodeVerified.value) {
    ElMessage.warning(t('auth.emailCodeNotVerified'))
    currentStep.value = 0
    return
  }

  const passwordValid = await registerFormRef.value.validateField('password').then(() => true).catch(() => false)
  if (!passwordValid) return
  const confirmValid = await registerFormRef.value.validateField('confirmPassword').then(() => true).catch(() => false)
  if (!confirmValid) return
  if (inviteEnabled.value) {
    const inviteValid = await registerFormRef.value.validateField('inviteCode').then(() => true).catch(() => false)
    if (!inviteValid) return
  }

  loading.value = true
  try {
    const payload: RegisterData = {
      username: registerForm.username,
      email: composedEmail.value,
      password: registerForm.password,
      emailCode: registerForm.emailCode
    }
    if (inviteEnabled.value && registerForm.inviteCode.trim()) {
      payload.inviteCode = registerForm.inviteCode.trim().toUpperCase()
    }
    const data = await register(payload, turnstileToken.value)

    if (!data?.user) {
      router.push('/login')
      return
    }

    userStore.setUserInfo(data.user)
    sessionStorage.setItem('frontendLoginNoticePending', '1')
    ElMessage.success(t('auth.registerSuccess'))
    router.push('/user')
  } catch (error) {
    console.error('Registration failed:', error)
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    loading.value = false
  }
}

const goToLogin = () => {
  router.push('/login')
}

const goToHome = () => {
  router.push('/')
}
</script>

<style scoped>
.register-container {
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

.register-container::before {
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

.register-box {
  width: 100%;
  max-width: 450px;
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

.register-header {
  text-align: center;
  margin-bottom: 35px;
}

.register-header h2 {
  margin: 0 0 10px;
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.5px;
}

.register-header p {
  color: #64748b;
  font-size: 15px;
  margin: 0;
}

.register-form {
  margin-top: 20px;
}

.register-steps {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 28px;
  padding: 0 10px;
}

.step {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  color: #94a3b8;
}

.step-index {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 700;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(148, 163, 184, 0.35);
}

.step-label {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}

.step.active {
  color: #0e7490;
}

.step.active .step-index,
.step.done .step-index {
  color: #ffffff;
  background: linear-gradient(135deg, #0ea5e9 0%, #0891b2 100%);
  border-color: transparent;
}

.step.done {
  color: #0891b2;
}

.step-line {
  flex: 1;
  height: 2px;
  border-radius: 999px;
  background: rgba(148, 163, 184, 0.35);
}

.step-line.done {
  background: linear-gradient(90deg, #0ea5e9 0%, #0891b2 100%);
}

.step-actions {
  display: flex;
  gap: 12px;
  margin-top: 15px;
}

.step-actions .register-button,
.step-actions .back-button {
  flex: 1;
  margin-top: 0;
}

.back-button {
  border-radius: 12px;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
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
  /* box-shadow: 0 0 0 1px #0891b2, 0 4px 12px rgba(8, 145, 178, 0.1) !important; */
  background: #ffffff !important;
}

:deep(.el-input__inner) {
  color: #334155;
  height: 40px;
}

:deep(.el-input__prefix) {
  color: #94a3b8;
}

.email-code-row {
  width: 100%;
  display: flex;
  gap: 12px;
}

.email-suffix-select {
  width: 150px;
}

.email-prefix-input :deep(.el-input__wrapper) {
  border-top-right-radius: 0;
  border-bottom-right-radius: 0;
}

.email-prefix-input :deep(.el-input-group__append) {
  background: rgba(245, 247, 250, 0.9);
  border: none;
  border-radius: 0 12px 12px 0;
  box-shadow: none;
}

.email-suffix-select :deep(.el-select__wrapper) {
  min-height: 50px;
  border: none;
  box-shadow: none !important;
  border-radius: 0 12px 12px 0;
  background: transparent;
  padding: 0 14px;
}

.email-suffix-select :deep(.el-select__selected-item) {
  color: #606266;
}

.email-suffix-select :deep(.el-select__caret) {
  color: #909399;
}

.email-code-row :deep(.el-input) {
  flex: 1;
}

.email-code-row .el-button {
  border-radius: 12px;
  font-weight: 500;
  height: 48px;
}

.email-suffix-tip {
  margin: -6px 0 18px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.register-button {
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

.register-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(8, 145, 178, 0.35);
  background: linear-gradient(135deg, #0284c7 0%, #0e7490 100%);
}

.register-footer {
  text-align: center;
  margin-top: 25px;
  color: #64748b;
  font-size: 14px;
}

.register-footer span {
  margin-right: 8px;
}

.register-footer .el-link {
  font-weight: 500;
  color: #0891b2;
}

.register-footer .el-link:hover {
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
  .register-box {
    padding: 30px 20px;
  }

  /* .email-code-row {
    flex-direction: column;
  } */

  .register-header h2 {
    font-size: 24px;
  }
}
</style>

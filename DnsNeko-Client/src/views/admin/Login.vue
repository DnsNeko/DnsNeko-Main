<template>
  <div class="admin-login-container">
    <div class="admin-login-bg">
      <div class="admin-login-bg-gradient"></div>
      <div class="admin-login-bg-grid"></div>
      <div class="admin-login-bg-glow admin-login-bg-glow--left"></div>
      <div class="admin-login-bg-glow admin-login-bg-glow--right"></div>
    </div>

    <div class="admin-login-shell">
      <div class="login-box">
        <div class="login-header">
          <div class="icon-wrapper">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" width="28" height="28" aria-hidden="true">
              <path d="M12 2L4 6v6c0 5.25 3.4 10.15 8 11.35 4.6-1.2 8-6.1 8-11.35V6l-8-4z" stroke="currentColor" stroke-width="1.75" stroke-linejoin="round"/>
              <path d="M9 12l2 2 4-4" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <h2>管理员登录</h2>
          <p class="login-subtitle">此页面仅限授权管理员访问，<a class="login-subtitle-link" href="/user/login">返回用户登录</a></p>
        </div>

        <el-form :model="loginForm" :rules="rules" ref="loginFormRef" class="login-form">
          <el-form-item prop="account">
            <el-input
              v-model="loginForm.account"
              placeholder="请输入管理员账号"
              size="large"
              clearable
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item v-if="!showSecondFactor" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item v-if="showSecondFactor" prop="secondFactorCode">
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
                {{ countdown > 0 ? `重新发送(${countdown}s)` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <Turnstile
            ref="turnstileRef"
            action="admin_login"
            @success="onTurnstileSuccess"
            @error="onTurnstileError"
            @expired="onTurnstileExpired"
          />

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              :loading="loading"
              @click="handleLogin"
              class="login-button"
            >
              登录后台
            </el-button>
          </el-form-item>

          <div class="back-home">
            <el-link @click="router.push('/')">
              <el-icon><ArrowLeft /></el-icon>
              返回首页
            </el-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock, ArrowLeft, Message } from '@element-plus/icons-vue'
import { adminLogin, sendAdminLoginEmailCode, type AdminLoginData } from '@/api/admin'
import { getPublicConfig } from '@/api/common'
import { useUserStore } from '@/store/user'
import Turnstile from '@/components/Turnstile.vue'

const router = useRouter()
const userStore = useUserStore()
const { t } = useI18n()
const loginFormRef = ref<FormInstance>()
const loading = ref(false)
const sendingCode = ref(false)
const turnstileToken = ref('')
const turnstileRef = ref()
const adminLoginVerificationEnabled = ref(false)
const countdown = ref(0)
let countdownTimer: number | null = null

const loginForm = reactive<AdminLoginData & { secondFactorCode: string }>({
  account: '',
  password: '',
  emailCode: '',
  otpCode: '',
  secondFactorCode: ''
})

const showSecondFactor = computed(() => adminLoginVerificationEnabled.value)
const secondFactorPlaceholder = computed(() => '请输入邮箱验证码或OTP代码')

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
    adminLoginVerificationEnabled.value = config.admin_login_verification_enabled === 'true'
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

const rules = computed<FormRules<AdminLoginData & { secondFactorCode: string }>>(() => ({
  account: [
    { required: true, message: '请输入管理员账号', trigger: 'blur' }
  ],
  ...(showSecondFactor.value ? {} : {
    password: [
      { required: true, message: '请输入密码', trigger: 'blur' }
    ]
  }),
  ...(showSecondFactor.value ? {
    secondFactorCode: [
      { required: true, message: '请输入邮箱验证码或OTP代码', trigger: 'blur' }
    ]
  } : {})
}))

const handleSendLoginEmailCode = async () => {
  const valid = await loginFormRef.value?.validateField(['account']).then(() => true).catch(() => false)
  if (!valid) return

  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }

  sendingCode.value = true
  try {
    await sendAdminLoginEmailCode({ account: loginForm.account }, turnstileToken.value)
    ElMessage.success('后台登录验证码已发送')
    startCountdown()
  } catch (error) {
    console.error('Failed to send admin login email code:', error)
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
      loginForm.password = showSecondFactor.value ? undefined : loginForm.password
      loginForm.emailCode = showSecondFactor.value ? loginForm.secondFactorCode.trim() : undefined
      loginForm.otpCode = showSecondFactor.value ? loginForm.secondFactorCode.trim() : undefined
      const data = await adminLogin(loginForm, turnstileToken.value)
      userStore.setAdminInfo(data.user)

      ElMessage.success('管理员登录成功')
      router.push('/admin/dashboard')
    } catch (error) {
      console.error('登录失败:', error)
      turnstileRef.value?.reset()
      turnstileToken.value = ''
    } finally {
      loading.value = false
    }
  })
}

onMounted(() => {
  fetchConfig()
})

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
})
</script>

<style scoped>
.admin-login-container {
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  position: relative;
  overflow: hidden;
}

.login-subtitle-link {
  color: #3598ff;
  text-decoration: none;
}

.admin-login-bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  background: #0f172a;
}

.admin-login-bg-gradient {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 80% 60% at 20% 10%, rgba(51, 65, 85, 0.55) 0%, transparent 60%),
    radial-gradient(ellipse 70% 50% at 85% 90%, rgba(30, 41, 59, 0.45) 0%, transparent 55%),
    linear-gradient(160deg, #0f172a 0%, #1e293b 45%, #0f172a 100%);
}

.admin-login-bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.06) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: radial-gradient(ellipse 70% 70% at 50% 50%, black 20%, transparent 100%);
}

.admin-login-bg-glow {
  position: absolute;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.35;
  pointer-events: none;
}

.admin-login-bg-glow--left {
  top: -120px;
  left: -80px;
  background: #475569;
}

.admin-login-bg-glow--right {
  bottom: -100px;
  right: -60px;
  background: #334155;
}

.admin-login-shell {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
  border-radius: 24px;
  overflow: hidden;
  border: 1px solid rgba(148, 163, 184, 0.15);
  box-shadow:
    0 24px 64px rgba(0, 0, 0, 0.45),
    0 0 0 1px rgba(255, 255, 255, 0.04) inset;
}

.login-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 44px 40px;
  background: rgba(255, 255, 255, 0.97);
  backdrop-filter: blur(20px);
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.icon-wrapper {
  width: 56px;
  height: 56px;
  margin: 0 auto 18px;
  background: linear-gradient(135deg, #f1f5f9 0%, #e2e8f0 100%);
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #334155;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.08);
}

.login-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.02em;
}

.login-subtitle {
  margin: 0;
  color: #64748b;
  font-size: 14px;
  font-weight: 500;
}

.login-form {
  margin-top: 8px;
}

:deep(.el-input__wrapper) {
  background: #f8fafc !important;
  box-shadow: none !important;
  border-radius: 12px;
  padding: 4px 14px;
  border: 1px solid #e2e8f0;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

:deep(.el-input__wrapper.is-focus) {
  background: #ffffff !important;
  border-color: #334155;
  box-shadow: 0 0 0 3px rgba(51, 65, 85, 0.1) !important;
}

:deep(.el-input__inner) {
  color: #1e293b;
  height: 40px;
}

:deep(.el-input__prefix) {
  color: #94a3b8;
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
  border-color: #e2e8f0;
  color: #334155;
}

.login-code-row .el-button:hover:not(:disabled) {
  border-color: #cbd5e1;
  background: #f8fafc;
}

.login-button {
  width: 100%;
  margin-top: 12px;
  border-radius: 12px;
  height: 48px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.02em;
  background: linear-gradient(135deg, #334155 0%, #1e293b 100%);
  border: none;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.25);
  transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.login-button:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.32);
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
}

.login-button:active:not(:disabled) {
  transform: translateY(0) scale(0.98);
}

.back-home {
  text-align: center;
  margin-top: 20px;
}

.back-home .el-link {
  color: #94a3b8;
  font-size: 14px;
  transition: color 0.2s ease;
}

.back-home .el-link:hover {
  color: #64748b;
}

@media (max-width: 768px) {
  .login-box {
    padding: 36px 28px;
  }

  .login-code-row {
    flex-direction: column;
  }
}

@media (max-width: 480px) {
  .admin-login-container {
    padding: 16px;
  }

  .login-box {
    padding: 28px 20px;
  }

  .login-header h2 {
    font-size: 22px;
  }
}
</style>

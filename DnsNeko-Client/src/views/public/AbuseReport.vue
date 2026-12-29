<template>
  <PublicPageLayout wide flush>
    <div v-if="pageLoading" class="pub-skeleton pub-skeleton--abuse" aria-hidden="true">
      <div class="pub-skeleton__grid">
        <div class="pub-skeleton__aside-stack">
          <div class="pub-skeleton__block pub-skeleton__line pub-skeleton__line--title" />
          <div class="pub-skeleton__block pub-skeleton__line pub-skeleton__line--subtitle" />
          <div class="pub-skeleton__block pub-skeleton__aside" />
        </div>
        <div class="pub-skeleton__block pub-skeleton__panel" />
      </div>
    </div>

    <div v-show="pageReady" class="abuse-page" :class="{ 'public-page-ready': pageReady }">
      <div class="abuse-page__glow" aria-hidden="true" />

      <div class="abuse-layout">
        <aside class="abuse-info">
          <header class="abuse-header">
            <span class="abuse-header__badge" aria-hidden="true">
              <el-icon :size="16"><WarningFilled /></el-icon>
            </span>
            <h1 class="abuse-header__title">{{ t('public.abuseReportContent.title') }}</h1>
            <p class="abuse-header__subtitle">{{ t('public.abuseReportContent.platTip') }}</p>
          </header>

          <div class="abuse-notice">
            <p>{{ noticeText }}</p>
          </div>

          <div class="abuse-section">
            <h2 class="abuse-section__title">{{ t('public.abuseReportContent.stepsTitle') }}</h2>
            <ol class="abuse-steps">
              <li v-for="(step, index) in reportSteps" :key="index" class="abuse-steps__item">
                <span class="abuse-steps__num" aria-hidden="true">{{ index + 1 }}</span>
                <span class="abuse-steps__text">{{ step }}</span>
              </li>
            </ol>
          </div>

          <div class="abuse-section">
            <h2 class="abuse-section__title">{{ t('public.abuseReportContent.typesTitle') }}</h2>
            <ul class="abuse-types">
              <li v-for="(type, index) in reportTypes" :key="index">{{ type }}</li>
            </ul>
          </div>

          <div class="abuse-contact">
            <div class="abuse-contact__label">{{ t('public.abuseReportContent.platformEmail') }}</div>
            <a class="abuse-contact__email" :href="`mailto:${platformEmail}`">
              <el-icon><Message /></el-icon>
              {{ platformEmail }}
            </a>
            <p class="abuse-contact__hint">{{ t('public.abuseReportContent.onlineFormTip') }}</p>
            <p class="abuse-contact__response">{{ t('public.abuseReportContent.responseNote') }}</p>
          </div>
        </aside>

        <section class="abuse-form-panel" aria-labelledby="abuse-form-title">
          <div class="abuse-form-panel__header">
            <h2 id="abuse-form-title" class="abuse-form-panel__title">
              {{ t('public.abuseReportContent.formTitle') }}
            </h2>
            <p class="abuse-form-panel__desc">{{ t('public.abuseReportContent.platTipB') }}</p>
          </div>

          <el-form
            ref="formRef"
            :model="formData"
            :rules="rules"
            label-position="top"
            class="abuse-form"
            size="large"
          >
            <el-form-item :label="t('public.abuseReportContent.domainLabel')" prop="domains">
              <el-input-tag
                v-model="formData.domains"
                :placeholder="t('public.abuseReportContent.domainPlaceholder')"
                class="w-full"
                @change="normalizeDomains"
              />
              <div class="abuse-form__tip">
                <el-icon><InfoFilled /></el-icon>
                {{ t('public.abuseReportContent.domainTip') }}
              </div>
            </el-form-item>

            <el-form-item :label="t('public.abuseReportContent.contentLabel')" prop="content">
              <el-input
                v-model="formData.content"
                type="textarea"
                :rows="5"
                maxlength="500"
                show-word-limit
                :placeholder="t('public.abuseReportContent.contentPlaceholder')"
                resize="none"
              />
            </el-form-item>

            <el-form-item :label="t('public.abuseReportContent.emailLabel')" prop="email">
              <el-input
                v-model="formData.email"
                :placeholder="t('public.abuseReportContent.emailPlaceholder')"
              >
                <template #prefix>
                  <el-icon><Message /></el-icon>
                </template>
              </el-input>
              <div class="abuse-form__tip">
                <el-icon><InfoFilled /></el-icon>
                {{ t('public.abuseReportContent.emailTip') }}
              </div>
            </el-form-item>

            <el-form-item :label="t('public.abuseReportContent.emailCodeLabel')" prop="emailCode">
              <div class="abuse-form__code-row">
                <el-input
                  v-model="formData.emailCode"
                  maxlength="6"
                  :placeholder="t('public.abuseReportContent.emailCodePlaceholder')"
                >
                  <template #prefix>
                    <el-icon><Key /></el-icon>
                  </template>
                </el-input>
                <el-tooltip
                  :disabled="!turnstileBlocked"
                  :content="t('common.completeHumanVerification')"
                  placement="top"
                >
                  <span class="button-tooltip-wrapper">
                    <button
                      type="button"
                      class="abuse-form__code-btn"
                      :disabled="countdown > 0 || !isAvailable || turnstileBlocked || sendingCode"
                      @click="handleSendCode"
                    >
                      <span v-if="sendingCode" class="abuse-form__spinner" />
                      <template v-else>
                        {{ countdown > 0
                          ? t('public.abuseReportContent.resendCode', { countdown })
                          : t('public.abuseReportContent.sendCode') }}
                      </template>
                    </button>
                  </span>
                </el-tooltip>
              </div>
            </el-form-item>

            <div class="abuse-form__turnstile">
              <Turnstile
                ref="turnstileRef"
                action="abuse_report"
                @success="onTurnstileSuccess"
                @error="onTurnstileError"
                @expired="onTurnstileExpired"
              />
            </div>

            <div v-if="!isAvailable" class="abuse-form__error" role="alert">
              <el-icon><WarningFilled /></el-icon>
              {{ fallbackText }}
            </div>

            <div class="abuse-form__actions">
              <el-tooltip
                :disabled="!turnstileBlocked"
                :content="t('common.completeHumanVerification')"
                placement="top"
              >
                <span class="button-tooltip-wrapper w-full">
                  <button
                    type="button"
                    class="abuse-form__submit"
                    :disabled="!isAvailable || turnstileBlocked || submitting"
                    @click="handleSubmit"
                  >
                    <span v-if="submitting" class="abuse-form__spinner abuse-form__spinner--light" />
                    <template v-else>
                      {{ t('public.abuseReportContent.submit') }}
                      <el-icon><Position /></el-icon>
                    </template>
                  </button>
                </span>
              </el-tooltip>
            </div>
          </el-form>
        </section>
      </div>
    </div>
  </PublicPageLayout>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { WarningFilled, Message, InfoFilled, Key, Position } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { getPublicConfig } from '@/api/common'
import { sendAbuseReportEmailCode, submitAbuseReport } from '@/api/abuse-report'
import Turnstile from '@/components/Turnstile.vue'
import PublicPageLayout from '@/components/public/PublicPageLayout.vue'
import { usePublicPageEnter } from '@/composables/usePublicPageEnter'

const DEFAULT_ABUSE_EMAIL = 'abuse@dnsneko.com'

const { t, locale } = useI18n()
const { pageReady, pageLoading } = usePublicPageEnter({ waitFor: () => fetchConfig() })
const formRef = ref<FormInstance>()
const turnstileRef = ref()
const sendingCode = ref(false)
const submitting = ref(false)
const countdown = ref(0)
const turnstileToken = ref('')
const platformEmail = ref(DEFAULT_ABUSE_EMAIL)
const reportEnabled = ref(false)
const reportAvailable = ref(false)
let countdownTimer: number | null = null

const formData = reactive({
  domains: [] as string[],
  content: '',
  email: '',
  emailCode: ''
})

const reportSteps = computed(() => [
  t('public.abuseReportContent.step1'),
  t('public.abuseReportContent.step2'),
  t('public.abuseReportContent.step3')
])

const reportTypes = computed(() => [
  t('public.abuseReportContent.type1'),
  t('public.abuseReportContent.type2'),
  t('public.abuseReportContent.type3'),
  t('public.abuseReportContent.type4')
])

const rules: FormRules = {
  domains: [
    {
      validator: (_rule, value, callback) => {
        if (!Array.isArray(value) || value.length === 0) {
          callback(new Error(t('public.abuseReportContent.validations.domainRequired')))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ],
  content: [
    { required: true, message: t('public.abuseReportContent.validations.contentRequired'), trigger: 'blur' },
    { max: 500, message: t('public.abuseReportContent.validations.contentMax'), trigger: 'blur' }
  ],
  email: [
    { required: true, message: t('public.abuseReportContent.validations.emailRequired'), trigger: 'blur' },
    { type: 'email', message: t('public.abuseReportContent.validations.emailInvalid'), trigger: 'blur' }
  ],
  emailCode: [
    { required: true, message: t('public.abuseReportContent.validations.emailCodeRequired'), trigger: 'blur' },
    { pattern: /^\d{6}$/, message: t('public.abuseReportContent.validations.emailCodeInvalid'), trigger: 'blur' }
  ]
}

const updateTitle = () => {
  document.title = `${t('public.abuseReport')} - DnsNeko`
}

const fallbackText = computed(() => t('public.abuseReportContent.fallback', { email: platformEmail.value }))
const noticeText = computed(() => t('public.abuseReportContent.notice', { email: platformEmail.value }))
const isAvailable = computed(() => reportEnabled.value && reportAvailable.value)
const turnstileBlocked = computed(() => isTurnstileRequired() && !turnstileToken.value)

const normalizeDomains = () => {
  formData.domains = formData.domains
    .flatMap(item => String(item || '').split(/[\s,，]+/))
    .map(item => item.trim().toLowerCase())
    .filter(Boolean)
    .filter((item, index, arr) => arr.indexOf(item) === index)
}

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

const fetchConfig = async () => {
  const config = await getPublicConfig()
  platformEmail.value = DEFAULT_ABUSE_EMAIL
  reportEnabled.value = config.frontend_abuse_report_enabled === 'true'
  reportAvailable.value = config.frontend_abuse_report_available === 'true'
}

const handleSendCode = async () => {
  normalizeDomains()
  if (!formData.email.trim()) {
    ElMessage.warning(t('public.abuseReportContent.messages.fillEmailFirst'))
    return
  }
  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }
  sendingCode.value = true
  try {
    await sendAbuseReportEmailCode({ email: formData.email.trim() }, turnstileToken.value)
    ElMessage.success(t('public.abuseReportContent.messages.codeSent'))
    startCountdown()
  } finally {
    sendingCode.value = false
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  normalizeDomains()
  await formRef.value.validate(async valid => {
    if (!valid) return
    if (!isAvailable.value) {
      ElMessage.error(fallbackText.value)
      return
    }
    if (isTurnstileRequired() && !turnstileToken.value) {
      ElMessage.warning(t('common.completeHumanVerification'))
      return
    }
    submitting.value = true
    try {
      await submitAbuseReport({
        domains: formData.domains,
        content: formData.content.trim(),
        email: formData.email.trim(),
        emailCode: formData.emailCode.trim()
      }, turnstileToken.value)
      ElMessage.success(t('public.abuseReportContent.messages.submitSuccess'))
      formData.domains = []
      formData.content = ''
      formData.email = ''
      formData.emailCode = ''
      turnstileRef.value?.reset?.()
      turnstileToken.value = ''
    } finally {
      submitting.value = false
    }
  })
}

onMounted(() => {
  updateTitle()
})

watch(locale, () => {
  updateTitle()
})

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
})
</script>

<style scoped>
.abuse-page {
  position: relative;
  padding: 40px 0 80px;
  font-family: var(--pub-font);
  isolation: isolate;
}

.abuse-page__glow {
  pointer-events: none;
  position: absolute;
  inset: 0 0 auto;
  height: 360px;
  background:
    radial-gradient(ellipse 55% 50% at 18% 0%, rgba(17, 17, 17, 0.045), transparent 70%),
    radial-gradient(ellipse 40% 45% at 92% 12%, rgba(17, 17, 17, 0.03), transparent 65%);
  z-index: -1;
}

.abuse-layout {
  display: grid;
  grid-template-columns: minmax(300px, 0.92fr) minmax(380px, 1.08fr);
  gap: 48px;
  max-width: 1120px;
  margin: 0 auto;
  align-items: start;
}

/* ── Left: guidance ── */
.abuse-info {
  display: flex;
  flex-direction: column;
  gap: 28px;
  min-width: 0;
  padding-top: 8px;
}

.abuse-header {
  max-width: 36em;
}

.abuse-header__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  margin-bottom: 18px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-md);
  background: var(--pub-surface-soft);
  color: var(--pub-ink);
}

.abuse-header__title {
  margin: 0 0 12px;
  font-family: var(--pub-display);
  font-size: clamp(28px, 3.6vw, 36px);
  font-weight: 600;
  line-height: 1.15;
  letter-spacing: -0.8px;
  color: var(--pub-ink);
}

.abuse-header__subtitle {
  margin: 0;
  font-size: 16px;
  line-height: 1.6;
  color: var(--pub-body);
}

.abuse-notice {
  padding: 16px 18px;
  border-left: 3px solid var(--pub-ink);
  border-radius: 0 var(--pub-radius-md) var(--pub-radius-md) 0;
  background: var(--pub-surface-soft);
}

.abuse-notice p {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
  color: var(--pub-body);
}

.abuse-section {
  margin: 0;
}

.abuse-section__title {
  margin: 0 0 14px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--pub-muted);
}

.abuse-steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.abuse-steps__item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.abuse-steps__num {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  margin-top: 1px;
  border-radius: var(--pub-radius-pill);
  background: var(--pub-ink);
  color: var(--pub-on-dark);
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
}

.abuse-steps__text {
  font-size: 14px;
  line-height: 1.55;
  color: var(--pub-body);
}

.abuse-types {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.abuse-types li {
  position: relative;
  padding: 12px 12px 12px 26px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-md);
  background: var(--pub-canvas);
  font-size: 13px;
  line-height: 1.45;
  color: var(--pub-body);
  transition: border-color 180ms ease, background-color 180ms ease;
}

.abuse-types li:hover {
  border-color: #d1d5db;
  background: var(--pub-surface-soft);
}

.abuse-types li::before {
  content: '';
  position: absolute;
  left: 12px;
  top: 1.05em;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #ff0000;
  /* background: var(--pub-ink); */
  /* opacity: 0.4; */
}

.abuse-contact {
  padding: 20px;
  border-radius: var(--pub-radius-lg);
  background: var(--pub-surface-dark);
  color: var(--pub-on-dark);
}

.abuse-contact__label {
  margin-bottom: 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--pub-on-dark-soft);
}

.abuse-contact__email {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--pub-on-dark);
  text-decoration: none;
  transition: opacity 180ms ease;
  cursor: pointer;
}

.abuse-contact__email:hover {
  opacity: 0.85;
}

.abuse-contact__email:focus-visible {
  outline: 2px solid rgba(255, 255, 255, 0.55);
  outline-offset: 3px;
  border-radius: 4px;
}

.abuse-contact__hint {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.5;
  color: var(--pub-on-dark-soft);
}

.abuse-contact__response {
  margin: 0;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  font-size: 13px;
  line-height: 1.55;
  color: var(--pub-on-dark-soft);
}

/* ── Right: form ── */
.abuse-form-panel {
  padding: 32px 36px 36px;
  border: 1px solid var(--pub-hairline);
  border-radius: 16px;
  background: var(--pub-canvas);
  box-shadow: 0 1px 2px rgba(17, 17, 17, 0.03);
}

.abuse-form-panel__header {
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--pub-hairline-soft);
}

.abuse-form-panel__title {
  margin: 0 0 8px;
  font-family: var(--pub-display);
  font-size: 20px;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.35px;
  color: var(--pub-ink);
}

.abuse-form-panel__desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.55;
  color: var(--pub-muted);
}

.abuse-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.abuse-form :deep(.el-form-item__label) {
  font-size: 14px;
  font-weight: 600;
  color: var(--pub-ink);
  padding-bottom: 8px;
}

.abuse-form :deep(.el-input__wrapper),
.abuse-form :deep(.el-textarea__inner),
.abuse-form :deep(.el-input-tag__wrapper) {
  border-radius: var(--pub-radius-md);
  box-shadow: 0 0 0 1px var(--pub-hairline) inset;
  background: var(--pub-canvas);
  transition: box-shadow 180ms ease, background-color 180ms ease;
}

.abuse-form :deep(.el-input__wrapper:hover),
.abuse-form :deep(.el-textarea__inner:hover),
.abuse-form :deep(.el-input-tag__wrapper:hover) {
  box-shadow: 0 0 0 1px #c4c8d0 inset;
}

.abuse-form :deep(.el-input__wrapper.is-focus),
.abuse-form :deep(.el-textarea__inner:focus),
.abuse-form :deep(.el-input-tag__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--pub-ink) inset, 0 0 0 3px rgba(17, 17, 17, 0.08);
}

.abuse-form__tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.45;
  color: var(--pub-muted);
}

.abuse-form__tip .el-icon {
  flex-shrink: 0;
  margin-top: 2px;
}

.abuse-form__code-row {
  display: flex;
  gap: 12px;
  width: 100%;
}

.abuse-form__code-row .el-input {
  flex: 1;
}

.abuse-form__code-btn {
  flex-shrink: 0;
  min-width: 128px;
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-md);
  background: var(--pub-surface-soft);
  color: var(--pub-ink);
  font-family: var(--pub-font);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 180ms ease, border-color 180ms ease, color 180ms ease;
}

.abuse-form__code-btn:hover:not(:disabled) {
  background: var(--pub-hairline-soft);
  border-color: #d1d5db;
}

.abuse-form__code-btn:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 2px;
}

.abuse-form__code-btn:disabled {
  background: var(--pub-hairline-soft);
  color: var(--pub-muted);
  cursor: not-allowed;
}

.abuse-form__turnstile {
  display: flex;
  justify-content: center;
  margin: 4px 0 20px;
}

.abuse-form__turnstile :deep(.turnstile-container) {
  border: none;
  background: var(--pub-surface-soft);
}

.abuse-form__error {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 16px;
  padding: 12px 16px;
  border-radius: var(--pub-radius-md);
  background: #fef2f2;
  border: 1px solid #fecaca;
  font-size: 14px;
  line-height: 1.5;
  color: var(--pub-error);
}

.abuse-form__actions {
  margin-top: 4px;
}

.abuse-form__submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  min-height: 48px;
  padding: 12px 20px;
  border: none;
  border-radius: var(--pub-radius-md);
  background: var(--pub-ink);
  color: var(--pub-on-dark);
  font-family: var(--pub-font);
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 180ms ease, opacity 180ms ease;
}

.abuse-form__submit:hover:not(:disabled) {
  background: var(--pub-primary-active);
}

.abuse-form__submit:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 3px;
}

.abuse-form__submit:disabled {
  background: var(--pub-hairline);
  color: var(--pub-muted);
  cursor: not-allowed;
}

.abuse-form__spinner {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 2px solid var(--pub-hairline);
  border-top-color: var(--pub-ink);
  border-radius: 50%;
  animation: abuse-spin 0.6s linear infinite;
}

.abuse-form__spinner--light {
  border-color: rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
}

@keyframes abuse-spin {
  to { transform: rotate(360deg); }
}

.w-full {
  width: 100%;
}

.button-tooltip-wrapper {
  display: inline-flex;
}

@media (min-width: 961px) {
  .abuse-info {
    position: sticky;
    top: 96px;
  }
}

@media (max-width: 960px) {
  .abuse-layout {
    grid-template-columns: 1fr;
    max-width: 560px;
    gap: 36px;
  }

  .abuse-info {
    order: 1;
    gap: 24px;
    padding-top: 0;
  }

  .abuse-form-panel {
    order: 2;
    padding: 28px 24px 32px;
  }

  .abuse-types {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .abuse-page {
    padding: 28px 0 56px;
  }

  .abuse-header__title {
    font-size: 26px;
  }

  .abuse-form__code-row {
    flex-direction: column;
  }

  .abuse-form__code-btn {
    width: 100%;
  }

  .abuse-contact {
    padding: 18px;
  }

  .abuse-form-panel {
    padding: 24px 18px 28px;
    border-radius: 14px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .abuse-form__submit,
  .abuse-form__code-btn,
  .abuse-contact__email,
  .abuse-types li,
  .abuse-form :deep(.el-input__wrapper),
  .abuse-form :deep(.el-textarea__inner),
  .abuse-form :deep(.el-input-tag__wrapper) {
    transition: none;
  }

  .abuse-form__spinner {
    animation: none;
  }
}
</style>

<template>
  <div class="verification-page">
    <!-- Disabled state -->
    <section v-if="featureChecked && !featureEnabled" class="disabled-card">
      <el-empty :description="t('selfServiceVerification.featureDisabled')" />
    </section>

    <!-- Locked state -->
    <section v-else-if="featureChecked && featureEnabled && !featureUnlocked" class="disabled-card">
      <el-empty style="margin:140px auto;padding:0 20px;" :description="t('selfServiceVerification.locked')" image="/picture/锁定.png" :image-size="70">
        <template #description>
          <p class="locked-title">{{ t('selfServiceVerification.locked') }}</p>
          <el-alert style="margin: 12px 0;" type="primary" center :closable="false" class="submit-requirements">{{ t('selfServiceVerification.lockedFeatureDesc') }}</el-alert>
          <el-alert type="warning" center :closable="false" class="submit-requirements">{{ t('selfServiceVerification.lockedDesc') }}</el-alert>
          <!-- <p class="locked-feature-desc">{{ t('selfServiceVerification.lockedFeatureDesc') }}</p> -->
          <!-- <p class="locked-desc">{{ t('selfServiceVerification.lockedDesc') }}</p> -->
        </template>
        <el-button type="primary" @click="$router.push('/user/shop')">{{ t('selfServiceVerification.goToShop') }}</el-button>
      </el-empty>
    </section>

    <!-- Intro / landing mode -->
    <template v-else-if="featureEnabled && featureUnlocked && !flowMode">
      <div class="hero-card">
        <div class="hero-content">
          <div class="hero-text">
            <p>{{ t('selfServiceVerification.intro.description') }}</p>
          </div>
          <el-button type="primary" size="large" round class="hero-cta" @click="enterFlow">
            {{ t('selfServiceVerification.intro.createFlow') }}
            <el-icon class="ml-1"><ArrowRight /></el-icon>
          </el-button>
        </div>
      </div>

      <div class="feature-grid">
        <div class="feature-item">
          <div class="feature-body">
            <h3>{{ t('selfServiceVerification.features.tencentTitle') }}</h3>
            <p>{{ t('selfServiceVerification.features.tencentDesc') }}</p>
          </div>
        </div>
        <div class="feature-item">
          <div class="feature-body">
            <h3>{{ t('selfServiceVerification.features.aliyunTitle') }}</h3>
            <p>{{ t('selfServiceVerification.features.aliyunDesc') }}</p>
          </div>
        </div>
        <div class="feature-item">
          <div class="feature-body">
            <h3>{{ t('selfServiceVerification.features.vercelTitle') }}</h3>
            <p>{{ t('selfServiceVerification.features.vercelDesc') }}</p>
          </div>
        </div>
        <div class="feature-item">
          <div class="feature-body">
            <h3>{{ t('selfServiceVerification.features.otherTitle') }}</h3>
            <p>{{ t('selfServiceVerification.features.otherDesc') }}</p>
          </div>
        </div>
      </div>

      <el-card class="doc-card" shadow="never">
        <template #header>
          <div class="card-title">
            <span class="title-icon"><el-icon><QuestionFilled /></el-icon></span>
            <span>{{ t('selfServiceVerification.faq.title') }}</span>
          </div>
        </template>
        <el-collapse class="faq-panel">
          <el-collapse-item :title="t('selfServiceVerification.faq.workQ')" name="work">
            {{ t('selfServiceVerification.faq.workA') }}
          </el-collapse-item>
          <el-collapse-item :title="t('selfServiceVerification.faq.apiQ')" name="api">
            {{ t('selfServiceVerification.faq.apiA') }}
          </el-collapse-item>
          <el-collapse-item :title="t('selfServiceVerification.faq.securityQ')" name="security">
            {{ t('selfServiceVerification.faq.securityA') }}
          </el-collapse-item>
          <el-collapse-item :title="t('selfServiceVerification.faq.supplementQ')" name="Supplement">
            {{ t('selfServiceVerification.faq.supplementA') }}<br />
            <span style="color: orange;">{{ t('selfServiceVerification.faq.supplementWarning') }}</span>
          </el-collapse-item>
          <el-collapse-item :title="t('selfServiceVerification.faq.instructionsQ')" name="Instructions">
            {{ t('selfServiceVerification.faq.instructionsA') }}
          </el-collapse-item>
        </el-collapse>
      </el-card>
    </template>

    <!-- Flow mode -->
    <template v-else-if="featureEnabled && featureUnlocked">
      <div class="flow-header-card">
        <div class="flow-header-text">
          <div class="flow-header-title">
            <span class="title-icon"><el-icon><MagicStick /></el-icon></span>
            <h1>Create Verification Flow</h1>
          </div>
        </div>
        <el-button round @click="leaveFlow" :disabled="step === 3 && activeFlow?.status === 'running'">
          <el-icon class="mr-1"><ArrowLeft /></el-icon>
          {{ t('selfServiceVerification.flow.backToIntro') }}
        </el-button>
      </div>

      <el-card class="steps-card" shadow="never">
        <el-steps :active="step" finish-status="success" align-center class="modern-steps verification-steps">
          <el-step :title="t('selfServiceVerification.flow.stepFill')" />
          <el-step :title="t('selfServiceVerification.flow.stepAuth')" />
          <el-step :title="t('selfServiceVerification.flow.stepRun')" />
          <el-step :title="t('selfServiceVerification.flow.stepDone')" />
        </el-steps>
      </el-card>

      <el-card v-if="step === 0" class="step-card" shadow="never">
        <template #header>
          <div class="card-title">
            <span class="title-icon"><el-icon><Edit /></el-icon></span>
            <span>{{ t('selfServiceVerification.flow.edit') }}</span>
          </div>
        </template>
        <el-form label-width="140px" class="verification-form">
          <el-form-item :label="t('selfServiceVerification.flow.purpose')">
            <el-tooltip :content="t('selfServiceVerification.flow.purposeTip')" placement="top">
              <el-segmented v-model="form.purpose" :options="purposeOptions" />
            </el-tooltip>
          </el-form-item>
          <el-form-item :label="t('selfServiceVerification.flow.platform')">
            <el-select v-model="form.platform" class="w-full platform-select" @change="onPlatformChange">
              <el-option v-for="item in platformOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-alert v-if="form.platform === 'vercel'" type="info" :closable="false" class="form-alert">
            {{ t('selfServiceVerification.flow.vercelTokenAlert') }}
            <el-link type="primary" :href="credentialMeta.ramUrl" target="_blank" rel="noopener noreferrer">{{ credentialMeta.ramUrl }}</el-link>
          </el-alert>
          <el-alert v-else type="warning" :closable="false" class="form-alert">
            {{ t('selfServiceVerification.flow.permissionAlert') }}
            <el-link type="primary" :href="credentialMeta.ramUrl" target="_blank" rel="noopener noreferrer">{{ credentialMeta.ramUrl }}</el-link>
          </el-alert>
          <el-form-item v-if="form.platform !== 'vercel'" :label="credentialMeta.accessLabel">
            <el-input v-model="form.accessKey" clearable :placeholder="credentialMeta.accessLabel" />
          </el-form-item>
          <el-form-item :label="credentialMeta.secretLabel">
            <el-input v-model="form.secretKey" clearable show-password :placeholder="credentialMeta.secretLabel" />
          </el-form-item>
          <el-form-item :label="t('selfServiceVerification.flow.domainSelect')">
            <el-input
              v-if="form.platform === 'vercel'"
              v-model="form.customDomain"
              clearable
              :placeholder="t('selfServiceVerification.flow.vercelDomainPlaceholder')"
              maxlength="253"
              @input="form.customDomain = form.customDomain.toLowerCase()"
            />
            <el-select
              v-else
              v-model="form.domainId"
              filterable
              clearable
              :placeholder="t('selfServiceVerification.flow.domainPlaceholder')"
              class="w-full"
              :loading="domainLoading"
            >
              <el-option
                v-for="item in domains"
                :key="item.domainId"
                :label="domainOptionLabel(item)"
                :value="item.domainId"
                :disabled="isDomainSelfServiceDisabled(item)"
              />
            </el-select>
            <div v-if="form.platform === 'vercel'" class="vercel-domain-tip">
              {{ t('selfServiceVerification.flow.vercelDomainTip') }}
            </div>
          </el-form-item>
        </el-form>
        <div class="step-actions">
          <el-button type="primary" size="large" round :loading="validating" @click="handleValidate">
            {{ t('selfServiceVerification.flow.nextStep') }}
            <el-icon class="ml-1"><ArrowRight /></el-icon>
          </el-button>
        </div>
      </el-card>

      <el-card v-if="step === 1" class="step-card center-card" shadow="never">
        <template v-if="validating">
          <div class="status-illustration loading">
            <el-icon class="loading-icon"><Loading /></el-icon>
          </div>
          <h2>{{ t('selfServiceVerification.flow.fetching') }}</h2>
          <p class="status-desc">{{ t('selfServiceVerification.flow.fetchingDesc', { platform: platformName }) }}</p>
        </template>
        <template v-else-if="validation">
          <el-result icon="success" :title="t('selfServiceVerification.flow.authSuccess')" :sub-title="t('selfServiceVerification.flow.authSuccessSubtitle', { domain: validation.domain, platform: validation.platformName })" />
          <template v-if="validation.requiresProjectSelection">
            <el-alert type="info" :closable="false" class="form-alert">
              {{ t('selfServiceVerification.flow.vercelProjectAlert', { platform: validation.platformName }) }}
            </el-alert>
            <el-form label-width="140px" class="verification-form">
              <el-form-item :label="t('selfServiceVerification.flow.vercelProject')">
                <el-select v-model="form.projectId" filterable clearable class="w-full" :placeholder="t('selfServiceVerification.flow.vercelProjectPlaceholder')">
                  <el-option v-for="proj in (validation.projects || [])" :key="proj.id" :label="proj.name" :value="proj.id" />
                </el-select>
              </el-form-item>
            </el-form>
          </template>
          <el-alert v-else type="info" :closable="false" class="form-alert">
            {{ t('selfServiceVerification.flow.authSuccessAlert', { platform: validation.platformName }) }}
          </el-alert>
          <div class="step-actions">
            <el-button size="large" round @click="step = 0">
              <el-icon class="mr-1"><ArrowLeft /></el-icon>
              {{ t('selfServiceVerification.flow.prevStep') }}
            </el-button>
            <el-button type="primary" size="large" round :loading="creating" :disabled="validation.requiresProjectSelection && !form.projectId" @click="handleCreate">
              {{ t('selfServiceVerification.flow.createDomainFlow') }}
              <el-icon class="ml-1"><ArrowRight /></el-icon>
            </el-button>
          </div>
        </template>
        <template v-else>
          <el-result icon="error" :title="t('selfServiceVerification.flow.authFailed')" :sub-title="validateError || t('selfServiceVerification.flow.authFailedDefault')" />
          <div class="step-actions">
            <el-button type="primary" round @click="step = 0">
              <el-icon class="mr-1"><ArrowLeft /></el-icon>
              {{ t('selfServiceVerification.flow.prevStep') }}
            </el-button>
          </div>
        </template>
      </el-card>

      <el-card v-if="step === 2" class="step-card center-card" shadow="never">
        <div class="status-illustration loading">
          <el-icon class="loading-icon"><Loading /></el-icon>
        </div>
        <h2>{{ t('selfServiceVerification.flow.running') }}</h2>
        <p class="status-desc">{{ t('selfServiceVerification.flow.runningDesc') }}</p>
        <div class="progress-wrap">
          <el-progress :percentage="activeFlow?.progress || 0" :stroke-width="14" striped striped-flow />
        </div>
        <div class="flow-message">{{ activeFlow?.message || t('selfServiceVerification.flow.preparing') }}</div>
        <div v-if="activeFlow?.updatedAt" class="flow-time">{{ t('selfServiceVerification.flow.lastUpdate') }}{{ activeFlow.updatedAt }}</div>
        <div class="step-actions">
          <el-button type="danger" plain round :loading="cancelling" :disabled="!activeFlow?.cancellable" @click="handleCancel">{{ t('selfServiceVerification.flow.cancelTask') }}</el-button>
        </div>
      </el-card>

      <el-card v-if="step === 3" class="step-card center-card" shadow="never">
        <el-result
          :icon="resultIcon"
          :title="resultTitle"
          :sub-title="activeFlow?.message || activeFlow?.errorMessage"
        />
        <el-alert v-if="activeFlow?.status === 'success'" type="success" :closable="false" show-icon class="form-alert">
          <template v-if="activeFlow.platform === 'vercel'">
            {{ t('selfServiceVerification.flow.vercelSuccessAlert', { platform: activeFlow.platformName }) }}
            <el-link v-if="activeFlow.manageUrl" type="primary" :href="activeFlow.manageUrl" target="_blank" rel="noopener noreferrer">{{ activeFlow.manageUrl }}</el-link>
          </template>
          <template v-else>
            {{ t('selfServiceVerification.flow.successAlert', { platform: activeFlow.platformName }) }}
          </template>
        </el-alert>
        <el-alert v-if="activeFlow?.status === 'failed'" type="error" :closable="false" show-icon class="form-alert">
          {{ activeFlow.errorMessage || t('selfServiceVerification.flow.failAlertDefault') }}
        </el-alert>
        <div class="step-actions">
          <el-button type="primary" size="large" round @click="resetFlow">{{ t('selfServiceVerification.flow.createNewFlow') }}</el-button>
        </div>
      </el-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ArrowRight, Edit, Loading, MagicStick, QuestionFilled } from '@element-plus/icons-vue'
import {
  cancelSelfServiceVerificationFlow,
  createSelfServiceVerificationFlow,
  getCurrentSelfServiceVerificationFlow,
  getSelfServiceVerificationDomains,
  getSelfServiceVerificationFlow,
  getSelfServiceVerificationStatus,
  validateSelfServiceVerification,
  type SelfServiceVerificationDomainOption,
  type SelfServiceVerificationFlow,
  type SelfServiceVerificationValidation
} from '@/api/self-service-verification'
import { getPublicConfig } from '@/api/common'

const { t } = useI18n()
const featureChecked = ref(false)
const featureEnabled = ref(false)
const featureUnlocked = ref(false)
const flowMode = ref(false)
const step = ref(0)
const domainLoading = ref(false)
const validating = ref(false)
const creating = ref(false)
const cancelling = ref(false)
const domains = ref<SelfServiceVerificationDomainOption[]>([])
const validation = ref<SelfServiceVerificationValidation | null>(null)
const validateError = ref('')
const activeFlow = ref<SelfServiceVerificationFlow | null>(null)
let pollTimer: ReturnType<typeof setInterval> | null = null

const form = reactive({
  purpose: 'third_party_subdomain_add',
  platform: 'tencentcloud',
  accessKey: '',
  secretKey: '',
  domainId: '',
  customDomain: '',
  projectId: ''
})

const purposeOptions = computed(() => [{ label: t('selfServiceVerification.flow.purposeOption'), value: 'third_party_subdomain_add' }])
const platformOptions = computed(() => [
  { label: t('selfServiceVerification.flow.platformTencent'), value: 'tencentcloud' },
  { label: t('selfServiceVerification.flow.platformAliyun'), value: 'aliyun' },
  { label: t('selfServiceVerification.flow.platformVercel'), value: 'vercel' }
])

const credentialMeta = computed(() => {
  if (form.platform === 'tencentcloud') {
    return { accessLabel: 'SecretId', secretLabel: 'SecretKey', ramUrl: 'https://console.cloud.tencent.com/cam' }
  }
  if (form.platform === 'vercel') {
    return { accessLabel: '', secretLabel: 'Vercel Token', ramUrl: 'https://vercel.com/account/settings/tokens' }
  }
  return { accessLabel: 'AccessKey ID', secretLabel: 'AK Secret', ramUrl: 'https://ram.console.aliyun.com/users' }
})

const platformName = computed(() => {
  if (form.platform === 'tencentcloud') return t('selfServiceVerification.platformDisplay.tencentcloud')
  if (form.platform === 'vercel') return t('selfServiceVerification.platformDisplay.vercel')
  return t('selfServiceVerification.platformDisplay.aliyun')
})

const onPlatformChange = () => {
  form.accessKey = ''
  form.secretKey = ''
  form.projectId = ''
  form.domainId = ''
  form.customDomain = ''
  validation.value = null
  validateError.value = ''
}
const resultIcon = computed(() => activeFlow.value?.status === 'success' ? 'success' : activeFlow.value?.status === 'cancelled' ? 'warning' : 'error')
const resultTitle = computed(() => {
  if (activeFlow.value?.status === 'success') return t('selfServiceVerification.flow.resultSuccess')
  if (activeFlow.value?.status === 'cancelled') return t('selfServiceVerification.flow.resultCancelled')
  return t('selfServiceVerification.flow.resultFailed')
})

const enterFlow = async () => {
  flowMode.value = true
  await loadDomains()
}

const leaveFlow = () => {
  flowMode.value = false
}

const loadDomains = async () => {
  domainLoading.value = true
  try {
    domains.value = await getSelfServiceVerificationDomains()
  } finally {
    domainLoading.value = false
  }
}

const VERCEL_MAX_EXTRA_LABELS = 2
const DOMAIN_LABEL_PATTERN = /^[a-z0-9]([a-z0-9-]*[a-z0-9])?$/
const FQDN_PATTERN = /^([a-z0-9]([a-z0-9-]*[a-z0-9])?\.)+[a-z]{2,}$/

const isDomainSelfServiceDisabled = (item: SelfServiceVerificationDomainOption) =>
  item.selfServiceVerificationAllowed === false

const domainOptionLabel = (item: SelfServiceVerificationDomainOption) => {
  if (isDomainSelfServiceDisabled(item)) {
    return `${item.domain} ${t('selfServiceVerification.flow.domainDisabledSuffix')}`
  }
  return item.domain
}

const matchVercelDomain = (input: string) => {
  const trimmed = input.trim().toLowerCase().replace(/\.$/, '')
  if (!trimmed || !FQDN_PATTERN.test(trimmed)) {
    return { ok: false as const, message: t('selfServiceVerification.messages.invalidDomain') }
  }
  let matched: SelfServiceVerificationDomainOption | null = null
  for (const item of domains.value) {
    const owned = item.domain.toLowerCase()
    if (trimmed === owned || trimmed.endsWith('.' + owned)) {
      if (!matched || owned.length > matched.domain.length) {
        matched = item
      }
    }
  }
  if (!matched) {
    return { ok: false as const, message: t('selfServiceVerification.messages.domainNotOwned') }
  }
  if (isDomainSelfServiceDisabled(matched)) {
    return {
      ok: false as const,
      reason: 'self_service_disabled' as const,
      message: t('selfServiceVerification.messages.domainSelfServiceDisabled')
    }
  }
  if (trimmed !== matched.domain.toLowerCase()) {
    const prefix = trimmed.slice(0, trimmed.length - matched.domain.length - 1)
    if (!prefix || prefix.split('.').some(part => !DOMAIN_LABEL_PATTERN.test(part))) {
      return { ok: false as const, message: t('selfServiceVerification.messages.invalidDomain') }
    }
    if (prefix.split('.').length > VERCEL_MAX_EXTRA_LABELS) {
      return {
        ok: false as const,
        message: t('selfServiceVerification.messages.domainTooDeep', { max: VERCEL_MAX_EXTRA_LABELS })
      }
    }
  }
  return { ok: true as const, normalized: trimmed }
}

const validateForm = () => {
  if (!form.secretKey.trim()) {
    ElMessage.warning(t('selfServiceVerification.messages.incomplete'))
    return false
  }
  if (form.platform !== 'vercel' && !form.accessKey.trim()) {
    ElMessage.warning(t('selfServiceVerification.messages.incomplete'))
    return false
  }
  if (form.platform === 'vercel') {
    const result = matchVercelDomain(form.customDomain)
    if (!result.ok) {
      ElMessage.warning(result.message)
      return false
    }
    form.customDomain = result.normalized
  } else if (!form.domainId) {
    ElMessage.warning(t('selfServiceVerification.messages.incomplete'))
    return false
  }
  return true
}

const handleValidate = async () => {
  if (form.platform === 'vercel') {
    const result = matchVercelDomain(form.customDomain)
    if (!result.ok && result.reason === 'self_service_disabled') {
      validation.value = null
      validateError.value = result.message
      step.value = 1
      return
    }
  }
  if (!validateForm()) return
  validating.value = true
  validation.value = null
  validateError.value = ''
  form.projectId = ''
  step.value = 1
  try {
    validation.value = await validateSelfServiceVerification({ ...form })
  } catch (error) {
    validateError.value = error instanceof Error ? error.message : t('selfServiceVerification.messages.validateError')
  } finally {
    validating.value = false
  }
}

const handleCreate = async () => {
  if (validation.value?.requiresProjectSelection && !form.projectId) {
    ElMessage.warning(t('selfServiceVerification.messages.selectProject'))
    return
  }
  if (form.platform === 'vercel') {
    const result = matchVercelDomain(form.customDomain)
    if (!result.ok) {
      ElMessage.warning(result.message)
      return
    }
    form.customDomain = result.normalized
  }
  await ElMessageBox.confirm(t('selfServiceVerification.messages.createConfirm'), t('selfServiceVerification.messages.createConfirmTitle'), {
    confirmButtonText: t('selfServiceVerification.messages.createConfirmOk'),
    cancelButtonText: t('selfServiceVerification.messages.cancel'),
    type: 'warning'
  })
  creating.value = true
  try {
    activeFlow.value = await createSelfServiceVerificationFlow({ ...form })
    step.value = 2
    startPolling()
  } finally {
    creating.value = false
  }
}

const startPolling = () => {
  stopPolling()
  pollTimer = setInterval(pollFlow, 3000)
  pollFlow()
}

const pollFlow = async () => {
  if (!activeFlow.value?.flowId) return
  try {
    activeFlow.value = await getSelfServiceVerificationFlow(activeFlow.value.flowId)
    if (['success', 'failed', 'cancelled'].includes(activeFlow.value.status)) {
      step.value = 3
      stopPolling()
    }
  } catch (error) {
    stopPolling()
  }
}

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

const handleCancel = async () => {
  if (!activeFlow.value?.flowId) return
  await ElMessageBox.confirm(t('selfServiceVerification.messages.cancelTaskConfirm'), t('selfServiceVerification.messages.cancelTaskTitle'), {
    confirmButtonText: t('selfServiceVerification.messages.cancelTaskOk'),
    cancelButtonText: t('selfServiceVerification.messages.cancel'),
    type: 'warning'
  })
  cancelling.value = true
  try {
    await cancelSelfServiceVerificationFlow(activeFlow.value.flowId)
    await pollFlow()
  } finally {
    cancelling.value = false
  }
}

const resetFlow = async () => {
  activeFlow.value = null
  validation.value = null
  validateError.value = ''
  step.value = 0
  form.accessKey = ''
  form.secretKey = ''
  form.projectId = ''
  form.customDomain = ''
  form.domainId = ''
  await loadDomains()
}

onMounted(async () => {
  try {
    const config = await getPublicConfig()
    featureEnabled.value = String(config?.self_service_verification_enabled ?? 'false') === 'true'
  } catch {
    featureEnabled.value = false
  }
  if (featureEnabled.value) {
    try {
      const status = await getSelfServiceVerificationStatus()
      featureUnlocked.value = !!status?.unlocked
    } catch {
      featureUnlocked.value = false
    }
  }
  featureChecked.value = true
  if (!featureEnabled.value || !featureUnlocked.value) return
  const current = await getCurrentSelfServiceVerificationFlow().catch(() => null)
  if (current) {
    activeFlow.value = current
    flowMode.value = true
    step.value = ['success', 'failed', 'cancelled'].includes(current.status) ? 3 : 2
    if (step.value === 2) startPolling()
  }
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.verification-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1200px;
  margin: auto;
  padding: 4px;
}

.page-content-shell {
  max-width: 860px;
  margin: 0 auto;
}

/* Disabled / empty */
.disabled-card {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 360px;
  background: #fff;
  border-radius: 22px;
  border: 1px solid #e5e7eb;
  /* box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06); */
}

.locked-title {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.locked-feature-desc {
  margin: 0 0 8px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--el-text-color-regular);
}

.locked-desc {
  margin: 0 0 16px;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

/* Hero */
.hero-card {
  position: relative;
  padding: 32px;
  border-radius: 22px;
  color: #fff;
  background:
    radial-gradient(circle at top left, rgba(255, 255, 255, 0.28), transparent 34%),
    linear-gradient(135deg, #1d4ed8 0%, #2563eb 48%, #7c3aed 100%);
  box-shadow: 0 20px 55px rgba(37, 99, 235, 0.24);
  overflow: hidden;
}

.hero-card::after {
  content: '';
  position: absolute;
  right: -64px;
  bottom: -80px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  pointer-events: none;
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.hero-text { flex: 1; min-width: 0; }

.hero-card h1 {
  margin: 0 0 10px;
  font-size: 30px;
  color: #fff;
  font-family: 'title';
}

.hero-card p {
  margin: 0;
  max-width: 760px;
  opacity: 0.94;
  font-size: 15px;
  line-height: 1.85;
}

.hero-cta {
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.95);
  color: #1d4ed8;
  border-color: transparent;
  font-weight: 600;
}
.hero-cta:hover { background: #fff; color: #1e3a8a; }

/* Feature grid */
.feature-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.feature-item {
  display: flex;
  gap: 14px;
  padding: 20px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: linear-gradient(180deg, #fff, #f8fafc);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.04);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
  align-items: center;
  justify-content: center;
}

.feature-item:hover {
  border-color: #bfdbfe;
  box-shadow: 0 16px 38px rgba(37, 99, 235, 0.1);
  transform: translateY(-1px);
}

.feature-body h3 { margin: 0 0 6px; font-size: 16px; color: #0f172a; }
.feature-body p { margin: 0; line-height: 1.7; color: #64748b; font-size: 13px; }

/* Cards (FAQ / steps / step content) shared appearance */
.doc-card,
.steps-card,
.step-card {
  border-radius: 18px;
  border: 1px solid #e5e7eb;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06);
}

.doc-card :deep(.el-card__header),
.step-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom-color: #eef2f7;
}

.doc-card :deep(.el-card__body),
.steps-card :deep(.el-card__body),
.step-card :deep(.el-card__body) {
  padding: 22px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  color: #0f172a;
  font-size: 15px;
}

.title-icon {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 10px;
  color: #2563eb;
  background: #eff6ff;
}

/* FAQ */
.faq-panel { border-top: 0; border-bottom: 0; }
.doc-card :deep(.el-collapse) { border-top: 0; border-bottom: 0; }
.doc-card :deep(.el-collapse-item__header) {
  min-height: 50px;
  border-radius: 12px;
  padding: 0 12px;
  color: #0f172a;
  font-weight: 600;
}
.doc-card :deep(.el-collapse-item__header:hover) { background: #f8fafc; }
.doc-card :deep(.el-collapse-item__content) {
  padding: 8px 12px 18px;
  color: #475569;
  line-height: 1.85;
  text-align: left;
}
.doc-card :deep(.el-collapse-item__wrap) { border-bottom-color: #eef2f7; }

/* Flow header */
.flow-header-card {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
  padding: 22px 26px;
  background: #fff;
  border-radius: 18px;
  border: 1px solid #e5e7eb;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06);
}

.flow-header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  justify-content: center;
}
.flow-header-title h1 {
  margin: 0;
  font-size: 26px;
  color: #3598ff;
  font-family: 'title';
  letter-spacing: 1px
}
.flow-header-card p {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 13px;
}

/* Steps */
.steps-card {
  border-radius: 18px;
  border: 1px solid #e5e7eb;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.05);
}

.steps-card :deep(.el-card__body) { padding: 18px 20px; }
.verification-steps { margin: 0; }

/* Step content */
.step-card { background: #fff; }
.center-card { text-align: center; }
.verification-form { max-width: 760px; margin: 0 auto; }

.form-alert {
  margin: 0 auto 20px;
  max-width: 760px;
  border-radius: 12px;
}

.step-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 24px;
  flex-wrap: wrap;
}

.status-illustration {
  display: grid;
  place-items: center;
  width: 76px;
  height: 76px;
  margin: 8px auto 12px;
  border-radius: 50%;
  background: linear-gradient(135deg, #eff6ff, #ede9fe);
  border: 1px solid #dbeafe;
}

.status-illustration.loading { box-shadow: 0 0 0 6px rgba(37, 99, 235, 0.06); }

.loading-icon {
  font-size: 36px;
  color: #2563eb;
  animation: spin 1s linear infinite;
}

.center-card h2 {
  margin: 4px 0 8px;
  font-size: 20px;
  color: #0f172a;
}

.status-desc {
  margin: 0 auto;
  max-width: 540px;
  color: #64748b;
  line-height: 1.75;
}

.progress-wrap {
  max-width: 620px;
  margin: 22px auto 0;
}

.flow-message {
  margin-top: 16px;
  color: #334155;
  font-weight: 600;
}

.flow-time {
  margin-top: 6px;
  color: #94a3b8;
  font-size: 13px;
}

/* Utilities */
.w-full { width: 100%; }
.ml-1 { margin-left: 6px; }
.mr-1 { margin-right: 6px; }

.vercel-domain-tip {
  width: 100%;
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.6;
  text-align: left;
}

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 920px) {
  .hero-content { flex-direction: column; align-items: flex-start; }
  .hero-cta { width: 100%; justify-content: center; }
  .feature-grid { grid-template-columns: 1fr; }
  .flow-header-card { flex-direction: column; align-items: stretch; }
  /* .flow-header-card .el-button { align-self: flex-start; } */
  .hero-card { padding: 24px; }
}

@media (max-width: 768px) {
  .verification-form :deep(.el-form-item) {
    display: block;
    margin-bottom: 18px;
  }
  .verification-form :deep(.el-form-item__label) {
    display: block;
    width: 100% !important;
    text-align: left;
    padding: 0 0 6px;
    line-height: 1.5;
    height: auto;
    justify-content: flex-start;
  }
  .verification-form :deep(.el-form-item__content) {
    margin-left: 0 !important;
    justify-content: flex-start;
    text-align: left;
  }
  .verification-form :deep(.el-segmented) {
    width: 100%;
  }
  .flow-header-title h1 {
    font-size: 20px;
  }
  .hero-card p {
    font-size: 12px;
  }
}

.modern-steps {
  display: flex;
  align-items: stretch;
}

.modern-steps :deep(.el-step) {
  min-width: 0;
}

.modern-steps :deep(.el-step__head) {
  position: relative;
}

.modern-steps :deep(.el-step__head.is-finish .el-step__icon) {
  background: linear-gradient(135deg, #5aa9ff, #3598ff);
  color: #fff;
  border-color: transparent;
  box-shadow: 0 0 0 6px rgba(53, 152, 255, 0.14);
}

.modern-steps :deep(.el-step__head.is-process .el-step__icon) {
  background: linear-gradient(135deg, #5aa9ff, #3598ff);
  color: #fff;
  border-color: transparent;
  box-shadow: 0 0 0 6px rgba(53, 152, 255, 0.16), 0 8px 18px rgba(53, 152, 255, 0.22);
}

.modern-steps :deep(.el-step__head.is-wait .el-step__icon) {
  background: #f5f7fb;
  color: #94a3b8;
  border-color: #d8e1ee;
}

.modern-steps :deep(.el-step__line) {
  left: calc(50% + 18px);
  right: calc(-50% + 18px);
  height: 2px;
  background-color: #dbe6f3;
}

.modern-steps :deep(.el-step:last-child .el-step__line) {
  display: none;
}

.modern-steps :deep(.el-step__icon-inner) {
  font-weight: 700;
}

.modern-steps :deep(.el-step__title) {
  margin-top: 14px;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  line-height: 1.4;
}

.modern-steps :deep(.el-step__title.is-process) { color:#3598ff; font-weight:700; }
.modern-steps :deep(.el-step__title.is-finish) { color:#0f172a; }
.modern-steps :deep(.el-step__icon) { transition: all .25s ease; }

.verification-steps {
  margin: 0;
}
</style>

<template>
  <div class="transfer-page-wrapper">
    <!-- Top Banner -->
    <div class="modern-banner">
      <div class="banner-content">
        <h1 class="banner-title">
          <el-icon class="banner-icon"><Connection /></el-icon>
          Domain Transfer
        </h1>
      </div>
      <div class="banner-decoration">
        <div class="circle-1"></div>
        <div class="circle-2"></div>
      </div>
    </div>

    <UserPageWithSidebar>
    <el-card shadow="never" class="transfer-card border-none">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="header-title">
              {{ t('domain.transfer.title') }}
            </span>
          </div>
          <div class="header-actions">
            <el-badge :hidden="pendingTransferInCount === 0" :value="pendingTransferInCount > 99 ? '99+' : pendingTransferInCount">
              <el-button type="primary" plain @click="router.push('/user/domain/transfer/in')" round>
                <el-icon class="mr-1"><Download /></el-icon>{{ t('domain.transfer.inButton') }}
              </el-button>
            </el-badge>
            <el-button type="warning" plain @click="router.push('/user/domain/transfer/out')" round>
              <el-icon class="mr-1"><Upload /></el-icon>{{ t('domain.transfer.outButton') }}
            </el-button>
          </div>
        </div>
      </template>

      <div class="transfer-container page-content-shell">
      <el-card shadow="never" class="steps-panel">
        <el-steps :active="currentStep" finish-status="success" align-center class="modern-steps transfer-steps">
          <el-step :title="t('domain.transfer.step1')" />
          <el-step :title="t('domain.transfer.step2')" />
          <el-step :title="t('domain.transfer.step3')" />
          <el-step :title="t('domain.transfer.step4')" />
        </el-steps>
      </el-card>

      <!-- Step 1: Notice -->
      <div v-show="currentStep === 0" class="step-content">
        <el-alert :title="t('domain.transfer.alert')" type="warning" effect="dark" :closable="false" center show-icon class="mb-20" />
        <el-alert v-if="transferRestricted" :title="t('domain.transfer.accountRestrictedAlert')" type="error" :closable="false" show-icon class="mb-20" />

        <el-collapse class="mb-20" expand-icon-position="left" accordion>
          <el-collapse-item :title="t('domain.transfer.whatIsTransfer')" name="1">
            <div class="agreement-text">
              <p>{{ t('domain.transfer.whatIsTransferDesc') }}</p>
            </div>
          </el-collapse-item>
          <el-collapse-item :title="t('domain.transfer.transferNotice')" name="2">
            <div class="agreement-text">
              <p>{{ t('domain.transfer.transferNoticeDesc') }}</p>
            </div>
          </el-collapse-item>
        </el-collapse>

        <div class="agreement-checkboxes mb-20">
          <el-checkbox v-model="agreementChecked">{{ t('domain.transfer.agreeNotice') }}</el-checkbox>
          <el-checkbox v-model="cannotRecoverChecked">{{ t('domain.transfer.cannotRecoverNotice') }}</el-checkbox>
        </div>

        <div class="step-actions">
          <el-button type="primary" :disabled="!agreementChecked || !cannotRecoverChecked || transferRestricted" @click="currentStep = 1">
            <el-icon style="margin-right: 3px;"><SuccessFilled /></el-icon>
            {{ t('domain.transfer.next') }}
          </el-button>
        </div>
      </div>

      <!-- Step 2: Transfer Form -->
      <div v-show="currentStep === 1" class="step-content">
        <el-alert :title="t('domain.transfer.alert')" type="warning" effect="dark" :closable="false" center show-icon class="mb-20" />

        <el-alert v-if="selectedRestrictedReason" type="error" :closable="false" show-icon class="mb-20 transfer-wrap-alert">
          <div class="transfer-wrap-text">{{ selectedRestrictedReason }}</div>
        </el-alert>

        <el-form label-position="top" class="transfer-form custom-transfer-form">
          <div class="form-section-card mb-20">
            <div class="section-header transfer-section-domains">
              <div class="icon-wrapper orange-icon">
                <el-icon><Link /></el-icon>
              </div>
              <div class="header-content">
                <div class="title">
                  {{ t('domain.transfer.selectDomainsTitle') }}
                  <el-tag v-if="selectedDomainItems.length" size="small" type="warning" effect="light" class="ml-2 count-tag">
                    {{ t('domain.transfer.selectedCount', { count: selectedDomainItems.length }) }}
                  </el-tag>
                </div>
                <div class="desc">{{ t('domain.transfer.selectDomainsDesc') }}</div>
              </div>
            </div>

            <el-form-item label-width="0">
              <el-select
                v-model="form.domainIds"
                multiple
                filterable
                clearable
                collapse-tags
                collapse-tags-tooltip
                class="w-full transfer-domain-select"
                :placeholder="t('domain.transfer.selectDomainsPlaceholder')"
              >
                <el-option
                  v-for="item in domainOptions"
                  :key="item.id"
                  :label="item.domain"
                  :value="item.id"
                  :disabled="item.disabled"
                >
                  <div class="option-row">
                    <span :class="{ 'text-secondary': item.disabledReason }">{{ item.domain }}</span>
                    <el-tag v-if="isForbiddenTransferOption(item)" type="danger" effect="light" size="small" class="option-tag">
                      {{ t('domain.transfer.forbiddenTransfer') }}
                    </el-tag>
                  </div>
                </el-option>
              </el-select>

              <div v-if="selectedDomainItems.length" class="selected-domains-preview">
                <!-- <div class="selected-domains-label">{{ t('domain.transfer.selectedDomainsPreview') }}</div> -->
                <div class="selected-chips">
                  <el-tag
                    v-for="item in selectedDomainItems"
                    :key="item.id"
                    closable
                    round
                    effect="plain"
                    class="domain-chip"
                    @close="removeSelectedDomain(item.id)"
                  >
                    {{ item.domain }}
                  </el-tag>
                </div>
              </div>
            </el-form-item>
          </div>

          <div class="transfer-flow-divider mb-20" aria-hidden="true">
            <span class="flow-line"></span>
            <el-icon class="flow-arrow"><Right /></el-icon>
            <span class="flow-line"></span>
          </div>

          <div class="form-section-card mb-20">
            <div class="section-header transfer-section-target">
              <div class="icon-wrapper blue-icon">
                <el-icon><User /></el-icon>
              </div>
              <div class="header-content">
                <div class="title">{{ t('domain.transfer.targetAccountTitle') }}</div>
                <div class="desc">{{ t('domain.transfer.targetAccountDesc') }}</div>
              </div>
            </div>

            <el-form-item label-width="0">
              <el-input
                v-model="form.targetKeyword"
                clearable
                class="transfer-target-input"
                :placeholder="t('domain.transfer.targetPlaceholder')"
              >
                <template #prefix>
                  <el-icon class="input-prefix-icon"><User /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </div>

          <div class="step-actions">
            <el-button round @click="currentStep = 0">{{ t('domain.transfer.prevStep') }}</el-button>
            <el-button type="primary" round :disabled="isNextDisabled" @click="handleNext" :loading="checking">
              {{ t('domain.transfer.next') }}
              <el-icon class="ml-1"><Right /></el-icon>
            </el-button>
          </div>
        </el-form>
      </div>

      <!-- Step 3: Confirm Info -->
      <div v-show="currentStep === 2" class="step-content">

        <el-alert type="warning" effect="dark" :closable="false" center class="mb-20 transfer-wrap-alert">
          <div class="transfer-wrap-text">{{ t('domain.transfer.pendingTip') }}</div>
        </el-alert>

        <el-alert type="info" :closable="false" show-icon class="mb-20 transfer-wrap-alert">
          <div class="transfer-wrap-text">{{ transferSummary }}</div>
        </el-alert>

        <div v-if="target" class="target-box mb-20">
          <el-avatar v-if="target.avatar" :src="getAvatarUrl(target.avatar)" :size="54" />
          <el-avatar v-else :size="54">{{ target.username?.charAt(0).toUpperCase() }}</el-avatar>
          <div>
            <div class="target-name">{{ target.username }}</div>
            <div class="target-email">{{ target.maskedEmail }}</div>
          </div>
        </div>

        <el-descriptions :column="1" border class="mb-20 confirm-descriptions">
          <el-descriptions-item :label="t('domain.transfer.domains')">
            {{ transferDomainNames || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('domain.transfer.fromUser')">
            {{ currentUser?.username || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('domain.transfer.targetUser')">
            {{ target?.username || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('domain.transfer.domainDetails')">
            <div class="domain-detail-list">
              <div v-for="item in transferDetailRows" :key="item.id" class="domain-detail-item">
                <div class="domain-detail-name" :class="{ 'domain-name-advanced': isAdvancedDomain(item.registerTier) }">{{ item.domain }}</div>
                <div class="domain-detail-meta">
                  <span>{{ t('domain.transfer.remainingDays') }}: {{ item.remaining }}</span>
                  <span>{{ t('domain.transfer.dnsRecordCount') }}: {{ item.recordCount }}</span>
                </div>
              </div>
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <div class="verify-row mb-20">
          <el-input v-model="form.emailCode" :placeholder="t('domain.transfer.emailCodePlaceholder')" />
          <el-button :loading="sendingCode" :disabled="sendingCode || countdown > 0" @click="sendCode">{{ countdown > 0 ? `${countdown}s` : t('domain.transfer.sendCode') }}</el-button>
        </div>

        <Turnstile
          ref="turnstileRef"
          action="domain_transfer_apply"
          @success="onTurnstileSuccess"
          @error="onTurnstileError"
          @expired="onTurnstileExpired"
        />

        <div class="step-actions mt-20">
          <el-button @click="currentStep = 1">{{ t('domain.transfer.prevStep') }}</el-button>
          <el-button type="primary" :loading="submitting" @click="submitTransfer">{{ t('domain.transfer.confirmTransfer') }}</el-button>
        </div>
      </div>

      <!-- Step 4: Result -->
      <div v-show="currentStep === 3" class="step-content">
        <el-result
          icon="success"
          :title="t('domain.transfer.resultTitle')"
          :sub-title="t('domain.transfer.resultSubTitle')"
        >
          <template #extra>
            <div class="result-tip mb-20" style="color: var(--el-text-color-secondary); font-size: 14px; max-width: 400px; margin: 0 auto; text-align: center; line-height: 1.5;">
              {{ t('domain.transfer.resultTip') }}
            </div>
            <el-button type="primary" @click="router.push('/user/domain/transfer/out')">{{ t('domain.transfer.backToOut') }}</el-button>
          </template>
        </el-result>
      </div>
    </div>
    <img src="/picture/00022-36577658952.png" class="corner-bg-img" alt="DnsNeko Footer Illustration" />
  </el-card>
    </UserPageWithSidebar>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getDashboardStats } from '@/api/dashboard'
import { createDomainTransfer, findTransferTarget, getDomainDetail, getTransferableDomains, type Domain, type DomainTransferTarget, type TransferableDomainOption, sendDomainTransferCode } from '@/api/domain'
import { getUserProfile, type UserProfile } from '@/api/user'
import Turnstile from '@/components/Turnstile.vue'
import UserPageWithSidebar from '@/components/user/UserPageWithSidebar.vue'
import { isAdvancedDomain } from '@/utils/domain-tier'

const router = useRouter()
const { t } = useI18n()
const domainOptions = ref<TransferableDomainOption[]>([])
const target = ref<DomainTransferTarget | null>(null)
const currentUser = ref<UserProfile | null>(null)
const transferDomainDetails = ref<Domain[]>([])
const countdown = ref(0)
const sendingCode = ref(false)
const submitting = ref(false)
const transferRestricted = ref(false)
const pendingTransferInCount = ref(0)
const turnstileToken = ref('')
const turnstileRef = ref()
const currentStep = ref(0)
const agreementChecked = ref(false)
const cannotRecoverChecked = ref(false)
const checking = ref(false)

const selectedDomainItems = computed(() =>
  domainOptions.value.filter(item => form.domainIds.includes(item.id))
)

const selectedRestrictedDomains = computed(() => {
  if (!form.domainIds.length) return [] as TransferableDomainOption[]
  return domainOptions.value.filter(item => form.domainIds.includes(item.id) && item.disabledReason)
})

const selectedRestrictedReason = computed(() => {
  if (!selectedRestrictedDomains.value.length) return null
  const todayLimited = selectedRestrictedDomains.value.filter(item => item.disabledReason?.includes('今日已提交过转移申请'))
  if (todayLimited.length) {
    return t('domain.transfer.restrictedDomainsToday', {
      domains: todayLimited.map(item => item.domain).join('，')
    })
  }
  const reasons = selectedRestrictedDomains.value
    .map(item => item.disabledReason)
    .filter(Boolean)
  return reasons.join('；')
})

const isNextDisabled = computed(() => {
  return transferRestricted.value || !!selectedRestrictedReason.value
})

const transferDomainNames = computed(() => transferDomainDetails.value.map(item => item.domain).join(', '))

const transferDetailRows = computed(() => transferDomainDetails.value.map(item => ({
  id: item.id,
  domain: item.domain,
  registerTier: item.registerTier,
  remaining: getRemainingDays(item.expireTime),
  recordCount: item.recordCount || 0
})))

let timer: number | undefined

const form = reactive({
  domainIds: [] as string[],
  targetKeyword: '',
  emailCode: ''
})

const isTurnstileRequired = () => !!turnstileRef.value?.isEnabled?.()

const getAvatarUrl = (avatar?: string) => avatar ? `/api/common/avatars/${avatar}` : ''

const transferSummary = computed(() => {
  const names = domainOptions.value.filter(item => form.domainIds.includes(item.id)).map(item => item.domain)
  return t('domain.transfer.confirmSummary', { count: names.length, domains: names.join(', '), username: target.value?.username || '' })
})

const getRemainingDays = (expireTime?: string) => {
  if (!expireTime) return t('domain.transfer.permanent')
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  const days = Math.ceil(diff / (1000 * 60 * 60 * 24))
  return days <= 0 ? t('domain.transfer.expired') : `${days} ${t('domain.transfer.daysUnit')}`
}

const fetchDomains = async () => {
  domainOptions.value = await getTransferableDomains()
}

const removeSelectedDomain = (id: string) => {
  form.domainIds = form.domainIds.filter(domainId => domainId !== id)
}

const isForbiddenTransferOption = (item: TransferableDomainOption) => {
  if (!item.disabled || !item.disabledReason) return false
  if (item.disabledReason.includes('今日已提交过转移申请')) return false
  if (item.disabledReason.includes('待处理转移申请')) return false
  return item.status !== 1
}

const fetchRestriction = async () => {
  const profile = await getUserProfile()
  currentUser.value = profile
  transferRestricted.value = profile.restrictTransferDomain === 1
}

const fetchTransferDomainDetails = async () => {
  transferDomainDetails.value = await Promise.all(form.domainIds.map(id => getDomainDetail(id)))
}

const fetchBadgeStats = async () => {
  try {
    const res = await getDashboardStats()
    pendingTransferInCount.value = Number(res.pendingTransferInCount || 0)
  } catch (error) {
    console.error('Failed to fetch transfer badge stats', error)
  }
}

const handleNext = async () => {
  if (transferRestricted.value) {
    ElMessage.warning(t('domain.transfer.accountRestrictedAlert'))
    return
  }
  if (!form.domainIds.length) {
    ElMessage.warning(t('domain.transfer.selectRequired'))
    return
  }
  if (!form.targetKeyword.trim()) {
    ElMessage.warning(t('domain.transfer.targetRequired'))
    return
  }
  
  checking.value = true
  transferDomainDetails.value = []
  try {
    target.value = await findTransferTarget(form.targetKeyword.trim())
    await fetchTransferDomainDetails()
    currentStep.value = 2
  } catch (error) {
    console.error('Failed to find target', error)
  } finally {
    checking.value = false
  }
}

const sendCode = async () => {
  if (transferRestricted.value) {
    ElMessage.warning(t('domain.transfer.accountRestrictedAlert'))
    return
  }
  if (sendingCode.value || countdown.value > 0) {
    return
  }

  sendingCode.value = true
  try {
    await sendDomainTransferCode()
    ElMessage.success(t('domain.transfer.codeSent'))
    countdown.value = 60
    if (timer) {
      window.clearInterval(timer)
    }
    timer = window.setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0 && timer) {
        countdown.value = 0
        window.clearInterval(timer)
        timer = undefined
      }
    }, 1000)
  } finally {
    sendingCode.value = false
  }
}

const submitTransfer = async () => {
  if (transferRestricted.value) {
    ElMessage.warning(t('domain.transfer.accountRestrictedAlert'))
    return
  }
  if (!form.emailCode.trim()) {
    ElMessage.warning(t('domain.transfer.codeRequired'))
    return
  }
  if (isTurnstileRequired() && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }

  submitting.value = true
  try {
    await createDomainTransfer({
      domainIds: form.domainIds,
      targetKeyword: form.targetKeyword.trim(),
      emailCode: form.emailCode.trim()
    }, turnstileToken.value)
    currentStep.value = 3
  } catch (error) {
    console.error('Failed to submit domain transfer', error)
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    submitting.value = false
  }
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

onMounted(fetchDomains)
onMounted(fetchRestriction)
onMounted(fetchBadgeStats)
</script>

<style scoped>

.transfer-page-wrapper {
  animation: fadeIn 0.4s ease-in-out;
}

.modern-banner {
  background: linear-gradient(135deg, #e65c00 0%, #ff8a2b 55%, #F9D423 100%);
  border-radius: 16px;
  padding: 28px 32px;
  margin-bottom: 20px;
  color: #fff;
  position: relative;
  overflow: hidden;
  box-shadow: 0 10px 28px rgba(230, 92, 0, 0.22);
}
.modern-banner::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255,255,255,0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255,255,255,0.08) 1px, transparent 1px);
  background-size: 28px 28px;
  -webkit-mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  pointer-events: none;
}

.banner-content {
  position: relative;
  z-index: 2;
}

.banner-title {
  font-size: 32px;
  font-weight: bold;
  margin: 0;
  display: flex;
  align-items: center;
  color: #fff;
  letter-spacing: 1px;
  font-family: 'titleB';
}

.banner-icon {
  margin-right: 12px;
  font-size: 28px;
  color: #fff;
}

.banner-decoration {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  overflow: hidden;
  pointer-events: none;
}

.circle-1, .circle-2 {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.circle-1 {
  width: 300px;
  height: 300px;
  top: -100px;
  right: -50px;
}

.circle-2 {
  width: 150px;
  height: 150px;
  bottom: -50px;
  right: 200px;
}

.border-none {
  border: none !important;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04) !important;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.transfer-card { 
  min-height: calc(100vh - 140px); 
  position: relative;
}
.corner-bg-img {
  position: absolute;
  right: 0;
  bottom: 0;
  height: 200px;
  pointer-events: none;
  z-index: 0;
  opacity: 0.8;
}
.card-header { display:flex; justify-content:space-between; align-items:center; }
.header-actions { display:flex; gap:12px; }
.transfer-form {
  width: 100%;
}

.custom-transfer-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.form-section-card {
  background: #ffffff;
  border: 1px solid #ffe2bd;
  border-radius: 16px;
  padding: 18px 22px 22px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 4px 14px rgba(230, 92, 0, 0.04);
}

.form-section-card:hover {
  border-color: #ffc888;
  box-shadow: 0 6px 18px rgba(230, 92, 0, 0.08);
}

.section-header {
  position: relative;
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}

.icon-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  font-size: 18px;
  margin-right: 14px;
  flex-shrink: 0;
}

.orange-icon {
  background: linear-gradient(135deg, #fff0e5, #ffe8d4);
  color: #e65c00;
}

.blue-icon {
  background: linear-gradient(135deg, #e8f1ff, #dce9ff);
  color: #3598ff;
}

.header-content {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.header-content .title {
  font-size: 15px;
  font-weight: 700;
  color: #3d2a14;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.header-content .desc {
  font-size: 13px;
  color: #8a6a3d;
  line-height: 1.5;
  text-align: left;
}

.count-tag {
  border-radius: 999px;
  padding: 0 10px;
  background: #fff7eb;
  border-color: #ffd9a8;
  color: #c45a00;
  font-weight: 600;
}

.option-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
}

.option-tag {
  margin-left: 8px;
  flex-shrink: 0;
}

.transfer-domain-select :deep(.el-select__wrapper) {
  min-height: 44px;
  border-radius: 12px;
  border: 1px solid #f0dcc0;
  background: #fffdf8;
  box-shadow: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
  padding-left: 18px;
}

.transfer-domain-select :deep(.el-select__wrapper:hover) {
  border-color: #ffc888;
}

.transfer-domain-select :deep(.el-select__wrapper.is-focused) {
  border-color: #e65c00;
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(230, 92, 0, 0.1);
}

.transfer-target-input :deep(.el-input__wrapper) {
  min-height: 44px;
  border-radius: 12px;
  border: 1px solid #dfe8f7;
  background: #fbfcff;
  box-shadow: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.transfer-target-input :deep(.el-input__wrapper:hover) {
  border-color: #b7d3ff;
}

.transfer-target-input :deep(.el-input__wrapper.is-focus) {
  border-color: #3598ff;
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(53, 152, 255, 0.1);
}

.input-prefix-icon {
  color: #94a3b8;
}

.selected-domains-preview {
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  background: linear-gradient(180deg, #fffdf880, #fff7eb80);
  border: 1px dashed #ffd9a8;
}

/* .selected-domains-label {
  font-size: 12px;
  font-weight: 600;
  color: #a67c52;
  margin-bottom: 10px;
} */

.selected-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.domain-chip {
  cursor: default;
  border-color: #ffd9a8;
  background: #ffffff;
  color: #7a4a12;
  font-weight: 500;
  max-width: 100%;
}

.domain-chip :deep(.el-tag__content) {
  overflow: hidden;
  text-overflow: ellipsis;
}

.transfer-flow-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 24px;
}

.flow-line {
  flex: 1;
  height: 2px;
  background: linear-gradient(90deg, transparent, #ffd9a8 20%, #ffd9a8 80%, transparent);
}

.flow-arrow {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, #fff0e5, #ffe8d4);
  color: #e65c00;
  font-size: 16px;
  box-shadow: 0 4px 12px rgba(230, 92, 0, 0.12);
}

.ml-1 {
  margin-left: 4px;
}

.ml-2 {
  margin-left: 8px;
}
.transfer-container {
  padding: 20px 0;
  position: relative;
  z-index: 1;
}

.page-content-shell {
  max-width: 860px;
  margin: 0 auto;
}

.steps-panel {
  margin-bottom: 20px;
  border: 1px solid #e5eaf2;
  border-radius: 18px;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.05) !important;
}

.steps-panel :deep(.el-card__body) {
  padding: 18px 20px;
}
.w-full { width: 100%; }
.mb-20 { margin-bottom: 20px; }
.text-secondary { color: #909399; }
.transfer-wrap-text {
  white-space: normal;
  word-break: break-all;
  overflow-wrap: anywhere;
  line-height: 1.5;
}

.transfer-wrap-alert :deep(.el-alert__content) {
  min-width: 0;
}

.transfer-wrap-alert :deep(.is-big) {
  width: var(--el-alert-icon-size);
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

.modern-steps :deep(.el-step__line-inner) {
  height: 2px;
  border: 0 !important;
  background: linear-gradient(90deg, #ff9c55 0%, #e65c00 100%) !important;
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

.transfer-steps {
  margin: 0;
}

@media (prefers-reduced-motion: reduce) {
  .transfer-page-wrapper, .step-content { animation: none; }
  .step-actions .el-button:hover, .domain-detail-item:hover { transform: none; }
}

.step-content {
  animation: fadeIn 0.3s ease;
  margin-top: 30px;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.step-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 30px;
}

.mt-20 {
  margin-top: 20px;
}

.agreement-text {
  padding: 0 10px;
  color: var(--el-text-color-regular);
  line-height: 1.6;
}

.agreement-text p {
  margin-bottom: 10px;
  text-align: left;
}

.agreement-checkboxes {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 20px;
  padding: 16px 18px;
  background: linear-gradient(180deg, #fffdf880, #fff7eb80);
  border: 1px solid #ffe2bd80;
  border-radius: 14px;
  transition: border-color .2s ease, box-shadow .2s ease;
}
.agreement-checkboxes:hover {
  border-color: #ffc888;
  box-shadow: 0 4px 14px rgba(230, 92, 0, 0.08);
}

.agreement-checkboxes :deep(.el-checkbox__label) {
  white-space: normal;
  word-break: break-word;
  line-height: 1.5;
  display: inline-block;
  vertical-align: middle;
}

.agreement-checkboxes :deep(.el-checkbox) {
  white-space: normal;
  align-items: flex-start;
  height: auto;
  display: flex;
}

.agreement-checkboxes :deep(.el-checkbox__label) {
  line-height: 1.5;
  padding-left: 8px;
  white-space: normal;
  word-break: break-word;
  text-align: left;
}

.confirm-descriptions {
  margin-top: 20px;
}

.confirm-descriptions :deep(.el-descriptions__cell) {
  vertical-align: top;
}

.confirm-descriptions :deep(.el-descriptions__content) {
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 1.6;
}

.domain-detail-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.domain-detail-item {
  padding: 10px 14px;
  border-radius: 10px;
  background: var(--el-fill-color-light);
  border-left: 3px solid #e65c00;
  transition: background-color .2s ease, transform .15s ease;
}
.domain-detail-item:hover {
  background: #fff7eb;
  transform: translateX(2px);
}

.domain-detail-name {
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 4px;
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 1.6;
}

.domain-detail-name.domain-name-advanced {
  color: #FE576D;
}

.domain-detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.confirm-descriptions :deep(.el-descriptions__label) {
  width: 140px;
  vertical-align: top;
}

.target-box {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
  padding: 16px 18px;
  background: linear-gradient(135deg, #fff7eb 0%, #fffdf5 100%);
  border: 1px solid #ffe2bd;
  border-radius: 14px;
  position: relative;
  overflow: hidden;
  transition: box-shadow .2s ease, transform .15s ease;
}
.target-box::before {
  content:'';
  position:absolute; inset:auto -30px -30px auto;
  width:120px; height:120px; border-radius:50%;
  background: radial-gradient(circle, rgba(230,92,0,0.12), transparent 70%);
  pointer-events:none;
}
.target-box:hover { box-shadow: 0 6px 18px rgba(230,92,0,0.12); }
.target-name { font-size:18px; font-weight:600; color:#3d2a14; }
.target-email { color:#8a6a3d; margin-top:4px; font-size:13px; }
.expire-tip { color:#909399; margin-bottom:16px; }
.verify-row { display:flex; gap:12px; }
.verify-row .el-button { min-width: 110px; }

@media (max-width: 600px) {
  .card-header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-actions {
    display: flex;
    justify-content: center;
  }

  .transfer-container {
    padding: 12px 0;
    margin-bottom: 120px;
  }

  .form-section-card {
    padding: 16px 16px 18px;
  }

  .section-header {
    align-items: flex-start;
  }

  .transfer-flow-divider {
    padding: 0 8px;
  }

  .selected-chips {
    gap: 6px;
  }

  .verify-row {
    flex-direction: column;
  }

  .verify-row .el-button {
    align-self: flex-end;
  }

  .target-box {
    align-items: flex-start;
  }

  .domain-detail-meta {
    flex-direction: column;
    gap: 4px;
  }

  .confirm-descriptions :deep(.el-descriptions__label) {
    width: 110px;
  }
}

@media (max-width: 550px) {
  .banner-icon {
    display: none;
  }
  .banner-title {
    justify-content: center;
    line-height: 40px;
    font-size: 28px;
  }
}

@media (max-width: 1400px) {
  .transfer-container {
    margin-bottom: 120px;
  }
}

@media (max-width: 530px) {
  .transfer-container {
    margin-bottom: 200px;
  }
}

</style>

<template>
  <el-card shadow="never" class="ticket-create-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <el-button link @click="router.back()">
            <el-icon><ArrowLeft /></el-icon> {{ t('common.back') }}
          </el-button>
          <span class="ml-10">{{ t('ticket.create') }}</span>
        </div>
      </div>
    </template>

    <div class="create-container">
      <div class="create-hero">
        <div>
          <h2>Submit Ticket</h2>
          <p>{{ t('ticket.createPage.tip') }}</p>
        </div>
      </div>

      <el-alert
        v-if="ticketRestricted"
        :title="t('ticket.createPage.restrictAlert')"
        type="error"
        :closable="false"
        show-icon
        class="mb-20"
      />
      <el-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-width="100px"
        class="create-form"
        v-loading="loading"
      >
        <el-form-item :label="t('ticket.createPage.title')" prop="title">
          <el-input v-model="formData.title" :placeholder="t('ticket.createPage.titlePlaceholder')" />
        </el-form-item>

        <el-form-item :label="t('ticket.createPage.category')" prop="category">
          <el-select v-model="formData.category" :placeholder="t('ticket.createPage.categoryPlaceholder')" class="w-full">
            <el-option :label="t('ticket.categories.domainApply')" value="域名申请" />
            <el-option :label="t('ticket.categories.dnsResolve')" value="DNS解析" />
            <el-option :label="t('ticket.categories.accountIssue')" value="账号问题" />
            <el-option :label="t('ticket.categories.violationAppeal')" value="违规申诉" />
            <el-option :label="t('ticket.categories.featureSuggestion')" value="功能建议" />
            <el-option :label="t('ticket.categories.other')" value="其他" />
          </el-select>
        </el-form-item>

        <el-form-item :label="t('ticket.createPage.priority')" prop="priority">
          <el-radio-group v-model="formData.priority">
            <el-radio :value="0">{{ t('ticket.priority.normal') }}</el-radio>
            <el-radio :value="1">{{ t('ticket.priority.urgent') }}</el-radio>
          </el-radio-group>
          <div class="form-tip">{{ t('ticket.createPage.priorityTip') }}</div>
        </el-form-item>

        <el-form-item :label="t('ticket.createPage.content')" prop="content">
          <el-input
            v-model="formData.content"
            type="textarea"
            :rows="6"
            :placeholder="t('ticket.createPage.contentPlaceholder')"
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>

        <Turnstile
          ref="turnstileRef"
          action="ticket_create"
          @success="onTurnstileSuccess"
          @error="onTurnstileError"
          @expired="onTurnstileExpired"
        />

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">{{ t('ticket.createPage.submit') }}</el-button>
          <el-button @click="resetForm">{{ t('domain.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { createTicket, type TicketCreateData } from '@/api/ticket'
import { getUserProfile } from '@/api/user'
import Turnstile from '@/components/Turnstile.vue'

const router = useRouter()
const { t } = useI18n()
const formRef = ref<FormInstance>()
const loading = ref(false)
const submitting = ref(false)
const turnstileToken = ref('')
const turnstileRef = ref()
const ticketRestricted = ref(false)

const formData = reactive<TicketCreateData>({
  title: '',
  category: '',
  priority: 0,
  content: ''
})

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

const rules = computed<FormRules<TicketCreateData>>(() => ({
  title: [
    { required: true, message: t('ticket.createPage.inputTitle'), trigger: 'blur' },
    { min: 5, max: 50, message: t('ticket.createPage.titleLen'), trigger: 'blur' }
  ],
  category: [
    { required: true, message: t('ticket.createPage.selectCategory'), trigger: 'change' }
  ],
  content: [
    { required: true, message: t('ticket.createPage.inputContent'), trigger: 'blur' },
    { min: 10, message: t('ticket.createPage.contentLen'), trigger: 'blur' }
  ]
}))

const handleSubmit = async () => {
  if (ticketRestricted.value) {
    ElMessage.warning(t('ticket.createPage.restrictAlert'))
    return
  }
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      if (isTurnstileRequired() && !turnstileToken.value) {
        ElMessage.warning(t('common.completeHumanVerification'))
        return
      }

      try {
        await ElMessageBox.confirm(
          t('ticket.createPage.submit'),
          t('common.tips'),
          {
            type: 'warning',
            confirmButtonText: t('common.confirm'),
            cancelButtonText: t('common.cancel')
          }
        )
      } catch {
        return
      }

      submitting.value = true
      try {
        await createTicket(formData, turnstileToken.value)
        ElMessage.success(t('ticket.createPage.success'))
        router.push('/user/ticket')
      } catch (error) {
        console.error('Failed to create ticket', error)
        turnstileRef.value?.reset()
        turnstileToken.value = ''
        ElMessage.error(t('ticket.createPage.submitFail'))
      } finally {
        submitting.value = false
      }
    }
  })
}

const resetForm = () => {
  if (!formRef.value) return
  formRef.value.resetFields()
}

const fetchRestriction = async () => {
  const profile = await getUserProfile()
  ticketRestricted.value = profile.restrictSubmitTicket === 1
}

onMounted(fetchRestriction)
</script>

<style scoped>
.ticket-create-card {
  min-height: calc(100vh - 140px);
  border: 0;
  border-radius: 24px;
  background:
    radial-gradient(circle at 100% 0%, rgba(103, 194, 58, 0.1), transparent 32%),
    linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
  box-shadow: 0 18px 45px rgba(31, 45, 61, 0.08);
  overflow: hidden;
}

.ticket-create-card :deep(.el-card__header) {
  border-bottom: 0;
  padding: 18px 22px 8px;
}

.ticket-create-card :deep(.el-card__body) {
  padding: 18px 22px 28px;
}

.card-header {
  display: flex;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}

.create-container {
  max-width: 920px;
  margin: 0 auto;
  padding: 20px 0;
}

.create-hero {
  display: flex;
  gap: 18px;
  align-items: center;
  margin-bottom: 22px;
  padding: 24px;
  border-radius: 24px;
  background:
    linear-gradient(135deg, rgba(64, 158, 255, 0.96), rgba(103, 194, 58, 0.86)),
    radial-gradient(circle at 90% 20%, rgba(255, 255, 255, 0.38), transparent 30%);
  color: #ffffff;
  box-shadow: 0 16px 35px rgba(64, 158, 255, 0.18);
  justify-content: center;
}

.create-hero h2 {
  margin: 6px 0 8px;
  font-size: 26px;
  line-height: 1.2;
  font-family: 'titleB';
  color: #fff;
}

.create-hero p {
  margin: 0;
  line-height: 1.7;
  opacity: 0.9;
  font-size: 14px;
}

.create-form {
  padding: 26px 28px 10px;
  border: 1px solid #edf2f7;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 14px 34px rgba(17, 24, 39, 0.06);
}

.create-form :deep(.el-input__wrapper),
.create-form :deep(.el-textarea__inner),
.create-form :deep(.el-select__wrapper) {
  border-radius: 14px;
  box-shadow: 0 0 0 1px #e6edf5 inset;
}

.create-form :deep(.el-textarea__inner) {
  min-height: 160px !important;
}

.create-form :deep(.el-form-item__label) {
  color: #526477;
  font-weight: 700;
}

.create-form :deep(.el-radio) {
  padding: 8px 14px;
  border-radius: 999px;
  background: #f5f8fc;
  margin-right: 10px;
}

.create-form :deep(.el-button) {
  border-radius: 999px;
  padding-left: 20px;
  padding-right: 20px;
}

.w-full {
  width: 100%;
}

.mb-20 {
  margin-bottom: 20px;
}

.ml-10 {
  margin-left: 10px;
}

.form-tip {
  font-size: 12px;
  color: #E6A23C;
  margin-left: 10px;
  display: inline-block;
}

@media (max-width: 600px) {
  .ticket-create-card :deep(.el-card__header),
  .ticket-create-card :deep(.el-card__body) {
    padding-left: 14px;
    padding-right: 14px;
  }

  .card-header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-left {
    min-width: 0;
  }

  .create-container {
    padding: 12px 0;
  }

  .create-hero {
    align-items: flex-start;
    padding: 20px;
  }

  .create-hero h2 {
    font-size: 22px;
  }

  .hero-icon {
    width: 48px;
    height: 48px;
    flex-basis: 48px;
    font-size: 24px;
  }

  .create-form {
    padding: 20px 16px 4px;
    border-radius: 20px;
  }

  .create-form :deep(.el-form-item) {
    display: flex;
    flex-direction: column;
    align-items: stretch;
    margin-bottom: 18px;
  }

  .create-form :deep(.el-form-item__label) {
    width: 100% !important;
    justify-content: flex-start;
    text-align: left;
    line-height: 1.5;
    margin-bottom: 8px;
    padding: 0;
  }

  .create-form :deep(.el-form-item__content) {
    width: 100%;
    margin-left: 0 !important;
  }

  .create-form :deep(.el-form-item:last-child .el-form-item__content) {
    justify-content: flex-end;
    flex-wrap: wrap;
  }

  .form-tip {
    margin-left: 0;
    margin-top: 8px;
  }
}

@media (max-width: 550px) {
  .create-form {
    padding: 0;
    border: 0;
    border-radius: 0;
    background: transparent;
    box-shadow: none;
  }
}
</style>

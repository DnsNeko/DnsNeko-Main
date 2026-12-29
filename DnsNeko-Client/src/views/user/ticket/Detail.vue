<template>
  <el-card shadow="never" class="ticket-detail-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <el-button link @click="router.back()">
            <el-icon><ArrowLeft /></el-icon> {{ t('common.back') }}
          </el-button>
          <span class="ml-10">{{ t('ticket.detail.title', { id: ticketId }) }}</span>
        </div>
        <div class="header-right">
          <el-tag :type="getStatusType(ticketInfo?.status || 0)">{{ getStatusText(ticketInfo?.status || 0) }}</el-tag>
        </div>
      </div>
    </template>

    <div v-loading="loading" class="detail-container">
      <div class="ticket-header mb-20">
        <h2 class="ticket-title">
          <span class="mr-10">{{ ticketInfo?.title }}</span>
          <el-tag size="small" :type="ticketInfo?.priority === 1 ? 'danger' : 'primary'">
            {{ ticketInfo?.priority === 1 ? t('ticket.priority.urgent') : t('ticket.priority.normal') }}
          </el-tag>
        </h2>
        <div class="ticket-meta">
          <span class="mr-20">{{ t('ticket.detail.category') }}: {{ getCategoryName(ticketInfo?.category) }}</span>
          <span>{{ t('ticket.detail.createTime') }}: {{ formatDateTime(ticketInfo?.createTime) }}</span>
        </div>
      </div>

      <el-divider />

      <div class="ticket-content">
        <!-- Initial Description -->
        <div class="reply-item user-reply">
          <div class="reply-header">
            <span class="username">
              <el-avatar
                v-if="userStore.userInfo?.avatar"
                :size="28"
                :src="getAvatarUrl(userStore.userInfo.avatar)"
                class="reply-avatar"
              />
              <el-avatar
                v-else
                :size="28"
                :style="{ backgroundColor: getAvatarColor(userStore.userInfo?.username) }"
                class="reply-avatar"
              >
                {{ userStore.userInfo?.username?.charAt(0).toUpperCase() }}
              </el-avatar>
              {{ ticketInfo?.username || t('ticket.detail.me') }}
            </span>
            <span class="time">{{ formatDateTime(ticketInfo?.createTime) }}</span>
          </div>
          <div class="reply-body">
            {{ ticketInfo?.content }}
          </div>
        </div>

        <!-- Replies -->
        <div v-for="reply in ticketInfo?.replies" :key="reply.id" class="reply-item" :class="reply.userType === 1 ? 'admin-reply' : 'user-reply'">
          <div class="reply-header">
            <span class="username">
              <template v-if="reply.userType !== 1">
                <el-avatar
                  v-if="userStore.userInfo?.avatar"
                  :size="28"
                  :src="getAvatarUrl(userStore.userInfo.avatar)"
                  class="reply-avatar"
                />
                <el-avatar
                  v-else
                  :size="28"
                  :style="{ backgroundColor: getAvatarColor(userStore.userInfo?.username) }"
                  class="reply-avatar"
                >
                  {{ userStore.userInfo?.username?.charAt(0).toUpperCase() }}
                </el-avatar>
              </template>
              {{ reply.userType === 1 ? t('ticket.detail.admin') : t('ticket.detail.me') }}
              <el-tag v-if="reply.userType === 1" size="small" type="primary" class="ml-5">{{ t('ticket.detail.official') }}</el-tag>
            </span>
            <span class="time">{{ formatDateTime(reply.createTime) }}</span>
          </div>
          <div class="reply-body">
            {{ reply.content }}
          </div>
        </div>
      </div>

      <el-divider />

      <!-- Action Area -->
      <div v-if="ticketInfo && ticketInfo.status !== 3" class="reply-action">
        <el-input
          v-model="replyContent"
          type="textarea"
          :rows="4"
          :placeholder="t('ticket.detail.replyPlaceholder')"
          maxlength="500"
          show-word-limit
          class="mb-10"
        />
        <Turnstile
          ref="turnstileRef"
          action="ticket_reply"
          @success="onTurnstileSuccess"
          @error="onTurnstileError"
          @expired="onTurnstileExpired"
        />
        <div class="action-buttons">
          <el-button type="primary" @click="handleReply" :loading="replying" :disabled="isReplyDisabled">
            {{ t('ticket.detail.reply') }}
          </el-button>
          <el-button type="danger" plain @click="handleClose" :loading="closing">
            {{ t('ticket.detail.closeTicket') }}
          </el-button>
        </div>
      </div>
      <div v-else class="ticket-closed-tip">
        <el-alert :title="t('ticket.detail.closedTip')" type="info" center show-icon :closable="false" />
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTicketDetail, replyTicket, closeTicket, type TicketDetail } from '@/api/ticket'
import Turnstile from '@/components/Turnstile.vue'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()
const ticketId = String(route.params.id)

const loading = ref(false)
const replying = ref(false)
const closing = ref(false)
const ticketInfo = ref<TicketDetail>()
const replyContent = ref('')
const turnstileToken = ref('')
const turnstileRequired = ref(false)
const turnstileRef = ref()

const isReplyDisabled = computed(() => {
  if (!replyContent.value.trim()) {
    return true
  }

  if (turnstileRequired.value && !turnstileToken.value) {
    return true
  }

  return false
})

const isTurnstileRequired = () => !!turnstileRef.value?.isEnabled?.()

const onTurnstileSuccess = (token: string) => {
  turnstileToken.value = token
  turnstileRequired.value = isTurnstileRequired()
}

const onTurnstileError = () => {
  turnstileRequired.value = isTurnstileRequired()
  turnstileToken.value = ''
}

const onTurnstileExpired = () => {
  turnstileRequired.value = isTurnstileRequired()
  turnstileToken.value = ''
}

const getStatusType = (status: number) => {
  switch (status) {
    case 0: return 'info'
    case 1: return 'primary'
    case 2: return 'warning'
    case 3: return 'success'
    default: return 'info'
  }
}

const getStatusText = (status: number) => {
  switch (status) {
    case 0: return t('ticket.statusText.pending')
    case 1: return t('ticket.statusText.processing')
    case 2: return t('ticket.statusText.reply')
    case 3: return t('ticket.statusText.closed')
    default: return t('ticket.statusText.unknown')
  }
}

const getCategoryName = (category?: string) => {
  if (!category) return ''
  const map: Record<string, string> = {
    '域名申请': 'domainApply',
    'DNS解析': 'dnsResolve',
    '账号问题': 'accountIssue',
    '违规申诉': 'violationAppeal',
    '功能建议': 'featureSuggestion',
    '其他': 'other'
  }
  const key = map[category]
  return key ? t(`ticket.categories.${key}`) : category
}

const getAvatarUrl = (avatarName?: string) => {
  if (!avatarName) return ''
  return `/api/common/avatars/${avatarName}`
}

const getAvatarColor = (username?: string) => {
  if (!username) return '#409EFF'
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#626aef']
  let hash = 0
  for (let i = 0; i < username.length; i++) {
    hash = username.charCodeAt(i) + ((hash << 5) - hash)
  }
  return colors[Math.abs(hash) % colors.length]
}

const formatDateTime = (value?: string) => {
  if (!value) return '-'
  const normalized = value.replace('T', ' ')
  const match = normalized.match(/^(\d{4}-\d{2}-\d{2})\s*(\d{2}:\d{2})?/)
  if (match) return match[2] ? `${match[1]} ${match[2]}` : match[1]
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  const hours = `${date.getHours()}`.padStart(2, '0')
  const minutes = `${date.getMinutes()}`.padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

const fetchDetail = async () => {
  loading.value = true
  try {
    const res = await getTicketDetail(ticketId)
    ticketInfo.value = res
  } catch (error) {
    console.error('Failed to fetch ticket details', error)
    ElMessage.error(t('ticket.detail.fetchFail'))
  } finally {
    loading.value = false
  }
}

const handleReply = async () => {
  if (!replyContent.value.trim()) return

  turnstileRequired.value = isTurnstileRequired()

  if (turnstileRequired.value && !turnstileToken.value) {
    ElMessage.warning(t('common.completeHumanVerification'))
    return
  }
  
  replying.value = true
  try {
    await replyTicket(ticketId, replyContent.value, turnstileToken.value)
    ElMessage.success(t('ticket.detail.replySuccess'))
    replyContent.value = ''
    turnstileRef.value?.reset()
    turnstileToken.value = ''
    fetchDetail() // Refresh
  } catch (error) {
    ElMessage.error(t('ticket.detail.replyFail'))
    turnstileRef.value?.reset()
    turnstileToken.value = ''
  } finally {
    replying.value = false
  }
}

const handleClose = () => {
  ElMessageBox.confirm(t('ticket.detail.closeConfirm'), t('common.tips'), {
    type: 'warning',
    confirmButtonText: t('ticket.detail.confirmClose'),
    cancelButtonText: t('common.cancel')
  }).then(async () => {
    closing.value = true
    try {
      await closeTicket(ticketId)
      ElMessage.success(t('ticket.detail.closeSuccess'))
      fetchDetail()
    } catch (error) {
      ElMessage.error(t('ticket.detail.operateFail'))
    } finally {
      closing.value = false
    }
  })
}

onMounted(() => {
  if (ticketId) {
    fetchDetail()
  } else {
    ElMessage.error(t('ticket.detail.paramError'))
    router.back()
  }
})
</script>

<style scoped>
.ticket-detail-card {
  min-height: calc(100vh - 140px);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
}

.detail-container {
  max-width: 800px;
  margin: 0 auto;
}

.ticket-header {
  margin-bottom: 20px;
}

.ticket-title {
  font-size: 20px;
  color: #303133;
  margin: 0 0 10px 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.ticket-meta {
  font-size: 13px;
  color: #909399;
}

.ticket-content {
  padding: 20px 0;
}

.reply-item {
  margin-bottom: 20px;
  padding: 15px;
  border-radius: 10px;
}

.user-reply {
  background-color: #f0f9eb;
  border: 1px solid #e1f3d8;
}

.admin-reply {
  background-color: #ecf5ff;
  border: 1px solid #d9ecff;
}

.reply-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 13px;
  color: #606266;
}

.username {
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.reply-avatar {
  flex-shrink: 0;
}

.reply-body {
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
}

.action-buttons {
  display: flex;
  gap: 10px;
}

.ticket-content :deep(.reply-item .reply-body) {
  text-align: left;
}

.ml-10 { margin-left: 10px; }
.mr-10 { margin-right: 10px; }
.mr-20 { margin-right: 20px; }
.ml-5 { margin-left: 5px; }
.mb-10 { margin-bottom: 10px; }
.mb-20 { margin-bottom: 20px; }
</style>

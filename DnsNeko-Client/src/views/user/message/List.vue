<template>
  <el-card shadow="never" class="message-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span><el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><Message /></el-icon>{{ t('message.title') }}</span>
        </div>
        <div class="header-right">
          <el-button type="primary" link @click="handleMarkAllRead">{{ t('message.markAllRead') }}</el-button>
        </div>
      </div>
    </template>

    <div class="message-layout" :class="{ 'is-compact': isMobile }">
      <div class="message-list-pane">
        <div class="filter-container">
          <div class="custom-segmented-control">
            <div class="segmented-item" :class="{ 'is-active': filterRead === 'all' }" @click="setFilter('all')">
              {{ t('message.filter.all') }}
            </div>
            <div class="segmented-item" :class="{ 'is-active': filterRead === false }" @click="setFilter(false)">
              {{ t('message.filter.unread') }}
            </div>
            <div class="segmented-item" :class="{ 'is-active': filterRead === true }" @click="setFilter(true)">
              {{ t('message.filter.read') }}
            </div>
          </div>
        </div>

        <!-- List -->
        <div class="message-list">
          <UserMessageListSkeleton v-if="loading" />

          <template v-else-if="messageList.length > 0">
            <div
              v-for="msg in messageList"
              :key="msg.id"
              class="message-item"
              :class="{ 'is-read': msg.read, 'is-active': currentMsg?.id === msg.id }"
              @click="handleDetail(msg)"
            >
              <div class="msg-icon">
                <el-badge :is-dot="!msg.read" :offset="[5, -5]" class="item">
                  <el-icon :class="getIconClass(msg.type)"><Bell /></el-icon>
                </el-badge>
              </div>
              <div class="msg-content">
                <div class="msg-header">
                  <span class="msg-title">{{ msg.title }}</span>
                  <el-tag size="small" effect="plain" class="msg-type hidden-mobile">{{ getTypeName(msg.type) }}</el-tag>
                  <span class="msg-time">{{ formatMessageTime(msg.createTime) }}</span>
                </div>
                <div class="msg-body">
                  {{ getMessagePreview(msg.content) }}
                </div>
              </div>
            </div>
          </template>
          <el-empty v-else :description="t('message.empty')" />

          <div v-if="!loading && messageList.length > 0" class="load-more-container">
            <el-button :loading="loadingMore" :disabled="!hasMore || loadingMore" @click="handleLoadMore">
              {{ hasMore ? t('common.loadMore') : t('common.noMoreData') }}
            </el-button>
          </div>
        </div>
      </div>

      <div v-if="!isMobile" class="message-detail-pane">
        <div v-if="loading" class="message-detail-skeleton" aria-hidden="true">
          <div class="user-sk__block message-detail-sk__title" />
          <div class="message-detail-sk__meta">
            <div class="user-sk__block message-detail-sk__tag" />
            <div class="user-sk__block message-detail-sk__time" />
          </div>
          <div class="user-sk__block message-detail-sk__line" />
          <div class="user-sk__block message-detail-sk__line" />
          <div class="user-sk__block message-detail-sk__line message-detail-sk__line--short" />
        </div>
        <template v-else-if="currentMsg">
          <div class="detail-title">{{ currentMsg.title }}</div>
          <div class="detail-meta mb-20">
            <el-tag size="small" class="mr-10">{{ getTypeName(currentMsg.type) }}</el-tag>
            <span class="text-secondary">{{ currentMsg.createTime }}</span>
          </div>
          <div class="detail-content" v-html="currentMsg.content || ''">
          </div>
        </template>
        <el-empty v-else :description="t('message.selectTip') || t('message.empty')" />
      </div>
    </div>

    <!-- Detail Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="currentMsg?.title"
      width="min(92vw, 520px)"
    >
      <div class="detail-title">{{ currentMsg?.title }}</div>
      <div class="detail-meta mb-20">
        <el-tag size="small" class="mr-10">{{ getTypeName(currentMsg?.type) }}</el-tag>
        <span class="text-secondary">{{ currentMsg?.createTime }}</span>
      </div>
      <div class="detail-content" v-html="currentMsg?.content || ''">
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button type="primary" @click="dialogVisible = false">{{ t('message.close') }}</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { Bell } from '@element-plus/icons-vue'
import UserMessageListSkeleton from '@/components/user/UserMessageListSkeleton.vue'
import { getMessageList, markMessageRead, markAllMessageRead, type Message, type MessageListParams } from '@/api/message.ts'
import { ElMessage } from 'element-plus'

const { t } = useI18n()
const loading = ref(false)
const messageList = ref<Message[]>([])
const total = ref(0)
const loadingMore = ref(false)
const isMobile = ref(false)
const dialogVisible = ref(false)
const currentMsg = ref<Message | null>(null)

const filterRead = ref<string | boolean>('all')

const queryParams = reactive<MessageListParams>({
  page: 1,
  size: 10,
  read: undefined
})

const hasMore = computed(() => messageList.value.length < total.value)

const updateIsMobile = () => {
  if (typeof window === 'undefined') return
  isMobile.value = window.innerWidth <= 1180
}

const formatMessageTime = (timeStr?: string) => {
  if (!timeStr) return '-'
  const date = new Date(timeStr.replace('T', ' '))
  const now = new Date()
  
  const isToday = date.toDateString() === now.toDateString()
  const isSameYear = date.getFullYear() === now.getFullYear()
  
  const pad = (num: number) => num.toString().padStart(2, '0')
  const hour = pad(date.getHours())
  const minute = pad(date.getMinutes())
  const month = pad(date.getMonth() + 1)
  const day = pad(date.getDate())
  
  if (isToday) {
    return `${hour}:${minute}`
  }
  
  if (isSameYear) {
    return `${month}-${day} ${hour}:${minute}`
  }
  
  return `${date.getFullYear()}-${month}-${day}`
}

const getIconClass = (type: string) => {
  if (type === '公告' || type === 'announcement') return 'text-warning'
  if (type === '系统通知' || type === 'system') return 'text-primary'
  if (type === '审核结果' || type === 'audit') return 'text-success'
  return 'text-info'
}

const getTypeName = (type: string | undefined) => {
  if (!type) return ''
  // Try to map known types or return as is (if backend sends localized or key)
  // Assuming backend sends Chinese keys for now based on previous code: '公告', '系统通知', '审核结果'
  if (type === '公告' || type === 'announcement') return t('message.type.announcement')
  if (type === '系统通知' || type === 'system') return t('message.type.system')
  if (type === '审核结果' || type === 'audit') return t('message.type.audit')
  return type
}

const getMessagePreview = (content: string | undefined) => {
  if (!content) return ''
  return content
    .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, ' ')
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, ' ')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

const fetchList = async (append = false) => {
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const res = await getMessageList(queryParams)
    const nextList = Array.isArray(res.list) ? res.list : []
    messageList.value = append ? [...messageList.value, ...nextList] : nextList
    total.value = Number(res.total)
  } catch (error) {
    console.error('Failed to fetch message list', error)
    ElMessage.error(t('message.fetchFail'))
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  queryParams.read = filterRead.value === 'all' ? undefined : (filterRead.value as boolean)
  fetchList()
}

const setFilter = (val: string | boolean) => {
  if (filterRead.value === val) return
  filterRead.value = val
  handleSearch()
}

const handleLoadMore = () => {
  if (!hasMore.value || loadingMore.value) return
  queryParams.page += 1
  fetchList(true)
}

const handleDetail = async (msg: Message) => {
  currentMsg.value = msg
  dialogVisible.value = isMobile.value
  
  if (!msg.read) {
    try {
      await markMessageRead(msg.id)
      msg.read = true
      // Update unread count in store if needed
    } catch (error) {
      console.error('Failed to mark as read', error)
    }
  }
}

const handleMarkAllRead = async () => {
  try {
    await markAllMessageRead()
    ElMessage.success(t('message.success'))
    fetchList()
  } catch (error) {
    ElMessage.error(t('message.fail'))
  }
}

onMounted(() => {
  updateIsMobile()
  window.addEventListener('resize', updateIsMobile)
  fetchList()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateIsMobile)
})
</script>

<style scoped>
@import '@/components/user/user-skeleton.css';

/* .message-list-card {
  min-height: calc(100vh - 140px);
} */

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
}

.filter-container {
  position: sticky;
  top: 0;
  z-index: 2;
  padding: 14px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.48);
  background: rgba(255, 255, 255, 0.48);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}

.custom-segmented-control {
  display: flex;
  width: 100%;
  background-color: #f4f4f5;
  border-radius: 12px;
  padding: 4px;
}

.segmented-item {
  flex: 1;
  text-align: center;
  padding: 5px 15px;
  font-size: 15px;
  color: #606266;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.645, 0.045, 0.355, 1);
  user-select: none;
}

.segmented-item:hover {
  color: #303133;
}

.segmented-item.is-active {
  background-color: #4083ff;
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  font-weight: 500;
}

.message-layout {
  display: grid;
  grid-template-columns: minmax(280px, 45%) minmax(0, 1fr);
  gap: 20px;
  align-items: stretch;
  min-height: 700px;
}

.message-list-pane,
.message-detail-pane {
  min-width: 0;
}

.message-list-pane {
  border-radius: 18px;
  background:
    radial-gradient(circle at 8% 0%, rgba(53, 152, 255, 0.16), transparent 34%),
    radial-gradient(circle at 100% 18%, rgba(170, 59, 255, 0.12), transparent 32%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.68), rgba(245, 250, 255, 0.42));
  display: flex;
  flex-direction: column;
  border: 1px solid rgba(255, 255, 255, 0.58);
  overflow: hidden;
  box-shadow: 0 18px 45px rgba(53, 152, 255, 0.12);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
}

.message-list {
  padding: 12px;
  max-height: calc(100vh - 318px);
  min-height: 364px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #d8dce5 transparent;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.22), rgba(255, 255, 255, 0.04));
}

.message-list::-webkit-scrollbar {
  width: 6px;
}

.message-list::-webkit-scrollbar-track {
  background: transparent;
}

.message-list::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background-color: #d8dce5;
}

.message-list::-webkit-scrollbar-thumb:hover {
  background-color: #c0c4cc;
}

.message-item {
  display: flex;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 12px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.56);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  align-items: center;
  box-shadow: 0 8px 24px rgba(53, 152, 255, 0.08);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
}

.message-item:last-child {
  margin-bottom: 0;
}

.message-item:hover {
  background: rgba(255, 255, 255, 0.78);
  border-color: rgba(198, 226, 255, 0.9);
  box-shadow: 0 12px 30px rgba(64, 158, 255, 0.14);
  /* transform: translateY(-2px); */
}

.message-item.is-active {
  background: rgba(236, 245, 255, 0.82);
  border-color: rgba(64, 158, 255, 0.66);
  box-shadow: 0 12px 30px rgba(64, 158, 255, 0.18);
}

.message-item.is-read {
  opacity: 0.85;
  background: rgba(255, 255, 255, 0.5);
}

.msg-icon {
  margin-right: 16px;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.58);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.58);
}

.message-item.is-active .msg-icon {
  background: rgba(255, 255, 255, 0.82);
}

.msg-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.msg-header {
  display: flex;
  align-items: center;
  margin-bottom: 5px;
}

.msg-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin-right: 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: left;
}

.msg-type {
  margin-right: 10px;
}

@media (max-width: 600px) {
  .hidden-mobile {
    display: none !important;
  }
}

.msg-time {
  font-size: 12px;
  color: #909399;
  margin-left: auto;
}

.msg-body {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
  text-align: left;
  white-space: normal;
}

.load-more-container {
  padding: 14px 16px 16px;
  display: flex;
  justify-content: center;
}

.load-more-container .el-button {
  width: 100%;
}

.text-primary { color: #409EFF; }
.text-success { color: #67C23A; }
.text-warning { color: #E6A23C; }
.text-info { color: #909399; }
.text-secondary { color: #909399; }

.mb-20 { margin-bottom: 20px; }
.mr-10 { margin-right: 10px; }

.message-detail-pane {
  display: flex;
  flex-direction: column;
  min-height: 420px;
  max-height: calc(100vh - 265px);
  padding: 30px;
  /* border: 1px solid #EBEEF5; */
  border-radius: 18px;
  /* background-color: #fafafa; */
  overflow-y: auto;
  justify-content: center;
  background: linear-gradient(135deg, #eff6ff 0%, #f8fbff 100%);
  border: 1px solid #dbeafe;
}

.message-detail-skeleton {
  width: 100%;
}

.message-detail-sk__title {
  width: 58%;
  height: 28px;
  margin: 0 auto 20px;
  border-radius: 8px;
}

.message-detail-sk__meta {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
}

.message-detail-sk__tag {
  width: 72px;
  height: 24px;
  border-radius: 999px;
}

.message-detail-sk__time {
  width: 120px;
  height: 16px;
}

.message-detail-sk__line {
  width: 100%;
  height: 16px;
  margin-bottom: 12px;
  border-radius: 8px;
}

.message-detail-sk__line--short {
  width: 72%;
  margin-bottom: 0;
}

.detail-title {
  margin-bottom: 12px;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
  text-align: center;
}

.detail-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  font-size: 14px;
  margin-bottom: 24px;
}

.detail-content {
  flex: 1;
  line-height: 1.8;
  color: #507383;
  font-size: 14px;
  text-align: left;
  background-color: #ffffff;
  padding: 30px;
  border-radius: 20px;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.1);
  word-break: break-word;
  background-image:
    linear-gradient(135deg, rgba(255, 255, 255, 0.9), rgba(255, 255, 255, 0.6)),
    url(/picture/maozhua.png);
  background-position: right bottom, right bottom;
  background-repeat: no-repeat;
  background-size: cover, 160px;
}

.detail-content :deep(p) {
  margin: 0 0 12px;
}

.detail-content :deep(p:last-child) {
  margin-bottom: 0;
}

@media (max-width: 600px) {
  .card-header {
    align-items: flex-start;
    gap: 12px;
  }
  
  .detail-content {
    font-size: 12px;
  }

}

@media (max-width: 1180px) {
  .message-list-card :deep(.el-card__body) {
    padding: 0;
  }

  .message-layout {
    display: block;
  }

  .message-list-pane {
    border-radius: 10px;
    box-shadow: none;
  }

  .message-list {
    max-height: none;
    min-height: auto;
  }

  .message-item {
    padding: 12px;
    margin-bottom: 8px;
    border-radius: 10px;
    box-shadow: 0 6px 16px rgba(53, 152, 255, 0.06);
  }

  .msg-icon {
    flex: 0 0 32px;
    width: 32px;
    height: 32px;
    margin-right: 10px;
    font-size: 17px;
  }

  .msg-header {
    min-width: 0;
    gap: 6px;
  }

  .msg-title {
    flex: 1;
    max-width: none;
    margin-right: 0;
  }

  .msg-time {
    flex-shrink: 0;
    font-size: 11px;
  }

  .detail-content {
    background-size: cover, 100px !important;
  }

  .message-list-pane {
    border: 1px solid rgba(255, 255, 255, 0.5);
  }

  .message-list {
    padding: 8px;
    margin-top: 0;
  }
}

.msg-icon .item {
  padding-top: 3px;
}

.message-list-card :deep(.el-dialog) {
  border-radius: 18px;
  background: linear-gradient(135deg, #eff6ff 0%, #f8fbff 100%);
  border: 1px solid #dbeafe;
}

:deep(a) {
    color: #3b82f6;
    text-decoration: none;
  }

</style>

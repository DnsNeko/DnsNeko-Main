<template>
  <div class="transfer-list-page">
    <div class="modern-banner banner-in">
      <div class="banner-content">
        <h1 class="banner-title">
          <el-icon class="banner-icon"><Download /></el-icon>
          {{ t('domain.transfer.inTitle') }}
        </h1>
        <p class="banner-desc">{{ t('domain.transfer.InTip') }}</p>
      </div>
      <div class="banner-decoration" aria-hidden="true">
        <div class="circle-1"></div>
        <div class="circle-2"></div>
      </div>
    </div>

    <el-card shadow="never" class="transfer-card border-none">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-button link class="back-btn" @click="router.push('/user/domain/transfer')">
              <el-icon><ArrowLeft /></el-icon>
              {{ t('common.back') }}
            </el-button>
            <span class="header-title">{{ t('domain.transfer.inTitle') }}</span>
          </div>
        </div>
      </template>

      <div class="filter-container">
        <div
          v-for="item in filterOptions"
          :key="item.value ?? 'all'"
          class="filter-item"
          :class="{ active: queryParams.status === item.value }"
          @click="handleFilterChange(item.value)"
        >
          <span v-if="item.value !== undefined" class="status-dot" :class="`dot-${item.type}`"></span>
          {{ item.label }}
        </div>
      </div>

      <UserTableSkeleton v-if="loading" class="desktop-transfer-table" :rows="8" :columns="5" />
      <el-table v-else :data="list" style="width: 100%" class="desktop-transfer-table">
        <template #empty>
          <el-empty :description="t('domain.transfer.empty')" class="desktop-list-empty" />
        </template>
        <el-table-column prop="domains" :label="t('domain.transfer.domains')" min-width="260">
          <template #default="scope">
            <el-tooltip :content="scope.row.domains.join(', ')" placement="top" :show-after="150">
              <button class="domain-link-button domain-link-ellipsis" type="button" @click="showDetail(scope.row.id)">
                <strong>{{ scope.row.domains.join(', ') }}</strong>
              </button>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="counterpartUsername" :label="t('domain.transfer.fromUser')" width="160" show-overflow-tooltip />
        <el-table-column prop="statusText" :label="t('domain.transfer.statusLabel')" width="140">
          <template #default="scope">
            <el-tag :type="getStatusTagType(scope.row.status)" effect="light">{{ getStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('domain.transfer.createTime')" width="220" />
        <el-table-column :label="t('domain.columns.action')" width="120" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="showDetail(scope.row.id)">
              {{ t('domain.actions.TDetails') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="loading" class="mobile-transfer-list">
        <UserMobileCardSkeleton :count="5" />
      </div>

      <div v-else-if="list.length === 0" class="mobile-transfer-list">
        <el-empty :description="t('domain.transfer.empty')" class="mobile-list-empty" />
      </div>

      <div v-else class="mobile-transfer-list">
        <div
          v-for="item in list"
          :key="item.id"
          class="mobile-transfer-item"
          @click="showDetail(item.id)"
        >
          <div class="mobile-transfer-top">
            <div class="mobile-transfer-main">
              <div class="mobile-transfer-title-row">
                <el-tooltip :content="item.domains.join(', ')" placement="top" :show-after="150">
                  <div class="mobile-transfer-domains">
                    {{ item.domains.join(', ') }}
                  </div>
                </el-tooltip>
              </div>
              <div class="mobile-transfer-subtitle-row">
                <span class="mobile-transfer-meta">
                  {{ t('domain.transfer.fromUser') }}: {{ item.counterpartUsername || '-' }}
                </span>
              </div>
            </div>
            <div class="mobile-transfer-side">
              <el-tag :type="getStatusTagType(item.status)" effect="light" size="small">
                {{ getStatusText(item.status) }}
              </el-tag>
              <el-tag type="info" effect="plain" round size="small" class="domain-count-tag">
                {{ formatDomainCount(item) }}
              </el-tag>
            </div>
          </div>

          <div class="mobile-transfer-grid">
            <div class="mobile-info-block">
              <span class="mobile-info-label">
                {{ t('domain.transfer.createTime') }}:
                <span class="mobile-info-value">{{ item.createTime || '-' }}</span>
              </span>
            </div>
          </div>

          <div class="mobile-transfer-actions">
            <el-button type="primary" plain size="small" @click.stop="showDetail(item.id)">
              {{ t('domain.actions.TDetails') }}
            </el-button>
          </div>
        </div>

        <div v-if="isMobile && list.length > 0" class="load-more-container">
          <el-button :loading="loadingMore" :disabled="!hasMore || loadingMore" @click="handleLoadMore">
            {{ hasMore ? t('common.loadMore') : t('common.noMoreData') }}
          </el-button>
        </div>
      </div>

      <div v-if="!isMobile" class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          :total="total"
          :pager-count="5"
          @change="handlePaginationChange"
        />
      </div>

      <el-dialog
        v-model="detailVisible"
        :title="t('domain.transfer.inDetailTitle')"
        :width="isMobile ? '92%' : '680px'"
        class="transfer-detail-dialog"
        destroy-on-close
      >
        <div v-if="detail">
          <el-alert
            v-if="detail.status === 0 && detail.remainingDays !== undefined"
            :title="t('domain.transfer.timeoutTip', { days: detail.remainingDays })"
            type="warning"
            :closable="false"
            show-icon
            class="mb-20"
          />
          <el-descriptions :column="1" border class="detail-descriptions">
            <el-descriptions-item :label="t('domain.transfer.domains')">
              <div class="transfer-break-text"><strong>{{ detail.domains.join(', ') }}</strong></div>
            </el-descriptions-item>
            <el-descriptions-item v-if="detail.domainDetails?.length" :label="t('domain.transfer.domainDetails')">
              <div class="domain-detail-list">
                <div v-for="row in detailDomainRows" :key="row.id" class="domain-detail-item">
                  <div class="domain-detail-name"><strong>{{ row.domain }}</strong></div>
                  <div class="domain-detail-meta">
                    <span>{{ t('domain.transfer.remainingDays') }}: {{ row.remaining }}</span>
                    <span>{{ t('domain.transfer.dnsRecordCount') }}: {{ row.recordCount }}</span>
                  </div>
                </div>
              </div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.transfer.fromUser')">{{ detail.fromUsername }}</el-descriptions-item>
            <el-descriptions-item :label="t('domain.transfer.statusLabel')">
              <el-tag :type="getStatusTagType(detail.status)" effect="light">{{ getStatusText(detail.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.transfer.createTime')">{{ detail.createTime }}</el-descriptions-item>
            <el-descriptions-item :label="t('domain.transfer.expireAt')">{{ detail.expireAt || '-' }}</el-descriptions-item>
            <el-descriptions-item v-if="detail.handleReason" :label="t('domain.transfer.reason')">
              {{ detail.handleReason }}
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="detail.canAccept || detail.canReject" class="footer-actions">
            <el-button type="danger" @click="handleReject">{{ t('domain.transfer.reject') }}</el-button>
            <el-button type="primary" @click="handleAccept">{{ t('domain.transfer.accept') }}</el-button>
          </div>
        </div>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Download } from '@element-plus/icons-vue'
import UserTableSkeleton from '@/components/user/UserTableSkeleton.vue'
import UserMobileCardSkeleton from '@/components/user/UserMobileCardSkeleton.vue'
import { acceptTransferIn, getTransferInDetail, getTransferInList, rejectTransferIn, type DomainTransferDetail, type DomainTransferListItem } from '@/api/domain'

const router = useRouter()
const { t } = useI18n()
const loading = ref(false)
const loadingMore = ref(false)
const isMobile = ref(false)
const list = ref<DomainTransferListItem[]>([])
const total = ref(0)
const detailVisible = ref(false)
const detail = ref<DomainTransferDetail | null>(null)
const queryParams = reactive({ page: 1, size: 10, status: undefined as number | undefined })

const filterOptions = computed(() => [
  { label: t('domain.transfer.filterAll'), value: undefined as number | undefined, type: 'all' },
  { label: t('domain.transfer.status.pending'), value: 0, type: 'warning' },
  { label: t('domain.transfer.status.accepted'), value: 1, type: 'success' },
  { label: t('domain.transfer.status.rejected'), value: 2, type: 'danger' },
  { label: t('domain.transfer.status.cancelled'), value: 3, type: 'info' },
  { label: t('domain.transfer.status.timeout'), value: 4, type: 'timeout' }
])

const hasMore = computed(() => list.value.length < total.value)

const updateIsMobile = () => {
  if (typeof window === 'undefined') return
  isMobile.value = window.innerWidth <= 600
}

const getRemainingDays = (expireTime?: string) => {
  if (!expireTime) return t('domain.transfer.permanent')
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  const days = Math.ceil(diff / (1000 * 60 * 60 * 24))
  return days <= 0 ? t('domain.transfer.expired') : `${days} ${t('domain.transfer.daysUnit')}`
}

const detailDomainRows = computed(() => {
  if (!detail.value?.domainDetails?.length) return [] as Array<{ id: string, domain: string, remaining: string, recordCount: number }>
  return detail.value.domainDetails.map(item => ({
    id: item.id,
    domain: item.domain,
    remaining: getRemainingDays(item.expireTime),
    recordCount: item.recordCount || 0
  }))
})

const getStatusTagType = (status?: number) => {
  if (status === 0) return 'warning'
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  if (status === 3) return 'info'
  if (status === 4) return ''
  return 'info'
}

const getStatusText = (status?: number) => {
  if (status === 0) return t('domain.transfer.status.pending')
  if (status === 1) return t('domain.transfer.status.accepted')
  if (status === 2) return t('domain.transfer.status.rejected')
  if (status === 3) return t('domain.transfer.status.cancelled')
  if (status === 4) return t('domain.transfer.status.timeout')
  return t('domain.transfer.statusLabel')
}

const formatDomainCount = (item: DomainTransferListItem) => {
  const count = item.domainCount || item.domains?.length || 0
  const displayCount = count > 99 ? '99+' : count
  return t('domain.transfer.totalCount', { count: displayCount })
}

const fetchList = async (append = false) => {
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const res = await getTransferInList(queryParams)
    const nextList = Array.isArray(res.list) ? res.list : []
    list.value = append ? [...list.value, ...nextList] : nextList
    total.value = Number(res.total)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const handleFilterChange = (val: number | undefined) => {
  if (queryParams.status === val) return
  queryParams.status = val
  queryParams.page = 1
  fetchList()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleLoadMore = () => {
  if (!hasMore.value || loadingMore.value) return
  queryParams.page += 1
  fetchList(true)
}

const showDetail = async (id: string) => {
  detail.value = await getTransferInDetail(id)
  detailVisible.value = true
}

const handleReject = async () => {
  if (!detail.value) return
  await ElMessageBox.confirm(t('domain.transfer.rejectConfirm'), t('common.tips'), { type: 'warning' })
  await rejectTransferIn(detail.value.id)
  ElMessage.success(t('domain.transfer.rejectSuccess'))
  detailVisible.value = false
  fetchList()
}

const handleAccept = async () => {
  if (!detail.value) return
  await ElMessageBox.confirm(t('domain.transfer.acceptConfirm'), t('common.tips'), { type: 'warning' })
  await acceptTransferIn(detail.value.id)
  ElMessage.success(t('domain.transfer.acceptSuccess'))
  detailVisible.value = false
  fetchList()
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
.transfer-list-page {
  animation: fadeIn 0.35s ease-out;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

.modern-banner {
  border-radius: 16px;
  padding: 24px 28px;
  margin-bottom: 16px;
  color: #fff;
  position: relative;
  overflow: hidden;
}

.banner-in {
  background: linear-gradient(135deg, #1d6fd8 0%, #3598ff 55%, #6bb8ff 100%);
  box-shadow: 0 10px 28px rgba(53, 152, 255, 0.22);
}

.modern-banner::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: 28px 28px;
  -webkit-mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  pointer-events: none;
}

.banner-content {
  position: relative;
  z-index: 2;
  max-width: 90ch;
  text-align: left;
}

.banner-title {
  font-size: 26px;
  font-weight: 700;
  margin: 0;
  display: flex;
  align-items: center;
  color: #fff;
  letter-spacing: 0.3px;
  font-family: 'titleB', sans-serif;
  line-height: 1.25;
  text-wrap: balance;
}

.banner-icon {
  margin-right: 10px;
  font-size: 24px;
  color: #fff;
  flex-shrink: 0;
}

.banner-desc {
  margin: 10px 0 0;
  font-size: 14px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.92);
}

.banner-decoration {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.circle-1,
.circle-2 {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.circle-1 {
  width: 260px;
  height: 260px;
  top: -90px;
  right: -40px;
}

.circle-2 {
  width: 120px;
  height: 120px;
  bottom: -40px;
  right: 160px;
}

.border-none {
  border: none !important;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04) !important;
}

.transfer-card {
  /* min-height: calc(100dvh - 220px); */
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.back-btn {
  flex-shrink: 0;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.filter-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}

.filter-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 32px;
  padding: 0 14px;
  border-radius: 10px;
  border: 1px solid #dcdfe6;
  background-color: #fff;
  color: #606266;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.2s ease, border-color 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease, transform 0.15s ease;
  user-select: none;
}

.filter-item:hover {
  color: #3598ff;
  border-color: #c6e2ff;
  background-color: #ecf5ff;
}

.filter-item:active {
  transform: scale(0.98);
}

.filter-item.active {
  background-color: #3598ff;
  border-color: #3598ff;
  color: #fff;
  font-weight: 500;
  box-shadow: 0 2px 8px rgba(53, 152, 255, 0.28);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-right: 8px;
}

.filter-item.active .status-dot {
  background-color: #fff !important;
}

.dot-warning { background-color: #e6a23c; }
.dot-success { background-color: #67c23a; }
.dot-danger { background-color: #f56c6c; }
.dot-info { background-color: #909399; }
.dot-timeout { background-color: #b0b5bd; }

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.load-more-container {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

.load-more-container .el-button {
  width: 100%;
}

.footer-actions {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}

.mb-20 {
  margin-bottom: 20px;
}

.transfer-break-text {
  white-space: normal;
  word-break: break-all;
  overflow-wrap: anywhere;
  line-height: 1.5;
}

.domain-link-button {
  padding: 0;
  border: none;
  background: transparent;
  color: #3598ff;
  cursor: pointer;
  text-align: left;
  width: 100%;
  max-width: 100%;
  transition: color 0.2s ease;
}

.domain-link-ellipsis {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.domain-link-ellipsis strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.desktop-transfer-table :deep(.el-tooltip__trigger) {
  display: block;
  max-width: 100%;
  min-width: 0;
}

.domain-link-button:hover {
  color: #66b1ff;
  text-decoration: underline;
}

.domain-link-button:active {
  transform: scale(0.99);
}

.desktop-list-empty,
.mobile-list-empty {
  padding: 24px 0;
}

.mobile-transfer-list {
  display: none;
}

.mobile-transfer-item {
  border: 1px solid #e8eef8;
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
  box-shadow: 0 8px 24px rgba(17, 24, 39, 0.05);
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.15s ease;
}

.mobile-transfer-item:active {
  transform: scale(0.99);
}

.mobile-transfer-item + .mobile-transfer-item {
  margin-top: 12px;
}

.mobile-transfer-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.mobile-transfer-main {
  min-width: 0;
  flex: 1;
}

.mobile-transfer-title-row {
  display: flex;
  align-items: center;
  min-width: 0;
}

.mobile-transfer-title-row :deep(.el-tooltip__trigger) {
  display: block;
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
}

.mobile-transfer-domains {
  max-width: 100%;
  font-size: 15px;
  font-weight: 700;
  color: #303133;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-transfer-subtitle-row {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.mobile-transfer-meta {
  font-size: 12px;
  color: #909399;
  text-align: left;
  word-break: break-all;
}

.mobile-transfer-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  flex-shrink: 0;
}

.domain-count-tag {
  margin-left: 0;
  border: none;
  background-color: #f4f4f5;
  flex-shrink: 0;
}

.mobile-transfer-grid {
  margin-top: 12px;
}

.mobile-info-block {
  padding: 12px;
  border-radius: 12px;
  background: #f5f8fc;
}

.mobile-info-label {
  font-size: 12px;
  color: #909399;
}

.mobile-info-value {
  font-size: 13px;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.mobile-transfer-actions {
  margin-top: 12px;
}

.mobile-transfer-actions .el-button {
  width: 100%;
  margin-left: 0;
}

.domain-detail-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.domain-detail-item {
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--el-fill-color-light);
}

.domain-detail-name {
  text-align: left;
  word-break: break-all;
}

.domain-detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.detail-descriptions :deep(.el-descriptions__label) {
  width: 90px;
}

@media (max-width: 600px) {
  .modern-banner {
    padding: 18px 16px;
    border-radius: 14px;
    margin-bottom: 12px;
  }

  .banner-title {
    font-size: 20px;
  }

  .banner-desc {
    font-size: 13px;
  }

  .card-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-left {
    flex-wrap: wrap;
  }

  .header-title {
    white-space: normal;
  }

  .filter-container {
    flex-wrap: nowrap;
    overflow-x: auto;
    padding-bottom: 4px;
    -ms-overflow-style: none;
    scrollbar-width: none;
  }

  .filter-container::-webkit-scrollbar {
    display: none;
  }

  .filter-item {
    flex-shrink: 0;
  }

  .desktop-transfer-table {
    display: none;
  }

  .mobile-transfer-list {
    display: block;
  }

  .footer-actions {
    flex-direction: column-reverse;
  }

  .footer-actions .el-button {
    width: 100%;
    margin-left: 0;
  }

  .detail-descriptions :deep(.el-descriptions__label) {
    width: 55px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .transfer-list-page {
    animation: none;
  }

  .filter-item,
  .mobile-transfer-item,
  .domain-link-button {
    transition: none;
  }
}
</style>

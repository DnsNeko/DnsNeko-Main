<template>
  <el-card shadow="never" class="ticket-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span><el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><ticket /></el-icon>{{ t('ticket.title') }}</span>
        </div>
        <div class="header-right">
          <el-button type="primary" @click="handleCreate">
            <el-icon class="mr-1"><Plus /></el-icon>{{ t('ticket.create') }}
          </el-button>
        </div>
      </div>
    </template>

    <!-- Filter -->
    <div class="filter-container">
      <div 
        v-for="item in filterOptions" 
        :key="item.value ?? 'all'"
        class="filter-item"
        :class="{ active: queryParams.status === item.value }"
        @click="handleFilterChange(item.value)"
      >
        <span v-if="item.value !== null" class="status-dot" :class="`dot-${item.type}`"></span>
        {{ item.label }}
      </div>
    </div>

    <!-- Table -->
    <UserTableSkeleton v-if="loading" class="desktop-ticket-table" :rows="8" :columns="8" />
    <el-table v-else :data="ticketList" style="width: 100%" class="desktop-ticket-table">
      <template #empty>
        <el-empty :description="t('ticket.empty')" class="desktop-list-empty" />
      </template>
      <el-table-column prop="id" :label="'#'+t('ticket.columns.id')" width="230">
        <template #default="scope">
          <el-link type="warning" underline="never" @click="handleDetail(scope.row)"># {{ scope.row.id }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="title" :label="t('ticket.columns.title')" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" underline="never" @click="handleDetail(scope.row)">{{ scope.row.title }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="category" :label="t('ticket.columns.category')" width="120" show-overflow-tooltip>
        <template #default="scope">
          {{ getCategoryName(scope.row.category) }}
        </template>
      </el-table-column>
      <el-table-column prop="priority" :label="t('ticket.columns.priority')" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.priority === 1 ? 'danger' : 'primary'" size="small">
            {{ scope.row.priority === 1 ? t('ticket.priority.urgent') : t('ticket.priority.normal') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="t('ticket.columns.status')" width="120">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" :label="t('ticket.columns.createTime')" width="205" />
      <el-table-column prop="lastReplyTime" :label="t('ticket.columns.lastReply')" width="205" />
      <el-table-column :label="t('ticket.columns.action')" width="100" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleDetail(scope.row)">{{ t('ticket.actions.view') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="loading" class="mobile-ticket-list">
      <UserMobileCardSkeleton :count="5" />
    </div>

    <div v-else-if="ticketList.length === 0" class="mobile-ticket-list">
      <el-empty :description="t('ticket.empty')" class="mobile-list-empty" />
    </div>

    <div v-else class="mobile-ticket-list">
      <div v-for="item in ticketList" :key="item.id" class="mobile-ticket-item" @click="handleDetail(item)">
        <div class="mobile-ticket-top">
          <div class="mobile-ticket-main">
            <div class="mobile-ticket-id">#{{ item.id }}</div>
            <div class="mobile-ticket-title-row">
              <div class="mobile-ticket-title">{{ item.title }}</div>
            </div>
          </div>
          <div class="mobile-ticket-tags">
            <div class="mobile-ticket-tag-row">
              <el-tag :type="item.priority === 1 ? 'danger' : 'primary'" size="small">
                {{ item.priority === 1 ? t('ticket.priority.urgent') : t('ticket.priority.normal') }}
              </el-tag>
              <el-tag :type="getStatusType(item.status)" size="small">{{ getStatusText(item.status) }}</el-tag>
            </div>
            <div class="mobile-ticket-category-row">
              <el-tag effect="plain" size="small">{{ getCategoryName(item.category) }}</el-tag>
            </div>
          </div>
        </div>

        <div class="mobile-ticket-grid">
          <div class="mobile-ticket-field">
            <span class="mobile-ticket-label">{{ t('ticket.columns.createTime') }}：<span class="mobile-ticket-value">{{ formatDateTime(item.createTime) }}</span></span>
            <span class="mobile-ticket-label">{{ t('ticket.columns.lastReply') }}：<span class="mobile-ticket-value">{{ formatDateTime(item.lastReplyTime) }}</span></span>
          </div>
        </div>

        <div class="mobile-ticket-actions">
          <el-button type="primary" plain size="small" @click.stop="handleDetail(item)">
            {{ t('ticket.actions.view') }}
          </el-button>
        </div>
      </div>

      <div v-if="isMobile && ticketList.length > 0" class="load-more-container">
        <el-button :loading="loadingMore" :disabled="!hasMore || loadingMore" @click="handleLoadMore">
          {{ hasMore ? t('common.loadMore') : t('common.noMoreData') }}
        </el-button>
      </div>
    </div>

    <!-- Pagination -->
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
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Plus } from '@element-plus/icons-vue'
import UserTableSkeleton from '@/components/user/UserTableSkeleton.vue'
import UserMobileCardSkeleton from '@/components/user/UserMobileCardSkeleton.vue'
import { getTicketList, type Ticket, type TicketListParams } from '@/api/ticket'

const router = useRouter()
const { t } = useI18n()
const loading = ref(false)
const ticketList = ref<Ticket[]>([])
const total = ref(0)
const loadingMore = ref(false)
const isMobile = ref(false)

const queryParams = reactive<TicketListParams>({
  page: 1,
  size: 10,
  status: null as any
})

const filterOptions = computed(() => [
  { label: t('ticket.filter.all'), value: null, type: 'all' },
  { label: t('ticket.filter.pending'), value: 0, type: 'info' },
  { label: t('ticket.filter.processing'), value: 1, type: 'primary' },
  { label: t('ticket.filter.reply'), value: 2, type: 'warning' },
  { label: t('ticket.filter.closed'), value: 3, type: 'success' }
])

const handleFilterChange = (val: any) => {
  if (queryParams.status === val) return
  queryParams.status = val
  handleSearch()
}

const hasMore = computed(() => ticketList.value.length < total.value)

const updateIsMobile = () => {
  if (typeof window === 'undefined') return
  isMobile.value = window.innerWidth <= 600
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

const getCategoryName = (category: string) => {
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


const fetchList = async (append = false) => {
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const res = await getTicketList(queryParams)
    const nextList = Array.isArray(res.list) ? res.list : []
    ticketList.value = append ? [...ticketList.value, ...nextList] : nextList
    total.value = Number(res.total)
  } catch (error) {
    console.error('Failed to fetch ticket list', error)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const handleSearch = () => {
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

const handleCreate = () => {
  router.push('/user/ticket/create')
}

const handleDetail = (row: Ticket) => {
  router.push(`/user/ticket/detail/${row.id}`)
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
/* .ticket-list-card {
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
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
}

.filter-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 32px;
  padding: 0 16px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
  background-color: #fff;
  color: #606266;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}

.filter-item:hover {
  color: #409eff;
  border-color: #c6e2ff;
  background-color: #ecf5ff;
}

.filter-item.active {
  background-color: #409eff;
  border-color: #409eff;
  color: #fff;
  font-weight: 500;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-right: 8px;
  transition: all 0.2s;
}

.filter-item.active .status-dot {
  background-color: #fff !important;
}

.dot-info { background-color: #909399; }
.dot-primary { background-color: #409eff; }
.dot-warning { background-color: #e6a23c; }
.dot-success { background-color: #67c23a; }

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

.mr-1 {
  margin-right: 4px;
}

.desktop-list-empty,
.mobile-list-empty {
  padding: 24px 0;
}

.mobile-ticket-list {
  display: none;
}

.mobile-ticket-item {
  border: 1px solid #ebeef5;
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
  box-shadow: 0 8px 24px rgba(17, 24, 39, 0.06);
  cursor: pointer;
}

.mobile-ticket-item + .mobile-ticket-item {
  margin-top: 14px;
}

.mobile-ticket-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.mobile-ticket-main {
  min-width: 0;
  flex: 1;
}

.mobile-ticket-title-row {
  display: flex;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
}

.mobile-ticket-id {
  font-size: 12px;
  color: #909399;
  margin-bottom: 6px;
  text-align: left;
}

.mobile-ticket-title {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
  line-height: 1.5;
  /* word-break: break-word; */
  text-align: left;
  flex: 1;
}

.mobile-ticket-tags {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  flex-shrink: 0;
}

.mobile-ticket-tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.mobile-ticket-category-row {
  display: flex;
  justify-content: flex-end;
}

.mobile-ticket-top :deep(.el-tag) {
  flex-shrink: 0;
}

.mobile-ticket-tag-row :deep(.el-tag),
.mobile-ticket-category-row :deep(.el-tag) {
  align-self: flex-start;
}

.mobile-ticket-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.mobile-ticket-field {
  padding: 12px;
  border-radius: 12px;
  background: #f7f9fc;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.mobile-ticket-label {
  font-size: 12px;
  color: #909399;
}

.mobile-ticket-value {
  font-size: 14px;
  color: #303133;
  word-break: break-all;
}

.mobile-ticket-actions {
  margin-top: 14px;
}

.mobile-ticket-actions .el-button {
  width: 100%;
  margin-left: 0;
}

@media (max-width: 600px) {
  .card-header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-right .el-button {
    width: 100%;
    margin-left: 0;
  }

  .filter-container {
    width: 100%;
    flex-wrap: nowrap;
    overflow-x: auto;
    padding-bottom: 4px; /* Space for scrollbar if any or just visual padding */
    -ms-overflow-style: none;
    scrollbar-width: none;
  }

  .filter-container::-webkit-scrollbar {
    display: none;
  }

  .filter-item {
    flex-shrink: 0;
  }

  .desktop-ticket-table {
    display: none;
  }

  .mobile-ticket-list {
    display: block;
  }

  .mobile-ticket-grid {
    grid-template-columns: 1fr;
  }

  .pagination-container {
    justify-content: center;
  }

  .pagination-container :deep(.el-pagination) {
    justify-content: center;
    flex-wrap: wrap;
    gap: 8px;
  }
}
</style>

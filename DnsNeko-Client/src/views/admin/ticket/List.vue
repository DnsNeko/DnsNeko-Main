<template>
  <el-card shadow="never" class="ticket-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>工单管理</span>
        </div>
        <div class="header-right">
          <el-button @click="fetchList">
            <el-icon class="mr-1"><Refresh /></el-icon>刷新
          </el-button>
        </div>
      </div>
    </template>

    <!-- Filter -->
    <div class="filter-container">
      <el-form :inline="true" :model="queryParams" class="demo-form-inline">
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="标题/用户名/邮箱" clearable @keyup.enter="handleSearch" style="width: 220px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 150px">
            <el-option label="待处理" :value="0" />
            <el-option label="处理中" :value="1" />
            <el-option label="待用户回复" :value="2" />
            <el-option label="已关闭" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="queryParams.priority" placeholder="全部优先级" clearable style="width: 150px">
            <el-option label="普通" :value="0" />
            <el-option label="紧急" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <el-table v-loading="loading" :data="ticketList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" />
      <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" underline="never" @click="handleDetail(scope.row)">
            {{ scope.row.title }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="提交用户" width="130">
        <template #default="scope">
          <el-link type="primary" underline="never" @click="handleToUser(scope.row.username)">
            {{ scope.row.username }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="category" label="分类" width="120" />
      <el-table-column prop="priority" label="优先级" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.priority === 1 ? 'danger' : 'primary'" size="small">
            {{ scope.row.priority === 1 ? '紧急' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="120">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="205">
        <template #default="scope">
          {{ formatDateTime(scope.row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column prop="lastReplyTime" label="最后回复" width="205">
        <template #default="scope">
          {{ formatDateTime(scope.row.lastReplyTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleDetail(scope.row)">处理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- Pagination -->
    <div class="pagination-container">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        :total="total"
        @change="handlePaginationChange"
      />
    </div>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailDialogVisible" title="工单详情" width="800px" custom-class="ticket-dialog">
      <div v-if="currentTicketDetail" class="detail-wrapper" v-loading="detailLoading">
        <div class="detail-header">
          <h3>{{ currentTicketDetail.title }}</h3>
          <div class="detail-meta">
            <el-tag size="small" class="mr-10">{{ currentTicketDetail.category }}</el-tag>
            <span class="mr-20">用户: {{ currentTicketDetail.username }}</span>
            <span>时间: {{ formatDateTime(getTicketTime(currentTicketDetail)) }}</span>
          </div>
        </div>
        
        <el-divider />
        
        <div class="conversation-area">
          <div class="reply-item user-reply">
            <div class="reply-header">
              <span class="username">
                <el-avatar
                  v-if="currentTicketDetail.avatar"
                  :size="28"
                  :src="getAvatarUrl(currentTicketDetail.avatar)"
                  class="reply-avatar"
                />
                <el-avatar
                  v-else
                  :size="28"
                  :style="{ backgroundColor: getAvatarColor(currentTicketDetail.username) }"
                  class="reply-avatar"
                >
                  {{ currentTicketDetail.username?.charAt(0).toUpperCase() }}
                </el-avatar>
                {{ currentTicketDetail.username }}
              </span>
              <span class="time">{{ formatDateTime(getTicketTime(currentTicketDetail)) }}</span>
            </div>
            <div class="reply-body">
              {{ currentTicketDetail.content }}
            </div>
          </div>

          <div v-for="reply in currentTicketDetail.replies" :key="reply.id" class="reply-item" :class="reply.userType === 1 ? 'admin-reply' : 'user-reply'">
            <div class="reply-header">
              <span class="username">
                <template v-if="reply.userType !== 1">
                  <el-avatar
                    v-if="reply.avatar"
                    :size="28"
                    :src="getAvatarUrl(reply.avatar)"
                    class="reply-avatar"
                  />
                  <el-avatar
                    v-else
                    :size="28"
                    :style="{ backgroundColor: getAvatarColor(reply.username) }"
                    class="reply-avatar"
                  >
                    {{ reply.username?.charAt(0).toUpperCase() }}
                  </el-avatar>
                </template>
                {{ reply.userType === 1 ? '管理员' : reply.username || '用户' }}
                <el-tag v-if="reply.userType === 1" size="small" type="primary" class="ml-5">我</el-tag>
              </span>
              <span class="time">{{ formatDateTime(getReplyTime(reply)) }}</span>
            </div>
            <div class="reply-body">
              {{ reply.content }}
            </div>
          </div>
        </div>

        <el-divider />

        <div v-if="currentTicketDetail.status !== 3" class="reply-action">
          <el-input
            v-model="replyContent"
            type="textarea"
            :rows="4"
            placeholder="请输入回复内容..."
            class="mb-10"
          />
          <div class="action-buttons">
            <el-button type="primary" @click="handleReply" :loading="replying" :disabled="!replyContent.trim()">
              回复
            </el-button>
            <el-button type="danger" plain @click="handleClose" :loading="closing">
              关闭工单
            </el-button>
          </div>
        </div>
        <div v-else class="closed-tip">
          <el-alert title="该工单已关闭" type="info" center show-icon :closable="false" />
        </div>
      </div>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminTicketList, getAdminTicketDetail, replyTicket, closeTicket, type AdminTicket, type TicketDetail, type TicketListParams, type TicketReplyItem } from '@/api/admin-ticket.ts'

const router = useRouter()
const loading = ref(false)
const ticketList = ref<AdminTicket[]>([])
const total = ref(0)

const queryParams = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined,
  priority: undefined
} as TicketListParams & { keyword: string })

// Detail Dialog
const detailDialogVisible = ref(false)
const detailLoading = ref(false)
const currentTicketDetail = ref<TicketDetail | null>(null)
const replyContent = ref('')
const replying = ref(false)
const closing = ref(false)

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
  return value || '-'
}

const getReplyTime = (reply: TicketReplyItem) => {
  return reply.createTime || reply.createdAt || reply.updateTime || reply.updatedAt || ''
}

const getTicketTime = (ticket?: TicketDetail | null) => {
  return ticket?.createTime || ticket?.createdAt || ticket?.updateTime || ticket?.updatedAt || ''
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
    case 0: return '待处理'
    case 1: return '处理中'
    case 2: return '待用户回复'
    case 3: return '已关闭'
    default: return '未知'
  }
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getAdminTicketList(queryParams)
    ticketList.value = res.list
    total.value = Number(res.total)
  } catch (error) {
    console.error('获取工单列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const resetQuery = () => {
  queryParams.keyword = ''
  queryParams.status = undefined
  queryParams.priority = undefined
  handleSearch()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleToUser = (username: string) => {
  router.push({
    path: '/admin/user',
    query: { keyword: username }
  })
}

const handleDetail = async (row: AdminTicket) => {
  detailDialogVisible.value = true
  detailLoading.value = true
  replyContent.value = ''
  try {
    const res = await getAdminTicketDetail(row.id)
    currentTicketDetail.value = res
  } catch (error) {
    ElMessage.error('获取详情失败')
  } finally {
    detailLoading.value = false
  }
}

const handleReply = async () => {
  if (!replyContent.value.trim()) return
  if (!currentTicketDetail.value) return

  replying.value = true
  try {
    await replyTicket(currentTicketDetail.value.id, { content: replyContent.value })
    ElMessage.success('回复成功')
    replyContent.value = ''
    // Refresh detail
    const res = await getAdminTicketDetail(currentTicketDetail.value.id)
    currentTicketDetail.value = res
    fetchList() // Refresh list status
  } catch (error) {
    ElMessage.error('回复失败')
  } finally {
    replying.value = false
  }
}

const handleClose = () => {
  if (!currentTicketDetail.value) return

  const ticketId = currentTicketDetail.value.id

  ElMessageBox.confirm('确定要关闭该工单吗？', '提示', {
    type: 'warning',
    confirmButtonText: '确定关闭',
    cancelButtonText: '取消'
  }).then(async () => {
    closing.value = true
    try {
      await closeTicket(ticketId)
      ElMessage.success('工单已关闭')
      detailDialogVisible.value = false
      fetchList()
    } catch (error) {
      ElMessage.error('操作失败')
    } finally {
      closing.value = false
    }
  })
}

onMounted(() => {
  fetchList()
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
  margin-bottom: 20px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.mr-1 {
  margin-right: 4px;
}

.mr-10 {
  margin-right: 10px;
}

.mr-20 {
  margin-right: 20px;
}

.ml-5 {
  margin-left: 5px;
}

.mb-10 {
  margin-bottom: 10px;
}

/* Detail Styles */
.detail-header h3 {
  margin: 0 0 10px 0;
  font-size: 18px;
  color: #303133;
}

.detail-meta {
  font-size: 13px;
  color: #909399;
}

.conversation-area {
  max-height: 600px;
  overflow-y: auto;
  padding: 10px;
  background-color: #f9fafc;
  border-radius: 4px;
  margin-bottom: 20px;
}

.reply-item {
  margin-bottom: 15px;
  padding: 15px;
  border-radius: 8px;
  background-color: #fff;
  border: 1px solid #ebeef5;
}

.user-reply {
  border-left: 4px solid #409EFF;
}

.admin-reply {
  border-left: 4px solid #67C23A;
  background-color: #f0f9eb;
}

.reply-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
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
  text-align: left;
}

.action-buttons {
  display: flex;
  gap: 10px;
}
</style>

<template>
  <el-card shadow="never" class="audit-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>域名审核</span>
        </div>
        <div class="header-right">
          <el-button @click="fetchList">
            <el-icon class="mr-1"><Refresh /></el-icon>刷新
          </el-button>
        </div>
      </div>
    </template>

    <!-- Search & Filter -->
    <div class="filter-container">
      <el-form :inline="true" :model="queryParams" class="demo-form-inline">
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="域名/用户名" clearable @keyup.enter="handleSearch" style="width: 250px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <el-table v-loading="loading" :data="auditList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" />
      <el-table-column prop="username" label="申请人" width="120">
        <template #default="scope">
          <el-link type="primary" @click="handleToUser(scope.row.username)">{{ scope.row.username }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="domain" label="申请域名" min-width="180">
        <template #default="scope">
          <span
            class="font-bold"
            :class="isAdvancedDomain(scope.row.registerTier) ? 'domain-name-advanced' : 'text-primary'"
          >{{ scope.row.domain }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="adminNote" label="用户备注" min-width="160">
        <template #default="scope">
          <el-tooltip
            v-if="scope.row.adminNote"
            :content="scope.row.adminNote"
            placement="top"
            :show-after="300"
          >
            <span class="admin-note-text">{{ scope.row.adminNote }}</span>
          </el-tooltip>
          <span v-else class="text-muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="applyReason" label="申请理由" min-width="200">
        <template #default="scope">
          <div class="reason-cell" @click="handleShowReason(scope.row)">
            <span class="reason-text">{{ scope.row.applyReason }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="registerTime" label="申请时间" width="220" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="success" size="small" @click="handlePass(scope.row)">通过</el-button>
          <el-button link type="danger" size="small" @click="handleReject(scope.row)">拒绝</el-button>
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

    <!-- Reason Detail Dialog -->
    <el-dialog v-model="reasonDialogVisible" title="申请详情" width="500px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="申请人">{{ currentAudit?.username }}</el-descriptions-item>
        <el-descriptions-item label="申请域名">
          <span
            class="font-bold"
            :class="isAdvancedDomain(currentAudit?.registerTier) ? 'domain-name-advanced' : 'text-primary'"
          >{{ currentAudit?.domain }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ currentAudit?.registerTime }}</el-descriptions-item>
        <el-descriptions-item v-if="currentAudit?.adminNote" label="用户备注">
          <div class="admin-note-box">{{ currentAudit.adminNote }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="申请理由">
          <div class="reason-content">{{ currentAudit?.applyReason }}</div>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="reasonDialogVisible = false">关闭</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- Pass Dialog -->
    <el-dialog v-model="passDialogVisible" title="通过申请" width="400px">
      <el-form :model="passForm" label-position="top">
        <el-form-item label="审核意见">
          <el-input 
            v-model="passForm.rejectReason" 
            type="textarea" 
            :rows="3" 
            placeholder="请输入审核意见，将通知用户" 
          />
        </el-form-item>
        <el-form-item label="管理员备注">
          <el-input v-model="passForm.adminNote" placeholder="仅管理员可见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="passDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitPass" :loading="submitting">确认通过</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- Reject Dialog -->
    <el-dialog v-model="rejectDialogVisible" title="拒绝申请" width="400px">
      <el-form :model="rejectForm" label-position="top">
        <el-form-item label="拒绝原因" required>
          <el-input 
            v-model="rejectForm.rejectReason" 
            type="textarea" 
            :rows="3" 
            placeholder="请输入拒绝原因，将通知用户" 
          />
        </el-form-item>
        <el-form-item label="管理员备注">
          <el-input v-model="rejectForm.adminNote" placeholder="仅管理员可见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="rejectDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitReject" :loading="submitting">确认拒绝</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getPendingAudits, auditDomain, type DomainAudit, type AuditListParams } from '@/api/admin-domain'
import { isAdvancedDomain } from '@/utils/domain-tier'

const router = useRouter()

const loading = ref(false)
const auditList = ref<DomainAudit[]>([])
const total = ref(0)
const submitting = ref(false)

// Reason Dialog
const reasonDialogVisible = ref(false)

// Pass Dialog
const passDialogVisible = ref(false)
const passForm = reactive({
  rejectReason: '',
  adminNote: ''
})

// Reject Dialog
const rejectDialogVisible = ref(false)
const currentAudit = ref<DomainAudit | null>(null)
const rejectForm = reactive({
  rejectReason: '',
  adminNote: ''
})

const queryParams = reactive<AuditListParams>({
  page: 1,
  size: 10,
  keyword: ''
})

const handleToUser = (username: string) => {
  router.push({
    path: '/admin/user',
    query: { keyword: username }
  })
}

const handleShowReason = (row: DomainAudit) => {
  currentAudit.value = row
  reasonDialogVisible.value = true
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const resetQuery = () => {
  queryParams.keyword = ''
  handleSearch()
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getPendingAudits(queryParams)
    auditList.value = res.list
    total.value = Number(res.total)
  } catch (error) {
    console.error('获取审核列表失败', error)
  } finally {
    loading.value = false
  }
}

const handlePaginationChange = () => {
  fetchList()
}

const handlePass = (row: DomainAudit) => {
  currentAudit.value = row
  passForm.rejectReason = ''
  passForm.adminNote = ''
  passDialogVisible.value = true
}

const submitPass = async () => {
  if (!currentAudit.value) return

  submitting.value = true
  try {
    await auditDomain(currentAudit.value.id, {
      status: 1,
      rejectReason: passForm.rejectReason,
      adminNote: passForm.adminNote
    })
    ElMessage.success('审核通过')
    passDialogVisible.value = false
    fetchList()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const handleReject = (row: DomainAudit) => {
  currentAudit.value = row
  rejectForm.rejectReason = ''
  rejectForm.adminNote = ''
  rejectDialogVisible.value = true
}

const submitReject = async () => {
  if (!rejectForm.rejectReason) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  
  if (!currentAudit.value) return

  submitting.value = true
  try {
    await auditDomain(currentAudit.value.id, {
      status: 2,
      rejectReason: rejectForm.rejectReason,
      adminNote: rejectForm.adminNote
    })
    ElMessage.success('已拒绝申请')
    rejectDialogVisible.value = false
    fetchList()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
/* .audit-list-card {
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

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.text-primary {
  color: #409EFF;
}

.font-bold {
  font-weight: bold;
}

.mr-1 {
  margin-right: 4px;
}

.filter-container {
  margin-bottom: 20px;
}

.reason-cell {
  cursor: pointer;
  max-width: 100%;
  overflow: hidden;
}

.reason-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: normal;
  word-break: break-word;
}

.reason-cell:hover .reason-text {
  color: #409EFF;
}

.reason-content {
  background-color: #f5f7fa;
  padding: 12px;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  max-height: 400px;
  overflow-y: auto;
}

.domain-name-advanced {
  color: #f59e0b;
}

.text-muted {
  color: #c0c4cc;
}

.admin-note-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: normal;
  word-break: break-word;
  color: #606266;
  cursor: default;
}

.admin-note-box {
  padding: 12px;
  background-color: #f4f4f5;
  border-left: 4px solid #909399;
  color: #606266;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}
</style>

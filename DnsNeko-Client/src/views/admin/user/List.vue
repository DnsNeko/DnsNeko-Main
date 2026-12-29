<template>
  <el-card shadow="never" class="user-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>用户管理</span>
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
          <el-input v-model="queryParams.keyword" placeholder="UID/用户名/邮箱" clearable @keyup.enter="handleSearch" style="width: 200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 120px">
            <el-option label="正常" :value="0" />
            <el-option label="冻结" :value="1" />
            <el-option label="封禁" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="功能限制">
          <el-select v-model="queryParams.restrictions" placeholder="选择限制" multiple collapse-tags collapse-tags-tooltip clearable style="width: 220px">
            <el-option label="禁止注册域名" value="restrictRegisterDomain" />
            <el-option label="禁止转移域名" value="restrictTransferDomain" />
            <el-option label="禁止提交工单" value="restrictSubmitTicket" />
            <el-option label="禁止操作DNS" value="restrictDnsOperation" />
            <el-option label="禁止修改资料" value="restrictModifyProfile" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <el-table v-loading="loading" :data="userList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" />
      <el-table-column prop="uid" label="UID" width="150" />
      <el-table-column prop="username" label="用户名" width="150" show-overflow-tooltip />
      <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="domainCount" label="域名总数" width="90" align="center">
        <template #default="scope">
          <el-link type="primary" underline="never" @click="handleJumpToDomains(scope.row.username)">
            {{ scope.row.domainCount || 0 }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="dnsRecordCount" label="DNS记录" width="90" align="center">
        <template #default="scope">
          <span>{{ scope.row.dnsRecordCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="registerTime" label="注册时间" width="205" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleDetail(scope.row)">详情</el-button>
          <el-button link type="warning" size="small" @click="handleStatus(scope.row)">状态管理</el-button>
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

    <!-- Status Dialog -->
    <el-dialog v-model="statusDialogVisible" title="用户状态与功能管理" width="550px">
      <el-form :model="statusForm" label-width="120px">
        <el-divider content-position="left">账号状态</el-divider>
        <el-form-item label="当前状态" required>
          <el-radio-group v-model="statusForm.status">
            <el-radio :value="0">正常</el-radio>
            <el-radio :value="1">冻结</el-radio>
            <el-radio :value="2">封禁</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="封禁原因" v-if="statusForm.status !== 0">
          <el-input 
            v-model="statusForm.banReason" 
            type="textarea" 
            :rows="2" 
            placeholder="请输入冻结/封禁原因，用户可见" 
          />
        </el-form-item>

        <el-divider content-position="left">账号配额</el-divider>
        <el-form-item label="域名数量上限" required>
          <el-input-number v-model="statusForm.domainLimit" :min="0" :max="999999" :step="1" controls-position="right" />
        </el-form-item>

        <el-divider content-position="left">功能限制</el-divider>
        <el-form-item label="禁止注册域名">
          <el-switch v-model="statusForm.restrictRegisterDomain" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="禁止转移域名">
          <el-switch v-model="statusForm.restrictTransferDomain" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="禁止提交工单">
          <el-switch v-model="statusForm.restrictSubmitTicket" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="禁止操作DNS">
          <el-switch v-model="statusForm.restrictDnsOperation" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="禁止修改资料">
          <el-switch v-model="statusForm.restrictModifyProfile" :active-value="1" :inactive-value="0" />
        </el-form-item>

        <el-divider content-position="left">内部备注</el-divider>
        <el-form-item label="管理员备注">
          <el-input 
            v-model="statusForm.adminNote" 
            type="textarea" 
            :rows="2" 
            placeholder="仅管理员可见" 
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="statusDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitStatus" :loading="submitting">保存更改</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailDialogVisible" title="用户详情" width="800px">
      <div v-if="userDetail" class="user-detail">
        <div class="detail-header">
          <el-avatar :size="64" :src="userDetail.avatar ? '/api/common/avatars/' + userDetail.avatar : ''" />
          <div class="header-info">
            <h3>{{ userDetail.username }} <small>({{ userDetail.uid }})</small></h3>
            <p>{{ userDetail.email }}</p>
          </div>
          <div class="header-status">
            <el-tag :type="getStatusType(userDetail.status)">{{ getStatusText(userDetail.status) }}</el-tag>
          </div>
        </div>

        <el-descriptions :column="2" border class="mt-4">
          <el-descriptions-item label="ID">{{ userDetail.id }}</el-descriptions-item>
          <el-descriptions-item label="UID">{{ userDetail.uid }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ userDetail.phone || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="真实姓名">{{ userDetail.realName || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="TOTP 状态">
            <el-tag :type="userDetail.twoFactorEnabled ? 'success' : 'warning'">
              {{ userDetail.twoFactorEnabled ? '已开启' : '未开启' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="国家/地区">{{ userDetail.country || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="职业">{{ userDetail.occupation || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="资料 Github">{{ userDetail.githubUsername || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="社交链接" :span="2">{{ userDetail.socialUrl || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="个人简介" :span="2">{{ userDetail.otherInfo || '无' }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">GitHub 账号绑定</el-divider>
        <template v-if="userDetail.githubBinding?.bound">
          <div class="github-binding-header">
            <el-avatar :size="48" :src="userDetail.githubBinding.githubAvatarUrl || ''" />
            <div class="github-binding-meta">
              <div class="github-binding-login">
                <a
                  v-if="userDetail.githubBinding.githubProfileUrl"
                  :href="userDetail.githubBinding.githubProfileUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                >@{{ userDetail.githubBinding.githubLogin }}</a>
                <span v-else>@{{ userDetail.githubBinding.githubLogin }}</span>
                <el-tag
                  :type="userDetail.githubBinding.valid ? 'success' : 'warning'"
                  size="small"
                  class="ml-2"
                >
                  {{ userDetail.githubBinding.valid ? '符合年限要求' : '不符合年限要求' }}
                </el-tag>
              </div>
              <div class="github-binding-name">{{ userDetail.githubBinding.githubName || '未设置显示名' }}</div>
            </div>
          </div>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="GitHub ID">{{ userDetail.githubBinding.githubId || '-' }}</el-descriptions-item>
            <el-descriptions-item label="账号类型">{{ userDetail.githubBinding.githubType || '-' }}</el-descriptions-item>
            <el-descriptions-item label="GitHub 邮箱">{{ userDetail.githubBinding.githubEmail || '未公开' }}</el-descriptions-item>
            <el-descriptions-item label="公开仓库">{{ userDetail.githubBinding.githubPublicRepos ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="Followers">{{ userDetail.githubBinding.githubFollowers ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="Following">{{ userDetail.githubBinding.githubFollowing ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="公司/组织">{{ userDetail.githubBinding.githubCompany || '未设置' }}</el-descriptions-item>
            <el-descriptions-item label="地区">{{ userDetail.githubBinding.githubLocation || '未设置' }}</el-descriptions-item>
            <el-descriptions-item label="博客">
              <a
                v-if="userDetail.githubBinding.githubBlog"
                :href="normalizeUrl(userDetail.githubBinding.githubBlog)"
                target="_blank"
                rel="noopener noreferrer"
              >{{ userDetail.githubBinding.githubBlog }}</a>
              <span v-else>未设置</span>
            </el-descriptions-item>
            <el-descriptions-item label="GitHub 注册时间">{{ userDetail.githubBinding.githubCreatedAt || '-' }}</el-descriptions-item>
            <el-descriptions-item label="绑定时间">{{ userDetail.githubBinding.boundAt || '-' }}</el-descriptions-item>
            <el-descriptions-item label="简介" :span="2">{{ userDetail.githubBinding.githubBio || '无' }}</el-descriptions-item>
          </el-descriptions>
        </template>
        <div v-else class="github-unbound-box">
          未绑定 GitHub 账号
        </div>

        <el-divider content-position="left">系统信息</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="注册时间">{{ userDetail.registerTime }}</el-descriptions-item>
          <el-descriptions-item label="已注册天数">{{ userDetail.registeredDays }} 天</el-descriptions-item>
          <el-descriptions-item label="注册 IP">{{ userDetail.registerIp || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="上次登录时间">{{ userDetail.lastLoginTime || '从未登录' }}</el-descriptions-item>
          <el-descriptions-item label="上次登录 IP">{{ userDetail.lastLoginIp || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="上次登录地区">{{ userDetail.lastLoginLocation || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱修改时间">{{ userDetail.lastEmailChangeTime || '从未修改' }}</el-descriptions-item>
          <el-descriptions-item label="下次可修改">{{ userDetail.nextEmailChangeTime || '随时' }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">数据统计</el-divider>
        <div class="stats-container">
          <div class="stats-item">
            <div class="stats-value">{{ userDetail.domainCount || 0 }} / {{ userDetail.domainLimit ?? 0 }}</div>
            <div class="stats-label">域名总数 / 上限</div>
          </div>
          <div class="stats-item">
            <div class="stats-value">{{ userDetail.dnsRecordCount || 0 }}</div>
            <div class="stats-label">DNS记录</div>
          </div>
          <div class="stats-item">
            <div class="stats-value">{{ userDetail.ticketCount || 0 }}</div>
            <div class="stats-label">工单总数</div>
          </div>
          <div class="stats-item">
            <div class="stats-value">{{ userDetail.openTicketCount || 0 }}</div>
            <div class="stats-label">开启工单</div>
          </div>
        </div>

        <el-divider v-if="userDetail.banReason" content-position="left">当前/上次封禁原因</el-divider>
        <div v-if="userDetail.banReason" class="ban-reason-box">
          {{ userDetail.banReason }}
        </div>

        <el-divider v-if="userDetail.adminNote" content-position="left">管理员备注</el-divider>
        <div v-if="userDetail.adminNote" class="admin-note-box">
          {{ userDetail.adminNote }}
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getUserList, updateUserStatus, getUserDetail as getUserDetailApi, getUserRestriction, type AdminUser, type UserListParams } from '@/api/admin-user'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const userList = ref<AdminUser[]>([])
const total = ref(0)
const submitting = ref(false)

const queryParams = reactive<UserListParams>({
  page: 1,
  size: 10,
  keyword: (route.query.keyword as string) || '',
  status: undefined,
  restrictions: []
} as any)

// Status Dialog
const statusDialogVisible = ref(false)
const currentUser = ref<AdminUser | null>(null)
const statusForm = reactive({
  status: 0,
  banReason: '',
  domainLimit: 0,
  restrictRegisterDomain: 0,
  restrictTransferDomain: 0,
  restrictSubmitTicket: 0,
  restrictDnsOperation: 0,
  restrictModifyProfile: 0,
  adminNote: ''
})

// Detail Dialog
const detailDialogVisible = ref(false)
const userDetail = ref<AdminUser | null>(null)

const getStatusType = (status: number) => {
  switch (status) {
    case 0: return 'success'
    case 1: return 'warning'
    case 2: return 'danger'
    default: return 'info'
  }
}

const getStatusText = (status: number) => {
  switch (status) {
    case 0: return '正常'
    case 1: return '冻结'
    case 2: return '封禁'
    default: return '未知'
  }
}

const normalizeUrl = (url: string) => {
  if (!url) return ''
  return /^https?:\/\//i.test(url) ? url : `https://${url}`
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getUserList(queryParams)
    userList.value = res.list
    total.value = Number(res.total)
  } catch (error) {
    console.error('获取用户列表失败', error)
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
  queryParams.restrictions = []
  handleSearch()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleJumpToDomains = (username: string) => {
  router.push({
    path: '/admin/domain/list',
    query: { keyword: username }
  })
}

const handleStatus = async (row: AdminUser) => {
  currentUser.value = row
  loading.value = true
  try {
    const restriction = await getUserRestriction(row.id)
    statusForm.status = row.status
    statusForm.banReason = row.banReason || ''
    statusForm.domainLimit = Number(row.domainLimit ?? 0)
    if (restriction) {
      statusForm.restrictRegisterDomain = restriction.restrictRegisterDomain
      statusForm.restrictTransferDomain = restriction.restrictTransferDomain
      statusForm.restrictSubmitTicket = restriction.restrictSubmitTicket
      statusForm.restrictDnsOperation = restriction.restrictModifyDns || restriction.restrictAddDeleteDns ? 1 : 0
      statusForm.restrictModifyProfile = restriction.restrictModifyProfile
      statusForm.adminNote = restriction.adminNote || ''
    } else {
      statusForm.restrictRegisterDomain = 0
      statusForm.restrictTransferDomain = 0
      statusForm.restrictSubmitTicket = 0
      statusForm.restrictDnsOperation = 0
      statusForm.restrictModifyProfile = 0
      statusForm.adminNote = ''
    }
    statusDialogVisible.value = true
  } catch (error) {
    ElMessage.error('获取配置信息失败')
  } finally {
    loading.value = false
  }
}

const submitStatus = async () => {
  if (!currentUser.value) return
  if (statusForm.status !== 0 && !statusForm.banReason.trim()) {
    ElMessage.warning('冻结或封禁账号时必须填写原因')
    return
  }
  if (statusForm.domainLimit < 0) {
    ElMessage.warning('域名数量上限必须大于或等于0')
    return
  }
  submitting.value = true
  try {
    await updateUserStatus(currentUser.value.id, {
      status: statusForm.status,
      banReason: statusForm.status === 0 ? '' : statusForm.banReason.trim(),
      domainLimit: statusForm.domainLimit,
      restrictRegisterDomain: statusForm.restrictRegisterDomain,
      restrictTransferDomain: statusForm.restrictTransferDomain,
      restrictSubmitTicket: statusForm.restrictSubmitTicket,
      restrictDnsOperation: statusForm.restrictDnsOperation,
      restrictModifyProfile: statusForm.restrictModifyProfile,
      adminNote: statusForm.adminNote
    } as any)
    ElMessage.success('配置更新成功')
    statusDialogVisible.value = false
    fetchList()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const handleDetail = async (row: AdminUser) => {
  loading.value = true
  try {
    const res = await getUserDetailApi(row.id)
    userDetail.value = res
    detailDialogVisible.value = true
  } catch (error) {
    ElMessage.error('获取用户详情失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
/* .user-list-card {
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

.ml-2 {
  margin-left: 8px;
}

.user-detail {
  padding: 0 10px;
}

.github-binding-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
  padding: 12px 16px;
  background-color: #f8f9fb;
  border-radius: 8px;
  text-align: left;
}

.github-binding-login {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.github-binding-login a {
  color: #409eff;
  text-decoration: none;
}

.github-binding-login a:hover {
  text-decoration: underline;
}

.github-binding-name {
  margin-top: 4px;
  font-size: 13px;
  color: #909399;
}

.github-unbound-box {
  padding: 12px 16px;
  background-color: #f4f4f5;
  border-radius: 4px;
  color: #909399;
  margin-bottom: 8px;
}

.detail-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
  background-color: #f8f9fb;
  padding: 20px;
  border-radius: 8px;
}

.header-info {
  margin-left: 20px;
  flex: 1;
}

.header-info h3 {
  margin: 0 0 8px 0;
  font-size: 20px;
  color: #303133;
}

.header-info h3 small {
  color: #909399;
  font-weight: normal;
  font-size: 14px;
}

.header-info p {
  margin: 0;
  color: #606266;
}

.mt-4 {
  margin-top: 16px;
}

.stats-container {
  display: flex;
  justify-content: space-around;
  padding: 20px 0;
  background-color: #f8f9fb;
  border-radius: 8px;
}

.stats-item {
  text-align: center;
}

.stats-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 4px;
}

.stats-label {
  font-size: 13px;
  color: #909399;
}

.ban-reason-box, .admin-note-box {
  padding: 12px;
  background-color: #fef0f0;
  border-left: 4px solid #f56c6c;
  color: #f56c6c;
  margin-top: 8px;
  border-radius: 4px;
}

.admin-note-box {
  background-color: #f4f4f5;
  border-left-color: #909399;
  color: #606266;
}
</style>

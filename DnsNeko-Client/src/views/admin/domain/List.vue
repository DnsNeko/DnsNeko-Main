<template>
  <el-card shadow="never" class="subdomain-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>子域名管理</span>
        </div>
        <div class="header-right">
          <el-button type="primary" @click="handleOpenAddDomain">
            <el-icon class="mr-1"><Plus /></el-icon>添加域名
          </el-button>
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
          <el-input v-model="queryParams.keyword" placeholder="域名/用户名" clearable @keyup.enter="handleSearch" style="width: 200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 150px">
            <el-option label="正常" :value="1" />
            <el-option label="禁止操作" :value="2" />
            <el-option label="冻结" :value="3" />
            <el-option label="封禁" :value="4" />
            <el-option label="已到期" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="剩余天数">
          <div style="display: flex; align-items: center; gap: 8px;">
            <el-input-number v-model="queryParams.remainingDaysMin" :min="0" :max="9999" placeholder="最少" controls-position="right" style="width: 120px" />
            <span>-</span>
            <el-input-number v-model="queryParams.remainingDaysMax" :min="0" :max="9999" placeholder="最多" controls-position="right" style="width: 120px" />
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <el-table v-loading="loading" :data="subdomainList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="215" />
      <el-table-column prop="fullDomain" label="完整域名" min-width="190" show-overflow-tooltip>
        <template #default="scope">
          <el-link
            type="primary"
            underline="never"
            :class="{ 'domain-name-advanced': isAdvancedDomain(scope.row.registerTier) }"
            @click="handleDnsManage(scope.row)"
            style="font-weight:700;font-size:16px;"
          >{{ scope.row.fullDomain }}</el-link>
          <el-tag type="info" effect="plain" round size="small" style="margin-left: 8px; border: none; background-color: #f4f4f5;">
            {{ (scope.row.recordCount || 0) > 99 ? '99+' : (scope.row.recordCount || 0) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="所属用户" width="120" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" @click="handleToUser(scope.row.username)">{{ scope.row.username }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="rootDomain" label="根域名" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row)">{{ getStatusText(scope.row) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="notice" label="提示信息" min-width="120" show-overflow-tooltip />
      <el-table-column label="剩余天数" width="100" align="center">
        <template #default="scope">
          <el-tooltip :content="getRemainingTip(scope.row)" placement="top">
            <el-tag :type="getRemainingType(scope.row)" effect="plain">
              {{ getRemainingDays(scope.row.expireTime) }}
            </el-tag>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="registerTime" label="注册时间" width="205" />
      <el-table-column prop="expireTime" label="到期时间" width="205">
        <template #default="scope">
          {{ scope.row.expireTime || '永久' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleDnsManage(scope.row)" :disabled="scope.row.status === 0">DNS管理</el-button>
          <el-tooltip
            v-if="scope.row.status === 0"
            content="审核中域名无法在此操作，请前往审核页面"
            placement="top"
          >
            <el-button link type="primary" size="small" disabled>域名管理</el-button>
          </el-tooltip>
          <el-button v-else link type="primary" size="small" @click="handleEdit(scope.row)">域名管理</el-button>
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
        :total="total"
        @change="handlePaginationChange"
      />
    </div>

    <!-- Processing Dialog -->
    <el-dialog
      v-model="processingVisible"
      title="正在处理"
      width="400px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
      center
    >
      <div class="processing-content">
        <el-icon class="is-loading" size="40" color="#409EFF"><Loading /></el-icon>
        <p class="mt-20">正在与DNS服务商同步数据，请耐心等待...</p>
        <p class="sub-text">操作可能需要几秒到几分钟，请勿关闭页面</p>
      </div>
    </el-dialog>

    <!-- Add Domain Dialog -->
    <el-dialog 
      v-model="addDomainVisible" 
      title="手动添加域名" 
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form ref="addDomainFormRef" :model="addDomainForm" :rules="addDomainRules" label-position="top">
        <el-form-item label="所属用户 (UID)" prop="uid">
          <el-input v-model="addDomainForm.uid" placeholder="请输入所属用户的UID (例如 EY7QBQDPQU)" />
        </el-form-item>
        <el-form-item label="根域名" prop="rootDomainId">
          <el-select v-model="addDomainForm.rootDomainId" placeholder="请选择根域名" style="width: 100%;">
            <el-option 
              v-for="item in rootDomainOptions" 
              :key="item.id" 
              :label="'.' + item.domain" 
              :value="item.id" 
            />
          </el-select>
        </el-form-item>
        <el-form-item label="域名前缀" prop="prefix">
          <el-input v-model="addDomainForm.prefix" placeholder="请输入域名前缀">
            <template #append>
              <el-button @click="handleAddDomainCheck" :loading="checkingDomain">检查</el-button>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="注册时长 (年)" prop="durationYears">
          <el-input-number v-model="addDomainForm.durationYears" :min="1" :max="10" controls-position="right" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="addDomainVisible = false">取消</el-button>
          <el-button type="primary" @click="submitAddDomain" :loading="addingDomain">
            {{ addingDomain ? '添加中...' : '添加' }}
          </el-button>
        </span>
      </template>
    </el-dialog>

    <!-- Status Dialog -->
    <el-dialog 
      v-model="dialogVisible" 
      title="域名管理" 
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="statusForm" :rules="rules" label-position="top">
        <el-descriptions :column="1" border class="domain-basic-descriptions">
          <el-descriptions-item label="当前域名">
            <strong>{{ currentDomain?.fullDomain || '-' }}</strong>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">
            {{ currentDomain?.registerTime || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="到期时间">
            {{ currentDomain?.expireTime || '永久' }}
          </el-descriptions-item>
          <el-descriptions-item label="剩余天数">
            <el-tag :type="currentDomain ? getRemainingType(currentDomain) : 'info'" effect="plain">
              {{ currentDomain ? getRemainingDays(currentDomain.expireTime) : '-' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <el-form-item label="申请理由" v-if="currentDomain?.applyReason">
          <el-input :value="currentDomain?.applyReason" type="textarea" :rows="2" readonly />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="statusForm.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="2">禁止操作</el-radio>
            <el-radio :value="3">冻结</el-radio>
            <el-radio :value="4">封禁</el-radio>
          </el-radio-group>
          
          <div class="status-tip warning" v-if="statusForm.status === 2">
            <el-icon><Warning /></el-icon>
            禁止用户在前台添加、修改、删除DNS记录，现有解析保持生效。同时禁止转移域名。
          </div>
          <div class="status-tip danger" v-if="statusForm.status === 3 || statusForm.status === 4">
            <el-icon><Warning /></el-icon>
            将暂停DNS解析！禁止前台操作DNS记录！禁止转移域名！该域名及其下所有子域名将无法访问！
          </div>
        </el-form-item>
        <el-form-item label="提示信息" prop="notice">
          <el-input 
            v-model="statusForm.notice" 
            type="textarea" 
            :rows="3" 
            :placeholder="statusForm.status !== 1 ? '请输入原因（必填），将展示给用户' : '可选，展示给用户的提示信息'" 
          />
        </el-form-item>
        <el-form-item label="续期时间（年）" prop="renewYears" v-if="currentDomain?.expireTime">
          <el-input-number v-model="renewYears" :min="1" :max="10" controls-position="right" style="width: 160px" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button type="warning" plain @click="handleOpenTransfer" :disabled="!currentDomain">
            <el-icon class="mr-1"><Switch /></el-icon>转移
          </el-button>
          <div class="dialog-footer-actions">
            <el-button @click="dialogVisible = false">取消</el-button>
            <el-button type="warning" @click="submitRenew" :loading="renewing" v-if="currentDomain?.expireTime">
              {{ renewing ? '续期中...' : '续期' }}
            </el-button>
            <el-button type="primary" @click="submitStatus" :loading="submitting">
              {{ submitting ? '处理中...' : '确定' }}
            </el-button>
          </div>
        </span>
      </template>
    </el-dialog>

    <!-- Transfer Dialog -->
    <el-dialog
      v-model="transferVisible"
      title="域名转移"
      width="520px"
      :close-on-click-modal="false"
    >
      <el-form ref="transferFormRef" :model="transferForm" :rules="transferRules" label-position="top">
        <el-descriptions :column="1" border class="domain-basic-descriptions">
          <el-descriptions-item label="当前域名">
            <strong>{{ currentDomain?.fullDomain || '-' }}</strong>
          </el-descriptions-item>
          <el-descriptions-item label="转出账号">
            {{ currentDomain?.username || '-' }}
          </el-descriptions-item>
        </el-descriptions>
        <el-form-item label="转入账号 (UID)" prop="targetUid">
          <el-input v-model="transferForm.targetUid" placeholder="请输入目标用户的 UID (例如 EY7QBQDPQU)" />
        </el-form-item>
        <el-form-item label="通知用户">
          <el-switch v-model="transferForm.notifyUsers" :active-value="true" :inactive-value="false" />
          <span class="notify-users-tip">关闭后将不发送站内消息、邮件及推送提醒</span>
        </el-form-item>
        <div class="status-tip warning">
          <el-icon><Warning /></el-icon>
          后台转移将立即生效，域名所有权会直接变更至目标账号，且不可撤销。
        </div>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="transferVisible = false">取消</el-button>
          <el-button type="primary" @click="submitTransfer" :loading="transferring">
            {{ transferring ? '处理中...' : '确认转移' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Refresh, Warning, Loading, Plus, Switch } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSubdomainList, updateSubdomainStatus, renewSubdomain, adminAddDomain, checkDomainRegistered, previewSubdomainTransfer, executeSubdomainTransfer, type AdminAddDomainData, type AdminSubdomain, type AdminSubdomainTransferPreview, type SubdomainListParams } from '@/api/admin-domain'
import { getRootDomains } from '@/api/admin-dns'
import { isAdvancedDomain } from '@/utils/domain-tier'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const subdomainList = ref<AdminSubdomain[]>([])
const total = ref(0)
const submitting = ref(false)
const renewing = ref(false)
const processingVisible = ref(false)
const formRef = ref()

const queryParams = reactive<SubdomainListParams>({
  page: 1,
  size: 10,
  keyword: (route.query.keyword as string) || '',
  status: undefined,
  remainingDaysMin: undefined,
  remainingDaysMax: undefined
})

// Add Domain Dialog
const addDomainVisible = ref(false)
const addingDomain = ref(false)
const checkingDomain = ref(false)
const addDomainFormRef = ref()
const rootDomainOptions = ref<any[]>([])

const addDomainForm = reactive<AdminAddDomainData>({
  rootDomainId: '' as any,
  prefix: '',
  uid: '',
  durationYears: 1
})

const addDomainRules = reactive({
  uid: [{ required: true, message: '请输入所属用户的UID', trigger: 'blur' }],
  rootDomainId: [{ required: true, message: '请选择根域名', trigger: 'change' }],
  prefix: [{ required: true, message: '请输入域名前缀', trigger: 'blur' }],
  durationYears: [{ required: true, message: '请设置注册时长', trigger: 'blur' }]
})

const fetchRootDomainOptions = async () => {
  try {
    const res = await getRootDomains({ page: 1, size: 999 })
    rootDomainOptions.value = res.records
  } catch (error) {
    console.error('获取根域名列表失败', error)
  }
}

const handleOpenAddDomain = () => {
  addDomainForm.rootDomainId = '' as any
  addDomainForm.prefix = ''
  addDomainForm.uid = ''
  addDomainForm.durationYears = 1
  if (rootDomainOptions.value.length === 0) {
    fetchRootDomainOptions()
  }
  addDomainVisible.value = true
}

const handleAddDomainCheck = async () => {
  if (!addDomainForm.rootDomainId) {
    ElMessage.warning('请先选择根域名')
    return
  }
  if (!addDomainForm.prefix) {
    ElMessage.warning('请输入域名前缀')
    return
  }
  checkingDomain.value = true
  try {
    const isRegistered = await checkDomainRegistered(addDomainForm.rootDomainId, addDomainForm.prefix)
    if (isRegistered) {
      ElMessage.warning('该域名已被注册')
    } else {
      ElMessage.success('该域名可用')
    }
  } catch (error) {
    // 错误在 request 拦截器中已经提示
  } finally {
    checkingDomain.value = false
  }
}

const submitAddDomain = async () => {
  if (!addDomainFormRef.value) return
  await addDomainFormRef.value.validate(async (valid: boolean) => {
    if (valid) {
      addingDomain.value = true
      try {
        // 先检查是否被注册
        const isRegistered = await checkDomainRegistered(addDomainForm.rootDomainId, addDomainForm.prefix)
        if (isRegistered) {
          ElMessage.warning('该域名已被注册')
          addingDomain.value = false
          return
        }
        
        const rootDomain = rootDomainOptions.value.find(item => item.id === addDomainForm.rootDomainId)
        const fullDomainName = `${addDomainForm.prefix}.${rootDomain?.domain || ''}`
        
        try {
          await ElMessageBox.confirm(
            `确定要为 UID: ${addDomainForm.uid} 手动添加域名 <b>${fullDomainName}</b> 吗？`,
            '确认添加',
            {
              confirmButtonText: '确定',
              cancelButtonText: '取消',
              type: 'warning',
              dangerouslyUseHTMLString: true
            }
          )
        } catch {
          addingDomain.value = false
          return
        }
        
        await adminAddDomain({
          ...addDomainForm
        })
        ElMessage.success('添加域名成功')
        addDomainVisible.value = false
        fetchList()
      } catch (error) {
        // 请求错误会被拦截器提示
      } finally {
        addingDomain.value = false
      }
    }
  })
}

// Transfer Dialog
const transferVisible = ref(false)
const transferring = ref(false)
const transferFormRef = ref()
const transferForm = reactive({
  targetUid: '',
  notifyUsers: true
})
const transferRules = reactive({
  targetUid: [{ required: true, message: '请输入目标用户 UID', trigger: 'blur' }]
})

const handleOpenTransfer = () => {
  if (!currentDomain.value) return
  transferForm.targetUid = ''
  transferForm.notifyUsers = true
  transferVisible.value = true
}

const buildTransferConfirmHtml = (preview: AdminSubdomainTransferPreview, notifyUsers: boolean) => {
  const expireText = preview.expireTime || '永久'
  const recordCount = preview.recordCount ?? 0
  const notifyText = notifyUsers ? '是（将发送站内消息、邮件及推送）' : '否（静默转移，不发送任何通知）'
  return `
    <div style="line-height: 1.8; text-align: left;">
      <p><strong>域名：</strong>${preview.fullDomain}</p>
      <p><strong>注册时间：</strong>${preview.registerTime || '-'}</p>
      <p><strong>到期时间：</strong>${expireText}</p>
      <p><strong>DNS 记录数：</strong>${recordCount}</p>
      <p><strong>转出账号：</strong>${preview.fromUsername} (${preview.fromUid})</p>
      <p><strong>转入账号：</strong>${preview.toUsername} (${preview.toUid})</p>
      <p><strong>通知用户：</strong>${notifyText}</p>
      <p style="margin-top: 12px; color: #e6a23c;">确认后将立即完成转移，此操作不可撤销。</p>
    </div>
  `
}

const submitTransfer = async () => {
  if (!currentDomain.value || !transferFormRef.value) return
  await transferFormRef.value.validate(async (valid: boolean) => {
    if (!valid) return

    transferring.value = true
    try {
      const preview = await previewSubdomainTransfer({
        subdomainId: currentDomain.value!.id,
        targetUid: transferForm.targetUid.trim()
      })

      try {
        await ElMessageBox.confirm(
          buildTransferConfirmHtml(preview, transferForm.notifyUsers),
          '确认转移域名',
          {
            confirmButtonText: '确认转移',
            cancelButtonText: '取消',
            type: 'warning',
            dangerouslyUseHTMLString: true
          }
        )
      } catch {
        return
      }

      await executeSubdomainTransfer({
        subdomainId: currentDomain.value!.id,
        targetUid: transferForm.targetUid.trim(),
        notifyUsers: transferForm.notifyUsers
      })
      ElMessage.success('域名转移成功')
      transferVisible.value = false
      dialogVisible.value = false
      fetchList()
    } catch (error) {
      // 请求错误会被拦截器提示
    } finally {
      transferring.value = false
    }
  })
}

// Status Dialog
const dialogVisible = ref(false)
const currentDomain = ref<AdminSubdomain | null>(null)
const renewYears = ref(1)
const statusForm = reactive({
  status: 1,
  notice: ''
})

const rules = reactive({
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  notice: [{ 
    validator: (_rule: any, value: string, callback: any) => {
      if (statusForm.status !== 1 && (!value || value.trim() === '')) {
        callback(new Error('非正常状态下，提示信息必填'))
      } else {
        callback()
      }
    }, 
    trigger: ['blur', 'change'] 
  }]
})

const getStatusType = (row: any) => {
  // Priority: 审核中 > 子域名冻结/封禁 > 根域名停用 > 子域名禁止操作 > 根域名禁止操作
  if (row.status === 0) return 'warning' // 审核中 (Highest Priority)
  if (row.expired && row.status === 1) return 'danger'
  if (row.status === 3 || row.status === 4) return 'danger' // 子域名冻结/封禁
  if (row.rootStatus === 1) return 'danger' // 根域名停用
  if (row.status === 2) return 'warning' // 子域名禁止操作
  if (row.allowOperation === 0) return 'warning' // 根域名禁止操作
  
  switch (row.status) {
    case 1: return 'success'
    default: return 'info'
  }
}

const getStatusText = (row: any) => {
  // Priority: 审核中 > 子域名冻结/封禁 > 根域名停用 > 子域名禁止操作 > 根域名禁止操作
  if (row.status === 0) return '审核中' // 审核中 (Highest Priority)
  if (row.expired && row.status === 1) return '已到期'
  if (row.status === 3) return '冻结' // 子域名冻结
  if (row.status === 4) return '封禁' // 子域名封禁
  if (row.rootStatus === 1) return '停止' // 根域名停用
  if (row.status === 2) return '禁止操作' // 子域名禁止操作
  if (row.allowOperation === 0) return '禁止操作' // 根域名禁止操作
  
  switch (row.status) {
    case 1: return '正常'
    default: return '未知'
  }
}

const getRemainingDays = (expireTime?: string) => {
  if (!expireTime) return '永久'
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  const days = Math.ceil(diff / (1000 * 60 * 60 * 24))
  return days <= 0 ? '已到期' : days
}

const getRemainingDaysValue = (expireTime?: string) => {
  if (!expireTime) return null
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

const getRemainingType = (row: AdminSubdomain) => {
  if (!row.expireTime) return 'info'
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return 'info'
  
  if (days > 50) return 'success'
  if (days > 15) return 'warning'
  return 'danger'
}

const getRemainingTip = (row: AdminSubdomain) => {
  if (!row.expireTime) return ''
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return ''

  if (days > 50) return '时间充足'
  if (days <= 0) return row.expiredNotice || '域名已到期'
  if (days <= 15) return '即将过期，请提示用户续期'
  
  return `剩余 ${days} 天`
}

const handleToUser = (username: string) => {
  router.push({
    path: '/admin/user',
    query: { keyword: username }
  })
}

const handleDnsManage = (row: AdminSubdomain) => {
  router.push(`/admin/domain/manage/${row.id}`)
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getSubdomainList(queryParams)
    subdomainList.value = res.list
    total.value = Number(res.total)
  } catch (error) {
    console.error('获取子域名列表失败', error)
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
  queryParams.remainingDaysMin = undefined
  queryParams.remainingDaysMax = undefined
  handleSearch()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleEdit = (row: AdminSubdomain) => {
  currentDomain.value = row
  statusForm.status = row.status
  statusForm.notice = row.notice || ''
  renewYears.value = 1
  dialogVisible.value = true
}

const submitRenew = async () => {
  if (!currentDomain.value) return

  processingVisible.value = true
  dialogVisible.value = false
  renewing.value = true

  try {
    await renewSubdomain(currentDomain.value.id, { years: renewYears.value })
    ElMessage.success('续期成功，正在恢复 DNS 解析')
    await fetchList()
  } catch (error) {
    ElMessage.error('续期失败')
    dialogVisible.value = true
  } finally {
    renewing.value = false
    processingVisible.value = false
  }
}

const submitStatus = async () => {
  if (!currentDomain.value) return
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      // Show processing dialog if status involves DNS sync (Freeze/Ban/Restore)
      // Freeze(3), Ban(4) or Restore from (3/4) to Normal(1)
      const isSyncOperation = 
        (statusForm.status === 3 || statusForm.status === 4) ||
        ((currentDomain.value!.status === 3 || currentDomain.value!.status === 4)
          && statusForm.status === 1
          && !currentDomain.value!.expired)

      if (isSyncOperation) {
        processingVisible.value = true
        dialogVisible.value = false // Close input dialog
      } else {
        submitting.value = true
      }

      try {
        await updateSubdomainStatus(currentDomain.value!.id, statusForm)
        ElMessage.success('状态更新成功')
        if (!isSyncOperation) {
           dialogVisible.value = false
        }
        fetchList()
      } catch (error) {
        ElMessage.error('操作失败')
        // Re-open dialog if failed during sync? 
        // Or just let user try again.
        if (isSyncOperation) {
           dialogVisible.value = true // Show form again
        }
      } finally {
        submitting.value = false
        processingVisible.value = false
      }
    }
  })
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
/* .subdomain-list-card {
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

.text-primary {
  color: #409EFF;
}

.font-bold {
  font-weight: bold;
}

.mr-1 {
  margin-right: 4px;
}

.status-tip {
  margin-top: 10px;
  padding: 8px 12px;
  border-radius: 4px;
  font-size: 13px;
  line-height: 1.5;
  display: flex;
  align-items: flex-start;
}

.status-tip .el-icon {
  margin-right: 5px;
  margin-top: 2px;
  font-size: 14px;
}

.status-tip.warning {
  background-color: #fdf6ec;
  color: #e6a23c;
}

.status-tip.danger {
  background-color: #fef0f0;
  color: #f56c6c;
}

.processing-content {
  text-align: center;
  padding: 20px 0;
}

.mt-20 {
  margin-top: 20px;
}

.sub-text {
  font-size: 13px;
  color: #909399;
  margin-top: 10px;
}

.domain-basic-descriptions {
  margin-bottom: 18px;
}

.domain-basic-descriptions :deep(.el-descriptions__cell) {
  vertical-align: top;
}

.domain-basic-descriptions :deep(.el-descriptions__content) {
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.domain-name-advanced,
.domain-name-advanced :deep(.el-link__inner) {
  color: #f59e0b !important;
}

.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.dialog-footer-actions {
  display: flex;
  gap: 8px;
}

.notify-users-tip {
  margin-left: 12px;
  font-size: 13px;
  color: #909399;
}
</style>

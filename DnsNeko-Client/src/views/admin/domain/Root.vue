<script setup lang="ts">
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { Plus, Delete, Refresh, Search, Lock, Unlock, Edit, Loading, Switch } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  getRootDomains, 
  saveRootDomain, 
  deleteRootDomain, 
  getAllDnsAccounts,
  getProviderDomains,
  previewRootDomainTransfer,
  executeRootDomainTransfer,
  finalizeRootDomainTransfer,
  type RootDomain,
  type DnsProviderAccount,
  type ProviderDomainOption,
  type AdminRootDomainTransferInfo
} from '@/api/admin-dns'

const loading = ref(false)
const tableData = ref<RootDomain[]>([])
const accounts = ref<DnsProviderAccount[]>([])
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
  keyword: ''
})

const dialogVisible = ref(false)
const processingVisible = ref(false)
const transferDialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const formRef = ref()
const submitting = ref(false)
const originalStatus = ref<number | undefined>(undefined)
const transferLoading = ref(false)
const transferExecuting = ref(false)
const transferActionLoading = ref(false)
const transferRootDomain = ref<RootDomain | null>(null)
const transferInfo = ref<AdminRootDomainTransferInfo | null>(null)
const transferForm = reactive({
  targetAccountId: ''
})

const formData = reactive<Partial<RootDomain>>({
  domain: '',
  accountId: undefined,
  type: 1, // Default keep 1 internal, but hidden from UI
  status: 0,
  allowRegister: 1,
  allowOperation: 1,
  allowTransfer: 1,
  allowSelfServiceVerification: 1,
  isHidden: 0,
  introduction: '',
  remark: '',
  notice: '', // This maps to 'notice' in DB (frontend announcement)
  nsServers: '',
  registerDuration: 1,
  renewDays: 30,
  registerTier: 0
})

const domainLoading = ref(false)
const availableDomains = ref<ProviderDomainOption[]>([])

const normalizeProviderDomains = (res: any): ProviderDomainOption[] => {
  if (res?.domains?.domain) {
    return res.domains.domain.map((item: any) => ({
      domainName: item.domainName,
      domainId: item.domainId
    }))
  }
  if (Array.isArray(res?.domains)) {
    return res.domains.map((item: any) => ({
      domainName: item.domainName || item.name,
      domainId: item.domainId,
      grade: item.grade,
      gradeTitle: item.gradeTitle,
      defaultTtl: item.defaultTtl
    }))
  }
  return []
}

// Validation rules
const rules = reactive({
  accountId: [{ required: true, message: '请选择DNS账号', trigger: 'change' }],
  domain: [{ required: true, message: '请选择或输入域名', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  notice: [{ 
    validator: (_rule: any, value: string, callback: any) => {
      // Required if status is Stop(1) or allowOperation is Forbidden(0)
      if (formData.status === 1 || formData.allowOperation === 0) {
        if (!value || value.trim() === '') {
          callback(new Error('停用或禁止操作时，公告内容必填！'))
        } else {
          callback()
        }
      } else {
        callback()
      }
    }, 
    trigger: ['blur', 'change'] 
  }]
})

// Fetch Accounts map for display
const accountMap = computed(() => {
  const map: Record<string, string> = {}
  accounts.value.forEach(acc => {
    if (acc.id) {
      map[acc.id] = acc.name
    }
  })
  return map
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getRootDomains({
      page: pagination.current,
      size: pagination.size,
      keyword: pagination.keyword
    })
    tableData.value = res.records
    pagination.total = Number(res.total)
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const fetchAccounts = async () => {
  try {
    const res = await getAllDnsAccounts()
    accounts.value = res
  } catch (error) {
    console.error(error)
  }
}

// Watch account selection to fetch domains
watch(() => formData.accountId, async (newVal) => {
  if (dialogType.value === 'add' && newVal) {
    domainLoading.value = true
    availableDomains.value = []
    formData.domain = '' // Reset domain
    try {
      const res = await getProviderDomains(newVal, { page: 1, size: 100 })
      availableDomains.value = normalizeProviderDomains(res)
    } catch (error) {
      console.error(error)
      ElMessage.error('获取账号下域名失败')
    } finally {
      domainLoading.value = false
    }
  }
})

const handleAdd = () => {
  dialogType.value = 'add'
  formData.id = undefined
  formData.domain = ''
  formData.accountId = undefined
  formData.type = 1
  formData.status = 0
  formData.allowRegister = 1
  formData.allowOperation = 1
  formData.allowTransfer = 1
  formData.allowSelfServiceVerification = 1
  formData.isHidden = 0
  formData.introduction = ''
  formData.remark = ''
  formData.notice = ''
  formData.nsServers = ''
  formData.registerTier = 0
  originalStatus.value = undefined
  dialogVisible.value = true
}

const handleEdit = (row: RootDomain) => {
  dialogType.value = 'edit'
  Object.assign(formData, row)
  originalStatus.value = row.status
  // Ensure fields exist
  if (formData.allowOperation === undefined) formData.allowOperation = 1
  if (formData.allowTransfer === undefined) formData.allowTransfer = 1
  if (formData.allowSelfServiceVerification === undefined) formData.allowSelfServiceVerification = 1
  dialogVisible.value = true
}

const handleDelete = (row: RootDomain) => {
  if (row.subdomainCount && row.subdomainCount > 0) {
    // Should be disabled in template, but double check
    return
  }
  ElMessageBox.confirm('确定要删除该根域名吗？', '警告', {
    type: 'warning',
    confirmButtonText: '删除',
    confirmButtonClass: 'el-button--danger'
  }).then(async () => {
    try {
      await deleteRootDomain(row.id!)
      ElMessage.success('删除成功')
      fetchData()
    } catch (error) {
      console.error(error)
    }
  })
}

const openTransferDialog = async (row: RootDomain) => {
  transferRootDomain.value = row
  transferInfo.value = null
  transferForm.targetAccountId = ''
  transferDialogVisible.value = true
  if (row.transferStatus === 1) {
    transferLoading.value = true
    try {
      transferInfo.value = await previewRootDomainTransfer({
        rootDomainId: row.id!,
        targetAccountId: row.accountId
      })
    } catch (error) {
      console.error(error)
      transferInfo.value = {
        step: 3,
        rootDomainId: row.id!,
        rootDomain: row.domain,
        transferStatus: row.transferStatus,
        prompt: '检测到该根域名存在待完成的转移操作，可继续处理。'
      }
    } finally {
      transferLoading.value = false
    }
  }
}

const handleTransferPreview = async () => {
  if (!transferRootDomain.value || !transferForm.targetAccountId) {
    ElMessage.warning('请先选择目标DNS账号')
    return
  }
  transferLoading.value = true
  try {
    transferInfo.value = await previewRootDomainTransfer({
      rootDomainId: transferRootDomain.value.id!,
      targetAccountId: transferForm.targetAccountId
    })
  } catch (error) {
    console.error(error)
  } finally {
    transferLoading.value = false
  }
}

const handleTransferExecute = async () => {
  if (!transferRootDomain.value || !transferForm.targetAccountId) {
    ElMessage.warning('请先选择目标DNS账号')
    return
  }
  transferExecuting.value = true
  try {
    transferInfo.value = await executeRootDomainTransfer({
      rootDomainId: transferRootDomain.value.id!,
      targetAccountId: transferForm.targetAccountId
    })
    ElMessage.success('预迁移执行完成')
    fetchData()
    fetchAccounts()
  } catch (error) {
    console.error(error)
  } finally {
    transferExecuting.value = false
  }
}

const handleTransferFinalize = async (action: string) => {
  if (!transferRootDomain.value) return
  transferActionLoading.value = true
  try {
    transferInfo.value = await finalizeRootDomainTransfer({
      rootDomainId: transferRootDomain.value.id!,
      action
    })
    if (action !== 'pause') {
      fetchData()
      fetchAccounts()
    }
    if (action === 'keep') {
      ElMessage.success('已完成转移')
    } else if (action === 'delete_source') {
      ElMessage.success('已删除原账号下DNS记录并完成转移')
    } else if (action === 'rollback') {
      ElMessage.success('已撤销转移操作')
    }
  } catch (error) {
    console.error(error)
  } finally {
    transferActionLoading.value = false
  }
}

const selectableTransferAccounts = computed(() => {
  if (!transferRootDomain.value) return accounts.value
  return accounts.value.filter(item => item.id && item.id !== transferRootDomain.value?.accountId)
})

const transferStep = computed(() => transferInfo.value?.step || 1)

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      // If stopping, warn user
      if (formData.status === 1 && dialogType.value === 'edit' && originalStatus.value !== 1) {
        try {
            await ElMessageBox.confirm(
              '停用根域名将导致该域名下所有子域名DNS停止解析，所有子域名将无法访问！\n确定要继续吗？',
              '高风险操作警告',
              {
                confirmButtonText: '确定停用',
                cancelButtonText: '取消',
                type: 'error'
              }
            )
        } catch {
            return // Cancelled
        }
      }

      // Check if status changed (0 <-> 1) which triggers sync
      const isStatusChanged = dialogType.value === 'edit' && formData.status !== originalStatus.value
      
      if (isStatusChanged) {
        processingVisible.value = true
        dialogVisible.value = false
      } else {
        submitting.value = true
      }

      try {
        await saveRootDomain(formData as RootDomain)
        ElMessage.success(dialogType.value === 'add' ? '添加成功' : '保存成功')
        if (!isStatusChanged) {
          dialogVisible.value = false
        }
        fetchData()
      } catch (error) {
        // Error handled globally or by interceptor
        // If processing dialog was open, keep it open? Or close and show error?
        // Usually error toast is enough, but we should close the processing dialog.
      } finally {
        submitting.value = false
        processingVisible.value = false
      }
    }
  })
}

watch(() => pagination.size, () => {
  pagination.current = 1
})

const handlePaginationChange = () => {
  fetchData()
}

onMounted(() => {
  fetchAccounts()
  fetchData()
})
</script>

<template>
  <div class="app-container">
    <div class="filter-container">
      <el-input
        v-model="pagination.keyword"
        placeholder="搜索域名"
        style="width: 200px"
        class="filter-item"
        @keyup.enter="fetchData"
      >
        <template #append>
          <el-button :icon="Search" @click="fetchData" />
        </template>
      </el-input>
      <el-button type="primary" :icon="Plus" @click="handleAdd" class="ml-10">添加根域名</el-button>
      <el-button :icon="Refresh" @click="fetchData">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="tableData" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" align="center" />
      <el-table-column prop="domain" label="域名" min-width="150" />
      <el-table-column prop="accountId" label="所属账号" min-width="120">
        <template #default="{ row }">
          {{ accountMap[row.accountId] || row.accountId }}
        </template>
      </el-table-column>
      <el-table-column prop="providerPlanName" label="付费版本" min-width="140">
        <template #default="{ row }">
          {{ row.providerPlanName || row.providerPlanCode || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="120" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.transferStatus === 1" type="warning">转移待完成</el-tag>
          <el-tag v-else-if="row.status === 1" type="danger">停用</el-tag>
          <el-tag v-else-if="row.allowOperation === 0" type="warning">禁止操作</el-tag>
          <el-tag v-else type="success">启用</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="isHidden" label="隐藏" width="80" align="center">
        <template #default="{ row }">
           <el-icon v-if="row.isHidden === 1" color="#E6A23C"><Lock /></el-icon>
           <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="subdomainCount" label="子域名数" width="100" align="center" />
      <el-table-column prop="allowRegister" label="允许注册" width="100" align="center">
        <template #default="{ row }">
           <el-icon v-if="row.allowRegister" color="#67C23A"><Unlock /></el-icon>
           <el-icon v-else color="#F56C6C"><Lock /></el-icon>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="添加时间" width="150" align="center" />
      <el-table-column label="操作" width="250" align="center" fixed="right">
        <template #default="{ row }">
           <el-button link type="primary" :icon="Edit" @click="handleEdit(row)">管理</el-button>
           <el-tooltip 
             v-if="row.subdomainCount > 0" 
             content="存在子域名，禁止删除" 
             placement="top"
           >
             <el-button link type="danger" :icon="Delete" disabled>删除</el-button>
           </el-tooltip>
           <el-button v-else link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
           <el-button link type="warning" :icon="Switch" @click="openTransferDialog(row)">转移接入商</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        background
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

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? '添加根域名' : '管理根域名'"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px">
        <el-form-item label="DNS账号" prop="accountId">
          <el-select 
            v-model="formData.accountId" 
            placeholder="请选择DNS服务商账号" 
            style="width: 100%"
            :disabled="dialogType === 'edit'" 
          >
            <el-option
              v-for="item in accounts"
              :key="item.id"
              :label="item.name + ' (' + item.provider + ')'"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="选择域名" prop="domain" v-if="dialogType === 'add'">
          <el-select 
            v-model="formData.domain" 
            placeholder="请先选择账号，然后选择域名" 
            style="width: 100%"
            :loading="domainLoading"
            filterable
            allow-create
            default-first-option
            :disabled="!formData.accountId"
          >
            <el-option
              v-for="item in availableDomains"
              :key="item.domainName"
              :label="item.gradeTitle ? `${item.domainName} (${item.gradeTitle})` : item.domainName"
              :value="item.domainName"
            />
          </el-select>
          <div class="form-tip" v-if="!formData.accountId">请先选择DNS账号</div>
          <div class="form-tip" v-else>支持手动输入或从列表选择</div>
        </el-form-item>
        <el-form-item label="域名" prop="domain" v-else>
           <el-input v-model="formData.domain" disabled />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio :value="0">启用</el-radio>
            <el-radio :value="1">停用 (停止解析)</el-radio>
          </el-radio-group><br />
          <div class="form-tip text-danger" v-if="formData.status === 1">
            所有子域名将无法访问！前台禁止操作DNS！
          </div>
        </el-form-item>

        <el-form-item label="注册层级">
          <el-radio-group v-model="formData.registerTier">
            <el-radio :value="0">免费域名</el-radio>
            <el-radio :value="1">高级域名</el-radio>
          </el-radio-group>
          <div class="form-tip">高级域名后缀将在前台高级域名注册流程中展示</div>
        </el-form-item>

        <el-form-item label="功能限制">
          <div class="checkbox-group-col">
            <el-checkbox v-model="formData.isHidden" :true-label="0" :false-label="1">
              注册列表可见
            </el-checkbox>
            <el-checkbox v-model="formData.allowRegister" :true-label="1" :false-label="0">
              允许注册
            </el-checkbox>
            <el-checkbox 
              v-model="formData.allowOperation" 
              :true-label="1" 
              :false-label="0"
              :disabled="formData.status === 1"
            >
              允许操作 (用户管理DNS)
            </el-checkbox>
            <el-checkbox v-model="formData.allowTransfer" :true-label="1" :false-label="0">
              允许转移
            </el-checkbox>
            <el-checkbox v-model="formData.allowSelfServiceVerification" :true-label="1" :false-label="0">
              允许使用自助验证
            </el-checkbox>
          </div>
          <div class="form-tip">关闭后，该根域名下所有子域名将无法使用自助验证功能</div>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="注册时长(年)" prop="registerDuration">
              <el-tooltip content="子域名单次注册的时长（年）" placement="top">
                <el-input-number v-model="formData.registerDuration" :min="1" :max="10" style="width: 100%" />
              </el-tooltip>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="续期窗口(天)" prop="renewDays">
              <el-tooltip content="子域名到期前几天可续期（天）" placement="top">
                <el-input-number v-model="formData.renewDays" :min="1" :max="365" style="width: 100%" placeholder="到期前多少天可续期" />
              </el-tooltip>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="域名介绍">
          <el-input 
            v-model="formData.introduction" 
            type="textarea" 
            :rows="3"
            placeholder="选填，将在前台域名申请页面显示" 
          />
        </el-form-item>
        
        <el-form-item label="前台公告" prop="notice">
          <el-input
            v-model="formData.notice"
            type="textarea"
            :rows="3"
            placeholder="选填，将在前台DNS管理页面显示，停用或禁止操作时必填"
          />
        </el-form-item>

        <el-form-item label="NS 服务器">
          <el-input
            v-model="formData.nsServers"
            type="textarea"
            :rows="3"
            placeholder="用于 Whois 查询展示，多条用逗号或换行分隔，例如：ns1.example.com, ns2.example.com"
          />
        </el-form-item>

        <el-form-item label="后台备注">
          <el-input v-model="formData.remark" type="textarea" placeholder="管理员内部备注" />
        </el-form-item>
        <el-form-item v-if="dialogType === 'edit' && (formData.providerPlanName || formData.providerPlanCode)" label="上游版本限制">
          <div class="form-tip plan-meta-block">
            <span>版本：{{ formData.providerPlanName || formData.providerPlanCode }}</span>，
            <span v-if="formData.providerMinTtl">最小 TTL：{{ formData.providerMinTtl }} 秒</span>，
            <span v-if="formData.providerMaxLoadBalance">负载均衡：{{ formData.providerMaxLoadBalance === 2147483647 ? '不限制' : formData.providerMaxLoadBalance + ' 条' }}</span>，
            <span v-if="formData.providerMaxSubdomainLevel">子域名级数：{{ formData.providerMaxSubdomainLevel === 2147483647 ? '不限制' : formData.providerMaxSubdomainLevel + ' 级' }}</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm" :loading="submitting">保存</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog
      v-model="transferDialogVisible"
      title="转移接入商"
      width="760px"
      :close-on-click-modal="false"
    >
      <el-alert
        title="仅迁移权威解析数据，迁移完成后需手动修改根域名NS"
        type="warning"
        :closable="false"
        class="mb-16"
      />

      <el-steps :active="transferStep" finish-status="success" simple>
        <el-step title="选择目标账号" />
        <el-step title="检查与确认" />
        <el-step title="迁移结果 / 后续处理" />
      </el-steps>

      <div class="transfer-section">
        <el-form label-width="140px">
          <el-form-item label="当前根域名">
            <div>{{ transferRootDomain?.domain || '-' }}</div>
          </el-form-item>
          <el-form-item label="当前DNS账号">
            <div>{{ transferRootDomain ? (accountMap[transferRootDomain.accountId] || transferRootDomain.accountId) : '-' }}</div>
          </el-form-item>
          <el-form-item label="目标DNS账号" v-if="(transferInfo?.transferStatus || 0) !== 1">
            <el-select v-model="transferForm.targetAccountId" placeholder="请选择目标DNS账号" style="width: 100%">
              <el-option
                v-for="item in selectableTransferAccounts"
                :key="item.id"
                :label="item.name + ' (' + item.provider + ')'"
                :value="item.id!"
              />
            </el-select>
          </el-form-item>
        </el-form>

        <div v-if="transferInfo" class="transfer-info-card">
          <div>要转移的根域名：{{ transferInfo.rootDomain }}</div>
          <div v-if="transferInfo.sourceAccountName || transferInfo.targetAccountName">
            将从 {{ transferInfo.sourceAccountName || transferInfo.sourceAccountId }} 转移至 {{ transferInfo.targetAccountName || transferInfo.targetAccountId }}
          </div>
          <div>子域名数量：{{ transferInfo.subdomainCount || 0 }}</div>
          <div>DNS解析数量：{{ transferInfo.dnsRecordCount || 0 }}</div>
          <div v-if="transferInfo.targetDomainExists !== undefined">
            目标账号下是否已存在该根域名：{{ transferInfo.targetDomainExists ? '已存在' : '不存在，将自动添加' }}
          </div>
          <div v-if="transferInfo.targetDomainCreated">目标账号中已自动添加根域名</div>
          <div v-if="transferInfo.successCount !== undefined">成功添加数量：{{ transferInfo.successCount || 0 }}</div>
          <div v-if="transferInfo.failedCount !== undefined">添加失败数量：{{ transferInfo.failedCount || 0 }}</div>
          <div v-if="transferInfo.prompt" style="text-align: center;" class="form-tip">{{ transferInfo.prompt }}</div>
        </div>

        <el-table v-if="transferInfo?.failures?.length" :data="transferInfo.failures" border size="small" style="margin-top: 12px">
          <el-table-column prop="fullDomain" label="域名" min-width="160" />
          <el-table-column prop="rr" label="主机记录" width="140" />
          <el-table-column prop="type" label="类型" width="80" />
          <el-table-column prop="reason" label="失败原因" min-width="220" show-overflow-tooltip />
        </el-table>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="transferDialogVisible = false">关闭</el-button>
          <el-button v-if="(transferInfo?.transferStatus || 0) !== 1" @click="handleTransferPreview" :loading="transferLoading">预检查</el-button>
          <el-button v-if="(transferInfo?.transferStatus || 0) !== 1" type="primary" @click="handleTransferExecute" :loading="transferExecuting">确认转移</el-button>
          <el-button v-if="(transferInfo?.transferStatus || 0) === 1" type="danger" @click="handleTransferFinalize('delete_source')" :loading="transferActionLoading">删除原账号下DNS记录完成转移</el-button>
          <el-button v-if="(transferInfo?.transferStatus || 0) === 1" type="primary" @click="handleTransferFinalize('keep')" :loading="transferActionLoading">保留原账号下DNS记录完成转移</el-button>
          <el-button v-if="(transferInfo?.transferStatus || 0) === 1" @click="handleTransferFinalize('rollback')" :loading="transferActionLoading">撤销转移操作</el-button>
          <!-- <el-button v-if="(transferInfo?.transferStatus || 0) === 1" @click="handleTransferFinalize('pause')" :loading="transferActionLoading">暂时不继续</el-button> -->
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.app-container {
  background-color: #fff;
  padding: 20px;
  border-radius: 4px;
}

.filter-container {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
}

.ml-10 {
  margin-left: 10px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.mb-16 {
  margin-bottom: 16px;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 5px;
}

.plan-meta-block {
  width: 100%;
}

.text-danger {
  color: #F56C6C;
  position: absolute;
  top: 25px;
}

.checkbox-group-col {
  display: flex;
  flex-direction: column;
}

.checkbox-group-col .el-checkbox {
  margin-left: 0;
  margin-bottom: 5px;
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

.transfer-section {
  margin-top: 16px;
}

.transfer-info-card {
  margin-top: 12px;
  padding: 12px 14px;
  background: #fafafa;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  line-height: 1.9;
}

:deep(.form-tip) {
  text-align: left;
}

</style>

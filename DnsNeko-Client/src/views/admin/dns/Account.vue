<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { Plus, Edit, Delete, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  getDnsAccounts, 
  saveDnsAccount, 
  updateDnsAccount, 
  deleteDnsAccount, 
  syncDnsAccount,
  type DnsProviderAccount 
} from '@/api/admin-dns'

const loading = ref(false)
const tableData = ref<DnsProviderAccount[]>([])
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const formRef = ref()
const formData = reactive<DnsProviderAccount>({
  name: '',
  provider: 'aliyun',
  accessKey: '',
  secretKey: '',
  remark: ''
})

const rules = {
  name: [{ required: true, message: '请输入账号名称', trigger: 'blur' }],
  provider: [{ required: true, message: '请选择服务商', trigger: 'change' }],
  accessKey: [{ required: true, message: '请输入AccessKey Id', trigger: 'blur' }],
  secretKey: [{ required: true, message: '请输入SecretKey', trigger: 'blur' }]
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getDnsAccounts({
      page: pagination.current,
      size: pagination.size
    })
    tableData.value = res.records
    pagination.total = Number(res.total)
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  dialogType.value = 'add'
  formData.id = undefined
  formData.name = ''
  formData.provider = 'aliyun'
  formData.accessKey = ''
  formData.secretKey = ''
  formData.remark = ''
  dialogVisible.value = true
}

const handleEdit = (row: DnsProviderAccount) => {
  dialogType.value = 'edit'
  Object.assign(formData, row)
  dialogVisible.value = true
}

const handleDelete = (row: DnsProviderAccount) => {
  if ((row.rootDomainCount || 0) > 0) {
    return
  }
  ElMessageBox.confirm('确定要删除该账号吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    try {
      await deleteDnsAccount(row.id!)
      ElMessage.success('删除成功')
      fetchData()
    } catch (error) {
      console.error(error)
    }
  })
}

const handleSync = async (row: DnsProviderAccount) => {
  try {
    await syncDnsAccount(row.id!)
    ElMessage.success('同步成功')
    fetchData()
  } catch (error) {
    console.error(error)
  }
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      try {
        if (dialogType.value === 'add') {
          await saveDnsAccount(formData)
          ElMessage.success('添加成功，连接测试通过')
        } else {
          await updateDnsAccount(formData)
          ElMessage.success('更新成功，连接测试通过')
        }
        dialogVisible.value = false
        fetchData()
      } catch (error: any) {
        // Error is handled by interceptor generally, but we can show specific error if needed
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
  fetchData()
})
</script>

<template>
  <div class="app-container">
    <div class="filter-container">
      <el-button type="primary" :icon="Plus" @click="handleAdd">添加账号</el-button>
      <el-button :icon="Refresh" @click="fetchData">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="tableData" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" align="center" />
      <el-table-column prop="name" label="账号名称" min-width="100" />
      <el-table-column prop="remark" label="备注" show-overflow-tooltip />
      <el-table-column prop="provider" label="服务商" width="150" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.provider === 'aliyun'" class="provider-tag provider-tag--aliyun">阿里云DNS</el-tag>
          <el-tag v-else-if="row.provider === 'tencentcloud'" class="provider-tag provider-tag--tencent">腾讯云DNSPod</el-tag>
          <el-tag v-else-if="row.provider === 'powerdns'" class="provider-tag provider-tag--powerdns" color="#2c3e50" style="color: white; border-color: #2c3e50;">PowerDNS</el-tag>
          <el-tag v-else type="info">{{ row.provider }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="domainCount" label="域名数量" width="100" align="center" />
      <el-table-column prop="rootDomainCount" label="关联根域名" width="110" align="center" />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.status === 0" type="success">正常</el-tag>
          <el-tag v-else type="danger">异常</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="添加时间" width="180" align="center" />
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" :icon="Refresh" @click="handleSync(row)">同步</el-button>
          <el-button link type="primary" :icon="Edit" @click="handleEdit(row)">编辑</el-button>
          <el-tooltip
            v-if="(row.rootDomainCount || 0) > 0"
            content="该账号下存在根域名，禁止删除"
            placement="top"
          >
            <el-button link type="danger" :icon="Delete" disabled>删除</el-button>
          </el-tooltip>
          <el-button v-else link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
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

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? '添加DNS账号' : '编辑DNS账号'"
      width="500px"
    >
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <el-form-item label="账号名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入账号标识名称" />
        </el-form-item>
        <el-form-item label="服务商" prop="provider">
          <el-select v-model="formData.provider" placeholder="请选择DNS服务商">
            <el-option label="阿里云 DNS" value="aliyun" />
            <el-option label="腾讯云 DNSPod" value="tencentcloud" />
            <el-option label="PowerDNS" value="powerdns" />
          </el-select>
        </el-form-item>
        <el-form-item :label="formData.provider === 'tencentcloud' ? 'SecretId' : (formData.provider === 'powerdns' ? 'API URL' : 'AccessKey ID')" prop="accessKey">
          <el-input v-model="formData.accessKey" :placeholder="formData.provider === 'tencentcloud' ? '请输入 SecretId' : (formData.provider === 'powerdns' ? '请输入 API URL (例如 http://1.1.1.1:8081)' : '请输入AccessKey ID')" />
        </el-form-item>
        <el-form-item :label="formData.provider === 'tencentcloud' ? 'SecretKey' : (formData.provider === 'powerdns' ? 'API Key' : 'AccessKey Secret')" prop="secretKey">
          <el-input v-model="formData.secretKey" type="password" show-password :placeholder="formData.provider === 'tencentcloud' ? '请输入 SecretKey' : (formData.provider === 'powerdns' ? '请输入 API Key' : '请输入AccessKey Secret')" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="formData.remark" type="textarea" placeholder="可选备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm">测试并保存</el-button>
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
  gap: 10px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.provider-tag {
  border: none;
}

.provider-tag--aliyun {
  background-color: #fff7e6;
  color: #d46b08;
}

.provider-tag--tencent {
  background-color: #e6f4ff;
  color: #1677ff;
}
</style>

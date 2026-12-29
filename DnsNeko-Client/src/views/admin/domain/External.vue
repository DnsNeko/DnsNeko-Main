<template>
  <el-card shadow="never">
    <template #header>
      <span>外部域名管理</span>
    </template>
    <el-form :inline="true" class="mb-10">
      <el-form-item label="域名">
        <el-input v-model="keyword" clearable placeholder="搜索域名" @keyup.enter="loadList" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部" style="width: 120px">
          <el-option label="正常" :value="1" />
          <el-option label="禁止操作" :value="2" />
          <el-option label="冻结" :value="3" />
          <el-option label="封禁" :value="4" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadList">查询</el-button>
      </el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="list" border>
      <el-table-column prop="domain" label="域名" min-width="200">
        <template #default="{ row }">
          <el-link type="primary" underline="never" @click="router.push(`/admin/domain/manage/${row.id}?type=external`)" style="font-weight:700;font-size:16px;">{{ row.domain }}</el-link>
          <el-tag type="info" effect="plain" round size="small" style="margin-left: 8px; border: none; background-color: #f4f4f5;">
            {{ (row.recordCount || 0) > 99 ? '99+' : (row.recordCount || 0) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="用户" width="180" show-overflow-tooltip />
      <el-table-column prop="email" label="邮箱" width="220" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag>{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="NS" width="90">
        <template #default="{ row }">
          <el-tag :type="row.nsStatus === 1 ? 'success' : 'danger'">{{ row.nsStatus === 1 ? '正常' : '异常' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="添加时间" width="220" />
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/admin/domain/manage/${row.id}?type=external`)">DNS</el-button>
          <el-button link type="primary" @click="refreshNs(row.id)">刷新NS</el-button>
          <el-button link type="warning" @click="openStatus(row)">状态</el-button>
          <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination-container">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        @change="loadList"
      />
    </div>

    <el-dialog v-model="statusVisible" title="修改状态" width="480px">
      <el-form label-width="100px">
        <el-form-item label="状态">
          <el-select v-model="statusForm.status">
            <el-option label="正常" :value="1" />
            <el-option label="禁止操作" :value="2" />
            <el-option label="冻结" :value="3" />
            <el-option label="封禁" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="提示信息">
          <el-input v-model="statusForm.notice" type="textarea" rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingStatus" @click="saveStatus">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAdminExternalDomainList,
  updateAdminExternalDomainStatus,
  refreshAdminExternalDomainNs,
  deleteAdminExternalDomain,
  type AdminExternalDomain
} from '@/api/admin-external-domain'

const router = useRouter()
const loading = ref(false)
const list = ref<AdminExternalDomain[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const status = ref<number | undefined>()

const statusVisible = ref(false)
const savingStatus = ref(false)
const currentId = ref('')
const statusForm = ref({ status: 1, notice: '' })

const statusText = (s: number) => {
  switch (s) {
    case 1: return '正常'
    case 2: return '禁止操作'
    case 3: return '冻结'
    case 4: return '封禁'
    default: return '未知'
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await getAdminExternalDomainList({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      status: status.value
    })
    list.value = res.list || []
    total.value = Number(res.total) || 0
  } finally {
    loading.value = false
  }
}

const openStatus = (row: AdminExternalDomain) => {
  currentId.value = row.id
  statusForm.value = { status: row.status, notice: row.notice || '' }
  statusVisible.value = true
}

const saveStatus = async () => {
  savingStatus.value = true
  try {
    await updateAdminExternalDomainStatus(currentId.value, statusForm.value)
    ElMessage.success('已更新')
    statusVisible.value = false
    loadList()
  } finally {
    savingStatus.value = false
  }
}

const refreshNs = async (id: string) => {
  await refreshAdminExternalDomainNs(id)
  ElMessage.success('已刷新')
  loadList()
}

const handleDelete = async (id: string) => {
  await ElMessageBox.confirm('确定删除此外部域名及所有 DNS 记录？', '确认')
  await deleteAdminExternalDomain(id)
  ElMessage.success('已删除')
  loadList()
}

onMounted(loadList)
</script>

<style scoped>
.mb-10 { margin-bottom: 10px; }
.pagination-container { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>

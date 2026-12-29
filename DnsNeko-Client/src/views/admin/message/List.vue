<template>
  <el-card shadow="never" class="message-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>消息通知</span>
        </div>
        <div class="header-right">
          <el-button type="primary" @click="handleCreate">
            <el-icon class="mr-1"><Plus /></el-icon>发布消息
          </el-button>
          <el-button @click="fetchList">
            <el-icon class="mr-1"><Refresh /></el-icon>刷新
          </el-button>
        </div>
      </div>
    </template>

    <!-- Filter -->
    <div class="filter-container">
      <el-form :inline="true" :model="queryParams" class="demo-form-inline">
        <el-form-item label="类型">
          <el-select v-model="queryParams.type" placeholder="全部类型" clearable style="width: 150px">
            <el-option label="系统通知" value="系统通知" />
            <el-option label="公告" value="公告" />
            <el-option label="活动" value="活动" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="标题/用户名/邮箱" clearable @keyup.enter="handleSearch" style="width: 220px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <el-table v-loading="loading" :data="messageList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="220" />
      <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" underline="never" @click="handleView(scope.row)">
            {{ scope.row.title }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column prop="type" label="类型" width="150">
        <template #default="scope">
          <el-tag>{{ scope.row.type }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="targetType" label="目标用户" width="160">
        <template #default="scope">
          <template v-if="scope.row.targetType === 0">
            <el-tag type="success">全体用户</el-tag>
          </template>
          <template v-else>
            <el-link v-if="scope.row.targetUsername" type="primary" underline="never" @click="handleToUser(scope.row.targetUsername)">
              {{ scope.row.targetUsername }}
            </el-link>
            <el-tag v-else type="warning">指定用户</el-tag>
          </template>
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="发布时间" width="205" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="scope">
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)">删除</el-button>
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

    <!-- Create Dialog -->
    <el-dialog v-model="dialogVisible" title="发布新消息" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="消息标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入消息标题" />
        </el-form-item>
        <el-form-item label="消息类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择类型" style="width: 100%">
            <el-option label="系统通知" value="系统通知" />
            <el-option label="公告" value="公告" />
            <el-option label="活动" value="活动" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标用户" prop="targetType">
          <el-radio-group v-model="form.targetType">
            <el-radio :value="0">全体用户</el-radio>
            <el-radio :value="1">指定用户</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="用户ID" prop="targetUserIds" v-if="form.targetType === 1">
          <el-input v-model="targetUserIdsStr" placeholder="请输入用户ID，多个用逗号分隔" />
          <div class="form-tip">例如: 1001, 1002</div>
        </el-form-item>
        <el-form-item label="邮件通知" prop="sendEmail">
           <el-switch
            v-model="form.sendEmail"
            :active-value="1"
            :inactive-value="0"
            active-text="同时发送邮件"
          />
        </el-form-item>
        <el-form-item label="消息内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            placeholder="请输入消息内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm" :loading="submitting">发布</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialogVisible" title="消息详情" width="620px">
      <div v-if="currentMessage" class="message-detail">
        <div class="message-detail-header">
          <h3>{{ currentMessage.title }}</h3>
          <div class="message-detail-meta">
            <el-tag>{{ currentMessage.type }}</el-tag>
            <span>{{ currentMessage.publishTime || '-' }}</span>
          </div>
        </div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="目标用户">
            <template v-if="currentMessage.targetType === 0">全体用户</template>
            <template v-else>
              <el-link v-if="currentMessage.targetUsername" type="primary" underline="never" @click="handleToUser(currentMessage.targetUsername)">
                {{ currentMessage.targetUsername }}
              </el-link>
              <span v-else>指定用户</span>
              <span v-if="currentMessage.targetEmail">（{{ currentMessage.targetEmail }}）</span>
            </template>
          </el-descriptions-item>
          <el-descriptions-item label="消息内容">
            <div class="message-detail-content">{{ currentMessage.content || '-' }}</div>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { getMessageList, sendMessage, deleteMessage, type AdminMessage, type MessageListParams } from '@/api/admin-message'

const router = useRouter()
const loading = ref(false)
const messageList = ref<AdminMessage[]>([])
const total = ref(0)
const submitting = ref(false)
const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const currentMessage = ref<AdminMessage | null>(null)
const formRef = ref<FormInstance>()
const targetUserIdsStr = ref('')

const queryParams = reactive<MessageListParams>({
  page: 1,
  size: 10,
  type: undefined,
  keyword: undefined
})

const form = reactive({
  title: '',
  content: '',
  type: '系统通知',
  targetType: 0,
  targetUserIds: [] as number[],
  sendEmail: 0
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getMessageList(queryParams)
    messageList.value = res.list
    total.value = Number(res.total)
  } catch (error) {
    console.error('获取消息列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const resetQuery = () => {
  queryParams.type = undefined
  queryParams.keyword = undefined
  handleSearch()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleView = (row: AdminMessage) => {
  currentMessage.value = row
  detailDialogVisible.value = true
}

const handleToUser = (username: string) => {
  router.push({
    path: '/admin/user',
    query: { keyword: username }
  })
}

const handleCreate = () => {
  form.title = ''
  form.content = ''
  form.type = '系统通知'
  form.targetType = 0
  form.targetUserIds = []
  form.sendEmail = 0
  targetUserIdsStr.value = ''
  dialogVisible.value = true
}

const handleDelete = (row: AdminMessage) => {
  ElMessageBox.confirm('确定要删除该消息吗？已发送的消息将被收回。', '警告', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      await deleteMessage(row.id)
      ElMessage.success('删除成功')
      fetchList()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  })
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      // Process targetUserIds
      if (form.targetType === 1) {
        if (!targetUserIdsStr.value.trim()) {
           ElMessage.warning('请输入目标用户ID')
           return
        }
        try {
          form.targetUserIds = targetUserIdsStr.value.split(/[,，]/).map(id => {
            const trimmed = id.trim()
            if (!trimmed) throw new Error('Invalid ID')
            const parsed = Number(trimmed)
            if (!Number.isInteger(parsed) || parsed <= 0) throw new Error('Invalid ID')
            return parsed
          })
        } catch (e) {
          ElMessage.warning('用户ID格式不正确')
          return
        }
      } else {
        form.targetUserIds = []
      }

      submitting.value = true
      try {
        await sendMessage(form)
        ElMessage.success('消息发布成功')
        dialogVisible.value = false
        fetchList()
      } catch (error) {
        ElMessage.error('发布失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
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

.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.2;
  margin-top: 4px;
}

.message-detail-header {
  margin-bottom: 16px;
}

.message-detail-header h3 {
  margin: 0 0 10px 0;
  font-size: 18px;
  color: #303133;
}

.message-detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #909399;
  font-size: 13px;
}

.message-detail {
  max-height: 70vh;
  overflow-y: auto;
}

.message-detail-content {
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 1.7;
  color: #303133;
}

:deep(.el-descriptions__content) {
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
}
</style>

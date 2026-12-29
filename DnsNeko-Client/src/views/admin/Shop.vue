<template>
  <el-card shadow="never" class="shop-admin-card">
    <template #header>
      <div class="card-header">
        <span>商店管理</span>
        <el-button :icon="Refresh" circle @click="refreshCurrent" />
      </div>
    </template>

    <el-tabs v-model="activeTab">
      <!-- 推广审核 -->
      <el-tab-pane label="推广审核" name="promotion">
        <div class="filter-container">
          <el-form :inline="true" :model="promoQuery">
            <el-form-item label="用户名">
              <el-input v-model="promoQuery.username" placeholder="用户名" clearable style="width: 160px" @keyup.enter="fetchPromotions" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="promoQuery.status" placeholder="全部" clearable style="width: 120px">
                <el-option label="待审核" :value="0" />
                <el-option label="已通过" :value="1" />
                <el-option label="已拒绝" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="fetchPromotions">查询</el-button>
              <el-button @click="resetPromoQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-table v-loading="promoLoading" :data="promoList" style="width: 100%">
          <el-table-column prop="id" label="ID" width="200" show-overflow-tooltip />
          <el-table-column prop="username" label="用户名" width="120">
            <template #default="{ row }">
              <el-link type="primary" @click="goUser(row.username)">{{ row.username }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="workUrl" label="作品链接" min-width="200">
            <template #default="{ row }">
              <el-link :href="row.workUrl" target="_blank" type="primary">{{ row.workUrl }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.status === 0" type="warning">待审核</el-tag>
              <el-tag v-else-if="row.status === 1" type="success">已通过</el-tag>
              <el-tag v-else type="danger">已拒绝</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="starsAwarded" label="给予Stars" width="100">
            <template #default="{ row }">{{ row.starsAwarded ?? '-' }}</template>
          </el-table-column>
          <el-table-column prop="createdAt" label="提交时间" width="220" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 0">
                <el-button link type="success" size="small" @click="openReview(row, true)">通过</el-button>
                <el-button link type="danger" size="small" @click="openReview(row, false)">拒绝</el-button>
              </template>
              <el-button v-else-if="row.rejectReason" link type="info" size="small" @click="showRejectReason(row.rejectReason)">查看原因</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-container">
          <el-pagination
            v-model:current-page="promoQuery.page"
            v-model:page-size="promoQuery.size"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            background
            :total="promoTotal"
            @change="fetchPromotions"
          />
        </div>
      </el-tab-pane>

      <!-- 交易记录 -->
      <el-tab-pane label="交易记录" name="transactions">
        <div class="filter-container">
          <el-form :inline="true" :model="txQuery">
            <el-form-item label="用户名">
              <el-input v-model="txQuery.username" placeholder="用户名" clearable style="width: 140px" />
            </el-form-item>
            <el-form-item label="类型">
              <el-select v-model="txQuery.filterType" placeholder="全部" clearable style="width: 120px">
                <el-option label="增加" value="increase" />
                <el-option label="扣除" value="decrease" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
            <el-form-item label="金额范围">
              <el-input-number v-model="txQuery.minAmount" :controls="false" placeholder="最小" style="width: 90px" />
              <span class="range-sep">-</span>
              <el-input-number v-model="txQuery.maxAmount" :controls="false" placeholder="最大" style="width: 90px" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="fetchTransactions">查询</el-button>
              <el-button @click="resetTxQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-table v-loading="txLoading" :data="txList" style="width: 100%">
          <el-table-column prop="id" label="ID" width="200" show-overflow-tooltip />
          <el-table-column prop="username" label="用户名" width="120" />
          <el-table-column prop="title" label="标题" min-width="140" />
          <el-table-column label="Stars" width="120" align="center">
            <template #default="{ row }">
              <span v-if="row.amountDisplay === 'pending'" class="tx-pending">待审核</span>
              <el-button v-else-if="row.amountDisplay === 'rejected'" link type="danger" size="small" @click="showRejectReason(row.rejectReason)">未通过</el-button>
              <span v-else-if="row.amountDisplay === 'increase'" class="tx-increase">+{{ row.amount }}</span>
              <span v-else-if="row.amountDisplay === 'decrease'" class="tx-decrease">-{{ row.amount }}</span>
              <span v-else>{{ row.amount }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="时间" width="220" />
        </el-table>

        <div class="pagination-container">
          <el-pagination
            v-model:current-page="txQuery.page"
            v-model:page-size="txQuery.size"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            background
            :total="txTotal"
            @change="fetchTransactions"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 审核弹窗 -->
    <el-dialog v-model="reviewDialogVisible" :title="reviewApproved ? '通过审核' : '拒绝审核'" width="420px" destroy-on-close>
      <el-form ref="reviewFormRef" :model="reviewForm" :rules="reviewRules" label-position="top">
        <el-form-item v-if="reviewApproved" label="给予 Stars 数量" prop="starsAmount">
          <el-input-number v-model="reviewForm.starsAmount" :min="1" :max="100000" style="width: 100%" />
        </el-form-item>
        <el-form-item v-else label="拒绝原因" prop="rejectReason">
          <el-input v-model="reviewForm.rejectReason" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="请填写拒绝原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewing" @click="submitReview">确认</el-button>
      </template>
    </el-dialog>

    <!-- 拒绝原因查看 -->
    <el-dialog v-model="reasonDialogVisible" title="拒绝原因" width="400px">
      <p>{{ reasonText }}</p>
      <template #footer>
        <el-button @click="reasonDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  getAdminPromotionList,
  reviewPromotionSubmission,
  getAdminShopTransactions,
  type PromotionSubmission,
  type StarTransaction
} from '@/api/admin-shop'

const router = useRouter()
const activeTab = ref('promotion')

function refreshCurrent() {
  if (activeTab.value === 'promotion') fetchPromotions()
  else fetchTransactions()
}

watch(activeTab, (tab) => {
  if (tab === 'transactions' && txList.value.length === 0) fetchTransactions()
})

onMounted(() => fetchPromotions())

// 推广审核
const promoLoading = ref(false)
const promoList = ref<PromotionSubmission[]>([])
const promoTotal = ref(0)
const promoQuery = reactive({ page: 1, size: 10, status: undefined as number | undefined, username: '' })

async function fetchPromotions() {
  promoLoading.value = true
  try {
    const res = await getAdminPromotionList({
      page: promoQuery.page,
      size: promoQuery.size,
      status: promoQuery.status,
      username: promoQuery.username || undefined
    })
    promoList.value = res.records
    promoTotal.value = Number(res.total) || 0
  } finally {
    promoLoading.value = false
  }
}

function resetPromoQuery() {
  promoQuery.page = 1
  promoQuery.status = undefined
  promoQuery.username = ''
  fetchPromotions()
}

function goUser(username: string) {
  router.push({ path: '/admin/user', query: { keyword: username } })
}

// 审核
const reviewDialogVisible = ref(false)
const reviewing = ref(false)
const reviewApproved = ref(true)
const currentSubmissionId = ref<number>(0)
const reviewFormRef = ref<FormInstance>()
const reviewForm = reactive({ starsAmount: 10, rejectReason: '' })

const reviewRules = reactive<FormRules>({
  starsAmount: [{ required: true, message: '请填写 Stars 数量', trigger: 'blur' }],
  rejectReason: [
    { required: true, message: '请填写拒绝原因', trigger: 'blur' },
    { max: 500, message: '拒绝原因不能超过500个字符', trigger: 'blur' }
  ]
})

function openReview(row: PromotionSubmission, approved: boolean) {
  currentSubmissionId.value = row.id
  reviewApproved.value = approved
  reviewForm.starsAmount = 10
  reviewForm.rejectReason = ''
  reviewDialogVisible.value = true
}

async function submitReview() {
  if (!reviewFormRef.value) return
  const valid = await reviewFormRef.value
    .validateField(reviewApproved.value ? 'starsAmount' : 'rejectReason')
    .then(() => true)
    .catch(() => false)
  if (!valid) return
  reviewing.value = true
  try {
    await reviewPromotionSubmission(currentSubmissionId.value, {
      approved: reviewApproved.value,
      starsAmount: reviewApproved.value ? reviewForm.starsAmount : undefined,
      rejectReason: reviewApproved.value ? undefined : reviewForm.rejectReason.trim()
    })
    ElMessage.success('审核完成')
    reviewDialogVisible.value = false
    fetchPromotions()
  } finally {
    reviewing.value = false
  }
}

// 交易记录
const txLoading = ref(false)
const txList = ref<StarTransaction[]>([])
const txTotal = ref(0)
const txQuery = reactive({
  page: 1,
  size: 10,
  filterType: '',
  username: '',
  minAmount: undefined as number | undefined,
  maxAmount: undefined as number | undefined
})

async function fetchTransactions() {
  txLoading.value = true
  try {
    const res = await getAdminShopTransactions({
      page: txQuery.page,
      size: txQuery.size,
      filterType: txQuery.filterType || undefined,
      username: txQuery.username || undefined,
      minAmount: txQuery.minAmount,
      maxAmount: txQuery.maxAmount
    })
    txList.value = res.records
    txTotal.value = Number(res.total) || 0
  } finally {
    txLoading.value = false
  }
}

function resetTxQuery() {
  txQuery.page = 1
  txQuery.filterType = ''
  txQuery.username = ''
  txQuery.minAmount = undefined
  txQuery.maxAmount = undefined
  fetchTransactions()
}

// 拒绝原因
const reasonDialogVisible = ref(false)
const reasonText = ref('')

function showRejectReason(reason?: string) {
  reasonText.value = reason || '无'
  reasonDialogVisible.value = true
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.filter-container {
  margin-bottom: 16px;
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.range-sep {
  margin: 0 8px;
  color: var(--el-text-color-secondary);
}

.tx-pending {
  color: var(--el-color-warning);
}

.tx-increase {
  color: var(--el-color-success);
  font-weight: 600;
}

.tx-decrease {
  color: var(--el-color-danger);
  font-weight: 600;
}

@media (max-width: 768px) {
  .filter-container :deep(.el-form-item) {
    margin-right: 0;
    width: 100%;
  }
}
</style>

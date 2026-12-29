<template>
  <div class="shop-page">
    <!-- 功能未开放 -->
    <section v-if="featureChecked && !overview?.shopEnabled" class="disabled-card">
      <el-empty :description="t('shop.featureDisabled')" />
    </section>

    <template v-else-if="overview?.shopEnabled">
      <!-- 头部统计 -->
      <div class="stats-header">
        <div class="stat-item">
          <div class="stat-label">{{ t('shop.stats.stars') }}</div>
          <div class="stat-value stars-value">
            <el-icon><StarFilled /></el-icon>
            {{ overview.stars }}
          </div>
        </div>
        <div class="stat-divider" />
        <div class="stat-item">
          <div class="stat-label">{{ t('shop.stats.spent') }}</div>
          <div class="stat-value">{{ overview.starsSpent }}</div>
        </div>
      </div>

      <!-- 标签页 -->
      <el-card shadow="never" class="main-card">
        <el-tabs v-model="activeTab" class="shop-tabs">
          <!-- 商店 -->
          <el-tab-pane :label="t('shop.tabs.store')" name="store">
            <div class="product-grid">
              <div v-for="product in overview.products" :key="product.id" class="product-card">
                <div class="product-header">
                  <h3 class="product-name">{{ productLabel(product.id, 'name') }}</h3>
                  <div class="product-price">
                    <el-icon><StarFilled /></el-icon>
                    {{ product.price }}
                  </div>
                </div>
                <p class="product-desc">{{ productLabel(product.id, 'description') }}</p>
                <el-button
                  type="primary"
                  class="buy-btn"
                  :disabled="product.disabled"
                  @click="openPurchaseDialog(product)"
                >
                  {{ product.disabled ? t('shop.store.purchased') : t('shop.store.buy') }}
                </el-button>
              </div>
            </div>
          </el-tab-pane>

          <!-- 获取 Stars -->
          <el-tab-pane :label="t('shop.tabs.earn')" name="earn">
            <!-- 推广获取 -->
            <div class="earn-section">
              <div class="section-header">
                <h3>{{ t('shop.earn.promotion.title') }}</h3>
                <el-tag type="warning" effect="plain">
                  {{ t('shop.earn.promotion.rewardRange', { min: overview.promotionStarsMin, max: overview.promotionStarsMax }) }}
                </el-tag>
              </div>
              <p class="section-desc">{{ t('shop.earn.promotion.desc') }}</p>
              <el-button
                type="primary"
                :disabled="!overview.promotionEnabled"
                @click="openSubmitDialog"
              >
                {{ t('shop.earn.promotion.submit') }}
              </el-button>
              <p v-if="!overview.promotionEnabled" class="promotion-disabled-tip">
                {{ t('shop.earn.promotion.disabled') }}
              </p>
            </div>

            <!-- 邀请用户 - 占位 -->
            <div class="earn-section earn-section-placeholder">
              <div class="section-header">
                <h3>{{ t('shop.earn.invite.title') }}</h3>
                <el-tag type="info" effect="plain">{{ t('shop.earn.invite.comingSoon') }}</el-tag>
              </div>
              <p class="section-desc">{{ t('shop.earn.invite.desc') }}</p>
            </div>
          </el-tab-pane>

          <!-- 交易记录 -->
          <el-tab-pane :label="t('shop.tabs.transactions')" name="transactions">
            <div class="filter-bar">
              <el-select v-model="txFilter" :placeholder="t('shop.transactions.filterAll')" clearable style="width: 160px" @change="fetchTransactions">
                <el-option :label="t('shop.transactions.filterAll')" value="" />
                <el-option :label="t('shop.transactions.filterIncrease')" value="increase" />
                <el-option :label="t('shop.transactions.filterDecrease')" value="decrease" />
                <el-option :label="t('shop.transactions.filterOther')" value="other" />
              </el-select>
              <el-button :icon="Refresh" circle @click="fetchTransactions" />
            </div>

            <!-- 桌面表格 -->
            <el-table v-loading="txLoading" :data="transactions" class="desktop-tx-table">
              <el-table-column prop="title" :label="t('shop.transactions.title')" min-width="140" />
              <el-table-column :label="t('shop.transactions.amount')" width="120" align="center">
                <template #default="{ row }">
                  <span v-if="row.amountDisplay === 'pending'" class="tx-pending">{{ t('shop.transactions.pending') }}</span>
                  <el-button v-else-if="row.amountDisplay === 'rejected'" link type="danger" @click="showRejectReason(row)">
                    {{ t('shop.transactions.rejected') }}
                  </el-button>
                  <span v-else-if="row.amountDisplay === 'increase'" class="tx-increase">+{{ row.amount }}</span>
                  <span v-else-if="row.amountDisplay === 'decrease'" class="tx-decrease">-{{ row.amount }}</span>
                  <span v-else>{{ row.amount }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="createdAt" :label="t('shop.transactions.time')" width="180" />
            </el-table>

            <!-- 移动端卡片 -->
            <div v-loading="txLoading" class="mobile-tx-list">
              <div v-for="tx in transactions" :key="tx.id" class="tx-card">
                <div class="tx-card-top">
                  <span class="tx-card-title">{{ tx.title }}</span>
                  <span v-if="tx.amountDisplay === 'pending'" class="tx-pending">{{ t('shop.transactions.pending') }}</span>
                  <el-button v-else-if="tx.amountDisplay === 'rejected'" link type="danger" size="small" @click="showRejectReason(tx)">
                    {{ t('shop.transactions.rejected') }}
                  </el-button>
                  <span v-else-if="tx.amountDisplay === 'increase'" class="tx-increase">+{{ tx.amount }}</span>
                  <span v-else-if="tx.amountDisplay === 'decrease'" class="tx-decrease">-{{ tx.amount }}</span>
                </div>
                <div class="tx-card-time">{{ tx.createdAt }}</div>
              </div>
              <el-empty v-if="!txLoading && transactions.length === 0" :description="t('shop.transactions.empty')" />
            </div>

            <div class="pagination-container">
              <el-pagination
                v-if="!isMobile"
                v-model:current-page="txPage"
                v-model:page-size="txSize"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                background
                :total="txTotal"
                @change="fetchTransactions"
              />
              <el-button v-else-if="txPage < txPages" :loading="txLoading" class="load-more-btn" @click="loadMoreTransactions">
                {{ t('common.loadMore') }}
              </el-button>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>

    <!-- 提交作品弹窗 -->
    <el-dialog
      v-model="submitDialogVisible"
      :title="t('shop.earn.promotion.submitTitle')"
      :width="isMobile ? '92%' : '520px'"
      destroy-on-close
    >
      <el-alert type="info" :closable="false" show-icon class="submit-requirements">
        <template #title>{{ t('shop.earn.promotion.requirementsTitle') }}</template>
        <ol class="requirements-list">
          <li>{{ t('shop.earn.promotion.req1') }}</li>
          <li>{{ t('shop.earn.promotion.req2') }}</li>
          <li>{{ t('shop.earn.promotion.req3') }}</li>
        </ol>
      </el-alert>
      <el-form ref="submitFormRef" :model="submitForm" :rules="submitRules" label-position="top" class="submit-form">
        <el-form-item :label="t('shop.earn.promotion.urlLabel')" prop="workUrl">
          <el-input
            v-model="submitForm.workUrl"
            :placeholder="t('shop.earn.promotion.urlPlaceholder')"
            maxlength="500"
            show-word-limit
            clearable
          />
        </el-form-item>
        <el-form-item>
          <Turnstile
            ref="turnstileRef"
            action="shop_promotion_submit"
            @success="onTurnstileSuccess"
            @error="onTurnstileError"
            @expired="onTurnstileExpired"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmitPromotion">
          {{ t('shop.earn.promotion.confirmSubmit') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 拒绝原因弹窗 -->
    <el-dialog v-model="rejectReasonVisible" :title="t('shop.transactions.rejectReasonTitle')" width="400px">
      <p>{{ currentRejectReason }}</p>
      <template #footer>
        <el-button @click="rejectReasonVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>

    <!-- 购买域名额度 -->
    <el-dialog v-model="quotaDialogVisible" :title="t('shop.store.quotaTitle')" :width="isMobile ? '92%' : '480px'" destroy-on-close>
      <el-form label-position="top">
        <el-form-item :label="t('shop.store.quotaQuantity')">
          <el-input-number v-model="quotaQuantity" :min="1" :max="50" style="width: 100%" />
        </el-form-item>
        <p class="purchase-summary">{{ t('shop.store.quotaSummary', { cost: quotaCost, quantity: quotaQuantity }) }}</p>
        <el-checkbox v-model="quotaConfirmed">{{ t('shop.store.confirmLabel') }}</el-checkbox>
      </el-form>
      <template #footer>
        <el-button @click="quotaDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="purchaseLoading" :disabled="!quotaConfirmed || quotaCost > (overview?.stars ?? 0)" @click="submitQuotaPurchase">
          {{ t('shop.store.confirmPurchase') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 域名提前续期 -->
    <el-dialog v-model="renewDialogVisible" :title="t('shop.store.renewTitle')" :width="isMobile ? '92%' : '560px'" destroy-on-close>
      <el-form label-position="top" v-loading="renewDomainsLoading">
        <el-form-item :label="t('shop.store.renewDomains')">
          <el-select v-model="renewSelectedIds" multiple filterable collapse-tags collapse-tags-tooltip :placeholder="t('shop.store.renewDomains')" style="width: 100%">
            <el-option v-for="d in renewableDomains" :key="d.id" :label="d.domain" :value="d.id" />
          </el-select>
          <p v-if="!renewDomainsLoading && renewableDomains.length === 0" class="empty-tip">{{ t('shop.store.noDomains') }}</p>
        </el-form-item>
        <el-form-item :label="t('shop.store.renewYears')">
          <el-input-number v-model="renewYears" :min="1" :max="10" style="width: 100%" />
        </el-form-item>
        <p class="purchase-summary">{{ t('shop.store.renewSummary', { cost: renewCost, count: renewSelectedIds.length, years: renewYears }) }}</p>
        <el-checkbox v-model="renewConfirmed">{{ t('shop.store.confirmLabel') }}</el-checkbox>
      </el-form>
      <template #footer>
        <el-button @click="renewDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="purchaseLoading" :disabled="!renewConfirmed || renewSelectedIds.length === 0 || renewCost > (overview?.stars ?? 0)" @click="submitRenewPurchase">
          {{ t('shop.store.confirmPurchase') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 解锁自助验证 -->
    <el-dialog v-model="unlockDialogVisible" :title="t('shop.store.unlockTitle')" :width="isMobile ? '92%' : '480px'" destroy-on-close>
      <p class="purchase-summary">{{ t('shop.store.unlockSummary', { cost: unlockCost }) }}</p>
      <el-checkbox v-model="unlockConfirmed">{{ t('shop.store.confirmLabel') }}</el-checkbox>
      <template #footer>
        <el-button @click="unlockDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="purchaseLoading" :disabled="!unlockConfirmed || unlockCost > (overview?.stars ?? 0)" @click="submitUnlockPurchase">
          {{ t('shop.store.confirmPurchase') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { StarFilled, Refresh } from '@element-plus/icons-vue'
import {
  getShopOverview,
  getShopTransactions,
  getShopRenewableDomains,
  submitPromotionWork,
  purchaseDomainQuota,
  purchaseDomainRenew,
  purchaseSelfVerificationUnlock,
  type ShopOverview,
  type ShopProduct,
  type ShopRenewableDomain,
  type StarTransaction
} from '@/api/shop'
import Turnstile from '@/components/Turnstile.vue'

const { t } = useI18n()

const featureChecked = ref(false)
const overview = ref<ShopOverview | null>(null)
const activeTab = ref('store')

const isMobile = ref(false)
const checkMobile = () => { isMobile.value = window.innerWidth <= 768 }
onMounted(() => {
  checkMobile()
  window.addEventListener('resize', checkMobile)
  loadOverview()
})
onUnmounted(() => window.removeEventListener('resize', checkMobile))

async function loadOverview() {
  try {
    overview.value = await getShopOverview()
  } catch {
    overview.value = { stars: 0, starsSpent: 0, shopEnabled: false, promotionEnabled: false, promotionStarsMin: 5, promotionStarsMax: 20, products: [] }
  } finally {
    featureChecked.value = true
  }
}

// 交易记录
const txLoading = ref(false)
const transactions = ref<StarTransaction[]>([])
const txFilter = ref('')
const txPage = ref(1)
const txSize = ref(10)
const txTotal = ref(0)
const txPages = ref(0)

async function fetchTransactions() {
  if (!overview.value?.shopEnabled) return
  txLoading.value = true
  try {
    const res = await getShopTransactions({ page: txPage.value, size: txSize.value, filterType: txFilter.value || undefined })
    if (isMobile.value && txPage.value > 1) {
      transactions.value = [...transactions.value, ...res.records]
    } else {
      transactions.value = res.records
    }
    txTotal.value = res.total
    txPages.value = res.pages
  } finally {
    txLoading.value = false
  }
}

function loadMoreTransactions() {
  txPage.value++
  fetchTransactions()
}

watch(activeTab, (tab) => {
  if (tab === 'transactions' && transactions.value.length === 0) {
    fetchTransactions()
  }
})

watch(txFilter, () => {
  txPage.value = 1
  transactions.value = []
})

function productLabel(id: string, field: 'name' | 'description') {
  const key = `shop.products.${id}.${field}`
  const translated = t(key)
  return translated === key ? id : translated
}

// 购买弹窗
const purchaseLoading = ref(false)
const activeProduct = ref<ShopProduct | null>(null)

const quotaDialogVisible = ref(false)
const quotaQuantity = ref(1)
const quotaConfirmed = ref(false)
const quotaCost = computed(() => (activeProduct.value?.price ?? 0) * quotaQuantity.value)

const renewDialogVisible = ref(false)
const renewDomainsLoading = ref(false)
const renewableDomains = ref<ShopRenewableDomain[]>([])
const renewSelectedIds = ref<number[]>([])
const renewYears = ref(1)
const renewConfirmed = ref(false)
const renewCost = computed(() => (activeProduct.value?.price ?? 0) * renewSelectedIds.value.length * renewYears.value)

const unlockDialogVisible = ref(false)
const unlockConfirmed = ref(false)
const unlockCost = computed(() => activeProduct.value?.price ?? 0)

function openPurchaseDialog(product: ShopProduct) {
  if (product.disabled) return
  activeProduct.value = product
  if (product.id === 'domain_quota') {
    quotaQuantity.value = 1
    quotaConfirmed.value = false
    quotaDialogVisible.value = true
  } else if (product.id === 'domain_renew') {
    renewSelectedIds.value = []
    renewYears.value = 1
    renewConfirmed.value = false
    renewDialogVisible.value = true
    loadRenewableDomains()
  } else if (product.id === 'self_verification_unlock') {
    unlockConfirmed.value = false
    unlockDialogVisible.value = true
  }
}

async function loadRenewableDomains() {
  renewDomainsLoading.value = true
  try {
    renewableDomains.value = await getShopRenewableDomains()
  } finally {
    renewDomainsLoading.value = false
  }
}

async function submitQuotaPurchase() {
  purchaseLoading.value = true
  try {
    await purchaseDomainQuota(quotaQuantity.value)
    ElMessage.success(t('shop.store.purchaseSuccess'))
    quotaDialogVisible.value = false
    await loadOverview()
    txPage.value = 1
    transactions.value = []
    if (activeTab.value === 'transactions') await fetchTransactions()
  } finally {
    purchaseLoading.value = false
  }
}

async function submitRenewPurchase() {
  purchaseLoading.value = true
  try {
    await purchaseDomainRenew(renewSelectedIds.value, renewYears.value)
    ElMessage.success(t('shop.store.purchaseSuccess'))
    renewDialogVisible.value = false
    await loadOverview()
    txPage.value = 1
    transactions.value = []
    if (activeTab.value === 'transactions') await fetchTransactions()
  } finally {
    purchaseLoading.value = false
  }
}

async function submitUnlockPurchase() {
  purchaseLoading.value = true
  try {
    await purchaseSelfVerificationUnlock()
    ElMessage.success(t('shop.store.purchaseSuccess'))
    unlockDialogVisible.value = false
    await loadOverview()
    txPage.value = 1
    transactions.value = []
    if (activeTab.value === 'transactions') await fetchTransactions()
  } finally {
    purchaseLoading.value = false
  }
}

// 推广提交
const submitDialogVisible = ref(false)
const submitting = ref(false)
const submitFormRef = ref<FormInstance>()
const submitForm = reactive({ workUrl: '' })
const turnstileToken = ref('')
const turnstileRef = ref<InstanceType<typeof Turnstile>>()

const onTurnstileSuccess = (token: string) => { turnstileToken.value = token }
const onTurnstileError = () => { turnstileToken.value = '' }
const onTurnstileExpired = () => { turnstileToken.value = '' }
const isTurnstileRequired = () => !!turnstileRef.value?.isEnabled?.()

const submitRules = reactive<FormRules>({
  workUrl: [
    { required: true, message: () => t('shop.earn.promotion.urlRequired'), trigger: 'blur' },
    { max: 500, message: () => t('shop.earn.promotion.urlMaxLength'), trigger: 'blur' },
    { pattern: /^https?:\/\/.+/, message: () => t('shop.earn.promotion.urlInvalid'), trigger: 'blur' }
  ]
})

function openSubmitDialog() {
  if (!overview.value?.promotionEnabled) {
    ElMessage.warning(t('shop.earn.promotion.disabled'))
    return
  }
  submitForm.workUrl = ''
  turnstileToken.value = ''
  turnstileRef.value?.reset()
  submitDialogVisible.value = true
}

async function handleSubmitPromotion() {
  if (!submitFormRef.value) return
  await submitFormRef.value.validate(async (valid) => {
    if (!valid) return
    if (isTurnstileRequired() && !turnstileToken.value) {
      ElMessage.warning(t('common.completeHumanVerification'))
      return
    }
    submitting.value = true
    try {
      await submitPromotionWork(submitForm.workUrl.trim(), turnstileToken.value || undefined)
      ElMessage.success(t('shop.earn.promotion.submitSuccess'))
      submitDialogVisible.value = false
      activeTab.value = 'transactions'
      txPage.value = 1
      transactions.value = []
      await fetchTransactions()
      await loadOverview()
    } catch {
      turnstileRef.value?.reset()
      turnstileToken.value = ''
    } finally {
      submitting.value = false
    }
  })
}

// 拒绝原因
const rejectReasonVisible = ref(false)
const currentRejectReason = ref('')

function showRejectReason(row: StarTransaction) {
  currentRejectReason.value = row.rejectReason || t('shop.transactions.noReason')
  rejectReasonVisible.value = true
}
</script>

<style scoped>
.shop-page {
  max-width: 960px;
  margin: 0 auto;
}

.disabled-card {
  padding: 60px 20px;
  background: var(--el-bg-color);
  border-radius: 12px;
  text-align: center;
}

.stats-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32px;
  padding: 24px 32px;
  margin-bottom: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 16px;
  color: #fff;
}

.stat-item {
  text-align: center;
}

.stat-label {
  font-size: 13px;
  opacity: 0.85;
  margin-bottom: 6px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
}

.stars-value {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.stat-divider {
  width: 1px;
  height: 48px;
  background: rgba(255, 255, 255, 0.3);
}

.main-card {
  border-radius: 12px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
  padding: 8px 0;
}

.product-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: box-shadow 0.2s, border-color 0.2s;
}

.product-card:hover {
  border-color: var(--el-color-primary-light-5);
  box-shadow: 0 4px 16px rgba(102, 126, 234, 0.12);
}

.product-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.product-name {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.product-price {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 18px;
  font-weight: 700;
  color: #f59e0b;
  white-space: nowrap;
}

.product-desc {
  margin: 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  flex: 1;
}

.buy-btn {
  width: 100%;
}

.earn-section {
  padding: 20px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  margin-bottom: 16px;
}

.earn-section-placeholder {
  opacity: 0.7;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.section-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.section-desc {
  margin: 0 0 16px;
  font-size: 14px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
}

.promotion-disabled-tip {
  margin: 12px 0 0;
  font-size: 13px;
  color: var(--el-color-warning);
}

.filter-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  align-items: center;
}

.tx-pending {
  color: var(--el-color-warning);
  font-size: 13px;
}

.tx-increase {
  color: var(--el-color-success);
  font-weight: 600;
}

.tx-decrease {
  color: var(--el-color-danger);
  font-weight: 600;
}

.mobile-tx-list {
  display: none;
}

.tx-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 8px;
}

.tx-card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.tx-card-title {
  font-weight: 500;
  font-size: 14px;
}

.tx-card-time {
  margin-top: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

.load-more-btn {
  width: 100%;
}

.submit-requirements {
  margin-bottom: 16px;
}

.requirements-list {
  margin: 8px 0 0;
  padding-left: 20px;
  font-size: 13px;
  line-height: 1.8;
}

.submit-form {
  margin-top: 8px;
}

.purchase-summary {
  margin: 12px 0;
  padding: 12px;
  background: var(--el-fill-color-light);
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--el-text-color-primary);
}

.empty-tip {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

@media (max-width: 768px) {
  .stats-header {
    gap: 20px;
    padding: 20px 16px;
  }

  .stat-value {
    font-size: 22px;
  }

  .desktop-tx-table {
    display: none;
  }

  .mobile-tx-list {
    display: block;
  }

  .product-grid {
    grid-template-columns: 1fr;
  }
}
</style>

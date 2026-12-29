<template>
  <div class="shop-page">
    <!-- 功能未开放 -->
    <section v-if="featureChecked && !overview?.shopEnabled" class="disabled-card">
      <el-empty :description="t('shop.featureDisabled')" />
    </section>

    <template v-else-if="overview?.shopEnabled">
      <!-- Hero 余额展示 -->
      <section class="hero-card">
        <div class="hero-bg-grid" aria-hidden="true"></div>
        <div class="hero-blur hero-blur-a" aria-hidden="true"></div>
        <div class="hero-blur hero-blur-b" aria-hidden="true"></div>
        <div class="hero-content">
          <div class="hero-stat hero-stat-primary">
            <div class="hero-stat-label">{{ t('shop.stats.stars') }}</div>
            <div class="hero-stat-value">
              <el-icon class="hero-stat-icon"><StarFilled /></el-icon>
              <span class="hero-stat-number">{{ overview.stars }}</span>
            </div>
          </div>
          <div class="hero-stat-divider" aria-hidden="true"></div>
          <div class="hero-stat">
            <div class="hero-stat-label">{{ t('shop.stats.spent') }}</div>
            <div class="hero-stat-value">
              <span class="hero-stat-number muted">{{ overview.starsSpent }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 标签 -->
      <nav class="tab-bar">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="tab-bar-item"
          :class="{ active: activeTab === tab.value }"
          @click="activeTab = tab.value"
        >
          <el-icon><component :is="tab.icon" /></el-icon>
          <span>{{ tab.label }}</span>
        </button>
      </nav>

      <!-- 商店 -->
      <section v-show="activeTab === 'store'" class="panel">
        <div class="product-grid">
          <article
            v-for="product in overview.products"
            :key="product.id"
            class="product-card"
            :class="{ 'is-disabled': product.disabled }"
          >
            <div class="product-card-head">
              <h3 class="product-name">{{ productLabel(product.id, 'name') }}</h3>
              <div class="product-price">
                <el-icon><StarFilled /></el-icon>
                <span>{{ product.price }}</span>
              </div>
            </div>
            <p class="product-desc">{{ productLabel(product.id, 'description') }}</p>
            <el-button
              type="primary"
              class="product-buy-btn"
              round
              :disabled="product.disabled"
              @click="openPurchaseDialog(product)"
            >
              {{ product.disabled ? t('shop.store.purchased') : t('shop.store.buy') }}
            </el-button>
          </article>
        </div>
      </section>

      <!-- 获取 Stars -->
      <section v-show="activeTab === 'earn'" class="panel">
        <article class="earn-card">
          <div class="earn-card-head">
            <div class="earn-icon promotion-icon">
              <el-icon><Promotion /></el-icon>
            </div>
            <div class="earn-card-meta">
              <h3>{{ t('shop.earn.promotion.title') }}</h3>
              <!-- <span class="reward-pill">
                <el-icon><StarFilled /></el-icon>
                {{ t('shop.earn.promotion.rewardRange', { min: overview.promotionStarsMin, max: overview.promotionStarsMax }) }}
              </span> -->
              <el-tag type="warning" effect="plain">
                <el-icon :size="10"><StarFilled /></el-icon>
                {{ t('shop.earn.promotion.rewardRange', { min: overview.promotionStarsMin, max: overview.promotionStarsMax }) }}
              </el-tag>
            </div>
          </div>
          <!-- <p class="earn-desc">{{ t('shop.earn.promotion.desc') }}</p> -->
          <el-alert style="text-align: left;" type="info" :closable="false" class="submit-requirements">{{ t('shop.earn.promotion.desc') }}</el-alert>
          <div class="earn-actions">
            <el-button
              type="primary"
              round
              :disabled="!overview.promotionEnabled"
              @click="openSubmitDialog"
            >
              {{ t('shop.earn.promotion.submit') }}
            </el-button>
            <span v-if="!overview.promotionEnabled" class="earn-disabled-tip">
              {{ t('shop.earn.promotion.disabled') }}
            </span>
          </div>
        </article>

        <article class="earn-card" :class="{ 'earn-card-disabled': !overview.inviteEnabled }">
          <div class="earn-card-head">
            <div class="earn-icon invite-icon">
              <el-icon><User /></el-icon>
            </div>
            <div class="earn-card-meta">
              <h3>{{ t('shop.earn.invite.title') }}</h3>
              <el-tag v-if="overview.inviteEnabled" type="warning" effect="plain">
                <el-icon :size="10"><StarFilled /></el-icon>
                {{ t('shop.earn.invite.rewardHint', { inviter: overview.inviteStarsInviter, invitee: overview.inviteStarsInvitee }) }}
              </el-tag>
            </div>
          </div>
          <el-alert style="text-align: left;" type="info" :closable="false" class="submit-requirements">
            {{ t('shop.earn.invite.desc') }}
          </el-alert>
          <template v-if="overview.inviteEnabled">
            <div class="invite-code-row">
              <span class="invite-code-label">{{ t('shop.earn.invite.codeLabel') }}</span>
              <div class="invite-code-box">
                <code class="invite-code-value">{{ overview.inviteCode }}</code>
                <el-button type="primary" link @click="copyInviteCode">
                  {{ t('shop.earn.invite.copy') }}
                </el-button>
              </div>
            </div>
            <div class="invite-code-row">
              <span class="invite-code-label">{{ t('shop.earn.invite.linkLabel') }}</span>
              <div class="invite-code-box">
                <code class="invite-link-value">{{ inviteLink }}</code>
                <el-button type="primary" link @click="copyInviteLink">
                  {{ t('shop.earn.invite.copy') }}
                </el-button>
              </div>
            </div>
            <div class="invite-stats">
              <span>{{ t('shop.earn.invite.invitedCount', { count: overview.inviteCount ?? 0, stars: overview.inviteStarsEarned ?? 0 }) }}</span>
            </div>
            <div class="earn-actions">
              <el-button type="primary" round @click="openInviteRecordsDialog">
                {{ t('shop.earn.invite.viewRecords') }}
              </el-button>
            </div>
          </template>
          <div v-else class="earn-actions">
            <span class="earn-disabled-tip">{{ t('shop.earn.invite.disabled') }}</span>
          </div>
        </article>
      </section>

      <!-- 交易记录 -->
      <section v-show="activeTab === 'transactions'" class="panel">
        <div class="filter-bar">
          <el-select
            v-model="txFilter"
            :placeholder="t('shop.transactions.filterAll')"
            clearable
            class="filter-select"
            @change="fetchTransactions"
          >
            <el-option :label="t('shop.transactions.filterAll')" value="" />
            <el-option :label="t('shop.transactions.filterIncrease')" value="increase" />
            <el-option :label="t('shop.transactions.filterDecrease')" value="decrease" />
            <el-option :label="t('shop.transactions.filterOther')" value="other" />
          </el-select>
          <el-button :icon="Refresh" circle @click="fetchTransactions" />
        </div>

        <!-- 桌面表格 -->
        <el-table v-loading="txLoading" :data="transactions" class="desktop-tx-table" stripe>
          <el-table-column prop="title" :label="t('shop.transactions.title')" min-width="160" />
          <el-table-column :label="t('shop.transactions.amount')" width="130" align="center">
            <template #default="{ row }">
              <span v-if="row.amountDisplay === 'pending'" class="tx-pending">{{ t('shop.transactions.pending') }}</span>
              <el-button v-else-if="row.amountDisplay === 'rejected'" link type="danger" @click="showRejectReason(row)">
                {{ t('shop.transactions.rejected') }}<el-icon><Warning /></el-icon>
              </el-button>
              <span v-else-if="row.amountDisplay === 'increase'" class="tx-increase">+{{ row.amount }}</span>
              <span v-else-if="row.amountDisplay === 'decrease'" class="tx-decrease">-{{ row.amount }}</span>
              <span v-else>{{ row.amount }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" :label="t('shop.transactions.time')" width="220" />
        </el-table>

        <!-- 移动端卡片 -->
        <div v-loading="txLoading" class="mobile-tx-list">
          <div v-for="tx in transactions" :key="tx.id" class="tx-card">
            <div class="tx-card-top">
              <span class="tx-card-title">{{ tx.title }}</span>
              <span v-if="tx.amountDisplay === 'pending'" class="tx-pending">{{ t('shop.transactions.pending') }}</span>
              <el-button v-else-if="tx.amountDisplay === 'rejected'" link type="danger" size="small" @click="showRejectReason(tx)">
                {{ t('shop.transactions.rejected') }}<el-icon><Warning /></el-icon>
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
          <el-button v-else-if="txPage < txPages" :loading="txLoading" class="load-more-btn" round @click="loadMoreTransactions">
            {{ t('common.loadMore') }}
          </el-button>
        </div>
      </section>
    </template>

    <!-- 提交作品弹窗 -->
    <el-dialog
      v-model="submitDialogVisible"
      :title="t('shop.earn.promotion.submitTitle')"
      :width="isMobile ? '92%' : '520px'"
      destroy-on-close
    >
      <el-alert style="margin-bottom: 10px;" type="primary" effect="dark" :closable="false" show-icon>{{ t('shop.earn.promotion.desc') }}</el-alert>
      <el-alert type="info" :closable="false" center class="submit-requirements">
        <template #title>{{ t('shop.earn.promotion.requirementsTitle') }}</template>
        <ol class="requirements-list">
          <li>{{ t('shop.earn.promotion.req1') }}</li>
          <li>{{ t('shop.earn.promotion.req3') }}</li>
          <li>{{ t('shop.earn.promotion.req2') }}</li>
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
      <p class="reject-reason-text">{{ currentRejectReason }}</p>
      <template #footer>
        <el-button @click="rejectReasonVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>

    <!-- 邀请记录弹窗 -->
    <el-dialog
      v-model="inviteRecordsVisible"
      :title="t('shop.earn.invite.recordsTitle')"
      :width="isMobile ? '92%' : '560px'"
      destroy-on-close
      @closed="resetInviteRecords"
    >
      <div v-loading="inviteRecordsLoading" class="invite-records-dialog">
        <div class="invite-records-summary">
          <div class="invite-summary-item">
            <span class="invite-summary-label">{{ t('shop.earn.invite.totalInvited') }}</span>
            <span class="invite-summary-value">{{ inviteRecordsSummary.totalInvited }}</span>
          </div>
          <div class="invite-summary-item">
            <span class="invite-summary-label">{{ t('shop.earn.invite.totalStarsEarned') }}</span>
            <span class="invite-summary-value stars-value">
              <el-icon><StarFilled /></el-icon>
              {{ inviteRecordsSummary.totalStarsEarned }}
            </span>
          </div>
        </div>
        <el-timeline v-if="inviteRecords.length > 0" class="invite-timeline">
          <el-timeline-item
            v-for="record in inviteRecords"
            :key="record.id"
            :timestamp="record.invitedAt"
            placement="top"
          >
            <div class="invite-timeline-card">
              <span class="invite-timeline-user">{{ t('shop.earn.invite.inviteUserLabel') }}{{ record.inviteeUsername }}</span>
              <span class="invite-timeline-stars tx-increase">
                Stars +{{ record.starsEarned }}
              </span>
            </div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else-if="!inviteRecordsLoading" :description="t('shop.earn.invite.recordsEmpty')" />
        <div v-if="inviteRecordsPage < inviteRecordsPages" class="invite-load-more">
          <el-button class="load-more-btn" :loading="inviteRecordsLoadingMore" @click="loadMoreInviteRecords">
            {{ t('common.loadMore') }}
          </el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 购买域名额度 -->
    <el-dialog v-model="quotaDialogVisible" :title="activeProductTitle" :width="isMobile ? '92%' : '480px'" destroy-on-close>
      <h2>{{ t('shop.store.quotaTitle') }}</h2>
      <el-form label-position="top">
        <div class="domain-quota-info">
          <p>{{ t('shop.store.quotaCurrentLimit', { limit: overview?.domainLimit ?? 0 }) }}，{{ t('shop.store.quotaRegisteredCount', { count: overview?.domainCount ?? 0 }) }}</p>
        </div>
        <el-form-item :label="t('shop.store.quotaQuantity')">
          <el-input-number v-model="quotaQuantity" :min="1" :max="50" style="width: 100%" />
        </el-form-item>
        <p class="purchase-summary">{{ t('shop.store.quotaSummary', { cost: quotaCost, quantity: quotaQuantity }) }}</p>
        <el-checkbox v-model="quotaConfirmed">{{ t('shop.store.confirmLabel') }}</el-checkbox>
      </el-form>
      <template #footer>
        <el-button style="margin-right: 8px;" @click="quotaDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-tooltip :disabled="!quotaInsufficientStars" :content="t('shop.store.insufficientStars')" placement="top">
          <span class="purchase-btn-wrapper">
            <el-button type="primary" :loading="purchaseLoading" :disabled="!quotaConfirmed || quotaInsufficientStars" @click="submitQuotaPurchase">
              {{ t('shop.store.confirmPurchase') }}
            </el-button>
          </span>
        </el-tooltip>
      </template>
    </el-dialog>

    <!-- 域名提前续期 -->
    <el-dialog v-model="renewDialogVisible" :title="activeProductTitle" :width="isMobile ? '92%' : '480px'" destroy-on-close>
      <h2>{{ t('shop.store.renewTitle') }}</h2>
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
        <el-button style="margin-right: 8px;" @click="renewDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-tooltip :disabled="!renewInsufficientStars" :content="t('shop.store.insufficientStars')" placement="top">
          <span class="purchase-btn-wrapper">
            <el-button type="primary" :loading="purchaseLoading" :disabled="!renewConfirmed || renewSelectedIds.length === 0 || renewInsufficientStars" @click="submitRenewPurchase">
              {{ t('shop.store.confirmPurchase') }}
            </el-button>
          </span>
        </el-tooltip>
      </template>
    </el-dialog>

    <!-- 解锁自助验证 -->
    <el-dialog v-model="unlockDialogVisible" :title="activeProductTitle" :width="isMobile ? '92%' : '480px'" destroy-on-close>
      <h2>{{ t('shop.store.unlockTitle') }}</h2>
      <p class="purchase-summary">{{ t('shop.store.unlockSummary', { cost: unlockCost }) }}</p>
      <el-checkbox v-model="unlockConfirmed">{{ t('shop.store.confirmLabel') }}</el-checkbox>
      <template #footer>
        <el-button style="margin-right: 8px;" @click="unlockDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-tooltip :disabled="!unlockInsufficientStars" :content="t('shop.store.insufficientStars')" placement="top">
          <span class="purchase-btn-wrapper">
            <el-button type="primary" :loading="purchaseLoading" :disabled="!unlockConfirmed || unlockInsufficientStars" @click="submitUnlockPurchase">
              {{ t('shop.store.confirmPurchase') }}
            </el-button>
          </span>
        </el-tooltip>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  StarFilled,
  Refresh,
  Goods,
  Present,
  Tickets,
  Promotion,
  User
} from '@element-plus/icons-vue'
import {
  getShopOverview,
  getShopTransactions,
  getShopRenewableDomains,
  submitPromotionWork,
  purchaseDomainQuota,
  purchaseDomainRenew,
  purchaseSelfVerificationUnlock,
  getInviteRecords,
  type ShopOverview,
  type ShopProduct,
  type ShopRenewableDomain,
  type StarTransaction,
  type InviteRecord
} from '@/api/shop'
import Turnstile from '@/components/Turnstile.vue'

const { t } = useI18n()

const featureChecked = ref(false)
const overview = ref<ShopOverview | null>(null)
const activeTab = ref<'store' | 'earn' | 'transactions'>('store')

const tabs = computed(() => [
  { value: 'store' as const, label: t('shop.tabs.store'), icon: Goods },
  { value: 'earn' as const, label: t('shop.tabs.earn'), icon: Present },
  { value: 'transactions' as const, label: t('shop.tabs.transactions'), icon: Tickets }
])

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
    overview.value = { stars: 0, starsSpent: 0, shopEnabled: false, promotionEnabled: false, promotionStarsMin: 5, promotionStarsMax: 20, inviteEnabled: false, inviteCount: 0, products: [] }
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
    txTotal.value = Number(res.total) || 0
    txPages.value = res.pages
  } finally {
    txLoading.value = false
  }
}

function loadMoreTransactions() {
  txPage.value++
  fetchTransactions()
}

// 邀请记录
const inviteRecordsVisible = ref(false)
const inviteRecordsLoading = ref(false)
const inviteRecordsLoadingMore = ref(false)
const inviteRecords = ref<InviteRecord[]>([])
const inviteRecordsPage = ref(1)
const inviteRecordsPages = ref(0)
const inviteRecordsSummary = reactive({ totalInvited: 0, totalStarsEarned: 0 })
const inviteRecordsSize = 10

async function fetchInviteRecords(append = false) {
  if (append) {
    inviteRecordsLoadingMore.value = true
  } else {
    inviteRecordsLoading.value = true
  }
  try {
    const res = await getInviteRecords({ page: inviteRecordsPage.value, size: inviteRecordsSize })
    inviteRecordsSummary.totalInvited = res.totalInvited
    inviteRecordsSummary.totalStarsEarned = res.totalStarsEarned
    inviteRecordsPages.value = res.pages
    if (append) {
      inviteRecords.value = [...inviteRecords.value, ...res.records]
    } else {
      inviteRecords.value = res.records
    }
  } finally {
    inviteRecordsLoading.value = false
    inviteRecordsLoadingMore.value = false
  }
}

function openInviteRecordsDialog() {
  inviteRecordsPage.value = 1
  inviteRecords.value = []
  inviteRecordsVisible.value = true
  fetchInviteRecords()
}

function loadMoreInviteRecords() {
  if (inviteRecordsPage.value >= inviteRecordsPages.value) return
  inviteRecordsPage.value++
  fetchInviteRecords(true)
}

function resetInviteRecords() {
  inviteRecordsPage.value = 1
  inviteRecords.value = []
  inviteRecordsPages.value = 0
  inviteRecordsSummary.totalInvited = 0
  inviteRecordsSummary.totalStarsEarned = 0
}

async function copyInviteCode() {
  const code = overview.value?.inviteCode
  if (!code) return
  try {
    await navigator.clipboard.writeText(code)
    ElMessage.success(t('shop.earn.invite.copySuccess'))
  } catch {
    ElMessage.error(t('shop.earn.invite.copyFailed'))
  }
}

async function copyInviteLink() {
  const link = inviteLink.value
  if (!link) return
  try {
    await navigator.clipboard.writeText(link)
    ElMessage.success(t('shop.earn.invite.copyLinkSuccess'))
  } catch {
    ElMessage.error(t('shop.earn.invite.copyFailed'))
  }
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

const activeProductTitle = computed(() =>
  activeProduct.value ? productLabel(activeProduct.value.id, 'name') : ''
)

const quotaDialogVisible = ref(false)
const quotaQuantity = ref(1)
const quotaConfirmed = ref(false)
const quotaCost = computed(() => (activeProduct.value?.price ?? 0) * quotaQuantity.value)
const starsBalance = computed(() => overview.value?.stars ?? 0)

const inviteLink = computed(() => {
  const code = overview.value?.inviteCode
  if (!code) return ''
  return `${window.location.origin}/register?invite=${encodeURIComponent(code)}`
})
const quotaInsufficientStars = computed(() => quotaCost.value > starsBalance.value)

const renewDialogVisible = ref(false)
const renewDomainsLoading = ref(false)
const renewableDomains = ref<ShopRenewableDomain[]>([])
const renewSelectedIds = ref<number[]>([])
const renewYears = ref(1)
const renewConfirmed = ref(false)
const renewCost = computed(() => (activeProduct.value?.price ?? 0) * renewSelectedIds.value.length * renewYears.value)
const renewInsufficientStars = computed(() => renewCost.value > starsBalance.value)

const unlockDialogVisible = ref(false)
const unlockConfirmed = ref(false)
const unlockCost = computed(() => activeProduct.value?.price ?? 0)
const unlockInsufficientStars = computed(() => unlockCost.value > starsBalance.value)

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
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1100px;
  margin: 0 auto;
  padding: 4px;
}

.disabled-card {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 360px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
}

/* ============== Hero ============== */
.hero-card {
  position: relative;
  overflow: hidden;
  padding: 22px;
  border-radius: 22px;
  color: #fff;
  background:
    radial-gradient(120% 100% at 0% 0%, rgba(255, 255, 255, 0.18) 0%, transparent 50%),
    linear-gradient(135deg, #1d4ed8 0%, #2563eb 45%, #7c3aed 100%);
  box-shadow: 0 20px 55px rgba(37, 99, 235, 0.24);
}

.hero-bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 28px 28px;
  mask-image: radial-gradient(ellipse at top right, #000 0%, transparent 70%);
  -webkit-mask-image: radial-gradient(ellipse at top right, #000 0%, transparent 70%);
  pointer-events: none;
}

.hero-blur {
  position: absolute;
  border-radius: 50%;
  filter: blur(48px);
  pointer-events: none;
}

.hero-blur-a {
  top: -60px;
  right: -40px;
  width: 240px;
  height: 240px;
  background: rgba(255, 255, 255, 0.18);
}

.hero-blur-b {
  bottom: -90px;
  left: 10%;
  width: 220px;
  height: 220px;
  background: rgba(168, 85, 247, 0.32);
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 40px;
  justify-content: center;
}

.hero-stat {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.hero-stat-label {
  font-size: 13px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.78);
  letter-spacing: 0.4px;
  text-transform: uppercase;
}

.hero-stat-value {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: center; 
}

.hero-stat-icon {
  font-size: 30px;
  color: #fcd34d;
  filter: drop-shadow(0 4px 10px rgba(252, 211, 77, 0.5));
}

.hero-stat-number {
  font-size: 38px;
  font-weight: 800;
  line-height: 1;
  letter-spacing: -1px;
  font-family: 'title', inherit;
}

.hero-stat-number.muted {
  color: rgba(255, 255, 255, 0.86);
  font-size: 32px;
}

.hero-stat-divider {
  width: 1px;
  height: 56px;
  background: linear-gradient(180deg, transparent, rgba(255, 255, 255, 0.34), transparent);
}

/* ============== Tabs ============== */
.tab-bar {
  display: inline-flex;
  align-self: flex-start;
  gap: 4px;
  padding: 5px;
  border-radius: 14px;
  background: #f1f5f9;
  border: 1px solid #e5e7eb;
  flex-wrap: wrap;
}

.tab-bar-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: #64748b;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.tab-bar-item:hover {
  color: #2563eb;
}

.tab-bar-item.active {
  background: #fff;
  color: #2563eb;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.06);
}

.tab-bar-item .el-icon {
  font-size: 16px;
}

/* ============== Panel ============== */
.panel {
  display: block;
}

/* ============== Store Products ============== */
.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.product-card {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 22px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.product-card:hover {
  border-color: #bfdbfe;
  box-shadow: 0 16px 38px rgba(37, 99, 235, 0.1);
  transform: translateY(-2px);
}

.product-card.is-disabled {
  opacity: 0.7;
}

.product-card.is-disabled:hover {
  border-color: #e5e7eb;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
  transform: none;
}

.product-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.product-price {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  color: #b45309;
  font-size: 20px;
  font-weight: 600;
}

.product-price .el-icon {
  font-size: 20px;
  color: #f59e0b;
  top: -1px;
}

.product-name {
  margin: 0;
  flex: 1;
  min-width: 0;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: -0.2px;
  text-align: left;
}

.product-desc {
  margin: 0;
  flex: 1;
  font-size: 13px;
  color: #64748b;
  line-height: 1.7;
  text-align: left;
}

.product-buy-btn {
  width: 100%;
  margin-top: 4px;
}

/* ============== Earn ============== */
.earn-card {
  padding: 24px 26px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
  margin-bottom: 14px;
}

.earn-card:last-child {
  margin-bottom: 0;
}

.earn-card-soon {
  background: linear-gradient(180deg, #fff, #f8fafc);
  opacity: 0.85;
}

.earn-card-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
}

.earn-icon {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  font-size: 22px;
  flex-shrink: 0;
}

.promotion-icon {
  color: #2563eb;
  background: #eff6ff;
}

.invite-icon {
  color: #64748b;
  background: #f1f5f9;
}

.earn-card-meta {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.earn-card-meta h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.reward-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border-radius: 999px;
  background: linear-gradient(135deg, #fef3c7, #fde68a);
  color: #b45309;
  font-size: 12px;
  font-weight: 600;
}

.reward-pill .el-icon {
  font-size: 12px;
}

.coming-pill {
  padding: 3px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 12px;
  font-weight: 600;
}

.earn-desc {
  margin: 0 0 18px;
  font-size: 13px;
  color: #64748b;
  line-height: 1.75;
  text-align: left;
}

.earn-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.earn-disabled-tip {
  font-size: 12px;
  color: #f59e0b;
}

.earn-card-disabled {
  opacity: 0.92;
}

.invite-code-row {
  margin-bottom: 14px;
  text-align: left;
}

.invite-code-label {
  display: block;
  font-size: 13px;
  color: #64748b;
  margin-bottom: 6px;
}

.invite-code-box {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding: 10px 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
}

.invite-code-value {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 0.04em;
}

.invite-link-value {
  flex: 1;
  min-width: 0;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  font-weight: 500;
  color: #334155;
  word-break: break-all;
  text-align: left;
}

.invite-stats {
  margin-bottom: 14px;
  text-align: left;
  font-size: 13px;
  color: #475569;
  font-weight: 500;
}

.invite-records-dialog {
  min-height: 120px;
}

.invite-records-summary {
  display: flex;
  gap: 24px;
  margin-bottom: 20px;
  padding: 14px 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #f0f9ff, #e0f2fe);
  border: 1px solid #bae6fd;
  justify-content: center;
}

.invite-summary-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.invite-summary-label {
  font-size: 12px;
  color: #64748b;
}

.invite-summary-value {
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
}

.invite-summary-value.stars-value {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #b45309;
}

.invite-timeline {
  padding-left: 4px;
  text-align: left;
}

.invite-timeline-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 4px 0;
}

.invite-timeline-user {
  font-weight: 600;
  color: #0f172a;
}

.invite-timeline-stars {
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.invite-load-more {
  margin-top: 16px;
}

/* ============== Transactions ============== */
.filter-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
  align-items: center;
}

.filter-select {
  width: 180px;
}

.desktop-tx-table {
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #e5e7eb;
}

.desktop-tx-table :deep(.el-table__header) th {
  background: #f8fafc;
  color: #475569;
  font-weight: 600;
}

.tx-pending {
  color: #f59e0b;
  font-size: 13px;
  font-weight: 500;
}

.tx-increase {
  color: #16a34a;
  font-weight: 700;
}

.tx-decrease {
  color: #dc2626;
  font-weight: 700;
}

.mobile-tx-list {
  display: none;
  flex-direction: column;
  gap: 10px;
}

.tx-card {
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 14px 16px;
  background: #fff;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.03);
}

.tx-card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.tx-card-title {
  font-weight: 600;
  font-size: 14px;
  color: #0f172a;
}

.tx-card-time {
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
  text-align: left;
}

.pagination-container {
  margin-top: 18px;
  display: flex;
  justify-content: center;
}

.load-more-btn {
  width: 100%;
}

/* ============== Dialogs ============== */
.submit-requirements {
  margin-bottom: 16px;
  border-radius: 12px;
}

.requirements-list {
  margin: 8px 0 0;
  padding-left: 20px;
  font-size: 13px;
  line-height: 1.85;
  color: #475569;
}

.requirements-list li {
  text-align: left;
}

.submit-form {
  margin-top: 8px;
}

.purchase-summary {
  margin: 12px 0;
  padding: 14px 16px;
  background: linear-gradient(135deg, #eff6ff, #ede9fe);
  border: 1px solid #dbeafe;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.65;
  color: #1e3a8a;
  font-weight: 500;
}

.domain-quota-info {
  margin-bottom: 4px;
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
}

.domain-quota-info p {
  margin: 0;
  font-size: 14px;
  line-height: 1.8;
  color: #475569;
}

.domain-quota-info p + p {
  margin-top: 2px;
}

.empty-tip {
  margin: 8px 0 0;
  font-size: 13px;
  color: #94a3b8;
}

.purchase-btn-wrapper {
  display: inline-block;
}

.reject-reason-text {
  margin: 0;
  padding: 12px 14px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 10px;
  color: #991b1b;
  line-height: 1.7;
  font-size: 14px;
}

/* ============== Responsive ============== */
@media (max-width: 768px) {
  .shop-page {
    gap: 14px;
  }

  .hero-card {
    padding: 24px 22px;
  }

  .hero-content {
    gap: 22px;
  }

  .hero-stat-number {
    font-size: 30px;
  }

  .hero-stat-number.muted {
    font-size: 24px;
  }

  .hero-stat-icon {
    font-size: 24px;
  }

  .hero-stat-divider {
    height: 44px;
  }

  .tab-bar {
    width: 100%;
    align-self: stretch;
    justify-content: center;
  }

  .tab-bar-item {
    flex: 1;
    justify-content: center;
    padding: 8px 12px;
    font-size: 13px;
  }

  .desktop-tx-table {
    display: none;
  }

  .mobile-tx-list {
    display: flex;
  }

  .filter-select {
    flex: 1;
    width: auto;
  }

  .earn-card {
    padding: 20px;
  }
}

@media (min-width: 690px) and (max-width: 767px) {
  .product-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 689px) {
  .product-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 420px) {
  .hero-card {
    padding: 22px 18px;
  }

  .hero-content {
    gap: 16px;
  }

  .hero-stat-number {
    font-size: 26px;
  }

  .hero-stat-number.muted {
    font-size: 22px;
  }
}

@media (max-width: 600px) {
  :deep(.el-dialog) {
    width: 90%;
  }
}

</style>

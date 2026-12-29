<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Coin, StarFilled } from '@element-plus/icons-vue'
import { getShopOverview, type ShopOverview } from '@/api/shop'
import UserAccountSummarySkeleton from './UserAccountSummarySkeleton.vue'

const router = useRouter()
const { t } = useI18n()

const loading = ref(false)
const accountOverview = ref<ShopOverview | null>(null)

const domainLimit = computed(() => accountOverview.value?.domainLimit ?? 0)
const domainRegistered = computed(() => accountOverview.value?.domainCount ?? 0)
const domainRemaining = computed(() => Math.max(0, domainLimit.value - domainRegistered.value))
const starsBalance = computed(() => accountOverview.value?.stars ?? 0)

const domainUsagePercent = computed(() => {
  if (domainLimit.value <= 0) return 0
  return Math.min(100, Math.round((domainRegistered.value / domainLimit.value) * 100))
})

const domainUsageTone = computed(() => {
  if (domainUsagePercent.value >= 90) return 'is-critical'
  if (domainUsagePercent.value >= 70) return 'is-warning'
  return 'is-healthy'
})

const fetchAccountData = async () => {
  loading.value = true
  try {
    const overview = await getShopOverview().catch(() => null)
    if (overview) {
      accountOverview.value = overview
    }
  } catch (error) {
    console.error('Failed to fetch account summary data', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchAccountData()
})
</script>

<template>
  <UserAccountSummarySkeleton v-if="loading" class="account-panel" />
  <el-card v-else shadow="hover" class="account-panel">
    <template #header>
      <div class="card-header">
        <div class="header-title">
          <span class="header-icon" aria-hidden="true">
            <el-icon><Coin /></el-icon>
          </span>
          <span>{{ t('dashboard.sidebar.accountInfo') }}</span>
        </div>
      </div>
    </template>
    <div class="account-summary">
      <div class="domain-quota-card" :class="domainUsageTone">
        <span class="domain-quota-bg-icon" aria-hidden="true">
          <svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
            <path d="M512 85.333333a426.666667 426.666667 0 1 0 426.666667 426.666667A426.666667 426.666667 0 0 0 512 85.333333z m0 819.2a392.533333 392.533333 0 1 1 392.533333-392.533333 392.533333 392.533333 0 0 1-392.533333 392.533333z" fill="currentColor" />
            <path d="M781.141333 375.466667a17.066667 17.066667 0 0 0 15.36 9.386666 17.066667 17.066667 0 0 0 7.68-1.706666 17.066667 17.066667 0 0 0 7.509334-23.04 350.72 350.72 0 0 0-18.944-32.597334 17.066667 17.066667 0 1 0-28.501334 18.773334 280.405333 280.405333 0 0 1 16.896 29.184zM830.805333 525.141333a17.066667 17.066667 0 0 0-18.602666 15.36 273.066667 273.066667 0 0 1-5.12 34.133334 17.066667 17.066667 0 0 0 13.312 20.138666h3.413333a17.066667 17.066667 0 0 0 17.066667-13.653333 334.165333 334.165333 0 0 0 5.632-37.376 17.066667 17.066667 0 0 0-15.701334-18.602667zM721.066667 294.741333a17.066667 17.066667 0 0 0 11.776 4.778667 17.066667 17.066667 0 0 0 12.288-5.290667 17.066667 17.066667 0 0 0 0-24.064A300.373333 300.373333 0 0 0 716.8 245.589333 17.066667 17.066667 0 1 0 695.296 273.066667c8.874667 6.485333 17.578667 13.824 25.770667 21.674666zM804.693333 439.466667a278.698667 278.698667 0 0 1 6.314667 33.28 17.066667 17.066667 0 0 0 17.066667 14.848h2.218666a17.066667 17.066667 0 0 0 14.677334-19.114667 336.896 336.896 0 0 0-6.826667-37.034667 17.066667 17.066667 0 0 0-20.650667-12.458666 17.066667 17.066667 0 0 0-12.8 20.48zM605.696 225.450667a262.656 262.656 0 0 1 31.573333 12.288 18.090667 18.090667 0 0 0 7.168 1.536 17.066667 17.066667 0 0 0 15.530667-9.898667 17.066667 17.066667 0 0 0-8.533333-22.698667 293.546667 293.546667 0 0 0-35.157334-13.653333 17.066667 17.066667 0 0 0-21.504 10.752 17.066667 17.066667 0 0 0 10.922667 21.674667zM793.770667 643.754667a17.066667 17.066667 0 0 0-15.36 9.557333 295.253333 295.253333 0 0 1-42.666667 60.586667 249.856 249.856 0 0 0 3.413333-64.170667 368.981333 368.981333 0 0 0-8.704-60.245333l51.2-29.184a17.066667 17.066667 0 1 0-17.066666-29.696l-42.496 24.576a597.333333 597.333333 0 0 0-48.64-116.394667l72.362666-41.813333a17.066667 17.066667 0 0 0-17.066666-29.525334L655.872 409.6A601.770667 601.770667 0 0 0 580.266667 308.906667l42.154666-24.405334a17.066667 17.066667 0 0 0-17.066666-29.525333l-51.2 29.013333a412.672 412.672 0 0 0-47.786667-37.717333 260.949333 260.949333 0 0 0-57.856-28.842667 299.008 299.008 0 0 1 63.488-6.997333h11.264a17.066667 17.066667 0 0 0 17.066667-17.066667 17.066667 17.066667 0 0 0-17.066667-17.066666h-12.458667a335.701333 335.701333 0 1 0 297.984 492.544 16.042667 16.042667 0 0 0 2.048-8.021334 17.066667 17.066667 0 0 0-17.066666-17.066666z m-102.4-70.997334L597.333333 626.688l-62.464-108.373333 108.032-62.464a569.173333 569.173333 0 0 1 48.469334 116.906666z m-185.685334-37.376l62.634667 108.373334-93.354667 53.76A576.341333 576.341333 0 0 1 397.653333 597.333333z m-125.098666 32.768a572.416 572.416 0 0 1-47.786667-116.906666l93.866667-53.930667 62.464 108.373333zM626.346667 426.666667l-108.032 62.293333-62.634667-108.714667 93.354667-53.930666A568.832 568.832 0 0 1 626.346667 426.666667zM397.141333 242.005333a170.666667 170.666667 0 0 1 90.282667 32.768 358.4 358.4 0 0 1 35.669333 27.136l-84.48 48.810667-61.44-106.325333a84.138667 84.138667 0 0 1 19.968-2.389334z m-49.493333 19.626667L409.6 367.786667l-85.333333 48.64c-12.458667-68.437333-5.461333-126.293333 23.381333-154.794667z m-59.562667 49.152a316.757333 316.757333 0 0 0 5.12 123.904l-81.066666 46.762667a299.008 299.008 0 0 1 75.946666-170.666667z m-77.141333 210.773333l91.136-52.565333a609.962667 609.962667 0 0 0 48.981333 116.224l-108.032 62.293333a300.373333 300.373333 0 0 1-32.085333-125.952z m49.152 155.648L368.128 614.4A599.381333 599.381333 0 0 0 443.733333 715.264L353.28 768a304.64 304.64 0 0 1-93.184-90.794667z m251.904 136.533334a298.837333 298.837333 0 0 1-123.392-26.794667l81.066667-46.592a314.88 314.88 0 0 0 105.301333 66.56 296.618667 296.618667 0 0 1-62.976 6.656z m-10.752-91.648l84.138667-48.64 61.269333 106.154666c-39.253333 10.410667-92.672-11.605333-145.408-57.685333z m174.933333 40.448L614.4 656.213333l85.333333-48.810666a347.989333 347.989333 0 0 1 5.802667 44.373333c2.56 49.834667-7.850667 88.746667-29.354667 110.592z" fill="currentColor" />
          </svg>
        </span>
        <div class="domain-quota-top">
          <span class="domain-quota-label">
            <el-icon class="domain-quota-label-icon"><Orange /></el-icon>
            {{ t('dashboard.sidebar.domainQuota') }}
          </span>
          <div
            class="domain-quota-ratio"
            :aria-label="`${domainRegistered}/${domainLimit}`"
          >
            <span class="domain-quota-used">{{ domainRegistered }}</span>
            <span class="domain-quota-separator">/</span>
            <span class="domain-quota-total">{{ domainLimit }}</span>
          </div>
        </div>
        <div
          class="domain-quota-progress"
          role="progressbar"
          :aria-valuenow="domainRegistered"
          :aria-valuemin="0"
          :aria-valuemax="domainLimit"
          :aria-label="t('dashboard.sidebar.domainQuota')"
        >
          <div
            class="domain-quota-progress-fill"
            :style="{ width: `${domainUsagePercent}%` }"
          />
        </div>
        <p class="domain-quota-meta">
          <span class="domain-quota-remaining">
            {{ t('dashboard.sidebar.domainRemaining', { count: domainRemaining }) }}
          </span>
          <span class="domain-quota-percent">{{ domainUsagePercent }}%</span>
        </p>
      </div>

      <button
        type="button"
        class="stars-card"
        @click="router.push('/user/shop')"
      >
        <span class="stars-card-label">
          <span class="stars-card-icon" aria-hidden="true">
            <el-icon><StarFilled /></el-icon>
          </span>
          {{ t('dashboard.sidebar.starsBalance') }}
        </span>
        <span class="stars-card-value">- {{ starsBalance }} -</span>
      </button>
    </div>
  </el-card>
</template>

<style scoped>
.account-panel {
  border-radius: 20px;
  border: 1px solid rgba(226, 232, 240, 0.86);
  background:
    linear-gradient(145deg, rgba(255, 255, 255, 0.94), rgba(236, 245, 255, 0.72)),
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.12), transparent 55%);
  box-shadow: 0 16px 38px rgba(15, 23, 42, 0.06);
  overflow: hidden;
}

.account-panel :deep(.el-card__header) {
  border-bottom: 1px solid rgba(226, 232, 240, 0.82);
  background: linear-gradient(90deg, rgba(248, 250, 252, 0.92), rgba(255, 255, 255, 0.76));
  padding: 14px 16px;
}

.account-panel :deep(.el-card__body) {
  padding: 14px 16px 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: #0f172a;
}

.header-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 8px;
  background: rgba(59, 130, 246, 0.1);
  color: #3b82f6;
}

.header-icon .el-icon {
  font-size: 15px;
}

.account-summary {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.domain-quota-card {
  position: relative;
  padding: 16px;
  border-radius: 18px;
  border: 1px solid rgba(64, 158, 255, 0.18);
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(236, 245, 255, 0.82)),
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.12), transparent 58%);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72);
  overflow: hidden;
}

.domain-quota-bg-icon {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 96px;
  height: 96px;
  color: #3598ff;
  opacity: 0.14;
  pointer-events: none;
  z-index: 0;
}

.domain-quota-bg-icon svg {
  display: block;
  width: 100%;
  height: 100%;
}

.domain-quota-card.is-warning .domain-quota-bg-icon {
  color: #e6a23c;
  opacity: 0.12;
}

.domain-quota-card.is-critical .domain-quota-bg-icon {
  color: #f56c6c;
  opacity: 0.12;
}

.domain-quota-top,
.domain-quota-progress,
.domain-quota-meta {
  position: relative;
  z-index: 1;
}

.domain-quota-card.is-warning {
  border-color: rgba(230, 162, 60, 0.28);
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(255, 247, 237, 0.82)),
    radial-gradient(circle at top right, rgba(230, 162, 60, 0.12), transparent 58%);
}

.domain-quota-card.is-critical {
  border-color: rgba(245, 108, 108, 0.28);
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(254, 242, 242, 0.82)),
    radial-gradient(circle at top right, rgba(245, 108, 108, 0.12), transparent 58%);
}

.domain-quota-top {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.domain-quota-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 700;
  color: #475569;
  line-height: 1.3;
}

.domain-quota-label-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: #409eff;
}

.domain-quota-ratio {
  display: flex;
  align-items: baseline;
  gap: 2px;
  font-family: 'title', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  line-height: 1;
}

.domain-quota-used {
  font-size: 30px;
  font-weight: 800;
  color: #409eff;
  font-variant-numeric: tabular-nums;
}

.domain-quota-card.is-warning .domain-quota-used {
  color: #e6a23c;
}

.domain-quota-card.is-critical .domain-quota-used {
  color: #f56c6c;
}

.domain-quota-separator {
  font-size: 22px;
  font-weight: 700;
  color: #94a3b8;
}

.domain-quota-total {
  font-size: 20px;
  font-weight: 700;
  color: #64748b;
  font-variant-numeric: tabular-nums;
}

.domain-quota-progress {
  height: 8px;
  border-radius: 999px;
  background: rgba(226, 232, 240, 0.92);
  overflow: hidden;
}

.domain-quota-progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #409eff, #66b1ff);
  transition: width 0.25s ease;
}

.domain-quota-card.is-warning .domain-quota-progress-fill {
  background: linear-gradient(90deg, #e6a23c, #f3c56b);
}

.domain-quota-card.is-critical .domain-quota-progress-fill {
  background: linear-gradient(90deg, #f56c6c, #f89898);
}

.domain-quota-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.4;
}

.domain-quota-remaining {
  color: #64748b;
}

.domain-quota-percent {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(64, 158, 255, 0.1);
  color: #2563eb;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.domain-quota-card.is-warning .domain-quota-percent {
  background: rgba(230, 162, 60, 0.12);
  color: #b45309;
}

.domain-quota-card.is-critical .domain-quota-percent {
  background: rgba(245, 108, 108, 0.12);
  color: #dc2626;
}

.stars-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  padding: 14px 16px;
  border-radius: 16px;
  border: 1px solid rgba(168, 85, 247, 0.18);
  background: linear-gradient(135deg, rgba(250, 245, 255, 0.96), rgba(243, 232, 255, 0.72));
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.stars-card:hover {
  border-color: rgba(168, 85, 247, 0.34);
  box-shadow: 0 10px 24px rgba(168, 85, 247, 0.12);
  transform: translateY(-1px);
}

.stars-card:focus-visible {
  outline: 2px solid rgba(168, 85, 247, 0.45);
  outline-offset: 2px;
}

.stars-card-label {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
}

.stars-card-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 10px;
  background:
    linear-gradient(145deg, rgba(253, 230, 138, 0.55), rgba(251, 191, 36, 0.22)),
    rgba(168, 85, 247, 0.08);
  color: #f59e0b;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.65);
  transition: transform 0.2s cubic-bezier(0.16, 1, 0.3, 1), background 0.2s ease;
}

.stars-card-icon .el-icon {
  font-size: 16px;
}

.stars-card:hover .stars-card-icon {
  transform: scale(1.04);
  background:
    linear-gradient(145deg, rgba(253, 230, 138, 0.7), rgba(251, 191, 36, 0.3)),
    rgba(168, 85, 247, 0.1);
}

.stars-card:active .stars-card-icon {
  transform: scale(0.96);
}

.stars-card-value {
  font-size: 24px;
  font-weight: 800;
  line-height: 1;
  color: #a855f7;
  font-family: 'title';
  font-variant-numeric: tabular-nums;
}

@media (prefers-reduced-motion: reduce) {
  .domain-quota-progress-fill,
  .stars-card,
  .stars-card:hover,
  .stars-card-icon,
  .stars-card:hover .stars-card-icon,
  .stars-card:active .stars-card-icon {
    transition: none;
    transform: none;
  }
}
</style>

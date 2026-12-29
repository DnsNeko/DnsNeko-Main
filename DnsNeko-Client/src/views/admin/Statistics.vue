<template>
  <div class="statistics-page">
    <div class="page-header">
      <div class="header-content">
        <h1>统计图表と数据大盘</h1>
        <p>系统运行状态与业务数据全景看板</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadStatistics" :icon="RefreshRight" round>
        刷新数据
      </el-button>
    </div>

    <!-- Top KPI Cards -->
    <section class="kpi-grid" aria-label="核心指标概览">
      <article
        v-for="kpi in kpiCards"
        :key="kpi.title"
        class="kpi-card"
        :class="[`kpi-card--${kpi.type}`, { 'is-loading': loading && !statistics }]"
        :style="{ '--kpi-accent': kpi.accent }"
      >
        <div class="kpi-card__ambient" aria-hidden="true" />
        <div class="kpi-card__body">
          <header class="kpi-card__head">
            <div class="kpi-card__icon" aria-hidden="true">
              <el-icon><component :is="kpi.icon" /></el-icon>
            </div>
            <span class="kpi-card__label">{{ kpi.title }}</span>
          </header>

          <p class="kpi-card__value" :aria-label="`${kpi.title} ${formatKpiValue(kpi.value)}`">
            <span v-if="loading && !statistics" class="kpi-card__value-skeleton" aria-hidden="true" />
            <template v-else>{{ formatKpiValue(kpi.value) }}</template>
          </p>

          <ul class="kpi-card__metrics">
            <li
              v-for="sub in kpi.subs"
              :key="sub.label"
              class="kpi-metric"
              :class="{
                'is-danger': sub.isDanger,
                'is-warning': sub.isWarning,
                'is-success': sub.isSuccess
              }"
            >
              <span class="kpi-metric__label">{{ sub.label }}</span>
              <span class="kpi-metric__value">{{ sub.value }}</span>
            </li>
          </ul>
        </div>
      </article>
    </section>

    <!-- Main Trend Chart -->
    <el-card shadow="never" class="chart-item chart-trend mb-20 border-radius-xl">
      <div ref="trendRef" class="chart-content-tall"></div>
    </el-card>

    <!-- Detailed Charts Grid -->
    <div class="chart-grid">
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="userStatusRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="userRestrictionRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="subdomainStatusRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="rootDomainRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="dnsRecordTypeRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="dnsSyncRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="ticketStatusRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="ticketPriorityRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="messageTypeRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="reviewTaskRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="scanResultRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="transferRef" class="chart-content"></div></el-card>
      <el-card shadow="never" class="chart-item border-radius-xl"><div ref="loginRef" class="chart-content"></div></el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  User, Connection, Warning, Service, RefreshRight
} from '@element-plus/icons-vue'
import {
  getAdminStatistics,
  type AdminStatistics,
  type StatisticsNameValueItem,
  type StatisticsTrendItem
} from '@/api/admin-dashboard'

const loading = ref(false)
const statistics = ref<AdminStatistics | null>(null)

const userStatusRef = ref<HTMLDivElement>()
const userRestrictionRef = ref<HTMLDivElement>()
const subdomainStatusRef = ref<HTMLDivElement>()
const rootDomainRef = ref<HTMLDivElement>()
const dnsRecordTypeRef = ref<HTMLDivElement>()
const dnsSyncRef = ref<HTMLDivElement>()
const ticketStatusRef = ref<HTMLDivElement>()
const ticketPriorityRef = ref<HTMLDivElement>()
const messageTypeRef = ref<HTMLDivElement>()
const reviewTaskRef = ref<HTMLDivElement>()
const scanResultRef = ref<HTMLDivElement>()
const transferRef = ref<HTMLDivElement>()
const loginRef = ref<HTMLDivElement>()
const trendRef = ref<HTMLDivElement>()

const chartMap = new Map<HTMLElement, echarts.ECharts>()

// 现代化的专业调色板
const CHART_COLORS = ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899', '#06b6d4', '#f97316', '#6366f1', '#14b8a6']

const emptyStatistics: AdminStatistics = {
  overview: {
    totalUsers: 0,
    twoFactorEnabledUsers: 0,
    restrictedUsers: 0,
    totalSubdomains: 0,
    expiringSoonSubdomains: 0,
    totalDnsRecords: 0,
    enabledDnsRecords: 0,
    totalRootDomains: 0,
    enabledRootDomains: 0,
    totalTickets: 0,
    urgentTickets: 0,
    totalMessages: 0,
    publishedMessages: 0,
    totalContentReviewTasks: 0,
    pendingContentReviewTasks: 0,
    totalContentScanRecords: 0,
    unhandledRiskScans: 0,
    totalAbuseReports: 0,
    totalTransfers: 0,
    activeTransfers: 0,
    totalLoginLogs: 0,
    failedLoginCount: 0,
    unreadUserMessages: 0
  },
  userStatusDistribution: [],
  userRestrictionDistribution: [],
  subdomainStatusDistribution: [],
  rootDomainProviderDistribution: [],
  rootDomainTypeDistribution: [],
  dnsRecordTypeDistribution: [],
  dnsRecordSyncDistribution: [],
  ticketStatusDistribution: [],
  ticketPriorityDistribution: [],
  messageTypeDistribution: [],
  contentReviewTaskStatusDistribution: [],
  contentScanResultDistribution: [],
  domainTransferStatusDistribution: [],
  loginResultDistribution: [],
  userRegistrationTrend: [],
  subdomainCreationTrend: [],
  ticketCreationTrend: [],
  contentScanTrend: []
}

const currentStatistics = computed(() => statistics.value ?? emptyStatistics)

interface KpiSubItem {
  label: string
  value: number
  isWarning?: boolean
  isDanger?: boolean
  isSuccess?: boolean
}

type KpiCardType = 'primary' | 'success' | 'danger' | 'warning'

interface KpiCard {
  title: string
  value: number
  icon: typeof User
  type: KpiCardType
  accent: string
  subs: KpiSubItem[]
}

function formatKpiValue(value: number) {
  return value.toLocaleString('zh-CN')
}

const kpiCards = computed<KpiCard[]>(() => {
  const o = currentStatistics.value.overview
  return [
    {
      title: '用户总数',
      value: o.totalUsers,
      icon: User,
      type: 'primary',
      accent: '#2563eb',
      subs: [
        { label: '2FA 启用', value: o.twoFactorEnabledUsers },
        { label: '受限用户', value: o.restrictedUsers, isWarning: o.restrictedUsers > 0 }
      ]
    },
    {
      title: '活跃子域名',
      value: o.totalSubdomains,
      icon: Connection,
      type: 'success',
      accent: '#059669',
      subs: [
        { label: '根域名', value: o.totalRootDomains },
        { label: '临近过期', value: o.expiringSoonSubdomains, isWarning: o.expiringSoonSubdomains > 0 },
        { label: '有效解析', value: o.enabledDnsRecords }
      ]
    },
    {
      title: '安全与风控',
      value: o.totalContentReviewTasks + o.totalContentScanRecords,
      icon: Warning,
      type: 'danger',
      accent: '#dc2626',
      subs: [
        { label: '待审任务', value: o.pendingContentReviewTasks, isWarning: o.pendingContentReviewTasks > 0 },
        { label: '未处理风险', value: o.unhandledRiskScans, isDanger: o.unhandledRiskScans > 0 },
        { label: '登录失败', value: o.failedLoginCount, isDanger: o.failedLoginCount > 0 }
      ]
    },
    {
      title: '工单与服务',
      value: o.totalTickets,
      icon: Service,
      type: 'warning',
      accent: '#d97706',
      subs: [
        { label: '举报记录', value: o.totalAbuseReports },
        { label: '紧急工单', value: o.urgentTickets, isDanger: o.urgentTickets > 0 },
        { label: '未读消息', value: o.unreadUserMessages }
      ]
    }
  ]
})

function initChart(el?: HTMLDivElement | null) {
  if (!el) return null
  const cached = chartMap.get(el)
  if (cached) return cached
  const chart = echarts.init(el)
  chartMap.set(el, chart)
  return chart
}

function pieOption(title: string, data: StatisticsNameValueItem[]) {
  return {
    title: { text: title, left: 16, top: 16, textStyle: { fontSize: 16, fontWeight: 600, color: '#1e293b' } },
    color: CHART_COLORS,
    tooltip: { 
      trigger: 'item',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e2e8f0',
      textStyle: { color: '#0f172a' },
      borderRadius: 8,
      boxShadow: '0 4px 6px -1px rgba(0, 0, 0, 0.1)'
    },
    legend: { bottom: 16, left: 'center', itemWidth: 10, itemHeight: 10, textStyle: { color: '#64748b' } },
    series: [
      {
        type: 'pie',
        radius: ['40%', '60%'],
        center: ['50%', '55%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%', color: '#475569', fontWeight: 500 },
        data
      }
    ]
  }
}

function barOption(title: string, data: StatisticsNameValueItem[], color = '#3b82f6') {
  return {
    title: { text: title, left: 16, top: 16, textStyle: { fontSize: 16, fontWeight: 600, color: '#1e293b' } },
    tooltip: { 
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e2e8f0',
      textStyle: { color: '#0f172a' },
      borderRadius: 8
    },
    grid: { left: 48, right: 24, top: 64, bottom: 48 },
    xAxis: {
      type: 'category',
      axisLabel: { interval: 0, rotate: data.length > 5 ? 25 : 0, color: '#64748b' },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      data: data.map(item => item.name)
    },
    yAxis: { 
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#64748b' }
    },
    series: [
      {
        type: 'bar',
        barWidth: '35%',
        itemStyle: { color, borderRadius: [4, 4, 0, 0] },
        data: data.map(item => item.value)
      }
    ]
  }
}

function stackedTrendOption(title: string, trends: Array<{ name: string; data: StatisticsTrendItem[]; color: string }>) {
  const dates = trends[0]?.data.map(item => item.date) ?? []
  return {
    title: { text: title, left: 24, top: 20, textStyle: { fontSize: 18, fontWeight: 600, color: '#1e293b' } },
    tooltip: { 
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e2e8f0',
      textStyle: { color: '#0f172a' },
      borderRadius: 8,
      padding: [12, 16]
    },
    legend: { top: 24, right: 24, itemWidth: 12, itemHeight: 12, icon: 'circle', textStyle: { color: '#64748b' } },
    grid: { left: 56, right: 40, top: 80, bottom: 40 },
    xAxis: { 
      type: 'category', 
      boundaryGap: false, 
      data: dates,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', margin: 12 }
    },
    yAxis: { 
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#64748b' }
    },
    series: trends.map(item => ({
      name: item.name,
      type: 'line',
      smooth: 0.4,
      symbol: 'circle',
      symbolSize: 6,
      showSymbol: false,
      lineStyle: { width: 3, color: item.color },
      itemStyle: { color: item.color },
      areaStyle: { 
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: item.color + '40' }, // 25% opacity
          { offset: 1, color: item.color + '00' }  // 0% opacity
        ])
      },
      data: item.data.map(point => point.value)
    }))
  }
}

function renderCharts() {
  const data = currentStatistics.value

  initChart(trendRef.value)?.setOption(stackedTrendOption('业务增长趋势 (近14天)', [
    { name: '用户注册', data: data.userRegistrationTrend, color: '#3b82f6' },
    { name: '子域名创建', data: data.subdomainCreationTrend, color: '#10b981' },
    { name: '工单创建', data: data.ticketCreationTrend, color: '#f59e0b' },
    { name: '内容扫描', data: data.contentScanTrend, color: '#ef4444' }
  ]))

  initChart(userStatusRef.value)?.setOption(pieOption('用户状态分布', data.userStatusDistribution))
  initChart(userRestrictionRef.value)?.setOption(barOption('用户限制分布', data.userRestrictionDistribution, '#ef4444'))
  initChart(subdomainStatusRef.value)?.setOption(pieOption('子域名状态分布', data.subdomainStatusDistribution))
  
  // Combine provider and type for Root Domain
  const rootDomainData = [...data.rootDomainProviderDistribution, ...data.rootDomainTypeDistribution]
  initChart(rootDomainRef.value)?.setOption(barOption('根域名提供商与类型', rootDomainData, '#10b981'))
  
  initChart(dnsRecordTypeRef.value)?.setOption(barOption('DNS记录类型分布', data.dnsRecordTypeDistribution, '#8b5cf6'))
  initChart(dnsSyncRef.value)?.setOption(pieOption('DNS同步状态', data.dnsRecordSyncDistribution))
  initChart(ticketStatusRef.value)?.setOption(pieOption('工单状态分布', data.ticketStatusDistribution))
  initChart(ticketPriorityRef.value)?.setOption(barOption('工单优先级分布', data.ticketPriorityDistribution, '#f59e0b'))
  initChart(messageTypeRef.value)?.setOption(barOption('消息类型分布', data.messageTypeDistribution, '#06b6d4'))
  initChart(reviewTaskRef.value)?.setOption(pieOption('内容审查任务状态', data.contentReviewTaskStatusDistribution))
  initChart(scanResultRef.value)?.setOption(barOption('内容扫描结果分布', data.contentScanResultDistribution, '#ef4444'))
  initChart(transferRef.value)?.setOption(pieOption('域名转移状态', data.domainTransferStatusDistribution))
  initChart(loginRef.value)?.setOption(pieOption('登录结果分布', data.loginResultDistribution))
}

async function loadStatistics() {
  loading.value = true
  try {
    statistics.value = await getAdminStatistics()
    await nextTick()
    renderCharts()
  } catch (_error) {
    ElMessage.error('加载后台数据统计失败')
  } finally {
    loading.value = false
  }
}

function handleResize() {
  chartMap.forEach(chart => chart.resize())
}

onMounted(() => {
  loadStatistics()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartMap.forEach(chart => chart.dispose())
  chartMap.clear()
})
</script>

<style scoped>
.statistics-page {
  display: flex;
  flex-direction: column;
  padding: 8px;
}

.mb-20 {
  margin-bottom: 20px;
}

.border-radius-xl {
  border-radius: 16px;
  overflow: hidden;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 32px;
  margin-bottom: 24px;
  border-radius: 20px;
  background: linear-gradient(135deg, #1e40af 0%, #3b82f6 100%);
  color: #fff;
  box-shadow: 0 10px 25px -5px rgba(59, 130, 246, 0.4);
}

.header-content h1 {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #fff;
  text-align: left;
}

.header-content p {
  margin: 0;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.85);
}

/* KPI Cards */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 24px;
}

.kpi-card {
  --kpi-accent: #2563eb;
  position: relative;
  isolation: isolate;
  min-height: 196px;
  border-radius: 20px;
  border: 1px solid color-mix(in srgb, var(--kpi-accent) 14%, #e2e8f0);
  background:
    linear-gradient(155deg, rgba(255, 255, 255, 0.98) 0%, rgba(248, 250, 252, 0.92) 100%);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.9) inset,
    0 14px 34px color-mix(in srgb, var(--kpi-accent) 10%, transparent);
  overflow: hidden;
  transition:
    transform 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    box-shadow 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    border-color 0.28s ease;
}

.kpi-card::after {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.035;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 256 256' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

.kpi-card:hover {
  /* transform: translateY(-3px); */
  border-color: color-mix(in srgb, var(--kpi-accent) 28%, #e2e8f0);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.95) inset,
    0 22px 44px color-mix(in srgb, var(--kpi-accent) 16%, transparent);
}

.kpi-card__ambient {
  position: absolute;
  top: -36px;
  right: -28px;
  width: 132px;
  height: 132px;
  border-radius: 50%;
  background: radial-gradient(circle, color-mix(in srgb, var(--kpi-accent) 22%, transparent) 0%, transparent 68%);
  pointer-events: none;
  z-index: 0;
}

.kpi-card__body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px 20px 18px;
}

.kpi-card__head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.kpi-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  color: var(--kpi-accent);
  background: color-mix(in srgb, var(--kpi-accent) 11%, white);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.85) inset,
    0 8px 18px color-mix(in srgb, var(--kpi-accent) 14%, transparent);
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}

.kpi-card__icon .el-icon {
  font-size: 22px;
}

.kpi-card:hover .kpi-card__icon {
  transform: scale(1.06);
}

.kpi-card__label {
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: #64748b;
  text-wrap: balance;
}

.kpi-card__value {
  margin: 0 0 auto;
  padding: 2px 0 18px;
  font-size: clamp(2rem, 2.6vw, 2.35rem);
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.03em;
  color: #0f172a;
  font-variant-numeric: tabular-nums;
  font-feature-settings: 'tnum' 1;
}

.kpi-card__value-skeleton {
  display: block;
  width: 56%;
  height: 2.1rem;
  border-radius: 10px;
  background: linear-gradient(90deg, #e2e8f0 0%, #f1f5f9 45%, #e2e8f0 100%);
  background-size: 200% 100%;
  animation: kpi-shimmer 1.4s ease-in-out infinite;
}

.kpi-card.is-loading .kpi-metric__value {
  color: transparent;
  position: relative;
}

.kpi-card.is-loading .kpi-metric__value::after {
  content: '';
  position: absolute;
  inset: 2px 0;
  border-radius: 6px;
  background: linear-gradient(90deg, #e2e8f0 0%, #f1f5f9 45%, #e2e8f0 100%);
  background-size: 200% 100%;
  animation: kpi-shimmer 1.4s ease-in-out infinite;
}

@keyframes kpi-shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

.kpi-card__metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 0;
  padding: 14px 0 0;
  list-style: none;
  border-top: 1px solid color-mix(in srgb, var(--kpi-accent) 10%, #e2e8f0);
}

.kpi-metric {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(248, 250, 252, 0.92);
  border: 1px solid rgba(226, 232, 240, 0.9);
}

.kpi-metric__label {
  font-size: 12px;
  font-weight: 500;
  color: #64748b;
  white-space: nowrap;
}

.kpi-metric__value {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  font-variant-numeric: tabular-nums;
  font-feature-settings: 'tnum' 1;
}

.kpi-metric.is-warning {
  border-color: color-mix(in srgb, #d97706 24%, #e2e8f0);
  background: color-mix(in srgb, #d97706 7%, white);
}

.kpi-metric.is-warning .kpi-metric__value {
  color: #b45309;
}

.kpi-metric.is-danger {
  border-color: color-mix(in srgb, #dc2626 24%, #e2e8f0);
  background: color-mix(in srgb, #dc2626 7%, white);
}

.kpi-metric.is-danger .kpi-metric__value {
  color: #b91c1c;
}

.kpi-metric.is-success {
  border-color: color-mix(in srgb, #059669 24%, #e2e8f0);
  background: color-mix(in srgb, #059669 7%, white);
}

.kpi-metric.is-success .kpi-metric__value {
  color: #047857;
}

/* Charts */
.chart-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 20px;
}

.chart-item {
  border: none;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.03);
}

.chart-content {
  height: 340px;
  width: 100%;
}

.chart-content-tall {
  height: 400px;
  width: 100%;
}

@media (max-width: 1200px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    padding: 20px;
  }

  .kpi-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }

  .kpi-card__body {
    padding: 18px 16px 16px;
  }
  
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>


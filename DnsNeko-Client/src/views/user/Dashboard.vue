<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed, nextTick } from 'vue'
import { useUserStore } from '@/store/user'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { 
  Connection, 
  Message, 
  Timer,
  Warning,
  ArrowRight,
  Menu,
  Plus,
  Star,
  Service,
  Document,
  Postcard,
  ScaleToOriginal,
  MostlyCloudy
} from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getPublicConfig } from '@/api/common'
import {
  getDashboardDnsAnalytics,
  getDashboardDnsAnalyticsDomains,
  getDashboardStats,
  type DashboardMessage,
  type DashboardDomain,
  type DnsAnalyticsDomain,
  type DnsAnalyticsVO
} from '@/api/dashboard.ts'
import UserPageWithSidebar from '@/components/user/UserPageWithSidebar.vue'
import UserAccountSummary from '@/components/user/UserAccountSummary.vue'
import DashboardSkeleton from '@/components/user/DashboardSkeleton.vue'
import { isAdvancedDomain } from '@/utils/domain-tier'

const router = useRouter()
const userStore = useUserStore()
const userInfo = userStore.userInfo
const { t } = useI18n()

const loading = ref(true)

const getAvatarUrl = (avatarName?: string) => {
  if (!avatarName) return ''
  return `/api/common/avatars/${avatarName}`
}

const getAvatarColor = (username?: string) => {
  if (!username) return '#409EFF'
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#626aef']
  let hash = 0
  for (let i = 0; i < username.length; i++) {
    hash = username.charCodeAt(i) + ((hash << 5) - hash)
  }
  return colors[Math.abs(hash) % colors.length]
}

const getGreeting = () => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 17) return '下午好'
  if (hour < 19) return '傍晚好'
  return '晚上好'
}

const formatLoginLocation = (location?: string) => {
  const unknownText = t('domain.statusText.unknown')
  if (!location) return unknownText
  const parts = location
    .split('|')
    .map(part => part.trim())
    .filter(Boolean)
  if (parts.length === 0) return unknownText
  const detail = parts[parts.length - 1]
  if (detail && detail !== unknownText && detail !== '未知') return detail
  return parts.find(part => part !== unknownText && part !== '未知') || unknownText
}

// Data
interface DashboardStat {
  title: string
  value: number
  icon: any
  color: string
  type: 'primary' | 'success' | 'warning' | 'danger' | 'info'
}

// Reactive data for stats values
const statsValues = ref({
  domainCount: 0,
  dnsRecordCount: 0,
  unreadMessageCount: 0,
  pendingTicketCount: 0
})

const stats = computed<DashboardStat[]>(() => [
  { title: t('dashboard.totalDomains'), value: statsValues.value.domainCount, icon: MostlyCloudy, color: '#409EFF', type: 'primary' },
  { title: t('dashboard.dnsRecords'), value: statsValues.value.dnsRecordCount, icon: ScaleToOriginal, color: '#67C23A', type: 'success' },
  { title: t('dashboard.unreadMessages'), value: statsValues.value.unreadMessageCount, icon: Message, color: '#E6A23C', type: 'warning' },
  { title: t('dashboard.openTickets'), value: statsValues.value.pendingTicketCount, icon: Warning, color: '#F56C6C', type: 'danger' },
])

const quickActions = computed(() => [
  { title: t('dashboard.Domains'), icon: MostlyCloudy, path: '/user/domain/list', color: '#3b82f6' },
  { title: t('dashboard.applyDomain'), icon: Postcard, path: '/user/domain/apply', color: '#a855f7' },
  { title: t('dashboard.transferDomain'), icon: Connection, path: '/user/domain/transfer', color: '#10b981' },
  { title: t('menu.message'), icon: Message, path: '/user/message', color: '#ec4899' },

  { title: t('menu.article'), icon: Document, path: '/user/article', color: '#06b6d4' },
  { title: t('menu.ticket'), icon: Service, path: '/user/ticket', color: '#f97316' }
])

const recentMessages = ref<DashboardMessage[]>([])
const recentVisits = ref<DashboardDomain[]>([])
const displayedRecentVisits = computed(() => recentVisits.value.slice(0, 3))
const announcements = ref<DashboardMessage[]>([])
const hasScrollNotice = ref(false)
let scrollNoticeObserver: MutationObserver | null = null
const analyticsLoading = ref(false)
const analyticsDomains = ref<DnsAnalyticsDomain[]>([])
const selectedAnalyticsDomainId = ref<string>()
const selectedAnalyticsDays = ref(7)
const dnsAnalytics = ref<DnsAnalyticsVO | null>(null)
const dnsQueryStatsEnabled = ref(false)
const analyticsChartRef = ref<HTMLDivElement>()
let analyticsChart: echarts.ECharts | null = null

const analyticsDayOptions = computed(() => [
  { label: t('dashboard.dnsAnalyticsLast24Hours'), value: 1 },
  { label: t('dashboard.dnsAnalyticsLast7Days'), value: 7 },
  { label: t('dashboard.dnsAnalyticsLast30Days'), value: 30 }
])

const selectedAnalyticsDomain = computed(() => {
  return analyticsDomains.value.find(item => item.id === selectedAnalyticsDomainId.value)
})

// Login info
const lastLoginInfo = computed(() => ({
  time: userInfo?.lastLoginTime || t('domain.detail.none'),
  ip: userInfo?.lastLoginIp || t('domain.statusText.unknown'),
  location: formatLoginLocation(userInfo?.lastLoginLocation)
}))

const formatMessageTime = (timeStr?: string) => {
  if (!timeStr) return '-'
  const date = new Date(timeStr.replace('T', ' '))
  const now = new Date()
  
  const isToday = date.toDateString() === now.toDateString()
  const isSameYear = date.getFullYear() === now.getFullYear()
  
  const pad = (num: number) => num.toString().padStart(2, '0')
  const hour = pad(date.getHours())
  const minute = pad(date.getMinutes())
  const month = pad(date.getMonth() + 1)
  const day = pad(date.getDate())
  
  if (isToday) {
    return `${hour}:${minute}`
  }
  
  if (isSameYear) {
    return `${month}-${day} ${hour}:${minute}`
  }
  
  return `${date.getFullYear()}-${month}-${day}`
}

const getMessageTypeName = (type: string | undefined) => {
  if (!type) return ''
  if (type === '公告' || type === 'announcement') return t('message.type.announcement')
  if (type === '系统通知' || type === 'system') return t('message.type.system')
  if (type === '审核结果' || type === 'audit') return t('message.type.audit')
  return type
}

const getRemainingDaysValue = (expireTime?: string) => {
  if (!expireTime) return null
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

const getRemainingDaysText = (expireTime?: string) => {
  if (!expireTime) return t('domain.detail.permanent')
  const days = getRemainingDaysValue(expireTime)
  if (days === null) return t('domain.detail.permanent')
  return days <= 0 ? t('domain.statusText.expired') : days + ' days' // Ensure i18n for days or just the number
}

const getRemainingType = (expireTime?: string) => {
  if (!expireTime) return 'info'
  const days = getRemainingDaysValue(expireTime)
  if (typeof days !== 'number') return 'info'
  
  if (days > 50) return 'success'
  if (days > 15) return 'warning'
  return 'danger'
}

const formatStatValue = (value: number) => {
  return value > 99 ? '99+' : String(value)
}

const formatAnalyticsDate = (date: string) => {
  if (date.includes(' ')) {
    const parts = date.split(' ')
    return parts[1]?.slice(0, 5) || date
  }
  const parts = date.split('-')
  return parts.length === 3 ? `${parts[1]}-${parts[2]}` : date
}

const renderAnalyticsChart = () => {
  if (!analyticsChartRef.value) return
  if (!analyticsChart) {
    analyticsChart = echarts.init(analyticsChartRef.value)
  }
  const points = dnsAnalytics.value?.points || []
  analyticsChart.setOption({
    grid: { top: 24, right: 20, bottom: 28, left: 48 },
    graphic: points.length === 0 ? {
      type: 'text',
      left: 'center',
      top: 'middle',
      style: {
        text: selectedAnalyticsDomain.value?.supported === false
          ? t('dashboard.dnsAnalyticsUnsupported')
          : t('dashboard.dnsAnalyticsNoData'),
        fill: '#94a3b8',
        fontSize: 14,
        fontWeight: 500
      }
    } : undefined,
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 23, 42, 0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff' },
      formatter: (params: any) => {
        const item = Array.isArray(params) ? params[0] : params
        return `${item.axisValue}<br/>${t('dashboard.dnsQueryCount')}: ${item.data}`
      }
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map(item => formatAnalyticsDate(item.date)),
      axisLine: { lineStyle: { color: '#d0d7e2' } },
      axisTick: { show: false },
      axisLabel: { color: '#64748b' }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: 'rgba(148, 163, 184, 0.18)' } },
      axisLabel: { color: '#64748b' }
    },
    series: [
      {
        name: t('dashboard.dnsQueryCount'),
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: points.map(item => item.value),
        lineStyle: { width: 4, color: '#409eff' },
        itemStyle: { color: '#409eff', borderColor: '#ffffff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64, 158, 255, 0.30)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.02)' }
          ])
        }
      }
    ]
  }, true)
}

const fetchDnsAnalytics = async (subdomainId?: string) => {
  const domain = analyticsDomains.value.find(item => item.id === subdomainId)
  if (!subdomainId || domain?.supported === false) {
    dnsAnalytics.value = null
    await nextTick()
    renderAnalyticsChart()
    return
  }
  analyticsLoading.value = true
  try {
    dnsAnalytics.value = await getDashboardDnsAnalytics(subdomainId, selectedAnalyticsDays.value)
    await nextTick()
    renderAnalyticsChart()
  } catch (error) {
    console.error('Failed to fetch DNS analytics', error)
  } finally {
    analyticsLoading.value = false
  }
}

const fetchPublicConfig = async () => {
  try {
    const config = await getPublicConfig()
    dnsQueryStatsEnabled.value = config.frontend_dns_query_stats_enabled === 'true'
  } catch (error) {
    console.error('Failed to fetch public config', error)
  }
}

const fetchAnalyticsDomains = async () => {
  if (!dnsQueryStatsEnabled.value) {
    dnsAnalytics.value = null
    await nextTick()
    renderAnalyticsChart()
    return
  }

  try {
    analyticsDomains.value = await getDashboardDnsAnalyticsDomains()
    const firstSupportedDomain = analyticsDomains.value.find(item => item.supported !== false)
    if (firstSupportedDomain) {
      selectedAnalyticsDomainId.value = firstSupportedDomain.id
      await fetchDnsAnalytics(selectedAnalyticsDomainId.value)
    } else {
      selectedAnalyticsDomainId.value = analyticsDomains.value[0]?.id
      await nextTick()
      renderAnalyticsChart()
    }
  } catch (error) {
    console.error('Failed to fetch DNS analytics domains', error)
    await nextTick()
    renderAnalyticsChart()
  }
}

const handleAnalyticsDomainChange = () => {
  if (!dnsQueryStatsEnabled.value) {
    return
  }
  fetchDnsAnalytics(selectedAnalyticsDomainId.value)
}

const selectAnalyticsDays = (days: number) => {
  if (selectedAnalyticsDays.value === days) return
  selectedAnalyticsDays.value = days
  fetchDnsAnalytics(selectedAnalyticsDomainId.value)
}

const resizeAnalyticsChart = () => {
  analyticsChart?.resize()
}

const fetchDashboardData = async () => {
  loading.value = true
  try {
    const res = await getDashboardStats()
    
    // Update stats values
    statsValues.value.domainCount = res.domainCount
    statsValues.value.dnsRecordCount = res.dnsRecordCount || 0
    statsValues.value.unreadMessageCount = res.unreadMessageCount
    statsValues.value.pendingTicketCount = res.pendingTicketCount
    
    // Update lists
    recentMessages.value = res.recentMessages
    recentVisits.value = res.recentDomains
    announcements.value = res.announcements
  } catch (error) {
    console.error('Failed to fetch dashboard data', error)
  } finally {
    loading.value = false
  }
}

const goToDomain = (id: string) => {
  router.push(`/user/domain/manage/${id}`)
}

const updateScrollNoticeState = () => {
  hasScrollNotice.value = !!document.querySelector('.scroll-notice-bar')
}

onMounted(async () => {
  await fetchPublicConfig()
  fetchDashboardData()
  if (dnsQueryStatsEnabled.value) {
    fetchAnalyticsDomains()
  }
  window.addEventListener('resize', resizeAnalyticsChart)
  updateScrollNoticeState()
  if (typeof MutationObserver !== 'undefined') {
    scrollNoticeObserver = new MutationObserver(() => {
      updateScrollNoticeState()
    })
    scrollNoticeObserver.observe(document.body, {
      childList: true,
      subtree: true
    })
  }
})

onUnmounted(() => {
  if (scrollNoticeObserver) {
    scrollNoticeObserver.disconnect()
    scrollNoticeObserver = null
  }
  window.removeEventListener('resize', resizeAnalyticsChart)
  analyticsChart?.dispose()
  analyticsChart = null
})
</script>

<template>
  <div class="dashboard-container" :class="{ 'with-scroll-notice': hasScrollNotice }">
    <div class="dashboard-glow glow-one"></div>
    <div class="dashboard-glow glow-two"></div>

    <UserPageWithSidebar :loading="loading">
    <DashboardSkeleton v-if="loading" />

    <template v-else>
    <!-- Top Announcement Bar -->
    <el-alert
      v-if="announcements.length > 0"
      class="mb-20"
      type="info"
      show-icon
      :closable="false"
    >
      <template #title>
        <div class="announcement-wrapper">
          <span class="announcement-tag">{{ t('dashboard.announcement') }}</span>
          <div class="announcement-content">
            {{ announcements[0].title }}
          </div>
          <el-link type="primary" class="announcement-more" @click="router.push('/user/message')">{{ t('dashboard.viewMore') }}</el-link>
        </div>
      </template>
    </el-alert>

    <!-- Welcome Section -->
    <el-card class="welcome-card mb-20" shadow="hover">
      <div class="welcome-content">
        <div class="welcome-avatar">
          <el-avatar 
            v-if="userInfo?.avatar" 
            :size="72" 
            :src="getAvatarUrl(userInfo.avatar)"
            class="user-avatar"
          />
          <el-avatar 
            v-else 
            :size="72" 
            :style="{ backgroundColor: getAvatarColor(userInfo?.username) }"
            class="user-avatar"
          >
            {{ userInfo?.username?.substring(0, 2).toUpperCase() || 'UN' }}
          </el-avatar>
        </div>
        <div class="welcome-text-container">
          <div class="welcome-header">
              <h2 style="font-family: 'title';">👋 {{ getGreeting() }}，<strong class="gradient">{{ userInfo?.username || t('common.user') }}</strong>，{{t('dashboard.welcome')}}</h2>
            <div class="user-badges">
              <el-tag size="small" type="primary" effect="light" round class="vip-tag">
                <el-icon><Star /></el-icon> DnsNeko
              </el-tag>
              <el-tag type="danger" round size="small" class="lv-tag">
                LV {{ userInfo?.registeredDays || 0 }}
              </el-tag>
              <el-tag type="warning" round size="small" class="domain-tag">
                {{ userInfo?.domainCount || 0 }} Domains
              </el-tag>
            </div>
          </div>
          <p class="login-info-row">
            <span class="info-item">
              <el-icon><Timer /></el-icon>
              {{ t('dashboard.lastLogin', { time: lastLoginInfo.time }) }}
            </span>
            <span class="separator">|</span>
            <span class="info-item">
              {{ t('dashboard.loginIp', { ip: lastLoginInfo.ip }) }}
            </span>
            <span class="separator">|</span>
            <span class="info-item">
              {{ t('profile.log.location')}}: {{ lastLoginInfo.location }}
            </span>
          </p>
          <div class="action-buttons">
            <el-button type="primary" @click="router.push('/user/domain/list')">
              <el-icon><Menu /></el-icon> {{t('dashboard.domainsList')}}
            </el-button>
            <el-button plain type="primary" @click="router.push('/user/domain/apply')">
              <el-icon><Plus /></el-icon> {{t('dashboard.goApply')}}
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- Statistics Cards -->
    <el-row id="home-row-card" :gutter="20" class="mb-20">
      <el-col :span="6" :xs="12" :sm="12" :md="6" v-for="item in stats" :key="item.title" class="stat-col">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" :style="{ backgroundColor: item.color + '20', color: item.color }">
              <component :is="item.icon" />
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ formatStatValue(item.value) }}</div>
              <el-tag :type="item.type" effect="plain" round>{{ item.title }}</el-tag>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- Quick Actions -->
    <el-row :gutter="20" class="mb-20 quick-actions-row">
      <el-col :span="4" :xs="8" :sm="8" :md="4" v-for="action in quickActions" :key="action.path" class="quick-action-col">
        <el-card shadow="hover" class="quick-action-card" @click="router.push(action.path)">
          <div class="quick-action-content">
            <el-icon :size="28" class="quick-action-icon" :style="{ '--qa-bg': action.color, '--qa-color': action.color }">
              <component :is="action.icon" />
            </el-icon>
            <span class="quick-action-title">{{ action.title }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <UserAccountSummary class="dashboard-mobile-account mb-20" />

    <el-card v-if="dnsQueryStatsEnabled" shadow="hover" class="analytics-card mb-20">
      <template #header>
        <div class="card-header analytics-header">
          <div class="header-title">
            <el-icon><MostlyCloudy /></el-icon>
            <span>{{ t('dashboard.dnsAnalyticsTitle') }}</span>
          </div>
          <div v-if="!analyticsLoading" class="analytics-controls">
            <el-select
              v-model="selectedAnalyticsDomainId"
              class="analytics-select"
              filterable
              :placeholder="t('dashboard.dnsAnalyticsSelectDomain')"
              @change="handleAnalyticsDomainChange"
            >
              <el-option
                v-for="domain in analyticsDomains"
                :key="domain.id"
                :label="domain.domain"
                :value="domain.id"
                :disabled="domain.supported === false"
              >
                <el-tooltip
                  v-if="domain.supported === false"
                  :content="t('dashboard.dnsAnalyticsUnsupported')"
                  placement="left"
                >
                  <span class="analytics-disabled-option">{{ domain.domain }}</span>
                </el-tooltip>
                <span v-else>{{ domain.domain }}</span>
              </el-option>
            </el-select>
            <div class="analytics-range-tabs">
              <button
                v-for="item in analyticsDayOptions"
                :key="item.value"
                type="button"
                class="analytics-range-tab"
                :class="{ active: selectedAnalyticsDays === item.value }"
                @click="selectAnalyticsDays(item.value)"
              >
                {{ item.label }}
              </button>
            </div>
          </div>
          <div v-else class="analytics-controls analytics-controls--skeleton" aria-hidden="true">
            <div class="analytics-sk-select user-sk__block" />
            <div class="analytics-sk-tabs">
              <div v-for="item in 3" :key="item" class="analytics-sk-tab user-sk__block" />
            </div>
          </div>
        </div>
      </template>
      <div v-if="analyticsLoading" class="analytics-chart analytics-chart--skeleton user-sk__block" aria-hidden="true" />
      <div v-else ref="analyticsChartRef" class="analytics-chart"></div>
    </el-card>

    <el-row :gutter="20">
      <!-- Recent Messages -->
      <el-col :span="12" :lg="12" :md="12" :sm="24" :xs="24" class="mb-20">
        <el-card shadow="hover" class="content-card">
          <template #header>
            <div class="card-header">
              <div class="header-title">
                <el-icon><Message /></el-icon>
                <span>{{ t('dashboard.recentMessages') }}</span>
              </div>
              <el-button link type="primary" @click="router.push('/user/message')">{{ t('dashboard.viewAll') }}</el-button>
            </div>
          </template>
          <div v-if="recentMessages.length > 0" class="recent-list">
            <div v-for="msg in recentMessages" :key="msg.id" class="recent-list-item" @click="router.push('/user/message')">
              <div class="recent-item-main">
                <span class="recent-item-title" :class="{'is-read': msg.read}">{{ msg.title }}</span>
                <div class="recent-item-tags">
                  <el-tag size="small" type="primary" effect="plain" v-if="msg.type">{{ getMessageTypeName(msg.type) }}</el-tag>
                  <el-tag size="small" type="danger" effect="plain" v-if="!msg.read">NEW</el-tag>
                </div>
              </div>
              <span class="recent-item-time">{{ formatMessageTime(msg.time) }}</span>
            </div>
          </div>
          <div v-else class="empty-placeholder">
             <el-empty :description="t('dashboard.noMessages')" :image-size="60" />
          </div>
        </el-card>
      </el-col>

      <!-- Recent Visits / Quick Access -->
      <el-col :span="12" :lg="12" :md="12" :sm="24" :xs="24" class="mb-20 my-domains">
        <el-card shadow="hover" class="content-card">
          <template #header>
            <div class="card-header">
              <div class="header-title">
                <el-icon><Connection /></el-icon>
                <span>{{ t('dashboard.myDomains') }}</span>
              </div>
              <el-button link type="primary" @click="router.push('/user/domain/list')">{{ t('dashboard.manageAll') }}</el-button>
            </div>
          </template>
          <div v-if="displayedRecentVisits.length > 0" class="recent-visits">
            <div v-for="visit in displayedRecentVisits" :key="visit.id" class="visit-item" @click="goToDomain(visit.id)">
              <div class="visit-info">
                <div class="visit-title-row">
                  <span class="visit-domain" :class="{ 'domain-name-advanced': isAdvancedDomain(visit.registerTier) }">{{ visit.domain }}</span>
                  <el-tag :type="getRemainingType(visit.expireTime)" effect="plain" size="small" class="visit-tag" v-if="visit.expireTime">{{ getRemainingDaysText(visit.expireTime) }}</el-tag>
                </div>
                <span class="visit-time">{{ t('dashboard.registeredAt', { time: visit.time }) }}</span>
              </div>
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <el-empty :description="t('dashboard.noDomains')" :image-size="60">
               <el-button type="primary" size="small" @click="router.push('/user/domain/apply')">{{ t('dashboard.goApply') }}</el-button>
            </el-empty>
          </div>
        </el-card>
      </el-col>
    </el-row>
    </template>
    </UserPageWithSidebar>
  </div>
</template>

<style scoped>
@import '@/components/user/user-skeleton.css';

.dashboard-container {
  position: relative;
  isolation: isolate;
  padding: 4px;
}

.dashboard-container::before {
  content: '';
  position: absolute;
  top: -20px;
  left: 50%;
  width: calc(100% + 40px);
  max-width: 100vw;
  height: 100%;
  transform: translateX(-50%);
  background:
    radial-gradient(circle at 12% 20%, rgba(64, 158, 255, 0.16), transparent 32%),
    radial-gradient(circle at 86% 10%, rgba(168, 85, 247, 0.14), transparent 30%),
    linear-gradient(135deg, rgba(236, 245, 255, 0.72), rgba(255, 255, 255, 0));
  border-radius: 0 0 36px 36px;
  z-index: -2;
  pointer-events: none;
}

.dashboard-container.with-scroll-notice::before {
  top: -90px;
}

.dashboard-glow {
  position: absolute;
  border-radius: 999px;
  filter: blur(10px);
  opacity: 0.5;
  pointer-events: none;
  z-index: -1;
}

.glow-one {
  top: 120px;
  right: 12%;
  width: 120px;
  height: 120px;
  background: rgba(64, 158, 255, 0.16);
}

.glow-two {
  top: 430px;
  left: 6%;
  width: 90px;
  height: 90px;
  background: rgba(245, 108, 108, 0.12);
}

.mb-20 {
  margin-bottom: 20px;
}

.dashboard-mobile-account {
  display: none;
}

@media (max-width: 500px) {
  .dashboard-mobile-account {
    display: block;
  }
}

.ml-5 {
  margin-left: 5px;
}

.text-secondary {
  color: #909399;
  font-size: 13px;
}

/* Announcement */
.announcement-wrapper {
  display: flex;
  align-items: center;
  width: 100%;
}

.announcement-tag {
  background-color: #e6a23c;
  color: white;
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 4px;
  margin-right: 10px;
}

.announcement-content {
  flex: 1;
  font-size: 14px;
}

.announcement-more {
  margin-left: 15px;
  font-size: 13px;
}

/* Welcome Card */
.welcome-card {
  color: #303133;
  border: 1px solid rgba(64, 158, 255, 0.12);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(30, 64, 175, 0.10);
}

.welcome-content {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 6px;
  min-height: 176px;
}

.welcome-avatar {
  flex-shrink: 0;
}

.user-avatar {
  background-color: #f4f4f5;
  color: #909399;
  font-size: 24px;
  font-weight: bold;
  border: 4px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 16px 34px rgba(64, 158, 255, 0.22);
}

.welcome-text-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0; /* important for flex children to truncate */
}

.welcome-header {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.welcome-header h2 {
  margin: 4px 0 0;
  font-size: 26px;
  font-weight: 800;
  color: #1f2329;
  letter-spacing: -0.5px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  color: #1677ff;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 1.8px;
  background: rgba(64, 158, 255, 0.10);
  border: 1px solid rgba(64, 158, 255, 0.16);
  border-radius: 999px;
  padding: 4px 10px;
}

.gradient {
  background-image: linear-gradient(90deg, #4b8dff 20%, #1366EC 52%, #856EFA 82%);
    color: transparent;
    -webkit-background-clip: text;
    background-clip: text;
}

.user-badges {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.vip-tag {
  border: none;
  background-color: #e6f1fc;
  color: #1677ff;
  padding: 0 10px;
}

.vip-tag .el-icon {
  margin-right: 2px;
}

.lv-tag, .domain-tag {
  border: none;
}

.login-info-row {
  margin: 0;
  font-size: 13px;
  color: #667085;
  line-height: 1.6;
  word-break: break-word;
  text-align: left;
}

.info-item {
  display: inline;
}

.info-item .el-icon {
  vertical-align: -2px;
  margin-right: 2px;
}

.separator {
  margin: 0 8px;
  color: #dee0e3;
}

.action-buttons {
  margin-top: 8px;
  display: flex;
  gap: 12px;
}

.action-buttons .el-button {
  padding: 10px 22px;
  border-radius: 999px;
  font-weight: 700;
}

.action-buttons .el-button .el-icon {
  margin-right: 4px;
}

.welcome-side-panel {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 18px;
}

.orbit-card {
  position: relative;
  width: 118px;
  height: 118px;
  border-radius: 34px;
  background: linear-gradient(145deg, rgba(64, 158, 255, 0.16), rgba(168, 85, 247, 0.12));
  border: 1px solid rgba(255, 255, 255, 0.72);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72), 0 18px 40px rgba(64, 158, 255, 0.16);
}

.orbit-core {
  position: absolute;
  inset: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 24px;
  background: #ffffff;
  color: #409eff;
  font-size: 34px;
  box-shadow: 0 12px 26px rgba(64, 158, 255, 0.18);
}

.orbit-dot {
  position: absolute;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #409eff;
  box-shadow: 0 0 0 8px rgba(64, 158, 255, 0.12);
}

.dot-a {
  top: 16px;
  right: 22px;
}

.dot-b {
  left: 20px;
  bottom: 18px;
  background: #a855f7;
  box-shadow: 0 0 0 8px rgba(168, 85, 247, 0.12);
}

.dot-c {
  right: 10px;
  bottom: 32px;
  background: #10b981;
  box-shadow: 0 0 0 8px rgba(16, 185, 129, 0.12);
}

.mini-metrics {
  display: grid;
  gap: 10px;
}

.mini-metric {
  min-width: 96px;
  padding: 12px 14px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(64, 158, 255, 0.12);
  box-shadow: 0 12px 28px rgba(30, 64, 175, 0.08);
}

.mini-metric span {
  display: block;
  color: #1d4ed8;
  font-size: 22px;
  font-weight: 800;
  line-height: 1;
}

.mini-metric small {
  display: block;
  margin-top: 6px;
  color: #64748b;
  font-size: 12px;
}

@media (max-width: 768px) {
  .welcome-avatar {
    display: none;
  }
  
  .welcome-content {
    padding: 5px;
  }

  .welcome-card :deep(.el-card__body) {
    padding: 20px;
  }

  .welcome-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .welcome-header h2 {
    font-size: 20px;
    line-height: 1.4;
  }
  
  .login-info-row {
    gap: 8px 0;
  }

  .welcome-side-panel {
    display: none;
  }
}

/* Stat Cards */
.stat-col {
  margin-bottom: 0;
}

@media (max-width: 992px) {
  .stat-col {
    margin-bottom: 20px;
  }
}

.stat-card {
  height: 100%;
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.65);
  border: 1px solid rgba(255, 255, 255, 0.62);
  border-radius: 20px;
  box-shadow: 14px 14px 34px rgba(96, 115, 159, 0.13), -12px -12px 30px rgba(255, 255, 255, 0.72), inset 0 1px 0 rgba(255, 255, 255, 0.7);
  overflow: hidden;
  transition: all 0.28s ease;
  backdrop-filter: blur(18px) saturate(145%);
  -webkit-backdrop-filter: blur(18px) saturate(145%);
}

.stat-card:hover {
  transform: translateY(-2px);
  border-color: rgba(255, 255, 255, 0.88);
  box-shadow: 18px 18px 42px rgba(53, 152, 255, 0.16), -14px -14px 34px rgba(255, 255, 255, 0.82), inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.stat-card :deep(.el-card__body) {
  width: 100%;
}

.stat-content {
  display: flex;
  align-items: center;
  padding: 10px 0;
  justify-content: center;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  margin-right: 20px;
  transition: all 0.3s;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.78), 0 12px 24px rgba(15, 23, 42, 0.08);
  backdrop-filter: blur(10px);
}

.stat-card:hover .stat-icon {
  transform: scale(1.1);
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #111827;
  line-height: 1.2;
  margin-bottom: 5px;
  font-family: 'title';

  background-image: linear-gradient(99deg, #55c8be 0%, #3a87fb 100%);
  color: transparent;
  -webkit-background-clip: text;
  background-clip: text;
}

/* Quick Actions */
.quick-actions-row {
  margin-bottom: 20px;
}

.quick-action-col {
  margin-bottom: 0;
}

.quick-action-card {
  cursor: pointer;
  height: 100%;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.62);
  background: rgba(255, 255, 255, 0.46);
  transition: all 0.3s;
  overflow: hidden;
  box-shadow: 12px 12px 30px rgba(96, 115, 159, 0.12), -10px -10px 26px rgba(255, 255, 255, 0.72), inset 0 1px 0 rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(18px) saturate(145%);
  -webkit-backdrop-filter: blur(18px) saturate(145%);
}

.quick-action-card:hover {
  transform: translateY(-2px);
  border-color: rgba(255, 255, 255, 0.88);
  box-shadow: 16px 16px 38px rgba(15, 23, 42, 0.1), -12px -12px 30px rgba(255, 255, 255, 0.82);
}

.quick-action-card :deep(.el-card__body) {
  padding: 14px 10px;
}

.quick-action-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.quick-action-icon {
  margin-bottom: 4px;
  width: 52px;
  height: 52px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  background: var(--qa-bg, rgba(64, 158, 255, 0.08));
  color: #ffffff;
  box-shadow: 0 10px 22px -8px var(--qa-bg, rgba(64, 158, 255, 0.45)),
              inset 0 1px 0 rgba(255, 255, 255, 0.35);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.quick-action-card:hover .quick-action-icon {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 14px 26px -8px var(--qa-bg, rgba(64, 158, 255, 0.55)),
              inset 0 1px 0 rgba(255, 255, 255, 0.45);
}

.quick-action-title {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
  text-align: center;
}

.analytics-card {
  border: 1px solid rgba(64, 158, 255, 0.14);
  border-radius: 24px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.86), rgba(236, 245, 255, 0.72));
  box-shadow: 0 22px 58px rgba(30, 64, 175, 0.10);
  overflow: hidden;
}

.analytics-card :deep(.el-card__header) {
  border-bottom: 1px solid rgba(64, 158, 255, 0.10);
}

.analytics-header {
  gap: 16px;
}

.analytics-controls {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.analytics-select {
  width: 280px;
  max-width: 100%;
}

.analytics-range-tabs {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 4px;
  border-radius: 14px;
  background: rgba(15, 23, 42, 0.06);
  box-shadow: inset 0 1px 2px rgba(15, 23, 42, 0.04);
}

.analytics-range-tab {
  min-width: 58px;
  height: 25px;
  padding: 0 14px;
  border: 0;
  border-radius: 11px;
  background: transparent;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;
}

.analytics-range-tab:hover {
  color: #409eff;
}

.analytics-range-tab.active {
  color: #3598ff;
  background: #ffffff;
  /* box-shadow: 0 4px 12px rgba(15, 23, 42, 0.12); */
}

.analytics-disabled-option {
  display: inline-flex;
  width: 100%;
  color: #a8abb2;
}

.analytics-chart {
  width: 100%;
  height: 300px;
}

.analytics-chart--skeleton {
  border-radius: 12px;
}

.analytics-controls--skeleton {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.analytics-sk-select {
  width: 220px;
  height: 32px;
  border-radius: 8px;
}

.analytics-sk-tabs {
  display: flex;
  gap: 8px;
}

.analytics-sk-tab {
  width: 72px;
  height: 32px;
  border-radius: 8px;
}

.highlight-row {
  align-items: stretch;
}

.highlight-card {
  height: 100%;
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px;
  border-radius: 22px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(255, 255, 255, 0.68)),
    radial-gradient(circle at right top, color-mix(in srgb, var(--highlight-color) 16%, transparent), transparent 42%);
  border: 1px solid rgba(226, 232, 240, 0.86);
  box-shadow: 0 16px 34px rgba(15, 23, 42, 0.06);
}

.highlight-icon {
  width: 46px;
  height: 46px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  color: var(--highlight-color);
  background: color-mix(in srgb, var(--highlight-color) 12%, white);
  font-size: 24px;
}

.highlight-card h3 {
  margin: 0 0 6px;
  color: #111827;
  font-size: 16px;
  font-weight: 800;
}

.highlight-card p {
  margin: 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .quick-action-col {
    margin-bottom: 10px;
  }

  .analytics-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .analytics-controls,
  .analytics-select,
  .analytics-range-tabs {
    width: 100%;
  }

  .analytics-range-tab {
    flex: 1;
  }
}

/* Content Cards */
.content-card {
  height: 100%;
  display: flex;
  flex-direction: column;
  border-radius: 22px;
  border: 1px solid rgba(226, 232, 240, 0.86);
  background: rgba(255, 255, 255, 0.86);
  box-shadow: 0 16px 38px rgba(15, 23, 42, 0.06);
  overflow: hidden;
}

.content-card :deep(.el-card__header) {
  border-bottom: 1px solid rgba(226, 232, 240, 0.82);
  background: linear-gradient(90deg, rgba(248, 250, 252, 0.92), rgba(255, 255, 255, 0.76));
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
}

.header-title {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: 800;
  color: #111827;
}

.header-title .el-icon {
  margin-right: 8px;
  color: #409EFF;
}

/* Recent Messages */
.recent-list {
  display: flex;
  flex-direction: column;
}

.recent-list-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 15px;
  border-bottom: 1px solid rgba(226, 232, 240, 0.6);
  cursor: pointer;
  transition: all 0.2s;
  gap: 10px;
}

.recent-list-item:last-child {
  border-bottom: none;
}

.recent-list-item:hover {
  background-color: #f8fafc;
}

.recent-item-main {
  display: flex;
  align-items: center;
  min-width: 0;
  flex: 1;
}

.recent-item-title {
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 8px;
}

.recent-item-title.is-read {
  color: #909399;
}

.recent-item-tags {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
  overflow: hidden; /* Hide tags if no space */
}

.recent-item-tags .el-tag {
  flex-shrink: 0;
}

.recent-item-time {
  font-size: 13px;
  color: #909399;
  flex-shrink: 0;
  white-space: nowrap;
}

/* Recent Visits */
.recent-visits {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.visit-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 15px;
  background-color: #f8fafc;
  border: 1px solid rgba(226, 232, 240, 0.78);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.2s;
  gap: 10px;
}

.visit-item:hover {
  background-color: #ecf5ff;
  transform: translateX(4px);
}

.visit-info {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.visit-title-row {
  display: flex;
  align-items: center;
  margin-bottom: 4px;
  min-width: 0;
}

.visit-domain {
  font-weight: 500;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  text-align: left;
  margin-right: 8px;
  font-family: 'title';

  background-image: linear-gradient(99deg, #4473ff 0%, #007eff 100%);
  color: transparent;
  -webkit-background-clip: text;
  background-clip: text;
}

.visit-domain.domain-name-advanced {
  background-image: none;
  color: #FE576D;
  -webkit-background-clip: unset;
  background-clip: unset;
}

.visit-tag {
  flex-shrink: 0;
}

@media (max-width: 600px) {
  .recent-item-tags,
  .visit-tag {
    display: none !important;
  }
}

.visit-time {
  font-size: 12px;
  color: #909399;
  text-align: left;
}

.empty-placeholder {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 30px 0;
}

.stat-icon > svg{
  padding: 12px;
}

@media (max-width: 600px) {
  .stat-content {
    display: flex;
    align-items: center;
    padding: 3px 0;
  }
  #home-row-card{
    margin-bottom: 5px;
  }
  .welcome-header h2 {
    font-size: 18px;
  }
}

/* @media (min-width: 1500px) {
  .stat-content {
    display: flex;
    align-items: center;
    padding: 15px 0;
  }
  .stat-icon {
    margin-right: 30px;
    height: 65px;
    width: 65px;
  }
  .stat-icon > svg {
    padding: 13px;
  }
} */

@media (max-width: 992px) {
  .quick-action-col {
    margin-bottom: 10px;
  }

  #home-row-card {
    margin-bottom: 0px;
  }
}

@media (max-width: 600px) {
  .quick-actions-row > div, #home-row-card > div{
    padding-right: 5px !important;
    padding-left: 5px !important;
  }

  .stat-col {
    margin-bottom: 10px;
  }

  .quick-actions-row, #home-row-card {
    padding: 5px;
  }

    .welcome-card {
    margin-bottom: 10px;
  }
}

.welcome-card {
  background-image:
    linear-gradient(120deg, rgba(255, 255, 255, 0.96), rgba(236, 245, 255, 0.3)),
    url(/picture/00073-42304054102.png);
  background-position: right bottom, right bottom;
  background-repeat: no-repeat;
  background-size: cover, 220px;
}

.stat-card {
  background-image:
    linear-gradient(135deg, rgba(255, 255, 255, 0.86), rgba(255, 255, 255, 0.3)),
    url(/picture/maozhua.png);
  background-position: right bottom, right bottom;
  background-repeat: no-repeat;
  background-size: cover, 74px;
}

.my-domains .content-card{
  background-image:
    linear-gradient(135deg, rgba(255, 255, 255, 0.86), rgba(255, 255, 255, 0.86)),
    url(/picture/Settings.png);
  background-position: right bottom, right bottom;
  background-repeat: no-repeat;
  background-size: cover, 150px;
}

/* @media (max-width: 990px) {
  .welcome-card {
    background-image: none;
  }
} */

@media (max-width: 550px) {
  .stat-card {
    background-image: none;
  }
}

@media (min-width: 991px) and (max-width: 1110px) {
  .quick-action-icon {
    background: none;
    height: auto;
    color: var(--qa-color);
    box-shadow: none;
  }
  .quick-action-card:hover .quick-action-icon {
    box-shadow: none;
    transform: none;
  }
}

@media (max-width: 660px) {
  .quick-action-icon {
    background: none;
    height: auto;
    color: var(--qa-color);
    box-shadow: none;
  }
  .quick-action-card:hover .quick-action-icon {
    box-shadow: none;
    transform: none;
  }
  .dashboard-container {
    padding: 0;
  }
  .welcome-text-container :deep(.el-button) {
    margin-left: 0;
  }
  .action-buttons {
    gap: 10px;
  }
  .welcome-card .welcome-content {
    padding: 0;
  }
}

/* @media (max-width: 1025px) and (min-width: 990px) {
  .stat-icon > svg {
    padding: 8px;
  }
}

@media (max-width: 400px) and (min-width: 390px) {
  .stat-icon > svg {
    padding: 8px;
  }
} */

@media (max-width: 1055px) and (min-width: 991px) {
  .stat-icon {
    margin-right: 6px;
  }
}

@media (max-width: 410px) {
  .stat-icon {
    margin-right: 6px;
  }
}

@media (max-width: 1150px) {
  .welcome-header h2 {
    font-size: 22px;
  }
}

@media (max-width: 1200px) {
  .welcome-card {
    background-image:
    linear-gradient(120deg, rgba(255, 255, 255, 0.96), rgba(236, 245, 255, 0.6)),
    url(/picture/00073-42304054102.png);
    background-position: right bottom, right bottom;
    background-repeat: no-repeat;
    background-size: cover, 220px;
  }
}

@media (max-width: 990px) {
  .welcome-card {
    background-image:
    linear-gradient(120deg, rgba(255, 255, 255, 0.96), rgba(236, 245, 255, 0.85)),
    url(/picture/00073-42304054102.png);
    background-position: right bottom, right bottom;
    background-repeat: no-repeat;
    background-size: cover, 220px;
  }
}

@media (max-width: 600px) {
  .action-buttons {
    justify-content: center;
  }
  .login-info-row {
    text-align: center;
    font-size: 10px;
  }
  .user-badges {
    margin: auto;
  }
  .welcome-header {
    align-content: center;
  }
}

@media (max-width: 992px) and (min-width: 600px) {
  .quick-action-col {
    padding-right: 15px;
    padding-left: 15px;
    margin-bottom: 20px;
  }
}

@media (max-width: 390px) {
  .action-buttons {
    flex-wrap: wrap;
    flex-direction: column;
  }
}

.stat-card::before {
  background: linear-gradient(170deg, rgba(82, 196, 214, .3), rgba(130, 200, 255, .18) 35%, transparent 60%);
  opacity: 1;
  content: '';
    position: absolute;
    left: 0;
    right: 0;
    top: 0;
    height: calc(150px * 1.5);
    opacity: 0;
    transition: opacity .3s 
ease;
    pointer-events: none;
}

.analytics-select :deep(.el-select__wrapper) {
  background-color: rgba(15, 23, 42, 0.06);
}

</style>

<template>
  <div class="dashboard-container">
    <div class="dashboard-bg"></div>
    <div ref="globeRef" class="globe-canvas"></div>
    <div v-if="globeError" class="globe-fallback">3D 地球组件初始化失败：{{ globeError }}</div>
    <div
      v-if="globeTooltip.visible"
      class="globe-tooltip pointer-events-none"
      :style="{ left: `${globeTooltip.x}px`, top: `${globeTooltip.y}px` }"
    >
      <div class="globe-tooltip-title">{{ globeTooltip.name }}</div>
      <div class="globe-tooltip-sub">DNS 解析区域聚合统计</div>
      <div class="globe-tooltip-grid">
        <div class="globe-tooltip-item">
          <span>域名数</span>
          <strong>{{ globeTooltip.domainCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>ISP 数量</span>
          <strong>{{ globeTooltip.ispCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>总计 IP</span>
          <strong>{{ globeTooltip.ipCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>> 建站</span>
          <strong>{{ globeTooltip.websiteRecordCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>> 邮件</span>
          <strong>{{ globeTooltip.mailRecordCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>> TXT</span>
          <strong>{{ globeTooltip.txtRecordCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>> NS</span>
          <strong :class="{ warning: globeTooltip.nsRecordCount > 0 }">{{ globeTooltip.nsRecordCount }}</strong>
        </div>
        <div class="globe-tooltip-item">
          <span>> 其他</span>
          <strong>{{ globeTooltip.otherRecordCount }}</strong>
        </div>
      </div>
    </div>

    <div class="dashboard-overlay pointer-events-none">
      <!-- 顶部行：统计条 + 站点 Logo -->
      <div class="top-row">
      <div class="stats-strip pointer-events-auto">
        <div class="stat-mini">
          <span class="stat-label">用户</span>
          <span class="stat-value">{{ overview.totalUsers }}</span>
          <span class="stat-meta">正常 {{ overview.normalUsers }} · 异常 {{ overview.abnormalUsers }}</span>
        </div>
        <div class="stat-mini">
          <span class="stat-label">域名</span>
          <span class="stat-value">{{ overview.totalSubdomains }}</span>
          <span class="stat-meta">正常 {{ overview.normalSubdomains }} · 异常 {{ overview.abnormalSubdomains }}</span>
        </div>
        <div class="stat-mini clickable" @click="router.push('/admin/domain/audit')">
          <span class="stat-label">待审核</span>
          <span class="stat-value danger">{{ overview.pendingAudits }}</span>
          <span class="stat-meta">点击处理</span>
        </div>
        <div class="stat-mini clickable" @click="router.push('/admin/ticket')">
          <span class="stat-label">工单</span>
          <span class="stat-value warning">{{ overview.pendingTickets }}</span>
          <span class="stat-meta">点击处理</span>
        </div>
        <div class="stat-mini">
          <span class="stat-label">DNS 记录</span>
          <span class="stat-value">{{ overview.totalDnsRecords }}</span>
          <span class="stat-meta">根域名 {{ overview.totalRootDomains }}</span>
        </div>
        <div class="stat-mini">
          <span class="stat-label">地理落点</span>
          <span class="stat-value">{{ overview.totalGeoPoints }}</span>
          <span class="stat-meta">IP {{ overview.resolvedIpCount }} · 域名 {{ overview.totalMappedDomains }}</span>
        </div>
      </div>

      <div class="logo-card pointer-events-auto" @click="router.push('/admin/dashboard')">
        <img src="/favicon.svg" alt="DnsNeko" class="logo-img" />
        <div class="logo-text">
          <span class="logo-title">DnsNeko</span>
          <span class="logo-sub">DNS解析大屏</span>
        </div>
      </div>
      </div>

      <!-- 左下角：状态 + 刷新 -->
      <div class="floating-legend bottom-left pointer-events-auto">
        <div class="legend-row">
          <el-tag :type="statusTagType" size="small">{{ statusText }}</el-tag>
          <span class="legend-text">{{ overview.latestTaskMessage || '等待更新' }}</span>
        </div>
        <div class="legend-row dim">
          <span>上次 {{ formatDateTime(overview.lastUpdatedAt) }}</span>
          <span>进度 {{ formattedProgressPercent }}%</span>
        </div>
        <el-button size="small" type="primary" :loading="refreshing" @click="triggerRefresh" class="refresh-btn">手动更新</el-button>
      </div>

      <!-- 右下角：更新日志（悬浮文字） -->
      <div class="floating-legend bottom-right pointer-events-auto">
        <div class="legend-title">
          <span>更新日志</span>
          <span class="legend-count">{{ overview.logs.length }} · 落点 {{ overview.geoPoints.length }}</span>
        </div>
        <div class="log-stream">
          <div v-for="(item, index) in overview.logs.slice(0, 8)" :key="`${index}-${item}`" class="log-line">· {{ item }}</div>
          <div v-if="!overview.logs.length" class="log-line dim">暂无日志</div>
        </div>
      </div>

      <el-progress v-if="progressPercent > 0 && progressPercent < 100" :percentage="progressPercent" :stroke-width="2" :show-text="false" class="top-progress" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import earthFlyLine from 'earth-flyline'
import {
  getAdminDashboardOverview,
  triggerAdminDashboardGeoRefresh,
  type AdminDashboardOverview,
  type DashboardGeoPoint,
  type DashboardNsHubPoint
} from '@/api/admin-dashboard'
import worldGeoJson from '@/assets/world.json'
import earthImage from '@/assets/earth.png'

const router = useRouter()
const globeRef = ref<HTMLElement>()
const globeError = ref('')
const refreshing = ref(false)
const pollTimer = ref<number>()
const globeTooltip = ref({
  visible: false,
  x: 0,
  y: 0,
  name: '',
  ipCount: 0,
  domainCount: 0,
  ispCount: 0,
  websiteRecordCount: 0,
  mailRecordCount: 0,
  txtRecordCount: 0,
  nsRecordCount: 0,
  otherRecordCount: 0
})
const overview = ref<AdminDashboardOverview>({
  totalUsers: 0,
  normalUsers: 0,
  abnormalUsers: 0,
  totalSubdomains: 0,
  normalSubdomains: 0,
  abnormalSubdomains: 0,
  totalDnsRecords: 0,
  totalRootDomains: 0,
  pendingTickets: 0,
  pendingAudits: 0,
  totalGeoPoints: 0,
  resolvedIpCount: 0,
  totalIspCount: 0,
  totalMappedDomains: 0,
  lastUpdatedAt: null,
  nextUpdatedAt: null,
  latestTaskStatus: null,
  latestTaskMessage: null,
  latestProgressPercent: 0,
  geoPoints: [],
  nsHubPoints: [],
  logs: []
})

let globeChart: any = null
let worldRegistered = false
let globeEventsBound = false

const statusText = computed(() => {
  switch (overview.value.latestTaskStatus) {
    case 1:
      return '更新中'
    case 2:
      return '已完成'
    case 3:
      return '失败'
    default:
      return '待执行'
  }
})

type CountryAggregate = {
  name: string
  ipCount: number
  domainCount: number
  ispCount: number
  websiteRecordCount: number
  mailRecordCount: number
  txtRecordCount: number
  nsRecordCount: number
  otherRecordCount: number
}

const worldFeatures = ((worldGeoJson as any)?.features || []) as any[]

const pointInRing = (lon: number, lat: number, ring: number[][]) => {
  let inside = false
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const xi = ring[i][0]
    const yi = ring[i][1]
    const xj = ring[j][0]
    const yj = ring[j][1]
    const intersect = yi > lat !== yj > lat && lon < ((xj - xi) * (lat - yi)) / (yj - yi) + xi
    if (intersect) {
      inside = !inside
    }
  }
  return inside
}

const pointInPolygon = (lon: number, lat: number, polygon: number[][][]) => {
  if (!polygon.length || !pointInRing(lon, lat, polygon[0] as number[][])) {
    return false
  }
  for (let i = 1; i < polygon.length; i++) {
    if (pointInRing(lon, lat, polygon[i] as number[][])) {
      return false
    }
  }
  return true
}

const resolveCountryNameByPoint = (lon: number, lat: number) => {
  for (const feature of worldFeatures) {
    const geometry = feature?.geometry
    if (!geometry) {
      continue
    }
    if (geometry.type === 'Polygon' && pointInPolygon(lon, lat, geometry.coordinates as number[][][])) {
      return feature?.properties?.name as string
    }
    if (geometry.type === 'MultiPolygon') {
      for (const polygon of geometry.coordinates as number[][][][]) {
        if (pointInPolygon(lon, lat, polygon)) {
          return feature?.properties?.name as string
        }
      }
    }
  }
  return ''
}

const createEmptyCountryAggregate = (name: string): CountryAggregate => ({
  name,
  ipCount: 0,
  domainCount: 0,
  ispCount: 0,
  websiteRecordCount: 0,
  mailRecordCount: 0,
  txtRecordCount: 0,
  nsRecordCount: 0,
  otherRecordCount: 0
})

const countryStatsMap = computed(() => {
  const map = new Map<string, CountryAggregate>()
  const countryIspMap = new Map<string, Set<string>>()
  for (const point of overview.value.geoPoints) {
    if (!Number.isFinite(point.lon) || !Number.isFinite(point.lat)) {
      continue
    }
    const countryName = resolveCountryNameByPoint(point.lon, point.lat) || point.country || point.name || '未知地区'
    const current = map.get(countryName) || createEmptyCountryAggregate(countryName)
    current.ipCount += point.ipCount || 0
    current.domainCount += point.domainCount || 0
    current.websiteRecordCount += point.websiteRecordCount || 0
    current.mailRecordCount += point.mailRecordCount || 0
    current.txtRecordCount += point.txtRecordCount || 0
    current.nsRecordCount += point.nsRecordCount || 0
    current.otherRecordCount += point.otherRecordCount || 0
    const ispName = point.isp?.trim()
    if (ispName && ispName !== '未知') {
      const ispSet = countryIspMap.get(countryName) || new Set<string>()
      ispSet.add(ispName)
      countryIspMap.set(countryName, ispSet)
      current.ispCount = ispSet.size
    }
    map.set(countryName, current)
  }
  return map
})

const statusTagType = computed(() => {
  switch (overview.value.latestTaskStatus) {
    case 1:
      return 'warning'
    case 2:
      return 'success'
    case 3:
      return 'danger'
    default:
      return 'info'
  }
})

const progressPercent = computed(() => {
  const value = Number(overview.value.latestProgressPercent)
  if (!Number.isFinite(value)) {
    return 0
  }
  return Math.min(Math.max(value, 0), 100)
})

const formattedProgressPercent = computed(() => progressPercent.value.toFixed(1))

const formatDateTime = (value: string | null) => {
  if (!value) {
    return '--'
  }
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

const buildFlyLineData = (points: DashboardGeoPoint[], hubs: DashboardNsHubPoint[]) => {
  if (!points.length || !hubs.length) {
    return []
  }
  const destinations = points.slice(0, 24)
  const lines: Array<{
    from: { id: string; lon: number; lat: number; name: string }
    to: { id: string; lon: number; lat: number; name: string }
    style: { pathStyle: { color: string; size: number }; flyLineStyle: { color: string; size: number; duration: number } }
  }> = []
  for (const hub of hubs) {
    if (!Number.isFinite(hub.lon) || !Number.isFinite(hub.lat)) {
      continue
    }
    for (const item of destinations) {
      if (!Number.isFinite(item.lon) || !Number.isFinite(item.lat)) {
        continue
      }
      if (hub.id === item.id) {
        continue
      }
      lines.push({
        from: {
          id: item.id,
          lon: item.lon,
          lat: item.lat,
          name: item.name
        },
        to: {
          id: hub.id,
          lon: hub.lon,
          lat: hub.lat,
          name: hub.name
        },
        style: {
          pathStyle: { color: item.nsRecordCount > 0 ? '#ffd84d' : '#cd79ff', size: 0.8 },
          flyLineStyle: { color: item.nsRecordCount > 0 ? '#ffd84d' : '#cd79ff', size: 1.6, duration: 1800 }
        }
      })
    }
  }
  return lines
}

const buildNsHubPointData = (hubs: DashboardNsHubPoint[]) => {
  return hubs
    .filter(item => Number.isFinite(item.lon) && Number.isFinite(item.lat))
    .map(item => ({
      id: item.id,
      lon: item.lon,
      lat: item.lat,
      name: item.name,
      style: { color: '#ffd84d', size: 6 }
    }))
}

const buildBarData = (points: DashboardGeoPoint[]) => {
  return points.slice(0, 30).map(item => ({
    position: { lon: item.lon, lat: item.lat },
    value: Math.max(0.35, Math.min(item.ipCount / 3, 4)),
    style: { color: '#cd79ff', width: 0.42, height: Math.max(0.35, Math.min(item.ipCount / 3, 4)) }
  }))
}

const buildPointData = (points: DashboardGeoPoint[]) => {
  return points.slice(0, 40).map(item => ({
    id: item.id,
    lon: item.lon,
    lat: item.lat,
    name: item.name,
    style: { color: item.nsRecordCount > 0 ? '#ffd84d' : '#cd79ff', size: 4 }
  }))
}

const hideGlobeTooltip = () => {
  globeTooltip.value.visible = false
}

const updateGlobeTooltip = (event: MouseEvent, mesh?: any) => {
  if (!globeRef.value || mesh?.userData?.type !== 'country') {
    hideGlobeTooltip()
    return
  }

  const rect = globeRef.value.getBoundingClientRect()
  const tooltipWidth = 280
  const tooltipHeight = 240
  const nextX = Math.min(Math.max(event.clientX - rect.left + 16, 12), Math.max(rect.width - tooltipWidth, 12))
  const nextY = Math.min(Math.max(event.clientY - rect.top + 16, 12), Math.max(rect.height - tooltipHeight, 12))
  const countryName = mesh.userData?.name || mesh.name || '未知地区'
  const stat = countryStatsMap.value.get(countryName) || createEmptyCountryAggregate(countryName)

  globeTooltip.value = {
    visible: true,
    x: nextX,
    y: nextY,
    name: countryName,
    ipCount: stat.ipCount,
    domainCount: stat.domainCount,
    ispCount: stat.ispCount,
    websiteRecordCount: stat.websiteRecordCount,
    mailRecordCount: stat.mailRecordCount,
    txtRecordCount: stat.txtRecordCount,
    nsRecordCount: stat.nsRecordCount,
    otherRecordCount: stat.otherRecordCount
  }
}

const bindGlobeEvents = () => {
  if (!globeChart || globeEventsBound) {
    return
  }

  globeChart.on('mousemove', (event: Event, mesh: any) => {
    updateGlobeTooltip(event as MouseEvent, mesh)
  })
  globeChart.on('mouseleave', () => {
    hideGlobeTooltip()
  })
  globeEventsBound = true
}

const renderGlobe = async () => {
  await nextTick()
  if (!globeRef.value) {
    return
  }
  try {
    globeError.value = ''
    if (!globeChart) {
      if (!worldRegistered) {
        earthFlyLine.registerMap('world', worldGeoJson)
        worldRegistered = true
      }
      globeChart = earthFlyLine.init({
        dom: globeRef.value,
        map: 'world',
        cameraType: 'PerspectiveCamera',
        controls: 'custom',
        autoRotate: true,
        rotateSpeed: 0.002,
        limitFps: false,
        config: {
          R: 300,
          flyLineMaxHeight: 18,
          stopRotateByHover: true,
          enableZoom: true,
          bgStyle: { color: '#040d21', opacity: 0 },
          texture: { path: earthImage, mixed: true },
          earth: {
            color: '#13162c',
            material: 'MeshPhongMaterial',
            dragConfig: {
              rotationSpeed: 1,
              inertiaFactor: 0.95,
              panSpeed: 0.2,
              disableX: false,
              disableY: false
            }
          },
          mapStyle: { areaColor: '#2e3564', lineColor: '#797eff', opacity: 1, material: 'MeshBasicMaterial' },
          spriteStyle: { color: '#797eff', size: 2.2, show: true },
          pathStyle: { color: '#cd79ff', size: 0.8, show: true },
          flyLineStyle: { color: '#cd79ff', size: 1.6, duration: 1800 },
          scatterStyle: { color: '#cd79ff', size: 4, duration: 2200 },
          barStyle: { color: '#cd79ff', width: 0.42, height: 1.2 },
          hoverRegionStyle: { areaColor: '#cd79ff', opacity: 1, show: true },
          graticuleStyle: { color: '#797eff', opacity: 0.22, show: true, lonStep: 15, latStep: 15 }
        }
      })
      bindGlobeEvents()
      globeChart.camera.position.set(0, 0, 600)
      globeChart.camera.lookAt(0, 0, 0)
      globeChart.mainContainer.rotation.set(-0.18, 0, 0, 'XYZ')
      globeChart.pitchContainer.rotation.set(0, 2.65, 0, 'XYZ')
      if ('syncRotationState' in globeChart.controls) {
        globeChart.controls.syncRotationState()
      }
    }
    bindGlobeEvents()
    globeChart.remove('flyLine', 'removeAll')
    globeChart.remove('point', 'removeAll')
    globeChart.remove('bar', 'removeAll')
    const points = overview.value.geoPoints.filter(item => Number.isFinite(item.lon) && Number.isFinite(item.lat))
    const nsHubs = (overview.value.nsHubPoints || []).filter(item => Number.isFinite(item.lon) && Number.isFinite(item.lat))
    if (points.length) {
      globeChart.addData('point', [...buildPointData(points), ...buildNsHubPointData(nsHubs)])
      if (nsHubs.length) {
        globeChart.addData('flyLine', buildFlyLineData(points, nsHubs))
      }
      globeChart.addData('bar', buildBarData(points))
    }
  } catch (error: any) {
    hideGlobeTooltip()
    globeError.value = error?.message || '未知错误'
  }
}

const fetchOverview = async () => {
  try {
    const res = await getAdminDashboardOverview()
    overview.value = res
    await renderGlobe()
  } catch (error) {
    console.error('获取仪表盘数据失败', error)
  }
}

const triggerRefresh = async () => {
  try {
    refreshing.value = true
    await triggerAdminDashboardGeoRefresh()
    ElMessage.success('已添加后台刷新任务，数据更新可能需要一些时间')
    await fetchOverview()
  } finally {
    refreshing.value = false
  }
}

const startPolling = () => {
  pollTimer.value = window.setInterval(() => {
    fetchOverview()
  }, 15000)
}

onMounted(() => {
  fetchOverview()
  startPolling()
})

onBeforeUnmount(() => {
  if (pollTimer.value) {
    window.clearInterval(pollTimer.value)
  }
  hideGlobeTooltip()
  if (globeChart?.destroy) {
    globeChart.destroy()
  } else if (globeChart?.destory) {
    globeChart.destory()
  }
})
</script>

<style scoped>
.dashboard-container {
  position: relative;
  min-height: calc(100vh - 120px);
  height: calc(100vh - 120px);
  overflow: hidden;
  border-radius: 12px;
}

.dashboard-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 20% 20%, rgba(0, 255, 246, 0.08), transparent 40%),
    radial-gradient(circle at 80% 30%, rgba(124, 77, 255, 0.12), transparent 40%),
    radial-gradient(circle at 50% 85%, rgba(10, 132, 255, 0.1), transparent 35%),
    linear-gradient(135deg, #030712 0%, #07162b 45%, #040b16 100%);
  z-index: 0;
}

.globe-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.globe-fallback {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 107, 129, 0.12);
  color: #ffd7de;
  z-index: 2;
}

.globe-tooltip {
  position: absolute;
  width: 280px;
  padding: 10px 12px;
  border-radius: 14px;
  background: rgba(4, 13, 33, 0.9);
  border: 1px solid rgba(106, 247, 255, 0.24);
  box-shadow: 0 10px 32px rgba(0, 0, 0, 0.35);
  backdrop-filter: blur(10px);
  z-index: 12;
}

.globe-tooltip-title {
  color: #ffffff;
  font-size: 14px;
  font-weight: 600;
}

.globe-tooltip-sub {
  margin-top: 4px;
  color: rgba(158, 231, 255, 0.78);
  font-size: 12px;
}

.globe-tooltip-grid {
  margin-top: 10px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.globe-tooltip-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.04);
}

.globe-tooltip-item span {
  font-size: 12px;
  color: rgba(222, 235, 255, 0.72);
}

.globe-tooltip-item strong {
  font-size: 13px;
  color: #fff;
}

.dashboard-overlay {
  position: absolute;
  inset: 0;
  z-index: 10;
  display: flex;
  flex-direction: column;
  padding: 24px;
  box-sizing: border-box;
}

.pointer-events-none {
  pointer-events: none;
}

.pointer-events-auto {
  pointer-events: auto;
}

.glass-panel {
  background: linear-gradient(180deg, rgba(10, 20, 43, 0.75), rgba(6, 14, 31, 0.65));
  border: 1px solid rgba(106, 247, 255, 0.15);
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.25), inset 0 1px 0 rgba(255, 255, 255, 0.05);
  backdrop-filter: blur(12px);
  border-radius: 20px;
}

/* 顶部行 */
.top-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  width: 100%;
}

/* 顶部极简统计条 */
.stats-strip {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  flex: 1;
  min-width: 0;
  max-width: 100%;
}

/* 站点 Logo 卡片 */
.logo-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(106, 247, 255, 0.12), rgba(124, 77, 255, 0.14));
  border: 1px solid rgba(106, 247, 255, 0.22);
  backdrop-filter: blur(10px);
  cursor: pointer;
  transition: transform 0.2s, border-color 0.2s, box-shadow 0.2s;
  flex-shrink: 0;
}

.logo-card:hover {
  /* transform: translateY(-1px); */
  border-color: rgba(106, 247, 255, 0.5);
  box-shadow: 0 8px 24px rgba(106, 247, 255, 0.18);
}

.logo-img {
  width: 40px;
  height: 40px;
  filter: drop-shadow(0 2px 6px rgba(106, 247, 255, 0.35));
}

.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.logo-title {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 1px;
}

.logo-sub {
  font-size: 11px;
  color: rgba(158, 231, 255, 0.7);
  letter-spacing: 2px;
}

.stat-mini {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 8px 14px;
  border-radius: 10px;
  background: rgba(6, 14, 31, 0.55);
  border: 1px solid rgba(106, 247, 255, 0.12);
  backdrop-filter: blur(8px);
  min-width: 96px;
  transition: transform 0.2s, border-color 0.2s;
}

.stat-mini.clickable {
  cursor: pointer;
}

.stat-mini.clickable:hover {
  transform: translateY(-1px);
  border-color: rgba(106, 247, 255, 0.35);
}

.stat-label {
  font-size: 11px;
  letter-spacing: 1px;
  color: rgba(158, 231, 255, 0.7);
}

.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  line-height: 1.1;
}

.stat-meta {
  font-size: 11px;
  color: rgba(222, 235, 255, 0.5);
}

.danger { color: #ff6b81; }
.warning { color: #ffc857; }
.clickable { cursor: pointer; }

/* 悬浮图注 */
.floating-legend {
  position: absolute;
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-width: 32vw;
  color: rgba(222, 235, 255, 0.85);
  font-size: 12px;
  /* text-shadow: 0 1px 6px rgba(0, 0, 0, 0.85); */
}

.floating-legend.bottom-left {
  left: 24px;
  bottom: 24px;
  align-items: flex-start;
}

.floating-legend.bottom-right {
  right: 24px;
  bottom: 24px;
  align-items: flex-end;
  text-align: right;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-row.dim, .log-line.dim {
  color: rgba(222, 235, 255, 0.5);
  font-size: 11px;
  gap: 12px;
}

.legend-text {
  color: rgba(222, 235, 255, 0.8);
}

.legend-title {
  display: flex;
  gap: 10px;
  align-items: baseline;
  color: #9ee7ff;
  font-size: 12px;
  letter-spacing: 1px;
}

.legend-count {
  color: rgba(222, 235, 255, 0.45);
  font-size: 11px;
}

.log-stream {
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-height: 180px;
  overflow: hidden;
}

.log-line {
  color: #9ee7ff;
  font-size: 12px;
  line-height: 1.5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 32vw;
}

.refresh-btn {
  margin-top: 4px;
}

.top-progress {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  opacity: 0.8;
}

:deep(.top-progress .el-progress-bar__outer) {
  border-radius: 0;
  background-color: transparent;
}
:deep(.top-progress .el-progress-bar__inner) {
  border-radius: 0;
}

/* 响应式：中屏 */
@media (max-width: 1024px) {
  .dashboard-overlay {
    padding: 16px;
  }
  .stat-mini {
    padding: 6px 10px;
    min-width: 80px;
  }
  .stat-value {
    font-size: 18px;
  }
  .floating-legend {
    max-width: 44vw;
  }
  .log-line {
    max-width: 44vw;
  }
}

/* 响应式：小屏 */
/* @media (max-width: 640px) {
  .dashboard-overlay {
    padding: 12px;
  }
  .stats-strip {
    gap: 6px;
  }
  .stat-mini {
    flex: 1 1 calc(50% - 6px);
    min-width: 0;
    padding: 6px 10px;
  }
  .stat-value {
    font-size: 16px;
  }
  .stat-meta {
    font-size: 10px;
  }
  .floating-legend {
    position: static;
    max-width: 100%;
    margin-top: 10px;
    text-align: left !important;
    align-items: flex-start !important;
  }
  .floating-legend.bottom-right {
    text-align: left;
  }
  .log-stream {
    max-height: 110px;
  }
  .log-line {
    max-width: 100%;
    white-space: normal;
  }
  .globe-tooltip {
    width: 220px;
  }
} */
</style>

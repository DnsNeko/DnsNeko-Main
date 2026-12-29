<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useI18n } from 'vue-i18n'
import {
  Monitor,
  Connection,
  Service,
  Message,
  Document,
  User,
  Postcard,
  Expand,
  Fold,
  Bell,
  SwitchButton,
  Key,
  Box,
  FullScreen,
  Loading,
  MostlyCloudy,
  Notification as GridMenu,
  Star
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getDashboardStats } from '@/api/dashboard'
import { getMessageList, markMessageRead, markAllMessageRead, type Message as UserMessage, type MessageListParams } from '@/api/message.ts'
import { getPublicConfig } from '@/api/common'
import { logout } from '@/api/auth'
import GlobalSearch from '@/components/GlobalSearch.vue'
import { Search } from '@element-plus/icons-vue'
import { loadTerminalModal } from '@/assets/terminal.js'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { t, locale } = useI18n()

const getAvatarUrl = (avatarName?: string) => {
  if (!avatarName) return ''
  return `/api/common/avatars/${avatarName}`
}

const fetchDashboardBadges = async () => {
  try {
    const res = await getDashboardStats()
    unreadCount.value = Number(res.unreadMessageCount || 0)
    pendingTransferInCount.value = Number(res.pendingTransferInCount || 0)
    pendingReplyTicketCount.value = Number(res.pendingReplyTicketCount || 0)
  } catch (error) {
    console.error('Failed to fetch dashboard badges', error)
  }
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

const isLayoutMounted = ref(false)
const isCollapse = ref(false)
const isMobile = ref(false)
const showSidebarContent = ref(true)
const activeMenu = computed(() => (route.meta.activeMenu as string) || route.path)
const breadcrumbs = computed(() => {
  const configured = route.meta.breadcrumbs as Array<{ title: string; path?: string }> | undefined
  if (configured?.length) {
    return configured
  }
  return [{ title: route.meta.title as string }]
})
const menuGroupText = computed(() => locale.value === 'zh-CN'
  ? {
    console: '控制台',
    domain: '域名管理',
    user: '用户中心'
  }
  : {
    console: 'Console',
    domain: 'Domain Management',
    user: 'User Center'
  })
const notificationLoading = ref(false)
const notificationList = ref<UserMessage[]>([])
const unreadCount = ref(0)
const notificationFilter = ref<'all' | 'unread' | 'read'>('all')
const pendingTransferInCount = ref(0)
const pendingReplyTicketCount = ref(0)
const showSidebarBadge = computed(() => !isCollapse.value)
const transferBadgeValue = computed(() => pendingTransferInCount.value > 99 ? '99+' : pendingTransferInCount.value)
const loginNoticeVisible = ref(false)
const loginNoticeHtml = ref('')
const loginNoticeEnabled = ref(false)
const loginNoticeContent = ref('')
const scrollNoticeHtml = ref('')
const scrollNoticePlainText = ref('')
const showScrollNotice = computed(() => scrollNoticePlainText.value.length > 0)
const shouldAnimateScrollNotice = ref(false)
const scrollNoticeTrackRef = ref<HTMLElement | null>(null)
const scrollNoticeTextRef = ref<HTMLElement | null>(null)
let noticeResizeObserver: ResizeObserver | null = null
let scrollNoticeRaf = 0
let sidebarTransitionTimer: ReturnType<typeof setTimeout> | null = null

const SIDEBAR_EXPAND_DURATION = 150
const SIDEBAR_CONTENT_TRANSITION_DURATION = 130

const clearSidebarTransitionTimer = () => {
  if (sidebarTransitionTimer) {
    clearTimeout(sidebarTransitionTimer)
    sidebarTransitionTimer = null
  }
}

const syncSidebarState = (collapsed: boolean) => {
  clearSidebarTransitionTimer()
  isCollapse.value = collapsed
  showSidebarContent.value = !collapsed
}

const setSidebarCollapse = (collapsed: boolean) => {
  clearSidebarTransitionTimer()
  if (collapsed) {
    showSidebarContent.value = false
    sidebarTransitionTimer = setTimeout(() => {
      isCollapse.value = true
      sidebarTransitionTimer = null
    }, SIDEBAR_CONTENT_TRANSITION_DURATION)
    return
  }
  isCollapse.value = false
  sidebarTransitionTimer = setTimeout(() => {
    showSidebarContent.value = true
    sidebarTransitionTimer = null
  }, SIDEBAR_EXPAND_DURATION)
}

const checkScreenSize = () => {
  const width = document.body.clientWidth
  if (width < 768) {
    isMobile.value = true
    syncSidebarState(true)
  } else {
    isMobile.value = false
    syncSidebarState(false)
  }
}

const stripHtml = (content?: string) => {
  if (!content) return ''
  return content
    .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, ' ')
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, ' ')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

const updateScrollNoticeAnimation = () => {
  if (!isLayoutMounted.value) {
    return
  }
  if (scrollNoticeRaf) {
    cancelAnimationFrame(scrollNoticeRaf)
  }
  scrollNoticeRaf = requestAnimationFrame(() => {
    scrollNoticeRaf = 0
    if (!isLayoutMounted.value) {
      return
    }
    const trackEl = scrollNoticeTrackRef.value
    const textEl = scrollNoticeTextRef.value
    if (!trackEl || !textEl || !showScrollNotice.value) {
      shouldAnimateScrollNotice.value = false
      return
    }
    shouldAnimateScrollNotice.value = textEl.scrollWidth > trackEl.clientWidth + 4
  })
}

const tryShowLoginNotice = () => {
  const loginPending = sessionStorage.getItem('frontendLoginNoticePending') === '1'
  if (!loginPending) {
    return
  }
  if (!loginNoticeEnabled.value || !loginNoticeContent.value) {
    return
  }
  sessionStorage.removeItem('frontendLoginNoticePending')
  loginNoticeHtml.value = loginNoticeContent.value
  loginNoticeVisible.value = true
}

const fetchFrontendNoticeConfig = async () => {
  try {
    const config = await getPublicConfig()
    loginNoticeEnabled.value = config.frontend_login_notice_enabled === 'true'
    loginNoticeContent.value = String(config.frontend_login_notice_content ?? '').trim()
    const scrollNoticeEnabled = config.frontend_scroll_notice_enabled === 'true'
    const scrollNoticeContent = String(config.frontend_scroll_notice_content ?? '').trim()

    if (scrollNoticeEnabled && scrollNoticeContent) {
      scrollNoticeHtml.value = scrollNoticeContent
      scrollNoticePlainText.value = stripHtml(scrollNoticeContent)
    } else {
      scrollNoticeHtml.value = ''
      scrollNoticePlainText.value = ''
    }
    tryShowLoginNotice()
    updateScrollNoticeAnimation()
  } catch (error) {
    console.error('Failed to fetch frontend notice config', error)
  }
}

onMounted(() => {
  isLayoutMounted.value = true
  checkScreenSize()
  window.addEventListener('resize', checkScreenSize)
  window.addEventListener('resize', updateScrollNoticeAnimation)
  fetchNotifications()
  fetchDashboardBadges()
  fetchFrontendNoticeConfig()
  if (typeof ResizeObserver !== 'undefined') {
    noticeResizeObserver = new ResizeObserver(() => {
      updateScrollNoticeAnimation()
    })
    if (scrollNoticeTrackRef.value) {
      noticeResizeObserver.observe(scrollNoticeTrackRef.value)
    }
    if (scrollNoticeTextRef.value) {
      noticeResizeObserver.observe(scrollNoticeTextRef.value)
    }
  }
})

onUnmounted(() => {
  isLayoutMounted.value = false
  if (scrollNoticeRaf) {
    cancelAnimationFrame(scrollNoticeRaf)
    scrollNoticeRaf = 0
  }
  window.removeEventListener('resize', checkScreenSize)
  window.removeEventListener('resize', updateScrollNoticeAnimation)
  clearSidebarTransitionTimer()
  if (noticeResizeObserver) {
    noticeResizeObserver.disconnect()
    noticeResizeObserver = null
  }
})

watch(() => route.path, () => {
  if (isMobile.value && !isCollapse.value) {
    setSidebarCollapse(true)
  }
  fetchDashboardBadges()
  tryShowLoginNotice()
  updateScrollNoticeAnimation()
})

watch(showScrollNotice, () => {
  updateScrollNoticeAnimation()
})

watch(scrollNoticeHtml, () => {
  updateScrollNoticeAnimation()
})

const handleLogout = () => {
  ElMessageBox.confirm(t('common.confirmLogout'), t('common.tips'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning',
  }).then(async () => {
    await logout().catch(() => {})
    userStore.userLogout()
    router.push('/login')
  }).catch(() => {})
}

const handleLanguageChange = (lang: string) => {
  locale.value = lang
  localStorage.setItem('language', lang)
}

const toggleFullscreen = async () => {
  if (!document.fullscreenElement) {
    await document.documentElement.requestFullscreen()
    return
  }
  await document.exitFullscreen()
}

const fetchNotifications = async () => {
  notificationLoading.value = true
  try {
    const params: MessageListParams = {
      page: 1,
      size: 8,
      read: notificationFilter.value === 'all' ? undefined : notificationFilter.value === 'read'
    }
    const res = await getMessageList(params)
    notificationList.value = res.list
  } catch (error) {
    console.error('Failed to fetch notifications', error)
  } finally {
    notificationLoading.value = false
  }
}

const handleLanguageCommand = (lang: string) => {
  handleLanguageChange(lang)
}

const handleFilterChange = (filter: 'all' | 'unread' | 'read') => {
  notificationFilter.value = filter
  fetchNotifications()
}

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

const getMessageTypeName = (type?: string) => {
  if (!type) return ''
  if (type === '公告' || type === 'announcement') return t('message.type.announcement')
  if (type === '系统通知' || type === 'system') return t('message.type.system')
  if (type === '审核结果' || type === 'audit') return t('message.type.audit')
  return type
}

const getMessagePreview = (content?: string) => {
  if (!content) return ''
  return content
    .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, ' ')
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, ' ')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

const openMessage = async (msg: UserMessage) => {
  if (!msg.read) {
    try {
      await markMessageRead(msg.id)
      msg.read = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch (error) {
      ElMessage.error(t('message.markFail'))
    }
  }
  router.push('/user/message')
}

const handleMarkAllRead = async () => {
  try {
    await markAllMessageRead()
    notificationList.value = notificationList.value.map(item => ({ ...item, read: true }))
    unreadCount.value = 0
    ElMessage.success(t('message.success'))
  } catch (error) {
    ElMessage.error(t('message.fail'))
  }
}

const goToMessages = () => {
  router.push('/user/message')
}

const handleUserCommand = (command: string) => {
  if (command === 'profile') {
    router.push('/user/profile')
    return
  }
  if (command === 'password') {
    router.push('/user/profile')
    return
  }
  if (command === 'logout') {
    handleLogout()
  }
}

const toggleCollapse = () => {
  setSidebarCollapse(!isCollapse.value)
}

const searchRef = ref<InstanceType<typeof GlobalSearch>>()

const asideWidth = computed(() => {
  if (isMobile.value) {
    return isCollapse.value ? '0px' : '240px'
  }
  return isCollapse.value ? '64px' : '240px'
})

const openTerminal = () => {
  loadTerminalModal('announcement')
}
</script>

<template>
  <el-container class="layout-container">
    <div v-if="isMobile && !isCollapse" class="mobile-mask" @click="toggleCollapse"></div>
    <el-aside :width="asideWidth" class="aside" :class="{ 'mobile-aside': isMobile, 'sidebar-content-hidden': !showSidebarContent }">
      <div class="logo">
        <!-- <el-icon :size="32" color="#409EFF"><Cloudy /></el-icon> -->
        <img src="/picture/DnsNekoWB.svg" height="30px" alt="DnsNeko Logo" />
        <span class="logo-text" :class="{ 'is-collapse': !showSidebarContent }">DnsNeko</span>
      </div>
      <img src="/picture/00065-3492763708.png" class="corner-bg-img" alt="DnsNeko Footer Illustration" />
      
      <el-menu
        :default-active="activeMenu"
        class="el-menu-vertical"
        :collapse="!isMobile && isCollapse"
        router
        background-color="transparent"
        text-color="#606266"
        active-text-color="#ffffff"
      >
        <div class="menu-section-title">{{ menuGroupText.console }}</div>
        <el-menu-item index="/user">
          <el-icon><Monitor /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.dashboard') }}</span></template>
        </el-menu-item>

        <div class="menu-section-title">{{ menuGroupText.domain }}</div>
        <el-menu-item index="/user/domain/list">
          <el-icon><MostlyCloudy /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.myDomains') }}</span></template>
        </el-menu-item>
        <el-menu-item index="/user/domain/apply">
          <el-icon><Postcard /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.applyDomain') }}</span></template>
        </el-menu-item>
        <el-menu-item index="/user/domain/transfer">
          <el-icon><Connection /></el-icon>
          <template #title>
            <el-badge v-if="showSidebarBadge" :offset="[15, 22]" :hidden="pendingTransferInCount === 0" :value="transferBadgeValue" class="menu-badge">
              <span class="menu-text">{{ t('menu.transferDomain') }}</span>
            </el-badge>
            <span v-else class="menu-text">{{ t('menu.transferDomain') }}</span>
          </template>
        </el-menu-item>
        <el-menu-item index="/user/dns-api">
          <el-icon><Key /></el-icon>
          <template #title><span class="menu-text">{{ t('dnsApi.title') }}</span></template>
        </el-menu-item>
        <el-menu-item index="/user/self-service-verification">
          <el-icon><Orange /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.selfServiceVerification') }}</span></template>
        </el-menu-item>

        <div class="menu-section-title">{{ menuGroupText.user }}</div>

        <el-menu-item index="/user/shop">
          <el-icon><Star /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.shop') }}</span></template>
        </el-menu-item>

        <el-menu-item index="/user/message">
          <el-icon><Message /></el-icon>
          <template #title>
            <el-badge v-if="showSidebarBadge" :offset="[10, 22]" :hidden="unreadCount === 0" is-dot class="menu-badge">
              <span class="menu-text">{{ t('menu.message') }}</span>
            </el-badge>
            <span v-else class="menu-text">{{ t('menu.message') }}</span>
          </template>
        </el-menu-item>

        <el-menu-item index="/user/article">
          <el-icon><Document /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.article') }}</span></template>
        </el-menu-item>

        <el-menu-item index="/user/ticket">
          <el-icon><Service /></el-icon>
          <template #title>
            <el-badge v-if="showSidebarBadge" :offset="[10, 22]" :hidden="pendingReplyTicketCount === 0" is-dot class="menu-badge">
              <span class="menu-text">{{ t('menu.ticket') }}</span>
            </el-badge>
            <span v-else class="menu-text">{{ t('menu.ticket') }}</span>
          </template>
        </el-menu-item>



        <el-menu-item index="/user/profile">
          <el-icon><User /></el-icon>
          <template #title><span class="menu-text">{{ t('menu.profile') }}</span></template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleCollapse">
            <component :is="isCollapse ? Expand : Fold" />
          </el-icon>
          <!-- <el-icon class="collapse-btn" @click="handleRefresh" title="刷新">
            <Refresh />
          </el-icon> -->
          
          <el-popover
            placement="bottom-start"
            :width="420"
            trigger="hover"
            popper-class="shortcut-popover"
            :show-arrow="false"
            :offset="12"
          >
            <template #reference>
              <el-icon class="collapse-btn" title="快捷栏">
                <GridMenu />
              </el-icon>
            </template>
            <div class="shortcut-panel">
              <div class="shortcut-item" @click="router.push('/user')">
                <div class="shortcut-icon text-blue"><el-icon><Monitor /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.dashboard') }}</div>
                  <div class="shortcut-desc">{{ t('menu.dashboard') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/domain/list')">
                <div class="shortcut-icon text-green"><el-icon><MostlyCloudy /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.myDomains') }}</div>
                  <div class="shortcut-desc">{{ t('menu.myDomains') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/domain/apply')">
                <div class="shortcut-icon text-red"><el-icon><Postcard /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.applyDomain') }}</div>
                  <div class="shortcut-desc">{{ t('menu.applyDomain') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/domain/transfer')">
                <div class="shortcut-icon text-purple"><el-icon><Connection /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.transferDomain') }}</div>
                  <div class="shortcut-desc">{{ t('menu.transferDomain') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/dns-api')">
                <div class="shortcut-icon text-yellow"><el-icon><Key /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('dnsApi.title') }}</div>
                  <div class="shortcut-desc">{{ t('dnsApi.title') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/message')">
                <div class="shortcut-icon text-cyan"><el-icon><Message /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.message') }}</div>
                  <div class="shortcut-desc">{{ t('menu.message') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/article')">
                <div class="shortcut-icon text-blue"><el-icon><Document /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.article') }}</div>
                  <div class="shortcut-desc">{{ t('menu.article') }}</div>
                </div>
              </div>
              <div class="shortcut-item" @click="router.push('/user/ticket')">
                <div class="shortcut-icon text-orange"><el-icon><Service /></el-icon></div>
                <div class="shortcut-info">
                  <div class="shortcut-title">{{ t('menu.ticket') }}</div>
                  <div class="shortcut-desc">{{ t('menu.ticket') }}</div>
                </div>
              </div>
            </div>
          </el-popover>

          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/user' }">{{ t('common.home') }}</el-breadcrumb-item>
            <el-breadcrumb-item
              v-for="item in breadcrumbs"
              :key="item.title"
              :to="item.path ? { path: item.path } : undefined"
            >
              {{ t(item.title) }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        
        <div class="header-right">
          <button class="header-search-btn" type="button" @click="searchRef?.open()">
            <el-icon class="search-icon"><Search /></el-icon>
            <span class="search-text">{{ t('menu.search') }}</span>
            <span class="search-shortcut">Ctrl k</span>
          </button>

          <button class="header-action-btn" type="button" @click="toggleFullscreen">
            <el-icon><FullScreen /></el-icon>
          </button>

          <el-dropdown trigger="hover" @command="handleLanguageCommand">
            <button class="header-action-btn" type="button">
              <svg class="icon" viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg" p-id="4873" width="18" height="18"><path d="M938.666667 981.333333c-17.066667 0-29.866667-8.533333-38.4-25.6l-59.733334-119.466666h-277.333333l-59.733333 119.466666c-8.533333 21.333333-34.133333 29.866667-55.466667 17.066667-25.6-8.533333-34.133333-34.133333-21.333333-51.2l72.533333-140.8 145.066667-290.133333c12.8-21.333333 34.133333-38.4 59.733333-38.4s46.933333 12.8 59.733333 38.4l145.066667 290.133333 72.533333 140.8c8.533333 21.333333 0 46.933333-17.066666 55.466667-12.8 4.266667-17.066667 4.266667-25.6 4.266666z m-332.8-226.133333h192l-98.133334-192-93.866666 192zM85.333333 844.8c-17.066667 0-29.866667-8.533333-38.4-25.6-8.533333-21.333333 0-46.933333 21.333334-55.466667 93.866667-46.933333 179.2-110.933333 247.466666-187.733333-46.933333-64-85.333333-128-110.933333-192-8.533333-21.333333 4.266667-46.933333 25.6-55.466667 21.333333-8.533333 46.933333 4.266667 55.466667 25.6 21.333333 51.2 46.933333 102.4 81.066666 149.333334 59.733333-85.333333 102.4-179.2 128-281.6H85.333333c-25.6 0-42.666667-17.066667-42.666666-42.666667s17.066667-42.666667 42.666666-42.666667h243.2V85.333333c0-25.6 17.066667-42.666667 42.666667-42.666666s42.666667 17.066667 42.666667 42.666666v51.2h238.933333c25.6 0 42.666667 17.066667 42.666667 42.666667s-17.066667 42.666667-42.666667 42.666667h-68.266667c-25.6 128-85.333333 247.466667-162.133333 349.866666l25.6 25.6c17.066667 17.066667 17.066667 42.666667 0 59.733334-17.066667 17.066667-42.666667 17.066667-59.733333 0l-17.066667-17.066667c-72.533333 81.066667-162.133333 149.333333-264.533333 200.533333-8.533333 0-17.066667 4.266667-21.333334 4.266667z" fill="#64748b" p-id="4874"></path></svg>
              <span class="lang-text">{{ { 'zh-CN': '文', 'en-US': 'EN', 'ja-JP': '日', 'ko-KR': '한', 'ru-RU': 'RU' }[locale] || 'EN' }}</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="zh-CN">中文</el-dropdown-item>
                <el-dropdown-item command="en-US">English</el-dropdown-item>
                <el-dropdown-item command="ja-JP">日本語</el-dropdown-item>
                <el-dropdown-item command="ko-KR">한국어</el-dropdown-item>
                <el-dropdown-item command="ru-RU">Русский</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <el-popover
            placement="bottom-end"
            :width="360"
            trigger="hover"
            popper-class="notification-popover"
            @show="fetchNotifications"
          >
            <template #reference>
              <el-badge :hidden="unreadCount === 0" :value="unreadCount > 99 ? '99+' : unreadCount" class="notification-badge">
                <button class="header-action-btn" type="button">
                  <el-icon><Bell /></el-icon>
                </button>
              </el-badge>
            </template>
            <div class="notification-panel">
              <div class="notification-header">
                <span class="notification-title">{{ t('message.title') }}</span>
                <button class="mark-read-btn" type="button" @click="handleMarkAllRead">{{ t('message.markAllRead') }}</button>
              </div>
              <div class="notification-tabs">
                <button
                  class="notification-tab"
                  :class="{ active: notificationFilter === 'all' }"
                  type="button"
                  @click="handleFilterChange('all')"
                >
                  {{ t('message.filter.all') }} ({{ notificationList.length }})
                </button>
                <button
                  class="notification-tab"
                  :class="{ active: notificationFilter === 'unread' }"
                  type="button"
                  @click="handleFilterChange('unread')"
                >
                  {{ t('message.filter.unread') }} ({{ notificationList.filter(item => !item.read).length }})
                </button>
                <button
                  class="notification-tab"
                  :class="{ active: notificationFilter === 'read' }"
                  type="button"
                  @click="handleFilterChange('read')"
                >
                  {{ t('message.filter.read') }} ({{ notificationList.filter(item => item.read).length }})
                </button>
              </div>
              <div v-loading="notificationLoading" class="notification-content">
                <template v-if="notificationList.length">
                  <button
                    v-for="msg in notificationList"
                    :key="msg.id"
                    class="notification-item"
                    :class="{ unread: !msg.read }"
                    type="button"
                    @click="openMessage(msg)"
                  >
                    <div class="notification-item-main">
                      <div class="notification-item-title-row">
                        <span class="notification-item-title">{{ msg.title }}</span>
                        <span v-if="!msg.read" class="notification-dot"></span>
                      </div>
                      <div class="notification-item-meta">
                        <span>{{ getMessageTypeName(msg.type) }}</span>
                        <span>{{ formatMessageTime(msg.createTime) }}</span>
                      </div>
                      <div class="notification-item-text">{{ getMessagePreview(msg.content) }}</div>
                    </div>
                  </button>
                </template>
                <div v-else class="notification-empty">
                  <el-icon class="notification-empty-icon"><Box /></el-icon>
                  <span>{{ t('message.empty') }}</span>
                </div>
              </div>
              <button class="view-all-btn" type="button" @click="goToMessages">{{ t('message.viewAll') }}</button>
            </div>
          </el-popover>

          <el-dropdown trigger="hover" placement="bottom-end" @command="handleUserCommand">
            <span class="el-dropdown-link user-dropdown-link">
              <el-avatar 
                v-if="userStore.userInfo?.avatar" 
                :size="38" 
                :src="getAvatarUrl(userStore.userInfo.avatar)"
                class="header-avatar"
              />
              <el-avatar 
                v-else 
                :size="38" 
                :style="{ backgroundColor: getAvatarColor(userStore.userInfo?.username) }"
                class="header-avatar"
              >
                {{ userStore.userInfo?.username?.charAt(0).toUpperCase() }}
              </el-avatar>
            </span>
            <template #dropdown>
              <el-dropdown-menu class="user-menu-dropdown">
                <div class="user-menu-header">
                  <el-avatar 
                    v-if="userStore.userInfo?.avatar" 
                    :size="44" 
                    :src="getAvatarUrl(userStore.userInfo.avatar)"
                  />
                  <el-avatar 
                    v-else 
                    :size="44" 
                    :style="{ backgroundColor: getAvatarColor(userStore.userInfo?.username) }"
                  >
                    {{ userStore.userInfo?.username?.charAt(0).toUpperCase() }}
                  </el-avatar>
                  <span class="user-menu-name"><!-- {{ userStore.userInfo?.username || t('common.user') }} --><strong class="color-a" style="font-family: none;">₍˄·͈༝·͈˄*₎◞ ̑̑</strong></span>
                </div>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  <span>{{ t('menu.profile') }}</span>
                </el-dropdown-item>
                <el-dropdown-item command="password">
                  <el-icon><Key /></el-icon>
                  <span>{{ t('layout.changePassword') }}</span>
                </el-dropdown-item>
                <div class="user-menu-divider"></div>
                <div class="user-menu-footer">
                  <button class="logout-btn" type="button" @click="handleLogout">
                    <el-icon><SwitchButton /></el-icon>
                    <span>{{ t('menu.logout') }}</span>
                  </button>
                </div>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <div class="main-inner">
          <div class="page-content">
            <div v-if="showScrollNotice" class="scroll-notice-bar" :class="{ 'is-animated': shouldAnimateScrollNotice }">
            <div class="scroll-notice-icon-wrap">
              <el-icon><Bell /></el-icon>
            </div>
            <div ref="scrollNoticeTrackRef" class="scroll-notice-track">
              <div class="scroll-notice-content" :class="{ animated: shouldAnimateScrollNotice }">
                <span ref="scrollNoticeTextRef" class="scroll-notice-text" v-html="scrollNoticeHtml"></span>
                <span v-if="shouldAnimateScrollNotice" class="scroll-notice-text scroll-notice-text-duplicate" v-html="scrollNoticeHtml"></span>
              </div>
            </div>
          </div>
            <router-view v-slot="{ Component }">
              <transition name="fade" mode="out-in">
                <component :is="Component" />
              </transition>
            </router-view>
          </div>
          <footer class="layout-footer">
            <div class="footer-content">
              <el-icon style="margin-right: 5px;" size="20px"><Loading /></el-icon>
              <span>Powered by DnsNeko.com | ©2026 DnsNeko</span>
            </div>
          </footer>
        </div>
      </el-main>
    </el-container>

    <el-dialog v-model="loginNoticeVisible" width="min(450px, calc(100vw - 32px))" align-center class="login-notice-dialog">
      <div class="login-notice-card">
        <div class="login-notice-brand">
          <!-- <img src="/picture/DnsNekoWW.svg" alt="DnsNeko Logo" class="login-notice-brand-logo" /> -->
          <div class="login-notice-brand-text">
            <div class="login-notice-brand-title">DnsNeko</div>
          </div>
        </div>
        <div class="login-notice-content-wrap">
          <div class="login-notice-content" v-html="loginNoticeHtml"></div>
        </div>
      </div>
    </el-dialog>

    <GlobalSearch ref="searchRef" />

    <button class="terminal-fab" type="button" title="Terminal" aria-label="Terminal" @click="openTerminal">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <polyline points="4 17 10 11 4 5"></polyline>
        <line x1="12" y1="19" x2="20" y2="19"></line>
      </svg>
    </button>
  </el-container>
</template>

<style scoped>
.layout-container {
  height: 100vh;
  position: relative;
}

.layout-container > .el-container {
  min-width: 0;
}

.footer-content {
  background-color: #fff;
  width: 100%;
  border-top: 1px solid #e2e8f0;
  padding: 16px 20px;
  text-align: center;
  font-size: 12px;
  line-height: 1.6;
  color: #606266;
  box-sizing: border-box;
  display: flex;
}

.aside {
  background-color: #ffffff;
  transition: width 0.4s cubic-bezier(0.25, 1, 0.5, 1);
  overflow: auto;
  display: flex;
  flex-direction: column;
  position: relative;
  z-index: 999;
  box-shadow: 2px 0 8px 0 rgba(29, 35, 41, 0.05);
}

.mobile-aside {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  height: 100%;
}

.mobile-mask {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  z-index: 998;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 20px;
  background-color: #ffffff;
  border-bottom: 1px solid #f0f0f0;
  position: relative;
  z-index: 2;
  flex-shrink: 0;
}

.logo-img {
  width: 32px;
  height: 32px;
}

.logo-text {
  margin-left: 10px;
  font-size: 20px;
  font-weight: bold;
  white-space: nowrap;
  color: #303133;
  opacity: 1;
  width: 84px;
  transition: opacity 0.18s ease, width 0.18s ease, margin-left 0.18s ease;
  font-family: 'title';
}

.logo-text.is-collapse {
  opacity: 0;
  width: 0;
  margin-left: 0;
  overflow: hidden;
}

.scroll-notice-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 10px 16px;
  border: 1px solid #dbeafe;
  border-radius: 14px;
  background: linear-gradient(135deg, #eff6ff 0%, #f8fbff 100%);
  box-shadow: 0 10px 30px rgba(64, 158, 255, 0.08);
  overflow: hidden;
  z-index: 3;
  position: relative;
}

.scroll-notice-icon-wrap {
  width: 30px;
  height: 30px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #409eff;
  color: #fff;
  flex: 0 0 auto;
}

.scroll-notice-track {
  min-width: 0;
  flex: 1;
  overflow: hidden;
}

.scroll-notice-content {
  width: 100%;
  display: flex;
  align-items: center;
  white-space: nowrap;
  justify-content: flex-start;
}

.scroll-notice-content.animated {
  width: max-content;
  min-width: 100%;
  display: inline-flex;
  animation: notice-scroll 18s linear infinite;
}

.scroll-notice-text {
  display: inline-flex;
  align-items: center;
  font-size: 14px;
  color: #1e293b;
  line-height: 1.5;
  flex: 0 0 auto;
}

.scroll-notice-text-duplicate {
  margin-left: 48px;
}

:deep(.login-notice-dialog) {
  padding: 0 !important;
  border-radius: 18px;
  overflow: hidden;
  background: transparent;
  box-shadow: 0 24px 64px rgba(15, 23, 42, 0.28);
}

:deep(.el-dialog__header) {
  display: none;
}

:deep(.el-dialog__body) {
  padding: 0;
}

:deep(.el-dialog__headerbtn) {
  top: 14px;
  right: 14px;
  width: 28px;
  height: 28px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
}

:deep(.el-dialog__close) {
  color: #ffffff;
}

/* @media (max-width: 600px) {
  :deep(.el-dialog) {
    width: 90%;
  }
} */

.login-notice-card {
  display: flex;
  flex-direction: column;
  background: transparent;
}

.login-notice-brand {
  /* min-height: 176px; */
  padding: 28px 30px 24px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: linear-gradient(135deg, #ff5e7f 30%, #ff967e 100%);
  color: #ffffff;
  flex-direction: column;
}

.login-notice-brand-logo {
  height: 45px;
  display: block;
}

.login-notice-brand-text {
  min-width: 0;
}

@font-face {
    font-family: "title";
    /*英文字体*/
    src: url(/fonts/Arturito-Slab-2.ttf);
    font-display: swap;
}

.login-notice-brand-title {
  font-size: 36px;
  line-height: 1.1;
  font-weight: 700;
  letter-spacing: 0.02em;
  font-family: "title";
}

.login-notice-content-wrap {
  max-height: min(46vh, 380px);
  padding: 24px 26px 26px;
  background: #ffffff;
}

.login-notice-content {
  max-height: calc(min(46vh, 380px) - 12px);
  overflow-y: auto;
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
}

:deep(.el-dialog) {
  padding-top: 30px;
}

:deep(.login-notice-content img) {
  max-width: 100%;
  /* height: auto; */
}

:deep(.login-notice-content a) {
  color: #60a5fa;
}

:deep(.login-notice-content p:first-child) {
  margin-top: 0;
}

:deep(.login-notice-content p:last-child) {
  margin-bottom: 0;
}

@keyframes notice-scroll {
  0% {
    transform: translateX(0);
  }
  100% {
    transform: translateX(calc(-50% - 24px));
  }
}

.el-menu-vertical {
  border-right: none;
  flex: 1;
  min-height: 0;
  padding-top: 10px;
  padding-bottom: 150px;
  position: relative;
  z-index: 2;
  background: transparent !important;
}

.menu-text,
.menu-section-title,
.corner-bg-img {
  opacity: 1;
  transition: opacity 0.18s ease;
}

.aside.sidebar-content-hidden .menu-text,
.aside.sidebar-content-hidden .menu-section-title,
.aside.sidebar-content-hidden .corner-bg-img {
  opacity: 0;
}

.menu-section-title {
  margin: 16px 18px 6px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 18px;
  white-space: nowrap;
  text-align: left;
}

:deep(.el-menu-item) {
  position: relative;
  margin: 4px 10px;
  height: 46px;
  line-height: 48px;
  border-radius: 10px;
}

.el-menu-vertical.el-menu--collapse :deep(.el-menu-item) {
  margin: 4px 2px;
}

.el-menu-vertical.el-menu--collapse .menu-section-title {
  height: 10px;
  margin: 10px 0 4px;
  color: transparent;
  font-size: 0;
}

/* 折叠菜单弹出层气泡样式 */
:global(.el-menu--popup) {
  min-width: 140px !important;
  border-radius: 12px !important;
  padding: 6px !important;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08) !important;
}

:global(.el-menu--popup .el-menu-item) {
  margin: 4px !important;
  border-radius: 8px !important;
  height: 44px !important;
  line-height: 44px !important;
  color: #606266 !important;
}

:global(.el-menu--popup .el-menu-item:hover) {
  background-color: #f5f7fa !important;
}

:global(.el-menu--popup .el-menu-item.is-active) {
  background-color: #f5f7fa !important;
  color: #303133 !important;
  font-weight: 500 !important;
}

:deep(.el-menu-item.is-active) {
  background-color: #3598ff;
  color: #ffffff;
  font-weight: 500;
}

:deep(.el-menu-item:not(.is-active):hover) {
  background-color: #f5f7fa;
}

:deep(.el-menu-item.is-active:hover) {
  background-color: #3598ff80;
}

/* 快捷栏样式 */
:global(.shortcut-popover) {
  padding: 16px !important;
  border-radius: 12px !important;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1) !important;
  border: none !important;
}

:global(.shortcut-panel) {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

:global(.shortcut-item) {
  display: flex;
  align-items: center;
  padding: 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.2s ease;
  background-color: #f8fafc;
}

:global(.shortcut-item:hover) {
  background-color: #f1f5f9;
}

:global(.shortcut-icon) {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  margin-right: 12px;
  background: #ffffff;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

:global(.text-blue) { color: #3b82f6; }
:global(.text-green) { color: #10b981; }
:global(.text-red) { color: #f43f5e; }
:global(.text-purple) { color: #8b5cf6; }
:global(.text-orange) { color: #f59e0b; }
:global(.text-yellow) { color: #eab308; }
:global(.text-cyan) { color: #06b6d4; }

:global(.shortcut-info) {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

:global(.shortcut-title) {
  font-size: 14px;
  font-weight: 500;
  color: #334155;
}

:global(.shortcut-desc) {
  font-size: 12px;
  color: #94a3b8;
}

.header {
  background-color: #fff;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.main {
  min-height: 0;
  background: #f8fafc;
  padding: 0;
}

@media (min-width: 660px) {
  .main{
    background-color: #dddddd;
    background-image: url(/picture/topography.svg);
  }
}

.main-inner {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.page-content {
  flex: 1;
  min-height: 0;
  padding: 20px;
}

.layout-footer {
  margin-top: auto;
  width: 100%;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #64748b;
  transition: transform 0.3s cubic-bezier(0.25, 1, 0.5, 1), color 0.3s ease;
}

.collapse-btn:hover {
  color: #409eff;
}

.user-dropdown-link {
  display: flex;
  align-items: center;
  cursor: pointer;
  border-radius: 999px;
  transition: transform 0.2s ease;
}

/* .user-dropdown-link:hover {
  transform: translateY(-1px);
} */

.header-avatar {
  /* box-shadow: 0 6px 18px rgba(64, 158, 255, 0.22); */
  border: 2px solid #ffffff;
}

.el-dropdown-link {
  cursor: pointer;
  display: flex;
  align-items: center;
  color: #334155;
}

.header-search-btn {
  display: flex;
  align-items: center;
  height: 34px;
  padding: 0 8px 0 12px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #ffffff;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
  min-width: 140px;
}

.header-search-btn:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
}

.header-search-btn .search-icon {
  font-size: 15px;
  margin-right: 6px;
  color: #94a3b8;
}

.header-search-btn .search-text {
  font-size: 13px;
  color: #64748b;
  flex: 1;
  text-align: left;
}

.header-search-btn .search-shortcut {
  font-size: 12px;
  padding: 2px 6px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  color: #94a3b8;
  margin-left: 12px;
}

.header-action-btn {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #64748b;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s ease;
}

.header-action-btn:hover {
  background: #f1f5f9;
  color: #334155;
}

.header-action-btn :deep(.el-icon) {
  font-size: 18px;
}

.lang-text {
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.02em;
  display: none;
}

.notification-badge {
  display: inline-flex;
}

.menu-badge {
  display: inline-flex;
  align-items: center;
}

.notification-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notification-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.notification-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
}

.mark-read-btn {
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  padding: 0;
}

.notification-tabs {
  display: flex;
  gap: 18px;
  border-bottom: 1px solid #e5e7eb;
}

.notification-tab {
  border: none;
  background: transparent;
  padding: 0 0 12px;
  color: #64748b;
  cursor: pointer;
  position: relative;
}

.notification-tab.active {
  color: #2563eb;
}

.notification-tab.active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  background: #2563eb;
}

.notification-content {
  min-height: 320px;
  max-height: 360px;
  overflow-y: auto;
  padding-right: 4px;
}

.notification-item {
  width: 100%;
  border: none;
  background: #ffffff;
  border-radius: 14px;
  padding: 12px;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease;
  margin-bottom: 8px;
}

.notification-item:hover {
  background: #f8fafc;
}

.notification-item.unread {
  background: #f8fbff;
}

.notification-item-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.notification-item-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}

.notification-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #2563eb;
  flex-shrink: 0;
}

.notification-item-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
}

.notification-item-text {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.5;
  color: #475569;
  line-clamp: 2;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notification-empty {
  min-height: 320px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  gap: 12px;
}

.notification-empty-icon {
  font-size: 44px;
}

.view-all-btn {
  height: 40px;
  border-radius: 10px;
  border: 1px solid #3b82f6;
  background: #ffffff;
  color: #2563eb;
  cursor: pointer;
  font-weight: 500;
}

.user-menu-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px 12px;
}

.user-menu-name {
  font-size: 18px;
  color: #1f2937;
}

.user-menu-divider {
  height: 1px;
  background: #e5e7eb;
  margin: 8px 0;
}

.user-menu-footer {
  padding: 8px 12px 4px;
}

.logout-btn {
  width: 100%;
  height: 38px;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  background: #ffffff;
  color: #334155;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
}

.main {
  background-color: #f8fafc;
  padding: 0;
}

/* .main > div{
  margin-bottom: 80px;
} */

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

:deep(.user-menu-dropdown) {
  min-width: 280px;
  padding: 10px;
  border-radius: 16px;
}

:deep(.user-menu-dropdown .el-dropdown-menu__item) {
  border-radius: 10px;
  gap: 10px;
  padding: 10px 12px;
}

:deep(.notification-popover.el-popover) {
  padding: 16px;
  border-radius: 18px;
}

@media (max-width: 768px) {
  .header {
    padding: 0 12px;
  }

  .layout-footer {
    width: 100%;
  }

  .footer-content {
    padding: 16px 20px;
  }

  .header-left {
    gap: 12px;
  }

  .header-left :deep(.el-breadcrumb) {
    display: none;
  }

  .header-right {
    gap: 8px;
  }

  .notification-content {
    min-height: 260px;
  }

  .header-search-btn .search-shortcut {
    display: none;
  }
}

@media (max-width: 550px) {
  .header-search-btn {
    min-width: 100px;
  }
}

@media (max-width: 365px) {
  .header-search-btn {
    min-width: 0px;
  }
  .header-search-btn .search-text {
    display: none;
  }
}

@media (max-width: 390px) {
  :deep(.stat-content .stat-icon) {
    margin-right: 5px;
  }
}

@media (max-height: 780px) {
  .corner-bg-img {
    display: none;
  }
}

@media (max-height: 835px) {
  .corner-bg-img {
    height: 100px !important;
    left: 25px !important;
  }
}

.corner-bg-img {
  position: absolute;
  left: 10px;
  bottom: 0;
  height: 160px;
  max-width: calc(100% - 20px);
  pointer-events: none;
  z-index: 1;
  opacity: 0.8;
}

.terminal-fab {
  position: fixed;
  right: 20px;
  bottom: 20px;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  border: none;
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
  color: #00ff9d;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.35), 0 2px 8px rgba(0, 0, 0, 0.18);
  z-index: 999;
  transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.terminal-fab:hover {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.42), 0 4px 12px rgba(0, 0, 0, 0.25);
  background: linear-gradient(135deg, #0f172a 0%, #020617 100%);
}

.terminal-fab:active {
  transform: translateY(0) scale(0.98);
}

.terminal-fab svg {
  width: 20px;
  height: 20px;
}

@media (max-width: 768px) {
  .terminal-fab {
    width: 35px;
    height: 35px;
    right: 14px;
    bottom: 14px;
  }
  .terminal-fab svg {
    width: 18px;
    height: 18px;
  }
}

</style>

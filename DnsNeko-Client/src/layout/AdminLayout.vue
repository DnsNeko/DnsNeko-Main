<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import {
  DataBoard,
  User,
  Ticket,
  Message,
  Document,
  Setting,
  Expand,
  Fold,
  SwitchButton,
  Connection,
  Stamp,
  Monitor,
  Goods,
  Upload,
  PieChart,
  Loading
} from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import { adminLogout as requestAdminLogout } from '@/api/admin'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const isMobile = ref(false)
const showSidebarContent = ref(true)
const activeMenu = computed(() => route.path)

const checkScreenSize = () => {
  const width = document.body.clientWidth
  if (width < 768) {
    isMobile.value = true
    isCollapse.value = true
    showSidebarContent.value = false
  } else {
    isMobile.value = false
    isCollapse.value = false
    showSidebarContent.value = true
  }
}

onMounted(() => {
  checkScreenSize()
  window.addEventListener('resize', checkScreenSize)
})

onUnmounted(() => {
  window.removeEventListener('resize', checkScreenSize)
})

watch(() => route.path, () => {
  if (isMobile.value && !isCollapse.value) {
    isCollapse.value = true
    showSidebarContent.value = false
  }
})

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出后台管理吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    await requestAdminLogout().catch(() => {})
    userStore.adminLogout()
    router.push('/admin/login')
  }).catch(() => {})
}

const toggleCollapse = () => {
  if (isMobile.value) {
    isCollapse.value = !isCollapse.value
    showSidebarContent.value = !isCollapse.value
    return
  }
  if (isCollapse.value) {
    isCollapse.value = false
    setTimeout(() => {
      showSidebarContent.value = true
    }, 150)
  } else {
    showSidebarContent.value = false
    setTimeout(() => {
      isCollapse.value = true
    }, 130)
  }
}

const asideWidth = computed(() => {
  if (isMobile.value) {
    return isCollapse.value ? '0px' : '240px'
  }
  return isCollapse.value ? '64px' : '240px'
})

const adminInitial = computed(() => {
  const name = userStore.adminInfo?.username || 'A'
  return name.charAt(0).toUpperCase()
})

const adminAvatarColor = computed(() => {
  const username = userStore.adminInfo?.username
  if (!username) return '#334155'
  const colors = ['#334155', '#475569', '#1e293b', '#0f172a', '#64748b', '#374151']
  let hash = 0
  for (let i = 0; i < username.length; i++) {
    hash = username.charCodeAt(i) + ((hash << 5) - hash)
  }
  return colors[Math.abs(hash) % colors.length]
})
</script>

<template>
  <el-container class="layout-container">
    <div v-if="isMobile && !isCollapse" class="mobile-mask" @click="toggleCollapse"></div>
    <el-aside
      :width="asideWidth"
      class="aside"
      :class="{ 'mobile-aside': isMobile, 'sidebar-content-hidden': !showSidebarContent }"
    >
      <div class="logo">
        <img src="/picture/DnsNekoWB.svg" height="28" alt="DnsNeko Logo" />
        <div class="logo-text-wrap" :class="{ 'is-collapse': !showSidebarContent }">
          <span class="logo-text">DnsNeko</span>
          <span class="logo-badge">Admin</span>
        </div>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="el-menu-vertical"
        :collapse="!isMobile && isCollapse"
        router
        background-color="transparent"
        text-color="#64748b"
        active-text-color="#ffffff"
      >
        <div class="menu-section-title">概览</div>
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataBoard /></el-icon>
          <template #title><span class="menu-text">解析统计</span></template>
        </el-menu-item>
        <el-menu-item index="/admin/statistics">
          <el-icon><PieChart /></el-icon>
          <template #title><span class="menu-text">统计图表</span></template>
        </el-menu-item>

        <div class="menu-section-title">域名</div>
        <el-menu-item index="/admin/domain/audit">
          <el-icon><Stamp /></el-icon>
          <template #title><span class="menu-text">域名审核</span></template>
        </el-menu-item>
        <el-sub-menu index="/admin/domain">
          <template #title>
            <el-icon><Connection /></el-icon>
            <span class="menu-text">域名管理</span>
          </template>
          <el-menu-item index="/admin/dns/account">DNS账号管理</el-menu-item>
          <el-menu-item index="/admin/domain/root">根域名管理</el-menu-item>
          <el-menu-item index="/admin/domain/list">子域名管理</el-menu-item>
          <el-menu-item index="/admin/domain/external">外部域名管理</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/domain/content-review">
          <el-icon><Monitor /></el-icon>
          <template #title><span class="menu-text">内容审查</span></template>
        </el-menu-item>

        <div class="menu-section-title">运营</div>
        <el-menu-item index="/admin/ticket">
          <el-icon><Ticket /></el-icon>
          <template #title><span class="menu-text">工单管理</span></template>
        </el-menu-item>
        <el-menu-item index="/admin/user">
          <el-icon><User /></el-icon>
          <template #title><span class="menu-text">用户管理</span></template>
        </el-menu-item>
        <el-menu-item index="/admin/message">
          <el-icon><Message /></el-icon>
          <template #title><span class="menu-text">消息管理</span></template>
        </el-menu-item>
        <el-menu-item index="/admin/article">
          <el-icon><Document /></el-icon>
          <template #title><span class="menu-text">文章管理</span></template>
        </el-menu-item>
        <el-menu-item index="/admin/shop">
          <el-icon><Goods /></el-icon>
          <template #title><span class="menu-text">商店管理</span></template>
        </el-menu-item>

        <div class="menu-section-title">系统</div>
        <el-menu-item index="/admin/settings">
          <el-icon><Setting /></el-icon>
          <template #title><span class="menu-text">系统设置</span></template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <button class="collapse-btn" type="button" aria-label="切换侧边栏" @click="toggleCollapse">
            <el-icon><component :is="isCollapse ? Expand : Fold" /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/admin/dashboard' }">管理后台</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-dropdown trigger="click" placement="bottom-end">
            <button class="admin-profile-btn" type="button">
              <el-avatar :size="36" :style="{ backgroundColor: adminAvatarColor }" class="header-avatar">
                {{ adminInitial }}
              </el-avatar>
              <span v-show="!isMobile" class="admin-name">{{ userStore.adminInfo?.username || '管理员' }}</span>
              <el-icon class="admin-chevron"><User /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu class="admin-menu-dropdown">
                <div class="admin-menu-header">
                  <el-avatar :size="44" :style="{ backgroundColor: adminAvatarColor }">
                    {{ adminInitial }}
                  </el-avatar>
                  <div class="admin-menu-meta">
                    <span class="admin-menu-name">{{ userStore.adminInfo?.username || '管理员' }}</span>
                    <span class="admin-menu-role">系统管理员</span>
                  </div>
                </div>
                <div class="admin-menu-divider"></div>
                <div class="admin-menu-footer">
                  <button class="logout-btn" type="button" @click="handleLogout">
                    <el-icon><SwitchButton /></el-icon>
                    <span>退出登录</span>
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
            <router-view v-slot="{ Component }">
              <transition name="fade" mode="out-in">
                <component :is="Component" />
              </transition>
            </router-view>
          </div>
          <footer class="layout-footer">
            <div class="footer-content">
              <el-icon size="18"><Loading /></el-icon>
              <span>DnsNeko Admin · ©2026</span>
            </div>
          </footer>
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout-container {
  position: relative;
  min-height: 100dvh;
  height: 100dvh;
}

.layout-container > .el-container {
  min-width: 0;
}

.aside {
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  transition: width 0.35s cubic-bezier(0.25, 1, 0.5, 1);
  overflow: auto;
  display: flex;
  flex-direction: column;
  z-index: 1001;
  box-shadow: 2px 0 16px rgba(15, 23, 42, 0.06);
  border-right: 1px solid #e2e8f0;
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
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  backdrop-filter: blur(2px);
  z-index: 1000;
}

.logo {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 0 18px;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
  background: #ffffff;
}

.logo-text-wrap {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  opacity: 1;
  width: auto;
  overflow: hidden;
  transition: opacity 0.18s ease, width 0.18s ease;
}

.logo-text-wrap.is-collapse {
  opacity: 0;
  width: 0;
}

.logo-text {
  font-size: 17px;
  font-weight: 700;
  white-space: nowrap;
  color: #0f172a;
  letter-spacing: -0.02em;
  line-height: 1.1;
}

.logo-badge {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #64748b;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  padding: 1px 6px;
  line-height: 1.4;
}

.el-menu-vertical {
  border-right: none;
  flex: 1;
  min-height: 0;
  padding: 8px 0 24px;
  background: transparent !important;
}

.menu-text,
.menu-section-title {
  opacity: 1;
  transition: opacity 0.18s ease;
}

.aside.sidebar-content-hidden .menu-text,
.aside.sidebar-content-hidden .menu-section-title {
  opacity: 0;
}

.menu-section-title {
  margin: 14px 18px 6px;
  color: #94a3b8;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  white-space: nowrap;
  text-align: left;
}

.el-menu-vertical.el-menu--collapse .menu-section-title {
  height: 8px;
  margin: 10px 0 4px;
  color: transparent;
  font-size: 0;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  position: relative;
  margin: 3px 10px;
  height: 44px;
  line-height: 44px;
  border-radius: 10px;
  transition: background-color 0.2s ease, color 0.2s ease;
}

.el-menu-vertical.el-menu--collapse :deep(.el-menu-item) {
  margin: 3px 6px;
}

:deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, #1e293b 0%, #334155 100%);
  color: #ffffff;
  font-weight: 500;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.18);
}

:deep(.el-menu-item:not(.is-active):hover),
:deep(.el-sub-menu__title:hover) {
  background-color: #f1f5f9;
}

:deep(.el-menu-item.is-active:hover) {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
}

:deep(.el-sub-menu .el-menu-item) {
  margin: 2px 10px 2px 14px;
  height: 40px;
  line-height: 40px;
  font-size: 13px;
}

:deep(.el-sub-menu.is-active .el-sub-menu__title) {
  color: #334155;
  font-weight: 500;
}

:global(.el-menu--popup) {
  min-width: 160px !important;
  border-radius: 12px !important;
  padding: 6px !important;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.12) !important;
  border: 1px solid #e2e8f0 !important;
}

:global(.el-menu--popup .el-menu-item) {
  margin: 3px !important;
  border-radius: 8px !important;
  height: 40px !important;
  line-height: 40px !important;
}

:global(.el-menu--popup .el-menu-item.is-active) {
  background: #f1f5f9 !important;
  color: #0f172a !important;
  font-weight: 500 !important;
}

.header {
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  height: 60px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.collapse-btn {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: #64748b;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.collapse-btn:hover {
  background: #f1f5f9;
  color: #334155;
}

.collapse-btn:active {
  transform: scale(0.96);
}

.collapse-btn :deep(.el-icon) {
  font-size: 20px;
}

.header-left :deep(.el-breadcrumb__inner) {
  color: #64748b;
  font-weight: 400;
}

.header-left :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: #0f172a;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
}

.admin-profile-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  background: #ffffff;
  padding: 4px 12px 4px 4px;
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.admin-profile-btn:hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.06);
}

.admin-profile-btn:active {
  transform: scale(0.98);
}

.header-avatar {
  font-size: 14px;
  font-weight: 600;
  color: #ffffff;
}

.admin-name {
  font-size: 14px;
  font-weight: 500;
  color: #334155;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-chevron {
  color: #94a3b8;
  font-size: 14px;
}

.main {
  min-height: 0;
  background: #f1f5f9;
  padding: 0;
}

@media (min-width: 660px) {
  .main {
    background-color: #e2e8f0;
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
}

.footer-content {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 14px 20px;
  border-top: 1px solid #e2e8f0;
  background: rgba(255, 255, 255, 0.85);
  font-size: 12px;
  color: #64748b;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

:deep(.admin-menu-dropdown) {
  min-width: 240px;
  padding: 10px;
  border-radius: 16px;
}

:deep(.admin-menu-dropdown .el-dropdown-menu__item) {
  border-radius: 10px;
}

.admin-menu-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 10px 12px;
}

.admin-menu-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.admin-menu-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.admin-menu-role {
  font-size: 12px;
  color: #64748b;
}

.admin-menu-divider {
  height: 1px;
  background: #e2e8f0;
  margin: 4px 0 8px;
}

.admin-menu-footer {
  padding: 0 4px 4px;
}

.logout-btn {
  width: 100%;
  height: 38px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #ffffff;
  color: #475569;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: background-color 0.2s ease, border-color 0.2s ease, color 0.2s ease;
}

.logout-btn:hover {
  background: #fef2f2;
  border-color: #fecaca;
  color: #dc2626;
}

@media (max-width: 768px) {
  .header {
    padding: 0 12px;
  }

  .header-left {
    gap: 10px;
  }

  .header-left :deep(.el-breadcrumb) {
    display: none;
  }

  .page-content {
    padding: 14px;
  }
}
</style>

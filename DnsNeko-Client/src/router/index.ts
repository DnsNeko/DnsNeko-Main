import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Home from '@/views/Home.vue'
import Login from '@/views/Login.vue'
import Register from '@/views/Register.vue'
import UserLayout from '@/layout/UserLayout.vue'
import Dashboard from '@/views/user/Dashboard.vue'
import { useUserStore } from '@/store/user'
import i18n from '@/locales'

import AdminLayout from '@/layout/AdminLayout.vue'
import AdminLogin from '@/views/admin/Login.vue'
import AdminDashboard from '@/views/admin/Dashboard.vue'

const DYNAMIC_IMPORT_ERROR_KEY = 'dnsneko:dynamic-import-reload'

function isDynamicImportError(error: unknown): boolean {
  if (!(error instanceof Error)) {
    return false
  }

  return /Failed to fetch dynamically imported module|Importing a module script failed|ERR_CACHE_READ_FAILURE/i.test(error.message)
}

const routes: Array<RouteRecordRaw> = [
  {
    path: '/',
    name: 'Home',
    component: Home,
    meta: {}
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { title: 'auth.loginTitle', guestOnly: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: { title: 'auth.registerTitleSimple', guestOnly: true }
  },
  {
    path: '/agreement',
    name: 'Agreement',
    component: () => import('@/views/public/Agreement.vue'),
    meta: { title: 'public.agreement', publicPage: true }
  },
  {
    path: '/privacy',
    name: 'Privacy',
    component: () => import('@/views/public/Privacy.vue'),
    meta: { title: 'public.privacy', publicPage: true }
  },
  {
    path: '/about',
    name: 'About',
    component: () => import('@/views/public/About.vue'),
    meta: { title: 'public.about', publicPage: true }
  },
  {
    path: '/abuse-report',
    name: 'AbuseReport',
    component: () => import('@/views/public/AbuseReport.vue'),
    meta: { title: 'public.abuseReport', publicPage: true }
  },
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: AdminLogin,
    meta: { title: '后台登录', guestOnly: true }
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, roles: ['admin'] },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: AdminDashboard,
        meta: { title: 'admin.dashboard' }
      },
      {
        path: 'statistics',
        name: 'AdminStatistics',
        component: () => import('@/views/admin/Statistics.vue'),
        meta: { title: '数据统计' }
      },
      {
        path: 'dns/account',
        name: 'AdminDnsAccount',
        component: () => import('@/views/admin/dns/Account.vue'),
        meta: { title: 'admin.dnsAccount' }
      },
      {
        path: 'domain/root',
        name: 'AdminRootDomain',
        component: () => import('@/views/admin/domain/Root.vue'),
        meta: { title: 'admin.rootDomain' }
      },
      {
        path: 'domain/audit',
        name: 'AdminDomainAudit',
        component: () => import('@/views/admin/domain/Audit.vue'),
        meta: { title: 'admin.domainAudit' }
      },
      {
        path: 'domain/list',
        name: 'AdminDomainList',
        component: () => import('@/views/admin/domain/List.vue'),
        meta: { title: 'admin.domainList' }
      },
      {
        path: 'domain/external',
        name: 'AdminExternalDomainList',
        component: () => import('@/views/admin/domain/External.vue'),
        meta: { title: '外部域名管理' }
      },
      {
        path: 'domain/content-review',
        name: 'AdminContentReview',
        component: () => import('@/views/admin/ContentReview.vue'),
        meta: { title: '内容审查' }
      },
      {
        path: 'domain/manage/:id',
        name: 'AdminDomainManage',
        component: () => import('@/views/admin/domain/DnsManage.vue'),
        meta: { title: 'admin.dnsManage' }
      },
      {
        path: 'user',
        name: 'AdminUserManage',
        component: () => import('@/views/admin/user/List.vue'),
        meta: { title: 'admin.userManage' }
      },
      {
        path: 'ticket',
        name: 'AdminTicketManage',
        component: () => import('@/views/admin/ticket/List.vue'),
        meta: { title: 'admin.ticketManage' }
      },
      {
        path: 'settings',
        name: 'AdminSettings',
        component: () => import('@/views/admin/Settings.vue'),
        meta: { title: 'admin.settings' }
      },
      {
        path: 'shop',
        name: 'AdminShop',
        component: () => import('@/views/admin/Shop.vue'),
        meta: { title: '商店管理' }
      },
      {
        path: 'message',
        name: 'AdminMessageManage',
        component: () => import('@/views/admin/message/List.vue'),
        meta: { title: 'admin.messageManage' }
      },
      {
        path: 'article',
        name: 'AdminArticleManage',
        component: () => import('@/views/admin/Article.vue'),
        meta: { title: '文章管理' }
      },
      {
        path: 'article/create',
        name: 'AdminArticleCreate',
        component: () => import('@/views/admin/ArticleEdit.vue'),
        meta: { title: '发布文章' }
      },
      {
        path: 'article/edit/:id',
        name: 'AdminArticleEdit',
        component: () => import('@/views/admin/ArticleEdit.vue'),
        meta: { title: '编辑文章' }
      },
      {
        path: ':pathMatch(.*)*',
        name: 'AdminNotFound',
        component: () => import('@/views/NotFound.vue'),
        meta: { title: 'notFound.pageTitle' }
      }
    ]
  },
  {
    path: '/user',
    component: UserLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'UserDashboard',
        component: Dashboard,
        meta: { title: 'menu.dashboard' }
      },
      {
        path: 'profile',
        name: 'UserProfile',
        component: () => import('@/views/user/Profile.vue'),
        meta: { title: 'menu.profile' }
      },
      {
        path: 'domain/list',
        name: 'DomainList',
        component: () => import('@/views/user/domain/List.vue'),
        meta: { title: 'domain.listTitle' }
      },
      {
        path: 'domain/apply',
        name: 'DomainApply',
        component: () => import('@/views/user/domain/Apply.vue'),
        meta: { title: 'domain.applyTitle' }
      },
      {
        path: 'domain/manage/:id',
        name: 'DomainManage',
        component: () => import('@/views/user/domain/Manage.vue'),
        meta: {
          title: 'domain.manage.breadcrumb',
          activeMenu: '/user/domain/list',
          breadcrumbs: [
            { title: 'domain.listTitle', path: '/user/domain/list' },
            { title: 'domain.manage.breadcrumb' }
          ]
        }
      },
      {
        path: 'domain/transfer',
        name: 'DomainTransfer',
        component: () => import('@/views/user/domain/Transfer.vue'),
        meta: { title: 'domain.transfer.title' }
      },
      {
        path: 'domain/transfer/out',
        name: 'DomainTransferOut',
        component: () => import('@/views/user/domain/TransferOut.vue'),
        meta: {
          title: 'domain.transfer.outTitle',
          activeMenu: '/user/domain/transfer',
          breadcrumbs: [
            { title: 'domain.transfer.title', path: '/user/domain/transfer' },
            { title: 'domain.transfer.outTitle' }
          ]
        }
      },
      {
        path: 'domain/transfer/in',
        name: 'DomainTransferIn',
        component: () => import('@/views/user/domain/TransferIn.vue'),
        meta: {
          title: 'domain.transfer.inTitle',
          activeMenu: '/user/domain/transfer',
          breadcrumbs: [
            { title: 'domain.transfer.title', path: '/user/domain/transfer' },
            { title: 'domain.transfer.inTitle' }
          ]
        }
      },
      {
        path: 'dns-api',
        name: 'UserDnsApi',
        component: () => import('@/views/user/DnsApi.vue'),
        meta: { title: 'dnsApi.title' }
      },
      {
        path: 'self-service-verification',
        name: 'SelfServiceVerification',
        component: () => import('@/views/user/SelfServiceVerification.vue'),
        meta: { title: 'menu.selfServiceVerification' }
      },
      {
        path: 'shop',
        name: 'UserShop',
        component: () => import('@/views/user/Shop.vue'),
        meta: { title: 'menu.shop' }
      },
      {
        path: 'ticket',
        name: 'TicketList',
        component: () => import('@/views/user/ticket/List.vue'),
        meta: { title: 'ticket.title' }
      },
      {
        path: 'ticket/create',
        name: 'TicketCreate',
        component: () => import('@/views/user/ticket/Create.vue'),
        meta: {
          title: 'ticket.create',
          activeMenu: '/user/ticket',
          breadcrumbs: [
            { title: 'ticket.title', path: '/user/ticket' },
            { title: 'ticket.create' }
          ]
        }
      },
      {
        path: 'ticket/detail/:id',
        name: 'TicketDetail',
        component: () => import('@/views/user/ticket/Detail.vue'),
        meta: {
          title: 'ticket.detail.breadcrumb',
          activeMenu: '/user/ticket',
          breadcrumbs: [
            { title: 'ticket.title', path: '/user/ticket' },
            { title: 'ticket.detail.breadcrumb' }
          ]
        }
      },
      {
        path: 'message',
        name: 'MessageList',
        component: () => import('@/views/user/message/List.vue'),
        meta: { title: 'message.title' }
      },
      {
        path: 'article',
        name: 'UserArticleList',
        component: () => import('@/views/user/article/List.vue'),
        meta: { title: 'article.title' }
      },
      {
        path: 'article/:id',
        name: 'UserArticleDetail',
        component: () => import('@/views/user/article/Detail.vue'),
        meta: {
          title: 'article.detailTitle',
          activeMenu: '/user/article',
          breadcrumbs: [
            { title: 'article.title', path: '/user/article' },
            { title: 'article.detailTitle' }
          ]
        }
      },
      {
        path: ':pathMatch(.*)*',
        name: 'UserNotFound',
        component: () => import('@/views/NotFound.vue'),
        meta: { title: 'notFound.pageTitle' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: 'notFound.pageTitle' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    if (to.meta.publicPage) {
      return { top: 0, left: 0, behavior: 'smooth' }
    }
  }
})

router.onError((error, to) => {
  if (!isDynamicImportError(error)) {
    return
  }

  const alreadyReloaded = sessionStorage.getItem(DYNAMIC_IMPORT_ERROR_KEY) === '1'
  if (alreadyReloaded) {
    sessionStorage.removeItem(DYNAMIC_IMPORT_ERROR_KEY)
    return
  }

  sessionStorage.setItem(DYNAMIC_IMPORT_ERROR_KEY, '1')
  window.location.assign(to.fullPath)
})

router.beforeEach(async (to, _from) => {
  const userStore = useUserStore()
  
  // Update document title
  const titleKey = to.meta.title as string
  const title = titleKey ? i18n.global.t(titleKey) : ''
  document.title = title ? `${title} - DnsNeko` : 'DnsNeko'

  // Admin Routes
  if (to.path.startsWith('/admin')) {
    if (to.path === '/admin/login') {
      if (userStore.isAdminLoggedIn()) {
        return '/admin/dashboard'
      } else {
        return
      }
    }

    if (to.meta.requiresAuth && !userStore.isAdminLoggedIn()) {
      return '/admin/login'
    }
    
    // Check roles if needed (though admin login implies admin role usually)
    if (to.meta.roles && Array.isArray(to.meta.roles)) {
       const adminRole = userStore.adminInfo?.role || 'user'
       if (!to.meta.roles.includes(adminRole)) {
         return '/admin/login' // Or some unauthorized page
       }
    }
    return
  }

  // User Routes
  if (to.meta.requiresAuth && !userStore.isUserLoggedIn()) {
    return '/login'
  } else if (to.meta.guestOnly && userStore.isUserLoggedIn()) {
    return '/user'
  }

  sessionStorage.removeItem(DYNAMIC_IMPORT_ERROR_KEY)
})

export default router

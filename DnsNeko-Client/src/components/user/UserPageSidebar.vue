<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Timer, Notebook } from '@element-plus/icons-vue'
import { getLoginLogs, type LoginLog } from '@/api/user'
import { getPublicArticleList, type Article } from '@/api/article'
import UserAccountSummary from './UserAccountSummary.vue'
import UserPageSidebarSkeleton from './UserPageSidebarSkeleton.vue'

const props = defineProps<{
  pageLoading?: boolean
}>()

const router = useRouter()
const { t } = useI18n()

const loading = ref(false)
const loginLogs = ref<LoginLog[]>([])
const recentArticles = ref<Article[]>([])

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

const getLoginIp = (log: LoginLog) => log.loginIp || t('domain.statusText.unknown')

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

const getLoginIpText = (log: LoginLog) => `${getLoginIp(log)} | ${formatLoginLocation(log.loginLocation)}`

const getLoginLogTooltip = (log: LoginLog) => {
  return `${getLoginIpText(log)} · ${formatMessageTime(log.loginTime)}`
}

const getArticleCategoryName = (category: string) => {
  const map: Record<string, string> = { '公告': 'notice', '活动': 'notice', '技术': 'tech', '其他': 'other' }
  const key = map[category]
  return key ? t(`article.categories.${key}`) : category
}

const getArticleBadgeClass = (category: string) => {
  const map: Record<string, string> = { '公告': 'badge-notice', '活动': 'badge-notice', '技术': 'badge-tech' }
  return map[category] || 'badge-other'
}

const formatArticleDate = (timeStr?: string) => {
  if (!timeStr) return '-'
  const date = new Date(timeStr.replace('T', ' '))
  const now = new Date()
  const pad = (num: number) => num.toString().padStart(2, '0')
  const month = pad(date.getMonth() + 1)
  const day = pad(date.getDate())
  if (date.getFullYear() === now.getFullYear()) {
    return `${month}-${day}`
  }
  return `${date.getFullYear()}-${month}-${day}`
}

const getArticleTooltip = (article: Article) => {
  return `${article.title} · ${getArticleCategoryName(article.category)} · ${formatArticleDate(article.publishTime)}`
}

const fetchSidebarData = async () => {
  loading.value = true
  try {
    const [logs, articles] = await Promise.all([
      getLoginLogs({ page: 1, size: 5 }).catch(() => ({ records: [], total: 0 })),
      getPublicArticleList({ page: 1, size: 5 }).catch(() => ({ list: [], total: 0 }))
    ])
    loginLogs.value = logs.records || []
    recentArticles.value = articles.list || []
  } catch (error) {
    console.error('Failed to fetch user page sidebar data', error)
  } finally {
    loading.value = false
  }
}

const goToProfileLogs = () => {
  router.push('/user/profile')
}

const goToArticle = (id: string) => {
  router.push(`/user/article/${id}`)
}

onMounted(() => {
  fetchSidebarData()
})

const showSkeleton = computed(() => props.pageLoading || loading.value)
</script>

<template>
  <UserPageSidebarSkeleton v-if="showSkeleton" />

  <aside v-else class="user-page-sidebar">
    <UserAccountSummary class="sidebar-panel sidebar-panel--account" />

    <el-card shadow="never" class="sidebar-panel sidebar-panel--list">
      <template #header>
        <div class="card-header">
          <div class="header-title">
            <span class="header-icon" aria-hidden="true">
              <el-icon><Timer /></el-icon>
            </span>
            <span>{{ t('dashboard.sidebar.loginLogs') }}</span>
          </div>
          <el-button class="header-action" link type="primary" @click="goToProfileLogs">
            {{ t('dashboard.sidebar.viewAllLogs') }}
          </el-button>
        </div>
      </template>
      <ul v-if="loginLogs.length > 0" class="login-log-list">
        <li
          v-for="(log, index) in loginLogs"
          :key="log.id ?? `${log.loginTime}-${log.loginIp}`"
          class="login-log-row"
          :style="{ '--row-index': index }"
          @click="goToProfileLogs"
        >
          <el-tooltip :content="getLoginLogTooltip(log)" placement="top" :show-after="300">
            <div class="login-log-line">
              <span class="login-log-ip">{{ getLoginIpText(log) }}</span>
              <span class="login-log-time">{{ formatMessageTime(log.loginTime) }}</span>
            </div>
          </el-tooltip>
        </li>
      </ul>
      <div v-else class="sidebar-empty">
        <el-empty :description="t('dashboard.sidebar.noLoginLogs')" :image-size="48" />
      </div>
    </el-card>

    <el-card shadow="never" class="sidebar-panel sidebar-panel--list">
      <template #header>
        <div class="card-header">
          <div class="header-title">
            <span class="header-icon" aria-hidden="true">
              <el-icon><Notebook /></el-icon>
            </span>
            <span>{{ t('dashboard.sidebar.recentArticles') }}</span>
          </div>
          <el-button class="header-action" link type="primary" @click="router.push('/user/article')">
            {{ t('dashboard.sidebar.viewAllArticles') }}
          </el-button>
        </div>
      </template>
      <ul v-if="recentArticles.length > 0" class="article-list">
        <li
          v-for="(article, index) in recentArticles"
          :key="article.id"
          class="article-row"
          :style="{ '--row-index': index }"
          @click="goToArticle(article.id)"
        >
          <el-tooltip :content="getArticleTooltip(article)" placement="top" :show-after="300">
            <div class="article-line">
              <span class="article-title">{{ article.title }}</span>
              <el-tag
                size="small"
                effect="plain"
                round
                :class="['article-category-tag', getArticleBadgeClass(article.category)]"
              >
                {{ getArticleCategoryName(article.category) }}
              </el-tag>
              <span class="article-time">{{ formatArticleDate(article.publishTime) }}</span>
            </div>
          </el-tooltip>
        </li>
      </ul>
      <div v-else class="sidebar-empty">
        <el-empty :description="t('dashboard.sidebar.noArticles')" :image-size="48" />
      </div>
    </el-card>
  </aside>
</template>

<style scoped>
.user-page-sidebar {
  --sidebar-radius: 16px;
  --sidebar-row-radius: 10px;
  --sidebar-accent: #3b82f6;
  --sidebar-accent-soft: rgba(59, 130, 246, 0.1);
  --sidebar-border: rgba(148, 163, 184, 0.22);
  --sidebar-surface: rgba(255, 255, 255, 0.92);
  --sidebar-ink: #0f172a;
  --sidebar-muted: #64748b;
  --sidebar-faint: #94a3b8;

  display: none;
  width: 360px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
  flex-direction: column;
  gap: 14px;
}

.sidebar-panel {
  border-radius: var(--sidebar-radius);
  overflow: hidden;
}

.sidebar-panel--list {
  border: 1px solid var(--sidebar-border);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94)),
    var(--sidebar-surface);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.8) inset,
    0 10px 28px rgba(15, 23, 42, 0.05);
}

.sidebar-panel--list :deep(.el-card__header) {
  border-bottom: 1px solid rgba(148, 163, 184, 0.16);
  background: transparent;
  padding: 14px 16px 12px;
}

.sidebar-panel--list :deep(.el-card__body) {
  padding: 8px 10px 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--sidebar-ink);
}

.header-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 8px;
  background: var(--sidebar-accent-soft);
  color: var(--sidebar-accent);
}

.header-icon .el-icon {
  font-size: 15px;
}

.header-action {
  flex-shrink: 0;
  font-weight: 600;
}

.login-log-list,
.article-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.login-log-row,
.article-row {
  border-radius: var(--sidebar-row-radius);
  cursor: pointer;
  transition:
    background-color 0.2s cubic-bezier(0.16, 1, 0.3, 1),
    transform 0.18s cubic-bezier(0.16, 1, 0.3, 1);
  animation: sidebar-row-in 0.42s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(var(--row-index, 0) * 40ms);
  border-bottom: 1px solid rgba(226, 232, 240, 0.6);
}

.login-log-row :deep(.el-tooltip__trigger),
.article-row :deep(.el-tooltip__trigger) {
  width: 100%;
  min-width: 0;
}

.login-log-row:hover,
.article-row:hover {
  background: rgba(59, 130, 246, 0.06);
}

.login-log-row:active,
.article-row:active {
  transform: scale(0.985);
  background: rgba(59, 130, 246, 0.1);
}

.login-log-row:focus-within,
.article-row:focus-within {
  outline: 2px solid rgba(59, 130, 246, 0.35);
  outline-offset: 1px;
}

.login-log-line,
.article-line {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  padding: 2px 10px;
  white-space: nowrap;
  overflow: hidden;
}

.login-log-ip,
.article-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13px;
  font-weight: 500;
  color: #334155;
  text-align: left;
}

.login-log-row:hover .login-log-ip,
.article-row:hover .article-title {
  color: var(--sidebar-ink);
}

.login-log-time,
.article-time {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 500;
  color: var(--sidebar-faint);
  font-variant-numeric: tabular-nums;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.article-category-tag {
  flex-shrink: 0;
  max-width: 72px;
  border-width: 0;
  font-weight: 600;
}

.article-category-tag :deep(.el-tag__content) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.article-category-tag.badge-notice {
  background-color: rgba(59, 130, 246, 0.12);
  color: #2563eb;
}

.article-category-tag.badge-tech {
  background-color: rgba(217, 119, 6, 0.12);
  color: #b45309;
}

.article-category-tag.badge-other {
  background-color: rgba(22, 163, 74, 0.12);
  color: #15803d;
}

.sidebar-empty {
  padding: 12px 6px 8px;
}

.sidebar-empty :deep(.el-empty__description) {
  margin-top: 8px;
  color: var(--sidebar-muted);
}

@keyframes sidebar-row-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (min-width: 1551px) {
  .user-page-sidebar {
    display: flex;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-log-row,
  .article-row {
    transition: none;
    animation: none;
  }

  .login-log-row:active,
  .article-row:active {
    transform: none;
  }
}
</style>

<template>
  <div :class="['not-found-page', { embedded }]">

    <main class="not-found-main">
      <div class="not-found-card">
        <p class="not-found-code">404</p>
        <h1 class="not-found-heading">{{ t('notFound.heading') }}</h1>
        <p class="not-found-description">{{ t('notFound.description') }}</p>

        <div class="not-found-actions">
          <el-button type="primary" @click="router.push('/')">
            {{ t('notFound.backHome') }}
          </el-button>
          <el-button v-if="dashboardPath" @click="router.push(dashboardPath)">
            {{ dashboardLabel }}
          </el-button>
          <el-button @click="goBack">
            {{ t('notFound.goBack') }}
          </el-button>
        </div>
      </div>
    </main>

  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()

const embedded = computed(() => {
  const path = route.path
  return path.startsWith('/user') || path.startsWith('/admin')
})

const dashboardPath = computed(() => {
  if (route.path.startsWith('/admin')) {
    return '/admin/dashboard'
  }
  if (route.path.startsWith('/user')) {
    return '/user'
  }
  return null
})

const dashboardLabel = computed(() => {
  if (route.path.startsWith('/admin')) {
    return t('admin.dashboard')
  }
  if (route.path.startsWith('/user')) {
    return t('menu.dashboard')
  }
  return ''
})

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push('/')
}
</script>

<style scoped>
.not-found-page {
  min-height: 100vh;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
}

.not-found-page.embedded {
  min-height: 100%;
  background: transparent;
}

.not-found-main {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
}

.embedded .not-found-main {
  padding: 32px 16px;
}

.not-found-card {
  width: 100%;
  max-width: 520px;
  text-align: center;
  padding: 48px 32px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.08);
}

.embedded .not-found-card {
  box-shadow: none;
  border: 1px solid #ebeef5;
}

.not-found-code {
  margin: 0;
  font-size: 72px;
  line-height: 1;
  font-weight: 700;
  color: #ff8c00;
  letter-spacing: 2px;
}

.not-found-heading {
  margin: 16px 0 12px;
  font-size: 28px;
  line-height: 1.3;
  color: #303133;
}

.not-found-description {
  margin: 0;
  font-size: 15px;
  line-height: 1.7;
  color: #606266;
}

.not-found-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px;
  margin-top: 32px;
}
</style>

<template>
  <div class="home-container">
    <el-container>
      <el-header class="header">
        <div class="logo">
          <el-icon :size="32" color="#409EFF"><Cloudy /></el-icon>
          <span class="logo-text">DnsNeko</span>
        </div>
        <div class="header-actions">
          <template v-if="!isLoggedIn">
            <el-button type="primary" @click="goToLogin">{{ t('home.actions.login') }}</el-button>
            <el-button @click="goToRegister">{{ t('home.actions.register') }}</el-button>
          </template>
          <template v-else>
            <el-button type="primary" @click="goToConsole">{{ t('home.actions.console') }}</el-button>
          </template>
        </div>
      </el-header>

      <el-main class="main-content">
        <div class="hero-section">
          <h1 class="hero-title">{{ t('home.title') }}</h1>
          <p class="hero-subtitle">{{ siteDescription }}</p>
          
          <div class="feature-cards">
            <el-row :gutter="20">
              <el-col :xs="24" :sm="8">
                <el-card shadow="hover" class="feature-card">
                  <template #header>
                    <div class="card-header">
                      <el-icon :size="40" color="#409EFF"><Lightning /></el-icon>
                    </div>
                  </template>
                  <h3>{{ t('home.features.fastApply') }}</h3>
                  <p>{{ t('home.features.fastApplyDesc') }}</p>
                </el-card>
              </el-col>
              
              <el-col :xs="24" :sm="8">
                <el-card shadow="hover" class="feature-card">
                  <template #header>
                    <div class="card-header">
                      <el-icon :size="40" color="#67C23A"><Setting /></el-icon>
                    </div>
                  </template>
                  <h3>{{ t('home.features.flexibleManage') }}</h3>
                  <p>{{ t('home.features.flexibleManageDesc') }}</p>
                </el-card>
              </el-col>
              
              <el-col :xs="24" :sm="8">
                <el-card shadow="hover" class="feature-card">
                  <template #header>
                    <div class="card-header">
                      <el-icon :size="40" color="#E6A23C"><Lock /></el-icon>
                    </div>
                  </template>
                  <h3>{{ t('home.features.secure') }}</h3>
                  <p>{{ t('home.features.secureDesc') }}</p>
                </el-card>
              </el-col>
            </el-row>
          </div>

          <div class="action-section">
            <template v-if="!isLoggedIn">
              <el-button type="primary" size="large" @click="goToRegister">
                {{ t('home.actions.start') }}
                <el-icon class="el-icon--right"><ArrowRight /></el-icon>
              </el-button>
            </template>
            <template v-else>
              <el-button type="primary" size="large" @click="goToConsole">
                {{ t('home.actions.myDomains') }}
                <el-icon class="el-icon--right"><ArrowRight /></el-icon>
              </el-button>
            </template>
          </div>
        </div>

        <div class="info-section">
          <el-card>
            <template #header>
              <h2>{{ t('home.supportedSuffixes') }}</h2>
            </template>
            <el-empty :description="t('home.noSuffixes')" />
          </el-card>
        </div>

        <div class="info-section">
          <el-card>
            <template #header>
              <h2>{{ t('home.usageGuide') }}</h2>
            </template>
            <el-steps direction="vertical">
              <el-step :title="t('home.steps.register')" :description="t('home.steps.registerDesc')" />
              <el-step :title="t('home.steps.apply')" :description="t('home.steps.applyDesc')" />
              <el-step :title="t('home.steps.audit')" :description="t('home.steps.auditDesc')" />
              <el-step :title="t('home.steps.config')" :description="t('home.steps.configDesc')" />
            </el-steps>
          </el-card>
        </div>
      </el-main>

      <el-footer class="footer">
        <p>{{ t('home.copyright') }}</p>
      </el-footer>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { computed, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { Cloudy, Lightning, Setting, Lock, ArrowRight } from '@element-plus/icons-vue'
import { getPublicConfig } from '@/api/common'

const router = useRouter()
const userStore = useUserStore()
const { t } = useI18n()

const isLoggedIn = computed(() => userStore.isUserLoggedIn())
const siteName = ref('DnsNeko')
const siteDescription = ref(t('home.subtitle'))

const fetchConfig = async () => {
  try {
    const config = await getPublicConfig()
    if (config.site_name) {
      siteName.value = config.site_name
      document.title = `${config.site_name} - ${t('home.title')}`
    }
    if (config.site_description) {
      siteDescription.value = config.site_description
    } else {
      siteDescription.value = t('home.subtitle') // fallback
    }
  } catch (error) {
    console.error('Failed to fetch system config', error)
  }
}

const goToLogin = () => {
  router.push('/login')
}

const goToRegister = () => {
  router.push('/register')
}

const goToConsole = () => {
  router.push('/user')
}

onMounted(() => {
  fetchConfig()
})
</script>

<style scoped>
.home-container {
  min-height: 100vh;
  /* background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); */
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  padding: 0 40px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-text {
  font-size: 24px;
  font-weight: 700;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 20px;
}

.hero-section {
  text-align: center;
  color: white;
  margin-bottom: 60px;
}

.hero-title {
  font-size: 48px;
  font-weight: 700;
  margin-bottom: 20px;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.3);
}

.hero-subtitle {
  font-size: 20px;
  margin-bottom: 50px;
  opacity: 0.95;
}

.feature-cards {
  margin-bottom: 50px;
}

.feature-card {
  text-align: center;
  height: 100%;
  transition: transform 0.3s;
}

.feature-card:hover {
  transform: translateY(-5px);
}

.card-header {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.feature-card h3 {
  font-size: 20px;
  margin-bottom: 12px;
  color: #303133;
}

.feature-card p {
  color: #606266;
  line-height: 1.6;
}

.action-section {
  margin-bottom: 40px;
}

.info-section {
  margin-bottom: 30px;
}

.info-section h2 {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.footer {
  text-align: center;
  background: rgba(255, 255, 255, 0.95);
  color: #606266;
  padding: 20px;
}

@media (max-width: 768px) {
  .header {
    padding: 0 20px;
  }

  .hero-title {
    font-size: 32px;
  }

  .hero-subtitle {
    font-size: 16px;
  }

  .feature-card {
    margin-bottom: 20px;
  }
}
</style>

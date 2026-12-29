<template>
  <PublicPageLayout>
    <article class="public-article">
      <header class="public-article__header">
        <h1 class="public-article__title">{{ t('public.aboutContent.title') }}</h1>
        <p class="public-article__meta">{{ t('public.lastUpdated') }}</p>
      </header>
      <div class="public-article__body">
        <p>{{ t('public.aboutContent.p1') }}</p>
        <p>{{ t('public.aboutContent.p2') }}</p>
        <p>{{ t('public.aboutContent.p7') }}</p>
        <p class="public-article__tagline">Ciallo～(∠・ω&lt; )</p>
        <p class="public-article__signature">DnsNeko.com | Founded in 2026-03-30</p>

        <h2>{{ t('public.aboutContent.h3') }}</h2>
        <h4>{{ t('public.aboutContent.p3', { email: 'Support@dnsneko.com' }) }}</h4>
        <h4>{{ t('public.aboutContent.p4', { email: 'Abuse@dnsneko.com' }) }}</h4>

        <h2>{{ t('public.aboutContent.h4') }}</h2>
        <div class="public-article__contributors">
          <el-tooltip effect="dark" content="www.无名.top" placement="top">
            <el-avatar src="/contributor/WuMing.jpg" />
          </el-tooltip>
          <el-tooltip effect="dark" content="TVindy" placement="top">
            <el-avatar src="/contributor/TVindy.jpg" />
          </el-tooltip>
          <el-tooltip effect="dark" content="AveNeko" placement="top">
            <el-avatar src="/contributor/AveNeko.jpg" />
          </el-tooltip>
        </div>

        <el-tooltip effect="dark" :content="t('public.aboutContent.p6')" placement="bottom">
          <div class="public-article__notice">
            <el-icon><Warning /></el-icon>
            <span>{{ t('public.aboutContent.p5') }}</span>
          </div>
        </el-tooltip>
      </div>
    </article>
  </PublicPageLayout>
</template>

<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Warning } from '@element-plus/icons-vue'
import PublicPageLayout from '@/components/public/PublicPageLayout.vue'

const { t, locale } = useI18n()

const updateTitle = () => {
  document.title = `${t('public.about')} - DnsNeko`
}

onMounted(() => {
  updateTitle()
})

watch(locale, () => {
  updateTitle()
})
</script>

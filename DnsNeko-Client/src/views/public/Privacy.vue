<template>
  <PublicLegalDocument
    :title="t('public.privacyContent.title')"
    :meta="t('public.lastUpdated')"
    doc-type="privacy"
    :breadcrumb-current="t('public.privacy')"
    :toc-items="tocItems"
    :related-links="relatedLinks"
    :reading-minutes="4"
  >
    <p class="public-doc__lead">{{ t('public.privacyContent.p1') }}</p>

    <section id="collection" class="public-doc__section">
      <h2>{{ t('public.privacyContent.h1') }}</h2>
      <p>{{ t('public.privacyContent.p2') }}</p>
      <ul>
        <li>{{ t('public.privacyContent.l1') }}</li>
        <li>{{ t('public.privacyContent.l2') }}</li>
        <li>{{ t('public.privacyContent.l3') }}</li>
        <li>{{ t('public.privacyContent.l10') }}</li>
      </ul>
    </section>

    <section id="usage" class="public-doc__section">
      <h2>{{ t('public.privacyContent.h2') }}</h2>
      <p>{{ t('public.privacyContent.p3') }}</p>
      <ul>
        <li>{{ t('public.privacyContent.l4') }}</li>
        <li>{{ t('public.privacyContent.l5') }}</li>
        <li>{{ t('public.privacyContent.l6') }}</li>
        <li>{{ t('public.privacyContent.l9') }}</li>
        <li>{{ t('public.privacyContent.l11') }}</li>
      </ul>
    </section>

    <section id="sharing" class="public-doc__section">
      <h2>{{ t('public.privacyContent.h3') }}</h2>
      <p>{{ t('public.privacyContent.p4') }}</p>
      <ul>
        <li>{{ t('public.privacyContent.l7') }}</li>
        <li>{{ t('public.privacyContent.l8') }}</li>
      </ul>
      <aside class="public-doc__callout public-doc__callout--info">
        <span class="public-doc__callout-summary">
          <el-icon aria-hidden="true"><Lock /></el-icon>
          {{ t('public.privacyContent.securityTitle') }}
        </span>
        <p>{{ t('public.privacyContent.p5') }}</p>
      </aside>
    </section>
  </PublicLegalDocument>
</template>

<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Lock } from '@element-plus/icons-vue'
import PublicLegalDocument, {
  type DocumentRelatedLink,
  type DocumentTocItem
} from '@/components/public/PublicLegalDocument.vue'

const { t, locale } = useI18n()

const tocItems: DocumentTocItem[] = [
  { id: 'collection', titleKey: 'public.privacyContent.h1' },
  { id: 'usage', titleKey: 'public.privacyContent.h2' },
  { id: 'sharing', titleKey: 'public.privacyContent.h3' }
]

const relatedLinks: DocumentRelatedLink[] = [
  {
    to: '/agreement',
    labelKey: 'public.agreement',
    descKey: 'public.document.agreementDesc'
  },
  {
    to: '/abuse-report',
    labelKey: 'public.abuseReport',
    descKey: 'public.document.abuseDesc'
  }
]

const updateTitle = () => {
  document.title = `${t('public.privacy')} - DnsNeko`
}

onMounted(() => {
  updateTitle()
})

watch(locale, () => {
  updateTitle()
})
</script>

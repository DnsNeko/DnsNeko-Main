<template>
  <PublicLegalDocument
    :title="t('public.agreementContent.title')"
    :meta="t('public.lastUpdated')"
    doc-type="agreement"
    :breadcrumb-current="t('public.agreement')"
    :toc-items="tocItems"
    :related-links="relatedLinks"
    :reading-minutes="5"
  >
    <p class="public-doc__lead">{{ t('public.agreementContent.p1') }}</p>

    <section id="service" class="public-doc__section">
      <h2>{{ t('public.agreementContent.h1') }}</h2>
      <p>{{ t('public.agreementContent.p2') }}</p>
    </section>

    <section id="responsibility" class="public-doc__section">
      <h2>{{ t('public.agreementContent.h2') }}</h2>
      <p>{{ t('public.agreementContent.p3') }}</p>
      <ul>
        <li>{{ t('public.agreementContent.l1') }}</li>
        <li>{{ t('public.agreementContent.l2') }}</li>
        <li>{{ t('public.agreementContent.l3') }}</li>
        <li>{{ t('public.agreementContent.l4') }}</li>
        <li>{{ t('public.agreementContent.l5') }}</li>
        <li>{{ t('public.agreementContent.l6') }}</li>
        <li>{{ t('public.agreementContent.l7') }}</li>
      </ul>
    </section>

    <section id="enforcement" class="public-doc__section">
      <h2>{{ t('public.agreementContent.h3') }}</h2>
      <p>{{ t('public.agreementContent.p4') }}</p>
      <aside class="public-doc__callout public-doc__callout--warning">
        <el-icon class="public-doc__callout-icon" aria-hidden="true"><WarningFilled /></el-icon>
        <p>{{ t('public.agreementContent.p5') }}</p>
      </aside>
    </section>

    <section id="advanced-domain" class="public-doc__section">
      <h2>{{ t('public.agreementContent.hAdvanced') }}</h2>
      <p>{{ t('public.agreementContent.advancedIntro') }}</p>
      <ul>
        <li>{{ t('public.agreementContent.advancedL1') }}</li>
        <li>{{ t('public.agreementContent.advancedL2') }}</li>
        <li>{{ t('public.agreementContent.advancedL3') }}</li>
        <li>{{ t('public.agreementContent.advancedL4') }}</li>
        <li>{{ t('public.agreementContent.advancedL5') }}</li>
      </ul>
      <p>{{ t('public.agreementContent.advancedPolicy') }}</p>
      <p>{{ t('public.agreementContent.advancedNote') }}</p>
    </section>

    <section id="disclaimer" class="public-doc__section">
      <h2>{{ t('public.agreementContent.h4') }}</h2>
      <p>{{ t('public.agreementContent.p6') }}</p>
      <p>{{ t('public.agreementContent.p7') }}</p>
    </section>
  </PublicLegalDocument>
</template>

<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { WarningFilled } from '@element-plus/icons-vue'
import PublicLegalDocument, {
  type DocumentRelatedLink,
  type DocumentTocItem
} from '@/components/public/PublicLegalDocument.vue'

const { t, locale } = useI18n()

const tocItems: DocumentTocItem[] = [
  { id: 'service', titleKey: 'public.agreementContent.h1' },
  { id: 'responsibility', titleKey: 'public.agreementContent.h2' },
  { id: 'enforcement', titleKey: 'public.agreementContent.h3' },
  { id: 'advanced-domain', titleKey: 'public.agreementContent.hAdvanced' },
  { id: 'disclaimer', titleKey: 'public.agreementContent.h4' }
]

const relatedLinks: DocumentRelatedLink[] = [
  {
    to: '/privacy',
    labelKey: 'public.privacy',
    descKey: 'public.document.privacyDesc'
  },
  {
    to: '/about',
    labelKey: 'public.about',
    descKey: 'public.document.aboutDesc'
  }
]

const updateTitle = () => {
  document.title = `${t('public.agreement')} - DnsNeko`
}

onMounted(() => {
  updateTitle()
})

watch(locale, () => {
  updateTitle()
})
</script>

<template>
  <PublicPageLayout>
    <div class="public-doc" :class="{ 'public-page-ready': pageReady }">
      <div
        class="public-doc__progress"
        :style="{ transform: `scaleX(${readingProgress})` }"
        aria-hidden="true"
      />

      <div class="public-doc__hero-glow" aria-hidden="true" />

      <nav class="public-doc__breadcrumb" :aria-label="t('public.document.breadcrumb')">
        <router-link to="/" class="public-doc__breadcrumb-link">{{ t('public.document.home') }}</router-link>
        <span class="public-doc__breadcrumb-sep" aria-hidden="true">/</span>
        <span class="public-doc__breadcrumb-current">{{ breadcrumbCurrent }}</span>
      </nav>

      <div class="public-doc__layout">
        <aside class="public-doc__sidebar" :aria-label="t('public.document.tableOfContents')">
          <nav class="public-doc__toc public-doc__toc--desktop">
            <h2 class="public-doc__toc-title">{{ t('public.document.onThisPage') }}</h2>
            <ol class="public-doc__toc-list">
              <li v-for="item in tocItems" :key="item.id">
                <a
                  :href="`#${item.id}`"
                  class="public-doc__toc-link"
                  :class="{ 'public-doc__toc-link--active': activeSection === item.id }"
                  @click.prevent="scrollToSection(item.id)"
                >
                  {{ t(item.titleKey) }}
                </a>
              </li>
            </ol>
          </nav>
        </aside>

        <article class="public-doc__article">
          <header class="public-doc__header">
            <span class="public-doc__badge">{{ badgeText }}</span>
            <h1 class="public-doc__title">{{ title }}</h1>
            <div class="public-doc__meta">
              <time class="public-doc__updated">{{ meta }}</time>
              <span v-if="readingMinutes" class="public-doc__reading">
                {{ t('public.document.readingTime', { minutes: readingMinutes }) }}
              </span>
            </div>
          </header>

          <details class="public-doc__toc-mobile">
            <summary class="public-doc__toc-mobile-trigger">
              <el-icon aria-hidden="true"><List /></el-icon>
              {{ t('public.document.onThisPage') }}
            </summary>
            <ol class="public-doc__toc-list">
              <li v-for="item in tocItems" :key="item.id">
                <a
                  :href="`#${item.id}`"
                  class="public-doc__toc-link"
                  @click.prevent="scrollToSection(item.id)"
                >
                  {{ t(item.titleKey) }}
                </a>
              </li>
            </ol>
          </details>

          <div class="public-doc__body">
            <slot />
          </div>

          <footer v-if="relatedLinks.length" class="public-doc__footer">
            <h2 class="public-doc__footer-title">{{ t('public.document.relatedDocuments') }}</h2>
            <div class="public-doc__related">
              <router-link
                v-for="link in relatedLinks"
                :key="link.to"
                :to="link.to"
                class="public-doc__related-card"
              >
                <span class="public-doc__related-label">{{ t(link.labelKey) }}</span>
                <span class="public-doc__related-desc">{{ t(link.descKey) }}</span>
                <el-icon class="public-doc__related-arrow" aria-hidden="true"><ArrowRight /></el-icon>
              </router-link>
            </div>
          </footer>
        </article>
      </div>

      <Transition name="public-doc-fade">
        <button
          v-show="showBackToTop"
          type="button"
          class="public-doc__back-top"
          :aria-label="t('public.document.backToTop')"
          @click="scrollToTop"
        >
          <el-icon><Top /></el-icon>
        </button>
      </Transition>
    </div>
  </PublicPageLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ArrowRight, List, Top } from '@element-plus/icons-vue'
import PublicPageLayout from '@/components/public/PublicPageLayout.vue'
import { usePublicPageEnter } from '@/composables/usePublicPageEnter'

export interface DocumentTocItem {
  id: string
  titleKey: string
}

export interface DocumentRelatedLink {
  to: string
  labelKey: string
  descKey: string
}

const props = withDefaults(defineProps<{
  title: string
  meta: string
  docType: 'agreement' | 'privacy' | 'about'
  breadcrumbCurrent: string
  tocItems: DocumentTocItem[]
  relatedLinks?: DocumentRelatedLink[]
  readingMinutes?: number
}>(), {
  relatedLinks: () => [],
  readingMinutes: 0
})

const { t } = useI18n()
const { pageReady } = usePublicPageEnter()

const activeSection = ref('')
const showBackToTop = ref(false)
const readingProgress = ref(0)

let observer: IntersectionObserver | null = null

const badgeText = computed(() => {
  switch (props.docType) {
    case 'agreement':
      return t('public.document.legalBadge')
    case 'privacy':
      return t('public.document.privacyBadge')
    case 'about':
      return t('public.document.aboutBadge')
    default:
      return ''
  }
})

const scrollToSection = (id: string) => {
  const el = document.getElementById(id)
  if (!el) return
  el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  history.replaceState(null, '', `#${id}`)
}

const scrollToTop = () => {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleScroll = () => {
  showBackToTop.value = window.scrollY > 480

  const scrollTop = window.scrollY
  const docHeight = document.documentElement.scrollHeight - window.innerHeight
  readingProgress.value = docHeight > 0 ? Math.min(1, scrollTop / docHeight) : 0
}

const setupObserver = () => {
  observer?.disconnect()

  const sectionIds = props.tocItems.map(item => item.id)
  const elements = sectionIds
    .map(id => document.getElementById(id))
    .filter((el): el is HTMLElement => el !== null)

  if (!elements.length) return

  observer = new IntersectionObserver(
    entries => {
      const visible = entries
        .filter(entry => entry.isIntersecting)
        .sort((a, b) => b.intersectionRatio - a.intersectionRatio)

      if (visible.length > 0) {
        activeSection.value = visible[0].target.id
      }
    },
    { rootMargin: '-20% 0px -65% 0px', threshold: [0, 0.25, 0.5, 1] }
  )

  elements.forEach(el => observer?.observe(el))
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll, { passive: true })
  handleScroll()
})

watch(pageReady, ready => {
  if (!ready) return

  setupObserver()
  handleScroll()

  if (window.location.hash) {
    const id = window.location.hash.slice(1)
    requestAnimationFrame(() => scrollToSection(id))
  }
}, { immediate: true })

onUnmounted(() => {
  observer?.disconnect()
  window.removeEventListener('scroll', handleScroll)
})
</script>

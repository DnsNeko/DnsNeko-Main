<template>
  <div class="public-shell" :class="shellClass">
    <PublicPageHeader :variant="headerVariant" />

    <main class="public-shell-main">
      <slot name="hero" />
      <div
        class="public-shell-body"
        :class="{
          'public-shell-body--wide': wide,
          'public-shell-body--flush': flush
        }"
      >
        <slot />
      </div>
    </main>

    <PublicPageFooter v-if="showFooter" :variant="footerVariant" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import PublicPageHeader from '@/components/public/PublicPageHeader.vue'
import PublicPageFooter from '@/components/public/PublicPageFooter.vue'
import './public-design.css'

const props = withDefaults(defineProps<{
  headerVariant?: 'public' | 'landing'
  footerVariant?: 'compact' | 'full'
  tone?: 'default' | 'hero'
  wide?: boolean
  flush?: boolean
  showFooter?: boolean
}>(), {
  headerVariant: 'public',
  footerVariant: 'full',
  tone: 'default',
  wide: false,
  flush: false,
  showFooter: true
})

const shellClass = computed(() => ({
  'public-shell--hero': props.tone === 'hero'
}))
</script>

<style scoped>
.public-shell {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--pub-canvas);
  color: var(--pub-ink);
  font-family: var(--pub-font);
}

.public-shell--hero {
  background: var(--pub-canvas);
}

.public-shell-main {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.public-shell-body {
  width: 100%;
  max-width: var(--pub-max-width);
  margin: 0 auto;
  padding: 0 24px 48px;
  box-sizing: border-box;
}

.public-shell-body--wide {
  max-width: var(--pub-max-width);
}

.public-shell-body--flush {
  padding-top: 0;
}

@media (max-width: 768px) {
  .public-shell-body {
    padding: 0 20px 32px;
  }
}
</style>

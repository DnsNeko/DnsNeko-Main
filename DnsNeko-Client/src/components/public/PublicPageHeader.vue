<template>
  <header
    class="top-nav"
    :class="{
      'top-nav--landing': variant === 'landing',
      'top-nav--scrolled': isScrolled
    }"
  >
    <div class="top-nav__inner">
      <router-link to="/" class="top-nav__brand" aria-label="DnsNeko">
        <img src="/picture/DnsNekoWB.svg" alt="DnsNeko" class="top-nav__logo" width="32" height="32">
        <span class="top-nav__wordmark">DnsNeko</span>
      </router-link>

      <div class="top-nav__end">
        <nav v-if="variant === 'public'" class="nav-pill-group" aria-label="Public page navigation">
          <router-link to="/agreement">{{ t('public.agreement') }}</router-link>
          <router-link to="/privacy">{{ t('public.privacy') }}</router-link>
          <router-link to="/about">{{ t('public.about') }}</router-link>
          <router-link to="/abuse-report" class="nav-pill-group__link--alert">{{ t('public.abuseReport') }}</router-link>
        </nav>

        <details
          v-if="variant === 'public'"
          ref="mobileMenuRef"
          class="top-nav__mobile-menu"
        >
          <summary class="top-nav__menu-trigger" aria-label="Menu">
            <span class="top-nav__menu-bar" aria-hidden="true" />
            <span class="top-nav__menu-bar" aria-hidden="true" />
            <span class="top-nav__menu-bar" aria-hidden="true" />
          </summary>
          <nav class="top-nav__mobile-links" aria-label="Public page navigation">
            <router-link to="/agreement" @click="closeMobileMenu">{{ t('public.agreement') }}</router-link>
            <router-link to="/privacy" @click="closeMobileMenu">{{ t('public.privacy') }}</router-link>
            <router-link to="/about" @click="closeMobileMenu">{{ t('public.about') }}</router-link>
            <router-link to="/abuse-report" class="top-nav__mobile-link--alert" @click="closeMobileMenu">
              {{ t('public.abuseReport') }}
            </router-link>
          </nav>
        </details>

        <div class="top-nav__actions">
          <el-dropdown trigger="hover" @command="handleLanguageChange">
            <button class="top-nav__lang" type="button" :aria-label="languageLabel">
              <span class="top-nav__lang-full">{{ languageLabel }}</span>
              <span class="top-nav__lang-short">{{ languageShort }}</span>
              <el-icon class="top-nav__lang-icon"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="zh-CN">中文</el-dropdown-item>
                <el-dropdown-item command="en-US">English</el-dropdown-item>
                <el-dropdown-item command="ja-JP">日本語</el-dropdown-item>
                <el-dropdown-item command="ko-KR">한국어</el-dropdown-item>
                <el-dropdown-item command="ru-RU">Русский</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <button
            class="top-nav__cta"
            type="button"
            :aria-label="t('public.backHome')"
            @click="router.push('/')"
          >
            <span class="top-nav__cta-text">{{ t('public.backHome') }}</span>
            <el-icon class="top-nav__cta-icon" aria-hidden="true"><HomeFilled /></el-icon>
          </button>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ArrowDown, HomeFilled } from '@element-plus/icons-vue'

withDefaults(defineProps<{
  variant?: 'public' | 'landing'
}>(), {
  variant: 'public'
})

const router = useRouter()
const route = useRoute()
const { t, locale } = useI18n()

const isScrolled = ref(false)
const mobileMenuRef = ref<HTMLDetailsElement | null>(null)

const languageLabels: Record<string, string> = {
  'zh-CN': '中文',
  'en-US': 'English',
  'ja-JP': '日本語',
  'ko-KR': '한국어',
  'ru-RU': 'Русский'
}

const languageShortLabels: Record<string, string> = {
  'zh-CN': '中',
  'en-US': 'EN',
  'ja-JP': '日',
  'ko-KR': 'KO',
  'ru-RU': 'RU'
}

const languageLabel = computed(() => languageLabels[locale.value] || 'Language')
const languageShort = computed(() => languageShortLabels[locale.value] || 'Lang')

const closeMobileMenu = () => {
  if (mobileMenuRef.value) {
    mobileMenuRef.value.open = false
  }
}

const handleLanguageChange = (lang: string | number | object) => {
  const nextLang = String(lang)
  locale.value = nextLang
  localStorage.setItem('language', nextLang)
}

const handleScroll = () => {
  isScrolled.value = window.scrollY > 8
}

onMounted(() => {
  window.addEventListener('scroll', handleScroll, { passive: true })
  handleScroll()
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

watch(() => route.path, () => {
  closeMobileMenu()
})
</script>

<style scoped>
header {
  font-family: 'main', var(--pub-font);
}

.top-nav {
  position: sticky;
  top: 0;
  z-index: 30;
  width: 100%;
  max-width: 100vw;
  background: rgba(255, 255, 255, 0.88);
  border-bottom: 1px solid transparent;
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  transition: border-color 0.25s ease, box-shadow 0.25s ease, background-color 0.25s ease;
}

.top-nav--scrolled {
  border-bottom-color: var(--pub-hairline-soft);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 1px 0 rgba(17, 17, 17, 0.04);
}

.top-nav__inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  width: 100%;
  max-width: var(--pub-max-width);
  height: 64px;
  margin: 0 auto;
  padding: 0 24px;
  box-sizing: border-box;
  min-width: 0;
}

.top-nav__end {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  margin-left: auto;
}

.top-nav__brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  color: var(--pub-ink);
  text-decoration: none;
  flex-shrink: 0;
  transition: opacity 0.2s ease;
}

.top-nav__brand:hover {
  opacity: 0.82;
}

.top-nav__brand:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 3px;
  border-radius: 4px;
}

.top-nav__logo {
  display: block;
  width: 42px;
  height: 42px;
}

.top-nav__wordmark {
  /* font-family: title, var(--pub-display); */
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.3px;
  line-height: 1;
  white-space: nowrap;
  font-family: title;
}

.nav-pill-group {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
  padding: 6px;
  border-radius: 12px;
  background: var(--pub-surface-soft);
  flex-shrink: 1;
}

.nav-pill-group a {
  display: inline-flex;
  align-items: center;
  min-height: 36px;
  padding: 8px 14px;
  border-radius: var(--pub-radius-md);
  font-family: var(--pub-font);
  font-size: 14px;
  font-weight: 500;
  line-height: 1.4;
  color: var(--pub-muted);
  text-decoration: none;
  white-space: nowrap;
  transition: color 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease;
}

.nav-pill-group a:hover {
  color: var(--pub-ink);
  background: rgba(255, 255, 255, 0.72);
}

.nav-pill-group a:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 1px;
}

.nav-pill-group a.router-link-active {
  background: var(--pub-canvas);
  color: var(--pub-ink);
  box-shadow: 0 1px 3px rgba(17, 17, 17, 0.07);
}

.nav-pill-group__link--alert {
  color: var(--pub-error) !important;
}

.nav-pill-group__link--alert:hover {
  color: #dc2626 !important;
}

.top-nav__mobile-menu {
  display: none;
  position: relative;
}

.top-nav__menu-trigger {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  width: 40px;
  height: 40px;
  padding: 0 10px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-md);
  background: var(--pub-canvas);
  cursor: pointer;
  list-style: none;
  transition: border-color 0.2s ease, background-color 0.2s ease;
}

.top-nav__menu-trigger::-webkit-details-marker {
  display: none;
}

.top-nav__menu-trigger:hover {
  border-color: var(--pub-muted-soft);
  background: var(--pub-surface-soft);
}

.top-nav__menu-trigger:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 2px;
}

.top-nav__menu-bar {
  display: block;
  width: 100%;
  height: 2px;
  border-radius: 1px;
  background: var(--pub-ink);
  transition: transform 0.2s ease, opacity 0.2s ease;
}

.top-nav__mobile-menu[open] .top-nav__menu-bar:nth-child(1) {
  transform: translateY(7px) rotate(45deg);
}

.top-nav__mobile-menu[open] .top-nav__menu-bar:nth-child(2) {
  opacity: 0;
}

.top-nav__mobile-menu[open] .top-nav__menu-bar:nth-child(3) {
  transform: translateY(-7px) rotate(-45deg);
}

.top-nav__mobile-links {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  z-index: 40;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 200px;
  padding: 8px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-lg);
  background: var(--pub-canvas);
  box-shadow: 0 12px 32px rgba(17, 17, 17, 0.1);
}

.top-nav__mobile-links a {
  display: block;
  padding: 10px 14px;
  border-radius: var(--pub-radius-md);
  font-size: 14px;
  font-weight: 500;
  line-height: 1.4;
  color: var(--pub-body);
  text-decoration: none;
  transition: color 0.2s ease, background-color 0.2s ease;
}

.top-nav__mobile-links a:hover {
  background: var(--pub-surface-soft);
  color: var(--pub-ink);
}

.top-nav__mobile-links a.router-link-active {
  background: var(--pub-surface-soft);
  color: var(--pub-ink);
  font-weight: 600;
}

.top-nav__mobile-link--alert {
  color: var(--pub-error) !important;
}

.top-nav__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex-shrink: 0;
}

.top-nav__lang-short {
  display: none;
}

.top-nav__lang-full {
  display: inline;
}

.top-nav__cta-icon {
  display: none;
  font-size: 16px;
}

.top-nav__cta-text {
  display: inline;
}

.top-nav__lang {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 40px;
  padding: 0 14px;
  border: 1px solid var(--pub-hairline);
  border-radius: var(--pub-radius-md);
  background: var(--pub-canvas);
  color: var(--pub-body);
  font-family: var(--pub-font);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: border-color 0.2s ease, background-color 0.2s ease, color 0.2s ease;
}

.top-nav__lang:hover {
  border-color: var(--pub-muted-soft);
  background: var(--pub-surface-soft);
  color: var(--pub-ink);
}

.top-nav__lang:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 2px;
}

.top-nav__lang-icon {
  font-size: 12px;
  transition: transform 0.2s ease;
}

.top-nav__lang:hover .top-nav__lang-icon {
  transform: translateY(1px);
}

.top-nav__cta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 40px;
  padding: 12px 20px;
  border: none;
  border-radius: var(--pub-radius-md);
  background: var(--pub-ink);
  color: var(--pub-on-dark);
  font-family: var(--pub-font);
  font-size: 14px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  transition: background-color 0.22s ease, transform 0.15s ease, box-shadow 0.22s ease;
}

.top-nav__cta:hover {
  background: var(--pub-primary-active);
  box-shadow: 0 4px 14px rgba(17, 17, 17, 0.18);
}

.top-nav__cta:active {
  transform: scale(0.98);
}

.top-nav__cta:focus-visible {
  outline: 2px solid var(--pub-ink);
  outline-offset: 2px;
}

@media (max-width: 1100px) {
  .nav-pill-group {
    display: none;
  }

  .top-nav__mobile-menu {
    display: block;
  }
}

@media (max-width: 768px) {
  .top-nav__inner {
    gap: 12px;
    padding: 0 16px;
  }

  .top-nav__end {
    gap: 8px;
  }

  .top-nav__lang-full {
    display: none;
  }

  .top-nav__lang-short {
    display: inline;
  }

  .top-nav__lang {
    min-height: 36px;
    padding: 0 10px;
    font-size: 13px;
  }

  .top-nav__lang-icon {
    display: none;
  }

  .top-nav__cta {
    min-height: 36px;
    padding: 10px 14px;
    font-size: 13px;
  }

  .top-nav__logo {
    width: 34px;
    height: 34px;
  }

  .top-nav__wordmark {
    font-size: 20px;
  }

  .top-nav__brand {
    gap: 6px;
  }
}

@media (max-width: 480px) {
  .top-nav__inner {
    gap: 8px;
    padding: 0 12px;
  }

  /* .top-nav__wordmark {
    display: none;
  } */

  .top-nav__actions {
    gap: 6px;
  }

  .top-nav__cta-text {
    display: none;
  }

  .top-nav__cta-icon {
    display: inline-flex;
  }

  .top-nav__cta {
    width: 36px;
    min-width: 36px;
    padding: 0;
  }

  .top-nav__lang {
    min-width: 36px;
    /* padding: 0 8px; */
  }
}

@media (prefers-reduced-motion: reduce) {
  .top-nav,
  .top-nav__brand,
  .nav-pill-group a,
  .top-nav__lang,
  .top-nav__lang-icon,
  .top-nav__cta,
  .top-nav__menu-bar,
  .top-nav__mobile-links a,
  .top-nav__menu-trigger {
    transition: none;
  }
}
</style>

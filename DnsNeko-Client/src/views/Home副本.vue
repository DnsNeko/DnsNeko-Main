<template>
  <div class="home-v2" data-phone-cc-input="1">
    <div id="header-holder" class="main-header">
      <div class="bg-animation">
        <div class="hero-orbit hero-orbit--a" aria-hidden="true"></div>
        <div class="hero-orbit hero-orbit--b" aria-hidden="true"></div>
        <div class="hero-grid" aria-hidden="true"></div>
        <div class="graphic-show">
          <img class="fix-size home-preload-image" src="/picture/00074-4069378009.png" alt="DnsNeko Home Illustration A" decoding="async">
          <img class="img img1 home-preload-image" src="/picture/00074-4069378009.png" alt="DnsNeko Home Illustration B" decoding="async">
        </div>
      </div>
      <section id="header" class="container-fluid">
        <div class="container">
          <ul class="top-nav">
            <li>
              <el-dropdown trigger="hover" @command="handleLanguageChange">
                <a href="#" class="top-nav-link top-nav-link--lang" data-toggle="popover" id="languageChooser">
                  <svg class="top-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <circle cx="12" cy="12" r="10"></circle>
                    <path d="M2 12h20"></path>
                    <path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"></path>
                  </svg>
                  Language
                </a>
                <template #dropdown>
                  <el-dropdown-menu style="margin-bottom: 0;">
                    <el-dropdown-item command="zh-CN">中文</el-dropdown-item>
                    <el-dropdown-item command="en-US">English</el-dropdown-item>
                    <el-dropdown-item command="ja-JP">日本語</el-dropdown-item>
                    <el-dropdown-item command="ko-KR">한국어</el-dropdown-item>
                    <el-dropdown-item command="ru-RU">Русский</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </li>
            <li>
              <RouterLink to="/login" class="top-nav-link">{{ t('home.landing.nav.login') }}</RouterLink>
            </li>
            <li>
              <RouterLink to="/register" class="top-nav-link top-nav-link--cta">{{ t('home.landing.nav.register') }}</RouterLink>
            </li>
            <li class="support-button-holder support-dropdown">
              <a class="support-button" href="#">{{ t('home.landing.nav.about') }}</a>
              <ul class="dropdown-menu">
                <li>
                  <RouterLink to="/agreement"><i class="fas fa-book"></i>{{ t('home.landing.nav.userAgreement') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/privacy"><i class="fas fa-signal"></i>{{ t('home.landing.nav.privacyPolicy') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/about"><i class="far fa-bullhorn"></i>{{ t('home.landing.nav.aboutUs') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/abuse-report" class="dropdown-link--danger"><i class="far fa-bullhorn"></i>{{ t('home.landing.footer.abuseReport') }}
                  </RouterLink>
                </li>
              </ul>
            </li>
          </ul>
          <a href="/" class="logo logo-v2" aria-label="DnsNeko">
            <img :src="logoUrl" height="35" alt="DnsNeko Logo" class="logo-img" />
            <span class="logo-text">DnsNeko</span>
          </a>
        </div>
      </section>

      <div id="top-content" class="container-fluid">
        <div class="container">
          <div class="row">
            <div class="col-md-6">
              <div id="main-slider">
                <div class="slide">
                  <div class="noti-holder">
                    <RouterLink to="/register" class="hero-pill" aria-label="可选后缀 .os.kg .tw.kg .zh.kg">
                      <span class="hero-pill-badge">
                        <svg class="hero-pill-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                          <path d="M12 2l2.39 4.84L20 8l-4 3.9.94 5.5L12 14.77 7.06 17.4 8 11.9 4 8l5.61-1.16L12 2z"></path>
                        </svg>
                        {{ t('home.landing.badge.suffix') }}
                      </span>
                      <span class="hero-pill-text">{{ t('home.landing.badge.suffixDesc') }}</span>
                      <svg class="hero-pill-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="M5 12h14"></path>
                        <path d="M13 5l7 7-7 7"></path>
                      </svg>
                    </RouterLink>
                  </div>
                  <h1 class="big-title">
                    <span class="main-title">DnsNeko</span>
                    <span class="hero-title-line">{{ t('home.landing.hero.title') }}</span>
                  </h1>
                  <p class="main-title hero-lead">{{ t('home.landing.hero.subtitle') }}</p>
                  <div class="btn-holder hero-actions">
                    <RouterLink to="/login" class="ybtn hero-btn hero-btn--primary">
                      <span>{{ t('home.landing.hero.loginNow') }}</span>
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="M5 12h14"></path>
                        <path d="M13 5l7 7-7 7"></path>
                      </svg>
                    </RouterLink>
                    <RouterLink to="/register" class="ybtn hero-btn hero-btn--ghost">
                      <span>{{ t('home.landing.hero.registerNow') }}</span>
                    </RouterLink>
                  </div>
                  <ul class="hero-trust" :aria-label="t('home.landing.hero.trustAria')">
                    <li v-for="item in heroTrustItems" :key="item">
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <path d="M20 6L9 17l-5-5"></path>
                      </svg>
                      <span>{{ item }}</span>
                    </li>
                  </ul>
                </div>
              </div>
            </div>
            <div class="col-md-6">
              <div class="hero-visual">
                <div class="hero-visual-glow" aria-hidden="true"></div>
                <img class="header-graphic home-hero-image" src="/picture/graphic1.png" alt="Home Top Placeholder" decoding="async" />
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div id="optional-suffixes" class="container-fluid">
      <div class="container">
        <div class="row">
          <div class="col-md-12">
            <div class="row-title">{{ t('home.landing.suffixSection.title') }}</div>
            <div class="row-subtitle">{{ t('home.landing.suffixSection.subtitle') }}</div>
          </div>
        </div>
        <div class="suffix-grid">
          <div class="suffix-item">
            <div class="suffix-card suffix-card--recommended">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>OS.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span class="highlight">O</span>pen<span class="highlight">S</span>ource，<span
                    class="highlight">O</span>perating<span class="highlight">S</span>ystem
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.oskgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
          <div class="suffix-item">
            <div class="suffix-card">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>ZH.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span class="highlight">Z</span>one<span class="highlight">H</span>ub，<span
                    class="highlight">Z</span>ero<span class="highlight">H</span>assle
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.zhkgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
          <div class="suffix-item">
            <div class="suffix-card">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>TW.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span class="highlight">T</span>eam<span class="highlight">W</span>ork，<span
                    class="highlight">T</span>rigger<span class="highlight">W</span>arning
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.twkgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div id="domain-search" class="container-fluid">
      <div class="container">

          <div class="domain-search-header">
            <span class="domain-search-kicker">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="8"></circle>
                <path d="M21 21l-4.35-4.35"></path>
              </svg>
              {{ t('home.landing.domainSearch.kicker') }}
            </span>
            <div class="row-title domain-search-title">{{ t('home.landing.domainSearch.title') }}</div>
            <div class="row-subtitle domain-search-subtitle">{{ t('home.landing.domainSearch.subtitle') }}</div>
          </div>
          <div class="domain-search-box">
            <el-input
              v-model="domainSearchPrefix"
              size="large"
              maxlength="63"
              clearable
              :placeholder="t('home.landing.domainSearch.placeholder')"
              @input="domainSearchPrefix = domainSearchPrefix.toLowerCase().trim()"
              @keyup.enter="handleDomainSearch"
            >
              <template #append>{{ t('home.landing.domainSearch.suffix') }}</template>
              <template #prepend>https://</template>
            </el-input>
            <el-button type="primary" size="large" class="domain-search-button" :loading="domainSearchLoading" @click="handleDomainSearch">
              <svg v-if="!domainSearchLoading" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="8"></circle>
                <path d="M21 21l-4.35-4.35"></path>
              </svg>
              <span>{{ t('home.landing.domainSearch.searchNow') }}</span>
            </el-button>
          </div>
          <div v-if="domainSearchResults.length > 0" class="domain-search-results">
            <div
              v-for="item in domainSearchResults"
              :key="item.fullDomain"
              class="domain-result-card"
              :class="{ 'domain-result-card--available': item.available }"
            >
              <div class="domain-result-main">
                <span class="domain-result-status-dot" :class="{ 'is-available': item.available }" aria-hidden="true"></span>
                <div>
                  <div class="domain-result-name">{{ item.fullDomain.toUpperCase() }}</div>
                  <div class="domain-result-reason">{{ item.reason }}</div>
                </div>
              </div>
              <RouterLink v-if="item.available" to="/register" class="domain-result-action">
                <span>{{ t('home.landing.domainSearch.registerNow') }}</span>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M5 12h14"></path>
                  <path d="M13 5l7 7-7 7"></path>
                </svg>
              </RouterLink>
              <span v-else class="domain-result-status">{{ t('home.landing.domainSearch.unavailable') }}</span>
            </div>
          </div>

      </div>
    </div>

    <div id="more-features" class="container-fluid">
      <div class="bg-color"></div>
      <div class="container">
        <div class="row">
          <div class="col-md-12">
            <span class="row-kicker">CORE SERVICE</span>
            <div class="row-title">{{ t('home.landing.featureSection.title') }}</div>
            <div class="row-subtitle">{{ t('home.landing.featureSection.subtitle') }}</div>
          </div>
        </div>
        <div class="mfeature-grid">
          <div class="mfeature-card mfeature-card--free">
            <div class="mfeature-icon-wrap">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="12" cy="8" r="6"></circle>
                <path d="M15.477 12.89L17 22l-5-3-5 3 1.523-9.11"></path>
              </svg>
            </div>
            <div class="mfeature-title">{{ t('home.landing.featureSection.items.freeTitle') }}</div>
            <div class="mfeature-details">{{ t('home.landing.featureSection.items.freeDesc') }}</div>
            <div class="mfeature-accent" aria-hidden="true"></div>
          </div>
          <div class="mfeature-card mfeature-card--dns">
            <div class="mfeature-icon-wrap">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path>
                <path d="M3.27 6.96L12 12.01l8.73-5.05"></path>
                <path d="M12 22.08V12"></path>
              </svg>
            </div>
            <div class="mfeature-title">{{ t('home.landing.featureSection.items.dnsTitle') }}</div>
            <div class="mfeature-details">{{ t('home.landing.featureSection.items.dnsDesc') }}</div>
            <div class="mfeature-accent" aria-hidden="true"></div>
          </div>
          <div class="mfeature-card mfeature-card--support">
            <div class="mfeature-icon-wrap">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path>
              </svg>
            </div>
            <div class="mfeature-title">{{ t('home.landing.featureSection.items.supportTitle') }}</div>
            <div class="mfeature-details">{{ t('home.landing.featureSection.items.supportDesc') }}</div>
            <div class="mfeature-accent" aria-hidden="true"></div>
          </div>
        </div>
      </div>
    </div>

    <!-- <div id="main-body-holder" class="container-fluid">
      <section id="main-body">
        <div class="container">
          <div class="row">
            <div class="col-xs-12 main-content">
            </div>
            <div class="clearfix"></div>
          </div>
        </div>
      </section>
    </div> -->

    <div id="message2" class="container-fluid message-area normal-bg boxed cta-section">
      <div class="container">
        <div class="cta-card">
          <div class="cta-card-bg" aria-hidden="true">
            <div class="cta-orb cta-orb--a"></div>
            <div class="cta-orb cta-orb--b"></div>
          </div>
          <div class="cta-content">
            <div class="cta-text">
              <div class="text-other-color1 cta-title">{{ t('home.landing.cta.title') }}</div>
              <div class="text-other-color2 cta-subtitle">{{ t('home.landing.cta.subtitle') }}</div>
            </div>
            <div class="cta-actions">
              <RouterLink to="/register" class="ybtn cta-btn cta-btn--primary">
                <span>{{ t('home.landing.cta.createAccount') }}</span>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M5 12h14"></path>
                  <path d="M13 5l7 7-7 7"></path>
                </svg>
              </RouterLink>
              <RouterLink to="/agreement" class="ybtn cta-btn cta-btn--ghost">
                <span>{{ t('home.landing.cta.userAgreement') }}</span>
              </RouterLink>
            </div>
          </div>
        </div>
      </div>
    </div>

    <img class="footer-img home-footer-image" src="/picture/00078-13969072283.png" alt="DnsNeko Footer Illustration" decoding="async">

    <div id="footer" class="container-fluid footer-v2">
      <div class="container">
        <div class="footer-grid">
          <div class="footer-col footer-col--brand">
            <a href="/" class="footer-logo" aria-label="DnsNeko">
              <img src="/picture/DnsNekoW.svg" width="64" alt="DnsNeko Logo" decoding="async">
              <span class="footer-logo-text">DnsNeko</span>
            </a>
            <h4>{{ t('home.landing.footer.brandTitle') }}</h4>
            <p>{{ t('home.landing.footer.brandDesc') }}</p>
          </div>
          <div class="footer-col">
            <h4>{{ t('home.landing.footer.linksTitle') }}</h4>
            <ul class="footer-menu">
              <li>
                <RouterLink to="/agreement">
                  {{ t('home.landing.footer.userAgreement') }}
                </RouterLink>
              </li>
              <li>
                <RouterLink to="/privacy">
                  {{ t('home.landing.footer.privacyPolicy') }}
                </RouterLink>
              </li>
              <li>
                <RouterLink to="/about">
                  {{ t('home.landing.footer.aboutUs') }}
                </RouterLink>
              </li>
              <li>
                <RouterLink to="/abuse-report" class="footer-link--danger">
                  {{ t('home.landing.footer.abuseReport') }}
                </RouterLink>
              </li>
            </ul>
          </div>
          <div class="footer-col">
            <h4>{{ t('home.landing.footer.contactTitle') }}</h4>
            <ul class="footer-menu">
              <li>
                <a href="mailto:Support@dnsneko.com" class="footer-contact">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path>
                    <path d="M22 6l-10 7L2 6"></path>
                  </svg>
                  <span>Support@DnsNeko.com</span>
                </a>
              </li>
              <li>
                <a href="mailto:Abuse@dnsneko.com" class="footer-contact">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path>
                    <path d="M22 6l-10 7L2 6"></path>
                  </svg>
                  <span>Abuse@DnsNeko.com</span>
                </a>
              </li>
            </ul>
          </div>
        </div>
        <div class="footer-bottom">
          <span class="footer-copyright">© 2026 DnsNeko · All Rights Reserved.</span>
          <span class="footer-meta">Free Subdomain Distribution Platform</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { searchDomainAvailability, type DomainAvailabilityResult } from '@/api/domain'

const name = 'DnsNeko'
const logoUrl = '/picture/DnsNekoWW.svg'

const { t, tm, rt, locale } = useI18n()
const domainSearchPrefix = ref('')
const domainSearchLoading = ref(false)
const domainSearchResults = ref<DomainAvailabilityResult[]>([])

const heroTrustItems = computed<string[]>(() => {
  // re-read on locale change
  void locale.value
  const raw = tm('home.landing.hero.trust') as unknown
  if (Array.isArray(raw)) {
    return (raw as unknown[]).map((item) => {
      try {
        return rt(item as any)
      } catch {
        return String(item)
      }
    })
  }
  return []
})

const handleLanguageChange = (lang: string) => {
  locale.value = lang
  localStorage.setItem('language', lang)
}

const updateTitle = () => {
  document.title = `${name} - ${t('home.landing.pageTitleSuffix')}`
}

const handleDomainSearch = async () => {
  const prefix = domainSearchPrefix.value.trim().toLowerCase()
  if (!prefix) {
    ElMessage.warning(t('home.landing.domainSearch.inputPrefix'))
    return
  }
  if (prefix.includes('.')) {
    domainSearchResults.value = []
    ElMessage.warning(t('home.landing.domainSearch.onlyFirstLevel'))
    return
  }
  domainSearchLoading.value = true
  try {
    const res = await searchDomainAvailability(prefix, locale.value)
    domainSearchResults.value = res.results || []
  } finally {
    domainSearchLoading.value = false
  }
}

onMounted(() => {
  updateTitle()
})

watch(locale, () => {
  updateTitle()
})
</script>

<style scoped>
@import url('/css/all.min.css');
@import url('/css/style.css');
@import url('/css/styles-modified.css');

/* ============================================================
 *  Design System Tokens
 * ============================================================ */
.home-v2 {
  --c-primary: #2563eb;
  --c-primary-strong: #1d4ed8;
  --c-primary-soft: #3b82f6;
  --c-primary-bg: #eff6ff;
  --c-accent: #10b981;
  --c-accent-strong: #059669;
  --c-accent-bg: #ecfdf5;
  --c-warning: #f59e0b;
  --c-danger: #ef4444;

  --c-text-strong: #0f172a;
  --c-text-base: #334155;
  --c-text-muted: #64748b;
  --c-text-soft: #94a3b8;

  --c-surface: #ffffff;
  --c-surface-alt: #f8fafc;
  --c-surface-soft: #f1f5f9;
  --c-border: #e2e8f0;
  --c-border-soft: #f1f5f9;

  --r-sm: 10px;
  --r-md: 14px;
  --r-lg: 20px;
  --r-xl: 28px;
  --r-pill: 999px;

  --sh-sm: 0 1px 2px rgba(15, 23, 42, .04), 0 1px 3px rgba(15, 23, 42, .04);
  --sh-md: 0 4px 6px -1px rgba(15, 23, 42, .06), 0 2px 4px -2px rgba(15, 23, 42, .04);
  --sh-lg: 0 10px 15px -3px rgba(15, 23, 42, .08), 0 4px 6px -4px rgba(15, 23, 42, .04);
  --sh-xl: 0 20px 25px -5px rgba(15, 23, 42, .10), 0 8px 10px -6px rgba(15, 23, 42, .04);
  --sh-glow: 0 18px 50px -12px rgba(37, 99, 235, .45);
  --sh-glow-accent: 0 18px 40px -10px rgba(16, 185, 129, .45);

  --ease: cubic-bezier(0.4, 0, 0.2, 1);
  --ease-out: cubic-bezier(0.16, 1, 0.3, 1);
  --d-fast: 180ms;
  --d-base: 260ms;
  --d-slow: 420ms;

  background: var(--c-surface);
}

/* ============================================================
 *  Top Navigation (overrides legacy)
 * ============================================================ */
.home-v2 ul.top-nav {
  margin-top: 9px;
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px;
  border-radius: var(--r-pill);
  background: rgba(255, 255, 255, .08);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, .14);
  float: right;
}

.home-v2 ul.top-nav > li {
  padding: 0;
  margin: 0;
  display: flex;
  align-items: center;
}

.home-v2 .top-nav-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: var(--r-pill);
  color: rgba(255, 255, 255, .92);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.2px;
  text-decoration: none;
  transition: all var(--d-fast) var(--ease);
  outline: none;
  line-height: 1;
}

.home-v2 .top-nav-link:hover,
.home-v2 .top-nav-link:focus-visible {
  color: #ffffff;
  background: rgba(255, 255, 255, .14);
}

.home-v2 .top-nav-link:focus-visible {
  box-shadow: 0 0 0 2px rgba(255, 255, 255, .55);
}

.home-v2 .top-nav-icon {
  width: 14px;
  height: 14px;
  stroke-width: 2;
}

.home-v2 .top-nav-link--cta {
  background: #ffffff;
  color: var(--c-primary);
  box-shadow: 0 4px 12px rgba(0, 0, 0, .12);
}

.home-v2 .top-nav-link--cta:hover,
.home-v2 .top-nav-link--cta:focus-visible {
  background: var(--c-primary-bg);
  color: var(--c-primary-strong);
  transform: translateY(-1px);
}

.home-v2 ul.top-nav > li.support-button-holder {
  margin-left: 4px;
}

.home-v2 .support-button-holder a.support-button {
  margin-top: 0;
  margin-left: 0;
  padding: 8px 18px;
  font-size: 13px;
  font-weight: 700;
  border-radius: var(--r-pill);
  background: rgba(255, 255, 255, .14);
  box-shadow: none;
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  line-height: 1;
}

.home-v2 .support-button-holder a.support-button:hover,
.home-v2 .support-button-holder a.support-button:focus {
  background: #ffffff !important;
  color: var(--c-primary) !important;
  border-radius: var(--r-pill) !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .12) !important;
}

.home-v2 ul.top-nav > li.support-button-holder:hover,
.home-v2 ul.top-nav > li.support-button-holder:focus {
  background-color: transparent !important;
}

.home-v2 .dropdown-link--danger {
  color: var(--c-danger) !important;
}

/* Logo */
.home-v2 .logo-v2 {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  margin-top: 6px;
  float: left;
}

.home-v2 .logo-v2 .logo-img {
  height: 35px;
  display: block;
}

.home-v2 .logo-v2 .logo-text {
  font-size: 26px;
  line-height: 1;
  font-family: title, sans-serif;
  color: #ffffff;
  letter-spacing: 0.5px;
}

/* ============================================================
 *  Hero
 * ============================================================ */
.home-v2 #header-holder.main-header {
  padding-top: 0 !important;
  position: relative;
  overflow: hidden;
}

.home-v2 #header-holder.main-header .bg-animation {
  background-image:
    radial-gradient(at 80% 18%, rgba(56, 189, 248, .55) 0px, transparent 50%),
    radial-gradient(at 22% 78%, rgba(99, 102, 241, .45) 0px, transparent 55%),
    linear-gradient(135deg, #1e3a8a 0%, #1d4ed8 35%, #3b82f6 70%, #38bdf8 100%) !important;
  transform: skewY(-6deg) !important;
}

.home-v2 .hero-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(255, 255, 255, .04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(255, 255, 255, .04) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: linear-gradient(to bottom, rgba(0, 0, 0, .9), transparent 80%);
  -webkit-mask-image: linear-gradient(to bottom, rgba(0, 0, 0, .9), transparent 80%);
  pointer-events: none;
}

.home-v2 .hero-orbit {
  position: absolute;
  border-radius: 50%;
  filter: blur(60px);
  opacity: .55;
  pointer-events: none;
}

.home-v2 .hero-orbit--a {
  width: 480px;
  height: 480px;
  top: -120px;
  right: -120px;
  background: radial-gradient(circle, rgba(125, 211, 252, .55), transparent 70%);
  animation: hero-orbit-a 14s ease-in-out infinite alternate;
}

.home-v2 .hero-orbit--b {
  width: 360px;
  height: 360px;
  bottom: -80px;
  left: -100px;
  background: radial-gradient(circle, rgba(167, 139, 250, .45), transparent 70%);
  animation: hero-orbit-b 18s ease-in-out infinite alternate;
}

@keyframes hero-orbit-a {
  from { transform: translate(0, 0); }
  to { transform: translate(-40px, 30px); }
}

@keyframes hero-orbit-b {
  from { transform: translate(0, 0); }
  to { transform: translate(60px, -20px); }
}

.home-v2 #header-holder.main-header #top-content {
  padding-top: 96px;
  padding-bottom: 120px;
  position: relative;
}

/* Pill badge (replaces .noti) */
.home-v2 #header-holder.main-header #top-content .noti-holder {
  margin-bottom: 32px;
}

.home-v2 .hero-pill {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 6px 18px 6px 6px;
  border-radius: var(--r-pill);
  background: rgba(255, 255, 255, .08);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, .18);
  color: rgba(255, 255, 255, .95);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: all var(--d-base) var(--ease);
  cursor: pointer;
  outline: none;
}

.home-v2 .hero-pill:hover,
.home-v2 .hero-pill:focus-visible {
  background: rgba(255, 255, 255, .14);
  border-color: rgba(255, 255, 255, .32);
  transform: translateY(-2px);
  color: #ffffff;
  text-decoration: none;
}

.home-v2 .hero-pill:focus-visible {
  box-shadow: 0 0 0 3px rgba(255, 255, 255, .35);
}

.home-v2 .hero-pill-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: var(--r-pill);
  background: linear-gradient(135deg, #34d399, #10b981);
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.3px;
  white-space: nowrap;
  box-shadow: 0 4px 12px rgba(16, 185, 129, .35);
}

.home-v2 .hero-pill-icon {
  width: 13px;
  height: 13px;
  stroke-width: 2.4;
}

.home-v2 .hero-pill-text {
  font-size: 13px;
  color: rgba(255, 255, 255, .88);
  letter-spacing: 0.4px;
  font-weight: 600;
}

.home-v2 .hero-pill-arrow {
  width: 14px;
  height: 14px;
  margin-left: -2px;
  transition: transform var(--d-base) var(--ease);
}

.home-v2 .hero-pill:hover .hero-pill-arrow,
.home-v2 .hero-pill:focus-visible .hero-pill-arrow {
  transform: translateX(3px);
}

/* Title hierarchy */
.home-v2 #header-holder.main-header #top-content .big-title {
  font-size: 64px;
  line-height: 1.05;
  margin-bottom: 24px;
  color: #ffffff;
  font-weight: 800;
  letter-spacing: -1px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.home-v2 #header-holder.main-header #top-content .big-title .main-title {
  font-size: 64px;
  font-family: title, sans-serif;
  color: #ffffff;
  font-weight: 700;
  background: linear-gradient(135deg, #ffffff 0%, #d0ecff 60%, #84ebad 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  display: inline-block;
  line-height: 1.08;
}

.home-v2 #header-holder.main-header #top-content .big-title .hero-title-line {
  font-size: 32px;
  color: rgba(255, 255, 255, .92);
  font-weight: 600;
  letter-spacing: 0;
}

.home-v2 #header-holder.main-header #top-content p.main-title.hero-lead {
  font-size: 17px;
  line-height: 1.7;
  color: rgba(255, 255, 255, .82);
  margin-bottom: 36px;
  font-weight: 400;
  max-width: 520px;
}

/* Hero CTA buttons (override .ybtn) */
.home-v2 .hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.home-v2 .hero-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 14px 26px;
  border-radius: var(--r-md);
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.2px;
  text-decoration: none;
  transition: all var(--d-base) var(--ease);
  border: 1.5px solid transparent;
  cursor: pointer;
  line-height: 1.1;
  transform: scale(1);
}

.home-v2 .hero-btn svg {
  width: 16px;
  height: 16px;
  transition: transform var(--d-base) var(--ease);
}

.home-v2 .hero-btn:hover svg,
.home-v2 .hero-btn:focus-visible svg {
  transform: translateX(3px);
}

.home-v2 .hero-btn--primary {
  background: #ffffff;
  color: var(--c-primary-strong);
  box-shadow: 0 10px 30px -8px rgba(0, 0, 0, .35);
}

.home-v2 .hero-btn--primary:hover,
.home-v2 .hero-btn--primary:focus-visible {
  background: var(--c-primary-bg);
  color: var(--c-primary-strong);
  transform: translateY(-2px) scale(1);
  box-shadow: 0 18px 40px -8px rgba(0, 0, 0, .4);
}

.home-v2 .hero-btn--ghost {
  background: rgba(255, 255, 255, .08);
  color: #ffffff;
  border-color: rgba(255, 255, 255, .35);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}

.home-v2 .hero-btn--ghost:hover,
.home-v2 .hero-btn--ghost:focus-visible {
  background: rgba(255, 255, 255, .18);
  border-color: rgba(255, 255, 255, .55);
  color: #ffffff;
  transform: translateY(-2px) scale(1);
}

.home-v2 .hero-btn:focus-visible {
  outline: none;
  box-shadow: 0 0 0 3px rgba(255, 255, 255, .45);
}

/* Hero trust strip */
.home-v2 .hero-trust {
  list-style: none;
  padding: 0;
  margin: 32px 0 0;
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
}

.home-v2 .hero-trust li {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, .85);
  font-size: 13px;
  font-weight: 600;
}

.home-v2 .hero-trust svg {
  width: 16px;
  height: 16px;
  padding: 3px;
  border-radius: 50%;
  color: #10b981;
  background: rgba(255, 255, 255, .9);
}

/* Hero visual */
.home-v2 .hero-visual {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 360px;
}

.home-v2 .hero-visual-glow {
  position: absolute;
  inset: 12% 8%;
  background: radial-gradient(circle, rgba(125, 211, 252, .35), transparent 65%);
  filter: blur(48px);
  pointer-events: none;
}

.home-v2 #header-holder.main-header .header-graphic {
  position: relative;
  z-index: 1;
  filter: drop-shadow(0 24px 48px rgba(15, 23, 42, .35));
}

/* ============================================================
 *  Optional Suffixes (refined)
 * ============================================================ */
#optional-suffixes {
  padding-top: 96px;
  padding-bottom: 56px;
  max-width: 2000px;
  background: var(--c-surface, #ffffff);
}

/* ============================================================
 *  Domain Search (refined existing modern styles)
 * ============================================================ */
#domain-search {
  padding: 64px 0 96px;
  background: linear-gradient(180deg, #f8fafc 0%, #eef2ff 100%);
  position: relative;
}

#domain-search::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(circle at 1px 1px, rgba(15, 23, 42, .045) 1px, transparent 0);
  background-size: 24px 24px;
  mask-image: radial-gradient(ellipse 70% 50% at 50% 50%, #000 30%, transparent 80%);
  -webkit-mask-image: radial-gradient(ellipse 70% 50% at 50% 50%, #000 30%, transparent 80%);
  pointer-events: none;
}

#domain-search .container {
  position: relative;
}

.domain-search-header {
  text-align: center;
  margin-bottom: 32px;
}

.domain-search-kicker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 16px;
  padding: 6px 14px 6px 12px;
  border-radius: var(--r-pill);
  color: var(--c-primary, #2563eb);
  background: var(--c-primary-bg, #eff6ff);
  border: 1px solid rgba(37, 99, 235, .15);
  font-weight: 700;
  font-size: 12px;
  letter-spacing: 1px;
  text-transform: uppercase;
}

.domain-search-kicker svg {
  width: 14px;
  height: 14px;
}

.domain-search-title {
  color: var(--c-text-strong, #0f172a);
  font-weight: 800;
  font-size: 36px;
  line-height: 1.2;
  margin-bottom: 12px !important;
}

.domain-search-subtitle {
  color: var(--c-text-muted, #64748b);
  font-size: 17px;
  margin-top: 0;
  margin-bottom: 0 !important;
}

.domain-search-subtitle::after {
  display: none;
}

.domain-search-box {
  display: flex;
  gap: 12px;
  max-width: 720px;
  margin: 0 auto;
  padding: 8px;
  background: #ffffff;
  border-radius: 20px;
  box-shadow: var(--sh-lg, 0 10px 25px -3px rgba(15, 23, 42, .08));
  border: 1px solid var(--c-border, #e2e8f0);
}

.domain-search-button {
  min-width: 140px;
  font-weight: 700;
  border-radius: 14px !important;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.domain-search-button svg {
  width: 16px;
  height: 16px;
}

.domain-search-results {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 32px;
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
}

.domain-result-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 18px 22px;
  border-radius: 16px;
  background: #ffffff;
  border: 1px solid var(--c-border, #e2e8f0);
  box-shadow: var(--sh-sm);
  transition: all var(--d-base, 0.25s) var(--ease, cubic-bezier(0.4, 0, 0.2, 1));
}

.domain-result-card:hover {
  border-color: #cbd5e1;
  box-shadow: var(--sh-md);
  transform: translateY(-1px);
}

.domain-result-card--available {
  background: linear-gradient(135deg, #f0fdf4 0%, #ecfdf5 100%);
  border-color: #bbf7d0;
}

.domain-result-card--available:hover {
  border-color: #86efac;
  box-shadow: 0 8px 20px -6px rgba(16, 185, 129, .25);
}

.domain-result-main {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.domain-result-status-dot {
  flex: 0 0 auto;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #cbd5e1;
  box-shadow: 0 0 0 4px rgba(203, 213, 225, .35);
}

.domain-result-status-dot.is-available {
  background: #10b981;
  box-shadow: 0 0 0 4px rgba(16, 185, 129, .25);
  animation: pulse-dot 2s ease-in-out infinite;
}

@keyframes pulse-dot {
  0%, 100% { box-shadow: 0 0 0 4px rgba(16, 185, 129, .25); }
  50% { box-shadow: 0 0 0 6px rgba(16, 185, 129, .15); }
}

.domain-result-name {
  color: var(--c-text-strong, #0f172a);
  font-weight: 800;
  font-size: 16px;
  word-break: break-word;
  font-family: title, sans-serif;
  letter-spacing: 0.3px;
}

.domain-result-reason {
  margin-top: 4px;
  color: var(--c-text-muted, #64748b);
  font-size: 13px;
}

.domain-result-action,
.domain-result-status {
  flex: 0 0 auto;
  padding: 9px 18px;
  border-radius: var(--r-pill);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--d-fast, 0.18s) var(--ease, cubic-bezier(0.4, 0, 0.2, 1));
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.domain-result-action {
  color: #ffffff;
  background: linear-gradient(135deg, #10b981, #059669);
  box-shadow: 0 4px 12px rgba(16, 185, 129, .35);
}

.domain-result-action svg {
  width: 14px;
  height: 14px;
  transition: transform var(--d-fast) var(--ease);
}

.domain-result-action:hover,
.domain-result-action:focus-visible {
  background: linear-gradient(135deg, #059669, #047857);
  color: #ffffff;
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(16, 185, 129, .45);
}

.domain-result-action:hover svg,
.domain-result-action:focus-visible svg {
  transform: translateX(3px);
}

.domain-result-status {
  color: var(--c-text-muted, #64748b);
  background: var(--c-surface-soft, #f1f5f9);
  border: 1px solid var(--c-border, #e2e8f0);
}

.suffix-card {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  background: #ffffff;
  border: 1px solid #dfdfdf;
  border-radius: 24px;
  padding: 40px 32px 30px;
  text-align: center;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.03);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
}

.suffix-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.05);
  border-color: #e2e8f0;
}

.suffix-card--recommended {
  border: 2px solid #3b82f6;
  box-shadow: 0 10px 15px -3px rgba(59, 130, 246, 0.1), 0 4px 6px -4px rgba(59, 130, 246, 0.05);
}

.suffix-card--recommended::before {
  content: "HOT";
  position: absolute;
  top: 0;
  right: 24px;
  background: #3b82f6;
  color: white;
  font-size: 12px;
  font-weight: 800;
  padding: 6px 14px;
  border-radius: 0 0 8px 8px;
  letter-spacing: 1px;
}

.suffix-link {
  text-decoration: none;
  display: block;
}

.suffix-name {
  font-size: 42px;
  font-weight: 800;
  letter-spacing: 0px;
  line-height: 1.1;
  margin-bottom: 24px;
  font-family: "title", sans-serif;
  color: #0f172a;
  display: flex;
  align-items: baseline;
  justify-content: center;
}

.suffix-dot {
  color: #3b82f6;
  margin-right: 2px;
}

.suffix-desc {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}

.suffix-acronym {
  font-size: 15px;
  font-weight: 600;
  color: #475569;
  line-height: 1.5;
}

.suffix-meaning {
  font-size: 14px;
  color: #64748b;
  line-height: 1.6;
}

.highlight {
  color: #3b82f6;
  font-weight: 800;
}

.suffix-badges {
  margin-top: auto;
}

.suffix-badge {
  display: inline-flex;
  align-items: center;
  padding: 8px 16px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.3px;
}

.suffix-badge i {
  margin-right: 6px;
  font-size: 14px;
}

.suffix-badge--tip {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  color: #16a34a;
}

.suffix-actions {
  margin-top: 10px;
}

@media (max-width: 767px) {
  /* .suffix-card {
    margin: 30px auto;
  } */

  .suffix-name {
    font-size: 40px;
    margin-bottom: 30px;
  }

  .domain-search-box {
    flex-direction: column;
  }

  .domain-search-results {
    grid-template-columns: 1fr;
  }

}

@media (min-width: 1300px) {
  #optional-suffixes .container {
    width: 70%;
  }
}

@media (max-width: 1300px) and (min-width: 1200px) {
  #optional-suffixes .container {
    width: 80%;
  }

}

.footer-img {
  position: relative;
  left: 40%;
  top: 75px;
  width: 200px;
}

@media (max-width: 990px) {
  .footer-img {
    left: 35%;
  }
}

@media (max-width: 790px) {
  .footer-img {
    left: 30%;
  }
}

@media (max-width: 550px) {
  .footer-img {
    left: 18%;
  }
  :deep(.el-input-group__prepend) {
    display: none;
  }
}

@media (min-width: 1660px) {
    #optional-suffixes .container .row .col-sm-6 {
        width: 40%;
    }
}

.top-nav .el-dropdown {
  top: 4px;
}

#optional-suffixes .container .row {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  align-items: stretch;
  row-gap: 30px;
}

.suffix-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 30px;
  align-items: stretch;
}

.suffix-item {
  min-width: 0;
}

@media (max-width: 991px) and (min-width: 768px) {
  .suffix-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .suffix-item:nth-child(3) {
    grid-column: 1 / -1;
    justify-self: center;
    width: calc((100% - 30px) / 2);
  }
}

@media (max-width: 767px) {
  .suffix-grid {
    grid-template-columns: 1fr;
  }
}

/* ============================================================
 *  Section Headers (row-kicker / row-title / row-subtitle)
 * ============================================================ */
.home-v2 .row-kicker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 14px;
  padding: 6px 14px;
  border-radius: var(--r-pill);
  color: var(--c-primary);
  background: var(--c-primary-bg);
  border: 1px solid rgba(37, 99, 235, .15);
  font-weight: 700;
  font-size: 12px;
  letter-spacing: 1.2px;
  text-transform: uppercase;
}

.home-v2 .row-title {
  text-align: center;
  font-size: 36px;
  font-weight: 800;
  line-height: 1.2;
  color: var(--c-text-strong);
  margin-bottom: 12px;
  letter-spacing: -0.3px;
}

.home-v2 .row-subtitle {
  text-align: center;
  font-size: 17px;
  font-weight: 400;
  color: var(--c-text-muted);
  line-height: 1.6;
  margin-bottom: 48px;
  position: relative;
}

.home-v2 .row-subtitle::after {
  display: none;
}

.home-v2 #optional-suffixes .row-title {
  margin-bottom: 4px;
}

.home-v2 #optional-suffixes .row-subtitle {
  margin-bottom: 40px;
}

/* ============================================================
 *  Suffix cards (small refinements)
 * ============================================================ */
.home-v2 .suffix-card {
  border-color: var(--c-border);
  box-shadow: var(--sh-sm);
  transition: transform var(--d-base) var(--ease), box-shadow var(--d-base) var(--ease), border-color var(--d-base) var(--ease);
}

.home-v2 .suffix-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--sh-xl);
  border-color: rgba(59, 130, 246, .25);
}

.home-v2 .suffix-card--recommended {
  border-color: var(--c-primary-soft);
  box-shadow: 0 12px 28px -8px rgba(59, 130, 246, .25);
}

.home-v2 .suffix-card--recommended::before {
  content: "HOT";
  background: linear-gradient(135deg, #f97316, #ef4444);
  letter-spacing: 1.2px;
  padding: 6px 16px;
  box-shadow: 0 4px 12px rgba(239, 68, 68, .35);
}

/* ============================================================
 *  More Features (#more-features) — modern cards
 * ============================================================ */
.home-v2 #more-features {
  padding: 96px 0 96px;
  background: var(--c-surface-alt);
  position: relative;
}

.home-v2 #more-features .bg-color {
  display: none;
}

.home-v2 #more-features .row-title {
  margin-bottom: 0;
}

.home-v2 #more-features .row-subtitle {
  margin-bottom: 56px;
}

.home-v2 .mfeature-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 24px;
  align-items: stretch;
}

.home-v2 .mfeature-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 36px 30px 30px;
  background: #ffffff;
  border: 1px solid var(--c-border);
  border-radius: var(--r-xl);
  text-align: left;
  box-shadow: var(--sh-sm);
  transition: transform var(--d-base) var(--ease), box-shadow var(--d-base) var(--ease), border-color var(--d-base) var(--ease);
  overflow: hidden;
}

.home-v2 .mfeature-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--sh-xl);
  border-color: transparent;
}

.home-v2 .mfeature-icon-wrap {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-bottom: 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, #dbeafe 0%, #eff6ff 100%);
  color: var(--c-primary);
  transition: transform var(--d-base) var(--ease), background var(--d-base) var(--ease);
}

.home-v2 .mfeature-icon-wrap svg {
  width: 28px;
  height: 28px;
}

.home-v2 .mfeature-card--free .mfeature-icon-wrap {
  background: linear-gradient(135deg, #fef3c7 0%, #fffbeb 100%);
  color: #d97706;
}

.home-v2 .mfeature-card--support .mfeature-icon-wrap {
  background: linear-gradient(135deg, #d1fae5 0%, #ecfdf5 100%);
  color: var(--c-accent-strong);
}

.home-v2 .mfeature-card:hover .mfeature-icon-wrap {
  transform: scale(1.05) rotate(-3deg);
}

.home-v2 .mfeature-title {
  font-size: 19px;
  font-weight: 700;
  color: var(--c-text-strong);
  margin-bottom: 12px;
  letter-spacing: -0.2px;
  transition: color var(--d-base) var(--ease);
}

.home-v2 .mfeature-details {
  font-size: 14.5px;
  font-weight: 400;
  color: var(--c-text-muted);
  line-height: 1.7;
  opacity: 1;
  transition: color var(--d-base) var(--ease);
}

.home-v2 .mfeature-accent {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, var(--c-primary-soft), #38bdf8);
  transform: scaleX(0);
  transform-origin: left;
  transition: transform var(--d-base) var(--ease);
}

.home-v2 .mfeature-card--free .mfeature-accent {
  background: linear-gradient(90deg, #f59e0b, #fbbf24);
}

.home-v2 .mfeature-card--support .mfeature-accent {
  background: linear-gradient(90deg, var(--c-accent-strong), #34d399);
}

.home-v2 .mfeature-card:hover .mfeature-accent {
  transform: scaleX(1);
}

/* Disable legacy hover (full-blue) on .mfeature-box defaults that target inner classes */
.home-v2 #more-features .mfeature-card:hover {
  background: #ffffff;
}

/* ============================================================
 *  CTA Banner (#message2)
 * ============================================================ */
.home-v2 .cta-section {
  background: transparent !important;
  padding: 32px 0 96px !important;
}

.home-v2 .cta-section .container {
  padding: 0 !important;
  background: transparent !important;
}

.home-v2 .cta-card {
  position: relative;
  padding: 56px 60px;
  border-radius: var(--r-xl);
  background:
    radial-gradient(at 80% 20%, rgba(56, 189, 248, .25) 0px, transparent 50%),
    radial-gradient(at 20% 80%, rgba(167, 139, 250, .25) 0px, transparent 55%),
    linear-gradient(135deg, #1e3a8a 0%, #1d4ed8 50%, #2563eb 100%);
  overflow: hidden;
  box-shadow: 0 30px 60px -15px rgba(29, 78, 216, .45);
}

.home-v2 .cta-card-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(to right, rgba(255, 255, 255, .04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(255, 255, 255, .04) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: radial-gradient(ellipse 80% 60% at 50% 50%, #000 30%, transparent 80%);
  -webkit-mask-image: radial-gradient(ellipse 80% 60% at 50% 50%, #000 30%, transparent 80%);
}

.home-v2 .cta-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(50px);
  opacity: .7;
}

.home-v2 .cta-orb--a {
  width: 280px;
  height: 280px;
  top: -120px;
  right: -80px;
  background: radial-gradient(circle, rgba(125, 211, 252, .5), transparent 70%);
}

.home-v2 .cta-orb--b {
  width: 240px;
  height: 240px;
  bottom: -100px;
  left: -60px;
  background: radial-gradient(circle, rgba(167, 139, 250, .5), transparent 70%);
}

.home-v2 .cta-content {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
}

.home-v2 .cta-text {
  flex: 1 1 320px;
}

.home-v2 .cta-title {
  font-size: 30px;
  line-height: 1.25;
  font-weight: 800;
  color: #ffffff;
  margin-bottom: 8px;
  letter-spacing: -0.3px;
}

.home-v2 .cta-subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, .82);
  line-height: 1.6;
  font-weight: 400;
}

.home-v2 .cta-actions {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.home-v2 .cta-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 14px 26px;
  border-radius: var(--r-md);
  font-size: 15px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--d-base) var(--ease);
  border: 1.5px solid transparent;
  cursor: pointer;
  line-height: 1.1;
  transform: scale(1);
}

.home-v2 .cta-btn svg {
  width: 16px;
  height: 16px;
  transition: transform var(--d-base) var(--ease);
}

.home-v2 .cta-btn:hover svg,
.home-v2 .cta-btn:focus-visible svg {
  transform: translateX(3px);
}

.home-v2 .cta-btn--primary {
  background: #ffffff;
  color: var(--c-primary-strong);
  box-shadow: 0 10px 24px rgba(0, 0, 0, .25);
}

.home-v2 .cta-btn--primary:hover,
.home-v2 .cta-btn--primary:focus-visible {
  background: var(--c-primary-bg);
  color: var(--c-primary-strong);
  transform: translateY(-2px) scale(1);
  box-shadow: 0 18px 32px rgba(0, 0, 0, .35);
}

.home-v2 .cta-btn--ghost {
  background: rgba(255, 255, 255, .12);
  color: #ffffff;
  border-color: rgba(255, 255, 255, .35);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}

.home-v2 .cta-btn--ghost:hover,
.home-v2 .cta-btn--ghost:focus-visible {
  background: rgba(255, 255, 255, .2);
  border-color: rgba(255, 255, 255, .55);
  color: #ffffff;
  transform: translateY(-2px) scale(1);
}

.home-v2 .cta-btn:focus-visible {
  outline: none;
  box-shadow: 0 0 0 3px rgba(255, 255, 255, .55);
}

/* ============================================================
 *  Footer (#footer.footer-v2)
 * ============================================================ */
.home-v2 .footer-v2 {
  background: linear-gradient(180deg, #0b1220 0%, #0d1e30 60%, #0b1220 100%) !important;
  padding-top: 96px !important;
  padding-bottom: 32px !important;
  text-align: left !important;
  position: relative;
  overflow: hidden;
}

.home-v2 .footer-v2::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(circle at 1px 1px, rgba(255, 255, 255, .05) 1px, transparent 0);
  background-size: 28px 28px;
  mask-image: linear-gradient(to bottom, transparent, #000 30%);
  -webkit-mask-image: linear-gradient(to bottom, transparent, #000 30%);
  pointer-events: none;
}

.home-v2 .footer-v2 .container {
  position: relative;
}

.home-v2 .footer-grid {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  gap: 56px;
  align-items: start;
  padding-bottom: 48px;
}

.home-v2 .footer-col {
  min-width: 0;
}

.home-v2 .footer-logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  text-decoration: none;
}

.home-v2 .footer-logo img {
  display: block;
}

.home-v2 .footer-logo-text {
  font-size: 24px;
  font-family: title, sans-serif;
  color: #ffffff;
  letter-spacing: 0.5px;
}

.home-v2 .footer-col--brand h4 {
  font-size: 16px;
  color: #ffffff;
  margin: 0 0 10px;
  font-weight: 700;
  text-align: left;
}

.home-v2 .footer-col--brand p {
  color: rgba(255, 255, 255, .62);
  font-size: 14px;
  line-height: 1.7;
  max-width: 380px;
  margin: 0;
}

.home-v2 .footer-col h4 {
  font-size: 13px;
  color: rgba(255, 255, 255, .55);
  margin: 0 0 18px;
  font-weight: 600;
  letter-spacing: 1.2px;
  text-transform: uppercase;
  text-align: left;
}

.home-v2 .footer-menu {
  list-style: none;
  padding: 0;
  margin: 0;
}

.home-v2 .footer-menu li {
  margin-bottom: 10px;
}

.home-v2 .footer-menu li a {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, .78);
  font-size: 14px;
  font-weight: 500;
  padding: 6px 12px;
  margin-left: -12px;
  border-radius: 10px;
  text-decoration: none;
  background: transparent;
  box-shadow: none;
  transition: color var(--d-fast) var(--ease), background var(--d-fast) var(--ease), transform var(--d-fast) var(--ease);
}

.home-v2 .footer-menu li a:hover,
.home-v2 .footer-menu li a:focus-visible {
  color: #ffffff;
  background: rgba(255, 255, 255, .08);
  text-decoration: none;
  transform: translateX(2px);
  box-shadow: none;
}

.home-v2 .footer-menu li a.footer-link--danger {
  color: #fda4af;
}

.home-v2 .footer-menu li a.footer-link--danger:hover,
.home-v2 .footer-menu li a.footer-link--danger:focus-visible {
  color: #fecdd3;
  background: rgba(239, 68, 68, .14);
}

.home-v2 .footer-contact svg {
  width: 16px;
  height: 16px;
  opacity: .7;
  transition: opacity var(--d-fast) var(--ease);
}

.home-v2 .footer-contact:hover svg,
.home-v2 .footer-contact:focus-visible svg {
  opacity: 1;
}

.home-v2 .footer-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 28px;
  border-top: 1px solid rgba(255, 255, 255, .08);
  flex-wrap: wrap;
  gap: 12px;
}

.home-v2 .footer-copyright {
  color: rgba(255, 255, 255, .55);
  font-size: 13px;
  font-weight: 500;
}

.home-v2 .footer-meta {
  color: rgba(255, 255, 255, .4);
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.5px;
  text-transform: uppercase;
}

/* footer img */
.home-v2 .footer-img {
  position: relative;
  left: 50%;
  transform: translateX(-50%);
  top: 56px;
  width: 180px;
  opacity: .92;
}

/* ============================================================
 *  Responsive
 * ============================================================ */
@media (max-width: 1199px) {
  .home-v2 #header-holder.main-header #top-content .big-title .main-title {
    font-size: 56px;
  }
  .home-v2 #header-holder.main-header #top-content .big-title .hero-title-line {
    font-size: 28px;
  }
  .home-v2 .cta-card {
    padding: 48px 40px;
  }
  .home-v2 .cta-title {
    font-size: 26px;
  }
}

@media (max-width: 991px) {
  .home-v2 .footer-grid {
    grid-template-columns: 1fr 1fr;
    gap: 40px;
  }
  .home-v2 .footer-col--brand {
    grid-column: 1 / -1;
  }
  .home-v2 .mfeature-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .home-v2 .mfeature-card:last-child {
    grid-column: 1 / -1;
    max-width: calc((100% - 24px) / 2 + 12px);
    margin: 0 auto;
    width: 100%;
  }
  .home-v2 #header-holder.main-header #top-content {
    padding-top: 64px;
    padding-bottom: 80px;
    text-align: center;
  }
  .home-v2 .hero-actions,
  .home-v2 .hero-trust,
  .home-v2 #header-holder.main-header #top-content .noti-holder,
  .home-v2 #header-holder.main-header #top-content .big-title {
    justify-content: center;
    align-items: center;
  }
  .home-v2 #header-holder.main-header #top-content p.main-title.hero-lead {
    margin-left: auto;
    margin-right: auto;
  }
  .home-v2 .hero-orbit--a {
    width: 320px;
    height: 320px;
  }
  .home-v2 .hero-orbit--b {
    width: 260px;
    height: 260px;
  }
  .home-v2 ul.top-nav {
    float: none;
    display: inline-flex;
    margin-top: 12px;
  }
}

@media (max-width: 767px) {
  .home-v2 #header-holder.main-header #top-content {
    padding-top: 48px;
    padding-bottom: 56px;
  }
  .home-v2 #header-holder.main-header #top-content .big-title .main-title {
    font-size: 44px;
  }
  .home-v2 #header-holder.main-header #top-content .big-title .hero-title-line {
    font-size: 22px;
  }
  .home-v2 #header-holder.main-header #top-content p.main-title.hero-lead {
    font-size: 15.5px;
  }
  .home-v2 .hero-btn {
    flex: 1 1 auto;
    justify-content: center;
  }
  .home-v2 .hero-trust {
    gap: 12px 18px;
    justify-content: center;
  }
  .home-v2 .row-title {
    font-size: 28px;
  }
  .home-v2 .row-subtitle {
    font-size: 15.5px;
    margin-bottom: 36px;
  }
  .home-v2 .domain-search-title {
    font-size: 26px;
  }
  .home-v2 .domain-search-box {
    padding: 12px;
    gap: 12px;
  }
  .home-v2 .mfeature-grid {
    grid-template-columns: 1fr;
  }
  .home-v2 .mfeature-card:last-child {
    max-width: 100%;
  }
  .home-v2 .cta-card {
    padding: 36px 24px;
    text-align: center;
  }
  .home-v2 .cta-content {
    flex-direction: column;
    text-align: center;
  }
  .home-v2 .cta-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }
  .home-v2 .cta-btn {
    justify-content: center;
  }
  .home-v2 .cta-title {
    font-size: 24px;
  }
  .home-v2 .footer-grid {
    grid-template-columns: 1fr;
    gap: 32px;
    padding-bottom: 32px;
  }
  .home-v2 .footer-col--brand {
    grid-column: auto;
  }
  .home-v2 .footer-bottom {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  .home-v2 #more-features {
    padding: 72px 0;
  }
  .home-v2 .footer-img {
    top: 32px;
    width: 140px;
  }
  .home-v2 #optional-suffixes {
    padding-top: 72px;
  }
}

@media (max-width: 550px) {
  .home-v2 .cta-card {
    border-radius: 20px;
  }
  .home-v2 .domain-result-card {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }
  .home-v2 .domain-result-action,
  .home-v2 .domain-result-status {
    width: 100%;
    justify-content: center;
  }
}

/* ============================================================
 *  Reduced motion
 * ============================================================ */
@media (prefers-reduced-motion: reduce) {
  .home-v2 *,
  .home-v2 *::before,
  .home-v2 *::after {
    animation-duration: 0.001ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.001ms !important;
    scroll-behavior: auto !important;
  }
  .home-v2 .domain-result-status-dot.is-available {
    animation: none;
  }
}

/* ============================================================
 *  Element Plus deep customizations
 * ============================================================ */
.home-v2 :deep(.el-input__wrapper) {
  border-radius: 14px !important;
  box-shadow: none !important;
  border: 1px solid transparent;
  background: var(--c-surface-alt) !important;
  transition: all var(--d-fast) var(--ease);
}

.home-v2 :deep(.el-input.is-focus .el-input__wrapper),
.home-v2 :deep(.el-input__wrapper:hover) {
  background: #ffffff !important;
  border-color: var(--c-primary-soft);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, .12) !important;
}

.home-v2 :deep(.el-input-group__prepend),
.home-v2 :deep(.el-input-group__append) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  color: var(--c-text-muted) !important;
  font-weight: 600;
  padding: 0 12px !important;
}

.home-v2 :deep(.el-input-group__prepend) {
  color: var(--c-text-soft) !important;
}

.home-v2 :deep(.el-button--primary) {
  background: linear-gradient(135deg, var(--c-primary-soft), var(--c-primary-strong)) !important;
  border: none !important;
  box-shadow: 0 6px 16px rgba(37, 99, 235, .3) !important;
}

.home-v2 :deep(.el-button--primary:hover),
.home-v2 :deep(.el-button--primary:focus-visible) {
  background: linear-gradient(135deg, var(--c-primary), var(--c-primary-strong)) !important;
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(37, 99, 235, .42) !important;
}

</style>
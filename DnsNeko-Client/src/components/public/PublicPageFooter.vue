<template>
  <footer class="site-footer" :class="{ 'site-footer--compact': variant === 'compact' }">
    <div class="site-footer__inner">
      <div class="site-footer__top">
        <div class="site-footer__brand">
          <router-link to="/" class="site-footer__brand-link" aria-label="DnsNeko">
            <img src="/picture/DnsNekoW.svg" alt="DnsNeko" class="site-footer__logo" width="40" height="40">
            <span class="site-footer__wordmark">DnsNeko</span>
          </router-link>
          <p class="site-footer__tagline">{{ t('public.footer.tagline') }}</p>
          <p class="site-footer__desc">{{ t('public.footer.brandDesc') }}</p>
        </div>

        <div class="site-footer__columns">
          <div class="site-footer__column">
            <h3 class="site-footer__heading">{{ t('public.footer.links') }}</h3>
            <nav class="site-footer__links" aria-label="Footer navigation">
              <router-link to="/agreement">{{ t('public.agreement') }}</router-link>
              <router-link to="/privacy">{{ t('public.privacy') }}</router-link>
              <router-link to="/about">{{ t('public.about') }}</router-link>
              <router-link to="/abuse-report" class="site-footer__link--alert">{{ t('public.abuseReport') }}</router-link>
            </nav>
          </div>

          <div class="site-footer__column">
            <h3 class="site-footer__heading">{{ t('public.footer.contact') }}</h3>
            <nav class="site-footer__links" aria-label="Contact">
              <a :href="`mailto:${SUPPORT_EMAIL}`" class="site-footer__contact-link">
                <span class="site-footer__link-label">{{ t('public.footer.support') }}</span>
                <br />
                <span class="site-footer__link-value">{{ SUPPORT_EMAIL }}</span>
              </a>
              <a :href="`mailto:${ABUSE_EMAIL}`" class="site-footer__contact-link">
                <span class="site-footer__link-label">{{ t('public.footer.abuse') }}</span>
                <br />
                <span class="site-footer__link-value">{{ ABUSE_EMAIL }}</span>
              </a>
            </nav>
          </div>
        </div>
      </div>

      <div class="site-footer__bottom">
        <p class="site-footer__copyright">{{ copyrightText }}</p>
        <p class="site-footer__founded">{{ t('public.footer.founded') }}</p>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const SUPPORT_EMAIL = 'Support@dnsneko.com'
const ABUSE_EMAIL = 'Abuse@dnsneko.com'

withDefaults(defineProps<{
  variant?: 'compact' | 'full'
}>(), {
  variant: 'full'
})

const { t } = useI18n()

const copyrightText = computed(() =>
  t('public.footer.copyright', { year: new Date().getFullYear() })
)
</script>

<style scoped>
.site-footer {
  position: relative;
  margin-top: auto;
  background: var(--pub-surface-dark);
  color: var(--pub-on-dark-soft);
  font-family: 'main', var(--pub-font);
}

.site-footer::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent 0%,
    rgba(255, 255, 255, 0.12) 50%,
    transparent 100%
  );
  pointer-events: none;
}

.site-footer__inner {
  max-width: var(--pub-max-width);
  margin: 0 auto;
  padding: 56px 24px 28px;
  box-sizing: border-box;
}

.site-footer--compact .site-footer__inner {
  padding-top: 40px;
}

.site-footer__top {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  gap: 48px 40px;
  padding-bottom: 36px;
  border-bottom: 1px solid var(--pub-surface-dark-elevated);
}

.site-footer__brand-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  color: var(--pub-on-dark);
  text-decoration: none;
  transition: opacity 0.2s ease;
}

.site-footer__brand-link:hover {
  opacity: 0.88;
}

.site-footer__brand-link:focus-visible {
  outline: 2px solid var(--pub-on-dark-soft);
  outline-offset: 4px;
  border-radius: 4px;
}

.site-footer__logo {
  display: block;
  width: 48px;
  height: 48px;
}

.site-footer__wordmark {
  /* font-family: title, var(--pub-display); */
  font-size: 24px;
  font-weight: 600;
  letter-spacing: -0.3px;
  line-height: 1;
  font-family: title;
}

.site-footer__tagline {
  margin: 0 0 10px;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.45;
  letter-spacing: 0.01em;
  color: var(--pub-on-dark-soft);
}

.site-footer__desc {
  margin: 0;
  max-width: 36ch;
  font-size: 14px;
  line-height: 1.65;
  color: var(--pub-on-dark-soft);
}

.site-footer__columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 32px;
}

.site-footer__column {
  min-width: 0;
}

.site-footer__heading {
  margin: 0 0 14px;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.4;
  letter-spacing: 0.02em;
  color: var(--pub-on-dark);
}

.site-footer__links {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.site-footer__links a {
  display: inline-block;
  font-size: 14px;
  line-height: 1.5;
  color: var(--pub-on-dark-soft);
  text-decoration: none;
  transition: color 0.2s ease, transform 0.2s ease;
}

.site-footer__links a:hover {
  color: var(--pub-on-dark);
  transform: translateX(2px);
}

.site-footer__links a:focus-visible {
  outline: 2px solid var(--pub-on-dark-soft);
  outline-offset: 2px;
  border-radius: 2px;
}

.site-footer__contact-link {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.site-footer__link-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--pub-muted-soft);
}

.site-footer__link-value {
  font-size: 14px;
  font-variant-numeric: tabular-nums;
  color: var(--pub-on-dark-soft);
  transition: color 0.2s ease;
}

.site-footer__contact-link:hover .site-footer__link-value {
  color: var(--pub-on-dark);
}

.site-footer__link--alert {
  color: #f87171 !important;
}

.site-footer__link--alert:hover {
  color: #fca5a5 !important;
}

.site-footer__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-top: 22px;
}

.site-footer__copyright,
.site-footer__founded {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--pub-muted-soft);
}

@media (max-width: 768px) {
  .site-footer__inner {
    padding: 44px 20px 24px;
  }

  .site-footer__top {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .site-footer__desc {
    max-width: none;
  }

  .site-footer__columns {
    gap: 28px;
  }
}

@media (max-width: 500px) {
  .site-footer__columns {
    grid-template-columns: 1fr;
    gap: 24px;
  }

  .site-footer__bottom {
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .site-footer__brand-link,
  .site-footer__links a,
  .site-footer__link-value {
    transition: none;
  }

  .site-footer__links a:hover {
    transform: none;
  }
}
</style>

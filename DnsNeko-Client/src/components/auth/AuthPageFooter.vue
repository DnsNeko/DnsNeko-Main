<template>
  <footer class="auth-page-footer">
    <p class="auth-page-footer__copyright">{{ copyrightText }}</p>
  </footer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const copyrightText = computed(() =>
  t('public.footer.copyright', { year: new Date().getFullYear() })
)
</script>

<style scoped>
.auth-page-footer {
  position: absolute;
  bottom: 20px;
  left: 0;
  right: 0;
  z-index: 3;
  text-align: center;
  pointer-events: none;
}

.auth-page-footer__copyright {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
  color: #475569;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.8);
}

@media (max-width: 576px) {
  .auth-page-footer {
    bottom: 16px;
    padding: 0 16px;
  }

  .auth-page-footer__copyright {
    font-size: 12px;
  }
}
</style>

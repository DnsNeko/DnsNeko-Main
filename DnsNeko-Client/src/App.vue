<script setup lang="ts">
import { computed, watchEffect } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElConfigProvider } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import en from 'element-plus/es/locale/lang/en'
import ja from 'element-plus/es/locale/lang/ja'
import ko from 'element-plus/es/locale/lang/ko'
import ru from 'element-plus/es/locale/lang/ru'

const { locale } = useI18n()

const elLocale = computed(() => {
  const localeMap = {
    'zh-CN': zhCn,
    'en-US': en,
    'ja-JP': ja,
    'ko-KR': ko,
    'ru-RU': ru
  }
  return localeMap[locale.value as keyof typeof localeMap] || en
})

// 全局锁定浅色主题；同步 html lang
watchEffect(() => {
  const html = document.documentElement
  html.classList.remove('dark')
  html.removeAttribute('data-theme')
  html.style.colorScheme = 'light'
  html.setAttribute('lang', locale.value || 'zh-CN')
  document.body?.classList.remove('dark')
})
</script>

<template>
  <el-config-provider :locale="elLocale">
    <router-view />
  </el-config-provider>
</template>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html {
  color-scheme: light only;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  color-scheme: light only;
  background: #fff;
}

#app {
  min-height: 100vh;
}
</style>

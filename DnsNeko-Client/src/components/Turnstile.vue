<template>
  <div v-if="enabled" class="turnstile-container">
    <img class="turnstile-loading" src="/picture/turnstile-loading.svg" alt="" />
    <div :id="containerId" class="turnstile-widget"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { getPublicConfig } from '@/api/common'

// Add global type definition
declare global {
  interface Window {
    turnstile?: {
      render: (selector: string | HTMLElement, options: any) => string
      reset: (widgetId: string) => void
      remove: (widgetId: string) => void
      getResponse: (widgetId: string) => string | undefined
    }
    hcaptcha?: {
      render: (selector: string | HTMLElement, options: any) => string
      reset: (widgetId: string) => void
      remove: (widgetId: string) => void
      getResponse: (widgetId: string) => string | undefined
    }
    dnsNekoHCaptchaOnload?: () => void
  }
}

const TURNSTILE_SCRIPT_ID = 'cloudflare-turnstile-script'
const HCAPTCHA_SCRIPT_ID = 'hcaptcha-script'
const HCAPTCHA_ONLOAD_CALLBACK = 'dnsNekoHCaptchaOnload'
let turnstileLoadPromise: Promise<void> | null = null
let hcaptchaLoadPromise: Promise<void> | null = null

const props = defineProps<{
  action: string
  /** 仅支持浅色；深色模式已全局禁用 */
  theme?: 'light'
}>()

const emit = defineEmits<{
  (e: 'success', token: string): void
  (e: 'error', code: string): void
  (e: 'expired'): void
}>()

const enabled = ref(false)
const siteKey = ref('')
const provider = ref('turnstile')
const containerId = `turnstile-${Math.random().toString(36).substring(2, 9)}`
const widgetId = ref<string | null>(null)
const rendered = ref(false)

// Check if captcha is needed for this page
const checkConfig = async () => {
  try {
    const config = await getPublicConfig()
    if (config.turnstile_enabled === 'true' && config.turnstile_site_key) {
      // Check if current page/action is in the enabled pages list
      let pages: string[] = []
      try {
        if (config.turnstile_pages) {
          pages = JSON.parse(config.turnstile_pages)
        }
      } catch (e) {
        console.error('Failed to parse turnstile_pages', e)
      }

      if (pages.includes(props.action)) {
        enabled.value = true
        siteKey.value = config.turnstile_site_key
        provider.value = config.captcha_provider === 'hcaptcha' ? 'hcaptcha' : 'turnstile'
        nextTick(() => {
          loadCaptcha()
        })
      }
    }
  } catch (error) {
    console.error('Failed to check captcha config', error)
  }
}

const loadCaptcha = async () => {
  if (provider.value === 'hcaptcha') {
    await loadHCaptcha()
  } else {
    await loadTurnstile()
  }
}

const loadTurnstile = async () => {
  if (window.turnstile) {
    renderWidget()
    return
  }

  if (!turnstileLoadPromise) {
    turnstileLoadPromise = new Promise<void>((resolve, reject) => {
      const existingScript = document.getElementById(TURNSTILE_SCRIPT_ID) as HTMLScriptElement | null

      if (existingScript) {
        existingScript.addEventListener('load', () => resolve(), { once: true })
        existingScript.addEventListener('error', () => reject(new Error('Failed to load Turnstile script')), { once: true })
        return
      }

      const script = document.createElement('script')
      script.id = TURNSTILE_SCRIPT_ID
      script.src = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
      script.async = true
      script.defer = true
      script.onload = () => resolve()
      script.onerror = () => reject(new Error('Failed to load Turnstile script'))
      document.head.appendChild(script)
    }).finally(() => {
      if (!window.turnstile) {
        turnstileLoadPromise = null
      }
    })
  }

  try {
    await turnstileLoadPromise
    renderWidget()
  } catch (error) {
    console.error('Failed to load Turnstile', error)
  }
}

const loadHCaptcha = async () => {
  if (window.hcaptcha?.render) {
    renderWidget()
    return
  }

  if (!hcaptchaLoadPromise) {
    hcaptchaLoadPromise = new Promise<void>((resolve, reject) => {
      const existingScript = document.getElementById(HCAPTCHA_SCRIPT_ID) as HTMLScriptElement | null

      window.dnsNekoHCaptchaOnload = () => {
        resolve()
      }

      if (existingScript) {
        if (window.hcaptcha?.render) {
          resolve()
          return
        }
        existingScript.addEventListener('load', () => resolve(), { once: true })
        existingScript.addEventListener('error', () => reject(new Error('Failed to load hCaptcha script')), { once: true })
        return
      }

      const script = document.createElement('script')
      script.id = HCAPTCHA_SCRIPT_ID
      script.src = `https://js.hcaptcha.com/1/api.js?render=explicit&onload=${HCAPTCHA_ONLOAD_CALLBACK}`
      script.async = true
      script.defer = true
      script.onerror = () => reject(new Error('Failed to load hCaptcha script'))
      document.head.appendChild(script)
    }).finally(() => {
      window.dnsNekoHCaptchaOnload = undefined
      if (!window.hcaptcha?.render) {
        hcaptchaLoadPromise = null
      }
    })
  }

  try {
    await hcaptchaLoadPromise
    await nextTick()
    renderWidget()
  } catch (error) {
    console.error('Failed to load hCaptcha', error)
  }
}

const renderWidget = () => {
  const container = document.getElementById(containerId)
  const captcha = provider.value === 'hcaptcha' ? window.hcaptcha : window.turnstile
  if (!captcha || !container || rendered.value) return

  // Clean up existing widget if any
  if (widgetId.value) {
    try {
      captcha.remove(widgetId.value)
    } catch (e) {
      // ignore
    }
    widgetId.value = null
  }

  container.innerHTML = ''

  try {
    widgetId.value = captcha.render(container, {
      sitekey: siteKey.value,
      action: props.action,
      theme: 'light',
      callback: (token: string) => {
        emit('success', token)
      },
      'error-callback': (code: string) => {
        emit('error', code)
      },
      'expired-callback': () => {
        emit('expired')
      }
    })
    rendered.value = true
  } catch (error) {
    console.error('Failed to render captcha widget', error)
  }
}

// Expose reset method
const reset = () => {
  const captcha = provider.value === 'hcaptcha' ? window.hcaptcha : window.turnstile
  if (captcha && widgetId.value) {
    captcha.reset(widgetId.value)
  }
}

const isEnabled = () => enabled.value

defineExpose({ reset, isEnabled })

onMounted(() => {
  checkConfig()
})

onBeforeUnmount(() => {
  const captcha = provider.value === 'hcaptcha' ? window.hcaptcha : window.turnstile
  if (captcha && widgetId.value) {
    try {
      captcha.remove(widgetId.value)
    } catch (e) {
      // ignore
    }
  }
  widgetId.value = null
  rendered.value = false
})

</script>

<style scoped>
.turnstile-container {
  position: relative;
  margin: 10px 0;
  display: flex;
  border: 1px solid #d9ecff;
  background: linear-gradient(135deg, #eff6ff 0%, #f8fbff 100%);
  border-radius: 15px;
  padding: 5px 15px;
  flex-wrap: wrap;
  justify-content: space-evenly;
  min-height: 80px;
  overflow: hidden;
  width: 100%;
}

.turnstile-loading {
  position: absolute;
  top: 50%;
  left: 50%;
  z-index: 1;
  max-width: calc(100% - 30px);
  height: 38px;
  pointer-events: none;
  transform: translate(-50%, -50%);
}

.turnstile-widget {
  position: relative;
  z-index: 2;
  padding-top: 6px;
}

@media (max-width: 410px) {
  .turnstile-container {
    padding: 0;
    margin: 0;
    border: none;
    background: none;
  }
}

</style>
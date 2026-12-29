import { onMounted, ref } from 'vue'

export interface PublicPageEnterOptions {
  /** Wait for async work (e.g. config fetch) before playing entrance animation */
  waitFor?: () => Promise<unknown>
}

/**
 * Triggers staggered public-page entrance animations after mount (and optional async work).
 * Pair with `public-page-ready` + `data-pub-enter` in public-design.css.
 */
export function usePublicPageEnter(options?: PublicPageEnterOptions) {
  const pageReady = ref(false)
  const pageLoading = ref(!!options?.waitFor)

  onMounted(async () => {
    try {
      if (options?.waitFor) {
        await options.waitFor()
      }
    } finally {
      pageLoading.value = false
      requestAnimationFrame(() => {
        pageReady.value = true
      })
    }
  })

  return { pageReady, pageLoading }
}

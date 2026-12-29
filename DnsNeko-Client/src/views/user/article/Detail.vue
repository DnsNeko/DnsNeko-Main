<template>
  <div class="article-detail-page">
    <div class="reading-progress" :style="{ width: progressPercent + '%' }"></div>

    <main class="detail-shell">
      <nav class="breadcrumb-nav">
        <button class="back-link" @click="router.push('/user/article')">
          <el-icon :size="16"><ArrowLeft /></el-icon>
          {{ t('article.title') }}
        </button>
        <span class="breadcrumb-sep">/</span>
        <span class="breadcrumb-current">{{ article?.title || t('common.loading') }}</span>
      </nav>

      <div v-if="loading" class="skeleton-detail">
        <div class="sk-breadcrumb"></div>
        <div class="sk-category"></div>
        <div class="sk-heading"></div>
        <div class="sk-heading short"></div>
        <div class="sk-summary"></div>
        <div class="sk-para" v-for="n in 5" :key="n"></div>
      </div>

      <article v-else-if="article" class="article-body">
        <header class="article-header">
          <div class="header-badges">
            <span class="cat-badge" :class="catBadgeClass(article.category)">
              <el-icon :size="12"><CollectionTag /></el-icon>
              {{ getCategoryName(article.category) }}
            </span>
            <span v-if="article.pinned === 1" class="pin-badge">
              <el-icon :size="12"><Top /></el-icon> {{ t('article.pinned') }}
            </span>
          </div>
          <h1>{{ article.title }}</h1>
          <div class="header-meta">
            <span class="meta-item">
              <el-icon :size="15"><Clock /></el-icon>
              {{ article.publishTime }}
            </span>
          </div>
        </header>

        <div v-if="article.summary" class="article-summary">
          <el-icon :size="18"><Reading /></el-icon>
          <p>{{ article.summary }}</p>
        </div>

        <div ref="contentRef" class="article-content" v-html="article.content"></div>

        <footer class="article-footer">
          <div class="footer-divider"></div>
          <button class="footer-back" @click="router.push('/user/article')">
            <el-icon :size="16"><ArrowLeft /></el-icon>
            {{ t('article.backToList') }}
          </button>
        </footer>
      </article>

      <div v-else class="error-state">
        <el-empty :description="t('article.notFound')">
          <template #image>
            <el-icon :size="72" color="#c0c4cc"><WarningFilled /></el-icon>
          </template>
          <el-button type="primary" @click="router.push('/user/article')">{{ t('article.backToList') }}</el-button>
        </el-empty>
      </div>
    </main>

    <button v-show="showBackTop" class="back-top-btn" @click="scrollToTop">
      <el-icon :size="20"><ArrowUp /></el-icon>
    </button>

    <el-dialog v-model="lightboxVisible" top="4vh" append-to-body class="image-lightbox" destroy-on-close>
      <div class="lightbox-toolbar">
        <el-button-group>
          <el-button :disabled="zoom <= 0.4" @click="setLightboxZoom(zoom - 0.25)">
            <el-icon :size="16"><ZoomOut /></el-icon>
          </el-button>
          <el-button @click="resetLightboxTransform">
            <el-icon :size="16"><Aim /></el-icon>
          </el-button>
          <el-button :disabled="zoom >= 4" @click="setLightboxZoom(zoom + 0.25)">
            <el-icon :size="16"><ZoomIn /></el-icon>
          </el-button>
        </el-button-group>
      </div>
      <div
        class="lightbox-body"
        @wheel.prevent="onLightboxWheel"
        @mousedown="onLightboxMouseDown"
        @touchstart.prevent="onLightboxTouchStart"
        @touchmove.prevent="onLightboxTouchMove"
        @touchend="onLightboxTouchEnd"
        @touchcancel="onLightboxTouchEnd"
      >
        <img
          v-if="lightboxSrc"
          :src="lightboxSrc"
          :style="{ transform: `translate(${imageOffsetX}px, ${imageOffsetY}px) scale(${zoom})` }"
          draggable="false"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ArrowLeft, ArrowUp, Clock, Top, Reading, WarningFilled, ZoomIn, ZoomOut, Aim, CollectionTag } from '@element-plus/icons-vue'
import { getPublicArticleDetail, type Article } from '@/api/article'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const loading = ref(false)
const article = ref<Article | null>(null)
const contentRef = ref<HTMLElement>()
const lightboxVisible = ref(false)
const lightboxSrc = ref('')
const zoom = ref(1)
const imageOffsetX = ref(0)
const imageOffsetY = ref(0)
const progressPercent = ref(0)
const showBackTop = ref(false)
const dragging = ref(false)
const dragStartX = ref(0)
const dragStartY = ref(0)
const dragBaseX = ref(0)
const dragBaseY = ref(0)
const touchMode = ref<'none' | 'drag' | 'pinch'>('none')
const pinchStartDistance = ref(0)
const pinchStartZoom = ref(1)

const catBadgeClass = (cat: string) => {
  const map: Record<string, string> = { '公告': 'cat-notice', '技术': 'cat-tech' }
  return map[cat] || 'cat-other'
}

const getCategoryName = (category?: string) => {
  if (!category) return ''
  const map: Record<string, string> = { '公告': 'notice', '技术': 'tech', '其他': 'other' }
  const key = map[category]
  return key ? t(`article.categories.${key}`) : category
}

const bindImageLightbox = async () => {
  await nextTick()
  contentRef.value?.querySelectorAll('img').forEach(img => {
    img.style.cursor = 'zoom-in'
    img.addEventListener('click', () => {
      lightboxSrc.value = (img as HTMLImageElement).src
      resetLightboxTransform()
      lightboxVisible.value = true
    })
  })
}

const setLightboxZoom = (value: number) => {
  zoom.value = Math.max(0.4, Math.min(4, value))
}

const resetLightboxTransform = () => {
  zoom.value = 1
  imageOffsetX.value = 0
  imageOffsetY.value = 0
}

const onLightboxWheel = (e: WheelEvent) => {
  const delta = e.deltaY > 0 ? -0.15 : 0.15
  setLightboxZoom(zoom.value + delta)
}

const startDrag = (clientX: number, clientY: number) => {
  dragging.value = true
  dragStartX.value = clientX
  dragStartY.value = clientY
  dragBaseX.value = imageOffsetX.value
  dragBaseY.value = imageOffsetY.value
}

const moveDrag = (clientX: number, clientY: number) => {
  if (!dragging.value) return
  imageOffsetX.value = dragBaseX.value + clientX - dragStartX.value
  imageOffsetY.value = dragBaseY.value + clientY - dragStartY.value
}

const stopDrag = () => {
  dragging.value = false
  touchMode.value = 'none'
}

const onLightboxMouseDown = (e: MouseEvent) => {
  if (e.button !== 0) return
  startDrag(e.clientX, e.clientY)
  window.addEventListener('mousemove', onLightboxMouseMove)
  window.addEventListener('mouseup', onLightboxMouseUp, { once: true })
}

const onLightboxMouseMove = (e: MouseEvent) => {
  moveDrag(e.clientX, e.clientY)
}

const onLightboxMouseUp = () => {
  stopDrag()
  window.removeEventListener('mousemove', onLightboxMouseMove)
}

const getTouchDistance = (touches: TouchList) => {
  const dx = touches[0].clientX - touches[1].clientX
  const dy = touches[0].clientY - touches[1].clientY
  return Math.hypot(dx, dy)
}

const onLightboxTouchStart = (e: TouchEvent) => {
  if (e.touches.length === 1) {
    touchMode.value = 'drag'
    startDrag(e.touches[0].clientX, e.touches[0].clientY)
    return
  }
  if (e.touches.length === 2) {
    touchMode.value = 'pinch'
    dragging.value = false
    pinchStartDistance.value = getTouchDistance(e.touches)
    pinchStartZoom.value = zoom.value
  }
}

const onLightboxTouchMove = (e: TouchEvent) => {
  if (touchMode.value === 'drag' && e.touches.length === 1) {
    moveDrag(e.touches[0].clientX, e.touches[0].clientY)
    return
  }
  if (touchMode.value === 'pinch' && e.touches.length === 2) {
    const nextZoom = pinchStartZoom.value * (getTouchDistance(e.touches) / pinchStartDistance.value)
    setLightboxZoom(nextZoom)
  }
}

const onLightboxTouchEnd = (e: TouchEvent) => {
  if (e.touches.length === 0) {
    stopDrag()
    return
  }
  if (e.touches.length === 1) {
    touchMode.value = 'drag'
    startDrag(e.touches[0].clientX, e.touches[0].clientY)
  }
}

const handleScroll = () => {
  const scrollTop = window.scrollY
  const docHeight = document.documentElement.scrollHeight - window.innerHeight
  progressPercent.value = docHeight > 0 ? Math.min(100, (scrollTop / docHeight) * 100) : 0
  showBackTop.value = scrollTop > 400
}

const scrollToTop = () => {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const fetchDetail = async () => {
  loading.value = true
  try {
    article.value = await getPublicArticleDetail(route.params.id as string)
    document.title = `${article.value.title} - DnsNeko`
    bindImageLightbox()
  } catch {
    article.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchDetail()
  window.addEventListener('scroll', handleScroll, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', handleScroll)
  window.removeEventListener('mousemove', onLightboxMouseMove)
})
</script>

<style scoped>
.article-detail-page { min-height: 100%; }

.reading-progress {
  position: fixed; top: 0; left: 0; height: 3px;
  background: linear-gradient(90deg, #3598ff, #aa3bff);
  z-index: 2000; transition: width .15s linear;
  border-radius: 0 2px 2px 0;
}

.detail-shell { max-width: 900px; min-height: 70vh; margin: 0 auto; padding: 32px 20px 48px; }

.breadcrumb-nav {
  display: flex; align-items: center; gap: 8px; margin-bottom: 32px;
  font-size: 14px; color: #909399; flex-wrap: wrap;
}
.back-link {
  display: inline-flex; align-items: center; gap: 5px;
  color: #3598ff; background: none; border: none; cursor: pointer;
  font-size: 14px; font-family: inherit; padding: 0;
  transition: color .2s;
}
.back-link:hover { color: #aa3bff; }
.breadcrumb-sep { color: #c0c4cc; }
.breadcrumb-current { color: var(--text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 360px; min-width: 0; }

.skeleton-detail { padding: 8px 0; }
.sk-breadcrumb { width: 160px; height: 16px; border-radius: 6px; background: #e5e7eb; margin-bottom: 28px; animation: shimmer 1.6s infinite; }
.sk-category { width: 56px; height: 24px; border-radius: 6px; background: #e5e7eb; margin-bottom: 20px; animation: shimmer 1.6s infinite .1s; }
.sk-heading { width: 80%; height: 32px; border-radius: 6px; background: #e5e7eb; margin-bottom: 10px; animation: shimmer 1.6s infinite .15s; }
.sk-heading.short { width: 50%; margin-bottom: 24px; }
.sk-summary { width: 100%; height: 60px; border-radius: 10px; background: #f3f4f6; margin-bottom: 28px; animation: shimmer 1.6s infinite .2s; }
.sk-para { width: 100%; height: 16px; border-radius: 6px; background: #f3f4f6; margin-bottom: 12px; animation: shimmer 1.6s infinite .25s; }
.sk-para:nth-child(odd) { width: 92%; }
@keyframes shimmer {
  0%, 100% { opacity: 1; }
  50% { opacity: .4; }
}

.article-body { background: #fff; border-radius: 20px; padding: 40px 44px 36px; border: 1px solid var(--border); box-shadow: 0 1px 4px rgba(0,0,0,.04); min-width: 0; overflow: hidden; }

.article-header { text-align: center; margin-bottom: 28px; }
.header-badges { display: flex; justify-content: center; gap: 8px; margin-bottom: 18px; flex-wrap: wrap; }
.cat-badge { display: inline-flex; align-items: center; gap: 4px; font-size: 12px; font-weight: 600; padding: 4px 12px; border-radius: 6px; letter-spacing: .3px; }
.cat-notice { background: #ecf5ff; color: #3598ff; }
.cat-tech { background: #f0f9eb; color: #67c23a; }
.cat-other { background: #f4f4f5; color: #909399; }
.pin-badge { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; color: #f56c6c; background: #fef0f0; padding: 4px 12px; border-radius: 6px; font-weight: 600; }

.article-header h1 { margin: 0 0 14px; font-size: 32px; font-weight: 700; color: var(--text-h); line-height: 1.35; letter-spacing: -.4px; overflow-wrap: anywhere; word-break: break-word; }
.header-meta { display: flex; justify-content: center; gap: 16px; flex-wrap: wrap; }
.meta-item { display: inline-flex; align-items: center; gap: 5px; font-size: 14px; color: #909399; }

.article-summary {
  display: flex; gap: 12px; padding: 18px 22px; margin-bottom: 32px;
  border-radius: 14px; background: linear-gradient(135deg, #f0f5ff 0%, #faf5ff 100%);
  border: 1px solid #e8e0f0;
  min-width: 0;
  align-items: center;
}
.article-summary .el-icon { color: #aa3bff; flex-shrink: 0; margin-top: 2px; }
.article-summary p { margin: 0; color: #5c5c7a; font-size: 15px; line-height: 1.75; min-width: 0; overflow-wrap: anywhere; word-break: break-word; }

.article-content {
  color: #303133; line-height: 1.9; font-size: 16px;
  overflow-wrap: anywhere; word-break: break-word;
  max-width: 100%;
  text-align: left;
}
.article-content :deep(h2) { font-size: 24px; margin: 36px 0 14px; color: var(--text-h); }
.article-content :deep(h3) { font-size: 20px; margin: 28px 0 10px; color: var(--text-h); }
.article-content :deep(p) { margin: 0 0 16px; overflow-wrap: anywhere; word-break: break-word; }
.article-content :deep(a) { color: #3598ff; text-decoration: none; border-bottom: 1px solid transparent; transition: border-color .2s; }
.article-content :deep(a:hover) { border-bottom-color: #3598ff; }
.article-content :deep(img) {
  max-width: 100%; border-radius: 14px;
  box-shadow: 0 0px 10px rgba(15, 23, 42, .12);
  margin: 24px auto; display: block; cursor: zoom-in;
  transition: transform .2s, box-shadow .2s;
}
.article-content :deep(img:hover) { box-shadow: 0 0px 15px rgba(15, 23, 42, .2);}
.article-content :deep(pre) { padding: 18px 20px; border-radius: 12px; background: #1e293b; color: #e2e8f0; overflow: auto; font-size: 14px; line-height: 1.65; margin: 20px 0; }
.article-content :deep(code) { font-size: 13.5px; background: #f1f5f9; color: #e64980; padding: 2px 7px; border-radius: 5px; font-family: var(--mono); }
.article-content :deep(pre code) { background: none; color: inherit; padding: 0; font-size: inherit; }
.article-content :deep(blockquote) {
  margin: 20px 0; padding: 14px 20px;
  border-left: 4px solid #3598ff; background: #f8fafc;
  color: #64748b; border-radius: 0 10px 10px 0;
}
.article-content :deep(ul), .article-content :deep(ol) { padding-left: 24px; margin: 12px 0; }
.article-content :deep(li) { margin-bottom: 6px; }
.article-content :deep(table) { width: 100%; border-collapse: collapse; margin: 20px 0; font-size: 14px; table-layout: fixed; }
.article-content :deep(th), .article-content :deep(td) { border: 1px solid var(--border); padding: 10px 14px; text-align: left; }
.article-content :deep(th) { background: #f8fafc; font-weight: 600; }

.article-footer { margin-top: 44px; }
.footer-divider { height: 1px; background: linear-gradient(90deg, transparent, var(--border), transparent); margin-bottom: 24px; }
.footer-back {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border-radius: 10px; border: 1px solid var(--border);
  background: #fff; color: #606266; font-size: 14px; cursor: pointer;
  font-family: inherit; transition: all .2s;
}
.footer-back:hover { border-color: #3598ff; color: #3598ff; background: #f0f7ff; }

.error-state { padding: 80px 0; text-align: center; }

.back-top-btn {
  position: fixed; bottom: 32px; right: 32px; z-index: 1000;
  width: 44px; height: 44px; border-radius: 14px;
  background: #fff; border: 1px solid var(--border);
  box-shadow: 0 4px 16px rgba(0,0,0,.1); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  color: #606266; transition: all .25s;
}
.back-top-btn:hover { border-color: #3598ff; color: #3598ff; box-shadow: 0 6px 22px rgba(53, 152, 255, .2); transform: translateY(-2px); }

.image-lightbox :deep(.el-dialog__header) { display: none; }
.image-lightbox :deep(.el-dialog) { max-width: 1080px; }
.image-lightbox :deep(.el-dialog__body) { padding: 12px; }
.lightbox-toolbar { display: flex; justify-content: center; margin-bottom: 14px; }
.lightbox-body {
  height: 72vh; overflow: hidden; display: flex; justify-content: center; align-items: center;
  background: #0f172a; border-radius: 14px; cursor: grab; touch-action: none;
}
.lightbox-body:active { cursor: grabbing; }
.lightbox-body img { max-width: 100%; max-height: 100%; transform-origin: center center; transition: transform .08s; user-select: none; pointer-events: none; }

@media (max-width: 768px) {
  .detail-shell { padding: 20px 0px 36px; }
  .article-body { padding: 24px 16px 28px; border-radius: 14px; }
  .article-header h1 { font-size: 24px; }
  .article-content { font-size: 15px; }
  .article-content :deep(h2) { font-size: 20px; }
  .article-content :deep(h3) { font-size: 17px; }
  .back-top-btn { bottom: 20px; right: 16px; width: 40px; height: 40px; border-radius: 12px; }
  .breadcrumb-current { max-width: 180px; }
  .image-lightbox :deep(.el-dialog) { width: 96% !important; margin: 0 auto; }
  .image-lightbox :deep(.el-dialog__body) { padding: 8px; }
  .lightbox-body { height: 76vh; border-radius: 12px; }
}

</style>
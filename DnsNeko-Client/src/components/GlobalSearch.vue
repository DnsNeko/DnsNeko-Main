<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Search, Document, Connection, Loading } from '@element-plus/icons-vue'
import { getDomainList } from '@/api/domain'

const router = useRouter()
const { t } = useI18n()

const visible = ref(false)
const keyword = ref('')
const selectedIndex = ref(0)
const inputRef = ref()
const listRef = ref()
const domainResults = ref<any[]>([])
const loading = ref(false)

const pages = computed(() => [
  { title: t('menu.dashboard'), path: '/user', icon: 'Monitor', desc: t('menu.dashboard') },
  { title: t('menu.myDomains'), path: '/user/domain/list', icon: 'MostlyCloudy', desc: t('menu.myDomains') },
  { title: t('menu.applyDomain'), path: '/user/domain/apply', icon: 'Postcard', desc: t('menu.applyDomain') },
  { title: t('menu.transferDomain'), path: '/user/domain/transfer', icon: 'Connection', desc: t('menu.transferDomain') },
  { title: t('menu.ticket'), path: '/user/ticket', icon: 'Ticket', desc: t('menu.ticket') },
  { title: t('menu.message'), path: '/user/message', icon: 'Message', desc: t('menu.message') },
  { title: t('menu.profile'), path: '/user/profile', icon: 'User', desc: t('menu.profile') }
])

const pageResults = computed(() => {
  if (!keyword.value) return []
  const kw = keyword.value.toLowerCase()
  return pages.value.filter(p => 
    p.title.toLowerCase().includes(kw) || 
    p.path.toLowerCase().includes(kw) ||
    p.desc.toLowerCase().includes(kw)
  )
})

interface SearchResultItem {
  isHeader?: boolean
  title?: string
  type?: 'page' | 'domain'
  path?: string
  domain?: string
  id?: string
  icon?: string
  desc?: string
}

const totalResults = computed<SearchResultItem[]>(() => {
  const list: SearchResultItem[] = []
  if (pageResults.value.length > 0) {
    list.push({ isHeader: true, title: t('menu.searchPage') })
    pageResults.value.forEach(p => list.push({ ...p, type: 'page' }))
  }
  if (domainResults.value.length > 0) {
    list.push({ isHeader: true, title: t('menu.searchDomain') })
    domainResults.value.forEach(d => list.push({ ...d, type: 'domain' }))
  }
  return list
})

const selectableResults = computed(() => totalResults.value.filter(item => !item.isHeader))

let searchTimer: any = null
watch(keyword, (val) => {
  selectedIndex.value = 0
  if (searchTimer) clearTimeout(searchTimer)
  
  if (!val) {
    domainResults.value = []
    return
  }

  loading.value = true
  searchTimer = setTimeout(async () => {
    try {
      const res = await getDomainList({ page: 1, size: 5, keyword: val })
      domainResults.value = res.list || []
    } catch (e) {
      console.error(e)
    } finally {
      loading.value = false
    }
  }, 300)
})

const handleKeydown = (e: KeyboardEvent) => {
  if (!visible.value) return

  if (e.key === 'ArrowDown') {
    e.preventDefault()
    if (selectableResults.value.length > 0) {
      selectedIndex.value = (selectedIndex.value + 1) % selectableResults.value.length
      scrollToSelected()
    }
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    if (selectableResults.value.length > 0) {
      selectedIndex.value = (selectedIndex.value - 1 + selectableResults.value.length) % selectableResults.value.length
      scrollToSelected()
    }
  } else if (e.key === 'Enter') {
    e.preventDefault()
    if (selectableResults.value.length > 0) {
      handleSelect(selectableResults.value[selectedIndex.value])
    }
  }
}

const scrollToSelected = () => {
  nextTick(() => {
    if (!listRef.value) return
    const items = listRef.value.querySelectorAll('.search-item')
    if (items[selectedIndex.value]) {
      items[selectedIndex.value].scrollIntoView({ block: 'nearest' })
    }
  })
}

const handleSelect = (item: any) => {
  if (item.type === 'page') {
    router.push(item.path)
  } else if (item.type === 'domain') {
    const typeQuery = item.domainType === 'external' ? '?type=external' : ''
    router.push(`/user/domain/manage/${item.id}${typeQuery}`)
  }
  visible.value = false
}

const handleGlobalKeydown = (e: KeyboardEvent) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    open()
  }
}

const open = () => {
  visible.value = true
  keyword.value = ''
  domainResults.value = []
  selectedIndex.value = 0
  nextTick(() => {
    inputRef.value?.focus()
  })
}

onMounted(() => {
  window.addEventListener('keydown', handleGlobalKeydown)
  window.addEventListener('keydown', handleKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleGlobalKeydown)
  window.removeEventListener('keydown', handleKeydown)
})

defineExpose({ open })
</script>

<template>
  <el-dialog
    v-model="visible"
    :show-close="false"
    class="global-search-dialog"
    width="600px"
    top="10vh"
    append-to-body
  >
    <div class="search-container">
      <div class="search-input-wrapper">
        <el-icon class="search-icon"><Search /></el-icon>
        <input
          ref="inputRef"
          v-model="keyword"
          class="search-input"
          :placeholder="t('menu.searchPlaceholder')"
        />
        <div class="search-input-suffix">
          <el-icon v-if="loading" class="is-loading"><Loading /></el-icon>
          <div class="enter-hint">&#8629;</div>
        </div>
      </div>

      <div class="search-content" v-show="keyword">
        <div v-if="totalResults.length > 0" class="search-list" ref="listRef">
          <template v-for="(item, index) in totalResults" :key="index">
            <div v-if="item.isHeader" class="search-header">{{ item.title }}</div>
            <div
              v-else
              class="search-item"
              :class="{ 'is-active': selectableResults.indexOf(item) === selectedIndex }"
              @click="handleSelect(item)"
              @mouseenter="selectedIndex = selectableResults.indexOf(item)"
            >
              <div class="item-icon">
                <el-icon v-if="item.type === 'page'"><Document /></el-icon>
                <el-icon v-else><Connection /></el-icon>
              </div>
              <div class="item-content">
                <div class="item-title">{{ item.type === 'page' ? item.title : item.domain }}</div>
                <div class="item-desc">{{ item.type === 'page' ? item.path : t('menu.searchManageDomain') }}</div>
              </div>
              <div class="item-action">
                <div class="enter-hint">&#8629;</div>
              </div>
            </div>
          </template>
        </div>
        <div v-else class="search-empty">
          <el-empty :image-size="60" :description="t('menu.searchEmpty')" />
        </div>
      </div>

      <div class="search-footer">
        <div class="footer-item">
          <span class="key">&#8629;</span>
          <span>{{ t('menu.searchSelect') }}</span>
        </div>
        <div class="footer-item">
          <span class="key">&#8593;</span>
          <span class="key">&#8595;</span>
          <span>{{ t('menu.searchSwitch') }}</span>
        </div>
        <div class="footer-item">
          <span class="key">ESC</span>
          <span>{{ t('menu.searchClose') }}</span>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<style>
.global-search-dialog {
  padding: 0 !important;
  border-radius: 12px !important;
  overflow: hidden;
  background: transparent !important;
  box-shadow: none !important;
}
.global-search-dialog .el-dialog__header {
  display: none;
}
.global-search-dialog .el-dialog__body {
  padding: 0;
}
</style>

<style scoped>
.search-container {
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 20px 40px -10px rgba(0,0,0,0.1);
}

.search-input-wrapper {
  display: flex;
  align-items: center;
  padding: 0 16px;
  height: 60px;
  border-bottom: 1px solid #f0f0f0;
  background: #f8fafc;
}

.search-icon {
  font-size: 20px;
  color: #94a3b8;
  margin-right: 12px;
}

.search-input {
  flex: 1;
  border: none;
  background: transparent;
  font-size: 16px;
  color: #1e293b;
  outline: none;
}

.search-input::placeholder {
  color: #94a3b8;
}

.search-input-suffix {
  display: flex;
  align-items: center;
  gap: 8px;
}

.enter-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  color: #94a3b8;
  font-size: 12px;
}

.search-content {
  max-height: 400px;
  overflow-y: auto;
  padding: 8px;
}

.search-header {
  padding: 8px 12px;
  font-size: 12px;
  color: #94a3b8;
  font-weight: 500;
}

.search-item {
  display: flex;
  align-items: center;
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.search-item.is-active {
  background: #f1f5f9;
}

.item-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  background: #ffffff;
  border-radius: 8px;
  color: #64748b;
  margin-right: 12px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.05);
}

.search-item.is-active .item-icon {
  color: #409eff;
}

.item-content {
  flex: 1;
  min-width: 0;
}

.item-title {
  font-size: 14px;
  color: #1e293b;
  margin-bottom: 4px;
}

.item-desc {
  font-size: 12px;
  color: #94a3b8;
}

.item-action {
  opacity: 0;
  color: #94a3b8;
  transition: opacity 0.2s;
}

.search-item.is-active .item-action {
  opacity: 1;
}

.search-empty {
  padding: 40px 0;
}

.search-footer {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-top: 1px solid #f0f0f0;
  background: #ffffff;
  gap: 24px;
}

.footer-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #64748b;
}

.key {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 20px;
  padding: 0 6px;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  color: #64748b;
  font-family: inherit;
  font-size: 11px;
}
</style>

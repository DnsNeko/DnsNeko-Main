<template>
  <el-cascader
    v-if="!isMobile"
    v-model="cascaderValue"
    :options="cascaderOptions"
    :props="cascaderProps"
    :placeholder="placeholder"
    :disabled="disabled"
    :clearable="clearable"
    :filterable="true"
    :filter-method="cascaderFilterMethod"
    :show-all-levels="!showSelectedLabel"
    :style="selectStyle"
    popper-class="geo-line-cascader-dropdown"
  />

  <el-select
    v-else
    v-model="innerValue"
    :placeholder="placeholder"
    :disabled="disabled"
    :clearable="clearable"
    :style="selectStyle"
    popper-class="geo-line-select-dropdown"
    @visible-change="handleVisibleChange"
  >
    <template v-if="showSelectedLabel" #label="{ value: selectedValue }">
      <span>{{ formatSelectedLabel(String(selectedValue ?? '')) }}</span>
    </template>

    <template #header>
      <el-input
        v-model="searchKeyword"
        class="geo-line-search"
        :placeholder="searchPlaceholder"
        size="small"
        clearable
        :disabled="disabled"
      />
    </template>

    <template v-if="isMobileSearching">
      <el-option
        v-for="item in mobileSearchResults"
        :key="item.value"
        :label="item.label"
        :value="item.value"
        class="geo-line-search-result-option"
      />
    </template>

    <template v-else>
      <el-option
        :label="defaultLabel"
        value="default"
        class="geo-line-default-option"
      />

      <template v-for="category in mobileBrowseTree" :key="category.key">
        <el-option
          :value="`__cat__${category.key}`"
          :label="category.label"
          disabled
          class="geo-line-group-option"
        >
          <div class="geo-line-group-header" @click.stop="toggleCategory(category.key)">
            <span>{{ category.label }}</span>
            <span class="geo-line-group-toggle">{{ isCategoryExpanded(category.key) ? '−' : '+' }}</span>
          </div>
        </el-option>

        <template v-if="category.type === 'region'">
          <template v-for="country in category.countries" :key="country.code">
            <el-option
              v-show="isCategoryExpanded(category.key)"
              :value="`__country__${country.code}`"
              :label="country.label"
              disabled
              class="geo-line-country-option"
            >
              <div class="geo-line-country-header" @click.stop="toggleCountry(country.code)">
                <span>{{ country.label }}</span>
                <span class="geo-line-group-toggle">{{ isCountryExpanded(country.code) ? '−' : '+' }}</span>
              </div>
            </el-option>

            <template v-if="isCategoryExpanded(category.key) && isCountryExpanded(country.code)">
              <el-option
                v-for="item in country.countryWide"
                :key="item.value"
                :label="item.label"
                :value="item.value"
                class="geo-line-country-wide-option"
              />

              <el-option
                v-for="item in country.subregions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
                class="geo-line-subregion-option"
              />
            </template>
          </template>
        </template>

        <template v-else-if="isCategoryExpanded(category.key)">
          <el-option
            v-for="item in category.options"
            :key="item.value"
            :label="item.label"
            :value="item.value"
            class="geo-line-flat-option"
          />
        </template>
      </template>
    </template>
  </el-select>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  getGeoLineCatalog,
  type GeoLineApiScope,
  type GeoLineCatalog,
  type GeoLineCategory,
  type GeoLineOption,
  type GeoRegionGroup
} from '@/api/geo-line'
import {
  buildGeoLineSearchText,
  ensureGeoLineLabelMap,
  getGeoLineShortLabel,
  getGeoOptionDisplayLabel,
  isCountryWideGeoLine
} from '@/utils/dns-geo-line'

interface GeoLineCascaderOption {
  value: string
  label: string
  children?: GeoLineCascaderOption[]
  leaf?: boolean
  searchText?: string
}

interface MobileLineOption {
  value: string
  label: string
}

interface MobileCountryNode {
  code: string
  label: string
  countryWide: MobileLineOption[]
  subregions: MobileLineOption[]
}

interface MobileCategoryNode {
  key: string
  label: string
  type: 'region' | 'flat'
  countries?: MobileCountryNode[]
  options?: MobileLineOption[]
}

interface MobileSearchEntry {
  value: string
  label: string
  searchText: string
}

const MOBILE_BREAKPOINT = 768
const MOBILE_SEARCH_DEBOUNCE_MS = 200
const MOBILE_SEARCH_RESULT_LIMIT = 200

const props = withDefaults(defineProps<{
  modelValue?: string
  locale?: string
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  width?: string
  showSelectedLabel?: boolean
  apiScope?: GeoLineApiScope
}>(), {
  locale: 'zh-CN',
  placeholder: '请选择线路',
  disabled: false,
  clearable: false,
  width: '100%',
  showSelectedLabel: true,
  apiScope: 'user'
})

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const catalog = ref<GeoLineCatalog | null>(null)
const innerValue = ref(normalizeIncomingValue(props.modelValue))
const searchKeyword = ref('')
const debouncedSearchKeyword = ref('')
const isMobile = ref(false)
const mobileBrowseTree = ref<MobileCategoryNode[]>([])
const mobileSearchIndex = ref<MobileSearchEntry[]>([])
const expandedCategories = ref<Record<string, boolean>>({
  continent: true,
  region: true,
  asn: false
})
const expandedCountries = ref<Record<string, boolean>>({})

let mobileSearchDebounceTimer: ReturnType<typeof setTimeout> | null = null

const selectStyle = computed(() => ({ width: props.width }))

const cascaderProps = {
  expandTrigger: 'hover' as const,
  emitPath: false
}

function normalizeIncomingValue(value?: string) {
  if (value === undefined || value === null || value === '') {
    return props.clearable ? '' : 'default'
  }
  return value
}

const isZh = computed(() => props.locale.startsWith('zh'))
const searchPlaceholder = computed(() => (isZh.value ? '搜索线路' : 'Search lines'))
const defaultLabel = computed(() => {
  const option = catalog.value?.defaultOption
  if (!option) {
    return isZh.value ? '默认' : 'Default'
  }
  return isZh.value ? option.labelZh : option.labelEn
})

const isMobileSearching = computed(() => debouncedSearchKeyword.value.trim().length > 0)

const mobileSearchResults = computed(() => {
  const keyword = debouncedSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return []
  }

  const results: MobileSearchEntry[] = []
  for (const entry of mobileSearchIndex.value) {
    if (entry.searchText.includes(keyword)) {
      results.push(entry)
      if (results.length >= MOBILE_SEARCH_RESULT_LIMIT) {
        break
      }
    }
  }
  return results
})

const buildMobileCatalogData = () => {
  if (!catalog.value) {
    mobileBrowseTree.value = []
    mobileSearchIndex.value = []
    return
  }

  const browseTree: MobileCategoryNode[] = []
  const searchIndex: MobileSearchEntry[] = []
  const defaultOption = catalog.value.defaultOption

  searchIndex.push({
    value: defaultOption.value,
    label: isZh.value ? defaultOption.labelZh : defaultOption.labelEn,
    searchText: buildGeoLineSearchText(defaultOption, undefined, props.locale)
  })

  for (const category of catalog.value.categories) {
    if (category.key === 'region') {
      const countries: MobileCountryNode[] = []

      for (const group of category.groups || []) {
        const countryWide: MobileLineOption[] = []
        const subregions: MobileLineOption[] = []
        const countryName = isZh.value ? group.labelZh : group.labelEn

        for (const item of group.subregions || []) {
          const label = getGeoOptionDisplayLabel(item, props.locale, group)
          const lineOption: MobileLineOption = {
            value: item.value,
            label
          }

          if (isCountryWideGeoLine(item.value)) {
            countryWide.push(lineOption)
          } else {
            subregions.push(lineOption)
          }

          searchIndex.push({
            value: item.value,
            label: `${countryName} / ${label}`,
            searchText: buildGeoLineSearchText(item, group, props.locale)
          })
        }

        countries.push({
          code: group.code,
          label: countryName,
          countryWide,
          subregions
        })
      }

      browseTree.push({
        key: category.key,
        label: isZh.value ? category.labelZh : category.labelEn,
        type: 'region',
        countries
      })
      continue
    }

    const options: MobileLineOption[] = []
    for (const item of category.options || []) {
      const label = getGeoOptionDisplayLabel(item, props.locale)
      options.push({
        value: item.value,
        label
      })
      searchIndex.push({
        value: item.value,
        label,
        searchText: buildGeoLineSearchText(item, undefined, props.locale)
      })
    }

    browseTree.push({
      key: category.key,
      label: isZh.value ? category.labelZh : category.labelEn,
      type: 'flat',
      options
    })
  }

  mobileBrowseTree.value = browseTree
  mobileSearchIndex.value = searchIndex
}

const scheduleMobileSearchUpdate = (keyword: string) => {
  if (mobileSearchDebounceTimer) {
    clearTimeout(mobileSearchDebounceTimer)
  }
  mobileSearchDebounceTimer = setTimeout(() => {
    debouncedSearchKeyword.value = keyword
  }, MOBILE_SEARCH_DEBOUNCE_MS)
}

const cascaderValue = computed({
  get: () => {
    if (innerValue.value === '' && props.clearable) {
      return null
    }
    return innerValue.value || (props.clearable ? null : 'default')
  },
  set: (value: string | null | undefined) => {
    innerValue.value = value ?? (props.clearable ? '' : 'default')
  }
})

const buildCountrySearchText = (group: GeoRegionGroup) =>
  [
    group.code,
    group.labelZh,
    group.labelEn,
    ...(group.keywords || [])
  ].join(' ').toLowerCase()

const buildCascaderLeafOption = (
  option: GeoLineOption,
  label: string,
  group?: GeoRegionGroup
): GeoLineCascaderOption => ({
  value: option.value,
  label,
  leaf: true,
  searchText: buildGeoLineSearchText(option, group, props.locale)
})

const cascaderOptions = computed<GeoLineCascaderOption[]>(() => {
  if (!catalog.value) {
    return []
  }

  const options: GeoLineCascaderOption[] = []
  const defaultOption = catalog.value.defaultOption

  options.push(
    buildCascaderLeafOption(
      defaultOption,
      isZh.value ? defaultOption.labelZh : defaultOption.labelEn
    )
  )

  for (const category of catalog.value.categories) {
    const categoryChildren: GeoLineCascaderOption[] = []

    if (category.key === 'region') {
      for (const group of category.groups || []) {
        const countryChildren: GeoLineCascaderOption[] = []

        for (const item of group.subregions || []) {
          countryChildren.push(
            buildCascaderLeafOption(item, optionLabel(item, group), group)
          )
        }

        if (countryChildren.length > 0) {
          categoryChildren.push({
            value: `__country__${group.code}`,
            label: countryLabel(group),
            children: countryChildren,
            searchText: buildCountrySearchText(group)
          })
        }
      }
    } else {
      for (const item of category.options || []) {
        categoryChildren.push(
          buildCascaderLeafOption(item, optionLabel(item))
        )
      }
    }

    if (categoryChildren.length > 0) {
      options.push({
        value: `__cat__${category.key}`,
        label: categoryLabel(category),
        children: categoryChildren
      })
    }
  }

  return options
})

const cascaderFilterMethod = (node: { data: GeoLineCascaderOption; text: string }, keyword: string) => {
  const normalizedKeyword = keyword.trim().toLowerCase()
  if (!normalizedKeyword) {
    return true
  }

  const data = node.data
  if (data.searchText) {
    return data.searchText.includes(normalizedKeyword)
  }

  return node.text.toLowerCase().includes(normalizedKeyword)
}

const updateIsMobile = () => {
  isMobile.value = window.matchMedia(`(max-width: ${MOBILE_BREAKPOINT}px)`).matches
}

watch(() => props.modelValue, (value) => {
  innerValue.value = normalizeIncomingValue(value)
})

watch(innerValue, (value) => {
  if (value === '' && props.clearable) {
    emit('update:modelValue', '')
    return
  }
  if (value && !value.startsWith('__')) {
    emit('update:modelValue', value)
  }
})

const formatSelectedLabel = (value: string) => {
  if (!value) {
    return ''
  }
  return getGeoLineShortLabel(value, props.locale)
}

const categoryLabel = (category: GeoLineCategory) => (isZh.value ? category.labelZh : category.labelEn)
const countryLabel = (group: GeoRegionGroup) => (isZh.value ? group.labelZh : group.labelEn)
const optionLabel = (option: GeoLineOption, group?: GeoRegionGroup) =>
  getGeoOptionDisplayLabel(option, props.locale, group)

const isCategoryExpanded = (key: string) => expandedCategories.value[key] !== false
const isCountryExpanded = (code: string) => expandedCountries.value[code] === true

const toggleCategory = (key: string) => {
  expandedCategories.value[key] = !isCategoryExpanded(key)
}

const toggleCountry = (code: string) => {
  expandedCountries.value[code] = !isCountryExpanded(code)
}

const handleVisibleChange = (visible: boolean) => {
  if (!visible) {
    searchKeyword.value = ''
    debouncedSearchKeyword.value = ''
    if (mobileSearchDebounceTimer) {
      clearTimeout(mobileSearchDebounceTimer)
      mobileSearchDebounceTimer = null
    }
  }
}

watch(searchKeyword, (value) => {
  scheduleMobileSearchUpdate(value)
})

watch([catalog, () => props.locale], () => {
  buildMobileCatalogData()
}, { immediate: true })

onMounted(async () => {
  updateIsMobile()
  window.addEventListener('resize', updateIsMobile)
  catalog.value = await getGeoLineCatalog(false, props.apiScope)
  await ensureGeoLineLabelMap(catalog.value, props.apiScope)
})

onUnmounted(() => {
  window.removeEventListener('resize', updateIsMobile)
  if (mobileSearchDebounceTimer) {
    clearTimeout(mobileSearchDebounceTimer)
    mobileSearchDebounceTimer = null
  }
})
</script>

<style scoped>
.geo-line-search :deep(.el-input__wrapper) {
  border-radius: 6px;
}

.geo-line-group-header,
.geo-line-country-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: 100%;
  cursor: pointer;
  user-select: none;
  font-size: 14px;
}

.geo-line-group-toggle {
  flex-shrink: 0;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}
</style>

<style>
.geo-line-cascader-dropdown.el-cascader__dropdown {
  --geo-line-cascader-item-height: 34px;
}

.geo-line-cascader-dropdown .el-cascader-menu {
  min-width: 180px;
}

.geo-line-cascader-dropdown .el-cascader-node {
  height: var(--geo-line-cascader-item-height);
  line-height: var(--geo-line-cascader-item-height);
  font-size: 14px;
}

.geo-line-select-dropdown.el-select-dropdown {
  --geo-line-item-height: 34px;
  padding: 4px 0;
}

.geo-line-select-dropdown .el-select-dropdown__item {
  height: var(--geo-line-item-height);
  line-height: var(--geo-line-item-height);
  padding: 0 12px;
  font-size: 14px;
}

.geo-line-select-dropdown .geo-line-group-option.el-select-dropdown__item.is-disabled,
.geo-line-select-dropdown .geo-line-country-option.el-select-dropdown__item.is-disabled {
  cursor: pointer;
  opacity: 1;
  padding: 0 12px !important;
}

.geo-line-select-dropdown .geo-line-group-option.el-select-dropdown__item.is-disabled {
  background: var(--el-fill-color);
  color: var(--el-text-color-primary);
  font-weight: 500;
}

.geo-line-select-dropdown .geo-line-country-option.el-select-dropdown__item.is-disabled {
  padding-left: 28px !important;
  background: var(--el-fill-color-light);
  color: var(--el-text-color-regular);
}

.geo-line-select-dropdown .geo-line-country-wide-option.el-select-dropdown__item {
  padding-left: 44px !important;
  background: var(--el-fill-color-lighter);
}

.geo-line-select-dropdown .geo-line-subregion-option.el-select-dropdown__item {
  padding-left: 60px !important;
  background: var(--el-bg-color);
}

.geo-line-select-dropdown .geo-line-search-result-option.el-select-dropdown__item {
  padding-left: 12px !important;
}

.geo-line-select-dropdown .geo-line-flat-option.el-select-dropdown__item {
  padding-left: 28px !important;
  background: var(--el-fill-color-lighter);
}

.geo-line-select-dropdown .geo-line-group-option.el-select-dropdown__item.is-disabled.hover,
.geo-line-select-dropdown .geo-line-country-option.el-select-dropdown__item.is-disabled.hover {
  background: var(--el-fill-color);
}

.geo-line-select-dropdown .geo-line-country-option.el-select-dropdown__item.is-disabled.hover {
  background: var(--el-fill-color-light);
}

.geo-line-select-dropdown .geo-line-country-wide-option.el-select-dropdown__item.hover,
.geo-line-select-dropdown .geo-line-subregion-option.el-select-dropdown__item.hover,
.geo-line-select-dropdown .geo-line-flat-option.el-select-dropdown__item.hover {
  background: var(--el-fill-color);
}

.geo-line-select-dropdown .geo-line-country-wide-option.el-select-dropdown__item.selected,
.geo-line-select-dropdown .geo-line-subregion-option.el-select-dropdown__item.selected,
.geo-line-select-dropdown .geo-line-flat-option.el-select-dropdown__item.selected {
  color: var(--el-color-primary);
  font-weight: 500;
}
</style>

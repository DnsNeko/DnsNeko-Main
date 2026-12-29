<template>
  <div class="article-page">
    <main class="article-shell">
      <section class="hero">
        <div class="hero-icon">
          <el-icon :size="36"><Notebook /></el-icon>
        </div>
        <h1>{{ t('article.title') }}</h1>
        <p class="hero-desc">{{ t('article.description') }}</p>
        <div class="hero-stats" v-if="total > 0">
          <span class="stat-item">{{ t('article.total', { total }) }}</span>
        </div>
      </section>

      <div class="filter-bar">
        <div class="category-chips">
          <button
            :class="['chip', { active: !queryParams.category }]"
            @click="selectCategory(undefined)"
          >{{ t('article.filter.all') }}</button>
          <button
            v-for="cat in categories"
            :key="cat"
            :class="['chip', { active: queryParams.category === cat }]"
            @click="selectCategory(cat)"
          >{{ getCategoryName(cat) }}</button>
        </div>
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('article.searchPlaceholder')"
          clearable
          :prefix-icon="Search"
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
      </div>

      <div v-if="loading" class="skeleton-grid">
        <div v-for="n in 6" :key="n" class="skeleton-card">
          <div class="sk-badge"></div>
          <div class="sk-title"></div>
          <div class="sk-line"></div>
          <div class="sk-line short"></div>
        </div>
      </div>

      <div v-else-if="articleList.length === 0" class="empty-state">
        <el-empty :description="t('article.empty')">
          <template #image>
            <el-icon :size="72" color="#c0c4cc"><Document /></el-icon>
          </template>
        </el-empty>
      </div>

      <div v-else class="article-grid">
        <article
          v-for="article in articleList"
          :key="article.id"
          class="article-card"
          @click="router.push(`/user/article/${article.id}`)"
        >
          <div class="card-badges">
            <span class="category-badge" :class="badgeClass(article.category)">
              <el-icon :size="12"><CollectionTag /></el-icon>
              {{ getCategoryName(article.category) }}
            </span>
            <span v-if="article.pinned === 1" class="pinned-badge">
              <el-icon :size="12"><Top /></el-icon> {{ t('article.pinned') }}
            </span>
            <span class="articles-badge">
              <el-icon :size="12"><Collection /></el-icon>
              Articles
            </span>
          </div>
            <h2 class="card-title">{{ article.title }}</h2>
            <p class="card-excerpt">{{ article.summary || t('article.defaultSummary') }}</p>
          <div class="card-footer">
            <span class="card-date">
              <el-icon :size="14"><Clock /></el-icon>
              {{ article.publishTime }}
            </span>
            <span class="card-arrow">
              {{ t('article.readMore') }} <el-icon :size="14"><ArrowRight /></el-icon>
            </span>
          </div>
        </article>
      </div>

      <div v-if="total > queryParams.size" class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          layout="total, prev, pager, next, jumper"
          background
          :total="total"
          @change="fetchList"
        />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Notebook, Search, Document, Top, Clock, ArrowRight, CollectionTag } from '@element-plus/icons-vue'
import { getPublicArticleList, type Article, type ArticleListParams } from '@/api/article'

const router = useRouter()
const { t } = useI18n()
const categories = ['公告', '技术', '其他']
const loading = ref(false)
const articleList = ref<Article[]>([])
const total = ref(0)
const queryParams = reactive<ArticleListParams>({ page: 1, size: 10 })

const badgeClass = (cat: string) => {
  const map: Record<string, string> = { '公告': 'badge-notice', '技术': 'badge-tech' }
  return map[cat] || 'badge-other'
}

const getCategoryName = (category: string) => {
  const map: Record<string, string> = { '公告': 'notice', '技术': 'tech', '其他': 'other' }
  const key = map[category]
  return key ? t(`article.categories.${key}`) : category
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getPublicArticleList(queryParams)
    articleList.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const selectCategory = (cat: string | undefined) => {
  queryParams.category = cat
  handleSearch()
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped>
.article-page { min-height: 100%; }
.article-shell { max-width: 1040px; margin: 0 auto; padding: 40px 20px 48px; }

.hero { text-align: center; margin-bottom: 36px; }
.hero-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 72px; height: 72px; border-radius: 20px;
  background: linear-gradient(145deg, #5b7dff, #7f9dff);
  color: #fff; margin-bottom: 20px; box-shadow: 0 8px 28px rgba(53, 152, 255, .28);
}
.hero h1 { margin: 0 0 10px; font-size: 36px; font-weight: 700; color: var(--text-h); letter-spacing: -.5px; }
.hero-desc { color: var(--text); font-size: 16px; margin: 0; }
.hero-stats { margin-top: 14px; }
.stat-item { font-size: 13px; color: #909399; background: #f0f2f5; padding: 4px 14px; border-radius: 20px; }

.filter-bar {
  display: flex; align-items: center; gap: 16px; margin-bottom: 28px;
  padding: 8px; background: #fff; border-radius: 16px;
  border: 1px solid var(--border); box-shadow: 0 1px 4px rgba(0,0,0,.04);
  flex-wrap: wrap;
}
.category-chips { display: flex; gap: 6px; flex-wrap: wrap; }
.chip {
  padding: 7px 18px; border-radius: 10px; border: 1px solid var(--border);
  background: #fff; color: #606266; font-size: 14px; cursor: pointer;
  transition: all .2s; font-family: inherit; white-space: nowrap;
}
.chip:hover { border-color: #3598ff; color: #3598ff; }
.chip.active { background: #3598ff; border-color: #3598ff; color: #fff; }
.search-input { width: 240px; flex-shrink: 0; margin-left: auto; }

.skeleton-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 18px; }
.skeleton-card {
  padding: 24px; border-radius: 16px; background: #fff;
  border: 1px solid var(--border);
}
.sk-badge { width: 52px; height: 22px; border-radius: 6px; background: #e5e7eb; margin-bottom: 16px; animation: shimmer 1.6s infinite; }
.sk-title { width: 70%; height: 22px; border-radius: 6px; background: #e5e7eb; margin-bottom: 10px; animation: shimmer 1.6s infinite .1s; }
.sk-line { width: 100%; height: 14px; border-radius: 6px; background: #f3f4f6; margin-bottom: 8px; animation: shimmer 1.6s infinite .2s; }
.sk-line.short { width: 55%; }
@keyframes shimmer {
  0%, 100% { opacity: 1; }
  50% { opacity: .4; }
}

.empty-state { padding: 80px 0; }

.article-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 18px; }
.article-card {
  display: flex; flex-direction: column; padding: 24px;
  border-radius: 16px; border: 1px solid var(--border);
  background: #fff; cursor: pointer;
  transition: all .25s cubic-bezier(.4,0,.2,1);
  box-shadow: 0 1px 3px rgba(0,0,0,.04);
  min-width: 0;
}
.article-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(53, 152, 255, .12);
  border-color: #c4d9f0;
}
.card-badges { display: flex; align-items: center; gap: 8px; margin-bottom: 14px; flex-wrap: wrap; }
.category-badge {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 6px;
  letter-spacing: .3px;
}
.badge-notice { background: #409eff; color: #ffffff; }
.badge-tech { background: #e6a23c; color: #ffffff; }
.badge-other { background: #67c23a; color: #ffffff; }
.pinned-badge {
  display: inline-flex; align-items: center; gap: 3px;
  font-size: 12px; color: #ffffff; background: #f56c6c;
  padding: 3px 10px; border-radius: 6px; font-weight: 600;
}
.articles-badge {
    display: inline-flex; align-items: center; gap: 3px;
  font-size: 12px; color: #ffffff; background: #909399;
  padding: 3px 10px; border-radius: 6px; font-weight: 600;
}
.card-title {
  margin: 0 0 10px; font-size: 18px; font-weight: 600; color: var(--text-h);
  line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  overflow-wrap: anywhere; word-break: break-word;
  text-align: left;
}
.card-excerpt {
  margin: 0 0 16px; font-size: 14px; color: var(--text); line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  flex: 1;
  overflow-wrap: anywhere; word-break: break-word;
  text-align: left;
}
.card-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 14px; border-top: 1px solid #f0f0f0;
  gap: 12px; min-width: 0;
}
.card-date { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: #909399; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.card-arrow {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: 13px; color: #3598ff; font-weight: 500;
  transition: gap .2s;
  flex-shrink: 0;
}
.article-card:hover .card-arrow { gap: 8px; }

.pagination-container { margin-top: 36px; display: flex; justify-content: center; }

@media (max-width: 950px) {
  .skeleton-grid, .article-grid { grid-template-columns: 1fr; }
}

@media (max-width: 768px) {
  .article-shell { padding: 24px 14px 36px; }
  .hero h1 { font-size: 28px; }
  .hero-icon { width: 56px; height: 56px; border-radius: 16px; }
  .filter-bar { flex-direction: column; align-items: stretch; padding: 12px; }
  .search-input { width: 100%; margin-left: 0; }
  .article-card { padding: 18px; }
}
</style>

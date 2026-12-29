<template>
  <el-card shadow="never" class="article-card">
    <template #header>
      <div class="card-header">
        <span>文章管理</span>
        <div>
          <el-button type="primary" @click="router.push('/admin/article/create')">发布文章</el-button>
          <el-button @click="fetchList">刷新</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" :model="queryParams" class="filter-form">
      <el-form-item label="分类">
        <el-select v-model="queryParams.category" placeholder="全部分类" clearable style="width: 140px">
          <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>
      <el-form-item label="可见性">
        <el-select v-model="queryParams.visibility" placeholder="全部" clearable style="width: 140px">
          <el-option label="公开" :value="1" />
          <el-option label="隐藏" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="queryParams.keyword" placeholder="搜索标题" clearable style="width: 220px" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="articleList" style="width: 100%">
      <el-table-column prop="id" label="ID" width="215" show-overflow-tooltip />
      <el-table-column label="标题" min-width="220" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" :underline="false" @click="router.push(`/admin/article/edit/${scope.row.id}`)">{{ scope.row.title }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="category" label="分类" width="100">
        <template #default="scope"><el-tag>{{ scope.row.category }}</el-tag></template>
      </el-table-column>
      <el-table-column label="状态" width="150">
        <template #default="scope">
          <el-tag v-if="scope.row.pinned === 1" type="danger" class="mr-1">置顶</el-tag>
          <el-tag :type="scope.row.visibility === 1 ? 'success' : 'info'">{{ scope.row.visibility === 1 ? '公开' : '隐藏' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="发布时间" width="220" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="router.push(`/admin/article/edit/${scope.row.id}`)">编辑</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        :total="total"
        @change="fetchList"
      />
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteArticle, getAdminArticleList, type Article, type ArticleListParams } from '@/api/article'

const router = useRouter()
const categories = ['公告', '技术', '其他']
const loading = ref(false)
const articleList = ref<Article[]>([])
const total = ref(0)

const queryParams = reactive<ArticleListParams>({ page: 1, size: 10 })

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getAdminArticleList(queryParams)
    articleList.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const resetQuery = () => {
  queryParams.category = undefined
  queryParams.visibility = undefined
  queryParams.keyword = undefined
  handleSearch()
}

const handleDelete = (row: Article) => {
  ElMessageBox.confirm(`确定删除文章「${row.title}」吗？`, '警告', { type: 'warning' }).then(async () => {
    await deleteArticle(row.id)
    ElMessage.success('删除成功')
    fetchList()
  })
}

onMounted(fetchList)
</script>

<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; font-weight: 600; }
.filter-form { margin-bottom: 16px; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
.mr-1 { margin-right: 4px; }
</style>

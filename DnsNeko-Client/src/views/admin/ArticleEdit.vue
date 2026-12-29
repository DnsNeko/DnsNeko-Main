<template>
  <el-card shadow="never" class="article-edit-card">
    <template #header>
      <div class="card-header">
        <span>{{ isEdit ? '编辑文章' : '发布文章' }}</span>
        <el-button @click="router.push('/admin/article')">返回列表</el-button>
      </div>
    </template>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" placeholder="请输入文章标题" maxlength="200" show-word-limit />
      </el-form-item>
      <el-form-item label="摘要">
        <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="可选，未填写时前台显示内容摘要" maxlength="500" show-word-limit />
      </el-form-item>
      <el-row :gutter="12">
        <el-col :span="8">
          <el-form-item label="分类" prop="category">
            <el-select v-model="form.category" style="width: 100%">
              <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="可见性" prop="visibility">
            <el-radio-group v-model="form.visibility">
              <el-radio :value="1">公开</el-radio>
              <el-radio :value="0">隐藏</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="置顶" prop="pinned">
            <el-switch v-model="form.pinned" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="模式">
        <el-radio-group v-model="mode">
          <el-radio-button label="edit">编辑</el-radio-button>
          <el-radio-button label="preview">预览</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="内容" prop="content">
        <el-input v-if="mode === 'edit'" v-model="form.content" type="textarea" :rows="24" placeholder="支持 HTML 代码，可直接插入 img 标签" />
        <div v-else class="article-preview article-content" v-html="form.content"></div>
      </el-form-item>
    </el-form>

    <div class="footer-actions">
      <el-button @click="router.push('/admin/article')">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitForm">{{ isEdit ? '保存修改' : '发布' }}</el-button>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { createArticle, getAdminArticleDetail, updateArticle } from '@/api/article'

const route = useRoute()
const router = useRouter()
const categories = ['公告', '技术', '其他']
const submitting = ref(false)
const mode = ref('edit')
const formRef = ref<FormInstance>()
const articleId = computed(() => route.params.id as string | undefined)
const isEdit = computed(() => !!articleId.value)

const form = reactive({ title: '', summary: '', content: '', category: '公告', visibility: 1, pinned: 0 })
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

const fetchDetail = async () => {
  if (!articleId.value) return
  const detail = await getAdminArticleDetail(articleId.value)
  form.title = detail.title
  form.summary = detail.summary || ''
  form.content = detail.content || ''
  form.category = detail.category
  form.visibility = detail.visibility
  form.pinned = detail.pinned
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      if (articleId.value) {
        await updateArticle(articleId.value, form)
        ElMessage.success('保存成功')
      } else {
        await createArticle(form)
        ElMessage.success('发布成功')
      }
      router.push('/admin/article')
    } finally {
      submitting.value = false
    }
  })
}

onMounted(fetchDetail)
</script>

<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; font-weight: 600; }
.article-preview { width: 100%; max-width: 900px; margin: 0 auto; min-height: 560px; padding: 20px; border: 1px solid #dcdfe6; border-radius: 8px; background: #fff; overflow-y: auto; overflow-x: hidden; text-align: left; word-wrap: break-word; word-break: break-all; }
.article-content :deep(img) { max-width: 100%; border-radius: 14px; box-shadow: 0 10px 30px rgba(0, 0, 0, .12); margin: 16px auto; display: block; }
.footer-actions { display: flex; justify-content: flex-end; gap: 12px; }
</style>

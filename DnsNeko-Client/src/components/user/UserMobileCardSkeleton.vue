<script setup lang="ts">
withDefaults(defineProps<{
  count?: number
}>(), {
  count: 5
})
</script>

<template>
  <div class="user-sk-mobile" aria-hidden="true">
    <div v-for="item in count" :key="item" class="user-sk-mobile__card">
      <div class="user-sk-mobile__top">
        <div class="user-sk-mobile__main">
          <div class="user-sk__block user-sk-mobile__title" />
          <div class="user-sk__block user-sk-mobile__subtitle" />
        </div>
        <div class="user-sk__block user-sk-mobile__tag" />
      </div>
      <div class="user-sk-mobile__grid">
        <div class="user-sk__block user-sk-mobile__line" />
        <div class="user-sk__block user-sk-mobile__line user-sk-mobile__line--short" />
      </div>
      <div class="user-sk-mobile__actions">
        <div class="user-sk__block user-sk-mobile__btn" />
        <div class="user-sk__block user-sk-mobile__btn" />
      </div>
    </div>
  </div>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.user-sk-mobile__card {
  border: 1px solid #ebeef5;
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
  box-shadow: 0 8px 24px rgba(17, 24, 39, 0.06);
}

.user-sk-mobile__card + .user-sk-mobile__card {
  margin-top: 14px;
}

.user-sk-mobile__top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
}

.user-sk-mobile__main {
  flex: 1;
  min-width: 0;
}

.user-sk-mobile__title {
  width: 72%;
  height: 18px;
  margin-bottom: 10px;
}

.user-sk-mobile__subtitle {
  width: 48%;
  height: 14px;
}

.user-sk-mobile__tag {
  width: 64px;
  height: 24px;
  border-radius: 999px;
  flex-shrink: 0;
}

.user-sk-mobile__grid {
  display: grid;
  gap: 10px;
}

.user-sk-mobile__line {
  width: 100%;
  height: 14px;
}

.user-sk-mobile__line--short {
  width: 78%;
}

.user-sk-mobile__actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}

.user-sk-mobile__btn {
  flex: 1;
  height: 32px;
  border-radius: 8px;
}
</style>

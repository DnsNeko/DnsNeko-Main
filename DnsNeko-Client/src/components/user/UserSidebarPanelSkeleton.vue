<script setup lang="ts">
withDefaults(defineProps<{
  rows?: number
}>(), {
  rows: 5
})
</script>

<template>
  <div class="sidebar-panel-sk" aria-hidden="true">
    <div class="sidebar-panel-sk__header">
      <div class="sidebar-panel-sk__title-wrap">
        <div class="user-sk__block sidebar-panel-sk__icon" />
        <div class="user-sk__block sidebar-panel-sk__title" />
      </div>
      <div class="user-sk__block sidebar-panel-sk__action" />
    </div>
    <div class="sidebar-panel-sk__body">
      <div v-for="row in rows" :key="row" class="sidebar-panel-sk__row">
        <div class="user-sk__block sidebar-panel-sk__line sidebar-panel-sk__line--main" />
        <div class="user-sk__block sidebar-panel-sk__line sidebar-panel-sk__line--meta" />
      </div>
    </div>
  </div>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.sidebar-panel-sk {
  border-radius: 16px;
  border: 1px solid rgba(148, 163, 184, 0.22);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 250, 252, 0.94));
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.8) inset,
    0 10px 28px rgba(15, 23, 42, 0.05);
  overflow: hidden;
}

.sidebar-panel-sk__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 14px 16px 12px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.16);
}

.sidebar-panel-sk__title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  flex: 1;
}

.sidebar-panel-sk__icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  flex-shrink: 0;
}

.sidebar-panel-sk__title {
  width: 42%;
  height: 16px;
}

.sidebar-panel-sk__action {
  width: 48px;
  height: 14px;
  flex-shrink: 0;
}

.sidebar-panel-sk__body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px 10px 12px;
}

.sidebar-panel-sk__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 10px;
  border-radius: 10px;
}

.sidebar-panel-sk__line {
  height: 13px;
  border-radius: 6px;
}

.sidebar-panel-sk__line--main {
  flex: 1;
  min-width: 0;
}

.sidebar-panel-sk__line--meta {
  width: 48px;
  flex-shrink: 0;
}
</style>

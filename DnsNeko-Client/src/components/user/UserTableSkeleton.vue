<script setup lang="ts">
withDefaults(defineProps<{
  rows?: number
  columns?: number
}>(), {
  rows: 8,
  columns: 7
})
</script>

<template>
  <div class="user-sk-table" aria-hidden="true">
    <div class="user-sk-table__header">
      <div
        v-for="column in columns"
        :key="`header-${column}`"
        class="user-sk__block user-sk-table__cell"
        :class="{ 'user-sk-table__cell--wide': column === 1, 'user-sk-table__cell--action': column === columns }"
      />
    </div>
    <div v-for="row in rows" :key="row" class="user-sk-table__row">
      <div
        v-for="column in columns"
        :key="`${row}-${column}`"
        class="user-sk__block user-sk-table__cell"
        :class="{ 'user-sk-table__cell--wide': column === 1, 'user-sk-table__cell--action': column === columns }"
      />
    </div>
  </div>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.user-sk-table {
  width: 100%;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
}

.user-sk-table__header,
.user-sk-table__row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
}

.user-sk-table__header {
  background: #fafafa;
  border-bottom: 1px solid #ebeef5;
}

.user-sk-table__row + .user-sk-table__row {
  border-top: 1px solid #f2f3f5;
}

.user-sk-table__cell {
  flex: 1;
  height: 16px;
  min-width: 48px;
}

.user-sk-table__cell--wide {
  flex: 1.8;
}

.user-sk-table__cell--action {
  flex: 0.7;
  max-width: 88px;
}
</style>

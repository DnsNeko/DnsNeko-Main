<script setup lang="ts">
withDefaults(defineProps<{
  count?: number
}>(), {
  count: 6
})
</script>

<template>
  <div class="user-sk-message-list" aria-hidden="true">
    <div v-for="item in count" :key="item" class="user-sk-message">
      <div class="user-sk__block user-sk-message__icon" />
      <div class="user-sk-message__content">
        <div class="user-sk-message__header">
          <div class="user-sk__block user-sk-message__title" />
          <div class="user-sk__block user-sk-message__time" />
        </div>
        <div class="user-sk__block user-sk-message__line" />
        <div class="user-sk__block user-sk-message__line user-sk-message__line--short" />
      </div>
    </div>
  </div>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.user-sk-message {
  display: flex;
  align-items: center;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 12px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.56);
}

.user-sk-message:last-child {
  margin-bottom: 0;
}

.user-sk-message__icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-right: 16px;
}

.user-sk-message__content {
  flex: 1;
  min-width: 0;
}

.user-sk-message__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.user-sk-message__title {
  width: 52%;
  height: 16px;
}

.user-sk-message__time {
  width: 72px;
  height: 14px;
  flex-shrink: 0;
}

.user-sk-message__line {
  width: 100%;
  height: 14px;
  margin-bottom: 8px;
}

.user-sk-message__line--short {
  width: 68%;
  margin-bottom: 0;
}
</style>

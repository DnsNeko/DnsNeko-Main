<script setup lang="ts">
import UserPageSidebar from './UserPageSidebar.vue'

defineProps<{
  loading?: boolean
}>()
</script>

<template>
  <div class="user-page-with-sidebar">
    <div class="user-page-main">
      <slot />
    </div>
    <UserPageSidebar :page-loading="loading" />
  </div>
</template>

<style scoped>
.user-page-with-sidebar {
  display: flex;
  align-items: flex-start;
  gap: 24px;
}

.user-page-main {
  flex: 1;
  min-width: 0;
}

@media (max-width: 1550px) {
  .user-page-with-sidebar {
    gap: 0;
  }
}
</style>

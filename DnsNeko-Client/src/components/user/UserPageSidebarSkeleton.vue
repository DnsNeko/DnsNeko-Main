<template>
  <aside class="user-page-sidebar" aria-hidden="true">
    <UserAccountSummarySkeleton class="sidebar-panel" />
    <UserSidebarPanelSkeleton class="sidebar-panel" />
    <UserSidebarPanelSkeleton class="sidebar-panel" />
  </aside>
</template>

<script setup lang="ts">
import UserAccountSummarySkeleton from './UserAccountSummarySkeleton.vue'
import UserSidebarPanelSkeleton from './UserSidebarPanelSkeleton.vue'
</script>

<style scoped>
.user-page-sidebar {
  display: none;
  width: 360px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
  flex-direction: column;
  gap: 14px;
}

.sidebar-panel {
  width: 100%;
}

@media (min-width: 1551px) {
  .user-page-sidebar {
    display: flex;
  }
}
</style>

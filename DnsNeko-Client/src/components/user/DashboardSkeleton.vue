<template>
  <div class="dashboard-sk" aria-hidden="true">
    <div class="user-sk__block dashboard-sk__welcome" />

    <div class="dashboard-sk__stats">
      <div v-for="item in 4" :key="item" class="user-sk__block dashboard-sk__stat" />
    </div>

    <div class="dashboard-sk__actions">
      <div v-for="item in 6" :key="item" class="user-sk__block dashboard-sk__action" />
    </div>

    <div class="user-sk__block dashboard-sk__account" />

    <div class="dashboard-sk__panels">
      <div class="user-sk__block dashboard-sk__panel" />
      <div class="user-sk__block dashboard-sk__panel" />
    </div>
  </div>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.dashboard-sk {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.dashboard-sk__welcome {
  height: 176px;
  border-radius: 12px;
}

.dashboard-sk__stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.dashboard-sk__stat {
  height: 96px;
  border-radius: 12px;
}

.dashboard-sk__actions {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 20px;
}

.dashboard-sk__action {
  height: 92px;
  border-radius: 12px;
}

.dashboard-sk__account {
  height: 120px;
  border-radius: 12px;
}

.dashboard-sk__panels {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.dashboard-sk__panel {
  min-height: 260px;
  border-radius: 12px;
}

@media (max-width: 992px) {
  .dashboard-sk__stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-sk__actions {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .dashboard-sk__welcome {
    height: 220px;
  }

  .dashboard-sk__actions {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .dashboard-sk__panels {
    grid-template-columns: 1fr;
  }

  .dashboard-sk__account {
    display: none;
  }
}
</style>

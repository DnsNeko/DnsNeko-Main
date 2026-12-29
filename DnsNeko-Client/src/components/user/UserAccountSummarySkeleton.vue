<template>
  <el-card shadow="hover" class="account-panel account-panel-sk" aria-hidden="true">
    <div class="account-panel-sk__header user-sk__block" />
    <div class="account-panel-sk__body">
      <div class="user-sk__block account-panel-sk__quota" />
      <div class="user-sk__block account-panel-sk__stars" />
    </div>
  </el-card>
</template>

<style src="./user-skeleton.css"></style>

<style scoped>
.account-panel-sk {
  border-radius: 20px;
  border: 1px solid rgba(226, 232, 240, 0.86);
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 16px 38px rgba(15, 23, 42, 0.06);
  overflow: hidden;
}

.account-panel-sk :deep(.el-card__body) {
  padding: 14px 16px 16px;
}

.account-panel-sk__header {
  height: 22px;
  width: 42%;
  margin: 14px 16px;
  border-radius: 8px;
}

.account-panel-sk__body {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 0 16px 16px;
}

.account-panel-sk__quota {
  height: 118px;
  border-radius: 18px;
}

.account-panel-sk__stars {
  height: 56px;
  border-radius: 16px;
}
</style>

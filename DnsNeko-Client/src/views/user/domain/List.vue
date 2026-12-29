<template>
  <el-card shadow="never" class="domain-list-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <span>
             <el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><MostlyCloudy /></el-icon>
            <!-- <svg style="margin:3px;top:6px;position:relative;" width="20px" height="20px" viewBox="0 0 48 48" xmlns="http://www.w3.org/2000/svg" fill="#3598ff"><g id="SVGRepo_bgCarrier" stroke-width="0"></g><g id="SVGRepo_tracerCarrier" stroke-linecap="round" stroke-linejoin="round"></g><g id="SVGRepo_iconCarrier"> <title>domain</title> <g id="Layer_2" data-name="Layer 2"> <g id="invisible_box" data-name="invisible box"> <rect width="48" height="48" fill="none"></rect> </g> <g id="icons_Q2" data-name="icons Q2"> <path d="M24,2A22,22,0,1,0,46,24,21.9,21.9,0,0,0,24,2ZM40.1,16H35.2a27.8,27.8,0,0,0-3-8A18.5,18.5,0,0,1,40.1,16ZM42,24a17.5,17.5,0,0,1-.5,4H35.8c.1-1.3.2-2.6.2-4s-.1-2.7-.2-4h5.7A17.5,17.5,0,0,1,42,24ZM6,24a17.5,17.5,0,0,1,.5-4h5.7c-.1,1.3-.2,2.6-.2,4s.1,2.7.2,4H6.5A17.5,17.5,0,0,1,6,24Zm10,0c0-1.4.1-2.7.2-4H22v8H16.2C16.1,26.7,16,25.4,16,24ZM26,6.7a11.7,11.7,0,0,1,3,3.7A21.7,21.7,0,0,1,31.1,16H26Zm-4,0V16H16.9A21.7,21.7,0,0,1,19,10.4,11.7,11.7,0,0,1,22,6.7ZM22,32v9.3a11.7,11.7,0,0,1-3-3.7A21.7,21.7,0,0,1,16.9,32Zm4,9.3V32h5.1A21.7,21.7,0,0,1,29,37.6,11.7,11.7,0,0,1,26,41.3ZM26,28V20h5.8c.1,1.3.2,2.6.2,4s-.1,2.7-.2,4ZM15.8,8a27.8,27.8,0,0,0-3,8H7.9A18.5,18.5,0,0,1,15.8,8ZM7.9,32h4.9a27.8,27.8,0,0,0,3,8A18.5,18.5,0,0,1,7.9,32Zm24.3,8a27.8,27.8,0,0,0,3-8h4.9A18.5,18.5,0,0,1,32.2,40Z"></path> </g> </g> </g></svg> -->
            {{ t('domain.listTitle') }}
          </span>
        </div>
        <div class="header-right">
          <el-button type="primary" plain @click="openAddDomainDialog">
            <el-icon class="mr-1"><Plus /></el-icon>{{ t('domain.external.addDomainButton') }}
          </el-button>
          <el-button type="warning" plain @click="router.push('/user/domain/transfer')">
            {{ t('domain.transfer.title') }}
          </el-button>
        </div>
      </div>
    </template>

    <!-- Search & Filter -->
    <div class="filter-container">
      <el-form :inline="true" :model="queryParams" class="demo-form-inline">
        <el-form-item class="scope-segment-item">
          <el-segmented v-model="queryParams.scope" :options="scopeSegmentOptions" @change="handleSearch" />
        </el-form-item>
        <el-form-item :label="t('domain.columns.domain')">
          <el-input v-model="queryParams.keyword" :placeholder="t('domain.searchPlaceholder')" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item :label="t('domain.status')">
          <el-select v-model="queryParams.status" :placeholder="t('domain.allStatus')" clearable style="width: 150px">
            <el-option :label="t('domain.statusText.auditing')" :value="0" />
            <el-option :label="t('domain.statusText.registered')" :value="1" />
            <el-option :label="t('domain.statusText.forbidden')" :value="2" />
            <el-option :label="t('domain.statusText.frozen')" :value="3" />
            <el-option :label="t('domain.statusText.banned')" :value="4" />
            <el-option :label="t('domain.statusText.expired')" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch"><el-icon style="margin-right: 3px;"><Promotion /></el-icon> {{ t('domain.search') }}</el-button>
          <el-button @click="resetQuery"><el-icon style="margin-right: 3px;"><RefreshRight /></el-icon> {{ t('domain.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Table -->
    <UserTableSkeleton v-if="loading" class="desktop-domain-table" :rows="8" :columns="8" />
    <el-table v-else :data="domainList" style="width: 100%" class="desktop-domain-table">
      <template #empty>
        <el-empty :description="t('dashboard.noDomains')" class="desktop-list-empty" />
      </template>
      <el-table-column prop="domain" :label="t('domain.columns.domain')" width="300" show-overflow-tooltip>
        <template #default="scope">
          <div class="domain-cell">
            <DomainListTypeIcon :domain-type="scope.row.domainType" :register-tier="scope.row.registerTier" />
            <el-tooltip :content="scope.row.domain" placement="top" :show-after="150">
              <el-link
                type="primary"
                underline="never"
                @click="handleManage(scope.row)"
                :class="['domain-cell-link', { 'domain-name-advanced': isAdvancedDomain(scope.row.registerTier) }]"
              >{{ scope.row.domain }}</el-link>
            </el-tooltip>
            <el-tag type="info" effect="plain" round size="small" class="domain-cell-tag">
              {{ (scope.row.recordCount || 0) > 99 ? '99+' : (scope.row.recordCount || 0) }}
            </el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="rootDomain" :label="t('domain.columns.rootDomain')" width="100">
        <template #default="scope">
          {{ getRootDomainLabel(scope.row) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="t('domain.columns.status')" width="130">
        <template #default="scope">
          <el-tooltip v-if="isExternalNsAbnormal(scope.row)" :content="t('domain.external.list.nsAbnormalTip')" placement="top">
            <el-tag :type="getStatusType(scope.row)">{{ getStatusText(scope.row) }}</el-tag>
          </el-tooltip>
          <el-tag v-else :type="getStatusType(scope.row)">{{ getStatusText(scope.row) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" :label="t('domain.columns.createTime')" width="205">
        <template #default="scope">
          {{ formatDomainCreateTime(scope.row) }}
        </template>
      </el-table-column>
      <el-table-column prop="expireTime" :label="t('domain.columns.expireTime')" width="205">
        <template #default="scope">
          {{ formatDomainExpireTime(scope.row) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('domain.columns.remainingDays')" width="115" align="center">
        <template #default="scope">
          <el-tooltip :content="getRemainingTip(scope.row)" placement="top">
            <el-tag :type="getRemainingType(scope.row)" effect="plain">
              {{ getRemainingDays(scope.row.expireTime, scope.row) }}
            </el-tag>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="userRemark" :label="t('domain.columns.remark')" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('domain.columns.action')" width="220" fixed="right">
        <template #default="scope">
          <el-button 
            link 
            type="primary" 
            size="small" 
            @click="handleManage(scope.row)"
            :disabled="scope.row.status === 0 || scope.row.expired"
          >
            {{ scope.row.domainType === 'external' ? t('domain.external.actions.dnsManage') : t('domain.actions.manage') }}
          </el-button>
          <el-button 
            link 
            type="primary" 
            size="small"
            @click="handleDetail(scope.row)"
          >
            {{ scope.row.domainType === 'external' ? t('domain.external.actions.domainManage') : t('domain.actions.detail') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="loading" class="mobile-domain-list">
      <UserMobileCardSkeleton :count="5" />
    </div>

    <div v-else-if="domainList.length === 0" class="mobile-domain-list">
      <el-empty :description="t('dashboard.noDomains')" class="mobile-list-empty" />
    </div>

    <div v-else class="mobile-domain-list">
      <div v-for="item in domainList" :key="item.id" class="mobile-domain-item">
        <div class="mobile-domain-top">
          <div class="mobile-domain-main">
            <div class="mobile-domain-title-row">
              <DomainListTypeIcon :domain-type="item.domainType" :register-tier="item.registerTier" />
              <el-link
                type="primary"
                underline="never"
                :class="['mobile-domain-link', { 'domain-name-advanced': isAdvancedDomain(item.registerTier) }]"
                @click="handleManage(item)"
              >
                {{ item.domain }}
              </el-link>
              <el-tag type="info" effect="plain" round size="small" class="domain-cell-tag">
                {{ (item.recordCount || 0) > 99 ? '99+' : (item.recordCount || 0) }}
              </el-tag>
            </div>
            <div class="mobile-domain-subtitle-row">
              <span class="mobile-domain-subtitle">{{ t('domain.columns.rootDomain') }}:{{ getRootDomainLabel(item) }}</span>
            </div>
          </div>
          <div class="mobile-domain-side">
            <el-tooltip v-if="isExternalNsAbnormal(item)" :content="t('domain.external.list.nsAbnormalTip')" placement="top">
              <el-tag :type="getStatusType(item)">{{ getStatusText(item) }}</el-tag>
            </el-tooltip>
            <el-tag v-else :type="getStatusType(item)">{{ getStatusText(item) }}</el-tag>
            <el-tooltip :content="getRemainingTip(item)" placement="top">
              <el-tag :type="getRemainingType(item)" effect="plain" class="mobile-inline-remaining-tag">
                {{ t('domain.columns.remainingDays') }}
                {{ getRemainingDays(item.expireTime, item) }}
              </el-tag>
            </el-tooltip>
          </div>
        </div>

        <div class="mobile-domain-grid">
          <div class="mobile-info-block mobile-info-block-full">
            <span class="mobile-info-label">{{ t('domain.columns.createTime') }}：<span class="mobile-info-value">{{ formatDomainCreateTime(item) }}</span></span>
            
            <span class="mobile-info-label mobile-secondary-time-label">{{ t('domain.columns.expireTime') }}：<span class="mobile-info-value">{{ formatDomainExpireTime(item) }}</span></span>
            
          </div>
          <el-alert type="warning" center :closable="false">{{ t('domain.columns.remark') }}：{{ item.userRemark || t('domain.detail.none') }}</el-alert>
        </div>

        <div class="mobile-domain-actions">
          <el-button
            type="primary"
            plain
            size="small"
            @click="handleManage(item)"
            :disabled="item.status === 0 || item.expired"
          >
            {{ item.domainType === 'external' ? t('domain.external.actions.dnsManage') : t('domain.actions.manage') }}
          </el-button>
          <el-button size="small" @click="handleDetail(item)">
            {{ item.domainType === 'external' ? t('domain.external.actions.domainManage') : t('domain.actions.detail') }}
          </el-button>
        </div>
      </div>

      <div v-if="isMobile && domainList.length > 0" class="load-more-container">
        <el-button :loading="loadingMore" :disabled="!hasMore || loadingMore" @click="handleLoadMore">
          {{ hasMore ? t('common.loadMore') : t('common.noMoreData') }}
        </el-button>
      </div>
    </div>

    <!-- Pagination -->
    <div v-if="!isMobile" class="pagination-container">
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        :total="total"
        :pager-count="5"
        @change="handlePaginationChange"
      />
    </div>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" :title="t('domain.detail.title')" width="500px">
      <el-descriptions :column="1" border>
        <el-descriptions-item :label="t('domain.columns.domain')"><div class="detail-break-text">{{ currentDomain?.domain }}</div></el-descriptions-item>
        <el-descriptions-item :label="t('domain.columns.rootDomain')">
          <div class="detail-root-domain">
            <div class="detail-break-text">{{ currentDomain?.rootDomain }}</div>
            <el-tag
              v-if="isAdvancedDomain(currentDomain?.registerTier)"
              style="color: #FE576D;border-color: #FE576D;"
              effect="plain"
              size="small"
              round
              class="detail-advanced-tag"
            >
              {{ t('domain.apply.modeAdvancedBadge') }}
            </el-tag>
          </div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('domain.columns.status')">
          <el-tag :type="getStatusType(currentDomain || {})">{{ getStatusText(currentDomain || {}) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('domain.columns.createTime')">{{ currentDomain?.createTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('domain.detail.expireTime')">{{ currentDomain?.expireTime || t('domain.detail.permanent') }}</el-descriptions-item>
        <el-descriptions-item :label="t('domain.detail.remainingDays')" v-if="currentDomain?.expireTime">
           <el-tag :type="getRemainingType(currentDomain!)" effect="plain">
            <el-icon size="10"><QuartzWatch /></el-icon>
              {{ getRemainingDays(currentDomain?.expireTime) }}
           </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('domain.actions.renew')" v-if="currentDomain?.expireTime">
           <span class="renew-text">
             <el-icon class="v-middle"><Timer /></el-icon>
             <span v-if="canRenew(currentDomain!)">
               {{ t('domain.detail.renewableDuration', { years: currentDomain?.registerDuration || 1 }) }}
             </span>
             <span v-else-if="isExpiredFrozenOrBanned(currentDomain!)">
               {{ currentDomain?.expiredNotice }}
             </span>
             <span v-else>
               {{ t('domain.detail.renewableIn', { days: getRenewableInDays(currentDomain!) }) }}
             </span>
           </span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('domain.columns.remark')">
          <div style="display: flex; align-items: center; gap: 8px;">
            <el-input 
              v-model="editableRemark" 
              :placeholder="t('domain.detail.none')"
              maxlength="30"
              show-word-limit
              style="flex: 1;"
            />
            <el-button 
              type="primary" 
              size="small" 
              @click="handleSaveRemark"
              :loading="savingRemark"
            >
              {{ t('domain.manage.saveButton') }}
            </el-button>
          </div>
        </el-descriptions-item>
        <el-descriptions-item :label="t('domain.detail.notice')" v-if="currentDomain?.expiredNotice || currentDomain?.notice || currentDomain?.rootNotice">
          <div class="detail-notice-list">
            <div v-if="currentDomain?.expiredNotice" class="text-danger">{{ currentDomain?.expiredNotice }}</div>
            <div v-if="currentDomain?.notice" class="text-danger">{{ currentDomain?.notice }}</div>
            <div v-if="currentDomain?.rootNotice" class="text-danger">{{ currentDomain?.rootNotice }}</div>
          </div>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <span class="dialog-footer">
          <el-tooltip
            v-if="currentDomain?.expireTime"
            :content="getRenewTooltip(currentDomain!)"
            :disabled="canRenew(currentDomain!)"
            placement="top"
          >
            <span style="display: inline-block; margin-right: 12px;">
              <el-button 
                type="warning" 
                @click="handleRenew" 
                :loading="renewing"
                :disabled="!canRenew(currentDomain!)"
              >
              <el-icon style="margin-right: 3px;"><Coin /></el-icon>
                {{ t('domain.actions.renew') }}
              </el-button>
            </span>
          </el-tooltip>
          <el-button @click="detailVisible = false">{{ t('domain.detail.close') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 添加域名 -->
    <el-dialog
      v-model="addDomainDialogVisible"
      :title="t('domain.external.add.dialogTitle')"
      width="520px"
      append-to-body
      @closed="resetAddDomainDialog"
    >
      <div v-show="addDomainStep === 'choose'" class="add-domain-choices">
        <div class="add-domain-option" @click="goApplyInternal">
          <div class="add-domain-option-icon internal">
            <el-icon :size="22"><Postcard /></el-icon>
          </div>
          <div class="add-domain-option-body">
            <h4>{{ t('domain.external.add.registerFree') }}</h4>
            <p>{{ t('domain.external.add.registerFreeDesc') }}</p>
          </div>
          <el-icon class="add-domain-option-arrow"><ArrowRight /></el-icon>
        </div>
        <div
          class="add-domain-option"
          :class="{ disabled: !externalDomainEnabled }"
          @click="externalDomainEnabled && goAddExternal()"
        >
          <div class="add-domain-option-icon external">
            <el-icon :size="22"><MostlyCloudy /></el-icon>
          </div>
          <div class="add-domain-option-body">
            <h4>{{ t('domain.external.add.addExternal') }}</h4>
            <p>{{ externalDomainEnabled ? t('domain.external.add.addExternalDesc') : t('domain.external.add.featureDisabled') }}</p>
          </div>
          <el-icon class="add-domain-option-arrow"><ArrowRight /></el-icon>
        </div>
      </div>
      <div v-show="addDomainStep === 'external'">
        <el-alert type="primary" :closable="false" show-icon class="mb-10">
          {{ t('domain.external.add.alert') }}
        </el-alert>
        <el-form label-position="top">
          <el-form-item :label="t('domain.external.add.domainLabel')">
            <el-input v-model="externalDomainInput" :placeholder="t('domain.external.add.domainPlaceholder')" @keyup.enter="submitExternalDomain" />
          </el-form-item>
        </el-form>
      </div>
      <div v-show="addDomainStep === 'external-recover'">
        <el-alert type="warning" :closable="false" show-icon class="mb-10">
          {{ t('domain.external.recover.alert') }}
        </el-alert>
        <el-form v-if="externalPreview" label-position="top">
          <el-form-item :label="t('domain.external.add.domainLabel')">
            <el-input :model-value="externalPreview.domain" readonly />
          </el-form-item>
          <el-form-item :label="t('domain.external.recover.verifyTxtLabel')">
            <div class="recovery-txt-block">
              <div><span class="recovery-label">{{ t('domain.external.recover.verifyHost') }}</span>{{ externalPreview.verifyHost }}</div>
              <div class="recovery-value-row">
                <span class="recovery-label">{{ t('domain.external.recover.verifyValue') }}</span>
                <span class="recovery-value">{{ externalPreview.verifyValue }} <el-button link type="primary" @click="copyExpectedNs(externalPreview.verifyValue)">{{ t('domain.external.copy.action') }}</el-button></span>
                
              </div>
            </div>
            <div class="form-tip">{{ t('domain.external.recover.verifyTip') }}</div>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button v-show="addDomainStep !== 'choose'" @click="goBackAddDomainStep">{{ t('domain.external.add.back') }}</el-button>
        <el-button @click="addDomainDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button v-show="addDomainStep === 'external'" type="primary" :loading="addingExternal" @click="submitExternalDomain">{{ t('domain.external.add.submit') }}</el-button>
        <el-button
          v-show="addDomainStep === 'external-recover'"
          type="primary"
          :loading="recoveringExternal"
          :disabled="recoveringExternal || recoverVerifyCountdown > 0"
          @click="handleExternalRecover"
        >
          {{ recoverVerifyCountdown > 0 ? t('domain.external.recover.verifyAndRecoverCountdown', { seconds: recoverVerifyCountdown }) : t('domain.external.recover.verifyAndRecover') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 外部域名详情 -->
    <el-dialog v-model="externalDetailVisible" :title="t('domain.external.manage.dialogTitle')" width="500px" @closed="handleExternalDetailClosed">
      <el-tabs v-if="externalDetail" v-model="externalDetailTab">
        <el-tab-pane :label="t('domain.external.manage.tabStatus')" name="status">
          <el-descriptions :column="1" border>
            <el-descriptions-item :label="t('domain.external.manage.domain')">{{ externalDetail.domain }}</el-descriptions-item>
            <el-descriptions-item :label="t('domain.external.manage.nsStatus')">
              <div class="ns-status-row">
                <el-tag :type="externalDetail.nsStatus === 1 ? 'success' : 'danger'">
                  {{ externalDetail.nsStatus === 1 ? t('domain.external.nsStatus.normal') : t('domain.external.nsStatus.abnormal') }}
                </el-tag>
                <el-button
                  size="small"
                  type="primary"
                  plain
                  :loading="refreshingExternalNs"
                  :disabled="refreshingExternalNs || nsRefreshCountdown > 0"
                  @click="handleRefreshExternalNs"
                >
                  {{ nsRefreshCountdown > 0 ? t('domain.external.manage.refreshCountdown', { seconds: nsRefreshCountdown }) : t('domain.external.manage.refresh') }}
                </el-button>
              </div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.external.manage.expectedNs')">
              <div class="expected-ns-list">
                <div v-for="ns in externalDetail.expectedNs" :key="ns" class="expected-ns-item">
                  <span class="expected-ns-value">{{ ns }}</span>
                  <el-button link type="primary" @click="copyExpectedNs(ns)">{{ t('domain.external.copy.action') }}</el-button>
                </div>
              </div>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.external.manage.createTime')">{{ externalDetail.createTime }}</el-descriptions-item>
            <el-descriptions-item :label="t('domain.external.manage.domainStatus')">
              <el-tag :type="getExternalDomainStatusType(externalDetail.status)">
                {{ getExternalDomainStatusText(externalDetail.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.external.manage.remark')">
              <div class="remark-edit-row">
                <el-input
                  v-model="externalEditableRemark"
                  :placeholder="t('domain.detail.none')"
                  maxlength="30"
                  show-word-limit
                />
                <el-button type="primary" size="small" :loading="savingExternalRemark" @click="handleSaveExternalRemark">
                  {{ t('domain.manage.saveButton') }}
                </el-button>
              </div>
            </el-descriptions-item>
            <el-descriptions-item v-if="externalDetail.notice" :label="t('domain.external.manage.notice')">{{ externalDetail.notice }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane :label="t('domain.external.manage.tabDnssec')" name="dnssec">
          <div class="external-dnssec-panel">
            <el-alert style="margin-bottom: 10px;" v-if="externalDetail.nsStatus !== 1" :title="t('domain.external.dnssec.nsRequired')" type="warning" effect="dark" center :closable="false" />
            <el-alert style="margin-bottom: 10px;" v-else :title="t('domain.external.dnssec.tip')" type="primary" effect="dark" center :closable="false" />
            <div class="external-dnssec-switch-row">
              <span>{{ t('domain.external.dnssec.enableLabel') }}</span>
              <el-switch
                :model-value="externalDnssecInfo?.enabled ?? false"
                :loading="togglingExternalDnssec"
                :disabled="togglingExternalDnssec || externalDetail.nsStatus !== 1"
                @change="handleToggleExternalDnssec"
              />
            </div>
            <template v-if="externalDnssecInfo?.enabled && externalDnssecInfo.dsRecords.length">
              <div class="external-dnssec-ds-title">{{ t('domain.external.dnssec.dsRecords') }}</div>
              <div class="expected-ns-list">
                <div v-for="ds in externalDnssecInfo.dsRecords" :key="ds" class="expected-ns-item">
                  <span class="expected-ns-value ds-record-value">{{ ds }}</span>
                  <el-button link type="primary" @click="copyDsRecord(ds)">{{ t('domain.external.copy.action') }}</el-button>
                </div>
              </div>
              <p class="form-tip">{{ t('domain.external.dnssec.dsFormat') }}</p>
              <p class="form-tip">{{ t('domain.external.dnssec.dsPublishTip') }}</p>
            </template>
            <el-empty v-else-if="externalDnssecInfo?.enabled" :description="t('domain.external.dnssec.noDsRecords')" />
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button type="danger" plain @click="handleDeleteExternal">{{ t('domain.external.manage.delete') }}</el-button>
        <el-button type="primary" @click="externalDetail && handleManage({ id: externalDetail.id, domainType: 'external' } as Domain)">{{ t('domain.external.manage.dnsManage') }}</el-button>
      </template>
    </el-dialog>
  </el-card>

</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { Plus, Timer, ArrowRight, Postcard, MostlyCloudy } from '@element-plus/icons-vue'
import DomainListTypeIcon from '@/components/DomainListTypeIcon.vue'
import UserTableSkeleton from '@/components/user/UserTableSkeleton.vue'
import UserMobileCardSkeleton from '@/components/user/UserMobileCardSkeleton.vue'
import { isAdvancedDomain } from '@/utils/domain-tier'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getDomainList, renewDomain, updateDomainRemark, type Domain, type DomainListParams } from '@/api/domain'
import { getPublicConfig } from '@/api/common'
import {
  addExternalDomain,
  verifyExternalDomainRecovery,
  getExternalDomainRecoveryPreview,
  getExternalDomainDetail,
  refreshExternalDomainNs,
  deleteExternalDomain,
  updateExternalDomainRemark,
  getExternalDomainDnssec,
  toggleExternalDomainDnssec,
  type ExternalDomainDetail,
  type ExternalDomainDnssecInfo,
  type ExternalDomainPreview
} from '@/api/external-domain'

const router = useRouter()
const { t } = useI18n()
// Page-first render should show skeleton to avoid empty-list flash.
const loading = ref(true)
const domainList = ref<Domain[]>([])
const total = ref(0)
const loadingMore = ref(false)
const isMobile = ref(false)

// Detail
const detailVisible = ref(false)
const currentDomain = ref<Domain | null>(null)
const renewing = ref(false)
const editableRemark = ref('')
const savingRemark = ref(false)

const queryParams = reactive<DomainListParams>({
  page: 1,
  size: 10,
  keyword: '',
  status: undefined,
  scope: 'all'
})

const externalDomainEnabled = ref(false)
const externalDomainTimeDisplay = ref('外部')
const addDomainDialogVisible = ref(false)
const addDomainStep = ref<'choose' | 'external' | 'external-recover'>('choose')
const externalDomainInput = ref('')
const externalPreview = ref<ExternalDomainPreview | null>(null)
const externalDetailVisible = ref(false)
const externalDetailTab = ref('status')
const externalDetail = ref<ExternalDomainDetail | null>(null)
const externalDnssecInfo = ref<ExternalDomainDnssecInfo | null>(null)
const togglingExternalDnssec = ref(false)
const externalEditableRemark = ref('')
const savingExternalRemark = ref(false)
const refreshingExternalNs = ref(false)
const nsRefreshCountdown = ref(0)
let nsRefreshTimer: number | null = null
const recoverVerifyCountdown = ref(0)
let recoverVerifyTimer: number | null = null
const addingExternal = ref(false)
const recoveringExternal = ref(false)

const hasMore = computed(() => domainList.value.length < total.value)

const scopeSegmentOptions = computed(() => [
  { label: t('domain.external.scope.all'), value: 'all' },
  { label: t('domain.external.scope.internal'), value: 'internal' },
  { label: t('domain.external.scope.external'), value: 'external' }
])

const updateIsMobile = () => {
  if (typeof window === 'undefined') return
  isMobile.value = window.innerWidth <= 600
}

const getRootDomainLabel = (row: Domain) =>
  row.domainType === 'external' ? t('domain.external.rootDomainLabel') : (row.rootDomain || '')

const getRemainingDays = (expireTime?: string, row?: Domain) => {
  if (row?.domainType === 'external') return t('domain.external.remainingLabel')
  if (!expireTime) return t('domain.detail.permanent')
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  const days = Math.ceil(diff / (1000 * 60 * 60 * 24))
  return days <= 0 ? t('domain.statusText.expired') : days + ' days'
}

const getRemainingDaysValue = (expireTime?: string) => {
  if (!expireTime) return null
  const now = new Date().getTime()
  const expire = new Date(expireTime).getTime()
  const diff = expire - now
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

const getExternalTimeDisplayText = () => externalDomainTimeDisplay.value || '—'

const formatDomainCreateTime = (row: Domain) => {
  if (row.domainType === 'external') return getExternalTimeDisplayText()
  return row.createTime || ''
}

const formatDomainExpireTime = (row: Domain) => {
  if (row.domainType === 'external') return getExternalTimeDisplayText()
  return row.expireTime || t('domain.detail.permanent')
}

const getRemainingType = (row: Domain) => {
  if (row.domainType === 'external') return 'primary'
  if (!row.expireTime) return 'info'
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return 'info'
  
  if (days > 50) return 'success'
  if (days > 15) return 'warning'
  return 'danger'
}

const getRemainingTip = (row: Domain) => {
  if (row.domainType === 'external') return t('domain.external.remainingTip')
  if (!row.expireTime) return ''
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return ''
  
  const renewDays = row.renewDays || 30
  
  if (days > 50) return t('domain.tooltips.timeLong')
  if (days <= 0) return row.expiredNotice || t('domain.statusText.expired')
  if (days <= 15) return t('domain.tooltips.urgentRenew')
  
  // 15 < days <= 50
  if (days <= renewDays) {
    return t('domain.tooltips.renewNow')
  } else {
    return t('domain.tooltips.renewSoon', { days: days - renewDays })
  }
}

const canRenew = (row: Domain) => {
  if (!row.expireTime) return false
  if (isExpiredFrozenOrBanned(row)) return false
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return false
  const renewDays = row.renewDays || 30
  return days <= renewDays
}

const isExpired = (row: Domain) => !!row.expired

const isExpiredFrozenOrBanned = (row: Domain) => isExpired(row) && (row.status === 3 || row.status === 4)

const getRenewableInDays = (row: Domain) => {
  const days = getRemainingDaysValue(row.expireTime)
  if (typeof days !== 'number') return 0
  return Math.max(0, days - (row.renewDays || 30))
}

const getRenewTooltip = (row: Domain) => {
  if (isExpiredFrozenOrBanned(row)) {
    return row.expiredNotice || t('domain.tooltips.notRenewableYet')
  }
  return t('domain.tooltips.notRenewableYet')
}

const handleRenew = () => {
  if (!currentDomain.value) return
  const row = currentDomain.value
  const years = row.registerDuration || 1
  
  // Calculate new expire time roughly for display
  const currentExpire = new Date(row.expireTime!).getTime()
  const now = new Date().getTime()
  // If expired, start from now
  const newExpire = new Date((currentExpire < now ? now : currentExpire) + years * 365 * 24 * 60 * 60 * 1000)
  const newExpireStr = newExpire.toLocaleString() // Simplified formatting

  ElMessageBox.confirm(
    t('domain.renew.confirmContent', { 
      domain: row.domain, 
      years: years,
      time: newExpireStr
    }),
    t('domain.renew.confirmTitle'),
    {
      confirmButtonText: t('domain.manage.dialog.confirm'),
      cancelButtonText: t('domain.manage.dialog.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    renewing.value = true
    try {
      await renewDomain(row.id, { years })
      ElMessage.success(`${t('domain.renew.success')}，正在恢复 DNS 解析`)
      detailVisible.value = false
      fetchList()
    } catch (error: any) {
      console.error(error)
    } finally {
      renewing.value = false
    }
  })
}

const isExternalNsAbnormal = (row: Domain) =>
  row.domainType === 'external' && row.status === 1 && row.nsStatus === 0

const getExternalDomainStatusText = (status: number) => {
  if (status === 3) return t('domain.statusText.frozen')
  if (status === 4) return t('domain.statusText.banned')
  if (status === 2) return t('domain.statusText.forbidden')
  if (status === 1) return t('domain.external.statusText.normal')
  return t('domain.statusText.unknown')
}

const getExternalDomainStatusType = (status: number) => {
  if (status === 3 || status === 4) return 'danger'
  if (status === 2) return 'warning'
  if (status === 1) return 'success'
  return 'info'
}

const getStatusType = (row: any) => {
  if (row.domainType === 'external') {
    if (row.status === 1 && row.nsStatus === 0) return 'danger'
    if (row.status === 3 || row.status === 4) return 'danger'
    if (row.status === 2) return 'warning'
    if (row.status === 1) return 'success'
    return 'info'
  }
  // Priority: 审核中 > 子域名冻结/封禁 > 根域名停用 > 子域名禁止操作 > 根域名禁止操作
  if (row.status === 0) return 'warning' // 审核中 (Highest Priority)
  if (row.expired && row.status === 1) return 'danger'
  if (row.status === 3 || row.status === 4) return 'danger' // 子域名冻结/封禁
  if (row.rootStatus === 1) return 'danger' // 根域名停用
  if (row.status === 2) return 'warning' // 子域名禁止操作
  if (row.allowOperation === 0) return 'warning' // 根域名禁止操作
  
  switch (row.status) {
    case 1: return 'success'
    default: return 'info'
  }
}

const getStatusText = (row: any) => {
  if (row.domainType === 'external') {
    if (row.status === 1 && row.nsStatus === 0) return t('domain.external.statusText.nsAbnormal')
    if (row.status === 3) return t('domain.statusText.frozen')
    if (row.status === 4) return t('domain.statusText.banned')
    if (row.status === 2) return t('domain.statusText.forbidden')
    if (row.status === 1) return t('domain.external.statusText.normal')
    return t('domain.statusText.unknown')
  }
  // Priority: 审核中 > 子域名冻结/封禁 > 根域名停用 > 子域名禁止操作 > 根域名禁止操作
  if (row.status === 0) return t('domain.statusText.auditing') // 审核中 (Highest Priority)
  if (row.expired && row.status === 1) return t('domain.statusText.expired')
  if (row.status === 3) return t('domain.statusText.frozen') // 子域名冻结
  if (row.status === 4) return t('domain.statusText.banned') // 子域名封禁
  if (row.rootStatus === 1) return t('domain.statusText.stopped') // 根域名停用
  if (row.status === 2) return t('domain.statusText.forbidden') // 子域名禁止操作
  if (row.allowOperation === 0) return t('domain.statusText.forbidden') // 根域名禁止操作
  
  switch (row.status) {
    case 1: return t('domain.statusText.registered')
    default: return t('domain.statusText.unknown')
  }
}


const fetchList = async (append = false) => {
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const res = await getDomainList(queryParams)
    const nextList = Array.isArray(res.list) ? res.list : []
    domainList.value = append ? [...domainList.value, ...nextList] : nextList
    total.value = Number(res.total)
  } catch (error) {
    console.error('Failed to fetch domain list', error)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const resetQuery = () => {
  queryParams.keyword = ''
  queryParams.status = undefined
  handleSearch()
}

const handlePaginationChange = () => {
  fetchList()
}

const handleLoadMore = () => {
  if (!hasMore.value || loadingMore.value) return
  queryParams.page += 1
  fetchList(true)
}

const handleManage = (row: Domain) => {
  const typeQuery = row.domainType === 'external' ? '?type=external' : ''
  router.push(`/user/domain/manage/${row.id}${typeQuery}`)
}

const clearRecoverVerifyTimer = () => {
  if (recoverVerifyTimer !== null) {
    clearInterval(recoverVerifyTimer)
    recoverVerifyTimer = null
  }
}

const startRecoverVerifyCountdown = (seconds: number) => {
  clearRecoverVerifyTimer()
  recoverVerifyCountdown.value = Math.max(0, seconds)
  if (recoverVerifyCountdown.value <= 0) return
  recoverVerifyTimer = window.setInterval(() => {
    if (recoverVerifyCountdown.value <= 1) {
      recoverVerifyCountdown.value = 0
      clearRecoverVerifyTimer()
    } else {
      recoverVerifyCountdown.value -= 1
    }
  }, 1000)
}

const resetAddDomainDialog = () => {
  addDomainStep.value = 'choose'
  externalDomainInput.value = ''
  externalPreview.value = null
  addingExternal.value = false
  recoveringExternal.value = false
  clearRecoverVerifyTimer()
  recoverVerifyCountdown.value = 0
}

const openAddDomainDialog = () => {
  resetAddDomainDialog()
  addDomainDialogVisible.value = true
}

const goBackAddDomainStep = () => {
  if (addDomainStep.value === 'external-recover') {
    addDomainStep.value = 'external'
    externalPreview.value = null
    clearRecoverVerifyTimer()
    recoverVerifyCountdown.value = 0
    return
  }
  addDomainStep.value = 'choose'
}

const goApplyInternal = () => {
  addDomainDialogVisible.value = false
  router.push('/user/domain/apply')
}

const goAddExternal = () => {
  addDomainStep.value = 'external'
  externalPreview.value = null
}

const submitExternalDomain = async () => {
  const domain = externalDomainInput.value.trim()
  if (!domain) {
    ElMessage.warning(t('domain.external.add.domainRequired'))
    return
  }
  addingExternal.value = true
  try {
    await addExternalDomain(domain)
    ElMessage.success(t('domain.external.add.addSuccess'))
    addDomainDialogVisible.value = false
    fetchList()
  } catch (error: any) {
    const msg = error?.message || error?.msg || ''
    if (msg.includes('其他账号') || msg.includes('other account')) {
      externalPreview.value = await getExternalDomainRecoveryPreview(domain)
      startRecoverVerifyCountdown(externalPreview.value.verifyCooldownSeconds ?? 0)
      await nextTick()
      addDomainStep.value = 'external-recover'
    }
  } finally {
    addingExternal.value = false
  }
}

const handleExternalRecover = async () => {
  if (recoverVerifyCountdown.value > 0) return
  recoveringExternal.value = true
  const domain = externalDomainInput.value.trim()
  try {
    await verifyExternalDomainRecovery(domain)
    ElMessage.success(t('domain.external.recover.recoverSuccess'))
    addDomainDialogVisible.value = false
    fetchList()
  } catch (error: any) {
    const msg = error?.message || error?.msg || ''
    const match = msg.match(/(\d+)\s*秒/)
    if (match) {
      startRecoverVerifyCountdown(Number(match[1]))
    } else {
      try {
        const preview = await getExternalDomainRecoveryPreview(domain)
        externalPreview.value = preview
        startRecoverVerifyCountdown(preview.verifyCooldownSeconds ?? 0)
      } catch (e) {
        console.error(e)
      }
    }
  } finally {
    recoveringExternal.value = false
  }
}

const clearNsRefreshTimer = () => {
  if (nsRefreshTimer !== null) {
    clearInterval(nsRefreshTimer)
    nsRefreshTimer = null
  }
}

const startNsRefreshCountdown = (seconds: number) => {
  clearNsRefreshTimer()
  nsRefreshCountdown.value = Math.max(0, seconds)
  if (nsRefreshCountdown.value <= 0) return
  nsRefreshTimer = window.setInterval(() => {
    if (nsRefreshCountdown.value <= 1) {
      nsRefreshCountdown.value = 0
      clearNsRefreshTimer()
    } else {
      nsRefreshCountdown.value -= 1
    }
  }, 1000)
}

const copyExpectedNs = async (value: string) => {
  try {
    await navigator.clipboard.writeText(value)
    ElMessage.success(t('domain.external.copy.success'))
  } catch {
    ElMessage.error(t('domain.external.copy.fail'))
  }
}

const handleExternalDetailClosed = () => {
  clearNsRefreshTimer()
  nsRefreshCountdown.value = 0
  externalEditableRemark.value = ''
  externalDetailTab.value = 'status'
  externalDnssecInfo.value = null
}

const loadExternalDnssecInfo = async () => {
  if (!externalDetail.value) return
  externalDnssecInfo.value = await getExternalDomainDnssec(externalDetail.value.id)
}

const handleToggleExternalDnssec = async (enabled: string | number | boolean) => {
  if (!externalDetail.value || togglingExternalDnssec.value) return
  const nextEnabled = Boolean(enabled)
  try {
    if (nextEnabled) {
      await ElMessageBox.confirm(
        t('domain.external.dnssec.enableConfirm'),
        t('domain.external.dnssec.enableTitle'),
        { confirmButtonText: t('domain.external.dnssec.confirmEnable'), cancelButtonText: t('domain.external.dnssec.cancel'), type: 'warning' }
      )
    } else {
      await ElMessageBox.confirm(
        t('domain.external.dnssec.disableConfirm'),
        t('domain.external.dnssec.disableTitle'),
        { confirmButtonText: t('domain.external.dnssec.confirmDisable'), cancelButtonText: t('domain.external.dnssec.cancel'), type: 'warning' }
      )
    }
  } catch {
    return
  }

  togglingExternalDnssec.value = true
  try {
    externalDnssecInfo.value = await toggleExternalDomainDnssec(externalDetail.value.id, nextEnabled)
    externalDetail.value.dnssecEnabled = nextEnabled ? 1 : 0
    ElMessage.success(nextEnabled ? t('domain.external.dnssec.enableSuccess') : t('domain.external.dnssec.disableSuccess'))
  } catch {
    ElMessage.error(nextEnabled ? t('domain.external.dnssec.enableFailed') : t('domain.external.dnssec.disableFailed'))
  } finally {
    togglingExternalDnssec.value = false
  }
}

const copyDsRecord = async (value: string) => {
  try {
    await navigator.clipboard.writeText(value)
    ElMessage.success(t('domain.external.copy.success'))
  } catch {
    ElMessage.error(t('domain.external.copy.fail'))
  }
}

const handleRefreshExternalNs = async () => {
  if (!externalDetail.value || nsRefreshCountdown.value > 0) return
  refreshingExternalNs.value = true
  try {
    await refreshExternalDomainNs(externalDetail.value.id)
    externalDetail.value = await getExternalDomainDetail(externalDetail.value.id)
    startNsRefreshCountdown(externalDetail.value.nsRefreshCooldownSeconds ?? 60)
    ElMessage.success(t('domain.external.manage.nsRefreshSuccess'))
  } catch (error: any) {
    const msg = error?.message || error?.msg || ''
    const match = msg.match(/(\d+)\s*秒/)
    if (match) {
      startNsRefreshCountdown(Number(match[1]))
    }
  } finally {
    refreshingExternalNs.value = false
  }
}

const handleSaveExternalRemark = async () => {
  if (!externalDetail.value) return
  savingExternalRemark.value = true
  try {
    await updateExternalDomainRemark(externalDetail.value.id, externalEditableRemark.value)
    externalDetail.value.userRemark = externalEditableRemark.value
    ElMessage.success(t('domain.manage.remarkSaveSuccess'))
    await fetchList()
  } catch (error) {
    console.error(error)
    ElMessage.error(t('domain.manage.remarkSaveFail'))
  } finally {
    savingExternalRemark.value = false
  }
}

const handleDeleteExternal = async () => {
  if (!externalDetail.value) return
  const domain = externalDetail.value.domain
  try {
    const { value } = await ElMessageBox.prompt(t('domain.external.manage.deletePrompt'), t('domain.external.manage.deleteTitle'), {
      confirmButtonText: t('domain.external.manage.deleteConfirm'),
      cancelButtonText: t('common.cancel'),
      inputPattern: new RegExp(`^${domain.replace(/\./g, '\\.')}$`),
      inputErrorMessage: t('domain.external.manage.deleteInputError')
    })
    await deleteExternalDomain(externalDetail.value.id, value)
    ElMessage.success(t('domain.external.manage.deleteSuccess'))
    externalDetailVisible.value = false
    fetchList()
  } catch {
    // cancelled
  }
}

const handleDetail = async (row: Domain) => {
  if (row.domainType === 'external') {
    externalDetail.value = await getExternalDomainDetail(row.id)
    externalEditableRemark.value = externalDetail.value.userRemark || ''
    startNsRefreshCountdown(externalDetail.value.nsRefreshCooldownSeconds ?? 0)
    externalDetailTab.value = 'status'
    externalDetailVisible.value = true
    await loadExternalDnssecInfo()
    return
  }
  currentDomain.value = row
  editableRemark.value = row.userRemark || ''
  detailVisible.value = true
}

const handleSaveRemark = async () => {
  if (!currentDomain.value) return
  
  try {
    savingRemark.value = true
    await updateDomainRemark(currentDomain.value.id, editableRemark.value)
    ElMessage.success(t('domain.manage.remarkSaveSuccess'))
    
    // Update current domain
    if (currentDomain.value) {
      currentDomain.value.userRemark = editableRemark.value
    }
    
    // Refresh list
    await fetchList()
  } catch (error) {
    console.error('Failed to save remark', error)
    ElMessage.error(t('domain.manage.remarkSaveFail'))
  } finally {
    savingRemark.value = false
  }
}

onMounted(async () => {
  updateIsMobile()
  window.addEventListener('resize', updateIsMobile)
  try {
    const config = await getPublicConfig()
    externalDomainEnabled.value = config.external_domain_enabled === 'true'
    externalDomainTimeDisplay.value = config.external_domain_time_display?.trim() || '外部'
  } catch {
    externalDomainEnabled.value = false
  }
  fetchList()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateIsMobile)
  clearNsRefreshTimer()
})
</script>

<style scoped>
/* .domain-list-card {
  min-height: calc(100vh - 140px);
} */

.main {
  background-image: url(/picture/00065-34927637083.png);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
}

.filter-container {
  margin-bottom: 20px;
}

.filter-container :deep(.el-form) {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 0;
}

.scope-segment-item {
  margin-right: 8px;
}

.scope-segment-item :deep(.el-form-item__content) {
  flex-wrap: nowrap;
}

.ns-status-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.expected-ns-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.expected-ns-item {
  display: flex;
  align-items: center;
  gap: 8px;
  line-height: 1.6;
}

.expected-ns-value {
  font-family: monospace;
  word-break: break-all;
  background: #f1f1f1;
  border-radius: 5px;
  padding: 2px 10px;
}

.external-dnssec-panel {
  padding: 4px 0;
}

.external-dnssec-switch-row {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 12px;
  margin-bottom: 8px;
}

.external-dnssec-ds-title {
  margin: 16px 0 8px;
  font-weight: 600;
  text-align: left;
}

.ds-record-value {
  flex: 1;
}

.remark-edit-row {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.remark-edit-row :deep(.el-input) {
  flex: 1;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.load-more-container {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

.load-more-container .el-button {
  width: 100%;
}

.mr-1 {
  margin-right: 4px;
}

.desktop-list-empty,
.mobile-list-empty {
  padding: 24px 0;
}

.v-middle {
  vertical-align: middle;
  margin-right: 4px;
  margin-bottom: 2px;
}

.renew-text {
  color: #606266;
  display: inline-flex;
  align-items: center;
}

.domain-cell {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 8px;
}

.domain-cell-prefix {
  font-weight: bold;
  flex-shrink: 0;
}

.domain-cell-link {
  min-width: 0;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 700;
  font-size: 18px;
  justify-content: flex-start;
  font-family: 'title';
}

.domain-cell-link :deep(.el-link__inner) {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.domain-cell-tag {
  margin-left: 0;
  border: none;
  background-color: #f4f4f5;
  flex-shrink: 0;
}

.domain-name-advanced,
.domain-name-advanced :deep(.el-link__inner) {
  color: #FE576D !important;
}

.mobile-domain-list {
  display: none;
}

.mobile-domain-item {
  border: 1px solid #ebeef5;
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
  box-shadow: 0 8px 24px rgba(17, 24, 39, 0.06);
}

.mobile-domain-item + .mobile-domain-item {
  margin-top: 14px;
}

.mobile-domain-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.mobile-domain-main {
  min-width: 0;
  flex: 1;
}

.mobile-domain-title-row {
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.mobile-domain-link {
  max-width: 88%;
  font-size: 18px;
  font-weight: 700;
  text-align: left;
  font-family: 'title';
}

.mobile-domain-link :deep(.el-link__inner) {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-domain-subtitle {
  color: #606266;
  font-size: 13px;
  word-break: break-all;
}

.mobile-domain-subtitle-row {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.mobile-domain-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  flex-shrink: 0;
}

.mobile-domain-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.mobile-info-block {
  padding: 12px;
  border-radius: 12px;
  background: #f7f9fc;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.mobile-info-block-full {
  grid-column: 1 / -1;
}

.mobile-info-label {
  font-size: 12px;
  color: #909399;
}

.mobile-info-value {
  font-size: 14px;
  color: #303133;
  word-break: break-all;
}

.mobile-info-remark {
  white-space: pre-wrap;
}

.mobile-secondary-time-label {
  margin-top: 4px;
}

.mobile-inline-remaining-tag {
  flex-shrink: 0;
}

.mobile-domain-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}

.mobile-domain-actions .el-button {
  flex: 1;
  margin-left: 0;
}

.detail-break-text {
  white-space: normal;
  word-break: break-all;
  overflow-wrap: anywhere;
}

.detail-root-domain {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-advanced-tag {
  flex-shrink: 0;
}

.el-segmented {
  margin-right: 25px;
}

@media (max-width: 600px) {
  .card-header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-right {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .header-right .el-button {
    width: 100%;
    margin-left: 0;
  }

  .filter-container :deep(.el-form) {
    display: block;
  }

  .filter-container :deep(.el-form-item) {
    display: flex;
    margin-right: 0;
    margin-bottom: 12px;
  }

  .filter-container :deep(.el-form-item__content) {
    width: 100%;
  }

  .filter-container :deep(.el-input),
  .filter-container :deep(.el-select) {
    width: 100% !important;
  }

  .filter-container :deep(.el-form-item:last-child .el-form-item__content) {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .filter-container :deep(.el-form-item:last-child .el-button) {
    width: 100%;
    margin-left: 0;
  }

  .desktop-domain-table {
    display: none;
  }

  .mobile-domain-list {
    display: block;
  }

  .mobile-domain-grid {
    grid-template-columns: 1fr;
  }

  .mobile-domain-side {
    align-items: flex-end;
  }

  .pagination-container {
    justify-content: center;
  }

  .pagination-container :deep(.el-pagination) {
    justify-content: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .el-segmented {
    width: 100%;
    margin-right: 0;
  }
}

.add-domain-choices {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.add-domain-option {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  cursor: pointer;
  background: var(--el-fill-color-blank);
  transition: border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;
}

.add-domain-option:hover:not(.disabled) {
  border-color: var(--el-color-primary-light-5);
  background: var(--el-color-primary-light-9);
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.08);
}

.add-domain-option.disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.add-domain-option-icon {
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.add-domain-option-icon.external {
  color: #7c3aed;
  background: #f3e8ff;
}

.add-domain-option-body {
  flex: 1;
  min-width: 0;
}

.add-domain-option-body h4 {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.4;
}

.add-domain-option-body p {
  margin: 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  line-height: 1.5;
}

.add-domain-option-arrow {
  flex-shrink: 0;
  color: var(--el-text-color-placeholder);
  font-size: 16px;
  transition: color 0.2s ease, transform 0.2s ease;
}

.add-domain-option:hover:not(.disabled) .add-domain-option-arrow {
  color: var(--el-color-primary);
  transform: translateX(2px);
}

.mb-10 {
  margin-bottom: 10px;
}

.recovery-txt-block {
  font-family: monospace;
  font-size: 13px;
  line-height: 1.8;
  word-break: break-all;
  background: #f1f1f1;
  border-radius: 10px;
  padding: 10px;
}

.recovery-label {
  color: var(--el-text-color-secondary);
  font-weight: bold;
}

.recovery-value-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
}

.recovery-value {
  word-break: break-all;
  flex: 1;
  min-width: 0;
}

.form-tip {
  margin-top: 8px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

:deep(.el-descriptions__label.el-descriptions__cell.is-bordered-label) {
  min-width: 80px;
}

</style>

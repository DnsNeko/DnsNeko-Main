<template>
  <el-card shadow="never" class="domain-manage-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <el-button link @click="router.back()">
            <el-icon><ArrowLeft /></el-icon> {{ t('common.back') }}
          </el-button>
          <el-tooltip
            :content="t('domain.manage.title', { domain: domainInfo?.domain || '' })"
            placement="top-start"
            :show-after="150"
          >
            <span class="ml-10 manage-title">
              <span class="manage-title-prefix">{{ t('domain.actions.manage') }}:&nbsp;</span>
              <span
                class="manage-title-domain"
                :class="{ 'domain-name-advanced': isAdvancedDomain(domainInfo?.registerTier) }"
              >{{ domainInfo?.domain }}</span>
            </span>
          </el-tooltip>
        </div>
        <div class="header-right">
          <el-tooltip :disabled="!addButtonDisabledReason" :content="addButtonDisabledReason" placement="top">
            <span class="add-button-wrapper">
              <el-button type="primary" @click="handleAdd" :disabled="!canAddRecord">
                <el-icon class="mr-1"><Plus /></el-icon>{{ t('domain.manage.addRecord') }}
              </el-button>
            </span>
          </el-tooltip>
        </div>
      </div>
    </template>

    <!-- Alerts -->
    <!-- 1. High Priority Status Alert -->
    <el-alert
      v-if="domainInfo?.expired"
      type="error"
      show-icon
      :closable="false"
      class="mb-10"
    >
      <template #title>
        <strong>{{ domainInfo?.expiredNotice }}</strong>
      </template>
    </el-alert>

    <el-alert
      v-if="dnsRestricted"
      :title="t('domain.manage.dnsRestrictedAlert')"
      type="error"
      show-icon
      :closable="false"
      class="mb-10"
    />

    <el-alert
      v-if="statusAlert"
      :type="statusAlert.type"
      show-icon
      :closable="false"
      class="mb-10"
    >
      <template #title>
        <strong>{{ statusAlert.title }}</strong>
      </template>
    </el-alert>

    <!-- 2. Root Domain Notice (Always shown if exists and condition met) -->
    <el-alert
      v-if="rootNotice"
      type="info"
      show-icon
      :closable="false"
      class="mb-10 blue-alert"
    >
      <template #title>
        <strong>{{ t('domain.manage.announcement') }}</strong>{{ rootNotice }}
      </template>
    </el-alert>

    <!-- 3. Subdomain Notice (Always shown if exists, except when Auditing) -->
    <el-alert
      v-if="domainInfo?.notice && domainInfo?.status !== 0"
      type="info"
      show-icon
      :closable="false"
      class="mb-20 blue-alert"
    >
      <template #title>
        <strong>{{ t('domain.manage.prompt') }}</strong>{{ domainInfo.notice }}
      </template>
    </el-alert>

    <el-alert
      v-if="operationAllowed"
      :title="t('domain.manage.dnsTip')"
      type="warning"
      show-icon
      center
      :closable="false"
      class="mb-20"
    />

    <el-form class="dns-filter" inline>
      <el-form-item :label="t('domain.manage.filters.type')">
        <el-select v-model="queryParams.type" clearable :placeholder="t('domain.manage.form.select')" style="width: 120px">
          <el-option :label="t('domain.manage.filters.all')" value="" />
          <el-option v-for="item in dnsTypeOptions" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('domain.manage.filters.line')">
        <GeoLineSelect
          v-if="isPowerDns"
          v-model="queryParams.line"
          clearable
          :locale="locale"
          width="140px"
          :placeholder="t('domain.manage.form.select')"
        />
        <el-select v-else v-model="queryParams.line" clearable :placeholder="t('domain.manage.form.select')" style="width: 140px">
          <el-option :label="t('domain.manage.filters.all')" value="" />
          <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('domain.manage.filters.status')">
        <el-select v-model="queryParams.status" clearable :placeholder="t('domain.manage.form.select')" style="width: 120px">
          <el-option :label="t('domain.manage.status.enabled')" :value="1" />
          <el-option :label="t('domain.manage.status.disabled')" :value="0" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('domain.manage.filters.keyword')">
        <el-input v-model="queryParams.keyword" clearable :placeholder="t('domain.manage.filters.keywordPlaceholder')" style="width: 220px" @keyup.enter="handleSearch" />
      </el-form-item>

      <el-form-item class="dns-filter-actions">
        <el-button type="primary" @click="handleSearch"><el-icon style="margin-right: 3px;"><Promotion /></el-icon> {{ t('domain.manage.filters.search') }}</el-button>
        <el-button @click="handleReset"><el-icon style="margin-right: 3px;"><RefreshRight /></el-icon> {{ t('domain.manage.filters.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- Table -->
    <UserTableSkeleton v-if="loading" class="desktop-dns-table" :rows="10" :columns="9" />
    <el-table
      v-else
      ref="tableRef"
      :data="dnsList"
      style="width: 100%"
      class="desktop-dns-table"
      @selection-change="handleSelectionChange"
    >
      <template #empty>
        <el-empty :description="t('domain.manage.columns.value')" class="desktop-list-empty" />
      </template>
      <el-table-column type="selection" width="45" />
      <el-table-column prop="name" :label="t('domain.manage.columns.name')" width="180" show-overflow-tooltip />
      <el-table-column prop="type" :label="t('domain.manage.columns.type')" width="130">
        <template #default="scope">
          <template v-if="scope.row.recordSet">
            <el-tooltip :content="t('domain.manage.recordSet.tooltip', { type: scope.row.type })" placement="top">
              <span class="record-set-type">
                <span class="record-set-type-label">{{ scope.row.type }}</span>
                <el-icon class="record-set-icon"><Files /></el-icon>
              </span>
            </el-tooltip>
          </template>
          <span v-else>{{ scope.row.type }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="value" :label="t('domain.manage.columns.value')" min-width="150" show-overflow-tooltip />
      <el-table-column prop="line" :label="t('domain.manage.columns.line')" width="150">
        <template #default="scope">
          <el-tooltip
            :content="getLineTooltip(scope.row.line)"
            placement="top"
            :disabled="!getLineTooltip(scope.row.line)"
          >
            <span class="line-cell-text">{{ getLineText(scope.row.line) }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="ttl" :label="t('domain.manage.columns.ttl')" width="100" show-overflow-tooltip>
        <template #default="scope">
          {{ getTTLText(scope.row.ttl) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="t('domain.manage.columns.status')" width="100">
        <template #default="scope">
          <el-switch
            :model-value="scope.row.status"
            :active-value="1"
            :inactive-value="0"
            :loading="scope.row.loading"
            :disabled="!operationAllowed"
            @change="() => handleStatusToggleConfirm(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="remark" :label="t('domain.manage.columns.remark')" width="150" show-overflow-tooltip />
      <el-table-column :label="t('domain.manage.columns.action')" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleEdit(scope.row)" :disabled="!operationAllowed">{{ t('domain.manage.actions.edit') }}</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)" :disabled="!operationAllowed">{{ t('domain.manage.actions.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="loading" class="mobile-dns-list">
      <UserMobileCardSkeleton :count="5" />
    </div>

    <div v-else-if="dnsList.length === 0" class="mobile-dns-list">
      <el-empty :description="t('domain.manage.columns.value')" class="mobile-list-empty" />
    </div>

    <div v-else class="mobile-dns-list">
      <div v-for="item in dnsList" :key="item.id" class="mobile-dns-item">
        <div class="mobile-dns-top">
          <div class="mobile-dns-meta">
            <span class="mobile-dns-meta-text">
              <template v-if="item.recordSet">
                <el-tooltip :content="t('domain.manage.recordSet.tooltip', { type: item.type })" placement="top">
                  <span class="record-set-type">
                    <span class="record-set-type-label">{{ item.type }}</span>
                    <el-icon class="record-set-icon"><Files /></el-icon>
                  </span>
                </el-tooltip>
              </template>
              <span v-else>{{ item.type }}</span>
            </span>
            <span class="mobile-dns-meta-divider">|</span>
            <span class="mobile-dns-meta-text">{{ t('domain.manage.columns.ttl') }}: {{ getTTLText(item.ttl) }}</span>
            <span class="mobile-dns-meta-divider">|</span>
            <el-tooltip
              :content="getLineTooltip(item.line)"
              placement="top"
              :disabled="!getLineTooltip(item.line)"
            >
              <span class="mobile-dns-meta-text">{{ getLineText(item.line) }}</span>
            </el-tooltip>
          </div>
          <el-tag :type="item.status === 1 ? 'success' : 'warning'" size="small">
            {{ item.status === 1 ? t('domain.manage.status.enabled') : t('domain.manage.status.disabled') }}
          </el-tag>
        </div>

        <div class="mobile-dns-content">
          <div class="mobile-dns-content-row">
            <span class="mobile-dns-label">{{ t('domain.manage.columns.name') }}：</span>
            <el-tooltip :content="item.name" placement="top-start" :show-after="200">
              <span class="mobile-dns-value">{{ item.name }}</span>
            </el-tooltip>
          </div>
          <div class="mobile-dns-content-row">
            <span class="mobile-dns-label">{{ t('domain.manage.columns.value') }}：</span>
            <el-tooltip :content="item.value" placement="top-start" :show-after="200">
              <span class="mobile-dns-value">{{ item.value }}</span>
            </el-tooltip>
          </div>
        </div>

        <div class="mobile-dns-actions">
          <el-button
            size="small"
            :type="item.status === 1 ? 'warning' : 'success'"
            :disabled="!operationAllowed || item.loading"
            :loading="item.loading"
            @click="handleStatusToggleConfirm(item)"
          >
            {{ item.status === 1 ? t('domain.manage.status.disableAction') : t('domain.manage.status.enableAction') }}
          </el-button>
          <el-button size="small" type="primary" :disabled="!operationAllowed" @click="handleEdit(item)">
            {{ t('domain.manage.actions.edit') }}
          </el-button>
        </div>
      </div>

      <div v-if="isMobile && dnsList.length > 0" class="load-more-container">
        <el-button :loading="loadingMore" :disabled="!hasMore || loadingMore" @click="handleLoadMore">
          {{ hasMore ? t('common.loadMore') : t('common.noMoreData') }}
        </el-button>
      </div>
    </div>

    <div v-if="!isMobile" class="table-footer">
      <div class="table-footer-pagination">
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

      <div class="table-footer-batch">
        <el-button
          type="warning"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'pause' && batchLoading"
          @click="handleBatchSetStatus(0)"
        >
          {{ t('domain.manage.batch.pause') }}
        </el-button>
        <el-button
          type="success"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'enable' && batchLoading"
          @click="handleBatchSetStatus(1)"
        >
          {{ t('domain.manage.batch.enable') }}
        </el-button>
        <el-button
          type="primary"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'ttl' && batchLoading"
          @click="ttlDialogVisible = true"
        >
          {{ t('domain.manage.batch.ttl') }}
        </el-button>
        <el-button
          type="primary"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'line' && batchLoading"
          @click="lineDialogVisible = true"
        >
          {{ t('domain.manage.batch.line') }}
        </el-button>
        <el-button
          type="danger"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'delete' && batchLoading"
          @click="handleBatchDelete"
        >
          {{ t('domain.manage.batch.delete') }}
        </el-button>
      </div>
    </div>

    <!-- Edit/Add Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? t('domain.manage.dialog.add') : t('domain.manage.dialog.edit')"
      width="500px"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-width="100px"
      >
        <el-form-item v-if="isPowerDns" :label="t('domain.manage.form.recordMode')">
          <el-segmented v-model="recordMode" :options="recordModeOptions" @change="handleRecordModeChange" />
          <div class="form-tip" style="color: #3598ff;">
            {{ recordMode === 'single' ? t('domain.manage.form.recordModeSingleDesc') : t('domain.manage.form.recordModeSetDesc') }}
          </div>
        </el-form-item>
        <el-form-item v-if="isPowerDns && recordMode === 'set'" :label="t('domain.manage.form.loadBalance')">
          <el-radio-group v-model="loadBalance">
            <el-radio value="default">{{ t('domain.manage.form.loadBalanceDefault') }}</el-radio>
            <el-radio value="random">{{ t('domain.manage.form.loadBalanceRandom') }}</el-radio>
            <el-radio value="hashed">{{ t('domain.manage.form.loadBalanceHashed') }}</el-radio>
          </el-radio-group>
          <div class="form-tip">{{ loadBalanceTip }}</div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.name')" prop="name" :required="formData.type === 'NS'">
          <el-input v-model="formData.name" :placeholder="namePlaceholder" />
          <div class="form-tip">
            {{ nameTip }}
          </div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.type')" prop="type">
          <el-select v-model="formData.type" :placeholder="t('domain.manage.form.select')" @change="handleTypeChange">
            <el-option v-for="item in dialogDnsTypeOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <div v-if="typeDescription" class="form-tip" :class="{ 'form-tip-danger': isAliasTypeDescWarning(formData.type) }">{{ typeDescription }}</div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.value')" prop="value" required>
          <el-input
            v-if="!useValueTextarea"
            v-model="formData.value"
            :placeholder="valuePlaceholder"
          />
          <el-input
            v-else
            v-model="formData.value"
            type="textarea"
            :rows="recordMode === 'set' ? 6 : 4"
            :placeholder="valuePlaceholder"
          />
          <div v-if="recordMode === 'set'" class="form-tip">
            {{ t('domain.manage.form.recordSetValueTip') }}
          </div>
          <div v-else-if="valueTip" class="form-tip">{{ valueTip }}</div>
          <div v-if="dnameOverrideTip" class="form-tip form-tip-danger">{{ dnameOverrideTip }}</div>
        </el-form-item>
        <el-form-item
          v-if="isPowerDns && recordMode === 'set' && supportsRecordSetHealthCheck(formData.type)"
          :label="t('domain.manage.form.healthCheck')"
        >
          <el-switch v-model="healthCheckEnabled" />
          <div class="form-tip ttl-warning">{{ t('domain.manage.form.healthCheckTip') }}</div>
        </el-form-item>
        <el-form-item
          v-if="isPowerDns && recordMode === 'set' && healthCheckEnabled && supportsRecordSetHealthCheck(formData.type)"
          :label="t('domain.manage.form.healthCheckPort')"
          prop="healthCheckPort"
        >
          <el-input-number v-model="healthCheckPort" :min="1" :max="65535" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">{{ t('domain.manage.form.healthCheckPortTip') }}</div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.line')" prop="line">
          <template v-if="isPowerDns && isLineRoutingDisabledType(formData.type)">
            <el-select v-model="formData.line" disabled :placeholder="t('domain.manage.form.select')">
              <el-option :label="t('domain.manage.lines.default')" value="default" />
            </el-select>
            <div class="form-tip">{{ t('domain.manage.form.lineNotSupported') }}</div>
          </template>
          <GeoLineSelect
            v-else-if="isPowerDns"
            v-model="formData.line"
            :locale="locale"
            :placeholder="t('domain.manage.form.select')"
          />
          <el-select v-else v-model="formData.line" :placeholder="t('domain.manage.form.select')">
            <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <div v-if="formData.line !== 'default'" class="form-tip ttl-warning">
            {{ t('domain.manage.form.lineNonDefaultWarning') }}
          </div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.ttl')" prop="ttl">
          <el-input-number v-model="formData.ttl" :min="minTtl" :max="maxTtl" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">
            {{ t('domain.manage.form.ttlTip', { min: minTtl, max: maxTtl }) }}
          </div>
          <div v-if="Number(formData.ttl) > 86400" class="form-tip ttl-warning">
            {{ t('domain.manage.form.ttlHighWarning') }}
          </div>
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.priority')" prop="priority" v-if="formData.type === 'MX' && recordMode !== 'set'">
          <el-input-number v-model="formData.priority" :min="1" :max="50" />
        </el-form-item>
        <el-form-item :label="t('domain.manage.columns.remark')" prop="remark">
          <el-input 
            v-model="formData.remark" 
            :placeholder="t('domain.manage.form.optional')"
            maxlength="30"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="display: flex; justify-content: flex-end; width: 100%;">
          <div>
            <el-button 
              v-if="dialogType === 'edit'" 
              type="danger" 
              plain
              @click="handleDialogDelete"
              :disabled="!operationAllowed || isDeleting"
              :loading="isDeleting"
            >
              {{ t('domain.manage.actions.delete') }}
            </el-button>
            <el-button @click="dialogVisible = false">{{ t('domain.manage.dialog.cancel') }}</el-button>
            <el-button type="primary" @click="handleSubmit" :loading="submitting">{{ t('domain.manage.dialog.confirm') }}</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-dialog
      v-model="ttlDialogVisible"
      :title="t('domain.manage.batch.ttl')"
      width="420px"
    >
      <el-form label-width="100px">
        <el-form-item :label="t('domain.manage.columns.ttl')">
          <el-input-number v-model="batchTtl" :min="minTtl" :max="maxTtl" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">
            {{ t('domain.manage.form.ttlTip', { min: minTtl, max: maxTtl }) }}
          </div>
          <div v-if="Number(batchTtl) > 86400" class="form-tip ttl-warning">
            {{ t('domain.manage.form.ttlHighWarning') }}
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button :disabled="batchLoading" @click="ttlDialogVisible = false">{{ t('domain.manage.dialog.cancel') }}</el-button>
          <el-button type="primary" :loading="batchAction === 'ttl' && batchLoading" :disabled="batchLoading" @click="handleBatchUpdateTtl">{{ t('domain.manage.dialog.confirm') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog
      v-model="lineDialogVisible"
      :title="t('domain.manage.batch.line')"
      width="420px"
    >
      <el-form label-width="100px">
        <el-form-item :label="t('domain.manage.columns.line')">
          <GeoLineSelect
            v-if="showPowerDnsGeoLineBatch"
            v-model="batchLine"
            :locale="locale"
            :placeholder="t('domain.manage.form.select')"
          />
          <el-select v-else v-model="batchLine" :placeholder="t('domain.manage.form.select')" style="width: 100%">
            <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <div v-if="batchLine !== 'default'" class="form-tip ttl-warning">
            {{ t('domain.manage.form.lineNonDefaultWarning') }}
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button :disabled="batchLoading" @click="lineDialogVisible = false">{{ t('domain.manage.dialog.cancel') }}</el-button>
          <el-button type="primary" :loading="batchAction === 'line' && batchLoading" :disabled="batchLoading" @click="handleBatchUpdateLine">{{ t('domain.manage.dialog.confirm') }}</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, computed, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Plus, Files } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type TableInstance } from 'element-plus'
import { getDnsList, addDnsRecord, updateDnsRecord, updateDnsRemark, deleteDnsRecord, setDnsStatus, batchSetDnsStatus, batchUpdateDnsTtl, batchUpdateDnsLine, batchDeleteDnsRecords, checkDsNsDelegation, type DnsRecord, type DnsListParams, type DnsRecordData } from '@/api/dns'
import { getDomainDetail, type Domain } from '@/api/domain'
import { useI18n } from 'vue-i18n'
import { getPublicConfig } from '@/api/common'
import { getUserProfile } from '@/api/user'
import { translateTencentCloudDnsLine } from '@/utils/dns-line'
import { ensureGeoLineLabelMap, geoLineLabelReady, getGeoLineShortLabel, getGeoLineFullLabel, shouldShowGeoLineTooltip, flattenGeoLineOptions } from '@/utils/dns-geo-line'
import { getGeoLineCatalog } from '@/api/geo-line'
import GeoLineSelect from '@/components/GeoLineSelect.vue'
import UserTableSkeleton from '@/components/user/UserTableSkeleton.vue'
import UserMobileCardSkeleton from '@/components/user/UserMobileCardSkeleton.vue'
import { confirmDsRecordSubmit } from '@/utils/confirm-ds-record'
import { isAdvancedDomain } from '@/utils/domain-tier'
import {
  getDnsTypeOptions,
  getTypeDescription,
  getValuePlaceholder,
  getValueTip,
  isDnsValueTextareaType,
  isPowerDnsProvider,
  isAliasTypeDescWarning,
  validateDnsHostRecord,
  validateDnsRecordValue,
  validateRecordSetValues,
  formatRecordSetValueForEdit,
  normalizeLoadBalanceMode,
  supportsRecordSetHealthCheck,
  isLineRoutingDisabledType,
  RECORD_SET_TYPES,
  type DnsRecordType,
  type DnsRecordTypeMessages,
  type LoadBalanceMode
} from '@/utils/dns-record-types'

type DnsRecordItem = DnsRecord & {
  loading?: boolean
}

type LineOption = {
  label: string
  value: string
}

const route = useRoute()
const router = useRouter()
const { t, locale } = useI18n()
const domainId = String(route.params.id)
const domainType = computed(() => route.query.type === 'external' ? 'external' : 'internal')

const domainInfo = ref<Partial<Domain>>({})

const isPowerDns = computed(() => isPowerDnsProvider(domainInfo.value.dnsProvider))
const dnsTypeOptions = computed(() => getDnsTypeOptions(isPowerDns.value))
const recordMode = ref<'single' | 'set'>('single')
const loadBalance = ref<LoadBalanceMode>('default')
const healthCheckEnabled = ref(false)
const healthCheckPort = ref<number>(443)

const loadBalanceTip = computed(() => {
  if (loadBalance.value === 'random') {
    return t('domain.manage.form.loadBalanceRandomDesc')
  }
  if (loadBalance.value === 'hashed') {
    return t('domain.manage.form.loadBalanceHashedDesc')
  }
  return t('domain.manage.form.loadBalanceDefaultDesc')
})
const recordModeOptions = computed(() => [
  { label: t('domain.manage.form.recordModeSingle'), value: 'single' },
  { label: t('domain.manage.form.recordModeSet'), value: 'set' }
])
const dialogDnsTypeOptions = computed(() => getDnsTypeOptions(isPowerDns.value, recordMode.value === 'set'))

const dnsTypeMessages = computed<DnsRecordTypeMessages>(() => ({
  typeDesc: {
    LOC: t('domain.manage.form.typeDescLOC'),
    HINFO: t('domain.manage.form.typeDescHINFO'),
    RP: t('domain.manage.form.typeDescRP'),
    SSHFP: t('domain.manage.form.typeDescSSHFP'),
    TLSA: t('domain.manage.form.typeDescTLSA'),
    DS: t('domain.manage.form.typeDescDS'),
    OPENPGPKEY: t('domain.manage.form.typeDescOPENPGPKEY'),
    CERT: t('domain.manage.form.typeDescCERT'),
    NAPTR: t('domain.manage.form.typeDescNAPTR'),
    AFSDB: t('domain.manage.form.typeDescAFSDB'),
    DNAME: t('domain.manage.form.typeDescDNAME'),
    ALIAS: t('domain.manage.form.typeDescALIAS'),
    'E-ALIAS': t('domain.manage.form.typeDescEALIAS'),
    PTR: t('domain.manage.form.typeDescPTR')
  },
  valuePlaceholder: {
    A: t('domain.manage.form.valuePlaceholderA'),
    AAAA: t('domain.manage.form.valuePlaceholderAAAA'),
    MX: t('domain.manage.form.valuePlaceholderMX'),
    NS: t('domain.manage.form.valuePlaceholderNS'),
    CNAME: t('domain.manage.form.valuePlaceholderCNAME'),
    TXT: t('domain.manage.form.valuePlaceholderTXT'),
    SRV: t('domain.manage.form.valuePlaceholderSRV'),
    CAA: t('domain.manage.form.valuePlaceholderCAA'),
    LOC: t('domain.manage.form.valuePlaceholderLOC'),
    HINFO: t('domain.manage.form.valuePlaceholderHINFO'),
    RP: t('domain.manage.form.valuePlaceholderRP'),
    SSHFP: t('domain.manage.form.valuePlaceholderSSHFP'),
    TLSA: t('domain.manage.form.valuePlaceholderTLSA'),
    DS: t('domain.manage.form.valuePlaceholderDS'),
    OPENPGPKEY: t('domain.manage.form.valuePlaceholderOPENPGPKEY'),
    CERT: t('domain.manage.form.valuePlaceholderCERT'),
    NAPTR: t('domain.manage.form.valuePlaceholderNAPTR'),
    AFSDB: t('domain.manage.form.valuePlaceholderAFSDB'),
    DNAME: t('domain.manage.form.valuePlaceholderDNAME'),
    ALIAS: t('domain.manage.form.valuePlaceholderALIAS'),
    'E-ALIAS': t('domain.manage.form.valuePlaceholderEALIAS'),
    PTR: t('domain.manage.form.valuePlaceholderPTR')
  },
  valueTip: {
    SRV: t('domain.manage.form.valueTipSRV'),
    CAA: t('domain.manage.form.valueTipCAA'),
    MX: t('domain.manage.form.valueTipMX'),
    LOC: t('domain.manage.form.valueTipLOC'),
    HINFO: t('domain.manage.form.valueTipHINFO'),
    RP: t('domain.manage.form.valueTipRP'),
    SSHFP: t('domain.manage.form.valueTipSSHFP'),
    TLSA: t('domain.manage.form.valueTipTLSA'),
    DS: t('domain.manage.form.valueTipDS'),
    OPENPGPKEY: t('domain.manage.form.valueTipOPENPGPKEY'),
    CERT: t('domain.manage.form.valueTipCERT'),
    NAPTR: t('domain.manage.form.valueTipNAPTR'),
    AFSDB: t('domain.manage.form.valueTipAFSDB'),
    DNAME: t('domain.manage.form.valueTipDNAME'),
    ALIAS: t('domain.manage.form.valueTipALIAS'),
    'E-ALIAS': t('domain.manage.form.valueTipEALIAS'),
    PTR: t('domain.manage.form.valueTipPTR')
  },
  validate: {
    nsNameRequired: t('domain.manage.validate.nsNameRequired'),
    hostTooLong: t('domain.manage.validate.hostTooLong'),
    noWildcard: t('domain.manage.validate.noWildcard'),
    hostInvalid: t('domain.manage.validate.hostInvalid'),
    inputValue: t('domain.manage.form.inputValue'),
    valueTooLong: t('domain.manage.validate.valueTooLong'),
    aInvalid: t('domain.manage.validate.aInvalid'),
    aaaaInvalid: t('domain.manage.validate.aaaaInvalid'),
    domainInvalid: t('domain.manage.validate.domainInvalid'),
    txtTooLong: t('domain.manage.validate.txtTooLong'),
    txtInvalidChars: t('domain.manage.validate.txtInvalidChars'),
    srvParts: t('domain.manage.validate.srvParts'),
    srvNums: t('domain.manage.validate.srvNums'),
    srvTarget: t('domain.manage.validate.srvTarget'),
    caaParts: t('domain.manage.validate.caaParts'),
    caaFlag: t('domain.manage.validate.caaFlag'),
    caaTag: t('domain.manage.validate.caaTag'),
    caaValue: t('domain.manage.validate.caaValue'),
    locInvalid: t('domain.manage.validate.locInvalid'),
    hinfoInvalid: t('domain.manage.validate.hinfoInvalid'),
    rpInvalid: t('domain.manage.validate.rpInvalid'),
    rpDomainInvalid: t('domain.manage.validate.rpDomainInvalid'),
    sshfpInvalid: t('domain.manage.validate.sshfpInvalid'),
    sshfpRangeInvalid: t('domain.manage.validate.sshfpRangeInvalid'),
    sshfpFingerprintInvalid: t('domain.manage.validate.sshfpFingerprintInvalid'),
    tlsaInvalid: t('domain.manage.validate.tlsaInvalid'),
    tlsaRangeInvalid: t('domain.manage.validate.tlsaRangeInvalid'),
    tlsaCertInvalid: t('domain.manage.validate.tlsaCertInvalid'),
    dsInvalid: t('domain.manage.validate.dsInvalid'),
    dsRangeInvalid: t('domain.manage.validate.dsRangeInvalid'),
    dsDigestInvalid: t('domain.manage.validate.dsDigestInvalid'),
    dsDigestLengthInvalid: t('domain.manage.validate.dsDigestLengthInvalid'),
    openpgpkeyInvalid: t('domain.manage.validate.openpgpkeyInvalid'),
    certInvalid: t('domain.manage.validate.certInvalid'),
    certRangeInvalid: t('domain.manage.validate.certRangeInvalid'),
    certDataInvalid: t('domain.manage.validate.certDataInvalid'),
    naptrInvalid: t('domain.manage.validate.naptrInvalid'),
    naptrRangeInvalid: t('domain.manage.validate.naptrRangeInvalid'),
    naptrFieldsInvalid: t('domain.manage.validate.naptrFieldsInvalid'),
    afsdbInvalid: t('domain.manage.validate.afsdbInvalid'),
    afsdbDomainInvalid: t('domain.manage.validate.afsdbDomainInvalid'),
    aliasFamilyConflict: t('domain.manage.validate.aliasFamilyConflict'),
    recordSetMinValues: t('domain.manage.validate.recordSetMinValues'),
    recordSetMaxValues: t('domain.manage.validate.recordSetMaxValues'),
    recordSetMxFormat: t('domain.manage.validate.recordSetMxFormat'),
    healthCheckPortInvalid: t('domain.manage.validate.healthCheckPortInvalid')
  }
}))

const tableRef = ref<TableInstance>()
const selectedRows = ref<DnsRecordItem[]>([])
const selectedIds = computed(() => selectedRows.value.map(item => String(item.id)).filter(id => !!id))
const batchLoading = ref(false)
const batchAction = ref<'pause' | 'enable' | 'ttl' | 'line' | 'delete' | null>(null)
const ttlDialogVisible = ref(false)
const lineDialogVisible = ref(false)
const batchTtl = ref<number>(600)
const batchLine = ref<string>('default')
// Page-first render should show skeleton to avoid empty-list flash.
const loading = ref(true)
const dnsList = ref<DnsRecordItem[]>([])
const total = ref(0)
const dnsRestricted = ref(false)
const dnsRecordLimit = ref(100)
const loadingMore = ref(false)
const isMobile = ref(false)

const queryParams = reactive<DnsListParams>({
  domainId: domainId,
  domainType: domainType.value,
  page: 1,
  size: 10,
  type: '',
  line: '',
  status: undefined,
  keyword: ''
})

watch(
  () => [route.params.id, route.query.type] as const,
  ([id, type]) => {
    queryParams.domainId = String(id || '')
    queryParams.domainType = type === 'external' ? 'external' : 'internal'
  }
)

const hasMore = computed(() => dnsList.value.length < total.value)

const updateIsMobile = () => {
  if (typeof window === 'undefined') return
  isMobile.value = window.innerWidth <= 600
}

// Dialog
const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const editingId = ref<string | null>(null)
const originalRecord = ref<DnsRecord | null>(null)
const formRef = ref<FormInstance>()
const submitting = ref(false)
const isDeleting = ref(false)

// Computed for operation permission
const operationAllowed = computed(() => {
  const info = domainInfo.value
  if (!info) return false
  if (dnsRestricted.value) return false

  if (domainType.value === 'external') {
    return info.status === 1
  }

  // Root Domain checks
  // rootStatus: 0-Enable, 1-Disable (Stop)
  if (info.rootStatus === 1) return false
  // allowOperation: 0-Disable, 1-Enable
  if (info.allowOperation === 0) return false

  // Subdomain checks
  if (info.expired) return false
  return info.status === 1
})

const dnsRecordLimitReached = computed(() => total.value >= dnsRecordLimit.value)

const defaultLineOptions: LineOption[] = [
  { label: t('domain.manage.lines.default'), value: 'default' },
  { label: t('domain.manage.lines.oversea'), value: 'oversea' },
  { label: t('domain.manage.lines.internal'), value: 'internal' },
  { label: t('domain.manage.lines.telecom'), value: 'telecom' },
  { label: t('domain.manage.lines.unicom'), value: 'unicom' },
  { label: t('domain.manage.lines.mobile'), value: 'mobile' }
]

const powerDnsLineOptions = ref<LineOption[]>([{ label: t('domain.manage.lines.default'), value: 'default' }])

const showPowerDnsGeoLineBatch = computed(() => isPowerDns.value)

const lineOptions = computed<LineOption[]>(() => {
  if (isPowerDns.value) {
    return powerDnsLineOptions.value
  }
  const snapshot = domainInfo.value.providerCapabilitySnapshot
  if (!snapshot) return defaultLineOptions
  try {
    const parsed = JSON.parse(snapshot)
    if (!Array.isArray(parsed?.lineOptions) || parsed.lineOptions.length === 0) {
      return defaultLineOptions
    }
    return parsed.lineOptions
      .filter((item: any) => item?.available !== false)
      .map((item: any) => ({
        label: getLineText(item.value || item.label || 'default'),
        value: item.value || item.label || 'default'
      }))
  } catch {
    return defaultLineOptions
  }
})

const minTtl = computed(() => Number(domainInfo.value.providerMinTtl || domainInfo.value.providerDefaultTtl || 600))
const maxTtl = computed(() => Number(domainInfo.value.providerMaxTtl || 604800))

const canAddRecord = computed(() => operationAllowed.value && !dnsRecordLimitReached.value)

const addButtonDisabledReason = computed(() => {
  if (!operationAllowed.value) {
    return ''
  }
  if (dnsRecordLimitReached.value) {
    return t('domain.manage.msg.recordLimitReached')
  }
  return ''
})

const statusAlert = computed(() => {
  const info = domainInfo.value
  if (!info) return null

  // Priority 1: Subdomain Auditing (Highest Priority - Overrides all)
  if (info.status === 0) {
    return {
      title: t('domain.manage.alerts.auditing'),
      type: 'info'
    }
  }

  // Priority 2: Subdomain Frozen/Banned (Error)
  // Priority 3: Subdomain Frozen/Banned (Error)
  if (info.status === 3 || info.status === 4) {
    return {
      title: t('domain.manage.alerts.frozen'),
      type: 'error'
    }
  }

  // Priority 4: Root Domain Stopped (Error)
  if (info.rootStatus === 1) {
    return {
      title: t('domain.manage.alerts.rootStopped'),
      type: 'error'
    }
  }

  // Priority 5: Subdomain Rejected (Error)
  if (info.status === 6) {
    return {
      title: t('domain.manage.alerts.rejected'),
      type: 'error'
    }
  }

  // Priority 6: Subdomain Forbidden (Warning) - Moved above Root Forbidden
  if (info.status === 2) {
    return {
      title: t('domain.manage.alerts.forbidden'),
      type: 'warning'
    }
  }

  // Priority 7: Root Domain Forbidden (Warning)
  if (info.allowOperation === 0) {
    return {
      title: t('domain.manage.alerts.rootForbidden'),
      type: 'warning'
    }
  }

  return null
})

const rootNotice = computed(() => {
  const info = domainInfo.value
  // 只要配置不为空就显示，无论状态
  if (!info || !info.rootNotice) return null
  return info.rootNotice
})

const formData = reactive<DnsRecordData>({
  domainId: domainId,
  name: '',
  type: 'A',
  value: '',
  line: 'default',
  ttl: 600,
  priority: 10,
  remark: ''
})

const namePlaceholder = computed(() => formData.type === 'SRV' ? t('domain.manage.form.srvNamePlaceholder') : t('domain.manage.form.namePlaceholder'))

const nameTip = computed(() => {
  if (formData.type === 'NS') return t('domain.manage.form.nameTipNS')
  if (formData.type === 'SRV') return t('domain.manage.form.nameTipSRV')
  if (formData.type === 'TXT') return t('domain.manage.form.nameTipTXT')
  if (formData.type === 'DS') return t('domain.manage.form.nameTipDS')
  return t('domain.manage.form.nameTip')
})

const typeDescription = computed(() => {
  const type = formData.type as DnsRecordType
  return getTypeDescription(type, dnsTypeMessages.value)
})

const valuePlaceholder = computed(() => getValuePlaceholder(formData.type as DnsRecordType, dnsTypeMessages.value))

const valueTip = computed(() => getValueTip(formData.type as DnsRecordType, dnsTypeMessages.value))

const useValueTextarea = computed(() => recordMode.value === 'set' || isDnsValueTextareaType(formData.type))

const dnameOverrideTip = computed(() => (
  formData.type === 'DNAME' ? t('domain.manage.form.valueTipDNAMEOverride') : ''
))

const validateName = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const error = validateDnsHostRecord(formData.type, value, dnsTypeMessages.value)
  if (error) {
    callback(new Error(error))
    return
  }
  callback()
}

const validateValue = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const error = recordMode.value === 'set'
    ? validateRecordSetValues(formData.type, value, dnsTypeMessages.value)
    : validateDnsRecordValue(formData.type, value, dnsTypeMessages.value)
  if (error) {
    callback(new Error(error))
    return
  }
  callback()
}

const handleRecordModeChange = () => {
  if (recordMode.value === 'set') {
    if (!RECORD_SET_TYPES.includes(formData.type as typeof RECORD_SET_TYPES[number])) {
      formData.type = 'A'
    }
    loadBalance.value = 'default'
  } else {
    healthCheckEnabled.value = false
  }
  if (formData.value) {
    formRef.value?.validateField('value').catch(() => {})
  }
}

const handleTypeChange = () => {
  if (!supportsRecordSetHealthCheck(formData.type)) {
    healthCheckEnabled.value = false
  }
  if (formData.name) {
    formRef.value?.validateField('name').catch(() => {})
  }
  if (formData.value) {
    formRef.value?.validateField('value').catch(() => {})
  }
}

const rules = computed<FormRules<DnsRecordData>>(() => ({
  name: [
    ...(formData.type === 'NS'
      ? [{ required: true, message: t('domain.manage.validate.nsNameRequired'), trigger: 'blur' as const }]
      : []),
    { validator: validateName, trigger: 'blur' }
  ],
  type: [{ required: true, message: t('domain.manage.form.selectType'), trigger: 'change' }],
  line: [{ required: true, message: t('domain.manage.form.selectLine'), trigger: 'change' }],
  value: [
    { required: true, message: t('domain.manage.form.inputValue'), trigger: 'blur' },
    { validator: validateValue, trigger: 'blur' }
  ],
  ttl: [{ required: true, message: t('domain.manage.form.selectTTL'), trigger: 'change' }]
}))

const getLineText = (line: string) => {
  if (isPowerDns.value && !geoLineLabelReady.value) {
    return line
  }
  if (isPowerDns.value) {
    return getGeoLineShortLabel(line, locale.value)
  }
  const map: Record<string, string> = {
    'default': t('domain.manage.lines.default'),
    'oversea': t('domain.manage.lines.oversea'),
    'internal': t('domain.manage.lines.internal'),
    'telecom': t('domain.manage.lines.telecom'),
    'unicom': t('domain.manage.lines.unicom'),
    'mobile': t('domain.manage.lines.mobile')
  }
  if (locale.value === 'zh-CN') {
    return map[line] || translateTencentCloudDnsLine(line)
  }
  return map[line] || line
}

const getTTLText = (ttl: number) => {
  const map: Record<number, string> = {
    1: '1s',
    60: '60s',
    300: '300s',
    600: t('domain.manage.ttl.min10'),
    1800: t('domain.manage.ttl.min30'),
    3600: t('domain.manage.ttl.hour1'),
    86400: t('domain.manage.ttl.day1')
  }
  return map[ttl] || `${ttl}s`
}

const loadPowerDnsLineOptions = async () => {
  if (!isPowerDns.value) {
    return
  }
  try {
    const catalog = await getGeoLineCatalog()
    await ensureGeoLineLabelMap(catalog)
    powerDnsLineOptions.value = flattenGeoLineOptions(catalog, locale.value)
  } catch (error) {
    console.error('Failed to load geo line catalog', error)
  }
}

const getLineTooltip = (line: string) => {
  if (!isPowerDns.value || !shouldShowGeoLineTooltip(line, locale.value)) {
    return ''
  }
  return getGeoLineFullLabel(line, locale.value)
}

watch(() => formData.type, (type) => {
  if (isPowerDns.value && isLineRoutingDisabledType(type)) {
    formData.line = 'default'
  }
  if (type === 'NS' && recordMode.value === 'set') {
    recordMode.value = 'single'
    healthCheckEnabled.value = false
  }
})

watch(locale, () => {
  loadPowerDnsLineOptions()
})

const fetchDomainInfo = async () => {
  if (!domainId) return
  try {
    const res = await getDomainDetail(domainId, domainType.value)
    domainInfo.value = res
    await loadPowerDnsLineOptions()
    if (!lineOptions.value.some(item => item.value === formData.line)) {
      formData.line = lineOptions.value[0]?.value || 'default'
    }
    if (Number(formData.ttl) < minTtl.value || Number(formData.ttl) > maxTtl.value) {
      formData.ttl = Number(domainInfo.value.providerDefaultTtl || minTtl.value)
    }
    if (!lineOptions.value.some(item => item.value === batchLine.value)) {
      batchLine.value = lineOptions.value[0]?.value || 'default'
    }
    if (Number(batchTtl.value) < minTtl.value || Number(batchTtl.value) > maxTtl.value) {
      batchTtl.value = Number(domainInfo.value.providerDefaultTtl || minTtl.value)
    }
  } catch (error) {
    console.error('Failed to fetch domain details', error)
    ElMessage.error(t('domain.manage.msg.domainFail'))
  }
}

const fetchRestriction = async () => {
  try {
    const profile = await getUserProfile()
    dnsRestricted.value = profile.restrictModifyDns === 1 || profile.restrictAddDeleteDns === 1
  } catch (error) {
    console.error('Failed to fetch restriction info', error)
    dnsRestricted.value = false
  }
}

const fetchPublicConfig = async () => {
  try {
    const config = await getPublicConfig()
    const limit = Number(config.subdomain_dns_record_limit)
    dnsRecordLimit.value = Number.isFinite(limit) && limit > 0 ? limit : 100
  } catch (error) {
    console.error('Failed to fetch public config', error)
    dnsRecordLimit.value = 100
  }
}

const fetchList = async (append = false) => {
  if (!domainId) return
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const res = await getDnsList(queryParams)
    const nextList = Array.isArray(res.list) ? res.list : []
    dnsList.value = append ? [...dnsList.value, ...nextList] : nextList
    total.value = Number(res.total)
    await nextTick()
    if (!append) {
      selectedRows.value = []
      tableRef.value?.clearSelection()
    }
  } catch (error) {
    console.error('Failed to fetch DNS records', error)
    ElMessage.error(t('domain.manage.msg.fetchFail'))
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const handleSelectionChange = (rows: DnsRecordItem[]) => {
  selectedRows.value = rows
}

const handleBatchSetStatus = async (status: number) => {
  if (!domainId || selectedIds.value.length === 0) return
  if (batchLoading.value) return

  batchAction.value = status === 1 ? 'enable' : 'pause'
  batchLoading.value = true

  try {
    await ElMessageBox.confirm(
      status === 1 ? t('domain.manage.batch.confirmEnable') : t('domain.manage.batch.confirmPause'),
      t('common.tip'),
      {
        type: 'warning',
        confirmButtonText: t('domain.manage.dialog.confirm'),
        cancelButtonText: t('domain.manage.dialog.cancel')
      }
    )

    await batchSetDnsStatus(String(domainId), selectedIds.value, status, domainType.value)
    ElMessage.success(status === 1 ? t('domain.manage.status.enableSuccess') : t('domain.manage.status.disableSuccess'))
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('domain.manage.status.fail'))
    }
  } finally {
    batchLoading.value = false
    batchAction.value = null
  }
}

const handleBatchUpdateTtl = async () => {
  if (!domainId || selectedIds.value.length === 0) return
  if (batchLoading.value) return

  batchAction.value = 'ttl'
  batchLoading.value = true

  try {
    await ElMessageBox.confirm(
      t('domain.manage.batch.confirmTtl'),
      t('common.tip'),
      {
        type: 'warning',
        confirmButtonText: t('domain.manage.dialog.confirm'),
        cancelButtonText: t('domain.manage.dialog.cancel')
      }
    )

    await batchUpdateDnsTtl(String(domainId), selectedIds.value, Number(batchTtl.value), domainType.value)
    ttlDialogVisible.value = false
    ElMessage.success(t('domain.manage.batch.success'))
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('domain.manage.status.fail'))
    }
  } finally {
    batchLoading.value = false
    batchAction.value = null
  }
}

const handleBatchUpdateLine = async () => {
  if (!domainId || selectedIds.value.length === 0) return
  if (batchLoading.value) return

  batchAction.value = 'line'
  batchLoading.value = true

  try {
    await ElMessageBox.confirm(
      t('domain.manage.batch.confirmLine'),
      t('common.tip'),
      {
        type: 'warning',
        confirmButtonText: t('domain.manage.dialog.confirm'),
        cancelButtonText: t('domain.manage.dialog.cancel')
      }
    )

    await batchUpdateDnsLine(String(domainId), selectedIds.value, String(batchLine.value), domainType.value)
    lineDialogVisible.value = false
    ElMessage.success(t('domain.manage.batch.success'))
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('domain.manage.status.fail'))
    }
  } finally {
    batchLoading.value = false
    batchAction.value = null
  }
}

const handleBatchDelete = async () => {
  if (!domainId || selectedIds.value.length === 0) return
  if (batchLoading.value) return

  batchAction.value = 'delete'
  batchLoading.value = true

  try {
    await ElMessageBox.confirm(
      t('domain.manage.batch.confirmDelete'),
      t('common.tip'),
      {
        type: 'warning',
        confirmButtonText: t('domain.manage.dialog.confirm'),
        cancelButtonText: t('domain.manage.dialog.cancel')
      }
    )

    await batchDeleteDnsRecords(String(domainId), selectedIds.value, domainType.value)
    ElMessage.success(t('domain.manage.msg.deleteSuccess'))
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('domain.manage.msg.deleteFail'))
    }
  } finally {
    batchLoading.value = false
    batchAction.value = null
  }
}

onMounted(async () => {
  updateIsMobile()
  window.addEventListener('resize', updateIsMobile)
  fetchPublicConfig()
  fetchRestriction()
  await fetchDomainInfo()
  fetchList()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateIsMobile)
})

const handlePaginationChange = () => {
  fetchList()
}

const handleLoadMore = () => {
  if (!hasMore.value || loadingMore.value) return
  queryParams.page += 1
  fetchList(true)
}

const handleSearch = () => {
  queryParams.page = 1
  fetchList()
}

const handleReset = () => {
  queryParams.type = ''
  queryParams.line = ''
  queryParams.status = undefined
  queryParams.keyword = ''
  queryParams.page = 1
  fetchList()
}

const handleAdd = () => {
  if (!canAddRecord.value) {
    if (dnsRecordLimitReached.value) {
      ElMessage.warning(t('domain.manage.msg.recordLimitReached'))
    }
    return
  }
  dialogType.value = 'add'
  editingId.value = null
  formData.name = ''
  formData.type = 'A'
  formData.value = ''
  formData.line = lineOptions.value[0]?.value || 'default'
  formData.ttl = Number(domainInfo.value.providerDefaultTtl || minTtl.value)
  formData.priority = 10
  formData.remark = ''
  recordMode.value = 'single'
  loadBalance.value = 'default'
  healthCheckEnabled.value = false
  healthCheckPort.value = 443
  dialogVisible.value = true
}

const handleEdit = (row: DnsRecordItem) => {
  dialogType.value = 'edit'
  editingId.value = row.id
  // 存储原始记录用于比较
  originalRecord.value = { ...row }
  formData.name = row.name
  formData.type = row.type
  formData.value = row.recordSet ? formatRecordSetValueForEdit(row.value) : row.value
  formData.line = row.type === 'NS' || isLineRoutingDisabledType(row.type) ? 'default' : row.line
  formData.ttl = row.ttl
  formData.priority = row.priority || 10
  formData.remark = row.remark || ''
  recordMode.value = row.recordSet && row.type !== 'NS' ? 'set' : 'single'
  loadBalance.value = normalizeLoadBalanceMode(row.loadBalance)
  healthCheckEnabled.value = !!row.healthCheckEnabled
  healthCheckPort.value = row.healthCheckPort || 443
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      const isEdit = dialogType.value === 'edit'
      const original = originalRecord.value
      const dnsFieldsChanged = isEdit && original ? (
        formData.name !== original.name ||
        formData.type !== original.type ||
        formData.value !== (original.recordSet ? formatRecordSetValueForEdit(original.value) : original.value) ||
        formData.line !== original.line ||
        formData.ttl !== original.ttl ||
        (formData.priority || 10) !== (original.priority || 10) ||
        recordMode.value !== (original.recordSet ? 'set' : 'single') ||
        (recordMode.value === 'set' && loadBalance.value !== normalizeLoadBalanceMode(original.loadBalance)) ||
        (recordMode.value === 'set' && healthCheckEnabled.value !== !!original.healthCheckEnabled) ||
        (recordMode.value === 'set' && healthCheckEnabled.value && healthCheckPort.value !== (original.healthCheckPort || 443))
      ) : false

      if (formData.type === 'DS' && (!isEdit || dnsFieldsChanged)) {
        const confirmed = await confirmDsRecordSubmit(
          () => checkDsNsDelegation(formData.domainId, formData.name, domainType.value),
          {
            title: t('domain.manage.dsConfirm.title'),
            noNs: t('domain.manage.dsConfirm.noNs'),
            hasNs: t('domain.manage.dsConfirm.hasNs'),
            confirmAdd: t('domain.manage.dsConfirm.confirmAdd'),
            confirmEdit: t('domain.manage.dsConfirm.confirmEdit'),
            cancel: t('domain.manage.dsConfirm.cancel')
          },
          isEdit
        )
        if (!confirmed) return
      }

      submitting.value = true
      try {
        if (recordMode.value === 'set' && healthCheckEnabled.value && supportsRecordSetHealthCheck(formData.type)) {
          if (!healthCheckPort.value || healthCheckPort.value < 1 || healthCheckPort.value > 65535) {
            ElMessage.error(t('domain.manage.validate.healthCheckPortInvalid'))
            return
          }
        }
        const payload: DnsRecordData = {
          ...formData,
          domainType: domainType.value,
          recordMode: recordMode.value === 'set' ? 1 : 0,
          loadBalance: recordMode.value === 'set' ? loadBalance.value : undefined,
          healthCheckEnabled: recordMode.value === 'set' && healthCheckEnabled.value ? 1 : 0,
          healthCheckPort: recordMode.value === 'set' && healthCheckEnabled.value ? healthCheckPort.value : undefined
        }
        if (dialogType.value === 'add') {
          await addDnsRecord(payload)
          ElMessage.success(t('domain.manage.msg.addSuccess'))
        } else {
          // 编辑模式：检测变更
          if (!original) {
            ElMessage.error('原始记录不存在')
            return
          }
          
          // 检查备注是否变更
          const remarkChanged = (formData.remark || '') !== (original.remark || '')
          
          if (!dnsFieldsChanged && !remarkChanged) {
            // 无任何变更，直接关闭
            ElMessage.info(t('domain.manage.msg.noChanges'))
            dialogVisible.value = false
            return
          }
          
          if (dnsFieldsChanged) {
            // DNS字段有变更，调用完整更新API
            await updateDnsRecord(editingId.value!, payload)
            ElMessage.success(t('domain.manage.msg.editSuccess'))
          } else if (remarkChanged) {
            // 仅备注变更，调用备注更新API
            await updateDnsRemark(editingId.value!, formData.remark || '', domainType.value)
            ElMessage.success(t('domain.manage.msg.remarkUpdateSuccess'))
          }
        }
        dialogVisible.value = false
        fetchList()
      } catch (error) {
        ElMessage.error(dialogType.value === 'add' ? t('domain.manage.msg.addFail') : t('domain.manage.msg.editFail'))
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleDelete = (row: DnsRecordItem) => {
  ElMessageBox.confirm(t('domain.manage.deleteConfirm'), t('common.tips'), {
    type: 'warning',
    confirmButtonText: t('domain.manage.dialog.confirm'),
    cancelButtonText: t('domain.manage.dialog.cancel')
  }).then(async () => {
    try {
      await deleteDnsRecord(row.id, domainType.value)
      ElMessage.success(t('domain.manage.msg.deleteSuccess'))
      fetchList()
    } catch (error) {
      ElMessage.error(t('domain.manage.msg.deleteFail'))
    }
  }).catch(() => {})
}

const handleDialogDelete = () => {
  if (!originalRecord.value) return
  ElMessageBox.confirm(t('domain.manage.deleteConfirm'), t('common.tips'), {
    type: 'warning',
    confirmButtonText: t('domain.manage.dialog.confirm'),
    cancelButtonText: t('domain.manage.dialog.cancel')
  }).then(async () => {
    try {
      isDeleting.value = true
      await deleteDnsRecord(originalRecord.value!.id, domainType.value)
      ElMessage.success(t('domain.manage.msg.deleteSuccess'))
      dialogVisible.value = false
      fetchList()
    } catch (error) {
      ElMessage.error(t('domain.manage.msg.deleteFail'))
    } finally {
      isDeleting.value = false
    }
  }).catch(() => {})
}

const handleStatusChange = async (val: string | number | boolean, row: DnsRecordItem) => {
  const status = Number(val)
  const previousStatus = row.status
  row.loading = true
  try {
    await setDnsStatus(row.id, status, domainType.value)
    row.status = status
    ElMessage.success(status === 1 ? t('domain.manage.status.enableSuccess') : t('domain.manage.status.disableSuccess'))
  } catch (error) {
    row.status = previousStatus
    ElMessage.error(t('domain.manage.status.fail'))
  } finally {
    row.loading = false
  }
}

const handleStatusToggleConfirm = async (row: DnsRecordItem) => {
  const nextStatus = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    nextStatus === 1 ? t('domain.manage.status.enableConfirm') : t('domain.manage.status.disableConfirm'),
    t('common.tips'),
    {
      type: 'warning',
      confirmButtonText: t('domain.manage.dialog.confirm'),
      cancelButtonText: t('domain.manage.dialog.cancel')
    }
  )
  await handleStatusChange(nextStatus, row)
}
</script>

<style scoped>
/* .domain-manage-card {
  min-height: calc(100vh - 140px);
} */

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.header-right {
  flex-shrink: 0;
}

.add-button-wrapper {
  display: inline-flex;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
}

.manage-title {
  display: inline-flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.manage-title-prefix {
  flex-shrink: 0;
}

.manage-title-domain {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: bold;
  color: #3598ff;
  font-family: 'titleB';
}

.manage-title-domain.domain-name-advanced {
  color: #FE576D;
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

.mobile-pagination {
  display: none;
}

.ml-10 { margin-left: 10px; }
.mr-1 { margin-right: 4px; }
.mb-10 { margin-bottom: 10px; }
.mb-20 { margin-bottom: 20px; }

.desktop-list-empty,
.mobile-list-empty {
  padding: 24px 0;
}

.blue-alert {
  background-color: #ecf5ff;
  border: 1px solid #d9ecff;
}

.blue-alert :deep(.el-alert__title) {
  color: #409eff;
}

.blue-alert :deep(.el-alert__icon) {
  color: #409eff;
}

.table-footer {
  margin-top: 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.table-footer-pagination {
  order: 1;
}

.table-footer-batch {
  order: 0;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  text-align: left;
  margin-left: 5px;
}

.ttl-input {
  width: 100%;
  max-width: 170px;
}

.ttl-warning {
  color: #e6a23c;
}

.form-tip-danger {
  color: #f56c6c;
}

.info-flex {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  align-items: center;
}

.info-item {
  display: flex;
  align-items: center;
  font-size: 14px;
}

.info-item .label {
  color: #909399;
  margin-right: 8px;
}

.info-item .value {
  color: #303133;
  font-weight: 500;
}

.renew-action {
  margin-left: auto;
}

.v-middle {
  vertical-align: middle;
  margin-bottom: 2px;
}

.text-gray {
  color: #606266;
  font-size: 13px;
}

.mobile-dns-list {
  display: none;
}

.mobile-dns-item {
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 12px;
  background: var(--el-bg-color);
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.04);
}

.mobile-dns-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 12px;
}

.mobile-dns-meta {
  min-width: 0;
  flex: 1;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.mobile-dns-meta-text {
  font-size: 13px;
  color: #606266;
}

.mobile-dns-meta-divider {
  color: #c0c4cc;
}

.mobile-dns-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 14px;
}

.mobile-dns-content-row {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.mobile-dns-label {
  flex-shrink: 0;
  font-size: 13px;
  color: #909399;
}

.mobile-dns-value {
  min-width: 0;
  flex: 1;
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: left;
}

.mobile-dns-actions {
  display: flex;
  justify-content: space-between;
  gap: 10px;
}

.mobile-dns-actions .el-button {
  flex: 1;
  margin-left: 0;
}

.record-set-type {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: default;
}

.record-set-type-label {
  color: #3598ff;
  font-weight: 500;
}

.record-set-icon {
  color: #3598ff;
  font-size: 14px;
}

@media (max-width: 600px) {
  .card-header {
    flex-wrap: wrap;
    gap: 12px;
  }

  .header-left {
    flex: 1;
    min-width: 0;
  }

  .header-right {
    width: 100%;
    display: flex;
    flex-direction: column;
  }

  .manage-title {
    width: 100%;
  }

  .manage-title-prefix {
    display: none;
  }

  .desktop-dns-table {
    display: none;
  }

  .mobile-dns-list {
    display: block;
  }

  .table-footer-batch {
    display: none;
  }

  .table-footer {
    display: none;
  }

  .mobile-pagination {
    display: flex;
    justify-content: center;
  }

  .pagination-container {
    justify-content: center;
  }

  .pagination-container :deep(.el-pagination) {
    justify-content: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .add-button-wrapper {
    display: flex;
    flex-direction: column;
  }

  .dns-filter {
    display: flex;
    flex-wrap: wrap;
  }

  .dns-filter .el-form-item {
    margin-right: 0;
    width: 100%;
    margin-bottom: 12px;
    padding: 0 8px;
  }

  .dns-filter :deep(.el-form-item__content) {
    flex: 1;
    min-width: 0;
  }

  .dns-filter .el-select,
  .dns-filter .el-input {
    width: 100% !important;
  }

  .dns-filter-actions :deep(.el-form-item__content) {
    justify-content: center;
    margin-top: 4px;
  }
}

.table-footer-batch .el-button+.el-button {
  margin-left: 1px;
}

.line-cell-text {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

</style>

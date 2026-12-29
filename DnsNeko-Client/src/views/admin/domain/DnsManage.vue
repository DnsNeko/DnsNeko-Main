<template>
  <el-card shadow="never" class="domain-manage-card">
    <template #header>
      <div class="card-header">
        <div class="header-left">
          <el-button link @click="router.back()">
            <el-icon><ArrowLeft /></el-icon> 返回
          </el-button>
          <span class="ml-10" :class="{ 'domain-name-advanced': isAdvancedDomain(domainInfo?.registerTier) }">DNS管理 - {{ domainInfo?.fullDomain }}</span>
        </div>
        <div class="header-right">
          <el-button type="primary" @click="handleAdd" :disabled="!operationAllowed">
            <el-icon class="mr-1"><Plus /></el-icon>添加记录
          </el-button>
        </div>
      </div>
    </template>

    <!-- Admin Alerts -->
    <el-alert
      v-if="!isExternalDomain && domainInfo?.expired"
      :title="domainInfo?.expiredNotice || '该域名已到期，解析已暂停！将在保留期结束后彻底注销！要继续使用，请及时续期！'"
      type="error"
      show-icon
      :closable="false"
      class="mb-10"
    />

    <el-alert
      v-if="isExternalDomain"
      type="warning"
      show-icon
      :closable="false"
      class="mb-20"
    >
      <template #title>
        该外部域名状态：<span :class="getStatusClass(domainInfo?.status)">{{ getDomainStatusText(domainInfo?.status) }}</span>，
        NS 状态：<span :class="getExternalNsStatusClass(domainInfo?.nsStatus)">{{ getExternalNsStatusText(domainInfo?.nsStatus) }}</span>。
      </template>
    </el-alert>

    <el-alert
      v-else
      type="warning"
      show-icon
      :closable="false"
      class="mb-20"
    >
      <template #title>
        该子域名状态：<span :class="getStatusClass(domainInfo?.status)">{{ getDomainStatusText(domainInfo?.status) }}</span>。
        所属根域名状态：<template v-if="domainInfo">
          <span :class="getBaseRootStatusClass(domainInfo?.rootStatus)">{{ getBaseRootStatusText(domainInfo?.rootStatus) }}</span><template v-if="getSpecialRootStatuses(domainInfo?.allowOperation, domainInfo?.allowRegister).length > 0">，<span class="text-warning">{{ getSpecialRootStatuses(domainInfo?.allowOperation, domainInfo?.allowRegister).join('，') }}</span></template>
        </template>。
      </template>
    </el-alert>

    <!-- Subdomain Notice -->
    <el-alert
      v-if="domainInfo?.notice"
      :title="(isExternalDomain ? '域名提示：' : '子域名提示：') + domainInfo.notice"
      type="info"
      show-icon
      :closable="false"
      class="mb-10 blue-alert"
    />

    <!-- Root Domain Notice -->
    <el-alert
      v-if="!isExternalDomain && domainInfo?.rootNotice"
      :title="'根域名公告：' + domainInfo.rootNotice"
      type="info"
      show-icon
      :closable="false"
      class="mb-20 blue-alert"
    />

    <el-form class="dns-filter" inline>
      <el-form-item label="记录类型">
        <el-select v-model="queryParams.type" clearable placeholder="请选择" style="width: 120px">
          <el-option label="全部" value="" />
          <el-option v-for="item in dnsTypeOptions" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>

      <el-form-item label="线路">
        <GeoLineSelect
          v-if="isPowerDns"
          v-model="queryParams.line"
          api-scope="admin"
          clearable
          locale="zh-CN"
          width="140px"
          placeholder="请选择"
        />
        <el-select v-else v-model="queryParams.line" clearable placeholder="请选择" style="width: 140px">
          <el-option label="全部" value="" />
          <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>

      <el-form-item label="状态">
        <el-select v-model="queryParams.status" clearable placeholder="请选择" style="width: 120px">
          <el-option label="启用" :value="1" />
          <el-option label="暂停" :value="0" />
        </el-select>
      </el-form-item>

      <el-form-item label="关键字">
        <el-input v-model="queryParams.keyword" clearable placeholder="主机记录/记录值" style="width: 220px" @keyup.enter="handleSearch" />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- Table -->
    <el-table v-loading="loading" :data="dnsList" style="width: 100%" ref="tableRef" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" />
      <el-table-column prop="name" label="主机记录" width="180" show-overflow-tooltip />
      <el-table-column prop="type" label="记录类型" width="130">
        <template #default="scope">
          <template v-if="scope.row.recordSet">
            <el-tooltip :content="`${scope.row.type} 记录集`" placement="top">
              <span class="record-set-type">
                <span class="record-set-type-label">{{ scope.row.type }}</span>
                <el-icon class="record-set-icon"><Files /></el-icon>
              </span>
            </el-tooltip>
          </template>
          <span v-else>{{ scope.row.type }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="value" label="记录值" min-width="200" show-overflow-tooltip />
      <el-table-column prop="line" label="线路" width="150">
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
      <el-table-column prop="ttl" label="TTL" width="100" show-overflow-tooltip>
        <template #default="scope">
          {{ getTTLText(scope.row.ttl) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="scope">
          <el-switch
            v-model="scope.row.status"
            :active-value="1"
            :inactive-value="0"
            :loading="scope.row.loading"
            :disabled="!operationAllowed"
            @change="(val: string | number | boolean) => handleStatusChange(val, scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" width="150" show-overflow-tooltip />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleEdit(scope.row)" :disabled="!operationAllowed">编辑</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)" :disabled="!operationAllowed">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="table-footer">
      <div class="table-footer-pagination">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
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
          批量暂停
        </el-button>
        <el-button
          type="success"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'enable' && batchLoading"
          @click="handleBatchSetStatus(1)"
        >
          批量启用
        </el-button>
        <el-button
          type="primary"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'ttl' && batchLoading"
          @click="ttlDialogVisible = true"
        >
          批量修改TTL
        </el-button>
        <el-button
          type="primary"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'line' && batchLoading"
          @click="lineDialogVisible = true"
        >
          批量修改线路
        </el-button>
        <el-button
          type="danger"
          :disabled="!operationAllowed || selectedIds.length === 0 || batchLoading"
          :loading="batchAction === 'delete' && batchLoading"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>
      </div>
    </div>

    <!-- Edit/Add Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? '添加解析记录' : '编辑解析记录'"
      width="500px"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-width="100px"
      >
        <el-form-item v-if="isPowerDns" label="记录模式">
          <el-segmented v-model="recordMode" :options="recordModeOptions" @change="handleRecordModeChange" />
          <div class="form-tip">
            {{ recordMode === 'single' ? '常规解析，一条记录一个值' : '一条记录多值，支持智能解析' }}
          </div>
        </el-form-item>
        <el-form-item v-if="isPowerDns && recordMode === 'set'" label="负载均衡">
          <el-radio-group v-model="loadBalance">
            <el-radio value="default">默认</el-radio>
            <el-radio value="random">随机轮询</el-radio>
            <el-radio value="hashed">固定轮询</el-radio>
          </el-radio-group>
          <div class="form-tip">{{ loadBalanceTip }}</div>
        </el-form-item>
        <el-form-item label="主机记录" prop="name" :required="formData.type === 'NS'">
          <el-input v-model="formData.name" :placeholder="namePlaceholder" />
          <div class="form-tip">
            {{ nameTip }}
          </div>
        </el-form-item>
        <el-form-item label="记录类型" prop="type">
          <el-select v-model="formData.type" placeholder="请选择" @change="handleTypeChange">
            <el-option v-for="item in dialogDnsTypeOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <div v-if="typeDescription" class="form-tip" :class="{ 'form-tip-danger': isAliasTypeDescWarning(formData.type) }">{{ typeDescription }}</div>
        </el-form-item>
        <el-form-item label="记录值" prop="value" required>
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
            每行一条记录值，或用英文逗号分隔；记录集至少需要两条记录值
          </div>
          <div v-if="valueTip" class="form-tip">
            {{ valueTip }}
          </div>
          <div v-if="dnameOverrideTip" class="form-tip ttl-warning">
            {{ dnameOverrideTip }}
          </div>
        </el-form-item>
        <el-form-item
          v-if="isPowerDns && recordMode === 'set' && supportsRecordSetHealthCheck(formData.type)"
          label="健康检查"
        >
          <el-switch v-model="healthCheckEnabled" />
          <div class="form-tip ttl-warning">仅响应可连通 IP，可能有延迟！可能不准确！</div>
        </el-form-item>
        <el-form-item
          v-if="isPowerDns && recordMode === 'set' && healthCheckEnabled && supportsRecordSetHealthCheck(formData.type)"
          label="检查端口"
          prop="healthCheckPort"
        >
          <el-input-number v-model="healthCheckPort" :min="1" :max="65535" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">开启健康检查后需配置 TCP 检测端口，例如 443</div>
        </el-form-item>
        <el-form-item label="解析线路" prop="line">
          <template v-if="isPowerDns && isLineRoutingDisabledType(formData.type)">
            <el-select v-model="formData.line" disabled placeholder="请选择">
              <el-option label="默认" value="default" />
            </el-select>
            <div class="form-tip">所选类型暂不支持线路分流</div>
          </template>
          <GeoLineSelect
            v-else-if="isPowerDns"
            v-model="formData.line"
            api-scope="admin"
            locale="zh-CN"
            placeholder="请选择"
          />
          <el-select v-else v-model="formData.line" placeholder="请选择">
            <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="TTL" prop="ttl">
          <el-input-number v-model="formData.ttl" :min="minTtl" :max="maxTtl" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">请输入 {{ minTtl }} 到 {{ maxTtl }} 秒之间的整数值</div>
          <div v-if="Number(formData.ttl) > 86400" class="form-tip ttl-warning">TTL 超过一天，过大的 TTL 可能导致后续更改 DNS 记录无法及时更新。</div>
        </el-form-item>
        <el-form-item label="MX优先级" prop="priority" v-if="formData.type === 'MX' && recordMode !== 'set'">
          <el-input-number v-model="formData.priority" :min="1" :max="50" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="formData.remark" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="ttlDialogVisible" title="批量修改TTL" width="420px">
      <el-form label-width="100px">
        <el-form-item label="TTL">
          <el-input-number v-model="batchTtl" :min="minTtl" :max="maxTtl" :step="1" step-strictly class="ttl-input" />
          <div class="form-tip">请输入 {{ minTtl }} 到 {{ maxTtl }} 秒之间的整数值</div>
          <div v-if="Number(batchTtl) > 86400" class="form-tip ttl-warning">TTL 超过一天，过大的 TTL 可能导致后续更改 DNS 记录无法及时更新。</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button :disabled="batchLoading" @click="ttlDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="batchAction === 'ttl' && batchLoading" :disabled="batchLoading" @click="handleBatchUpdateTtl">确定</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="lineDialogVisible" title="批量修改线路" width="420px">
      <el-form label-width="100px">
        <el-form-item label="线路">
          <GeoLineSelect
            v-if="showPowerDnsGeoLineBatch"
            v-model="batchLine"
            api-scope="admin"
            locale="zh-CN"
            placeholder="请选择"
          />
          <el-select v-else v-model="batchLine" placeholder="请选择" style="width: 100%">
            <el-option v-for="item in lineOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button :disabled="batchLoading" @click="lineDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="batchAction === 'line' && batchLoading" :disabled="batchLoading" @click="handleBatchUpdateLine">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Plus, Files } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type TableInstance } from 'element-plus'
import { getDnsList, addDnsRecord, updateDnsRecord, updateDnsRemark, deleteDnsRecord, setDnsStatus, batchSetDnsStatus, batchUpdateDnsTtl, batchUpdateDnsLine, batchDeleteDnsRecords, checkDsNsDelegation, type DnsRecord, type DnsListParams, type DnsRecordData } from '@/api/admin-domain-dns'
import { getSubdomainDetail } from '@/api/admin-domain'
import { getAdminExternalDomainDetail } from '@/api/admin-external-domain'
import { translateTencentCloudDnsLine } from '@/utils/dns-line'
import { ensureGeoLineLabelMap, geoLineLabelReady, getGeoLineShortLabel, getGeoLineFullLabel, shouldShowGeoLineTooltip, flattenGeoLineOptions } from '@/utils/dns-geo-line'
import { getGeoLineCatalog } from '@/api/geo-line'
import GeoLineSelect from '@/components/GeoLineSelect.vue'
import { confirmDsRecordSubmit } from '@/utils/confirm-ds-record'
import { isAdvancedDomain } from '@/utils/domain-tier'
import {
  getDnsTypeOptions,
  getTypeDescription,
  getValuePlaceholder,
  getValueTip,
  isAliasTypeDescWarning,
  isDnsValueTextareaType,
  isPowerDnsProvider,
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

const POWERDNS_TYPE_DESC: Partial<Record<DnsRecordType, string>> = {
  LOC: '地理位置记录，用于标注主机或网络的物理位置',
  HINFO: '主机信息记录，描述 CPU 类型与操作系统',
  RP: '负责人记录，指向域名管理联系人与相关 TXT 位置',
  SSHFP: 'SSH 公钥指纹，用于 SSH 连接时的主机密钥验证',
  TLSA: 'TLSA 证书关联，用于 DANE 验证 TLS/SSL 证书',
  DS: '委派签名者记录，用于子域委派点的 DNSSEC 链验证',
  OPENPGPKEY: 'OpenPGP 公钥记录，用于邮件端到端加密密钥发现',
  CERT: '证书存储记录，用于存放 PKIX 或其他格式证书',
  NAPTR: '命名 authority 指针，常用于 SIP/VoIP 等服务发现',
  AFSDB: 'AFS 数据库记录，用于 Andrew File System 服务定位',
  DNAME: '非终端别名，将整棵子域重定向到另一域名（类似 CNAME 但作用于子树）',
  ALIAS: '启用 DNSSEC 的域名 ALIAS 记录不会生效，请使用 E-ALIAS ！站内注册域名默认启用 DNSSEC ！',
  'E-ALIAS': '扩展别名，通过 LUA 记录动态指向目标域名的 IP，支持 DNSSEC 实时签名',
  PTR: '指针记录，将反向解析域名指向 Canonical 主机名'
}

const POWERDNS_VALUE_PLACEHOLDER: Partial<Record<DnsRecordType, string>> = {
  LOC: '例如 52 22 23.000 N 4 53 32.000 E -2.00m 0.01m 1m 10000m',
  HINFO: '例如 "INTEL-386" "Windows"',
  RP: '例如 admin.example.com info.example.com',
  SSHFP: '例如 1 1 1234567890abcdef1234567890abcdef12345678',
  TLSA: '例如 3 1 1 abcdef1234567890abcdef1234567890abcdef1234567890abcdef1234567890',
  DS: '例如 2371 13 2 2BB183AF5F2255217718951C27FAB37655044F1E67C1486474A08349DB786561',
  OPENPGPKEY: '例如 mQINBF...Base64公钥...',
  CERT: '例如 0 0 3 MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A...',
  NAPTR: '例如 100 10 "u" "E2U+sip" "!^.*$!sip:info@example.com!" .',
  AFSDB: '例如 1 afs.example.com',
  DNAME: '例如 target.example.com',
  ALIAS: '例如 target.example.com',
  'E-ALIAS': '例如 target.example.com',
  PTR: '例如 host.example.com'
}

const POWERDNS_VALUE_TIP: Partial<Record<DnsRecordType, string>> = {
  LOC: '格式：纬度(度 分 秒 N/S) 经度(度 分 秒 E/W) 海拔 尺寸 水平精度 垂直精度，单位 m',
  HINFO: '格式：两个引号字符串，分别表示 CPU 类型与操作系统',
  RP: '格式：mbox-dname txt-dname，两个域名以空格分隔',
  SSHFP: '格式：algorithm fp-type fingerprint，fingerprint 为十六进制',
  TLSA: '格式：usage selector matching-type certificate-data，certificate-data 为十六进制',
  DS: '格式：key-tag algorithm digest-type digest。digest-type 常用 1(SHA-1,40位)、2(SHA-256,64位)、4(SHA-384,96位) 十六进制字符',
  OPENPGPKEY: '格式：OpenPGP 公钥的 Base64 编码字符串',
  CERT: '格式：type key-tag algorithm certificate-data',
  NAPTR: '格式：order preference flags service regexp replacement，无 replacement 时用 .',
  AFSDB: '格式：subtype hostname，subtype 为 1（AFS 卷）或 2（DCE 认证）',
  DNAME: '记录值为目标域名，将当前主机及其子域名的解析重定向到目标域',
  ALIAS: '记录值为目标域名；同主机记录下 ALIAS 与 E-ALIAS 不可共存',
  'E-ALIAS': '记录值为目标域名，系统将定期解析其 A/AAAA 并同步至上游 LUA 记录',
  PTR: '记录值为 Canonical 域名，常用于反向 DNS 解析'
}

const DNAME_OVERRIDE_TIP = '注意：这会覆盖其下所有子级解析'

const DS_CONFIRM_MESSAGES = {
  title: 'DS 记录确认',
  noNs: '添加 DS 记录的域名层级下不存在 NS 记录，DS 记录实际不会生效！',
  hasNs: '请确保 DS 记录内容无误且下游 DNS 服务商处已配置 DNSSEC，否则可能导致解析异常！',
  confirmAdd: '继续添加',
  confirmEdit: '继续修改',
  cancel: '取消'
}

const ADMIN_VALIDATE_MESSAGES = {
  nsNameRequired: 'NS 记录主机记录不能为空',
  hostTooLong: '主机记录长度不能超过100个字符',
  noWildcard: '{type} 记录不支持泛解析主机记录',
  hostInvalid: '主机记录格式不正确',
  inputValue: '请输入记录值',
  valueTooLong: '记录值长度不能超过500个字符',
  aInvalid: 'A 记录值必须是有效的 IPv4 地址',
  aaaaInvalid: 'AAAA 记录值必须是有效的 IPv6 地址',
  domainInvalid: '{type} 记录值必须是有效域名',
  txtTooLong: 'TXT 记录值长度必须小于512个字符',
  txtInvalidChars: 'TXT 记录值包含非法字符',
  srvParts: 'SRV 记录值格式必须为：priority weight port target',
  srvNums: 'SRV 的 priority、weight、port 必须为 0-65535 的整数',
  srvTarget: 'SRV 的 target 必须是有效域名',
  caaParts: 'CAA 记录值格式必须为：flag tag value',
  caaFlag: 'CAA flag 必须为 0-255 的整数',
  caaTag: 'CAA tag 格式不正确',
  caaValue: 'CAA value 不能为空',
  locInvalid: 'LOC 记录值格式不正确，需包含纬度、经度、海拔及精度字段',
  hinfoInvalid: 'HINFO 记录值格式必须为两个引号字符串',
  rpInvalid: 'RP 记录值格式必须为：mbox-dname txt-dname',
  rpDomainInvalid: 'RP 记录的两个域名均须有效',
  sshfpInvalid: 'SSHFP 记录值格式必须为：algorithm fp-type fingerprint',
  sshfpRangeInvalid: 'SSHFP algorithm 与 fp-type 必须为 0-255 的整数',
  sshfpFingerprintInvalid: 'SSHFP fingerprint 必须为十六进制字符串',
  tlsaInvalid: 'TLSA 记录值格式必须为：usage selector matching-type certificate-data',
  tlsaRangeInvalid: 'TLSA usage、selector、matching-type 必须为 0-255 的整数',
  tlsaCertInvalid: 'TLSA certificate-data 必须为十六进制字符串',
  dsInvalid: 'DS 记录值格式必须为：key-tag algorithm digest-type digest',
  dsRangeInvalid: 'DS key-tag 必须为 0-65535 的整数，algorithm 与 digest-type 必须为 0-255 的整数',
  dsDigestInvalid: 'DS digest 必须为十六进制字符串',
  dsDigestLengthInvalid: 'DS digest 长度与 digest-type 不匹配（1=40、2=64、4=96 个十六进制字符）',
  openpgpkeyInvalid: 'OPENPGPKEY 记录值必须为有效的 Base64 编码公钥',
  certInvalid: 'CERT 记录值格式必须为：type key-tag algorithm certificate-data',
  certRangeInvalid: 'CERT 数值字段不符合规范',
  certDataInvalid: 'CERT certificate-data 不能为空',
  naptrInvalid: 'NAPTR 记录值格式不正确',
  naptrRangeInvalid: 'NAPTR order 与 preference 必须为 0-65535 的整数',
  naptrFieldsInvalid: 'NAPTR 记录须包含 flags、service、regexp、replacement 字段',
  afsdbInvalid: 'AFSDB 记录值格式必须为：subtype hostname，subtype 为 1 或 2',
  afsdbDomainInvalid: 'AFSDB hostname 必须是有效的域名',
  recordSetMinValues: '记录集至少需要两条记录值',
  recordSetMaxValues: '记录集最多支持100条记录值',
  recordSetMxFormat: 'MX 记录集值必须是「优先级 域名」格式',
  healthCheckPortInvalid: '请填写有效的健康检查端口（1-65535）'
}

const route = useRoute()
const router = useRouter()
const domainId = String(route.params.id)
const isExternalDomain = computed(() => route.query.type === 'external')
const dnsDomainType = computed(() => (isExternalDomain.value ? 'external' : 'internal') as 'internal' | 'external')

const domainInfo = ref<any>({})

interface LineOption {
  label: string
  value: string
}

const tableRef = ref<TableInstance>()
const selectedRows = ref<DnsRecord[]>([])
const selectedIds = computed(() => selectedRows.value.map(item => String(item.id)).filter(id => !!id))
const batchLoading = ref(false)
const batchAction = ref<'pause' | 'enable' | 'ttl' | 'line' | 'delete' | null>(null)
const ttlDialogVisible = ref(false)
const lineDialogVisible = ref(false)
const batchTtl = ref<number>(600)
const batchLine = ref<string>('default')
const loading = ref(false)
const dnsList = ref<DnsRecord[]>([])
const total = ref(0)

const queryParams = reactive<DnsListParams>({
  domainId: domainId,
  page: 1,
  size: 10,
  type: '',
  line: '',
  status: undefined,
  keyword: '',
  domainType: 'internal'
})

// Dialog
const dialogVisible = ref(false)
const dialogType = ref<'add' | 'edit'>('add')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const editingId = ref<string | null>(null)
const originalRecord = ref<DnsRecord | null>(null)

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

const operationAllowed = computed(() => {
  if (!domainInfo.value) return false
  if (isExternalDomain.value) return true
  if (domainInfo.value.rootStatus === 1) return false
  if (domainInfo.value.allowOperation === 0) return false
  return domainInfo.value.status === 1 || domainInfo.value.status === 2 || domainInfo.value.status === 3 || domainInfo.value.status === 4
})

const isPowerDns = computed(() => isPowerDnsProvider(domainInfo.value.dnsProvider))
const dnsTypeOptions = computed(() => getDnsTypeOptions(isPowerDns.value))
const recordMode = ref<'single' | 'set'>('single')
const loadBalance = ref<LoadBalanceMode>('default')
const healthCheckEnabled = ref(false)
const healthCheckPort = ref<number>(443)

const LOAD_BALANCE_TIPS: Record<LoadBalanceMode, string> = {
  default: '默认：响应所有值，客户端决策',
  random: '随机轮询：每次查询随机响应一个值',
  hashed: '固定轮询：每访问者固定分配一个值'
}

const loadBalanceTip = computed(() => LOAD_BALANCE_TIPS[loadBalance.value])
const recordModeOptions = [
  { label: '单记录', value: 'single' },
  { label: '记录集', value: 'set' }
]
const dialogDnsTypeOptions = computed(() => getDnsTypeOptions(isPowerDns.value, recordMode.value === 'set'))

const adminDnsTypeMessages = computed<DnsRecordTypeMessages>(() => ({
  typeDesc: POWERDNS_TYPE_DESC,
  valuePlaceholder: {
    A: '例如 1.2.3.4',
    AAAA: '例如 2408:4005:318:3100::1',
    MX: '例如 mail.example.com',
    NS: '例如 ns1.example.com',
    CNAME: '例如 target.example.com',
    TXT: '例如 v=spf1 include:example.com ~all',
    SRV: '例如 10 20 443 target.example.com',
    CAA: '例如 0 issue "letsencrypt.org"',
    ...POWERDNS_VALUE_PLACEHOLDER
  },
  valueTip: {
    SRV: '格式：priority weight port target，四段均以空格分隔，前三段为 0-65535，target 为域名',
    CAA: '格式：[flag] [tag] [value]，例如 0 issue "letsencrypt.org"',
    MX: 'MX 记录值必须是域名，优先级范围 0-65535',
    ...POWERDNS_VALUE_TIP
  },
  validate: ADMIN_VALIDATE_MESSAGES
}))

const namePlaceholder = computed(() => formData.type === 'SRV' ? '_sip._tcp 或留空表示 @' : '如 www, @, *')

const nameTip = computed(() => {
  if (formData.type === 'NS') return 'NS 记录主机记录不能为空，支持中文、日文等字符，允许下划线，不支持泛解析'
  if (formData.type === 'SRV') return 'SRV 主机记录可为空表示 @，支持中文、日文等字符，允许下划线和点，如 _sip._tcp，不支持泛解析'
  if (formData.type === 'TXT') return 'TXT 主机记录可为空表示 @，支持中文、日文等字符，允许下划线，不支持泛解析'
  if (formData.type === 'DS') return 'DS 记录用于子域委派点的 DNSSEC 验证，主机记录填写被委派子域名称（如 sub），不支持泛解析'
  return '填写 @ 表示直接解析主域名，填写 * 表示泛解析'
})

const typeDescription = computed(() => getTypeDescription(formData.type as DnsRecordType, adminDnsTypeMessages.value))

const valuePlaceholder = computed(() => getValuePlaceholder(formData.type as DnsRecordType, adminDnsTypeMessages.value))

const valueTip = computed(() => getValueTip(formData.type as DnsRecordType, adminDnsTypeMessages.value))

const useValueTextarea = computed(() => recordMode.value === 'set' || isDnsValueTextareaType(formData.type))

const dnameOverrideTip = computed(() => (formData.type === 'DNAME' ? DNAME_OVERRIDE_TIP : ''))

const validateName = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const error = validateDnsHostRecord(formData.type, value, adminDnsTypeMessages.value)
  if (error) {
    callback(new Error(error))
    return
  }
  callback()
}

const validateValue = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
  const error = recordMode.value === 'set'
    ? validateRecordSetValues(formData.type, value, adminDnsTypeMessages.value)
    : validateDnsRecordValue(formData.type, value, adminDnsTypeMessages.value)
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
      ? [{ required: true, message: 'NS 记录主机记录不能为空', trigger: 'blur' as const }]
      : []),
    { validator: validateName, trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择记录类型', trigger: 'change' }],
  line: [{ required: true, message: '请选择线路', trigger: 'change' }],
  value: [
    { required: true, message: '请输入记录值', trigger: 'blur' },
    { validator: validateValue, trigger: 'blur' }
  ],
  ttl: [{ required: true, message: '请选择TTL', trigger: 'change' }]
}))

const minTtl = computed(() => Number(domainInfo.value.providerMinTtl || domainInfo.value.providerDefaultTtl || 600))
const maxTtl = computed(() => Number(domainInfo.value.providerMaxTtl || 604800))

const defaultLineOptions: LineOption[] = [
  { label: '默认', value: 'default' },
  { label: '境外', value: 'oversea' },
  { label: '境内', value: 'internal' },
  { label: '电信', value: 'telecom' },
  { label: '联通', value: 'unicom' },
  { label: '移动', value: 'mobile' }
]

const powerDnsLineOptions = ref<LineOption[]>([{ label: '默认', value: 'default' }])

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

const getLineText = (line: string) => {
  if (isPowerDns.value && !geoLineLabelReady.value) {
    return line
  }
  if (isPowerDns.value) {
    return getGeoLineShortLabel(line, 'zh-CN')
  }
  const map: Record<string, string> = {
    'default': '默认',
    'oversea': '境外',
    'internal': '境内',
    'telecom': '电信',
    'unicom': '联通',
    'mobile': '移动'
  }
  return map[line] || translateTencentCloudDnsLine(line)
}

const getTTLText = (ttl: number) => {
  const map: Record<number, string> = {
    600: '10分钟',
    1800: '30分钟',
    3600: '1小时',
    86400: '1天'
  }
  return map[ttl] || `${ttl}秒`
}

const getStatusText = (status?: number) => {
  switch (status) {
    case 0: return '审核中'
    case 1: return '已注册'
    case 2: return '禁止操作'
    case 3: return '冻结'
    case 4: return '封禁'
    default: return '未知'
  }
}

const getDomainStatusText = (status?: number) => {
  if (isExternalDomain.value) {
    switch (status) {
      case 1: return '正常'
      case 2: return '禁止操作'
      case 3: return '冻结'
      case 4: return '封禁'
      default: return '未知'
    }
  }
  return getStatusText(status)
}

const getExternalNsStatusText = (nsStatus?: number) => {
  switch (nsStatus) {
    case 0: return 'NS异常'
    case 1: return 'NS正常'
    default: return '未知'
  }
}

const getExternalNsStatusClass = (nsStatus?: number) => {
  if (nsStatus === 1) return 'text-success'
  if (nsStatus === 0) return 'text-danger'
  return ''
}

const getStatusClass = (status?: number) => {
  switch (status) {
    case 1: return 'text-success'
    case 0: 
    case 2: return 'text-warning'
    case 3: 
    case 4: return 'text-danger'
    default: return ''
  }
}

const getBaseRootStatusText = (rootStatus?: number) => {
  return rootStatus === 0 ? '启用' : (rootStatus === 1 ? '停止' : '未知')
}

const getBaseRootStatusClass = (rootStatus?: number) => {
  if (rootStatus === 0) return 'text-success' // 正常=green
  if (rootStatus === 1) return 'text-danger' // 停用=red
  return ''
}

const getSpecialRootStatuses = (allowOperation?: number, allowRegister?: number) => {
  const specialStatuses = []
  if (allowOperation === 0) specialStatuses.push('禁止操作')
  if (allowRegister === 0) specialStatuses.push('禁止注册')
  return specialStatuses
}


const loadPowerDnsLineOptions = async () => {
  if (!isPowerDns.value) {
    return
  }
  try {
    const catalog = await getGeoLineCatalog(false, 'admin')
    await ensureGeoLineLabelMap(catalog, 'admin')
    powerDnsLineOptions.value = flattenGeoLineOptions(catalog, 'zh-CN')
  } catch (error) {
    console.error('Failed to load geo line catalog', error)
  }
}

const getLineTooltip = (line: string) => {
  if (!isPowerDns.value || !shouldShowGeoLineTooltip(line, 'zh-CN')) {
    return ''
  }
  return getGeoLineFullLabel(line, 'zh-CN')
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

const fetchDomainInfo = async () => {
  if (!domainId) return
  queryParams.domainType = dnsDomainType.value
  try {
    const res = isExternalDomain.value
      ? await getAdminExternalDomainDetail(domainId)
      : await getSubdomainDetail(domainId)
    domainInfo.value = res
    await loadPowerDnsLineOptions()
    if (!lineOptions.value.some(item => item.value === formData.line)) {
      formData.line = lineOptions.value[0]?.value || 'default'
    }
    if (!lineOptions.value.some(item => item.value === batchLine.value)) {
      batchLine.value = lineOptions.value[0]?.value || 'default'
    }
    if (Number(formData.ttl) < minTtl.value || Number(formData.ttl) > maxTtl.value) {
      formData.ttl = Number(domainInfo.value.providerDefaultTtl || minTtl.value)
    }
    if (Number(batchTtl.value) < minTtl.value || Number(batchTtl.value) > maxTtl.value) {
      batchTtl.value = Number(domainInfo.value.providerDefaultTtl || minTtl.value)
    }
  } catch (error) {
    console.error('获取域名详情失败', error)
    ElMessage.error('获取域名详情失败')
  }
}

const fetchList = async () => {
  if (!domainId) return
  loading.value = true
  try {
    const res = await getDnsList(queryParams)
    dnsList.value = res.list
    total.value = Number(res.total)
    await nextTick()
    selectedRows.value = []
    tableRef.value?.clearSelection()
  } catch (error) {
    console.error('获取DNS记录失败', error)
    ElMessage.error('获取DNS记录失败')
  } finally {
    loading.value = false
  }
}

const handleSelectionChange = (rows: DnsRecord[]) => {
  selectedRows.value = rows
}

const handleBatchSetStatus = async (status: number) => {
  if (!domainId || selectedIds.value.length === 0) return
  if (batchLoading.value) return

  batchAction.value = status === 1 ? 'enable' : 'pause'
  batchLoading.value = true

  try {
  await ElMessageBox.confirm(
    status === 1 ? '确定要批量启用选中的解析记录吗？' : '确定要批量暂停选中的解析记录吗？',
    '提示',
    {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    }
  )

    await batchSetDnsStatus(String(domainId), selectedIds.value, status, dnsDomainType.value)
    ElMessage.success(status === 1 ? '启用成功' : '暂停成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('操作失败')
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
    await ElMessageBox.confirm('确定要批量修改选中解析记录的 TTL 吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })

    await batchUpdateDnsTtl(String(domainId), selectedIds.value, Number(batchTtl.value), dnsDomainType.value)
    ttlDialogVisible.value = false
    ElMessage.success('操作成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('操作失败')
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
    await ElMessageBox.confirm('确定要批量修改选中解析记录的线路吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })

    await batchUpdateDnsLine(String(domainId), selectedIds.value, String(batchLine.value), dnsDomainType.value)
    lineDialogVisible.value = false
    ElMessage.success('操作成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('操作失败')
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
    await ElMessageBox.confirm('确定要批量删除选中的解析记录吗？此操作不可恢复', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })

    await batchDeleteDnsRecords(String(domainId), selectedIds.value, dnsDomainType.value)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  } finally {
    batchLoading.value = false
    batchAction.value = null
  }
}

onMounted(async () => {
  await fetchDomainInfo()
  fetchList()
})

const handlePaginationChange = () => {
  fetchList()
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

const handleEdit = (row: DnsRecord) => {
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
          () => checkDsNsDelegation(formData.domainId, formData.name, dnsDomainType.value),
          DS_CONFIRM_MESSAGES,
          isEdit
        )
        if (!confirmed) return
      }

      submitting.value = true
      try {
        if (recordMode.value === 'set' && healthCheckEnabled.value && supportsRecordSetHealthCheck(formData.type)) {
          if (!healthCheckPort.value || healthCheckPort.value < 1 || healthCheckPort.value > 65535) {
            ElMessage.error(ADMIN_VALIDATE_MESSAGES.healthCheckPortInvalid)
            return
          }
        }
        const payload: DnsRecordData = {
          ...formData,
          recordMode: recordMode.value === 'set' ? 1 : 0,
          loadBalance: recordMode.value === 'set' ? loadBalance.value : undefined,
          healthCheckEnabled: recordMode.value === 'set' && healthCheckEnabled.value ? 1 : 0,
          healthCheckPort: recordMode.value === 'set' && healthCheckEnabled.value ? healthCheckPort.value : undefined
        }
        if (dialogType.value === 'add') {
          await addDnsRecord(payload, dnsDomainType.value)
          ElMessage.success('添加成功')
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
            ElMessage.info('未检测到任何变更')
            dialogVisible.value = false
            return
          }
          
          if (dnsFieldsChanged) {
            // DNS字段有变更，调用完整更新API
            await updateDnsRecord(editingId.value!, payload, dnsDomainType.value)
            ElMessage.success('修改成功')
          } else if (remarkChanged) {
            // 仅备注变更，调用备注更新API
            await updateDnsRemark(editingId.value!, formData.remark || '', dnsDomainType.value)
            ElMessage.success('备注修改成功')
          }
        }
        dialogVisible.value = false
        fetchList()
      } catch (error) {
        ElMessage.error(dialogType.value === 'add' ? '添加失败' : '修改失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleDelete = (row: DnsRecord) => {
  ElMessageBox.confirm('确定要删除该解析记录吗？此操作不可恢复', '提示', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      await deleteDnsRecord(row.id, dnsDomainType.value)
      ElMessage.success('删除成功')
      fetchList()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  })
}

const handleStatusChange = async (val: string | number | boolean, row: any) => {
  const status = Number(val)
  row.loading = true
  try {
    await setDnsStatus(row.id, status, dnsDomainType.value)
    ElMessage.success(status === 1 ? '启用成功' : '暂停成功')
  } catch (error) {
    row.status = status === 1 ? 0 : 1 // revert
    ElMessage.error('操作失败')
  } finally {
    row.loading = false
  }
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
}

.header-left {
  display: flex;
  align-items: center;
}

.header-left span {
  font-size: 16px;
  font-weight: 600;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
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
  order: 0;
}

.table-footer-batch {
  order: 1;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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

@media (max-width: 768px) {
  .table-footer {
    justify-content: flex-end;
  }

  .table-footer-pagination {
    order: 0;
    width: 100%;
    display: flex;
    justify-content: center;
  }

  .table-footer-batch {
    order: 1;
    width: 100%;
    justify-content: center;
  }
}

.ml-10 { margin-left: 10px; }
.mr-1 { margin-right: 4px; }
.mb-10 { margin-bottom: 10px; }
.mb-20 { margin-bottom: 20px; }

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

.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
  text-align: left;
  margin-left: 5px;
}

.form-tip-danger {
  color: #f56c6c;
}

.ttl-input {
  width: 100%;
  max-width: 170px;
}

.ttl-warning {
  color: #e6a23c;
}

.table-footer-batch .el-button+.el-button {
  margin-left: 1px;
}

.text-success { color: #67c23a; font-weight: bold; }
.text-warning { color: #e6a23c; font-weight: bold; }
.text-danger { color: #f56c6c; font-weight: bold; }

.line-cell-text {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

.domain-name-advanced {
  color: #f59e0b;
  font-weight: 700;
}
</style>

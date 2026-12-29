<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, InfoFilled, Key, Lightning, Link, SwitchButton } from '@element-plus/icons-vue'
import { useI18n } from 'vue-i18n'
import { generateDnsApiKey, getDnsApiStatus, queryDnsApiDomains, testDnsApiKey, updateDnsApiEnabled, type DnsApiDomainListResult, type DnsApiStatus } from '@/api/dns-api'
import { getGeoLineCatalog } from '@/api/geo-line'
import { ensureGeoLineLabelMap, getGeoLineShortLabel } from '@/utils/dns-geo-line'

const { t, locale, messages } = useI18n()

type DocHtmlKey =
  | 'authDesc'
  | 'domainTypeDesc'
  | 'lineDesc'
  | 'lineScopeNote'
  | 'lineFormatDesc'
  | 'lineContinentCodes'
  | 'lineRoutingDesc'
  | 'lineDisabledNote'
  | 'recordSetDesc'
  | 'recordSetFields'
  | 'recordSetValueFormat'
  | 'recordSetQueryNote'
  | 'statusDesc'

function docHtml(key: DocHtmlKey): string {
  const localeMessages = messages.value[locale.value] as Record<string, any> | undefined
  return localeMessages?.dnsApi?.docs?.[key] ?? ''
}

const loading = ref(false)
const generating = ref(false)
const saving = ref(false)
const testing = ref(false)
const queryTesting = ref(false)
const status = ref<DnsApiStatus | null>(null)
const geoLineReferenceRows = ref<Array<{ category: string; value: string; label: string }>>([])
const testUsername = ref('')
const testKey = ref('')
const generatedKey = ref('')

const apiBaseUrl = computed(() => `${window.location.origin}/api/v1/dns`)
// const apiBaseUrl = computed(() => `https://api.dnsneko.com/api/v1/dns`)
const canEnable = computed(() => status.value?.systemEnabled === true && status.value?.hasApiKey === true)
const canGenerateKey = computed(() => status.value?.systemEnabled === true)
const displayedUserEnabled = computed(() => status.value?.systemEnabled === true && status.value?.userEnabled === true)
const displayApiKey = computed(() => {
  if (generatedKey.value) return generatedKey.value
  return status.value?.hasApiKey ? `${status.value.keyPrefix}••••••••••••••••` : t('dnsApi.notGenerated')
})

const getStatusText = (domainStatus: number, expired?: boolean) => {
  if (expired) return t('dnsApi.domainStatus.expired')
  return domainStatus === 1 ? t('dnsApi.domainStatus.normal') : t('dnsApi.domainStatus.abnormal')
}

const fetchStatus = async () => {
  loading.value = true
  try {
    status.value = await getDnsApiStatus()
  } finally {
    loading.value = false
  }
}

const handleGenerate = async () => {
  if (!canGenerateKey.value) {
    ElMessage.warning(t('dnsApi.messages.systemDisabled'))
    await fetchStatus()
    return
  }
  const message = status.value?.hasApiKey ? t('dnsApi.confirm.replaceMessage') : t('dnsApi.confirm.generateMessage')
  await ElMessageBox.confirm(message, t('dnsApi.apiKeyTitle'), {
    type: 'warning',
    confirmButtonText: status.value?.hasApiKey ? t('dnsApi.confirm.replace') : t('dnsApi.confirm.generate'),
    cancelButtonText: t('common.cancel')
  })
  generating.value = true
  try {
    const res = await generateDnsApiKey()
    status.value = res
    generatedKey.value = res.plainApiKey || ''
    testKey.value = generatedKey.value
    await ElMessageBox.alert(`${t('dnsApi.dialog.newKeyPrefix')}<br><strong class="generated-key-dialog-value">${generatedKey.value}</strong><br><br>${t('dnsApi.dialog.saveNotice')}`, t('dnsApi.dialog.generatedTitle'), {
      dangerouslyUseHTMLString: true,
      confirmButtonText: t('dnsApi.dialog.saved')
    })
    ElMessage.success(t('dnsApi.messages.generated'))
  } finally {
    generating.value = false
  }
}

const handleToggle = async (enabled: boolean | string | number) => {
  if (enabled && !canEnable.value) {
    ElMessage.warning(status.value?.systemEnabled ? t('dnsApi.messages.generateFirst') : t('dnsApi.messages.systemDisabled'))
    await fetchStatus()
    return
  }
  saving.value = true
  try {
    status.value = await updateDnsApiEnabled(Boolean(enabled))
    generatedKey.value = status.value.plainApiKey || ''
    ElMessage.success(Boolean(enabled) ? t('dnsApi.messages.enabled') : t('dnsApi.messages.disabled'))
  } finally {
    saving.value = false
  }
}

const handleCopy = async (text?: string) => {
  if (!text) return
  await navigator.clipboard.writeText(text)
  ElMessage.success(t('dnsApi.messages.copied'))
}

const handleTest = async () => {
  if (!testUsername.value.trim() || !testKey.value.trim()) {
    ElMessage.warning(t('dnsApi.messages.inputCredentials'))
    return
  }
  testing.value = true
  try {
    const ok = await testDnsApiKey(testUsername.value.trim(), testKey.value.trim())
    if (ok) {
      ElMessage.success(t('dnsApi.messages.authPassed'))
    } else {
      ElMessage.error(t('dnsApi.messages.authFailed'))
    }
  } finally {
    testing.value = false
  }
}

const handleQueryTest = async () => {
  if (!testUsername.value.trim() || !testKey.value.trim()) {
    ElMessage.warning(t('dnsApi.messages.inputCredentials'))
    return
  }
  queryTesting.value = true
  try {
    const res = await queryDnsApiDomains(testUsername.value.trim(), testKey.value.trim())
    showDomainQueryResult(res)
  } finally {
    queryTesting.value = false
  }
}

const getDomainTypeLabel = (domainType?: string) => {
  if (domainType === 'external') return t('dnsApi.domainTypeLabel.external')
  return t('dnsApi.domainTypeLabel.internal')
}

const showDomainQueryResult = (result: DnsApiDomainListResult) => {
  const rows = result.domains?.length
    ? result.domains.map(item => `
      <tr>
        <td>${item.id}</td>
        <td>${item.domain}</td>
        <td>${getDomainTypeLabel(item.domainType)}</td>
        <td>${getStatusText(item.status, item.expired)}</td>
        <td>${item.recordCount ?? 0}</td>
        <td>${item.expireTime || t('dnsApi.none')}</td>
      </tr>
    `).join('')
    : `<tr><td colspan="6" class="empty-cell">${t('dnsApi.queryResult.empty')}</td></tr>`
  ElMessageBox.alert(`
    <div class="dns-query-result">
      <div class="query-summary">${t('dnsApi.queryResult.summary', { total: result.total ?? 0, current: result.current ?? 1, pages: result.pages ?? 1 })}</div>
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>${t('dnsApi.queryResult.domain')}</th>
            <th>${t('dnsApi.queryResult.domainType')}</th>
            <th>${t('dnsApi.queryResult.status')}</th>
            <th>${t('dnsApi.queryResult.recordCount')}</th>
            <th>${t('dnsApi.queryResult.expireTime')}</th>
          </tr>
        </thead>
        <tbody>${rows}</tbody>
      </table>
    </div>
  `, t('dnsApi.queryResult.title'), {
    dangerouslyUseHTMLString: true,
    confirmButtonText: t('message.close'),
    customClass: 'dns-query-result-dialog'
  })
}

const loadGeoLineReference = async () => {
  try {
    const catalog = await getGeoLineCatalog()
    await ensureGeoLineLabelMap(catalog)
    const isZh = locale.value.startsWith('zh')
    const rows: Array<{ category: string; value: string; label: string }> = [
      {
        category: isZh ? '默认' : 'Default',
        value: catalog.defaultOption.value,
        label: isZh ? catalog.defaultOption.labelZh : catalog.defaultOption.labelEn
      }
    ]
    for (const category of catalog.categories) {
      const categoryLabel = isZh ? category.labelZh : category.labelEn
      for (const option of category.options || []) {
        rows.push({
          category: categoryLabel,
          value: option.value,
          label: getGeoLineShortLabel(option.value, locale.value)
        })
      }
      for (const group of category.groups || []) {
        for (const option of group.subregions || []) {
          rows.push({
            category: categoryLabel,
            value: option.value,
            label: getGeoLineShortLabel(option.value, locale.value)
          })
        }
      }
    }
    const samples = [
      'continent:AS',
      'continent:EU',
      'country:CN',
      'country:US',
      'region:CN-BJ',
      'region:CN-SH',
      'region:US-CA',
      'asn:4134',
      'asn:13335'
    ]
    const picked = rows.filter(row => samples.includes(row.value))
    const rest = rows.filter(row => !samples.includes(row.value)).slice(0, 12)
    geoLineReferenceRows.value = [...picked, ...rest].slice(0, 24)
  } catch {
    geoLineReferenceRows.value = []
  }
}

onMounted(async () => {
  await fetchStatus()
  loadGeoLineReference()
})

watch(locale, () => {
  loadGeoLineReference()
})
</script>

<template>
  <div class="dns-api-page" v-loading="loading">
    <div class="hero-card">
      <div class="hero-content">
        <div>
          <!-- <h1>{{ t('dnsApi.title') }}</h1> -->
          <p>{{ t('dnsApi.subtitle') }}</p>
        </div>
      </div>
    </div>

    <el-alert
      v-if="status && !status.systemEnabled"
      :description="t('dnsApi.systemDisabledDesc')"
      type="warning"
      center
      :closable="false"
      class="mb-18"
    />

    <div class="panel-grid">
      <el-card shadow="never" class="panel-card">
        <template #header>
          <div class="card-title"><span class="title-icon"><el-icon><SwitchButton /></el-icon></span><span>{{ t('dnsApi.enableStatus') }}</span></div>
        </template>
        <div class="status-row">
          <div>
            <div class="status-title">{{ t('dnsApi.enableDnsApi') }}</div>
            <div class="status-desc">{{ t('dnsApi.enableDesc') }}</div>
          </div>
          <el-switch
            :model-value="displayedUserEnabled"
            :disabled="saving || !status?.systemEnabled || !status?.hasApiKey"
            @change="handleToggle"
            size="large"
            inline-prompt
            :active-text="t('dnsApi.switchEnable')"
            :inactive-text="t('dnsApi.switchDisable')"
          />
        </div>
        <div class="limit-grid">
          <div><span>{{ t('dnsApi.accountLimit') }}</span><strong>{{ status?.accountLimit || 0 }}</strong></div>
          <div><span>{{ t('dnsApi.ipLimit') }}</span><strong>{{ status?.ipLimit || 0 }}</strong></div>
          <div><span>{{ t('dnsApi.window') }}</span><strong>{{ status?.windowSeconds || 0 }}s</strong></div>
        </div>
      </el-card>

      <el-card shadow="never" class="panel-card">
        <template #header>
          <div class="card-title"><span class="title-icon"><el-icon><Key /></el-icon></span><span>API Key</span></div>
        </template>
        <el-alert :title="t('dnsApi.keyWarning')" type="error" effect="light" center :closable="false" class="key-warning">
          <template #icon>
            <InfoFilled />
          </template>
        </el-alert>
        <div class="key-box">
          <div class="key-prefix">{{ displayApiKey }}</div>
          <div class="key-meta">{{ t('dnsApi.lastUsed') }}{{ status?.lastUsedAt || t('dnsApi.none') }}<span v-if="status?.lastUsedIp"> / {{ status.lastUsedIp }}</span></div>
        </div>
        <div class="action-row">
          <el-tooltip :disabled="canGenerateKey" :content="t('dnsApi.messages.systemDisabled')" placement="top">
            <span>
              <el-button type="primary" :loading="generating" :disabled="!canGenerateKey" @click="handleGenerate"><el-icon style="margin-right: 3px;"><Loading /></el-icon> {{ status?.hasApiKey ? t('dnsApi.replaceKey') : t('dnsApi.generateKey') }}</el-button>
            </span>
          </el-tooltip>
          <el-tooltip :disabled="!!generatedKey" :content="t('dnsApi.copyDisabledTip')" placement="top">
            <span>
              <el-button :disabled="!generatedKey" @click="handleCopy(generatedKey)"><el-icon style="margin-right: 3px;"><CopyDocument /></el-icon> {{ t('dnsApi.copyKey') }}</el-button>
            </span>
          </el-tooltip>
        </div>
      </el-card>
    </div>

    <el-card shadow="never" class="test-card">
      <template #header>
        <div class="card-title"><span class="title-icon"><el-icon><Lightning /></el-icon></span><span>{{ t('dnsApi.apiTest') }}</span></div>
      </template>
      <div class="test-row">
        <el-input v-model="testUsername" :placeholder="t('dnsApi.username')" />
        <el-input v-model="testKey" :placeholder="t('dnsApi.keyTestPlaceholder')" show-password />
        <div class="test-actions">
          <el-button type="primary" :loading="testing" @click="handleTest"><el-icon style="margin-right: 3px;"><User /></el-icon> {{ t('dnsApi.authTest') }}</el-button>
          <el-button type="success" :loading="queryTesting" @click="handleQueryTest"><el-icon style="margin-right: 3px;"><Odometer /></el-icon> {{ t('dnsApi.queryTest') }}</el-button>
        </div>
      </div>
      <!-- <div class="tip-text">测试仅校验 Key 是否存在且启用，不会创建 DNS 记录。</div> -->
    </el-card>

    <el-card shadow="never" class="doc-card">
      <template #header>
        <div class="doc-header">
          <div class="card-title"><span class="title-icon"><el-icon><Document /></el-icon></span><span>{{ t('dnsApi.docs.title') }}</span></div>
          <div class="base-url-pill">
            <el-icon><Link /></el-icon>
            <span>{{ apiBaseUrl }}</span>
          </div>
        </div>
      </template>
      <el-collapse>
        <el-collapse-item :title="t('dnsApi.docs.authTitle')" name="auth">
          <p v-html="docHtml('authDesc')"></p>
          <pre>X-DNSNEKO-USERNAME: YOUR_USERNAME
X-DNSNEKO-API-KEY: YOUR_API_KEY</pre>
            <p>{{ t('dnsApi.docs.jsonDesc') }}</p>
            <pre>Content-Type: application/json</pre>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.domainTypeTitle')" name="domainType">
          <div class="domain-type-doc" v-html="docHtml('domainTypeDesc')"></div>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.domainsTitle')" name="domains">
          <p>{{ t('dnsApi.docs.getDomainList') }}</p>
          <pre>GET {{ apiBaseUrl }}/domains?page=1&size=20</pre>
          <p>{{ t('dnsApi.docs.getDomainListExternal') }}</p>
          <pre>GET {{ apiBaseUrl }}/domains?page=1&size=20&domainType=external</pre>
          <p>{{ t('dnsApi.docs.getDomainListAll') }}</p>
          <pre>GET {{ apiBaseUrl }}/domains?page=1&size=20&domainType=all</pre>
          <p>{{ t('dnsApi.docs.exampleResponse') }}</p>
          <pre>{
    "code": 200,
    "errorCode": null,
    "message": "success",
    "data": {
        "domains": [
            {
                "id": "2052027056887279618",
                "domain": "a.a.com",
                "domainType": "internal",
                "nsStatus": null,
                "status": 0,
                "expired": false,
                "expireTime": "2027-05-06T22:05:50",
                "recordCount": "0"
            },
            {
                "id": "2051625877871120385",
                "domain": "example.com",
                "domainType": "external",
                "nsStatus": 1,
                "status": 0,
                "expired": false,
                "expireTime": "2027-05-05T19:31:41",
                "recordCount": "0"
            }
        ],
        "total": "2",
        "size": "20",
        "current": "1",
        "pages": "1"
    }
}</pre>
          <p>{{ t('dnsApi.docs.getDomainDetail') }}</p>
          <pre>GET {{ apiBaseUrl }}/domains/{domainId}?domainType=internal</pre>
          <pre>GET {{ apiBaseUrl }}/domains/{domainId}?domainType=external</pre>
          <p>{{ t('dnsApi.docs.exampleResponse') }}</p>
          <pre>{
    "code": 200,
    "errorCode": null,
    "message": "success",
    "data": {
        "domain": {
            "id": "2052027056887279618",
            "domain": "a.a.com",
            "domainType": "internal",
            "nsStatus": null,
            "rootDomain": ".os.kg",
            "status": 1,
            "userRemark": null,
            "notice": "备注",
            "rootStatus": 0,
            "rootNotice": "",
            "allowOperation": 1,
            "createTime": "2026-04-26T20:33:28",
            "expireTime": "2027-04-26T20:33:28",
            "expired": false,
            "expiredNotice": null,
            "registerDuration": 1,
            "renewDays": 30,
            "recordCount": null
        }
    }
}</pre>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.recordsTitle')" name="records">
          <p>{{ t('dnsApi.docs.queryRecords') }}</p>
          <pre>GET {{ apiBaseUrl }}/records?domainId={domainId}&domainType=internal&page=1&size=20</pre>
          <pre>GET {{ apiBaseUrl }}/records?domainId={domainId}&domainType=external&page=1&size=20</pre>
          <p>{{ t('dnsApi.docs.exampleResponse') }}</p>
          <pre>{
    "code": 200,
    "errorCode": null,
    "message": "success",
    "data": {
        "domainId": "2052027056887279618",
        "domain": "a.a.com",
        "domainType": "internal",
        "records": [
            {
                "id": "2052271199416860674",
                "domainId": null,
                "name": "www",
                "type": "A",
                "recordSet": false,
                "loadBalance": null,
                "healthCheckEnabled": false,
                "healthCheckPort": null,
                "value": "1.2.3.4",
                "line": "country:CN",
                "ttl": 600,
                "priority": null,
                "remark": "CN traffic",
                "status": 1,
                "updateTime": null
            },
            {
                "id": "2052271199416860675",
                "domainId": null,
                "name": "www",
                "type": "A",
                "recordSet": false,
                "loadBalance": null,
                "healthCheckEnabled": false,
                "healthCheckPort": null,
                "value": "8.8.8.8",
                "line": "default",
                "ttl": 600,
                "priority": null,
                "remark": "fallback",
                "status": 1,
                "updateTime": null
            },
            {
                "id": "2048410440190922754",
                "domainId": null,
                "name": "lb",
                "type": "A",
                "recordSet": true,
                "loadBalance": "random",
                "healthCheckEnabled": true,
                "healthCheckPort": 443,
                "value": "1.1.1.1,8.8.8.8",
                "line": "default",
                "ttl": 600,
                "priority": null,
                "remark": "record set",
                "status": 1,
                "updateTime": null
            }
        ],
        "total": "3",
        "size": "20",
        "current": "1",
        "pages": "1"
    }
}
          </pre>
          <p>{{ t('dnsApi.docs.filterParams') }}</p>
          <pre>GET {{ apiBaseUrl }}/records?domainId={domainId}&domainType=internal&page=1&size=20&type=A&line=country:CN</pre>
          <p>{{ t('dnsApi.docs.addRecord') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/{domainId}?domainType=internal</pre>
          <pre>POST {{ apiBaseUrl }}/records/{domainId}?domainType=external</pre>
          <pre>{
  "name": "www",
  "type": "A",
  "value": "1.2.3.4",
  "line": "default",
  "ttl": 600,
  "remark": "demo"
}</pre>
          <p>{{ t('dnsApi.docs.lineGeoAddExample') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/{domainId}?domainType=external</pre>
          <pre>{
  "name": "www",
  "type": "A",
  "value": "1.2.3.4",
  "line": "country:CN",
  "ttl": 600
}</pre>
          <pre>{
  "name": "www",
  "type": "A",
  "value": "8.8.8.8",
  "line": "default",
  "ttl": 600
}</pre>
          <p>{{ t('dnsApi.docs.updateRecord') }}</p>
          <pre>PUT {{ apiBaseUrl }}/records/{domainId}/{recordId}?domainType=internal</pre>
          <pre>{
  "name": "api",
  "type": "CNAME",
  "value": "example.com",
  "line": "default",
  "ttl": 600,
  "remark": "updated demo"
}</pre>
          <p>{{ t('dnsApi.docs.deleteRecord') }}</p>
          <pre>DELETE {{ apiBaseUrl }}/records/{domainId}/{recordId}?domainType=internal</pre>
          <pre>DELETE {{ apiBaseUrl }}/records/{domainId}/{recordId}?domainType=external</pre>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.lineTitle')" name="line">
          <p v-html="docHtml('lineDesc')"></p>
          <p v-html="docHtml('lineScopeNote')"></p>
          <p v-html="docHtml('lineFormatDesc')"></p>
          <p v-html="docHtml('lineContinentCodes')"></p>
          <p v-html="docHtml('lineRoutingDesc')"></p>
          <p v-html="docHtml('lineDisabledNote')"></p>
          <p>{{ t('dnsApi.docs.lineGetCatalog') }}</p>
          <pre>GET {{ apiBaseUrl }}/geo-lines</pre>
          <p>{{ t('dnsApi.docs.lineFilterExample') }}</p>
          <pre>GET {{ apiBaseUrl }}/records?domainId={domainId}&domainType=external&line=continent:AS</pre>
          <pre>GET {{ apiBaseUrl }}/records?domainId={domainId}&domainType=external&line=region:CN-BJ</pre>
          <p>{{ t('dnsApi.docs.batchLine') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/batch/line</pre>
          <pre>{
  "domainId": 1,
  "domainType": "external",
  "ids": [11, 12],
  "line": "continent:EU"
}</pre>
          <div class="line-reference-block">
            <div class="line-reference-title">{{ t('dnsApi.docs.lineReferenceTitle') }}</div>
            <p class="line-reference-hint">{{ t('dnsApi.docs.lineReferenceHint') }}</p>
            <table v-if="geoLineReferenceRows.length" class="line-reference-table">
              <thead>
                <tr>
                  <th>{{ t('dnsApi.docs.lineReferenceCategory') }}</th>
                  <th>{{ t('dnsApi.docs.lineReferenceValue') }}</th>
                  <th>{{ t('dnsApi.docs.lineReferenceLabel') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in geoLineReferenceRows" :key="row.value">
                  <td>{{ row.category }}</td>
                  <td><code>{{ row.value }}</code></td>
                  <td>{{ row.label }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.recordSetTitle')" name="recordSet">
          <p v-html="docHtml('recordSetDesc')"></p>
          <p>{{ t('dnsApi.docs.recordSetTypes') }}</p>
          <p>{{ t('dnsApi.docs.recordSetAdd') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/{domainId}</pre>
          <pre>{
  "name": "lb",
  "type": "A",
  "recordMode": 1,
  "loadBalance": "random",
  "healthCheckEnabled": 1,
  "healthCheckPort": 443,
  "value": "1.1.1.1,8.8.8.8",
  "line": "default",
  "ttl": 600,
  "remark": "record set demo"
}</pre>
          <p>{{ t('dnsApi.docs.recordSetUpdate') }}</p>
          <pre>PUT {{ apiBaseUrl }}/records/{domainId}/{recordId}</pre>
          <pre>{
  "name": "lb",
  "type": "A",
  "recordMode": 1,
  "loadBalance": "hashed",
  "value": "1.1.1.1\n8.8.8.8\n9.9.9.9",
  "line": "default",
  "ttl": 600
}</pre>
          <p>{{ t('dnsApi.docs.recordSetParamsTitle') }}</p>
          <p v-html="docHtml('recordSetFields')"></p>
          <p v-html="docHtml('recordSetValueFormat')"></p>
          <p v-html="docHtml('recordSetQueryNote')"></p>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.recordStatusTitle')" name="status">
          <pre>POST {{ apiBaseUrl }}/records/{recordId}/status?domainType=internal</pre>
          <pre>POST {{ apiBaseUrl }}/records/{recordId}/status?domainType=external</pre>
          <pre>{ "status": 1 }</pre>
          <p v-html="docHtml('statusDesc')"></p>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.batchTitle')" name="batch">
          <p>{{ t('dnsApi.docs.batchStatus') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/batch/status</pre>
          <pre>{
  "domainId": 1,
  "domainType": "internal",
  "ids": [11, 12],
  "status": 0
}</pre>
          <p>{{ t('dnsApi.docs.batchDelete') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/batch/delete</pre>
          <pre>{
  "domainId": 1,
  "domainType": "external",
  "ids": [11, 12]
}</pre>
          <p>{{ t('dnsApi.docs.batchTtl') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/batch/ttl</pre>
          <pre>{
  "domainId": 1,
  "domainType": "internal",
  "ids": [11, 12],
  "ttl": 600
}</pre>
          <p>{{ t('dnsApi.docs.batchLine') }}</p>
          <pre>POST {{ apiBaseUrl }}/records/batch/line</pre>
          <pre>{
  "domainId": 1,
  "domainType": "internal",
  "ids": [11, 12],
  "line": "country:CN"
}</pre>
        </el-collapse-item>
        <el-collapse-item :title="t('dnsApi.docs.operationResponseTitle')" name="curl">
                    <p>{{ t('dnsApi.docs.successResponse') }}</p>
          <pre>{
    "code": 200,
    "errorCode": null,
    "message": "success",
    "data": null
}</pre>
          <p>{{ t('dnsApi.docs.failResponse') }}</p>
          <pre>{
    "code": 500,
    "errorCode": null,
    "message": "系统异常，请稍后重试",
    "data": null
}</pre>
          <pre>{
    "code": 404,
    "errorCode": null,
    "message": "域名不存在",
    "data": null
}</pre>
          <pre>{
    "code": 401,
    "errorCode": "DNS_API_AUTH_INVALID",
    "message": "用户名或API Key无效",
    "data": null
}</pre>
<p>{{ t('dnsApi.docs.non200Fail') }}</p>
        </el-collapse-item>
      </el-collapse>
    </el-card>
  </div>
</template>

<style scoped>
.dns-api-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1200px;
  margin: auto;
  padding: 4px;
}

.hero-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 22px;
  padding: 30px;
  border-radius: 22px;
  color: #ffffff;
  background:
    radial-gradient(circle at top left, rgba(255, 255, 255, 0.28), transparent 34%),
    linear-gradient(135deg, #1d4ed8 0%, #2563eb 48%, #7c3aed 100%);
  box-shadow: 0 20px 55px rgba(37, 99, 235, 0.24);
  overflow: hidden;
  position: relative;
}

.hero-card::after {
  content: '';
  position: absolute;
  right: -64px;
  bottom: -80px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  pointer-events: none;
}

.hero-content {
  display: flex;
  gap: 18px;
  align-items: center;
  width: 100%;
  position: relative;
  z-index: 1;
  justify-content: center;
}

.hero-card h1 {
  margin: 0 0 8px;
  font-size: 30px;
  color: #fff;
  font-family: 'title';
}

.hero-card p {
  margin: 0;
  opacity: 0.92;
  font-size: 16px;
  line-height: 1.7;
  text-align: center;
}

.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.panel-card,
.test-card,
.doc-card,
.generated-card {
  border-radius: 18px;
  border: 1px solid #e5e7eb;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.panel-card:hover,
.test-card:hover,
.doc-card:hover {
  border-color: #bfdbfe;
  box-shadow: 0 16px 38px rgba(37, 99, 235, 0.1);
  transform: translateY(-1px);
}

.panel-card :deep(.el-card__header),
.test-card :deep(.el-card__header),
.doc-card :deep(.el-card__header) {
  padding: 16px 18px;
  border-bottom-color: #eef2f7;
}

.panel-card :deep(.el-card__body),
.test-card :deep(.el-card__body),
.doc-card :deep(.el-card__body) {
  padding: 18px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  color: #0f172a;
}

.title-icon {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 10px;
  color: #2563eb;
  background: #eff6ff;
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  background: linear-gradient(135deg, #f8fafc, #f1f5f9);
  padding: 16px;
  border-radius: 16px;
  border: 1px solid #e2e8f0;
}

.status-title {
  font-size: 18px;
  font-weight: 700;
  color: #1f2937;
}

.status-desc,
.tip-text,
.key-meta {
  margin-top: 6px;
  color: #64748b;
  font-size: 13px;
}

.status-desc,.status-title {
  text-align: left;
}

.limit-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-top: 22px;
}

.limit-grid div {
  padding: 14px;
  border-radius: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.limit-grid span {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.limit-grid strong {
  display: block;
  margin-top: 5px;
  font-size: 20px;
  color: #2563eb;
}

.key-box {
  padding: 18px;
  border-radius: 16px;
  background:
    linear-gradient(135deg, rgba(248, 250, 252, 0.96), rgba(238, 242, 255, 0.96)),
    repeating-linear-gradient(135deg, rgba(37, 99, 235, 0.08) 0 1px, transparent 1px 12px);
  border: 1px solid #dbeafe;
}

.key-warning {
  margin-bottom: 12px;
  border-radius: 12px;
}

.key-prefix {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 16px;
  font-weight: 700;
  color: #334155;
  overflow-wrap: anywhere;
  word-break: break-all;
}

.action-row,
.generated-key,
.test-row {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.action-row {
  flex-wrap: wrap;
}

.action-row .el-button,
.test-actions .el-button {
  min-height: 40px;
}

.test-row {
  align-items: center;
}

.test-actions {
  display: flex;
  gap: 12px;
  flex: 0 0 auto;
}

.generated-key .el-input,
.test-row .el-input {
  flex: 1;
}

.mb-18 {
  margin-bottom: 0;
}

pre {
  padding: 14px;
  border-radius: 12px;
  overflow: auto;
  background: linear-gradient(135deg, #0f172a, #111827);
  color: #dbeafe;
  line-height: 1.6;
  margin: 10px auto;
  border: 1px solid rgba(148, 163, 184, 0.18);
  font-size: 13px;
  scrollbar-width: thin;
}

.doc-card {
  text-align: left;
}

.doc-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.base-url-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  max-width: 58%;
  padding: 7px 10px;
  border: 1px solid #dbeafe;
  border-radius: 999px;
  color: #1d4ed8;
  background: #eff6ff;
  font-size: 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.base-url-pill span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-card :deep(.el-collapse) {
  border-top: 0;
  border-bottom: 0;
}

.doc-card :deep(.el-collapse-item__header) {
  min-height: 50px;
  border-radius: 12px;
  padding: 0 12px;
  color: #0f172a;
  font-weight: 700;
}

.doc-card :deep(.el-collapse-item__header:hover) {
  background: #f8fafc;
}

.doc-card :deep(.el-collapse-item__content) {
  padding: 12px 4px 18px;
  color: #475569;
}

.doc-card :deep(.el-collapse-item__content) code {
  padding: 1px 6px;
  border-radius: 4px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 0.92em;
  color: #1d4ed8;
  background: #eff6ff;
}

.doc-card :deep(.el-collapse-item__content) strong {
  color: #0f172a;
  font-weight: 700;
}

.doc-card :deep(.line-format-table) {
  width: 100%;
  border-collapse: collapse;
  margin: 12px 0;
  font-size: 13px;
}

.doc-card :deep(.line-format-table th),
.doc-card :deep(.line-format-table td) {
  padding: 8px 10px;
  border: 1px solid #e2e8f0;
  text-align: left;
  vertical-align: top;
}

.doc-card :deep(.line-format-table th) {
  background: #f8fafc;
  color: #334155;
  font-weight: 600;
}

.domain-type-doc :deep(p) {
  margin: 0 0 10px;
}

.doc-card :deep(.domain-type-table) {
  width: 100%;
  border-collapse: collapse;
  margin: 10px 0 12px;
  font-size: 13px;
}

.doc-card :deep(.domain-type-table th),
.doc-card :deep(.domain-type-table td) {
  padding: 8px 10px;
  border: 1px solid #e2e8f0;
  text-align: left;
}

.doc-card :deep(.domain-type-table th) {
  background: #f8fafc;
  color: #334155;
  font-weight: 600;
}

.line-reference-block {
  margin-top: 16px;
}

.line-reference-title {
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 6px;
}

.line-reference-hint {
  margin: 0 0 10px;
  color: #64748b;
  font-size: 13px;
}

.line-reference-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.line-reference-table th,
.line-reference-table td {
  padding: 8px 10px;
  border: 1px solid #e2e8f0;
  text-align: left;
}

.line-reference-table th {
  background: #f8fafc;
  color: #334155;
  font-weight: 600;
}

.line-reference-table code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12px;
  color: #1d4ed8;
}

:global(.dns-query-result-dialog) {
  width: min(760px, 92vw);
}

:global(.dns-query-result) {
  overflow-x: auto;
}

:global(.dns-query-result .query-summary) {
  margin-bottom: 12px;
  color: #475569;
  font-size: 14px;
}

:global(.dns-query-result table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

:global(.dns-query-result th),
:global(.dns-query-result td) {
  padding: 10px 12px;
  border: 1px solid #e2e8f0;
  text-align: left;
  white-space: nowrap;
}

:global(.dns-query-result th) {
  background: #f8fafc;
  color: #334155;
  font-weight: 700;
}

:global(.dns-query-result .empty-cell) {
  color: #64748b;
  text-align: center;
}

@media (max-width: 920px) {
  .panel-grid {
    grid-template-columns: 1fr;
  }

  .hero-card,
  .test-row,
  .generated-key {
    flex-direction: column;
    align-items: stretch;
  }

  .doc-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .base-url-pill {
    max-width: 100%;
  }
}

.test-row .el-button {
  margin-left: 0;
}

</style>

<template>
  <div class="content-review-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <span style="font-weight: bold;">内容审查と自动扫描</span>
          <div class="header-actions">
            <el-switch :model-value="statusData.scannerEnabled === 1" @change="handleToggle" />
            <el-button @click="refreshAll">刷新</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="扫描状态" name="status">
          <div class="dashboard-container">
            <div class="filter-section">
              <el-form :inline="true" class="filter-bar custom-filter">
                <el-form-item label="统计日期">
                  <el-date-picker
                    v-model="statusDateRange"
                    type="daterange"
                    range-separator="至"
                    start-placeholder="开始日期"
                    end-placeholder="结束日期"
                    value-format="YYYY-MM-DD"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" class="shadow-btn" @click="queryStatus">查询</el-button>
                  <el-button @click="resetStatusRange">重置</el-button>
                </el-form-item>
                <el-form-item class="ml-auto">
                  <el-button type="success" class="shadow-btn" @click="openTaskDialog">手动添加任务</el-button>
                </el-form-item>
              </el-form>
            </div>

            <div class="section-header">
              <div class="section-title">实时扫描状态</div>
            </div>

            <el-row :gutter="16" class="dashboard-cards">
              <el-col :xs="24" :sm="12" :md="12" :lg="6" :xl="6" class="mb-16">
                <el-card shadow="hover" class="data-card" :class="{'is-active': statusData.runtimeStatus === 1}">
                  <div class="card-body">
                    <div class="card-label">驱动模式</div>
                    <div class="card-value" style="color:red;font-family: title;">Spring Task</div>
                  </div>
                </el-card>
              </el-col>
              <el-col :xs="24" :sm="12" :md="12" :lg="6" :xl="6" class="mb-16">
                <el-card shadow="hover" class="data-card" :class="{'is-active': statusData.runtimeStatus === 1}">
                  <div class="card-body">
                    <div class="card-label">扫描运行状态</div>
                    <div class="card-value" :style="{ color: runtimeColor }"><el-icon v-show="statusData.runtimeStatus != 2" size="20" style="top: 2px;right: 5px;" class="is-loading"><Loading /></el-icon>{{ runtimeText }}</div>
                  </div>
                </el-card>
              </el-col>
              <el-col :xs="24" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card">
                  <div class="card-body">
                    <div class="card-label">扫描中任务</div>
                    <div class="card-value text-primary">{{ statusData.runningTaskCount || 0 }}</div>
                  </div>
                </el-card>
              </el-col>
              <el-col :xs="24" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card">
                  <div class="card-body">
                    <div class="card-label">待扫描域名</div>
                    <div class="card-value text-warning">{{ statusData.pendingTaskCount || 0 }}</div>
                  </div>
                </el-card>
              </el-col>
              <el-col :xs="24" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card">
                  <div class="card-body">
                    <div class="card-label">单任务耗时</div>
                    <div class="card-value text-info">{{ formatDurationSeconds(statusData.estimatedRemainingSeconds || 0) }}</div>
                  </div>
                </el-card>
              </el-col>
            </el-row>

            <div class="status-overview-row mt-16">
              <el-card shadow="hover" class="progress-card premium-card">
                <div class="progress-row">
                  <div class="progress-info">
                    <div class="progress-title">
                      <span class="label">正在扫描的域名</span>
                      <span class="value">{{ statusData.currentDomain || '-' }}</span>
                    </div>
                    <div class="progress-subtitle">
                      <span class="label">正在扫描的页面</span>
                      <span class="value">{{ statusData.currentUrl || '-' }}</span>
                    </div>
                  </div>
                  <div class="progress-percent">
                    <span class="percent-value">{{ Number(statusData.progressPercent || 0).toFixed(1) }}</span>
                    <span class="percent-symbol">%</span>
                  </div>
                </div>
                <el-progress :percentage="Number(statusData.progressPercent || 0)" :stroke-width="12" :show-text="false" status="success" striped striped-flow :duration="100" />
              </el-card>
              <el-card shadow="hover" class="traffic-card premium-card">
                <div class="traffic-content">
                  <!-- <div class="traffic-icon">🌐</div> -->
                   <!-- <el-icon size="45"><SortDown /></el-icon> -->
                    <svg t="1776647103715" class="icon" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" p-id="34327" width="50" height="50"><path d="M96 800m48 0l736 0q48 0 48 48l0 0q0 48-48 48l-736 0q-48 0-48-48l0 0q0-48 48-48Z" fill="#CCD9FF" p-id="34328"></path><path d="M800 160H224a128 128 0 0 0-128 128v320a128 128 0 0 0 128 128h576a128 128 0 0 0 128-128V288a128 128 0 0 0-128-128zM224 224h576a64 64 0 0 1 64 64v320a64 64 0 0 1-64 64H224a64 64 0 0 1-64-64V288a64 64 0 0 1 64-64z" fill="#4078FD" p-id="34329"></path><path d="M467.584 315.264c11.008-25.408 46.272-25.408 57.952-1.664l1.6 3.744 60.96 172.832 28-31.424a32 32 0 0 1 20.032-10.528L640 448h96a32 32 0 0 1 3.744 63.776L736 512h-81.664l-54.4 61.248a32 32 0 0 1-52.576-6.912l-1.536-3.68-51.936-147.2-33.472 77.28a32 32 0 0 1-25.152 18.976L431.04 512H288a32 32 0 0 1-3.744-63.776L288 448h122.048l57.536-132.736z" fill="#FF9000" p-id="34330"></path></svg>
                  <div>
                    <div class="traffic-title">流量消耗</div>
                    <div class="traffic-value">{{ formatBytes(statusData.recentTrafficBytes) }}</div>
                  </div>
                </div>
              </el-card>
            </div>

            <div class="section-header mt-24">
              <div class="section-title">{{ statusRangeTitle }}数据概览</div>
            </div>

            <el-row :gutter="16" class="dashboard-cards">
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">扫描域名</div>
                  <div class="card-value">{{ statusData.recentScannedDomainCount || 0 }}</div>
                </el-card>
              </el-col>
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">扫描页面</div>
                  <div class="card-value">{{ statusData.recentScannedPageCount || 0 }}</div>
                </el-card>
              </el-col>
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">通过量</div>
                  <div class="card-value text-success">{{ statusData.recentPassCount || 0 }}</div>
                </el-card>
              </el-col>
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">异常量</div>
                  <div class="card-value text-danger">{{ statusData.recentErrorCount || 0 }}</div>
                </el-card>
              </el-col>
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">可疑量</div>
                  <div class="card-value text-warning">{{ statusData.recentSuspiciousCount || 0 }}</div>
                </el-card>
              </el-col>
              <el-col :xs="12" :sm="8" :md="8" :lg="4" :xl="4" class="mb-16">
                <el-card shadow="hover" class="data-card small-card">
                  <div class="card-label">违规命中量</div>
                  <div class="card-value text-danger" style="font-weight: 800;">{{ statusData.recentViolationCount || 0 }}</div>
                </el-card>
              </el-col>
            </el-row>

            <el-card shadow="never" class="table-container mt-16">
              <template #header>
                <div class="card-header-title">近三日/历史数据统计</div>
              </template>
              <el-table :data="statusData.statistics || []" stripe>
                <el-table-column prop="date" label="日期" width="120" />
                <el-table-column prop="domainCount" label="扫描域名数量" />
                <el-table-column prop="pageCount" label="扫描页面数量" />
                <el-table-column prop="passCount" label="通过量" />
                <el-table-column prop="errorCount" label="异常量" />
                <el-table-column prop="suspiciousCount" label="可疑量" />
                <el-table-column prop="violationCount" label="违规命中量" />
                <el-table-column prop="trafficBytes" label="流量消耗">
                  <template #default="scope">{{ formatBytes(scope.row.trafficBytes) }}</template>
                </el-table-column>
              </el-table>
            </el-card>

            <el-card shadow="never" class="table-container mt-16">
              <template #header>
                <div class="card-header-title">实时任务队列</div>
              </template>
              <el-table :data="statusData.tasks || []" stripe>
                <el-table-column prop="fullDomain" label="域名" min-width="200" show-overflow-tooltip>
                  <template #default="scope">
                    <span class="font-bold">{{ scope.row.fullDomain || '-' }}</span>
                    <el-tag v-if="scope.row.nsTask" size="small" type="warning" class="ml-8" effect="dark">NS</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="targetPrefixes" label="目标前缀" min-width="160" show-overflow-tooltip>
                  <template #default="scope">{{ formatTargetPrefixes(scope.row.targetPrefixes, scope.row.nsTask) }}</template>
                </el-table-column>
                <el-table-column prop="currentUrl" label="扫描页面" min-width="240" show-overflow-tooltip />
                <el-table-column prop="taskStatus" label="状态" width="120">
                  <template #default="scope">
                    <el-tag :type="scope.row.taskStatus === 1 || (scope.row.startedAt && !scope.row.finishedAt) ? 'primary' : 'info'" effect="plain">
                      {{ taskStatusText(scope.row) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="nextScanAt" label="最早执行时间" width="205">
                  <template #default="scope">{{ formatDateTime(scope.row.nextScanAt) }}</template>
                </el-table-column>
                <el-table-column label="剩余等待" width="120">
                  <template #default="scope">
                    <span class="text-secondary">{{ taskWaitText(scope.row) }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="scannedPages" label="已扫描页面" width="100" />
                <el-table-column prop="elapsedSeconds" label="已扫描(秒)" width="100" />
                <el-table-column label="操作" width="100" fixed="right">
                  <template #default="scope">
                    <el-button link type="danger" @click="removeTask(scope.row.id)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </div>
        </el-tab-pane>

        <el-tab-pane label="扫描记录" name="records">
          <el-form :inline="true" class="filter-bar">
            <el-form-item label="关键词">
              <el-input v-model="recordQuery.keyword" placeholder="域名/用户名/URL" clearable />
            </el-form-item>
            <el-form-item label="扫描日期">
              <el-date-picker
                v-model="recordDateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
            <el-form-item label="结果">
              <el-select v-model="recordQuery.result" clearable style="width: 150px">
                <el-option label="通过" :value="0" />
                <el-option label="可疑" :value="1" />
                <el-option label="异常" :value="2" />
                <el-option label="抓取失败" :value="3" />
                <el-option label="违规命中" :value="4" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-checkbox v-model="pendingOnly">仅待处理</el-checkbox>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="queryRecords">查询</el-button>
              <el-button @click="resetRecordFilters">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table :data="recordList">
            <el-table-column prop="scanTime" label="扫描时间" width="180" />
            <el-table-column prop="fullDomain" label="域名" min-width="180" />
            <el-table-column prop="username" label="用户名" width="140" />
            <el-table-column prop="scanUrl" label="URL" min-width="220" show-overflow-tooltip />
            <el-table-column prop="httpStatus" label="状态码" width="90" />
            <el-table-column prop="trafficBytes" label="流量" width="120">
              <template #default="scope">{{ formatBytes(scope.row.trafficBytes) }}</template>
            </el-table-column>
            <el-table-column prop="keywordHitCount" label="命中数" width="100" />
            <el-table-column prop="scanResult" label="结果" width="120">
              <template #default="scope">{{ recordResultText(scope.row.scanResult) }}</template>
            </el-table-column>
            <el-table-column label="处理" width="120">
              <template #default="scope">
                <el-tag :type="recordHandleTagType(scope.row)">{{ recordHandleText(scope.row) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="220">
              <template #default="scope">
                <el-button link type="primary" @click="showRecord(scope.row)">详情</el-button>
                <el-button v-if="scope.row.scanResult !== 0 && !scope.row.handled" link type="success" @click="markHandled(scope.row.id)">标记已处理</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-row">
            <el-pagination v-model:current-page="recordQuery.page" v-model:page-size="recordQuery.size" layout="total, prev, pager, next" :total="recordTotal" @change="loadRecords" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="扫描设置" name="settings">
          <el-form label-width="220px">
            <el-form-item label="代理测试请求URL">
              <div class="settings-test-row">
                <el-input v-model="settings.proxyTestUrl" placeholder="例如：https://example.com/" clearable />
                <el-button :disabled="!proxyTestEnabled" :loading="proxyTesting" @click="runProxyTest">测试代理</el-button>
              </div>
            </el-form-item>
            <el-form-item label="crt.sh测试域名">
              <div class="settings-test-row">
                <el-input v-model="settings.crtTestDomain" placeholder="例如：os.kg" clearable />
                <el-button :disabled="!crtTestEnabled" :loading="crtTesting" @click="runCrtTest">测试crt.sh</el-button>
              </div>
            </el-form-item>
            <el-form-item label="单次扫描超时时间(秒)"><el-input-number v-model="settings.scanTimeoutSeconds" :min="1" /></el-form-item>
            <el-form-item label="每子域名保留通过记录数"><el-input-number v-model="settings.passRecordRetentionPerSubdomain" :min="1" /></el-form-item>
            <el-form-item label="扫描模式">
              <el-radio-group v-model="settings.scanMode">
                <el-radio :value="1">DNS操作后加入扫描任务</el-radio>
                <el-radio :value="2">循环扫描全部</el-radio>
                <el-radio :value="3">随机扫描</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="NS记录扫描模式">
              <el-select v-model="settings.nsScanMode" style="width: 320px">
                <el-option label="按前缀列表扫描" :value="1" />
                <el-option label="通过 crt.sh 获取子域名列表" :value="2" />
                <el-option label="crt.sh + 前缀列表" :value="3" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="showNsPrefixFields" label="扫描前缀列表"><el-input v-model="settings.subdomainPrefixesText" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="操作后延时秒数"><el-input-number v-model="settings.operationDelaySeconds" :min="0" /></el-form-item>
            <el-form-item label="NS记录延时扫描分钟数"><el-input-number v-model="settings.nsOperationDelayMinutes" :min="0" /></el-form-item>
            <el-form-item label="NS记录延时重扫">
              <el-switch v-model="settings.nsDelayedRescanEnabledBool" :disabled="!canEnableOperationDelayedRescan" />
            </el-form-item>
            <el-form-item label="常规记录异常重扫">
              <el-switch v-model="settings.regularDelayedRescanEnabledBool" :disabled="!canEnableOperationDelayedRescan" />
            </el-form-item>
            <template v-if="showNsCrtFields">
              <el-form-item label="crt.sh 请求模式">
                <el-radio-group v-model="settings.nsCrtRequestMode">
                  <el-radio :value="1">Web API</el-radio>
                  <el-radio :value="2">PostgreSQL 数据库</el-radio>
                  <el-radio :value="3">综合模式</el-radio>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="crt.sh 使用代理">
                <el-switch v-model="settings.nsCrtProxyEnabledBool" :disabled="nsCrtProxyDisabled" />
              </el-form-item>
              <el-form-item label="crt.sh 失败重试次数"><el-input-number v-model="settings.nsCrtRetryCount" :min="0" /></el-form-item>
              <el-form-item label="crt.sh 最大扫描数量"><el-input-number v-model="settings.nsCrtMaxDomainCount" :min="1" /></el-form-item>
            </template>
            <el-form-item label="最低任务数量"><el-input-number v-model="settings.minTaskCount" :min="1" /></el-form-item>
            <el-form-item label="最低补任务间隔秒数"><el-input-number v-model="settings.minTaskIntervalSeconds" :min="0" /></el-form-item>
            <el-form-item label="自动扫描路径列表"><el-input v-model="settings.autoScanPathsText" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="可疑阈值"><el-input-number v-model="settings.suspiciousKeywordThreshold" :min="1" /></el-form-item>
            <el-form-item label="违规阈值"><el-input-number v-model="settings.violationKeywordThreshold" :min="1" /></el-form-item>
            <el-form-item label="违规动作">
              <el-select v-model="settings.violationAction" style="width: 260px">
                <el-option label="不操作" :value="0" />
                <el-option label="冻结域名" :value="1" />
                <el-option label="暂停违规解析" :value="2" />
                <el-option label="域名禁止操作" :value="3" />
                <el-option label="暂停违规解析+域名禁止操作" :value="4" />
              </el-select>
            </el-form-item>
            <el-form-item label="跟随重定向"><el-switch v-model="settings.redirectFollowEnabledBool" /></el-form-item>
            <el-form-item label="启用URL跟随"><el-switch v-model="settings.urlFollowEnabledBool" /></el-form-item>
            <el-form-item label="每域名最大URL跟随数"><el-input-number v-model="settings.maxUrlFollowCount" :min="1" /></el-form-item>
            <el-form-item label="代理启用"><el-switch v-model="settings.proxyEnabledBool" /></el-form-item>
            <el-form-item v-if="settings.proxyEnabledBool" label="代理服务商">
              <el-select v-model="settings.proxyProvider" style="width: 260px">
                <el-option label="Bright Data" value="brightdata" />
              </el-select>
            </el-form-item>
            <template v-if="settings.proxyEnabledBool && settings.proxyProvider === 'brightdata'">
              <el-form-item label="代理主机"><el-input v-model="settings.proxyHost" /></el-form-item>
              <el-form-item label="代理端口"><el-input-number v-model="settings.proxyPort" :min="0" /></el-form-item>
              <el-form-item label="代理用户名"><el-input v-model="settings.proxyUsername" /></el-form-item>
              <el-form-item label="代理密码"><el-input v-model="settings.proxyPassword" show-password /></el-form-item>
            </template>
            <el-form-item label="违规词列表">
              <el-input
                v-model="settings.keywordsText"
                type="textarea"
                :rows="8"
                placeholder="每行或逗号分隔一个违规词，例如：违规词1\n违规词2"
              />
            </el-form-item>
            <el-form-item label="域名白名单配置">
              <el-input
                v-model="settings.domainWhitelistText"
                type="textarea"
                :rows="6"
                placeholder="支持规则：a.com,b.com 精确跳过；*.a.com 跳过所有子域名；a.com:违规词1,b.com:违规词2:违规词3 按域名忽略违规词"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveSettings">保存设置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="recordDialogVisible" title="扫描记录详情" width="900px">
      <div v-if="currentRecord">
        <p><strong>域名：</strong>{{ currentRecord.fullDomain }}</p>
        <p><strong>用户名：</strong>{{ currentRecord.username || '-' }}</p>
        <p><strong>URL：</strong>{{ currentRecord.scanUrl }}</p>
        <p><strong>状态码：</strong>{{ currentRecord.httpStatus ?? '-' }}</p>
        <p><strong>流量：</strong>{{ formatBytes(currentRecord.trafficBytes) }}</p>
        <p><strong>结果：</strong>{{ recordResultText(currentRecord.scanResult) }}</p>
        <p><strong>纯文本内容：</strong></p>
        <el-input :model-value="currentRecord.plainTextContent || currentRecord.errorMessage || '-'" type="textarea" :rows="8" readonly />
        <div class="mt-16"><strong>命中片段：</strong></div>
        <el-collapse>
          <el-collapse-item v-for="hit in currentRecord.hits || []" :key="hit.id" :title="`${hit.keyword}（${hit.hitCount}）`">
            <el-input :model-value="hit.snippetContent || '-'" type="textarea" :rows="3" readonly />
            <el-input class="mt-12" :model-value="hit.extendedContent || '-'" type="textarea" :rows="5" readonly />
          </el-collapse-item>
        </el-collapse>
      </div>
    </el-dialog>

    <el-dialog v-model="taskDialogVisible" title="手动添加扫描任务" width="720px">
      <el-form :inline="true" class="filter-bar">
        <el-form-item label="关键词">
          <el-input v-model="taskSearchKeyword" placeholder="输入域名或用户名" clearable @keyup.enter="loadTaskCandidates" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadTaskCandidates">搜索</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="taskCandidates" max-height="360" v-loading="taskCandidatesLoading">
        <el-table-column prop="fullDomain" label="域名" min-width="220" />
        <el-table-column prop="username" label="用户" width="140" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'warning'">{{ scope.row.status === 1 ? '正常' : '非正常' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="scope">
            <el-button link type="primary" @click="addTask(scope.row.id)">添加</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="taskQuery.page"
          v-model:page-size="taskQuery.size"
          layout="total, prev, pager, next"
          :total="taskCandidateTotal"
          @change="loadTaskCandidates"
        />
      </div>
    </el-dialog>

    <el-dialog v-model="testResultDialogVisible" title="测试结果" width="760px">
      <el-input :model-value="testResultText" type="textarea" :rows="18" readonly />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteContentReviewTask,
  enqueueContentReviewTask,
  getContentReviewRecords,
  getContentReviewSettings,
  getContentReviewStatus,
  handleContentReviewRecord,
  saveContentReviewSettings,
  testContentReviewCrt,
  testContentReviewProxy,
  toggleContentReviewScanner,
  type ContentReviewStatus,
  type ContentReviewTaskItem,
  type ContentScanRecord
} from '@/api/admin-content-review'
import { getSubdomainList, type AdminSubdomain } from '@/api/admin-domain'

function formatDate(date: Date) {
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatTargetPrefixes(value?: string, nsTask?: boolean) {
  if (nsTask) return 'NS模式展开'
  if (!value) return '@'
  return value.split(/[\n,]/).map(item => item.trim()).filter(Boolean).join('、') || '@'
}

function defaultRecentRange(): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - 2)
  return [formatDate(start), formatDate(end)]
}

function formatBytes(value?: number | null) {
  const bytes = Number(value || 0)
  if (bytes <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let size = bytes
  let unitIndex = 0
  while (size >= 1024 && unitIndex < units.length - 1) {
    size /= 1024
    unitIndex += 1
  }
  return `${size.toFixed(size >= 100 || unitIndex === 0 ? 0 : size >= 10 ? 1 : 2)} ${units[unitIndex]}`
}

function formatDateTime(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  const hour = `${date.getHours()}`.padStart(2, '0')
  const minute = `${date.getMinutes()}`.padStart(2, '0')
  const second = `${date.getSeconds()}`.padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

function formatDurationSeconds(totalSeconds: number) {
  const seconds = Math.max(0, Math.floor(totalSeconds))
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const remainSeconds = seconds % 60
  if (hours > 0) {
    return `${hours}时${String(minutes).padStart(2, '0')}分${String(remainSeconds).padStart(2, '0')}秒`
  }
  if (minutes > 0) {
    return `${minutes}分${String(remainSeconds).padStart(2, '0')}秒`
  }
  return `${remainSeconds}秒`
}

const activeTab = ref('status')
const saving = ref(false)
const statusData = reactive<Partial<ContentReviewStatus>>({ statistics: [], tasks: [] })
const recordList = ref<ContentScanRecord[]>([])
const recordTotal = ref(0)
const pendingOnly = ref(false)
const recordDialogVisible = ref(false)
const currentRecord = ref<ContentScanRecord | null>(null)
const timer = ref<number | null>(null)
const clockTimer = ref<number | null>(null)
const currentTimestamp = ref(Date.now())
const taskDialogVisible = ref(false)
const taskSearchKeyword = ref('')
const taskCandidatesLoading = ref(false)
const taskCandidates = ref<AdminSubdomain[]>([])
const taskCandidateTotal = ref(0)
const proxyTesting = ref(false)
const crtTesting = ref(false)
const testResultDialogVisible = ref(false)
const testResultText = ref('')
const statusDateRange = ref<[string, string] | []>(defaultRecentRange())
const recordDateRange = ref<[string, string] | []>([])

const recordQuery = reactive({ page: 1, size: 10, keyword: '', result: undefined as number | undefined })
const taskQuery = reactive({ page: 1, size: 10 })
const settings = reactive({
  scanTimeoutSeconds: 15,
  passRecordRetentionPerSubdomain: 20,
  scanMode: 1,
  nsScanMode: 1,
  nsCrtRequestMode: 1,
  subdomainPrefixesText: '@\nwww',
  operationDelaySeconds: 10,
  nsOperationDelayMinutes: 5,
  nsDelayedRescanEnabledBool: false,
  regularDelayedRescanEnabledBool: false,
  nsCrtProxyEnabledBool: false,
  nsCrtRetryCount: 0,
  nsCrtMaxDomainCount: 20,
  minTaskCount: 3,
  minTaskIntervalSeconds: 10,
  autoScanPathsText: '/\n/index',
  suspiciousKeywordThreshold: 1,
  violationKeywordThreshold: 2,
  violationAction: 0,
  redirectFollowEnabledBool: true,
  urlFollowEnabledBool: false,
  maxUrlFollowCount: 5,
  redirectMaxCount: 3,
  proxyEnabledBool: false,
  proxyProvider: 'brightdata',
  proxyHost: 'brd.superproxy.io',
  proxyPort: 0,
  proxyUsername: '',
  proxyPassword: '',
  keywordsText: '',
  domainWhitelistText: '',
  proxyTestUrl: '',
  crtTestDomain: ''
})

const runtimeText = computed(() => {
  if (statusData.runtimeStatus === 1) return '扫描中'
  if (statusData.runtimeStatus === 2) return '已关闭'
  return '空闲'
})

const runtimeColor = computed(() => {
  if (statusData.runtimeStatus === 1) return '#e6a23c'
  if (statusData.runtimeStatus === 2) return ''
  return '#67c23a'
})

const statusRangeTitle = computed(() => {
  if (!statusDateRange.value.length) return '近三天'
  const [start, end] = statusDateRange.value
  if (start === end) return `${start} `
  return `${start} 至 ${end} `
})

const showBrightdataFields = computed(() => settings.proxyEnabledBool && settings.proxyProvider === 'brightdata')
const showNsPrefixFields = computed(() => settings.nsScanMode === 1 || settings.nsScanMode === 3)
const showNsCrtFields = computed(() => settings.nsScanMode === 2 || settings.nsScanMode === 3)
const canEnableOperationDelayedRescan = computed(() => settings.scanMode === 1)
const nsCrtCanUseHttp = computed(() => settings.nsCrtRequestMode !== 2)
const nsCrtProxyDisabled = computed(() => !nsCrtCanUseHttp.value || !showBrightdataFields.value)
const proxyTestEnabled = computed(() => settings.proxyEnabledBool && showBrightdataFields.value && !!settings.proxyTestUrl.trim())
const crtTestEnabled = computed(() => showNsCrtFields.value && !!settings.crtTestDomain.trim())

const splitLines = (value: string) => value.split(/[\n,]/).map(item => item.trim()).filter(Boolean)

const buildSettingsPayload = () => {
  const proxyProvider = settings.proxyEnabledBool ? settings.proxyProvider || 'brightdata' : ''
  const proxyHost = showBrightdataFields.value ? (settings.proxyHost || 'brd.superproxy.io') : ''
  return {
    scanTimeoutSeconds: settings.scanTimeoutSeconds,
    passRecordRetentionPerSubdomain: settings.passRecordRetentionPerSubdomain,
    scanMode: settings.scanMode,
    nsScanMode: settings.nsScanMode,
    nsCrtRequestMode: showNsCrtFields.value ? settings.nsCrtRequestMode : 1,
    subdomainPrefixes: showNsPrefixFields.value ? splitLines(settings.subdomainPrefixesText) : [],
    operationDelaySeconds: settings.operationDelaySeconds,
    nsOperationDelayMinutes: settings.nsOperationDelayMinutes,
    nsDelayedRescanEnabled: canEnableOperationDelayedRescan.value && settings.nsDelayedRescanEnabledBool ? 1 : 0,
    regularDelayedRescanEnabled: canEnableOperationDelayedRescan.value && settings.regularDelayedRescanEnabledBool ? 1 : 0,
    nsCrtProxyEnabled: showNsCrtFields.value && nsCrtCanUseHttp.value && showBrightdataFields.value && settings.nsCrtProxyEnabledBool ? 1 : 0,
    nsCrtRetryCount: showNsCrtFields.value ? settings.nsCrtRetryCount : 0,
    nsCrtMaxDomainCount: showNsCrtFields.value ? settings.nsCrtMaxDomainCount : 20,
    minTaskCount: settings.minTaskCount,
    minTaskIntervalSeconds: settings.minTaskIntervalSeconds,
    autoScanPaths: splitLines(settings.autoScanPathsText),
    suspiciousKeywordThreshold: settings.suspiciousKeywordThreshold,
    violationKeywordThreshold: settings.violationKeywordThreshold,
    violationAction: settings.violationAction,
    redirectFollowEnabled: settings.redirectFollowEnabledBool ? 1 : 0,
    urlFollowEnabled: settings.urlFollowEnabledBool ? 1 : 0,
    maxUrlFollowCount: settings.maxUrlFollowCount,
    redirectMaxCount: settings.redirectMaxCount,
    proxyEnabled: settings.proxyEnabledBool ? 1 : 0,
    proxyProvider,
    proxyHost,
    proxyPort: showBrightdataFields.value ? settings.proxyPort : 0,
    proxyUsername: showBrightdataFields.value ? settings.proxyUsername : '',
    proxyPassword: showBrightdataFields.value ? settings.proxyPassword : '',
    keywordsText: settings.keywordsText,
    domainWhitelistText: settings.domainWhitelistText,
    proxyTestUrl: settings.proxyTestUrl,
    crtTestDomain: settings.crtTestDomain
  }
}

const showTestResult = (title: string, payload: unknown) => {
  testResultText.value = `${title}\n\n${JSON.stringify(payload, null, 2)}`
  testResultDialogVisible.value = true
}

const loadStatus = async () => {
  const [startDate, endDate] = statusDateRange.value.length ? statusDateRange.value : defaultRecentRange()
  const res = await getContentReviewStatus({ startDate, endDate })
  Object.assign(statusData, res)
}

const loadRecords = async () => {
  const [startDate, endDate] = recordDateRange.value.length ? recordDateRange.value : []
  const res = await getContentReviewRecords({
    page: recordQuery.page,
    size: recordQuery.size,
    keyword: recordQuery.keyword || undefined,
    result: recordQuery.result,
    pendingOnly: pendingOnly.value ? 1 : undefined,
    startDate,
    endDate
  })
  recordList.value = res.records
  recordTotal.value = Number(res.total)
}

const loadSettings = async () => {
  const res = await getContentReviewSettings()
  settings.scanTimeoutSeconds = Number(res.content_review_timeout_seconds || 15)
  settings.passRecordRetentionPerSubdomain = Number(res.content_review_pass_record_retention || 20)
  settings.scanMode = Number(res.content_review_scan_mode || 1)
  settings.nsScanMode = Number(res.content_review_ns_scan_mode || 1)
  settings.nsCrtRequestMode = Number(res.content_review_ns_crt_request_mode || 1)
  settings.subdomainPrefixesText = (res.content_review_subdomain_prefixes || '@,www').split(',').join('\n')
  settings.operationDelaySeconds = Number(res.content_review_operation_delay_seconds || 10)
  settings.nsOperationDelayMinutes = Number(res.content_review_ns_operation_delay_minutes || 5)
  settings.nsDelayedRescanEnabledBool = settings.scanMode === 1 && res.content_review_ns_delayed_rescan_enabled === 'true'
  settings.regularDelayedRescanEnabledBool = settings.scanMode === 1 && res.content_review_regular_delayed_rescan_enabled === 'true'
  settings.nsCrtProxyEnabledBool = settings.nsCrtRequestMode === 2 ? false : res.content_review_ns_crt_proxy_enabled === 'true'
  settings.nsCrtRetryCount = Number(res.content_review_ns_crt_retry_count || 0)
  settings.nsCrtMaxDomainCount = Number(res.content_review_ns_crt_max_domain_count || 20)
  settings.minTaskCount = Number(res.content_review_min_task_count || 3)
  settings.minTaskIntervalSeconds = Number(res.content_review_min_task_interval_seconds || 10)
  settings.autoScanPathsText = (res.content_review_auto_paths || '/,/index').split(',').join('\n')
  settings.suspiciousKeywordThreshold = Number(res.content_review_suspicious_threshold || 1)
  settings.violationKeywordThreshold = Number(res.content_review_violation_threshold || 2)
  settings.violationAction = Number(res.content_review_violation_action || 0)
  settings.redirectFollowEnabledBool = res.content_review_redirect_follow_enabled === 'true'
  settings.urlFollowEnabledBool = res.content_review_url_follow_enabled === 'true'
  settings.maxUrlFollowCount = Number(res.content_review_max_url_follow_count || 5)
  settings.redirectMaxCount = Number(res.content_review_redirect_max_count || 3)
  settings.proxyEnabledBool = res.content_review_proxy_enabled === 'true'
  settings.proxyProvider = res.content_review_proxy_provider || 'brightdata'
  settings.proxyHost = res.content_review_proxy_host || 'brd.superproxy.io'
  settings.proxyPort = Number(res.content_review_proxy_port || 0)
  settings.proxyUsername = res.content_review_proxy_username || ''
  settings.proxyPassword = res.content_review_proxy_password || ''
  settings.keywordsText = res.content_review_keywords || ''
  settings.domainWhitelistText = res.content_review_domain_whitelist || ''
}

const refreshAll = async () => {
  await Promise.all([loadStatus(), loadRecords(), loadSettings()])
}

const queryStatus = async () => {
  await loadStatus()
}

const queryRecords = async () => {
  recordQuery.page = 1
  await loadRecords()
}

const resetStatusRange = async () => {
  statusDateRange.value = defaultRecentRange()
  await loadStatus()
}

const resetRecordFilters = async () => {
  recordQuery.page = 1
  recordQuery.keyword = ''
  recordQuery.result = undefined
  pendingOnly.value = false
  recordDateRange.value = []
  await loadRecords()
}

const handleToggle = async (enabled: string | number | boolean) => {
  const isEnable = Boolean(enabled)
  try {
    await ElMessageBox.confirm(`确认${isEnable ? '开启' : '关闭'}内容审查扫描吗？`, '确认操作', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await toggleContentReviewScanner(isEnable)
  ElMessage.success(`扫描状态已${isEnable ? '开启' : '关闭'}`)
  await loadStatus()
}

const removeTask = async (id: number) => {
  try {
    await ElMessageBox.confirm('确认删除该扫描任务吗？此操作不可恢复。', '确认删除', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await deleteContentReviewTask(id)
  ElMessage.success('任务已删除')
  await loadStatus()
}

const markHandled = async (id: number) => {
  await ElMessageBox.confirm('确认将该记录标记为已处理吗？', '确认处理', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  })
  await handleContentReviewRecord(id)
  ElMessage.success('已标记处理')
  await loadRecords()
}

const showRecord = (record: ContentScanRecord) => {
  currentRecord.value = record
  recordDialogVisible.value = true
}

const loadTaskCandidates = async () => {
  taskCandidatesLoading.value = true
  try {
    const res = await getSubdomainList({
      page: taskQuery.page,
      size: taskQuery.size,
      keyword: taskSearchKeyword.value || undefined,
      status: 1
    })
    taskCandidates.value = res.list
    taskCandidateTotal.value = Number(res.total || 0)
  } finally {
    taskCandidatesLoading.value = false
  }
}

const openTaskDialog = async () => {
  taskDialogVisible.value = true
  taskQuery.page = 1
  await loadTaskCandidates()
}

const addTask = async (subdomainId: string | number) => {
  await enqueueContentReviewTask(subdomainId)
  ElMessage.success('扫描任务已添加')
  await Promise.all([loadStatus(), loadTaskCandidates()])
}

const runProxyTest = async () => {
  proxyTesting.value = true
  try {
    const res = await testContentReviewProxy(buildSettingsPayload())
    showTestResult('代理测试结果', res)
  } finally {
    proxyTesting.value = false
  }
}

const runCrtTest = async () => {
  crtTesting.value = true
  try {
    const res = await testContentReviewCrt(buildSettingsPayload())
    showTestResult('crt.sh测试结果', res)
  } finally {
    crtTesting.value = false
  }
}

const saveSettings = async () => {
  saving.value = true
  try {
    await saveContentReviewSettings(buildSettingsPayload())
    ElMessage.success('设置已保存')
  } finally {
    saving.value = false
  }
}

const taskStatusText = (task: { taskStatus?: number; startedAt?: string; finishedAt?: string; nextScanAt?: string }) => {
  if (task.taskStatus === 1 || (task.startedAt && !task.finishedAt)) return '扫描中'
  if (task.taskStatus === 0 && task.nextScanAt) {
    const nextTime = new Date(task.nextScanAt).getTime()
    if (!Number.isNaN(nextTime) && nextTime > currentTimestamp.value) {
      return '等待中'
    }
  }
  return ({ 0: '待扫描', 2: '已完成', 3: '失败', 4: '已关闭' }[task.taskStatus || 0] || '未知')
}
const taskWaitText = (task: ContentReviewTaskItem) => {
  if (task.taskStatus !== 0) return '-'
  if (!task.nextScanAt) return '排队中'
  const nextTime = new Date(task.nextScanAt).getTime()
  if (Number.isNaN(nextTime)) return '-'
  const remainSeconds = Math.ceil((nextTime - currentTimestamp.value) / 1000)
  if (remainSeconds > 0) {
    return formatDurationSeconds(remainSeconds)
  }
  return '排队中'
}
const recordResultText = (status: number) => ({ 0: '通过', 1: '可疑', 2: '异常', 3: '抓取失败', 4: '违规命中' }[status] || '未知')
const recordHandleText = (record: { scanResult?: number; handled?: number }) => {
  if (record.scanResult === 0) return '无需处理'
  return record.handled ? '已处理' : '未处理'
}
const recordHandleTagType = (record: { scanResult?: number; handled?: number }) => {
  if (record.scanResult === 0) return 'info'
  return record.handled ? 'success' : 'warning'
}

onMounted(async () => {
  await refreshAll()
  clockTimer.value = window.setInterval(() => {
    currentTimestamp.value = Date.now()
  }, 1000)
  timer.value = window.setInterval(() => {
    currentTimestamp.value = Date.now()
    loadStatus()
    if (activeTab.value === 'records') {
      loadRecords()
    }
  }, 5000)
})

onBeforeUnmount(() => {
  if (timer.value) {
    window.clearInterval(timer.value)
  }
  if (clockTimer.value) {
    window.clearInterval(clockTimer.value)
  }
})
</script>

<style scoped>
.content-review-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}
.dashboard-container {
  background: #f5f7fa;
  padding: 16px;
  border-radius: 8px;
}
.filter-section {
  background: #ffffff;
  padding: 16px 20px 0 20px;
  border-radius: 12px;
  margin-bottom: 20px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
}
.custom-filter {
  display: flex;
  flex-wrap: wrap;
}
.shadow-btn {
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
  transition: all 0.3s;
}
.shadow-btn:hover {
  /* transform: translateY(-1px); */
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}
.ml-auto {
  margin-left: auto;
}
.section-header {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
}
.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  position: relative;
  padding-left: 12px;
}
.section-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 16px;
  background: #409eff;
  border-radius: 2px;
}
.dashboard-cards {
  margin-bottom: 20px;
}
.data-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05) !important;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  position: relative;
  overflow: hidden;
}
.data-card:hover {
  /* transform: translateY(-2px); */
  box-shadow: 0 8px 24px 0 rgba(0, 0, 0, 0.08) !important;
}
.data-card.is-active::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: linear-gradient(90deg, #409eff, #67c23a);
}
.card-body {
  padding: 8px 4px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.card-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}
.card-value {
  font-size: 24px;
  font-weight: 700;
  color: #303133;
}
.small-card .card-value {
  font-size: 20px;
}
.text-primary { color: #409eff !important; }
.text-success { color: #67c23a !important; }
.text-warning { color: #e6a23c !important; }
.text-danger { color: #f56c6c !important; }
.text-info { color: #909399 !important; }

.status-overview-row {
  display: flex;
  gap: 16px;
  align-items: stretch;
}
.premium-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05) !important;
}
.progress-card {
  flex: 1;
}
.progress-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.progress-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.progress-title, .progress-subtitle {
  display: flex;
  align-items: center;
  gap: 8px;
}
.label {
  font-size: 13px;
  color: #909399;
  background: #f0f2f5;
  padding: 2px 8px;
  border-radius: 4px;
}
.value {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.progress-percent {
  display: flex;
  align-items: baseline;
  color: #67c23a;
}
.percent-value {
  font-size: 32px;
  font-weight: 800;
  line-height: 1;
}
.percent-symbol {
  font-size: 16px;
  font-weight: 600;
  margin-left: 2px;
}
.traffic-card {
  width: 280px;
  flex: 0 0 280px;
}
.traffic-content {
  display: flex;
  align-items: center;
  gap: 16px;
  height: 100%;
  padding: 12px 0;
  justify-content: center;
}
.traffic-icon {
  font-size: 40px;
  opacity: 0.8;
}
.traffic-title {
  color: #909399;
  font-size: 14px;
  margin-bottom: 4px;
}
.traffic-value {
  font-size: 28px;
  font-weight: 800;
  color: #409eff;
  line-height: 1.2;
  font-family: 'title';
}

.table-container {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05) !important;
  overflow: hidden;
}
.card-header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.font-bold {
  font-weight: 600;
}
.text-secondary {
  color: #909399;
}

.mt-12 {
  margin-top: 12px;
}
.mt-16 {
  margin-top: 16px;
}
.mt-24 {
  margin-top: 24px;
}
.filter-bar {
  margin-bottom: 16px;
}
.pagination-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.settings-test-row {
  width: 100%;
  display: flex;
  gap: 12px;
}
.mb-16 {
  margin-bottom: 16px;
}

@media screen and (max-width: 768px) {
  .status-overview-row {
    flex-direction: column;
  }
  .traffic-card {
    width: 100%;
    flex: 1 1 auto;
  }
}
</style>

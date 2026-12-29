<template>
  <div class="settings-page">
    <header class="page-header">
      <div class="header-content">
        <h1>系统设置</h1>
        <p>管理平台全局配置、安全策略与通知选项</p>
      </div>
      <el-button type="primary" round :loading="saving" :icon="Check" @click="handleSave">
        保存配置
      </el-button>
    </header>

    <div class="settings-shell" :class="{ 'is-loading': loading }">
      <aside class="settings-nav" aria-label="设置分类">
        <button
          v-for="category in categories"
          :key="category.name"
          type="button"
          class="nav-item"
          :class="{ 'is-active': activeTab === category.name }"
          @click="activeTab = category.name"
        >
          <span class="nav-item__icon" aria-hidden="true">
            <el-icon><component :is="getCategoryIcon(category.name)" /></el-icon>
          </span>
          <span class="nav-item__label">{{ category.label }}</span>
        </button>
      </aside>

      <main class="settings-main">
        <div v-if="loading" class="settings-skeleton" aria-hidden="true">
          <div class="skeleton-line skeleton-line--title" />
          <div class="skeleton-line skeleton-line--subtitle" />
          <div v-for="i in 5" :key="i" class="skeleton-row" />
        </div>

        <template v-else>
          <header class="section-intro">
            <div class="section-intro__icon" aria-hidden="true">
              <el-icon><component :is="getCategoryIcon(activeTab)" /></el-icon>
            </div>
            <div>
              <h2>{{ currentCategoryMeta.label }}</h2>
              <p>{{ currentCategoryMeta.description }}</p>
            </div>
          </header>

          <!-- 后台账号 -->
          <section v-if="activeTab === 'admin-account'" class="admin-panel" aria-label="后台账号安全">
            <div class="notice-banner">
              <el-icon aria-hidden="true"><InfoFilled /></el-icon>
              <span>账号相关开关修改后，请点击右上角「保存配置」生效。</span>
            </div>

            <div class="admin-grid">
              <article class="surface-card">
                <header class="surface-card__head">
                  <h3>账号信息</h3>
                  <p>修改后台登录用户名与查看绑定邮箱</p>
                </header>
                <el-form label-position="top" class="surface-form">
                  <el-form-item label="用户名">
                    <div class="inline-form-row">
                      <el-input v-model="adminUsername" placeholder="请输入后台用户名" />
                      <el-button type="primary" :loading="updatingUsername" @click="handleChangeAdminUsername">
                        保存用户名
                      </el-button>
                    </div>
                  </el-form-item>
                  <el-form-item label="当前邮箱">
                    <el-input :model-value="adminProfile.email" readonly />
                  </el-form-item>
                </el-form>
              </article>

              <article class="surface-card">
                <header class="surface-card__head">
                  <h3>安全操作</h3>
                  <p>登录验证、双重认证与凭据管理</p>
                </header>
                <div class="security-list">
                  <div class="setting-row setting-row--compact">
                    <div class="setting-row__meta">
                      <div class="setting-row__label">登录验证邮箱 / OTP</div>
                      <div class="setting-row__hint">
                        开启后需用户名/邮箱 + 验证码或 TOTP；关闭后仅需密码。
                      </div>
                    </div>
                    <el-switch
                      v-model="formModel['admin_login_verification_enabled']"
                      active-value="true"
                      inactive-value="false"
                    />
                  </div>

                  <div class="setting-row setting-row--compact">
                    <div class="setting-row__meta">
                      <div class="setting-row__label">TOTP 双重验证</div>
                      <div class="setting-row__hint">
                        当前状态：{{ adminProfile.twoFactorEnabled ? '已启用' : '未启用' }}
                      </div>
                    </div>
                    <div class="inline-form-row compact-row">
                      <el-tag :type="adminProfile.twoFactorEnabled ? 'success' : 'info'" round>
                        {{ adminProfile.twoFactorEnabled ? '已启用' : '未启用' }}
                      </el-tag>
                      <el-button type="primary" plain round @click="handleAdminTwoFactorAction">
                        {{ adminProfile.twoFactorEnabled ? '关闭 TOTP' : '启用 TOTP' }}
                      </el-button>
                    </div>
                  </div>

                  <div class="security-actions">
                    <el-button type="primary" plain round @click="passwordDialogVisible = true">修改密码</el-button>
                    <el-button type="primary" plain round @click="emailDialogVisible = true">修改邮箱</el-button>
                  </div>
                </div>
              </article>
            </div>
          </section>

          <!-- 邮件测试 -->
          <section v-if="activeTab === 'mail'" class="mail-test-card" aria-label="测试邮件">
            <div class="mail-test-card__head">
              <div class="mail-test-card__icon" aria-hidden="true">
                <el-icon><Promotion /></el-icon>
              </div>
              <div>
                <h3>测试邮件发送</h3>
                <p>保存 SMTP 配置并启用邮件功能后，可向指定地址发送测试邮件。</p>
              </div>
            </div>
            <div class="mail-test-row">
              <el-input
                v-model="testEmailAddress"
                placeholder="请输入测试邮箱地址"
                class="mail-test-input"
              />
              <el-tooltip :content="testEmailTooltip" :disabled="canSendTestEmail">
                <span class="mail-test-button-wrapper">
                  <el-button
                    type="primary"
                    round
                    :loading="testingEmail"
                    :disabled="!canSendTestEmail"
                    @click="handleTestEmail"
                  >
                    测试发送
                  </el-button>
                </span>
              </el-tooltip>
            </div>
          </section>

          <!-- 配置项列表 -->
          <section v-if="currentConfigs.length" class="settings-panel" aria-label="配置项">
            <div class="settings-list">
              <article
                v-for="config in currentConfigs"
                :key="config.configKey"
                class="setting-row"
                :class="{ 'setting-row--stacked': isStackedControl(config) }"
              >
                <div class="setting-row__meta">
                  <div class="setting-row__label">{{ config.description }}</div>
                  <code class="setting-row__key">{{ config.configKey }}</code>
                  <p v-if="getConfigExtraHint(config)" class="setting-row__hint">{{ getConfigExtraHint(config) }}</p>
                </div>

                <div class="setting-row__control">
                  <!-- Boolean -->
                  <el-switch
                    v-if="config.configType === 'boolean'"
                    v-model="formModel[config.configKey]"
                    active-value="true"
                    inactive-value="false"
                    @change="handleBooleanConfigChangeWrapper"
                  />

                  <!-- Long ID number -->
                  <el-input
                    v-else-if="config.configType === 'number' && config.configKey === 'external_domain_upstream_account_id'"
                    v-model="formModel[config.configKey]"
                    placeholder="请输入 DNS 账号 ID"
                    class="control-input"
                    inputmode="numeric"
                  />

                  <!-- Number -->
                  <el-input-number
                    v-else-if="config.configType === 'number'"
                    v-model="formModel[config.configKey]"
                    :controls="false"
                    class="control-number"
                  />

                  <!-- prefix_length_range -->
                  <template v-else-if="config.configKey === 'prefix_length_range'">
                    <el-input
                      v-model="formModel[config.configKey]"
                      placeholder="格式：最小值-最大值，例如：2-63"
                      class="control-input"
                      @blur="validatePrefixLengthRange"
                      @input="validatePrefixLengthRange"
                    />
                    <div v-if="prefixLengthRangeError" class="error-tip">{{ prefixLengthRangeError }}</div>
                  </template>

                  <!-- captcha_provider -->
                  <el-select
                    v-else-if="config.configKey === 'captcha_provider'"
                    v-model="formModel[config.configKey]"
                    placeholder="选择人机验证组件"
                    class="control-full"
                  >
                    <el-option label="Cloudflare Turnstile" value="turnstile" />
                    <el-option label="hCaptcha" value="hcaptcha" />
                  </el-select>

                  <!-- DNS query primary -->
                  <el-select
                    v-else-if="config.configKey === 'external_domain_dns_query_primary' || config.configKey === 'e_alias_dns_query_primary'"
                    v-model="formModel[config.configKey]"
                    placeholder="选择首选 DNS 查询接口"
                    class="control-full"
                  >
                    <el-option
                      v-for="option in externalDomainDnsQueryPrimaryOptions"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                    />
                  </el-select>

                  <!-- DNS query fallback -->
                  <el-select
                    v-else-if="config.configKey === 'external_domain_dns_query_fallback' || config.configKey === 'e_alias_dns_query_fallback'"
                    v-model="formModel[config.configKey]"
                    placeholder="选择备选 DNS 查询接口"
                    class="control-full"
                  >
                    <el-option
                      v-for="option in externalDomainDnsQueryFallbackOptions"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                    />
                  </el-select>

                  <!-- turnstile_pages -->
                  <el-select
                    v-else-if="config.configKey === 'turnstile_pages'"
                    v-model="formModel[config.configKey]"
                    multiple
                    placeholder="选择启用验证的页面"
                    class="control-full"
                  >
                    <el-option label="用户登录" value="login" />
                    <el-option label="用户注册" value="register" />
                    <el-option label="后台登录" value="admin_login" />
                    <el-option label="域名申请" value="domain_apply" />
                    <el-option label="转移申请" value="domain_transfer_apply" />
                    <el-option label="前台滥用举报" value="abuse_report" />
                    <el-option label="工单提交" value="ticket_create" />
                    <el-option label="工单回复" value="ticket_reply" />
                    <el-option label="推广作品提交" value="shop_promotion_submit" />
                  </el-select>

                  <!-- smtp_password -->
                  <el-input
                    v-else-if="config.configKey === 'smtp_password'"
                    v-model="formModel[config.configKey]"
                    type="password"
                    show-password
                    class="control-input"
                  />

                  <!-- mail_template_subject -->
                  <el-input
                    v-else-if="config.configKey === 'mail_template_subject'"
                    v-model="formModel[config.configKey]"
                    placeholder="支持 {{title}} 占位符"
                    class="control-input"
                  />

                  <!-- mail_push_events -->
                  <el-select
                    v-else-if="config.configKey === 'mail_push_events'"
                    v-model="formModel[config.configKey]"
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                    placeholder="选择启用邮件推送的事件"
                    class="control-full"
                  >
                    <el-option-group label="前台邮件推送">
                      <el-option v-for="option in userMailPushEventOptions" :key="option.value" :label="option.label" :value="option.value" />
                    </el-option-group>
                    <el-option-group label="后台邮件推送">
                      <el-option v-for="option in adminMailPushEventOptions" :key="option.value" :label="option.label" :value="option.value" />
                    </el-option-group>
                  </el-select>

                  <!-- mail_template_content -->
                  <el-input
                    v-else-if="config.configKey === 'mail_template_content'"
                    v-model="formModel[config.configKey]"
                    type="textarea"
                    :rows="10"
                    placeholder="支持 HTML，包含 {{title}} 和 {{content}} 占位符"
                    class="control-full"
                  />

                  <!-- register_email_blacklist -->
                  <el-input
                    v-else-if="config.configKey === 'register_email_blacklist'"
                    v-model="formModel[config.configKey]"
                    type="textarea"
                    :rows="4"
                    placeholder="例如：a@a.com:近期注销,b@b.com:永久封禁（未配置原因则仅提示禁止注册）"
                    class="control-full"
                  />

                  <!-- json / text -->
                  <el-input
                    v-else-if="config.configType === 'json' || config.configType === 'text'"
                    v-model="formModel[config.configKey]"
                    type="textarea"
                    :rows="config.configKey === 'auto_review_blocked_words' ? 6 : 4"
                    class="control-full"
                  />

                  <!-- default string -->
                  <el-input
                    v-else
                    v-model="formModel[config.configKey]"
                    class="control-input"
                  />
                </div>
              </article>
            </div>
          </section>

          <div v-else-if="activeTab !== 'admin-account'" class="empty-state">
            <el-icon aria-hidden="true"><Document /></el-icon>
            <p>该分类下暂无配置项</p>
          </div>
        </template>
      </main>
    </div>

    <el-dialog v-model="passwordDialogVisible" title="修改后台密码" width="420px">
      <el-form label-position="top">
        <el-form-item label="邮箱验证码" required>
          <div class="inline-form-row">
            <el-input v-model="passwordForm.emailCode" maxlength="6" placeholder="请输入邮箱验证码" />
            <el-button :disabled="passwordCodeCountdown > 0" :loading="sendingPasswordCode" @click="handleSendAdminPasswordCode">
              {{ passwordCodeCountdown > 0 ? `重新发送(${passwordCodeCountdown}s)` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSubmitting" @click="submitAdminPasswordChange">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="emailDialogVisible" title="修改后台邮箱" width="520px">
      <el-form label-position="top">
        <el-form-item label="新邮箱" required>
          <el-input v-model="emailForm.newEmail" placeholder="请输入新邮箱" />
        </el-form-item>
        <el-form-item label="新邮箱验证码" required>
          <div class="inline-form-row">
            <el-input v-model="emailForm.newEmailCode" maxlength="6" placeholder="请输入新邮箱验证码" />
            <el-button :disabled="newEmailCodeCountdown > 0" :loading="sendingNewEmailCode" @click="handleSendNewAdminEmailCode">
              {{ newEmailCodeCountdown > 0 ? `重新发送(${newEmailCodeCountdown}s)` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="emailDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="emailSubmitting" @click="submitAdminEmailChange">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="twoFactorSetupVisible" title="启用后台 TOTP" width="520px">
      <el-form label-position="top">
        <el-form-item label="密钥">
          <el-input v-model="twoFactorSetup.secret" readonly />
        </el-form-item>
        <el-form-item label="OTP Auth URL">
          <el-input v-model="twoFactorSetup.otpAuthUrl" readonly type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="验证码" required>
          <el-input v-model="twoFactorSetup.code" maxlength="6" placeholder="请输入TOTP代码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="twoFactorSetupVisible = false">取消</el-button>
        <el-button type="primary" :loading="twoFactorSubmitting" @click="submitEnableAdminTwoFactor">确认启用</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="twoFactorDisableVisible" title="关闭后台 TOTP" width="420px">
      <el-form label-position="top">
        <el-form-item label="邮箱验证码或OTP代码" required>
          <div class="inline-form-row">
            <el-input v-model="twoFactorDisableCode" maxlength="6" placeholder="请输入邮箱验证码或OTP代码" />
            <el-button :disabled="disableTwoFactorCodeCountdown > 0" :loading="sendingDisableTwoFactorCode" @click="handleSendDisableAdminTwoFactorCode">
              {{ disableTwoFactorCodeCountdown > 0 ? `重新发送(${disableTwoFactorCodeCountdown}s)` : '发送邮箱验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="twoFactorDisableVisible = false">取消</el-button>
        <el-button type="primary" :loading="twoFactorSubmitting" @click="submitDisableAdminTwoFactor">确认关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed, onBeforeUnmount, type Component } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Setting,
  User,
  Link,
  Grid,
  Connection,
  Lock,
  Message,
  UserFilled,
  More,
  Share,
  ShoppingCart,
  Check,
  InfoFilled,
  Promotion,
  Document
} from '@element-plus/icons-vue'
import { getAllConfigs, updateConfigs, testEmail, type SystemConfig } from '@/api/admin-config'
import {
  changeAdminEmail,
  changeAdminPassword,
  changeAdminUsername,
  disableAdminTwoFactor,
  enableAdminTwoFactor,
  getAdminProfile,
  sendAdminChangePasswordCode,
  sendAdminNewEmailChangeCode,
  sendDisableAdminTwoFactorCode,
  setupAdminTwoFactor,
  type AdminProfile
} from '@/api/admin-profile'
import { useUserStore } from '@/store/user'

const loading = ref(false)
const saving = ref(false)
const testingEmail = ref(false)
const configList = ref<SystemConfig[]>([])
const formModel = reactive<Record<string, any>>({})
const activeTab = ref('basic')
const prefixLengthRangeError = ref('')
const testEmailAddress = ref('')
const savedMailConfigSnapshot = ref('')
const userStore = useUserStore()
const adminProfile = reactive<AdminProfile>({ id: '', username: '', email: '', role: 0, status: 0, twoFactorEnabled: 0 })
const adminUsername = ref('')
const updatingUsername = ref(false)
const passwordDialogVisible = ref(false)
const emailDialogVisible = ref(false)
const passwordSubmitting = ref(false)
const emailSubmitting = ref(false)
const sendingPasswordCode = ref(false)
const sendingNewEmailCode = ref(false)
const passwordCodeCountdown = ref(0)
const newEmailCodeCountdown = ref(0)
let passwordCodeTimer: number | null = null
let newEmailCodeTimer: number | null = null
const passwordForm = reactive({ emailCode: '', newPassword: '' })
const emailForm = reactive({ newEmail: '', newEmailCode: '' })
const twoFactorSetupVisible = ref(false)
const twoFactorDisableVisible = ref(false)
const sendingDisableTwoFactorCode = ref(false)
const disableTwoFactorCodeCountdown = ref(0)
let disableTwoFactorCodeTimer: number | null = null
const twoFactorSubmitting = ref(false)
const twoFactorDisableCode = ref('')
const twoFactorSetup = reactive({ secret: '', otpAuthUrl: '', code: '' })

const mailConfigKeys = [
  'mail_enabled',
  'smtp_host',
  'smtp_port',
  'smtp_username',
  'smtp_password',
  'smtp_protocol',
  'smtp_ssl_enabled',
  'mail_from_name',
  'mail_push_events',
  'mail_template_subject',
  'mail_template_content'
]

const userMailPushEventOptions = [
  { label: '用户注册成功', value: 'register_success' },
  { label: '用户登录成功', value: 'login_success' },
  { label: '账号状态变更提醒', value: 'account_status_changed' },
  { label: '用户安全设置变更提醒', value: 'security_settings_changed' },
  { label: '域名注册申请提交', value: 'domain_apply' },
  { label: '域名注册审核结果', value: 'domain_audit_result' },
  { label: '域名禁止操作提醒', value: 'domain_forbidden_notice' },
  { label: '域名状态异常提醒', value: 'domain_status_abnormal' },
  { label: '域名状态恢复提醒', value: 'domain_status_restore' },
  { label: '域名续期成功提醒', value: 'domain_renew_success' },
  { label: '域名转移申请提醒', value: 'domain_transfer_notice' },
  { label: '域名转移结果提醒', value: 'domain_transfer_result' },
  { label: '工单提交', value: 'ticket_create' },
  { label: '工单被回复', value: 'ticket_reply' },
  { label: '工单已关闭', value: 'ticket_closed' },
  { label: '用户个人资料修改', value: 'profile_updated' },
  { label: '用户更改 DNS API 提醒', value: 'dns_api_changed' },
  { label: '域名可续费提醒', value: 'domain_renewable_reminder' },
  { label: '域名将过期提醒', value: 'domain_will_expire_reminder' },
  { label: '域名过期提醒', value: 'domain_expired_reminder' },
  { label: '域名注销提醒', value: 'domain_cancellation_reminder' },
  { label: '自助验证流程结果', value: 'self_service_verification_result' },
  { label: '推广作品审核结果', value: 'shop_promotion_review_result' },
  { label: '外部域名已激活', value: 'external_domain_activated' },
  { label: '外部域名 NS 异常', value: 'external_domain_ns_abnormal' },
  { label: '外部域名尚未完成接入', value: 'external_domain_ns_pending_12h' },
  { label: '外部域名超时未接入已删除', value: 'external_domain_deleted_timeout' },
  { label: '外部域名 NS 异常超时已删除', value: 'external_domain_deleted_ns_timeout' },
  { label: '外部域名找回成功', value: 'external_domain_recover_success' },
  { label: '外部域名已被找回', value: 'external_domain_recover_notice' }
]

const adminMailPushEventOptions = [
  { label: '后台登录成功', value: 'admin_login_success' },
  { label: '有新用户注册时通知管理员', value: 'admin_user_register_notice' },
  { label: '有新的域名注册申请时通知管理员', value: 'admin_domain_apply_notice' },
  { label: '有新工单提交时通知管理员', value: 'admin_ticket_create_notice' },
  { label: '工单有用户回复时通知管理员', value: 'admin_ticket_user_reply_notice' },
  { label: '内容审查发现可疑内容时通知管理员', value: 'admin_content_review_suspicious_notice' },
  { label: '内容审查命中违规时通知管理员', value: 'admin_content_review_violation_notice' },
  { label: '有新的推广作品提交时通知管理员', value: 'admin_shop_promotion_submit_notice' }
]

const categories = [
  { name: 'basic', label: '基本设置' },
  { name: 'register', label: '登录注册' },
  { name: 'domain', label: '域名设置' },
  { name: 'advanced_domain', label: '高级域名' },
  { name: 'dns_resolution', label: '解析设置' },
  { name: 'security', label: '安全设置' },
  { name: 'mail', label: '邮件设置' },
  { name: 'admin-account', label: '后台账号' },
  { name: 'other', label: '其他设置' },
  { name: 'external_domain', label: '外部域名' },
  { name: 'shop', label: '商店配置' }
]

const categoryIcons: Record<string, Component> = {
  basic: Setting,
  register: User,
  domain: Link,
  advanced_domain: Grid,
  dns_resolution: Connection,
  security: Lock,
  mail: Message,
  'admin-account': UserFilled,
  other: More,
  external_domain: Share,
  shop: ShoppingCart
}

const categoryDescriptions: Record<string, string> = {
  basic: '站点信息、公告与全局基础开关',
  register: '用户注册、登录与账号相关策略',
  domain: '域名申请、审核与生命周期管理',
  advanced_domain: '高级域名规则与扩展能力',
  dns_resolution: 'DNS 记录解析与同步相关配置',
  security: '人机验证、访问控制与安全策略',
  mail: 'SMTP 邮件服务与推送事件配置',
  'admin-account': '后台管理员账号与安全凭据',
  other: '其他杂项系统参数',
  external_domain: '外部域名接入与 DNS 查询策略',
  shop: '商店与推广相关功能配置'
}

const getCategoryIcon = (name: string) => categoryIcons[name] || Setting

const currentCategoryMeta = computed(() => {
  const category = categories.find(item => item.name === activeTab.value)
  return {
    label: category?.label ?? '系统设置',
    description: categoryDescriptions[activeTab.value] ?? '调整当前分类下的系统参数'
  }
})

const currentConfigs = computed(() => getConfigsByCategory(activeTab.value))

const stackedControlKeys = new Set([
  'prefix_length_range',
  'captcha_provider',
  'external_domain_dns_query_primary',
  'e_alias_dns_query_primary',
  'external_domain_dns_query_fallback',
  'e_alias_dns_query_fallback',
  'turnstile_pages',
  'mail_push_events',
  'mail_template_content',
  'register_email_blacklist'
])

const isStackedControl = (config: SystemConfig) => {
  return config.configType === 'json'
    || config.configType === 'text'
    || stackedControlKeys.has(config.configKey)
}

const getConfigExtraHint = (config: SystemConfig) => {
  if (config.configKey === 'external_domain_upstream_account_id') {
    return '长整型 ID 请使用文本输入，避免精度丢失'
  }
  if (config.configKey === 'e_alias_dns_query_primary') {
    return '用于 E-ALIAS 目标域名 A/AAAA 解析，首选失败后最多再查一次。'
  }
  if (config.configKey === 'external_domain_dns_query_primary') {
    return '用于外部域名 TXT 验证与 NS 验证。'
  }
  if (config.configKey === 'e_alias_dns_query_fallback') {
    return '首选查询失败或无结果时使用；选「不使用」时将重查首选接口。'
  }
  if (config.configKey === 'external_domain_dns_query_fallback') {
    return '首选查询失败时自动重试。'
  }
  return ''
}

const externalDomainDnsQueryPrimaryOptions = [
  { label: '本地查询', value: 'local' },
  { label: '阿里 DoH (223.5.5.5，RFC8484)', value: 'ali_doh' },
  { label: 'Cloudflare DoH (1.1.1.1)', value: 'cloudflare_doh' },
  { label: 'Google DoH (8.8.8.8)', value: 'google_doh' }
]

const externalDomainDnsQueryFallbackOptions = [
  { label: '不使用', value: 'none' },
  ...externalDomainDnsQueryPrimaryOptions
]

const isMailEnabled = computed(() => String(formModel['mail_enabled'] ?? 'false') === 'true')

const isMailConfigured = computed(() => {
  return ['smtp_host', 'smtp_port', 'smtp_username', 'smtp_password', 'mail_template_subject', 'mail_template_content']
    .every(key => String(formModel[key] ?? '').trim() !== '')
})

const isMailConfigSaved = computed(() => getMailConfigSnapshot() === savedMailConfigSnapshot.value)

const isValidTestEmail = computed(() => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(testEmailAddress.value.trim()))

const canSendTestEmail = computed(() => {
  return isMailEnabled.value && isMailConfigured.value && isMailConfigSaved.value && isValidTestEmail.value
})

const testEmailTooltip = computed(() => {
  if (!isMailEnabled.value) {
    return '请先启用邮件功能并保存配置'
  }
  if (!isMailConfigured.value) {
    return '请先完整配置 SMTP 账号和邮件模板'
  }
  if (!isMailConfigSaved.value) {
    return '当前邮件配置尚未保存，请先保存配置'
  }
  if (!isValidTestEmail.value) {
    return '请输入正确的测试邮箱地址'
  }
  return ''
})

const getConfigsByCategory = (category: string) => {
  return configList.value.filter(item => {
    if (item.category !== category) {
      return false
    }
    return true
  })
}

const getMailConfigSnapshot = () => {
  const snapshot: Record<string, string> = {}
  mailConfigKeys.forEach(key => {
    snapshot[key] = String(formModel[key] ?? '')
  })
  return JSON.stringify(snapshot)
}

const normalizeLinkedConfigs = () => {
}

const handleBooleanConfigChangeWrapper = () => {
}

const fetchConfigs = async () => {
  loading.value = true
  try {
    const res = await getAllConfigs()
    configList.value = res
    // Initialize form model
    res.forEach(item => {
      if (item.configKey === 'turnstile_pages' || item.configKey === 'mail_push_events') {
        try {
          const val = item.configValue
          if (item.configKey === 'turnstile_pages' && val && val !== '') {
            formModel[item.configKey] = JSON.parse(val)
          } else if (item.configKey === 'mail_push_events') {
            formModel[item.configKey] = val ? val.split(',').map((item: string) => item.trim()).filter(Boolean) : []
          } else {
            formModel[item.configKey] = []
          }
        } catch (e) {
          console.error(`Failed to parse ${item.configKey}`, e)
          formModel[item.configKey] = []
        }
      } else {
        formModel[item.configKey] = item.configValue
      }
    })
    normalizeLinkedConfigs()
    savedMailConfigSnapshot.value = getMailConfigSnapshot()
  } catch (error) {
    console.error('获取系统配置失败', error)
    ElMessage.error('获取配置失败')
  } finally {
    loading.value = false
  }
}

const fetchAdminProfile = async () => {
  try {
    const res = await getAdminProfile()
    Object.assign(adminProfile, res)
    adminUsername.value = res.username || ''
    if (userStore.adminInfo) {
      userStore.setAdminInfo({
        ...userStore.adminInfo,
        username: res.username,
        email: res.email,
        twoFactorEnabled: res.twoFactorEnabled
      })
    }
  } catch (error) {
    console.error('获取管理员资料失败', error)
  }
}

const startCountdown = (target: typeof passwordCodeCountdown, type: 'password' | 'currentEmail' | 'newEmail' | 'disableTwoFactor') => {
  target.value = 60
  const currentTimer = type === 'password'
    ? passwordCodeTimer
    : type === 'newEmail'
        ? newEmailCodeTimer
        : disableTwoFactorCodeTimer
  if (currentTimer) {
    window.clearInterval(currentTimer)
  }
  const timer = window.setInterval(() => {
    target.value -= 1
    if (target.value <= 0) {
      window.clearInterval(timer)
      if (type === 'password') passwordCodeTimer = null
      if (type === 'newEmail') newEmailCodeTimer = null
      if (type === 'disableTwoFactor') disableTwoFactorCodeTimer = null
    }
  }, 1000)
  if (type === 'password') passwordCodeTimer = timer
  if (type === 'newEmail') newEmailCodeTimer = timer
  if (type === 'disableTwoFactor') disableTwoFactorCodeTimer = timer
}

const handleChangeAdminUsername = async () => {
  if (!adminUsername.value.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  updatingUsername.value = true
  try {
    await changeAdminUsername(adminUsername.value.trim())
    ElMessage.success('用户名修改成功')
    await fetchAdminProfile()
  } catch (error) {
    console.error('修改用户名失败', error)
  } finally {
    updatingUsername.value = false
  }
}

const handleSendAdminPasswordCode = async () => {
  sendingPasswordCode.value = true
  try {
    await sendAdminChangePasswordCode()
    ElMessage.success('验证码已发送')
    startCountdown(passwordCodeCountdown, 'password')
  } catch (error) {
    console.error('发送密码验证码失败', error)
  } finally {
    sendingPasswordCode.value = false
  }
}

const submitAdminPasswordChange = async () => {
  if (!/^\d{6}$/.test(passwordForm.emailCode.trim())) {
    ElMessage.warning('请输入6位邮箱验证码')
    return
  }
  if (!passwordForm.newPassword.trim()) {
    ElMessage.warning('请输入新密码')
    return
  }
  passwordSubmitting.value = true
  try {
    await changeAdminPassword({ emailCode: passwordForm.emailCode.trim(), newPassword: passwordForm.newPassword })
    ElMessage.success('密码修改成功')
    passwordDialogVisible.value = false
    passwordForm.emailCode = ''
    passwordForm.newPassword = ''
  } catch (error) {
    console.error('修改密码失败', error)
  } finally {
    passwordSubmitting.value = false
  }
}

const handleSendNewAdminEmailCode = async () => {
  if (!emailForm.newEmail.trim()) {
    ElMessage.warning('请输入新邮箱')
    return
  }
  sendingNewEmailCode.value = true
  try {
    await sendAdminNewEmailChangeCode(emailForm.newEmail.trim())
    ElMessage.success('新邮箱验证码已发送')
    startCountdown(newEmailCodeCountdown, 'newEmail')
  } catch (error) {
    console.error('发送新邮箱验证码失败', error)
  } finally {
    sendingNewEmailCode.value = false
  }
}

const submitAdminEmailChange = async () => {
  if (!/^\d{6}$/.test(emailForm.newEmailCode.trim())) {
    ElMessage.warning('请输入6位邮箱验证码')
    return
  }
  if (!emailForm.newEmail.trim()) {
    ElMessage.warning('请输入新邮箱')
    return
  }
  emailSubmitting.value = true
  try {
    await changeAdminEmail({
      newEmail: emailForm.newEmail.trim(),
      newEmailCode: emailForm.newEmailCode.trim()
    })
    ElMessage.success('邮箱修改成功')
    emailDialogVisible.value = false
    emailForm.newEmail = ''
    emailForm.newEmailCode = ''
    await fetchAdminProfile()
  } catch (error) {
    console.error('修改邮箱失败', error)
  } finally {
    emailSubmitting.value = false
  }
}

const handleAdminTwoFactorAction = async () => {
  if (adminProfile.twoFactorEnabled) {
    twoFactorDisableCode.value = ''
    twoFactorDisableVisible.value = true
    return
  }
  twoFactorSubmitting.value = true
  try {
    const res = await setupAdminTwoFactor()
    twoFactorSetup.secret = res.secret
    twoFactorSetup.otpAuthUrl = res.otpAuthUrl
    twoFactorSetup.code = ''
    twoFactorSetupVisible.value = true
  } catch (error) {
    console.error('初始化后台TOTP失败', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const submitEnableAdminTwoFactor = async () => {
  if (!/^\d{6}$/.test(twoFactorSetup.code.trim())) {
    ElMessage.warning('请输入6位TOTP代码')
    return
  }
  twoFactorSubmitting.value = true
  try {
    await enableAdminTwoFactor({ code: twoFactorSetup.code.trim() })
    ElMessage.success('TOTP 已启用')
    twoFactorSetupVisible.value = false
    await fetchAdminProfile()
  } catch (error) {
    console.error('启用后台TOTP失败', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const handleSendDisableAdminTwoFactorCode = async () => {
  sendingDisableTwoFactorCode.value = true
  try {
    await sendDisableAdminTwoFactorCode()
    ElMessage.success('关闭 TOTP 的邮箱验证码已发送')
    startCountdown(disableTwoFactorCodeCountdown, 'disableTwoFactor')
  } catch (error) {
    console.error('发送关闭TOTP验证码失败', error)
  } finally {
    sendingDisableTwoFactorCode.value = false
  }
}

const submitDisableAdminTwoFactor = async () => {
  if (!/^\d{6}$/.test(twoFactorDisableCode.value.trim())) {
    ElMessage.warning('请输入6位邮箱验证码或OTP代码')
    return
  }
  twoFactorSubmitting.value = true
  try {
    const code = twoFactorDisableCode.value.trim()
    await disableAdminTwoFactor({ emailCode: code, otpCode: code })
    ElMessage.success('TOTP 已关闭')
    twoFactorDisableVisible.value = false
    await fetchAdminProfile()
  } catch (error) {
    console.error('关闭后台TOTP失败', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const validatePrefixLengthRange = () => {
  const value = formModel['prefix_length_range']
  if (!value) {
    prefixLengthRangeError.value = '长度范围不能为空'
    return false
  }
  
  // 验证格式：数字-数字
  if (!/^\d+-\d+$/.test(value)) {
    prefixLengthRangeError.value = '格式不正确，请使用“最小值-最大值”格式，例如：2-63'
    return false
  }
  
  const [min, max] = value.split('-').map(Number)
  
  // 验证范围在1-63之间
  if (min < 1 || min > 63 || max < 1 || max > 63) {
    prefixLengthRangeError.value = '数值必须在1-63之间'
    return false
  }
  
  // 验证最小值小于最大值
  if (min > max) {
    prefixLengthRangeError.value = '最小值不能大于最大值'
    return false
  }
  
  prefixLengthRangeError.value = ''
  return true
}

const handleSave = async () => {
  // 保存前验证
  if (formModel['prefix_length_range'] && !validatePrefixLengthRange()) {
    ElMessage.error('请修正域名前缀长度范围格式错误')
    return
  }
  
  saving.value = true
  try {
    // Convert boolean/number to string if needed, depending on backend requirement.
    // Backend entity stores value as String.
    // Ensure all values are strings
    const dataToSave: Record<string, string> = {}
    for (const key in formModel) {
      if (key === 'turnstile_pages') {
        dataToSave[key] = JSON.stringify(formModel[key])
      } else if (key === 'mail_push_events') {
        dataToSave[key] = Array.isArray(formModel[key]) ? formModel[key].join(',') : ''
      } else {
        dataToSave[key] = String(formModel[key])
      }
    }
    if (dataToSave['admin_login_verification_enabled'] !== 'true') {
      twoFactorDisableCode.value = ''
    }
    
    await updateConfigs(dataToSave)
    ElMessage.success('配置保存成功')
    await fetchConfigs()
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const handleTestEmail = async () => {
  if (!canSendTestEmail.value) {
    ElMessage.warning(testEmailTooltip.value || '当前无法发送测试邮件')
    return
  }

  testingEmail.value = true
  try {
    const res = await testEmail({ email: testEmailAddress.value.trim() })
    ElMessage.success(res || '测试邮件发送成功')
  } catch (error) {
    ElMessage.error('测试邮件发送失败')
  } finally {
    testingEmail.value = false
  }
}

onMounted(() => {
  fetchConfigs()
  fetchAdminProfile()
})

onBeforeUnmount(() => {
  if (passwordCodeTimer) window.clearInterval(passwordCodeTimer)
  if (newEmailCodeTimer) window.clearInterval(newEmailCodeTimer)
  if (disableTwoFactorCodeTimer) window.clearInterval(disableTwoFactorCodeTimer)
})
</script>

<style scoped>
.settings-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 8px;
  min-height: calc(100dvh - 140px);
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 24px 32px;
  border-radius: 20px;
  background: linear-gradient(135deg, #0f766e 0%, #14b8a6 100%);
  color: #fff;
  box-shadow: 0 10px 25px -5px rgba(20, 184, 166, 0.35);
}

.header-content h1 {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #fff;
  text-wrap: balance;
  text-align: left;
}

.header-content p {
  margin: 0;
  font-size: 15px;
  line-height: 1.5;
  color: rgba(255, 255, 255, 0.88);
  max-width: 42ch;
}

.settings-shell {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.settings-shell.is-loading .settings-main {
  pointer-events: none;
}

.settings-nav {
  position: sticky;
  top: 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border-radius: 18px;
  border: 1px solid #e2e8f0;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: none;
  border-radius: 12px;
  background: transparent;
  color: #475569;
  font-size: 14px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
  transition:
    background-color 0.22s ease,
    color 0.22s ease,
    transform 0.22s ease;
}

.nav-item:hover {
  background: #f1f5f9;
  color: #0f172a;
}

.nav-item:focus-visible {
  outline: 2px solid #14b8a6;
  outline-offset: 2px;
}

.nav-item.is-active {
  background: color-mix(in srgb, #14b8a6 12%, white);
  color: #0f766e;
  box-shadow: inset 0 0 0 1px color-mix(in srgb, #14b8a6 22%, transparent);
}

.nav-item__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #f8fafc;
  color: inherit;
  flex-shrink: 0;
  transition: background-color 0.22s ease;
}

.nav-item.is-active .nav-item__icon {
  background: color-mix(in srgb, #14b8a6 16%, white);
}

.nav-item__label {
  line-height: 1.3;
}

.settings-main {
  min-width: 0;
  padding: 24px 28px 32px;
  border-radius: 20px;
  border: 1px solid #e2e8f0;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98) 0%, rgba(248, 250, 252, 0.94) 100%);
  box-shadow: 0 4px 20px rgba(15, 23, 42, 0.04);
}

.section-intro {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 28px;
  padding-bottom: 24px;
  border-bottom: 1px solid #e2e8f0;
  text-align: left;
}

.section-intro__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 14px;
  color: #0f766e;
  background: color-mix(in srgb, #14b8a6 12%, white);
  box-shadow: 0 8px 18px color-mix(in srgb, #14b8a6 12%, transparent);
  flex-shrink: 0;
}

.section-intro__icon .el-icon {
  font-size: 24px;
}

.section-intro h2 {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #0f172a;
  text-wrap: balance;
}

.section-intro p {
  margin: 0;
  font-size: 14px;
  line-height: 1.55;
  color: #64748b;
  max-width: 52ch;
}

.notice-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  padding: 12px 16px;
  border-radius: 12px;
  background: color-mix(in srgb, #0ea5e9 8%, white);
  border: 1px solid color-mix(in srgb, #0ea5e9 18%, #e2e8f0);
  color: #0369a1;
  font-size: 13px;
  line-height: 1.45;
}

.admin-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 18px;
  margin-bottom: 8px;
}

.surface-card {
  padding: 20px 22px 22px;
  border-radius: 16px;
  border: 1px solid #e2e8f0;
  background: #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.03);
  transition:
    border-color 0.24s ease,
    box-shadow 0.24s ease;
}

.surface-card:hover {
  border-color: color-mix(in srgb, #14b8a6 20%, #e2e8f0);
  box-shadow: 0 8px 24px color-mix(in srgb, #14b8a6 8%, transparent);
}

.surface-card__head h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.surface-card__head p {
  margin: 0 0 18px;
  font-size: 13px;
  color: #64748b;
  line-height: 1.45;
}

.surface-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.mail-test-card {
  margin-bottom: 24px;
  padding: 20px 22px;
  border-radius: 16px;
  border: 1px solid color-mix(in srgb, #14b8a6 22%, #e2e8f0);
  background:
    linear-gradient(135deg, color-mix(in srgb, #14b8a6 6%, white) 0%, rgba(255, 255, 255, 0.96) 100%);
}

.mail-test-card__head {
  display: flex;
  gap: 14px;
  margin-bottom: 16px;
}

.mail-test-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 12px;
  color: #0f766e;
  background: color-mix(in srgb, #14b8a6 14%, white);
  flex-shrink: 0;
}

.mail-test-card__head h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: #0f172a;
}

.mail-test-card__head p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.45;
}

.settings-panel {
  margin-top: 4px;
}

.settings-list {
  display: flex;
  flex-direction: column;
  border-radius: 14px;
  border: 1px solid #e2e8f0;
  background: #fff;
  overflow: hidden;
}

.setting-row {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) minmax(200px, 360px);
  gap: 20px 28px;
  align-items: center;
  padding: 18px 22px;
  border-bottom: 1px solid #f1f5f9;
  transition: background-color 0.2s ease;
}

.setting-row:last-child {
  border-bottom: none;
}

.setting-row:hover {
  background: rgba(248, 250, 252, 0.72);
}

.setting-row--stacked {
  grid-template-columns: 1fr;
  align-items: start;
}

.setting-row--stacked .setting-row__control {
  max-width: none;
}

.setting-row--compact {
  grid-template-columns: 1fr auto;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
}

.setting-row--compact:last-of-type {
  border-bottom: none;
}

.setting-row__meta {
  min-width: 0;
  text-align: left;
}

.setting-row__label {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  line-height: 1.4;
  text-wrap: pretty;
}

.setting-row__key {
  display: inline-block;
  margin-top: 6px;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  font-family: ui-monospace, 'Cascadia Code', 'SF Mono', Consolas, monospace;
  font-size: 11px;
  font-weight: 500;
  color: #64748b;
  letter-spacing: 0.01em;
}

.setting-row__hint {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.5;
  color: #64748b;
  max-width: 52ch;
}

.setting-row__control {
  justify-self: end;
  width: 100%;
  max-width: 360px;
  text-align: right;
}

.setting-row--stacked .setting-row__control {
  justify-self: stretch;
  text-align: left;
}

.control-input {
  width: 100%;
  max-width: 360px;
}

.control-number {
  width: 200px;
}

.control-full {
  width: 100%;
}

.security-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.security-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-top: 16px;
  margin-top: 8px;
  border-top: 1px solid #f1f5f9;
}

.inline-form-row {
  width: 100%;
  display: flex;
  gap: 12px;
  align-items: center;
}

.inline-form-row :deep(.el-input) {
  flex: 1;
}

.compact-row {
  width: auto;
  justify-content: flex-end;
  flex-wrap: wrap;
}

.mail-test-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.mail-test-input {
  flex: 1;
}

.mail-test-button-wrapper {
  display: inline-flex;
}

.error-tip {
  margin-top: 6px;
  font-size: 12px;
  color: #dc2626;
  line-height: 1.5;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 48px 24px;
  color: #94a3b8;
  text-align: center;
}

.empty-state .el-icon {
  font-size: 36px;
}

.empty-state p {
  margin: 0;
  font-size: 14px;
}

.settings-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.skeleton-line,
.skeleton-row {
  border-radius: 10px;
  background: linear-gradient(90deg, #e2e8f0 0%, #f1f5f9 45%, #e2e8f0 100%);
  background-size: 200% 100%;
  animation: settings-shimmer 1.4s ease-in-out infinite;
}

.skeleton-line--title {
  width: 38%;
  height: 28px;
}

.skeleton-line--subtitle {
  width: 58%;
  height: 16px;
}

.skeleton-row {
  height: 64px;
}

@keyframes settings-shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

@media (max-width: 1024px) {
  .settings-shell {
    grid-template-columns: 1fr;
  }

  .settings-nav {
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 6px;
  }

  .nav-item {
    width: auto;
    flex: 1 1 calc(50% - 6px);
    min-width: 140px;
  }

  .setting-row {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .setting-row__control {
    justify-self: stretch;
    max-width: none;
  }

  .control-input,
  .control-number {
    max-width: none;
    width: 100%;
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    padding: 20px;
  }

  .settings-main {
    padding: 18px 16px 24px;
  }

  .nav-item {
    flex: 1 1 100%;
  }

  .mail-test-row,
  .inline-form-row {
    flex-direction: column;
    align-items: stretch;
  }

  .compact-row {
    justify-content: flex-start;
  }
}
</style>

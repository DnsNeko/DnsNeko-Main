<template>
  <div class="profile-container">
    <el-row :gutter="20">
      <!-- User Card -->
      <el-col :span="8" :xl="7" :lg="9" :md="11" :sm="24" :xs="24" class="mb-20">
        <el-card shadow="hover" class="user-card" :body-style="{ padding: '0px' }">
          <div class="user-card-header"></div>
          <div class="user-card-body">
            <div class="avatar-wrapper" @click="openAvatarDialog">
              <el-avatar v-if="userInfo?.avatar" :size="100" class="user-avatar" :src="getAvatarUrl(userInfo.avatar || '')" />
              <el-avatar v-else :size="100" class="user-avatar" :style="{ backgroundColor: getAvatarColor(userInfo?.username) }">
                {{ userInfo?.username?.charAt(0).toUpperCase() }}
              </el-avatar>
              <div class="avatar-edit-overlay">
                <el-icon><Camera /></el-icon>
              </div>
            </div>
            <h2 class="username">
              {{ userInfo?.username }}
              <el-tooltip
                v-if="userInfo?.status == 0"
                class="box-item"
                effect="dark"
                content="DnsNeko"
                placement="top"
              >
                <el-icon style="margin: 2px; top:2px" size="20px" color="#3598ff"><StarFilled /></el-icon>
              </el-tooltip>
            </h2>
            <div class="user-status-tag">
              <el-tag :type="getStatusType(userInfo?.status || 0)"  round size="small">
                {{ getStatusText(userInfo?.status || 0) }}
              </el-tag>
              <el-tag type="danger" round size="small">
                LV {{ userInfo?.registeredDays || 0 }}
              </el-tag>
              <el-tag type="warning" round size="small">
                {{ userInfo?.domainCount || 0 }} Domains
              </el-tag>
            </div>

            <el-divider class="quote-divider" />

            <div class="quote-section" @click="refreshQuote">
              <el-icon class="quote-icon left"><el-icon><Promotion /></el-icon></el-icon>
              <p class="quote-content">{{ currentQuote.content }}</p>
              <el-icon class="quote-icon right"><el-icon><Promotion /></el-icon></el-icon>
              <div class="quote-author">
                <el-icon :class="{ 'refreshing': quoteRefreshing }"><Refresh /></el-icon>
                <span>—— {{ currentQuote.author }}</span>
              </div>
            </div>

            <el-divider />

            <div class="user-info-list">
              <div class="info-item">
                <span class="label"><el-icon><User /></el-icon> {{ t('profile.uid') }}</span>
                <span class="value">{{ userInfo?.uid }}</span>
              </div>
              <div class="info-item">
                <span class="label"><el-icon><Message /></el-icon> {{ t('profile.email') }}</span>
                <span class="value">{{ userInfo?.email }}</span>
              </div>
              <div class="info-item">
                <span class="label"><el-icon><Calendar /></el-icon> {{ t('profile.registerTime') }}</span>
                <span class="value">{{ formatDate(userInfo?.registerTime) }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <!-- Settings Tabs -->
      <el-col :span="16" :xl="17" :lg="15" :md="13" :sm="24" :xs="24">
        <el-card shadow="hover" class="settings-card">
          <el-alert
            v-if="profileRestricted"
            type="error"
            :closable="false"
            show-icon
            class="mb-20"
            :title="t('profile.restrictAlert')"
          />
          <el-tabs v-model="activeTab">
            <el-tab-pane :label="t('profile.tabs.basic')" name="basic">
              <el-form label-position="top" :model="userInfo" class="settings-form">
                <el-form-item :label="t('profile.basic.username')">
                  <el-input v-model="userInfo.username" disabled />
                  <span class="form-tip">{{ t('profile.basic.usernameTip') }}</span>
                </el-form-item>
                <el-form-item :label="t('profile.basic.email')">
                  <el-input v-model="userInfo.email" disabled>
                    <template #append>
                      <el-tooltip :content="emailChangeButtonTooltip" :disabled="emailChangeStatus.canChange">
                        <span class="inline-button-wrapper">
                          <el-button :disabled="profileRestricted || !emailChangeStatus.canChange" @click="handleChangeEmail">{{ t('profile.basic.change') }}</el-button>
                        </span>
                      </el-tooltip>
                    </template>
                  </el-input>
                </el-form-item>
                <el-form-item :label="t('profile.basic.mailPushPreference')">
                  <el-radio-group v-model="userInfo.mailPushPreference">
                    <el-radio :value="0">{{ t('profile.basic.mailPushOptions.all') }}</el-radio>
                    <el-radio :value="1">{{ t('profile.basic.mailPushOptions.important') }}</el-radio>
                    <el-radio :value="2">{{ t('profile.basic.mailPushOptions.disabled') }}</el-radio>
                  </el-radio-group>
                  <el-alert type="primary" :closable="false">{{ mailPushPreferenceTip }}</el-alert>
                </el-form-item>
                <el-form-item :label="t('profile.basic.phone')">
                  <el-input :placeholder="t('profile.basic.notBound')" />
                </el-form-item>
                <el-form-item :label="t('profile.basic.bio')">
                  <el-input v-model="userInfo.otherInfo" type="textarea" :rows="3" :placeholder="t('profile.basic.bioPlaceholder')" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="handleUpdateProfile" :loading="updating" :disabled="profileRestricted"><el-icon style="margin-right: 3px;"><UploadFilled /></el-icon> {{ t('profile.basic.save') }}</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <el-tab-pane :label="t('profile.tabs.whois')" name="whois">
              <el-alert center :closable="false" type="primary" effect="dark" :title="t('profile.whois.tipPublic')" />
              <el-alert center :closable="false" type="error" effect="dark" :title="t('profile.whois.tipPrivate')" style="margin-top: 10px;" />
              <br />
                            <div class="whois-header-row">
                <div class="whois-header-title">{{ t('profile.whois.publicSwitch') }}</div>
                <el-switch
                  v-model="whoisPublicSwitch"
                  :disabled="profileRestricted"
                  inline-prompt
                  :active-text="t('profile.security.enabled')"
                  :inactive-text="t('profile.security.disabled')"
                />
              </div>
              <el-form ref="whoisFormRef" label-position="top" :model="whoisForm" :rules="whoisRules" class="settings-form">
                <el-form-item :label="t('profile.whois.contactName')" prop="whoisContactName">
                  <el-input
                    v-model="whoisForm.whoisContactName"
                    :placeholder="t('profile.whois.contactNamePlaceholder')"
                    maxlength="100"
                    clearable
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item :label="t('profile.whois.country')" prop="whoisContactCountry">
                  <el-input
                    v-model="whoisForm.whoisContactCountry"
                    :placeholder="t('profile.whois.countryPlaceholder')"
                    maxlength="100"
                    clearable
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item :label="t('profile.whois.email')" prop="whoisContactEmail">
                  <el-input
                    v-model="whoisForm.whoisContactEmail"
                    :placeholder="t('profile.whois.emailPlaceholder')"
                    maxlength="100"
                    clearable
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item :label="t('profile.whois.links')" prop="whoisContactLinks">
                  <el-input
                    v-model="whoisForm.whoisContactLinks"
                    type="textarea"
                    :rows="4"
                    :placeholder="t('profile.whois.linksPlaceholder')"
                    maxlength="5000"
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="whoisSaving" :disabled="profileRestricted" @click="handleSaveWhoisContact">
                    <el-icon style="margin-right: 3px;"><UploadFilled /></el-icon> {{ t('profile.whois.save') }}
                  </el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
            
            <el-tab-pane :label="t('profile.tabs.security')" name="security">
              <el-alert center :closable="false" type="error" effect="dark">{{ t('profile.security.Tip') }}</el-alert><br />
              <div class="security-list">
                <div class="security-item">
                  <div class="content">
                    <div class="title"><el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><Lock /></el-icon>{{ t('profile.security.password') }}</div>
                    <div class="desc">{{ t('profile.security.passwordDesc') }}</div>
                  </div>
                  <div class="action">
                    <el-button link type="primary" :disabled="profileRestricted" @click="handleChangePassword">{{ t('profile.basic.change') }}</el-button>
                  </div>
                </div>
                <el-divider />
                <div class="security-item">
                  <div class="content">
                    <div class="title"><el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><Iphone /></el-icon>{{ t('profile.security.twoFA') }}</div>
                    <div class="desc">
                      {{ t('profile.security.currentStatus') }}：
                      <el-tag :type="userInfo?.twoFactorEnabled ? 'success' : 'info'" size="small">
                        {{ userInfo?.twoFactorEnabled ? t('profile.security.enabled') : t('profile.security.disabled') }}
                      </el-tag>
                      <span v-if="!twoFactorAvailable" class="two-fa-disabled-tip">
                        {{ t('profile.security.unavailable') }}
                      </span>
                    </div>
                  </div>
                  <div class="action">
                    <el-button
                      link
                      type="primary"
                      :disabled="profileRestricted || !twoFactorAvailable"
                      @click="handleTwoFactorAction"
                    >
                      {{ userInfo?.twoFactorEnabled ? t('profile.security.disable') : t('profile.security.enable') }}
                    </el-button>
                  </div>
                </div>
                <el-divider />
                <div class="security-item">
                  <div class="content">
                    <div class="title"><el-icon style="margin:5px; top:4px" size="20px" color="#3598ff"><Message /></el-icon>{{ t('profile.security.email') }}</div>
                    <div class="desc">{{ emailChangeStatusText }}</div>
                  </div>
                  <div class="action">
                    <el-button link type="primary" :disabled="profileRestricted || !emailChangeStatus.canChange" @click="handleChangeEmail">
                      {{ t('profile.basic.change') }}
                    </el-button>
                  </div>
                </div>
                <el-divider />
                <div class="security-item">
                  <div class="content">
                    <div class="title"><el-icon style="margin:5px; top:4px" size="20px" color="#f56c6c"><Warning /></el-icon>{{ t('profile.security.delete') }}</div>
                    <div class="desc">{{ t('profile.security.deleteDesc') }}</div>
                  </div>
                  <div class="action">
                    <el-tooltip class="box-item" effect="dark" :content="t('profile.security.deleteTip')" placement="top">
                      <el-button link type="danger" disabled>{{ t('profile.security.deleteAction') }}</el-button>
                    </el-tooltip>
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <el-tab-pane :label="t('profile.tabs.log')" name="log">
              <el-alert center :closable="false" type="primary" effect="dark">{{ t('profile.log.Tip') }}</el-alert><br />
              <el-table :data="loginLogs" style="width: 100%" v-loading="logLoading">
                <el-table-column prop="loginTime" :label="t('profile.log.time')" width="205">
                  <template #default="scope">
                    {{ formatDate(scope.row.loginTime) }}
                  </template>
                </el-table-column>
                                <el-table-column prop="loginResult" :label="t('profile.log.status')" width="100">
                   <template #default="scope">
                     <el-tag :type="scope.row.loginResult === 0 ? 'success' : 'danger'" size="small">
                       {{ scope.row.loginResult === 0 ? t('profile.log.success') : t('profile.log.fail') }}
                     </el-tag>
                   </template>
                </el-table-column>
                <el-table-column prop="loginIp" :label="t('profile.log.ip')" width="150" show-overflow-tooltip />
                <el-table-column prop="loginLocation" :label="t('profile.log.location')" show-overflow-tooltip />
                <el-table-column prop="userAgent" :label="t('profile.log.device')" min-width="280" show-overflow-tooltip />
              </el-table>
              <div class="pagination-container">
                <el-pagination
                  v-model:current-page="logPage"
                  v-model:page-size="logSize"
                  :total="logTotal"
                  layout="prev, pager, next"
                  @change="fetchLoginLogs"
                />
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>

    <!-- Password Change Dialog -->
    <el-dialog v-model="passwordDialogVisible" :title="t('profile.passwordDialog.title')" width="400px">
      <el-form :model="passwordForm" label-position="top">
        <el-form-item :label="t('profile.passwordDialog.code')" required>
          <div class="email-code-row">
            <el-input v-model="passwordForm.emailCode" :placeholder="t('profile.passwordDialog.codePlaceholder')" maxlength="6" />
            <el-button :disabled="passwordCodeCountdown > 0" :loading="sendingPasswordCode" @click="handleSendChangePasswordCode">
              {{ passwordCodeCountdown > 0 ? t('auth.resendCodeCountdown', { seconds: passwordCodeCountdown }) : t('profile.passwordDialog.sendCode') }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item :label="t('profile.passwordDialog.new')" required>
          <el-input v-model="passwordForm.newPassword" type="password" show-password :placeholder="t('profile.passwordDialog.newPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('profile.passwordDialog.confirm')" required>
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="passwordDialogVisible = false">{{ t('profile.passwordDialog.cancel') }}</el-button>
          <el-button type="primary" @click="submitChangePassword" :loading="passwordLoading">{{ t('profile.passwordDialog.submit') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="twoFactorSetupVisible" :title="t('profile.security.setupTitle')" width="520px">
      <el-alert type="info" :closable="false" :title="t('profile.security.setupTip')" />
      <el-form label-position="top" class="two-factor-form">
        <el-form-item :label="t('profile.security.secret')">
          <el-input v-model="twoFactorSetup.secret" readonly />
        </el-form-item>
        <el-form-item :label="t('profile.security.otpAuthUrl')">
          <el-input v-model="twoFactorSetup.otpAuthUrl" readonly type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="t('profile.security.code')" required>
          <el-input v-model="twoFactorSetup.code" :placeholder="t('profile.security.codePlaceholder')" maxlength="6" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="twoFactorSetupVisible = false">{{ t('profile.passwordDialog.cancel') }}</el-button>
          <el-button type="primary" :loading="twoFactorSubmitting" @click="submitEnableTwoFactor">{{ t('profile.security.enable') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="twoFactorDisableVisible" :title="t('profile.security.disableTitle')" width="420px">
      <el-form label-position="top" class="two-factor-form">
        <el-form-item :label="t('profile.security.code')" required>
          <div class="two-factor-disable-row">
            <el-input v-model="twoFactorDisableCode" :placeholder="t('profile.security.disableCodePlaceholder')" maxlength="6" />
            <el-button :disabled="disableCodeCountdown > 0" :loading="sendingDisableCode" @click="handleSendDisableTwoFactorCode">
              {{ disableCodeCountdown > 0 ? t('auth.resendCodeCountdown', { seconds: disableCodeCountdown }) : t('profile.security.sendEmailCode') }}
            </el-button>
          </div>
          <span class="form-tip">{{ t('profile.security.disableTip') }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="twoFactorDisableVisible = false">{{ t('profile.passwordDialog.cancel') }}</el-button>
          <el-button type="primary" :loading="twoFactorSubmitting" @click="submitDisableTwoFactor">{{ t('profile.security.disable') }}</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="emailDialogVisible" :title="t('profile.emailDialog.title')" width="520px">
      <el-alert type="info" :closable="false" show-icon :title="emailChangeStatusText" />
      <el-form label-position="top" class="email-change-form">
        <el-form-item :label="t('profile.emailDialog.currentEmail')">
          <el-input :model-value="emailChangeStatus.currentEmail || userInfo.email" readonly />
        </el-form-item>
        <el-form-item :label="t('profile.emailDialog.currentCode')" required>
          <div class="email-code-row">
            <el-input v-model="emailForm.currentEmailCode" :disabled="profileRestricted || !emailChangeStatus.canChange" :placeholder="t('profile.emailDialog.codePlaceholder')" maxlength="6" />
            <el-button :disabled="profileRestricted || !emailChangeStatus.canChange || currentEmailCodeCountdown > 0" :loading="sendingCurrentEmailCode" @click="handleSendCurrentEmailCode">
              {{ currentEmailCodeCountdown > 0 ? t('auth.resendCodeCountdown', { seconds: currentEmailCodeCountdown }) : t('profile.emailDialog.sendCurrentCode') }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item :label="t('profile.emailDialog.newEmail')" required>
          <el-input
            v-if="allowAllEmailRegister"
            v-model="emailForm.newEmail"
            :disabled="profileRestricted || !emailChangeStatus.canChange"
            :placeholder="t('auth.emailPlaceholder')"
            clearable
          >
            <template #prefix>
              <el-icon><Message /></el-icon>
            </template>
          </el-input>
          <el-input
            v-else
            v-model="emailForm.newEmailPrefix"
            :disabled="profileRestricted || !emailChangeStatus.canChange"
            :placeholder="t('auth.emailPrefixPlaceholder')"
            clearable
          >
            <template #prefix>
              <el-icon><Message /></el-icon>
            </template>
            <template #append>
              <el-select v-model="selectedNewEmailSuffix" class="email-suffix-select" :disabled="profileRestricted || !emailChangeStatus.canChange">
                <el-option v-for="suffix in allowedEmailSuffixList" :key="suffix" :label="suffix" :value="suffix" />
              </el-select>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item :label="t('profile.emailDialog.newCode')" required>
          <div class="email-code-row">
            <el-input v-model="emailForm.newEmailCode" :disabled="profileRestricted || !emailChangeStatus.canChange" :placeholder="t('profile.emailDialog.codePlaceholder')" maxlength="6" />
            <el-button :disabled="profileRestricted || !emailChangeStatus.canChange || newEmailCodeCountdown > 0" :loading="sendingNewEmailCode" @click="handleSendNewEmailCode">
              {{ newEmailCodeCountdown > 0 ? t('auth.resendCodeCountdown', { seconds: newEmailCodeCountdown }) : t('profile.emailDialog.sendNewCode') }}
            </el-button>
          </div>
          <span v-if="!allowAllEmailRegister && allowedEmailSuffixList.length" class="form-tip">
            {{ t('auth.allowedEmailSuffixes', { suffixes: allowedEmailSuffixList.join('、') }) }}
          </span>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="emailDialogVisible = false">{{ t('profile.passwordDialog.cancel') }}</el-button>
          <el-button type="primary" :disabled="profileRestricted || !emailChangeStatus.canChange" :loading="emailSubmitting" @click="submitChangeEmail">
            {{ t('profile.emailDialog.submit') }}
          </el-button>
        </span>
      </template>
    </el-dialog>

    <!-- Avatar Selection Dialog -->
    <el-dialog v-model="avatarDialogVisible" :title="t('profile.avatarDialog.title')" width="500px">
      <div class="avatar-grid">
        <div 
          v-for="avatar in availableAvatars" 
          :key="avatar" 
          class="avatar-item"
          :class="{ active: selectedAvatar === avatar }"
          @click="selectedAvatar = avatar"
        >
          <el-avatar :size="80" :src="getAvatarUrl(avatar)" />
          <div class="active-check" v-if="selectedAvatar === avatar">
            <el-icon><Check /></el-icon>
          </div>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="avatarDialogVisible = false">{{ t('profile.passwordDialog.cancel') }}</el-button>
          <el-button type="primary" @click="submitAvatarChange" :loading="avatarLoading">{{ t('profile.basic.save') }}</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, reactive, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useI18n } from 'vue-i18n'
import { User, Message, Calendar, Refresh, Camera, Check, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { quotes } from '@/assets/quotes'
import { getPublicConfig } from '@/api/common'
import {
  getUserProfile,
  updateProfile,
  updateWhoisContact,
  sendChangePasswordCode,
  changePassword,
  changeEmail,
  getEmailChangeStatus,
  getLoginLogs,
  sendCurrentEmailChangeCode,
  setupTwoFactor,
  enableTwoFactor,
  sendNewEmailChangeCode,
  sendDisableTwoFactorCode,
  disableTwoFactor,
  getAvatars,
  type EmailChangeStatus,
  type UserProfile,
  type LoginLog
} from '@/api/user'

const router = useRouter()
const userStore = useUserStore()
const { t } = useI18n()
const userInfo = ref<UserProfile>({} as UserProfile)
const activeTab = ref('basic')
const updating = ref(false)
const whoisSaving = ref(false)
const whoisFormRef = ref()
const whoisForm = reactive({
  whoisPublic: 0,
  whoisContactName: '',
  whoisContactCountry: '',
  whoisContactEmail: '',
  whoisContactLinks: ''
})
const whoisRules = computed(() => ({
  whoisContactEmail: [
    {
      validator: (_rule: any, value: string, callback: any) => {
        const v = (value || '').trim()
        if (!v) {
          callback()
          return
        }
        const pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
        if (!pattern.test(v)) {
          callback(new Error(t('profile.whois.invalidEmail')))
        } else {
          callback()
        }
      },
      trigger: ['blur', 'change']
    }
  ]
}))
const whoisPublicSwitch = computed({
  get: () => whoisForm.whoisPublic === 1,
  set: (val: boolean) => {
    whoisForm.whoisPublic = val ? 1 : 0
  }
})
const allowUserTwoFactor = ref(false)
const allowAllEmailRegister = ref(true)
const allowedEmailSuffixList = ref<string[]>([])
const selectedNewEmailSuffix = ref('')
const twoFactorAvailable = computed(() => allowUserTwoFactor.value)
const profileRestricted = computed(() => userInfo.value.restrictModifyProfile === 1)
const emailDialogVisible = ref(false)
const sendingCurrentEmailCode = ref(false)
const sendingNewEmailCode = ref(false)
const emailSubmitting = ref(false)
const currentEmailCodeCountdown = ref(0)
const newEmailCodeCountdown = ref(0)
let currentEmailCodeTimer: number | null = null
let newEmailCodeTimer: number | null = null
const emailChangeStatus = reactive<EmailChangeStatus>({
  intervalDays: 0,
  canChange: true,
  remainingDays: 0,
  currentEmail: ''
})
const emailForm = reactive({
  currentEmailCode: '',
  newEmail: '',
  newEmailPrefix: '',
  newEmailCode: ''
})

// Password dialog
const passwordDialogVisible = ref(false)
const passwordForm = reactive({
  emailCode: '',
  newPassword: '',
  confirmPassword: ''
})
const passwordLoading = ref(false)
const sendingPasswordCode = ref(false)
const passwordCodeCountdown = ref(0)
let passwordCodeTimer: number | null = null
const twoFactorSetupVisible = ref(false)
const twoFactorDisableVisible = ref(false)
const twoFactorSubmitting = ref(false)
const sendingDisableCode = ref(false)
const disableCodeCountdown = ref(0)
let disableCodeTimer: number | null = null
const twoFactorDisableCode = ref('')
const twoFactorSetup = reactive({
  secret: '',
  otpAuthUrl: '',
  code: ''
})

// Login logs
const loginLogs = ref<LoginLog[]>([])
const logLoading = ref(false)
const logPage = ref(1)
const logSize = ref(10)
const logTotal = ref(0)

// Avatar functionality
const avatarDialogVisible = ref(false)
const avatarLoading = ref(false)
const availableAvatars = ref<string[]>([])
const selectedAvatar = ref('')

const openAvatarDialog = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  try {
    const res = await getAvatars()
    availableAvatars.value = res
    selectedAvatar.value = userInfo.value.avatar || 'default.webp'
    avatarDialogVisible.value = true
  } catch (error) {
    console.error('Failed to fetch avatars', error)
  }
}

const getAvatarUrl = (avatarName: string) => {
  return `/api/common/avatars/${avatarName}`
}

const submitAvatarChange = async () => {
  if (!selectedAvatar.value) return
  avatarLoading.value = true
  try {
    await updateProfile({
      avatar: selectedAvatar.value
    })
    ElMessage.success(t('profile.basic.success'))
    avatarDialogVisible.value = false
    await fetchProfile()
  } catch (error) {
    console.error('Failed to update avatar', error)
  } finally {
    avatarLoading.value = false
  }
}

// Quote functionality
const currentQuote = ref(quotes[Math.floor(Math.random() * quotes.length)])
const quoteRefreshing = ref(false)

const refreshQuote = () => {
  if (quoteRefreshing.value) return
  quoteRefreshing.value = true
  setTimeout(() => {
    let newQuote
    do {
      newQuote = quotes[Math.floor(Math.random() * quotes.length)]
    } while (newQuote === currentQuote.value && quotes.length > 1)
    currentQuote.value = newQuote
    quoteRefreshing.value = false
  }, 300)
}

const getAvatarColor = (username?: string) => {
  if (!username) return '#409EFF'
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#626aef']
  let hash = 0
  for (let i = 0; i < username.length; i++) {
    hash = username.charCodeAt(i) + ((hash << 5) - hash)
  }
  return colors[Math.abs(hash) % colors.length]
}

const mailPushPreferenceTip = computed(() => {
  switch (userInfo.value.mailPushPreference ?? 0) {
    case 1:
      return t('profile.basic.mailPushTips.important')
    case 2:
      return t('profile.basic.mailPushTips.disabled')
    default:
      return t('profile.basic.mailPushTips.all')
  }
})

const composedNewEmail = computed(() => {
  if (allowAllEmailRegister.value) {
    return emailForm.newEmail.trim()
  }
  return `${emailForm.newEmailPrefix.trim()}${selectedNewEmailSuffix.value}`
})

const emailChangeStatusText = computed(() => {
  if (emailChangeStatus.canChange) {
    return t('profile.emailDialog.available', { days: emailChangeStatus.intervalDays })
  }
  return t('profile.emailDialog.unavailable', { days: emailChangeStatus.remainingDays })
})

const emailChangeButtonTooltip = computed(() => {
  return emailChangeStatus.canChange ? '' : emailChangeStatusText.value
})

const fetchLoginLogs = async () => {
  logLoading.value = true
  try {
    const res = await getLoginLogs({
      page: logPage.value,
      size: logSize.value
    })
    loginLogs.value = res.records
    logTotal.value = Number(res.total)
  } catch (error) {
    console.error('Failed to fetch login logs', error)
  } finally {
    logLoading.value = false
  }
}

const startCurrentEmailCodeCountdown = () => {
  resetCurrentEmailCodeCountdown()
  currentEmailCodeCountdown.value = 60
  currentEmailCodeTimer = window.setInterval(() => {
    if (currentEmailCodeCountdown.value <= 1) {
      resetCurrentEmailCodeCountdown()
      return
    }
    currentEmailCodeCountdown.value -= 1
  }, 1000)
}

const resetCurrentEmailCodeCountdown = () => {
  currentEmailCodeCountdown.value = 0
  if (currentEmailCodeTimer !== null) {
    window.clearInterval(currentEmailCodeTimer)
    currentEmailCodeTimer = null
  }
}

const startNewEmailCodeCountdown = () => {
  resetNewEmailCodeCountdown()
  newEmailCodeCountdown.value = 60
  newEmailCodeTimer = window.setInterval(() => {
    if (newEmailCodeCountdown.value <= 1) {
      resetNewEmailCodeCountdown()
      return
    }
    newEmailCodeCountdown.value -= 1
  }, 1000)
}

const resetNewEmailCodeCountdown = () => {
  newEmailCodeCountdown.value = 0
  if (newEmailCodeTimer !== null) {
    window.clearInterval(newEmailCodeTimer)
    newEmailCodeTimer = null
  }
}

const startPasswordCodeCountdown = () => {
  resetPasswordCodeCountdown()
  passwordCodeCountdown.value = 60
  passwordCodeTimer = window.setInterval(() => {
    if (passwordCodeCountdown.value <= 1) {
      resetPasswordCodeCountdown()
      return
    }
    passwordCodeCountdown.value -= 1
  }, 1000)
}

const resetPasswordCodeCountdown = () => {
  passwordCodeCountdown.value = 0
  if (passwordCodeTimer !== null) {
    window.clearInterval(passwordCodeTimer)
    passwordCodeTimer = null
  }
}

const resetEmailDialog = () => {
  emailForm.currentEmailCode = ''
  emailForm.newEmail = ''
  emailForm.newEmailPrefix = ''
  emailForm.newEmailCode = ''
  resetCurrentEmailCodeCountdown()
  resetNewEmailCodeCountdown()
}

const validateChangeEmailTarget = () => {
  const emailValue = composedNewEmail.value
  if (!emailValue) {
    ElMessage.warning(t('auth.validation.inputEmail'))
    return false
  }
  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailPattern.test(emailValue)) {
    ElMessage.warning(t('auth.validation.emailFormat'))
    return false
  }
  return true
}

const handleSendCurrentEmailCode = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!emailChangeStatus.canChange) {
    ElMessage.warning(emailChangeStatusText.value)
    return
  }
  sendingCurrentEmailCode.value = true
  try {
    await sendCurrentEmailChangeCode()
    ElMessage.success(t('profile.emailDialog.currentCodeSent'))
    startCurrentEmailCodeCountdown()
  } catch (error) {
    console.error('Failed to send current email code', error)
  } finally {
    sendingCurrentEmailCode.value = false
  }
}

const handleSendNewEmailCode = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!emailChangeStatus.canChange) {
    ElMessage.warning(emailChangeStatusText.value)
    return
  }
  if (!validateChangeEmailTarget()) {
    return
  }
  sendingNewEmailCode.value = true
  try {
    await sendNewEmailChangeCode({ newEmail: composedNewEmail.value })
    ElMessage.success(t('profile.emailDialog.newCodeSent'))
    startNewEmailCodeCountdown()
  } catch (error) {
    console.error('Failed to send new email code', error)
  } finally {
    sendingNewEmailCode.value = false
  }
}

const submitChangeEmail = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!emailChangeStatus.canChange) {
    ElMessage.warning(emailChangeStatusText.value)
    return
  }
  if (!/^\d{6}$/.test(emailForm.currentEmailCode.trim()) || !/^\d{6}$/.test(emailForm.newEmailCode.trim())) {
    ElMessage.warning(t('auth.validation.emailCodeFormat'))
    return
  }
  if (!validateChangeEmailTarget()) {
    return
  }
  emailSubmitting.value = true
  try {
    await changeEmail({
      currentEmailCode: emailForm.currentEmailCode.trim(),
      newEmail: composedNewEmail.value,
      newEmailCode: emailForm.newEmailCode.trim()
    })
    ElMessage.success(t('profile.emailDialog.success'))
    emailDialogVisible.value = false
    userStore.userLogout()
    await router.push('/login')
  } catch (error) {
    console.error('Failed to change email', error)
  } finally {
    emailSubmitting.value = false
  }
}

const submitEnableTwoFactor = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!/^\d{6}$/.test(twoFactorSetup.code.trim())) {
    ElMessage.warning(t('profile.security.codePlaceholder'))
    return
  }

  twoFactorSubmitting.value = true
  try {
    await enableTwoFactor({ code: twoFactorSetup.code.trim() })
    ElMessage.success(t('profile.security.setupSuccess'))
    twoFactorSetupVisible.value = false
    await fetchProfile()
  } catch (error) {
    console.error('Failed to enable two factor', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const submitDisableTwoFactor = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!/^\d{6}$/.test(twoFactorDisableCode.value.trim())) {
    ElMessage.warning(t('profile.security.disableCodePlaceholder'))
    return
  }

  twoFactorSubmitting.value = true
  try {
    const code = twoFactorDisableCode.value.trim()
    await disableTwoFactor({
      emailCode: code,
      otpCode: code
    })
    ElMessage.success(t('profile.security.disableSuccess'))
    twoFactorDisableVisible.value = false
    resetDisableCodeCountdown()
    await fetchProfile()
  } catch (error) {
    console.error('Failed to disable two factor', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const submitChangePassword = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!passwordForm.emailCode || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    ElMessage.warning(t('profile.passwordDialog.incomplete'))
    return
  }
  if (!/^\d{6}$/.test(passwordForm.emailCode.trim())) {
    ElMessage.warning(t('auth.validation.emailCodeFormat'))
    return
  }
  if (passwordForm.newPassword.length < 8 || passwordForm.newPassword.length > 32) {
    ElMessage.warning(t('auth.validation.passwordRange'))
    return
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).+$/.test(passwordForm.newPassword)) {
    ElMessage.warning(t('auth.validation.passwordMustIncludeLetterAndNumber'))
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning(t('profile.passwordDialog.mismatch'))
    return
  }
  
  passwordLoading.value = true
  try {
    await changePassword({
      emailCode: passwordForm.emailCode.trim(),
      newPassword: passwordForm.newPassword
    })
    ElMessage.success(t('profile.passwordDialog.success'))
    passwordDialogVisible.value = false
    resetPasswordCodeCountdown()
    userStore.userLogout()
    window.location.reload()
  } catch (error) {
    ElMessage.error(t('profile.passwordDialog.fail'))
  } finally {
    passwordLoading.value = false
  }
}

const handleSendChangePasswordCode = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  sendingPasswordCode.value = true
  try {
    await sendChangePasswordCode()
    ElMessage.success(t('profile.passwordDialog.codeSent'))
    startPasswordCodeCountdown()
  } catch (error) {
    console.error('Failed to send password change code', error)
  } finally {
    sendingPasswordCode.value = false
  }
}

// Watch tab change to fetch logs
watch(activeTab, (val) => {
  if (val === 'log' && loginLogs.value.length === 0) {
    fetchLoginLogs()
  }
})

const getStatusType = (status: number) => {
  switch (status) {
    case 0: return 'success'
    case 1: return 'warning'
    case 2: return 'danger'
    default: return 'info'
  }
}

const getStatusText = (status: number) => {
  switch (status) {
    case 0: return t('profile.status.normal')
    case 1: return t('profile.status.frozen')
    case 2: return t('profile.status.banned')
    default: return t('domain.statusText.unknown')
  }
}

const formatDate = (dateStr?: string) => {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').split('.')[0]
}

const fetchPublicConfig = async () => {
  try {
    const config = await getPublicConfig()
    allowUserTwoFactor.value = config.allow_user_two_factor === 'true'
    allowAllEmailRegister.value = config.allow_all_email_register !== 'false'
    allowedEmailSuffixList.value = (config.allowed_email_suffixes || '')
      .split(/[\n,\r]+/)
      .map(item => item.trim())
      .filter(Boolean)
    if (!allowAllEmailRegister.value) {
      selectedNewEmailSuffix.value = allowedEmailSuffixList.value[0] || ''
    }
  } catch (error) {
    console.error('Failed to fetch public config', error)
  }
}

const fetchEmailChangeStatus = async () => {
  try {
    const res = await getEmailChangeStatus()
    emailChangeStatus.intervalDays = res.intervalDays
    emailChangeStatus.canChange = res.canChange
    emailChangeStatus.remainingDays = res.remainingDays
    emailChangeStatus.currentEmail = res.currentEmail
  } catch (error) {
    console.error('Failed to fetch email change status', error)
  }
}

const fetchProfile = async () => {
  try {
    const res = await getUserProfile()
    res.mailPushPreference ??= 0
    res.domainCount = Number(res.domainCount || 0)
    res.registeredDays = Number(res.registeredDays || 0)
    userInfo.value = res
    whoisForm.whoisPublic = Number(res.whoisPublic || 0)
    whoisForm.whoisContactName = res.whoisContactName || ''
    whoisForm.whoisContactCountry = res.whoisContactCountry || ''
    whoisForm.whoisContactEmail = res.whoisContactEmail || ''
    whoisForm.whoisContactLinks = res.whoisContactLinks || ''
    // Update store
    userStore.setUserInfo(res)
    emailChangeStatus.currentEmail = res.email
  } catch (error) {
    console.error('Failed to fetch user profile', error)
  }
}

const handleUpdateProfile = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  updating.value = true
  try {
    await updateProfile({
      realName: userInfo.value.realName,
      phone: userInfo.value.phone,
      country: userInfo.value.country,
      occupation: userInfo.value.occupation,
      githubUsername: userInfo.value.githubUsername,
      socialUrl: userInfo.value.socialUrl,
      mailPushPreference: userInfo.value.mailPushPreference,
      otherInfo: userInfo.value.otherInfo
    })
    ElMessage.success(t('profile.basic.success'))
    fetchProfile()
  } catch (error) {
    ElMessage.error(t('profile.basic.fail'))
  } finally {
    updating.value = false
  }
}

const handleSaveWhoisContact = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (whoisFormRef.value) {
    try {
      await whoisFormRef.value.validate()
    } catch (e) {
      return
    }
  }
  whoisSaving.value = true
  try {
    await updateWhoisContact({
      whoisPublic: whoisForm.whoisPublic,
      whoisContactName: whoisForm.whoisContactName?.trim() || '',
      whoisContactCountry: whoisForm.whoisContactCountry?.trim() || '',
      whoisContactEmail: whoisForm.whoisContactEmail?.trim() || '',
      whoisContactLinks: whoisForm.whoisContactLinks || ''
    })
    ElMessage.success(t('profile.whois.success'))
    fetchProfile()
  } catch (error) {
    // global error handler will show backend message
  } finally {
    whoisSaving.value = false
  }
}

const handleChangeEmail = () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  resetEmailDialog()
  emailDialogVisible.value = true
}

const handleChangePassword = () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  passwordDialogVisible.value = true
  passwordForm.emailCode = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
}

const handleTwoFactorAction = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  if (!twoFactorAvailable.value) {
    ElMessage.warning(t('profile.security.unavailable'))
    return
  }

  if (userInfo.value.twoFactorEnabled) {
    twoFactorDisableCode.value = ''
    resetDisableCodeCountdown()
    twoFactorDisableVisible.value = true
    return
  }

  twoFactorSubmitting.value = true
  try {
    const res = await setupTwoFactor()
    twoFactorSetup.secret = res.secret
    twoFactorSetup.otpAuthUrl = res.otpAuthUrl
    twoFactorSetup.code = ''
    twoFactorSetupVisible.value = true
  } catch (error) {
    console.error('Failed to setup two factor', error)
  } finally {
    twoFactorSubmitting.value = false
  }
}

const startDisableCodeCountdown = () => {
  resetDisableCodeCountdown()
  disableCodeCountdown.value = 60
  disableCodeTimer = window.setInterval(() => {
    if (disableCodeCountdown.value <= 1) {
      resetDisableCodeCountdown()
      return
    }
    disableCodeCountdown.value -= 1
  }, 1000)
}

const resetDisableCodeCountdown = () => {
  disableCodeCountdown.value = 0
  if (disableCodeTimer !== null) {
    window.clearInterval(disableCodeTimer)
    disableCodeTimer = null
  }
}

const handleSendDisableTwoFactorCode = async () => {
  if (profileRestricted.value) {
    ElMessage.warning(t('profile.restrictAlert'))
    return
  }
  sendingDisableCode.value = true
  try {
    await sendDisableTwoFactorCode()
    ElMessage.success(t('profile.security.disableCodeSent'))
    startDisableCodeCountdown()
  } catch (error) {
    console.error('Failed to send disable two factor code', error)
  } finally {
    sendingDisableCode.value = false
  }
}

onMounted(() => {
  if (userStore.userInfo) {
    userInfo.value = userStore.userInfo as UserProfile
  }
  fetchPublicConfig()
  fetchProfile()
  fetchEmailChangeStatus()
})

onBeforeUnmount(() => {
  resetPasswordCodeCountdown()
  resetCurrentEmailCodeCountdown()
  resetNewEmailCodeCountdown()
  resetDisableCodeCountdown()
})
</script>

<style scoped>
/* .profile-container {
  min-height: calc(100vh - 140px);
} */

.whois-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.whois-header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.mb-20 {
  margin-bottom: 20px;
}

.user-card {
  position: relative;
  overflow: hidden;
}

.user-card-header {
  height: 12em;
  background: linear-gradient(135deg, #1890ff 0%, #367dcf 100%);
  background-image: url(/public/picture/00004-3458256507.png);
  background-size: cover;
}

.user-card-body {
  padding: 0 20px 20px;
  text-align: center;
}

.avatar-wrapper {
  margin-top: -50px;
  margin-bottom: 15px;
  display: flex;
  justify-content: center;
  position: relative;
  cursor: pointer;
}

.avatar-wrapper:hover .avatar-edit-overlay {
  opacity: 1;
}

.avatar-edit-overlay {
  position: absolute;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  justify-content: center;
  align-items: center;
  color: #fff;
  font-size: 24px;
  opacity: 0;
  transition: opacity 0.3s;
  pointer-events: none;
}

.user-avatar {
  border: 4px solid #fff;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  font-size: 32px;
  font-weight: bold;
}

.username {
  margin: 0 0 10px 0;
  font-size: 22px;
  font-weight: 600;
  color: #2c3e50;
}

.user-status-tag {
  margin-bottom: 20px;
}

.user-status-tag span {
  margin: auto 3px;
}

.quote-divider {
  margin: 20px 0 15px;
  opacity: 0.5;
}

.quote-section {
  padding: 0 10px;
  position: relative;
  cursor: pointer;
  transition: all 0.3s;
  border-radius: 8px;
  /* margin-top: 30px; */
  background: #f7f7f799;
}

.quote-section:hover .quote-icon {
  color: #3598ff;
  opacity: 0.9;
}

.quote-icon {
  position: absolute;
  font-size: 18px;
  color: #4083ff;
  opacity: 0.4;
}

.quote-icon.left {
  top: 10px;
  left: 10px;
}

.quote-icon.right {
  bottom: 35px;
  right: 5px;
  transform: rotate(180deg);
}

.quote-content {
  font-size: 15px;
  color: #5f6368;
  line-height: 1.6;
  font-style: italic;
  padding: 0 20px;
  padding-top: 30px;
}

.quote-author {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  font-size: 13px;
  color: #9aa0a6;
  margin-top: 8px;
}

.quote-author .el-icon {
  margin-right: 5px;
  font-size: 14px;
}

.refreshing {
  animation: rotate 0.5s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.user-info-list {
  padding: 0 5px;
}

.avatar-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(80px, 1fr));
  gap: 20px;
  padding: 10px;
  max-height: 400px;
  overflow-y: auto;
}

.avatar-item {
  position: relative;
  cursor: pointer;
  border-radius: 50%;
  width: 100px;
  height: 100px;
  padding: 8px;
  border: 2px solid transparent;
  transition: all 0.3s;
  display: flex;
  justify-content: center;
  align-items: center;
  justify-self: center;
  box-sizing: border-box;
}

.avatar-item :deep(.el-avatar) {
  flex: 0 0 auto;
}

.avatar-item :deep(.el-avatar img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-item:hover {
  transform: scale(1.05);
  border-color: #409eff;
}

.avatar-item.active {
  border-color: #409eff;
  background-color: rgba(64, 158, 255, 0.1);
}

.active-check {
  position: absolute;
  bottom: 0;
  right: 0;
  background: #409eff;
  color: #fff;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 12px;
  border: 2px solid #fff;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f0f2f5;
  font-size: 14px;
}

.info-item:last-child {
  border-bottom: none;
}

.info-item .label {
  color: #606266;
  display: flex;
  align-items: center;
}

.info-item .label .el-icon {
  margin-right: 8px;
}

.info-item .value {
  color: #303133;
  font-weight: 500;
}

/* .settings-card {
  min-height: 400px;
} */

.settings-form {
  /* max-width: 500px; */
  margin-top: 10px;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.security-list {
  padding: 0 10px;
}

.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  text-align: left;
}

.security-item .title {
  font-size: 16px;
  color: #303133;
  margin-bottom: 5px;
}

.security-item .desc {
  font-size: 13px;
  color: #909399;
}

.two-fa-disabled-tip {
  margin-left: 8px;
}

.two-factor-disable-row {
  display: flex;
  gap: 12px;
}

.email-code-row {
  display: flex;
  gap: 12px;
  width: 100%;
}

.email-code-row .el-input {
  flex: 1;
}

.email-suffix-select {
  width: 150px;
}

.email-suffix-select :deep(.el-select__wrapper) {
  min-height: 38px;
  border: none;
  box-shadow: none !important;
  border-radius: 0;
  background: transparent;
}

.email-suffix-select :deep(.el-select__selected-item) {
  color: #606266;
}

.email-suffix-select :deep(.el-select__caret) {
  color: #909399;
}

.two-factor-disable-row .el-input {
  flex: 1;
}

.two-factor-form {
  margin-top: 16px;
}

.email-change-form {
  margin-top: 16px;
}

.inline-button-wrapper {
  display: inline-flex;
}

:deep(.el-divider--horizontal) {
  margin: 20px 0;
}
</style>

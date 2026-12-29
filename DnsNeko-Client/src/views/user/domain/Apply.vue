<template>
  <div class="apply-page-wrapper">
    <!-- Top Banner -->
    <div class="modern-banner">
      <div class="banner-content">
        <h1 class="banner-title">
          <el-icon class="banner-icon">
            <Tickets />
          </el-icon>
          Apply Domain
        </h1>
      </div>
      <div class="banner-decoration">
        <div class="circle-1"></div>
        <div class="circle-2"></div>
      </div>
    </div>

    <UserPageWithSidebar>
    <el-card shadow="never" class="domain-apply-card border-none">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="header-title">{{ t('domain.applyTitle') }}</span>
          </div>
          <div class="header-right">
            <el-button @click="router.back()" round>
              <el-icon class="mr-1">
                <Back />
              </el-icon>{{ t('common.back') }}
            </el-button>
          </div>
        </div>
      </template>

      <div class="apply-container page-content-shell">
        <el-alert v-if="applyRestricted" :title="t('domain.apply.restrictAlert')" type="error" :closable="false"
          show-icon class="mb-20" />

        <el-card shadow="never" class="mode-select-panel mb-20">
          <div class="mode-select-header">
            <div class="mode-select-title">{{ t('domain.apply.selectMode') }}</div>
            <el-tag :type="applyMode === 'advanced' ? 'warning' : 'primary'" round size="small"
              class="mode-active-tag">
              {{ applyMode === 'free' ? t('domain.apply.modeFree') : t('domain.apply.modeAdvanced') }}
            </el-tag>
          </div>

          <div class="mode-select-grid" role="radiogroup" :aria-label="t('domain.apply.selectMode')">
            <button type="button" class="mode-option-card" :class="{ 'is-active': applyMode === 'free' }"
              role="radio" :aria-checked="applyMode === 'free'" @click="selectApplyMode('free')">
              <span class="mode-option-bg-icon" aria-hidden="true">
                <svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
                  <path d="M512 85.333333a426.666667 426.666667 0 1 0 426.666667 426.666667A426.666667 426.666667 0 0 0 512 85.333333z m0 819.2a392.533333 392.533333 0 1 1 392.533333-392.533333 392.533333 392.533333 0 0 1-392.533333 392.533333z" fill="currentColor" />
                  <path d="M781.141333 375.466667a17.066667 17.066667 0 0 0 15.36 9.386666 17.066667 17.066667 0 0 0 7.68-1.706666 17.066667 17.066667 0 0 0 7.509334-23.04 350.72 350.72 0 0 0-18.944-32.597334 17.066667 17.066667 0 1 0-28.501334 18.773334 280.405333 280.405333 0 0 1 16.896 29.184zM830.805333 525.141333a17.066667 17.066667 0 0 0-18.602666 15.36 273.066667 273.066667 0 0 1-5.12 34.133334 17.066667 17.066667 0 0 0 13.312 20.138666h3.413333a17.066667 17.066667 0 0 0 17.066667-13.653333 334.165333 334.165333 0 0 0 5.632-37.376 17.066667 17.066667 0 0 0-15.701334-18.602667zM721.066667 294.741333a17.066667 17.066667 0 0 0 11.776 4.778667 17.066667 17.066667 0 0 0 12.288-5.290667 17.066667 17.066667 0 0 0 0-24.064A300.373333 300.373333 0 0 0 716.8 245.589333 17.066667 17.066667 0 1 0 695.296 273.066667c8.874667 6.485333 17.578667 13.824 25.770667 21.674666zM804.693333 439.466667a278.698667 278.698667 0 0 1 6.314667 33.28 17.066667 17.066667 0 0 0 17.066667 14.848h2.218666a17.066667 17.066667 0 0 0 14.677334-19.114667 336.896 336.896 0 0 0-6.826667-37.034667 17.066667 17.066667 0 0 0-20.650667-12.458666 17.066667 17.066667 0 0 0-12.8 20.48zM605.696 225.450667a262.656 262.656 0 0 1 31.573333 12.288 18.090667 18.090667 0 0 0 7.168 1.536 17.066667 17.066667 0 0 0 15.530667-9.898667 17.066667 17.066667 0 0 0-8.533333-22.698667 293.546667 293.546667 0 0 0-35.157334-13.653333 17.066667 17.066667 0 0 0-21.504 10.752 17.066667 17.066667 0 0 0 10.922667 21.674667zM793.770667 643.754667a17.066667 17.066667 0 0 0-15.36 9.557333 295.253333 295.253333 0 0 1-42.666667 60.586667 249.856 249.856 0 0 0 3.413333-64.170667 368.981333 368.981333 0 0 0-8.704-60.245333l51.2-29.184a17.066667 17.066667 0 1 0-17.066666-29.696l-42.496 24.576a597.333333 597.333333 0 0 0-48.64-116.394667l72.362666-41.813333a17.066667 17.066667 0 0 0-17.066666-29.525334L655.872 409.6A601.770667 601.770667 0 0 0 580.266667 308.906667l42.154666-24.405334a17.066667 17.066667 0 0 0-17.066666-29.525333l-51.2 29.013333a412.672 412.672 0 0 0-47.786667-37.717333 260.949333 260.949333 0 0 0-57.856-28.842667 299.008 299.008 0 0 1 63.488-6.997333h11.264a17.066667 17.066667 0 0 0 17.066667-17.066667 17.066667 17.066667 0 0 0-17.066667-17.066666h-12.458667a335.701333 335.701333 0 1 0 297.984 492.544 16.042667 16.042667 0 0 0 2.048-8.021334 17.066667 17.066667 0 0 0-17.066666-17.066666z m-102.4-70.997334L597.333333 626.688l-62.464-108.373333 108.032-62.464a569.173333 569.173333 0 0 1 48.469334 116.906666z m-185.685334-37.376l62.634667 108.373334-93.354667 53.76A576.341333 576.341333 0 0 1 397.653333 597.333333z m-125.098666 32.768a572.416 572.416 0 0 1-47.786667-116.906666l93.866667-53.930667 62.464 108.373333zM626.346667 426.666667l-108.032 62.293333-62.634667-108.714667 93.354667-53.930666A568.832 568.832 0 0 1 626.346667 426.666667zM397.141333 242.005333a170.666667 170.666667 0 0 1 90.282667 32.768 358.4 358.4 0 0 1 35.669333 27.136l-84.48 48.810667-61.44-106.325333a84.138667 84.138667 0 0 1 19.968-2.389334z m-49.493333 19.626667L409.6 367.786667l-85.333333 48.64c-12.458667-68.437333-5.461333-126.293333 23.381333-154.794667z m-59.562667 49.152a316.757333 316.757333 0 0 0 5.12 123.904l-81.066666 46.762667a299.008 299.008 0 0 1 75.946666-170.666667z m-77.141333 210.773333l91.136-52.565333a609.962667 609.962667 0 0 0 48.981333 116.224l-108.032 62.293333a300.373333 300.373333 0 0 1-32.085333-125.952z m49.152 155.648L368.128 614.4A599.381333 599.381333 0 0 0 443.733333 715.264L353.28 768a304.64 304.64 0 0 1-93.184-90.794667z m251.904 136.533334a298.837333 298.837333 0 0 1-123.392-26.794667l81.066667-46.592a314.88 314.88 0 0 0 105.301333 66.56 296.618667 296.618667 0 0 1-62.976 6.656z m-10.752-91.648l84.138667-48.64 61.269333 106.154666c-39.253333 10.410667-92.672-11.605333-145.408-57.685333z m174.933333 40.448L614.4 656.213333l85.333333-48.810666a347.989333 347.989333 0 0 1 5.802667 44.373333c2.56 49.834667-7.850667 88.746667-29.354667 110.592z" fill="currentColor" />
                </svg>
              </span>
              <div class="mode-option-main">
                <div class="mode-option-icon free-icon">
                  <el-icon>
                    <MostlyCloudy />
                  </el-icon>
                </div>
                <div class="mode-option-body">
                  <div class="mode-option-title-row">
                    <div class="mode-option-title">{{ t('domain.apply.modeFree') }}</div>
                    <span v-if="applyMode === 'free'" class="mode-selected-mark">
                      <el-icon>
                        <CircleCheck />
                      </el-icon>
                    </span>
                  </div>
                  <div class="mode-option-suffixes">
                    <template v-if="freeSuffixLabels.length">
                      <el-tag v-for="suffix in freeSuffixLabels" :key="suffix" size="small" effect="plain" round
                        class="mode-suffix-tag">
                        {{ suffix }}
                      </el-tag>
                    </template>
                    <span v-else class="mode-suffix-empty">{{ t('domain.apply.noAvailableSuffix') }}</span>
                  </div>
                </div>
              </div>
              <p class="mode-option-desc">{{ t('domain.apply.modeFreeDesc') }}</p>
            </button>

            <button type="button" class="mode-option-card mode-option-card--advanced"
              :class="{ 'is-active': applyMode === 'advanced' }" role="radio" :aria-checked="applyMode === 'advanced'"
              @click="selectApplyMode('advanced')">
              <span class="mode-option-bg-icon" aria-hidden="true">
                <svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg">
                  <path d="M512 85.333333a426.666667 426.666667 0 1 0 426.666667 426.666667A426.666667 426.666667 0 0 0 512 85.333333z m0 819.2a392.533333 392.533333 0 1 1 392.533333-392.533333 392.533333 392.533333 0 0 1-392.533333 392.533333z" fill="currentColor" />
                  <path d="M781.141333 375.466667a17.066667 17.066667 0 0 0 15.36 9.386666 17.066667 17.066667 0 0 0 7.68-1.706666 17.066667 17.066667 0 0 0 7.509334-23.04 350.72 350.72 0 0 0-18.944-32.597334 17.066667 17.066667 0 1 0-28.501334 18.773334 280.405333 280.405333 0 0 1 16.896 29.184zM830.805333 525.141333a17.066667 17.066667 0 0 0-18.602666 15.36 273.066667 273.066667 0 0 1-5.12 34.133334 17.066667 17.066667 0 0 0 13.312 20.138666h3.413333a17.066667 17.066667 0 0 0 17.066667-13.653333 334.165333 334.165333 0 0 0 5.632-37.376 17.066667 17.066667 0 0 0-15.701334-18.602667zM721.066667 294.741333a17.066667 17.066667 0 0 0 11.776 4.778667 17.066667 17.066667 0 0 0 12.288-5.290667 17.066667 17.066667 0 0 0 0-24.064A300.373333 300.373333 0 0 0 716.8 245.589333 17.066667 17.066667 0 1 0 695.296 273.066667c8.874667 6.485333 17.578667 13.824 25.770667 21.674666zM804.693333 439.466667a278.698667 278.698667 0 0 1 6.314667 33.28 17.066667 17.066667 0 0 0 17.066667 14.848h2.218666a17.066667 17.066667 0 0 0 14.677334-19.114667 336.896 336.896 0 0 0-6.826667-37.034667 17.066667 17.066667 0 0 0-20.650667-12.458666 17.066667 17.066667 0 0 0-12.8 20.48zM605.696 225.450667a262.656 262.656 0 0 1 31.573333 12.288 18.090667 18.090667 0 0 0 7.168 1.536 17.066667 17.066667 0 0 0 15.530667-9.898667 17.066667 17.066667 0 0 0-8.533333-22.698667 293.546667 293.546667 0 0 0-35.157334-13.653333 17.066667 17.066667 0 0 0-21.504 10.752 17.066667 17.066667 0 0 0 10.922667 21.674667zM793.770667 643.754667a17.066667 17.066667 0 0 0-15.36 9.557333 295.253333 295.253333 0 0 1-42.666667 60.586667 249.856 249.856 0 0 0 3.413333-64.170667 368.981333 368.981333 0 0 0-8.704-60.245333l51.2-29.184a17.066667 17.066667 0 1 0-17.066666-29.696l-42.496 24.576a597.333333 597.333333 0 0 0-48.64-116.394667l72.362666-41.813333a17.066667 17.066667 0 0 0-17.066666-29.525334L655.872 409.6A601.770667 601.770667 0 0 0 580.266667 308.906667l42.154666-24.405334a17.066667 17.066667 0 0 0-17.066666-29.525333l-51.2 29.013333a412.672 412.672 0 0 0-47.786667-37.717333 260.949333 260.949333 0 0 0-57.856-28.842667 299.008 299.008 0 0 1 63.488-6.997333h11.264a17.066667 17.066667 0 0 0 17.066667-17.066667 17.066667 17.066667 0 0 0-17.066667-17.066666h-12.458667a335.701333 335.701333 0 1 0 297.984 492.544 16.042667 16.042667 0 0 0 2.048-8.021334 17.066667 17.066667 0 0 0-17.066666-17.066666z m-102.4-70.997334L597.333333 626.688l-62.464-108.373333 108.032-62.464a569.173333 569.173333 0 0 1 48.469334 116.906666z m-185.685334-37.376l62.634667 108.373334-93.354667 53.76A576.341333 576.341333 0 0 1 397.653333 597.333333z m-125.098666 32.768a572.416 572.416 0 0 1-47.786667-116.906666l93.866667-53.930667 62.464 108.373333zM626.346667 426.666667l-108.032 62.293333-62.634667-108.714667 93.354667-53.930666A568.832 568.832 0 0 1 626.346667 426.666667zM397.141333 242.005333a170.666667 170.666667 0 0 1 90.282667 32.768 358.4 358.4 0 0 1 35.669333 27.136l-84.48 48.810667-61.44-106.325333a84.138667 84.138667 0 0 1 19.968-2.389334z m-49.493333 19.626667L409.6 367.786667l-85.333333 48.64c-12.458667-68.437333-5.461333-126.293333 23.381333-154.794667z m-59.562667 49.152a316.757333 316.757333 0 0 0 5.12 123.904l-81.066666 46.762667a299.008 299.008 0 0 1 75.946666-170.666667z m-77.141333 210.773333l91.136-52.565333a609.962667 609.962667 0 0 0 48.981333 116.224l-108.032 62.293333a300.373333 300.373333 0 0 1-32.085333-125.952z m49.152 155.648L368.128 614.4A599.381333 599.381333 0 0 0 443.733333 715.264L353.28 768a304.64 304.64 0 0 1-93.184-90.794667z m251.904 136.533334a298.837333 298.837333 0 0 1-123.392-26.794667l81.066667-46.592a314.88 314.88 0 0 0 105.301333 66.56 296.618667 296.618667 0 0 1-62.976 6.656z m-10.752-91.648l84.138667-48.64 61.269333 106.154666c-39.253333 10.410667-92.672-11.605333-145.408-57.685333z m174.933333 40.448L614.4 656.213333l85.333333-48.810666a347.989333 347.989333 0 0 1 5.802667 44.373333c2.56 49.834667-7.850667 88.746667-29.354667 110.592z" fill="currentColor" />
                </svg>
              </span>
              <div class="mode-option-main">
                <div class="mode-option-icon advanced-icon">
                  <el-icon>
                    <Star />
                  </el-icon>
                </div>
                <div class="mode-option-body">
                  <div class="mode-option-title-row">
                    <div class="mode-option-title">{{ t('domain.apply.modeAdvanced') }}</div>
                    <el-tag type="warning" effect="dark" size="small" round class="mode-advanced-badge">
                      {{ t('domain.apply.modeAdvancedBadge') }}
                    </el-tag>
                    <span v-if="applyMode === 'advanced'" class="mode-selected-mark">
                      <el-icon>
                        <CircleCheck />
                      </el-icon>
                    </span>
                  </div>
                  <div class="mode-option-suffixes">
                    <template v-if="advancedSuffixLabels.length">
                      <el-tag v-for="suffix in advancedSuffixLabels" :key="suffix" size="small" type="warning"
                        effect="plain" round class="mode-suffix-tag">
                        {{ suffix }}
                      </el-tag>
                    </template>
                    <span v-else class="mode-suffix-empty">{{ t('domain.apply.noAvailableSuffix') }}</span>
                  </div>
                </div>
              </div>
              <p class="mode-option-desc">{{ t('domain.apply.modeAdvancedDesc') }}</p>
            </button>
          </div>
        </el-card>

        <el-card shadow="never" class="steps-panel">
          <el-steps :active="currentStep" finish-status="success" align-center
            class="modern-steps apply-steps" :class="{ 'apply-steps--advanced': applyMode === 'advanced' }">
            <el-step v-for="(step, index) in stepTitles" :key="index" :title="step" />
          </el-steps>
        </el-card>

        <!-- Free Step 1: Agreement -->
        <div v-show="applyMode === 'free' && currentStep === 0" class="step-content">
          <div class="free-agreement-card mb-20">
            <el-alert type="primary" effect="dark" center class="mb-16" :closable="false">{{
              t('domain.apply.readAgreement')
              }}</el-alert>

            <el-collapse expand-icon-position="left" accordion class="free-agreement-collapse">
              <el-collapse-item :title="t('domain.apply.serviceDesc')" name="1">
                <div class="agreement-text">
                  <p>{{ t('public.agreementContent.p2') }}</p>
                </div>
              </el-collapse-item>
              <el-collapse-item :title="t('domain.apply.prohibitedContent')" name="2">
                <div class="agreement-text">
                  <p>{{ t('public.agreementContent.p3') }}</p>
                  <ul>
                    <li>{{ t('public.agreementContent.l1') }}</li>
                    <li>{{ t('public.agreementContent.l2') }}</li>
                    <li>{{ t('public.agreementContent.l3') }}</li>
                    <li>{{ t('public.agreementContent.l4') }}</li>
                    <li>{{ t('public.agreementContent.l5') }}</li>
                    <li>{{ t('public.agreementContent.l6') }}</li>
                    <li>{{ t('public.agreementContent.l7') }}</li>
                  </ul>
                </div>
              </el-collapse-item>
              <el-collapse-item :title="t('domain.apply.violationHandling')" name="3">
                <div class="agreement-text">
                  <p>{{ t('public.agreementContent.p4') }}</p>
                  <p>{{ t('public.agreementContent.p5') }}</p>
                </div>
              </el-collapse-item>
            </el-collapse>
          </div>

          <div class="agreement-checkboxes mb-20">
            <el-checkbox v-model="agreementChecked1">{{ t('domain.apply.agree1') }}</el-checkbox>
            <el-checkbox v-model="agreementChecked2">{{ t('domain.apply.agree2') }}</el-checkbox>
          </div>

          <div class="step-actions">
            <el-button type="primary" :disabled="!agreementChecked1 || !agreementChecked2" @click="currentStep = 1">
              {{ t('domain.apply.nextStep') }}
              <el-icon style="margin-left: 3px;">
                <Promotion />
              </el-icon>
            </el-button>
          </div>
        </div>

        <!-- Advanced Step 1: Terms -->
        <div v-show="applyMode === 'advanced' && currentStep === 0" class="step-content advanced-step-content">
          <div class="advanced-terms-card mb-20">
            <h3 class="advanced-terms-title">{{ t('domain.apply.advancedTermsTitle') }}</h3>
            <p class="advanced-terms-alert-text">{{ t('domain.apply.advancedTermsAlert') }}</p>
            <p class="advanced-terms-intro">{{ t('domain.apply.advancedTermsIntro') }}</p>

            <ol class="advanced-terms-list">
              <li v-for="(item, index) in advancedTermItems" :key="index">{{ item }}</li>
            </ol>

            <p class="advanced-terms-note">{{ t('domain.apply.advancedTermsPolicy') }}</p>
            <p class="advanced-terms-note">{{ t('domain.apply.advancedTermsNote') }}</p>
          </div>

          <div class="agreement-checkboxes mb-20">
            <el-checkbox v-model="advancedAgreementChecked">{{ t('domain.apply.advancedAgree') }}</el-checkbox>
          </div>

          <div class="step-actions">
            <el-button type="primary" :disabled="!advancedAgreementChecked" @click="goNextFromAdvancedTerms">
              {{ t('domain.apply.nextStep') }}
              <el-icon style="margin-left: 3px;">
                <Promotion />
              </el-icon>
            </el-button>
          </div>
        </div>

        <!-- Advanced Step 2: GitHub Binding -->
        <div v-show="applyMode === 'advanced' && hasGithubStep && currentStep === 1"
          class="step-content advanced-step-content">
          <el-card shadow="never" class="github-binding-card mb-20">
            <div class="github-card-header">
              <div class="github-brand">
                <svg class="github-logo" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="currentColor"
                    d="M12 0C5.37 0 0 5.37 0 12c0 5.31 3.435 9.795 8.205 11.385.6.105.825-.255.825-.57 0-.285-.015-1.23-.015-2.235-3.015.555-3.795-.735-4.035-1.41-.135-.345-.72-1.41-1.23-1.695-.42-.225-1.02-.78-.015-.795.945-.015 1.62.87 1.845 1.23 1.08 1.815 2.805 1.305 3.495.99.105-.78.42-1.305.765-1.605-2.67-.3-5.46-1.335-5.46-5.925 0-1.305.465-2.385 1.23-3.225-.12-.3-.54-1.53.12-3.18 0 0 1.005-.315 3.3 1.23.96-.27 1.98-.405 3-.405s2.04.135 3 .405c2.295-1.56 3.3-1.23 3.3-1.23.66 1.65.24 2.88.12 3.18.765.84 1.23 1.905 1.23 3.225 0 4.605-2.805 5.625-5.475 5.925.435.375.81 1.095.81 2.22 0 1.605-.015 2.895-.015 3.3 0 .315.225.69.825.57A12.02 12.02 0 0 0 24 12c0-6.63-5.37-12-12-12z" />
                </svg>
                <div style="text-align: left;">
                  <div class="github-card-title">{{ t('domain.apply.githubVerifyTitle') }}</div>
                  <div class="github-card-subtitle">{{ t('domain.apply.githubVerifySubtitle') }}</div>
                </div>
              </div>
              <el-tag v-if="canProceedFromGithubStep" type="success" effect="dark" round size="small">
                {{ t('domain.apply.githubBoundValid') }}
              </el-tag>
            </div>

            <div class="github-requirements">
              <div class="github-condition-title">{{ t('domain.apply.githubConditionTitle') }}</div>
              <ul class="github-condition-list">
                <li>
                  <el-icon class="condition-icon">
                    <CircleCheck />
                  </el-icon>
                  <span>{{ t('domain.apply.githubConditionYears', { years: githubMinYears }) }}|{{ t('domain.apply.githubConditionBefore', { date: requiredCreatedBeforeText }) }}</span>
                </li>
              </ul>
            </div>

            <div v-if="githubBindingLoading" class="github-status-panel github-status-panel--loading">
              <el-icon class="is-loading status-icon">
                <Loading />
              </el-icon>
              <span>{{ t('common.loading') }}</span>
            </div>

            <div v-else-if="githubBinding?.bound && githubBinding.valid"
              class="github-status-panel github-status-panel--success">
              <el-avatar :size="64" :src="githubBinding.githubAvatarUrl" class="github-avatar" />
              <div class="github-bound-info">
                <div class="github-bound-login">@{{ githubBinding.githubLogin }}</div>
                <div class="github-bound-meta">
                  {{ t('domain.apply.githubRegisteredAt', { date: formatDateTime(githubBinding.githubCreatedAt) }) }}
                </div>
                <el-tag type="success" size="small" effect="plain">{{ t('domain.apply.githubBoundValid') }}</el-tag>
              </div>
            </div>

            <div v-else class="github-status-panel github-status-panel--pending">
              <div class="github-unbound-main">
                <div class="github-pending-icon">
                  <el-icon>
                    <Link />
                  </el-icon>
                </div>
                <div class="github-unbound-text">
                  <p class="github-unbound-title">{{ t('domain.apply.githubUnboundTitle') }}</p>
                  <p class="github-unbound-desc">{{ githubBinding?.message || t('domain.apply.githubUnboundTip') }}</p>
                </div>
              </div>
              <el-button type="primary" class="github-bind-btn" :loading="bindingSubmitting"
                @click="handleStartGithubBinding">
                <svg class="github-btn-logo" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="currentColor"
                    d="M12 0C5.37 0 0 5.37 0 12c0 5.31 3.435 9.795 8.205 11.385.6.105.825-.255.825-.57 0-.285-.015-1.23-.015-2.235-3.015.555-3.795-.735-4.035-1.41-.135-.345-.72-1.41-1.23-1.695-.42-.225-1.02-.78-.015-.795.945-.015 1.62.87 1.845 1.23 1.08 1.815 2.805 1.305 3.495.99.105-.78.42-1.305.765-1.605-2.67-.3-5.46-1.335-5.46-5.925 0-1.305.465-2.385 1.23-3.225-.12-.3-.54-1.53.12-3.18 0 0 1.005-.315 3.3 1.23.96-.27 1.98-.405 3-.405s2.04.135 3 .405c2.295-1.56 3.3-1.23 3.3-1.23.66 1.65.24 2.88.12 3.18.765.84 1.23 1.905 1.23 3.225 0 4.605-2.805 5.625-5.475 5.925.435.375.81 1.095.81 2.22 0 1.605-.015 2.895-.015 3.3 0 .315.225.69.825.57A12.02 12.02 0 0 0 24 12c0-6.63-5.37-12-12-12z" />
                </svg>
                {{ t('domain.apply.githubBindButton') }}
              </el-button>
            </div>
          </el-card>

          <div class="step-actions">
            <el-button @click="currentStep = 0">{{ t('domain.apply.prevStep') }}</el-button>
            <el-button type="primary" :disabled="!canProceedFromGithubStep" @click="currentStep = domainStepIndex">
              {{ t('domain.apply.nextStep') }}
            </el-button>
          </div>
        </div>

        <!-- Domain Form Step -->
        <div v-show="currentStep === domainStepIndex" class="step-content">
          <el-alert :title="t('domain.apply.alert2')" type="info" :closable="false" center class="mb-20"
            effect="dark" />
          <el-alert :title="t('domain.apply.alert')" type="primary" :closable="false" center show-icon class="mb-20"
            effect="dark" />

          <el-form ref="applyFormRef" :model="applyForm" :rules="rules" class="apply-form custom-apply-form"
            v-loading="loading" label-position="top">
            <!-- Domain Prefix Card -->
            <div class="form-section-card mb-20">
              <div class="section-header section-header-cat1">
                <div class="icon-wrapper blue-icon">
                  <el-icon>
                    <EditPen />
                  </el-icon>
                </div>
                <div class="header-content">
                  <div class="title">
                    {{ t('domain.apply.prefix') }}
                    <el-tag size="small" type="danger" effect="light" class="ml-2 required-tag">必填</el-tag>
                  </div>
                  <div class="desc">{{ t('domain.apply.prefixPlaceholder') }}</div>
                </div>
              </div>

              <el-form-item prop="prefix" label-width="0">
                <div class="domain-input-group"
                  :class="{ 'domain-input-group--advanced': applyMode === 'advanced' }">
                  <el-input v-model="applyForm.prefix" :placeholder="t('domain.apply.prefixPlaceholder2')"
                    class="domain-prefix-input" maxlength="63" show-word-limit
                    @input="applyForm.prefix = applyForm.prefix.toLowerCase()" />
                  <el-tooltip class="box-item" effect="dark" content="Click to Expand" placement="top">
                    <el-select v-model="applyForm.rootDomainId" :placeholder="t('domain.apply.suffixPlaceholder')"
                      class="domain-suffix-select" @change="handleRootDomainChange">
                      <el-option v-for="item in rootDomains" :key="item.id"
                        :label="'.' + item.domain + (item.allowRegister === 0 ? ` (${t('domain.apply.suspend')})` : '')"
                        :value="item.id" :disabled="item.allowRegister === 0">
                        <span style="float: left">
                          {{ `.${item.domain}` }}
                          <el-tag v-if="item.allowRegister === 0" size="small" type="danger" effect="plain"
                            class="ml-1">{{
                              t('domain.apply.suspend') }}</el-tag>
                        </span>
                        <span style="float: right; color: #8492a6; font-size: 13px; margin-left: 10px;">{{
                          item.introduction
                          }}</span>
                      </el-option>
                    </el-select>
                  </el-tooltip>
                </div>
                <div class="full-domain-preview" v-if="fullDomain">
                  {{ t('domain.apply.fullDomain') }}: <span class="domain-text">{{ fullDomain.toUpperCase() }}</span>
                  <span class="domain-separator">|</span>
                  <span class="registration-info">
                    {{ t('domain.apply.registrationInfo', {
                      years: currentRootDomainInfo?.registerDuration || 1,
                      days: currentRootDomainInfo?.renewDays || 7
                    }) }}
                  </span>
                </div>
              </el-form-item>
            </div>

            <!-- Usage Reason Card -->
            <div class="form-section-card mb-20">
              <div class="section-header section-header-cat2">
                <div class="icon-wrapper orange-icon">
                  <el-icon>
                    <ChatDotRound />
                  </el-icon>
                </div>
                <div class="header-content">
                  <div class="title">
                    {{ t('domain.apply.reason') }}
                    <el-tag v-if="requireReason" size="small" type="danger" effect="light"
                      class="ml-2 required-tag">必填</el-tag>
                  </div>
                  <div class="desc">{{ requireReason ? t('domain.apply.reasonPlaceholder') :
                    t('domain.apply.reasonOptional')
                    }}</div>
                </div>
              </div>

              <el-form-item prop="remark" label-width="0">
                <el-input v-model="applyForm.remark" type="textarea" :rows="4"
                  :placeholder="requireReason ? t('domain.apply.reasonPlaceholder') : t('domain.apply.reasonOptional')"
                  maxlength="200" show-word-limit class="custom-textarea" />
              </el-form-item>
            </div>

            <div class="step-actions">
              <el-button @click="goPrevFromDomainStep">{{ t('domain.apply.prevStep') }}</el-button>
              <el-button type="primary" @click="handleCheckDomain" :loading="checking">{{ t('domain.apply.nextStep')
                }}</el-button>
            </div>
          </el-form>
        </div>

        <!-- Confirm Step -->
        <div v-show="currentStep === confirmStepIndex" class="step-content">
          <el-alert :title="t('domain.apply.alert2')" type="info" :closable="false" center class="mb-20"
            effect="dark" />
          <el-alert :title="t('domain.apply.confirmInfo')" type="primary" :closable="false" center show-icon
            class="mb-20" />

          <el-alert type="warning" :closable="false" center class="mb-20 domain-quota-alert">
            <p>
              {{ t('domain.apply.domainQuotaLimit', { limit: userProfile?.domainLimit ?? 0 }) }},
              {{ t('domain.apply.domainQuotaRegistered', { count: userProfile?.domainCount ?? 0 }) }},
              {{ t('domain.apply.domainQuotaOccupied') }}
            </p>
          </el-alert>

          <el-descriptions :column="1" border class="mb-20 confirm-descriptions">
            <el-descriptions-item :label="t('domain.apply.confirmRegType')">
              <el-tag :type="applyMode === 'advanced' ? 'warning' : 'primary'" effect="plain" round>
                {{ applyMode === 'free' ? t('domain.apply.modeFree') : t('domain.apply.modeAdvanced') }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.domainToRegister')">
              <span class="confirm-domain-text">{{ fullDomain.toUpperCase() }}</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.regTime')">
              {{ new Date().toLocaleString() }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.regDuration')">
              {{ currentRootDomainInfo?.registerDuration || 1 }} {{ t('common.years', '年 (Year)') }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.expireTime')">
              {{ new Date(new Date().setFullYear(new Date().getFullYear() + (currentRootDomainInfo?.registerDuration ||
                1))).toLocaleString() }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.renewInfo')">
              {{ t('domain.apply.renewRule', { days: currentRootDomainInfo?.renewDays || 7 }) }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.contact')">
              {{ userProfile?.email }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('domain.apply.usage')">
              {{ applyForm.remark || t('domain.detail.none') }}
            </el-descriptions-item>
          </el-descriptions>

          <Turnstile ref="turnstileRef" action="domain_apply" @success="onTurnstileSuccess" @error="onTurnstileError"
            @expired="onTurnstileExpired" />

          <div class="step-actions mt-20">
            <el-button @click="currentStep = domainStepIndex">{{ t('domain.apply.prevStep') }}</el-button>
            <el-button type="primary" @click="handleSubmit" :loading="submitting">{{ t('domain.apply.submit')
              }}</el-button>
          </div>
        </div>

        <!-- Result Step -->
        <div v-show="currentStep === resultStepIndex" class="step-content">
          <el-result icon="success" :title="t('domain.apply.resultTitle')"
            :sub-title="t('domain.apply.resultSubTitle')">
            <template #extra>
              <el-button type="primary" @click="router.push('/user/domain/list')">{{ t('domain.apply.backToList')
                }}</el-button>
            </template>
          </el-result>
        </div>
      </div>
      <img src="/picture/00024-27727151932.png" class="corner-bg-img" alt="DnsNeko Footer Illustration" />
    </el-card>
    </UserPageWithSidebar>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Loading, MostlyCloudy, Star, CircleCheck, Link } from '@element-plus/icons-vue'
import { getRootDomains, applyDomain, checkDomain, type DomainApplyData } from '@/api/domain'
import { getPublicConfig } from '@/api/common'
import { getUserProfile } from '@/api/user'
import { getGithubBindingStatus, startGithubBinding, type GithubBindingStatus } from '@/api/github'
import UserPageWithSidebar from '@/components/user/UserPageWithSidebar.vue'
import Turnstile from '@/components/Turnstile.vue'

const router = useRouter()
const route = useRoute()
const { t } = useI18n()
const applyFormRef = ref<FormInstance>()
const loading = ref(false)
const checking = ref(false)
const submitting = ref(false)
const rootDomains = ref<any[]>([])
const freeRootDomains = ref<any[]>([])
const advancedRootDomains = ref<any[]>([])
const currentRootDomain = ref('')
const currentRootDomainInfo = ref<any>(null)
const requireReason = ref(true)
const prefixMinLength = ref(2)
const prefixMaxLength = ref(63)
const allowSpecialChars = ref(false)
const turnstileToken = ref('')
const turnstileRef = ref()
const applyRestricted = ref(false)

const applyMode = ref<'free' | 'advanced'>('free')
const githubVerifyEnabled = ref(true)
const githubMinYears = ref(2)
const githubBinding = ref<GithubBindingStatus | null>(null)
const githubBindingLoading = ref(false)
const bindingSubmitting = ref(false)

const currentStep = ref(0)
const agreementChecked1 = ref(false)
const agreementChecked2 = ref(false)
const advancedAgreementChecked = ref(false)
const userProfile = ref<any>(null)

const applyForm = reactive<DomainApplyData>({
  rootDomainId: '',
  prefix: '',
  remark: ''
})

const hasGithubStep = computed(() => applyMode.value === 'advanced' && githubVerifyEnabled.value)

const domainStepIndex = computed(() => {
  if (applyMode.value === 'free') return 1
  return hasGithubStep.value ? 2 : 1
})

const confirmStepIndex = computed(() => domainStepIndex.value + 1)
const resultStepIndex = computed(() => confirmStepIndex.value + 1)

const stepTitles = computed(() => {
  if (applyMode.value === 'free') {
    return [
      t('domain.apply.step1'),
      t('domain.apply.step2'),
      t('domain.apply.step3'),
      t('domain.apply.step4')
    ]
  }
  const titles = [t('domain.apply.advancedStepTerms')]
  if (hasGithubStep.value) titles.push(t('domain.apply.advancedStepGithub'))
  titles.push(
    t('domain.apply.advancedStepDomain'),
    t('domain.apply.advancedStepConfirm'),
    t('domain.apply.advancedStepSubmit')
  )
  return titles
})

const requiredCreatedBeforeText = computed(() => {
  const date = new Date()
  date.setFullYear(date.getFullYear() - githubMinYears.value)
  return formatDateTime(date.toISOString())
})

const canProceedFromGithubStep = computed(() => !!githubBinding.value?.bound && !!githubBinding.value?.valid)

const toSuffixLabels = (domains: any[]) =>
  domains
    .filter((item) => item?.domain && item.allowRegister !== 0)
    .map((item) => `.${item.domain}`)

const freeSuffixLabels = computed(() => toSuffixLabels(freeRootDomains.value))
const advancedSuffixLabels = computed(() => toSuffixLabels(advancedRootDomains.value))

const advancedTermItems = computed(() => [
  t('domain.apply.advancedTermsL1'),
  t('domain.apply.advancedTermsL2'),
  t('domain.apply.advancedTermsL3'),
  t('domain.apply.advancedTermsL4'),
  t('domain.apply.advancedTermsL5')
])

const selectApplyMode = async (mode: 'free' | 'advanced') => {
  if (applyMode.value === mode) return
  applyMode.value = mode
  await handleApplyModeChange()
}

const onTurnstileSuccess = (token: string) => {
  turnstileToken.value = token
}

const onTurnstileError = () => {
  turnstileToken.value = ''
}

const onTurnstileExpired = () => {
  turnstileToken.value = ''
}

const isTurnstileRequired = () => !!turnstileRef.value?.isEnabled?.()

const fullDomain = computed(() => {
  if (!applyForm.prefix) return ''
  return `${applyForm.prefix}.${currentRootDomain.value || 'example.com'}`
})

const validatePrefix = (_: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error(t('domain.apply.inputPrefix')))
  } else if (value.length < prefixMinLength.value || value.length > prefixMaxLength.value) {
    callback(new Error(`域名前缀长度必须在 ${prefixMinLength.value}-${prefixMaxLength.value} 之间`))
  } else if (!allowSpecialChars.value) {
    // 标准验证：只允许字母、数字、连字符，且必须以字母或数字开头和结尾
    if (!/^[a-z0-9]([a-z0-9-]*[a-z0-9])?$/.test(value)) {
      callback(new Error(t('domain.apply.prefixRule')))
    } else {
      callback()
    }
  } else {
    // 允许特殊字符时，跳过字符格式验证（与后端保持一致）
    callback()
  }
}

const rules = computed<FormRules<DomainApplyData>>(() => ({
  rootDomainId: [
    { required: true, message: t('domain.apply.selectSuffix'), trigger: 'change' }
  ],
  prefix: [
    { required: true, validator: validatePrefix, trigger: 'blur' }
  ],
  remark: [
    { required: requireReason.value, message: t('domain.apply.inputReason'), trigger: 'blur' }
  ]
}))

const handleRootDomainChange = (val: number) => {
  const domain = rootDomains.value.find(item => item.id === val)
  if (domain) {
    currentRootDomain.value = domain.domain
    currentRootDomainInfo.value = domain
  }
}

const applyRootDomainList = (res: any[]) => {
  rootDomains.value = res
  applyForm.rootDomainId = ''
  currentRootDomain.value = ''
  currentRootDomainInfo.value = null
  if (res.length > 0) {
    applyForm.rootDomainId = res[0].id
    currentRootDomain.value = res[0].domain
    currentRootDomainInfo.value = res[0]
  }
}

const fetchModeSuffixPreviews = async () => {
  try {
    const [freeRes, advancedRes] = await Promise.all([
      getRootDomains(0),
      getRootDomains(1)
    ])
    freeRootDomains.value = freeRes || []
    advancedRootDomains.value = advancedRes || []
  } catch (error) {
    console.error('Failed to fetch mode suffix previews', error)
  }
}

const fetchRootDomains = async () => {
  loading.value = true
  try {
    const tier = applyMode.value === 'advanced' ? 1 : 0
    const res = await getRootDomains(tier)
    if (tier === 0) {
      freeRootDomains.value = res || []
    } else {
      advancedRootDomains.value = res || []
    }
    applyRootDomainList(res || [])
  } catch (error) {
    console.error('Failed to fetch root domains', error)
    ElMessage.error(t('domain.apply.fetchRootFail'))
  } finally {
    loading.value = false
  }
}

const fetchGithubBindingStatus = async () => {
  if (applyMode.value !== 'advanced' || !githubVerifyEnabled.value) {
    githubBinding.value = null
    return
  }
  githubBindingLoading.value = true
  try {
    githubBinding.value = await getGithubBindingStatus()
  } catch (error) {
    console.error('Failed to fetch GitHub binding status', error)
  } finally {
    githubBindingLoading.value = false
  }
}

const handleApplyModeChange = async () => {
  currentStep.value = 0
  agreementChecked1.value = false
  agreementChecked2.value = false
  advancedAgreementChecked.value = false
  applyForm.prefix = ''
  applyForm.remark = ''
  await fetchRootDomains()
  await fetchGithubBindingStatus()
}

const goNextFromAdvancedTerms = () => {
  currentStep.value = hasGithubStep.value ? 1 : domainStepIndex.value
}

const goPrevFromDomainStep = () => {
  if (applyMode.value === 'free') {
    currentStep.value = 0
    return
  }
  currentStep.value = hasGithubStep.value ? 1 : 0
}

const handleStartGithubBinding = async () => {
  bindingSubmitting.value = true
  try {
    const res = await startGithubBinding()
    if (res.authorizeUrl) {
      window.location.href = res.authorizeUrl
    }
  } catch (error) {
    console.error('Failed to start GitHub binding', error)
  } finally {
    bindingSubmitting.value = false
  }
}

const formatDateTime = (value?: string | Date) => {
  if (!value) return '-'
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return '-'
  return date.toLocaleString()
}

const handleGithubCallbackQuery = async () => {
  const mode = route.query.applyMode
  if (mode === 'advanced') {
    applyMode.value = 'advanced'
    await fetchRootDomains()
  }
  const githubResult = route.query.github
  if (!githubResult) return

  if (githubResult === 'success') {
    ElMessage.success(t('domain.apply.githubBindSuccess'))
    currentStep.value = hasGithubStep.value ? 1 : 0
    await fetchGithubBindingStatus()
  } else if (githubResult === 'error') {
    const message = typeof route.query.message === 'string' ? decodeURIComponent(route.query.message) : t('domain.apply.githubBindFail')
    ElMessage.error(message)
    applyMode.value = 'advanced'
    currentStep.value = hasGithubStep.value ? 1 : 0
    await fetchGithubBindingStatus()
  }

  router.replace({ path: route.path })
}

const fetchRestriction = async () => {
  const profile = await getUserProfile()
  userProfile.value = profile
  applyRestricted.value = profile.restrictRegisterDomain === 1
}

const handleCheckDomain = async () => {
  if (!applyFormRef.value) return

  await applyFormRef.value.validate(async (valid) => {
    if (valid) {
      checking.value = true
      try {
        await checkDomain(applyForm)
        currentStep.value = confirmStepIndex.value
      } catch (error) {
        console.error('Failed to check domain', error)
      } finally {
        checking.value = false
      }
    }
  })
}

const handleSubmit = async () => {
  if (applyRestricted.value) {
    ElMessage.warning(t('domain.apply.restrictAlert'))
    return
  }
  if (!applyFormRef.value) return

  await applyFormRef.value.validate(async (valid) => {
    if (valid) {
      if (isTurnstileRequired() && !turnstileToken.value) {
        ElMessage.warning(t('common.completeHumanVerification'))
        return
      }

      try {
        await ElMessageBox.confirm(
          `Register：${fullDomain.value.toUpperCase()}<br />${t('domain.apply.alert2')}`,
          `${t('domain.apply.step4')}`,
          {
            confirmButtonText: `${t('domain.apply.submit')}`,
            cancelButtonText: `${t('common.cancel')}`,
            type: 'warning',
            dangerouslyUseHTMLString: true,
          }
        )
      } catch {
        return
      }

      submitting.value = true
      try {
        await applyDomain(applyForm, turnstileToken.value)
        currentStep.value = resultStepIndex.value
      } catch (error) {
        console.error('Failed to submit application', error)
        turnstileRef.value?.reset()
        turnstileToken.value = ''
      } finally {
        submitting.value = false
      }
    }
  })
}

const fetchConfig = async () => {
  try {
    const config = await getPublicConfig()

    requireReason.value = config.require_application_reason !== 'false'
    allowSpecialChars.value = config.allow_special_chars === 'true'

    console.log('requireReason:', requireReason.value)
    console.log('allowSpecialChars:', allowSpecialChars.value)

    // 解析长度范围配置 (格式: "2-63")
    if (config.prefix_length_range) {
      const range = config.prefix_length_range.split('-')
      if (range.length === 2) {
        const min = parseInt(range[0])
        const max = parseInt(range[1])
        if (!isNaN(min) && !isNaN(max)) {
          prefixMinLength.value = min
          prefixMaxLength.value = max
        }
      }
    }
    if (config.advanced_domain_github_verify_enabled !== undefined) {
      githubVerifyEnabled.value = config.advanced_domain_github_verify_enabled !== 'false'
    }
    if (config.advanced_domain_github_min_account_years) {
      const years = parseInt(config.advanced_domain_github_min_account_years, 10)
      if (!Number.isNaN(years) && years > 0) {
        githubMinYears.value = years
      }
    }
  } catch (error) {
    console.error('Failed to fetch config', error)
  }
}

onMounted(async () => {
  await fetchConfig()
  await fetchRestriction()
  await fetchModeSuffixPreviews()
  await fetchRootDomains()
  await handleGithubCallbackQuery()
  await fetchGithubBindingStatus()
})
</script>

<style scoped>
.mode-select-panel {
  border: 1px solid #e5eaf2;
  border-radius: 18px;
  padding: 4px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
}

.mode-select-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.mode-select-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.mode-active-tag {
  flex-shrink: 0;
}

.mode-select-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(350px, 100%), 1fr));
  gap: 14px;
}

.mode-option-card {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  width: 100%;
  padding: 16px 18px;
  border: 2px solid #e2e8f0;
  border-radius: 16px;
  background: #ffffff;
  text-align: left;
  cursor: pointer;
  overflow: hidden;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.mode-option-bg-icon {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 88px;
  height: 88px;
  color: #3598ff;
  opacity: 0.14;
  pointer-events: none;
  z-index: 0;
}

.mode-option-bg-icon svg {
  display: block;
  width: 100%;
  height: 100%;
}

.mode-option-card--advanced .mode-option-bg-icon {
  color: #f59e0b;
  opacity: 0.12;
}

.mode-option-card.is-active .mode-option-bg-icon {
  opacity: 0.18;
}

.mode-option-card--advanced.is-active .mode-option-bg-icon {
  opacity: 0.16;
}

.mode-option-main,
.mode-option-desc {
  position: relative;
  z-index: 1;
}

.mode-option-card:hover {
  border-color: #b7d3ff;
  box-shadow: 0 8px 24px rgba(53, 152, 255, 0.1);
}

.mode-option-card:focus-visible {
  outline: 2px solid #3598ff;
  outline-offset: 2px;
}

.mode-option-card.is-active {
  border-color: #3598ff;
  background: linear-gradient(180deg, #f5f9ff 0%, #ffffff 100%);
  box-shadow: 0 10px 28px rgba(53, 152, 255, 0.14);
}

.mode-option-card--advanced.is-active {
  border-color: #f59e0b;
  background: linear-gradient(180deg, #fffaf0 0%, #ffffff 100%);
  box-shadow: 0 10px 28px rgba(245, 158, 11, 0.14);
}

.mode-option-main {
  display: flex;
  align-items: flex-start;
  gap: 14px;
}

.mode-option-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 12px;
  font-size: 22px;
  flex-shrink: 0;
}

.free-icon {
  background: #e8f1ff;
  color: #2f7cf6;
}

.advanced-icon {
  background: #fff4e5;
  color: #f59e0b;
}

.mode-option-body {
  flex: 1;
  min-width: 0;
}

.mode-option-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.mode-option-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.4;
}

.mode-advanced-badge {
  flex-shrink: 0;
}

@media (max-width: 470px) {
  .mode-advanced-badge {
    display: none;
  }

  .mode-select-panel {
    border: none;
    border-radius: 0;
    padding: 0;
    background: transparent;
    box-shadow: none !important;
  }

  .mode-select-panel :deep(.el-card__body) {
    padding: 0;
  }

  .free-agreement-card,
  .advanced-terms-card {
    border: none;
    border-radius: 0;
    padding: 0;
    background: transparent;
  }

  .agreement-checkboxes {
    border: none;
    border-radius: 0;
    padding: 16px 0;
    box-shadow: none;
  }

  .agreement-checkboxes:hover {
    border-color: transparent;
    box-shadow: none;
  }

}

.mode-selected-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #3598ff;
  color: #ffffff;
  font-size: 13px;
  flex-shrink: 0;
  margin-left: auto;
}

.mode-option-card--advanced.is-active .mode-selected-mark {
  background: #f59e0b;
}

.mode-option-suffixes {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  min-height: 24px;
}

.mode-suffix-tag {
  font-family: 'title', system-ui, sans-serif;
  font-weight: 600;
  text-transform: lowercase;
}

.mode-suffix-empty {
  font-size: 12px;
  color: #94a3b8;
}

.mode-option-desc {
  margin: 12px 0 0;
  padding-top: 12px;
  border-top: 1px solid #eef2f7;
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
}

.mode-option-card.is-active .mode-option-desc {
  border-top-color: #d7e7ff;
}

.mode-option-card--advanced.is-active .mode-option-desc {
  border-top-color: #fde68a;
}

.free-agreement-card {
  padding: 18px 20px;
  border-radius: 16px;
  border: 1px solid #e7ecf5;
  background: linear-gradient(180deg, #fcfdff, #f6f9ff);
}

.free-agreement-collapse :deep(.el-collapse-item__header) {
  font-weight: 600;
  color: #334155;
}

.mb-16 {
  margin-bottom: 16px;
}

.advanced-terms-card {
  padding: 18px 20px;
  border-radius: 16px;
  border: 1px solid #e7ecf5;
  background: linear-gradient(180deg, #fcfdff, #f6f9ff);
  text-align: left;
}

.advanced-terms-title {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.advanced-terms-alert-text {
  margin: 0 0 12px;
  font-size: 13px;
  color: #b45309;
  line-height: 1.6;
}

.advanced-terms-intro {
  margin: 0 0 14px;
  font-size: 14px;
  color: #475569;
  line-height: 1.7;
}

.advanced-terms-list {
  margin: 0 0 16px;
  padding-left: 1.25em;
  color: #334155;
}

.advanced-terms-list li {
  margin-bottom: 8px;
  font-size: 13px;
  line-height: 1.65;
}

.advanced-terms-list li:last-child {
  margin-bottom: 0;
}

.advanced-terms-note {
  margin: 0;
  padding-top: 12px;
  border-top: 1px solid #eef2f7;
  font-size: 13px;
  color: #64748b;
  line-height: 1.65;
}

.advanced-terms-note + .advanced-terms-note {
  margin-top: 10px;
}

.github-binding-card {
  border: 1px solid #dfe8f7;
  border-radius: 16px;
  padding: 4px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
}

.github-card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}

.github-brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.github-logo {
  width: 36px;
  height: 36px;
  color: #24292f;
  flex-shrink: 0;
}

.github-card-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.4;
}

.github-card-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: #64748b;
  line-height: 1.5;
}

.github-requirements {
  margin-bottom: 16px;
  padding: 14px 16px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.github-condition-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
  color: #334155;
  text-align: left;
}

.github-condition-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  text-align: left;
}

.github-condition-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  color: #475569;
  line-height: 1.6;
  font-size: 13px;
}

.condition-icon {
  color: #3598ff;
  margin-top: 2px;
  flex-shrink: 0;
}

.github-status-panel {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px;
  border-radius: 14px;
  min-height: 96px;
}

.github-status-panel--loading {
  justify-content: center;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  color: #64748b;
}

.github-status-panel--success {
  background: linear-gradient(135deg, #f0fdf4 0%, #ecfdf5 100%);
  border: 1px solid #86efac;
}

.github-status-panel--pending {
  align-items: center;
  justify-content: space-between;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
}

.github-avatar {
  border: 2px solid #86efac;
  flex-shrink: 0;
}

.github-bound-login {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.github-bound-meta {
  font-size: 13px;
  color: #64748b;
  margin: 4px 0 8px;
}

.github-unbound-main {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 1;
  min-width: 0;
}

.github-pending-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: #e8f1ff;
  color: #3598ff;
  font-size: 22px;
  flex-shrink: 0;
}

.github-unbound-text {
  flex: 1;
  min-width: 0;
  text-align: left;
}

.github-unbound-title {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.github-unbound-desc {
  margin: 0;
  color: #64748b;
  line-height: 1.6;
  font-size: 13px;
}

.github-bind-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.github-btn-logo {
  width: 18px;
  height: 18px;
  margin-right: 8px;
}

.github-bound-info{
  text-align: left;
}

.status-icon {
  font-size: 20px;
}

.apply-page-wrapper {
  animation: fadeIn 0.4s ease-in-out;
}

.modern-banner {
  background: linear-gradient(135deg, #4793fd 0%, #00acff 60%, #38d6ff 100%);
  border-radius: 16px;
  padding: 28px 32px;
  margin-bottom: 20px;
  color: #fff;
  position: relative;
  overflow: hidden;
  box-shadow: 0 10px 28px rgba(58, 123, 213, 0.22);
}

.modern-banner::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: 28px 28px;
  -webkit-mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  mask-image: radial-gradient(circle at 80% 30%, #000 20%, transparent 70%);
  pointer-events: none;
}

.banner-content {
  position: relative;
  z-index: 2;
}

.banner-title {
  font-size: 32px;
  font-weight: bold;
  margin: 0;
  display: flex;
  align-items: center;
  color: #fff;
  letter-spacing: 1px;
  font-family: 'titleB';
}

.banner-icon {
  margin-right: 12px;
  font-size: 28px;
  color: #fff;
}

.banner-decoration {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  overflow: hidden;
  pointer-events: none;
}

.circle-1,
.circle-2 {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.circle-1 {
  width: 300px;
  height: 300px;
  top: -100px;
  right: -50px;
}

.circle-2 {
  width: 150px;
  height: 150px;
  bottom: -50px;
  right: 200px;
}

.border-none {
  border: none !important;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04) !important;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.domain-apply-card {
  min-height: calc(100vh - 140px);
  position: relative;
}

.corner-bg-img {
  position: absolute;
  right: 0;
  bottom: 0;
  height: 200px;
  pointer-events: none;
  z-index: 0;
  opacity: 0.8;
}

.apply-container {
  padding: 20px 0;
  position: relative;
  z-index: 1;
}

.page-content-shell {
  max-width: 860px;
  margin: 0 auto;
}

.steps-panel {
  margin-bottom: 20px;
  border: 1px solid #e5eaf2;
  border-radius: 18px;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.05) !important;
}

.steps-panel :deep(.el-card__body) {
  padding: 18px 20px;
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

/* .apply-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px 0;
} */

.mb-20 {
  margin-bottom: 20px;
}

.w-full {
  width: 100%;
}

.form-tip {
  font-size: 12px;
  color: #f56c6c;
  margin-top: 5px;
  line-height: 1.5;
}

.full-domain-preview {
  font-size: 16px;
  margin-top: 10px;
  padding: 6px 18px;
  background: #f5f7fa;
  border-radius: 10px;
  line-height: 1.6;
  white-space: normal;
  overflow-wrap: anywhere;
  word-break: break-word;
}

.domain-text {
  color: #409EFF;
  font-weight: bold;
  white-space: inherit;
  font-family: 'title';
}

.domain-separator {
  color: #dcdfe6;
  margin: 0 4px;
}

.registration-info {
  color: #606266;
  font-size: 14px;
  white-space: inherit;
}

.registration-info .domain-text {
  font-size: 16px;
}

.modern-steps {
  display: flex;
  align-items: stretch;
}

.modern-steps :deep(.el-step) {
  min-width: 0;
}

.modern-steps :deep(.el-step__head) {
  position: relative;
}

.modern-steps :deep(.el-step__head.is-finish .el-step__icon) {
  background: linear-gradient(135deg, #5aa9ff, #3598ff);
  color: #fff;
  border-color: transparent;
  box-shadow: 0 0 0 6px rgba(53, 152, 255, 0.14);
}

.modern-steps :deep(.el-step__head.is-process .el-step__icon) {
  background: linear-gradient(135deg, #5aa9ff, #3598ff);
  color: #fff;
  border-color: transparent;
  box-shadow: 0 0 0 6px rgba(53, 152, 255, 0.16), 0 8px 18px rgba(53, 152, 255, 0.22);
}

.modern-steps :deep(.el-step__head.is-wait .el-step__icon) {
  background: #f5f7fb;
  color: #94a3b8;
  border-color: #d8e1ee;
}

.modern-steps :deep(.el-step__line) {
  left: calc(50% + 18px);
  right: calc(-50% + 18px);
  height: 2px;
  background-color: #dbe6f3;
}

.modern-steps :deep(.el-step:last-child .el-step__line) {
  display: none;
}

.modern-steps :deep(.el-step__icon-inner) {
  font-weight: 700;
}

.modern-steps :deep(.el-step__title) {
  margin-top: 14px;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  line-height: 1.4;
}

.modern-steps :deep(.el-step__title.is-process) {
  color: #3598ff;
  font-weight: 700;
}

.modern-steps :deep(.el-step__title.is-finish) {
  color: #0f172a;
}

.modern-steps :deep(.el-step__icon) {
  transition: all .25s ease;
}

.apply-steps {
  margin: 0;
}

.agreement-notice {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 20px;
  color: #f56c6c;
}

.agreement-text {
  font-size: 14px;
  line-height: 1.6;
  color: #606266;
  text-align: left;
}

.agreement-text p {
  margin-bottom: 10px;
}

.agreement-text ul {
  padding-left: 20px;
  margin-top: 10px;
}

.agreement-text li {
  margin-bottom: 8px;
}

.agreement-checkboxes {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 20px;
  padding: 16px 18px;
  background: linear-gradient(180deg, #fcfdff, #f6f9ff);
  border: 1px solid #e7ecf5;
  border-radius: 14px;
  transition: border-color .2s ease, box-shadow .2s ease;
}

.agreement-checkboxes:hover {
  border-color: #cfe1ff;
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.08);
}

.agreement-checkboxes :deep(.el-checkbox) {
  white-space: normal;
  align-items: center;
  height: auto;
  display: flex;
}

.agreement-checkboxes :deep(.el-checkbox__label) {
  line-height: 1.5;
  padding-left: 8px;
  white-space: normal;
  word-break: break-word;
  text-align: left;
}

.step-actions {
  display: flex;
  justify-content: center;
  gap: 15px;
  margin-top: 30px;
}

.step-content {
  animation: fadeIn 0.3s ease;
  margin-top: 30px;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.confirm-descriptions {
  margin-top: 20px;
}

.domain-quota-alert p {
  margin: 0;
  line-height: 1.7;
}

.domain-quota-alert p + p {
  margin-top: 4px;
}

.confirm-descriptions :deep(.el-descriptions__label) {
  width: 140px;
  vertical-align: top;
}

.confirm-descriptions :deep(.el-descriptions__cell) {
  vertical-align: top;
}

.confirm-descriptions :deep(.el-descriptions__content) {
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 1.6;
}

.confirm-domain-text {
  font-size: 18px;
  font-weight: bold;
  color: #409EFF;
  white-space: normal;
  word-break: break-word;
  overflow-wrap: anywhere;
  display: inline-block;
  line-height: 1.6;
  font-family: 'title';
}

.mt-20 {
  margin-top: 20px;
}

.domain-input-group {
  --el-input-height: 42px;
  width: 100%;
  display: flex;
  align-items: center;
  min-height: 50px;
  border: 2px solid #dfeafb;
  border-radius: 15px;
  background: #ffffff;
  padding: 0 8px 0 18px;
  box-sizing: border-box;
  overflow: hidden;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.domain-input-group:focus-within {
  border-color: #b7d3ff;
  box-shadow: 0 0 0 3px rgba(29, 108, 233, 0.08);
}

.domain-prefix-input {
  flex: 1;
  min-width: 120px;
}

.domain-prefix-input :deep(.el-input__wrapper) {
  background: transparent;
  box-shadow: none !important;
  border-radius: 0;
  padding: 0;
}

.domain-prefix-input :deep(.el-input__inner) {
  height: 50px;
  color: #1f2937;
  font-size: 18px;
}

.domain-prefix-input :deep(.el-input__inner::placeholder) {
  color: #9bb0cf;
}

.domain-prefix-input :deep(.el-input__count) {
  background: transparent;
  flex-shrink: 0;
  margin-left: 8px;
}

.domain-suffix-select {
  width: clamp(150px, 28vw, 220px);
  flex: 0 0 clamp(150px, 28vw, 220px);
  margin-left: 12px;
  background-color: #edf5ff;
  border-radius: 11px;
  overflow: hidden;
  border: 1px solid #3598ff;
}

.domain-suffix-select :deep(.el-input__wrapper),
.domain-suffix-select :deep(.el-select__wrapper) {
  height: 40px;
  min-height: 40px;
  background-color: transparent !important;
  box-shadow: none !important;
  border-radius: 11px;
  /* padding: 0 10px 0 0; */
}

.domain-suffix-select :deep(.el-input__inner),
.domain-suffix-select :deep(.el-select__selected-item),
.domain-suffix-select :deep(.el-select__placeholder) {
  color: #0b65ff;
  font-weight: 700;
  font-size: 17px;
}

.domain-suffix-select :deep(.el-input__inner) {
  text-align: left;
}

.domain-suffix-select :deep(.el-select__selected-item) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: center;
  font-family: 'title';
  text-transform: uppercase;
}

.domain-suffix-select :deep(.el-input__suffix),
.domain-suffix-select :deep(.el-select__caret) {
  display: none !important;
}

.domain-input-group--advanced {
  border-color: #fde8c8;
}

.domain-input-group--advanced:focus-within {
  border-color: #fbbf24;
  box-shadow: 0 0 0 3px rgba(245, 158, 11, 0.12);
}

.domain-input-group--advanced .domain-prefix-input :deep(.el-input__inner::placeholder) {
  color: #d4a574;
}

.domain-input-group--advanced .domain-suffix-select {
  background-color: #fff4e5;
  border-color: #f59e0b;
}

.domain-input-group--advanced .domain-suffix-select :deep(.el-input__inner),
.domain-input-group--advanced .domain-suffix-select :deep(.el-select__selected-item),
.domain-input-group--advanced .domain-suffix-select :deep(.el-select__placeholder) {
  color: #b45309;
}

@media (max-width: 768px) {
  .mode-select-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .github-card-header {
    flex-direction: column;
  }

}

@media (max-width: 900px) {
  .github-status-panel--pending {
    flex-direction: column;
    align-items: stretch;
    gap: 14px;
  }

  .github-bind-btn {
    align-self: flex-start;
  }
}

@media (max-width: 600px) {
  .card-header {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .header-right {
    display: flex;
    justify-content: flex-end;
    flex-direction: column;
    display: contents;
  }

  .apply-container {
    padding: 12px 0;
  }

  .apply-form :deep(.el-form-item) {
    display: flex;
    flex-direction: column;
    align-items: stretch;
    margin-bottom: 18px;
  }

  .apply-form :deep(.el-form-item__label) {
    width: 100% !important;
    justify-content: flex-start;
    text-align: left;
    line-height: 1.5;
    margin-bottom: 8px;
    padding: 0;
  }

  .apply-form :deep(.el-form-item__content) {
    width: 100%;
    margin-left: 0 !important;
  }

  .domain-input-group {
    min-height: 50px;
    padding: 0 6px 0 12px;
    border-radius: 12px;
  }

  .domain-prefix-input {
    min-width: 0;
  }

  .domain-prefix-input :deep(.el-input__inner) {
    height: 46px;
    font-size: 15px;
  }

  .domain-prefix-input :deep(.el-input__count) {
    margin-left: 4px;
    font-size: 12px;
    display: none;
  }

  .domain-suffix-select {
    width: clamp(118px, 42vw, 156px);
    flex-basis: clamp(118px, 42vw, 156px);
    margin-left: 6px;
    border-radius: 9px;
    flex-basis: 130px;
  }

  .domain-suffix-select :deep(.el-input__wrapper),
  .domain-suffix-select :deep(.el-select__wrapper) {
    height: 38px;
    min-height: 38px;
    border-radius: 9px;
    /* padding: 0 6px 0 0; */
  }

  .domain-suffix-select :deep(.el-input__inner),
  .domain-suffix-select :deep(.el-select__selected-item),
  .domain-suffix-select :deep(.el-select__placeholder) {
    font-size: 16px;
  }

  /* .domain-suffix-select :deep(.el-select__selected-item) {
    padding-left: 10px;
  } */

  .section-header.section-header-cat1::after,
  .section-header.section-header-cat2::after {
    display: none;
  }

  .apply-form :deep(.el-form-item:last-child .el-form-item__content) {
    justify-content: flex-end;
    flex-wrap: wrap;
  }

  .full-domain-preview {
    padding: 10px 12px;
    width: 100%;
  }

  .domain-separator {
    display: none;
  }

  .registration-info {
    display: block;
    margin-top: 6px;
  }

  .confirm-descriptions :deep(.el-descriptions__label) {
    width: 110px;
  }
}

/* Custom Apply Form Styles */
.custom-apply-form .el-form-item {
  margin-bottom: 0;
}

.form-section-card {
  background: #ffffff;
  border: 1px solid #dfe8f7;
  border-radius: 16px;
  padding: 16px 22px 26px;
  transition: all 0.3s ease;
  box-shadow: none;
}

.form-section-card:hover {
  box-shadow: none;
  border-color: #d6e4f7;
}

.section-header {
  position: relative;
  display: flex;
  align-items: center;
  margin-bottom: 18px;
}

.section-header.section-header-cat1::after,
.section-header.section-header-cat2::after {
  content: '';
  position: absolute;
  top: 50%;
  right: 18px;
  width: 92px;
  height: 92px;
  transform: translateY(-50%);
  background-repeat: no-repeat;
  background-size: contain;
  pointer-events: none;
  opacity: 0.74;
}

.section-header.section-header-cat1::after {
  background-image: url('/picture/域名注册.png');
  height: 62px;
}

.section-header.section-header-cat2::after {
  background-image: url('/picture/短信营销.png');
  height: 62px;

}

.icon-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  font-size: 17px;
  margin-right: 12px;
}

.blue-icon {
  background-color: #e8f1ff;
  color: #2f7cf6;
}

.orange-icon {
  background-color: #fff0e5;
  color: #ff6b3d;
}

.header-content {
  display: flex;
  flex-direction: column;
}

.header-content .title {
  font-size: 15px;
  font-weight: 700;
  color: #111827;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
}

.header-content .desc {
  font-size: 12px;
  font-weight: 600;
  color: #6f86a8;
  text-align: left;
}

.required-tag {
  border-radius: 6px;
  padding: 0 8px;
  background-color: #fff0ee;
  border-color: #ffd1cb;
  color: #ff4d4f;
}

.custom-textarea :deep(.el-textarea__inner) {
  min-height: 104px !important;
  border-radius: 8px;
  padding: 12px 14px;
  font-family: inherit;
  border: 2px solid #dfeafb;
  background-color: #fbfcff;
  transition: all 0.3s;
  box-shadow: none;
}

.custom-textarea :deep(.el-textarea__inner:focus) {
  background-color: #ffffff;
  border-color: #b7d3ff;
  box-shadow: 0 0 0 3px rgba(29, 108, 233, 0.08);
}

.custom-apply-form :deep(.el-form-item.is-error .custom-textarea .el-textarea__inner) {
  border-color: #ff4d4f;
  box-shadow: none;
}

.form-tip {
  font-size: 12px;
  color: #f56c6c;
  margin-top: 5px;
  line-height: 1.5;
}

@media (max-width: 380px) {
  .domain-input-group {
    padding-left: 10px;
  }

  .domain-prefix-input :deep(.el-input__inner) {
    font-size: 14px;
  }

  .domain-prefix-input :deep(.el-input__count) {
    font-size: 11px;
  }

  .domain-suffix-select {
    width: 112px;
    flex-basis: 112px;
  }

  .domain-suffix-select :deep(.el-input__inner),
  .domain-suffix-select :deep(.el-select__selected-item),
  .domain-suffix-select :deep(.el-select__placeholder) {
    font-size: 15px;
  }
}

@media (max-width: 1430px) {
  .apply-container {
    margin-bottom: 120px;
  }
}

@media (min-width: 1550px) and (max-width: 1860px) {
  .apply-container {
    margin-bottom: 120px;
  }
}

@media (max-width: 530px) {
  .apply-container {
    margin-bottom: 200px;
  }
}

.apply-steps :deep(.el-step__title) {
  margin-top: 15px;
  line-height: 20px;
}

.apply-steps :deep(.el-step__title.is-process) {
  color: #1d6ce9;
  font-weight: 600;
}

.apply-steps :deep(.el-step__icon) {
  transition: all .25s ease;
}

.apply-steps :deep(.is-process .el-step__icon) {
  color: #1d6ce9;
}

.hero-domain-card {
  position: relative;
  padding: 22px 24px;
  border-radius: 16px;
  background: linear-gradient(135deg, #eaf3ff 0%, #f4f8ff 100%);
  border: 1px solid #d6e6ff;
  overflow: hidden;
}

.hero-domain-card::before {
  content: '';
  position: absolute;
  inset: auto -40px -40px auto;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(64, 158, 255, 0.18), transparent 70%);
  pointer-events: none;
}

.hero-label {
  font-size: 12px;
  letter-spacing: 0.5px;
  text-transform: uppercase;
  color: #5a6b85;
  margin-bottom: 6px;
}

.hero-domain {
  font-size: 26px;
  font-weight: 700;
  color: #1d6ce9;
  font-family: 'title', system-ui, sans-serif;
  word-break: break-all;
  line-height: 1.3;
}

@media (max-width: 600px) {
  .hero-domain {
    font-size: 20px;
  }
}

@media (prefers-reduced-motion: reduce) {

  .apply-page-wrapper,
  .step-content {
    animation: none;
  }

  .step-actions .el-button:hover {
    transform: none;
  }
}

@media (max-width: 550px) {
  .banner-icon {
    display: none;
  }

  .banner-title {
    justify-content: center;
    line-height: 40px;
    font-size: 28px;
  }

  .apply-steps--advanced :deep(.el-step__title) {
    display: none;
  }
  
  .modern-steps {
    margin-bottom: 6px;
  }
  
}

@media (min-width: 770px) and (max-width: 900px) {
  .domain-prefix-input :deep(.el-input__suffix) {
    display: none;
  }
}

@media (max-width: 770px) {
  .mode-active-tag{
    display: none;
  }
}

@media (max-width: 470px) {
  .mode-select-header{
    display: none;
  }
}

@media (max-width: 500px) {
  .github-bound-meta{
    display: none;
  }
}

:deep(.el-input__count-inner) {
  color: #c3ccdb;
}

.free-agreement-collapse :deep(.el-collapse-item__wrap),
.free-agreement-collapse :deep(.el-collapse-item__header) {
  background: #ffffff00;
}

</style>

<template>
  <div data-phone-cc-input="1" :class="{ 'home-page-ready': pageReady }">
    <Teleport to="body">
      <section
        id="header"
        class="container-fluid home-sticky-nav home-nav-enter"
        :class="{ 'is-scrolled': navScrollProgress > 0.05 }"
        :style="navScrollStyle"
      >
        <div class="container">
          <a href="/" class="logo">
            <img :src="logoUrl" height="35" alt="DnsNeko Logo" class="img-fluid logo-img" />
            <span class="logo-text">DnsNeko</span>
          </a>
          <ul class="top-nav">
            <li>
              <el-dropdown trigger="hover" @command="handleLanguageChange">
                <a href="#" class="nav-link-item" data-toggle="popover"
                  id="languageChooser" @click.prevent>
                  Language
                </a>
                <template #dropdown>
                  <el-dropdown-menu style="margin-bottom: 0;">
                    <el-dropdown-item command="zh-CN">中文</el-dropdown-item>
                    <el-dropdown-item command="en-US">English</el-dropdown-item>
                    <el-dropdown-item command="ja-JP">日本語</el-dropdown-item>
                    <el-dropdown-item command="ko-KR">한국어</el-dropdown-item>
                    <el-dropdown-item command="ru-RU">Русский</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </li>
            <li>
              <RouterLink to="/login">{{ t('home.landing.nav.login') }}</RouterLink>
            </li>
            <li>
              <RouterLink to="/register">{{ t('home.landing.nav.register') }}</RouterLink>
            </li>
            <li class="support-button-holder support-dropdown">
              <a class="support-button" href="#" @click.prevent>{{ t('home.landing.nav.about') }}</a>
              <ul class="dropdown-menu">
                <li>
                  <RouterLink to="/agreement"><i class="fas fa-book"></i>{{ t('home.landing.nav.userAgreement') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/privacy"><i class="fas fa-signal"></i>{{ t('home.landing.nav.privacyPolicy') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/about"><i class="far fa-bullhorn"></i>{{ t('home.landing.nav.aboutUs') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/abuse-report" style="color: #ff3333;"><i class="far fa-bullhorn"></i>{{ t('home.landing.footer.abuseReport') }}
                  </RouterLink>
                </li>
              </ul>
            </li>
          </ul>
        </div>
      </section>
    </Teleport>
    <div id="header-holder" class="main-header">
      <div class="bg-animation">
        <div class="graphic-show">
          <img class="fix-size home-preload-image" src="/picture/00074-4069378009.png" alt="DnsNeko Home Illustration A" decoding="async">
          <img class="img img1 home-preload-image" src="/picture/00074-4069378009.png" alt="DnsNeko Home Illustration B" decoding="async">
        </div>
      </div>
      <div class="home-nav-spacer" aria-hidden="true"></div>

      <div id="top-content" class="container-fluid">
        <div class="container">
          <div class="row">
            <div class="col-md-6">
              <div id="main-slider">
                <div class="slide">
                  <div class="noti-holder home-hero-item" style="--hero-i: 0">
                    <a href="/register">
                      <div class="noti">
                        <span class="badge">{{ t('home.landing.badge.suffix') }}</span><span class="text">{{
                          t('home.landing.badge.suffixDesc') }}</span>
                      </div>
                    </a>
                  </div>
                  <div class="spacer"></div>
                  <h1 class="big-title home-hero-item" style="--hero-i: 1">
                    <span class="main-title">DnsNeko</span><br>
                    {{ t('home.landing.hero.title') }}
                  </h1>
                  <p class="main-title home-hero-item" style="--hero-i: 2">{{ t('home.landing.hero.subtitle') }}</p>
                  <div class="btn-holder home-hero-item" style="--hero-i: 3">
                    <RouterLink to="/login" class="ybtn ybtn-header-color">{{ t('home.landing.hero.loginNow') }}
                    </RouterLink>
                    <RouterLink to="/register" class="ybtn ybtn-white ybtn-shadow">{{ t('home.landing.hero.registerNow')
                      }}
                    </RouterLink>
                  </div>
                </div>
              </div>
            </div>
            <div class="col-md-6 home-hero-visual">
              <img class="header-graphic home-hero-image home-hero-item" style="--hero-i: 4" src="/picture/graphic1.png" alt="Home Top Placeholder" decoding="async" />
            </div>
          </div>
        </div>
      </div>
    </div>

    <div id="optional-suffixes" class="container-fluid" data-home-reveal>
      <div class="container">
        <div class="row">
          <div class="col-md-12">
            <div class="row-title">{{ t('home.landing.suffixSection.title') }}</div>
            <div class="row-subtitle">{{ t('home.landing.suffixSection.subtitle') }}</div>
          </div>
        </div>
        <div class="suffix-grid">
          <div class="suffix-item">
            <div class="suffix-card suffix-card--recommended">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>OS.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span class="highlight">O</span>pen<span class="highlight">S</span>ource，<span
                    class="highlight">O</span>perating<span class="highlight">S</span>ystem
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.oskgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
          <div class="suffix-item">
            <div class="suffix-card suffix-card--recommended">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>ZH.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span class="highlight">Chinese</span>，<span
                    class="highlight">Z</span>one<span class="highlight">H</span>ub
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.zhkgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
          <div class="suffix-item">
            <div class="suffix-card suffix-card--recommended">
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.tooltip')"
                placement="top">
                <a href="/login" class="suffix-link">
                  <div class="suffix-name"><span class="suffix-dot">.</span>TW.KG</div>
                </a>
              </el-tooltip>
              <div class="suffix-desc">
                <div class="suffix-acronym">
                  <span
                    class="highlight">T</span>ai<span class="highlight">W</span>an，<span class="highlight">T</span>eam<span class="highlight">W</span>ork
                </div>
                <div class="suffix-meaning">{{ t('home.landing.suffixSection.twkgDesc') }}</div>
              </div>
              <el-tooltip class="box-item" effect="dark" :content="t('home.landing.suffixSection.renewTip2')"
                placement="top">
                <div class="suffix-badges">
                  <span class="suffix-badge suffix-badge--tip"><i class="fas fa-check-circle"></i> {{ t('home.landing.suffixSection.renewTip') }}</span>
                </div>
              </el-tooltip>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div id="domain-search" class="container-fluid" data-home-reveal>
      <div class="domain-search-grid-bg" aria-hidden="true"></div>
      <div class="container">

          <div class="domain-search-header">
            <span class="domain-search-kicker">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="8"></circle>
                <path d="M21 21l-4.35-4.35"></path>
              </svg>
              {{ t('home.landing.domainSearch.kicker') }}
            </span>
            <div class="row-title domain-search-title">{{ t('home.landing.domainSearch.title') }}</div>
            <div class="row-subtitle domain-search-subtitle">{{ t('home.landing.domainSearch.subtitle') }}</div>
          </div>
          <div class="domain-search-box">
            <el-input
              v-model="domainSearchPrefix"
              size="large"
              maxlength="63"
              clearable
              :placeholder="t('home.landing.domainSearch.placeholder')"
              @input="domainSearchPrefix = domainSearchPrefix.toLowerCase().trim()"
              @keyup.enter="handleDomainSearch"
            >
              <template #append>{{ t('home.landing.domainSearch.suffix') }}</template>
              <template #prepend>https://</template>
            </el-input>
            <el-button type="primary" size="large" class="domain-search-button" :loading="domainSearchLoading" @click="handleDomainSearch">
              <svg v-if="!domainSearchLoading" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="11" cy="11" r="8"></circle>
                <path d="M21 21l-4.35-4.35"></path>
              </svg>
              <span>{{ t('home.landing.domainSearch.searchNow') }}</span>
            </el-button>
          </div>
          <TransitionGroup v-if="domainSearchResults.length > 0" name="domain-result" tag="div" class="domain-search-results">
            <div
              v-for="item in domainSearchResults"
              :key="item.fullDomain"
              class="domain-result-card"
              :class="{
                'domain-result-card--available': item.available && !isAdvancedDomain(item.registerTier),
                'domain-result-card--advanced': isAdvancedDomain(item.registerTier),
                'domain-result-card--advanced-available': item.available && isAdvancedDomain(item.registerTier),
              }"
            >
              <div class="domain-result-main">
                <span
                  class="domain-result-status-dot"
                  :class="{
                    'is-available': item.available && !isAdvancedDomain(item.registerTier),
                    'is-advanced': isAdvancedDomain(item.registerTier),
                    'is-advanced-available': item.available && isAdvancedDomain(item.registerTier),
                  }"
                  aria-hidden="true"
                ></span>
                <div>
                  <div class="domain-result-name-row">
                    <div
                      class="domain-result-name"
                      :class="{ 'domain-result-name--advanced': isAdvancedDomain(item.registerTier) }"
                    >{{ item.fullDomain.toUpperCase() }}</div>
                    <span
                      v-if="isAdvancedDomain(item.registerTier)"
                      class="domain-result-advanced-tag"
                    >{{ t('home.landing.domainSearch.advancedTag') }}</span>
                  </div>
                  <div class="domain-result-reason">{{ item.reason }}</div>
                </div>
              </div>
              <RouterLink
                v-if="item.available"
                to="/register"
                class="domain-result-action"
                :class="{ 'domain-result-action--advanced': isAdvancedDomain(item.registerTier) }"
              >
                <span>{{ t('home.landing.domainSearch.registerNow') }}</span>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M5 12h14"></path>
                  <path d="M13 5l7 7-7 7"></path>
                </svg>
              </RouterLink>
              <span v-else class="domain-result-status">{{ t('home.landing.domainSearch.unavailable') }}</span>
            </div>
          </TransitionGroup>

      </div>
    </div>

    <div id="more-features" class="container-fluid" data-home-reveal>
      <div class="bg-color"></div>
      <div class="container">
        <div class="row">
          <div class="col-md-12">
            <div class="row-title">{{ t('home.landing.featureSection.title') }}</div>
            <div class="row-subtitle">{{ t('home.landing.featureSection.subtitle') }}</div>
          </div>
        </div>
        <div class="row">
          <div class="col-sm-6 col-md-4">
            <div class="mfeature-box">
              <div class="mfeature-icon">
                <el-icon class="htfy htfy-trophy">
                  <GoldMedal />
                </el-icon>
              </div>
              <div class="mfeature-title">{{ t('home.landing.featureSection.items.freeTitle') }}</div>
              <div class="mfeature-details">{{ t('home.landing.featureSection.items.freeDesc') }}</div>
            </div>
          </div>
          <div class="col-sm-6 col-md-4">
            <div class="mfeature-box">
              <div class="mfeature-icon">
                <el-icon class="htfy htfy-like">
                  <ScaleToOriginal />
                </el-icon>
              </div>
              <div class="mfeature-title">{{ t('home.landing.featureSection.items.dnsTitle') }}</div>
              <div class="mfeature-details">{{ t('home.landing.featureSection.items.dnsDesc') }}</div>
            </div>
          </div>
          <div class="col-sm-12 col-md-4">
            <div class="mfeature-box">
              <div class="mfeature-icon">
                <el-icon class="htfy htfy-cogwheel">
                  <ChatDotRound />
                </el-icon>
              </div>
              <div class="mfeature-title">{{ t('home.landing.featureSection.items.supportTitle') }}</div>
              <div class="mfeature-details">{{ t('home.landing.featureSection.items.supportDesc') }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- <div id="main-body-holder" class="container-fluid">
      <section id="main-body">
        <div class="container">
          <div class="row">
            <div class="col-xs-12 main-content">
            </div>
            <div class="clearfix"></div>
          </div>
        </div>
      </section>
    </div> -->

    <div class="marquee-bar marquee-bar--top" aria-hidden="true">
      <div class="marquee-track marquee-track--right">
        <div v-for="n in 2" :key="`top-${n}`" class="marquee-group">
          <span v-for="(item, idx) in marqueeItems" :key="`top-${n}-${idx}`" class="marquee-item">
            <span class="marquee-diamond" aria-hidden="true"></span>
            <span>{{ item }}</span>
          </span>
        </div>
      </div>
    </div>

    <div id="dns-service-section" class="container-fluid" data-home-reveal>
      <div class="domain-search-grid-bg" aria-hidden="true"></div>
      <div class="container">
        <div class="dns-service-header">
          <span class="dns-service-kicker">{{ t('home.landing.dnsServiceSection.kicker') }}</span>
          <div class="row-title dns-service-title">{{ t('home.landing.dnsServiceSection.title') }}</div>
          <div class="row-subtitle dns-service-subtitle">{{ t('home.landing.dnsServiceSection.subtitle') }}</div>
        </div>

        <div class="dns-service-stats">
          <div v-for="stat in dnsServiceStats" :key="stat.key" class="dns-stat-card">
            <div class="dns-stat-value">{{ getDnsStatDisplay(stat.key) }}</div>
            <div class="dns-stat-label">{{ stat.label }}</div>
          </div>
        </div>

        <div class="dns-feature-grid">
          <div v-for="item in dnsServiceFeatures" :key="item.key" class="dns-feature-card">
            <div class="dns-feature-icon" aria-hidden="true">
              <component :is="item.icon" />
            </div>
            <div class="dns-feature-title">{{ item.title }}</div>
            <div class="dns-feature-desc">{{ item.desc }}</div>
          </div>
        </div>

        <div class="dns-record-types-wrap">
          <div class="dns-record-types-label">{{ t('home.landing.dnsServiceSection.recordTypesLabel') }}</div>
          <div class="dns-record-types">
            <span v-for="type in dnsRecordTypeBadges" :key="type" class="dns-record-type-badge">{{ type }}</span>
            <span class="dns-record-type-badge dns-record-type-badge--more">{{ t('home.landing.dnsServiceSection.recordTypesMore') }}</span>
          </div>
        </div>

        <!-- <div class="dns-service-cta">
          <RouterLink to="/login" class="ybtn dns-service-btn">
            <span>{{ t('home.landing.dnsServiceSection.cta') }}</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12h14"></path>
              <path d="M13 5l7 7-7 7"></path>
            </svg>
          </RouterLink>
        </div> -->
      </div>
    </div>

    <div class="marquee-bar marquee-bar--bottom" aria-hidden="true">
      <div class="marquee-track marquee-track--left">
        <div v-for="n in 2" :key="`bot-${n}`" class="marquee-group">
          <span v-for="(item, idx) in marqueeItems" :key="`bot-${n}-${idx}`" class="marquee-item">
            <span class="marquee-diamond" aria-hidden="true"></span>
            <span>{{ item }}</span>
          </span>
        </div>
      </div>
    </div>

    <div id="whois-section" class="container-fluid" data-home-reveal>
      <div class="container">
        <div class="whois-header">
          <span class="whois-kicker">{{ t('home.landing.whoisSection.kicker') }}</span>
          <div class="row-title whois-title">{{ t('home.landing.whoisSection.title') }}</div>
          <div class="row-subtitle whois-subtitle">{{ t('home.landing.whoisSection.subtitle') }}</div>
        </div>

        <div class="whois-layout">
          <div class="whois-layout-left">
            <div class="whois-terminal" role="region" aria-label="Whois API">
              <div class="whois-terminal-bar">
                <span class="whois-terminal-dot whois-terminal-dot--red"></span>
                <span class="whois-terminal-dot whois-terminal-dot--yellow"></span>
                <span class="whois-terminal-dot whois-terminal-dot--green"></span>
                <span class="whois-terminal-title">whois@dnsneko ~ % </span>
              </div>
              <div class="whois-terminal-body">
                <div class="whois-block">
                  <div class="whois-block-label">{{ t('home.landing.whoisSection.apiTitle') }}</div>
                  <pre class="whois-codeblock"><span class="whois-method">GET</span> <span class="whois-url">/api/public/whois/query?domain=&lt;subdomain&gt;</span></pre>
                </div>
                <div class="whois-block">
                  <div class="whois-block-label">{{ t('home.landing.whoisSection.exampleTitle') }}</div>
                  <pre class="whois-codeblock"><span class="whois-prompt">$</span> curl -s <span class="whois-string">'https://dnsneko.com/api/public/whois/query?domain=example.os.kg'</span>

{
  <span class="whois-key">"code"</span>: <span class="whois-number">200</span>,
  <span class="whois-key">"data"</span>: {
    <span class="whois-key">"domain"</span>: <span class="whois-string">"example.os.kg"</span>,
    <span class="whois-key">"contactName"</span>: <span class="whois-string">"Tom"</span>,
    <span class="whois-key">"contactCountry"</span>: <span class="whois-string">"CN"</span>,
    <span class="whois-key">"contactEmail"</span>: <span class="whois-string">"tom@example.com"</span>,
    <span class="whois-key">"contactLinks"</span>: <span class="whois-string">"https://example.com"</span>,
    <span class="whois-key">"nameServers"</span>: [<span class="whois-string">"ns1.dnsneko.com"</span>, <span class="whois-string">"ns2.dnsneko.com"</span>],
    <span class="whois-key">"registerTime"</span>: <span class="whois-string">"2025-01-01T00:00:00"</span>,
    <span class="whois-key">"expireTime"</span>: <span class="whois-string">"2026-01-01T00:00:00"</span>
  }
}</pre>
                </div>
              </div>
            </div>
          </div>

          <div class="whois-layout-right">
            <div class="whois-search-box">
              <el-input
                v-model="whoisInputDomain"
                size="large"
                maxlength="255"
                clearable
                :placeholder="t('home.landing.whoisSection.placeholder')"
                @input="whoisInputDomain = whoisInputDomain.toLowerCase().trim()"
                @keyup.enter="handleWhoisLookup"
              >
                <template #prefix>
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="width:16px;height:16px;">
                    <circle cx="11" cy="11" r="8"></circle>
                    <path d="M21 21l-4.35-4.35"></path>
                  </svg>
                </template>
              </el-input>
              <el-button type="primary" size="large" class="whois-search-button" @click="handleWhoisLookup">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <circle cx="11" cy="11" r="8"></circle>
                  <path d="M21 21l-4.35-4.35"></path>
                </svg>
                <span>{{ t('home.landing.whoisSection.button') }}</span>
              </el-button>
            </div>

            <div class="whois-info-card">
              <div class="whois-info-title">{{ t('home.landing.whoisSection.infoTitle') }}</div>
              <ul class="whois-info-list">
                <li>{{ t('home.landing.whoisSection.infoFeature1') }}</li>
                <li>{{ t('home.landing.whoisSection.infoFeature2') }}</li>
              </ul>
              <div class="whois-info-title">{{ t('home.landing.whoisSection.infoTitle2') }}</div>
              <ul class="whois-info-list">
                <li>{{ t('home.landing.whoisSection.infoFeature3') }}</li>
                <li>{{ t('home.landing.whoisSection.infoFeature4') }}</li>
              </ul>
              <div class="whois-info-title">{{ t('home.landing.whoisSection.infoTitle3') }}</div>
              <ul class="whois-info-list">
                <li>{{ t('home.landing.whoisSection.infoFeature5') }}</li>
                <li>{{ t('home.landing.whoisSection.infoFeature6') }}</li>
              </ul>
              <div class="whois-info-disclaimer">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <circle cx="12" cy="12" r="10"></circle>
                  <line x1="12" y1="16" x2="12" y2="12"></line>
                  <line x1="12" y1="8" x2="12.01" y2="8"></line>
                </svg>
                <i18n-t keypath="home.landing.whoisSection.infoDisclaimer" tag="span">
                  <template #email>
                    <a href="mailto:Abuse@DnsNeko.com">Abuse@DnsNeko.com</a>
                  </template>
                </i18n-t>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div id="message2" class="container-fluid message-area normal-bg boxed cta-section" data-home-reveal>
      <div class="container">
        <div class="cta-card">
          <div class="cta-card-bg" aria-hidden="true">
            <div class="cta-orb cta-orb--a"></div>
            <div class="cta-orb cta-orb--b"></div>
          </div>
          <div class="cta-content">
            <div class="cta-text">
              <div class="text-other-color1 cta-title">{{ t('home.landing.cta.title') }}</div>
              <div class="text-other-color2 cta-subtitle">{{ t('home.landing.cta.subtitle') }}</div>
            </div>
            <div class="cta-actions">
              <RouterLink to="/register" class="ybtn cta-btn cta-btn--primary">
                <span>{{ t('home.landing.cta.createAccount') }}</span>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M5 12h14"></path>
                  <path d="M13 5l7 7-7 7"></path>
                </svg>
              </RouterLink>
              <RouterLink to="/agreement" class="ybtn cta-btn cta-btn--ghost">
                <span>{{ t('home.landing.cta.userAgreement') }}</span>
              </RouterLink>
            </div>
          </div>
        </div>
      </div>
    </div>

    <img class="footer-img home-footer-image" src="/picture/00078-13969072283.png" alt="DnsNeko Footer Illustration" decoding="async">

    <button class="terminal-fab" type="button" title="Terminal" aria-label="Terminal" @click="openTerminal">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <polyline points="4 17 10 11 4 5"></polyline>
        <line x1="12" y1="19" x2="20" y2="19"></line>
      </svg>
    </button>

    <div id="footer" class="container-fluid">
      <div class="container">
        <div class="row">
          <div class="col-xs-12 col-sm-4 col-md-5">
            <div class="footer-menu-holder">
              <a href="/" class="logo"><img style="margin-bottom: 5px;" src="/picture/DnsNekoW.svg" width="70px" alt="DnsNeko Logo" class="img-fluid" decoding="async"></a>
              <h4>{{ t('home.landing.footer.brandTitle') }}</h4>
              <p>{{ t('home.landing.footer.brandDesc') }}</p>
            </div>
          </div>
          <div class="col-xs-6 col-sm-4 col-md-3">
            <div class="footer-menu-holder">
              <h4>{{ t('home.landing.footer.linksTitle') }}</h4>
              <ul class="footer-menu">
                <li>
                  <RouterLink to="/agreement">
                    {{ t('home.landing.footer.userAgreement') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/privacy">
                    {{ t('home.landing.footer.privacyPolicy') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink to="/about">
                    {{ t('home.landing.footer.aboutUs') }}
                  </RouterLink>
                </li>
                <li>
                  <RouterLink style="color: red;" to="/abuse-report">
                    {{ t('home.landing.footer.abuseReport') }}
                  </RouterLink>
                </li>
              </ul>
            </div>
          </div>
          <div class="col-xs-6 col-sm-3 col-md-3">
            <div class="footer-menu-holder">
              <h4>{{ t('home.landing.footer.contactTitle') }}</h4>
              <ul class="footer-menu">
                <li>
                  <a href="mailto:Support@dnsneko.com">
                    Support@DnsNeko.com
                  </a>
                </li>
                <li>
                  <a href="mailto:Abuse@dnsneko.com">
                    Abuse@DnsNeko.com
                  </a>
                </li>
                <li>
                  <span style="color: #fff;">© 2026 DnsNeko AllRightsReserved.</span>
                </li>
              </ul>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, defineComponent, h, onMounted, onUnmounted, ref, TransitionGroup, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { searchDomainAvailability, type DomainAvailabilityResult } from '@/api/domain'
import { isAdvancedDomain } from '@/utils/domain-tier'
import { loadTerminalModal } from '@/assets/terminal.js'

const name = 'DnsNeko'
const LOGO_LIGHT = '/picture/DnsNekoWW.svg'
const LOGO_DARK = '/picture/DnsNekoWB.svg'

const { t, locale } = useI18n()
const domainSearchPrefix = ref('')
const domainSearchLoading = ref(false)
const domainSearchResults = ref<DomainAvailabilityResult[]>([])
const whoisInputDomain = ref('')
const scrollY = ref(0)
const pageReady = ref(false)
const NAV_SCROLL_RANGE = 120

const navScrollProgress = computed(() => Math.min(1, scrollY.value / NAV_SCROLL_RANGE))

const logoUrl = computed(() => (navScrollProgress.value > 0.05 ? LOGO_DARK : LOGO_LIGHT))

const navScrollStyle = computed(() => ({
  '--nav-glass-opacity': String(navScrollProgress.value * 0.75),
  '--nav-blur': `${navScrollProgress.value * 16}px`,
  '--nav-shadow-opacity': String(navScrollProgress.value * 0.06),
}))

const handleScroll = () => {
  scrollY.value = window.scrollY
}

const marqueeItems = ref<string[]>([
  '免费 DNS',
  'Free DNS',
  '专业级 DNS 权威解析',
  '100+ 负载均衡',
  '22+ 记录类型',
  '10,000+ 记录上限',
  '子域名接入',
  '无限层级深度',
  '智能解析',
  'DNSSEC',
  'DNAME',
  'ALIAS',
  'PTR',
  'NAPTR',
  'OPENPGPKEY',
])

const svgIcon = (paths: string) =>
  defineComponent({
    render: () =>
      h('svg', { viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': '2', 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }, paths.split('|').map((d) => h('path', { d })))
  })

const IconGlobe = svgIcon('M12 22c5.523 0 10-4.477 10-10S17.523 2 12 2 2 6.477 2 12s4.477 10 10 10z|M2 12h20|M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z')
const IconLayers = svgIcon('M12 2L2 7l10 5 10-5-10-5z|M2 17l10 5 10-5|M2 12l10 5 10-5')
const IconShield = svgIcon('M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z|M9 12l2 2 4-4')
const IconRecords = svgIcon('M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z|M14 2v6h6|M16 13H8|M16 17H8|M10 9H8')
const IconBalance = svgIcon('M12 3v18|M3 12h18|M6 6l12 12|M18 6L6 18')
const IconScale = svgIcon('M4 7h16|M9 7v13|M15 7v13|M5 20h14|M7 11h2|M15 11h2')

const dnsServiceStats = computed(() => [
  { key: 'recordTypes', value: t('home.landing.dnsServiceSection.stats.recordTypes.value'), label: t('home.landing.dnsServiceSection.stats.recordTypes.label') },
  { key: 'recordsPerDomain', value: t('home.landing.dnsServiceSection.stats.recordsPerDomain.value'), label: t('home.landing.dnsServiceSection.stats.recordsPerDomain.label') },
  { key: 'loadBalance', value: t('home.landing.dnsServiceSection.stats.loadBalance.value'), label: t('home.landing.dnsServiceSection.stats.loadBalance.label') }
])

type ParsedStatValue = { target: number; suffix: string; useComma: boolean }

const parseStatValue = (value: string): ParsedStatValue => {
  const useComma = /,\d{3}/.test(value)
  const target = parseInt(value.replace(/[^\d]/g, ''), 10) || 0
  const suffix = value.replace(/^[\d,]+/, '')
  return { target, suffix, useComma }
}

const formatStatValue = (num: number, suffix: string, useComma: boolean): string => {
  const rounded = Math.round(num)
  const formatted = useComma ? rounded.toLocaleString('en-US') : String(rounded)
  return `${formatted}${suffix}`
}

const dnsStatCounts = ref<Record<string, number>>({})
const dnsStatsHasPlayed = ref(false)
let dnsStatsAnimFrame = 0
let dnsStatsObserver: IntersectionObserver | null = null
let revealObserver: IntersectionObserver | null = null

const getDnsStatDisplay = (key: string): string => {
  const stat = dnsServiceStats.value.find((item) => item.key === key)
  if (!stat) return '0'
  const parsed = parseStatValue(stat.value)
  const count = dnsStatCounts.value[key] ?? 0
  return formatStatValue(count, parsed.suffix, parsed.useComma)
}

const setDnsStatFinalValues = () => {
  const counts: Record<string, number> = {}
  for (const stat of dnsServiceStats.value) {
    counts[stat.key] = parseStatValue(stat.value).target
  }
  dnsStatCounts.value = counts
}

const animateDnsStats = () => {
  if (dnsStatsHasPlayed.value) return
  dnsStatsHasPlayed.value = true

  const stats = dnsServiceStats.value.map((stat) => ({
    key: stat.key,
    ...parseStatValue(stat.value),
  }))

  const duration = 1200
  const start = performance.now()

  const tick = (now: number) => {
    const progress = Math.min(1, (now - start) / duration)
    const eased = 1 - Math.pow(1 - progress, 3)
    const counts: Record<string, number> = {}

    for (const stat of stats) {
      counts[stat.key] = stat.target * eased
    }

    dnsStatCounts.value = counts

    if (progress < 1) {
      dnsStatsAnimFrame = requestAnimationFrame(tick)
    }
  }

  dnsStatsAnimFrame = requestAnimationFrame(tick)
}

const dnsServiceFeatures = computed(() => [
  { key: 'anyDomain', icon: IconGlobe, title: t('home.landing.dnsServiceSection.items.anyDomain.title'), desc: t('home.landing.dnsServiceSection.items.anyDomain.desc') },
  { key: 'hierarchy', icon: IconLayers, title: t('home.landing.dnsServiceSection.items.hierarchy.title'), desc: t('home.landing.dnsServiceSection.items.hierarchy.desc') },
  { key: 'dnssec', icon: IconShield, title: t('home.landing.dnsServiceSection.items.dnssec.title'), desc: t('home.landing.dnsServiceSection.items.dnssec.desc') },
  { key: 'recordTypes', icon: IconRecords, title: t('home.landing.dnsServiceSection.items.recordTypes.title'), desc: t('home.landing.dnsServiceSection.items.recordTypes.desc') },
  { key: 'smartResolution', icon: IconBalance, title: t('home.landing.dnsServiceSection.items.smartResolution.title'), desc: t('home.landing.dnsServiceSection.items.smartResolution.desc') },
  { key: 'highScale', icon: IconScale, title: t('home.landing.dnsServiceSection.items.highScale.title'), desc: t('home.landing.dnsServiceSection.items.highScale.desc') }
])

const dnsRecordTypeBadges = ['A', 'AAAA', 'CNAME', 'MX', 'TXT', 'NS', 'SRV', 'CAA', 'ALIAS', 'E-ALIAS', 'DNAME', 'NAPTR', 'PTR', 'DS', 'AFSDB', 'RP', 'TLSA', 'SSHFP', 'LOC', 'HINFO', 'CERT', 'OPENPGPKEY']

const handleLanguageChange = (lang: string) => {
  locale.value = lang
  localStorage.setItem('language', lang)
}

const updateTitle = () => {
  document.title = `${name} - ${t('home.landing.pageTitleSuffix')}`
}

const handleDomainSearch = async () => {
  const prefix = domainSearchPrefix.value.trim().toLowerCase()
  if (!prefix) {
    ElMessage.warning(t('home.landing.domainSearch.inputPrefix'))
    return
  }
  if (prefix.includes('.')) {
    domainSearchResults.value = []
    ElMessage.warning(t('home.landing.domainSearch.onlyFirstLevel'))
    return
  }
  domainSearchLoading.value = true
  try {
    const res = await searchDomainAvailability(prefix, locale.value)
    domainSearchResults.value = res.results || []
  } finally {
    domainSearchLoading.value = false
  }
}

const handleWhoisLookup = () => {
  const domain = whoisInputDomain.value.trim().toLowerCase()
  if (!domain) {
    ElMessage.warning(t('home.landing.whoisSection.placeholder'))
    return
  }
  if (!/^[a-z0-9.\-]+$/.test(domain) || !domain.includes('.')) {
    ElMessage.warning(t('home.landing.whoisSection.invalidDomain'))
    return
  }
  loadTerminalModal('command', `whois ${domain}`)
}

const openTerminal = () => {
  loadTerminalModal('announcement')
}

const setupRevealAnimations = () => {
  const sections = document.querySelectorAll('[data-home-reveal]')
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  if (prefersReducedMotion) {
    sections.forEach((el) => el.classList.add('is-visible'))
    return
  }

  revealObserver = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible')
          revealObserver?.unobserve(entry.target)
        }
      })
    },
    { threshold: 0.1, rootMargin: '0px 0px -6% 0px' }
  )

  sections.forEach((el) => revealObserver!.observe(el))
}

onMounted(() => {
  updateTitle()
  handleScroll()
  window.addEventListener('scroll', handleScroll, { passive: true })

  requestAnimationFrame(() => {
    pageReady.value = true
  })

  setupRevealAnimations()

  const dnsSection = document.getElementById('dns-service-section')
  if (dnsSection) {
    dnsStatsObserver = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          animateDnsStats()
          dnsStatsObserver?.disconnect()
          dnsStatsObserver = null
        }
      },
      { threshold: 0.25, rootMargin: '0px 0px -40px 0px' }
    )
    dnsStatsObserver.observe(dnsSection)
  }
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
  if (dnsStatsAnimFrame) cancelAnimationFrame(dnsStatsAnimFrame)
  dnsStatsObserver?.disconnect()
  revealObserver?.disconnect()
})

watch(locale, () => {
  updateTitle()
  if (dnsStatsHasPlayed.value) {
    setDnsStatFinalValues()
  }
})
</script>

<style scoped>
@import url('/css/all.min.css');
@import url('/css/style.css');
@import url('/css/styles-modified.css');

/* ── Home entrance animations ── */
@keyframes home-hero-enter {
  from {
    opacity: 0;
    transform: translateY(28px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes home-hero-visual-enter {
  from {
    opacity: 0;
    transform: translateX(32px) scale(0.96);
  }
  to {
    opacity: 1;
    transform: translateX(0) scale(1);
  }
}

@keyframes home-nav-enter {
  from {
    opacity: 0;
    transform: translateY(-14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.home-nav-enter {
  animation: home-nav-enter 0.55s cubic-bezier(0.22, 1, 0.36, 1) forwards;
}

.home-page-ready .home-hero-item {
  opacity: 0;
  animation: home-hero-enter 0.72s cubic-bezier(0.22, 1, 0.36, 1) forwards;
  animation-delay: calc(0.12s + var(--hero-i, 0) * 0.1s);
}

.home-hero-item {
  opacity: 0;
}

.home-page-ready .home-hero-visual .home-hero-item {
  animation-name: home-hero-visual-enter;
  animation-duration: 0.3s;
  animation-delay: calc(0.15s + var(--hero-i, 0) * 0.08s);
}

@keyframes home-reveal-up {
  from {
    opacity: 0;
    transform: translateY(22px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes home-reveal-up-scale {
  from {
    opacity: 0;
    transform: translateY(22px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes domain-result-enter {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Scroll-triggered section reveals — use animation (not transition) to avoid overriding card hover */
[data-home-reveal]:not(.is-visible) .row-title,
[data-home-reveal]:not(.is-visible) .row-subtitle,
[data-home-reveal]:not(.is-visible) .domain-search-kicker,
[data-home-reveal]:not(.is-visible) .domain-search-title,
[data-home-reveal]:not(.is-visible) .domain-search-subtitle,
[data-home-reveal]:not(.is-visible) .domain-search-box,
[data-home-reveal]:not(.is-visible) .suffix-item,
[data-home-reveal]:not(.is-visible) .mfeature-box,
[data-home-reveal]:not(.is-visible) .dns-service-kicker,
[data-home-reveal]:not(.is-visible) .dns-service-title,
[data-home-reveal]:not(.is-visible) .dns-service-subtitle,
[data-home-reveal]:not(.is-visible) .dns-stat-card,
[data-home-reveal]:not(.is-visible) .dns-feature-card,
[data-home-reveal]:not(.is-visible) .dns-record-types-wrap,
[data-home-reveal]:not(.is-visible) .whois-kicker,
[data-home-reveal]:not(.is-visible) .whois-title,
[data-home-reveal]:not(.is-visible) .whois-subtitle,
[data-home-reveal]:not(.is-visible) .whois-terminal,
[data-home-reveal]:not(.is-visible) .whois-search-box,
[data-home-reveal]:not(.is-visible) .whois-info-card,
[data-home-reveal]:not(.is-visible) .cta-card {
  opacity: 0;
  transform: translateY(22px);
}

[data-home-reveal]:not(.is-visible) .suffix-item,
[data-home-reveal]:not(.is-visible) .mfeature-box,
[data-home-reveal]:not(.is-visible) .dns-stat-card,
[data-home-reveal]:not(.is-visible) .dns-feature-card,
[data-home-reveal]:not(.is-visible) .cta-card {
  transform: translateY(22px) scale(0.98);
}

[data-home-reveal].is-visible .row-title,
[data-home-reveal].is-visible .row-subtitle,
[data-home-reveal].is-visible .domain-search-kicker,
[data-home-reveal].is-visible .domain-search-title,
[data-home-reveal].is-visible .domain-search-subtitle,
[data-home-reveal].is-visible .domain-search-box,
[data-home-reveal].is-visible .dns-service-kicker,
[data-home-reveal].is-visible .dns-service-title,
[data-home-reveal].is-visible .dns-service-subtitle,
[data-home-reveal].is-visible .dns-record-types-wrap,
[data-home-reveal].is-visible .whois-kicker,
[data-home-reveal].is-visible .whois-title,
[data-home-reveal].is-visible .whois-subtitle,
[data-home-reveal].is-visible .whois-terminal,
[data-home-reveal].is-visible .whois-search-box,
[data-home-reveal].is-visible .whois-info-card {
  animation: home-reveal-up 0.62s cubic-bezier(0.22, 1, 0.36, 1) both;
}

[data-home-reveal].is-visible .suffix-item,
[data-home-reveal].is-visible .mfeature-box,
[data-home-reveal].is-visible .dns-stat-card,
[data-home-reveal].is-visible .dns-feature-card,
[data-home-reveal].is-visible .cta-card {
  /* backwards only — release transform after animation so hover transitions work */
  animation: home-reveal-up-scale 0.62s cubic-bezier(0.22, 1, 0.36, 1) backwards;
}

/* Section title stagger */
[data-home-reveal].is-visible .row-title { animation-delay: 0s; }
[data-home-reveal].is-visible .row-subtitle { animation-delay: 0.08s; }

[data-home-reveal].is-visible .domain-search-kicker { animation-delay: 0s; }
[data-home-reveal].is-visible .domain-search-title { animation-delay: 0.07s; }
[data-home-reveal].is-visible .domain-search-subtitle { animation-delay: 0.14s; }
[data-home-reveal].is-visible .domain-search-box { animation-delay: 0.22s; }

[data-home-reveal].is-visible .dns-service-kicker { animation-delay: 0s; }
[data-home-reveal].is-visible .dns-service-title { animation-delay: 0.07s; }
[data-home-reveal].is-visible .dns-service-subtitle { animation-delay: 0.14s; }

[data-home-reveal].is-visible .whois-kicker { animation-delay: 0s; }
[data-home-reveal].is-visible .whois-title { animation-delay: 0.07s; }
[data-home-reveal].is-visible .whois-subtitle { animation-delay: 0.14s; }

/* Card stagger */
[data-home-reveal].is-visible .suffix-item:nth-child(1) { animation-delay: 0.12s; }
[data-home-reveal].is-visible .suffix-item:nth-child(2) { animation-delay: 0.22s; }
[data-home-reveal].is-visible .suffix-item:nth-child(3) { animation-delay: 0.32s; }

#more-features[data-home-reveal].is-visible .row:nth-of-type(2) > div:nth-child(1) .mfeature-box { animation-delay: 0.12s; }
#more-features[data-home-reveal].is-visible .row:nth-of-type(2) > div:nth-child(2) .mfeature-box { animation-delay: 0.22s; }
#more-features[data-home-reveal].is-visible .row:nth-of-type(2) > div:nth-child(3) .mfeature-box { animation-delay: 0.32s; }

[data-home-reveal].is-visible .dns-stat-card:nth-child(1) { animation-delay: 0.18s; }
[data-home-reveal].is-visible .dns-stat-card:nth-child(2) { animation-delay: 0.28s; }
[data-home-reveal].is-visible .dns-stat-card:nth-child(3) { animation-delay: 0.38s; }

[data-home-reveal].is-visible .dns-feature-card:nth-child(1) { animation-delay: 0.12s; }
[data-home-reveal].is-visible .dns-feature-card:nth-child(2) { animation-delay: 0.2s; }
[data-home-reveal].is-visible .dns-feature-card:nth-child(3) { animation-delay: 0.28s; }
[data-home-reveal].is-visible .dns-feature-card:nth-child(4) { animation-delay: 0.36s; }
[data-home-reveal].is-visible .dns-feature-card:nth-child(5) { animation-delay: 0.44s; }
[data-home-reveal].is-visible .dns-feature-card:nth-child(6) { animation-delay: 0.52s; }

[data-home-reveal].is-visible .dns-record-types-wrap { animation-delay: 0.58s; }

[data-home-reveal].is-visible .whois-terminal { animation-delay: 0.18s; }
[data-home-reveal].is-visible .whois-search-box { animation-delay: 0.18s; }
[data-home-reveal].is-visible .whois-info-card { animation-delay: 0.3s; }

[data-home-reveal].is-visible .cta-card { animation-delay: 0.1s; }

/* Domain search result list — animation only during mount, no lingering transition */
.domain-result-enter-active {
  animation: domain-result-enter 0.35s cubic-bezier(0.22, 1, 0.36, 1) backwards;
}

.domain-result-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.domain-result-enter-from,
.domain-result-leave-to {
  opacity: 0;
  transform: translateY(14px);
}

.domain-result-move {
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}

@media (prefers-reduced-motion: reduce) {
  .home-nav-enter,
  .home-page-ready .home-hero-item,
  .home-hero-item {
    animation: none !important;
    opacity: 1 !important;
    transform: none !important;
  }

  [data-home-reveal]:not(.is-visible) .row-title,
  [data-home-reveal]:not(.is-visible) .row-subtitle,
  [data-home-reveal]:not(.is-visible) .domain-search-kicker,
  [data-home-reveal]:not(.is-visible) .domain-search-title,
  [data-home-reveal]:not(.is-visible) .domain-search-subtitle,
  [data-home-reveal]:not(.is-visible) .domain-search-box,
  [data-home-reveal]:not(.is-visible) .suffix-item,
  [data-home-reveal]:not(.is-visible) .mfeature-box,
  [data-home-reveal]:not(.is-visible) .dns-service-kicker,
  [data-home-reveal]:not(.is-visible) .dns-service-title,
  [data-home-reveal]:not(.is-visible) .dns-service-subtitle,
  [data-home-reveal]:not(.is-visible) .dns-stat-card,
  [data-home-reveal]:not(.is-visible) .dns-feature-card,
  [data-home-reveal]:not(.is-visible) .dns-record-types-wrap,
  [data-home-reveal]:not(.is-visible) .whois-kicker,
  [data-home-reveal]:not(.is-visible) .whois-title,
  [data-home-reveal]:not(.is-visible) .whois-subtitle,
  [data-home-reveal]:not(.is-visible) .whois-terminal,
  [data-home-reveal]:not(.is-visible) .whois-search-box,
  [data-home-reveal]:not(.is-visible) .whois-info-card,
  [data-home-reveal]:not(.is-visible) .cta-card,
  [data-home-reveal].is-visible .row-title,
  [data-home-reveal].is-visible .row-subtitle,
  [data-home-reveal].is-visible .domain-search-kicker,
  [data-home-reveal].is-visible .domain-search-title,
  [data-home-reveal].is-visible .domain-search-subtitle,
  [data-home-reveal].is-visible .domain-search-box,
  [data-home-reveal].is-visible .suffix-item,
  [data-home-reveal].is-visible .mfeature-box,
  [data-home-reveal].is-visible .dns-service-kicker,
  [data-home-reveal].is-visible .dns-service-title,
  [data-home-reveal].is-visible .dns-service-subtitle,
  [data-home-reveal].is-visible .dns-stat-card,
  [data-home-reveal].is-visible .dns-feature-card,
  [data-home-reveal].is-visible .dns-record-types-wrap,
  [data-home-reveal].is-visible .whois-kicker,
  [data-home-reveal].is-visible .whois-title,
  [data-home-reveal].is-visible .whois-subtitle,
  [data-home-reveal].is-visible .whois-terminal,
  [data-home-reveal].is-visible .whois-search-box,
  [data-home-reveal].is-visible .whois-info-card,
  [data-home-reveal].is-visible .cta-card {
    animation: none !important;
    opacity: 1 !important;
    transform: none !important;
  }

  .domain-result-enter-active,
  .domain-result-leave-active,
  .domain-result-move {
    transition: none !important;
  }
}

#optional-suffixes {
  padding-top: 60px;
  padding-bottom: 30px;
  max-width: 2000px;
}

@keyframes domain-search-grid-scroll {
  100% {
    background-position: 50px 50px;
  }
}

#domain-search {
  padding: 64px 0 70px;
  background-color: #f8fafc;
  position: relative;
  overflow: hidden;
}

.domain-search-grid-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background-image: url("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAADIAAAAyCAIAAACRXR/mAAAACXBIWXMAAAsTAAALEwEAmpwYAAAAIGNIUk0AAHolAACAgwAA+f8AAIDpAAB1MAAA6mAAADqYAAAXb5JfxUYAAABnSURBVHja7M5RDYAwDEXRDgmvEocnlrQS2SwUFST9uEfBGWs9c97nbGtDcquqiKhOImLs/UpuzVzWEi1atGjRokWLFi1atGjRokWLFi1atGjRokWLFi1af7Ukz8xWp8z8AAAA//8DAJ4LoEAAlL1nAAAAAElFTkSuQmCC");
  background-repeat: repeat;
  background-size: 50px 50px;
  animation: domain-search-grid-scroll 0.92s infinite linear;
  opacity: 0.55;
}

#domain-search::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.88) 0%, rgba(248, 250, 252, 0.72) 100%);
}

#domain-search .container {
  position: relative;
  z-index: 1;
}

.domain-search-header {
  text-align: center;
  margin-bottom: 32px;
}

.domain-search-kicker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 16px;
  padding: 6px 14px 6px 12px;
  border-radius: 999px;
  color: #2563eb;
  background: #eff6ff;
  border: 1px solid rgba(37, 99, 235, .15);
  font-weight: 700;
  font-size: 12px;
  letter-spacing: 1px;
  text-transform: uppercase;
}

.domain-search-kicker svg {
  width: 14px;
  height: 14px;
}

.domain-search-title {
  color: #0f172a;
  font-weight: 800;
  font-size: 36px;
  line-height: 1.2;
  margin-bottom: 12px !important;
}

.domain-search-subtitle {
  color: #64748b;
  font-size: 17px;
  margin-top: 0;
  margin-bottom: 0 !important;
}

.domain-search-subtitle::after {
  display: none;
}

.domain-search-box {
  display: flex;
  gap: 12px;
  max-width: 720px;
  margin: 0 auto;
  padding: 8px;
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 10px 15px -3px rgba(15, 23, 42, .08), 0 4px 6px -4px rgba(15, 23, 42, .04);
  border: 1px solid #e2e8f0;
}

.domain-search-button {
  min-width: 140px;
  font-weight: 700;
  border-radius: 14px !important;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.domain-search-button svg {
  width: 16px;
  height: 16px;
}

/* Element Plus input/button overrides scoped to search area */
#domain-search :deep(.el-input__wrapper) {
  border-radius: 14px !important;
  box-shadow: none !important;
  border: 1px solid transparent;
  background: #f8fafc !important;
  transition: all 180ms cubic-bezier(0.4, 0, 0.2, 1);
}

#domain-search :deep(.el-input.is-focus .el-input__wrapper),
#domain-search :deep(.el-input__wrapper:hover) {
  background: #ffffff !important;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, .12) !important;
}

#domain-search :deep(.el-input-group__prepend),
#domain-search :deep(.el-input-group__append) {
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
  color: #64748b !important;
  font-weight: 600;
  padding: 0 12px !important;
}

#domain-search :deep(.el-input-group__prepend) {
  color: #94a3b8 !important;
}

#domain-search :deep(.el-button--primary) {
  background: linear-gradient(135deg, #3b82f6, #1d4ed8) !important;
  border: none !important;
  box-shadow: 0 6px 16px rgba(37, 99, 235, .3) !important;
}

#domain-search :deep(.el-button--primary:hover),
#domain-search :deep(.el-button--primary:focus-visible) {
  background: linear-gradient(135deg, #2563eb, #1d4ed8) !important;
  /* transform: translateY(-1px); */
  box-shadow: 0 10px 22px rgba(37, 99, 235, .42) !important;
}

.domain-search-results {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 32px;
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
}

.domain-result-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 18px 22px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 2px rgba(15, 23, 42, .04), 0 1px 3px rgba(15, 23, 42, .04);
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.domain-result-card:hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 6px -1px rgba(15, 23, 42, .06), 0 2px 4px -2px rgba(15, 23, 42, .04);
  transform: translateY(-1px);
}

.domain-result-card--available {
  background: linear-gradient(135deg, #f0fdf4 0%, #ecfdf5 100%);
  border-color: #bbf7d0;
}

.domain-result-card--available:hover {
  border-color: #86efac;
  box-shadow: 0 8px 20px -6px rgba(16, 185, 129, .25);
}

.domain-result-card--advanced {
  background: linear-gradient(135deg, #fff5f8 0%, #fff0f5 100%);
  border-color: #fbcfe8;
}

.domain-result-card--advanced:hover {
  border-color: #f9a8d4;
  box-shadow: 0 8px 20px -6px rgba(248, 107, 154, .22);
}

.domain-result-card--advanced-available {
  background: linear-gradient(135deg, #fff1f5 0%, #ffe4ef 55%, #ffd6e7 100%);
  border-color: #f9a8d4;
}

.domain-result-card--advanced-available:hover {
  border-color: #f86b9a;
  box-shadow: 0 8px 22px -6px rgba(248, 107, 154, .32);
}

.domain-result-main {
  display: flex;
  align-items: center;
  gap: 18px;
  min-width: 0;
}

.domain-result-status-dot {
  flex: 0 0 auto;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #cbd5e1;
  box-shadow: 0 0 0 4px rgba(203, 213, 225, .35);
}

.domain-result-status-dot.is-available {
  background: #10b981;
  box-shadow: 0 0 0 4px rgba(16, 185, 129, .25);
  animation: pulse-dot 2s ease-in-out infinite;
}

.domain-result-status-dot.is-advanced {
  background: #f9a8d4;
  box-shadow: 0 0 0 4px rgba(248, 107, 154, .18);
}

.domain-result-status-dot.is-advanced-available {
  background: #f86b9a;
  box-shadow: 0 0 0 4px rgba(248, 107, 154, .28);
  animation: pulse-dot-advanced 2s ease-in-out infinite;
}

@keyframes pulse-dot {
  0%, 100% { box-shadow: 0 0 0 4px rgba(16, 185, 129, .25); }
  50% { box-shadow: 0 0 0 6px rgba(16, 185, 129, .15); }
}

@keyframes pulse-dot-advanced {
  0%, 100% { box-shadow: 0 0 0 4px rgba(248, 107, 154, .28); }
  50% { box-shadow: 0 0 0 6px rgba(248, 107, 154, .14); }
}

.domain-result-name-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.domain-result-name {
  color: #0f172a;
  font-weight: 800;
  font-size: 16px;
  word-break: break-word;
  font-family: title, sans-serif;
  letter-spacing: 0.3px;
  text-align: left;
}

.domain-result-name--advanced {
  color: #f86b9a;
}

.domain-result-advanced-tag {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.4px;
  line-height: 1.4;
  color: #fff;
  background: linear-gradient(135deg, #f86b9a, #f85a85);
  box-shadow: 0 2px 8px rgba(248, 107, 154, .35);
}

.domain-result-reason {
  margin-top: 4px;
  color: #64748b;
  font-size: 13px;
  text-align: left;
}

.domain-result-action,
.domain-result-status {
  flex: 0 0 auto;
  padding: 9px 18px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all 0.18s cubic-bezier(0.4, 0, 0.2, 1);
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.domain-result-action {
  color: #ffffff;
  background: linear-gradient(135deg, #10b981, #059669);
  box-shadow: 0 4px 12px rgba(16, 185, 129, .35);
}

.domain-result-action svg {
  width: 14px;
  height: 14px;
  transition: transform 0.18s cubic-bezier(0.4, 0, 0.2, 1);
}

.domain-result-action:hover,
.domain-result-action:focus-visible {
  background: linear-gradient(135deg, #059669, #047857);
  color: #ffffff;
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(16, 185, 129, .45);
}

.domain-result-action:hover svg,
.domain-result-action:focus-visible svg {
  transform: translateX(3px);
}

.domain-result-action--advanced {
  background: linear-gradient(135deg, #f86b9a, #f85a85);
  box-shadow: 0 4px 12px rgba(248, 107, 154, .38);
}

.domain-result-action--advanced:hover,
.domain-result-action--advanced:focus-visible {
  background: linear-gradient(135deg, #f85a85, #ef4d7a);
  color: #ffffff;
  box-shadow: 0 6px 16px rgba(248, 107, 154, .48);
}

.domain-result-status {
  color: #64748b;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
}

.suffix-card {
  position: relative;
  height: 100%;
  width: 100%;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  background: #f0f9ff;
  border: 2px solid #3598ff;
  border-radius: 24px;
  padding: 40px 32px 30px;
  text-align: center;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.03);
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1),
    box-shadow 0.3s cubic-bezier(0.4, 0, 0.2, 1),
    border-color 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
  /* min-height: 300px; */
}

.suffix-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.05);
  border-color: #3b82f6;
}

.suffix-card--recommended {
  border: 2px solid #dbeafe;
  box-shadow: 0 10px 15px -3px rgba(59, 130, 246, 0.1), 0 4px 6px -4px rgba(59, 130, 246, 0.05);
}

.suffix-card--recommended::before {
  content: "HOT";
  position: absolute;
  top: 0;
  right: 24px;
  background: #3b82f6;
  color: white;
  font-size: 12px;
  font-weight: 800;
  padding: 6px 14px;
  border-radius: 0 0 8px 8px;
  letter-spacing: 1px;
}

.suffix-link {
  text-decoration: none;
  display: block;
}

.suffix-name {
  font-size: 42px;
  font-weight: 800;
  letter-spacing: 0px;
  line-height: 1.1;
  margin-bottom: 24px;
  font-family: "title", sans-serif;
  color: #0f172a;
  display: flex;
  align-items: baseline;
  justify-content: center;
}

.suffix-dot {
  color: #3b82f6;
  margin-right: 2px;
}

.suffix-desc {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}

.suffix-acronym {
  font-size: 15px;
  font-weight: 600;
  color: #475569;
  line-height: 1.5;
}

.suffix-meaning {
  font-size: 14px;
  color: #64748b;
  line-height: 1.6;
}

.highlight {
  color: #3b82f6;
  font-weight: 800;
}

.suffix-badges {
  margin-top: auto;
}

.suffix-badge {
  display: inline-flex;
  align-items: center;
  padding: 8px 16px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.3px;
}

.suffix-badge i {
  margin-right: 6px;
  font-size: 14px;
}

.suffix-badge--tip {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  color: #16a34a;
}

.suffix-actions {
  margin-top: 10px;
}

.cta-section {
  background: transparent !important;
  padding: 32px 0 96px !important;
}

.cta-section .container {
  padding: 0 !important;
  background: transparent !important;
}

.cta-card {
  position: relative;
  padding: 56px 60px;
  border-radius: 28px;
  background:
    radial-gradient(at 80% 20%, rgba(56, 189, 248, .25) 0px, transparent 50%),
    radial-gradient(at 20% 80%, rgba(167, 139, 250, .25) 0px, transparent 55%),
    linear-gradient(135deg, #1e3a8a 0%, #1d4ed8 50%, #2563eb 100%);
  overflow: hidden;
  box-shadow: 0 30px 60px -15px rgba(29, 78, 216, .45);
}

.cta-card-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(to right, rgba(255, 255, 255, .04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(255, 255, 255, .04) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: radial-gradient(ellipse 80% 60% at 50% 50%, #000 30%, transparent 80%);
  -webkit-mask-image: radial-gradient(ellipse 80% 60% at 50% 50%, #000 30%, transparent 80%);
}

.cta-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(50px);
  opacity: .7;
}

.cta-orb--a {
  width: 280px;
  height: 280px;
  top: -120px;
  right: -80px;
  background: radial-gradient(circle, rgba(125, 211, 252, .5), transparent 70%);
}

.cta-orb--b {
  width: 240px;
  height: 240px;
  bottom: -100px;
  left: -60px;
  background: radial-gradient(circle, rgba(167, 139, 250, .5), transparent 70%);
}

.cta-content {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 32px;
  justify-content: center;
}

/* .cta-text {
  flex: 1 1 320px;
} */

.cta-title {
  font-size: 30px;
  line-height: 1.25;
  font-weight: 800;
  color: #ffffff;
  margin-bottom: 8px;
  letter-spacing: -0.3px;
}

.cta-subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, .82);
  line-height: 1.6;
  font-weight: 400;
}

.cta-actions {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.cta-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 14px 26px;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 700;
  text-decoration: none;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1.5px solid transparent;
  cursor: pointer;
  line-height: 1.1;
  transform: scale(1);
}

.cta-btn svg {
  width: 16px;
  height: 16px;
  transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.cta-btn:hover svg,
.cta-btn:focus-visible svg {
  transform: translateX(3px);
}

.cta-btn--primary {
  background: #ffffff;
  color: #1d4ed8;
  box-shadow: 0 10px 24px rgba(0, 0, 0, .25);
}

.cta-btn--primary:hover,
.cta-btn--primary:focus-visible {
  background: #eff6ff;
  color: #1d4ed8;
  transform: translateY(-2px) scale(1);
  box-shadow: 0 18px 32px rgba(0, 0, 0, .35);
}

.cta-btn--ghost {
  background: rgba(255, 255, 255, .12);
  color: #ffffff;
  border-color: rgba(255, 255, 255, .35);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}

.cta-btn--ghost:hover,
.cta-btn--ghost:focus-visible {
  background: rgba(255, 255, 255, .2);
  border-color: rgba(255, 255, 255, .55);
  color: #ffffff;
  transform: translateY(-2px) scale(1);
}

.cta-btn:focus-visible {
  outline: none;
  box-shadow: 0 0 0 3px rgba(255, 255, 255, .55);
}

@media (max-width: 767px) {
  /* .suffix-card {
    margin: 30px auto;
  } */

  .suffix-name {
    font-size: 40px;
    margin-bottom: 30px;
  }

  .domain-search-title {
    font-size: 26px;
  }

  .domain-search-box {
    flex-direction: column;
    padding: 12px;
    gap: 12px;
  }

  .domain-search-button {
    width: 100%;
    justify-content: center;
  }

  .domain-search-results {
    grid-template-columns: 1fr;
  }

  /* .domain-result-card {
    align-items: flex-start;
    flex-direction: column;
  } */

  .cta-card {
    padding: 36px 24px;
    border-radius: 22px;
    text-align: center;
  }

  .cta-content {
    /* flex-direction: column; */
    text-align: center;
  }

  .cta-title {
    font-size: 24px;
  }

  .cta-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }

  .cta-btn {
    justify-content: center;
  }

}

/* @media (min-width: 1300px) {
  #optional-suffixes .container {
    width: 70%;
  }
} */

/* @media (max-width: 1300px) and (min-width: 1200px) {
  #optional-suffixes .container {
    width: 80%;
  }

} */

.footer-img {
  position: relative;
  left: 40%;
  top: 75px;
  width: 200px;
}

@media (max-width: 990px) {
  .footer-img {
    left: 35%;
  }
}

@media (max-width: 790px) {
  .footer-img {
    left: 30%;
  }
}

@media (max-width: 550px) {
  .footer-img {
    left: 18%;
  }
  :deep(.el-input-group__prepend) {
    display: none;
  }

  .cta-card {
    border-radius: 20px;
  }

  .domain-result-card {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }

  .domain-result-action,
  .domain-result-status {
    width: 100%;
    justify-content: center;
  }
}

@media (min-width: 1660px) {
    #optional-suffixes .container .row .col-sm-6 {
        width: 40%;
    }
}

section#header.home-sticky-nav {
  position: fixed !important;
  top: 0;
  left: 0;
  right: 0;
  width: 100%;
  z-index: 1000;
  margin: 0;
  padding: 0;
  border-radius: 0 !important;
  background: rgba(255, 255, 255, var(--nav-glass-opacity, 0)) !important;
  -webkit-backdrop-filter: blur(var(--nav-blur, 0px));
  backdrop-filter: blur(var(--nav-blur, 0px));
  box-shadow: 0 1px 0 rgba(15, 23, 42, var(--nav-shadow-opacity, 0));
  transition: box-shadow 0.2s ease;
}

section#header.home-sticky-nav .container {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  width: 100%;
  min-height: 56px;
  max-width: 1200px;
}

section#header.home-sticky-nav .logo {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  float: none;
  text-decoration: none;
}

section#header.home-sticky-nav .logo-img {
  display: block;
  float: none;
  margin: 0;
  height: 30px;
  transition: opacity 0.25s ease;
  margin-bottom: 3px;
}

.home-nav-spacer {
  height: 56px;
}

.home-sticky-nav .logo-text {
  line-height: 1;
  font-size: 20px;
  font-family: title;
  margin-left: 5px;
  color: #fff;
  transition: color 0.25s ease;
}

.home-sticky-nav.is-scrolled .logo-text {
  color: #0f172a;
}

.home-sticky-nav .nav-link-item {
  color: #fff;
  margin-right: 10px;
  outline: none;
  transition: color 0.25s ease;
}

.home-sticky-nav.is-scrolled .nav-link-item {
  color: #475569;
}

.home-sticky-nav.is-scrolled .nav-link-item:hover,
.home-sticky-nav.is-scrolled .nav-link-item:focus {
  color: #0f172a;
}

section#header.home-sticky-nav :deep(ul.top-nav) {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  margin-left: auto;
  float: none;
  margin-top: 0;
  margin-bottom: 0;
  margin-right: 0;
  padding: 0;
}

section#header.home-sticky-nav :deep(ul.top-nav > li) {
  display: flex;
  align-items: center;
}

section#header.home-sticky-nav :deep(ul.top-nav > li > a) {
  display: inline-flex;
  align-items: center;
  color: #fff;
  line-height: 20px;
  padding: 6px 10px;
  transition: color 0.25s ease;
}

section#header.home-sticky-nav :deep(ul.top-nav .el-dropdown) {
  display: flex;
  align-items: center;
  top: auto;
  line-height: 20px;
}

section#header.home-sticky-nav .nav-link-item {
  display: inline-flex;
  align-items: center;
  line-height: 20px;
  padding: 6px 10px;
}

section#header.home-sticky-nav :deep(.support-button-holder) {
  position: relative;
}

section#header.home-sticky-nav :deep(.support-button-holder .dropdown-menu) {
  position: absolute !important;
  top: 100% !important;
  right: 0 !important;
  left: auto !important;
  margin-top: 8px !important;
  transform-origin: top right;
}

section#header.home-sticky-nav :deep(.support-button-holder:hover .dropdown-menu),
section#header.home-sticky-nav :deep(.support-button-holder:focus .dropdown-menu),
section#header.home-sticky-nav :deep(.support-button-holder:focus-within .dropdown-menu) {
  transform: scale(1) !important;
  opacity: 1 !important;
}

section#header.home-sticky-nav :deep(.support-button-holder .support-button) {
  display: inline-flex;
  align-items: center;
  margin-top: 0;
  color: #fff !important;
}

section#header.home-sticky-nav.is-scrolled :deep(ul.top-nav > li:not(.support-button-holder) > a) {
  color: #475569;
}

section#header.home-sticky-nav.is-scrolled :deep(ul.top-nav > li:not(.support-button-holder) > a:hover),
section#header.home-sticky-nav.is-scrolled :deep(ul.top-nav > li:not(.support-button-holder) > a:focus) {
  color: #0f172a;
  background: transparent;
}

section#header.home-sticky-nav.is-scrolled :deep(.support-button-holder .support-button),
section#header.home-sticky-nav.is-scrolled :deep(.support-button-holder .support-button:hover),
section#header.home-sticky-nav.is-scrolled :deep(.support-button-holder .support-button:focus) {
  color: #fff !important;
}

@media (max-width: 767px) {
  section#header.home-sticky-nav .container {
    min-height: 52px;
  }

  section#header.home-sticky-nav :deep(ul.top-nav > li > a),
  section#header.home-sticky-nav .nav-link-item {
    padding: 8px 6px;
    line-height: 20px;
  }

  .home-nav-spacer {
    height: 52px;
  }
}

#optional-suffixes .container .row {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  align-items: stretch;
  row-gap: 30px;
}

.suffix-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 350px));
  gap: 30px;
  align-items: stretch;
  justify-content: center;
  margin: 0 auto;
}

.suffix-item {
  min-width: 0;
}

@media (max-width: 991px) and (min-width: 768px) {
  .suffix-grid {
    grid-template-columns: repeat(2, minmax(0, 350px));
  }

  .suffix-item:nth-child(3) {
    grid-column: 1 / -1;
    justify-self: center;
    width: min(100%, 350px);
  }
}

@media (max-width: 449px) {
  .suffix-grid {
    grid-template-columns: 1fr;
  }
}

@media (min-width: 566px) and (max-width: 767px) {
  .container {
    max-width: min(100% - 32px, 720px);
    padding-left: 16px;
    padding-right: 16px;
  }
}

@media (min-width: 450px) and (max-width: 565px) {
  .container {
    padding-left: 16px;
    padding-right: 16px;
  }
}

@media (min-width: 1550px) {
  .suffix-grid {
    grid-template-columns: repeat(3, minmax(0, 350px));
  }
}

@media (max-width: 655px) {
  #message2 {
    width: 90%;
  }
}

/* 水平滚动文字带 */
.marquee-bar {
  position: relative;
  overflow: hidden;
  /* background: linear-gradient(90deg, #60a5fa, #38bdf8); */
  background: linear-gradient(90deg, #0072ff, #00a6ef);
  border-top: 3px solid #fff;
  border-bottom: 3px solid #fff;
  box-shadow: 0 2px 15px rgba(80, 201, 255, .55);
  z-index: 15;
}

.marquee-bar::before,
.marquee-bar::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  width: 90px;
  z-index: 2;
  pointer-events: none;
}

.marquee-bar::before {
  left: 0;
  background: linear-gradient(90deg, rgba(96, 165, 250, 1), rgba(96, 165, 250, 0));
}

.marquee-bar::after {
  right: 0;
  /* background: linear-gradient(270deg, rgba(125, 211, 252, 1), rgba(125, 211, 252, 0)); */
  background: linear-gradient(270deg, rgb(30 182 255), rgba(125, 211, 252, 0));
}

/* .marquee-bar--top {
  margin-top: 8px;
}

.marquee-bar--bottom {
  margin-bottom: 8px;
} */

.marquee-track {
  display: flex;
  width: max-content;
  padding: 14px 0;
}

.marquee-track--right {
  animation: marquee-right 40s linear infinite;
}

.marquee-track--left {
  animation: marquee-left 40s linear infinite;
}

.marquee-group {
  display: flex;
  flex-shrink: 0;
}

.marquee-item {
  display: inline-flex;
  align-items: center;
  gap: 18px;
  padding: 0 26px;
  color: #ffffff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.4px;
  white-space: nowrap;
  text-shadow:
    0 0 8px rgba(255, 255, 255, .55),
    0 1px 2px rgba(13, 71, 161, .35);
}

.marquee-diamond {
  width: 10px;
  height: 10px;
  flex-shrink: 0;
  background: linear-gradient(135deg, #ffffff 0%, #e0f2fe 100%);
  transform: rotate(45deg);
  border-radius: 2px;
  box-shadow:
    0 0 0 1px rgba(255, 255, 255, .9),
    0 0 10px rgba(255, 255, 255, .9),
    0 0 18px rgba(186, 230, 253, .85),
    0 0 30px rgba(125, 211, 252, .65),
    inset 0 0 4px rgba(255, 255, 255, .8);
}

@keyframes marquee-right {
  0% { transform: translateX(-50%); }
  100% { transform: translateX(0); }
}

@keyframes marquee-left {
  0% { transform: translateX(0); }
  100% { transform: translateX(-50%); }
}

.marquee-bar:hover .marquee-track {
  animation-play-state: paused;
}

@media (max-width: 767px) {
  .marquee-item {
    font-size: 13px;
    padding: 0 18px;
    gap: 14px;
  }

  .marquee-diamond {
    width: 8px;
    height: 8px;
  }

  .marquee-track {
    padding: 11px 0;
    animation-duration: 28s;
  }
}

/* Whois 查询 - 终端风格 */
#whois-section {
  padding: 60px 0 70px;
  background: #ffffff;
  position: relative;
  text-align: left;
}

#whois-section::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(15, 23, 42, .03) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(15, 23, 42, .03) 1px, transparent 1px);
  background-size: 32px 32px;
  mask-image: radial-gradient(ellipse 70% 60% at 50% 50%, #000 30%, transparent 80%);
  -webkit-mask-image: radial-gradient(ellipse 70% 60% at 50% 50%, #000 30%, transparent 80%);
  pointer-events: none;
}

#whois-section .container {
  position: relative;
}

.whois-header {
  text-align: center;
  margin-bottom: 28px;
}

.whois-kicker {
  display: inline-flex;
  align-items: center;
  margin-bottom: 16px;
  padding: 6px 14px;
  border-radius: 999px;
  color: #16a34a;
  background: #f0fdf4;
  border: 1px solid rgba(22, 163, 74, .18);
  font-weight: 700;
  font-size: 12px;
  letter-spacing: 1.5px;
  font-family: 'Menlo', 'Consolas', 'Courier New', monospace;
}

.whois-title {
  color: #0f172a;
  font-weight: 800;
  font-size: 36px;
  line-height: 1.2;
  margin-bottom: 12px !important;
}

.whois-subtitle {
  color: #64748b;
  font-size: 17px;
  margin-top: 0;
  margin-bottom: 0 !important;
}

.whois-subtitle::after {
  display: none;
}

.whois-layout {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 28px;
  align-items: stretch;
  max-width: 1180px;
  margin: 0 auto;
}

.whois-layout-left,
.whois-layout-right {
  min-width: 0;
}

.whois-layout-right {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.whois-terminal {
  max-width: 100%;
  margin: 0;
  background: #0b1020;
  color: #e2e8f0;
  border-radius: 18px;
  overflow: hidden;
  height: 100%;
  display: flex;
  flex-direction: column;
  box-shadow:
    0 24px 48px -16px rgba(15, 23, 42, .4),
    0 8px 24px -12px rgba(15, 23, 42, .35),
    inset 0 0 0 1px rgba(255, 255, 255, .04);
  font-family: 'Menlo', 'Consolas', 'Courier New', monospace;
}

.whois-terminal-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  background: linear-gradient(180deg, #1e293b 0%, #0f172a 100%);
  border-bottom: 1px solid rgba(255, 255, 255, .06);
}

.whois-terminal-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  display: inline-block;
}

.whois-terminal-dot--red { background: #ef4444; }
.whois-terminal-dot--yellow { background: #f59e0b; }
.whois-terminal-dot--green { background: #10b981; }

.whois-terminal-title {
  flex: 1;
  text-align: center;
  color: #94a3b8;
  font-size: 12px;
  letter-spacing: 0.5px;
}

.whois-terminal-body {
  padding: 22px 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.whois-block-label {
  color: #38bdf8;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  margin-bottom: 8px;
}

.whois-codeblock {
  margin: 0;
  padding: 14px 16px;
  background: rgba(15, 23, 42, .5);
  border: 1px solid rgba(148, 163, 184, .12);
  border-radius: 10px;
  color: #e2e8f0;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  overflow-x: auto;
}

.whois-method {
  color: #34d399;
  font-weight: 700;
}

.whois-url {
  color: #fde68a;
}

.whois-prompt {
  color: #10b981;
  font-weight: 700;
  margin-right: 4px;
}

.whois-key {
  color: #93c5fd;
}

.whois-string {
  color: #fbbf24;
}

.whois-number {
  color: #f472b6;
}

.whois-search-box {
  display: flex;
  gap: 12px;
  width: 100%;
  margin: 0;
  padding: 8px;
  background: #ffffff;
  border-radius: 18px;
  box-shadow: 0 10px 15px -3px rgba(15, 23, 42, .08), 0 4px 6px -4px rgba(15, 23, 42, .04);
  border: 1px solid #e2e8f0;
}

.whois-search-button {
  min-width: 120px;
  font-weight: 700;
  border-radius: 12px !important;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.whois-search-button svg {
  width: 16px;
  height: 16px;
}

#whois-section :deep(.el-input__wrapper) {
  border-radius: 12px !important;
  box-shadow: none !important;
  border: 1px solid transparent;
  background: #f8fafc !important;
  transition: all 180ms cubic-bezier(0.4, 0, 0.2, 1);
}

#whois-section :deep(.el-input.is-focus .el-input__wrapper),
#whois-section :deep(.el-input__wrapper:hover) {
  background: #ffffff !important;
  border-color: #16a34a;
  box-shadow: 0 0 0 3px rgba(22, 163, 74, .12) !important;
}

#whois-section :deep(.el-button--primary) {
  background: linear-gradient(135deg, #10b981, #059669) !important;
  border: none !important;
  box-shadow: 0 6px 16px rgba(16, 185, 129, .28) !important;
}

#whois-section :deep(.el-button--primary:hover),
#whois-section :deep(.el-button--primary:focus-visible) {
  background: linear-gradient(135deg, #059669, #047857) !important;
  /* transform: translateY(-1px); */
  box-shadow: 0 10px 22px rgba(16, 185, 129, .42) !important;
}

#whois-section :deep(.el-input.is-disabled .el-input__wrapper) {
  background: #f1f5f9 !important;
}

.whois-info-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  padding: 22px 24px;
  box-shadow: 0 10px 15px -3px rgba(15, 23, 42, .06), 0 4px 6px -4px rgba(15, 23, 42, .03);
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.whois-info-title {
  color: #0f172a;
  font-weight: 800;
  font-size: 16px;
  letter-spacing: 0.2px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.whois-info-title::before {
  content: '';
  width: 4px;
  height: 16px;
  background: linear-gradient(180deg, #10b981, #047857);
  border-radius: 4px;
}

.whois-info-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
  color: #475569;
  font-size: 14px;
  line-height: 1.6;
}

.whois-info-list li {
  position: relative;
  padding-left: 22px;
}

.whois-info-list li::before {
  content: '';
  position: absolute;
  left: 4px;
  top: 8px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, .18);
}

.whois-info-disclaimer {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  margin-top: auto;
  border-radius: 12px;
  background: #eff6ff;
  color: #1e40af;
  border: 1px solid #bfdbfe;
  font-size: 13px;
  line-height: 1.55;
}

.whois-info-disclaimer svg {
  flex: 0 0 auto;
  width: 16px;
  height: 16px;
  margin-top: 2px;
  color: #2563eb;
}

.whois-info-disclaimer a {
  color: #2563eb;
  font-weight: 700;
  text-decoration: underline;
  word-break: break-all;
}

.whois-info-disclaimer a:hover {
  color: #1d4ed8;
}

@media (max-width: 991px) {
  .whois-layout {
    grid-template-columns: 1fr;
    gap: 20px;
  }
}

@media (max-width: 767px) {
  .whois-title {
    font-size: 26px;
  }
  .whois-search-box {
    flex-direction: column;
    padding: 12px;
  }
  .whois-search-button {
    width: 100%;
    justify-content: center;
  }
  .whois-codeblock {
    font-size: 12px;
  }
  .whois-info-card {
    padding: 18px 18px;
  }
}

.terminal-fab {
  position: fixed;
  right: 20px;
  bottom: 20px;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  border: none;
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
  color: #00ff9d;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.35), 0 2px 8px rgba(0, 0, 0, 0.18);
  z-index: 999;
  transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.terminal-fab:hover {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.42), 0 4px 12px rgba(0, 0, 0, 0.25);
  background: linear-gradient(135deg, #0f172a 0%, #020617 100%);
}

.terminal-fab:active {
  transform: translateY(0) scale(0.98);
}

.terminal-fab svg {
  width: 20px;
  height: 20px;
}

@media (max-width: 768px) {
  .terminal-fab {
    width: 35px;
    height: 35px;
    right: 14px;
    bottom: 14px;
  }
  .terminal-fab svg {
    width: 18px;
    height: 18px;
  }
}

/* DNS 解析服务展示 */
#dns-service-section {
  padding: 72px 0 20px;
  background-color: #f8fafc;
  position: relative;
  text-align: left;
  overflow: hidden;
}

#dns-service-section::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.88) 0%, rgba(248, 250, 252, 0.72) 100%);
}

#dns-service-section .container {
  position: relative;
  z-index: 1;
}

.dns-service-header {
  text-align: center;
  margin-bottom: 40px;
}

.dns-service-kicker {
  display: inline-flex;
  align-items: center;
  margin-bottom: 16px;
  padding: 6px 14px;
  border-radius: 999px;
  color: #2563eb;
  background: #eff6ff;
  border: 1px solid rgba(37, 99, 235, .18);
  font-weight: 700;
  font-size: 12px;
  letter-spacing: 1.5px;
}

.dns-service-title {
  color: #0f172a;
  font-weight: 800;
  font-size: 36px;
  line-height: 1.2;
  margin-bottom: 12px !important;
}

.dns-service-subtitle {
  color: #64748b;
  font-size: 17px;
  margin-top: 0;
  margin-bottom: 0 !important;
  max-width: 720px;
  margin-left: auto !important;
  margin-right: auto !important;
  padding: 0 5px;
}

.dns-service-subtitle::after {
  display: none;
}

.dns-service-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
  max-width: 960px;
  margin: 0 auto 40px;
  padding: 0 20px;
}

.dns-stat-card {
  text-align: center;
  padding: 28px 20px;
  border-radius: 24px;
  /* background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border: 1px solid #e2e8f0; */
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  /* background-color: rgb(248 250 252 / 60%); */
  background-color: rgb(255 255 255 / 55%);
  border: 1px solid #e2e8f0;
  box-shadow: 0 0 3px 1px #99999910;
}

.dns-stat-card:hover {
  /* transform: translateY(-2px); */
  border-color: #93c5fd;
  /* box-shadow: 0 12px 28px -8px rgba(37, 99, 235, .18); */
}

.dns-stat-value {
  font-size: 36px;
  font-weight: 800;
  line-height: 1.1;
  color: #2563eb;
  font-family: title, sans-serif;
  letter-spacing: -0.5px;
  font-variant-numeric: tabular-nums;
}

.dns-stat-label {
  margin-top: 8px;
  color: #64748b;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
}

.dns-feature-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 24px;
  max-width: 1180px;
  margin: 0 auto 40px;
}

.dns-feature-card {
  padding: 28px 26px;
  border-radius: 24px;
  background-color: transparent;
  border: 1px solid transparent;
  box-shadow: 0 0 0 rgba(0, 0, 0, .08);
  transition: all 0.5s ease;
}

.dns-feature-card:hover {
  background-color: #2563eb;
  border: 1px solid #bfdbfe;
  box-shadow: 0 8px 18px rgba(37, 99, 235, .18);
  transform: none;
}

.dns-feature-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 18px;
  transform: scale(0.9);
  transition: all 0.3s ease;
  background: #eff6ff;
  color: #2563eb;
}

.dns-feature-card:hover .dns-feature-icon {
  transform: scale(1);
  background: #ffffff;
  color: #2563eb;
}

.dns-feature-icon svg {
  width: 24px;
  height: 24px;
}

.dns-feature-title {
  color: #4a4a4a;
  /* color: #2563eb; */
  font-weight: 700;
  font-size: 17px;
  line-height: 1.35;
  margin-bottom: 10px;
  transition: all 0.3s ease;
}

.dns-feature-desc {
  color: #707070;
  font-size: 14px;
  font-weight: 300;
  line-height: 1.65;
  opacity: 0.7;
  transition: all 0.3s ease;
}

.dns-feature-card:hover .dns-feature-title,
.dns-feature-card:hover .dns-feature-desc {
  color: #fff;
  opacity: 1;
}

.dns-record-types-wrap {
  max-width: 960px;
  margin: 0 auto 36px;
  text-align: center;
}

.dns-record-types-label {
  color: #475569;
  font-weight: 700;
  font-size: 14px;
  letter-spacing: 0.5px;
  margin-bottom: 16px;
}

.dns-record-types {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}

.dns-record-type-badge {
  display: inline-flex;
  align-items: center;
  padding: 6px 12px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
  font-family: 'Menlo', 'Consolas', 'Courier New', monospace;
  letter-spacing: 0.3px;
  transition: all 0.18s ease;
}

.dns-record-type-badge:hover {
  background: #eff6ff;
  border-color: #93c5fd;
  color: #1d4ed8;
}

.dns-record-type-badge--more {
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  border-color: transparent;
  color: #ffffff;
}

.dns-service-cta {
  text-align: center;
}

.dns-service-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 14px 28px;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 700;
  text-decoration: none;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #ffffff;
  box-shadow: 0 8px 20px rgba(37, 99, 235, .35);
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.dns-service-btn svg {
  width: 16px;
  height: 16px;
  transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.dns-service-btn:hover,
.dns-service-btn:focus-visible {
  background: linear-gradient(135deg, #2563eb, #1d4ed8);
  color: #ffffff;
  transform: translateY(-2px);
  box-shadow: 0 14px 28px rgba(37, 99, 235, .45);
}

.dns-service-btn:hover svg,
.dns-service-btn:focus-visible svg {
  transform: translateX(3px);
}

@media (max-width: 991px) {
  .dns-feature-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .dns-service-title {
    font-size: 26px;
  }

  .dns-service-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }

  /* 第一行：记录类型 + 每层级负载均衡；第二行：单域名记录上限 */
  .dns-stat-card:nth-child(1) {
    grid-row: 1;
    grid-column: 1;
  }

  .dns-stat-card:nth-child(2) {
    grid-row: 2;
    grid-column: 1 / -1;
  }

  .dns-stat-card:nth-child(3) {
    grid-row: 1;
    grid-column: 2;
  }

  .dns-stat-value {
    font-size: 30px;
  }

  .dns-feature-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .dns-feature-card {
    padding: 22px 20px;
  }
}

@media (max-width: 379px) {
  .dns-service-stats {
    grid-template-columns: 1fr;
  }

  .dns-stat-card:nth-child(1),
  .dns-stat-card:nth-child(2),
  .dns-stat-card:nth-child(3) {
    grid-row: auto;
    grid-column: auto;
  }
}

/* 平板 / 小平板：450px - 767px */
@media (min-width: 450px) and (max-width: 767px) {
  #optional-suffixes {
    padding-top: 48px;
    padding-bottom: 24px;
  }

  #optional-suffixes .row-title,
  #optional-suffixes .row-subtitle {
    padding-left: 8px;
    padding-right: 8px;
  }

  .suffix-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 20px;
    max-width: 680px;
    margin-left: auto;
    margin-right: auto;
  }

  .suffix-item {
    display: flex;
    justify-content: center;
    min-width: 0;
  }

  .suffix-item:nth-child(3) {
    grid-column: 1 / -1;
    justify-self: center;
    width: calc(50% - 10px);
    max-width: 330px;
  }

  .suffix-card {
    max-width: 330px;
    padding: 28px 22px 22px;
    border-radius: 20px;
  }

  .suffix-name {
    font-size: 34px;
    margin-bottom: 18px;
  }

  .suffix-acronym {
    font-size: 14px;
  }

  .suffix-meaning {
    font-size: 13px;
  }

  .suffix-badge {
    font-size: 12px;
    padding: 6px 12px;
    max-width: 100%;
    white-space: normal;
    text-align: center;
    justify-content: center;
  }

  .suffix-card--recommended::before {
    right: 16px;
    font-size: 11px;
    padding: 5px 12px;
  }

  #top-content .col-md-6 {
    width: 100%;
    float: none;
  }

  /* #header-holder.main-header #top-content .btn-holder {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 12px;
  } */

  /* #header-holder.main-header #top-content .btn-holder a:first-child,
  #header-holder.main-header #top-content .btn-holder a:last-child {
    margin-left: 0;
    margin-right: 0;
  } */

  .home-hero-image {
    display: block;
    max-width: 380px;
    width: 100%;
    height: auto;
    margin: 24px auto 0;
    object-fit: contain;
  }

  .domain-search-title,
  .dns-service-title,
  .whois-title {
    font-size: 30px;
  }

  .domain-search-box {
    flex-direction: row;
    flex-wrap: nowrap;
    max-width: 100%;
    padding: 8px;
  }

  .domain-search-box :deep(.el-input) {
    flex: 1 1 auto;
    min-width: 0;
  }

  .domain-search-button {
    width: auto;
    min-width: 112px;
    flex-shrink: 0;
  }

  .domain-result-card {
    flex-direction: row;
    align-items: center;
  }

  .domain-result-action,
  .domain-result-status {
    width: auto;
  }

  .dns-service-stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
    padding: 0;
  }

  .dns-stat-card:nth-child(1),
  .dns-stat-card:nth-child(2),
  .dns-stat-card:nth-child(3) {
    grid-row: auto;
    grid-column: auto;
  }

  .dns-stat-card {
    padding: 22px 12px;
  }

  .dns-stat-value {
    font-size: 32px;
  }

  .dns-stat-label {
    font-size: 13px;
  }

  .dns-feature-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 18px;
  }

  .whois-search-box {
    flex-direction: row;
    flex-wrap: nowrap;
  }

  .whois-search-box :deep(.el-input) {
    flex: 1 1 auto;
    min-width: 0;
  }

  .whois-search-button {
    width: auto;
    min-width: 112px;
    flex-shrink: 0;
  }

  .cta-card {
    padding: 40px 32px;
    border-radius: 24px;
  }

  .cta-content {
    flex-direction: row;
    text-align: left;
    justify-content: space-between;
  }

  .cta-actions {
    width: auto;
    flex-direction: row;
    flex-shrink: 0;
  }

  .cta-btn {
    justify-content: center;
  }
}

@media (max-width: 649px) {
  .cta-content {
    flex-direction: column;
    text-align: center;
    justify-content: center;
  }

  .cta-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }
}

@media (min-width: 450px) and (max-width: 620px) {
  .suffix-grid {
    grid-template-columns: minmax(0, 350px);
    justify-content: center;
  }

  .suffix-item:nth-child(3) {
    grid-column: auto;
    width: 100%;
    max-width: 350px;
  }

  .suffix-card {
    max-width: 350px;
  }
}

</style>
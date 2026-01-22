<template>
  <div class="hall-of-fame-page">
    <!-- Hero Section -->
    <section class="hero-section">
      <!-- Background Effects -->
      <div class="hero-bg">
        <div class="gradient-orb orb-1"></div>
        <div class="gradient-orb orb-2"></div>
        <div class="gradient-orb orb-3"></div>
        <div class="noise-overlay"></div>
        <div class="grid-pattern"></div>
      </div>

      <!-- Floating Particles -->
      <div class="particles">
        <span v-for="n in 20" :key="n" class="particle" :style="getParticleStyle(n)"></span>
      </div>

      <!-- Hero Content -->
      <div class="hero-content">
        <!-- Animated Trophy -->
        <div class="trophy-wrapper">
          <div class="trophy-glow"></div>
          <div class="trophy-icon">
            <svg viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M20 8h24v4H20V8z" fill="currentColor" opacity="0.3"/>
              <path d="M16 12h32v8c0 8.837-7.163 16-16 16s-16-7.163-16-16v-8z" fill="currentColor"/>
              <path d="M16 14c-4 0-8 2-8 8s4 10 8 10v-4c-2 0-4-3-4-6s2-4 4-4v-4z" fill="currentColor" opacity="0.6"/>
              <path d="M48 14c4 0 8 2 8 8s-4 10-8 10v-4c2 0 4-3 4-6s-2-4-4-4v-4z" fill="currentColor" opacity="0.6"/>
              <path d="M28 36h8v6h-8v-6z" fill="currentColor" opacity="0.8"/>
              <path d="M22 42h20v4H22v-4z" fill="currentColor"/>
              <path d="M18 46h28v6H18v-6z" fill="currentColor" opacity="0.9"/>
              <circle cx="32" cy="22" r="6" fill="#1a1a2e" opacity="0.3"/>
              <path d="M30 20l2 1.5 2-1.5v4l-2 1.5-2-1.5v-4z" fill="#fff" opacity="0.8"/>
            </svg>
          </div>
          <div class="trophy-shine"></div>
        </div>

        <!-- Title Group -->
        <div class="title-group">
          <p class="hero-label">HALL OF FAME</p>
          <h1 class="hero-title">
            <span class="title-line">荣耀</span>
            <span class="title-line accent">名人堂</span>
          </h1>
          <p class="hero-subtitle">
            记录每一位毕业生的精彩去向<br/>
            见证实验室的辉煌传承
          </p>
        </div>

        <!-- Stats Cards -->
        <div class="hero-stats" v-if="statistics">
          <div class="stat-card" v-for="(stat, index) in heroStats" :key="index" :style="{ animationDelay: `${index * 0.1}s` }">
            <div class="stat-icon">{{ stat.icon }}</div>
            <div class="stat-value">
              <span class="stat-number">{{ stat.value }}</span>
              <span class="stat-suffix">{{ stat.suffix }}</span>
            </div>
            <div class="stat-label">{{ stat.label }}</div>
            <div class="stat-decoration"></div>
          </div>
        </div>

        <!-- CTA / Claim Section -->
        <div class="hero-actions" v-if="currentUserId">
          <div v-if="myClaimedAlumni" class="claimed-banner" @click="viewDetail(myClaimedAlumni)">
            <div class="claimed-badge">
              <span class="badge-icon">✓</span>
              已认领
            </div>
            <img :src="myClaimedAlumni.avatar || getDefaultAvatar(myClaimedAlumni.gender)" class="claimed-avatar" />
            <div class="claimed-info">
              <span class="claimed-name">{{ myClaimedAlumni.name }}</span>
              <span class="claimed-detail">{{ getDegreeLabel(myClaimedAlumni.highestDegree) }} · {{ myClaimedAlumni.graduationYear }}届</span>
            </div>
            <el-icon class="claimed-arrow"><ArrowRight /></el-icon>
          </div>
          <button v-else class="claim-cta" @click="openClaimDialog">
            <span class="cta-icon">🔍</span>
            <span class="cta-text">认领我的名人堂记录</span>
            <span class="cta-arrow">→</span>
          </button>
        </div>
      </div>

      <!-- Scroll Indicator -->
      <div class="scroll-indicator">
        <div class="scroll-line"></div>
        <span>向下滚动</span>
      </div>
    </section>

    <!-- 我的认领卡片 (移动端备用) -->
    <div class="my-claim-section-mobile" v-if="currentUserId && myClaimedAlumni">
      <div class="my-claim-card-mobile" @click="viewDetail(myClaimedAlumni)">
        <img :src="myClaimedAlumni.avatar || getDefaultAvatar(myClaimedAlumni.gender)" class="claim-avatar" />
        <div class="claim-info">
          <span class="claim-badge-text">🎖️ 我的名人堂</span>
          <h4>{{ myClaimedAlumni.name }}</h4>
          <p>{{ getDegreeLabel(myClaimedAlumni.highestDegree) }} · {{ myClaimedAlumni.graduationYear }}届</p>
        </div>
        <el-button size="small" type="danger" plain @click.stop="handleCancelClaim">取消</el-button>
      </div>
    </div>

    <!-- Alumni Distribution Map -->
    <section class="map-section" v-if="!hasActiveFilters">
      <div class="map-container">
        <div class="map-header">
          <div class="map-title-group">
            <span class="map-icon">🌏</span>
            <h2 class="map-title">校友足迹</h2>
            <p class="map-subtitle">遍布全国各地的杰出校友</p>
          </div>
          <div class="map-legend">
            <div class="legend-item" v-for="item in mapLegend" :key="item.label">
              <span class="legend-dot" :style="{ background: item.color }"></span>
              <span class="legend-label">{{ item.label }}</span>
            </div>
          </div>
        </div>
        <div class="map-wrapper">
          <div ref="mapChartRef" class="map-chart"></div>
          <!-- Top Cities Ranking -->
          <div class="city-ranking">
            <h3 class="ranking-title">热门城市 TOP 5</h3>
            <div class="ranking-list">
              <div
                v-for="(city, index) in topCities"
                :key="city.name"
                class="ranking-item"
                :style="{ animationDelay: `${index * 0.1}s` }"
              >
                <span class="ranking-number" :class="{ 'top-three': index < 3 }">{{ index + 1 }}</span>
                <span class="ranking-name">{{ city.name }}</span>
                <div class="ranking-bar-wrapper">
                  <div class="ranking-bar" :style="{ width: `${city.percentage}%` }"></div>
                </div>
                <span class="ranking-count">{{ city.value }}人</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Filter Section -->
    <section class="filter-section">
      <div class="filter-container">
        <div class="filter-group">
          <el-select
            v-model="filters.graduationYear"
            placeholder="毕业年份"
            clearable
            @change="fetchAlumni"
            class="filter-select"
          >
            <el-option
              v-for="year in graduationYears"
              :key="year"
              :label="`${year}届`"
              :value="year"
            />
          </el-select>

          <el-select
            v-model="filters.destinationType"
            placeholder="去向类型"
            clearable
            @change="fetchAlumni"
            class="filter-select"
          >
            <el-option label="企业就职" value="industry" />
            <el-option label="学术科研" value="academia" />
            <el-option label="自主创业" value="startup" />
            <el-option label="海外发展" value="overseas" />
            <el-option label="其他" value="other" />
          </el-select>

          <el-select
            v-model="filters.companyId"
            placeholder="所在企业"
            clearable
            filterable
            @change="fetchAlumni"
            class="filter-select company-select"
          >
            <el-option
              v-for="company in companies"
              :key="company.id"
              :label="company.name"
              :value="company.id"
            >
              <div class="company-option">
                <img v-if="company.logo" :src="company.logo" class="company-logo-small" />
                <span>{{ company.name }}</span>
              </div>
            </el-option>
          </el-select>

          <el-select
            v-model="filters.highestDegree"
            placeholder="最高学历"
            clearable
            @change="fetchAlumni"
            class="filter-select"
          >
            <el-option label="博士" value="phd" />
            <el-option label="硕士" value="master" />
            <el-option label="本科" value="bachelor" />
          </el-select>
        </div>

        <div class="search-group">
          <el-input
            v-model="filters.keyword"
            placeholder="搜索姓名、企业..."
            clearable
            @clear="fetchAlumni"
            @keyup.enter="fetchAlumni"
            class="search-input"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="fetchAlumni" class="search-btn">
            搜索
          </el-button>
        </div>
      </div>
    </section>

    <!-- Featured Alumni Showcase -->
    <section class="featured-section" v-if="featuredAlumni.length > 0 && !hasActiveFilters">
      <div class="section-header">
        <h2 class="section-title">
          <span class="title-decoration">✨</span>
          精选校友
        </h2>
      </div>
      <div class="featured-grid">
        <div
          v-for="alumni in featuredAlumni"
          :key="alumni.id"
          class="featured-card"
          @click="viewDetail(alumni)"
        >
          <div class="featured-avatar">
            <img
              :src="alumni.avatar || getDefaultAvatar(alumni.gender)"
              :alt="alumni.name"
            />
            <div class="featured-badge">精选</div>
          </div>
          <div class="featured-info">
            <h3 class="featured-name">{{ alumni.name }}</h3>
            <p class="featured-degree">{{ getDegreeLabel(alumni.highestDegree) }} · {{ alumni.graduationYear }}届</p>
            <div class="featured-company" v-if="alumni.companyName">
              <img
                v-if="alumni.company?.logo"
                :src="alumni.company.logo"
                class="company-logo-tiny"
              />
              <span>{{ alumni.companyName }}</span>
            </div>
            <p class="featured-position" v-if="alumni.position">{{ alumni.position }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Company Showcase -->
    <section class="company-section" v-if="famousCompanies.length > 0 && !hasActiveFilters">
      <div class="section-header">
        <h2 class="section-title">
          <span class="title-decoration">🏢</span>
          就业去向企业
        </h2>
      </div>
      <div class="company-grid">
        <div
          v-for="company in famousCompanies"
          :key="company.id"
          class="company-card"
          @click="filterByCompany(company.id)"
        >
          <div class="company-logo-wrapper">
            <img
              v-if="company.logo"
              :src="company.logo"
              :alt="company.name"
              class="company-logo"
            />
            <div v-else class="company-placeholder">
              {{ company.name.charAt(0) }}
            </div>
          </div>
          <div class="company-info">
            <h4 class="company-name">{{ company.name }}</h4>
            <p class="company-industry">{{ company.industry || '科技' }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Alumni List Section -->
    <section class="alumni-section">
      <div class="section-header">
        <h2 class="section-title">
          <span class="title-decoration">👨‍🎓</span>
          校友名录
          <span class="alumni-count">共 {{ total }} 位</span>
        </h2>
        <div class="view-toggle">
          <el-button-group>
            <el-button
              :type="viewMode === 'grid' ? 'primary' : 'default'"
              @click="viewMode = 'grid'"
            >
              <el-icon><Grid /></el-icon>
            </el-button>
            <el-button
              :type="viewMode === 'list' ? 'primary' : 'default'"
              @click="viewMode = 'list'"
            >
              <el-icon><List /></el-icon>
            </el-button>
          </el-button-group>
        </div>
      </div>

      <div class="alumni-content" v-loading="loading">
        <!-- Grid View -->
        <div v-if="viewMode === 'grid'" class="alumni-grid">
          <div
            v-for="alumni in alumniList"
            :key="alumni.id"
            class="alumni-card"
            @click="viewDetail(alumni)"
          >
            <div class="card-header">
              <div class="alumni-avatar">
                <img
                  :src="alumni.avatar || getDefaultAvatar(alumni.gender)"
                  :alt="alumni.name"
                />
              </div>
              <div class="alumni-basic">
                <h3 class="alumni-name">{{ alumni.name }}</h3>
                <p class="alumni-degree">
                  <el-tag :type="getDegreeType(alumni.highestDegree)" size="small">
                    {{ getDegreeLabel(alumni.highestDegree) }}
                  </el-tag>
                  <span class="graduation-year">{{ alumni.graduationYear }}届</span>
                </p>
              </div>
              <el-tag v-if="alumni.isFeatured" class="featured-tag" type="warning" size="small">精选</el-tag>
            </div>

            <div class="card-body">
              <div class="info-item company-row" v-if="alumni.companyName">
                <img
                  v-if="alumni.company?.logo"
                  :src="alumni.company.logo"
                  class="company-logo-small"
                />
                <span class="company-name">{{ alumni.companyName }}</span>
              </div>
              <div class="info-item" v-if="alumni.position">
                <el-icon><Briefcase /></el-icon>
                <span>{{ alumni.position }}</span>
                <span v-if="alumni.department" class="department"> · {{ alumni.department }}</span>
              </div>
              <div class="info-item" v-if="alumni.workLocation">
                <el-icon><Location /></el-icon>
                <span>{{ alumni.workLocation }}</span>
              </div>
              <div class="info-item destination" v-if="alumni.destinationType">
                <span class="destination-tag" :class="alumni.destinationType">
                  {{ getDestinationLabel(alumni.destinationType) }}
                </span>
              </div>
            </div>

            <div class="card-footer">
              <div class="education-path">
                <span v-if="alumni.undergraduateSchool" class="edu-item">
                  {{ alumni.undergraduateSchool }}
                </span>
                <span v-if="alumni.masterSchool" class="edu-arrow">→</span>
                <span v-if="alumni.masterSchool" class="edu-item">
                  {{ alumni.masterSchool }}
                </span>
                <span v-if="alumni.phdSchool" class="edu-arrow">→</span>
                <span v-if="alumni.phdSchool" class="edu-item">
                  {{ alumni.phdSchool }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- List View -->
        <div v-else class="alumni-table">
          <el-table
            :data="alumniList"
            style="width: 100%"
            @row-click="viewDetail"
            :row-class-name="getRowClass"
          >
            <el-table-column label="校友" min-width="180">
              <template #default="{ row }">
                <div class="table-alumni-info">
                  <img
                    :src="row.avatar || getDefaultAvatar(row.gender)"
                    class="table-avatar"
                  />
                  <div class="table-name-wrap">
                    <span class="table-name">{{ row.name }}</span>
                    <el-tag v-if="row.isFeatured" type="warning" size="small">精选</el-tag>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="graduationYear" label="毕业届数" width="100">
              <template #default="{ row }">
                {{ row.graduationYear }}届
              </template>
            </el-table-column>
            <el-table-column prop="highestDegree" label="学历" width="80">
              <template #default="{ row }">
                <el-tag :type="getDegreeType(row.highestDegree)" size="small">
                  {{ getDegreeLabel(row.highestDegree) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="就职企业" min-width="180">
              <template #default="{ row }">
                <div class="table-company" v-if="row.companyName">
                  <img
                    v-if="row.company?.logo"
                    :src="row.company.logo"
                    class="table-company-logo"
                  />
                  <span>{{ row.companyName }}</span>
                </div>
                <span v-else class="no-data">-</span>
              </template>
            </el-table-column>
            <el-table-column prop="position" label="职位" width="150">
              <template #default="{ row }">
                {{ row.position || '-' }}
              </template>
            </el-table-column>
            <el-table-column prop="destinationType" label="去向类型" width="100">
              <template #default="{ row }">
                <span class="destination-tag small" :class="row.destinationType">
                  {{ getDestinationLabel(row.destinationType) }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- Empty State -->
        <div v-if="!loading && alumniList.length === 0" class="empty-state">
          <div class="empty-icon">📭</div>
          <p class="empty-text">暂无校友数据</p>
          <p class="empty-hint">请尝试调整筛选条件</p>
        </div>

        <!-- Pagination -->
        <div class="pagination-wrapper" v-if="total > 0">
          <el-pagination
            v-model:current-page="pageNum"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[12, 24, 36, 48]"
            layout="total, sizes, prev, pager, next, jumper"
            @current-change="handlePageChange"
            @size-change="handleSizeChange"
          />
        </div>
      </div>
    </section>

    <!-- Detail Dialog -->
    <el-dialog
      v-model="showDetailDialog"
      :title="currentAlumni?.name + ' 的个人信息'"
      width="700px"
      class="alumni-detail-dialog"
    >
      <div class="detail-content" v-if="currentAlumni">
        <div class="detail-header">
          <div class="detail-avatar">
            <img
              :src="currentAlumni.avatar || getDefaultAvatar(currentAlumni.gender)"
              :alt="currentAlumni.name"
            />
          </div>
          <div class="detail-basic">
            <h2>{{ currentAlumni.name }}</h2>
            <p class="detail-tags">
              <el-tag :type="getDegreeType(currentAlumni.highestDegree)">
                {{ getDegreeLabel(currentAlumni.highestDegree) }}
              </el-tag>
              <el-tag>{{ currentAlumni.graduationYear }}届</el-tag>
              <span class="destination-tag" :class="currentAlumni.destinationType">
                {{ getDestinationLabel(currentAlumni.destinationType) }}
              </span>
            </p>
          </div>
        </div>

        <el-divider />

        <!-- Education Background -->
        <div class="detail-section">
          <h3 class="section-subtitle">📚 学历背景</h3>
          <div class="education-timeline">
            <div v-if="currentAlumni.undergraduateSchool" class="edu-node">
              <div class="edu-marker bachelor"></div>
              <div class="edu-content">
                <strong>本科</strong>
                <p>{{ currentAlumni.undergraduateSchool }}</p>
                <p class="edu-detail" v-if="currentAlumni.undergraduateMajor">
                  {{ currentAlumni.undergraduateMajor }}
                  <span v-if="currentAlumni.undergraduateYear">（{{ currentAlumni.undergraduateYear }}级）</span>
                </p>
              </div>
            </div>
            <div v-if="currentAlumni.masterSchool" class="edu-node">
              <div class="edu-marker master"></div>
              <div class="edu-content">
                <strong>硕士</strong>
                <p>{{ currentAlumni.masterSchool }}</p>
                <p class="edu-detail" v-if="currentAlumni.masterMajor">
                  {{ currentAlumni.masterMajor }}
                  <span v-if="currentAlumni.masterYear">（{{ currentAlumni.masterYear }}级）</span>
                </p>
              </div>
            </div>
            <div v-if="currentAlumni.phdSchool" class="edu-node">
              <div class="edu-marker phd"></div>
              <div class="edu-content">
                <strong>博士</strong>
                <p>{{ currentAlumni.phdSchool }}</p>
                <p class="edu-detail" v-if="currentAlumni.phdMajor">
                  {{ currentAlumni.phdMajor }}
                  <span v-if="currentAlumni.phdYear">（{{ currentAlumni.phdYear }}级）</span>
                </p>
              </div>
            </div>
          </div>
        </div>

        <!-- Employment Info -->
        <div class="detail-section" v-if="currentAlumni.companyName">
          <h3 class="section-subtitle">💼 就业去向</h3>
          <div class="employment-info">
            <div class="company-display">
              <img
                v-if="currentAlumni.company?.logo"
                :src="currentAlumni.company.logo"
                class="detail-company-logo"
              />
              <div class="company-detail">
                <h4>{{ currentAlumni.companyName }}</h4>
                <p v-if="currentAlumni.position">
                  {{ currentAlumni.position }}
                  <span v-if="currentAlumni.department"> · {{ currentAlumni.department }}</span>
                </p>
                <p v-if="currentAlumni.workLocation" class="location">
                  <el-icon><Location /></el-icon>
                  {{ currentAlumni.workLocation }}
                </p>
                <p v-if="currentAlumni.joinYear" class="join-year">
                  入职时间：{{ currentAlumni.joinYear }}年
                </p>
              </div>
            </div>
          </div>
        </div>

        <!-- Achievements -->
        <div class="detail-section" v-if="currentAlumni.achievements">
          <h3 class="section-subtitle">🏅 主要成就</h3>
          <p class="achievements-text">{{ currentAlumni.achievements }}</p>
        </div>

        <!-- Story -->
        <div class="detail-section" v-if="currentAlumni.story">
          <h3 class="section-subtitle">💬 经验分享</h3>
          <div class="story-content">
            {{ currentAlumni.story }}
          </div>
        </div>

        <!-- Contact -->
        <div class="detail-section contact-section" v-if="currentAlumni.contactEmail || currentAlumni.linkedin || currentAlumni.personalWebsite">
          <h3 class="section-subtitle">🔗 联系方式</h3>
          <div class="contact-links">
            <a v-if="currentAlumni.contactEmail" :href="'mailto:' + currentAlumni.contactEmail" class="contact-link">
              <el-icon><Message /></el-icon>
              {{ currentAlumni.contactEmail }}
            </a>
            <a v-if="currentAlumni.linkedin" :href="currentAlumni.linkedin" target="_blank" class="contact-link">
              <el-icon><Link /></el-icon>
              LinkedIn
            </a>
            <a v-if="currentAlumni.personalWebsite" :href="currentAlumni.personalWebsite" target="_blank" class="contact-link">
              <el-icon><Monitor /></el-icon>
              个人主页
            </a>
          </div>
        </div>

        <!-- Claim Action -->
        <div class="detail-section claim-action-section" v-if="currentUserId && claimStatus">
          <el-divider />
          <div v-if="claimStatus.claimedByMe" class="claimed-by-me">
            <el-icon><Check /></el-icon>
            <span>这是您认领的校友记录</span>
          </div>
          <div v-else-if="claimStatus.claimed" class="claimed-by-other">
            <el-icon><Close /></el-icon>
            <span>该记录已被其他用户认领</span>
          </div>
          <div v-else class="can-claim">
            <p class="claim-hint">这是您的校友记录吗？</p>
            <el-button
              type="primary"
              @click="handleClaim(currentAlumni.id)"
              :loading="claiming"
            >
              <el-icon><Check /></el-icon>
              认领此记录
            </el-button>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- Claim Search Dialog -->
    <el-dialog
      v-model="showClaimDialog"
      title="认领我的名人堂记录"
      width="600px"
      class="claim-search-dialog"
    >
      <div class="claim-search-content">
        <p class="claim-search-hint">
          搜索并认领属于您的校友记录。认领后，您可以完善和更新个人信息。
        </p>

        <div class="claim-search-form">
          <el-input
            v-model="claimSearchName"
            placeholder="输入您的姓名"
            clearable
            class="search-name-input"
          />
          <el-select
            v-model="claimSearchYear"
            placeholder="毕业年份"
            clearable
            class="search-year-select"
          >
            <el-option
              v-for="year in graduationYears"
              :key="year"
              :label="`${year}届`"
              :value="year"
            />
          </el-select>
          <el-button type="primary" @click="searchUnclaimedAlumni" :loading="searchingUnclaimed">
            搜索
          </el-button>
        </div>

        <div class="unclaimed-list" v-loading="searchingUnclaimed">
          <div v-if="unclaimedAlumni.length === 0 && !searchingUnclaimed" class="no-results">
            <p>未找到匹配的未认领记录</p>
            <p class="hint">请尝试调整搜索条件，或联系管理员添加您的信息</p>
          </div>
          <div
            v-for="alumni in unclaimedAlumni"
            :key="alumni.id"
            class="unclaimed-item"
          >
            <div class="unclaimed-info">
              <img
                :src="alumni.avatar || getDefaultAvatar(alumni.gender)"
                class="unclaimed-avatar"
              />
              <div class="unclaimed-detail">
                <h4>{{ alumni.name }}</h4>
                <p>{{ getDegreeLabel(alumni.highestDegree) }} · {{ alumni.graduationYear }}届</p>
                <p v-if="alumni.companyName" class="unclaimed-company">{{ alumni.companyName }}</p>
              </div>
            </div>
            <el-button
              type="primary"
              size="small"
              @click="handleClaim(alumni.id)"
              :loading="claiming"
            >
              认领
            </el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { alumniAPI } from '@/api'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Grid, List, Briefcase, Location,
  Message, Link, Monitor, Check, Close, ArrowRight
} from '@element-plus/icons-vue'
import * as echarts from 'echarts'

const userStore = useUserStore()

// Map related
const mapChartRef = ref(null)
let mapChart = null
const locationData = ref([])
const mapLoading = ref(false)

// Data
const loading = ref(false)
const alumniList = ref([])
const featuredAlumni = ref([])
const famousCompanies = ref([])
const companies = ref([])
const graduationYears = ref([])
const statistics = ref(null)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)
const viewMode = ref('grid')
const showDetailDialog = ref(false)
const currentAlumni = ref(null)

// Claim related
const myClaimedAlumni = ref(null)
const claimStatus = ref(null)
const claiming = ref(false)
const showClaimDialog = ref(false)
const unclaimedAlumni = ref([])
const claimSearchName = ref('')
const claimSearchYear = ref(null)
const searchingUnclaimed = ref(false)

const filters = ref({
  graduationYear: null,
  destinationType: null,
  companyId: null,
  highestDegree: null,
  keyword: ''
})

// Computed
const currentUserId = computed(() => userStore.userInfo?.id)

// Hero Stats
const heroStats = computed(() => [
  { icon: '👨‍🎓', value: statistics.value?.totalCount || 0, suffix: '位', label: '杰出校友' },
  { icon: '🏢', value: (statistics.value?.byCompany || []).length, suffix: '家', label: '顶尖企业' },
  { icon: '📅', value: (statistics.value?.byYear || []).length, suffix: '届', label: '薪火相传' }
])

// Particle animation styles
const getParticleStyle = (n) => {
  const random = (min, max) => Math.random() * (max - min) + min
  return {
    left: `${random(0, 100)}%`,
    top: `${random(0, 100)}%`,
    animationDelay: `${random(0, 5)}s`,
    animationDuration: `${random(3, 8)}s`,
    opacity: random(0.3, 0.8),
    transform: `scale(${random(0.5, 1.5)})`
  }
}

// Map Legend
const mapLegend = [
  { label: '1-5人', color: 'rgba(212, 168, 83, 0.3)' },
  { label: '6-15人', color: 'rgba(212, 168, 83, 0.5)' },
  { label: '16-30人', color: 'rgba(212, 168, 83, 0.7)' },
  { label: '30人以上', color: 'rgba(212, 168, 83, 1)' }
]

// Top Cities computed
const topCities = computed(() => {
  if (!locationData.value || locationData.value.length === 0) {
    // Demo data when no real data
    return [
      { name: '北京', value: 42, percentage: 100 },
      { name: '上海', value: 35, percentage: 83 },
      { name: '深圳', value: 28, percentage: 67 },
      { name: '杭州', value: 18, percentage: 43 },
      { name: '广州', value: 12, percentage: 29 }
    ]
  }
  const sorted = [...locationData.value].sort((a, b) => b.value - a.value).slice(0, 5)
  const max = sorted[0]?.value || 1
  return sorted.map(item => ({
    ...item,
    percentage: Math.round((item.value / max) * 100)
  }))
})

// China map GeoJSON URL
const CHINA_MAP_URL = 'https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json'

// Initialize ECharts Map
const initMap = async () => {
  if (!mapChartRef.value) return

  mapLoading.value = true

  try {
    // Fetch China map GeoJSON
    const response = await fetch(CHINA_MAP_URL)
    const chinaGeoJSON = await response.json()

    // Register map
    echarts.registerMap('china', chinaGeoJSON)

    // Initialize chart
    mapChart = echarts.init(mapChartRef.value)

    // Generate demo data (in real app, this would come from API)
    const demoData = generateDemoLocationData()
    locationData.value = demoData

    // Set chart options
    const option = {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(13, 13, 20, 0.9)',
        borderColor: 'rgba(212, 168, 83, 0.3)',
        borderWidth: 1,
        padding: [12, 16],
        textStyle: {
          color: '#fff',
          fontSize: 13
        },
        formatter: (params) => {
          if (params.data && params.data.value) {
            return `<div style="font-weight: 600; margin-bottom: 4px; color: #d4a853;">${params.name}</div>
                    <div>校友人数: <span style="color: #f0c674; font-weight: 600;">${params.data.value}</span> 位</div>`
          }
          return `<div style="color: #888;">${params.name}</div><div style="color: #666;">暂无数据</div>`
        }
      },
      geo: {
        map: 'china',
        roam: true,
        zoom: 1.2,
        center: [104, 36],
        scaleLimit: {
          min: 0.8,
          max: 3
        },
        label: {
          show: false
        },
        itemStyle: {
          areaColor: 'rgba(30, 30, 50, 0.8)',
          borderColor: 'rgba(212, 168, 83, 0.2)',
          borderWidth: 1,
          shadowColor: 'rgba(0, 0, 0, 0.3)',
          shadowBlur: 10
        },
        emphasis: {
          label: {
            show: true,
            color: '#fff',
            fontSize: 12
          },
          itemStyle: {
            areaColor: 'rgba(212, 168, 83, 0.3)',
            borderColor: '#d4a853',
            borderWidth: 2
          }
        },
        select: {
          label: {
            show: true,
            color: '#d4a853'
          },
          itemStyle: {
            areaColor: 'rgba(212, 168, 83, 0.4)'
          }
        }
      },
      series: [
        {
          name: '校友分布',
          type: 'map',
          map: 'china',
          geoIndex: 0,
          data: demoData
        },
        {
          name: '校友热点',
          type: 'effectScatter',
          coordinateSystem: 'geo',
          data: demoData.filter(d => d.value > 5).map(d => ({
            name: d.name,
            value: [...(getCityCoord(d.name) || [0, 0]), d.value]
          })),
          symbolSize: (val) => Math.min(Math.max(val[2] * 1.5, 8), 30),
          showEffectOn: 'render',
          rippleEffect: {
            brushType: 'stroke',
            scale: 3,
            period: 4
          },
          label: {
            show: false
          },
          itemStyle: {
            color: '#d4a853',
            shadowBlur: 10,
            shadowColor: 'rgba(212, 168, 83, 0.5)'
          },
          emphasis: {
            scale: true
          },
          zlevel: 1
        }
      ]
    }

    mapChart.setOption(option)

    // Handle resize
    window.addEventListener('resize', handleMapResize)

  } catch (error) {
    console.error('初始化地图失败:', error)
  } finally {
    mapLoading.value = false
  }
}

// City coordinates for scatter effect
const getCityCoord = (cityName) => {
  const coords = {
    '北京': [116.46, 39.92],
    '上海': [121.48, 31.22],
    '深圳': [114.07, 22.62],
    '广州': [113.23, 23.16],
    '杭州': [120.19, 30.26],
    '成都': [104.06, 30.67],
    '武汉': [114.31, 30.52],
    '南京': [118.78, 32.04],
    '西安': [108.95, 34.27],
    '天津': [117.2, 39.13],
    '苏州': [120.62, 31.32],
    '重庆': [106.54, 29.59],
    '长沙': [112.94, 28.23],
    '青岛': [120.33, 36.07],
    '郑州': [113.65, 34.76],
    '厦门': [118.1, 24.46],
    '合肥': [117.27, 31.86],
    '济南': [117.0, 36.65],
    '福州': [119.3, 26.08],
    '大连': [121.62, 38.92],
    '宁波': [121.56, 29.86],
    '无锡': [120.29, 31.59],
    '东莞': [113.75, 23.04],
    '佛山': [113.11, 23.02],
    '珠海': [113.52, 22.3]
  }
  return coords[cityName]
}

// Generate demo location data
const generateDemoLocationData = () => {
  const provinces = [
    { name: '北京', value: 42 },
    { name: '上海', value: 35 },
    { name: '广东', value: 48 },
    { name: '浙江', value: 28 },
    { name: '江苏', value: 22 },
    { name: '四川', value: 15 },
    { name: '湖北', value: 12 },
    { name: '陕西', value: 10 },
    { name: '山东', value: 8 },
    { name: '福建', value: 7 },
    { name: '天津', value: 6 },
    { name: '重庆', value: 5 },
    { name: '湖南', value: 4 },
    { name: '河南', value: 3 },
    { name: '安徽', value: 3 },
    { name: '辽宁', value: 2 },
    { name: '江西', value: 2 },
    { name: '河北', value: 1 },
    { name: '云南', value: 1 },
    { name: '海南', value: 1 }
  ]
  return provinces
}

// Handle map resize
const handleMapResize = () => {
  mapChart?.resize()
}

// Computed
const hasActiveFilters = computed(() => {
  return filters.value.graduationYear ||
         filters.value.destinationType ||
         filters.value.companyId ||
         filters.value.highestDegree ||
         filters.value.keyword
})

// Methods
const fetchAlumni = async () => {
  loading.value = true
  try {
    const res = await alumniAPI.getAlumniList({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...filters.value
    })
    if (res.code === 200 && res.data) {
      alumniList.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('获取校友列表失败:', error)
    ElMessage.error('获取校友列表失败')
  } finally {
    loading.value = false
  }
}

const fetchFeaturedAlumni = async () => {
  try {
    const res = await alumniAPI.getFeaturedAlumni(6)
    if (res.code === 200) {
      featuredAlumni.value = res.data || []
    }
  } catch (error) {
    console.error('获取精选校友失败:', error)
  }
}

const fetchFamousCompanies = async () => {
  try {
    const res = await alumniAPI.getFamousCompanies()
    if (res.code === 200) {
      famousCompanies.value = res.data || []
    }
  } catch (error) {
    console.error('获取知名企业失败:', error)
  }
}

const fetchCompanies = async () => {
  try {
    const res = await alumniAPI.getCompanyList()
    if (res.code === 200) {
      companies.value = res.data || []
    }
  } catch (error) {
    console.error('获取企业列表失败:', error)
  }
}

const fetchGraduationYears = async () => {
  try {
    const res = await alumniAPI.getGraduationYears()
    if (res.code === 200) {
      graduationYears.value = res.data || []
    }
  } catch (error) {
    console.error('获取毕业年份失败:', error)
  }
}

const fetchStatistics = async () => {
  try {
    const res = await alumniAPI.getStatistics()
    if (res.code === 200) {
      statistics.value = res.data
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const viewDetail = async (alumni) => {
  try {
    const res = await alumniAPI.getAlumniDetail(alumni.id)
    if (res.code === 200) {
      currentAlumni.value = res.data
      showDetailDialog.value = true
      // Check claim status
      if (currentUserId.value) {
        await checkCurrentClaimStatus()
      }
    }
  } catch (error) {
    ElMessage.error('获取详情失败')
  }
}

const filterByCompany = (companyId) => {
  filters.value.companyId = companyId
  fetchAlumni()
}

const handlePageChange = (page) => {
  pageNum.value = page
  fetchAlumni()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  pageNum.value = 1
  fetchAlumni()
}

// Helper Methods
const getDefaultAvatar = (gender) => {
  if (gender === 'female') {
    return 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'
  }
  return 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'
}

const getDegreeLabel = (degree) => {
  const map = {
    bachelor: '本科',
    master: '硕士',
    phd: '博士'
  }
  return map[degree] || degree || '未知'
}

const getDegreeType = (degree) => {
  const map = {
    bachelor: 'info',
    master: 'success',
    phd: 'primary'
  }
  return map[degree] || 'info'
}

const getDestinationLabel = (type) => {
  const map = {
    industry: '企业',
    academia: '学术',
    startup: '创业',
    overseas: '海外',
    other: '其他'
  }
  return map[type] || type || '未知'
}

const getRowClass = ({ row }) => {
  return row.isFeatured ? 'featured-row' : ''
}

// ================== Claim Methods ==================

const fetchMyClaim = async () => {
  if (!currentUserId.value) return
  try {
    const res = await alumniAPI.getMyClaim(currentUserId.value)
    if (res.code === 200) {
      myClaimedAlumni.value = res.data
    }
  } catch (error) {
    console.error('获取认领记录失败:', error)
  }
}

const checkCurrentClaimStatus = async () => {
  if (!currentAlumni.value || !currentUserId.value) return
  try {
    const res = await alumniAPI.checkClaimStatus(currentAlumni.value.id, currentUserId.value)
    if (res.code === 200) {
      claimStatus.value = res.data
    }
  } catch (error) {
    console.error('检查认领状态失败:', error)
  }
}

const handleClaim = async (alumniId) => {
  if (!currentUserId.value) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    await ElMessageBox.confirm(
      '确定要认领这条校友记录吗？认领后将与您的账号关联。',
      '确认认领',
      { confirmButtonText: '确认', cancelButtonText: '取消', type: 'info' }
    )

    claiming.value = true
    const res = await alumniAPI.claimAlumni(alumniId, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('认领成功')
      await fetchMyClaim()
      await checkCurrentClaimStatus()
      showClaimDialog.value = false
    } else {
      ElMessage.error(res.message || '认领失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '认领失败')
    }
  } finally {
    claiming.value = false
  }
}

const handleCancelClaim = async () => {
  if (!myClaimedAlumni.value || !currentUserId.value) return

  try {
    await ElMessageBox.confirm(
      '确定要取消认领吗？取消后您可以重新认领其他记录。',
      '取消认领',
      { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' }
    )

    const res = await alumniAPI.cancelClaim(myClaimedAlumni.value.id, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('已取消认领')
      myClaimedAlumni.value = null
      claimStatus.value = null
    } else {
      ElMessage.error(res.message || '取消失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('取消失败')
    }
  }
}

const searchUnclaimedAlumni = async () => {
  searchingUnclaimed.value = true
  try {
    const res = await alumniAPI.getUnclaimedAlumni({
      name: claimSearchName.value || undefined,
      graduationYear: claimSearchYear.value || undefined
    })
    if (res.code === 200) {
      unclaimedAlumni.value = res.data || []
    }
  } catch (error) {
    console.error('搜索失败:', error)
  } finally {
    searchingUnclaimed.value = false
  }
}

const openClaimDialog = () => {
  showClaimDialog.value = true
  searchUnclaimedAlumni()
}

// Lifecycle
onMounted(() => {
  fetchAlumni()
  fetchFeaturedAlumni()
  fetchFamousCompanies()
  fetchCompanies()
  fetchGraduationYears()
  fetchStatistics()
  fetchMyClaim()

  // Initialize map after DOM is ready
  nextTick(() => {
    initMap()
  })
})

onUnmounted(() => {
  // Cleanup map
  if (mapChart) {
    mapChart.dispose()
    mapChart = null
  }
  window.removeEventListener('resize', handleMapResize)
})
</script>

<style scoped lang="scss">
/**
 * Hall of Fame Page - Luxury Editorial Style
 * Design: Prestigious alumni showcase with dramatic hero
 */

// Import Google Fonts
@import url('https://fonts.googleapis.com/css2?family=Cormorant+Garamond:wght@400;500;600;700&family=DM+Sans:wght@400;500;600;700&display=swap');

.hall-of-fame-page {
  --hof-gold: #d4a853;
  --hof-gold-bright: #f0c674;
  --hof-gold-soft: rgba(212, 168, 83, 0.12);
  --hof-gold-glow: rgba(212, 168, 83, 0.4);
  --hof-bg: var(--vp-c-bg);
  --hof-bg-soft: var(--vp-c-bg-soft);
  --hof-text: var(--vp-c-text-1);
  --hof-text-2: var(--vp-c-text-2);
  --hof-text-3: var(--vp-c-text-3);
  --hof-border: var(--vp-c-border);
  --hof-card-bg: rgba(255, 255, 255, 0.03);
  --hof-card-border: rgba(255, 255, 255, 0.08);
  --hof-shadow: 0 8px 32px rgba(0, 0, 0, 0.12);
  --hof-radius: 16px;
  --hof-hero-dark: #0d0d14;
  --hof-hero-accent: #1a1a2e;

  min-height: 100vh;
  background: var(--hof-bg);
  font-family: 'DM Sans', sans-serif;
}

// ============================================
// HERO SECTION - Luxury Editorial Style
// ============================================
.hero-section {
  position: relative;
  min-height: 85vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 24px 60px;
  overflow: hidden;
  background: linear-gradient(180deg, var(--hof-hero-dark) 0%, var(--hof-hero-accent) 50%, var(--hof-hero-dark) 100%);
}

// Background Effects
.hero-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;

  .gradient-orb {
    position: absolute;
    border-radius: 50%;
    filter: blur(80px);
    opacity: 0.5;
    animation: float 20s ease-in-out infinite;

    &.orb-1 {
      width: 600px;
      height: 600px;
      background: radial-gradient(circle, rgba(212, 168, 83, 0.3) 0%, transparent 70%);
      top: -200px;
      left: -100px;
      animation-delay: 0s;
    }

    &.orb-2 {
      width: 400px;
      height: 400px;
      background: radial-gradient(circle, rgba(212, 168, 83, 0.2) 0%, transparent 70%);
      bottom: -100px;
      right: -50px;
      animation-delay: -7s;
    }

    &.orb-3 {
      width: 300px;
      height: 300px;
      background: radial-gradient(circle, rgba(255, 255, 255, 0.05) 0%, transparent 70%);
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      animation-delay: -14s;
    }
  }

  .noise-overlay {
    position: absolute;
    inset: 0;
    background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 400 400' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
    opacity: 0.03;
    mix-blend-mode: overlay;
  }

  .grid-pattern {
    position: absolute;
    inset: 0;
    background-image:
      linear-gradient(rgba(212, 168, 83, 0.03) 1px, transparent 1px),
      linear-gradient(90deg, rgba(212, 168, 83, 0.03) 1px, transparent 1px);
    background-size: 60px 60px;
    mask-image: radial-gradient(ellipse at center, black 30%, transparent 70%);
  }
}

@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  25% { transform: translate(30px, -30px) scale(1.05); }
  50% { transform: translate(-20px, 20px) scale(0.95); }
  75% { transform: translate(20px, 30px) scale(1.02); }
}

// Floating Particles
.particles {
  position: absolute;
  inset: 0;
  pointer-events: none;

  .particle {
    position: absolute;
    width: 4px;
    height: 4px;
    background: var(--hof-gold);
    border-radius: 50%;
    animation: particleFloat 6s ease-in-out infinite;

    &::after {
      content: '';
      position: absolute;
      inset: -2px;
      background: var(--hof-gold);
      border-radius: 50%;
      filter: blur(4px);
      opacity: 0.5;
    }
  }
}

@keyframes particleFloat {
  0%, 100% { transform: translateY(0) rotate(0deg); opacity: 0; }
  10% { opacity: 1; }
  90% { opacity: 1; }
  100% { transform: translateY(-100px) rotate(360deg); opacity: 0; }
}

// Hero Content
.hero-content {
  position: relative;
  z-index: 10;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  max-width: 900px;
}

// Trophy Animation
.trophy-wrapper {
  position: relative;
  margin-bottom: 32px;
  animation: trophyEntrance 1s ease-out;

  .trophy-glow {
    position: absolute;
    inset: -30px;
    background: radial-gradient(circle, var(--hof-gold-glow) 0%, transparent 70%);
    animation: glowPulse 3s ease-in-out infinite;
    border-radius: 50%;
  }

  .trophy-icon {
    position: relative;
    width: 100px;
    height: 100px;
    color: var(--hof-gold);
    filter: drop-shadow(0 0 20px var(--hof-gold-glow));
    animation: trophyFloat 4s ease-in-out infinite;

    svg {
      width: 100%;
      height: 100%;
    }
  }

  .trophy-shine {
    position: absolute;
    top: 10%;
    left: 20%;
    width: 30px;
    height: 30px;
    background: linear-gradient(135deg, rgba(255,255,255,0.8) 0%, transparent 50%);
    border-radius: 50%;
    animation: shine 3s ease-in-out infinite;
  }
}

@keyframes trophyEntrance {
  0% { opacity: 0; transform: scale(0.5) translateY(30px); }
  100% { opacity: 1; transform: scale(1) translateY(0); }
}

@keyframes trophyFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

@keyframes glowPulse {
  0%, 100% { opacity: 0.5; transform: scale(1); }
  50% { opacity: 0.8; transform: scale(1.1); }
}

@keyframes shine {
  0%, 100% { opacity: 0.3; transform: scale(1); }
  50% { opacity: 0.8; transform: scale(1.2); }
}

// Title Group
.title-group {
  margin-bottom: 48px;
  animation: fadeInUp 0.8s ease-out 0.2s both;

  .hero-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 4px;
    color: var(--hof-gold);
    text-transform: uppercase;
    margin-bottom: 16px;
    opacity: 0.8;
  }

  .hero-title {
    font-family: 'Cormorant Garamond', serif;
    font-size: clamp(48px, 10vw, 80px);
    font-weight: 600;
    line-height: 1.1;
    margin: 0 0 24px;

    .title-line {
      display: block;
      color: #fff;
      text-shadow: 0 4px 30px rgba(0, 0, 0, 0.5);

      &.accent {
        background: linear-gradient(135deg, var(--hof-gold) 0%, var(--hof-gold-bright) 50%, var(--hof-gold) 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        background-clip: text;
        filter: drop-shadow(0 2px 10px var(--hof-gold-glow));
      }
    }
  }

  .hero-subtitle {
    font-size: 16px;
    line-height: 1.8;
    color: rgba(255, 255, 255, 0.6);
    max-width: 400px;
    margin: 0 auto;
  }
}

@keyframes fadeInUp {
  0% { opacity: 0; transform: translateY(30px); }
  100% { opacity: 1; transform: translateY(0); }
}

// Hero Stats
.hero-stats {
  display: flex;
  gap: 24px;
  margin-bottom: 48px;
}

.stat-card {
  position: relative;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 20px;
  padding: 24px 32px;
  min-width: 140px;
  backdrop-filter: blur(10px);
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: cardEntrance 0.6s ease-out both;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, rgba(212, 168, 83, 0.1) 0%, transparent 50%);
    opacity: 0;
    transition: opacity 0.3s ease;
  }

  &:hover {
    transform: translateY(-8px);
    border-color: rgba(212, 168, 83, 0.4);
    box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3), 0 0 40px var(--hof-gold-glow);

    &::before { opacity: 1; }
    .stat-decoration { transform: scale(1.5); opacity: 0.3; }
  }

  .stat-icon {
    font-size: 28px;
    margin-bottom: 12px;
    filter: drop-shadow(0 2px 8px rgba(0, 0, 0, 0.3));
  }

  .stat-value {
    display: flex;
    align-items: baseline;
    justify-content: center;
    gap: 4px;
    margin-bottom: 8px;

    .stat-number {
      font-family: 'Cormorant Garamond', serif;
      font-size: 42px;
      font-weight: 700;
      color: var(--hof-gold);
      line-height: 1;
    }

    .stat-suffix {
      font-size: 16px;
      color: rgba(255, 255, 255, 0.5);
    }
  }

  .stat-label {
    font-size: 13px;
    color: rgba(255, 255, 255, 0.5);
    letter-spacing: 1px;
  }

  .stat-decoration {
    position: absolute;
    bottom: -20px;
    right: -20px;
    width: 80px;
    height: 80px;
    background: radial-gradient(circle, var(--hof-gold-glow) 0%, transparent 70%);
    border-radius: 50%;
    opacity: 0.2;
    transition: all 0.4s ease;
  }
}

@keyframes cardEntrance {
  0% { opacity: 0; transform: translateY(40px) scale(0.9); }
  100% { opacity: 1; transform: translateY(0) scale(1); }
}

// Hero Actions
.hero-actions {
  animation: fadeInUp 0.8s ease-out 0.6s both;
}

.claimed-banner {
  display: flex;
  align-items: center;
  gap: 16px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(212, 168, 83, 0.3);
  border-radius: 60px;
  padding: 12px 24px 12px 16px;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    background: rgba(212, 168, 83, 0.1);
    border-color: var(--hof-gold);
    transform: translateY(-2px);
  }

  .claimed-badge {
    display: flex;
    align-items: center;
    gap: 6px;
    background: var(--hof-gold);
    color: #1a1a2e;
    font-size: 12px;
    font-weight: 600;
    padding: 6px 12px;
    border-radius: 20px;

    .badge-icon {
      font-size: 10px;
    }
  }

  .claimed-avatar {
    width: 40px;
    height: 40px;
    border-radius: 50%;
    border: 2px solid var(--hof-gold);
    object-fit: cover;
  }

  .claimed-info {
    display: flex;
    flex-direction: column;
    text-align: left;

    .claimed-name {
      font-size: 15px;
      font-weight: 600;
      color: #fff;
    }

    .claimed-detail {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.5);
    }
  }

  .claimed-arrow {
    color: var(--hof-gold);
    font-size: 18px;
    margin-left: 8px;
  }
}

.claim-cta {
  display: flex;
  align-items: center;
  gap: 12px;
  background: transparent;
  border: 1px dashed rgba(255, 255, 255, 0.3);
  border-radius: 60px;
  padding: 16px 32px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    border-color: var(--hof-gold);
    background: rgba(212, 168, 83, 0.1);
    color: #fff;

    .cta-arrow {
      transform: translateX(4px);
      color: var(--hof-gold);
    }
  }

  .cta-icon {
    font-size: 20px;
  }

  .cta-arrow {
    font-size: 18px;
    transition: all 0.3s ease;
  }
}

// Scroll Indicator
.scroll-indicator {
  position: absolute;
  bottom: 40px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: rgba(255, 255, 255, 0.3);
  font-size: 11px;
  letter-spacing: 2px;
  text-transform: uppercase;
  animation: fadeIn 1s ease-out 1s both;

  .scroll-line {
    width: 1px;
    height: 40px;
    background: linear-gradient(to bottom, rgba(212, 168, 83, 0.5), transparent);
    animation: scrollPulse 2s ease-in-out infinite;
  }
}

@keyframes fadeIn {
  0% { opacity: 0; }
  100% { opacity: 1; }
}

@keyframes scrollPulse {
  0%, 100% { opacity: 0.3; height: 40px; }
  50% { opacity: 0.8; height: 50px; }
}

// Mobile Claim Section
.my-claim-section-mobile {
  display: none;
  padding: 16px;
  background: var(--hof-bg-soft);
  border-bottom: 1px solid var(--hof-border);

  .my-claim-card-mobile {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    background: var(--hof-card-bg);
    border: 1px solid var(--hof-card-border);
    border-radius: 12px;
    cursor: pointer;

    .claim-avatar {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      border: 2px solid var(--hof-gold);
      object-fit: cover;
    }

    .claim-info {
      flex: 1;
      min-width: 0;

      .claim-badge-text {
        font-size: 11px;
        color: var(--hof-gold);
      }

      h4 {
        font-size: 15px;
        font-weight: 600;
        color: var(--hof-text);
        margin: 2px 0;
      }

      p {
        font-size: 12px;
        color: var(--hof-text-3);
        margin: 0;
      }
    }
  }
}

// ============================================
// MAP SECTION - Alumni Distribution
// ============================================
.map-section {
  background: linear-gradient(180deg, var(--hof-hero-dark) 0%, var(--hof-hero-accent) 100%);
  padding: 60px 24px 80px;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 400 400' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
    opacity: 0.02;
    pointer-events: none;
  }
}

.map-container {
  max-width: 1200px;
  margin: 0 auto;
  position: relative;
}

.map-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  flex-wrap: wrap;
  gap: 24px;
}

.map-title-group {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;

  .map-icon {
    font-size: 36px;
    filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.3));
  }

  .map-title {
    font-family: 'Cormorant Garamond', serif;
    font-size: 32px;
    font-weight: 600;
    color: #fff;
    margin: 0;
  }

  .map-subtitle {
    font-size: 14px;
    color: rgba(255, 255, 255, 0.5);
    margin: 0;
    width: 100%;
    padding-left: 52px;
  }
}

.map-legend {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;

  .legend-item {
    display: flex;
    align-items: center;
    gap: 8px;

    .legend-dot {
      width: 12px;
      height: 12px;
      border-radius: 3px;
      border: 1px solid rgba(212, 168, 83, 0.5);
    }

    .legend-label {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.6);
    }
  }
}

.map-wrapper {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 32px;
  align-items: start;
}

.map-chart {
  width: 100%;
  height: 500px;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.05);
  overflow: hidden;
}

// City Ranking Panel
.city-ranking {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 20px;
  padding: 24px;
  backdrop-filter: blur(10px);

  .ranking-title {
    font-size: 16px;
    font-weight: 600;
    color: #fff;
    margin: 0 0 20px;
    padding-bottom: 12px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
    display: flex;
    align-items: center;
    gap: 8px;

    &::before {
      content: '🏙️';
      font-size: 18px;
    }
  }

  .ranking-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .ranking-item {
    display: grid;
    grid-template-columns: 28px 60px 1fr 50px;
    align-items: center;
    gap: 12px;
    animation: slideInRight 0.5s ease-out both;

    .ranking-number {
      width: 24px;
      height: 24px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 12px;
      font-weight: 700;
      color: rgba(255, 255, 255, 0.5);
      background: rgba(255, 255, 255, 0.05);
      border-radius: 6px;

      &.top-three {
        background: linear-gradient(135deg, var(--hof-gold) 0%, var(--hof-gold-bright) 100%);
        color: #1a1a2e;
      }
    }

    .ranking-name {
      font-size: 14px;
      font-weight: 500;
      color: #fff;
    }

    .ranking-bar-wrapper {
      height: 6px;
      background: rgba(255, 255, 255, 0.1);
      border-radius: 3px;
      overflow: hidden;

      .ranking-bar {
        height: 100%;
        background: linear-gradient(90deg, var(--hof-gold) 0%, var(--hof-gold-bright) 100%);
        border-radius: 3px;
        transition: width 1s ease-out;
      }
    }

    .ranking-count {
      font-size: 13px;
      font-weight: 600;
      color: var(--hof-gold);
      text-align: right;
    }
  }
}

@keyframes slideInRight {
  from {
    opacity: 0;
    transform: translateX(20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

// Map Responsive
@media (max-width: 960px) {
  .map-wrapper {
    grid-template-columns: 1fr;
  }

  .map-chart {
    height: 400px;
  }

  .city-ranking {
    order: -1;

    .ranking-list {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: 12px;
    }

    .ranking-item {
      grid-template-columns: 24px 1fr 40px;

      .ranking-bar-wrapper {
        display: none;
      }
    }
  }
}

@media (max-width: 640px) {
  .map-section {
    padding: 40px 16px 60px;
  }

  .map-title-group {
    .map-title {
      font-size: 24px;
    }

    .map-subtitle {
      padding-left: 0;
    }
  }

  .map-chart {
    height: 300px;
  }
}

// Filter Section
.filter-section {
  background: var(--hof-bg);
  padding: 24px;
  border-bottom: 1px solid var(--hof-border);
  position: sticky;
  top: 0;
  z-index: 100;
  backdrop-filter: blur(20px);

  [data-theme="dark"] & {
    background: rgba(var(--vp-c-bg-rgb), 0.8);
  }
}

.filter-container {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.filter-group {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-select {
  width: 140px;

  &.company-select {
    width: 200px;
  }
}

.company-option {
  display: flex;
  align-items: center;
  gap: 8px;

  .company-logo-small {
    width: 20px;
    height: 20px;
    object-fit: contain;
    border-radius: 4px;
  }
}

.search-group {
  display: flex;
  gap: 12px;
}

.search-input {
  width: 240px;
}

.search-btn {
  background: var(--hof-gold);
  border-color: var(--hof-gold);
  color: #1a1a2e;
  font-weight: 600;

  &:hover {
    background: var(--hof-gold-bright);
    border-color: var(--hof-gold-bright);
    box-shadow: 0 4px 15px var(--hof-gold-glow);
  }
}

// Section Common
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--hof-text);
  display: flex;
  align-items: center;
  gap: 12px;

  .title-decoration {
    font-size: 28px;
  }

  .alumni-count {
    font-size: 14px;
    font-weight: 400;
    color: var(--hof-text-3);
    margin-left: 12px;
  }
}

// Featured Section
.featured-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 48px 24px 32px;
}

.featured-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}

.featured-card {
  background: var(--hof-card-bg);
  border: 1px solid var(--hof-card-border);
  border-radius: var(--hof-radius);
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  gap: 16px;
  position: relative;
  overflow: hidden;

  // 金色角标背景
  &::before {
    content: '';
    position: absolute;
    top: 0;
    right: 0;
    width: 80px;
    height: 80px;
    background: linear-gradient(135deg, transparent 50%, rgba(212, 168, 83, 0.1) 50%);
    pointer-events: none;
  }

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.15);
    border-color: var(--hof-gold);
    background: rgba(212, 168, 83, 0.05);
  }

  .featured-avatar {
    position: relative;
    flex-shrink: 0;

    img {
      width: 72px;
      height: 72px;
      border-radius: 50%;
      object-fit: cover;
      border: 3px solid var(--hof-gold);
    }

    .featured-badge {
      position: absolute;
      bottom: -4px;
      left: 50%;
      transform: translateX(-50%);
      background: var(--hof-gold);
      color: #fff;
      font-size: 10px;
      padding: 2px 8px;
      border-radius: 8px;
      font-weight: 600;
    }
  }

  .featured-info {
    flex: 1;
    min-width: 0;

    .featured-name {
      font-size: 18px;
      font-weight: 600;
      color: var(--hof-text);
      margin-bottom: 4px;
    }

    .featured-degree {
      font-size: 13px;
      color: var(--hof-text-3);
      margin-bottom: 8px;
    }

    .featured-company {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      color: var(--hof-gold);
      font-weight: 500;
      margin-bottom: 4px;

      .company-logo-tiny {
        width: 18px;
        height: 18px;
        object-fit: contain;
      }
    }

    .featured-position {
      font-size: 13px;
      color: var(--hof-text-2);
    }
  }
}

// Company Section
.company-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px 48px;
}

.company-grid {
  display: flex;
  gap: 16px;
  overflow-x: auto;
  padding: 8px 0;
  scrollbar-width: thin;

  &::-webkit-scrollbar {
    height: 6px;
  }

  &::-webkit-scrollbar-thumb {
    background: var(--hof-border);
    border-radius: 3px;
  }
}

.company-card {
  flex-shrink: 0;
  width: 160px;
  background: var(--hof-card-bg);
  border: 1px solid var(--hof-card-border);
  border-radius: 12px;
  padding: 20px 16px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(212, 168, 83, 0.3);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
    transform: translateY(-2px);
    background: rgba(212, 168, 83, 0.03);
  }

  .company-logo-wrapper {
    width: 64px;
    height: 64px;
    margin: 0 auto 12px;
    display: flex;
    align-items: center;
    justify-content: center;

    .company-logo {
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
    }

    .company-placeholder {
      width: 64px;
      height: 64px;
      background: var(--hof-gold-soft);
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24px;
      font-weight: 700;
      color: var(--hof-gold);
    }
  }

  .company-name {
    font-size: 14px;
    font-weight: 600;
    color: var(--hof-text);
    margin-bottom: 4px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .company-industry {
    font-size: 12px;
    color: var(--hof-text-3);
  }
}

// Alumni Section
.alumni-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px 64px;
}

.alumni-content {
  min-height: 400px;
}

.alumni-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}

.alumni-card {
  background: var(--hof-card-bg);
  border: 1px solid var(--hof-card-border);
  border-radius: var(--hof-radius);
  padding: 20px;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(212, 168, 83, 0.3);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
    transform: translateY(-2px);
    background: rgba(212, 168, 83, 0.03);
  }

  .card-header {
    display: flex;
    align-items: flex-start;
    gap: 12px;
    margin-bottom: 16px;
    position: relative;

    .alumni-avatar {
      flex-shrink: 0;

      img {
        width: 56px;
        height: 56px;
        border-radius: 50%;
        object-fit: cover;
        border: 2px solid var(--hof-border);
      }
    }

    .alumni-basic {
      flex: 1;
      min-width: 0;

      .alumni-name {
        font-size: 18px;
        font-weight: 600;
        color: var(--hof-text);
        margin-bottom: 6px;
      }

      .alumni-degree {
        display: flex;
        align-items: center;
        gap: 8px;

        .graduation-year {
          font-size: 13px;
          color: var(--hof-text-3);
        }
      }
    }

    .featured-tag {
      position: absolute;
      top: 0;
      right: 0;
    }
  }

  .card-body {
    .info-item {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 14px;
      color: var(--hof-text-2);
      margin-bottom: 8px;

      .el-icon {
        color: var(--hof-text-3);
      }

      &.company-row {
        .company-logo-small {
          width: 20px;
          height: 20px;
          object-fit: contain;
          border-radius: 4px;
        }

        .company-name {
          font-weight: 500;
          color: var(--hof-gold);
        }
      }

      .department {
        color: var(--hof-text-3);
      }

      &.destination {
        margin-top: 12px;
      }
    }
  }

  .card-footer {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px dashed var(--hof-border);

    .education-path {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 6px;
      font-size: 12px;
      color: var(--hof-text-3);

      .edu-item {
        background: var(--hof-gold-soft);
        padding: 2px 8px;
        border-radius: 4px;
      }

      .edu-arrow {
        color: var(--hof-text-3);
      }
    }
  }
}

// Destination Tags
.destination-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;

  &.industry {
    background: rgba(64, 158, 255, 0.15);
    color: #409eff;
  }

  &.academia {
    background: rgba(103, 194, 58, 0.15);
    color: #67c23a;
  }

  &.startup {
    background: rgba(230, 162, 60, 0.15);
    color: #e6a23c;
  }

  &.overseas {
    background: rgba(144, 147, 153, 0.15);
    color: #909399;
  }

  &.other {
    background: var(--hof-bg-soft);
    color: var(--hof-text-3);
  }

  &.small {
    padding: 2px 8px;
    font-size: 11px;
  }
}

// Table View
.alumni-table {
  :deep(.el-table) {
    border-radius: var(--hof-radius);
    overflow: hidden;

    .el-table__row {
      cursor: pointer;

      &:hover > td {
        background: rgba(212, 168, 83, 0.08) !important;
      }

      &.featured-row > td {
        background: var(--hof-gold-soft);
      }
    }
  }

  .table-alumni-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .table-avatar {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      object-fit: cover;
    }

    .table-name-wrap {
      display: flex;
      align-items: center;
      gap: 8px;

      .table-name {
        font-weight: 500;
      }
    }
  }

  .table-company {
    display: flex;
    align-items: center;
    gap: 8px;

    .table-company-logo {
      width: 24px;
      height: 24px;
      object-fit: contain;
    }
  }

  .no-data {
    color: var(--hof-text-3);
  }
}

// Empty State
.empty-state {
  text-align: center;
  padding: 80px 20px;

  .empty-icon {
    font-size: 64px;
    margin-bottom: 16px;
  }

  .empty-text {
    font-size: 18px;
    color: var(--hof-text-2);
    margin-bottom: 8px;
  }

  .empty-hint {
    font-size: 14px;
    color: var(--hof-text-3);
  }
}

// Pagination
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 32px;
  padding: 16px;

  :deep(.el-pagination) {
    .el-pager li,
    .btn-prev,
    .btn-next {
      border-radius: 8px;
      transition: all 0.3s ease;

      &:hover {
        color: var(--hof-gold);
      }

      &.is-active {
        background: var(--hof-gold);
        color: #1a1a2e;
      }
    }
  }
}

// Detail Dialog
.alumni-detail-dialog {
  :deep(.el-dialog__header) {
    background: linear-gradient(135deg, rgba(30, 25, 40, 0.98) 0%, rgba(40, 35, 55, 0.98) 100%);
    padding: 20px 24px;
    margin: 0;
    border-bottom: 1px solid rgba(212, 168, 83, 0.2);

    .el-dialog__title {
      color: #fff;
      font-weight: 600;
    }

    .el-dialog__headerbtn {
      top: 20px;

      .el-dialog__close {
        color: rgba(255, 255, 255, 0.8);

        &:hover {
          color: var(--hof-gold);
        }
      }
    }
  }

  :deep(.el-dialog__body) {
    padding: 0;
  }
}

.detail-content {
  padding: 24px;
}

.detail-header {
  display: flex;
  gap: 20px;
  align-items: center;

  .detail-avatar {
    flex-shrink: 0;

    img {
      width: 100px;
      height: 100px;
      border-radius: 50%;
      object-fit: cover;
      border: 4px solid var(--hof-gold-soft);
      box-shadow: 0 0 20px var(--hof-gold-glow);
    }
  }

  .detail-basic {
    h2 {
      font-size: 28px;
      font-weight: 600;
      color: var(--hof-text);
      margin-bottom: 12px;
    }

    .detail-tags {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      align-items: center;
    }
  }
}

.detail-section {
  margin-top: 24px;

  .section-subtitle {
    font-size: 16px;
    font-weight: 600;
    color: var(--hof-text);
    margin-bottom: 16px;
    display: flex;
    align-items: center;
    gap: 8px;
  }
}

.education-timeline {
  position: relative;
  padding-left: 24px;

  &::before {
    content: '';
    position: absolute;
    left: 7px;
    top: 8px;
    bottom: 8px;
    width: 2px;
    background: var(--hof-border);
  }

  .edu-node {
    position: relative;
    padding: 12px 0;
    padding-left: 24px;

    .edu-marker {
      position: absolute;
      left: -24px;
      top: 16px;
      width: 16px;
      height: 16px;
      border-radius: 50%;
      border: 3px solid;

      &.bachelor {
        border-color: #909399;
        background: #fff;
      }

      &.master {
        border-color: #67c23a;
        background: #fff;
      }

      &.phd {
        border-color: var(--hof-gold);
        background: var(--hof-gold);
      }
    }

    .edu-content {
      strong {
        font-size: 14px;
        color: var(--hof-text);
      }

      p {
        margin: 4px 0 0;
        font-size: 14px;
        color: var(--hof-text-2);
      }

      .edu-detail {
        font-size: 13px;
        color: var(--hof-text-3);
      }
    }
  }
}

.employment-info {
  .company-display {
    display: flex;
    gap: 16px;
    align-items: flex-start;
    background: var(--hof-bg-soft);
    padding: 16px;
    border-radius: 12px;

    .detail-company-logo {
      width: 60px;
      height: 60px;
      object-fit: contain;
      border-radius: 8px;
      background: #fff;
      padding: 8px;
    }

    .company-detail {
      flex: 1;

      h4 {
        font-size: 18px;
        font-weight: 600;
        color: var(--hof-gold);
        margin-bottom: 8px;
      }

      p {
        font-size: 14px;
        color: var(--hof-text-2);
        margin: 4px 0;

        &.location {
          display: flex;
          align-items: center;
          gap: 4px;
          color: var(--hof-text-3);
        }

        &.join-year {
          font-size: 13px;
          color: var(--hof-text-3);
        }
      }
    }
  }
}

.achievements-text {
  background: var(--hof-gold-soft);
  padding: 16px;
  border-radius: 8px;
  border-left: 4px solid var(--hof-gold);
  font-size: 14px;
  color: var(--hof-text-2);
  line-height: 1.6;
}

.story-content {
  background: var(--hof-bg-soft);
  padding: 16px;
  border-radius: 8px;
  font-size: 14px;
  color: var(--hof-text-2);
  line-height: 1.8;
  white-space: pre-wrap;
}

.contact-section {
  .contact-links {
    display: flex;
    gap: 16px;
    flex-wrap: wrap;

    .contact-link {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 8px 16px;
      background: var(--hof-bg-soft);
      border-radius: 8px;
      color: var(--hof-text-2);
      text-decoration: none;
      font-size: 14px;
      transition: all 0.3s ease;

      &:hover {
        background: var(--hof-gold-soft);
        color: var(--hof-gold);
      }
    }
  }
}

// ================== Claim Action Styles ==================

// Claim Action in Detail Dialog
.claim-action-section {
  margin-top: 16px;

  .claimed-by-me {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    background: rgba(103, 194, 58, 0.1);
    border-radius: 8px;
    color: #67c23a;
    font-size: 14px;
    font-weight: 500;
  }

  .claimed-by-other {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    background: rgba(144, 147, 153, 0.1);
    border-radius: 8px;
    color: #909399;
    font-size: 14px;
  }

  .can-claim {
    text-align: center;
    padding: 16px;
    background: var(--hof-gold-soft);
    border-radius: 12px;
    border: 1px dashed rgba(212, 168, 83, 0.3);

    .claim-hint {
      font-size: 14px;
      color: var(--hof-text-2);
      margin-bottom: 12px;
    }
  }
}

// Claim Search Dialog
.claim-search-dialog {
  :deep(.el-dialog__header) {
    background: linear-gradient(135deg, rgba(30, 25, 40, 0.98) 0%, rgba(40, 35, 55, 0.98) 100%);
    padding: 16px 20px;
    margin: 0;
    border-bottom: 1px solid rgba(212, 168, 83, 0.2);

    .el-dialog__title {
      color: #fff;
      font-weight: 600;
    }

    .el-dialog__headerbtn .el-dialog__close {
      color: rgba(255, 255, 255, 0.8);

      &:hover {
        color: var(--hof-gold);
      }
    }
  }
}

.claim-search-content {
  .claim-search-hint {
    font-size: 14px;
    color: var(--hof-text-2);
    margin-bottom: 20px;
    line-height: 1.6;
  }

  .claim-search-form {
    display: flex;
    gap: 12px;
    margin-bottom: 24px;

    .search-name-input {
      flex: 1;
    }

    .search-year-select {
      width: 140px;
    }
  }

  .unclaimed-list {
    min-height: 200px;
    max-height: 400px;
    overflow-y: auto;

    .no-results {
      text-align: center;
      padding: 40px 20px;
      color: var(--hof-text-3);

      p {
        margin: 8px 0;
      }

      .hint {
        font-size: 13px;
      }
    }

    .unclaimed-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 16px;
      border: 1px solid var(--hof-border);
      border-radius: 12px;
      margin-bottom: 12px;
      transition: all 0.3s ease;

      &:hover {
        border-color: rgba(212, 168, 83, 0.3);
        background: var(--hof-gold-soft);
      }

      .unclaimed-info {
        display: flex;
        align-items: center;
        gap: 12px;

        .unclaimed-avatar {
          width: 48px;
          height: 48px;
          border-radius: 50%;
          object-fit: cover;
          border: 2px solid var(--hof-border);
        }

        .unclaimed-detail {
          h4 {
            font-size: 15px;
            font-weight: 600;
            color: var(--hof-text);
            margin: 0 0 4px;
          }

          p {
            font-size: 13px;
            color: var(--hof-text-2);
            margin: 0;
          }

          .unclaimed-company {
            color: var(--hof-gold);
            font-weight: 500;
          }
        }
      }
    }
  }
}

// Responsive
@media (max-width: 960px) {
  .hero-section {
    min-height: 90vh;
    padding: 60px 20px 80px;
  }

  .hero-stats {
    flex-wrap: wrap;
    justify-content: center;
    gap: 16px;
  }

  .stat-card {
    min-width: 120px;
    padding: 20px 24px;

    .stat-value .stat-number {
      font-size: 32px;
    }
  }

  .scroll-indicator {
    display: none;
  }
}

@media (max-width: 768px) {
  .hero-section {
    min-height: auto;
    padding: 48px 16px 60px;
  }

  .trophy-wrapper {
    margin-bottom: 24px;

    .trophy-icon {
      width: 72px;
      height: 72px;
    }

    .trophy-glow {
      inset: -20px;
    }
  }

  .title-group {
    margin-bottom: 36px;

    .hero-title {
      font-size: 42px;
    }

    .hero-subtitle {
      font-size: 14px;
    }
  }

  .hero-stats {
    gap: 12px;
  }

  .stat-card {
    min-width: 100px;
    padding: 16px 20px;

    .stat-icon {
      font-size: 22px;
      margin-bottom: 8px;
    }

    .stat-value .stat-number {
      font-size: 28px;
    }

    .stat-label {
      font-size: 11px;
    }
  }

  .claimed-banner,
  .claim-cta {
    padding: 12px 20px;
    font-size: 14px;
  }

  .hero-actions {
    display: none;
  }

  .my-claim-section-mobile {
    display: block;
  }

  .filter-container {
    flex-direction: column;
  }

  .filter-group {
    width: 100%;

    .filter-select {
      flex: 1;
      min-width: 120px;

      &.company-select {
        width: 100%;
      }
    }
  }

  .search-group {
    width: 100%;

    .search-input {
      flex: 1;
    }
  }

  .alumni-grid {
    grid-template-columns: 1fr;
  }

  .featured-grid {
    grid-template-columns: 1fr;
  }

  .detail-header {
    flex-direction: column;
    text-align: center;
  }

  .claim-search-form {
    flex-direction: column;

    .search-year-select {
      width: 100%;
    }
  }
}

@media (max-width: 480px) {
  .hero-stats {
    flex-direction: column;
    width: 100%;
  }

  .stat-card {
    width: 100%;
    flex-direction: row;
    justify-content: flex-start;
    gap: 16px;
    padding: 16px 20px;

    .stat-icon {
      margin-bottom: 0;
    }

    .stat-value {
      margin-bottom: 0;
    }

    .stat-decoration {
      display: none;
    }
  }
}
</style>

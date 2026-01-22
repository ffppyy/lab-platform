<template>
  <div class="hall-of-fame-page">
    <!-- Hero Section - pengzhanbo.cn Style -->
    <section class="hero-section">
      <div class="hero-grid-bg"></div>
      <div class="hero-content">
        <div class="hero-badge">
          <span class="badge-icon">🏆</span>
          <span class="badge-text">Hall of Fame</span>
        </div>
        <h1 class="hero-title">名人堂</h1>
        <p class="hero-subtitle">记录实验室杰出校友的成长轨迹与荣耀时刻</p>

        <!-- Stats Cards -->
        <div class="hero-stats" v-if="statistics">
          <div class="stat-card" v-for="(stat, index) in heroStats" :key="index">
            <span class="stat-icon">{{ stat.icon }}</span>
            <div class="stat-info">
              <span class="stat-value">{{ stat.value }}<small>{{ stat.suffix }}</small></span>
              <span class="stat-label">{{ stat.label }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- My Claim Banner -->
    <section class="claim-banner" v-if="currentUserId">
      <div v-if="myClaimedAlumni" class="claimed-card" @click="viewDetail(myClaimedAlumni)">
        <div class="claimed-badge">🎖️ 我的名人堂</div>
        <img :src="myClaimedAlumni.avatar || getDefaultAvatar(myClaimedAlumni.gender)" class="claimed-avatar" />
        <div class="claimed-info">
          <span class="claimed-name">{{ myClaimedAlumni.name }}</span>
          <span class="claimed-detail">{{ getDegreeLabel(myClaimedAlumni.highestDegree) }} · {{ myClaimedAlumni.graduationYear }}届</span>
        </div>
        <el-button size="small" type="danger" plain @click.stop="handleCancelClaim">取消认领</el-button>
      </div>
      <div v-else class="claim-prompt" @click="openClaimDialog">
        <span class="prompt-icon">🔍</span>
        <span class="prompt-text">认领我的名人堂记录</span>
        <el-icon class="prompt-arrow"><ArrowRight /></el-icon>
      </div>
    </section>

    <!-- Alumni Distribution Map -->
    <section class="map-section" v-if="!hasActiveFilters">
      <div class="section-header">
        <h2 class="section-title">
          <span class="title-icon">🌏</span>
          校友足迹
        </h2>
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
          <h3 class="ranking-title">🏙️ 热门城市</h3>
          <div class="ranking-list">
            <div
              v-for="(city, index) in topCities"
              :key="city.name"
              class="ranking-item"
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

// Map Legend - Using turquoise brand color
const mapLegend = [
  { label: '1-5人', color: 'rgba(80, 134, 161, 0.3)' },
  { label: '6-15人', color: 'rgba(80, 134, 161, 0.5)' },
  { label: '16-30人', color: 'rgba(80, 134, 161, 0.7)' },
  { label: '30人以上', color: 'rgba(80, 134, 161, 1)' }
]

// Top Cities computed（显示短名称）
const topCities = computed(() => {
  if (!locationData.value || locationData.value.length === 0) {
    // Demo data when no real data
    return [
      { name: '北京', value: 42, percentage: 100 },
      { name: '上海', value: 35, percentage: 83 },
      { name: '广东', value: 28, percentage: 67 },
      { name: '浙江', value: 18, percentage: 43 },
      { name: '江苏', value: 12, percentage: 29 }
    ]
  }
  // 聚合数据
  const aggregated = aggregateLocationData(locationData.value)
  const sorted = [...aggregated].sort((a, b) => b.value - a.value).slice(0, 5)
  const max = sorted[0]?.value || 1
  return sorted.map(item => ({
    name: getShortLocationName(item.name), // 使用短名称显示
    value: item.value,
    percentage: Math.round((item.value / max) * 100)
  }))
})

// China map GeoJSON URLs (多个备用源)
const CHINA_MAP_URLS = [
  'https://fastly.jsdelivr.net/gh/apache/echarts-website@asf-site/examples/data/asset/geo/china.json',
  'https://cdn.jsdelivr.net/gh/apache/echarts-website@asf-site/examples/data/asset/geo/china.json',
  '/china-map.json' // 本地备用
]

// 尝试从多个源获取地图数据
const fetchMapData = async () => {
  for (const url of CHINA_MAP_URLS) {
    try {
      const response = await fetch(url)
      if (response.ok) {
        return await response.json()
      }
    } catch (e) {
      console.warn(`地图源 ${url} 加载失败，尝试下一个...`)
    }
  }
  throw new Error('所有地图源都无法访问')
}

// Initialize ECharts Map
const initMap = async () => {
  if (!mapChartRef.value) return

  mapLoading.value = true

  try {
    // Fetch China map GeoJSON
    const chinaGeoJSON = await fetchMapData()

    // Register map
    echarts.registerMap('china', chinaGeoJSON)

    // Initialize chart
    mapChart = echarts.init(mapChartRef.value)

    // 先获取真实数据，如果没有则使用备用数据
    await fetchLocationStatistics()

    // 如果没有真实数据，使用备用数据
    if (locationData.value.length === 0) {
      locationData.value = generateDemoLocationData()
    }

    // 聚合同省份的数据
    const aggregatedData = aggregateLocationData(locationData.value)

    // Set chart options - Light theme with turquoise brand color
    const option = {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(255, 255, 255, 0.95)',
        borderColor: 'rgba(80, 134, 161, 0.3)',
        borderWidth: 1,
        padding: [12, 16],
        textStyle: {
          color: '#3c3c43',
          fontSize: 13
        },
        extraCssText: 'box-shadow: 0 4px 20px rgba(0,0,0,0.1);',
        formatter: (params) => {
          if (params.data && params.data.value) {
            return `<div style="font-weight: 600; margin-bottom: 4px; color: #5086a1;">${params.name}</div>
                    <div>校友人数: <span style="color: #5086a1; font-weight: 600;">${params.data.value}</span> 位</div>`
          }
          return `<div style="color: #666;">${params.name}</div><div style="color: #999;">暂无数据</div>`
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
          areaColor: '#f0f5f7',
          borderColor: '#c2c2c4',
          borderWidth: 1,
          shadowColor: 'rgba(0, 0, 0, 0.05)',
          shadowBlur: 5
        },
        emphasis: {
          label: {
            show: true,
            color: '#3c3c43',
            fontSize: 12
          },
          itemStyle: {
            areaColor: 'rgba(80, 134, 161, 0.2)',
            borderColor: '#5086a1',
            borderWidth: 2
          }
        },
        select: {
          label: {
            show: true,
            color: '#5086a1'
          },
          itemStyle: {
            areaColor: 'rgba(80, 134, 161, 0.3)'
          }
        }
      },
      visualMap: {
        show: false,
        min: 0,
        max: 50,
        inRange: {
          color: ['#e8f4f8', '#b8dce8', '#8cccd5', '#6aa1b7', '#5086a1']
        }
      },
      series: [
        {
          name: '校友分布',
          type: 'map',
          map: 'china',
          geoIndex: 0,
          data: aggregatedData
        },
        {
          name: '校友热点',
          type: 'effectScatter',
          coordinateSystem: 'geo',
          data: aggregatedData.filter(d => d.value > 5).map(d => ({
            name: d.name,
            value: [...(getProvinceCoord(d.name) || [0, 0]), d.value]
          })),
          symbolSize: (val) => Math.min(Math.max(val[2] * 1.2, 6), 24),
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
            color: '#5086a1',
            shadowBlur: 8,
            shadowColor: 'rgba(80, 134, 161, 0.4)'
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

// Province coordinates for scatter effect (省会城市坐标)
const getProvinceCoord = (provinceName) => {
  const coords = {
    '北京': [116.46, 39.92],
    '上海': [121.48, 31.22],
    '天津': [117.2, 39.13],
    '重庆': [106.54, 29.59],
    '广东': [113.23, 23.16],   // 广州
    '浙江': [120.19, 30.26],   // 杭州
    '江苏': [118.78, 32.04],   // 南京
    '四川': [104.06, 30.67],   // 成都
    '湖北': [114.31, 30.52],   // 武汉
    '陕西': [108.95, 34.27],   // 西安
    '山东': [117.0, 36.65],    // 济南
    '福建': [119.3, 26.08],    // 福州
    '湖南': [112.94, 28.23],   // 长沙
    '河南': [113.65, 34.76],   // 郑州
    '安徽': [117.27, 31.86],   // 合肥
    '辽宁': [123.43, 41.8],    // 沈阳
    '江西': [115.89, 28.68],   // 南昌
    '河北': [114.48, 38.03],   // 石家庄
    '云南': [102.73, 25.04],   // 昆明
    '海南': [110.35, 20.02],   // 海口
    '贵州': [106.71, 26.57],   // 贵阳
    '山西': [112.55, 37.87],   // 太原
    '广西': [108.33, 22.84],   // 南宁
    '甘肃': [103.73, 36.03],   // 兰州
    '吉林': [125.35, 43.88],   // 长春
    '黑龙江': [126.63, 45.75], // 哈尔滨
    '内蒙古': [111.65, 40.82], // 呼和浩特
    '新疆': [87.68, 43.77],    // 乌鲁木齐
    '西藏': [91.11, 29.97],    // 拉萨
    '宁夏': [106.27, 38.47],   // 银川
    '青海': [101.74, 36.56],   // 西宁
    '台湾': [121.5, 25.05],    // 台北
    '香港': [114.17, 22.28],
    '澳门': [113.55, 22.2]
  }
  return coords[provinceName]
}

// Generate demo location data (备用数据)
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

// 聚合同名称的地点数据
const aggregateLocationData = (data) => {
  const aggregated = {}
  for (const item of data) {
    if (aggregated[item.name]) {
      aggregated[item.name] += item.value
    } else {
      aggregated[item.name] = item.value
    }
  }
  return Object.entries(aggregated).map(([name, value]) => ({ name, value }))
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

// 获取按地点统计数据（用于地图展示）
const fetchLocationStatistics = async () => {
  try {
    const res = await alumniAPI.getLocationStatistics()
    if (res.code === 200 && res.data && res.data.length > 0) {
      // 转换API返回的数据格式为地图需要的格式
      // API返回: { location: '北京', count: 42 }
      // 地图需要: { name: '北京', value: 42 }
      locationData.value = res.data.map(item => ({
        name: normalizeLocationName(item.location),
        value: item.count
      }))
    }
  } catch (error) {
    console.error('获取地点统计失败:', error)
  }
}

// 标准化地点名称（将城市名映射到ECharts地图需要的完整省份名）
const normalizeLocationName = (location) => {
  if (!location) return ''

  // ECharts地图需要的完整省份名称映射
  const fullProvinceMap = {
    // 直辖市
    '北京': '北京市', '上海': '上海市', '天津': '天津市', '重庆': '重庆市',
    // 城市到省份映射
    '广州': '广东省', '深圳': '广东省', '东莞': '广东省', '佛山': '广东省', '珠海': '广东省', '广东': '广东省',
    '杭州': '浙江省', '宁波': '浙江省', '温州': '浙江省', '浙江': '浙江省',
    '南京': '江苏省', '苏州': '江苏省', '无锡': '江苏省', '常州': '江苏省', '江苏': '江苏省',
    '成都': '四川省', '四川': '四川省',
    '武汉': '湖北省', '湖北': '湖北省',
    '西安': '陕西省', '陕西': '陕西省',
    '长沙': '湖南省', '湖南': '湖南省',
    '郑州': '河南省', '河南': '河南省',
    '济南': '山东省', '青岛': '山东省', '山东': '山东省',
    '福州': '福建省', '厦门': '福建省', '福建': '福建省',
    '合肥': '安徽省', '安徽': '安徽省',
    '南昌': '江西省', '江西': '江西省',
    '昆明': '云南省', '云南': '云南省',
    '大连': '辽宁省', '沈阳': '辽宁省', '辽宁': '辽宁省',
    '哈尔滨': '黑龙江省', '黑龙江': '黑龙江省',
    '长春': '吉林省', '吉林': '吉林省',
    '石家庄': '河北省', '河北': '河北省',
    '太原': '山西省', '山西': '山西省',
    '南宁': '广西壮族自治区', '广西': '广西壮族自治区',
    '海口': '海南省', '三亚': '海南省', '海南': '海南省',
    '贵阳': '贵州省', '贵州': '贵州省',
    '兰州': '甘肃省', '甘肃': '甘肃省',
    '银川': '宁夏回族自治区', '宁夏': '宁夏回族自治区',
    '西宁': '青海省', '青海': '青海省',
    '乌鲁木齐': '新疆维吾尔自治区', '新疆': '新疆维吾尔自治区',
    '拉萨': '西藏自治区', '西藏': '西藏自治区',
    '呼和浩特': '内蒙古自治区', '内蒙古': '内蒙古自治区',
    '台北': '台湾省', '台湾': '台湾省',
    '香港': '香港特别行政区',
    '澳门': '澳门特别行政区'
  }

  // 查找匹配的省份
  for (const [key, province] of Object.entries(fullProvinceMap)) {
    if (location.includes(key)) return province
  }

  // 如果已经是完整省份名，直接返回
  if (location.includes('省') || location.includes('市') || location.includes('自治区') || location.includes('特别行政区')) {
    return location
  }

  // 海外或无法识别的地点，返回原值（不在地图上显示）
  return location
}

// 获取用于热门城市显示的短名称
const getShortLocationName = (fullName) => {
  const shortMap = {
    '北京市': '北京', '上海市': '上海', '天津市': '天津', '重庆市': '重庆',
    '广东省': '广东', '浙江省': '浙江', '江苏省': '江苏', '四川省': '四川',
    '湖北省': '湖北', '陕西省': '陕西', '湖南省': '湖南', '河南省': '河南',
    '山东省': '山东', '福建省': '福建', '安徽省': '安徽', '江西省': '江西',
    '云南省': '云南', '辽宁省': '辽宁', '黑龙江省': '黑龙江', '吉林省': '吉林',
    '河北省': '河北', '山西省': '山西', '海南省': '海南', '贵州省': '贵州',
    '甘肃省': '甘肃', '青海省': '青海', '台湾省': '台湾',
    '广西壮族自治区': '广西', '宁夏回族自治区': '宁夏',
    '新疆维吾尔自治区': '新疆', '西藏自治区': '西藏',
    '内蒙古自治区': '内蒙古', '香港特别行政区': '香港', '澳门特别行政区': '澳门'
  }
  return shortMap[fullName] || fullName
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
 * Hall of Fame Page - Plume Light Theme
 * Design: Clean, modern with grid background
 */

.hall-of-fame-page {
  --hof-brand: var(--vp-c-brand-1);
  --hof-brand-soft: var(--vp-c-brand-soft);
  --hof-bg: var(--vp-c-bg);
  --hof-bg-soft: var(--vp-c-bg-soft);
  --hof-bg-alt: var(--vp-c-bg-alt);
  --hof-text: var(--vp-c-text-1);
  --hof-text-2: var(--vp-c-text-2);
  --hof-text-3: var(--vp-c-text-3);
  --hof-border: var(--vp-c-border);
  --hof-divider: var(--vp-c-divider);
  --hof-shadow: var(--vp-shadow-2);
  --hof-radius: 12px;
  --hof-card-bg: var(--vp-c-bg-elv);
  --hof-card-border: var(--vp-c-border);

  position: relative;
  min-height: 100vh;
  background: var(--hof-bg);
}

// ============================================
// HERO SECTION - pengzhanbo.cn Style
// ============================================
.hero-section {
  position: relative;
  padding: 48px 40px;
  margin-bottom: 32px;
  border-radius: var(--hof-radius);
  background: linear-gradient(135deg,
    rgba(80, 134, 161, 0.08) 0%,
    rgba(80, 134, 161, 0.03) 50%,
    rgba(80, 134, 161, 0.06) 100%
  );
  border: 1px solid var(--hof-divider);
  overflow: hidden;
}

// Grid Background Pattern
.hero-grid-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image:
    linear-gradient(90deg, rgba(80, 134, 161, 0.08) 1px, transparent 1px),
    linear-gradient(rgba(80, 134, 161, 0.08) 1px, transparent 1px);
  background-size: 24px 24px;
  pointer-events: none;
  opacity: 0.6;
}

[data-theme="dark"] .hero-grid-bg {
  background-image:
    linear-gradient(90deg, rgba(80, 134, 161, 0.15) 1px, transparent 1px),
    linear-gradient(rgba(80, 134, 161, 0.15) 1px, transparent 1px);
  opacity: 0.4;
}

.hero-content {
  position: relative;
  z-index: 1;
  text-align: center;
}

// Badge
.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 16px;
  background: var(--hof-brand-soft);
  border: 1px solid rgba(80, 134, 161, 0.2);
  border-radius: 20px;
  margin-bottom: 16px;

  .badge-icon {
    font-size: 16px;
  }

  .badge-text {
    font-size: 12px;
    font-weight: 600;
    color: var(--hof-brand);
    text-transform: uppercase;
    letter-spacing: 1px;
  }
}

// Title
.hero-title {
  font-size: 36px;
  font-weight: 700;
  color: var(--hof-text);
  margin: 0 0 12px;
  letter-spacing: 2px;
}

.hero-subtitle {
  font-size: 15px;
  color: var(--hof-text-2);
  margin: 0 0 32px;
  max-width: 400px;
  margin-left: auto;
  margin-right: auto;
  line-height: 1.6;
}

// Stats Cards
.hero-stats {
  display: flex;
  justify-content: center;
  gap: 24px;
  flex-wrap: wrap;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 24px;
  background: var(--hof-card-bg);
  border: 1px solid var(--hof-card-border);
  border-radius: 12px;
  min-width: 140px;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(80, 134, 161, 0.15);
    border-color: rgba(80, 134, 161, 0.3);
  }

  .stat-icon {
    font-size: 28px;
    line-height: 1;
  }

  .stat-info {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
  }

  .stat-value {
    font-size: 24px;
    font-weight: 700;
    color: var(--hof-brand);
    line-height: 1.2;

    small {
      font-size: 14px;
      font-weight: 500;
      margin-left: 2px;
    }
  }

  .stat-label {
    font-size: 13px;
    color: var(--hof-text-3);
    margin-top: 2px;
  }
}

// Responsive
@media (max-width: 768px) {
  .hero-section {
    padding: 32px 20px;
    margin: 0 -16px 24px;
    border-radius: 0;
    border-left: none;
    border-right: none;
  }

  .hero-title {
    font-size: 28px;
  }

  .hero-subtitle {
    font-size: 14px;
    margin-bottom: 24px;
  }

  .hero-stats {
    gap: 12px;
  }

  .stat-card {
    padding: 12px 16px;
    min-width: auto;
    flex: 1;
    max-width: 160px;

    .stat-icon {
      font-size: 22px;
    }

    .stat-value {
      font-size: 20px;
    }

    .stat-label {
      font-size: 12px;
    }
  }
}

// ============================================
// CLAIM BANNER
// ============================================
.claim-banner {
  position: relative;
  z-index: 1;
  margin-bottom: 32px;

  .claimed-card {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 16px 24px;
    background: var(--hof-bg-soft);
    border: 1px solid var(--hof-divider);
    border-radius: var(--hof-radius);
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      border-color: var(--hof-brand);
      box-shadow: var(--hof-shadow);
    }

    .claimed-badge {
      font-size: 12px;
      font-weight: 600;
      color: var(--hof-brand);
    }

    .claimed-avatar {
      width: 48px;
      height: 48px;
      border-radius: 50%;
      border: 2px solid var(--hof-brand);
      object-fit: cover;
    }

    .claimed-info {
      flex: 1;

      .claimed-name {
        display: block;
        font-size: 16px;
        font-weight: 600;
        color: var(--hof-text);
      }

      .claimed-detail {
        font-size: 13px;
        color: var(--hof-text-3);
      }
    }
  }

  .claim-prompt {
    display: inline-flex;
    align-items: center;
    gap: 12px;
    padding: 12px 20px;
    background: var(--hof-brand-soft);
    border: 1px dashed var(--hof-brand);
    border-radius: var(--hof-radius);
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      background: var(--hof-bg-soft);
    }

    .prompt-icon {
      font-size: 20px;
    }

    .prompt-text {
      font-size: 14px;
      font-weight: 500;
      color: var(--hof-brand);
    }

    .prompt-arrow {
      color: var(--hof-brand);
    }
  }
}

// ============================================
// MAP SECTION - Alumni Distribution (Light Theme)
// ============================================
.map-section {
  position: relative;
  z-index: 1;
  background: var(--hof-bg-soft);
  border-radius: var(--hof-radius);
  padding: 32px;
  margin-bottom: 32px;
  border: 1px solid var(--hof-divider);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 20px;
  font-weight: 600;
  color: var(--hof-text);
  margin: 0;

  .title-icon {
    font-size: 24px;
  }

  .title-decoration {
    font-size: 24px;
  }

  .alumni-count {
    font-size: 14px;
    font-weight: 400;
    color: var(--hof-text-3);
    margin-left: 8px;
  }
}

.map-legend {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;

  .legend-item {
    display: flex;
    align-items: center;
    gap: 6px;

    .legend-dot {
      width: 12px;
      height: 12px;
      border-radius: 3px;
      border: 1px solid var(--hof-divider);
    }

    .legend-label {
      font-size: 12px;
      color: var(--hof-text-3);
    }
  }
}

.map-wrapper {
  display: grid;
  grid-template-columns: 1fr 260px;
  gap: 24px;
  align-items: start;
}

.map-chart {
  width: 100%;
  height: 450px;
  background: var(--hof-bg);
  border-radius: var(--hof-radius);
  border: 1px solid var(--hof-divider);
  overflow: hidden;
}

// City Ranking Panel (Light Theme)
.city-ranking {
  background: var(--hof-bg);
  border: 1px solid var(--hof-divider);
  border-radius: var(--hof-radius);
  padding: 20px;

  .ranking-title {
    font-size: 15px;
    font-weight: 600;
    color: var(--hof-text);
    margin: 0 0 16px;
    padding-bottom: 12px;
    border-bottom: 1px solid var(--hof-divider);
  }

  .ranking-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .ranking-item {
    display: grid;
    grid-template-columns: 24px 56px 1fr 44px;
    align-items: center;
    gap: 10px;

    .ranking-number {
      width: 22px;
      height: 22px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 11px;
      font-weight: 700;
      color: var(--hof-text-3);
      background: var(--hof-bg-soft);
      border-radius: 6px;

      &.top-three {
        background: var(--hof-brand);
        color: #fff;
      }
    }

    .ranking-name {
      font-size: 13px;
      font-weight: 500;
      color: var(--hof-text);
    }

    .ranking-bar-wrapper {
      height: 6px;
      background: var(--hof-bg-soft);
      border-radius: 3px;
      overflow: hidden;

      .ranking-bar {
        height: 100%;
        background: var(--hof-brand);
        border-radius: 3px;
        transition: width 1s ease-out;
      }
    }

    .ranking-count {
      font-size: 12px;
      font-weight: 600;
      color: var(--hof-brand);
      text-align: right;
    }
  }
}

// Map Responsive
@media (max-width: 960px) {
  .map-wrapper {
    grid-template-columns: 1fr;
  }

  .map-chart {
    height: 380px;
  }

  .city-ranking {
    order: -1;

    .ranking-list {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
      gap: 10px;
    }

    .ranking-item {
      grid-template-columns: 22px 1fr 40px;

      .ranking-bar-wrapper {
        display: none;
      }
    }
  }
}

@media (max-width: 640px) {
  .map-section {
    padding: 20px 16px;
    margin: 0 -16px 24px;
    border-radius: 0;
    border-left: none;
    border-right: none;
  }

  .map-chart {
    height: 280px;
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
  background: var(--hof-brand);
  border-color: var(--hof-brand);
  color: #fff;
  font-weight: 500;

  &:hover {
    background: var(--vp-c-brand-2);
    border-color: var(--vp-c-brand-2);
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
    background: linear-gradient(135deg, transparent 50%, rgba(80, 134, 161, 0.1) 50%);
    pointer-events: none;
  }

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.15);
    border-color: var(--hof-brand);
    background: rgba(80, 134, 161, 0.05);
  }

  .featured-avatar {
    position: relative;
    flex-shrink: 0;

    img {
      width: 72px;
      height: 72px;
      border-radius: 50%;
      object-fit: cover;
      border: 3px solid var(--hof-brand);
    }

    .featured-badge {
      position: absolute;
      bottom: -4px;
      left: 50%;
      transform: translateX(-50%);
      background: var(--hof-brand);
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
      color: var(--hof-brand);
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
    border-color: rgba(80, 134, 161, 0.3);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
    transform: translateY(-2px);
    background: rgba(80, 134, 161, 0.03);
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
      background: var(--hof-brand-soft);
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24px;
      font-weight: 700;
      color: var(--hof-brand);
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
    border-color: rgba(80, 134, 161, 0.3);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
    transform: translateY(-2px);
    background: rgba(80, 134, 161, 0.03);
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
          color: var(--hof-brand);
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
        background: var(--hof-brand-soft);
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
        background: rgba(80, 134, 161, 0.08) !important;
      }

      &.featured-row > td {
        background: var(--hof-brand-soft);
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
      transition: all 0.2s ease;

      &:hover {
        color: var(--hof-brand);
      }

      &.is-active {
        background: var(--hof-brand);
        color: #fff;
      }
    }
  }
}

// Detail Dialog (Light Theme)
.alumni-detail-dialog {
  :deep(.el-dialog__header) {
    background: var(--hof-bg-soft);
    padding: 20px 24px;
    margin: 0;
    border-bottom: 1px solid var(--hof-divider);

    .el-dialog__title {
      color: var(--hof-text);
      font-weight: 600;
    }

    .el-dialog__headerbtn {
      top: 20px;

      .el-dialog__close {
        color: var(--hof-text-3);

        &:hover {
          color: var(--hof-brand);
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
      border: 4px solid var(--hof-brand-soft);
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
        border-color: var(--hof-brand);
        background: var(--hof-brand);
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
        color: var(--hof-brand);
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
  background: var(--hof-brand-soft);
  padding: 16px;
  border-radius: 8px;
  border-left: 4px solid var(--hof-brand);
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
        background: var(--hof-brand-soft);
        color: var(--hof-brand);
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
    background: var(--hof-brand-soft);
    border-radius: 12px;
    border: 1px dashed rgba(80, 134, 161, 0.3);

    .claim-hint {
      font-size: 14px;
      color: var(--hof-text-2);
      margin-bottom: 12px;
    }
  }
}

// Claim Search Dialog (Light Theme)
.claim-search-dialog {
  :deep(.el-dialog__header) {
    background: var(--hof-bg-soft);
    padding: 16px 20px;
    margin: 0;
    border-bottom: 1px solid var(--hof-divider);

    .el-dialog__title {
      color: var(--hof-text);
      font-weight: 600;
    }

    .el-dialog__headerbtn .el-dialog__close {
      color: var(--hof-text-3);

      &:hover {
        color: var(--hof-brand);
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
        border-color: rgba(80, 134, 161, 0.3);
        background: var(--hof-brand-soft);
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
            color: var(--hof-brand);
            font-weight: 500;
          }
        }
      }
    }
  }
}

// Responsive
@media (max-width: 768px) {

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
    align-items: center;
  }

  .stat-card {
    width: 100%;
    max-width: 200px;
    justify-content: center;
  }
}
</style>

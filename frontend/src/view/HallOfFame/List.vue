<script setup lang="ts">
/**
 * Hall of Fame - 名人堂
 * 保留原有功能，适配新模板风格
 */
import { ref, computed, onMounted, onUnmounted, nextTick, shallowRef } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Grid, List, Location, ArrowRight, Briefcase, Message, Link as LinkIcon, Monitor, Check, Close, User, OfficeBuilding, Clock } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { alumniAPI } from '@/api/Alumni'
import { useUserStore } from '@/stores/User'
import type {
  Alumni,
  Company,
  AlumniStatistics,
  LocationStatistics,
  AlumniQueryParams,
  ClaimStatus
} from '@/types/Alumni'

const userStore = useUserStore()

// Hero 背景图
const heroImage = 'https://4kwallpapers.com/images/walls/thumbs_2t/1455.jpg'

// Map related
const mapChartRef = ref<HTMLDivElement | null>(null)
const mapChart = shallowRef<echarts.ECharts | null>(null)
const locationData = ref<{ name: string; value: number }[]>([])
const mapLoading = ref(false)

// Data
const loading = ref(false)
const alumniList = ref<Alumni[]>([])
const featuredAlumni = ref<Alumni[]>([])
const famousCompanies = ref<Company[]>([])
const companies = ref<Company[]>([])
const graduationYears = ref<number[]>([])
const statistics = ref<AlumniStatistics | null>(null)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)
const viewMode = ref<'grid' | 'list'>('grid')

// Detail dialog
const showDetailDialog = ref(false)
const detailLoading = ref(false)
const currentAlumni = ref<Alumni | null>(null)
const claimStatus = ref<ClaimStatus | null>(null)

// Claim related
const myClaimedAlumni = ref<Alumni | null>(null)
const showClaimDialog = ref(false)
const unclaimedAlumni = ref<Alumni[]>([])
const claimSearchName = ref('')
const claimSearchYear = ref<number | null>(null)
const searchingUnclaimed = ref(false)
const claiming = ref(false)

const filters = ref({
  graduationYear: null as number | null,
  destinationType: null as string | null,
  companyId: null as number | null,
  highestDegree: null as string | null,
  keyword: ''
})

// Computed
const currentUserId = computed(() => userStore.userInfo?.id)

const hasActiveFilters = computed(() => {
  return filters.value.graduationYear ||
         filters.value.destinationType ||
         filters.value.companyId ||
         filters.value.highestDegree ||
         filters.value.keyword
})

// Hero Stats
const heroStats = computed(() => [
  { icon: '👨‍🎓', value: statistics.value?.totalCount || total.value || 0, suffix: '位', label: '杰出校友' },
  { icon: '🏢', value: (statistics.value?.byCompany || famousCompanies.value).length, suffix: '家', label: '顶尖企业' },
  { icon: '📅', value: graduationYears.value.length || (statistics.value?.byYear || []).length, suffix: '届', label: '薪火相传' }
])

// Map Legend
const mapLegend = [
  { label: '1-5人', color: 'rgba(83, 157, 253, 0.3)' },
  { label: '6-15人', color: 'rgba(83, 157, 253, 0.5)' },
  { label: '16-30人', color: 'rgba(83, 157, 253, 0.7)' },
  { label: '30人以上', color: 'rgba(83, 157, 253, 1)' }
]

// Top Cities computed
const topCities = computed(() => {
  if (!locationData.value || locationData.value.length === 0) {
    return []
  }
  const aggregated = aggregateLocationData(locationData.value)
  const sorted = [...aggregated].sort((a, b) => b.value - a.value).slice(0, 5)
  const max = sorted[0]?.value || 1
  return sorted.map(item => ({
    name: getShortLocationName(item.name),
    value: item.value,
    percentage: Math.round((item.value / max) * 100)
  }))
})

// China map GeoJSON
const CHINA_MAP_URL = '/china-map.json'

// Province coordinates
const provinceCoords: Record<string, [number, number]> = {
  '北京': [116.46, 39.92], '上海': [121.48, 31.22], '天津': [117.2, 39.13],
  '重庆': [106.54, 29.59], '广东': [113.23, 23.16], '浙江': [120.19, 30.26],
  '江苏': [118.78, 32.04], '四川': [104.06, 30.67], '湖北': [114.31, 30.52],
  '陕西': [108.95, 34.27], '山东': [117.0, 36.65], '福建': [119.3, 26.08],
  '湖南': [112.94, 28.23], '河南': [113.65, 34.76], '安徽': [117.27, 31.86],
  '辽宁': [123.43, 41.8], '江西': [115.89, 28.68], '河北': [114.48, 38.03],
  '云南': [102.73, 25.04], '海南': [110.35, 20.02], '贵州': [106.71, 26.57],
  '山西': [112.55, 37.87], '广西': [108.33, 22.84], '甘肃': [103.73, 36.03],
  '吉林': [125.35, 43.88], '黑龙江': [126.63, 45.75], '内蒙古': [111.65, 40.82],
  '新疆': [87.68, 43.77], '西藏': [91.11, 29.97], '宁夏': [106.27, 38.47],
  '青海': [101.74, 36.56], '台湾': [121.5, 25.05], '香港': [114.17, 22.28],
  '澳门': [113.55, 22.2]
}

const getProvinceCoord = (provinceName: string): [number, number] | undefined => {
  return provinceCoords[provinceName]
}

// Aggregate location data
const aggregateLocationData = (data: { name: string; value: number }[]): { name: string; value: number }[] => {
  const aggregated: Record<string, number> = {}
  for (const item of data) {
    if (aggregated[item.name]) {
      aggregated[item.name] += item.value
    } else {
      aggregated[item.name] = item.value
    }
  }
  return Object.entries(aggregated).map(([name, value]) => ({ name, value }))
}

// Normalize location name
const normalizeLocationName = (location: string): string => {
  if (!location) return ''
  const fullProvinceMap: Record<string, string> = {
    '北京': '北京', '上海': '上海', '天津': '天津', '重庆': '重庆',
    '广州': '广东', '深圳': '广东', '东莞': '广东', '广东': '广东',
    '杭州': '浙江', '宁波': '浙江', '浙江': '浙江',
    '南京': '江苏', '苏州': '江苏', '江苏': '江苏',
    '成都': '四川', '四川': '四川', '武汉': '湖北', '湖北': '湖北',
    '西安': '陕西', '陕西': '陕西', '长沙': '湖南', '湖南': '湖南',
    '郑州': '河南', '河南': '河南', '济南': '山东', '青岛': '山东', '山东': '山东',
    '福州': '福建', '厦门': '福建', '福建': '福建',
    '合肥': '安徽', '安徽': '安徽', '南昌': '江西', '江西': '江西',
    '昆明': '云南', '云南': '云南', '大连': '辽宁', '沈阳': '辽宁', '辽宁': '辽宁',
    '哈尔滨': '黑龙江', '黑龙江': '黑龙江', '长春': '吉林', '吉林': '吉林',
    '石家庄': '河北', '河北': '河北', '太原': '山西', '山西': '山西',
    '南宁': '广西', '广西': '广西', '海口': '海南', '三亚': '海南', '海南': '海南',
    '贵阳': '贵州', '贵州': '贵州', '兰州': '甘肃', '甘肃': '甘肃',
    '银川': '宁夏', '宁夏': '宁夏', '西宁': '青海', '青海': '青海',
    '乌鲁木齐': '新疆', '新疆': '新疆', '拉萨': '西藏', '西藏': '西藏',
    '呼和浩特': '内蒙古', '内蒙古': '内蒙古',
    '台北': '台湾', '台湾': '台湾', '香港': '香港', '澳门': '澳门'
  }
  for (const [key, province] of Object.entries(fullProvinceMap)) {
    if (location.includes(key)) return province
  }
  return location
}

const getShortLocationName = (fullName: string): string => {
  return fullName.replace(/省|市|壮族自治区|回族自治区|维吾尔自治区|自治区|特别行政区/g, '')
}

// Initialize ECharts Map
const initMap = async () => {
  if (!mapChartRef.value) return
  mapLoading.value = true

  try {
    const response = await fetch(CHINA_MAP_URL)
    if (!response.ok) throw new Error('Map data loading failed')
    const chinaGeoJSON = await response.json()

    echarts.registerMap('china', chinaGeoJSON)
    mapChart.value = echarts.init(mapChartRef.value)

    await fetchLocationStatistics()
    const aggregatedData = aggregateLocationData(locationData.value)

    const option: echarts.EChartsOption = {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(255, 255, 255, 0.95)',
        borderColor: '#539dfd',
        borderWidth: 1,
        padding: [12, 16],
        textStyle: { color: '#333', fontSize: 13 },
        extraCssText: 'box-shadow: 0 4px 20px rgba(0,0,0,0.1);',
        formatter: (params: any) => {
          if (params.data && params.data.value) {
            return `<div style="font-weight: 600; margin-bottom: 4px; color: #539dfd;">${params.name}</div>
                    <div>校友人数: <span style="color: #539dfd; font-weight: 600;">${params.data.value}</span> 位</div>`
          }
          return `<div style="color: #666;">${params.name}</div><div style="color: #999;">暂无数据</div>`
        }
      },
      geo: {
        map: 'china',
        roam: true,
        zoom: 1.2,
        center: [104, 36],
        scaleLimit: { min: 0.8, max: 3 },
        label: { show: false },
        itemStyle: {
          areaColor: '#f0f5f7',
          borderColor: '#c2c2c4',
          borderWidth: 1,
          shadowColor: 'rgba(0, 0, 0, 0.05)',
          shadowBlur: 5
        },
        emphasis: {
          label: { show: true, color: '#333', fontSize: 12 },
          itemStyle: { areaColor: 'rgba(83, 157, 253, 0.2)', borderColor: '#539dfd', borderWidth: 2 }
        },
        select: {
          label: { show: true, color: '#539dfd' },
          itemStyle: { areaColor: 'rgba(83, 157, 253, 0.3)' }
        }
      },
      visualMap: {
        show: false,
        min: 0,
        max: 50,
        inRange: { color: ['#e8f4f8', '#b8dce8', '#8cccd5', '#6ab0ff', '#539dfd'] }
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
          data: aggregatedData.filter(d => d.value > 2).map(d => ({
            name: d.name,
            value: [...(getProvinceCoord(d.name) || [0, 0]), d.value]
          })),
          symbolSize: (val: number[]) => Math.min(Math.max(val[2] * 2, 8), 30),
          showEffectOn: 'render',
          rippleEffect: { brushType: 'stroke', scale: 3, period: 4 },
          label: { show: false },
          itemStyle: { color: '#539dfd', shadowBlur: 8, shadowColor: 'rgba(83, 157, 253, 0.4)' },
          emphasis: { scale: true },
          zlevel: 1
        }
      ]
    }

    mapChart.value.setOption(option)
    window.addEventListener('resize', handleMapResize)

  } catch (error) {
    console.error('Map initialization failed:', error)
  } finally {
    mapLoading.value = false
  }
}

const handleMapResize = () => {
  mapChart.value?.resize()
}

// Helper Methods
const getDefaultAvatar = (gender?: string): string => {
  const seed = gender === 'female' ? 'female' : 'male'
  return `https://api.dicebear.com/7.x/avataaars/svg?seed=${seed}`
}

const getDegreeLabel = (degree?: string): string => {
  const map: Record<string, string> = { bachelor: '本科', master: '硕士', phd: '博士', postdoc: '博士后' }
  return map[degree || ''] || degree || '未知'
}

const getDegreeType = (degree?: string): string => {
  const map: Record<string, string> = { bachelor: '', master: 'success', phd: 'warning', postdoc: 'danger' }
  return map[degree || ''] || ''
}

const getDestinationLabel = (type?: string): string => {
  const map: Record<string, string> = {
    industry: '企业就职',
    academia: '学术科研',
    startup: '自主创业',
    overseas: '海外发展',
    other: '其他'
  }
  return map[type || ''] || type || ''
}

// 获取校友的公司名称（兼容多种字段）
const getCompanyName = (alumni: Alumni): string => {
  return alumni.companyName || alumni.currentCompany || ''
}

// 获取校友的职位（兼容多种字段）
const getPosition = (alumni: Alumni): string => {
  return alumni.position || alumni.currentPosition || ''
}

// 获取校友的工作地点（兼容多种字段）
const getWorkLocation = (alumni: Alumni): string => {
  return alumni.workLocation || alumni.currentCity || alumni.currentProvince || ''
}

// Methods
const fetchAlumni = async () => {
  loading.value = true
  try {
    const params: AlumniQueryParams = {
      page: pageNum.value,
      size: pageSize.value,
      year: filters.value.graduationYear || undefined,
      highestDegree: filters.value.highestDegree || undefined,
      destinationType: filters.value.destinationType || undefined,
      companyId: filters.value.companyId || undefined,
      keyword: filters.value.keyword || undefined
    }
    const res = await alumniAPI.getAlumniList(params)
    if (res.code === 200 && res.data) {
      alumniList.value = res.data.records || res.data.result || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    console.error('Failed to fetch alumni list:', error)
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
    console.error('Failed to fetch featured alumni:', error)
  }
}

const fetchFamousCompanies = async () => {
  try {
    const res = await alumniAPI.getFamousCompanies()
    if (res.code === 200) {
      famousCompanies.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch famous companies:', error)
  }
}

const fetchCompanies = async () => {
  try {
    const res = await alumniAPI.getCompanyList()
    if (res.code === 200) {
      companies.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch company list:', error)
  }
}

const fetchGraduationYears = async () => {
  try {
    const res = await alumniAPI.getGraduationYears()
    if (res.code === 200) {
      graduationYears.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to fetch graduation years:', error)
  }
}

const fetchStatistics = async () => {
  try {
    const res = await alumniAPI.getStatistics()
    if (res.code === 200) {
      statistics.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch statistics:', error)
  }
}

const fetchLocationStatistics = async () => {
  try {
    const res = await alumniAPI.getLocationStatistics()
    if (res.code === 200 && res.data && res.data.length > 0) {
      locationData.value = res.data.map((item: LocationStatistics) => ({
        name: normalizeLocationName(item.province || item.city || ''),
        value: item.count
      }))
    }
  } catch (error) {
    console.error('Failed to fetch location statistics:', error)
  }
}

const filterByCompany = (companyId: number) => {
  filters.value.companyId = companyId
  pageNum.value = 1
  fetchAlumni()
}

const handlePageChange = (page: number) => {
  pageNum.value = page
  fetchAlumni()
}

const handleSizeChange = (size: number) => {
  pageSize.value = size
  pageNum.value = 1
  fetchAlumni()
}

// View Detail
const viewDetail = async (alumni: Alumni) => {
  currentAlumni.value = alumni
  showDetailDialog.value = true
  detailLoading.value = true
  claimStatus.value = null

  try {
    const res = await alumniAPI.getAlumniDetail(alumni.id)
    if (res.code === 200 && res.data) {
      currentAlumni.value = res.data
    }

    // 检查认领状态
    if (currentUserId.value) {
      const claimRes = await alumniAPI.checkClaimStatus(alumni.id, currentUserId.value)
      if (claimRes.code === 200) {
        claimStatus.value = {
          claimed: !!currentAlumni.value?.claimedUserId,
          claimedByMe: currentAlumni.value?.claimedUserId === currentUserId.value,
          claimedUserId: currentAlumni.value?.claimedUserId
        }
      }
    }
  } catch (error) {
    console.error('Failed to fetch alumni detail:', error)
  } finally {
    detailLoading.value = false
  }
}

const closeDetailDialog = () => {
  showDetailDialog.value = false
  currentAlumni.value = null
  claimStatus.value = null
}

// Claim Methods
const fetchMyClaim = async () => {
  if (!currentUserId.value) return
  try {
    const res = await alumniAPI.getMyClaim(currentUserId.value)
    if (res.code === 200) {
      myClaimedAlumni.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch my claim:', error)
  }
}

const handleClaim = async (alumniId: number) => {
  if (!currentUserId.value) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    await ElMessageBox.confirm('确定要认领这条校友记录吗？认领后将与您的账号关联。', '确认认领', {
      confirmButtonText: '确认', cancelButtonText: '取消', type: 'info'
    })

    claiming.value = true
    const res = await alumniAPI.claimAlumni(alumniId, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('认领成功')
      await fetchMyClaim()
      showClaimDialog.value = false
      showDetailDialog.value = false
    } else {
      ElMessage.error(res.message || '认领失败')
    }
  } catch (error: any) {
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
    await ElMessageBox.confirm('确定要取消认领吗？', '取消认领', {
      confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'
    })

    const res = await alumniAPI.cancelClaim(myClaimedAlumni.value.id, currentUserId.value)
    if (res.code === 200) {
      ElMessage.success('已取消认领')
      myClaimedAlumni.value = null
    } else {
      ElMessage.error(res.message || '取消失败')
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('取消失败')
    }
  }
}

const searchUnclaimedAlumni = async () => {
  searchingUnclaimed.value = true
  try {
    const params: AlumniQueryParams = {
      keyword: claimSearchName.value || undefined,
      year: claimSearchYear.value || undefined
    }
    const res = await alumniAPI.getUnclaimedAlumni(params)
    if (res.code === 200 && res.data) {
      unclaimedAlumni.value = res.data.records || res.data.result || []
    }
  } catch (error) {
    console.error('Search failed:', error)
  } finally {
    searchingUnclaimed.value = false
  }
}

const openClaimDialog = () => {
  showClaimDialog.value = true
  searchUnclaimedAlumni()
}

// Table row class
const getRowClass = ({ row }: { row: Alumni }) => {
  return row.isFeatured ? 'featured-row' : ''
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

  nextTick(() => {
    initMap()
  })
})

onUnmounted(() => {
  if (mapChart.value) {
    mapChart.value.dispose()
    mapChart.value = null
  }
  window.removeEventListener('resize', handleMapResize)
})
</script>

<template>
  <!-- 页面 Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">名人堂</div>
      <div class="info">
        <span><el-icon><User /></el-icon> {{ heroStats[0].value }} {{ heroStats[0].suffix }}{{ heroStats[0].label }}</span>
        <span><el-icon><OfficeBuilding /></el-icon> {{ heroStats[1].value }} {{ heroStats[1].suffix }}{{ heroStats[1].label }}</span>
        <span><el-icon><Clock /></el-icon> {{ heroStats[2].value }} {{ heroStats[2].suffix }}{{ heroStats[2].label }}</span>
      </div>
    </div>
  </Swiper>

  <!-- 主体内容 -->
  <div class="hall-main">
    <!-- 我的认领状态 -->
    <div class="claim-section" v-if="currentUserId">
      <div v-if="myClaimedAlumni" class="claimed-card" @click="viewDetail(myClaimedAlumni)">
        <div class="claimed-info">
          <img :src="myClaimedAlumni.avatar || getDefaultAvatar(myClaimedAlumni.gender)" class="claimed-avatar" />
          <div class="claimed-detail">
            <span class="claimed-badge">🎖️ 我的名人堂</span>
            <span class="claimed-name">{{ myClaimedAlumni.name }}</span>
            <span class="claimed-meta">{{ getDegreeLabel(myClaimedAlumni.highestDegree || myClaimedAlumni.degree) }} · {{ myClaimedAlumni.graduationYear }}届</span>
          </div>
        </div>
        <el-button size="small" type="danger" plain @click.stop="handleCancelClaim">取消认领</el-button>
      </div>
      <div v-else class="claim-prompt" @click="openClaimDialog">
        <iconpark-icon name="search" />
        <span>认领我的名人堂记录</span>
        <el-icon><ArrowRight /></el-icon>
      </div>
    </div>

    <!-- 筛选区域 -->
    <div class="filter-section">
      <div class="filter-row">
        <el-select v-model="filters.graduationYear" placeholder="毕业年份" clearable class="filter-select" @change="fetchAlumni">
          <el-option v-for="year in graduationYears" :key="year" :label="`${year}届`" :value="year" />
        </el-select>
        <el-select v-model="filters.destinationType" placeholder="去向类型" clearable class="filter-select" @change="fetchAlumni">
          <el-option label="企业就职" value="industry" />
          <el-option label="学术科研" value="academia" />
          <el-option label="自主创业" value="startup" />
          <el-option label="海外发展" value="overseas" />
          <el-option label="其他" value="other" />
        </el-select>
        <el-select v-model="filters.highestDegree" placeholder="最高学历" clearable class="filter-select" @change="fetchAlumni">
          <el-option label="博士后" value="postdoc" />
          <el-option label="博士" value="phd" />
          <el-option label="硕士" value="master" />
          <el-option label="本科" value="bachelor" />
        </el-select>
        <el-select v-model="filters.companyId" placeholder="所在企业" clearable filterable class="filter-select company-select" @change="fetchAlumni">
          <el-option v-for="company in companies" :key="company.id" :label="company.name" :value="company.id">
            <div class="company-option">
              <img v-if="company.logo" :src="company.logo" class="company-logo-small" />
              <span>{{ company.name }}</span>
            </div>
          </el-option>
        </el-select>
        <el-input v-model="filters.keyword" placeholder="搜索姓名、企业..." clearable class="filter-input" @keyup.enter="fetchAlumni" @clear="fetchAlumni">
          <template #prefix><iconpark-icon name="search" /></template>
          <template #append>
            <el-button @click="fetchAlumni">搜索</el-button>
          </template>
        </el-input>
      </div>
    </div>

    <!-- 校友足迹地图 -->
    <div class="map-section" v-if="!hasActiveFilters && locationData.length > 0">
      <div class="section-header">
        <h2><iconpark-icon name="earth" /> 校友足迹</h2>
        <div class="map-legend">
          <div class="legend-item" v-for="item in mapLegend" :key="item.label">
            <span class="legend-dot" :style="{ background: item.color }"></span>
            <span class="legend-label">{{ item.label }}</span>
          </div>
        </div>
      </div>
      <div class="map-wrapper">
        <div ref="mapChartRef" class="map-chart" v-loading="mapLoading"></div>
        <div class="city-ranking" v-if="topCities.length > 0">
          <h3>🏙️ 热门城市</h3>
          <div class="ranking-list">
            <div v-for="(city, index) in topCities" :key="city.name" class="ranking-item">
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

    <!-- 精选校友 -->
    <div class="featured-section" v-if="featuredAlumni.length > 0 && !hasActiveFilters">
      <div class="section-header">
        <h2><iconpark-icon name="star" /> 精选校友</h2>
        <span class="section-count">{{ featuredAlumni.length }} 位</span>
      </div>
      <div class="featured-grid">
        <div v-for="alumni in featuredAlumni" :key="alumni.id" class="featured-card" @click="viewDetail(alumni)">
          <div class="featured-avatar">
            <img :src="alumni.avatar || getDefaultAvatar(alumni.gender)" :alt="alumni.name" />
            <div class="featured-badge">精选</div>
          </div>
          <div class="featured-info">
            <h3 class="featured-name">{{ alumni.name }}</h3>
            <p class="featured-degree">{{ getDegreeLabel(alumni.highestDegree || alumni.degree) }} · {{ alumni.graduationYear }}届</p>
            <div class="featured-company" v-if="getCompanyName(alumni)">
              <img v-if="alumni.company?.logo" :src="alumni.company.logo" class="company-logo-tiny" />
              <span>{{ getCompanyName(alumni) }}</span>
            </div>
            <p class="featured-position" v-if="getPosition(alumni)">{{ getPosition(alumni) }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- 就业企业 -->
    <div class="company-section" v-if="famousCompanies.length > 0 && !hasActiveFilters">
      <div class="section-header">
        <h2><iconpark-icon name="city-one" /> 就业去向企业</h2>
        <span class="section-count">{{ famousCompanies.length }} 家企业</span>
      </div>
      <div class="company-grid">
        <div v-for="company in famousCompanies" :key="company.id" class="company-card" @click="filterByCompany(company.id)">
          <div class="company-logo-wrapper">
            <img v-if="company.logo" :src="company.logo" class="company-logo" />
            <div v-else class="company-placeholder">{{ company.name.charAt(0) }}</div>
          </div>
          <div class="company-info">
            <h4>{{ company.name }}</h4>
            <p>{{ company.industry || '科技' }}</p>
            <span class="alumni-num" v-if="company.alumniCount">{{ company.alumniCount }} 人</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 校友名录 -->
    <div class="alumni-section">
      <div class="section-header">
        <h2><iconpark-icon name="peoples-two" /> 校友名录</h2>
        <span class="section-count">共 {{ total }} 位</span>
        <div class="view-toggle">
          <el-button-group>
            <el-button :type="viewMode === 'grid' ? 'primary' : 'default'" size="small" @click="viewMode = 'grid'">
              <el-icon><Grid /></el-icon>
            </el-button>
            <el-button :type="viewMode === 'list' ? 'primary' : 'default'" size="small" @click="viewMode = 'list'">
              <el-icon><List /></el-icon>
            </el-button>
          </el-button-group>
        </div>
      </div>

      <div class="alumni-content" v-loading="loading">
        <!-- 网格视图 -->
        <div v-if="viewMode === 'grid'" class="alumni-grid">
          <div v-for="alumni in alumniList" :key="alumni.id" class="alumni-card" @click="viewDetail(alumni)">
            <div class="card-header">
              <div class="alumni-avatar">
                <img :src="alumni.avatar || getDefaultAvatar(alumni.gender)" :alt="alumni.name" />
              </div>
              <div class="alumni-basic">
                <h3 class="alumni-name">{{ alumni.name }}</h3>
                <p class="alumni-degree">
                  <el-tag :type="getDegreeType(alumni.highestDegree || alumni.degree)" size="small">
                    {{ getDegreeLabel(alumni.highestDegree || alumni.degree) }}
                  </el-tag>
                  <span class="graduation-year">{{ alumni.graduationYear }}届</span>
                </p>
              </div>
              <el-tag v-if="alumni.isFeatured" class="featured-tag" type="warning" size="small">精选</el-tag>
            </div>

            <div class="card-body">
              <div class="info-item company-row" v-if="getCompanyName(alumni)">
                <img v-if="alumni.company?.logo" :src="alumni.company.logo" class="company-logo-small" />
                <span class="company-name">{{ getCompanyName(alumni) }}</span>
              </div>
              <div class="info-item" v-if="getPosition(alumni)">
                <el-icon><Briefcase /></el-icon>
                <span>{{ getPosition(alumni) }}</span>
                <span v-if="alumni.department" class="department"> · {{ alumni.department }}</span>
              </div>
              <div class="info-item" v-if="getWorkLocation(alumni)">
                <el-icon><Location /></el-icon>
                <span>{{ getWorkLocation(alumni) }}</span>
              </div>
              <div class="info-item destination" v-if="alumni.destinationType">
                <span class="destination-tag" :class="alumni.destinationType">
                  {{ getDestinationLabel(alumni.destinationType) }}
                </span>
              </div>
            </div>

            <div class="card-footer" v-if="alumni.undergraduateSchool || alumni.masterSchool || alumni.phdSchool">
              <div class="education-path">
                <span v-if="alumni.undergraduateSchool" class="edu-item">{{ alumni.undergraduateSchool }}</span>
                <span v-if="alumni.masterSchool" class="edu-arrow">→</span>
                <span v-if="alumni.masterSchool" class="edu-item">{{ alumni.masterSchool }}</span>
                <span v-if="alumni.phdSchool" class="edu-arrow">→</span>
                <span v-if="alumni.phdSchool" class="edu-item">{{ alumni.phdSchool }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 列表视图 -->
        <div v-else class="alumni-table">
          <el-table :data="alumniList" style="width: 100%" @row-click="viewDetail" :row-class-name="getRowClass">
            <el-table-column label="校友" min-width="180">
              <template #default="{ row }">
                <div class="table-alumni-info">
                  <img :src="row.avatar || getDefaultAvatar(row.gender)" class="table-avatar" />
                  <div class="table-name-wrap">
                    <span class="table-name">{{ row.name }}</span>
                    <el-tag v-if="row.isFeatured" type="warning" size="small">精选</el-tag>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="graduationYear" label="毕业届数" width="100">
              <template #default="{ row }">{{ row.graduationYear }}届</template>
            </el-table-column>
            <el-table-column label="学历" width="80">
              <template #default="{ row }">
                <el-tag :type="getDegreeType(row.highestDegree || row.degree)" size="small">
                  {{ getDegreeLabel(row.highestDegree || row.degree) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="就职企业" min-width="180">
              <template #default="{ row }">
                <div class="table-company" v-if="getCompanyName(row)">
                  <img v-if="row.company?.logo" :src="row.company.logo" class="table-company-logo" />
                  <span>{{ getCompanyName(row) }}</span>
                </div>
                <span v-else class="no-data">-</span>
              </template>
            </el-table-column>
            <el-table-column label="职位" width="150">
              <template #default="{ row }">{{ getPosition(row) || '-' }}</template>
            </el-table-column>
            <el-table-column label="去向类型" width="100">
              <template #default="{ row }">
                <span v-if="row.destinationType" class="destination-tag small" :class="row.destinationType">
                  {{ getDestinationLabel(row.destinationType) }}
                </span>
                <span v-else class="no-data">-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 空状态 -->
        <Empty info="暂无校友数据" v-if="!loading && alumniList.length === 0" />

        <!-- 分页 -->
        <el-pagination
          v-if="total > 0"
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
  </div>

  <!-- 详情弹窗 -->
  <el-dialog
    v-model="showDetailDialog"
    :title="currentAlumni?.name + ' 的个人信息'"
    width="700px"
    class="alumni-detail-dialog"
    destroy-on-close
    @close="closeDetailDialog"
  >
    <div class="detail-content" v-loading="detailLoading">
      <template v-if="currentAlumni">
        <!-- 头部信息 -->
        <div class="detail-header">
          <div class="detail-avatar">
            <img :src="currentAlumni.avatar || getDefaultAvatar(currentAlumni.gender)" :alt="currentAlumni.name" />
          </div>
          <div class="detail-basic">
            <h2>{{ currentAlumni.name }}</h2>
            <p class="detail-tags">
              <el-tag :type="getDegreeType(currentAlumni.highestDegree || currentAlumni.degree)">
                {{ getDegreeLabel(currentAlumni.highestDegree || currentAlumni.degree) }}
              </el-tag>
              <el-tag>{{ currentAlumni.graduationYear }}届</el-tag>
              <span v-if="currentAlumni.destinationType" class="destination-tag" :class="currentAlumni.destinationType">
                {{ getDestinationLabel(currentAlumni.destinationType) }}
              </span>
            </p>
            <p class="group-name" v-if="currentAlumni.groupName">
              <iconpark-icon name="peoples" /> {{ currentAlumni.groupName }}
            </p>
          </div>
        </div>

        <el-divider />

        <!-- 学历背景 -->
        <div class="detail-section" v-if="currentAlumni.undergraduateSchool || currentAlumni.masterSchool || currentAlumni.phdSchool">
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

        <!-- 就业去向 -->
        <div class="detail-section" v-if="getCompanyName(currentAlumni)">
          <h3 class="section-subtitle">💼 就业去向</h3>
          <div class="employment-info">
            <div class="company-display">
              <img v-if="currentAlumni.company?.logo" :src="currentAlumni.company.logo" class="detail-company-logo" />
              <div class="company-detail">
                <h4>{{ getCompanyName(currentAlumni) }}</h4>
                <p v-if="getPosition(currentAlumni)">
                  {{ getPosition(currentAlumni) }}
                  <span v-if="currentAlumni.department"> · {{ currentAlumni.department }}</span>
                </p>
                <p v-if="getWorkLocation(currentAlumni)" class="location">
                  <el-icon><Location /></el-icon>
                  {{ getWorkLocation(currentAlumni) }}
                </p>
                <p v-if="currentAlumni.joinYear" class="join-year">入职时间：{{ currentAlumni.joinYear }}年</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 主要成就 -->
        <div class="detail-section" v-if="currentAlumni.achievements">
          <h3 class="section-subtitle">🏅 主要成就</h3>
          <p class="achievements-text" v-if="typeof currentAlumni.achievements === 'string'">
            {{ currentAlumni.achievements }}
          </p>
          <ul class="achievements-list" v-else-if="Array.isArray(currentAlumni.achievements)">
            <li v-for="(achievement, idx) in currentAlumni.achievements" :key="idx">
              <iconpark-icon name="check-one" /> {{ achievement }}
            </li>
          </ul>
        </div>

        <!-- 经验分享 -->
        <div class="detail-section" v-if="currentAlumni.story">
          <h3 class="section-subtitle">💬 经验分享</h3>
          <div class="story-content">{{ currentAlumni.story }}</div>
        </div>

        <!-- 联系方式 -->
        <div class="detail-section contact-section" v-if="currentAlumni.contactEmail || currentAlumni.linkedin || currentAlumni.personalWebsite">
          <h3 class="section-subtitle">🔗 联系方式</h3>
          <div class="contact-links">
            <a v-if="currentAlumni.contactEmail" :href="'mailto:' + currentAlumni.contactEmail" class="contact-link">
              <el-icon><Message /></el-icon>
              {{ currentAlumni.contactEmail }}
            </a>
            <a v-if="currentAlumni.linkedin" :href="currentAlumni.linkedin" target="_blank" class="contact-link">
              <el-icon><LinkIcon /></el-icon>
              LinkedIn
            </a>
            <a v-if="currentAlumni.personalWebsite" :href="currentAlumni.personalWebsite" target="_blank" class="contact-link">
              <el-icon><Monitor /></el-icon>
              个人主页
            </a>
          </div>
        </div>

        <!-- 认领操作 -->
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
            <el-button type="primary" @click="handleClaim(currentAlumni.id)" :loading="claiming">
              <el-icon><Check /></el-icon>
              认领此记录
            </el-button>
          </div>
        </div>
      </template>
    </div>
  </el-dialog>

  <!-- 认领搜索弹窗 -->
  <el-dialog v-model="showClaimDialog" title="认领我的名人堂记录" width="600px" destroy-on-close>
    <div class="claim-search-content">
      <p class="claim-hint">搜索并认领属于您的校友记录。认领后，您可以完善和更新个人信息。</p>
      <div class="claim-search-form">
        <el-input v-model="claimSearchName" placeholder="输入您的姓名" clearable />
        <el-select v-model="claimSearchYear" placeholder="毕业年份" clearable>
          <el-option v-for="year in graduationYears" :key="year" :label="`${year}届`" :value="year" />
        </el-select>
        <el-button type="primary" @click="searchUnclaimedAlumni" :loading="searchingUnclaimed">搜索</el-button>
      </div>
      <div class="unclaimed-list" v-loading="searchingUnclaimed">
        <div v-if="unclaimedAlumni.length === 0 && !searchingUnclaimed" class="no-results">
          <p>未找到匹配的未认领记录</p>
          <p class="hint">请尝试调整搜索条件，或联系管理员添加您的信息</p>
        </div>
        <div v-for="alumni in unclaimedAlumni" :key="alumni.id" class="unclaimed-item">
          <img :src="alumni.avatar || getDefaultAvatar(alumni.gender)" class="unclaimed-avatar" />
          <div class="unclaimed-detail">
            <h4>{{ alumni.name }}</h4>
            <p>{{ getDegreeLabel(alumni.highestDegree || alumni.degree) }} · {{ alumni.graduationYear }}届</p>
            <p v-if="getCompanyName(alumni)" class="company">{{ getCompanyName(alumni) }}</p>
          </div>
          <el-button type="primary" size="small" @click="handleClaim(alumni.id)" :loading="claiming">认领</el-button>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<style scoped lang="scss">
@import '@/styles/global.scss';

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.3);

  .title {
    color: #fff;
    font-size: 40px;
    margin-bottom: 40px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
  }

  .info {
    font-size: 14px;
    font-weight: 400;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      margin: 0 12px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        font-size: 14px;
        color: #fff;
      }

      &:nth-child(1) .el-icon { background-color: #539dfd; }
      &:nth-child(2) .el-icon { background-color: #f5a630; }
      &:nth-child(3) .el-icon { background-color: #22c55e; }
    }
  }
}

// 主容器
.hall-main {
  width: 850px;
  margin: 0 auto;
  margin-bottom: 15px;
  padding: 20px 0;
}

// 认领区域
.claim-section {
  margin-bottom: 20px;

  .claimed-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 15px 20px;
    background: linear-gradient(135deg, rgba(245, 158, 11, 0.1) 0%, rgba(245, 158, 11, 0.05) 100%);
    border: 1px solid rgba(245, 158, 11, 0.3);
    border-radius: $round;
    cursor: pointer;
    transition: all $move;

    &:hover {
      box-shadow: $boxShadow;
    }

    .claimed-info {
      display: flex;
      align-items: center;
      gap: 15px;

      .claimed-avatar {
        width: 50px;
        height: 50px;
        border-radius: 50%;
        border: 2px solid #f59e0b;
        object-fit: cover;
      }

      .claimed-detail {
        .claimed-badge {
          display: block;
          font-size: 12px;
          color: #f59e0b;
          margin-bottom: 4px;
        }

        .claimed-name {
          display: block;
          font-size: 16px;
          font-weight: 600;
          color: $textColor;
        }

        .claimed-meta {
          font-size: 13px;
          color: #999;
        }
      }
    }
  }

  .claim-prompt {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 12px 20px;
    background: #fff;
    border: 1px dashed $color;
    border-radius: $round;
    cursor: pointer;
    font-size: 14px;
    color: $color;
    transition: all $move;

    &:hover {
      background: rgba(83, 157, 253, 0.05);
    }
  }
}

// 区块标题
.section-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px dashed $borderColor;

  h2 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 22px;
    font-weight: 600;
    color: $textColor;
    margin: 0;

    iconpark-icon {
      color: $color;
    }
  }

  .section-count {
    margin-left: 15px;
    font-size: 13px;
    color: #999;
    padding: 2px 10px;
    background: #f5f5f5;
    border-radius: 10px;
  }

  .map-legend {
    margin-left: auto;
    display: flex;
    gap: 16px;

    .legend-item {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      color: #666;

      .legend-dot {
        width: 12px;
        height: 12px;
        border-radius: 3px;
      }
    }
  }

  .view-toggle {
    margin-left: auto;

    :deep(.el-button-group) {
      .el-button {
        // 非激活状态：透明背景，图标有颜色
        &:not(.el-button--primary) {
          background: transparent;
          border-color: $borderColor;

          .el-icon {
            color: #666;
          }

          &:hover {
            border-color: $color;
            background: rgba(83, 157, 253, 0.05);

            .el-icon {
              color: $color;
            }
          }
        }

        // 激活状态：primary 类型，图标白色
        &.el-button--primary {
          .el-icon {
            color: #fff;
          }
        }
      }
    }
  }
}

// 筛选器
.filter-section {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px dashed $borderColor;

  .filter-row {
    display: flex;
    gap: 12px;
    align-items: center;
    flex-wrap: wrap;
  }

  .filter-select {
    width: 120px;

    &.company-select {
      width: 160px;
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
    }
  }

  .filter-input {
    flex: 1;
    min-width: 180px;
    max-width: 280px;

    iconpark-icon {
      color: #999;
    }

    :deep(.el-input-group__append) {
      background: $color;
      border-color: $color;
      color: #fff;
      padding: 0 15px;
      cursor: pointer;

      .el-button {
        color: #fff;
        margin: 0;
        padding: 0;
      }
    }
  }
}

// 地图区域
.map-section {
  margin-bottom: 40px;
}

.map-wrapper {
  display: grid;
  grid-template-columns: 1fr 220px;
  gap: 20px;
  background: #fff;
  padding: 20px;
  border-radius: $round;
  box-shadow: $boxShadow;
}

.map-chart {
  width: 100%;
  height: 350px;
  background: #f9fafb;
  border-radius: $round;
}

.city-ranking {
  h3 {
    font-size: 15px;
    font-weight: 600;
    color: $textColor;
    margin: 0 0 15px;
    padding-bottom: 12px;
    border-bottom: 1px dashed $borderColor;
  }

  .ranking-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .ranking-item {
    display: grid;
    grid-template-columns: 22px 40px 1fr 40px;
    align-items: center;
    gap: 8px;

    .ranking-number {
      width: 20px;
      height: 20px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 11px;
      font-weight: 700;
      color: #999;
      background: #f0f0f0;
      border-radius: 5px;

      &.top-three {
        background: linear-gradient(135deg, #f59e0b 0%, #d97706 100%);
        color: #fff;
      }
    }

    .ranking-name {
      font-size: 13px;
      font-weight: 500;
      color: $textColor;
    }

    .ranking-bar-wrapper {
      height: 6px;
      background: #f0f0f0;
      border-radius: 3px;

      .ranking-bar {
        height: 100%;
        background: linear-gradient(90deg, $color 0%, #6ab0ff 100%);
        border-radius: 3px;
      }
    }

    .ranking-count {
      font-size: 12px;
      font-weight: 600;
      color: $color;
      text-align: right;
    }
  }
}

// 精选校友
.featured-section {
  margin-bottom: 40px;
}

.featured-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.featured-card {
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: $round;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all $move;

  &:hover {
    border-color: $color;
    box-shadow: $boxShadow;
    transform: translateY(-3px);
  }

  .featured-avatar {
    position: relative;
    margin-bottom: 15px;

    img {
      width: 80px;
      height: 80px;
      border-radius: 50%;
      object-fit: cover;
      border: 3px solid #f0f0f0;
    }

    .featured-badge {
      position: absolute;
      bottom: 0;
      left: 50%;
      transform: translateX(-50%);
      padding: 2px 10px;
      background: linear-gradient(135deg, #f59e0b 0%, #d97706 100%);
      color: #fff;
      font-size: 10px;
      border-radius: 10px;
    }
  }

  .featured-info {
    .featured-name {
      font-size: 16px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 6px;
    }

    .featured-degree {
      font-size: 13px;
      color: #999;
      margin-bottom: 10px;
    }

    .featured-company {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      font-size: 14px;
      color: $color;
      font-weight: 500;
      margin-bottom: 4px;

      .company-logo-tiny {
        width: 16px;
        height: 16px;
        object-fit: contain;
      }
    }

    .featured-position {
      font-size: 13px;
      color: #666;
    }
  }
}

// 企业区
.company-section {
  margin-bottom: 40px;
}

.company-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}

.company-card {
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: $round;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all $move;

  &:hover {
    border-color: $color;
    box-shadow: $boxShadow;
    transform: translateY(-2px);
  }

  .company-logo-wrapper {
    width: 50px;
    height: 50px;
    margin: 0 auto 12px;

    .company-logo {
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
    }

    .company-placeholder {
      width: 50px;
      height: 50px;
      background: linear-gradient(135deg, $color 0%, #6ab0ff 100%);
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 20px;
      font-weight: 700;
      color: #fff;
    }
  }

  .company-info {
    h4 {
      font-size: 14px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 4px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    p {
      font-size: 12px;
      color: #999;
      margin-bottom: 8px;
    }

    .alumni-num {
      display: inline-block;
      padding: 2px 8px;
      background: rgba(83, 157, 253, 0.1);
      color: $color;
      font-size: 11px;
      border-radius: 8px;
    }
  }
}

// 校友名录区
.alumni-section {
  margin-bottom: 40px;
}

.alumni-content {
  min-height: 200px;
}

// 网格视图
.alumni-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.alumni-card {
  background: #fff;
  border: 1px solid $borderColor;
  border-radius: $round;
  padding: 20px;
  cursor: pointer;
  transition: all $move;

  &:hover {
    border-color: $color;
    box-shadow: $boxShadow;
  }

  .card-header {
    display: flex;
    align-items: flex-start;
    gap: 15px;
    margin-bottom: 15px;

    .alumni-avatar {
      img {
        width: 55px;
        height: 55px;
        border-radius: 50%;
        object-fit: cover;
        border: 2px solid #f0f0f0;
      }
    }

    .alumni-basic {
      flex: 1;

      .alumni-name {
        font-size: 16px;
        font-weight: 600;
        color: $textColor;
        margin-bottom: 6px;
      }

      .alumni-degree {
        display: flex;
        align-items: center;
        gap: 8px;

        .graduation-year {
          font-size: 13px;
          color: #999;
        }
      }
    }

    .featured-tag {
      flex-shrink: 0;
    }
  }

  .card-body {
    .info-item {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      color: #666;
      margin-bottom: 8px;

      .el-icon {
        color: #999;
      }

      &.company-row {
        .company-logo-small {
          width: 18px;
          height: 18px;
          object-fit: contain;
        }

        .company-name {
          color: $color;
          font-weight: 500;
        }
      }

      .department {
        color: #999;
      }

      &.destination {
        margin-top: 10px;
      }
    }
  }

  .card-footer {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px dashed $borderColor;

    .education-path {
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;
      font-size: 12px;

      .edu-item {
        color: #666;
        background: #f5f5f5;
        padding: 2px 8px;
        border-radius: 4px;
      }

      .edu-arrow {
        color: #ccc;
      }
    }
  }
}

// 去向类型标签
.destination-tag {
  display: inline-block;
  padding: 2px 10px;
  font-size: 12px;
  border-radius: 10px;
  font-weight: 500;

  &.industry {
    background: rgba(83, 157, 253, 0.1);
    color: #539dfd;
  }

  &.academia {
    background: rgba(34, 197, 94, 0.1);
    color: #22c55e;
  }

  &.startup {
    background: rgba(245, 158, 11, 0.1);
    color: #f59e0b;
  }

  &.overseas {
    background: rgba(139, 92, 246, 0.1);
    color: #8b5cf6;
  }

  &.other {
    background: rgba(107, 114, 128, 0.1);
    color: #6b7280;
  }

  &.small {
    padding: 1px 6px;
    font-size: 11px;
  }
}

// 列表视图表格
.alumni-table {
  :deep(.el-table) {
    border-radius: $round;

    .featured-row {
      background-color: rgba(245, 158, 11, 0.05);
    }

    .el-table__row {
      cursor: pointer;

      &:hover {
        background-color: rgba(83, 157, 253, 0.05);
      }
    }
  }

  .table-alumni-info {
    display: flex;
    align-items: center;
    gap: 10px;

    .table-avatar {
      width: 36px;
      height: 36px;
      border-radius: 50%;
      object-fit: cover;
    }

    .table-name-wrap {
      display: flex;
      align-items: center;
      gap: 8px;

      .table-name {
        font-weight: 500;
        color: $textColor;
      }
    }
  }

  .table-company {
    display: flex;
    align-items: center;
    gap: 8px;

    .table-company-logo {
      width: 20px;
      height: 20px;
      object-fit: contain;
    }
  }

  .no-data {
    color: #ccc;
  }
}

// 分页
.el-pagination {
  margin-top: 40px;
  justify-content: center;
  padding: 20px;

  :deep(.el-pager li),
  :deep(.btn-prev),
  :deep(.btn-next) {
    border-radius: 8px;
    font-weight: 600;
    transition: all $move;
    margin: 0 3px;

    &:hover {
      color: #539dfd;
      box-shadow: 0 2px 8px rgba(83, 157, 253, 0.2);
    }

    &.is-active {
      background: #539dfd;
      color: #fff;
      box-shadow: 0 2px 8px rgba(83, 157, 253, 0.3);
    }
  }
}

// 详情弹窗
.alumni-detail-dialog {
  :deep(.el-dialog) {
    border-radius: 16px;

    .el-dialog__header {
      padding: 20px 24px;
      border-bottom: 1px solid $borderColor;
    }

    .el-dialog__body {
      padding: 24px;
      max-height: 70vh;
      overflow-y: auto;
    }
  }
}

.detail-content {
  .detail-header {
    display: flex;
    gap: 24px;
    margin-bottom: 20px;

    .detail-avatar {
      img {
        width: 90px;
        height: 90px;
        border-radius: 50%;
        object-fit: cover;
        border: 4px solid #f0f0f0;
      }
    }

    .detail-basic {
      flex: 1;

      h2 {
        font-size: 24px;
        font-weight: 700;
        color: $textColor;
        margin: 0 0 12px;
      }

      .detail-tags {
        display: flex;
        align-items: center;
        gap: 10px;
        flex-wrap: wrap;
        margin-bottom: 10px;
      }

      .group-name {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 14px;
        color: #666;
        margin: 0;

        iconpark-icon {
          color: #22c55e;
        }
      }
    }
  }

  .detail-section {
    margin-bottom: 24px;

    .section-subtitle {
      font-size: 16px;
      font-weight: 600;
      color: $textColor;
      margin: 0 0 15px;
    }
  }

  .education-timeline {
    position: relative;
    padding-left: 30px;

    &::before {
      content: '';
      position: absolute;
      left: 8px;
      top: 0;
      bottom: 0;
      width: 2px;
      background: #e0e0e0;
    }

    .edu-node {
      position: relative;
      margin-bottom: 20px;

      &:last-child {
        margin-bottom: 0;
      }

      .edu-marker {
        position: absolute;
        left: -26px;
        top: 2px;
        width: 14px;
        height: 14px;
        border-radius: 50%;
        border: 3px solid #fff;
        box-shadow: 0 0 0 2px;

        &.bachelor { background: #60a5fa; box-shadow: 0 0 0 2px #60a5fa; }
        &.master { background: #34d399; box-shadow: 0 0 0 2px #34d399; }
        &.phd { background: #f59e0b; box-shadow: 0 0 0 2px #f59e0b; }
      }

      .edu-content {
        strong {
          font-size: 14px;
          color: $textColor;
        }

        p {
          font-size: 14px;
          color: #666;
          margin: 4px 0 0;

          &.edu-detail {
            font-size: 13px;
            color: #999;
          }
        }
      }
    }
  }

  .employment-info {
    .company-display {
      display: flex;
      gap: 20px;
      padding: 20px;
      background: #f9fafb;
      border-radius: $round;

      .detail-company-logo {
        width: 60px;
        height: 60px;
        object-fit: contain;
      }

      .company-detail {
        flex: 1;

        h4 {
          font-size: 18px;
          font-weight: 600;
          color: $color;
          margin: 0 0 8px;
        }

        p {
          font-size: 14px;
          color: #666;
          margin: 0 0 6px;

          &.location {
            display: flex;
            align-items: center;
            gap: 4px;

            .el-icon {
              color: #f59e0b;
            }
          }

          &.join-year {
            font-size: 13px;
            color: #999;
          }
        }
      }
    }
  }

  .achievements-text {
    font-size: 14px;
    line-height: 1.8;
    color: #555;
    background: #f9fafb;
    padding: 16px;
    border-radius: $round;
    margin: 0;
  }

  .achievements-list {
    margin: 0;
    padding: 0;
    list-style: none;

    li {
      display: flex;
      align-items: flex-start;
      gap: 10px;
      padding: 10px 0;
      font-size: 14px;
      color: #555;
      border-bottom: 1px dashed #f0f0f0;

      &:last-child {
        border-bottom: none;
      }

      iconpark-icon {
        color: #22c55e;
        margin-top: 2px;
      }
    }
  }

  .story-content {
    font-size: 14px;
    line-height: 1.8;
    color: #555;
    background: linear-gradient(135deg, rgba(83, 157, 253, 0.05) 0%, rgba(83, 157, 253, 0.02) 100%);
    padding: 20px;
    border-radius: $round;
    border-left: 3px solid $color;
  }

  .contact-links {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;

    .contact-link {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 16px;
      background: #f5f5f5;
      border-radius: $round;
      font-size: 14px;
      color: $color;
      text-decoration: none;
      transition: all $move;

      &:hover {
        background: rgba(83, 157, 253, 0.1);
      }
    }
  }

  .claim-action-section {
    .claimed-by-me {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      background: rgba(34, 197, 94, 0.1);
      border-radius: $round;
      color: #22c55e;
      font-weight: 500;
    }

    .claimed-by-other {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      background: rgba(239, 68, 68, 0.1);
      border-radius: $round;
      color: #ef4444;
    }

    .can-claim {
      text-align: center;

      .claim-hint {
        font-size: 14px;
        color: #666;
        margin-bottom: 12px;
      }
    }
  }
}

// 认领弹窗
.claim-search-content {
  .claim-hint {
    font-size: 14px;
    color: #666;
    margin-bottom: 20px;
  }

  .claim-search-form {
    display: flex;
    gap: 12px;
    margin-bottom: 20px;

    .el-input { flex: 1; }
    .el-select { width: 140px; }
  }

  .unclaimed-list {
    min-height: 150px;
    max-height: 350px;
    overflow-y: auto;

    .no-results {
      text-align: center;
      padding: 40px;
      color: #999;

      .hint {
        font-size: 13px;
        margin-top: 8px;
      }
    }

    .unclaimed-item {
      display: flex;
      align-items: center;
      gap: 15px;
      padding: 15px;
      border: 1px solid $borderColor;
      border-radius: $round;
      margin-bottom: 12px;

      &:hover {
        border-color: $color;
      }

      .unclaimed-avatar {
        width: 48px;
        height: 48px;
        border-radius: 50%;
        object-fit: cover;
      }

      .unclaimed-detail {
        flex: 1;

        h4 {
          font-size: 15px;
          font-weight: 600;
          color: $textColor;
          margin: 0 0 4px;
        }

        p {
          font-size: 13px;
          color: #666;
          margin: 0;

          &.company { color: $color; font-weight: 500; }
        }
      }
    }
  }
}

// 响应式
@media (max-width: 900px) {
  .banner-box {
    .title {
      font-size: 32px;
      margin-bottom: 30px;
    }

    .info {
      flex-wrap: wrap;
      justify-content: center;
      gap: 10px;

      span {
        margin: 0 8px;
        font-size: 13px;
      }
    }
  }

  .hall-main {
    width: 100%;
    padding: 20px 16px 80px;
  }

  .section-header {
    flex-wrap: wrap;
    gap: 10px;

    h2 {
      font-size: 20px;
    }

    .view-toggle {
      margin-left: 0;
      width: 100%;
      display: flex;
      justify-content: flex-end;
    }
  }

  .map-wrapper {
    grid-template-columns: 1fr;
    padding: 16px;
  }

  .map-chart {
    height: 280px;
  }

  .city-ranking {
    margin-top: 20px;

    h3 {
      font-size: 14px;
    }

    .ranking-item {
      grid-template-columns: 20px 35px 1fr 35px;
      gap: 6px;

      .ranking-name {
        font-size: 12px;
      }

      .ranking-count {
        font-size: 11px;
      }
    }
  }

  .featured-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 14px;
  }

  .featured-card {
    padding: 16px;

    .featured-avatar img {
      width: 65px;
      height: 65px;
    }

    .featured-info {
      .featured-name {
        font-size: 14px;
      }

      .featured-degree {
        font-size: 12px;
      }

      .featured-company {
        font-size: 12px;
      }
    }
  }

  .company-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .company-card {
    padding: 16px;

    .company-logo-wrapper {
      width: 42px;
      height: 42px;

      .company-placeholder {
        width: 42px;
        height: 42px;
        font-size: 16px;
      }
    }

    .company-info h4 {
      font-size: 13px;
    }
  }

  .alumni-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }

  .alumni-card {
    padding: 16px;

    .card-header {
      gap: 12px;

      .alumni-avatar img {
        width: 48px;
        height: 48px;
      }

      .alumni-basic .alumni-name {
        font-size: 15px;
      }
    }
  }

  .filter-section {
    margin-bottom: 24px;
    padding-bottom: 16px;
  }

  .filter-row {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;

    .filter-select,
    .filter-input {
      width: 100% !important;
      max-width: none !important;
    }

    .filter-select.company-select {
      width: 100% !important;
    }
  }

  .claim-section {
    .claimed-card {
      padding: 12px 16px;

      .claimed-info {
        gap: 12px;

        .claimed-avatar {
          width: 44px;
          height: 44px;
        }

        .claimed-detail {
          .claimed-name {
            font-size: 15px;
          }

          .claimed-meta {
            font-size: 12px;
          }
        }
      }
    }

    .claim-prompt {
      width: 100%;
      justify-content: center;
      padding: 10px 16px;
    }
  }

  .el-pagination {
    padding: 16px 0;

    :deep(.el-pagination__sizes),
    :deep(.el-pagination__jump) {
      display: none;
    }
  }
}

@media (max-width: 600px) {
  .banner-box {
    .title {
      font-size: 28px;
      margin-bottom: 24px;
    }

    .info span {
      font-size: 12px;

      .el-icon {
        padding: 5px;
      }
    }
  }

  .hall-main {
    padding: 16px 12px 80px;
  }

  .section-header {
    margin-bottom: 16px;
    padding-bottom: 12px;

    h2 {
      font-size: 18px;
    }

    .section-count {
      font-size: 11px;
      padding: 2px 8px;
    }
  }

  .map-section {
    margin-bottom: 30px;
  }

  .map-chart {
    height: 220px;
  }

  .featured-grid,
  .company-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .featured-section,
  .company-section {
    margin-bottom: 30px;
  }

  .featured-card {
    display: flex;
    flex-direction: row;
    align-items: center;
    text-align: left;
    padding: 14px;

    .featured-avatar {
      margin-bottom: 0;
      margin-right: 14px;

      img {
        width: 55px;
        height: 55px;
      }

      .featured-badge {
        bottom: -4px;
        font-size: 9px;
        padding: 2px 8px;
      }
    }

    .featured-info {
      flex: 1;

      .featured-name {
        margin-bottom: 4px;
      }

      .featured-degree {
        margin-bottom: 6px;
      }
    }
  }

  .company-card {
    display: flex;
    flex-direction: row;
    align-items: center;
    text-align: left;
    padding: 12px 14px;

    .company-logo-wrapper {
      margin: 0 14px 0 0;
    }

    .company-info {
      flex: 1;

      h4 {
        margin-bottom: 2px;
      }

      p {
        margin-bottom: 4px;
      }
    }
  }

  .alumni-card {
    padding: 14px;

    .card-header {
      margin-bottom: 12px;

      .alumni-avatar img {
        width: 44px;
        height: 44px;
      }

      .alumni-basic .alumni-name {
        font-size: 14px;
      }
    }

    .card-body .info-item {
      font-size: 12px;
      margin-bottom: 6px;
    }

    .card-footer {
      margin-top: 10px;
      padding-top: 10px;

      .education-path {
        font-size: 11px;

        .edu-item {
          padding: 2px 6px;
        }
      }
    }
  }

  .section-header .map-legend {
    display: none;
  }
}

@media (max-width: 480px) {
  .banner-box .title {
    font-size: 24px;
  }

  .hall-main {
    padding: 12px 10px 80px;
  }

  .filter-row {
    gap: 8px;
  }

  .alumni-card {
    padding: 12px;

    .card-header .alumni-avatar img {
      width: 40px;
      height: 40px;
    }
  }

  .featured-card .featured-avatar img {
    width: 48px;
    height: 48px;
  }

  .company-card .company-logo-wrapper {
    width: 38px;
    height: 38px;

    .company-placeholder {
      width: 38px;
      height: 38px;
      font-size: 14px;
    }
  }
}

// 详情弹窗移动端适配
@media (max-width: 750px) {
  .alumni-detail-dialog {
    :deep(.el-dialog) {
      width: 95% !important;
      margin: 2vh auto !important;

      .el-dialog__header {
        padding: 16px;
      }

      .el-dialog__body {
        padding: 16px;
        max-height: 75vh;
      }
    }
  }

  .detail-content {
    .detail-header {
      flex-direction: column;
      align-items: center;
      text-align: center;
      gap: 16px;

      .detail-avatar img {
        width: 80px;
        height: 80px;
      }

      .detail-basic h2 {
        font-size: 20px;
      }
    }

    .detail-section .section-subtitle {
      font-size: 15px;
    }

    .education-timeline {
      padding-left: 24px;

      .edu-node .edu-marker {
        left: -20px;
        width: 12px;
        height: 12px;
      }
    }

    .employment-info .company-display {
      flex-direction: column;
      text-align: center;
      padding: 16px;

      .detail-company-logo {
        width: 50px;
        height: 50px;
        margin-bottom: 12px;
      }

      .company-detail h4 {
        font-size: 16px;
      }
    }

    .contact-links {
      flex-direction: column;

      .contact-link {
        justify-content: center;
      }
    }
  }
}

// 认领弹窗移动端适配
@media (max-width: 650px) {
  .claim-search-content {
    .claim-search-form {
      flex-direction: column;
      gap: 10px;

      .el-select {
        width: 100%;
      }
    }

    .unclaimed-item {
      padding: 12px;
      gap: 12px;

      .unclaimed-avatar {
        width: 42px;
        height: 42px;
      }

      .unclaimed-detail h4 {
        font-size: 14px;
      }
    }
  }
}
</style>

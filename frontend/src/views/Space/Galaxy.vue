<template>
  <div class="galaxy-container" @wheel="handleWheelZoom">
    <!-- 星空背景 -->
    <div class="starfield"></div>

    <!-- 缩放控制 -->
    <div class="zoom-controls">
      <el-button-group>
        <el-button size="small" @click="handleZoom(-0.1)" :disabled="zoomLevel <= 0.5">
          <el-icon><ZoomOut /></el-icon>
        </el-button>
        <el-button size="small" disabled>{{ Math.round(zoomLevel * 100) }}%</el-button>
        <el-button size="small" @click="handleZoom(0.1)" :disabled="zoomLevel >= 2">
          <el-icon><ZoomIn /></el-icon>
        </el-button>
        <el-button size="small" @click="resetView">
          复位
        </el-button>
      </el-button-group>
      <div class="zoom-tip">💡 拖拽移动 | Ctrl + 滚轮缩放 | 双击复位</div>
      <div class="zoom-tip">🖱️ 单击大星球定位 | 双击大星球查看详情 | 点击小球查看成员主页</div>
    </div>

    <!-- 星球容器 - 虚拟画布 -->
    <div
      class="galaxy-viewport"
      @mousedown="handleMouseDown"
      @mousemove="handleMouseMove"
      @mouseup="handleMouseUp"
      @mouseleave="handleMouseUp"
      @dblclick="resetView"
    >
      <div
        class="planets-container"
        ref="planetsRef"
        :style="containerStyle"
      >
        <div
          v-for="group in groups"
          :key="group.id"
          class="planet-wrapper"
        >
        <!-- 大星球（导师/团队） -->
        <div
          class="planet"
          :class="`planet-${group.id}`"
          :style="{
            background: group.image
              ? `url(${group.image}) center/cover no-repeat, ${group.color}`
              : group.color,
            width: `${getPlanetSize(group)}px`,
            height: `${getPlanetSize(group)}px`
          }"
          @click="handlePlanetClick(group.id, $event)"
          @dblclick="handlePlanetDbClick(group.id, $event)"
          @mouseenter="handlePlanetMouseEnter(group, $event)"
          @mouseleave="handlePlanetMouseLeave"
        >
          <!-- 图片遮罩层，提高文字可读性 -->
          <div v-if="group.image" class="planet-image-overlay"></div>
        </div>

        <!-- 成员小球轨道系统 -->
        <div
          v-if="getGroupMembers(group.id).length > 0"
          class="satellite-orbit"
          :class="`orbit-${group.id}`"
          :style="{
            width: `${getOrbitSize(group)}px`,
            height: `${getOrbitSize(group)}px`
          }"
        >
          <div
            v-for="(member, index) in getGroupMembers(group.id)"
            :key="member.userId"
            class="member-satellite"
            :class="{ 'paused': isPaused[member.userId] }"
            :style="getSatelliteStyle(index, getGroupMembers(group.id).length, group)"
            @mouseenter="handleMouseEnter(member.userId, $event)"
            @mouseleave="handleMouseLeave(member.userId, $event)"
            @click="handleMemberClick(member.userId, $event)"
          >
            <!-- 小球（成员头像） -->
            <div
              class="member-avatar"
              :style="{
                width: getMemberSize(member) + 'px',
                height: getMemberSize(member) + 'px',
                backgroundImage: member.avatar ? `url(${member.avatar})` : 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
                backgroundSize: 'cover',
                backgroundPosition: 'center'
              }"
            >
              <span v-if="!member.avatar" class="avatar-text">
                {{ (member.nickname || member.username || '?').charAt(0) }}
              </span>
            </div>
          </div>
        </div>
      </div>
      </div>
    </div>

    <!-- 成员信息悬浮框 - 移到galaxy-viewport外面，避免受transform影响 -->
    <div
      v-if="hoveredMember"
      class="member-tooltip"
      :style="tooltipPosition"
      @mouseenter="handleTooltipEnter"
      @mouseleave="handleTooltipLeave"
    >
      <div class="tooltip-header">
        <el-avatar :size="60" :src="hoveredMember.avatar">
          {{ (hoveredMember.nickname || hoveredMember.username || '?').charAt(0) }}
        </el-avatar>
        <div class="member-info">
          <div class="member-name">{{ hoveredMember.nickname || hoveredMember.username }}</div>
          <div class="member-title">{{ hoveredMember.grade || '' }}</div>
        </div>
      </div>
      <div class="tooltip-body">
        <div v-if="hoveredMember.researchDirection" class="info-item">
          <el-icon><Compass /></el-icon>
          <span>{{ hoveredMember.researchDirection }}</span>
        </div>
        <div v-if="hoveredMember.bio" class="bio-section">
          <div class="bio-label">个人简介</div>
          <div class="bio-content">{{ hoveredMember.bio }}</div>
        </div>

        <!-- 名场面/语录 -->
        <div v-if="getUserQuotes(hoveredMember.userId).length > 0" class="quotes-section">
          <div class="quotes-label">💬 名场面/语录</div>
          <div class="quotes-list">
            <div
              v-for="quote in getUserQuotes(hoveredMember.userId).slice(0, 2)"
              :key="quote.id"
              class="quote-item"
            >
              "{{ quote.content }}"
            </div>
            <div v-if="getUserQuotes(hoveredMember.userId).length > 2" class="quotes-more">
              还有 {{ getUserQuotes(hoveredMember.userId).length - 2 }} 条...
            </div>
          </div>
        </div>

        <!-- 论文成果 -->
        <div v-if="getUserPublications(hoveredMember.userId).length > 0" class="publications-section">
          <div class="publications-label">📚 论文成果</div>
          <div class="publications-list">
            <div
              v-for="pub in getUserPublications(hoveredMember.userId).slice(0, 3)"
              :key="pub.id"
              class="publication-item"
            >
              <div class="publication-title">{{ pub.title }}</div>
              <div class="publication-author-order">
                <el-tag size="small" type="info">第{{ pub.authorOrder || 1 }}作者</el-tag>
                <el-tag v-if="pub.isFirstAuthor" size="small" type="success">第一作者</el-tag>
                <el-tag v-if="pub.isCorrespondingAuthor" size="small" type="warning">通讯作者</el-tag>
              </div>
            </div>
            <div v-if="getUserPublications(hoveredMember.userId).length > 3" class="publications-more">
              还有 {{ getUserPublications(hoveredMember.userId).length - 3 }} 篇...
            </div>
          </div>
        </div>

        <div v-if="hoveredMember.motto" class="motto-section">
          <div class="motto-label">💡 座右铭</div>
          <div class="motto-content">"{{ hoveredMember.motto }}"</div>
        </div>
      </div>
      <div class="tooltip-footer">
        <div class="activity-score">
          <el-icon><Star /></el-icon>
          <span>活跃度: {{ hoveredMember.activityScore || 0 }}</span>
        </div>
        <el-button
          type="primary"
          size="small"
          @click="goToUser(hoveredMember.userId)"
        >
          查看主页
        </el-button>
      </div>
    </div>

    <!-- 星球信息悬浮框 -->
    <div
      v-if="hoveredPlanet"
      class="planet-tooltip"
      :style="planetTooltipPosition"
      @mouseenter="handlePlanetTooltipEnter"
      @mouseleave="handlePlanetTooltipLeave"
    >
      <div class="planet-tooltip-header">
        <div
          class="planet-tooltip-icon"
          :style="{
            background: hoveredPlanet.image
              ? `url(${hoveredPlanet.image}) center/cover no-repeat`
              : hoveredPlanet.color
          }"
        >
          <span v-if="!hoveredPlanet.image">{{ hoveredPlanet.name.charAt(0) }}</span>
        </div>
        <div class="planet-tooltip-info">
          <div class="planet-tooltip-name">{{ hoveredPlanet.name }}</div>
          <div class="planet-tooltip-count">{{ hoveredPlanet.studentCount || 0 }} 位成员</div>
        </div>
      </div>
      <div class="planet-tooltip-body">
        <div v-if="hoveredPlanet.description" class="planet-tooltip-description">
          {{ hoveredPlanet.description }}
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { gsap } from 'gsap'
import { spaceAPI, publicationAPI } from '@/api'
import { Compass, Star, ZoomIn, ZoomOut } from '@element-plus/icons-vue'

const router = useRouter()
const groups = ref([])
const allMembers = ref([])
const planetsRef = ref()
const hoveredMember = ref(null)
const hoveredPlanet = ref(null)
const tooltipPosition = ref({ top: '0px', left: '0px' })
const planetTooltipPosition = ref({ top: '0px', left: '0px' })
const isPaused = ref({})
const zoomLevel = ref(0.5) // 初始缩放为 0.5
const pausedOrbit = ref(null) // 记录暂停的轨道元素
const memberQuotes = ref({}) // 缓存成员的语录数据
const memberPublications = ref({}) // 缓存成员的论文数据

// 画布拖拽相关
const isDragging = ref(false)
const dragStart = ref({ x: 0, y: 0 })
const canvasPosition = ref({ x: 0, y: 0 }) // 初始位置在画布中心
const CANVAS_SIZE = 3000 // 虚拟画布大小
const viewportRef = ref()

// 星球点击相关
const planetClickTimeout = ref(null)
const isPlanetClicked = ref(false)
const tooltipHideTimeout = ref(null) // 悬浮框隐藏延迟定时器

onMounted(async () => {
  // 获取团队数据
  const res = await spaceAPI.getGalaxy()
  groups.value = res.data

  // 调试：打印每个团队的数据，检查image字段
  console.log('🌌 团队数据：', groups.value.map(g => ({
    id: g.id,
    name: g.name,
    color: g.color,
    image: g.image,
    hasImage: !!g.image
  })))

  // 获取所有成员数据
  await fetchAllMembers()

  // 启动星球动画
  animatePlanets()

  // 启动成员轨道动画
  animateOrbits()
})

const fetchAllMembers = async () => {
  try {
    // 获取每个团队的成员
    for (const group of groups.value) {
      const res = await spaceAPI.getPlanetMembers(group.id)
      if (res.code === 200) {
        allMembers.value.push({
          groupId: group.id,
          members: res.data || []
        })
      }
    }
  } catch (error) {
    console.error('获取成员数据失败:', error)
  }
}

// 获取用户语录
const fetchUserQuotes = async (userId) => {
  // 如果已经缓存，直接返回
  if (memberQuotes.value[userId]) {
    return memberQuotes.value[userId]
  }

  try {
    const res = await spaceAPI.getUserQuotes(userId)
    if (res.code === 200) {
      memberQuotes.value[userId] = res.data || []
      return memberQuotes.value[userId]
    }
  } catch (error) {
    console.error('获取用户语录失败:', error)
  }
  return []
}

// 获取用户的语录（从缓存中）
const getUserQuotes = (userId) => {
  return memberQuotes.value[userId] || []
}

// 获取用户论文
const fetchUserPublications = async (userId) => {
  // 如果已经缓存，直接返回
  if (memberPublications.value[userId]) {
    return memberPublications.value[userId]
  }

  try {
    const res = await publicationAPI.getUserPublications(userId, {
      pageNum: 1,
      pageSize: 5 // 只获取前5篇
    })
    if (res.code === 200) {
      memberPublications.value[userId] = res.data.records || []
      return memberPublications.value[userId]
    }
  } catch (error) {
    console.error('获取用户论文失败:', error)
  }
  return []
}

// 获取用户的论文（从缓存中）
const getUserPublications = (userId) => {
  return memberPublications.value[userId] || []
}

const getGroupMembers = (groupId) => {
  const groupData = allMembers.value.find(g => g.groupId === groupId)
  return groupData ? groupData.members : []
}

const animatePlanets = () => {
  gsap.to('.planet', {
    y: '-=20',
    duration: 2,
    repeat: -1,
    yoyo: true,
    ease: 'sine.inOut',
    stagger: 0.2
  })
}

const animateOrbits = () => {
  // 轨道旋转动画
  gsap.to('.satellite-orbit', {
    rotation: 360,
    duration: 60,
    repeat: -1,
    ease: 'none',
    stagger: 0.5
  })
}

const getSatelliteStyle = (index, total, group) => {
  const angle = (index / total) * 2 * Math.PI - Math.PI / 2
  const orbitSize = getOrbitSize(group)
  const radius = orbitSize / 2 // 轨道半径

  return {
    left: `calc(50% + ${Math.cos(angle) * radius}px)`,
    top: `calc(50% + ${Math.sin(angle) * radius}px)`,
    transform: 'translate(-50%, -50%)',
    animationDelay: `${index * 0.1}s`
  }
}

const handleMouseEnter = (memberId, event) => {
  // 找到对应的成员数据
  let memberData = null
  for (const group of allMembers.value) {
    const member = group.members.find(m => m.userId === memberId)
    if (member) {
      memberData = { ...member, groupId: group.groupId }
      break
    }
  }

  if (memberData) {
    hoveredMember.value = memberData
    isPaused.value[memberId] = true

    // 获取用户的语录
    fetchUserQuotes(memberId)

    // 获取用户的论文
    fetchUserPublications(memberId)

    // 暂停该小球所在轨道的动画
    const satelliteElement = event.target.closest('.member-satellite')
    if (satelliteElement) {
      satelliteElement.style.animationPlayState = 'paused'

      // 暂停整个轨道并记录
      const orbit = satelliteElement.closest('.satellite-orbit')
      if (orbit) {
        pausedOrbit.value = orbit
        gsap.killTweensOf(orbit)
        orbit.style.animationPlayState = 'paused'
      }

      // 暂停头像反向旋转
      const avatar = satelliteElement.querySelector('.member-avatar')
      if (avatar) {
        avatar.style.animationPlayState = 'paused'
      }

      // 计算悬浮框位置 - 基于小球元素位置
      const satelliteRect = satelliteElement.getBoundingClientRect()
      const tooltipWidth = 320
      const tooltipHeight = 400
      const gap = 5  // 悬浮框与小球的间隙
      const margin = 10  // 边界安全距离

      // 悬浮框左边缘 = 小球右边缘 + 间隙
      let left = satelliteRect.right + gap
      // 悬浮框上边缘 = 小球中心 - 悬浮框一半高度
      let top = satelliteRect.top + satelliteRect.height / 2 - tooltipHeight / 2

      console.warn('📍 基于小球定位', {
        satelliteRight: satelliteRect.right,
        satelliteTop: satelliteRect.top,
        left,
        top,
        gap
      })

      // 检查右边界 - 如果右侧放不下，放到小球左侧
      if (left + tooltipWidth > window.innerWidth - margin) {
        left = satelliteRect.left - tooltipWidth - gap
        console.log('移动到小球左侧')
      }

      // 检查左边界
      if (left < margin) {
        left = margin
      }

      // 不检查上下边界 - 允许悬浮框部分超出窗口
      // 用户可以滚动页面查看完整内容

      tooltipPosition.value = {
        top: `${top}px`,
        left: `${left}px`
      }

      // 延迟检查实际渲染位置
      setTimeout(() => {
        const tooltipEl = document.querySelector('.member-tooltip')
        if (tooltipEl) {
          const rect = tooltipEl.getBoundingClientRect()
          console.log('✅ 实际渲染位置:', {
            设置的left: left,
            实际left: rect.left,
            差异: rect.left - left,
            设置的top: top,
            实际top: rect.top,
            差异: rect.top - top
          })
        }
      }, 100)
    }
  }
}

const handleMouseLeave = (memberId, event) => {
  // 鼠标离开小球，延迟隐藏悬浮框（给用户时间移动到悬浮框上）
  // 清除之前的定时器
  if (tooltipHideTimeout.value) {
    clearTimeout(tooltipHideTimeout.value)
  }

  // 设置150ms延迟后隐藏悬浮框
  tooltipHideTimeout.value = setTimeout(() => {
    hoveredMember.value = null
    isPaused.value[memberId] = false

    // 恢复动画
    const satelliteElement = event.target.closest('.member-satellite')
    if (satelliteElement) {
      satelliteElement.style.animationPlayState = 'running'

      // 恢复轨道旋转
      const orbit = satelliteElement.closest('.satellite-orbit')
      if (orbit) {
        orbit.style.animationPlayState = 'running'
        // 重新启动GSAP动画
        gsap.to(orbit, {
          rotation: 360,
          duration: 60,
          repeat: -1,
          ease: 'none'
        })
      }

      // 恢复头像反向旋转
      const avatar = satelliteElement.querySelector('.member-avatar')
      if (avatar) {
        avatar.style.animationPlayState = 'running'
      }
    }
  }, 150) // 150ms延迟，给用户足够的时间移动到悬浮框
}

// 星球悬浮框事件处理
const handlePlanetMouseEnter = (group, event) => {
  hoveredPlanet.value = group

  // 计算悬浮框位置
  const planetElement = event.target
  const planetRect = planetElement.getBoundingClientRect()

  const margin = 15
  const tooltipWidth = 280
  const tooltipHeight = 120

  // 默认显示在星球右侧
  let left = planetRect.right + margin
  let top = planetRect.top + planetRect.height / 2 - tooltipHeight / 2

  // 如果右侧空间不够，显示在左侧
  if (left + tooltipWidth > window.innerWidth - margin) {
    left = planetRect.left - tooltipWidth - margin
  }

  // 如果顶部空间不够，向下调整
  if (top < margin) {
    top = margin
  }

  // 如果底部空间不够，向上调整
  if (top + tooltipHeight > window.innerHeight - margin) {
    top = window.innerHeight - tooltipHeight - margin
  }

  planetTooltipPosition.value = {
    top: `${top}px`,
    left: `${left}px`
  }
}

const handlePlanetMouseLeave = () => {
  // 延迟隐藏，让用户有时间移动到悬浮框上
  setTimeout(() => {
    hoveredPlanet.value = null
  }, 150)
}

const handlePlanetTooltipEnter = () => {
  // 鼠标进入悬浮框，取消隐藏
}

const handlePlanetTooltipLeave = () => {
  // 鼠标离开悬浮框，立即隐藏
  hoveredPlanet.value = null
}

// 单击星球 - 移动视图到该星球
const handlePlanetClick = (groupId, event) => {
  // 阻止事件冒泡，避免触发视口的拖拽
  event.stopPropagation()

  // 清除之前的定时器
  if (planetClickTimeout.value) {
    clearTimeout(planetClickTimeout.value)
  }

  // 标记已点击，延迟执行以等待是否双击
  isPlanetClicked.value = true

  // 300ms 后执行单击操作
  planetClickTimeout.value = setTimeout(() => {
    // 如果没有被双击取消，则执行单击操作
    if (isPlanetClicked.value) {
      moveViewToPlanet(groupId)
      isPlanetClicked.value = false
    }
  }, 300)
}

// 双击星球 - 跳转到星球详情页
const handlePlanetDbClick = (groupId, event) => {
  // 阻止事件冒泡
  event.stopPropagation()

  // 取消单击操作
  isPlanetClicked.value = false
  if (planetClickTimeout.value) {
    clearTimeout(planetClickTimeout.value)
  }

  // 跳转到星球详情页
  router.push(`/planet/${groupId}`)
}

// 移动视图中心到指定星球
const moveViewToPlanet = (groupId) => {
  // 获取星球位置
  const planetElement = document.querySelector(`.planet-${groupId}`)
  if (!planetElement) return

  // 获取星球在画布上的位置（百分比转换为像素）
  const planetWrapper = planetElement.closest('.planet-wrapper')
  if (!planetWrapper) return

  // 星球位置（CSS中定义的百分比）
  let planetLeftPercent = 0
  let planetTopPercent = 0

  // 根据 CSS 定义获取位置
  if (groupId === 1) {
    planetLeftPercent = 20
    planetTopPercent = 57
  } else if (groupId === 2) {
    planetLeftPercent = 80
    planetTopPercent = 57
  } else if (groupId === 3) {
    planetLeftPercent = 50
    planetTopPercent = 30
  }

  // 转换为像素坐标
  const planetX = (planetLeftPercent / 100) * CANVAS_SIZE
  const planetY = (planetTopPercent / 100) * CANVAS_SIZE

  // 计算需要移动的偏移量
  // 目标：让星球中心 (planetX, planetY) 移到视图中心
  // 当前视图中心在画布上的位置 = (CANVAS_SIZE/2 - canvasPosition.x/zoomLevel, CANVAS_SIZE/2 - canvasPosition.y/zoomLevel)
  // 需要的偏移 = (CANVAS_SIZE/2 - planetX, CANVAS_SIZE/2 - planetY) * zoomLevel

  const canvasCenterX = CANVAS_SIZE / 2
  const canvasCenterY = CANVAS_SIZE / 2

  const targetX = (canvasCenterX - planetX) * zoomLevel.value
  const targetY = (canvasCenterY - planetY) * zoomLevel.value

  // 直接跳转，无动画
  canvasPosition.value = { x: targetX, y: targetY }
}

const goToPlanet = (id) => {
  router.push(`/planet/${id}`)
}

const goToUser = (userId) => {
  router.push(`/user/${userId}`)
}

// 点击小星球跳转到用户主页
const handleMemberClick = (userId, event) => {
  event.stopPropagation() // 阻止冒泡，避免触发画布拖拽
  goToUser(userId)
}

// 悬浮框鼠标进入 - 取消隐藏定时器，保持悬浮框显示
const handleTooltipEnter = () => {
  // 取消隐藏定时器
  if (tooltipHideTimeout.value) {
    clearTimeout(tooltipHideTimeout.value)
    tooltipHideTimeout.value = null
  }
}

// 悬浮框鼠标离开 - 恢复动画并隐藏
const handleTooltipLeave = () => {
  if (hoveredMember.value) {
    const memberId = hoveredMember.value.userId

    // 清除hoveredMember
    hoveredMember.value = null
    isPaused.value[memberId] = false

    // 恢复轨道旋转
    if (pausedOrbit.value) {
      pausedOrbit.value.style.animationPlayState = 'running'
      // 重新启动GSAP动画
      gsap.to(pausedOrbit.value, {
        rotation: 360,
        duration: 60,
        repeat: -1,
        ease: 'none'
      })
      pausedOrbit.value = null
    }

    // 恢复所有成员卫星和头像的动画
    const allSatellites = document.querySelectorAll('.member-satellite')
    allSatellites.forEach(satellite => {
      satellite.style.animationPlayState = 'running'
      const avatar = satellite.querySelector('.member-avatar')
      if (avatar) {
        avatar.style.animationPlayState = 'running'
      }
    })
  }
}

// 计算星球大小（基于成员数量）
const getPlanetSize = (group) => {
  const memberCount = group.studentCount || 0
  // 基础大小 50px，每增加 1 个成员增加 20px，最大 600px
  const size = Math.min(50 + memberCount * 20, 600)
  return size
}

// 计算轨道大小（基于星球大小）
const getOrbitSize = (group) => {
  const planetSize = getPlanetSize(group)
  const memberCount = group.studentCount || 0
  // 轨道直径 = 星球直径 + 基础间距 + 成员数量额外间距
  // 基础间距 250px，每增加1个成员增加 20px，确保有足够空间放置更多成员
  const extraSpace = Math.min(memberCount * 20, 400)
  return planetSize + 250 + extraSpace
}

// 计算成员小球大小（基于活跃度）
const getMemberSize = (member) => {
  const activityScore = member.activityScore || 0
  // 基础大小 30px，每 15 点活跃度增加 1px，最大 300px
  const size = Math.min(30 + Math.floor(activityScore / 15), 300)
  console.log(`${member.nickname || member.username}: 活跃度=${activityScore}, 大小=${size}px`)
  return size
}

// 处理页面缩放
const handleZoom = (delta) => {
  const newZoom = zoomLevel.value + delta
  if (newZoom >= 0.5 && newZoom <= 2) {
    zoomLevel.value = Number(newZoom.toFixed(1))
  }
}

const handleWheelZoom = (event) => {
  if (event.ctrlKey) {
    event.preventDefault()
    const delta = event.deltaY > 0 ? -0.1 : 0.1
    handleZoom(delta)
  }
}

// 计算画布的 transform 样式
const containerStyle = computed(() => {
  return {
    transform: `translate(${canvasPosition.value.x}px, ${canvasPosition.value.y}px) scale(${zoomLevel.value})`,
    transformOrigin: 'center center'
  }
})

// 鼠标按下 - 开始拖拽
const handleMouseDown = (event) => {
  // 只响应左键
  if (event.button !== 0) return

  isDragging.value = true
  dragStart.value = {
    x: event.clientX - canvasPosition.value.x,
    y: event.clientY - canvasPosition.value.y
  }

  document.body.style.cursor = 'grabbing'
}

// 鼠标移动 - 拖拽画布
const handleMouseMove = (event) => {
  if (!isDragging.value) return

  event.preventDefault()

  // 计算新的位置
  let newX = event.clientX - dragStart.value.x
  let newY = event.clientY - dragStart.value.y

  // 不限制边界，允许自由拖拽
  canvasPosition.value = { x: newX, y: newY }
}

// 鼠标松开 - 停止拖拽
const handleMouseUp = () => {
  if (isDragging.value) {
    isDragging.value = false
    document.body.style.cursor = ''
  }
}

// 双击复位视图
const resetView = () => {
  canvasPosition.value = { x: 0, y: 0 }
  zoomLevel.value = 0.5
}
</script>

<style scoped lang="scss">
.galaxy-container {
  position: relative;
  width: 100%;
  height: 100vh;
  background: linear-gradient(180deg, #0a0a1a 0%, #1a1a3e 50%, #2a1a4e 100%);
  overflow: hidden;
  animation: fadeIn 0.8s ease-out;
}

.starfield {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image:
    radial-gradient(2px 2px at 20px 30px, #eee, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 40px 70px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 50px 160px, #ddd, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 90px 40px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 130px 80px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 160px 120px, #ddd, rgba(0,0,0,0));
  background-repeat: repeat;
  background-size: 200px 200px;
  animation: twinkle 5s infinite;
  pointer-events: none;
}

@keyframes twinkle {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

// 视口容器
.galaxy-viewport {
  position: relative;
  width: 100%;
  height: 100%;
  cursor: grab;
  user-select: none;

  &:active {
    cursor: grabbing;
  }
}

// 虚拟画布
.planets-container {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 3000px;
  height: 3000px;
  margin-top: -1500px; // 负高度的一半
  margin-left: -1500px; // 负宽度的一半
  transform-origin: center center;
  transition: transform 0.1s ease-out;
  will-change: transform;
  // 调试边框（可选）
  // border: 2px dashed rgba(255, 255, 255, 0.1);
}

.planet-wrapper {
  position: absolute;
  display: flex;
  align-items: center;
  justify-content: center;

  // 第一个星球 - 左侧
  &:nth-child(1) {
    top: 57%;
    left: 20%;
    transform: translate(-50%, -50%);
  }

  // 第二个星球 - 右侧
  &:nth-child(2) {
    top: 57%;
    left: 80%;
    transform: translate(-50%, -50%);
  }

  // 第三个星球 - 上方
  &:nth-child(3) {
    top: 30%;
    left: 50%;
    transform: translate(-50%, -50%);
  }
}

.planet {
  position: relative;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow:
    inset -30px -30px 50px rgba(0, 0, 0, 0.4),
    0 0 80px rgba(255, 255, 255, 0.2),
    0 0 120px rgba(102, 126, 234, 0.3);
  transition: all 0.5s cubic-bezier(0.4, 0, 0.2, 1);
  animation: float 6s ease-in-out infinite;
  z-index: 10;

  &::before {
    content: '';
    position: absolute;
    top: 15px;
    left: 25px;
    width: 50px;
    height: 25px;
    background: rgba(255, 255, 255, 0.4);
    border-radius: 50%;
    filter: blur(8px);
    transition: all 0.5s ease;
  }

  &::after {
    content: '';
    position: absolute;
    top: -10px;
    left: -10px;
    right: -10px;
    bottom: -10px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(102, 126, 234, 0.1) 0%, transparent 70%);
    opacity: 0;
    transition: opacity 0.5s ease;
  }

  &:hover {
    transform: scale(1.15) translateY(-10px);
    box-shadow:
      inset -30px -30px 50px rgba(0, 0, 0, 0.4),
      0 0 120px rgba(255, 255, 255, 0.5),
      0 0 180px rgba(102, 126, 234, 0.6),
      0 20px 60px rgba(0, 0, 0, 0.4);

    &::before {
      background: rgba(255, 255, 255, 0.6);
      transform: scale(1.2);
    }

    &::after {
      opacity: 1;
    }
  }
}

@keyframes float {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-20px) rotate(2deg);
  }
}

.planet-image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 50%;
  z-index: 0;
  pointer-events: none;
}

.planet-name {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  text-shadow: 0 4px 8px rgba(0, 0, 0, 0.6), 0 2px 4px rgba(0, 0, 0, 0.4);
  margin-bottom: 10px;
  letter-spacing: 1px;
  z-index: 1;
  position: relative;
  transition: all 0.3s ease;
}

.planet-size {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
  font-weight: 600;
  letter-spacing: 0.5px;
  z-index: 1;
  position: relative;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
}

.planet:hover {
  .planet-name {
    transform: scale(1.1);
  }

  .planet-size {
    transform: scale(1.05);
  }
}

// 成员轨道系统
.satellite-orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 320px;
  height: 320px;
  border: 1px dashed rgba(255, 255, 255, 0.15);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
}

.member-satellite {
  position: absolute;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  pointer-events: auto;
  z-index: 20;

  &:active {
    transform: translate(-50%, -50%) scale(1.15) !important;
  }

  &.paused {
    animation-play-state: paused !important;
  }

  &::before {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 4px;
    height: 4px;
    background: rgba(255, 255, 255, 0.6);
    border-radius: 50%;
    transform: translate(-50%, -50%);
    transition: all 0.3s ease;
  }

  .member-avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid rgba(255, 255, 255, 0.6);
    box-shadow: 0 0 12px rgba(102, 126, 234, 0.5);
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    animation: counter-rotate 60s linear infinite;
    border-radius: 50%;
    background-color: #667eea;
    overflow: hidden;
    position: relative;

    .avatar-text {
      color: white;
      font-weight: 700;
      font-size: 18px;
      text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
    }
  }

  &:hover {
    z-index: 100;
    transform: translate(-50%, -50%) scale(1.3) !important;

    &::before {
      width: 6px;
      height: 6px;
      background: rgba(102, 126, 234, 0.8);
    }

    .member-avatar {
      box-shadow: 0 0 25px rgba(102, 126, 234, 1);
      animation-play-state: paused;
      border-color: #667eea;
    }
  }
}

@keyframes counter-rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(-360deg);
  }
}

// 成员悬浮框
.member-tooltip {
  position: fixed;
  width: 320px;
  background: linear-gradient(135deg, rgba(30, 30, 50, 0.98) 0%, rgba(40, 40, 70, 0.98) 100%);
  backdrop-filter: blur(20px);
  border-radius: 16px;
  padding: 0;
  box-shadow: 0 15px 50px rgba(0, 0, 0, 0.5), 0 0 30px rgba(102, 126, 234, 0.3);
  border: 1px solid rgba(102, 126, 234, 0.3);
  z-index: 10000;
  animation: tooltipFadeIn 0.3s ease-out;
  overflow: hidden;
  pointer-events: auto;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  }
}

@keyframes tooltipFadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.tooltip-header {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);

  .el-avatar {
    border: 3px solid rgba(102, 126, 234, 0.5);
    box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
  }

  .member-info {
    flex: 1;

    .member-name {
      font-size: 18px;
      font-weight: 700;
      color: #fff;
      margin-bottom: 5px;
      letter-spacing: 0.5px;
    }

    .member-title {
      font-size: 13px;
      color: rgba(255, 255, 255, 0.7);
      font-weight: 500;
    }
  }
}

.tooltip-body {
  padding: 20px;

  .info-item {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 15px;
    padding: 10px 12px;
    background: rgba(102, 126, 234, 0.1);
    border-radius: 8px;
    border-left: 3px solid #667eea;

    .el-icon {
      font-size: 18px;
      color: #667eea;
    }

    span {
      font-size: 14px;
      color: rgba(255, 255, 255, 0.9);
      font-weight: 500;
    }
  }

  .bio-section,
  .motto-section,
  .quotes-section,
  .publications-section {
    margin-bottom: 15px;

    &:last-child {
      margin-bottom: 0;
    }
  }

  .bio-label,
  .motto-label,
  .quotes-label,
  .publications-label {
    font-size: 12px;
    font-weight: 700;
    color: rgba(255, 255, 255, 0.6);
    margin-bottom: 8px;
    letter-spacing: 1px;
    text-transform: uppercase;
  }

  .bio-content {
    font-size: 14px;
    color: rgba(255, 255, 255, 0.85);
    line-height: 1.6;
    padding: 12px;
    background: rgba(255, 255, 255, 0.05);
    border-radius: 8px;
  }

  .quotes-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .quote-item {
    font-size: 14px;
    color: rgba(255, 255, 255, 0.9);
    line-height: 1.6;
    padding: 10px 12px;
    background: rgba(102, 126, 234, 0.08);
    border-radius: 6px;
    border-left: 3px solid #667eea;
    font-style: italic;
  }

  .quotes-more {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.5);
    text-align: center;
    padding: 4px;
    font-style: italic;
  }

  .publications-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .publication-item {
    padding: 10px 12px;
    background: rgba(102, 126, 234, 0.08);
    border-radius: 6px;
    border-left: 3px solid #667eea;
  }

  .publication-title {
    font-size: 13px;
    color: rgba(255, 255, 255, 0.9);
    line-height: 1.5;
    margin-bottom: 8px;
    font-weight: 500;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .publication-author-order {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;

    :deep(.el-tag) {
      height: 20px;
      line-height: 18px;
      padding: 0 6px;
      font-size: 11px;
      border: none;
    }
  }

  .publications-more {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.5);
    text-align: center;
    padding: 4px;
    font-style: italic;
  }

  .motto-content {
    font-size: 15px;
    color: #f093fb;
    line-height: 1.6;
    font-style: italic;
    padding: 12px;
    background: linear-gradient(135deg, rgba(240, 147, 251, 0.1) 0%, rgba(102, 126, 234, 0.1) 100%);
    border-radius: 8px;
    border-left: 3px solid #f093fb;
  }
}

.tooltip-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 20px;
  background: rgba(0, 0, 0, 0.2);
  border-top: 1px solid rgba(255, 255, 255, 0.1);

  .activity-score {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    color: #f5ba5a;
    font-weight: 600;

    .el-icon {
      font-size: 16px;
    }
  }

  .el-button {
    padding: 8px 16px;
    font-size: 13px;
    font-weight: 600;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border: none;
    box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 6px 18px rgba(102, 126, 234, 0.4);
    }
  }
}

// 星球悬浮框
.planet-tooltip {
  position: fixed;
  width: 280px;
  background: linear-gradient(135deg, rgba(30, 30, 50, 0.98) 0%, rgba(40, 40, 70, 0.98) 100%);
  backdrop-filter: blur(20px);
  border-radius: 16px;
  padding: 0;
  box-shadow: 0 15px 50px rgba(0, 0, 0, 0.5), 0 0 30px rgba(102, 126, 234, 0.3);
  border: 1px solid rgba(102, 126, 234, 0.3);
  z-index: 10000;
  animation: tooltipFadeIn 0.3s ease-out;
  overflow: hidden;
  pointer-events: auto;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  }
}

.planet-tooltip-header {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.planet-tooltip-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 3px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
  flex-shrink: 0;
  background-color: #667eea;

  span {
    font-size: 24px;
    font-weight: 700;
    color: #fff;
    text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
  }
}

.planet-tooltip-info {
  flex: 1;
}

.planet-tooltip-name {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 5px;
  letter-spacing: 0.5px;
}

.planet-tooltip-count {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
  font-weight: 500;
}

.planet-tooltip-body {
  padding: 20px;
}

.planet-tooltip-description {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.6;
  padding: 12px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  border-left: 3px solid #667eea;
}

// 缩放控制
.zoom-controls {
  position: fixed;
  top: 20px;
  right: 20px;
  z-index: 1000;
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-end;

  .el-button-group {
    background: rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(10px);
    padding: 5px;
    border-radius: 12px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);

    .el-button {
      background: rgba(102, 126, 234, 0.2);
      border: none;
      color: white;
      font-weight: 600;
      transition: all 0.3s ease;

      &:hover:not(:disabled) {
        background: rgba(102, 126, 234, 0.4);
        transform: scale(1.1);
      }

      &:disabled {
        opacity: 0.4;
        cursor: not-allowed;
      }
    }
  }

  .zoom-tip {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.7);
    background: rgba(0, 0, 0, 0.3);
    padding: 8px 12px;
    border-radius: 8px;
    backdrop-filter: blur(10px);
    font-weight: 500;
  }
}
</style>

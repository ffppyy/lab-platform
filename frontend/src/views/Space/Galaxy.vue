<template>
  <div class="galaxy-container" @wheel="handleWheelZoom">
    <!-- 星空背景 -->
    <div class="starfield"></div>

    <!-- 页面标题 -->
    <div class="galaxy-title">星际空间</div>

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
  router.push(`/app/planet/${groupId}`)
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
  router.push(`/app/planet/${id}`)
}

const goToUser = (userId) => {
  router.push(`/app/user/${userId}`)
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
/**
 * Galaxy Page - Immersive Cosmic Observatory
 * A stunning visualization of academic cosmos with nebula effects
 */

@import url('https://fonts.googleapis.com/css2?family=Cinzel:wght@400;500;600;700&family=Noto+Serif+SC:wght@400;500;600;700&display=swap');

.galaxy-container {
  // 新版变量
  --stellar-gold: #d4a853;
  --stellar-gold-bright: #f0c674;
  --stellar-gold-soft: rgba(212, 168, 83, 0.12);
  --stellar-gold-glow: rgba(212, 168, 83, 0.5);
  --stellar-cyan: #64d8e8;
  --stellar-purple: #a855f7;
  --stellar-pink: #ec4899;
  --cosmos-void: #050510;
  --cosmos-deep: #0a0a1a;
  --cosmos-nebula: #1a1030;
  --scholarly-serif: 'Cinzel', 'Noto Serif SC', serif;
  --nav-height: 64px;

  // 兼容旧变量名
  --scholarly-gold: #d4a853;
  --scholarly-gold-soft: rgba(212, 168, 83, 0.12);
  --scholarly-gold-glow: rgba(212, 168, 83, 0.5);

  position: relative;
  width: 100%;
  height: calc(100vh - var(--nav-height));
  background:
    radial-gradient(ellipse 120% 80% at 20% 80%, rgba(100, 216, 232, 0.08) 0%, transparent 50%),
    radial-gradient(ellipse 100% 60% at 80% 20%, rgba(168, 85, 247, 0.1) 0%, transparent 40%),
    radial-gradient(ellipse 80% 50% at 50% 50%, rgba(212, 168, 83, 0.05) 0%, transparent 50%),
    linear-gradient(180deg, var(--cosmos-void) 0%, var(--cosmos-deep) 40%, var(--cosmos-nebula) 100%);
  overflow: hidden;
}

// 多层星空背景
.starfield {
  position: absolute;
  top: 0;
  left: 0;
  width: 200%;
  height: 200%;
  pointer-events: none;

  // 远景星星 - 小而密集
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background-image:
      radial-gradient(1px 1px at 10% 20%, rgba(255,255,255,0.8), transparent),
      radial-gradient(1px 1px at 20% 50%, var(--stellar-gold-bright), transparent),
      radial-gradient(1px 1px at 30% 10%, rgba(255,255,255,0.6), transparent),
      radial-gradient(1px 1px at 40% 80%, var(--stellar-cyan), transparent),
      radial-gradient(1px 1px at 50% 30%, rgba(255,255,255,0.7), transparent),
      radial-gradient(1px 1px at 60% 70%, var(--stellar-gold), transparent),
      radial-gradient(1px 1px at 70% 40%, rgba(255,255,255,0.5), transparent),
      radial-gradient(1px 1px at 80% 90%, var(--stellar-purple), transparent),
      radial-gradient(1px 1px at 90% 60%, rgba(255,255,255,0.8), transparent),
      radial-gradient(1px 1px at 15% 85%, var(--stellar-gold-bright), transparent),
      radial-gradient(1px 1px at 25% 15%, rgba(255,255,255,0.6), transparent),
      radial-gradient(1px 1px at 35% 55%, var(--stellar-cyan), transparent),
      radial-gradient(1px 1px at 45% 35%, rgba(255,255,255,0.4), transparent),
      radial-gradient(1px 1px at 55% 95%, var(--stellar-gold), transparent),
      radial-gradient(1px 1px at 65% 25%, rgba(255,255,255,0.7), transparent),
      radial-gradient(1px 1px at 75% 75%, var(--stellar-purple), transparent),
      radial-gradient(1px 1px at 85% 5%, rgba(255,255,255,0.5), transparent),
      radial-gradient(1px 1px at 95% 45%, var(--stellar-gold-bright), transparent);
    background-size: 400px 400px;
    animation: drift-slow 120s linear infinite;
    opacity: 0.9;
  }

  // 中景星星 - 中等大小
  &::after {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background-image:
      radial-gradient(2px 2px at 5% 15%, var(--stellar-gold-bright), transparent),
      radial-gradient(2px 2px at 25% 45%, rgba(255,255,255,0.9), transparent),
      radial-gradient(2px 2px at 45% 85%, var(--stellar-cyan), transparent),
      radial-gradient(2px 2px at 65% 25%, rgba(255,255,255,0.8), transparent),
      radial-gradient(2px 2px at 85% 65%, var(--stellar-gold), transparent),
      radial-gradient(2px 2px at 15% 75%, var(--stellar-purple), transparent),
      radial-gradient(2px 2px at 35% 5%, rgba(255,255,255,0.7), transparent),
      radial-gradient(2px 2px at 55% 55%, var(--stellar-gold-bright), transparent),
      radial-gradient(2px 2px at 75% 95%, var(--stellar-cyan), transparent),
      radial-gradient(2px 2px at 95% 35%, rgba(255,255,255,0.9), transparent);
    background-size: 600px 600px;
    animation: drift-medium 90s linear infinite reverse, twinkle 4s ease-in-out infinite;
    opacity: 0.8;
  }
}

@keyframes drift-slow {
  from { transform: translate(0, 0); }
  to { transform: translate(-200px, -200px); }
}

@keyframes drift-medium {
  from { transform: translate(0, 0); }
  to { transform: translate(-150px, -100px); }
}

@keyframes twinkle {
  0%, 100% { opacity: 0.8; }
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

  // 星云效果层
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background:
      radial-gradient(ellipse 60% 40% at 30% 70%, rgba(168, 85, 247, 0.15) 0%, transparent 60%),
      radial-gradient(ellipse 50% 30% at 70% 30%, rgba(100, 216, 232, 0.12) 0%, transparent 50%),
      radial-gradient(ellipse 40% 50% at 50% 50%, rgba(212, 168, 83, 0.08) 0%, transparent 40%);
    pointer-events: none;
    animation: nebula-pulse 15s ease-in-out infinite;
    z-index: 1;
  }
}

@keyframes nebula-pulse {
  0%, 100% { opacity: 0.6; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.05); }
}

// 虚拟画布
.planets-container {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 3000px;
  height: 3000px;
  margin-top: -1500px;
  margin-left: -1500px;
  transform-origin: center center;
  transition: transform 0.1s ease-out;
  will-change: transform;
  z-index: 10;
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
  z-index: 10;
  transition: all 0.5s cubic-bezier(0.4, 0, 0.2, 1);
  animation: planet-float 8s ease-in-out infinite;

  // 核心发光
  box-shadow:
    inset -20px -20px 40px rgba(0, 0, 0, 0.5),
    inset 10px 10px 30px rgba(255, 255, 255, 0.1),
    0 0 60px var(--stellar-gold-glow),
    0 0 100px rgba(212, 168, 83, 0.3),
    0 0 140px rgba(212, 168, 83, 0.15);

  // 大气层光晕
  &::before {
    content: '';
    position: absolute;
    inset: -20px;
    border-radius: 50%;
    background: radial-gradient(circle,
      rgba(212, 168, 83, 0.2) 0%,
      rgba(212, 168, 83, 0.1) 30%,
      transparent 70%);
    animation: atmosphere-pulse 4s ease-in-out infinite;
    pointer-events: none;
  }

  // 表面高光
  &::after {
    content: '';
    position: absolute;
    top: 8%;
    left: 15%;
    width: 35%;
    height: 20%;
    background: linear-gradient(135deg,
      rgba(255, 255, 255, 0.4) 0%,
      rgba(255, 255, 255, 0.1) 50%,
      transparent 100%);
    border-radius: 50%;
    filter: blur(4px);
    pointer-events: none;
  }

  &:hover {
    transform: scale(1.2) translateY(-15px);
    box-shadow:
      inset -20px -20px 40px rgba(0, 0, 0, 0.5),
      inset 10px 10px 30px rgba(255, 255, 255, 0.15),
      0 0 80px var(--stellar-gold-glow),
      0 0 150px rgba(212, 168, 83, 0.5),
      0 0 200px rgba(212, 168, 83, 0.25),
      0 30px 60px rgba(0, 0, 0, 0.5);

    &::before {
      inset: -30px;
      background: radial-gradient(circle,
        rgba(212, 168, 83, 0.35) 0%,
        rgba(212, 168, 83, 0.15) 40%,
        transparent 70%);
    }
  }
}

@keyframes planet-float {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  25% {
    transform: translateY(-15px) rotate(1deg);
  }
  50% {
    transform: translateY(-25px) rotate(0deg);
  }
  75% {
    transform: translateY(-10px) rotate(-1deg);
  }
}

@keyframes atmosphere-pulse {
  0%, 100% { opacity: 0.8; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.05); }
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
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;

  // 轨道光环效果
  background: transparent;
  border: 1px solid transparent;
  box-shadow:
    inset 0 0 20px rgba(212, 168, 83, 0.1),
    0 0 1px rgba(212, 168, 83, 0.3);

  // 轨道虚线效果
  &::before {
    content: '';
    position: absolute;
    inset: -1px;
    border-radius: 50%;
    border: 1px dashed rgba(212, 168, 83, 0.2);
    animation: orbit-glow 8s linear infinite;
  }
}

@keyframes orbit-glow {
  0%, 100% { border-color: rgba(212, 168, 83, 0.15); }
  50% { border-color: rgba(212, 168, 83, 0.35); }
}

.member-satellite {
  position: absolute;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  pointer-events: auto;
  z-index: 20;

  &:active {
    transform: translate(-50%, -50%) scale(1.15) !important;
  }

  &.paused {
    animation-play-state: paused !important;
  }

  // 轨迹光点
  &::before {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 6px;
    height: 6px;
    background: radial-gradient(circle, var(--stellar-gold-bright) 0%, var(--stellar-gold) 50%, transparent 100%);
    border-radius: 50%;
    transform: translate(-50%, -50%);
    opacity: 0;
    transition: all 0.3s ease;
  }

  // 尾迹效果
  &::after {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 30px;
    height: 2px;
    background: linear-gradient(90deg, var(--stellar-gold-glow), transparent);
    transform: translate(-100%, -50%);
    opacity: 0.4;
    filter: blur(1px);
    pointer-events: none;
  }

  .member-avatar {
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid var(--stellar-gold);
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
    animation: counter-rotate 60s linear infinite;
    border-radius: 50%;
    background: linear-gradient(135deg, var(--stellar-gold) 0%, #e8c97a 100%);
    overflow: hidden;
    position: relative;

    // 头像发光
    box-shadow:
      0 0 15px var(--stellar-gold-glow),
      0 0 30px rgba(212, 168, 83, 0.2),
      inset 0 0 10px rgba(255, 255, 255, 0.1);

    .avatar-text {
      color: white;
      font-family: var(--scholarly-serif);
      font-weight: 700;
      font-size: 16px;
      text-shadow: 0 2px 4px rgba(0, 0, 0, 0.4);
      letter-spacing: 1px;
    }
  }

  &:hover {
    z-index: 100;
    transform: translate(-50%, -50%) scale(1.4) !important;

    &::before {
      opacity: 1;
      width: 10px;
      height: 10px;
    }

    &::after {
      opacity: 0;
    }

    .member-avatar {
      animation-play-state: paused;
      border-color: var(--stellar-gold-bright);
      box-shadow:
        0 0 25px var(--stellar-gold),
        0 0 50px var(--stellar-gold-glow),
        0 0 80px rgba(212, 168, 83, 0.3),
        inset 0 0 15px rgba(255, 255, 255, 0.2);
    }
  }
}

@keyframes counter-rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(-360deg); }
}

// 成员悬浮框
.member-tooltip {
  position: fixed;
  width: 340px;
  background:
    linear-gradient(135deg, rgba(10, 10, 20, 0.95) 0%, rgba(20, 15, 35, 0.95) 100%);
  backdrop-filter: blur(25px) saturate(180%);
  border-radius: 20px;
  padding: 0;
  z-index: 200;
  animation: tooltip-emerge 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
  pointer-events: auto;

  // 外层光晕
  box-shadow:
    0 25px 80px rgba(0, 0, 0, 0.6),
    0 0 40px rgba(212, 168, 83, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.1);

  // 顶部金色光带
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg,
      transparent 0%,
      var(--stellar-gold) 20%,
      var(--stellar-gold-bright) 50%,
      var(--stellar-gold) 80%,
      transparent 100%);
  }

  // 边框光效
  &::after {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: 20px;
    border: 1px solid rgba(212, 168, 83, 0.25);
    pointer-events: none;
  }
}

@keyframes tooltip-emerge {
  from {
    opacity: 0;
    transform: translateY(10px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.tooltip-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px;
  background:
    linear-gradient(135deg,
      rgba(212, 168, 83, 0.12) 0%,
      rgba(212, 168, 83, 0.04) 100%);
  border-bottom: 1px solid rgba(212, 168, 83, 0.15);
  position: relative;

  // 背景纹理
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: radial-gradient(circle at 2px 2px, rgba(212, 168, 83, 0.05) 1px, transparent 1px);
    background-size: 20px 20px;
    pointer-events: none;
  }

  .el-avatar {
    border: 3px solid var(--stellar-gold);
    box-shadow:
      0 0 20px var(--stellar-gold-glow),
      0 8px 25px rgba(0, 0, 0, 0.4);
    flex-shrink: 0;
    position: relative;
    z-index: 1;
  }

  .member-info {
    flex: 1;
    position: relative;
    z-index: 1;

    .member-name {
      font-family: var(--scholarly-serif);
      font-size: 20px;
      font-weight: 600;
      color: #fff;
      margin-bottom: 6px;
      letter-spacing: 0.5px;
      text-shadow: 0 2px 10px rgba(0, 0, 0, 0.5);
    }

    .member-title {
      font-size: 13px;
      color: var(--stellar-gold-bright);
      font-weight: 500;
      letter-spacing: 0.5px;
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
    background: var(--scholarly-gold-soft);
    border-radius: 8px;
    border-left: 3px solid var(--scholarly-gold);

    .el-icon {
      font-size: 18px;
      color: var(--scholarly-gold);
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
    font-family: var(--scholarly-serif);
    font-size: 12px;
    font-weight: 600;
    color: var(--scholarly-gold);
    margin-bottom: 8px;
    letter-spacing: 1px;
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
    background: var(--scholarly-gold-soft);
    border-radius: 6px;
    border-left: 3px solid var(--scholarly-gold);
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
    background: var(--scholarly-gold-soft);
    border-radius: 6px;
    border-left: 3px solid var(--scholarly-gold);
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
    font-family: var(--scholarly-serif);
    font-size: 15px;
    color: var(--scholarly-gold);
    line-height: 1.6;
    font-style: italic;
    padding: 12px;
    background: var(--scholarly-gold-soft);
    border-radius: 8px;
    border-left: 3px solid var(--scholarly-gold);
  }
}

.tooltip-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 20px;
  background: rgba(0, 0, 0, 0.2);
  border-top: 1px solid rgba(201, 169, 98, 0.2);

  .activity-score {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    color: var(--scholarly-gold);
    font-weight: 600;

    .el-icon {
      font-size: 16px;
    }
  }

  .el-button {
    padding: 8px 16px;
    font-size: 13px;
    font-weight: 600;
    background: linear-gradient(135deg, var(--scholarly-gold) 0%, #d4af37 100%);
    border: none;
    box-shadow: 0 4px 12px var(--scholarly-gold-glow);
    border-radius: 20px;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 6px 18px var(--scholarly-gold-glow);
    }
  }
}

// 星球悬浮框
.planet-tooltip {
  position: fixed;
  width: 280px;
  background: linear-gradient(135deg, rgba(20, 20, 30, 0.98) 0%, rgba(30, 30, 45, 0.98) 100%);
  backdrop-filter: blur(20px);
  border-radius: 16px;
  padding: 0;
  box-shadow: 0 15px 50px rgba(0, 0, 0, 0.5), 0 0 30px var(--scholarly-gold-glow);
  border: 1px solid rgba(201, 169, 98, 0.3);
  z-index: 200;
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
    background: linear-gradient(90deg, var(--scholarly-gold) 0%, #d4af37 50%, #e8c97a 100%);
  }
}

.planet-tooltip-header {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px;
  background: linear-gradient(135deg, var(--scholarly-gold-soft) 0%, rgba(201, 169, 98, 0.08) 100%);
  border-bottom: 1px solid rgba(201, 169, 98, 0.2);
}

.planet-tooltip-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 3px solid var(--scholarly-gold);
  box-shadow: 0 4px 15px var(--scholarly-gold-glow);
  flex-shrink: 0;
  background: linear-gradient(135deg, var(--scholarly-gold) 0%, #d4af37 100%);

  span {
    font-family: var(--scholarly-serif);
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
  font-family: var(--scholarly-serif);
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  margin-bottom: 5px;
}

.planet-tooltip-count {
  font-size: 13px;
  color: var(--scholarly-gold);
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
  border-left: 3px solid var(--scholarly-gold);
}

// 缩放控制
.zoom-controls {
  position: absolute;
  top: 24px;
  right: 24px;
  z-index: 100;
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-end;

  .el-button-group {
    background: rgba(10, 10, 20, 0.8);
    backdrop-filter: blur(20px) saturate(180%);
    padding: 6px;
    border-radius: 24px;
    border: 1px solid rgba(212, 168, 83, 0.2);
    box-shadow:
      0 10px 40px rgba(0, 0, 0, 0.4),
      inset 0 1px 0 rgba(255, 255, 255, 0.05);

    .el-button {
      background: transparent;
      border: none;
      color: rgba(255, 255, 255, 0.9);
      font-weight: 600;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      border-radius: 18px;
      margin: 0 2px;

      &:hover:not(:disabled) {
        background: var(--stellar-gold-soft);
        color: var(--stellar-gold-bright);
        transform: scale(1.05);
        box-shadow: 0 0 20px var(--stellar-gold-glow);
      }

      &:disabled {
        opacity: 0.3;
        cursor: not-allowed;
      }
    }
  }

  .zoom-tip {
    font-size: 11px;
    color: rgba(255, 255, 255, 0.7);
    background: rgba(10, 10, 20, 0.7);
    padding: 10px 16px;
    border-radius: 20px;
    backdrop-filter: blur(15px);
    font-weight: 500;
    border: 1px solid rgba(212, 168, 83, 0.15);
    letter-spacing: 0.3px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);

    &:first-of-type {
      animation: tip-glow 3s ease-in-out infinite;
    }
  }
}

@keyframes tip-glow {
  0%, 100% { border-color: rgba(212, 168, 83, 0.15); }
  50% { border-color: rgba(212, 168, 83, 0.35); }
}

// 页面标题
.galaxy-title {
  position: absolute;
  top: 24px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  font-family: var(--scholarly-serif);
  font-size: 28px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.9);
  letter-spacing: 8px;
  text-transform: uppercase;
  text-shadow:
    0 0 30px var(--stellar-gold-glow),
    0 4px 20px rgba(0, 0, 0, 0.5);

  &::after {
    content: '';
    display: block;
    width: 60%;
    height: 2px;
    margin: 12px auto 0;
    background: linear-gradient(90deg, transparent, var(--stellar-gold), transparent);
  }
}
</style>

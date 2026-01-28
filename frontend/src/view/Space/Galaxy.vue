<template>
  <!-- Hero Banner -->
  <Swiper :src="heroImage" :Ripple="true">
    <div class="banner-box">
      <div class="title">星际空间</div>
      <div class="info">
        <span><el-icon><ChromeFilled /></el-icon> {{ groups.length }} 个星球</span>
        <span><el-icon><User /></el-icon> {{ totalMembers }} 位成员</span>
      </div>
      <p class="subtitle">探索学术宇宙，发现每一颗闪耀的星</p>
    </div>
  </Swiper>

  <!-- Galaxy Preview Section -->
  <div class="galaxy-preview">
    <!-- Animated galaxy background -->
    <div class="galaxy-bg">
      <div class="galaxy-spiral"></div>
      <div class="galaxy-core"></div>
      <div class="galaxy-stars"></div>
      <div class="galaxy-dust"></div>
    </div>

    <!-- Preview content -->
    <div class="preview-content">
      <div class="preview-stats">
        <div class="stat-item" v-for="(group, index) in groups" :key="group.id">
          <span class="stat-count">{{ group.studentCount || 0 }}</span>
          <span class="stat-name">{{ group.name }}</span>
        </div>
      </div>

      <button class="explore-btn" @click="enterExploreMode">
        <span class="btn-text">开始探索</span>
        <span class="btn-icon">
          <el-icon><Promotion /></el-icon>
        </span>
        <div class="btn-glow"></div>
      </button>

      <p class="preview-hint">点击进入沉浸式星际探索</p>
    </div>
  </div>

  <!-- Fullscreen Galaxy Explorer -->
  <Teleport to="body">
    <Transition name="galaxy-fade">
      <div v-if="isExploring" class="galaxy-fullscreen" @wheel="handleWheelZoom">
        <!-- Close button -->
        <button class="galaxy-close" @click="exitExploreMode">
          <el-icon><Close /></el-icon>
          <span>退出探索</span>
        </button>

        <!-- Star field background -->
        <div class="starfield"></div>

        <!-- Zoom controls -->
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
              Reset
            </el-button>
          </el-button-group>
          <div class="zoom-tip">Drag to move | Ctrl + Scroll to zoom | Double-click to reset</div>
          <div class="zoom-tip">Click planet to center | Double-click planet for details | Click satellite for member page</div>
        </div>

        <!-- Planet container - virtual canvas -->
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
          <!-- Planet (Team/Group) -->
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
            <!-- Image overlay for text readability -->
            <div v-if="group.image" class="planet-image-overlay"></div>
          </div>

          <!-- Member satellite orbit system -->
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
              <!-- Satellite (member avatar) -->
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

    <!-- Member info tooltip - outside galaxy-viewport to avoid transform issues -->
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
          <div class="bio-label">Bio</div>
          <div class="bio-content">{{ hoveredMember.bio }}</div>
        </div>

        <!-- Quotes -->
        <div v-if="getUserQuotes(hoveredMember.userId).length > 0" class="quotes-section">
          <div class="quotes-label">Quotes</div>
          <div class="quotes-list">
            <div
              v-for="quote in getUserQuotes(hoveredMember.userId).slice(0, 2)"
              :key="quote.id"
              class="quote-item"
            >
              "{{ quote.content }}"
            </div>
            <div v-if="getUserQuotes(hoveredMember.userId).length > 2" class="quotes-more">
              {{ getUserQuotes(hoveredMember.userId).length - 2 }} more...
            </div>
          </div>
        </div>

        <!-- Publications -->
        <div v-if="getUserPublications(hoveredMember.userId).length > 0" class="publications-section">
          <div class="publications-label">Publications</div>
          <div class="publications-list">
            <div
              v-for="pub in getUserPublications(hoveredMember.userId).slice(0, 3)"
              :key="pub.id"
              class="publication-item"
            >
              <div class="publication-title">{{ pub.title }}</div>
              <div class="publication-author-order">
                <el-tag size="small" type="info">Author #{{ pub.authorOrder || 1 }}</el-tag>
                <el-tag v-if="pub.isFirstAuthor" size="small" type="success">First Author</el-tag>
                <el-tag v-if="pub.isCorrespondingAuthor" size="small" type="warning">Corresponding</el-tag>
              </div>
            </div>
            <div v-if="getUserPublications(hoveredMember.userId).length > 3" class="publications-more">
              {{ getUserPublications(hoveredMember.userId).length - 3 }} more...
            </div>
          </div>
        </div>

        <div v-if="hoveredMember.motto" class="motto-section">
          <div class="motto-label">Motto</div>
          <div class="motto-content">"{{ hoveredMember.motto }}"</div>
        </div>
      </div>
      <div class="tooltip-footer">
        <div class="activity-score">
          <el-icon><Star /></el-icon>
          <span>Activity: {{ hoveredMember.activityScore || 0 }}</span>
        </div>
        <el-button
          type="primary"
          size="small"
          @click="goToUser(hoveredMember.userId)"
        >
          View Profile
        </el-button>
      </div>
    </div>

    <!-- Planet info tooltip -->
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
          <div class="planet-tooltip-count">{{ hoveredPlanet.studentCount || 0 }} members</div>
        </div>
      </div>
      <div class="planet-tooltip-body">
        <div v-if="hoveredPlanet.description" class="planet-tooltip-description">
          {{ hoveredPlanet.description }}
        </div>
      </div>
    </div>

        <!-- Planet Explorer Modal (nested teleport) -->
        <Teleport to="body">
          <Transition name="explorer-fade">
            <div v-if="explorerPlanet" class="planet-explorer-overlay" @click.self="closeExplorer">
              <div class="explorer-container">
                <!-- Close button -->
                <button class="explorer-close" @click="closeExplorer">
                  <el-icon><Close /></el-icon>
                </button>

                <!-- Planet display -->
                <div class="explorer-planet-wrapper">
                  <div
                    class="explorer-planet"
                    :style="{
                      background: explorerPlanet.image
                        ? `url(${explorerPlanet.image}) center/cover no-repeat, ${explorerPlanet.color}`
                        : explorerPlanet.color
                    }"
                  >
                    <div v-if="explorerPlanet.image" class="explorer-planet-overlay"></div>
                  </div>

                  <!-- Orbiting members -->
                  <div class="explorer-orbit">
                    <div
                      v-for="(member, index) in getGroupMembers(explorerPlanet.id)"
                      :key="member.userId"
                      class="explorer-satellite"
                      :style="getExplorerSatelliteStyle(index, getGroupMembers(explorerPlanet.id).length)"
                      @click="goToUser(member.userId)"
                    >
                      <el-avatar
                        :size="50"
                        :src="member.avatar"
                        class="explorer-avatar"
                      >
                        {{ (member.nickname || member.username || '?').charAt(0) }}
                      </el-avatar>
                      <div class="explorer-member-name">{{ member.nickname || member.username }}</div>
                    </div>
                  </div>
                </div>

                <!-- Planet info -->
                <div class="explorer-info">
                  <h2 class="explorer-title">{{ explorerPlanet.name }}</h2>
                  <p class="explorer-count">
                    <el-icon><User /></el-icon>
                    {{ explorerPlanet.studentCount || 0 }} 位成员
                  </p>
                  <p v-if="explorerPlanet.description" class="explorer-description">
                    {{ explorerPlanet.description }}
                  </p>
                  <el-button type="primary" size="large" @click="goToPlanetDetail(explorerPlanet.id)">
                    <el-icon><View /></el-icon>
                    查看详情
                  </el-button>
                </div>
              </div>
            </div>
          </Transition>
        </Teleport>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, type Ref } from 'vue'
import { useRouter } from 'vue-router'
import { gsap } from 'gsap'
import { spaceAPI } from '@/api/Space'
import { publicationAPI } from '@/api/Publication'
import { Compass, Star, ZoomIn, ZoomOut, User, ChromeFilled, Close, View, Promotion } from '@element-plus/icons-vue'
import type { Planet, PlanetMember, UserQuote } from '@/types/Space'
import type { Publication } from '@/types/Publication'

interface GroupData extends Planet {
  studentCount?: number
  image?: string
  color?: string
}

interface MemberData extends PlanetMember {
  avatar?: string
  username?: string
  grade?: string
  researchDirection?: string
  bio?: string
  motto?: string
  activityScore?: number
}

interface GroupMembers {
  groupId: number
  members: MemberData[]
}

const router = useRouter()

// Hero 背景图 - 宇宙星空
const heroImage = 'https://images.unsplash.com/photo-1462331940025-496dfbfc7564?w=1920&q=80'

// Explore mode state
const isExploring = ref(false)

const groups: Ref<GroupData[]> = ref([])
const allMembers: Ref<GroupMembers[]> = ref([])

// 计算总成员数
const totalMembers = computed(() => {
  return allMembers.value.reduce((sum, g) => sum + g.members.length, 0)
})
const planetsRef = ref<HTMLElement>()
const hoveredMember: Ref<MemberData | null> = ref(null)
const hoveredPlanet: Ref<GroupData | null> = ref(null)
const tooltipPosition = ref({ top: '0px', left: '0px' })
const planetTooltipPosition = ref({ top: '0px', left: '0px' })
const isPaused: Ref<Record<number, boolean>> = ref({})
const zoomLevel = ref(0.5)
const pausedOrbit: Ref<HTMLElement | null> = ref(null)
const memberQuotes: Ref<Record<number, UserQuote[]>> = ref({})
const memberPublications: Ref<Record<number, Publication[]>> = ref({})

// Canvas drag related
const isDragging = ref(false)
const dragStart = ref({ x: 0, y: 0 })
const canvasPosition = ref({ x: 0, y: 0 })
const CANVAS_SIZE = 3000

// Planet click related
const planetClickTimeout: Ref<ReturnType<typeof setTimeout> | null> = ref(null)
const isPlanetClicked = ref(false)
const tooltipHideTimeout: Ref<ReturnType<typeof setTimeout> | null> = ref(null)

// Planet Explorer
const explorerPlanet: Ref<GroupData | null> = ref(null)

onMounted(async () => {
  // Get team data
  const res = await spaceAPI.getGalaxy()
  if (res.code === 200) {
    groups.value = res.data as unknown as GroupData[]
  }

  // Get all member data
  await fetchAllMembers()

  // Start planet animations
  animatePlanets()

  // Start orbit animations
  animateOrbits()
})

const fetchAllMembers = async (): Promise<void> => {
  try {
    for (const group of groups.value) {
      const res = await spaceAPI.getPlanetMembers(group.id)
      if (res.code === 200) {
        allMembers.value.push({
          groupId: group.id,
          members: (res.data || []) as MemberData[]
        })
      }
    }
  } catch (error) {
    console.error('Failed to fetch member data:', error)
  }
}

// Fetch user quotes
const fetchUserQuotes = async (userId: number): Promise<UserQuote[]> => {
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
    console.error('Failed to fetch user quotes:', error)
  }
  return []
}

// Get user quotes from cache
const getUserQuotes = (userId: number): UserQuote[] => {
  return memberQuotes.value[userId] || []
}

// Fetch user publications
const fetchUserPublications = async (userId: number): Promise<Publication[]> => {
  if (memberPublications.value[userId]) {
    return memberPublications.value[userId]
  }

  try {
    const res = await publicationAPI.getUserPublications(userId, {
      pageNum: 1,
      pageSize: 5
    })
    if (res.code === 200) {
      memberPublications.value[userId] = res.data.records || []
      return memberPublications.value[userId]
    }
  } catch (error) {
    console.error('Failed to fetch user publications:', error)
  }
  return []
}

// Get user publications from cache
const getUserPublications = (userId: number): Publication[] => {
  return memberPublications.value[userId] || []
}

const getGroupMembers = (groupId: number): MemberData[] => {
  const groupData = allMembers.value.find(g => g.groupId === groupId)
  return groupData ? groupData.members : []
}

const animatePlanets = (): void => {
  gsap.to('.planet', {
    y: '-=20',
    duration: 2,
    repeat: -1,
    yoyo: true,
    ease: 'sine.inOut',
    stagger: 0.2
  })
}

const animateOrbits = (): void => {
  gsap.to('.satellite-orbit', {
    rotation: 360,
    duration: 60,
    repeat: -1,
    ease: 'none',
    stagger: 0.5
  })
}

const getSatelliteStyle = (index: number, total: number, group: GroupData): Record<string, string> => {
  const angle = (index / total) * 2 * Math.PI - Math.PI / 2
  const orbitSize = getOrbitSize(group)
  const radius = orbitSize / 2

  return {
    left: `calc(50% + ${Math.cos(angle) * radius}px)`,
    top: `calc(50% + ${Math.sin(angle) * radius}px)`,
    transform: 'translate(-50%, -50%)',
    animationDelay: `${index * 0.1}s`
  }
}

const handleMouseEnter = (memberId: number, event: MouseEvent): void => {
  let memberData: MemberData | null = null
  for (const group of allMembers.value) {
    const member = group.members.find(m => m.userId === memberId)
    if (member) {
      memberData = { ...member }
      break
    }
  }

  if (memberData) {
    hoveredMember.value = memberData
    isPaused.value[memberId] = true

    // Fetch user quotes
    fetchUserQuotes(memberId)

    // Fetch user publications
    fetchUserPublications(memberId)

    // Pause orbit animation
    const satelliteElement = (event.target as HTMLElement).closest('.member-satellite')
    if (satelliteElement) {
      (satelliteElement as HTMLElement).style.animationPlayState = 'paused'

      const orbit = satelliteElement.closest('.satellite-orbit')
      if (orbit) {
        pausedOrbit.value = orbit as HTMLElement
        gsap.killTweensOf(orbit)
        ;(orbit as HTMLElement).style.animationPlayState = 'paused'
      }

      const avatar = satelliteElement.querySelector('.member-avatar')
      if (avatar) {
        (avatar as HTMLElement).style.animationPlayState = 'paused'
      }

      // Calculate tooltip position
      const satelliteRect = satelliteElement.getBoundingClientRect()
      const tooltipWidth = 320
      const tooltipHeight = 400
      const gap = 5
      const margin = 10

      let left = satelliteRect.right + gap
      let top = satelliteRect.top + satelliteRect.height / 2 - tooltipHeight / 2

      if (left + tooltipWidth > window.innerWidth - margin) {
        left = satelliteRect.left - tooltipWidth - gap
      }

      if (left < margin) {
        left = margin
      }

      tooltipPosition.value = {
        top: `${top}px`,
        left: `${left}px`
      }
    }
  }
}

const handleMouseLeave = (memberId: number, event: MouseEvent): void => {
  if (tooltipHideTimeout.value) {
    clearTimeout(tooltipHideTimeout.value)
  }

  tooltipHideTimeout.value = setTimeout(() => {
    hoveredMember.value = null
    isPaused.value[memberId] = false

    const satelliteElement = (event.target as HTMLElement).closest('.member-satellite')
    if (satelliteElement) {
      (satelliteElement as HTMLElement).style.animationPlayState = 'running'

      const orbit = satelliteElement.closest('.satellite-orbit')
      if (orbit) {
        (orbit as HTMLElement).style.animationPlayState = 'running'
        gsap.to(orbit, {
          rotation: 360,
          duration: 60,
          repeat: -1,
          ease: 'none'
        })
      }

      const avatar = satelliteElement.querySelector('.member-avatar')
      if (avatar) {
        (avatar as HTMLElement).style.animationPlayState = 'running'
      }
    }
  }, 150)
}

// Planet tooltip handlers
const handlePlanetMouseEnter = (group: GroupData, event: MouseEvent): void => {
  hoveredPlanet.value = group

  const planetElement = event.target as HTMLElement
  const planetRect = planetElement.getBoundingClientRect()

  const margin = 15
  const tooltipWidth = 280
  const tooltipHeight = 120

  let left = planetRect.right + margin
  let top = planetRect.top + planetRect.height / 2 - tooltipHeight / 2

  if (left + tooltipWidth > window.innerWidth - margin) {
    left = planetRect.left - tooltipWidth - margin
  }

  if (top < margin) {
    top = margin
  }

  if (top + tooltipHeight > window.innerHeight - margin) {
    top = window.innerHeight - tooltipHeight - margin
  }

  planetTooltipPosition.value = {
    top: `${top}px`,
    left: `${left}px`
  }
}

const handlePlanetMouseLeave = (): void => {
  setTimeout(() => {
    hoveredPlanet.value = null
  }, 150)
}

const handlePlanetTooltipEnter = (): void => {
  // Keep tooltip visible
}

const handlePlanetTooltipLeave = (): void => {
  hoveredPlanet.value = null
}

// Single click planet - move view to planet
const handlePlanetClick = (groupId: number, event: MouseEvent): void => {
  event.stopPropagation()

  if (planetClickTimeout.value) {
    clearTimeout(planetClickTimeout.value)
  }

  isPlanetClicked.value = true

  planetClickTimeout.value = setTimeout(() => {
    if (isPlanetClicked.value) {
      moveViewToPlanet(groupId)
      isPlanetClicked.value = false
    }
  }, 300)
}

// Double click planet - open planet explorer
const handlePlanetDbClick = (groupId: number, event: MouseEvent): void => {
  event.stopPropagation()

  isPlanetClicked.value = false
  if (planetClickTimeout.value) {
    clearTimeout(planetClickTimeout.value)
  }

  // Find the group and open explorer
  const group = groups.value.find(g => g.id === groupId)
  if (group) {
    openExplorer(group)
  }
}

// Move view center to specified planet
const moveViewToPlanet = (groupId: number): void => {
  const planetElement = document.querySelector(`.planet-${groupId}`)
  if (!planetElement) return

  const planetWrapper = planetElement.closest('.planet-wrapper')
  if (!planetWrapper) return

  let planetLeftPercent = 0
  let planetTopPercent = 0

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

  const planetX = (planetLeftPercent / 100) * CANVAS_SIZE
  const planetY = (planetTopPercent / 100) * CANVAS_SIZE

  const canvasCenterX = CANVAS_SIZE / 2
  const canvasCenterY = CANVAS_SIZE / 2

  const targetX = (canvasCenterX - planetX) * zoomLevel.value
  const targetY = (canvasCenterY - planetY) * zoomLevel.value

  canvasPosition.value = { x: targetX, y: targetY }
}

const goToUser = (userId: number): void => {
  router.push(`/lab/user/${userId}`)
}

// Click satellite to navigate to user homepage
const handleMemberClick = (userId: number, event: MouseEvent): void => {
  event.stopPropagation()
  goToUser(userId)
}

// Tooltip mouse enter - cancel hide timeout
const handleTooltipEnter = (): void => {
  if (tooltipHideTimeout.value) {
    clearTimeout(tooltipHideTimeout.value)
    tooltipHideTimeout.value = null
  }
}

// Tooltip mouse leave - resume animation and hide
const handleTooltipLeave = (): void => {
  if (hoveredMember.value) {
    const memberId = hoveredMember.value.userId

    hoveredMember.value = null
    isPaused.value[memberId] = false

    if (pausedOrbit.value) {
      pausedOrbit.value.style.animationPlayState = 'running'
      gsap.to(pausedOrbit.value, {
        rotation: 360,
        duration: 60,
        repeat: -1,
        ease: 'none'
      })
      pausedOrbit.value = null
    }

    const allSatellites = document.querySelectorAll('.member-satellite')
    allSatellites.forEach(satellite => {
      (satellite as HTMLElement).style.animationPlayState = 'running'
      const avatar = satellite.querySelector('.member-avatar')
      if (avatar) {
        (avatar as HTMLElement).style.animationPlayState = 'running'
      }
    })
  }
}

// Calculate planet size based on member count
const getPlanetSize = (group: GroupData): number => {
  const memberCount = group.studentCount || 0
  const size = Math.min(50 + memberCount * 20, 600)
  return size
}

// Calculate orbit size based on planet size
const getOrbitSize = (group: GroupData): number => {
  const planetSize = getPlanetSize(group)
  const memberCount = group.studentCount || 0
  const extraSpace = Math.min(memberCount * 20, 400)
  return planetSize + 250 + extraSpace
}

// Calculate member satellite size based on activity
const getMemberSize = (member: MemberData): number => {
  const activityScore = member.activityScore || 0
  const size = Math.min(30 + Math.floor(activityScore / 15), 300)
  return size
}

// Handle zoom
const handleZoom = (delta: number): void => {
  const newZoom = zoomLevel.value + delta
  if (newZoom >= 0.5 && newZoom <= 2) {
    zoomLevel.value = Number(newZoom.toFixed(1))
  }
}

const handleWheelZoom = (event: WheelEvent): void => {
  if (event.ctrlKey) {
    event.preventDefault()
    const delta = event.deltaY > 0 ? -0.1 : 0.1
    handleZoom(delta)
  }
}

// Compute canvas transform style
const containerStyle = computed(() => {
  return {
    transform: `translate(${canvasPosition.value.x}px, ${canvasPosition.value.y}px) scale(${zoomLevel.value})`,
    transformOrigin: 'center center'
  }
})

// Mouse down - start dragging
const handleMouseDown = (event: MouseEvent): void => {
  if (event.button !== 0) return

  isDragging.value = true
  dragStart.value = {
    x: event.clientX - canvasPosition.value.x,
    y: event.clientY - canvasPosition.value.y
  }

  document.body.style.cursor = 'grabbing'
}

// Mouse move - drag canvas
const handleMouseMove = (event: MouseEvent): void => {
  if (!isDragging.value) return

  event.preventDefault()

  const newX = event.clientX - dragStart.value.x
  const newY = event.clientY - dragStart.value.y

  canvasPosition.value = { x: newX, y: newY }
}

// Mouse up - stop dragging
const handleMouseUp = (): void => {
  if (isDragging.value) {
    isDragging.value = false
    document.body.style.cursor = ''
  }
}

// Double click to reset view
const resetView = (): void => {
  canvasPosition.value = { x: 0, y: 0 }
  zoomLevel.value = 0.5
}

// Enter fullscreen explore mode
const enterExploreMode = (): void => {
  isExploring.value = true
  document.body.style.overflow = 'hidden'
}

// Exit fullscreen explore mode
const exitExploreMode = (): void => {
  isExploring.value = false
  document.body.style.overflow = ''
  // Also close planet explorer if open
  explorerPlanet.value = null
}

// Open planet explorer
const openExplorer = (group: GroupData): void => {
  explorerPlanet.value = group
  hoveredPlanet.value = null
}

// Close planet explorer
const closeExplorer = (): void => {
  explorerPlanet.value = null
}

// Navigate to planet detail page
const goToPlanetDetail = (groupId: number): void => {
  closeExplorer()
  router.push(`/lab/planet/${groupId}`)
}

// Calculate satellite style for explorer view
const getExplorerSatelliteStyle = (index: number, total: number): Record<string, string> => {
  const angle = (index / total) * 2 * Math.PI - Math.PI / 2
  const radius = 220 // Fixed radius for explorer

  return {
    left: `calc(50% + ${Math.cos(angle) * radius}px)`,
    top: `calc(50% + ${Math.sin(angle) * radius}px)`,
    transform: 'translate(-50%, -50%)',
    animationDelay: `${index * 0.1}s`
  }
}
</script>

<style scoped lang="scss">
/**
 * Galaxy Page - Immersive Cosmic Observatory
 * A stunning visualization of academic cosmos with nebula effects
 */

@import url('https://fonts.googleapis.com/css2?family=Cinzel:wght@400;500;600;700&family=Noto+Serif+SC:wght@400;500;600;700&display=swap');
@import '@/styles/global.scss';

// Banner 样式
.banner-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.45);

  .title {
    color: #fff;
    font-size: 42px;
    font-weight: 700;
    margin-bottom: 20px;
    text-shadow: 0 0.1875rem 0.5rem #1c1f21;
    letter-spacing: 8px;
  }

  .info {
    display: flex;
    gap: 30px;
    font-size: 14px;
    margin-bottom: 20px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      color: #fff;

      .el-icon {
        padding: 6px;
        border-radius: 50%;
        color: #fff;
        font-size: 16px;
      }

      &:nth-child(1) .el-icon {
        background: linear-gradient(135deg, #6366f1, #8b5cf6);
      }

      &:nth-child(2) .el-icon {
        background: linear-gradient(135deg, #d4a853, #f0c674);
      }
    }
  }

  .subtitle {
    color: rgba(255, 255, 255, 0.85);
    font-size: 16px;
    letter-spacing: 2px;
    margin: 0;
  }
}

// Shared cosmos variables - apply to both preview and fullscreen
.galaxy-preview,
.galaxy-fullscreen {
  // Scholarly cosmos variables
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

  // Compatibility variables
  --scholarly-gold: #d4a853;
  --scholarly-gold-soft: rgba(212, 168, 83, 0.12);
  --scholarly-gold-glow: rgba(212, 168, 83, 0.5);
}

// Multi-layer starfield background
.starfield {
  position: absolute;
  top: 0;
  left: 0;
  width: 200%;
  height: 200%;
  pointer-events: none;

  // Far stars - small and dense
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

  // Mid-range stars - medium size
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

// Viewport container
.galaxy-viewport {
  position: relative;
  width: 100%;
  height: 100%;
  cursor: grab;
  user-select: none;

  &:active {
    cursor: grabbing;
  }

  // Nebula effect layer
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

// Virtual canvas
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

  // First planet - left side
  &:nth-child(1) {
    top: 57%;
    left: 20%;
    transform: translate(-50%, -50%);
  }

  // Second planet - right side
  &:nth-child(2) {
    top: 57%;
    left: 80%;
    transform: translate(-50%, -50%);
  }

  // Third planet - top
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

  // Core glow
  box-shadow:
    inset -20px -20px 40px rgba(0, 0, 0, 0.5),
    inset 10px 10px 30px rgba(255, 255, 255, 0.1),
    0 0 60px var(--stellar-gold-glow),
    0 0 100px rgba(212, 168, 83, 0.3),
    0 0 140px rgba(212, 168, 83, 0.15);

  // Atmosphere halo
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

  // Surface highlight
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

// Member orbit system
.satellite-orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;

  // Orbit ring effect
  background: transparent;
  border: 1px solid transparent;
  box-shadow:
    inset 0 0 20px rgba(212, 168, 83, 0.1),
    0 0 1px rgba(212, 168, 83, 0.3);

  // Orbit dashed line effect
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

  // Trail light point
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

  // Trail effect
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

    // Avatar glow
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

// Member tooltip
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

  // Outer halo
  box-shadow:
    0 25px 80px rgba(0, 0, 0, 0.6),
    0 0 40px rgba(212, 168, 83, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.1);

  // Top gold band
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

  // Border glow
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

  // Background texture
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

// Planet tooltip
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

@keyframes tooltipFadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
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

// Zoom controls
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

// Page title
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

// ==================== Planet Explorer Overlay ====================
.planet-explorer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(ellipse 80% 60% at 50% 50%, rgba(20, 10, 40, 0.95) 0%, rgba(5, 5, 15, 0.98) 100%);
  backdrop-filter: blur(20px);

  // Starfield background
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background-image:
      radial-gradient(2px 2px at 10% 20%, rgba(255,255,255,0.8), transparent),
      radial-gradient(2px 2px at 30% 70%, var(--stellar-gold-bright), transparent),
      radial-gradient(1px 1px at 50% 30%, rgba(255,255,255,0.6), transparent),
      radial-gradient(2px 2px at 70% 80%, var(--stellar-cyan), transparent),
      radial-gradient(1px 1px at 90% 40%, rgba(255,255,255,0.7), transparent),
      radial-gradient(2px 2px at 20% 90%, var(--stellar-purple), transparent),
      radial-gradient(1px 1px at 80% 10%, var(--stellar-gold), transparent);
    background-size: 500px 500px;
    animation: drift-slow 120s linear infinite;
    opacity: 0.6;
    pointer-events: none;
  }
}

.explorer-container {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 40px;
  padding: 60px;
  animation: explorer-appear 0.5s cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes explorer-appear {
  from {
    opacity: 0;
    transform: scale(0.8);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

.explorer-close {
  position: fixed;
  top: 30px;
  right: 30px;
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: rgba(255, 255, 255, 0.9);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
  backdrop-filter: blur(10px);
  z-index: 10000;

  .el-icon {
    font-size: 24px;
  }

  &:hover {
    background: rgba(255, 255, 255, 0.2);
    transform: scale(1.1) rotate(90deg);
    border-color: var(--stellar-gold);
    color: var(--stellar-gold);
  }
}

.explorer-planet-wrapper {
  position: relative;
  width: 500px;
  height: 500px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.explorer-planet {
  width: 200px;
  height: 200px;
  border-radius: 50%;
  position: relative;
  animation: explorer-planet-float 6s ease-in-out infinite;

  // Core glow
  box-shadow:
    inset -30px -30px 60px rgba(0, 0, 0, 0.5),
    inset 15px 15px 45px rgba(255, 255, 255, 0.1),
    0 0 80px var(--stellar-gold-glow),
    0 0 150px rgba(212, 168, 83, 0.4),
    0 0 250px rgba(212, 168, 83, 0.2);

  // Atmosphere halo
  &::before {
    content: '';
    position: absolute;
    inset: -40px;
    border-radius: 50%;
    background: radial-gradient(circle,
      rgba(212, 168, 83, 0.25) 0%,
      rgba(212, 168, 83, 0.12) 30%,
      transparent 70%);
    animation: atmosphere-pulse 4s ease-in-out infinite;
    pointer-events: none;
  }

  // Surface highlight
  &::after {
    content: '';
    position: absolute;
    top: 10%;
    left: 18%;
    width: 35%;
    height: 25%;
    background: linear-gradient(135deg,
      rgba(255, 255, 255, 0.5) 0%,
      rgba(255, 255, 255, 0.15) 50%,
      transparent 100%);
    border-radius: 50%;
    filter: blur(6px);
    pointer-events: none;
  }
}

@keyframes explorer-planet-float {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-20px);
  }
}

.explorer-planet-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.25);
  border-radius: 50%;
  z-index: 0;
  pointer-events: none;
}

.explorer-orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 500px;
  height: 500px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  pointer-events: none;

  // Orbit ring
  &::before {
    content: '';
    position: absolute;
    inset: 28px;
    border-radius: 50%;
    border: 1px dashed rgba(212, 168, 83, 0.3);
    animation: orbit-glow 8s linear infinite;
  }

  // Animated rotation
  animation: explorer-orbit-rotate 40s linear infinite;
}

@keyframes explorer-orbit-rotate {
  from { transform: translate(-50%, -50%) rotate(0deg); }
  to { transform: translate(-50%, -50%) rotate(360deg); }
}

.explorer-satellite {
  position: absolute;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  pointer-events: auto;
  transition: all 0.3s ease;
  animation: counter-rotate 40s linear infinite;

  &:hover {
    transform: translate(-50%, -50%) scale(1.2) !important;

    .explorer-avatar {
      border-color: var(--stellar-gold-bright);
      box-shadow:
        0 0 30px var(--stellar-gold),
        0 0 60px var(--stellar-gold-glow);
    }

    .explorer-member-name {
      opacity: 1;
      transform: translateY(0);
    }
  }
}

.explorer-avatar {
  border: 3px solid var(--stellar-gold);
  box-shadow:
    0 0 20px var(--stellar-gold-glow),
    0 0 40px rgba(212, 168, 83, 0.2);
  transition: all 0.3s ease;
  background: linear-gradient(135deg, var(--stellar-gold) 0%, #e8c97a 100%);
}

.explorer-member-name {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.9);
  font-weight: 500;
  text-align: center;
  white-space: nowrap;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.8);
  background: rgba(0, 0, 0, 0.5);
  padding: 4px 10px;
  border-radius: 12px;
  backdrop-filter: blur(5px);
  opacity: 0.7;
  transform: translateY(5px);
  transition: all 0.3s ease;
}

.explorer-info {
  text-align: center;
  z-index: 10;

  .explorer-title {
    font-family: var(--scholarly-serif);
    font-size: 36px;
    font-weight: 600;
    color: #fff;
    margin: 0 0 15px;
    letter-spacing: 4px;
    text-shadow:
      0 0 30px var(--stellar-gold-glow),
      0 4px 20px rgba(0, 0, 0, 0.5);
  }

  .explorer-count {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-size: 16px;
    color: var(--stellar-gold-bright);
    margin: 0 0 15px;

    .el-icon {
      font-size: 18px;
    }
  }

  .explorer-description {
    font-size: 15px;
    color: rgba(255, 255, 255, 0.75);
    line-height: 1.8;
    max-width: 500px;
    margin: 0 auto 25px;
  }

  .el-button {
    padding: 12px 32px;
    font-size: 15px;
    font-weight: 600;
    background: linear-gradient(135deg, var(--stellar-gold) 0%, #d4af37 100%);
    border: none;
    box-shadow: 0 8px 30px var(--stellar-gold-glow);
    border-radius: 25px;
    color: #1a1a2e;
    transition: all 0.3s ease;

    .el-icon {
      margin-right: 8px;
    }

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 12px 40px var(--stellar-gold-glow);
    }
  }
}

// Transition animations
.explorer-fade-enter-active {
  animation: explorer-fade-in 0.4s ease-out;
}

.explorer-fade-leave-active {
  animation: explorer-fade-out 0.3s ease-in;
}

@keyframes explorer-fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes explorer-fade-out {
  from {
    opacity: 1;
  }
  to {
    opacity: 0;
  }
}

// ==================== Galaxy Preview Section ====================
.galaxy-preview {
  position: relative;
  height: 600px;
  background: linear-gradient(180deg, #050510 0%, #0a0a1a 50%, #1a1030 100%);
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.galaxy-bg {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 500px;
  height: 500px;
  transform: translate(-50%, -50%);
}

.galaxy-spiral {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 400px;
  height: 400px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background:
    conic-gradient(
      from 0deg,
      transparent 0deg,
      rgba(212, 168, 83, 0.3) 30deg,
      transparent 60deg,
      rgba(168, 85, 247, 0.2) 90deg,
      transparent 120deg,
      rgba(100, 216, 232, 0.25) 150deg,
      transparent 180deg,
      rgba(212, 168, 83, 0.3) 210deg,
      transparent 240deg,
      rgba(168, 85, 247, 0.2) 270deg,
      transparent 300deg,
      rgba(100, 216, 232, 0.25) 330deg,
      transparent 360deg
    );
  animation: galaxy-rotate 60s linear infinite;
  filter: blur(20px);

  &::before {
    content: '';
    position: absolute;
    top: 10%;
    left: 10%;
    right: 10%;
    bottom: 10%;
    border-radius: 50%;
    background:
      conic-gradient(
        from 45deg,
        transparent 0deg,
        rgba(212, 168, 83, 0.4) 40deg,
        transparent 80deg,
        rgba(168, 85, 247, 0.3) 120deg,
        transparent 160deg,
        rgba(100, 216, 232, 0.35) 200deg,
        transparent 240deg,
        rgba(212, 168, 83, 0.4) 280deg,
        transparent 320deg,
        rgba(168, 85, 247, 0.3) 360deg
      );
    animation: galaxy-rotate 40s linear infinite reverse;
    filter: blur(15px);
  }
}

@keyframes galaxy-rotate {
  from { transform: translate(-50%, -50%) rotate(0deg); }
  to { transform: translate(-50%, -50%) rotate(360deg); }
}

.galaxy-core {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 80px;
  height: 80px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background: radial-gradient(circle,
    rgba(255, 255, 255, 0.9) 0%,
    rgba(212, 168, 83, 0.8) 20%,
    rgba(212, 168, 83, 0.4) 40%,
    transparent 70%);
  box-shadow:
    0 0 60px rgba(212, 168, 83, 0.6),
    0 0 120px rgba(212, 168, 83, 0.4),
    0 0 200px rgba(212, 168, 83, 0.2);
  animation: core-pulse 3s ease-in-out infinite;
}

@keyframes core-pulse {
  0%, 100% { transform: translate(-50%, -50%) scale(1); opacity: 0.9; }
  50% { transform: translate(-50%, -50%) scale(1.1); opacity: 1; }
}

.galaxy-stars {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image:
    radial-gradient(2px 2px at 20% 30%, rgba(255,255,255,0.8), transparent),
    radial-gradient(2px 2px at 40% 70%, rgba(212, 168, 83, 0.9), transparent),
    radial-gradient(1px 1px at 60% 20%, rgba(255,255,255,0.7), transparent),
    radial-gradient(2px 2px at 80% 50%, rgba(100, 216, 232, 0.8), transparent),
    radial-gradient(1px 1px at 30% 80%, rgba(168, 85, 247, 0.7), transparent),
    radial-gradient(2px 2px at 70% 90%, rgba(255,255,255,0.6), transparent),
    radial-gradient(1px 1px at 10% 60%, rgba(212, 168, 83, 0.8), transparent),
    radial-gradient(2px 2px at 90% 30%, rgba(255,255,255,0.9), transparent);
  background-size: 300px 300px;
  animation: stars-twinkle 4s ease-in-out infinite;
}

@keyframes stars-twinkle {
  0%, 100% { opacity: 0.7; }
  50% { opacity: 1; }
}

.galaxy-dust {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 350px;
  height: 350px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background:
    radial-gradient(ellipse 100% 60% at 50% 50%,
      rgba(168, 85, 247, 0.1) 0%,
      transparent 50%),
    radial-gradient(ellipse 60% 100% at 50% 50%,
      rgba(100, 216, 232, 0.08) 0%,
      transparent 50%);
  animation: galaxy-rotate 80s linear infinite;
  filter: blur(10px);
}

.preview-content {
  position: relative;
  z-index: 10;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 30px;
}

.preview-stats {
  display: flex;
  gap: 30px;
  margin-bottom: 40px;
  flex-wrap: wrap;
  justify-content: center;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  transition: all 0.3s ease;

  &:hover {
    transform: scale(1.1);

    .stat-count {
      text-shadow: 0 0 30px rgba(255, 255, 255, 0.8);
    }
  }
}

.stat-count {
  font-size: 36px;
  font-weight: 700;
  color: #fff;
  line-height: 1;
  text-shadow: 0 0 20px rgba(255, 255, 255, 0.3);
  transition: text-shadow 0.3s ease;
}

.stat-name {
  font-size: 14px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 1px;
}

.explore-btn {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 50px;
  background: transparent;
  border: 2px solid rgba(255, 255, 255, 0.5);
  border-radius: 50px;
  cursor: pointer;
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: none;

  .btn-text {
    font-family: var(--scholarly-serif);
    font-size: 18px;
    font-weight: 600;
    color: #fff;
    letter-spacing: 2px;
    z-index: 1;
  }

  .btn-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    color: #fff;
    z-index: 1;
    transition: transform 0.3s ease;
  }

  .btn-glow {
    position: absolute;
    top: 50%;
    left: 50%;
    width: 100%;
    height: 100%;
    background: radial-gradient(circle, rgba(255,255,255,0.3) 0%, transparent 70%);
    transform: translate(-50%, -50%) scale(0);
    transition: transform 0.5s ease;
  }

  &:hover {
    transform: translateY(-3px);
    border-color: rgba(255, 255, 255, 0.8);
    background: rgba(255, 255, 255, 0.1);

    .btn-icon {
      transform: translateX(5px);
    }

    .btn-glow {
      transform: translate(-50%, -50%) scale(2);
    }
  }

  &:active {
    transform: translateY(-2px) scale(1.02);
  }
}

.preview-hint {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.5);
  letter-spacing: 1px;
  margin: 0;
}

// ==================== Fullscreen Galaxy Explorer ====================
.galaxy-fullscreen {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9998;
  background:
    radial-gradient(ellipse 120% 80% at 20% 80%, rgba(100, 216, 232, 0.08) 0%, transparent 50%),
    radial-gradient(ellipse 100% 60% at 80% 20%, rgba(168, 85, 247, 0.1) 0%, transparent 40%),
    radial-gradient(ellipse 80% 50% at 50% 50%, rgba(212, 168, 83, 0.05) 0%, transparent 50%),
    linear-gradient(180deg, #050510 0%, #0a0a1a 40%, #1a1030 100%);
  overflow: hidden;
}

.galaxy-close {
  position: fixed;
  top: 20px;
  left: 20px;
  z-index: 10001;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 24px;
  background: rgba(10, 10, 20, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 30px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;

  .el-icon {
    font-size: 18px;
  }

  &:hover {
    background: rgba(255, 255, 255, 0.1);
    border-color: var(--stellar-gold);
    color: var(--stellar-gold);
    transform: translateX(-5px);
  }
}

// Galaxy fade transition
.galaxy-fade-enter-active {
  animation: galaxy-fade-in 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}

.galaxy-fade-leave-active {
  animation: galaxy-fade-out 0.4s ease-in;
}

@keyframes galaxy-fade-in {
  from {
    opacity: 0;
    transform: scale(1.1);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@keyframes galaxy-fade-out {
  from {
    opacity: 1;
    transform: scale(1);
  }
  to {
    opacity: 0;
    transform: scale(0.95);
  }
}

// ==================== 移动端适配 ====================
@media (max-width: 900px) {
  .space-banner {
    padding: 30px 16px 50px;
    min-height: 350px;

    .banner-content {
      gap: 20px;

      .banner-headline {
        font-size: 10px;
        padding: 6px 16px;
      }

      .banner-title {
        font-size: 32px;

        .title-highlight {
          font-size: 36px;
        }
      }

      .banner-subtitle {
        font-size: 14px;
      }
    }

    .banner-stats {
      gap: 30px;
      margin-top: 20px;

      .stat-value {
        font-size: 28px;
      }

      .stat-label {
        font-size: 11px;
      }
    }
  }

  // 星球移动端适配
  .planet-wrapper {
    // 调整星球位置，确保完整显示
    &:nth-child(1) {
      top: 55%;
      left: 25%;
    }

    &:nth-child(2) {
      top: 55%;
      left: 75%;
    }

    &:nth-child(3) {
      top: 25%;
      left: 50%;
    }
  }

  .planet {
    width: 150px;
    height: 150px;

    &::before {
      inset: -15px;
    }
  }

  .planet-name {
    font-size: 15px;
    margin-bottom: 6px;
  }

  .planet-size {
    font-size: 11px;
  }

  .satellite-orbit {
    width: 240px;
    height: 240px;
  }

  .member-satellite {
    width: 32px;
    height: 32px;

    img {
      width: 100%;
      height: 100%;
    }
  }

  .galaxy-preview-section {
    padding: 60px 16px;

    .preview-badge {
      font-size: 10px;
      padding: 8px 18px;
    }

    .preview-title {
      font-size: 28px;
      margin-bottom: 20px;
    }

    .preview-subtitle {
      font-size: 14px;
    }
  }

  .preview-stats {
    gap: 20px;
    margin-bottom: 30px;

    .stat-count {
      font-size: 28px;
    }

    .stat-name {
      font-size: 12px;
    }
  }

  .explore-btn {
    padding: 14px 36px;

    .btn-text {
      font-size: 15px;
    }

    .btn-icon {
      font-size: 18px;
    }
  }

  .preview-hint {
    font-size: 12px;
  }

  // 全屏模式移动端
  .galaxy-fullscreen {
    .galaxy-close {
      top: 16px;
      left: 16px;
      padding: 10px 18px;
      font-size: 13px;

      .el-icon {
        font-size: 16px;
      }
    }

    .zoom-controls {
      top: 16px;
      right: 16px;
      gap: 8px;

      .el-button-group {
        padding: 4px;
        border-radius: 20px;

        .el-button {
          font-size: 12px;
          padding: 6px 10px;
        }
      }

      .zoom-tip {
        font-size: 10px;
        padding: 8px 12px;
        max-width: 200px;
        text-align: right;

        &:first-of-type {
          display: none; // 隐藏第一个提示，节省空间
        }
      }
    }
  }
}

@media (max-width: 600px) {
  .space-banner {
    padding: 24px 12px 40px;
    min-height: 300px;

    .banner-content {
      .banner-headline {
        font-size: 9px;
        padding: 5px 12px;
      }

      .banner-title {
        font-size: 26px;
        line-height: 1.3;

        .title-highlight {
          font-size: 30px;
        }
      }

      .banner-subtitle {
        font-size: 13px;
      }
    }

    .banner-stats {
      flex-wrap: wrap;
      gap: 16px;
      padding: 0 10px;

      .stat-item {
        flex: 1;
        min-width: 80px;
      }

      .stat-value {
        font-size: 24px;
      }

      .stat-label {
        font-size: 10px;
      }
    }
  }

  // 更小屏幕的星球适配
  .planet-wrapper {
    &:nth-child(1) {
      top: 50%;
      left: 20%;
    }

    &:nth-child(2) {
      top: 50%;
      left: 80%;
    }

    &:nth-child(3) {
      top: 20%;
      left: 50%;
    }
  }

  .planet {
    width: 120px;
    height: 120px;

    &::before {
      inset: -12px;
    }

    &::after {
      top: 10%;
      left: 18%;
      width: 30%;
      height: 18%;
    }

    &:hover {
      transform: scale(1.15) translateY(-10px);

      &::before {
        inset: -18px;
      }
    }
  }

  .planet-name {
    font-size: 13px;
    margin-bottom: 4px;
    letter-spacing: 0.5px;
  }

  .planet-size {
    font-size: 10px;
  }

  .satellite-orbit {
    width: 200px;
    height: 200px;
  }

  .member-satellite {
    width: 28px;
    height: 28px;
  }

  .galaxy-preview-section {
    padding: 40px 12px;
    min-height: 400px;

    .preview-badge {
      font-size: 9px;
      padding: 6px 14px;
    }

    .preview-title {
      font-size: 24px;
    }

    .preview-subtitle {
      font-size: 13px;
      padding: 0 10px;
    }
  }

  .preview-stats {
    gap: 16px;
    flex-wrap: wrap;
    justify-content: center;

    .stat-item {
      min-width: 70px;
    }

    .stat-count {
      font-size: 24px;
    }

    .stat-name {
      font-size: 11px;
    }
  }

  .preview-content {
    gap: 20px;
  }

  .explore-btn {
    padding: 12px 28px;
    gap: 8px;

    .btn-text {
      font-size: 14px;
      letter-spacing: 1px;
    }

    .btn-icon {
      font-size: 16px;
    }
  }

  .preview-hint {
    font-size: 11px;
    padding: 0 20px;
    text-align: center;
  }

  // 全屏模式移动端
  .galaxy-fullscreen {
    .galaxy-close {
      top: env(safe-area-inset-top, 12px);
      left: 12px;
      padding: 8px 14px;
      font-size: 12px;
      gap: 6px;
      border-radius: 20px;

      .el-icon {
        font-size: 14px;
      }
    }

    .zoom-controls {
      top: 12px;
      right: 12px;
      gap: 6px;
      scale: 0.9;

      .el-button-group {
        padding: 3px;

        .el-button {
          font-size: 11px;
          padding: 5px 8px;
        }
      }

      .zoom-tip {
        display: none; // 小屏幕隐藏所有提示
      }
    }
  }
}

@media (max-width: 480px) {
  .space-banner {
    min-height: 280px;

    .banner-content .banner-title {
      font-size: 22px;

      .title-highlight {
        font-size: 26px;
      }
    }

    .banner-stats {
      gap: 12px;

      .stat-value {
        font-size: 20px;
      }

      .stat-label {
        font-size: 9px;
      }
    }
  }

  .galaxy-preview-section {
    min-height: 350px;

    .preview-title {
      font-size: 20px;
    }

    .preview-subtitle {
      font-size: 12px;
    }
  }

  .preview-stats {
    .stat-count {
      font-size: 20px;
    }

    .stat-name {
      font-size: 10px;
    }
  }

  .explore-btn {
    padding: 10px 24px;
    width: 80%;
    justify-content: center;

    .btn-text {
      font-size: 13px;
    }
  }

  // 超小屏幕星球适配
  .planet {
    width: 100px;
    height: 100px;

    &::before {
      inset: -10px;
    }

    &:hover {
      transform: scale(1.1) translateY(-8px);

      &::before {
        inset: -15px;
      }
    }
  }

  .planet-name {
    font-size: 11px;
    margin-bottom: 3px;
  }

  .planet-size {
    font-size: 9px;
  }

  .satellite-orbit {
    width: 170px;
    height: 170px;
  }

  .member-satellite {
    width: 24px;
    height: 24px;
  }

  // 确保星球容器有足够的可视区域
  .planets-container {
    min-height: 100vh;
    padding: 20px;
  }

  .galaxy-viewport {
    touch-action: pan-x pan-y;
    overflow: auto;
  }

  // 调整星球位置，确保不被截断
  .planet-wrapper {
    &:nth-child(1) {
      left: 22%;
    }

    &:nth-child(2) {
      left: 78%;
    }
  }

  // 全屏模式下的viewport调整
  .galaxy-fullscreen {
    .zoom-controls {
      scale: 0.85;

      .el-button-group .el-button {
        padding: 4px 6px;
      }
    }
  }
}

// 底部导航时的额外间距
@media (max-width: 900px) {
  .space-page {
    padding-bottom: 70px;
  }
}
</style>

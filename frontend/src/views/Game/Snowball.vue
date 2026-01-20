<template>
  <div class="snowball-game">
    <!-- 游戏头部 -->
    <div class="game-header">
      <div class="player-side">
        <!-- 玩家称号徽章 -->
        <div class="player-title-display" v-if="playerAchievements.length > 0">
          <span class="title-badge">{{ highestAchievement.badge }}</span>
          <span class="title-text">{{ highestAchievement.title }}</span>
        </div>
        <div class="health-bar player-health">
          <div class="health-label">
            <span class="icon">🧑</span>
            <span>{{ gameMode === 'multi' ? userName : '玩家' }}</span>
          </div>
          <div class="health-bar-bg">
            <div class="health-bar-fill" :style="{ width: playerHealth + '%', background: playerHealthColor }"></div>
            <span class="health-value">{{ playerHealth }}</span>
          </div>
        </div>
      </div>
      <div class="game-info">
        <h1 class="hidden-title">⛄ 打雪仗 ⛄</h1>
        <div class="score" v-if="gameMode === 'single'">关卡 {{ currentLevel }}</div>
        <div class="enemies-count" v-if="gameMode === 'single' && gameStarted">
          剩余敌人: {{ remainingEnemies }}
        </div>
        <div class="mode-badge" v-if="gameMode === 'multi'">{{ isMultiPlayer ? '多人对战' : '匹配中...' }}</div>
      </div>
      <div class="enemy-side" v-if="gameMode === 'multi'">
        <div class="health-bar enemy-health">
          <div class="health-label">
            <span>{{ opponentName }}</span>
            <span class="icon">🧑</span>
          </div>
          <div class="health-bar-bg">
            <div class="health-bar-fill" :style="{ width: enemyHealth + '%', background: enemyHealthColor }"></div>
            <span class="health-value">{{ enemyHealth }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 游戏画布 -->
    <div class="game-container" ref="gameContainer">
      <canvas
        ref="gameCanvas"
        :width="canvasWidth"
        :height="canvasHeight"
      ></canvas>
    </div>

    <!-- 游戏控制面板 -->
    <div class="game-controls">
      <div class="controls-row">
        <div class="instructions-inline">
          <kbd>W</kbd><kbd>A</kbd><kbd>S</kbd><kbd>D</kbd>
          <span>移动</span>
          <kbd>空格</kbd> / <kbd>鼠标左键</kbd>
          <span>按住蓄力，松开投掷</span>
        </div>
        <div class="buttons">
          <el-button
            v-if="!gameStarted && !isMatching && !showLevelSelect"
            type="primary"
            @click="openModeSelect"
          >
            {{ gameMode === 'single' ? '开始游戏' : '开始匹配' }}
          </el-button>
          <el-button
            v-if="isMatching"
            type="danger"
            @click="cancelMatching"
          >
            取消匹配
          </el-button>
          <el-button
            v-if="gameStarted"
            type="warning"
            @click="restartGame"
          >
            重新开始
          </el-button>
          <el-button v-if="gameMode === 'multi' && !gameStarted && !isMatching" @click="switchMode">
            切换单人
          </el-button>
          <el-button v-if="gameMode === 'single' && !gameStarted && !isMatching" @click="openLevelSelect">
            选择关卡
          </el-button>
          <el-button v-if="gameMode === 'single' && !gameStarted && !isMatching" @click="switchMode">
            切换多人
          </el-button>
        </div>
      </div>
    </div>

    <!-- 关卡选择弹窗 -->
    <el-dialog v-model="showLevelSelect" title="选择关卡" width="700px" class="level-select-dialog">
      <!-- 玩家成就展示 -->
      <div class="player-achievements" v-if="playerAchievements.length > 0">
        <div class="achievements-title">🏆 我的成就</div>
        <div class="achievements-list">
          <div
            v-for="(achievement, index) in playerAchievements"
            :key="index"
            class="achievement-item"
            :class="{ 'ultimate': achievement.isUltimate }"
          >
            <span class="achievement-badge">{{ achievement.badge }}</span>
            <span class="achievement-title">{{ achievement.title }}</span>
          </div>
        </div>
      </div>

      <div class="level-grid">
        <div
          v-for="level in levels"
          :key="level.id"
          class="level-card"
          :class="{
            'locked': level.id > unlockedLevels,
            'current': level.id === currentLevel,
            'cleared': clearedLevels.includes(level.id)
          }"
          @click="selectLevel(level.id)"
        >
          <div class="level-lock" v-if="level.id > unlockedLevels">🔒</div>
          <div class="level-cleared" v-if="clearedLevels.includes(level.id)">✓</div>
          <div class="level-badge" v-if="clearedLevels.includes(level.id)">{{ level.badge }}</div>
          <div class="level-number">{{ level.id }}</div>
          <div class="level-name">{{ level.name }}</div>
          <div class="level-desc">{{ level.description }}</div>
          <div class="level-title" v-if="clearedLevels.includes(level.id)">{{ level.title }}</div>
          <div class="level-info">
            <span>❄️ × {{ level.enemyCount }}</span>
            <span>⚡ {{ ['简单', '普通', '困难', '专家', '地狱'][level.id - 1] }}</span>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showLevelSelect = false">取消</el-button>
      </template>
    </el-dialog>

    <!-- 游戏结束弹窗 -->
    <el-dialog
      v-model="showGameOver"
      :title="gameOverTitle"
      width="400px"
      :show-close="false"
      :close-on-click-modal="false"
    >
      <div class="game-over-content">
        <div class="result-icon">{{ gameResultIcon }}</div>
        <p class="result-message">{{ gameResultMessage }}</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="playAgain">再来一局</el-button>
        <el-button @click="nextLevel" v-if="gameMode === 'single' && playerHealth > 0 && currentLevel < levels.length">下一关</el-button>
        <el-button @click="backToMenu">返回菜单</el-button>
      </template>
    </el-dialog>

    <!-- 模式选择弹窗 -->
    <GameModeSelect ref="modeSelectRef" @select="onModeSelect" />

    <!-- 匹配等待弹窗 -->
    <MatchingLobby ref="matchingLobbyRef" @cancel="cancelMatching" @start="onGameStart" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, onBeforeUnmount, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { snowballWS } from '@/utils/snowballWebSocket'
import GameModeSelect from '@/components/GameModeSelect.vue'
import MatchingLobby from '@/components/MatchingLobby.vue'

const userStore = useUserStore()

// 游戏模式: single/multi
const gameMode = ref('single')
const isMatching = ref(false)
const isMultiPlayer = ref(false)

// 模式选择弹窗
const modeSelectRef = ref(null)
// 匹配等待弹窗
const matchingLobbyRef = ref(null)

// 对手信息
const opponentName = ref('')
const opponentSide = ref('right') // left/right

// 标记是否已注册监听器
const listenersRegistered = ref(false)

// 画布尺寸
const canvasWidth = ref(1600)
const canvasHeight = ref(800)

// 关卡系统配置
const levels = [
  { id: 1, name: '第1关', enemyCount: 1, enemySpeed: 2, accuracy: 60, chargeRate: 0, throwCooldown: 100, description: '新手试炼', title: '❄️ 雪地新手', badge: '🥉' },
  { id: 2, name: '第2关', enemyCount: 2, enemySpeed: 2.5, accuracy: 45, chargeRate: 0.3, throwCooldown: 90, description: '双人挑战', title: '⛄ 雪人猎手', badge: '🥈' },
  { id: 3, name: '第3关', enemyCount: 3, enemySpeed: 3, accuracy: 30, chargeRate: 0.5, throwCooldown: 80, description: '三方混战', title: '🌨️ 暴雪战士', badge: '🥇' },
  { id: 4, name: '第4关', enemyCount: 4, enemySpeed: 3.5, accuracy: 20, chargeRate: 0.7, throwCooldown: 70, description: '四面楚歌', title: '💠 冰原勇士', badge: '💎' },
  { id: 5, name: '第5关', enemyCount: 5, enemySpeed: 4, accuracy: 10, chargeRate: 0.9, throwCooldown: 60, description: '终极考验', title: '👑 雪域霸主', badge: '🏆' }
]

// 终极成就（全通关）
const ultimateAchievement = { title: '🌟 打雪仗之神', badge: '🖼️', desc: '专属头像框' }

// 已解锁关卡（从localStorage读取）
const unlockedLevels = ref(JSON.parse(localStorage.getItem('snowball_unlocked') || '1'))

// 已通关关卡（记录哪些关卡已经通关）
const clearedLevels = ref(JSON.parse(localStorage.getItem('snowball_cleared') || '[]'))

// 是否已全通关
const isAllCleared = computed(() => clearedLevels.value.length >= levels.length)

// 获取当前玩家的称号和徽章
const playerAchievements = computed(() => {
  const achievements = []
  clearedLevels.value.forEach(levelId => {
    const level = levels.find(l => l.id === levelId)
    if (level) {
      achievements.push({ title: level.title, badge: level.badge, levelName: level.name, levelId })
    }
  })
  // 全通关添加终极称号
  if (isAllCleared.value) {
    achievements.push({ title: ultimateAchievement.title, badge: ultimateAchievement.badge, levelName: '全通关', isUltimate: true, levelId: 999 })
  }
  return achievements
})

// 获取最高成就（显示在游戏页面）
const highestAchievement = computed(() => {
  if (playerAchievements.value.length === 0) {
    return { title: '', badge: '' }
  }
  // 返回通关关卡号最大的成就（也就是最高级别的）
  const sorted = [...playerAchievements.value].sort((a, b) => b.levelId - a.levelId)
  return sorted[0]
})

// 当前选择的关卡
const currentLevel = ref(1)
const showLevelSelect = ref(false)

// 游戏状态
const gameStarted = ref(false)
const showGameOver = ref(false)
const difficulty = ref(2) // 保留用于多人模式
const winCount = ref(0)

// 血量
const playerHealth = ref(100)
const maxHealth = 100
const damagePerHit = 5

// 敌人数组（人机模式使用）
const enemies = ref([])

// 用户信息
const userName = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.username || '玩家')

// 剩余敌人数（人机模式）
const remainingEnemies = computed(() => enemies.value.filter(e => e.hp > 0).length)

// 多人模式对手血量和位置
const enemyHealth = ref(100)
const multiEnemyPosition = ref({ x: 1500, y: 350, radius: 25 }) // 多人模式的对手位置
const enemyHealthColor = computed(() => {
  if (enemyHealth.value > 60) return '#4CAF50'
  if (enemyHealth.value > 30) return '#FF9800'
  return '#f44336'
})

// 血量颜色
const playerHealthColor = computed(() => {
  if (playerHealth.value > 60) return '#4CAF50'
  if (playerHealth.value > 30) return '#FF9800'
  return '#f44336'
})

// 游戏结果
const gameOverTitle = computed(() => {
  if (playerHealth.value <= 0) return '游戏结束'
  return '恭喜获胜！'
})

const gameResultIcon = computed(() => {
  if (playerHealth.value <= 0) return '😵'
  return '🏆'
})

const gameResultMessage = computed(() => {
  if (playerHealth.value <= 0) {
    if (gameMode.value === 'multi') return `你被 ${opponentName.value} 击败了...`
    return `你被雪球击败了...还剩 ${remainingEnemies.value} 个雪人`
  }
  if (gameMode.value === 'multi') return `你赢得了这场雪仗！击败了 ${opponentName.value}`
  return `恭喜通关 ${levels[currentLevel.value - 1]?.name}！`
})

// 画布引用
const gameCanvas = ref(null)
const gameContainer = ref(null)
let ctx = null

// 游戏循环
let animationId = null

// 玩家
const player = ref({
  x: 80,
  y: 300,
  radius: 25,
  speed: 5,
  color: '#4CAF50'
})

// 远程对手的蓄力状态（多人模式）
const opponentCharging = ref(false)
const opponentChargeTime = ref(0)

// 玩家投掷冷却
const playerThrowCooldown = ref(0)
const throwCooldownTime = 60 // 冷却帧数（约1秒）

// 蓄力系统
const isCharging = ref(false)
const chargeTime = ref(0)
const maxChargeTime = 120 // 最大蓄力时间（约2秒）
const minBallRadius = 12
const maxBallRadius = 35
const minBallDamage = 5
const maxBallDamage = 15
const chargeSource = ref('keyboard') // 'keyboard' 或 'mouse'

// 雪球数组
const snowballs = ref([])

// 雪花粒子
const snowflakes = ref([])

// 按键状态
const keys = {
  w: false,
  a: false,
  s: false,
  d: false,
  space: false
}

// 鼠标位置
const mousePos = { x: 0, y: 0 }

// ========== 游戏模式选择 ==========

const openModeSelect = () => {
  if (gameMode.value === 'multi') {
    // 多人模式，开始匹配
    startMatching()
  } else {
    // 单人模式，直接开始
    startGame()
  }
}

const openLevelSelect = () => {
  showLevelSelect.value = true
}

const selectLevel = (levelId) => {
  if (levelId > unlockedLevels.value) {
    ElMessage.warning('请先通过前面的关卡')
    return
  }
  currentLevel.value = levelId
  showLevelSelect.value = false
}

const nextLevel = () => {
  if (currentLevel.value < levels.length) {
    currentLevel.value++
    startGame()
  }
}

const switchMode = () => {
  gameMode.value = gameMode.value === 'single' ? 'multi' : 'single'
}

const onModeSelect = ({ mode, difficulty: diff }) => {
  gameMode.value = mode
  if (diff) {
    difficulty.value = diff
  }

  if (mode === 'multi') {
    startMatching()
  } else {
    startGame()
  }
}

// ========== 多人模式匹配 ==========

const startMatching = async () => {
  isMatching.value = true

  try {
    // 连接 WebSocket
    if (!snowballWS.connected) {
      await snowballWS.connect(userStore.userInfo)
    }

    // 只注册一次监听器
    if (!listenersRegistered.value) {
      setupWebSocketListeners()
      listenersRegistered.value = true
    }

    // 发起匹配
    matchingLobbyRef.value?.open()
    snowballWS.matchMake(userStore.userInfo)
  } catch (error) {
    console.error('匹配失败:', error)
    ElMessage.error('连接失败，请检查网络')
    isMatching.value = false
  }
}

const cancelMatching = () => {
  isMatching.value = false
  snowballWS.cancelMatch()
  matchingLobbyRef.value?.close()
}

const setupWebSocketListeners = () => {
  // 匹配中
  snowballWS.on('matching', (data) => {
    console.log('匹配中...', data)
  })

  // 匹配成功
  snowballWS.on('matched', (data) => {
    console.log('匹配成功:', data)
    matchingLobbyRef.value?.onMatched(data)
  })

  // 游戏开始
  snowballWS.on('gameStart', () => {
    console.log('游戏开始')
  })

  // 对手移动
  snowballWS.on('opponentMove', (data) => {
    if (multiEnemyPosition.value && data.data) {
      multiEnemyPosition.value.x = data.data.x
      multiEnemyPosition.value.y = data.data.y
    }
  })

  // 对手蓄力
  snowballWS.on('opponentCharge', (data) => {
    if (data.data) {
      opponentCharging.value = data.data.isCharging
      opponentChargeTime.value = data.data.chargeTime || 0
    }
  })

  // 对手投掷
  snowballWS.on('opponentThrow', (data) => {
    if (data.data && gameStarted.value) {
      // 创建对手的雪球，验证数据完整性
      const d = data.data
      const ballX = Number(d.ballX)
      const ballY = Number(d.ballY)
      const ballVx = Number(d.ballVx)
      const ballVy = Number(d.ballVy)
      const ballRadius = Number(d.ballRadius) || 15
      const ballDamage = Number(d.ballDamage) || 10

      // 检查数值是否有效
      if (isFinite(ballX) && isFinite(ballY) && isFinite(ballVx) && isFinite(ballVy)) {
        snowballs.value.push({
          x: ballX,
          y: ballY,
          vx: ballVx,
          vy: ballVy,
          radius: ballRadius,
          damage: ballDamage,
          isPlayer: false
        })
      }
    }
  })

  // 对手被击中
  snowballWS.on('opponentHit', (data) => {
    if (data.data) {
      enemyHealth.value = Math.max(0, enemyHealth.value - data.data.damage)
      createHitParticles(multiEnemyPosition.value.x, multiEnemyPosition.value.y, 15)
      checkGameOver()
    }
  })

  // 对手断开
  snowballWS.on('opponentDisconnect', () => {
    // 只有在游戏进行中才处理断开消息
    if (gameStarted.value && !showGameOver.value) {
      ElMessage.warning('对手已断开连接，你获胜！')
      endGame('player')
    }
  })

  // 游戏结束
  snowballWS.on('gameEnd', (data) => {
    // 避免重复结束游戏
    if (!showGameOver.value) {
      endGame(data.winner)
    }
  })

  // 连接断开
  snowballWS.on('disconnect', () => {
    isMatching.value = false
    matchingLobbyRef.value?.close()
    if (gameStarted.value) {
      ElMessage.error('连接已断开')
      gameStarted.value = false
    }
  })

  // 错误处理
  snowballWS.on('error', (data) => {
    isMatching.value = false
    matchingLobbyRef.value?.close()
  })
}

const onGameStart = ({ opponent, yourSide }) => {
  opponentName.value = opponent.nickname
  opponentSide.value = yourSide

  // 根据位置设置玩家和对手初始位置
  if (yourSide === 'left') {
    multiEnemyPosition.value.x = canvasWidth.value - 100
  } else {
    multiEnemyPosition.value.x = 100
  }
  multiEnemyPosition.value.y = canvasHeight.value / 2

  isMultiPlayer.value = true
  startGame()
}

// ========== 游戏逻辑 ==========

// 初始化画布
const initCanvas = () => {
  if (gameCanvas.value) {
    ctx = gameCanvas.value.getContext('2d')
    draw()
  }
}

// 绘制背景
const drawBackground = () => {
  // 安全检查
  if (!isFinite(canvasWidth.value) || !isFinite(canvasHeight.value) || canvasWidth.value <= 0 || canvasHeight.value <= 0) {
    return
  }

  // 星夜天空渐变
  const skyGradient = ctx.createLinearGradient(0, 0, 0, canvasHeight.value * 0.8)
  skyGradient.addColorStop(0, '#0a1628')
  skyGradient.addColorStop(0.4, '#1a237e')
  skyGradient.addColorStop(0.7, '#283593')
  skyGradient.addColorStop(1, '#3949ab')
  ctx.fillStyle = skyGradient
  ctx.fillRect(0, 0, canvasWidth.value, canvasHeight.value)

  // 星星
  ctx.fillStyle = '#FFFFFF'
  for (let i = 0; i < 80; i++) {
    const x = (i * 73) % canvasWidth.value
    const y = (i * 37) % (canvasHeight.value - 150)
    const size = (i % 3) * 0.8 + 0.5
    const twinkle = Math.sin(Date.now() / 500 + i) * 0.3 + 0.7
    ctx.globalAlpha = twinkle
    ctx.beginPath()
    ctx.arc(x, y, size, 0, Math.PI * 2)
    ctx.fill()
  }
  ctx.globalAlpha = 1

  // 月亮
  const moonX = canvasWidth.value - 150
  const moonY = 100
  // 月亮光晕
  const moonGlow = ctx.createRadialGradient(moonX, moonY, 20, moonX, moonY, 80)
  moonGlow.addColorStop(0, 'rgba(255, 248, 220, 0.3)')
  moonGlow.addColorStop(1, 'rgba(255, 248, 220, 0)')
  ctx.fillStyle = moonGlow
  ctx.beginPath()
  ctx.arc(moonX, moonY, 80, 0, Math.PI * 2)
  ctx.fill()
  // 月亮本体
  const moonGradient = ctx.createRadialGradient(moonX - 10, moonY - 10, 0, moonX, moonY, 35)
  moonGradient.addColorStop(0, '#FFFDE7')
  moonGradient.addColorStop(1, '#FFECB3')
  ctx.fillStyle = moonGradient
  ctx.beginPath()
  ctx.arc(moonX, moonY, 35, 0, Math.PI * 2)
  ctx.fill()

  // 远处的雪山（剪影效果）
  ctx.fillStyle = '#1a2340'
  ctx.beginPath()
  ctx.moveTo(0, canvasHeight.value - 100)
  ctx.lineTo(200, canvasHeight.value - 250)
  ctx.lineTo(400, canvasHeight.value - 180)
  ctx.lineTo(600, canvasHeight.value - 300)
  ctx.lineTo(800, canvasHeight.value - 200)
  ctx.lineTo(1000, canvasHeight.value - 280)
  ctx.lineTo(1200, canvasHeight.value - 150)
  ctx.lineTo(1400, canvasHeight.value - 220)
  ctx.lineTo(1600, canvasHeight.value - 180)
  ctx.lineTo(1600, canvasHeight.value - 80)
  ctx.lineTo(0, canvasHeight.value - 80)
  ctx.closePath()
  ctx.fill()

  // 雪山上的雪
  ctx.fillStyle = '#37474F'
  ctx.beginPath()
  ctx.moveTo(0, canvasHeight.value - 100)
  ctx.lineTo(200, canvasHeight.value - 250)
  ctx.lineTo(240, canvasHeight.value - 240)
  ctx.lineTo(400, canvasHeight.value - 180)
  ctx.lineTo(420, canvasHeight.value - 190)
  ctx.lineTo(600, canvasHeight.value - 300)
  ctx.lineTo(620, canvasHeight.value - 290)
  ctx.lineTo(800, canvasHeight.value - 200)
  ctx.lineTo(820, canvasHeight.value - 210)
  ctx.lineTo(1000, canvasHeight.value - 280)
  ctx.lineTo(1020, canvasHeight.value - 270)
  ctx.lineTo(1200, canvasHeight.value - 150)
  ctx.lineTo(1220, canvasHeight.value - 160)
  ctx.lineTo(1400, canvasHeight.value - 220)
  ctx.lineTo(1420, canvasHeight.value - 210)
  ctx.lineTo(1600, canvasHeight.value - 180)
  ctx.lineTo(1600, canvasHeight.value - 100)
  ctx.lineTo(0, canvasHeight.value - 100)
  ctx.fill()

  // 雪地
  const groundGradient = ctx.createLinearGradient(0, canvasHeight.value - 100, 0, canvasHeight.value)
  groundGradient.addColorStop(0, '#37474F')
  groundGradient.addColorStop(1, '#263238')
  ctx.fillStyle = groundGradient
  ctx.fillRect(0, canvasHeight.value - 100, canvasWidth.value, 100)

  // 雪地纹理
  ctx.fillStyle = '#455A64'
  for (let i = 0; i < 60; i++) {
    const x = (i * 43) % canvasWidth.value
    const y = canvasHeight.value - 80 + (i % 4) * 12
    ctx.beginPath()
    ctx.ellipse(x, y, 18 + (i % 5) * 3, 8 + (i % 3) * 2, 0, 0, Math.PI * 2)
    ctx.fill()
  }

  // 绘制松树装饰（剪影）
  const drawPineTree = (x, y, scale) => {
    ctx.save()
    ctx.translate(x, y)
    ctx.scale(scale, scale)

    // 树干
    ctx.fillStyle = '#1a1a2e'
    ctx.fillRect(-5, 0, 10, 30)

    // 树叶（三层）
    ctx.fillStyle = '#1a2340'
    for (let i = 0; i < 3; i++) {
      ctx.beginPath()
      ctx.moveTo(0, -50 - i * 25)
      ctx.lineTo(-30 + i * 5, -10 - i * 25)
      ctx.lineTo(30 - i * 5, -10 - i * 25)
      ctx.closePath()
      ctx.fill()
    }

    // 树上的雪
    ctx.fillStyle = '#455A64'
    for (let i = 0; i < 3; i++) {
      ctx.beginPath()
      ctx.moveTo(0, -48 - i * 25)
      ctx.lineTo(-15 + i * 3, -25 - i * 25)
      ctx.lineTo(15 - i * 3, -25 - i * 25)
      ctx.closePath()
      ctx.fill()
    }

    ctx.restore()
  }

  // 画几棵松树
  drawPineTree(100, canvasHeight.value - 100, 1.2)
  drawPineTree(300, canvasHeight.value - 90, 0.8)
  drawPineTree(1300, canvasHeight.value - 100, 1)
  drawPineTree(1500, canvasHeight.value - 95, 1.3)

  // 绘制雪花粒子
  snowflakes.value.forEach(flake => {
    ctx.fillStyle = 'rgba(255, 255, 255, 0.9)'
    ctx.beginPath()
    ctx.arc(flake.x, flake.y, flake.size, 0, Math.PI * 2)
    ctx.fill()
  })
}

// 绘制雪人角色
const drawCharacter = (char, isPlayer = true, chargingBallRadius = 0, hp = 100, maxHp = 100) => {
  // 安全检查
  if (!isFinite(char.x) || !isFinite(char.y) || !isFinite(char.radius) ||
      !isFinite(chargingBallRadius) || !isFinite(hp)) {
    return
  }

  ctx.save()
  ctx.translate(char.x, char.y)

  // 绘制血条（敌人）
  if (!isPlayer && hp !== undefined) {
    const barWidth = 50
    const barHeight = 6
    const barY = -char.radius - 20

    // 血条背景
    ctx.fillStyle = 'rgba(0, 0, 0, 0.5)'
    ctx.beginPath()
    ctx.roundRect(-barWidth / 2 - 1, barY - 1, barWidth + 2, barHeight + 2, 4)
    ctx.fill()

    // 血量颜色
    const hpPercent = hp / maxHp
    let hpColor = '#4CAF50'
    if (hpPercent <= 0.3) hpColor = '#f44336'
    else if (hpPercent <= 0.6) hpColor = '#FF9800'

    // 血量填充
    ctx.fillStyle = hpColor
    ctx.beginPath()
    ctx.roundRect(-barWidth / 2, barY, barWidth * hpPercent, barHeight, 3)
    ctx.fill()

    // 血量文字
    ctx.fillStyle = '#FFF'
    ctx.font = 'bold 10px Arial'
    ctx.textAlign = 'center'
    ctx.fillText(`${hp}/${maxHp}`, 0, barY - 4)
  }

  // 阴影
  ctx.fillStyle = 'rgba(0, 0, 0, 0.15)'
  ctx.beginPath()
  ctx.ellipse(0, char.radius + 10, char.radius * 0.9, char.radius * 0.25, 0, 0, Math.PI * 2)
  ctx.fill()

  // ===== 雪人身体（三层雪球） =====
  // 下层（底座）
  const bottomGradient = ctx.createRadialGradient(-3, 3, 0, 0, 0, char.radius)
  bottomGradient.addColorStop(0, '#FFFFFF')
  bottomGradient.addColorStop(1, '#E3F2FD')
  ctx.fillStyle = bottomGradient
  ctx.beginPath()
  ctx.arc(0, 10, char.radius * 0.9, 0, Math.PI * 2)
  ctx.fill()

  // 中层（身体）
  ctx.beginPath()
  ctx.arc(0, -8, char.radius * 0.65, 0, Math.PI * 2)
  ctx.fill()

  // 上层（头部）
  ctx.beginPath()
  ctx.arc(0, -22, char.radius * 0.45, 0, Math.PI * 2)
  ctx.fill()

  // ===== 面部表情 =====
  // 眼睛
  ctx.fillStyle = '#333'
  ctx.beginPath()
  ctx.arc(-6, -24, 3.5, 0, Math.PI * 2)
  ctx.arc(6, -24, 3.5, 0, Math.PI * 2)
  ctx.fill()

  // 眼睛高光
  ctx.fillStyle = '#FFF'
  ctx.beginPath()
  ctx.arc(-7, -25, 1.2, 0, Math.PI * 2)
  ctx.arc(5, -25, 1.2, 0, Math.PI * 2)
  ctx.fill()

  // 胡萝卜鼻子
  ctx.fillStyle = '#FF7043'
  ctx.beginPath()
  ctx.moveTo(0, -22)
  ctx.lineTo(-4, -19)
  ctx.lineTo(4, -19)
  ctx.closePath()
  ctx.fill()

  // 鼻子高光
  ctx.fillStyle = 'rgba(255, 255, 255, 0.4)'
  ctx.beginPath()
  ctx.moveTo(0, -22)
  ctx.lineTo(-1, -20)
  ctx.lineTo(2, -20)
  ctx.closePath()
  ctx.fill()

  // 微笑嘴巴
  ctx.strokeStyle = '#333'
  ctx.lineWidth = 2
  ctx.lineCap = 'round'
  ctx.beginPath()
  ctx.arc(0, -18, 5, 0.15 * Math.PI, 0.85 * Math.PI)
  ctx.stroke()

  // 腮红
  ctx.fillStyle = 'rgba(255, 138, 128, 0.4)'
  ctx.beginPath()
  ctx.arc(-10, -20, 4, 0, Math.PI * 2)
  ctx.arc(10, -20, 4, 0, Math.PI * 2)
  ctx.fill()

  // ===== 扣子 =====
  ctx.fillStyle = isPlayer ? '#4CAF50' : '#f44336'
  ctx.beginPath()
  ctx.arc(0, 2, 3, 0, Math.PI * 2)
  ctx.arc(0, -6, 3, 0, Math.PI * 2)
  ctx.fill()

  // 扣子高光
  ctx.fillStyle = 'rgba(255, 255, 255, 0.6)'
  ctx.beginPath()
  ctx.arc(-1, 1, 1, 0, Math.PI * 2)
  ctx.arc(-1, -7, 1, 0, Math.PI * 2)
  ctx.fill()

  // ===== 围巾 =====
  const scarfColor = isPlayer ? '#FF5722' : '#9C27B0'
  ctx.fillStyle = scarfColor
  ctx.beginPath()
  ctx.roundRect(-char.radius * 0.5, -12, char.radius, 10, 3)
  ctx.fill()
  // 围巾条纹
  ctx.fillStyle = 'rgba(255, 255, 255, 0.3)'
  for (let i = 0; i < 3; i++) {
    ctx.fillRect(-char.radius * 0.5 + 2, -9 + i * 3, char.radius - 4, 1)
  }

  // 围巾尾部（飘动效果）
  ctx.fillStyle = scarfColor
  const scarfTailWave = Math.sin(Date.now() / 200) * 3
  ctx.beginPath()
  ctx.moveTo(char.radius * 0.4, -8)
  ctx.quadraticCurveTo(char.radius * 0.6 + scarfTailWave, 0, char.radius * 0.4, 15)
  ctx.quadraticCurveTo(char.radius * 0.2 + scarfTailWave, 8, char.radius * 0.5, 15)
  ctx.quadraticCurveTo(char.radius * 0.6 + scarfTailWave, 8, char.radius * 0.5, -2)
  ctx.closePath()
  ctx.fill()

  // ===== 树枝手臂 =====
  ctx.strokeStyle = '#5D4037'
  ctx.lineWidth = 3
  ctx.lineCap = 'round'

  ctx.beginPath()
  ctx.moveTo(-15, 5)
  ctx.quadraticCurveTo(-25, 0, -30, -12)
  ctx.stroke()
  ctx.beginPath()
  ctx.moveTo(-25, -3)
  ctx.lineTo(-32, -8)
  ctx.stroke()

  ctx.beginPath()
  ctx.moveTo(15, 5)
  ctx.quadraticCurveTo(25, 0, 30, -15)
  ctx.stroke()
  ctx.beginPath()
  ctx.moveTo(25, -5)
  ctx.lineTo(32, -12)
  ctx.stroke()

  // ===== 手中的蓄力雪球 =====
  if (chargingBallRadius > 0) {
    ctx.save()
    ctx.translate(32, -18)

    const glowIntensity = chargingBallRadius / maxBallRadius
    const pulseSize = Math.sin(Date.now() / 100) * 3
    ctx.fillStyle = `rgba(255, 255, 255, ${0.3 + glowIntensity * 0.3})`
    ctx.beginPath()
    ctx.arc(0, 0, chargingBallRadius + 8 + pulseSize, 0, Math.PI * 2)
    ctx.fill()

    const ballGradient = ctx.createRadialGradient(-3, -3, 0, 0, 0, chargingBallRadius)
    ballGradient.addColorStop(0, '#FFFFFF')
    ballGradient.addColorStop(0.7, '#F5F5F5')
    ballGradient.addColorStop(1, '#E3F2FD')
    ctx.fillStyle = ballGradient
    ctx.beginPath()
    ctx.arc(0, 0, chargingBallRadius, 0, Math.PI * 2)
    ctx.fill()

    ctx.fillStyle = 'rgba(200, 220, 240, 0.4)'
    for (let i = 0; i < 5; i++) {
      const angle = (i / 5) * Math.PI * 2
      const dist = chargingBallRadius * 0.4
      ctx.beginPath()
      ctx.arc(Math.cos(angle) * dist, Math.sin(angle) * dist, 3, 0, Math.PI * 2)
      ctx.fill()
    }

    ctx.restore()
  }

  // ===== 头顶帽子 =====
  ctx.fillStyle = isPlayer ? '#1976D2' : '#D32F2F'
  ctx.beginPath()
  ctx.moveTo(-char.radius * 0.35, -32)
  ctx.lineTo(char.radius * 0.35, -32)
  ctx.lineTo(char.radius * 0.25, -50)
  ctx.lineTo(-char.radius * 0.25, -50)
  ctx.closePath()
  ctx.fill()

  ctx.fillRect(-char.radius * 0.45, -35, char.radius * 0.9, 5)

  ctx.fillStyle = '#FFFFFF'
  ctx.beginPath()
  ctx.arc(0, -50, 5, 0, Math.PI * 2)
  ctx.fill()

  ctx.restore()
}

// 绘制雪球
const drawSnowball = (ball) => {
  // 安全检查：确保所有数值都是有效的
  if (!isFinite(ball.x) || !isFinite(ball.y) || !isFinite(ball.radius) ||
      !isFinite(ball.vx) || !isFinite(ball.vy)) {
    return // 跳过无效的雪球
  }

  ctx.save()
  ctx.translate(ball.x, ball.y)

  // 拖尾效果
  const speed = Math.sqrt(ball.vx * ball.vx + ball.vy * ball.vy)
  if (speed > 2) {
    ctx.strokeStyle = 'rgba(255, 255, 255, 0.3)'
    ctx.lineWidth = ball.radius * 0.5
    ctx.lineCap = 'round'
    ctx.beginPath()
    ctx.moveTo(-ball.vx * 3, -ball.vy * 3)
    ctx.lineTo(0, 0)
    ctx.stroke()
  }

  // 阴影
  ctx.fillStyle = 'rgba(0, 0, 0, 0.1)'
  ctx.beginPath()
  ctx.ellipse(3, 3, ball.radius, ball.radius * 0.8, 0, 0, Math.PI * 2)
  ctx.fill()

  // 雪球主体
  const gradient = ctx.createRadialGradient(-ball.radius * 0.3, -ball.radius * 0.3, 0, 0, 0, ball.radius)
  gradient.addColorStop(0, '#FFFFFF')
  gradient.addColorStop(0.7, '#F5F5F5')
  gradient.addColorStop(1, '#E3F2FD')
  ctx.fillStyle = gradient
  ctx.beginPath()
  ctx.arc(0, 0, ball.radius, 0, Math.PI * 2)
  ctx.fill()

  // 表面纹理
  ctx.fillStyle = 'rgba(200, 220, 240, 0.3)'
  for (let i = 0; i < 6; i++) {
    const angle = (i / 6) * Math.PI * 2
    const dist = ball.radius * 0.5
    ctx.beginPath()
    ctx.arc(Math.cos(angle) * dist, Math.sin(angle) * dist, ball.radius * 0.15, 0, Math.PI * 2)
    ctx.fill()
  }

  // 高光
  ctx.fillStyle = 'rgba(255, 255, 255, 0.8)'
  ctx.beginPath()
  ctx.arc(-ball.radius * 0.3, -ball.radius * 0.3, ball.radius * 0.2, 0, Math.PI * 2)
  ctx.fill()

  ctx.restore()
}

// 绘制游戏开始提示
const drawStartMessage = () => {
  if (!gameStarted.value) {
    ctx.fillStyle = 'rgba(135, 206, 235, 0.3)'
    ctx.fillRect(0, 0, canvasWidth.value, canvasHeight.value)

    const time = Date.now() / 1000
    for (let i = 0; i < 20; i++) {
      const x = ((i * 137 + time * 20) % canvasWidth.value)
      const y = ((i * 97 + Math.sin(time + i) * 30) % canvasHeight.value)
      const size = 3 + (i % 3) * 2
      ctx.fillStyle = `rgba(255, 255, 255, ${0.5 + Math.sin(time * 2 + i) * 0.3})`
      ctx.beginPath()
      ctx.arc(x, y, size, 0, Math.PI * 2)
      ctx.fill()
    }

    ctx.fillStyle = 'rgba(255, 255, 255, 0.95)'
    ctx.shadowColor = 'rgba(0, 0, 0, 0.1)'
    ctx.shadowBlur = 20
    ctx.shadowOffsetY = 10
    // 白色框：500x260，垂直居中
    roundRect(ctx, canvasWidth.value / 2 - 250, canvasHeight.value / 2 - 130, 500, 260, 20)
    ctx.fill()
    ctx.shadowColor = 'transparent'

    // 设置文字对齐
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'

    // 计算文字起始位置（框顶部 + 内边距）
    const boxTop = canvasHeight.value / 2 - 130
    const contentStartY = boxTop + 45 // 从顶部45px开始
    const lineHeight = 40 // 行间距

    ctx.fillStyle = '#666'
    ctx.font = '20px Arial'
    const modeText = gameMode.value === 'multi' ? '点击「开始匹配」寻找对手' : '点击「开始游戏」开始对战'
    ctx.fillText(modeText, canvasWidth.value / 2, contentStartY)

    ctx.fillStyle = '#888'
    ctx.font = '18px Arial'
    ctx.fillText('WASD 移动 | 按住 空格/鼠标 蓄力投掷', canvasWidth.value / 2, contentStartY + lineHeight)

    ctx.fillStyle = '#FF7043'
    ctx.font = '16px Arial'
    ctx.fillText('💡 蓄力越久，雪球越大，伤害越高！', canvasWidth.value / 2, contentStartY + lineHeight * 2)

    ctx.fillStyle = '#E91E63'
    ctx.font = 'bold 16px Arial'
    ctx.fillText('🏔️ 别笑，你也过不了第5关...', canvasWidth.value / 2, contentStartY + lineHeight * 3)
  }
}

const roundRect = (ctx, x, y, width, height, radius) => {
  ctx.beginPath()
  ctx.moveTo(x + radius, y)
  ctx.lineTo(x + width - radius, y)
  ctx.quadraticCurveTo(x + width, y, x + width, y + radius)
  ctx.lineTo(x + width, y + height - radius)
  ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height)
  ctx.lineTo(x + radius, y + height)
  ctx.quadraticCurveTo(x, y + height, x, y + height - radius)
  ctx.lineTo(x, y + radius)
  ctx.quadraticCurveTo(x, y, x + radius, y)
  ctx.closePath()
}

// 主绘制函数
const draw = () => {
  ctx.clearRect(0, 0, canvasWidth.value, canvasHeight.value)

  drawBackground()

  snowballs.value.forEach(ball => drawSnowball(ball))

  const currentChargeRadius = isCharging.value
    ? minBallRadius + (chargeTime.value / maxChargeTime) * (maxBallRadius - minBallRadius)
    : 0

  // 绘制玩家
  drawCharacter(player.value, true, currentChargeRadius)

  // 绘制敌人
  if (isMultiPlayer.value) {
    // 多人模式：绘制单个对手
    const opponentChargeRadius = opponentCharging.value
      ? minBallRadius + (opponentChargeTime.value / maxChargeTime) * (maxBallRadius - minBallRadius)
      : 0
    drawCharacter(multiEnemyPosition.value, false, opponentChargeRadius, enemyHealth.value, 100)
  } else {
    // 单人模式：绘制所有活着的敌人
    enemies.value.forEach(enemy => {
      if (enemy.hp > 0) {
        const chargeRadius = enemy.isCharging
          ? minBallRadius + (enemy.chargeTime / maxChargeTime) * (maxBallRadius - minBallRadius)
          : 0
        drawCharacter(enemy, false, chargeRadius, enemy.hp, enemy.maxHp)
      }
    })
  }

  drawStartMessage()
}

// 更新玩家位置
const updatePlayer = () => {
  const p = player.value

  if (keys.w && p.y > p.radius + 80) {
    p.y -= p.speed
  }
  if (keys.s && p.y < canvasHeight.value - p.radius - 80) {
    p.y += p.speed
  }
  if (keys.a && p.x > p.radius + 20) {
    p.x -= p.speed
  }
  if (keys.d && p.x < canvasWidth.value - p.radius - 20) {
    p.x += p.speed
  }

  // 多人模式下同步位置
  if (isMultiPlayer.value && gameStarted.value) {
    snowballWS.sendMove(p.x, p.y, 0)
  }

  if (playerThrowCooldown.value > 0) {
    playerThrowCooldown.value--
  }

  // 蓄力逻辑
  if (keys.space && playerThrowCooldown.value <= 0 && !isCharging.value) {
    isCharging.value = true
    chargeTime.value = 0
    // 只有在 chargeSource 不是 mouse 时才设置为 keyboard
    if (chargeSource.value !== 'mouse') {
      chargeSource.value = 'keyboard'
    }
  }

  if (isCharging.value) {
    if (keys.space && chargeTime.value < maxChargeTime) {
      chargeTime.value++
    }

    // 多人模式下同步蓄力状态
    if (isMultiPlayer.value) {
      snowballWS.sendCharge(true, chargeTime.value)
    }
  }
}

// 更新敌人AI（仅单人模式）
const updateEnemies = () => {
  if (isMultiPlayer.value) return // 多人模式不需要AI

  const levelConfig = levels[currentLevel.value - 1]

  enemies.value.forEach(enemy => {
    if (enemy.hp <= 0) return // 已死亡的敌人不更新

    // 移动逻辑 - 更随机和不可预测
    enemy.moveTimer--
    if (enemy.moveTimer <= 0) {
      // 根据关卡难度决定移动模式
      // 随机移动概率：关卡越高，随机移动越频繁
      const randomMoveChance = 0.3 + (currentLevel.value - 1) * 0.1

      if (Math.random() < randomMoveChance) {
        // 完全随机移动 - 让敌人分散到地图各处
        enemy.targetX = 200 + Math.random() * (canvasWidth.value - 400)
        enemy.targetY = 150 + Math.random() * (canvasHeight.value - 300)
      } else {
        // 追踪玩家移动 - 保持一定距离
        const desiredDist = 300 + Math.random() * 200
        const angleToPlayer = Math.atan2(player.value.y - enemy.y, player.value.x - enemy.x)
        const offsetX = Math.cos(angleToPlayer) * desiredDist
        const offsetY = Math.sin(angleToPlayer) * desiredDist
        enemy.targetX = player.value.x - offsetX + (Math.random() - 0.5) * 150
        enemy.targetY = player.value.y - offsetY + (Math.random() - 0.5) * 150
      }

      // 确保目标在边界内
      enemy.targetY = Math.max(enemy.radius + 80, Math.min(canvasHeight.value - enemy.radius - 80, enemy.targetY))
      enemy.targetX = Math.max(enemy.radius + 20, Math.min(canvasWidth.value - enemy.radius - 20, enemy.targetX))

      // 移动间隔根据关卡难度减少（更频繁变向）
      enemy.moveTimer = Math.max(20, 50 - currentConfig.value * 5) + Math.random() * 30
    }

    const dx = enemy.targetX - enemy.x
    const dy = enemy.targetY - enemy.y
    const dist = Math.sqrt(dx * dx + dy * dy)

    if (dist > 5) {
      enemy.x += (dx / dist) * enemy.speed
      enemy.y += (dy / dist) * enemy.speed
    }

    enemy.x = Math.max(enemy.radius + 20, Math.min(canvasWidth.value - enemy.radius - 20, enemy.x))
    enemy.y = Math.max(enemy.radius + 80, Math.min(canvasHeight.value - enemy.radius - 80, enemy.y))

    // 蓄力逻辑
    if (enemy.canCharge && !enemy.isCharging && enemy.throwCooldown <= 0) {
      // 决定是否蓄力（根据 chargeRate）
      if (Math.random() < levelConfig.chargeRate) {
        enemy.isCharging = true
        enemy.chargeTime = 0
      }
    }

    if (enemy.isCharging) {
      enemy.chargeTime++
      // 蓄力完成，发射大雪球
      if (enemy.chargeTime >= maxChargeTime) {
        const chargeRatio = 1
        const ballRadius = minBallRadius + chargeRatio * (maxBallRadius - minBallRadius)
        const ballDamage = minBallDamage + chargeRatio * (maxBallDamage - minBallDamage)

        // 使用预判玩家位置
        const predictedPos = predictPlayerPosition(enemy, levelConfig)
        throwSnowball(enemy, predictedPos.y, predictedPos.x, false, ballRadius, ballDamage)

        enemy.isCharging = false
        enemy.chargeTime = 0
        enemy.throwCooldown = levelConfig.throwCooldown + Math.random() * 30
      }
    } else {
      // 不蓄力，直接发射小雪球
      enemy.throwCooldown--
      if (enemy.throwCooldown <= 0) {
        // 使用预判玩家位置
        const predictedPos = predictPlayerPosition(enemy, levelConfig)
        throwSnowball(enemy, predictedPos.y, predictedPos.x, false, 12, 5)
        enemy.throwCooldown = levelConfig.throwCooldown + Math.random() * 30
      }
    }
  })
}

// 当前关卡配置（用于AI计算）
const currentConfig = computed(() => currentLevel.value)

// 预判玩家位置（让敌人瞄准玩家将要到达的位置）
const predictPlayerPosition = (enemy, levelConfig) => {
  // 计算敌人到玩家的距离
  const dx = player.value.x - enemy.x
  const dy = player.value.y - enemy.y
  const distance = Math.sqrt(dx * dx + dy * dy)

  // 雪球飞行时间（距离 / 速度5）
  const flightTime = distance / 5

  // 计算玩家当前移动方向
  let playerVx = 0
  let playerVy = 0
  if (keys.w) playerVy -= player.value.speed
  if (keys.s) playerVy += player.value.speed
  if (keys.a) playerVx -= player.value.speed
  if (keys.d) playerVx += player.value.speed

  // 预判玩家将到达的位置
  let predictedX = player.value.x + playerVx * flightTime
  let predictedY = player.value.y + playerVy * flightTime

  // 根据关卡难度添加预判误差（关卡越低，误差越大）
  const errorFactor = Math.max(0.3, 1 - (currentLevel.value - 1) * 0.15)
  const errorX = (Math.random() - 0.5) * levelConfig.accuracy * errorFactor
  const errorY = (Math.random() - 0.5) * levelConfig.accuracy * errorFactor

  // 确保预测位置在边界内
  predictedX = Math.max(50, Math.min(canvasWidth.value - 50, predictedX + errorX))
  predictedY = Math.max(100, Math.min(canvasHeight.value - 100, predictedY + errorY))

  return { x: predictedX, y: predictedY }
}

// 投掷雪球
const throwSnowball = (thrower, targetY, targetX, isPlayerThrow, size = 12, damage = 10) => {
  if (isPlayerThrow && playerThrowCooldown.value > 0) {
    return
  }

  const angle = Math.atan2(targetY - thrower.y, targetX - thrower.x)
  // 玩家雪球速度提高到7，敌人雪球速度保持5
  const speed = isPlayerThrow ? 7 : 5

  const ball = {
    x: thrower.x + Math.cos(angle) * 30,
    y: thrower.y - 10 + Math.sin(angle) * 10,
    vx: Math.cos(angle) * speed,
    vy: Math.sin(angle) * speed,
    radius: size,
    damage: damage,
    isPlayer: isPlayerThrow
  }

  snowballs.value.push(ball)

  if (isPlayerThrow) {
    playerThrowCooldown.value = throwCooldownTime

    // 多人模式下发送投掷消息
    if (isMultiPlayer.value) {
      snowballWS.sendThrow(ball.x, ball.y, ball.vx, ball.vy, ball.radius, ball.damage)
    }
  }
}

// 释放蓄力雪球
const releaseChargedBall = () => {
  if (!isCharging.value) return

  const chargeRatio = chargeTime.value / maxChargeTime
  const ballRadius = minBallRadius + chargeRatio * (maxBallRadius - minBallRadius)
  const ballDamage = minBallDamage + chargeRatio * (maxBallDamage - minBallDamage)

  let targetX, targetY

  if (chargeSource.value === 'mouse') {
    // 鼠标瞄准：使用鼠标位置
    targetX = mousePos.x
    targetY = mousePos.y
  } else if (isMultiPlayer.value) {
    // 多人模式：瞄准对手
    targetX = multiEnemyPosition.value.x
    targetY = multiEnemyPosition.value.y
  } else {
    // 单人模式：找到最近的活着的敌人
    const aliveEnemies = enemies.value.filter(e => e.hp > 0)
    if (aliveEnemies.length > 0) {
      // 找最近的敌人
      let nearestEnemy = aliveEnemies[0]
      let minDist = Infinity
      aliveEnemies.forEach(enemy => {
        const dx = enemy.x - player.value.x
        const dy = enemy.y - player.value.y
        const dist = dx * dx + dy * dy
        if (dist < minDist) {
          minDist = dist
          nearestEnemy = enemy
        }
      })
      targetX = nearestEnemy.x
      targetY = nearestEnemy.y
    } else {
      // 没有敌人了，向右投掷
      targetX = canvasWidth.value
      targetY = player.value.y
    }
  }

  throwSnowball(player.value, targetY, targetX, true, ballRadius, ballDamage)

  isCharging.value = false
  chargeTime.value = 0

  // 多人模式下发送取消蓄力
  if (isMultiPlayer.value) {
    snowballWS.sendCharge(false, 0)
  }
}

// 更新雪球
const updateSnowballs = () => {
  for (let i = snowballs.value.length - 1; i >= 0; i--) {
    const ball = snowballs.value[i]

    ball.x += ball.vx
    ball.y += ball.vy

    // 检测与玩家碰撞
    if (!ball.isPlayer) {
      const dx = ball.x - player.value.x
      const dy = ball.y - player.value.y
      const dist = Math.sqrt(dx * dx + dy * dy)

      if (dist < ball.radius + player.value.radius) {
        const damage = ball.damage || damagePerHit
        playerHealth.value = Math.max(0, playerHealth.value - damage)
        snowballs.value.splice(i, 1)
        createHitParticles(ball.x, ball.y, ball.radius)

        // 多人模式下发送被击中消息
        if (isMultiPlayer.value) {
          snowballWS.sendHit(damage)
        }

        checkGameOver()
        continue
      }
    }

    // 检测与敌人碰撞（单人模式：多个敌人）
    if (ball.isPlayer && !isMultiPlayer.value) {
      for (let j = 0; j < enemies.value.length; j++) {
        const enemy = enemies.value[j]
        if (enemy.hp <= 0) continue

        const dx = ball.x - enemy.x
        const dy = ball.y - enemy.y
        const dist = Math.sqrt(dx * dx + dy * dy)

        if (dist < ball.radius + enemy.radius) {
          const damage = ball.damage || damagePerHit
          enemy.hp = Math.max(0, enemy.hp - damage)
          snowballs.value.splice(i, 1)
          createHitParticles(ball.x, ball.y, ball.radius)
          checkGameOver()
          break
        }
      }
      continue
    }

    // 检测与敌人碰撞（多人模式：单个对手）
    if (ball.isPlayer && isMultiPlayer.value) {
      // 多人模式的碰撞在对手客户端处理，这里只需要同步
    }

    // 出界移除
    if (ball.x < -50 || ball.x > canvasWidth.value + 50 ||
        ball.y < -50 || ball.y > canvasHeight.value + 50) {
      snowballs.value.splice(i, 1)
    }
  }
}

const createHitParticles = (x, y, ballRadius = 12) => {
  const particleCount = Math.floor(8 + (ballRadius - 12) * 0.5)
  for (let i = 0; i < particleCount; i++) {
    snowflakes.value.push({
      x: x,
      y: y,
      vx: (Math.random() - 0.5) * 10,
      vy: (Math.random() - 0.5) * 10,
      size: 3 + Math.random() * 5,
      life: 40
    })
  }
}

const updateSnowflakes = () => {
  if (Math.random() < 0.1) {
    snowflakes.value.push({
      x: Math.random() * canvasWidth.value,
      y: -10,
      vx: Math.random() * 2 - 1,
      vy: 1 + Math.random() * 2,
      size: 2 + Math.random() * 3,
      life: -1
    })
  }

  for (let i = snowflakes.value.length - 1; i >= 0; i--) {
    const flake = snowflakes.value[i]

    if (flake.life >= 0) {
      flake.x += flake.vx
      flake.y += flake.vy
      flake.life--
      if (flake.life <= 0) {
        snowflakes.value.splice(i, 1)
      }
    } else {
      flake.x += flake.vx
      flake.y += flake.vy
      if (flake.y > canvasHeight.value) {
        snowflakes.value.splice(i, 1)
      }
    }
  }
}

const checkGameOver = () => {
  if (playerHealth.value <= 0) {
    endGame('opponent')
    return
  }

  if (isMultiPlayer.value) {
    // 多人模式
    if (enemyHealth.value <= 0) {
      endGame('player')
    }
  } else {
    // 单人模式：检查所有敌人是否都被消灭
    const aliveEnemies = enemies.value.filter(e => e.hp > 0)
    if (aliveEnemies.length === 0) {
      endGame('player')
    }
  }
}

const endGame = (winner) => {
  gameStarted.value = false
  showGameOver.value = true

  // 单人模式胜利：解锁下一关并记录通关
  if (winner === 'player' && !isMultiPlayer.value) {
    winCount.value++

    // 记录已通关的关卡（如果还没记录过）
    if (!clearedLevels.value.includes(currentLevel.value)) {
      clearedLevels.value.push(currentLevel.value)
      // 排序保存
      clearedLevels.value.sort((a, b) => a - b)
      localStorage.setItem('snowball_cleared', JSON.stringify(clearedLevels.value))

      // 显示获得成就提示
      const level = levels.find(l => l.id === currentLevel.value)
      if (level) {
        setTimeout(() => {
          ElMessage({
            message: `🎉 恭喜获得称号：${level.title} ${level.badge}`,
            type: 'success',
            duration: 3000,
            customClass: 'achievement-notification'
          })
        }, 500)
      }
    }

    // 解锁下一关
    if (currentLevel.value < levels.length && currentLevel.value >= unlockedLevels.value) {
      unlockedLevels.value = currentLevel.value + 1
      localStorage.setItem('snowball_unlocked', JSON.stringify(unlockedLevels.value))
    }

    // 检查是否全通关
    if (clearedLevels.value.length === levels.length && !shownUltimateAchievement.value) {
      shownUltimateAchievement.value = true
      setTimeout(() => {
        ElMessage({
          message: `🏆 恭喜获得终极称号：${ultimateAchievement.title}！`,
          type: 'success',
          duration: 5000,
          customClass: 'ultimate-achievement-notification'
        })
      }, 1500)
    }
  }

  // 多人模式下发送游戏结束
  if (isMultiPlayer.value) {
    snowballWS.sendGameOver(winner, playerHealth.value, enemyHealth.value)
  }
}

// 标记是否已显示过终极成就
const shownUltimateAchievement = ref(false)

// 游戏主循环
const gameLoop = () => {
  if (gameStarted.value) {
    updatePlayer()
    updateEnemies()
    updateSnowballs()
  }
  updateSnowflakes()
  draw()
  animationId = requestAnimationFrame(gameLoop)
}

// 开始游戏
const startGame = () => {
  gameStarted.value = true
  showGameOver.value = false
  playerHealth.value = 100
  snowballs.value = []
  playerThrowCooldown.value = 0
  isCharging.value = false
  chargeTime.value = 0
  chargeSource.value = 'keyboard'
  opponentCharging.value = false
  opponentChargeTime.value = 0

  if (isMultiPlayer.value) {
    // 多人模式
    enemyHealth.value = 100
    // 根据位置设置初始位置
    if (opponentSide.value === 'right') {
      player.value.x = 100
    } else {
      player.value.x = canvasWidth.value - 100
    }
  } else {
    // 单人模式：初始化敌人
    initEnemies()
    player.value.x = 100
  }

  player.value.y = canvasHeight.value / 2

  ElMessage.success(isMultiPlayer.value ? '游戏开始！' : `${levels[currentLevel.value - 1].name} 开始！`)
}

// 初始化敌人（单人模式）
const initEnemies = () => {
  const levelConfig = levels[currentLevel.value - 1]
  enemies.value = []

  // 根据关卡配置创建敌人
  for (let i = 0; i < levelConfig.enemyCount; i++) {
    // 敌人分布在右侧区域
    const spacing = (canvasHeight.value - 200) / (levelConfig.enemyCount + 1)
    const x = canvasWidth.value - 100 - (i % 2) * 150
    const y = 150 + (i + 1) * spacing

    enemies.value.push({
      x: Math.min(x, canvasWidth.value - 100),
      y: Math.min(y, canvasHeight.value - 150),
      radius: 25,
      speed: levelConfig.enemySpeed,
      color: '#f44336',
      targetX: Math.min(x, canvasWidth.value - 100),
      targetY: Math.min(y, canvasHeight.value - 150),
      moveTimer: Math.random() * 60,
      throwCooldown: levelConfig.throwCooldown + Math.random() * 30,
      hp: 100,
      maxHp: 100,
      isCharging: false,
      chargeTime: 0,
      canCharge: levelConfig.chargeRate > 0 // 根据关卡配置决定是否能蓄力
    })
  }
}

const restartGame = () => {
  showGameOver.value = false
  if (gameMode.value === 'multi') {
    // 多人模式需要重新匹配
    isMultiPlayer.value = false
    opponentName.value = ''
    startMatching()
  } else {
    startGame()
  }
}

const playAgain = () => {
  showGameOver.value = false
  restartGame()
}

const backToMenu = () => {
  showGameOver.value = false
  gameStarted.value = false
  snowballs.value = []
  playerHealth.value = 100
  enemyHealth.value = 100
  enemies.value = []
  isCharging.value = false
  chargeTime.value = 0
  isMultiPlayer.value = false
  opponentName.value = ''
}

// 键盘事件
const handleKeyDown = (e) => {
  if (!gameStarted.value) return

  const key = e.key.toLowerCase()
  if (key in keys) {
    keys[key] = true
    e.preventDefault()
  }

  if (e.key === ' ') {
    keys.space = true
    e.preventDefault()
  }
}

const handleKeyUp = (e) => {
  const key = e.key.toLowerCase()
  if (key in keys) {
    keys[key] = false
  }

  if (e.key === ' ') {
    keys.space = false
    if (isCharging.value) {
      releaseChargedBall()
    }
  }
}

// 鼠标事件
const handleMouseMove = (e) => {
  if (gameCanvas.value && gameContainer.value) {
    const rect = gameCanvas.value.getBoundingClientRect()
    mousePos.x = e.clientX - rect.left
    mousePos.y = e.clientY - rect.top
  }
}

const handleMouseDown = (e) => {
  if (!gameStarted.value || e.button !== 0) return
  keys.space = true
  if (!isCharging.value) {
    chargeSource.value = 'mouse'
  }
}

const handleMouseUp = (e) => {
  if (e.button !== 0 || !gameStarted.value) return
  // 鼠标松开时释放蓄力雪球（检查蓄力状态）
  if (isCharging.value) {
    releaseChargedBall()
  }
  keys.space = false
}

onMounted(() => {
  initCanvas()
  animationId = requestAnimationFrame(gameLoop)
  window.addEventListener('keydown', handleKeyDown)
  window.addEventListener('keyup', handleKeyUp)
  if (gameCanvas.value) {
    gameCanvas.value.addEventListener('mousemove', handleMouseMove)
    gameCanvas.value.addEventListener('mousedown', handleMouseDown)
    window.addEventListener('mouseup', handleMouseUp)
  }
})

// 组件卸载前清理
onBeforeUnmount(() => {
  // 取消匹配
  if (isMatching.value) {
    cancelMatching()
  }

  // 断开 WebSocket 并清理所有监听器
  snowballWS.removeAllListeners()
  if (snowballWS.connected) {
    snowballWS.disconnect()
  }

  // 重置标记
  listenersRegistered.value = false
})

onUnmounted(() => {
  if (animationId) {
    cancelAnimationFrame(animationId)
  }
  window.removeEventListener('keydown', handleKeyDown)
  window.removeEventListener('keyup', handleKeyUp)
  if (gameCanvas.value) {
    gameCanvas.value.removeEventListener('mousemove', handleMouseMove)
    gameCanvas.value.removeEventListener('mousedown', handleMouseDown)
  }
  window.removeEventListener('mouseup', handleMouseUp)

  // 断开 WebSocket
  snowballWS.disconnect()
})
</script>

<style scoped lang="scss">
.snowball-game {
  min-height: 100vh;
  padding: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: linear-gradient(180deg, #0a1628 0%, #1a237e 50%, #283593 100%);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background-image:
      radial-gradient(circle at 15% 25%, rgba(255, 255, 255, 0.3) 0%, transparent 2%),
      radial-gradient(circle at 75% 15%, rgba(255, 255, 255, 0.2) 0%, transparent 2%),
      radial-gradient(circle at 45% 60%, rgba(255, 255, 255, 0.15) 0%, transparent 1.5%),
      radial-gradient(circle at 85% 70%, rgba(255, 255, 255, 0.25) 0%, transparent 1%),
      radial-gradient(circle at 25% 85%, rgba(255, 255, 255, 0.2) 0%, transparent 1.5%);
    pointer-events: none;
  }
}

.game-header {
  width: 100%;
  max-width: 1600px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 15px;
  position: relative;
  z-index: 1;
}

.health-bar {
  flex: 1;
  max-width: 280px;

  .health-label {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    font-weight: 600;
    color: #90CAF9;

    .icon {
      font-size: 24px;
    }
  }

  .health-bar-bg {
    position: relative;
    height: 32px;
    background: linear-gradient(180deg, #1a2340 0%, #0d1321 100%);
    border-radius: 20px;
    overflow: hidden;
    box-shadow:
      inset 0 2px 4px rgba(0, 0, 0, 0.3),
      0 2px 8px rgba(0, 0, 0, 0.3);
    border: 2px solid #37474F;
  }

  .health-bar-fill {
    height: 100%;
    transition: width 0.3s ease, background 0.3s ease;
    border-radius: 18px;
    position: relative;

    &::after {
      content: '';
      position: absolute;
      top: 3px;
      left: 10px;
      right: 10px;
      height: 8px;
      background: linear-gradient(180deg, rgba(255, 255, 255, 0.6), transparent);
      border-radius: 10px;
    }
  }

  .health-value {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    font-weight: bold;
    font-size: 15px;
    color: #E3F2FD;
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
  }
}

.enemy-health {
  text-align: right;

  .health-label {
    justify-content: flex-end;
  }
}

.player-side,
.enemy-side {
  flex: 1;
  max-width: 280px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.enemy-side {
  align-items: flex-end;
}

.player-title-display {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 8px 16px;
  background: linear-gradient(135deg, #FFF8E1 0%, #FFECB3 100%);
  border-radius: 20px;
  border: 2px solid #FFD54F;
  box-shadow: 0 4px 12px rgba(255, 193, 7, 0.4);
  animation: shimmer 3s ease-in-out infinite;

  .title-badge {
    font-size: 20px;
    filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.2));
  }

  .title-text {
    font-size: 14px;
    font-weight: 700;
    color: #E65100;
    text-shadow: 0 1px 2px rgba(255, 255, 255, 0.5);
  }
}

@keyframes shimmer {
  0%, 100% {
    box-shadow: 0 4px 12px rgba(255, 193, 7, 0.4);
  }
  50% {
    box-shadow: 0 4px 20px rgba(255, 193, 7, 0.7);
  }
}

.game-info {
  text-align: center;
  color: #E3F2FD;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);

  h1 {
    font-size: 32px;
    margin: 0 0 5px 0;
    font-weight: 700;
    text-shadow:
      0 2px 8px rgba(0, 0, 0, 0.3),
      0 0 20px rgba(255, 255, 255, 0.2);
  }

  .score {
    font-size: 16px;
    font-weight: 600;
  }

  .mode-badge {
    font-size: 14px;
    padding: 4px 12px;
    background: rgba(102, 126, 234, 0.3);
    border-radius: 12px;
    font-weight: 600;
  }
}

.game-container {
  background: #1a2340;
  border-radius: 20px;
  padding: 12px;
  box-shadow:
    0 10px 40px rgba(0, 0, 0, 0.5),
    0 0 0 1px rgba(255, 255, 255, 0.1) inset;
  margin-bottom: 15px;
  position: relative;
  z-index: 1;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, rgba(255, 255, 255, 0.05), transparent 50%);
    border-radius: 20px;
    pointer-events: none;
  }

  canvas {
    border-radius: 16px;
    display: block;
    cursor: crosshair;
  }
}

.game-controls {
  background: linear-gradient(135deg, #1a2340 0%, #0d1321 100%);
  padding: 12px 24px;
  border-radius: 16px;
  box-shadow:
    0 4px 20px rgba(0, 0, 0, 0.4),
    0 0 0 1px rgba(255, 255, 255, 0.1) inset;
  position: relative;
  z-index: 1;
  border: 1px solid #37474F;
}

.controls-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.instructions-inline {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;

  kbd {
    display: inline-block;
    padding: 5px 10px;
    background: linear-gradient(180deg, #37474F 0%, #1a2340 100%);
    border: 1px solid #546E7A;
    border-radius: 6px;
    font-family: monospace;
    font-size: 13px;
    font-weight: 600;
    color: #E3F2FD;
    box-shadow:
      0 2px 0 #0d1321,
      inset 0 1px 0 rgba(255, 255, 255, 0.1);
  }

  span {
    font-size: 14px;
    color: #B0BEC5;
    font-weight: 500;
    margin-right: 10px;
  }
}

.buttons {
  display: flex;
  gap: 10px;
  align-items: center;
}

.game-over-content {
  text-align: center;
  padding: 20px 0;

  .result-icon {
    font-size: 72px;
    margin-bottom: 15px;
    filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.1));
  }

  .result-message {
    font-size: 18px;
    color: #666;
    margin: 0;
    font-weight: 500;
  }
}

// 关卡选择样式
.player-achievements {
  background: linear-gradient(135deg, #FFF8E1 0%, #FFECB3 100%);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 20px;
  border: 2px solid #FFD54F;

  .achievements-title {
    font-size: 16px;
    font-weight: 700;
    color: #F57C00;
    margin-bottom: 12px;
    text-align: center;
  }

  .achievements-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    justify-content: center;
  }

  .achievement-item {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 14px;
    background: rgba(255, 255, 255, 0.8);
    border-radius: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    transition: all 0.3s ease;

    &:hover {
      transform: scale(1.05);
      box-shadow: 0 4px 12px rgba(245, 124, 0, 0.3);
    }

    &.ultimate {
      background: linear-gradient(135deg, #FFD700 0%, #FFA500 100%);
      padding: 10px 18px;
      animation: glow 2s ease-in-out infinite;

      .achievement-badge {
        font-size: 18px;
      }

      .achievement-title {
        color: #FFF;
        font-weight: 700;
      }
    }

    .achievement-badge {
      font-size: 16px;
    }

    .achievement-title {
      font-size: 13px;
      color: #E65100;
      font-weight: 600;
    }
  }
}

.level-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  padding: 10px;
}

.level-card {
  position: relative;
  background: linear-gradient(135deg, #e8f4f8 0%, #d1e8f0 100%);
  border-radius: 16px;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid transparent;

  &:hover:not(.locked) {
    transform: translateY(-4px);
    border-color: #667eea;
    box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);
  }

  &.locked {
    opacity: 0.6;
    cursor: not-allowed;
    background: linear-gradient(135deg, #cfd8dc 0%, #b0bec5 100%);
  }

  &.current {
    border-color: #4CAF50;
    box-shadow: 0 0 0 3px rgba(76, 175, 80, 0.2);
  }

  &.cleared {
    background: linear-gradient(135deg, #FFF8E1 0%, #FFECB3 100%);
    border-color: #FFB300;

    .level-number {
      color: #FF8F00;
    }
  }

  .level-lock {
    position: absolute;
    top: 10px;
    right: 10px;
    font-size: 24px;
  }

  .level-cleared {
    position: absolute;
    top: 10px;
    left: 10px;
    width: 24px;
    height: 24px;
    background: #4CAF50;
    color: white;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    font-weight: bold;
  }

  .level-badge {
    position: absolute;
    top: 40px;
    right: 10px;
    font-size: 20px;
  }

  .level-number {
    font-size: 36px;
    font-weight: 700;
    color: #667eea;
    margin-bottom: 8px;
  }

  .level-name {
    font-size: 16px;
    font-weight: 600;
    color: #333;
    margin-bottom: 4px;
  }

  .level-desc {
    font-size: 13px;
    color: #666;
    margin-bottom: 8px;
  }

  .level-title {
    font-size: 12px;
    color: #E65100;
    font-weight: 600;
    margin-bottom: 8px;
  }

  .level-info {
    display: flex;
    justify-content: center;
    gap: 12px;
    font-size: 13px;
    color: #555;
  }
}

.enemies-count {
  font-size: 14px;
  padding: 4px 12px;
  background: rgba(244, 67, 54, 0.2);
  border-radius: 12px;
  font-weight: 600;
  color: #f44336;
}

// 成就通知动画
@keyframes glow {
  0%, 100% {
    box-shadow: 0 0 5px rgba(255, 215, 0, 0.5);
  }
  50% {
    box-shadow: 0 0 20px rgba(255, 215, 0, 0.8);
  }
}

// 隐藏游戏标题
.hidden-title {
  display: none !important;
}
</style>

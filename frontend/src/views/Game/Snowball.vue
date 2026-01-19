<template>
  <div class="snowball-game">
    <!-- 游戏头部 -->
    <div class="game-header">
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
      <div class="game-info">
        <h1>⛄ 打雪仗 ⛄</h1>
        <div class="score" v-if="gameMode === 'single'">{{ winCount }}胜</div>
        <div class="mode-badge" v-if="gameMode === 'multi'">{{ isMultiPlayer ? '多人对战' : '匹配中...' }}</div>
      </div>
      <div class="health-bar enemy-health">
        <div class="health-label">
          <span>{{ gameMode === 'multi' ? opponentName : '电脑' }}</span>
          <span class="icon">{{ gameMode === 'multi' ? '🧑' : '🤖' }}</span>
        </div>
        <div class="health-bar-bg">
          <div class="health-bar-fill" :style="{ width: enemyHealth + '%', background: enemyHealthColor }"></div>
          <span class="health-value">{{ enemyHealth }}</span>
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
            v-if="!gameStarted && !isMatching"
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
          <el-select v-if="gameMode === 'single'" v-model="difficulty" style="width: 100px" :disabled="gameStarted">
            <el-option label="简单" :value="1"></el-option>
            <el-option label="普通" :value="2"></el-option>
            <el-option label="困难" :value="3"></el-option>
          </el-select>
          <el-button v-if="gameMode === 'multi' && !gameStarted && !isMatching" @click="switchMode">
            切换单人
          </el-button>
          <el-button v-if="gameMode === 'single' && !gameStarted" @click="switchMode">
            切换多人
          </el-button>
        </div>
      </div>
    </div>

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

// 游戏状态
const gameStarted = ref(false)
const showGameOver = ref(false)
const difficulty = ref(2) // 1=简单, 2=普通, 3=困难
const winCount = ref(0)

// 血量
const playerHealth = ref(100)
const enemyHealth = ref(100)
const maxHealth = 100
const damagePerHit = 5

// 用户信息
const userName = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.username || '玩家')

// 血量颜色
const playerHealthColor = computed(() => {
  if (playerHealth.value > 60) return '#4CAF50'
  if (playerHealth.value > 30) return '#FF9800'
  return '#f44336'
})

const enemyHealthColor = computed(() => {
  if (enemyHealth.value > 60) return '#4CAF50'
  if (enemyHealth.value > 30) return '#FF9800'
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
    return gameMode.value === 'multi' ? `你被 ${opponentName.value} 击败了...` : '你被雪球击败了...'
  }
  return gameMode.value === 'multi' ? `你赢得了这场雪仗！击败了 ${opponentName.value}` : '你赢得了这场雪仗！'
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

// 敌人（AI或远程玩家）
const enemy = ref({
  x: 1500,
  y: 350,
  radius: 25,
  speed: 2,
  color: '#f44336',
  targetX: 1500,
  targetY: 350,
  moveTimer: 0,
  throwCooldown: 0
})

// 远程对手的蓄力状态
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
    if (enemy.value && data.data) {
      enemy.value.x = data.data.x
      enemy.value.y = data.data.y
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
      // 创建对手的雪球
      const d = data.data
      snowballs.value.push({
        x: d.ballX,
        y: d.ballY,
        vx: d.ballVx,
        vy: d.ballVy,
        radius: d.ballRadius,
        damage: d.ballDamage,
        isPlayer: false
      })
    }
  })

  // 对手被击中
  snowballWS.on('opponentHit', (data) => {
    if (data.data) {
      enemyHealth.value = Math.max(0, enemyHealth.value - data.data.damage)
      createHitParticles(enemy.value.x, enemy.value.y, 15)
      checkGameOver()
    }
  })

  // 对手断开
  snowballWS.on('opponentDisconnect', () => {
    ElMessage.warning('对手已断开连接，你获胜！')
    endGame('player')
  })

  // 游戏结束
  snowballWS.on('gameEnd', (data) => {
    endGame(data.winner)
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

  // 根据位置设置玩家和敌人初始位置
  if (yourSide === 'left') {
    player.value.x = 100
    enemy.value.x = canvasWidth.value - 100
  } else {
    player.value.x = canvasWidth.value - 100
    enemy.value.x = 100
  }

  player.value.y = canvasHeight.value / 2
  enemy.value.y = canvasHeight.value / 2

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
const drawCharacter = (char, isPlayer = true, chargingBallRadius = 0) => {
  ctx.save()
  ctx.translate(char.x, char.y)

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
    roundRect(ctx, canvasWidth.value / 2 - 250, canvasHeight.value / 2 - 120, 500, 240, 20)
    ctx.fill()
    ctx.shadowColor = 'transparent'

    ctx.fillStyle = '#1976D2'
    ctx.font = 'bold 52px Arial'
    ctx.textAlign = 'center'
    ctx.fillText('⛄ 打雪仗 ⛄', canvasWidth.value / 2, canvasHeight.value / 2 - 60)

    ctx.fillStyle = '#666'
    ctx.font = '20px Arial'
    const modeText = gameMode.value === 'multi' ? '点击「开始匹配」寻找对手' : '点击「开始游戏」开始对战'
    ctx.fillText(modeText, canvasWidth.value / 2, canvasHeight.value / 2)

    ctx.fillStyle = '#888'
    ctx.font = '18px Arial'
    ctx.fillText('WASD 移动 | 按住 空格/鼠标 蓄力投掷', canvasWidth.value / 2, canvasHeight.value / 2 + 40)

    ctx.fillStyle = '#FF7043'
    ctx.font = '16px Arial'
    ctx.fillText('💡 蓄力越久，雪球越大，伤害越高！', canvasWidth.value / 2, canvasHeight.value / 2 + 80)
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

  // 对手蓄力状态
  const opponentChargeRadius = opponentCharging.value && isMultiPlayer.value
    ? minBallRadius + (opponentChargeTime.value / maxChargeTime) * (maxBallRadius - minBallRadius)
    : 0

  drawCharacter(player.value, true, currentChargeRadius)
  drawCharacter(enemy.value, false, opponentChargeRadius)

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
    chargeSource.value = 'keyboard'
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
const updateEnemy = () => {
  if (isMultiPlayer.value) return // 多人模式不需要AI

  const e = enemy.value
  const speedMap = { 1: 2, 2: 3.5, 3: 5 }
  e.speed = speedMap[difficulty.value]

  e.moveTimer--
  if (e.moveTimer <= 0) {
    const predictY = player.value.y + (Math.random() - 0.5) * 100
    const predictX = player.value.x + (Math.random() - 0.5) * 200
    e.targetY = Math.max(e.radius + 80, Math.min(canvasHeight.value - e.radius - 80, predictY))
    e.targetX = Math.max(e.radius + 20, Math.min(canvasWidth.value - e.radius - 20, predictX))
    e.moveTimer = 30 + Math.random() * 60
  }

  const dx = e.targetX - e.x
  const dy = e.targetY - e.y
  const dist = Math.sqrt(dx * dx + dy * dy)

  if (dist > 5) {
    e.x += (dx / dist) * e.speed
    e.y += (dy / dist) * e.speed
  }

  e.x = Math.max(e.radius + 20, Math.min(canvasWidth.value - e.radius - 20, e.x))
  e.y = Math.max(e.radius + 80, Math.min(canvasHeight.value - e.radius - 80, e.y))

  e.throwCooldown--
  if (e.throwCooldown <= 0) {
    const cooldownMap = { 1: 100, 2: 70, 3: 45 }
    e.throwCooldown = cooldownMap[difficulty.value] + Math.random() * 20

    const errorMap = { 1: 60, 2: 30, 3: 5 }
    const errorY = (Math.random() - 0.5) * errorMap[difficulty.value]
    const errorX = (Math.random() - 0.5) * errorMap[difficulty.value]

    throwSnowball(e, player.value.y + errorY, player.value.x + errorX, false)
  }
}

// 投掷雪球
const throwSnowball = (thrower, targetY, targetX, isPlayerThrow, size = 12, damage = 10) => {
  if (isPlayerThrow && playerThrowCooldown.value > 0) {
    return
  }

  const angle = Math.atan2(targetY - thrower.y, targetX - thrower.x)
  const speed = isPlayerThrow ? 3 : 5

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

  if (chargeSource.value === 'mouse') {
    throwSnowball(player.value, mousePos.y, mousePos.x, true, ballRadius, ballDamage)
  } else {
    throwSnowball(player.value, enemy.value.y, enemy.value.x, true, ballRadius, ballDamage)
  }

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

    // 检测与敌人碰撞
    if (ball.isPlayer) {
      const dx = ball.x - enemy.value.x
      const dy = ball.y - enemy.value.y
      const dist = Math.sqrt(dx * dx + dy * dy)

      if (dist < ball.radius + enemy.value.radius) {
        const damage = ball.damage || damagePerHit
        enemyHealth.value = Math.max(0, enemyHealth.value - damage)
        snowballs.value.splice(i, 1)
        createHitParticles(ball.x, ball.y, ball.radius)
        checkGameOver()
        continue
      }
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
  if (playerHealth.value <= 0 || enemyHealth.value <= 0) {
    let winner
    if (playerHealth.value <= 0 && enemyHealth.value <= 0) {
      winner = 'draw'
    } else if (playerHealth.value <= 0) {
      winner = 'opponent'
    } else {
      winner = 'player'
    }

    endGame(winner)
  }
}

const endGame = (winner) => {
  gameStarted.value = false
  showGameOver.value = true

  if (winner === 'player' || winner === 'win') {
    winCount.value++
  }

  // 多人模式下发送游戏结束
  if (isMultiPlayer.value) {
    snowballWS.sendGameOver(winner, playerHealth.value, enemyHealth.value)
  }
}

// 游戏主循环
const gameLoop = () => {
  if (gameStarted.value) {
    updatePlayer()
    updateEnemy()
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
  enemyHealth.value = 100
  snowballs.value = []
  playerThrowCooldown.value = 0
  isCharging.value = false
  chargeTime.value = 0
  chargeSource.value = 'keyboard'
  opponentCharging.value = false
  opponentChargeTime.value = 0

  // 根据位置设置初始位置
  if (opponentSide.value === 'right') {
    player.value.x = 100
    enemy.value.x = canvasWidth.value - 100
  } else {
    player.value.x = canvasWidth.value - 100
    enemy.value.x = 100
  }

  player.value.y = canvasHeight.value / 2
  enemy.value.y = canvasHeight.value / 2
  enemy.value.targetX = enemy.value.x
  enemy.value.targetY = enemy.value.y

  ElMessage.success(gameMode.value === 'multi' ? '游戏开始！' : '游戏开始！')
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
  if (e.button !== 0) return
  keys.space = false
  if (isCharging.value) {
    releaseChargedBall()
  }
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
</style>

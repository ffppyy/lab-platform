<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/User'

const userStore = useUserStore()

// Game mode: single/multi
const gameMode = ref<'single' | 'multi'>('single')
const gameStarted = ref(false)
const showGameOver = ref(false)
const isMatching = ref(false)
const isConnected = ref(false)

// Canvas refs
const gameCanvas = ref<HTMLCanvasElement | null>(null)
const gameContainer = ref<HTMLDivElement | null>(null)
let ctx: CanvasRenderingContext2D | null = null
let animationId: number | null = null

// Canvas dimensions
const canvasWidth = ref(1200)
const canvasHeight = ref(600)

// Player state
const player = ref({
  x: 100,
  y: 300,
  radius: 25,
  speed: 5,
  health: 100
})

// Opponent state (for multiplayer)
const opponent = ref({
  x: 1100,
  y: 300,
  radius: 25,
  health: 100,
  name: ''
})

// Game objects
const snowballs = ref<Array<{
  x: number
  y: number
  vx: number
  vy: number
  radius: number
  isPlayer: boolean
}>>([])

const snowflakes = ref<Array<{
  x: number
  y: number
  vx: number
  vy: number
  size: number
  life: number
}>>([])

// Key states
const keys = {
  w: false,
  a: false,
  s: false,
  d: false,
  space: false
}

// Charging state
const isCharging = ref(false)
const chargeTime = ref(0)
const maxChargeTime = 120
const minBallRadius = 12
const maxBallRadius = 35

// Computed values
const playerHealthColor = computed(() => {
  if (player.value.health > 60) return '#4CAF50'
  if (player.value.health > 30) return '#FF9800'
  return '#f44336'
})

const userName = computed(() =>
  userStore.userInfo?.nickname || userStore.userInfo?.username || 'Player'
)

const gameOverTitle = computed(() => {
  if (player.value.health <= 0) return 'Game Over'
  return 'Victory!'
})

const gameResultIcon = computed(() => {
  if (player.value.health <= 0) return ':(';
  return ':)'
})

const gameResultMessage = computed(() => {
  if (player.value.health <= 0) {
    return 'You were defeated by snowballs...'
  }
  return 'You won the snowball fight!'
})

// WebSocket placeholder
let ws: WebSocket | null = null

// Initialize canvas
const initCanvas = () => {
  if (gameCanvas.value) {
    ctx = gameCanvas.value.getContext('2d')
    draw()
  }
}

// Draw background
const drawBackground = () => {
  if (!ctx) return

  // Sky gradient
  const skyGradient = ctx.createLinearGradient(0, 0, 0, canvasHeight.value)
  skyGradient.addColorStop(0, '#0a1628')
  skyGradient.addColorStop(0.5, '#1a237e')
  skyGradient.addColorStop(1, '#3949ab')
  ctx.fillStyle = skyGradient
  ctx.fillRect(0, 0, canvasWidth.value, canvasHeight.value)

  // Stars
  ctx.fillStyle = '#FFFFFF'
  for (let i = 0; i < 50; i++) {
    const x = (i * 73) % canvasWidth.value
    const y = (i * 37) % (canvasHeight.value - 100)
    const size = (i % 3) * 0.8 + 0.5
    const twinkle = Math.sin(Date.now() / 500 + i) * 0.3 + 0.7
    ctx.globalAlpha = twinkle
    ctx.beginPath()
    ctx.arc(x, y, size, 0, Math.PI * 2)
    ctx.fill()
  }
  ctx.globalAlpha = 1

  // Snow ground
  const groundGradient = ctx.createLinearGradient(0, canvasHeight.value - 80, 0, canvasHeight.value)
  groundGradient.addColorStop(0, '#37474F')
  groundGradient.addColorStop(1, '#263238')
  ctx.fillStyle = groundGradient
  ctx.fillRect(0, canvasHeight.value - 80, canvasWidth.value, 80)

  // Draw snowflakes
  snowflakes.value.forEach(flake => {
    ctx!.fillStyle = 'rgba(255, 255, 255, 0.9)'
    ctx!.beginPath()
    ctx!.arc(flake.x, flake.y, flake.size, 0, Math.PI * 2)
    ctx!.fill()
  })
}

// Draw player/character
const drawCharacter = (char: { x: number; y: number; radius: number }, isPlayerChar: boolean) => {
  if (!ctx) return

  ctx.save()
  ctx.translate(char.x, char.y)

  // Shadow
  ctx.fillStyle = 'rgba(0, 0, 0, 0.15)'
  ctx.beginPath()
  ctx.ellipse(0, char.radius + 10, char.radius * 0.9, char.radius * 0.25, 0, 0, Math.PI * 2)
  ctx.fill()

  // Snowman body (3 balls)
  const bodyGradient = ctx.createRadialGradient(-3, 3, 0, 0, 0, char.radius)
  bodyGradient.addColorStop(0, '#FFFFFF')
  bodyGradient.addColorStop(1, '#E3F2FD')
  ctx.fillStyle = bodyGradient

  // Bottom
  ctx.beginPath()
  ctx.arc(0, 10, char.radius * 0.9, 0, Math.PI * 2)
  ctx.fill()

  // Middle
  ctx.beginPath()
  ctx.arc(0, -8, char.radius * 0.65, 0, Math.PI * 2)
  ctx.fill()

  // Head
  ctx.beginPath()
  ctx.arc(0, -22, char.radius * 0.45, 0, Math.PI * 2)
  ctx.fill()

  // Eyes
  ctx.fillStyle = '#333'
  ctx.beginPath()
  ctx.arc(-6, -24, 3.5, 0, Math.PI * 2)
  ctx.arc(6, -24, 3.5, 0, Math.PI * 2)
  ctx.fill()

  // Carrot nose
  ctx.fillStyle = '#FF7043'
  ctx.beginPath()
  ctx.moveTo(0, -22)
  ctx.lineTo(-4, -19)
  ctx.lineTo(4, -19)
  ctx.closePath()
  ctx.fill()

  // Buttons
  ctx.fillStyle = isPlayerChar ? '#4CAF50' : '#f44336'
  ctx.beginPath()
  ctx.arc(0, 2, 3, 0, Math.PI * 2)
  ctx.arc(0, -6, 3, 0, Math.PI * 2)
  ctx.fill()

  // Hat
  ctx.fillStyle = isPlayerChar ? '#1976D2' : '#D32F2F'
  ctx.beginPath()
  ctx.moveTo(-char.radius * 0.35, -32)
  ctx.lineTo(char.radius * 0.35, -32)
  ctx.lineTo(char.radius * 0.25, -50)
  ctx.lineTo(-char.radius * 0.25, -50)
  ctx.closePath()
  ctx.fill()

  ctx.fillRect(-char.radius * 0.45, -35, char.radius * 0.9, 5)

  ctx.restore()
}

// Draw snowball
const drawSnowball = (ball: { x: number; y: number; radius: number; vx: number; vy: number }) => {
  if (!ctx) return

  ctx.save()
  ctx.translate(ball.x, ball.y)

  // Shadow
  ctx.fillStyle = 'rgba(0, 0, 0, 0.1)'
  ctx.beginPath()
  ctx.ellipse(3, 3, ball.radius, ball.radius * 0.8, 0, 0, Math.PI * 2)
  ctx.fill()

  // Snowball
  const gradient = ctx.createRadialGradient(-ball.radius * 0.3, -ball.radius * 0.3, 0, 0, 0, ball.radius)
  gradient.addColorStop(0, '#FFFFFF')
  gradient.addColorStop(0.7, '#F5F5F5')
  gradient.addColorStop(1, '#E3F2FD')
  ctx.fillStyle = gradient
  ctx.beginPath()
  ctx.arc(0, 0, ball.radius, 0, Math.PI * 2)
  ctx.fill()

  // Highlight
  ctx.fillStyle = 'rgba(255, 255, 255, 0.8)'
  ctx.beginPath()
  ctx.arc(-ball.radius * 0.3, -ball.radius * 0.3, ball.radius * 0.2, 0, Math.PI * 2)
  ctx.fill()

  ctx.restore()
}

// Draw start message
const drawStartMessage = () => {
  if (!ctx || gameStarted.value) return

  ctx.fillStyle = 'rgba(135, 206, 235, 0.3)'
  ctx.fillRect(0, 0, canvasWidth.value, canvasHeight.value)

  // Message box
  ctx.fillStyle = 'rgba(255, 255, 255, 0.95)'
  ctx.shadowColor = 'rgba(0, 0, 0, 0.1)'
  ctx.shadowBlur = 20
  ctx.shadowOffsetY = 10

  const boxWidth = 500
  const boxHeight = 200
  const boxX = canvasWidth.value / 2 - boxWidth / 2
  const boxY = canvasHeight.value / 2 - boxHeight / 2

  ctx.beginPath()
  ctx.roundRect(boxX, boxY, boxWidth, boxHeight, 20)
  ctx.fill()
  ctx.shadowColor = 'transparent'

  // Text
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'

  ctx.fillStyle = '#667eea'
  ctx.font = 'bold 28px Arial'
  ctx.fillText('Snowball Fight', canvasWidth.value / 2, boxY + 50)

  ctx.fillStyle = '#666'
  ctx.font = '16px Arial'
  ctx.fillText('WASD to move | SPACE to charge and throw', canvasWidth.value / 2, boxY + 100)

  ctx.fillStyle = '#FF7043'
  ctx.font = '14px Arial'
  ctx.fillText('Hold longer for bigger snowballs!', canvasWidth.value / 2, boxY + 140)
}

// Main draw function
const draw = () => {
  if (!ctx) return

  ctx.clearRect(0, 0, canvasWidth.value, canvasHeight.value)

  drawBackground()

  // Draw snowballs
  snowballs.value.forEach(ball => drawSnowball(ball))

  // Draw player
  drawCharacter(player.value, true)

  // Draw opponent in multiplayer
  if (gameMode.value === 'multi' && isConnected.value) {
    drawCharacter(opponent.value, false)
  }

  drawStartMessage()
}

// Update player position
const updatePlayer = () => {
  const p = player.value

  if (keys.w && p.y > p.radius + 60) {
    p.y -= p.speed
  }
  if (keys.s && p.y < canvasHeight.value - p.radius - 60) {
    p.y += p.speed
  }
  if (keys.a && p.x > p.radius + 20) {
    p.x -= p.speed
  }
  if (keys.d && p.x < canvasWidth.value - p.radius - 20) {
    p.x += p.speed
  }

  // Charging logic
  if (keys.space && !isCharging.value) {
    isCharging.value = true
    chargeTime.value = 0
  }

  if (isCharging.value && keys.space && chargeTime.value < maxChargeTime) {
    chargeTime.value++
  }
}

// Throw snowball
const throwSnowball = () => {
  const chargeRatio = chargeTime.value / maxChargeTime
  const ballRadius = minBallRadius + chargeRatio * (maxBallRadius - minBallRadius)

  // Aim towards center-right of screen
  const targetX = canvasWidth.value
  const targetY = player.value.y

  const angle = Math.atan2(targetY - player.value.y, targetX - player.value.x)
  const speed = 7

  snowballs.value.push({
    x: player.value.x + 30,
    y: player.value.y - 10,
    vx: Math.cos(angle) * speed,
    vy: Math.sin(angle) * speed,
    radius: ballRadius,
    isPlayer: true
  })
}

// Release charged snowball
const releaseChargedBall = () => {
  if (!isCharging.value) return

  throwSnowball()
  isCharging.value = false
  chargeTime.value = 0
}

// Update snowballs
const updateSnowballs = () => {
  for (let i = snowballs.value.length - 1; i >= 0; i--) {
    const ball = snowballs.value[i]
    ball.x += ball.vx
    ball.y += ball.vy

    // Remove if out of bounds
    if (ball.x < -50 || ball.x > canvasWidth.value + 50 ||
        ball.y < -50 || ball.y > canvasHeight.value + 50) {
      snowballs.value.splice(i, 1)
    }
  }
}

// Update snowflakes
const updateSnowflakes = () => {
  // Add new snowflakes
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

  // Update existing
  for (let i = snowflakes.value.length - 1; i >= 0; i--) {
    const flake = snowflakes.value[i]
    flake.x += flake.vx
    flake.y += flake.vy

    if (flake.y > canvasHeight.value) {
      snowflakes.value.splice(i, 1)
    }
  }
}

// Game loop
const gameLoop = () => {
  if (gameStarted.value) {
    updatePlayer()
    updateSnowballs()
  }
  updateSnowflakes()
  draw()
  animationId = requestAnimationFrame(gameLoop)
}

// Start game
const startGame = () => {
  gameStarted.value = true
  showGameOver.value = false
  player.value.health = 100
  player.value.x = 100
  player.value.y = canvasHeight.value / 2
  snowballs.value = []

  ElMessage.success('Game started!')
}

// Restart game
const restartGame = () => {
  showGameOver.value = false
  startGame()
}

// Play again
const playAgain = () => {
  showGameOver.value = false
  restartGame()
}

// Back to menu
const backToMenu = () => {
  showGameOver.value = false
  gameStarted.value = false
  snowballs.value = []
  player.value.health = 100
}

// Switch mode
const switchMode = () => {
  gameMode.value = gameMode.value === 'single' ? 'multi' : 'single'
}

// Start matching (placeholder)
const startMatching = () => {
  if (!userStore.isLoggedIn()) {
    ElMessage.warning('Please login to play multiplayer')
    return
  }

  isMatching.value = true
  ElMessage.info('Matchmaking is not available yet. This is a placeholder.')

  // Simulate connection attempt
  setTimeout(() => {
    isMatching.value = false
    ElMessage.warning('Multiplayer mode coming soon!')
  }, 2000)
}

// Cancel matching
const cancelMatching = () => {
  isMatching.value = false
  ElMessage.info('Matchmaking cancelled')
}

// Keyboard events
const handleKeyDown = (e: KeyboardEvent) => {
  if (!gameStarted.value) return

  const key = e.key.toLowerCase()
  if (key in keys) {
    (keys as any)[key] = true
    e.preventDefault()
  }

  if (e.key === ' ') {
    keys.space = true
    e.preventDefault()
  }
}

const handleKeyUp = (e: KeyboardEvent) => {
  const key = e.key.toLowerCase()
  if (key in keys) {
    (keys as any)[key] = false
  }

  if (e.key === ' ') {
    keys.space = false
    if (isCharging.value) {
      releaseChargedBall()
    }
  }
}

onMounted(() => {
  initCanvas()
  animationId = requestAnimationFrame(gameLoop)
  window.addEventListener('keydown', handleKeyDown)
  window.addEventListener('keyup', handleKeyUp)
})

onUnmounted(() => {
  if (animationId) {
    cancelAnimationFrame(animationId)
  }
  window.removeEventListener('keydown', handleKeyDown)
  window.removeEventListener('keyup', handleKeyUp)

  // Close WebSocket if connected
  if (ws) {
    ws.close()
  }
})
</script>

<template>
  <div class="snowball-game">
    <!-- Game Header -->
    <div class="game-header">
      <div class="player-side">
        <div class="health-bar player-health">
          <div class="health-label">
            <span class="icon">:)</span>
            <span>{{ userName }}</span>
          </div>
          <div class="health-bar-bg">
            <div
              class="health-bar-fill"
              :style="{ width: player.health + '%', background: playerHealthColor }"
            ></div>
            <span class="health-value">{{ player.health }}</span>
          </div>
        </div>
      </div>
      <div class="game-info">
        <h1>Snowball Fight</h1>
        <div class="mode-badge">{{ gameMode === 'multi' ? 'Multiplayer' : 'Single Player' }}</div>
      </div>
      <div class="opponent-side" v-if="gameMode === 'multi' && isConnected">
        <div class="health-bar opponent-health">
          <div class="health-label">
            <span>{{ opponent.name || 'Opponent' }}</span>
            <span class="icon">:(</span>
          </div>
          <div class="health-bar-bg">
            <div
              class="health-bar-fill"
              :style="{ width: opponent.health + '%' }"
            ></div>
            <span class="health-value">{{ opponent.health }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Game Canvas -->
    <div class="game-container" ref="gameContainer">
      <canvas
        ref="gameCanvas"
        :width="canvasWidth"
        :height="canvasHeight"
      ></canvas>
    </div>

    <!-- Game Controls -->
    <div class="game-controls">
      <div class="controls-row">
        <div class="instructions-inline">
          <kbd>W</kbd><kbd>A</kbd><kbd>S</kbd><kbd>D</kbd>
          <span>Move</span>
          <kbd>SPACE</kbd>
          <span>Hold to charge, release to throw</span>
        </div>
        <div class="buttons">
          <el-button
            v-if="!gameStarted && !isMatching"
            type="primary"
            @click="gameMode === 'multi' ? startMatching() : startGame()"
          >
            {{ gameMode === 'single' ? 'Start Game' : 'Start Matching' }}
          </el-button>
          <el-button
            v-if="isMatching"
            type="danger"
            @click="cancelMatching"
          >
            Cancel
          </el-button>
          <el-button
            v-if="gameStarted"
            type="warning"
            @click="restartGame"
          >
            Restart
          </el-button>
          <el-button
            v-if="!gameStarted && !isMatching"
            @click="switchMode"
          >
            Switch to {{ gameMode === 'single' ? 'Multiplayer' : 'Single Player' }}
          </el-button>
        </div>
      </div>
    </div>

    <!-- Game Over Dialog -->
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
        <el-button type="primary" @click="playAgain">Play Again</el-button>
        <el-button @click="backToMenu">Back to Menu</el-button>
      </template>
    </el-dialog>
  </div>
</template>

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
      radial-gradient(circle at 45% 60%, rgba(255, 255, 255, 0.15) 0%, transparent 1.5%);
    pointer-events: none;
  }
}

.game-header {
  width: 100%;
  max-width: 1200px;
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

.opponent-health {
  text-align: right;

  .health-label {
    justify-content: flex-end;
  }
}

.player-side,
.opponent-side {
  flex: 1;
  max-width: 280px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.opponent-side {
  align-items: flex-end;
}

.game-info {
  text-align: center;
  color: #E3F2FD;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);

  h1 {
    font-size: 32px;
    margin: 0 0 5px 0;
    font-weight: 700;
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
  }

  .result-message {
    font-size: 18px;
    color: #666;
    margin: 0;
    font-weight: 500;
  }
}

// Element Plus button styling
:deep(.el-button) {
  border-radius: 12px;
  font-weight: 600;
  transition: all 0.3s ease;

  &.el-button--primary {
    background: linear-gradient(135deg, #667eea, #764ba2);
    border: none;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 16px rgba(102, 126, 234, 0.4);
    }
  }

  &.el-button--warning {
    background: linear-gradient(135deg, #f39c12, #e67e22);
    border: none;
  }

  &.el-button--danger {
    background: linear-gradient(135deg, #e74c3c, #c0392b);
    border: none;
  }
}
</style>

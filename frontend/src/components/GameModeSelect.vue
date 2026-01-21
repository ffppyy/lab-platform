<template>
  <el-dialog
    v-model="visible"
    title="选择游戏模式"
    width="500px"
    :close-on-click-modal="false"
    :show-close="false"
    class="game-mode-dialog"
  >
    <div class="mode-container">
      <div class="mode-card" @click="selectMode('single')">
        <div class="mode-icon">🧑🤖</div>
        <h3>单人模式</h3>
        <p>与AI对战，练习技巧</p>
        <div class="difficulty-select">
          <span>难度：</span>
          <el-select v-model="singleDifficulty" size="small" style="width: 100px">
            <el-option label="简单" :value="1"></el-option>
            <el-option label="普通" :value="2"></el-option>
            <el-option label="困难" :value="3"></el-option>
          </el-select>
        </div>
      </div>

      <div class="mode-card" @click="selectMode('multi')">
        <div class="mode-icon">🧑🧑</div>
        <h3>多人模式</h3>
        <p>与真实玩家对战</p>
        <div class="stats-preview" v-if="stats">
          <span>胜率：{{ stats.winRate || 0 }}%</span>
          <span>场次：{{ stats.totalGames || 0 }}</span>
        </div>
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const emit = defineEmits(['select'])

const visible = ref(false)
const singleDifficulty = ref(2)
const stats = ref(null)

const open = () => {
  visible.value = true
  // 获取统计数据
  fetchStats()
}

const close = () => {
  visible.value = false
}

const handleClose = () => {
  close()
}

const selectMode = (mode) => {
  if (mode === 'single') {
    emit('select', { mode: 'single', difficulty: singleDifficulty.value })
  } else {
    emit('select', { mode: 'multi' })
  }
  close()
}

const fetchStats = async () => {
  try {
    const userStr = localStorage.getItem('user')
    if (!userStr) return

    const user = JSON.parse(userStr)
    const res = await request.get(`/api/snowball/stats/${user.id}`)
    if (res.code === 200) {
      stats.value = res.data
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

defineExpose({ open, close })
</script>

<style scoped lang="scss">
.game-mode-dialog {
  :deep(.el-dialog__body) {
    padding: 20px;
  }
}

.mode-container {
  display: flex;
  gap: 20px;
  justify-content: center;
}

.mode-card {
  flex: 1;
  background: linear-gradient(135deg, #e8f4f8 0%, #d1e8f0 100%);
  border-radius: 16px;
  padding: 24px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid transparent;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%);
    opacity: 0;
    transition: opacity 0.3s ease;
  }

  &:hover {
    transform: translateY(-4px);
    border-color: #667eea;
    box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);

    &::before {
      opacity: 1;
    }
  }

  .mode-icon {
    font-size: 48px;
    margin-bottom: 12px;
  }

  h3 {
    font-size: 20px;
    font-weight: 600;
    color: #333;
    margin: 0 0 8px 0;
    position: relative;
  }

  p {
    font-size: 14px;
    color: #666;
    margin: 0 0 16px 0;
    position: relative;
  }

  .difficulty-select {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    font-size: 14px;
    color: #555;
    position: relative;
  }

  .stats-preview {
    display: flex;
    justify-content: center;
    gap: 16px;
    font-size: 13px;
    color: #555;
    position: relative;

    span {
      padding: 4px 12px;
      background: rgba(255, 255, 255, 0.6);
      border-radius: 12px;
      font-weight: 500;
    }
  }
}
</style>

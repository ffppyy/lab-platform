<template>
  <div class="planet-detail">
    <div class="header" :style="{ background: group.color || 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' }">
      <el-button @click="$router.back()" circle>
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <h1>{{ group.name }}</h1>
      <div class="member-count">{{ members.length }} 位成员</div>
    </div>

    <div class="content">
      <!-- 导师信息卡 + 学生卫星环 -->
      <el-card class="orbit-system-card" shadow="hover">
        <div class="orbit-container">
          <!-- 中央导师头像 -->
          <div class="mentor-center">
            <el-avatar :size="120" :src="mentorAvatar" class="mentor-avatar">
              {{ group.mentorName ? group.mentorName.charAt(0) : '?' }}
            </el-avatar>
            <div class="mentor-name">{{ group.mentorName || '导师' }}</div>
          </div>

          <!-- 学生卫星轨道 -->
          <div v-if="members.length > 0" class="satellite-orbit">
            <div
              v-for="(student, index) in members"
              :key="student.userId"
              class="satellite"
              :style="getSatelliteStyle(index)"
              @click="goToUser(student.userId)"
            >
              <el-tooltip :content="`${student.realName || student.username} - 活跃度: ${student.activityScore || 0}`" placement="top">
                <el-avatar
                  :size="getSatelliteSize(student.activityScore)"
                  :src="student.avatar || defaultAvatar"
                  class="satellite-avatar"
                >
                  {{ student.realName ? student.realName.charAt(0) : '?' }}
                </el-avatar>
              </el-tooltip>
            </div>
          </div>

          <!-- 团队信息 -->
          <div class="team-info">
            <div class="team-name">{{ group.name }}</div>
            <div v-if="group.description" class="team-description">{{ group.description }}</div>
            <div v-if="group.researchDirection" class="team-direction">
              <el-tag type="success" size="large">{{ group.researchDirection }}</el-tag>
            </div>
            <div class="team-stats">
              <div class="stat-item">
                <el-icon class="stat-icon"><User /></el-icon>
                <span>{{ members.length }} 位成员</span>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 团队成员列表（网格视图） -->
      <el-card class="members-list-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>团队成员</span>
            <el-tag size="small">{{ members.length }} 人</el-tag>
          </div>
        </template>

        <el-empty v-if="members.length === 0" description="暂无团队成员" />

        <div v-else class="members-grid">
          <div
            v-for="student in members"
            :key="student.userId"
            class="member-card"
            @click="goToUser(student.userId)"
          >
            <el-avatar :size="70" :src="student.avatar || defaultAvatar" class="member-avatar">
              {{ student.realName ? student.realName.charAt(0) : '?' }}
            </el-avatar>
            <div class="member-name">{{ student.realName || student.username }}</div>
            <div class="member-meta">
              <span v-if="student.grade" class="grade">{{ student.grade }}</span>
              <span v-if="student.researchDirection" class="direction">{{ student.researchDirection }}</span>
            </div>
            <div class="member-activity">
              <el-icon><Star /></el-icon>
              活跃度: {{ student.activityScore || 0 }}
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { spaceAPI } from '@/api'

const route = useRoute()
const router = useRouter()

const group = ref({})
const members = ref([])
const loading = ref(false)

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

const mentorAvatar = computed(() => {
  // 可以根据导师ID获取真实头像
  return defaultAvatar
})

// 计算卫星（学生）位置
const getSatelliteStyle = (index) => {
  const total = members.value.length
  const angle = (index / total) * 2 * Math.PI - Math.PI / 2 // 从顶部开始
  const radius = 220 // 轨道半径

  return {
    left: `calc(50% + ${Math.cos(angle) * radius}px)`,
    top: `calc(50% + ${Math.sin(angle) * radius}px)`,
    transform: 'translate(-50%, -50%)',
    animationDelay: `${index * 0.1}s`
  }
}

// 根据活跃度计算头像大小
const getSatelliteSize = (activityScore) => {
  if (!activityScore) return 50
  if (activityScore >= 80) return 65
  if (activityScore >= 60) return 60
  if (activityScore >= 40) return 55
  return 50
}

const loadGroupDetail = async () => {
  loading.value = true
  try {
    const groupId = route.params.id
    const res = await spaceAPI.getPlanet(groupId)
    if (res.code === 200) {
      group.value = res.data
    } else {
      ElMessage.error(res.message || '获取团队信息失败')
    }
  } catch (error) {
    ElMessage.error('获取团队信息失败')
  } finally {
    loading.value = false
  }
}

const loadMembers = async () => {
  try {
    const groupId = route.params.id
    const res = await spaceAPI.getPlanetMembers(groupId)
    if (res.code === 200) {
      members.value = res.data
    }
  } catch (error) {
    console.error('获取成员列表失败', error)
  }
}

const goToUser = (userId) => {
  router.push(`/user/${userId}`)
}

onMounted(async () => {
  await Promise.all([
    loadGroupDetail(),
    loadMembers()
  ])
})
</script>

<style scoped lang="scss">
.planet-detail {
  min-height: 100vh;
  background: linear-gradient(180deg, #1a1a2e 0%, #16213e 100%);
}

.header {
  padding: 30px;
  color: white;
  display: flex;
  align-items: center;
  gap: 20px;

  h1 {
    font-size: 32px;
    font-weight: 700;
    margin: 0;
    flex: 1;
  }

  .member-count {
    font-size: 14px;
    opacity: 0.9;
  }
}

.content {
  padding: 30px;
  max-width: 1200px;
  margin: 0 auto;
}

.orbit-system-card {
  margin-bottom: 30px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);

  :deep(.el-card__body) {
    padding: 60px 20px;
    background: transparent;
  }

  :deep(.el-card__header) {
    background: transparent;
    border-bottom: none;
  }
}

.orbit-container {
  position: relative;
  width: 100%;
  height: 600px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mentor-center {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  z-index: 10;

  .mentor-avatar {
    border: 5px solid rgba(255, 255, 255, 0.3);
    box-shadow: 0 0 30px rgba(102, 126, 234, 0.5);
    animation: pulse 2s ease-in-out infinite;
  }

  .mentor-name {
    margin-top: 15px;
    font-size: 20px;
    font-weight: 700;
    color: white;
    text-shadow: 0 2px 10px rgba(0, 0, 0, 0.5);
  }
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
    box-shadow: 0 0 30px rgba(102, 126, 234, 0.5);
  }
  50% {
    transform: scale(1.05);
    box-shadow: 0 0 40px rgba(102, 126, 234, 0.8);
  }
}

.satellite-orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 440px;
  height: 440px;
  border: 2px dashed rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  animation: rotate 60s linear infinite;
}

@keyframes rotate {
  from {
    transform: translate(-50%, -50%) rotate(0deg);
  }
  to {
    transform: translate(-50%, -50%) rotate(360deg);
  }
}

.satellite {
  position: absolute;
  cursor: pointer;
  transition: all 0.3s ease;

  &::before {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 8px;
    height: 8px;
    background: rgba(255, 255, 255, 0.5);
    border-radius: 50%;
    transform: translate(-50%, -50%);
  }

  .satellite-avatar {
    border: 3px solid rgba(255, 255, 255, 0.5);
    box-shadow: 0 0 15px rgba(102, 126, 234, 0.4);
    animation: counter-rotate 60s linear infinite;
    position: relative;
    z-index: 1;
  }

  &:hover {
    transform: translate(-50%, -50%) scale(1.2) !important;
    z-index: 100;

    .satellite-avatar {
      box-shadow: 0 0 25px rgba(102, 126, 234, 0.8);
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

.team-info {
  position: absolute;
  bottom: 40px;
  left: 50%;
  transform: translateX(-50%);
  text-align: center;
  color: white;
  width: 100%;
  max-width: 500px;

  .team-name {
    font-size: 24px;
    font-weight: 700;
    margin-bottom: 10px;
  }

  .team-description {
    font-size: 14px;
    opacity: 0.9;
    margin-bottom: 15px;
    line-height: 1.6;
  }

  .team-direction {
    margin-bottom: 15px;
  }

  .team-stats {
    display: flex;
    justify-content: center;
    gap: 20px;

    .stat-item {
      display: flex;
      align-items: center;
      gap: 5px;
      font-size: 14px;
      opacity: 0.9;

      .stat-icon {
        font-size: 18px;
      }
    }
  }
}

.members-list-card {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);

  :deep(.el-card__body) {
    background: transparent;
  }

  :deep(.el-card__header) {
    background: transparent;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
    color: white;
  }
}

.members-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.member-card {
  padding: 20px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background: rgba(255, 255, 255, 0.03);

  &:hover {
    background: rgba(255, 255, 255, 0.08);
    transform: translateY(-5px);
    box-shadow: 0 10px 30px rgba(0, 0, 0, 0.3);
  }

  .member-avatar {
    margin-bottom: 12px;
    border: 3px solid rgba(102, 126, 234, 0.3);
  }

  .member-name {
    font-size: 16px;
    font-weight: 600;
    color: white;
    margin-bottom: 8px;
  }

  .member-meta {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-bottom: 10px;
    font-size: 12px;
    color: rgba(255, 255, 255, 0.7);

    .grade {
      padding: 2px 8px;
      background: rgba(102, 126, 234, 0.3);
      border-radius: 10px;
    }

    .direction {
      font-size: 12px;
    }
  }

  .member-activity {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 5px;
    font-size: 12px;
    color: rgba(255, 255, 255, 0.8);

    .el-icon {
      font-size: 14px;
      color: #f5ba5a;
    }
  }
}
</style>

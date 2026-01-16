<template>
  <div class="planet-detail">
    <div class="content">
      <!-- 团队基本信息 -->
      <el-card class="team-info-card" shadow="hover">
        <div class="team-header">
          <div class="header-left">
            <el-button @click="$router.back()" circle class="back-button-inline">
              <el-icon><ArrowLeft /></el-icon>
            </el-button>
            <h1 class="team-name">{{ group.name }}</h1>
          </div>
          <div class="team-meta">
            <el-tag size="large" type="success">{{ members.length }} 位成员</el-tag>
          </div>
        </div>
        <div v-if="group.description" class="team-description">
          <div class="description-label">团队简介</div>
          <div class="description-content">{{ group.description }}</div>
        </div>
        <div v-if="group.researchDirection" class="team-direction">
          <el-icon><Compass /></el-icon>
          <span>{{ group.researchDirection }}</span>
        </div>
      </el-card>

      <!-- 团队成果 -->
      <el-card class="team-achievements-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>团队成果</span>
            <el-tag size="small">{{ publications.length }} 篇论文</el-tag>
          </div>
        </template>

        <el-empty v-if="publications.length === 0" description="暂无团队成果" />

        <div v-else class="publications-list">
          <div
            v-for="pub in publications"
            :key="pub.id"
            class="publication-item"
          >
            <div class="pub-title">{{ pub.title }}</div>
            <div class="pub-meta">
              <span class="pub-venue">{{ pub.venue }}</span>
              <span class="pub-date">{{ formatDate(pub.publicationDate) }}</span>
            </div>
            <div v-if="pub.abstract" class="pub-abstract">{{ pub.abstract }}</div>
            <div class="pub-tags">
              <el-tag v-if="pub.type" size="small" :type="getTypeColor(pub.type)">
                {{ getTypeLabel(pub.type) }}
              </el-tag>
              <el-tag v-if="pub.status" size="small" :type="getStatusColor(pub.status)">
                {{ pub.status }}
              </el-tag>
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
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Compass, Star } from '@element-plus/icons-vue'
import { spaceAPI } from '@/api'

const route = useRoute()
const router = useRouter()

const group = ref({})
const members = ref([])
const publications = ref([])
const loading = ref(false)

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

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

const loadPublications = async () => {
  try {
    const groupId = route.params.id
    // TODO: 需要后端提供获取团队成果的 API
    // const res = await spaceAPI.getGroupPublications(groupId)
    // if (res.code === 200) {
    //   publications.value = res.data
    // }

    // 临时模拟数据
    publications.value = []
  } catch (error) {
    console.error('获取团队成果失败', error)
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long' })
}

const getTypeLabel = (type) => {
  const typeMap = {
    'journal': '期刊',
    'conference': '会议',
    'preprint': '预印本',
    'other': '其他'
  }
  return typeMap[type] || type
}

const getTypeColor = (type) => {
  const colorMap = {
    'journal': 'success',
    'conference': 'primary',
    'preprint': 'info',
    'other': 'info'
  }
  return colorMap[type] || 'info'
}

const getStatusColor = (status) => {
  const colorMap = {
    'published': 'success',
    'in_review': 'warning',
    'prepared': 'info'
  }
  return colorMap[status] || 'info'
}

const goToUser = (userId) => {
  router.push(`/user/${userId}`)
}

onMounted(async () => {
  await Promise.all([
    loadGroupDetail(),
    loadMembers(),
    loadPublications()
  ])
})
</script>

<style scoped lang="scss">
.planet-detail {
  min-height: 100vh;
  background: linear-gradient(180deg, #1a1a2e 0%, #16213e 100%);
  position: relative;
}

.content {
  padding: 30px;
  padding-top: 60px;
  max-width: 1200px;
  margin: 0 auto;
}

// 团队信息卡片
.team-info-card {
  margin-bottom: 20px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);

  :deep(.el-card__body) {
    background: transparent;
  }

  .team-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;

    .header-left {
      display: flex;
      align-items: center;
      gap: 15px;
    }

    .back-button-inline {
      background: rgba(255, 255, 255, 0.1);
      border: 1px solid rgba(255, 255, 255, 0.2);
      color: white;
      transition: all 0.3s ease;
      flex-shrink: 0;

      &:hover {
        background: rgba(255, 255, 255, 0.2);
        transform: scale(1.1);
      }
    }

    .team-name {
      font-size: 32px;
      font-weight: 700;
      color: white;
      margin: 0;
    }

    .team-meta {
      display: flex;
      gap: 10px;
    }
  }

  .team-description {
    margin-bottom: 20px;

    .description-label {
      font-size: 14px;
      font-weight: 600;
      color: rgba(255, 255, 255, 0.7);
      margin-bottom: 10px;
      text-transform: uppercase;
      letter-spacing: 1px;
    }

    .description-content {
      font-size: 15px;
      color: rgba(255, 255, 255, 0.9);
      line-height: 1.8;
      padding: 15px;
      background: rgba(255, 255, 255, 0.05);
      border-radius: 8px;
      border-left: 3px solid #667eea;
    }
  }

  .team-direction {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 16px;
    background: rgba(102, 126, 234, 0.1);
    border-radius: 8px;
    color: white;
    font-size: 15px;

    .el-icon {
      font-size: 18px;
      color: #667eea;
    }
  }
}

// 团队成果卡片
.team-achievements-card {
  margin-bottom: 20px;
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

  .publications-list {
    display: flex;
    flex-direction: column;
    gap: 15px;
  }

  .publication-item {
    padding: 20px;
    background: rgba(255, 255, 255, 0.03);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 10px;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(255, 255, 255, 0.08);
      transform: translateY(-2px);
      box-shadow: 0 8px 20px rgba(0, 0, 0, 0.3);
    }

    .pub-title {
      font-size: 17px;
      font-weight: 600;
      color: white;
      margin-bottom: 10px;
      line-height: 1.5;
    }

    .pub-meta {
      display: flex;
      gap: 15px;
      margin-bottom: 10px;
      font-size: 13px;

      .pub-venue {
        color: #667eea;
        font-weight: 500;
      }

      .pub-date {
        color: rgba(255, 255, 255, 0.6);
      }
    }

    .pub-abstract {
      font-size: 14px;
      color: rgba(255, 255, 255, 0.7);
      line-height: 1.6;
      margin-bottom: 12px;
      display: -webkit-box;
      -webkit-line-clamp: 3;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .pub-tags {
      display: flex;
      gap: 8px;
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

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 18px;
  font-weight: 600;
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

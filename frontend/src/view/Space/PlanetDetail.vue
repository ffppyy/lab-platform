<template>
  <div class="planet-detail">
    <div class="content">
      <!-- Team basic info -->
      <el-card class="team-info-card" shadow="hover">
        <div class="team-header">
          <div class="header-left">
            <el-button @click="$router.back()" circle class="back-button-inline">
              <el-icon><ArrowLeft /></el-icon>
            </el-button>
            <h1 class="team-name">{{ group.name }}</h1>
          </div>
          <div class="team-meta">
            <el-tag size="large" type="success">{{ members.length }} Members</el-tag>
          </div>
        </div>
        <div v-if="group.description" class="team-description">
          <div class="description-label">Team Overview</div>
          <div class="description-content">{{ group.description }}</div>
        </div>
        <div v-if="group.researchDirection" class="team-direction">
          <el-icon><Compass /></el-icon>
          <span>{{ group.researchDirection }}</span>
        </div>
      </el-card>

      <!-- Team achievements -->
      <el-card class="team-achievements-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>Team Publications</span>
            <el-tag size="small">{{ publications.length }} papers</el-tag>
          </div>
        </template>

        <el-empty v-if="publications.length === 0" description="No publications yet" />

        <div v-else class="publications-list">
          <div
            v-for="pub in publications"
            :key="pub.id"
            class="publication-item"
          >
            <div class="pub-title">{{ pub.title }}</div>
            <div class="pub-meta">
              <span class="pub-venue">{{ pub.venue || 'Unknown venue' }}</span>
              <span class="pub-date">{{ formatDate(pub.publicationDate) }}</span>
            </div>
            <div v-if="pub.abstractContent" class="pub-abstract">{{ pub.abstractContent }}</div>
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

      <!-- Team members list (grid view) -->
      <el-card class="members-list-card" shadow="hover">
        <template #header>
          <div class="card-header">
            <span>Team Members</span>
            <el-tag size="small">{{ members.length }} people</el-tag>
          </div>
        </template>

        <el-empty v-if="members.length === 0" description="No team members" />

        <div v-else class="members-grid">
          <div
            v-for="student in members"
            :key="student.userId"
            class="member-card"
            @click="goToUser(student.userId)"
          >
            <el-avatar :size="70" :src="student.avatar || defaultAvatar" class="member-avatar">
              {{ student.nickname ? student.nickname.charAt(0) : '?' }}
            </el-avatar>
            <div class="member-name">{{ student.nickname || student.username }}</div>
            <div class="member-meta">
              <span v-if="student.grade" class="grade">{{ student.grade }}</span>
              <span v-if="student.researchDirection" class="direction">{{ student.researchDirection }}</span>
            </div>
            <div class="member-activity">
              <el-icon><Star /></el-icon>
              Activity: {{ student.activityScore || 0 }}
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Compass, Star } from '@element-plus/icons-vue'
import { spaceAPI } from '@/api/Space'
import { publicationAPI } from '@/api/Publication'
import type { PlanetDetail, PlanetMember } from '@/types/Space'
import type { Publication } from '@/types/Publication'

interface MemberData extends PlanetMember {
  avatar?: string
  username?: string
  grade?: string
  researchDirection?: string
  activityScore?: number
}

const route = useRoute()
const router = useRouter()

const group: Ref<Partial<PlanetDetail>> = ref({})
const members: Ref<MemberData[]> = ref([])
const publications: Ref<Publication[]> = ref([])
const loading = ref(false)

const defaultAvatar = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Ccircle cx="50" cy="50" r="50" fill="%23667eea"/%3E%3Ctext x="50" y="60" font-size="40" text-anchor="middle" fill="white" font-family="Arial"%3E%3F%3C/text%3E%3C/svg%3E'

const loadGroupDetail = async (): Promise<void> => {
  loading.value = true
  try {
    const groupId = Number(route.params.id)
    const res = await spaceAPI.getPlanet(groupId)
    if (res.code === 200) {
      group.value = res.data
    } else {
      ElMessage.error(res.message || 'Failed to load team info')
    }
  } catch (error) {
    ElMessage.error('Failed to load team info')
  } finally {
    loading.value = false
  }
}

const loadMembers = async (): Promise<void> => {
  try {
    const groupId = Number(route.params.id)
    const res = await spaceAPI.getPlanetMembers(groupId)
    if (res.code === 200) {
      members.value = res.data as MemberData[]
    }
  } catch (error) {
    console.error('Failed to load members', error)
  }
}

const loadPublications = async (): Promise<void> => {
  try {
    const groupId = Number(route.params.id)
    const res = await publicationAPI.getGroupPublications(groupId)
    if (res.code === 200) {
      publications.value = res.data || []
    }
  } catch (error) {
    console.error('Failed to load publications', error)
  }
}

const formatDate = (dateStr: string | undefined): string => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('en-US', { year: 'numeric', month: 'long' })
}

const getTypeLabel = (type: string): string => {
  const typeMap: Record<string, string> = {
    'journal': 'Journal',
    'conference': 'Conference',
    'preprint': 'Preprint',
    'other': 'Other'
  }
  return typeMap[type] || type
}

const getTypeColor = (type: string): 'success' | 'primary' | 'info' | 'warning' | 'danger' => {
  const colorMap: Record<string, 'success' | 'primary' | 'info' | 'warning' | 'danger'> = {
    'journal': 'success',
    'conference': 'primary',
    'preprint': 'info',
    'other': 'info'
  }
  return colorMap[type] || 'info'
}

const getStatusColor = (status: string): 'success' | 'warning' | 'info' | 'primary' | 'danger' => {
  const colorMap: Record<string, 'success' | 'warning' | 'info' | 'primary' | 'danger'> = {
    'published': 'success',
    'in_review': 'warning',
    'prepared': 'info'
  }
  return colorMap[status] || 'info'
}

const goToUser = (userId: number): void => {
  router.push(`/app/user/${userId}`)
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
// Scholarly Cosmos Design System
.planet-detail {
  --scholarly-gold: #c9a962;
  --scholarly-gold-soft: rgba(201, 169, 98, 0.15);
  --scholarly-gold-glow: rgba(201, 169, 98, 0.4);
  --scholarly-ink: #faf8f5;
  --scholarly-paper: rgba(250, 248, 245, 0.95);
  --scholarly-serif: 'Noto Serif SC', 'Songti SC', serif;
  --cosmos-deep: #0d0d1a;
  --cosmos-mid: #1a1a2e;
  --cosmos-light: #2d2d44;

  min-height: 100vh;
  background: linear-gradient(180deg, var(--cosmos-deep) 0%, var(--cosmos-mid) 50%, var(--cosmos-light) 100%);
  position: relative;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background-image:
      radial-gradient(2px 2px at 20px 30px, var(--scholarly-gold), rgba(0,0,0,0)),
      radial-gradient(2px 2px at 40px 70px, #fff, rgba(0,0,0,0)),
      radial-gradient(1px 1px at 90px 40px, rgba(201, 169, 98, 0.6), rgba(0,0,0,0)),
      radial-gradient(2px 2px at 160px 120px, #fff, rgba(0,0,0,0)),
      radial-gradient(1px 1px at 230px 80px, var(--scholarly-gold), rgba(0,0,0,0));
    background-size: 250px 200px;
    opacity: 0.4;
    pointer-events: none;
    animation: twinkle 4s ease-in-out infinite;
  }
}

@keyframes twinkle {
  0%, 100% { opacity: 0.4; }
  50% { opacity: 0.6; }
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.content {
  padding: 30px;
  padding-top: 60px;
  max-width: 1200px;
  margin: 0 auto;
  position: relative;
  z-index: 1;
}

// Team info card - Scholarly Cosmos Style
.team-info-card {
  margin-bottom: 24px;
  background: rgba(13, 13, 26, 0.8);
  border: 1px solid rgba(201, 169, 98, 0.2);
  border-radius: 16px;
  backdrop-filter: blur(10px);
  animation: fadeInUp 0.6s ease-out;

  :deep(.el-card__body) {
    background: transparent;
    padding: 28px;
  }

  .team-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 24px;
    padding-bottom: 20px;
    border-bottom: 1px solid rgba(201, 169, 98, 0.15);

    .header-left {
      display: flex;
      align-items: center;
      gap: 16px;
    }

    .back-button-inline {
      background: rgba(201, 169, 98, 0.1);
      border: 1px solid rgba(201, 169, 98, 0.3);
      color: var(--scholarly-gold);
      transition: all 0.3s ease;
      flex-shrink: 0;

      &:hover {
        background: rgba(201, 169, 98, 0.2);
        border-color: var(--scholarly-gold);
        transform: scale(1.05);
        box-shadow: 0 0 12px var(--scholarly-gold-glow);
      }
    }

    .team-name {
      font-family: var(--scholarly-serif);
      font-size: 32px;
      font-weight: 600;
      color: var(--scholarly-ink);
      margin: 0;
      text-shadow: 0 0 20px rgba(201, 169, 98, 0.3);
    }

    .team-meta {
      display: flex;
      gap: 12px;

      :deep(.el-tag) {
        background: rgba(201, 169, 98, 0.15);
        border-color: rgba(201, 169, 98, 0.3);
        color: var(--scholarly-gold);
        font-weight: 500;
      }
    }
  }

  .team-description {
    margin-bottom: 24px;

    .description-label {
      font-family: var(--scholarly-serif);
      font-size: 14px;
      font-weight: 600;
      color: var(--scholarly-gold);
      margin-bottom: 12px;
      text-transform: uppercase;
      letter-spacing: 2px;
    }

    .description-content {
      font-size: 15px;
      color: rgba(250, 248, 245, 0.85);
      line-height: 1.9;
      padding: 18px;
      background: rgba(201, 169, 98, 0.05);
      border-radius: 10px;
      border-left: 3px solid var(--scholarly-gold);
    }
  }

  .team-direction {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 18px;
    background: rgba(201, 169, 98, 0.08);
    border-radius: 10px;
    border: 1px solid rgba(201, 169, 98, 0.15);
    color: rgba(250, 248, 245, 0.9);
    font-size: 15px;

    .el-icon {
      font-size: 20px;
      color: var(--scholarly-gold);
    }
  }
}

// Team achievements card - Scholarly Cosmos Style
.team-achievements-card {
  margin-bottom: 24px;
  background: rgba(13, 13, 26, 0.8);
  border: 1px solid rgba(201, 169, 98, 0.2);
  border-radius: 16px;
  backdrop-filter: blur(10px);
  animation: fadeInUp 0.6s ease-out 0.1s backwards;

  :deep(.el-card__body) {
    background: transparent;
    padding: 24px;
  }

  :deep(.el-card__header) {
    background: rgba(201, 169, 98, 0.05);
    border-bottom: 1px solid rgba(201, 169, 98, 0.15);
    color: var(--scholarly-ink);
    padding: 18px 24px;
  }

  .publications-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .publication-item {
    padding: 22px;
    background: rgba(201, 169, 98, 0.03);
    border: 1px solid rgba(201, 169, 98, 0.12);
    border-radius: 12px;
    transition: all 0.3s ease;

    &:hover {
      background: rgba(201, 169, 98, 0.08);
      transform: translateY(-3px);
      box-shadow: 0 12px 32px rgba(0, 0, 0, 0.3), 0 0 20px var(--scholarly-gold-soft);
      border-color: rgba(201, 169, 98, 0.25);
    }

    .pub-title {
      font-family: var(--scholarly-serif);
      font-size: 17px;
      font-weight: 600;
      color: var(--scholarly-ink);
      margin-bottom: 12px;
      line-height: 1.6;
    }

    .pub-meta {
      display: flex;
      gap: 16px;
      margin-bottom: 12px;
      font-size: 13px;

      .pub-venue {
        color: var(--scholarly-gold);
        font-weight: 500;
      }

      .pub-date {
        color: rgba(250, 248, 245, 0.5);
      }
    }

    .pub-abstract {
      font-size: 14px;
      color: rgba(250, 248, 245, 0.7);
      line-height: 1.7;
      margin-bottom: 14px;
      display: -webkit-box;
      -webkit-line-clamp: 3;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }

    .pub-tags {
      display: flex;
      gap: 10px;

      :deep(.el-tag) {
        background: rgba(201, 169, 98, 0.1);
        border-color: rgba(201, 169, 98, 0.2);
        color: rgba(250, 248, 245, 0.8);
      }
    }
  }
}

// Members list card - Scholarly Cosmos Style
.members-list-card {
  background: rgba(13, 13, 26, 0.8);
  border: 1px solid rgba(201, 169, 98, 0.2);
  border-radius: 16px;
  backdrop-filter: blur(10px);
  animation: fadeInUp 0.6s ease-out 0.2s backwards;

  :deep(.el-card__body) {
    background: transparent;
    padding: 24px;
  }

  :deep(.el-card__header) {
    background: rgba(201, 169, 98, 0.05);
    border-bottom: 1px solid rgba(201, 169, 98, 0.15);
    color: var(--scholarly-ink);
    padding: 18px 24px;
  }
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-family: var(--scholarly-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--scholarly-ink);

  :deep(.el-tag) {
    background: rgba(201, 169, 98, 0.15);
    border-color: rgba(201, 169, 98, 0.3);
    color: var(--scholarly-gold);
  }
}

.members-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.member-card {
  padding: 24px 20px;
  border: 1px solid rgba(201, 169, 98, 0.15);
  border-radius: 14px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background: rgba(201, 169, 98, 0.03);

  &:hover {
    background: rgba(201, 169, 98, 0.08);
    transform: translateY(-6px);
    box-shadow: 0 12px 36px rgba(0, 0, 0, 0.35), 0 0 24px var(--scholarly-gold-soft);
    border-color: rgba(201, 169, 98, 0.3);

    .member-avatar {
      box-shadow: 0 0 16px var(--scholarly-gold-glow);
    }
  }

  .member-avatar {
    margin-bottom: 14px;
    border: 3px solid var(--scholarly-gold);
    box-shadow: 0 0 12px rgba(201, 169, 98, 0.3);
    transition: box-shadow 0.3s ease;
  }

  .member-name {
    font-family: var(--scholarly-serif);
    font-size: 16px;
    font-weight: 600;
    color: var(--scholarly-ink);
    margin-bottom: 10px;
  }

  .member-meta {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    margin-bottom: 12px;
    font-size: 12px;
    color: rgba(250, 248, 245, 0.65);

    .grade {
      padding: 3px 10px;
      background: rgba(201, 169, 98, 0.2);
      border-radius: 12px;
      color: var(--scholarly-gold);
      font-weight: 500;
    }

    .direction {
      font-size: 12px;
      opacity: 0.8;
    }
  }

  .member-activity {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    font-size: 12px;
    color: rgba(250, 248, 245, 0.75);
    padding-top: 10px;
    border-top: 1px solid rgba(201, 169, 98, 0.1);

    .el-icon {
      font-size: 15px;
      color: var(--scholarly-gold);
    }
  }
}

// Empty state styling
:deep(.el-empty) {
  .el-empty__description {
    color: rgba(250, 248, 245, 0.6);
  }
}
</style>

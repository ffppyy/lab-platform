<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadProps, UploadFile } from 'element-plus'
import { Plus, Search, Star, StarFilled, User, Clock, Trophy, Location, Upload } from '@element-plus/icons-vue'
import { gameAPI, type Game } from '@/api/Game'
import { randomImage } from '@/utils/RandomImage'
import Request from '@/utils/Request'

// 默认游戏封面（游戏手柄图片）
const defaultCover = 'https://images.unsplash.com/photo-1612287230202-1ff1d85d1bdf?w=400&q=80'

// 游戏类型
const gameTypes = [
  { id: '', name: '全部', icon: '🎮' },
  { id: 'board', name: '桌游', icon: '🎲' },
  { id: 'pc', name: '端游', icon: '💻' },
  { id: 'mobile', name: '手游', icon: '📱' },
  { id: 'console', name: '主机', icon: '🕹️' },
  { id: 'other', name: '其他', icon: '🎯' }
]

// 难度映射
const difficultyMap: Record<string, { label: string; color: string }> = {
  easy: { label: '简单', color: '#22c55e' },
  medium: { label: '中等', color: '#f59e0b' },
  hard: { label: '困难', color: '#ef4444' }
}

const loading = ref(false)
const games = ref<Game[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)

// 筛选条件
const activeType = ref('')
const ownedFilter = ref<number | null>(null)
const keyword = ref('')

// 添加游戏对话框
const addDialogVisible = ref(false)
const aiGenerating = ref(false)
const submitting = ref(false)
const coverUploading = ref(false) // 封面上传中

// 游戏详情对话框
const detailDialogVisible = ref(false)
const currentGame = ref<Game | null>(null)

// 查看游戏详情
const showGameDetail = (game: Game) => {
  currentGame.value = game
  detailDialogVisible.value = true
}
const addForm = ref<Partial<Game>>({
  name: '',
  type: 'board',
  description: '',
  coverImage: '',
  minPlayers: 1,
  maxPlayers: null,
  playTime: '',
  difficulty: 'medium',
  platform: '',
  tags: '',
  ownedByLab: 0,
  location: ''
})

// 上传封面图片到COS
const handleCoverUpload: UploadProps['customRequest'] = async (options) => {
  const file = options.file as File
  coverUploading.value = true

  const formData = new FormData()
  formData.append('file', file)

  try {
    const res = await Request.instance.request<{ url: string; thumbnail: string }>({
      url: '/file/upload/game-cover',
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.code === 200 && res.data) {
      addForm.value.coverImage = res.data.url
      ElMessage.success('封面上传成功')
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (e) {
    ElMessage.error('上传失败')
  } finally {
    coverUploading.value = false
  }
}

// 上传前检查
const beforeCoverUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt10M = file.size / 1024 / 1024 < 10

  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt10M) {
    ElMessage.error('图片大小不能超过10MB')
    return false
  }
  return true
}

// 获取游戏列表
const fetchGames = async () => {
  loading.value = true
  try {
    const res = await gameAPI.getGames({
      type: activeType.value || undefined,
      ownedByLab: ownedFilter.value ?? undefined,
      keyword: keyword.value || undefined,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    if (res.code === 200) {
      games.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

// 切换类型
const handleTypeChange = (type: string) => {
  activeType.value = type
  pageNum.value = 1
  fetchGames()
}

// 搜索
const handleSearch = () => {
  pageNum.value = 1
  fetchGames()
}

// 切换想玩
const handleToggleWant = async (game: Game) => {
  try {
    const res = await gameAPI.toggleWantPlay(game.id)
    if (res.code === 200) {
      game.isWantPlay = res.data.isWantPlay
      game.wantPlayCount += res.data.isWantPlay ? 1 : -1
      ElMessage.success(res.data.message)
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

// AI生成
const handleAIGenerate = async () => {
  if (!addForm.value.name) {
    ElMessage.warning('请先输入游戏名称')
    return
  }
  aiGenerating.value = true
  try {
    const res = await gameAPI.generateByAI(addForm.value.name, addForm.value.type || 'other')
    if (res.code === 200 && res.data) {
      const data = res.data
      addForm.value = {
        ...addForm.value,
        description: data.description || addForm.value.description,
        minPlayers: data.minPlayers || addForm.value.minPlayers,
        maxPlayers: data.maxPlayers || addForm.value.maxPlayers,
        playTime: data.playTime || addForm.value.playTime,
        difficulty: data.difficulty || addForm.value.difficulty,
        platform: data.platform || addForm.value.platform,
        tags: data.tags || addForm.value.tags
      }
      ElMessage.success('AI已填充游戏信息')
    }
  } catch (e) {
    ElMessage.error('AI生成失败，请手动填写')
  } finally {
    aiGenerating.value = false
  }
}

// 提交添加
const handleAdd = async () => {
  if (!addForm.value.name) {
    ElMessage.warning('请输入游戏名称')
    return
  }
  submitting.value = true
  try {
    const res = await gameAPI.addGame(addForm.value)
    if (res.code === 200) {
      ElMessage.success('添加成功')
      addDialogVisible.value = false
      resetForm()
      fetchGames()
    } else {
      ElMessage.error(res.message || '添加失败')
    }
  } catch (e) {
    ElMessage.error('添加失败')
  } finally {
    submitting.value = false
  }
}

// 重置表单
const resetForm = () => {
  addForm.value = {
    name: '',
    type: 'board',
    description: '',
    coverImage: '',
    minPlayers: 1,
    maxPlayers: null,
    playTime: '',
    difficulty: 'medium',
    platform: '',
    tags: '',
    ownedByLab: 0,
    location: ''
  }
}

// 分页大小改变
const handleSizeChange = (val: number) => {
  pageSize.value = val
  pageNum.value = 1
  fetchGames()
}

// 获取类型图标
const getTypeIcon = (type: string) => gameTypes.find(t => t.id === type)?.icon || '🎮'
const getTypeName = (type: string) => gameTypes.find(t => t.id === type)?.name || '游戏'

onMounted(() => {
  fetchGames()
})
</script>

<template>
  <Swiper :src="randomImage()">
    <div class="banner-content">
      <div class="title">🎮 游戏中心</div>
      <div class="subtitle">一起来玩游戏吧</div>
    </div>
  </Swiper>

  <div class="main">
    <!-- 筛选栏 -->
    <div class="filter-bar">
      <div class="type-tabs">
        <div
          v-for="t in gameTypes"
          :key="t.id"
          class="type-tab"
          :class="{ active: activeType === t.id }"
          @click="handleTypeChange(t.id)"
        >
          <span class="icon">{{ t.icon }}</span>
          <span class="name">{{ t.name }}</span>
        </div>
      </div>

      <div class="filter-right">
        <el-input
          v-model="keyword"
          placeholder="搜索游戏"
          :prefix-icon="Search"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" @click="addDialogVisible = true">添加游戏</el-button>
      </div>
    </div>

    <!-- 快捷筛选 -->
    <div class="quick-filter">
      <el-check-tag :checked="ownedFilter === 1" @change="ownedFilter = ownedFilter === 1 ? null : 1; fetchGames()">
        实验室拥有
      </el-check-tag>
    </div>

    <!-- 游戏列表 -->
    <div class="game-grid" v-loading="loading">
      <div v-for="game in games" :key="game.id" class="game-card" @click="showGameDetail(game)">
        <div class="card-cover">
          <img :src="game.coverImage || defaultCover" :alt="game.name">
          <div class="type-badge">{{ getTypeIcon(game.type) }}</div>
          <div class="want-btn" :class="{ active: game.isWantPlay }" @click.stop="handleToggleWant(game)">
            <el-icon><StarFilled v-if="game.isWantPlay" /><Star v-else /></el-icon>
          </div>
        </div>

        <div class="card-body">
          <el-tooltip :content="game.name" placement="top" :disabled="game.name.length < 12">
            <h3 class="game-name">{{ game.name }}</h3>
          </el-tooltip>
          <el-tooltip :content="game.description" placement="top" :disabled="!game.description || game.description.length < 50">
            <p class="game-desc">{{ game.description || '暂无简介' }}</p>
          </el-tooltip>

          <div class="game-tags" v-if="game.tags">
            <span v-for="tag in game.tags.split(',').slice(0, 3)" :key="tag" class="tag">{{ tag }}</span>
            <span v-if="game.tags.split(',').length > 3" class="tag more">+{{ game.tags.split(',').length - 3 }}</span>
          </div>

          <div class="game-info">
            <span class="info-item">
              <el-icon><User /></el-icon>
              {{ game.minPlayers }}{{ game.maxPlayers ? `-${game.maxPlayers}` : '+' }}人
            </span>
            <span class="info-item" v-if="game.playTime">
              <el-icon><Clock /></el-icon>
              {{ game.playTime }}
            </span>
            <span
              class="info-item difficulty"
              :style="{ color: difficultyMap[game.difficulty]?.color }"
              v-if="game.difficulty"
            >
              {{ difficultyMap[game.difficulty]?.label }}
            </span>
          </div>

          <div class="card-footer">
            <div class="want-count">
              <el-icon><StarFilled /></el-icon>
              {{ game.wantPlayCount }} 人想玩
            </div>
            <div class="owned-badge" v-if="game.ownedByLab">
              <el-icon><Location /></el-icon>
              {{ game.location || '实验室' }}
            </div>
          </div>
        </div>
      </div>

      <Empty v-if="!loading && games.length === 0" info="暂无游戏" />
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="total > 0">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[12, 24, 36, 48]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="fetchGames"
      />
    </div>
  </div>

  <!-- 添加游戏对话框 -->
  <el-dialog v-model="addDialogVisible" title="添加游戏" width="600px" destroy-on-close>
    <el-form :model="addForm" label-width="80px" v-loading="aiGenerating" element-loading-text="AI正在生成游戏信息...">
      <el-form-item label="游戏名称" required>
        <el-input v-model="addForm.name" placeholder="输入游戏名称">
          <template #append>
            <el-button :loading="aiGenerating" @click="handleAIGenerate">
              {{ aiGenerating ? 'AI生成中...' : 'AI填充' }}
            </el-button>
          </template>
        </el-input>
      </el-form-item>

      <el-form-item label="游戏类型">
        <el-select v-model="addForm.type" style="width: 100%">
          <el-option v-for="t in gameTypes.filter(t => t.id)" :key="t.id" :label="t.icon + ' ' + t.name" :value="t.id" />
        </el-select>
      </el-form-item>

      <el-form-item label="游戏简介">
        <el-input v-model="addForm.description" type="textarea" :rows="3" placeholder="游戏介绍" />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="最少人数">
            <el-input-number v-model="addForm.minPlayers" :min="1" :max="100" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="最多人数">
            <el-input-number v-model="addForm.maxPlayers" :min="1" :max="100" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="游戏时长">
            <el-input v-model="addForm.playTime" placeholder="如：30-60分钟" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="难度">
            <el-select v-model="addForm.difficulty" style="width: 100%">
              <el-option label="简单" value="easy" />
              <el-option label="中等" value="medium" />
              <el-option label="困难" value="hard" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="平台">
        <el-input v-model="addForm.platform" placeholder="如：Steam, iOS, 实体桌游" />
      </el-form-item>

      <el-form-item label="标签">
        <el-input v-model="addForm.tags" placeholder="逗号分隔，如：策略,合作,卡牌" />
      </el-form-item>

      <el-form-item label="封面图片">
        <div class="cover-upload-wrapper">
          <!-- URL输入 + 上传按钮 -->
          <div class="cover-input-row">
            <el-input
              v-model="addForm.coverImage"
              placeholder="输入图片链接，或点击上传"
              clearable
            />
            <el-upload
              class="cover-upload-btn"
              :show-file-list="false"
              :custom-request="handleCoverUpload"
              :before-upload="beforeCoverUpload"
              accept="image/*"
            >
              <el-button :loading="coverUploading" :icon="Upload">
                {{ coverUploading ? '上传中' : '上传' }}
              </el-button>
            </el-upload>
          </div>

          <!-- 封面预览 -->
          <div v-if="addForm.coverImage" class="cover-preview">
            <img :src="addForm.coverImage" alt="封面预览" @error="(e: Event) => (e.target as HTMLImageElement).src = defaultCover">
            <span class="preview-tip">封面预览</span>
          </div>
        </div>
      </el-form-item>

      <el-divider content-position="left">实验室信息</el-divider>

      <el-form-item label="实验室有">
        <el-switch v-model="addForm.ownedByLab" :active-value="1" :inactive-value="0" />
      </el-form-item>

      <el-form-item label="存放位置" v-if="addForm.ownedByLab">
        <el-input v-model="addForm.location" placeholder="如：实验室桌游柜" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleAdd">添加</el-button>
    </template>
  </el-dialog>

  <!-- 游戏详情对话框 -->
  <el-dialog v-model="detailDialogVisible" :title="currentGame?.name" width="600px" destroy-on-close>
    <div class="game-detail" v-if="currentGame">
      <!-- 封面和基本信息 -->
      <div class="detail-header">
        <img :src="currentGame.coverImage || defaultCover" class="detail-cover" :alt="currentGame.name">
        <div class="detail-meta">
          <div class="meta-item">
            <span class="label">类型</span>
            <span class="value">{{ getTypeIcon(currentGame.type) }} {{ getTypeName(currentGame.type) }}</span>
          </div>
          <div class="meta-item">
            <span class="label">人数</span>
            <span class="value">{{ currentGame.minPlayers }}{{ currentGame.maxPlayers ? `-${currentGame.maxPlayers}` : '+' }} 人</span>
          </div>
          <div class="meta-item" v-if="currentGame.playTime">
            <span class="label">时长</span>
            <span class="value">{{ currentGame.playTime }}</span>
          </div>
          <div class="meta-item" v-if="currentGame.difficulty">
            <span class="label">难度</span>
            <span class="value" :style="{ color: difficultyMap[currentGame.difficulty]?.color }">
              {{ difficultyMap[currentGame.difficulty]?.label }}
            </span>
          </div>
          <div class="meta-item" v-if="currentGame.platform">
            <span class="label">平台</span>
            <span class="value">{{ currentGame.platform }}</span>
          </div>
          <div class="meta-item" v-if="currentGame.ownedByLab">
            <span class="label">位置</span>
            <span class="value owned">{{ currentGame.location || '实验室' }}</span>
          </div>
        </div>
      </div>

      <!-- 简介 -->
      <div class="detail-section" v-if="currentGame.description">
        <div class="section-title">游戏简介</div>
        <div class="section-content">{{ currentGame.description }}</div>
      </div>

      <!-- 标签 -->
      <div class="detail-section" v-if="currentGame.tags">
        <div class="section-title">标签</div>
        <div class="detail-tags">
          <span v-for="tag in currentGame.tags.split(',')" :key="tag" class="tag">{{ tag.trim() }}</span>
        </div>
      </div>

      <!-- 想玩统计 -->
      <div class="detail-footer">
        <div class="want-info">
          <el-icon><StarFilled /></el-icon>
          <span>{{ currentGame.wantPlayCount }} 人想玩</span>
        </div>
        <el-button
          :type="currentGame.isWantPlay ? 'warning' : 'primary'"
          @click="handleToggleWant(currentGame); detailDialogVisible = false"
        >
          {{ currentGame.isWantPlay ? '取消想玩' : '我也想玩' }}
        </el-button>
      </div>
    </div>
  </el-dialog>
</template>

<style scoped lang="scss">
@import "@/styles/public.scss";

.banner-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);

  .title {
    font-size: 42px;
    color: #fff;
    text-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
    margin-bottom: 15px;
  }

  .subtitle {
    font-size: 16px;
    color: rgba(255, 255, 255, 0.8);
  }
}

.main {
  max-width: $w;
  margin: 0 auto;
  padding: 30px 20px;
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
  margin-bottom: 20px;
  padding: 20px;
  background: #fff;
  border-radius: $round;
  box-shadow: $boxShadow;
}

.type-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;

  .type-tab {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 16px;
    border-radius: 20px;
    cursor: pointer;
    background: #f5f7fa;
    transition: all $move;

    .icon { font-size: 18px; }
    .name { font-size: 14px; color: #666; }

    &:hover {
      background: #e8f4ff;
    }

    &.active {
      background: $color;
      .name { color: #fff; }
    }
  }
}

.filter-right {
  display: flex;
  gap: 12px;
}

.quick-filter {
  margin-bottom: 20px;
}

.game-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
  min-height: 200px;
}

.game-card {
  background: #fff;
  border-radius: $round;
  overflow: hidden;
  box-shadow: $boxShadow;
  transition: all $move;
  cursor: pointer;

  &:hover {
    transform: translateY(-5px);
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.12);
  }

  .card-cover {
    position: relative;
    height: 160px;
    overflow: hidden;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .type-badge {
      position: absolute;
      top: 12px;
      left: 12px;
      width: 36px;
      height: 36px;
      background: rgba(255, 255, 255, 0.9);
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 20px;
    }

    .want-btn {
      position: absolute;
      top: 12px;
      right: 12px;
      width: 36px;
      height: 36px;
      background: rgba(255, 255, 255, 0.9);
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      transition: all $move;

      .el-icon { font-size: 18px; color: #999; }

      &:hover, &.active {
        background: #fef3c7;
        .el-icon { color: #f59e0b; }
      }
    }
  }

  .card-body {
    padding: 16px;

    .game-name {
      font-size: 16px;
      font-weight: 600;
      margin: 0 0 8px;
      color: $textColor;
    }

    .game-desc {
      font-size: 13px;
      color: #999;
      margin: 0 0 12px;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
      line-height: 1.5;
    }

    .game-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      margin-bottom: 12px;

      .tag {
        padding: 2px 8px;
        background: #f0f0f0;
        border-radius: 10px;
        font-size: 12px;
        color: #666;

        &.more {
          background: #e0e0e0;
          color: #999;
        }
      }
    }

    .game-info {
      display: flex;
      gap: 12px;
      margin-bottom: 12px;

      .info-item {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 12px;
        color: #666;

        .el-icon { font-size: 14px; }

        &.difficulty { font-weight: 500; }
      }
    }

    .card-footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding-top: 12px;
      border-top: 1px solid #f0f0f0;

      .want-count {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 13px;
        color: #f59e0b;

        .el-icon { font-size: 14px; }
      }

      .owned-badge {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 12px;
        color: #22c55e;
        padding: 2px 8px;
        background: #f0fdf4;
        border-radius: 10px;

        .el-icon { font-size: 12px; }
      }
    }
  }
}

// 封面上传样式
.cover-upload-wrapper {
  width: 100%;

  .cover-input-row {
    display: flex;
    gap: 10px;

    .el-input {
      flex: 1;
    }

    .cover-upload-btn {
      flex-shrink: 0;
    }
  }

  .cover-preview {
    margin-top: 12px;
    display: inline-block;
    position: relative;

    img {
      max-width: 200px;
      max-height: 120px;
      border-radius: 8px;
      object-fit: cover;
      display: block;
    }

    .preview-tip {
      display: block;
      text-align: center;
      font-size: 12px;
      color: #909399;
      margin-top: 4px;
    }
  }
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}

// 游戏详情样式
.game-detail {
  .detail-header {
    display: flex;
    gap: 20px;
    margin-bottom: 20px;

    .detail-cover {
      width: 180px;
      height: 120px;
      object-fit: cover;
      border-radius: 8px;
      flex-shrink: 0;
    }

    .detail-meta {
      flex: 1;
      display: flex;
      flex-wrap: wrap;
      gap: 12px 20px;
      align-content: flex-start;

      .meta-item {
        display: flex;
        align-items: center;
        gap: 8px;

        .label {
          font-size: 13px;
          color: #999;
        }

        .value {
          font-size: 14px;
          color: $textColor;
          font-weight: 500;

          &.owned {
            color: #22c55e;
          }
        }
      }
    }
  }

  .detail-section {
    margin-bottom: 16px;

    .section-title {
      font-size: 14px;
      font-weight: 600;
      color: $textColor;
      margin-bottom: 8px;
    }

    .section-content {
      font-size: 14px;
      color: #666;
      line-height: 1.6;
    }
  }

  .detail-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;

    .tag {
      padding: 4px 12px;
      background: #f0f0f0;
      border-radius: 15px;
      font-size: 13px;
      color: #666;
    }
  }

  .detail-footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-top: 16px;
    border-top: 1px solid #f0f0f0;
    margin-top: 20px;

    .want-info {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      color: #f59e0b;

      .el-icon {
        font-size: 18px;
      }
    }
  }
}

@media (max-width: 768px) {
  .banner-content {
    .title {
      font-size: 28px;
      margin-bottom: 10px;
    }

    .subtitle {
      font-size: 14px;
    }
  }

  .main {
    padding: 20px 15px;
  }

  .filter-bar {
    flex-direction: column;
    align-items: stretch;
    padding: 15px;
    gap: 15px;
  }

  .type-tabs {
    justify-content: center;
    gap: 6px;

    .type-tab {
      padding: 6px 12px;

      .icon { font-size: 16px; }
      .name { font-size: 12px; }
    }
  }

  .filter-right {
    flex-direction: column;
    gap: 10px;

    .el-input { width: 100% !important; }
    .el-button { width: 100%; }
  }

  .quick-filter {
    text-align: center;
  }

  .game-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .game-card {
    .card-cover {
      height: 140px;
    }

    .card-body {
      padding: 12px;

      .game-name {
        font-size: 15px;
      }

      .game-desc {
        font-size: 12px;
        -webkit-line-clamp: 2;
      }

      .game-tags .tag {
        font-size: 11px;
        padding: 2px 6px;
      }

      .game-info {
        gap: 8px;
        flex-wrap: wrap;

        .info-item {
          font-size: 11px;
        }
      }

      .card-footer {
        padding-top: 10px;

        .want-count {
          font-size: 12px;
        }

        .owned-badge {
          font-size: 11px;
        }
      }
    }
  }

  .pagination {
    margin-top: 20px;

    :deep(.el-pagination) {
      flex-wrap: wrap;
      justify-content: center;
      gap: 8px;

      .el-pagination__sizes, .el-pagination__jump {
        display: none;
      }
    }
  }

  .cover-upload-wrapper {
    .cover-input-row {
      flex-direction: column;
      gap: 8px;

      .el-button {
        width: 100%;
      }
    }

    .cover-preview img {
      max-width: 100%;
    }
  }
}

// 对话框移动端适配
@media (max-width: 768px) {
  :deep(.el-dialog) {
    width: 95% !important;
    margin: 5vh auto !important;
    max-height: 85vh !important;
    display: flex;
    flex-direction: column;

    .el-dialog__header {
      padding: 15px;
      flex-shrink: 0;
    }

    .el-dialog__body {
      padding: 15px;
      max-height: calc(85vh - 120px);
      overflow-y: auto;
      flex: 1;
    }

    .el-dialog__footer {
      padding: 10px 15px 15px;
      flex-shrink: 0;

      .el-button {
        width: 48%;
      }
    }
  }

  :deep(.el-form-item) {
    margin-bottom: 15px;

    .el-form-item__label {
      font-size: 13px;
    }
  }

  :deep(.el-row) {
    .el-col {
      margin-bottom: 0;
    }
  }

  :deep(.el-divider__text) {
    font-size: 12px;
  }

  // 游戏详情移动端
  .game-detail {
    .detail-header {
      flex-direction: column;
      gap: 15px;

      .detail-cover {
        width: 100%;
        height: 160px;
      }

      .detail-meta {
        gap: 10px 15px;

        .meta-item {
          .label { font-size: 12px; }
          .value { font-size: 13px; }
        }
      }
    }

    .detail-section {
      .section-title { font-size: 13px; }
      .section-content { font-size: 13px; }
    }

    .detail-tags .tag {
      font-size: 12px;
      padding: 3px 10px;
    }

    .detail-footer {
      flex-direction: column;
      gap: 12px;

      .el-button {
        width: 100%;
      }
    }
  }
}
</style>

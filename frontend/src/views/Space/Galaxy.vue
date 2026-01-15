<template>
  <div class="galaxy-container">
    <!-- 星空背景 -->
    <div class="starfield"></div>

    <!-- 星球容器 -->
    <div class="planets-container" ref="planetsRef">
      <div
        v-for="group in groups"
        :key="group.id"
        class="planet"
        :class="`planet-${group.id}`"
        :style="{ background: group.color }"
        @click="goToPlanet(group.id)"
      >
        <div class="planet-name">{{ group.name }}</div>
        <div class="planet-size">{{ group.studentCount || 0 }}人</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { gsap } from 'gsap'
import { spaceAPI } from '@/api'

const router = useRouter()
const groups = ref([])
const planetsRef = ref()

onMounted(async () => {
  // 获取团队数据
  const res = await spaceAPI.getGalaxy()
  groups.value = res.data

  // 启动星球动画
  animatePlanets()
})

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

const goToPlanet = (id) => {
  router.push(`/planet/${id}`)
}
</script>

<style scoped lang="scss">
.galaxy-container {
  position: relative;
  width: 100%;
  height: 100vh;
  background: linear-gradient(180deg, #0a0a1a 0%, #1a1a3e 50%, #2a1a4e 100%);
  overflow: hidden;
}

.starfield {
  position: absolute;
  width: 100%;
  height: 100%;
  background-image:
    radial-gradient(2px 2px at 20px 30px, #eee, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 40px 70px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 50px 160px, #ddd, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 90px 40px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 130px 80px, #fff, rgba(0,0,0,0)),
    radial-gradient(2px 2px at 160px 120px, #ddd, rgba(0,0,0,0));
  background-repeat: repeat;
  background-size: 200px 200px;
  animation: twinkle 5s infinite;
}

@keyframes twinkle {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.planets-container {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 80px;
  padding: 40px;
}

.planet {
  position: relative;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow:
    inset -20px -20px 40px rgba(0, 0, 0, 0.3),
    0 0 60px rgba(255, 255, 255, 0.2);
  transition: all 0.3s ease;

  &:hover {
    transform: scale(1.1);
    box-shadow:
      inset -20px -20px 40px rgba(0, 0, 0, 0.3),
      0 0 100px rgba(255, 255, 255, 0.4);
  }

  &::before {
    content: '';
    position: absolute;
    top: 10px;
    left: 20px;
    width: 40px;
    height: 20px;
    background: rgba(255, 255, 255, 0.3);
    border-radius: 50%;
    filter: blur(5px);
  }
}

.planet-name {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
  margin-bottom: 8px;
}

.planet-size {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
}
</style>

<template>
  <div class="home-container">
    <header class="header">
      <div class="header-content">
        <h1>🎭 RoxyCode 角色商城</h1>
        <p class="subtitle">AI 编程搭档的应用商店</p>
        <div class="user-actions">
          <template v-if="userStore.isLoggedIn">
            <span class="welcome-text">欢迎, {{ userStore.displayName || userStore.username }}</span>
            <el-button @click="handleLogout">退出登录</el-button>
          </template>
          <template v-else>
            <el-button type="primary" @click="router.push('/login')">登录/注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main-content">
      <el-card class="welcome-card">
        <template #header>
          <div class="card-header">
            <span>欢迎使用 RoxyCode 角色商城</span>
          </div>
        </template>

        <div class="welcome-content">
          <p class="description">
            RoxyCode 角色商城是"AI 编程搭档"的应用商店——用户下载的不是皮肤，而是一整套会影响 AI 行为的编程人格。
          </p>

          <div class="features">
            <div class="feature-item">
              <el-icon :size="32"><Star /></el-icon>
              <h3>行为画像</h3>
              <p>按解释风格、风险偏好筛选角色</p>
            </div>
            <div class="feature-item">
              <el-icon :size="32"><View /></el-icon>
              <h3>实时预览</h3>
              <p>网页模拟终端，预览配色和交互</p>
            </div>
            <div class="feature-item">
              <el-icon :size="32"><Lock /></el-icon>
              <h3>安全徽章</h3>
              <p>透明化展示角色包风险等级</p>
            </div>
          </div>

          <div class="status-section">
            <el-divider>系统状态</el-divider>
            <div v-if="loading" class="status-loading">
              <el-icon class="is-loading"><Loading /></el-icon>
              <span>检查系统状态...</span>
            </div>
            <div v-else-if="healthStatus" class="status-success">
              <el-icon color="#67c23a"><SuccessFilled /></el-icon>
              <div class="status-info">
                <p><strong>状态:</strong> {{ healthStatus.status }}</p>
                <p><strong>服务:</strong> {{ healthStatus.service }}</p>
                <p><strong>版本:</strong> {{ healthStatus.version }}</p>
              </div>
            </div>
            <div v-else class="status-error">
              <el-icon color="#f56c6c"><CircleCloseFilled /></el-icon>
              <span>无法连接到后端服务</span>
            </div>
          </div>

          <div class="actions">
            <el-button type="primary" size="large" @click="loadPackages">
              浏览角色包
            </el-button>
            <el-button size="large" :disabled="!userStore.isLoggedIn">
              上传角色包
            </el-button>
          </div>

          <!-- 角色包列表 -->
          <div v-if="packages.length > 0" class="packages-section">
            <el-divider>角色包列表</el-divider>
            <el-empty v-if="packages.length === 0" description="暂无角色包" />
            <div v-else class="packages-grid">
              <el-card v-for="pkg in packages" :key="pkg.id" class="package-card">
                <h3>{{ pkg.displayName }}</h3>
                <p class="package-name">{{ pkg.name }}</p>
                <p class="package-desc">{{ pkg.description || '暂无描述' }}</p>
                <div class="package-meta">
                  <span><el-icon><Download /></el-icon> {{ pkg.totalDownloads }}</span>
                  <span><el-icon><Star /></el-icon> {{ pkg.favoriteCount }}</span>
                </div>
              </el-card>
            </div>
          </div>
        </div>
      </el-card>
    </main>

    <footer class="footer">
      <p>RoxyCode 角色商城 v0.1.0 | 阶段 0-2 完成：项目初始化 + 契约数据库 + 认证鉴权</p>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Star,
  View,
  Lock,
  Loading,
  SuccessFilled,
  CircleCloseFilled,
  Download
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { checkHealth } from '@/api/health'
import { useUserStore } from '@/stores/user'
import http from '@/api/http'

interface HealthStatus {
  status: string
  service: string
  version: string
}

interface Package {
  id: number
  name: string
  displayName: string
  description: string
  totalDownloads: number
  favoriteCount: number
}

const router = useRouter()
const userStore = useUserStore()

const loading = ref(true)
const healthStatus = ref<HealthStatus | null>(null)
const packages = ref<Package[]>([])

onMounted(async () => {
  try {
    const response = await checkHealth()
    healthStatus.value = response
  } catch (error) {
    console.error('健康检查失败:', error)
  } finally {
    loading.value = false
  }
})

const loadPackages = async () => {
  try {
    const response = await http.get('/packages?page=0&size=10')
    packages.value = response.content || []
    if (packages.value.length === 0) {
      ElMessage.info('暂无角色包，等待开发者上传')
    }
  } catch (error) {
    console.error('加载角色包失败:', error)
    ElMessage.error('加载角色包失败')
  }
}

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.home-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.header {
  padding: 3rem 2rem;
  text-align: center;
  color: white;
}

.header-content h1 {
  font-size: 3rem;
  margin-bottom: 0.5rem;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.2);
}

.subtitle {
  font-size: 1.25rem;
  opacity: 0.9;
  margin-bottom: 1rem;
}

.user-actions {
  display: flex;
  gap: 1rem;
  justify-content: center;
  align-items: center;
}

.welcome-text {
  font-size: 1rem;
  opacity: 0.95;
}

.main-content {
  flex: 1;
  display: flex;
  justify-content: center;
  padding: 0 2rem 3rem;
}

.welcome-card {
  max-width: 1200px;
  width: 100%;
}

.card-header {
  font-size: 1.25rem;
  font-weight: 600;
}

.welcome-content {
  padding: 1rem 0;
}

.description {
  font-size: 1.1rem;
  line-height: 1.6;
  margin-bottom: 2rem;
  color: #606266;
}

.features {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 2rem;
  margin-bottom: 2rem;
}

.feature-item {
  text-align: center;
  padding: 1.5rem;
  border-radius: 8px;
  background: #f5f7fa;
}

.feature-item .el-icon {
  color: #667eea;
  margin-bottom: 1rem;
}

.feature-item h3 {
  font-size: 1.1rem;
  margin-bottom: 0.5rem;
  color: #303133;
}

.feature-item p {
  font-size: 0.9rem;
  color: #909399;
}

.status-section {
  margin: 2rem 0;
}

.status-loading,
.status-success,
.status-error {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 1rem;
  border-radius: 8px;
  background: #f5f7fa;
}

.status-info {
  flex: 1;
}

.status-info p {
  margin: 0.25rem 0;
  color: #606266;
}

.actions {
  display: flex;
  gap: 1rem;
  justify-content: center;
  margin-top: 2rem;
}

.packages-section {
  margin-top: 2rem;
}

.packages-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 1.5rem;
}

.package-card {
  cursor: pointer;
  transition: transform 0.2s;
}

.package-card:hover {
  transform: translateY(-4px);
}

.package-card h3 {
  margin: 0 0 0.5rem 0;
  color: #303133;
}

.package-name {
  font-size: 0.9rem;
  color: #909399;
  margin: 0.5rem 0;
  font-family: monospace;
}

.package-desc {
  color: #606266;
  margin: 1rem 0;
  min-height: 2.5rem;
}

.package-meta {
  display: flex;
  gap: 1rem;
  color: #909399;
  font-size: 0.9rem;
}

.package-meta span {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.footer {
  padding: 2rem;
  text-align: center;
  color: white;
  opacity: 0.8;
}
</style>

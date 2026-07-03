<template>
  <div class="marketplace-shell">
    <header class="topbar">
      <button class="brand" type="button" @click="router.push('/')">
        <span class="brand-mark">
          <el-icon><Box /></el-icon>
        </span>
        <span>
          <strong>RoxyStore</strong>
          <small>角色商城</small>
        </span>
      </button>

      <el-input
        v-model="query"
        class="search-input"
        clearable
        placeholder="搜索角色、标签、作者"
        @keyup.enter="loadPackages"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <div class="top-actions">
        <template v-if="userStore.isLoggedIn">
          <span class="account-chip">
            <el-icon><User /></el-icon>
            {{ userStore.displayName || userStore.username }}
          </span>
          <el-button :icon="Upload" type="primary" @click="handleUpload">上传</el-button>
          <el-button :icon="SwitchButton" @click="handleLogout">退出</el-button>
        </template>
        <template v-else>
          <el-button :icon="User" type="primary" @click="router.push('/login')">登录</el-button>
        </template>
      </div>
    </header>

    <main class="workspace">
      <aside class="sidebar">
        <section class="panel">
          <div class="panel-heading">
            <span>分类</span>
            <el-button text size="small" @click="resetFilters">重置</el-button>
          </div>
          <div class="category-list">
            <button
              v-for="item in categories"
              :key="item.value"
              class="category-button"
              :class="{ active: category === item.value }"
              type="button"
              @click="category = item.value"
            >
              <span>{{ item.label }}</span>
              <small>{{ item.hint }}</small>
            </button>
          </div>
        </section>

        <section class="panel">
          <div class="panel-heading">
            <span>行为画像</span>
          </div>
          <label class="field-label" for="explanation">解释风格</label>
          <el-select id="explanation" v-model="explanationStyle" placeholder="全部" clearable>
            <el-option label="精简" value="concise" />
            <el-option label="详细" value="detailed" />
            <el-option label="教学" value="teaching" />
          </el-select>

          <label class="field-label" for="risk">风险偏好</label>
          <el-select id="risk" v-model="riskPreference" placeholder="全部" clearable>
            <el-option label="保守" value="conservative" />
            <el-option label="平衡" value="balanced" />
            <el-option label="大胆" value="aggressive" />
          </el-select>
        </section>

        <section class="panel status-panel" :class="{ online: !!healthStatus }">
          <div class="status-dot" />
          <div>
            <strong>{{ healthStatus ? '后端在线' : '后端离线' }}</strong>
            <span>{{ healthStatus?.service || 'roxystore-backend' }}</span>
          </div>
          <el-button :icon="Refresh" text @click="refreshHealth" />
        </section>
      </aside>

      <section class="catalog">
        <div class="catalog-header">
          <div>
            <p class="eyebrow">Marketplace</p>
            <h1>选择适合今天工作的 AI 搭档</h1>
          </div>
          <div class="catalog-metrics">
            <div>
              <strong>{{ packages.length }}</strong>
              <span>角色</span>
            </div>
            <div>
              <strong>{{ totalDownloads }}</strong>
              <span>下载</span>
            </div>
          </div>
        </div>

        <div class="toolbar">
          <el-radio-group v-model="activeView" size="large">
            <el-radio-button label="featured">精选</el-radio-button>
            <el-radio-button label="popular">热门</el-radio-button>
            <el-radio-button label="newest">新品</el-radio-button>
          </el-radio-group>

          <el-button :icon="Refresh" :loading="loadingPackages" @click="loadPackages">刷新</el-button>
        </div>

        <el-alert
          v-if="packageError"
          :closable="false"
          class="catalog-alert"
          type="warning"
          :title="packageError"
        />

        <div v-if="loadingPackages" class="loading-state">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载角色包</span>
        </div>

        <el-empty
          v-else-if="visiblePackages.length === 0"
          class="empty-state"
          description="暂无匹配的角色包"
        />

        <div v-else class="package-grid">
          <article
            v-for="pkg in visiblePackages"
            :key="pkg.id"
            class="package-card"
            :style="{ '--accent': accentFor(pkg.name) }"
          >
            <div class="terminal-preview">
              <div class="window-controls">
                <span />
                <span />
                <span />
              </div>
              <pre>roxy character use {{ pkg.name }}
{{ terminalPrompt(pkg) }}</pre>
            </div>

            <div class="package-body">
              <div class="package-title-row">
                <div class="package-avatar">{{ initialOf(pkg) }}</div>
                <div>
                  <h2>{{ pkg.displayName }}</h2>
                  <p>{{ pkg.name }}</p>
                </div>
                <el-tag v-if="pkg.isOfficial" effect="dark" type="success">官方</el-tag>
              </div>

              <p class="package-description">{{ pkg.description || '暂无描述' }}</p>

              <div class="tag-row">
                <el-tag
                  v-for="tag in compactTags(pkg)"
                  :key="tag"
                  round
                  size="small"
                  effect="plain"
                >
                  {{ tag }}
                </el-tag>
              </div>

              <div class="behavior-card">
                <div>
                  <span>解释</span>
                  <strong>{{ behaviorLabel(pkg, 'explanation') }}</strong>
                </div>
                <div>
                  <span>风险</span>
                  <strong>{{ behaviorLabel(pkg, 'risk') }}</strong>
                </div>
                <div>
                  <span>安全</span>
                  <strong>纯净</strong>
                </div>
              </div>

              <div class="package-footer">
                <span>
                  <el-icon><Download /></el-icon>
                  {{ pkg.totalDownloads || 0 }}
                </span>
                <span>
                  <el-icon><Star /></el-icon>
                  {{ pkg.favoriteCount || 0 }}
                </span>
                <el-button :icon="DocumentCopy" text @click="copyInstallCommand(pkg.name)">
                  安装命令
                </el-button>
              </div>
            </div>
          </article>
        </div>
      </section>
    </main>

    <!-- 上传对话框 -->
    <el-dialog
      v-model="uploadDialogVisible"
      title="上传角色包"
      width="520px"
      :close-on-click-modal="false"
    >
      <div v-if="!uploadResult" class="upload-zone">
        <el-upload
          ref="uploadRef"
          class="upload-dragger"
          drag
          :auto-upload="false"
          :on-change="handleFileChange"
          :show-file-list="false"
          accept=".roxychar"
        >
          <el-icon class="el-icon--upload"><Upload /></el-icon>
          <div class="el-upload__text">
            拖拽 <em>.roxychar</em> 到这里，或 <em>点击选择</em>
          </div>
          <template #tip>
            <div class="upload-tip">仅支持 .roxychar 格式，最大 50MB</div>
          </template>
        </el-upload>

        <div v-if="selectedFile" class="selected-file-info">
          <el-icon><Document /></el-icon>
          <span>{{ selectedFile.name }}</span>
          <span class="file-size">{{ formatFileSize(selectedFile.size) }}</span>
        </div>
      </div>

      <!-- 上传结果 -->
      <div v-else class="upload-result">
        <el-result
          icon="success"
          title="上传成功"
          :sub-title="`${uploadResult.packageName}@${uploadResult.version}`"
        >
          <template #extra>
            <div class="result-badges">
              <el-tag :type="riskTagType(uploadResult.riskLevel)" size="large">
                风险: {{ uploadResult.riskLevel }}
              </el-tag>
              <el-tag v-if="uploadResult.hasHooks" type="danger">包含 hooks</el-tag>
              <el-tag v-if="uploadResult.hasWorkflows" type="warning">包含 workflows</el-tag>
              <el-tag v-if="uploadResult.hasPrompts" type="warning">包含 prompts</el-tag>
              <el-tag v-if="uploadResult.hasTools" type="info">包含 tools</el-tag>
            </div>
          </template>
        </el-result>
      </div>

      <template #footer>
        <el-button @click="closeUploadDialog">{{ uploadResult ? '关闭' : '取消' }}</el-button>
        <el-button
          v-if="!uploadResult"
          type="primary"
          :disabled="!selectedFile"
          :loading="uploading"
          @click="submitUpload"
        >
          {{ uploading ? '上传中...' : '上传' }}
        </el-button>
        <el-button v-if="uploadResult" type="primary" @click="closeUploadDialogAndRefresh">
          刷新列表
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Box,
  Document,
  DocumentCopy,
  Download,
  Loading,
  Refresh,
  Search,
  Star,
  SwitchButton,
  Upload,
  User
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { checkHealth, type HealthResponse } from '@/api/health'
import { uploadPackage, type UploadResponse } from '@/api/packages'
import { useUserStore } from '@/stores/user'
import http from '@/api/http'

interface PackageItem {
  id: number
  name: string
  displayName: string
  description?: string
  authorName?: string
  totalDownloads?: number
  favoriteCount?: number
  ratingAvg?: string
  ratingCount?: number
  isOfficial?: boolean
  keywords?: string[]
  categories?: string[]
  createdAt?: string
}

interface PackagePage {
  content: PackageItem[]
}

const router = useRouter()
const userStore = useUserStore()

const query = ref('')
const category = ref('')
const explanationStyle = ref('')
const riskPreference = ref('')
const activeView = ref('featured')
const healthStatus = ref<HealthResponse | null>(null)
const packages = ref<PackageItem[]>([])
const loadingPackages = ref(false)
const packageError = ref('')

// 上传相关
const uploadDialogVisible = ref(false)
const selectedFile = ref<File | null>(null)
const uploading = ref(false)
const uploadResult = ref<UploadResponse | null>(null)

const categories = [
  { label: '全部', value: '', hint: '所有角色' },
  { label: '专业', value: 'professional', hint: '工作流优先' },
  { label: '教学', value: 'teaching', hint: '解释更耐心' },
  { label: '原创', value: 'original', hint: '社区创作' },
  { label: '游戏', value: 'game', hint: '沉浸体验' },
  { label: '动画', value: 'anime', hint: '角色风格' }
]

const totalDownloads = computed(() =>
  packages.value.reduce((total, item) => total + (item.totalDownloads || 0), 0)
)

const visiblePackages = computed(() => {
  const normalizedQuery = query.value.trim().toLowerCase()
  const filtered = packages.value.filter((pkg) => {
    const tags = [...(pkg.categories || []), ...(pkg.keywords || [])]
    const text = [
      pkg.name,
      pkg.displayName,
      pkg.description,
      pkg.authorName,
      ...tags
    ].join(' ').toLowerCase()

    const matchesQuery = !normalizedQuery || text.includes(normalizedQuery)
    const matchesCategory = !category.value || tags.includes(category.value)
    const matchesExplanation = !explanationStyle.value || behaviorValue(pkg, 'explanation') === explanationStyle.value
    const matchesRisk = !riskPreference.value || behaviorValue(pkg, 'risk') === riskPreference.value

    return matchesQuery && matchesCategory && matchesExplanation && matchesRisk
  })

  return [...filtered].sort((a, b) => {
    if (activeView.value === 'popular') {
      return (b.totalDownloads || 0) - (a.totalDownloads || 0)
    }
    if (activeView.value === 'newest') {
      return new Date(b.createdAt || 0).getTime() - new Date(a.createdAt || 0).getTime()
    }
    return Number(b.isOfficial) - Number(a.isOfficial)
  })
})

onMounted(async () => {
  await Promise.all([refreshHealth(), loadPackages()])
})

const refreshHealth = async () => {
  try {
    healthStatus.value = await checkHealth()
  } catch (error) {
    healthStatus.value = null
  }
}

const loadPackages = async () => {
  loadingPackages.value = true
  packageError.value = ''

  try {
    const response = await http.get<unknown, PackagePage>('/packages?page=0&size=24')
    packages.value = response.content || []
  } catch (error) {
    console.error('加载角色包失败:', error)
    packageError.value = '角色包列表加载失败'
  } finally {
    loadingPackages.value = false
  }
}

const resetFilters = () => {
  query.value = ''
  category.value = ''
  explanationStyle.value = ''
  riskPreference.value = ''
}

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
}

const handleUpload = () => {
  uploadDialogVisible.value = true
  selectedFile.value = null
  uploadResult.value = null
}

const handleFileChange = (uploadFile: any) => {
  selectedFile.value = uploadFile.raw as File
}

const submitUpload = async () => {
  if (!selectedFile.value) return

  uploading.value = true
  try {
    const result = await uploadPackage(selectedFile.value)
    uploadResult.value = result
    ElMessage.success('上传成功！')
  } catch (error: any) {
    ElMessage.error(error?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

const closeUploadDialog = () => {
  uploadDialogVisible.value = false
  selectedFile.value = null
  uploadResult.value = null
}

const closeUploadDialogAndRefresh = async () => {
  closeUploadDialog()
  await loadPackages()
}

const riskTagType = (riskLevel: string): string => {
  const map: Record<string, string> = {
    SAFE: 'success',
    LOW: 'info',
    MEDIUM: 'warning',
    HIGH: 'danger',
    CRITICAL: 'danger'
  }
  return map[riskLevel] || 'info'
}

const formatFileSize = (bytes: number): string => {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

const copyInstallCommand = async (name: string) => {
  const command = `roxycode character install ${name}`
  try {
    await navigator.clipboard.writeText(command)
    ElMessage.success('安装命令已复制')
  } catch (error) {
    ElMessage.info(command)
  }
}

const compactTags = (pkg: PackageItem) => [
  ...(pkg.categories || []),
  ...(pkg.keywords || [])
].slice(0, 4)

const initialOf = (pkg: PackageItem) => (pkg.displayName || pkg.name || 'R').trim().slice(0, 1).toUpperCase()

const accentFor = (name: string) => {
  const colors = ['#0f766e', '#ea580c', '#2563eb', '#9333ea', '#ca8a04', '#16a34a']
  const sum = [...name].reduce((total, char) => total + char.charCodeAt(0), 0)
  return colors[sum % colors.length]
}

const terminalPrompt = (pkg: PackageItem) => {
  const categoryText = (pkg.categories || [])[0] || 'standard'
  return `profile loaded: ${categoryText}`
}

const behaviorValue = (pkg: PackageItem, type: 'explanation' | 'risk') => {
  const tags = [...(pkg.categories || []), ...(pkg.keywords || [])]

  if (type === 'explanation') {
    if (tags.includes('teaching')) return 'teaching'
    if (tags.includes('assistant')) return 'detailed'
    return 'concise'
  }

  if (tags.includes('professional')) return 'conservative'
  if (tags.includes('game')) return 'aggressive'
  return 'balanced'
}

const behaviorLabel = (pkg: PackageItem, type: 'explanation' | 'risk') => {
  const labels: Record<string, string> = {
    concise: '精简',
    detailed: '详细',
    teaching: '教学',
    conservative: '保守',
    balanced: '平衡',
    aggressive: '大胆'
  }
  return labels[behaviorValue(pkg, type)]
}
</script>

<style scoped>
.marketplace-shell {
  min-height: 100vh;
  background: #f6f7f4;
  color: #17201c;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: grid;
  grid-template-columns: minmax(180px, 240px) minmax(260px, 1fr) auto;
  gap: 18px;
  align-items: center;
  padding: 16px 28px;
  border-bottom: 1px solid #dde2dc;
  background: rgba(246, 247, 244, 0.94);
  backdrop-filter: blur(16px);
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  width: fit-content;
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
  text-align: left;
}

.brand-mark {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border-radius: 8px;
  background: #17201c;
  color: #ffffff;
}

.brand strong,
.brand small {
  display: block;
}

.brand strong {
  font-size: 18px;
}

.brand small {
  color: #65716a;
  font-size: 12px;
}

.search-input {
  max-width: 720px;
}

.top-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
}

.account-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 32px;
  padding: 0 12px;
  border: 1px solid #d4dad2;
  border-radius: 999px;
  color: #344139;
  background: #ffffff;
  font-size: 13px;
}

.workspace {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 24px;
  width: min(1440px, calc(100% - 48px));
  margin: 0 auto;
  padding: 24px 0 48px;
}

.sidebar {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel {
  padding: 18px;
  border: 1px solid #dde2dc;
  border-radius: 8px;
  background: #ffffff;
}

.panel-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
  font-weight: 700;
}

.category-list {
  display: grid;
  gap: 8px;
}

.category-button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 12px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: #f5f7f4;
  color: #25302a;
  cursor: pointer;
  text-align: left;
}

.category-button small {
  color: #718078;
  font-size: 12px;
}

.category-button.active {
  border-color: #0f766e;
  background: #e6f3ef;
  color: #0b5f59;
}

.field-label {
  display: block;
  margin: 14px 0 8px;
  color: #65716a;
  font-size: 13px;
  font-weight: 600;
}

.status-panel {
  display: grid;
  grid-template-columns: 10px 1fr auto;
  align-items: center;
  gap: 12px;
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: #c2410c;
}

.status-panel.online .status-dot {
  background: #0f766e;
}

.status-panel strong,
.status-panel span {
  display: block;
}

.status-panel span {
  color: #718078;
  font-size: 12px;
}

.catalog {
  min-width: 0;
}

.catalog-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 20px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.catalog-header h1 {
  max-width: 760px;
  margin: 0;
  font-size: 34px;
  line-height: 1.15;
}

.catalog-metrics {
  display: flex;
  gap: 10px;
}

.catalog-metrics div {
  min-width: 92px;
  padding: 12px 14px;
  border: 1px solid #dde2dc;
  border-radius: 8px;
  background: #ffffff;
}

.catalog-metrics strong,
.catalog-metrics span {
  display: block;
}

.catalog-metrics strong {
  font-size: 22px;
}

.catalog-metrics span {
  color: #718078;
  font-size: 12px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.catalog-alert {
  margin-bottom: 16px;
}

.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 260px;
  color: #65716a;
}

.empty-state {
  min-height: 320px;
  border: 1px dashed #cfd7d0;
  border-radius: 8px;
  background: #ffffff;
}

.package-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 18px;
}

.package-card {
  overflow: hidden;
  border: 1px solid #dde2dc;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 12px 28px rgba(23, 32, 28, 0.06);
}

.terminal-preview {
  min-height: 110px;
  padding: 14px;
  background: #17201c;
  color: #e9f5ef;
}

.window-controls {
  display: flex;
  gap: 6px;
  margin-bottom: 14px;
}

.window-controls span {
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: var(--accent);
}

.terminal-preview pre {
  margin: 0;
  overflow: hidden;
  color: #dfe9e3;
  font-family: "Cascadia Mono", "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.package-body {
  padding: 16px;
}

.package-title-row {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
}

.package-avatar {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  border-radius: 8px;
  background: color-mix(in srgb, var(--accent) 16%, white);
  color: var(--accent);
  font-weight: 800;
}

.package-title-row h2 {
  margin: 0;
  overflow: hidden;
  color: #17201c;
  font-size: 18px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.package-title-row p {
  margin: 4px 0 0;
  overflow: hidden;
  color: #718078;
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.package-description {
  min-height: 44px;
  margin: 14px 0;
  color: #526058;
  font-size: 14px;
  line-height: 1.55;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 24px;
}

.behavior-card {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin: 16px 0;
}

.behavior-card div {
  padding: 10px;
  border: 1px solid #e2e6e0;
  border-radius: 8px;
  background: #f7f8f6;
}

.behavior-card span,
.behavior-card strong {
  display: block;
}

.behavior-card span {
  margin-bottom: 4px;
  color: #718078;
  font-size: 12px;
}

.behavior-card strong {
  color: #17201c;
  font-size: 14px;
}

.package-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-top: 12px;
  border-top: 1px solid #edf0eb;
  color: #65716a;
  font-size: 13px;
}

.package-footer span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.package-footer .el-button {
  margin-left: auto;
}

.package-footer .el-button {
  margin-left: auto;
}

.upload-zone {
  padding: 20px 0;
}

.upload-dragger {
  width: 100%;
}

.upload-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}

.selected-file-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #f5f7fa;
}

.selected-file-info .file-size {
  margin-left: auto;
  color: #909399;
  font-size: 13px;
}

.upload-result {
  padding: 20px 0;
}

.result-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: 16px;
}

@media (max-width: 980px) {
  .topbar {
    grid-template-columns: 1fr;
  }

  .top-actions {
    justify-content: flex-start;
  }

  .workspace {
    grid-template-columns: 1fr;
    width: min(100% - 28px, 760px);
  }

  .catalog-header {
    flex-direction: column;
  }
}

@media (max-width: 640px) {
  .topbar {
    padding: 14px;
  }

  .catalog-header h1 {
    font-size: 26px;
  }

  .toolbar,
  .catalog-metrics {
    align-items: stretch;
    flex-direction: column;
  }

  .package-grid {
    grid-template-columns: 1fr;
  }

  .package-title-row {
    grid-template-columns: 44px minmax(0, 1fr);
  }

  .package-title-row .el-tag {
    grid-column: 1 / -1;
    width: fit-content;
  }
}
</style>

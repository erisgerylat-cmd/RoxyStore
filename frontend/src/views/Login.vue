<template>
  <div class="auth-shell">
    <button class="back-button" type="button" @click="router.push('/')">
      <el-icon><ArrowLeft /></el-icon>
      返回商城
    </button>

    <main class="auth-layout">
      <section class="auth-preview" aria-label="RoxyStore">
        <div class="preview-terminal">
          <div class="window-controls">
            <span />
            <span />
            <span />
          </div>
          <pre>roxy marketplace auth
status: ready
profile: creator workspace</pre>
        </div>
        <div class="preview-stack">
          <div>
            <strong>行为画像</strong>
            <span>解释风格、风险偏好、审查重点</span>
          </div>
          <div>
            <strong>安全徽章</strong>
            <span>hooks、workflow、命令执行透明展示</span>
          </div>
          <div>
            <strong>CLI 安装</strong>
            <span>roxycode character install</span>
          </div>
        </div>
      </section>

      <section class="auth-card">
        <div class="auth-heading">
          <span class="brand-mark">
            <el-icon><Box /></el-icon>
          </span>
          <div>
            <h1>{{ isRegisterMode ? '创建账号' : '登录 RoxyStore' }}</h1>
            <p>{{ isRegisterMode ? '发布和管理你的角色包' : '继续管理收藏、上传和审核流' }}</p>
          </div>
        </div>

        <el-form
          ref="formRef"
          class="auth-form"
          :model="form"
          :rules="rules"
          label-position="top"
          @submit.prevent="handleSubmit"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="username" clearable>
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item v-if="isRegisterMode" label="邮箱" prop="email">
            <el-input v-model="form.email" type="email" placeholder="name@example.com" clearable>
              <template #prefix>
                <el-icon><Message /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item v-if="isRegisterMode" label="显示名称" prop="displayName">
            <el-input v-model="form.displayName" placeholder="可选" clearable>
              <template #prefix>
                <el-icon><EditPen /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="password" show-password clearable>
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button
            class="submit-button"
            type="primary"
            :loading="loading"
            @click="handleSubmit"
          >
            {{ isRegisterMode ? '注册' : '登录' }}
          </el-button>
        </el-form>

        <div class="switch-mode">
          <span>{{ isRegisterMode ? '已有账号' : '没有账号' }}</span>
          <el-button text type="primary" @click="toggleMode">
            {{ isRegisterMode ? '去登录' : '去注册' }}
          </el-button>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  ArrowLeft,
  Box,
  EditPen,
  Lock,
  Message,
  User
} from '@element-plus/icons-vue'
import { login, register } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const isRegisterMode = ref(false)
const loading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  username: '',
  email: '',
  password: '',
  displayName: ''
})

const rules = reactive<FormRules>({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度在 3 到 50 个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 50, message: '密码长度在 6 到 50 个字符', trigger: 'blur' }
  ]
})

const toggleMode = () => {
  isRegisterMode.value = !isRegisterMode.value
  formRef.value?.resetFields()
}

const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    loading.value = true

    try {
      const response = isRegisterMode.value
        ? await register({
          username: form.username,
          email: form.email,
          password: form.password,
          displayName: form.displayName || undefined
        })
        : await login({
          username: form.username,
          password: form.password
        })

      userStore.setUser(response)
      ElMessage.success(isRegisterMode.value ? '注册成功' : '登录成功')
      router.push('/')
    } catch (error: any) {
      ElMessage.error(error.message || (isRegisterMode.value ? '注册失败' : '登录失败'))
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.auth-shell {
  min-height: 100vh;
  padding: 28px;
  background: #f6f7f4;
  color: #17201c;
}

.back-button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: 0;
  background: transparent;
  color: #526058;
  cursor: pointer;
  font-size: 14px;
}

.auth-layout {
  display: grid;
  grid-template-columns: minmax(320px, 520px) minmax(360px, 440px);
  gap: 28px;
  align-items: center;
  justify-content: center;
  min-height: calc(100vh - 88px);
}

.auth-preview,
.auth-card {
  border: 1px solid #dde2dc;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 18px 45px rgba(23, 32, 28, 0.08);
}

.auth-preview {
  overflow: hidden;
}

.preview-terminal {
  padding: 20px;
  background: #17201c;
  color: #e9f5ef;
}

.window-controls {
  display: flex;
  gap: 6px;
  margin-bottom: 22px;
}

.window-controls span {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: #0f766e;
}

.window-controls span:nth-child(2) {
  background: #ea580c;
}

.window-controls span:nth-child(3) {
  background: #2563eb;
}

.preview-terminal pre {
  margin: 0;
  font-family: "Cascadia Mono", "JetBrains Mono", Consolas, monospace;
  font-size: 15px;
  line-height: 1.8;
}

.preview-stack {
  display: grid;
  gap: 1px;
  background: #edf0eb;
}

.preview-stack div {
  padding: 18px 20px;
  background: #ffffff;
}

.preview-stack strong,
.preview-stack span {
  display: block;
}

.preview-stack strong {
  margin-bottom: 6px;
}

.preview-stack span {
  color: #65716a;
  font-size: 14px;
}

.auth-card {
  padding: 28px;
}

.auth-heading {
  display: flex;
  gap: 14px;
  align-items: center;
  margin-bottom: 28px;
}

.brand-mark {
  display: grid;
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  place-items: center;
  border-radius: 8px;
  background: #17201c;
  color: #ffffff;
}

.auth-heading h1 {
  margin: 0;
  font-size: 26px;
  line-height: 1.2;
}

.auth-heading p {
  margin: 6px 0 0;
  color: #65716a;
}

.auth-form {
  display: grid;
  gap: 4px;
}

.submit-button {
  width: 100%;
  min-height: 42px;
  margin-top: 4px;
}

.switch-mode {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 18px;
  color: #65716a;
}

@media (max-width: 900px) {
  .auth-layout {
    grid-template-columns: minmax(0, 440px);
  }

  .auth-preview {
    display: none;
  }
}

@media (max-width: 520px) {
  .auth-shell {
    padding: 18px;
  }

  .auth-card {
    padding: 22px;
  }
}
</style>

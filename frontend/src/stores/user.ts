import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { LoginResponse } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(localStorage.getItem('token'))
  const refreshToken = ref<string | null>(localStorage.getItem('refreshToken'))
  const userId = ref<number | null>(null)
  const username = ref<string | null>(null)
  const displayName = ref<string | null>(null)
  const email = ref<string | null>(null)
  const avatarUrl = ref<string | null>(null)

  const isLoggedIn = ref(false)

  // 初始化用户信息
  const initUser = () => {
    const storedUser = localStorage.getItem('user')
    if (storedUser && token.value) {
      const user = JSON.parse(storedUser)
      userId.value = user.userId
      username.value = user.username
      displayName.value = user.displayName
      email.value = user.email
      avatarUrl.value = user.avatarUrl
      isLoggedIn.value = true
    }
  }

  // 登录成功后设置用户信息
  const setUser = (loginResponse: LoginResponse) => {
    token.value = loginResponse.accessToken
    refreshToken.value = loginResponse.refreshToken
    userId.value = loginResponse.userId
    username.value = loginResponse.username
    displayName.value = loginResponse.displayName
    email.value = loginResponse.email
    avatarUrl.value = loginResponse.avatarUrl
    isLoggedIn.value = true

    // 存储到 localStorage
    localStorage.setItem('token', loginResponse.accessToken)
    localStorage.setItem('refreshToken', loginResponse.refreshToken)
    localStorage.setItem('user', JSON.stringify({
      userId: loginResponse.userId,
      username: loginResponse.username,
      displayName: loginResponse.displayName,
      email: loginResponse.email,
      avatarUrl: loginResponse.avatarUrl
    }))
  }

  // 退出登录
  const logout = () => {
    token.value = null
    refreshToken.value = null
    userId.value = null
    username.value = null
    displayName.value = null
    email.value = null
    avatarUrl.value = null
    isLoggedIn.value = false

    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('user')
  }

  // 初始化
  initUser()

  return {
    token,
    refreshToken,
    userId,
    username,
    displayName,
    email,
    avatarUrl,
    isLoggedIn,
    setUser,
    logout
  }
})

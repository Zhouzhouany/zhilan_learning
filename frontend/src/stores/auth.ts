import { defineStore } from 'pinia'
import { api } from '@/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('zhilan_token') || '',
    user: JSON.parse(localStorage.getItem('zhilan_user') || 'null') as any,
    loading: false
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdmin: (state) => state.user?.role === 'ADMIN',
    displayName: (state) => state.user?.nickname || state.user?.username || '同学'
  },
  actions: {
    setSession(res: any) {
      this.token = res.token || ''
      const user = { ...res }
      delete user.token
      this.user = user
      localStorage.setItem('zhilan_token', this.token)
      localStorage.setItem('zhilan_user', JSON.stringify(user))
    },
    async login(payload: { username: string; password: string }) {
      const res = await api.auth.login(payload)
      this.setSession(res)
      return res
    },
    async register(payload: { username: string; password: string; nickname: string }) {
      const res = await api.auth.register(payload)
      this.setSession(res)
      return res
    },
    async fetchMe() {
      if (!this.token) return null
      const user = await api.auth.me()
      this.user = user
      localStorage.setItem('zhilan_user', JSON.stringify(user))
      return user
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('zhilan_token')
      localStorage.removeItem('zhilan_user')
    }
  }
})
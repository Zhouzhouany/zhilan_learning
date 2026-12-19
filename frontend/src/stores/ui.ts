import { defineStore } from 'pinia'

export interface ToastItem {
  id: number
  type: 'info' | 'success' | 'error'
  message: string
}

let seq = 1

export const useUiStore = defineStore('ui', {
  state: () => ({
    toasts: [] as ToastItem[],
    sidebarOpen: false
  }),
  actions: {
    notify(message: string, type: ToastItem['type'] = 'info') {
      const id = seq++
      this.toasts.push({ id, type, message })
      setTimeout(() => this.removeToast(id), 3600)
    },
    success(message: string) {
      this.notify(message, 'success')
    },
    error(message: string) {
      this.notify(message, 'error')
    },
    removeToast(id: number) {
      this.toasts = this.toasts.filter((t) => t.id !== id)
    },
    toggleSidebar(open?: boolean) {
      this.sidebarOpen = open === undefined ? !this.sidebarOpen : open
    }
  }
})
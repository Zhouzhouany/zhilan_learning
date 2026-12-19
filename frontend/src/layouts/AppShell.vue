<template>
  <div class="app-shell">
    <div class="sidebar-mask" :class="{ show: ui.sidebarOpen }" @click="ui.toggleSidebar(false)" />
    <aside class="sidebar" :class="{ open: ui.sidebarOpen }">
      <router-link to="/workspace" class="sidebar-brand" @click="ui.toggleSidebar(false)">
        <span class="mark"><BrandMark /></span>
        <span>
          <strong>知澜智学</strong>
          <span>计算机课程学习空间</span>
        </span>
      </router-link>

      <div class="nav-group-label">学习</div>
      <nav class="nav-list">
        <router-link v-for="item in mainNav" :key="item.to" :to="item.to" class="nav-item" @click="ui.toggleSidebar(false)">
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="nav-group-label">整理与复盘</div>
      <nav class="nav-list">
        <router-link v-for="item in reviewNav" :key="item.to" :to="item.to" class="nav-item" @click="ui.toggleSidebar(false)">
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <router-link v-if="auth.isAdmin" to="/admin" class="nav-item" style="margin-bottom: 8px" @click="ui.toggleSidebar(false)">
          <ShieldCheck />
          <span>管理后台</span>
        </router-link>
        <div class="user-chip">
          <div class="avatar">{{ initial }}</div>
          <div class="grow">
            <div class="name">{{ auth.displayName }}</div>
            <div class="role">{{ auth.isAdmin ? '管理员' : '学习者' }}</div>
          </div>
          <button class="logout-btn" type="button" title="退出登录" aria-label="退出登录" @click="logout">
            <LogOut :size="16" />
          </button>
        </div>
      </div>
    </aside>

    <div class="app-main">
      <header class="topbar">
        <div class="row">
          <button class="menu-toggle" type="button" aria-label="打开导航" @click="ui.toggleSidebar()">
            <Menu :size="18" />
          </button>
          <span class="topbar-title">{{ route.meta.title || '知澜智学' }}</span>
          <span class="topbar-sub">{{ route.meta.sub || '' }}</span>
        </div>
        <div class="row">
          <router-link to="/assistant" class="btn btn-secondary btn-sm">
            <MessageSquareText :size="14" /> 问助手
          </router-link>
          <router-link to="/profile" class="btn btn-ghost btn-sm">
            <UserRound :size="14" /> {{ auth.displayName }}
          </router-link>
        </div>
      </header>
      <main class="page-content">
        <router-view :key="route.fullPath" />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  LayoutDashboard, CalendarRange, LibraryBig, MessageSquareText, BookOpenText,
  NotebookPen, Network, ChartNoAxesCombined, UserRound, Settings, ShieldCheck,
  LogOut, Menu
} from 'lucide-vue-next'
import BrandMark from '@/components/BrandMark.vue'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const ui = useUiStore()

const mainNav = [
  { to: '/workspace', label: '学习工作台', icon: LayoutDashboard },
  { to: '/plans', label: '学习计划', icon: CalendarRange },
  { to: '/courses', label: '课程方向', icon: LibraryBig },
  { to: '/assistant', label: 'AI 助手', icon: MessageSquareText },
  { to: '/resources', label: '资源库', icon: BookOpenText }
]
const reviewNav = [
  { to: '/practice', label: '练习与错题', icon: NotebookPen },
  { to: '/knowledge', label: '知识图谱', icon: Network },
  { to: '/analytics', label: '学习分析', icon: ChartNoAxesCombined },
  { to: '/profile', label: '学习画像', icon: UserRound },
  { to: '/settings', label: '设置', icon: Settings }
]

const initial = computed(() => (auth.displayName || '同').slice(0, 1))

watch(() => route.fullPath, () => ui.toggleSidebar(false))

function logout() {
  auth.logout()
  ui.success('已退出登录')
  router.push('/login')
}
</script>
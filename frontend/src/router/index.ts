import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppShell from '@/layouts/AppShell.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: AppShell,
    redirect: '/workspace',
    children: [
      { path: 'workspace', name: 'workspace', component: () => import('@/views/WorkspaceView.vue'), meta: { title: '学习工作台', sub: '今天从哪里继续' } },
      { path: 'plans', name: 'plans', component: () => import('@/views/PlansView.vue'), meta: { title: '学习计划', sub: '把目标拆成可完成的步骤' } },
      { path: 'plans/:id', name: 'plan-detail', component: () => import('@/views/PlanDetailView.vue'), meta: { title: '计划详情', sub: '阶段与任务' } },
      { path: 'courses', name: 'courses', component: () => import('@/views/CoursesView.vue'), meta: { title: '课程方向', sub: '计算机课程知识点' } },
      { path: 'assistant', name: 'assistant', component: () => import('@/views/AssistantView.vue'), meta: { title: 'AI 助手', sub: '结合课程资料与学习画像' } },
      { path: 'resources', name: 'resources', component: () => import('@/views/ResourcesView.vue'), meta: { title: '资源库', sub: '讲义、练习、导图、视频与动画' } },
      { path: 'resources/:id', name: 'resource-detail', component: () => import('@/views/ResourceDetailView.vue'), meta: { title: '资源学习', sub: '专注当前材料' } },
      { path: 'practice', name: 'practice', component: () => import('@/views/PracticeView.vue'), meta: { title: '练习与错题', sub: '从错题回到知识点' } },
      { path: 'wrong', redirect: '/practice?tab=wrong' },
      { path: 'knowledge', name: 'knowledge', component: () => import('@/views/KnowledgeView.vue'), meta: { title: '知识管理', sub: '图谱、笔记与闪卡' } },
      { path: 'analytics', name: 'analytics', component: () => import('@/views/AnalyticsView.vue'), meta: { title: '学习分析', sub: '用真实记录看进度' } },
      { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '学习画像', sub: '你的基础、目标与节奏' } },
      { path: 'settings', name: 'settings', component: () => import('@/views/SettingsView.vue'), meta: { title: '设置', sub: '账号与学习偏好' } },
      { path: 'admin', name: 'admin', component: () => import('@/views/AdminView.vue'), meta: { title: '管理后台', sub: '用户、知识库与 AI 用量', admin: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/workspace' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (auth.token && (to.path === '/login' || to.path === '/register')) {
      return auth.isAdmin ? '/admin' : '/workspace'
    }
    return true
  }
  if (!auth.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (!auth.user) {
    try {
      await auth.fetchMe()
    } catch {
      auth.logout()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }
  if (to.meta.admin && !auth.isAdmin) {
    return '/workspace'
  }
  return true
})

export default router
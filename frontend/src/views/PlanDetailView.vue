<template>
  <div>
    <div class="crumbs"><router-link to="/plans">学习计划</router-link><ChevronRight :size="13" /><span>计划详情</span></div>

    <div v-if="loading" class="grid" style="gap: 14px">
      <div class="skeleton" style="height: 140px"></div>
      <div class="skeleton" style="height: 360px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="计划无法打开" :description="error" :icon="CircleAlert">
        <router-link to="/plans" class="btn btn-primary">返回计划列表</router-link>
      </EmptyState>
    </div>
    <template v-else-if="plan">
      <div class="page-head">
        <div>
          <div class="row wrap" style="gap: 8px; margin-bottom: 8px">
            <span class="tag tag-green">{{ plan.subject }}</span>
            <span class="tag" :class="plan.status === 'COMPLETED' ? 'tag-green' : 'tag-amber'">{{ statusLabel(plan.status) }}</span>
          </div>
          <h1>{{ plan.title }}</h1>
          <p>{{ plan.goal || '围绕课程核心知识点逐步推进。' }}</p>
        </div>
        <div class="page-actions">
          <router-link :to="`/assistant?planId=${plan.id}`" class="btn btn-secondary"><MessageSquareText :size="15" /> 让助手调整计划</router-link>
          <button class="btn btn-danger" type="button" @click="removePlan"><Trash2 :size="15" /> 删除</button>
        </div>
      </div>

      <div class="stat-grid">
        <div class="stat-card">
          <div class="label"><ChartNoAxesColumn :size="14" /> 计划进度</div>
          <div class="value">{{ plan.progress }}<small>%</small></div>
          <div class="progress mt-8"><div class="progress-bar" :style="{ width: `${plan.progress}%` }"></div></div>
        </div>
        <div class="stat-card">
          <div class="label"><ListChecks :size="14" /> 任务完成</div>
          <div class="value">{{ doneTasks }}<small>/ {{ tasks.length }} 项</small></div>
          <div class="hint">完成一个任务，计划进度会实时更新</div>
        </div>
        <div class="stat-card">
          <div class="label"><CalendarDays :size="14" /> 截止日期</div>
          <div class="value" style="font-size: 20px; padding-top: 5px">{{ formatDate(plan.deadline) }}</div>
          <div class="hint">每天计划学习 {{ plan.dailyMinutes }} 分钟</div>
        </div>
        <div class="stat-card">
          <div class="label"><Layers3 :size="14" /> 学习模块</div>
          <div class="value">{{ modules.length }}<small>个</small></div>
          <div class="hint">{{ doingModules }} 个模块正在进行</div>
        </div>
      </div>

      <div class="modules col mt-16" style="gap: 14px">
        <section v-for="(m, idx) in modules" :key="m.id" class="panel module-card">
          <div class="module-head">
            <div class="module-index">{{ String(idx + 1).padStart(2, '0') }}</div>
            <div class="grow">
              <div class="row wrap" style="gap: 8px">
                <h2>{{ m.title }}</h2>
                <span class="tag" :class="m.status === 'DONE' ? 'tag-green' : m.status === 'DOING' ? 'tag-amber' : 'tag-gray'">{{ statusLabel(m.status) }}</span>
              </div>
              <p class="small muted" style="margin-top: 4px">{{ m.description || '按任务逐步推进本模块。' }}</p>
              <div class="row wrap module-meta">
                <span><Clock3 :size="13" /> 预计 {{ m.estimatedMinutes }} 分钟</span>
                <span><ListChecks :size="13" /> {{ moduleDone(m) }} / {{ m.tasks.length }} 项完成</span>
                <span><Gauge :size="13" /> 掌握度 {{ m.mastery || 0 }}%</span>
              </div>
            </div>
            <div class="module-mastery">
              <div class="ring" :style="{ '--p': `${m.mastery || 0}%` }"><span>{{ m.mastery || 0 }}%</span></div>
            </div>
          </div>

          <div class="task-list">
            <div v-for="t in m.tasks" :key="t.id" class="task-row" :class="{ done: t.status === 'DONE' }">
              <button class="status-dot" :class="t.status.toLowerCase()" type="button" :title="`点击切换为${statusLabel(nextStatus(t.status))}`" @click="cycleTask(t)">
                <Check v-if="t.status === 'DONE'" :size="12" />
                <span v-else-if="t.status === 'DOING'" class="inner-dot"></span>
              </button>
              <div class="grow">
                <div class="task-title">{{ t.title }}</div>
                <div class="task-meta">
                  <span class="tag" :class="taskTypeClass(t.type)">{{ taskTypeLabel(t.type) }}</span>
                  <span>· {{ statusLabel(t.status) }}</span>
                  <span v-if="t.dueDate">· 截止 {{ formatDate(t.dueDate) }}</span>
                </div>
              </div>
              <div class="task-actions">
                <router-link v-if="t.resourceId" :to="`/resources/${t.resourceId}`" class="btn btn-secondary btn-sm"><BookOpenText :size="14" /> 学习资源</router-link>
                <router-link v-else :to="genLink(m, t)" class="btn btn-ghost btn-sm"><Sparkles :size="14" /> 生成资源</router-link>
              </div>
            </div>
            <div v-if="!m.tasks.length" class="empty" style="padding: 20px">这个模块还没有任务。</div>
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  BookOpenText, CalendarDays, ChartNoAxesColumn, Check, ChevronRight, CircleAlert,
  Clock3, Gauge, Layers3, ListChecks, MessageSquareText, Sparkles, Trash2
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, statusLabel } from '@/api'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const loading = ref(true)
const error = ref('')
const plan = ref<any>(null)
const modules = ref<any[]>([])
const busyTask = ref<number | null>(null)

const tasks = computed(() => modules.value.flatMap((m: any) => m.tasks || []))
const doneTasks = computed(() => tasks.value.filter((t: any) => t.status === 'DONE').length)
const doingModules = computed(() => modules.value.filter((m: any) => m.status === 'DOING').length)

onMounted(load)
watch(() => route.params.id, load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await api.plans.detail(route.params.id as string)
    plan.value = res.plan
    modules.value = res.modules || []
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function moduleDone(m: any) {
  return (m.tasks || []).filter((t: any) => t.status === 'DONE').length
}
function nextStatus(status: string) {
  return status === 'TODO' ? 'DOING' : status === 'DOING' ? 'DONE' : 'TODO'
}
function taskTypeLabel(type: string) {
  return ({ STUDY: '学习', QUIZ: '练习', MINDMAP: '导图', READ: '阅读', PRACTICE: '实战' } as any)[type] || type
}
function taskTypeClass(type: string) {
  return type === 'QUIZ' ? 'tag-amber' : type === 'MINDMAP' ? 'tag-green' : 'tag-gray'
}
function resourceTypeFor(task: any) {
  if (task.type === 'QUIZ' || task.type === 'PRACTICE') return 'QUIZ'
  if (task.type === 'MINDMAP') return 'MINDMAP'
  return 'ARTICLE'
}
function genLink(m: any, t: any) {
  const type = resourceTypeFor(t)
  return `/resources?generate=1&type=${type}&course=${encodeURIComponent(plan.value.subject)}&knowledgePoint=${encodeURIComponent(t.title)}&planId=${plan.value.id}&moduleId=${m.id}&taskId=${t.id}`
}

async function cycleTask(t: any) {
  if (busyTask.value) return
  busyTask.value = t.id
  const next = nextStatus(t.status)
  try {
    const res = await api.plans.updateTask(t.id, { status: next })
    plan.value = res.plan
    modules.value = res.modules || []
    ui.success(next === 'DONE' ? '任务已完成，计划进度已更新' : `任务已标记为${statusLabel(next)}`)
  } catch (e: any) {
    ui.error(e?.message || '更新任务失败')
  } finally {
    busyTask.value = null
  }
}

async function removePlan() {
  if (!window.confirm(`确定删除「${plan.value.title}」吗？`)) return
  try {
    await api.plans.remove(plan.value.id)
    ui.success('计划已删除')
    router.push('/plans')
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}
</script>

<style scoped>
.crumbs { display: flex; align-items: center; gap: 5px; font-size: 12.5px; color: var(--muted); margin-bottom: 14px; }
.crumbs span { color: var(--muted-2); }
.module-card { overflow: hidden; }
.module-head { display: flex; gap: 14px; align-items: flex-start; padding: 18px 20px; border-bottom: 1px solid var(--line); background: #fcfaf5; }
.module-index { width: 38px; height: 38px; flex: 0 0 38px; border-radius: 10px; background: var(--pine-soft); color: var(--pine-dark); display: grid; place-items: center; font-weight: 700; font-size: 13px; }
.module-head h2 { font-size: 17px; font-family: var(--font-serif); }
.module-meta { gap: 14px; margin-top: 9px; font-size: 12px; color: var(--muted); }
.module-meta span { display: inline-flex; align-items: center; gap: 5px; }
.ring { width: 58px; height: 58px; border-radius: 50%; background: conic-gradient(var(--pine) var(--p), #e8e2d6 0); display: grid; place-items: center; position: relative; }
.ring::before { content: ''; position: absolute; inset: 5px; background: #fcfaf5; border-radius: 50%; }
.ring span { position: relative; font-size: 11.5px; font-weight: 700; color: var(--pine-dark); }
.task-list { display: flex; flex-direction: column; }
.task-row { display: flex; align-items: center; gap: 12px; padding: 13px 20px; border-bottom: 1px solid #f0ebe1; }
.task-row:last-child { border-bottom: 0; }
.task-row.done .task-title { color: var(--muted-2); text-decoration: line-through; }
.status-dot { width: 23px; height: 23px; flex: 0 0 23px; border-radius: 50%; border: 1.5px solid #c9c1b1; background: #fff; display: grid; place-items: center; padding: 0; }
.status-dot.doing { border-color: var(--pine); }
.status-dot .inner-dot { width: 9px; height: 9px; border-radius: 50%; background: var(--pine); }
.status-dot.done { background: var(--pine); border-color: var(--pine); color: #fff; }
.task-title { font-size: 13.5px; font-weight: 600; line-height: 1.5; }
.task-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; font-size: 11.5px; color: var(--muted-2); margin-top: 4px; }
.task-actions { display: flex; gap: 4px; flex: 0 0 auto; }
@media (max-width: 640px) {
  .module-head { flex-wrap: wrap; }
  .module-mastery { display: none; }
  .task-row { flex-wrap: wrap; }
  .task-actions { width: 100%; padding-left: 35px; }
}
</style>
<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学习计划</h1>
        <p>把“想学好一门课”拆成今天能完成的具体任务。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" type="button" @click="openCreate"><Plus :size="15" /> 新建计划</button>
      </div>
    </div>

    <div v-if="loading" class="grid grid-3">
      <div v-for="i in 3" :key="i" class="skeleton" style="height: 190px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="计划加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" @click="load"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <div v-else-if="!plans.length" class="panel">
      <EmptyState title="还没有学习计划" description="选择一门计算机课程，输入目标和截止时间，让 AI 先给出一份可以修改的阶段计划。" :icon="CalendarRange">
        <button class="btn btn-primary" @click="openCreate"><Plus :size="15" /> 生成第一份计划</button>
      </EmptyState>
    </div>
    <div v-else class="grid grid-3">
      <article v-for="p in plans" :key="p.id" class="plan-card card">
        <div class="row between">
          <span class="tag tag-green">{{ p.subject }}</span>
          <span class="tag" :class="p.status === 'COMPLETED' ? 'tag-green' : 'tag-amber'">{{ statusLabel(p.status) }}</span>
        </div>
        <h2>{{ p.title }}</h2>
        <p class="small muted clamp-2 plan-goal">{{ p.goal || '围绕课程核心知识点推进学习。' }}</p>
        <div class="plan-meta">
          <span><CalendarDays :size="13" /> 截止 {{ formatDate(p.deadline) }}</span>
          <span><Clock3 :size="13" /> 每天 {{ p.dailyMinutes }} 分钟</span>
        </div>
        <div class="plan-progress">
          <div class="row between small"><span class="muted">计划进度</span><strong>{{ p.progress }}%</strong></div>
          <div class="progress mt-8"><div class="progress-bar" :style="{ width: `${p.progress}%` }"></div></div>
        </div>
        <div class="plan-actions">
          <router-link :to="`/plans/${p.id}`" class="btn btn-primary btn-sm">进入计划 <ArrowRight :size="14" /></router-link>
          <button class="btn btn-danger btn-sm" type="button" @click="removePlan(p)"><Trash2 :size="14" /> 删除</button>
        </div>
      </article>
    </div>

    <Modal v-model="showCreate" title="新建学习计划" :subtitle="step === 1 ? '先告诉知澜你想学什么，AI 会生成可修改的草案。' : '草案可以自由删改，确认后才会保存。'" :width="720">
      <div v-if="step === 1" class="col" style="gap: 14px">
        <div class="form-row">
          <div class="field">
            <label for="plan-subject">课程方向</label>
            <select id="plan-subject" v-model="form.subject" class="select">
              <option v-for="c in courses" :key="c.name" :value="c.name">{{ c.name }}</option>
            </select>
          </div>
          <div class="field">
            <label for="plan-deadline">截止日期</label>
            <input id="plan-deadline" v-model="form.deadline" type="date" class="input" />
          </div>
        </div>
        <div class="field">
          <label for="plan-title">计划名称（可选）</label>
          <input id="plan-title" v-model.trim="form.title" class="input" maxlength="80" placeholder="例如：数据结构期末冲刺" />
        </div>
        <div class="field">
          <label for="plan-goal">学习目标</label>
          <textarea id="plan-goal" v-model.trim="form.goal" class="textarea" placeholder="例如：四周内掌握树、图与查找排序，能独立分析复杂度并完成综合题" maxlength="500"></textarea>
          <span class="hint">目标写得越具体，生成的模块和任务越贴合你的需要。</span>
        </div>
        <div class="field" style="max-width: 200px">
          <label for="plan-minutes">每日学习时长（分钟）</label>
          <input id="plan-minutes" v-model.number="form.dailyMinutes" type="number" min="10" max="600" class="input" />
        </div>
        <div v-if="draftError" class="form-alert"><CircleAlert :size="15" /> {{ draftError }}</div>
      </div>

      <div v-else-if="draft" class="col" style="gap: 14px">
        <div class="field">
          <label>计划名称</label>
          <input v-model.trim="draft.title" class="input" maxlength="80" />
        </div>
        <div class="row small muted"><span class="tag tag-green">{{ draft.subject }}</span><span>每天 {{ draft.dailyMinutes }} 分钟</span><span v-if="draft.deadline">截止 {{ draft.deadline }}</span></div>
        <div v-for="(m, mi) in draft.modules" :key="mi" class="draft-module">
          <div class="row between" style="margin-bottom: 10px">
            <strong class="small">模块 {{ mi + 1 }}</strong>
            <button class="icon-btn" type="button" title="删除模块" @click="draft.modules.splice(mi, 1)"><Trash2 :size="15" /></button>
          </div>
          <div class="form-row">
            <div class="field">
              <label>模块名称</label>
              <input v-model.trim="m.title" class="input" />
            </div>
            <div class="field">
              <label>预计分钟</label>
              <input v-model.number="m.estimatedMinutes" type="number" min="10" class="input" />
            </div>
          </div>
          <div class="field mt-8">
            <label>说明</label>
            <input v-model.trim="m.description" class="input" placeholder="这个模块主要解决什么" />
          </div>
          <div class="mt-12">
            <div class="row between" style="margin-bottom: 6px"><span class="tiny muted">任务</span><button class="link-btn" type="button" @click="addTask(m)">+ 添加任务</button></div>
            <div v-for="(t, ti) in m.tasks" :key="ti" class="draft-task">
              <input v-model.trim="t.title" class="input" placeholder="任务内容" />
              <select v-model="t.type" class="select" style="width: 96px; flex: 0 0 96px">
                <option value="STUDY">学习</option>
                <option value="QUIZ">练习</option>
                <option value="MINDMAP">导图</option>
                <option value="READ">阅读</option>
              </select>
              <button class="icon-btn" type="button" @click="m.tasks.splice(ti, 1)"><X :size="15" /></button>
            </div>
          </div>
        </div>
        <button class="btn btn-secondary btn-sm" type="button" @click="addModule"><Plus :size="14" /> 添加模块</button>
        <div v-if="draftError" class="form-alert"><CircleAlert :size="15" /> {{ draftError }}</div>
      </div>

      <template #footer>
        <template v-if="step === 1">
          <button class="btn btn-secondary" type="button" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="generating" @click="generateDraft">
            <LoaderCircle v-if="generating" class="spin" :size="15" />
            {{ generating ? '正在生成草案' : '生成计划草案' }}
          </button>
        </template>
        <template v-else>
          <button class="btn btn-secondary" type="button" @click="step = 1">返回修改条件</button>
          <button class="btn btn-primary" type="button" :disabled="creating" @click="createPlan">
            <LoaderCircle v-if="creating" class="spin" :size="15" />
            {{ creating ? '正在保存' : '确认创建计划' }}
          </button>
        </template>
      </template>
    </Modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowRight, CalendarDays, CalendarRange, CircleAlert, Clock3, LoaderCircle,
  Plus, RefreshCw, Trash2, X
} from 'lucide-vue-next'
import Modal from '@/components/Modal.vue'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, statusLabel } from '@/api'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const loading = ref(true)
const error = ref('')
const plans = ref<any[]>([])
const courses = ref<any[]>([])

const showCreate = ref(false)
const step = ref(1)
const generating = ref(false)
const creating = ref(false)
const draftError = ref('')
const draft = ref<any>(null)

const form = reactive({
  subject: '数据结构与算法',
  goal: '',
  deadline: '',
  dailyMinutes: 60,
  title: ''
})

onMounted(async () => {
  await Promise.all([load(), loadCourses()])
  if (route.query.new === '1') {
    openCreate()
    const subject = typeof route.query.subject === 'string' ? route.query.subject : ''
    if (subject && courses.value.some((c: any) => c.name === subject)) form.subject = subject
  }
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    plans.value = await api.plans.list()
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

async function loadCourses() {
  try {
    courses.value = await api.courses.list()
  } catch {
    courses.value = [{ name: '数据结构与算法' }, { name: 'Java 程序设计' }, { name: '计算机网络' }]
  }
}

function openCreate() {
  step.value = 1
  draft.value = null
  draftError.value = ''
  form.goal = ''
  form.title = ''
  form.deadline = ''
  form.dailyMinutes = 60
  if (courses.value.length) form.subject = courses.value[0].name
  showCreate.value = true
}

async function generateDraft() {
  draftError.value = ''
  if (!form.subject) return (draftError.value = '请选择课程方向')
  if (!form.goal) return (draftError.value = '请填写学习目标')
  if (form.goal.length < 6) return (draftError.value = '学习目标再具体一点，至少 6 个字')
  if (form.dailyMinutes < 10 || form.dailyMinutes > 600) return (draftError.value = '每日学习时长应在 10–600 分钟之间')
  generating.value = true
  try {
    const res = await api.plans.draft({ ...form })
    res.modules = (res.modules || []).map((m: any) => ({
      title: m.title || '',
      description: m.description || '',
      estimatedMinutes: m.estimatedMinutes || 90,
      tasks: (m.tasks || []).map((t: any) => ({ title: t.title || '', type: (t.type || 'STUDY').toUpperCase() }))
    }))
    draft.value = res
    step.value = 2
  } catch (e: any) {
    draftError.value = e?.message || '生成失败，请重试'
  } finally {
    generating.value = false
  }
}

function addTask(module: any) {
  module.tasks.push({ title: '', type: 'STUDY' })
}
function addModule() {
  draft.value.modules.push({ title: '新模块', description: '', estimatedMinutes: 90, tasks: [{ title: '', type: 'STUDY' }] })
}

async function createPlan() {
  draftError.value = ''
  const d = draft.value
  if (!d.title) return (draftError.value = '请输入计划名称')
  const modules = (d.modules || []).filter((m: any) => m.title && m.title.trim())
  if (!modules.length) return (draftError.value = '至少保留一个模块')
  const payload = {
    title: d.title,
    subject: d.subject,
    goal: d.goal,
    deadline: d.deadline || form.deadline || null,
    dailyMinutes: d.dailyMinutes || form.dailyMinutes,
    modules: modules.map((m: any) => ({
      ...m,
      title: m.title.trim(),
      tasks: (m.tasks || []).filter((t: any) => t.title && t.title.trim()).map((t: any) => ({ title: t.title.trim(), type: t.type || 'STUDY' }))
    }))
  }
  creating.value = true
  try {
    const res = await api.plans.create(payload)
    showCreate.value = false
    ui.success('学习计划已创建')
    router.push(`/plans/${res.plan.id}`)
  } catch (e: any) {
    draftError.value = e?.message || '保存失败'
  } finally {
    creating.value = false
  }
}

async function removePlan(p: any) {
  if (!window.confirm(`确定删除「${p.title}」吗？模块与任务会一并删除。`)) return
  try {
    await api.plans.remove(p.id)
    ui.success('计划已删除')
    await load()
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}
</script>

<style scoped>
.plan-card {
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: border-color .15s, box-shadow .15s;
}
.plan-card:hover { border-color: #c5d5ca; box-shadow: var(--shadow); }
.plan-card h2 { font-family: var(--font-serif); font-size: 20px; line-height: 1.4; }
.plan-goal { min-height: 42px; }
.plan-meta { display: flex; flex-wrap: wrap; gap: 12px; font-size: 12px; color: var(--muted); margin-top: 4px; }
.plan-meta span { display: inline-flex; align-items: center; gap: 5px; }
.plan-progress { margin-top: 4px; }
.plan-actions { display: flex; justify-content: space-between; gap: 8px; margin-top: 8px; padding-top: 12px; border-top: 1px solid #eee9df; }
.form-alert {
  display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px;
  border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0;
  color: #8d3529; font-size: 12.5px;
}
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }
.draft-module { border: 1px solid var(--line); border-radius: 10px; padding: 14px; background: #fcfaf5; }
.draft-task { display: flex; align-items: center; gap: 7px; margin-bottom: 6px; }
.draft-task .input { flex: 1; }
.link-btn { border: 0; background: transparent; color: var(--pine); font-size: 12px; font-weight: 600; padding: 0; }
</style>
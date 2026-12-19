<template>
  <div>
    <div class="page-head">
      <div>
        <h1>资源库</h1>
        <p>围绕当前课程知识点，生成 7 类可以直接学习的个性化材料。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" type="button" @click="openGenerate()"><Sparkles :size="15" /> 生成学习资源</button>
      </div>
    </div>

    <div class="res-toolbar">
      <div class="type-tabs" role="tablist" aria-label="资源类型筛选">
        <button
          v-for="t in typeTabs"
          :key="t.value"
          type="button"
          role="tab"
          class="type-tab"
          :class="{ active: activeType === t.value }"
          :aria-selected="activeType === t.value"
          @click="changeType(t.value)"
        >
          {{ t.label }}
        </button>
      </div>
      <form class="search-box" @submit.prevent="applySearch">
        <Search :size="15" />
        <input v-model.trim="keywordInput" type="search" placeholder="搜索标题、摘要或知识点" aria-label="搜索资源" />
        <button v-if="keywordInput || keyword" type="button" class="clear-btn" aria-label="清空搜索" @click="clearSearch"><X :size="14" /></button>
      </form>
    </div>

    <div v-if="loading" class="res-grid">
      <div v-for="i in 6" :key="i" class="skeleton" style="height: 208px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="资源列表加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" type="button" @click="load"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <div v-else-if="!items.length" class="panel">
      <EmptyState
        :title="keyword || activeType ? '没有匹配的资源' : '资源库还是空的'"
        :description="keyword || activeType ? '换一个关键词或类型试试，也可以直接生成一份新的材料。' : '从一个知识点开始，让 AI 生成讲义、练习、导图或动画。'"
        :icon="BookOpenText"
      >
        <button v-if="keyword || activeType" class="btn btn-secondary" type="button" @click="resetFilters">查看全部资源</button>
        <button class="btn btn-primary" type="button" @click="openGenerate()"><Sparkles :size="15" /> 生成学习资源</button>
      </EmptyState>
    </div>
    <template v-else>
      <div class="res-grid">
        <article v-for="r in items" :key="r.id" class="res-card">
          <div class="res-top">
            <span class="res-type" :class="r.type.toLowerCase()"><component :is="typeIcon(r.type)" :size="13" /> {{ resourceTypeLabels[r.type] || r.type }}</span>
            <span class="tag" :class="r.completed ? 'tag-green' : r.progress > 0 ? 'tag-amber' : 'tag-gray'">{{ r.completed ? '已学完' : r.progress > 0 ? '学习中' : '未开始' }}</span>
          </div>
          <h2><router-link :to="`/resources/${r.id}`">{{ r.title }}</router-link></h2>
          <p class="res-summary clamp-2">{{ r.summary || '围绕该知识点生成的个性化学习材料。' }}</p>
          <div class="res-meta">
            <span><LibraryBig :size="13" /> {{ r.course }}</span>
            <span class="clamp-1"><Target :size="13" /> {{ r.knowledgePoint || '综合知识点' }}</span>
          </div>
          <div class="res-progress">
            <div class="row between tiny muted"><span>学习进度</span><span>{{ r.progress || 0 }}%</span></div>
            <div class="progress mt-8"><div class="progress-bar" :class="{ amber: !r.completed }" :style="{ width: `${r.progress || 0}%` }"></div></div>
          </div>
          <div class="res-foot">
            <router-link :to="`/resources/${r.id}`" class="btn btn-secondary btn-sm">{{ r.progress > 0 && !r.completed ? '继续学习' : r.completed ? '再学一遍' : '开始学习' }} <ArrowRight :size="14" /></router-link>
            <span class="tiny muted res-date"><CalendarDays :size="12" /> {{ formatDate(r.createdAt) }}</span>
            <button class="icon-btn" type="button" title="删除资源" aria-label="删除资源" @click="removeResource(r)"><Trash2 :size="15" /></button>
          </div>
        </article>
      </div>

      <div class="pager">
        <span class="small muted">共 {{ total }} 份资源</span>
        <div class="pager-btns">
          <button class="btn btn-secondary btn-sm" type="button" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
          <span class="small pager-info">{{ page }} / {{ totalPages }}</span>
          <button class="btn btn-secondary btn-sm" type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">下一页</button>
        </div>
      </div>
    </template>

    <Modal v-model="showGenerate" :title="modalTitle" :subtitle="modalSubtitle" :width="640">
      <template v-if="genStep === 'form'">
        <div class="col" style="gap: 14px">
          <div class="field">
            <label>资源类型</label>
            <div class="type-options">
              <button
                v-for="t in typeOptions"
                :key="t.value"
                type="button"
                class="type-option"
                :class="{ active: form.type === t.value }"
                @click="form.type = t.value"
              >
                <component :is="t.icon" :size="16" />
                <span><strong>{{ t.label }}</strong><small>{{ t.hint }}</small></span>
              </button>
            </div>
          </div>
          <div class="form-row">
            <div class="field">
              <label for="gen-course">课程</label>
              <select id="gen-course" v-model="form.course" class="select">
                <option v-for="c in courses" :key="c.name" :value="c.name">{{ c.name }}</option>
              </select>
            </div>
            <div class="field">
              <label for="gen-kp">知识点</label>
              <input id="gen-kp" v-model.trim="form.knowledgePoint" class="input" maxlength="100" placeholder="例如：二叉树遍历" />
            </div>
          </div>
          <div class="field">
            <label for="gen-req">补充要求（可选）</label>
            <textarea id="gen-req" v-model.trim="form.requirement" class="textarea" maxlength="500" placeholder="例如：先讲直觉，再给代码；练习包含一道综合应用题"></textarea>
            <span class="hint">{{ formHint }}</span>
          </div>
          <div v-if="genError" class="form-alert"><CircleAlert :size="15" /> {{ genError }}</div>
        </div>
      </template>

      <template v-else-if="genStep === 'progress'">
        <div class="gen-progress">
          <div class="gen-ring" :class="{ failed: task?.status === 'FAILED' }">
            <LoaderCircle v-if="task?.status !== 'FAILED'" class="spin" :size="26" />
            <CircleAlert v-else :size="26" />
          </div>
          <h3>{{ task?.status === 'FAILED' ? '生成遇到问题' : (task?.stage || '正在生成') }}</h3>
          <p v-if="task?.status === 'FAILED'" class="gen-error-text">{{ task?.errorMessage || '生成失败，请稍后重试' }}</p>
          <p v-else class="small muted">{{ isVideoCourse ? '正在检索并整理 B 站视频课程，请不要关闭页面。' : `AI 正在为你编写 ${resourceTypeLabels[form.type]}，请不要关闭页面。` }}</p>
          <div v-if="task?.status !== 'FAILED'" class="gen-bar">
            <div class="progress"><div class="progress-bar" :style="{ width: `${task?.progress || 0}%` }"></div></div>
            <div class="row between tiny muted" style="margin-top: 6px"><span>{{ task?.stage || '排队中' }}</span><span>{{ task?.progress || 0 }}%</span></div>
          </div>
          <div v-if="task?.status !== 'FAILED'" class="gen-steps">
            <span v-for="(s, i) in genSteps" :key="s" :class="{ done: (task?.progress || 0) >= stepThresholds[i] }">{{ s }}</span>
          </div>
        </div>
      </template>

      <template v-else>
        <div class="gen-done">
          <div class="done-icon"><Check :size="26" /></div>
          <h3>资源已生成并加入资源库</h3>
          <p class="small muted">{{ isVideoCourse ? '已从 B 站检索并整理好视频课程，现在可以直接播放学习。' : '已根据你的画像与课程知识点完成生成和审查，现在可以开始学习。' }}</p>
        </div>
      </template>

      <template #footer>
        <template v-if="genStep === 'form'">
          <button class="btn btn-secondary" type="button" @click="showGenerate = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="submitting" @click="submitGenerate">
            <LoaderCircle v-if="submitting" class="spin" :size="15" />
            {{ submitting ? '正在提交' : '开始生成' }}
          </button>
        </template>
        <template v-else-if="genStep === 'progress'">
          <button v-if="task?.status === 'FAILED'" class="btn btn-secondary" type="button" @click="genStep = 'form'">返回修改</button>
          <button class="btn btn-primary" type="button" :disabled="task?.status !== 'FAILED' && task?.status !== 'DONE'" @click="closeGenerate">
            {{ task?.status === 'FAILED' ? '关闭' : '完成后关闭' }}
          </button>
        </template>
        <template v-else>
          <button class="btn btn-secondary" type="button" @click="closeGenerate">留在资源库</button>
          <button class="btn btn-primary" type="button" @click="goResult">立即学习 <ArrowRight :size="14" /></button>
        </template>
      </template>
    </Modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowRight, BookOpenText, CalendarDays, Check, CircleAlert, Film, FileText,
  Layers, LibraryBig, ListChecks, LoaderCircle, Mic, Network, PlayCircle, Plus,
  RefreshCw, Search, Sparkles, Target, Trash2, X
} from 'lucide-vue-next'
import Modal from '@/components/Modal.vue'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, resourceTypeLabels } from '@/api'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const typeTabs = [
  { value: '', label: '全部' },
  { value: 'ARTICLE', label: '图文讲义' },
  { value: 'QUIZ', label: '分层练习' },
  { value: 'MINDMAP', label: '思维导图' },
  { value: 'ANIMATION', label: '教学动画' },
  { value: 'PODCAST', label: '播客稿' },
  { value: 'VIDEO_COURSE', label: '视频课程' },
  { value: 'FLASHCARD', label: '记忆闪卡' }
]
const typeOptions = [
  { value: 'ARTICLE', label: '图文讲义', hint: '概念、例子、代码与易错点', icon: FileText },
  { value: 'QUIZ', label: '分层练习', hint: '单选、判断与简答，自动收错题', icon: ListChecks },
  { value: 'MINDMAP', label: '思维导图', hint: '梳理知识结构与关系', icon: Network },
  { value: 'ANIMATION', label: '教学动画', hint: '单文件 HTML 过程演示', icon: PlayCircle },
  { value: 'PODCAST', label: '播客稿', hint: '分段讲稿，可在浏览器朗读', icon: Mic },
  { value: 'VIDEO_COURSE', label: '视频课程', hint: '从 B 站检索并嵌入播放', icon: Film },
  { value: 'FLASHCARD', label: '记忆闪卡', hint: '自动进入闪卡复习队列', icon: Layers }
]
const stepThresholds = [1, 20, 65, 82, 92]

const loading = ref(true)
const error = ref('')
const items = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = 9
const activeType = ref('')
const keywordInput = ref('')
const keyword = ref('')
const courses = ref<any[]>([])

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))

const showGenerate = ref(false)
const genStep = ref<'form' | 'progress' | 'done'>('form')
const genError = ref('')
const submitting = ref(false)
const task = ref<any>(null)
const resultResourceId = ref<number | null>(null)
const pollErrors = ref(0)
let pollTimer: number | undefined
let currentTaskId: number | null = null

const form = reactive({
  type: 'ARTICLE',
  course: '数据结构与算法',
  knowledgePoint: '',
  requirement: '',
  planId: null as number | null,
  moduleId: null as number | null,
  taskId: null as number | null
})

const isVideoCourse = computed(() => form.type === 'VIDEO_COURSE')
const genSteps = computed(() => isVideoCourse.value
  ? ['排队', '检索 B 站视频', '筛选视频课程', '保存资源', '更新图谱']
  : ['排队', '生成内容', '质量审查', '保存资源', '更新图谱'])
const modalTitle = computed(() => genStep.value === 'form' ? '生成学习资源' : genStep.value === 'progress' ? (isVideoCourse.value ? '正在检索视频课程' : '正在生成资源') : '生成完成')
const modalSubtitle = computed(() => genStep.value === 'form'
  ? (isVideoCourse.value
    ? '输入课程与知识点，知澜会从 B 站检索相关公开课程视频并整理成可播放的课程清单。'
    : '选择材料类型并指定知识点，知澜会生成内容并做一次质量审查。')
  : genStep.value === 'progress' ? (isVideoCourse.value ? '正在连接 B 站检索并筛选视频，通常几秒即可完成。' : '生成过程在后台进行，通常需要 15–60 秒。') : '已保存到你的个人资源库。')
const formHint = computed(() => isVideoCourse.value
  ? '视频课程会实时检索 B 站公开视频，补充要求暂不参与检索条件。'
  : '生成通常需要 15–60 秒，期间会经过内容生成与质量审查。')

onMounted(async () => {
  await Promise.all([loadCourses(), load()])
  if (route.query.generate === '1') {
    openGenerate({
      type: String(route.query.type || 'ARTICLE'),
      course: String(route.query.course || ''),
      knowledgePoint: String(route.query.knowledgePoint || ''),
      planId: Number(route.query.planId) || null,
      moduleId: Number(route.query.moduleId) || null,
      taskId: Number(route.query.taskId) || null
    })
  }
})

watch(showGenerate, (open) => {
  if (!open) stopPolling()
})

onBeforeUnmount(stopPolling)

async function loadCourses() {
  try {
    courses.value = await api.courses.list()
  } catch {
    courses.value = [{ name: '数据结构与算法' }, { name: 'Java 程序设计' }, { name: '计算机网络' }]
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await api.resources.list({
      page: page.value,
      size,
      type: activeType.value || undefined,
      keyword: keyword.value || undefined
    })
    items.value = res.list || []
    total.value = res.total || 0
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function typeIcon(type: string) {
  return typeOptions.find((t) => t.value === type)?.icon || FileText
}

function changeType(type: string) {
  if (activeType.value === type) return
  activeType.value = type
  page.value = 1
  load()
}

function applySearch() {
  keyword.value = keywordInput.value
  page.value = 1
  load()
}

function clearSearch() {
  keywordInput.value = ''
  if (keyword.value) {
    keyword.value = ''
    page.value = 1
    load()
  }
}

function resetFilters() {
  keywordInput.value = ''
  keyword.value = ''
  activeType.value = ''
  page.value = 1
  load()
}

function goPage(p: number) {
  const next = Math.min(totalPages.value, Math.max(1, p))
  if (next === page.value) return
  page.value = next
  load()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function removeResource(r: any) {
  if (!window.confirm(`确定删除资源「${r.title}」吗？相关错题与学习记录会保留。`)) return
  try {
    await api.resources.remove(r.id)
    ui.success('资源已删除')
    if (items.value.length === 1 && page.value > 1) page.value--
    await load()
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}

function openGenerate(prefill?: any) {
  stopPolling()
  genStep.value = 'form'
  genError.value = ''
  task.value = null
  resultResourceId.value = null
  form.type = prefill?.type && typeOptions.some((t) => t.value === prefill.type) ? prefill.type : 'ARTICLE'
  const courseNames = courses.value.map((c: any) => c.name)
  form.course = prefill?.course && courseNames.includes(prefill.course) ? prefill.course : (courseNames[0] || '数据结构与算法')
  form.knowledgePoint = prefill?.knowledgePoint || ''
  form.requirement = ''
  form.planId = prefill?.planId || null
  form.moduleId = prefill?.moduleId || null
  form.taskId = prefill?.taskId || null
  showGenerate.value = true
}

function stopPolling() {
  if (pollTimer) {
    window.clearTimeout(pollTimer)
    pollTimer = undefined
  }
}

async function submitGenerate() {
  genError.value = ''
  if (!form.type) return (genError.value = '请选择资源类型')
  if (!form.knowledgePoint) return (genError.value = '请输入要学习的知识点')
  if (form.knowledgePoint.length > 100) return (genError.value = '知识点最多 100 个字')
  submitting.value = true
  try {
    const res = await api.resources.generate({
      type: form.type,
      course: form.course,
      knowledgePoint: form.knowledgePoint,
      requirement: form.requirement || undefined,
      planId: form.planId,
      moduleId: form.moduleId,
      taskId: form.taskId
    })
    currentTaskId = res.taskId
    task.value = { status: 'PENDING', progress: 0, stage: '排队中', resourceType: form.type }
    genStep.value = 'progress'
    pollErrors.value = 0
    pollTask(res.taskId)
  } catch (e: any) {
    genError.value = e?.message || '提交生成任务失败'
  } finally {
    submitting.value = false
  }
}

async function pollTask(taskId: number) {
  try {
    const t = await api.resources.task(taskId)
    task.value = t
    pollErrors.value = 0
    if (t.status === 'DONE') {
      stopPolling()
      resultResourceId.value = t.resultResourceId
      genStep.value = 'done'
      ui.success('学习资源已生成')
      page.value = 1
      keyword.value = ''
      keywordInput.value = ''
      activeType.value = ''
      await load()
      return
    }
    if (t.status === 'FAILED') {
      stopPolling()
      return
    }
    pollTimer = window.setTimeout(() => pollTask(taskId), 1200)
  } catch (e: any) {
    pollErrors.value++
    if (pollErrors.value >= 3) {
      task.value = { ...(task.value || {}), status: 'FAILED', errorMessage: e?.message || '查询生成进度失败，请稍后刷新资源库查看' }
      stopPolling()
    } else {
      pollTimer = window.setTimeout(() => pollTask(taskId), 1600)
    }
  }
}

function closeGenerate() {
  stopPolling()
  showGenerate.value = false
}

function goResult() {
  const id = resultResourceId.value
  closeGenerate()
  if (id) router.push(`/resources/${id}`)
}
</script>

<style scoped>
.res-toolbar {
  display: flex; align-items: center; justify-content: space-between; gap: 14px;
  margin-bottom: 16px; flex-wrap: wrap;
}
.type-tabs {
  display: flex; gap: 2px; border-bottom: 1px solid var(--line); flex: 1 1 auto;
  overflow-x: auto; min-width: 0;
}
.type-tab {
  border: 0; background: transparent; padding: 8px 11px 9px; font-size: 13px; color: var(--muted);
  border-bottom: 2px solid transparent; margin-bottom: -1px; white-space: nowrap;
  transition: color .15s, border-color .15s;
}
.type-tab:hover { color: var(--ink); }
.type-tab.active { color: var(--pine-dark); font-weight: 600; border-bottom-color: var(--pine); }
.search-box {
  display: flex; align-items: center; gap: 7px; height: 36px; width: 260px; max-width: 100%;
  padding: 0 10px; border: 1px solid var(--line-strong); border-radius: 8px; background: #fffefb;
}
.search-box:focus-within { border-color: var(--pine); box-shadow: 0 0 0 3px rgba(36, 91, 73, .1); }
.search-box svg { color: #8b978f; flex: 0 0 15px; }
.search-box input { flex: 1; min-width: 0; border: 0; outline: none; background: transparent; font-size: 13px; color: var(--ink); }
.search-box input::-webkit-search-cancel-button { display: none; }
.clear-btn { border: 0; background: transparent; color: #909c94; padding: 3px; display: grid; place-items: center; border-radius: 4px; }
.clear-btn:hover { color: var(--ink); }

.res-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.res-card {
  background: var(--card); border: 1px solid var(--line); border-radius: var(--radius-lg);
  padding: 16px 16px 12px; display: flex; flex-direction: column; box-shadow: var(--shadow-sm);
  transition: border-color .15s, box-shadow .15s;
}
.res-card:hover { border-color: #c2d4c8; box-shadow: var(--shadow); }
.res-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 11px; }
.res-type {
  display: inline-flex; align-items: center; gap: 5px;
  font-size: 11.5px; font-weight: 600; color: var(--pine-dark); background: var(--pine-soft);
  border-radius: 5px; padding: 3px 7px;
}
.res-type.quiz { color: #85541b; background: var(--amber-soft); }
.res-type.mindmap { color: #385a6e; background: #e8eff3; }
.res-type.animation { color: #6f516b; background: #f1e9ef; }
.res-type.podcast, .res-type.video_course { color: #6a5330; background: #f4ecdc; }
.res-type.flashcard { color: #45566b; background: #e9eef5; }
.res-card h2 { font-family: var(--font-serif); font-size: 17.5px; line-height: 1.45; letter-spacing: 0.2px; }
.res-card h2 a { color: #1c2922; }
.res-card h2 a:hover { color: var(--pine); text-decoration: none; }
.res-summary { font-size: 12.5px; color: var(--muted); line-height: 1.7; margin-top: 7px; min-height: 42px; }
.res-meta { display: flex; flex-direction: column; gap: 4px; font-size: 11.5px; color: var(--muted-2); margin-top: 10px; }
.res-meta span { display: flex; align-items: center; gap: 5px; min-width: 0; }
.res-progress { margin-top: 12px; }
.res-foot { display: flex; align-items: center; gap: 6px; margin-top: 12px; padding-top: 10px; border-top: 1px solid #f0ebe1; }
.res-date { display: inline-flex; align-items: center; gap: 4px; margin-left: auto; white-space: nowrap; }

.pager { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 18px; }
.pager-btns { display: flex; align-items: center; gap: 9px; }
.pager-info { min-width: 56px; text-align: center; color: var(--muted); }

.form-alert {
  display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px;
  border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0;
  color: #8d3529; font-size: 12.5px;
}
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }
.type-options { display: grid; grid-template-columns: 1fr 1fr; gap: 7px; }
.type-option {
  display: flex; align-items: center; gap: 9px; text-align: left;
  border: 1px solid var(--line); border-radius: 9px; padding: 9px 10px; background: #fbf9f3; color: var(--ink);
  transition: border-color .15s, background .15s;
}
.type-option svg { color: #7c8d83; flex: 0 0 16px; }
.type-option strong { display: block; font-size: 12.5px; line-height: 1.4; }
.type-option small { display: block; font-size: 11px; color: var(--muted-2); line-height: 1.4; }
.type-option:hover { border-color: #b7cdbf; }
.type-option.active { border-color: var(--pine); background: var(--pine-soft); }
.type-option.active svg, .type-option.active strong { color: var(--pine-dark); }
.gen-progress { text-align: center; padding: 16px 6px 8px; }
.gen-ring { width: 58px; height: 58px; border-radius: 50%; background: var(--pine-soft); color: var(--pine); margin: 0 auto 12px; display: grid; place-items: center; }
.gen-ring.failed { background: var(--red-soft); color: var(--red); }
.gen-progress h3, .gen-done h3 { font-family: var(--font-serif); font-size: 19px; }
.gen-progress p { margin-top: 6px; }
.gen-error-text { font-size: 13px; color: #8d3529; line-height: 1.7; max-width: 440px; margin-left: auto; margin-right: auto; }
.gen-bar { margin-top: 18px; text-align: left; }
.gen-steps { display: flex; justify-content: space-between; gap: 4px; margin-top: 14px; font-size: 11px; color: var(--muted-2); }
.gen-steps span { flex: 1; padding-top: 7px; border-top: 2px solid #e9e3d7; }
.gen-steps span.done { color: var(--pine-dark); border-top-color: var(--pine); }
.gen-done { text-align: center; padding: 18px 6px 8px; }
.done-icon { width: 58px; height: 58px; border-radius: 50%; background: var(--pine-soft); color: var(--pine); margin: 0 auto 12px; display: grid; place-items: center; }
.gen-done p { margin-top: 7px; }

@media (max-width: 1080px) {
  .res-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 720px) {
  .res-toolbar { flex-direction: column; align-items: stretch; }
  .search-box { width: 100%; }
  .type-options { grid-template-columns: 1fr; }
}
@media (max-width: 600px) {
  .res-grid { grid-template-columns: 1fr; }
  .gen-steps { flex-wrap: wrap; }
  .gen-steps span { flex: 1 0 28%; }
}
</style>
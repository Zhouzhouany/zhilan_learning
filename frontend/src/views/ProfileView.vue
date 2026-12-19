<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学习画像</h1>
        <p>告诉知澜你的课程方向、基础与节奏。画像会用于制定计划、生成资源和 AI 问答。</p>
      </div>
      <div class="page-actions">
        <button v-if="!interviewOpen" class="btn btn-primary" type="button" @click="startInterview">
          <MessageSquareText :size="15" /> 对话式完善画像
        </button>
      </div>
    </div>

    <div v-if="loading" class="profile-grid">
      <div class="skeleton" style="height: 540px"></div>
      <div class="skeleton" style="height: 320px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="学习画像加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" type="button" @click="load"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <div v-else-if="profile" class="profile-grid">
      <!-- 左：当前画像摘要 + 直接编辑 -->
      <div class="col" style="gap: 14px">
        <section class="profile-hero panel">
          <div class="profile-hero-top">
            <div class="avatar-lg">{{ auth.displayName.slice(0, 1) }}</div>
            <div class="grow">
              <div class="row wrap" style="gap: 7px">
                <h2>{{ auth.displayName }} 的学习画像</h2>
                <span class="tag tag-green">版本 v{{ profile.version || 1 }}</span>
              </div>
              <p class="small muted" style="margin-top: 4px">{{ profile.major || '未填写专业' }} · 当前聚焦 {{ profile.courseFocus || '计算机课程' }} · 每天 {{ profile.dailyMinutes || 60 }} 分钟</p>
            </div>
          </div>
          <div class="hero-summary">
            <div class="summary-block">
              <span class="summary-label">学习目标</span>
              <p>{{ profile.goal || '还没有填写目标，可以直接在下方编辑，或通过对话式访谈让 AI 帮你整理。' }}</p>
            </div>
            <div class="summary-block">
              <span class="summary-label">学习偏好</span>
              <p>{{ profile.learningStyle || '未填写' }}</p>
            </div>
            <div class="summary-block">
              <span class="summary-label">当前基础</span>
              <p>{{ profile.foundation || '未填写' }}</p>
            </div>
            <div class="hero-tags">
              <div>
                <span class="summary-label">需要重点补强</span>
                <div class="row wrap" style="gap: 6px; margin-top: 6px">
                  <span v-for="w in profile.weakPoints" :key="w" class="tag tag-amber">{{ w }}</span>
                  <span v-if="!profile.weakPoints?.length" class="tiny muted">暂无，保存或访谈后生成</span>
                </div>
              </div>
              <div>
                <span class="summary-label">已有优势</span>
                <div class="row wrap" style="gap: 6px; margin-top: 6px">
                  <span v-for="s in profile.strengths" :key="s" class="tag tag-green">{{ s }}</span>
                  <span v-if="!profile.strengths?.length" class="tiny muted">暂无，保存或访谈后生成</span>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div><h2>直接编辑画像</h2><p>修改会立即用于后续的学习计划与资源生成</p></div>
          </div>
          <div class="panel-body">
            <form class="col" style="gap: 14px" novalidate @submit.prevent="saveProfile">
              <div class="form-row">
                <div class="field">
                  <label for="pf-course">当前聚焦课程</label>
                  <select id="pf-course" v-model="form.courseFocus" class="select">
                    <option v-for="c in courseOptions" :key="c" :value="c">{{ c }}</option>
                  </select>
                </div>
                <div class="field">
                  <label for="pf-major">专业</label>
                  <input id="pf-major" v-model.trim="form.major" class="input" maxlength="60" placeholder="例如：计算机科学与技术" />
                </div>
              </div>
              <div class="field">
                <label for="pf-goal">学习目标</label>
                <textarea id="pf-goal" v-model.trim="form.goal" class="textarea" rows="3" maxlength="500" placeholder="例如：四周内掌握树、图与查找排序，能独立完成综合题"></textarea>
              </div>
              <div class="form-row">
                <div class="field">
                  <label for="pf-foundation">当前基础</label>
                  <textarea id="pf-foundation" v-model.trim="form.foundation" class="textarea" rows="3" maxlength="500" placeholder="哪些能独立完成，哪些还比较模糊"></textarea>
                </div>
                <div class="field">
                  <label for="pf-style">学习偏好</label>
                  <textarea id="pf-style" v-model.trim="form.learningStyle" class="textarea" rows="3" maxlength="300" placeholder="例如：图示加代码对照，先理解过程再刷题"></textarea>
                </div>
              </div>

              <div class="field">
                <label>需要重点补强的知识点</label>
                <div class="tag-editor">
                  <span v-for="(w, i) in form.weakPoints" :key="w + i" class="tag tag-amber editable-tag">{{ w }}<button type="button" aria-label="移除" @click="form.weakPoints.splice(i, 1)"><X :size="11" /></button></span>
                  <input v-model.trim="weakInput" type="text" maxlength="30" placeholder="输入后按回车添加，例如：递归与复杂度" @keydown.enter.prevent="addTag('weak')" />
                  <button v-if="weakInput" type="button" class="tag-add" @click="addTag('weak')">添加</button>
                </div>
              </div>
              <div class="field">
                <label>已有优势</label>
                <div class="tag-editor">
                  <span v-for="(s, i) in form.strengths" :key="s + i" class="tag tag-green editable-tag">{{ s }}<button type="button" aria-label="移除" @click="form.strengths.splice(i, 1)"><X :size="11" /></button></span>
                  <input v-model.trim="strengthInput" type="text" maxlength="30" placeholder="输入后按回车添加，例如：Java 基础语法" @keydown.enter.prevent="addTag('strength')" />
                  <button v-if="strengthInput" type="button" class="tag-add" @click="addTag('strength')">添加</button>
                </div>
              </div>

              <div class="field" style="max-width: 340px">
                <label for="pf-minutes">每日可学习时长（分钟）</label>
                <div class="row" style="gap: 8px">
                  <input id="pf-minutes" v-model.number="form.dailyMinutes" type="number" min="10" max="600" class="input" style="width: 110px" />
                  <div class="row wrap" style="gap: 5px">
                    <button v-for="m in [30, 45, 60, 90]" :key="m" type="button" class="preset-btn" :class="{ active: form.dailyMinutes === m }" @click="form.dailyMinutes = m">{{ m }}</button>
                  </div>
                </div>
              </div>

              <div v-if="saveError" class="form-alert"><CircleAlert :size="15" /> {{ saveError }}</div>
              <div class="row between" style="gap: 10px; flex-wrap: wrap; padding-top: 4px">
                <span class="tiny muted">保存后画像版本号会 +1，下一次生成会读取最新画像。</span>
                <button class="btn btn-primary" type="submit" :disabled="saving">
                  <LoaderCircle v-if="saving" class="spin" :size="15" />
                  {{ saving ? '正在保存' : '保存画像' }}
                </button>
              </div>
            </form>
          </div>
        </section>
      </div>

      <!-- 右：对话式画像访谈 -->
      <div class="col" style="gap: 14px">
        <section class="panel interview-panel" :class="{ active: interviewOpen }">
          <div class="panel-head">
            <div>
              <h2>对话式画像</h2>
              <p>回答 5 个问题，AI 会从中提取目标、薄弱点与学习节奏</p>
            </div>
            <span v-if="interviewOpen && currentQ" class="tag tag-amber">第 {{ step + 1 }} / {{ interviewQuestions.length }} 题</span>
          </div>

          <div v-if="!interviewOpen" class="panel-body">
            <div class="interview-intro">
              <div class="interview-illus">
                <div class="illus-line w80"></div>
                <div class="illus-bubble user">我准备先攻克树和图，每天能学一小时。</div>
                <div class="illus-bubble ai">画像已更新：聚焦数据结构与算法，薄弱点为递归、图算法。</div>
              </div>
              <ul class="interview-points">
                <li v-for="q in interviewQuestions" :key="q.key"><span>{{ q.question }}</span></li>
              </ul>
              <button class="btn btn-primary" type="button" style="width: 100%" @click="startInterview">
                <MessageSquareText :size="15" /> 开始画像访谈
              </button>
              <p class="tiny muted" style="margin-top: 9px; line-height: 1.7">也可以直接在左侧表单填写。访谈内容只用于本次画像分析。</p>
            </div>
          </div>

          <div v-else-if="analyzing" class="panel-body">
            <div class="analyzing-box">
              <LoaderCircle class="spin" :size="26" />
              <h3>正在整理你的学习画像</h3>
              <p class="small muted">AI 正在读取你的回答，并提取课程方向、基础、目标、薄弱点与每日节奏…</p>
            </div>
          </div>

          <div v-else-if="currentQ" class="panel-body">
            <div class="interview-steps">
              <span v-for="(q, i) in interviewQuestions" :key="q.key" :class="{ done: i < step, current: i === step }"></span>
            </div>
            <div class="question-block">
              <span class="q-label">问题 {{ step + 1 }}</span>
              <h3>{{ currentQ.question }}</h3>
              <textarea
                v-model.trim="interviewAnswers[currentQ.key]"
                class="textarea"
                rows="6"
                maxlength="1200"
                :placeholder="currentQ.placeholder"
                @keydown.ctrl.enter.prevent="nextStep"
              ></textarea>
              <div class="row between" style="margin-top: 6px">
                <span class="tiny muted">Ctrl + Enter 下一步</span>
                <span class="tiny muted">{{ (interviewAnswers[currentQ.key] || '').length }} / 1200</span>
              </div>
            </div>
            <div v-if="interviewError" class="form-alert" style="margin-top: 11px"><CircleAlert :size="15" /> {{ interviewError }}</div>
            <div class="interview-actions">
              <button v-if="step > 0" class="btn btn-secondary" type="button" @click="prevStep">上一题</button>
              <button v-else class="btn btn-ghost" type="button" @click="cancelInterview">暂时收起</button>
              <button class="btn btn-primary" type="button" @click="nextStep">
                {{ step === interviewQuestions.length - 1 ? '生成学习画像' : '下一题' }} <ArrowRight v-if="step < interviewQuestions.length - 1" :size="14" />
              </button>
            </div>
          </div>
        </section>

        <section class="panel tip-panel">
          <div class="panel-body">
            <div class="row" style="gap: 8px; margin-bottom: 6px"><Lightbulb :size="15" /><strong class="small">怎样写更有帮助</strong></div>
            <ul class="tip-list">
              <li>尽量说出具体的课程与章节，而不只是“想学好编程”。</li>
              <li>基础部分可以写“能独立完成什么 + 哪些还不确定”。</li>
              <li>学习偏好会影响资源形态，例如讲义、导图、动画或练习。</li>
              <li>访谈结束后仍可在左侧表单继续微调任何字段。</li>
            </ul>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowRight, CircleAlert, Lightbulb, LoaderCircle, MessageSquareText,
  RefreshCw, X
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const ui = useUiStore()

const defaultCourses = ['数据结构与算法', 'Java 程序设计', '计算机网络', '操作系统', '数据库原理', '计算机组成原理']

const loading = ref(true)
const error = ref('')
const profile = ref<any>(null)
const courseOptions = ref<string[]>(defaultCourses)

const saving = ref(false)
const saveError = ref('')
const weakInput = ref('')
const strengthInput = ref('')
const form = reactive({
  courseFocus: '数据结构与算法',
  major: '',
  goal: '',
  foundation: '',
  learningStyle: '',
  weakPoints: [] as string[],
  strengths: [] as string[],
  dailyMinutes: 60
})

const interviewOpen = ref(false)
const interviewQuestions = ref<any[]>([])
const interviewAnswers = reactive<Record<string, string>>({})
const step = ref(0)
const interviewError = ref('')
const analyzing = ref(false)
const currentQ = computed(() => interviewQuestions.value[step.value] || null)

onMounted(async () => {
  await load()
  if (route.query.onboarding === '1' && profile.value && !profile.value.goal) {
    startInterview()
  }
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [pf, qs, cs] = await Promise.all([
      api.profile.get(),
      api.profile.interview(),
      api.courses.list().catch(() => [])
    ])
    profile.value = pf
    interviewQuestions.value = qs || []
    if (cs?.length) courseOptions.value = cs.map((c: any) => c.name)
    if (pf.courseFocus && !courseOptions.value.includes(pf.courseFocus)) {
      courseOptions.value = [pf.courseFocus, ...courseOptions.value]
    }
    syncForm(pf)
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function syncForm(p: any) {
  form.courseFocus = p.courseFocus || courseOptions.value[0] || '数据结构与算法'
  form.major = p.major || ''
  form.goal = p.goal || ''
  form.foundation = p.foundation || ''
  form.learningStyle = p.learningStyle || ''
  form.weakPoints = Array.isArray(p.weakPoints) ? [...p.weakPoints] : []
  form.strengths = Array.isArray(p.strengths) ? [...p.strengths] : []
  form.dailyMinutes = p.dailyMinutes || 60
}

function addTag(kind: 'weak' | 'strength') {
  const input = kind === 'weak' ? weakInput : strengthInput
  const value = input.value.trim().replace(/[,，]/g, '')
  if (!value) return
  const list = kind === 'weak' ? form.weakPoints : form.strengths
  if (value.length > 30) {
    ui.error('单个标签最多 30 个字')
    return
  }
  if (list.includes(value)) {
    ui.info('这个标签已经存在')
    return
  }
  if (list.length >= 12) {
    ui.error('最多添加 12 个标签')
    return
  }
  list.push(value)
  input.value = ''
}

async function saveProfile() {
  saveError.value = ''
  if (!form.courseFocus) return (saveError.value = '请选择当前聚焦课程')
  const minutes = Number(form.dailyMinutes)
  if (!Number.isFinite(minutes) || minutes < 10 || minutes > 600) {
    return (saveError.value = '每日学习时长需为 10–600 分钟之间的整数')
  }
  saving.value = true
  try {
    const res = await api.profile.update({
      courseFocus: form.courseFocus,
      major: form.major,
      goal: form.goal,
      foundation: form.foundation,
      learningStyle: form.learningStyle,
      weakPoints: form.weakPoints,
      strengths: form.strengths,
      dailyMinutes: Math.round(minutes)
    })
    profile.value = res
    syncForm(res)
    ui.success('学习画像已保存')
  } catch (e: any) {
    saveError.value = e?.message || '保存失败，请稍后重试'
  } finally {
    saving.value = false
  }
}

function startInterview() {
  interviewError.value = ''
  step.value = 0
  Object.keys(interviewAnswers).forEach((k) => delete interviewAnswers[k])
  interviewOpen.value = true
  nextTick(() => {
    document.querySelector('.interview-panel')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  })
}

function cancelInterview() {
  interviewOpen.value = false
  interviewError.value = ''
}

function prevStep() {
  interviewError.value = ''
  if (step.value > 0) step.value--
}

async function nextStep() {
  interviewError.value = ''
  const q = currentQ.value
  if (!q) return
  const answer = (interviewAnswers[q.key] || '').trim()
  if (!answer) {
    interviewError.value = '先写下你的想法，再进入下一步'
    return
  }
  if (answer.length < 2) {
    interviewError.value = '可以再多写几个字，方便 AI 准确理解'
    return
  }
  if (step.value < interviewQuestions.value.length - 1) {
    step.value++
    return
  }
  await analyzeInterview()
}

async function analyzeInterview() {
  analyzing.value = true
  interviewError.value = ''
  try {
    const content = interviewQuestions.value
      .map((q: any) => `【${q.question}】\n${(interviewAnswers[q.key] || '').trim()}`)
      .join('\n\n')
    const res = await api.profile.analyze(content)
    profile.value = res
    syncForm(res)
    interviewOpen.value = false
    step.value = 0
    ui.success('画像已更新，后续计划和资源会按新画像生成')
    if (route.query.onboarding) {
      router.replace('/profile')
    }
  } catch (e: any) {
    interviewError.value = e?.message || '画像分析失败，请稍后重试'
  } finally {
    analyzing.value = false
  }
}
</script>

<style scoped>
.profile-grid { display: grid; grid-template-columns: minmax(0, 1.18fr) minmax(0, 0.82fr); gap: 16px; align-items: start; }
.profile-hero { padding: 20px 22px; background: linear-gradient(135deg, #fffefb 0%, #f6faf7 100%); }
.profile-hero-top { display: flex; align-items: center; gap: 13px; }
.avatar-lg { width: 50px; height: 50px; flex: 0 0 50px; border-radius: 14px; background: #234f3f; color: #fff; display: grid; place-items: center; font-family: var(--font-serif); font-size: 22px; font-weight: 700; }
.profile-hero h2 { font-family: var(--font-serif); font-size: 21px; }
.hero-summary { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; margin-top: 18px; padding-top: 16px; border-top: 1px solid #eee8dc; }
.summary-block p { margin-top: 4px; font-size: 13px; line-height: 1.75; color: #36463d; white-space: pre-wrap; }
.summary-label { font-size: 11.5px; color: var(--muted-2); letter-spacing: .4px; }
.hero-tags { grid-column: 1 / -1; display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; }
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.tag-editor { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; padding: 8px 9px; border: 1px solid var(--line-strong); border-radius: 8px; background: #fffefb; min-height: 44px; }
.tag-editor:focus-within { border-color: var(--pine); box-shadow: 0 0 0 3px rgba(36, 91, 73, .1); }
.tag-editor input { flex: 1; min-width: 150px; border: 0; outline: none; background: transparent; font-size: 13px; padding: 3px 4px; }
.editable-tag { display: inline-flex; align-items: center; gap: 3px; padding-right: 4px; }
.editable-tag button { border: 0; background: transparent; color: inherit; opacity: .65; padding: 1px; display: grid; place-items: center; border-radius: 50%; }
.editable-tag button:hover { opacity: 1; background: rgba(0, 0, 0, .07); }
.tag-add { border: 0; background: var(--pine-soft); color: var(--pine-dark); border-radius: 5px; padding: 3px 8px; font-size: 11.5px; font-weight: 600; }
.preset-btn { border: 1px solid var(--line); background: #fbf9f3; color: #66756c; border-radius: 6px; padding: 5px 9px; font-size: 12px; }
.preset-btn.active { border-color: var(--pine); background: var(--pine-soft); color: var(--pine-dark); font-weight: 600; }
.form-alert { display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px; border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0; color: #8d3529; font-size: 12.5px; }
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }

.interview-panel { border-color: #d6e3d9; }
.interview-panel.active { border-color: #9fc0ab; box-shadow: 0 12px 30px rgba(35, 54, 44, .09); }
.interview-illus { background: #f7f5ef; border: 1px solid #ebe5d9; border-radius: 10px; padding: 13px; display: flex; flex-direction: column; gap: 8px; margin-bottom: 14px; }
.illus-line { height: 6px; border-radius: 99px; background: #e0d9cb; }
.illus-line.w80 { width: 42%; }
.illus-bubble { font-size: 12px; line-height: 1.65; padding: 8px 10px; border-radius: 10px; max-width: 92%; white-space: normal; }
.illus-bubble.user { align-self: flex-end; background: #234f3f; color: #fff; border-bottom-right-radius: 3px; }
.illus-bubble.ai { align-self: flex-start; background: #fffefb; border: 1px solid #e3dccf; color: #3d4d44; border-bottom-left-radius: 3px; }
.interview-points { list-style: none; display: flex; flex-direction: column; gap: 7px; margin-bottom: 16px; }
.interview-points li { font-size: 12.5px; color: #506158; line-height: 1.6; padding-left: 16px; position: relative; }
.interview-points li::before { content: ''; position: absolute; left: 2px; top: 8px; width: 5px; height: 5px; border-radius: 50%; background: #9cb5a5; }
.interview-steps { display: flex; gap: 5px; margin-bottom: 16px; }
.interview-steps span { height: 4px; flex: 1; border-radius: 99px; background: #e8e2d6; transition: background .2s; }
.interview-steps span.done { background: #a7c4b3; }
.interview-steps span.current { background: var(--pine); }
.question-block h3 { font-family: var(--font-serif); font-size: 19px; line-height: 1.55; margin: 6px 0 12px; color: #1d2b24; }
.q-label { font-size: 11.5px; color: var(--muted-2); letter-spacing: .5px; }
.interview-actions { display: flex; justify-content: space-between; gap: 10px; margin-top: 14px; }
.analyzing-box { text-align: center; padding: 30px 10px; display: flex; flex-direction: column; align-items: center; gap: 8px; }
.analyzing-box svg { color: var(--pine); }
.analyzing-box h3 { font-family: var(--font-serif); font-size: 18px; margin-top: 4px; }
.analyzing-box p { line-height: 1.7; max-width: 300px; }
.tip-panel { background: #f6f9f6; border-color: #d5e3d9; }
.tip-panel svg { color: #7a6a3d; }
.tip-list { list-style: none; display: flex; flex-direction: column; gap: 6px; margin-top: 6px; }
.tip-list li { font-size: 12px; color: #56675d; line-height: 1.7; padding-left: 12px; position: relative; }
.tip-list li::before { content: ''; position: absolute; left: 0; top: 8px; width: 4px; height: 4px; border-radius: 50%; background: #9ab3a2; }
@media (max-width: 980px) {
  .profile-grid { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .hero-summary, .hero-tags, .form-row { grid-template-columns: 1fr; }
  .profile-hero { padding: 16px; }
}
</style>
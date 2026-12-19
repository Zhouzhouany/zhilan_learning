<template>
  <div>
    <div class="page-head">
      <div>
        <h1>{{ greeting }}，{{ auth.displayName }}</h1>
        <p>{{ todayText }} · 今天先把眼前的一小步走稳。</p>
      </div>
      <div class="page-actions">
        <router-link to="/plans?new=1" class="btn btn-secondary"><Plus :size="15" /> 新建学习计划</router-link>
        <router-link to="/assistant" class="btn btn-primary"><MessageSquareText :size="15" /> 问 AI 助手</router-link>
      </div>
    </div>

    <div v-if="loading" class="grid" style="gap: 14px">
      <div class="stat-grid">
        <div v-for="i in 4" :key="i" class="skeleton" style="height: 92px"></div>
      </div>
      <div class="dash-grid">
        <div class="skeleton" style="height: 300px"></div>
        <div class="skeleton" style="height: 300px"></div>
      </div>
    </div>

    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="工作台数据加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" @click="load"><RefreshCw :size="15" /> 重新加载</button>
      </EmptyState>
    </div>

    <template v-else>
      <div v-if="profile && !profile.goal" class="profile-banner">
        <div class="row">
          <div class="banner-icon"><UserRound :size="18" /></div>
          <div>
            <strong>先花 3 分钟，让知澜认识你的学习起点</strong>
            <p>完成画像后，学习计划与资源会更贴合你当前要攻克的计算机课程。</p>
          </div>
        </div>
        <router-link to="/profile?onboarding=1" class="btn btn-primary btn-sm">开始建立画像 <ArrowRight :size="14" /></router-link>
      </div>

      <div class="stat-grid">
        <div class="stat-card">
          <div class="label"><Clock3 :size="14" /> 今日学习</div>
          <div class="value">{{ Math.round(overview.todaySeconds / 60) }}<small>分钟</small></div>
          <div class="hint">本周累计 {{ Math.round(overview.weekSeconds / 60) }} 分钟</div>
        </div>
        <div class="stat-card">
          <div class="label"><Flame :size="14" /> 连续学习</div>
          <div class="value">{{ overview.streakDays }}<small>天</small></div>
          <div class="hint">近 30 天有 {{ overview.studyDays }} 天留下记录</div>
        </div>
        <div class="stat-card">
          <div class="label"><ListChecks :size="14" /> 任务完成</div>
          <div class="value">{{ overview.taskProgress }}<small>%</small></div>
          <div class="hint">{{ overview.doneTasks }} / {{ overview.totalTasks }} 项计划任务已完成</div>
        </div>
        <div class="stat-card">
          <div class="label"><NotebookPen :size="14" /> 待复盘错题</div>
          <div class="value">{{ overview.wrongUnmastered }}<small>道</small></div>
          <div class="hint">已学完 {{ overview.completedResources }} 份资源</div>
        </div>
      </div>

      <div class="dash-grid mt-16">
        <div class="col" style="gap: 16px">
          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>接下来要完成</h2>
                <p>来自当前学习计划的未完成任务</p>
              </div>
              <router-link v-if="plans[0]" :to="`/plans/${plans[0].id}`" class="btn btn-ghost btn-sm">进入计划 <ArrowRight :size="14" /></router-link>
            </div>
            <div class="panel-body flush">
              <div v-if="!overview.todayTasks?.length" class="empty" style="padding: 30px 16px">
                <div class="empty-icon"><ListChecks :size="20" /></div>
                <h3>当前没有待完成任务</h3>
                <p>去计划页新建一个目标，或从资源库继续学习。</p>
                <router-link to="/plans" class="btn btn-secondary btn-sm">查看学习计划</router-link>
              </div>
              <div v-else class="task-list">
                <div v-for="t in overview.todayTasks" :key="t.id" class="task-row">
                  <button class="task-check" type="button" title="标记完成" :disabled="busyTask === t.id" @click="completeTask(t.id)">
                    <Check :size="13" />
                  </button>
                  <div class="grow">
                    <div class="task-title">{{ t.title }}</div>
                    <div class="task-meta">
                      <span class="tag" :class="taskTypeClass(t.type)">{{ taskTypeLabel(t.type) }}</span>
                      <span>{{ t.status === 'DOING' ? '进行中' : '待开始' }}</span>
                      <span v-if="t.dueDate">· 截止 {{ formatDate(t.dueDate) }}</span>
                    </div>
                  </div>
                  <button class="btn btn-ghost btn-sm" type="button" :disabled="busyTask === t.id" @click="startTask(t)">
                    {{ t.status === 'DOING' ? '继续' : '开始' }}
                  </button>
                </div>
              </div>
            </div>
          </section>

          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>最近学习资源</h2>
                <p>继续学完正在进行的讲义、练习或导图</p>
              </div>
              <router-link to="/resources" class="btn btn-ghost btn-sm">全部资源 <ArrowRight :size="14" /></router-link>
            </div>
            <div class="panel-body">
              <div v-if="!overview.recentResources?.length" class="empty" style="padding: 24px 10px">
                <div class="empty-icon"><BookOpenText :size="20" /></div>
                <h3>还没有学习资源</h3>
                <p>进入资源库，用 AI 生成第一份计算机课程讲义或练习。</p>
                <router-link to="/resources?generate=1" class="btn btn-primary btn-sm">去生成资源</router-link>
              </div>
              <div v-else class="resource-list">
                <router-link v-for="r in overview.recentResources" :key="r.id" :to="`/resources/${r.id}`" class="resource-row">
                  <div class="res-type" :class="r.type.toLowerCase()">{{ typeShort(r.type) }}</div>
                  <div class="grow">
                    <div class="row between" style="gap: 8px">
                      <strong class="clamp-1">{{ r.title }}</strong>
                      <span class="tiny muted">{{ r.completed ? '已学完' : `${r.progress || 0}%` }}</span>
                    </div>
                    <p class="small muted clamp-1">{{ r.course }} · {{ r.knowledgePoint || '综合知识点' }}</p>
                    <div class="progress" style="margin-top: 7px"><div class="progress-bar" :class="{ amber: !r.completed }" :style="{ width: `${r.progress || 0}%` }"></div></div>
                  </div>
                </router-link>
              </div>
            </div>
          </section>

          <section v-if="plans.length" class="panel">
            <div class="panel-head">
              <div>
                <h2>我的学习计划</h2>
                <p>当前计划进度</p>
              </div>
              <router-link to="/plans" class="btn btn-ghost btn-sm">管理计划</router-link>
            </div>
            <div class="panel-body col" style="gap: 12px">
              <router-link v-for="p in plans" :key="p.id" :to="`/plans/${p.id}`" class="plan-mini">
                <div class="row between">
                  <strong>{{ p.title }}</strong>
                  <span class="small strong text-pine">{{ p.progress }}%</span>
                </div>
                <div class="small muted" style="margin: 2px 0 7px">{{ p.subject }} · 截止 {{ formatDate(p.deadline) }}</div>
                <div class="progress"><div class="progress-bar" :style="{ width: `${p.progress}%` }"></div></div>
              </router-link>
            </div>
          </section>
        </div>

        <div class="col" style="gap: 16px">
          <section v-if="profile" class="panel">
            <div class="panel-head">
              <div>
                <h2>学习画像</h2>
                <p>当前聚焦 {{ profile.courseFocus || '计算机课程' }}</p>
              </div>
              <router-link to="/profile" class="btn btn-ghost btn-sm">编辑</router-link>
            </div>
            <div class="panel-body">
              <p class="small muted" style="line-height: 1.75">{{ profile.goal || '还没有填写学习目标，去画像页完善一下吧。' }}</p>
              <div v-if="profile.weakPoints?.length" class="mt-12">
                <div class="tiny muted" style="margin-bottom: 6px">需要重点关注</div>
                <div class="row wrap" style="gap: 6px">
                  <span v-for="w in profile.weakPoints.slice(0, 5)" :key="w" class="tag tag-amber">{{ w }}</span>
                </div>
              </div>
              <div class="profile-foot mt-12">
                <span><Target :size="14" /> 每日 {{ profile.dailyMinutes }} 分钟</span>
                <span><BookMarked :size="14" /> {{ profile.learningStyle || '未设置学习偏好' }}</span>
              </div>
            </div>
          </section>

          <section class="panel">
            <div class="panel-head">
              <div>
                <h2>快速生成</h2>
                <p>选择一种学习材料开始</p>
              </div>
            </div>
            <div class="panel-body gen-grid">
              <router-link :to="`/resources?generate=1&type=ARTICLE&course=${encodeURIComponent(profile?.courseFocus || '数据结构与算法')}`" class="gen-item">
                <FileText :size="17" /><span><strong>图文讲义</strong><small>把一个知识点讲透</small></span>
              </router-link>
              <router-link :to="`/resources?generate=1&type=QUIZ&course=${encodeURIComponent(profile?.courseFocus || '数据结构与算法')}`" class="gen-item">
                <ListChecks :size="17" /><span><strong>分层练习</strong><small>做题并自动归档错题</small></span>
              </router-link>
              <router-link :to="`/resources?generate=1&type=MINDMAP&course=${encodeURIComponent(profile?.courseFocus || '数据结构与算法')}`" class="gen-item">
                <Network :size="17" /><span><strong>思维导图</strong><small>梳理知识脉络</small></span>
              </router-link>
              <router-link :to="`/resources?generate=1&type=ANIMATION&course=${encodeURIComponent(profile?.courseFocus || '数据结构与算法')}`" class="gen-item">
                <PlayCircle :size="17" /><span><strong>教学动画</strong><small>看过程如何一步步发生</small></span>
              </router-link>
            </div>
          </section>

          <section class="panel continue-card">
            <div class="panel-body">
              <div class="tiny" style="color: #b7d2c5; letter-spacing: 0.5px">继续学习</div>
              <template v-if="continueResource">
                <h3 style="color: #fff; font-size: 16px; margin-top: 6px">{{ continueResource.title }}</h3>
                <p class="small" style="color: #c8dbd0; margin-top: 5px">{{ continueResource.course }} · {{ continueResource.knowledgePoint || '课程内容' }}</p>
                <div class="progress" style="background: rgba(255,255,255,.16); margin: 14px 0 12px">
                  <div class="progress-bar" style="background: #e7b06a; width: v-bind(progressWidth)"></div>
                </div>
                <router-link :to="`/resources/${continueResource.id}`" class="btn btn-sm continue-btn">回到这份材料 <ArrowRight :size="14" /></router-link>
              </template>
              <template v-else>
                <h3 style="color: #fff; font-size: 16px; margin-top: 6px">还没有正在学习的内容</h3>
                <p class="small" style="color: #c8dbd0; margin-top: 5px">从资源库生成一份讲义，开始今天的学习。</p>
                <router-link to="/resources?generate=1" class="btn btn-sm continue-btn mt-12">生成第一份资源</router-link>
              </template>
            </div>
          </section>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight, BookMarked, BookOpenText, Check, CircleAlert, Clock3, FileText,
  Flame, ListChecks, MessageSquareText, Network, NotebookPen, PlayCircle, Plus,
  RefreshCw, Target, UserRound
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const ui = useUiStore()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const overview = ref<any>({})
const profile = ref<any>(null)
const busyTask = ref<number | null>(null)

const hour = new Date().getHours()
const greeting = hour < 11 ? '早上好' : hour < 14 ? '中午好' : hour < 18 ? '下午好' : '晚上好'
const todayText = new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())

const plans = computed(() => overview.value?.plans || [])
const continueResource = computed(() => {
  const list = overview.value?.recentResources || []
  return list.find((r: any) => !r.completed) || list[0] || null
})
const progressWidth = computed(() => `${continueResource.value?.progress || 8}%`)

onMounted(load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [ov, pf] = await Promise.all([api.analytics.overview(), api.profile.get()])
    overview.value = ov
    profile.value = pf
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function typeShort(type: string) {
  return ({ ARTICLE: '讲义', QUIZ: '练习', MINDMAP: '导图', ANIMATION: '动画', PODCAST: '播客', VIDEO_COURSE: '视频', FLASHCARD: '闪卡' } as any)[type] || type
}
function taskTypeLabel(type: string) {
  return ({ STUDY: '学习', QUIZ: '练习', MINDMAP: '导图', READ: '阅读', PRACTICE: '实战' } as any)[type] || type
}
function taskTypeClass(type: string) {
  return type === 'QUIZ' ? 'tag-amber' : type === 'MINDMAP' ? 'tag-green' : 'tag-gray'
}

async function completeTask(taskId: number) {
  busyTask.value = taskId
  try {
    await api.plans.updateTask(taskId, { status: 'DONE' })
    ui.success('任务已完成，进度已更新')
    await load()
  } catch (e: any) {
    ui.error(e?.message || '更新任务失败')
  } finally {
    busyTask.value = null
  }
}

async function startTask(task: any) {
  if (task.status === 'TODO') {
    try {
      await api.plans.updateTask(task.id, { status: 'DOING' })
      await load()
    } catch (e: any) {
      ui.error(e?.message || '更新任务失败')
      return
    }
  }
  if (task.resourceId) {
    router.push(`/resources/${task.resourceId}`)
  } else if (plans.value[0]) {
    router.push(`/plans/${plans.value[0].id}`)
  }
}
</script>

<style scoped>
.profile-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 13px 16px;
  margin-bottom: 14px;
  border: 1px solid #d5e3d9;
  background: #edf5f0;
  border-radius: var(--radius);
}
.profile-banner strong {
  font-size: 13.5px;
}
.profile-banner p {
  font-size: 12px;
  color: var(--muted);
  margin-top: 2px;
}
.banner-icon {
  width: 34px; height: 34px; border-radius: 9px;
  background: #d9ebe1; color: var(--pine-dark);
  display: grid; place-items: center; flex: 0 0 34px;
}
.task-list { display: flex; flex-direction: column; }
.task-row {
  display: flex; align-items: center; gap: 12px;
  padding: 13px 18px; border-bottom: 1px solid #eee9df;
}
.task-row:last-child { border-bottom: 0; }
.task-check {
  width: 24px; height: 24px; flex: 0 0 24px; border-radius: 50%;
  border: 1.5px solid #c9c2b3; background: #fff; color: transparent;
  display: grid; place-items: center; transition: .15s;
}
.task-check:hover { border-color: var(--pine); color: var(--pine); background: var(--pine-soft); }
.task-title { font-size: 13.5px; font-weight: 600; line-height: 1.45; }
.task-meta { display: flex; align-items: center; gap: 7px; font-size: 11.5px; color: var(--muted-2); margin-top: 4px; flex-wrap: wrap; }
.resource-list { display: flex; flex-direction: column; gap: 8px; }
.resource-row {
  display: flex; align-items: center; gap: 12px; padding: 11px 12px;
  border: 1px solid #eee9df; border-radius: 9px; color: inherit; background: #fffefa;
  transition: border-color .15s, background .15s;
}
.resource-row:hover { border-color: #bed3c6; background: #fff; text-decoration: none; }
.res-type {
  width: 40px; height: 40px; border-radius: 9px; flex: 0 0 40px;
  display: grid; place-items: center; font-size: 11.5px; font-weight: 700;
  background: var(--pine-soft); color: var(--pine-dark);
}
.res-type.quiz { background: var(--amber-soft); color: #8a581e; }
.res-type.mindmap { background: #e8eef2; color: #3e5f73; }
.res-type.animation { background: #f0e8ef; color: #745a72; }
.resource-row strong { font-size: 13px; font-weight: 600; }
.plan-mini { display: block; color: inherit; padding: 11px 12px; border: 1px solid #eee9df; border-radius: 9px; }
.plan-mini:hover { text-decoration: none; border-color: #bed3c6; background: #fffefa; }
.profile-foot { display: flex; flex-direction: column; gap: 6px; border-top: 1px solid #eee9df; padding-top: 12px; font-size: 12px; color: var(--muted); }
.profile-foot span { display: flex; align-items: center; gap: 6px; }
.gen-grid { display: grid; grid-template-columns: 1fr; gap: 8px; }
.gen-item {
  display: flex; align-items: center; gap: 10px; padding: 10px 11px;
  border: 1px solid #eee9df; border-radius: 9px; color: var(--ink); background: #fffefa;
}
.gen-item:hover { text-decoration: none; border-color: #bed3c6; background: #f7fbf8; }
.gen-item svg { color: var(--pine); flex: 0 0 17px; }
.gen-item strong { display: block; font-size: 12.5px; line-height: 1.4; }
.gen-item small { display: block; color: var(--muted-2); font-size: 11px; line-height: 1.4; }
.continue-card { background: #234f3f; border-color: #1b4334; }
.continue-btn { background: #fff; color: var(--pine-dark); border-color: #fff; margin-top: 4px; }
.continue-btn:hover { background: #eef5f0; }
</style>
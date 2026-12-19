<template>
  <div>
    <div class="page-head">
      <div>
        <h1>资源库</h1>
        <p>把生成的学习材料收在这里；想先看视频，就切到旁边的视频导览。</p>
      </div>
      <div class="page-actions">
        <button v-if="mode === 'guide'" class="btn btn-secondary" type="button" @click="switchMode('library')"><BookOpenText :size="15" /> 查看我的资源</button>
        <button class="btn btn-primary" type="button" @click="openGenerate()"><Sparkles :size="15" /> 生成学习资源</button>
      </div>
    </div>

    <div class="mode-switch" role="tablist" aria-label="资源库视图">
      <button type="button" role="tab" :class="{ active: mode === 'library' }" :aria-selected="mode === 'library'" @click="switchMode('library')">
        <BookOpenText :size="15" /> 我的资源
        <span v-if="total" class="mode-count">{{ total }}</span>
      </button>
      <button type="button" role="tab" :class="{ active: mode === 'guide' }" :aria-selected="mode === 'guide'" @click="switchMode('guide')">
        <Film :size="15" /> 视频导览
      </button>
    </div>

    <!-- ================= 我的资源 ================= -->
    <template v-if="mode === 'library'">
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

      <div v-if="loading" class="res-skeleton">
        <div class="skeleton" style="height: 176px"></div>
        <div class="skeleton" style="height: 292px"></div>
      </div>
      <div v-else-if="error" class="panel card-pad">
        <EmptyState title="资源列表加载失败" :description="error" :icon="CircleAlert">
          <button class="btn btn-primary" type="button" @click="load"><RefreshCw :size="15" /> 重试</button>
        </EmptyState>
      </div>
      <div v-else-if="!items.length" class="panel">
        <EmptyState
          :title="keyword || activeType ? '没有匹配的资源' : '资源库还是空的'"
          :description="keyword || activeType ? '换一个关键词或类型试试，也可以直接生成一份新的材料。' : '从一个知识点开始，让 AI 生成讲义、练习、导图或动画；想先看视频可以去视频导览。'"
          :icon="BookOpenText"
        >
          <button v-if="keyword || activeType" class="btn btn-secondary" type="button" @click="resetFilters">查看全部资源</button>
          <button class="btn btn-primary" type="button" @click="openGenerate()"><Sparkles :size="15" /> 生成学习资源</button>
        </EmptyState>
      </div>
      <template v-else>
        <!-- 最新加入的一份单独突出展示 -->
        <section v-if="featured" class="featured-res">
          <div class="featured-main">
            <div class="featured-top">
              <span class="featured-type"><component :is="typeIcon(featured.type)" :size="14" /> {{ resourceTypeLabels[featured.type] || featured.type }}</span>
              <span class="featured-state">{{ featured.completed ? '已学完' : featured.progress > 0 ? '学习中' : '新加入' }}</span>
            </div>
            <h2><router-link :to="`/resources/${featured.id}`">{{ featured.title }}</router-link></h2>
            <p>{{ featured.summary || '围绕该知识点生成的个性化学习材料。' }}</p>
            <div class="featured-meta">
              <span><LibraryBig :size="13" /> {{ featured.course }}</span>
              <span v-if="featured.knowledgePoint"><Target :size="13" /> {{ featured.knowledgePoint }}</span>
              <span><CalendarDays :size="13" /> {{ formatDate(featured.createdAt) }}</span>
            </div>
            <div class="featured-foot">
              <router-link :to="`/resources/${featured.id}`" class="featured-cta">{{ actionLabel(featured) }} <ArrowRight :size="15" /></router-link>
              <button class="featured-del" type="button" @click="removeResource(featured)"><Trash2 :size="14" /> 删除</button>
            </div>
          </div>
          <div class="featured-side">
            <span class="featured-side-label">学习进度</span>
            <strong>{{ featured.progress || 0 }}<small>%</small></strong>
            <div class="featured-bar"><div :style="{ width: `${featured.progress || 0}%` }"></div></div>
            <p>{{ featured.completed ? '这份材料已经学完，可以随时回来复习。' : (featured.progress || 0) > 0 ? '已经开了一个头，接着上次的进度继续。' : '还没有开始，从左侧按钮进入学习。' }}</p>
          </div>
        </section>

        <!-- 其余资源用横向条目列表呈现 -->
        <section v-if="listItems.length" class="res-ledger" aria-label="学习资源列表">
          <header class="ledger-head">
            <span>学习材料</span>
            <span>{{ activeType ? resourceTypeLabels[activeType] : keyword ? '搜索结果' : '按最新加入排列' }}</span>
          </header>
          <article v-for="r in listItems" :key="r.id" class="ledger-row">
            <div class="ledger-type" :class="r.type.toLowerCase()">
              <component :is="typeIcon(r.type)" :size="17" />
              <span>{{ resourceTypeLabels[r.type] || r.type }}</span>
            </div>
            <div class="ledger-main">
              <div class="ledger-title">
                <h2><router-link :to="`/resources/${r.id}`">{{ r.title }}</router-link></h2>
                <span class="tag" :class="r.completed ? 'tag-green' : r.progress > 0 ? 'tag-amber' : 'tag-gray'">{{ r.completed ? '已学完' : r.progress > 0 ? `学习中 ${r.progress}%` : '未开始' }}</span>
              </div>
              <p class="ledger-desc">{{ r.summary || '围绕该知识点生成的个性化学习材料。' }}</p>
              <div class="ledger-meta">
                <span><LibraryBig :size="12" /> {{ r.course }}</span>
                <span v-if="r.knowledgePoint"><Target :size="12" /> {{ r.knowledgePoint }}</span>
                <span><CalendarDays :size="12" /> {{ formatDate(r.createdAt) }}</span>
              </div>
            </div>
            <div class="ledger-side">
              <div class="ledger-progress"><span>进度</span><strong>{{ r.progress || 0 }}%</strong></div>
              <div class="progress"><div class="progress-bar" :class="{ amber: !r.completed }" :style="{ width: `${r.progress || 0}%` }"></div></div>
              <div class="ledger-actions">
                <router-link :to="`/resources/${r.id}`" class="btn btn-secondary btn-sm">{{ actionLabel(r) }} <ArrowRight :size="14" /></router-link>
                <button class="icon-btn" type="button" title="删除资源" aria-label="删除资源" @click="removeResource(r)"><Trash2 :size="15" /></button>
              </div>
            </div>
          </article>
        </section>

        <div class="pager">
          <span class="small muted">共 {{ total }} 份资源</span>
          <div class="pager-btns">
            <button class="btn btn-secondary btn-sm" type="button" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
            <span class="small pager-info">{{ page }} / {{ totalPages }}</span>
            <button class="btn btn-secondary btn-sm" type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">下一页</button>
          </div>
        </div>
      </template>
    </template>

    <!-- ================= 视频导览 ================= -->
    <template v-else>
      <section class="guide-head">
        <div class="guide-copy">
          <h2>先看一组视频，再决定怎么学</h2>
          <p>按课程和知识点实时检索 B 站公开视频，找到就能在这里播放。不会写进资源库，也不占用 AI 额度。</p>
        </div>
        <form class="guide-form" @submit.prevent="searchVideos()">
          <select v-model="guide.course" class="select" aria-label="选择课程">
            <option v-for="c in courseOptions" :key="c.name" :value="c.name">{{ c.name }}</option>
          </select>
          <input v-model.trim="guide.knowledgePoint" class="input" maxlength="60" placeholder="知识点（可留空），如 TCP 三次握手" aria-label="知识点" />
          <button class="btn btn-primary" type="submit" :disabled="guideLoading">
            <LoaderCircle v-if="guideLoading" class="spin" :size="15" /><Search v-else :size="15" />
            {{ guideLoading ? '查找中' : '查找视频' }}
          </button>
        </form>
        <div v-if="currentTopics.length" class="guide-topics">
          <span class="tiny muted">这门课的常见知识点</span>
          <button v-for="t in currentTopics" :key="t" type="button" class="topic-chip" :class="{ active: guide.knowledgePoint === t }" @click="pickTopic(t)">{{ t }}</button>
        </div>
      </section>

      <div v-if="guideLoading" class="guide-loading">
        <div class="skeleton" style="height: 44px"></div>
        <div class="guide-layout">
          <div class="skeleton" style="height: 430px"></div>
          <div class="skeleton" style="height: 430px"></div>
        </div>
      </div>
      <div v-else-if="guideError" class="panel card-pad">
        <EmptyState title="没有找到可播放的视频" :description="guideError" :icon="CircleAlert">
          <button class="btn btn-primary" type="button" @click="searchVideos()"><RefreshCw :size="15" /> 重新查找</button>
        </EmptyState>
      </div>
      <template v-else-if="guideSearched && guideVideos.length && guideActiveVideo">
        <div class="guide-summary">
          <span>为「{{ guideLabel }}」找到 {{ guideVideos.length }} 个视频</span>
          <span v-if="guideQuery" class="guide-query">检索词：{{ guideQuery }}</span>
        </div>
        <div class="guide-layout">
          <section class="panel guide-player-panel">
            <div class="panel-head">
              <div>
                <h2>正在播放</h2>
                <p>{{ guideActiveVideo.title }}</p>
              </div>
              <a class="btn btn-secondary btn-sm" :href="guideActiveVideo.url" target="_blank" rel="noopener noreferrer"><ExternalLink :size="14" /> 在 B 站打开</a>
            </div>
            <div class="panel-body">
              <div class="video-player-wrap">
                <iframe
                  :key="guideActiveVideo.bvid"
                  :src="guideActiveVideo.embedUrl"
                  :title="guideActiveVideo.title"
                  class="video-player-frame"
                  frameborder="0"
                  allow="autoplay; fullscreen; picture-in-picture; encrypted-media"
                  allowfullscreen
                  referrerpolicy="no-referrer-when-downgrade"
                ></iframe>
              </div>
              <div class="guide-video-meta">
                <div class="row wrap" style="gap: 8px; align-items: center">
                  <span class="tag tag-green">B 站视频</span>
                  <span class="tiny muted">{{ guideActiveVideo.duration }}</span>
                  <span class="tiny muted">{{ guideActiveVideo.playText }} 播放</span>
                </div>
                <h3>{{ guideActiveVideo.title }}</h3>
                <p class="small muted">{{ guideActiveVideo.author }}<template v-if="guideActiveVideo.description"> · {{ guideActiveVideo.description }}</template></p>
                <div v-if="guideActiveVideo.tags?.length" class="row wrap" style="gap: 6px">
                  <span v-for="t in guideActiveVideo.tags" :key="t" class="tag tag-gray">{{ t }}</span>
                </div>
              </div>
              <div class="guide-note"><CircleAlert :size="14" /> 视频来自 B 站公开检索，版权归原作者所有；若嵌入播放失败，请点「在 B 站打开」。</div>
            </div>
          </section>

          <aside class="panel guide-list-panel">
            <div class="panel-head">
              <div>
                <h2>视频清单</h2>
                <p>共 {{ guideVideos.length }} 个结果 · 点击切换播放</p>
              </div>
            </div>
            <div class="guide-list">
              <button v-for="(v, i) in guideVideos" :key="v.bvid" type="button" class="guide-item" :class="{ active: i === guideActiveIndex }" @click="guideActiveIndex = i">
                <span class="guide-thumb">
                  <img v-if="v.cover" :src="v.cover" :alt="v.title" loading="lazy" referrerpolicy="no-referrer" />
                  <span v-else class="guide-thumb-empty"><PlayCircle :size="20" /></span>
                  <span v-if="v.duration" class="guide-duration">{{ v.duration }}</span>
                </span>
                <span class="guide-item-info">
                  <strong>{{ v.title }}</strong>
                  <small>{{ v.author }} · {{ v.playText }} 播放</small>
                </span>
              </button>
            </div>
          </aside>
        </div>
      </template>
      <div v-else class="panel card-pad">
        <EmptyState title="还没有视频结果" description="选一门课，或输入知识点后点“查找视频”。" :icon="Film" />
      </div>
    </template>

    <!-- ================= 生成学习资源 ================= -->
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
                <option v-for="c in courseOptions" :key="c.name" :value="c.name">{{ c.name }}</option>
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
            <span class="hint">生成通常需要 15–60 秒，期间会经过内容生成与质量审查。</span>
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
          <p v-else class="small muted">AI 正在为你编写 {{ resourceTypeLabels[form.type] }}，请不要关闭页面。</p>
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
          <p class="small muted">已根据你的画像与课程知识点完成生成和审查，现在可以开始学习。</p>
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
  ArrowRight, BookOpenText, CalendarDays, Check, CircleAlert, ExternalLink, Film, FileText,
  Layers, LibraryBig, ListChecks, LoaderCircle, Mic, Network, PlayCircle, RefreshCw, Search,
  Sparkles, Target, Trash2, X
} from 'lucide-vue-next'
import Modal from '@/components/Modal.vue'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, resourceTypeLabels } from '@/api'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const mode = ref<'library' | 'guide'>('library')

const typeTabs = [
  { value: '', label: '全部' },
  { value: 'ARTICLE', label: '图文讲义' },
  { value: 'QUIZ', label: '分层练习' },
  { value: 'MINDMAP', label: '思维导图' },
  { value: 'ANIMATION', label: '教学动画' },
  { value: 'PODCAST', label: '播客稿' },
  { value: 'FLASHCARD', label: '记忆闪卡' }
]
const typeOptions = [
  { value: 'ARTICLE', label: '图文讲义', hint: '概念、例子、代码与易错点', icon: FileText },
  { value: 'QUIZ', label: '分层练习', hint: '单选、判断与简答，自动收错题', icon: ListChecks },
  { value: 'MINDMAP', label: '思维导图', hint: '梳理知识结构与关系', icon: Network },
  { value: 'ANIMATION', label: '教学动画', hint: '单文件 HTML 过程演示', icon: PlayCircle },
  { value: 'PODCAST', label: '播客稿', hint: '分段讲稿，可在浏览器朗读', icon: Mic },
  { value: 'FLASHCARD', label: '记忆闪卡', hint: '自动进入闪卡复习队列', icon: Layers }
]
const genSteps = ['排队', '生成内容', '质量审查', '保存资源', '更新图谱']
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

const courseOptions = computed(() => courses.value.length ? courses.value : [{ name: '数据结构与算法', topics: ['树与二叉树', '二叉树遍历', '图与最短路径', '查找与排序'] }])
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))
const featured = computed(() => {
  if (activeType.value || keyword.value || page.value !== 1 || !items.value.length) return null
  return items.value[0]
})
const listItems = computed(() => featured.value ? items.value.slice(1) : items.value)

// 生成弹窗状态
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

const modalTitle = computed(() => genStep.value === 'form' ? '生成学习资源' : genStep.value === 'progress' ? '正在生成资源' : '生成完成')
const modalSubtitle = computed(() => genStep.value === 'form'
  ? '选择材料类型并指定知识点，知澜会生成内容并做一次质量审查。'
  : genStep.value === 'progress' ? '生成过程在后台进行，通常需要 15–60 秒。' : '已保存到你的个人资源库。')

// 视频导览状态
const guide = reactive({ course: '数据结构与算法', knowledgePoint: '' })
const guideVideos = ref<any[]>([])
const guideQuery = ref('')
const guideLoading = ref(false)
const guideError = ref('')
const guideSearched = ref(false)
const guideActiveIndex = ref(0)
const guideActiveVideo = computed<any | null>(() => guideVideos.value[guideActiveIndex.value] || guideVideos.value[0] || null)
const currentTopics = computed<string[]>(() => {
  const found = courseOptions.value.find((c: any) => c.name === guide.course)
  return Array.isArray(found?.topics) ? found.topics : []
})
const guideLabel = computed(() => {
  const kp = guide.knowledgePoint.trim()
  return kp ? `${guide.course} · ${kp}` : guide.course
})

onMounted(async () => {
  await Promise.all([loadCourses(), load()])
  if (!courseOptions.value.some((c: any) => c.name === guide.course)) {
    guide.course = courseOptions.value[0]?.name || '数据结构与算法'
  }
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
    courses.value = [
      { name: '数据结构与算法', topics: ['树与二叉树', '二叉树遍历', '图与最短路径', '查找与排序'] },
      { name: 'Java 程序设计', topics: ['类与对象', '集合框架', '异常处理', '并发基础'] },
      { name: '计算机网络', topics: ['五层模型', 'HTTP 与 HTTPS', 'TCP 三次握手', 'DNS 解析'] }
    ]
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

function actionLabel(r: any) {
  return r.progress > 0 && !r.completed ? '继续学习' : r.completed ? '再学一遍' : '开始学习'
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

function switchMode(next: 'library' | 'guide') {
  if (mode.value === next) return
  mode.value = next
  window.scrollTo({ top: 0 })
  if (next === 'guide' && !guideSearched.value && !guideLoading.value) {
    searchVideos()
  }
}

async function searchVideos() {
  if (guideLoading.value) return
  guideLoading.value = true
  guideError.value = ''
  guideActiveIndex.value = 0
  try {
    const res = await api.videos.guide({
      course: guide.course || undefined,
      knowledgePoint: guide.knowledgePoint.trim() || undefined
    })
    guideVideos.value = Array.isArray(res?.videos) ? res.videos : []
    guideQuery.value = res?.query || ''
    guideSearched.value = true
    if (!guideVideos.value.length) {
      guideError.value = 'B 站暂时没有返回可播放的视频，换个知识点再试试。'
    }
  } catch (e: any) {
    guideVideos.value = []
    guideQuery.value = ''
    guideSearched.value = true
    guideError.value = e?.message || '视频检索失败，请稍后重试'
  } finally {
    guideLoading.value = false
  }
}

function pickTopic(topic: string) {
  guide.knowledgePoint = topic
  searchVideos()
}

function openGenerate(prefill?: any) {
  stopPolling()
  genStep.value = 'form'
  genError.value = ''
  task.value = null
  resultResourceId.value = null
  form.type = prefill?.type && typeOptions.some((t) => t.value === prefill.type) ? prefill.type : 'ARTICLE'
  const courseNames = courseOptions.value.map((c: any) => c.name)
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
.mode-switch {
  display: inline-flex; gap: 3px; padding: 4px; margin-bottom: 18px;
  background: #eae5d9; border-radius: 10px;
}
.mode-switch button {
  display: inline-flex; align-items: center; gap: 7px; border: 0; background: transparent;
  padding: 8px 15px; border-radius: 7px; font-size: 13px; color: #5d6c63; font-weight: 500;
  transition: background .15s, color .15s, box-shadow .15s;
}
.mode-switch button:hover { color: var(--ink); }
.mode-switch button.active { background: #fffdf8; color: var(--pine-dark); font-weight: 600; box-shadow: 0 1px 3px rgba(29, 40, 34, .1); }
.mode-count { font-size: 11.5px; font-weight: 600; color: var(--pine); background: var(--pine-soft); border-radius: 5px; padding: 1px 6px; }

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

.res-skeleton { display: flex; flex-direction: column; gap: 16px; }

/* 最新资源：深松绿通栏，与下面列表形成层次 */
.featured-res {
  display: grid; grid-template-columns: minmax(0, 1fr) 220px; gap: 26px;
  background: #1f3a30; color: #f6f0e2; border-radius: 14px; padding: 26px 28px;
  margin-bottom: 18px; border: 1px solid #2d4d41; box-shadow: var(--shadow);
}
.featured-top { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.featured-type {
  display: inline-flex; align-items: center; gap: 5px; font-size: 12px; font-weight: 600;
  color: #f1e8d6; background: rgba(255, 255, 255, .1); border: 1px solid rgba(255, 255, 255, .14);
  border-radius: 6px; padding: 3px 8px;
}
.featured-state { font-size: 12px; color: #dfc08a; }
.featured-res h2 { font-family: var(--font-serif); font-size: 26px; line-height: 1.4; letter-spacing: .3px; }
.featured-res h2 a { color: #fbf6ea; text-decoration: none; }
.featured-res h2 a:hover { color: #f0d8a8; }
.featured-main > p {
  margin-top: 10px; font-size: 13.5px; line-height: 1.8; color: rgba(246, 240, 226, .78);
  max-width: 680px; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden;
}
.featured-meta { display: flex; flex-wrap: wrap; gap: 8px 18px; margin-top: 14px; font-size: 12px; color: rgba(246, 240, 226, .6); }
.featured-meta span { display: inline-flex; align-items: center; gap: 5px; }
.featured-foot { display: flex; align-items: center; gap: 14px; margin-top: 20px; }
.featured-cta {
  display: inline-flex; align-items: center; gap: 6px; padding: 8px 15px; border-radius: 8px;
  background: #ead8bb; color: #20382f; font-size: 13px; font-weight: 600; text-decoration: none;
  transition: background .15s;
}
.featured-cta:hover { background: #f5e8d2; color: #182c25; text-decoration: none; }
.featured-del {
  display: inline-flex; align-items: center; gap: 5px; border: 0; background: transparent;
  color: rgba(246, 240, 226, .55); font-size: 12px; padding: 6px 2px;
}
.featured-del:hover { color: #f3b8aa; }
.featured-side {
  align-self: center; padding-left: 24px; border-left: 1px solid rgba(255, 255, 255, .14);
  display: flex; flex-direction: column; gap: 7px;
}
.featured-side-label { font-size: 11.5px; color: rgba(246, 240, 226, .55); }
.featured-side strong { font-family: var(--font-serif); font-size: 46px; line-height: 1; font-weight: 700; color: #f6f0e2; }
.featured-side strong small { font-size: 17px; font-weight: 500; margin-left: 2px; color: rgba(246, 240, 226, .7); }
.featured-bar { height: 5px; border-radius: 3px; background: rgba(255, 255, 255, .14); overflow: hidden; margin: 3px 0 4px; }
.featured-bar div { height: 100%; background: #dfc08a; border-radius: 3px; }
.featured-side p { font-size: 12px; line-height: 1.7; color: rgba(246, 240, 226, .62); }

/* 资源列表：共用一张“台账”，不是一卡一卡的网格 */
.res-ledger { background: var(--card); border: 1px solid var(--line); border-radius: var(--radius-lg); overflow: hidden; }
.ledger-head {
  display: flex; justify-content: space-between; align-items: center; gap: 12px;
  padding: 11px 20px; font-size: 12px; color: var(--muted); background: #f8f4ec;
  border-bottom: 1px solid var(--line);
}
.ledger-row {
  display: grid; grid-template-columns: 110px minmax(0, 1fr) 188px; gap: 18px;
  padding: 18px 20px; border-bottom: 1px solid #eee8dc; align-items: start;
  transition: background .15s;
}
.ledger-row:last-child { border-bottom: 0; }
.ledger-row:hover { background: #fdfbf5; }
.ledger-type { display: flex; align-items: center; gap: 7px; padding-top: 1px; font-size: 12.5px; font-weight: 600; color: var(--pine-dark); }
.ledger-type svg { flex: 0 0 17px; }
.ledger-type.quiz { color: #85541b; }
.ledger-type.mindmap { color: #385a6e; }
.ledger-type.animation { color: #6f516b; }
.ledger-type.podcast { color: #6a5330; }
.ledger-type.flashcard { color: #45566b; }
.ledger-main { min-width: 0; }
.ledger-title { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
.ledger-title h2 { font-family: var(--font-serif); font-size: 18px; line-height: 1.45; letter-spacing: .2px; }
.ledger-title h2 a { color: #1c2922; }
.ledger-title h2 a:hover { color: var(--pine); text-decoration: none; }
.ledger-desc {
  margin-top: 5px; font-size: 12.5px; line-height: 1.7; color: var(--muted);
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.ledger-meta { display: flex; flex-wrap: wrap; gap: 5px 16px; margin-top: 9px; font-size: 11.5px; color: var(--muted-2); }
.ledger-meta span { display: inline-flex; align-items: center; gap: 4px; min-width: 0; }
.ledger-side { display: flex; flex-direction: column; gap: 7px; }
.ledger-progress { display: flex; align-items: baseline; justify-content: space-between; font-size: 11.5px; color: var(--muted); }
.ledger-progress strong { font-size: 13px; color: var(--pine-dark); font-variant-numeric: tabular-nums; }
.ledger-side .progress { height: 5px; }
.ledger-actions { display: flex; align-items: center; gap: 6px; margin-top: 5px; }
.ledger-actions .btn { flex: 1; justify-content: center; }
.ledger-actions .icon-btn { flex: 0 0 30px; }

.pager { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 18px; }
.pager-btns { display: flex; align-items: center; gap: 9px; }
.pager-info { min-width: 56px; text-align: center; color: var(--muted); }

/* 视频导览 */
.guide-head {
  display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 14px 26px; align-items: end;
  background: var(--card); border: 1px solid var(--line); border-radius: var(--radius-lg);
  padding: 22px 24px; margin-bottom: 16px; box-shadow: var(--shadow-sm);
}
.guide-copy h2 { font-family: var(--font-serif); font-size: 23px; line-height: 1.4; }
.guide-copy p { margin-top: 6px; font-size: 13px; line-height: 1.7; color: var(--muted); max-width: 560px; }
.guide-form { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; justify-content: flex-end; }
.guide-form .select { width: 168px; }
.guide-form .input { width: 236px; }
.guide-topics {
  grid-column: 1 / -1; display: flex; flex-wrap: wrap; align-items: center; gap: 7px;
  padding-top: 12px; border-top: 1px dashed #e6dfd2;
}
.topic-chip {
  border: 1px solid var(--line); background: #fbf9f3; border-radius: 7px; padding: 5px 10px;
  font-size: 12px; color: #506157; transition: border-color .15s, background .15s, color .15s;
}
.topic-chip:hover { border-color: #aac4b4; color: var(--pine-dark); }
.topic-chip.active { border-color: #8fb3a0; background: var(--pine-soft); color: var(--pine-dark); font-weight: 600; }

.guide-loading { display: flex; flex-direction: column; gap: 16px; }
.guide-summary { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-bottom: 10px; font-size: 12.5px; color: var(--muted); }
.guide-query { color: var(--muted-2); }
.guide-layout { display: grid; grid-template-columns: minmax(0, 1fr) 340px; gap: 16px; align-items: start; }
.guide-player-panel { min-width: 0; }
.video-player-wrap { position: relative; width: 100%; aspect-ratio: 16 / 9; background: #101814; border-radius: 12px; overflow: hidden; border: 1px solid #d7e2db; }
.video-player-frame { width: 100%; height: 100%; display: block; border: 0; background: #101814; }
.guide-video-meta { padding: 14px 2px 2px; display: flex; flex-direction: column; gap: 7px; }
.guide-video-meta h3 { font-family: var(--font-serif); font-size: 20px; line-height: 1.45; color: var(--ink); }
.guide-video-meta p { line-height: 1.7; }
.guide-note { display: flex; align-items: flex-start; gap: 6px; margin-top: 12px; font-size: 12px; color: var(--muted); line-height: 1.7; }
.guide-note svg { flex: 0 0 14px; margin-top: 3px; }
.guide-list { padding: 12px; display: flex; flex-direction: column; gap: 9px; max-height: 640px; overflow-y: auto; }
.guide-item {
  display: flex; gap: 10px; align-items: stretch; width: 100%; padding: 8px;
  border: 1px solid #e9e3d7; border-radius: 10px; background: #fcfaf5; text-align: left;
  transition: border-color .15s, background .15s, box-shadow .15s;
}
.guide-item:hover { border-color: #a9c4b4; background: #fffefb; }
.guide-item.active { border-color: #3f8069; background: #f1f8f4; box-shadow: inset 3px 0 0 #3f8069; }
.guide-thumb { position: relative; width: 116px; flex: 0 0 116px; aspect-ratio: 16 / 10; border-radius: 7px; overflow: hidden; background: #e7efe9; display: grid; place-items: center; }
.guide-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.guide-thumb-empty { color: #5f7b6d; display: grid; place-items: center; }
.guide-duration { position: absolute; right: 4px; bottom: 4px; background: rgba(15, 23, 18, .8); color: #fff; font-size: 10.5px; line-height: 1.5; padding: 1px 5px; border-radius: 3px; font-variant-numeric: tabular-nums; }
.guide-item-info { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 5px; padding: 1px 0; }
.guide-item-info strong { font-size: 13px; line-height: 1.5; font-weight: 600; color: #223229; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.guide-item-info small { font-size: 11.5px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

/* 生成弹窗 */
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
  .guide-layout { grid-template-columns: 1fr; }
  .guide-list { max-height: none; }
  .guide-head { grid-template-columns: 1fr; align-items: start; }
  .guide-form { justify-content: flex-start; }
}
@media (max-width: 860px) {
  .featured-res { grid-template-columns: 1fr; gap: 18px; padding: 22px 20px; }
  .featured-side { border-left: 0; border-top: 1px solid rgba(255, 255, 255, .14); padding-left: 0; padding-top: 16px; }
  .featured-side strong { font-size: 36px; }
  .ledger-row { grid-template-columns: 1fr; gap: 10px; padding: 16px; }
  .ledger-type { padding-top: 0; }
  .ledger-side { flex-direction: row; align-items: center; flex-wrap: wrap; gap: 10px; }
  .ledger-progress { display: none; }
  .ledger-side .progress { flex: 1 1 120px; }
  .ledger-actions { margin-top: 0; margin-left: auto; }
  .ledger-actions .btn { flex: 0 0 auto; }
}
@media (max-width: 720px) {
  .res-toolbar { flex-direction: column; align-items: stretch; }
  .search-box { width: 100%; }
  .type-options { grid-template-columns: 1fr; }
  .guide-head { padding: 18px 16px; }
  .guide-form { width: 100%; }
  .guide-form .select { flex: 1 1 100%; width: 100%; }
  .guide-form .input { flex: 1 1 180px; width: auto; }
  .guide-form .btn { flex: 0 0 auto; }
  .featured-res h2 { font-size: 22px; }
}
@media (max-width: 600px) {
  .gen-steps { flex-wrap: wrap; }
  .gen-steps span { flex: 1 0 28%; }
  .guide-item, .guide-item-info { min-width: 0; }
  .guide-thumb { width: 96px; flex-basis: 96px; }
  .ledger-actions { width: 100%; margin-left: 0; }
  .ledger-actions .btn { flex: 1; }
}
</style>
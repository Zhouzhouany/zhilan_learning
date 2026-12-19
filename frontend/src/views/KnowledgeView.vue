<template>
  <div>
    <div class="page-head">
      <div>
        <h1>知识管理</h1>
        <p>把学过的内容连成图谱、整理成笔记，再用闪卡对抗遗忘。</p>
      </div>
      <div class="page-actions">
        <button v-if="activeTab === 'notes'" class="btn btn-primary" type="button" @click="openNoteModal()"><Plus :size="15" /> 新建笔记</button>
        <button v-if="activeTab === 'flashcards'" class="btn btn-primary" type="button" @click="openCardModal"><Plus :size="15" /> 新建闪卡</button>
      </div>
    </div>

    <div class="kn-tabs" role="tablist" aria-label="知识管理栏目">
      <button v-for="t in tabs" :key="t.value" type="button" role="tab" class="kn-tab" :class="{ active: activeTab === t.value }" :aria-selected="activeTab === t.value" @click="switchTab(t.value)">
        <component :is="t.icon" :size="15" /> {{ t.label }}
      </button>
    </div>

    <!-- 知识图谱 -->
    <div v-if="activeTab === 'graph'">
      <div class="panel">
        <div class="panel-head">
          <div><h2>课程知识图谱</h2><p>节点大小与颜色代表掌握度，可滚轮缩放、拖拽查看</p></div>
          <div class="row wrap" style="gap: 8px">
            <select v-model="graphSubject" class="select" style="width: 160px" aria-label="按课程筛选图谱" @change="loadGraph">
              <option value="">全部课程</option>
              <option v-for="s in graphData.subjects" :key="s" :value="s">{{ s }}</option>
            </select>
            <button class="btn btn-secondary btn-sm" type="button" @click="loadGraph"><RefreshCw :size="14" /> 刷新</button>
          </div>
        </div>
        <div class="panel-body">
          <div v-if="graphLoading" class="skeleton" style="height: 480px"></div>
          <EmptyState v-else-if="graphError" title="知识图谱加载失败" :description="graphError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadGraph">重试</button>
          </EmptyState>
          <EmptyState v-else-if="!graphData.nodes.length" title="图谱里还没有节点" description="生成并学完一份学习资源后，系统会自动抽取概念与关系，逐步形成你的课程图谱。" :icon="Network">
            <router-link to="/resources?generate=1" class="btn btn-primary">去生成学习资源</router-link>
          </EmptyState>
          <div v-else class="graph-layout">
            <div class="graph-main">
              <div ref="graphEl" class="graph-canvas"></div>
              <div class="graph-legend">
                <span><i class="dot high"></i>已掌握 ≥70%</span>
                <span><i class="dot mid"></i>学习中 40–69%</span>
                <span><i class="dot low"></i>待加强 &lt;40%</span>
              </div>
            </div>
            <aside class="graph-aside">
              <template v-if="selectedNode">
                <div class="row between">
                  <span class="aside-label">选中节点</span>
                  <button class="icon-btn" type="button" aria-label="关闭节点详情" @click="selectedNode = null"><X :size="15" /></button>
                </div>
                <h3>{{ selectedNode.name }}</h3>
                <div class="row wrap" style="gap: 6px; margin-top: 7px">
                  <span class="tag tag-green">{{ selectedNode.subject }}</span>
                  <span class="tag tag-gray">掌握度 {{ selectedNode.mastery || 0 }}%</span>
                </div>
                <p class="small muted" style="line-height: 1.75; margin-top: 10px">{{ selectedNode.description || '这个知识点还没有补充说明。生成相关资源或完成练习后，掌握度会继续更新。' }}</p>
                <router-link :to="`/resources?generate=1&type=ARTICLE&course=${encodeURIComponent(selectedNode.subject)}&knowledgePoint=${encodeURIComponent(selectedNode.name)}`" class="btn btn-primary btn-sm mt-12" style="width: 100%">
                  <Sparkles :size="14" /> 针对它生成讲义
                </router-link>
              </template>
              <template v-else>
                <div class="aside-label">图谱概览</div>
                <div class="mini-stats">
                  <div><strong>{{ graphData.nodes.length }}</strong><span>知识节点</span></div>
                  <div><strong>{{ graphData.edges.length }}</strong><span>关联关系</span></div>
                  <div><strong>{{ avgMastery }}%</strong><span>平均掌握度</span></div>
                </div>
                <div class="aside-label" style="margin-top: 18px">优先补强</div>
                <div v-if="weakNodes.length" class="weak-list">
                  <div v-for="n in weakNodes" :key="n.id" class="weak-item">
                    <div class="row between"><strong class="clamp-1">{{ n.name }}</strong><span class="tiny muted">{{ n.mastery || 0 }}%</span></div>
                    <div class="progress" style="margin-top: 5px; height: 4px"><div class="progress-bar amber" :style="{ width: `${n.mastery || 0}%` }"></div></div>
                  </div>
                </div>
                <p v-else class="tiny muted">所有节点掌握度都不错，继续保持。</p>
                <p class="tiny muted" style="margin-top: 14px; line-height: 1.7">点击图中任意节点查看概念说明。</p>
              </template>
            </aside>
          </div>
        </div>
      </div>
    </div>

    <!-- 知识树 -->
    <div v-else-if="activeTab === 'tree'">
      <div v-if="treeLoading" class="col" style="gap: 12px">
        <div v-for="i in 2" :key="i" class="skeleton" style="height: 240px"></div>
      </div>
      <div v-else-if="treeError" class="panel card-pad">
        <EmptyState title="知识树加载失败" :description="treeError" :icon="CircleAlert">
          <button class="btn btn-primary" type="button" @click="loadTree">重试</button>
        </EmptyState>
      </div>
      <div v-else-if="!treeGroups.length" class="panel">
        <EmptyState title="还没有知识树" description="图谱中的课程与概念会按先修和包含关系组织成一棵棵树。" :icon="Network">
          <router-link to="/resources?generate=1" class="btn btn-primary">生成学习资源</router-link>
        </EmptyState>
      </div>
      <div v-else class="col" style="gap: 14px">
        <section v-for="g in treeGroups" :key="g.subject" class="panel tree-panel">
          <div class="panel-head">
            <div><h2>{{ g.subject }}</h2><p>{{ g.count }} 个知识点 · 从根概念向下展开</p></div>
            <span class="tag tag-green">课程知识树</span>
          </div>
          <div class="panel-body">
            <div class="tree-forest">
              <KnowledgeTreeNode v-for="root in g.forest" :key="root.node.id" :node="root" :depth="0" />
            </div>
          </div>
        </section>
      </div>
    </div>

    <!-- 笔记 -->
    <div v-else-if="activeTab === 'notes'">
      <div class="notes-toolbar">
        <div class="search-box">
          <Search :size="15" />
          <input v-model.trim="noteSearch" type="search" placeholder="搜索笔记标题、内容或标签" aria-label="搜索笔记" />
        </div>
        <span class="tiny muted">共 {{ filteredNotes.length }} 条笔记</span>
      </div>
      <div v-if="notesLoading" class="notes-grid">
        <div v-for="i in 4" :key="i" class="skeleton" style="height: 170px"></div>
      </div>
      <div v-else-if="notesError" class="panel card-pad">
        <EmptyState title="笔记加载失败" :description="notesError" :icon="CircleAlert">
          <button class="btn btn-primary" type="button" @click="loadNotes">重试</button>
        </EmptyState>
      </div>
      <div v-else-if="!notes.length" class="panel">
        <EmptyState title="还没有学习笔记" description="把容易混淆的概念、代码模板或自己的理解记下来，复习时会更轻松。" :icon="NotebookPen">
          <button class="btn btn-primary" type="button" @click="openNoteModal()"><Plus :size="15" /> 写第一条笔记</button>
        </EmptyState>
      </div>
      <div v-else-if="!filteredNotes.length" class="panel">
        <EmptyState title="没有匹配的笔记" :description="`没有找到包含「${noteSearch}」的笔记，换个关键词试试。`" :icon="Search">
          <button class="btn btn-secondary" type="button" @click="noteSearch = ''">清空搜索</button>
        </EmptyState>
      </div>
      <div v-else class="notes-grid">
        <article v-for="n in filteredNotes" :key="n.id" class="note-card panel">
          <div class="row between" style="gap: 8px; align-items: flex-start">
            <h2>{{ n.title }}</h2>
            <div class="note-actions">
              <button class="icon-btn" type="button" title="编辑笔记" aria-label="编辑笔记" @click="openNoteModal(n)"><Pencil :size="14" /></button>
              <button class="icon-btn" type="button" title="删除笔记" aria-label="删除笔记" @click="removeNote(n)"><Trash2 :size="14" /></button>
            </div>
          </div>
          <p class="note-content">{{ n.content }}</p>
          <div class="note-foot">
            <div class="row wrap" style="gap: 5px">
              <span v-for="tag in splitTags(n.tags)" :key="tag" class="tag tag-green">{{ tag }}</span>
            </div>
            <span class="tiny muted">{{ formatDateTime(n.updatedAt || n.createdAt) }}</span>
          </div>
        </article>
      </div>
    </div>

    <!-- 闪卡 -->
    <div v-else-if="activeTab === 'flashcards'">
      <div class="card-subtabs">
        <div class="seg-tabs">
          <button type="button" class="seg-tab" :class="{ active: cardView === 'review' }" @click="switchCardView('review')">今日复习</button>
          <button type="button" class="seg-tab" :class="{ active: cardView === 'all' }" @click="switchCardView('all')">全部卡片</button>
        </div>
        <button class="btn btn-ghost btn-sm" type="button" @click="cardView === 'review' ? loadDue() : loadAll()"><RefreshCw :size="14" /> 刷新</button>
      </div>

      <template v-if="cardView === 'review'">
        <div v-if="dueLoading" class="skeleton" style="height: 420px"></div>
        <div v-else-if="dueError" class="panel card-pad">
          <EmptyState title="复习队列加载失败" :description="dueError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadDue">重试</button>
          </EmptyState>
        </div>
        <div v-else-if="!dueCards.length" class="panel">
          <EmptyState title="今日闪卡已复习完" description="按间隔重复安排，下一次到期时这里会出现新的复习卡片。你也可以先浏览全部卡片。" :icon="CheckCircle2">
            <button class="btn btn-secondary" type="button" @click="switchCardView('all')">查看全部卡片</button>
            <router-link to="/resources?generate=1&type=FLASHCARD" class="btn btn-primary"><Sparkles :size="15" /> 生成一组闪卡</router-link>
          </EmptyState>
        </div>
        <div v-else-if="currentCard" class="review-stage">
          <div class="review-meta">
            <span>今日队列第 {{ dueIndex + 1 }} / {{ dueCards.length }} 张</span>
            <span v-if="currentCard.knowledgePoint" class="tag tag-green">{{ currentCard.knowledgePoint }}</span>
            <span v-if="currentCard.reviewCount" class="tiny muted">已复习 {{ currentCard.reviewCount }} 次</span>
          </div>
          <div class="review-card" :class="{ revealed }" role="button" tabindex="0" :aria-label="revealed ? '闪卡答案' : '点击显示答案'" @click="revealed = true" @keydown.enter.prevent="revealed = true">
            <Transition name="card-face" mode="out-in">
              <div v-if="!revealed" key="front" class="review-face review-front">
                <span class="review-label">问题</span>
                <strong>{{ currentCard.front }}</strong>
                <span class="review-hint">点击卡片或下方按钮显示答案</span>
              </div>
              <div v-else key="back" class="review-face review-back">
                <span class="review-label">答案</span>
                <p>{{ currentCard.back }}</p>
              </div>
            </Transition>
          </div>
          <div v-if="!revealed" class="review-actions">
            <button class="btn btn-primary" type="button" @click="revealed = true"><Eye :size="15" /> 显示答案</button>
          </div>
          <div v-else class="review-actions">
            <button class="btn btn-secondary review-btn again" type="button" :disabled="cardBusy" @click="reviewCard('AGAIN')"><span>再来一次</span><small>10 分钟后再看</small></button>
            <button class="btn btn-primary review-btn good" type="button" :disabled="cardBusy" @click="reviewCard('GOOD')"><span>一般</span><small>按计划间隔复习</small></button>
            <button class="btn btn-secondary review-btn easy" type="button" :disabled="cardBusy" @click="reviewCard('EASY')"><span>简单</span><small>更久之后再复习</small></button>
          </div>
        </div>
      </template>

      <template v-else>
        <div v-if="allLoading" class="all-cards-grid">
          <div v-for="i in 6" :key="i" class="skeleton" style="height: 160px"></div>
        </div>
        <div v-else-if="allError" class="panel card-pad">
          <EmptyState title="闪卡加载失败" :description="allError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadAll">重试</button>
          </EmptyState>
        </div>
        <div v-else-if="!allCards.length" class="panel">
          <EmptyState title="还没有闪卡" description="新建一张闪卡，或者生成一份「记忆闪卡」资源自动同步进来。" :icon="Layers">
            <button class="btn btn-primary" type="button" @click="openCardModal"><Plus :size="15" /> 新建闪卡</button>
            <router-link to="/resources?generate=1&type=FLASHCARD" class="btn btn-secondary">用 AI 生成一组</router-link>
          </EmptyState>
        </div>
        <div v-else class="all-cards-grid">
          <article v-for="c in allCards" :key="c.id" class="mini-card panel">
            <div class="row between" style="align-items: flex-start; gap: 8px">
              <span v-if="c.knowledgePoint" class="tag tag-green">{{ c.knowledgePoint }}</span>
              <span v-else class="tag tag-gray">闪卡</span>
              <button class="icon-btn" type="button" title="删除闪卡" aria-label="删除闪卡" @click="removeCard(c)"><Trash2 :size="14" /></button>
            </div>
            <div class="mini-q">{{ c.front }}</div>
            <div class="mini-a">{{ c.back }}</div>
            <div class="mini-foot">
              <span>下次复习：{{ formatDateTime(c.nextReviewAt) }}</span>
              <span>已复习 {{ c.reviewCount || 0 }} 次</span>
            </div>
          </article>
        </div>
      </template>
    </div>

    <!-- 笔记编辑弹窗 -->
    <Modal v-model="showNoteModal" :title="editingNoteId ? '编辑笔记' : '新建笔记'" :subtitle="editingNoteId ? '修改后保存，原笔记会被更新。' : '记下自己的理解，比抄原文更有价值。'" :width="620">
      <div class="col" style="gap: 13px">
        <div class="field">
          <label for="note-title">标题</label>
          <input id="note-title" v-model.trim="noteForm.title" class="input" maxlength="200" placeholder="例如：前序与中序遍历还原二叉树" />
        </div>
        <div class="field">
          <label for="note-tags">标签（用逗号分隔，可选）</label>
          <input id="note-tags" v-model.trim="noteForm.tags" class="input" maxlength="200" placeholder="二叉树, 遍历, 易错点" />
        </div>
        <div class="field">
          <label for="note-content">内容</label>
          <textarea id="note-content" v-model="noteForm.content" class="textarea" rows="8" placeholder="写下概念、例子、代码思路或自己的疑问…"></textarea>
        </div>
        <div v-if="noteError" class="form-alert"><CircleAlert :size="15" /> {{ noteError }}</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary" type="button" @click="showNoteModal = false">取消</button>
        <button class="btn btn-primary" type="button" :disabled="savingNote" @click="saveNote">
          <LoaderCircle v-if="savingNote" class="spin" :size="15" /> {{ savingNote ? '正在保存' : (editingNoteId ? '保存修改' : '创建笔记') }}
        </button>
      </template>
    </Modal>

    <!-- 闪卡新建弹窗 -->
    <Modal v-model="showCardModal" title="新建闪卡" subtitle="正面写问题，背面写答案，之后会按间隔重复安排复习。" :width="560">
      <div class="col" style="gap: 13px">
        <div class="field">
          <label for="card-front">正面 · 问题</label>
          <textarea id="card-front" v-model.trim="cardForm.front" class="textarea" rows="3" maxlength="500" placeholder="例如：二叉树中序遍历的非递归写法需要什么数据结构？"></textarea>
        </div>
        <div class="field">
          <label for="card-back">背面 · 答案</label>
          <textarea id="card-back" v-model.trim="cardForm.back" class="textarea" rows="4" maxlength="1000" placeholder="例如：显式栈 + 当前指针 cur，沿左子树一路入栈…"></textarea>
        </div>
        <div class="field">
          <label for="card-kp">所属知识点（可选）</label>
          <input id="card-kp" v-model.trim="cardForm.knowledgePoint" class="input" maxlength="100" placeholder="例如：二叉树遍历" />
        </div>
        <div v-if="cardError" class="form-alert"><CircleAlert :size="15" /> {{ cardError }}</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary" type="button" @click="showCardModal = false">取消</button>
        <button class="btn btn-primary" type="button" :disabled="savingCard" @click="saveCard">
          <LoaderCircle v-if="savingCard" class="spin" :size="15" /> {{ savingCard ? '正在保存' : '创建闪卡' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  CheckCircle2, CircleAlert, Eye, Layers, LoaderCircle, Network, NotebookPen,
  Pencil, Plus, RefreshCw, Search, Sparkles, Trash2, X
} from 'lucide-vue-next'
import Modal from '@/components/Modal.vue'
import EmptyState from '@/components/EmptyState.vue'
import KnowledgeTreeNode from '@/components/KnowledgeTreeNode.vue'
import { api, formatDateTime } from '@/api'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const tabs = [
  { value: 'graph', label: '知识图谱', icon: Network },
  { value: 'tree', label: '知识树', icon: Layers },
  { value: 'notes', label: '笔记', icon: NotebookPen },
  { value: 'flashcards', label: '闪卡', icon: CheckCircle2 }
]
const activeTab = ref<'graph' | 'tree' | 'notes' | 'flashcards'>('graph')

/* ---------- 图谱 ---------- */
const graphEl = ref<HTMLElement | null>(null)
const graphLoading = ref(false)
const graphError = ref('')
const graphSubject = ref('')
const graphData = reactive<any>({ nodes: [], edges: [], subjects: [] })
const selectedNode = ref<any>(null)
let graphChart: any = null
let graphLoaded = false

const avgMastery = computed(() => {
  const nodes = graphData.nodes || []
  if (!nodes.length) return 0
  return Math.round(nodes.reduce((s: number, n: any) => s + (n.mastery || 0), 0) / nodes.length)
})
const weakNodes = computed(() => [...(graphData.nodes || [])].sort((a: any, b: any) => (a.mastery || 0) - (b.mastery || 0)).slice(0, 4))

/* ---------- 知识树 ---------- */
const treeLoading = ref(false)
const treeError = ref('')
const treeGroups = ref<any[]>([])
let treeLoaded = false

/* ---------- 笔记 ---------- */
const notes = ref<any[]>([])
const notesLoading = ref(false)
const notesError = ref('')
const noteSearch = ref('')
const showNoteModal = ref(false)
const editingNoteId = ref<number | null>(null)
const noteError = ref('')
const savingNote = ref(false)
const noteForm = reactive({ title: '', content: '', tags: '' })
let notesLoaded = false

const filteredNotes = computed(() => {
  const q = noteSearch.value.toLowerCase()
  if (!q) return notes.value
  return notes.value.filter((n: any) =>
    [n.title, n.content, n.tags].some((v: any) => String(v || '').toLowerCase().includes(q))
  )
})

/* ---------- 闪卡 ---------- */
const cardView = ref<'review' | 'all'>('review')
const dueCards = ref<any[]>([])
const dueLoading = ref(false)
const dueError = ref('')
const dueIndex = ref(0)
const revealed = ref(false)
const cardBusy = ref(false)
const allCards = ref<any[]>([])
const allLoading = ref(false)
const allError = ref('')
let dueLoaded = false
let allLoaded = false

const currentCard = computed(() => dueCards.value[dueIndex.value] || null)

const showCardModal = ref(false)
const cardError = ref('')
const savingCard = ref(false)
const cardForm = reactive({ front: '', back: '', knowledgePoint: '' })

onMounted(() => {
  const q = String(route.query.tab || '')
  if (['graph', 'tree', 'notes', 'flashcards'].includes(q)) activeTab.value = q as any
  ensureLoaded()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  disposeChart()
})

watch(activeTab, () => {
  ensureLoaded()
})

watch(() => route.query.tab, (tab) => {
  const q = String(tab || '')
  if (['graph', 'tree', 'notes', 'flashcards'].includes(q) && q !== activeTab.value) {
    activeTab.value = q as any
  }
})

function switchTab(tab: 'graph' | 'tree' | 'notes' | 'flashcards') {
  if (activeTab.value === tab) return
  activeTab.value = tab
  router.replace({ path: '/knowledge', query: { tab } })
}

function ensureLoaded() {
  if (activeTab.value === 'graph') {
    if (!graphLoaded) loadGraph()
    else nextTick(() => renderGraph())
  } else if (activeTab.value === 'tree') {
    if (!treeLoaded) loadTree()
  } else if (activeTab.value === 'notes') {
    if (!notesLoaded) loadNotes()
  } else if (activeTab.value === 'flashcards') {
    if (!dueLoaded) loadDue()
    if (!allLoaded) loadAll()
  }
}

/* ---------- 图谱逻辑 ---------- */
function disposeChart() {
  if (graphChart) {
    graphChart.dispose()
    graphChart = null
  }
}
function onResize() {
  graphChart?.resize()
}

function escHtml(v: any) {
  return String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
}

async function loadGraph() {
  graphLoading.value = true
  graphError.value = ''
  selectedNode.value = null
  try {
    const data = await api.knowledge.graph(graphSubject.value || undefined)
    graphData.nodes = data.nodes || []
    graphData.edges = data.edges || []
    graphData.subjects = data.subjects || []
    graphLoaded = true
    graphLoading.value = false
    await nextTick()
    await renderGraph()
  } catch (e: any) {
    graphError.value = e?.message || '加载失败'
    graphLoading.value = false
  }
}

async function renderGraph() {
  disposeChart()
  if (!graphEl.value || !graphData.nodes.length) return
  await nextTick()
  try {
    const echartsModule: any = await import('echarts')
    const echarts = echartsModule.default || echartsModule
    graphChart = echarts.init(graphEl.value)
    const nodeMap = new Map<number, any>()
    graphData.nodes.forEach((n: any) => nodeMap.set(n.id, n))
    const colorFor = (m: number) => m >= 70 ? '#2f6b54' : m >= 40 ? '#c08a45' : '#d9d2c4'
    const data = graphData.nodes.map((n: any) => ({
      id: String(n.id),
      name: n.name,
      raw: n,
      symbolSize: 20 + Math.round((Math.min(100, n.mastery || 0) / 100) * 28) + (n.name.length > 5 ? 8 : 0),
      itemStyle: {
        color: colorFor(n.mastery || 0),
        borderColor: '#fffefb',
        borderWidth: 2,
        shadowBlur: 8,
        shadowColor: 'rgba(35, 54, 44, .16)'
      },
      label: { show: true, position: 'right', fontSize: 11.5, color: '#33443b' }
    }))
    const links = graphData.edges
      .filter((e: any) => nodeMap.has(e.sourceId) && nodeMap.has(e.targetId))
      .map((e: any) => ({
        source: String(e.sourceId),
        target: String(e.targetId),
        relation: e.relation || '相关',
        lineStyle: { color: '#a9b9ae', width: 1.2, curveness: 0.12 }
      }))
    graphChart.setOption({
      tooltip: {
        confine: true,
        formatter: (p: any) => {
          if (p.dataType === 'node') {
            const raw = p.data.raw || {}
            return `<div style="max-width:220px;white-space:normal;line-height:1.6"><b>${escHtml(raw.name)}</b><br/>课程：${escHtml(raw.subject)}<br/>掌握度：${raw.mastery || 0}%<br/>${escHtml(raw.description || '')}</div>`
          }
          return escHtml(p.data?.relation || '')
        }
      },
      series: [{
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        data,
        links,
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: [0, 7],
        edgeLabel: { show: true, formatter: (p: any) => p.data.relation || '', fontSize: 10, color: '#86968c' },
        emphasis: { focus: 'adjacency', lineStyle: { width: 2, color: '#5f8b74' } },
        force: { repulsion: 360, edgeLength: [100, 180], gravity: 0.09, friction: 0.3 },
        labelLayout: { hideOverlap: true }
      }]
    })
    graphChart.off('click')
    graphChart.on('click', (params: any) => {
      if (params.dataType === 'node' && params.data?.raw) {
        selectedNode.value = params.data.raw
      }
    })
  } catch (e: any) {
    graphError.value = '图谱渲染失败：' + (e?.message || 'ECharts 初始化异常')
  }
}

/* ---------- 知识树逻辑 ---------- */
function buildForest(nodes: any[], edges: any[]) {
  const nodeMap = new Map<number, any>()
  nodes.forEach((n: any) => nodeMap.set(n.id, n))
  const childrenOf = new Map<number, any[]>()
  nodes.forEach((n: any) => childrenOf.set(n.id, []))
  const childIds = new Set<number>()
  ;(edges || []).forEach((e: any) => {
    if (nodeMap.has(e.sourceId) && nodeMap.has(e.targetId) && e.sourceId !== e.targetId) {
      childrenOf.get(e.sourceId)!.push(nodeMap.get(e.targetId))
      childIds.add(e.targetId)
    }
  })
  const used = new Set<number>()
  const build = (n: any, visited: Set<number>): any => {
    if (visited.has(n.id)) return null
    visited.add(n.id)
    used.add(n.id)
    const children: any[] = []
    for (const c of childrenOf.get(n.id) || []) {
      const built = build(c, visited)
      if (built) children.push(built)
    }
    return { node: n, children }
  }
  const forest: any[] = []
  const visited = new Set<number>()
  const roots = nodes.filter((n: any) => !childIds.has(n.id)).sort((a: any, b: any) => (b.mastery || 0) - (a.mastery || 0))
  for (const r of roots) {
    const t = build(r, visited)
    if (t) forest.push(t)
  }
  for (const n of nodes) {
    if (!used.has(n.id)) {
      const t = build(n, visited)
      if (t) forest.push(t)
    }
  }
  return forest
}

async function loadTree() {
  treeLoading.value = true
  treeError.value = ''
  try {
    const groups = await api.knowledge.tree()
    treeGroups.value = (groups || []).map((g: any) => ({
      subject: g.subject,
      count: (g.nodes || []).length,
      forest: buildForest(g.nodes || [], g.edges || [])
    }))
    treeLoaded = true
  } catch (e: any) {
    treeError.value = e?.message || '加载失败'
  } finally {
    treeLoading.value = false
  }
}

/* ---------- 笔记逻辑 ---------- */
async function loadNotes() {
  notesLoading.value = true
  notesError.value = ''
  try {
    notes.value = await api.knowledge.notes()
    notesLoaded = true
  } catch (e: any) {
    notesError.value = e?.message || '加载失败'
  } finally {
    notesLoading.value = false
  }
}

function splitTags(tags?: string) {
  if (!tags) return []
  return tags.split(/[,，\s]+/).map((s) => s.trim()).filter(Boolean).slice(0, 6)
}

function openNoteModal(note?: any) {
  noteError.value = ''
  if (note) {
    editingNoteId.value = note.id
    noteForm.title = note.title || ''
    noteForm.content = note.content || ''
    noteForm.tags = note.tags || ''
  } else {
    editingNoteId.value = null
    noteForm.title = ''
    noteForm.content = ''
    noteForm.tags = ''
  }
  showNoteModal.value = true
}

async function saveNote() {
  noteError.value = ''
  if (!noteForm.title) return (noteError.value = '请输入笔记标题')
  if (!noteForm.content.trim()) return (noteError.value = '请输入笔记内容')
  savingNote.value = true
  try {
    const payload = { title: noteForm.title, content: noteForm.content, tags: noteForm.tags || null }
    if (editingNoteId.value) {
      const updated = await api.knowledge.updateNote(editingNoteId.value, payload)
      const idx = notes.value.findIndex((n: any) => n.id === editingNoteId.value)
      if (idx >= 0) notes.value[idx] = updated
      ui.success('笔记已更新')
    } else {
      const created = await api.knowledge.createNote(payload)
      notes.value.unshift(created)
      ui.success('笔记已创建')
    }
    showNoteModal.value = false
  } catch (e: any) {
    noteError.value = e?.message || '保存失败'
  } finally {
    savingNote.value = false
  }
}

async function removeNote(n: any) {
  if (!window.confirm(`确定删除笔记「${n.title}」吗？`)) return
  try {
    await api.knowledge.deleteNote(n.id)
    notes.value = notes.value.filter((x: any) => x.id !== n.id)
    ui.success('笔记已删除')
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}

/* ---------- 闪卡逻辑 ---------- */
async function loadDue() {
  dueLoading.value = true
  dueError.value = ''
  try {
    dueCards.value = await api.knowledge.flashcards(true)
    dueIndex.value = 0
    revealed.value = false
    dueLoaded = true
  } catch (e: any) {
    dueError.value = e?.message || '加载失败'
  } finally {
    dueLoading.value = false
  }
}

async function loadAll() {
  allLoading.value = true
  allError.value = ''
  try {
    allCards.value = await api.knowledge.flashcards(false)
    allLoaded = true
  } catch (e: any) {
    allError.value = e?.message || '加载失败'
  } finally {
    allLoading.value = false
  }
}

function switchCardView(view: 'review' | 'all') {
  cardView.value = view
  if (view === 'review' && !dueLoaded) loadDue()
  if (view === 'all' && !allLoaded) loadAll()
}

async function reviewCard(result: 'AGAIN' | 'GOOD' | 'EASY') {
  const card = currentCard.value
  if (!card || cardBusy.value) return
  cardBusy.value = true
  try {
    const updated = await api.knowledge.reviewFlashcard(card.id, result)
    if (result === 'AGAIN') {
      dueCards.value.splice(dueIndex.value, 1)
      dueCards.value.push(updated)
    } else {
      dueCards.value.splice(dueIndex.value, 1)
    }
    if (dueIndex.value >= dueCards.value.length) dueIndex.value = 0
    revealed.value = false
    allLoaded = false
    const label = result === 'AGAIN' ? '再来一次' : result === 'GOOD' ? '一般' : '简单'
    ui.success(`${label}，下次复习：${formatDateTime(updated.nextReviewAt)}`)
  } catch (e: any) {
    ui.error(e?.message || '复习结果保存失败')
  } finally {
    cardBusy.value = false
  }
}

function openCardModal() {
  cardError.value = ''
  cardForm.front = ''
  cardForm.back = ''
  cardForm.knowledgePoint = ''
  showCardModal.value = true
}

async function saveCard() {
  cardError.value = ''
  if (!cardForm.front) return (cardError.value = '请输入卡片正面问题')
  if (!cardForm.back) return (cardError.value = '请输入卡片背面答案')
  savingCard.value = true
  try {
    await api.knowledge.createFlashcard({
      front: cardForm.front,
      back: cardForm.back,
      knowledgePoint: cardForm.knowledgePoint || null
    })
    showCardModal.value = false
    ui.success('闪卡已创建，已加入复习队列')
    dueLoaded = false
    allLoaded = false
    if (cardView.value === 'review') await loadDue()
    else await loadAll()
  } catch (e: any) {
    cardError.value = e?.message || '创建失败'
  } finally {
    savingCard.value = false
  }
}

async function removeCard(c: any) {
  if (!window.confirm('确定删除这张闪卡吗？')) return
  try {
    await api.knowledge.deleteFlashcard(c.id)
    allCards.value = allCards.value.filter((x: any) => x.id !== c.id)
    dueCards.value = dueCards.value.filter((x: any) => x.id !== c.id)
    if (dueIndex.value >= dueCards.value.length) dueIndex.value = 0
    ui.success('闪卡已删除')
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}
</script>

<style scoped>
.kn-tabs { display: flex; gap: 2px; border-bottom: 1px solid var(--line); margin-bottom: 16px; overflow-x: auto; }
.kn-tab {
  display: inline-flex; align-items: center; gap: 6px; border: 0; background: transparent;
  padding: 9px 14px 10px; font-size: 13.5px; color: var(--muted); border-bottom: 2px solid transparent;
  margin-bottom: -1px; white-space: nowrap; transition: color .15s, border-color .15s;
}
.kn-tab:hover { color: var(--ink); }
.kn-tab.active { color: var(--pine-dark); font-weight: 600; border-bottom-color: var(--pine); }

.graph-layout { display: grid; grid-template-columns: minmax(0, 1fr) 252px; gap: 14px; align-items: stretch; }
.graph-main { min-width: 0; }
.graph-canvas { width: 100%; height: 480px; border: 1px solid #ece6da; border-radius: 10px; background: #fcfbf7; overflow: hidden; }
.graph-legend { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; font-size: 11.5px; color: var(--muted); margin-top: 10px; }
.graph-legend span { display: inline-flex; align-items: center; gap: 5px; }
.dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.dot.high { background: #2f6b54; }
.dot.mid { background: #c08a45; }
.dot.low { background: #d9d2c4; }
.graph-aside { border: 1px solid #ece6da; border-radius: 10px; padding: 14px 15px; background: #fcfaf5; min-width: 0; }
.aside-label { font-size: 11.5px; color: var(--muted-2); letter-spacing: .4px; }
.graph-aside h3 { font-family: var(--font-serif); font-size: 19px; margin-top: 6px; line-height: 1.4; }
.mini-stats { display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; margin-top: 10px; }
.mini-stats div { background: #fffefb; border: 1px solid #ece6da; border-radius: 8px; padding: 8px 6px; text-align: center; }
.mini-stats strong { display: block; font-size: 16px; color: var(--pine-dark); }
.mini-stats span { font-size: 10.5px; color: var(--muted-2); }
.weak-list { display: flex; flex-direction: column; gap: 10px; margin-top: 10px; }
.weak-item strong { font-size: 12.5px; font-weight: 600; color: #33443b; }

.tree-panel .panel-body { padding-top: 14px; }
.tree-forest { display: flex; flex-direction: column; gap: 12px; }

.notes-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.search-box { display: flex; align-items: center; gap: 7px; height: 36px; width: 290px; max-width: 100%; padding: 0 10px; border: 1px solid var(--line-strong); border-radius: 8px; background: #fffefb; }
.search-box:focus-within { border-color: var(--pine); box-shadow: 0 0 0 3px rgba(36, 91, 73, .1); }
.search-box svg { color: #8b978f; flex: 0 0 15px; }
.search-box input { flex: 1; min-width: 0; border: 0; outline: none; background: transparent; font-size: 13px; }
.notes-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.note-card { padding: 16px 17px; display: flex; flex-direction: column; }
.note-card h2 { font-family: var(--font-serif); font-size: 18px; line-height: 1.45; }
.note-actions { display: flex; gap: 2px; flex: 0 0 auto; }
.note-content { font-size: 13px; line-height: 1.8; color: #47574e; margin-top: 9px; white-space: pre-wrap; display: -webkit-box; -webkit-line-clamp: 5; -webkit-box-orient: vertical; overflow: hidden; min-height: 76px; }
.note-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; flex-wrap: wrap; margin-top: 12px; padding-top: 10px; border-top: 1px solid #f0ebe1; }

.card-subtabs { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.seg-tabs { display: inline-flex; background: #efeadf; border-radius: 8px; padding: 3px; gap: 2px; }
.seg-tab { border: 0; background: transparent; padding: 6px 14px; border-radius: 6px; font-size: 12.5px; color: #64736b; }
.seg-tab.active { background: #fffefb; color: var(--pine-dark); font-weight: 600; box-shadow: 0 1px 3px rgba(40, 55, 46, .1); }
.review-stage { max-width: 680px; margin: 0 auto; }
.review-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 9px; font-size: 12.5px; color: var(--muted); margin-bottom: 12px; }
.review-card { perspective: 1400px; height: 310px; cursor: pointer; outline: none; position: relative; }
.review-card:focus-visible { box-shadow: 0 0 0 3px rgba(36, 91, 73, .25); border-radius: 16px; }
.review-face { position: absolute; inset: 0; border-radius: 16px; padding: 26px 28px; display: flex; flex-direction: column; box-shadow: var(--shadow); overflow: auto; }
.review-front { background: #fffefb; border: 1px solid #e4ddd0; }
.review-back { background: #edf5f0; border: 1px solid #c9dfd2; }
.card-face-enter-active, .card-face-leave-active { transition: transform .2s ease, opacity .2s ease; }
.card-face-enter-from { transform: rotateY(-70deg); opacity: .3; }
.card-face-leave-to { transform: rotateY(70deg); opacity: .3; }
.review-label { font-size: 11.5px; color: var(--muted-2); letter-spacing: 1px; margin-bottom: 16px; }
.review-front strong { font-family: var(--font-serif); font-size: clamp(21px, 2.6vw, 27px); line-height: 1.55; color: #1c2b23; font-weight: 600; }
.review-back p { font-size: 15.5px; line-height: 1.9; color: #2c4034; white-space: pre-wrap; }
.review-hint { margin-top: auto; padding-top: 16px; font-size: 12px; color: #99a69e; }
.review-actions { display: flex; justify-content: center; gap: 10px; margin-top: 16px; flex-wrap: wrap; }
.review-btn { flex-direction: column; gap: 1px; min-width: 140px; height: auto; padding: 9px 16px; }
.review-btn span { font-size: 13.5px; font-weight: 600; }
.review-btn small { font-size: 10.5px; opacity: .78; font-weight: 400; }
.all-cards-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.mini-card { padding: 13px 14px; display: flex; flex-direction: column; }
.mini-q { font-size: 13.5px; font-weight: 600; line-height: 1.6; color: #223129; margin-top: 9px; }
.mini-a { font-size: 12.5px; line-height: 1.7; color: #526158; margin-top: 6px; flex: 1; white-space: pre-wrap; display: -webkit-box; -webkit-line-clamp: 4; -webkit-box-orient: vertical; overflow: hidden; }
.mini-foot { display: flex; flex-direction: column; gap: 2px; font-size: 11px; color: var(--muted-2); margin-top: 10px; padding-top: 8px; border-top: 1px solid #f0ebe1; }

.form-alert { display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px; border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0; color: #8d3529; font-size: 12.5px; }
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }

@media (max-width: 960px) {
  .graph-layout { grid-template-columns: 1fr; }
  .graph-canvas { height: 400px; }
  .all-cards-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 680px) {
  .notes-grid { grid-template-columns: 1fr; }
  .all-cards-grid { grid-template-columns: 1fr; }
  .review-card { height: 280px; }
  .review-face { padding: 20px 18px; }
  .review-btn { min-width: 104px; flex: 1; }
}
</style>
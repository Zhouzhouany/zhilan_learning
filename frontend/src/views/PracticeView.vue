<template>
  <div>
    <div class="page-head">
      <div>
        <h1>练习与错题</h1>
        <p>错题不是负担，而是下一次得分最确定的地方。</p>
      </div>
      <div class="page-actions">
        <router-link to="/resources?generate=1&type=QUIZ" class="btn btn-primary"><ListChecks :size="15" /> 生成一份新练习</router-link>
      </div>
    </div>

    <div class="stat-grid wrong-stats">
      <div class="stat-card">
        <div class="label"><NotebookPen :size="14" /> 待复盘错题</div>
        <div class="value">{{ pendingCount }}<small>道</small></div>
        <div class="hint">标记掌握后会移入已掌握</div>
      </div>
      <div class="stat-card">
        <div class="label"><CheckCircle2 :size="14" /> 已掌握</div>
        <div class="value">{{ masteredCount }}<small>道</small></div>
        <div class="hint">共记录 {{ allItems.length }} 道错题</div>
      </div>
      <div class="stat-card">
        <div class="label"><Target :size="14" /> 涉及知识点</div>
        <div class="value">{{ knowledgeCount }}<small>个</small></div>
        <div class="hint">优先复盘高频出错的知识点</div>
      </div>
    </div>

    <div class="filter-row">
      <div class="seg-tabs" role="tablist" aria-label="错题筛选">
        <button v-for="f in filters" :key="f.value" type="button" role="tab" :aria-selected="filter === f.value" class="seg-tab" :class="{ active: filter === f.value }" @click="changeFilter(f.value)">
          {{ f.label }} <span>{{ f.count }}</span>
        </button>
      </div>
      <span v-if="filtered.length" class="tiny muted">按最近出错时间排序，共 {{ filtered.length }} 道</span>
    </div>

    <div v-if="loading" class="col" style="gap: 12px">
      <div v-for="i in 3" :key="i" class="skeleton" style="height: 190px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="错题加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" type="button" @click="load"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <div v-else-if="!allItems.length" class="panel">
      <EmptyState title="错题本还是空的" description="做错题并提交练习后，题目会自动归档到这里，方便你集中复盘。" :icon="NotebookPen">
        <router-link to="/resources?generate=1&type=QUIZ" class="btn btn-primary"><ListChecks :size="15" /> 生成一份分层练习</router-link>
      </EmptyState>
    </div>
    <div v-else-if="!filtered.length" class="panel">
      <EmptyState :title="filter === 'pending' ? '没有待复盘的错题' : '还没有标记为已掌握的错题'" :description="filter === 'pending' ? '当前错题都已掌握，可以生成新练习检验一下。' : '复盘后点击「标记已掌握」，题目会出现在这里。'" :icon="CheckCircle2">
        <button class="btn btn-secondary" type="button" @click="changeFilter('all')">查看全部错题</button>
      </EmptyState>
    </div>
    <template v-else>
      <div class="col" style="gap: 12px">
        <article v-for="(w, idx) in paged" :key="w.id" class="panel wrong-card" :class="{ mastered: w.mastered }">
          <div class="wrong-head">
            <div class="row wrap" style="gap: 6px">
              <span class="wrong-no">{{ (page - 1) * pageSize + idx + 1 }}</span>
              <span class="tag tag-gray">{{ quizTypeLabel(w.type) }}</span>
              <span class="tag" :class="w.difficulty === 'HARD' ? 'tag-red' : w.difficulty === 'EASY' ? 'tag-green' : 'tag-amber'">{{ difficultyLabel(w.difficulty) }}</span>
              <span v-if="w.knowledgePoint" class="tag tag-green">{{ w.knowledgePoint }}</span>
            </div>
            <span class="tag" :class="w.mastered ? 'tag-green' : 'tag-amber'">{{ w.mastered ? '已掌握' : '待复盘' }}</span>
          </div>
          <h2 class="wrong-stem">{{ w.stem }}</h2>
          <div v-if="w.options?.length && w.type === 'SINGLE'" class="wrong-options">
            <div v-for="(opt, oi) in w.options" :key="oi" class="w-option" :class="{ right: optionValue(opt, oi) === normalizeChoice(w.answer), wrong: optionValue(opt, oi) === normalizeChoice(w.wrongAnswer) && normalizeChoice(w.wrongAnswer) !== normalizeChoice(w.answer) }">
              <span class="option-key">{{ optionValue(opt, oi) }}</span>
              <span>{{ optionText(opt, oi) }}</span>
            </div>
          </div>
          <div class="answer-grid">
            <div class="ans-your"><span class="tiny muted">你的答案</span><strong>{{ displayAnswer(w.wrongAnswer, w.type) || '未作答' }}</strong></div>
            <div class="ans-right"><span class="tiny muted">正确答案</span><strong>{{ displayAnswer(w.answer, w.type) }}</strong></div>
          </div>
          <div v-if="w.analysis" class="wrong-analysis">
            <div class="tiny muted" style="margin-bottom: 4px">参考解析</div>
            <div class="md-body" v-html="renderMarkdown(w.analysis)"></div>
          </div>
          <div v-if="expanded[w.id]" class="ai-explain">
            <div class="ai-explain-head">
              <span class="row" style="gap: 6px"><Sparkles :size="14" /> AI 老师逐题讲解</span>
              <button class="btn btn-ghost btn-sm" type="button" @click="expanded[w.id] = false">收起</button>
            </div>
            <div v-if="explainingId === w.id" class="explain-loading"><LoaderCircle class="spin" :size="15" /> 正在分析错因与正确思路…</div>
            <div v-else class="md-body" v-html="renderMarkdown(explanations[w.id] || '')"></div>
          </div>
          <div class="wrong-foot">
            <div class="wrong-meta">
              <span v-if="w.reviewCount">已复盘 {{ w.reviewCount }} 次</span>
              <span>来自 {{ formatDate(w.createdAt) }} 的练习</span>
              <router-link v-if="w.resourceId" :to="`/resources/${w.resourceId}`" class="res-link">查看原练习</router-link>
            </div>
            <div class="row wrap" style="gap: 7px">
              <button v-if="!expanded[w.id]" class="btn btn-secondary btn-sm" type="button" :disabled="explainingId === w.id" @click="explain(w)">
                <LoaderCircle v-if="explainingId === w.id" class="spin" :size="14" />
                <Sparkles v-else :size="14" />
                {{ explainingId === w.id ? '讲解生成中' : 'AI 讲解这道题' }}
              </button>
              <button v-if="expanded[w.id] && !explanations[w.id]" class="btn btn-secondary btn-sm" type="button" :disabled="explainingId === w.id" @click="explain(w)">
                <Sparkles :size="14" /> 重新生成讲解
              </button>
              <button class="btn btn-sm" :class="w.mastered ? 'btn-ghost' : 'btn-primary'" type="button" :disabled="reviewingId === w.id" @click="toggleMastered(w)">
                <LoaderCircle v-if="reviewingId === w.id" class="spin" :size="14" />
                <Check v-else :size="14" />
                {{ w.mastered ? '重新加入待复盘' : '标记已掌握' }}
              </button>
            </div>
          </div>
        </article>
      </div>

      <div v-if="totalPages > 1" class="pager">
        <span class="small muted">待复盘 {{ pendingCount }} 道 · 已掌握 {{ masteredCount }} 道</span>
        <div class="pager-btns">
          <button class="btn btn-secondary btn-sm" type="button" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
          <span class="small muted pager-info">{{ page }} / {{ totalPages }}</span>
          <button class="btn btn-secondary btn-sm" type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">下一页</button>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Check, CheckCircle2, CircleAlert, ListChecks, LoaderCircle, NotebookPen,
  RefreshCw, Sparkles, Target
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate } from '@/api'
import { renderMarkdown } from '@/utils/markdown'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const loading = ref(true)
const error = ref('')
const allItems = ref<any[]>([])
const filter = ref<'all' | 'pending' | 'mastered'>('all')
const page = ref(1)
const pageSize = 6

const expanded = reactive<Record<number, boolean>>({})
const explanations = reactive<Record<number, string>>({})
const explainingId = ref<number | null>(null)
const reviewingId = ref<number | null>(null)

const pendingCount = computed(() => allItems.value.filter((w) => !w.mastered).length)
const masteredCount = computed(() => allItems.value.filter((w) => w.mastered).length)
const knowledgeCount = computed(() => new Set(allItems.value.map((w) => w.knowledgePoint).filter(Boolean)).size)

const filters = computed(() => [
  { value: 'all' as const, label: '全部', count: allItems.value.length },
  { value: 'pending' as const, label: '待复盘', count: pendingCount.value },
  { value: 'mastered' as const, label: '已掌握', count: masteredCount.value }
])

const filtered = computed(() => {
  if (filter.value === 'pending') return allItems.value.filter((w) => !w.mastered)
  if (filter.value === 'mastered') return allItems.value.filter((w) => w.mastered)
  return allItems.value
})
const totalPages = computed(() => Math.max(1, Math.ceil(filtered.value.length / pageSize)))
const paged = computed(() => filtered.value.slice((page.value - 1) * pageSize, page.value * pageSize))

onMounted(() => {
  const tab = route.query.tab
  if (tab === 'mastered') filter.value = 'mastered'
  else if (tab === 'pending') filter.value = 'pending'
  else filter.value = 'all'
  load()
})

watch(filter, () => { page.value = 1 })

async function load() {
  loading.value = true
  error.value = ''
  try {
    allItems.value = await api.quiz.wrongList()
    if (page.value > totalPages.value) page.value = 1
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function changeFilter(v: 'all' | 'pending' | 'mastered') {
  filter.value = v
}

function goPage(p: number) {
  page.value = Math.min(totalPages.value, Math.max(1, p))
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function quizTypeLabel(type: string) {
  return ({ SINGLE: '单选题', TRUE_FALSE: '判断题', SHORT: '简答题' } as any)[type] || type
}
function difficultyLabel(d: string) {
  return ({ EASY: '基础', MEDIUM: '进阶', HARD: '挑战' } as any)[d] || d || '进阶'
}
function optionValue(opt: any, idx: number) {
  const text = String(opt ?? '').trim()
  const m = text.match(/^([A-Ha-h])(?:[.、):：\s]|$)/)
  return m ? m[1].toUpperCase() : String.fromCharCode(65 + idx)
}
function optionText(opt: any, idx: number) {
  const text = String(opt ?? '').trim()
  return text.replace(/^[A-Ha-h][.、):：]\s*/, '') || text || `选项 ${String.fromCharCode(65 + idx)}`
}
function normalizeChoice(v?: string) {
  const s = String(v || '').trim().toUpperCase()
  if (s.length > 1 && /^[A-H][.、):：\s]/.test(s)) return s.charAt(0)
  if (s === '正确' || s === '对') return 'T'
  if (s === '错误' || s === '错') return 'F'
  return s
}
function displayAnswer(v: string | undefined, type: string) {
  if (!v) return ''
  if (type === 'TRUE_FALSE') {
    const n = normalizeChoice(v)
    return n === 'T' ? '正确' : n === 'F' ? '错误' : v
  }
  return v
}

async function explain(w: any) {
  if (explainingId.value) return
  expanded[w.id] = true
  explainingId.value = w.id
  try {
    const text = await api.quiz.explainWrong(w.id)
    explanations[w.id] = text || '暂时没有得到讲解内容，请稍后重试。'
  } catch (e: any) {
    expanded[w.id] = false
    ui.error(e?.message || '讲解生成失败，请稍后重试')
  } finally {
    explainingId.value = null
  }
}

async function toggleMastered(w: any) {
  if (reviewingId.value) return
  reviewingId.value = w.id
  const next = !w.mastered
  try {
    await api.quiz.reviewWrong(w.id, next)
    w.mastered = next
    w.reviewCount = (w.reviewCount || 0) + 1
    ui.success(next ? '已标记为掌握，移到「已掌握」' : '已重新加入待复盘')
    if (filter.value === 'pending' && next) {
      // 当前列表会少一条，修正页码
      if (page.value > totalPages.value) page.value = totalPages.value
    }
  } catch (e: any) {
    ui.error(e?.message || '操作失败')
  } finally {
    reviewingId.value = null
  }
}
</script>

<style scoped>
.wrong-stats { margin-bottom: 16px; }
.filter-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.seg-tabs { display: inline-flex; background: #efeadf; border-radius: 8px; padding: 3px; gap: 2px; }
.seg-tab { border: 0; background: transparent; padding: 6px 13px; border-radius: 6px; font-size: 12.5px; color: #64736b; display: inline-flex; align-items: center; gap: 5px; }
.seg-tab span { font-size: 11px; opacity: .75; }
.seg-tab.active { background: #fffefb; color: var(--pine-dark); font-weight: 600; box-shadow: 0 1px 3px rgba(40, 55, 46, .1); }
.wrong-card { padding: 18px 20px; }
.wrong-card.mastered { opacity: .86; }
.wrong-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 10px; flex-wrap: wrap; }
.wrong-no { width: 23px; height: 23px; border-radius: 6px; background: #234f3f; color: #fff; display: grid; place-items: center; font-size: 12px; font-weight: 700; }
.wrong-stem { font-size: 15.5px; font-weight: 600; line-height: 1.7; color: #1d2b24; }
.wrong-options { display: flex; flex-direction: column; gap: 6px; margin-top: 11px; }
.w-option { display: flex; align-items: center; gap: 9px; padding: 8px 10px; border-radius: 7px; font-size: 13px; color: #46564d; border: 1px solid transparent; }
.w-option.right { background: #eaf5ee; border-color: #b9d9c6; color: #1f5a43; font-weight: 600; }
.w-option.wrong { background: #fbebe7; border-color: #eac3ba; color: #8d3529; }
.option-key { width: 22px; height: 22px; flex: 0 0 22px; border-radius: 50%; background: #fff; border: 1px solid #dcd5c6; display: grid; place-items: center; font-size: 11px; font-weight: 700; color: #5b6b61; }
.answer-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 12px; }
.answer-grid > div { border: 1px solid #ece5d8; border-radius: 8px; padding: 9px 11px; display: flex; flex-direction: column; gap: 3px; background: #faf7f0; }
.answer-grid strong { font-size: 13.5px; line-height: 1.6; }
.ans-your strong { color: var(--red); }
.ans-right strong { color: var(--pine-dark); }
.wrong-analysis { margin-top: 11px; padding: 11px 13px; border-radius: 8px; background: #f7f5ef; border: 1px solid #ece6da; }
.ai-explain { margin-top: 12px; padding: 13px 14px; border-radius: 10px; background: #eef5f1; border: 1px solid #cfe1d6; }
.ai-explain-head { display: flex; align-items: center; justify-content: space-between; font-size: 12.5px; font-weight: 700; color: var(--pine-dark); margin-bottom: 8px; }
.explain-loading { display: flex; align-items: center; gap: 7px; font-size: 12.5px; color: #577065; padding: 6px 0; }
.wrong-foot { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-top: 14px; padding-top: 12px; border-top: 1px solid #f0ebe1; }
.wrong-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; font-size: 11.5px; color: var(--muted-2); }
.res-link { color: var(--pine-dark); font-weight: 600; }
:deep(.md-body) { font-size: 13px; line-height: 1.78; color: #33443b; }
:deep(.md-body p) { margin: 0 0 8px; }
:deep(.md-body ul), :deep(.md-body ol) { margin: 4px 0 9px; padding-left: 20px; }
:deep(.md-body ul) { list-style: disc; }
:deep(.md-body ol) { list-style: decimal; }
:deep(.md-body li) { margin-bottom: 3px; }
:deep(.md-body code) { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; background: #e9e3d6; padding: 1px 4px; border-radius: 4px; }
:deep(.md-body .md-code) { margin: 8px 0; border-radius: 8px; overflow: hidden; background: #1f2b26; }
:deep(.md-body .md-code pre) { margin: 0; padding: 10px 12px; overflow-x: auto; }
:deep(.md-body .md-code code) { background: transparent; color: #dce8e1; padding: 0; }
:deep(.md-body strong) { color: #1c2b23; }
.pager { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 16px; }
.pager-btns { display: flex; align-items: center; gap: 9px; }
.pager-info { min-width: 48px; text-align: center; }
@media (max-width: 600px) {
  .answer-grid { grid-template-columns: 1fr; }
  .wrong-card { padding: 15px 14px; }
}
</style>
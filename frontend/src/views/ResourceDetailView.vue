<template>
  <div>
    <div class="crumbs">
      <router-link to="/resources">资源库</router-link><ChevronRight :size="13" /><span>资源学习</span>
    </div>

    <div v-if="loading" class="grid" style="gap: 14px">
      <div class="skeleton" style="height: 150px"></div>
      <div class="skeleton" style="height: 420px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="资源无法打开" :description="error" :icon="CircleAlert">
        <router-link to="/resources" class="btn btn-primary">返回资源库</router-link>
      </EmptyState>
    </div>
    <template v-else-if="detail">
      <div class="res-head panel">
        <div class="row wrap" style="gap: 7px; margin-bottom: 10px">
          <span class="res-type-badge" :class="detail.type.toLowerCase()"><component :is="typeIcon(detail.type)" :size="13" /> {{ resourceTypeLabels[detail.type] || detail.type }}</span>
          <span class="tag tag-gray">{{ detail.course }}</span>
          <span v-if="detail.knowledgePoint" class="tag tag-green">{{ detail.knowledgePoint }}</span>
          <span v-if="detail.completed" class="tag tag-green">已学完</span>
        </div>
        <h1>{{ detail.title }}</h1>
        <p class="res-summary">{{ detail.summary }}</p>
        <div class="res-head-foot">
          <div class="head-meta">
            <span><CalendarDays :size="14" /> {{ formatDate(detail.createdAt) }} 创建</span>
            <span><Clock3 :size="14" /> 本次已学习 {{ formatElapsed(elapsed) }}</span>
            <span v-if="detail.type === 'QUIZ' && detail.questions?.length"><ListChecks :size="14" /> 共 {{ detail.questions.length }} 题</span>
          </div>
          <div class="page-actions">
            <button class="btn btn-secondary btn-sm" type="button" @click="askAssistant"><MessageSquareText :size="14" /> 问 AI 助手</button>
            <button class="btn btn-danger btn-sm" type="button" @click="removeResource"><Trash2 :size="14" /> 删除</button>
          </div>
        </div>
      </div>

      <!-- 图文讲义 -->
      <div v-if="detail.type === 'ARTICLE'" class="article-layout mt-16">
        <article class="panel article-main">
          <div class="md-body article-body" v-html="renderMarkdown(articleText)"></div>
          <div v-if="!articleText" class="empty" style="padding: 30px">讲义正文为空，请返回资源库重新生成。</div>
        </article>
        <aside class="article-aside">
          <div v-if="outline.length" class="panel card-pad-sm">
            <div class="aside-title">内容提纲</div>
            <ol class="outline-list">
              <li v-for="(o, i) in outline" :key="i">{{ o }}</li>
            </ol>
          </div>
          <div v-if="takeaways.length" class="panel card-pad-sm takeaway-card">
            <div class="aside-title">学完要能说清</div>
            <ul class="takeaway-list">
              <li v-for="(t, i) in takeaways" :key="i">{{ t }}</li>
            </ul>
          </div>
        </aside>
      </div>

      <!-- 分层练习 -->
      <div v-else-if="detail.type === 'QUIZ'" class="mt-16">
        <div v-if="!detail.questions?.length" class="panel">
          <EmptyState title="这份练习没有题目" description="题目可能未成功保存，请重新生成一份分层练习。" :icon="ListChecks" />
        </div>
        <template v-else-if="!quizResult">
          <div class="quiz-tip">
            <Info :size="15" />
            <span>共 {{ detail.questions.length }} 题，全部作答后提交。答错的题会自动进入错题本，并可让 AI 逐题讲解。</span>
          </div>
          <div class="col" style="gap: 12px">
            <section v-for="(q, qi) in detail.questions" :key="q.id" class="panel question-card" :class="{ missing: showMissing && !answers[q.id] }">
              <div class="q-head">
                <span class="q-no">{{ qi + 1 }}</span>
                <span class="tag tag-gray">{{ quizTypeLabel(q.type) }}</span>
                <span class="tag" :class="difficultyClass(q.difficulty)">{{ difficultyLabel(q.difficulty) }}</span>
                <span v-if="q.knowledgePoint" class="tiny muted q-kp">{{ q.knowledgePoint }}</span>
              </div>
              <h3 class="q-stem">{{ q.stem }}</h3>
              <div v-if="q.type === 'SINGLE'" class="options">
                <button
                  v-for="(opt, oi) in q.options"
                  :key="oi"
                  type="button"
                  class="option"
                  :class="{ selected: answers[q.id] === optionValue(opt, oi) }"
                  @click="answers[q.id] = optionValue(opt, oi)"
                >
                  <span class="option-key">{{ optionValue(opt, oi) }}</span>
                  <span>{{ optionText(opt, oi) }}</span>
                </button>
              </div>
              <div v-else-if="q.type === 'TRUE_FALSE'" class="options tf-options">
                <button type="button" class="option" :class="{ selected: answers[q.id] === 'T' }" @click="answers[q.id] = 'T'">
                  <span class="option-key">T</span><span>正确</span>
                </button>
                <button type="button" class="option" :class="{ selected: answers[q.id] === 'F' }" @click="answers[q.id] = 'F'">
                  <span class="option-key">F</span><span>错误</span>
                </button>
              </div>
              <div v-else class="short-answer">
                <label :for="`short-${q.id}`" class="tiny muted">简答题：写出关键要点或代码思路</label>
                <textarea :id="`short-${q.id}`" v-model.trim="answers[q.id]" class="textarea" rows="3" placeholder="输入你的答案" maxlength="1000"></textarea>
              </div>
            </section>
          </div>
          <div class="quiz-submit-bar panel">
            <div>
              <div class="small strong">已完成 {{ answeredCount }} / {{ detail.questions.length }} 题</div>
              <div class="tiny muted" style="margin-top: 2px">提交后会立即判分并给出逐题解析</div>
            </div>
            <div class="row" style="gap: 8px">
              <button class="btn btn-secondary" type="button" @click="resetQuiz">清空作答</button>
              <button class="btn btn-primary" type="button" :disabled="submitting" @click="submitQuiz">
                <LoaderCircle v-if="submitting" class="spin" :size="15" />
                {{ submitting ? '正在判分' : '提交练习' }}
              </button>
            </div>
          </div>
        </template>

        <template v-else>
          <div class="panel result-head">
            <div class="score-ring" :class="scoreClass">
              <span class="score-num">{{ quizResult.score }}</span>
              <span class="score-unit">分</span>
            </div>
            <div class="grow">
              <h2>{{ resultTitle }}</h2>
              <p class="small muted" style="margin-top: 4px">答对 {{ quizResult.correctCount }} / {{ quizResult.total }} 题，答错 {{ quizResult.wrongCount }} 题。{{
                quizResult.wrongCount ? '错题已自动归档，可在「练习与错题」中让 AI 讲解。' : '全部正确，可以尝试更高难度的知识点。'
              }}</p>
              <div class="page-actions" style="margin-top: 12px">
                <button class="btn btn-primary btn-sm" type="button" @click="resetQuiz">再做一次</button>
                <router-link v-if="quizResult.wrongCount" to="/practice?tab=wrong" class="btn btn-secondary btn-sm">去复盘错题</router-link>
                <button class="btn btn-ghost btn-sm" type="button" @click="askAssistant">让助手帮我分析</button>
              </div>
            </div>
          </div>
          <div class="col mt-16" style="gap: 12px">
            <section v-for="(d, di) in quizResult.details" :key="d.questionId" class="panel question-card review-card" :class="d.correct ? 'is-correct' : 'is-wrong'">
              <div class="q-head">
                <span class="q-no">{{ di + 1 }}</span>
                <span class="tag tag-gray">{{ quizTypeLabel(d.type) }}</span>
                <span class="tag" :class="d.correct ? 'tag-green' : 'tag-red'">{{ d.correct ? '答对' : '答错' }}</span>
                <span v-if="d.knowledgePoint" class="tiny muted q-kp">{{ d.knowledgePoint }}</span>
              </div>
              <h3 class="q-stem">{{ d.stem }}</h3>
              <div v-if="d.options?.length && d.type === 'SINGLE'" class="review-options">
                <div v-for="(opt, oi) in d.options" :key="oi" class="review-option" :class="{ right: optionValue(opt, oi) === normalizeChoice(d.correctAnswer), wrong: optionValue(opt, oi) === normalizeChoice(d.yourAnswer) && !d.correct }">
                  <span class="option-key">{{ optionValue(opt, oi) }}</span><span>{{ optionText(opt, oi) }}</span>
                </div>
              </div>
              <div class="answer-grid">
                <div><span class="tiny muted">你的答案</span><strong :class="d.correct ? 'text-pine' : 'text-red'">{{ displayAnswer(d.yourAnswer, d.type) || '未作答' }}</strong></div>
                <div><span class="tiny muted">正确答案</span><strong class="text-pine">{{ displayAnswer(d.correctAnswer, d.type) }}</strong></div>
              </div>
              <div v-if="d.analysis" class="analysis"><div class="tiny muted" style="margin-bottom: 4px">解析</div><div class="md-body" v-html="renderMarkdown(d.analysis)"></div></div>
            </section>
          </div>
        </template>
      </div>

      <!-- 思维导图 -->
      <div v-else-if="detail.type === 'MINDMAP'" class="panel mt-16">
        <div class="panel-head">
          <div><h2>知识结构导图</h2><p>{{ detail.knowledgePoint || detail.course }} · 拖动或滚动查看完整结构</p></div>
          <button class="btn btn-secondary btn-sm" type="button" @click="renderMermaid"><RefreshCw :size="14" /> 重新渲染</button>
        </div>
        <div class="panel-body">
          <div v-if="mermaidError" class="mermaid-error">
            <CircleAlert :size="16" />
            <div class="grow">
              <strong>导图渲染失败</strong>
              <p class="small">已保留原始 Mermaid 源码，可以复制后在其他工具中查看，或重新生成一份。</p>
              <pre class="mermaid-source">{{ mermaidSource }}</pre>
            </div>
          </div>
          <div v-else-if="!mermaidSource" class="empty" style="padding: 30px">导图内容为空，请返回资源库重新生成。</div>
          <div v-else>
            <div v-if="mermaidLoading" class="mermaid-loading"><LoaderCircle class="spin" :size="18" /> 正在绘制导图…</div>
            <div ref="mermaidEl" class="mermaid-canvas" :class="{ hidden: mermaidLoading }"></div>
          </div>
        </div>
      </div>

      <!-- 教学动画 -->
      <div v-else-if="detail.type === 'ANIMATION'" class="panel mt-16">
        <div class="panel-head">
          <div><h2>过程演示动画</h2><p>动画在独立沙箱中运行，不会影响你的账号数据</p></div>
          <div class="row" style="gap: 6px">
            <button v-if="animationUrl" class="btn btn-secondary btn-sm" type="button" @click="openAnimation"><ExternalLink :size="14" /> 新窗口打开</button>
            <button class="btn btn-secondary btn-sm" type="button" @click="replayAnimation"><RotateCcw :size="14" /> 重新播放</button>
          </div>
        </div>
        <div class="panel-body">
          <div v-if="!detail.content?.html" class="empty" style="padding: 30px">动画内容为空，请返回资源库重新生成。</div>
          <div v-else class="anim-stage">
            <iframe
              ref="animFrame"
              :key="animKey"
              class="anim-frame"
              :srcdoc="detail.content.html"
              sandbox="allow-scripts"
              :title="`${detail.title} 教学动画`"
              @load="onAnimationLoaded"
            ></iframe>
            <div v-if="!animLoaded" class="anim-loading"><LoaderCircle class="spin" :size="18" /> 正在加载动画…</div>
          </div>
        </div>
      </div>

      <!-- 播客稿 -->
      <div v-else-if="detail.type === 'PODCAST'" class="podcast-layout mt-16">
        <section class="panel">
          <div class="panel-head">
            <div><h2>播客讲稿</h2><p>预计时长约 {{ detail.content?.durationMinutes || podcastSections.length * 2 }} 分钟 · 可直接在浏览器朗读</p></div>
            <button v-if="speakingAll" class="btn btn-secondary btn-sm" type="button" @click="stopSpeak"><Square :size="13" /> 停止朗读</button>
            <button v-else class="btn btn-primary btn-sm" type="button" @click="speakAll"><Volume2 :size="14" /> 播放全文</button>
          </div>
          <div class="panel-body col" style="gap: 12px">
            <div v-if="!speechSupported" class="form-alert"><CircleAlert :size="15" /> 当前浏览器不支持语音朗读，你可以直接阅读下方讲稿。</div>
            <div v-if="!podcastSections.length" class="empty" style="padding: 24px">讲稿内容为空，请返回资源库重新生成。</div>
            <article v-for="(s, i) in podcastSections" :key="i" class="podcast-section" :class="{ active: speakingSection === i }">
              <div class="row between" style="gap: 10px; margin-bottom: 7px">
                <h3>{{ s.title || `第 ${i + 1} 段` }}</h3>
                <button class="btn btn-ghost btn-sm" type="button" :disabled="!speechSupported" @click="speakSection(i)">
                  <Volume2 :size="14" /> {{ speakingSection === i ? '朗读中' : '朗读本节' }}
                </button>
              </div>
              <p>{{ s.content }}</p>
            </article>
          </div>
        </section>
      </div>

      <!-- 视频课程（B 站） -->
      <div v-else-if="detail.type === 'VIDEO_COURSE'" class="video-course-layout mt-16">
        <section class="panel video-main-panel">
          <div class="panel-head">
            <div>
              <h2>视频课程</h2>
              <p v-if="activeVideo">正在播放：{{ activeVideo.title }}</p>
              <p v-else>视频课程列表为空，请返回资源库重新生成。</p>
            </div>
            <a v-if="activeVideo" class="btn btn-secondary btn-sm" :href="activeVideo.url" target="_blank" rel="noopener noreferrer">
              <ExternalLink :size="14" /> 在 B 站打开
            </a>
          </div>
          <div class="panel-body">
            <div v-if="!videoCourses.length" class="empty" style="padding: 24px">没有可播放的视频课程，请返回资源库重新生成。</div>
            <template v-else>
              <div class="video-player-wrap">
                <iframe
                  :key="activeVideo.bvid"
                  :src="activeVideo.embedUrl"
                  :title="activeVideo.title"
                  class="video-player-frame"
                  frameborder="0"
                  allow="autoplay; fullscreen; picture-in-picture; encrypted-media"
                  allowfullscreen
                  referrerpolicy="no-referrer-when-downgrade"
                ></iframe>
              </div>
              <div class="video-meta">
                <div class="row" style="gap: 8px; flex-wrap: wrap; align-items: center">
                  <span class="tag tag-green">B 站视频</span>
                  <span v-if="activeVideo.duration" class="tiny muted">{{ activeVideo.duration }}</span>
                  <span v-if="activeVideo.playText" class="tiny muted">{{ activeVideo.playText }} 播放</span>
                </div>
                <strong class="video-title">{{ activeVideo.title }}</strong>
                <p class="small muted">
                  {{ activeVideo.author }}<template v-if="activeVideo.description"> · {{ activeVideo.description }}</template>
                </p>
                <div v-if="activeVideo.tags?.length" class="video-tags">
                  <span v-for="t in activeVideo.tags" :key="t" class="tag tag-gray">{{ t }}</span>
                </div>
              </div>
              <div class="video-source-note">
                <Info :size="14" /> 视频由 B 站公开检索提供，版权归原作者所有；若嵌入播放失败，请点击「在 B 站打开」。站外视频无法自动判定观看完成，看完后请手动标记。
              </div>
            </template>
          </div>
        </section>
        <aside class="panel video-list-panel">
          <div class="panel-head">
            <div>
              <h2>视频清单</h2>
              <p>共 {{ videoCourses.length }} 个结果 · 点击切换播放</p>
            </div>
          </div>
          <div class="video-list">
            <button v-for="(v, i) in videoCourses" :key="v.bvid" type="button" class="video-item" :class="{ active: i === activeVideoIndex }" @click="selectVideo(i)">
              <span class="video-thumb">
                <img v-if="v.cover" :src="v.cover" :alt="v.title" loading="lazy" referrerpolicy="no-referrer" />
                <span v-else class="video-thumb-placeholder"><PlayCircle :size="22" /></span>
                <span v-if="v.duration" class="video-duration">{{ v.duration }}</span>
              </span>
              <span class="video-item-info">
                <strong>{{ v.title }}</strong>
                <small>{{ v.author }} · {{ v.playText }} 播放</small>
              </span>
            </button>
          </div>
        </aside>
      </div>

      <!-- 记忆闪卡 -->
      <div v-else-if="detail.type === 'FLASHCARD'" class="panel mt-16">
        <div class="panel-head">
          <div><h2>记忆闪卡</h2><p>点击卡片翻转查看答案 · 已同步到「知识管理 → 闪卡复习」</p></div>
          <router-link to="/knowledge?tab=flashcards" class="btn btn-secondary btn-sm">去闪卡复习 <ArrowRight :size="14" /></router-link>
        </div>
        <div class="panel-body">
          <div v-if="!flashCards.length" class="empty" style="padding: 24px">闪卡内容为空，请返回资源库重新生成。</div>
          <div v-else class="flash-grid">
            <button v-for="(c, i) in flashCards" :key="i" type="button" class="flash-card" :class="{ flipped: !!flipped[i] }" @click="toggleFlip(i)">
              <div class="flash-inner">
                <div class="flash-face flash-front">
                  <span class="flash-label">正面 · 问题</span>
                  <strong>{{ c.front }}</strong>
                  <span v-if="c.knowledgePoint" class="tag tag-green" style="margin-top: 10px">{{ c.knowledgePoint }}</span>
                  <span class="flash-hint">点击查看答案</span>
                </div>
                <div class="flash-face flash-back">
                  <span class="flash-label">背面 · 答案</span>
                  <p>{{ c.back }}</p>
                  <span class="flash-hint">点击翻回问题</span>
                </div>
              </div>
            </button>
          </div>
        </div>
      </div>

      <!-- 通用兜底 -->
      <div v-else class="panel card-pad mt-16">
        <EmptyState title="暂不支持预览该类型资源" :description="`资源类型：${detail.type}`" :icon="FileText" />
      </div>

      <!-- 完成学习 -->
      <div v-if="detail.type !== 'QUIZ'" class="finish-bar panel mt-16" :class="{ done: detail.completed }">
        <div class="row" style="gap: 11px">
          <div class="finish-icon"><Check v-if="detail.completed" :size="18" /><BookOpenText v-else :size="18" /></div>
          <div>
            <strong>{{ detail.completed ? '这份材料已经学完' : '学完这份材料了吗？' }}</strong>
            <p class="tiny muted" style="margin-top: 2px">{{ detail.completed ? '学习时长已计入分析，相关知识点掌握度已更新。' : `已停留 ${formatElapsed(elapsed)}，标记完成后会记录学习时长并更新知识点掌握度。` }}</p>
          </div>
        </div>
        <div class="row" style="gap: 8px">
          <router-link to="/resources" class="btn btn-ghost btn-sm">回到资源库</router-link>
          <button v-if="!detail.completed" class="btn btn-primary" type="button" :disabled="finishing" @click="finish">
            <LoaderCircle v-if="finishing" class="spin" :size="15" />
            {{ finishing ? '正在保存' : '标记为已学完' }}
          </button>
          <span v-else class="tag tag-green" style="padding: 6px 10px">已完成</span>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowRight, BookOpenText, CalendarDays, Check, ChevronRight, CircleAlert, Clock3,
  ExternalLink, FileText, Film, Info, Layers, ListChecks, LoaderCircle, MessageSquareText,
  Mic, Network, PlayCircle, RefreshCw, RotateCcw, Square, Trash2, Volume2
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, resourceTypeLabels } from '@/api'
import { renderMarkdown } from '@/utils/markdown'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const ui = useUiStore()

const loading = ref(true)
const error = ref('')
const detail = ref<any>(null)
const elapsed = ref(0)
let timer: number | undefined
let partialSaved = false

const answers = reactive<Record<string, string>>({})
const showMissing = ref(false)
const submitting = ref(false)
const quizResult = ref<any>(null)

const mermaidEl = ref<HTMLElement | null>(null)
const mermaidLoading = ref(false)
const mermaidError = ref(false)
let mermaidSeq = 0

const animKey = ref(0)
const animFrame = ref<HTMLIFrameElement | null>(null)
const animLoaded = ref(false)
const animationUrl = ref('')
let animScrolled = false
const flipped = ref<Record<number, boolean>>({})

const speechSupported = typeof window !== 'undefined' && 'speechSynthesis' in window
const speakingAll = ref(false)
const speakingSection = ref<number | null>(null)

const finishing = ref(false)

const typeIcons: Record<string, any> = {
  ARTICLE: FileText, QUIZ: ListChecks, MINDMAP: Network, ANIMATION: PlayCircle,
  PODCAST: Mic, VIDEO_COURSE: Film, FLASHCARD: Layers
}
function typeIcon(type: string) {
  return typeIcons[type] || FileText
}

const articleText = computed(() => detail.value?.contentMd || detail.value?.content?.contentMd || '')
const outline = computed<string[]>(() => Array.isArray(detail.value?.content?.outline) ? detail.value.content.outline : [])
const takeaways = computed<string[]>(() => Array.isArray(detail.value?.content?.takeaways) ? detail.value.content.takeaways : [])
const mermaidSource = computed(() => detail.value?.content?.mermaid || '')
const podcastSections = computed<any[]>(() => Array.isArray(detail.value?.content?.sections) ? detail.value.content.sections : [])
const videoCourses = computed<any[]>(() => Array.isArray(detail.value?.content?.videos) ? detail.value.content.videos : [])
const activeVideoIndex = ref(0)
const activeVideo = computed<any | null>(() => videoCourses.value[activeVideoIndex.value] || videoCourses.value[0] || null)
const flashCards = computed<any[]>(() => Array.isArray(detail.value?.content?.cards) ? detail.value.content.cards : [])

const answeredCount = computed(() => {
  const qs = detail.value?.questions || []
  return qs.filter((q: any) => {
    const a = answers[q.id]
    return typeof a === 'string' && a.trim().length > 0
  }).length
})
const scoreClass = computed(() => {
  const s = quizResult.value?.score ?? 0
  return s >= 80 ? 'good' : s >= 60 ? 'mid' : 'low'
})
const resultTitle = computed(() => {
  const s = quizResult.value?.score ?? 0
  return s >= 90 ? '掌握得很扎实' : s >= 75 ? '基础不错，再补上错题' : s >= 60 ? '基本过关，错题需要复盘' : '这部分还需要回看讲义'
})

onMounted(async () => {
  timer = window.setInterval(() => {
    if (document.visibilityState === 'visible' && !quizResult.value) elapsed.value++
  }, 1000)
  await load()
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
  stopSpeak()
  revokeAnimationUrl()
  savePartialOnLeave()
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await api.resources.detail(route.params.id as string)
    detail.value = res
    activeVideoIndex.value = 0
    Object.keys(answers).forEach((k) => delete answers[k])
    quizResult.value = null
    showMissing.value = false
    revokeAnimationUrl()
    animLoaded.value = false
    animScrolled = false
    if (res.type === 'ANIMATION' && res.content?.html) {
      animationUrl.value = URL.createObjectURL(new Blob([res.content.html], { type: 'text/html;charset=utf-8' }))
    }
    if (res.type === 'MINDMAP') {
      await nextTick()
      renderMermaid()
    }
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function formatElapsed(sec: number) {
  const s = Math.max(0, sec)
  const m = Math.floor(s / 60)
  const r = s % 60
  return m > 0 ? `${m} 分 ${r} 秒` : `${r} 秒`
}

function optionValue(opt: any, idx: number) {
  const text = String(opt ?? '').trim()
  const m = text.match(/^([A-Ha-h])(?:[.、):：\s]|$)/)
  return m ? m[1].toUpperCase() : String.fromCharCode(65 + idx)
}
function optionText(opt: any, idx: number) {
  const text = String(opt ?? '').trim()
  const stripped = text.replace(/^[A-Ha-h][.、):：]\s*/, '')
  return stripped || text || `选项 ${String.fromCharCode(65 + idx)}`
}
function quizTypeLabel(type: string) {
  return ({ SINGLE: '单选题', TRUE_FALSE: '判断题', SHORT: '简答题' } as any)[type] || type
}
function difficultyLabel(d: string) {
  return ({ EASY: '基础', MEDIUM: '进阶', HARD: '挑战' } as any)[d] || d || '进阶'
}
function difficultyClass(d: string) {
  return d === 'HARD' ? 'tag-red' : d === 'EASY' ? 'tag-green' : 'tag-amber'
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

function resetQuiz() {
  Object.keys(answers).forEach((k) => delete answers[k])
  quizResult.value = null
  showMissing.value = false
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function submitQuiz() {
  const qs = detail.value?.questions || []
  const missing = qs.some((q: any) => !answers[q.id] || !String(answers[q.id]).trim())
  if (missing) {
    showMissing.value = true
    ui.error(`还有 ${qs.length - answeredCount.value} 题未作答，请全部完成后再提交`)
    const firstMissing = document.querySelector('.question-card.missing')
    firstMissing?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    return
  }
  showMissing.value = false
  submitting.value = true
  try {
    const payload = qs.map((q: any) => ({ questionId: q.id, answer: String(answers[q.id] || '').trim() }))
    const res = await api.quiz.submit(detail.value.id, payload)
    quizResult.value = res
    detail.value = { ...detail.value, completed: true, progress: 100 }
    partialSaved = true
    try {
      await api.resources.complete(detail.value.id, { progress: 100, durationSeconds: Math.max(elapsed.value, 30) })
    } catch {
      /* 练习结果已保存，学习记录补记失败不影响判分 */
    }
    ui.success(res.wrongCount ? `得分 ${res.score}，错题已自动归档` : `得分 ${res.score}，全部答对`)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (e: any) {
    ui.error(e?.message || '提交失败，请重试')
  } finally {
    submitting.value = false
  }
}

async function renderMermaid() {
  const source = mermaidSource.value
  if (!source) return
  mermaidError.value = false
  if (!mermaidEl.value) {
    await nextTick()
  }
  mermaidLoading.value = true
  try {
    const mermaidModule: any = await import('mermaid')
    const mermaid = mermaidModule.default || mermaidModule
    mermaid.initialize({
      startOnLoad: false,
      securityLevel: 'strict',
      theme: 'base',
      fontFamily: 'ui-sans-serif, system-ui, "PingFang SC", "Microsoft YaHei", sans-serif',
      themeVariables: {
        primaryColor: '#e3efe9',
        primaryTextColor: '#1d2a23',
        primaryBorderColor: '#3f8069',
        lineColor: '#9bb0a4',
        secondaryColor: '#f6efe2',
        tertiaryColor: '#f3f7f4',
        fontSize: '14px'
      },
      flowchart: { curve: 'basis', htmlLabels: true, useMaxWidth: false }
    })
    mermaidSeq++
    const { svg } = await mermaid.render(`zhilan-mmd-${mermaidSeq}`, normalizeMermaid(source))
    if (mermaidEl.value) mermaidEl.value.innerHTML = svg
  } catch {
    mermaidError.value = true
  } finally {
    mermaidLoading.value = false
  }
}

// Mermaid 11 对未加引号的节点标签较严格：标签里出现括号、冒号等符号时会报语法错误。
// 渲染前统一把方括号节点标签包成双引号，原始源码仍保持给用户复制。
function normalizeMermaid(source: string) {
  return source
    .split('\n')
    .map((line) =>
      line.replace(/([A-Za-z0-9_\u4e00-\u9fa5-]+)\[([^\[\]"]+)\]/g, (_m, id, label) => {
        return `${id}["${label.trim().replace(/"/g, "'")}"]`
      })
    )
    .join('\n')
}

function replayAnimation() {
  animLoaded.value = false
  animScrolled = true
  animKey.value++
  ui.info('已重新播放动画')
}

function onAnimationLoaded() {
  animLoaded.value = true
  if (animScrolled) return
  animScrolled = true
  nextTick(() => {
    const el = animFrame.value
    if (!el) return
    const rect = el.getBoundingClientRect()
    if (rect.bottom > window.innerHeight - 30 || rect.top < 0) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  })
}

function openAnimation() {
  if (animationUrl.value) window.open(animationUrl.value, '_blank', 'noopener')
}

function revokeAnimationUrl() {
  if (animationUrl.value) {
    URL.revokeObjectURL(animationUrl.value)
    animationUrl.value = ''
  }
}

function speakText(text: string, key: 'all' | number) {
  if (!speechSupported || !text.trim()) return
  window.speechSynthesis.cancel()
  const utter = new SpeechSynthesisUtterance(text)
  utter.lang = 'zh-CN'
  utter.rate = 1
  const voices = window.speechSynthesis.getVoices()
  const zh = voices.find((v) => v.lang && v.lang.toLowerCase().startsWith('zh'))
  if (zh) utter.voice = zh
  utter.onend = () => {
    speakingAll.value = false
    speakingSection.value = null
  }
  utter.onerror = () => {
    speakingAll.value = false
    speakingSection.value = null
  }
  if (key === 'all') {
    speakingAll.value = true
    speakingSection.value = null
  } else {
    speakingAll.value = false
    speakingSection.value = key
  }
  window.speechSynthesis.speak(utter)
}
function speakAll() {
  if (!speechSupported) {
    ui.info('当前浏览器不支持语音朗读，可以直接阅读讲稿')
    return
  }
  const text = podcastSections.value.map((s) => `${s.title ? s.title + '。' : ''}${s.content || ''}`).join('。')
  speakText(text, 'all')
}
function speakSection(i: number) {
  if (!speechSupported) return
  const s = podcastSections.value[i]
  if (speakingSection.value === i) {
    stopSpeak()
    return
  }
  speakText(`${s.title ? s.title + '。' : ''}${s.content || ''}`, i)
}
function stopSpeak() {
  if (speechSupported) window.speechSynthesis.cancel()
  speakingAll.value = false
  speakingSection.value = null
}

function selectVideo(index: number) {
  activeVideoIndex.value = index
}

function toggleFlip(i: number) {
  flipped.value = { ...flipped.value, [i]: !flipped.value[i] }
}

function askAssistant() {
  const q = `请结合《${detail.value.title}》这份材料里的「${detail.value.knowledgePoint || detail.value.course}」，帮我梳理易错点，并出 2 道检验题。`
  router.push({ path: '/assistant', query: { resourceId: String(detail.value.id), q } })
}

async function finish() {
  if (finishing.value || detail.value.completed) return
  finishing.value = true
  try {
    const res = await api.resources.complete(detail.value.id, { progress: 100, durationSeconds: Math.max(elapsed.value, 30) })
    detail.value = { ...detail.value, ...res }
    partialSaved = true
    ui.success('已标记为学完，学习记录与知识图谱已更新')
  } catch (e: any) {
    ui.error(e?.message || '保存失败，请重试')
  } finally {
    finishing.value = false
  }
}

function savePartialOnLeave() {
  if (partialSaved || !detail.value || detail.value.completed) return
  if (elapsed.value < 20) return
  const token = localStorage.getItem('zhilan_token')
  if (!token) return
  partialSaved = true
  try {
    fetch(`/api/resources/${detail.value.id}/complete`, {
      method: 'POST',
      keepalive: true,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
      body: JSON.stringify({ progress: 35, durationSeconds: Math.min(elapsed.value, 7200) })
    }).catch(() => {})
  } catch {
    /* 忽略离开页面时的进度同步失败 */
  }
}

async function removeResource() {
  if (!window.confirm(`确定删除资源「${detail.value.title}」吗？`)) return
  try {
    await api.resources.remove(detail.value.id)
    partialSaved = true
    ui.success('资源已删除')
    router.push('/resources')
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}
</script>

<style scoped>
.crumbs { display: flex; align-items: center; gap: 5px; font-size: 12.5px; color: var(--muted); margin-bottom: 14px; }
.crumbs span { color: var(--muted-2); }
.res-head { padding: 20px 22px 16px; }
.res-head h1 { font-family: var(--font-serif); font-size: clamp(23px, 2.6vw, 30px); line-height: 1.38; letter-spacing: 0.3px; }
.res-summary { margin-top: 8px; font-size: 13.5px; color: var(--muted); line-height: 1.75; max-width: 820px; }
.res-head-foot { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-top: 14px; padding-top: 12px; border-top: 1px solid #f0ebe1; }
.head-meta { display: flex; flex-wrap: wrap; gap: 14px; font-size: 12px; color: var(--muted); }
.head-meta span { display: inline-flex; align-items: center; gap: 5px; }
.res-type-badge {
  display: inline-flex; align-items: center; gap: 5px; font-size: 11.5px; font-weight: 600;
  color: var(--pine-dark); background: var(--pine-soft); border-radius: 5px; padding: 3px 8px;
}
.res-type-badge.quiz { color: #85541b; background: var(--amber-soft); }
.res-type-badge.mindmap { color: #385a6e; background: #e8eff3; }
.res-type-badge.animation { color: #6f516b; background: #f1e9ef; }
.res-type-badge.podcast, .res-type-badge.video_course { color: #6a5330; background: #f4ecdc; }
.res-type-badge.flashcard { color: #45566b; background: #e9eef5; }

.article-layout { display: grid; grid-template-columns: minmax(0, 1fr) 268px; gap: 16px; align-items: start; }
.article-main { padding: 26px 30px; }
.article-aside { display: flex; flex-direction: column; gap: 14px; position: sticky; top: 78px; }
.card-pad-sm { padding: 16px 17px; }
.aside-title { font-size: 12px; font-weight: 700; color: #43544b; letter-spacing: 0.5px; margin-bottom: 10px; }
.outline-list { list-style: none; counter-reset: ol; display: flex; flex-direction: column; gap: 8px; }
.outline-list li { counter-increment: ol; display: flex; gap: 8px; font-size: 12.5px; color: #52625a; line-height: 1.6; }
.outline-list li::before { content: counter(ol, decimal-leading-zero); color: #a79e8d; font-size: 11px; font-weight: 600; padding-top: 2px; flex: 0 0 18px; }
.takeaway-card { background: #f4f8f5; border-color: #d5e4da; }
.takeaway-list { list-style: none; display: flex; flex-direction: column; gap: 8px; }
.takeaway-list li { position: relative; padding-left: 13px; font-size: 12.5px; line-height: 1.65; color: #3b5044; }
.takeaway-list li::before { content: ''; position: absolute; left: 0; top: 8px; width: 5px; height: 5px; border-radius: 50%; background: var(--pine); }
:deep(.article-body) { font-size: 14.5px; line-height: 1.9; color: #2a3830; }
:deep(.article-body h1), :deep(.article-body h2), :deep(.article-body h3), :deep(.article-body h4) { font-family: var(--font-serif); color: #18251e; line-height: 1.45; margin: 26px 0 10px; }
:deep(.article-body h2) { font-size: 22px; padding-bottom: 8px; border-bottom: 1px solid #eee8dc; }
:deep(.article-body h3) { font-size: 18px; }
:deep(.article-body h4) { font-size: 15.5px; }
:deep(.article-body > :first-child) { margin-top: 0; }
:deep(.article-body p) { margin: 0 0 12px; }
:deep(.article-body ul), :deep(.article-body ol) { margin: 6px 0 14px; padding-left: 22px; }
:deep(.article-body ul) { list-style: disc; }
:deep(.article-body ol) { list-style: decimal; }
:deep(.article-body li) { margin-bottom: 5px; }
:deep(.article-body code) { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12.5px; background: #f0eadf; color: #6b4a22; padding: 1px 5px; border-radius: 4px; }
:deep(.article-body .md-code) { margin: 14px 0; border-radius: 10px; overflow: hidden; background: #1f2b26; border: 1px solid #17211d; }
:deep(.article-body .md-code-bar) { padding: 7px 14px; background: #19231f; color: #93a59c; font-size: 11.5px; font-family: 'JetBrains Mono', Consolas, monospace; }
:deep(.article-body .md-code pre) { margin: 0; padding: 14px 15px; overflow-x: auto; }
:deep(.article-body .md-code code) { background: transparent; color: #dce8e1; padding: 0; font-size: 12.5px; line-height: 1.7; }
:deep(.article-body blockquote) { margin: 12px 0; padding: 9px 14px; border-left: 3px solid #8fb7a2; background: #f2f7f4; color: #46594f; border-radius: 0 6px 6px 0; }
:deep(.article-body strong) { color: #14211a; font-weight: 700; }
:deep(.article-body hr) { border: 0; border-top: 1px solid #e8e2d6; margin: 20px 0; }

.quiz-tip { display: flex; align-items: center; gap: 7px; padding: 10px 13px; border-radius: 9px; background: #edf4f0; border: 1px solid #d3e3d9; font-size: 12.5px; color: #3f5648; margin-bottom: 12px; line-height: 1.6; }
.quiz-tip svg { flex: 0 0 15px; }
.question-card { padding: 18px 20px; transition: border-color .15s; }
.question-card.missing { border-color: #d99b8e; box-shadow: 0 0 0 2px rgba(178, 73, 58, .08); }
.q-head { display: flex; align-items: center; flex-wrap: wrap; gap: 7px; margin-bottom: 9px; }
.q-no { width: 23px; height: 23px; border-radius: 6px; background: #234f3f; color: #fff; display: grid; place-items: center; font-size: 12px; font-weight: 700; }
.q-kp { margin-left: auto; }
.q-stem { font-size: 15px; font-weight: 600; line-height: 1.7; color: #1e2b24; }
.options { display: flex; flex-direction: column; gap: 8px; margin-top: 13px; }
.tf-options { flex-direction: row; }
.tf-options .option { flex: 1; }
.option {
  display: flex; align-items: center; gap: 10px; text-align: left; width: 100%;
  padding: 10px 12px; border: 1px solid #e2dccf; border-radius: 9px; background: #fbf9f4; color: #2f3d35;
  font-size: 13.5px; line-height: 1.6; transition: border-color .15s, background .15s;
}
.option:hover { border-color: #a9c4b4; background: #f5faf7; }
.option.selected { border-color: var(--pine); background: var(--pine-soft); color: var(--pine-dark); font-weight: 600; }
.option-key { width: 23px; height: 23px; flex: 0 0 23px; border-radius: 50%; background: #fff; border: 1px solid #d8d1c2; display: grid; place-items: center; font-size: 11.5px; font-weight: 700; color: #5e6d64; }
.option.selected .option-key { background: var(--pine); border-color: var(--pine); color: #fff; }
.short-answer { margin-top: 12px; display: flex; flex-direction: column; gap: 6px; }
.quiz-submit-bar { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; padding: 14px 18px; margin-top: 14px; position: sticky; bottom: 12px; box-shadow: 0 10px 28px rgba(35, 54, 44, .1); z-index: 2; }

.result-head { display: flex; align-items: center; gap: 20px; padding: 22px; flex-wrap: wrap; }
.score-ring { width: 96px; height: 96px; border-radius: 50%; display: flex; align-items: baseline; justify-content: center; padding-top: 23px; background: var(--pine-soft); color: var(--pine-dark); border: 5px solid #c6ded1; flex: 0 0 96px; }
.score-ring.good { background: #e5f2eb; border-color: #8dbba3; color: #1f5a43; }
.score-ring.mid { background: #f8eedc; border-color: #e0b878; color: #8a5a1f; }
.score-ring.low { background: #f9e7e2; border-color: #dba394; color: #8d3529; }
.score-num { font-family: var(--font-serif); font-size: 32px; font-weight: 700; line-height: 1; }
.score-unit { font-size: 11px; margin-left: 2px; }
.result-head h2 { font-family: var(--font-serif); font-size: 22px; }
.review-card.is-correct { border-left: 4px solid #5c9a7f; }
.review-card.is-wrong { border-left: 4px solid #c06355; }
.review-options { display: flex; flex-direction: column; gap: 6px; margin-top: 11px; }
.review-option { display: flex; align-items: center; gap: 9px; padding: 8px 10px; border-radius: 7px; font-size: 13px; border: 1px solid transparent; color: #46564d; }
.review-option.right { background: #eaf5ee; border-color: #b9d9c6; color: #1f5a43; font-weight: 600; }
.review-option.wrong { background: #fbebe7; border-color: #eac3ba; color: #8d3529; }
.answer-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 12px; }
.answer-grid > div { background: #faf7f0; border: 1px solid #eee8dc; border-radius: 8px; padding: 9px 11px; display: flex; flex-direction: column; gap: 3px; }
.answer-grid strong { font-size: 13.5px; line-height: 1.6; }
.analysis { margin-top: 12px; padding: 11px 13px; border-radius: 8px; background: #f7f5ef; border: 1px solid #ece6da; }
.text-red { color: var(--red); }
.text-pine { color: var(--pine-dark); }

.mermaid-canvas { overflow: auto; padding: 10px 4px; min-height: 240px; display: flex; align-items: flex-start; justify-content: center; }
.mermaid-canvas.hidden { display: none; }
.mermaid-canvas :deep(svg) { max-width: none !important; height: auto; }
.mermaid-loading { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 60px 0; color: var(--muted); font-size: 13px; }
.mermaid-error { display: flex; gap: 9px; padding: 13px; border-radius: 9px; background: var(--red-soft); border: 1px solid #efc9c0; color: #8d3529; font-size: 13px; }
.mermaid-error svg { flex: 0 0 16px; margin-top: 2px; }
.mermaid-source { margin-top: 9px; padding: 11px; background: #fff; border-radius: 7px; border: 1px solid #efd6d0; font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; white-space: pre-wrap; overflow-x: auto; color: #4a3b36; }

.anim-stage { position: relative; }
.anim-frame { width: 100%; height: clamp(380px, 58vh, 580px); border: 1px solid var(--line); border-radius: 10px; background: #fff; display: block; }
.anim-loading {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; gap: 8px;
  background: #f5f2ea; border: 1px solid var(--line); border-radius: 10px;
  color: var(--muted); font-size: 13px;
}

.podcast-section { border: 1px solid #ece6da; border-radius: 10px; padding: 14px 16px; background: #fcfaf5; transition: border-color .15s, background .15s; }
.podcast-section.active { border-color: #9dbdaa; background: #f1f8f4; }
.podcast-section h3 { font-family: var(--font-serif); font-size: 16.5px; }
.podcast-section p { font-size: 13.5px; line-height: 1.9; color: #38473f; white-space: pre-wrap; }
.form-alert { display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px; border-radius: 8px; background: var(--amber-soft); border: 1px solid #ead4b1; color: #7a531f; font-size: 12.5px; line-height: 1.6; }
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }

.video-course-layout { display: grid; grid-template-columns: minmax(0, 1fr) 340px; gap: 16px; align-items: start; }
.video-main-panel { min-width: 0; }
.video-player-wrap { position: relative; width: 100%; aspect-ratio: 16 / 9; background: #101814; border-radius: 12px; overflow: hidden; border: 1px solid #d7e2db; }
.video-player-frame { width: 100%; height: 100%; display: block; border: 0; background: #101814; }
.video-meta { padding: 14px 2px 2px; display: flex; flex-direction: column; gap: 7px; }
.video-title { font-family: var(--font-serif); font-size: 20px; line-height: 1.4; color: var(--ink); font-weight: 700; }
.video-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.video-source-note { display: flex; align-items: flex-start; gap: 6px; margin-top: 12px; font-size: 12px; color: var(--muted); line-height: 1.7; }
.video-source-note svg { flex: 0 0 14px; margin-top: 3px; }
.video-list { padding: 12px; display: flex; flex-direction: column; gap: 9px; max-height: 640px; overflow-y: auto; }
.video-item { display: flex; gap: 10px; align-items: stretch; width: 100%; padding: 8px; border: 1px solid #e9e3d7; border-radius: 10px; background: #fcfaf5; text-align: left; cursor: pointer; transition: border-color .15s, background .15s, box-shadow .15s; }
.video-item:hover { border-color: #a9c4b4; background: #fffefb; }
.video-item.active { border-color: #3f8069; background: #f1f8f4; box-shadow: inset 3px 0 0 #3f8069; }
.video-thumb { position: relative; width: 116px; flex: 0 0 116px; aspect-ratio: 16 / 10; border-radius: 7px; overflow: hidden; background: #e7efe9; display: grid; place-items: center; }
.video-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.video-thumb-placeholder { color: #5f7b6d; display: grid; place-items: center; }
.video-duration { position: absolute; right: 4px; bottom: 4px; background: rgba(15, 23, 18, .8); color: #fff; font-size: 10.5px; line-height: 1.5; padding: 1px 5px; border-radius: 3px; font-variant-numeric: tabular-nums; }
.video-item-info { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 5px; padding: 1px 0; }
.video-item-info strong { font-size: 13px; line-height: 1.5; font-weight: 600; color: #223229; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.video-item-info small { font-size: 11.5px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.flash-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.flash-card { perspective: 1000px; border: 0; padding: 0; background: transparent; text-align: left; min-height: 172px; }
.flash-inner { position: relative; width: 100%; height: 100%; min-height: 172px; transform-style: preserve-3d; transition: transform .45s cubic-bezier(.2, .7, .2, 1); }
.flash-card.flipped .flash-inner { transform: rotateY(180deg); }
.flash-face { position: absolute; inset: 0; backface-visibility: hidden; border-radius: 12px; padding: 15px 15px 12px; display: flex; flex-direction: column; border: 1px solid #e4ddd0; background: #fffefb; box-shadow: var(--shadow-sm); }
.flash-back { transform: rotateY(180deg); background: #f1f7f3; border-color: #cfe1d6; }
.flash-label { font-size: 11px; color: var(--muted-2); letter-spacing: 0.4px; margin-bottom: 8px; }
.flash-front strong { font-size: 14px; line-height: 1.65; font-weight: 600; color: #233129; }
.flash-back p { font-size: 12.8px; line-height: 1.75; color: #31463a; white-space: pre-wrap; overflow-y: auto; flex: 1; }
.flash-hint { margin-top: auto; padding-top: 8px; font-size: 11px; color: #96a39b; }

.finish-bar { display: flex; align-items: center; justify-content: space-between; gap: 14px; flex-wrap: wrap; padding: 16px 20px; }
.finish-bar.done { background: #f3f8f5; border-color: #cfe1d5; }
.finish-icon { width: 36px; height: 36px; border-radius: 9px; background: var(--pine-soft); color: var(--pine-dark); display: grid; place-items: center; flex: 0 0 36px; }

@media (max-width: 980px) {
  .article-layout { grid-template-columns: 1fr; }
  .article-aside { position: static; flex-direction: row; flex-wrap: wrap; }
  .article-aside > * { flex: 1 1 240px; }
  .video-course-layout { grid-template-columns: 1fr; }
  .video-list { max-height: none; }
  .flash-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 640px) {
  .article-main { padding: 18px 16px; }
  .video-thumb { width: 96px; flex-basis: 96px; }
  .video-title { font-size: 18px; }
  .flash-grid { grid-template-columns: 1fr; }
  .answer-grid { grid-template-columns: 1fr; }
  .anim-frame { height: 400px; }
  .result-head { gap: 14px; }
  .quiz-submit-bar { position: static; }
}
</style>
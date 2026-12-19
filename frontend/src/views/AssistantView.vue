<template>
  <div class="chat-layout">
    <aside class="conv-panel panel">
      <div class="conv-head">
        <button class="btn btn-primary btn-sm" type="button" style="width: 100%" @click="newConversation">
          <Plus :size="15" /> 新建对话
        </button>
      </div>
      <div class="conv-list">
        <template v-if="loadingConvs">
          <div v-for="i in 4" :key="i" class="skeleton" style="height: 54px; margin-bottom: 8px"></div>
        </template>
        <div v-else-if="convError" class="conv-empty">
          <p>{{ convError }}</p>
          <button class="btn btn-secondary btn-sm" type="button" @click="loadConversations()">重试</button>
        </div>
        <div v-else-if="!conversations.length" class="conv-empty">
          <p>还没有历史对话。<br />在右侧输入问题即可开始。</p>
        </div>
        <template v-else>
          <div
            v-for="c in conversations"
            :key="c.id"
            class="conv-item"
            :class="{ active: c.id === activeId }"
            role="button"
            tabindex="0"
            @click="selectConversation(c)"
            @keydown.enter.prevent="selectConversation(c)"
          >
            <div class="conv-icon"><MessageSquareText :size="14" /></div>
            <div class="grow">
              <div class="conv-title clamp-1">{{ c.title || '新对话' }}</div>
              <div class="conv-time">{{ relativeTime(c.updatedAt || c.createdAt) }}</div>
            </div>
            <button class="conv-del" type="button" title="删除对话" aria-label="删除对话" @click.stop="removeConversation(c)">
              <Trash2 :size="13" />
            </button>
          </div>
        </template>
      </div>
    </aside>

    <section class="chat-panel panel">
      <header class="chat-head">
        <div class="grow" style="min-width: 0">
          <h2 class="clamp-1">{{ activeConv?.title || '新对话' }}</h2>
          <div class="context-row">
            <label class="ctx-select">
              <Link2 :size="13" />
              <span>关联计划</span>
              <select v-model="selectedPlanId">
                <option :value="null">不指定</option>
                <option v-for="p in plans" :key="p.id" :value="p.id">{{ p.title }}</option>
              </select>
            </label>
            <span v-if="resourceId" class="tag tag-green">基于当前资源提问</span>
            <span class="tiny muted context-hint">回答会结合学习画像与知识库片段</span>
          </div>
        </div>
      </header>

      <div ref="scrollEl" class="messages">
        <div v-if="loadingMessages" class="col" style="gap: 14px; padding: 8px 4px">
          <div class="skeleton" style="height: 58px; width: 62%"></div>
          <div class="skeleton" style="height: 110px; width: 84%"></div>
        </div>
        <div v-else-if="!messages.length" class="chat-welcome">
          <div class="welcome-mark"><BrandMark /></div>
          <h3>今天想弄懂哪个知识点？</h3>
          <p>直接描述卡住你的地方，或者从下面的计算机课程问题开始。</p>
          <div class="suggestions">
            <button v-for="s in suggestions" :key="s" type="button" class="suggestion" @click="send(s)">
              <span>{{ s }}</span>
              <ArrowUpRight :size="14" />
            </button>
          </div>
        </div>
        <template v-else>
          <div v-for="(m, idx) in messages" :key="m.id || `m-${idx}`" class="msg-row" :class="m.role">
            <div v-if="m.role === 'assistant'" class="msg-avatar"><BrandMark /></div>
            <div class="msg-main">
              <div class="msg-bubble" :class="{ user: m.role === 'user' }">
                <template v-if="m.role === 'assistant'">
                  <div v-if="m.content" class="md-body" v-html="renderMarkdown(m.content)"></div>
                  <span v-if="m.streaming && !m.content" class="typing" aria-label="正在组织回答"><i></i><i></i><i></i></span>
                  <span v-if="m.streaming && m.content" class="stream-cursor"></span>
                  <span v-if="m.aborted" class="aborted-note">已停止生成</span>
                </template>
                <template v-else>{{ m.content }}</template>
              </div>
              <div v-if="m.role === 'assistant' && m.citations?.length" class="citations">
                <span class="tiny muted">参考来源</span>
                <span v-for="c in m.citations" :key="c.index" class="citation">[{{ c.index }}] {{ c.documentTitle }}</span>
              </div>
              <div v-if="m.role === 'assistant' && m.usage?.totalTokens" class="msg-meta">本次回答使用 {{ m.usage.totalTokens }} tokens</div>
            </div>
          </div>
          <div v-if="streaming" class="stage-line">
            <LoaderCircle class="spin" :size="13" />
            <span>{{ stageText }}</span>
            <span class="stage-steps">
              <span v-for="(s, i) in stages" :key="s.code + i" :class="{ current: i === stages.length - 1 }">{{ s.label }}</span>
            </span>
          </div>
          <div v-if="failedContent" class="chat-error">
            <CircleAlert :size="15" />
            <div class="grow">{{ failedError || '回答生成失败，请重试' }}</div>
            <button class="btn btn-secondary btn-sm" type="button" @click="retryFailed">重新发送</button>
          </div>
        </template>
      </div>

      <footer class="composer">
        <div class="composer-box">
          <textarea
            ref="inputEl"
            v-model="draft"
            rows="2"
            maxlength="4000"
            :disabled="streaming"
            placeholder="输入你的问题，Enter 发送，Shift + Enter 换行"
            @keydown="onKeydown"
            @input="autoResize"
          ></textarea>
          <div class="composer-foot">
            <span class="tiny muted">{{ draft.length }}/4000</span>
            <button v-if="streaming" class="btn btn-secondary btn-sm" type="button" @click="stopStream">
              <Square :size="13" /> 停止生成
            </button>
            <button v-else class="btn btn-primary btn-sm" type="button" :disabled="!draft.trim()" @click="send()">
              <SendHorizonal :size="14" /> 发送
            </button>
          </div>
        </div>
      </footer>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  ArrowUpRight, CircleAlert, Link2, LoaderCircle, MessageSquareText, Plus,
  SendHorizonal, Square, Trash2
} from 'lucide-vue-next'
import BrandMark from '@/components/BrandMark.vue'
import { api } from '@/api'
import { renderMarkdown } from '@/utils/markdown'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const ui = useUiStore()

const conversations = ref<any[]>([])
const loadingConvs = ref(true)
const convError = ref('')
const activeId = ref<number | null>(null)
const messages = ref<any[]>([])
const loadingMessages = ref(false)
const plans = ref<any[]>([])
const selectedPlanId = ref<number | null>(null)

const draft = ref('')
const streaming = ref(false)
const stages = ref<any[]>([])
const failedContent = ref('')
const failedError = ref('')
const scrollEl = ref<HTMLElement | null>(null)
const inputEl = ref<HTMLTextAreaElement | null>(null)
let abortController: AbortController | null = null

const suggestions = [
  '解释二叉树三种遍历的区别，并举一个例子',
  '给我出一道 TCP 三次握手的简答题',
  '帮我安排今天 45 分钟的复习内容',
  '用通俗的话讲清楚进程和线程的区别'
]

const activeConv = computed(() => conversations.value.find((c: any) => c.id === activeId.value) || null)
const resourceId = computed(() => {
  const raw = route.query.resourceId
  const n = typeof raw === 'string' ? Number(raw) : 0
  return Number.isFinite(n) && n > 0 ? n : null
})
const stageText = computed(() => {
  if (!stages.value.length) return '正在连接学习助手'
  const last = stages.value[stages.value.length - 1]
  return `${last.label}…`
})

onMounted(async () => {
  const planFromQuery = Number(route.query.planId)
  if (Number.isFinite(planFromQuery) && planFromQuery > 0) selectedPlanId.value = planFromQuery

  await Promise.all([loadConversations(), loadPlans()])

  const q = typeof route.query.q === 'string' ? route.query.q.trim() : ''
  if (q) {
    await send(q)
  } else if (conversations.value.length) {
    await selectConversation(conversations.value[0])
  } else {
    activeId.value = null
    messages.value = []
  }
})

onBeforeUnmount(() => {
  abortController?.abort()
})

async function loadPlans() {
  try {
    plans.value = await api.plans.list()
  } catch {
    plans.value = []
  }
}

async function loadConversations(silent = false) {
  if (!silent) loadingConvs.value = true
  convError.value = ''
  try {
    conversations.value = await api.chat.conversations()
  } catch (e: any) {
    convError.value = e?.message || '对话列表加载失败'
  } finally {
    loadingConvs.value = false
  }
}

function normalizeMessage(m: any) {
  let citations = m.citations
  if (!citations && typeof m.citationsJson === 'string' && m.citationsJson) {
    try {
      citations = JSON.parse(m.citationsJson)
    } catch {
      citations = []
    }
  }
  return { ...m, citations: citations || [], streaming: false }
}

async function selectConversation(conv: any) {
  if (streaming.value) return
  activeId.value = conv.id
  selectedPlanId.value = conv.planId || null
  failedContent.value = ''
  failedError.value = ''
  loadingMessages.value = true
  messages.value = []
  try {
    const list = await api.chat.messages(conv.id)
    messages.value = (list || []).map(normalizeMessage)
    await scrollToBottom()
  } catch (e: any) {
    ui.error(e?.message || '消息加载失败')
  } finally {
    loadingMessages.value = false
  }
}

function newConversation() {
  if (streaming.value) {
    ui.info('请先等待当前回答完成，或点击停止生成')
    return
  }
  activeId.value = null
  messages.value = []
  failedContent.value = ''
  failedError.value = ''
  draft.value = ''
  if (!route.query.planId) selectedPlanId.value = null
  nextTick(() => inputEl.value?.focus())
}

async function removeConversation(conv: any) {
  if (streaming.value) {
    ui.info('回答生成中，暂时不能删除对话')
    return
  }
  if (!window.confirm(`确定删除对话「${conv.title || '新对话'}」吗？`)) return
  try {
    await api.chat.remove(conv.id)
    ui.success('对话已删除')
    await loadConversations(true)
    if (activeId.value === conv.id) {
      if (conversations.value.length) await selectConversation(conversations.value[0])
      else newConversation()
    }
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  }
}

function autoResize() {
  const el = inputEl.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 148)}px`
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    if (!streaming.value) send()
  }
}

async function scrollToBottom() {
  await nextTick()
  const el = scrollEl.value
  if (el) el.scrollTop = el.scrollHeight
}

async function ensureConversation(firstContent: string): Promise<number> {
  if (activeId.value) return activeId.value
  const conv = await api.chat.create({ planId: selectedPlanId.value, title: '新对话' })
  activeId.value = conv.id
  conversations.value.unshift(conv)
  return conv.id
}

async function send(text?: string) {
  const content = (text !== undefined ? text : draft.value).trim()
  if (!content || streaming.value) return
  if (content.length > 4000) {
    ui.error('单次提问最多 4000 字')
    return
  }
  if (text === undefined) {
    draft.value = ''
    autoResize()
  }
  failedContent.value = ''
  failedError.value = ''
  stages.value = []
  streaming.value = true

  messages.value.push({ id: `local-u-${Date.now()}`, role: 'user', content, citations: [] })
  const assistantMsg = reactive<any>({
    id: `local-a-${Date.now()}`,
    role: 'assistant',
    content: '',
    citations: [],
    streaming: true,
    aborted: false
  })
  messages.value.push(assistantMsg)
  await scrollToBottom()

  const controller = new AbortController()
  abortController = controller
  let doneReceived = false

  const handleBlock = (block: string) => {
    if (!block.trim()) return
    let event = 'message'
    const dataLines: string[] = []
    for (const line of block.split('\n')) {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) dataLines.push(line.slice(5).replace(/^ /, ''))
    }
    if (!dataLines.length) return
    let payload: any
    try {
      payload = JSON.parse(dataLines.join('\n'))
    } catch {
      return
    }
    if (event === 'stage') {
      const exist = stages.value.findIndex((s: any) => s.code === payload.code)
      if (exist >= 0) stages.value[exist] = payload
      else stages.value.push(payload)
    } else if (event === 'delta') {
      assistantMsg.content += payload.text || ''
      scrollToBottom()
    } else if (event === 'done') {
      assistantMsg.id = payload.messageId || assistantMsg.id
      assistantMsg.citations = payload.citations || []
      assistantMsg.usage = payload.usage || null
      assistantMsg.streaming = false
      doneReceived = true
    } else if (event === 'error') {
      throw new Error(payload.message || '回答生成失败')
    }
  }

  try {
    const conversationId = await ensureConversation(content)
    const token = localStorage.getItem('zhilan_token')
    const resp = await fetch(`/api/chat/conversations/${conversationId}/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: JSON.stringify({ content, planId: selectedPlanId.value, resourceId: resourceId.value }),
      signal: controller.signal
    })

    if (!resp.ok) {
      let message = resp.status === 401 ? '登录状态已过期，请重新登录' : `请求失败（${resp.status}）`
      try {
        const json = await resp.json()
        if (json?.message) message = json.message
      } catch {
        /* 非 JSON 错误响应 */
      }
      throw new Error(message)
    }
    if (!resp.body) throw new Error('当前浏览器不支持流式响应')

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      buffer = buffer.replace(/\r\n/g, '\n')
      let sep = buffer.indexOf('\n\n')
      while (sep >= 0) {
        const block = buffer.slice(0, sep)
        buffer = buffer.slice(sep + 2)
        handleBlock(block)
        sep = buffer.indexOf('\n\n')
      }
    }
    buffer += decoder.decode()
    if (buffer.trim()) handleBlock(buffer.replace(/\r\n/g, '\n'))

    if (!doneReceived) {
      if (controller.signal.aborted) {
        // 用户主动停止
      } else if (assistantMsg.content) {
        assistantMsg.streaming = false
      } else {
        throw new Error('连接中断，未收到回答内容')
      }
    }
    assistantMsg.streaming = false
    await loadConversations(true)
  } catch (err: any) {
    assistantMsg.streaming = false
    if (err?.name === 'AbortError' || controller.signal.aborted) {
      assistantMsg.aborted = true
      if (!assistantMsg.content) {
        messages.value = messages.value.filter((m: any) => m !== assistantMsg)
      }
    } else {
      assistantMsg.aborted = true
      if (!assistantMsg.content) {
        messages.value = messages.value.filter((m: any) => m !== assistantMsg)
      }
      failedContent.value = content
      failedError.value = err?.message || '回答生成失败，请稍后重试'
      if (err?.message?.includes('401')) {
        // http 拦截器不处理 fetch，这里引导刷新登录
        setTimeout(() => location.assign('/login'), 800)
      }
    }
  } finally {
    streaming.value = false
    stages.value = []
    abortController = null
    await scrollToBottom()
  }
}

function stopStream() {
  abortController?.abort()
}

function retryFailed() {
  if (streaming.value || !failedContent.value) return
  send(failedContent.value)
}

function relativeTime(value?: string) {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return ''
  const diff = Date.now() - d.getTime()
  if (diff < 60_000) return '刚刚'
  if (diff < 3_600_000) return `${Math.floor(diff / 60_000)} 分钟前`
  if (diff < 86_400_000) return `${Math.floor(diff / 3_600_000)} 小时前`
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getMonth() + 1}/${d.getDate()} ${p(d.getHours())}:${p(d.getMinutes())}`
}
</script>

<style scoped>
.chat-layout {
  display: grid;
  grid-template-columns: 256px minmax(0, 1fr);
  gap: 14px;
  height: calc(100dvh - 136px);
  min-height: 540px;
}
.conv-panel {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-height: 0;
}
.conv-head { padding: 12px; border-bottom: 1px solid var(--line); }
.conv-list { flex: 1; overflow-y: auto; padding: 10px; }
.conv-empty { padding: 26px 8px; text-align: center; font-size: 12.5px; color: var(--muted); line-height: 1.8; display: flex; flex-direction: column; align-items: center; gap: 10px; }
.conv-item {
  display: flex; align-items: center; gap: 9px;
  padding: 9px 9px; border-radius: 8px; cursor: pointer; margin-bottom: 4px;
  border: 1px solid transparent; transition: background .15s, border-color .15s;
}
.conv-item:hover { background: #f6f2e9; }
.conv-item.active { background: var(--pine-soft); border-color: #c9dfd3; }
.conv-icon { color: #7d8d84; flex: 0 0 14px; }
.conv-item.active .conv-icon { color: var(--pine-dark); }
.conv-title { font-size: 12.5px; font-weight: 600; color: #2a3831; line-height: 1.4; }
.conv-time { font-size: 11px; color: var(--muted-2); margin-top: 2px; }
.conv-del {
  border: 0; background: transparent; color: #a39c8d; padding: 4px; border-radius: 5px;
  opacity: 0; transition: opacity .15s, color .15s, background .15s;
}
.conv-item:hover .conv-del, .conv-del:focus-visible { opacity: 1; }
.conv-del:hover { color: var(--red); background: var(--red-soft); }

.chat-panel { display: flex; flex-direction: column; min-width: 0; min-height: 0; overflow: hidden; }
.chat-head {
  padding: 13px 18px; border-bottom: 1px solid var(--line);
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  background: #fcfaf5;
}
.chat-head h2 { font-family: var(--font-serif); font-size: 18px; line-height: 1.4; }
.context-row { display: flex; align-items: center; flex-wrap: wrap; gap: 9px; margin-top: 6px; }
.ctx-select {
  display: inline-flex; align-items: center; gap: 5px;
  font-size: 12px; color: var(--muted);
}
.ctx-select select {
  border: 1px solid var(--line); background: #fffefb; border-radius: 6px;
  padding: 3px 6px; font-size: 12px; color: var(--ink); max-width: 190px;
}
.context-hint { margin-left: 2px; }

.messages {
  flex: 1; overflow-y: auto; padding: 20px 20px 12px;
  background:
    radial-gradient(circle at 20% 0%, rgba(231, 241, 235, 0.55), transparent 38%),
    #fffefb;
}
.chat-welcome {
  max-width: 560px; margin: 5vh auto 0; text-align: center;
  display: flex; flex-direction: column; align-items: center;
}
.welcome-mark { width: 52px; height: 52px; filter: drop-shadow(0 10px 18px rgba(36, 91, 73, .16)); }
.chat-welcome h3 { font-family: var(--font-serif); font-size: 22px; margin-top: 14px; }
.chat-welcome p { font-size: 13px; color: var(--muted); margin-top: 7px; line-height: 1.7; }
.suggestions { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 20px; width: 100%; }
.suggestion {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  text-align: left; border: 1px solid var(--line); background: #fbf9f3; color: #3c4b44;
  border-radius: 9px; padding: 10px 12px; font-size: 12.5px; line-height: 1.5;
  transition: border-color .15s, background .15s;
}
.suggestion svg { flex: 0 0 14px; color: #9aa69f; }
.suggestion:hover { border-color: var(--pine); background: var(--pine-soft); color: var(--pine-dark); }

.msg-row { display: flex; gap: 10px; margin-bottom: 18px; }
.msg-row.user { justify-content: flex-end; }
.msg-avatar { width: 30px; height: 30px; flex: 0 0 30px; margin-top: 2px; }
.msg-main { max-width: 84%; min-width: 0; }
.msg-row.user .msg-main { max-width: 78%; }
.msg-bubble {
  border-radius: 12px 12px 12px 4px; padding: 11px 14px;
  background: #f7f3ea; border: 1px solid #eae3d5;
  font-size: 13.5px; line-height: 1.75; color: #26332c;
  overflow-wrap: anywhere;
}
.msg-bubble.user {
  background: #234f3f; border-color: #234f3f; color: #fff;
  border-radius: 12px 12px 4px 12px; white-space: pre-wrap;
}
.msg-meta { font-size: 11px; color: var(--muted-2); margin-top: 5px; padding-left: 2px; }
.citations { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin-top: 8px; }
.citation {
  font-size: 11.5px; color: #3f5a4d; background: #edf4ef;
  border: 1px solid #d3e2d8; border-radius: 5px; padding: 2px 7px;
}
:deep(.md-body) { font-size: 13.5px; line-height: 1.78; }
:deep(.md-body > :first-child) { margin-top: 0; }
:deep(.md-body > :last-child) { margin-bottom: 0; }
:deep(.md-body p) { margin: 0 0 9px; }
:deep(.md-body h2), :deep(.md-body h3), :deep(.md-body h4), :deep(.md-body h5) { font-size: 14px; font-weight: 700; margin: 14px 0 7px; color: #1d2a23; }
:deep(.md-body ul), :deep(.md-body ol) { margin: 4px 0 10px; padding-left: 20px; }
:deep(.md-body li) { margin-bottom: 4px; }
:deep(.md-body ul) { list-style: disc; }
:deep(.md-body ol) { list-style: decimal; }
:deep(.md-body code) {
  font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px;
  background: #ece6d9; color: #5a3f1f; padding: 1px 5px; border-radius: 4px;
}
:deep(.md-body .md-code) { margin: 9px 0; border-radius: 9px; overflow: hidden; background: #1f2b26; border: 1px solid #17211d; }
:deep(.md-body .md-code-bar) { padding: 6px 12px; background: #19231f; color: #93a59c; font-size: 11px; font-family: 'JetBrains Mono', Consolas, monospace; }
:deep(.md-body .md-code pre) { margin: 0; padding: 11px 12px; overflow-x: auto; }
:deep(.md-body .md-code code) { background: transparent; color: #dce8e1; padding: 0; font-size: 12px; line-height: 1.65; }
:deep(.md-body blockquote) { margin: 8px 0; padding: 6px 11px; border-left: 3px solid #b9d0c2; background: #f1f6f2; color: #4a5c52; font-size: 13px; }
:deep(.md-body hr) { border: 0; border-top: 1px solid #e5dfd2; margin: 12px 0; }
:deep(.md-body strong) { font-weight: 700; color: #17241d; }

.typing { display: inline-flex; gap: 4px; padding: 4px 2px; }
.typing i { width: 6px; height: 6px; border-radius: 50%; background: #7d9487; animation: blink 1.2s infinite ease-in-out; }
.typing i:nth-child(2) { animation-delay: .18s; }
.typing i:nth-child(3) { animation-delay: .36s; }
@keyframes blink { 0%, 80%, 100% { opacity: .25; transform: translateY(0); } 40% { opacity: 1; transform: translateY(-3px); } }
.stream-cursor { display: inline-block; width: 6px; height: 14px; background: var(--pine); margin-left: 2px; vertical-align: -2px; animation: cursor 1s steps(2) infinite; }
@keyframes cursor { 50% { opacity: 0; } }
.aborted-note { display: block; font-size: 11.5px; color: var(--muted-2); margin-top: 6px; }

.stage-line { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--muted); padding: 2px 42px 10px; flex-wrap: wrap; }
.stage-line svg { color: var(--pine); }
.stage-steps { display: inline-flex; gap: 4px; color: var(--muted-2); }
.stage-steps span { opacity: .55; }
.stage-steps span.current { opacity: 1; color: var(--pine-dark); }

.chat-error {
  display: flex; align-items: center; gap: 8px; margin: 0 0 12px 40px;
  padding: 9px 11px; border-radius: 8px; background: var(--red-soft);
  border: 1px solid #efc9c0; color: #8d3529; font-size: 12.5px;
}
.chat-error svg { flex: 0 0 15px; }

.composer { border-top: 1px solid var(--line); padding: 12px 16px 14px; background: #fcfaf5; }
.composer-box {
  border: 1px solid #d7d0c1; border-radius: 12px; background: #fff;
  padding: 10px 12px 8px; transition: border-color .15s, box-shadow .15s;
}
.composer-box:focus-within { border-color: var(--pine); box-shadow: 0 0 0 3px rgba(36, 91, 73, .1); }
.composer textarea {
  width: 100%; resize: none; border: 0; outline: none; background: transparent;
  font-size: 13.5px; line-height: 1.65; color: #1d2822; min-height: 42px; max-height: 148px;
}
.composer textarea::placeholder { color: #9aa59e; }
.composer-foot { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-top: 4px; }

@media (max-width: 900px) {
  .chat-layout { grid-template-columns: 1fr; height: auto; min-height: 0; }
  .conv-panel { max-height: 190px; }
  .conv-list { display: flex; gap: 6px; overflow-x: auto; padding: 8px; }
  .conv-item { min-width: 170px; margin-bottom: 0; }
  .conv-empty { padding: 10px; }
  .chat-panel { height: calc(100dvh - 300px); min-height: 520px; }
}
@media (max-width: 560px) {
  .suggestions { grid-template-columns: 1fr; }
  .msg-main { max-width: 92%; }
  .msg-row.user .msg-main { max-width: 90%; }
  .messages { padding: 14px 12px 10px; }
  .context-hint { display: none; }
}
</style>
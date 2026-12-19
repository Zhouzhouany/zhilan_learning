<template>
  <div>
    <div class="page-head">
      <div>
        <h1>管理后台</h1>
        <p>查看平台运行数据、管理用户与课程知识库，并追踪 AI 用量。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-secondary" type="button" @click="refreshCurrent"><RefreshCw :size="15" /> 刷新当前页</button>
      </div>
    </div>

    <div class="ad-tabs" role="tablist" aria-label="管理后台栏目">
      <button v-for="t in tabs" :key="t.value" type="button" role="tab" class="ad-tab" :class="{ active: tab === t.value }" :aria-selected="tab === t.value" @click="switchTab(t.value)">
        <component :is="t.icon" :size="15" /> {{ t.label }}
      </button>
    </div>

    <!-- 概览与 AI 用量 -->
    <div v-if="tab === 'overview'">
      <div v-if="statsLoading" class="grid" style="gap: 14px">
        <div class="stat-grid"><div v-for="i in 4" :key="i" class="skeleton" style="height: 92px"></div></div>
        <div class="skeleton" style="height: 280px"></div>
      </div>
      <div v-else-if="statsError" class="panel card-pad">
        <EmptyState title="统计数据加载失败" :description="statsError" :icon="CircleAlert">
          <button class="btn btn-primary" type="button" @click="loadStats">重试</button>
        </EmptyState>
      </div>
      <template v-else-if="stats">
        <div class="stat-grid">
          <div class="stat-card">
            <div class="label"><Users :size="14" /> 注册用户</div>
            <div class="value">{{ stats.userCount ?? 0 }}<small>人</small></div>
            <div class="hint">含管理员与学习者账号</div>
          </div>
          <div class="stat-card">
            <div class="label"><BookOpenText :size="14" /> 学习资源</div>
            <div class="value">{{ stats.resourceCount ?? 0 }}<small>份</small></div>
            <div class="hint">另有 {{ stats.planCount ?? 0 }} 份学习计划</div>
          </div>
          <div class="stat-card">
            <div class="label"><LibraryBig :size="14" /> 知识库</div>
            <div class="value">{{ stats.documentCount ?? 0 }}<small>篇文档</small></div>
            <div class="hint">已切分为 {{ stats.chunkCount ?? 0 }} 个检索片段</div>
          </div>
          <div class="stat-card">
            <div class="label"><Cpu :size="14" /> 今日 AI 用量</div>
            <div class="value">{{ stats.todayCalls ?? 0 }}<small>次调用</small></div>
            <div class="hint">消耗 {{ fmtNum(stats.todayTokens) }} tokens · 累计 {{ fmtNum(stats.totalTokens) }}</div>
          </div>
        </div>

        <div class="ad-grid mt-16">
          <section class="panel">
            <div class="panel-head">
              <div><h2>各场景 AI 调用</h2><p>按 token 消耗从高到低排列</p></div>
            </div>
            <div class="panel-body">
              <div v-if="!sceneUsage.length" class="empty" style="padding: 28px 10px">
                <div class="empty-icon"><Cpu :size="20" /></div>
                <h3>还没有 AI 调用记录</h3>
                <p>学生使用 AI 助手、生成资源或分析画像后，这里会显示各场景用量。</p>
              </div>
              <div v-else class="scene-list">
                <div v-for="s in sceneUsage" :key="s.scene" class="scene-row">
                  <div class="row between" style="gap: 10px">
                    <span class="scene-name">{{ sceneLabel(s.scene) }}</span>
                    <span class="tiny muted">{{ s.calls }} 次 · {{ fmtNum(s.tokens) }} tokens</span>
                  </div>
                  <div class="scene-bar"><span :style="{ width: `${scenePercent(s.tokens)}%` }"></span></div>
                </div>
              </div>
            </div>
          </section>

          <section class="panel">
            <div class="panel-head">
              <div><h2>最近调用明细</h2><p>最近 10 条 AI 使用记录</p></div>
            </div>
            <div class="panel-body flush">
              <div v-if="!recentUsage.length" class="empty" style="padding: 36px 12px">
                <div class="empty-icon"><History :size="20" /></div>
                <h3>暂无调用明细</h3>
                <p>产生 AI 调用后会自动记录模型、耗时与 token。</p>
              </div>
              <div v-else class="table-wrap">
                <table class="table">
                  <thead>
                    <tr><th>时间</th><th>用户</th><th>场景</th><th>Tokens</th><th>耗时</th><th>结果</th></tr>
                  </thead>
                  <tbody>
                    <tr v-for="u in recentUsage" :key="u.id">
                      <td class="nowrap">{{ formatDateTime(u.createdAt) }}</td>
                      <td>{{ u.nickname || '—' }}</td>
                      <td><span class="tag tag-gray">{{ sceneLabel(u.scene) }}</span></td>
                      <td>{{ fmtNum(u.totalTokens) }}</td>
                      <td>{{ u.durationMs != null ? `${u.durationMs} ms` : '—' }}</td>
                      <td><span class="tag" :class="u.success ? 'tag-green' : 'tag-red'">{{ u.success ? '成功' : '失败' }}</span></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </section>
        </div>
      </template>
    </div>

    <!-- 用户管理 -->
    <div v-else-if="tab === 'users'">
      <div class="panel">
        <div class="panel-head">
          <div><h2>用户管理</h2><p>共 {{ userTotal }} 个账号，可停用或重新启用普通用户</p></div>
          <form class="search-box" @submit.prevent="searchUsers">
            <Search :size="15" />
            <input v-model.trim="userKeywordInput" type="search" placeholder="搜索账号或昵称" aria-label="搜索用户" />
            <button type="submit" class="btn btn-secondary btn-sm">搜索</button>
          </form>
        </div>
        <div class="panel-body flush">
          <div v-if="usersLoading" class="pad-16 col" style="gap: 10px">
            <div v-for="i in 5" :key="i" class="skeleton" style="height: 42px"></div>
          </div>
          <EmptyState v-else-if="usersError" title="用户列表加载失败" :description="usersError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadUsers">重试</button>
          </EmptyState>
          <EmptyState v-else-if="!users.length" title="没有找到用户" :description="userKeyword ? `没有匹配「${userKeyword}」的账号。` : '平台还没有注册用户。'" :icon="Users">
            <button v-if="userKeyword" class="btn btn-secondary" type="button" @click="clearUserSearch">清空搜索</button>
          </EmptyState>
          <div v-else class="table-wrap">
            <table class="table">
              <thead>
                <tr><th>用户</th><th>账号</th><th>角色</th><th>邮箱</th><th>状态</th><th>注册时间</th><th style="text-align: right">操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="u in users" :key="u.id">
                  <td><strong class="cell-strong">{{ u.nickname || '未设置昵称' }}</strong></td>
                  <td class="mono">{{ u.username }}</td>
                  <td><span class="tag" :class="u.role === 'ADMIN' ? 'tag-amber' : 'tag-gray'">{{ u.role === 'ADMIN' ? '管理员' : '学习者' }}</span></td>
                  <td>{{ u.email || '—' }}</td>
                  <td><span class="tag" :class="u.status === 1 ? 'tag-green' : 'tag-red'">{{ u.status === 1 ? '启用' : '已停用' }}</span></td>
                  <td class="nowrap">{{ formatDateTime(u.createdAt) }}</td>
                  <td style="text-align: right">
                    <button class="btn btn-sm" :class="u.status === 1 ? 'btn-danger' : 'btn-secondary'" type="button" :disabled="statusBusyId === u.id || u.id === auth.user?.id" :title="u.id === auth.user?.id ? '不能停用当前登录账号' : ''" @click="toggleUserStatus(u)">
                      <LoaderCircle v-if="statusBusyId === u.id" class="spin" :size="13" />
                      {{ u.status === 1 ? '停用' : '启用' }}
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
        <div v-if="!usersLoading && users.length" class="pager">
          <span class="small muted">第 {{ userPage }} / {{ userPages }} 页 · 共 {{ userTotal }} 人</span>
          <div class="row" style="gap: 8px">
            <button class="btn btn-secondary btn-sm" type="button" :disabled="userPage <= 1" @click="goUserPage(userPage - 1)">上一页</button>
            <button class="btn btn-secondary btn-sm" type="button" :disabled="userPage >= userPages" @click="goUserPage(userPage + 1)">下一页</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 知识库 -->
    <div v-else-if="tab === 'kb'">
      <div class="ad-grid">
        <section class="panel">
          <div class="panel-head">
            <div><h2>上传课程文档</h2><p>支持 PDF、DOCX、MD、TXT，单个文件不超过 20MB</p></div>
          </div>
          <div class="panel-body">
            <form class="col" style="gap: 12px" @submit.prevent="uploadDoc">
              <div class="field">
                <label for="kb-file">选择文件</label>
                <input id="kb-file" ref="fileInputEl" type="file" accept=".pdf,.docx,.md,.txt" class="file-input" @change="onFileChange" />
                <span v-if="selectedFile" class="hint">已选择：{{ selectedFile.name }}（{{ formatSize(selectedFile.size) }}）</span>
              </div>
              <div class="field">
                <label for="kb-title">文档标题（可选，默认取文件名）</label>
                <input id="kb-title" v-model.trim="uploadTitle" class="input" maxlength="150" placeholder="例如：数据结构课程讲义·树与二叉树" />
              </div>
              <div v-if="uploadError" class="form-alert"><CircleAlert :size="15" /> {{ uploadError }}</div>
              <div class="row" style="gap: 8px">
                <button class="btn btn-primary" type="submit" :disabled="uploading">
                  <LoaderCircle v-if="uploading" class="spin" :size="15" />
                  <Upload v-else :size="15" />
                  {{ uploading ? '正在解析并入库' : '上传并切分入库' }}
                </button>
                <button v-if="selectedFile" class="btn btn-ghost" type="button" :disabled="uploading" @click="resetUpload">清空</button>
              </div>
              <p class="tiny muted" style="line-height: 1.7">上传后会自动提取文字并按段落切分，供 AI 助手检索并标注来源。</p>
            </form>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div><h2>检索测试</h2><p>检查知识库片段能否被问题命中</p></div>
          </div>
          <div class="panel-body">
            <form class="row" style="gap: 8px" @submit.prevent="searchKb">
              <input v-model.trim="kbQuery" class="input" placeholder="例如：二叉树的中序遍历" maxlength="200" />
              <button class="btn btn-primary" type="submit" :disabled="kbSearching">
                <LoaderCircle v-if="kbSearching" class="spin" :size="15" />
                <Search v-else :size="15" /> 检索
              </button>
            </form>
            <div v-if="kbSearchError" class="form-alert" style="margin-top: 10px"><CircleAlert :size="15" /> {{ kbSearchError }}</div>
            <div v-else-if="kbSearched && !kbResults.length" class="tiny muted" style="margin-top: 12px; line-height: 1.7">没有检索到相关片段，可能知识库里还没有对应内容。</div>
            <div v-if="kbResults.length" class="kb-hits">
              <div v-for="(h, i) in kbResults" :key="h.chunkId || i" class="kb-hit">
                <div class="row between" style="gap: 8px"><strong>[{{ i + 1 }}] {{ h.documentTitle || '未命名文档' }}</strong><span v-if="h.score != null" class="tiny muted">相关度 {{ Number(h.score).toFixed(2) }}</span></div>
                <p>{{ h.content }}</p>
              </div>
            </div>
          </div>
        </section>
      </div>

      <div class="panel mt-16">
        <div class="panel-head">
          <div><h2>知识库文档</h2><p>共 {{ documents.length }} 篇 · {{ documentChunks }} 个片段</p></div>
          <button class="btn btn-secondary btn-sm" type="button" @click="loadDocs"><RefreshCw :size="14" /> 刷新</button>
        </div>
        <div class="panel-body flush">
          <div v-if="docsLoading" class="pad-16 col" style="gap: 10px">
            <div v-for="i in 4" :key="i" class="skeleton" style="height: 42px"></div>
          </div>
          <EmptyState v-else-if="docsError" title="文档列表加载失败" :description="docsError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadDocs">重试</button>
          </EmptyState>
          <EmptyState v-else-if="!documents.length" title="知识库还没有文档" description="上传一份课程讲义或笔记，AI 助手回答时就会优先引用这些内容。" :icon="LibraryBig" />
          <div v-else class="table-wrap">
            <table class="table">
              <thead>
                <tr><th>标题</th><th>文件</th><th>类型</th><th>大小</th><th>片段数</th><th>状态</th><th>上传时间</th><th style="text-align: right">操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="d in documents" :key="d.id">
                  <td><strong class="cell-strong">{{ d.title }}</strong></td>
                  <td class="tiny muted">{{ d.filename }}</td>
                  <td><span class="tag tag-gray">{{ d.fileType }}</span></td>
                  <td class="nowrap">{{ formatSize(d.size) }}</td>
                  <td>{{ d.chunkCount ?? 0 }}</td>
                  <td><span class="tag" :class="d.status === 'READY' ? 'tag-green' : 'tag-amber'">{{ statusLabel(d.status) }}</span></td>
                  <td class="nowrap">{{ formatDateTime(d.createdAt) }}</td>
                  <td style="text-align: right">
                    <button class="icon-btn" type="button" title="删除文档" aria-label="删除文档" :disabled="docBusyId === d.id" @click="removeDoc(d)"><Trash2 :size="15" /></button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <!-- 操作日志 -->
    <div v-else-if="tab === 'logs'">
      <div class="panel">
        <div class="panel-head">
          <div><h2>操作日志</h2><p>共 {{ logTotal }} 条关键操作记录，按时间倒序</p></div>
          <button class="btn btn-secondary btn-sm" type="button" @click="loadLogs"><RefreshCw :size="14" /> 刷新</button>
        </div>
        <div class="panel-body flush">
          <div v-if="logsLoading" class="pad-16 col" style="gap: 10px">
            <div v-for="i in 6" :key="i" class="skeleton" style="height: 40px"></div>
          </div>
          <EmptyState v-else-if="logsError" title="操作日志加载失败" :description="logsError" :icon="CircleAlert">
            <button class="btn btn-primary" type="button" @click="loadLogs">重试</button>
          </EmptyState>
          <EmptyState v-else-if="!logs.length" title="还没有操作日志" description="登录、生成资源、完成练习等关键操作会自动记录在这里。" :icon="History" />
          <div v-else class="table-wrap">
            <table class="table">
              <thead>
                <tr><th>时间</th><th>用户</th><th>模块</th><th>动作</th><th>详情</th></tr>
              </thead>
              <tbody>
                <tr v-for="l in logs" :key="l.id">
                  <td class="nowrap">{{ formatDateTime(l.createdAt) }}</td>
                  <td>{{ l.nickname || (l.userId ? `用户 #${l.userId}` : '系统') }}</td>
                  <td><span class="tag tag-gray">{{ l.module }}</span></td>
                  <td class="mono">{{ l.action }}</td>
                  <td class="detail-cell">{{ l.detail }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
        <div v-if="!logsLoading && logs.length" class="pager">
          <span class="small muted">第 {{ logPage }} / {{ logPages }} 页 · 共 {{ logTotal }} 条</span>
          <div class="row" style="gap: 8px">
            <button class="btn btn-secondary btn-sm" type="button" :disabled="logPage <= 1" @click="goLogPage(logPage - 1)">上一页</button>
            <button class="btn btn-secondary btn-sm" type="button" :disabled="logPage >= logPages" @click="goLogPage(logPage + 1)">下一页</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  BookOpenText, CircleAlert, Cpu, History, LayoutDashboard, LibraryBig,
  LoaderCircle, RefreshCw, Search, Trash2, Upload, Users
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDateTime, statusLabel } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

type AdminTab = 'overview' | 'users' | 'kb' | 'logs'
const tabs = [
  { value: 'overview' as const, label: '概览与 AI 用量', icon: LayoutDashboard },
  { value: 'users' as const, label: '用户管理', icon: Users },
  { value: 'kb' as const, label: '课程知识库', icon: LibraryBig },
  { value: 'logs' as const, label: '操作日志', icon: History }
]
const sceneLabels: Record<string, string> = {
  chat: 'AI 助手对话',
  profile: '画像分析',
  graph: '知识图谱抽取',
  reviewer: '资源质量审查',
  explain: '错题讲解',
  'resource:ARTICLE': '生成图文讲义',
  'resource:QUIZ': '生成分层练习',
  'resource:MINDMAP': '生成思维导图',
  'resource:ANIMATION': '生成教学动画',
  'resource:PODCAST': '生成播客稿',
  'resource:VIDEO_COURSE': '生成视频课程',
  'resource:FLASHCARD': '生成记忆闪卡'
}

const auth = useAuthStore()
const ui = useUiStore()
const tab = ref<AdminTab>('overview')

/* 概览 */
const stats = ref<any>(null)
const statsLoading = ref(true)
const statsError = ref('')

/* 用户 */
const users = ref<any[]>([])
const usersLoading = ref(false)
const usersError = ref('')
const userPage = ref(1)
const userTotal = ref(0)
const userKeyword = ref('')
const userKeywordInput = ref('')
const userPageSize = 10
const statusBusyId = ref<number | null>(null)

/* 知识库 */
const documents = ref<any[]>([])
const docsLoading = ref(false)
const docsError = ref('')
const docsLoaded = ref(false)
const selectedFile = ref<File | null>(null)
const uploadTitle = ref('')
const uploadError = ref('')
const uploading = ref(false)
const fileInputEl = ref<HTMLInputElement | null>(null)
const docBusyId = ref<number | null>(null)
const kbQuery = ref('')
const kbResults = ref<any[]>([])
const kbSearching = ref(false)
const kbSearched = ref(false)
const kbSearchError = ref('')

/* 日志 */
const logs = ref<any[]>([])
const logsLoading = ref(false)
const logsError = ref('')
const logsLoaded = ref(false)
const logPage = ref(1)
const logTotal = ref(0)
const logPageSize = 15

const sceneUsage = computed<any[]>(() => stats.value?.sceneUsage || [])
const recentUsage = computed<any[]>(() => stats.value?.recentUsage || [])
const userPages = computed(() => Math.max(1, Math.ceil(userTotal.value / userPageSize)))
const logPages = computed(() => Math.max(1, Math.ceil(logTotal.value / logPageSize)))
const documentChunks = computed(() => documents.value.reduce((s, d) => s + (Number(d.chunkCount) || 0), 0))

onMounted(loadStats)

watch(tab, (t) => {
  if (t === 'users' && !users.value.length) loadUsers()
  if (t === 'kb' && !docsLoaded.value) loadDocs()
  if (t === 'logs' && !logsLoaded.value) loadLogs()
})

function switchTab(t: AdminTab) {
  tab.value = t
}

function refreshCurrent() {
  if (tab.value === 'overview') loadStats()
  else if (tab.value === 'users') loadUsers()
  else if (tab.value === 'kb') loadDocs()
  else loadLogs()
}

function fmtNum(v: any) {
  return Number(v || 0).toLocaleString('zh-CN')
}
function sceneLabel(scene: string) {
  return sceneLabels[scene] || scene || '其他'
}
function scenePercent(tokens: any) {
  const vals = sceneUsage.value.map((s: any) => Number(s.tokens) || 0)
  const max = Math.max(1, ...vals)
  return Math.max(4, Math.round(((Number(tokens) || 0) / max) * 100))
}

async function loadStats() {
  statsLoading.value = true
  statsError.value = ''
  try {
    stats.value = await api.admin.stats()
  } catch (e: any) {
    statsError.value = e?.message || '加载失败'
  } finally {
    statsLoading.value = false
  }
}

async function loadUsers() {
  usersLoading.value = true
  usersError.value = ''
  try {
    const res = await api.admin.users({ page: userPage.value, size: userPageSize, keyword: userKeyword.value || undefined })
    users.value = res.list || []
    userTotal.value = res.total || 0
  } catch (e: any) {
    usersError.value = e?.message || '加载失败'
  } finally {
    usersLoading.value = false
  }
}

function searchUsers() {
  userKeyword.value = userKeywordInput.value
  userPage.value = 1
  loadUsers()
}
function clearUserSearch() {
  userKeywordInput.value = ''
  userKeyword.value = ''
  userPage.value = 1
  loadUsers()
}
function goUserPage(p: number) {
  userPage.value = Math.min(userPages.value, Math.max(1, p))
  loadUsers()
}

async function toggleUserStatus(u: any) {
  const next = u.status === 1 ? 0 : 1
  if (next === 0 && !window.confirm(`确定停用账号「${u.username}」吗？停用后该用户将无法登录。`)) return
  statusBusyId.value = u.id
  try {
    await api.admin.setUserStatus(u.id, next)
    u.status = next
    ui.success(next === 1 ? `已启用账号 ${u.username}` : `已停用账号 ${u.username}`)
  } catch (e: any) {
    ui.error(e?.message || '操作失败')
  } finally {
    statusBusyId.value = null
  }
}

async function loadDocs() {
  docsLoading.value = true
  docsError.value = ''
  try {
    documents.value = await api.kb.documents()
    docsLoaded.value = true
  } catch (e: any) {
    docsError.value = e?.message || '加载失败'
  } finally {
    docsLoading.value = false
  }
}

function formatSize(bytes: any) {
  const n = Number(bytes || 0)
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / 1024 / 1024).toFixed(1)} MB`
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  selectedFile.value = input.files && input.files[0] ? input.files[0] : null
  uploadError.value = ''
  if (selectedFile.value) {
    const name = selectedFile.value.name
    const ext = name.slice(name.lastIndexOf('.') + 1).toLowerCase()
    if (!['pdf', 'docx', 'md', 'txt'].includes(ext)) {
      uploadError.value = '仅支持 PDF、DOCX、MD、TXT 文件'
      selectedFile.value = null
      input.value = ''
    } else if (selectedFile.value.size > 20 * 1024 * 1024) {
      uploadError.value = '文件不能超过 20MB'
      selectedFile.value = null
      input.value = ''
    }
  }
}

function resetUpload() {
  selectedFile.value = null
  uploadTitle.value = ''
  uploadError.value = ''
  if (fileInputEl.value) fileInputEl.value.value = ''
}

async function uploadDoc() {
  uploadError.value = ''
  if (!selectedFile.value) {
    uploadError.value = '请先选择要上传的文件'
    return
  }
  uploading.value = true
  try {
    const doc = await api.kb.upload(selectedFile.value, uploadTitle.value || undefined)
    ui.success(`《${doc.title}》已上传，切分为 ${doc.chunkCount} 个片段`)
    resetUpload()
    await loadDocs()
  } catch (e: any) {
    uploadError.value = e?.message || '上传失败，请稍后重试'
  } finally {
    uploading.value = false
  }
}

async function removeDoc(d: any) {
  if (!window.confirm(`确定删除知识库文档「${d.title}」吗？其片段也会一并移除。`)) return
  docBusyId.value = d.id
  try {
    await api.kb.remove(d.id)
    documents.value = documents.value.filter((x: any) => x.id !== d.id)
    ui.success('文档已删除')
  } catch (e: any) {
    ui.error(e?.message || '删除失败')
  } finally {
    docBusyId.value = null
  }
}

async function searchKb() {
  kbSearchError.value = ''
  if (!kbQuery.value) {
    kbSearchError.value = '请输入要检索的问题或关键词'
    return
  }
  kbSearching.value = true
  try {
    kbResults.value = await api.kb.search(kbQuery.value, 5)
    kbSearched.value = true
  } catch (e: any) {
    kbSearchError.value = e?.message || '检索失败'
  } finally {
    kbSearching.value = false
  }
}

async function loadLogs() {
  logsLoading.value = true
  logsError.value = ''
  try {
    const res = await api.admin.logs({ page: logPage.value, size: logPageSize })
    logs.value = res.list || []
    logTotal.value = res.total || 0
    logsLoaded.value = true
  } catch (e: any) {
    logsError.value = e?.message || '加载失败'
  } finally {
    logsLoading.value = false
  }
}

function goLogPage(p: number) {
  logPage.value = Math.min(logPages.value, Math.max(1, p))
  loadLogs()
}
</script>

<style scoped>
.ad-tabs { display: flex; gap: 2px; border-bottom: 1px solid var(--line); margin-bottom: 16px; overflow-x: auto; }
.ad-tab {
  display: inline-flex; align-items: center; gap: 6px; border: 0; background: transparent;
  padding: 9px 14px 10px; font-size: 13.5px; color: var(--muted); border-bottom: 2px solid transparent;
  margin-bottom: -1px; white-space: nowrap; transition: color .15s, border-color .15s;
}
.ad-tab:hover { color: var(--ink); }
.ad-tab.active { color: var(--pine-dark); font-weight: 600; border-bottom-color: var(--pine); }
.ad-grid { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr); gap: 14px; align-items: start; }
.scene-list { display: flex; flex-direction: column; gap: 13px; }
.scene-name { font-size: 12.8px; font-weight: 600; color: #2d3d34; }
.scene-bar { height: 6px; border-radius: 99px; background: #f0ebe1; margin-top: 6px; overflow: hidden; }
.scene-bar span { display: block; height: 100%; border-radius: 99px; background: var(--pine); }
.table-wrap { overflow-x: auto; }
.table { width: 100%; border-collapse: collapse; font-size: 12.8px; min-width: 560px; }
.table th { text-align: left; font-weight: 600; font-size: 11.5px; color: #7b8981; padding: 10px 14px; background: #fbf9f4; border-bottom: 1px solid var(--line); white-space: nowrap; }
.table td { padding: 11px 14px; border-bottom: 1px solid #f0ebe1; color: #3b4b42; vertical-align: middle; }
.table tbody tr:last-child td { border-bottom: 0; }
.table tbody tr:hover td { background: #fdfcf8; }
.cell-strong { font-weight: 600; color: #223129; }
.mono { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; }
.nowrap { white-space: nowrap; }
.detail-cell { white-space: normal; min-width: 220px; line-height: 1.6; color: #55655c; }
.pad-16 { padding: 16px; }
.search-box { display: flex; align-items: center; gap: 7px; height: 36px; width: 300px; max-width: 100%; padding: 0 4px 0 10px; border: 1px solid var(--line-strong); border-radius: 8px; background: #fffefb; }
.search-box:focus-within { border-color: var(--pine); box-shadow: 0 0 0 3px rgba(36, 91, 73, .1); }
.search-box > svg { color: #8b978f; flex: 0 0 15px; }
.search-box input { flex: 1; min-width: 0; border: 0; outline: none; background: transparent; font-size: 13px; height: 28px; }
.pager { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 16px; border-top: 1px solid var(--line); }
.file-input { font-size: 12.5px; color: #52625a; width: 100%; padding: 9px 10px; border: 1px dashed #cfc7b7; border-radius: 8px; background: #fbf9f3; }
.file-input::file-selector-button { margin-right: 10px; border: 1px solid var(--line-strong); background: #fffefb; color: #37483e; padding: 5px 10px; border-radius: 6px; font-size: 12px; cursor: pointer; }
.form-alert { display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px; border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0; color: #8d3529; font-size: 12.5px; }
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }
.kb-hits { display: flex; flex-direction: column; gap: 8px; margin-top: 14px; max-height: 260px; overflow-y: auto; }
.kb-hit { border: 1px solid #ebe5d9; border-radius: 8px; padding: 9px 11px; background: #fcfaf5; }
.kb-hit strong { font-size: 12.5px; color: #283830; }
.kb-hit p { font-size: 12px; line-height: 1.7; color: #55655c; margin-top: 4px; white-space: pre-wrap; }
@media (max-width: 1020px) {
  .ad-grid { grid-template-columns: 1fr; }
}
@media (max-width: 620px) {
  .search-box { width: 100%; }
  .pager { flex-direction: column; align-items: flex-start; }
}
</style>
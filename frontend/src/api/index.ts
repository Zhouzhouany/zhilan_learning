import http from './http'

export const api = {
  auth: {
    login: (data: any) => http.post('/auth/login', data) as Promise<any>,
    register: (data: any) => http.post('/auth/register', data) as Promise<any>,
    me: () => http.get('/auth/me') as Promise<any>,
    changePassword: (data: any) => http.put('/auth/password', data) as Promise<any>
  },
  profile: {
    get: () => http.get('/profile') as Promise<any>,
    update: (data: any) => http.put('/profile', data) as Promise<any>,
    analyze: (content: string) => http.post('/profile/analyze', { content }) as Promise<any>,
    interview: () => http.get('/profile/interview') as Promise<any[]>
  },
  courses: {
    list: () => http.get('/courses') as Promise<any[]>
  },
  videos: {
    guide: (params: { course?: string; knowledgePoint?: string }) => http.get('/videos/guide', { params }) as Promise<any>
  },
  plans: {
    list: () => http.get('/plans') as Promise<any[]>,
    detail: (id: number | string) => http.get(`/plans/${id}`) as Promise<any>,
    draft: (data: any) => http.post('/plans/draft', data) as Promise<any>,
    create: (data: any) => http.post('/plans', data) as Promise<any>,
    remove: (id: number | string) => http.delete(`/plans/${id}`) as Promise<any>,
    updateTask: (taskId: number | string, data: any) => http.patch(`/plans/tasks/${taskId}`, data) as Promise<any>
  },
  resources: {
    list: (params: any) => http.get('/resources', { params }) as Promise<any>,
    detail: (id: number | string) => http.get(`/resources/${id}`) as Promise<any>,
    generate: (data: any) => http.post('/resources/generate', data) as Promise<any>,
    task: (taskId: number | string) => http.get(`/resources/tasks/${taskId}`) as Promise<any>,
    complete: (id: number | string, data?: any) => http.post(`/resources/${id}/complete`, data || {}) as Promise<any>,
    remove: (id: number | string) => http.delete(`/resources/${id}`) as Promise<any>
  },
  quiz: {
    submit: (resourceId: number | string, answers: any[]) => http.post(`/quizzes/${resourceId}/submit`, { answers }) as Promise<any>,
    wrongList: (mastered?: number) => http.get('/wrong-questions', { params: mastered === undefined ? {} : { mastered } }) as Promise<any[]>,
    reviewWrong: (id: number | string, mastered: boolean) => http.post(`/wrong-questions/${id}/review`, { mastered }) as Promise<any>,
    explainWrong: (id: number | string) => http.post(`/wrong-questions/${id}/explain`) as Promise<any>
  },
  knowledge: {
    graph: (subject?: string) => http.get('/knowledge/graph', { params: subject ? { subject } : {} }) as Promise<any>,
    tree: () => http.get('/knowledge/tree') as Promise<any[]>,
    notes: (params: any = {}) => http.get('/knowledge/notes', { params }) as Promise<any[]>,
    createNote: (data: any) => http.post('/knowledge/notes', data) as Promise<any>,
    updateNote: (id: number | string, data: any) => http.put(`/knowledge/notes/${id}`, data) as Promise<any>,
    deleteNote: (id: number | string) => http.delete(`/knowledge/notes/${id}`) as Promise<any>,
    flashcards: (dueOnly = false) => http.get('/knowledge/flashcards', { params: { dueOnly } }) as Promise<any[]>,
    createFlashcard: (data: any) => http.post('/knowledge/flashcards', data) as Promise<any>,
    deleteFlashcard: (id: number | string) => http.delete(`/knowledge/flashcards/${id}`) as Promise<any>,
    reviewFlashcard: (id: number | string, result: string) => http.post(`/knowledge/flashcards/${id}/review`, { result }) as Promise<any>
  },
  analytics: {
    overview: () => http.get('/analytics/overview') as Promise<any>,
    trends: (days = 7) => http.get('/analytics/trends', { params: { days } }) as Promise<any[]>,
    reports: () => http.get('/analytics/reports') as Promise<any>
  },
  chat: {
    conversations: () => http.get('/chat/conversations') as Promise<any[]>,
    create: (data: any = {}) => http.post('/chat/conversations', data) as Promise<any>,
    remove: (id: number | string) => http.delete(`/chat/conversations/${id}`) as Promise<any>,
    messages: (id: number | string) => http.get(`/chat/conversations/${id}/messages`) as Promise<any[]>
  },
  kb: {
    documents: () => http.get('/kb/documents') as Promise<any[]>,
    upload: (file: File, title?: string) => {
      const fd = new FormData()
      fd.append('file', file)
      if (title) fd.append('title', title)
      return http.post('/kb/documents', fd, { headers: { 'Content-Type': 'multipart/form-data' } }) as Promise<any>
    },
    remove: (id: number | string) => http.delete(`/kb/documents/${id}`) as Promise<any>,
    search: (query: string, topK = 5) => http.post('/kb/search', { query, topK }) as Promise<any[]>
  },
  admin: {
    stats: () => http.get('/admin/stats') as Promise<any>,
    users: (params: any) => http.get('/admin/users', { params }) as Promise<any>,
    setUserStatus: (id: number | string, status: number) => http.patch(`/admin/users/${id}/status`, { status }) as Promise<any>,
    usage: () => http.get('/admin/usage') as Promise<any>,
    logs: (params: any) => http.get('/admin/logs', { params }) as Promise<any>
  }
}

export const resourceTypeLabels: Record<string, string> = {
  ARTICLE: '图文讲义',
  QUIZ: '分层练习',
  MINDMAP: '思维导图',
  ANIMATION: '教学动画',
  PODCAST: '播客稿',
  VIDEO_COURSE: '视频课程',
  FLASHCARD: '记忆闪卡'
}

export function formatDate(value?: string | null): string {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

export function formatMinutes(seconds?: number | null): string {
  const s = Number(seconds || 0)
  if (s < 60) return `${s} 秒`
  const m = Math.round(s / 60)
  if (m < 60) return `${m} 分钟`
  return `${Math.floor(m / 60)} 小时 ${m % 60} 分钟`
}

export function statusLabel(status?: string): string {
  const map: Record<string, string> = {
    TODO: '未开始',
    DOING: '进行中',
    DONE: '已完成',
    ACTIVE: '进行中',
    COMPLETED: '已完成',
    PENDING: '排队中',
    RUNNING: '生成中',
    FAILED: '生成失败',
    READY: '可学习',
    PROCESSING: '解析中'
  }
  return map[status || ''] || status || '—'
}
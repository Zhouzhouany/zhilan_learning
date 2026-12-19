<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课程方向</h1>
        <p>先聚焦一门计算机课程。点击任意知识点，可以直接让 AI 生成讲义或练习。</p>
      </div>
    </div>

    <div v-if="loading" class="course-grid">
      <div v-for="i in 4" :key="i" class="skeleton" style="height: 220px"></div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="课程列表加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" @click="load"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <div v-else class="course-grid">
      <article v-for="(c, idx) in courses" :key="c.name" class="course-card">
        <div class="course-top">
          <span class="course-no">{{ String(idx + 1).padStart(2, '0') }}</span>
          <span class="course-code">{{ c.code }}</span>
        </div>
        <h2>{{ c.name }}</h2>
        <p class="course-desc">{{ c.description }}</p>
        <div class="topic-label">核心知识点</div>
        <div class="topics">
          <button
            v-for="t in c.topics"
            :key="t"
            type="button"
            class="topic"
            :title="`用 AI 学习「${t}」`"
            @click="learnTopic(c.name, t)"
          >
            {{ t }}
            <ArrowUpRight :size="12" />
          </button>
        </div>
        <div class="course-foot">
          <router-link :to="`/plans?new=1&subject=${encodeURIComponent(c.name)}`" class="btn btn-secondary btn-sm">
            <CalendarRange :size="14" /> 按这门课制定计划
          </router-link>
          <router-link :to="`/assistant?q=${encodeURIComponent(`帮我梳理《${c.name}》的学习路线，先学什么、后学什么？`)}`" class="btn btn-ghost btn-sm">
            问学习路线
          </router-link>
        </div>
      </article>
    </div>

    <div class="course-note">
      <Info :size="15" />
      <span>课程覆盖数据结构与算法、Java、计算机网络、操作系统、数据库原理与计算机组成原理；后续可在知识库中上传自己的课程资料进行问答。</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowUpRight, CalendarRange, CircleAlert, Info, RefreshCw } from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api } from '@/api'

const router = useRouter()
const loading = ref(true)
const error = ref('')
const courses = ref<any[]>([])

onMounted(load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    courses.value = await api.courses.list()
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function learnTopic(course: string, topic: string) {
  router.push(`/resources?generate=1&type=ARTICLE&course=${encodeURIComponent(course)}&knowledgePoint=${encodeURIComponent(topic)}`)
}
</script>

<style scoped>
.course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.course-card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 22px 22px 18px;
  display: flex;
  flex-direction: column;
  box-shadow: var(--shadow-sm);
  transition: border-color .15s, box-shadow .15s;
}
.course-card:hover { border-color: #c2d4c8; box-shadow: var(--shadow); }
.course-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.course-no { font-family: var(--font-serif); font-size: 26px; font-weight: 700; color: #d8d0bf; line-height: 1; letter-spacing: -0.5px; }
.course-code { font-size: 11px; letter-spacing: 1.2px; color: var(--muted-2); border: 1px solid var(--line); border-radius: 4px; padding: 2px 6px; }
.course-card h2 { font-family: var(--font-serif); font-size: 22px; letter-spacing: 0.3px; }
.course-desc { font-size: 13px; color: var(--muted); line-height: 1.75; margin-top: 7px; min-height: 44px; }
.topic-label { font-size: 11.5px; color: var(--muted-2); margin-top: 16px; margin-bottom: 8px; letter-spacing: 0.4px; }
.topics { display: flex; flex-wrap: wrap; gap: 7px; }
.topic {
  display: inline-flex; align-items: center; gap: 3px;
  border: 1px solid var(--line); background: #faf8f2; color: #41514a;
  border-radius: 6px; padding: 5px 9px; font-size: 12.5px;
  transition: border-color .15s, color .15s, background .15s;
}
.topic svg { color: #9aa79f; transition: transform .15s, color .15s; }
.topic:hover { border-color: var(--pine); color: var(--pine-dark); background: var(--pine-soft); }
.topic:hover svg { color: var(--pine); transform: translate(1px, -1px); }
.course-foot {
  display: flex; align-items: center; justify-content: space-between; gap: 8px; flex-wrap: wrap;
  margin-top: 18px; padding-top: 14px; border-top: 1px solid #f0ebe1;
}
.course-note {
  display: flex; align-items: flex-start; gap: 8px;
  margin-top: 16px; padding: 12px 14px;
  border: 1px dashed #d9d1c2; border-radius: var(--radius);
  font-size: 12.5px; color: var(--muted); line-height: 1.7;
  background: rgba(255, 254, 251, .6);
}
.course-note svg { flex: 0 0 15px; margin-top: 2px; color: #7f9187; }
@media (max-width: 860px) {
  .course-grid { grid-template-columns: 1fr; }
}
</style>
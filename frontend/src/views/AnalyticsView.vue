<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学习分析</h1>
        <p>所有数字都来自你的真实学习记录：停留时长、任务、练习与知识掌握度。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-secondary" type="button" :disabled="loading" @click="loadAll"><RefreshCw :size="15" :class="{ spin: loading }" /> 刷新数据</button>
      </div>
    </div>

    <div v-if="loading" class="grid" style="gap: 14px">
      <div class="stat-grid">
        <div v-for="i in 4" :key="i" class="skeleton" style="height: 92px"></div>
      </div>
      <div class="analytics-grid">
        <div class="skeleton" style="height: 320px"></div>
        <div class="skeleton" style="height: 320px"></div>
      </div>
    </div>
    <div v-else-if="error" class="panel card-pad">
      <EmptyState title="学习分析加载失败" :description="error" :icon="CircleAlert">
        <button class="btn btn-primary" type="button" @click="loadAll"><RefreshCw :size="15" /> 重试</button>
      </EmptyState>
    </div>
    <template v-else-if="overview">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="label"><Clock3 :size="14" /> 本周学习时长</div>
          <div class="value">{{ overview.weekMinutes || 0 }}<small>分钟</small></div>
          <div class="hint">今日已学习 {{ overview.todayMinutes || 0 }} 分钟</div>
        </div>
        <div class="stat-card">
          <div class="label"><Flame :size="14" /> 连续学习</div>
          <div class="value">{{ overview.streakDays || 0 }}<small>天</small></div>
          <div class="hint">近 30 天累计学习 {{ overview.studyDays || 0 }} 天</div>
        </div>
        <div class="stat-card">
          <div class="label"><ListChecks :size="14" /> 计划任务完成率</div>
          <div class="value">{{ overview.taskProgress || 0 }}<small>%</small></div>
          <div class="progress mt-8"><div class="progress-bar" :style="{ width: `${overview.taskProgress || 0}%` }"></div></div>
        </div>
        <div class="stat-card">
          <div class="label"><BookOpenText :size="14" /> 资源与练习</div>
          <div class="value">{{ overview.completedResources || 0 }}<small>/ {{ overview.generatedResources || 0 }} 份已学完</small></div>
          <div class="hint">错题 {{ overview.wrongTotal || 0 }} 道，其中 {{ overview.wrongUnmastered || 0 }} 道待复盘</div>
        </div>
      </div>

      <div class="analytics-grid mt-16">
        <section class="panel chart-card">
          <div class="panel-head">
            <div><h2>学习时长趋势</h2><p>每天实际在资源页停留的时长（分钟）</p></div>
            <div class="range-tabs">
              <button v-for="d in ranges" :key="d" type="button" class="range-tab" :class="{ active: days === d }" @click="changeRange(d)">{{ d }} 天</button>
            </div>
          </div>
          <div class="panel-body">
            <div v-if="trendLoading" class="skeleton" style="height: 260px"></div>
            <div v-else-if="trendError" class="chart-error">
              <span>{{ trendError }}</span>
              <button class="btn btn-secondary btn-sm" type="button" @click="loadTrends">重试</button>
            </div>
            <div v-else>
              <div ref="trendEl" class="chart-box" style="height: 260px"></div>
              <div v-if="trendTotalMinutes === 0" class="chart-empty-note">这 {{ days }} 天还没有学习时长记录。打开一份资源学习并停留，或标记学完，就会开始积累数据。</div>
            </div>
          </div>
        </section>

        <section class="panel chart-card">
          <div class="panel-head">
            <div><h2>资源类型分布</h2><p>你生成的各类学习材料数量</p></div>
          </div>
          <div class="panel-body">
            <div v-if="!distribution.length" class="empty" style="padding: 50px 10px">
              <div class="empty-icon"><PieChart :size="20" /></div>
              <h3>还没有资源数据</h3>
              <p>生成第一份学习资源后，这里会展示类型分布。</p>
              <router-link to="/resources?generate=1" class="btn btn-primary btn-sm">去生成资源</router-link>
            </div>
            <div v-else>
              <div ref="distEl" class="chart-box" style="height: 230px"></div>
              <div class="dist-legend">
                <span v-for="(d, i) in distribution" :key="d.type"><i :style="{ background: colors[i % colors.length] }"></i>{{ resourceTypeLabels[d.type] || d.type }} · {{ Number(d.count) }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel chart-card">
          <div class="panel-head">
            <div><h2>知识点掌握度</h2><p>来自图谱节点，学完资源与完成任务会自动更新</p></div>
            <router-link to="/knowledge" class="btn btn-ghost btn-sm">查看图谱 <ArrowRight :size="14" /></router-link>
          </div>
          <div class="panel-body">
            <div v-if="!mastery.length" class="empty" style="padding: 50px 10px">
              <div class="empty-icon"><Target :size="20" /></div>
              <h3>还没有掌握度数据</h3>
              <p>生成学习资源后会自动抽取知识点并建立图谱。</p>
              <router-link to="/resources?generate=1" class="btn btn-primary btn-sm">去生成资源</router-link>
            </div>
            <div v-else ref="masteryEl" class="chart-box" :style="{ height: `${Math.max(240, mastery.length * 34 + 30)}px` }"></div>
          </div>
        </section>

        <section class="panel chart-card">
          <div class="panel-head">
            <div><h2>本周观察</h2><p>根据真实记录整理出的三条提示</p></div>
          </div>
          <div class="panel-body col" style="gap: 10px">
            <div v-for="(ins, i) in insights" :key="i" class="insight-row">
              <div class="insight-icon"><component :is="ins.icon" :size="15" /></div>
              <div><strong>{{ ins.title }}</strong><p>{{ ins.text }}</p></div>
            </div>
            <div v-if="plans.length" class="plan-progress-list">
              <div class="tiny muted" style="margin-bottom: 4px">计划进度</div>
              <router-link v-for="p in plans" :key="p.id" :to="`/plans/${p.id}`" class="plan-prog-item">
                <div class="row between"><span class="small strong clamp-1">{{ p.title }}</span><span class="tiny muted">{{ p.progress }}%</span></div>
                <div class="progress" style="margin-top: 5px; height: 5px"><div class="progress-bar" :style="{ width: `${p.progress}%` }"></div></div>
              </router-link>
            </div>
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  ArrowRight, BookOpenText, CalendarClock, CircleAlert, Clock3, Flame, Lightbulb,
  ListChecks, PieChart, RefreshCw, Target
} from 'lucide-vue-next'
import EmptyState from '@/components/EmptyState.vue'
import { api, formatDate, resourceTypeLabels } from '@/api'

const colors = ['#234f3f', '#6f9d86', '#c08a45', '#5f7f95', '#9b7f9b', '#b9705f', '#8c9c6f']
const ranges = [7, 14, 30]

const loading = ref(true)
const error = ref('')
const overview = ref<any>(null)
const distribution = ref<any[]>([])
const mastery = ref<any[]>([])
const insights = ref<any[]>([])
const days = ref(7)
const trends = ref<any[]>([])
const trendLoading = ref(false)
const trendError = ref('')

const trendEl = ref<HTMLElement | null>(null)
const distEl = ref<HTMLElement | null>(null)
const masteryEl = ref<HTMLElement | null>(null)
let trendChart: any = null
let distChart: any = null
let masteryChart: any = null
let echartsLib: any = null

const plans = computed(() => overview.value?.plans || [])
const trendTotalMinutes = computed(() => trends.value.reduce((s, t) => s + (Number(t.minutes) || 0), 0))

onMounted(async () => {
  window.addEventListener('resize', onResize)
  await loadAll()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  disposeAll()
})

function disposeAll() {
  ;[trendChart, distChart, masteryChart].forEach((c) => c?.dispose())
  trendChart = null
  distChart = null
  masteryChart = null
}

function onResize() {
  trendChart?.resize()
  distChart?.resize()
  masteryChart?.resize()
}

async function ensureEcharts() {
  if (echartsLib) return echartsLib
  const mod: any = await import('echarts')
  echartsLib = mod.default || mod
  return echartsLib
}

async function loadAll() {
  loading.value = true
  error.value = ''
  try {
    const [ov, rep, tr] = await Promise.all([
      api.analytics.overview(),
      api.analytics.reports(),
      api.analytics.trends(days.value)
    ])
    overview.value = ov
    distribution.value = (rep.distribution || []).map((d: any) => ({ ...d, count: Number(d.count) }))
    mastery.value = rep.mastery || []
    trends.value = tr || []
    buildInsights(ov, tr || [], mastery.value)
    loading.value = false
    await nextTick()
    await renderAllCharts()
  } catch (e: any) {
    error.value = e?.message || '加载失败'
    loading.value = false
  }
}

async function loadTrends() {
  trendLoading.value = true
  trendError.value = ''
  try {
    trends.value = await api.analytics.trends(days.value)
    await nextTick()
    await renderTrendChart()
  } catch (e: any) {
    trendError.value = e?.message || '趋势数据加载失败'
  } finally {
    trendLoading.value = false
  }
}

function changeRange(d: number) {
  if (days.value === d) return
  days.value = d
  loadTrends()
}

async function renderAllCharts() {
  await Promise.all([renderTrendChart(), renderDistChart(), renderMasteryChart()])
}

async function renderTrendChart() {
  if (!trendEl.value) return
  const echarts = await ensureEcharts()
  trendChart?.dispose()
  trendChart = echarts.init(trendEl.value)
  const labels = trends.value.map((t: any) => t.label)
  const values = trends.value.map((t: any) => Number(t.minutes) || 0)
  trendChart.setOption({
    grid: { left: 42, right: 16, top: 18, bottom: 28 },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(36, 91, 73, .05)' } },
      formatter: (p: any) => {
        const item = trends.value[p[0].dataIndex] || {}
        return `${item.date || p[0].axisValue}<br/>学习 ${p[0].value} 分钟`
      }
    },
    xAxis: {
      type: 'category',
      data: labels,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#ded7c9' } },
      axisLabel: { color: '#7f8d85', fontSize: 11, interval: days.value > 14 ? 2 : days.value > 7 ? 1 : 0 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      name: '分钟',
      nameTextStyle: { color: '#8b978f', fontSize: 11, padding: [0, 0, 0, -26] },
      splitLine: { lineStyle: { color: '#efeae0', type: 'dashed' } },
      axisLabel: { color: '#8b978f', fontSize: 11 }
    },
    series: [{
      type: 'bar',
      data: values.map((v: number) => ({
        value: v,
        itemStyle: {
          color: v > 0 ? '#3f7c64' : '#e4ded2',
          borderRadius: [5, 5, 0, 0]
        }
      })),
      barMaxWidth: 22,
      emphasis: { itemStyle: { color: '#234f3f' } }
    }]
  })
}

async function renderDistChart() {
  if (!distEl.value || !distribution.value.length) return
  const echarts = await ensureEcharts()
  distChart?.dispose()
  distChart = echarts.init(distEl.value)
  distChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: (p: any) => `${p.name}：${p.value} 份（${p.percent}%）`
    },
    series: [{
      type: 'pie',
      radius: ['48%', '72%'],
      center: ['50%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fffefb', borderWidth: 2, borderRadius: 4 },
      label: { show: false },
      emphasis: { scale: true, scaleSize: 5, label: { show: true, fontSize: 12, color: '#2c3b33', formatter: '{b}\n{c} 份' } },
      data: distribution.value.map((d: any, i: number) => ({
        name: resourceTypeLabels[d.type] || d.type,
        value: Number(d.count) || 0,
        itemStyle: { color: colors[i % colors.length] }
      }))
    }]
  })
}

async function renderMasteryChart() {
  if (!masteryEl.value || !mastery.value.length) return
  const echarts = await ensureEcharts()
  masteryChart?.dispose()
  masteryChart = echarts.init(masteryEl.value)
  const items = [...mastery.value].reverse()
  masteryChart.setOption({
    grid: { left: 96, right: 34, top: 8, bottom: 16 },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (p: any) => {
        const m = items[p[0].dataIndex] || {}
        return `${m.name}（${m.subject}）<br/>掌握度：${m.mastery || 0}%`
      }
    },
    xAxis: {
      type: 'value',
      max: 100,
      splitLine: { lineStyle: { color: '#efeae0', type: 'dashed' } },
      axisLabel: { color: '#8b978f', fontSize: 11, formatter: '{value}%' }
    },
    yAxis: {
      type: 'category',
      data: items.map((m: any) => m.name),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#ded7c9' } },
      axisLabel: { color: '#4f6057', fontSize: 11.5, width: 84, overflow: 'truncate' }
    },
    series: [{
      type: 'bar',
      data: items.map((m: any) => Number(m.mastery) || 0),
      barMaxWidth: 14,
      showBackground: true,
      backgroundStyle: { color: '#f0ebe1', borderRadius: 99 },
      itemStyle: {
        borderRadius: 99,
        color: (p: any) => p.value >= 70 ? '#2f6b54' : p.value >= 40 ? '#c08a45' : '#9eb6a7'
      },
      label: { show: true, position: 'right', formatter: '{c}%', fontSize: 11, color: '#6b7a71' }
    }]
  })
}

function buildInsights(ov: any, tr: any[], masteryList: any[]) {
  const list: any[] = []
  const nonzero = [...tr].filter((t: any) => (Number(t.minutes) || 0) > 0)
  const best = nonzero.sort((a: any, b: any) => (Number(b.minutes) || 0) - (Number(a.minutes) || 0))[0]
  if (best) {
    list.push({ icon: Clock3, title: `学习时长峰值在 ${best.date}`, text: `当天累计学习 ${best.minutes} 分钟，是近 ${tr.length} 天投入最多的一天。` })
  } else {
    list.push({ icon: Clock3, title: '最近还没有学习时长记录', text: '打开任意学习资源阅读并停留 20 秒以上，离开时系统会自动同步学习时长。' })
  }
  if (masteryList.length) {
    const weakest = [...masteryList].sort((a: any, b: any) => (Number(a.mastery) || 0) - (Number(b.mastery) || 0))[0]
    list.push({
      icon: Target,
      title: `优先补强「${weakest.name}」`,
      text: `当前掌握度 ${weakest.mastery || 0}%，属于 ${weakest.subject}。可以针对它生成一份讲义或分层练习。`
    })
  }
  if ((ov.wrongUnmastered || 0) > 0) {
    list.push({ icon: ListChecks, title: `还有 ${ov.wrongUnmastered} 道错题待复盘`, text: '去「练习与错题」逐题看解析，或让 AI 老师讲清错因后标记已掌握。' })
  } else {
    list.push({ icon: ListChecks, title: '错题本目前没有待复盘项', text: '可以生成一份新的分层练习，检验最近的学习效果。' })
  }
  if (ov.doneTasks !== undefined && ov.totalTasks !== undefined) {
    list.push({ icon: CalendarClock, title: `计划任务完成 ${ov.doneTasks} / ${ov.totalTasks} 项`, text: `整体完成率 ${ov.taskProgress || 0}%，按模块推进即可。` })
  }
  insights.value = list.slice(0, 3)
}
</script>

<style scoped>
.analytics-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; align-items: start; }
.chart-card { min-width: 0; }
.chart-box { width: 100%; min-width: 0; }
.range-tabs { display: inline-flex; background: #efeadf; border-radius: 7px; padding: 2px; gap: 2px; }
.range-tab { border: 0; background: transparent; padding: 4px 9px; border-radius: 5px; font-size: 11.5px; color: #6d7c73; white-space: nowrap; }
.range-tab.active { background: #fffefb; color: var(--pine-dark); font-weight: 600; box-shadow: 0 1px 2px rgba(40, 55, 46, .1); }
.chart-error { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 20px; border-radius: 9px; background: var(--red-soft); color: #8d3529; font-size: 13px; }
.chart-empty-note { margin-top: 8px; padding: 9px 11px; border-radius: 8px; background: #f7f4ed; border: 1px dashed #ddd5c6; font-size: 12px; color: var(--muted); line-height: 1.65; }
.dist-legend { display: flex; flex-wrap: wrap; gap: 8px 14px; margin-top: 10px; font-size: 11.5px; color: var(--muted); }
.dist-legend span { display: inline-flex; align-items: center; gap: 5px; }
.dist-legend i { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.insight-row { display: flex; gap: 10px; padding: 10px 11px; border: 1px solid #ece6da; border-radius: 9px; background: #fcfaf5; }
.insight-icon { width: 30px; height: 30px; flex: 0 0 30px; border-radius: 8px; background: var(--pine-soft); color: var(--pine-dark); display: grid; place-items: center; }
.insight-row strong { display: block; font-size: 12.8px; line-height: 1.5; color: #24332b; }
.insight-row p { font-size: 12px; line-height: 1.7; color: var(--muted); margin-top: 3px; }
.plan-progress-list { margin-top: 4px; padding-top: 12px; border-top: 1px solid #eee9df; display: flex; flex-direction: column; gap: 9px; }
.plan-prog-item { display: block; color: inherit; }
.plan-prog-item:hover { text-decoration: none; }
.plan-prog-item:hover .strong { color: var(--pine); }
@media (max-width: 1020px) {
  .analytics-grid { grid-template-columns: 1fr; }
}
</style>
<template>
  <div class="auth-page">
    <div class="auth-bg" aria-hidden="true"></div>

    <div class="auth-wrap">
      <section class="brand-pane">
        <router-link to="/login" class="brand-lockup">
          <span class="brand-mark"><BrandMark /></span>
          <span class="brand-text">
            <strong>知澜智学</strong>
            <small>计算机课程个性化学习系统</small>
          </span>
        </router-link>

        <div class="hero-copy">
          <h1>把一门计算机课，<br />学成自己的脉络。</h1>
          <p>围绕数据结构、Java、计算机网络等课程，生成学习计划、讲义练习和知识图谱。</p>
        </div>

        <div
          class="preview-card"
          tabindex="0"
          aria-label="学习工作区预览"
          @mouseenter="paused = true"
          @mouseleave="paused = false"
          @focusin="paused = true"
          @focusout="paused = false"
          @keydown.left.prevent="prevTab"
          @keydown.right.prevent="nextTab"
        >
          <div class="preview-head">
            <span class="preview-label">学习工作区预览</span>
            <div class="preview-tabs" role="tablist" aria-label="预览内容切换">
              <button
                v-for="(name, idx) in previewNames"
                :key="name"
                type="button"
                role="tab"
                :aria-selected="activeTab === idx"
                class="preview-tab"
                :class="{ active: activeTab === idx }"
                @click="selectTab(idx)"
              >
                {{ name }}
              </button>
            </div>
          </div>

          <div class="preview-stage">
            <Transition name="preview" mode="out-in">
              <!-- 学习计划 -->
              <div v-if="activeTab === 0" key="plan" class="pv-plan">
                <div class="pv-course-row">
                  <div>
                    <div class="pv-overline">数据结构与算法</div>
                    <h3>树与二叉树</h3>
                  </div>
                  <div class="pv-progress-label"><strong>45%</strong><span>模块进度</span></div>
                </div>
                <div class="progress" style="margin: 12px 0 16px"><div class="progress-bar" style="width: 45%"></div></div>
                <div class="pv-task-list">
                  <div class="pv-task done">
                    <span class="check"><Check :size="12" /></span>
                    <div><strong>理解树的基本术语与二叉树性质</strong><small>已完成 · 25 分钟</small></div>
                  </div>
                  <div class="pv-task current">
                    <span class="dot"></span>
                    <div><strong>掌握二叉树三种遍历</strong><small>进行中 · 配套讲义已生成</small></div>
                  </div>
                  <div class="pv-task">
                    <span class="ring"></span>
                    <div><strong>完成树与二叉树随堂测验</strong><small>待开始 · 4 题</small></div>
                  </div>
                </div>
              </div>

              <!-- 资源学习 -->
              <div v-else-if="activeTab === 1" key="article" class="pv-article">
                <div class="pv-article-top">
                  <div>
                    <div class="pv-overline">图文讲义 · 数据结构与算法</div>
                    <h3>二叉树遍历：从递归到非递归</h3>
                  </div>
                  <span class="pv-status">学习中</span>
                </div>
                <div class="pv-article-body">
                  <ul class="pv-outline">
                    <li class="on">一、三种遍历的不变量</li>
                    <li>二、递归写法</li>
                    <li>三、非递归中序遍历</li>
                    <li>四、复杂度与易错点</li>
                  </ul>
                  <div class="pv-code">
                    <div class="pv-code-bar"><span></span><span></span><span></span><em>Inorder.java</em></div>
                    <pre><code><b>while</b> (cur != <i>null</i> || !stack.isEmpty()) {
  <b>while</b> (cur != <i>null</i>) {
    stack.push(cur);
    cur = cur.left;
  }
  cur = stack.pop();
  ans.add(cur.val);
  cur = cur.right;
}</code></pre>
                  </div>
                </div>
                <div class="pv-tip"><AlertCircle :size="14" /> 易错点：后序遍历的非递归写法需要记录上一个访问结点</div>
              </div>

              <!-- 知识图谱 -->
              <div v-else key="graph" class="pv-graph">
                <div class="pv-graph-head">
                  <div>
                    <div class="pv-overline">数据结构与算法</div>
                    <h3>树与二叉树知识图谱</h3>
                  </div>
                  <div class="pv-legend"><span><i class="m-high"></i>已掌握</span><span><i class="m-low"></i>待学习</span></div>
                </div>
                <div class="kg-canvas">
                  <svg viewBox="0 0 520 186" preserveAspectRatio="none" aria-hidden="true">
                    <path d="M260 44 L260 88" />
                    <path d="M260 112 C220 128, 160 126, 112 158" />
                    <path d="M260 112 L260 158" />
                    <path d="M260 112 C300 128, 360 126, 408 158" />
                  </svg>
                  <div class="kg-node root" style="left: 50%; top: 22px">树与二叉树</div>
                  <div class="kg-node mid high" style="left: 50%; top: 100px">二叉树遍历</div>
                  <div class="kg-node leaf low" style="left: 21%; top: 168px">哈夫曼树</div>
                  <div class="kg-node leaf low" style="left: 50%; top: 168px">线索二叉树</div>
                  <div class="kg-node leaf low" style="left: 79%; top: 168px">平衡二叉树</div>
                </div>
              </div>
            </Transition>
          </div>

          <div class="preview-foot">
            <span>界面示意 · 内容为课程示例</span>
            <div class="pv-dots" aria-hidden="true">
              <button
                v-for="(name, idx) in previewNames"
                :key="name"
                type="button"
                :class="{ active: activeTab === idx }"
                :aria-label="`切换到${name}`"
                @click="selectTab(idx)"
              ></button>
            </div>
          </div>
        </div>

        <div class="course-line">
          <span>首批支持</span>
          数据结构与算法 · Java 程序设计 · 计算机网络 · 操作系统 · 数据库原理
        </div>
      </section>

      <section class="form-pane">
        <div class="auth-card">
          <div class="card-head">
            <h2>{{ isRegister ? '创建学习账号' : '欢迎回来' }}</h2>
            <p>{{ isRegister ? '先建立账号，再用几分钟完成你的学习画像。' : '登录后继续你的计算机课程学习。' }}</p>
          </div>

          <div v-if="serverError" class="form-alert" role="alert">
            <AlertCircle :size="16" />
            <span>{{ serverError }}</span>
          </div>

          <form novalidate @submit.prevent="submit">
            <div v-if="isRegister" class="field">
              <label for="nickname">昵称</label>
              <div class="input-box" :class="{ invalid: errors.nickname }">
                <UserRound :size="17" />
                <input
                  id="nickname"
                  v-model.trim="form.nickname"
                  type="text"
                  autocomplete="nickname"
                  placeholder="怎么称呼你"
                  maxlength="30"
                  @blur="validateField('nickname')"
                />
              </div>
              <span v-if="errors.nickname" class="form-error">{{ errors.nickname }}</span>
            </div>

            <div class="field">
              <label for="username">账号</label>
              <div class="input-box" :class="{ invalid: errors.username }">
                <UserRound :size="17" />
                <input
                  id="username"
                  v-model.trim="form.username"
                  type="text"
                  autocomplete="username"
                  placeholder="请输入账号"
                  maxlength="30"
                  @blur="validateField('username')"
                  @keydown.enter.prevent="focusPassword"
                />
              </div>
              <span v-if="errors.username" class="form-error">{{ errors.username }}</span>
            </div>

            <div class="field">
              <label for="password">密码</label>
              <div class="input-box" :class="{ invalid: errors.password }">
                <LockKeyhole :size="17" />
                <input
                  id="password"
                  ref="passwordInput"
                  v-model="form.password"
                  :type="showPassword ? 'text' : 'password'"
                  :autocomplete="isRegister ? 'new-password' : 'current-password'"
                  placeholder="请输入密码"
                  maxlength="32"
                  @blur="validateField('password'); capsLock = false"
                  @keyup="checkCapsLock"
                  @keydown.enter.prevent="onPasswordEnter"
                />
                <button
                  type="button"
                  class="pwd-toggle"
                  :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                  @click="showPassword = !showPassword"
                >
                  <EyeOff v-if="showPassword" :size="17" />
                  <Eye v-else :size="17" />
                </button>
              </div>
              <span v-if="capsLock" class="caps-hint"><CircleAlert :size="12" /> 大写锁定已开启</span>
              <span v-if="errors.password" class="form-error">{{ errors.password }}</span>
            </div>

            <div v-if="isRegister" class="field">
              <label for="confirm">确认密码</label>
              <div class="input-box" :class="{ invalid: errors.confirm }">
                <LockKeyhole :size="17" />
                <input
                  id="confirm"
                  v-model="form.confirm"
                  :type="showPassword ? 'text' : 'password'"
                  autocomplete="new-password"
                  placeholder="再输入一次密码"
                  maxlength="32"
                  @blur="validateField('confirm')"
                  @keydown.enter.prevent="submit"
                />
              </div>
              <span v-if="errors.confirm" class="form-error">{{ errors.confirm }}</span>
              <div class="pwd-meter">
                <div class="pwd-bars">
                  <span v-for="i in 4" :key="i" :class="{ on: strength >= i, weak: strength === 1 }"></span>
                </div>
                <span class="tiny muted">8–32 位，同时包含字母和数字</span>
              </div>
            </div>

            <div v-if="!isRegister" class="form-options">
              <label class="checkbox">
                <input v-model="remember" type="checkbox" />
                <span>记住账号</span>
              </label>
              <span class="tiny muted">仅保存账号，不保存密码</span>
            </div>

            <button class="submit-btn" type="submit" :disabled="submitting">
              <LoaderCircle v-if="submitting" class="spin" :size="17" />
              <span>{{ submitLabel }}</span>
              <ArrowRight v-if="!submitting" :size="17" />
            </button>
          </form>

          <div v-if="!isRegister && demoAvailable" class="demo-row">
            <button type="button" class="link-btn" @click="fillDemo">填入演示账号</button>
            <span class="tiny muted">student / student123</span>
          </div>

          <div class="switch-row">
            <template v-if="isRegister">
              已有账号？<router-link to="/login">返回登录</router-link>
            </template>
            <template v-else>
              还没有账号？<router-link to="/register">创建账号</router-link>
            </template>
          </div>
        </div>
        <div class="form-foot">知澜智学 · 计算机课程个性化学习空间</div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  AlertCircle, ArrowRight, Check, CircleAlert, Eye, EyeOff, LoaderCircle,
  LockKeyhole, UserRound
} from 'lucide-vue-next'
import BrandMark from '@/components/BrandMark.vue'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const ui = useUiStore()

const isRegister = computed(() => route.name === 'register')
const previewNames = ['学习计划', '资源学习', '知识图谱']

const activeTab = ref(0)
const paused = ref(false)
let timer: number | undefined

const showPassword = ref(false)
const capsLock = ref(false)
const submitting = ref(false)
const serverError = ref('')
const remember = ref(false)
const passwordInput = ref<HTMLInputElement | null>(null)
const demoAvailable = import.meta.env.DEV || import.meta.env.VITE_SHOW_DEMO === 'true'

const form = reactive({
  username: '',
  password: '',
  nickname: '',
  confirm: ''
})
const errors = reactive<Record<string, string>>({})

const strength = computed(() => {
  const p = form.password
  let score = 0
  if (p.length >= 8) score++
  if (/[A-Za-z]/.test(p)) score++
  if (/\d/.test(p)) score++
  if (p.length >= 12 || /[^A-Za-z0-9]/.test(p)) score++
  return score
})

const submitLabel = computed(() => {
  if (submitting.value) return isRegister.value ? '正在创建账号' : '正在登录'
  return isRegister.value ? '创建账号' : '登录'
})

watch(isRegister, () => {
  serverError.value = ''
  Object.keys(errors).forEach((k) => delete errors[k])
  form.password = ''
  form.confirm = ''
  showPassword.value = false
  capsLock.value = false
})

watch(paused, (v) => {
  if (v) stopTimer()
  else startTimer()
})

onMounted(() => {
  const saved = localStorage.getItem('zhilan_remember_username')
  if (saved) {
    form.username = saved
    remember.value = true
  }
  const reduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (!reduced) startTimer()
})

onBeforeUnmount(stopTimer)

function startTimer() {
  stopTimer()
  const reduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduced || paused.value) return
  timer = window.setInterval(() => {
    activeTab.value = (activeTab.value + 1) % previewNames.length
  }, 6000)
}

function stopTimer() {
  if (timer) {
    window.clearInterval(timer)
    timer = undefined
  }
}

function selectTab(idx: number) {
  activeTab.value = idx
  stopTimer()
  startTimer()
}
function prevTab() {
  selectTab((activeTab.value + previewNames.length - 1) % previewNames.length)
}
function nextTab() {
  selectTab((activeTab.value + 1) % previewNames.length)
}

function focusPassword() {
  passwordInput.value?.focus()
}

function onPasswordEnter() {
  if (isRegister.value) {
    ;(document.getElementById('confirm') as HTMLInputElement | null)?.focus()
  } else {
    submit()
  }
}

function checkCapsLock(e: KeyboardEvent) {
  if (typeof e.getModifierState === 'function') {
    capsLock.value = e.getModifierState('CapsLock')
  }
}

function validateField(field: string): boolean {
  delete errors[field]
  if (field === 'nickname') {
    if (isRegister.value && !form.nickname) errors.nickname = '请输入昵称'
    else if (isRegister.value && form.nickname.length > 30) errors.nickname = '昵称最多 30 个字'
  }
  if (field === 'username') {
    if (!form.username) errors.username = '请输入账号'
    else if (form.username.length < 3 || form.username.length > 30) errors.username = '账号长度需为 3–30 位'
    else if (!/^[a-zA-Z0-9_]+$/.test(form.username)) errors.username = '账号只能包含字母、数字和下划线'
  }
  if (field === 'password') {
    if (!form.password) errors.password = '请输入密码'
    else if (isRegister.value) {
      if (form.password.length < 8 || form.password.length > 32) errors.password = '密码长度需为 8–32 位'
      else if (!/[A-Za-z]/.test(form.password) || !/\d/.test(form.password)) errors.password = '密码需同时包含字母和数字'
    }
  }
  if (field === 'confirm') {
    if (!form.confirm) errors.confirm = '请再次输入密码'
    else if (form.confirm !== form.password) errors.confirm = '两次输入的密码不一致'
  }
  return !errors[field]
}

function validateAll() {
  const fields = isRegister.value ? ['nickname', 'username', 'password', 'confirm'] : ['username', 'password']
  let ok = true
  for (const f of fields) {
    if (!validateField(f)) ok = false
  }
  return ok
}

function fillDemo() {
  form.username = 'student'
  form.password = 'student123'
  serverError.value = ''
  Object.keys(errors).forEach((k) => delete errors[k])
}

async function submit() {
  serverError.value = ''
  if (!validateAll() || submitting.value) return
  submitting.value = true
  try {
    if (isRegister.value) {
      await auth.register({ username: form.username, password: form.password, nickname: form.nickname })
    } else {
      await auth.login({ username: form.username, password: form.password })
    }
    if (remember.value || isRegister.value) {
      localStorage.setItem('zhilan_remember_username', form.username)
    } else {
      localStorage.removeItem('zhilan_remember_username')
    }
    ui.success(isRegister.value ? '账号已创建，开始建立你的学习画像' : '登录成功')
    const rawRedirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const safeRedirect = rawRedirect.startsWith('/') && !rawRedirect.startsWith('//') ? rawRedirect : ''
    if (safeRedirect) {
      router.replace(safeRedirect)
    } else if (isRegister.value) {
      router.replace('/profile?onboarding=1')
    } else {
      router.replace(auth.isAdmin ? '/admin' : '/workspace')
    }
  } catch (e: any) {
    serverError.value = e?.message || '操作失败，请稍后重试'
    submitting.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100dvh;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 40px;
  background: #f2f0e9;
}

.auth-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 60% 58% at 8% 8%, rgba(213, 233, 223, 0.95) 0%, rgba(213, 233, 223, 0) 62%),
    radial-gradient(ellipse 56% 56% at 92% 88%, rgba(243, 228, 205, 0.9) 0%, rgba(243, 228, 205, 0) 60%),
    radial-gradient(ellipse 48% 52% at 72% 6%, rgba(224, 234, 241, 0.9) 0%, rgba(224, 234, 241, 0) 62%),
    #f3f1ea;
}

.auth-bg::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(36, 91, 73, 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgba(36, 91, 73, 0.055) 1px, transparent 1px);
  background-size: 32px 32px;
  mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.9), rgba(0, 0, 0, 0.45));
}

.auth-wrap {
  position: relative;
  z-index: 1;
  width: min(1320px, 100%);
  display: grid;
  grid-template-columns: minmax(0, 1.14fr) minmax(380px, 0.86fr);
  gap: clamp(32px, 5vw, 86px);
  align-items: center;
}

.brand-pane {
  min-width: 0;
}

.brand-lockup {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: var(--ink);
  text-decoration: none;
  animation: auth-rise 0.36s ease both;
}

.brand-lockup:hover {
  text-decoration: none;
}

.brand-mark {
  width: 46px;
  height: 46px;
  flex: 0 0 46px;
  filter: drop-shadow(0 8px 16px rgba(36, 91, 73, 0.16));
}

.brand-text strong {
  display: block;
  font-family: var(--font-serif);
  font-size: 24px;
  letter-spacing: 2px;
  line-height: 1.2;
  color: #19261f;
}

.brand-text small {
  display: block;
  font-size: 12px;
  color: #5e7066;
  letter-spacing: 0.6px;
  margin-top: 3px;
}

.hero-copy {
  margin-top: 30px;
  animation: auth-rise 0.36s 0.06s ease both;
}

.hero-copy h1 {
  font-family: var(--font-serif);
  font-weight: 700;
  font-size: clamp(34px, 4vw, 48px);
  line-height: 1.28;
  letter-spacing: 1px;
  color: #18251f;
}

.hero-copy p {
  margin-top: 14px;
  max-width: 520px;
  font-size: 14.5px;
  line-height: 1.8;
  color: #55675d;
}

.preview-card {
  margin-top: 26px;
  max-width: 640px;
  border-radius: 20px;
  background: rgba(255, 253, 248, 0.92);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 24px 60px rgba(35, 54, 44, 0.1), 0 2px 0 rgba(255, 255, 255, 0.7) inset;
  padding: 18px 20px 14px;
  outline: none;
  animation: auth-rise 0.36s 0.12s ease both;
}

.preview-card:focus-visible {
  box-shadow: 0 0 0 2px var(--pine), 0 24px 60px rgba(35, 54, 44, 0.1);
}

.preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebe5d9;
}

.preview-label {
  font-size: 12px;
  color: #77857c;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.preview-tabs {
  display: flex;
  gap: 2px;
}

.preview-tab {
  border: 0;
  background: transparent;
  padding: 5px 9px;
  font-size: 12.5px;
  color: #819087;
  border-bottom: 2px solid transparent;
  white-space: nowrap;
}

.preview-tab:hover {
  color: var(--ink);
}

.preview-tab.active {
  color: var(--pine-dark);
  font-weight: 600;
  border-bottom-color: var(--pine);
}

.preview-stage {
  min-height: 248px;
  padding: 16px 2px 8px;
}

.preview-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  border-top: 1px solid #ebe5d9;
  font-size: 11.5px;
  color: #8a968e;
}

.pv-dots {
  display: flex;
  gap: 6px;
}

.pv-dots button {
  width: 6px;
  height: 6px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  background: #d7d1c5;
  transition: width 0.2s, background 0.2s;
}

.pv-dots button.active {
  width: 18px;
  border-radius: 4px;
  background: var(--pine);
}

.pv-overline {
  font-size: 11px;
  color: #7e8c83;
  letter-spacing: 0.3px;
}

.pv-plan h3,
.pv-article h3,
.pv-graph h3 {
  font-size: 16.5px;
  font-weight: 600;
  margin-top: 3px;
  color: #1d2a24;
}

.pv-course-row,
.pv-article-top,
.pv-graph-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.pv-progress-label {
  text-align: right;
  line-height: 1.3;
}

.pv-progress-label strong {
  display: block;
  font-size: 20px;
  font-weight: 700;
  color: var(--pine);
}

.pv-progress-label span {
  font-size: 11px;
  color: #87938b;
}

.pv-task-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pv-task {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 9px;
  background: #faf7f0;
  border: 1px solid #eee8dc;
}

.pv-task.current {
  background: #f1f7f3;
  border-color: #cfe2d7;
}

.pv-task strong {
  display: block;
  font-size: 12.5px;
  font-weight: 600;
  color: #2b3831;
  line-height: 1.4;
}

.pv-task small {
  display: block;
  font-size: 11px;
  color: #87938b;
  margin-top: 1px;
}

.pv-task .check,
.pv-task .dot,
.pv-task .ring {
  width: 18px;
  height: 18px;
  flex: 0 0 18px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}

.pv-task .check {
  background: var(--pine);
  color: #fff;
}

.pv-task .dot {
  background: #fff;
  border: 5px solid var(--pine);
}

.pv-task .ring {
  background: #fff;
  border: 1.5px solid #c8c1b3;
}

.pv-status {
  font-size: 11px;
  color: var(--pine-dark);
  background: var(--pine-soft);
  border-radius: 5px;
  padding: 2px 8px;
  white-space: nowrap;
}

.pv-article-body {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  gap: 14px;
  margin-top: 12px;
}

.pv-outline {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 2px;
  border-right: 1px solid #ebe5d9;
  padding-right: 10px;
}

.pv-outline li {
  font-size: 11.5px;
  color: #7d8a82;
  padding: 5px 6px;
  border-radius: 5px;
  line-height: 1.4;
}

.pv-outline li.on {
  color: var(--pine-dark);
  background: #edf5f1;
  font-weight: 600;
}

.pv-code {
  border-radius: 9px;
  overflow: hidden;
  background: #1f2b26;
  border: 1px solid #17211d;
}

.pv-code-bar {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 7px 10px;
  background: #19231f;
  color: #8fa198;
  font-size: 10.5px;
}

.pv-code-bar span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #4f6258;
}

.pv-code-bar em {
  margin-left: 6px;
  font-style: normal;
}

.pv-code pre {
  margin: 0;
  padding: 10px 12px;
  color: #dce8e1;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11px;
  line-height: 1.6;
  overflow: hidden;
  white-space: pre;
}

.pv-code b { color: #e7b06a; font-weight: 500; }
.pv-code i { color: #9fc8b4; font-style: normal; }

.pv-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 11px;
  padding: 7px 10px;
  border-radius: 7px;
  background: #f7ebd8;
  color: #7a531f;
  font-size: 11.5px;
  line-height: 1.4;
}

.pv-legend {
  display: flex;
  gap: 10px;
  font-size: 11px;
  color: #849188;
  white-space: nowrap;
  padding-top: 3px;
}

.pv-legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.pv-legend i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  display: inline-block;
}

.m-high { background: #3f8069; }
.m-low { background: #d1c6b2; }

.kg-canvas {
  position: relative;
  height: 198px;
  margin-top: 6px;
}

.kg-canvas svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.kg-canvas path {
  stroke: #cfc7b8;
  stroke-width: 1.4;
  fill: none;
  stroke-dasharray: 3 3;
}

.kg-node {
  position: absolute;
  transform: translate(-50%, -50%);
  padding: 6px 12px;
  border-radius: 8px;
  background: #fbf8f1;
  border: 1px solid #ddd6c8;
  font-size: 12px;
  color: #42524a;
  white-space: nowrap;
  box-shadow: 0 2px 6px rgba(40, 55, 46, 0.05);
}

.kg-node.root {
  background: #234f3f;
  border-color: #234f3f;
  color: #fff;
  font-weight: 600;
  padding: 7px 15px;
}

.kg-node.high {
  background: #e3efe9;
  border-color: #b7d3c5;
  color: var(--pine-dark);
  font-weight: 600;
}

.kg-node.low {
  color: #7c807a;
}

.course-line {
  margin-top: 18px;
  font-size: 12px;
  color: #7c8981;
  line-height: 1.7;
  animation: auth-rise 0.36s 0.18s ease both;
}

.course-line span {
  display: inline-block;
  color: #4d6155;
  font-weight: 600;
  margin-right: 8px;
}

.form-pane {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  animation: auth-rise 0.36s 0.1s ease both;
}

.auth-card {
  width: 100%;
  max-width: 424px;
  background: #fffefb;
  border: 1px solid #e3ddd0;
  border-radius: 18px;
  box-shadow: 0 24px 60px rgba(35, 54, 44, 0.11);
  padding: 34px 34px 26px;
}

.card-head h2 {
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  letter-spacing: 0.3px;
  color: #1a2821;
}

.card-head p {
  margin-top: 7px;
  margin-bottom: 22px;
  font-size: 13px;
  color: #6f7d75;
  line-height: 1.65;
}

.form-alert {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  padding: 9px 11px;
  margin-bottom: 14px;
  border-radius: 8px;
  background: #fae7e2;
  border: 1px solid #efc9c0;
  color: #8d3529;
  font-size: 12.5px;
  line-height: 1.5;
}

.form-alert svg {
  flex: 0 0 16px;
  margin-top: 1px;
}

form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.field {
  gap: 6px;
}

.field > label {
  font-size: 12.5px;
  color: #3f4d45;
}

.input-box {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 48px;
  padding: 0 13px;
  border: 1px solid #d9d2c4;
  border-radius: 10px;
  background: #faf8f2;
  transition: border-color 0.15s, box-shadow 0.15s, background 0.15s;
}

.input-box > svg {
  color: #8a978f;
  flex: 0 0 17px;
}

.input-box:focus-within {
  border-color: var(--pine);
  background: #fffefb;
  box-shadow: 0 0 0 3px rgba(36, 91, 73, 0.12);
}

.input-box.invalid {
  border-color: #c2685a;
  background: #fffafa;
}

.input-box input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: #1d2822;
}

.input-box input::placeholder {
  color: #9aa59e;
}

.pwd-toggle {
  border: 0;
  background: transparent;
  padding: 5px;
  margin-right: -5px;
  color: #87948c;
  display: grid;
  place-items: center;
  border-radius: 6px;
}

.pwd-toggle:hover {
  color: var(--pine-dark);
  background: rgba(36, 91, 73, 0.07);
}

.caps-hint {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11.5px;
  color: #8a642c;
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: -2px;
}

.pwd-meter {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 2px;
}

.pwd-bars {
  display: flex;
  gap: 4px;
  flex: 1;
  max-width: 130px;
}

.pwd-bars span {
  height: 4px;
  flex: 1;
  border-radius: 99px;
  background: #e8e2d6;
  transition: background 0.2s;
}

.pwd-bars span.on {
  background: var(--pine);
}

.pwd-bars span.on.weak {
  background: #b97932;
}

.submit-btn {
  margin-top: 4px;
  width: 100%;
  height: 48px;
  border: 0;
  border-radius: 10px;
  background: var(--pine);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: background 0.15s, transform 0.1s;
}

.submit-btn:hover:not(:disabled) {
  background: var(--pine-dark);
}

.submit-btn:active:not(:disabled) {
  transform: translateY(1px);
}

.submit-btn:disabled {
  opacity: 0.72;
  cursor: wait;
}

.demo-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed #e4ddd0;
}

.link-btn {
  border: 0;
  background: transparent;
  padding: 0;
  color: var(--pine);
  font-size: 12.5px;
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.link-btn:hover {
  color: var(--pine-dark);
}

.switch-row {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #ebe5d9;
  text-align: center;
  font-size: 13px;
  color: #7a8780;
}

.switch-row a {
  margin-left: 5px;
  font-weight: 600;
  color: var(--pine-dark);
}

.form-foot {
  margin-top: 14px;
  font-size: 11.5px;
  color: #8a958e;
  letter-spacing: 0.3px;
  padding-right: 4px;
}

.preview-enter-active,
.preview-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}

.preview-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.preview-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@keyframes auth-rise {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 1080px) {
  .auth-wrap {
    gap: 32px;
    grid-template-columns: minmax(0, 1fr) minmax(360px, 0.9fr);
  }
  .pv-article-body {
    grid-template-columns: 124px minmax(0, 1fr);
  }
}

@media (max-width: 920px) {
  .auth-page {
    align-items: flex-start;
    padding: 30px 24px 40px;
  }
  .auth-wrap {
    grid-template-columns: minmax(0, 1fr);
    gap: 22px;
    max-width: 460px;
  }
  .preview-card,
  .course-line {
    display: none;
  }
  .hero-copy {
    margin-top: 20px;
  }
  .hero-copy h1 {
    font-size: 30px;
  }
  .hero-copy p {
    margin-top: 8px;
    font-size: 13.5px;
  }
  .form-pane {
    align-items: stretch;
  }
  .auth-card {
    max-width: none;
  }
  .form-foot {
    text-align: center;
    padding-right: 0;
  }
}

@media (max-width: 480px) {
  .auth-page {
    padding: 22px 14px 30px;
  }
  .brand-mark {
    width: 40px;
    height: 40px;
    flex-basis: 40px;
  }
  .brand-text strong {
    font-size: 21px;
  }
  .hero-copy h1 {
    font-size: 25px;
  }
  .hero-copy p {
    font-size: 13px;
  }
  .auth-card {
    padding: 24px 20px 20px;
    border-radius: 16px;
  }
  .card-head h2 {
    font-size: 24px;
  }
  .form-options {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }
}
</style>
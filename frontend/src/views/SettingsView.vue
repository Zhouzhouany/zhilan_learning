<template>
  <div>
    <div class="page-head">
      <div>
        <h1>设置</h1>
        <p>管理账号安全，查看当前学习偏好与系统信息。</p>
      </div>
    </div>

    <div class="settings-grid">
      <div class="col" style="gap: 14px">
        <section class="panel">
          <div class="panel-head">
            <div><h2>账号信息</h2><p>登录身份由管理员分配或注册时确定</p></div>
          </div>
          <div class="panel-body">
            <div class="account-row">
              <div class="avatar-xl">{{ auth.displayName.slice(0, 1) }}</div>
              <div class="grow">
                <div class="row wrap" style="gap: 8px">
                  <h3>{{ auth.displayName }}</h3>
                  <span class="tag" :class="auth.isAdmin ? 'tag-amber' : 'tag-green'">{{ auth.isAdmin ? '管理员' : '学习者' }}</span>
                </div>
                <p class="small muted" style="margin-top: 4px">账号：{{ auth.user?.username }}</p>
                <p class="small muted" style="margin-top: 2px">邮箱：{{ auth.user?.email || '未绑定' }}</p>
              </div>
              <button class="btn btn-secondary btn-sm" type="button" @click="logout"><LogOut :size="14" /> 退出登录</button>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div><h2>修改登录密码</h2><p>新密码需为 8–32 位，同时包含字母和数字</p></div>
          </div>
          <div class="panel-body">
            <form class="col" style="gap: 13px; max-width: 440px" novalidate @submit.prevent="changePassword">
              <div class="field">
                <label for="old-pwd">原密码</label>
                <div class="input-box" :class="{ invalid: errors.oldPassword }">
                  <LockKeyhole :size="16" />
                  <input id="old-pwd" v-model="pwd.oldPassword" :type="showOld ? 'text' : 'password'" autocomplete="current-password" placeholder="请输入当前密码" maxlength="32" @blur="validate('oldPassword')" />
                  <button type="button" class="pwd-toggle" :aria-label="showOld ? '隐藏密码' : '显示密码'" @click="showOld = !showOld"><EyeOff v-if="showOld" :size="16" /><Eye v-else :size="16" /></button>
                </div>
                <span v-if="errors.oldPassword" class="form-error">{{ errors.oldPassword }}</span>
              </div>
              <div class="field">
                <label for="new-pwd">新密码</label>
                <div class="input-box" :class="{ invalid: errors.newPassword }">
                  <LockKeyhole :size="16" />
                  <input id="new-pwd" v-model="pwd.newPassword" :type="showNew ? 'text' : 'password'" autocomplete="new-password" placeholder="8–32 位，包含字母和数字" maxlength="32" @blur="validate('newPassword')" />
                  <button type="button" class="pwd-toggle" :aria-label="showNew ? '隐藏密码' : '显示密码'" @click="showNew = !showNew"><EyeOff v-if="showNew" :size="16" /><Eye v-else :size="16" /></button>
                </div>
                <span v-if="errors.newPassword" class="form-error">{{ errors.newPassword }}</span>
              </div>
              <div class="field">
                <label for="confirm-pwd">确认新密码</label>
                <div class="input-box" :class="{ invalid: errors.confirm }">
                  <LockKeyhole :size="16" />
                  <input id="confirm-pwd" v-model="pwd.confirm" :type="showNew ? 'text' : 'password'" autocomplete="new-password" placeholder="再输入一次新密码" maxlength="32" @blur="validate('confirm')" @keydown.enter.prevent="changePassword" />
                </div>
                <span v-if="errors.confirm" class="form-error">{{ errors.confirm }}</span>
              </div>
              <div v-if="serverError" class="form-alert"><CircleAlert :size="15" /> {{ serverError }}</div>
              <div class="row" style="justify-content: flex-start">
                <button class="btn btn-primary" type="submit" :disabled="saving">
                  <LoaderCircle v-if="saving" class="spin" :size="15" />
                  {{ saving ? '正在修改' : '确认修改密码' }}
                </button>
              </div>
            </form>
          </div>
        </section>
      </div>

      <div class="col" style="gap: 14px">
        <section class="panel">
          <div class="panel-head">
            <div><h2>学习偏好</h2><p>来自你的学习画像，用于生成计划与资源</p></div>
            <router-link to="/profile" class="btn btn-ghost btn-sm">去修改</router-link>
          </div>
          <div class="panel-body">
            <div v-if="profileLoading" class="skeleton" style="height: 120px"></div>
            <div v-else-if="profileError" class="tiny muted" style="line-height: 1.8">
              学习偏好加载失败：{{ profileError }}
              <button class="link-btn" type="button" @click="loadProfile">重试</button>
            </div>
            <div v-else-if="profile" class="pref-list">
              <div><span>当前聚焦课程</span><strong>{{ profile.courseFocus || '未设置' }}</strong></div>
              <div><span>每日学习时长</span><strong>{{ profile.dailyMinutes || 60 }} 分钟</strong></div>
              <div><span>学习偏好</span><strong>{{ profile.learningStyle || '未填写' }}</strong></div>
              <div><span>当前画像版本</span><strong>v{{ profile.version || 1 }}</strong></div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div><h2>关于知澜智学</h2><p>系统版本与实现信息</p></div>
          </div>
          <div class="panel-body about-list">
            <div><span>系统名称</span><strong>知澜智学 · 计算机课程个性化学习系统</strong></div>
            <div><span>前端技术</span><strong>Vue 3 + TypeScript + Pinia + Vue Router + Vite</strong></div>
            <div><span>后端技术</span><strong>Spring Boot 3 + Spring MVC + MyBatis + MySQL 8</strong></div>
            <div><span>AI 能力</span><strong>DeepSeek 大模型（支持流式对话与 JSON 结构化生成）</strong></div>
            <div><span>当前版本</span><strong>v1.0.0</strong></div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { CircleAlert, Eye, EyeOff, LoaderCircle, LockKeyhole, LogOut } from 'lucide-vue-next'
import { api } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const router = useRouter()
const ui = useUiStore()

const profile = ref<any>(null)
const profileLoading = ref(true)
const profileError = ref('')

const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const errors = reactive<Record<string, string>>({})
const showOld = ref(false)
const showNew = ref(false)
const saving = ref(false)
const serverError = ref('')

onMounted(loadProfile)

async function loadProfile() {
  profileLoading.value = true
  profileError.value = ''
  try {
    profile.value = await api.profile.get()
  } catch (e: any) {
    profileError.value = e?.message || '加载失败'
  } finally {
    profileLoading.value = false
  }
}

function validate(field: string) {
  delete errors[field]
  if (field === 'oldPassword' && !pwd.oldPassword) errors.oldPassword = '请输入原密码'
  if (field === 'newPassword') {
    if (!pwd.newPassword) errors.newPassword = '请输入新密码'
    else if (pwd.newPassword.length < 8 || pwd.newPassword.length > 32) errors.newPassword = '新密码长度需为 8–32 位'
    else if (!/[A-Za-z]/.test(pwd.newPassword) || !/\d/.test(pwd.newPassword)) errors.newPassword = '新密码需同时包含字母和数字'
    else if (pwd.newPassword === pwd.oldPassword) errors.newPassword = '新密码不能与原密码相同'
  }
  if (field === 'confirm') {
    if (!pwd.confirm) errors.confirm = '请再次输入新密码'
    else if (pwd.confirm !== pwd.newPassword) errors.confirm = '两次输入的新密码不一致'
  }
  return !errors[field]
}

async function changePassword() {
  serverError.value = ''
  const ok = ['oldPassword', 'newPassword', 'confirm'].map(validate).every(Boolean)
  if (!ok || saving.value) return
  saving.value = true
  try {
    await api.auth.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
    Object.keys(errors).forEach((k) => delete errors[k])
    ui.success('密码已修改，下次登录请使用新密码')
  } catch (e: any) {
    serverError.value = e?.message || '修改失败，请稍后重试'
  } finally {
    saving.value = false
  }
}

function logout() {
  auth.logout()
  ui.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.settings-grid { display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr); gap: 16px; align-items: start; }
.account-row { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; }
.avatar-xl { width: 58px; height: 58px; flex: 0 0 58px; border-radius: 16px; background: #234f3f; color: #fff; display: grid; place-items: center; font-family: var(--font-serif); font-size: 25px; font-weight: 700; }
.account-row h3 { font-family: var(--font-serif); font-size: 21px; }
.input-box { display: flex; align-items: center; gap: 9px; height: 46px; padding: 0 12px; border: 1px solid var(--line-strong); border-radius: 9px; background: #faf8f2; transition: border-color .15s, box-shadow .15s; }
.input-box:focus-within { border-color: var(--pine); background: #fffefb; box-shadow: 0 0 0 3px rgba(36, 91, 73, .12); }
.input-box.invalid { border-color: #c2685a; background: #fffafa; }
.input-box > svg { color: #8a978f; flex: 0 0 16px; }
.input-box input { flex: 1; min-width: 0; height: 100%; border: 0; outline: none; background: transparent; font-size: 13.5px; color: #1d2822; }
.pwd-toggle { border: 0; background: transparent; padding: 5px; margin-right: -5px; color: #87948c; display: grid; place-items: center; border-radius: 6px; }
.pwd-toggle:hover { color: var(--pine-dark); background: rgba(36, 91, 73, .07); }
.form-alert { display: flex; align-items: flex-start; gap: 7px; padding: 9px 11px; border-radius: 8px; background: var(--red-soft); border: 1px solid #efc9c0; color: #8d3529; font-size: 12.5px; }
.form-alert svg { flex: 0 0 15px; margin-top: 2px; }
.pref-list, .about-list { display: flex; flex-direction: column; gap: 11px; }
.pref-list > div, .about-list > div { display: flex; flex-direction: column; gap: 2px; padding-bottom: 10px; border-bottom: 1px solid #f0ebe1; }
.pref-list > div:last-child, .about-list > div:last-child { border-bottom: 0; padding-bottom: 0; }
.pref-list span, .about-list span { font-size: 11.5px; color: var(--muted-2); }
.pref-list strong, .about-list strong { font-size: 13px; font-weight: 600; line-height: 1.6; color: #2d3d34; }
.link-btn { border: 0; background: transparent; color: var(--pine); font-weight: 600; padding: 0 2px; text-decoration: underline; }
@media (max-width: 900px) {
  .settings-grid { grid-template-columns: 1fr; }
}
</style>
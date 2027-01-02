<script setup>
import Paper from './components/Paper.vue'
import { paper } from './paper'
import { refreshPending } from './api'
const sampleRoles = Object.fromEntries(Object.entries(roles).filter(([k]) => k !== 'FINANCE'))
import { computed, ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  PanelLeft,
  ChevronRight,
  ChevronDown,
  Search,
  Bell,
  Maximize,
  Minimize,
  CircleHelp,
  LogOut,
  Settings,
  KeyRound,
  CircleCheck,
  CircleAlert,
  ArrowRight,
  MonitorPlay,
  Check,
  LogIn,
  ArrowUpRight,
} from 'lucide-vue-next'
import { user, role, offline, demo, put, get, switchUser, pendingCount, toasts, notify } from './api'
import { roles } from './format'
import { nav, workspaces } from './nav'
import { useForm, field } from './forms'

const router = useRouter(),
  route = useRoute()
const folded = ref(false),
  drawer = ref(false),
  pop = ref(''),
  search = ref(''),
  fullscreen = ref(false)
const links = computed(() => (role.value ? nav(role.value, user.value?.sample) : []))
const title = computed(() => links.value.find((x) => x.key === route.name)?.label)
const { form, open, confirm } = useForm()
const unread = ref(false)
let notices = []
async function refreshNotices() {
  if (!user.value) return
  try {
    notices = await get('/notices')
    unread.value =
      notices.length > 0 && sessionStorage.getItem('seen.' + role.value) !== String(notices[0].noticeId)
  } catch {
    unread.value = false
  }
}
watch([() => route.fullPath, user], () => {
  document.title = (title.value || '账号登录') + ' · 智慧医疗收费平台'
  drawer.value = false
  pop.value = ''
  search.value = ''
  if (route.name === 'notices' && notices.length) {
    sessionStorage.setItem('seen.' + role.value, String(notices[0].noticeId))
    unread.value = false
  }
})
watch(
  user,
  () => {
    form.value = null
    paper.value = null
    refreshPending()
    router.replace(user.value ? '/home' : '/login')
    refreshNotices()
  },
  { flush: 'post' },
)
function toggle(name) {
  pop.value = pop.value === name ? '' : name
}
function toggleNav() {
  if (innerWidth <= 900) drawer.value = !drawer.value
  else folded.value = !folded.value
}
function chooseRole(code) {
  pop.value = ''
  if (code !== role.value) demo(code)
}
function exit() {
  pop.value = ''
  if (offline) return location.reload()
  if (user.value.sample) return switchUser(null)
  confirm('退出登录', '确定要退出当前账号吗？', () => switchUser(null))
}
function password() {
  pop.value = ''
  open(
    '修改密码',
    [
      field('oldPassword', '当前密码', { type: 'password', wide: true }),
      field('newPassword', '新密码', { type: 'password', minlength: 6 }),
      field('confirm', '确认密码', { type: 'password' }),
    ],
    async (v) => {
      if (v.newPassword !== v.confirm) throw Error('两次输入的新密码不一致')
      await put('/auth/password', { oldPassword: v.oldPassword, newPassword: v.newPassword })
      switchUser(null)
    },
    { success: '修改成功，请重新登录' },
  )
}
async function full() {
  try {
    if (document.fullscreenElement) await document.exitFullscreen()
    else await document.documentElement.requestFullscreen()
  } catch {
    notify('当前浏览器不支持全屏', true)
  }
}
function onFull() {
  fullscreen.value = !!document.fullscreenElement
}
function keys(e) {
  if (e.key === 'Escape') {
    pop.value = ''
    drawer.value = false
  }
  if (
    (e.ctrlKey || e.metaKey) &&
    e.key.toLowerCase() === 'k' &&
    user.value &&
    !document.querySelector('dialog[open]')
  ) {
    e.preventDefault()
    pop.value = 'search'
    nextTick(() => document.querySelector('.finder input')?.focus())
  }
}
onMounted(() => {
  refreshPending()
  refreshNotices()
  window.addEventListener('keydown', keys)
  document.addEventListener('fullscreenchange', onFull)
})
onUnmounted(() => {
  window.removeEventListener('keydown', keys)
  document.removeEventListener('fullscreenchange', onFull)
})
</script>
<template>
  <div v-if="user" :class="['shell', { folded, drawer }]" @click="pop = ''">
    <div v-if="drawer" class="shade" @click="drawer = false"></div>
    <aside>
      <RouterLink to="/home" class="brand">
        <img src="/logo.svg" alt="" />
        <span>
          云康医疗
          <small>智慧医疗收费平台</small>
        </span>
      </RouterLink>
      <nav>
        <template v-for="l in links" :key="l.key">
          <div v-if="l.heading" class="nav-label">{{ l.heading }}</div>
          <RouterLink :title="l.label" :to="'/' + l.key" @click="drawer = false">
            <component :is="l.icon" />
            <span>{{ l.label }}</span>
            <b v-if="l.key === 'pending' && pendingCount">{{ pendingCount > 99 ? '99+' : pendingCount }}</b>
          </RouterLink>
        </template>
      </nav>
      <div class="side-end">
        <button title="帮助中心" @click.stop="pop = 'help'">
          <CircleHelp />
          <span>帮助中心</span>
        </button>
        <button title="账号设置" @click.stop="pop = 'settings'">
          <Settings />
          <span>账号设置</span>
        </button>
      </div>
    </aside>
    <div class="workspace">
      <header>
        <button class="icon nav-toggle" aria-label="展开或收起导航" @click="toggleNav"><PanelLeft /></button>
        <div class="crumb">
          <span>{{ workspaces[role] }}</span>
          <ChevronRight />
          <b>{{ title }}</b>
        </div>
        <div class="tools">
          <button class="finder-btn" @click.stop="pop = 'search'" title="搜索功能">
            <Search />
            <span>搜索功能</span>
            <kbd>Ctrl K</kbd>
          </button>
          <div v-if="user.sample" class="pop-wrap" @click.stop>
            <button class="demo" @click="toggle('demo')">
              <MonitorPlay />
              演示模式
              <ChevronDown />
            </button>
            <div v-if="pop === 'demo'" class="popup">
              <small>切换演示角色</small>
              <button v-for="(name, code) in sampleRoles" :key="code" @click="chooseRole(code)">
                {{ name }}
                <Check v-if="code === role" />
              </button>
              <button class="separate" @click="exit">
                <LogIn />
                {{ offline ? '重置演示' : '账号登录' }}
              </button>
            </div>
          </div>
          <button class="icon expand" :title="fullscreen ? '退出全屏' : '全屏'" @click="full">
            <Minimize v-if="fullscreen" />
            <Maximize v-else />
          </button>
          <RouterLink class="icon bell" to="/notices" aria-label="通知公告">
            <Bell />
            <i v-if="unread"></i>
          </RouterLink>
          <div class="pop-wrap" @click.stop>
            <button class="user" @click="toggle('user')">
              <img v-if="user.sample && role === 'CASHIER'" src="/avatar.svg" alt="" />
              <b v-else class="avatar">{{ (user.fullName || user.username)?.[0] }}</b>
              <span>
                {{ user.fullName || user.username }}
                <small>{{ roles[role] }}</small>
              </span>
              <ChevronDown />
            </button>
            <div class="popup" v-if="pop === 'user'">
              <button @click="pop = 'settings'">
                <Settings />
                账号设置
              </button>
              <button @click="exit">
                <LogOut />
                {{ offline ? '重置演示' : user.sample ? '退出演示' : '退出登录' }}
              </button>
            </div>
          </div>
        </div>
      </header>
      <main>
        <RouterView v-if="title" :key="role + route.fullPath" />
      </main>
    </div>
    <Modal v-if="pop === 'search'" title="搜索功能" @close="pop = ''">
      <div class="finder" @click.stop>
        <input v-model.trim="search" autofocus placeholder="输入功能名称，例如挂号" />
        <RouterLink
          v-for="l in links.filter((i) => i.label.includes(search))"
          :key="l.key"
          :to="'/' + l.key"
          @click="pop = ''"
        >
          <component :is="l.icon" />
          {{ l.label }}
          <ArrowRight />
        </RouterLink>
        <RouterLink
          v-if="role === 'CASHIER' && search"
          :to="{ path: '/patients', query: { q: search } }"
          @click="pop = ''"
        >
          <Search />
          在患者档案中查询
          <ArrowUpRight />
        </RouterLink>
        <p v-else-if="!links.some((i) => i.label.includes(search))" class="hint">未找到相关功能</p>
      </div>
    </Modal>
    <Modal v-if="pop === 'settings'" title="账号设置" @close="pop = ''">
      <div @click.stop>
        <dl>
          <dt>姓名</dt>
          <dd>{{ user.fullName || user.username }}</dd>
          <dt>当前角色</dt>
          <dd>{{ roles[role] }}</dd>
          <dt>账号</dt>
          <dd>{{ user.username || '演示账号' }}</dd>
        </dl>
        <p v-if="user.sample" class="hint">
          演示操作仅保存在当前页面，刷新后恢复示例数据。请勿输入真实个人信息。
        </p>
        <div class="actions">
          <button v-if="!user.sample" class="btn" @click="password">
            <KeyRound />
            修改密码
          </button>
          <button class="btn primary" @click="exit">
            {{ offline ? '重置演示' : user.sample ? '前往账号登录' : '退出登录' }}
          </button>
        </div>
      </div>
    </Modal>
    <Modal v-if="pop === 'help'" title="帮助中心" @close="pop = ''">
      <article @click.stop>
        <h3>{{ workspaces[role] }}使用指南</h3>
        <p v-if="user.sample">当前使用虚构数据。点击顶部「演示模式」可切换角色，刷新页面会重置演示操作。</p>
        <p v-if="role === 'CASHIER'">
          初诊患者先在「患者档案」建档，再选择挂号。通过「门诊收费」核对患者、金额与支付方式。退费请在「收退费记录」中找到原单并填写退费原因。
        </p>
        <p v-if="role === 'PATIENT'">
          在「预约挂号」中选择医生和时段，提交后前往「自助缴费」。已就诊的挂号可以查看病历和检查结果。
        </p>
        <p v-if="role === 'DOCTOR'">
          从待就诊队列接诊，填写病历并开单。保存的草稿可通过已就诊列表继续编辑，归档后不可修改。
        </p>
        <p v-if="role === 'PHARMACIST'">
          在药品管理中维护库存和药价。核对已付费的处方后，选择发药或填写原因退回。
        </p>
        <p v-if="role === 'FINANCE'">
          在财务对账中查看交班记录、办理已结束月份的月结，或从外部流水导入金额核对差异。接口与补偿用于记录待核实的外部回执。
        </p>
        <p v-if="role === 'ADMIN'">
          先维护科室、员工和医疗项目，再按医生与日期创建排班。运营报表支持按区间统计与导出。
        </p>
        <p>使用 Ctrl + K 快速查找功能。若提交时网络异常，请先核对最新记录，避免重复提交。</p>
      </article>
    </Modal>
    <Paper v-if="paper" />
    <FormModal v-if="form" :config="form" @close="form = null" />
  </div>
  <RouterView v-else-if="route.name === 'login'" />
  <div class="toasts" aria-live="polite">
    <div v-for="t in toasts" :key="t.id" :class="{ bad: t.error }">
      <CircleAlert v-if="t.error" />
      <CircleCheck v-else />
      {{ t.message }}
    </div>
  </div>
</template>

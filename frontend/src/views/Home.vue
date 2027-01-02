<script setup>
import NoticeStrip from '../components/NoticeStrip.vue'
import Advice from '../components/Advice.vue'
import { ref, computed, onUnmounted } from 'vue'
import { CalendarDays, Clock3, ChevronRight, Sun, Moon, Megaphone } from 'lucide-vue-next'
import Overview from '../components/Overview.vue'
import { get, role, user, useLoad } from '../api'
import { date, time, payType, money } from '../format'
import { quick } from '../nav'
import Stats from '../components/Stats.vue'
import Queue from '../components/Queue.vue'
const now = ref(new Date())
const timer = setInterval(() => {
  now.value = new Date()
}, 1000)
onUnmounted(() => clearInterval(timer))
const greeting = computed(() => {
  const h = now.value.getHours()
  return h < 6 ? '凌晨好' : h < 11 ? '上午好' : h < 14 ? '中午好' : h < 18 ? '下午好' : '晚上好'
})
const cashier = role.value === 'CASHIER'
const billing = cashier || role.value === 'PATIENT'
const daily = useLoad(async () =>
  Promise.all(
    Array.from(
      { length: 7 },
      async (_, i) => (await get('/reports/cashier-daily', { date: date(i - 6) })).summary,
    ),
  ),
)
const parts = useLoad(() =>
  Promise.all(
    [1, 2, 3].map(async (bizType) => (await get('/billing/pending', { bizType, pageSize: 1 })).total),
  ),
)
const notices = useLoad(() => get('/notices'), [])
const focus = {
  FINANCE: [
    'finance',
    '近期结账',
    '/finance/closings',
    {},
    [
      ['period', '账期'],
      ['operatorId', '员工编号'],
      ['total', '净额', money],
      ['diff', '差异', money],
    ],
  ],
  ADMIN: [
    'audit',
    '医保待复核',
    '/audit/alerts',
    { auditStatus: 0 },
    [
      ['payId', '缴费编号'],
      ['riskDetail', '风险说明'],
      ['createdAt', '生成时间'],
    ],
  ],
  DOCTOR: [
    'registrations',
    '待接诊患者',
    '/registrations',
    { status: 1 },
    [
      ['queueNo', '序号'],
      ['fullName', '患者'],
      ['deptName', '科室'],
      ['workDate', '预约日期'],
    ],
  ],
  PHARMACIST: [
    'pharmacy',
    '待审处方',
    '/pharmacy/pending',
    {},
    [
      ['rxNo', '处方单号'],
      ['fullName', '患者'],
      ['doctorName', '医生'],
      ['totalAmount', '金额', money],
    ],
  ],
}[role.value]
const overviewKey = ref(0)
function refresh() {
  overviewKey.value++
  if (cashier) {
    daily.load()
    parts.load()
  }
  notices.load()
}
refresh()
const counts = parts.data
const total = computed(() => counts.value?.reduce((a, b) => a + b, 0) || 0)
const percent = (i) => (total.value ? (counts.value[i] * 100) / total.value : 0)
const start = (i) => (counts.value.slice(0, i).reduce((a, b) => a + b, 0) * 100) / (total.value || 1)
</script>
<template>
  <div class="home">
    <section class="welcome">
      <svg class="swoosh" viewBox="0 0 1200 180" preserveAspectRatio="none" aria-hidden="true">
        <path fill="#ffffff42" d="M280 180Q490 150 610 80T990 0H1200V180Z" />
        <path fill="#fff4" d="M300 180Q480 50 730 105T1200 30V180Z" />
        <path stroke="#fffa" fill="none" d="M0 150Q300 220 583 118T1200 22" />
        <path
          v-for="n in 8"
          :key="n"
          stroke="#ffffff44"
          fill="none"
          :d="'M0 ' + (122 + n * 6) + ' Q330 265 650 ' + (68 + n * 4) + ' T1200 10'"
        />
      </svg>
      <div class="hello">
        <h1>
          {{ greeting }}，{{ user.fullName || user.username }}
          <Moon v-if="now.getHours() >= 18 || now.getHours() < 6" />
          <Sun v-else />
        </h1>
        <div class="today">
          <CalendarDays />
          {{ now.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' }) }}
          {{ '星期' + '日一二三四五六'[now.getDay()] }}
          <i></i>
          <Clock3 />
          {{ time(now) }}
        </div>
      </div>
      <img class="hospital" src="/hospital.png" alt="" />
    </section>
    <NoticeStrip :items="notices.data.value" />
    <Advice v-if="role === 'PATIENT' && !user.sample" />
    <Overview v-if="!cashier" :key="overviewKey" />
    <Stats v-else-if="daily.data.value" :days="daily.data.value" />
    <div v-else-if="daily.error.value" class="card hint">
      {{ daily.error.value }}
      <button class="link" @click="refresh">重新获取日报</button>
    </div>
    <div class="home-grid">
      <Queue v-if="billing" compact @settled="refresh" />
      <section v-else class="card">
        <div class="card-head">
          <h2>{{ focus[1] }}</h2>
          <RouterLink :to="'/' + focus[0]" class="more">
            查看全部
            <ChevronRight />
          </RouterLink>
        </div>
        <Grid compact :columns="focus[4]" :source="focus[2]" :params="focus[3]" :size="7" />
      </section>
      <div class="right-stack">
        <section class="card shortcut">
          <div class="card-head"><h2>快捷操作</h2></div>
          <div class="shortcuts">
            <RouterLink
              v-for="([label, icon, key, action], i) in quick[role]"
              :key="label"
              :class="'tone' + [0, 1, 3, 2][i]"
              :to="{ path: '/' + key, query: { action } }"
            >
              <span><component :is="icon" /></span>
              {{ label }}
            </RouterLink>
          </div>
        </section>
        <section v-if="cashier" class="card share">
          <div class="card-head">
            <h2>待缴费构成</h2>
            <span class="muted">按笔数</span>
          </div>
          <div v-if="counts" class="ring-body">
            <div class="ring">
              <svg viewBox="0 0 120 120" aria-hidden="true">
                <circle v-if="!total" cx="60" cy="60" r="50" fill="none" stroke="#edf2f9" stroke-width="16" />
                <circle
                  v-for="(n, i) in counts"
                  :key="i"
                  :class="'tone' + [0, 1, 3][i]"
                  cx="60"
                  cy="60"
                  r="50"
                  fill="none"
                  stroke="var(--tone)"
                  stroke-width="16"
                  pathLength="100"
                  :stroke-dasharray="Math.max(0, percent(i) - (total === n ? 0 : 0.7)) + ' 100'"
                  :stroke-dashoffset="-start(i)"
                  transform="rotate(-90 60 60)"
                />
              </svg>
              <div>
                <strong>{{ total }}</strong>
                总笔数
              </div>
            </div>
            <div class="legend">
              <RouterLink
                v-for="(n, i) in counts"
                :key="i"
                :to="{ path: '/pending', query: { type: i + 1 } }"
                :class="'tone' + [0, 1, 3][i]"
              >
                <i></i>
                {{ payType[i + 1] }}
                <b>{{ n }} 笔</b>
                <small>{{ Math.round(percent(i)) }}%</small>
              </RouterLink>
            </div>
          </div>
          <div v-else-if="parts.error.value" class="empty">
            {{ parts.error.value }}
            <button class="link" @click="refresh">重试</button>
          </div>
        </section>
        <section v-else class="card">
          <div class="card-head">
            <h2>医院公告</h2>
            <RouterLink to="/notices" class="more">
              更多
              <ChevronRight />
            </RouterLink>
          </div>
          <RouterLink
            v-for="n in notices.data.value.slice(0, 4)"
            :key="n.noticeId"
            to="/notices"
            class="notice-line"
          >
            <Megaphone />
            {{ n.title }}
          </RouterLink>
          <div v-if="!notices.data.value.length" class="empty">{{ notices.error.value || '暂无公告' }}</div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import {
  CreditCard,
  Stethoscope,
  CalendarDays,
  ClipboardCheck,
  PackageOpen,
  Pill,
  ShieldAlert,
  Wallet,
  Files,
  ChartNoAxesCombined,
  UsersRound,
  Clock3,
} from 'lucide-vue-next'
import { get, useLoad, role } from '../api'
import { money, date } from '../format'
const pages = {
  ADMIN: async () => {
    const { summary: s, departments } = await get('/reports/dashboard', {
      startDate: date(),
      endDate: date(),
    })
    return [
      [Wallet, '全院今日收费', money(s.paidAmount)],
      [UsersRound, '今日接诊人次', departments.reduce((a, b) => a + b.visits, 0)],
      [Files, '全院今日退费', money(s.refundAmount)],
      [ChartNoAxesCombined, '全院今日净收入', money(s.netIncome)],
    ]
  },
  PATIENT: async () => {
    const [card, regs, visited, paid] = await Promise.all([
      get('/cards/me'),
      get('/registrations/my', { status: 1, pageSize: 1 }),
      get('/registrations/my', { status: 2, pageSize: 1 }),
      get('/billing/my', { status: 1, pageSize: 1 }),
    ])
    return [
      [CreditCard, '医疗卡余额', card?.card ? money(card.card.balance) : '未办卡'],
      [CalendarDays, '待就诊', regs.total],
      [Stethoscope, '已就诊', visited.total],
      [Files, '已缴费订单', paid.total],
    ]
  },
  DOCTOR: async () => {
    const [schedule, waiting, done] = await Promise.all([
      get('/schedules/my'),
      get('/registrations', { workDate: date(), status: 1, pageSize: 1 }),
      get('/registrations', { workDate: date(), status: 2, pageSize: 1 }),
    ])
    const today = schedule.filter((r) => r.workDate === date() && r.status === 1)
    return [
      [CalendarDays, '今日出诊时段', today.length],
      [ClipboardCheck, '今日已接诊', done.total],
      [Clock3, '今日待接诊', waiting.total],
      [Stethoscope, '今日剩余号源', today.reduce((a, r) => a + r.remainingSlots, 0)],
    ]
  },
  PHARMACIST: async () => {
    const [rx, w] = await Promise.all([get('/pharmacy/pending', { pageSize: 1 }), get('/medicines/warnings')])
    return [
      [Files, '待审处方', rx.total],
      [PackageOpen, '高库存品种', w.highStock.length],
      [ShieldAlert, '低库存品种', w.lowStock.length],
      [Pill, '效期预警品种', w.expiring.length],
    ]
  },
}
pages.FINANCE = pages.ADMIN
const { load, data, error } = useLoad(pages[role.value], [])
load()
</script>
<template>
  <section v-if="error" class="card pad">
    {{ error }}
    <button class="link" @click="load()">重试</button>
  </section>
  <section v-else-if="data.length" class="stats">
    <div v-for="([icon, label, value], i) in data" :key="label" class="card stat" :class="'tone' + i">
      <div class="stat-title">
        <span><component :is="icon" /></span>
        {{ label }}
      </div>
      <strong>{{ value }}</strong>
    </div>
  </section>
</template>

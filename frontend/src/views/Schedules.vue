<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Plus } from 'lucide-vue-next'
import { role, user, get, put, post, useLoad } from '../api'
import { date, money, slots } from '../format'
import { useForm, select, field, number, price } from '../forms'
const admin = role.value === 'ADMIN',
  grid = ref(),
  workDate = ref(date()),
  deptId = ref('')
function resetFilters() {
  doc.value = slot.value = deptId.value = ''
  calendar.load()
}
function dayView(d) {
  workDate.value = d
  mode.value = '日排班'
}
const mode = ref('周排班'),
  doc = ref(''),
  slot = ref('')
const days = computed(() => {
  const base = new Date((workDate.value || date()) + 'T12:00:00')
  if (mode.value === '周排班') base.setDate(base.getDate() - ((base.getDay() + 6) % 7))
  return Array.from({ length: mode.value === '周排班' ? 7 : 1 }, (_, i) => {
    const d = new Date(base)
    d.setDate(d.getDate() + i)
    return d.toLocaleDateString('sv-SE')
  })
})
function move(i) {
  const d = new Date((workDate.value || date()) + 'T12:00:00')
  d.setDate(d.getDate() + i * days.value.length)
  workDate.value = d.toLocaleDateString('sv-SE')
}
const calendar = useLoad(async () => {
  const [start] = days.value,
    end = days.value.at(-1)
  if (!user.value.sample) return get('/schedules/calendar', { start, end })
  const rows = await get(admin ? '/schedules/available' : '/schedules/my')
  return rows.filter((r) => r.workDate >= start && r.workDate <= end)
}, [])
watch(days, () => calendar.load(), { immediate: true })
const rows = computed(() =>
  calendar.data.value.filter(
    (r) =>
      (!deptId.value || r.deptId == deptId.value) &&
      (!slot.value || r.timeSlot == slot.value) &&
      (!doc.value || (r.doctorName || String(r.doctorId)).includes(doc.value)),
  ),
)
const { form, open } = useForm()
const columns = [
  ['scheduleId', '排班编号'],
  ['doctorName', '医生', (v, r) => v || '编号 ' + r.doctorId],
  ['deptName', '科室', (v, r) => v || depts.value.find((d) => d.deptId === r.deptId)?.deptName || r.deptId],
  ['workDate', '出诊日期'],
  ['timeSlot', '时段', (v) => slots[v]],
  ['regFee', '挂号费', money],
  ['remainingSlots', '剩余 / 总号源', (v, r) => v + ' / ' + r.totalSlots],
  ['status', '状态', (v) => (v === 1 ? '出诊' : '停诊')],
]
if (admin) columns.push(['action', '操作'])
const { data: depts, load, error } = useLoad(() => get('/departments'), [])
const count = number('totalSlots', '总号源')
async function create() {
  open(
    '新增排班',
    [
      number('doctorId', '医生员工编号'),
      select(
        'deptId',
        '科室',
        depts.value.map((d) => ({ value: d.deptId, label: d.deptName })),
      ),
      field('workDate', '出诊日期', { type: 'date', min: date() }),
      select('timeSlot', '时段', slots),
      count,
      price('regFee', '挂号费（元）'),
    ],
    (v) => post('/admin/schedules', v),
    { initial: { workDate: workDate.value || date(), timeSlot: 1, totalSlots: 20, regFee: 15 } },
  )
}
const action = useRoute().query.action
load().then(() => {
  if (admin && action === 'new') create()
})
function edit(r = {}) {
  open(
    '修改排班',
    [
      ...(!r.scheduleId ? [number('scheduleId', '排班编号')] : []),
      { ...count, optional: true },
      select('status', '出诊状态', ['', '出诊', '停诊']),
    ],
    ({ scheduleId, ...v }) => put('/admin/schedules/' + (r.scheduleId || scheduleId), v),
    { initial: r, text: '停诊和恢复出诊会自动发布公告。如仍有未完结的预约，请先协调改约或退号。' },
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ admin ? '排班管理' : '我的排班' }}</h1>
      <div v-if="admin" class="row">
        <button class="btn" @click="edit()">按编号调整</button>
        <button class="btn primary" @click="create">
          <Plus />
          新增排班
        </button>
      </div>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
    <section class="card">
      <div class="filters">
        <button
          v-for="m in ['周排班', '日排班']"
          :key="m"
          :class="['btn', { primary: mode === m }]"
          @click="mode = m"
        >
          {{ m }}
        </button>
        <button class="btn" @click="move(-1)">上一{{ mode[0] }}</button>
        <input v-model="workDate" type="date" aria-label="出诊日期" />
        <button class="btn" @click="move(1)">下一{{ mode[0] }}</button>
        <button class="btn" @click="workDate = date()">今天</button>
        <select v-model="deptId" aria-label="科室">
          <option value="">全部科室</option>
          <option v-for="d in depts" :key="d.deptId" :value="d.deptId">{{ d.deptName }}</option>
        </select>
        <select v-model="slot" aria-label="出诊时段">
          <option value="">全部时段</option>
          <option v-for="n in 3" :key="n" :value="n">{{ slots[n] }}</option>
        </select>
        <input v-if="admin" v-model.trim="doc" placeholder="查找医生" type="search" />
        <button class="link" @click="resetFilters">重置</button>
      </div>
      <div v-if="calendar.error.value" class="error">{{ calendar.error.value }}</div>
      <div v-else-if="calendar.loading.value" class="empty">正在加载排班…</div>
      <div v-else-if="days.length === 7" class="week">
        <article v-for="(d, i) in days" :key="d" :class="{ currentDay: d === date() }">
          <button class="link" @click="dayView(d)">周{{ '一二三四五六日'[i] }}　{{ d.slice(5) }}</button>
          <span v-if="!rows.some((r) => r.workDate === d)">暂无排班</span>
          <button
            v-for="r in rows.filter((r) => r.workDate === d)"
            :key="r.scheduleId"
            class="duty"
            :class="{ off: r.status !== 1 || !r.remainingSlots }"
            @click="admin && edit(r)"
          >
            <small>{{ slots[r.timeSlot] }} · #{{ r.scheduleId }}</small>
            <b>
              {{ r.doctorName || '本人' }} ·
              {{ r.deptName || depts.find((x) => x.deptId === r.deptId)?.deptName }}
            </b>
            {{ r.status !== 1 ? '已停诊' : '余 ' + r.remainingSlots + ' / ' + r.totalSlots }}
            <br />
            {{ money(r.regFee) }}
          </button>
        </article>
      </div>
      <Grid v-else ref="grid" :source="rows" :columns="columns">
        <template #action="{ row: r }"><button class="link" @click="edit(r)">调整排班</button></template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @done="calendar.load()" @close="form = null" />
  </div>
</template>
<style scoped>
.week {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  min-height: 360px;
}
.week article {
  border-top: 1px solid #e5ecf1;
  border-right: 1px solid #e5ecf1;
  padding: 12px 8px;
}
.week article.currentDay {
  background: #f0f7ff;
}
.week article > .link {
  display: block;
  margin: 0 auto 15px;
}
.week article > span {
  display: block;
  text-align: center;
  color: #899bad;
  font-size: 12px;
}
.duty {
  display: block;
  width: 100%;
  border-radius: 9px;
  padding: 12px 9px;
  text-align: left;
  background: #e5f7f2;
  color: #08695e;
  margin-bottom: 8px;
  line-height: 1.8;
  overflow-wrap: anywhere;
}
.duty b {
  display: block;
}
.off {
  background: #f2f3f7;
  color: #68768d;
}
@media (max-width: 1120px) {
  .week {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 600px) {
  .week {
    grid-template-columns: 1fr;
  }
  .week article > .link {
    margin: 0 0 8px;
  }
  .week article > span {
    text-align: left;
  }
}
</style>

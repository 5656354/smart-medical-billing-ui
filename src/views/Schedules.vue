<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { Plus } from 'lucide-vue-next'
import { role, get, put, post, useLoad } from '../api'
import { date, money, slots } from '../format'
import { useForm, select, field, number, price } from '../forms'
const admin = role.value === 'ADMIN',
  grid = ref(),
  workDate = ref(''),
  deptId = ref('')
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
    { initial: r, text: '停诊或满号排班可通过排班编号调整。' },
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
      <div v-if="admin" class="filters">
        <b>可预约排班</b>
        <input v-model="workDate" type="date" aria-label="出诊日期" />
        <select v-model="deptId" aria-label="科室">
          <option value="">全部科室</option>
          <option v-for="d in depts" :key="d.deptId" :value="d.deptId">{{ d.deptName }}</option>
        </select>
        <button class="btn" @click="workDate = deptId = ''">重置</button>
      </div>
      <Grid
        ref="grid"
        :source="admin ? '/schedules/available' : '/schedules/my'"
        :columns="columns"
        :params="{ workDate, deptId }"
      >
        <template #action="{ row: r }"><button class="link" @click="edit(r)">调整排班</button></template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @close="form = null" @done="grid.reload()" />
  </div>
</template>

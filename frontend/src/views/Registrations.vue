<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, Search } from 'lucide-vue-next'
import { role, post, get, useLoad, refreshPending } from '../api'
import { date, money, slots, regState, options } from '../format'
import { useForm } from '../forms'
import Visit from '../components/Visit.vue'
const route = useRoute()
import { ticket } from '../paper'
const filterDoc = ref(''),
  filterDept = ref(''),
  filterSlot = ref(''),
  nameFilter = ref(''),
  slotFilter = ref(''),
  proof = ref()
function changed() {
  grid.value.reload()
  refreshPending()
}
const patient = role.value === 'PATIENT',
  cashier = role.value === 'CASHIER',
  doctor = role.value === 'DOCTOR'
const grid = ref(),
  workDate = ref(''),
  term = ref(''),
  applied = ref(''),
  visit = ref()
const status = ref(doctor ? (route.query.action === 'visited' ? 2 : 1) : '')
const patientFilter = ref(cashier ? route.query.patientId : '')
const params = computed(() => ({
  workDate: workDate.value,
  status: status.value,
  regNo: applied.value,
  patientId: patientFilter.value,
  doctorId: filterDoc.value,
  deptId: filterDept.value,
  timeSlot: filterSlot.value,
}))
const columns = [
  ['regNo', '挂号单号'],
  ['fullName', '患者'],
  ['deptName', '科室'],
  ['doctorName', '医生'],
  ['workDate', '就诊日期', (v, r) => v + ' ' + slots[r.timeSlot]],
  ['queueNo', '序号'],
  ['regFee', '挂号费', money],
  ['status', '状态'],
]
if (patient || cashier || doctor) columns.push(['action', '操作'])
const { form, confirm } = useForm()
const booking = ref(),
  day = ref(date()),
  dept = ref(''),
  pid = ref(route.query.patientId || ''),
  slot = ref()
const departments = useLoad(() => get('/departments'), [])
const { data, load, error, loading } = useLoad(
  () => get('/schedules/available', { workDate: day.value, deptId: dept.value }),
  [],
)
const filtered = computed(() =>
  data.value.filter(
    (s) =>
      (!slotFilter.value || s.timeSlot == slotFilter.value) &&
      (!nameFilter.value || s.doctorName.includes(nameFilter.value)),
  ),
)
function book(row = {}) {
  proof.value = null
  nameFilter.value = slotFilter.value = ''
  booking.value = row
  day.value = date()
  dept.value = row.deptId || ''
  slot.value = null
  if (!departments.data.value.length) departments.load()
  load()
}
watch([day, dept], () => {
  slot.value = null
  if (booking.value) load()
})
departments.load()
if (route.query.action === 'new' && (cashier || patient)) book()
const submitting = ref(false),
  message = ref(''),
  created = ref(null)
async function submit() {
  if (submitting.value || !slot.value) return
  submitting.value = true
  message.value = ''
  try {
    const scheduleId = slot.value.scheduleId
    let regId = booking.value.regId
    if (regId) {
      await post('/registrations/' + booking.value.regId + '/reschedule', { targetScheduleId: scheduleId })
      created.value = '改约成功'
    } else {
      regId = await post(
        patient ? '/registrations/online' : '/registrations/window',
        patient ? { scheduleId } : { scheduleId, patientId: pid.value },
      )
      created.value = '挂号成功'
    }
    grid.value.first()
    refreshPending()
    try {
      const { records } = await get(patient ? '/registrations/my' : '/registrations', {
        scheduleId,
        patientId: patient ? undefined : booking.value.patientId || pid.value,
        pageSize: 100,
      })
      proof.value = records.find((r) => r.regId == regId)
    } catch {
      /* 列表中仍可补打 */
    }
  } catch (e) {
    message.value = e.message
  } finally {
    submitting.value = false
  }
}
function close() {
  booking.value = null
  created.value = null
  message.value = ''
}
function change(r, cancel) {
  confirm(
    cancel ? '取消挂号' : '标记爽约',
    r.regNo + ' · ' + r.fullName + (cancel && r.status === 1 ? '\n取消后需到收费窗口办理退费。' : ''),
    () => post('/registrations/' + r.regId + (cancel ? '/cancel' : '/no-show')),
    true,
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ doctor ? '门诊接诊' : patient ? '预约挂号' : '挂号管理' }}</h1>
      <button v-if="cashier || patient" class="btn primary" @click="book()">
        <Plus />
        {{ cashier ? '窗口挂号' : '新增预约' }}
      </button>
    </div>
    <div class="card">
      <form
        class="filters"
        @submit.prevent="
          () => {
            applied = term
            grid.first()
          }
        "
      >
        <input v-model.trim="term" type="search" placeholder="挂号单号" />
        <button v-if="patientFilter" class="btn" type="button" @click="patientFilter = ''">
          患者 {{ patientFilter }} ×
        </button>
        <input type="date" aria-label="就诊日期" v-model="workDate" />
        <select v-model="filterDept" aria-label="科室筛选">
          <option value="">全部科室</option>
          <option v-for="d in departments.data.value" :key="d.deptId" :value="d.deptId">
            {{ d.deptName }}
          </option>
        </select>
        <input v-if="!doctor" type="number" min="1" placeholder="医生编号" v-model="filterDoc" />
        <select aria-label="挂号时段" v-model="filterSlot">
          <option value="">全部时段</option>
          <option v-for="n in 3" :key="n" :value="n">{{ slots[n] }}</option>
        </select>
        <select v-model="status" aria-label="挂号状态">
          <option v-if="!doctor" value="">全部状态</option>
          <option v-for="o in options(regState, doctor ? [0, 3, 4, 5] : [])" :key="o.value" :value="o.value">
            {{ o.label }}
          </option>
        </select>
        <button class="btn primary">
          <Search />
          查询
        </button>
        <button
          class="btn"
          type="button"
          @click="
            () => {
              filterDoc = filterDept = filterSlot = patientFilter = term = applied = workDate = ''
              status = doctor ? 1 : ''
            }
          "
        >
          重置
        </button>
      </form>
      <Grid
        ref="grid"
        :source="patient ? '/registrations/my' : '/registrations'"
        :params="params"
        :columns="columns"
      >
        <template #status="{ row: r }">
          <span class="tag" :class="'tone' + [2, 0, 1, 4, 3, 4][r.status]">{{ regState[r.status] }}</span>
        </template>
        <template #action="{ row: r }">
          <button v-if="cashier || patient" class="link" @click="ticket(r)">凭证</button>
          <button v-if="doctor || (patient && r.status === 2)" class="link" @click="visit = r">
            {{ doctor && r.status === 1 ? '开始接诊' : '查看病历' }}
          </button>
          <template v-if="(cashier || patient) && r.status <= 1">
            <RouterLink
              v-if="r.status === 0"
              class="link"
              :to="{ path: '/pending', query: { patientId: cashier ? r.patientId : undefined, type: 1 } }"
            >
              缴费
            </RouterLink>
            <button class="link" @click="book(r)">改约</button>
            <button class="link red" @click="change(r, true)">退号</button>
            <button v-if="cashier && r.status === 1" class="link red" @click="change(r, false)">爽约</button>
          </template>
          <RouterLink
            v-if="cashier && r.status === 3"
            class="link"
            :to="{ path: '/orders', query: { patientId: r.patientId, action: 'refund', type: 1 } }"
          >
            办理退费
          </RouterLink>
        </template>
      </Grid>
    </div>
    <Modal
      v-if="booking"
      :title="booking.regId ? '改约挂号' : patient ? '预约挂号' : '窗口挂号'"
      wide
      @close="close"
      :busy="submitting"
    >
      <div v-if="created">
        <h2>{{ created }}</h2>
        <p v-if="proof" class="hint">
          单号 {{ proof.regNo }}　排队序号
          <b>{{ proof.queueNo }}</b>
          　
          <button class="link" @click="ticket(proof)">打印凭证</button>
        </p>
        <p class="hint">
          {{ slot.deptName }} · {{ slot.doctorName }} · {{ slot.workDate }} {{ slots[slot.timeSlot] }}
        </p>
        <p v-if="booking.status !== 1">请及时缴纳挂号费 {{ money(slot.regFee) }}，逾期号源将释放。</p>
        <div class="actions">
          <button class="btn" @click="close">完成</button>
          <RouterLink
            v-if="booking.status !== 1"
            class="btn primary"
            :to="{
              path: '/pending',
              query: { type: 1, patientId: cashier ? booking.patientId || pid : undefined },
            }"
          >
            前往缴费
          </RouterLink>
        </div>
      </div>
      <form v-else @submit.prevent="submit">
        <p v-if="booking.regId" class="hint">
          {{ booking.regNo }} · {{ booking.fullName }} · 原挂号费 {{ money(booking.regFee) }}
        </p>
        <div class="form-grid">
          <label v-if="cashier && !booking.regId" class="span">
            患者编号
            <input type="number" min="1" required v-model="pid" placeholder="请先在患者档案中确认编号" />
          </label>
          <label>
            就诊日期
            <input type="date" v-model="day" :min="date()" required />
          </label>
          <label>
            出诊科室
            <select v-model="dept">
              <option value="">全部科室</option>
              <option v-for="d in departments.data.value" :key="d.deptId" :value="d.deptId">
                {{ d.deptName }}
              </option>
            </select>
          </label>
        </div>
        <div class="filters">
          <input v-model.trim="nameFilter" placeholder="搜索医生姓名" type="search" />
          <select v-model="slotFilter" aria-label="就诊时段">
            <option value="">全部时段</option>
            <option v-for="n in 3" :key="n" :value="n">{{ slots[n] }}</option>
          </select>
        </div>
        <p class="hint">请选择出诊医生和时段</p>
        <div v-if="loading" class="empty">查询号源中…</div>
        <div v-else-if="error" class="error">{{ error }}</div>
        <div v-else-if="filtered.length" class="slots">
          <button
            v-for="s in filtered"
            :key="s.scheduleId"
            type="button"
            :class="{ selected: slot?.scheduleId === s.scheduleId }"
            :disabled="
              !s.remainingSlots ||
              s.scheduleId === booking.scheduleId ||
              (booking.status === 1 && s.regFee !== booking.regFee)
            "
            @click="slot = s"
          >
            <b>{{ s.doctorName }} · {{ s.deptName }}</b>
            <span>{{ slots[s.timeSlot] }}　余 {{ s.remainingSlots }} 号　{{ money(s.regFee) }}</span>
          </button>
        </div>
        <div v-else class="empty">当天暂无号源，请更换科室或日期</div>
        <p v-if="message" class="error">{{ message }}</p>
        <div class="actions">
          <button type="button" class="btn" @click="close" :disabled="submitting">取消</button>
          <button class="btn primary" :disabled="!slot || submitting || loading">
            {{ booking.regId ? '确认改约' : '确认挂号' }}
          </button>
        </div>
      </form>
    </Modal>
    <FormModal v-if="form" :config="form" @close="form = null" @done="changed" />
    <Visit
      v-if="visit"
      :registration="visit"
      @close="
        () => {
          visit = null
          grid.reload()
        }
      "
    />
  </div>
</template>
<style scoped>
.slots {
  display: grid;
  gap: 10px;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  max-height: 38vh;
  overflow: auto;
}
.slots button {
  display: grid;
  gap: 6px;
  border: 1px solid #dce5f5;
  border-radius: 11px;
  padding: 14px;
  text-align: left;
  color: var(--gray);
}
.slots button.selected {
  border-color: var(--blue);
  background: #eff6ff;
  color: var(--blue);
}
</style>

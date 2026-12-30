<script setup>
import { ref, reactive, computed } from 'vue'
import { Plus, X } from 'lucide-vue-next'
import { role, get, put, post, useLoad } from '../api'
import { money } from '../format'
import { useForm, area } from '../forms'
const props = defineProps({ registration: Object })
const emit = defineEmits(['close'])
const doctor = role.value === 'DOCTOR',
  reg = props.registration,
  path = '/visits/' + reg.regId
const { form, open, confirm } = useForm()
const draft = reactive({ chiefComplaint: '', diagnosis: '', treatmentPlan: '' })
const busy = ref(false),
  error = ref(''),
  info = ref(''),
  detail = ref()
const saved = ref('')
const dirty = computed(() => saved.value !== JSON.stringify(draft))
async function saveDraft() {
  if (!dirty.value) return
  const snapshot = JSON.stringify(draft)
  await post(path + '/record', JSON.parse(snapshot))
  saved.value = snapshot
}
const editable = computed(() => doctor && detail.value?.record?.isLocked === 0)
async function refresh(initial = false) {
  const d = await get(path + '/detail')
  detail.value = d
  if (initial) {
    for (const k in draft) draft[k] = d.record[k] ?? ''
    saved.value = JSON.stringify(draft)
  }
}
async function run(task, success = '') {
  if (busy.value) return
  busy.value = true
  error.value = info.value = ''
  try {
    await task()
    info.value = success
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
function start() {
  return run(async () => {
    if (doctor && reg.status === 1 && !detail.value) await post(path + '/start')
    await refresh(true)
  })
}
start()
function finish() {
  confirm('完成接诊', '将保存当前所填内容并锁定病历，归档后不能修改。', async () => {
    if (!draft.chiefComplaint.trim() || !draft.diagnosis.trim()) throw Error('请先填写主诉与诊断')
    await saveDraft()
    await post(path + '/finish')
  })
}
const items = ref([]),
  mode = ref(''),
  old = ref(),
  keyword = ref(''),
  issueError = ref('')
const catalog = useLoad(
  async () =>
    mode.value === 'exam'
      ? await get('/medical-items')
      : (await get('/medicines', { status: 1, drugName: keyword.value, pageSize: 100 })).records,
  [],
)
function compose(type, id) {
  old.value = id
  mode.value = type
  keyword.value = issueError.value = ''
  items.value = [{ quantity: 1 }]
  catalog.load()
}
async function issue() {
  if (busy.value) return
  busy.value = true
  issueError.value = ''
  try {
    const exam = mode.value === 'exam'
    const rows = items.value.map(({ id, quantity, dosageUsage }) =>
      exam ? { itemId: id, quantity } : { drugId: id, quantity, dosageUsage },
    )
    if (new Set(items.value.map((v) => v.id)).size !== rows.length) throw Error('请合并重复明细')
    const url = exam
      ? '/exam-orders'
      : old.value
        ? '/prescriptions/' + old.value + '/reissue'
        : '/prescriptions'
    await post(url, { items: rows, recordId: old.value ? undefined : detail.value.record.recordId })
    mode.value = ''
    await refresh()
  } catch (e) {
    if (mode.value) issueError.value = e.message
    else error.value = e.message
  } finally {
    busy.value = false
  }
}
function result(r) {
  open(
    '录入检查结果',
    [area('resultContent', '检查结果', 16383)],
    (v) => put('/exam-orders/' + r.examId + '/result', v),
    { text: r.examNo },
  )
}
function close() {
  if (busy.value) return
  if (editable.value && dirty.value) {
    open('放弃修改', [], () => emit('close'), {
      text: '本次编辑的病历尚未保存，确定关闭吗？',
      danger: true,
      ok: '放弃修改',
      success: false,
    })
  } else emit('close')
}
</script>
<template>
  <Modal title="就诊病历" wide :busy="busy" @close="close">
    <h3>{{ reg.fullName }} · {{ reg.deptName }} · {{ reg.doctorName }}</h3>
    <div class="hint">{{ reg.regNo }}　{{ reg.workDate }}</div>
    <div v-if="error" class="error">
      {{ error }}
      <button v-if="!detail" class="link" @click="start">重试</button>
    </div>
    <div v-if="!detail && busy" class="empty">正在读取病历…</div>
    <div v-if="detail" class="stack">
      <label
        v-for="(name, k) in { chiefComplaint: '主诉', diagnosis: '诊断', treatmentPlan: '治疗方案' }"
        :key="k"
      >
        {{ name }}
        <textarea
          v-if="editable"
          v-model="draft[k]"
          rows="2"
          :maxlength="k === 'treatmentPlan' ? 1000 : 500"
        ></textarea>
        <b v-else class="pre">{{ draft[k] || '—' }}</b>
      </label>
      <div v-if="editable" class="between">
        <span>{{ dirty ? '有未保存的修改' : info }}</span>
        <button class="btn" :disabled="busy || !dirty" @click="run(saveDraft, '草稿已保存')">保存草稿</button>
      </div>
      <div class="between">
        <h3>检查申请（{{ detail.exams.length }}）</h3>
        <button v-if="editable" class="link" @click="compose('exam')">
          <Plus />
          开检查单
        </button>
      </div>
      <div v-for="{ order: r, itemName } in detail.exams" :key="r.examId" class="entry">
        <b>{{ itemName }} × {{ r.quantity }}　{{ money(r.totalAmount) }}</b>
        · {{ ['待缴费', '待执行', '已执行', '已退费'][r.status] }}
        <button v-if="doctor && r.status === 1" class="link" @click="result(r)">录入结果</button>
        <small>{{ r.examNo }}</small>
        <p v-if="r.resultContent" class="pre">{{ r.resultContent }}</p>
      </div>
      <div class="between">
        <h3>处方（{{ detail.prescriptions.length }}）</h3>
        <button v-if="editable" class="link" @click="compose('rx')">
          <Plus />
          开具处方
        </button>
      </div>
      <div v-for="{ prescription: r, items: drugs } in detail.prescriptions" :key="r.rxId" class="entry">
        <b>{{ r.rxNo }} · {{ money(r.totalAmount) }}</b>
        　{{ ['待缴费', '待发药', '已发药', '退回待退费', '已退费或作废'][r.status] }}
        <button
          v-if="doctor && r.status === 0"
          class="link red"
          @click="confirm('作废处方', r.rxNo, () => post('/prescriptions/' + r.rxId + '/void'), true)"
        >
          作废
        </button>
        <button v-if="doctor && r.status === 4" class="link" @click="compose('rx', r.rxId)">重新开具</button>
        <p v-for="d in drugs" :key="d.drugId">
          {{ d.drugName }} · {{ d.spec }} × {{ d.quantity }}　{{ d.dosageUsage }}
        </p>
      </div>
      <div class="actions">
        <button class="btn" :disabled="busy" @click="close">关闭</button>
        <button v-if="editable" class="btn primary" :disabled="busy" @click="finish">完成接诊</button>
      </div>
    </div>
    <FormModal v-if="form" :config="form" @done="run(() => refresh())" @close="form = null" />
    <Modal
      v-if="mode"
      :busy="busy"
      :title="mode === 'exam' ? '开检查单' : old ? '重新开具处方' : '开具处方'"
      wide
      @close="mode = ''"
    >
      <form v-if="mode === 'rx'" class="row" style="margin-bottom: 14px" @submit.prevent="catalog.load()">
        <input v-model.trim="keyword" placeholder="按药品名称查找" />
        <button class="btn">搜索</button>
      </form>
      <form @submit.prevent="issue">
        <div v-for="(r, i) in items" :key="i" class="entry">
          <div class="row">
            <select
              v-model="r.id"
              required
              aria-label="选择项目"
              @change="r.label = $event.target.selectedOptions[0].text"
            >
              <option :value="undefined" disabled>请选择{{ mode === 'rx' ? '药品' : '检查项目' }}</option>
              <option
                v-if="r.id && !catalog.data.value.some((d) => (d.drugId || d.itemId) === r.id)"
                :value="r.id"
              >
                {{ r.label }}
              </option>
              <option
                v-for="d in catalog.data.value"
                :key="d.drugId || d.itemId"
                :value="d.drugId || d.itemId"
              >
                {{ d.drugName || d.itemName }} · {{ d.spec }} {{ money(d.retailPrice ?? d.unitPrice) }}
              </option>
            </select>
            <input
              v-model="r.quantity"
              type="number"
              aria-label="数量"
              min="1"
              required
              style="width: 80px; flex: none"
            />
            <button v-if="items.length > 1" type="button" aria-label="移除明细" @click="items.splice(i, 1)">
              <X />
            </button>
          </div>
          <input
            v-if="mode === 'rx'"
            v-model.trim="r.dosageUsage"
            maxlength="120"
            placeholder="用法用量"
            required
          />
        </div>
        <button class="link" type="button" @click="items.push({ quantity: 1 })">
          <Plus />
          添加明细
        </button>
        <p v-if="catalog.error.value || issueError" class="error">{{ issueError || catalog.error.value }}</p>
        <div class="actions">
          <button class="btn primary" :disabled="busy || catalog.loading.value">确认开单</button>
        </div>
      </form>
    </Modal>
  </Modal>
</template>
<style scoped>
.entry {
  background: #f6f9ff;
  padding: 14px;
  border-radius: 10px;
  overflow-wrap: anywhere;
}
.entry p,
.entry input:not([type='number']) {
  margin-top: 8px;
}
.entry .link {
  margin-left: 12px;
}
form .entry {
  margin-bottom: 10px;
}
</style>

<script setup>
import { computed, ref, watch } from 'vue'
import { role, get, post, useLoad, request, notify } from '../api'
import { money, date } from '../format'
import { field, area, useForm } from '../forms'
import { parseStatement } from '../reconciliation'
import { preview } from '../paper'
const shift = role.value === 'CASHIER'
const names = { HIS: 'HIS 总额', INSURANCE: '医保及个人账户', PAYMENT: '自付渠道' }
const tabs = ['交接与月结', '医保明细', '差异对账']
const current = ref(0),
  day = ref(date()),
  start = ref(date(-6)),
  end = ref(date())
const month = ref(
  new Date(new Date().getFullYear(), new Date().getMonth() - 1, 1).toLocaleDateString('sv-SE').slice(0, 7),
)
const when = computed(() => (shift ? day.value : month.value + '-01'))
const { form, open } = useForm()
const expected = useLoad(() => get('/finance/expected', { day: when.value }))
const history = useLoad(() => get('/finance/closings'), [])
const checks = useLoad(() => get('/finance/checks'), [])
const insurance = useLoad(() => get('/insights/insurance', { start: start.value, end: end.value }), [])
const source = ref('HIS'),
  text = ref(''),
  error = ref(''),
  openOnly = ref(false),
  busy = ref(false)
const rows = computed(() => checks.data.value.filter((r) => !openOnly.value || r.status === 'OPEN'))
const columns = [
  ['period', '账期'],
  ['kind', '类型', (v) => (v === 'SHIFT' ? '收费员交班' : '全院月结')],
  ['operatorId', '员工编号'],
  ['total', '系统净额', money],
  ['actual', '核对金额', money],
  ['diff', '差异', money],
  ['note', '备注'],
  ['createdAt', '确认时间'],
]
const insCols = [
  ['payNo', '缴费单'],
  ['paidAt', '支付时间'],
  ['total', '总额', money],
  ['fund', '统筹', money],
  ['account', '个人账户', money],
  ['personal', '个人自付', money],
  ['refundNo', '退费单'],
  ['refundedAt', '退费时间'],
]
function reload() {
  if (current.value === 0) {
    history.load()
    expected.load()
  }
  if (current.value === 1) insurance.load()
  if (current.value === 2) checks.load()
}
watch(current, reload)
watch(when, () => expected.load())
reload()
function closing() {
  const d = when.value
  open(
    shift ? '提交交班缴款' : '确认月结',
    [field('actual', '实核净额（元）', { type: 'number', step: 0.01 }), area('note', '核对说明', 220)],
    (v) => post('/finance/close', { day: d, ...v }),
    {
      initial: { actual: expected.data.value },
      text: (shift ? d : month.value) + ' · 结账记录保存后不可重复提交，请核实全部收退费。',
      ok: '确认结账',
      danger: true,
    },
  )
}
function resolve(r) {
  open('处理差异', [area('note', '处理说明', 220)], (v) => post('/finance/checks/' + r.id, v), {
    text: r.refNo + ' · 请核对原始记录。处理说明不会修改原账。',
  })
}
function compare() {
  error.value = ''
  try {
    const entries = parseStatement(text.value)
    const form = new FormData()
    form.append('file', new Blob([text.value], { type: 'text/csv' }), 'statement.csv')
    const network = source.value
    open('导入对账数据', [], () => post('/finance/checks/file?source=' + network, form), {
      text: names[network] + ' · ' + entries.length + ' 条，按单号更新核对结果。',
      success: (n) => '本次发现 ' + n + ' 笔差异',
    })
  } catch (e) {
    error.value = e.message
  }
}
async function upload(e) {
  const file = e.target.files?.[0]
  error.value = ''
  e.target.value = ''
  if (!file) return
  if (file.size > 100000) {
    error.value = '文件不能超过 100 KB'
    return
  }
  try {
    text.value = await file.text()
  } catch {
    error.value = '文件读取失败'
  }
}
async function download() {
  busy.value = true
  try {
    const blob = await request(
      '/insights/insurance.xlsx',
      'GET',
      { start: start.value, end: end.value },
      true,
    )
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = '医保对账-' + start.value + '-' + end.value + '.xlsx'
    a.click()
    setTimeout(() => URL.revokeObjectURL(a.href), 5000)
  } catch (e) {
    notify(e.message, true)
  } finally {
    busy.value = false
  }
}
function print() {
  const cols = current.value === 1 ? insCols : columns
  const list = current.value === 1 ? insurance.data.value : history.data.value
  preview(
    shift ? '交班缴款凭据' : tabs[current.value],
    cols.map((c) => c[1]),
    list.map((r) => cols.map(([k, _, fmt]) => (fmt ? fmt(r[k]) : r[k]))),
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ shift ? '交班缴款' : '财务对账' }}</h1>
      <button class="btn" @click="reload">重新查询</button>
    </div>
    <div v-if="!shift" class="row">
      <button
        v-for="(name, i) in tabs"
        :key="i"
        :class="['btn', { primary: current === i }]"
        @click="current = i"
      >
        {{ name }}
      </button>
    </div>
    <template v-if="current === 0">
      <section class="card pad">
        <div class="between">
          <h2>{{ shift ? '本人当日净收款' : '全院月度净收入' }}</h2>
          <input v-if="shift" aria-label="交班日期" v-model="day" type="date" :max="date()" />
          <input v-else aria-label="结账月份" type="month" v-model="month" />
        </div>
        <div class="between" style="margin: 16px 0">
          <strong class="amount-xl">{{ money(expected.data.value) }}</strong>
          <button
            class="btn primary"
            :disabled="expected.loading.value || !!expected.error.value || !when"
            @click="closing"
          >
            {{ shift ? '交班缴款' : '确认月结' }}
          </button>
        </div>
        <p class="hint">
          {{
            shift
              ? '按本人经办的收退费净额交班，含非现金渠道。请在当天业务结束后提交。'
              : '月结限已结束的月份。核对金额须与系统净收入相等。'
          }}
          未结清的预收款单列。
        </p>
        <p class="error" v-if="expected.error.value">{{ expected.error.value }}</p>
      </section>
      <section class="card">
        <div class="card-head">
          <h2>结账记录</h2>
          <button class="link" @click="print">打印归档</button>
        </div>
        <p class="error" v-if="history.error.value">{{ history.error.value }}</p>
        <Grid v-else :source="history.data.value" :columns="columns" />
      </section>
    </template>
    <section v-else-if="current === 1" class="card">
      <div class="filters">
        <input aria-label="起始日" type="date" v-model="start" />
        至
        <input aria-label="截止日" type="date" v-model="end" />
        <button class="btn primary" @click="insurance.load()">查询</button>
        <button class="btn" :disabled="busy" @click="download">导出医保对账单</button>
        <button class="btn" @click="print">打印归档</button>
      </div>
      <p class="error" v-if="insurance.error.value">{{ insurance.error.value }}</p>
      <Grid v-else :source="insurance.data.value" :columns="insCols" />
    </section>
    <template v-else>
      <section class="card pad stack">
        <h2>导入外部流水</h2>
        <div class="filters">
          <select v-model="source" aria-label="外部账单类型">
            <option v-for="(v, k) in names" :key="k" :value="k">{{ v }}</option>
          </select>
          <input type="file" aria-label="上传对账 CSV" accept=".txt,.csv" @change="upload" />
        </div>
        <textarea
          v-model="text"
          rows="4"
          placeholder="粘贴或上传无表头 CSV，每行填写缴费单号,金额。退费单号使用负金额。"
        ></textarea>
        <div class="between">
          <small>仅比对导入的单号。请勿上传身份证号或其他身份信息。</small>
          <button class="btn primary" @click="compare">开始核对</button>
        </div>
        <div v-if="error" class="error">{{ error }}</div>
      </section>
      <section class="card">
        <div class="card-head">
          <h2>核对结果</h2>
          <label class="check">
            <input type="checkbox" v-model="openOnly" />
            仅看待处理
          </label>
        </div>
        <div class="error" v-if="checks.error.value">{{ checks.error.value }}</div>
        <Grid
          :source="rows"
          :columns="[
            ['source', '来源', (v) => names[v]],
            ['refNo', '单号'],
            ['expected', '本地', (v) => (v == null ? '未找到' : money(v))],
            ['reported', '外部', money],
            ['status', '状态', (v) => ({ OPEN: '有差异', MATCH: '相符', RESOLVED: '已处理' })[v]],
            ['reason', '处理说明'],
            ['operatorId', '员工编号'],
            ['action', '操作'],
          ]"
        >
          <template #action="{ row: r }">
            <button class="link" v-if="r.status === 'OPEN'" @click="resolve(r)">处理差异</button>
          </template>
        </Grid>
      </section>
    </template>
    <FormModal v-if="form" :config="form" @close="form = null" @done="reload" />
  </div>
</template>

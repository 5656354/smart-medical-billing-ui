<script setup>
import Insights from '../components/Insights.vue'
import { preview } from '../paper'
const applied = ref(null)
function printReport() {
  const base = admin ? data.value.departments : data.value
  const list = base.map((r) => [
    admin ? r.deptName : r.date,
    ...summary.map(([key, _, fmt]) => (fmt ? fmt(r.summary[key]) : r.summary[key])),
  ])
  if (admin)
    list.push([
      '全院合计',
      ...summary.map(([key, _, fmt]) => (fmt ? fmt(data.value.summary[key]) : data.value.summary[key])),
    ])
  preview(
    admin ? '科室收入报表' : '收费日结报表',
    [admin ? '科室' : '日期', ...columns.map((c) => c[1])],
    list,
    applied.value.start + ' 至 ' + applied.value.end,
  )
}
import { ref } from 'vue'
import { Download, Search } from 'lucide-vue-next'
import { role, user, request, get, useLoad, notify } from '../api'
import { date, money, payType, methods } from '../format'
import Trend from '../components/Trend.vue'
const admin = ['ADMIN', 'FINANCE'].includes(role.value),
  start = ref(date(-6)),
  end = ref(date()),
  exporting = ref(false)
const { data, load, error, loading } = useLoad(async () => {
  const span = Math.round((Date.parse(end.value) - Date.parse(start.value)) / 86400000)
  if (!Number.isInteger(span) || span < 0) throw Error('请检查日期范围')
  applied.value = { start: start.value, end: end.value }
  if (admin) return get('/reports/dashboard', { startDate: start.value, endDate: end.value })
  if (span >= 31) throw Error('日结查询每次最多展示 31 天，可分段查询或直接导出')
  const days = Array.from({ length: span + 1 }, (_, i) => date(-i, new Date(end.value + 'T12:00:00')))
  const list = []
  for (let n = 0; n < days.length; n += 7)
    list.push(
      ...(await Promise.all(days.slice(n, n + 7).map((date) => get('/reports/cashier-daily', { date })))),
    )
  return list
})
const forecast = useLoad(() => get('/reports/forecast'))
load()
if (admin) forecast.load()
const summary = [
  ['payCount', '收费笔数'],
  ['paidAmount', '收费金额', money],
  ['refundCount', '退费笔数'],
  ['refundAmount', '退费金额', money],
  ['netIncome', '净收入', money],
]
const columns = summary.map(([k, n, f]) => [k, n, (_, r) => (f ? f(r.summary[k]) : r.summary[k])])
const groups = [
  [
    'departments',
    '科室分布',
    [
      ['deptName', '科室'],
      ['visits', '接诊人次'],
    ],
  ],
  ['cashiers', '收费员统计', [['cashierId', '员工编号', (v) => v ?? '线上自助']]],
  [
    'payMethods',
    '按支付方式统计整单金额（含医保）',
    [
      ['code', '支付方式', (v) => methods[v]],
      ['percentage', '收费占比', (v) => v + '%'],
    ],
  ],
  [
    'bizTypes',
    '收费构成',
    [
      ['code', '费用类别', (v) => (v === 3 ? '检查、检验、治疗及材料' : payType[v])],
      ['percentage', '收费占比', (v) => v + '%'],
    ],
  ],
]
async function download() {
  exporting.value = true
  try {
    const diff = (Date.parse(end.value) - Date.parse(start.value)) / 86400000
    if (!(diff >= 0 && diff < 90)) throw Error('导出范围应为 1 到 90 天')
    const blob = await request(
      '/reports/' + (admin ? 'admin' : 'cashier') + '-export',
      'GET',
      { startDate: start.value, endDate: end.value },
      true,
    )
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = '收退费流水-' + start.value + '-' + end.value + (user.value.sample ? '.csv' : '.xlsx')
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 10000)
  } catch (e) {
    notify(e.message, true)
  } finally {
    exporting.value = false
  }
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ admin ? '运营报表' : '日结报表' }}</h1>
      <div class="row">
        <button class="btn" :disabled="loading || !!error || !data" @click="printReport">打印 / PDF</button>
        <button class="btn primary" :disabled="exporting" @click="download">
          <Download />
          导出流水
        </button>
      </div>
    </div>
    <form class="filters card" @submit.prevent="load()">
      <input type="date" aria-label="开始日期" v-model="start" required />
      至
      <input type="date" aria-label="结束日期" v-model="end" required />
      <button class="btn primary" :disabled="loading">
        <Search />
        查询
      </button>
      <button
        v-for="n in [1, 7, 30]"
        :key="n"
        type="button"
        class="btn"
        @click="
          () => {
            start = date(1 - n)
            end = date()
            load()
          }
        "
      >
        {{ n === 1 ? '今天' : '近 ' + n + ' 天' }}
      </button>
    </form>
    <div v-if="loading || error" class="card empty">{{ error || '正在汇总…' }}</div>
    <template v-else-if="data">
      <template v-if="!admin">
        <section v-if="data.length > 1" class="card">
          <div class="card-head">
            <h2>收款趋势</h2>
            <small>按日统计</small>
          </div>
          <Trend :days="data.map((row) => ({ date: row.date, ...row.summary })).reverse()" />
        </section>
        <section class="card">
          <div class="card-head"><h2>我的日结明细</h2></div>
          <Grid :source="data" :columns="[['date', '日期'], ...columns]" />
        </section>
      </template>
      <template v-else>
        <section class="card metrics">
          <div v-for="[key, label, fmt] in summary" :key="key">
            <small>{{ label }}</small>
            <h2>{{ fmt ? fmt(data.summary[key]) : data.summary[key] }}</h2>
          </div>
        </section>
        <Insights v-if="applied" :dashboard="data" :start="applied.start" :end="applied.end" />
        <section v-for="[key, title, cols] in groups" :key="key" class="card">
          <div class="card-head">
            <h2>{{ title }}</h2>
          </div>
          <Grid :source="data[key]" :columns="[...cols, ...columns]" />
        </section>
        <section class="card">
          <div class="card-head"><h2>未来七日预测</h2></div>
          <div v-if="forecast.error.value" class="error">{{ forecast.error.value }}</div>
          <template v-if="forecast.data.value">
            <Trend :days="forecast.data.value.forecast" forecast />
            <Grid
              :source="forecast.data.value.forecast"
              :columns="[
                ['date', '日期'],
                ['netIncome', '预计净收入', money],
                ['visits', '预计接诊人次'],
              ]"
            />
            <div class="pad">
              医疗卡可支付 {{ forecast.data.value.advice.cardReady }} 人　建议充值
              {{ forecast.data.value.advice.rechargeNeeded }} 人　其他支付方式
              {{ forecast.data.value.advice.otherPayment }} 人
            </div>
          </template>
        </section>
      </template>
    </template>
  </div>
</template>
<style scoped>
.metrics {
  padding: 22px;
  display: flex;
  justify-content: space-around;
  gap: 20px;
  flex-wrap: wrap;
}
.metrics h2 {
  margin-top: 6px;
  font-size: 21px;
}
</style>

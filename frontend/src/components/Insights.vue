<script setup>
import { computed, ref, watch } from 'vue'
import { get, useLoad, user } from '../api'
import { money, methods } from '../format'
const props = defineProps({ dashboard: Object, start: String, end: String })
const group = ref('日'),
  metric = ref('净收入')
const { data, loading, load, error } = useLoad(() =>
  get('/insights/summary', { start: props.start, end: props.end }),
)
watch(
  () => [props.start, props.end],
  () => {
    if (!user.value.sample) load()
  },
  { immediate: true },
)
const ranking = computed(() =>
  props.dashboard.departments
    .map((r) => ({ name: r.deptName, val: +r.summary.netIncome }))
    .sort((a, b) => b.val - a.val),
)
const days = computed(() => {
  const dates = new Map()
  const key = metric.value === '净收入' ? 'income' : 'registrations'
  for (const row of data.value?.days || []) {
    const day = row.dt.slice(0, group.value === '日' ? 10 : 7)
    dates.set(day, (dates.get(day) || 0) + Number(row[key]))
  }
  return [...dates].map(([name, val]) => ({ name, val }))
})
function scale(list, v) {
  return Math.max(0, (Math.abs(v) * 100) / Math.max(0.01, ...list.map((r) => Math.abs(r.val)))) + '%'
}
function rate(x, y) {
  return Number(y) ? ((100 * Number(x)) / Number(y)).toFixed(1) + '%' : '—'
}
function sum(k) {
  return (data.value?.days || []).reduce((a, r) => a + Number(r[k] || 0), 0)
}
const turn = (v) => (v.opening + v.ending > 0 ? ((v.consumed * 2) / (v.opening + v.ending)).toFixed(2) : '—')
</script>
<template>
  <div class="insights">
    <section class="card pad">
      <h2>科室净收入排名</h2>
      <div class="bars">
        <div v-for="(r, i) in ranking" :key="i" class="bar-line">
          <span>{{ i + 1 }}　{{ r.name }}</span>
          <div><i :class="{ negative: r.val < 0 }" :style="{ width: scale(ranking, r.val) }"></i></div>
          <b>{{ money(r.val) }}</b>
        </div>
      </div>
      <p v-if="!ranking.length" class="hint">暂无科室收入</p>
    </section>
    <section class="card pad" v-if="!user.sample">
      <div class="between">
        <h2>业务趋势</h2>
        <div class="row">
          <select aria-label="统计周期" v-model="group">
            <option>日</option>
            <option>月</option>
          </select>
          <select v-model="metric" aria-label="趋势指标">
            <option>净收入</option>
            <option>挂号量</option>
          </select>
        </div>
      </div>
      <p v-if="loading || error || !days.length" class="hint">
        {{ error || (loading ? '统计中…' : '此期间暂无流水或挂号') }}
      </p>
      <div v-else class="bars">
        <div class="bar-line" v-for="r in days" :key="r.name">
          <span>{{ r.name }}</span>
          <div><i :style="{ width: scale(days, r.val) }" :class="{ negative: r.val < 0 }"></i></div>
          <b>{{ metric === '净收入' ? money(r.val) : r.val + ' 人次' }}</b>
        </div>
      </div>
    </section>
  </div>
  <template v-if="data && !error && !loading">
    <div class="insights">
      <section class="card pad">
        <h2>收退费分析</h2>
        <div class="between">
          <p>退费金额 / 收款金额</p>
          <b>{{ rate(dashboard.summary.refundAmount, dashboard.summary.paidAmount) }}</b>
        </div>
        <div class="between">
          <p>统筹及个人账户 / 收款金额</p>
          <b>{{ rate(sum('covered'), sum('gross')) }}</b>
        </div>
        <div class="between">
          <p>挂号量（含已取消）</p>
          <b>{{ sum('registrations') }} 人次</b>
        </div>
      </section>
      <section class="card pad">
        <h2>项目收款（退费前）</h2>
        <div v-for="r in data.items" :key="r.category" class="between">
          <p>{{ ['', '检查', '检验', '治疗', '材料'][r.category] }} · {{ r.qty }} 笔</p>
          <b>{{ money(r.amount) }}</b>
        </div>
        <p v-if="!data.items.length" class="hint">暂无项目收费</p>
      </section>
    </div>
    <section class="card">
      <div class="card-head">
        <h2>各渠道实收与退回</h2>
        <small>混合支付按实际金额拆分，预收款在结清时计入</small>
      </div>
      <Grid
        :source="data.channels"
        :columns="[
          ['method', '渠道', (v) => ({ 7: '医保统筹', 8: '医保个人账户' })[v] || methods[v]],
          ['gross', '收款金额', money],
          ['refunds', '退回金额', money],
          ['net', '净收入', money],
        ]"
      />
    </section>
    <section class="card">
      <div class="card-head">
        <h2>药品消耗与库存周转</h2>
        <small>净开方数量 ÷ 期初期末平均库存</small>
      </div>
      <Grid
        :source="data.drugs"
        :columns="[
          ['name', '药品'],
          ['opening', '期初'],
          ['ending', '期末'],
          ['consumed', '净消耗', (v, r) => v + ' ' + r.unit],
          ['turn', '周转次数', (_, r) => turn(r)],
        ]"
      >
        <template #turn="{ row: r }">
          <div class="meter">
            <i :style="{ width: Math.min(100, Math.max(0, (+turn(r) || 0) * 100)) + '%' }"></i>
          </div>
          {{ turn(r) }}
        </template>
      </Grid>
    </section>
  </template>
</template>
<style scoped>
.insights {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}
.bars {
  margin-top: 18px;
  max-height: 290px;
  overflow: auto;
}
.bar-line {
  display: grid;
  grid-template-columns: minmax(70px, 1fr) minmax(35px, 1.5fr) minmax(64px, auto);
  gap: 12px;
  align-items: center;
  padding: 9px 0;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}
.bar-line b {
  text-align: right;
}
.bar-line div,
.meter {
  height: 9px;
  background: #eaf1f6;
  border-radius: 30px;
}
.meter {
  display: inline-block;
  width: 68px;
  margin-right: 10px;
}
.bar-line i,
.meter i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(100deg, #2563eb, #00b3ac);
}
.bar-line .negative {
  background: #f19169;
}
@media (max-width: 900px) {
  .insights {
    grid-template-columns: 1fr;
  }
}
</style>

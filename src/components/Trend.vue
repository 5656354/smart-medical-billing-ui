<script setup>
import { ref, computed, watch } from 'vue'
import { money } from '../format'
const props = defineProps({ days: Array, forecast: Boolean })
const metric = ref('netIncome')
const countKey = computed(() => (props.forecast ? 'visits' : 'payCount'))
const labels = { netIncome: '净收入', visits: '接诊人次', payCount: '收费笔数' }
const values = computed(() => props.days.map((d) => Number(d[metric.value])))
const max = computed(() => Math.max(0, ...values.value))
const min = computed(() => Math.min(0, ...values.value))
const span = computed(() => max.value - min.value || 1)
const baseline = computed(() => (-min.value / span.value) * 100)
const active = ref(0)
watch(
  () => props.days,
  (rows) => (active.value = rows.length - 1),
  { immediate: true },
)
const format = (n) => (metric.value === 'netIncome' ? money(n) : n)
</script>
<template>
  <div v-if="days.length" class="trend">
    <div class="between">
      <div>
        <strong>{{ days[active].date }}</strong>
        　{{ forecast ? '预计' : '' }}{{ labels[metric] }}　
        <b>{{ format(values[active]) }}</b>
      </div>
      <select v-model="metric" aria-label="统计指标">
        <option value="netIncome">净收入</option>
        <option :value="countKey">{{ labels[countKey] }}</option>
      </select>
    </div>
    <div class="chart-scroll">
      <div class="bars" :style="{ minWidth: days.length * 46 + 'px' }">
        <div class="baseline" :style="{ bottom: baseline + '%' }"></div>
        <button
          v-for="(n, i) in values"
          :key="i"
          :class="{ active: i === active }"
          :aria-label="days[i].date + ' ' + format(n)"
          @mouseenter="active = i"
          @focus="active = i"
          @click="active = i"
        >
          <span
            :class="{ negative: n < 0 }"
            :style="{
              height: (Math.abs(n) / span) * 100 + '%',
              bottom: baseline + (Math.min(0, n) / span) * 100 + '%',
            }"
          ></span>
          <small>{{ days[i].date.slice(5) }}</small>
        </button>
      </div>
    </div>
  </div>
</template>
<style scoped>
.trend {
  padding: 0 22px 15px;
}
.between {
  flex-wrap: wrap;
  font-size: 13px;
  color: var(--gray);
}
.between b {
  color: var(--blue);
  font-size: 17px;
}
select {
  width: auto;
  min-height: 32px;
  padding: 3px 12px;
}
.chart-scroll {
  overflow-x: auto;
  padding: 20px 0 30px;
  scrollbar-width: thin;
}
.bars {
  display: flex;
  position: relative;
  height: 140px;
  background: repeating-linear-gradient(to bottom, #edf2fa 0 1px, transparent 1px 25%);
}
.baseline {
  position: absolute;
  background: #d3e0f4;
  width: 100%;
  height: 1px;
}
.bars button {
  display: flex;
  justify-content: center;
  flex: 1;
  position: relative;
}
button span {
  position: absolute;
  border-radius: 6px 6px 0 0;
  width: 54%;
  max-width: 48px;
  min-height: 2px;
  background: linear-gradient(#81b6ff, #dbeaff);
}
.active span {
  background: linear-gradient(#336cff, #85baff);
}
button .negative {
  background: linear-gradient(#ffdcc9, #ffa077);
  border-radius: 0 0 6px 6px;
}
.active .negative {
  background: linear-gradient(#ffb788, #ff7454);
}
.active small {
  color: var(--blue);
  font-weight: 600;
}
small {
  position: absolute;
  top: calc(100% + 7px);
  white-space: nowrap;
}
</style>

<script setup>
import { TrendingUp, TrendingDown, Wallet, Files, RotateCcw, ChartNoAxesCombined } from 'lucide-vue-next'
import { amount, change } from '../format'
const props = defineProps({ days: Array })
const items = [
  ['paidAmount', '今日收费金额', Wallet, '元'],
  ['payCount', '今日收费笔数', Files, '笔'],
  ['refundAmount', '今日退费金额', RotateCcw, '元'],
  ['netIncome', '今日净收入', ChartNoAxesCombined, '元'],
]
const delta = (k) => change(props.days.at(-1)[k], props.days.at(-2)?.[k])
function line(key) {
  const values = props.days.map((s) => Number(s[key]))
  const low = Math.min(...values),
    diff = Math.max(...values) - low
  const points = values.map((v) => (diff ? 34 - ((v - low) / diff) * 29 : 22))
  return points
    .map((y, i) => {
      if (!i) return 'M0 ' + y
      const x = (i * 100) / (points.length - 1)
      return 'C' + (x - 9) + ' ' + points[i - 1] + ' ' + (x - 8) + ' ' + y + ' ' + x + ' ' + y
    })
    .join(' ')
}
</script>
<template>
  <section class="stats">
    <div class="card stat" v-for="([key, label, icon, unit], i) in items" :key="key" :class="'tone' + i">
      <div class="stat-title">
        <span><component :is="icon" /></span>
        {{ label }}（{{ unit }}）
      </div>
      <strong>{{ unit === '元' ? amount(days.at(-1)[key]) : days.at(-1)[key] }}</strong>
      <div class="compare">
        较昨日
        <b v-if="delta(key) == null">—</b>
        <b v-else-if="delta(key) === 0">持平</b>
        <b v-else :class="delta(key) > 0 ? 'up' : 'down'">
          <TrendingUp v-if="delta(key) > 0" />
          <TrendingDown v-else />
          {{ Math.abs(delta(key)) }}%
        </b>
      </div>
      <svg
        v-if="days.length > 1"
        class="spark"
        viewBox="0 0 100 46"
        preserveAspectRatio="none"
        role="img"
        :aria-label="label + '近七天趋势'"
      >
        <title>{{ days.map((d) => d[key]).join(' → ') }}</title>
        <defs>
          <linearGradient :id="key" x1="0" x2="0" y1="0" y2="1">
            <stop stop-color="currentColor" stop-opacity=".24" />
            <stop offset="1" stop-color="currentColor" stop-opacity="0" />
          </linearGradient>
        </defs>
        <path :fill="'url(#' + key + ')'" :d="line(key) + ' L100 46 H0 Z'" />
        <path
          fill="none"
          stroke="currentColor"
          stroke-width="2.3"
          vector-effect="non-scaling-stroke"
          stroke-linecap="round"
          :d="line(key)"
        />
      </svg>
    </div>
  </section>
</template>

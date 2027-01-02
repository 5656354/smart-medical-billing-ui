<script setup>
import { get, useLoad, pendingCount } from '../api'
import { money, methods } from '../format'
import { computed } from 'vue'
const { data, load, error } = useLoad(() => get('/insights/advice'))
load()
const tip = computed(() => {
  const a = data.value
  if (!a.samples) return '完成缴费后，这里将根据你的历史自付金额提供参考。'
  if (a.predicted === 0) return '过去几笔由医保承担，请以当次试算为准。'
  if (!Number(a.shortfall)) return '现有医疗卡余额可覆盖预计自付金额。'
  return a.method === 1
    ? '如选择医疗卡，预计需再充值 ' + money(a.shortfall) + '。'
    : '近期常用' + methods[a.method] + '，结算时可按需选择。'
})
</script>
<template>
  <section class="card pad" v-if="data || error">
    <div class="between">
      <h2>我的支付参考</h2>
      <RouterLink v-if="pendingCount" class="link" to="/pending">
        还有 {{ pendingCount }} 笔待缴，前往处理 →
      </RouterLink>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
    <p v-else>
      <b v-if="data.samples">预计下次单笔自付 {{ money(data.predicted) }}　</b>
      {{ tip }}
    </p>
    <small v-if="data?.samples" class="hint">
      按最近 {{ data.samples }} 笔有效订单估算，不代表实际账单。
    </small>
  </section>
</template>

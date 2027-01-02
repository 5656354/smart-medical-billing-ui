<script setup>
import { ref, computed } from 'vue'
import { get, post, role, useLoad } from '../api'
import { methods, money, payType } from '../format'
import { useForm } from '../forms'
const { data, error, load } = useLoad(() => get('/billing/tenders'), [])
const { form, confirm } = useForm(),
  search = ref('')
load()
const rows = computed(() => data.value.filter((x) => String(x.patientId).includes(search.value)))
function reverse(row) {
  confirm(
    '退回预收款',
    '流水 #' +
      row.id +
      ' · ' +
      methods[row.method] +
      ' ' +
      money(row.amount) +
      '。确认已核对退回渠道，登记后不可重复退回。',
    () => post('/billing/tenders/' + row.id + '/void'),
    true,
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>预收款明细</h1>
      <button class="btn" @click="load()">刷新</button>
    </div>
    <div class="card">
      <div class="filters">
        <input v-if="role !== 'PATIENT'" placeholder="患者编号" v-model.trim="search" />
        <b>未结预收合计　{{ money(rows.reduce((s, r) => s + Number(r.amount), 0)) }}</b>
      </div>
      <div v-if="error" class="error">{{ error }}</div>
      <Grid
        v-else
        :source="rows"
        :columns="[
          ['id', '流水号'],
          ['createdAt', '时间'],
          ['patientId', '患者编号'],
          ['bizType', '业务', (v, r) => payType[v] + ' #' + r.bizId],
          ['method', '渠道', (v) => methods[v]],
          ['amount', '预收金额', money],
          ['action', '操作'],
        ]"
      >
        <template #action="{ row: r }">
          <button v-if="role === 'CASHIER'" class="link red" @click="reverse(r)">退回</button>
          <RouterLink
            class="link"
            v-if="['CASHIER', 'PATIENT'].includes(role)"
            :to="{ path: '/pending', query: { patientId: r.patientId } }"
          >
            继续缴费
          </RouterLink>
        </template>
      </Grid>
    </div>
    <p class="hint">只列未结清的预收款。若原业务已取消或过期，请在收费窗口办理预收款退回。</p>
    <FormModal v-if="form" :config="form" @close="form = null" @done="load()" />
  </div>
</template>

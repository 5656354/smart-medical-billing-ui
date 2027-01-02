<script setup>
import { ref, computed } from 'vue'
import { get, post, useLoad } from '../api'
import { field, select, area, useForm } from '../forms'
const nets = {
  HIS: 'HIS 挂号',
  LIS: 'LIS 检验',
  PACS: 'PACS 影像',
  PAYMENT: '支付渠道',
  INSURANCE: '医保平台',
  SMS: '短信平台',
}
const states = { MATCH: '本地匹配', MANUAL: '待人工核对', RETRY: '待重查', DONE: '已处理', PENDING: '待处理' }
const { data, load, error } = useLoad(() => get('/exchange'), [])
const { open, form, confirm } = useForm(),
  status = ref('')
const rows = computed(() => data.value.filter((r) => !status.value || r.state === status.value))
load()
function create() {
  open(
    '登记外部回执',
    [
      select('network', '接口', nets),
      field('externalId', '外部流水号', { maxlength: 64 }),
      field('refNo', '本地单号', { maxlength: 64 }),
    ],
    (v) => post('/exchange', v),
    {
      text: 'HIS 对应挂号单，LIS 和 PACS 对应检查单，支付与医保对应缴费单。联调只核验本地状态，不会发起扣款或发送短信。',
    },
  )
}
function check(r) {
  confirm('重新核验', r.refNo, () => post('/exchange/' + r.id + '/check'))
}
function close(r) {
  open('人工处理', [area('note', '处理结果', 220)], (v) => post('/exchange/' + r.id + '/decision', v), {
    text: r.refNo + ' · 仅登记处理结果，原始账单不变。',
  })
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>接口与补偿</h1>
      <button class="btn primary" @click="create">登记外部回执</button>
    </div>
    <section class="card pad">
      <h2>本地联调环境</h2>
      <p>核对本地有效记录，未接入真实渠道。未匹配的回执每两分钟重查，累计三次后转人工核对。短信仅登记。</p>
    </section>
    <section class="card">
      <div class="filters">
        <select v-model="status" aria-label="核验状态">
          <option value="">全部状态</option>
          <option v-for="(s, k) in states" :key="k" :value="k">{{ s }}</option>
        </select>
        <button class="btn" @click="load()">刷新</button>
      </div>
      <p class="error" v-if="error">{{ error }}</p>
      <Grid
        v-else
        :source="rows"
        :columns="[
          ['network', '接口', (v) => nets[v]],
          ['externalId', '外部流水'],
          ['refNo', '本地单号'],
          ['attempts', '核验次数'],
          ['state', '状态', (v) => states[v]],
          ['message', '说明'],
          ['action', '操作'],
        ]"
      >
        <template #action="{ row: r }">
          <button class="link" v-if="['MANUAL', 'RETRY'].includes(r.state)" @click="check(r)">重查</button>
          <button class="link" v-if="r.state !== 'DONE'" @click="close(r)">处理</button>
        </template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @close="form = null" @done="load()" />
  </div>
</template>

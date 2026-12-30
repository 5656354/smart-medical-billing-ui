<script setup>
import { ref } from 'vue'
import { ArrowRight, RefreshCw, ChevronRight } from 'lucide-vue-next'
import { get, role, pendingCount, user } from '../api'
import { money, shortTime, payType } from '../format'
import Settlement from './Settlement.vue'
const props = defineProps({ compact: Boolean, params: Object })
const emit = defineEmits(['settled', 'loaded'])
const grid = ref(),
  bill = ref(),
  count = ref(0)
const columns = [
  ['fullName', '患者'],
  ['deptName', '就诊科室'],
  ['bizType', '费用类型'],
  ['totalAmount', '待缴金额', money],
  ['createdAt', '开单时间', shortTime],
  ['action', '操作'],
]
if (!props.compact) columns.splice(2, 0, ['bizNo', '业务单号'], ['itemName', '费用项目'])
function loaded(data) {
  count.value = data.total
  if (!props.params?.bizType && !props.params?.patientId) pendingCount.value = count.value
  emit('loaded', data.total)
}
async function refresh() {
  grid.value.reload()
  emit('settled')
  if (props.params?.bizType || props.params?.patientId) {
    const actor = user.value
    pendingCount.value = null
    try {
      const { total } = await get('/billing/pending', { pageSize: 1 })
      if (actor === user.value) pendingCount.value = total
    } catch {
      // 筛选列表仍然可用，角标留空直到下一次完整查询。
    }
  }
}
</script>
<template>
  <div :class="{ card: compact, queue: true }">
    <div v-if="compact" class="card-head">
      <h2>
        待缴费列表
        <span class="badge">{{ count }}</span>
      </h2>
      <div class="row">
        <button aria-label="刷新待缴费列表" class="icon small" @click="refresh"><RefreshCw /></button>
        <RouterLink class="more" to="/pending">
          查看全部
          <ChevronRight />
        </RouterLink>
      </div>
    </div>
    <Grid
      ref="grid"
      source="/billing/pending"
      :params="params"
      :columns="columns"
      :size="compact ? 6 : 10"
      :compact="compact"
      empty="当前没有待缴费用"
      @loaded="loaded"
    >
      <template #fullName="{ row: r, index }">
        <div class="person">
          <span class="initial" :class="'tone' + [0, 3, 1, 2, 4, 0][index % 6]">
            {{ r.fullName?.[0] || '患' }}
          </span>
          <span>
            {{ r.fullName }}
            <small v-if="!compact">编号 {{ r.patientId }}</small>
          </span>
        </div>
      </template>
      <template #itemName="{ row: r }">
        <span class="clip" :title="r.itemName">{{ r.itemName }}</span>
      </template>
      <template #bizType="{ row: r }">
        <span :class="['tag', 'tone' + [0, 0, 1, 3][r.bizType]]">{{ payType[r.bizType] }}</span>
      </template>
      <template #totalAmount="{ row: r }">
        <strong class="num">{{ money(r.totalAmount) }}</strong>
      </template>
      <template #createdAt="{ row: r }">
        <span class="muted" :title="r.createdAt">{{ compact ? shortTime(r.createdAt) : r.createdAt }}</span>
      </template>
      <template #action="{ row: r }">
        <button class="charge" @click="bill = r">
          {{ role === 'CASHIER' ? '收费' : '缴费' }}
          <ArrowRight />
        </button>
      </template>
    </Grid>
    <Settlement v-if="bill" :bill="bill" @close="bill = null" @settled="refresh" />
  </div>
</template>

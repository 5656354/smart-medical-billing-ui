<script setup>
import { ref } from 'vue'
import { get, post, useLoad } from '../api'
import { money, payType } from '../format'
import { useForm, area, select } from '../forms'
const risk = ['', '虚假就医', '冒名顶替', '过度医疗', '高频异常'],
  states = ['待复核', '正常放行', '异常退回']
const payId = ref('')
const status = ref(0),
  type = ref(''),
  grid = ref(),
  selected = ref()
const { form, open } = useForm()
const { data, load, error, loading } = useLoad((id) => get('/audit/alerts/' + id))
function review() {
  open(
    '提交复核',
    [select('auditStatus', '复核结论', ['', ...states.slice(1)]), area('auditRemark', '复核意见')],
    (v) => post('/audit/alerts/' + selected.value + '/review', v),
  )
}
</script>
<template>
  <div class="page">
    <h1>医保审核</h1>
    <section class="card">
      <div class="filters">
        <input type="number" min="1" placeholder="缴费编号" v-model="payId" />
        <select v-model="status" aria-label="审核状态">
          <option value="">全部状态</option>
          <option v-for="(s, i) in states" :key="i" :value="i">{{ s }}</option>
        </select>
        <select v-model="type" aria-label="风险类型">
          <option value="">全部风险类型</option>
          <option v-for="i in 4" :key="i" :value="i">{{ risk[i] }}</option>
        </select>
      </div>
      <Grid
        ref="grid"
        source="/audit/alerts"
        :params="{ auditStatus: status, riskType: type, payId }"
        :columns="[
          ['payId', '缴费编号'],
          ['riskType', '风险类型', (v) => risk[v]],
          ['riskScore', '风险评分'],
          ['createdAt', '预警时间'],
          ['auditStatus', '复核状态', (v) => states[v]],
          ['action', '操作'],
        ]"
      >
        <template #action="{ row: r }">
          <button
            class="link"
            @click="
              () => {
                selected = r.alertId
                load(selected)
              }
            "
          >
            {{ r.auditStatus ? '详情' : '查看并复核' }}
          </button>
        </template>
      </Grid>
    </section>
    <Modal v-if="selected" title="医保预警详情" @close="selected = null">
      <div v-if="loading || error" class="hint">{{ error || '正在读取…' }}</div>
      <template v-else-if="data">
        <h3>{{ risk[data.alert.riskType] }} · {{ data.alert.riskScore }} 分</h3>
        <p class="hint">{{ data.alert.riskDetail }}</p>
        <dl>
          <dt>缴费编号</dt>
          <dd>{{ data.alert.payId }}</dd>
          <dt>业务类型</dt>
          <dd>{{ payType[data.billing?.bizType] }}</dd>
          <dt>总额 / 统筹</dt>
          <dd>{{ money(data.billing?.totalAmount) }} / {{ money(data.billing?.insuranceAmount) }}</dd>
          <dt>近 24 小时缴费</dt>
          <dd>{{ data.billing?.recent24hPayCount }} 笔</dd>
          <dt>患者 / 科室</dt>
          <dd>{{ data.consult?.maskedPatientName }} · {{ data.consult?.deptName }}</dd>
          <dt>诊断</dt>
          <dd>{{ data.consult?.diagnosis || '—' }}</dd>
          <dt>审核状态</dt>
          <dd>{{ states[data.alert.auditStatus] }}</dd>
          <dt v-if="data.alert.auditStatus">复核意见</dt>
          <dd>{{ data.alert.auditRemark }}</dd>
        </dl>
        <p v-if="data.consult?.examItemName" class="hint">
          {{ data.consult.examItemName }} × {{ data.consult.examQuantity }}
        </p>
        <p v-for="i in data.consult?.rxItems" :key="i.drugId" class="hint">
          {{ i.drugName }} × {{ i.quantity }}　{{ i.dosageUsage }}
        </p>
        <div v-if="!data.alert.auditStatus" class="actions">
          <button class="btn primary" @click="review">复核</button>
        </div>
      </template>
    </Modal>
    <FormModal
      v-if="form"
      :config="form"
      @done="
        () => {
          selected = null
          grid.reload()
        }
      "
      @close="form = null"
    />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from 'lucide-vue-next'
import { user, get, useLoad, role, post } from '../api'
import { useForm, area } from '../forms'
import { payType, methods, money } from '../format'
import Queue from '../components/Queue.vue'
const route = useRoute(),
  cashier = role.value === 'CASHIER',
  pending = route.name === 'pending'
const patient = ref(route.query.patientId || ''),
  payNo = ref(''),
  applied = ref({ patientId: patient.value }),
  type = ref(+route.query.type || ''),
  status = ref(route.query.action === 'refund' ? 1 : '')
const grid = ref(),
  detail = ref()
const { form, open } = useForm()
const params = computed(() => ({ ...applied.value, bizType: type.value, status: status.value }))
const columns = [
  ['payNo', '缴费单号'],
  ['patientName', '患者'],
  ['bizType', '费用类型', (v) => payType[v]],
  ['totalAmount', '总金额', money],
  ['selfPayAmount', '个人自付', money],
  ['payMethod', '支付方式', (v) => methods[v]],
  ['paidAt', '支付时间'],
  ['status', '状态'],
  ['action', '操作'],
]
function canRefund(r) {
  if (r.status !== 1) return false
  if (r.bizStatus == null) return true
  return r.bizType === 1 ? r.bizStatus === 3 : r.bizStatus === 1 || (r.bizType === 2 && r.bizStatus === 3)
}
import { receiptPrint } from '../paper'
const legs = useLoad((id) => get('/billing/tenders', { payId: id }), [])
function show(r) {
  detail.value = r
  legs.data.value = []
  if (!user.value.sample && r.payId) legs.load(r.payId)
}
function refund(r, reverse = false) {
  open(
    reverse ? '错收冲正' : '办理整单退费',
    [area('reason', reverse ? '冲正原因' : '退费原因', 185)],
    (v) => post(reverse ? '/finance/reversal' : '/billing/refund', { payId: r.payId, ...v }),
    {
      text:
        r.payNo +
        ' · ' +
        r.patientName +
        ' · ' +
        money(r.totalAmount) +
        '\n将按原单整笔退费，请核实患者与缴费信息。',
      ok: reverse ? '确认整单冲正' : '确认退费',
      danger: true,
      success: reverse ? '已生成冲正退费记录' : '退费已办理',
    },
  )
}
</script>
<template>
  <div class="page">
    <h1>{{ pending ? (cashier ? '门诊收费' : '自助缴费') : cashier ? '收退费记录' : '缴费记录' }}</h1>
    <div class="card">
      <form class="filters" @submit.prevent="applied = { patientId: patient, payNo }">
        <input v-if="cashier" v-model="patient" type="number" min="1" placeholder="患者编号" />
        <input v-if="!pending" v-model.trim="payNo" placeholder="缴费单号" />
        <select v-model="type" aria-label="费用类型">
          <option value="">全部费用类型</option>
          <option v-for="i in 3" :key="i" :value="i">{{ payType[i] }}</option>
        </select>
        <select v-if="!pending" v-model="status" aria-label="缴费状态">
          <option value="">全部状态</option>
          <option :value="1">已缴费</option>
          <option :value="2">已退费</option>
        </select>
        <button v-if="cashier || !pending" class="btn primary">
          <Search />
          查询
        </button>
        <button
          type="button"
          class="btn"
          @click="
            () => {
              patient = payNo = type = status = ''
              applied = {}
            }
          "
        >
          重置
        </button>
      </form>
      <Queue v-if="pending" :params="params" />
      <Grid
        v-else
        ref="grid"
        :source="cashier ? '/billing/orders' : '/billing/my'"
        :params="params"
        :columns="columns"
      >
        <template #status="{ row: r }">
          <span class="tag" :class="r.status === 1 ? 'tone1' : 'tone2'">
            {{ r.status === 1 ? '已缴费' : '已退费' }}
          </span>
        </template>
        <template #action="{ row: r }">
          <button class="link" @click="show(r)">详情</button>
          <button v-if="cashier && canRefund(r)" class="link red" @click="refund(r)">退费</button>
          <button v-if="cashier && !user.sample && canRefund(r)" class="link red" @click="refund(r, true)">
            冲正
          </button>
          <RouterLink
            v-if="cashier && r.status === 1 && r.bizType === 1 && r.bizStatus === 1"
            class="link"
            :to="{ path: '/registrations', query: { patientId: r.patientId } }"
          >
            先退号
          </RouterLink>
        </template>
      </Grid>
    </div>
    <Modal v-if="detail" title="收退费详情" @close="detail = null">
      <dl>
        <dt>缴费单号</dt>
        <dd>{{ detail.payNo }}</dd>
        <dt>患者</dt>
        <dd>{{ detail.patientName }} · {{ detail.patientId }}</dd>
        <dt>支付时间</dt>
        <dd>{{ detail.paidAt }}</dd>
        <dt>业务类型</dt>
        <dd>{{ payType[detail.bizType] }}</dd>
        <dt>费用总额</dt>
        <dd>{{ money(detail.totalAmount) }}</dd>
        <dt>医保统筹</dt>
        <dd>{{ money(detail.insuranceAmount) }}</dd>
        <dt>个人账户</dt>
        <dd>{{ money(detail.personalAccountAmount) }}</dd>
        <dt>个人自付</dt>
        <dd>{{ money(detail.selfPayAmount) }} · {{ methods[detail.payMethod] }}</dd>
        <template v-if="detail.status === 2">
          <dt>退费单号</dt>
          <dd>{{ detail.refundNo }}</dd>
          <dt>退费金额</dt>
          <dd>{{ money(detail.refundAmount) }}</dd>
          <dt>退费时间</dt>
          <dd>{{ detail.refundedAt }}</dd>
        </template>
      </dl>
      <p class="error" v-if="legs.error.value">{{ legs.error.value }}</p>
      <div v-for="leg in legs.data.value" :key="leg.id" class="between">
        <span>{{ methods[leg.method] }} · {{ leg.createdAt }}</span>
        <b>{{ money(leg.amount) }}</b>
      </div>
      <div class="actions">
        <button class="btn" :disabled="legs.loading.value" @click="receiptPrint(detail, legs.data.value)">
          打印凭证
        </button>
      </div>
    </Modal>
    <FormModal v-if="form" :config="form" @done="grid.reload()" @close="form = null" />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { CircleCheckBig, CreditCard } from 'lucide-vue-next'
import { role, get, post, useLoad } from '../api'
import { payType, money, methods } from '../format'
const props = defineProps({ bill: Object })
const emit = defineEmits(['close', 'settled'])
const patient = role.value === 'PATIENT'
const { bizType, bizId, patientId } = props.bill
const channel = ref(patient ? 3 : 2),
  self = ref(false),
  error = ref(''),
  busy = ref(false),
  receipt = ref()
const {
  data: split,
  load,
  loading,
  error: failure,
} = useLoad(() => post('/billing/preview', { bizType, bizId, forceSelfPay: self.value }))
const cards = useLoad(async () => {
  const res = patient
    ? (await get('/cards/me'))?.card
    : (await get('/cards', { patientId, pageSize: 100 })).records.find((c) => c.status === 1)
  if (!res || res.status !== 1) throw Error('暂无可用医疗卡，请选择其他支付方式')
  return res
})
const method = computed(() => (Number(split.value?.selfPayAmount) === 0 ? 0 : channel.value))
watch(
  self,
  () => {
    error.value = ''
    load()
  },
  { immediate: true },
)
watch(channel, (v) => {
  error.value = ''
  if (v === 1) cards.load()
})
const card = cards.data
async function settle() {
  if (busy.value || loading.value || failure.value) return
  busy.value = true
  try {
    receipt.value = await post('/billing/settle', {
      bizType,
      bizId,
      forceSelfPay: self.value,
      payMethod: method.value,
      cardId: method.value === 1 ? card.value.cardId : null,
    })
    emit('settled')
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <Modal :title="receipt ? '结算结果' : '费用结算'" :busy="busy" @close="emit('close')">
    <template v-if="receipt">
      <div class="success">
        <CircleCheckBig />
        <h2>缴费成功</h2>
      </div>
      <dl>
        <dt>缴费单号</dt>
        <dd>{{ receipt.payNo }}</dd>
        <dt>费用总额</dt>
        <dd>{{ money(receipt.totalAmount) }}</dd>
        <dt>个人自付</dt>
        <dd>{{ money(receipt.selfPayAmount) }}</dd>
        <dt>支付方式</dt>
        <dd>{{ methods[receipt.payMethod] }}</dd>
      </dl>
      <div class="actions"><button class="btn primary" @click="emit('close')">完成</button></div>
    </template>
    <template v-else>
      <h3>{{ bill.fullName }} · {{ bill.deptName }} · {{ payType[bizType] }}</h3>
      <div class="hint">{{ bill.bizNo }}　{{ bill.itemName }}</div>
      <div class="between">
        <strong>结算明细</strong>
        <label v-if="bizType !== 1" class="check">
          <input type="checkbox" v-model="self" :disabled="busy || loading" />
          全额自费
        </label>
      </div>
      <div v-if="loading" class="empty">正在试算…</div>
      <p v-else-if="failure" class="error">
        {{ failure }}
        <button class="link" @click="load()">重试</button>
      </p>
      <dl v-else-if="split" class="summary">
        <dt>费用总额</dt>
        <dd>{{ money(split.totalAmount) }}</dd>
        <dt>医保统筹</dt>
        <dd>{{ money(split.insuranceAmount) }}</dd>
        <dt>个人账户</dt>
        <dd>{{ money(split.personalAccountAmount) }}</dd>
        <dt>个人自付</dt>
        <dd class="total">{{ money(split.selfPayAmount) }}</dd>
      </dl>
      <template v-if="split && !loading && !failure">
        <label v-if="method">
          支付方式
          <select v-model="channel" :disabled="busy">
            <option v-for="v in patient ? [1, 3, 4, 5] : [1, 2, 3, 4, 5]" :key="v" :value="v">
              {{ methods[v] }}
            </option>
          </select>
        </label>
        <p v-else>本单由医保全额支付</p>
        <div v-if="method === 1" class="hint">
          <div v-if="cards.loading.value">读取医疗卡…</div>
          <div v-else-if="cards.error.value" class="error">{{ cards.error.value }}</div>
          <div v-else-if="card">
            <CreditCard />
            {{ card.cardNo }} · 余额 {{ money(card.balance) }}
          </div>
        </div>
      </template>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <div class="actions">
        <button class="btn" :disabled="busy" @click="emit('close')">取消</button>
        <button
          class="btn primary"
          @click="settle"
          :disabled="
            busy ||
            !split ||
            loading ||
            !!failure ||
            (method === 1 && (!card || !!cards.error.value || cards.loading.value))
          "
        >
          {{ busy ? '结算中…' : '确认结算' }}
        </button>
      </div>
    </template>
  </Modal>
</template>

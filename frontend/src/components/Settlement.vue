<script setup>
import { ref, computed, watch } from 'vue'
import { CircleCheckBig, CreditCard } from 'lucide-vue-next'
import { user, role, get, post, useLoad } from '../api'
import { payType, money, methods } from '../format'
const props = defineProps({ bill: Object })
const emit = defineEmits(['close', 'settled'])
import { receiptPrint } from '../paper'
const patient = role.value === 'PATIENT'
const { bizType, bizId, patientId } = props.bill
const deposits = ref([]),
  advanced = ref(false),
  parts = ref([]),
  issued = ref([]),
  partial = ref(false)
const channels = patient ? [1, 3, 4, 5] : [1, 2, 3, 4, 5]
const token = ref('')
const cents = (n) => Math.round(Number(n) * 100)
const prepaid = computed(() => deposits.value.reduce((a, v) => a + cents(v.amount), 0))
const due = computed(() => cents(split.value?.selfPayAmount || 0) - prepaid.value)
const entered = computed(() => parts.value.reduce((a, r) => a + cents(r.amount), 0))
async function trial() {
  const result = await post('/billing/preview', { bizType, bizId, forceSelfPay: self.value })
  if (!user.value.sample) {
    const list = await get('/billing/tenders')
    deposits.value = list.filter((r) => r.bizType == bizType && r.bizId == bizId)
  }
  return result
}
const channel = ref(patient ? 3 : 2),
  self = ref(false),
  error = ref(''),
  busy = ref(false),
  receipt = ref()
const { data: split, load, loading, error: failure } = useLoad(trial)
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
const needsCard = computed(() =>
  advanced.value ? parts.value.some((p) => p.method === 1) : method.value === 1,
)
watch(needsCard, (v) => {
  if (v && !card.value && !cards.loading.value) cards.load()
})
function addPart() {
  const next = channels.find((v) => v !== 1 && !parts.value.find((p) => p.method === v)) || 1
  parts.value.push({ method: next, amount: Math.max(0, due.value - entered.value) / 100 })
}
function initParts() {
  token.value =
    crypto.randomUUID?.() ??
    Array.from(crypto.getRandomValues(new Uint8Array(16)), (n) => n.toString(16).padStart(2, '0')).join('')
  parts.value = [{ method: channel.value, amount: Math.max(0, due.value) / 100 }]
}
watch(split, (v) => {
  if (v) {
    advanced.value = prepaid.value > 0
    initParts()
  }
})
watch(advanced, (v) => {
  if (v) initParts()
})
const uncertain = ref(false)
async function verify() {
  busy.value = true
  try {
    const state = await get('/billing/tenders/status', { bizType, bizId })
    if (state.state === 'PAID') {
      issued.value = state.parts
      receipt.value = state.order
      uncertain.value = false
      emit('settled')
    } else if (state.state === 'REFUNDED') {
      error.value = '这笔费用已退回，请查看收退费记录。'
      emit('settled')
    } else if (cents(state.collected) > prepaid.value) {
      partial.value = {
        collected: state.collected,
        remaining: (cents(split.value.selfPayAmount) - cents(state.collected)) / 100,
      }
      emit('settled')
    } else {
      error.value = '暂未查到新的入账记录。请稍后重新查单或联系窗口核实，避免重复支付。'
    }
  } catch {
    error.value = '无法核实入账状态，请恢复网络后重新查单。'
  } finally {
    busy.value = false
  }
}
async function settle() {
  if (uncertain.value) return verify()
  if (busy.value || loading.value || failure.value) return
  busy.value = true
  try {
    if (advanced.value) {
      if (due.value < 0) throw Error('已预收金额超过本次自付，请联系收费窗口核退。')
      if (
        !parts.value.length ||
        new Set(parts.value.map((p) => p.method)).size !== parts.value.length ||
        parts.value.some(
          (p) =>
            !Number.isFinite(p.amount) || p.amount <= 0 || Math.abs(p.amount * 100 - cents(p.amount)) > 1e-6,
        )
      )
        throw Error('请输入不重复的支付渠道和正金额，最多两位小数')
      if (entered.value > due.value) throw Error('本次收款超过剩余金额')
      if (needsCard.value && entered.value !== due.value) throw Error('使用医疗卡时须结清本单')
      const result = await post('/billing/tenders', {
        bizType,
        bizId,
        forceSelfPay: self.value,
        cardId: needsCard.value ? card.value.cardId : null,
        parts: parts.value,
        requestId: token.value,
      })
      issued.value = [...deposits.value, ...parts.value]
      if (result.order) receipt.value = result.order
      else partial.value = result
    } else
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
    if (e.uncertain && !user.value.sample) {
      uncertain.value = true
      await verify()
    }
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <Modal :title="receipt ? '结算结果' : '费用结算'" :busy="busy" @close="emit('close')">
    <section v-if="partial" class="stack">
      <h2>预收已登记</h2>
      <p>
        已收 {{ money(partial.collected) }}，剩余 {{ money(partial.remaining) }}。付清前单据仍在待缴列表中。
      </p>
      <div class="actions"><button class="btn primary" @click="emit('close')">完成</button></div>
    </section>
    <template v-else-if="receipt">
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
      <div class="actions">
        <button class="btn" @click="receiptPrint(receipt, issued)">打印收据</button>
        <button class="btn primary" @click="emit('close')">完成</button>
      </div>
    </template>
    <section v-else-if="uncertain" class="stack">
      <h3>核实缴费结果</h3>
      <p>{{ bill.bizNo }}　{{ error }}</p>
      <div class="actions">
        <button class="btn" :disabled="busy" @click="emit('close')">关闭</button>
        <button class="btn primary" :disabled="busy" @click="verify">
          {{ busy ? '核对中…' : '重新查单' }}
        </button>
      </div>
    </section>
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
        <p v-if="prepaid" class="hint">已预收 {{ money(prepaid / 100) }}　剩余应缴 {{ money(due / 100) }}</p>
        <label v-if="!user.sample && method" class="check">
          <input type="checkbox" v-model="advanced" :disabled="busy || !!prepaid" />
          分次缴费或混合支付
        </label>
        <div v-if="advanced" class="stack">
          <div v-for="(p, i) in parts" :key="i" class="split-row">
            <select aria-label="分账渠道" v-model="p.method" :disabled="busy">
              <option v-for="n in channels" :value="n" :key="n">{{ methods[n] }}</option>
            </select>
            <input
              v-model.number="p.amount"
              aria-label="本次金额"
              type="number"
              step="0.01"
              min="0.01"
              :disabled="busy"
            />
            <button class="link red" :disabled="busy || parts.length === 1" @click="parts.splice(i, 1)">
              移除
            </button>
          </div>
          <div class="between">
            <button class="link" :disabled="busy || parts.length >= channels.length" @click="addPart">
              ＋ 添加渠道
            </button>
            <b>本次 {{ money(entered / 100) }}　待缴 {{ money((due - entered) / 100) }}</b>
          </div>
          <small>未付清的款项记入预收台账，医疗卡仅在结清时使用。</small>
        </div>
        <label v-else-if="method">
          支付方式
          <select v-model="channel" :disabled="busy">
            <option v-for="v in patient ? [1, 3, 4, 5] : [1, 2, 3, 4, 5]" :key="v" :value="v">
              {{ methods[v] }}
            </option>
          </select>
        </label>
        <p v-else>本单由医保全额支付</p>
        <small v-if="method" class="hint">教学环境，微信、支付宝及银行卡仅模拟记账。</small>
        <div v-if="needsCard" class="hint">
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
            (needsCard && (!card || !!cards.error.value || cards.loading.value))
          "
        >
          {{ busy ? '结算中…' : advanced && entered < due ? '确认预收' : '确认结算' }}
        </button>
      </div>
    </template>
  </Modal>
</template>

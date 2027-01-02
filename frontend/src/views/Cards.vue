<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, Search } from 'lucide-vue-next'
import { role, get, post, useLoad } from '../api'
import { money } from '../format'
import { useForm, price, number } from '../forms'
const mine = role.value === 'PATIENT',
  term = ref(useRoute().query.patientId || '')
const params = ref({ patientId: term.value }),
  grid = ref(),
  statuses = ['', '正常', '已挂失', '已注销']
const { form, open, confirm } = useForm()
const { data, error, load, loading } = useLoad(() => get('/cards/me'))
if (mine) load()
function search() {
  params.value = /^\d+$/.test(term.value) ? { patientId: term.value } : { cardNo: term.value }
}
function issue() {
  open('办理医疗卡', [number('patientId', '患者编号')], (v) => post('/cards', v), {
    initial: params.value,
    success: (r) => '已开卡 · ' + r.cardNo,
  })
}
function manage(r, action) {
  const title = { recharge: '医疗卡充值', loss: '挂失', unloss: '解挂', cancel: '注销医疗卡' }[action]
  const text = r.cardNo + ' · 患者 ' + r.patientId + ' · 余额 ' + money(r.balance)
  const submit = (v) => post('/cards/' + r.cardId + '/' + action, v)
  if (action === 'recharge')
    open(title, [price('amount', '充值金额（元）', 0.01)], submit, {
      text,
      ok: '确认充值',
      success: (c) => '充值成功，余额 ' + money(c.balance),
    })
  else if (action === 'cancel')
    open(title, [], submit, {
      text: text + '\n注销后无法恢复，卡内余额将退还。',
      danger: true,
      ok: '确认注销',
      success: (v) => '已注销，退还余额 ' + money(v),
    })
  else
    confirm(
      title,
      text + (action === 'loss' ? '\n挂失后将暂停支付。' : '\n解挂后将恢复支付。'),
      submit,
      action === 'loss',
    )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ mine ? '我的医疗卡' : '医疗卡管理' }}</h1>
      <button v-if="!mine" class="btn primary" @click="issue">
        <Plus />
        办理医疗卡
      </button>
    </div>
    <template v-if="mine">
      <div v-if="error" class="error">
        {{ error }}
        <button class="link" @click="load">重试</button>
      </div>
      <template v-else-if="data?.card">
        <section class="bank-card">
          <div class="between">
            云康医疗 · 门诊医疗卡
            <span>{{ statuses[data.card.status] }}</span>
          </div>
          <div>
            账户余额
            <h1>{{ money(data.card.balance) }}</h1>
          </div>
          {{ data.card.cardNo }}
        </section>
        <section class="card">
          <div class="card-head"><h2>近 90 天流水</h2></div>
          <Grid
            :source="data.transactions || []"
            :columns="[
              ['txnNo', '流水号'],
              ['createdAt', '发生时间'],
              ['txnType', '类型', (v) => ['', '充值', '缴费', '退费', '注销退余'][v]],
              ['amount', '金额', money],
              ['balanceAfter', '变动后余额', money],
            ]"
          />
        </section>
      </template>
      <div v-else class="card empty">{{ loading ? '正在读取…' : '暂无医疗卡，请到收费窗口办理' }}</div>
    </template>
    <section v-else class="card">
      <form class="filters" @submit.prevent="search">
        <input v-model.trim="term" type="search" placeholder="输入卡号或患者编号" />
        <button class="btn primary">
          <Search />
          查询
        </button>
        <button
          class="btn"
          type="button"
          @click="
            () => {
              term = ''
              search()
            }
          "
        >
          重置
        </button>
      </form>
      <Grid
        ref="grid"
        source="/cards"
        :params="params"
        :columns="[
          ['cardNo', '医疗卡号'],
          ['patientId', '患者编号'],
          ['balance', '余额', money],
          ['issuedAt', '开卡时间'],
          ['status', '状态'],
          ['action', '操作'],
        ]"
      >
        <template #status="{ row: r }">
          <span class="tag" :class="r.status === 1 ? 'tone1' : 'tone2'">{{ statuses[r.status] }}</span>
        </template>
        <template #action="{ row: r }">
          <template v-if="r.status === 1">
            <button class="link" @click="manage(r, 'recharge')">充值</button>
            <button class="link" @click="manage(r, 'loss')">挂失</button>
          </template>
          <button v-if="r.status === 2" class="link" @click="manage(r, 'unloss')">解挂</button>
          <button v-if="r.status !== 3" class="link red" @click="manage(r, 'cancel')">注销</button>
          <span v-else>—</span>
        </template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @close="form = null" @done="grid.first()" />
  </div>
</template>
<style scoped>
.bank-card {
  width: min(410px, 100%);
  border-radius: 20px;
  background:
    radial-gradient(ellipse at 100% 100%, #6ea5ff, transparent 60%), linear-gradient(125deg, #214fc9, #438aff);
  color: white;
  box-shadow: 0 9px 26px #2e72db25;
  padding: 25px;
  display: grid;
  gap: 24px;
  letter-spacing: 1px;
}
.bank-card h1 {
  color: white;
  font-size: 30px;
}
</style>

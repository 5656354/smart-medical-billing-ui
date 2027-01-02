<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, Search } from 'lucide-vue-next'
import { get, put, post, role, useLoad, user } from '../api'
import { gender, insurance } from '../format'
import { field, useForm, patientForm, profile, mobile, account } from '../forms'
const route = useRoute(),
  mine = role.value === 'PATIENT'
const { form, open } = useForm()
const grid = ref(),
  selected = ref()
const term = ref(route.query.q || '')
const params = ref({})
const columns = [
  ['patientId', '患者编号'],
  ['fullName', '姓名'],
  ['gender', '性别', (v) => gender[v]],
  ['birthDate', '出生日期'],
  ['phone', '手机号'],
  ['insuranceType', '参保类型', (v) => insurance[v]],
  ['bound', '账号', (v) => (v ? '已绑定' : '未绑定')],
  ['action', '操作'],
]
function search() {
  const q = term.value
  const key = /^1\d{10}$/.test(q)
    ? 'phone'
    : /^\d{17}[xX\d]$/.test(q)
      ? 'idCard'
      : /^\d+$/.test(q)
        ? 'patientId'
        : 'fullName'
  params.value = { [key]: q }
}
search()
const { data, load, error } = useLoad(() => get(mine ? '/patients/me' : '/patients/' + selected.value))
function detail(r) {
  selected.value = r.patientId
  load()
}
function lookup() {
  open(
    '凭证查档',
    [field('refNo', '挂号单号或医疗卡号', { maxlength: 32 })],
    async (v) => {
      const patient = await get('/exchange/his/patient', v)
      term.value = String(patient.patientId)
      search()
      return patient
    },
    { ok: '查询档案', success: () => '已找到就诊人', text: '在本地 HIS 联调接口核对凭证并查询脱敏档案。' },
  )
}
function create() {
  open('患者建档', patientForm, (v) => post('/patients', v), {
    initial: { gender: 0, insuranceType: 0 },
    ok: '确认建档',
    success: (id) => '建档成功，患者编号 ' + id,
  })
}
function correct(r) {
  open(
    '更正身份证号',
    [
      field('previousSuffix', '原证件末四位', { pattern: '[0-9]{3}[0-9Xx]' }),
      field('idCard', '新身份证号', { pattern: '[0-9]{17}[0-9Xx]' }),
    ],
    (v) => put('/clinic/patients/' + r.patientId + '/identity', v),
    {
      text: '请核对本人证件。患者编号 ' + r.patientId + '，更正将记录经办人。',
      ok: '确认更正',
      danger: true,
    },
  )
}
function edit(r) {
  const fields = profile.map((f) =>
    ['fullName', 'phone'].includes(f.key) ? { ...f, optional: true, hint: '不修改请留空' } : f,
  )
  open('编辑患者档案', fields, (v) => put('/patients/' + r.patientId, v), {
    initial: { ...r, fullName: undefined, phone: undefined },
    text: '患者编号 ' + r.patientId + ' · ' + r.fullName,
  })
}
function bind(r) {
  open('绑定登录账号', account, (v) => post('/patients/' + r.patientId + '/bind-account', v), {
    text: r.fullName + ' · 患者编号 ' + r.patientId,
  })
}
if (mine) load()
else if (route.query.action === 'new') create()
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ mine ? '个人档案' : '患者档案' }}</h1>
      <button v-if="!mine" class="btn primary" @click="create">
        <Plus />
        患者建档
      </button>
      <button v-else class="btn primary" @click="open('修改手机号', [mobile], (v) => put('/patients/me', v))">
        修改手机号
      </button>
    </div>
    <section v-if="!mine" class="card">
      <form class="filters" @submit.prevent="search">
        <input
          type="search"
          style="max-width: 330px"
          v-model.trim="term"
          placeholder="患者编号、姓名、手机号或身份证号"
        />
        <button v-if="!user.sample" class="btn" type="button" @click="lookup">凭证查档</button>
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
      <Grid ref="grid" :columns="columns" source="/patients" :params="params">
        <template #action="{ row: r }">
          <button class="link" @click="detail(r)">详情</button>
          <RouterLink
            class="link"
            :to="{ path: '/registrations', query: { action: 'new', patientId: r.patientId } }"
          >
            挂号
          </RouterLink>
          <button class="link" @click="edit(r)">编辑</button>
          <button v-if="!user.sample" class="link" @click="correct(r)">证件更正</button>
          <button v-if="!r.bound" class="link" @click="bind(r)">绑定账号</button>
        </template>
      </Grid>
    </section>
    <component
      v-if="mine || selected"
      :is="mine ? 'section' : 'Modal'"
      :class="mine ? 'card pad' : ''"
      title="患者档案"
      @close="selected = null"
    >
      <div v-if="error" class="error">{{ error }}</div>
      <dl v-else-if="data" style="max-width: 520px">
        <template v-for="[k, l, fmt] in columns.slice(0, -1)" :key="k">
          <dt>{{ l }}</dt>
          <dd>{{ (fmt ? fmt(data[k]) : data[k]) ?? '—' }}</dd>
        </template>
        <dt>身份证号</dt>
        <dd>{{ data.idCard }}</dd>
      </dl>
      <div v-if="!mine" class="actions">
        <RouterLink class="btn" :to="{ path: '/cards', query: { patientId: selected } }">医疗卡</RouterLink>
        <RouterLink class="btn primary" :to="{ path: '/pending', query: { patientId: selected } }">
          查看待缴费
        </RouterLink>
      </div>
    </component>
    <FormModal v-if="form" :config="form" @close="form = null" @done="mine ? load() : grid.first()" />
  </div>
</template>

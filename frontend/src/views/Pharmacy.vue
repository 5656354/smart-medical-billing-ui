<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { Search, Plus } from 'lucide-vue-next'
import { user, role, post, get, put, useLoad } from '../api'
import { money, cover } from '../format'
import { useForm, field, price, number, select, area } from '../forms'
const route = useRoute(),
  pending = route.name === 'pharmacy',
  warnings = route.name === 'warnings',
  manage = role.value === 'PHARMACIST'
const drugCode = ref(''),
  filterType = ref(''),
  state = ref('')
function outbound(r) {
  open(
    '药品出库',
    [number('quantity', '出库数量', 1, { max: r.stockQty }), area('remark', '出库用途或原因', 160)],
    (v) => post('/clinic/drugs/' + r.drugId + '/out', v),
    { text: r.drugName + ' · 现存 ' + r.stockQty + ' ' + r.unit, ok: '确认出库', danger: true },
  )
}
const grid = ref(),
  term = ref(''),
  params = ref({}),
  rx = ref(),
  log = ref(),
  category = ref('lowStock')
const { form, open, confirm } = useForm()
const { data, load, error } = useLoad(() => get('/medicines/warnings'))
if (warnings) load()
const source = computed(() =>
  warnings ? data.value?.[category.value] || [] : pending ? '/pharmacy/pending' : '/medicines',
)
const columns = pending
  ? [
      ['rxNo', '处方号'],
      ['fullName', '患者'],
      ['doctorName', '开方医生'],
      ['totalAmount', '处方金额', money],
      ['createdAt', '开方时间'],
      ['action', '操作'],
    ]
  : [
      ['drugCode', '编码'],
      ['drugName', '药品名称'],
      ['spec', '规格'],
      ['dosageForm', '剂型'],
      ['manufacturer', '生产厂家'],
      ['retailPrice', '零售价', money],
      ['stockQty', '库存', (v, r) => v + ' ' + r.unit],
      ['expiryDate', '有效期'],
      ['isReimbursable', '医保', (v) => cover[v]],
      ['status', '状态', (v) => (v ? '启用' : '停用')],
      ...(manage ? [['action', '操作']] : []),
    ]
const supplier = field('supplierName', '供应商', { maxlength: 100 }),
  expiry = field('expiryDate', '有效期', { type: 'date' }),
  purchase = price('purchasePrice', '采购价')
function edit(r) {
  const fields = [
    field('drugCode', '药品编码'),
    field('drugName', '药品名称'),
    field('category', '分类'),
    field('spec', '规格'),
    field('dosageForm', '剂型', { maxlength: 40, optional: true }),
    field('manufacturer', '生产厂家', { maxlength: 120, optional: true }),
    field('unit', '单位'),
    supplier,
    purchase,
    price('retailPrice', '零售价'),
    number('minStock', '库存下限', 0),
    number('maxStock', '库存上限', 0),
    expiry,
    select('isReimbursable', '医保类别', cover),
    number('reimburseRatio', '报销比例（0 到 1）', 0, { max: 1, step: 0.01 }),
    select('status', '状态', ['停用', '启用']),
  ]
  if (!r) fields.push(number('stockQty', '初始库存', 0))
  open(
    r ? '编辑药品' : '新增药品',
    fields,
    (v) => (r ? put('/medicines/' + r.drugId, v) : post('/medicines', v)),
    { initial: r || { status: 1, stockQty: 0, isReimbursable: 0, reimburseRatio: 0 } },
  )
}
if (manage && route.query.action === 'new' && route.name === 'medicines') edit()
function stock(r, add) {
  const fields = add
    ? [number('quantity', '入库数量'), ...[expiry, purchase, supplier].map((f) => ({ ...f, optional: true }))]
    : [number('targetStockQty', '盘点后库存', 0)]
  open(
    add ? '药品入库' : '库存盘点',
    [...fields, area('remark', '备注', 200, true)],
    (v) => post('/medicines/' + r.drugId + (add ? '/inbound' : '/adjust'), v),
    { text: r.drugName + ' · 当前库存 ' + r.stockQty + ' ' + r.unit },
  )
}
function dispense(reject) {
  const r = rx.value
  if (reject)
    open('退回处方', [area('reason', '退回原因')], (v) => post('/pharmacy/' + r.rxId + '/reject', v), {
      text: r.rxNo,
      danger: true,
    })
  else
    confirm('发药', r.rxNo + ' · ' + r.fullName + '\n请先核对处方明细与患者信息。', () =>
      post('/pharmacy/' + r.rxId + '/dispense'),
    )
}
function done() {
  rx.value = null
  if (warnings) load()
  else grid.value.reload()
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ pending ? '审方发药' : warnings ? '库存预警' : manage ? '药品管理' : '药品目录' }}</h1>
      <button v-if="manage && !pending && !warnings" class="btn primary" @click="edit()">
        <Plus />
        新增药品
      </button>
    </div>
    <section class="card">
      <div class="filters" v-if="warnings">
        <button
          :class="['btn', { primary: k === category }]"
          v-for="(name, k) in { lowStock: '库存不足', highStock: '库存过高', expiring: '效期预警' }"
          :key="k"
          @click="category = k"
        >
          {{ name }} {{ data?.[k]?.length }}
        </button>
        <div v-if="error" class="error">{{ error }}</div>
      </div>
      <form
        v-else
        class="filters"
        @submit.prevent="
          params = pending
            ? { keyword: term }
            : { drugName: term, drugCode, category: filterType, status: state }
        "
      >
        <input type="search" v-model.trim="term" :placeholder="pending ? '处方关键词' : '药品名称'" />
        <template v-if="!pending">
          <input v-model.trim="drugCode" placeholder="药品编码" />
          <input v-model.trim="filterType" placeholder="药品分类" />
          <select v-if="manage" v-model="state" aria-label="药品状态">
            <option value="">全部状态</option>
            <option :value="1">启用</option>
            <option :value="0">停用</option>
          </select>
        </template>
        <button class="btn primary">
          <Search />
          查询
        </button>
        <button
          type="button"
          class="btn"
          @click="
            () => {
              term = drugCode = filterType = state = ''
              params = {}
            }
          "
        >
          重置
        </button>
      </form>
      <Grid ref="grid" :source="source" :columns="columns" :params="params">
        <template #action="{ row: r }">
          <button v-if="pending" class="link" @click="rx = r">处方审核</button>
          <template v-else>
            <button class="link" @click="stock(r, true)">入库</button>
            <button v-if="!user.sample" class="link" @click="outbound(r)">出库</button>
            <button class="link" @click="stock(r, false)">盘点</button>
            <button class="link" @click="log = r">流水</button>
            <button class="link" @click="edit(r)">编辑</button>
          </template>
        </template>
      </Grid>
    </section>
    <Modal v-if="rx" wide title="处方审核" @close="rx = null">
      <h3>{{ rx.fullName }} · {{ rx.doctorName }} · {{ money(rx.totalAmount) }}</h3>
      <p class="hint">{{ rx.rxNo }}　{{ rx.createdAt }}</p>
      <Grid
        :source="rx.items || []"
        :columns="[
          ['drugName', '药品'],
          ['spec', '规格'],
          ['unitPrice', '单价', money],
          ['quantity', '数量'],
          ['dosageUsage', '用法用量'],
        ]"
      />
      <div class="actions">
        <button class="btn" @click="dispense(true)">退回处方</button>
        <button class="btn primary" @click="dispense(false)">发药</button>
      </div>
    </Modal>
    <Modal v-if="log" wide :title="log.drugName + ' · 库存流水'" @close="log = null">
      <Grid
        :source="'/medicines/' + log.drugId + '/stock-logs'"
        :columns="[
          ['createdAt', '时间'],
          ['changeType', '操作', (v) => ['', '入库', '开方', '回补', '盘点'][v]],
          ['changeQty', '变动'],
          ['stockAfter', '结余'],
          ['remark', '备注'],
        ]"
      />
    </Modal>
    <FormModal v-if="form" :config="form" @close="form = null" @done="done" />
  </div>
</template>

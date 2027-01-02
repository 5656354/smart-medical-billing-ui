<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, Search } from 'lucide-vue-next'
import { get, post, put, user, useLoad } from '../api'
import { gender, cover, money, roles, options } from '../format'
import { useForm, field, select, price, number, account, mobile } from '../forms'
const section = useRoute().name,
  employee = section === 'employees',
  dept = section === 'departments'
const label = employee ? '员工' : dept ? '科室' : '医疗项目'
const id = employee ? 'empId' : dept ? 'deptId' : 'itemId'
const endpoint = employee ? '/admin/employees' : dept ? '/departments' : '/medical-items'
const admin = employee ? endpoint : '/admin' + endpoint
const { form, open, confirm } = useForm()
const filterDept = ref(''),
  state = ref('')
const grid = ref(),
  term = ref(''),
  params = ref({})
const { data, load, error } = useLoad(() => get('/departments'), [])
const autoNew = useRoute().query.action === 'new'
if (!dept)
  load().then(() => {
    if (employee && autoNew) edit()
  })
const name = (v) => data.value.find((d) => d.deptId === v)?.deptName || v
const types = ['', '临床', '医技', '药房', '行政'],
  categories = ['', '检查', '检验', '治疗', '材料'],
  enabled = ['停用', '启用']
const columns = employee
  ? [
      ['empId', '员工编号'],
      ['empNo', '工号'],
      ['fullName', '姓名'],
      ['deptId', '所属科室', name],
      ['title', '职称'],
      ['phone', '手机号'],
      ['status', '在职状态', (v) => enabled[v]],
    ]
  : dept
    ? [
        ['deptId', '编号'],
        ['deptCode', '科室编码'],
        ['deptName', '名称'],
        ['deptType', '类型', (v) => types[v]],
        ['leaderName', '负责人'],
        ['contactPhone', '联系电话'],
      ]
    : [
        ['itemId', '编号'],
        ['itemCode', '项目编码'],
        ['itemName', '项目名称'],
        ['category', '类型', (v) => categories[v]],
        ['deptId', '执行科室', name],
        ['unitPrice', '单价', money],
        ['isReimbursable', '报销类别', (v) => cover[v]],
        ['reimburseRatio', '报销比例', (v) => Math.round(v * 100) + '%'],
      ]
columns.push(['action', '操作'])
const staff = select(
  'roleCode',
  '账号角色',
  options(roles).filter((o) => o.value !== 'PATIENT'),
)
function edit(r) {
  const department = select(
    'deptId',
    '所属科室',
    data.value.map((d) => ({ value: d.deptId, label: d.deptName })),
  )
  const fields = employee
    ? [
        ...(!r ? [field('empNo', '工号'), ...account, staff] : []),
        field('fullName', '姓名', { optional: !!r, hint: r ? '不修改请留空' : '' }),
        select('gender', '性别', gender),
        department,
        { ...mobile, optional: !!r, hint: r ? '不修改请留空' : '' },
        field('title', '职称', { optional: true }),
      ]
    : dept
      ? [
          field('deptCode', '科室编码'),
          field('deptName', '科室名称'),
          select('deptType', '科室类型', types),
          field('leaderName', '负责人', { optional: true, hint: r ? '不修改请留空' : '' }),
          field('contactPhone', '联系电话', { optional: true, hint: r ? '不修改请留空' : '' }),
        ]
      : [
          field('itemCode', '项目编码'),
          field('itemName', '项目名称'),
          select('category', '项目类型', categories),
          department,
          price('unitPrice', '单价（元）'),
          select('isReimbursable', '医保类别', cover),
          number('reimburseRatio', '报销比例（0 到 1）', 0, { step: 0.01, max: 1 }),
        ]
  const initial = r
    ? { ...r, fullName: undefined, phone: undefined, leaderName: undefined, contactPhone: undefined }
    : { gender: 0, isReimbursable: 0, reimburseRatio: 0 }
  open((r ? '编辑' : '新增') + label, fields, (v) => (r ? put(admin + '/' + r[id], v) : post(admin, v)), {
    initial,
  })
}
function change(r) {
  const status = r.status ? 0 : 1
  confirm(
    enabled[status] + label,
    (r.fullName || r.deptName || r.itemName) + ' · 编号 ' + r[id],
    () => put(admin + '/' + r[id] + (employee ? '/status' : ''), { status }),
    !status,
  )
}
function restore() {
  open('恢复' + label, [number(id, label + '编号')], (v) => put(admin + '/' + v[id], { status: 1 }))
}
function manage(r, changeRole = false) {
  open(
    changeRole ? '调整角色' : '设置账号状态',
    [changeRole ? staff : select('status', '账号状态', enabled)],
    (v) => put('/admin/users/' + r.userId + (changeRole ? '/role' : '/status'), v),
    { text: r.fullName + ' · 账号编号 ' + r.userId },
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ employee ? '员工管理' : dept ? '科室管理' : '医疗项目' }}</h1>
      <div class="row">
        <button v-if="!employee" class="btn" @click="restore">按编号恢复</button>
        <button class="btn primary" @click="edit()">
          <Plus />
          新增{{ label }}
        </button>
      </div>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
    <section class="card">
      <form
        v-if="employee"
        class="filters"
        @submit.prevent="params = { keyword: term, deptId: filterDept, status: state }"
      >
        <input v-model.trim="term" type="search" placeholder="输入姓名或工号" />
        <select v-model="filterDept" aria-label="筛选科室">
          <option value="">全部科室</option>
          <option v-for="d in data" :key="d.deptId" :value="d.deptId">{{ d.deptName }}</option>
        </select>
        <select v-model="state" aria-label="在职状态">
          <option value="">全部状态</option>
          <option :value="1">在职</option>
          <option :value="0">停用</option>
        </select>
        <button class="btn primary">
          <Search />
          查询
        </button>
        <button
          type="button"
          class="btn"
          @click="
            () => {
              filterDept = state = term = ''
              params = {}
            }
          "
        >
          重置
        </button>
      </form>
      <div v-else class="card-head">
        <h2>已启用{{ label }}</h2>
      </div>
      <Grid ref="grid" :columns="columns" :source="endpoint" :params="params">
        <template #action="{ row: r }">
          <button class="link" @click="edit(r)">编辑</button>
          <template v-if="!employee || r.userId !== user.userId">
            <button v-if="employee" class="link" @click="manage(r, true)">角色</button>
            <button v-if="employee" class="link" @click="manage(r)">账号</button>
            <button class="link" :class="{ red: r.status }" @click="change(r)">
              {{ r.status ? '停用' : '启用' }}
            </button>
          </template>
        </template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @done="grid.reload()" @close="form = null" />
  </div>
</template>

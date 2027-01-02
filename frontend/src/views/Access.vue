<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { get, put, useLoad, user } from '../api'
import { useForm, select, field } from '../forms'
import { roles, options } from '../format'
const log = useRoute().name === 'activity'
const { form, open, confirm } = useForm()
const search = ref(''),
  filter = ref('')
const { data, error, load, loading } = useLoad(() => get(log ? '/access/activity' : '/access/users'), [])
const rules = useLoad(() => get('/access/restrictions'), [])
function reload() {
  load()
  if (!log) rules.load()
}
reload()
const permissions = {
  CASHIER: {
    EXPORT: '流水导出',
    CANCEL_CARD: '注销医疗卡',
    REFUND: '退费与冲正',
    IDENTITY: '证件更正',
    CLOSING: '交班',
  },
  FINANCE: { EXPORT: '流水导出', CLOSING: '月结' },
  PHARMACIST: { ADJUST: '盘点与出库' },
}
const who = ref('CASHIER')
const blocked = (k) => rules.data.value.some((r) => r.role === who.value && r.resource === k)
function change(k) {
  const record = { role: who.value, resource: k, blocked: !blocked(k) }
  confirm(
    record.blocked ? '限制操作' : '恢复操作',
    roles[record.role] + ' · ' + permissions[record.role][k],
    () => put('/access/restrictions', record),
    record.blocked,
  )
}
const rows = computed(() =>
  data.value.filter(
    (r) =>
      (!filter.value || r.roleCode === filter.value) &&
      [r.userId, r.action, r.username, r.empNo].some((v) =>
        String(v ?? '')
          .toLowerCase()
          .includes(search.value.toLowerCase()),
      ),
  ),
)
const columns = log
  ? [
      ['createdAt', '时间'],
      ['userId', '用户编号'],
      ['roleCode', '角色', (v) => roles[v] || '未登录'],
      ['action', '接口操作'],
      ['code', '结果', (v) => (v === 0 ? '成功' : '错误 ' + v)],
    ]
  : [
      ['userId', '编号'],
      ['username', '登录名'],
      ['empNo', '工号'],
      ['roleCode', '角色', (v) => roles[v]],
      ['status', '状态', (v) => (v ? '启用' : '停用')],
      ['action', '操作'],
    ]
function manage(r, key) {
  const names = { status: r.status ? '停用账号' : '恢复账号', role: '调整角色', rename: '编辑登录名' }
  const fields =
    key === 'status'
      ? []
      : key === 'role'
        ? [
            select(
              'roleCode',
              '账号角色',
              options(roles).filter((x) => x.value !== 'PATIENT'),
            ),
          ]
        : [
            field('username', '新登录名', {
              pattern: '[a-zA-Z0-9_.\\-]{3,50}',
              hint: '3 至 50 位字母、数字、点、下划线或短横线',
            }),
          ]
  open(
    names[key],
    fields,
    (v) =>
      key === 'rename'
        ? put('/access/users/' + r.userId, v)
        : put('/admin/users/' + r.userId + '/' + key, key === 'status' ? { status: r.status ? 0 : 1 } : v),
    { initial: r, text: r.username + ' · ' + roles[r.roleCode], danger: key === 'status' && !!r.status },
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ log ? '登录与操作日志' : '用户与权限' }}</h1>
      <div v-if="!log" class="row">
        <RouterLink class="btn primary" to="/employees?action=new">新增员工账号</RouterLink>
      </div>
    </div>
    <section class="card pad" v-if="!log">
      <div class="between">
        <h2>角色操作权限</h2>
        <select aria-label="权限角色" v-model="who">
          <option v-for="(_, k) in permissions" :key="k" :value="k">{{ roles[k] }}</option>
        </select>
      </div>
      <p class="error" v-if="rules.error.value">{{ rules.error.value }}</p>
      <div class="filters" v-else>
        <button
          v-for="(name, k) in permissions[who]"
          :key="k"
          class="btn"
          :disabled="rules.loading.value"
          @click="change(k)"
        >
          {{ name }}
          <span class="tag" :class="blocked(k) ? 'tone3' : 'tone1'">
            {{ blocked(k) ? '已限制' : '允许' }}
          </span>
        </button>
      </div>
      <small class="hint">点击操作名称调整权限。停用账号会保留历史交易和病历。</small>
    </section>
    <section class="card">
      <div class="filters">
        <input
          v-model.trim="search"
          type="search"
          :placeholder="log ? '接口路径或用户编号' : '登录名、工号或编号'"
        />
        <select v-model="filter" aria-label="角色筛选">
          <option value="">全部角色</option>
          <option v-for="(name, k) in roles" :value="k" :key="k">{{ name }}</option>
        </select>
        <button class="btn" @click="reload">刷新</button>
        <small v-if="log">最近 500 条记录</small>
      </div>
      <p class="error" v-if="error">{{ error }}</p>
      <Grid v-else-if="!loading" :source="rows" :columns="columns">
        <template #action="{ row: r }">
          <span v-if="log">{{ r.action }}</span>
          <template v-else-if="r.userId !== user.userId">
            <button class="link" @click="manage(r, 'rename')">编辑</button>
            <button class="link" v-if="r.empId" @click="manage(r, 'role')">角色</button>
            <button class="link red" @click="manage(r, 'status')">{{ r.status ? '停用' : '恢复' }}</button>
          </template>
          <span v-else>当前用户</span>
        </template>
      </Grid>
    </section>
    <FormModal v-if="form" :config="form" @done="reload" @close="form = null" />
  </div>
</template>

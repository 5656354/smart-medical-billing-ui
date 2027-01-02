import { ref, computed, onScopeDispose } from 'vue'
import { roles, query } from './format'
const key = 'smbp.vue.session'
const sampleKey = 'smbp.vue.mode'
export const offline = location.protocol === 'file:'
export const canDemo = offline || import.meta.env.VITE_DEMO === 'true'
const users = {
  CASHIER: '林晓彤',
  PATIENT: '陈星辰',
  DOCTOR: '周明远',
  PHARMACIST: '苏文清',
  ADMIN: '周子涵',
}
const sampleUser = (roleCode) => ({
  roleCode,
  fullName: users[roleCode],
  sample: true,
  patientId: 1001,
  empId: 1,
})
function restore() {
  if (offline) return sampleUser('CASHIER')
  try {
    const u = JSON.parse(sessionStorage.getItem(key))
    if (u?.token && roles[u.roleCode]) return u
  } catch {
    sessionStorage.removeItem(key)
  }
  const mode = sessionStorage.getItem(sampleKey)
  if (canDemo && mode !== 'login' && (mode || import.meta.env.DEV))
    return sampleUser(roles[mode] ? mode : 'CASHIER')
  return null
}
export const user = ref(restore())
export const role = computed(() => user.value?.roleCode)
export const pendingCount = ref(null)
let pendingTicket = 0
export async function refreshPending() {
  const actor = user.value,
    seq = ++pendingTicket
  if (!['PATIENT', 'CASHIER'].includes(actor?.roleCode)) return
  try {
    const { total } = await get('/billing/pending', { pageSize: 1 })
    if (seq === pendingTicket && actor === user.value) pendingCount.value = total
  } catch {
    if (seq === pendingTicket && actor === user.value) pendingCount.value = null
  }
}
export const toasts = ref([])
let toastId = 0
export function notify(message, error = false) {
  const id = ++toastId
  toasts.value.push({ message, error, id })
  setTimeout(() => {
    toasts.value = toasts.value.filter((t) => t.id !== id)
  }, 3800)
}
export function switchUser(next) {
  if (next?.sample && !canDemo) return
  if (next && !roles[next.roleCode]) throw Error('账号角色无效')
  if (!offline) {
    sessionStorage.removeItem(key)
    if (next?.token) sessionStorage.setItem(key, JSON.stringify(next))
    sessionStorage.setItem(sampleKey, next?.sample ? next.roleCode : 'login')
  }
  pendingCount.value = null
  user.value = next
}
export function demo(roleCode = 'CASHIER') {
  switchUser(sampleUser(roleCode))
}

const base = (import.meta.env.VITE_API_BASE || '/api/v1').replace(/\/$/, '')
export async function request(path, method = 'GET', data = {}, binary = false) {
  const actor = user.value
  const args = query(data)
  if (actor?.sample) {
    const { simulate } = await import('./demo')
    return structuredClone(await simulate(path, method, JSON.parse(JSON.stringify(args)), actor.roleCode))
  }
  if (offline) throw Error('本地预览仅提供演示数据，请启动前端服务后登录')
  const headers = {}
  if (actor?.token) headers.Authorization = 'Bearer ' + actor.token
  const init = { method, headers, signal: AbortSignal.timeout(binary ? 60000 : 18000) }
  if (data instanceof FormData) init.body = data
  else if (method !== 'GET' && Object.keys(args).length) {
    headers['Content-Type'] = 'application/json'
    init.body = JSON.stringify(data)
  }
  let response
  try {
    response = await fetch(base + path + (method === 'GET' ? '?' + new URLSearchParams(args) : ''), init)
  } catch {
    const err = Error(
      method === 'GET' || !actor
        ? '无法连接服务，请检查后端地址及运行状态'
        : '网络中断，请先查询操作结果，避免重复提交',
    )
    err.uncertain = method !== 'GET'
    throw err
  }
  const json = response.headers.get('content-type')?.includes('json')
  if (!json && response.ok && binary && response.headers.get('content-type')?.includes('spreadsheetml'))
    return response.blob()
  const body = json ? await response.json().catch(() => ({})) : {}
  if (actor && actor === user.value && (response.status === 401 || body.code === 1002)) {
    switchUser(null)
    notify('登录已过期，请重新登录', true)
  }
  if (!response.ok || body.code !== 0) {
    const err = Error(body.message || '服务响应异常，请检查后端连接（' + response.status + '）')
    err.uncertain = method !== 'GET' && (response.status >= 500 || body.code == null)
    throw err
  }
  return body.data
}
export const get = (path, params) => request(path, 'GET', params)
export const post = (path, data) => request(path, 'POST', data)
export const put = (path, data) => request(path, 'PUT', data)

// 仅由最后一次查询更新页面，快速切换条件时忽略过期响应。
export function useLoad(loader, initial = null) {
  const data = ref(initial),
    loading = ref(false),
    error = ref('')
  let seq = 0
  onScopeDispose(() => seq++)
  async function load(...args) {
    const current = ++seq
    loading.value = true
    error.value = ''
    try {
      const result = await loader(...args)
      if (current === seq) data.value = result
    } catch (e) {
      if (current === seq) error.value = e.message
    } finally {
      if (current === seq) loading.value = false
    }
  }
  return { data, loading, error, load }
}

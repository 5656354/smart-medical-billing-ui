export const roles = {
  CASHIER: '收费员',
  PATIENT: '患者',
  DOCTOR: '医生',
  PHARMACIST: '药师',
  ADMIN: '管理员',
  FINANCE: '财务人员',
}
export const payType = ['', '挂号费', '处方费', '检查费']
export const methods = ['全额医保', '医疗卡', '现金', '微信', '支付宝', '银行卡', '混合支付']
export const gender = ['未知', '男', '女']
export const insurance = ['自费', '职工医保', '居民医保']
export const slots = ['', '上午', '下午', '晚间']
export const regState = ['待缴费', '待就诊', '已就诊', '退号待退费', '已取消', '爽约']
export const cover = ['自费', '甲类', '乙类']
const cash = new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
export const amount = (v) => (v == null ? '—' : cash.format(v))
export const money = (v) => (v == null ? '—' : '¥' + amount(v))
export const date = (delta = 0, now = new Date()) => {
  const d = new Date(now)
  d.setDate(d.getDate() + delta)
  return [d.getFullYear(), d.getMonth() + 1, d.getDate()].map((v) => String(v).padStart(2, '0')).join('-')
}
export const time = (d = new Date()) => d.toTimeString().slice(0, 8)
export const shortTime = (v) => (v?.startsWith(date()) ? v.slice(11, 16) : v?.slice(5, 16))
export function query(data) {
  return Object.fromEntries(Object.entries(data).filter(([, v]) => v !== '' && v != null))
}
export function options(list, skip = []) {
  return Object.entries(list)
    .filter(([k, v]) => v && !skip.includes(+k))
    .map(([k, label]) => ({ value: isNaN(+k) ? k : +k, label }))
}
export function change(value, prev) {
  if (!Number(prev)) return null
  return Math.round(((Number(value) - Number(prev)) / Math.abs(prev)) * 1000) / 10
}

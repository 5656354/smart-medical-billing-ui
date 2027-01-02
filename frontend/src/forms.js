import { ref } from 'vue'
import { options, gender, insurance } from './format'
export const field = (key, label, extra = {}) => ({ key, label, ...extra })
export const number = (key, label, min = 1, extra = {}) =>
  field(key, label, { type: 'number', min, step: 1, ...extra })
export const price = (key, label, min = 0) => number(key, label, min, { step: 0.01, max: 99999999.99 })
export const select = (key, label, items, extra = {}) =>
  field(key, label, {
    choices: Array.isArray(items) && typeof items[0] === 'object' ? items : options(items),
    ...extra,
  })
export const area = (key, label, maxlength = 200, optional = false) =>
  field(key, label, { type: 'textarea', maxlength, optional })
export const mobile = field('phone', '手机号', { pattern: '1[0-9]{10}', maxlength: 11 })
export const account = [
  field('username', '登录账号', { maxlength: 50 }),
  field('password', '登录密码', { type: 'password', minlength: 6, maxlength: 64, hint: '6 至 64 位' }),
]
export const profile = [
  field('fullName', '患者姓名', { maxlength: 50 }),
  select('gender', '性别', gender),
  mobile,
  select('insuranceType', '参保类型', insurance),
  field('birthDate', '出生日期', { type: 'date', optional: true }),
]
export const patientForm = [
  ...profile,
  field('idCard', '身份证号', { pattern: '[0-9]{17}[0-9Xx]', maxlength: 18 }),
]
export function useForm() {
  const form = ref()
  function open(title, fields, submit, config = {}) {
    form.value = { title, fields, submit, ...config }
  }
  function confirm(title, text, submit, danger = false) {
    open(title, [], submit, { text, danger, ok: '确认' + title })
  }
  return { form, open, confirm }
}

import test from 'node:test'
import assert from 'node:assert/strict'
import { createDemo } from '../src/demo.js'
import { date, query, options, money, change } from '../src/format.js'

function windowSession() {
  const api = createDemo()
  return {
    get: (path, params = {}, role = 'CASHIER') => api(path, 'GET', { ...params }, role),
    post: (path, params = {}, role = 'CASHIER') => api(path, 'POST', { ...params }, role),
  }
}

test('拼接查询时保留 0 和 false，金额保留两位小数', () => {
  assert.deepEqual(query({ x: 0, b: false, s: '', y: undefined, n: null }), { x: 0, b: false })
  assert.deepEqual(options(['未缴', '已缴']), [
    { value: 0, label: '未缴' },
    { value: 1, label: '已缴' },
  ])
  assert.equal(money('1234.5'), '¥1,234.50')
  assert.equal(money(null), '—')
  assert.equal(change(1, 0), null)
  assert.equal(date(-1, new Date(2026, 0, 1)), '2025-12-31')
})

test('待缴按类型分页，患者只读本人单据', () => {
  const { get } = windowSession()
  const total = get('/billing/pending').total
  const split = [1, 2, 3].map((bizType) => get('/billing/pending', { bizType, pageSize: 1 }).total)
  assert.equal(
    split.reduce((a, b) => a + b, 0),
    total,
  )
  const p = get('/billing/pending', { patientId: 1002 }, 'PATIENT')
  assert.ok(p.records.length > 0 && p.records.every((row) => row.patientId === 1001))
  assert.notEqual(
    get('/billing/pending', { pageSize: 1 }).records[0].bizNo,
    get('/billing/pending', { pageNum: 2, pageSize: 1 }).records[0].bizNo,
  )
})

test('试算、医疗卡支付和原单退费前后金额守恒，不能重复结算或退费', () => {
  const { get, post } = windowSession()
  const card = () => get('/cards/me', {}, 'PATIENT').card
  const balance = card().balance
  const { bizId, bizType } = get('/billing/pending', { patientId: 1001 }).records[0]
  const body = { bizId, bizType, payMethod: 1, cardId: card().cardId }
  const a = post('/billing/preview', body)
  const b = post('/billing/preview', { ...body, forceSelfPay: true })
  assert.ok(a.selfPayAmount < b.selfPayAmount)
  assert.equal(b.selfPayAmount, b.totalAmount)
  const before = get('/reports/cashier-daily', { date: date() }).summary
  const order = post('/billing/settle', body)
  assert.equal(card().balance, +(balance - order.selfPayAmount).toFixed(2))
  assert.throws(() => post('/billing/settle', body))
  const refund = { payId: order.payId, reason: '测试' }
  post('/billing/refund', refund)
  assert.equal(card().balance, balance)
  assert.throws(() => post('/billing/refund', refund))
  const after = get('/reports/cashier-daily', { date: date() }).summary
  assert.equal(after.netIncome, before.netIncome)
  assert.equal(after.refundCount, before.refundCount + 1)
})

test('挂失后拒绝医疗卡扣费，解挂后可用', () => {
  const { get, post } = windowSession()
  const { bizId, bizType } = get('/billing/pending', { patientId: 1001 }).records[0]
  const body = { bizId, bizType, payMethod: 1, cardId: 1 }
  post('/cards/1/loss')
  assert.throws(() => post('/billing/settle', body))
  post('/cards/1/unloss')
  assert.equal(post('/billing/settle', body).status, 1)
})

test('患者预约 → 窗口结算 → 接诊 → 开方扣库 → 患者缴费 → 发药', () => {
  const { get, post } = windowSession()
  const s = get('/schedules/available', { doctorId: 1 })[0]
  const slots = s.remainingSlots
  const regId = post('/registrations/online', { scheduleId: s.scheduleId }, 'PATIENT')
  assert.equal(s.remainingSlots, slots - 1)
  assert.throws(() => post('/registrations/online', { scheduleId: s.scheduleId }, 'PATIENT'))
  post('/billing/settle', { bizType: 1, bizId: regId, payMethod: 2 })
  const record = post('/visits/' + regId + '/start', {}, 'DOCTOR')
  const stock = () => get('/medicines', {}, 'PHARMACIST').records.find((r) => r.drugId === 1).stockQty
  const before = stock()
  post(
    '/prescriptions',
    { recordId: record.recordId, items: [{ drugId: 1, quantity: 1, dosageUsage: '演示' }] },
    'DOCTOR',
  )
  assert.equal(stock(), before - 1)
  const bill = get('/billing/pending', { bizType: 2 }, 'PATIENT').records.find((r) => r.regId === regId)
  const order = post('/billing/settle', { bizType: 2, bizId: bill.bizId, payMethod: 3 }, 'PATIENT')
  const rx = get('/pharmacy/pending', {}, 'PHARMACIST').records.find((r) => r.rxId === bill.bizId)
  post('/pharmacy/' + rx.rxId + '/dispense', {}, 'PHARMACIST')
  assert.equal(rx.status, 2)
  assert.throws(() => post('/billing/refund', { payId: order.payId, reason: '已发药' }))
})

test('演示状态不跨实例保留', () => {
  const a = windowSession(),
    b = windowSession()
  a.post('/cards/1/recharge', { amount: 10 })
  assert.equal(a.get('/cards').records[0].balance, b.get('/cards').records[0].balance + 10)
})

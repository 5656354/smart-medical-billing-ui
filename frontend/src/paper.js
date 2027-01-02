import { shallowRef } from 'vue'
import { money, methods, regState, slots } from './format'
export const paper = shallowRef(null)
export function preview(title, columns, rows, caption = '') {
  paper.value = { title, columns, rows, caption, time: new Date().toLocaleString('zh-CN') }
}
export function ticket(r) {
  preview(
    '门诊挂号凭证',
    ['项目', '内容'],
    [
      ['挂号单号', r.regNo],
      ['就诊人', r.fullName],
      ['科室与医生', r.deptName + ' · ' + r.doctorName],
      ['就诊时间', r.workDate + ' ' + slots[r.timeSlot]],
      ['排队序号', r.queueNo],
      ['挂号费', money(r.regFee)],
      ['当前状态', regState[r.status]],
    ],
    '请按预约时段前往相应科室候诊。挂号状态以系统记录为准。',
  )
}
export function receiptPrint(r, parts = []) {
  const lines = [
    ['缴费单号', r.payNo],
    ['患者编号', r.patientId],
    ['支付时间', r.paidAt],
    ['费用总额', money(r.totalAmount)],
    ['医保统筹', money(r.insuranceAmount)],
    ['医保个人账户', money(r.personalAccountAmount)],
    ['个人自付', money(r.selfPayAmount)],
    ['支付方式', methods[r.payMethod]],
  ]
  for (const p of parts) lines.push([methods[p.method], money(p.amount)])
  if (r.refundNo)
    lines.push(['退费单号', r.refundNo], ['退费金额', money(r.refundAmount)], ['退费时间', r.refundedAt])
  preview(r.refundNo ? '收退费凭证' : '收费凭证', ['项目', '明细'], lines, '本地系统记账凭据，仅供核对。')
}

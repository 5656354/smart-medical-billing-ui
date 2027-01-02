import { date, time, payType } from './format.js'

// 演示库只存在于当前页面内存，绝不向服务端发送演示操作。
const pad = (n) => String(n).padStart(4, '0')
const no = (type, n) => type + date().replaceAll('-', '') + pad(n)
const now = () => date() + ' ' + time()
function ensure(ok, message = '记录不存在或当前状态不允许此操作') {
  if (!ok) throw Error(message)
}
const sample = (n, f) => Array.from({ length: n }, (_, i) => f(i))
function page(list, q) {
  const { pageNum = 1, pageSize = 10 } = q
  return {
    records: list.slice((pageNum - 1) * pageSize, pageNum * pageSize),
    total: list.length,
    pageNum,
    pageSize,
  }
}
function filter(list, q, fields) {
  return list.filter((r) => fields.every((k) => q[k] == null || String(r[k]) === String(q[k])))
}
const yuan = (cents) => Number((cents / 100).toFixed(2))
const cents = (n) => Math.round(n * 100)
const mask = (name) => name[0] + '*' + (name.length > 2 ? name.at(-1) : '')
export function createDemo() {
  let seq = 300
  const departments = [
    '心血管内科',
    '呼吸内科',
    '骨科',
    '消化内科',
    '神经内科',
    '儿科',
    '眼科',
    '普外科',
    '检验科',
    '门诊药房',
    '收费处',
  ].map((deptName, i) => ({
    deptName,
    deptId: i + 1,
    deptCode: 'D' + pad(i + 1),
    deptType: i < 8 ? 1 : i - 6,
    leaderName: '周*',
    contactPhone: '138****2617',
    status: 1,
  }))
  const employees = ['周明远', '李清河', '陈牧', '苏云岚', '林可', '孙静', '何嘉诚', '郑晓光'].map(
    (name, i) => ({
      empId: i + 1,
      empNo: 'EMP' + pad(i + 1),
      userId: i + 100,
      fullName: mask(name),
      name,
      deptId: i + 1,
      gender: (i % 2) + 1,
      phone: '138****' + (9018 + i),
      title: '主治医师',
      status: 1,
    }),
  )
  const schedules = sample(40, (i) => {
    const d = employees[i % 8]
    return {
      scheduleId: i + 1,
      doctorId: d.empId,
      doctorName: d.name,
      deptName: departments[i % 8].deptName,
      deptId: d.deptId,
      workDate: date(Math.floor(i / 8)),
      timeSlot: (i % 3) + 1,
      remainingSlots: 15 - (i % 9),
      totalSlots: 20,
      regFee: i % 2 ? 15 : 25,
      status: 1,
    }
  })
  const patients = [
    '陈*辰',
    '李*华',
    '王*',
    '赵*芳',
    '刘*杰',
    '张*',
    '周*婷',
    '韩*',
    '郭*凯',
    '吴*',
    '黄*文',
    '宋*林',
    '江*',
    '谢*涵',
    '温*然',
    '郑*',
    '杜*斌',
    '高*',
  ].map((fullName, i) => ({
    patientId: 1001 + i,
    fullName,
    phone: '139****' + (8621 + i),
    idCard: '1304**********' + (2021 + i),
    insuranceType: i % 3 === 2 ? 0 : 1,
    gender: (i % 2) + 1,
    birthDate: '198' + (i % 10) + '-02-13',
    bound: i % 3 !== 1,
  }))
  const cards = patients.slice(0, 9).map(({ patientId }, i) => ({
    cardId: i + 1,
    patientId,
    cardNo: no('CARD', i + 1),
    balance: 520 - i * 35,
    issuedAt: date(-30) + ' 10:28:20',
    status: i === 6 ? 2 : 1,
  }))
  const txns = [
    {
      cardId: 1,
      txnNo: no('TXN', 1),
      txnType: 1,
      amount: 520,
      balanceAfter: 520,
      createdAt: cards[0].issuedAt,
    },
  ]
  const notices = ['门诊窗口节假日值班安排', '医保结算系统维护通知', '医疗卡自助服务指南'].map(
    (title, i) => ({
      noticeId: i + 1,
      title,
      status: 1,
      publishedAt: date(-i * 3) + ' 08:00:00',
      content: [
        '节假日期间，门诊一楼服务窗口正常开放。当天出诊信息请以预约挂号页面为准。',
        '医保结算系统将于本周六 23:00 至次日 01:00 进行例行维护，期间请留意窗口通知。',
        '医疗卡余额和近 90 天流水可在个人账户查看。需要办理充值、挂失或解挂时，请到收费窗口办理。',
      ][i],
    }),
  )
  const medicalItems = ['血常规', '心电图', '胸部 CT', '肝功能', '超声检查'].map((itemName, i) => ({
    itemId: i + 1,
    itemCode: 'ITEM' + pad(i + 1),
    itemName,
    category: (i % 2) + 1,
    unitPrice: [35, 50, 260, 85, 168][i],
    deptId: 9,
    status: 1,
    isReimbursable: 1,
    reimburseRatio: 0.8,
  }))
  const medicines = [
    '维生素 C 片',
    '氯化钠注射液',
    '布洛芬缓释胶囊',
    '复方甘草片',
    '氯雷他定片',
    '葡萄糖注射液',
  ].map((drugName, i) => ({
    drugId: i + 1,
    drugCode: 'DRUG' + pad(i + 1),
    drugName,
    category: '西药',
    spec: ['100片', '250ml', '20粒', '100片', '10片', '100ml'][i],
    unit: '盒',
    supplierName: '云康示例药业',
    purchasePrice: 6 + i,
    retailPrice: 12 + i * 3,
    stockQty: [6, 204, 36, 69, 85, 52][i],
    minStock: 10,
    maxStock: 200,
    expiryDate: date(i === 3 ? 15 : 280),
    isReimbursable: 1,
    reimburseRatio: 0.8,
    status: 1,
  }))
  const logs = [],
    records = [],
    exams = [],
    rxs = []
  const bills = [],
    orders = [],
    regs = []
  const initialTypes = [2, 1, 3, 2, 3, 1, 1, 2, 1, 3, 1, 2, 2, 1, 3, 1, 1, 2]
  function addReg(patient, slot, id, status, createdAt = now()) {
    const { doctorId, doctorName, deptId, deptName, workDate, scheduleId, timeSlot, regFee } = slot
    const r = {
      ...patient,
      doctorId,
      doctorName,
      deptId,
      deptName,
      workDate,
      scheduleId,
      timeSlot,
      regFee,
      regNo: no('REG', id),
      regId: id,
      status,
      queueNo: id,
      createdAt,
    }
    regs.unshift(r)
    return r
  }
  function addBill(r, bizType, bizId, itemName, totalAmount, createdAt = now()) {
    const { patientId, fullName, deptName, doctorName, regId } = r
    bills.unshift({
      bizType,
      bizId,
      itemName,
      totalAmount,
      createdAt,
      regId,
      patientId,
      fullName,
      deptName,
      doctorName,
      bizNo: no(['', 'REG', 'RX', 'EXAM'][bizType], bizId),
    })
  }
  for (let i = 17; i >= 0; i--) {
    const type = initialTypes[i],
      id = 50 + i,
      d = new Date(Date.now() - (80 + i * 154) * 1000)
    const createdAt = date(0, d) + ' ' + time(d)
    const reg = addReg(patients[i], schedules[i % 8], id, type === 1 ? 0 : 2, createdAt)
    const total = [128.6, 15, 260, 86.5, 168, 15][i] ?? (type === 1 ? reg.regFee : 35 + i * 3)
    const item = type === 1 ? '门诊挂号' : type === 2 ? '门诊处方' : medicalItems[i % 5].itemName
    addBill(reg, type, id, item, total, createdAt)
    if (type !== 1) {
      records.push({
        recordId: id,
        regId: id,
        isLocked: 1,
        chiefComplaint: '示例主诉',
        diagnosis: '示例诊断',
        treatmentPlan: '示例记录',
      })
      if (type === 2)
        rxs.push({
          rxId: id,
          recordId: id,
          rxNo: no('RX', id),
          status: 0,
          totalAmount: total,
          createdAt,
          items: [{ ...medicines[0], quantity: 1, unitPrice: total, dosageUsage: '演示用法' }],
        })
      else
        exams.push({
          examId: id,
          examNo: no('EXAM', id),
          itemName: item,
          quantity: 1,
          recordId: id,
          status: 0,
          totalAmount: total,
        })
    }
  }
  for (let i = 1; i < 6; i++) addReg(patients[i], schedules[0], 90 + i, 1)
  for (let i = 0; i < 22; i++) {
    const p = patients[i % 8],
      amount = [80, 25, 136.5, 26, 178][i % 5]
    orders.push({
      payId: 201 + i,
      payNo: no('PAY', 201 + i),
      patientId: p.patientId,
      patientName: p.fullName,
      bizType: [2, 1, 3][i % 3],
      totalAmount: amount,
      insuranceAmount: 0,
      personalAccountAmount: 0,
      selfPayAmount: amount,
      payMethod: (i % 4) + 2,
      status: i === 3 ? 2 : 1,
      paidAt: date(-Math.floor(i / 8)) + ' ' + time(new Date(Date.now() - i * 82000)),
      ...(i === 3 ? { refundAmount: amount, refundNo: no('REF', 203), refundedAt: now() } : {}),
    })
  }
  rxs.push({
    rxId: 201,
    rxNo: no('RX', 201),
    recordId: 50,
    patientId: 1001,
    fullName: '陈*辰',
    doctorName: '周明远',
    status: 1,
    totalAmount: 80,
    createdAt: now(),
    items: [{ ...medicines[1], quantity: 1, unitPrice: 80, dosageUsage: '演示用法' }],
  })
  orders[0].bizId = 201
  const alerts = sample(5, (i) => ({
    alertId: i + 1,
    payId: i + 201,
    riskType: (i % 4) + 1,
    riskScore: 82 - i * 4,
    auditStatus: 0,
    riskDetail: ['同日多笔异常结算', '就诊登记信息待核实', '同一检查项目重复开单', '24 小时内多次缴费'][
      i % 4
    ],
    createdAt: now(),
  }))
  function detail(regId) {
    const r = regs.find((v) => v.regId === regId),
      record = records.find((v) => v.regId === regId)
    ensure(record)
    return {
      record,
      regNo: r.regNo,
      deptName: r.deptName,
      doctorName: r.doctorName,
      maskedPatientName: r.fullName,
      exams: exams
        .filter((e) => e.recordId === record.recordId)
        .map((order) => ({ order, itemName: order.itemName })),
      prescriptions: rxs
        .filter((x) => x.recordId === record.recordId)
        .map((prescription) => ({ prescription, items: prescription.items })),
    }
  }
  function stock(drug, delta, changeType, remark) {
    ensure(drug.stockQty + delta >= 0, '库存不足')
    drug.stockQty += delta
    logs.unshift({
      drugId: drug.drugId,
      changeType,
      changeQty: delta,
      stockAfter: drug.stockQty,
      remark,
      createdAt: now(),
    })
  }
  function cardTxn(card, amount, txnType) {
    ensure(card && cents(card.balance) + cents(amount) >= 0, '医疗卡余额不足')
    card.balance = yuan(cents(card.balance) + cents(amount))
    txns.unshift({
      cardId: card.cardId,
      txnNo: no('TXN', ++seq),
      txnType,
      amount,
      balanceAfter: card.balance,
      createdAt: now(),
    })
  }
  const today = { paid: 1286050, count: 126, refund: 32800, refunds: 4 }
  function daily(day) {
    const i = Math.round((Date.parse(date()) - Date.parse(day)) / 86400000)
    const values =
      i === 0
        ? [today.paid, today.count, today.refund, today.refunds]
        : i < 0
          ? [0, 0, 0, 0]
          : [
              [1145200, 117, 41200, 6],
              [978650, 119, 25100, 2],
              [1203500, 102, 49600, 4],
              [834260, 89, 35500, 3],
              [946000, 105, 56100, 6],
              [701260, 78, 38900, 3],
            ][(i - 1) % 6]
    const [paid, count, refund, refundCount] = values
    return {
      date: day,
      summary: {
        payCount: count,
        paidAmount: yuan(paid),
        refundCount,
        refundAmount: yuan(refund),
        netIncome: yuan(paid - refund),
      },
    }
  }
  function dashboard(q) {
    const days = sample(
      1 + (Date.parse(q.endDate) - Date.parse(q.startDate)) / 86400000,
      (i) => daily(date(i, new Date(q.startDate + 'T12:00:00'))).summary,
    )
    const summary = {}
    for (const k of Object.keys(todaySummary())) summary[k] = yuan(days.reduce((s, d) => s + cents(d[k]), 0))
    function group(weights, f) {
      return weights.map((w, i) => ({
        summary: Object.fromEntries(
          Object.entries(summary).map(([k, v]) => [
            k,
            k.endsWith('Count') ? Math.round((v * w) / 100) : yuan(Math.round(v * w)),
          ]),
        ),
        code: i + 1,
        percentage: w,
        ...f?.(i),
      }))
    }
    return {
      summary,
      departments: group([40, 35, 25], (i) => ({ ...departments[i], visits: days.length * (55 - i * 10) })),
      cashiers: group([100], () => ({ cashierId: 1 })),
      bizTypes: group([28, 45, 27]),
      payMethods: group([22, 14, 42, 16, 6]),
    }
  }
  function todaySummary() {
    return daily(date()).summary
  }
  return function simulate(path, method, q, role) {
    const [, root, key, action] = path.split('/'),
      id = Number(key),
      read = method === 'GET',
      patient = role === 'PATIENT'
    if (root === 'reports') {
      if (key === 'cashier-daily') return daily(q.date)
      if (key === 'dashboard') return dashboard(q)
      if (key === 'forecast')
        return {
          forecast: sample(7, (i) => ({
            date: date(i + 1),
            netIncome: 12000 + i * 312,
            visits: 140 + i * 7,
          })),
          advice: { cardReady: 93, rechargeNeeded: 12, otherPayment: 35 },
        }
      const rows = orders
        .filter((r) => r.paidAt.slice(0, 10) >= q.startDate && r.paidAt.slice(0, 10) <= q.endDate)
        .map((r) =>
          [r.payNo, payType[r.bizType], r.totalAmount, r.status === 1 ? '已缴费' : '已退费', r.paidAt].join(
            ',',
          ),
        )
      return new Blob(['\ufeff缴费单号,类型,总额,状态,日期\r\n' + rows.join('\r\n')], { type: 'text/csv' })
    }
    if (root === 'billing') {
      if (patient) q.patientId = 1001
      if (read)
        return page(
          filter(key === 'pending' ? bills : orders, q, ['patientId', 'bizType', 'status', 'payNo']),
          q,
        )
      if (key === 'refund') {
        const order = orders.find((o) => o.payId === q.payId)
        ensure(order?.status === 1)
        const target =
          order.bizId &&
          [null, regs, rxs, exams][order.bizType].find(
            (b) => b[['', 'regId', 'rxId', 'examId'][order.bizType]] === order.bizId,
          )
        if (target) {
          ensure([1, 3].includes(target.status), '已执行的业务不能退费')
          target.status = order.bizType === 3 ? 3 : 4
          if (order.bizType === 2)
            for (const v of target.items)
              stock(
                medicines.find((m) => m.drugId === v.drugId),
                v.quantity,
                3,
                '处方退费',
              )
        }
        if (order.cardId)
          cardTxn(
            cards.find((c) => c.cardId === order.cardId),
            order.selfPayAmount,
            3,
          )
        Object.assign(order, {
          status: 2,
          refundNo: no('REF', ++seq),
          refundAmount: order.totalAmount,
          refundedAt: now(),
        })
        today.refund += cents(order.totalAmount)
        today.refunds++
        return order
      }
      const bill = bills.find((b) => b.bizType === q.bizType && b.bizId === q.bizId)
      ensure(bill && (!patient || bill.patientId === 1001))
      const { patientId, totalAmount, bizType, bizId } = bill
      const insurance = patients.find((p) => p.patientId === patientId)?.insuranceType
      const sum = cents(totalAmount)
      const covered =
        !insurance || q.forceSelfPay || bizType === 1 ? 0 : Math.round(sum * (insurance === 1 ? 0.6 : 0.42))
      const account =
        insurance === 1 && bizType !== 1 && !q.forceSelfPay ? Math.round((sum - covered) * 0.5) : 0
      const split = {
        patientId,
        totalAmount,
        insuranceAmount: yuan(covered),
        personalAccountAmount: yuan(account),
        selfPayAmount: yuan(sum - covered - account),
      }
      if (key === 'preview') return split
      ensure(key === 'settle')
      if (q.payMethod === 1) {
        const card = cards.find((c) => c.cardId === q.cardId && c.patientId === patientId && c.status === 1)
        ensure(card, '医疗卡不可用')
        cardTxn(card, -split.selfPayAmount, 2)
      }
      const target = [null, regs, rxs, exams][bizType].find(
        (b) => b[['', 'regId', 'rxId', 'examId'][bizType]] === bizId,
      )
      if (target)
        Object.assign(target, { status: 1, patientId, fullName: bill.fullName, doctorName: bill.doctorName })
      const order = {
        ...split,
        bizType,
        bizId,
        payId: ++seq,
        payNo: no('PAY', seq),
        patientName: bill.fullName,
        status: 1,
        paidAt: now(),
        payMethod: q.payMethod,
        cardId: q.cardId,
      }
      orders.unshift(order)
      bills.splice(bills.indexOf(bill), 1)
      if (!patient) {
        today.paid += sum
        today.count++
      }
      return order
    }
    if (root === 'cards') {
      if (key === 'me') {
        const card = cards.find((c) => c.patientId === 1001 && c.status !== 3)
        return { card, transactions: txns.filter((t) => t.cardId === card?.cardId) }
      }
      if (read) return page(filter(cards, q, ['cardNo', 'patientId']), q)
      if (!key) {
        ensure(
          patients.some((p) => p.patientId === +q.patientId),
          '患者不存在',
        )
        ensure(!cards.some((c) => c.patientId === +q.patientId && c.status !== 3), '患者已持卡')
        const card = {
          cardId: ++seq,
          patientId: +q.patientId,
          balance: 0,
          status: 1,
          cardNo: no('CARD', seq),
          issuedAt: now(),
        }
        cards.unshift(card)
        return card
      }
      const c = cards.find((r) => r.cardId === id)
      ensure(c && c.status !== 3)
      if (action === 'recharge') cardTxn(c, q.amount, 1)
      else if (action === 'cancel') {
        ensure(!orders.some((o) => o.cardId === id && o.status === 1), '该卡仍有可退费消费')
        const balance = c.balance
        c.status = 3
        cardTxn(c, -balance, 4)
        return balance
      } else c.status = action === 'loss' ? 2 : 1
      return c
    }
    if (root === 'patients') {
      const p = patients.find((p) => p.patientId === (key === 'me' ? 1001 : id))
      if (read && key) return p
      if (read)
        return page(
          filter(patients, q, ['patientId', 'phone', 'idCard']).filter(
            (p) => !q.fullName || p.fullName.includes(q.fullName[0]),
          ),
          q,
        )
      delete q.password
      delete q.username
      if (q.fullName) q.fullName = mask(q.fullName)
      if (q.phone) q.phone = q.phone.slice(0, 3) + '****' + q.phone.slice(-4)
      if (q.idCard) q.idCard = q.idCard.slice(0, 4) + '**********' + q.idCard.slice(-4)
      if (p) return Object.assign(p, action ? { bound: true } : q)
      patients.unshift({ ...q, patientId: 2000 + ++seq, bound: false })
      return patients[0].patientId
    }
    if (root === 'schedules')
      return filter(schedules, key === 'my' ? { doctorId: 1 } : { ...q, status: 1 }, [
        'workDate',
        'deptId',
        'doctorId',
        'status',
      ]).filter((r) => key === 'my' || r.remainingSlots)
    if (root === 'registrations') {
      if (read) {
        if (patient) q.patientId = 1001
        if (role === 'DOCTOR') q.doctorId = 1
        return page(filter(regs, q, ['regNo', 'status', 'workDate', 'patientId', 'doctorId']), q)
      }
      const r = regs.find((r) => r.regId === id)
      if (r) {
        const bill = bills.find((b) => b.bizType === 1 && b.bizId === id)
        const old = schedules.find((s) => s.scheduleId === r.scheduleId)
        if (action === 'reschedule') {
          const s = schedules.find((s) => s.scheduleId === q.targetScheduleId)
          ensure(s?.remainingSlots > 0)
          s.remainingSlots--
          for (const k of [
            'scheduleId',
            'doctorId',
            'doctorName',
            'deptName',
            'deptId',
            'workDate',
            'timeSlot',
            'regFee',
          ])
            r[k] = s[k]
          if (bill)
            Object.assign(bill, { totalAmount: r.regFee, deptName: r.deptName, doctorName: r.doctorName })
        } else {
          if (bill) bills.splice(bills.indexOf(bill), 1)
          r.status = action === 'no-show' ? 5 : r.status === 0 ? 4 : 3
        }
        old.remainingSlots++
        return
      }
      const p = patients.find((p) => p.patientId === (patient ? 1001 : +q.patientId)),
        s = schedules.find((s) => s.scheduleId === q.scheduleId)
      ensure(p, '找不到患者，请先完成建档')
      ensure(s?.remainingSlots > 0, '当前时段已满')
      ensure(
        !regs.some((v) => v.patientId === p.patientId && v.scheduleId === s.scheduleId && v.status < 2),
        '此患者已经预约当前时段',
      )
      s.remainingSlots--
      const reg = addReg(p, s, ++seq, 0)
      addBill(reg, 1, reg.regId, '门诊挂号', reg.regFee)
      return reg.regId
    }
    if (root === 'visits') {
      const r = regs.find((v) => v.regId === id)
      if (action === 'start' && r.status === 1) {
        r.status = 2
        records.push({ regId: id, recordId: ++seq, isLocked: 0 })
      }
      if (action === 'detail') return detail(id)
      const record = records.find((v) => v.regId === id)
      ensure(record && !record.isLocked)
      if (action === 'record') Object.assign(record, q)
      if (action === 'finish') record.isLocked = 1
      return record
    }
    if (root === 'exam-orders') {
      if (id) {
        const e = exams.find((e) => e.examId === id)
        Object.assign(e, q, { status: 2 })
        return
      }
      const reg = regs.find((v) => v.regId === records.find((r) => r.recordId === q.recordId).regId)
      for (const row of q.items) {
        const item = medicalItems.find((i) => i.itemId === row.itemId),
          examId = ++seq
        const total = yuan(cents(item.unitPrice) * row.quantity)
        exams.push({
          ...row,
          recordId: q.recordId,
          itemName: item.itemName,
          examId,
          examNo: no('EXAM', examId),
          status: 0,
          totalAmount: total,
        })
        addBill(reg, 3, examId, item.itemName, total)
      }
      return
    }
    if (root === 'prescriptions') {
      const old = rxs.find((r) => r.rxId === id)
      if (action === 'void') {
        ensure(old?.status === 0)
        old.status = 4
        for (const v of old.items)
          stock(
            medicines.find((m) => m.drugId === v.drugId),
            v.quantity,
            3,
            '作废',
          )
        const i = bills.findIndex((b) => b.bizType === 2 && b.bizId === id)
        if (i >= 0) bills.splice(i, 1)
        return
      }
      const recordId = old?.recordId || q.recordId
      const reg = regs.find((v) => v.regId === records.find((r) => r.recordId === recordId).regId)
      const items = q.items.map((v) => {
        const drug = medicines.find((m) => m.drugId === v.drugId)
        ensure(drug.stockQty >= v.quantity, '库存不足')
        return { ...v, drugName: drug.drugName, spec: drug.spec, unitPrice: drug.retailPrice }
      })
      for (const v of items)
        stock(
          medicines.find((m) => m.drugId === v.drugId),
          -v.quantity,
          2,
          '处方扣减',
        )
      const total = yuan(items.reduce((s, i) => s + cents(i.unitPrice) * i.quantity, 0)),
        rxId = ++seq
      rxs.push({
        rxId,
        recordId,
        rxNo: no('RX', rxId),
        items,
        totalAmount: total,
        createdAt: now(),
        status: 0,
      })
      addBill(reg, 2, rxId, items.map((i) => i.drugName).join('、'), total)
      return
    }
    if (root === 'pharmacy') {
      if (read)
        return page(
          rxs.filter((r) => r.status === 1 && (!q.keyword || (r.rxNo + r.fullName).includes(q.keyword))),
          q,
        )
      const r = rxs.find((r) => r.rxId === id)
      ensure(r.status === 1)
      r.status = action === 'dispense' ? 2 : 3
      return
    }
    if (root === 'medicines') {
      if (key === 'warnings')
        return {
          lowStock: medicines.filter((m) => m.stockQty < m.minStock),
          highStock: medicines.filter((m) => m.stockQty > m.maxStock),
          expiring: medicines.filter((m) => m.expiryDate < date(90)),
        }
      if (action === 'stock-logs')
        return page(
          logs.filter((l) => l.drugId === id),
          q,
        )
      if (read)
        return page(
          filter(medicines, q, ['status']).filter((m) => !q.drugName || m.drugName.includes(q.drugName)),
          q,
        )
      if (!id) {
        medicines.unshift({ ...q, drugId: ++seq })
        return seq
      }
      const drug = medicines.find((m) => m.drugId === id)
      if (action)
        stock(
          drug,
          action === 'inbound' ? q.quantity : q.targetStockQty - drug.stockQty,
          action === 'inbound' ? 1 : 4,
          q.remark,
        )
      Object.assign(drug, q)
      return
    }
    if (root === 'audit') {
      if (!action) return page(filter(alerts, q, ['riskType', 'auditStatus']), q)
      const alert = alerts.find((a) => a.alertId === +action)
      if (!read) {
        Object.assign(alert, q)
        return
      }
      const billing = orders.find((o) => o.payId === alert.payId)
      return {
        alert,
        billing: { ...billing, recent24hPayCount: 6 },
        consult: { maskedPatientName: billing.patientName, deptName: '心血管内科' },
      }
    }
    if (root === 'notices') return notices.filter((n) => n.status === 1)
    if (root === 'departments') return departments.filter((d) => d.status === 1)
    if (root === 'medical-items') return medicalItems.filter((d) => d.status === 1)
    if (root === 'admin') {
      const [rows, k] = {
        employees: [employees, 'empId'],
        users: [employees, 'userId'],
        notices: [notices, 'noticeId'],
        departments: [departments, 'deptId'],
        'medical-items': [medicalItems, 'itemId'],
        schedules: [schedules, 'scheduleId'],
      }[key]
      if (read)
        return page(
          rows.filter((r) => !q.keyword || (r.fullName + r.empNo).includes(q.keyword)),
          q,
        )
      if (action) {
        const item = rows.find((r) => r[k] === +action)
        ensure(item, '编号不存在')
        if (method === 'DELETE') {
          rows.splice(rows.indexOf(item), 1)
          return
        }
        if (key === 'notices' && q.status === 1) q.publishedAt = now()
        if (key === 'users' && q.status != null) {
          item.accountStatus = q.status
          return
        }
        if (key === 'schedules' && q.totalSlots != null) {
          const booked = item.totalSlots - item.remainingSlots
          ensure(q.totalSlots >= booked, '总号源不能低于已预约数')
          item.remainingSlots = q.totalSlots - booked
        }
        Object.assign(item, q)
        return
      }
      delete q.password
      if (key === 'employees') {
        q.userId = ++seq
        q.fullName = mask(q.fullName)
        q.phone = q.phone.slice(0, 3) + '****' + q.phone.slice(-4)
      }
      if (key === 'schedules') {
        const doc = employees.find((e) => e.empId === q.doctorId)
        ensure(doc, '找不到该员工')
        q.doctorName = doc.name || doc.fullName
        q.deptName = departments.find((d) => d.deptId === q.deptId).deptName
        q.remainingSlots = q.totalSlots
      }
      rows.unshift({ [k]: ++seq, status: key === 'notices' ? 0 : 1, ...q })
      return seq
    }
    throw Error('此操作仅在连接后端时可用')
  }
}
export const simulate = createDemo()

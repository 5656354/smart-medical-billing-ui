import {
  LayoutDashboard,
  CalendarPlus,
  Contact,
  Wallet,
  ScrollText,
  CreditCard,
  ChartNoAxesCombined,
  Megaphone,
  Stethoscope,
  Pill,
  PackageOpen,
  ShieldAlert,
  Building2,
  Users,
  ClipboardList,
  CalendarDays,
  BadgePlus,
  UserRoundPlus,
  ReceiptText,
  CircleDollarSign,
  CalendarCheck,
  ClipboardPlus,
  FileClock,
  FileChartColumn,
  IdCard,
  Hospital,
} from 'lucide-vue-next'

export const workspaces = {
  CASHIER: '门诊收费',
  PATIENT: '患者服务',
  DOCTOR: '门诊诊疗',
  PHARMACIST: '药房管理',
  ADMIN: '运营管理',
}
const pages = {
  home: ['工作台', LayoutDashboard],
  patients: ['患者档案', Contact],
  profile: ['个人档案', Contact],
  registrations: ['挂号管理', CalendarPlus],
  pending: ['门诊收费', Wallet],
  orders: ['收退费记录', ScrollText],
  cards: ['医疗卡管理', CreditCard],
  reports: ['日结报表', ChartNoAxesCombined],
  notices: ['通知公告', Megaphone],
  medicines: ['药品目录', Pill],
  pharmacy: ['审方发药', PackageOpen],
  warnings: ['库存预警', ShieldAlert],
  schedules: ['排班管理', CalendarDays],
  audit: ['医保审核', ShieldAlert],
  employees: ['员工管理', Users],
  departments: ['科室管理', Building2],
  items: ['医疗项目', ClipboardList],
}
const menus = {
  CASHIER: [
    ['门诊业务', 'patients', 'registrations', 'pending', 'orders', 'cards'],
    ['统计与信息', 'reports', 'notices'],
  ],
  PATIENT: [
    ['就诊服务', 'registrations', 'pending', 'orders', 'cards'],
    ['个人中心', 'profile', 'notices'],
  ],
  DOCTOR: [['诊疗服务', 'registrations', 'schedules', 'medicines', 'notices']],
  PHARMACIST: [['药房业务', 'pharmacy', 'medicines', 'warnings', 'notices']],
  ADMIN: [
    ['医院运营', 'reports', 'audit', 'registrations', 'schedules'],
    ['基础管理', 'employees', 'departments', 'items', 'notices'],
  ],
}
const rename = {
  PATIENT: { registrations: '预约挂号', pending: '自助缴费', orders: '缴费记录', cards: '我的医疗卡' },
  DOCTOR: { registrations: '门诊接诊', schedules: '我的排班' },
  PHARMACIST: { medicines: '药品管理' },
  ADMIN: { reports: '运营报表', notices: '公告管理' },
}
export function nav(role) {
  return [['', 'home'], ...menus[role]].flatMap(([heading, ...keys]) =>
    keys.map((key, index) => ({
      key,
      label: rename[role]?.[key] || pages[key][0],
      icon: pages[key][1],
      heading: !index ? heading : '',
    })),
  )
}
export const quick = {
  CASHIER: [
    ['窗口挂号', CalendarPlus, 'registrations', 'new'],
    ['患者建档', UserRoundPlus, 'patients', 'new'],
    ['医疗卡', CreditCard, 'cards'],
    ['办理退费', ReceiptText, 'orders', 'refund'],
  ],
  PATIENT: [
    ['预约挂号', CalendarCheck, 'registrations', 'new'],
    ['在线缴费', Wallet, 'pending'],
    ['缴费记录', FileClock, 'orders'],
    ['医疗卡', IdCard, 'cards'],
  ],
  DOCTOR: [
    ['接诊队列', Stethoscope, 'registrations'],
    ['我的排班', CalendarCheck, 'schedules'],
    ['药品目录', Pill, 'medicines'],
    ['已接诊', FileClock, 'registrations', 'visited'],
  ],
  PHARMACIST: [
    ['审方发药', ClipboardPlus, 'pharmacy'],
    ['药品管理', Pill, 'medicines'],
    ['新增药品', BadgePlus, 'medicines', 'new'],
    ['库存预警', ShieldAlert, 'warnings'],
  ],
  ADMIN: [
    ['运营报表', FileChartColumn, 'reports'],
    ['新增排班', CalendarPlus, 'schedules', 'new'],
    ['医保审核', CircleDollarSign, 'audit'],
    ['科室管理', Hospital, 'departments'],
  ],
}

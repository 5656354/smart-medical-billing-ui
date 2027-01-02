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
  FINANCE: '财务管理',
}
const pages = {
  accounts: ['用户与权限', Users],
  activity: ['操作日志', FileClock],
  finance: ['财务对账', FileChartColumn],
  handover: ['交班缴款', ReceiptText],
  exchange: ['接口与补偿', ShieldAlert],
  advances: ['预收款明细', Wallet],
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
  FINANCE: [
    ['财务业务', 'finance', 'reports', 'advances', 'exchange'],
    ['信息', 'notices'],
  ],
  CASHIER: [
    ['门诊业务', 'patients', 'registrations', 'pending', 'orders', 'cards'],
    ['财务与信息', 'advances', 'handover', 'reports', 'notices'],
  ],
  PATIENT: [
    ['就诊服务', 'registrations', 'pending', 'orders', 'cards'],
    ['个人中心', 'advances', 'profile', 'notices'],
  ],
  DOCTOR: [['诊疗服务', 'registrations', 'schedules', 'medicines', 'notices']],
  PHARMACIST: [['药房业务', 'pharmacy', 'medicines', 'warnings', 'notices']],
  ADMIN: [
    ['医院运营', 'reports', 'audit', 'registrations', 'schedules'],
    ['财务与集成', 'finance', 'advances', 'exchange'],
    ['基础管理', 'employees', 'departments', 'items', 'notices', 'accounts', 'activity'],
  ],
}
const rename = {
  FINANCE: { reports: '运营报表' },
  PATIENT: { registrations: '预约挂号', pending: '自助缴费', orders: '缴费记录', cards: '我的医疗卡' },
  DOCTOR: { registrations: '门诊接诊', schedules: '我的排班' },
  PHARMACIST: { medicines: '药品管理' },
  ADMIN: { reports: '运营报表', notices: '公告管理' },
}
export function nav(role, sample = false) {
  return [
    ['', 'home'],
    ...menus[role].map(([head, ...keys]) => [
      head,
      ...keys.filter(
        (k) =>
          !sample || !['finance', 'advances', 'exchange', 'accounts', 'activity', 'handover'].includes(k),
      ),
    ]),
  ].flatMap(([heading, ...keys]) =>
    keys.map((key, index) => ({
      key,
      label: rename[role]?.[key] || pages[key][0],
      icon: pages[key][1],
      heading: !index ? heading : '',
    })),
  )
}
export const quick = {
  FINANCE: [
    ['财务对账', FileChartColumn, 'finance'],
    ['运营报表', ChartNoAxesCombined, 'reports'],
    ['预收款明细', ReceiptText, 'advances'],
    ['接口补偿', ShieldAlert, 'exchange'],
  ],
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

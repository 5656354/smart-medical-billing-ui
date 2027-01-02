import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import Modal from './components/Modal.vue'
import FormModal from './components/FormModal.vue'
import Fields from './components/Fields.vue'
import Grid from './components/Grid.vue'
import { user, role } from './api'
import { nav } from './nav'
import './style.css'
import './mobile.css'

const routes = {
  accounts: () => import('./views/Access.vue'),
  activity: () => import('./views/Access.vue'),
  finance: () => import('./views/Finance.vue'),
  handover: () => import('./views/Finance.vue'),
  exchange: () => import('./views/Exchange.vue'),
  advances: () => import('./views/Advances.vue'),
  home: () => import('./views/Home.vue'),
  patients: () => import('./views/Patients.vue'),
  profile: () => import('./views/Patients.vue'),
  registrations: () => import('./views/Registrations.vue'),
  pending: () => import('./views/Billing.vue'),
  orders: () => import('./views/Billing.vue'),
  cards: () => import('./views/Cards.vue'),
  notices: () => import('./views/Notices.vue'),
  reports: () => import('./views/Reports.vue'),
  schedules: () => import('./views/Schedules.vue'),
  pharmacy: () => import('./views/Pharmacy.vue'),
  medicines: () => import('./views/Pharmacy.vue'),
  warnings: () => import('./views/Pharmacy.vue'),
  employees: () => import('./views/Settings.vue'),
  departments: () => import('./views/Settings.vue'),
  items: () => import('./views/Settings.vue'),
  audit: () => import('./views/Audit.vue'),
}
const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    ...Object.entries(routes).map(([name, component]) => ({ name, path: '/' + name, component })),
    { name: 'login', path: '/login', component: () => import('./views/Login.vue') },
    { path: '/:catchAll(.*)*', redirect: '/home' },
  ],
  scrollBehavior: () => ({ top: 0 }),
})
router.beforeEach((to) => {
  if (!user.value) return to.name === 'login' || '/login'

  if (!nav(role.value, user.value.sample).some((item) => item.key === to.name)) return '/home'
})
createApp(App)
  .use(router)
  .component('Modal', Modal)
  .component('FormModal', FormModal)
  .component('Fields', Fields)
  .component('Grid', Grid)
  .mount('#app')

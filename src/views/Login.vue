<script setup>
import { ref } from 'vue'
import { UserRound, LockKeyhole, Eye, EyeOff, ArrowRight, MonitorPlay } from 'lucide-vue-next'
import { canDemo, post, switchUser, demo } from '../api'
import { useForm, patientForm, account } from '../forms'
const { open, form } = useForm()
const username = ref(''),
  password = ref(''),
  visible = ref(false),
  busy = ref(false),
  error = ref('')
async function login() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    const data = await post('/auth/login', { username: username.value, password: password.value })
    if (!data?.token) throw Error('服务未返回登录凭证')
    switchUser(data)
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
function register() {
  open(
    '患者注册',
    [...patientForm, ...account],
    async (values) => {
      await post('/patients/register', values)
      username.value = values.username
      password.value = ''
    },
    { success: '注册成功，请使用新账号登录', ok: '确认注册' },
  )
}
</script>
<template>
  <div class="login-page">
    <div class="login-box">
      <div class="login-art">
        <div class="brand">
          <img src="/logo.svg" alt="" />
          云康医疗
        </div>
        <h1>智慧医疗收费平台</h1>
        <p>挂号、诊疗与收费，一站办理</p>
        <img class="hospital" src="/hospital.png" alt="" />
      </div>
      <form class="login-form" @submit.prevent="login">
        <h1>欢迎登录</h1>
        <p>使用员工或患者账号登录</p>
        <label>
          账号
          <div>
            <UserRound />
            <input
              required
              v-model.trim="username"
              autocomplete="username"
              maxlength="50"
              placeholder="请输入账号"
            />
          </div>
        </label>
        <label>
          密码
          <div>
            <LockKeyhole />
            <input
              v-model="password"
              autocomplete="current-password"
              required
              :type="visible ? 'text' : 'password'"
              placeholder="请输入密码"
            />
            <button type="button" :aria-label="visible ? '隐藏密码' : '显示密码'" @click="visible = !visible">
              <EyeOff v-if="visible" />
              <Eye v-else />
            </button>
          </div>
        </label>
        <div v-if="error" class="error" role="alert">{{ error }}</div>
        <button class="btn primary" :disabled="busy">
          {{ busy ? '登录中…' : '登录系统' }}
          <ArrowRight />
        </button>
        <div class="between">
          <button class="link" type="button" @click="register">患者注册</button>
          <button v-if="canDemo" class="link" type="button" @click="demo()">
            <MonitorPlay />
            进入演示
          </button>
        </div>
      </form>
    </div>
    <FormModal v-if="form" :config="form" @close="form = null" />
  </div>
</template>

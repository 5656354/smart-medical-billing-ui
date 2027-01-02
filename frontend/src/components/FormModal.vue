<script setup>
import { ref, reactive } from 'vue'
import { notify } from '../api'
import { query } from '../format'
const props = defineProps({ config: Object })
const emit = defineEmits(['close', 'done'])
const c = props.config
const values = reactive(Object.fromEntries(c.fields.map((f) => [f.key, c.initial?.[f.key] ?? undefined])))
const error = ref(''),
  busy = ref(false)
async function submit() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    for (const f of c.fields) {
      if (typeof values[f.key] === 'string' && f.type !== 'password') values[f.key] = values[f.key].trim()
      if (!f.optional && values[f.key] === '') throw Error('请填写' + f.label)
    }
    const result = await c.submit(query(values))
    if (c.success !== false)
      notify(typeof c.success === 'function' ? c.success(result) : c.success || '操作成功')
    emit('done', result)
    emit('close')
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <Modal :title="c.title" :wide="c.fields.length > 6" :busy="busy" @close="emit('close')">
    <form @submit.prevent="submit">
      <p v-if="c.text" class="hint pre">{{ c.text }}</p>
      <Fields :fields="c.fields" :values="values" />
      <p v-if="error" role="alert" class="error">{{ error }}</p>
      <div class="actions">
        <button type="button" class="btn" :disabled="busy" @click="emit('close')">取消</button>
        <button :class="['btn', c.danger ? 'danger' : 'primary']" :disabled="busy">
          {{ busy ? '提交中…' : c.ok || '确认提交' }}
        </button>
      </div>
    </form>
  </Modal>
</template>

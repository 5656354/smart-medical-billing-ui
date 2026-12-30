<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { X } from 'lucide-vue-next'
const props = defineProps({ title: String, wide: Boolean, busy: Boolean })
const emit = defineEmits(['close'])
const panel = ref()
onMounted(() => panel.value.showModal())
onBeforeUnmount(() => panel.value.close())
function dismiss() {
  if (!props.busy) emit('close')
}
</script>
<template>
  <dialog ref="panel" :class="{ wide }" :aria-label="title" @cancel.prevent="dismiss" @click.stop>
    <div class="modal-head">
      <h2>{{ title }}</h2>
      <button type="button" aria-label="关闭" class="icon" :disabled="busy" @click="dismiss"><X /></button>
    </div>
    <div class="modal-body"><slot /></div>
  </dialog>
</template>

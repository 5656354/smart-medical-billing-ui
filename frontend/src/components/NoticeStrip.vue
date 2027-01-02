<script setup>
import { ref, watch, onUnmounted } from 'vue'
import { Megaphone, ChevronLeft, ChevronRight } from 'lucide-vue-next'
const props = defineProps({ items: Array })
const index = ref(0),
  paused = ref(false)
watch(
  () => props.items,
  () => (index.value = 0),
)
function move(n) {
  const len = props.items.length
  if (len) index.value = (index.value + n + len) % len
}
const timer = setInterval(() => {
  if (!paused.value) move(1)
}, 6500)
onUnmounted(() => clearInterval(timer))
</script>
<template>
  <div
    v-if="items?.length"
    class="notice-strip"
    @mouseenter="paused = true"
    @mouseleave="paused = false"
    @focusin="paused = true"
    @focusout="paused = false"
  >
    <Megaphone />
    <RouterLink :to="{ path: '/notices', query: { id: items[index]?.noticeId } }">
      {{ items[index]?.title }}
    </RouterLink>
    <template v-if="items.length > 1">
      <small>{{ index + 1 }} / {{ items.length }}</small>
      <button class="icon" aria-label="上一条公告" @click="move(-1)"><ChevronLeft /></button>
      <button class="icon" aria-label="下一条公告" @click="move(1)"><ChevronRight /></button>
    </template>
  </div>
</template>
<style scoped>
.notice-strip {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #e8f6f4;
  color: #036b67;
  border: 1px solid #cdeae7;
  border-radius: 13px;
  padding: 10px 17px;
  min-height: 48px;
}
.notice-strip a {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-weight: 600;
}
</style>

<script setup>
import { ref, computed, watch } from 'vue'
import { ChevronLeft, ChevronRight, Inbox, RefreshCw } from 'lucide-vue-next'
import { get, useLoad } from '../api'
const props = defineProps({
  source: [String, Function, Array],
  columns: Array,
  params: Object,
  size: { default: 10 },
  empty: { default: '暂无相关记录' },
  compact: Boolean,
})
const emit = defineEmits(['loaded'])
const page = ref(1)
const { data, loading, error, load } = useLoad(async () => {
  const q = { ...props.params, pageNum: page.value, pageSize: props.size }
  const result =
    typeof props.source === 'string'
      ? await get(props.source, q)
      : typeof props.source === 'function'
        ? await props.source(q)
        : props.source
  return Array.isArray(result)
    ? { records: result.slice((q.pageNum - 1) * props.size, q.pageNum * props.size), total: result.length }
    : result
})
const pages = computed(() => Math.max(Math.ceil((data.value?.total || 0) / props.size), 1))
watch(data, (v) => {
  if (page.value > pages.value) change(pages.value)
  else emit('loaded', v)
})
function change(n) {
  page.value = n
  load()
}
watch(
  () => [props.source, props.params],
  () => change(1),
  { immediate: true, deep: true },
)
defineExpose({ reload: load, first: () => change(1) })
</script>
<template>
  <div v-if="error" class="empty">
    <span>{{ error }}</span>
    <button class="btn" @click="load()">
      <RefreshCw />
      重新加载
    </button>
  </div>
  <div v-else-if="!data" class="empty">正在加载…</div>
  <div v-else-if="!data.records.length" class="empty">
    <Inbox />
    {{ empty }}
  </div>
  <template v-else>
    <div class="table-wrap" :class="{ loading, responsive: !compact || columns.length < 6 }">
      <table>
        <thead>
          <tr>
            <th v-for="[k, label] in columns" :key="k">{{ label }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(r, i) in data.records" :key="i">
            <td
              v-for="[k, label, fmt] in columns"
              :key="k"
              :data-label="label"
              :class="{ 'actions-cell': k === 'action' }"
            >
              <slot :name="k" :row="r" :index="i">{{ (fmt ? fmt(r[k], r) : r[k]) ?? '—' }}</slot>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="!compact" class="pager">
      <span>共 {{ data.total }} 条</span>
      <button aria-label="上一页" class="btn" :disabled="page <= 1 || loading" @click="change(page - 1)">
        <ChevronLeft />
      </button>
      <span>{{ page }} / {{ pages }}</span>
      <button aria-label="下一页" class="btn" :disabled="page >= pages || loading" @click="change(page + 1)">
        <ChevronRight />
      </button>
    </div>
  </template>
</template>

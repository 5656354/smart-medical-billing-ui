<script setup>
import { ref, onMounted } from 'vue'
import { paper } from '../paper'
import { Printer } from 'lucide-vue-next'
const frame = ref()
const value = paper.value
onMounted(() => {
  const doc = frame.value.contentDocument
  function el(tag, body, parent = doc.body) {
    const n = doc.createElement(tag)
    n.textContent = body ?? '—'
    parent.appendChild(n)
    return n
  }
  doc.title = value.title
  el(
    'style',
    'body{margin:30px;color:#16364b;font:14px/1.65 "Microsoft YaHei",sans-serif}h1{font-size:22px}small{color:#21766e}table{width:100%;border-collapse:collapse;margin:18px 0}td,th{border:1px solid #ccdade;text-align:left;padding:7px 10px;overflow-wrap:anywhere}th{background:#edf6f6}tr{break-inside:avoid}@page{margin:14mm}@media print{body{margin:0}}',
    doc.head,
  )
  el('small', '云康医疗    /    智慧医疗收费平台')
  el('h1', value.title)
  el('p', value.caption)
  const table = el('table', '')
  const cols = el('tr', '', el('thead', '', table))
  for (const c of value.columns) el('th', c, cols)
  const b = el('tbody', '', table)
  for (const row of value.rows) {
    const tr = el('tr', '', b)
    for (const cell of row) el('td', cell, tr)
  }
  el('small', '生成时间　' + value.time)
})
</script>
<template>
  <Modal title="打印预览" wide @close="paper = null">
    <iframe
      ref="frame"
      title="凭证与报表预览"
      style="width: 100%; height: 52vh; border: 1px solid #dae4eb; border-radius: 10px"
    ></iframe>
    <div class="actions">
      <button class="btn" @click="paper = null">关闭</button>
      <button class="btn primary" @click="frame.contentWindow.print()">
        <Printer />
        打印 / 另存为 PDF
      </button>
    </div>
  </Modal>
</template>

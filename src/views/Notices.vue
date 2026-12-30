<script setup>
import { ref } from 'vue'
import { Plus, Megaphone } from 'lucide-vue-next'
import { role, get, post, put, request, useLoad } from '../api'
import { field, area, useForm } from '../forms'
const { form, open, confirm } = useForm()
const admin = role.value === 'ADMIN',
  grid = ref(),
  selected = ref()
const { load, data, error } = useLoad(() => get('/notices'), [])
if (!admin) load()
function edit(r) {
  open(
    r ? '编辑公告' : '新增公告',
    [field('title', '公告标题', { maxlength: 120, wide: true }), area('content', '公告内容', 16000)],
    (v) => (r ? put('/admin/notices/' + r.noticeId, v) : post('/admin/notices', v)),
    { initial: r },
  )
}
function remove(r) {
  confirm('删除公告', r.title, () => request('/admin/notices/' + r.noticeId, 'DELETE'), true)
}
function toggle(r) {
  confirm(r.status === 1 ? '下架公告' : '发布公告', r.title, () =>
    put('/admin/notices/' + r.noticeId + '/status', { status: r.status === 1 ? 2 : 1 }),
  )
}
</script>
<template>
  <div class="page">
    <div class="between">
      <h1>{{ admin ? '公告管理' : '通知公告' }}</h1>
      <button v-if="admin" class="btn primary" @click="edit()">
        <Plus />
        新增公告
      </button>
    </div>
    <section class="card" v-if="admin">
      <Grid
        ref="grid"
        source="/admin/notices"
        :columns="[
          ['title', '标题'],
          ['status', '发布状态', (v) => ['草稿', '已发布', '已下架'][v]],
          ['publishedAt', '发布时间'],
          ['action', '操作'],
        ]"
      >
        <template #title="{ row: r }">
          <button class="link" @click="selected = r">{{ r.title }}</button>
        </template>
        <template #action="{ row: r }">
          <button class="link" @click="edit(r)">编辑</button>
          <button class="link" @click="toggle(r)">{{ r.status === 1 ? '下架' : '发布' }}</button>
          <button class="link red" @click="remove(r)">删除</button>
        </template>
      </Grid>
    </section>
    <template v-else>
      <div v-if="!data.length" class="card empty">{{ error || '暂无公告' }}</div>
      <article class="card pad" v-for="n in data" :key="n.noticeId">
        <h2>
          <Megaphone />
          {{ n.title }}
        </h2>
        <p>{{ n.content }}</p>
        <small>{{ n.publishedAt }}</small>
      </article>
    </template>
    <Modal v-if="selected" :title="selected.title" @close="selected = null">
      <article>{{ selected.content }}</article>
    </Modal>
    <FormModal v-if="form" :config="form" @close="form = null" @done="grid.first()" />
  </div>
</template>

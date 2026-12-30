<script setup>
defineProps({ fields: Array, values: Object })
</script>
<template>
  <div class="form-grid">
    <label
      v-for="f in fields"
      :key="f.key"
      :class="{ span: f.wide || f.type === 'textarea' || fields.length === 1 }"
    >
      <span>
        {{ f.label }}
        <i v-if="!f.optional">*</i>
      </span>
      <select v-if="f.choices" v-model="values[f.key]" :required="!f.optional">
        <option :value="undefined" :disabled="!f.optional">请选择</option>
        <option v-for="o in f.choices" :key="o.value" :value="o.value">{{ o.label }}</option>
      </select>
      <textarea
        v-else-if="f.type === 'textarea'"
        v-model="values[f.key]"
        :required="!f.optional"
        :maxlength="f.maxlength"
        :placeholder="f.hint"
        rows="4"
      ></textarea>
      <input
        v-else
        v-model="values[f.key]"
        :type="f.type || 'text'"
        :required="!f.optional"
        :pattern="f.pattern"
        :min="f.min"
        :max="f.max"
        :maxlength="f.maxlength"
        :minlength="f.minlength"
        :step="f.step"
        :placeholder="f.hint || '请输入' + f.label"
        :autocomplete="f.type === 'password' ? 'new-password' : 'off'"
      />
    </label>
  </div>
</template>

<script setup lang="ts">
import { Construction } from '@lucide/vue'

defineProps<{
  title: string
  area: 'user' | 'enterprise' | 'admin'
}>()
</script>

<template>
  <section class="module-placeholder" :data-area="area">
    <div class="module-placeholder__icon">
      <Construction :size="26" />
    </div>
    <p class="eyebrow">
      {{ area.toUpperCase() }}
    </p>
    <h1>{{ title }}</h1>
    <el-tag effect="plain" type="info">
      暂未开放
    </el-tag>
  </section>
</template>

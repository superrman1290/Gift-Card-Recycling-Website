<script setup lang="ts">
import { ArrowLeft } from '@lucide/vue'
</script>

<template>
  <main class="not-found">
    <span>404</span>
    <h1>页面不存在</h1>
    <RouterLink to="/">
      <ArrowLeft :size="18" />返回首页
    </RouterLink>
  </main>
</template>

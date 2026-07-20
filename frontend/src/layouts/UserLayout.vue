<script setup lang="ts">
import { ArrowLeft, CircleUserRound } from '@lucide/vue'
</script>

<template>
  <div class="user-shell">
    <header class="user-header">
      <RouterLink class="brand brand--compact" to="/">
        <span class="brand-mark">收</span>
        <span>收卡网</span>
      </RouterLink>
      <div class="user-header__area">
        <CircleUserRound :size="18" />个人中心
      </div>
      <el-tooltip content="返回首页" placement="bottom">
        <RouterLink class="icon-link" to="/" aria-label="返回首页">
          <ArrowLeft :size="19" />
        </RouterLink>
      </el-tooltip>
    </header>
    <main class="content-frame">
      <RouterView />
    </main>
  </div>
</template>

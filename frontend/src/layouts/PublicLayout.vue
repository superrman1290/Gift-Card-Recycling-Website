<script setup lang="ts">
import { Building2, CircleUserRound, LayoutDashboard } from '@lucide/vue'
</script>

<template>
  <div class="public-shell">
    <header class="public-header">
      <RouterLink class="brand" to="/" aria-label="收卡网首页">
        <span class="brand-mark">收</span>
        <span>收卡网</span>
      </RouterLink>
      <nav class="public-nav" aria-label="主要导航">
        <RouterLink to="/user">
          <CircleUserRound :size="18" />个人中心
        </RouterLink>
        <RouterLink to="/enterprise">
          <Building2 :size="18" />企业工作台
        </RouterLink>
        <RouterLink to="/admin">
          <LayoutDashboard :size="18" />运营后台
        </RouterLink>
      </nav>
    </header>
    <main class="public-main">
      <RouterView />
    </main>
    <footer class="public-footer">
      <span>收卡网</span>
      <span>礼品卡回收转让平台</span>
    </footer>
  </div>
</template>

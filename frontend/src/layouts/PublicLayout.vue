<script setup lang="ts">
import { ref } from 'vue'
import { Building2, CircleUserRound, LayoutDashboard, Menu, X } from '@lucide/vue'

const menuOpen = ref(false)
</script>

<template>
  <div class="public-shell">
    <header class="public-header">
      <RouterLink class="brand" to="/" aria-label="收卡网首页">
        <span class="brand-mark">收</span>
        <span>收卡网</span>
      </RouterLink>
      <button
        class="mobile-menu-button"
        type="button"
        :aria-expanded="menuOpen"
        aria-controls="public-navigation"
        aria-label="切换导航菜单"
        @click="menuOpen = !menuOpen"
      >
        <X v-if="menuOpen" :size="21" />
        <Menu v-else :size="21" />
      </button>
      <nav
        id="public-navigation"
        class="public-nav"
        :class="{ 'public-nav--open': menuOpen }"
        aria-label="主要导航"
        @click="menuOpen = false"
      >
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

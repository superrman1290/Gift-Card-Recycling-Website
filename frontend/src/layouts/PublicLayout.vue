<script setup lang="ts">
import { ref } from 'vue'
import {
  Building2,
  CircleUserRound,
  CreditCard,
  LayoutDashboard,
  LogIn,
  LogOut,
  Menu,
  TicketPercent,
  UserPlus,
  X,
} from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const menuOpen = ref(false)
const authStore = useAuthStore()
const router = useRouter()

async function signOut() {
  await authStore.logout()
  menuOpen.value = false
  ElMessage.success('已安全退出')
  await router.push('/')
}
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
        <RouterLink to="/cards">
          <CreditCard :size="18" />卡券
        </RouterLink>
        <RouterLink to="/quote">
          <TicketPercent :size="18" />报价
        </RouterLink>
        <template v-if="!authStore.authenticated">
          <RouterLink to="/login">
            <LogIn :size="18" />登录
          </RouterLink>
          <RouterLink to="/register">
            <UserPlus :size="18" />注册
          </RouterLink>
        </template>
        <template v-else>
          <RouterLink v-if="authStore.roles.includes('USER')" to="/user">
            <CircleUserRound :size="18" />个人中心
          </RouterLink>
          <RouterLink
            v-if="authStore.roles.includes('ENTERPRISE_ADMIN') || authStore.roles.includes('ENTERPRISE_MEMBER')"
            to="/enterprise"
          >
            <Building2 :size="18" />企业工作台
          </RouterLink>
          <RouterLink v-if="authStore.roles.includes('PLATFORM_ADMIN')" to="/admin">
            <LayoutDashboard :size="18" />运营后台
          </RouterLink>
          <button class="nav-command" type="button" @click.stop="signOut">
            <LogOut :size="18" />退出
          </button>
        </template>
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

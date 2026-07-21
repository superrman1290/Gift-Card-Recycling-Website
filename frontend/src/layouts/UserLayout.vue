<script setup lang="ts">
import { BadgeCheck, CreditCard, Home, ListOrdered, LogOut, Send, UserRound } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const router = useRouter()

async function signOut() {
  await authStore.logout()
  ElMessage.success('已安全退出')
  await router.push('/login')
}
</script>

<template>
  <div class="user-shell">
    <header class="user-header">
      <RouterLink class="brand brand--compact" to="/">
        <span class="brand-mark">收</span>
        <span>收卡网</span>
      </RouterLink>
      <nav class="user-nav" aria-label="个人中心导航">
        <RouterLink to="/user">
          <Home :size="17" />总览
        </RouterLink>
        <RouterLink to="/user/profile">
          <UserRound :size="17" />资料
        </RouterLink>
        <RouterLink to="/user/identity">
          <BadgeCheck :size="17" />实名
        </RouterLink>
        <RouterLink to="/user/payment-accounts">
          <CreditCard :size="17" />收款账户
        </RouterLink>
        <RouterLink to="/user/submit">
          <Send :size="17" />提交卡券
        </RouterLink>
        <RouterLink to="/user/orders">
          <ListOrdered :size="17" />我的订单
        </RouterLink>
      </nav>
      <div class="user-session">
        <span>{{ authStore.user?.nickname }}</span>
        <el-tooltip content="退出登录" placement="bottom">
          <button class="icon-command" type="button" aria-label="退出登录" @click="signOut">
            <LogOut :size="18" />
          </button>
        </el-tooltip>
      </div>
    </header>
    <main class="content-frame">
      <RouterView />
    </main>
  </div>
</template>

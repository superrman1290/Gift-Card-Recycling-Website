<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { BadgeCheck, CreditCard, ListOrdered, Send, ShieldCheck, UserRound } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { getProfile } from '@/api/user'
import type { UserProfile } from '@/types/auth'

const loading = ref(true)
const error = ref('')
const profile = ref<UserProfile | null>(null)

const readyCount = computed(() => {
  if (!profile.value) return 0
  return Number(profile.value.identityStatus === 'APPROVED') + Number(profile.value.paymentAccountCount > 0)
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    profile.value = await getProfile()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '个人中心加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="dashboard-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ACCOUNT OVERVIEW
        </p><h1 id="dashboard-title">
          个人中心
        </h1>
      </div>
      <span v-if="profile" class="page-status"><ShieldCheck :size="17" />账号正常</span>
    </header>

    <el-skeleton v-if="loading" :rows="5" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text @click="load">
          重新加载
        </el-button>
      </template>
    </el-alert>
    <template v-else-if="profile">
      <div class="summary-strip">
        <div><span>当前用户</span><strong>{{ profile.nickname }}</strong></div>
        <div><span>实名认证</span><strong>{{ profile.identityStatus }}</strong></div>
        <div><span>收款账户</span><strong>{{ profile.paymentAccountCount }}</strong></div>
        <div><span>准备进度</span><strong>{{ readyCount }}/2</strong></div>
      </div>
      <div class="action-list" aria-label="账户设置入口">
        <RouterLink to="/user/profile">
          <UserRound :size="21" /><span><strong>个人资料</strong><small>账号与角色信息</small></span><b>查看</b>
        </RouterLink>
        <RouterLink to="/user/identity">
          <BadgeCheck :size="21" /><span><strong>实名认证</strong><small>提交资料并查看审核进度</small></span><b>办理</b>
        </RouterLink>
        <RouterLink to="/user/payment-accounts">
          <CreditCard :size="21" /><span><strong>收款账户</strong><small>管理结算收款方式</small></span><b>管理</b>
        </RouterLink>
        <RouterLink to="/cards">
          <Send :size="21" /><span><strong>提交卡券</strong><small>选择卡种并获取实时报价</small></span><b>开始</b>
        </RouterLink>
        <RouterLink to="/user/orders">
          <ListOrdered :size="21" /><span><strong>我的订单</strong><small>查看回收进度和脱敏卡券</small></span><b>查看</b>
        </RouterLink>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { BadgeCheck, ListOrdered, ScanLine, ShieldAlert, ShieldCheck, UsersRound } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { listIdentityReviews } from '@/api/user'
import { listRiskReviews, listVerificationTasks } from '@/api/risk'

const loading = ref(true)
const error = ref('')
const pendingCount = ref(0)
const pendingRiskCount = ref(0)
const verificationCount = ref(0)

async function load() {
  loading.value = true
  try {
    const [identities, risks, tasks] = await Promise.all([
      listIdentityReviews('PENDING'),
      listRiskReviews({ status: 'PENDING', page: 1, pageSize: 1 }),
      listVerificationTasks({ page: 1, pageSize: 1 }),
    ])
    pendingCount.value = identities.length
    pendingRiskCount.value = risks.total
    verificationCount.value = tasks.total
    error.value = ''
  } catch (reason) {
    error.value = apiErrorMessage(reason, '运营数据加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="admin-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          OPERATIONS
        </p><h1 id="admin-title">
          运营后台
        </h1>
      </div><span class="page-status"><ShieldCheck :size="17" />权限已验证</span>
    </header>
    <el-skeleton v-if="loading" :rows="4" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <template v-else>
      <div class="summary-strip admin-summary">
        <div><span>待审实名</span><strong>{{ pendingCount }}</strong></div>
        <div><span>待审风控</span><strong>{{ pendingRiskCount }}</strong></div>
        <div><span>验卡任务</span><strong>{{ verificationCount }}</strong></div>
        <div><span>当前阶段</span><strong>05</strong></div>
      </div>
      <div class="action-list">
        <RouterLink to="/admin/identity-reviews">
          <BadgeCheck :size="21" /><span><strong>实名认证审核</strong><small>处理个人用户实名申请</small></span><b>{{ pendingCount }} 待办</b>
        </RouterLink>
        <RouterLink to="/admin/orders">
          <ListOrdered :size="21" /><span><strong>回收订单</strong><small>查询平台订单与脱敏卡券</small></span><b>查看</b>
        </RouterLink>
        <RouterLink to="/admin/risk-reviews">
          <ShieldAlert :size="21" /><span><strong>风控审核</strong><small>处理规则命中与人工决策</small></span><b>{{ pendingRiskCount }} 待办</b>
        </RouterLink>
        <RouterLink to="/admin/verification-tasks">
          <ScanLine :size="21" /><span><strong>验卡任务</strong><small>查看消费、重试和死信状态</small></span><b>{{ verificationCount }} 条</b>
        </RouterLink>
        <div class="disabled-action">
          <UsersRound :size="21" /><span><strong>用户管理</strong><small>后续阶段开放</small></span>
        </div>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Building2, FileStack, KeyRound, Landmark, UsersRound } from '@lucide/vue'

import { getEnterpriseOverview } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseOverview } from '@/types/enterprise'
import { formatMoney } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const loading = ref(true)
const error = ref('')
const overview = ref<EnterpriseOverview>()
const authStore = useAuthStore()
const isAdmin = authStore.roles.includes('ENTERPRISE_ADMIN')

onMounted(async () => {
  try {
    overview.value = await getEnterpriseOverview()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '企业数据加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="work-view" aria-labelledby="enterprise-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ENTERPRISE
        </p><h1 id="enterprise-title">
          企业工作台
        </h1>
      </div>
      <el-tag v-if="overview" :type="overview.profile.status === 'APPROVED' ? 'success' : overview.profile.status === 'REJECTED' ? 'danger' : 'warning'">
        {{ overview.profile.status === 'APPROVED' ? '认证通过' : overview.profile.status === 'REJECTED' ? '认证驳回' : '认证审核中' }}
      </el-tag>
    </header>
    <el-skeleton v-if="loading" :rows="5" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <template v-else-if="overview">
      <div class="enterprise-identity-band">
        <Building2 :size="24" />
        <div><strong>{{ overview.profile.name }}</strong><span>{{ overview.profile.enterpriseNo }}</span></div>
        <span>{{ overview.profile.memberRole === 'ENTERPRISE_ADMIN' ? '企业管理员' : '企业成员' }}</span>
      </div>
      <div class="summary-strip enterprise-summary">
        <div><span>有效成员</span><strong>{{ overview.memberCount }}</strong></div>
        <div><span>业务批次</span><strong>{{ overview.batchCount }}</strong></div>
        <div><span>有效密钥</span><strong>{{ overview.apiKeyCount }}</strong></div>
        <div><span>待结算金额</span><strong>{{ formatMoney(overview.pendingSettlementAmount) }}</strong></div>
      </div>
      <div class="action-list">
        <RouterLink to="/enterprise/batches/create">
          <FileStack :size="21" /><span><strong>批量提交</strong><small>JSON、CSV 或 Excel 批量导入</small></span><b>新建</b>
        </RouterLink>
        <RouterLink v-if="isAdmin" to="/enterprise/members">
          <UsersRound :size="21" /><span><strong>企业成员</strong><small>管理企业角色与成员状态</small></span><b>{{ overview.memberCount }} 人</b>
        </RouterLink>
        <RouterLink v-if="isAdmin" to="/enterprise/api-keys">
          <KeyRound :size="21" /><span><strong>开放 API</strong><small>密钥与 IP 白名单配置</small></span><b>{{ overview.apiKeyCount }} 个</b>
        </RouterLink>
        <RouterLink to="/enterprise/settlements">
          <Landmark :size="21" /><span><strong>企业结算</strong><small>按批次查看待结算记录</small></span><b>{{ formatMoney(overview.pendingSettlementAmount) }}</b>
        </RouterLink>
      </div>
    </template>
  </section>
</template>

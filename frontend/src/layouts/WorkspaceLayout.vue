<script setup lang="ts">
import { computed } from 'vue'
import {
  ArrowLeft,
  BadgeCheck,
  Boxes,
  Building2,
  CircleDollarSign,
  FileStack,
  KeyRound,
  Landmark,
  LayoutDashboard,
  ListOrdered,
  LogOut,
  MessageSquareWarning,
  PanelLeftClose,
  PanelLeftOpen,
  ScanLine,
  ScrollText,
  ShieldAlert,
  Tickets,
  UsersRound,
} from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{ mode: 'enterprise' | 'admin' }>()
const appStore = useAppStore()
const authStore = useAuthStore()
const router = useRouter()

const title = computed(() => (props.mode === 'enterprise' ? '企业工作台' : '运营后台'))
const areaIcon = computed(() => (props.mode === 'enterprise' ? Building2 : LayoutDashboard))

async function signOut() {
  await authStore.logout()
  ElMessage.success('已安全退出')
  await router.push('/login')
}
</script>

<template>
  <div class="workspace-shell" :class="{ 'workspace-shell--collapsed': appStore.sidebarCollapsed }">
    <aside class="workspace-sidebar">
      <RouterLink class="brand brand--sidebar" to="/">
        <span class="brand-mark">收</span>
        <span v-show="!appStore.sidebarCollapsed">收卡网</span>
      </RouterLink>
      <nav class="workspace-nav" aria-label="工作台导航">
        <RouterLink :to="`/${mode}`" aria-label="总览" title="总览">
          <component :is="areaIcon" :size="19" />
          <span v-show="!appStore.sidebarCollapsed">总览</span>
        </RouterLink>
        <RouterLink
          v-if="mode === 'enterprise'"
          to="/enterprise/profile"
          aria-label="企业认证"
          title="企业认证"
        >
          <BadgeCheck :size="19" /><span v-show="!appStore.sidebarCollapsed">企业认证</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise' && authStore.roles.includes('ENTERPRISE_ADMIN')" to="/enterprise/members" aria-label="企业成员" title="企业成员">
          <UsersRound :size="19" /><span v-show="!appStore.sidebarCollapsed">企业成员</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise'" to="/enterprise/quotes" aria-label="批量报价" title="批量报价">
          <CircleDollarSign :size="19" /><span v-show="!appStore.sidebarCollapsed">批量报价</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise'" to="/enterprise/batches" aria-label="企业批次" title="企业批次">
          <FileStack :size="19" /><span v-show="!appStore.sidebarCollapsed">企业批次</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise' && authStore.roles.includes('ENTERPRISE_ADMIN')" to="/enterprise/api-keys" aria-label="开放接口" title="开放接口">
          <KeyRound :size="19" /><span v-show="!appStore.sidebarCollapsed">开放接口</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise'" to="/enterprise/api-logs" aria-label="调用日志" title="调用日志">
          <ScrollText :size="19" /><span v-show="!appStore.sidebarCollapsed">调用日志</span>
        </RouterLink>
        <RouterLink v-if="mode === 'enterprise'" to="/enterprise/settlements" aria-label="企业结算" title="企业结算">
          <Landmark :size="19" /><span v-show="!appStore.sidebarCollapsed">企业结算</span>
        </RouterLink>
        <RouterLink
          v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')"
          to="/admin/identity-reviews"
          aria-label="实名认证"
          title="实名认证"
        >
          <BadgeCheck :size="19" />
          <span v-show="!appStore.sidebarCollapsed">实名认证</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/enterprises" aria-label="企业认证" title="企业认证">
          <Building2 :size="19" /><span v-show="!appStore.sidebarCollapsed">企业认证</span>
        </RouterLink>
        <RouterLink
          v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')"
          to="/admin/card-catalog"
          aria-label="卡券配置"
          title="卡券配置"
        >
          <Tickets :size="19" />
          <span v-show="!appStore.sidebarCollapsed">卡券配置</span>
        </RouterLink>
        <RouterLink
          v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')"
          to="/admin/orders"
          aria-label="回收订单"
          title="回收订单"
        >
          <ListOrdered :size="19" />
          <span v-show="!appStore.sidebarCollapsed">回收订单</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && (authStore.roles.includes('PLATFORM_ADMIN') || authStore.roles.includes('RISK_AUDITOR'))" to="/admin/risk-reviews" aria-label="风控审核" title="风控审核">
          <ShieldAlert :size="19" /><span v-show="!appStore.sidebarCollapsed">风控审核</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && (authStore.roles.includes('PLATFORM_ADMIN') || authStore.roles.includes('RISK_AUDITOR'))" to="/admin/verification-tasks" aria-label="验卡任务" title="验卡任务">
          <ScanLine :size="19" /><span v-show="!appStore.sidebarCollapsed">验卡任务</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/appeals" aria-label="订单申诉" title="订单申诉">
          <MessageSquareWarning :size="19" /><span v-show="!appStore.sidebarCollapsed">订单申诉</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && (authStore.roles.includes('PLATFORM_ADMIN') || authStore.roles.includes('FINANCE_ADMIN'))" to="/admin/settlements" aria-label="结算与对账" title="结算与对账">
          <CircleDollarSign :size="19" /><span v-show="!appStore.sidebarCollapsed">结算与对账</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/inventory" aria-label="卡券库存" title="卡券库存">
          <Boxes :size="19" /><span v-show="!appStore.sidebarCollapsed">卡券库存</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/statistics" aria-label="Data statistics" title="Data statistics">
          <LayoutDashboard :size="19" /><span v-show="!appStore.sidebarCollapsed">Data statistics</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/users" aria-label="User management" title="User management">
          <UsersRound :size="19" /><span v-show="!appStore.sidebarCollapsed">User management</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && (authStore.roles.includes('PLATFORM_ADMIN') || authStore.roles.includes('CUSTOMER_SERVICE'))" to="/admin/tickets" aria-label="Customer tickets" title="Customer tickets">
          <MessageSquareWarning :size="19" /><span v-show="!appStore.sidebarCollapsed">Customer tickets</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/blacklists" aria-label="Blacklist" title="Blacklist">
          <ShieldAlert :size="19" /><span v-show="!appStore.sidebarCollapsed">Blacklist</span>
        </RouterLink>
        <RouterLink v-if="mode === 'admin' && authStore.roles.includes('PLATFORM_ADMIN')" to="/admin/audit-logs" aria-label="Audit logs" title="Audit logs">
          <ScrollText :size="19" /><span v-show="!appStore.sidebarCollapsed">Audit logs</span>
        </RouterLink>
      </nav>
    </aside>
    <section class="workspace-body">
      <header class="workspace-header">
        <el-tooltip :content="appStore.sidebarCollapsed ? '展开侧栏' : '收起侧栏'" placement="bottom">
          <el-button class="icon-button" text circle aria-label="切换侧栏" @click="appStore.toggleSidebar">
            <PanelLeftOpen v-if="appStore.sidebarCollapsed" :size="20" />
            <PanelLeftClose v-else :size="20" />
          </el-button>
        </el-tooltip>
        <strong>{{ title }}</strong>
        <span class="workspace-user">{{ authStore.user?.nickname }}</span>
        <el-tooltip content="返回首页" placement="bottom">
          <RouterLink class="icon-link" to="/" aria-label="返回首页">
            <ArrowLeft :size="19" />
          </RouterLink>
        </el-tooltip>
        <el-tooltip content="退出登录" placement="bottom">
          <button class="icon-command" type="button" aria-label="退出登录" @click="signOut">
            <LogOut :size="18" />
          </button>
        </el-tooltip>
      </header>
      <main class="workspace-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>

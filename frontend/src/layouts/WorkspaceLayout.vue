<script setup lang="ts">
import { computed } from 'vue'
import {
  ArrowLeft,
  Building2,
  LayoutDashboard,
  PanelLeftClose,
  PanelLeftOpen,
} from '@lucide/vue'

import { useAppStore } from '@/stores/app'

const props = defineProps<{ mode: 'enterprise' | 'admin' }>()
const appStore = useAppStore()

const title = computed(() => (props.mode === 'enterprise' ? '企业工作台' : '运营后台'))
const areaIcon = computed(() => (props.mode === 'enterprise' ? Building2 : LayoutDashboard))
</script>

<template>
  <div class="workspace-shell" :class="{ 'workspace-shell--collapsed': appStore.sidebarCollapsed }">
    <aside class="workspace-sidebar">
      <RouterLink class="brand brand--sidebar" to="/">
        <span class="brand-mark">收</span>
        <span v-show="!appStore.sidebarCollapsed">收卡网</span>
      </RouterLink>
      <nav class="workspace-nav" aria-label="工作台导航">
        <RouterLink :to="`/${mode}`">
          <component :is="areaIcon" :size="19" />
          <span v-show="!appStore.sidebarCollapsed">总览</span>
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
        <el-tooltip content="返回首页" placement="bottom">
          <RouterLink class="icon-link" to="/" aria-label="返回首页">
            <ArrowLeft :size="19" />
          </RouterLink>
        </el-tooltip>
      </header>
      <main class="workspace-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>

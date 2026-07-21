<script setup lang="ts">
import { ArrowRight, Building2, CircleUserRound, LayoutDashboard, ShieldCheck } from '@lucide/vue'

const entrances = [
  {
    title: '个人回收',
    description: '账户注册、实名认证与收款设置',
    path: '/user',
    icon: CircleUserRound,
    tone: 'green',
  },
  {
    title: '企业批量',
    description: '企业批次、接口与结算管理',
    path: '/enterprise',
    icon: Building2,
    tone: 'blue',
  },
  {
    title: '运营管理',
    description: '平台审核、结算与运营管理',
    path: '/admin',
    icon: LayoutDashboard,
    tone: 'coral',
  },
]
</script>

<template>
  <section class="home-intro">
    <div>
      <p class="eyebrow">
        礼品卡回收转让平台
      </p>
      <h1>收卡网</h1>
      <p class="home-intro__copy">
        面向个人与企业的礼品卡回收业务入口。
      </p>
    </div>
    <div class="stage-status">
      <ShieldCheck :size="20" />认证服务就绪
    </div>
  </section>

  <section class="entrance-section" aria-labelledby="entrance-title">
    <div class="section-heading">
      <div>
        <p class="eyebrow">
          WORKSPACES
        </p>
        <h2 id="entrance-title">
          业务入口
        </h2>
      </div>
      <span>3 个工作区</span>
    </div>
    <div class="entrance-list">
      <RouterLink v-for="entrance in entrances" :key="entrance.path" class="entrance-row" :to="entrance.path">
        <span class="entrance-icon" :data-tone="entrance.tone">
          <component :is="entrance.icon" :size="22" />
        </span>
        <span class="entrance-copy">
          <strong>{{ entrance.title }}</strong>
          <small>{{ entrance.description }}</small>
        </span>
        <ArrowRight :size="20" />
      </RouterLink>
    </div>
  </section>
</template>

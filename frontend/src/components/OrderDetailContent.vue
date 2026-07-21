<script setup lang="ts">
import { CreditCard, History, LockKeyhole } from '@lucide/vue'

import OrderStatusTag from '@/components/OrderStatusTag.vue'
import type { OrderDetail } from '@/types/orders'
import { formatDateTime, formatMoney } from '@/utils/format'

defineProps<{ order: OrderDetail }>()
</script>

<template>
  <div class="order-detail-content">
    <div class="summary-strip order-summary">
      <div><span>当前状态</span><OrderStatusTag :status="order.status" /></div>
      <div><span>卡券数量</span><strong>{{ order.quantity }}</strong></div>
      <div><span>卡券总面值</span><strong>¥{{ formatMoney(order.totalFaceValue) }}</strong></div>
      <div><span>预计回收</span><strong class="order-amount">¥{{ formatMoney(order.estimatedAmount) }}</strong></div>
    </div>

    <div class="order-detail-grid">
      <section class="order-detail-section">
        <div class="section-title">
          <CreditCard :size="19" /><h2>卡券明细</h2>
        </div>
        <div class="table-shell">
          <el-table :data="order.cards" row-key="id">
            <el-table-column prop="cardNoMasked" label="卡号" min-width="190" />
            <el-table-column prop="cardPasswordMasked" label="卡密" min-width="170" />
            <el-table-column label="面值" width="110">
              <template #default="scope">
                ¥{{ formatMoney(scope.row.faceValue) }}
              </template>
            </el-table-column>
            <el-table-column prop="status" label="卡券状态" width="110" />
            <el-table-column prop="verificationTaskStatus" label="任务状态" width="120" />
          </el-table>
        </div>
        <div class="masked-data-note">
          <LockKeyhole :size="16" />卡密已全部隐藏
        </div>
      </section>

      <aside class="order-meta">
        <h2>订单信息</h2>
        <dl>
          <div><dt>订单编号</dt><dd>{{ order.orderNo }}</dd></div>
          <div><dt>卡种</dt><dd>{{ order.cardProductName }}</dd></div>
          <div><dt>报价编号</dt><dd>{{ order.quoteId }}</dd></div>
          <div><dt>回收率</dt><dd>{{ (Number(order.recoveryRate) * 100).toFixed(2) }}%</dd></div>
          <div><dt>收款账户</dt><dd>{{ order.paymentAccountType }} · {{ order.paymentAccountMasked }}</dd></div>
          <div><dt>卡券来源</dt><dd>{{ order.sourceType }}</dd></div>
          <div><dt>提交时间</dt><dd>{{ formatDateTime(order.submittedAt) }}</dd></div>
        </dl>
      </aside>
    </div>

    <section class="order-history">
      <div class="section-title">
        <History :size="19" /><h2>状态记录</h2>
      </div>
      <ol>
        <li v-for="item in order.statusHistory" :key="item.id">
          <span />
          <div><OrderStatusTag :status="item.newStatus" /><strong>{{ item.remark || item.operationType }}</strong><small>{{ formatDateTime(item.createdAt) }} · {{ item.operatorType }}</small></div>
        </li>
      </ol>
    </section>
  </div>
</template>

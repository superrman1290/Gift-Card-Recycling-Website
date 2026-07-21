<script setup lang="ts">
import { computed } from 'vue'

import type { OrderStatus } from '@/types/orders'

const props = defineProps<{ status: OrderStatus }>()

const labels: Record<OrderStatus, string> = {
  DRAFT: '草稿',
  QUOTED: '已报价',
  SUBMITTED: '已提交',
  RISK_REVIEWING: '风控审核中',
  VERIFYING: '验卡中',
  VERIFIED: '验卡成功',
  SETTLING: '结算中',
  PAID: '已支付',
  INVENTORIED: '已入库',
  COMPLETED: '已完成',
  VERIFY_FAILED: '验卡失败',
  REJECTED: '已拒绝',
  FROZEN: '已冻结',
  APPEALING: '申诉中',
  PAYMENT_FAILED: '支付失败',
  CLOSED: '已关闭',
  REFUNDED: '已退款',
}

const tagType = computed<'primary' | 'success' | 'warning' | 'danger' | 'info'>(() => {
  if (['VERIFIED', 'PAID', 'INVENTORIED', 'COMPLETED'].includes(props.status)) return 'success'
  if (['RISK_REVIEWING', 'VERIFYING', 'SETTLING', 'APPEALING'].includes(props.status)) return 'warning'
  if (['VERIFY_FAILED', 'REJECTED', 'FROZEN', 'PAYMENT_FAILED'].includes(props.status)) return 'danger'
  if (['CLOSED', 'REFUNDED'].includes(props.status)) return 'info'
  return 'primary'
})
</script>

<template>
  <el-tag :type="tagType" effect="plain">
    {{ labels[status] }}
  </el-tag>
</template>

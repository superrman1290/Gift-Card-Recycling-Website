<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowLeft, CircleDollarSign, MessageSquareWarning, ReceiptText, RefreshCw, Send } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { getMyOrder } from '@/api/orders'
import { getMyAppeal, submitAppeal } from '@/api/risk'
import { getMySettlement } from '@/api/settlement'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import type { OrderDetail } from '@/types/orders'
import type { Appeal } from '@/types/risk'
import type { SettlementDetail, SettlementStatus } from '@/types/settlement'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()
const order = ref<OrderDetail>()
const loading = ref(true)
const error = ref('')
const appeal = ref<Appeal>()
const appealReason = ref('')
const appealSubmitting = ref(false)
const settlement = ref<SettlementDetail>()
const settlementError = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    order.value = await getMyOrder(Number(route.params.orderId))
    settlement.value = undefined
    settlementError.value = ''
    if (['SETTLING', 'PAID', 'INVENTORIED', 'COMPLETED', 'PAYMENT_FAILED'].includes(order.value.status)) {
      try {
        settlement.value = await getMySettlement(order.value.id)
      } catch (reason) {
        settlementError.value = apiErrorMessage(reason, '结算结果加载失败')
      }
    }
    if (order.value.status === 'APPEALING') {
      appeal.value = await getMyAppeal(order.value.id)
    }
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单详情加载失败')
  } finally {
    loading.value = false
  }
}

function settlementLabel(status: SettlementStatus): string {
  return {
    PENDING: '待支付',
    PROCESSING: '支付处理中',
    SUCCEEDED: '支付成功',
    FAILED: '支付失败',
  }[status]
}

function settlementTagType(status: SettlementStatus): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'SUCCEEDED') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'PROCESSING') return 'warning'
  return 'info'
}

async function createAppeal() {
  if (!order.value || !appealReason.value.trim()) {
    ElMessage.warning('请填写申诉原因')
    return
  }
  appealSubmitting.value = true
  try {
    appeal.value = await submitAppeal(order.value.id, appealReason.value.trim())
    appealReason.value = ''
    ElMessage.success('申诉已提交')
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '申诉提交失败'))
  } finally {
    appealSubmitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="order-detail-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ORDER DETAIL
        </p><h1 id="order-detail-title">
          订单详情
        </h1>
      </div>
      <RouterLink class="text-command" to="/user/orders">
        <ArrowLeft :size="17" />返回订单列表
      </RouterLink>
    </header>
    <el-skeleton v-if="loading" :rows="10" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text @click="load">
          <RefreshCw :size="16" />重新加载
        </el-button>
      </template>
    </el-alert>
    <template v-else-if="order">
      <OrderDetailContent :order="order" />
      <section v-if="settlement || settlementError" class="settlement-result-panel" aria-labelledby="settlement-result-title">
        <div class="section-title">
          <CircleDollarSign :size="19" /><h2 id="settlement-result-title">
            结算结果
          </h2>
        </div>
        <el-alert v-if="settlementError" :title="settlementError" type="error" show-icon />
        <template v-else-if="settlement">
          <div class="detail-command-row">
            <el-tag :type="settlementTagType(settlement.status)" effect="plain">
              {{ settlementLabel(settlement.status) }}
            </el-tag>
            <strong class="settlement-result-amount">¥{{ formatMoney(settlement.amount) }}</strong>
          </div>
          <el-alert
            v-if="settlement.failureReason"
            :title="settlement.failureReason"
            type="error"
            :description="settlement.failureCode || ''"
            show-icon
          />
          <dl class="operations-facts settlement-result-facts">
            <div><dt>结算单号</dt><dd>{{ settlement.settlementNo }}</dd></div>
            <div><dt>收款账户</dt><dd>{{ settlement.paymentAccountType }} · {{ settlement.paymentAccountMasked }}</dd></div>
            <div><dt>支付时间</dt><dd>{{ formatDateTime(settlement.paidAt) }}</dd></div>
            <div><dt>支付单号</dt><dd>{{ settlement.latestPayment?.paymentNo || '--' }}</dd></div>
          </dl>
          <div v-if="settlement.reconciliation" class="settlement-reconciliation">
            <ReceiptText :size="18" />
            <span>对账结果</span>
            <strong>{{ settlement.reconciliation.status === 'MATCHED' ? '账实一致' : '金额异常' }}</strong>
          </div>
        </template>
      </section>
      <section v-if="order.status === 'FROZEN' || appeal" class="appeal-panel" aria-labelledby="appeal-title">
        <div class="section-title">
          <MessageSquareWarning :size="19" /><h2 id="appeal-title">
            订单申诉
          </h2>
        </div>
        <template v-if="order.status === 'FROZEN' && !appeal">
          <el-alert title="订单已冻结，可提交说明进入人工复核" type="warning" show-icon />
          <label for="appeal-reason">申诉原因</label>
          <el-input id="appeal-reason" v-model="appealReason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请说明订单来源与需要复核的原因" />
          <el-button type="primary" :loading="appealSubmitting" @click="createAppeal">
            <Send :size="17" />提交申诉
          </el-button>
        </template>
        <dl v-else-if="appeal" class="risk-order-facts">
          <div><dt>申诉状态</dt><dd>{{ appeal.status }}</dd></div>
          <div><dt>申诉原因</dt><dd>{{ appeal.reason }}</dd></div>
          <div><dt>提交时间</dt><dd>{{ formatDateTime(appeal.createdAt) }}</dd></div>
          <div v-if="appeal.result">
            <dt>处理结果</dt><dd>{{ appeal.result }}</dd>
          </div>
          <div v-if="appeal.remark">
            <dt>处理备注</dt><dd>{{ appeal.remark }}</dd>
          </div>
        </dl>
      </section>
    </template>
  </section>
</template>

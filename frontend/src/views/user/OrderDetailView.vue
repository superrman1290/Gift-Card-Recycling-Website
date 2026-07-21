<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowLeft, MessageSquareWarning, RefreshCw, Send } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { getMyOrder } from '@/api/orders'
import { getMyAppeal, submitAppeal } from '@/api/risk'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import type { OrderDetail } from '@/types/orders'
import type { Appeal } from '@/types/risk'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const order = ref<OrderDetail>()
const loading = ref(true)
const error = ref('')
const appeal = ref<Appeal>()
const appealReason = ref('')
const appealSubmitting = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    order.value = await getMyOrder(Number(route.params.orderId))
    if (order.value.status === 'APPEALING') {
      appeal.value = await getMyAppeal(order.value.id)
    }
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单详情加载失败')
  } finally {
    loading.value = false
  }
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

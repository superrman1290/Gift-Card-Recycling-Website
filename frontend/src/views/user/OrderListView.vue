<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { ArrowRight, PackageOpen, RefreshCw } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { listMyOrders } from '@/api/orders'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import type { OrderListItem, OrderStatus } from '@/types/orders'
import { formatDateTime, formatMoney } from '@/utils/format'

const records = ref<OrderListItem[]>([])
const selectedStatus = ref<'' | OrderStatus>('')
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(true)
const error = ref('')

const statusOptions: Array<{ label: string; value: '' | OrderStatus }> = [
  { label: '全部状态', value: '' },
  { label: '已提交', value: 'SUBMITTED' },
  { label: '审核中', value: 'RISK_REVIEWING' },
  { label: '验卡中', value: 'VERIFYING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '处理失败', value: 'VERIFY_FAILED' },
  { label: '已关闭', value: 'CLOSED' },
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listMyOrders({
      ...(selectedStatus.value ? { status: selectedStatus.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单列表加载失败')
  } finally {
    loading.value = false
  }
}

function previousPage() {
  if (page.value > 1) page.value -= 1
}

function nextPage() {
  if (page.value * pageSize < total.value) page.value += 1
}

watch(selectedStatus, () => {
  page.value = 1
  void load()
})
watch(page, load)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="orders-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          RECOVERY ORDERS
        </p><h1 id="orders-title">
          我的订单
        </h1>
      </div>
      <el-button :icon="RefreshCw" circle aria-label="刷新订单" @click="load" />
    </header>
    <div class="order-toolbar">
      <select v-model="selectedStatus" class="native-select" aria-label="订单状态">
        <option v-for="option in statusOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
      <RouterLink class="text-command" to="/cards">
        <PackageOpen :size="17" />提交新卡券
      </RouterLink>
    </div>
    <el-skeleton v-if="loading" :rows="7" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有回收订单" />
    <div v-else class="order-list">
      <RouterLink v-for="order in records" :key="order.id" class="order-list-row" :to="`/user/orders/${order.id}`">
        <img v-if="order.imageUrl" :src="order.imageUrl" :alt="order.cardProductName">
        <div class="order-list-row__identity">
          <span>{{ order.orderNo }}</span><strong>{{ order.cardProductName }}</strong><small>{{ formatDateTime(order.submittedAt) }}</small>
        </div>
        <div><span>卡券</span><strong>¥{{ formatMoney(order.faceValue) }} × {{ order.quantity }}</strong></div>
        <div><span>预计回收</span><strong class="order-amount">¥{{ formatMoney(order.estimatedAmount) }}</strong></div>
        <OrderStatusTag :status="order.status" />
        <ArrowRight :size="18" />
      </RouterLink>
    </div>
    <div v-if="total > pageSize" class="simple-pagination">
      <el-button :disabled="page === 1" @click="previousPage">
        上一页
      </el-button>
      <span>第 {{ page }} 页</span>
      <el-button :disabled="page * pageSize >= total" @click="nextPage">
        下一页
      </el-button>
    </div>
  </section>
</template>

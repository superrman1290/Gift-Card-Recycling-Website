<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RefreshCw, Search } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { listAdminOrders } from '@/api/orders'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import type { OrderListItem, OrderStatus } from '@/types/orders'
import { formatDateTime, formatMoney } from '@/utils/format'

const records = ref<OrderListItem[]>([])
const statusFilter = ref<'' | OrderStatus>('')
const userIdFilter = ref<number | null>(null)
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(true)
const error = ref('')

const statuses: Array<{ label: string; value: '' | OrderStatus }> = [
  { label: '全部状态', value: '' },
  { label: '已提交', value: 'SUBMITTED' },
  { label: '风控审核中', value: 'RISK_REVIEWING' },
  { label: '验卡中', value: 'VERIFYING' },
  { label: '验卡成功', value: 'VERIFIED' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '验卡失败', value: 'VERIFY_FAILED' },
  { label: '已冻结', value: 'FROZEN' },
  { label: '已关闭', value: 'CLOSED' },
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listAdminOrders({
      ...(statusFilter.value ? { status: statusFilter.value } : {}),
      ...(userIdFilter.value ? { userId: userIdFilter.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '平台订单加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  void load()
}

watch(statusFilter, search)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="admin-orders-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ORDER OPERATIONS
        </p><h1 id="admin-orders-title">
          回收订单
        </h1>
      </div>
      <el-button :icon="RefreshCw" circle aria-label="刷新平台订单" @click="load" />
    </header>
    <div class="admin-order-filters">
      <select v-model="statusFilter" class="native-select" aria-label="订单状态">
        <option v-for="item in statuses" :key="item.value" :value="item.value">
          {{ item.label }}
        </option>
      </select>
      <el-input-number v-model="userIdFilter" :min="1" :controls="false" placeholder="用户 ID" />
      <el-button type="primary" @click="search">
        <Search :size="17" />查询
      </el-button>
      <span>共 {{ total }} 笔</span>
    </div>
    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有符合条件的订单" />
    <div v-else class="table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="orderNo" label="订单编号" min-width="230" />
        <el-table-column prop="userId" label="用户 ID" width="100" />
        <el-table-column prop="cardProductName" label="卡种" min-width="140" />
        <el-table-column label="卡券" width="130">
          <template #default="scope">
            ¥{{ formatMoney(scope.row.faceValue) }} × {{ scope.row.quantity }}
          </template>
        </el-table-column>
        <el-table-column label="预计回收" width="130">
          <template #default="scope">
            <strong class="order-amount">¥{{ formatMoney(scope.row.estimatedAmount) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <OrderStatusTag :status="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="提交时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.submittedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <RouterLink class="text-command" :to="`/admin/orders/${scope.row.id}`">
              详情
            </RouterLink>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div v-if="total > pageSize" class="simple-pagination">
      <el-button :disabled="page === 1" @click="page -= 1; load()">
        上一页
      </el-button>
      <span>第 {{ page }} 页</span>
      <el-button :disabled="page * pageSize >= total" @click="page += 1; load()">
        下一页
      </el-button>
    </div>
  </section>
</template>

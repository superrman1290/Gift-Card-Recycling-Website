<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowLeft, RefreshCw } from '@lucide/vue'
import { useRoute } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { getMyOrder } from '@/api/orders'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import type { OrderDetail } from '@/types/orders'

const route = useRoute()
const order = ref<OrderDetail>()
const loading = ref(true)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    order.value = await getMyOrder(Number(route.params.orderId))
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单详情加载失败')
  } finally {
    loading.value = false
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
    <OrderDetailContent v-else-if="order" :order="order" />
  </section>
</template>

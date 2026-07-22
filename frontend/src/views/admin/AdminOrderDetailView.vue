<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, RefreshCw } from '@lucide/vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { getAdminOrder } from '@/api/orders'
import { viewSensitiveCard } from '@/api/admin'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import { useAuthStore } from '@/stores/auth'
import type { OrderDetail } from '@/types/orders'

const route = useRoute()
const order = ref<OrderDetail>()
const loading = ref(true)
const error = ref('')
const authStore = useAuthStore()
const sensitiveCardId = ref<number>()
const sensitiveCard = ref<{ cardNo: string; cardPassword: string }>()
const canViewSensitive = computed(() => authStore.roles.includes('PLATFORM_ADMIN'))

async function load() {
  loading.value = true
  error.value = ''
  try {
    order.value = await getAdminOrder(Number(route.params.orderId))
  } catch (reason) {
    error.value = apiErrorMessage(reason, '平台订单详情加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function requestSensitiveView() {
  if (!sensitiveCardId.value) return
  try {
    const result = await ElMessageBox.prompt(
      'Viewing a complete card number and password is audited. State the business reason to continue.',
      'Second confirmation',
      { confirmButtonText: 'Confirm and view', cancelButtonText: 'Cancel', inputPattern: /\S+/, inputErrorMessage: 'A reason is required' },
    )
    sensitiveCard.value = await viewSensitiveCard(sensitiveCardId.value, result.value)
    ElMessage.warning('Sensitive data is shown temporarily and has been recorded in the audit log.')
  } catch (reason) {
    if (reason !== 'cancel' && reason !== 'close') error.value = apiErrorMessage(reason, 'Sensitive data could not be loaded')
  }
}
</script>

<template>
  <section class="work-view" aria-labelledby="admin-order-detail-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ORDER REVIEW
        </p><h1 id="admin-order-detail-title">
          回收订单详情
        </h1>
      </div>
      <RouterLink class="text-command" to="/admin/orders">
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
      <section v-if="canViewSensitive" class="operations-panel sensitive-view-panel">
        <h2>Sensitive card viewing</h2>
        <div class="admin-toolbar">
          <el-select v-model="sensitiveCardId" placeholder="Select a masked card" class="inventory-status-select">
            <el-option v-for="card in order.cards" :key="card.id" :value="card.id" :label="card.cardNoMasked" />
          </el-select>
          <el-button type="danger" :disabled="!sensitiveCardId" @click="requestSensitiveView">
            View after confirmation
          </el-button>
        </div>
        <dl v-if="sensitiveCard" class="operations-facts">
          <div><dt>Card number</dt><dd><code>{{ sensitiveCard.cardNo }}</code></dd></div><div><dt>Card password</dt><dd><code>{{ sensitiveCard.cardPassword }}</code></dd></div>
        </dl>
      </section>
    </template>
  </section>
</template>

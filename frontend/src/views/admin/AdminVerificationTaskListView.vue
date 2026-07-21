<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RefreshCw } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { listVerificationTasks } from '@/api/risk'
import type { VerificationTask } from '@/types/risk'
import { formatDateTime } from '@/utils/format'

const records = ref<VerificationTask[]>([])
const status = ref('')
const loading = ref(true)
const error = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listVerificationTasks({
      ...(status.value ? { status: status.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '验卡任务加载失败')
  } finally {
    loading.value = false
  }
}

watch(status, () => { page.value = 1; void load() })
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="verification-task-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          VERIFICATION QUEUE
        </p><h1 id="verification-task-title">
          验卡任务
        </h1>
      </div>
      <el-button :icon="RefreshCw" circle aria-label="刷新验卡任务" @click="load" />
    </header>
    <div class="admin-order-filters">
      <select v-model="status" class="native-select" aria-label="任务状态">
        <option value="">
          全部任务状态
        </option>
        <option value="PUBLISHED">
          已发布
        </option>
        <option value="RISK_HOLD">
          风控挂起
        </option>
        <option value="CONSUMING">
          处理中
        </option>
        <option value="RETRYING">
          重试中
        </option>
        <option value="SUCCEEDED">
          验卡成功
        </option>
        <option value="FAILED">
          验卡失败
        </option>
        <option value="DEAD">
          死信
        </option>
      </select>
      <span>共 {{ total }} 条</span>
    </div>
    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有符合条件的验卡任务" />
    <div v-else class="table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="taskNo" label="任务编号" min-width="230" />
        <el-table-column label="订单" min-width="230">
          <template #default="scope">
            <RouterLink class="text-command" :to="`/admin/orders/${scope.row.orderId}`">
              {{ scope.row.orderNo }}
            </RouterLink>
          </template>
        </el-table-column>
        <el-table-column prop="cardNoMasked" label="卡号" min-width="190" />
        <el-table-column prop="status" label="任务状态" width="120" />
        <el-table-column prop="lastResultCode" label="结果" width="150" />
        <el-table-column label="尝试" width="100">
          <template #default="scope">
            {{ scope.row.consumeAttempts || 0 }} / {{ scope.row.publishAttempts || 0 }}
          </template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.updatedAt) }}
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div v-if="total > pageSize" class="simple-pagination">
      <el-button :disabled="page === 1" @click="page -= 1; load()">
        上一页
      </el-button><span>第 {{ page }} 页</span><el-button :disabled="page * pageSize >= total" @click="page += 1; load()">
        下一页
      </el-button>
    </div>
  </section>
</template>

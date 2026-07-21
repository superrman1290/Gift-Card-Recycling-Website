<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RefreshCw } from '@lucide/vue'

import { apiErrorMessage } from '@/api/http'
import { listRiskReviews } from '@/api/risk'
import type { RiskLevel, RiskReview, RiskReviewStatus } from '@/types/risk'
import { formatDateTime, formatMoney } from '@/utils/format'

const records = ref<RiskReview[]>([])
const status = ref<'' | RiskReviewStatus>('PENDING')
const riskLevel = ref<'' | RiskLevel>('')
const loading = ref(true)
const error = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)

const statusOptions: Array<{ label: string; value: '' | RiskReviewStatus }> = [
  { label: '全部状态', value: '' },
  { label: '待人工审核', value: 'PENDING' },
  { label: '自动通过', value: 'AUTO_APPROVED' },
  { label: '人工通过', value: 'APPROVED' },
  { label: '已拒绝', value: 'REJECTED' },
  { label: '已冻结', value: 'FROZEN' },
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listRiskReviews({
      ...(status.value ? { status: status.value } : {}),
      ...(riskLevel.value ? { riskLevel: riskLevel.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '风控审核加载失败')
  } finally {
    loading.value = false
  }
}

function resetPage() {
  page.value = 1
  void load()
}

function riskType(level: RiskLevel) {
  if (level === 'CRITICAL' || level === 'HIGH') return 'danger'
  if (level === 'MEDIUM') return 'warning'
  return 'success'
}

watch([status, riskLevel], resetPage)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="risk-review-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          RISK OPERATIONS
        </p><h1 id="risk-review-title">
          风控审核
        </h1>
      </div>
      <el-button :icon="RefreshCw" circle aria-label="刷新风控审核" @click="load" />
    </header>
    <div class="admin-order-filters">
      <select v-model="status" class="native-select" aria-label="审核状态">
        <option v-for="option in statusOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
      <select v-model="riskLevel" class="native-select" aria-label="风险等级">
        <option value="">
          全部风险等级
        </option>
        <option value="LOW">
          LOW
        </option>
        <option value="MEDIUM">
          MEDIUM
        </option>
        <option value="HIGH">
          HIGH
        </option>
        <option value="CRITICAL">
          CRITICAL
        </option>
      </select>
      <span>共 {{ total }} 笔</span>
    </div>
    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有符合条件的风控审核" />
    <div v-else class="table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="orderNo" label="订单编号" min-width="230" />
        <el-table-column prop="cardProductName" label="卡种" min-width="130" />
        <el-table-column label="预计回收" width="130">
          <template #default="scope">
            ¥{{ formatMoney(scope.row.estimatedAmount) }}
          </template>
        </el-table-column>
        <el-table-column label="风险等级" width="120">
          <template #default="scope">
            <el-tag :type="riskType(scope.row.riskLevel)" effect="plain">
              {{ scope.row.riskLevel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="风险分" width="90" />
        <el-table-column prop="status" label="审核状态" width="130" />
        <el-table-column label="创建时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <RouterLink class="text-command" :to="`/admin/risk-reviews/${scope.row.id}`">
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

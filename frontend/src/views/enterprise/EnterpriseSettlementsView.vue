<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Download, RefreshCw } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { exportEnterpriseTransactions, listEnterpriseSettlements } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseSettlement } from '@/types/enterprise'
import { formatDateTime, formatMoney } from '@/utils/format'

const records = ref<EnterpriseSettlement[]>([])
const page = ref(1)
const total = ref(0)
async function load() { try { const result = await listEnterpriseSettlements(page.value); records.value = result.records; total.value = result.total } catch (error) { ElMessage.error(apiErrorMessage(error, '企业结算加载失败')) } }
async function exportTransactions() {
  try {
    const blob = await exportEnterpriseTransactions()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'enterprise-transactions.csv'
    link.click()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '交易明细导出失败'))
  }
}
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="enterprise-settlements-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          SETTLEMENTS
        </p><h1 id="enterprise-settlements-title">
          企业结算
        </h1>
      </div><div class="heading-actions">
        <el-button :icon="RefreshCw" circle title="刷新" @click="load" /><el-button @click="exportTransactions">
          <Download :size="17" />导出交易明细
        </el-button>
      </div>
    </header><div class="table-scroll-region">
      <el-table :data="records">
        <el-table-column prop="settlementNo" label="结算编号" min-width="220" /><el-table-column prop="batchNo" label="批次号" min-width="200" /><el-table-column label="金额" width="140">
          <template #default="scope">
            <strong class="order-amount">{{ formatMoney(scope.row.amount) }}</strong>
          </template>
        </el-table-column><el-table-column prop="status" label="状态" width="120" /><el-table-column label="生成时间" min-width="170">
          <template #default="scope">
            {{ formatDateTime(scope.row.createdAt) }}
          </template>
        </el-table-column>
      </el-table>
    </div><div class="simple-pagination">
      <el-button :disabled="page <= 1" @click="page--; load()">
        上一页
      </el-button><span>第 {{ page }} 页 · 共 {{ total }} 条</span><el-button :disabled="page * 20 >= total" @click="page++; load()">
        下一页
      </el-button>
    </div>
  </section>
</template>

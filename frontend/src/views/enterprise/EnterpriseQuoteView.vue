<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Calculator, Plus, Trash2 } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { quoteEnterpriseBatch } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseQuote } from '@/types/enterprise'
import { formatMoney, formatRate } from '@/utils/format'

const rows = reactive([{ cardProductCode: 'JD_ECARD', faceValue: 100, quantity: 1 }])
const result = ref<EnterpriseQuote>()
const loading = ref(false)

function addRow() { rows.push({ cardProductCode: '', faceValue: 100, quantity: 1 }) }
function removeRow(index: number) { if (rows.length > 1) rows.splice(index, 1) }
async function quote() {
  loading.value = true
  try { result.value = await quoteEnterpriseBatch(rows) }
  catch (error) { ElMessage.error(apiErrorMessage(error, '批量报价失败')) }
  finally { loading.value = false }
}
</script>

<template>
  <section class="work-view" aria-labelledby="enterprise-quote-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          BULK QUOTE
        </p><h1 id="enterprise-quote-title">
          企业批量报价
        </h1>
      </div><el-button type="primary" :loading="loading" @click="quote">
        <Calculator :size="17" />计算报价
      </el-button>
    </header>
    <div class="enterprise-entry-list">
      <div v-for="(row, index) in rows" :key="index" class="enterprise-entry-row quote-entry-row">
        <label>卡种编码<el-input v-model="row.cardProductCode" placeholder="如 JD_ECARD" /></label>
        <label>面值<el-input-number v-model="row.faceValue" :min="0.01" :precision="2" /></label>
        <label>数量<el-input-number v-model="row.quantity" :min="1" :max="1000" /></label>
        <el-button :icon="Trash2" circle title="删除" :disabled="rows.length === 1" @click="removeRow(index)" />
      </div>
    </div>
    <el-button class="text-command" text @click="addRow">
      <Plus :size="17" />增加报价项
    </el-button>
    <template v-if="result">
      <div class="summary-strip enterprise-quote-summary">
        <div><span>卡券数量</span><strong>{{ result.totalQuantity }}</strong></div>
        <div><span>总面值</span><strong>{{ formatMoney(result.totalFaceValue) }}</strong></div>
        <div><span>预计回收</span><strong>{{ formatMoney(result.estimatedAmount) }}</strong></div>
      </div>
      <div class="table-scroll-region">
        <el-table :data="result.items">
          <el-table-column prop="cardProductCode" label="卡种" min-width="150" /><el-table-column label="面值" width="120">
            <template #default="scope">
              {{ formatMoney(scope.row.faceValue) }}
            </template>
          </el-table-column><el-table-column prop="quantity" label="数量" width="90" /><el-table-column label="回收率" width="110">
            <template #default="scope">
              {{ scope.row.recoveryRate ? formatRate(scope.row.recoveryRate) : '-' }}
            </template>
          </el-table-column><el-table-column label="预计金额" width="130">
            <template #default="scope">
              {{ scope.row.estimatedAmount != null ? formatMoney(scope.row.estimatedAmount) : '-' }}
            </template>
          </el-table-column><el-table-column prop="failureReason" label="说明" min-width="180" />
        </el-table>
      </div>
    </template>
  </section>
</template>

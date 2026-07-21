<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Eye, Plus, RefreshCw } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

import { getEnterpriseBatch, listEnterpriseBatches } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseBatch } from '@/types/enterprise'
import { formatDateTime, formatMoney, formatRate } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const records = ref<EnterpriseBatch[]>([])
const loading = ref(false)
const detail = ref<EnterpriseBatch>()
const detailOpen = ref(false)
const page = ref(1)
const total = ref(0)

async function load() {
  loading.value = true
  try { const result = await listEnterpriseBatches(page.value); records.value = result.records; total.value = result.total }
  catch (error) { ElMessage.error(apiErrorMessage(error, '批次加载失败')) }
  finally { loading.value = false }
}
async function openDetail(id: number) {
  try { detail.value = await getEnterpriseBatch(id); detailOpen.value = true; if (route.params.batchId !== String(id)) await router.replace(`/enterprise/batches/${id}`) }
  catch (error) { ElMessage.error(apiErrorMessage(error, '批次详情加载失败')) }
}
async function closeDetail() { detailOpen.value = false; if (route.params.batchId) await router.replace('/enterprise/batches') }
onMounted(async () => { await load(); if (route.params.batchId) await openDetail(Number(route.params.batchId)) })
</script>

<template>
  <section class="work-view" aria-labelledby="batch-list-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          BATCHES
        </p><h1 id="batch-list-title">
          企业批次
        </h1>
      </div><div class="heading-actions">
        <el-button :icon="RefreshCw" circle title="刷新" @click="load" /><RouterLink to="/enterprise/batches/create">
          <el-button type="primary">
            <Plus :size="17" />创建批次
          </el-button>
        </RouterLink>
      </div>
    </header>
    <div class="table-scroll-region">
      <el-table v-loading="loading" :data="records" empty-text="暂无批次">
        <el-table-column prop="batchNo" label="批次号" min-width="210" /><el-table-column prop="sourceType" label="来源" width="90" /><el-table-column label="处理结果" min-width="150">
          <template #default="scope">
            <span class="batch-result-count"><b>{{ scope.row.successCount }}</b> 成功 / <b>{{ scope.row.failedCount }}</b> 失败</span>
          </template>
        </el-table-column><el-table-column label="预计金额" width="130">
          <template #default="scope">
            {{ formatMoney(scope.row.estimatedAmount) }}
          </template>
        </el-table-column><el-table-column prop="status" label="状态" width="150" /><el-table-column label="提交时间" min-width="170">
          <template #default="scope">
            {{ formatDateTime(scope.row.submittedAt) }}
          </template>
        </el-table-column><el-table-column label="操作" width="90" fixed="right">
          <template #default="scope">
            <el-button text type="primary" @click="openDetail(scope.row.id)">
              <Eye :size="16" />详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="simple-pagination">
      <el-button :disabled="page <= 1" @click="page--; load()">
        上一页
      </el-button><span>第 {{ page }} 页 · 共 {{ total }} 条</span><el-button :disabled="page * 20 >= total" @click="page++; load()">
        下一页
      </el-button>
    </div>
    <el-drawer v-model="detailOpen" class="operations-drawer" size="min(760px, 100vw)" title="批次详情" @closed="closeDetail">
      <template v-if="detail">
        <div class="summary-strip batch-detail-summary">
          <div><span>总数</span><strong>{{ detail.totalCount }}</strong></div><div><span>成功</span><strong>{{ detail.successCount }}</strong></div><div><span>失败</span><strong>{{ detail.failedCount }}</strong></div><div><span>预计金额</span><strong>{{ formatMoney(detail.estimatedAmount) }}</strong></div>
        </div><dl class="operations-facts">
          <div><dt>批次号</dt><dd>{{ detail.batchNo }}</dd></div><div><dt>幂等键</dt><dd>{{ detail.idempotencyKey }}</dd></div><div><dt>来源</dt><dd>{{ detail.sourceType }}</dd></div>
        </dl><div class="table-scroll-region">
          <el-table :data="detail.items">
            <el-table-column prop="rowNo" label="#" width="60" /><el-table-column prop="productCode" label="卡种" min-width="130" /><el-table-column prop="cardNoMasked" label="卡号" min-width="160" /><el-table-column label="面值" width="100">
              <template #default="scope">
                {{ formatMoney(scope.row.faceValue) }}
              </template>
            </el-table-column><el-table-column label="回收率" width="100">
              <template #default="scope">
                {{ scope.row.recoveryRate ? formatRate(scope.row.recoveryRate) : '-' }}
              </template>
            </el-table-column><el-table-column prop="status" label="结果" width="100" /><el-table-column prop="failureReason" label="失败原因" min-width="180" />
          </el-table>
        </div>
      </template>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RefreshCw } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { listEnterpriseApiLogs } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseApiLog } from '@/types/enterprise'
import { formatDateTime } from '@/utils/format'

const records = ref<EnterpriseApiLog[]>([])
const page = ref(1)
const total = ref(0)
async function load() { try { const result = await listEnterpriseApiLogs(page.value); records.value = result.records; total.value = result.total } catch (error) { ElMessage.error(apiErrorMessage(error, '调用日志加载失败')) } }
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="api-logs-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          REQUEST LOGS
        </p><h1 id="api-logs-title">
          API 调用日志
        </h1>
      </div><el-button :icon="RefreshCw" circle title="刷新" @click="load" />
    </header><div class="table-scroll-region">
      <el-table :data="records">
        <el-table-column label="时间" min-width="170">
          <template #default="scope">
            {{ formatDateTime(scope.row.createdAt) }}
          </template>
        </el-table-column><el-table-column prop="requestMethod" label="方法" width="90" /><el-table-column prop="requestPath" label="路径" min-width="250" /><el-table-column prop="requestIp" label="来源 IP" min-width="140" /><el-table-column prop="responseStatus" label="HTTP" width="90" /><el-table-column prop="resultCode" label="结果" min-width="180" /><el-table-column label="耗时" width="100">
          <template #default="scope">
            {{ scope.row.durationMs }} ms
          </template>
        </el-table-column><el-table-column prop="requestId" label="Request ID" min-width="220" />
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

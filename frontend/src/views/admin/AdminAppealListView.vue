<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { MessageSquareWarning, RefreshCw } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import { listAppeals, reviewAppeal } from '@/api/risk'
import type { Appeal, AppealDecision } from '@/types/risk'
import { formatDateTime } from '@/utils/format'

const records = ref<Appeal[]>([])
const status = ref('PENDING')
const loading = ref(true)
const error = ref('')
const total = ref(0)
const dialogVisible = ref(false)
const submitting = ref(false)
const selected = ref<Appeal>()
const form = reactive<{ result: AppealDecision; remark: string }>({ result: 'APPROVED', remark: '' })

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listAppeals({ ...(status.value ? { status: status.value } : {}), page: 1, pageSize: 100 })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单申诉加载失败')
  } finally {
    loading.value = false
  }
}

function openReview(value: unknown) {
  const appeal = value as Appeal
  selected.value = appeal
  form.result = 'APPROVED'
  form.remark = ''
  dialogVisible.value = true
}

async function submit() {
  if (!selected.value) return
  submitting.value = true
  try {
    await reviewAppeal(selected.value.id, { result: form.result, ...(form.remark.trim() ? { remark: form.remark.trim() } : {}) })
    ElMessage.success('订单申诉已处理')
    dialogVisible.value = false
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '订单申诉处理失败'))
  } finally {
    submitting.value = false
  }
}

watch(status, load)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="appeal-list-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ORDER APPEALS
        </p><h1 id="appeal-list-title">
          订单申诉
        </h1>
      </div><el-button :icon="RefreshCw" circle aria-label="刷新订单申诉" @click="load" />
    </header>
    <div class="admin-order-filters">
      <select v-model="status" class="native-select" aria-label="申诉状态">
        <option value="">
          全部状态
        </option><option value="PENDING">
          待处理
        </option><option value="RESOLVED">
          已处理
        </option>
      </select><span>共 {{ total }} 条</span>
    </div>
    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有订单申诉" />
    <div v-else class="table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="orderId" label="订单 ID" width="110" /><el-table-column prop="userId" label="用户 ID" width="110" /><el-table-column prop="reason" label="申诉原因" min-width="260" /><el-table-column prop="status" label="状态" width="110" /><el-table-column prop="result" label="处理结果" width="120" /><el-table-column label="提交时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.createdAt) }}
          </template>
        </el-table-column><el-table-column label="操作" width="100" fixed="right">
          <template #default="scope">
            <el-button v-if="scope.row.status === 'PENDING'" text type="primary" @click="openReview(scope.row)">
              处理
            </el-button><RouterLink v-else class="text-command" :to="`/admin/orders/${scope.row.orderId}`">
              订单
            </RouterLink>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" title="处理订单申诉" width="min(520px, calc(100vw - 32px))">
      <div v-if="selected" class="appeal-review-context">
        <MessageSquareWarning :size="18" /><span>{{ selected.reason }}</span>
      </div>
      <div class="risk-review-form">
        <label for="appeal-result">处理结果</label><select id="appeal-result" v-model="form.result" class="native-select">
          <option value="APPROVED">
            通过并重新风控
          </option><option value="REJECTED">
            驳回申诉
          </option><option value="CLOSED">
            关闭订单
          </option>
        </select><label for="appeal-remark">处理备注</label><el-input id="appeal-remark" v-model="form.remark" type="textarea" :rows="4" maxlength="500" show-word-limit />
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">
          取消
        </el-button><el-button type="primary" :loading="submitting" @click="submit">
          确认处理
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { Check, RotateCcw, X } from '@lucide/vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import { listIdentityReviews, reviewIdentity } from '@/api/user'
import type { IdentityStatus, IdentityVerification } from '@/types/auth'
import { formatDateTime } from '@/utils/format'

type ReviewStatus = Exclude<IdentityStatus, 'NOT_SUBMITTED'>

const status = ref<ReviewStatus>('PENDING')
const loading = ref(true)
const error = ref('')
const records = ref<IdentityVerification[]>([])
const rejectDialogOpen = ref(false)
const rejectRemark = ref('')
const selected = ref<IdentityVerification | null>(null)
const saving = ref(false)

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已拒绝', value: 'REJECTED' },
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    records.value = await listIdentityReviews(status.value)
  } catch (reason) {
    error.value = apiErrorMessage(reason, '审核列表加载失败')
  } finally {
    loading.value = false
  }
}

async function approve(record: IdentityVerification) {
  try {
    await ElMessageBox.confirm(`确认通过 ${record.realName} 的实名认证？`, '通过实名认证', {
      confirmButtonText: '通过',
      cancelButtonText: '取消',
      type: 'success',
    })
    await reviewIdentity(record.id!, 'APPROVED')
    ElMessage.success('实名认证已通过')
    await load()
  } catch (reason) {
    if (reason !== 'cancel' && reason !== 'close') ElMessage.error(apiErrorMessage(reason))
  }
}

function openReject(record: IdentityVerification) {
  selected.value = record
  rejectRemark.value = ''
  rejectDialogOpen.value = true
}

async function reject() {
  if (!selected.value?.id || !rejectRemark.value.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }
  saving.value = true
  try {
    await reviewIdentity(selected.value.id, 'REJECTED', rejectRemark.value.trim())
    rejectDialogOpen.value = false
    ElMessage.success('实名认证已拒绝')
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason))
  } finally {
    saving.value = false
  }
}

watch(status, load)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="reviews-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          IDENTITY REVIEW
        </p><h1 id="reviews-title">
          实名认证审核
        </h1>
      </div><el-button :icon="RotateCcw" circle aria-label="刷新审核列表" @click="load" />
    </header>
    <div class="toolbar-line">
      <el-segmented v-model="status" :options="statusOptions" />
    </div>
    <el-skeleton v-if="loading" :rows="6" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有审核记录" />
    <div v-else class="table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="mobile" label="用户" width="140" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="idCardNo" label="身份证号" min-width="190" />
        <el-table-column label="提交时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.submittedAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="审核备注" min-width="180" />
        <el-table-column v-if="status === 'PENDING'" label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button
              text
              type="success"
              aria-label="通过实名认证"
              @click="approve(scope.row as IdentityVerification)"
            >
              <Check :size="17" />
            </el-button>
            <el-button
              text
              type="danger"
              aria-label="拒绝实名认证"
              @click="openReject(scope.row as IdentityVerification)"
            >
              <X :size="17" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="rejectDialogOpen" title="拒绝实名认证" width="min(520px, calc(100vw - 32px))">
      <el-input v-model="rejectRemark" type="textarea" :rows="4" maxlength="255" show-word-limit placeholder="请输入拒绝原因" />
      <template #footer>
        <el-button @click="rejectDialogOpen = false">
          取消
        </el-button><el-button type="danger" :loading="saving" @click="reject">
          确认拒绝
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

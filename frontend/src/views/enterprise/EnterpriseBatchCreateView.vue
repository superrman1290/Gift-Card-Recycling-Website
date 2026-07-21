<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { FileSpreadsheet, Plus, Send, Trash2, Upload } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

import { createEnterpriseBatch, importEnterpriseBatch } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'

const router = useRouter()
const mode = ref<'manual' | 'file'>('manual')
const batchNo = ref(`ENT-${new Date().toISOString().slice(0, 10).replace(/-/g, '')}-001`)
const idempotencyKey = ref(`batch-${crypto.randomUUID()}`)
const rows = reactive([{ cardProductCode: 'JD_ECARD', cardNo: '', cardPassword: '', faceValue: 100 }])
const file = ref<File>()
const submitting = ref(false)
const canSubmit = computed(() => batchNo.value.trim() && idempotencyKey.value.trim() && (mode.value === 'file' ? file.value : rows.length))

function addRow() { rows.push({ cardProductCode: 'JD_ECARD', cardNo: '', cardPassword: '', faceValue: 100 }) }
function chooseFile(event: Event) { file.value = (event.target as HTMLInputElement).files?.[0] }
async function submit() {
  if (!canSubmit.value) return
  submitting.value = true
  try {
    const result = mode.value === 'file' && file.value
      ? await importEnterpriseBatch(batchNo.value, idempotencyKey.value, file.value)
      : await createEnterpriseBatch({ batchNo: batchNo.value, idempotencyKey: idempotencyKey.value, cards: rows })
    ElMessage.success(`批次已处理：成功 ${result.successCount}，失败 ${result.failedCount}`)
    await router.push(`/enterprise/batches/${result.id}`)
  } catch (error) { ElMessage.error(apiErrorMessage(error, '批次提交失败')) }
  finally { submitting.value = false }
}
</script>

<template>
  <section class="work-view" aria-labelledby="batch-create-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          NEW BATCH
        </p><h1 id="batch-create-title">
          创建企业批次
        </h1>
      </div>
    </header>
    <div class="operations-view-switch">
      <button :class="{ active: mode === 'manual' }" @click="mode = 'manual'">
        手工录入
      </button><button :class="{ active: mode === 'file' }" @click="mode = 'file'">
        CSV / Excel
      </button>
    </div>
    <div class="enterprise-batch-meta">
      <label>批次号<el-input v-model="batchNo" maxlength="80" /></label><label>幂等键<el-input v-model="idempotencyKey" maxlength="128" /></label>
    </div>
    <template v-if="mode === 'manual'">
      <div class="enterprise-entry-list">
        <div v-for="(row, index) in rows" :key="index" class="enterprise-entry-row batch-entry-row">
          <label>卡种编码<el-input v-model="row.cardProductCode" /></label>
          <label>卡号<el-input v-model="row.cardNo" :name="`enterprise-card-${index}`" autocomplete="off" /></label>
          <label>卡密<el-input v-model="row.cardPassword" :name="`enterprise-secret-${index}`" type="password" autocomplete="new-password" /></label>
          <label>面值<el-input-number v-model="row.faceValue" :min="0.01" :precision="2" /></label>
          <el-button :icon="Trash2" circle title="删除" :disabled="rows.length === 1" @click="rows.splice(index, 1)" />
        </div>
      </div>
      <el-button text @click="addRow">
        <Plus :size="17" />增加卡券
      </el-button>
    </template>
    <div v-else class="enterprise-file-drop">
      <FileSpreadsheet :size="32" />
      <strong>{{ file?.name || '选择 CSV、XLS 或 XLSX 文件' }}</strong>
      <span>列顺序：cardProductCode、cardNo、cardPassword、faceValue</span>
      <label class="file-command"><Upload :size="17" />选择文件<input type="file" accept=".csv,.xls,.xlsx" @change="chooseFile"></label>
    </div>
    <div class="batch-submit-bar">
      <span>相同批次号、幂等键或文件将返回首次处理结果</span><el-button type="primary" :disabled="!canSubmit" :loading="submitting" @click="submit">
        <Send :size="17" />提交批次
      </el-button>
    </div>
  </section>
</template>

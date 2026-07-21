<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { BadgeCheck, Clock3, RotateCcw } from '@lucide/vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import { getIdentity, submitIdentity } from '@/api/user'
import type { IdentityStatus, IdentityVerification } from '@/types/auth'

const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const identity = ref<IdentityVerification | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({
  realName: '',
  idCardNo: '',
  idCardFrontFileId: null as number | null,
  idCardBackFileId: null as number | null,
})

const rules: FormRules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 64, message: '请输入正确的姓名', trigger: 'blur' },
  ],
  idCardNo: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^\d{17}[\dXx]$/, message: '请输入正确的 18 位身份证号', trigger: 'blur' },
  ],
}

const statusMeta: Record<IdentityStatus, { label: string; type: 'info' | 'warning' | 'success' | 'danger' }> = {
  NOT_SUBMITTED: { label: '未提交', type: 'info' },
  PENDING: { label: '审核中', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '未通过', type: 'danger' },
}

const canSubmit = computed(() => ['NOT_SUBMITTED', 'REJECTED'].includes(identity.value?.status ?? 'NOT_SUBMITTED'))

async function load() {
  loading.value = true
  error.value = ''
  try {
    identity.value = await getIdentity()
    if (identity.value.realName) form.realName = identity.value.realName
  } catch (reason) {
    error.value = apiErrorMessage(reason, '实名认证信息加载失败')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!(await formRef.value?.validate())) return
  submitting.value = true
  try {
    identity.value = await submitIdentity({
      realName: form.realName,
      idCardNo: form.idCardNo,
      ...(form.idCardFrontFileId ? { idCardFrontFileId: form.idCardFrontFileId } : {}),
      ...(form.idCardBackFileId ? { idCardBackFileId: form.idCardBackFileId } : {}),
    })
    form.idCardNo = ''
    ElMessage.success('实名认证已提交')
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '实名认证提交失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view narrow-view" aria-labelledby="identity-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          IDENTITY
        </p><h1 id="identity-title">
          实名认证
        </h1>
      </div>
      <el-tag v-if="identity" :type="statusMeta[identity.status].type" effect="light">
        {{ statusMeta[identity.status].label }}
      </el-tag>
    </header>
    <el-skeleton v-if="loading" :rows="5" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text @click="load">
          重新加载
        </el-button>
      </template>
    </el-alert>
    <template v-else-if="identity">
      <div v-if="identity.status !== 'NOT_SUBMITTED'" class="status-panel">
        <BadgeCheck v-if="identity.status === 'APPROVED'" :size="23" />
        <Clock3 v-else :size="23" />
        <div>
          <strong>{{ statusMeta[identity.status].label }}</strong>
          <p v-if="identity.idCardNo">
            {{ identity.realName }} · {{ identity.idCardNo }}
          </p>
          <p v-if="identity.rejectReason">
            {{ identity.rejectReason }}
          </p>
        </div>
      </div>
      <el-form v-if="canSubmit" ref="formRef" class="standard-form" :model="form" :rules="rules" label-width="120px" @submit.prevent="submit">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="64" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCardNo">
          <el-input v-model="form.idCardNo" maxlength="18" />
        </el-form-item>
        <el-form-item label="正面材料编号" prop="idCardFrontFileId">
          <el-input-number v-model="form.idCardFrontFileId" :min="1" :controls="false" placeholder="选填" />
        </el-form-item>
        <el-form-item label="背面材料编号" prop="idCardBackFileId">
          <el-input-number v-model="form.idCardBackFileId" :min="1" :controls="false" placeholder="选填" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="submitting">
            <RotateCcw v-if="identity.status === 'REJECTED'" :size="17" />
            {{ identity.status === 'REJECTED' ? '重新提交' : '提交审核' }}
          </el-button>
        </el-form-item>
      </el-form>
    </template>
  </section>
</template>

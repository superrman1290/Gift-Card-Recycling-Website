<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { CreditCard, Plus, Star, Trash2 } from '@lucide/vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import {
  createPaymentAccount,
  deletePaymentAccount,
  listPaymentAccounts,
  setDefaultPaymentAccount,
} from '@/api/user'
import type { PaymentAccount, PaymentAccountType } from '@/types/auth'

const loading = ref(true)
const error = ref('')
const accounts = ref<PaymentAccount[]>([])
const dialogOpen = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ accountType: 'ALIPAY' as PaymentAccountType, accountName: '', accountNo: '' })

const rules: FormRules = {
  accountType: [{ required: true, message: '请选择账户类型', trigger: 'change' }],
  accountName: [{ required: true, message: '请输入实名姓名', trigger: 'blur' }],
  accountNo: [
    { required: true, message: '请输入收款账号', trigger: 'blur' },
    { min: 5, max: 128, message: '请输入正确的收款账号', trigger: 'blur' },
  ],
}

const typeLabels: Record<PaymentAccountType, string> = {
  BANK_CARD: '银行卡',
  ALIPAY: '支付宝',
  WECHAT: '微信',
}
const accountTypeOptions = [
  { label: '银行卡', value: 'BANK_CARD' },
  { label: '支付宝', value: 'ALIPAY' },
  { label: '微信', value: 'WECHAT' },
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    accounts.value = await listPaymentAccounts()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '收款账户加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { accountType: 'ALIPAY', accountName: '', accountNo: '' })
  dialogOpen.value = true
}

async function create() {
  if (!(await formRef.value?.validate())) return
  saving.value = true
  try {
    await createPaymentAccount(form)
    dialogOpen.value = false
    ElMessage.success('收款账户已添加')
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '收款账户添加失败'))
  } finally {
    saving.value = false
  }
}

async function makeDefault(account: PaymentAccount) {
  if (account.defaultAccount) return
  try {
    await setDefaultPaymentAccount(account.id)
    ElMessage.success('默认收款账户已更新')
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason))
  }
}

async function remove(account: PaymentAccount) {
  try {
    await ElMessageBox.confirm(`确认删除 ${typeLabels[account.accountType]} ${account.accountNo}？`, '删除收款账户', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deletePaymentAccount(account.id)
    ElMessage.success('收款账户已删除')
    await load()
  } catch (reason) {
    if (reason !== 'cancel' && reason !== 'close') ElMessage.error(apiErrorMessage(reason))
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="payment-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          PAYMENT ACCOUNTS
        </p><h1 id="payment-title">
          收款账户
        </h1>
      </div>
      <el-button type="primary" @click="openCreate">
        <Plus :size="17" />新增账户
      </el-button>
    </header>
    <el-skeleton v-if="loading" :rows="5" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text @click="load">
          重新加载
        </el-button>
      </template>
    </el-alert>
    <el-empty v-else-if="accounts.length === 0" description="暂无收款账户">
      <el-button type="primary" @click="openCreate">
        新增账户
      </el-button>
    </el-empty>
    <div v-else class="account-list">
      <article v-for="account in accounts" :key="account.id" class="account-row">
        <span class="account-icon"><CreditCard :size="21" /></span>
        <div><strong>{{ typeLabels[account.accountType] }}</strong><small>{{ account.accountName }} · {{ account.accountNo }}</small></div>
        <el-tag v-if="account.defaultAccount" type="success">
          默认
        </el-tag>
        <div class="row-actions">
          <el-tooltip content="设为默认" placement="top">
            <el-button text circle :disabled="account.defaultAccount" aria-label="设为默认" @click="makeDefault(account)">
              <Star :size="17" />
            </el-button>
          </el-tooltip>
          <el-tooltip content="删除" placement="top">
            <el-button text circle type="danger" aria-label="删除收款账户" @click="remove(account)">
              <Trash2 :size="17" />
            </el-button>
          </el-tooltip>
        </div>
      </article>
    </div>

    <el-dialog v-model="dialogOpen" title="新增收款账户" width="min(520px, calc(100vw - 32px))">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="账户类型" prop="accountType">
          <el-segmented v-model="form.accountType" :options="accountTypeOptions" />
        </el-form-item>
        <el-form-item label="账户姓名" prop="accountName">
          <el-input v-model="form.accountName" />
        </el-form-item>
        <el-form-item label="收款账号" prop="accountNo">
          <el-input v-model="form.accountNo" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">
          取消
        </el-button>
        <el-button type="primary" :loading="saving" @click="create">
          保存
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

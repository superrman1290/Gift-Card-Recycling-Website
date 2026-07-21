<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, LockKeyhole, Send, ShieldCheck } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

import { getQuote } from '@/api/catalog'
import { apiErrorMessage } from '@/api/http'
import { createOrder } from '@/api/orders'
import { getProfile, listPaymentAccounts } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import type { CardQuote } from '@/types/catalog'
import type { PaymentAccount, UserProfile } from '@/types/auth'
import type { CardSubmissionPayload, OrderSourceType } from '@/types/orders'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const quote = ref<CardQuote>()
const profile = ref<UserProfile>()
const accounts = ref<PaymentAccount[]>([])
const paymentAccountId = ref<number>()
const sourceType = ref<OrderSourceType>('PERSONAL_PURCHASE')
const sourceDescription = ref('')
const cards = ref<CardSubmissionPayload[]>([])
const idempotencyKey = ref('')
const loading = ref(true)
const submitting = ref(false)
const error = ref('')

const eligible = computed(() => profile.value?.identityStatus === 'APPROVED' && accounts.value.length > 0)
const sourceOptions = [
  { label: '个人购买', value: 'PERSONAL_PURCHASE' },
  { label: '员工福利', value: 'EMPLOYEE_BENEFIT' },
  { label: '他人赠送', value: 'GIFT' },
  { label: '其他', value: 'OTHER' },
]

function newIdempotencyKey() {
  idempotencyKey.value = `user-${authStore.user?.id ?? 'unknown'}-order-${crypto.randomUUID()}`
}

async function load() {
  const quoteId = Number(route.query.quoteId)
  if (!Number.isInteger(quoteId) || quoteId <= 0) {
    error.value = '请先获取有效报价'
    loading.value = false
    return
  }
  loading.value = true
  error.value = ''
  try {
    const [quoteData, profileData, accountData] = await Promise.all([
      getQuote(quoteId),
      getProfile(),
      listPaymentAccounts(),
    ])
    quote.value = quoteData
    profile.value = profileData
    accounts.value = accountData
    paymentAccountId.value = accountData.find((account) => account.defaultAccount)?.id ?? accountData[0]?.id
    cards.value = Array.from({ length: quoteData.quantity }, () => ({
      cardNo: '',
      cardPassword: '',
      faceValue: Number(quoteData.faceValue),
    }))
    newIdempotencyKey()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '订单提交信息加载失败')
  } finally {
    loading.value = false
  }
}

function validate(): boolean {
  if (!quote.value?.valid) {
    ElMessage.warning('报价已过期，请重新获取')
    return false
  }
  if (profile.value?.identityStatus !== 'APPROVED') {
    ElMessage.warning('请先完成实名认证')
    return false
  }
  if (!paymentAccountId.value) {
    ElMessage.warning('请先绑定收款账户')
    return false
  }
  if (cards.value.some((card) => card.cardNo.trim().length < 6 || card.cardPassword.trim().length < 4)) {
    ElMessage.warning('请完整填写每张卡券的卡号和卡密')
    return false
  }
  return true
}

async function submit() {
  if (!quote.value || !validate()) return
  submitting.value = true
  try {
    const order = await createOrder({
      quoteId: quote.value.quoteId,
      cardProductId: quote.value.cardProductId,
      cards: cards.value.map((card) => ({ ...card })),
      paymentAccountId: paymentAccountId.value!,
      sourceType: sourceType.value,
      ...(sourceDescription.value.trim()
        ? { sourceDescription: sourceDescription.value.trim() }
        : {}),
      idempotencyKey: idempotencyKey.value,
    })
    cards.value.forEach((card) => {
      card.cardNo = ''
      card.cardPassword = ''
    })
    ElMessage.success('卡券已提交')
    await router.replace(`/user/orders/${order.id}`)
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '订单提交失败，请使用当前页面重试'))
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view order-submit" aria-labelledby="submit-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          CARD SUBMISSION
        </p><h1 id="submit-title">
          提交卡券
        </h1>
      </div>
      <RouterLink class="text-command" to="/cards">
        <ArrowLeft :size="17" />返回卡券目录
      </RouterLink>
    </header>

    <el-skeleton v-if="loading" :rows="10" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <RouterLink class="text-command" to="/quote">
          重新获取报价
        </RouterLink>
      </template>
    </el-alert>
    <template v-else-if="quote">
      <el-alert v-if="!quote.valid" title="报价已失效，请重新获取报价后提交" type="warning" show-icon />
      <el-alert
        v-else-if="profile?.identityStatus !== 'APPROVED'"
        title="实名认证通过后才能提交卡券"
        type="warning"
        show-icon
      >
        <template #default>
          <RouterLink class="text-command" to="/user/identity">
            前往实名认证
          </RouterLink>
        </template>
      </el-alert>
      <el-alert v-else-if="accounts.length === 0" title="请先绑定收款账户" type="warning" show-icon>
        <template #default>
          <RouterLink class="text-command" to="/user/payment-accounts">
            管理收款账户
          </RouterLink>
        </template>
      </el-alert>

      <div class="submit-layout">
        <form class="card-entry-form" @submit.prevent="submit">
          <section v-for="(card, index) in cards" :key="index" class="card-entry-row">
            <header><span>卡券 {{ index + 1 }}</span><strong>¥{{ formatMoney(card.faceValue) }}</strong></header>
            <div class="card-entry-fields">
              <label :for="`card-no-${index}`">卡号</label>
              <el-input
                :id="`card-no-${index}`"
                v-model="card.cardNo"
                :name="`gift-card-number-${index}`"
                maxlength="128"
                autocomplete="off"
                placeholder="请输入卡号"
              />
              <label :for="`card-password-${index}`">卡密</label>
              <el-input
                :id="`card-password-${index}`"
                v-model="card.cardPassword"
                :name="`gift-card-password-${index}`"
                type="password"
                show-password
                maxlength="256"
                autocomplete="new-password"
                placeholder="请输入卡密"
              />
            </div>
          </section>
        </form>

        <aside class="order-confirmation">
          <div class="order-confirmation__product">
            <img v-if="quote.imageUrl" :src="quote.imageUrl" :alt="quote.cardProductName">
            <div><span>{{ quote.quoteNo }}</span><h2>{{ quote.cardProductName }}</h2></div>
          </div>
          <dl>
            <div><dt>卡券</dt><dd>¥{{ formatMoney(quote.faceValue) }} × {{ quote.quantity }}</dd></div>
            <div><dt>回收率</dt><dd>{{ (Number(quote.recoveryRate) * 100).toFixed(2) }}%</dd></div>
            <div>
              <dt>预计回收</dt><dd class="order-amount">
                ¥{{ formatMoney(quote.estimatedAmount) }}
              </dd>
            </div>
          </dl>
          <label for="payment-account">收款账户</label>
          <select id="payment-account" v-model.number="paymentAccountId" class="native-select" :disabled="accounts.length === 0">
            <option v-for="account in accounts" :key="account.id" :value="account.id">
              {{ account.accountType }} · {{ account.accountNo }}
            </option>
          </select>
          <label>卡券来源</label>
          <el-segmented v-model="sourceType" :options="sourceOptions" />
          <label for="source-description">来源说明</label>
          <el-input id="source-description" v-model="sourceDescription" type="textarea" :rows="3" maxlength="500" show-word-limit />
          <div class="secure-submit-note">
            <LockKeyhole :size="17" /><span>卡号卡密将加密保存</span>
          </div>
          <el-button type="primary" :loading="submitting" :disabled="!eligible || !quote.valid" @click="submit">
            <Send :size="17" />确认提交
          </el-button>
          <div class="submission-assurance">
            <ShieldCheck :size="16" />提交后仅显示脱敏卡号
          </div>
        </aside>
      </div>
    </template>
  </section>
</template>

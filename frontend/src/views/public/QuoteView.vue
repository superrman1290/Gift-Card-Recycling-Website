<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { CheckCircle2, Clock3, RefreshCw, Send, TicketPercent } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'

import { createQuote, listCardProducts } from '@/api/catalog'
import { apiErrorMessage } from '@/api/http'
import type { CardProduct, CardQuote } from '@/types/catalog'

const route = useRoute()
const router = useRouter()
const products = ref<CardProduct[]>([])
const productId = ref<number>()
const faceValue = ref<number>()
const quantity = ref(1)
const quote = ref<CardQuote>()
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const now = ref(Date.now())
let timer: number | undefined

const product = computed(() => products.value.find((item) => item.id === productId.value))
const denominations = computed(() => product.value?.denominations ?? [])
const remainingSeconds = computed(() => {
  if (!quote.value) return 0
  return Math.max(0, Math.ceil((new Date(quote.value.expiresAt).getTime() - now.value) / 1000))
})
const countdown = computed(() => {
  const minutes = Math.floor(remainingSeconds.value / 60)
  const seconds = remainingSeconds.value % 60
  return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`
})
const quoteValid = computed(() => Boolean(quote.value?.valid && remainingSeconds.value > 0))

watch(productId, () => {
  if (!denominations.value.some((item) => Number(item.faceValue) === Number(faceValue.value))) {
    faceValue.value = Number(denominations.value[0]?.faceValue)
  }
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    products.value = await listCardProducts()
    const requestedProductId = Number(route.query.productId)
    productId.value = products.value.some((item) => item.id === requestedProductId)
      ? requestedProductId
      : products.value[0]?.id
    const requestedFaceValue = Number(route.query.faceValue)
    faceValue.value = denominations.value.some(
      (item) => Number(item.faceValue) === requestedFaceValue,
    )
      ? requestedFaceValue
      : Number(denominations.value[0]?.faceValue)
    quantity.value = Math.min(100, Math.max(1, Number(route.query.quantity) || 1))
    if (route.query.productId && faceValue.value) await submit()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '报价数据加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!productId.value || !faceValue.value) return
  submitting.value = true
  error.value = ''
  try {
    quote.value = await createQuote({
      cardProductId: productId.value,
      faceValue: faceValue.value,
      quantity: quantity.value,
    })
    now.value = Date.now()
    await router.replace({
      path: '/quote',
      query: {
        productId: productId.value.toString(),
        faceValue: faceValue.value.toString(),
        quantity: quantity.value.toString(),
      },
    })
  } catch (reason) {
    error.value = apiErrorMessage(reason, '暂时无法生成报价，请检查卡种与面值')
  } finally {
    submitting.value = false
  }
}

async function goToSubmission() {
  if (!quote.value || !quoteValid.value) return
  await router.push({ path: '/user/submit', query: { quoteId: quote.value.quoteId.toString() } })
}

onMounted(() => {
  timer = window.setInterval(() => (now.value = Date.now()), 1000)
  void load()
})
onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <section class="quote-page" aria-labelledby="quote-title">
    <header class="page-heading quote-page__heading">
      <div>
        <p class="eyebrow">
          LIVE QUOTE
        </p><h1 id="quote-title">
          卡券实时报价
        </h1>
      </div>
      <span class="page-status"><Clock3 :size="17" />报价默认保留 5 分钟</span>
    </header>

    <el-skeleton v-if="loading" :rows="9" animated />
    <template v-else>
      <el-alert v-if="error" class="quote-error" :title="error" type="error" show-icon />
      <div v-if="products.length" class="quote-layout">
        <form class="quote-workbench" @submit.prevent="submit">
          <h2>报价参数</h2>
          <label for="quote-product">卡种</label>
          <select id="quote-product" v-model.number="productId" class="native-select">
            <option v-for="item in products" :key="item.id" :value="item.id">
              {{ item.name }}
            </option>
          </select>
          <label>面值</label>
          <el-segmented
            v-model="faceValue"
            :options="denominations.map((item) => ({ label: `¥${Number(item.faceValue).toFixed(0)}`, value: Number(item.faceValue) }))"
          />
          <label for="quote-page-quantity">数量</label>
          <el-input-number id="quote-page-quantity" v-model="quantity" :min="1" :max="100" />
          <el-button native-type="submit" type="primary" :loading="submitting" :disabled="!faceValue">
            <TicketPercent :size="17" />{{ quote ? '重新报价' : '生成报价' }}
          </el-button>
        </form>

        <section class="quote-result" :class="{ 'quote-result--expired': quote && !quoteValid }">
          <template v-if="quote">
            <div class="quote-result__status">
              <CheckCircle2 v-if="quoteValid" :size="21" />
              <Clock3 v-else :size="21" />
              <span>{{ quoteValid ? '报价有效' : '报价已过期' }}</span>
              <strong>{{ countdown }}</strong>
            </div>
            <div class="quote-result__product">
              <img v-if="quote.imageUrl" :src="quote.imageUrl" :alt="quote.cardProductName">
              <div><span>{{ quote.quoteNo }}</span><h2>{{ quote.cardProductName }}</h2></div>
            </div>
            <dl class="quote-result__details">
              <div><dt>卡券面值</dt><dd>¥{{ Number(quote.faceValue).toFixed(2) }} × {{ quote.quantity }}</dd></div>
              <div><dt>回收率</dt><dd>{{ (Number(quote.recoveryRate) * 100).toFixed(2) }}%</dd></div>
              <div class="quote-result__amount">
                <dt>预计回收金额</dt><dd>¥{{ Number(quote.estimatedAmount).toFixed(2) }}</dd>
              </div>
            </dl>
            <p>{{ quoteValid ? '此金额已按当前回收率锁定，后续提交订单时将校验有效期。' : '请重新获取报价后再继续。' }}</p>
            <el-button v-if="quoteValid" type="primary" @click="goToSubmission">
              <Send :size="17" />提交卡券
            </el-button>
            <el-button v-if="!quoteValid" type="primary" @click="submit">
              <RefreshCw :size="17" />重新报价
            </el-button>
          </template>
          <el-empty v-else description="选择卡种、面值和数量后生成实时报价" />
        </section>
      </div>
      <el-empty v-else description="当前没有可报价的卡券" />
    </template>
  </section>
</template>

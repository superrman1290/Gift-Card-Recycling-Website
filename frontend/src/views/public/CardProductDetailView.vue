<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, ArrowRight, BadgeCheck, Building2, RefreshCw } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'

import { getCardProduct } from '@/api/catalog'
import { apiErrorMessage } from '@/api/http'
import type { CardProduct } from '@/types/catalog'

const route = useRoute()
const router = useRouter()
const product = ref<CardProduct>()
const faceValue = ref<number>()
const quantity = ref(1)
const loading = ref(true)
const error = ref('')

const selectedDenomination = computed(() =>
  product.value?.denominations.find((item) => Number(item.faceValue) === Number(faceValue.value)),
)
const estimatedAmount = computed(() => {
  if (!selectedDenomination.value) return 0
  return (
    Number(selectedDenomination.value.faceValue) *
    Number(selectedDenomination.value.recoveryRate) *
    quantity.value
  )
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    product.value = await getCardProduct(Number(route.params.cardProductId))
    faceValue.value = Number(product.value.denominations[0]?.faceValue)
  } catch (reason) {
    error.value = apiErrorMessage(reason, '卡券详情加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function goToQuote() {
  if (!product.value || !faceValue.value) return
  await router.push({
    path: '/quote',
    query: {
      productId: product.value.id.toString(),
      faceValue: faceValue.value.toString(),
      quantity: quantity.value.toString(),
    },
  })
}

onMounted(load)
</script>

<template>
  <section class="product-detail" aria-labelledby="product-title">
    <RouterLink class="back-link" to="/cards">
      <ArrowLeft :size="17" />返回卡券目录
    </RouterLink>
    <el-skeleton v-if="loading" :rows="10" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text type="primary" @click="load">
          <RefreshCw :size="16" />重新加载
        </el-button>
      </template>
    </el-alert>
    <template v-else-if="product">
      <div class="product-detail__grid">
        <div class="product-detail__media">
          <img v-if="product.imageUrl" :src="product.imageUrl" :alt="product.name">
          <span v-else>{{ product.name.slice(0, 1) }}</span>
        </div>
        <div class="product-detail__content">
          <p class="eyebrow">
            {{ product.categoryName }}
          </p>
          <h1 id="product-title">
            {{ product.name }}
          </h1>
          <p class="product-detail__description">
            {{ product.description }}
          </p>
          <dl class="product-facts">
            <div><dt><Building2 :size="17" />发行方</dt><dd>{{ product.issuer }}</dd></div>
            <div><dt><BadgeCheck :size="17" />回收方式</dt><dd>线上实时报价</dd></div>
          </dl>

          <div class="quote-fields">
            <label>选择面值</label>
            <el-empty
              v-if="product.denominations.length === 0"
              description="该卡种暂未配置可报价面值"
              :image-size="56"
            />
            <div v-else class="denomination-options">
              <button
                v-for="item in product.denominations"
                :key="item.id"
                type="button"
                :class="{ active: Number(faceValue) === Number(item.faceValue) }"
                @click="faceValue = Number(item.faceValue)"
              >
                <strong>¥{{ Number(item.faceValue).toFixed(0) }}</strong>
                <span>{{ (Number(item.recoveryRate) * 100).toFixed(1) }}%</span>
              </button>
            </div>
            <label for="quote-quantity">卡券数量</label>
            <el-input-number id="quote-quantity" v-model="quantity" :min="1" :max="100" />
          </div>

          <div class="estimate-line">
            <span>当前预估回收</span>
            <strong>¥{{ estimatedAmount.toFixed(2) }}</strong>
          </div>
          <el-button class="primary-command" type="primary" :disabled="!faceValue" @click="goToQuote">
            获取 5 分钟实时报价 <ArrowRight :size="17" />
          </el-button>
        </div>
      </div>
      <section class="instructions-band" aria-labelledby="instructions-title">
        <h2 id="instructions-title">
          提交说明
        </h2>
        <p>{{ product.redemptionInstructions || '提交前请确认卡券信息完整、余额有效且未被绑定。' }}</p>
      </section>
    </template>
  </section>
</template>

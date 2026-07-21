<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { ArrowRight, RefreshCw, TicketPercent } from '@lucide/vue'

import { listCardCategories, listCardProducts } from '@/api/catalog'
import { apiErrorMessage } from '@/api/http'
import type { CardCategory, CardProduct } from '@/types/catalog'

const categories = ref<CardCategory[]>([])
const products = ref<CardProduct[]>([])
const selectedCategory = ref<number | undefined>()
const loading = ref(true)
const error = ref('')

async function loadCategories() {
  categories.value = await listCardCategories()
}

async function loadProducts() {
  loading.value = true
  error.value = ''
  try {
    products.value = await listCardProducts(selectedCategory.value)
  } catch (reason) {
    error.value = apiErrorMessage(reason, '卡券目录加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function bestRate(product: CardProduct): string {
  const rates = product.denominations
    .map((item) => Number(item.recoveryRate))
    .filter((rate) => Number.isFinite(rate) && rate > 0)
  if (rates.length === 0) return '待配置'
  return `最高 ${(Math.max(...rates) * 100).toFixed(1).replace(/\.0$/, '')}%`
}

watch(selectedCategory, loadProducts)
onMounted(async () => {
  try {
    await loadCategories()
  } catch (reason) {
    error.value = apiErrorMessage(reason, '卡券分类加载失败，请稍后重试')
  }
  await loadProducts()
})
</script>

<template>
  <section class="catalog-view" aria-labelledby="catalog-title">
    <header class="catalog-heading">
      <div>
        <p class="eyebrow">
          CARD CATALOG
        </p>
        <h1 id="catalog-title">
          选择要回收的卡券
        </h1>
        <p>按卡种与面值查看当前回收率，报价以提交时的实时结果为准。</p>
      </div>
      <RouterLink class="text-command" to="/quote">
        <TicketPercent :size="18" />直接报价
      </RouterLink>
    </header>

    <div class="catalog-filters" aria-label="卡券分类">
      <button
        type="button"
        :class="{ active: selectedCategory === undefined }"
        @click="selectedCategory = undefined"
      >
        全部卡券
      </button>
      <button
        v-for="category in categories"
        :key="category.id"
        type="button"
        :class="{ active: selectedCategory === category.id }"
        @click="selectedCategory = category.id"
      >
        {{ category.name }} <span>{{ category.productCount }}</span>
      </button>
    </div>

    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text type="primary" @click="loadProducts">
          <RefreshCw :size="16" />重新加载
        </el-button>
      </template>
    </el-alert>
    <el-empty v-else-if="products.length === 0" description="该分类暂时没有可报价卡券" />
    <div v-else class="product-grid">
      <RouterLink
        v-for="product in products"
        :key="product.id"
        class="product-card"
        :to="`/cards/${product.id}`"
      >
        <div class="product-card__media">
          <img v-if="product.imageUrl" :src="product.imageUrl" :alt="product.name">
          <span v-else>{{ product.name.slice(0, 1) }}</span>
        </div>
        <div class="product-card__body">
          <span>{{ product.categoryName }}</span>
          <h2>{{ product.name }}</h2>
          <p>{{ product.description || `${product.issuer}发行的礼品卡` }}</p>
          <div class="product-card__rates">
            <span>{{ product.denominations.length }} 个面值</span>
            <strong>{{ bestRate(product) }}</strong>
          </div>
          <div class="product-card__link">
            查看详情 <ArrowRight :size="17" />
          </div>
        </div>
      </RouterLink>
    </div>
  </section>
</template>

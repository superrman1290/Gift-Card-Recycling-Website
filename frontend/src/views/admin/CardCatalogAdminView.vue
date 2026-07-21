<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  CirclePlus,
  History,
  Pencil,
  Plus,
  RefreshCw,
  Settings2,
  TicketPercent,
} from '@lucide/vue'
import { ElMessage } from 'element-plus'

import {
  createCategory,
  createDenomination,
  createProduct,
  listAdminCategories,
  listAdminProducts,
  listRecoveryRateHistory,
  setCategoryEnabled,
  setDenominationEnabled,
  setProductEnabled,
  updateCategory,
  updateDenomination,
  updateProduct,
  upsertRecoveryRate,
} from '@/api/catalog'
import { apiErrorMessage } from '@/api/http'
import { formatDateTime } from '@/utils/format'
import type {
  CardCategory,
  CardDenomination,
  CardProduct,
  CategoryPayload,
  DenominationPayload,
  ProductPayload,
  RecoveryRateHistory,
  RecoveryRatePayload,
} from '@/types/catalog'

const activeTab = ref('products')
const categories = ref<CardCategory[]>([])
const products = ref<CardProduct[]>([])
const history = ref<RecoveryRateHistory[]>([])
const loading = ref(true)
const saving = ref(false)
const error = ref('')

const categoryDialogOpen = ref(false)
const editingCategoryId = ref<number>()
const categoryForm = reactive<CategoryPayload>({
  code: '', name: '', description: '', sortOrder: 10, enabled: true,
})

const productDialogOpen = ref(false)
const editingProductId = ref<number>()
const productForm = reactive<ProductPayload>({
  categoryId: 0,
  code: '',
  name: '',
  issuer: '',
  description: '',
  imageUrl: '',
  redemptionInstructions: '',
  sortOrder: 10,
  enabled: true,
})

const denominationDialogOpen = ref(false)
const editingDenominationId = ref<number>()
const denominationProductId = ref<number>()
const denominationForm = reactive<DenominationPayload>({ faceValue: 100, sortOrder: 10, enabled: true })

const rateDialogOpen = ref(false)
const rateDenomination = ref<CardDenomination>()
const rateProduct = ref<CardProduct>()
const rateForm = reactive<RecoveryRatePayload>({ recoveryRate: 0.9, enabled: true, changeReason: '' })

const enabledProducts = computed(() => products.value.filter((item) => item.enabled).length)
const denominationCount = computed(() => products.value.reduce((sum, item) => sum + item.denominations.length, 0))

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [categoryData, productData, historyData] = await Promise.all([
      listAdminCategories(), listAdminProducts(), listRecoveryRateHistory(),
    ])
    categories.value = categoryData
    products.value = productData
    history.value = historyData
  } catch (reason) {
    error.value = apiErrorMessage(reason, '卡券配置加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function openCategory(category?: CardCategory) {
  editingCategoryId.value = category?.id
  Object.assign(categoryForm, {
    code: category?.code ?? '',
    name: category?.name ?? '',
    description: category?.description ?? '',
    sortOrder: category?.sortOrder ?? 10,
    enabled: category?.enabled ?? true,
  })
  categoryDialogOpen.value = true
}

async function saveCategory() {
  if (!categoryForm.code.trim() || !categoryForm.name.trim()) {
    ElMessage.warning('请填写分类编码和名称')
    return
  }
  await withSaving(async () => {
    if (editingCategoryId.value) await updateCategory(editingCategoryId.value, categoryForm)
    else await createCategory(categoryForm)
    categoryDialogOpen.value = false
    ElMessage.success(editingCategoryId.value ? '分类已更新' : '分类已创建')
  })
}

function openProduct(product?: CardProduct) {
  editingProductId.value = product?.id
  Object.assign(productForm, {
    categoryId: product?.categoryId ?? categories.value[0]?.id ?? 0,
    code: product?.code ?? '',
    name: product?.name ?? '',
    issuer: product?.issuer ?? '',
    description: product?.description ?? '',
    imageUrl: product?.imageUrl ?? '',
    redemptionInstructions: product?.redemptionInstructions ?? '',
    sortOrder: product?.sortOrder ?? 10,
    enabled: product?.enabled ?? true,
  })
  productDialogOpen.value = true
}

async function saveProduct() {
  if (!productForm.categoryId || !productForm.code.trim() || !productForm.name.trim() || !productForm.issuer.trim()) {
    ElMessage.warning('请完整填写分类、编码、名称和发行方')
    return
  }
  await withSaving(async () => {
    if (editingProductId.value) await updateProduct(editingProductId.value, productForm)
    else await createProduct(productForm)
    productDialogOpen.value = false
    ElMessage.success(editingProductId.value ? '卡种已更新' : '卡种已创建')
  })
}

function openDenomination(product: CardProduct, denomination?: CardDenomination) {
  denominationProductId.value = product.id
  editingDenominationId.value = denomination?.id
  Object.assign(denominationForm, {
    faceValue: Number(denomination?.faceValue ?? 100),
    sortOrder: denomination?.sortOrder ?? product.denominations.length * 10 + 10,
    enabled: denomination?.enabled ?? true,
  })
  denominationDialogOpen.value = true
}

async function saveDenomination() {
  if (!denominationProductId.value || denominationForm.faceValue <= 0) return
  await withSaving(async () => {
    if (editingDenominationId.value) {
      await updateDenomination(editingDenominationId.value, denominationForm)
    } else {
      await createDenomination(denominationProductId.value!, denominationForm)
    }
    denominationDialogOpen.value = false
    ElMessage.success(editingDenominationId.value ? '面值已更新' : '面值已添加')
  })
}

function openRate(product: CardProduct, denomination: CardDenomination) {
  rateProduct.value = product
  rateDenomination.value = denomination
  Object.assign(rateForm, {
    recoveryRate: Number(denomination.recoveryRate ?? 0.9),
    enabled: denomination.recoveryRateId ? denomination.recoveryRateEnabled : true,
    changeReason: '',
  })
  rateDialogOpen.value = true
}

async function saveRate() {
  if (!rateDenomination.value || !rateForm.changeReason.trim()) {
    ElMessage.warning('请填写本次调整原因')
    return
  }
  await withSaving(async () => {
    await upsertRecoveryRate(rateDenomination.value!.id, rateForm)
    rateDialogOpen.value = false
    ElMessage.success('回收率已保存并记录历史')
  })
}

async function toggleCategory(category: CardCategory) {
  await changeStatus(() => setCategoryEnabled(category.id, category.enabled), category)
}

async function toggleProduct(product: CardProduct) {
  await changeStatus(() => setProductEnabled(product.id, product.enabled), product)
}

async function toggleDenomination(denomination: CardDenomination) {
  await changeStatus(() => setDenominationEnabled(denomination.id, denomination.enabled), denomination)
}

async function changeStatus(action: () => Promise<unknown>, record: { enabled: boolean }) {
  try {
    await action()
    ElMessage.success(record.enabled ? '已启用' : '已停用')
    await load()
  } catch (reason) {
    record.enabled = !record.enabled
    ElMessage.error(apiErrorMessage(reason))
  }
}

async function withSaving(action: () => Promise<void>) {
  saving.value = true
  try {
    await action()
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view catalog-admin" aria-labelledby="catalog-admin-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          CARD OPERATIONS
        </p><h1 id="catalog-admin-title">
          卡券配置
        </h1>
      </div>
      <el-tooltip content="刷新配置" placement="bottom">
        <el-button :icon="RefreshCw" circle aria-label="刷新卡券配置" @click="load" />
      </el-tooltip>
    </header>

    <div class="summary-strip admin-catalog-summary">
      <div><span>分类</span><strong>{{ categories.length }}</strong></div>
      <div><span>启用卡种</span><strong>{{ enabledProducts }}</strong></div>
      <div><span>已配置面值</span><strong>{{ denominationCount }}</strong></div>
      <div><span>费率变更</span><strong>{{ history.length }}</strong></div>
    </div>

    <el-alert v-if="error" class="admin-error" :title="error" type="error" show-icon />
    <div class="admin-tabs">
      <div class="admin-tabs__nav" role="tablist" aria-label="卡券配置视图">
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'products'"
          :class="{ active: activeTab === 'products' }"
          @click="activeTab = 'products'"
        >
          <Settings2 :size="16" />卡种与面值
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'categories'"
          :class="{ active: activeTab === 'categories' }"
          @click="activeTab = 'categories'"
        >
          <Settings2 :size="16" />分类
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'history'"
          :class="{ active: activeTab === 'history' }"
          @click="activeTab = 'history'"
        >
          <History :size="16" />费率历史
        </button>
      </div>

      <section v-if="activeTab === 'products'" class="admin-tab-panel" role="tabpanel">
        <div class="admin-toolbar">
          <span>管理面向用户展示的卡种、面值和逐面值回收率</span>
          <el-button type="primary" @click="openProduct()">
            <Plus :size="17" />新增卡种
          </el-button>
        </div>
        <el-skeleton v-if="loading" :rows="7" animated />
        <el-empty v-else-if="products.length === 0" description="暂无卡种配置" />
        <div v-else class="table-shell">
          <el-table :data="products" row-key="id">
            <el-table-column type="expand">
              <template #default="scope">
                <div class="denomination-panel">
                  <div class="denomination-panel__heading">
                    <strong>{{ scope.row.name }}的面值与回收率</strong>
                    <el-button size="small" @click="openDenomination(scope.row as CardProduct)">
                      <CirclePlus :size="16" />添加面值
                    </el-button>
                  </div>
                  <el-empty v-if="scope.row.denominations.length === 0" description="尚未配置面值" :image-size="56" />
                  <el-table v-else :data="scope.row.denominations" size="small">
                    <el-table-column label="面值" width="130">
                      <template #default="item">
                        ¥{{ Number(item.row.faceValue).toFixed(2) }}
                      </template>
                    </el-table-column>
                    <el-table-column label="回收率" width="130">
                      <template #default="item">
                        <span v-if="item.row.recoveryRate != null">{{ (Number(item.row.recoveryRate) * 100).toFixed(2) }}%</span>
                        <el-tag v-else type="warning" effect="plain">
                          待配置
                        </el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column label="面值状态" width="110">
                      <template #default="item">
                        <el-switch v-model="item.row.enabled" @change="toggleDenomination(item.row as CardDenomination)" />
                      </template>
                    </el-table-column>
                    <el-table-column label="费率状态" width="110">
                      <template #default="item">
                        <el-tag :type="item.row.recoveryRateEnabled ? 'success' : 'info'" effect="plain">
                          {{ item.row.recoveryRateEnabled ? '启用' : '停用' }}
                        </el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column label="操作" min-width="150">
                      <template #default="item">
                        <el-button text type="primary" @click="openRate(scope.row as CardProduct, item.row as CardDenomination)">
                          <TicketPercent :size="16" />配置费率
                        </el-button>
                        <el-button text @click="openDenomination(scope.row as CardProduct, item.row as CardDenomination)">
                          <Pencil :size="16" />编辑
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="code" label="编码" min-width="150" />
            <el-table-column prop="name" label="卡种" min-width="160" />
            <el-table-column prop="categoryName" label="分类" width="130" />
            <el-table-column prop="issuer" label="发行方" min-width="130" />
            <el-table-column label="面值" width="90">
              <template #default="scope">
                {{ scope.row.denominations.length }}
              </template>
            </el-table-column>
            <el-table-column label="启用" width="90">
              <template #default="scope">
                <el-switch v-model="scope.row.enabled" @change="toggleProduct(scope.row as CardProduct)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="scope">
                <el-tooltip content="编辑卡种">
                  <el-button text circle @click="openProduct(scope.row as CardProduct)">
                    <Pencil :size="17" />
                  </el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <section v-else-if="activeTab === 'categories'" class="admin-tab-panel" role="tabpanel">
        <div class="admin-toolbar">
          <span>停用分类后，其下全部卡种将从用户端隐藏</span>
          <el-button type="primary" @click="openCategory()">
            <Plus :size="17" />新增分类
          </el-button>
        </div>
        <el-skeleton v-if="loading" :rows="5" animated />
        <el-empty v-else-if="categories.length === 0" description="暂无分类配置" />
        <div v-else class="table-shell">
          <el-table :data="categories" row-key="id">
            <el-table-column prop="code" label="编码" min-width="160" />
            <el-table-column prop="name" label="名称" min-width="150" />
            <el-table-column prop="description" label="说明" min-width="240" />
            <el-table-column prop="productCount" label="卡种数" width="100" />
            <el-table-column label="启用" width="90">
              <template #default="scope">
                <el-switch v-model="scope.row.enabled" @change="toggleCategory(scope.row as CardCategory)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="scope">
                <el-button text circle @click="openCategory(scope.row as CardCategory)">
                  <Pencil :size="17" />
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <section v-else class="admin-tab-panel" role="tabpanel">
        <div class="admin-toolbar">
          <span>所有逐面值回收率变更均保留原值、新值、原因和操作时间</span>
        </div>
        <el-skeleton v-if="loading" :rows="6" animated />
        <el-empty v-else-if="history.length === 0" description="暂无费率变更记录" />
        <div v-else class="table-shell">
          <el-table :data="history" row-key="id">
            <el-table-column prop="productName" label="卡种" min-width="150" />
            <el-table-column label="面值" width="110">
              <template #default="scope">
                ¥{{ Number(scope.row.faceValue).toFixed(2) }}
              </template>
            </el-table-column>
            <el-table-column label="原费率" width="110">
              <template #default="scope">
                {{ scope.row.oldRate == null ? '-' : `${(Number(scope.row.oldRate) * 100).toFixed(2)}%` }}
              </template>
            </el-table-column>
            <el-table-column label="新费率" width="110">
              <template #default="scope">
                {{ (Number(scope.row.newRate) * 100).toFixed(2) }}%
              </template>
            </el-table-column>
            <el-table-column prop="changeReason" label="变更原因" min-width="220" />
            <el-table-column label="操作时间" min-width="180">
              <template #default="scope">
                {{ formatDateTime(scope.row.createdAt) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>
    </div>

    <el-dialog v-model="categoryDialogOpen" :title="editingCategoryId ? '编辑分类' : '新增分类'" width="min(560px, calc(100vw - 32px))">
      <el-form label-position="top">
        <el-form-item label="分类编码">
          <el-input v-model="categoryForm.code" placeholder="例如 DIGITAL_SERVICE" />
        </el-form-item>
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.name" />
        </el-form-item>
        <el-form-item label="分类说明">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" />
        </el-form-item>
        <div class="dialog-form-row">
          <el-form-item label="排序">
            <el-input-number v-model="categoryForm.sortOrder" :min="0" />
          </el-form-item><el-form-item label="启用">
            <el-switch v-model="categoryForm.enabled" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogOpen = false">
          取消
        </el-button><el-button type="primary" :loading="saving" @click="saveCategory">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="productDialogOpen" :title="editingProductId ? '编辑卡种' : '新增卡种'" width="min(700px, calc(100vw - 32px))">
      <el-form label-position="top">
        <div class="dialog-form-grid">
          <el-form-item label="所属分类">
            <select v-model.number="productForm.categoryId" class="native-select">
              <option v-for="item in categories" :key="item.id" :value="item.id">
                {{ item.name }}
              </option>
            </select>
          </el-form-item><el-form-item label="卡种编码">
            <el-input v-model="productForm.code" placeholder="例如 COFFEE_CARD" />
          </el-form-item>
        </div>
        <div class="dialog-form-grid">
          <el-form-item label="卡种名称">
            <el-input v-model="productForm.name" />
          </el-form-item><el-form-item label="发行方">
            <el-input v-model="productForm.issuer" />
          </el-form-item>
        </div>
        <el-form-item label="图片路径">
          <el-input v-model="productForm.imageUrl" placeholder="/images/cards/example.webp" />
        </el-form-item>
        <el-form-item label="卡种说明">
          <el-input v-model="productForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="提交说明">
          <el-input v-model="productForm.redemptionInstructions" type="textarea" :rows="2" />
        </el-form-item>
        <div class="dialog-form-row">
          <el-form-item label="排序">
            <el-input-number v-model="productForm.sortOrder" :min="0" />
          </el-form-item><el-form-item label="启用">
            <el-switch v-model="productForm.enabled" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="productDialogOpen = false">
          取消
        </el-button><el-button type="primary" :loading="saving" @click="saveProduct">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="denominationDialogOpen" :title="editingDenominationId ? '编辑面值' : '添加面值'" width="min(480px, calc(100vw - 32px))">
      <el-form label-position="top">
        <el-form-item label="卡券面值">
          <el-input-number v-model="denominationForm.faceValue" :min="0.01" :precision="2" :step="10" />
        </el-form-item>
        <div class="dialog-form-row">
          <el-form-item label="排序">
            <el-input-number v-model="denominationForm.sortOrder" :min="0" />
          </el-form-item><el-form-item label="启用">
            <el-switch v-model="denominationForm.enabled" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="denominationDialogOpen = false">
          取消
        </el-button><el-button type="primary" :loading="saving" @click="saveDenomination">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rateDialogOpen" title="配置逐面值回收率" width="min(520px, calc(100vw - 32px))">
      <p class="rate-dialog-context">
        {{ rateProduct?.name }} · ¥{{ Number(rateDenomination?.faceValue || 0).toFixed(2) }}
      </p>
      <el-form label-position="top">
        <el-form-item label="回收率">
          <el-input-number v-model="rateForm.recoveryRate" :min="0.000001" :max="1" :step="0.005" :precision="6" />
        </el-form-item>
        <el-form-item label="变更原因">
          <el-input v-model="rateForm.changeReason" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="启用费率">
          <el-switch v-model="rateForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rateDialogOpen = false">
          取消
        </el-button><el-button type="primary" :loading="saving" @click="saveRate">
          保存并记录历史
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

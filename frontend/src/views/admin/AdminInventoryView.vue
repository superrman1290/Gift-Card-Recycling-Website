<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { Boxes, Eye, RefreshCw, Search, SlidersHorizontal } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import { getInventory, listInventory, updateInventoryStatus } from '@/api/settlement'
import type { InventoryItem, InventoryStatus } from '@/types/settlement'
import { formatDateTime, formatMoney } from '@/utils/format'

const records = ref<InventoryItem[]>([])
const statusFilter = ref<'' | InventoryStatus>('')
const productIdFilter = ref<number | null>(null)
const orderIdFilter = ref<number | null>(null)
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(true)
const error = ref('')
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref<InventoryItem>()
const statusOpen = ref(false)
const statusTarget = ref<'' | InventoryStatus>('')
const statusRemark = ref('')
const updating = ref(false)

const statuses: Array<{ label: string; value: '' | InventoryStatus }> = [
  { label: '全部状态', value: '' },
  { label: '待入库', value: 'PENDING' },
  { label: '可用', value: 'AVAILABLE' },
  { label: '已锁定', value: 'LOCKED' },
  { label: '已售出', value: 'SOLD' },
  { label: '无效', value: 'INVALID' },
  { label: '已过期', value: 'EXPIRED' },
]

const transitionMap: Record<InventoryStatus, InventoryStatus[]> = {
  PENDING: ['AVAILABLE', 'INVALID'],
  AVAILABLE: ['LOCKED', 'SOLD', 'INVALID', 'EXPIRED'],
  LOCKED: ['AVAILABLE', 'SOLD', 'INVALID', 'EXPIRED'],
  SOLD: [],
  INVALID: [],
  EXPIRED: [],
}

const statusOptions = computed(() =>
  detail.value ? transitionMap[detail.value.status] : [],
)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await listInventory({
      ...(statusFilter.value ? { status: statusFilter.value } : {}),
      ...(productIdFilter.value ? { productId: productIdFilter.value } : {}),
      ...(orderIdFilter.value ? { orderId: orderIdFilter.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '库存加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  void load()
}

async function openDetail(inventoryId: number) {
  detailOpen.value = true
  detailLoading.value = true
  try {
    detail.value = await getInventory(inventoryId)
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '库存详情加载失败'))
    detailOpen.value = false
  } finally {
    detailLoading.value = false
  }
}

function openStatusUpdate() {
  statusTarget.value = statusOptions.value[0] ?? ''
  statusRemark.value = ''
  statusOpen.value = true
}

async function submitStatus() {
  if (!detail.value || !statusTarget.value) {
    ElMessage.warning('请选择目标状态')
    return
  }
  updating.value = true
  try {
    detail.value = await updateInventoryStatus(
      detail.value.id,
      statusTarget.value,
      statusRemark.value.trim() || undefined,
    )
    statusOpen.value = false
    ElMessage.success('库存状态已更新')
    await load()
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '库存状态更新失败'))
  } finally {
    updating.value = false
  }
}

function statusLabel(status: InventoryStatus): string {
  return {
    PENDING: '待入库',
    AVAILABLE: '可用',
    LOCKED: '已锁定',
    SOLD: '已售出',
    INVALID: '无效',
    EXPIRED: '已过期',
  }[status]
}

function statusTagType(status: InventoryStatus): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'AVAILABLE') return 'success'
  if (status === 'PENDING' || status === 'LOCKED') return 'warning'
  if (status === 'SOLD') return 'info'
  return 'danger'
}

watch(statusFilter, search)
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="inventory-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          CARD INVENTORY
        </p>
        <h1 id="inventory-title">
          卡券库存
        </h1>
      </div>
      <el-button :icon="RefreshCw" circle aria-label="刷新库存" @click="load" />
    </header>

    <div class="admin-order-filters inventory-filters">
      <select v-model="statusFilter" class="native-select" aria-label="库存状态">
        <option v-for="item in statuses" :key="item.value" :value="item.value">
          {{ item.label }}
        </option>
      </select>
      <el-input-number v-model="productIdFilter" :min="1" :controls="false" placeholder="卡种 ID" />
      <el-input-number v-model="orderIdFilter" :min="1" :controls="false" placeholder="订单 ID" />
      <el-button type="primary" @click="search">
        <Search :size="17" />查询
      </el-button>
      <span>共 {{ total }} 张</span>
    </div>

    <el-skeleton v-if="loading" :rows="8" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-empty v-else-if="records.length === 0" description="当前没有符合条件的库存" />
    <div v-else class="table-shell inventory-table-shell">
      <el-table :data="records" row-key="id">
        <el-table-column prop="inventoryNo" label="库存编号" min-width="230" :show-overflow-tooltip="true" />
        <el-table-column prop="productName" label="卡种" min-width="140" />
        <el-table-column prop="cardNoMasked" label="卡号" min-width="190" :show-overflow-tooltip="true" />
        <el-table-column label="面值" width="110">
          <template #default="scope">
            ¥{{ formatMoney(scope.row.faceValue) }}
          </template>
        </el-table-column>
        <el-table-column label="采购成本" width="120">
          <template #default="scope">
            <strong class="order-amount">¥{{ formatMoney(scope.row.acquisitionCost) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.status)" effect="plain">
              {{ statusLabel(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源订单" min-width="220">
          <template #default="scope">
            <RouterLink class="text-command" :to="`/admin/orders/${scope.row.orderId}`">
              {{ scope.row.orderNo }}
            </RouterLink>
          </template>
        </el-table-column>
        <el-table-column label="入库时间" min-width="180">
          <template #default="scope">
            {{ formatDateTime(scope.row.acquiredAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="86" fixed="right">
          <template #default="scope">
            <el-tooltip content="查看库存详情" placement="top">
              <el-button text circle aria-label="查看库存详情" @click="openDetail(scope.row.id)">
                <Eye :size="17" />
              </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div v-if="total > pageSize" class="simple-pagination">
      <el-button :disabled="page === 1" @click="page -= 1; load()">
        上一页
      </el-button>
      <span>第 {{ page }} 页</span>
      <el-button :disabled="page * pageSize >= total" @click="page += 1; load()">
        下一页
      </el-button>
    </div>

    <el-dialog v-model="statusOpen" title="更新库存状态" width="min(500px, calc(100vw - 32px))">
      <el-form label-position="top" @submit.prevent="submitStatus">
        <el-form-item label="目标状态">
          <select v-model="statusTarget" class="native-select inventory-status-select">
            <option value="" disabled>
              选择目标状态
            </option>
            <option v-for="item in statusOptions" :key="item" :value="item">
              {{ statusLabel(item) }}
            </option>
          </select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="statusRemark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusOpen = false">
          取消
        </el-button>
        <el-button type="primary" :loading="updating" @click="submitStatus">
          确认更新
        </el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailOpen" title="库存详情" size="640px" class="operations-drawer">
      <el-skeleton v-if="detailLoading" :rows="10" animated />
      <div v-else-if="detail" class="operations-detail">
        <div class="detail-command-row">
          <el-tag :type="statusTagType(detail.status)" effect="plain">
            {{ statusLabel(detail.status) }}
          </el-tag>
          <el-button v-if="statusOptions.length" type="primary" @click="openStatusUpdate">
            <SlidersHorizontal :size="17" />更新状态
          </el-button>
        </div>
        <dl class="operations-facts">
          <div><dt>库存编号</dt><dd>{{ detail.inventoryNo }}</dd></div>
          <div><dt>卡种</dt><dd>{{ detail.productName }} · {{ detail.productCode }}</dd></div>
          <div><dt>卡号</dt><dd>{{ detail.cardNoMasked }}</dd></div>
          <div><dt>面值</dt><dd>¥{{ formatMoney(detail.faceValue) }}</dd></div>
          <div><dt>采购成本</dt><dd>¥{{ formatMoney(detail.acquisitionCost) }}</dd></div>
          <div><dt>来源订单</dt><dd>{{ detail.orderNo }}</dd></div>
          <div><dt>入库时间</dt><dd>{{ formatDateTime(detail.acquiredAt) }}</dd></div>
          <div><dt>更新时间</dt><dd>{{ formatDateTime(detail.updatedAt) }}</dd></div>
        </dl>

        <section class="operations-section order-history">
          <div class="section-title">
            <Boxes :size="19" /><h2>库存记录</h2>
          </div>
          <ol>
            <li v-for="item in detail.history" :key="item.id">
              <span />
              <div>
                <strong>{{ statusLabel(item.newStatus) }}</strong>
                <small>{{ item.remark || item.operationType }} · {{ formatDateTime(item.createdAt) }}</small>
              </div>
            </li>
          </ol>
        </section>
      </div>
    </el-drawer>
  </section>
</template>

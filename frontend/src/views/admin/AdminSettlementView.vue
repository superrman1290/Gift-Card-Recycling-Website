<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { CircleDollarSign, Eye, Plus, RefreshCw, Search } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { apiErrorMessage } from '@/api/http'
import {
  createSettlement,
  getSettlement,
  listReconciliations,
  listSettlements,
  paySettlement,
} from '@/api/settlement'
import type {
  Reconciliation,
  ReconciliationStatus,
  SettlementDetail,
  SettlementListItem,
  SettlementStatus,
} from '@/types/settlement'
import { formatDateTime, formatMoney } from '@/utils/format'

const activeTab = ref<'settlements' | 'reconciliations'>('settlements')
const records = ref<SettlementListItem[]>([])
const reconciliationRecords = ref<Reconciliation[]>([])
const statusFilter = ref<'' | SettlementStatus>('')
const reconciliationFilter = ref<'' | ReconciliationStatus>('')
const orderIdFilter = ref<number | null>(null)
const userIdFilter = ref<number | null>(null)
const page = ref(1)
const reconciliationPage = ref(1)
const pageSize = 20
const total = ref(0)
const reconciliationTotal = ref(0)
const loading = ref(true)
const error = ref('')

const createOpen = ref(false)
const createOrderId = ref<number | null>(null)
const creating = ref(false)
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref<SettlementDetail>()
const paymentOpen = ref(false)
const paymentKey = ref('')
const paying = ref(false)

const canPay = computed(() => detail.value?.status === 'PENDING' || detail.value?.status === 'FAILED')

const settlementStatuses: Array<{ label: string; value: '' | SettlementStatus }> = [
  { label: '全部状态', value: '' },
  { label: '待支付', value: 'PENDING' },
  { label: '支付中', value: 'PROCESSING' },
  { label: '支付成功', value: 'SUCCEEDED' },
  { label: '支付失败', value: 'FAILED' },
]

async function loadSettlements() {
  loading.value = true
  error.value = ''
  try {
    const result = await listSettlements({
      ...(statusFilter.value ? { status: statusFilter.value } : {}),
      ...(orderIdFilter.value ? { orderId: orderIdFilter.value } : {}),
      ...(userIdFilter.value ? { userId: userIdFilter.value } : {}),
      page: page.value,
      pageSize,
    })
    records.value = result.records
    total.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '结算单加载失败')
  } finally {
    loading.value = false
  }
}

async function loadReconciliations() {
  loading.value = true
  error.value = ''
  try {
    const result = await listReconciliations({
      ...(reconciliationFilter.value ? { status: reconciliationFilter.value } : {}),
      page: reconciliationPage.value,
      pageSize,
    })
    reconciliationRecords.value = result.records
    reconciliationTotal.value = result.total
  } catch (reason) {
    error.value = apiErrorMessage(reason, '对账结果加载失败')
  } finally {
    loading.value = false
  }
}

function loadActive() {
  if (activeTab.value === 'reconciliations') return loadReconciliations()
  return loadSettlements()
}

function search() {
  page.value = 1
  void loadSettlements()
}

async function submitCreate() {
  if (!createOrderId.value) {
    ElMessage.warning('请输入订单 ID')
    return
  }
  creating.value = true
  try {
    const created = await createSettlement(createOrderId.value)
    createOpen.value = false
    createOrderId.value = null
    ElMessage.success('结算单已创建')
    await loadSettlements()
    await openDetail(created.id)
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '结算单创建失败'))
  } finally {
    creating.value = false
  }
}

async function openDetail(settlementId: number) {
  detailOpen.value = true
  detailLoading.value = true
  try {
    detail.value = await getSettlement(settlementId)
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '结算详情加载失败'))
    detailOpen.value = false
  } finally {
    detailLoading.value = false
  }
}

function openPayment() {
  paymentKey.value = `pay-${Date.now()}-${crypto.randomUUID().slice(0, 8)}`
  paymentOpen.value = true
}

async function submitPayment() {
  if (!detail.value || paymentKey.value.trim().length < 8) {
    ElMessage.warning('请输入至少 8 位幂等键')
    return
  }
  paying.value = true
  try {
    detail.value = await paySettlement(detail.value.id, paymentKey.value.trim())
    paymentOpen.value = false
    ElMessage.success(detail.value.status === 'SUCCEEDED' ? '支付成功' : '支付请求已处理')
    await Promise.all([loadSettlements(), loadReconciliations()])
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '支付请求失败'))
  } finally {
    paying.value = false
  }
}

function settlementLabel(status: SettlementStatus): string {
  return {
    PENDING: '待支付',
    PROCESSING: '支付中',
    SUCCEEDED: '支付成功',
    FAILED: '支付失败',
  }[status]
}

function settlementTagType(status: SettlementStatus): 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'SUCCEEDED') return 'success'
  if (status === 'FAILED') return 'danger'
  if (status === 'PROCESSING') return 'warning'
  return 'info'
}

function reconciliationTagType(status: ReconciliationStatus): 'success' | 'danger' {
  return status === 'MATCHED' ? 'success' : 'danger'
}

watch(statusFilter, search)
watch(reconciliationFilter, () => {
  reconciliationPage.value = 1
  void loadReconciliations()
})
watch(activeTab, () => void loadActive())
onMounted(loadSettlements)
</script>

<template>
  <section class="work-view" aria-labelledby="settlement-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          SETTLEMENT OPERATIONS
        </p>
        <h1 id="settlement-title">
          结算与对账
        </h1>
      </div>
      <div class="heading-actions">
        <el-button :icon="RefreshCw" circle aria-label="刷新结算数据" @click="loadActive" />
        <el-button type="primary" @click="createOpen = true">
          <Plus :size="17" />创建结算单
        </el-button>
      </div>
    </header>

    <div class="operations-tabs">
      <div class="operations-view-switch" role="tablist" aria-label="结算数据视图">
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'settlements'"
          :class="{ active: activeTab === 'settlements' }"
          @click="activeTab = 'settlements'"
        >
          结算单
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'reconciliations'"
          :class="{ active: activeTab === 'reconciliations' }"
          @click="activeTab = 'reconciliations'"
        >
          对账结果
        </button>
      </div>
      <section v-if="activeTab === 'settlements'" aria-label="结算单列表">
        <div class="admin-order-filters settlement-filters">
          <select v-model="statusFilter" class="native-select" aria-label="结算状态">
            <option v-for="item in settlementStatuses" :key="item.value" :value="item.value">
              {{ item.label }}
            </option>
          </select>
          <el-input-number v-model="orderIdFilter" :min="1" :controls="false" placeholder="订单 ID" />
          <el-input-number v-model="userIdFilter" :min="1" :controls="false" placeholder="用户 ID" />
          <el-button type="primary" @click="search">
            <Search :size="17" />查询
          </el-button>
          <span>共 {{ total }} 笔</span>
        </div>
        <el-skeleton v-if="loading" :rows="8" animated />
        <el-alert v-else-if="error" :title="error" type="error" show-icon />
        <el-empty v-else-if="records.length === 0" description="当前没有符合条件的结算单" />
        <div v-else class="table-shell settlement-table-shell">
          <el-table :data="records" row-key="id">
            <el-table-column prop="settlementNo" label="结算单号" min-width="230" :show-overflow-tooltip="true" />
            <el-table-column label="订单" min-width="220" :show-overflow-tooltip="true">
              <template #default="scope">
                <RouterLink class="text-command" :to="`/admin/orders/${scope.row.orderId}`">
                  {{ scope.row.orderNo }}
                </RouterLink>
              </template>
            </el-table-column>
            <el-table-column prop="userId" label="用户 ID" width="100" />
            <el-table-column label="结算金额" width="130">
              <template #default="scope">
                <strong class="order-amount">¥{{ formatMoney(scope.row.amount) }}</strong>
              </template>
            </el-table-column>
            <el-table-column prop="paymentAccountMasked" label="收款账户" min-width="190" :show-overflow-tooltip="true" />
            <el-table-column label="状态" width="120">
              <template #default="scope">
                <el-tag :type="settlementTagType(scope.row.status)" effect="plain">
                  {{ settlementLabel(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" min-width="180">
              <template #default="scope">
                {{ formatDateTime(scope.row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="86" fixed="right">
              <template #default="scope">
                <el-tooltip content="查看结算详情" placement="top">
                  <el-button text circle aria-label="查看结算详情" @click="openDetail(scope.row.id)">
                    <Eye :size="17" />
                  </el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div v-if="total > pageSize" class="simple-pagination">
          <el-button :disabled="page === 1" @click="page -= 1; loadSettlements()">
            上一页
          </el-button>
          <span>第 {{ page }} 页</span>
          <el-button :disabled="page * pageSize >= total" @click="page += 1; loadSettlements()">
            下一页
          </el-button>
        </div>
      </section>

      <section v-else aria-label="对账结果列表">
        <div class="admin-order-filters">
          <select v-model="reconciliationFilter" class="native-select" aria-label="对账状态">
            <option value="">
              全部对账状态
            </option>
            <option value="MATCHED">
              账实一致
            </option>
            <option value="MISMATCH">
              金额不一致
            </option>
          </select>
          <span>共 {{ reconciliationTotal }} 笔</span>
        </div>
        <el-skeleton v-if="loading" :rows="8" animated />
        <el-alert v-else-if="error" :title="error" type="error" show-icon />
        <el-empty v-else-if="reconciliationRecords.length === 0" description="当前没有对账结果" />
        <div v-else class="table-shell reconciliation-table-shell">
          <el-table :data="reconciliationRecords" row-key="id">
            <el-table-column prop="reconciliationNo" label="对账单号" min-width="230" :show-overflow-tooltip="true" />
            <el-table-column prop="settlementNo" label="结算单号" min-width="230" :show-overflow-tooltip="true" />
            <el-table-column prop="orderNo" label="订单编号" min-width="220" :show-overflow-tooltip="true" />
            <el-table-column label="应付金额" width="120">
              <template #default="scope">
                ¥{{ formatMoney(scope.row.expectedAmount) }}
              </template>
            </el-table-column>
            <el-table-column label="实付金额" width="120">
              <template #default="scope">
                ¥{{ formatMoney(scope.row.actualAmount) }}
              </template>
            </el-table-column>
            <el-table-column label="差额" width="110">
              <template #default="scope">
                ¥{{ formatMoney(scope.row.differenceAmount) }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="scope">
                <el-tag :type="reconciliationTagType(scope.row.status)" effect="plain">
                  {{ scope.row.status === 'MATCHED' ? '一致' : '异常' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="核对时间" min-width="180">
              <template #default="scope">
                {{ formatDateTime(scope.row.checkedAt) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div v-if="reconciliationTotal > pageSize" class="simple-pagination">
          <el-button :disabled="reconciliationPage === 1" @click="reconciliationPage -= 1; loadReconciliations()">
            上一页
          </el-button>
          <span>第 {{ reconciliationPage }} 页</span>
          <el-button :disabled="reconciliationPage * pageSize >= reconciliationTotal" @click="reconciliationPage += 1; loadReconciliations()">
            下一页
          </el-button>
        </div>
      </section>
    </div>

    <el-dialog v-model="createOpen" title="创建结算单" width="min(460px, calc(100vw - 32px))">
      <el-form label-position="top" @submit.prevent="submitCreate">
        <el-form-item label="订单 ID">
          <el-input-number v-model="createOrderId" :min="1" :controls="false" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createOpen = false">
          取消
        </el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">
          创建
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="paymentOpen" title="发起支付" width="min(520px, calc(100vw - 32px))">
      <el-form label-position="top" @submit.prevent="submitPayment">
        <el-form-item label="支付幂等键">
          <el-input v-model="paymentKey" maxlength="128" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="paymentOpen = false">
          取消
        </el-button>
        <el-button type="primary" :loading="paying" @click="submitPayment">
          <CircleDollarSign :size="17" />确认支付
        </el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailOpen" title="结算详情" size="680px" class="operations-drawer">
      <el-skeleton v-if="detailLoading" :rows="12" animated />
      <div v-else-if="detail" class="operations-detail">
        <div class="detail-command-row">
          <el-tag :type="settlementTagType(detail.status)" effect="plain">
            {{ settlementLabel(detail.status) }}
          </el-tag>
          <el-button v-if="canPay" type="primary" @click="openPayment">
            <CircleDollarSign :size="17" />{{ detail.status === 'FAILED' ? '重新支付' : '发起支付' }}
          </el-button>
        </div>
        <el-alert
          v-if="detail.failureReason"
          :title="detail.failureReason"
          type="error"
          :description="detail.failureCode || ''"
          show-icon
        />
        <dl class="operations-facts">
          <div><dt>结算单号</dt><dd>{{ detail.settlementNo }}</dd></div>
          <div><dt>订单编号</dt><dd>{{ detail.orderNo }}</dd></div>
          <div><dt>结算金额</dt><dd>¥{{ formatMoney(detail.amount) }}</dd></div>
          <div><dt>收款账户</dt><dd>{{ detail.paymentAccountType }} · {{ detail.paymentAccountMasked }}</dd></div>
          <div><dt>支付时间</dt><dd>{{ formatDateTime(detail.paidAt) }}</dd></div>
          <div><dt>库存</dt><dd>{{ detail.availableInventoryCount }} / {{ detail.inventoryCount }} 可用</dd></div>
        </dl>

        <section v-if="detail.latestPayment" class="operations-section">
          <div class="section-title">
            <CircleDollarSign :size="19" /><h2>支付结果</h2>
          </div>
          <dl class="operations-facts">
            <div><dt>支付单号</dt><dd>{{ detail.latestPayment.paymentNo }}</dd></div>
            <div><dt>支付状态</dt><dd>{{ detail.latestPayment.status }}</dd></div>
            <div><dt>渠道流水</dt><dd>{{ detail.latestPayment.providerTransactionNo || '--' }}</dd></div>
            <div><dt>请求时间</dt><dd>{{ formatDateTime(detail.latestPayment.requestedAt) }}</dd></div>
          </dl>
        </section>

        <section v-if="detail.financialTransaction" class="operations-section">
          <div class="section-title">
            <CircleDollarSign :size="19" /><h2>财务流水</h2>
          </div>
          <dl class="operations-facts">
            <div><dt>流水编号</dt><dd>{{ detail.financialTransaction.transactionNo }}</dd></div>
            <div><dt>方向</dt><dd>{{ detail.financialTransaction.direction }}</dd></div>
            <div><dt>金额</dt><dd>¥{{ formatMoney(detail.financialTransaction.amount) }}</dd></div>
            <div><dt>入账状态</dt><dd>{{ detail.financialTransaction.status }}</dd></div>
          </dl>
        </section>

        <section v-if="detail.reconciliation" class="operations-section">
          <div class="section-title">
            <Search :size="19" /><h2>对账结果</h2>
          </div>
          <dl class="operations-facts">
            <div><dt>对账单号</dt><dd>{{ detail.reconciliation.reconciliationNo }}</dd></div>
            <div><dt>状态</dt><dd>{{ detail.reconciliation.status }}</dd></div>
            <div><dt>应付 / 实付</dt><dd>¥{{ formatMoney(detail.reconciliation.expectedAmount) }} / ¥{{ formatMoney(detail.reconciliation.actualAmount) }}</dd></div>
            <div><dt>差额</dt><dd>¥{{ formatMoney(detail.reconciliation.differenceAmount) }}</dd></div>
          </dl>
        </section>

        <section class="operations-section order-history">
          <div class="section-title">
            <RefreshCw :size="19" /><h2>状态记录</h2>
          </div>
          <ol>
            <li v-for="item in detail.history" :key="item.id">
              <span />
              <div>
                <strong>{{ settlementLabel(item.newStatus) }}</strong>
                <small>{{ item.remark || item.operationType }} · {{ formatDateTime(item.createdAt) }}</small>
              </div>
            </li>
          </ol>
        </section>
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowLeft, RefreshCw, ShieldAlert } from '@lucide/vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { getRiskReview, reviewRisk } from '@/api/risk'
import type { RiskDecision, RiskReview } from '@/types/risk'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()
const review = ref<RiskReview>()
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const decision = ref<RiskDecision>('APPROVED')
const remark = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    review.value = await getRiskReview(Number(route.params.reviewId))
  } catch (reason) {
    error.value = apiErrorMessage(reason, '风控审核详情加载失败')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!review.value) return
  submitting.value = true
  try {
    review.value = await reviewRisk(review.value.id, {
      result: decision.value,
      ...(remark.value.trim() ? { remark: remark.value.trim() } : {}),
    })
    ElMessage.success('风控审核已处理')
  } catch (reason) {
    ElMessage.error(apiErrorMessage(reason, '风控审核处理失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="risk-detail-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          RISK DECISION
        </p><h1 id="risk-detail-title">
          风控审核详情
        </h1>
      </div>
      <RouterLink class="text-command" to="/admin/risk-reviews">
        <ArrowLeft :size="17" />返回审核列表
      </RouterLink>
    </header>
    <el-skeleton v-if="loading" :rows="10" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon>
      <template #default>
        <el-button text @click="load">
          <RefreshCw :size="16" />重新加载
        </el-button>
      </template>
    </el-alert>
    <template v-else-if="review">
      <div class="summary-strip order-summary">
        <div><span>风险等级</span><strong>{{ review.riskLevel }}</strong></div>
        <div><span>风险分</span><strong>{{ review.score }}</strong></div>
        <div><span>审核状态</span><strong>{{ review.status }}</strong></div>
        <div><span>预计回收</span><strong class="order-amount">¥{{ formatMoney(review.estimatedAmount) }}</strong></div>
      </div>
      <div class="risk-detail-grid">
        <section>
          <div class="section-title">
            <ShieldAlert :size="19" /><h2>规则命中</h2>
          </div>
          <el-empty v-if="review.hits.length === 0" description="未命中基础风控规则" />
          <div v-else class="table-shell">
            <el-table :data="review.hits" row-key="id">
              <el-table-column prop="ruleCode" label="规则" min-width="210" />
              <el-table-column prop="riskLevel" label="等级" width="110" />
              <el-table-column prop="evidence" label="命中依据" min-width="260" />
              <el-table-column label="时间" min-width="180">
                <template #default="scope">
                  {{ formatDateTime(scope.row.createdAt) }}
                </template>
              </el-table-column>
            </el-table>
          </div>
          <dl class="risk-order-facts">
            <div>
              <dt>订单编号</dt><dd>
                <RouterLink class="text-command" :to="`/admin/orders/${review.orderId}`">
                  {{ review.orderNo }}
                </RouterLink>
              </dd>
            </div>
            <div><dt>卡种</dt><dd>{{ review.cardProductName }}</dd></div>
            <div><dt>创建时间</dt><dd>{{ formatDateTime(review.createdAt) }}</dd></div>
            <div v-if="review.reviewedAt">
              <dt>处理时间</dt><dd>{{ formatDateTime(review.reviewedAt) }}</dd>
            </div>
          </dl>
        </section>
        <aside class="risk-decision-panel">
          <h2>人工决策</h2>
          <template v-if="review.status === 'PENDING'">
            <label for="risk-decision">处理结果</label>
            <select id="risk-decision" v-model="decision" class="native-select">
              <option value="APPROVED">
                通过并进入验卡
              </option>
              <option value="FROZEN">
                冻结并等待申诉
              </option>
              <option value="REJECTED">
                拒绝订单
              </option>
            </select>
            <label for="risk-remark">审核备注</label>
            <el-input id="risk-remark" v-model="remark" type="textarea" :rows="5" maxlength="500" show-word-limit />
            <el-button type="primary" :loading="submitting" @click="submit">
              提交审核
            </el-button>
          </template>
          <dl v-else>
            <div><dt>决策</dt><dd>{{ review.decision || review.status }}</dd></div>
            <div><dt>审核人</dt><dd>{{ review.reviewerId || 'SYSTEM' }}</dd></div>
            <div><dt>备注</dt><dd>{{ review.remark || '-' }}</dd></div>
          </dl>
        </aside>
      </div>
    </template>
  </section>
</template>

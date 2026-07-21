<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Check, RefreshCw, X } from '@lucide/vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { listAdminEnterprises, reviewEnterprise } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseProfile, EnterpriseStatus } from '@/types/enterprise'
import { formatDateTime } from '@/utils/format'

const status = ref<'' | EnterpriseStatus>('PENDING')
const records = ref<EnterpriseProfile[]>([])
async function load() { try { records.value = (await listAdminEnterprises(status.value || undefined)).records } catch (error) { ElMessage.error(apiErrorMessage(error, '企业认证列表加载失败')) } }
async function approve(row: unknown) { const item = row as EnterpriseProfile; try { await reviewEnterprise(item.id, 'APPROVED'); ElMessage.success('企业认证已通过'); await load() } catch (error) { ElMessage.error(apiErrorMessage(error, '审核失败')) } }
async function reject(row: unknown) { const item = row as EnterpriseProfile; const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回企业认证', { inputValidator: (text) => Boolean(text?.trim()) || '请输入原因' }); try { await reviewEnterprise(item.id, 'REJECTED', value); await load() } catch (error) { ElMessage.error(apiErrorMessage(error, '审核失败')) } }
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="admin-enterprises-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          ENTERPRISE REVIEW
        </p><h1 id="admin-enterprises-title">
          企业认证审核
        </h1>
      </div><el-button :icon="RefreshCw" circle title="刷新" @click="load" />
    </header><div class="admin-order-filters">
      <select v-model="status" class="native-select" @change="load">
        <option value="">
          全部状态
        </option><option value="PENDING">
          待审核
        </option><option value="APPROVED">
          已通过
        </option><option value="REJECTED">
          已驳回
        </option>
      </select><span>共 {{ records.length }} 家企业</span>
    </div><div class="table-scroll-region">
      <el-table :data="records">
        <el-table-column prop="name" label="企业名称" min-width="220" /><el-table-column prop="unifiedSocialCreditCode" label="统一社会信用代码" min-width="190" /><el-table-column label="联系人" min-width="150">
          <template #default="scope">
            {{ scope.row.contactName }}<br><small>{{ scope.row.contactMobile }}</small>
          </template>
        </el-table-column><el-table-column prop="status" label="状态" width="110" /><el-table-column label="提交时间" min-width="170">
          <template #default="scope">
            {{ formatDateTime(scope.row.submittedAt) }}
          </template>
        </el-table-column><el-table-column label="操作" width="170" fixed="right">
          <template #default="scope">
            <template v-if="scope.row.status !== 'APPROVED'">
              <el-button text type="success" @click="approve(scope.row)">
                <Check :size="16" />通过
              </el-button><el-button text type="danger" @click="reject(scope.row)">
                <X :size="16" />驳回
              </el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

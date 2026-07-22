<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Download, Plus, RefreshCw } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { apiErrorMessage, http } from '@/api/http'
import {
  createBlacklist,
  createTicket,
  getAdminStatistics,
  listAdminLogs,
  listAdminUsers,
  listBlacklists,
  listTickets,
  updateBlacklist,
  updateTicket,
  type AdminLog,
  type AdminStatistics,
  type AdminUser,
  type BlacklistItem,
  type Ticket,
} from '@/api/admin'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{ section: 'statistics' | 'users' | 'tickets' | 'blacklists' | 'logs' }>()
const authStore = useAuthStore()
const loading = ref(false)
const error = ref('')
const statistics = ref<AdminStatistics>()
const users = ref<AdminUser[]>([])
const tickets = ref<Ticket[]>([])
const blacklists = ref<BlacklistItem[]>([])
const logs = ref<AdminLog[]>([])
const userKeyword = ref('')
const ticketDialog = ref(false)
const blacklistDialog = ref(false)
const ticketForm = ref({ userId: undefined as number | undefined, orderId: undefined as number | undefined, subject: '', content: '' })
const blacklistForm = ref({ targetType: 'MOBILE', targetValue: '', reason: '' })
const isPlatformAdmin = computed(() => authStore.roles.includes('PLATFORM_ADMIN'))

const title = computed(() => ({
  statistics: 'Data statistics', users: 'User management', tickets: 'Customer tickets',
  blacklists: 'Blacklist', logs: 'Operation and audit logs',
})[props.section])

function money(value?: number) {
  return `CNY ${Number(value ?? 0).toFixed(2)}`
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (props.section === 'statistics') statistics.value = await getAdminStatistics()
    if (props.section === 'users') users.value = (await listAdminUsers({ keyword: userKeyword.value || undefined, pageSize: 100 })).records
    if (props.section === 'tickets') tickets.value = (await listTickets({ pageSize: 100 })).records
    if (props.section === 'blacklists') blacklists.value = (await listBlacklists({ pageSize: 100 })).records
    if (props.section === 'logs') logs.value = (await listAdminLogs(true, { pageSize: 100 })).records
  } catch (reason) {
    error.value = apiErrorMessage(reason, 'Unable to load administration data')
  } finally {
    loading.value = false
  }
}

async function submitTicket() {
  try {
    await createTicket(ticketForm.value)
    ticketDialog.value = false
    ticketForm.value = { userId: undefined, orderId: undefined, subject: '', content: '' }
    ElMessage.success('Ticket created')
    await load()
  } catch (reason) { ElMessage.error(apiErrorMessage(reason)) }
}

async function resolveTicket(ticket: Ticket) {
  try {
    await updateTicket(ticket.id, { status: ticket.status === 'OPEN' ? 'IN_PROGRESS' : 'RESOLVED', resolution: ticket.resolution })
    await load()
  } catch (reason) { ElMessage.error(apiErrorMessage(reason)) }
}

async function submitBlacklist() {
  try {
    await createBlacklist(blacklistForm.value)
    blacklistDialog.value = false
    blacklistForm.value = { targetType: 'MOBILE', targetValue: '', reason: '' }
    ElMessage.success('Blacklist entry created')
    await load()
  } catch (reason) { ElMessage.error(apiErrorMessage(reason)) }
}

async function liftBlacklist(item: BlacklistItem) {
  try {
    await updateBlacklist(item.id, item.status === 'ACTIVE' ? 'LIFTED' : 'ACTIVE')
    await load()
  } catch (reason) { ElMessage.error(apiErrorMessage(reason)) }
}

async function exportData(dataset: 'orders' | 'inventory' | 'tickets') {
  try {
    const response = await http.get(`/admin/exports/${dataset}`, { responseType: 'blob' })
    const url = URL.createObjectURL(response.data as Blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${dataset}.csv`
    link.click()
    URL.revokeObjectURL(url)
  } catch (reason) { ElMessage.error(apiErrorMessage(reason, 'Export failed')) }
}

onMounted(load)
</script>

<template>
  <section class="work-view" :aria-labelledby="`admin-${section}-title`">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          OPERATIONS
        </p><h1 :id="`admin-${section}-title`">
          {{ title }}
        </h1>
      </div>
      <div class="heading-actions">
        <el-dropdown v-if="section === 'statistics' && isPlatformAdmin" @command="exportData">
          <el-button><Download :size="16" />Export</el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="orders">
                Orders CSV
              </el-dropdown-item><el-dropdown-item command="inventory">
                Inventory CSV
              </el-dropdown-item><el-dropdown-item command="tickets">
                Tickets CSV
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button v-if="section === 'tickets'" type="primary" @click="ticketDialog = true">
          <Plus :size="16" />New ticket
        </el-button>
        <el-button v-if="section === 'blacklists'" type="primary" @click="blacklistDialog = true">
          <Plus :size="16" />Add entry
        </el-button>
        <el-button :loading="loading" @click="load">
          <RefreshCw :size="16" />Refresh
        </el-button>
      </div>
    </header>
    <el-alert v-if="error" :title="error" type="error" show-icon />
    <el-skeleton v-else-if="loading" :rows="8" animated />
    <template v-else-if="section === 'statistics' && statistics">
      <div class="summary-strip stats-grid">
        <div><span>Registered users</span><strong>{{ statistics.registeredUsers }}</strong></div><div><span>Verified users</span><strong>{{ statistics.verifiedUsers }}</strong></div><div><span>Enterprises</span><strong>{{ statistics.enterprises }}</strong></div><div><span>Orders</span><strong>{{ statistics.orders }}</strong></div>
        <div><span>Transaction amount</span><strong>{{ money(statistics.transactionAmount) }}</strong></div><div><span>Paid amount</span><strong>{{ money(statistics.paidAmount) }}</strong></div><div><span>Verification success</span><strong>{{ statistics.verificationSuccessRate }}%</strong></div><div><span>Risk interceptions</span><strong>{{ statistics.riskInterceptions }}</strong></div>
        <div><span>Available inventory</span><strong>{{ statistics.inventoryCount }}</strong></div><div><span>Inventory face value</span><strong>{{ money(statistics.inventoryFaceValue) }}</strong></div><div><span>Estimated margin</span><strong>{{ money(statistics.estimatedMargin) }}</strong></div><div><span>Verification failure</span><strong>{{ statistics.verificationFailureRate }}%</strong></div>
      </div>
      <div class="operations-panel">
        <h2>Product transaction ranking</h2><el-table :data="statistics.productRanking" stripe>
          <el-table-column prop="productCode" label="Code" /><el-table-column prop="productName" label="Product" /><el-table-column prop="orderCount" label="Orders" /><el-table-column label="Amount">
            <template #default="scope">
              {{ money(scope.row.transactionAmount) }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>
    <template v-else-if="section === 'users'">
      <div class="admin-toolbar">
        <el-input v-model="userKeyword" placeholder="Search mobile or nickname" clearable @keyup.enter="load" /><el-button type="primary" @click="load">
          Search
        </el-button>
      </div>
      <el-table :data="users" stripe>
        <el-table-column prop="id" label="ID" width="80" /><el-table-column prop="mobile" label="Mobile" /><el-table-column prop="nickname" label="Nickname" /><el-table-column label="Roles">
          <template #default="scope">
            <el-tag v-for="role in scope.row.roles" :key="role" size="small">
              {{ role }}
            </el-tag>
          </template>
        </el-table-column><el-table-column prop="identityStatus" label="Identity" /><el-table-column prop="status" label="Status" />
      </el-table>
    </template>
    <template v-else-if="section === 'tickets'">
      <el-table :data="tickets" stripe>
        <el-table-column prop="ticketNo" label="Ticket" /><el-table-column prop="subject" label="Subject" /><el-table-column prop="userId" label="User" /><el-table-column prop="orderId" label="Order" /><el-table-column prop="status" label="Status" /><el-table-column label="Action" width="140">
          <template #default="scope">
            <el-button v-if="scope.row.status !== 'RESOLVED' && scope.row.status !== 'CLOSED'" text type="primary" @click="resolveTicket(scope.row)">
              {{ scope.row.status === 'OPEN' ? 'Assign' : 'Resolve' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>
    <template v-else-if="section === 'blacklists'">
      <el-table :data="blacklists" stripe>
        <el-table-column prop="targetType" label="Type" /><el-table-column prop="targetValue" label="Target" /><el-table-column prop="reason" label="Reason" /><el-table-column prop="status" label="Status" /><el-table-column label="Action" width="140">
          <template #default="scope">
            <el-button text type="primary" @click="liftBlacklist(scope.row)">
              {{ scope.row.status === 'ACTIVE' ? 'Lift' : 'Activate' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>
    <template v-else-if="section === 'logs'">
      <el-table :data="logs" stripe>
        <el-table-column prop="createdAt" label="Time" /><el-table-column prop="operatorId" label="Operator" /><el-table-column prop="operationType" label="Audit type" /><el-table-column prop="resourceType" label="Resource" /><el-table-column prop="resourceId" label="Resource ID" /><el-table-column prop="detail" label="Reason / detail" /><el-table-column prop="remoteIp" label="IP" />
      </el-table>
    </template>

    <el-dialog v-model="ticketDialog" title="Create customer ticket" width="500">
      <el-form label-position="top">
        <el-form-item label="User ID">
          <el-input-number v-model="ticketForm.userId" :min="1" />
        </el-form-item><el-form-item label="Order ID">
          <el-input-number v-model="ticketForm.orderId" :min="1" />
        </el-form-item><el-form-item label="Subject">
          <el-input v-model="ticketForm.subject" />
        </el-form-item><el-form-item label="Description">
          <el-input v-model="ticketForm.content" type="textarea" :rows="4" />
        </el-form-item>
      </el-form><template #footer>
        <el-button @click="ticketDialog = false">
          Cancel
        </el-button><el-button type="primary" :disabled="!ticketForm.subject || !ticketForm.content" @click="submitTicket">
          Create
        </el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="blacklistDialog" title="Add blacklist entry" width="500">
      <el-form label-position="top">
        <el-form-item label="Target type">
          <el-select v-model="blacklistForm.targetType">
            <el-option value="MOBILE" label="Mobile" /><el-option value="USER" label="User ID" /><el-option value="IP" label="IP" /><el-option value="DEVICE" label="Device" /><el-option value="CARD_HASH" label="Card hash" />
          </el-select>
        </el-form-item><el-form-item label="Target value">
          <el-input v-model="blacklistForm.targetValue" />
        </el-form-item><el-form-item label="Reason">
          <el-input v-model="blacklistForm.reason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form><template #footer>
        <el-button @click="blacklistDialog = false">
          Cancel
        </el-button><el-button type="primary" :disabled="!blacklistForm.targetValue || !blacklistForm.reason" @click="submitBlacklist">
          Add
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Copy, KeyRound, Plus, ShieldCheck, Trash2 } from '@lucide/vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { addEnterpriseIp, createEnterpriseApiKey, deleteEnterpriseIp, listEnterpriseApiKeys, listEnterpriseIps, revokeEnterpriseApiKey } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import type { EnterpriseApiKey, EnterpriseIpItem } from '@/types/enterprise'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const isAdmin = computed(() => authStore.roles.includes('ENTERPRISE_ADMIN'))
const active = ref<'keys' | 'ips'>('keys')
const keys = ref<EnterpriseApiKey[]>([])
const ips = ref<EnterpriseIpItem[]>([])
const keyDialog = ref(false)
const ipDialog = ref(false)
const secretDialog = ref(false)
const keyName = ref('生产接入')
const secret = ref('')
const createdAppKey = ref('')
const ipForm = reactive({ ipAddress: '', remark: '' })

async function load() {
  try { [keys.value, ips.value] = await Promise.all([listEnterpriseApiKeys(), listEnterpriseIps()]) }
  catch (error) { ElMessage.error(apiErrorMessage(error, '开放接口配置加载失败')) }
}
async function createKey() {
  try { const result = await createEnterpriseApiKey(keyName.value); secret.value = result.apiSecret; createdAppKey.value = result.apiKey.appKey; keyDialog.value = false; secretDialog.value = true; await load() }
  catch (error) { ElMessage.error(apiErrorMessage(error, 'API Key 创建失败')) }
}
async function revoke(row: unknown) {
  const key = row as EnterpriseApiKey
  await ElMessageBox.confirm(`确认撤销 ${key.name}？撤销后签名请求会立即失效。`, '撤销 API Key', { type: 'warning' })
  try { await revokeEnterpriseApiKey(key.id); await load() }
  catch (error) { ElMessage.error(apiErrorMessage(error, '撤销失败')) }
}
async function addIp() {
  try { await addEnterpriseIp(ipForm.ipAddress, ipForm.remark); ipDialog.value = false; ipForm.ipAddress = ''; ipForm.remark = ''; await load() }
  catch (error) { ElMessage.error(apiErrorMessage(error, '白名单添加失败')) }
}
async function removeIp(id: number) { try { await deleteEnterpriseIp(id); await load() } catch (error) { ElMessage.error(apiErrorMessage(error, '删除失败')) } }
async function copy(value: string) { await navigator.clipboard.writeText(value); ElMessage.success('已复制') }
onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="api-settings-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          OPEN API
        </p><h1 id="api-settings-title">
          开放接口配置
        </h1>
      </div>
    </header>
    <el-alert v-if="!isAdmin" title="API Key 与 IP 白名单仅限企业管理员管理" type="info" show-icon />
    <div class="operations-view-switch">
      <button :class="{ active: active === 'keys' }" @click="active = 'keys'">
        API Key
      </button><button :class="{ active: active === 'ips' }" @click="active = 'ips'">
        IP 白名单
      </button>
    </div>
    <template v-if="active === 'keys'">
      <div class="admin-toolbar">
        <span>Secret 仅在创建时显示一次，平台只保存加密密文。</span><el-button v-if="isAdmin" type="primary" @click="keyDialog = true">
          <Plus :size="17" />创建 API Key
        </el-button>
      </div>
      <div class="table-scroll-region">
        <el-table :data="keys">
          <el-table-column prop="name" label="名称" min-width="160" /><el-table-column label="App Key" min-width="260">
            <template #default="scope">
              <code>{{ scope.row.appKey }}</code><el-button text :icon="Copy" title="复制" @click="copy(scope.row.appKey)" />
            </template>
          </el-table-column><el-table-column prop="secretMasked" label="Secret" min-width="220" /><el-table-column prop="status" label="状态" width="100" /><el-table-column label="最后调用" min-width="170">
            <template #default="scope">
              {{ scope.row.lastUsedAt ? formatDateTime(scope.row.lastUsedAt) : '-' }}
            </template>
          </el-table-column><el-table-column v-if="isAdmin" label="操作" width="90" fixed="right">
            <template #default="scope">
              <el-button v-if="scope.row.status === 'ACTIVE'" text type="danger" @click="revoke(scope.row)">
                撤销
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>
    <template v-else>
      <div class="admin-toolbar">
        <span>开放 API 只接受白名单中的来源 IP。</span><el-button v-if="isAdmin" type="primary" @click="ipDialog = true">
          <Plus :size="17" />添加 IP
        </el-button>
      </div>
      <div class="table-scroll-region">
        <el-table :data="ips">
          <el-table-column prop="ipAddress" label="IP 地址" min-width="180" /><el-table-column prop="remark" label="备注" min-width="240" /><el-table-column label="添加时间" min-width="170">
            <template #default="scope">
              {{ formatDateTime(scope.row.createdAt) }}
            </template>
          </el-table-column><el-table-column v-if="isAdmin" label="操作" width="90" fixed="right">
            <template #default="scope">
              <el-button text type="danger" :icon="Trash2" @click="removeIp(scope.row.id)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>
    <el-dialog v-model="keyDialog" title="创建 API Key" width="min(92vw, 460px)">
      <label>密钥名称<el-input v-model="keyName" maxlength="100" /></label><template #footer>
        <el-button @click="keyDialog = false">
          取消
        </el-button><el-button type="primary" @click="createKey">
          <KeyRound :size="17" />创建
        </el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="ipDialog" title="添加 IP 白名单" width="min(92vw, 460px)">
      <div class="dialog-form-grid member-dialog-grid">
        <label>IP 地址<el-input v-model="ipForm.ipAddress" placeholder="如 203.0.113.10" /></label><label>备注<el-input v-model="ipForm.remark" maxlength="160" /></label>
      </div><template #footer>
        <el-button @click="ipDialog = false">
          取消
        </el-button><el-button type="primary" @click="addIp">
          <ShieldCheck :size="17" />添加
        </el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="secretDialog" title="API Secret 已生成" width="min(92vw, 560px)" :close-on-click-modal="false">
      <el-alert title="关闭后将无法再次查看该 Secret" type="warning" show-icon /><dl class="operations-facts secret-facts">
        <div><dt>App Key</dt><dd><code>{{ createdAppKey }}</code></dd></div><div><dt>API Secret</dt><dd><code>{{ secret }}</code></dd></div>
      </dl><template #footer>
        <el-button @click="copy(`${createdAppKey}\n${secret}`)">
          <Copy :size="17" />复制凭证
        </el-button><el-button type="primary" @click="secretDialog = false">
          我已妥善保存
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

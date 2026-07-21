<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Plus, RefreshCw, UserRoundCog } from '@lucide/vue'
import { ElMessage } from 'element-plus'

import { addEnterpriseMember, listEnterpriseMembers, updateEnterpriseMemberStatus } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import type { EnterpriseMember, EnterpriseMemberRole } from '@/types/enterprise'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const records = ref<EnterpriseMember[]>([])
const loading = ref(false)
const dialogOpen = ref(false)
const saving = ref(false)
const form = reactive<{ mobile: string; roleCode: EnterpriseMemberRole }>({ mobile: '', roleCode: 'ENTERPRISE_MEMBER' })
const isAdmin = authStore.roles.includes('ENTERPRISE_ADMIN')

async function load() {
  loading.value = true
  try { records.value = await listEnterpriseMembers() }
  catch (error) { ElMessage.error(apiErrorMessage(error, '成员加载失败')) }
  finally { loading.value = false }
}

async function create() {
  if (!/^1[3-9]\d{9}$/.test(form.mobile)) return ElMessage.warning('请输入正确的已注册手机号')
  saving.value = true
  try {
    await addEnterpriseMember(form.mobile, form.roleCode)
    dialogOpen.value = false
    form.mobile = ''
    await load()
    ElMessage.success('成员已添加')
  } catch (error) { ElMessage.error(apiErrorMessage(error, '成员添加失败')) }
  finally { saving.value = false }
}

async function toggle(row: unknown) {
  const member = row as EnterpriseMember
  try {
    await updateEnterpriseMemberStatus(member.id, member.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE')
    await load()
  } catch (error) { ElMessage.error(apiErrorMessage(error, '成员状态更新失败')) }
}

onMounted(load)
</script>

<template>
  <section class="work-view" aria-labelledby="members-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          MEMBERS
        </p><h1 id="members-title">
          企业成员
        </h1>
      </div>
      <div class="heading-actions">
        <el-button :icon="RefreshCw" circle title="刷新" @click="load" />
        <el-button v-if="isAdmin" type="primary" @click="dialogOpen = true">
          <Plus :size="17" />添加成员
        </el-button>
      </div>
    </header>
    <el-alert v-if="!isAdmin" title="企业成员仅可查看业务页面，成员管理仅限企业管理员" type="info" show-icon />
    <div class="table-scroll-region">
      <el-table v-loading="loading" :data="records" empty-text="暂无企业成员">
        <el-table-column label="成员" min-width="180">
          <template #default="scope">
            <strong>{{ scope.row.nickname }}</strong><br><small>{{ scope.row.mobile }}</small>
          </template>
        </el-table-column>
        <el-table-column prop="roleCode" label="角色" min-width="150">
          <template #default="scope">
            {{ scope.row.roleCode === 'ENTERPRISE_ADMIN' ? '企业管理员' : '企业成员' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ scope.row.status === 'ACTIVE' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="加入时间" min-width="170">
          <template #default="scope">
            {{ formatDateTime(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column v-if="isAdmin" label="操作" width="100" fixed="right">
          <template #default="scope">
            <el-button text type="primary" @click="toggle(scope.row)">
              {{ scope.row.status === 'ACTIVE' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-dialog v-model="dialogOpen" title="添加企业成员" width="min(92vw, 480px)">
      <div class="dialog-form-grid member-dialog-grid">
        <label>已注册手机号<el-input v-model="form.mobile" maxlength="11" placeholder="成员需先完成平台注册" /></label>
        <label>企业角色<select v-model="form.roleCode" class="native-select"><option value="ENTERPRISE_MEMBER">企业成员</option><option value="ENTERPRISE_ADMIN">企业管理员</option></select></label>
      </div>
      <template #footer>
        <el-button @click="dialogOpen = false">
          取消
        </el-button><el-button type="primary" :loading="saving" @click="create">
          <UserRoundCog :size="17" />确认添加
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

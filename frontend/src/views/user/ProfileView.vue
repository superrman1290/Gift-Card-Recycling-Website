<script setup lang="ts">
import { onMounted, ref } from 'vue'

import { apiErrorMessage } from '@/api/http'
import { getProfile } from '@/api/user'
import type { UserProfile } from '@/types/auth'

const loading = ref(true)
const error = ref('')
const profile = ref<UserProfile | null>(null)

async function load() {
  loading.value = true
  try {
    profile.value = await getProfile()
    error.value = ''
  } catch (reason) {
    error.value = apiErrorMessage(reason, '个人资料加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="work-view narrow-view" aria-labelledby="profile-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          PROFILE
        </p><h1 id="profile-title">
          个人资料
        </h1>
      </div>
    </header>
    <el-skeleton v-if="loading" :rows="4" animated />
    <el-alert v-else-if="error" :title="error" type="error" show-icon />
    <el-descriptions v-else-if="profile" :column="1" border label-width="120px">
      <el-descriptions-item label="用户编号">
        {{ profile.id }}
      </el-descriptions-item>
      <el-descriptions-item label="昵称">
        {{ profile.nickname }}
      </el-descriptions-item>
      <el-descriptions-item label="手机号">
        {{ profile.mobile }}
      </el-descriptions-item>
      <el-descriptions-item label="账号状态">
        <el-tag type="success">
          {{ profile.status }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="角色">
        {{ profile.roles.join('、') }}
      </el-descriptions-item>
      <el-descriptions-item label="实名状态">
        {{ profile.identityStatus }}
      </el-descriptions-item>
    </el-descriptions>
  </section>
</template>

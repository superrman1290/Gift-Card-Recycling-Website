<script setup lang="ts">
import { reactive, ref } from 'vue'
import { LockKeyhole, LogIn, Smartphone } from '@lucide/vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

import { apiErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import type { UserRole } from '@/types/auth'

const formRef = ref<FormInstance>()
const form = reactive({ mobile: '', password: '' })
const rules: FormRules = {
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()

function defaultPath(roles: UserRole[]): string {
  if (roles.includes('PLATFORM_ADMIN')) return '/admin'
  if (roles.includes('ENTERPRISE_ADMIN') || roles.includes('ENTERPRISE_MEMBER')) return '/enterprise'
  return '/user'
}

async function submit() {
  if (!(await formRef.value?.validate())) return
  try {
    const user = await authStore.login(form)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : defaultPath(user.roles)
    await router.push(redirect)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '登录失败'))
  }
}
</script>

<template>
  <section class="auth-view" aria-labelledby="login-title">
    <div class="auth-context">
      <p class="eyebrow">
        SECURE ACCESS
      </p>
      <h1 id="login-title">
        账户登录
      </h1>
      <p>进入个人中心或运营工作台。</p>
      <dl class="auth-points">
        <div><dt>访问令牌</dt><dd>30 分钟</dd></div>
        <div><dt>会话刷新</dt><dd>7 天</dd></div>
        <div><dt>密码保护</dt><dd>BCrypt</dd></div>
      </dl>
    </div>
    <div class="auth-panel">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="手机号" prop="mobile">
          <el-input v-model="form.mobile" maxlength="11" autocomplete="username" placeholder="请输入手机号">
            <template #prefix>
              <Smartphone :size="17" />
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            autocomplete="current-password"
            placeholder="请输入密码"
            @keyup.enter="submit"
          >
            <template #prefix>
              <LockKeyhole :size="17" />
            </template>
          </el-input>
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="authStore.pending">
          <LogIn :size="17" />登录
        </el-button>
      </el-form>
      <p class="auth-switch">
        没有账户？<RouterLink to="/register">
          注册个人账户
        </RouterLink>
      </p>
    </div>
  </section>
</template>

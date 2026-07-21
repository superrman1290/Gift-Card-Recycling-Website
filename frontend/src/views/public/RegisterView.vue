<script setup lang="ts">
import { onBeforeUnmount, reactive, ref } from 'vue'
import { LockKeyhole, MessageSquareText, Smartphone, UserPlus } from '@lucide/vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useRouter } from 'vue-router'

import { sendRegistrationCode } from '@/api/auth'
import { apiErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const formRef = ref<FormInstance>()
const form = reactive({ mobile: '', smsCode: '', password: '', nickname: '' })
const sending = ref(false)
const cooldown = ref(0)
let timer: number | undefined

const rules: FormRules = {
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  smsCode: [
    { required: true, message: '请输入短信验证码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,64}$/,
      message: '需包含大写字母、小写字母和数字，长度 8 至 64 位',
      trigger: 'blur',
    },
  ],
  nickname: [{ max: 64, message: '昵称不能超过 64 个字符', trigger: 'blur' }],
}

const authStore = useAuthStore()
const router = useRouter()

async function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(form.mobile)) {
    ElMessage.warning('请先输入正确的手机号')
    return
  }
  sending.value = true
  try {
    await sendRegistrationCode(form.mobile)
    ElMessage.success('验证码已发送')
    cooldown.value = 60
    timer = window.setInterval(() => {
      cooldown.value -= 1
      if (cooldown.value <= 0 && timer) window.clearInterval(timer)
    }, 1000)
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '验证码发送失败'))
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!(await formRef.value?.validate())) return
  try {
    await authStore.register({
      mobile: form.mobile,
      smsCode: form.smsCode,
      password: form.password,
      ...(form.nickname ? { nickname: form.nickname } : {}),
    })
    ElMessage.success('注册成功')
    await router.push('/user')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '注册失败'))
  }
}

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <section class="auth-view" aria-labelledby="register-title">
    <div class="auth-context">
      <p class="eyebrow">
        PERSONAL ACCOUNT
      </p>
      <h1 id="register-title">
        创建账户
      </h1>
      <p>注册后可完成实名与收款账户配置。</p>
      <dl class="auth-points">
        <div><dt>账户类型</dt><dd>个人用户</dd></div>
        <div><dt>实名状态</dt><dd>注册后提交</dd></div>
        <div><dt>敏感数据</dt><dd>加密存储</dd></div>
      </dl>
    </div>
    <div class="auth-panel">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="手机号" prop="mobile">
          <el-input v-model="form.mobile" maxlength="11" autocomplete="tel" placeholder="请输入手机号">
            <template #prefix>
              <Smartphone :size="17" />
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="短信验证码" prop="smsCode">
          <div class="code-field">
            <el-input v-model="form.smsCode" maxlength="6" inputmode="numeric" placeholder="6 位验证码">
              <template #prefix>
                <MessageSquareText :size="17" />
              </template>
            </el-input>
            <el-button :loading="sending" :disabled="cooldown > 0" @click="sendCode">
              {{ cooldown > 0 ? `${cooldown}s` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password autocomplete="new-password" placeholder="设置登录密码">
            <template #prefix>
              <LockKeyhole :size="17" />
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" maxlength="64" placeholder="选填" />
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="authStore.pending">
          <UserPlus :size="17" />注册
        </el-button>
      </el-form>
      <p class="auth-switch">
        已有账户？<RouterLink to="/login">
          返回登录
        </RouterLink>
      </p>
      <p class="auth-switch">
        企业客户？<RouterLink to="/enterprise/register">
          注册企业账户
        </RouterLink>
      </p>
    </div>
  </section>
</template>

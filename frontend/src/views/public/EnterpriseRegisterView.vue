<script setup lang="ts">
import { onBeforeUnmount, reactive, ref } from 'vue'
import { Building2, LockKeyhole, MessageSquareText, Smartphone, UserPlus } from '@lucide/vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useRouter } from 'vue-router'

import { sendRegistrationCode } from '@/api/auth'
import { apiErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const formRef = ref<FormInstance>()
const form = reactive({
  mobile: '',
  smsCode: '',
  password: '',
  nickname: '',
  enterpriseName: '',
  unifiedSocialCreditCode: '',
  contactName: '',
})
const sending = ref(false)
const cooldown = ref(0)
let timer: number | undefined
const authStore = useAuthStore()
const router = useRouter()

const rules: FormRules = {
  enterpriseName: [{ required: true, message: '请输入企业名称', trigger: 'blur' }],
  unifiedSocialCreditCode: [
    { required: true, message: '请输入统一社会信用代码', trigger: 'blur' },
    { pattern: /^[0-9A-Z]{18}$/, message: '请输入 18 位大写信用代码', trigger: 'blur' },
  ],
  contactName: [{ required: true, message: '请输入联系人姓名', trigger: 'blur' }],
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  smsCode: [{ required: true, pattern: /^\d{6}$/, message: '验证码为 6 位数字', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,64}$/,
      message: '需包含大写字母、小写字母和数字，长度 8 至 64 位',
      trigger: 'blur',
    },
  ],
}

async function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(form.mobile)) return ElMessage.warning('请先输入正确的手机号')
  sending.value = true
  try {
    await sendRegistrationCode(form.mobile)
    cooldown.value = 60
    timer = window.setInterval(() => {
      cooldown.value -= 1
      if (cooldown.value <= 0 && timer) window.clearInterval(timer)
    }, 1000)
    ElMessage.success('验证码已发送')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '验证码发送失败'))
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!(await formRef.value?.validate())) return
  try {
    await authStore.registerEnterprise({ ...form })
    ElMessage.success('企业注册成功，认证资料已提交')
    await router.push('/enterprise')
  } catch (error) {
    ElMessage.error(apiErrorMessage(error, '企业注册失败'))
  }
}

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <section class="auth-view enterprise-register" aria-labelledby="enterprise-register-title">
    <div class="auth-context">
      <p class="eyebrow">
        ENTERPRISE ACCOUNT
      </p>
      <h1 id="enterprise-register-title">
        企业注册
      </h1>
      <p>提交企业主体信息后进入平台认证流程。</p>
      <dl class="auth-points">
        <div><dt>账户角色</dt><dd>企业管理员</dd></div>
        <div><dt>认证状态</dt><dd>注册后待审核</dd></div>
        <div><dt>开放接口</dt><dd>认证通过后启用</dd></div>
      </dl>
    </div>
    <div class="auth-panel auth-panel--wide">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <div class="enterprise-form-grid">
          <el-form-item label="企业名称" prop="enterpriseName">
            <el-input v-model="form.enterpriseName" maxlength="160" placeholder="企业全称">
              <template #prefix>
                <Building2 :size="17" />
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="统一社会信用代码" prop="unifiedSocialCreditCode">
            <el-input v-model="form.unifiedSocialCreditCode" maxlength="18" placeholder="18 位代码" />
          </el-form-item>
          <el-form-item label="联系人" prop="contactName">
            <el-input v-model="form.contactName" maxlength="64" placeholder="联系人姓名" />
          </el-form-item>
          <el-form-item label="登录手机号" prop="mobile">
            <el-input v-model="form.mobile" maxlength="11" autocomplete="tel" placeholder="手机号">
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
          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" type="password" show-password autocomplete="new-password" placeholder="设置登录密码">
              <template #prefix>
                <LockKeyhole :size="17" />
              </template>
            </el-input>
          </el-form-item>
        </div>
        <el-form-item label="管理员昵称" prop="nickname">
          <el-input v-model="form.nickname" maxlength="64" placeholder="选填" />
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="authStore.pending">
          <UserPlus :size="17" />注册并提交认证
        </el-button>
      </el-form>
      <p class="auth-switch">
        个人用户？<RouterLink to="/register">
          个人注册
        </RouterLink>
      </p>
    </div>
  </section>
</template>

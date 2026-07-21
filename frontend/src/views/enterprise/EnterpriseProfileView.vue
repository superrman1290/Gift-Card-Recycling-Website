<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { BadgeCheck, Building2 } from '@lucide/vue'

import { getEnterpriseProfile } from '@/api/enterprise'
import { apiErrorMessage } from '@/api/http'
import type { EnterpriseProfile } from '@/types/enterprise'
import { formatDateTime } from '@/utils/format'

const profile = ref<EnterpriseProfile>()
const error = ref('')
onMounted(async () => {
  try { profile.value = await getEnterpriseProfile() }
  catch (reason) { error.value = apiErrorMessage(reason, '企业资料加载失败') }
})
</script>

<template>
  <section class="work-view" aria-labelledby="enterprise-profile-title">
    <header class="page-heading">
      <div>
        <p class="eyebrow">
          CERTIFICATION
        </p><h1 id="enterprise-profile-title">
          企业认证
        </h1>
      </div>
    </header>
    <el-alert v-if="error" :title="error" type="error" show-icon />
    <template v-else-if="profile">
      <div class="enterprise-profile-status" :class="`enterprise-profile-status--${profile.status.toLowerCase()}`">
        <BadgeCheck :size="22" /><div><strong>{{ profile.status === 'APPROVED' ? '认证已通过' : profile.status === 'REJECTED' ? '认证未通过' : '认证审核中' }}</strong><span v-if="profile.rejectReason">{{ profile.rejectReason }}</span></div>
      </div>
      <dl class="operations-facts enterprise-profile-facts">
        <div><dt>企业名称</dt><dd><Building2 :size="16" />{{ profile.name }}</dd></div>
        <div><dt>企业编号</dt><dd>{{ profile.enterpriseNo }}</dd></div>
        <div><dt>统一社会信用代码</dt><dd>{{ profile.unifiedSocialCreditCode }}</dd></div>
        <div><dt>联系人</dt><dd>{{ profile.contactName }}</dd></div>
        <div><dt>联系手机号</dt><dd>{{ profile.contactMobile }}</dd></div>
        <div><dt>提交时间</dt><dd>{{ formatDateTime(profile.submittedAt) }}</dd></div>
        <div><dt>审核时间</dt><dd>{{ profile.reviewedAt ? formatDateTime(profile.reviewedAt) : '-' }}</dd></div>
      </dl>
    </template>
  </section>
</template>

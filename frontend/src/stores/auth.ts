import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import * as authApi from '@/api/auth'
import { clearSession, readSession, writeSession } from '@/api/session'
import { getProfile } from '@/api/user'
import type { AuthUser, UserRole } from '@/types/auth'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<AuthUser | null>(readSession()?.user ?? null)
  const pending = ref(false)

  const authenticated = computed(() => Boolean(user.value && readSession()))
  const roles = computed(() => user.value?.roles ?? [])

  function hasRole(required: UserRole[]): boolean {
    return required.some((role) => roles.value.includes(role))
  }

  async function login(payload: authApi.LoginPayload): Promise<AuthUser> {
    pending.value = true
    try {
      const tokens = await authApi.login(payload)
      writeSession(tokens)
      user.value = tokens.user
      return tokens.user
    } finally {
      pending.value = false
    }
  }

  async function register(payload: authApi.RegisterPayload): Promise<AuthUser> {
    pending.value = true
    try {
      const tokens = await authApi.register(payload)
      writeSession(tokens)
      user.value = tokens.user
      return tokens.user
    } finally {
      pending.value = false
    }
  }

  async function registerEnterprise(payload: authApi.EnterpriseRegisterPayload): Promise<AuthUser> {
    pending.value = true
    try {
      const tokens = await authApi.registerEnterprise(payload)
      writeSession(tokens)
      user.value = tokens.user
      return tokens.user
    } finally {
      pending.value = false
    }
  }

  async function logout(): Promise<void> {
    const session = readSession()
    try {
      if (session) await authApi.logout(session.refreshToken)
    } finally {
      clearSession()
      user.value = null
    }
  }

  async function refreshUser(): Promise<void> {
    const profile = await getProfile()
    if (user.value) {
      user.value = { ...user.value, mobile: profile.mobile, nickname: profile.nickname, roles: profile.roles }
    }
  }

  return {
    user,
    pending,
    authenticated,
    roles,
    hasRole,
    login,
    register,
    registerEnterprise,
    logout,
    refreshUser,
  }
})

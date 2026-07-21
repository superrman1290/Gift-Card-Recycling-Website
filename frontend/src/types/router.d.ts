import 'vue-router'

import type { UserRole } from '@/types/auth'

export {}

declare module 'vue-router' {
  interface RouteMeta {
    title: string
    area: 'public' | 'user' | 'enterprise' | 'admin'
    requiresAuth?: boolean
    roles?: UserRole[]
    guestOnly?: boolean
  }
}

import 'vue-router'

export {}

declare module 'vue-router' {
  interface RouteMeta {
    title: string
    area: 'public' | 'user' | 'enterprise' | 'admin'
    requiresAuth?: boolean
    roles?: string[]
  }
}


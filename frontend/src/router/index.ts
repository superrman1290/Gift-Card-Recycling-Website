import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import type { UserRole } from '@/types/auth'

const PublicLayout = () => import('@/layouts/PublicLayout.vue')
const UserLayout = () => import('@/layouts/UserLayout.vue')
const WorkspaceLayout = () => import('@/layouts/WorkspaceLayout.vue')
const HomeView = () => import('@/views/public/HomeView.vue')
const LoginView = () => import('@/views/public/LoginView.vue')
const RegisterView = () => import('@/views/public/RegisterView.vue')
const CardCatalogView = () => import('@/views/public/CardCatalogView.vue')
const CardProductDetailView = () => import('@/views/public/CardProductDetailView.vue')
const QuoteView = () => import('@/views/public/QuoteView.vue')
const UserDashboardView = () => import('@/views/user/UserDashboardView.vue')
const ProfileView = () => import('@/views/user/ProfileView.vue')
const IdentityView = () => import('@/views/user/IdentityView.vue')
const PaymentAccountsView = () => import('@/views/user/PaymentAccountsView.vue')
const OrderSubmitView = () => import('@/views/user/OrderSubmitView.vue')
const OrderListView = () => import('@/views/user/OrderListView.vue')
const OrderDetailView = () => import('@/views/user/OrderDetailView.vue')
const AdminDashboardView = () => import('@/views/admin/AdminDashboardView.vue')
const IdentityReviewsView = () => import('@/views/admin/IdentityReviewsView.vue')
const CardCatalogAdminView = () => import('@/views/admin/CardCatalogAdminView.vue')
const AdminOrderListView = () => import('@/views/admin/AdminOrderListView.vue')
const AdminOrderDetailView = () => import('@/views/admin/AdminOrderDetailView.vue')
const AdminRiskReviewListView = () => import('@/views/admin/AdminRiskReviewListView.vue')
const AdminRiskReviewDetailView = () => import('@/views/admin/AdminRiskReviewDetailView.vue')
const AdminVerificationTaskListView = () => import('@/views/admin/AdminVerificationTaskListView.vue')
const AdminAppealListView = () => import('@/views/admin/AdminAppealListView.vue')
const AdminSettlementView = () => import('@/views/admin/AdminSettlementView.vue')
const AdminInventoryView = () => import('@/views/admin/AdminInventoryView.vue')
const ModulePlaceholderView = () => import('@/views/ModulePlaceholderView.vue')
const NotFoundView = () => import('@/views/public/NotFoundView.vue')

export const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: PublicLayout,
    meta: { title: '收卡网', area: 'public' },
    children: [
      {
        path: '',
        name: 'home',
        component: HomeView,
        meta: { title: '收卡网', area: 'public' },
      },
      {
        path: 'login',
        name: 'login',
        component: LoginView,
        meta: { title: '登录', area: 'public', guestOnly: true },
      },
      {
        path: 'register',
        name: 'register',
        component: RegisterView,
        meta: { title: '注册', area: 'public', guestOnly: true },
      },
      {
        path: 'cards',
        name: 'card-catalog',
        component: CardCatalogView,
        meta: { title: '卡券目录', area: 'public' },
      },
      {
        path: 'cards/:cardProductId',
        name: 'card-product-detail',
        component: CardProductDetailView,
        meta: { title: '卡券详情', area: 'public' },
      },
      {
        path: 'quote',
        name: 'quote',
        component: QuoteView,
        meta: { title: '实时报价', area: 'public' },
      },
    ],
  },
  {
    path: '/user',
    component: UserLayout,
    meta: { title: '个人中心', area: 'user', requiresAuth: true, roles: ['USER'] },
    children: [
      {
        path: '',
        name: 'user-home',
        component: UserDashboardView,
        meta: { title: '个人中心', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'profile',
        name: 'user-profile',
        component: ProfileView,
        meta: { title: '个人资料', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'identity',
        name: 'user-identity',
        component: IdentityView,
        meta: { title: '实名认证', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'payment-accounts',
        name: 'user-payment-accounts',
        component: PaymentAccountsView,
        meta: { title: '收款账户', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'submit',
        name: 'user-submit',
        component: OrderSubmitView,
        meta: { title: '提交卡券', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'orders',
        name: 'user-orders',
        component: OrderListView,
        meta: { title: '我的订单', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
      {
        path: 'orders/:orderId',
        name: 'user-order-detail',
        component: OrderDetailView,
        meta: { title: '订单详情', area: 'user', requiresAuth: true, roles: ['USER'] },
      },
    ],
  },
  {
    path: '/enterprise',
    component: WorkspaceLayout,
    props: { mode: 'enterprise' },
    meta: {
      title: '企业工作台',
      area: 'enterprise',
      requiresAuth: true,
      roles: ['ENTERPRISE_ADMIN', 'ENTERPRISE_MEMBER'],
    },
    children: [
      {
        path: '',
        name: 'enterprise-home',
        component: ModulePlaceholderView,
        props: { title: '企业工作台', area: 'enterprise' },
        meta: {
          title: '企业工作台',
          area: 'enterprise',
          requiresAuth: true,
          roles: ['ENTERPRISE_ADMIN', 'ENTERPRISE_MEMBER'],
        },
      },
    ],
  },
  {
    path: '/admin',
    component: WorkspaceLayout,
    props: { mode: 'admin' },
    meta: { title: '运营后台', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
    children: [
      {
        path: '',
        name: 'admin-home',
        component: AdminDashboardView,
        meta: {
          title: '运营后台',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
      },
      {
        path: 'identity-reviews',
        name: 'admin-identity-reviews',
        component: IdentityReviewsView,
        meta: {
          title: '实名认证审核',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
      },
      {
        path: 'card-catalog',
        name: 'admin-card-catalog',
        component: CardCatalogAdminView,
        meta: {
          title: '卡券配置',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
      },
      {
        path: 'orders',
        name: 'admin-orders',
        component: AdminOrderListView,
        meta: {
          title: '回收订单',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
      },
      {
        path: 'orders/:orderId',
        name: 'admin-order-detail',
        component: AdminOrderDetailView,
        meta: {
          title: '回收订单详情',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
      },
      {
        path: 'risk-reviews',
        name: 'admin-risk-reviews',
        component: AdminRiskReviewListView,
        meta: { title: '风控审核', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
      {
        path: 'risk-reviews/:reviewId',
        name: 'admin-risk-review-detail',
        component: AdminRiskReviewDetailView,
        meta: { title: '风控审核详情', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
      {
        path: 'verification-tasks',
        name: 'admin-verification-tasks',
        component: AdminVerificationTaskListView,
        meta: { title: '验卡任务', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
      {
        path: 'appeals',
        name: 'admin-appeals',
        component: AdminAppealListView,
        meta: { title: '订单申诉', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
      {
        path: 'settlements',
        name: 'admin-settlements',
        component: AdminSettlementView,
        meta: { title: '结算与对账', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
      {
        path: 'inventory',
        name: 'admin-inventory',
        component: AdminInventoryView,
        meta: { title: '卡券库存', area: 'admin', requiresAuth: true, roles: ['PLATFORM_ADMIN'] },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundView,
    meta: { title: '页面不存在', area: 'public' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

function defaultRoute(roles: UserRole[]): { name: string } {
  if (roles.includes('PLATFORM_ADMIN')) return { name: 'admin-home' }
  if (roles.includes('ENTERPRISE_ADMIN') || roles.includes('ENTERPRISE_MEMBER')) {
    return { name: 'enterprise-home' }
  }
  if (roles.includes('USER')) return { name: 'user-home' }
  return { name: 'home' }
}

router.beforeEach((to) => {
  const authStore = useAuthStore()
  if (to.meta.guestOnly && authStore.authenticated) return defaultRoute(authStore.roles)
  if (to.meta.requiresAuth && !authStore.authenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  const requiredRoles = to.meta.roles ?? []
  if (requiredRoles.length > 0 && !authStore.hasRole(requiredRoles)) {
    return defaultRoute(authStore.roles)
  }
  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title} | 收卡网`
})

export default router

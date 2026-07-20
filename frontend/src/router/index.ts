import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const PublicLayout = () => import('@/layouts/PublicLayout.vue')
const UserLayout = () => import('@/layouts/UserLayout.vue')
const WorkspaceLayout = () => import('@/layouts/WorkspaceLayout.vue')
const HomeView = () => import('@/views/public/HomeView.vue')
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
        component: ModulePlaceholderView,
        props: { title: '个人中心', area: 'user' },
        meta: { title: '个人中心', area: 'user', requiresAuth: true, roles: ['USER'] },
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
        component: ModulePlaceholderView,
        props: { title: '运营后台', area: 'admin' },
        meta: {
          title: '运营后台',
          area: 'admin',
          requiresAuth: true,
          roles: ['PLATFORM_ADMIN'],
        },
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

router.afterEach((to) => {
  document.title = `${to.meta.title} | 收卡网`
})

export default router

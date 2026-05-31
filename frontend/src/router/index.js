import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/components/common/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '仪表盘', icon: 'Odometer' }
      },
      {
        path: 'customers',
        name: 'CustomerManage',
        component: () => import('@/views/CustomerList.vue'),
        meta: { title: '客户管理', icon: 'User' }
      },
      {
        path: 'customers/:id',
        name: 'CustomerDetail',
        component: () => import('@/views/CustomerDetail.vue'),
        meta: { title: '客户详情', icon: 'User', hidden: true }
      },
      {
        path: 'tags',
        name: 'TagManage',
        component: () => import('@/views/TagManage.vue'),
        meta: { title: '标签管理', icon: 'CollectionTag' }
      },
      {
        path: 'chat',
        name: 'ChatManage',
        component: () => import('@/views/ChatRecordView.vue'),
        meta: { title: '聊天记录', icon: 'ChatDotRound' }
      },
      {
        path: 'graph',
        name: 'GraphView',
        component: () => import('@/views/GraphView.vue'),
        meta: { title: '关系图谱', icon: 'Share' }
      },
      {
        path: 'simulation',
        name: 'SimulationView',
        component: () => import('@/views/SimulationView.vue'),
        meta: { title: '营销推演', icon: 'DataAnalysis' }
      },
      {
        path: 'tasks',
        name: 'TaskDashboard',
        component: () => import('@/views/TaskDashboard.vue'),
        meta: { title: '跟进任务', icon: 'AlarmClock' }
      },
      {
        path: 'marketing',
        name: 'MarketingWorkspace',
        component: () => import('@/views/MarketingWorkspace.vue'),
        meta: { title: '批量营销', icon: 'Promotion' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()

  if (!to.meta.public && !userStore.token) {
    next('/login')
  } else {
    next()
  }
})

export default router

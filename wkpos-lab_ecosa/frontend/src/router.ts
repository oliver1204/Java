import { createRouter, createWebHistory } from 'vue-router'
import OutletList from './views/OutletList.vue'
import OrderList from './views/OrderList.vue'
import OrderDetail from './views/OrderDetail.vue'
import DailyReport from './views/DailyReport.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/outlets' },
    { path: '/outlets', name: 'outlets', component: OutletList },
    { path: '/outlets/:id/orders', name: 'outlet-orders', component:  OrderList },
    { path: '/outlets/:id/orders/:orderId', name: 'order-detail', component: OrderDetail },
    { path: '/outlets/:id/daily-report', name: 'outlet-daily-report', component: DailyReport },
  ],
})

export default router

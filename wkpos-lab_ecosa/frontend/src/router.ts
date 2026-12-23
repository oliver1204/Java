import { createRouter, createWebHistory } from 'vue-router'
import OutletList from './views/OutletList.vue'
import OrderList from './views/OrderList.vue'
import OrderDetail from './views/OrderDetail.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/outlets' },
    { path: '/outlets', name: 'outlets', component: OutletList },
    { path: '/outlets/:id/orders', name: 'outlet-orders', component:  OrderList },
    { path: '/outlets/:id/orders/:orderId', name: 'order-detail', component: OrderDetail },
  ],
})

export default router

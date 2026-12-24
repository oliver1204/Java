<template>
  <section class="page">
    <header class="page-header">
      <div>
        <el-breadcrumb separator="/" class="crumbs">
          <el-breadcrumb-item :to="{ name: 'outlets' }">门店列表</el-breadcrumb-item>
          <el-breadcrumb-item>
            <a :href="router.resolve(ordersRoute).href" @click.prevent="backToOrders">{{ outletLabel }} · 订单</a>
          </el-breadcrumb-item>
          <el-breadcrumb-item>{{ detail ? `订单 ${detail.reference}` : `订单 #${route.params.orderId}` }}</el-breadcrumb-item>
        </el-breadcrumb>
        <h1>{{ detail ? `订单 ${detail.reference}` : '订单详情' }}</h1>
        <p class="sub">接口 GET /api/outlets/{{ outletId }}/orders/{{ orderId }}</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </header>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="block" />

    <div v-else v-loading="loading">
      <el-descriptions v-if="detail" :column="3" border class="block">
        <el-descriptions-item label="门店">{{ detail.storeName || outletLabel }}</el-descriptions-item>
        <el-descriptions-item label="订单号">{{ detail.reference }}</el-descriptions-item>
        <el-descriptions-item label="PS 订单 ID">{{ detail.orderId }}</el-descriptions-item>
        <el-descriptions-item label="下单时间">{{ formatDateTime(detail.orderDate) }}</el-descriptions-item>
        <el-descriptions-item label="支付方式">{{ detail.payment || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="ORDER_STATE_TAG[detail.state]">{{ detail.stateName || detail.state }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="客户">{{ customerName }}</el-descriptions-item>
        <el-descriptions-item label="地址">{{ detail.address || '—' }}</el-descriptions-item>
        <el-descriptions-item label="币种">{{ detail.currency || '—' }}</el-descriptions-item>
        <el-descriptions-item label="运费">{{ formatMoney(detail.shippingPrice) }}</el-descriptions-item>
        <el-descriptions-item label="折扣">{{ formatMoney(detail.discountPrice) }}</el-descriptions-item>
      </el-descriptions>

      <h2>订单行详情</h2>
      <el-table :data="lines" stripe show-summary :summary-method="summarize" class="table">
        <el-table-column prop="productName" label="商品" min-width="320" />
        <el-table-column prop="productQuantity" label="数量" width="80" align="right" />
        <el-table-column label="原价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.originalPrice) }}</template>
        </el-table-column>
        <el-table-column label="单价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="小计" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(subtotal(row)) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { describeError } from '../api/error'
import { getOutlet, type Outlet } from '../api/outlet'
import { getOrder, ORDER_STATE_TAG, type OrderDetail, type OrderLine } from '../api/order'

const route = useRoute()
const router = useRouter()

const outletId = computed(() => Number(route.params.id))
const orderId = computed(() => Number(route.params.orderId))
const isPositiveInt = (n: number) => Number.isInteger(n) && n > 0

const outlet = ref<Outlet | null>(null)
const outletLabel = computed(() => outlet.value?.name ?? `门店 #${route.params.id}`)
const ordersRoute = computed(() => ({ name: 'outlet-orders', params: { id: route.params.id } }))
const detail = ref<OrderDetail | null>(null)
const lines = computed(() => detail.value?.orderLines ?? [])
const customerName = computed(() =>
  [detail.value?.customerFirstname, detail.value?.customerLastname].filter(Boolean).join(' ') || '—',
)
const loading = ref(false)
const error = ref('')

async function load() {
  if (!isPositiveInt(outletId.value) || !isPositiveInt(orderId.value)) {
    error.value = `地址不合法：门店 ${route.params.id}、订单 ${route.params.orderId}（都必须是正整数）`
    return
  }
  loading.value = true
  error.value = ''
  try {
    detail.value = await getOrder(outletId.value, orderId.value)
  } catch (e) {
    detail.value = null
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

async function loadOutlet() {
  try {
    outlet.value = await getOutlet(outletId.value)
  } catch {
    outlet.value = null
  }
}

// 从列表点进来时用浏览器后退，列表页的日期、状态、页码都还在；直接打开详情链接时没有上一页，就跳到列表
function backToOrders() {
  if (window.history.state?.back) {
    router.back()
  } else {
    router.push(ordersRoute.value)
  }
}

// 后端没给行小计，用单价 × 数量算
function subtotal(line: OrderLine) {
  return line.unitPrice == null ? null : line.unitPrice * line.productQuantity
}

// 合计行只加数量和小计；原价、单价加起来没有意义
function summarize({ data }: { data: OrderLine[] }) {
  const qty = data.reduce((sum, line) => sum + line.productQuantity, 0)
  const total = data.reduce((sum, line) => sum + (subtotal(line) ?? 0), 0)
  return ['合计', String(qty), '', '', formatMoney(total)]
}

function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

function formatMoney(value: number | null) {
  return value == null ? '—' : value.toFixed(2)
}


watch(
  [outletId, orderId],
  ([newOutlet], [oldOutlet]) => {
    if (newOutlet !== oldOutlet) loadOutlet()
    load()
  },
  { immediate: true },
)
</script>

<style scoped>
.page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.crumbs {
  margin-bottom: 12px;
}

/* 最后一级是当前页，Element 默认给它灰色，这里改成主色加粗来高亮 */
.crumbs :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--el-color-primary);
  font-weight: 600;
}

h1 {
  margin: 0;
  font-size: 22px;
}

h2 {
  margin: 24px 0 12px;
  font-size: 16px;
}

.sub {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.block {
  margin-top: 20px;
}

.table {
  width: 100%;
}
</style>

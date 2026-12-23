<template>
  <section class="page">
    <header class="page-header">
      <div>
        <div class="title-row">
          <h1>{{ detail ? `订单 ${detail.order.reference}` : '订单详情' }}</h1>
          <el-button link type="primary" @click="backToOrders">← 返回订单列表</el-button>
        </div>
        <p class="sub">接口 GET /api/outlets/{{ outletId }}/orders/{{ orderId }}</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </header>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="block" />

    <div v-else v-loading="loading">
      <el-descriptions v-if="detail" :column="3" border class="block">
        <el-descriptions-item label="门店">{{ outlet?.name ?? `#${outletId}` }}</el-descriptions-item>
        <el-descriptions-item label="订单号">{{ detail.order.reference }}</el-descriptions-item>
        <el-descriptions-item label="ID">{{ detail.order.id }}</el-descriptions-item>
        <el-descriptions-item label="下单时间">{{ formatDateTime(detail.order.orderDate) }}</el-descriptions-item>
        <el-descriptions-item label="支付方式">{{ detail.order.payment || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="ORDER_STATE_TAG[detail.order.state]">
            {{ detail.order.stateName || detail.order.state }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="实付金额">{{ formatMoney(detail.order.totalPaid) }}</el-descriptions-item>
      </el-descriptions>

      <h2>订单行</h2>
      <el-table :data="detail?.lines ?? []" stripe show-summary :summary-method="summarize" class="table">
        <el-table-column label="SKU" min-width="200">
          <template #default="{ row }">{{ row.reference || '—' }}</template>
        </el-table-column>
        <el-table-column prop="name" label="商品" min-width="260" />
        <el-table-column prop="quantity" label="数量" width="80" align="right" />
        <el-table-column label="已退" width="80" align="right">
          <template #default="{ row }">{{ row.quantityRefunded || '' }}</template>
        </el-table-column>
        <el-table-column label="单价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="小计" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalPrice) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { getOutlet, type Outlet } from '../api/outlet'
import { getOrder, ORDER_STATE_TAG, type OrderLine, type PosOrderDetail } from '../api/order'

const route = useRoute()
const router = useRouter()

const outletId = computed(() => Number(route.params.id))
const orderId = computed(() => Number(route.params.orderId))
const isPositiveInt = (n: number) => Number.isInteger(n) && n > 0

const outlet = ref<Outlet | null>(null)
const detail = ref<PosOrderDetail | null>(null)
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
    router.push({ name: 'outlet-orders', params: { id: outletId.value } })
  }
}

// 合计行只加数量和小计；单价、已退加起来没有意义
function summarize({ data }: { data: OrderLine[] }) {
  const qty = data.reduce((sum, line) => sum + line.quantity, 0)
  const total = data.reduce((sum, line) => sum + (line.totalPrice ?? 0), 0)
  return ['合计', '', String(qty), '', '', formatMoney(total)]
}

function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

function formatMoney(value: number | null) {
  return value == null ? '—' : value.toFixed(2)
}

function describeError(e: unknown): string {
  if (axios.isAxiosError(e)) {
    const status = e.response?.status
    const message = e.response?.data?.message
    if (status === 404) return message ? `404：${message}` : `404：门店 ${outletId.value} 下没有订单 ${orderId.value}`
    if (status === 400) return '400：参数格式不对'
    if (!e.response || (status !== undefined && status >= 500)) {
      return '连不上后端：请确认 WkposLabApplication 已经在 8090 端口启动'
    }
    return `请求失败：HTTP ${status}`
  }
  return String(e)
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

.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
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

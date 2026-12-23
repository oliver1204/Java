<template>
  <section class="page">
    <header class="page-header">
      <div>
        <div class="title-row">
          <h1>{{ outlet ? `${outlet.name} · 订单` : '订单' }}</h1>
          <el-button link type="primary" @click="backToOutlets">← 返回门店列表</el-button>
        </div>
        <p class="sub">接口 GET /api/outlets/{{ outletId }}/orders，不选日期时后端默认最近 30 天</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </header>

    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        @change="search"
      />
      <el-select v-model="state" placeholder="全部状态" clearable class="state-select" @change="search">
        <el-option v-for="s in ORDER_STATES" :key="s" :label="s" :value="s" />
      </el-select>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />

    <template v-else>
      <el-table v-loading="loading" :data="orders" stripe class="table">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="reference" label="订单号" min-width="140" />
        <el-table-column label="下单时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.orderDate) }}</template>
        </el-table-column>
        <el-table-column label="实付金额" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalPaid) }}</template>
        </el-table-column>
        <el-table-column prop="payment" label="支付方式" min-width="120" />
        <el-table-column label="状态" min-width="160">
          <template #default="{ row }">
            <el-tag :type="ORDER_STATE_TAG[row.state as OrderState]">{{ row.stateName || row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openOrder(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        class="pagination"
        @current-change="load"
        @size-change="search"
      />
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { getOutlet, type Outlet } from '../api/outlet'
import { listOrders, ORDER_STATE_TAG, ORDER_STATES, type OrderState, type PosOrder } from '../api/order'

const route = useRoute()
const router = useRouter()

// 路由参数永远是字符串，调接口前转成数字
const outletId = computed(() => Number(route.params.id))
// /outlets/abc/orders、/outlets/0/orders 这类 id 在前端就能拦下，不用发请求等后端回 400
const isValidId = computed(() => Number.isInteger(outletId.value) && outletId.value > 0)
const invalidIdMessage = computed(() => `门店 id 不合法：${route.params.id}（必须是正整数）`)

const outlet = ref<Outlet | null>(null)
const orders = ref<PosOrder[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const dateRange = ref<[string, string] | null>(null)
const state = ref<OrderState | undefined>()
const loading = ref(false)
const error = ref('')

async function load() {
  if (!isValidId.value) {
    error.value = invalidIdMessage.value
    return
  }
  loading.value = true
  error.value = ''
  try {
    const [from, to] = dateRange.value ?? []
    const result = await listOrders(outletId.value, {
      from,
      to,
      page: page.value,
      size: size.value,
      state: state.value || undefined,
    })
    orders.value = result.items
    total.value = result.total
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

// 筛选条件变了要回到第 1 页
function search() {
  page.value = 1
  load()
}

async function loadOutlet() {
  try {
    outlet.value = await getOutlet(outletId.value)
  } catch {
    outlet.value = null
  }
}

function openOrder(row: PosOrder) {
  router.push({ name: 'order-detail', params: { id: outletId.value, orderId: row.id } })
}

function backToOutlets() {
  router.push({ name: 'outlets' })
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
    if (status === 404) return `404：门店 ${route.params.id} 不存在`
    if (status === 400) return '400：参数格式不对'
    if (!e.response || (status !== undefined && status >= 500)) {
      return '连不上后端：请确认 WkposLabApplication 已经在 8090 端口启动'
    }
    return `请求失败：HTTP ${status}`
  }
  return String(e)
}

// 同一个组件在 /outlets/1/orders → /outlets/2/orders 之间切换时会被复用，所以监听 id 而不是只用 onMounted
watch(
  outletId,
  () => {
    page.value = 1
    
    loadOutlet()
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

.sub {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin: 20px 0 12px;
}

.state-select {
  width: 240px;
}

.table {
  width: 100%;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

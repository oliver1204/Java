<template>
  <section class="page">
    <header class="page-header">
      <div>
        <el-breadcrumb separator="/" class="crumbs">
          <el-breadcrumb-item :to="{ name: 'outlets' }">门店列表</el-breadcrumb-item>
          <el-breadcrumb-item>{{ outletLabel }} · 订单</el-breadcrumb-item>
        </el-breadcrumb>
        <h1>{{ outlet ? `${outlet.name} · 订单` : '订单' }}</h1>
        <p class="sub">接口 GET /api/outlets/{{ outletId }}/orders，不选日期时后端默认最近 30 天</p>
      </div>
    </header>

    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        class="filter"
      />
      <el-select v-model="state" placeholder="全部状态" clearable class="filter">
        <el-option v-for="s in ORDER_STATES" :key="s" :label="s" :value="s" />
      </el-select>
      <el-input v-model="reference" placeholder="订单号" clearable class="filter" @keyup.enter="query" />
      <div class="actions">
        <el-button type="primary" :loading="loading" @click="query">查询</el-button>
      </div>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />

    <template v-else>
      <el-table v-loading="loading" :data="orders" stripe class="table clickable" @row-click="openOrder">
        <el-table-column prop="id" label="POS ID" width="90" />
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
            <el-button link size="small" type="primary" @click.stop="openOrder(row)">订单详情</el-button>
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
import { describeError } from '../api/error'
import { getOutlet, type Outlet } from '../api/outlet'
import { listOrders, ORDER_STATE_TAG, ORDER_STATES, type OrderQuery, type OrderState, type PosOrder } from '../api/order'

const route = useRoute()
const router = useRouter()

// 路由参数永远是字符串，调接口前转成数字
const outletId = computed(() => Number(route.params.id))
// /outlets/abc/orders、/outlets/0/orders 这类 id 在前端就能拦下，不用发请求等后端回 400
const isValidId = computed(() => Number.isInteger(outletId.value) && outletId.value > 0)
const invalidIdMessage = computed(() => `门店 id 不合法：${route.params.id}（必须是正整数）`)

const outlet = ref<Outlet | null>(null)
const outletLabel = computed(() => outlet.value?.name ?? `门店 #${route.params.id}`)
const orders = ref<PosOrder[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const dateRange = ref<[string, string] | null>(null)
const state = ref<OrderState | undefined>()
const reference = ref('')
// 筛选框里的值只是草稿，点"查询"才生效；翻页、改每页条数都按已生效的条件查
const applied = ref<OrderQuery>({})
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
    const result = await listOrders(outletId.value, {
      ...applied.value,
      page: page.value,
      size: size.value,
    })
    orders.value = result.items
    total.value = result.total
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

// 条件变了才回到第 1 页重新查；条件没变就停在当前页刷新
function query() {
  const [from, to] = dateRange.value ?? []
  const next: OrderQuery = { from, to, state: state.value || undefined, reference: reference.value.trim() || undefined }
  if (JSON.stringify(next) === JSON.stringify(applied.value)) {
    load()
    return
  }
  applied.value = next
  search()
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

function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

function formatMoney(value: number | null) {
  return value == null ? '—' : value.toFixed(2)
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

.sub {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

/* 日期、状态、订单号、按钮区四栏等宽；按钮在最后一栏里靠右，栏内其余地方空着 */
.toolbar {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  align-items: center;
  gap: 1rem;
  margin: 20px 0 12px;
}

/* 日期范围框的 class 落在 Element 内部元素上，拿不到 scoped 属性，要用 :deep 才能撑满本栏；否则它保持默认 350px 溢出，把间隙吃掉 */
.toolbar :deep(.filter) {
  box-sizing: border-box;
  width: 100%;
}

.actions {
  display: flex;
  justify-content: flex-end;
}

.table {
  width: 100%;
}

.clickable :deep(.el-table__row) {
  cursor: pointer;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

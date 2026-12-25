<template>
  <section class="page">
    <header class="page-header">
      <div>
        <el-breadcrumb separator="/" class="crumbs">
          <el-breadcrumb-item :to="{ name: 'outlets' }">门店列表</el-breadcrumb-item>
          <el-breadcrumb-item>{{ outletLabel }} · 日报</el-breadcrumb-item>
        </el-breadcrumb>
        <h1>{{ outletLabel }} · 日报</h1>
        <p class="sub">接口 GET /api/outlets/{{ outletId }}/daily-report，不选日期时后端取门店时区的今天</p>
      </div>
    </header>

    <div class="toolbar">
      <el-date-picker
        v-model="date"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="选择日期"
        :disabled-date="isFuture"
        class="filter"
      />
      <div class="actions">
        <el-button type="primary" :loading="loading" @click="query">查询</el-button>
      </div>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />

    <div v-else v-loading="loading">
      <template v-if="report">
        <p class="report-date">{{ report.date }} 的经营情况</p>

        <div class="kpis">
          <el-card v-for="kpi in kpis" :key="kpi.label" shadow="never">
            <el-statistic :title="kpi.label" :value="kpi.value" :precision="kpi.precision" />
            <p v-if="kpi.note" class="kpi-note">{{ kpi.note }}</p>
          </el-card>
        </div>

        <h2>按订单状态</h2>
        <el-table :data="report.byState" stripe empty-text="当天没有订单" class="table">
          <el-table-column label="状态" min-width="200">
            <template #default="{ row }">
              <el-tag :type="ORDER_STATE_TAG[row.state as OrderState]">{{ row.stateName || row.state }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="orderCount" label="订单数" width="120" align="right" />
          <el-table-column label="实付合计" width="160" align="right">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
        </el-table>

        <h2>热销商品</h2>
        <el-table :data="report.topProducts" stripe empty-text="当天没有卖出商品" class="table">
          <el-table-column type="index" label="#" width="60" />
          <el-table-column prop="productName" label="商品" min-width="320" />
          <el-table-column prop="quantity" label="数量" width="120" align="right" />
          <el-table-column label="金额" width="160" align="right">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { describeError } from '../api/error'
import { getOutlet, type Outlet } from '../api/outlet'
import { ORDER_STATE_TAG, type OrderState } from '../api/order'
import { getDailyReport, type DailyReport } from '../api/report'

const route = useRoute()
const router = useRouter()

const outletId = computed(() => Number(route.params.id))
const isValidId = computed(() => Number.isInteger(outletId.value) && outletId.value > 0)
// 日期放在地址栏 ?date= 里，刷新页面或把链接发给别人都能回到同一天
const routeDate = computed(() => (typeof route.query.date === 'string' ? route.query.date : undefined))

const outlet = ref<Outlet | null>(null)
const outletLabel = computed(() => outlet.value?.name ?? `门店 #${route.params.id}`)
const date = ref<string | undefined>(routeDate.value)
const report = ref<DailyReport | null>(null)
const loading = ref(false)
const error = ref('')

const kpis = computed(() => {
  const r = report.value
  if (!r) return []
  return [
    { label: '订单数', value: r.orderCount, precision: 0 },
    { label: '销售额', value: r.salesAmount, precision: 2 },
    { label: '净销售额', value: r.netAmount, precision: 2, note: '销售额 − 退款额' },
    { label: '退款', value: r.refundAmount, precision: 2, note: `${r.refundCount} 单` },
    { label: '客单价', value: r.averageOrderValue ?? 0, precision: 2, note: r.averageOrderValue == null ? '当天没有订单' : '' },
    { label: '优惠总额', value: r.discountAmount, precision: 2, note: '已体现在实付里，仅供参考' },
  ]
})

async function load() {
  if (!isValidId.value) {
    error.value = `门店 id 不合法：${route.params.id}（必须是正整数）`
    return
  }
  loading.value = true
  error.value = ''
  try {
    report.value = await getDailyReport(outletId.value, routeDate.value)
    date.value = report.value.date
  } catch (e) {
    report.value = null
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

// 换了日期就写进地址栏，由下面的 watch 去查；日期没变就当刷新
function query() {
  if (date.value === routeDate.value) {
    load()
    return
  }
  router.replace({ query: { ...route.query, date: date.value || undefined } })
}

function isFuture(d: Date) {
  return d.getTime() > Date.now()
}

function formatMoney(value: number | null) {
  return value == null ? '—' : value.toFixed(2)
}

watch(outletId, loadOutlet, { immediate: true })
watch([outletId, routeDate], load, { immediate: true })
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

/* 和订单列表的筛选行一致：四栏等宽，日期占第一栏，按钮在最后一栏靠右 */
.toolbar {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  align-items: center;
  gap: 1rem;
  margin: 20px 0 12px;
}

/* 日期框的 class 落在 Element 内部元素上，拿不到 scoped 属性，要用 :deep 才能撑满本栏 */
.toolbar :deep(.filter) {
  box-sizing: border-box;
  width: 100%;
}

.actions {
  display: flex;
  justify-content: flex-end;
  grid-column: 4;
}

.report-date {
  margin: 8px 0 12px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.kpis {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1rem;
}

.kpi-note {
  margin: 6px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.table {
  width: 100%;
}
</style>

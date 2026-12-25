
<template>
  <section class="page">
    <header class="page-header">
      <div>
        <h1>门店</h1>
        <p class="sub">数据来自 PS 表 ps_wkpos_outlets，接口 GET /api/outlets</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </header>

    <div class="toolbar">
      <el-switch v-model="onlyActive" active-text="只看营业中"  @change="load"/>
      <div class="lookup">
        <el-input v-model="lookupId" placeholder="输入门店 id，试试 3 / 99 / abc" clearable @keyup.enter="lookup" />
        <el-button type="primary" :disabled="!lookupId" @click="lookup">查询</el-button>
      </div>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />

    <el-table v-else v-loading="loading" :data="outlets" stripe @row-click="openDetail" class="table">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="门店" min-width="220" />
      <el-table-column prop="city" label="城市" min-width="140" />
      <el-table-column prop="postcode" label="邮编" width="90" />
      <el-table-column label="仓库 ID" width="100">
        <template #default="{ row }">{{ row.idWarehouse ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="电话" width="90" />
      <el-table-column prop="timezone" label="时区" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.active ? 'success' : 'info'">{{ row.active ? '营业中' : '已停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link size="small" type="primary" @click.stop="viewOrders(row)">查看订单</el-button>
          <el-button link size="small" type="primary" @click.stop="viewDailyReport(row)">日报</el-button>
        </template>
      </el-table-column>
    </el-table>
    <p class="hint">点击任意一行，会调用 GET /api/outlets/{id} 查看详情</p>

    <el-dialog v-model="detailVisible" title="门店详情" width="480px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="门店">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="城市">{{ detail.city }}</el-descriptions-item>
        <el-descriptions-item label="邮编">{{ detail.postcode ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="仓库 ID">{{ detail.idWarehouse ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ detail.active ? '营业中' : '已停用' }}</el-descriptions-item>
        <el-descriptions-item label="电话">{{ detail.phone }}</el-descriptions-item>
        <el-descriptions-item label="时区">{{ detail.timezone ?? '—' }}</el-descriptions-item>
      </el-descriptions>
      <details class="raw">
        <summary>后端返回的原始 JSON</summary>
        <pre>{{ JSON.stringify(detail, null, 2) }}</pre>
      </details>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '../api/http'
import { getOutlet, listOutlets, type Outlet } from '../api/outlet'

const outlets = ref<Outlet[]>([])
const loading = ref(false)
const error = ref('')
const onlyActive = ref(false)

// 目前在前端过滤。第 1 课 练习 2 做完后端的 ?active=true 后，可以改成把参数传给后端
async function load() {
  loading.value = true
  error.value = ''
  try {
    const active = onlyActive.value || undefined
    outlets.value = await listOutlets(active)
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

// ---- 详情：调用 GET /api/outlets/{id} ----
const detailVisible = ref(false)
const detail = ref<Outlet | null>(null)

async function openDetail(row: Outlet) {
  try {
    detail.value = await getOutlet(row.id)
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(describeError(e))
  }
}

const router = useRouter()
function viewOrders(row: Outlet) {
  router.push({ name: 'outlet-orders', params: { id: row.id } })
}

function viewDailyReport(row: Outlet) {
  router.push({ name: 'outlet-daily-report', params: { id: row.id } })
}

// ---- 手动输入 id 查询，用来观察 404 / 400 ----
const lookupId = ref('')
async function lookup() {
  try {
    // 故意不在前端校验，输入 abc 可以看到后端返回 400，输入 99 可以看到 404
    const { data } = await http.get<Outlet>(`/outlets/${encodeURIComponent(lookupId.value)}`)
    detail.value = data
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(describeError(e))
  }
}

function describeError(e: unknown): string {
  if (axios.isAxiosError(e)) {
    const status = e.response?.status
    if (status === 404) return '404：门店不存在'
    if (status === 400) return '400：参数格式不对（id 必须是数字）'
    if (!e.response || (status !== undefined && status >= 500)) {
      return '连不上后端：请确认 WkposLabApplication 已经在 8090 端口启动'
    }
    return `请求失败：HTTP ${status}`
  }
  return String(e)
}

onMounted(load)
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
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin: 20px 0 12px;
}

.lookup {
  display: flex;
  gap: 8px;
  width: min(100%, 360px);
}

.table {
  width: 100%;
  cursor: pointer;
}

.hint {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.raw {
  margin-top: 16px;
  font-size: 12px;
}

.raw pre {
  background: var(--el-fill-color-light);
  padding: 12px;
  border-radius: 6px;
  overflow-x: auto;
}
</style>

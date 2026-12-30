<template>
  <div ref="el" class="chart"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps<{ rows: { hour: number; amount: number }[] }>()

const el = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null

function render() {
  chart?.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: props.rows.map((r) => `${String(r.hour).padStart(2, '0')}:00`) },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', data: props.rows.map((r) => r.amount) }],
  })
}

onMounted(() => {
  chart = echarts.init(el.value)
  render()
})

watch(() => props.rows, render)

onBeforeUnmount(() => {
  chart?.dispose()
})
</script>

<style scoped>
.chart {
  width: 100%;
  height: 280px;
}
</style>

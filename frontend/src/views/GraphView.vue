<template>
  <div class="graph-view">
    <el-card class="graph-card">
      <template #header>
        <div class="graph-header">
          <div class="header-left">
            <span class="title">隐性关系图谱</span>
            <el-tag v-if="summary" type="info" size="small">
              共 {{ summary.totalNodes }} 个客户 · {{ summary.edgeCount }} 条关系
            </el-tag>
            <el-tag v-if="summary?.nightOwlCount > 0" type="warning" size="small" effect="dark">
              {{ summary.nightOwlCount }} 个夜猫子高潜
            </el-tag>
            <el-tag v-if="summary?.lowEfficiencyCount > 0" type="info" size="small">
              {{ summary.lowEfficiencyCount }} 个低效客户
            </el-tag>
          </div>
          <div class="header-actions">
            <el-button size="small" type="warning" @click="handleSeedMockData" :loading="seeding">
              注入演示数据
            </el-button>
            <el-button size="small" @click="loadTestData" :loading="loading">
              快速测试(硬编码)
            </el-button>
            <el-button size="small" @click="fetchData" :loading="loading">
              刷新
            </el-button>
          </div>
        </div>
      </template>

      <!-- 图例说明 -->
      <div v-if="legend" class="graph-legend">
        <div class="legend-section">
          <span class="legend-title">节点类型：</span>
          <span v-for="item in legend.nodes" :key="item.label" class="legend-item">
            <span class="legend-dot" :style="{ backgroundColor: item.color }"></span>
            {{ item.label }}
          </span>
        </div>
        <div class="legend-section">
          <span class="legend-title">连线含义：</span>
          <span v-for="item in legend.edges" :key="item.label" class="legend-item">
            <span class="legend-line" :style="{ backgroundColor: item.color }"></span>
            {{ item.label }}
          </span>
        </div>
      </div>

      <!-- 图表或空状态 -->
      <div v-if="showEmpty" class="empty-state">
        <el-empty :description="emptyReason">
          <el-button type="primary" @click="loadTestData">硬编码测试数据</el-button>
          <el-button type="warning" style="margin-left:8px" @click="handleSeedMockData" :loading="seeding">注入演示数据</el-button>
        </el-empty>
      </div>
      <div v-else ref="chartRef" class="graph-chart"></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { getGraphAnalysis, seedGraphMockData } from '@/api/graph'

const chartRef = ref(null)
const loading = ref(false)
const seeding = ref(false)
const showEmpty = ref(false)
const emptyReason = ref('暂无关系数据')
const legend = ref(null)
const summary = ref(null)

let chartInstance = null

// ================================================================
//  分类映射：后端枚举字符串 → ECharts categories 数组索引
// ================================================================
const CATEGORY_INDEX = {
  NORMAL: 0,
  NIGHT_OWL: 1,
  LOW_EFFICIENCY: 2
}

const CATEGORIES = [
  { name: '普通客户', itemStyle: { color: '#409eff' } },
  { name: '夜猫子高潜', itemStyle: { color: '#FFD700' } },
  { name: '低效客户', itemStyle: { color: '#909399' } }
]

function getSymbolSize(cat) {
  if (cat === 'NIGHT_OWL') return 65
  if (cat === 'LOW_EFFICIENCY') return 45
  return 50
}

// ================================================================
//  数据加载
// ================================================================

const fetchData = async () => {
  loading.value = true
  showEmpty.value = false
  try {
    const graphData = await getGraphAnalysis()
    console.log('图谱数据(API):', graphData)

    if (!graphData || !graphData.nodes || graphData.nodes.length === 0) {
      showEmpty.value = true
      emptyReason.value = '暂无关系数据，请先注入演示数据或添加客户和标签'
      return
    }

    legend.value = graphData.legend || null
    summary.value = graphData.summary || null
    await nextTick()
    renderGraph(graphData.nodes, graphData.edges || [])
  } catch (error) {
    console.error('获取图谱数据失败:', error)
    showEmpty.value = true
    emptyReason.value = '接口调用失败：' + (error.message || '网络错误') + '，请检查后端服务'
  } finally {
    loading.value = false
  }
}

const handleSeedMockData = async () => {
  seeding.value = true
  try {
    const result = await seedGraphMockData()
    console.log('Mock注入结果:', result)
    ElMessage.success('演示数据注入成功，正在刷新图谱...')
    await fetchData()
  } catch (error) {
    console.error('seedMockData error:', error)
    ElMessage.error('注入失败: ' + (error.message || '未知错误'))
  } finally {
    seeding.value = false
  }
}

// ================================================================
//  硬编码测试数据（快速验证 ECharts 渲染）
// ================================================================

const loadTestData = () => {
  console.log('加载硬编码测试数据...')
  showEmpty.value = false
  legend.value = {
    nodes: [
      { label: '夜猫子高潜', color: '#FFD700' },
      { label: '低效客户', color: '#909399' },
      { label: '普通客户', color: '#409eff' }
    ],
    edges: [
      { label: '同夜群体（金色连线）', color: '#FFD700' }
    ]
  }
  summary.value = { totalNodes: 3, edgeCount: 1, nightOwlCount: 2, lowEfficiencyCount: 1 }

  const testNodes = [
    { id: '1', name: '张夜猫', categoryValue: 'NIGHT_OWL', tags: ['高净值'], lastContactTime: '2026-05-11T23:00:00', intimacyScore: 85 },
    { id: '2', name: '李深度', categoryValue: 'NIGHT_OWL', tags: ['高净值'], lastContactTime: '2026-05-11T23:30:00', intimacyScore: 90 },
    { id: '3', name: '赵比价', categoryValue: 'LOW_EFFICIENCY', tags: ['比价'], lastContactTime: null, intimacyScore: 10 }
  ]
  const testEdges = [
    { source: '1', target: '2', label: '同夜群体', lineStyle: { color: '#FFD700', width: 4, curveness: 0.3 } }
  ]

  nextTick(() => renderGraph(testNodes, testEdges))
}

// ================================================================
//  ECharts 渲染
// ================================================================

const renderGraph = (nodes, edges) => {
  console.log('renderGraph nodes:', nodes)
  console.log('renderGraph edges:', edges)

  if (!chartRef.value) {
    console.error('chartRef.value 为 null，DOM 尚未挂载')
    return
  }

  // 节点 → ECharts data 格式
  const nodeMap = new Map()
  for (const n of nodes) {
    const id = String(n.id)
    if (nodeMap.has(id)) continue

    const categoryKey = n.categoryValue || n.category || 'NORMAL'
    const catIndex = CATEGORY_INDEX[categoryKey] ?? 0

    nodeMap.set(id, {
      id: id,
      name: n.name || id,
      category: catIndex,
      symbolSize: getSymbolSize(categoryKey),
      value: [0, 0],
      itemStyle: {
        color: CATEGORIES[catIndex].itemStyle.color,
        borderColor: CATEGORIES[catIndex].itemStyle.color,
        borderWidth: 2,
        shadowBlur: categoryKey === 'NIGHT_OWL' ? 15 : 5,
        shadowColor: categoryKey === 'NIGHT_OWL' ? 'rgba(255,215,0,0.5)' : 'transparent'
      },
      // 自定义数据（给 tooltip 用）
      _tags: n.tags || [],
      _lastContactTime: n.lastContactTime || null,
      _intimacyScore: n.intimacyScore ?? null,
      _categoryLabel: CATEGORIES[catIndex].name
    })
  }

  // 边 → ECharts edges 格式
  const echartEdges = (edges || []).map(e => {
    const ls = e.lineStyle || {}
    return {
      source: String(e.source),
      target: String(e.target),
      label: {
        show: true,
        formatter: e.label || '',
        fontSize: 11,
        color: '#666'
      },
      lineStyle: {
        color: ls.color || '#67C23A',
        width: ls.width || 2,
        curveness: ls.curveness || 0.2,
        opacity: 0.85
      }
    }
  })

  const option = {
    backgroundColor: '#fafafa',
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255,255,255,0.95)',
      borderColor: '#ddd',
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: '#333', fontSize: 13 },
      formatter: (params) => {
        if (params.dataType === 'node') {
          const d = params.data
          const tags = d._tags?.length
            ? `<div style="color:#909399;margin-top:4px">标签：${d._tags.join('、')}</div>`
            : ''
          const time = d._lastContactTime
            ? `<div style="color:#909399">最近活跃：${d._lastContactTime.substring(11, 16)}</div>`
            : ''
          const score = d._intimacyScore != null
            ? `<div style="color:#909399">亲密度：${d._intimacyScore}</div>`
            : ''
          return `<div style="font-weight:600">${d.name}</div><div style="color:#909399;margin:4px 0">${d._categoryLabel}</div>${tags}${time}${score}`
        }
        return `<div style="font-weight:600;color:#409eff">${params.data.label?.formatter || ''}</div>`
      }
    },
    series: [{
      type: 'graph',
      layout: 'force',
      force: {
        repulsion: 400,
        edgeLength: [80, 200],
        gravity: 0.1,
        layoutAnimation: true
      },
      roam: true,
      draggable: true,
      nodeScaleRatio: 0.8,
      data: Array.from(nodeMap.values()),
      edges: echartEdges,
      categories: CATEGORIES,
      label: {
        show: true,
        position: 'bottom',
        fontSize: 12,
        fontWeight: 'bold',
        color: '#303133'
      },
      emphasis: {
        focus: 'adjacency',
        itemStyle: { borderWidth: 3, shadowBlur: 20 },
        lineStyle: { width: 5, shadowBlur: 12 }
      }
    }]
  }

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
    window.addEventListener('resize', handleResize)
  }
  chartInstance.setOption(option, { notMerge: true })
}

const handleResize = () => {
  chartInstance?.resize()
}

onMounted(async () => {
  await nextTick()
  fetchData()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  chartInstance = null
})
</script>

<style scoped>
.graph-view {
  padding: 0;
}

.graph-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
}

.graph-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.graph-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 16px 32px;
  padding: 10px 16px;
  background-color: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 12px;
  font-size: 13px;
}

.legend-section {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.legend-title {
  font-weight: 600;
  color: #606266;
  flex-shrink: 0;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #606266;
  white-space: nowrap;
}

.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: 0 0 4px rgba(0,0,0,0.15);
}

.legend-line {
  display: inline-block;
  width: 24px;
  height: 3px;
  border-radius: 2px;
  flex-shrink: 0;
}

.graph-chart {
  width: 100%;
  height: 580px;
  border-radius: 4px;
  background-color: #fafafa;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  padding: 40px 0;
}
</style>

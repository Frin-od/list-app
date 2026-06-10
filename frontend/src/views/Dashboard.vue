<template>
  <div class="dashboard">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// DASHBOARD</span>
        <h1>作战<span class="gradient-text">指挥中心</span></h1>
      </div>
      <div class="page-header__actions">
        <!-- 实时时钟：Scandi 风格圆角胶囊，与 .badge 视觉一致 -->
        <div class="clock badge">
          <el-icon class="clock__icon"><Clock /></el-icon>
          <div class="clock__text">
            <div class="clock__date">{{ currentDate }}</div>
            <div class="clock__time">{{ currentTime }}</div>
          </div>
        </div>
        <!-- "在线"徽章保持原位置 -->
        <div class="page-header__badge badge">
          <span class="badge-dot"></span>
          <span class="text-xs font-semibold">在线</span>
        </div>
      </div>
    </div>

    <!-- AI 高意向商机 -->
    <TopOpportunities />

    <!-- Stats Grid -->
    <div class="stats-grid">
      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-blue);">
            <el-icon size="18" style="color: var(--theme-primary);"><User /></el-icon>
          </div>
          <span class="stat-card__label">客户总数</span>
        </div>
        <div class="stat-value">{{ stats.customerCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">累计</span>
        </div>
      </div>

      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-mint);">
            <el-icon size="18" style="color: var(--lab-success);"><Plus /></el-icon>
          </div>
          <span class="stat-card__label">本月新增</span>
        </div>
        <div class="stat-value gradient-text">+{{ stats.thisMonthNew || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">{{ currentMonth }}</span>
        </div>
      </div>

      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-peach);">
            <el-icon size="18" style="color: var(--lab-warning);"><CollectionTag /></el-icon>
          </div>
          <span class="stat-card__label">标签总数</span>
        </div>
        <div class="stat-value">{{ stats.tagCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">已分类</span>
        </div>
      </div>

      <div class="stat-card stat-card--highlight glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-lavender);">
            <el-icon size="18" style="color: #9333ea;"><Star /></el-icon>
          </div>
          <span class="stat-card__label">VIP 客户</span>
        </div>
        <div class="stat-value">{{ stats.vipCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm badge--warning">高价值</span>
        </div>
      </div>
    </div>

    <!-- Charts Section -->
    <div class="charts-section">
      <h2 class="section-title">数据分析</h2>
      <div class="charts-grid">
        <div class="chart-card glass-card">
          <h3 class="chart-title">近30天新增客户趋势</h3>
          <TrendChart :data="chartData.monthlyTrend || []" />
        </div>
        <div class="chart-card glass-card">
          <h3 class="chart-title">客户标签分布</h3>
          <PieChart :data="chartData.tagDistribution || []" />
        </div>
      </div>
    </div>

    <!-- Quick Actions -->
    <div class="actions-section">
      <h2 class="section-title">快捷操作</h2>
      <div class="actions-grid">
        <button class="action-btn glass-card" @click="$router.push('/customers')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-blue);">
            <el-icon size="24" style="color: var(--theme-primary);"><Plus /></el-icon>
          </div>
          <span class="action-btn__label">新增客户</span>
        </button>
        <button class="action-btn glass-card" @click="$router.push('/tags')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-mint);">
            <el-icon size="24" style="color: var(--lab-success);"><Collection /></el-icon>
          </div>
          <span class="action-btn__label">标签管理</span>
        </button>
        <button class="action-btn glass-card" @click="$router.push('/graph')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-peach);">
            <el-icon size="24" style="color: var(--lab-warning);"><Connection /></el-icon>
          </div>
          <span class="action-btn__label">查看图谱</span>
        </button>
        <button class="action-btn glass-card" @click="$router.push('/marketing')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-lavender);">
            <el-icon size="24" style="color: #9333ea;"><Promotion /></el-icon>
          </div>
          <span class="action-btn__label">批量营销</span>
        </button>
      </div>
    </div>

    <!-- Customer Detail Drawer -->
    <el-drawer
      v-model="drawerStore.drawerVisible"
      size="80%"
      :with-header="false"
      class="customer-drawer"
      @close="handleDrawerClose"
    >
      <div class="drawer-header">
        <el-button size="small" @click="drawerStore.closeDrawer()" class="btn-default">
          <el-icon><Close /></el-icon> 关闭
        </el-button>
      </div>
      <CustomerDetail v-if="drawerStore.currentCustomerId" :customer-id="drawerStore.currentCustomerId" embedded />
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { User, Plus, CollectionTag, Star, Collection, Connection, Promotion, Close, Clock } from '@element-plus/icons-vue'
import request from '../api/request.js'
import TrendChart from '../components/charts/TrendChart.vue'
import PieChart from '../components/charts/PieChart.vue'
import TopOpportunities from '../components/ai/TopOpportunities.vue'
import CustomerDetail from './CustomerDetail.vue'
import { useCustomerDrawerStore } from '@/store/customerDrawer'
import { trackPageEnter, trackPageLeave } from '@/utils/behaviorTracker'

const drawerStore = useCustomerDrawerStore()

const stats = ref({
  customerCount: 0,
  thisMonthNew: 0,
  tagCount: 0,
  vipCount: 0
})

const chartData = ref({
  monthlyTrend: [],
  tagDistribution: []
})

const currentMonth = computed(() => {
  const now = new Date()
  return now.toLocaleDateString('zh-CN', { month: 'short', year: 'numeric' })
})

// === 实时时钟 ===
const currentDate = ref('')
const currentTime = ref('')
let clockTimer = null
const pad2 = (n) => String(n).padStart(2, '0')
const weekMap = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const updateClock = () => {
  const d = new Date()
  currentDate.value = `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${weekMap[d.getDay()]}`
  currentTime.value = `${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
}

const fetchStats = async () => {
  try {
    const data = await request.get('/dashboard/stats')
    stats.value = data
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

const fetchChartData = async () => {
  try {
    const data = await request.get('/dashboard/charts')
    chartData.value = data
  } catch (error) {
    console.error('获取图表数据失败:', error)
  }
}

const handleDrawerClose = () => {
  trackPageLeave('customer_detail_drawer')
}

watch(() => drawerStore.drawerVisible, (visible) => {
  if (visible) {
    trackPageEnter('customer_detail_drawer')
  }
})

onMounted(() => {
  fetchStats()
  fetchChartData()
  trackPageEnter('dashboard')
  updateClock()
  clockTimer = setInterval(updateClock, 1000)
})

onUnmounted(() => {
  trackPageLeave('dashboard')
  if (clockTimer) {
    clearInterval(clockTimer)
    clockTimer = null
  }
})
</script>

<style scoped>
.dashboard {
  max-width: 1200px;
  margin: 0 auto;
}

/* Page Header */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
}

.page-header__title .serial-number {
  font-size: 11px;
  color: var(--gray-400);
  display: block;
  margin-bottom: 4px;
}

.page-header__title h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.025em;
  color: var(--color-dark);
}

.page-header__actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* Clock — 复用 .badge 风格，遵循 Scandi 设计语言 */
.clock {
  padding: 6px 14px;
  font-weight: 500;
  color: var(--scandi-text-secondary);
}

.clock__icon {
  color: var(--scandi-wood);
  font-size: 14px;
}

.clock__text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.clock__date {
  font-size: 10px;
  font-weight: 500;
  color: var(--scandi-text-muted);
  letter-spacing: 0.02em;
}

.clock__time {
  font-size: 13px;
  font-weight: 700;
  color: var(--scandi-text);
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
}

/* Stats Grid */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-bottom: 40px;
}

@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

/* Stat Card */
.stat-card {
  padding: 24px;
}

.stat-card--highlight {
  background: linear-gradient(135deg, var(--pastel-lavender) 0%, var(--pastel-blue) 100%);
  border-color: rgba(147, 51, 234, 0.2);
}

.stat-card__header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.stat-card__label {
  font-size: 13px;
  font-weight: 500;
  color: var(--gray-500);
}

.stat-value {
  font-family: var(--font-display);
  font-size: 2.5rem;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--color-dark);
  margin-bottom: 12px;
  line-height: 1;
}

@media (max-width: 480px) {
  .stat-value {
    font-size: 1.75rem;
  }
}

.stat-card__footer {
  display: flex;
}

/* Badge Small */
.badge--sm {
  padding: 4px 10px;
  font-size: 10px;
}

.badge--warning {
  background: rgba(249, 115, 22, 0.15);
  color: var(--lab-warning);
  border-color: rgba(249, 115, 22, 0.2);
}

/* Actions Section */
.actions-section {
  margin-top: 32px;
}

/* Charts Section */
.charts-section {
  margin-top: 32px;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

@media (max-width: 768px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}

.chart-card {
  padding: 20px;
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--gray-700);
  margin: 0 0 16px 0;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-dark);
  margin-bottom: 20px;
}

.actions-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

@media (max-width: 768px) {
  .actions-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .actions-grid {
    grid-template-columns: 1fr;
  }
}

/* Action Button */
.action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 24px;
  cursor: pointer;
  border: none;
  text-align: center;
  transition: var(--lab-transition);
}

.action-btn:hover {
  transform: translateY(-4px);
  box-shadow: var(--glass-shadow-lg);
}

.action-btn__icon {
  flex-shrink: 0;
}

.action-btn__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--gray-700);
}

/* Drawer */
.drawer-header {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
  border-bottom: 1px solid var(--gray-100);
}

.btn-default {
  background: var(--glass-bg-light);
  border: 1px solid var(--gray-200);
  color: var(--gray-700);
}

.btn-default:hover {
  background: rgba(255, 255, 255, 0.9);
  border-color: var(--gray-300);
}

.customer-drawer :deep(.el-drawer__body) {
  padding: 0;
}
</style>

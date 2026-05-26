<template>
  <div class="dashboard">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// DASHBOARD</span>
        <h1>System <span class="gradient-text">Overview</span></h1>
      </div>
      <div class="page-header__badge badge">
        <span class="badge-dot"></span>
        <span class="text-xs font-semibold">Live</span>
      </div>
    </div>

    <!-- Stats Grid -->
    <div class="stats-grid">
      <!-- Stat Card 1 -->
      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-blue);">
            <el-icon size="18" style="color: var(--theme-primary);"><User /></el-icon>
          </div>
          <span class="stat-card__label">Total Customers</span>
        </div>
        <div class="stat-value">{{ stats.customerCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">All Time</span>
        </div>
      </div>

      <!-- Stat Card 2 -->
      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-mint);">
            <el-icon size="18" style="color: var(--lab-success);"><Plus /></el-icon>
          </div>
          <span class="stat-card__label">New This Month</span>
        </div>
        <div class="stat-value gradient-text">+{{ stats.thisMonthNew || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">{{ currentMonth }}</span>
        </div>
      </div>

      <!-- Stat Card 3 -->
      <div class="stat-card glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-peach);">
            <el-icon size="18" style="color: var(--lab-warning);"><CollectionTag /></el-icon>
          </div>
          <span class="stat-card__label">Total Tags</span>
        </div>
        <div class="stat-value">{{ stats.tagCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm">Classified</span>
        </div>
      </div>

      <!-- Stat Card 4 -->
      <div class="stat-card stat-card--highlight glass-card">
        <div class="stat-card__header">
          <div class="icon-box icon-box--sm" style="background: var(--pastel-lavender);">
            <el-icon size="18" style="color: #9333ea;"><Star /></el-icon>
          </div>
          <span class="stat-card__label">VIP Customers</span>
        </div>
        <div class="stat-value">{{ stats.vipCount || 0 }}</div>
        <div class="stat-card__footer">
          <span class="badge badge--sm badge--warning">High Value</span>
        </div>
      </div>
    </div>

    <!-- Quick Actions -->
    <div class="actions-section">
      <h2 class="section-title">Quick Actions</h2>
      <div class="actions-grid">
        <button class="action-btn glass-card" @click="$router.push('/customers')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-blue);">
            <el-icon size="24" style="color: var(--theme-primary);"><Plus /></el-icon>
          </div>
          <span class="action-btn__label">Add Customer</span>
        </button>
        <button class="action-btn glass-card" @click="$router.push('/tags')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-mint);">
            <el-icon size="24" style="color: var(--lab-success);"><Collection /></el-icon>
          </div>
          <span class="action-btn__label">Manage Tags</span>
        </button>
        <button class="action-btn glass-card" @click="$router.push('/graph')">
          <div class="action-btn__icon icon-box icon-box--lg" style="background: var(--pastel-peach);">
            <el-icon size="24" style="color: var(--lab-warning);"><Connection /></el-icon>
          </div>
          <span class="action-btn__label">View Graph</span>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { User, Plus, CollectionTag, Star, Collection, Connection } from '@element-plus/icons-vue'
import request from '../api/request.js'

const stats = ref({
  customerCount: 0,
  thisMonthNew: 0,
  tagCount: 0,
  vipCount: 0
})

const currentMonth = computed(() => {
  const now = new Date()
  return now.toLocaleDateString('en-US', { month: 'short', year: 'numeric' })
})

const fetchStats = async () => {
  try {
    const data = await request.get('/dashboard/stats')
    stats.value = data
  } catch (error) {
    console.error('Failed to fetch stats:', error)
  }
}

onMounted(() => {
  fetchStats()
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
</style>

<template>
  <div class="top-opportunities">
    <div class="section-header">
      <div class="section-header__left">
        <el-icon class="radar-icon"><TrendCharts /></el-icon>
        <span class="section-title">AI 高意向商机</span>
        <el-tag v-if="opportunities.length > 0" type="danger" size="small" effect="dark" class="count-tag">
          {{ opportunities.length }}
        </el-tag>
      </div>
      <el-button size="small" text @click="fetchOpportunities" :loading="loading">
        <el-icon><Refresh /></el-icon>
      </el-button>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="2" animated />
    </div>

    <!-- Empty -->
    <div v-else-if="opportunities.length === 0" class="empty-state">
      <el-icon size="28" style="color: var(--gray-300);"><TrendCharts /></el-icon>
      <span class="empty-text">暂无高意向商机，后台正在分析中，请稍后刷新页面</span>
    </div>

    <!-- Opportunities -->
    <template v-else>
      <!-- Action Banner -->
      <div class="radar-banner">
        <span class="banner-icon">🔥</span>
        <span class="banner-text">AI 雷达提醒：这 <strong>{{ opportunities.length }}</strong> 位客户今天极有可能签单，请优先跟进！</span>
      </div>

      <!-- Cards Scroll Container -->
      <div class="cards-container">
        <div
          v-for="item in opportunities"
          :key="item.customerId"
          class="opportunity-card glass-card"
          @click="handleCardClick(item)"
        >
          <div class="card-top">
            <span class="customer-name">{{ item.customerName || '未命名' }}</span>
            <el-tag type="danger" size="small" effect="dark" class="prob-tag">
              {{ item.closingProbability }}%
            </el-tag>
          </div>
          <div class="card-insight">
            {{ item.aiInsightSummary || '暂无洞察' }}
          </div>
          <div class="card-action">
            <span class="action-text">点击查看详情</span>
            <el-icon size="12"><ArrowRight /></el-icon>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { TrendCharts, Refresh, ArrowRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getDashboardSummary } from '@/api/radar'
import { useCustomerDrawerStore } from '@/store/customerDrawer'
import { trackClick } from '@/utils/behaviorTracker'

const drawerStore = useCustomerDrawerStore()

const loading = ref(false)
const opportunities = ref([])

const fetchOpportunities = async () => {
  loading.value = true
  try {
    const data = await getDashboardSummary()
    opportunities.value = data || []
    if (opportunities.value.length === 0) {
      ElMessage.info('暂无高意向商机，请先对客户进行 AI 分析')
    }
  } catch (e) {
    console.error('获取高意向商机失败:', e)
    ElMessage.error('获取商机数据失败')
  } finally {
    loading.value = false
  }
}

const handleCardClick = (item) => {
  trackClick(String(item.customerId), 'opportunity_card')
  drawerStore.openDrawer(item.customerId)
}

onMounted(() => {
  fetchOpportunities()
})
</script>

<style scoped>
.top-opportunities {
  margin-bottom: 24px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-header__left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.radar-icon {
  color: #ef4444;
  font-size: 20px;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-dark);
}

.count-tag {
  font-family: var(--font-mono);
}

.loading-state {
  padding: 16px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 32px 16px;
}

.empty-text {
  font-size: 13px;
  color: var(--gray-400);
}

.radar-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
  background: linear-gradient(135deg, rgba(239, 68, 68, 0.08), rgba(249, 115, 22, 0.06));
  border: 1px solid rgba(239, 68, 68, 0.2);
  border-radius: 10px;
}

.banner-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.banner-text {
  font-size: 13px;
  color: var(--gray-700);
  line-height: 1.5;
}

.banner-text strong {
  color: #ef4444;
  font-weight: 700;
}

.cards-container {
  display: flex;
  gap: 16px;
  overflow-x: auto;
  padding-bottom: 8px;
  scrollbar-width: thin;
}

.cards-container::-webkit-scrollbar {
  height: 4px;
}

.cards-container::-webkit-scrollbar-thumb {
  background: var(--gray-300);
  border-radius: 2px;
}

.opportunity-card {
  min-width: 260px;
  max-width: 300px;
  flex-shrink: 0;
  padding: 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 1px solid rgba(239, 68, 68, 0.15);
  background: linear-gradient(135deg, rgba(239, 68, 68, 0.04), rgba(239, 68, 68, 0.01));
}

.opportunity-card:hover {
  transform: translateY(-2px);
  border-color: rgba(239, 68, 68, 0.35);
  box-shadow: 0 8px 24px rgba(239, 68, 68, 0.1);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.customer-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-dark);
}

.prob-tag {
  font-family: var(--font-mono);
  font-weight: 700;
}

.card-insight {
  font-size: 12px;
  color: var(--gray-600);
  line-height: 1.6;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-action {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--gray-400);
}

.action-text {
  font-size: 11px;
}
</style>

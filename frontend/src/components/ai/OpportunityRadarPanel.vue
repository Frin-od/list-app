<template>
  <div class="radar-panel">
    <!-- Loading -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="3" animated />
    </div>

    <template v-else>
      <!-- Closing Probability Gauge -->
      <div class="gauge-card glass-card">
        <div class="gauge-header">
          <span class="gauge-title">成交概率</span>
          <el-tag :type="getProbTagType(radarData.closingProbability)" size="small">
            {{ getProbLabel(radarData.closingProbability) }}
          </el-tag>
        </div>
        <el-progress
          :percentage="radarData.closingProbability || 0"
          :color="getProbColor(radarData.closingProbability)"
          :stroke-width="18"
          :format="(p) => p + '%'"
        />
      </div>

      <!-- Insight Summary -->
      <div v-if="radarData.aiInsightSummary" class="insight-card">
        <div class="card-icon card-icon--blue">
          <el-icon size="20"><DataAnalysis /></el-icon>
        </div>
        <div class="card-body">
          <div class="card-title card-title--blue">AI 洞察摘要</div>
          <div class="card-text">{{ radarData.aiInsightSummary }}</div>
        </div>
      </div>

      <!-- Recommended Product -->
      <div v-if="radarData.recommendedProduct" class="product-card">
        <div class="card-icon card-icon--green">
          <el-icon size="20"><Goods /></el-icon>
        </div>
        <div class="card-body">
          <div class="card-title card-title--green">推荐产品</div>
          <div class="card-text">{{ radarData.recommendedProduct }}</div>
        </div>
      </div>

      <!-- Personalized Reminder -->
      <div v-if="radarData.personalizedReminder" class="reminder-card">
        <div class="card-icon card-icon--orange">
          <el-icon size="20"><Bell /></el-icon>
        </div>
        <div class="card-body">
          <div class="card-title card-title--orange">个性化提醒</div>
          <div class="card-text">{{ radarData.personalizedReminder }}</div>
        </div>
      </div>

      <!-- Meta Info -->
      <div v-if="radarData.lastAiAnalysisTime" class="meta-row">
        <span class="meta-text">
          分析层级: {{ tierLabel(radarData.analysisTier) }} |
          上次分析: {{ formatTime(radarData.lastAiAnalysisTime) }}
        </span>
      </div>
    </template>

    <!-- Action Button -->
    <div class="actions" v-if="!loading">
      <el-button size="small" text @click="runAnalysis" :loading="analyzing">
        <el-icon><Refresh /></el-icon> {{ radarData.lastAiAnalysisTime ? '重新分析' : '开始分析' }}
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { DataAnalysis, Goods, Bell, Refresh } from '@element-plus/icons-vue'
import { getRadarResult, triggerRadarAnalysis } from '@/api/radar'
import { ElMessage } from 'element-plus'

const props = defineProps({
  customerId: {
    type: [Number, String],
    required: true
  }
})

const loading = ref(false)
const analyzing = ref(false)
const radarData = ref({})

const fetchResult = async () => {
  try {
    const result = await getRadarResult(Number(props.customerId))
    radarData.value = result || {}
  } catch (e) {
    console.error('获取雷达数据失败:', e)
  }
}

const runAnalysis = async () => {
  analyzing.value = true
  try {
    const result = await triggerRadarAnalysis(Number(props.customerId))
    radarData.value = result || {}
    ElMessage.success('AI 分析完成')
  } catch (e) {
    ElMessage.error('分析失败: ' + (e.message || '未知错误'))
  } finally {
    analyzing.value = false
  }
}

const getProbColor = (p) => {
  if (p >= 70) return '#22c55e'
  if (p >= 40) return '#f59e0b'
  return '#ef4444'
}

const getProbTagType = (p) => {
  if (p >= 70) return 'success'
  if (p >= 40) return 'warning'
  return 'danger'
}

const getProbLabel = (p) => {
  if (p >= 70) return '高概率'
  if (p >= 40) return '中等'
  return '低概率'
}

const tierLabel = (tier) => {
  if (tier === 1) return '深度'
  if (tier === 2) return '标准'
  if (tier === 3) return '轻量'
  return '未分析'
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const d = new Date(timeStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

onMounted(() => {
  loading.value = true
  fetchResult().finally(() => { loading.value = false })
})
</script>

<style scoped>
.radar-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.loading-state {
  padding: 16px;
}

.gauge-card {
  padding: 16px;
}

.gauge-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.gauge-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-dark);
}

.insight-card,
.product-card,
.reminder-card {
  display: flex;
  gap: 12px;
  padding: 16px;
  border-radius: 8px;
}

.insight-card {
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1), rgba(118, 75, 162, 0.05));
  border: 1px solid rgba(102, 126, 234, 0.3);
}

.product-card {
  background: linear-gradient(135deg, rgba(34, 197, 94, 0.1), rgba(34, 197, 94, 0.05));
  border: 1px solid rgba(34, 197, 94, 0.3);
}

.reminder-card {
  background: linear-gradient(135deg, rgba(245, 158, 11, 0.1), rgba(245, 158, 11, 0.05));
  border: 1px solid rgba(245, 158, 11, 0.3);
}

.card-icon {
  flex-shrink: 0;
  margin-top: 2px;
}

.card-icon--blue { color: #667eea; }
.card-icon--green { color: #22c55e; }
.card-icon--orange { color: #f59e0b; }

.card-body {
  flex: 1;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 4px;
}

.card-title--blue { color: #667eea; }
.card-title--green { color: #16a34a; }
.card-title--orange { color: #d97706; }

.card-text {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  white-space: pre-wrap;
}

.meta-row {
  text-align: right;
}

.meta-text {
  font-size: 12px;
  color: var(--gray-400);
}

.actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
}
</style>

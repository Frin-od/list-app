<template>
  <div class="insight-panel">
    <!-- Loading -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="2" animated />
    </div>

    <!-- Churn Risk Warning -->
    <div v-if="churnRisk" class="risk-banner">
      <div class="risk-icon">
        <el-icon size="24"><WarningFilled /></el-icon>
      </div>
      <div class="risk-content">
        <div class="risk-title">流失风险预警</div>
        <div class="risk-text">{{ churnRisk }}</div>
      </div>
    </div>

    <!-- NBA Suggestion -->
    <div v-if="nbaSuggestion" class="nba-card">
      <div class="nba-icon">
        <el-icon size="24"><Opportunity /></el-icon>
      </div>
      <div class="nba-content">
        <div class="nba-title">最佳行动建议</div>
        <div class="nba-text">{{ nbaSuggestion }}</div>
      </div>
    </div>

    <!-- Refresh Button -->
    <div class="actions" v-if="!loading">
      <el-button size="small" text @click="fetchInsights" :loading="refreshing">
        <el-icon><Refresh /></el-icon> 刷新洞察
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { WarningFilled, Opportunity, Refresh } from '@element-plus/icons-vue'
import { getNextBestAction } from '@/api/ai'

const props = defineProps({
  customerId: {
    type: [Number, String],
    required: true
  },
  intimacyScore: {
    type: Number,
    default: null
  },
  lastContactTime: {
    type: String,
    default: null
  }
})

const loading = ref(false)
const refreshing = ref(false)
const churnRisk = ref('')
const nbaSuggestion = ref('')

const fetchInsights = async () => {
  refreshing.value = true
  try {
    const result = await getNextBestAction(Number(props.customerId))
    nbaSuggestion.value = result.suggestion

    // 简单判断是否有流失风险（基于亲密度和最后联系时间）
    if (props.intimacyScore !== null && props.intimacyScore < 30) {
      churnRisk.value = `该客户亲密度评分较低（${props.intimacyScore}分），存在流失风险。建议尽快安排回访。`
    } else if (props.lastContactTime) {
      const daysSinceContact = Math.floor((Date.now() - new Date(props.lastContactTime).getTime()) / (1000 * 60 * 60 * 24))
      if (daysSinceContact > 30) {
        churnRisk.value = `该客户已 ${daysSinceContact} 天未联系，建议尽快安排回访维护关系。`
      }
    }
  } catch (e) {
    console.error('获取洞察失败:', e)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

onMounted(() => {
  loading.value = true
  fetchInsights()
})
</script>

<style scoped>
.insight-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.loading-state {
  padding: 16px;
}

.risk-banner {
  display: flex;
  gap: 12px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(239, 68, 68, 0.1), rgba(239, 68, 68, 0.05));
  border: 1px solid rgba(239, 68, 68, 0.3);
  border-radius: 8px;
}

.risk-icon {
  flex-shrink: 0;
  color: #ef4444;
}

.risk-content {
  flex: 1;
}

.risk-title {
  font-size: 14px;
  font-weight: 600;
  color: #ef4444;
  margin-bottom: 4px;
}

.risk-text {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.nba-card {
  display: flex;
  gap: 12px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.1), rgba(118, 75, 162, 0.05));
  border: 1px solid rgba(102, 126, 234, 0.3);
  border-radius: 8px;
}

.nba-icon {
  flex-shrink: 0;
  color: #667eea;
}

.nba-content {
  flex: 1;
}

.nba-title {
  font-size: 14px;
  font-weight: 600;
  color: #667eea;
  margin-bottom: 4px;
}

.nba-text {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  white-space: pre-wrap;
}

.actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
}
</style>

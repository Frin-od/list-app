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
        <div class="nba-text markdown-body" v-html="renderedNba" />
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
import { ref, computed, onMounted } from 'vue'
import { WarningFilled, Opportunity, Refresh } from '@element-plus/icons-vue'
import { getNextBestAction } from '@/api/ai'
import { marked } from 'marked'

// 配置 marked：净化输出，只允许安全的 HTML 标签
marked.setOptions({
  breaks: true,        // 单个换行符转为 <br>
  gfm: true            // GitHub Flavored Markdown（表格、任务列表等）
})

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

const renderedNba = computed(() => {
  if (!nbaSuggestion.value) return ''
  // 如果内容已是 HTML 格式，直接返回
  if (/<[a-z][\s\S]*>/i.test(nbaSuggestion.value)) {
    return nbaSuggestion.value
  }
  return marked(nbaSuggestion.value)
})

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
    nbaSuggestion.value = 'AI 洞察加载失败，请稍后点击"刷新洞察"重试'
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
  line-height: 1.65;
}

/* Markdown 渲染内容样式 */
.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  font-size: 14px;
  font-weight: 700;
  color: #667eea;
  margin: 12px 0 6px;
}

.markdown-body :deep(h3) {
  font-size: 13px;
}

.markdown-body :deep(p) {
  margin: 6px 0;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 20px;
  margin: 6px 0;
}

.markdown-body :deep(li) {
  margin: 3px 0;
}

.markdown-body :deep(strong) {
  color: #303133;
  font-weight: 600;
}

.markdown-body :deep(code) {
  background: rgba(102, 126, 234, 0.08);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 12px;
  font-family: var(--font-mono);
}

.markdown-body :deep(blockquote) {
  border-left: 3px solid #667eea;
  padding-left: 12px;
  margin: 8px 0;
  color: #909399;
}

.markdown-body :deep(hr) {
  border: none;
  border-top: 1px solid rgba(102, 126, 234, 0.2);
  margin: 12px 0;
}

.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 8px 0;
  font-size: 12px;
}

.markdown-body :deep(th),
.markdown-body :deep(td) {
  border: 1px solid rgba(102, 126, 234, 0.2);
  padding: 6px 10px;
  text-align: left;
}

.markdown-body :deep(th) {
  background: rgba(102, 126, 234, 0.08);
  font-weight: 600;
}

.actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
}
</style>

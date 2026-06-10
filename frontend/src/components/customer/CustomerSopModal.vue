<template>
  <el-dialog
    v-model="visible"
    title="SOP 运营建议"
    width="640px"
    class="glass-dialog"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <!-- Loading -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <template v-else-if="suggestion">
      <!-- 顶部阶段徽章 -->
      <div class="sop-header">
        <div class="stage-badge" :class="`stage-badge--${stageVariant}`">
          <el-icon size="16"><component :is="stageIcon" /></el-icon>
          <span class="stage-label">{{ suggestion.stageLabel }}</span>
          <span v-if="suggestion.intimacyScore != null" class="intimacy">
            亲密分 {{ suggestion.intimacyScore }}
          </span>
        </div>
        <p class="stage-desc">{{ suggestion.stageDescription }}</p>
      </div>

      <!-- 关键指标 -->
      <div class="metrics-grid">
        <div class="metric">
          <div class="metric-label">最近联系</div>
          <div class="metric-value">{{ formatDays(suggestion.metrics.daysSinceLastContact) }}</div>
        </div>
        <div class="metric">
          <div class="metric-label">累计成交</div>
          <div class="metric-value">¥{{ formatMoney(suggestion.metrics.dealAmount) }}</div>
        </div>
        <div class="metric">
          <div class="metric-label">复购次数</div>
          <div class="metric-value">{{ suggestion.metrics.rebuyCount || 0 }} 次</div>
        </div>
        <div class="metric">
          <div class="metric-label">近 30 天聊天</div>
          <div class="metric-value">{{ suggestion.metrics.recentMessageCount30d || 0 }} 条</div>
        </div>
      </div>

      <!-- 步骤清单 -->
      <div class="steps-section">
        <h4 class="section-title">建议动作清单（{{ suggestion.steps?.length || 0 }} 步）</h4>
        <div
          v-for="step in suggestion.steps"
          :key="step.order"
          class="sop-step"
          :class="`sop-step--${step.priority.toLowerCase()}`"
        >
          <div class="step-num">{{ step.order }}</div>
          <div class="step-body">
            <div class="step-header">
              <span class="step-title">{{ step.title }}</span>
              <el-tag :type="priorityTagType(step.priority)" size="small" effect="plain">
                {{ step.priorityLabel }}
              </el-tag>
              <el-tag size="small" effect="plain" class="action-type-tag">
                {{ step.actionTypeLabel }}
              </el-tag>
            </div>
            <p class="step-desc">{{ step.description }}</p>
            <div class="step-meta">
              建议在 {{ step.dueDays === 0 ? '今天' : (step.dueDays + ' 天内') }} 完成
            </div>
          </div>
        </div>
      </div>

      <!-- AI 智能建议 -->
      <div v-if="suggestion.aiSummary" class="ai-summary glass-card">
        <div class="ai-header">
          <el-icon size="18" color="#9333ea"><MagicStick /></el-icon>
          <span class="ai-title">AI 智能建议</span>
          <el-tag v-if="suggestion.aiCalled" size="small" type="success" effect="plain">已调用</el-tag>
          <el-tag v-else size="small" type="info" effect="plain">缓存</el-tag>
        </div>
        <div class="ai-content">{{ suggestion.aiSummary }}</div>
      </div>
      <div v-else class="ai-empty">
        <el-icon size="14"><InfoFilled /></el-icon>
        <span>本次未触发 AI 复核（已根据本地数据给出建议）</span>
      </div>
    </template>

    <template #footer>
      <el-button @click="handleClose" class="btn-default">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  InfoFilled,
  MagicStick,
  Connection,
  Star,
  User,
  Sunny,
  Moon,
  Bell
} from '@element-plus/icons-vue'
import { getCustomerSop } from '@/api/sop'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  customerId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const loading = ref(false)
const suggestion = ref(null)

const STAGE_ICONS = {
  NEW_CUSTOMER: User,
  ENGAGED: Connection,
  LOYAL_CUSTOMER: Star,
  DORMANT: Moon,
  PROSPECT: Sunny,
  VIP: Star
}

const STAGE_VARIANT = {
  NEW_CUSTOMER: 'mint',
  ENGAGED: 'blue',
  LOYAL_CUSTOMER: 'oak',
  DORMANT: 'gray',
  PROSPECT: 'sage',
  VIP: 'warning'
}

const stageIcon = computed(() => STAGE_ICONS[suggestion.value?.stage] || User)
const stageVariant = computed(() => STAGE_VARIANT[suggestion.value?.stage] || 'gray')

const priorityTagType = (priority) => {
  if (priority === 'HIGH') return 'danger'
  if (priority === 'MEDIUM') return 'warning'
  return 'info'
}

const formatDays = (val) => {
  if (val == null) return '无记录'
  if (val === 0) return '今天'
  return `${val} 天前`
}

const formatMoney = (val) => {
  if (val == null) return '0.00'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const loadSop = async () => {
  if (!props.customerId) return
  loading.value = true
  suggestion.value = null
  try {
    const data = await getCustomerSop(props.customerId)
    suggestion.value = data
  } catch (e) {
    ElMessage.error('获取 SOP 建议失败: ' + (e?.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) loadSop()
  }
)

const handleClose = () => {
  visible.value = false
}
</script>

<style scoped>
.loading-state {
  padding: 16px;
}

.sop-header {
  margin-bottom: 18px;
}

.stage-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
}

.stage-badge--mint   { background: var(--pastel-mint);   color: var(--lab-success, #67c23a); }
.stage-badge--blue   { background: var(--pastel-blue);   color: var(--theme-primary, #2563eb); }
.stage-badge--oak    { background: var(--pastel-peach);  color: var(--scandi-wood, #8B7355); }
.stage-badge--gray   { background: rgba(0, 0, 0, 0.04);  color: var(--gray-500, #909399); }
.stage-badge--sage   { background: rgba(168, 198, 159, 0.18); color: #5A8C5A; }
.stage-badge--warning{ background: rgba(249, 115, 22, 0.12); color: #f59e0b; }

.stage-label { color: inherit; }
.stage-badge .intimacy {
  margin-left: 8px;
  padding-left: 10px;
  border-left: 1px solid currentColor;
  opacity: 0.75;
  font-weight: 500;
  font-size: 12px;
}

.stage-desc {
  margin: 10px 0 0 0;
  color: var(--scandi-text-secondary);
  font-size: 13px;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 22px;
}

.metric {
  background: var(--scandi-card);
  border: 1px solid var(--scandi-border);
  border-radius: 12px;
  padding: 10px 12px;
  text-align: center;
}

.metric-label {
  font-size: 11px;
  color: var(--scandi-text-muted);
  margin-bottom: 4px;
}

.metric-value {
  font-size: 15px;
  font-weight: 700;
  color: var(--scandi-text);
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
}

.steps-section {
  margin-bottom: 18px;
}

.section-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--scandi-text-secondary);
  margin: 0 0 10px 0;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.sop-step {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  background: var(--scandi-card);
  border: 1px solid var(--scandi-border);
  border-radius: 12px;
  margin-bottom: 8px;
  transition: all 0.18s ease;
}

.sop-step:hover {
  border-color: var(--scandi-wood);
  transform: translateX(2px);
}

.sop-step--high {
  border-left: 3px solid #ef4444;
}
.sop-step--medium {
  border-left: 3px solid #f59e0b;
}
.sop-step--low {
  border-left: 3px solid #cbd5e1;
}

.step-num {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  background: var(--scandi-wood);
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 13px;
}

.step-body { flex: 1; min-width: 0; }

.step-header {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}

.step-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--scandi-text);
  margin-right: 4px;
}

.action-type-tag {
  background: var(--scandi-wood-light) !important;
  color: var(--scandi-wood) !important;
  border-color: var(--scandi-wood-border) !important;
}

.step-desc {
  margin: 4px 0 6px 0;
  font-size: 12.5px;
  color: var(--scandi-text-secondary);
  line-height: 1.55;
}

.step-meta {
  font-size: 11px;
  color: var(--scandi-text-muted);
  font-family: var(--font-mono);
}

.ai-summary {
  margin-top: 4px;
  padding: 12px 14px;
  background: rgba(147, 51, 234, 0.05);
  border: 1px solid rgba(147, 51, 234, 0.18);
  border-radius: 12px;
}

.ai-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.ai-title {
  font-size: 13px;
  font-weight: 700;
  color: #9333ea;
  flex: 1;
}

.ai-content {
  font-size: 13px;
  color: var(--scandi-text);
  line-height: 1.65;
  white-space: pre-wrap;
}

.ai-empty {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--scandi-text-muted);
  padding: 10px 12px;
  background: rgba(0, 0, 0, 0.02);
  border-radius: 10px;
}
</style>

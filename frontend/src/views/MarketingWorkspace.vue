<template>
  <div class="marketing-workspace">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// MARKETING</span>
        <h1>批量营销<span class="gradient-text">工作台</span></h1>
      </div>
    </div>

    <div class="workspace-layout">
      <!-- Left: Customer Selection -->
      <div class="panel glass-card">
        <div class="panel-header">
          <h3>选择目标客户</h3>
          <el-button size="small" @click="selectAll">全选</el-button>
        </div>
        <el-input
          v-model="searchKeyword"
          placeholder="搜索客户..."
          clearable
          class="search-input"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="customer-list">
          <el-checkbox
            v-for="customer in filteredCustomers"
            :key="customer.id"
            v-model="customer.selected"
            class="customer-item"
          >
            <span class="customer-name">{{ customer.name || '未命名' }}</span>
            <span class="customer-phone">{{ customer.phone }}</span>
          </el-checkbox>
          <el-empty v-if="filteredCustomers.length === 0" description="暂无客户" :image-size="60" />
        </div>
        <div class="selected-count">
          已选择 <strong>{{ selectedCount }}</strong> 位客户
        </div>
      </div>

      <!-- Right: Marketing Operations -->
      <div class="panel glass-card">
        <h3>营销内容</h3>

        <!-- Message Input -->
        <el-input
          v-model="messageContent"
          type="textarea"
          :rows="6"
          placeholder="请输入营销话术..."
          maxlength="500"
          show-word-limit
        />

        <!-- Action Buttons -->
        <div class="action-buttons">
          <el-button
            type="warning"
            :disabled="!canExecute"
            :loading="predicting"
            @click="handlePredict"
          >
            <el-icon><DataAnalysis /></el-icon> 推演预测
          </el-button>
          <el-button
            type="primary"
            :disabled="!canExecute"
            @click="handleExecute"
          >
            <el-icon><Promotion /></el-icon> 开始群发
          </el-button>
        </div>

        <!-- Prediction Result -->
        <div v-if="prediction" class="prediction-result glass-card">
          <h4>推演结果</h4>
          <div class="prediction-grid">
            <div class="prediction-item">
              <div class="prediction-label">预计打开率</div>
              <el-progress
                :percentage="prediction.predictedOpenRate"
                :stroke-width="20"
                :format="(p) => p + '%'"
                status="success"
              />
            </div>
            <div class="prediction-item">
              <div class="prediction-label">预计转化率</div>
              <el-progress
                :percentage="prediction.predictedConvertRate"
                :stroke-width="20"
                :format="(p) => p + '%'"
                status="warning"
              />
            </div>
          </div>
          <div class="prediction-stats">
            <span>预计打开: {{ prediction.predictedOpenCount }} 人</span>
            <span>预计转化: {{ prediction.predictedConvertCount }} 人</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Progress Dialog -->
    <el-dialog
      v-model="progressDialogVisible"
      title="群发任务进度"
      width="450px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="taskStatus === 'FINISHED'"
      class="glass-dialog"
    >
      <div class="progress-content">
        <el-progress
          :percentage="taskProgress"
          :stroke-width="24"
          :status="taskStatus === 'FINISHED' ? 'success' : undefined"
        />
        <p class="progress-message">{{ taskMessage }}</p>
        <div class="progress-stats" v-if="taskData">
          <span>成功: {{ taskData.successCount }}</span>
          <span>失败: {{ taskData.failCount }}</span>
          <span>总计: {{ taskData.totalCount }}</span>
        </div>
      </div>
      <template #footer v-if="taskStatus === 'FINISHED'">
        <el-button type="primary" @click="progressDialogVisible = false">完成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, DataAnalysis, Promotion } from '@element-plus/icons-vue'
import { getCustomerList } from '@/api/customer'
import { predictConversion, executeMarketing, getTaskProgress } from '@/api/marketing'

const customers = ref([])
const searchKeyword = ref('')
const messageContent = ref('')
const selectedCount = ref(0)
const predicting = ref(false)
const prediction = ref(null)

// Progress
const progressDialogVisible = ref(false)
const taskProgress = ref(0)
const taskMessage = ref('')
const taskStatus = ref('')
const taskData = ref(null)
let pollTimer = null

const filteredCustomers = computed(() => {
  if (!searchKeyword.value) return customers.value
  const kw = searchKeyword.value.toLowerCase()
  return customers.value.filter(c =>
    (c.name && c.name.toLowerCase().includes(kw)) ||
    (c.phone && c.phone.includes(kw))
  )
})

const canExecute = computed(() => {
  return selectedCount.value > 0 && messageContent.value.trim().length > 0
})

const fetchCustomers = async () => {
  try {
    const data = await getCustomerList()
    customers.value = data.map(c => ({ ...c, selected: false }))
  } catch (e) {
    console.error('获取客户列表失败:', e)
  }
}

const selectAll = () => {
  const allSelected = filteredCustomers.value.every(c => c.selected)
  filteredCustomers.value.forEach(c => c.selected = !allSelected)
  updateSelectedCount()
}

const updateSelectedCount = () => {
  selectedCount.value = customers.value.filter(c => c.selected).length
}

const getSelectedIds = () => {
  return customers.value.filter(c => c.selected).map(c => c.id)
}

const handlePredict = async () => {
  predicting.value = true
  prediction.value = null
  try {
    const result = await predictConversion({
      targetCustomerIds: getSelectedIds(),
      messageContent: messageContent.value
    })
    prediction.value = result
  } catch (e) {
    ElMessage.error('推演失败: ' + (e.message || '未知错误'))
  } finally {
    predicting.value = false
  }
}

const handleExecute = async () => {
  try {
    const result = await executeMarketing({
      targetCustomerIds: getSelectedIds(),
      messageContent: messageContent.value
    })

    // Show progress dialog
    progressDialogVisible.value = true
    taskProgress.value = 0
    taskMessage.value = '任务已提交，正在准备发送...'
    taskStatus.value = 'RUNNING'
    taskData.value = null

    // Start polling
    startPolling(result.taskId)
  } catch (e) {
    ElMessage.error('提交任务失败: ' + (e.message || '未知错误'))
  }
}

const startPolling = (taskId) => {
  if (pollTimer) clearInterval(pollTimer)

  pollTimer = setInterval(async () => {
    try {
      const progress = await getTaskProgress(taskId)
      taskProgress.value = progress.progress || 0
      taskMessage.value = progress.message || ''
      taskStatus.value = progress.status
      taskData.value = progress

      if (progress.status === 'FINISHED' || progress.status === 'NOT_FOUND') {
        clearInterval(pollTimer)
        pollTimer = null
        if (progress.status === 'FINISHED') {
          ElMessage.success('群发任务完成')
        }
      }
    } catch (e) {
      console.error('获取进度失败:', e)
    }
  }, 500)
}

// Watch checkbox changes
const watchSelection = () => {
  setInterval(updateSelectedCount, 200)
}

onMounted(() => {
  fetchCustomers()
  watchSelection()
})
</script>

<style scoped>
.marketing-workspace {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-header__title .serial-number {
  font-size: 11px;
  color: var(--gray-400);
  display: block;
  margin-bottom: 4px;
}

.page-header__title h1 {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: -0.025em;
  color: var(--color-dark);
}

.gradient-text {
  background: var(--theme-gradient);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.workspace-layout {
  display: grid;
  grid-template-columns: 350px 1fr;
  gap: 20px;
}

@media (max-width: 768px) {
  .workspace-layout {
    grid-template-columns: 1fr;
  }
}

.panel {
  padding: 20px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.panel-header h3,
.panel h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-dark);
  margin: 0 0 16px 0;
}

.panel-header h3 {
  margin: 0;
}

.search-input {
  margin-bottom: 12px;
}

.customer-list {
  max-height: 400px;
  overflow-y: auto;
  padding: 8px 0;
}

.customer-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background 0.2s;
}

.customer-item:hover {
  background: var(--gray-50);
}

.customer-name {
  font-weight: 500;
  margin-right: 8px;
}

.customer-phone {
  font-size: 12px;
  color: var(--gray-500);
}

.selected-count {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--gray-100);
  font-size: 13px;
  color: var(--gray-600);
}

.action-buttons {
  display: flex;
  gap: 12px;
  margin: 20px 0;
}

.prediction-result {
  margin-top: 20px;
  padding: 16px;
  background: rgba(255, 255, 255, 0.6);
}

.prediction-result h4 {
  font-size: 14px;
  font-weight: 600;
  margin: 0 0 16px 0;
  color: var(--color-dark);
}

.prediction-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.prediction-label {
  font-size: 13px;
  color: var(--gray-600);
  margin-bottom: 8px;
}

.prediction-stats {
  display: flex;
  justify-content: space-around;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--gray-100);
  font-size: 13px;
  color: var(--gray-600);
}

.progress-content {
  text-align: center;
  padding: 20px 0;
}

.progress-message {
  margin-top: 16px;
  font-size: 14px;
  color: var(--gray-600);
}

.progress-stats {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 16px;
  font-size: 13px;
  color: var(--gray-500);
}

/* Glass Card */
.glass-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

/* Glass Dialog */
.glass-dialog :deep(.el-dialog) {
  border-radius: 16px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
}
</style>

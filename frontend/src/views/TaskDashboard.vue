<template>
  <div class="task-dashboard">
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// FOLLOW-UP</span>
        <h1>智能<span class="gradient-text">跟进任务</span></h1>
      </div>
    </div>

    <div class="action-bar glass-card">
      <el-button type="primary" @click="handleGenerate" :loading="generating">
        <el-icon><Refresh /></el-icon>
        手动生成任务
      </el-button>
      <span class="generated-count" v-if="generatedCount !== null">
        本次生成了 <strong>{{ generatedCount }}</strong> 条任务
      </span>
    </div>

    <div class="task-panel glass-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="task-tabs">
        <el-tab-pane label="全部" name="" />
        <el-tab-pane name="PENDING">
          <template #label>
            <span>待办 <el-badge :value="statusCounts.PENDING" :hidden="!statusCounts.PENDING" /></span>
          </template>
        </el-tab-pane>
        <el-tab-pane name="OVERDUE">
          <template #label>
            <span class="tab-overdue">逾期 <el-badge :value="statusCounts.OVERDUE" :hidden="!statusCounts.OVERDUE" /></span>
          </template>
        </el-tab-pane>
        <el-tab-pane label="已完成" name="DONE" />
      </el-tabs>

      <el-table
        ref="tableRef"
        :data="displayList"
        v-loading="loading"
        :row-class-name="tableRowClassName"
        @row-click="handleRowClick"
        style="width: 100%"
      >
        <el-table-column label="客户名称" min-width="120" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="customer-name-cell">{{ row.customerName || '未知客户' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="任务类型" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag
              :type="taskTypeTag(row.taskType)"
              size="small"
              effect="light"
            >
              {{ taskTypeLabel(row.taskType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="触发时间" min-width="140" align="center">
          <template #default="{ row }">
            <span class="time-cell">{{ formatTime(row.triggerTime) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <span class="status-cell" :class="'status--' + (row.status || '').toLowerCase()">
              {{ statusLabel(row.status) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING' || row.status === 'OVERDUE'"
              type="success"
              size="small"
              link
              @click.stop="handleMarkDone(row)"
            >
              标记完成
            </el-button>
            <span v-else class="done-text">-</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="displayList.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无跟进任务">
          <el-button type="primary" @click="handleGenerate" :loading="generating">
            点击生成任务
          </el-button>
        </el-empty>
      </div>
    </div>

    <el-dialog v-model="detailVisible" title="任务详情" width="480px" class="glass-dialog">
      <div v-if="detailTask" class="task-detail">
        <div class="detail-row">
          <span class="detail-label">客户名称</span>
          <span class="detail-value">{{ detailTask.customerName || '未知' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">联系电话</span>
          <span class="detail-value">{{ detailTask.customerPhone || '无' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">任务类型</span>
          <span class="detail-value">{{ taskTypeLabel(detailTask.taskType) }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">触发时间</span>
          <span class="detail-value">{{ formatTime(detailTask.triggerTime) }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">最近联系</span>
          <span class="detail-value">{{ formatTime(detailTask.customerLastContactTime) || '从未联系' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">亲密度评分</span>
          <span class="detail-value">
            <el-progress
              :percentage="detailTask.customerIntimacyScore || 0"
              :stroke-width="8"
              :color="intimacyColor(detailTask.customerIntimacyScore)"
              style="width: 160px"
            />
            <span style="margin-left: 8px;">{{ detailTask.customerIntimacyScore ?? '-' }}</span>
          </span>
        </div>
        <div class="detail-row">
          <span class="detail-label">当前状态</span>
          <span class="status-cell" :class="'status--' + (detailTask.status || '').toLowerCase()">
            {{ statusLabel(detailTask.status) }}
          </span>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <!-- MESSAGE 任务：显示"生成消息"按钮 -->
        <el-button
          v-if="detailTask && detailTask.status === 'PENDING' && detailTaskActionType === 'MESSAGE'"
          type="success"
          @click="handleOpenSendDialog(detailTask)"
        >
          生成消息
        </el-button>
        <!-- 非 MESSAGE 任务：显示"标记完成（XXX）"按钮 -->
        <el-button
          v-if="detailTask && detailTask.status === 'PENDING' && detailTaskActionType && detailTaskActionType !== 'MESSAGE'"
          type="primary"
          @click="handleOpenActionDialog(detailTask)"
        >
          标记完成（{{ detailTaskActionTypeLabel }}）
        </el-button>
        <!-- 兜底 -->
        <el-button
          v-if="detailTask && (detailTask.status === 'PENDING' || detailTask.status === 'OVERDUE') && !detailTaskActionType"
          type="primary"
          @click="handleMarkDone(detailTask); detailVisible = false"
        >
          标记完成
        </el-button>
      </template>
    </el-dialog>

    <!-- SOP 节点执行弹窗（同时处理 MESSAGE 与 非 MESSAGE） -->
    <SopMessageDialog
      :visible="sopDialogVisible"
      :preview="sopPreview"
      @sent="handleSopSent"
      @cancel="sopDialogVisible = false"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { generateTasks, getTaskList, getTaskDetail, markTaskDone, getSopPreview } from '@/api/task'
import SopMessageDialog from '@/components/sop/SopMessageDialog.vue'

const loading = ref(false)
const generating = ref(false)
const activeTab = ref('')
const taskList = ref([])
const generatedCount = ref(null)
const detailVisible = ref(false)
const detailTask = ref(null)
const detailTaskActionType = ref(null)        // 当前详情任务的 actionType (用于决定按钮)
const detailTaskActionTypeLabel = ref('')     // 当前详情任务的 actionType 中文标签
const tableRef = ref(null)

// SOP 节点执行弹窗
const sopDialogVisible = ref(false)
const sopPreview = ref(null)

const statusCounts = computed(() => {
  const counts = { PENDING: 0, OVERDUE: 0, DONE: 0 }
  for (const t of taskList.value) {
    if (counts[t.status] !== undefined) counts[t.status]++
  }
  return counts
})

const displayList = computed(() => {
  if (!activeTab.value) return taskList.value
  return taskList.value.filter(t => t.status === activeTab.value)
})

const fetchTasks = async () => {
  loading.value = true
  try {
    const data = await getTaskList(activeTab.value || undefined)
    taskList.value = data || []
  } catch (error) {
    console.error('获取任务列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleGenerate = async () => {
  generating.value = true
  generatedCount.value = null
  try {
    const count = await generateTasks()
    generatedCount.value = count
    ElMessage.success(`任务生成完成，共 ${count} 条`)
    await fetchTasks()
  } catch (error) {
    ElMessage.error('任务生成失败')
  } finally {
    generating.value = false
  }
}

const handleTabChange = () => {
  fetchTasks()
}

const handleMarkDone = async (row) => {
  try {
    await markTaskDone(row.id)
    ElMessage.success('任务已标记完成')
    await fetchTasks()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const handleRowClick = async (row) => {
  // 重置 actionType 状态（避免上一条任务的缓存）
  detailTaskActionType.value = null
  detailTaskActionTypeLabel.value = ''
  try {
    detailTask.value = await getTaskDetail(row.id)
    detailVisible.value = true
  } catch (error) {
    detailTask.value = row
    detailVisible.value = true
  }
  // 异步拉取 preview 拿 actionType（决定按钮显示）
  if (detailTask.value && detailTask.value.status === 'PENDING') {
    try {
      const preview = await getSopPreview(row.id)
      detailTaskActionType.value = preview.actionType
      detailTaskActionTypeLabel.value = preview.actionTypeLabel || preview.actionType
    } catch (error) {
      // preview 拉取失败 → 按钮不显示（兜底）
    }
  }
}

const handleOpenSendDialog = async (task) => {
  // 关闭详情弹窗后再开 SOP 弹窗（避免 dialog 嵌套）
  detailVisible.value = false
  try {
    const preview = await getSopPreview(task.id)
    sopPreview.value = preview
    sopDialogVisible.value = true
  } catch (error) {
    const msg = error?.message || '未知错误'
    ElMessage.error('获取 SOP 预览失败: ' + msg)
  }
}

const handleOpenActionDialog = async (task) => {
  // 非 MESSAGE 任务：弹同样的 SopMessageDialog（但走非消息分支）
  detailVisible.value = false
  try {
    const preview = await getSopPreview(task.id)
    sopPreview.value = preview
    sopDialogVisible.value = true
  } catch (error) {
    const msg = error?.message || '未知错误'
    ElMessage.error('获取 SOP 预览失败: ' + msg)
  }
}

const handleSopSent = async (exec) => {
  sopDialogVisible.value = false
  sopPreview.value = null
  // 清空 actionType 状态，避免下次进详情还残留
  detailTaskActionType.value = null
  detailTaskActionTypeLabel.value = ''
  await fetchTasks()
  // 引导下一步：让用户去核验
  if (exec.wecomMsgid) {
    ElMessage({
      type: 'success',
      message: `已记录 SOP 执行 (msgid: ${exec.wecomMsgid})，稍后可在已完成 tab 核验`,
      duration: 5000
    })
  } else {
    ElMessage.success('已标记完成')
  }
}

const taskTypeLabel = (type) => {
  if (!type) return '-'
  // 新格式: SOP_STAGE:步骤标题 (如 "ENGAGED:发送首条关怀消息")，去掉阶段前缀
  const colonIdx = type.indexOf(':')
  if (colonIdx > 0 && colonIdx < type.length - 1) {
    return type.substring(colonIdx + 1)
  }
  // 兼容老格式
  const legacy = { FIRST_CONTACT: '首次联系', INTERVAL: '定期跟进', LOW_INTIMACY: '低亲密度' }
  return legacy[type] || type
}

const taskTypeTag = (type) => {
  if (!type) return 'info'
  // 按阶段前缀动态着色
  if (type.startsWith('VIP')) return 'danger'
  if (type.startsWith('LOYAL_CUSTOMER')) return 'warning'
  if (type.startsWith('DORMANT')) return 'info'
  if (type.startsWith('PROSPECT')) return 'primary'
  if (type.startsWith('ENGAGED')) return 'success'
  if (type.startsWith('NEW_CUSTOMER')) return 'primary'
  // 兼容老格式
  const legacy = { FIRST_CONTACT: 'primary', INTERVAL: 'warning', LOW_INTIMACY: 'danger' }
  return legacy[type] || 'info'
}

const statusLabel = (status) => {
  const map = { PENDING: '待办', OVERDUE: '逾期', DONE: '已完成' }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return ''
  const d = new Date(time)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const intimacyColor = (score) => {
  if (!score && score !== 0) return '#909399'
  if (score >= 70) return '#67c23a'
  if (score >= 30) return '#e6a23c'
  return '#f56c6c'
}

const tableRowClassName = ({ row }) => {
  if (row.status === 'OVERDUE') return 'row-overdue'
  return ''
}

let resizeTimer = null
const handleResize = () => {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    nextTick(() => {
      tableRef.value?.doLayout()
    })
  }, 100)
}

onMounted(() => {
  fetchTasks()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  clearTimeout(resizeTimer)
})
</script>

<style scoped>
.task-dashboard {
  max-width: 1200px;
  width: 100%;
  min-width: 0;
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

.action-bar {
  padding: 16px 20px;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
}

.generated-count {
  font-size: 13px;
  color: var(--gray-500);
}

.generated-count strong {
  color: var(--theme-primary);
  font-weight: 700;
}

.task-panel {
  padding: 0;
  min-width: 0;
  overflow-x: auto;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
}

/* 强制 el-table 宽度动态跟随容器收缩 */
.task-panel :deep(.el-table) {
  table-layout: auto !important;
}

.task-panel :deep(.el-table__body-wrapper) {
  width: 100% !important;
}

.task-panel :deep(.el-table__header-wrapper) {
  width: 100% !important;
}

.task-tabs {
  padding: 8px 16px 0;
}

.task-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.task-tabs :deep(.el-tabs__item) {
  white-space: nowrap;
}

.tab-overdue {
  color: #f56c6c;
}

.customer-name-cell {
  font-weight: 600;
  color: var(--color-dark);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: block;
}

.time-cell {
  font-size: 13px;
  color: var(--gray-600);
}

.status-cell {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: var(--radius-full);
  white-space: nowrap;
  word-break: keep-all;
}

.task-panel :deep(.el-button--link),
.task-panel :deep(.el-button--link) .el-button__text {
  white-space: nowrap;
  word-break: keep-all;
}

.status--pending {
  background: rgba(64, 158, 255, 0.1);
  color: #409eff;
}

.status--overdue {
  background: rgba(245, 108, 108, 0.1);
  color: #f56c6c;
}

.status--done {
  background: rgba(144, 147, 153, 0.1);
  color: #909399;
}

.done-text {
  color: var(--gray-400);
}

/* Overdue row highlight */
:deep(.row-overdue) {
  position: relative;
}

:deep(.row-overdue td:first-child::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 60%;
  border-radius: 0 3px 3px 0;
  background: #f56c6c;
}

:deep(.row-overdue) {
  background: rgba(245, 108, 108, 0.03);
}

.empty-state {
  padding: 60px 0;
}

/* Task detail */
.task-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.detail-label {
  width: 80px;
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--gray-500);
}

.detail-value {
  font-size: 14px;
  color: var(--color-dark);
  display: flex;
  align-items: center;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* Glass dialog */
.glass-dialog :deep(.el-dialog) {
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur-lg);
  -webkit-backdrop-filter: var(--glass-blur-lg);
}

@media (max-width: 520px) {
  .glass-dialog :deep(.el-dialog) {
    width: 92% !important;
    margin: 0 auto;
  }
}

.glass-dialog :deep(.el-dialog__header) {
  font-family: var(--font-display);
  font-weight: 600;
  font-size: 18px;
  padding: 24px 28px;
  background: transparent;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
}

@media (max-width: 520px) {
  .glass-dialog :deep(.el-dialog__header) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__body) {
  padding: 28px;
}

@media (max-width: 520px) {
  .glass-dialog :deep(.el-dialog__body) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__footer) {
  padding: 20px 28px;
  border-top: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
}

@media (max-width: 520px) {
  .glass-dialog :deep(.el-dialog__footer) {
    padding: 16px;
  }
}
</style>

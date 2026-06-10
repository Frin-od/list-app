<template>
  <el-drawer
    v-model="visible"
    title="💡 建议任务"
    direction="rtl"
    size="480px"
  >
    <div class="drawer-content" v-loading="loading">
      <p class="tip-text">
        以下是根据 SOP 阶段自动生成的任务建议，您可以采用其中的任务作为主任务。
      </p>

      <!-- 按客户分组显示 -->
      <div v-if="groupedTasks.length > 0" class="task-groups">
        <div v-for="group in groupedTasks" :key="group.customerId" class="task-group">
          <div class="group-header">
            <span class="customer-name">{{ group.customerName }}</span>
            <span class="task-count">{{ group.tasks.length }} 条建议</span>
          </div>
          
          <div class="task-list">
            <div v-for="task in group.tasks" :key="task.id" class="suggested-task">
              <div class="task-info">
                <el-tag :type="stageTagType(task.taskType)" size="small">
                  {{ parseStage(task.taskType) }}
                </el-tag>
                <span class="task-title">{{ parseTitle(task.taskType) }}</span>
              </div>
              <div class="task-actions">
                <el-tag :type="priorityTagType(task.priority)" size="small" effect="plain">
                  {{ priorityLabel(task.priority) }}
                </el-tag>
                <el-button 
                  type="primary" 
                  size="small" 
                  link
                  @click="handlePromote(task)"
                  :loading="promotingId === task.id"
                >
                  采用
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <el-empty v-else description="暂无可采用的建议任务" />
    </div>
  </el-drawer>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getSuggestedTasks, promoteTask } from '@/api/task'

const props = defineProps({
  modelValue: Boolean,
  customerId: {
    type: Number,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'promoted'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const tasks = ref([])
const promotingId = ref(null)

// 按客户分组
const groupedTasks = computed(() => {
  const map = new Map()
  for (const task of tasks.value) {
    const cid = task.customerId
    if (!map.has(cid)) {
      map.set(cid, {
        customerId: cid,
        customerName: task.customerName || `客户 #${cid}`,
        tasks: []
      })
    }
    map.get(cid).tasks.push(task)
  }
  return Array.from(map.values())
})

watch(visible, async (val) => {
  if (val && props.customerId) {
    await fetchSuggestedTasks()
  }
})

async function fetchSuggestedTasks() {
  if (!props.customerId) return
  loading.value = true
  try {
    const res = await getSuggestedTasks(props.customerId)
    tasks.value = res.data || []
  } catch (e) {
    ElMessage.error('获取建议任务失败')
  } finally {
    loading.value = false
  }
}

async function handlePromote(task) {
  promotingId.value = task.id
  try {
    await promoteTask(task.id)
    ElMessage.success('已采用该建议任务')
    emit('promoted')
    await fetchSuggestedTasks()
  } catch (e) {
    ElMessage.error('采用失败：' + (e.message || '无权操作'))
  } finally {
    promotingId.value = null
  }
}

function parseStage(taskType) {
  if (!taskType) return ''
  const idx = taskType.indexOf(':')
  return idx > 0 ? taskType.substring(0, idx) : taskType
}

function parseTitle(taskType) {
  if (!taskType) return ''
  const idx = taskType.indexOf(':')
  return idx > 0 ? taskType.substring(idx + 1) : ''
}

function stageTagType(taskType) {
  const stage = parseStage(taskType)
  const map = {
    'VIP': 'danger',
    'LOYAL_CUSTOMER': 'warning',
    'ENGAGED': 'success',
    'NEW_CUSTOMER': '',
    'DORMANT': 'info',
    'PROSPECT': ''
  }
  return map[stage] || ''
}

function priorityTagType(priority) {
  const map = { 'HIGH': 'danger', 'MEDIUM': 'warning', 'LOW': 'info' }
  return map[priority] || ''
}

function priorityLabel(priority) {
  const map = { 'HIGH': '高', 'MEDIUM': '中', 'LOW': '低' }
  return map[priority] || priority || ''
}
</script>

<style scoped>
.drawer-content {
  padding: 0 16px;
}

.tip-text {
  color: var(--text-secondary, #999);
  font-size: 14px;
  margin-bottom: 20px;
}

.task-groups {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.task-group {
  background: var(--card-bg, #f9f9f9);
  border-radius: 8px;
  padding: 12px;
}

.group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-color, #eee);
}

.customer-name {
  font-weight: 600;
  font-size: 14px;
}

.task-count {
  color: var(--text-secondary, #999);
  font-size: 12px;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.suggested-task {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px;
  background: var(--bg-white, #fff);
  border-radius: 6px;
}

.task-info {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.task-title {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.task-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>

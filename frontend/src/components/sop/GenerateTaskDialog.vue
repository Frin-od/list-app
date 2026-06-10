<template>
  <el-dialog
    v-model="visible"
    title="选择客户生成任务"
    width="600px"
    class="glass-dialog"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="dialog-content">
      <p class="tip-text">勾选要生成任务的客户，系统将基于 SOP 阶段评估生成跟进任务。</p>
      
      <!-- 全选/取消 -->
      <div class="selection-header">
        <el-checkbox
          v-model="selectAll"
          :indeterminate="isIndeterminate"
          @change="handleSelectAll"
        >
          全选
        </el-checkbox>
        <span class="selection-count">已选 {{ selectedIds.length }} 个客户</span>
      </div>

      <!-- 客户搜索 -->
      <el-input
        v-model="searchKeyword"
        placeholder="搜索客户姓名/电话..."
        prefix-icon="Search"
        clearable
        class="search-input"
      />

      <!-- 客户列表 -->
      <div class="customer-list" v-loading="loading">
        <el-checkbox-group v-model="selectedIds">
          <el-checkbox
            v-for="customer in filteredCustomers"
            :key="customer.id"
            :label="customer.id"
            class="customer-item"
          >
            <div class="customer-info">
              <span class="customer-name">{{ customer.name }}</span>
              <span class="customer-phone">{{ customer.phone || '无电话' }}</span>
            </div>
          </el-checkbox>
        </el-checkbox-group>
        
        <el-empty v-if="!loading && filteredCustomers.length === 0" description="无匹配客户" />
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        为选中 {{ selectedIds.length }} 个客户生成任务
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getCustomerList } from '@/api/customer'
import { generateTasks } from '@/api/task'

const props = defineProps({
  modelValue: Boolean
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const submitting = ref(false)
const customers = ref([])
const selectedIds = ref([])
const searchKeyword = ref('')

const filteredCustomers = computed(() => {
  if (!searchKeyword.value) return customers.value
  const kw = searchKeyword.value.toLowerCase()
  return customers.value.filter(c => 
    (c.name && c.name.toLowerCase().includes(kw)) ||
    (c.phone && c.phone.includes(kw))
  )
})

const selectAll = computed({
  get: () => filteredCustomers.value.length > 0 && selectedIds.value.length === filteredCustomers.value.length,
  set: (val) => {
    if (val) {
      selectedIds.value = filteredCustomers.value.map(c => c.id)
    } else {
      selectedIds.value = []
    }
  }
})

const isIndeterminate = computed(() => {
  return selectedIds.value.length > 0 && selectedIds.value.length < filteredCustomers.value.length
})

watch(visible, async (val) => {
  if (val) {
    await fetchCustomers()
    selectedIds.value = []
    searchKeyword.value = ''
  }
})

async function fetchCustomers() {
  loading.value = true
  try {
    const res = await getCustomerList()
    customers.value = res.data || []
  } catch (e) {
    ElMessage.error('获取客户列表失败')
  } finally {
    loading.value = false
  }
}

function handleSelectAll(val) {
  if (val) {
    selectedIds.value = filteredCustomers.value.map(c => c.id)
  } else {
    selectedIds.value = []
  }
}

async function handleSubmit() {
  submitting.value = true
  try {
    const res = await generateTasks(selectedIds.value)
    const data = res.data || {}
    ElMessage.success(`生成完成：新建 ${data.created || 0} 条，跳过 ${data.skipped || 0} 条，建议任务 ${data.suggestedHidden || 0} 条`)
    emit('success', data)
    handleClose()
  } catch (e) {
    ElMessage.error('生成失败：' + (e.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  visible.value = false
}
</script>

<style scoped>
.dialog-content {
  max-height: 400px;
}

.tip-text {
  color: var(--text-secondary, #999);
  margin-bottom: 16px;
  font-size: 14px;
}

.selection-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.selection-count {
  color: var(--text-secondary, #999);
  font-size: 13px;
}

.search-input {
  margin-bottom: 12px;
}

.customer-list {
  max-height: 280px;
  overflow-y: auto;
  border: 1px solid var(--border-color, #eee);
  border-radius: 8px;
  padding: 8px;
}

.customer-item {
  display: block;
  padding: 8px;
  border-radius: 6px;
  margin: 0;
}

.customer-item:hover {
  background: var(--hover-bg, #f5f5f5);
}

.customer-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.customer-name {
  font-weight: 500;
}

.customer-phone {
  color: var(--text-secondary, #999);
  font-size: 13px;
}
</style>

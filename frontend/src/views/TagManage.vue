<template>
  <div class="tag-manage">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// TAGS</span>
        <h1>标签<span class="gradient-text">数据库</span></h1>
      </div>
      <div class="page-header__actions">
        <el-button size="default" @click="toggleBatchMode" :type="batchMode ? 'primary' : 'default'">
          {{ batchMode ? '退出编辑模式' : '编辑模式' }}
        </el-button>
        <el-upload
          action="#"
          :auto-upload="false"
          :show-file-list="false"
          accept=".xlsx"
          :on-change="handleImport"
        >
          <el-button size="default">导入</el-button>
        </el-upload>
        <a :href="templateUrl" style="font-size:12px;color:var(--theme-primary);text-decoration:none;padding:0 8px;display:flex;align-items:center;" download>
          下载模板
        </a>
        <el-button
          v-if="batchMode && selectedIds.length > 0"
          type="danger"
          size="default"
          :loading="batchDeleting"
          @click="handleBatchDelete"
        >
          批量删除 ({{ selectedIds.length }})
        </el-button>
        <el-button type="primary" @click="handleAdd" class="btn-primary">
          <el-icon><Plus /></el-icon>
          新建标签
        </el-button>
      </div>
    </div>

    <!-- Table -->
    <div class="table-container glass-card">
      <el-table
        ref="tableRef"
        :data="tagList"
        v-loading="loading"
        border
        @row-click="handleRowClick"
        :highlight-current-row="batchMode"
        @selection-change="handleSelectionChange"
      >
        <!-- Batch Selection -->
        <el-table-column v-if="batchMode" type="selection" width="50" align="center" />

        <!-- Ownership -->
        <el-table-column label="类型" width="100" align="center">
          <template #default="{ row }">
            <span class="type-badge" :class="row.ownerId == null ? 'type-badge--public' : 'type-badge--private'">
              {{ row.ownerId == null ? '公共' : '私有' }}
            </span>
          </template>
        </el-table-column>

        <!-- Tag Info -->
        <el-table-column label="标签名称" min-width="160" align="center">
          <template #default="{ row }">
            <div class="tag-cell">
              <span class="tag-color" :style="{ background: row.color }"></span>
              <span class="tag-name">{{ row.name }}</span>
              <el-popover v-if="row.description" :content="row.description" trigger="hover" placement="top" :width="200">
                <template #reference>
                  <el-icon class="info-icon"><QuestionFilled /></el-icon>
                </template>
              </el-popover>
            </div>
          </template>
        </el-table-column>

        <!-- Description -->
        <el-table-column prop="description" label="描述" align="center" />

        <!-- Actions -->
        <el-table-column label="操作" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="handleEdit(row)">编辑</el-button>
            <el-popconfirm v-if="canDelete(row)" title="确定删除此标签？" @confirm="handleDelete(row)">
              <template #reference>
                <el-button type="danger" link @click.stop>删除</el-button>
              </template>
            </el-popconfirm>
            <el-tooltip v-else content="仅管理员可删除公共标签" placement="top">
              <el-button type="info" link disabled @click.stop>删除</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Edit Dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑标签' : '新建标签'" width="400px" class="glass-dialog">
      <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入标签名称" />
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <div class="color-picker-row">
            <el-color-picker v-model="form.color" />
            <span class="color-hint">{{ form.color }}</span>
          </div>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="请输入描述（选填）" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading" class="btn-primary">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus, QuestionFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTagList, createTag, updateTag, deleteTag } from '@/api/tag'
import request from '@/api/request'
import { useUserStore } from '@/store'

const userStore = useUserStore()
const templateUrl = '/api/v1/tag/import/template'

const tableRef = ref(null)
const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref()
const tagList = ref([])

// Batch
const batchMode = ref(false)
const selectedIds = ref([])
const batchDeleting = ref(false)

const form = reactive({
  id: null,
  name: '',
  color: '#2563eb',
  description: ''
})

const rules = {
  name: [{ required: true, message: '请输入标签名称', trigger: 'blur' }]
}

const canDelete = (row) => {
  if (row.ownerId != null) return true
  return userStore.isAdmin
}

const fetchTags = async () => {
  loading.value = true
  try {
    tagList.value = await getTagList()
  } catch (error) {
    console.error('获取标签列表失败:', error)
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  form.id = null
  form.name = ''
  form.color = '#2563eb'
  form.description = ''
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, row)
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  try {
    await deleteTag(row.id)
    ElMessage.success('标签已删除')
    fetchTags()
  } catch (error) {
    const msg = error.message || '删除失败'
    if (msg.includes('admin') || msg.includes('creator')) {
      ElMessage.warning(msg)
    } else {
      ElMessage.error(msg)
    }
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    if (isEdit.value) {
      await updateTag(form.id, form)
      ElMessage.success('标签已更新')
    } else {
      await createTag(form)
      ElMessage.success('标签已创建')
    }
    dialogVisible.value = false
    if (batchMode.value) batchMode.value = false
    fetchTags()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

// Batch operations
const toggleBatchMode = () => {
  batchMode.value = !batchMode.value
  selectedIds.value = []
  tableRef.value?.clearSelection()
}

const handleRowClick = (row) => {
  if (batchMode.value) {
    handleEdit(row)
  }
}

const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(r => r.id)
}

const handleBatchDelete = async () => {
  const rows = tableRef.value?.getSelectionRows() || []
  const ids = rows.map(r => r.id)
  if (ids.length === 0) {
    ElMessage.warning('请选择要删除的标签')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除 ${ids.length} 个标签吗？无权限的标签将被跳过。`, '确认批量删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    batchDeleting.value = true
    const result = await request.post('/tag/batch-delete', ids)
    ElMessage.success(`批量删除完成：${result.successCount} 成功，${result.failCount} 跳过`)
    batchMode.value = false
    fetchTags()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('批量删除失败')
    }
  } finally {
    batchDeleting.value = false
  }
}

// Import
const handleImport = async (file) => {
  const formData = new FormData()
  formData.append('file', file.raw)
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch('/api/v1/tag/import', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}` },
      body: formData
    })
    const result = await response.json()
    if (result.code === 200) {
      const d = result.data
      if (d.errorCount > 0) {
        ElMessage.warning(`导入完成：${d.successCount} 成功，${d.errorCount} 失败`)
      } else {
        ElMessage.success(`导入完成：${d.successCount} 成功`)
      }
      fetchTags()
    } else {
      ElMessage.error(result.message || '导入失败')
    }
  } catch (error) {
    ElMessage.error('导入失败')
  }
}

onMounted(() => {
  fetchTags()
})
</script>

<style scoped>
.tag-manage {
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
}

/* Page Header */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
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

.page-header__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* Table Container */
.table-container {
  padding: 0;
  overflow: hidden;
  overflow-x: auto;
}

/* Type Badge */
.type-badge {
  display: inline-block;
  padding: 4px 10px;
  border-radius: var(--radius-full);
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.type-badge--public {
  background: var(--pastel-blue);
  color: var(--theme-primary);
}

.type-badge--private {
  background: var(--pastel-lavender);
  color: #9333ea;
}

/* Tag Cell */
.tag-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tag-color {
  width: 20px;
  height: 20px;
  border-radius: var(--radius-sm);
  flex-shrink: 0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.tag-name {
  font-weight: 600;
  color: var(--color-dark);
}

.info-icon {
  font-size: 14px;
  color: var(--gray-400);
  cursor: pointer;
}

.info-icon:hover {
  color: var(--theme-primary);
}

/* Color Code */
.color-code {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--gray-500);
  font-weight: 500;
}

/* Color Picker Row */
.color-picker-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.color-hint {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--gray-500);
}

/* Buttons */
.btn-primary {
  background: var(--theme-gradient);
  border: none;
  box-shadow: var(--shadow-primary);
}

.btn-primary:hover {
  background: var(--theme-gradient-hover);
}

/* Glass Dialog */
.glass-dialog :deep(.el-dialog) {
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur-lg);
  -webkit-backdrop-filter: var(--glass-blur-lg);
}

@media (max-width: 440px) {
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

.glass-dialog :deep(.el-dialog__body) {
  padding: 28px;
}

.glass-dialog :deep(.el-dialog__footer) {
  padding: 20px 28px;
  border-top: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
}
</style>

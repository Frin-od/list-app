<template>
  <div class="tag-manage">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// TAGS</span>
        <h1>Tag <span class="gradient-text">Database</span></h1>
      </div>
      <div class="page-header__actions">
        <el-button size="default" @click="toggleBatchMode" :type="batchMode ? 'primary' : 'default'">
          {{ batchMode ? 'Exit Edit Mode' : 'Edit Mode' }}
        </el-button>
        <el-upload
          action="#"
          :auto-upload="false"
          :show-file-list="false"
          accept=".xlsx"
          :on-change="handleImport"
        >
          <el-button size="default">Import</el-button>
        </el-upload>
        <a :href="templateUrl" style="font-size:12px;color:var(--theme-primary);text-decoration:none;padding:0 8px;display:flex;align-items:center;" download>
          Download Template
        </a>
        <el-button
          v-if="batchMode && selectedIds.length > 0"
          type="danger"
          size="default"
          :loading="batchDeleting"
          @click="handleBatchDelete"
        >
          Batch Delete ({{ selectedIds.length }})
        </el-button>
        <el-button type="primary" @click="handleAdd" class="btn-primary">
          <el-icon><Plus /></el-icon>
          New Tag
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
        <el-table-column label="Type" width="100" align="center">
          <template #default="{ row }">
            <span class="type-badge" :class="row.ownerId == null ? 'type-badge--public' : 'type-badge--private'">
              {{ row.ownerId == null ? 'Public' : 'Private' }}
            </span>
          </template>
        </el-table-column>

        <!-- Tag Info -->
        <el-table-column label="Tag Name" width="200">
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

        <!-- Color -->
        <el-table-column prop="color" label="Color Code" width="120" align="center">
          <template #default="{ row }">
            <span class="color-code">{{ row.color }}</span>
          </template>
        </el-table-column>

        <!-- Description -->
        <el-table-column prop="description" label="Description" />

        <!-- Actions -->
        <el-table-column label="Actions" width="140" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="handleEdit(row)">Edit</el-button>
            <el-popconfirm v-if="canDelete(row)" title="Delete this tag?" @confirm="handleDelete(row)">
              <template #reference>
                <el-button type="danger" link @click.stop>Delete</el-button>
              </template>
            </el-popconfirm>
            <el-tooltip v-else content="Only admin can delete public tags" placement="top">
              <el-button type="info" link disabled @click.stop>Delete</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Edit Dialog -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? 'Edit Tag' : 'New Tag'" width="400px" class="glass-dialog">
      <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" placeholder="Enter tag name" />
        </el-form-item>
        <el-form-item label="Color" prop="color">
          <div class="color-picker-row">
            <el-color-picker v-model="form.color" />
            <span class="color-hint">{{ form.color }}</span>
          </div>
        </el-form-item>
        <el-form-item label="Description" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="Enter description (optional)" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading" class="btn-primary">Confirm</el-button>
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
  name: [{ required: true, message: 'Name is required', trigger: 'blur' }]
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
    console.error('Failed to fetch tags:', error)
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
    ElMessage.success('Tag deleted')
    fetchTags()
  } catch (error) {
    const msg = error.message || 'Delete failed'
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
      ElMessage.success('Tag updated')
    } else {
      await createTag(form)
      ElMessage.success('Tag created')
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
    ElMessage.warning('Select tags to delete')
    return
  }
  try {
    await ElMessageBox.confirm(`Delete ${ids.length} tags? Unauthorized tags will be skipped.`, 'Confirm Batch Delete', {
      confirmButtonText: 'Delete',
      cancelButtonText: 'Cancel',
      type: 'warning'
    })
    batchDeleting.value = true
    const result = await request.post('/tag/batch-delete', ids)
    ElMessage.success(`Batch delete complete: ${result.successCount} success, ${result.failCount} skipped`)
    batchMode.value = false
    fetchTags()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('Batch delete failed')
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
        ElMessage.warning(`Import complete: ${d.successCount} success, ${d.errorCount} errors`)
      } else {
        ElMessage.success(`Import complete: ${d.successCount} success`)
      }
      fetchTags()
    } else {
      ElMessage.error(result.message || 'Import failed')
    }
  } catch (error) {
    ElMessage.error('Import failed')
  }
}

onMounted(() => {
  fetchTags()
})
</script>

<style scoped>
.tag-manage {
  max-width: 1200px;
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

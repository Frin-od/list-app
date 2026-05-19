<template>
  <div class="tag-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>标签管理</span>
          <div class="header-actions">
            <el-button size="small" @click="toggleBatchMode">
              {{ batchMode ? '退出编辑模式' : '编辑模式' }}
            </el-button>
            <el-upload
              action="#"
              :auto-upload="false"
              :show-file-list="false"
              accept=".xlsx"
              :on-change="handleImport"
            >
              <el-button size="small" :icon="Upload">导入标签</el-button>
            </el-upload>
            <a :href="templateUrl" style="font-size:12px;color:#409eff;text-decoration:none" download>
              下载模板
            </a>
            <el-button
              v-if="batchMode && selectedIds.length > 0"
              type="danger"
              size="small"
              :icon="Delete"
              :loading="batchDeleting"
              @click="handleBatchDelete"
            >
              批量删除 ({{ selectedIds.length }})
            </el-button>
            <el-button type="primary" :icon="Plus" @click="handleAdd">新增标签</el-button>
          </div>
        </div>
      </template>

      <el-table
        ref="tableRef"
        :data="tagList"
        v-loading="loading"
        border
        @row-click="handleRowClick"
        :highlight-current-row="batchMode"
      >
        <!-- 批量选择列 -->
        <el-table-column v-if="batchMode" type="selection" width="45" />

        <!-- 归属列 -->
        <el-table-column label="归属" width="70" align="center">
          <template #default="{ row }">
            <el-tooltip :content="row.ownerId == null ? '所有人可见' : '仅你可见'">
              <el-tag :type="row.ownerId == null ? 'info' : ''" effect="plain" size="small">
                <el-icon style="margin-right:2px">
                  <Lock v-if="row.ownerId != null" />
                  <Stamp v-else />
                </el-icon>
                {{ row.ownerId == null ? '公共' : '我的' }}
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>

        <!-- 标签名 + 描述图标 -->
        <el-table-column label="标签名称" width="200">
          <template #default="{ row }">
            <span class="tag-name-cell">
              <el-tag :color="row.color" effect="dark">{{ row.name }}</el-tag>
              <el-popover
                v-if="row.description"
                :content="row.description"
                trigger="hover"
                placement="top"
                :width="240"
              >
                <template #reference>
                  <el-icon class="desc-icon desc-visible"><QuestionFilled /></el-icon>
                </template>
              </el-popover>
              <el-icon v-else class="desc-icon desc-empty"><QuestionFilled /></el-icon>
            </span>
          </template>
        </el-table-column>

        <el-table-column prop="color" label="颜色" width="100" align="center">
          <template #default="{ row }">
            <div class="color-preview" :style="{ background: row.color }"></div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link :icon="Edit" @click.stop="handleEdit(row)">编辑</el-button>
            <el-popconfirm
              v-if="canDelete(row)"
              title="确定要删除此标签？"
              @confirm="handleDelete(row)"
            >
              <template #reference>
                <el-button type="danger" link :icon="Delete" @click.stop>删除</el-button>
              </template>
            </el-popconfirm>
            <el-tooltip v-else content="公共标签仅管理员可删除" placement="top">
              <el-button type="info" link :icon="Delete" disabled @click.stop>删除</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑标签' : '新增标签'"
      width="500px"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入标签名称" />
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <el-color-picker v-model="form.color" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="选填，对标签的解释说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus, Edit, Delete, Lock, Stamp, Upload, QuestionFilled } from '@element-plus/icons-vue'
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

// 批量操作
const batchMode = ref(false)
const selectedIds = ref([])
const batchDeleting = ref(false)

const form = reactive({
  id: null,
  name: '',
  color: '#409EFF',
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
  form.color = '#409EFF'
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
    ElMessage.success('删除成功')
    fetchTags()
  } catch (error) {
    const msg = error.message || '删除失败'
    if (msg.includes('仅管理员可删除') || msg.includes('仅创建者可删除')) {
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
      ElMessage.success('更新成功')
    } else {
      await createTag(form)
      ElMessage.success('创建成功')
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

// ===== 批量操作 =====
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

const handleBatchDelete = async () => {
  const rows = tableRef.value?.getSelectionRows() || []
  const ids = rows.map(r => r.id)
  if (ids.length === 0) {
    ElMessage.warning('请先勾选需要删除的标签')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定要批量删除 ${ids.length} 个标签吗？无权操作的标签将被自动跳过。`,
      '确认',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    batchDeleting.value = true
    const result = await request.post('/tag/batch-delete', ids)
    ElMessage.success(result.message || `批量删除完成：成功 ${result.successCount} 个，跳过 ${result.failCount} 个`)
    batchMode.value = false
    fetchTags()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败: ' + (error.message || '未知错误'))
    }
  } finally {
    batchDeleting.value = false
  }
}

// ===== 导入 =====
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
        ElMessage.warning(`导入完成：成功 ${d.successCount} 个，跳过 ${d.errorCount} 个`)
      } else {
        ElMessage.success(`导入完成：成功 ${d.successCount} 个`)
      }
      fetchTags()
    } else {
      ElMessage.error(result.message || '导入失败')
    }
  } catch (error) {
    console.error('导入失败:', error)
    ElMessage.error('导入失败')
  }
}

onMounted(() => {
  fetchTags()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.color-preview {
  width: 30px;
  height: 30px;
  border-radius: 4px;
  margin: 0 auto;
}

.tag-name-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.desc-icon {
  font-size: 14px;
  cursor: pointer;
}

.desc-visible {
  color: #409eff;
}

.desc-empty {
  color: #dcdfe6;
  cursor: default;
}
</style>

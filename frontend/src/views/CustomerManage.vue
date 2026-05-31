<template>
  <div class="customer-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>客户管理</span>
          <el-button type="primary" :icon="Plus">新增客户</el-button>
        </div>
      </template>
      
      <el-table :data="customerList" v-loading="loading" border>
        <el-table-column type="selection" width="55" />
        <el-table-column prop="name" label="客户姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column prop="email" label="邮箱" width="180" />
        <el-table-column prop="company" label="公司名称" />
        <el-table-column prop="source" label="来源" width="100" />
        <el-table-column label="标签" width="200">
          <template #default="{ row }">
            <el-tag
              v-for="tag in row.tags"
              :key="tag.id"
              :color="tag.color"
              effect="dark"
              size="small"
              style="margin-right: 5px;"
            >
              {{ tag.name }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link :icon="Edit" @click="handleEdit(row)">编辑</el-button>
            <el-button type="primary" link :icon="CollectionTag" @click="handleTag(row)">打标签</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <!-- 打标签对话框 -->
    <el-dialog v-model="tagDialogVisible" title="给客户打标签" width="500px">
      <el-form>
        <el-form-item label="客户">
          <span>{{ currentCustomer?.name }}</span>
        </el-form-item>
        <el-form-item label="选择标签">
          <el-checkbox-group v-model="selectedTags">
            <el-checkbox
              v-for="tag in tagList"
              :key="tag.id"
              :label="tag.id"
            >
              <el-tag :color="tag.color" effect="dark" size="small">
                {{ tag.name }}
              </el-tag>
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTag" :loading="tagLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Edit, CollectionTag } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getCustomerList, getCustomerTags, tagCustomer } from '@/api/customer'
import { getTagList, getTagsByCustomer } from '@/api/tag'

const loading = ref(false)
const customerList = ref([])
const tagList = ref([])
const tagDialogVisible = ref(false)
const tagLoading = ref(false)
const currentCustomer = ref(null)
const selectedTags = ref([])

const fetchCustomers = async () => {
  loading.value = true
  try {
    const data = await getCustomerList()
    for (const customer of data) {
      try {
        const tagIds = await getCustomerTags(customer.id)
        customer.tags = tagList.value.filter(tag => tagIds.includes(tag.id))
      } catch {
        customer.tags = []
      }
    }
    customerList.value = data
  } finally {
    loading.value = false
  }
}

const fetchTags = async () => {
  try {
    tagList.value = await getTagList()
  } catch (error) {
    console.error(error)
  }
}

const handleEdit = (row) => {
  ElMessage.info('编辑功能开发中...')
}

const handleTag = async (row) => {
  currentCustomer.value = row
  selectedTags.value = row.tags?.map(t => t.id) || []
  tagDialogVisible.value = true
}

const confirmTag = async () => {
  tagLoading.value = true
  try {
    await tagCustomer(currentCustomer.value.id, selectedTags.value)
    ElMessage.success('打标签成功')
    tagDialogVisible.value = false
    fetchCustomers()
  } catch (error) {
    console.error(error)
  } finally {
    tagLoading.value = false
  }
}

onMounted(() => {
  fetchCustomers()
  fetchTags()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

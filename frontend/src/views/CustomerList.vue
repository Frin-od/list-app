<template>
  <div class="customer-list">
    <div class="header-bar">
      <span class="title">客户管理</span>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索姓名、邮箱、手机号、微信号..."
          style="width: 300px"
          clearable
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button type="success" @click="goToChat">聊天记录管理</el-button>
        <el-button type="primary" @click="handleAdd">添加客户</el-button>
      </div>
    </div>

    <div class="customer-grid">
      <div
        v-for="customer in customerList"
        :key="customer.id"
        class="customer-card"
        :class="{ expanded: expandedCustomerId === customer.id }"
        @click="handleCardClick(customer)"
      >
        <div class="card-main">
          <div class="avatar-section">
            <el-avatar :size="60" :src="customer.avatarUrl" @error="handleAvatarError">
              <template #default>
                <el-icon><User /></el-icon>
              </template>
            </el-avatar>
            <!-- 红绿灯指示器 -->
            <span
              class="traffic-light"
              :class="getTrafficLightClass(customer.intimacyScore)"
              :title="getTrafficLightTitle(customer.intimacyScore)"
            >
              {{ getTrafficLightIcon(customer.intimacyScore) }}
            </span>
          </div>
          <div class="info-section">
            <div class="top-row">
              <span class="customer-name">{{ customer.name || '未命名' }}</span>
              <span class="wechat-id" v-if="customer.wechatId">微信: {{ customer.wechatId }}</span>
            </div>
            <div class="tags-row" v-if="customer.tags && customer.tags.length > 0">
              <el-tag
                v-for="tag in customer.tags"
                :key="tag.id"
                :style="{ backgroundColor: tag.color, color: '#fff', borderColor: tag.color }"
                size="small"
              >
                {{ tag.name }}
              </el-tag>
            </div>
            <div class="tags-row" v-else>
              <span class="no-tags">暂无标签</span>
            </div>
          </div>
        </div>

        <div v-if="expandedCustomerId === customer.id" class="card-detail">
          <el-divider />
          <div class="detail-grid">
            <div class="detail-item">
              <span class="detail-label">姓名</span>
              <span class="detail-value">{{ customer.name || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">手机号</span>
              <span class="detail-value">{{ customer.phone || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">邮箱</span>
              <span class="detail-value">{{ customer.email || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">来源</span>
              <span class="detail-value">{{ customer.source || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">微信ID</span>
              <span class="detail-value">{{ customer.wechatId || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">微信昵称</span>
              <span class="detail-value">{{ customer.wechatNickname || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">最后互动时间</span>
              <span class="detail-value">{{ customer.lastChatTime || '-' }}</span>
            </div>
            <div class="detail-item full-width">
              <span class="detail-label">标签</span>
              <div class="detail-tags">
                <el-tag
                  v-for="tag in customer.tags"
                  :key="tag.id"
                  :style="{ backgroundColor: tag.color, color: '#fff', borderColor: tag.color }"
                  size="small"
                >
                  {{ tag.name }}
                </el-tag>
                <span v-if="!customer.tags || customer.tags.length === 0" class="no-tags">无标签</span>
              </div>
            </div>
            <div class="detail-item full-width" v-if="customer.remark">
              <span class="detail-label">备注</span>
              <span class="detail-value">{{ customer.remark }}</span>
            </div>
            <div class="detail-actions">
              <el-button type="primary" size="small" @click="handleEdit(customer)">编辑</el-button>
              <el-button type="warning" size="small" @click="handleSopCoupon(customer)" :loading="sopLoading && sopCustomerId === customer.id">执行 SOP - 发券</el-button>
              <el-button type="danger" size="small" @click="handleDelete(customer)">删除</el-button>
            </div>
          </div>
        </div>
      </div>

      <div v-if="customerList.length === 0" class="empty-state">
        <el-empty description="暂无客户数据" />
      </div>
    </div>

    <el-dialog v-model="editDialogVisible" :title="isAdd ? '添加客户' : '编辑客户'" width="600px">
      <el-form :model="editForm" label-width="120px">
        <el-form-item label="姓名">
          <el-input v-model="editForm.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="来源">
          <el-input v-model="editForm.source" placeholder="请输入来源" />
        </el-form-item>
        <el-form-item label="微信ID">
          <el-input v-model="editForm.wechatId" placeholder="请输入微信ID" />
        </el-form-item>
        <el-form-item label="微信昵称">
          <el-input v-model="editForm.wechatNickname" placeholder="请输入微信昵称" />
        </el-form-item>
        <el-form-item label="头像URL">
          <el-input v-model="editForm.avatarUrl" placeholder="请输入头像URL" />
        </el-form-item>
        <el-form-item label="最后互动时间">
          <el-date-picker v-model="editForm.lastContactTime" type="datetime" placeholder="请选择最后互动时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="editForm.remark" type="textarea" placeholder="请输入备注" :rows="3" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="editForm.tagIds" multiple placeholder="请选择标签" style="width: 100%">
            <el-option v-for="tag in tagList" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitEdit">确定</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- SOP 执行进度对话框 -->
    <el-dialog v-model="sopDialogVisible" title="SOP 执行进度" width="500px" :close-on-click-modal="false">
      <div v-if="sopSteps.length > 0" class="sop-progress">
        <el-steps :active="sopSteps.length" direction="vertical" finish-status="success">
          <el-step
            v-for="(step, index) in sopSteps"
            :key="index"
            :title="step.stepName || step.step"
            :description="step.message"
          />
        </el-steps>
      </div>
      <div v-if="sopResult && sopResult.qrCodeUrl" class="sop-result">
        <el-divider />
        <div class="sop-qrcode">
          <img :src="sopResult.qrCodeUrl" alt="优惠券二维码" style="width: 150px; height: 150px;" />
          <span class="sop-qrcode-label">模拟优惠券二维码</span>
        </div>
        <p class="sop-duration">总耗时：{{ sopResult.totalDuration }}ms</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="sopDialogVisible = false" :disabled="sopLoading">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Search } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { getCustomerList, searchCustomers, getCustomerTags, addCustomer, updateCustomer, deleteCustomer, getCustomerById } from '../api/customer.js'
import { getTagList } from '../api/tag.js'
import { executeSopCoupon } from '../api/sop.js'

const router = useRouter()

const customerList = ref([])
const tagList = ref([])
const searchKeyword = ref('')
const expandedCustomerId = ref(null)
const editDialogVisible = ref(false)
const isAdd = ref(false)
const editForm = ref({
  id: null,
  name: '',
  phone: '',
  email: '',
  source: '',
  wechatId: '',
  wechatNickname: '',
  avatarUrl: '',
  lastContactTime: null,
  remark: '',
  tagIds: []
})

// SOP 发券
const sopDialogVisible = ref(false)
const sopLoading = ref(false)
const sopCustomerId = ref(null)
const sopSteps = ref([])
const sopResult = ref(null)

const fetchCustomers = async () => {
  try {
    let data
    if (searchKeyword.value && searchKeyword.value.trim()) {
      data = await searchCustomers(searchKeyword.value)
    } else {
      data = await getCustomerList()
    }
    for (const customer of data) {
      try {
        const tagIds = await getCustomerTags(customer.id)
        customer.tags = tagList.value.filter(tag => tagIds.includes(tag.id))
      } catch (error) {
        customer.tags = []
      }
    }
    customerList.value = data
  } catch (error) {
    console.error('获取客户列表失败:', error)
  }
}

// ===== 红绿灯风控 =====
const getTrafficLightIcon = (score) => {
  if (score === null || score === undefined) return '⚪'
  if (score >= 70) return '🟢'
  if (score >= 40) return '🟡'
  return '🔴'
}

const getTrafficLightClass = (score) => {
  if (score === null || score === undefined) return 'gray'
  if (score >= 70) return 'green'
  if (score >= 40) return 'yellow'
  return 'red'
}

const getTrafficLightTitle = (score) => {
  if (score === null || score === undefined) return '亲密值：未计算'
  return `亲密值：${score}/100`
}

// ===== SOP 发券 =====
const handleSopCoupon = async (customer) => {
  sopLoading.value = true
  sopCustomerId.value = customer.id
  sopSteps.value = []
  sopResult.value = null
  sopDialogVisible.value = true

  try {
    const result = await executeSopCoupon(customer.id)
    sopResult.value = result
    sopSteps.value = result.steps || []
    ElMessage.success('SOP 执行完成')
  } catch (error) {
    ElMessage.error('SOP 执行失败')
    sopDialogVisible.value = false
  } finally {
    sopLoading.value = false
    sopCustomerId.value = null
  }
}

const handleSearch = () => {
  fetchCustomers()
}

const handleReset = () => {
  searchKeyword.value = ''
  fetchCustomers()
}

const fetchTags = async () => {
  try {
    const data = await getTagList()
    tagList.value = data
  } catch (error) {
    console.error('获取标签列表失败:', error)
  }
}

const handleCardClick = (customer) => {
  if (expandedCustomerId.value === customer.id) {
    expandedCustomerId.value = null
  } else {
    expandedCustomerId.value = customer.id
  }
}

const handleAdd = () => {
  isAdd.value = true
  editForm.value = {
    id: null,
    name: '',
    phone: '',
    email: '',
    source: '',
    wechatId: '',
    wechatNickname: '',
    avatarUrl: '',
    lastContactTime: null,
    remark: '',
    tagIds: []
  }
  editDialogVisible.value = true
}

const handleEdit = async (customer) => {
  isAdd.value = false
  try {
    const data = await getCustomerById(customer.id)
    const tagIds = await getCustomerTags(customer.id)
    editForm.value = {
      ...data,
      tagIds: tagIds
    }
    editDialogVisible.value = true
  } catch (error) {
    console.error('获取客户信息失败:', error)
    ElMessage.error('获取客户信息失败')
  }
}

const submitEdit = async () => {
  try {
    let customerId
    if (isAdd.value) {
      await addCustomer(editForm.value)
      const customers = await getCustomerList()
      const newCustomer = customers[customers.length - 1]
      customerId = newCustomer.id
      ElMessage.success('添加客户成功')
    } else {
      await updateCustomer(editForm.value)
      customerId = editForm.value.id
      ElMessage.success('编辑客户成功')
    }

    if (editForm.value.tagIds && editForm.value.tagIds.length > 0) {
      await fetchCustomers()
    }

    editDialogVisible.value = false
    await fetchCustomers()
  } catch (error) {
    console.error(isAdd.value ? '添加客户失败:' : '编辑客户失败:', error)
    ElMessage.error(isAdd.value ? '添加客户失败' : '编辑客户失败')
  }
}

const handleDelete = async (customer) => {
  try {
    await ElMessageBox.confirm(`确定要删除客户 ${customer.name} 吗？`, '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteCustomer(customer.id)
    ElMessage.success('删除客户成功')
    if (expandedCustomerId.value === customer.id) {
      expandedCustomerId.value = null
    }
    await fetchCustomers()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除客户失败:', error)
      ElMessage.error('删除客户失败')
    }
  }
}

const goToChat = () => {
  router.push('/chat')
}

const handleAvatarError = (event) => {
  event.target.src = ''
}

onMounted(() => {
  fetchCustomers()
  fetchTags()
})
</script>

<style scoped>
.customer-list {
  padding: 12px;
}

.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  flex-wrap: wrap;
  gap: 12px;
}

.title {
  font-size: 1.125rem;
  font-weight: 600;
  color: #303133;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  width: 100%;
}

.header-actions .el-input {
  flex: 1;
  min-width: 200px;
  order: 1;
}

.header-actions .el-button:first-of-type {
  order: 2;
}

.header-actions .el-button:nth-of-type(2) {
  order: 3;
}

.customer-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

@media (min-width: 768px) {
  .customer-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 1200px) {
  .customer-grid {
    grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  }
}

.customer-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: all 0.3s ease;
  cursor: pointer;
  min-height: 100px;
}

@media (min-width: 768px) {
  .customer-card {
    padding: 20px;
    min-height: 120px;
  }
}

.customer-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.customer-card.expanded {
  grid-column: 1 / -1;
}

.card-main {
  display: flex;
  gap: 12px;
}

@media (min-width: 768px) {
  .card-main {
    gap: 16px;
  }
}

.avatar-section {
  flex-shrink: 0;
  position: relative;
}

.traffic-light {
  position: absolute;
  top: -6px;
  right: -6px;
  font-size: 18px;
  line-height: 1;
  z-index: 1;
  filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.3));
}

.info-section {
  flex: 1;
  min-width: 0;
}

.top-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  flex-wrap: wrap;
  gap: 4px;
}

@media (min-width: 768px) {
  .top-row {
    margin-bottom: 12px;
  }
}

.customer-name {
  font-size: 1rem;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (min-width: 768px) {
  .customer-name {
    font-size: 1.125rem;
  }
}

.wechat-id {
  font-size: 0.75rem;
  color: #606266;
  flex-shrink: 0;
}

@media (min-width: 768px) {
  .wechat-id {
    font-size: 0.875rem;
    margin-left: 12px;
  }
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.no-tags {
  color: #c0c4cc;
  font-size: 0.75rem;
}

@media (min-width: 768px) {
  .no-tags {
    font-size: 0.875rem;
  }
}

.card-detail {
  margin-top: 12px;
}

@media (min-width: 768px) {
  .card-detail {
    margin-top: 16px;
  }
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

@media (min-width: 768px) {
  .detail-grid {
    grid-template-columns: repeat(3, 1fr);
    gap: 16px;
  }
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

@media (min-width: 768px) {
  .detail-item {
    gap: 4px;
  }
}

.detail-item.full-width {
  grid-column: 1 / -1;
}

.detail-label {
  font-size: 0.6875rem;
  color: #909399;
}

@media (min-width: 768px) {
  .detail-label {
    font-size: 0.75rem;
  }
}

.detail-value {
  font-size: 0.8125rem;
  color: #303133;
}

@media (min-width: 768px) {
  .detail-value {
    font-size: 0.875rem;
  }
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.detail-actions {
  grid-column: 1 / -1;
  display: flex;
  gap: 8px;
  margin-top: 8px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

@media (min-width: 768px) {
  .detail-actions {
    padding-top: 16px;
  }
}

.detail-actions .el-button {
  min-height: 44px;
  flex: 1;
  font-size: 0.875rem;
}

.empty-state {
  grid-column: 1 / -1;
  padding: 60px 0;
  text-align: center;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 480px) {
  .header-bar {
    padding: 12px;
  }

  .header-actions {
    flex-direction: column;
  }

  .header-actions .el-input {
    width: 100% !important;
    order: 0;
  }

  .header-actions .el-button {
    width: 100%;
    order: 1;
  }

  .detail-actions .el-button {
    padding: 12px 8px;
  }
}

/* SOP 进度对话框 */
.sop-progress {
  padding: 12px 0;
}

.sop-result {
  text-align: center;
}

.sop-qrcode {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  margin: 16px 0;
}

.sop-qrcode-label {
  font-size: 13px;
  color: #909399;
}

.sop-duration {
  text-align: right;
  font-size: 13px;
  color: #909399;
  margin: 8px 0 0;
}
</style>

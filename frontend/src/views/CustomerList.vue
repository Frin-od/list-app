<template>
  <div class="customer-list">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header__title">
        <span class="serial-number">// CUSTOMERS</span>
        <h1>客户<span class="gradient-text">数据库</span></h1>
      </div>
      <div class="header-actions">
        <el-button @click="handleExport" :loading="exporting" class="btn-default">
          <el-icon><Download /></el-icon> 导出 Excel
        </el-button>
        <el-button type="primary" @click="handleAdd" class="btn-primary">
          <el-icon><Plus /></el-icon> 新增客户
        </el-button>
      </div>
    </div>

    <!-- Search Bar -->
    <div class="search-bar glass-card">
      <el-input
        v-model="searchKeyword"
        placeholder="按姓名、手机号、邮箱、微信号搜索..."
        size="large"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button @click="handleSearch" class="btn-default">搜索</el-button>
      <el-button @click="handleReset" class="btn-default">重置</el-button>
    </div>

    <!-- Customer Grid -->
    <div class="customer-grid">
      <div
        v-for="customer in customerList"
        :key="customer.id"
        class="customer-card glass-card"
        :class="{ 'customer-card--expanded': expandedCustomerId === customer.id }"
        @click="handleCardClick(customer)"
      >
        <!-- Card Header -->
        <div class="customer-card__header">
          <div class="customer-avatar">
            <el-avatar :size="48" :src="customer.avatarUrl" @error="handleAvatarError">
              <template #default>
                <el-icon size="24"><User /></el-icon>
              </template>
            </el-avatar>
          </div>
          <div class="customer-info">
            <div class="customer-name">{{ customer.name || '未命名' }}</div>
            <div class="customer-meta">
              <span v-if="customer.phone">{{ customer.phone }}</span>
              <span v-if="customer.wechatId"> | {{ customer.wechatId }}</span>
            </div>
          </div>
          <div class="customer-score">
            <div class="score-circle" :class="getScoreClass(customer.intimacyScore)">
              {{ customer.intimacyScore || '--' }}
            </div>
          </div>
        </div>

        <!-- Tags -->
        <div
          class="customer-tags"
          :class="{ 'customer-tags--expanded': expandedCustomerId === customer.id }"
          @wheel.prevent="handleTagWheel"
        >
          <el-tag
            v-for="tag in (expandedCustomerId === customer.id ? (customer.tags || []) : (customer.tags || []).slice(0, 3))"
            :key="tag.id"
            size="small"
            :style="{ background: tag.color + '20', color: tag.color, borderColor: tag.color + '40' }"
          >
            {{ tag.name }}
          </el-tag>
          <el-tag v-if="!customer.tags || customer.tags.length === 0" size="small" type="info">无标签</el-tag>
          <span
            v-if="expandedCustomerId !== customer.id && customer.tags && customer.tags.length > 3"
            class="more-tags"
          >+{{ customer.tags.length - 3 }}</span>
        </div>

        <!-- Expanded Details -->
        <div v-if="expandedCustomerId === customer.id" class="customer-card__detail">
          <el-divider />
          <div class="detail-grid">
            <div class="detail-item">
              <span class="detail-label">邮箱</span>
              <span class="detail-value">{{ customer.email || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">来源</span>
              <span class="detail-value">{{ customer.source || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">微信昵称</span>
              <span class="detail-value">{{ customer.wechatNickname || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">最近联系</span>
              <span class="detail-value">{{ customer.lastChatTime || '-' }}</span>
            </div>
          </div>
          <div class="detail-remark" v-if="customer.remark">
            <span class="detail-label">备注</span>
            <p>{{ customer.remark }}</p>
          </div>
          <div class="customer-actions">
            <el-button size="small" type="primary" @click.stop="handleEdit(customer)">编辑</el-button>
            <el-button size="small" type="success" @click.stop="goToDetail(customer)">详情</el-button>
            <el-button size="small" type="danger" @click.stop="handleDelete(customer)">删除</el-button>
          </div>
        </div>
      </div>

      <!-- Empty State -->
      <div v-if="customerList.length === 0" class="empty-state glass-card">
        <div class="icon-box icon-box--xl" style="background: var(--pastel-blue); margin: 0 auto 16px;">
          <el-icon size="32" style="color: var(--theme-primary);"><User /></el-icon>
        </div>
        <p class="empty-title">未找到客户</p>
        <p class="empty-text">请调整搜索条件或新增客户</p>
      </div>
    </div>

    <!-- Edit Dialog -->
    <el-dialog v-model="editDialogVisible" :title="isAdd ? '新增客户' : '编辑客户'" width="500px" class="glass-dialog">
      <el-form :model="editForm" label-position="top">
        <el-form-item label="姓名">
          <el-input v-model="editForm.name" placeholder="客户姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" placeholder="手机号码" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" placeholder="邮箱地址" />
        </el-form-item>
        <el-form-item label="来源">
          <el-input v-model="editForm.source" placeholder="客户来源" />
        </el-form-item>
        <el-form-item label="微信号">
          <el-input v-model="editForm.wechatId" placeholder="微信号" />
        </el-form-item>
        <el-form-item label="微信昵称">
          <el-input v-model="editForm.wechatNickname" placeholder="微信昵称" />
        </el-form-item>
        <el-form-item label="头像地址">
          <el-input v-model="editForm.avatarUrl" placeholder="头像图片地址" />
        </el-form-item>
        <el-form-item label="最近联系">
          <el-date-picker v-model="editForm.lastContactTime" type="datetime" placeholder="选择日期和时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="editForm.remark" type="textarea" placeholder="备注信息" :rows="3" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="editForm.tagIds" multiple placeholder="选择标签" style="width: 100%">
            <el-option v-for="tag in tagList" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Search, Plus, Download } from '@element-plus/icons-vue'
import { getCustomerList, searchCustomers, getCustomerTags, addCustomer, updateCustomer, deleteCustomer, getCustomerById } from '../api/customer.js'
import { getTagList } from '../api/tag.js'
// 注：SOP 功能前端已暂停使用，对应接口在后端保留（CustomerController.executeSopCoupon），
//     如需重新启用，只需 import { executeSopCoupon } from '../api/sop.js' 即可。
import { trackClick, trackPageEnter, trackPageLeave } from '@/utils/behaviorTracker'

const router = useRouter()

const customerList = ref([])
const tagList = ref([])
const searchKeyword = ref('')
const exporting = ref(false)
const expandedCustomerId = ref(null)
const editDialogVisible = ref(false)
const isAdd = ref(false)
const editForm = ref({
  id: null, name: '', phone: '', email: '', source: '',
  wechatId: '', wechatNickname: '', avatarUrl: '',
  lastContactTime: null, remark: '', tagIds: []
})

// 注：SOP 相关 state/handler/弹窗已下线（前端 UI 暂停使用），
//     后端接口在 CustomerController.executeSopCoupon 保留。
//     详见文件顶部 import 注释，恢复时按其说明反向操作即可。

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
      } catch {
        customer.tags = []
      }
    }
    customerList.value = data
  } catch (error) {
    console.error('获取客户列表失败:', error)
  }
}

const getScoreClass = (score) => {
  if (score === null || score === undefined) return 'score--gray'
  if (score >= 70) return 'score--green'
  if (score >= 40) return 'score--yellow'
  return 'score--red'
}

/**
 * 标签区滚轮事件：把垂直滚轮转换为横向滚动
 * 浏览器默认 wheel 事件只改 scrollTop，标签栏横向溢出需要手动接管
 */
const handleTagWheel = (e) => {
  if (!e.currentTarget) return
  // 只在能横向滚动时介入，避免覆盖其他场景
  if (e.currentTarget.scrollWidth <= e.currentTarget.clientWidth) return
  e.currentTarget.scrollLeft += e.deltaY
}

const handleSearch = () => fetchCustomers()
const handleReset = () => { searchKeyword.value = ''; fetchCustomers() }

const fetchTags = async () => {
  try {
    const data = await getTagList()
    tagList.value = data
  } catch (error) {
    console.error('获取标签列表失败:', error)
  }
}

const handleCardClick = (customer) => {
  expandedCustomerId.value = expandedCustomerId.value === customer.id ? null : customer.id
}

const handleAdd = () => {
  isAdd.value = true
  editForm.value = {
    id: null, name: '', phone: '', email: '', source: '',
    wechatId: '', wechatNickname: '', avatarUrl: '',
    lastContactTime: null, remark: '', tagIds: []
  }
  editDialogVisible.value = true
}

const handleEdit = async (customer) => {
  isAdd.value = false
  try {
    const data = await getCustomerById(customer.id)
    const tagIds = await getCustomerTags(customer.id)
    editForm.value = { ...data, tagIds: tagIds }
    editDialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载客户数据失败')
  }
}

const submitEdit = async () => {
  try {
    if (isAdd.value) {
      await addCustomer(editForm.value)
      ElMessage.success('客户添加成功')
    } else {
      await updateCustomer(editForm.value)
      ElMessage.success('客户更新成功')
    }
    editDialogVisible.value = false
    await fetchCustomers()
  } catch (error) {
    ElMessage.error(isAdd.value ? '添加客户失败' : '更新客户失败')
  }
}

const handleDelete = async (customer) => {
  try {
    await ElMessageBox.confirm(`确定删除客户"${customer.name}"吗？`, '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteCustomer(customer.id)
    ElMessage.success('客户已删除')
    if (expandedCustomerId.value === customer.id) expandedCustomerId.value = null
    await fetchCustomers()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除客户失败')
    }
  }
}

const handleExport = async () => {
  exporting.value = true
  try {
    const response = await fetch('/api/v1/customer/export', {
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      }
    })
    if (!response.ok) throw new Error('导出失败')

    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '客户数据.xlsx'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败: ' + (e.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

const handleAvatarError = (event) => { event.target.src = '' }

const goToDetail = (customer) => {
  trackClick(String(customer.id), 'customer_detail')
  router.push(`/customers/${customer.id}`)
}

onMounted(() => {
  fetchCustomers()
  fetchTags()
  trackPageEnter('customer_list')
})

onUnmounted(() => {
  trackPageLeave('customer_list')
})
</script>

<style scoped>
.customer-list {
  max-width: 1200px;
  margin: 0 auto;
}

/* Page Header */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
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

.header-actions {
  display: flex;
  gap: 8px;
}

/* Search Bar */
.search-bar {
  display: flex;
  gap: 12px;
  padding: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.search-bar :deep(.el-input) {
  flex: 1;
  min-width: 200px;
}

/* Customer Grid */
.customer-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
  /* dense 模式：让展开卡片占 2 行后，下方空位由后续客户补上 */
  grid-auto-flow: dense;
  /* 不写 align-items，默认 stretch：
   *   展开卡片 (grid-row: span 2) 撑高 row 1 / row 2，
   *   同 row 的 2/3/4/5 自动拉伸填空白，
   *   row 之间的 gap (20px) 保持不变。 */
}

@media (max-width: 640px) {
  .customer-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }
}

/* Customer Card */
.customer-card {
  padding: 20px;
  cursor: pointer;
  transition: var(--lab-transition);
}

/* 展开的卡片显式跨 2 行，配合 .customer-grid 的 grid-auto-flow: dense
   让后续卡片自动回填到 row 2。
   不设 align-self，继承 grid 默认的 stretch，
   让 1 自身拉伸填满 2 行总高度（row 1 + row 2） */
.customer-card--expanded {
  grid-row: span 2;
}

.customer-card:hover {
  transform: translateY(-2px);
}

.customer-card__header {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  margin-bottom: 14px;
}

.customer-avatar :deep(.el-avatar) {
  border: 2px solid var(--gray-200);
  background: var(--gray-100);
}

.customer-info {
  flex: 1;
  min-width: 0;
}

.customer-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-dark);
  margin-bottom: 4px;
}

.customer-meta {
  font-size: 12px;
  color: var(--gray-500);
}

.customer-score {
  flex-shrink: 0;
}

.score-circle {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  font-family: var(--font-mono);
}

.score--green {
  background: rgba(34, 197, 94, 0.15);
  color: var(--lab-success);
  border: 2px solid var(--lab-success);
}

.score--yellow {
  background: rgba(249, 115, 22, 0.15);
  color: var(--lab-warning);
  border: 2px solid var(--lab-warning);
}

.score--red {
  background: rgba(239, 68, 68, 0.15);
  color: var(--lab-danger);
  border: 2px solid var(--lab-danger);
}

.score--gray {
  background: var(--gray-100);
  color: var(--gray-400);
  border: 2px solid var(--gray-300);
}

.customer-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  /* 默认状态（折叠）：自然换行 */
}

/* 展开后的标签区域：
 * - 容器高度约 2 行 (52px)，让用户视觉上感觉"展开后能直接看两行"
 * - 标签禁止换行（nowrap），通过横向滚动查看更多
 * - 标签 flex-shrink: 0 保持完整可读，不被压缩成竖排
 * - 配合 wheel 监听，左右移动标签栏（CSS overscroll-behavior 平滑体验）
 */
.customer-tags--expanded {
  flex-wrap: nowrap;
  align-items: center;
  max-height: 52px;
  overflow-x: auto;
  overflow-y: hidden;
  padding: 2px 0;
  /* Firefox */
  scrollbar-width: thin;
  scrollbar-color: var(--gray-300) transparent;
}

/* Webkit 滚动条美化 */
.customer-tags--expanded::-webkit-scrollbar {
  height: 4px;
}
.customer-tags--expanded::-webkit-scrollbar-track {
  background: transparent;
}
.customer-tags--expanded::-webkit-scrollbar-thumb {
  background: var(--gray-300);
  border-radius: 2px;
}
.customer-tags--expanded::-webkit-scrollbar-thumb:hover {
  background: var(--gray-400);
}

.customer-tags--expanded :deep(.el-tag) {
  flex-shrink: 0;
  white-space: nowrap;
}

.more-tags {
  font-size: 11px;
  color: var(--gray-400);
  font-weight: 500;
  flex-shrink: 0;
}

.customer-card__detail {
  margin-top: 16px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.detail-label {
  font-size: 10px;
  font-weight: 600;
  color: var(--gray-400);
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.detail-value {
  font-size: 13px;
  color: var(--gray-700);
  font-weight: 500;
}

.detail-remark {
  margin-bottom: 16px;
}

.detail-remark p {
  font-size: 13px;
  color: var(--gray-600);
  margin-top: 4px;
  line-height: 1.5;
}

.customer-actions {
  display: flex;
  flex-wrap: wrap;       /* 卡片窄时按钮自动换行，不超出边界 */
  justify-content: space-between;  /* 三按钮：左 / 中 / 右 */
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid var(--gray-100);
}

.customer-actions :deep(.el-button) {
  /* 按钮在窄列中允许缩小并保持可读 */
  flex: 0 1 auto;
  min-width: 0;
}

.customer-actions :deep(.el-button + .el-button) {
  margin-left: 0;       /* 覆盖 Element Plus 默认 margin，交给 gap 控间距 */
}

/* Empty State */
.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
}

.empty-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--gray-700);
  margin-bottom: 8px;
}

.empty-text {
  font-size: 13px;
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

.btn-default {
  background: var(--glass-bg-light);
  border: 1px solid var(--gray-200);
  color: var(--gray-700);
}

.btn-default:hover {
  background: rgba(255, 255, 255, 0.9);
  border-color: var(--gray-300);
  color: var(--color-dark);
}

/* Glass Dialog */
.glass-dialog :deep(.el-dialog) {
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur-lg);
  -webkit-backdrop-filter: var(--glass-blur-lg);
}

@media (max-width: 540px) {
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

@media (max-width: 540px) {
  .glass-dialog :deep(.el-dialog__header) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__body) {
  padding: 28px;
}

@media (max-width: 540px) {
  .glass-dialog :deep(.el-dialog__body) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__footer) {
  padding: 20px 28px;
  border-top: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
}

@media (max-width: 540px) {
  .glass-dialog :deep(.el-dialog__footer) {
    padding: 16px;
  }
}

/* Customer card mobile padding */
@media (max-width: 640px) {
  .customer-card {
    padding: 16px;
  }

  .search-bar {
    padding: 12px;
  }
}
</style>

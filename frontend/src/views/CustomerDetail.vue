<template>
  <div class="customer-detail">
    <!-- Loading -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <template v-else-if="customer">
      <!-- Header -->
      <div class="detail-header glass-card">
        <div class="header-left">
          <el-button v-if="!embedded" size="small" @click="goBack" class="btn-default">
            <el-icon><ArrowLeft /></el-icon> 返回
          </el-button>
          <div class="customer-title">
            <h1>{{ customer.name || '未命名客户' }}</h1>
            <span class="customer-id">#{{ customer.id }}</span>
          </div>
        </div>
        <div class="header-right">
          <el-button type="primary" size="small" @click="handleImportTransaction" :loading="importing">
            <el-icon><Upload /></el-icon> 导入交易数据
          </el-button>

          <!-- SOP 运营建议 -->
          <el-button
            type="warning"
            size="small"
            style="margin-left: 8px;"
            @click="sopDialogVisible = true"
          >
            <el-icon><Connection /></el-icon> SOP 建议
          </el-button>

          <!-- 模拟支付：仅开发环境可见（import.meta.env.DEV=true 表示 vite dev 模式） -->
          <el-button
            v-if="isDev"
            type="success"
            size="small"
            style="margin-left: 8px;"
            @click="handleMockPay"
            :loading="mockPaying"
          >
            <el-icon><Money /></el-icon> 模拟支付
          </el-button>
        </div>
      </div>

      <!-- AI Insight Panel -->
      <CustomerInsightPanel
        :customer-id="customerId"
        :intimacy-score="customer.intimacyScore"
        :last-contact-time="customer.lastContactTime"
        class="mb-4"
      />

      <!-- Basic Info Cards -->
      <div class="info-grid">
        <div class="info-card glass-card">
          <div class="info-label">累计成交金额</div>
          <div class="info-value info-value--money">¥{{ formatMoney(customer.dealAmount) }}</div>
        </div>
        <div class="info-card glass-card">
          <div class="info-label">复购次数</div>
          <div class="info-value">{{ customer.rebuyCount ?? 0 }} 次</div>
        </div>
        <div class="info-card glass-card">
          <div class="info-label">亲密度评分</div>
          <div class="info-value" :class="getScoreClass(customer.intimacyScore)">
            {{ customer.intimacyScore ?? '--' }}
          </div>
        </div>
        <div class="info-card glass-card">
          <div class="info-label">最近成交</div>
          <div class="info-value">{{ formatTime(customer.lastDealTime) || '暂无' }}</div>
        </div>
      </div>

      <!-- Tabs -->
      <el-tabs v-model="activeTab" class="detail-tabs">
        <el-tab-pane label="基本信息" name="info">
          <div class="tab-content glass-card">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="手机号">{{ customer.phone || '-' }}</el-descriptions-item>
              <el-descriptions-item label="邮箱">{{ customer.email || '-' }}</el-descriptions-item>
              <el-descriptions-item label="来源">{{ customer.source || '-' }}</el-descriptions-item>
              <el-descriptions-item label="微信号">{{ customer.wechatId || '-' }}</el-descriptions-item>
              <el-descriptions-item label="微信昵称">{{ customer.wechatNickname || '-' }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ genderLabel }}</el-descriptions-item>
              <el-descriptions-item label="最近联系" :span="2">{{ formatTime(customer.lastContactTime) || '-' }}</el-descriptions-item>
              <el-descriptions-item label="备注" :span="2">{{ customer.remark || '-' }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </el-tab-pane>

        <el-tab-pane label="AI 话术" name="ai-script">
          <div class="tab-content glass-card">
            <AiScriptAssistant :customer-id="customerId" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="AI 商机雷达" name="ai-radar">
          <div class="tab-content glass-card">
            <OpportunityRadarPanel :customer-id="customerId" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="行为轨迹" name="tracks">
          <div class="tab-content glass-card">
            <div class="tab-header">
              <span class="section-title">行为轨迹</span>
              <el-button size="small" @click="fetchTracks" :loading="tracksLoading">刷新</el-button>
            </div>
            <BehaviorTimeline :tracks="tracks" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <!-- Not Found -->
    <div v-else class="empty-state">
      <el-empty description="客户不存在或无权访问" />
    </div>

    <!-- Import Dialog -->
    <el-dialog v-model="importDialogVisible" title="导入交易数据" width="450px" class="glass-dialog">
      <div class="import-hint">
        <el-alert title="Excel 格式要求" type="info" :closable="false" show-icon>
          <template #default>
            <p>第一列：客户姓名（必填）</p>
            <p>第二列：手机号（选填）</p>
            <p>第三列：成交金额（选填）</p>
            <p>第四列：复购次数（选填）</p>
          </template>
        </el-alert>
      </div>
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        :on-exceed="() => ElMessage.warning('只能上传一个文件')"
        drag
      >
        <el-icon size="40"><Upload /></el-icon>
        <div class="el-upload__text">拖拽文件到此处，或 <em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">仅支持 .xlsx / .xls 格式</div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitImport" :loading="importing">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- SOP 运营建议弹窗 -->
    <CustomerSopModal v-model="sopDialogVisible" :customer-id="customerId" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Upload, Money, Connection } from '@element-plus/icons-vue'
import { getCustomerById, importTransaction, getCustomerTracks, mockPayCallback } from '@/api/customer'
import BehaviorTimeline from '@/components/customer/BehaviorTimeline.vue'
import CustomerInsightPanel from '@/components/ai/CustomerInsightPanel.vue'
import CustomerSopModal from '@/components/customer/CustomerSopModal.vue'
import AiScriptAssistant from '@/components/ai/AiScriptAssistant.vue'
import OpportunityRadarPanel from '@/components/ai/OpportunityRadarPanel.vue'

// Vite 内建环境变量：true 表示 npm run dev 模式，false 表示 vite build 后的产物
const isDev = import.meta.env.DEV

const props = defineProps({
  customerId: {
    type: [Number, String],
    default: null
  },
  embedded: {
    type: Boolean,
    default: false
  }
})

const route = useRoute()
const router = useRouter()

const customerId = computed(() => props.embedded ? Number(props.customerId) : Number(route.params.id))
const customer = ref(null)

// 监听 customerId 变化：在嵌入式 drawer 模式下，
// 同一组件实例会被复用，必须重新拉数据
watch(customerId, (newId, oldId) => {
  if (newId && newId !== oldId) {
    activeTab.value = 'info'
    fetchCustomer()
    fetchTracks()
  }
})
const loading = ref(true)
const activeTab = ref('info')

// Tracks
const tracks = ref([])
const tracksLoading = ref(false)

// Import
const importDialogVisible = ref(false)
const importing = ref(false)
const selectedFile = ref(null)

// SOP
const sopDialogVisible = ref(false)
const uploadRef = ref(null)

// Mock Pay（仅开发环境可见）
const mockPaying = ref(false)

const genderLabel = computed(() => {
  const g = customer.value?.gender
  if (g === 1) return '男'
  if (g === 2) return '女'
  return '未知'
})

const formatMoney = (val) => {
  if (val == null || val === 0) return '0.00'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const d = new Date(timeStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const getScoreClass = (score) => {
  if (score == null) return 'score--gray'
  if (score >= 70) return 'score--green'
  if (score >= 40) return 'score--yellow'
  return 'score--red'
}

const fetchCustomer = async () => {
  loading.value = true
  try {
    customer.value = await getCustomerById(customerId.value)
  } catch (e) {
    console.error('获取客户详情失败:', e)
    customer.value = null
  } finally {
    loading.value = false
  }
}

const fetchTracks = async () => {
  tracksLoading.value = true
  try {
    tracks.value = await getCustomerTracks(customerId.value)
  } catch (e) {
    console.error('获取行为轨迹失败:', e)
    tracks.value = []
  } finally {
    tracksLoading.value = false
  }
}

const handleImportTransaction = () => {
  selectedFile.value = null
  importDialogVisible.value = true
}

const handleFileChange = (file) => {
  selectedFile.value = file.raw
}

const submitImport = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  importing.value = true
  try {
    const result = await importTransaction(selectedFile.value)
    ElMessage.success(`导入完成：成功 ${result.successCount} 条，失败 ${result.errorCount} 条`)
    importDialogVisible.value = false
    await fetchCustomer()
    await fetchTracks()
  } catch (e) {
    ElMessage.error('导入失败: ' + (e.message || '未知错误'))
  } finally {
    importing.value = false
  }
}

const goBack = () => {
  router.push('/customers')
}

/**
 * 模拟支付回调（仅开发环境）
 * 弹窗输入金额后，调用 /api/v1/mock-pay/notify，
 * 成功后刷新客户详情与行为轨迹。
 */
const handleMockPay = async () => {
  if (!customer.value?.wechatId) {
    ElMessage.warning('该客户未关联微信 OpenID，无法模拟支付')
    return
  }

  try {
    const { value } = await ElMessageBox.prompt(
      '请输入模拟支付金额（单位：元）',
      '模拟支付回调',
      {
        confirmButtonText: '确认支付',
        cancelButtonText: '取消',
        inputPattern: /^(0|[1-9]\d*)(\.\d{1,2})?$/,
        inputErrorMessage: '请输入合法的正数金额（最多两位小数）',
        inputPlaceholder: '例如：199.99'
      }
    )

    const amountYuan = parseFloat(value)
    if (Number.isNaN(amountYuan) || amountYuan <= 0) {
      ElMessage.error('金额无效')
      return
    }

    mockPaying.value = true
    const message = await mockPayCallback({
      openid: customer.value.wechatId,
      totalFee: Math.round(amountYuan * 100),  // 元 → 分
      outTradeNo: 'MOCK' + Date.now()
    })
    ElMessage.success(typeof message === 'string' ? message : '模拟支付成功')
    await fetchCustomer()
    await fetchTracks()
  } catch (e) {
    // ElMessageBox 取消时返回 'cancel' / 'close'，不视为错误
    if (e === 'cancel' || e === 'close') return
    ElMessage.error('模拟支付失败: ' + (e?.message || '未知错误'))
  } finally {
    mockPaying.value = false
  }
}

onMounted(() => {
  fetchCustomer()
  fetchTracks()
})
</script>

<style scoped>
.customer-detail {
  max-width: 1000px;
  margin: 0 auto;
}

.loading-state {
  padding: 40px;
}

/* Header */
.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.customer-title h1 {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-dark);
  margin: 0;
}

.customer-id {
  font-size: 12px;
  color: var(--gray-400);
  font-family: var(--font-mono);
}

/* Info Grid */
.info-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

@media (max-width: 768px) {
  .info-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.info-card {
  padding: 16px;
  text-align: center;
}

.info-label {
  font-size: 12px;
  color: var(--gray-500);
  margin-bottom: 8px;
}

.info-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-dark);
  font-family: var(--font-mono);
}

.info-value--money {
  color: #e6a23c;
}

.score--green { color: #22c55e; }
.score--yellow { color: #f59e0b; }
.score--red { color: #ef4444; }
.score--gray { color: var(--gray-400); }

/* Tabs */
.detail-tabs {
  margin-bottom: 24px;
}

.tab-content {
  padding: 20px;
}

.tab-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-dark);
}

/* Import */
.import-hint {
  margin-bottom: 16px;
}

.import-hint p {
  margin: 2px 0;
  font-size: 13px;
}

/* Empty */
.empty-state {
  padding: 60px 0;
}

.mb-4 {
  margin-bottom: 16px;
}

/* Buttons */
.btn-default {
  background: var(--glass-bg-light);
  border: 1px solid var(--gray-200);
  color: var(--gray-700);
}

.btn-default:hover {
  background: rgba(255, 255, 255, 0.9);
  border-color: var(--gray-300);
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

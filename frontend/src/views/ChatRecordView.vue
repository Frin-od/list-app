<template>
  <div class="chat-container">
    <div
      class="left-panel"
      :class="{ 'mobile-hidden': showChat && isMobile }"
    >
      <div class="panel-header">
        <span>客户列表</span>
        <el-button
          type="primary"
          size="small"
          @click="goToCustomer"
        >
          返回客户管理
        </el-button>
      </div>
      <div class="customer-list-area">
        <div
          v-for="customer in customerList"
          :key="customer.id"
          class="customer-card"
          :class="{ active: selectedCustomerId === customer.id }"
          @click="selectCustomer(customer)"
        >
          <div class="card-main">
            <div class="avatar-section">
              <el-avatar
                :size="50"
                :src="customer.avatarUrl"
              >
                <el-icon><User /></el-icon>
              </el-avatar>
            </div>
            <div class="info-section">
              <div class="top-row">
                <span class="customer-name">{{ customer.name || '未命名' }}</span>
                <span class="wechat-id" v-if="customer.wechatId">{{ customer.wechatId }}</span>
              </div>
              <div class="tags-row" v-if="customer.tags && customer.tags.length > 0">
                <el-tag
                  v-for="tag in customer.tags.slice(0, 3)"
                  :key="tag.id"
                  :style="{ backgroundColor: tag.color, color: '#fff', borderColor: tag.color }"
                  size="small"
                >
                  {{ tag.name }}
                </el-tag>
                <span v-if="customer.tags.length > 3" class="more-tags">+{{ customer.tags.length - 3 }}</span>
              </div>
              <div class="tags-row" v-else>
                <span class="no-tags">暂无标签</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div
      class="resize-handle"
      @mousedown="handleMouseDown"
    />

    <div class="right-panel" :class="{ 'mobile-show': showChat && isMobile }">
      <div class="panel-header">
        <el-icon v-if="isMobile" class="back-btn" @click="goBack"><ArrowLeft /></el-icon>
        <span v-if="selectedCustomer">
          与 {{ selectedCustomer.name }} 的聊天记录
        </span>
        <span v-else>
          请从左侧选择客户
        </span>
      </div>

      <div class="chat-area">
        <div v-if="!selectedCustomer" class="empty-state">
          <el-icon :size="80"><ChatDotRound /></el-icon>
          <div class="empty-text">请从左侧选择客户</div>
        </div>

        <div v-else-if="isLoading" class="empty-state">
          <div class="loading-text">加载中...</div>
        </div>

        <div v-else-if="chatRecords.length === 0" class="empty-state">
          <el-icon :size="80"><Document /></el-icon>
          <div class="empty-text">暂未导入聊天记录</div>
        </div>

        <div v-else class="chat-list">
          <div class="chat-message-simple">
            <div class="message-bubble full-width">
              <pre>{{ chatContent }}</pre>
            </div>
          </div>
        </div>
      </div>

      <div class="action-bar">
        <el-upload
          action="#"
          :auto-upload="false"
          :show-file-list="false"
          :on-change="handleFileChange"
          accept=".txt"
        >
          <el-button type="primary">
            <el-icon><Upload /></el-icon>
            导入 TXT
          </el-button>
        </el-upload>
        <el-button v-if="chatRecords.length > 0" type="warning" @click="clearChatRecords" style="margin-left: 8px;">
          清空
        </el-button>
        <el-button v-if="chatRecords.length > 0" type="success" @click="handleAiSuggestTags" :loading="aiLoading" style="margin-left: 8px;">
          <el-icon><MagicStick /></el-icon>
          AI
        </el-button>

        <!-- Mock 模式开关 -->
        <div class="mock-toggle" style="margin-left: 16px; display: flex; align-items: center; gap: 8px;">
          <span style="font-size: 12px; color: #909399;">{{ mockModeText }}</span>
          <el-switch
            v-model="mockEnabled"
            @change="handleToggleMock"
            size="small"
            :loading="false"
          />
        </div>
      </div>

      <div v-if="aiAnalyzing" class="ai-analyzing-card">
        <el-icon :size="40" class="analyzing-icon"><Loading /></el-icon>
        <div class="analyzing-text">AI 正在分析聊天记录，请稍候...</div>
        <el-button type="primary" size="small" @click="refreshSuggestion" style="margin-top: 12px;">
          刷新查看结果
        </el-button>
      </div>

      <!-- AI 打标结果弹窗（双通道：现有标签 + 新发现标签） -->
      <AiTagModal
        :visible="showAiModal"
        :suggestion="aiSuggestion"
        @saved="handleSuggestionSaved"
        @cancel="handleCancelModal"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { User, ChatDotRound, Document, Upload, MagicStick, Refresh, Loading, ArrowLeft } from '@element-plus/icons-vue';
import { useRouter } from 'vue-router';
import { getCustomerList, getCustomerTags, getAiMockStatus, toggleAiMock } from '../api/customer.js';
import { getTagList } from '../api/tag.js';
import AiTagModal from '../components/ai/AiTagModal.vue';

const router = useRouter();

const customerList = ref([]);
const tagList = ref([]);
const selectedCustomerId = ref(null);
const selectedCustomer = ref(null);
const chatRecords = ref([]);
const isLoading = ref(false);
const aiLoading = ref(false);
const rejectLoading = ref(false);
const aiSuggestion = ref(null);
const aiAnalyzing = ref(false);
const showAiModal = ref(false);
const mockEnabled = ref(false);
const mockModeText = computed(() => mockEnabled.value ? '模拟模式' : '真实API');
const chatContent = computed(() => {
  return chatRecords.value.map(r => r.content).join('\n\n');
});

const isMobile = ref(window.innerWidth <= 768);
const showChat = ref(false);
const leftWidth = ref(320);
const isDragging = ref(false);

const handleResize = () => {
  isMobile.value = window.innerWidth <= 768;
  if (!isMobile.value) {
    showChat.value = false;
  }
};

onMounted(() => {
  window.addEventListener('resize', handleResize);
  fetchTags();
  fetchCustomers();
  fetchMockStatus();
});

onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
});

const getAuthHeaders = () => {
  const token = localStorage.getItem('token');
  if (token) {
    return { 'Content-Type': 'application/json', 'Authorization': `Bearer ${token}` };
  }
  return { 'Content-Type': 'application/json' };
};

const fetchCustomers = async () => {
  try {
    const data = await getCustomerList();
    for (const customer of data) {
      try {
        const tagIds = await getCustomerTags(customer.id);
        customer.tags = tagList.value.filter(tag => tagIds.includes(tag.id));
      } catch (error) {
        customer.tags = [];
      }
    }
    customerList.value = data;
  } catch (error) {
    console.error('获取客户列表失败:', error);
  }
};

const fetchTags = async () => {
  try {
    const data = await getTagList();
    tagList.value = data;
  } catch (error) {
    console.error('获取标签列表失败:', error);
  }
};

// 获取 Mock 模式状态
const fetchMockStatus = async () => {
  try {
    const res = await getAiMockStatus();
    mockEnabled.value = res.mockEnabled;
  } catch (error) {
    console.error('获取Mock模式状态失败:', error);
  }
};

// 切换 Mock 模式
const handleToggleMock = async (val) => {
  try {
    const res = await toggleAiMock(val);
    mockEnabled.value = res.mockEnabled;
    ElMessage.success(res.message || (val ? '已开启模拟模式' : '已切换到真实API'));
  } catch (error) {
    mockEnabled.value = !val;
    console.error('切换Mock模式失败:', error);
    ElMessage.error('切换失败');
  }
};

const selectCustomer = async (customer) => {
  console.log('选择客户:', customer);
  selectedCustomerId.value = customer.id;
  selectedCustomer.value = customer;
  chatRecords.value = [];
  aiSuggestion.value = null;
  aiAnalyzing.value = false;
  showAiModal.value = false;
  isLoading.value = true;

  if (isMobile.value) {
    showChat.value = true;
  }

  try {
    console.log('请求聊天记录，客户ID:', customer.id);
    const response = await fetch(`/api/v1/chat/list?customerId=${customer.id}`, {
      headers: getAuthHeaders()
    });
    const result = await response.json();
    console.log('API响应:', result);
    if (result.code === 200) {
      chatRecords.value = result.data;
      console.log('聊天记录数量:', chatRecords.value.length);
    }
  } catch (error) {
    console.error('获取聊天记录失败:', error);
  } finally {
    isLoading.value = false;
  }

  try {
    const suggestionResponse = await fetch(`/api/v1/ai/suggestion?customerId=${customer.id}`, {
      headers: getAuthHeaders()
    });
    const suggestionResult = await suggestionResponse.json();
    if (suggestionResult.code === 200 && suggestionResult.data) {
      aiSuggestion.value = suggestionResult.data;
    }
  } catch (error) {
    console.error('获取AI建议失败:', error);
  }
};

const goBack = () => {
  showChat.value = false;
};

const handleFileChange = async (file) => {
  if (!selectedCustomerId.value) {
    ElMessage.error('请先选择一个客户');
    return;
  }

  try {
    const formData = new FormData();
    formData.append('file', file.raw);
    formData.append('customerId', selectedCustomerId.value);
    formData.append('wechatId', selectedCustomer.value.wechatId || '');

    const token = localStorage.getItem('token');
    const headers = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const response = await fetch('/api/v1/chat/import-txt', {
      method: 'POST',
      headers,
      body: formData
    });
    const result = await response.json();
    if (result.code === 200) {
      ElMessage.success(`成功导入 ${result.data.importCount} 条聊天记录`);
      selectCustomer(selectedCustomer.value);
    } else {
      ElMessage.error(result.message || '导入失败');
    }
  } catch (error) {
    console.error('导入失败:', error);
    ElMessage.error('导入失败');
  }
};

const clearChatRecords = async () => {
  if (!selectedCustomerId.value) return;

  try {
    await ElMessageBox.confirm('确定要清空该客户的聊天记录吗？', '确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
    const response = await fetch(`/api/v1/chat/list?customerId=${selectedCustomerId.value}`, {
      method: 'DELETE',
      headers: getAuthHeaders()
    });
    const result = await response.json();
    if (result.code === 200) {
      ElMessage.success('清空成功');
      selectCustomer(selectedCustomer.value);
    } else {
      ElMessage.error(result.message || '清空失败');
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('清空失败:', error);
      ElMessage.error('清空失败');
    }
  }
};

const goToCustomer = () => {
  router.push('/customer');
};

const handleAiSuggestTags = async () => {
  if (!selectedCustomerId.value) {
    ElMessage.error('请先选择一个客户');
    return;
  }

  aiLoading.value = true;
  aiAnalyzing.value = true;
  try {
    const response = await fetch('/api/v1/ai/suggest-tags', {
      method: 'POST',
      headers: getAuthHeaders(),
      body: JSON.stringify({ customer_id: selectedCustomerId.value })
    });
    const result = await response.json();
    if (result.code === 200) {
      ElMessage.success('AI 分析任务已提交，请稍后查看');
      startPolling();
    } else {
      ElMessage.error(result.message || 'AI 分析失败');
      aiAnalyzing.value = false;
    }
  } catch (error) {
    console.error('AI 分析失败:', error);
    ElMessage.error('AI 分析失败');
    aiAnalyzing.value = false;
  } finally {
    aiLoading.value = false;
  }
};

let pollingTimer = null;

const startPolling = () => {
  if (pollingTimer) clearInterval(pollingTimer);
  pollingTimer = setInterval(async () => {
    if (!selectedCustomerId.value) {
      clearInterval(pollingTimer);
      return;
    }
    try {
      const response = await fetch(`/api/v1/ai/suggestion?customerId=${selectedCustomerId.value}`, {
        headers: getAuthHeaders()
      });
      const result = await response.json();
      if (result.code === 200 && result.data) {
        aiSuggestion.value = result.data;
        aiAnalyzing.value = false;
        showAiModal.value = true;
        ElMessage.success('AI 分析完成，请查看并确认标签');
        clearInterval(pollingTimer);
      }
    } catch (error) {
      console.error('轮询AI建议失败:', error);
    }
  }, 3000);

  setTimeout(() => {
    if (pollingTimer) {
      clearInterval(pollingTimer);
      aiAnalyzing.value = false;
    }
  }, 60000);
};

const refreshSuggestion = async () => {
  if (!selectedCustomerId.value) return;

  try {
    const response = await fetch(`/api/v1/ai/suggestion?customerId=${selectedCustomerId.value}`, {
      headers: getAuthHeaders()
    });
    const result = await response.json();
    if (result.code === 200 && result.data) {
      aiSuggestion.value = result.data;
      aiAnalyzing.value = false;
      ElMessage.success('已获取到 AI 建议');
    } else {
      ElMessage.info('暂无 AI 建议，AI 可能仍在分析中');
    }
  } catch (error) {
    console.error('获取建议失败:', error);
    ElMessage.error('获取建议失败');
  }
};

const handleSuggestionSaved = () => {
  showAiModal.value = false;
  aiSuggestion.value.status = 'ACCEPTED';
  // 刷新客户列表以更新标签显示
  fetchCustomers();
};

const handleCancelModal = () => {
  showAiModal.value = false;
};

const handleRejectSuggestion = async () => {
  if (!aiSuggestion.value) return;

  rejectLoading.value = true;
  try {
    const suggestionId = aiSuggestion.value.suggestion_id || aiSuggestion.value.id;
    if (!suggestionId) {
      ElMessage.error('建议ID为空，请重试');
      return;
    }
    const response = await fetch('/api/v1/ai/suggestion/action', {
      method: 'POST',
      headers: getAuthHeaders(),
      body: JSON.stringify({ suggestion_id: suggestionId, action: 'REJECT' })
    });
    const result = await response.json();
    if (result.code === 200) {
      ElMessage.info('已拒绝 AI 建议');
      aiSuggestion.value.status = 'REJECTED';
    } else {
      ElMessage.error(result.message || '拒绝失败');
    }
  } catch (error) {
    console.error('拒绝失败:', error);
    ElMessage.error('拒绝失败');
  } finally {
    rejectLoading.value = false;
  }
};

const handleMouseDown = (e) => {
  isDragging.value = true;
  document.addEventListener('mousemove', handleMouseMove);
  document.addEventListener('mouseup', handleMouseUp);
};

const handleMouseMove = (e) => {
  if (!isDragging.value) return;
  let newWidth = e.clientX - document.querySelector('.chat-container').offsetLeft;
  const maxWidth = window.innerWidth / 2;
  if (newWidth < 280) newWidth = 280;
  if (newWidth > maxWidth) newWidth = maxWidth;
  leftWidth.value = newWidth;
};

const handleMouseUp = () => {
  isDragging.value = false;
  document.removeEventListener('mousemove', handleMouseMove);
  document.removeEventListener('mouseup', handleMouseUp);
};
</script>

<style scoped>
.chat-container {
  display: flex;
  height: calc(100vh - 60px);
  background-color: #f5f7fa;
  position: relative;
}

.left-panel {
  background-color: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: transform 0.3s ease;
}

@media (max-width: 768px) {
  .left-panel {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    width: 100% !important;
    z-index: 10;
  }
  
  .left-panel.mobile-hidden {
    transform: translateX(-100%);
  }
}

.panel-header {
  height: 60px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px;
  border-bottom: 1px solid #e4e7ed;
  font-weight: 500;
}

@media (max-width: 768px) {
  .panel-header {
    padding: 0 12px;
    font-size: 0.9375rem;
  }
}

.customer-list-area {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.customer-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.customer-card:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transform: translateY(-1px);
}

.customer-card.active {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.card-main {
  display: flex;
  gap: 12px;
}

.avatar-section {
  flex-shrink: 0;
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
  gap: 8px;
}

.customer-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.wechat-id {
  font-size: 13px;
  color: #606266;
  flex-shrink: 0;
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  align-items: center;
}

.more-tags {
  font-size: 11px;
  color: #909399;
}

.no-tags {
  color: #c0c4cc;
  font-size: 12px;
}

.resize-handle {
  width: 4px;
  background-color: #e4e7ed;
  cursor: ew-resize;
  transition: background-color 0.2s;
}

.resize-handle:hover {
  background-color: #409eff;
}

@media (max-width: 768px) {
  .resize-handle {
    display: none;
  }
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  overflow: hidden;
  transition: transform 0.3s ease;
}

@media (max-width: 768px) {
  .right-panel {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    transform: translateX(100%);
    z-index: 20;
  }
  
  .right-panel.mobile-show {
    transform: translateX(0);
  }
}

.back-btn {
  font-size: 20px;
  cursor: pointer;
  margin-right: 12px;
  padding: 4px;
}

.back-btn:hover {
  color: #409eff;
}

.chat-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

@media (max-width: 768px) {
  .chat-area {
    padding: 12px;
    padding-bottom: 140px;
  }
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: #909399;
}

@media (max-width: 768px) {
  .empty-state .el-icon {
    font-size: 60px !important;
  }
}

.loading-text {
  font-size: 16px;
}

.empty-text {
  font-size: 16px;
}

.chat-list {
  flex: 1;
}

.chat-message-simple {
  margin-bottom: 16px;
}

.message-bubble.full-width {
  width: 100%;
  padding: 16px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.message-bubble.full-width pre {
  margin: 0;
  white-space: pre-wrap;
  font-family: inherit;
  line-height: 1.8;
  color: #303133;
}

.action-bar {
  padding: 12px 16px;
  background-color: #fff;
  border-top: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 768px) {
  .action-bar {
    position: fixed;
    bottom: 60px;
    left: 0;
    right: 0;
    padding: 10px 12px;
    box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
    z-index: 15;
  }
  
  .action-bar .el-button {
    min-height: 44px;
  }
}

.ai-analyzing-card {
  margin: 12px;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  border-left: 4px solid #e6a23c;
  text-align: center;
  position: relative;
  z-index: 25;
}

@media (max-width: 768px) {
  .ai-analyzing-card {
    margin-bottom: 120px;
  }
}

.analyzing-icon {
  color: #e6a23c;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.analyzing-text {
  margin-top: 12px;
  font-size: 15px;
  color: #606266;
}

</style>

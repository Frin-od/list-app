<template>
  <div class="simulation-view">
    <el-row :gutter="20">
      <el-col :xs="24" :sm="16">
        <el-card>
          <template #header>
            <span>营销沙盘推演</span>
          </template>

          <el-form label-width="100px">
            <el-form-item label="目标客户">
              <el-select
                v-model="selectedCustomerId"
                filterable
                placeholder="请选择客户"
                style="width: 100%"
              >
                <el-option
                  v-for="c in customerList"
                  :key="c.id"
                  :label="`${c.name || '未命名'} (${c.phone || '无电话'})`"
                  :value="c.id"
                />
              </el-select>
            </el-form-item>

            <el-form-item label="消息内容">
              <el-input
                v-model="message"
                type="textarea"
                :rows="4"
                placeholder="输入要模拟发送的消息内容..."
                maxlength="500"
                show-word-limit
              />
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                @click="handleSimulate"
                :loading="loading"
                :disabled="!selectedCustomerId || !message"
              >
                开始推演
              </el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>

          <!-- 推演结果 -->
          <div v-if="result" class="result-panel">
            <el-divider />
            <h3 class="result-title">推演结果</h3>

            <div class="result-metrics">
              <div class="metric">
                <div class="metric-value" style="color: #409eff">{{ result.openRate }}%</div>
                <div class="metric-label">预计打开率</div>
                <el-progress :percentage="result.openRate" :stroke-width="16" color="#409eff" />
              </div>
              <div class="metric">
                <div class="metric-value" style="color: #67c23a">{{ result.replyRate }}%</div>
                <div class="metric-label">预计回复率</div>
                <el-progress :percentage="result.replyRate" :stroke-width="16" color="#67c23a" />
              </div>
            </div>

            <div v-if="result.customerTags && result.customerTags.length > 0" class="result-tags">
              <span class="tag-label">客户标签：</span>
              <el-tag
                v-for="tag in result.customerTags"
                :key="tag"
                size="small"
                style="margin-right: 4px"
              >
                {{ tag }}
              </el-tag>
            </div>

            <div v-if="result.simulated" class="result-hint">
              <el-alert type="info" :closable="false" show-icon>
                <template #title>
                  此为模拟推演结果，未发送真实消息
                </template>
              </el-alert>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getCustomerList } from '@/api/customer'
import { simulateSend } from '@/api/simulation'

const customerList = ref([])
const selectedCustomerId = ref(null)
const message = ref('')
const loading = ref(false)
const result = ref(null)

const fetchCustomers = async () => {
  try {
    customerList.value = await getCustomerList()
  } catch (error) {
    ElMessage.error('获取客户列表失败')
  }
}

const handleSimulate = async () => {
  loading.value = true
  result.value = null
  try {
    result.value = await simulateSend(selectedCustomerId.value, message.value)
    ElMessage.success('推演完成')
  } catch (error) {
    ElMessage.error('推演失败')
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  selectedCustomerId.value = null
  message.value = ''
  result.value = null
}

onMounted(fetchCustomers)
</script>

<style scoped>
.simulation-view {
  padding: 0;
}

.result-panel {
  margin-top: 16px;
}

.result-title {
  margin: 0 0 16px 0;
  font-size: 16px;
}

.result-metrics {
  display: flex;
  gap: 24px;
  margin-bottom: 20px;
}

@media (max-width: 480px) {
  .result-metrics {
    flex-direction: column;
    gap: 16px;
  }
}

.metric {
  flex: 1;
}

.metric-value {
  font-size: 36px;
  font-weight: bold;
}

.metric-label {
  font-size: 14px;
  color: #909399;
  margin: 8px 0;
}

.result-tags {
  margin-bottom: 16px;
}

.tag-label {
  font-size: 14px;
  color: #606266;
  margin-right: 8px;
}

.result-hint {
  margin-top: 12px;
}
</style>

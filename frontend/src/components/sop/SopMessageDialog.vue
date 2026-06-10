<template>
  <el-dialog
    :model-value="visible"
    :title="title"
    width="640px"
    :close-on-click-modal="false"
    @close="handleCancel"
    class="sop-message-dialog"
  >
    <!-- 步骤信息卡（指导方针：给销售看的步骤本身） -->
    <div v-if="preview" class="step-info glass-card">
      <div class="info-row">
        <el-tag :type="stageTagType" size="small" effect="dark">{{ preview.stageLabel || '未知阶段' }}</el-tag>
        <el-tag size="small" type="info">{{ preview.actionTypeLabel || '消息' }}</el-tag>
        <el-tag v-if="preview.priorityLabel" size="small" :type="priorityTagType">{{ preview.priorityLabel }}</el-tag>
      </div>
      <div class="step-title">{{ preview.stepTitle }}</div>
      <p v-if="preview.stepDescription" class="step-desc">{{ preview.stepDescription }}</p>
      <div v-if="preview.customer" class="customer-info">
        <span>客户：</span>
        <strong>{{ preview.customer.name }}</strong>
        <span v-if="preview.customer.phone" class="phone">（{{ preview.customer.phone }}）</span>
        <span v-if="isMessage && !preview.externalUserid" class="warn-text">⚠ 该客户未关联企业微信 external_userid</span>
      </div>
      <el-alert v-if="preview.actionHint" :title="preview.actionHint" type="info" :closable="false" show-icon class="hint-alert" />
    </div>

    <!-- 仅 MESSAGE 步骤显示话术编辑器 -->
    <div v-if="isMessage" class="message-section">
      <div class="section-label-row">
        <span class="section-label">发送给客户的话术（可编辑）</span>
        <el-button
          v-if="preview?.systemMessageTemplate"
          size="small"
          type="primary"
          plain
          @click="useSystemMessage"
        >
          使用系统话术
        </el-button>
      </div>
      <el-input
        v-model="messageContent"
        type="textarea"
        :rows="8"
        :maxlength="4000"
        show-word-limit
        placeholder="请输入要发送给客户的话术（留空表示不发送任何消息，仅标记任务完成）"
        :disabled="submitting"
      />
      <div class="meta-row">
        <span class="byte-info">{{ byteSize }} / 4000 字节</span>
        <span v-if="preview?.task?.id" class="task-ref">任务 #{{ preview.task.id }}</span>
      </div>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="发送说明"
        class="send-info"
      >
        <template #default>
          <p>系统将调用企业微信「创建企业群发」接口（mock 模式），生成一条群发任务推送给指定员工。</p>
          <p>真实场景下需要 <strong>员工在企业微信客户端手动确认</strong> 后消息才会真正发送给客户。</p>
        </template>
      </el-alert>
    </div>

    <!-- 非 MESSAGE 步骤：备注框 -->
    <div v-else class="action-section">
      <div class="section-label">执行备注（可选）</div>
      <el-input
        v-model="actionNote"
        type="textarea"
        :rows="4"
        placeholder="记录执行要点：通话结果 / 会议时间地点 / 阶段备注等"
        :placeholder="actionNotePlaceholder"
        :disabled="submitting"
      />
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleCancel" :disabled="submitting" class="btn-default">取消</el-button>
        <el-button
          type="primary"
          @click="handleConfirm"
          :loading="submitting"
          class="btn-primary"
        >
          {{ confirmText }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { sendSopMessage, markSopActionDone } from '@/api/task'

const props = defineProps({
  visible: Boolean,
  preview: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['sent', 'cancel'])

const messageContent = ref('')
const actionNote = ref('')
const submitting = ref(false)

const isMessage = computed(() => props.preview?.actionType === 'MESSAGE')

const title = computed(() => {
  if (!props.preview) return 'SOP 节点执行'
  return `SOP 节点执行 · ${props.preview.customer?.name || ''}`
})

const byteSize = computed(() => {
  return new Blob([messageContent.value || '']).size
})

const confirmText = computed(() => {
  if (isMessage.value) {
    return messageContent.value.trim() ? '确认发送' : '不发送消息，仅标记完成'
  }
  return '标记完成'
})

const actionNotePlaceholder = computed(() => {
  const map = {
    CALL: '记录通话结果',
    MEETING: '记录会议时间地点',
    MILESTONE: '记录阶段备注'
  }
  return map[props.preview?.actionType] || '记录执行要点'
})

const stageTagType = computed(() => {
  const stage = props.preview?.stage
  if (stage === 'VIP') return 'danger'
  if (stage === 'LOYAL_CUSTOMER') return 'warning'
  if (stage === 'DORMANT') return 'info'
  if (stage === 'ENGAGED') return 'success'
  if (stage === 'PROSPECT') return 'primary'
  return ''
})

const priorityTagType = computed(() => {
  const p = props.preview?.priority
  if (p === 'HIGH') return 'danger'
  if (p === 'MEDIUM') return 'warning'
  return 'info'
})

// 弹窗打开：textarea 默认空（不再预填！）
watch(() => props.visible, (v) => {
  if (v && props.preview) {
    messageContent.value = ''
    actionNote.value = ''
  }
})

const useSystemMessage = () => {
  if (props.preview?.systemMessageTemplate) {
    messageContent.value = props.preview.systemMessageTemplate
  }
}

const handleConfirm = async () => {
  if (!props.preview?.task?.id) {
    ElMessage.error('任务 ID 缺失')
    return
  }

  // MESSAGE 类型：有内容要发，无内容只标完成
  if (isMessage.value) {
    if (messageContent.value.trim() && !props.preview?.externalUserid) {
      ElMessage.error('该客户未关联企业微信，无法发送')
      return
    }
    if (messageContent.value.trim() === '') {
      // 用户主动选择不发送，仅标记完成
      submitting.value = true
      try {
        const exec = await markSopActionDone(
          props.preview.task.id,
          'MESSAGE',
          '销售主动选择不发送消息'
        )
        ElMessage.success('已标记完成（未发送消息）')
        emit('sent', exec)
      } catch (e) {
        ElMessage.error('操作失败: ' + (e?.message || '未知错误'))
      } finally {
        submitting.value = false
      }
      return
    }
  }

  submitting.value = true
  try {
    if (isMessage.value) {
      const exec = await sendSopMessage(props.preview.task.id, messageContent.value)
      ElMessage.success(`消息任务已创建（msgid: ${exec.wecomMsgid}），请到企业微信客户端确认发送`)
      emit('sent', exec)
    } else {
      const exec = await markSopActionDone(
        props.preview.task.id,
        props.preview.actionType,
        actionNote.value || ''
      )
      ElMessage.success(`已标记完成（${props.preview.actionTypeLabel || props.preview.actionType}）`)
      emit('sent', exec)
    }
  } catch (e) {
    const msg = e?.message || '未知错误'
    ElMessage.error('操作失败: ' + msg)
  } finally {
    submitting.value = false
  }
}

const handleCancel = () => {
  if (!submitting.value) emit('cancel')
}
</script>

<style scoped>
.step-info {
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: var(--radius-md);
  background: var(--glass-bg-light, rgba(255,255,255,0.8));
  border: 1px solid var(--gray-200, #e4e7ed);
}

.info-row {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.step-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-dark, #303133);
  margin-bottom: 4px;
}

.step-desc {
  font-size: 13px;
  color: var(--gray-600, #606266);
  line-height: 1.5;
  margin: 0 0 8px 0;
}

.customer-info {
  font-size: 13px;
  color: var(--gray-600, #606266);
  margin-bottom: 8px;
}

.customer-info .phone {
  color: var(--gray-400, #909399);
}

.warn-text {
  color: #e6a23c;
  margin-left: 12px;
  font-size: 12px;
}

.hint-alert {
  margin-top: 8px;
}

.message-section,
.action-section {
  margin-bottom: 16px;
}

.section-label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.section-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--gray-700, #606266);
}

.meta-row {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--gray-400, #909399);
  margin-top: 4px;
}

.byte-info {
  font-family: var(--font-mono, monospace);
}

.task-ref {
  font-family: var(--font-mono, monospace);
}

.send-info {
  margin-top: 12px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.btn-primary {
  background: var(--theme-gradient, linear-gradient(135deg, #667eea 0%, #764ba2 100%));
  border: none;
}

.btn-default {
  background: var(--glass-bg-light, rgba(255,255,255,0.8));
  border: 1px solid var(--gray-200, #e4e7ed);
}
</style>

<template>
  <div class="ai-script-assistant">
    <div class="assistant-header">
      <div class="header-title">
        <el-icon class="ai-icon"><MagicStick /></el-icon>
        <span>AI 话术助手</span>
      </div>
    </div>

    <!-- Controls -->
    <div class="controls">
      <el-select v-model="scenario" placeholder="选择场景" class="scenario-select">
        <el-option label="破冰" value="BREAK_ICE" />
        <el-option label="促单" value="PROMOTE" />
        <el-option label="挽留" value="RETAIN" />
      </el-select>
      <el-select v-model="style" placeholder="选择风格（可选）" clearable class="style-select">
        <el-option label="专业" value="PROFESSIONAL" />
        <el-option label="亲切" value="FRIENDLY" />
        <el-option label="幽默" value="HUMOROUS" />
      </el-select>
      <el-button
        type="primary"
        :loading="generating"
        @click="handleGenerate"
        :disabled="!scenario"
      >
        <el-icon><MagicStick /></el-icon> 生成话术
      </el-button>
    </div>

    <!-- Loading State -->
    <div v-if="generating" class="loading-state">
      <div class="ai-thinking">
        <div class="thinking-dot"></div>
        <div class="thinking-dot"></div>
        <div class="thinking-dot"></div>
      </div>
      <span>AI 正在思考中...</span>
    </div>

    <!-- Result -->
    <div v-if="generatedScript" class="result-card">
      <div class="result-content">
        <pre>{{ generatedScript }}</pre>
      </div>
      <div class="result-actions">
        <el-button size="small" @click="handleCopy">
          <el-icon><CopyDocument /></el-icon> 复制
        </el-button>
        <el-popover placement="bottom" :width="200" trigger="click">
          <template #reference>
            <el-button size="small">
              <el-icon><Edit /></el-icon> 润色
            </el-button>
          </template>
          <div class="polish-options">
            <p class="polish-title">选择润色风格：</p>
            <el-button size="small" @click="handlePolish('PROFESSIONAL')">专业</el-button>
            <el-button size="small" @click="handlePolish('FRIENDLY')">亲切</el-button>
            <el-button size="small" @click="handlePolish('HUMOROUS')">幽默</el-button>
          </div>
        </el-popover>
      </div>
    </div>

    <!-- Polished Result -->
    <div v-if="polishedScript" class="result-card polished">
      <div class="result-header">
        <span>润色结果（{{ polishedStyle }}风格）</span>
        <el-button size="small" text @click="polishedScript = ''">关闭</el-button>
      </div>
      <div class="result-content">
        <pre>{{ polishedScript }}</pre>
      </div>
      <div class="result-actions">
        <el-button size="small" @click="handleCopyPolished">
          <el-icon><CopyDocument /></el-icon> 复制
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick, CopyDocument, Edit } from '@element-plus/icons-vue'
import { generateScript, polishScript } from '@/api/ai'

const props = defineProps({
  customerId: {
    type: [Number, String],
    required: true
  }
})

const scenario = ref('BREAK_ICE')
const style = ref('')
const generating = ref(false)
const generatedScript = ref('')
const polishedScript = ref('')
const polishedStyle = ref('')

const handleGenerate = async () => {
  generating.value = true
  generatedScript.value = ''
  polishedScript.value = ''

  try {
    const result = await generateScript({
      customerId: Number(props.customerId),
      scenario: scenario.value,
      style: style.value
    })
    generatedScript.value = result.scripts
  } catch (e) {
    ElMessage.error('生成失败: ' + (e.message || '未知错误'))
  } finally {
    generating.value = false
  }
}

const handlePolish = async (targetStyle) => {
  if (!generatedScript.value) return

  try {
    const result = await polishScript({
      originalText: generatedScript.value,
      targetStyle
    })
    polishedScript.value = result.polished
    polishedStyle.value = targetStyle === 'PROFESSIONAL' ? '专业' :
                           targetStyle === 'FRIENDLY' ? '亲切' : '幽默'
  } catch (e) {
    ElMessage.error('润色失败: ' + (e.message || '未知错误'))
  }
}

const handleCopy = () => {
  navigator.clipboard.writeText(generatedScript.value)
  ElMessage.success('已复制到剪贴板')
}

const handleCopyPolished = () => {
  navigator.clipboard.writeText(polishedScript.value)
  ElMessage.success('已复制到剪贴板')
}
</script>

<style scoped>
.ai-script-assistant {
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 12px;
  padding: 20px;
  position: relative;
  overflow: hidden;
}

/* 微光渐变边框效果 */
.ai-script-assistant::before {
  content: '';
  position: absolute;
  top: -2px;
  left: -2px;
  right: -2px;
  bottom: -2px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%);
  border-radius: 14px;
  z-index: -1;
  opacity: 0.3;
  animation: shimmer 3s ease-in-out infinite;
}

@keyframes shimmer {
  0%, 100% { opacity: 0.3; }
  50% { opacity: 0.5; }
}

.assistant-header {
  margin-bottom: 16px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.ai-icon {
  color: #764ba2;
  font-size: 20px;
}

.controls {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.scenario-select {
  width: 120px;
}

.style-select {
  width: 160px;
}

.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px;
  color: #909399;
}

.ai-thinking {
  display: flex;
  gap: 4px;
}

.thinking-dot {
  width: 8px;
  height: 8px;
  background: #764ba2;
  border-radius: 50%;
  animation: bounce 1.4s ease-in-out infinite;
}

.thinking-dot:nth-child(1) { animation-delay: -0.32s; }
.thinking-dot:nth-child(2) { animation-delay: -0.16s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
}

.result-card {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 12px;
}

.result-card.polished {
  border-color: #764ba2;
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.05), rgba(118, 75, 162, 0.05));
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 13px;
  color: #764ba2;
  font-weight: 600;
}

.result-content {
  margin-bottom: 12px;
}

.result-content pre {
  font-family: inherit;
  white-space: pre-wrap;
  word-wrap: break-word;
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
}

.result-actions {
  display: flex;
  gap: 8px;
}

.polish-options {
  text-align: center;
}

.polish-title {
  margin-bottom: 12px;
  font-size: 13px;
  color: #606266;
}
</style>

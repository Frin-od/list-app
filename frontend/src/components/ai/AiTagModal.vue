<template>
  <el-dialog
    :model-value="visible"
    title="AI 智能打标结果"
    width="540px"
    :close-on-click-modal="false"
    @close="handleCancel"
  >
    <!-- 分析理由 -->
    <div v-if="reason" class="reason-section">
      <el-alert :title="reason" type="info" :closable="false" show-icon />
    </div>

    <!-- Defect #3: 语义冲突警告 -->
    <div v-if="conflictWarnings.length > 0" class="conflict-section">
      <el-alert
        title="标签语义重复提示"
        type="warning"
        :closable="false"
        show-icon
      >
        <template #default>
          <p v-for="(w, i) in conflictWarnings" :key="i" class="conflict-item">
            「{{ w.newTag }}」与现有标签「{{ w.existingTag }}」含义相似，建议只保留一个
          </p>
        </template>
      </el-alert>
    </div>

    <!-- 区域 A：现有标签 -->
    <div class="tag-section">
      <div class="section-header">
        <span class="section-title">A - 匹配现有标签</span>
        <el-tag type="primary" size="small" effect="plain">库中已有</el-tag>
      </div>
      <el-checkbox-group v-model="selectedExisting" class="tag-checkbox-group">
        <div class="tag-checkbox-wrapper">
          <el-checkbox
            v-for="tag in existingTags"
            :key="tag"
            :label="tag"
            class="tag-checkbox"
          >
            <el-tag type="primary" effect="plain" size="large" class="tag-name">
              {{ tag }}
            </el-tag>
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <div v-if="existingTags.length === 0" class="empty-hint">AI 未匹配到现有标签</div>
    </div>

    <!-- 区域 B：新发现标签 -->
    <div class="tag-section new-tag-section">
      <div class="section-header">
        <span class="section-title">B - 新发现标签</span>
        <el-tag type="warning" size="small" effect="dark">库中不存在 · 将自动创建</el-tag>
      </div>
      <el-checkbox-group v-model="selectedNew" class="tag-checkbox-group">
        <div class="tag-checkbox-wrapper">
          <el-checkbox
            v-for="tag in newTags"
            :key="tag"
            :label="tag"
            class="tag-checkbox"
          >
            <el-tag type="warning" effect="dark" size="large" class="tag-name">
              {{ tag }}
            </el-tag>
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <div v-if="newTags.length === 0" class="empty-hint">AI 未发现需要创建的新标签</div>
    </div>

    <!-- 底部提示 -->
    <div class="footer-hint">
      <el-icon><InfoFilled /></el-icon>
      <span>勾选的标签将被保存到客户资料中，新标签将自动添加到标签库</span>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleCancel" :disabled="submitting">取消</el-button>
        <el-button type="primary" @click="handleConfirm" :loading="submitting">
          确认保存 ({{ selectedCount }})
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue';
import { ElMessage } from 'element-plus';
import { InfoFilled } from '@element-plus/icons-vue';
import { confirmSuggestion } from '../../api/ai.js';

const props = defineProps({
  visible: Boolean,
  suggestion: {
    type: Object,
    default: null
  }
});

const emit = defineEmits(['saved', 'cancel']);

const submitting = ref(false);
const selectedExisting = ref([]);
const selectedNew = ref([]);

const existingTags = ref([]);
const newTags = ref([]);
const reason = ref('');

// Defect #3: 语义冲突列表
const conflictWarnings = ref([]);

watch(() => props.suggestion, (val) => {
  if (!val) return;
  selectedExisting.value = [];
  selectedNew.value = [];
  existingTags.value = [];
  newTags.value = [];
  reason.value = '';
  conflictWarnings.value = [];

  try {
    const tagsField = val.suggested_tags || val.suggestedTags;
    if (!tagsField) return;
    const data = JSON.parse(tagsField);
    existingTags.value = data.existing || [];
    newTags.value = data.new || [];
    reason.value = val.reason || data.reason || '';
    // 默认全选
    selectedExisting.value = [...existingTags.value];
    selectedNew.value = [...newTags.value];
  } catch (e) {
    console.error('解析建议标签失败:', e);
  }

  // Defect #3: 检测跨区语义重复
  conflictWarnings.value = detectCrossConflicts(existingTags.value, newTags.value);
}, { immediate: true });

const selectedCount = computed(() => selectedExisting.value.length + selectedNew.value.length);

// Defect #3: 前端侧边语义冲突检测
function normalizeTag(name) {
  return name.trim()
    .toLowerCase()
    .replace(/[\s　]+/g, '')
    .replace(/[^一-龥a-zA-Z0-9]/g, '');
}

function detectCrossConflicts(existing, newTagsList) {
  const warnings = [];
  if (!existing || !newTagsList || existing.length === 0 || newTagsList.length === 0) {
    return warnings;
  }

  const normalizedExisting = existing.map(normalizeTag);

  for (const newTag of newTagsList) {
    const normNew = normalizeTag(newTag);
    if (!normNew) continue;

    for (let i = 0; i < existing.length; i++) {
      const normExisting = normalizedExisting[i];
      if (!normExisting) continue;

      // 精确匹配
      if (normNew === normExisting) {
        warnings.push({ newTag, existingTag: existing[i] });
        break;
      }
      // 包含关系
      if (normExisting.includes(normNew) || normNew.includes(normExisting)) {
        warnings.push({ newTag, existingTag: existing[i] });
        break;
      }
      // 字符集合相似度 (Jaccard)
      const charsA = new Set(normNew.split(''));
      const charsB = new Set(normExisting.split(''));
      const intersection = new Set([...charsA].filter(c => charsB.has(c)));
      const union = new Set([...charsA, ...charsB]);
      const similarity = intersection.size / union.size;
      if (similarity >= 0.55) {
        warnings.push({ newTag, existingTag: existing[i] });
        break;
      }
    }
  }
  return warnings;
}

const handleConfirm = async () => {
  if (selectedCount.value === 0) {
    ElMessage.warning('请至少选择一个标签');
    return;
  }

  submitting.value = true;
  try {
    const data = {
      suggestionId: props.suggestion?.suggestion_id || props.suggestion?.id,
      customerId: props.suggestion?.customer_id || props.suggestion?.customerId,
      existingTagNames: selectedExisting.value,
      newTagNames: selectedNew.value
    };
    await confirmSuggestion(data);
    ElMessage.success('标签保存成功，新标签已自动创建并关联到客户');
    emit('saved');
  } catch (error) {
    // Defect #8: 展示后端返回的具体错误信息
    const msg = error.message || '未知错误';
    if (msg.includes('语义重复')) {
      ElMessage.warning(msg);
    } else {
      ElMessage.error('保存失败: ' + msg);
    }
  } finally {
    submitting.value = false;
  }
};

const handleCancel = () => {
  emit('cancel');
};
</script>

<style scoped>
.reason-section {
  margin-bottom: 16px;
}

/* Defect #3: 冲突提示样式 */
.conflict-section {
  margin-bottom: 16px;
}

.conflict-item {
  margin: 4px 0;
  font-size: 13px;
  line-height: 1.5;
}

.tag-section {
  margin-bottom: 20px;
  padding: 16px;
  background-color: #fafafa;
  border-radius: 8px;
  border: 1px solid #ebeef5;
}

.new-tag-section {
  background-color: #fdf6ec;
  border-color: #faecd8;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.section-title {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
}

.tag-checkbox-group {
  width: 100%;
}

.tag-checkbox-wrapper {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-checkbox {
  margin-right: 0;
  max-width: 100%;
}

.tag-checkbox :deep(.el-checkbox__label) {
  padding-left: 4px;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}

/* Defect #5: 超长标签溢出限制 */
.tag-name {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: inline-block;
  vertical-align: middle;
}

.empty-hint {
  font-size: 13px;
  color: #c0c4cc;
  text-align: center;
  padding: 8px 0;
}

.footer-hint {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  padding: 8px 0;
}

.footer-hint .el-icon {
  margin-top: 2px;
  flex-shrink: 0;
}
</style>

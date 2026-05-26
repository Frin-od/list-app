<template>
  <el-dialog
    :model-value="visible"
    title="AI Tagging Results"
    width="500px"
    :close-on-click-modal="false"
    @close="handleCancel"
    class="glass-dialog"
  >
    <!-- Analysis Reason -->
    <div v-if="reason" class="reason-section">
      <div class="section-label">// ANALYSIS_REASON</div>
      <el-alert :title="reason" type="info" :closable="false" show-icon />
    </div>

    <!-- Conflict Warnings -->
    <div v-if="conflictWarnings.length > 0" class="conflict-section">
      <div class="section-label">// SEMANTIC_CONFLICT_WARNING</div>
      <el-alert
        title="Tag Semantic Duplication Detected"
        type="warning"
        :closable="false"
        show-icon
      >
        <template #default>
          <p v-for="(w, i) in conflictWarnings" :key="i" class="conflict-item">
            「{{ w.newTag }}」conflicts with「{{ w.existingTag }}」- consider keeping one
          </p>
        </template>
      </el-alert>
    </div>

    <!-- Section A: Existing Tags -->
    <div class="tag-section tag-section--existing">
      <div class="section-header">
        <span class="section-title">SECTION A - Existing Tags</span>
        <span class="section-badge section-badge--info">In Database</span>
      </div>
      <el-checkbox-group v-model="selectedExisting" class="checkbox-group">
        <div class="checkbox-wrapper">
          <el-checkbox
            v-for="tag in existingTags"
            :key="tag"
            :label="tag"
            class="checkbox-item"
          >
            <span class="tag-preview tag-preview--outline">{{ tag }}</span>
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <div v-if="existingTags.length === 0" class="empty-hint">No existing tags matched</div>
    </div>

    <!-- Section B: New Tags -->
    <div class="tag-section tag-section--new">
      <div class="section-header">
        <span class="section-title">SECTION B - New Tags</span>
        <span class="section-badge section-badge--warning">Auto-Create</span>
      </div>
      <el-checkbox-group v-model="selectedNew" class="checkbox-group">
        <div class="checkbox-wrapper">
          <el-checkbox
            v-for="tag in newTags"
            :key="tag"
            :label="tag"
            class="checkbox-item"
          >
            <span class="tag-preview tag-preview--filled">{{ tag }}</span>
          </el-checkbox>
        </div>
      </el-checkbox-group>
      <div v-if="newTags.length === 0" class="empty-hint">No new tags detected</div>
    </div>

    <!-- Footer Hint -->
    <div class="footer-hint">
      <el-icon><InfoFilled /></el-icon>
      <span>Selected tags will be saved. New tags will be auto-created.</span>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleCancel" :disabled="submitting" class="btn-default">Cancel</el-button>
        <el-button type="primary" @click="handleConfirm" :loading="submitting" class="btn-primary">
          Confirm Save ({{ selectedCount }})
        </el-button>
      </div>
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

// Semantic conflict list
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
    // Default: select all
    selectedExisting.value = [...existingTags.value];
    selectedNew.value = [...newTags.value];
  } catch (e) {
    console.error('Failed to parse suggestion:', e);
  }

  // Detect cross-region semantic conflicts
  conflictWarnings.value = detectCrossConflicts(existingTags.value, newTags.value);
}, { immediate: true });

const selectedCount = computed(() => selectedExisting.value.length + selectedNew.value.length);

// Semantic conflict detection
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

      // Exact match
      if (normNew === normExisting) {
        warnings.push({ newTag, existingTag: existing[i] });
        break;
      }
      // Contains relationship
      if (normExisting.includes(normNew) || normNew.includes(normExisting)) {
        warnings.push({ newTag, existingTag: existing[i] });
        break;
      }
      // Character similarity (Jaccard)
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
    ElMessage.warning('Select at least one tag');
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
    ElMessage.success('Tags saved successfully');
    emit('saved');
  } catch (error) {
    const msg = error.message || 'Unknown error';
    if (msg.includes('SEMANTIC')) {
      ElMessage.warning(msg);
    } else {
      ElMessage.error('Save failed: ' + msg);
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
/* Section Label */
.section-label {
  font-family: var(--font-mono);
  font-size: 10px;
  color: var(--gray-400);
  letter-spacing: 0.1em;
  margin-bottom: 8px;
}

/* Reason Section */
.reason-section {
  margin-bottom: 16px;
}

/* Conflict Section */
.conflict-section {
  margin-bottom: 16px;
}

.conflict-item {
  margin: 4px 0;
  font-size: 12px;
  line-height: 1.5;
  font-family: var(--font-main);
}

/* Tag Section */
.tag-section {
  margin-bottom: 20px;
  padding: 16px;
  border-radius: var(--radius-md);
}

.tag-section--existing {
  background: var(--pastel-blue);
  border: 1px solid rgba(37, 99, 235, 0.15);
}

.tag-section--new {
  background: var(--pastel-peach);
  border: 1px solid rgba(249, 115, 22, 0.15);
}

.section-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.section-title {
  font-family: var(--font-main);
  font-size: 13px;
  font-weight: 700;
  color: var(--color-dark);
}

.section-badge {
  font-family: var(--font-mono);
  font-size: 9px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  padding: 3px 8px;
  border-radius: var(--radius-full);
  font-weight: 600;
}

.section-badge--info {
  background: var(--pastel-blue);
  color: var(--theme-primary);
}

.section-badge--warning {
  background: var(--pastel-peach);
  color: var(--lab-warning);
}

/* Checkbox Group */
.checkbox-group {
  width: 100%;
}

.checkbox-wrapper {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.checkbox-item {
  margin-right: 0;
}

.checkbox-item :deep(.el-checkbox__label) {
  padding-left: 6px;
}

/* Tag Preview */
.tag-preview {
  display: inline-block;
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 500;
  padding: 4px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid;
}

.tag-preview--outline {
  border-color: var(--gray-300);
  color: var(--gray-700);
  background: white;
}

.tag-preview--filled {
  background: var(--theme-primary);
  border-color: var(--theme-primary);
  color: white;
}

/* Empty Hint */
.empty-hint {
  font-family: var(--font-main);
  font-size: 12px;
  color: var(--gray-400);
  text-align: center;
  padding: 12px 0;
}

/* Footer Hint */
.footer-hint {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-family: var(--font-main);
  font-size: 11px;
  color: var(--gray-500);
  line-height: 1.5;
  padding: 12px 0;
  border-top: 1px solid var(--gray-100);
  margin-top: 8px;
}

.footer-hint .el-icon {
  margin-top: 2px;
  flex-shrink: 0;
  color: var(--theme-primary);
}

/* Dialog Footer */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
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

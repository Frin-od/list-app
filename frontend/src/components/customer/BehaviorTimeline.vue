<template>
  <div class="behavior-timeline">
    <el-timeline v-if="tracks.length > 0">
      <el-timeline-item
        v-for="track in tracks"
        :key="track.id"
        :timestamp="formatTime(track.createTime)"
        :type="getTimelineType(track.actionType)"
        :hollow="false"
        placement="top"
      >
        <div class="timeline-card">
          <div class="timeline-header">
            <el-tag :type="getTagType(track.actionType)" size="small" effect="dark">
              {{ getActionLabel(track.actionType) }}
            </el-tag>
          </div>
          <div class="timeline-detail">{{ track.actionDetail || '无详情' }}</div>
        </div>
      </el-timeline-item>
    </el-timeline>
    <div v-else class="empty-timeline">
      <el-empty description="暂无行为记录" :image-size="80" />
    </div>
  </div>
</template>

<script setup>
import { ElTimeline, ElTimelineItem, ElTag, ElEmpty } from 'element-plus'

const props = defineProps({
  tracks: {
    type: Array,
    default: () => []
  }
})

const ACTION_MAP = {
  TAG_CHANGE: { label: '标签变更', type: 'primary', timeline: 'primary' },
  IMPORT_TRANSACTION: { label: '交易导入', type: 'success', timeline: 'success' },
  CONTACT: { label: '客户联系', type: 'warning', timeline: 'warning' },
  FOLLOW_UP: { label: '跟进记录', type: 'info', timeline: 'info' }
}

const getActionLabel = (type) => ACTION_MAP[type]?.label || type
const getTagType = (type) => ACTION_MAP[type]?.type || 'info'
const getTimelineType = (type) => ACTION_MAP[type]?.timeline || 'info'

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const d = new Date(timeStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style scoped>
.behavior-timeline {
  padding: 16px 0;
}

.timeline-card {
  background: var(--glass-bg-light, rgba(255, 255, 255, 0.8));
  border: 1px solid var(--gray-200, #e4e7ed);
  border-radius: 8px;
  padding: 12px 16px;
}

.timeline-header {
  margin-bottom: 6px;
}

.timeline-detail {
  font-size: 13px;
  color: var(--gray-600, #606266);
  line-height: 1.5;
}

.empty-timeline {
  padding: 40px 0;
}
</style>

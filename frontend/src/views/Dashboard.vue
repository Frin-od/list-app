<template>
  <div class="dashboard">
    <div class="stats-grid">
      <div class="stat-card">
        <el-card>
          <div class="stat-item">
            <div class="stat-icon" style="background: #409EFF;">
              <el-icon><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.customerCount || 0 }}</div>
              <div class="stat-label">客户总数</div>
            </div>
          </div>
        </el-card>
      </div>
      
      <div class="stat-card">
        <el-card>
          <div class="stat-item">
            <div class="stat-icon" style="background: #67C23A;">
              <el-icon><Plus /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.thisMonthNew || 0 }}</div>
              <div class="stat-label">本月新增</div>
            </div>
          </div>
        </el-card>
      </div>
      
      <div class="stat-card">
        <el-card>
          <div class="stat-item">
            <div class="stat-icon" style="background: #E6A23C;">
              <el-icon><CollectionTag /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.tagCount || 0 }}</div>
              <div class="stat-label">标签数量</div>
            </div>
          </div>
        </el-card>
      </div>
      
      <div class="stat-card">
        <el-card>
          <div class="stat-item">
            <div class="stat-icon" style="background: #F56C6C;">
              <el-icon><Star /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.vipCount || 0 }}</div>
              <div class="stat-label">VIP客户</div>
            </div>
          </div>
        </el-card>
      </div>
    </div>
    
    <div class="bottom-grid">
      <div class="status-card">
        <el-card>
          <template #header>
            <span>系统状态</span>
          </template>
          <div class="system-status">
            <p><el-tag type="success">运行中</el-tag> 后端服务</p>
            <p><el-tag type="success">已连接</el-tag> 数据库</p>
            <p><el-tag type="info">未配置</el-tag> Redis缓存</p>
          </div>
        </el-card>
      </div>
      
      <div class="actions-card">
        <el-card>
          <template #header>
            <span>快捷操作</span>
          </template>
          <div class="quick-actions">
            <el-button type="primary" @click="$router.push('/customers')">
              <el-icon><Plus /></el-icon> 新增客户
            </el-button>
            <el-button type="success" @click="$router.push('/tags')">
              <el-icon><CollectionTag /></el-icon> 管理标签
            </el-button>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { User, Plus, CollectionTag, Star } from '@element-plus/icons-vue'
import request from '../api/request.js'

const stats = ref({
  customerCount: 0,
  thisMonthNew: 0,
  tagCount: 0,
  vipCount: 0
})

const fetchStats = async () => {
  try {
    const data = await request.get('/dashboard/stats')
    stats.value = data
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

onMounted(() => {
  fetchStats()
})
</script>

<style scoped>
.dashboard {
  padding: 12px;
}

.stats-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  margin-bottom: 16px;
}

@media (min-width: 480px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(4, 1fr);
    gap: 16px;
  }
}

.stat-card {
  min-width: 0;
}

.stat-item {
  display: flex;
  align-items: center;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 22px;
  flex-shrink: 0;
}

@media (min-width: 768px) {
  .stat-icon {
    width: 60px;
    height: 60px;
    font-size: 28px;
  }
}

.stat-info {
  margin-left: 12px;
  min-width: 0;
}

@media (min-width: 768px) {
  .stat-info {
    margin-left: 15px;
  }
}

.stat-value {
  font-size: 1.25rem;
  font-weight: bold;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

@media (min-width: 768px) {
  .stat-value {
    font-size: 1.5rem;
  }
}

.stat-label {
  font-size: 0.75rem;
  color: #909399;
  margin-top: 2px;
  white-space: nowrap;
}

@media (min-width: 768px) {
  .stat-label {
    font-size: 0.875rem;
    margin-top: 5px;
  }
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

@media (min-width: 768px) {
  .bottom-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }
}

.status-card,
.actions-card {
  min-width: 0;
}

.system-status p {
  margin: 8px 0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.875rem;
}

@media (min-width: 768px) {
  .system-status p {
    margin: 10px 0;
  }
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.quick-actions .el-button {
  width: 100%;
  min-height: 44px;
}

@media (min-width: 768px) {
  .quick-actions {
    flex-direction: row;
    gap: 10px;
  }
  
  .quick-actions .el-button {
    width: auto;
  }
}
</style>

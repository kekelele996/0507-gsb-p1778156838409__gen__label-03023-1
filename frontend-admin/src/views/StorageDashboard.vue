<template>
  <div class="storage-dashboard">
    <el-card class="header-card">
      <template #header>
        <div class="header">
          <span>存储用量看板</span>
          <el-button @click="loadStats" :loading="loading" size="small">
            刷新
          </el-button>
        </div>
      </template>

      <el-skeleton v-if="loading" :count="3" animated />

      <div v-else-if="error" class="error-box">
        <el-empty description="加载失败">
          <el-button type="primary" @click="loadStats">重试</el-button>
        </el-empty>
      </div>

      <div v-else-if="stats" class="content">
        <div class="overview-section">
          <div class="overview-card">
            <div class="stat-item">
              <div class="stat-label">总配额</div>
              <div class="stat-value">{{ formatBytes(stats.totalQuota) }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">已使用</div>
              <div class="stat-value" :class="{ 'warning': stats.isWarning }">
                {{ formatBytes(stats.totalUsed) }}
              </div>
            </div>
            <div class="stat-item">
              <div class="stat-label">可用</div>
              <div class="stat-value available">{{ formatBytes(stats.available) }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">文件总数</div>
              <div class="stat-value">{{ totalFiles }}</div>
            </div>
          </div>

          <div class="progress-card">
            <div class="progress-header">
              <span>存储空间使用率</span>
              <span :class="{ 'warning': stats.isWarning }">
                {{ stats.usagePercent.toFixed(2) }}%
              </span>
            </div>
            <el-progress 
              :percentage="stats.usagePercent" 
              :status="stats.isWarning ? 'exception' : ''"
              :stroke-width="20"
            />
            <div class="progress-tips">
              警告阈值: {{ stats.warningThreshold }}%
            </div>
          </div>
        </div>

        <div class="file-types-section">
          <h3>媒体文件类型分布</h3>
          <el-row :gutter="20">
            <el-col :span="6" v-for="typeKey in typeKeys" :key="typeKey">
              <el-card class="type-card" :class="typeKey">
                <div class="type-icon">
                  <el-icon v-if="typeKey === 'posters'"><Picture /></el-icon>
                  <el-icon v-else-if="typeKey === 'stills'"><Picture /></el-icon>
                  <el-icon v-else-if="typeKey === 'trailers'"><VideoCamera /></el-icon>
                  <el-icon v-else><DataLine /></el-icon>
                </div>
                <div class="type-info">
                  <div class="type-name">{{ stats.fileTypes[typeKey].name }}</div>
                  <div class="type-size">{{ formatBytes(stats.fileTypes[typeKey].size) }}</div>
                  <div class="type-count">{{ stats.fileTypes[typeKey].count }} 个文件</div>
                </div>
                <el-progress 
                  v-if="stats.fileTypes[typeKey].size > 0"
                  :percentage="getTypePercent(typeKey)" 
                  :stroke-width="8"
                  :show-text="false"
                />
                <div class="type-percent" v-if="stats.fileTypes[typeKey].size > 0">
                  {{ getTypePercent(typeKey).toFixed(1) }}%
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Picture, VideoCamera, DataLine } from '@element-plus/icons-vue'
import { useStorageStats } from '../composables/useStorageStats'

const {
  stats,
  loading,
  error,
  loadStats,
  formatBytes,
  totalFiles
} = useStorageStats()

const typeKeys = ['posters', 'stills', 'trailers', 'others']

const getTypePercent = (typeKey) => {
  if (!stats.value || stats.value.totalUsed === 0) return 0
  return (stats.value.fileTypes[typeKey].size / stats.value.totalUsed) * 100
}
</script>

<style scoped>
.storage-dashboard {
  padding: 20px;
}

.header-card {
  margin-bottom: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: bold;
}

.error-box {
  padding: 40px;
}

.content {
  padding: 10px 0;
}

.overview-section {
  display: flex;
  gap: 20px;
  margin-bottom: 30px;
}

.overview-card {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  padding: 25px;
}

.stat-item {
  text-align: center;
  color: #fff;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 22px;
  font-weight: bold;
}

.stat-value.warning {
  color: #ffd666;
}

.stat-value.available {
  color: #95de64;
}

.progress-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 25px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 500;
}

.progress-header .warning {
  color: #f56c6c;
}

.progress-tips {
  font-size: 12px;
  color: #909399;
  margin-top: 10px;
}

.file-types-section {
  margin-top: 30px;
}

.file-types-section h3 {
  margin-bottom: 20px;
  font-size: 16px;
  color: #303133;
}

.type-card {
  text-align: center;
  transition: transform 0.2s, box-shadow 0.2s;
}

.type-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.1);
}

.type-card.posters .type-icon {
  color: #409eff;
}

.type-card.stills .type-icon {
  color: #67c23a;
}

.type-card.trailers .type-icon {
  color: #e6a23c;
}

.type-card.others .type-icon {
  color: #909399;
}

.type-icon {
  font-size: 36px;
  margin-bottom: 15px;
}

.type-info {
  margin-bottom: 15px;
}

.type-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.type-size {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 5px;
}

.type-count {
  font-size: 13px;
  color: #909399;
}

.type-percent {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
</style>

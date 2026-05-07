<template>
  <div class="storage-dashboard">
    <el-card>
      <template #header>
        <div class="dashboard-header">
          <span>存储用量看板</span>
          <el-button type="primary" size="small" @click="fetchStats" :loading="loading">
            刷新数据
          </el-button>
        </div>
      </template>

      <el-alert
        v-if="error"
        :title="error"
        type="error"
        show-icon
        :closable="false"
        style="margin-bottom: 20px"
      />

      <el-skeleton :loading="loading" animated :rows="6">
        <template #default>
          <el-row :gutter="20" class="overview-row">
            <el-col :span="6">
              <el-statistic title="总配额" :value="formatSize(overview.totalQuota)" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="已使用" :value="formatSize(overview.totalUsed)" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="剩余可用" :value="formatSize(overview.available)" />
            </el-col>
            <el-col :span="6">
              <el-statistic title="使用率">
                <template #default>
                  <span :class="{ 'warning-text': overview.isWarning }">
                    {{ overview.usagePercent.toFixed(1) }}%
                  </span>
                </template>
              </el-statistic>
            </el-col>
          </el-row>

          <div class="usage-bar-section">
            <div class="bar-label">
              <span>存储使用进度</span>
              <el-tag :type="overview.isWarning ? 'danger' : 'success'" size="small">
                {{ overview.isWarning ? '已超告警阈值' : '正常' }}
              </el-tag>
            </div>
            <el-progress
              :percentage="Number(overview.usagePercent.toFixed(1))"
              :color="progressColor"
              :stroke-width="20"
              :text-inside="true"
              :format="(p) => p + '%'"
            />
            <div class="bar-meta">
              <span>{{ formatSize(overview.totalUsed) }} / {{ formatSize(overview.totalQuota) }}</span>
              <span>告警阈值: {{ overview.warningThreshold }}%</span>
            </div>
          </div>

          <el-divider />

          <h3 class="section-title">各文件类型占比</h3>

          <el-empty v-if="typeStats.length === 0" description="暂无文件统计数据" />

          <el-row v-else :gutter="20">
            <el-col :span="14">
              <el-table :data="typeStats" stripe style="width: 100%">
                <el-table-column prop="label" label="文件类型" width="120" />
                <el-table-column prop="count" label="文件数量" width="100" align="right" />
                <el-table-column label="占用空间" width="120" align="right">
                  <template #default="{ row }">{{ formatSize(row.size) }}</template>
                </el-table-column>
                <el-table-column label="占比" min-width="200">
                  <template #default="{ row }">
                    <div class="percent-cell">
                      <el-progress
                        :percentage="row.percent"
                        :stroke-width="14"
                        :show-text="false"
                        :color="getTypeColor(row.type)"
                      />
                      <span class="percent-text">{{ row.percent }}%</span>
                    </div>
                  </template>
                </el-table-column>
              </el-table>
            </el-col>
            <el-col :span="10">
              <div class="pie-chart-container">
                <div class="pie-legend">
                  <div
                    v-for="item in typeStats"
                    :key="item.type"
                    class="legend-item"
                  >
                    <span class="legend-dot" :style="{ background: getTypeColor(item.type) }"></span>
                    <span class="legend-label">{{ item.label }}</span>
                    <span class="legend-value">{{ formatSize(item.size) }}</span>
                  </div>
                </div>
                <div class="visual-ring">
                  <svg viewBox="0 0 120 120" class="ring-svg">
                    <circle cx="60" cy="60" r="50" fill="none" stroke="#f0f0f0" stroke-width="16" />
                    <circle
                      v-for="(seg, idx) in ringSegments"
                      :key="idx"
                      cx="60" cy="60" r="50"
                      fill="none"
                      :stroke="seg.color"
                      stroke-width="16"
                      :stroke-dasharray="seg.dashArray"
                      :stroke-dashoffset="seg.dashOffset"
                      stroke-linecap="butt"
                      :transform="'rotate(-90 60 60)'"
                    />
                  </svg>
                  <div class="ring-center">
                    <span class="ring-total">{{ formatSize(overview.totalUsed) }}</span>
                    <span class="ring-label">已使用</span>
                  </div>
                </div>
              </div>
            </el-col>
          </el-row>
        </template>
      </el-skeleton>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, computed } from 'vue'
import { useStorageStats } from '../composables/useStorageStats'

const {
  loading,
  error,
  overview,
  typeStats,
  fetchStats,
  formatSize
} = useStorageStats()

const progressColor = computed(() => {
  if (overview.value.isWarning) return '#F56C6C'
  if (overview.value.usagePercent > 60) return '#E6A23C'
  return '#67C23A'
})

const typeColorMap = {
  POSTER: '#409EFF',
  STILL: '#E6A23C',
  TRAILER: '#F56C6C'
}

function getTypeColor(type) {
  return typeColorMap[type] || '#909399'
}

const circumference = 2 * Math.PI * 50

const ringSegments = computed(() => {
  const segments = []
  let accumulated = 0

  for (const item of typeStats.value) {
    const fraction = item.percent / 100
    const dashLength = fraction * circumference
    const gap = circumference - dashLength
    segments.push({
      color: getTypeColor(item.type),
      dashArray: `${dashLength} ${gap}`,
      dashOffset: -accumulated * circumference
    })
    accumulated += fraction
  }

  return segments
})

onMounted(fetchStats)
</script>

<style scoped>
.storage-dashboard {
  padding: 20px;
}

.dashboard-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 16px;
  font-weight: bold;
}

.overview-row {
  margin-bottom: 30px;
}

.warning-text {
  color: #F56C6C;
  font-weight: bold;
}

.usage-bar-section {
  margin-bottom: 10px;
}

.bar-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 14px;
  color: #606266;
}

.bar-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

.section-title {
  margin-bottom: 16px;
  font-size: 15px;
  color: #303133;
}

.percent-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.percent-cell .el-progress {
  flex: 1;
}

.percent-text {
  min-width: 45px;
  text-align: right;
  font-size: 13px;
  color: #606266;
}

.pie-chart-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
  padding-top: 10px;
}

.pie-legend {
  width: 100%;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  font-size: 13px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.legend-label {
  flex: 1;
  color: #606266;
}

.legend-value {
  color: #303133;
  font-weight: 500;
}

.visual-ring {
  position: relative;
  width: 160px;
  height: 160px;
}

.ring-svg {
  width: 100%;
  height: 100%;
}

.ring-center {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
}

.ring-total {
  display: block;
  font-size: 14px;
  font-weight: bold;
  color: #303133;
}

.ring-label {
  display: block;
  font-size: 11px;
  color: #909399;
  margin-top: 2px;
}
</style>

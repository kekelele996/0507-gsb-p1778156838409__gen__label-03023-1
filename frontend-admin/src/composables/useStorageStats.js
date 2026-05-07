import { ref, computed } from 'vue'
import { storageApi } from '../api'

/**
 * @typedef {Object} MediaTypeStat
 * @property {string} type - 媒体类型标识，如 POSTER、STILL、TRAILER
 * @property {string} label - 中文标签，如 海报、剧照、预告片
 * @property {number} count - 该类型文件数量
 * @property {number} size - 该类型占用字节数
 * @property {number} percent - 该类型占已用总量的百分比
 */

/**
 * @typedef {Object} StorageOverview
 * @property {number} totalQuota - 总配额（字节）
 * @property {number} totalUsed - 已使用总量（字节）
 * @property {number} available - 剩余可用（字节）
 * @property {number} usagePercent - 使用率百分比
 * @property {number} warningThreshold - 告警阈值百分比
 * @property {boolean} isWarning - 是否处于告警状态
 */

/**
 * @typedef {Object} StorageStatsReturn
 * @property {import('vue').Ref<boolean>} loading
 * @property {import('vue').Ref<string>} error
 * @property {import('vue').ComputedRef<StorageOverview>} overview
 * @property {import('vue').ComputedRef<MediaTypeStat[]>} typeStats
 * @property {() => Promise<void>} fetchStats
 * @property {(bytes: number) => string} formatSize
 */

const TYPE_ORDER = ['POSTER', 'STILL', 'TRAILER']

/**
 * 存储统计组合函数
 * 通过现有 /storage/stats 接口获取总用量概览和各媒体类型占比
 * 海报（竖版+横版）合并为"海报"展示，业务逻辑在此处理，页面只负责展示
 * @returns {StorageStatsReturn}
 */
export function useStorageStats() {
  const loading = ref(false)
  const error = ref('')

  const rawData = ref(null)

  const overview = computed(() => {
    if (!rawData.value) {
      return {
        totalQuota: 0,
        totalUsed: 0,
        available: 0,
        usagePercent: 0,
        warningThreshold: 80,
        isWarning: false
      }
    }
    const s = rawData.value
    return {
      totalQuota: s.totalQuota || 0,
      totalUsed: s.totalUsed || 0,
      available: s.available || 0,
      usagePercent: s.usagePercent || 0,
      warningThreshold: s.warningThreshold || 80,
      isWarning: s.isWarning || false
    }
  })

  const typeStats = computed(() => {
    if (!rawData.value) return []
    const byType = rawData.value.byType || {}
    const totalUsed = rawData.value.totalUsed || 1

    const result = []

    for (const key of TYPE_ORDER) {
      const item = byType[key]
      if (!item) continue
      result.push({
        type: item.type,
        label: item.label,
        count: item.count || 0,
        size: item.size || 0,
        percent: totalUsed > 0 ? Number(((item.size / totalUsed) * 100).toFixed(1)) : 0
      })
    }

    return result
  })

  /**
   * 拉取存储统计数据（通过现有 /storage/stats 接口）
   * @returns {Promise<void>}
   */
  async function fetchStats() {
    loading.value = true
    error.value = ''
    try {
      const { data } = await storageApi.getStats()
      rawData.value = data?.data || null
    } catch (e) {
      error.value = e.response?.data?.message || e.message || '获取存储统计失败'
    } finally {
      loading.value = false
    }
  }

  /**
   * 格式化字节数为可读字符串
   * @param {number} bytes - 字节数
   * @returns {string} 格式化后的字符串，如 "1.5 GB"
   */
  function formatSize(bytes) {
    if (bytes < 1024) return bytes + ' B'
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
    if (bytes < 1024 * 1024 * 1024) return (bytes / 1024 / 1024).toFixed(1) + ' MB'
    return (bytes / 1024 / 1024 / 1024).toFixed(2) + ' GB'
  }

  return {
    loading,
    error,
    overview,
    typeStats,
    fetchStats,
    formatSize
  }
}

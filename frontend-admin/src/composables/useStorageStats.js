import { ref, onMounted } from 'vue'
import { storageApi } from '../api'

/**
 * 格式化字节数为可读字符串
 * @param {number} bytes - 字节数
 * @returns {string} 格式化后的字符串，如 "1.5 GB"
 */
const formatBytes = (bytes) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

/**
 * 文件类型统计数据类型定义
 * @typedef {Object} FileTypeStat
 * @property {string} name - 类型名称，如 '海报'、'剧照'、'预告片'
 * @property {number} size - 文件总大小（字节）
 * @property {number} count - 文件数量
 */

/**
 * 存储统计数据类型定义
 * @typedef {Object} StorageStats
 * @property {number} totalQuota - 总配额（字节）
 * @property {number} totalUsed - 已使用空间（字节）
 * @property {number} available - 可用空间（字节）
 * @property {number} usagePercent - 使用百分比
 * @property {number} warningThreshold - 警告阈值百分比
 * @property {boolean} isWarning - 是否超过警告阈值
 * @property {Object<string, FileTypeStat>} fileTypes - 各文件类型统计
 */

/**
 * 存储统计组合函数
 * @returns {Object}
 * @property {Ref<StorageStats|null>} stats - 存储统计数据
 * @property {Ref<boolean>} loading - 加载状态
 * @property {Ref<string>} error - 错误信息
 * @property {Function} loadStats - 重新加载统计数据
 * @property {Function} formatBytes - 格式化字节数工具函数
 * @property {Ref<number>} totalFiles - 文件总数
 * @property {Ref<number>} postersPercent - 海报占比
 * @property {Ref<number>} stillsPercent - 剧照占比
 * @property {Ref<number>} trailersPercent - 预告片占比
 */
export function useStorageStats() {
  const stats = ref(null)
  const loading = ref(false)
  const error = ref('')

  const totalFiles = ref(0)
  const postersPercent = ref(0)
  const stillsPercent = ref(0)
  const trailersPercent = ref(0)

  /**
   * 计算各类型占比
   * @param {StorageStats} data - 存储统计数据
   */
  const calculatePercentages = (data) => {
    const types = data.fileTypes
    const totalSize = data.totalUsed

    if (totalSize > 0) {
      postersPercent.value = types.posters ? (types.posters.size / totalSize * 100) : 0
      stillsPercent.value = types.stills ? (types.stills.size / totalSize * 100) : 0
      trailersPercent.value = types.trailers ? (types.trailers.size / totalSize * 100) : 0
    }

    totalFiles.value = 0
    Object.values(types).forEach(type => {
      totalFiles.value += type.count || 0
    })
  }

  /**
   * 加载存储统计数据
   * @returns {Promise<StorageStats|null>} 存储统计数据
   */
  const loadStats = async () => {
    loading.value = true
    error.value = ''
    try {
      const { data } = await storageApi.getStats()
      if (data && data.data) {
        stats.value = data.data
        calculatePercentages(data.data)
      }
      return data.data
    } catch (e) {
      error.value = e.response?.data?.message || e.message || '获取存储统计失败'
      console.error('Load storage stats error:', e)
      return null
    } finally {
      loading.value = false
    }
  }

  onMounted(loadStats)

  return {
    stats,
    loading,
    error,
    loadStats,
    formatBytes,
    totalFiles,
    postersPercent,
    stillsPercent,
    trailersPercent
  }
}

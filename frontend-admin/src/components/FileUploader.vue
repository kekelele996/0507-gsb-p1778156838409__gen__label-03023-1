<template>
  <div 
    class="file-uploader"
    :class="{ dragging }"
    @dragover.prevent="dragging = true"
    @dragleave="dragging = false"
    @drop.prevent="handleDrop"
  >
    <input 
      ref="fileInput"
      type="file" 
      :accept="acceptTypes"
      :multiple="multiple"
      @change="handleFileChange"
      style="display: none"
    />
    <div class="upload-area" @click="$refs.fileInput.click()">
      <el-icon class="upload-icon"><Upload /></el-icon>
      <p>点击或拖拽文件到此处上传</p>
      <p class="tip">{{ tipText }}</p>
    </div>

    <div v-if="uploading" class="progress-area">
      <p>{{ currentFile }}</p>
      <el-progress :percentage="progress" :status="progress >= 100 ? 'success' : ''" />
      <p class="speed" v-if="speed">速度: {{ speed }}</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import SparkMD5 from 'spark-md5'
import { uploadApi } from '../api'

const props = defineProps({
  movieId: { type: Number, required: true },
  mediaType: { type: String, default: 'STILL' },
  multiple: { type: Boolean, default: false }
})
const emit = defineEmits(['success', 'error'])

const dragging = ref(false)
const uploading = ref(false)
const progress = ref(0)
const currentFile = ref('')
const speed = ref('')

const CHUNK_SIZE = 5 * 1024 * 1024 // 5MB分片

const isVideo = computed(() => props.mediaType === 'TRAILER')

const acceptTypes = computed(() => {
  if (isVideo.value) return 'video/mp4,video/avi,video/quicktime,video/x-matroska,video/webm'
  return 'image/jpeg,image/png,image/gif,image/webp'
})

const tipText = computed(() => {
  if (isVideo.value) return '支持 MP4、AVI、MOV、MKV、WebM 格式，大文件自动分片上传'
  return '支持 JPG、PNG、GIF、WebP 格式'
})

const allowedVideoTypes = ['video/mp4', 'video/avi', 'video/quicktime', 'video/x-matroska', 'video/webm', 'video/x-msvideo']
const allowedImageTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']

const handleDrop = (e) => {
  dragging.value = false
  const files = Array.from(e.dataTransfer.files)
  processFiles(files)
}

const handleFileChange = (e) => {
  const files = Array.from(e.target.files)
  processFiles(files)
  e.target.value = ''
}

const processFiles = async (files) => {
  for (const file of files) {
    // 格式检测
    if (isVideo.value) {
      if (!allowedVideoTypes.includes(file.type)) {
        ElMessage.error(`${file.name}: 不支持的视频格式，请上传 MP4、AVI、MOV、MKV、WebM 格式`)
        continue
      }
      // 视频大小检测
      if (file.size > 2 * 1024 * 1024 * 1024) {
        ElMessage.error(`${file.name}: 文件过大，最大支持 2GB`)
        continue
      }
    } else {
      if (!allowedImageTypes.includes(file.type)) {
        ElMessage.error(`${file.name}: 不支持的图片格式，请上传 JPG、PNG、GIF、WebP 格式`)
        continue
      }
      // 图片大小检测
      if (file.size > 50 * 1024 * 1024) {
        ElMessage.error(`${file.name}: 文件过大，最大支持 50MB`)
        continue
      }
    }

    await uploadFile(file)
  }
}

// 获取视频信息和生成封面
const getVideoInfo = (file) => {
  return new Promise((resolve) => {
    const video = document.createElement('video')
    video.preload = 'metadata'
    video.onloadedmetadata = () => {
      const duration = Math.floor(video.duration)
      const width = video.videoWidth
      const height = video.videoHeight
      
      video.currentTime = Math.min(1, duration / 2)
      video.onseeked = () => {
        const canvas = document.createElement('canvas')
        canvas.width = width
        canvas.height = height
        const ctx = canvas.getContext('2d')
        ctx.drawImage(video, 0, 0, width, height)
        canvas.toBlob((blob) => {
          URL.revokeObjectURL(video.src)
          resolve({ duration, width, height, thumbnail: blob })
        }, 'image/jpeg', 0.8)
      }
    }
    video.onerror = () => {
      URL.revokeObjectURL(video.src)
      resolve({ duration: 0, width: 0, height: 0, thumbnail: null })
    }
    video.src = URL.createObjectURL(file)
  })
}

// 计算文件哈希
const calculateHash = (file) => {
  return new Promise((resolve) => {
    const spark = new SparkMD5.ArrayBuffer()
    const reader = new FileReader()
    const chunkSize = 2 * 1024 * 1024
    let currentChunk = 0
    const chunks = Math.ceil(file.size / chunkSize)

    reader.onload = (e) => {
      spark.append(e.target.result)
      currentChunk++
      if (currentChunk < chunks) {
        loadNext()
      } else {
        resolve(spark.end())
      }
    }

    const loadNext = () => {
      const start = currentChunk * chunkSize
      const end = Math.min(start + chunkSize, file.size)
      reader.readAsArrayBuffer(file.slice(start, end))
    }

    loadNext()
  })
}

const uploadFile = async (file) => {
  uploading.value = true
  currentFile.value = file.name
  progress.value = 0
  speed.value = ''

  try {
    let result
    if (isVideo.value) {
      // 视频大于10MB使用分片上传
      if (file.size > 10 * 1024 * 1024) {
        result = await uploadWithChunks(file)
      } else {
        const { data } = await uploadApi.video(file, props.movieId)
        result = data.data
      }
    } else {
      const { data } = await uploadApi.image(file, props.movieId, props.mediaType)
      result = data.data
    }
    
    progress.value = 100
    emit('success', result)
    ElMessage.success(`${file.name} 上传成功`)
  } catch (e) {
    const errorMsg = e.response?.data?.message || e.message || '上传失败'
    ElMessage.error(`${file.name}: ${errorMsg}`)
    emit('error', e)
  } finally {
    uploading.value = false
    speed.value = ''
  }
}

// 分片上传
const uploadWithChunks = async (file) => {
  const startTime = Date.now()
  
  // 获取视频信息
  const videoInfo = await getVideoInfo(file)
  
  // 计算文件哈希
  const fileHash = await calculateHash(file)
  const totalChunks = Math.ceil(file.size / CHUNK_SIZE)

  // 初始化分片上传
  const { data: initData } = await uploadApi.initChunk({
    fileHash,
    fileName: file.name,
    totalChunks,
    totalSize: file.size
  })

  const uploadedChunks = new Set(initData.data?.uploadedChunks || [])
  let uploadedSize = uploadedChunks.size * CHUNK_SIZE

  // 上传分片
  for (let i = 0; i < totalChunks; i++) {
    if (uploadedChunks.has(i)) {
      progress.value = Math.round(((i + 1) / totalChunks) * 95)
      continue
    }

    const start = i * CHUNK_SIZE
    const end = Math.min(start + CHUNK_SIZE, file.size)
    const chunk = file.slice(start, end)

    const formData = new FormData()
    formData.append('chunk', chunk)
    formData.append('fileHash', fileHash)
    formData.append('fileName', file.name)
    formData.append('chunkIndex', i)
    formData.append('totalChunks', totalChunks)
    formData.append('totalSize', file.size)

    await uploadApi.uploadChunk(formData)
    uploadedSize += chunk.size
    progress.value = Math.round(((i + 1) / totalChunks) * 95)
    
    const elapsed = (Date.now() - startTime) / 1000
    speed.value = formatSize(uploadedSize / elapsed) + '/s'
  }

  // 上传封面图
  let thumbnailPath = null
  if (videoInfo.thumbnail) {
    try {
      const thumbRes = await uploadApi.thumbnail(videoInfo.thumbnail)
      thumbnailPath = thumbRes.data.data?.url
    } catch (e) {
      console.error('封面上传失败', e)
    }
  }

  // 合并分片
  const { data: mergeData } = await uploadApi.mergeChunks({
    fileHash,
    fileName: file.name,
    movieId: props.movieId,
    duration: videoInfo.duration,
    width: videoInfo.width,
    height: videoInfo.height,
    thumbnailUrl: thumbnailPath
  })

  return mergeData.data
}

const formatSize = (bytes) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / 1024 / 1024).toFixed(1) + ' MB'
  return (bytes / 1024 / 1024 / 1024).toFixed(2) + ' GB'
}
</script>

<style scoped>
.file-uploader {
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  padding: 30px;
  text-align: center;
  transition: all 0.3s;
}
.file-uploader:hover, .file-uploader.dragging {
  border-color: #409eff;
  background: #ecf5ff;
}
.upload-area { cursor: pointer; }
.upload-icon { font-size: 40px; color: #c0c4cc; }
.tip { font-size: 12px; color: #909399; margin-top: 8px; }
.progress-area { margin-top: 20px; }
.speed { font-size: 12px; color: #909399; margin-top: 8px; }
</style>

<template>
  <div class="upload-center">
    <el-card>
      <template #header>
        <span>上传中心 - 大文件分片上传</span>
      </template>

      <el-alert type="info" :closable="false" style="margin-bottom: 20px">
        上传中心用于上传大文件（如预告片视频），支持分片上传和断点续传。
        上传完成后可在对应电影的媒体管理中查看。
      </el-alert>

      <el-form label-width="100px" style="max-width: 600px">
        <el-form-item label="选择电影">
          <el-select v-model="movieId" placeholder="请选择电影" style="width: 100%">
            <el-option v-for="m in movieList" :key="m.movieId" :label="m.title" :value="m.movieId" />
          </el-select>
        </el-form-item>
        <el-form-item label="文件类型">
          <el-select v-model="mediaType" style="width: 100%">
            <el-option label="预告片视频" value="TRAILER" />
            <el-option label="剧照图片" value="STILL" />
            <el-option label="竖版海报" value="POSTER_VERTICAL" />
            <el-option label="横版海报" value="POSTER_HORIZONTAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择文件">
          <div 
            class="upload-area"
            :class="{ dragging }"
            @dragover.prevent="dragging = true"
            @dragleave="dragging = false"
            @drop.prevent="handleDrop"
            @click="$refs.fileInput.click()"
          >
            <input 
              ref="fileInput"
              type="file" 
              :accept="acceptTypes"
              @change="handleFileChange"
              style="display: none"
            />
            <el-icon class="upload-icon"><Upload /></el-icon>
            <p>点击或拖拽文件到此处上传</p>
            <p class="tip">{{ tipText }}</p>
          </div>
        </el-form-item>
      </el-form>

      <div v-if="uploading" class="progress-section">
        <h4>上传进度</h4>
        <p>{{ currentFile }}</p>
        <el-progress :percentage="progress" :status="progress >= 100 ? 'success' : ''" />
        <p class="speed" v-if="speed">速度: {{ speed }}</p>
      </div>

      <div v-if="uploadHistory.length" class="history-section">
        <h4>上传记录</h4>
        <el-table :data="uploadHistory" size="small">
          <el-table-column prop="originalName" label="文件名" />
          <el-table-column prop="fileSize" label="大小" width="100">
            <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="80">
            <template #default="{ row }">
              <el-tag :type="row.status === 'success' ? 'success' : 'danger'" size="small">
                {{ row.status === 'success' ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import SparkMD5 from 'spark-md5'
import { uploadApi, contentApi } from '../api'

const movieId = ref(null)
const mediaType = ref('TRAILER')
const movieList = ref([])
const dragging = ref(false)
const uploading = ref(false)
const progress = ref(0)
const currentFile = ref('')
const speed = ref('')
const uploadHistory = ref([])

const CHUNK_SIZE = 5 * 1024 * 1024

const acceptTypes = computed(() => {
  if (mediaType.value === 'TRAILER') return 'video/mp4,video/avi,video/quicktime,video/x-matroska,video/webm'
  return 'image/jpeg,image/png,image/gif,image/webp'
})

const tipText = computed(() => {
  if (mediaType.value === 'TRAILER') return '支持 MP4、AVI、MOV、MKV、WebM 格式，最大 2GB'
  return '支持 JPG、PNG、GIF、WebP 格式，最大 50MB'
})

const loadMovies = async () => {
  try {
    const { data } = await contentApi.list()
    movieList.value = data.data || []
    if (movieList.value.length > 0) {
      movieId.value = movieList.value[0].movieId
    }
  } catch (e) {
    console.error(e)
  }
}

const handleDrop = (e) => {
  dragging.value = false
  const files = Array.from(e.dataTransfer.files)
  if (files.length > 0) processFile(files[0])
}

const handleFileChange = (e) => {
  const files = Array.from(e.target.files)
  if (files.length > 0) processFile(files[0])
  e.target.value = ''
}

// 获取视频时长和生成封面
const getVideoInfo = (file) => {
  return new Promise((resolve) => {
    const video = document.createElement('video')
    video.preload = 'metadata'
    video.onloadedmetadata = () => {
      const duration = Math.floor(video.duration)
      const width = video.videoWidth
      const height = video.videoHeight
      
      // 生成封面截图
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

const processFile = async (file) => {
  if (!movieId.value) {
    ElMessage.warning('请先选择电影')
    return
  }

  // 格式检测
  const isVideo = mediaType.value === 'TRAILER'
  const allowedVideo = ['video/mp4', 'video/avi', 'video/quicktime', 'video/x-matroska', 'video/webm']
  const allowedImage = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
  
  if (isVideo && !allowedVideo.includes(file.type)) {
    ElMessage.error('不支持的视频格式，请上传 MP4、AVI、MOV、MKV、WebM 格式')
    return
  }
  if (!isVideo && !allowedImage.includes(file.type)) {
    ElMessage.error('不支持的图片格式，请上传 JPG、PNG、GIF、WebP 格式')
    return
  }

  // 大小检测
  const maxSize = isVideo ? 2 * 1024 * 1024 * 1024 : 50 * 1024 * 1024
  if (file.size > maxSize) {
    ElMessage.error(`文件过大，最大支持 ${isVideo ? '2GB' : '50MB'}`)
    return
  }

  if (isVideo && file.size > 10 * 1024 * 1024) {
    await uploadWithChunks(file)
  } else {
    await uploadDirect(file)
  }
}

const uploadDirect = async (file) => {
  uploading.value = true
  currentFile.value = file.name
  progress.value = 0

  try {
    const isVideo = mediaType.value === 'TRAILER'
    if (isVideo) {
      await uploadApi.video(file, movieId.value)
    } else {
      await uploadApi.image(file, movieId.value, mediaType.value)
    }
    progress.value = 100
    uploadHistory.value.unshift({ originalName: file.name, fileSize: file.size, status: 'success' })
    ElMessage.success('上传成功')
  } catch (e) {
    uploadHistory.value.unshift({ originalName: file.name, fileSize: file.size, status: 'failed' })
    ElMessage.error('上传失败: ' + (e.response?.data?.message || e.message))
  } finally {
    uploading.value = false
  }
}

const uploadWithChunks = async (file) => {
  uploading.value = true
  currentFile.value = file.name
  progress.value = 0
  const startTime = Date.now()

  try {
    // 获取视频信息
    const videoInfo = await getVideoInfo(file)
    
    const fileHash = await calculateHash(file)
    const totalChunks = Math.ceil(file.size / CHUNK_SIZE)

    const { data: initData } = await uploadApi.initChunk({
      fileHash,
      fileName: file.name,
      totalChunks,
      totalSize: file.size
    })

    const uploadedChunks = new Set(initData.data.uploadedChunks || [])
    let uploadedSize = uploadedChunks.size * CHUNK_SIZE

    for (let i = 0; i < totalChunks; i++) {
      if (uploadedChunks.has(i)) {
        progress.value = Math.round(((i + 1) / totalChunks) * 100)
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
      progress.value = Math.round(((i + 1) / totalChunks) * 100)
      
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

    await uploadApi.mergeChunks({
      fileHash,
      fileName: file.name,
      movieId: movieId.value,
      duration: videoInfo.duration,
      width: videoInfo.width,
      height: videoInfo.height,
      thumbnailUrl: thumbnailPath
    })

    uploadHistory.value.unshift({ originalName: file.name, fileSize: file.size, status: 'success' })
    ElMessage.success('上传成功')
  } catch (e) {
    uploadHistory.value.unshift({ originalName: file.name, fileSize: file.size, status: 'failed' })
    ElMessage.error('上传失败: ' + (e.response?.data?.message || e.message))
  } finally {
    uploading.value = false
    speed.value = ''
  }
}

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

const formatSize = (bytes) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  if (bytes < 1024 * 1024 * 1024) return (bytes / 1024 / 1024).toFixed(1) + ' MB'
  return (bytes / 1024 / 1024 / 1024).toFixed(2) + ' GB'
}

onMounted(loadMovies)
</script>

<style scoped>
.upload-center { padding: 20px; }
.upload-area {
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  padding: 40px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
}
.upload-area:hover, .upload-area.dragging {
  border-color: #409eff;
  background: #ecf5ff;
}
.upload-icon { font-size: 48px; color: #c0c4cc; }
.tip { font-size: 12px; color: #909399; margin-top: 8px; }
.progress-section, .history-section { margin-top: 30px; }
h4 { margin-bottom: 16px; color: #333; }
.speed { font-size: 12px; color: #909399; margin-top: 8px; }
</style>

<template>
  <div class="media-gallery">
    <div v-if="localItems.length === 0" class="empty-tip">暂无媒体文件</div>
    <draggable 
      v-model="localItems" 
      item-key="id" 
      class="gallery-grid"
      @end="onDragEnd"
      :disabled="type === 'video'"
    >
      <template #item="{ element }">
        <div class="gallery-item">
          <template v-if="type === 'image'">
            <el-image 
              :src="getImageUrl(element)" 
              fit="cover"
              @click="preview(element)"
              @error="onImageError(element)"
              lazy
            >
              <template #error>
                <div class="image-error">
                  <el-icon><Picture /></el-icon>
                  <span>加载失败</span>
                </div>
              </template>
              <template #placeholder>
                <div class="image-loading">
                  <el-icon class="is-loading"><Loading /></el-icon>
                </div>
              </template>
            </el-image>
          </template>
          <template v-else>
            <div class="video-thumb" @click="playVideo(element)">
              <el-image :src="getImageUrl(element, true)" fit="cover" v-if="element.thumbnailUrl">
                <template #error>
                  <div class="image-error">
                    <el-icon><VideoCamera /></el-icon>
                  </div>
                </template>
              </el-image>
              <div v-else class="video-placeholder">
                <el-icon><VideoCamera /></el-icon>
              </div>
              <div class="play-icon"><el-icon><VideoPlay /></el-icon></div>
              <span class="duration">{{ formatDuration(element.duration) }}</span>
            </div>
          </template>
          <div class="item-info">
            <span class="name" :title="element.originalName">{{ element.originalName }}</span>
            <el-button v-if="canDelete" type="danger" size="small" circle @click.stop="$emit('delete', element)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
      </template>
    </draggable>

    <el-dialog v-model="videoVisible" title="视频播放" width="800px" destroy-on-close>
      <video ref="videoPlayer" :src="getVideoUrl()" controls style="width: 100%"></video>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import draggable from 'vuedraggable'
import { Picture, Loading, VideoCamera } from '@element-plus/icons-vue'

const props = defineProps({
  items: { type: Array, default: () => [] },
  type: { type: String, default: 'image' },
  canDelete: { type: Boolean, default: true }
})
const emit = defineEmits(['delete', 'sort', 'preview'])

const localItems = ref([...props.items])
const videoVisible = ref(false)
const currentVideoItem = ref(null)

watch(() => props.items, (val) => {
  localItems.value = [...val]
}, { deep: true })

// 处理图片URL，确保是完整路径
const getImageUrl = (item, isThumbnail = false) => {
  const url = isThumbnail ? item.thumbnailUrl : (item.thumbnailUrl || item.url)
  if (!url) return ''
  // 如果已经是完整URL或以/开头的相对路径，直接返回
  if (url.startsWith('http') || url.startsWith('/')) {
    return url
  }
  // 否则添加/api/files前缀
  return '/api/files/' + url
}

// 获取视频URL
const getVideoUrl = () => {
  if (!currentVideoItem.value) return ''
  const url = currentVideoItem.value.url
  if (!url) return ''
  if (url.startsWith('http') || url.startsWith('/')) {
    return url
  }
  return '/api/files/' + url
}

const onDragEnd = () => {
  const ids = localItems.value.map(item => item.id)
  emit('sort', ids)
}

const preview = (item) => {
  emit('preview', item)
}

const playVideo = (item) => {
  currentVideoItem.value = item
  videoVisible.value = true
}

const onImageError = (item) => {
  console.error('Image load failed:', item.url, item.thumbnailUrl)
}

const formatDuration = (seconds) => {
  if (!seconds) return '00:00'
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
}
</script>

<style scoped>
.empty-tip {
  text-align: center;
  color: #999;
  padding: 40px;
}
.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
}
.gallery-item {
  border: 1px solid #eee;
  border-radius: 8px;
  overflow: hidden;
  cursor: move;
}
.gallery-item .el-image {
  width: 100%;
  height: 150px;
  cursor: pointer;
}
.image-error, .image-loading {
  width: 100%;
  height: 150px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background: #f5f7fa;
  color: #909399;
  font-size: 14px;
}
.image-error .el-icon {
  font-size: 32px;
  margin-bottom: 8px;
}
.video-thumb {
  position: relative;
  height: 150px;
  background: #000;
  cursor: pointer;
}
.video-thumb .el-image {
  width: 100%;
  height: 100%;
}
.video-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #1a1a1a;
  color: #666;
  font-size: 48px;
}
.play-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  font-size: 40px;
  color: #fff;
  opacity: 0.8;
}
.duration {
  position: absolute;
  bottom: 8px;
  right: 8px;
  background: rgba(0,0,0,0.7);
  color: #fff;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 12px;
}
.item-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px;
}
.name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
}
</style>

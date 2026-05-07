<template>
  <div class="media-manager">
    <el-card>
      <template #header>
        <div class="header">
          <div>
            <el-button @click="router.push('/movies')">← 返回</el-button>
            <span style="margin-left: 15px; font-size: 16px;">媒体资源管理 (电影ID: {{ movieId }})</span>
          </div>
          <el-button type="primary" @click="showUpload = true" v-if="canEdit">上传文件</el-button>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="loadMedia">
        <el-tab-pane label="海报" name="posters">
          <MediaGallery 
            :items="posters" 
            type="image"
            @delete="handleDelete"
            @sort="handleSort"
            :can-delete="canEdit"
          />
        </el-tab-pane>
        <el-tab-pane label="剧照" name="stills">
          <MediaGallery 
            :items="stills" 
            type="image"
            @delete="handleDelete"
            @sort="handleSort"
            :can-delete="canEdit"
          />
        </el-tab-pane>
        <el-tab-pane label="预告片" name="trailers">
          <MediaGallery 
            :items="trailers" 
            type="video"
            @delete="handleDelete"
            :can-delete="canEdit"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="showUpload" title="上传媒体文件" width="600px" @close="uploadType = 'STILL'">
      <el-form label-width="80px">
        <el-form-item label="文件类型">
          <el-select v-model="uploadType" style="width: 100%">
            <el-option label="竖版海报" value="POSTER_VERTICAL" />
            <el-option label="横版海报" value="POSTER_HORIZONTAL" />
            <el-option label="剧照" value="STILL" />
            <el-option label="预告片" value="TRAILER" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择文件">
          <FileUploader 
            :movie-id="movieId" 
            :media-type="uploadType"
            :multiple="uploadType !== 'TRAILER'"
            @success="onUploadSuccess"
          />
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { mediaApi } from '../api'
import MediaGallery from '../components/MediaGallery.vue'
import FileUploader from '../components/FileUploader.vue'

const route = useRoute()
const router = useRouter()
const movieId = ref(parseInt(route.params.movieId) || 1)
const activeTab = ref('posters')
const showUpload = ref(false)
const uploadType = ref('STILL')
const posters = ref([])
const stills = ref([])
const trailers = ref([])

const user = computed(() => {
  const data = localStorage.getItem('user')
  return data ? JSON.parse(data) : null
})
const canEdit = computed(() => ['ADMIN', 'EDITOR'].includes(user.value?.role))

const loadMedia = async () => {
  try {
    if (activeTab.value === 'posters') {
      const { data } = await mediaApi.getPosters(movieId.value)
      posters.value = data.data || []
    } else if (activeTab.value === 'stills') {
      const { data } = await mediaApi.getStills(movieId.value)
      stills.value = data.data || []
    } else {
      const { data } = await mediaApi.getTrailers(movieId.value)
      trailers.value = data.data || []
    }
  } catch (e) {
    console.error(e)
  }
}

const handleDelete = async (item) => {
  try {
    await ElMessageBox.confirm('确定删除该文件?', '提示')
    await mediaApi.delete(item.id)
    ElMessage.success('删除成功')
    loadMedia()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const handleSort = async (ids) => {
  try {
    await mediaApi.updateSort(ids)
    ElMessage.success('排序已保存')
  } catch (e) {
    ElMessage.error('排序失败')
  }
}

const onUploadSuccess = () => {
  showUpload.value = false
  loadMedia()
  ElMessage.success('上传成功')
}

onMounted(loadMedia)
</script>

<style scoped>
.media-manager {
  padding: 20px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

<template>
  <div class="movie-list">
    <el-card>
      <template #header>
        <div class="header">
          <span>电影管理</span>
          <el-button type="primary" @click="showAddDialog" v-if="canEdit">新增电影</el-button>
        </div>
      </template>

      <el-table :data="movies" style="width: 100%">
        <el-table-column prop="movieId" label="ID" width="80" />
        <el-table-column prop="title" label="电影名称" />
        <el-table-column prop="reviewStatus" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.reviewStatus === 'APPROVED' ? 'success' : 'warning'">
              {{ statusMap[row.reviewStatus] || '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="320">
          <template #default="{ row }">
            <el-button size="small" @click="goEdit(row)" v-if="canEdit">编辑内容</el-button>
            <el-button size="small" @click="goView(row)" v-else>查看内容</el-button>
            <el-button size="small" type="success" @click="goMedia(row)">媒体管理</el-button>
            <el-button size="small" type="warning" @click="handleReview(row)" v-if="isAdmin && row.reviewStatus === 'PENDING'">审核</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)" v-if="canEdit">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增电影" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="电影名称">
          <el-input v-model="form.title" placeholder="请输入电影名称" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.plotSummary" type="textarea" rows="3" placeholder="请输入剧情简介" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdd">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewVisible" title="内容审核" width="400px">
      <p>确认审核电影: {{ currentMovie?.title }}</p>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="danger" @click="doReview(false)">拒绝</el-button>
        <el-button type="success" @click="doReview(true)">通过</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { contentApi } from '../api'

const router = useRouter()
const movies = ref([])
const dialogVisible = ref(false)
const reviewVisible = ref(false)
const currentMovie = ref(null)
const form = reactive({ title: '', plotSummary: '' })

const user = computed(() => {
  const data = localStorage.getItem('user')
  return data ? JSON.parse(data) : null
})

const isAdmin = computed(() => user.value?.role === 'ADMIN')
const canEdit = computed(() => ['ADMIN', 'EDITOR'].includes(user.value?.role))

const statusMap = {
  DRAFT: '草稿',
  PENDING: '待审核',
  APPROVED: '已发布',
  REJECTED: '已拒绝'
}

const loadMovies = async () => {
  try {
    const { data } = await contentApi.list()
    movies.value = data.data || []
  } catch (e) {
    console.error(e)
  }
}

const showAddDialog = () => {
  form.title = ''
  form.plotSummary = ''
  dialogVisible.value = true
}

const handleAdd = async () => {
  if (!form.title) {
    ElMessage.warning('请输入电影名称')
    return
  }
  try {
    await contentApi.save({
      title: form.title,
      plotSummary: form.plotSummary,
      contentType: 'RICH_TEXT'
    })
    ElMessage.success('创建成功')
    dialogVisible.value = false
    loadMovies()
  } catch (e) {
    ElMessage.error('创建失败')
  }
}

const goEdit = (row) => {
  router.push(`/content/${row.movieId}`)
}

const goView = (row) => {
  router.push(`/content/${row.movieId}?readonly=1`)
}

const goMedia = (row) => {
  router.push(`/media/${row.movieId}`)
}

const handleReview = (row) => {
  currentMovie.value = row
  reviewVisible.value = true
}

const doReview = async (approved) => {
  try {
    await contentApi.review(currentMovie.value.movieId, approved)
    ElMessage.success(approved ? '已通过' : '已拒绝')
    reviewVisible.value = false
    loadMovies()
  } catch (e) {
    ElMessage.error('审核失败')
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该电影及其所有内容?', '警告', { type: 'warning' })
    await contentApi.delete(row.movieId)
    ElMessage.success('删除成功')
    loadMovies()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

onMounted(loadMovies)
</script>

<style scoped>
.movie-list { padding: 20px; }
.header { display: flex; justify-content: space-between; align-items: center; }
</style>

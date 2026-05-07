<template>
  <div class="content-editor">
    <el-card>
      <template #header>
        <div class="header">
          <div>
            <el-button @click="router.push('/movies')">← 返回</el-button>
            <span style="margin-left: 15px; font-size: 16px;">
              电影内容{{ readonly ? '查看' : '编辑' }} (ID: {{ movieId }})
            </span>
            <el-tag v-if="readonly" type="info" style="margin-left: 10px">只读模式</el-tag>
          </div>
          <div v-if="canEdit && !readonly">
            <el-button @click="loadDraft">加载草稿</el-button>
            <el-button type="primary" @click="saveContent">保存</el-button>
            <el-button type="success" @click="submitReview">提交审核</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="剧情介绍" name="plot">
          <RichEditor v-model="content.plotSummary" @auto-save="autoSave" :readonly="readonly || !canEdit" />
        </el-tab-pane>
        <el-tab-pane label="幕后故事" name="behind">
          <RichEditor v-model="content.behindScenes" @auto-save="autoSave" :readonly="readonly || !canEdit" />
        </el-tab-pane>
        <el-tab-pane label="获奖记录" name="awards">
          <RichEditor v-model="content.awards" @auto-save="autoSave" :readonly="readonly || !canEdit" />
        </el-tab-pane>
        <el-tab-pane label="完整内容" name="full">
          <RichEditor v-model="content.fullContent" @auto-save="autoSave" :readonly="readonly || !canEdit" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-card style="margin-top: 20px">
      <template #header>
        <div class="header">
          <span>版本历史</span>
          <el-button size="small" @click="loadHistory">刷新</el-button>
        </div>
      </template>
      <el-table :data="versions" style="width: 100%">
        <el-table-column prop="version" label="版本" width="80" />
        <el-table-column prop="changeLog" label="变更说明" />
        <el-table-column prop="createdAt" label="时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button size="small" @click="viewVersion(row)">查看</el-button>
            <el-button size="small" @click="compareVersion(row)">对比</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="diffVisible" title="版本对比" width="70%">
      <div class="diff-header">
        <div class="diff-legend">
          <span class="legend-item delete"><span class="dot"></span>删除内容</span>
          <span class="legend-item add"><span class="dot"></span>新增内容</span>
        </div>
      </div>
      <div class="diff-container">
        <template v-for="(line, idx) in formattedDiffLines" :key="idx">
          <div v-if="line.content" :class="['diff-line', line.type.toLowerCase()]">
            <span class="line-type">{{ line.type === 'ADD' ? '+' : '−' }}</span>
            <span class="line-content">{{ line.content }}</span>
          </div>
        </template>
        <div v-if="!formattedDiffLines.length" class="no-diff">无差异内容</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { contentApi } from '../api'
import RichEditor from '../components/RichEditor.vue'

const route = useRoute()
const router = useRouter()
const movieId = ref(parseInt(route.params.movieId) || 1)
const readonly = computed(() => route.query.readonly === '1')
const activeTab = ref('plot')

const user = computed(() => {
  const data = localStorage.getItem('user')
  return data ? JSON.parse(data) : null
})
const canEdit = computed(() => ['ADMIN', 'EDITOR'].includes(user.value?.role))

const content = reactive({
  plotSummary: '',
  behindScenes: '',
  awards: '',
  fullContent: ''
})
const versions = ref([])
const diffVisible = ref(false)
const diffResult = ref({ diffLines: [] })

const formattedDiffLines = computed(() => {
  if (!diffResult.value.diffLines) return []
  return diffResult.value.diffLines
    .map(line => ({
      ...line,
      content: stripHtml(line.content)
    }))
    .filter(line => line.content.trim())
})

let autoSaveTimer = null

const autoSave = () => {
  clearTimeout(autoSaveTimer)
  autoSaveTimer = setTimeout(async () => {
    try {
      await contentApi.saveDraft(movieId.value, JSON.stringify(content))
      ElMessage.success('草稿已自动保存')
    } catch (e) {
      console.error('Auto save failed', e)
    }
  }, 3000)
}

const loadContent = async () => {
  try {
    const { data } = await contentApi.get(movieId.value)
    if (data.data) {
      content.plotSummary = data.data.plotSummary || ''
      content.behindScenes = data.data.behindScenes || ''
      content.awards = data.data.awards || ''
      content.fullContent = data.data.fullContent || ''
    }
  } catch (e) {
    console.error('Load content failed', e)
  }
}

const loadDraft = async () => {
  try {
    const { data } = await contentApi.getDraft(movieId.value)
    if (data.data?.content) {
      Object.assign(content, JSON.parse(data.data.content))
      ElMessage.success('草稿已加载')
    }
  } catch (e) {
    ElMessage.warning('无草稿')
  }
}

const saveContent = async () => {
  try {
    await contentApi.save({
      movieId: movieId.value,
      ...content,
      contentType: 'RICH_TEXT',
      changeLog: '内容更新'
    })
    ElMessage.success('保存成功')
    loadHistory()
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

const submitReview = async () => {
  try {
    await contentApi.submitReview(movieId.value)
    ElMessage.success('已提交审核')
  } catch (e) {
    ElMessage.error('提交失败')
  }
}

const loadHistory = async () => {
  try {
    const { data } = await contentApi.getHistory(movieId.value)
    versions.value = data.data || []
  } catch (e) {
    console.error(e)
  }
}

const stripHtml = (html) => {
  if (!html) return ''
  return html.replace(/<[^>]*>/g, '').trim()
}

const formatDateTime = (value) => {
  if (!value) return '-'
  if (Array.isArray(value)) {
    const [year, month, day, hour = 0, minute = 0, second = 0] = value
    const pad = (n) => String(n).padStart(2, '0')
    return `${year}-${pad(month)}-${pad(day)} ${pad(hour)}:${pad(minute)}:${pad(second)}`
  }
  if (typeof value === 'string') {
    return value.replace('T', ' ').substring(0, 19)
  }
  return String(value)
}

const viewVersion = async (row) => {
  try {
    const { data } = await contentApi.getVersion(movieId.value, row.version)
    const rawContent = data.data?.content || ''
    const plainText = stripHtml(rawContent).substring(0, 100)
    ElMessage.info('版本内容: ' + (plainText || '(空内容)'))
  } catch (e) {
    ElMessage.error('加载失败')
  }
}

const compareVersion = async (row) => {
  if (versions.value.length < 2) {
    ElMessage.warning('需要至少两个版本才能对比')
    return
  }
  const currentIdx = versions.value.findIndex(v => v.version === row.version)
  const prevVersion = versions.value[currentIdx + 1]
  if (!prevVersion) {
    ElMessage.warning('没有更早的版本可对比')
    return
  }
  try {
    const { data } = await contentApi.diff(movieId.value, prevVersion.version, row.version)
    diffResult.value = data.data || { diffLines: [] }
    diffVisible.value = true
  } catch (e) {
    ElMessage.error('对比失败')
  }
}

watch(movieId, () => {
  loadContent()
  loadHistory()
})

onMounted(() => {
  loadContent()
  loadHistory()
})
</script>

<style scoped>
.content-editor {
  padding: 20px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.diff-header {
  margin-bottom: 16px;
}
.diff-legend {
  display: flex;
  gap: 20px;
}
.legend-item {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #666;
}
.legend-item .dot {
  width: 12px;
  height: 12px;
  border-radius: 2px;
  margin-right: 6px;
}
.legend-item.delete .dot {
  background: #ffeef0;
  border: 1px solid #cb2431;
}
.legend-item.add .dot {
  background: #e6ffed;
  border: 1px solid #22863a;
}
.diff-container {
  background: #fafafa;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  padding: 16px;
  max-height: 400px;
  overflow-y: auto;
}
.diff-line {
  display: flex;
  align-items: flex-start;
  padding: 8px 12px;
  margin: 4px 0;
  border-radius: 4px;
  font-size: 14px;
  line-height: 1.6;
}
.diff-line.add {
  background: #e6ffed;
  border-left: 3px solid #22863a;
}
.diff-line.delete {
  background: #ffeef0;
  border-left: 3px solid #cb2431;
}
.line-type {
  flex-shrink: 0;
  width: 20px;
  font-weight: bold;
  font-size: 16px;
}
.diff-line.add .line-type {
  color: #22863a;
}
.diff-line.delete .line-type {
  color: #cb2431;
}
.line-content {
  flex: 1;
  word-break: break-word;
}
.no-diff {
  text-align: center;
  color: #999;
  padding: 40px;
}
</style>

<template>
  <div class="rich-editor">
    <Toolbar v-if="!readonly" :editor="editorRef" :defaultConfig="toolbarConfig" mode="default" />
    <Editor
      v-model="valueHtml"
      :defaultConfig="editorConfig"
      mode="default"
      @onCreated="handleCreated"
      @onChange="handleChange"
    />
  </div>
</template>

<script setup>
import { ref, shallowRef, computed, onBeforeUnmount, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import '@wangeditor/editor/dist/css/style.css'

const props = defineProps({
  modelValue: { type: String, default: '' },
  readonly: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'auto-save'])

const editorRef = shallowRef()
const valueHtml = ref(props.modelValue)

const toolbarConfig = {
  excludeKeys: ['fullScreen']
}

const editorConfig = computed(() => ({
  placeholder: props.readonly ? '' : '请输入内容...',
  readOnly: props.readonly,
  MENU_CONF: {
    uploadImage: {
      server: '/api/upload/image',
      fieldName: 'file',
      maxFileSize: 10 * 1024 * 1024,
      allowedFileTypes: ['image/*'],
      customInsert(res, insertFn) {
        if (res.code === 200) {
          insertFn(res.data.url, res.data.originalName, res.data.url)
        }
      }
    },
    uploadVideo: {
      server: '/api/upload/video',
      fieldName: 'file',
      maxFileSize: 500 * 1024 * 1024,
      allowedFileTypes: ['video/*'],
      customInsert(res, insertFn) {
        if (res.code === 200) {
          insertFn(res.data.url)
        }
      }
    }
  }
}))

const handleCreated = (editor) => {
  editorRef.value = editor
}

const handleChange = (editor) => {
  emit('update:modelValue', editor.getHtml())
  emit('auto-save')
}

watch(() => props.modelValue, (val) => {
  if (val !== valueHtml.value) {
    valueHtml.value = val
  }
})

onBeforeUnmount(() => {
  if (editorRef.value) {
    editorRef.value.destroy()
  }
})
</script>

<style scoped>
.rich-editor {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}
:deep(.w-e-toolbar) {
  border-bottom: 1px solid #dcdfe6;
}
:deep(.w-e-text-container) {
  min-height: 300px;
}
</style>

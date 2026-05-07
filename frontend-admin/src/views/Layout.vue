<template>
  <el-container class="layout">
    <el-aside width="200px">
      <div class="logo">电影CMS</div>
      <el-menu :default-active="route.path" router>
        <el-menu-item index="/movies">
          <el-icon><Film /></el-icon>
          <span>电影管理</span>
        </el-menu-item>
        <el-menu-item index="/upload" v-if="canUpload">
          <el-icon><Upload /></el-icon>
          <span>上传中心</span>
        </el-menu-item>
        <el-menu-item index="/storage" v-if="isAdmin">
          <el-icon><DataLine /></el-icon>
          <span>存储统计</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="user-info">
          <span>{{ user?.nickname || user?.username }}</span>
          <el-tag size="small" :type="roleType">{{ roleLabel }}</el-tag>
          <el-button type="danger" size="small" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { DataLine } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const user = computed(() => {
  const data = localStorage.getItem('user')
  return data ? JSON.parse(data) : null
})

const canUpload = computed(() => ['ADMIN', 'EDITOR'].includes(user.value?.role))
const isAdmin = computed(() => user.value?.role === 'ADMIN')

const roleType = computed(() => {
  const role = user.value?.role
  if (role === 'ADMIN') return 'danger'
  if (role === 'EDITOR') return 'warning'
  return 'info'
})

const roleLabel = computed(() => {
  const role = user.value?.role
  if (role === 'ADMIN') return '管理员'
  if (role === 'EDITOR') return '编辑员'
  return '普通用户'
})

const handleLogout = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.el-aside {
  background: #304156;
}
.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 20px;
  font-weight: bold;
}
.el-menu {
  border-right: none;
  background: transparent;
}
.el-menu-item {
  color: #bfcbd9;
}
.el-menu-item.is-active {
  background: #263445;
  color: #409eff;
}
.header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  background: #fff;
  border-bottom: 1px solid #e6e6e6;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}
</style>

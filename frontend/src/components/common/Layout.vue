<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="sidebar" :class="{ 'mobile-open': sidebarOpen }">
      <div class="logo">
        <el-icon size="24"><Collection /></el-icon>
        <span>CRM系统</span>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        @select="handleMenuSelect"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon>
            <component :is="item.icon" />
          </el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    
    <el-container class="main-container">
      <el-header class="header">
        <div class="header-left">
          <el-icon class="hamburger" @click="toggleSidebar"><Fold /></el-icon>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              {{ userStore.userInfo?.realName || '用户' }}
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main-content">
        <router-view />
      </el-main>
      
      <nav class="mobile-nav">
        <div 
          v-for="item in menuItems" 
          :key="item.path" 
          class="nav-item"
          :class="{ active: $route.path === item.path }"
          @click="handleNavClick(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
      </nav>
    </el-container>
    
    <div v-if="sidebarOpen" class="sidebar-overlay" @click="closeSidebar"></div>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store'
import { ElMessageBox } from 'element-plus'
import { Collection, ArrowDown, Fold } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const sidebarOpen = ref(false)

const menuItems = computed(() => {
  return router.getRoutes()
    .find(r => r.name === 'Layout')
    ?.children.map(child => ({
      path: '/' + child.path,
      title: child.meta?.title,
      icon: child.meta?.icon
    })) || []
})

const toggleSidebar = () => {
  sidebarOpen.value = !sidebarOpen.value
}

const closeSidebar = () => {
  sidebarOpen.value = false
}

const handleMenuSelect = () => {
  closeSidebar()
}

const handleNavClick = (path) => {
  router.push(path)
}

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      userStore.logout()
      router.push('/login')
    })
  }
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  background-color: #304156;
  height: 100vh;
  position: fixed;
  left: 0;
  top: 0;
  z-index: 1001;
  transition: transform 0.3s ease;
  transform: translateX(-100%);
}

.sidebar.mobile-open {
  transform: translateX(0);
}

@media (min-width: 769px) {
  .sidebar {
    transform: translateX(0);
  }
}

.sidebar-overlay {
  display: none;
}

@media (max-width: 768px) {
  .sidebar-overlay {
    display: block;
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.5);
    z-index: 1000;
  }
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 1rem;
  font-weight: bold;
  border-bottom: 1px solid #1f2d3d;
}

@media (min-width: 769px) {
  .logo {
    font-size: 1.125rem;
  }
}

.logo .el-icon {
  margin-right: 8px;
}

@media (min-width: 769px) {
  .logo .el-icon {
    margin-right: 10px;
  }
}

.main-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  transition: margin-left 0.3s ease;
}

@media (min-width: 769px) {
  .main-container {
    margin-left: 200px;
  }
}

.header {
  background-color: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding: 0 12px;
  height: 60px;
}

@media (min-width: 769px) {
  .header {
    padding: 0 20px;
  }
}

.header-left {
  display: flex;
  align-items: center;
}

.hamburger {
  font-size: 1.25rem;
  cursor: pointer;
  padding: 8px;
  color: #606266;
}

@media (min-width: 769px) {
  .hamburger {
    display: none;
  }
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  cursor: pointer;
  color: #606266;
  font-size: 0.875rem;
}

@media (min-width: 769px) {
  .user-info {
    font-size: 1rem;
  }
}

.main-content {
  background-color: #f0f2f5;
  padding: 12px;
  overflow-y: auto;
  flex: 1;
  padding-bottom: 70px;
}

@media (min-width: 769px) {
  .main-content {
    padding: 20px;
    padding-bottom: 20px;
  }
}

.mobile-nav {
  display: none;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
  z-index: 999;
  flex-direction: row;
  justify-content: space-around;
  padding: 8px 0;
}

@media (max-width: 768px) {
  .mobile-nav {
    display: flex;
  }
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  cursor: pointer;
  color: #909399;
  min-width: 60px;
}

.nav-item.active {
  color: #409EFF;
}

.nav-item .el-icon {
  font-size: 22px;
  margin-bottom: 2px;
}

@media (max-width: 768px) {
  .main-container {
    padding-bottom: 0;
  }
}
</style>

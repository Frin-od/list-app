<template>
  <el-container class="layout-root">
    <!-- 侧边栏 -->
    <el-aside class="sidebar" :class="{ 'sidebar--open': sidebarOpen }" width="260px">
      <div class="sidebar__logo">
        <div class="logo-box">
          <el-icon size="20"><Grid /></el-icon>
        </div>
        <div class="logo-text">
          <span class="logo-title">CLEAR</span>
          <span class="logo-subtitle">CRM 系统</span>
        </div>
      </div>

      <nav class="sidebar__nav">
        <el-menu
          :default-active="activeRoute"
          router
          class="sidebar-menu"
          @select="handleMenuSelect"
        >
          <el-menu-item
            v-for="item in menuItems"
            :key="item.path"
            :index="item.path"
            class="sidebar-menu__item"
          >
            <el-icon class="sidebar-menu__icon">
              <component :is="item.icon" />
            </el-icon>
            <span class="sidebar-menu__label">{{ item.title }}</span>
          </el-menu-item>
        </el-menu>
      </nav>

      <div class="sidebar__footer">
        <div class="badge">
          <span class="badge-dot"></span>
          <span class="text-xs font-semibold text-upper">系统在线</span>
        </div>
      </div>
    </el-aside>

    <!-- 移动端遮罩 -->
    <div
      v-if="sidebarOpen"
      class="sidebar-overlay"
      @click="closeSidebar"
    ></div>

    <!-- 右侧主内容区 -->
    <el-container class="main-container">
      <el-header class="header glass" height="72px">
        <button class="header__menu-btn" @click="toggleSidebar">
          <el-icon size="24"><Menu /></el-icon>
        </button>
        <div class="header__title">
          <span class="serial-number">// {{ currentRouteName }}</span>
        </div>
        <div class="header__right">
          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-profile">
              <div class="user-avatar">
                <el-icon><UserFilled /></el-icon>
              </div>
              <div class="user-info">
                <span class="user-name">{{ userStore.userInfo?.realName || '用户' }}</span>
                <span class="user-role">{{ userStore.userInfo?.role || '成员' }}</span>
              </div>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="content">
        <router-view />
      </el-main>

      <!-- 移动端底部导航 -->
      <nav class="mobile-nav glass">
        <div
          v-for="item in menuItems.slice(0, 5)"
          :key="item.path"
          class="mobile-nav__item"
          :class="{ 'mobile-nav__item--active': activeRoute === item.path }"
          @click="handleNavClick(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span class="mobile-nav__label">{{ item.title }}</span>
        </div>
      </nav>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store'
import { ElMessageBox } from 'element-plus'
import {
  Grid,
  Menu,
  UserFilled,
  ArrowDown,
  SwitchButton,
  Odometer,
  User,
  Collection,
  Connection,
  ChatDotRound,
  Aim,
  AlarmClock,
  Promotion
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const sidebarOpen = ref(false)

const activeRoute = computed(() => route.path)

const currentRouteName = computed(() => {
  const names = {
    '/': '仪表盘',
    '/customers': '客户',
    '/customer': '客户详情',
    '/tags': '标签',
    '/graph': '图谱',
    '/chat': '聊天记录',
    '/simulation': '营销推演',
    '/tasks': '跟进任务',
    '/marketing': '批量营销'
  }
  return names[route.path] || route.name || '仪表盘'
})

const menuItems = [
  { path: '/', title: '仪表盘', icon: Odometer },
  { path: '/customers', title: '客户', icon: User },
  { path: '/tags', title: '标签', icon: Collection },
  { path: '/graph', title: '图谱', icon: Connection },
  { path: '/chat', title: '聊天', icon: ChatDotRound },
  { path: '/simulation', title: '营销推演', icon: Aim },
  { path: '/tasks', title: '跟进任务', icon: AlarmClock },
  { path: '/marketing', title: '批量营销', icon: Promotion }
]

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
  closeSidebar()
}

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出系统吗？', '退出登录', {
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
/* ===== 根容器：固定视口高度，Flex 横向排列 ===== */
.layout-root {
  height: 100vh;
  overflow: hidden;
}

/* ===== 侧边栏 ===== */
.sidebar {
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border-right: 1px solid var(--glass-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width 0.3s ease;
}

/* 移动端：侧边栏固定定位，滑入/滑出 */
@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    z-index: 100;
    transform: translateX(-100%);
    transition: transform 0.3s ease;
  }

  .sidebar--open {
    transform: translateX(0);
  }
}

/* ===== 主内容容器：flex:1 自动填充剩余空间 ===== */
.main-container {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* ===== Header ===== */
.header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 24px;
  flex-shrink: 0;
  border-radius: 0;
  border-top: none;
  border-left: none;
  border-right: none;
}

.header__menu-btn {
  display: none;
  background: none;
  border: none;
  padding: 8px;
  cursor: pointer;
  color: var(--gray-600);
  border-radius: var(--radius-sm);
  transition: var(--lab-transition);
}

.header__menu-btn:hover {
  background: var(--gray-100);
  color: var(--theme-primary);
}

@media (max-width: 768px) {
  .header__menu-btn {
    display: flex;
  }
}

.header__title {
  flex: 1;
}

.header__title .serial-number {
  font-size: 12px;
  font-weight: 600;
  color: var(--gray-500);
}

/* ===== 内容区：flex:1 + transition 响应侧边栏宽度变化 ===== */
.content {
  flex: 1;
  min-width: 0;
  padding: 24px;
  overflow-y: auto;
  transition: all 0.3s ease;
}

@media (max-width: 768px) {
  .content {
    padding: 16px;
    padding-bottom: 80px;
  }
}

/* ===== 遮罩 ===== */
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
    background: rgba(0, 0, 0, 0.3);
    z-index: 99;
  }
}

/* ===== 侧边栏 Logo ===== */
.sidebar__logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}

.logo-box {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-sm);
  background: var(--theme-gradient);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--shadow-primary);
}

.logo-text {
  display: flex;
  flex-direction: column;
}

.logo-title {
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0.1em;
  color: var(--color-dark);
}

.logo-subtitle {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.15em;
  color: var(--gray-400);
}

/* ===== 侧边栏导航 ===== */
.sidebar__nav {
  flex: 1;
  padding: 16px 12px;
  overflow-y: auto;
}

/* ===== 侧边栏底部 ===== */
.sidebar__footer {
  padding: 20px 24px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}

/* ===== 用户信息 ===== */
.header__right {
  flex-shrink: 0;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: var(--lab-transition);
  background: rgba(255, 255, 255, 0.5);
}

.user-profile:hover {
  background: rgba(255, 255, 255, 0.8);
}

.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-sm);
  background: var(--theme-gradient);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.user-info {
  display: flex;
  flex-direction: column;
}

@media (max-width: 640px) {
  .user-info {
    display: none;
  }
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-dark);
}

.user-role {
  font-size: 10px;
  font-weight: 500;
  color: var(--gray-400);
}

.user-arrow {
  font-size: 14px;
  color: var(--gray-400);
}

/* ===== 侧边栏菜单 ===== */
.sidebar-menu {
  background: transparent;
  border: none;
}

.sidebar-menu__item {
  height: 48px;
  margin: 4px 0;
  padding: 0 16px !important;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: var(--font-main);
  font-size: 14px;
  font-weight: 500;
  color: var(--gray-600);
  transition: var(--lab-transition);
}

.sidebar-menu__item:hover {
  background: rgba(98, 123, 234, 0.08);
  color: var(--theme-primary);
}

.sidebar-menu__item.is-active {
  background: var(--theme-primary-light);
  color: var(--theme-primary);
}

.sidebar-menu__icon {
  font-size: 18px;
  color: var(--gray-400);
}

.sidebar-menu__label {
  flex: 1;
}

/* ===== 移动端底部导航 ===== */
.mobile-nav {
  display: none;
}

@media (max-width: 768px) {
  .mobile-nav {
    display: flex;
    justify-content: space-around;
    align-items: center;
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    height: 64px;
    padding: 0 8px;
    z-index: 50;
    border-radius: 0;
    border-bottom: none;
    border-left: none;
    border-right: none;
  }
}

.mobile-nav__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 12px;
  cursor: pointer;
  color: var(--gray-400);
  border-radius: var(--radius-sm);
  transition: var(--lab-transition);
}

.mobile-nav__item--active {
  color: var(--theme-primary);
}

.mobile-nav__item .el-icon {
  font-size: 20px;
}

.mobile-nav__label {
  font-size: 10px;
  font-weight: 600;
}
</style>

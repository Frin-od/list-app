<template>
  <div class="layout-container">
    <!-- Sidebar Navigation - Glass Panel -->
    <aside class="sidebar" :class="{ 'sidebar--open': sidebarOpen }">
      <!-- Logo -->
      <div class="sidebar__logo">
        <div class="logo-box">
          <el-icon size="20"><Grid /></el-icon>
        </div>
        <div class="logo-text">
          <span class="logo-title">CLEAR</span>
          <span class="logo-subtitle">CRM SYSTEM</span>
        </div>
      </div>

      <!-- Navigation Menu -->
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

      <!-- Sidebar Footer -->
      <div class="sidebar__footer">
        <div class="badge">
          <span class="badge-dot"></span>
          <span class="text-xs font-semibold text-upper">System Online</span>
        </div>
      </div>
    </aside>

    <!-- Mobile Overlay -->
    <div
      v-if="sidebarOpen"
      class="sidebar-overlay"
      @click="closeSidebar"
    ></div>

    <!-- Main Content Area -->
    <div class="main-wrapper">
      <!-- Header - Glass Navigation Bar -->
      <header class="header glass">
        <!-- Mobile Menu Button -->
        <button class="header__menu-btn" @click="toggleSidebar">
          <el-icon size="24"><Menu /></el-icon>
        </button>

        <!-- Page Title -->
        <div class="header__title">
          <span class="serial-number">// {{ currentRouteName }}</span>
        </div>

        <!-- Header Right -->
        <div class="header__right">
          <!-- User Dropdown -->
          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-profile">
              <div class="user-avatar">
                <el-icon><UserFilled /></el-icon>
              </div>
              <div class="user-info">
                <span class="user-name">{{ userStore.userInfo?.realName || 'User' }}</span>
                <span class="user-role">{{ userStore.userInfo?.role || 'Member' }}</span>
              </div>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  <span>Logout</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- Page Content -->
      <main class="content">
        <router-view />
      </main>

      <!-- Mobile Bottom Navigation -->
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
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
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
  Aim
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const sidebarOpen = ref(false)

const activeRoute = computed(() => route.path)

const currentRouteName = computed(() => {
  const names = {
    '/': 'Dashboard',
    '/customers': 'Customers',
    '/customer': 'Customer Detail',
    '/tags': 'Tags',
    '/graph': 'Graph',
    '/chat': 'Chat Records',
    '/simulation': 'Simulation'
  }
  return names[route.path] || route.name || 'Dashboard'
})

const menuItems = [
  { path: '/', title: 'Dashboard', icon: Odometer },
  { path: '/customers', title: 'Customers', icon: User },
  { path: '/tags', title: 'Tags', icon: Collection },
  { path: '/graph', title: 'Graph', icon: Connection },
  { path: '/chat', title: 'Chat', icon: ChatDotRound },
  { path: '/simulation', title: 'Simulation', icon: Aim }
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
    ElMessageBox.confirm('确定要退出系统吗？', 'Logout', {
      confirmButtonText: 'Confirm',
      cancelButtonText: 'Cancel',
      type: 'warning'
    }).then(() => {
      userStore.logout()
      router.push('/login')
    })
  }
}
</script>

<style scoped>
/* === Layout Container === */
.layout-container {
  display: flex;
  min-height: 100vh;
}

/* === Sidebar === */
.sidebar {
  width: 260px;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border-right: 1px solid var(--glass-border);
  display: flex;
  flex-direction: column;
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  z-index: 100;
  transition: transform 0.3s ease;
}

@media (max-width: 768px) {
  .sidebar {
    transform: translateX(-100%);
  }
  .sidebar--open {
    transform: translateX(0);
  }
}

/* === Logo === */
.sidebar__logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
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
  text-transform: uppercase;
}

/* === Navigation === */
.sidebar__nav {
  flex: 1;
  padding: 16px 12px;
  overflow-y: auto;
}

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

.sidebar-menu__item.is-active .sidebar-menu__icon {
  color: var(--theme-primary);
}

.sidebar-menu__icon {
  font-size: 18px;
  color: var(--gray-400);
}

.sidebar-menu__label {
  flex: 1;
}

/* === Sidebar Footer === */
.sidebar__footer {
  padding: 20px 24px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
}

/* === Sidebar Overlay (Mobile) === */
.sidebar-overlay {
  display: none;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  z-index: 99;
}

@media (max-width: 768px) {
  .sidebar-overlay {
    display: block;
  }
}

/* === Main Wrapper === */
.main-wrapper {
  flex: 1;
  margin-left: 260px;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

@media (max-width: 768px) {
  .main-wrapper {
    margin-left: 0;
  }
}

/* === Header === */
.header {
  height: var(--nav-height);
  padding: 0 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  position: sticky;
  top: 0;
  z-index: 50;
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

/* === User Profile === */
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
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.user-arrow {
  font-size: 14px;
  color: var(--gray-400);
}

/* === Content === */
.content {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .content {
    padding: 16px;
    padding-bottom: 80px;
  }
}

/* === Mobile Bottom Navigation === */
.mobile-nav {
  display: none;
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

@media (max-width: 768px) {
  .mobile-nav {
    display: flex;
    justify-content: space-around;
    align-items: center;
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
  text-transform: uppercase;
  letter-spacing: 0.05em;
}
</style>

<template>
  <el-container class="layout-root">
    <!-- 顶部导航栏 + 浮层下拉（包裹层用于定位） -->
    <div class="navbar-wrapper">
      <header class="scandi-navbar">
        <!-- Logo -->
        <router-link to="/" class="navbar__logo">
          <div class="logo-box">
            <el-icon size="18"><Grid /></el-icon>
          </div>
          <span class="navbar__logo-text">CLEAR CRM</span>
        </router-link>

        <!-- 桌面端导航链接 -->
        <nav class="navbar__links">
          <router-link
            v-for="item in menuItems"
            :key="item.path"
            :to="item.path"
            class="navbar__link"
            :class="{ 'navbar__link--active': isActive(item.path) }"
          >
            <el-icon class="navbar__link-icon"><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </router-link>
        </nav>

        <!-- 右侧：用户下拉 -->
        <div class="navbar__right">
          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-profile">
              <div class="user-avatar">
                <el-icon size="16"><UserFilled /></el-icon>
              </div>
              <span class="user-name">{{ userStore.userInfo?.realName || '用户' }}</span>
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

          <!-- 移动端菜单按钮 -->
          <button class="navbar__menu-btn" @click="toggleMobileMenu">
            <el-icon size="22"><Menu /></el-icon>
          </button>
        </div>
      </header>

      <!-- 浮层下拉菜单：绝对定位，贴导航栏下边缘，覆盖主内容 -->
      <transition name="slide-down">
        <div v-if="mobileMenuOpen" class="mobile-menu">
          <router-link
            v-for="item in menuItems"
            :key="item.path"
            :to="item.path"
            class="mobile-menu__link"
            :class="{ 'mobile-menu__link--active': isActive(item.path) }"
            @click="closeMobileMenu"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </router-link>
        </div>
      </transition>
    </div>

    <!-- 半透明遮罩：点击外部区域关闭菜单 -->
    <transition name="fade">
      <div v-if="mobileMenuOpen" class="mobile-menu__backdrop" @click="closeMobileMenu" />
    </transition>

    <!-- 分割线 -->
    <div class="scandi-divider"></div>

    <!-- 主内容区 -->
    <el-main class="content">
      <div class="content__inner">
        <router-view />
      </div>
    </el-main>

    <!-- 移动端底部导航 -->
    <nav class="mobile-nav">
      <div
        v-for="item in menuItems.slice(0, 5)"
        :key="item.path"
        class="mobile-nav__item"
        :class="{ 'mobile-nav__item--active': isActive(item.path) }"
        @click="handleNavClick(item.path)"
      >
        <el-icon size="20"><component :is="item.icon" /></el-icon>
        <span class="mobile-nav__label">{{ item.title }}</span>
      </div>
    </nav>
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
const mobileMenuOpen = ref(false)

const currentRouteName = computed(() => {
  const names = {
    '/': '首页',
    '/customers': '客户',
    '/customer': '客户详情',
    '/tags': '标签',
    '/graph': '图谱',
    '/chat': '聊天记录',
    '/simulation': '营销推演',
    '/tasks': '跟进任务',
    '/marketing': '批量营销'
  }
  return names[route.path] || route.name || '首页'
})

const menuItems = [
  { path: '/', title: '首页', icon: Odometer },
  { path: '/customers', title: '客户', icon: User },
  { path: '/tags', title: '标签', icon: Collection },
  { path: '/graph', title: '图谱', icon: Connection },
  { path: '/chat', title: '聊天', icon: ChatDotRound },
  { path: '/simulation', title: '营销推演', icon: Aim },
  { path: '/tasks', title: '跟进任务', icon: AlarmClock },
  { path: '/marketing', title: '批量营销', icon: Promotion }
]

function isActive(path) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}

function toggleMobileMenu() {
  mobileMenuOpen.value = !mobileMenuOpen.value
}

function closeMobileMenu() {
  mobileMenuOpen.value = false
}

function handleNavClick(path) {
  router.push(path)
  closeMobileMenu()
}

function handleCommand(command) {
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
/* ===== 根容器 ===== */
.layout-root {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: var(--scandi-bg);
}

/* 顶部导航栏的包裹层：让浮层相对其定位 */
.navbar-wrapper {
  position: relative;
  flex-shrink: 0;
}

/* ===== 顶部导航栏 ===== */
.scandi-navbar {
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 0 24px;
  flex-shrink: 0;
  background: var(--scandi-card);
  border-bottom: 1px solid var(--scandi-border);
  height: 64px;
}

/* Logo */
.navbar__logo {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex-shrink: 0;
}

.navbar__logo-text {
  font-size: 16px;
  font-weight: 700;
  color: var(--scandi-text);
  letter-spacing: -0.02em;
}

/* 桌面导航链接 */
.navbar__links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  overflow-x: auto;
}

.navbar__link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  font-size: 13px;
  font-weight: 500;
  color: var(--scandi-text-muted);
  text-decoration: none;
  border-radius: var(--radius-sm);
  transition: var(--lab-transition);
  white-space: nowrap;
  position: relative;
}

.navbar__link::after {
  content: '';
  position: absolute;
  bottom: 2px;
  left: 14px;
  right: 14px;
  height: 2px;
  background: var(--scandi-wood);
  border-radius: 2px;
  opacity: 0;
  transform: scaleX(0);
  transition: all 0.2s ease;
}

.navbar__link:hover {
  color: var(--scandi-wood);
  background: var(--scandi-wood-light);
}

.navbar__link--active {
  color: var(--scandi-wood);
  font-weight: 600;
}

.navbar__link--active::after {
  opacity: 1;
  transform: scaleX(1);
}

.navbar__link-icon {
  font-size: 16px;
}

/* 右侧区域 */
.navbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

/* 用户信息 */
.user-profile {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: var(--lab-transition);
}

.user-profile:hover {
  background: var(--scandi-wood-light);
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  background: var(--scandi-wood);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--scandi-text);
}

.user-arrow {
  font-size: 12px;
  color: var(--scandi-text-muted);
}

/* 移动端菜单按钮 */
.navbar__menu-btn {
  display: none;
  background: none;
  border: none;
  padding: 8px;
  cursor: pointer;
  color: var(--scandi-text);
  border-radius: var(--radius-sm);
  transition: var(--lab-transition);
}

.navbar__menu-btn:hover {
  background: var(--scandi-wood-light);
}

/* ===== 分割线 ===== */
.scandi-divider {
  height: 1px;
  background: var(--scandi-border);
  flex-shrink: 0;
}

/* ===== 主内容区 ===== */
.content {
  flex: 1;
  overflow-y: auto;
  padding: 0;
}

.content__inner {
  max-width: 80rem;
  margin: 0 auto;
  padding: 32px 24px;
}

/* ===== 移动端下拉菜单（浮层，桌面端隐藏） ===== */
.mobile-menu {
  display: none;
  position: absolute;
  top: calc(100% + 8px);   /* 紧贴导航栏下边缘，加 8px 间距 */
  right: 16px;             /* 与菜单按钮对齐 */
  z-index: 100;
  min-width: 220px;
  max-width: calc(100vw - 32px);
  padding: 8px;
  background: var(--scandi-card);
  border: 1px solid var(--scandi-border);
  border-radius: 14px;
  box-shadow: var(--scandi-shadow-lg);
  flex-direction: column;
  gap: 2px;
}

.mobile-menu__backdrop {
  display: none;
  position: fixed;
  inset: 64px 0 0 0;       /* 顶部避开 64px 高的导航栏 */
  background: rgba(0, 0, 0, 0.18);
  z-index: 90;
}

/* ===== 响应式 ===== */
@media (max-width: 1024px) {
  .navbar__links {
    display: none;
  }

  .navbar__menu-btn {
    display: flex;
  }

  .user-name {
    display: none;
  }

  .mobile-menu,
  .mobile-menu__backdrop {
    display: flex;
  }

  .mobile-menu__backdrop {
    inset: 64px 0 0 0;
  }
}

@media (max-width: 768px) {
  .mobile-menu {
    right: 8px;
  }

  .mobile-menu__backdrop {
    inset: 64px 0 64px 0;   /* 底部额外避开 64px 高的底部 tab bar */
  }
}

/* 移动端菜单项：Scandi 风格小行 */
.mobile-menu__link {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  font-size: 14px;
  font-weight: 500;
  color: var(--scandi-text-secondary);
  text-decoration: none;
  border-radius: var(--radius-sm);
  transition: background 0.18s ease, color 0.18s ease;
  white-space: nowrap;
}

.mobile-menu__link:hover,
.mobile-menu__link--active {
  color: var(--scandi-wood);
  background: var(--scandi-wood-light);
}

/* ===== 响应式 ===== */
@media (max-width: 1024px) {
  .navbar__links {
    display: none;
  }

  .navbar__menu-btn {
    display: flex;
  }

  .user-name {
    display: none;
  }

  .mobile-menu {
    display: flex;
    flex-direction: column;
    background: var(--scandi-card);
    border-bottom: 1px solid var(--scandi-border);
    padding: 8px;
    max-height: 60vh;
    overflow-y: auto;
  }

  .mobile-menu__link {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 16px;
    font-size: 14px;
    font-weight: 500;
    color: var(--scandi-text-secondary);
    text-decoration: none;
    border-radius: var(--radius-sm);
    transition: var(--lab-transition);
  }

  .mobile-menu__link:hover,
  .mobile-menu__link--active {
    color: var(--scandi-wood);
    background: var(--scandi-wood-light);
  }
}

/* ===== 移动端底部导航 ===== */
.mobile-nav {
  display: none;
}

@media (max-width: 768px) {
  .content__inner {
    padding: 16px;
    padding-bottom: 80px;
  }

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
    background: var(--scandi-card);
    border-top: 1px solid var(--scandi-border);
  }

  .mobile-nav__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
    padding: 6px 10px;
    cursor: pointer;
    color: var(--scandi-text-muted);
    border-radius: var(--radius-sm);
    transition: var(--lab-transition);
  }

  .mobile-nav__item--active {
    color: var(--scandi-wood);
  }

  .mobile-nav__label {
    font-size: 10px;
    font-weight: 600;
  }
}

/* 下拉菜单动画 */
.slide-down-enter-active,
.slide-down-leave-active {
  transition: all 0.22s ease;
}

.slide-down-enter-from,
.slide-down-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

/* 遮罩淡入淡出 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.22s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>

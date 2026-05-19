<template>
  <router-view v-slot="{ Component }">
    <transition name="fade" mode="out-in">
      <component :is="Component" />
    </transition>
  </router-view>
</template>

<script setup>
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  overflow-x: hidden;
  max-width: 100vw;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', '微软雅黑', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  font-size: 16px;
}

#app {
  height: 100vh;
  overflow-x: hidden;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.el-dialog {
  max-width: 90vw;
}

@media (max-width: 480px) {
  .el-dialog {
    max-width: 95vw;
    margin: 10px auto !important;
  }
  
  .el-dialog__header {
    padding: 12px 16px;
  }
  
  .el-dialog__body {
    padding: 16px;
  }
  
  .el-dialog__footer {
    padding: 12px 16px;
  }
}

.el-form-item__label {
  font-size: 0.875rem;
}

@media (max-width: 480px) {
  .el-form-item__label {
    font-size: 0.8125rem;
  }
  
  .el-button {
    min-height: 44px;
    font-size: 0.875rem;
  }
}

.el-input__inner {
  min-height: 44px !important;
}

.el-tag {
  font-size: 0.75rem;
}

@media (max-width: 480px) {
  .el-avatar {
    width: 48px !important;
    height: 48px !important;
    line-height: 48px !important;
  }
}
</style>

<template>
  <div class="login-page">
    <div class="login-container">
      <!-- Login Card - Frosted White Glass -->
      <div class="login-card glass-card">
        <!-- Logo -->
        <div class="login-header">
          <div class="logo-box">
            <el-icon size="28"><Grid /></el-icon>
          </div>
          <h1 class="login-title">CLEAR<span class="gradient-text">CRM</span></h1>
          <p class="login-subtitle">客户关系管理</p>
        </div>

        <!-- Login Form -->
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          @keyup.enter="handleLogin"
          class="login-form"
        >
          <el-form-item prop="username" class="form-item">
            <label class="form-label">用户名</label>
            <el-input
              v-model="loginForm.username"
              placeholder="请输入用户名"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item prop="password" class="form-item">
            <label class="form-label">密码</label>
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item class="form-item">
            <el-button
              type="primary"
              size="large"
              :loading="loading"
              @click="handleLogin"
              class="btn-primary btn-lg"
            >
              <span v-if="!loading">登录</span>
              <span v-else>认证中...</span>
            </el-button>
          </el-form-item>
        </el-form>

        <!-- Register Link -->
        <div class="login-footer">
          <span class="footer-text">还没有账户？</span>
          <a class="footer-link" @click="showRegisterDialog">创建账户</a>
        </div>
      </div>

      <!-- Features Preview -->
      <div class="features-preview">
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-blue);">
            <el-icon style="color: var(--theme-primary);"><User /></el-icon>
          </div>
          <span>客户管理</span>
        </div>
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-mint);">
            <el-icon style="color: var(--lab-success);"><CollectionTag /></el-icon>
          </div>
          <span>智能标签</span>
        </div>
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-peach);">
            <el-icon style="color: var(--lab-warning);"><Connection /></el-icon>
          </div>
          <span>关系图谱</span>
        </div>
      </div>
    </div>

    <!-- Register Dialog -->
    <el-dialog v-model="registerDialogVisible" title="创建账户" width="420px" class="glass-dialog">
      <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="registerForm.username" placeholder="请设置用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="registerForm.password" type="password" placeholder="请设置密码（至少6个字符）" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="请再次输入密码" show-password />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="registerForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="registerLoading" @click="handleRegister">创建账户</el-button>
      </template>
    </el-dialog>

    <!-- Change Password Dialog -->
    <el-dialog v-model="changePasswordDialogVisible" title="重置密码" width="420px" class="glass-dialog">
      <el-form ref="changePasswordFormRef" :model="changePasswordForm" :rules="changePasswordRules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="changePasswordForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="changePasswordForm.oldPassword" type="password" placeholder="请输入旧密码" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="changePasswordForm.newPassword" type="password" placeholder="请输入新密码（至少6个字符）" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="changePasswordForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changePasswordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="changePasswordLoading" @click="handleChangePassword">重置密码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, Grid, CollectionTag, Connection } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store'
import request from '@/api/request'

const router = useRouter()
const userStore = useUserStore()
const loginFormRef = ref()
const loading = ref(false)

// Register Dialog
const registerDialogVisible = ref(false)
const registerLoading = ref(false)
const registerFormRef = ref()
const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: ''
})

// Change Password Dialog
const changePasswordDialogVisible = ref(false)
const changePasswordLoading = ref(false)
const changePasswordFormRef = ref()
const changePasswordForm = reactive({
  username: '',
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const validateChangePasswordConfirm = (rule, value, callback) => {
  if (value !== changePasswordForm.newPassword) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }]
}

const changePasswordRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少6个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateChangePasswordConfirm, trigger: 'blur' }
  ]
}

const showRegisterDialog = () => {
  registerDialogVisible.value = true
}

const showChangePasswordDialog = () => {
  changePasswordDialogVisible.value = true
}

const handleRegister = async () => {
  try {
    await registerFormRef.value.validate()
    registerLoading.value = true
    await request.post('/auth/register', {
      username: registerForm.username,
      password: registerForm.password,
      realName: registerForm.realName
    })
    ElMessage.success('账户创建成功！')
    registerDialogVisible.value = false
    registerFormRef.value.resetFields()
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('注册失败')
    }
  } finally {
    registerLoading.value = false
  }
}

const handleChangePassword = async () => {
  try {
    await changePasswordFormRef.value.validate()
    changePasswordLoading.value = true
    await request.post('/auth/change-password', {
      username: changePasswordForm.username,
      oldPassword: changePasswordForm.oldPassword,
      newPassword: changePasswordForm.newPassword
    })
    ElMessage.success('密码修改成功！')
    changePasswordDialogVisible.value = false
    changePasswordFormRef.value.resetFields()
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('密码修改失败')
    }
  } finally {
    changePasswordLoading.value = false
  }
}

const loginForm = reactive({
  username: '',
  password: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  try {
    await loginFormRef.value.validate()
    loading.value = true

    const data = await request.post('/auth/login', loginForm)

    if (data.token) {
      userStore.setToken(data.token)
    }
    userStore.setUserInfo({
      username: data.username,
      realName: data.realName,
      role: data.role
    })
    ElMessage.success('欢迎回来！')
    router.push('/')
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('认证失败')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.login-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 32px;
  width: 100%;
  max-width: 420px;
}

/* Login Card */
.login-card {
  width: 100%;
  padding: 40px;
}

@media (max-width: 480px) {
  .login-card {
    padding: 24px 20px;
  }
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo-box {
  width: 64px;
  height: 64px;
  border-radius: var(--radius-md);
  background: var(--theme-gradient);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
  box-shadow: var(--shadow-primary);
}

.login-title {
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 0.1em;
  color: var(--color-dark);
  margin-bottom: 8px;
}

.login-subtitle {
  font-size: 13px;
  color: var(--gray-500);
  font-weight: 500;
}

/* Form */
.login-form {
  margin-top: 0;
}

.form-item {
  margin-bottom: 20px;
}

.form-item :deep(.el-form-item__label) {
  font-family: var(--font-main);
  font-weight: 600;
  font-size: 13px;
  color: var(--gray-700);
  padding-bottom: 8px;
}

.form-label {
  display: block;
  font-family: var(--font-main);
  font-weight: 600;
  font-size: 13px;
  color: var(--gray-700);
  margin-bottom: 8px;
}

/* Buttons */
.btn-primary {
  width: 100%;
  height: 48px;
  font-size: 15px;
  font-weight: 700;
  border-radius: var(--radius-sm);
}

.btn-lg {
  height: 52px;
  padding: 0 32px;
  font-size: 15px;
}

/* Login Footer */
.login-footer {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding-top: 24px;
  border-top: 1px solid var(--gray-200);
}

.footer-text {
  font-size: 13px;
  color: var(--gray-500);
}

.footer-link {
  font-size: 13px;
  font-weight: 600;
  color: var(--theme-primary);
  cursor: pointer;
  transition: var(--lab-transition);
}

.footer-link:hover {
  color: var(--theme-primary-dark);
}

/* Features Preview */
.features-preview {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  justify-content: center;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 500;
  color: var(--gray-600);
}

.feature-icon {
  flex-shrink: 0;
}

/* Glass Dialog */
.glass-dialog :deep(.el-dialog) {
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur-lg);
  -webkit-backdrop-filter: var(--glass-blur-lg);
}

@media (max-width: 460px) {
  .glass-dialog :deep(.el-dialog) {
    width: 92% !important;
    margin: 0 auto;
  }
}

.glass-dialog :deep(.el-dialog__header) {
  font-family: var(--font-display);
  font-weight: 600;
  font-size: 18px;
  padding: 24px 28px;
  background: transparent;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
}

@media (max-width: 460px) {
  .glass-dialog :deep(.el-dialog__header) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__body) {
  padding: 28px;
}

@media (max-width: 460px) {
  .glass-dialog :deep(.el-dialog__body) {
    padding: 20px 16px;
  }
}

.glass-dialog :deep(.el-dialog__footer) {
  padding: 20px 28px;
  border-top: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
}

@media (max-width: 460px) {
  .glass-dialog :deep(.el-dialog__footer) {
    padding: 16px;
  }
}

.glass-dialog :deep(.el-form-item__label) {
  font-family: var(--font-main);
  font-weight: 600;
  font-size: 13px;
  color: var(--gray-700);
}
</style>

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
          <p class="login-subtitle">Customer Relationship Management</p>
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
            <label class="form-label">Username</label>
            <el-input
              v-model="loginForm.username"
              placeholder="Enter your username"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item prop="password" class="form-item">
            <label class="form-label">Password</label>
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="Enter your password"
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
              <span v-if="!loading">Sign In</span>
              <span v-else>Authenticating...</span>
            </el-button>
          </el-form-item>
        </el-form>

        <!-- Register Link -->
        <div class="login-footer">
          <span class="footer-text">Don't have an account?</span>
          <a class="footer-link" @click="showRegisterDialog">Create Account</a>
        </div>
      </div>

      <!-- Features Preview -->
      <div class="features-preview">
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-blue);">
            <el-icon style="color: var(--theme-primary);"><User /></el-icon>
          </div>
          <span>Customer Management</span>
        </div>
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-mint);">
            <el-icon style="color: var(--lab-success);"><CollectionTag /></el-icon>
          </div>
          <span>Smart Tagging</span>
        </div>
        <div class="feature-item">
          <div class="feature-icon icon-box icon-box--sm" style="background: var(--pastel-peach);">
            <el-icon style="color: var(--lab-warning);"><Connection /></el-icon>
          </div>
          <span>Relationship Graph</span>
        </div>
      </div>
    </div>

    <!-- Register Dialog -->
    <el-dialog v-model="registerDialogVisible" title="Create Account" width="420px" class="glass-dialog">
      <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-position="top">
        <el-form-item label="Username" prop="username">
          <el-input v-model="registerForm.username" placeholder="Choose a username" />
        </el-form-item>
        <el-form-item label="Password" prop="password">
          <el-input v-model="registerForm.password" type="password" placeholder="Create password (min 6 chars)" show-password />
        </el-form-item>
        <el-form-item label="Confirm Password" prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="Confirm your password" show-password />
        </el-form-item>
        <el-form-item label="Real Name" prop="realName">
          <el-input v-model="registerForm.realName" placeholder="Enter your real name" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerDialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="registerLoading" @click="handleRegister">Create Account</el-button>
      </template>
    </el-dialog>

    <!-- Change Password Dialog -->
    <el-dialog v-model="changePasswordDialogVisible" title="Reset Password" width="420px" class="glass-dialog">
      <el-form ref="changePasswordFormRef" :model="changePasswordForm" :rules="changePasswordRules" label-position="top">
        <el-form-item label="Username" prop="username">
          <el-input v-model="changePasswordForm.username" placeholder="Enter your username" />
        </el-form-item>
        <el-form-item label="Old Password" prop="oldPassword">
          <el-input v-model="changePasswordForm.oldPassword" type="password" placeholder="Enter old password" show-password />
        </el-form-item>
        <el-form-item label="New Password" prop="newPassword">
          <el-input v-model="changePasswordForm.newPassword" type="password" placeholder="Enter new password (min 6 chars)" show-password />
        </el-form-item>
        <el-form-item label="Confirm New Password" prop="confirmPassword">
          <el-input v-model="changePasswordForm.confirmPassword" type="password" placeholder="Confirm new password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changePasswordDialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="changePasswordLoading" @click="handleChangePassword">Reset Password</el-button>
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
    callback(new Error('Passwords do not match'))
  } else {
    callback()
  }
}

const validateChangePasswordConfirm = (rule, value, callback) => {
  if (value !== changePasswordForm.newPassword) {
    callback(new Error('Passwords do not match'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [{ required: true, message: 'Username is required', trigger: 'blur' }],
  password: [
    { required: true, message: 'Password is required', trigger: 'blur' },
    { min: 6, message: 'Minimum 6 characters', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: 'Please confirm your password', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  realName: [{ required: true, message: 'Real name is required', trigger: 'blur' }]
}

const changePasswordRules = {
  username: [{ required: true, message: 'Username is required', trigger: 'blur' }],
  oldPassword: [{ required: true, message: 'Old password is required', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'New password is required', trigger: 'blur' },
    { min: 6, message: 'Minimum 6 characters', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: 'Please confirm your password', trigger: 'blur' },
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
    ElMessage.success('Account created successfully!')
    registerDialogVisible.value = false
    registerFormRef.value.resetFields()
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('Registration failed')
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
    ElMessage.success('Password changed successfully!')
    changePasswordDialogVisible.value = false
    changePasswordFormRef.value.resetFields()
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('Password change failed')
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
  username: [{ required: true, message: 'Username is required', trigger: 'blur' }],
  password: [{ required: true, message: 'Password is required', trigger: 'blur' }]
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
    ElMessage.success('Welcome back!')
    router.push('/')
  } catch (error) {
    if (error.response?.data?.message) {
      ElMessage.error(error.response.data.message)
    } else {
      ElMessage.error('Authentication failed')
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

.glass-dialog :deep(.el-dialog__header) {
  font-family: var(--font-display);
  font-weight: 600;
  font-size: 18px;
  padding: 24px 28px;
  background: transparent;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
}

.glass-dialog :deep(.el-dialog__body) {
  padding: 28px;
}

.glass-dialog :deep(.el-dialog__footer) {
  padding: 20px 28px;
  border-top: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
}

.glass-dialog :deep(.el-form-item__label) {
  font-family: var(--font-main);
  font-weight: 600;
  font-size: 13px;
  color: var(--gray-700);
}
</style>

/**
 * request.js — 整个前端和后端通信的"总管家"
 * ============================================
 *
 * 你可以把它理解成一个"快递员"：
 * 每次前端需要从后端拿数据或向后端发送数据时，
 * 都通过这个快递员来送信和收信。
 *
 * 它做了什么？
 * 1. 记住后端地址（baseURL）
 * 2. 每次发信时自动带上"身份证"（JWT token）
 * 3. 收到回信后自动拆信封（提取 data）
 * 4. 如果身份证过期了（401），自动跳转登录页
 *
 * 技术说明：
 * - axios 是一个 JavaScript 的 HTTP 客户端库，用来发网络请求
 * - 类似浏览器里的 fetch，但功能更强（拦截器、自动 JSON 转换等）
 */

// ============================================================
// 第 1 步：引入依赖
// ============================================================

// 从安装的 axios 包中引入 axios 对象
// axios 是用来发送 HTTP 请求的第三方库（类似于浏览器自带的 fetch）
import axios from 'axios'

// 从 Element Plus UI 组件库中引入消息提示函数
// ElMessage 会在页面右上角弹出一个提示条（成功/失败/警告）
import { ElMessage } from 'element-plus'

// 从项目的全局状态管理（Pinia Store）中引入用户状态
// useUserStore 可以获取当前登录用户的 token（身份证）和用户信息
import { useUserStore } from '@/store'

// ============================================================
// 第 2 步：创建 axios 实例（快递员上岗）
// ============================================================

// axios.create() 创建一个"定制版"的 HTTP 客户端
// 和直接使用 axios 的区别是：可以预设一些配置，之后所有请求自动使用
const request = axios.create({
  // baseURL：后端接口的基础地址
  // 之后写 '/tag/list' 时，实际请求的是 '/api/v1/tag/list'
  baseURL: '/api/v1',

  // timeout：超时时间，单位是毫秒
  // 60000 表示 60 秒。AI 接口（DashScope）响应可能需 15-30 秒
  timeout: 60000
})

// ============================================================
// 第 3 步：请求拦截器 — 发信前自动贴"邮票"
// ============================================================

// 拦截器（interceptor）是 axios 的核心功能之一
// "请求拦截器" = 在每次请求真正发出去之前，先执行一段代码
// 这里的作用是：自动把用户的 JWT token 贴在请求头里
//
// JWT（JSON Web Token）是什么？
// 用户登录成功后，后端会返回一个加密的字符串（token）
// 之后的每次请求都要带上这个 token，后端才能认出"你是谁"
// 就像进小区要刷门禁卡 — 登录 = 办卡，token = 门禁卡

// request.interceptors.request.use() 接受两个参数：
//   第一个参数：请求成功的处理函数（在发出去之前做点什么）
//   第二个参数：请求失败的处理函数（极少触发）
request.interceptors.request.use(
  // ----- 参数 1：请求发出前的处理函数 -----
  (config) => {
    // 获取用户状态（从 Pinia Store 中读取）
    // useUserStore() 返回一个包含 token、userInfo 等属性的对象
    const userStore = useUserStore()

    // 如果用户已经登录（token 不为空）
    if (userStore.token) {
      // 在请求头中添加 Authorization 字段
      // 格式：Bearer （空格） + token 字符串
      // 这是 HTTP 标准的认证头格式，后端会解析这个头来验证身份
      // 反引号 ` ` 是 JavaScript 的模板字符串，可以在里面嵌入变量 ${}
      config.headers.Authorization = `Bearer ${userStore.token}`
    }

    // 必须返回 config，否则请求会被拦截器吞掉
    return config
  },

  // ----- 参数 2：请求出错时的处理函数 -----
  (error) => {
    // Promise.reject() 把错误继续往下传，给后面的 catch 处理
    return Promise.reject(error)
  }
)

// ============================================================
// 第 4 步：响应拦截器 — 收信后自动"拆信封"
// ============================================================

// "响应拦截器" = 每次收到后端返回的数据后，先执行一段代码
// 这里的作用是：
//   1. 检查后端返回的状态码（code）
//   2. 如果是 200，提取 data 字段（后端的统一返回格式是 {code, message, data}）
//   3. 如果不是 200，弹出错误提示
//   4. 如果是 401（未登录/token 过期），自动跳转到登录页

// request.interceptors.response.use() 同样接受两个参数：
//   第一个参数：HTTP 请求成功（状态码 2xx）时的处理
//   第二个参数：HTTP 请求失败（状态码非 2xx，如 401/500）时的处理
request.interceptors.response.use(
  // ----- 参数 1：HTTP 请求成功的处理 -----
  (response) => {
    // 后端的统一返回格式：{ code: 200, message: "success", data: {...} }
    // 这是解构赋值 — 把 response.data 里的 code、message、data 分别取出来
    const { code, message, data } = response.data

    // 判断业务状态码
    if (code === 200) {
      // 成功：只返回 data 部分
      // 这样调用方（如 getTagList()）拿到的就是纯净的业务数据
      // 不需要每次都自己写 response.data.data
      return data
    } else {
      // 业务失败：弹出错误提示，并抛出一个异常
      // message || '请求失败' 的意思是：如果 message 有值就用它，否则用默认文案
      ElMessage.error(message || '请求失败')
      return Promise.reject(new Error(message))
    }
  },

  // ----- 参数 2：HTTP 请求失败的处理（网络错误、服务器 500 等）-----
  (error) => {
    // error.response 是后端返回的错误响应对象
    const { response } = error

    // ?. 是可选链操作符：如果 response 是 null/undefined，直接返回 undefined 而不报错
    if (response?.status === 401) {
      // 401 Unauthorized = 未授权，说明 token 过期或无效
      // 处理流程：清空本地登录状态 → 跳转到登录页
      const userStore = useUserStore()
      userStore.logout()                          // 清空 token 和 userInfo
      window.location.href = '/login'             // 跳转登录页
      ElMessage.error('登录已过期，请重新登录')
    } else {
      // 其他错误（500 服务器错误、网络断开等）
      // 同样用可选链安全读取 message，没有则用默认文案
      ElMessage.error(response?.data?.message || '网络错误')
    }

    // 把错误继续往下传，让调用方的 catch 也能捕获到
    return Promise.reject(error)
  }
)

// ============================================================
// 第 5 步：导出
// ============================================================

// export default 是 ES6 模块语法，表示"把这个东西作为默认导出"
// 其他文件可以通过 import request from './request' 来引入
export default request

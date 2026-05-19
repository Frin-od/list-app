import { ref } from 'vue'

/**
 * 统一管理异步调用的 loading / error 状态
 * 替代各组件中重复的 try/catch + loading ref 模式
 *
 * @param {Function} fn - 异步函数
 * @returns {{ loading, error, execute }}
 *
 * Usage:
 *   const { loading, execute: fetchTags } = useAsync(getTagList)
 *   tagList.value = await fetchTags()
 *   // loading.value 自动管理，error.value 自动捕获
 */
export function useAsync(fn) {
  const loading = ref(false)
  const error = ref(null)

  async function execute(...args) {
    loading.value = true
    error.value = null
    try {
      return await fn(...args)
    } catch (e) {
      error.value = e
      throw e
    } finally {
      loading.value = false
    }
  }

  return { loading, error, execute }
}

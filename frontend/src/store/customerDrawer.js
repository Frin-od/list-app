import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useCustomerDrawerStore = defineStore('customerDrawer', () => {
  const drawerVisible = ref(false)
  const currentCustomerId = ref(null)

  const openDrawer = (customerId) => {
    currentCustomerId.value = customerId
    drawerVisible.value = true
  }

  const closeDrawer = () => {
    drawerVisible.value = false
    currentCustomerId.value = null
  }

  return {
    drawerVisible,
    currentCustomerId,
    openDrawer,
    closeDrawer
  }
})

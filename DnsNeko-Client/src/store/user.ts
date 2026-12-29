import { reactive } from 'vue'
import type { UserInfo } from '@/api/auth'

interface UserState {
  userInfo: UserInfo | null
  adminInfo: UserInfo | null
}

const state = reactive<UserState>({
  userInfo: localStorage.getItem('userInfo') ? JSON.parse(localStorage.getItem('userInfo')!) : null,
  adminInfo: localStorage.getItem('adminInfo') ? JSON.parse(localStorage.getItem('adminInfo')!) : null
})

export const useUserStore = () => {
  // User Actions
  const setUserToken = (_token: string) => {
  }

  const setUserInfo = (info: UserInfo) => {
    state.userInfo = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  const userLogout = () => {
    state.userInfo = null
    localStorage.removeItem('userInfo')
  }

  // Admin Actions
  const setAdminToken = (_token: string) => {
  }

  const setAdminInfo = (info: UserInfo) => {
    state.adminInfo = info
    localStorage.setItem('adminInfo', JSON.stringify(info))
  }

  const adminLogout = () => {
    state.adminInfo = null
    localStorage.removeItem('adminInfo')
  }

  // Checkers
  const isUserLoggedIn = () => {
    return !!state.userInfo
  }

  const isAdminLoggedIn = () => {
    return !!state.adminInfo
  }

  return {
    // Read-only state access via properties
    get userToken() { return null },
    get token() { return null }, // Legacy support
    get userInfo() { return state.userInfo },
    get adminToken() { return null },
    get adminInfo() { return state.adminInfo },
    
    // User methods
    setUserToken,
    setUserInfo,
    userLogout,
    isUserLoggedIn,

    // Admin methods
    setAdminToken,
    setAdminInfo,
    adminLogout,
    isAdminLoggedIn,
    
    // Legacy support (optional, can be removed if fully refactored)
    // For now, mapping old methods to user methods to minimize breakage during transition if any
    logout: userLogout, 
    setToken: setUserToken,
    isLoggedIn: isUserLoggedIn
  }
}


import { defineStore } from 'pinia'
import { ref } from 'vue'
import { clearAuth, currentToken, readUser, setAuth } from '../api/http'

export const useUserStore = defineStore('user', () => {
    const token = ref(currentToken())
    const user = ref<any>(readUser())
    const unread = ref(0)
    const cartCount = ref(0)

    function login(nextToken: string, nextUser: unknown, remember = true) {
        token.value = nextToken
        user.value = nextUser
        setAuth(nextToken, nextUser, remember)
    }

    function logout() {
        token.value = ''
        user.value = null
        clearAuth()
    }

    function isLogin() {
        return Boolean(token.value || currentToken())
    }

    return { token, user, unread, cartCount, login, logout, isLogin }
})

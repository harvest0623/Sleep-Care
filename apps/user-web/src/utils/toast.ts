import { reactive } from 'vue'

export interface ToastItem {
    id: number
    text: string
    type: 'info' | 'success' | 'error'
}

export const toastState = reactive<{ list: ToastItem[] }>({ list: [] })

let seed = 0

function push(text: string, type: ToastItem['type']) {
    const id = ++seed
    toastState.list.push({ id, text, type })
    window.setTimeout(() => {
        const index = toastState.list.findIndex((item) => item.id === id)
        if (index >= 0) {
            toastState.list.splice(index, 1)
        }
    }, 2600)
}

export const toast = Object.assign(
    (text: string, type: ToastItem['type'] = 'info') => push(text, type),
    {
        success: (text: string) => push(text, 'success'),
        error: (text: string) => push(text, 'error'),
        info: (text: string) => push(text, 'info')
    }
)

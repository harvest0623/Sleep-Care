<template>
    <transition name="fade">
        <div v-if="open" class="dialog-mask" @click.self="close">
            <div class="dialog">
                <div class="dialog-head">
                    <div>
                        <h3>补录睡眠</h3>
                        <p class="dialog-sub">手动记录昨晚的入睡与起床时间</p>
                    </div>
                    <button class="close" @click="close"><AppIcon name="close" :size="18" /></button>
                </div>
                <div class="dialog-body">
                    <label class="field">
                        <span class="field-label">睡眠日期</span>
                        <input v-model="form.date" class="input" type="date" />
                    </label>
                    <div class="two-cols">
                        <label class="field">
                            <span class="field-label">入睡时间</span>
                            <input v-model="form.bedTime" class="input" type="time" />
                        </label>
                        <label class="field">
                            <span class="field-label">起床时间</span>
                            <input v-model="form.wakeTime" class="input" type="time" />
                        </label>
                    </div>
                    <div class="two-cols">
                        <label class="field">
                            <span class="field-label">入睡耗时（分钟）</span>
                            <input v-model.number="form.latencyMinutes" class="input" type="number" min="0" max="180" />
                        </label>
                        <label class="field">
                            <span class="field-label">夜醒次数</span>
                            <input v-model.number="form.wakeCount" class="input" type="number" min="0" max="20" />
                        </label>
                    </div>
                    <label class="field">
                        <span class="field-label">备注</span>
                        <input v-model="form.note" class="input" placeholder="例如：睡前喝了咖啡、加班到很晚" />
                    </label>
                </div>
                <div class="dialog-foot">
                    <button class="btn btn-ghost" @click="close">取消</button>
                    <button class="btn btn-primary" :disabled="saving" @click="submit">
                        {{ saving ? '保存中...' : '保存记录' }}
                    </button>
                </div>
            </div>
        </div>
    </transition>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'
import { sleepApi } from '../api'
import { toast } from '../utils/toast'

const props = defineProps<{ open: boolean; initial?: any }>()
const emit = defineEmits<{ (e: 'update:open', value: boolean): void; (e: 'saved'): void }>()

const saving = ref(false)
const form = reactive({
    date: '',
    bedTime: '23:30',
    wakeTime: '07:00',
    latencyMinutes: 25,
    wakeCount: 1,
    note: ''
})

function dateString(offset = -1) {
    const date = new Date()
    date.setDate(date.getDate() + offset)
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

watch(
    () => props.open,
    (value) => {
        if (!value) {
            return
        }
        if (props.initial) {
            form.date = props.initial.date || dateString(-1)
            form.bedTime = props.initial.bedTime || '23:30'
            form.wakeTime = props.initial.wakeTime || '07:00'
            form.latencyMinutes = props.initial.latencyMinutes ?? 25
            form.wakeCount = props.initial.wakeCount ?? 1
            form.note = props.initial.note || ''
        } else if (!form.date) {
            form.date = dateString(-1)
        }
    },
    { immediate: true }
)

function close() {
    emit('update:open', false)
}

async function submit() {
    if (!form.date || !form.bedTime || !form.wakeTime) {
        toast.error('请填写完整的睡眠时间')
        return
    }
    saving.value = true
    try {
        await sleepApi.saveRecord({ ...form })
        toast.success('睡眠记录已保存')
        emit('saved')
        close()
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        saving.value = false
    }
}
</script>

<style scoped>
.dialog-mask {
    position: fixed;
    inset: 0;
    z-index: 90;
    background: rgba(11, 11, 16, 0.38);
    display: flex;
    align-items: center;
    justify-content: center;
}

.dialog {
    width: 480px;
    background: var(--card);
    border-radius: 18px;
    padding: 24px;
    box-shadow: var(--shadow-float);
}

.dialog-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
}

.dialog-head h3 {
    font-size: 20px;
    font-weight: 600;
}

.dialog-sub {
    margin-top: 4px;
    font-size: 12px;
    color: var(--muted);
}

.close {
    color: var(--muted);
}

.dialog-body {
    margin-top: 20px;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.two-cols {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 14px;
}

.field {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.field-label {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink-2);
}

.dialog-foot {
    margin-top: 24px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}
</style>

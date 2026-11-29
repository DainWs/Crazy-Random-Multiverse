<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue';
import KeyboardSystem from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';
import { getText } from '@/core/Texts';

const noticeKey = SessionSystem.connectionNoticeKey;
const element = ref<HTMLElement | null>(null);

function syncLayer(isOpen: boolean) {
    if (isOpen && element.value) {
        KeyboardSystem.pushLayer('CONNECTION_NOTICE', { onKey: () => 'NOT_USED' });
        KeyboardSystem.focusInto('CONNECTION_NOTICE', element.value);
    } else if (!isOpen) {
        KeyboardSystem.removeLayer('CONNECTION_NOTICE');
    }
}

watch(() => Boolean(noticeKey.value), syncLayer, { flush: 'post' });

onMounted(() => syncLayer(Boolean(noticeKey.value)));

onUnmounted(() => KeyboardSystem.removeLayer('CONNECTION_NOTICE'));
</script>

<template>
    <div v-if="noticeKey" ref="element" class="connection-notice" role="alert">
        <p class="connection-notice__panel">{{ getText(noticeKey) }}</p>
    </div>
</template>

<style scoped>
.connection-notice {
    position: fixed;
    inset: 0;
    z-index: 1000;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--veil-background);
    color: var(--text-color);
    outline: none;
}

.connection-notice__panel {
    max-width: 520px;
    margin: 0 16px;
    padding: 24px 32px;
    border: 2px solid var(--panel-border);
    border-radius: 8px;
    background: var(--panel-background);
    font-size: 24px;
    text-align: center;
}
</style>

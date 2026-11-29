<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue';
import KeyboardSystem from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';
import { getText } from '@/core/Texts';

const notice = SessionSystem.notice;
const connectionNoticeKey = SessionSystem.connectionNoticeKey;
const element = ref<HTMLElement | null>(null);

/** A notice waits while the one of the connection covers the screen (UI-32). */
const isOpen = computed(() => Boolean(notice.value) && !connectionNoticeKey.value);

function syncLayer(open: boolean) {
    KeyboardSystem.syncNoticeLayer('SESSION_NOTICE', open, element.value);
}

watch(isOpen, syncLayer, { flush: 'post' });

onMounted(() => syncLayer(isOpen.value));

onUnmounted(() => KeyboardSystem.removeLayer('SESSION_NOTICE'));
</script>

<template>
    <div v-if="isOpen" ref="element" class="session-notice" role="alert">
        <div class="session-notice__panel">
            <p>{{ getText(notice!.key) }}</p>
            <button type="button" @click="SessionSystem.dismissNotice()">{{ getText('ui.notice.dismiss') }}</button>
        </div>
    </div>
</template>

<style scoped>
.session-notice {
    position: fixed;
    inset: 0;
    z-index: 950;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--veil-background);
    color: var(--text-color);
}

.session-notice__panel {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 16px;
    max-width: 520px;
    margin: 0 16px;
    padding: 24px 32px;
    border: 2px solid var(--panel-border);
    border-radius: 8px;
    background: var(--panel-background);
    font-size: 18px;
    text-align: center;
}

.session-notice__panel p {
    margin: 0;
}

.session-notice__panel button {
    padding: 6px 12px;
    border: 0;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 18px;
    cursor: pointer;
}

.session-notice__panel button:hover {
    background: var(--button-hover-background);
}
</style>

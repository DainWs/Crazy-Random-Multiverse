<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';
import { getText } from '@/core/Texts';

const props = defineProps<{ enabled: boolean }>();

const emit = defineEmits<{ dropped: [file: File] }>();

const isFileOver = ref(false);

function carriesFiles(event: DragEvent): boolean {
    return event.dataTransfer?.types.includes('Files') ?? false;
}

/** The browser opens a dropped file unless the page says that it takes care of it, also when it does nothing with it (UI-38). */
function onDragOver(event: DragEvent) {
    if (carriesFiles(event)) {
        event.preventDefault();
        event.dataTransfer!.dropEffect = props.enabled ? 'copy' : 'none';
        isFileOver.value = true;
    }
}

/** Only leaving the window has no element to go to. */
function onDragLeave(event: DragEvent) {
    if (event.relatedTarget === null) {
        isFileOver.value = false;
    }
}

function onDrop(event: DragEvent) {
    isFileOver.value = false;
    if (carriesFiles(event)) {
        event.preventDefault();
        offerFirst(event.dataTransfer!.files);
    }
}

function offerFirst([file]: FileList) {
    if (props.enabled && file) {
        emit('dropped', file);
    }
}

onMounted(() => {
    window.addEventListener('dragover', onDragOver);
    window.addEventListener('dragleave', onDragLeave);
    window.addEventListener('drop', onDrop);
});

onUnmounted(() => {
    window.removeEventListener('dragover', onDragOver);
    window.removeEventListener('dragleave', onDragLeave);
    window.removeEventListener('drop', onDrop);
});
</script>

<template>
    <div v-if="enabled && isFileOver" class="deck-drop">{{ getText('ui.party.deck.drop') }}</div>
</template>

<style scoped>
.deck-drop {
    position: fixed;
    inset: 12px;
    z-index: 800;
    display: flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    border: 3px dashed var(--secondary-text-color);
    border-radius: 8px;
    background: var(--veil-background);
    color: var(--text-color);
    font-size: 40px;
    font-weight: bold;
    pointer-events: none;
}
</style>

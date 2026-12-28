<script setup lang="ts">
import type { DeckRejection } from '@/domain/Deck';
import type { KeyAnswer } from '@/core/KeyboardSystem';
import { computed, onMounted, onUnmounted, ref } from 'vue';
import deckController from '@/controllers/DeckController';
import KeyboardSystem from '@/core/KeyboardSystem';
import { getText } from '@/core/Texts';

const props = defineProps<{ rejection: DeckRejection }>();

const emit = defineEmits<{ close: [] }>();

const root = ref<HTMLElement | null>(null);
const acceptButton = ref<HTMLButtonElement | null>(null);

const rows = computed(() => deckController.getProblemRows(props.rejection));
const hiddenProblems = computed(() => deckController.countHiddenProblems(props.rejection));

function onKey(event: KeyboardEvent): KeyAnswer {
    const isEscape = KeyboardSystem.matches(event, 'ESCAPE');
    if (isEscape) {
        emit('close');
    }

    return isEscape ? 'USED_AND_STOPPED' : 'NOT_USED';
}

onMounted(() => {
    KeyboardSystem.pushLayer('DIALOG', { onKey });
    KeyboardSystem.focusInto('DIALOG', root.value!);
    acceptButton.value?.focus();
});

onUnmounted(() => KeyboardSystem.removeLayer('DIALOG'));
</script>

<template>
    <div ref="root" class="deck-problems" role="alertdialog" aria-modal="true" aria-labelledby="deck-problems-title">
        <div class="deck-problems__panel">
            <h2 id="deck-problems-title">{{ getText('ui.party.deck.rejected') }}</h2>
            <div class="deck-problems__list" tabindex="0" role="region" aria-labelledby="deck-problems-title">
                <ul>
                    <li v-for="(row, index) in rows" :key="index">
                        <strong v-if="row.card !== undefined">{{ row.card }}</strong>
                        <span :class="{ 'is-whole-row': row.card === undefined }">{{ row.reason }}</span>
                    </li>
                </ul>
            </div>
            <p v-if="hiddenProblems > 0" class="deck-problems__more">
                {{ getText('ui.party.deck.more_problems_before') }} {{ hiddenProblems }}
                {{ getText('ui.party.deck.more_problems_after') }}
            </p>
            <button ref="acceptButton" type="button" @click="emit('close')">{{ getText('ui.party.deck.accept') }}</button>
        </div>
    </div>
</template>

<style scoped>
.deck-problems {
    position: fixed;
    inset: 0;
    z-index: 900;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--veil-background);
    color: var(--text-color);
}

.deck-problems__panel {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 24px;
    box-sizing: border-box;
    width: 760px;
    max-width: calc(100vw - 32px);
    max-height: 80vh;
    padding: 32px 40px;
    border: 2px solid var(--panel-border);
    background: var(--panel-background);
    font-size: 24px;
}

.deck-problems__panel h2 {
    margin: 0;
    font-size: 24px;
    line-height: 1.2;
}

.deck-problems__list {
    align-self: stretch;
    min-height: 0;
    overflow-y: auto;
    font-size: 18px;
    line-height: 1.3;
}

.deck-problems__list ul {
    margin: 0;
    padding: 0;
    list-style: none;
}

.deck-problems__list li {
    display: grid;
    grid-template-columns: 260px 1fr;
    gap: 20px;
    padding: 10px 0;
    border-bottom: 1px solid var(--panel-border);
}

.deck-problems__list strong {
    overflow-wrap: anywhere;
}

.deck-problems__list span {
    color: var(--secondary-text-color);
}

.deck-problems__list .is-whole-row {
    grid-column: 1 / -1;
}

.deck-problems__more {
    align-self: flex-start;
    margin: 0;
    color: var(--secondary-text-color);
    font-size: 18px;
}

.deck-problems__panel button {
    padding: 5px 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    cursor: pointer;
}

.deck-problems__panel button:hover {
    background: var(--button-hover-background);
}
</style>

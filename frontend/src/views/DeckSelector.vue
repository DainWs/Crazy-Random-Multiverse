<script setup lang="ts">
import type Party from '@/domain/Party';
import { computed, ref } from 'vue';
import deckController from '@/controllers/DeckController';
import DeckSystem from '@/core/DeckSystem';
import { getText } from '@/core/Texts';

const props = defineProps<{ party: Party }>();

const emit = defineEmits<{ choose: [optionKey: string]; upload: [file: File] }>();

const deckSelect = ref<HTMLSelectElement | null>(null);
const filePicker = ref<HTMLInputElement | null>(null);

const upload = DeckSystem.upload;
const options = computed(() => deckController.getOptions(props.party));
const chosenKey = computed(() => deckController.getChosenKey(props.party));
const sentPercentage = computed(() => (upload.value?.phase === 'SENDING' ? upload.value.percentage : undefined));

/** The selector shows the deck the server says that the party has, so it does not change until the server sends another one. */
function onOptionPicked() {
    const optionKey = deckSelect.value!.value;
    deckSelect.value!.value = chosenKey.value;

    if (deckController.isUploadOption(optionKey)) {
        filePicker.value!.click();
    } else {
        emit('choose', optionKey);
    }
}

/** The picker is emptied so that picking the same file again, once corrected, is a change too. */
function onFilePicked() {
    const [file] = filePicker.value!.files!;
    filePicker.value!.value = '';
    if (file) {
        emit('upload', file);
    }
}
</script>

<template>
    <div class="deck">
        <label for="party-deck" class="deck__label">{{ getText('ui.party.deck') }}</label>

        <div v-if="upload" class="deck__upload">
            <div
                id="party-deck"
                class="deck__progress"
                role="progressbar"
                :aria-label="getText('ui.party.deck')"
                :aria-valuenow="sentPercentage"
            >
                <template v-if="sentPercentage !== undefined">
                    {{ getText('ui.party.deck.sending') }} {{ sentPercentage }} %
                    <span class="deck__line" :style="{ width: `${sentPercentage}%` }"></span>
                </template>
                <template v-else>{{ getText('ui.party.deck.checking') }}</template>
            </div>
            <button v-if="sentPercentage !== undefined" type="button" class="deck__cancel" @click="DeckSystem.cancelUpload()">
                {{ getText('ui.party.deck.cancel') }}
            </button>
        </div>
        <select
            v-else
            id="party-deck"
            ref="deckSelect"
            class="deck__select"
            :value="chosenKey"
            :disabled="party.isLocked"
            @change="onOptionPicked"
        >
            <option v-for="option in options" :key="option.key" :value="option.key">{{ option.text }}</option>
        </select>

        <input ref="filePicker" type="file" accept=".deck" hidden @change="onFilePicked" />
    </div>
</template>

<style scoped>
.deck {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.deck__label {
    color: var(--secondary-text-color);
    font-size: 18px;
}

.deck__select {
    box-sizing: border-box;
    width: 100%;
    height: 46px;
    padding: 0 12px;
    border: 2px solid var(--panel-border);
    background: var(--night);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    text-overflow: ellipsis;
}

.deck__select:disabled {
    opacity: 0.4;
}

.deck__upload {
    display: flex;
    height: 46px;
}

.deck__progress {
    position: relative;
    display: flex;
    flex: 1;
    align-items: center;
    box-sizing: border-box;
    min-width: 0;
    padding: 0 12px;
    border: 2px solid var(--panel-border);
    background: var(--night);
}

.deck__line {
    position: absolute;
    bottom: 0;
    left: 0;
    height: 4px;
    background: var(--good-color);
}

.deck__cancel {
    padding: 5px 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    cursor: pointer;
}

.deck__cancel:hover {
    background: var(--button-hover-background);
}
</style>

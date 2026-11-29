<script setup lang="ts">
import type Party from '@/domain/Party';
import { onMounted, ref } from 'vue';
import partyController from '@/controllers/PartyController';
import SessionSystem from '@/core/SessionSystem';
import { getText } from '@/core/Texts';

const parties = ref<Party[]>([]);
const listErrorKey = ref<string | undefined>();
const codeErrorKey = ref<string | undefined>();
const partyCode = ref('');

/** A list that cannot be loaded keeps the one shown, and the failure is a message under it (UI-14, UI-24). */
async function load() {
    const result = await partyController.loadParties();
    if (result.parties) {
        parties.value = result.parties;
    }

    listErrorKey.value = result.errorKey ?? listErrorKey.value;
}

async function refresh() {
    listErrorKey.value = undefined;
    await load();
}

/** A rejected join shows its message and loads the list again, because it was out of date (UI-14). */
async function join(party: Party) {
    listErrorKey.value = await partyController.joinParty(party.code);
    if (listErrorKey.value) {
        await load();
    }
}

async function joinWithCode() {
    codeErrorKey.value = await partyController.joinParty(partyCode.value);
}

onMounted(refresh);
</script>

<template>
    <main class="party-list">
        <div class="party-list__column">
            <header class="party-list__heading">
                <h1>{{ getText('ui.party_list.title') }}</h1>
                <button type="button" class="party-list__button" @click="refresh">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M20 12a8 8 0 1 1-2.6-5.9M20 4v5h-5" />
                    </svg>
                    {{ getText('ui.party_list.refresh') }}
                </button>
            </header>

            <ul class="party-list__parties" tabindex="0" :aria-label="getText('ui.party_list.title')">
                <li v-for="party in parties" :key="party.code" class="party-list__party">
                    <span class="party-list__name">{{ partyController.getTitle(party) }}</span>
                    <span class="party-list__count">{{ party.userCount }} / {{ party.maxUsers }}</span>
                    <button
                        type="button"
                        class="party-list__button"
                        :disabled="partyController.isFull(party)"
                        :aria-label="`${getText('ui.party_list.join')} ${partyController.getTitle(party)}`"
                        @click="join(party)"
                    >
                        {{ getText('ui.party_list.join') }}
                    </button>
                </li>
                <li v-if="parties.length === 0" class="party-list__empty">{{ getText('ui.party_list.empty') }}</li>
            </ul>
            <p v-if="listErrorKey" class="party-list__error" role="alert">{{ getText(listErrorKey) }}</p>

            <form class="party-list__code" @submit.prevent="joinWithCode">
                <label for="party-code">{{ getText('ui.party_list.code_label') }}</label>
                <div class="party-list__code-row">
                    <input id="party-code" v-model="partyCode" type="text" :placeholder="getText('ui.party_list.code_placeholder')" />
                    <button type="submit" class="party-list__button" :disabled="partyCode.trim() === ''">
                        {{ getText('ui.party_list.join') }}
                    </button>
                </div>
                <p v-if="codeErrorKey" class="party-list__error" role="alert">{{ getText(codeErrorKey) }}</p>
            </form>
        </div>

        <button type="button" class="party-list__button party-list__back" @click="SessionSystem.closePartyList()">
            <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M20 12H4M10 6l-6 6 6 6" />
            </svg>
            {{ getText('ui.party_list.back') }}
        </button>
    </main>
</template>

<style scoped>
.party-list {
    position: absolute;
    inset: 0;
    z-index: 1;
    display: flex;
    justify-content: center;
    box-sizing: border-box;
    padding: 124px 24px 120px;
    background: radial-gradient(ellipse at 50% 55%, #17232f 0%, var(--night) 70%);
    color: var(--text-color);
    font-size: 24px;
}

.party-list__column {
    display: flex;
    flex-direction: column;
    width: 1100px;
    max-width: 100%;
    min-height: 0;
}

.party-list__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 28px;
}

.party-list__heading h1 {
    margin: 0;
    font-size: 40px;
}

.party-list__button {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 5px 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    cursor: pointer;
}

.party-list__button:hover:not(:disabled) {
    background: var(--button-hover-background);
}

.party-list__button:disabled {
    opacity: 0.4;
    cursor: default;
}

.party-list__button svg {
    width: 24px;
    height: 24px;
    fill: none;
    stroke: currentColor;
    stroke-width: 2;
}

.party-list__parties {
    box-sizing: border-box;
    max-height: calc(100vh - 448px);
    margin: 0;
    padding: 0 24px;
    overflow-y: auto;
    border-radius: 8px;
    background: var(--panel-background);
    list-style: none;
    scrollbar-color: var(--panel-border) transparent;
    scrollbar-width: thin;
}

.party-list__party {
    display: flex;
    align-items: center;
    gap: 24px;
    height: 75px;
    border-bottom: 1px solid var(--panel-border);
}

.party-list__party:last-child {
    border-bottom: none;
}

.party-list__name {
    flex: 1;
}

.party-list__count {
    color: var(--secondary-text-color);
}

.party-list__empty {
    padding: 24px 0;
    color: var(--secondary-text-color);
    text-align: center;
}

.party-list__error {
    margin: 8px 0 0;
    color: var(--alert-text-color);
    font-size: 18px;
}

.party-list__code {
    align-self: flex-end;
    margin-top: auto;
}

.party-list__code label {
    display: block;
    margin-bottom: 8px;
    color: var(--secondary-text-color);
    font-size: 18px;
}

.party-list__code-row {
    display: flex;
    gap: 12px;
}

.party-list__code input {
    box-sizing: border-box;
    width: 240px;
    height: 46px;
    padding: 0 12px;
    border: 2px solid var(--panel-border);
    background: var(--night);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
}

.party-list__code input:focus {
    border-color: var(--text-color);
    outline: none;
}

.party-list__code .party-list__button {
    height: 46px;
}

.party-list__back {
    position: absolute;
    bottom: 24px;
    left: 24px;
}
</style>

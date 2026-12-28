<script setup lang="ts">
import type User from '@/domain/User';
import { computed, onUnmounted, ref } from 'vue';
import deckController from '@/controllers/DeckController';
import partyController from '@/controllers/PartyController';
import { CODE_COPIED_FEEDBACK_MS } from '@/core/Constants';
import DeckSystem from '@/core/DeckSystem';
import SessionSystem from '@/core/SessionSystem';
import StoreSystem from '@/core/StoreSystem';
import { getText } from '@/core/Texts';
import ConfirmDialog from '@/views/ConfirmDialog.vue';
import DeckDropArea from '@/views/DeckDropArea.vue';
import DeckProblemsDialog from '@/views/DeckProblemsDialog.vue';
import DeckSelector from '@/views/DeckSelector.vue';

/** What the confirmation dialog is asking, and what happens if the user says yes (UI-15). */
type Confirmation = { question: string; onYes: () => Promise<void> };

const party = SessionSystem.party;
const user = StoreSystem.getUser();
const isOwner = computed(() => !!party.value && partyController.isOwner(party.value, user));
const isLocked = computed(() => !!party.value?.isLocked);
const canStart = computed(() => !!party.value && partyController.canStartGame(party.value, user) && !DeckSystem.upload.value);
const members = computed(() => (party.value ? partyController.getMembers(party.value) : []));
const canLowerCapacity = computed(() => !!party.value && partyController.canChangeCapacity(party.value, -1));
const canRaiseCapacity = computed(() => !!party.value && partyController.canChangeCapacity(party.value, 1));
const canSeeAddAi = computed(() => !!party.value && partyController.canSeeAddAi(party.value, user));
const canAddAi = computed(() => !!party.value && partyController.canAddAi(party.value));

const confirmation = ref<Confirmation | undefined>();
const leaveErrorKey = ref<string | undefined>();
const startErrorKey = ref<string | undefined>();
const configErrorKey = ref<string | undefined>();
const isCodeCopied = ref(false);
const deckRejection = DeckSystem.rejection;
/** An error of an upload is newer than the one of another change, because starting a change dismisses it (UI-23, UI-38). */
const controlsErrorKey = computed(() => DeckSystem.uploadErrorKey.value ?? configErrorKey.value);
const isDialogOpen = computed(() => !!confirmation.value || !!deckRejection.value || !!SessionSystem.notice.value);
const canDropDeck = computed(() => !!party.value && !isDialogOpen.value && deckController.canUploadDeck(party.value, user));
let copiedTimer: ReturnType<typeof setTimeout> | undefined;

async function copyCode() {
    await navigator.clipboard.writeText(party.value!.code);
    isCodeCopied.value = true;
    clearTimeout(copiedTimer);
    copiedTimer = setTimeout(() => (isCodeCopied.value = false), CODE_COPIED_FEEDBACK_MS);
}

function askToLeave() {
    confirmation.value = { question: getText('ui.party.leave_confirm'), onYes: leave };
}

function askToKick(member: User) {
    confirmation.value = { question: `${getText('ui.party.kick_confirm')} ${member.name}?`, onYes: () => kick(member) };
}

async function answerYes() {
    const answered = confirmation.value;
    confirmation.value = undefined;
    await answered?.onYes();
}

async function leave() {
    leaveErrorKey.value = await partyController.leaveParty(party.value!);
}

async function configure(change: Promise<string | undefined>) {
    DeckSystem.dismissFailure();
    configErrorKey.value = await change;
}

function kick(member: User) {
    return configure(partyController.kickMember(party.value!, member));
}

function changeCapacity(step: number) {
    return configure(partyController.changeCapacity(party.value!, step));
}

function addAi() {
    return configure(partyController.addAi(party.value!));
}

function chooseDeck(optionKey: string) {
    return configure(deckController.chooseDeck(party.value!, optionKey));
}

function uploadDeck(file: File) {
    configErrorKey.value = undefined;
    return deckController.uploadDeck(party.value!, file);
}

async function start() {
    startErrorKey.value = await partyController.startGame(party.value!);
}

onUnmounted(() => clearTimeout(copiedTimer));
</script>

<template>
    <main v-if="party" class="party">
        <div class="party__panels">
            <section class="party__panel party__main">
                <header class="party__header">
                    <div>
                        <h1>{{ partyController.getTitle(party) }}</h1>
                        <p class="party__count">
                            {{ party.userCount }} / {{ party.maxUsers }} {{ getText('ui.party.players') }}
                            <template v-if="!isOwner">· {{ deckController.describeDeck(party.deck) }}</template>
                        </p>
                    </div>
                    <div class="party__code">
                        <span class="party__code-text" :aria-label="getText('ui.party.code')">{{ party.code }}</span>
                        <button type="button" class="party__square" :aria-label="getText('ui.party.copy_code')" @click="copyCode">
                            <svg v-if="!isCodeCopied" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M9 4h6v3H9zM7 5H5v16h14V5h-2M8 12h8M8 16h8" />
                            </svg>
                            <svg v-else viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M5 13l4 4 10-10" />
                            </svg>
                        </button>
                    </div>
                </header>

                <ul class="party__members">
                    <li v-for="member in members" :key="member.code" class="party__member">
                        <span class="party__name">
                            <svg v-if="member.isAi" class="party__ai-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <rect x="4" y="8" width="16" height="12" rx="2" />
                                <path d="M12 4v4M9 17h6M2 13v3M22 13v3" />
                                <circle cx="12" cy="3" r="1" />
                                <circle class="party__ai-eye" cx="9" cy="13.5" r="1.3" />
                                <circle class="party__ai-eye" cx="15" cy="13.5" r="1.3" />
                            </svg>
                            {{ member.name }}
                        </span>
                        <span v-if="partyController.isOwner(party, member)" class="party__owner">★ {{ getText('ui.party.owner') }}</span>
                        <button
                            v-else-if="isOwner"
                            type="button"
                            class="party__button party__kick"
                            :disabled="isLocked"
                            @click="askToKick(member)"
                        >
                            {{ getText('ui.party.kick') }}
                        </button>
                    </li>
                </ul>
            </section>

            <section v-if="isOwner" class="party__panel party__config">
                <h2>{{ getText('ui.party.config') }}</h2>

                <div class="party__control">
                    <span id="party-capacity" class="party__label">{{ getText('ui.party.capacity') }}</span>
                    <div class="party__stepper" role="group" aria-labelledby="party-capacity">
                        <button
                            type="button"
                            class="party__button"
                            :aria-label="getText('ui.party.capacity_less')"
                            :disabled="!canLowerCapacity"
                            @click="changeCapacity(-1)"
                        >
                            −
                        </button>
                        <output class="party__number">{{ party.maxUsers }}</output>
                        <button
                            type="button"
                            class="party__button"
                            :aria-label="getText('ui.party.capacity_more')"
                            :disabled="!canRaiseCapacity"
                            @click="changeCapacity(1)"
                        >
                            +
                        </button>
                    </div>
                </div>

                <div class="party__control">
                    <label for="party-mode" class="party__label">{{ getText('ui.party.mode') }}</label>
                    <select id="party-mode" class="party__select" :disabled="isLocked">
                        <option value="CLASSIC">{{ getText('ui.party.mode.classic') }}</option>
                    </select>
                </div>

                <DeckSelector :party="party" @choose="chooseDeck" @upload="uploadDeck" />

                <button v-if="canSeeAddAi" type="button" class="party__button party__add-ai" :disabled="!canAddAi" @click="addAi">
                    {{ getText('ui.party.add_ai') }}
                </button>

                <p v-if="controlsErrorKey" class="party__error" role="alert">{{ getText(controlsErrorKey) }}</p>
            </section>
        </div>

        <div class="party__bar">
            <div class="party__action">
                <button type="button" class="party__button" @click="askToLeave">{{ getText('ui.party.leave') }}</button>
                <p v-if="leaveErrorKey" class="party__error" role="alert">{{ getText(leaveErrorKey) }}</p>
            </div>
            <div v-if="isOwner" class="party__action party__action--end">
                <button type="button" class="party__button party__primary" :disabled="!canStart" @click="start">
                    {{ getText('ui.party.start') }}
                </button>
                <p v-if="startErrorKey" class="party__error" role="alert">{{ getText(startErrorKey) }}</p>
            </div>
        </div>

        <ConfirmDialog v-if="confirmation" :question="confirmation.question" @yes="answerYes" @no="confirmation = undefined" />
        <DeckProblemsDialog v-else-if="deckRejection" :rejection="deckRejection" @close="DeckSystem.dismissFailure()" />
        <DeckDropArea :enabled="canDropDeck" @dropped="uploadDeck" />
    </main>
</template>

<style scoped>
.party {
    position: absolute;
    inset: 0;
    z-index: 1;
    background: var(--night);
    color: var(--text-color);
    font-size: 24px;
}

.party__panels {
    position: absolute;
    inset: 24px 24px 94px;
    display: flex;
    gap: 24px;
}

.party__panel {
    box-sizing: border-box;
    padding: 40px;
    border: 2px solid var(--panel-border);
    border-radius: 8px;
    background: var(--panel-background);
    overflow-y: auto;
}

.party__main {
    flex: 1;
    min-width: 0;
}

.party__config {
    display: flex;
    flex: 0 0 480px;
    flex-direction: column;
    gap: 24px;
}

.party__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 24px;
    margin-bottom: 40px;
}

.party__header h1,
.party__config h2 {
    margin: 0;
    line-height: 1.2;
}

.party__header h1 {
    font-size: 40px;
}

.party__config h2 {
    font-size: 24px;
}

.party__count {
    margin: 4px 0 0;
    color: var(--secondary-text-color);
    font-size: 18px;
}

.party__code {
    display: flex;
    flex-shrink: 0;
}

.party__code-text {
    display: flex;
    align-items: center;
    box-sizing: border-box;
    height: 46px;
    padding: 0 16px;
    border: 2px solid var(--panel-border);
    background: var(--night);
    font-weight: bold;
    letter-spacing: 0.2em;
}

.party__square {
    width: 46px;
    height: 46px;
    padding: 0;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    cursor: pointer;
}

.party__square:hover {
    background: var(--button-hover-background);
}

.party__square svg {
    width: 24px;
    height: 24px;
    fill: none;
    stroke: currentColor;
    stroke-width: 2;
}

.party__members {
    margin: 0;
    padding: 0;
    list-style: none;
}

.party__member {
    display: flex;
    align-items: center;
    justify-content: space-between;
    min-height: 67px;
    border-bottom: 1px solid var(--panel-border);
}

.party__name {
    display: flex;
    align-items: center;
}

.party__ai-icon {
    width: 26px;
    height: 26px;
    margin-right: 10px;
    fill: none;
    stroke: var(--secondary-text-color);
    stroke-width: 1.8;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.party__ai-eye {
    fill: var(--secondary-text-color);
}

.party__owner {
    margin-right: auto;
    margin-left: 12px;
    color: var(--menu-chosen-color);
    font-size: 18px;
}

.party__button {
    padding: 5px 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    cursor: pointer;
}

.party__button:hover:not(:disabled) {
    background: var(--button-hover-background);
}

.party__button:disabled,
.party__select:disabled {
    opacity: 0.4;
    cursor: default;
}

.party__primary {
    background: var(--primary-button-background);
}

.party__primary:hover:not(:disabled) {
    background: var(--primary-button-hover-background);
}

.party__control {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.party__label {
    color: var(--secondary-text-color);
    font-size: 18px;
}

.party__stepper {
    display: flex;
    width: fit-content;
}

.party__stepper .party__button {
    min-width: 38px;
    height: 46px;
    padding: 0;
}

.party__number {
    display: flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    width: 72px;
    height: 46px;
    background: var(--night);
}

.party__select {
    box-sizing: border-box;
    height: 46px;
    padding: 0 12px;
    border: 2px solid var(--panel-border);
    background: var(--night);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
}

.party__add-ai {
    width: 100%;
    height: 46px;
}

.party__error {
    margin: 0;
    color: var(--alert-text-color);
    font-size: 18px;
}

.party__bar {
    position: absolute;
    right: 24px;
    bottom: 24px;
    left: 24px;
    display: flex;
    justify-content: space-between;
}

.party__action {
    position: relative;
}

.party__action .party__error {
    position: absolute;
    top: 100%;
    left: 0;
    white-space: nowrap;
}

.party__action--end .party__error {
    right: 0;
    left: auto;
}
</style>

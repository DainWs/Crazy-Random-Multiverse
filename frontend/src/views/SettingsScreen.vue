<script setup lang="ts">
import type { BoardCamera } from '@/core/SettingsSystem';
import { computed, nextTick, onUnmounted, ref, watch } from 'vue';
import userController from '@/controllers/UserController';
import KeyboardSystem, { KEY_TABLE } from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';
import SettingsSystem, { BOARD_CAMERAS } from '@/core/SettingsSystem';
import { getText } from '@/core/Texts';

type SettingsTab = 'PROFILE' | 'GRAPHICS' | 'CONTROLS' | 'CREDITS';

const TAB_TEXT_KEYS = new Map<SettingsTab, string>([
    ['PROFILE', 'ui.settings.tab.profile'],
    ['GRAPHICS', 'ui.settings.tab.graphics'],
    ['CONTROLS', 'ui.settings.tab.controls'],
    ['CREDITS', 'ui.settings.tab.credits']
]);
const TABS = [...TAB_TEXT_KEYS.keys()];

const BOARD_CAMERA_TEXT_KEYS = new Map<BoardCamera, string>([
    ['TOP_DOWN', 'ui.settings.camera.top_down'],
    ['TILTED', 'ui.settings.camera.tilted']
]);

const keyRows = [...KEY_TABLE.values()].map((binding) => ({
    key: getText(`${binding.textKey}.key`),
    action: getText(`${binding.textKey}.action`)
}));

const panelOpen = SettingsSystem.panelOpen;
const boardCamera = SettingsSystem.boardCamera;
const user = SessionSystem.user;
const isInParty = computed(() => SessionSystem.userState.value !== 'IDLE');
const panel = ref<HTMLElement | null>(null);
const tab = ref<SettingsTab>('PROFILE');
const draftName = ref('');
const nameErrorKey = ref<string | undefined>();

function start() {
    tab.value = 'PROFILE';
    draftName.value = user.value?.name ?? '';
    nameErrorKey.value = undefined;
}

async function saveName() {
    if (!isInParty.value) {
        nameErrorKey.value = await userController.rename(draftName.value);
    }
}

async function onPanelOpenChange(isOpen: boolean) {
    if (isOpen) {
        start();
        await nextTick();
    }

    if (isOpen && panel.value) {
        KeyboardSystem.focusInto('SETTINGS', panel.value);
    }
}

watch(panelOpen, onPanelOpenChange, { flush: 'post', immediate: true });

onUnmounted(() => SettingsSystem.closePanel());
</script>

<template>
    <div v-if="panelOpen" ref="panel" class="settings" role="dialog" aria-modal="true" aria-labelledby="settings-title">
        <nav class="settings__side">
            <h2 id="settings-title">{{ getText('ui.settings.title') }}</h2>
            <div role="tablist" class="settings__tabs">
                <button
                    v-for="entry in TABS"
                    :key="entry"
                    type="button"
                    role="tab"
                    class="settings__tab"
                    :aria-selected="tab === entry"
                    @click="tab = entry"
                >
                    {{ getText(TAB_TEXT_KEYS.get(entry)!) }}
                </button>
            </div>
        </nav>

        <section class="settings__content" role="tabpanel">
            <h3>{{ getText(TAB_TEXT_KEYS.get(tab)!) }}</h3>

            <form v-if="tab === 'PROFILE'" class="settings__section" @submit.prevent="saveName">
                <label for="settings-name" class="settings__heading">{{ getText('ui.settings.name') }}</label>
                <div class="settings__row">
                    <input id="settings-name" v-model="draftName" type="text" class="settings__field" :disabled="isInParty" />
                    <button type="submit" class="settings__button" :disabled="isInParty">{{ getText('ui.settings.name_save') }}</button>
                </div>
                <p class="settings__note">{{ getText(isInParty ? 'ui.settings.name_locked' : 'ui.settings.name_hint') }}</p>
                <p v-if="nameErrorKey" class="settings__error" role="alert">{{ getText(nameErrorKey) }}</p>
            </form>

            <fieldset v-else-if="tab === 'GRAPHICS'" class="settings__section">
                <legend class="settings__heading">{{ getText('ui.settings.camera') }}</legend>
                <div class="settings__choices">
                    <label v-for="camera in BOARD_CAMERAS" :key="camera" class="settings__choice">
                        <input
                            type="radio"
                            name="board-camera"
                            :value="camera"
                            :checked="boardCamera === camera"
                            @change="SettingsSystem.setBoardCamera(camera)"
                        />
                        <span>{{ getText(BOARD_CAMERA_TEXT_KEYS.get(camera)!) }}</span>
                    </label>
                </div>
            </fieldset>

            <dl v-else-if="tab === 'CONTROLS'" class="settings__keys">
                <div v-for="row in keyRows" :key="row.key" class="settings__key-row">
                    <dt>{{ row.key }}</dt>
                    <dd>{{ row.action }}</dd>
                </div>
            </dl>
        </section>

        <button type="button" class="settings__close" :aria-label="getText('ui.settings.close')" @click="SettingsSystem.closePanel()">
            <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M5 5L19 19M19 5L5 19" />
            </svg>
        </button>
    </div>
</template>

<style scoped>
.settings {
    position: fixed;
    inset: 0;
    z-index: 900;
    display: flex;
    background: var(--settings-ground);
    color: var(--text-color);
    font-size: 24px;
    outline: none;
}

.settings__side {
    box-sizing: border-box;
    flex: 0 0 360px;
    border-right: 2px solid var(--panel-border);
    background: var(--panel-background);
}

.settings__side h2 {
    margin: 0;
    padding: 40px 40px 0;
    font-size: 40px;
    line-height: 1.2;
}

.settings__tabs {
    display: flex;
    flex-direction: column;
    margin-top: 40px;
}

.settings__tab {
    box-sizing: border-box;
    height: 58px;
    padding: 0 40px;
    border: none;
    border-left: 4px solid transparent;
    background: none;
    color: var(--secondary-text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    text-align: left;
    cursor: pointer;
}

.settings__tab:hover {
    background: var(--button-hover-background);
}

.settings__tab[aria-selected='true'] {
    border-left-color: var(--text-color);
    background: var(--button-background);
    color: var(--text-color);
}

.settings__content {
    box-sizing: border-box;
    flex: 1;
    min-width: 0;
    padding: 40px 88px 40px 64px;
    overflow-y: auto;
}

.settings__content h3 {
    margin: 0 0 28px;
    font-size: 24px;
}

.settings__section {
    display: flex;
    flex-direction: column;
    gap: 12px;
    margin: 0;
    padding: 0;
    border: none;
}

.settings__heading {
    padding: 0;
    font-weight: bold;
}

.settings__row {
    display: flex;
    gap: 12px;
}

.settings__field {
    box-sizing: border-box;
    width: 420px;
    max-width: 100%;
    height: 46px;
    padding: 0 12px;
    border: 2px solid var(--panel-border);
    background: var(--night);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
}

.settings__field:focus {
    border-color: var(--text-color);
    outline: none;
}

.settings__field:disabled,
.settings__button:disabled {
    opacity: 0.4;
}

.settings__button {
    padding: 0 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    cursor: pointer;
}

.settings__button:hover:not(:disabled) {
    background: var(--button-hover-background);
}

.settings__note,
.settings__error {
    margin: 0;
    font-size: 18px;
}

.settings__note {
    color: var(--secondary-text-color);
}

.settings__error {
    color: var(--alert-text-color);
}

.settings__choices {
    display: flex;
}

.settings__choice {
    position: relative;
    display: flex;
    align-items: center;
    height: 46px;
    padding: 0 22px;
    background: var(--button-background);
    cursor: pointer;
}

.settings__choice:has(input:checked) {
    background: var(--primary-button-background);
}

.settings__choice:has(input:focus-visible) {
    outline: 2px solid var(--text-color);
    outline-offset: 2px;
}

.settings__choice input {
    position: absolute;
    inset: 0;
    margin: 0;
    opacity: 0;
    cursor: pointer;
}

.settings__keys {
    margin: 0;
}

.settings__key-row {
    display: flex;
    align-items: center;
    min-height: 58px;
    border-bottom: 1px solid var(--panel-border);
}

.settings__key-row dt {
    flex: 0 0 360px;
    font-weight: bold;
}

.settings__key-row dd {
    margin: 0;
    color: var(--secondary-text-color);
}

.settings__close {
    position: absolute;
    top: 24px;
    right: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    padding: 0;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    cursor: pointer;
}

.settings__close:hover {
    background: var(--button-hover-background);
}

.settings__close svg {
    width: 24px;
    height: 24px;
    fill: none;
    stroke: currentColor;
    stroke-width: 2;
}
</style>

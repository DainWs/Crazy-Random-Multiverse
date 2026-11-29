<script setup lang="ts">
import type { KeyAnswer } from '@/core/KeyboardSystem';
import { onMounted, onUnmounted, ref } from 'vue';
import { UNDERLINE_BLINK_PERIOD_MS } from '@/core/Constants';
import EffectSettings from '@/core/EffectSettings';
import KeyboardSystem from '@/core/KeyboardSystem';
import { getText } from '@/core/Texts';

defineProps<{ question: string }>();

const emit = defineEmits<{ yes: []; no: [] }>();

const root = ref<HTMLElement | null>(null);
const yesButton = ref<HTMLButtonElement | null>(null);
const noButton = ref<HTMLButtonElement | null>(null);

const blinkPeriod = `${UNDERLINE_BLINK_PERIOD_MS}ms`;
const blinks = EffectSettings.plays('NON_ESSENTIAL') && !EffectSettings.pulsesAreStill();

/** The arrows move the focus between the two buttons, and Escape declines (UI-32). Enter presses the button with the focus, as the
 * browser does, and Tab and Shift+Tab are kept inside the dialog by the layer. */
function onKey(event: KeyboardEvent): KeyAnswer {
    const isArrow = KeyboardSystem.matches(event, 'ARROW_NEXT') || KeyboardSystem.matches(event, 'ARROW_PREVIOUS');
    const isEscape = KeyboardSystem.matches(event, 'ESCAPE');

    if (isArrow) {
        const other = document.activeElement === noButton.value ? yesButton.value : noButton.value;
        other?.focus();
    }

    if (isEscape) {
        emit('no');
    }

    return isArrow || isEscape ? 'USED_AND_STOPPED' : 'NOT_USED';
}

onMounted(() => {
    KeyboardSystem.pushLayer('DIALOG', { onKey });
    KeyboardSystem.focusInto('DIALOG', root.value!);
    noButton.value?.focus();
});

onUnmounted(() => KeyboardSystem.removeLayer('DIALOG'));
</script>

<template>
    <div
        ref="root"
        class="confirm"
        :class="{ 'is-blinking': blinks }"
        role="alertdialog"
        aria-modal="true"
        :aria-label="question"
        :style="{ '--blink-period': blinkPeriod }"
    >
        <div class="confirm__panel">
            <p>{{ question }}</p>
            <div class="confirm__buttons">
                <button ref="yesButton" type="button" class="confirm__button" @click="emit('yes')">{{ getText('ui.game.confirm_yes') }}</button>
                <button ref="noButton" type="button" class="confirm__button" @click="emit('no')">{{ getText('ui.game.confirm_no') }}</button>
            </div>
        </div>
    </div>
</template>

<style scoped>
.confirm {
    position: fixed;
    inset: 0;
    z-index: 900;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--veil-background);
    color: var(--text-color);
}

.confirm__panel {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: space-around;
    box-sizing: border-box;
    width: 520px;
    max-width: calc(100vw - 32px);
    height: 200px;
    border: 2px solid var(--panel-border);
    background: var(--panel-background);
    font-size: 24px;
}

.confirm__panel p {
    margin: 0;
    padding: 0 16px;
    text-align: center;
}

.confirm__buttons {
    display: flex;
    gap: 64px;
}

.confirm__button {
    position: relative;
    padding: 5px 12px;
    border: none;
    background: var(--button-background);
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    cursor: pointer;
}

.confirm__button:hover {
    background: var(--button-hover-background);
}

.confirm__button:focus {
    outline: none;
}

.confirm__button:focus::after {
    content: '';
    position: absolute;
    top: calc(100% + 4px);
    right: 0;
    left: 0;
    height: 2px;
    background: var(--text-color);
}

.confirm.is-blinking .confirm__button:focus::after {
    animation: confirm-blink var(--blink-period) ease-in-out infinite;
}

@keyframes confirm-blink {
    0%,
    100% {
        opacity: 1;
    }

    50% {
        opacity: 0;
    }
}
</style>

<script setup lang="ts" generic="Option extends string">
import { UNDERLINE_BLINK_PERIOD_MS } from '@/core/Constants';
import EffectSettings from '@/core/EffectSettings';

type Entry = { option: Option; text: string };

defineProps<{
    entries: readonly Entry[];
    selection: Option;
    choice: Option | undefined;
}>();

const emit = defineEmits<{
    select: [option: Option];
    choose: [option: Option];
}>();

const blinkPeriod = `${UNDERLINE_BLINK_PERIOD_MS}ms`;
const blinks = EffectSettings.plays('NON_ESSENTIAL') && !EffectSettings.pulsesAreStill();
</script>

<template>
    <div class="menu-options" role="menu" :style="{ '--blink-period': blinkPeriod }">
        <button
            v-for="entry in entries"
            :key="entry.option"
            type="button"
            role="menuitem"
            tabindex="-1"
            class="menu-options__option"
            :class="{
                'is-selected': selection === entry.option,
                'is-blinking': blinks && selection === entry.option && choice === undefined,
                'is-chosen': choice === entry.option
            }"
            @mouseenter="emit('select', entry.option)"
            @click="emit('choose', entry.option)"
        >
            {{ entry.text }}
        </button>
    </div>
</template>

<style scoped>
.menu-options {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
}

.menu-options__option {
    position: relative;
    padding: 0;
    border: none;
    background: none;
    color: var(--text-color);
    font-family: var(--ui-font);
    font-size: 24px;
    line-height: 1.2;
    text-align: left;
    cursor: pointer;
}

.menu-options__option.is-selected::before {
    content: '';
    position: absolute;
    top: 0;
    right: calc(100% + 12px);
    border-top: 14.4px solid transparent;
    border-bottom: 14.4px solid transparent;
    border-left: 12px solid var(--text-color);
}

.menu-options__option.is-selected::after {
    content: '';
    position: absolute;
    top: calc(100% + 4px);
    right: 0;
    left: 0;
    height: 2px;
    background: var(--text-color);
}

.menu-options__option.is-blinking::after {
    animation: menu-options-blink var(--blink-period) ease-in-out infinite;
}

.menu-options__option.is-chosen {
    color: var(--menu-chosen-color);
}

.menu-options__option.is-chosen::before {
    border-left-color: var(--menu-chosen-color);
}

.menu-options__option.is-chosen::after {
    background: var(--menu-chosen-color);
}

@keyframes menu-options-blink {
    0%,
    100% {
        opacity: 1;
    }

    50% {
        opacity: 0;
    }
}
</style>

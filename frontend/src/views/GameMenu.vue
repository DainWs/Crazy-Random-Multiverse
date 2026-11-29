<script setup lang="ts">
import type { MenuOption } from '@/core/SettingsSystem';
import { onUnmounted } from 'vue';
import { UNDERLINE_BLINK_PERIOD_MS } from '@/core/Constants';
import EffectSettings from '@/core/EffectSettings';
import SettingsSystem, { MENU_OPTIONS } from '@/core/SettingsSystem';
import { getText } from '@/core/Texts';

const OPTION_TEXT_KEYS = new Map<MenuOption, string>([
    ['RESUME', 'ui.menu.resume'],
    ['SETTINGS', 'ui.menu.settings'],
    ['HELP', 'ui.menu.help']
]);

const menuOpen = SettingsSystem.menuOpen;
const selection = SettingsSystem.menuSelection;
const choice = SettingsSystem.menuChoice;
const options = MENU_OPTIONS.map((option) => ({ option, text: getText(OPTION_TEXT_KEYS.get(option)!) }));
const blinkPeriod = `${UNDERLINE_BLINK_PERIOD_MS}ms`;
const blinks = EffectSettings.plays('NON_ESSENTIAL') && !EffectSettings.pulsesAreStill();

onUnmounted(() => SettingsSystem.closeMenu());
</script>

<template>
    <div v-if="menuOpen" class="game-menu-veil" @click.self="SettingsSystem.closeMenu()">
        <div class="game-menu" role="menu" :style="{ '--blink-period': blinkPeriod }">
            <button
                v-for="entry in options"
                :key="entry.option"
                type="button"
                role="menuitem"
                tabindex="-1"
                class="game-menu__option"
                :class="{
                    'is-selected': selection === entry.option,
                    'is-blinking': blinks && selection === entry.option && choice === undefined,
                    'is-chosen': choice === entry.option
                }"
                @mouseenter="SettingsSystem.selectMenuOption(entry.option)"
                @click="SettingsSystem.chooseMenuOption(entry.option)"
            >
                {{ entry.text }}
            </button>
        </div>
    </div>
</template>

<style scoped>
.game-menu-veil {
    position: fixed;
    inset: 0;
    z-index: 900;
    display: flex;
    align-items: center;
    box-sizing: border-box;
    padding-left: 64px;
    background: var(--veil-background);
}

.game-menu {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
}

.game-menu__option {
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

.game-menu__option.is-selected::before {
    content: '';
    position: absolute;
    top: 0;
    right: calc(100% + 12px);
    border-top: 14.4px solid transparent;
    border-bottom: 14.4px solid transparent;
    border-left: 12px solid var(--text-color);
}

.game-menu__option.is-selected::after {
    content: '';
    position: absolute;
    top: calc(100% + 4px);
    right: 0;
    left: 0;
    height: 2px;
    background: var(--text-color);
}

.game-menu__option.is-blinking::after {
    animation: game-menu-blink var(--blink-period) ease-in-out infinite;
}

.game-menu__option.is-chosen {
    color: var(--menu-chosen-color);
}

.game-menu__option.is-chosen::before {
    border-left-color: var(--menu-chosen-color);
}

.game-menu__option.is-chosen::after {
    background: var(--menu-chosen-color);
}

@keyframes game-menu-blink {
    0%,
    100% {
        opacity: 1;
    }

    50% {
        opacity: 0;
    }
}
</style>

<script setup lang="ts">
import type { MenuOption } from '@/core/SettingsSystem';
import { onUnmounted } from 'vue';
import SettingsSystem, { MENU_OPTIONS } from '@/core/SettingsSystem';
import { getText } from '@/core/Texts';
import MenuOptions from '@/views/MenuOptions.vue';

const OPTION_TEXT_KEYS = new Map<MenuOption, string>([
    ['RESUME', 'ui.menu.resume'],
    ['SETTINGS', 'ui.menu.settings'],
    ['HELP', 'ui.menu.help']
]);

const menuOpen = SettingsSystem.menuOpen;
const selection = SettingsSystem.menuSelection;
const choice = SettingsSystem.menuChoice;
const entries = MENU_OPTIONS.map((option) => ({ option, text: getText(OPTION_TEXT_KEYS.get(option)!) }));

onUnmounted(() => SettingsSystem.closeMenu());
</script>

<template>
    <div v-if="menuOpen" class="game-menu-veil" @click.self="SettingsSystem.closeMenu()">
        <MenuOptions
            :entries="entries"
            :selection="selection"
            :choice="choice"
            @select="SettingsSystem.selectMenuOption"
            @choose="SettingsSystem.chooseMenuOption"
        />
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
</style>

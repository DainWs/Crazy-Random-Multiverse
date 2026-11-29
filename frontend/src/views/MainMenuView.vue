<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue';
import partyController from '@/controllers/PartyController';
import KeyboardSystem from '@/core/KeyboardSystem';
import OptionMenu from '@/core/OptionMenu';
import SessionSystem from '@/core/SessionSystem';
import SettingsSystem from '@/core/SettingsSystem';
import { getText } from '@/core/Texts';
import MenuOptions from '@/views/MenuOptions.vue';

type MainMenuOption = 'CREATE' | 'JOIN' | 'SETTINGS';

const MAIN_MENU_OPTIONS: readonly MainMenuOption[] = ['CREATE', 'JOIN', 'SETTINGS'];

const OPTION_TEXT_KEYS = new Map<MainMenuOption, string>([
    ['CREATE', 'ui.main_menu.create_party'],
    ['JOIN', 'ui.main_menu.join_party'],
    ['SETTINGS', 'ui.main_menu.settings']
]);

/** A failure of creating a party is a notice (UI-18). */
async function createParty() {
    const errorKey = await partyController.createParty();
    if (errorKey) {
        SessionSystem.showNotice(errorKey);
    }
}

const OPTION_ACTIONS = new Map<MainMenuOption, () => void>([
    ['CREATE', createParty],
    ['JOIN', () => SessionSystem.openPartyList()],
    ['SETTINGS', () => SettingsSystem.openPanel()]
]);

const menu = new OptionMenu<MainMenuOption>(MAIN_MENU_OPTIONS, (option) => OPTION_ACTIONS.get(option)!());
const entries = MAIN_MENU_OPTIONS.map((option) => ({ option, text: getText(OPTION_TEXT_KEYS.get(option)!) }));
const user = SessionSystem.user;

onMounted(() => KeyboardSystem.pushLayer('MAIN_MENU', { onKey: (event) => menu.onKey(event) }));

onUnmounted(() => {
    menu.forgetChoice();
    KeyboardSystem.removeLayer('MAIN_MENU');
});
</script>

<template>
    <main class="main-menu">
        <svg class="main-menu__sky" viewBox="0 0 1920 1080" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
            <ellipse cx="960" cy="1750" rx="1000" ry="900" fill="#122330" fill-opacity="0.45" stroke="#1f3a52" stroke-width="2" />
            <g fill="#4b6a8a">
                <circle cx="1183" cy="99" r="3" />
                <circle cx="1870" cy="102" r="3" />
                <circle cx="1681" cy="174" r="4" />
                <circle cx="1418" cy="288" r="4" />
                <circle cx="1222" cy="345" r="4" />
                <circle cx="793" cy="316" r="4" />
                <circle cx="1866" cy="573" r="3" />
                <circle cx="1826" cy="699" r="3" />
                <circle cx="1777" cy="855" r="4" />
                <circle cx="1233" cy="849" r="4" />
                <circle cx="1448" cy="948" r="4" />
                <circle cx="791" cy="775" r="4" />
                <circle cx="1003" cy="735" r="3" />
            </g>
            <g fill="#8a7a2e">
                <circle cx="952" cy="294" r="3" />
                <circle cx="1471" cy="864" r="4" />
                <circle cx="1846" cy="437" r="3" />
            </g>
        </svg>

        <p class="main-menu__user">
            <svg viewBox="0 0 24 24" aria-hidden="true">
                <circle cx="12" cy="8" r="4" />
                <path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7" />
            </svg>
            <span>{{ getText('ui.main_menu.playing_as') }}</span>
            <strong>{{ user?.name }}</strong>
        </p>

        <div class="main-menu__block">
            <h1>{{ getText('ui.main_menu.title') }}</h1>
            <MenuOptions
                :entries="entries"
                :selection="menu.selection.value"
                :choice="menu.choice.value"
                @select="menu.select($event)"
                @choose="menu.choose($event)"
            />
        </div>

        <svg class="main-menu__cards" viewBox="0 0 900 460" aria-hidden="true">
            <defs>
                <g id="main-menu-card">
                    <rect x="-95" y="-135" width="190" height="270" rx="14" fill="#1c2733" stroke-width="5" />
                    <rect x="-80" y="-120" width="160" height="120" rx="8" fill="#263a50" />
                    <circle cx="0" cy="-62" r="38" fill="none" stroke-width="4" />
                    <path d="M-55 30h110M-55 52h110M-55 74h110" stroke="#3a4756" stroke-width="6" stroke-linecap="round" />
                </g>
            </defs>
            <use href="#main-menu-card" transform="translate(150 300) rotate(-25)" stroke="#2e9d62" />
            <use href="#main-menu-card" transform="translate(750 300) rotate(25)" stroke="#d04a3c" />
            <use href="#main-menu-card" transform="translate(300 255) rotate(-12)" stroke="#2f7bd0" />
            <use href="#main-menu-card" transform="translate(600 255) rotate(12)" stroke="#1ab5cc" />
            <g class="main-menu__leader" transform="translate(450 230) scale(1.15)">
                <use href="#main-menu-card" stroke="#f1c40f" />
                <circle cx="0" cy="-62" r="31" fill="#111111" stroke="#8a7a2e" stroke-width="3" />
                <path d="M-30 -45l-4 -34 17 16 17 -24 17 24 17 -16 -4 34z" fill="#f1c40f" transform="scale(0.8) translate(0 -2)" />
            </g>
        </svg>
    </main>
</template>

<style scoped>
.main-menu {
    position: absolute;
    inset: 0;
    z-index: 1;
    overflow: hidden;
    background: radial-gradient(ellipse at 70% 55%, #122330 0%, #0d1822 35%, #0a1016 75%);
    color: var(--text-color);
}

.main-menu__sky {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
}

.main-menu__user {
    position: absolute;
    top: 24px;
    right: 24px;
    display: flex;
    align-items: center;
    gap: 12px;
    margin: 0;
    font-size: 18px;
}

.main-menu__user svg {
    width: 24px;
    height: 24px;
    fill: none;
    stroke: currentColor;
    stroke-width: 2;
}

.main-menu__user strong {
    font-size: 24px;
}

.main-menu__block {
    position: absolute;
    top: 50%;
    left: 64px;
    transform: translateY(-50%);
}

.main-menu__block h1 {
    margin: 0 0 57px;
    font-size: 64px;
    line-height: 1.2;
}

.main-menu__cards {
    position: absolute;
    top: 50%;
    right: 5vw;
    width: 46vw;
    max-width: 900px;
    transform: translateY(-50%);
    pointer-events: none;
}

.main-menu__leader {
    filter: drop-shadow(0 0 18px rgba(241, 196, 15, 0.55));
}
</style>

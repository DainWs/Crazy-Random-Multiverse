<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue';
import { AUTO, Scale } from 'phaser';
import { Boot } from '@/scenes/Boot';
import { GameLoad } from '@/scenes/GameLoad';
import { GameScene } from '@/scenes/Game';
import { Preloader } from '@/scenes/Preloader';
import useAppController from '@/AppController';
import { RENDER_SCALE } from '@/core/Constants';
import FileDropSystem from '@/core/FileDropSystem';
import KeyboardSystem from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';
import MainMenuView from '@/views/MainMenuView.vue';
import PartyListView from '@/views/PartyListView.vue';
import PartyView from '@/views/PartyView.vue';
import ConnectionNotice from '@/views/ConnectionNotice.vue';
import SessionNotice from '@/views/SessionNotice.vue';
import SettingsScreen from '@/views/SettingsScreen.vue';
import HelpPanel from '@/views/HelpPanel.vue';
import GameMenu from '@/views/GameMenu.vue';

const config: Phaser.Types.Core.GameConfig = {
    type: AUTO,
    scale: {
        mode: Scale.NONE,
        zoom: 1 / RENDER_SCALE,
        width: window.innerWidth * RENDER_SCALE,
        height: window.innerHeight * RENDER_SCALE
    },
    parent: 'game-container',
    pixelArt: false,
    antialias: true,
    transparent: true,
    input: {
        // KeyboardSystem is the only listener of the keyboard (UI-32)
        keyboard: false
    },
    scene: [
        Boot,
        Preloader,
        GameLoad,
        GameScene
    ],
    audio: {
        disableWebAudio: false
    }
};

const controller = useAppController(config);

onMounted(() => {
    KeyboardSystem.start();
    FileDropSystem.start();
    controller.createGame();
});
onUnmounted(() => {
    controller.destroyGame();
    FileDropSystem.stop();
    KeyboardSystem.stop();
});

const game = controller.getReactiveGame();
const screen = SessionSystem.screen;
const partyListOpen = SessionSystem.partyListOpen;
const scene = controller.getReactiveScene();
defineExpose({ scene, game });
</script>

<template>
    <ConnectionNotice />
    <SessionNotice />
    <PartyListView v-if="screen === 'MAIN_MENU' && partyListOpen" />
    <MainMenuView v-else-if="screen === 'MAIN_MENU'" />
    <PartyView v-else-if="screen === 'PARTY'" />
    <div id="game-container" :class="{ 'is-hidden': screen !== 'GAME' }"></div>
    <template v-if="screen === 'MAIN_MENU' || screen === 'GAME'">
        <SettingsScreen />
    </template>
    <GameMenu v-if="screen === 'GAME'" />
    <HelpPanel v-if="screen === 'GAME'" />
</template>

<style>
:root {
    --panel-background: #1b2631;
    --panel-border: #34495e;
    --text-color: #ffffff;
    --alert-color: #e74c3c;
    --alert-text-color: #ff6b6b;
    --secondary-text-color: #bdc3c7;
    --night: #0e151c;
    --settings-ground: #111a22;
    --primary-button-background: #1a5fa8;
    --primary-button-hover-background: #2674c4;
    --veil-background: rgba(0, 0, 0, 0.7);
    --button-background: #34495e;
    --button-hover-background: #46627f;
    --menu-chosen-color: #f1c40f;
    --good-color: #2ecc71;
    --ui-font: 'Atkinson Hyperlegible', sans-serif;
}

html,
body {
    font-family: var(--ui-font);
    background-image: url(assets/background_gold.png);
    background-position: center center;
}

.screen {
    position: absolute;
    inset: 0;
    z-index: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
}

.error {
    color: #b00020;
}

#game-container.is-hidden {
    visibility: hidden;
}

#game-container {
    width: 100vw;
    height: 100vh;
}
</style>
import type { KeyAnswer, KeyLayerName, KeyName } from '@/core/KeyboardSystem';
import { computed, shallowRef } from 'vue';
import * as Constants from '@/core/Constants';
import EffectSettings from '@/core/EffectSettings';
import KeyboardSystem from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';

/** The cameras the board can be seen with (VIEW-57). */
type BoardCamera = 'TOP_DOWN' | 'TILTED';

/** The cameras in the order the settings screen lists them. */
const BOARD_CAMERAS: readonly BoardCamera[] = ['TOP_DOWN', 'TILTED'];

/** The camera of a player who never chose one, and of a choice kept that is not a camera (UI-33). */
const DEFAULT_BOARD_CAMERA: BoardCamera = 'TOP_DOWN';

function isBoardCamera(value: unknown): value is BoardCamera {
  return BOARD_CAMERAS.some((camera) => camera === value);
}

/** Reads what was kept. A browser without storage, or with something else in it, gets the default camera (UI-33). */
function loadBoardCamera(): BoardCamera {
  try {
    const stored = window.localStorage.getItem(Constants.BOARD_CAMERA_STORAGE_KEY);

    return isBoardCamera(stored) ? stored : DEFAULT_BOARD_CAMERA;
  } catch {
    return DEFAULT_BOARD_CAMERA;
  }
}

function saveBoardCamera(camera: BoardCamera) {
  try {
    window.localStorage.setItem(Constants.BOARD_CAMERA_STORAGE_KEY, camera);
  } catch {
    // The choice still applies until the page is closed
  }
}

/** The panels over the game screen: the game menu, the settings screen and the help panel; they are never open at once
 * (UI-33, UI-34, UI-36). */
type CornerPanel = Extract<KeyLayerName, 'MENU' | 'SETTINGS' | 'HELP'>;

/** The options of the game menu, in the order it lists them (UI-36). */
type MenuOption = 'RESUME' | 'SETTINGS' | 'HELP';

const MENU_OPTIONS: readonly MenuOption[] = ['RESUME', 'SETTINGS', 'HELP'];

const currentBoardCamera = shallowRef<BoardCamera>(loadBoardCamera());
const currentOpenPanel = shallowRef<CornerPanel | undefined>(undefined);
const currentMenuSelection = shallowRef<MenuOption>(MENU_OPTIONS[0]);
const currentMenuChoice = shallowRef<MenuOption | undefined>(undefined);
let menuChoiceTimer: ReturnType<typeof setTimeout> | undefined;

/** Read-only views for Vue components; computed does not wrap the value in a proxy. */
const boardCamera = computed(() => currentBoardCamera.value);
const panelOpen = computed(() => currentOpenPanel.value === 'SETTINGS');
const helpOpen = computed(() => currentOpenPanel.value === 'HELP');
const menuOpen = computed(() => currentOpenPanel.value === 'MENU');
const menuSelection = computed(() => currentMenuSelection.value);
const menuChoice = computed(() => currentMenuChoice.value);
/** Either panel disables gameplay while it is open (UI-4). */
const anyPanelOpen = computed(() => currentOpenPanel.value !== undefined);

function setBoardCamera(camera: BoardCamera) {
  currentBoardCamera.value = camera;
  saveBoardCamera(camera);
}

function openPanel() {
  showCornerPanel('SETTINGS');
}

function closePanel() {
  closeCornerPanel('SETTINGS');
}

function togglePanel() {
  toggleCornerPanel('SETTINGS');
}

function closeHelp() {
  closeCornerPanel('HELP');
}

function toggleHelp() {
  toggleCornerPanel('HELP');
}

/** The layer of a panel is pushed when the panel opens and removed when it closes, so what is open and what receives the keys never disagree. */
function showCornerPanel(panel: CornerPanel) {
  if (currentOpenPanel.value !== undefined) {
    forgetMenuChoice();
    KeyboardSystem.removeLayer(currentOpenPanel.value);
  }

  currentOpenPanel.value = panel;
  const onKey = panel === 'MENU' ? onMenuKey : (event: KeyboardEvent) => escapeClosesPanel(event, panel);
  KeyboardSystem.pushLayer(panel, { onKey });
}

function closeCornerPanel(panel: CornerPanel) {
  if (currentOpenPanel.value === panel) {
    currentOpenPanel.value = undefined;
    KeyboardSystem.removeLayer(panel);
  }
}

function openMenu() {
  forgetMenuChoice();
  currentMenuSelection.value = MENU_OPTIONS[0];
  showCornerPanel('MENU');
}

function closeMenu() {
  forgetMenuChoice();
  closeCornerPanel('MENU');
}

/** The pointer over an option selects it, unless one was chosen: then the selection stays (UI-36). */
function selectMenuOption(option: MenuOption) {
  if (currentMenuChoice.value === undefined) {
    currentMenuSelection.value = option;
  }
}

/** Moves the selection to the next option (`1`) or the previous one (`-1`), going round at both ends (UI-36). */
function moveMenuSelection(step: 1 | -1) {
  const index = MENU_OPTIONS.indexOf(currentMenuSelection.value);
  selectMenuOption(MENU_OPTIONS[(index + step + MENU_OPTIONS.length) % MENU_OPTIONS.length]);
}

/** Chooses an option: it is shown chosen and, once the wait ends, the menu does what it says. While it waits no other option can
 * be chosen. The wait is a non-essential effect, so without it the option acts at once (VIEW-60). */
function chooseMenuOption(option: MenuOption) {
  if (currentMenuChoice.value === undefined) {
    currentMenuSelection.value = option;
    currentMenuChoice.value = option;
    const waitMs = EffectSettings.plays('NON_ESSENTIAL') ? Constants.MENU_CHOICE_WAIT_MS : 0;
    menuChoiceTimer = setTimeout(() => doMenuOption(option), waitMs);
  }
}

function doMenuOption(option: MenuOption) {
  forgetMenuChoice();
  closeCornerPanel('MENU');
  MENU_ACTIONS.get(option)!();
}

const MENU_ACTIONS = new Map<MenuOption, () => void>([
  ['RESUME', () => undefined],
  ['SETTINGS', () => showCornerPanel('SETTINGS')],
  ['HELP', () => showCornerPanel('HELP')]
]);

function forgetMenuChoice() {
  clearTimeout(menuChoiceTimer);
  currentMenuChoice.value = undefined;
}

/** The layer of the menu keeps its own selection, so it does not move the focus of the browser (UI-36). */
function onMenuKey(event: KeyboardEvent): KeyAnswer {
  const answers = new Map<KeyName, () => void>([
    ['ESCAPE', closeMenu],
    ['FOCUS_NEXT', () => moveMenuSelection(1)],
    ['ARROW_NEXT', () => moveMenuSelection(1)],
    ['FOCUS_PREVIOUS', () => moveMenuSelection(-1)],
    ['ARROW_PREVIOUS', () => moveMenuSelection(-1)],
    ['CONFIRM', () => chooseMenuOption(currentMenuSelection.value)]
  ]);

  const key = [...answers.keys()].find((candidate) => KeyboardSystem.matches(event, candidate));
  if (key) {
    answers.get(key)!();
  }

  return key ? 'USED_AND_STOPPED' : 'NOT_USED';
}

function toggleCornerPanel(panel: CornerPanel) {
  if (currentOpenPanel.value === panel) {
    closeCornerPanel(panel);
  } else {
    showCornerPanel(panel);
  }
}

/** Outside the game screen Escape does nothing, on any screen (UI-33). */
function escapeClosesPanel(event: KeyboardEvent, panel: CornerPanel): KeyAnswer {
  const closes = KeyboardSystem.matches(event, 'ESCAPE') && SessionSystem.screen.value === 'GAME';
  if (closes) {
    closeCornerPanel(panel);
  }

  return closes ? 'USED_AND_STOPPED' : 'NOT_USED';
}

/** The settings of the player (UI-33), preferences of this browser and not game state nor part of the contract, and the panels
 * of the corner buttons (UI-33, UI-34). */
const SettingsSystem = {
  boardCamera,
  panelOpen,
  helpOpen,
  menuOpen,
  menuSelection,
  menuChoice,
  anyPanelOpen,
  setBoardCamera,
  openPanel,
  closePanel,
  togglePanel,
  closeHelp,
  toggleHelp,
  openMenu,
  closeMenu,
  selectMenuOption,
  chooseMenuOption
};

export type { BoardCamera, MenuOption };
export { MENU_OPTIONS, BOARD_CAMERAS, DEFAULT_BOARD_CAMERA };
export default SettingsSystem;

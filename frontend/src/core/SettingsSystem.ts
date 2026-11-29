import type { KeyAnswer, KeyLayerName } from '@/core/KeyboardSystem';
import { computed, shallowRef } from 'vue';
import KeyboardSystem from '@/core/KeyboardSystem';
import SessionSystem from '@/core/SessionSystem';

/** The cameras the board can be seen with (VIEW-57). */
type BoardCamera = 'TOP_DOWN' | 'TILTED';

/** The cameras in the order the settings screen lists them. */
const BOARD_CAMERAS: readonly BoardCamera[] = ['TOP_DOWN', 'TILTED'];

/** The camera of a player who never chose one, and of a choice kept that is not a camera (UI-33). */
const DEFAULT_BOARD_CAMERA: BoardCamera = 'TOP_DOWN';

/** Where the browser keeps the camera: the preference stays on that device and is not sent anywhere (UI-27). */
const BOARD_CAMERA_STORAGE_KEY = 'crm.settings.boardCamera';

function isBoardCamera(value: unknown): value is BoardCamera {
  return BOARD_CAMERAS.some((camera) => camera === value);
}

/** Reads what was kept. A browser without storage, or with something else in it, gets the default camera (UI-33). */
function loadBoardCamera(): BoardCamera {
  try {
    const stored = window.localStorage.getItem(BOARD_CAMERA_STORAGE_KEY);

    return isBoardCamera(stored) ? stored : DEFAULT_BOARD_CAMERA;
  } catch {
    return DEFAULT_BOARD_CAMERA;
  }
}

function saveBoardCamera(camera: BoardCamera) {
  try {
    window.localStorage.setItem(BOARD_CAMERA_STORAGE_KEY, camera);
  } catch {
    // The choice still applies until the page is closed
  }
}

/** The panels opened from the buttons of the top right corner; they are never open at once (UI-33, UI-34). */
type CornerPanel = Extract<KeyLayerName, 'SETTINGS' | 'HELP'>;

const currentBoardCamera = shallowRef<BoardCamera>(loadBoardCamera());
const currentOpenPanel = shallowRef<CornerPanel | undefined>(undefined);

/** Read-only views for Vue components; computed does not wrap the value in a proxy. */
const boardCamera = computed(() => currentBoardCamera.value);
const panelOpen = computed(() => currentOpenPanel.value === 'SETTINGS');
const helpOpen = computed(() => currentOpenPanel.value === 'HELP');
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
    KeyboardSystem.removeLayer(currentOpenPanel.value);
  }

  currentOpenPanel.value = panel;
  KeyboardSystem.pushLayer(panel, { onKey: (event) => escapeClosesPanel(event, panel) });
}

function closeCornerPanel(panel: CornerPanel) {
  if (currentOpenPanel.value === panel) {
    currentOpenPanel.value = undefined;
    KeyboardSystem.removeLayer(panel);
  }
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
  anyPanelOpen,
  setBoardCamera,
  openPanel,
  closePanel,
  togglePanel,
  closeHelp,
  toggleHelp
};

export type { BoardCamera };
export { BOARD_CAMERAS, BOARD_CAMERA_STORAGE_KEY, DEFAULT_BOARD_CAMERA };
export default SettingsSystem;

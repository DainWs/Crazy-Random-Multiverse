import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import EffectSettings from '@/core/EffectSettings';
import KeyboardSystem from '@/core/KeyboardSystem';
import * as Constants from '@/core/Constants';
import SettingsSystem, { DEFAULT_BOARD_CAMERA } from '@/core/SettingsSystem';

const session = vi.hoisted(() => ({ screen: 'GAME' as string | undefined }));

vi.mock('@/core/SessionSystem', () => ({
  default: { screen: { get value() { return session.screen; } } }
}));

/** The choice is read when the module loads, so each test of the loading gets a fresh module. */
async function loadSettings() {
  vi.resetModules();
  const module = await import('@/core/SettingsSystem');

  return module.default;
}

// UI-33
describe('SettingsSystem', () => {
  const pressEscape = () => window.dispatchEvent(new KeyboardEvent('keydown', { code: 'Escape', cancelable: true }));

  /** The help panel opens only from the game menu (UI-36). */
  function openHelp() {
    SettingsSystem.openMenu();
    SettingsSystem.chooseMenuOption('HELP');
    vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);
  }

  beforeEach(() => {
    vi.useFakeTimers();
    SettingsSystem.closePanel();
    SettingsSystem.closeHelp();
    SettingsSystem.closeMenu();
    window.localStorage.clear();
    session.screen = 'GAME';
    KeyboardSystem.start();
  });

  afterEach(() => {
    KeyboardSystem.stop();
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  // UI-32, UI-33, UI-34
  describe('the keys of the panels', () => {
    it('pushes the layer of the settings screen when it opens', () => {
      SettingsSystem.openPanel();

      expect(KeyboardSystem.hasLayer('SETTINGS')).toBe(true);
    });

    it('removes the layer of the settings screen when it closes', () => {
      SettingsSystem.openPanel();

      SettingsSystem.closePanel();

      expect(KeyboardSystem.hasLayer('SETTINGS')).toBe(false);
    });

    it('closes the settings screen on Escape on the game screen', () => {
      SettingsSystem.openPanel();

      pressEscape();

      expect(SettingsSystem.panelOpen.value).toBe(false);
    });

    it('closes the help panel on Escape', () => {
      openHelp();

      pressEscape();

      expect(SettingsSystem.helpOpen.value).toBe(false);
    });

    it('keeps the settings screen open on Escape outside the game screen', () => {
      session.screen = 'MAIN_MENU';
      SettingsSystem.openPanel();

      pressEscape();

      expect(SettingsSystem.panelOpen.value).toBe(true);
    });

    it('leaves only the layer of the panel that was opened last', () => {
      SettingsSystem.openPanel();

      openHelp();

      expect([KeyboardSystem.hasLayer('SETTINGS'), KeyboardSystem.hasLayer('HELP')]).toEqual([false, true]);
    });
  });

  describe('the panel', () => {
    it('opens and closes', () => {
      SettingsSystem.openPanel();
      const opened = SettingsSystem.panelOpen.value;

      SettingsSystem.closePanel();

      expect([opened, SettingsSystem.panelOpen.value]).toEqual([true, false]);
    });

    it('toggles', () => {
      SettingsSystem.togglePanel();
      const afterFirst = SettingsSystem.panelOpen.value;

      SettingsSystem.togglePanel();

      expect([afterFirst, SettingsSystem.panelOpen.value]).toEqual([true, false]);
    });
  });

  // UI-34
  describe('the help panel', () => {
    beforeEach(() => {
      SettingsSystem.closeHelp();
    });

    it('opens and closes', () => {
      openHelp();
      const afterFirst = SettingsSystem.helpOpen.value;

      SettingsSystem.closeHelp();

      expect([afterFirst, SettingsSystem.helpOpen.value]).toEqual([true, false]);
    });

    it('closes the settings when it opens', () => {
      SettingsSystem.openPanel();

      openHelp();

      expect([SettingsSystem.panelOpen.value, SettingsSystem.helpOpen.value]).toEqual([false, true]);
    });

    it('closes when the settings open', () => {
      openHelp();

      SettingsSystem.togglePanel();

      expect([SettingsSystem.panelOpen.value, SettingsSystem.helpOpen.value]).toEqual([true, false]);
    });

    it('keeps the settings open when the help is closed', () => {
      SettingsSystem.openPanel();

      SettingsSystem.closeHelp();

      expect(SettingsSystem.panelOpen.value).toBe(true);
    });

    // UI-4
    it.each([
      { open: 'settings', toggle: () => SettingsSystem.togglePanel() },
      { open: 'help', toggle: openHelp }
    ])('counts the $open panel as a panel open', ({ toggle }) => {
      toggle();

      expect(SettingsSystem.anyPanelOpen.value).toBe(true);
    });

    it('counts no panel open when both are closed', () => {
      expect(SettingsSystem.anyPanelOpen.value).toBe(false);
    });
  });

  // UI-36, VIEW-60
  describe('the game menu', () => {
    const press = (code: string, shiftKey = false) =>
      window.dispatchEvent(new KeyboardEvent('keydown', { code, shiftKey, cancelable: true }));

    beforeEach(() => {
      vi.useFakeTimers();
      SettingsSystem.openMenu();
    });

    it('opens with "Reanudar" selected', () => {
      expect(SettingsSystem.menuSelection.value).toBe('RESUME');
    });

    it('pushes its layer when it opens', () => {
      expect(KeyboardSystem.hasLayer('MENU')).toBe(true);
    });

    it('removes its layer when it closes', () => {
      SettingsSystem.closeMenu();

      expect(KeyboardSystem.hasLayer('MENU')).toBe(false);
    });

    it('closes the settings screen when it opens', () => {
      SettingsSystem.closeMenu();
      SettingsSystem.openPanel();

      SettingsSystem.openMenu();

      expect([SettingsSystem.panelOpen.value, SettingsSystem.menuOpen.value]).toEqual([false, true]);
    });

    it('counts as a panel open', () => {
      expect(SettingsSystem.anyPanelOpen.value).toBe(true);
    });

    it.each([
      { code: 'Tab', shiftKey: false, expected: 'SETTINGS' },
      { code: 'ArrowDown', shiftKey: false, expected: 'SETTINGS' },
      { code: 'Tab', shiftKey: true, expected: 'HELP' },
      { code: 'ArrowUp', shiftKey: false, expected: 'HELP' }
    ])('moves the selection to $expected on $code (shift $shiftKey)', ({ code, shiftKey, expected }) => {
      press(code, shiftKey);

      expect(SettingsSystem.menuSelection.value).toBe(expected);
    });

    it('goes round from the last option to the first', () => {
      press('Tab');
      press('Tab');

      press('Tab');

      expect(SettingsSystem.menuSelection.value).toBe('RESUME');
    });

    it('selects the option under the pointer', () => {
      SettingsSystem.selectMenuOption('HELP');

      expect(SettingsSystem.menuSelection.value).toBe('HELP');
    });

    it('closes on Escape at once', () => {
      press('Escape');

      expect(SettingsSystem.menuOpen.value).toBe(false);
    });

    it('closes on Escape while an option waits', () => {
      press('Enter');

      press('Escape');

      expect(SettingsSystem.menuOpen.value).toBe(false);
    });

    it('does not act after Escape closed it during the wait', () => {
      SettingsSystem.selectMenuOption('HELP');
      press('Enter');
      press('Escape');

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      expect(SettingsSystem.helpOpen.value).toBe(false);
    });

    it('does not act on a choice when another panel replaces the menu during the wait', () => {
      SettingsSystem.chooseMenuOption('HELP');
      SettingsSystem.openPanel();

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      expect(SettingsSystem.helpOpen.value).toBe(false);
    });

    it('stops a key it does not use', () => {
      const event = new KeyboardEvent('keydown', { code: 'Space', cancelable: true });
      const reachedGame = vi.fn(() => 'USED_AND_STOPPED' as const);
      KeyboardSystem.pushLayer('GAME', { onKey: reachedGame });
      SettingsSystem.openMenu();

      window.dispatchEvent(event);

      expect(reachedGame).not.toHaveBeenCalled();
    });

    it('shows the chosen option while it waits', () => {
      SettingsSystem.selectMenuOption('SETTINGS');

      press('Enter');

      expect(SettingsSystem.menuChoice.value).toBe('SETTINGS');
    });

    it('stays open during the wait', () => {
      press('Enter');

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS - 1);

      expect(SettingsSystem.menuOpen.value).toBe(true);
    });

    it('does not change the selection during the wait', () => {
      press('Enter');

      press('Tab');

      expect(SettingsSystem.menuSelection.value).toBe('RESUME');
    });

    it('does not choose another option during the wait', () => {
      SettingsSystem.chooseMenuOption('SETTINGS');

      SettingsSystem.chooseMenuOption('HELP');

      expect(SettingsSystem.menuChoice.value).toBe('SETTINGS');
    });

    it('closes after the wait on "Reanudar"', () => {
      press('Enter');

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      expect([SettingsSystem.menuOpen.value, SettingsSystem.anyPanelOpen.value]).toEqual([false, false]);
    });

    it('opens the settings screen after the wait on "Ajustes"', () => {
      SettingsSystem.chooseMenuOption('SETTINGS');

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      expect([SettingsSystem.menuOpen.value, SettingsSystem.panelOpen.value]).toEqual([false, true]);
    });

    it('opens the help panel after the wait on "Ayuda"', () => {
      SettingsSystem.chooseMenuOption('HELP');

      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      expect([SettingsSystem.menuOpen.value, SettingsSystem.helpOpen.value]).toEqual([false, true]);
    });

    it('acts at once without the effects', () => {
      vi.spyOn(EffectSettings, 'plays').mockReturnValue(false);

      SettingsSystem.chooseMenuOption('HELP');
      vi.advanceTimersByTime(0);

      expect(SettingsSystem.helpOpen.value).toBe(true);
    });

    it('opens again with "Reanudar" selected and nothing chosen', () => {
      SettingsSystem.chooseMenuOption('HELP');
      SettingsSystem.closeMenu();

      SettingsSystem.openMenu();

      expect([SettingsSystem.menuSelection.value, SettingsSystem.menuChoice.value]).toEqual(['RESUME', undefined]);
    });

    it('closes the help panel to the game, not to the menu', () => {
      SettingsSystem.chooseMenuOption('HELP');
      vi.advanceTimersByTime(Constants.MENU_CHOICE_WAIT_MS);

      SettingsSystem.closeHelp();

      expect(SettingsSystem.menuOpen.value).toBe(false);
    });
  });

  // VIEW-57
  describe('the camera of the board', () => {
    it('starts with the default camera when none was kept', async () => {
      const settings = await loadSettings();

      expect(settings.boardCamera.value).toBe(DEFAULT_BOARD_CAMERA);
    });

    it('reads a kept choice that is not a camera as the default one', async () => {
      window.localStorage.setItem(Constants.BOARD_CAMERA_STORAGE_KEY, 'FISHEYE');

      const settings = await loadSettings();

      expect(settings.boardCamera.value).toBe(DEFAULT_BOARD_CAMERA);
    });

    it('keeps the chosen camera for the next visit', async () => {
      SettingsSystem.setBoardCamera('TOP_DOWN');

      const settings = await loadSettings();

      expect(settings.boardCamera.value).toBe('TOP_DOWN');
    });
  });
});

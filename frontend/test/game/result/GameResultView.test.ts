import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type { GameScene } from '@/scenes/Game';
import HudSystem from '@/core/HudSystem';
import SettingsSystem from '@/core/SettingsSystem';
import GameResultView from '@/game/result/GameResultView';

vi.mock('@/core/StoreSystem', () => ({ default: { getPlayer: () => ({ code: 'p1', name: 'One' }) } }));

type FakeObject = Record<string, unknown> & { visible: boolean; destroyed: boolean };

/** An object that accepts every call a view makes on it and keeps what a test reads: whether it is visible. */
function createFake(extra: Record<string, unknown> = {}): FakeObject {
  const kept: Record<string, unknown> = { visible: true, destroyed: false, width: 100, height: 30, ...extra };
  const fake: FakeObject = new Proxy(kept, {
    get: (target, property: string) => {
      if (property === 'setVisible') {
        return (visible: boolean) => { target.visible = visible; return fake; };
      }

      if (property === 'destroy') {
        return () => { target.destroyed = true; };
      }

      return property in target ? target[property] : () => fake;
    }
  }) as FakeObject;

  return fake;
}

// VIEW-23
describe('GameResultView', () => {
  let scene: GameScene;
  let layers: FakeObject[];

  beforeEach(() => {
    layers = [];
    scene = {
      scale: { width: 1920, height: 1080 },
      cameraSystem: { getCamera: () => ({ zoom: 1 }) },
      events: { on: vi.fn(), off: vi.fn(), once: vi.fn() },
      time: { addEvent: vi.fn() },
      tweens: { add: vi.fn() },
      getLayer: () => createFake(),
      add: {
        text: () => {
          const text = createFake();
          layers.push(text);

          return text;
        },
        rectangle: () => createFake(),
        container: () => createFake({ once: () => undefined })
      }
    } as unknown as GameScene;
  });

  afterEach(() => {
    HudSystem.show();
    SettingsSystem.closePanel();
    SettingsSystem.closeHelp();
  });

  it('hides the HUD from the start of the veil', () => {
    const hudText = HudSystem.createText(scene, { level: 'BODY' });

    new GameResultView(scene, {});

    expect((hudText.layer as unknown as FakeObject).visible).toBe(false);
  });

  it('draws the lines of the result while the HUD is hidden', () => {
    new GameResultView(scene, {});

    expect(layers.every((text) => text.visible)).toBe(true);
  });

  it('closes the settings screen when the veil starts', () => {
    SettingsSystem.openPanel();

    new GameResultView(scene, {});

    expect(SettingsSystem.panelOpen.value).toBe(false);
  });

  it('closes the help panel when the veil starts', () => {
    SettingsSystem.toggleHelp();

    new GameResultView(scene, {});

    expect(SettingsSystem.helpOpen.value).toBe(false);
  });

  it('shows the HUD again for the next game', () => {
    const hudText = HudSystem.createText(scene, { level: 'BODY' });
    new GameResultView(scene, {});

    HudSystem.show();

    expect((hudText.layer as unknown as FakeObject).visible).toBe(true);
  });
});

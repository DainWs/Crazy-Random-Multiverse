import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import type Battlefield from '@/domain/Battlefield';
import type { GameScene } from '@/scenes/Game';
import { GAME_BACKGROUND_DIM_ALPHA, RENDER_SCALE, SURROUNDINGS_GOLD_TEXTURE_KEY } from '@/core/Constants';
import ScenerySystem from '@/core/ScenerySystem';
import { DEFAULT_SKIN } from '@/game/battlefield/BattlefieldSkin';

const render = vi.hoisted(() => vi.fn());

vi.mock('@/game/battlefield/BattlefieldViewStrategyDispatcher', () => ({
  dispatchBattlefieldViewStrategy: () => ({ render })
}));

type Listener = () => void;

class FakeTiles {
  public size = [0, 0];
  public sizings = 0;
  public tilePosition = [0, 0];
  public texture = '';
  public setOrigin() { return this; }
  public setVisible() { return this; }
  public setScrollFactor() { return this; }
  public setSize(width: number, height: number) { this.size = [width, height]; this.sizings += 1; return this; }
  public setTilePosition(x: number, y: number) { this.tilePosition = [x, y]; return this; }
  public setTexture(texture: string) { this.texture = texture; return this; }
}

class FakeVeil {
  public size = [0, 0];
  public fill: number[] = [];
  public setOrigin() { return this; }
  public setVisible() { return this; }
  public setScrollFactor() { return this; }
  public setSize(width: number, height: number) { this.size = [width, height]; return this; }
  public setFillStyle(color: number, alpha: number) { this.fill = [color, alpha]; return this; }
}

class FakeGraphics {
  public setVisible() { return this; }
  public setScrollFactor() { return this; }
}

class FakeContainer {
  public x = 0;
  public y = 0;
  public scale = 1;
  public depth = 0;
  private readonly listeners: Listener[] = [];

  public setScrollFactor() { return this; }
  public setDepth(depth: number) { this.depth = depth; return this; }
  public setPosition(x: number, y: number) { this.x = x; this.y = y; return this; }
  public setScale(scale: number) { this.scale = scale; return this; }
  public once(_event: string, listener: Listener) { this.listeners.push(listener); return this; }
  public destroy() { this.listeners.forEach((listener) => listener()); }
}

describe('ScenerySystem', () => {
  let scene: GameScene;
  let tiles: FakeTiles[];
  let veils: FakeVeil[];
  let containers: FakeContainer[];
  let placed: Array<[string, FakeContainer]>;
  let sceneListeners: Map<string, Listener[]>;
  let screen: { width: number; height: number };
  let zoom: number;
  const battlefield = {} as Battlefield;
  const drawFrame = () => sceneListeners.get('prerender')!.forEach((listener) => listener());

  beforeEach(() => {
    tiles = [];
    veils = [];
    containers = [];
    placed = [];
    sceneListeners = new Map();
    screen = { width: 1920 * RENDER_SCALE, height: 1080 * RENDER_SCALE };
    zoom = 1;
    render.mockClear();
    scene = {
      scale: screen,
      cameraSystem: { getCamera: () => ({ zoom }) },
      textures: { get: () => ({ getSourceImage: () => ({ width: 1920, height: 1080 }) }) },
      getLayer: (name: string) => ({ add: (container: FakeContainer) => placed.push([name, container]) }),
      events: {
        on: (event: string, listener: Listener) => sceneListeners.set(event, [...(sceneListeners.get(event) ?? []), listener]),
        off: (event: string, listener: Listener) => sceneListeners.set(event, (sceneListeners.get(event) ?? []).filter((kept) => kept !== listener))
      },
      add: {
        tileSprite: () => {
          const fake = new FakeTiles();
          tiles.push(fake);

          return fake;
        },
        rectangle: () => {
          const fake = new FakeVeil();
          veils.push(fake);

          return fake;
        },
        graphics: () => new FakeGraphics(),
        container: () => {
          const fake = new FakeContainer();
          containers.push(fake);

          return fake;
        }
      }
    } as unknown as GameScene;
  });

  afterEach(() => {
    containers.forEach((container) => container.destroy());
    ScenerySystem.setSkin(DEFAULT_SKIN);
    window.history.replaceState(null, '', '/');
  });

  describe('createBattlefield', () => {
    // VIEW-68
    it('draws the surroundings with the texture of the skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(tiles[0].texture).toBe(SURROUNDINGS_GOLD_TEXTURE_KEY);
    });

    // VIEW-68
    it('covers the whole window with the surroundings', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(tiles[0].size).toEqual([1920, 1080]);
    });

    // VIEW-68
    it('starts the tiles so that the center of the image is the center of a smaller window', () => {
      screen.width = 1000 * RENDER_SCALE;
      screen.height = 600 * RENDER_SCALE;

      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(tiles[0].tilePosition).toEqual([460, 240]);
    });

    // VIEW-68
    it('fixes the surroundings on the screen at the scale of the canvas', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(containers[0].scale).toBe(RENDER_SCALE);
    });

    // VIEW-68
    it('follows the window when it changes size', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });
      screen.width = 1000 * RENDER_SCALE;

      drawFrame();

      expect(tiles[0].size).toEqual([1000, 1080]);
    });

    // VIEW-68
    it('follows the zoom of the camera', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });
      const scaleAtStart = containers[0].scale;
      zoom = 0.5;

      drawFrame();

      expect(containers[0].scale).not.toBe(scaleAtStart);
    });

    // VIEW-68
    it('places the surroundings again when the skin changes their image', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });
      const placingsAtStart = tiles[0].sizings;

      ScenerySystem.setSkin({ ...DEFAULT_SKIN, surroundingsTexture: 'surroundings-night' });
      drawFrame();

      expect(tiles[0].sizings).toBe(placingsAtStart + 1);
    });

    // VIEW-68
    it('does not place the surroundings again on a frame where nothing changed', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });
      const placingsAtStart = tiles[0].sizings;

      drawFrame();
      drawFrame();

      expect(tiles[0].sizings).toBe(placingsAtStart);
    });

    // VIEW-68
    it('stops following the window when the surroundings are destroyed', () => {
      const parts = ScenerySystem.createBattlefield(scene, { battlefield });

      parts.surroundings.destroy();

      expect(sceneListeners.get('prerender')).toEqual([]);
    });

    // VIEW-68
    it('draws the table of the battlefield with the skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(render).toHaveBeenCalledWith(expect.anything(), battlefield, DEFAULT_SKIN);
    });

    // VIEW-45
    it('draws no darkening in the base game', () => {
      const parts = ScenerySystem.createBattlefield(scene, { battlefield });

      expect(parts.darkening).toBeUndefined();
    });

    // VIEW-45
    it('darkens the whole window in the accessible mode', () => {
      window.history.replaceState(null, '', '/?accessible=1');

      ScenerySystem.createBattlefield(scene, { battlefield });

      expect([veils[0].size, veils[0].fill[1]]).toEqual([[1920, 1080], GAME_BACKGROUND_DIM_ALPHA]);
    });

    // VIEW-68
    it('puts the surroundings and the darkening in their own layers', () => {
      window.history.replaceState(null, '', '/?accessible=1');

      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(placed.map(([layer]) => layer)).toEqual(['SURROUNDINGS', 'DARKENING']);
    });
  });

  describe('setSkin', () => {
    // FX-12
    it('draws the surroundings again with the texture of the new skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      ScenerySystem.setSkin({ ...DEFAULT_SKIN, surroundingsTexture: 'surroundings-night' });

      expect(tiles[0].texture).toBe('surroundings-night');
    });

    // FX-12
    it('draws the table again with the new skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });
      const skin = { ...DEFAULT_SKIN, name: 'Night' };

      ScenerySystem.setSkin(skin);

      expect(render).toHaveBeenLastCalledWith(expect.anything(), battlefield, skin);
    });

    // FX-12
    it('keeps as many parts as one drawing creates when the board is drawn again', () => {
      const first = ScenerySystem.createBattlefield(scene, { battlefield });
      first.surroundings.destroy();
      first.table.destroy();
      ScenerySystem.createBattlefield(scene, { battlefield });
      render.mockClear();

      ScenerySystem.setSkin({ ...DEFAULT_SKIN, name: 'Night' });

      expect(render).toHaveBeenCalledTimes(1);
    });
  });
});

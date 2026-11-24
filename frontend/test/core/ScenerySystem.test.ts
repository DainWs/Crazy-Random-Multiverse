import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import type Battlefield from '@/domain/Battlefield';
import type { GameScene } from '@/scenes/Game';
import { GAME_BACKGROUND_DIM_ALPHA, RENDER_SCALE, SURROUNDINGS_GOLD_TEXTURE_KEY } from '@/core/Constants';
import ProjectionSystem from '@/core/ProjectionSystem';
import ScenerySystem from '@/core/ScenerySystem';
import { DEFAULT_SKIN } from '@/game/battlefield/BattlefieldSkin';
import { paletteFill } from '@/game/utils/Palette';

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

/** What a table keeps of its drawing: the fills it was given since it was cleared, and how many times it was cleared. */
type TableDrawing = { fills: number[]; drawings: number };

function createFakeTable(): { graphics: object; drawing: TableDrawing } {
  const drawing: TableDrawing = { fills: [], drawings: 0 };
  const graphics: object = new Proxy({}, {
    get: (_target, method: string) => {
      if (method === 'clear') {
        return () => {
          drawing.fills = [];
          drawing.drawings += 1;
        };
      }

      if (method === 'fillStyle') {
        return (color: number) => {
          drawing.fills.push(color);
        };
      }

      return () => graphics;
    }
  });

  return { graphics, drawing };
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
  let tables: TableDrawing[];
  let placed: Array<[string, FakeContainer]>;
  let sceneListeners: Map<string, Listener[]>;
  let screen: { width: number; height: number };
  let zoom: number;
  const battlefield = {
    battlefieldType: 'table',
    getCorners: () => ProjectionSystem.createCorners2D(DEFAULT_SKIN.gridStep * 2, DEFAULT_SKIN.gridStep)
  } as unknown as Battlefield;
  const nightSkin = { ...DEFAULT_SKIN, name: 'Night', backgroundColor: 'HUD_TEXT' } as const;
  const drawFrame = () => sceneListeners.get('prerender')!.forEach((listener) => listener());

  beforeEach(() => {
    tiles = [];
    veils = [];
    containers = [];
    tables = [];
    placed = [];
    sceneListeners = new Map();
    screen = { width: 1920 * RENDER_SCALE, height: 1080 * RENDER_SCALE };
    zoom = 1;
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
        graphics: () => {
          const { graphics, drawing } = createFakeTable();
          tables.push(drawing);

          return graphics;
        },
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
    it('draws the table of the battlefield with the colors of the skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      expect(tables[0].fills).toContain(paletteFill(DEFAULT_SKIN.backgroundColor));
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
    it('draws the table again with the colors of the new skin', () => {
      ScenerySystem.createBattlefield(scene, { battlefield });

      ScenerySystem.setSkin(nightSkin);

      expect(tables[0].fills).toContain(paletteFill(nightSkin.backgroundColor));
      expect(tables[0].fills).not.toContain(paletteFill(DEFAULT_SKIN.backgroundColor));
    });

    // FX-12
    it('does not draw again the table of a board that was drawn again', () => {
      const first = ScenerySystem.createBattlefield(scene, { battlefield });
      first.surroundings.destroy();
      first.table.destroy();
      ScenerySystem.createBattlefield(scene, { battlefield });
      const drawingsBefore = tables.map((table) => table.drawings);

      ScenerySystem.setSkin(nightSkin);

      expect(tables.map((table) => table.drawings)).toEqual([drawingsBefore[0], drawingsBefore[1] + 1]);
    });
  });
});

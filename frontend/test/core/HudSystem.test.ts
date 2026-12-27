import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import * as Constants from '@/core/Constants';
import type { Corners3D } from '@/domain/Geometry';
import type { HudSkin } from '@/game/hud/HudSkin';
import HudSystem from '@/core/HudSystem';
import { DEFAULT_HUD_SKIN } from '@/game/hud/HudSkin';
import { paletteText } from '@/game/utils/Palette';

type Listener = () => void;

type TweenConfig = { targets: object; value: number; duration: number; ease: string; onUpdate?: () => void; onComplete: () => void };

/** A text that keeps what the style gives it, so the tests check what is shown and not the calls. */
class FakeText {
  public text: string;
  public background = '';
  public stroke: unknown[] = [];
  public color = '';
  public fontFamily = '';
  public fontSize = '';
  public fontStyle = '';
  public padding: unknown;
  public interactive: unknown;
  public visible = true;
  public readonly listeners = new Map<string, Listener>();

  public constructor(public x: number, public y: number, text: string, public style: Record<string, unknown>) {
    this.text = text;
  }

  public setBackgroundColor(background: string) { this.background = background; return this; }
  public setColor(color: string) { this.color = color; return this; }
  public setStroke(...stroke: unknown[]) { this.stroke = stroke; return this; }
  public setFontFamily(fontFamily: string) { this.fontFamily = fontFamily; return this; }
  public setFontSize(fontSize: string) { this.fontSize = fontSize; return this; }
  public setFontStyle(fontStyle: string) { this.fontStyle = fontStyle; return this; }
  public setVisible(visible: boolean) { this.visible = visible; return this; }
  public setPadding(padding: unknown) { this.padding = padding; return this; }
  public setInteractive(config: unknown) { this.interactive = config; return this; }
  public on(event: string, listener: Listener) { this.listeners.set(event, listener); return this; }
}

/** A graphics that only counts how many times it was drawn again. */
class FakeGraphics {
  public drawings = 0;
  public visible = true;

  public clear() { this.drawings += 1; return this; }
  public setVisible(visible: boolean) { this.visible = visible; return this; }
  public lineStyle() { return this; }
  public fillStyle() { return this; }
  public beginPath() { return this; }
  public moveTo() { return this; }
  public lineTo() { return this; }
  public closePath() { return this; }
  public fillPath() { return this; }
  public strokePath() { return this; }
}

class FakeImage {
  public visible = true;
  public displaySize: number[] = [];

  public setDisplaySize(width: number, height: number) { this.displaySize = [width, height]; return this; }
  public setVisible(visible: boolean) { this.visible = visible; return this; }
}

class FakeRectangle {
  public width = 0;
  public height = 0;
  public readonly listeners = new Map<string, Listener>();
  public fill = 0;
  public alpha = 1;
  public stroke: unknown[] | undefined;
  public visible = true;

  public setFillStyle(fill: number, alpha: number = 1) { this.fill = fill; this.alpha = alpha; return this; }
  public setOrigin() { return this; }
  public setInteractive() { return this; }
  public on(event: string, listener: Listener) { this.listeners.set(event, listener); return this; }
  public setStrokeStyle(...stroke: unknown[]) { this.stroke = stroke.length > 0 ? stroke : undefined; return this; }
  public setVisible(visible: boolean) { this.visible = visible; return this; }
}

class FakeContainer {
  private readonly listeners: Listener[] = [];

  public constructor(public children: unknown[]) {}

  public once(_event: string, listener: Listener) { this.listeners.push(listener); return this; }
  public add() { return this; }
  public destroy() { this.listeners.forEach((listener) => listener()); }
}

// FX-17
describe('HudSystem', () => {
  let scene: Phaser.Scene;
  let tweens: TweenConfig[];
  let containers: FakeContainer[];
  let images: FakeImage[];
  let graphics: FakeGraphics[];

  /** A tween that ends at once at its final value, so what it leaves is what the button shows when the change is over. */
  const endAtOnce = (config: TweenConfig) => {
    tweens.push(config);
    (config.targets as { value: number }).value = config.value;
    config.onUpdate?.();
    config.onComplete();
  };

  const layerOf = <Layer>(part: { layer: unknown }) => part.layer as Layer;

  beforeEach(() => {
    tweens = [];
    containers = [];
    images = [];
    graphics = [];
    scene = {
      add: {
        text: (x: number, y: number, text: string, style: Record<string, unknown>) => new FakeText(x, y, text, style),
        rectangle: (_x: number, _y: number, width: number, height: number) => Object.assign(new FakeRectangle(), { width, height }),
        graphics: () => {
          const drawn = new FakeGraphics();
          graphics.push(drawn);

          return drawn;
        },
        image: () => {
          const image = new FakeImage();
          images.push(image);

          return image;
        },
        container: (_x: number, _y: number, children: unknown[]) => {
          const container = new FakeContainer(children);
          containers.push(container);

          return container;
        }
      },
      events: { once: vi.fn(), off: vi.fn() },
      tweens: { add: endAtOnce, killTweensOf: vi.fn() }
    } as unknown as Phaser.Scene;
    vi.clearAllMocks();
  });

  afterEach(() => {
    containers.forEach((container) => container.destroy());
    HudSystem.show();
    HudSystem.setSkin(DEFAULT_HUD_SKIN);
  });

  describe('createText', () => {
    it('draws the text with the font, the size and the color of its level', () => {
      const text = layerOf<FakeText>(HudSystem.createText(scene, { level: 'TITLE', text: 'Victoria' }));

      expect([text.text, text.fontFamily, text.fontSize, text.fontStyle, text.color]).toEqual([
        'Victoria', Constants.UI_FONT_FAMILY, '40px', 'bold', '#ffffff'
      ]);
    });

    it('takes the size and the color a view asks for instead of those of the level', () => {
      const text = layerOf<FakeText>(HudSystem.createText(scene, { level: 'BODY', fontSize: '40px', color: 'REJECTION_TEXT' }));

      expect([text.fontSize, text.color]).toEqual(['40px', '#ff6b6b']);
    });

    it('draws the text with the color of its accent over the one of its level', () => {
      const text = layerOf<FakeText>(HudSystem.createText(scene, { level: 'LABEL', accent: 'NEXT_PLAYER' }));

      expect(text.color).toBe(HudSystem.accentColor('NEXT_PLAYER'));
    });

    it('leaves the text where Phaser creates it, for the layout to place', () => {
      const text = layerOf<FakeText>(HudSystem.createText(scene, { level: 'BODY' }));

      expect([text.x, text.y]).toEqual([0, 0]);
    });

    it('changes the color when the view gives it another accent', () => {
      const part = HudSystem.createText(scene, { level: 'BODY' });

      part.setRole({ level: 'BODY', accent: 'LOCAL_TURN' });

      expect(layerOf<FakeText>(part).color).toBe('#f1c40f');
    });
  });

  describe('a text over the board', () => {
    const createOverlay = () => layerOf<FakeText>(HudSystem.createText(scene, { level: 'OVERLAY', accent: 'ELIMINATED', text: 'Eliminado' }));

    // VIEW-11
    it('has the color of its accent', () => {
      const label = createOverlay();

      expect([label.text, label.color]).toEqual(['Eliminado', HudSystem.accentColor('ELIMINATED')]);
    });

    // VIEW-11
    it('is outlined in black as thick as 14% of its height', () => {
      const label = createOverlay();

      expect([label.stroke[0], label.stroke[1]]).toEqual([paletteText('TEXT_OUTLINE'), Constants.OVERLAY_TEXT_OUTLINE_THICKNESS]);
      expect(Constants.OVERLAY_TEXT_OUTLINE_THICKNESS).toBeCloseTo(parseFloat(Constants.TEXT_SIZE_BODY) * 0.14);
    });

    // VIEW-11
    it('is as tall as a body text', () => {
      const label = createOverlay();

      expect(label.fontSize).toBe(Constants.TEXT_SIZE_BODY);
    });

    // VIEW-11
    it('is not outlined when its level has no outline', () => {
      const text = layerOf<FakeText>(HudSystem.createText(scene, { level: 'BODY' }));

      expect(text.stroke).toEqual([]);
    });

    // VIEW-23
    it('is hidden with the rest of the HUD', () => {
      const label = createOverlay();

      HudSystem.hide();

      expect(label.visible).toBe(false);
    });
  });

  describe('createButton', () => {
    it('draws the fill of the button and its label', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'PRIMARY', text: 'Fin de turno' }));

      expect([button.text, button.background, button.interactive]).toEqual(['Fin de turno', '#1a5fa8', { useHandCursor: true }]);
    });

    // VIEW-43
    it('turns the surrender button red under the pointer', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'DESTRUCTIVE', text: 'Rendirse' }));

      button.listeners.get('pointerover')!();

      expect([button.background, button.color]).toEqual(['#c0392b', '#ffffff']);
    });

    it('changes the fill under the pointer and back when it leaves', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'NEUTRAL', text: 'No' }));

      button.listeners.get('pointerover')!();
      const underPointer = button.background;
      button.listeners.get('pointerout')!();

      expect([underPointer, button.background]).toEqual(['#46627f', '#34495e']);
    });

    // VIEW-28
    it('changes the fill under the pointer in 150 ms, slowing down at the end', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'NEUTRAL', text: 'No' }));

      button.listeners.get('pointerover')!();

      expect(tweens[0]).toMatchObject({ value: 1, duration: 150, ease: 'Power1' });
    });

    // VIEW-28
    it('goes back in 150 ms when the pointer leaves', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'NEUTRAL', text: 'No' }));
      button.listeners.get('pointerover')!();

      button.listeners.get('pointerout')!();

      expect(tweens[1]).toMatchObject({ value: 0, duration: 150, ease: 'Power1' });
    });

    // VIEW-28
    it('goes back from the fill it has reached when the pointer leaves before the change ends', () => {
      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'NEUTRAL', text: 'No' }));
      const atRest = button.background;
      let startedFrom = -1;
      scene.tweens.add = vi.fn((config: TweenConfig) => {
        const share = config.targets as { value: number };

        if (tweens.length === 0) {
          tweens.push(config);
          share.value = 0.5;
          config.onUpdate?.();
        } else {
          startedFrom = share.value;
          endAtOnce(config);
        }
      }) as never;

      button.listeners.get('pointerover')!();
      const halfWay = button.background;
      button.listeners.get('pointerout')!();

      expect([halfWay, startedFrom, button.background]).toEqual(['#3d566f', 0.5, atRest]);
    });

    // VIEW-28
    it('changes the fill under the pointer with the look of the skin it has at every step', () => {
      const button = HudSystem.createButton(scene, { role: 'DESTRUCTIVE', text: 'Rendirse' });
      scene.tweens.add = vi.fn((config: TweenConfig) => {
        (config.targets as { value: number }).value = 1;
        HudSystem.setSkin(skinWithDestructiveButton());
        config.onUpdate?.();
      }) as never;

      layerOf<FakeText>(button).listeners.get('pointerover')!();

      expect(layerOf<FakeText>(button).background).toBe('#ff9a3c');
    });

    it('takes the look of the role from the skin it is given', () => {
      HudSystem.setSkin(skinWithDestructiveButton());

      const button = layerOf<FakeText>(HudSystem.createButton(scene, { role: 'DESTRUCTIVE', text: 'Rendirse' }));

      expect(button.background).toBe('#e74c3c');
    });
  });

  describe('buttonFill', () => {
    // VIEW-38
    it('mixes the fill of the role with white', () => {
      expect([HudSystem.buttonFill('PRIMARY', 0), HudSystem.buttonFill('PRIMARY', 0.2)]).toEqual(['#1a5fa8', '#487fb9']);
    });
  });

  describe('createPanel', () => {
    it('draws the HUD panel with its fill and its border', () => {
      const panel = layerOf<FakeRectangle>(HudSystem.createPanel(scene, 'HUD'));

      expect([panel.fill, panel.alpha, panel.stroke]).toEqual([0x1b2631, 1, [2, 0x34495e]]);
    });

    it('draws the panel of the notices translucent and without a border', () => {
      const panel = layerOf<FakeRectangle>(HudSystem.createPanel(scene, 'NOTICE'));

      expect([panel.alpha, panel.stroke]).toEqual([0.95, undefined]);
    });
  });

  describe('panelBackground', () => {
    it('gives the fill of the panel as a text color', () => {
      expect(HudSystem.panelBackground('NOTICE')).toBe('#1b2631');
    });
  });

  describe('accents', () => {
    it('gives the color of each accent', () => {
      const colors = [HudSystem.accentColor('LOCAL_TURN'), HudSystem.accentColor('POSITIVE'), HudSystem.accentColor('NEGATIVE')];

      expect(colors).toEqual(['#f1c40f', '#2ecc71', '#e74c3c']);
    });

    it('dims what is disabled and leaves the rest as it is', () => {
      expect([HudSystem.accentAlpha('DISABLED'), HudSystem.accentAlpha('POSITIVE')]).toEqual([0.4, 1]);
    });
  });

  describe('single parts', () => {
    // VIEW-44
    it('gives the same turn panel on every call', () => {
      const first = HudSystem.getTurnPanel(scene);

      expect(HudSystem.getTurnPanel(scene)).toBe(first);
    });

    // VIEW-44
    it('creates the turn panel again after it is destroyed', () => {
      const first = HudSystem.getTurnPanel(scene);
      first.destroy();

      expect(HudSystem.getTurnPanel(scene)).not.toBe(first);
    });

    // VIEW-28
    it('gives the same label of a spectator on every call', () => {
      const first = HudSystem.getSpectatorLabel(scene);

      expect(HudSystem.getSpectatorLabel(scene)).toBe(first);
    });

    // VIEW-28
    it('draws the label of a spectator with its accent', () => {
      const label = layerOf<FakeText>(HudSystem.getSpectatorLabel(scene));

      expect(label.color).toBe(HudSystem.accentColor('SPECTATING'));
    });
  });

  describe('getMenuButton', () => {
    // VIEW-60
    it('gives the same menu button on every call', () => {
      const first = HudSystem.getMenuButton(scene, 38);

      expect(HudSystem.getMenuButton(scene, 38)).toBe(first);
    });

    // VIEW-60
    it('creates the menu button again after it is destroyed', () => {
      const first = HudSystem.getMenuButton(scene, 38);
      first.destroy();

      expect(HudSystem.getMenuButton(scene, 38)).not.toBe(first);
    });

    // VIEW-60
    it('draws a square of the side asked for', () => {
      const square = layerOf<FakeRectangle>(HudSystem.getMenuButton(scene, 38));

      expect([square.width, square.height]).toEqual([38, 38]);
    });

    // VIEW-60
    it('draws the gear at 60% of the side', () => {
      HudSystem.getMenuButton(scene, 50);

      expect(images[0].displaySize).toEqual([30, 30]);
    });

    // VIEW-23
    it('hides the gear with the HUD', () => {
      HudSystem.getMenuButton(scene, 38);

      HudSystem.hide();

      expect(images[0].visible).toBe(false);
    });

    // VIEW-28
    it('turns the fill to the one under the pointer', () => {
      const square = layerOf<FakeRectangle>(HudSystem.getMenuButton(scene, 38));

      square.listeners.get('pointerover')!();

      expect(square.fill).toBe(0x46627f);
    });
  });

  describe('getCardSidePanel', () => {
    // VIEW-14
    it('gives the same texts on every call', () => {
      const first = HudSystem.getCardSidePanel(scene);

      expect(HudSystem.getCardSidePanel(scene)).toBe(first);
    });

    // VIEW-14
    it('creates the texts again after they are destroyed', () => {
      const first = HudSystem.getCardSidePanel(scene);
      first.name.destroy();

      expect(HudSystem.getCardSidePanel(scene)).not.toBe(first);
    });

    // VIEW-14
    it('draws the name bold at the body level', () => {
      const name = layerOf<FakeText>(HudSystem.getCardSidePanel(scene).name);

      expect([name.fontSize, name.fontStyle]).toEqual(['24px', 'bold']);
    });

    // VIEW-59
    it('draws the line that says the card can attack at the label level', () => {
      const canAttack = layerOf<FakeText>(HudSystem.getCardSidePanel(scene).canAttack);

      expect(canAttack.fontSize).toBe('18px');
    });

    // VIEW-14
    it('draws the lines of a combatant at the label level', () => {
      const details = layerOf<FakeText>(HudSystem.getCardSidePanel(scene).details);

      expect(details.fontSize).toBe('18px');
    });
  });

  describe('createMark', () => {
    const corners = { tl: { x: 0, y: 0 }, tr: { x: 10, y: 0 }, br: { x: 10, y: 10 }, bl: { x: 0, y: 10 } } as Corners3D;

    // VIEW-58
    it('draws the mark when it is created', () => {
      HudSystem.createMark(scene, { mark: 'VALID', corners });

      expect(graphics[0].drawings).toBe(1);
    });

    // VIEW-58
    it('draws the mark again with the new skin', () => {
      HudSystem.createMark(scene, { mark: 'VALID', corners });

      HudSystem.setSkin(skinWithLocalTurn());

      expect(graphics[0].drawings).toBe(2);
    });

    // VIEW-58
    it('draws the mark again when the slot changes its kind', () => {
      const part = HudSystem.createMark(scene, { mark: 'SOURCE', corners });

      part.setRole({ mark: 'VALID', corners });

      expect(graphics[0].drawings).toBe(2);
    });

    // VIEW-23
    it('hides the marks with the HUD', () => {
      HudSystem.createMark(scene, { mark: 'TURN', corners });

      HudSystem.hide();

      expect(graphics[0].visible).toBe(false);
    });

    // VIEW-58
    it('keeps as many marks as the board has when it is drawn again', () => {
      const firstBoard = [HudSystem.createMark(scene, { mark: 'VALID', corners }), HudSystem.createMark(scene, { mark: 'READY', corners })];
      firstBoard.forEach((part) => part.destroy());
      HudSystem.createMark(scene, { mark: 'VALID', corners });
      HudSystem.createMark(scene, { mark: 'READY', corners });
      const drawingsBefore = graphics.map((drawn) => drawn.drawings);

      HudSystem.setSkin(skinWithLocalTurn());

      const redrawn = graphics.map((drawn, index) => drawn.drawings - drawingsBefore[index]);
      expect(redrawn).toEqual([0, 0, 1, 1]);
    });
  });

  describe('hide', () => {
    // VIEW-23
    it('hides the parts of the HUD', () => {
      const text = HudSystem.createText(scene, { level: 'BODY' });

      HudSystem.hide();

      expect(layerOf<FakeText>(text).visible).toBe(false);
    });

    // VIEW-23
    it('hides a part created while the HUD is hidden', () => {
      HudSystem.hide();

      const text = HudSystem.createText(scene, { level: 'BODY' });

      expect(layerOf<FakeText>(text).visible).toBe(false);
    });

    // VIEW-23
    it('leaves the parts of the result as they are', () => {
      const { title } = HudSystem.createResult(scene);

      HudSystem.hide();

      expect(layerOf<FakeText>(title).visible).toBe(true);
    });
  });

  describe('show', () => {
    // VIEW-23
    it('shows the parts of the HUD again', () => {
      const text = HudSystem.createText(scene, { level: 'BODY' });
      HudSystem.hide();

      HudSystem.show();

      expect(layerOf<FakeText>(text).visible).toBe(true);
    });
  });

  describe('setSkin', () => {
    // FX-12
    it('restyles the parts it created, keeping their roles', () => {
      const text = HudSystem.createText(scene, { level: 'BODY', accent: 'LOCAL_TURN' });

      HudSystem.setSkin(skinWithLocalTurn());

      expect(layerOf<FakeText>(text).color).toBe('#ff9a3c');
    });

    // FX-12
    it('restyles the parts of the result too', () => {
      const { title } = HudSystem.createResult(scene);
      title.setRole({ level: 'TITLE', accent: 'LOCAL_TURN' });

      HudSystem.setSkin(skinWithLocalTurn());

      expect(layerOf<FakeText>(title).color).toBe('#ff9a3c');
    });

    // FX-12
    it('does not restyle a part that was destroyed', () => {
      const text = HudSystem.createText(scene, { level: 'BODY', accent: 'LOCAL_TURN' });
      text.destroy();

      HudSystem.setSkin(skinWithLocalTurn());

      expect(layerOf<FakeText>(text).color).toBe('#f1c40f');
    });
  });
});

function skinWithDestructiveButton(): HudSkin {
  return {
    ...DEFAULT_HUD_SKIN,
    buttons: new Map([['DESTRUCTIVE', { fill: 'RESULT_DEFEAT', fillUnderPointer: 'MARK_SOURCE', border: null, text: 'HUD_TEXT' }]])
  };
}

function skinWithLocalTurn(): HudSkin {
  return {
    ...DEFAULT_HUD_SKIN,
    accents: new Map([...DEFAULT_HUD_SKIN.accents, ['LOCAL_TURN', { color: 'MARK_SOURCE', alpha: 1 }]])
  };
}

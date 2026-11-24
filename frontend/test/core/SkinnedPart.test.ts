import 'phaser';
import { beforeEach, describe, expect, it } from 'vitest';
import SkinnedPart from '@/core/SkinnedPart';

type Skin = { colors: Map<string, string> };
type Role = 'NORMAL' | 'WARNING';
type PartLayer = FakeLayer & Phaser.GameObjects.GameObject & Phaser.GameObjects.Components.ScrollFactor;

/** A text that keeps what it shows, so the tests check the result of the style and not the calls. */
class FakeLayer {
  public color = '';
  public visible = true;

  public scrollFactor = 1;

  public setVisible(visible: boolean) { this.visible = visible; return this; }
  public setScrollFactor(factor: number) { this.scrollFactor = factor; return this; }
}

class FakeContainer {
  public destroyed = false;
  private readonly listeners = new Map<string, () => void>();

  public scrollFactor = 1;

  public setScrollFactor(factor: number) { this.scrollFactor = factor; return this; }
  public once(event: string, listener: () => void) { this.listeners.set(event, listener); return this; }
  public destroy() { this.destroyed = true; this.listeners.get('destroy')?.(); }
}

function createSkin(normal: string, warning: string): Skin {
  return { colors: new Map([['NORMAL', normal], ['WARNING', warning]]) };
}

function paint(layer: FakeLayer, skin: Skin, role: Role) {
  layer.color = skin.colors.get(role)!;
}

describe('SkinnedPart', () => {
  let layer: FakeLayer;
  let container: FakeContainer;
  let skin: Skin;
  let part: SkinnedPart<Skin, PartLayer, Role>;

  beforeEach(() => {
    layer = new FakeLayer();
    container = new FakeContainer();
    const scene = { add: { container: () => container } } as unknown as Phaser.Scene;

    const fakeLayer = layer as unknown as PartLayer;
    skin = createSkin('#111111', '#aa0000');

    part = new SkinnedPart<Skin, PartLayer, Role>(scene, fakeLayer, () => skin, 'NORMAL', paint);
  });

  describe('constructor', () => {
    it('styles the layer with the role', () => {
      expect(layer.color).toBe('#111111');
    });
  });

  describe('setRole', () => {
    it('styles the layer with the new role', () => {
      part.setRole('WARNING');

      expect(layer.color).toBe('#aa0000');
    });
  });

  describe('restyle', () => {
    it('keeps the role of the part with the new skin', () => {
      part.setRole('WARNING');

      part.restyle(createSkin('#222222', '#bb0000'));

      expect(layer.color).toBe('#bb0000');
    });
  });

  describe('setScrollFactor', () => {
    it('fixes the layer on the screen with its container', () => {
      part.setScrollFactor(0);

      expect([container.scrollFactor, layer.scrollFactor]).toEqual([0, 0]);
    });
  });

  describe('hide', () => {
    it('hides the layer', () => {
      part.hide();

      expect(layer.visible).toBe(false);
    });
  });

  describe('show', () => {
    it('shows the layer again', () => {
      part.hide();

      part.show();

      expect(layer.visible).toBe(true);
    });
  });

  describe('whenDestroyed', () => {
    it('tells when the container is destroyed', () => {
      let forgotten = false;
      part.whenDestroyed(() => { forgotten = true; });

      part.destroy();

      expect(forgotten).toBe(true);
    });
  });
});

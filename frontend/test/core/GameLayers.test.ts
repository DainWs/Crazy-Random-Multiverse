import { describe, expect, it } from 'vitest';
import { createGameLayers, LAYER_NAMES } from '@/core/GameLayers';

// VIEW-68
describe('GameLayers', () => {
  it('lists the layers from the bottom of the draw order to the top', () => {
    expect(LAYER_NAMES).toEqual([
      'SURROUNDINGS',
      'DARKENING',
      'BOARD',
      'HAND',
      'DRAGGED_CARD',
      'COMBAT_TEXTS',
      'HUD',
      'SIDE_PANEL',
      'NOTICES',
      'DIALOGS',
      'RESULT'
    ]);
  });

  it('creates the layers in the order of the draw order, so each one is drawn over the one before it', () => {
    let createdCount = 0;
    const scene = { add: { layer: () => ({ position: createdCount++ }) } } as unknown as Phaser.Scene;

    const layers = createGameLayers(scene);

    const positions = LAYER_NAMES.map((name) => (layers.get(name) as unknown as { position: number }).position);
    expect(positions).toEqual(LAYER_NAMES.map((_name, index) => index));
  });

  it('gives each name its own layer', () => {
    const scene = { add: { layer: () => ({}) } } as unknown as Phaser.Scene;

    const layers = createGameLayers(scene);

    expect(new Set(layers.values()).size).toBe(LAYER_NAMES.length);
  });
});

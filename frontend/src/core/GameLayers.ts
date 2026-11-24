/** The layers of the canvas of the game, from the bottom up as they are drawn today. What is drawn over what is `VIEW-68`
 * (`docs/specs/ui/draw-order.md`); the inside of the board, from its table to its labels, is the order of its container. */
const LAYER_NAMES = [
  'SURROUNDINGS',
  'DARKENING',
  'BOARD',
  'HAND',
  'DRAGGED_CARD',
  'COMBAT_TEXTS',
  'HUD',
  'SIDE_PANEL',
  'RESULT',
  'LEAVE_BUTTON',
  'DIALOGS',
  'NOTICES'
] as const;

type LayerName = (typeof LAYER_NAMES)[number];

/** One `Layer` of Phaser for each name, created in the order above so each one is drawn over the one before it. */
function createGameLayers(scene: Phaser.Scene): Map<LayerName, Phaser.GameObjects.Layer> {
  const layers = new Map<LayerName, Phaser.GameObjects.Layer>();

  for (const name of LAYER_NAMES) {
    layers.set(name, scene.add.layer());
  }

  return layers;
}

export type { LayerName };
export { createGameLayers, LAYER_NAMES };

import Phaser from 'phaser';
import type Battlefield from '@/domain/Battlefield';
import type BattlefieldSkin from '@/game/battlefield/BattlefieldSkin';
import type { GameScene } from '@/scenes/Game';
import * as Constants from '@/core/Constants';
import SkinnedPart from '@/core/SkinnedPart';
import EffectSettings from '@/core/EffectSettings';
import { calculateScreenFixedTransform, toLogicalScreen } from '@/core/cameras/CameraCalculations';
import { DEFAULT_SKIN } from '@/game/battlefield/BattlefieldSkin';
import { dispatchBattlefieldViewStrategy } from '@/game/battlefield/BattlefieldViewStrategyDispatcher';
import SceneryLayout from '@/game/battlefield/SceneryLayout';
import { paletteFill } from '@/game/utils/Palette';

/** What a part of the battlefield is: the surroundings and the darkening have no state, the table draws a battlefield. */
type SurroundingsRole = 'SURROUNDINGS';
type DarkeningRole = 'DARKENING';
type TableRole = { battlefield: Battlefield };

type SurroundingsPart = SkinnedPart<BattlefieldSkin, Phaser.GameObjects.TileSprite, SurroundingsRole>;
type DarkeningPart = SkinnedPart<BattlefieldSkin, Phaser.GameObjects.Rectangle, DarkeningRole>;
type TablePart = SkinnedPart<BattlefieldSkin, Phaser.GameObjects.Graphics, TableRole>;

/** What one drawing of the battlefield creates, in the order they are drawn: the surroundings, the darkening when the
 * accessible mode is on, and the table. The surroundings and the darkening are fixed on the screen; the table is of the board. */
type BattlefieldParts = { surroundings: SurroundingsPart; darkening?: DarkeningPart; table: TablePart };

type BattlefieldOptions = { battlefield: Battlefield };

/** What every part shows of itself to the system. */
type KeptPart = { restyle: (skin: BattlefieldSkin) => void };

/** Creates the parts of the battlefield with the active skin, keeps them, and restyles them when the skin changes (FX-10, FX-12). */
class ScenerySystem {
  private static skin: BattlefieldSkin = DEFAULT_SKIN;
  private static readonly parts = new Set<KeptPart>();

  public static getSkin(): BattlefieldSkin {
    return this.skin;
  }

  /** Every part kept takes the style of the new skin, so no view takes part (FX-12). */
  public static setSkin(skin: BattlefieldSkin) {
    this.skin = skin;

    for (const part of this.parts) {
      part.restyle(skin);
    }
  }

  /** Draws what is around the table, the darkening of the accessible mode and the table, in the order of `VIEW-68`. */
  public static createBattlefield(scene: GameScene, options: BattlefieldOptions): BattlefieldParts {
    const surroundings = this.keep(this.newSurroundings(scene));
    const darkening = EffectSettings.accessibleModeIsOn() ? this.keep(this.newDarkening(scene)) : undefined;
    const table = this.keep(this.newTable(scene, options.battlefield));

    this.keepOnScreen(scene, surroundings, darkening);

    return { surroundings, darkening, table };
  }

  private static newSurroundings(scene: GameScene): SurroundingsPart {
    const tiles = scene.add.tileSprite(0, 0, 0, 0, this.skin.surroundingsTexture);
    tiles.setOrigin(0, 0);

    const part = new SkinnedPart<BattlefieldSkin, Phaser.GameObjects.TileSprite, SurroundingsRole>(
      scene, tiles, () => this.skin, 'SURROUNDINGS', this.styleSurroundings.bind(this)
    );
    part.setScrollFactor(0);
    part.container.setDepth(Constants.SURROUNDINGS_DEPTH);

    return part;
  }

  /** Black over the whole window with no skin, because the accessible mode does not change the base look (VIEW-45, UI-31). */
  private static newDarkening(scene: GameScene): DarkeningPart {
    const veil = scene.add.rectangle(0, 0, 0, 0);
    veil.setOrigin(0, 0);

    const part = new SkinnedPart<BattlefieldSkin, Phaser.GameObjects.Rectangle, DarkeningRole>(
      scene, veil, () => this.skin, 'DARKENING', this.styleDarkening.bind(this)
    );
    part.setScrollFactor(0);
    part.container.setDepth(Constants.DARKENING_DEPTH);

    return part;
  }

  private static newTable(scene: GameScene, battlefield: Battlefield): TablePart {
    const graphics = scene.add.graphics();
    const part = new SkinnedPart<BattlefieldSkin, Phaser.GameObjects.Graphics, TableRole>(
      scene, graphics, () => this.skin, { battlefield }, this.styleTable.bind(this)
    );
    part.container.setDepth(Constants.TABLE_DEPTH);

    return part;
  }

  private static styleSurroundings(tiles: Phaser.GameObjects.TileSprite, skin: BattlefieldSkin) {
    tiles.setTexture(skin.surroundingsTexture);
  }

  private static styleDarkening(veil: Phaser.GameObjects.Rectangle) {
    veil.setFillStyle(paletteFill('SCREEN_VEIL'), Constants.GAME_BACKGROUND_DIM_ALPHA);
  }

  private static styleTable(graphics: Phaser.GameObjects.Graphics, skin: BattlefieldSkin, role: TableRole) {
    dispatchBattlefieldViewStrategy(role.battlefield).render(graphics, role.battlefield, skin);
  }

  /** The surroundings and the darkening keep the whole window at any zoom of the camera and any size of the window (VIEW-68). */
  private static keepOnScreen(scene: GameScene, surroundings: SurroundingsPart, darkening?: DarkeningPart) {
    const place = () => {
      const screen = toLogicalScreen(scene.scale, Constants.RENDER_SCALE);
      const layout = new SceneryLayout(screen);
      const { width, height } = layout.windowSize();
      const zoom = scene.cameraSystem.getCamera().zoom;
      const { x, y, scale } = calculateScreenFixedTransform(width, height, zoom, Constants.RENDER_SCALE);
      const source = scene.textures.get(this.skin.surroundingsTexture).getSourceImage();
      const tilePosition = layout.surroundingsTilePosition({ width: source.width, height: source.height });

      for (const container of [surroundings.container, darkening?.container]) {
        container?.setPosition(x, y).setScale(scale);
      }

      surroundings.layer.setSize(width, height);
      surroundings.layer.setTilePosition(tilePosition.x, tilePosition.y);
      darkening?.layer.setSize(width, height);
    };

    place();
    scene.events.on(Phaser.Scenes.Events.PRE_RENDER, place);
    surroundings.whenDestroyed(() => scene.events.off(Phaser.Scenes.Events.PRE_RENDER, place));
  }

  /** The system keeps the part until its container is destroyed: the board is drawn again on every change, and what is not
   * forgotten would pile up. */
  private static keep<Part extends KeptPart & { whenDestroyed: (onDestroy: () => void) => void }>(part: Part): Part {
    this.parts.add(part);
    part.whenDestroyed(() => this.parts.delete(part));

    return part;
  }
}

export type { BattlefieldParts, DarkeningPart, SurroundingsPart, TablePart };
export default ScenerySystem;

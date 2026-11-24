import Phaser from 'phaser';

/** What a part draws over or under its layer: it is shown, hidden and fixed on the screen with it. */
type Decoration = Phaser.GameObjects.GameObject & Phaser.GameObjects.Components.Visible & Phaser.GameObjects.Components.ScrollFactor;

/** Gives a layer the style of a skin for the role of its part: a level of text, an accent or a kind of button. */
type StyleLayer<Skin, Layer, Role> = (layer: Layer, skin: Skin, role: Role) => void;

/** One part of the interface drawn with a skin. Its container is of the view, which places it, shows it, fades it and animates it;
 * the layer inside is only touched by the part, so showing the HUD again does not show what the view had hidden. */
class SkinnedPart<
  Skin,
  Layer extends Decoration,
  Role
> {
  public readonly container: Phaser.GameObjects.Container;
  public readonly layer: Layer;
  private readonly styleLayer: StyleLayer<Skin, Layer, Role>;
  private readonly getSkin: () => Skin;
  private readonly decorations: Decoration[] = [];
  private role: Role;

  public constructor(scene: Phaser.Scene, layer: Layer, getSkin: () => Skin, role: Role, styleLayer: StyleLayer<Skin, Layer, Role>) {
    this.layer = layer;
    this.role = role;
    this.getSkin = getSkin;
    this.styleLayer = styleLayer;
    this.container = scene.add.container(0, 0, [layer]);
    this.styleLayer(layer, getSkin(), role);
  }

  public getRole(): Role {
    return this.role;
  }

  /** The view gives a role, never a color: the part takes the look the skin has for it. */
  public setRole(role: Role) {
    this.role = role;
    this.styleLayer(this.layer, this.getSkin(), role);
  }

  /** Draws the layer again with the new skin, keeping the role it has and what the layer shows. */
  public restyle(skin: Skin) {
    this.styleLayer(this.layer, skin, this.role);
  }

  /** An object drawn over the layer, such as the icon of a button, which follows the layer when it is hidden or fixed on the screen. */
  public addDecoration(decoration: Decoration) {
    this.decorations.push(decoration);
    this.container.add(decoration);
  }

  /** Fixes the part on the screen. The scroll factor of the container does not reach its layer by itself: `updateChildren` of Phaser 4
   * only sets it on children that already have an own value, so without this the input of a button looks for it where the camera is. */
  public setScrollFactor(factor: number) {
    this.container.setScrollFactor(factor);
    this.layer.setScrollFactor(factor);

    for (const decoration of this.decorations) {
      decoration.setScrollFactor(factor);
    }
  }

  public hide() {
    this.layer.setVisible(false);

    for (const decoration of this.decorations) {
      decoration.setVisible(false);
    }
  }

  public show() {
    this.layer.setVisible(true);

    for (const decoration of this.decorations) {
      decoration.setVisible(true);
    }
  }

  /** Calls `onDestroy` when the container is destroyed, so the system that created the part forgets it. */
  public whenDestroyed(onDestroy: () => void) {
    this.container.once(Phaser.GameObjects.Events.DESTROY, onDestroy);
  }

  public destroy() {
    this.container.destroy();
  }
}

export default SkinnedPart;

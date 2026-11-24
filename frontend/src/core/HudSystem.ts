import Phaser from 'phaser';
import type { AccentRole, ButtonLook, ButtonRole, HudSkin, MarkKind, PanelRole, TextLevel } from '@/game/hud/HudSkin';
import type { Corners3D } from '@/domain/Geometry';
import type { MarkRole } from '@/game/zone/SlotMarkDrawing';
import type { PaletteColor } from '@/game/utils/Palette';
import * as Constants from '@/core/Constants';
import SkinnedPart from '@/core/SkinnedPart';
import { DEFAULT_HUD_SKIN } from '@/game/hud/HudSkin';
import { paletteFill, paletteMixed, paletteMixedFill, paletteMixedWithWhite, paletteText } from '@/game/utils/Palette';
import { playMotion } from '@/core/visual_effects/Motion';
import { drawMark } from '@/game/zone/SlotMarkDrawing';

/** What a text is: its level, and the accent that colors it when it has one. */
type TextRole = { level: TextLevel; accent?: AccentRole };

/** What a view asks for a text. `fontSize` and `color` are for the few texts that do not follow their level yet. */
type TextOptions = {
  level: TextLevel;
  accent?: AccentRole;
  text?: string;
  fontSize?: string;
  fontStyle?: string;
  color?: PaletteColor;
  hasOutline?: boolean;
};

type ButtonOptions = { role: ButtonRole; text: string };

/** Which mark of the board, over which corners of its slot: the slot gives them and can change them at any time (VIEW-58). */
type MarkOptions = { mark: MarkKind; corners: Corners3D };

type TextPart = SkinnedPart<HudSkin, Phaser.GameObjects.Text, TextRole>;
type ButtonPart = SkinnedPart<HudSkin, Phaser.GameObjects.Text, ButtonRole>;
type MenuButtonPart = SkinnedPart<HudSkin, Phaser.GameObjects.Rectangle, ButtonRole>;
type MarkPart = SkinnedPart<HudSkin, Phaser.GameObjects.Graphics, MarkRole>;
type PanelPart = SkinnedPart<HudSkin, Phaser.GameObjects.Rectangle, PanelRole>;
type FocusFramePart = SkinnedPart<HudSkin, Phaser.GameObjects.Rectangle, 'FOCUS'>;

/** What every part shows of itself to the system, whatever its layer and role. */
type KeptPart = { restyle: (skin: HudSkin) => void; hide: () => void; show: () => void };

/** The texts of the side panel of a card that exist once: its name, the line that says it can attack, and its description. */
type CardSidePanelParts = { name: TextPart; canAttack: TextPart; description: TextPart };

/** The pieces of the result: its panel and its three lines. */
type ResultParts = { panel: PanelPart; title: TextPart; winner: TextPart; countdown: TextPart };

/** Paints the fill of a button the share of the way to the one under the pointer. */
type PaintUnderPointer = (look: ButtonLook, share: number) => void;

/** What a button needs to change its fill under the pointer: the layer that hears the pointer and the role that tells its look. */
type UnderPointerPart = { layer: Phaser.GameObjects.GameObject; getRole: () => ButtonRole };

/** The share of the way from the fill to the fill under the pointer that each button has gone: 0 at rest, 1 under the pointer. */
type UnderPointer = { value: number };

/** Creates every part of the HUD with the active skin, keeps them, and restyles them when the skin changes (FX-10, FX-12). */
class HudSystem {
  private static skin: HudSkin = DEFAULT_HUD_SKIN;
  private static readonly hudParts = new Set<KeptPart>();
  private static readonly resultParts = new Set<KeptPart>();
  private static readonly underPointerShares = new WeakMap<object, UnderPointer>();
  private static hidden = false;
  private static turnPanel?: PanelPart;
  private static spectatorLabel?: TextPart;
  private static menuButton?: MenuButtonPart;
  private static cardSidePanel?: CardSidePanelParts;

  public static getSkin(): HudSkin {
    return this.skin;
  }

  /** Every part kept takes the style of the new skin, so no view takes part (FX-12). */
  public static setSkin(skin: HudSkin) {
    this.skin = skin;

    for (const part of [...this.hudParts, ...this.resultParts]) {
      part.restyle(skin);
    }
  }

  public static createText(scene: Phaser.Scene, options: TextOptions): TextPart {
    return this.keep(this.newText(scene, options), this.hudParts);
  }

  /** A panel of the skin, not placed nor sized: its place is in the layout of the view that uses it. */
  public static createPanel(scene: Phaser.Scene, role: PanelRole): PanelPart {
    return this.keep(this.newPanel(scene, role), this.hudParts);
  }

  /** A text button of the skin with its look under the pointer, not placed: the view places it and sets its click. */
  public static createButton(scene: Phaser.Scene, options: ButtonOptions): ButtonPart {
    const { role, text } = options;
    const button = scene.add.text(0, 0, text, { resolution: Constants.RENDER_SCALE });
    button.setPadding(Constants.HUD_BUTTON_PADDING);
    button.setInteractive({ useHandCursor: true });

    const part = new SkinnedPart(scene, button, () => this.skin, role, this.styleButton.bind(this));
    this.followPointer(scene, part, (look, share) => button.setBackgroundColor(paletteMixed(look.fill, look.fillUnderPointer, share)));

    return this.keep(part, this.hudParts);
  }

  /** A mark of the board over a slot (VIEW-58), drawn with the second signal that the player asked for (VIEW-39). */
  public static createMark(scene: Phaser.Scene, options: MarkOptions): MarkPart {
    const graphics = scene.add.graphics();
    const role: MarkRole = { mark: options.mark, corners: options.corners };
    const part = new SkinnedPart<HudSkin, Phaser.GameObjects.Graphics, MarkRole>(
      scene, graphics, () => this.skin, role, this.styleMark.bind(this)
    );

    return this.keep(part, this.hudParts);
  }

  /** The frame that shows which button has the keyboard focus, not placed nor sized (VIEW-42). */
  public static createFocusFrame(scene: Phaser.Scene): FocusFramePart {
    const frame = scene.add.rectangle(0, 0, 0, 0);

    return this.keep(new SkinnedPart(scene, frame, () => this.skin, 'FOCUS', this.styleFocusFrame.bind(this)), this.hudParts);
  }

  /** The panel of the round and the turn (VIEW-44), the same part on every call until it is destroyed. */
  public static getTurnPanel(scene: Phaser.Scene): PanelPart {
    this.turnPanel ??= this.forgetWhenDestroyed(this.createPanel(scene, 'HUD'), () => { this.turnPanel = undefined; });

    return this.turnPanel;
  }

  /** The menu button, a square of `side` pixels with the gear on it (VIEW-60), the same part on every call until it is destroyed. */
  public static getMenuButton(scene: Phaser.Scene, side: number): MenuButtonPart {
    this.menuButton ??= this.forgetWhenDestroyed(
      this.keep(this.newMenuButton(scene, side), this.hudParts),
      () => { this.menuButton = undefined; }
    );

    return this.menuButton;
  }

  /** The texts of the side panel of a card (VIEW-14, VIEW-59), the same ones on every call until they are destroyed. The panel
   * keeps the colors of `Palette` for its background and its shadow, which have no piece yet (section 11 of the conventions). */
  public static getCardSidePanel(scene: Phaser.Scene): CardSidePanelParts {
    if (!this.cardSidePanel) {
      const name = this.createText(scene, { level: 'BODY', fontStyle: 'bold', color: 'TOOLTIP_NAME' });
      const canAttack = this.createText(scene, { level: 'LABEL', color: 'TOOLTIP_CAN_ATTACK' });
      const description = this.createText(scene, { level: 'LABEL', color: 'TOOLTIP_DESCRIPTION' });

      this.cardSidePanel = { name, canAttack, description };
      name.whenDestroyed(() => { this.cardSidePanel = undefined; });
    }

    return this.cardSidePanel;
  }

  /** The label of a spectator (VIEW-28), the same part on every call until it is destroyed. */
  public static getSpectatorLabel(scene: Phaser.Scene): TextPart {
    this.spectatorLabel ??= this.forgetWhenDestroyed(
      this.createText(scene, { level: 'LABEL', accent: 'SPECTATING' }),
      () => { this.spectatorLabel = undefined; }
    );

    return this.spectatorLabel;
  }

  /** The label of an eliminated zone (VIEW-11): the text of its accent with a black outline, over the veils of the slots. */
  public static createEliminatedLabel(scene: Phaser.Scene, text: string): TextPart {
    return this.createText(scene, { level: 'BODY', accent: 'ELIMINATED', text, hasOutline: true });
  }

  /** The panel of the result and its lines, drawn with the same pieces but apart from the HUD: `hide` does not touch them (VIEW-23). */
  public static createResult(scene: Phaser.Scene): ResultParts {
    return {
      panel: this.keep(this.newPanel(scene, 'NOTICE'), this.resultParts),
      title: this.keep(this.newText(scene, { level: 'TITLE' }), this.resultParts),
      winner: this.keep(this.newText(scene, { level: 'BODY' }), this.resultParts),
      countdown: this.keep(this.newText(scene, { level: 'BODY' }), this.resultParts)
    };
  }

  /** The color of an accent as `#rrggbb`, read at every call so a view never keeps one. */
  public static accentColor(role: AccentRole): string {
    return paletteText(this.skin.accents.get(role)!.color);
  }

  /** The alpha of an accent: below 1 for what cannot be used. */
  public static accentAlpha(role: AccentRole): number {
    return this.skin.accents.get(role)!.alpha;
  }

  /** The fill of a button as `#rrggbb`, mixed with white by `whiteShare` (0 to 1), for what pulses over it. */
  public static buttonFill(role: ButtonRole, whiteShare: number): string {
    return paletteMixedWithWhite(this.skin.buttons.get(role)!.fill, whiteShare);
  }

  /** The fill of a panel as `#rrggbb`, for the texts that draw it as their own background. */
  public static panelBackground(role: PanelRole): string {
    return paletteText(this.skin.panels.get(role)!.fill);
  }

  /** How much of the way to the fill under the pointer a button has gone, for the pulse that waits while it is under it. */
  public static underPointerShare(button: ButtonPart | MenuButtonPart): number {
    return this.underPointerShares.get(button)?.value ?? 0;
  }

  /** Hides every part of the HUD, not those of the result, and the ones created from now on until `show` (VIEW-23). */
  public static hide() {
    this.hidden = true;

    for (const part of this.hudParts) {
      part.hide();
    }
  }

  public static show() {
    this.hidden = false;

    for (const part of this.hudParts) {
      part.show();
    }
  }

  private static newText(scene: Phaser.Scene, options: TextOptions): TextPart {
    const { level, accent, text = '', fontSize, fontStyle, color, hasOutline } = options;
    const layer = scene.add.text(0, 0, text, { resolution: Constants.RENDER_SCALE });
    const styleText = (target: Phaser.GameObjects.Text, skin: HudSkin, role: TextRole) => {
      this.styleText(target, skin, role, { fontSize, fontStyle, color, hasOutline });
    };

    const role: TextRole = { level, accent };

    return new SkinnedPart<HudSkin, Phaser.GameObjects.Text, TextRole>(scene, layer, () => this.skin, role, styleText);
  }

  private static newMenuButton(scene: Phaser.Scene, side: number): MenuButtonPart {
    const square = scene.add.rectangle(0, 0, side, side);
    square.setOrigin(1, 0);
    square.setInteractive({ useHandCursor: true });

    const part = new SkinnedPart<HudSkin, Phaser.GameObjects.Rectangle, ButtonRole>(
      scene, square, () => this.skin, 'NEUTRAL', this.styleMenuButton.bind(this)
    );
    const gear = scene.add.image(-side / 2, side / 2, Constants.GEAR_TEXTURE_KEY);
    gear.setDisplaySize(side * Constants.GEAR_SIDE_SHARE, side * Constants.GEAR_SIDE_SHARE);
    part.addDecoration(gear);
    this.followPointer(scene, part, (look, share) => square.setFillStyle(paletteMixedFill(look.fill, look.fillUnderPointer, share)));

    return part;
  }

  private static newPanel(scene: Phaser.Scene, role: PanelRole): PanelPart {
    const panel = scene.add.rectangle(0, 0, 0, 0);

    return new SkinnedPart(scene, panel, () => this.skin, role, this.stylePanel.bind(this));
  }

  private static styleText(
    text: Phaser.GameObjects.Text,
    skin: HudSkin,
    role: TextRole,
    overrides: { fontSize?: string; fontStyle?: string; color?: PaletteColor; hasOutline?: boolean }
  ) {
    const look = skin.texts.get(role.level)!;
    const color = role.accent ? skin.accents.get(role.accent)!.color : (overrides.color ?? look.color);

    text.setFontFamily(look.fontFamily);
    text.setFontSize(overrides.fontSize ?? look.fontSize);
    text.setFontStyle(overrides.fontStyle ?? look.fontStyle ?? '');
    text.setColor(paletteText(color));

    if (overrides.hasOutline) {
      text.setStroke(paletteText('TEXT_OUTLINE'), Constants.ELIMINATED_LABEL_SIZE * Constants.ELIMINATED_LABEL_OUTLINE_FRACTION);
    }
  }

  private static stylePanel(panel: Phaser.GameObjects.Rectangle, skin: HudSkin, role: PanelRole) {
    const look = skin.panels.get(role)!;
    panel.setFillStyle(paletteFill(look.fill), look.fillAlpha);

    if (look.border) {
      panel.setStrokeStyle(look.borderWidth, paletteFill(look.border));
    } else {
      panel.setStrokeStyle();
    }
  }

  private static styleButton(button: Phaser.GameObjects.Text, skin: HudSkin, role: ButtonRole) {
    const look = skin.buttons.get(role)!;
    const textLook = skin.texts.get('BODY')!;

    button.setFontFamily(textLook.fontFamily);
    button.setFontSize(textLook.fontSize);
    button.setColor(paletteText(look.text));
    button.setBackgroundColor(paletteText(look.fill));
  }

  private static styleMenuButton(square: Phaser.GameObjects.Rectangle, skin: HudSkin, role: ButtonRole) {
    square.setFillStyle(paletteFill(skin.buttons.get(role)!.fill));
  }

  private static styleMark(graphics: Phaser.GameObjects.Graphics, skin: HudSkin, role: MarkRole) {
    drawMark(graphics, skin.marks.get(role.mark)!, role);
  }

  private static styleFocusFrame(frame: Phaser.GameObjects.Rectangle, skin: HudSkin) {
    const look = skin.accents.get('FOCUS')!;
    frame.setStrokeStyle(Constants.FOCUS_FRAME_WIDTH, paletteFill(look.color), look.alpha);
  }

  private static followPointer(scene: Phaser.Scene, part: UnderPointerPart, paint: PaintUnderPointer) {
    const share: UnderPointer = { value: 0 };
    this.underPointerShares.set(part, share);

    part.layer.on('pointerover', () => this.changeUnderPointer(scene, part, share, 1, paint));
    part.layer.on('pointerout', () => this.changeUnderPointer(scene, part, share, 0, paint));
  }

  /** The background goes to the one under the pointer, or back, from the one it has reached, with the look the skin has at every step (VIEW-28). */
  private static changeUnderPointer(scene: Phaser.Scene, part: UnderPointerPart, share: UnderPointer, target: number, paint: PaintUnderPointer) {
    scene.tweens.killTweensOf(share);

    void playMotion(scene, {
      targets: share,
      to: { value: target },
      duration: 'FAST',
      curve: 'ENTER',
      kind: 'NON_ESSENTIAL',
      onUpdate: () => {
        const look: ButtonLook = this.skin.buttons.get(part.getRole())!;
        paint(look, share.value);
      }
    });
  }

  /** The system keeps the part until its container is destroyed: the board is drawn again on every change, and what is not
   * forgotten would pile up. A part created while the HUD is hidden is created hidden. */
  private static keep<Part extends KeptPart & { whenDestroyed: (onDestroy: () => void) => void }>(part: Part, kept: Set<KeptPart>): Part {
    kept.add(part);
    part.whenDestroyed(() => kept.delete(part));

    if (this.hidden && kept === this.hudParts) {
      part.hide();
    }

    return part;
  }

  private static forgetWhenDestroyed<Part extends { whenDestroyed: (onDestroy: () => void) => void }>(part: Part, forget: () => void): Part {
    part.whenDestroyed(forget);

    return part;
  }
}

export type { ButtonPart, CardSidePanelParts, FocusFramePart, MarkOptions, MarkPart, MenuButtonPart, PanelPart, ResultParts, TextOptions, TextPart, TextRole };
export default HudSystem;

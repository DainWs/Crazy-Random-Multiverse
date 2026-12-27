import Phaser from "phaser";
import applyAnimation from "@/core/visual_effects/ZoneSlotAnimation";
import { pulseWave, readyMarkAlpha } from "@/core/visual_effects/ReadyMarkPulse";
import EffectSettings from "@/core/EffectSettings";
import type { MarkPart } from "@/core/HudSystem";
import type { MarkKind } from "@/game/hud/HudSkin";
import HudSystem from "@/core/HudSystem";
import InteractiveObjectManager from "@/core/interactions/InteractiveObjectManager";
import { ZoneSlotAnimations } from "@/core/visual_effects/ZoneSlotAnimation";
import type Card from "@/domain/Card";
import type Zone from "@/domain/Zone";
import ZoneSlot from "@/domain/ZoneSlot";
import { Corners3D, OrientedBoundingBox3D, Point3D, Rotation } from "@/domain/Geometry";
import StoreSystem from "@/core/StoreSystem";
import ZoneSlotViewRenderer from "@/game/zone/ZoneSlotViewRenderer";
import zoneSlotCardHelper, { calculateCardCenter } from "@/game/zone/ZoneSlotCardHelper";
import CombatantView from "@/game/cards/CombatantView";
import { TURN_GLOW_MIN_ALPHA, TURN_GLOW_PULSE_PERIOD_MS } from "@/core/Constants";
import { playMotion, waitFor } from "@/core/visual_effects/Motion";
import { paletteFill } from "@/game/utils/Palette";

class ZoneSlotView extends Phaser.GameObjects.Container implements CombatantViewHolder {
  private backgroundGraphics: Phaser.GameObjects.Graphics;
  private ownZoneTint: MarkPart;
  private mark: Phaser.GameObjects.Image;
  private crown?: MarkPart;
  private ownZoneLines?: MarkPart;
  private marker?: MarkPart;
  private ready?: MarkPart;
  private glow?: MarkPart;
  private forbiddenIcon?: MarkPart;
  private turnFramePulses = false;
  private readyMarkIsHeld = false;
  private zoneHasTurn = false;
  private cardView: CombatantView | null;

  private previewedCardView?: CombatantView | null;
  public zone: Zone;

  public readonly zoneSlot: ZoneSlot;
  public readonly centerPoint: Point3D;
  public readonly corners: Corners3D;
  public readonly slotRotation: Rotation;

  constructor(
    scene: Phaser.Scene, 
    orientedBoundingBox: OrientedBoundingBox3D,
    zoneSlot: ZoneSlot
  ) {
    super(scene, orientedBoundingBox.x, orientedBoundingBox.y);
    this.scale = 1;
    this.centerPoint = orientedBoundingBox;
    this.corners = orientedBoundingBox.corners;
    this.slotRotation = orientedBoundingBox.rotation;

    this.cardView = null;
    this.zoneSlot = zoneSlot;

    this.initializeView();
    this.setupHitArea();

    InteractiveObjectManager.registerGameObject(this.scene, this);
  }

  private setupHitArea() {
    const polygon = new Phaser.Geom.Polygon([
      this.corners.tl.x, this.corners.tl.y,
      this.corners.tr.x, this.corners.tr.y,
      this.corners.br.x, this.corners.br.y,
      this.corners.bl.x, this.corners.bl.y
    ]);
    
    this.setInteractive(polygon, Phaser.Geom.Polygon.Contains, true);
  }

  private initializeView() {
    this.backgroundGraphics = this.scene.add.graphics();
    this.ownZoneTint = this.createMark('OWN_ZONE');
    this.mark = this.scene.add.image(0, 0, this.zoneSlot.getMaskTexture());

    ZoneSlotViewRenderer.render(this.backgroundGraphics, this.mark, this);
    this.ownZoneTint.container.setVisible(false);

    this.add([ this.backgroundGraphics, this.ownZoneTint.container, this.mark ]);
  }

  /** The marks of the board are parts of the HUD that the slot gives its corners to (VIEW-58). */
  private createMark(mark: MarkKind): MarkPart {
    return HudSystem.createMark(this.scene, { mark, corners: this.corners });
  }

  public setZone(zone: Zone) {
    this.zone = zone;
    this.restoreBackground();
  }

  /** The board drawn is the turn of the player of this zone. */
  public markZoneWithTurn() {
    this.zoneHasTurn = true;
  }

  public isInZoneWithTurn(): boolean {
    return this.zoneHasTurn;
  }

  /** The slots of the local player's zone are tinted, so their cards are told apart from the rivals' (VIEW-27). */
  public restoreBackground() {
    if (this.zone.isPlayerOwner(StoreSystem.getPlayer())) {
      this.backgroundGraphics.clear();
      this.ownZoneTint.container.setVisible(true);
      this.showOwnZoneLines();
    } else {
      this.setBackgroundColor(paletteFill('SLOT_FILL'));
    }
  }

  /** With the extra marks on, the diagonal lines tell the own zone apart without color, under the cards (VIEW-39). */
  private showOwnZoneLines() {
    if (!EffectSettings.extraMarksAreOn() || this.ownZoneLines) {
      return;
    }

    this.ownZoneLines = this.createMark('OWN_ZONE_LINES');
    this.addAt(this.ownZoneLines.container, 2);
  }

  public canReceive(card: Card): boolean {
    const player = StoreSystem.getPlayer();

    return this.zone.canPlaceCard(this.zoneSlot.position, card, player);
  }

  /** Whether the card in `source` can be moved or swapped here (BOARD-7). */
  public canReceiveFrom(source: ZoneSlotView): boolean {
    const player = StoreSystem.getPlayer();

    return this.zone.canMoveCard(source.zoneSlot, this.zoneSlot, player);
  }

  /** Whether the card here can attack the card in `target` (COMBAT-11, COMBAT-12). */
  public canAttack(target: ZoneSlotView): boolean {
    const player = StoreSystem.getPlayer();

    return this.zone.canAttackCard(this.zoneSlot, target.zone, target.zoneSlot, player);
  }

  /** Shows a card here while the server answers, without changing the game state (ARCH-2). */
  public holdCard(combatantView: CombatantView) {
    this.cardView = combatantView;
    this.add(this.cardView);
    this.keepCrownOnTop();

    zoneSlotCardHelper.applyCardTransformations(this, combatantView);
  }

  public releaseCard(): CombatantView | null {
    const heldCard = this.cardView;
    if (heldCard) {
      this.remove(heldCard);
      heldCard.clearWarp();
      this.cardView = null;
    }

    return heldCard;
  }

  /** Shows a card in place of the one here, without changing the game state, for one that dies with what it received (VIEW-36). */
  public replaceDyingCard(combatantView: CombatantView) {
    this.releaseCard()?.destroy();
    this.setReadyMarkVisible(false);
    this.holdCard(combatantView);
  }

  public setCard(combatantView: CombatantView) {
    this.zoneSlot.combatant = combatantView.combatant;
    this.cardView = combatantView;
    this.add(this.cardView);
    this.keepCrownOnTop();

    zoneSlotCardHelper.applyCardTransformations(this, combatantView);
  }

  public removeCard() {
    this.zoneSlot.combatant = null;
    if (this.cardView) {
      this.remove(this.cardView);
      this.cardView.clearWarp();
      this.cardView = null;
    }
  }

  public previewCard(view: CombatantView) {
    if (!this.previewedCardView) {
      this.previewedCardView = view;

      zoneSlotCardHelper.previewCard(this, view);
    }
  }

  public stopPreviewingCard() {
    if (this.previewedCardView) {
      this.scene.tweens.killTweensOf(this.previewedCardView);
      this.previewedCardView = null;
    }
  }

  public getCard(): CombatantView | null {
    return this.cardView;
  }

  public getCombatant(): CombatantView | null {
    return this.cardView;
  }

  /** Covers the slot with a color at once and fades it out, after `freezeMs` if the hit of a leader stops everything (VIEW-5, VIEW-7). */
  public async flash(color: number, freezeMs = 0): Promise<void> {
    const flashGraphics = this.scene.add.graphics();
    ZoneSlotViewRenderer.renderBackground(flashGraphics, this.corners, color, color);
    this.add(flashGraphics);

    await waitFor(this.scene, freezeMs, 'NON_ESSENTIAL');
    await playMotion(this.scene, {
      targets: flashGraphics,
      to: { alpha: 0 },
      duration: 'FAST',
      curve: 'LEAVE',
      kind: 'NON_ESSENTIAL'
    });

    flashGraphics.destroy();
  }

  /** Frames this slot, for the player with the turn, over its own border and under its card, with a pulse that follows the clock of the scene (VIEW-20). */
  public showTurnGlow() {
    this.glow = this.createMark('TURN');
    this.add(this.glow.container);
    this.showTurnCrown();

    this.turnFramePulses = !EffectSettings.pulsesAreStill();
    this.pulseTurnGlow();
    this.scene.events.on(Phaser.Scenes.Events.UPDATE, this.pulseTurnGlow, this);
  }

  /** With the extra marks on, a crown at the top of the leader's slot, flat and horizontal on the screen, over its card (VIEW-39). */
  private showTurnCrown() {
    if (!EffectSettings.extraMarksAreOn()) {
      return;
    }

    const world = this.getWorldTransformMatrix();
    this.crown = this.createMark('TURN_CROWN');
    this.crown.container.setPosition((this.corners.tl.x + this.corners.tr.x) / 2, (this.corners.tl.y + this.corners.tr.y) / 2);
    this.crown.container.setRotation(-world.rotation);
    this.crown.container.setScale(1 / world.scaleX);
    this.add(this.crown.container);
  }

  private keepCrownOnTop() {
    if (this.crown) {
      this.bringToTop(this.crown.container);
    }
  }

  private pulseTurnGlow = () => {
    const wave = this.turnFramePulses ? pulseWave(this.scene.time.now, TURN_GLOW_PULSE_PERIOD_MS) : 1;
    this.glow?.container.setAlpha(TURN_GLOW_MIN_ALPHA + (1 - TURN_GLOW_MIN_ALPHA) * wave);
  };

  /** Covers the slot with a dark veil, for the zone of an eliminated player (VIEW-11). */
  public showEliminatedVeil(): Phaser.GameObjects.Container {
    const veil = this.createMark('ELIMINATED');
    this.add(veil.container);

    return veil.container;
  }

  /** Frames the slot over its card, with dashes instead of a solid line for the source when the extra marks are on (UI-5, VIEW-4, VIEW-39). */
  public showMarker(mark: 'SOURCE' | 'VALID' | 'INVALID') {
    this.marker ??= this.createMark(mark);
    this.marker.setRole({ mark, corners: this.corners });

    this.add(this.marker.container);
    this.bringToTop(this.marker.container);
  }

  /** Frames an own card that can attack now with a pulse, under the frames of `showMarker` (VIEW-17). */
  public showReadyMark() {
    this.ready ??= this.createMark('READY');

    this.add(this.ready.container);
    this.bringToTop(this.ready.container);

    if (EffectSettings.pulsesAreStill()) {
      return;
    }

    this.pulseReadyMark();
    this.scene.events.off(Phaser.Scenes.Events.UPDATE, this.pulseReadyMark, this);
    this.scene.events.on(Phaser.Scenes.Events.UPDATE, this.pulseReadyMark, this);
  }

  private pulseReadyMark = () => {
    const steady = this.readyMarkIsHeld || EffectSettings.pulsesAreStill();
    this.ready?.container.setAlpha(steady ? 1 : readyMarkAlpha(this.scene.time.now));
  };

  /** Whether the frame of a card that can attack is drawn (VIEW-17). */
  public hasReadyMark(): boolean {
    return this.ready?.container.visible === true;
  }

  /** Whether the card here can attack on the turn of the board shown, also while its frame is hidden (VIEW-17, VIEW-59). */
  public holdsCardThatCanAttack(): boolean {
    return this.ready !== undefined;
  }

  /** While the pointer is over the card, its frame stops pulsing and is fully opaque; when it leaves, the pulse goes on from the clock (VIEW-37). */
  public holdReadyMark(held: boolean) {
    this.readyMarkIsHeld = held;
    this.pulseReadyMark();
  }

  /** Shows or hides the frame of a card that can attack, while the card is lifted as the attacker (VIEW-4). */
  public setReadyMarkVisible(visible: boolean) {
    this.ready?.container.setVisible(visible);
  }

  /** The crossed circle in the middle of the card, over its frame, flat and horizontal on the screen like the crown (VIEW-4). */
  public showForbiddenIcon() {
    const world = this.getWorldTransformMatrix();
    const center = calculateCardCenter(this.corners);

    this.forbiddenIcon ??= this.createMark('FORBIDDEN_ICON');
    this.forbiddenIcon.container.setPosition(center.x, center.y);
    this.forbiddenIcon.container.setRotation(-world.rotation);
    this.forbiddenIcon.container.setScale(1 / world.scaleX);
    this.add(this.forbiddenIcon.container);
    this.bringToTop(this.forbiddenIcon.container);
  }

  public hideMarker() {
    this.marker?.destroy();
    this.marker = undefined;
    this.forbiddenIcon?.destroy();
    this.forbiddenIcon = undefined;
  }

  /** A color given to the background replaces the tint of the own zone until `restoreBackground` (VIEW-27). */
  public setBackgroundColor(color: number, borderColor?: number, alpha?: number): void {
    this.ownZoneTint.container.setVisible(false);
    ZoneSlotViewRenderer.renderBackground(this.backgroundGraphics, this.corners, color, borderColor, alpha);
  }

  public applyAnimation(animation: ZoneSlotAnimations) {
    applyAnimation(this, animation);
  }

  public canBeClicked(): boolean {
    return false;
  }

  protected preDestroy(): void {
    super.preDestroy();
    this.scene.events.off(Phaser.Scenes.Events.UPDATE, this.pulseReadyMark, this);
    this.scene.events.off(Phaser.Scenes.Events.UPDATE, this.pulseTurnGlow, this);
    InteractiveObjectManager.unregisterGameObject(this.scene, this);

    if (this.cardView) {
      this.cardView.destroy();
      this.cardView = null;
    }
  }

  public get combatant(): CombatantView | null {
    return this.cardView;
  }
}

export default ZoneSlotView;
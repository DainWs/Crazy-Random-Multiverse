import type { KeyAnswer } from "@/core/KeyboardSystem";
import type { GameScene } from "@/scenes/Game";
import type CardView from "@/game/cards/CardView";
import { dispatchAction } from "@/core/interactions/CardInteractionDispatcher";
import { getTopGameObjectAtCursor } from "@/core/interactions/InteractiveObjectManager";
import EffectSettings from "@/core/EffectSettings";
import KeyboardSystem from "@/core/KeyboardSystem";
import CardAnimator from "@/core/visual_effects/CardAnimator";
import CombatantView from "@/game/cards/CombatantView";
import EquipmentView from "@/game/cards/EquipmentView";
import HandView from "@/game/hand/HandView";
import ZoneSlotView from "@/game/zone/ZoneSlotView";

type SourceGameObject = HandView | ZoneSlotView;
type TargetGameObject = ZoneSlotView | CardView;

class CardDragAndDropManager {
  private successfullyDropped: boolean | undefined;
  private sourceGameObject: SourceGameObject | undefined;
  private sourceGameObjectIndex: number | undefined;
  private targetGameObject: TargetGameObject | undefined;
  private equipmentTarget: ZoneSlotView | undefined;
  private cancelled = false;

  // On grab card

  public onGrabCard(scene: GameScene, card: CardView) {
    if (!card.canBeClicked()) return false;
    scene.tweens.killTweensOf(card);

    this.cancelled = false;
    KeyboardSystem.pushLayer("DRAG", { onKey: (event) => this.onDragKey(event, scene, card), blocking: false });

    scene.input.manager.canvas.style.cursor = "grabbing";
    CardAnimator.playAnimation(scene, card, 'startDrag');

    this.successfullyDropped = false;

    this.setSource(getSourceGameObjectAtCursor(scene));
    this.targetGameObject = undefined;

    if (this.sourceGameObject) {
      this.sourceGameObjectIndex = this.sourceGameObject.getIndex(card);
      this.sourceGameObject.remove(card);
      scene.getLayer('DRAGGED_CARD').add(card);
    }

    if (this.sourceGameObject instanceof HandView) {
      this.sourceGameObject.hideCards();
      this.sourceGameObject.disableCardListeners();
    }
    return true;
  }

  private setSource(source: SourceGameObject | undefined) {
    if (this.sourceGameObject instanceof ZoneSlotView) {
      this.sourceGameObject?.applyAnimation('unhighlight');
    }

    this.sourceGameObject = source;

    if (this.sourceGameObject instanceof ZoneSlotView) {
      this.sourceGameObject?.applyAnimation('highlight_as_source');
    }
  }

  // Drag enter

  public onDragEnter(_: GameScene, cardView: CardView, targetGameObject: TargetGameObject) {
    if (!targetGameObject || this.cancelled) return false;
    if (targetGameObject === this.sourceGameObject) return false;

    if (cardView instanceof CombatantView && targetGameObject instanceof ZoneSlotView) {
      this.onZoneSlotDragEnter(cardView, targetGameObject);
    }

    if (cardView instanceof EquipmentView && targetGameObject instanceof ZoneSlotView) {
      this.onEquipmentDragEnter(cardView, targetGameObject);
    }
  }

  private onZoneSlotDragEnter(cardView: CombatantView, targetGameObject: ZoneSlotView) {
    if (this.canDropOn(cardView, targetGameObject)) {
      this.targetGameObject = targetGameObject;
      targetGameObject.previewCard(cardView);
      targetGameObject.applyAnimation('highlight_as_target');
    }
  }

  private onEquipmentDragEnter(equipmentView: EquipmentView, targetGameObject: ZoneSlotView) {
    const canEquip = targetGameObject.canReceive(equipmentView.card);
    if (canEquip) {
      this.equipmentTarget = targetGameObject;
      targetGameObject.applyAnimation('highlight_as_target');
    }
  }

  private canDropOn(cardView: CombatantView, targetGameObject: ZoneSlotView): boolean {
    if (this.sourceGameObject instanceof ZoneSlotView) {
      return targetGameObject.canReceiveFrom(this.sourceGameObject);
    }

    const card = cardView.card;
    return targetGameObject.canReceive(card);
  }

  // Drag leave

  public onDragLeave(_1: GameScene, cardView: CardView, targetGameObject: TargetGameObject) {
    // The mark of the source slot stays while the card is dragged only in the accessible mode (VIEW-32)
    if (this.cancelled || (EffectSettings.accessibleModeIsOn() && targetGameObject === this.sourceGameObject)) return;

    if (cardView instanceof CombatantView && targetGameObject instanceof ZoneSlotView) {
      this.onZoneSlotDragLeave(cardView, targetGameObject);
    }

    if (cardView instanceof EquipmentView && targetGameObject instanceof ZoneSlotView) {
      this.equipmentTarget = undefined;
      targetGameObject.applyAnimation('unhighlight');
    }
  }

  private onZoneSlotDragLeave(_: CombatantView, targetGameObject: ZoneSlotView) {
    if (this.targetGameObject === targetGameObject) {
      this.targetGameObject = undefined;
      targetGameObject.stopPreviewingCard();
    }

    targetGameObject?.applyAnimation('unhighlight');
  }

  // On drag

  public onDragCard(scene: GameScene, draggedCardView: CardView, _dragX: number, _dragY: number) {
    if (this.targetGameObject || this.cancelled) return;
    scene.tweens.killTweensOf(draggedCardView);
    draggedCardView.setScale(0.7);
    draggedCardView.setAngle(0);

    const activePointer = scene.input.activePointer;
    draggedCardView.setPosition(activePointer.worldX, activePointer.worldY);
  }

  // On drop

  public onDropCard(scene: GameScene, droppedCard: CardView, targetGameObject: TargetGameObject | undefined) {
    if (this.cancelled) return false;

    if (!targetGameObject) {
      targetGameObject = getTopGameObjectAtCursor(scene, "ZoneSlotView") as TargetGameObject;
    }

    if (targetGameObject instanceof ZoneSlotView) {
      this.successfullyDropped = dispatchAction(scene, droppedCard, this.sourceGameObject, targetGameObject);
      targetGameObject.applyAnimation('unhighlight');
    }

    return this.successfullyDropped;
  }

  // On drag end

  public onDragEnd(scene: GameScene, card: CardView) {
    if (!this.cancelled) {
      this.finishDrag(scene, card);
    }
  }

  // Escape cancels the drag as a drop where nothing is allowed, and the release of the button that follows does nothing (VIEW-32)

  private onDragKey(event: KeyboardEvent, scene: GameScene, card: CardView): KeyAnswer {
    const isCancel = KeyboardSystem.matches(event, 'ESCAPE');
    if (isCancel) {
      this.cancelDrag(scene, card);
    }

    return isCancel ? 'USED_AND_PASSED' : 'NOT_USED';
  }

  private cancelDrag(scene: GameScene, card: CardView) {
    this.successfullyDropped = false;
    if (this.targetGameObject instanceof ZoneSlotView) {
      this.targetGameObject.stopPreviewingCard();
      this.targetGameObject.applyAnimation('unhighlight');
    }
    this.equipmentTarget?.applyAnimation('unhighlight');
    this.finishDrag(scene, card);
    this.cancelled = true;
  }

  private finishDrag(scene: GameScene, card: CardView) {
    KeyboardSystem.removeLayer("DRAG");
    this.equipmentTarget = undefined;
    scene.input.manager.canvas.style.cursor = "grab";

    if (this.sourceGameObject && !this.successfullyDropped) {
      this.sourceGameObject.addAt(card, this.sourceGameObjectIndex!);
    }

    CardAnimator.playAnimation(scene, card, 'endDrag');
    card.reset();

    if (this.sourceGameObject instanceof ZoneSlotView) {
      this.sourceGameObject?.applyAnimation('unhighlight');
    }

    if (this.sourceGameObject instanceof HandView) {
      this.sourceGameObject.showCards();
      this.sourceGameObject.enableCardListeners();
    }

    this.sourceGameObject = undefined;
    this.sourceGameObjectIndex = undefined;
    this.targetGameObject = undefined;
  }
}

function getSourceGameObjectAtCursor(scene: GameScene): SourceGameObject | undefined {
  return getTopGameObjectAtCursor(scene, "HandView", "ZoneSlotView") as SourceGameObject | undefined;
}

const dragAndDrop = new CardDragAndDropManager();

export type { SourceGameObject, TargetGameObject };
export default dragAndDrop;
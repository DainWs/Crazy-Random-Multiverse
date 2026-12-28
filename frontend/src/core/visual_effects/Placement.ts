import type { CombatantCard } from '@/domain/Card';
import type { EquippedSlot, Placement, SlotRef } from '@/domain/Placement';
import type { StatisticType } from '@/domain/Statistics';
import type ZoneSlotView from '@/game/zone/ZoneSlotView';
import type { GameScene } from '@/scenes/Game';
import type { FloatingText } from '@/core/visual_effects/FloatingTexts';
import type { StatisticChange } from '@/core/visual_effects/StatisticCount';
import { valueText } from '@/domain/Statistics';
import CardClickHandler from '@/core/interactions/CardClickHandler';
import { playDeath } from '@/core/visual_effects/Death';
import { showFloatingTexts } from '@/core/visual_effects/FloatingTexts';
import { playMotion } from '@/core/visual_effects/Motion';
import { countStatistic } from '@/core/visual_effects/StatisticCount';
import * as Constants from '@/core/Constants';
import CombatantView from '@/game/cards/CombatantView';
import EquipmentView from '@/game/cards/EquipmentView';

/** The order the floating texts of the statistics are stacked in, from the bottom up: damage, armor and health (VIEW-36). */
const STATISTIC_ORDER: StatisticType[] = ['Damage', 'Armor', 'Health'];

const MINUS_SIGN = '−';

/** The statistics the equipment changed, with the value the card showed before and the one it shows now, in the order of the texts (VIEW-36). */
function statisticChanges(before: CombatantCard | undefined, after: CombatantCard): StatisticChange[] {
  const changes: StatisticChange[] = [];

  for (const type of STATISTIC_ORDER) {
    const from = before?.getStatistic(type)?.value ?? 0;
    const to = after.getStatistic(type)?.value ?? 0;

    if (from !== to) {
      changes.push({ type, from, to });
    }
  }

  return changes;
}

/** "+N" in green with the icon of the value, or "−N" in red when it went down (VIEW-36). */
function toFloatingText(change: StatisticChange, combatant: CombatantCard): FloatingText {
  return textOfDifference(change.to - change.from, iconOf(change.type, combatant));
}

function textOfDifference(difference: number, icon: FloatingText['icon']): FloatingText {
  const text = difference > 0 ? `+${valueText(difference)}` : `${MINUS_SIGN}${valueText(-difference)}`;

  return { text, icon, color: difference > 0 ? 'TOOLTIP_POSITIVE' : 'TOOLTIP_NEGATIVE' };
}

/** What an equipment changed, from the bottom up: the attacks per turn and then each statistic (VIEW-36). */
function equipmentTexts(before: CombatantCard | undefined, after: CombatantCard): FloatingText[] {
  const texts = statisticChanges(before, after).map((change) => toFloatingText(change, after));
  const attacksDifference = before ? after.attacksPerTurn - before.attacksPerTurn : 0;
  if (attacksDifference !== 0) {
    texts.unshift(textOfDifference(attacksDifference, 'CROSSED_SWORDS'));
  }

  return texts;
}

function iconOf(type: StatisticType, combatant: CombatantCard): FloatingText['icon'] {
  if (type === 'Damage') {
    return 'SWORD';
  }

  if (type === 'Health') {
    return 'HEART';
  }

  return combatant.getStatistic('Armor')?.valueType === 'MAGIC' ? 'MAGIC_SHIELD' : 'SHIELD';
}

/**
 * The cards an event put in their slots settle, and the one that received equipment plays its equipment too. `equippedBefore` is that
 * combatant as the board showed it before the event (VIEW-35, VIEW-36).
 */
async function playPlacement(scene: GameScene, placement: Placement, equippedBefore: CombatantCard | undefined): Promise<void> {
  const animations = placement.settled.map((ref) => settle(scene, findSlot(scene, ref)?.getCombatant()));

  if (placement.equipped) {
    animations.push(playEquip(scene, placement.equipped, equippedBefore));
  }

  await Promise.all(animations);
}

function findSlot(scene: GameScene, ref: SlotRef): ZoneSlotView | undefined {
  const zoneView = scene.zones.find((zone) => zone.zone.owner.code === ref.player);

  return zoneView?.getSlotAt(ref.position);
}

/** The card appears at once at 106% of its size, growing from its center, and settles at exactly its size in 250 ms, slowing down at the end (VIEW-35). */
function settle(scene: GameScene, view: CombatantView | null | undefined): Promise<void> {
  if (!view) {
    return Promise.resolve();
  }

  const rest = view.getOriginalScale();
  const scaleX = rest.scaleX;
  const scaleY = rest.scaleY ?? rest.scaleX;
  view.setScale(scaleX * Constants.SETTLE_START_SCALE, scaleY * Constants.SETTLE_START_SCALE);

  return playMotion(scene, { targets: view, to: { scaleX, scaleY }, duration: 'MEDIUM', curve: 'ENTER', kind: 'ESSENTIAL' });
}

/**
 * At the same time: the settle, the piece sliding out and back, the values counting and the floating texts. A card that dies with its
 * piece plays its death after them (VIEW-36).
 */
async function playEquip(scene: GameScene, { slot: ref, deadlyPiece }: EquippedSlot, before: CombatantCard | undefined): Promise<void> {
  const slot = findSlot(scene, ref);
  if (slot && before && deadlyPiece) {
    showDyingCard(scene, slot, before.equippedWith(deadlyPiece) as CombatantCard);
  }

  const view = slot?.getCombatant();
  if (!slot || !view) {
    return;
  }

  const changes = statisticChanges(before, view.combatant);
  const texts = equipmentTexts(before, view.combatant);
  const animations = [settle(scene, view), view.showLatestPiece(scene, Constants.EQUIPMENT_SHOWN_MS)];
  animations.push(...changes.map((change) => countStatistic(scene, view, change)));
  if (texts.length > 0) {
    animations.push(showFloatingTexts(scene, slot, texts));
  }

  await Promise.all(animations);
  if (deadlyPiece) {
    await playDeath(scene, view);
  }
}

/** No board of the server has the card with the piece that kills it, so it is drawn here, and it takes no pointer. */
function showDyingCard(scene: GameScene, slot: ZoneSlotView, card: CombatantCard) {
  const view = new CombatantView(scene, card);
  view.stackEquipment(card.equipment.map((piece) => new EquipmentView(scene, piece)));

  CardClickHandler.cancelTargeting();
  slot.replaceDyingCard(view);
}

export { equipmentTexts, playPlacement, statisticChanges, toFloatingText };

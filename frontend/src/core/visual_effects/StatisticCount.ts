import type { StatisticType } from '@/domain/Statistics';
import type { CardStatisticView } from '@/game/cards/components/CardStatisticView';
import type CombatantView from '@/game/cards/CombatantView';
import type { GameScene } from '@/scenes/Game';
import { withValue } from '@/domain/Statistics';
import { playMotion } from '@/core/visual_effects/Motion';

type Count = { from: number; to: number };

/** What a statistic of a combatant was and is, after an attack or a piece of equipment (VIEW-6, VIEW-36). */
type StatisticChange = Count & { type: StatisticType };

/**
 * What the card shows when the count is at `value`: a whole number strictly between the two ends, or the exact end it is nearer
 * to (VIEW-6).
 */
function shownCount(value: number, { from, to }: Count): number {
  if (value === from || value === to) {
    return value;
  }

  const whole = Math.round(value);
  if (whole > Math.min(from, to) && whole < Math.max(from, to)) {
    return whole;
  }

  return Math.abs(value - from) < Math.abs(value - to) ? from : to;
}

/**
 * A statistic of the card counts from `from` to `to` in 400 ms, slowing down at the end, showing each whole number between them
 * and ending exactly at `to`. A damage or an armor that ends at 0 is seen until then, also on a card that is drawn without it.
 * The board drawn next already has the new value (VIEW-6, VIEW-36).
 */
async function countStatistic(scene: GameScene, view: CombatantView, { type, from, to }: StatisticChange): Promise<void> {
  const statisticView = view.getByName(type) as CardStatisticView | null;
  const statistic = view.combatant.getStatistic(type);
  if (!statisticView || !statistic || from === to) {
    return;
  }

  const equipmentValue = view.combatant.getEquipmentValue(type);
  const counter = { value: from };
  const showCounter = () => {
    const shown = withValue(statistic, shownCount(counter.value, { from, to }));
    statisticView.update(shown, equipmentValue);
  };
  statisticView.setVisible(true);
  showCounter();

  await playMotion(scene, {
    targets: counter,
    to: { value: to },
    duration: 'SLOW',
    curve: 'ENTER',
    kind: 'ESSENTIAL',
    onUpdate: showCounter
  });
  statisticView.hideWithoutValue();
}

export type { StatisticChange };
export { countStatistic, shownCount };

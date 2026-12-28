import type Card from '@/domain/Card';
import { valueText } from '@/domain/Statistics';
import { getText } from '@/core/Texts';

/** Whether the board being shown is the turn of the player of the zone of the card. */
type CardTurn = 'ITS_TURN' | 'NOT_ITS_TURN';

/**
 * What the side panel says of a combatant that its card does not show: the maximum of its health and its attacks per turn
 * (VIEW-14).
 */
function combatantDetailLines(card: Card, turn: CardTurn): string[] {
  const lines: string[] = [];

  if (card.isCombatant() && card.health) {
    const maxHealth = card.health.maxValue ?? card.health.value;
    lines.push(`${getText('ui.card.health')}: ${shareText(card.health.value, maxHealth)}`);
  }

  if (card.isCombatant() && !card.hasOneAttack()) {
    lines.push(`${getText('ui.card.attacks_per_turn')}: ${card.attacksPerTurn}`);
  }

  if (card.hasSeveralAttacks() && turn === 'ITS_TURN') {
    lines.push(`${getText('ui.card.attacks_this_turn')}: ${shareText(card.attacksLeft, card.attacksPerTurn)}`);
  }

  return lines;
}

function shareText(left: number, total: number): string {
  return `${valueText(left)} ${getText('ui.card.of')} ${valueText(total)}`;
}

export type { CardTurn };
export { combatantDetailLines };

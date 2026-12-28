import { describe, expect, it } from 'vitest';
import type { CardDto } from '@/api/dtos/CardDto';
import { toCard } from '@/api/dtos/CardDto';
import { combatantDetailLines } from '@/game/cards/CombatantDetailLines';

const createWarrior = (overrides: Partial<CardDto> = {}) => toCard({
  catalogCode: { code: '1', type: 'WARRIOR' },
  texts: { name: 'warrior' },
  type: 'WARRIOR',
  health: 12.75,
  maxHealth: 20.5,
  ...overrides
});

// VIEW-14
describe('combatantDetailLines', () => {
  it('says the current and the maximum health', () => {
    expect(combatantDetailLines(createWarrior(), 'ITS_TURN')).toEqual(['Vida: 12,75 de 20,5']);
  });

  // CARD-9
  it('says 0 for a card without health', () => {
    expect(combatantDetailLines(createWarrior({ health: 0, maxHealth: 0 }), 'ITS_TURN')).toEqual(['Vida: 0 de 0']);
  });

  it('adds the attacks per turn of a card with several', () => {
    const lines = combatantDetailLines(createWarrior({ attacks: 5, attacksLeft: 5 }), 'NOT_ITS_TURN');

    expect(lines).toEqual(['Vida: 12,75 de 20,5', 'Ataques por turno: 5']);
  });

  it('adds the attacks left on the turn of its player', () => {
    const lines = combatantDetailLines(createWarrior({ attacks: 5, attacksLeft: 2 }), 'ITS_TURN');

    expect(lines).toEqual(['Vida: 12,75 de 20,5', 'Ataques por turno: 5', 'Ataques en este turno: 2 de 5']);
  });

  // EQUIP-9
  it('says that a card has no attacks per turn, without the ones left', () => {
    const lines = combatantDetailLines(createWarrior({ attacks: 0, attacksLeft: 0 }), 'ITS_TURN');

    expect(lines).toEqual(['Vida: 12,75 de 20,5', 'Ataques por turno: 0']);
  });

  it('says nothing for a piece of equipment', () => {
    const piece = toCard({ catalogCode: { code: '1', type: 'EQUIPMENT' }, texts: { name: 'piece' }, type: 'EQUIPMENT', damage: 1, health: -5 });

    expect(combatantDetailLines(piece, 'NOT_ITS_TURN')).toEqual([]);
  });
});

import { describe, expect, it } from 'vitest';
import type { EquipmentCard } from '@/domain/Card';
import { toCard, type CardDto } from '@/api/dtos/CardDto';

const createWarriorDto = (overrides: Partial<CardDto> = {}): CardDto => ({
  catalogCode: { code: '2', type: 'WARRIOR' },
  name: 'card.warrior.2.name',
  description: 'card.warrior.2.description',
  type: 'WARRIOR',
  rarity: 'UNCOMMON',
  damage: 20,
  damageType: 'PHYSICAL',
  health: 10,
  maxHealth: 10,
  ...overrides
});

const createEquipmentDto = (overrides: Partial<CardDto> = {}): CardDto => ({
  catalogCode: { code: '0', type: 'EQUIPMENT' },
  name: 'card.equipment.0.name',
  description: 'card.equipment.0.description',
  type: 'EQUIPMENT',
  damage: 15,
  damageType: 'PHYSICAL',
  ...overrides
});

describe('Card', () => {
  describe('getEquipmentValue', () => {
    // CON-8
    it('returns undefined for a statistic the equipment does not send', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto()] }));

      expect(card.getEquipmentValue('Health')).toBeUndefined();
    });

    it('returns the value the equipment adds', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto()] }));

      expect(card.getEquipmentValue('Damage')).toBe(15);
    });

    it('returns undefined for a card without equipment', () => {
      const card = toCard(createWarriorDto());

      expect(card.getEquipmentValue('Damage')).toBeUndefined();
    });

    // EQUIP-4
    it('returns the total the pieces add', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto(), createEquipmentDto()] }));

      expect(card.getEquipmentValue('Damage')).toBe(30);
    });

    // CARD-8
    it('returns an exact total with decimals', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto({ damage: 0.1 }), createEquipmentDto({ damage: 0.2 })] }));

      expect(card.getEquipmentValue('Damage')).toBe(0.3);
    });
  });

  // BOARD-9
  describe('hasSeveralAttacks', () => {
    it.each([
      { attacks: 1, expected: false },
      { attacks: 2, expected: true }
    ])('returns $expected with $attacks per turn', ({ attacks, expected }) => {
      expect(toCard(createWarriorDto({ attacks })).hasSeveralAttacks()).toBe(expected);
    });
  });

  // BOARD-9, EQUIP-9
  describe('hasOneAttack', () => {
    it.each([
      { attacks: 0, expected: false },
      { attacks: 1, expected: true },
      { attacks: 2, expected: false }
    ])('returns $expected with $attacks per turn', ({ attacks, expected }) => {
      expect(toCard(createWarriorDto({ attacks })).hasOneAttack()).toBe(expected);
    });
  });

  // VIEW-36, EQUIP-5
  describe('equippedWith', () => {
    const equip = (piece: Partial<CardDto>) => {
      const card = toCard(createWarriorDto({ damage: 4, armor: 2, armorType: 'PHYSICAL', health: 5, attacks: 3, attacksLeft: 2 }));
      const pieceCard = toCard(createEquipmentDto(piece)) as EquipmentCard;

      return card.equippedWith(pieceCard);
    };

    it('adds what the piece adds and subtracts', () => {
      const equipped = equip({ damage: 5, armor: -1, health: -5 });

      expect([equipped.damage?.value, equipped.armor?.value, equipped.health?.value]).toEqual([9, 1, 0]);
    });

    it('keeps the values the piece does not change', () => {
      const equipped = equip({ damage: 0, health: -5 });

      expect([equipped.damage?.value, equipped.armor?.value]).toEqual([4, 2]);
    });

    it('adds an armor to a card without armor, of the type of the card', () => {
      const card = toCard(createWarriorDto({ armor: 0, armorType: 'MAGIC' }));

      const equipped = card.equippedWith(toCard(createEquipmentDto({ armor: 3 })) as EquipmentCard);

      expect(equipped.armor).toMatchObject({ value: 3, valueType: 'MAGIC' });
    });

    it('holds the piece after the ones it had', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto({ name: 'sword' })] }));

      const equipped = card.equippedWith(toCard(createEquipmentDto({ name: 'poison' })) as EquipmentCard);

      expect(equipped.equipment.map((piece) => piece.name)).toEqual(['sword', 'poison']);
    });

    it('keeps the attacks of the card', () => {
      const equipped = equip({});

      expect([equipped.attacksPerTurn, equipped.attacksLeft]).toEqual([3, 2]);
    });

    it('leaves the card as it was', () => {
      const card = toCard(createWarriorDto({ health: 5 }));

      card.equippedWith(toCard(createEquipmentDto({ health: -5 })) as EquipmentCard);

      expect([card.health?.value, card.equipment.length]).toEqual([5, 0]);
    });
  });

  describe('equipment', () => {
    // EQUIP-4
    it('holds every piece the server sends', () => {
      const card = toCard(createWarriorDto({ equipment: [createEquipmentDto(), createEquipmentDto()] }));

      expect(card.equipment).toHaveLength(2);
    });

    it('is empty for a card without equipment', () => {
      expect(toCard(createWarriorDto()).equipment).toEqual([]);
    });
  });
});

import { describe, expect, it } from 'vitest';
import { Armor, Bonus, Damage, Health, healthShare, valueAfterBonus, valueAfterDamage, valueText, withValue } from '@/domain/Statistics';

describe('Statistics', () => {
  describe('Bonus', () => {
    // EQUIP-1, CON-34
    it('has no type of its own', () => {
      const statistic = Bonus('Damage', 15);

      expect(statistic.valueType).toBeUndefined();
    });

    it('throws when asked for an icon', () => {
      expect(() => Bonus('Armor', 5).icon()).toThrow('A Armor bonus of a piece of equipment has no icon');
    });
  });

  // CARD-8
  describe('valueText', () => {
    it.each([
      { value: 0.8, expected: '0,8' },
      { value: 12.75, expected: '12,75' },
      { value: 3.5, expected: '3,5' },
      { value: 10, expected: '10' },
      { value: 0, expected: '0' },
      { value: -0.5, expected: '-0,5' },
      { value: 0.1 + 0.2, expected: '0,3' }
    ])('writes $value as $expected', ({ value, expected }) => {
      expect(valueText(value)).toBe(expected);
    });
  });

  // VIEW-73
  describe('Health', () => {
    it('writes only the current health', () => {
      expect(Health(12.75, 20.5).text()).toBe('12,75');
    });
  });

  // VIEW-73, VIEW-50
  describe('healthShare', () => {
    it.each([
      { value: 10, maxValue: 10, expected: 1 },
      { value: 5, maxValue: 10, expected: 0.5 },
      { value: 0, maxValue: 10, expected: 0 },
      { value: 0, maxValue: 0, expected: 0 }
    ])('returns $expected for $value of $maxValue', ({ value, maxValue, expected }) => {
      expect(healthShare(Health(value, maxValue))).toBe(expected);
    });
  });

  describe('withValue', () => {
    it('keeps the maximum of a health', () => {
      const statistic = withValue(Health(10, 15), 7);

      expect(statistic).toMatchObject({ value: 7, maxValue: 15 });
    });

    it('keeps the type of an armor', () => {
      const statistic = withValue(Armor('MAGIC', 5), 2);

      expect(statistic).toMatchObject({ type: 'Armor', valueType: 'MAGIC', value: 2 });
    });

    it('keeps the type of a damage', () => {
      const statistic = withValue(Damage('MAGIC', 5), 2);

      expect(statistic).toMatchObject({ type: 'Damage', valueType: 'MAGIC', value: 2 });
    });

    it('writes the new value', () => {
      expect(withValue(Armor('MAGIC', 5), 2.5).text()).toBe('2,5');
    });
  });

  describe('valueAfterDamage', () => {
    it('subtracts the damage', () => {
      expect(valueAfterDamage(Health(10, 15), 4)).toBe(6);
    });

    it('never goes below 0', () => {
      expect(valueAfterDamage(Health(3, 15), 9)).toBe(0);
    });

    // CARD-8
    it('is exact with decimals', () => {
      expect(valueAfterDamage(Health(0.8, 1), 0.7)).toBe(0.1);
    });
  });

  // EQUIP-5, CARD-8
  describe('valueAfterBonus', () => {
    it.each([
      { value: 4, bonus: 5, expected: 9 },
      { value: 5, bonus: -5, expected: 0 },
      { value: 3, bonus: -5, expected: 0 },
      { value: 0.1, bonus: 0.2, expected: 0.3 }
    ])('returns $expected for $value with $bonus', ({ value, bonus, expected }) => {
      expect(valueAfterBonus(Damage('PHYSICAL', value), bonus)).toBe(expected);
    });
  });
});

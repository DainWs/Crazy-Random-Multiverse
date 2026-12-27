import { HEALTH_ICON_KEY, statisticIconKey } from "@/domain/ResourceKeys";

type DamageType = 'PHYSICAL' | 'MAGIC' | 'TRUE';
type ArmorType = 'PHYSICAL' | 'MAGIC';

type StatisticType = 'Damage' | 'Armor' | 'Health';

interface Statistic {
  type: StatisticType;
  value: number;
  valueType?: DamageType | ArmorType;
  maxValue?: number;
  text(): string;
  icon(): string;
}

type Damage = Statistic;
type Armor = Statistic;
type Health = Statistic;

/** How many units of a value make 1: the values have up to 2 decimals (CARD-8). */
const VALUE_PRECISION = 100;

/** The value without the errors of a binary fraction that adding and subtracting leave (CARD-8). */
function roundValue(value: number): number {
  return Math.round(value * VALUE_PRECISION) / VALUE_PRECISION;
}

/** The value as the player reads it: with a comma and without zeros at the end (CARD-8). */
function valueText(value: number): string {
  return `${roundValue(value)}`.replace('.', ',');
}

function Damage(type: DamageType, value: number): Statistic {
  return {
    type: 'Damage',
    value,
    valueType: type,
    text: () => valueText(value),
    icon: () => statisticIconKey('damage', type)
  }
}

function Armor(type: ArmorType, value: number): Statistic {
  return {
    type: 'Armor',
    value,
    valueType: type,
    text: () => valueText(value),
    icon: () => statisticIconKey('armor', type)
  }
}

/** Its text is only the current health: the maximum is in the side panel (VIEW-73, VIEW-14). */
function Health(value: number, maxValue: number): Statistic {
  return {
    type: 'Health',
    value,
    maxValue,
    text: () => valueText(value),
    icon: () => HEALTH_ICON_KEY
  }
}

/** The value a piece of equipment adds or subtracts. It has no type or icon: it takes those of its card (EQUIP-1, CON-34). */
function Bonus(type: StatisticType, value: number): Statistic {
  return {
    type,
    value,
    text: () => valueText(value),
    icon: () => {
      throw new Error(`A ${type} bonus of a piece of equipment has no icon`);
    }
  }
}

/** The statistic at another value, keeping its maximum and type. */
function withValue(statistic: Statistic, value: number): Statistic {
  if (statistic.type === 'Health') {
    return Health(value, statistic.maxValue ?? statistic.value);
  }

  return { ...statistic, value, text: () => valueText(value) };
}

/** The value a statistic ends at after losing `damage`, never below 0 (CON-21). */
function valueAfterDamage(statistic: Statistic, damage: number): number {
  return Math.max(0, roundValue(statistic.value - damage));
}

/** The value a statistic ends at with what a piece of equipment adds or subtracts, never below 0 (EQUIP-5). */
function valueAfterBonus(statistic: Statistic, bonus: number): number {
  return Math.max(0, roundValue(statistic.value + bonus));
}

/** How much of the health is left, from 0 to 1. A card that never had health has none (CARD-9). */
function healthShare(health: Statistic): number {
  const maxValue = health.maxValue ?? health.value;

  return maxValue > 0 ? health.value / maxValue : 0;
}

export type { StatisticType, DamageType, ArmorType, Statistic };
export { Damage, Armor, Health, Bonus, healthShare, roundValue, valueAfterBonus, valueAfterDamage, valueText, withValue };
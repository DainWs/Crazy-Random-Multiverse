import type { CardOptions, CardRarity, CardType, EquipmentCard } from "@/domain/Card";
import type { ArmorType, DamageType, Statistic, StatisticType } from "@/domain/Statistics";
import { Armor, Bonus, Damage, Health } from "@/domain/Statistics";
import Card, { CardCode } from "@/domain/Card";

interface CardCodeDto {
  code: string;
  type: CardType;
}

/** The texts of a card, in the language of its deck: they are shown as they are, without translating them (CON-41). */
interface CardTextsDto {
  name: string;
  description?: string;
}

interface CardDto {
  catalogCode: CardCodeDto;
  texts: CardTextsDto;
  type: CardType;
  rarity?: CardRarity;

  // Statistics
  damage?: number;
  damageType?: DamageType;

  armor?: number;
  armorType?: ArmorType;

  health?: number;
  maxHealth?: number;

  /** The attacks per turn of a combatant, or what a piece of equipment adds to them (CON-34). */
  attacks?: number;

  // Combatant 
  equipment?: CardDto[];
  attacksLeft?: number;

  // Runtime state, only meaningful for cards inside game.zones
  protected?: boolean;
  attackAvailable?: boolean;
  targetable?: boolean;
}

function toCardCodeDto(cardCode: CardCode | undefined): CardCodeDto | undefined {
  if (!cardCode) return undefined;
  return { code: cardCode.code, type: cardCode.type };
}

function toCardCode(dto: CardCodeDto): CardCode {
  return new CardCode(dto.code, dto.type);
}

function toDamage(dto: CardDto): Damage | undefined {
  if (dto.damage === undefined || !dto.damageType) {
    return undefined;
  }

  return Damage(dto.damageType, dto.damage);
}

function toArmor(dto: CardDto): Armor | undefined {
  if (dto.armor === undefined || !dto.armorType) {
    return undefined;
  }

  return Armor(dto.armorType, dto.armor);
}

function toHealth(dto: CardDto): Health | undefined {
  if (dto.health === undefined) {
    return undefined;
  }

  const maxVal = typeof dto.maxHealth === 'number' ? dto.maxHealth : dto.health;
  return Health(dto.health, maxVal);
}

/** A piece of equipment has no types: its values are what it adds or subtracts, and 0 is no value (EQUIP-1, CON-34). */
function toBonus(type: StatisticType, value: number | undefined): Statistic | undefined {
  if (!value) {
    return undefined;
  }

  return Bonus(type, value);
}

function applyStatistics(card: Card, dto: CardDto) {
  if (dto.type === 'EQUIPMENT') {
    card.damage = toBonus('Damage', dto.damage);
    card.armor = toBonus('Armor', dto.armor);
    card.health = toBonus('Health', dto.health);
    card.extraAttacksPerTurn = dto.attacks ?? card.extraAttacksPerTurn;
  } else {
    card.damage = toDamage(dto);
    card.armor = toArmor(dto);
    card.health = toHealth(dto);
    card.attacksPerTurn = dto.attacks ?? card.attacksPerTurn;
    card.attacksLeft = dto.attacksLeft ?? card.attacksLeft;
  }
}

const toCard = (dto: CardDto): Card => {
  const cardOptions: CardOptions = {
    code: toCardCode(dto.catalogCode),
    name: dto.texts.name,
    description: dto.texts.description ?? '',
    type: dto.type,
    rarity: dto.rarity
  }

  const card = new Card(cardOptions);
  applyStatistics(card, dto);
  card.isProtected = dto.protected ?? false;
  card.isAttackAvailable = dto.attackAvailable ?? false;
  card.isTargetable = dto.targetable ?? false;

  const pieceDtos: CardDto[] = dto.equipment ?? [];
  card.equipment = pieceDtos.map((pieceDto) => toCard(pieceDto) as EquipmentCard);

  return card;
}

export type { CardCodeDto, CardDto, CardTextsDto };
export { toCardCodeDto, toCardCode, toCard };
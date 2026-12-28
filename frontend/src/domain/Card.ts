import type { Armor, Damage, Health, Statistic, StatisticType } from "@/domain/Statistics";
import { roundValue, valueAfterBonus, withValue } from "@/domain/Statistics";
import Skill from "@/domain/Skills";
import { ATTACK_AUDIO_VARIANTS, cardAudioKey, cardFrameKey, cardImageKey } from "@/domain/ResourceKeys";

type CardType = 'LEADER' | 'WARRIOR' | 'EQUIPMENT' | 'SPELL';
type CardRarity = 'COMMON' | 'UNCOMMON' | 'RARE' | 'EPIC' | 'LEGENDARY' | 'MYTHIC';
type CardAudioType = 'put' | 'attack' | 'die';
type Resource = string;

const DEFAULT_ATTACKS_PER_TURN = 1;

class CardCode {
  public readonly code: string;
  public readonly type: CardType;

  public constructor(code: string, type: CardType) {
    this.code = code;
    this.type = type;
  }

  public equals(that: CardCode) {
    return this.code == that.code && this.type == that.type;
  }

  public text() {
    return `${this.type}-${this.code}`;
  }

  public toString() {
    return `[${this.type},${this.code}]`;
  }
}

type CardOptions = {
  code: CardCode;
  name: string;
  description: string;
  type: CardType;
  rarity?: CardRarity;
}

type Require<T, K extends keyof T> = Omit<T, K> & { [P in K]-?: NonNullable<T[P]> };
type RequireAndOmit<T, K extends keyof T, I extends keyof T> = Omit<T, I | K> & { [P in K]-?: NonNullable<T[P]> };

type CombatantCard = Require<Card, 'damage' | 'armor' | 'health'>;
type LeaderCard = CombatantCard;
type WarriorCard = Require<Card, 'rarity'>;
type EquipmentCard = RequireAndOmit<Card, 'damage' | 'armor' | 'health', 'activeSkill'>;
type SpellCard = RequireAndOmit<Card, 'activeSkill', 'rarity' | 'damage' | 'armor' | 'health' | 'passiveSkill'>;


class Card {
  public readonly uuid: string;
  public readonly code: CardCode;
  public readonly name: string;
  public readonly description: string;
  public readonly type: CardType;
  public readonly rarity?: CardRarity;
  public damage?: Damage;
  public armor?: Armor
  public health?: Health;
  public activeSkill?: Skill;
  public passiveSkill?: Skill;
  public equipment: EquipmentCard[];
  public isProtected: boolean;
  public isTargetable: boolean;
  public isAttackAvailable: boolean;
  /** The attacks per turn of a combatant, and the ones it has left (BOARD-9). */
  public attacksPerTurn: number;
  public attacksLeft: number;
  /** What a piece of equipment adds to the attacks per turn of its card (EQUIP-9). */
  public extraAttacksPerTurn: number;
  /** Which copy of its code this card is in the hand (HAND-4). It is internal and never reaches the server. */
  public copyNumber: number;

  public constructor(options: CardOptions) {
    this.uuid = self.crypto.randomUUID();
    this.code = options.code;
    this.name = options.name;
    this.description = options.description;
    this.type = options.type;
    this.rarity = options.rarity;

    this.equipment = [];
    this.isProtected = false;
    this.isTargetable = false;
    this.isAttackAvailable = false;
    this.attacksPerTurn = DEFAULT_ATTACKS_PER_TURN;
    this.attacksLeft = DEFAULT_ATTACKS_PER_TURN;
    this.extraAttacksPerTurn = 0;
    this.copyNumber = 1;
  }

  public getStatistic(statisticType: StatisticType): Statistic | undefined {
    if (statisticType == 'Damage') return this.damage;
    if (statisticType == 'Armor') return this.armor;
    if (statisticType == 'Health') return this.health;
    throw new Error(`Unknown statistic type: ${statisticType}`);
  }

  /** The total the pieces add or subtract, or undefined when none of them sends the statistic (CON-8). */
  public getEquipmentValue(statisticType: StatisticType): number | undefined {
    const pieceValues: (number | undefined)[] = this.equipment.map((piece) => piece.getStatistic(statisticType)?.value);
    const sentValues: number[] = pieceValues.filter((value): value is number => value !== undefined);
    if (sentValues.length === 0) {
      return undefined;
    }

    const total: number = sentValues.reduce((sum, value) => sum + value, 0);
    return roundValue(total);
  }

  /**
   * This card with one more piece, which it leaves as it is. Its maximum health and its attacks do not change: it is for a card
   * that dies with it (VIEW-36).
   */
  public equippedWith(piece: EquipmentCard): Card {
    const equipped = new Card(this);
    equipped.damage = statisticWith(this, 'Damage', piece);
    equipped.armor = statisticWith(this, 'Armor', piece);
    equipped.health = statisticWith(this, 'Health', piece);
    equipped.attacksPerTurn = this.attacksPerTurn;
    equipped.attacksLeft = this.attacksLeft;
    equipped.equipment = [...this.equipment, piece];

    return equipped;
  }

  /** Every card without equipment nor values of its own has one attack per turn (BOARD-9). */
  public hasOneAttack(): boolean {
    return this.attacksPerTurn === DEFAULT_ATTACKS_PER_TURN;
  }

  public hasSeveralAttacks(): boolean {
    return this.attacksPerTurn > DEFAULT_ATTACKS_PER_TURN;
  }

  public isType(type: CardType, rarity?: CardRarity): boolean {
    return this.type === type && (rarity === undefined || this.rarity === rarity);
  }

  public isCombatant(): boolean {
    return this.isType('LEADER') || this.isType('WARRIOR');
  }

  public getAudio(type: CardAudioType): Resource {
    const variant = Math.floor(Math.random() * ATTACK_AUDIO_VARIANTS) + 1;
    return cardAudioKey(this.getImage(), type, variant);
  }

  public getImage(): Resource {
    return cardImageKey(this.type, this.code.code, this.rarity);
  }

  public getTexture(): Resource {
    return cardFrameKey(this.type, this.rarity);
  }

  public equals(that: Card) {
    return this.uuid === that.uuid && this.code.equals(that.code);
  }
}

function statisticWith(card: Card, statisticType: StatisticType, piece: EquipmentCard): Statistic | undefined {
  const statistic = card.getStatistic(statisticType);
  const bonus = piece.getStatistic(statisticType)?.value ?? 0;

  return statistic && withValue(statistic, valueAfterBonus(statistic, bonus));
}

export { CardCode };
export type { CardAudioType, CardOptions, CardType, CardRarity };
export type { CombatantCard, LeaderCard, WarriorCard, EquipmentCard, SpellCard };
export default Card;

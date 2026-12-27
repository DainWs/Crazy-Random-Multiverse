import type { StatisticType } from "@/domain/Statistics";
import type { CardRender } from "@/game/cards/renders/CardRender";
import * as TextUtils from "@/game/utils/TextUtils";
import { CardStatisticView } from "@/game/cards/components/CardStatisticView";
import CombatantCardLayout from "@/game/cards/CombatantCardLayout";
import CombatantView from "@/game/cards/CombatantView";
import { CombatantCard } from "@/domain/Card";
import { getText } from "@/core/Texts";
import { paletteText } from "@/game/utils/Palette";
import { ATTACKS_LEFT_MARK, CARD_TEXT_STYLE } from "@/core/Constants";

const render = (scene: Phaser.Scene, view: CombatantView, width: number, height: number) => {
  const card = view.combatant;
  return [
    ...defineCardName(scene, width, height, getText(card.name)),
    ...defineDamageStat(scene, width, height, card),
    ...defineHealthStat(scene, width, height, card),
    ...defineArmorStat(scene, width, height, card),
    ...defineAttacksLeft(scene, width, height, card)
  ];
}

function defineCardName(scene: Phaser.Scene, totalWidth: number, totalHeight: number, name: string) {
  const horizontalPadding = totalWidth * 0.2;
  const verticalPadding = totalHeight * 0.05;
  const width = totalWidth * 0.70 - horizontalPadding;
  const height = totalHeight * 0.10 - verticalPadding;
  const x = 0;
  const y = -(totalHeight / 2) + height / 2 + verticalPadding;
  const fontSize = Math.floor(totalHeight * 0.08);

  const gameObjects = [];
  const cardName = scene.add.text(x, y, name, CARD_TEXT_STYLE);
  cardName.setOrigin(0.5, 0.5);
  cardName.setSize(width, height);
  cardName.setColor(paletteText('CARD_TEXT'));
  cardName.setFontSize(fontSize);
  TextUtils.fitText(cardName, width, height);
  gameObjects.push(cardName);
  return gameObjects as Phaser.GameObjects.GameObject[];
}

/** A damage of 0 is not drawn (VIEW-73). */
function defineDamageStat(scene: Phaser.Scene, totalWidth: number, totalHeight: number, card: CombatantCard) {
  const damageStat = card.damage;
  if (!damageStat || damageStat.value === 0) return [];

  const horizontalPadding = totalWidth * 0.06;
  const verticalPadding = totalHeight * 0.03;
  const width = totalWidth * 0.4 - horizontalPadding * 2;
  const height = totalHeight * 0.2 - verticalPadding * 2;
  const x = -(width / 2) - horizontalPadding / 2;
  const y = totalHeight / 2 - (height / 2 + verticalPadding * 2) - totalHeight * 0.02;

  const equipmentDamage = card.getEquipmentValue('Damage');
  const damage = new CardStatisticView(scene, damageStat, equipmentDamage);
  damage.setIconPosition('left');
  damage.setPosition(x, y);
  damage.setSize(width, height);
  return [damage];
}

function defineHealthStat(scene: Phaser.Scene, totalWidth: number, totalHeight: number, card: CombatantCard) {
  const healthStat = card.health;
  if (!healthStat) return [];

  const horizontalPadding = totalWidth * 0.06;
  const verticalPadding = totalHeight * 0.03;
  const width = totalWidth * 0.4 - horizontalPadding * 2;
  const height = totalHeight * 0.2 - verticalPadding * 2;
  const x = (width / 2) + horizontalPadding / 2;
  const y = totalHeight / 2 - (height / 2 + verticalPadding * 2) - totalHeight * 0.02;

  const equipmentHealth = card.getEquipmentValue('Health');
  const health = new CardStatisticView(scene, healthStat, equipmentHealth);
  health.setIconPosition('right');
  health.setPosition(x, y);
  health.setSize(width, height);
  return [health];
}

/** An armor of 0 is not drawn (VIEW-73). */
function defineArmorStat(scene: Phaser.Scene, totalWidth: number, totalHeight: number, card: CombatantCard) {
  const armorStat = card.armor;
  if (!armorStat || armorStat.value === 0) return [];

  const width = totalWidth * 0.40;
  const height = totalHeight * 0.10;
  const x = 0;
  const y = height * 2;

  const equipmentArmor = card.getEquipmentValue('Armor');
  const armor = new CardStatisticView(scene, armorStat, equipmentArmor);
  armor.setIconPosition('top');
  armor.setPosition(x, y);
  armor.setSize(width, height);
  return [armor];
}

/** Only for a card with more than one attack per turn, in grey when it has none left (VIEW-73). */
function defineAttacksLeft(scene: Phaser.Scene, totalWidth: number, totalHeight: number, card: CombatantCard) {
  if (!card.hasSeveralAttacks()) return [];

  const layout = new CombatantCardLayout(totalWidth, totalHeight);
  const { x, y, width, height } = layout.attacksArea();
  const color = card.attacksLeft > 0 ? 'CARD_TEXT' : 'CARD_NO_ATTACKS_LEFT';

  const attacksText = scene.add.text(x, y, `${ATTACKS_LEFT_MARK}${card.attacksLeft}`, CARD_TEXT_STYLE);
  attacksText.setOrigin(0.5, 0.5);
  attacksText.setColor(paletteText(color));
  attacksText.setFontSize(layout.attacksFontSize());
  TextUtils.fitText(attacksText, width, height);
  return [attacksText];
}

const update = (_: Phaser.Scene, view: CombatantView, _2: number, _3: number) => {
  updateStatisticView(view, 'Damage');
  updateStatisticView(view, 'Health');
  updateStatisticView(view, 'Armor');
}

function updateStatisticView(view: CombatantView, statisticType: StatisticType) {
  const cardStatisticView = view.getByName(statisticType) as CardStatisticView;
  if (!cardStatisticView) return;

  const statistic = view.combatant.getStatistic(statisticType);
  const equipmentValue = view.combatant.getEquipmentValue(statisticType);

  if (!statistic) return;
  cardStatisticView.update(statistic, equipmentValue);
}

const combatantRender: CardRender = {
  render,
  update
}

export type { CardRender }
export default combatantRender;
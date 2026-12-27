import type { TextArea } from '@/game/cards/EquipmentCardLayout';

/** The attacks left are at the left edge of the card, above the sword of the damage, clear of the frame of the armor. */
const ATTACKS_CENTER_X = -0.36;
const ATTACKS_CENTER_Y = 0.235;
const ATTACKS_WIDTH_RATIO = 0.18;
const ATTACKS_HEIGHT_RATIO = 0.09;
const ATTACKS_FONT_RATIO = 0.12;

/** Pure layout of what the card of a combatant shows besides its name and its values (VIEW-73). */
class CombatantCardLayout {
  private readonly width: number;
  private readonly height: number;

  public constructor(width: number, height: number) {
    this.width = width;
    this.height = height;
  }

  public attacksArea(): TextArea {
    return {
      x: this.width * ATTACKS_CENTER_X,
      y: this.height * ATTACKS_CENTER_Y,
      width: this.width * ATTACKS_WIDTH_RATIO,
      height: this.height * ATTACKS_HEIGHT_RATIO
    };
  }

  /** The size of the text of a card with a single digit, which is made smaller when it does not fit its area. */
  public attacksFontSize(): number {
    return Math.floor(this.width * ATTACKS_FONT_RATIO);
  }
}

export default CombatantCardLayout;

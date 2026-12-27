/** Where the heart starts and ends in its icon, from its top edge (0) to its bottom one (1): the icon has transparent rows around it. */
const HEART_TOP = 2 / 32;
const HEART_BOTTOM = 31 / 32;

/** A band of an icon, in its own pixels. */
interface IconBand {
  y: number;
  height: number;
}

/** Pure layout of the heart of a card, which empties from the top down (VIEW-73). */
class HeartLayout {
  /** The part of an icon `iconHeight` pixels tall that stays red, in whole rows, with at least one while there is health left. */
  public redBand(share: number, iconHeight: number): IconBand {
    const bottom = iconHeight * HEART_BOTTOM;
    const rows = Math.round(share * iconHeight * (HEART_BOTTOM - HEART_TOP));
    const height = share > 0 ? Math.max(1, rows) : 0;

    return { y: bottom - height, height };
  }
}

export default HeartLayout;

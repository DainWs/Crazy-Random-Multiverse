import type { Point2D, Size2D } from '@/domain/Geometry';

/** Pure layout of what is fixed on the screen around the table, for a window size in px (VIEW-68). */
class SceneryLayout {
  private readonly screen: Size2D;

  public constructor(screen: Size2D) {
    this.screen = screen;
  }

  /** The whole window, for the surroundings and for the darkening of the accessible mode (VIEW-45). */
  public windowSize(): Size2D {
    return this.screen;
  }

  /** Where the tiles of the image start so that its center is at the center of the window, as the page draws it. */
  public surroundingsTilePosition(image: Size2D): Point2D {
    return { x: (image.width - this.screen.width) / 2, y: (image.height - this.screen.height) / 2 };
  }
}

export default SceneryLayout;

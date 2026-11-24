import { Corners3D } from "@/domain/Geometry";
import type { MarkLook } from "@/game/hud/HudSkin";
import ZoneSlotView from "@/game/zone/ZoneSlotView";
import {
  CROWN_RING_FRACTION,
  ELIMINATED_VEIL_ALPHA,
  ELIMINATED_VEIL_BORDER_WIDTH,
  FORBIDDEN_ICON_RING_FRACTION,
  MARK_EDGE_WIDTH,
  SLOT_BORDER_ALPHA,
  SLOT_BORDER_WIDTH,
  SLOT_FILL_ALPHA
} from "@/core/Constants";
import EffectSettings from "@/core/EffectSettings";
import { paletteFill } from "@/game/utils/Palette";
import { crownPath, type MarkPath } from "@/game/zone/SlotMarkLayout";

type Graphics = Phaser.GameObjects.Graphics;
type Image = Phaser.GameObjects.Image;

class ZoneSlotViewRenderer {

  public static render(graphics: Graphics, mark: Image, zoneSlotView: ZoneSlotView) {
    this.renderBackground(graphics, zoneSlotView.corners);
    this.renderMark(mark, zoneSlotView);
  }

  public static renderBackground(
    graphics: Graphics,
    corners: Corners3D,
    backgroundColor = paletteFill('SLOT_FILL'),
    borderColor = paletteFill('SLOT_BORDER'),
    backgroundAlpha = SLOT_FILL_ALPHA
  ) {
    graphics.clear();
    graphics.fillStyle(backgroundColor, backgroundAlpha);
    graphics.lineStyle(SLOT_BORDER_WIDTH, borderColor, SLOT_BORDER_ALPHA);
    graphics.beginPath();
    graphics.moveTo(corners.tl.x, corners.tl.y);
    graphics.lineTo(corners.tr.x, corners.tr.y);
    graphics.lineTo(corners.br.x, corners.br.y);
    graphics.lineTo(corners.bl.x, corners.bl.y);
    graphics.closePath();
    graphics.fillPath();
    graphics.strokePath();
  }

  /** Tints the slot of an eliminated player's zone a dark red, with a dark border that tells the slots apart (VIEW-11). */
  public static renderVeil(graphics: Graphics, corners: Corners3D, look: MarkLook) {
    graphics.clear();
    graphics.fillStyle(paletteFill(look.fill!), ELIMINATED_VEIL_ALPHA);
    graphics.lineStyle(ELIMINATED_VEIL_BORDER_WIDTH, paletteFill(look.color), 1);
    graphics.beginPath();
    graphics.moveTo(corners.tl.x, corners.tl.y);
    graphics.lineTo(corners.tr.x, corners.tr.y);
    graphics.lineTo(corners.br.x, corners.br.y);
    graphics.lineTo(corners.bl.x, corners.bl.y);
    graphics.closePath();
    graphics.fillPath();
    graphics.strokePath();
  }

  /** Frames the slot with a solid line with a dark edge, to be drawn over its card so the mark stays visible (UI-5, VIEW-4, VIEW-40). */
  public static renderMarker(graphics: Graphics, corners: Corners3D, color: number) {
    graphics.clear();

    for (const [width, lineColor] of this.edgedLines(SLOT_BORDER_WIDTH, color)) {
      graphics.lineStyle(width, lineColor, 1);
      graphics.beginPath();
      graphics.moveTo(corners.tl.x, corners.tl.y);
      graphics.lineTo(corners.tr.x, corners.tr.y);
      graphics.lineTo(corners.br.x, corners.br.y);
      graphics.lineTo(corners.bl.x, corners.bl.y);
      graphics.closePath();
      graphics.strokePath();
    }
  }

  /** The dark edge goes first and is wider on each side, so the colored line is drawn over it, only in the accessible mode (VIEW-40, UI-31). */
  private static edgedLines(width: number, color: number): Array<[number, number]> {
    if (!EffectSettings.accessibleModeIsOn()) {
      return [[width, color]];
    }

    return [[width + 2 * MARK_EDGE_WIDTH, paletteFill('MARK_EDGE')], [width, color]];
  }

  /** Strokes separate lines of the second signal of the marks, so they are told apart without color, with the dark edge of `VIEW-40` when `edged` (VIEW-39). */
  public static renderPaths(graphics: Graphics, paths: MarkPath[], color: number, width: number, edged = false) {
    graphics.clear();

    for (const [lineWidth, lineColor] of edged ? this.edgedLines(width, color) : [[width, color]]) {
      graphics.lineStyle(lineWidth, lineColor, 1);

      for (const path of paths) {
        graphics.beginPath();
        graphics.moveTo(path[0].x, path[0].y);

        for (const point of path.slice(1)) {
          graphics.lineTo(point.x, point.y);
        }

        graphics.strokePath();
      }
    }
  }

  /** Draws the crown of the leader with the turn: gold on a dark disc with a gold ring, centered on the origin (VIEW-39). */
  public static renderCrown(graphics: Graphics, radius: number, look: MarkLook) {
    const gold = paletteFill(look.color);

    graphics.clear();
    graphics.fillStyle(paletteFill(look.fill!), 1);
    graphics.fillCircle(0, 0, radius);
    graphics.lineStyle(radius * CROWN_RING_FRACTION, gold, 1);
    graphics.strokeCircle(0, 0, radius);
    graphics.fillStyle(gold, 1);

    const [first, ...rest] = crownPath(radius);
    graphics.beginPath();
    graphics.moveTo(first.x, first.y);

    for (const point of rest) {
      graphics.lineTo(point.x, point.y);
    }

    graphics.closePath();
    graphics.fillPath();
  }

  /** Draws the crossed circle of a card that cannot be attacked: a red ring and bar on a dark disc, centered on the origin (VIEW-4). */
  public static renderForbiddenIcon(graphics: Graphics, radius: number, look: MarkLook) {
    const red = paletteFill(look.color);
    const ringWidth = radius * FORBIDDEN_ICON_RING_FRACTION;
    const barReach = radius * Math.SQRT1_2;

    graphics.clear();
    graphics.fillStyle(paletteFill(look.fill!), 1);
    graphics.fillCircle(0, 0, radius);
    graphics.lineStyle(ringWidth, red, 1);
    graphics.strokeCircle(0, 0, radius - ringWidth / 2);
    graphics.beginPath();
    graphics.moveTo(-barReach, barReach);
    graphics.lineTo(barReach, -barReach);
    graphics.strokePath();
  }

  private static renderMark(mark: Image, zoneSlotView: ZoneSlotView) {
    // ZoneSlotView is centered at (0,0) in local-space; mark goes at the center
    mark.setPosition(0, 0);
    mark.setScale(4 * zoneSlotView.centerPoint.scale);
    mark.setOrigin(0.5, 0.5);
    mark.setAlpha(0.8);
    mark.setAngle(zoneSlotView.slotRotation ?? 0);
  }

}

export default ZoneSlotViewRenderer;
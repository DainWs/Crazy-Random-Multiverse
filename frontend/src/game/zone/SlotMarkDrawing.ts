import type { Corners3D } from "@/domain/Geometry";
import type { MarkKind, MarkLook } from "@/game/hud/HudSkin";
import { EXTRA_MARK_FRAME_WIDTH, FORBIDDEN_ICON_DIAMETER, OWN_ZONE_LINE_WIDTH, TURN_CROWN_DIAMETER } from "@/core/Constants";
import EffectSettings from "@/core/EffectSettings";
import { paletteFill } from "@/game/utils/Palette";
import { ownZoneLines, readyCorners, sourceDashes } from "@/game/zone/SlotMarkLayout";
import ZoneSlotViewRenderer from "@/game/zone/ZoneSlotViewRenderer";

type Graphics = Phaser.GameObjects.Graphics;

/** What a mark is: its kind, and the corners of the slot it is drawn over. */
type MarkRole = { mark: MarkKind; corners: Corners3D };

type MarkDrawer = (graphics: Graphics, look: MarkLook, corners: Corners3D) => void;

function drawOwnZone(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  ZoneSlotViewRenderer.renderBackground(graphics, corners, paletteFill(look.fill!), paletteFill(look.color));
}

/** The diagonal lines tell the own zone apart without color (VIEW-39). */
function drawOwnZoneLines(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  ZoneSlotViewRenderer.renderPaths(graphics, ownZoneLines(corners), paletteFill(look.color), OWN_ZONE_LINE_WIDTH);
}

/** With the extra marks on, a card that can attack has an L at each corner instead of a frame (VIEW-39). */
function drawReady(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  if (EffectSettings.extraMarksAreOn()) {
    ZoneSlotViewRenderer.renderPaths(graphics, readyCorners(corners), paletteFill(look.color), EXTRA_MARK_FRAME_WIDTH, true);
  } else {
    ZoneSlotViewRenderer.renderMarker(graphics, corners, paletteFill(look.color));
  }
}

/** With the extra marks on, the source slot has dashes instead of a solid frame (VIEW-39). */
function drawSource(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  if (EffectSettings.extraMarksAreOn()) {
    ZoneSlotViewRenderer.renderPaths(graphics, sourceDashes(corners), paletteFill(look.color), EXTRA_MARK_FRAME_WIDTH, true);
  } else {
    ZoneSlotViewRenderer.renderMarker(graphics, corners, paletteFill(look.color));
  }
}

function drawFrame(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  ZoneSlotViewRenderer.renderMarker(graphics, corners, paletteFill(look.color));
}

/** The crown is drawn centered on the origin of its part: the slot places it (VIEW-39). */
function drawCrown(graphics: Graphics, look: MarkLook) {
  ZoneSlotViewRenderer.renderCrown(graphics, TURN_CROWN_DIAMETER / 2, look);
}

/** The crossed circle is drawn centered on the origin of its part: the slot places it (VIEW-4). */
function drawForbiddenIcon(graphics: Graphics, look: MarkLook) {
  ZoneSlotViewRenderer.renderForbiddenIcon(graphics, FORBIDDEN_ICON_DIAMETER / 2, look);
}

function drawVeil(graphics: Graphics, look: MarkLook, corners: Corners3D) {
  ZoneSlotViewRenderer.renderVeil(graphics, corners, look);
}

const drawers = new Map<MarkKind, MarkDrawer>();
drawers.set('OWN_ZONE', drawOwnZone);
drawers.set('OWN_ZONE_LINES', drawOwnZoneLines);
drawers.set('READY', drawReady);
drawers.set('TURN', drawFrame);
drawers.set('TURN_CROWN', drawCrown);
drawers.set('SOURCE', drawSource);
drawers.set('VALID', drawFrame);
drawers.set('INVALID', drawFrame);
drawers.set('FORBIDDEN_ICON', drawForbiddenIcon);
drawers.set('ELIMINATED', drawVeil);

/** Draws the mark of `role` with the look the skin gives it, over the corners it has (VIEW-58). */
function drawMark(graphics: Graphics, look: MarkLook, role: MarkRole) {
  drawers.get(role.mark)!(graphics, look, role.corners);
}

export type { MarkRole };
export { drawMark };

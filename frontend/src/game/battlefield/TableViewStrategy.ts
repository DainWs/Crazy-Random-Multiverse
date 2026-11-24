import Battlefield from "@/domain/Battlefield";
import BattlefieldSkin from "@/game/battlefield/BattlefieldSkin";
import BattlefieldViewStrategy from "@/game/battlefield/BattlefieldViewStrategy";
import ProjectionSystem from "@/core/ProjectionSystem";
import { dispatchBoardCameraStrategy } from "@/core/cameras/BoardCameraStrategyDispatcher";
import { Corner, Corners, Corners3D, Point, Point2D } from "@/domain/Geometry";
import { paletteFill } from "@/game/utils/Palette";

type Graphics = Phaser.GameObjects.Graphics

const TABLE_LEG_HEIGHT = 300;
/** Thickness of the lines of the grid of the table (VIEW-26), in px. */
const GRID_LINE_WIDTH = 1;

class TableViewStrategy implements BattlefieldViewStrategy {
  public render(graphics: Graphics, battlefield: Battlefield, skin: BattlefieldSkin): void {
    graphics.clear();

    const corners = ProjectionSystem.toCorners3D(battlefield.getCorners());
    const showsDepth = dispatchBoardCameraStrategy().showsTableDepth;

    graphics.setAlpha(1);
    if (showsDepth) {
      this.renderBackDepth(graphics, corners, skin);
    }

    this.renderTableSurface(graphics, corners, skin);
    this.renderGridLines(graphics, battlefield, skin);
    this.renderTableOutline(graphics, corners, skin);

    if (showsDepth) {
      this.renderTableLeg(graphics, 'BL', corners.bl, skin);
      this.renderTableLeg(graphics, 'BR', corners.br, skin);
    }
  }

  /** The sides and the far legs, which the surface covers in part (VIEW-57). */
  private renderBackDepth(graphics: Graphics, corners: Corners3D, skin: BattlefieldSkin) {
    graphics.fillStyle(paletteFill(skin.backgroundColor));
    graphics.lineStyle(2, paletteFill(skin.borderColor));
    this.renderSide(graphics, corners.tl, corners.bl, skin.thickness);
    this.renderSide(graphics, corners.tr, corners.br, skin.thickness);
    this.renderSide(graphics, corners.tl, corners.tr, skin.thickness / 2);
    this.renderSide(graphics, corners.bl, corners.br, skin.thickness / 2);

    this.renderTableLeg(graphics, 'TL', corners.tl, skin);
    this.renderTableLeg(graphics, 'TR', corners.tr, skin);
  }

  private renderTableSurface(graphics: Graphics, corners: Corners, skin: BattlefieldSkin) {
    graphics.fillStyle(paletteFill(skin.backgroundColor), skin.borderAlpha);
    graphics.beginPath();
    graphics.moveTo(corners.tl.x, corners.tl.y);
    graphics.lineTo(corners.tr.x, corners.tr.y);
    graphics.lineTo(corners.br.x, corners.br.y);
    graphics.lineTo(corners.bl.x, corners.bl.y);
    graphics.closePath();
    graphics.fillPath();
  }

  private renderGridLines(graphics: Graphics, battlefield: Battlefield, skin: BattlefieldSkin) {
    const step = skin.gridStep;
    const corners = battlefield.getCorners();

    // Without a path of its own the stroke would draw the table surface and the earlier lines again, piling up their alpha
    graphics.lineStyle(GRID_LINE_WIDTH, paletteFill(skin.gridColor), skin.gridAlpha);
    graphics.beginPath();
    for (let x = corners.tl.x; x <= corners.tr.x; x += step) {
      this.addGridLine(graphics, { x, y: corners.bl.y }, { x, y: corners.tl.y });
    }

    for (let y = corners.tl.y; y <= corners.bl.y; y += step) {
      this.addGridLine(graphics, { x: corners.tl.x, y }, { x: corners.tr.x, y });
    }
    graphics.strokePath();
  }

  private addGridLine(graphics: Graphics, from: Point2D, to: Point2D) {
    const projectedFrom = ProjectionSystem.toPoint3D(from);
    const projectedTo = ProjectionSystem.toPoint3D(to);

    graphics.moveTo(projectedFrom.x, projectedFrom.y);
    graphics.lineTo(projectedTo.x, projectedTo.y);
  }

  private renderTableOutline(graphics: Graphics, corners: Corners, skin: BattlefieldSkin) {
    graphics.lineStyle(2, paletteFill(skin.borderColor), skin.borderAlpha);
    graphics.beginPath();
    graphics.moveTo(corners.tl.x, corners.tl.y);
    graphics.lineTo(corners.tr.x, corners.tr.y);
    graphics.lineTo(corners.br.x, corners.br.y);
    graphics.lineTo(corners.bl.x, corners.bl.y);
    graphics.closePath();
    graphics.strokePath();
  }

  private renderSide(graphics: Graphics, start: Point, end: Point, sideThickness: number) {
    graphics.beginPath();
    graphics.moveTo(start.x, start.y);
    graphics.lineTo(end.x, end.y);
    graphics.lineTo(end.x, end.y + sideThickness);
    graphics.lineTo(start.x, start.y + sideThickness);
    graphics.closePath();
    graphics.fillPath();
    graphics.strokePath();
  }

  private renderTableLeg(graphics: Graphics, corner: Corner, point: Point, skin: BattlefieldSkin) { 
    const legThickness = skin.thickness / 2;           
    let offset =legThickness;
    if (corner == 'TR' || corner == 'BR') {
      offset = -offset;
    }

    // body of the leg
    graphics.lineStyle(legThickness, paletteFill(skin.backgroundColor), 1);
    graphics.lineBetween(
      point.x + offset / 2, point.y + legThickness, 
      point.x + offset / 2, point.y + TABLE_LEG_HEIGHT);

    // outline of the leg
    graphics.lineStyle(2, paletteFill(skin.borderColor), skin.borderAlpha);
    graphics.lineBetween(point.x, point.y + legThickness, point.x, point.y + legThickness + TABLE_LEG_HEIGHT);
    graphics.lineBetween(point.x + offset, point.y + legThickness, point.x + offset, point.y + legThickness + TABLE_LEG_HEIGHT);
  }

  
}

export { GRID_LINE_WIDTH };
export default TableViewStrategy
import type { Point2D } from "@/domain/Geometry";
import type { Statistic } from "@/domain/Statistics";
import { healthShare } from "@/domain/Statistics";
import HeartLayout from "@/game/cards/HeartLayout";
import * as TextUtils from "@/game/utils/TextUtils";
import Phaser from 'phaser';
import { paletteFill, paletteText } from '@/game/utils/Palette';
import { CARD_TEXT_STYLE } from '@/core/Constants';

type IconPosition = 'left' | 'right' | 'top' | 'bottom';

class CardStatisticView extends Phaser.GameObjects.Container {
  private readonly heartLayout = new HeartLayout();
  private statisticIcon: Phaser.GameObjects.Image;
  /** The part of the heart that was lost, behind the icon, which is cut to what is left (VIEW-73). */
  private emptyHeart?: Phaser.GameObjects.Image;
  private statisticText: Phaser.GameObjects.Text;

  private iconPosition: IconPosition;

  private statistic: Statistic;
  private affectedAmount: number;

  public constructor(
    scene: Phaser.Scene,
    statistic: Statistic,
    affectedAmount: number = 0
  ) {
    super(scene);
    this.name = statistic.type;
    this.iconPosition = 'left';

    this.statistic = statistic;
    this.affectedAmount = affectedAmount;

    this.statisticIcon = this.scene.add.image(0, 0, this.statistic.icon());
    this.statisticText = this.scene.add.text(0, 0, this.statistic.text(), CARD_TEXT_STYLE);
    this.add([this.statisticIcon, this.statisticText]);
    if (this.statistic.type === 'Health') {
      this.addEmptyHeart();
    }

    this.updateChildren();
    this.hideWithoutValue();
    scene.add.existing(this);
  }

  private addEmptyHeart() {
    this.emptyHeart = this.scene.add.image(0, 0, this.statistic.icon());
    this.emptyHeart.setTint(paletteFill('CARD_HEART_EMPTY'));
    this.emptyHeart.setTintMode(Phaser.TintModes.FILL);
    this.addAt(this.emptyHeart, 0);
  }

  /** A damage or an armor of 0 is not drawn, but a health of 0 is (VIEW-73). */
  public hideWithoutValue() {
    this.setVisible(this.statistic.type === 'Health' || this.statistic.value !== 0);
  }

  public update(statistic: Statistic, affectedAmount: number = 0) {
    this.statistic = statistic;
    this.affectedAmount = affectedAmount;
    this.statisticText.setText(statistic.text());
    this.updateChildren();
  }

  private updateChildren() {
    const gap = this.width * 0.03;

    const textWidth = this.displayWidth;
    const textHeight = this.displayHeight * 0.7;
    const fontSize = Math.floor(textHeight * 2);
    const textColor = this.getTextColor();
    this.statisticText.setPosition(0, 0);
    this.statisticText.setSize(textWidth, textHeight);
    this.statisticText.setOrigin(0.5, 0.5);
    this.statisticText.setFontSize(fontSize);
    this.statisticText.setColor(textColor);
    TextUtils.fitText(this.statisticText, textWidth, textHeight);

    const iconSize = this.width * 0.5;
    const iconPosition = this.getIconPosition(iconSize, gap);
    this.placeIcon(this.statisticIcon, iconPosition, iconSize);
    if (this.emptyHeart) {
      this.placeIcon(this.emptyHeart, iconPosition, iconSize);
      this.cutHeart();
    }
  }

  private placeIcon(icon: Phaser.GameObjects.Image, position: Point2D, size: number) {
    icon.setDisplaySize(size, size);
    icon.setPosition(position.x, position.y);
    icon.setOrigin(0.5, 0.5);
  }

  /** What is left of the heart, over the empty one (VIEW-73). */
  private cutHeart() {
    const { width, height } = this.statisticIcon.frame;
    const band = this.heartLayout.redBand(healthShare(this.statistic), height);
    this.statisticIcon.setCrop(0, band.y, width, band.height);
  }

  private getTextColor() {
    if (this.affectedAmount > 0) return paletteText('CARD_VALUE_POSITIVE');
    if (this.affectedAmount < 0) return paletteText('CARD_VALUE_NEGATIVE');
    return paletteText('CARD_TEXT');
  }

  private getIconPosition(iconSize: number, gap: number) {
    const xSide = this.width / 2 + iconSize / 2 + gap;
    const ySide = this.height / 2 + iconSize / 2 - gap;

    if (this.iconPosition === 'left') {
      return { x: -xSide, y: 0 };
    }

    if (this.iconPosition === 'right') {
      return { x: xSide, y: 0 };
    }

    if (this.iconPosition === 'top') {
      return { x: 0, y: -ySide };
    }

    return { x: 0, y: ySide };
  }

  public setPosition(x?: number, y?: number, z?: number, w?: number): this {
    super.setPosition(x, y, z, w);

    if (this.statisticIcon && this.statisticText) {
      this.updateChildren();
    }

    return this;
  }

  public setSize(width: number, height: number): this {
    super.setSize(width, height);

    if (this.statisticIcon && this.statisticText) {
      this.updateChildren();
    }

    return this;
  }

  public setDisplaySize(width: number, height: number): this {
    super.setDisplaySize(width, height);

    if (this.statisticIcon && this.statisticText) {
      this.updateChildren();
    }

    return this;
  }

  public setIconPosition(position: IconPosition): this {
    this.iconPosition = position;
    this.updateChildren();
    return this;
  }

  public setTextColor(color: string): this {
    this.statisticText.setColor(color);
    return this;
  }

  public setIconVisibility(visible: boolean): this {
    this.statisticIcon.setVisible(visible);
    this.emptyHeart?.setVisible(visible);
    return this;
  }

}


export { CardStatisticView };

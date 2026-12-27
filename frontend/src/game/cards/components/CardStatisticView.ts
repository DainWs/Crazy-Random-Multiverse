import { Statistic } from "@/domain/Statistics";
import * as TextUtils from "@/game/utils/TextUtils";
import Phaser from 'phaser';
import { paletteText } from '@/game/utils/Palette';
import { CARD_TEXT_STYLE } from '@/core/Constants';

type IconPosition = 'left' | 'right' | 'top' | 'bottom';

class CardStatisticView extends Phaser.GameObjects.Container {
  private statisticIcon: Phaser.GameObjects.Image;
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

    this.updateChildren();
    scene.add.existing(this);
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
    this.statisticIcon.setDisplaySize(iconSize, iconSize);
    this.statisticIcon.setPosition(iconPosition.x, iconPosition.y);
    this.statisticIcon.setOrigin(0.5, 0.5);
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
    return this;
  }

}


export { CardStatisticView };

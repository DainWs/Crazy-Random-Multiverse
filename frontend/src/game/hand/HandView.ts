import type { GameScene } from "@/scenes/Game";
import type CardView from "@/game/cards/CardView";
import type { SpaceBetweenCardOptions } from "@/game/hand/HandLayoutHelper";
import Phaser from "phaser";
import { CARD_WIDTH } from "@/game/cards/CardDimensions";
import InteractiveObjectManager from "@/core/interactions/InteractiveObjectManager";
import HandInteractionManager from "@/game/hand/HandInteractionManager";
import HandLayoutHelper from "@/game/hand/HandLayoutHelper";
import HandAnimator, { HAND_HIDE_DURATION } from "@/game/hand/HandAnimator";
import {
  HAND_DRAGGING_HIDDEN_RATIO,
  HAND_EXPANDED_HIDDEN_RATIO,
  HAND_RESTING_HIDDEN_RATIO
} from "@/game/hand/HandLayoutCalculator";

interface HandViewOptions {
  spaceBetweenCards?: SpaceBetweenCardOptions;
}

const defaultOptions: HandViewOptions = {};

const NONE_CARD_IS_HOVER: number = Number.MAX_VALUE;

class HandView extends Phaser.GameObjects.Container {
  private readonly options: HandViewOptions;
  private readonly interactionManager: HandInteractionManager;
  private readonly layoutHelper: HandLayoutHelper;
  private readonly animator: HandAnimator;

  private cardsDepth: number;
  private hoverIndex: number;
  private cards: CardView[];
  private cardListenersEnabled: boolean;
  private cardLeftHovered?: CardView;
  /** Tweened by `HandAnimator`; `updateBounds` turns it into `y` on every frame. */
  public hiddenRatio: number;

  constructor(
    scene: GameScene,
    options: Partial<HandViewOptions> = defaultOptions
  ) {
    super(scene);
    this.options = { ...defaultOptions, ...options };
    this.interactionManager = new HandInteractionManager();
    this.layoutHelper = new HandLayoutHelper(scene.cameraSystem, this.options.spaceBetweenCards);
    this.animator = new HandAnimator();
    this.hoverIndex = NONE_CARD_IS_HOVER;
    this.cards = [];
    this.cardListenersEnabled = true;
    this.hiddenRatio = HAND_RESTING_HIDDEN_RATIO;
    this.scale = 1
    this.cardsDepth = this.depth + 1;

    this.updateBounds();
    this.setInteractive(this.layoutHelper.getInteractiveBounds(), Phaser.Geom.Rectangle.Contains);
    scene.getLayer('HAND').add(this);
    InteractiveObjectManager.registerGameObject(this.scene, this);
    this.listenToPreRender();
  }

  // The scene events outlive a restart, so the listener goes with the hand
  private listenToPreRender() {
    // Intentaremos sincronizarlo aquí para analizar la vibración
    const sceneEvents = this.scene.events;
    const onPreRender = () => this.updateBounds();
    sceneEvents.on('prerender', onPreRender);
    this.once(Phaser.GameObjects.Events.DESTROY, () => sceneEvents.off('prerender', onPreRender));
  }

  public updateBounds() {
    this.layoutHelper.updateBounds(this.cards.length);
    const { x, y, width, height, scale } = this.layoutHelper.handBounds;
    const hiddenOffset = this.layoutHelper.calculateHiddenOffset(this.hiddenRatio);

    this.setScale(scale);
    this.setPosition(x, y + hiddenOffset);
    this.setSize(width, height);

    if (this.input && this.input.hitArea) {
      (this.input.hitArea as Phaser.Geom.Rectangle).setTo(0, 0, width, height);
    }
  }

  public addCards(...incomingCards: CardView[]) {
    const firstNewIndex = this.cards.length;
    const newCardLength = firstNewIndex + incomingCards.length;

    for (let i = 0; i < incomingCards.length; i++) {
      const newIndex = firstNewIndex + i;
      const slotPosition = this.layoutHelper.calculateSlotPositionFromIndex(newIndex, newCardLength);

      const incomingCard = incomingCards[i];
      incomingCard.setOriginalPosition(slotPosition.x, slotPosition.y);
      incomingCard.setOriginalDepth(this.cardsDepth + newIndex);

      this.interactionManager.attachListeners(this, incomingCard);
      this.cards.push(incomingCard);
      this.addAt(incomingCard, newIndex);
    }

    // Outside the left edge of the screen, in the space of the hand
    const fromX = -(this.x / this.scaleX) - CARD_WIDTH;

    const onCompleteAnimation = () => this.updateCards();
    this.animator.animateIncomingCards(fromX, this.cards, incomingCards, onCompleteAnimation);
  }

  /** Puts the cards in their slots without animating them: they were not received now (VIEW-8). */
  public restoreCards(...restoredCards: CardView[]) {
    const totalCards = this.cards.length + restoredCards.length;

    for (const restoredCard of restoredCards) {
      const index = this.cards.length;
      const slotPosition = this.layoutHelper.calculateSlotPositionFromIndex(index, totalCards);

      restoredCard.setOriginalPosition(slotPosition.x, slotPosition.y);
      restoredCard.setOriginalDepth(this.cardsDepth + index);
      restoredCard.setPosition(slotPosition.x, slotPosition.y);

      this.interactionManager.attachListeners(this, restoredCard);
      this.cards.push(restoredCard);
      this.addAt(restoredCard, index);
    }
  }

  public removeCard(card: CardView) {
    if (!this.cards.includes(card)) return;
    this.interactionManager.deattachListeners(this, card);
    card.setScrollFactor(1);

    const index = this.cards.indexOf(card);
    if (this.hoverIndex == index) {
      this.hoverIndex = NONE_CARD_IS_HOVER;
    }

    this.cards.splice(index, 1);
    this.remove(card, false);
    this.updateCards();
  }

  public clearCards() {
    [...this.cards].forEach((card) => this.removeCard(card));
  }

  public updateCards() {
    const cardLength = this.cards.length;

    for (let i = 0; i < this.cards.length; i++) {
      const position = this.layoutHelper.calculateSlotPositionFromIndex(i, cardLength);

      const cardView = this.cards[i];
      const newDepth = this.cardsDepth + i;
      cardView.setDepth(newDepth);
      cardView.setOriginalDepth(newDepth);
      cardView.setOriginalPosition(position.x, position.y);
      this.animator.sliceCard(cardView, position.x, position.y);
    }
  }

  public onHoverCard(hoverCard: CardView) {
    if (!this.cardListenersEnabled) return;
    this.animator.animateHandExpansion(this, HAND_EXPANDED_HIDDEN_RATIO);

    const hoverIndex = this.cards.indexOf(hoverCard);
    if (hoverIndex != -1 && (this.hoverIndex === NONE_CARD_IS_HOVER || this.hoverIndex !== hoverIndex)) {
      this.hoverIndex = hoverIndex;
      this.sliceCardsToShowHoverIndex();
    }
  }

  public onUnhoverCard(unhoverCard: CardView) {
    if (!this.cardListenersEnabled) return;
    this.animator.animateHandExpansion(this, HAND_RESTING_HIDDEN_RATIO);

    const unhoverIndex = this.cards.indexOf(unhoverCard);
    if (this.hoverIndex === unhoverIndex) {
      this.hoverIndex = NONE_CARD_IS_HOVER;
      this.sliceCardsToShowHoverIndex();
    }
  }

  /** The pointer left the game without a `pointerout` reaching the card, so it is sent by hand and the hand is lowered (VIEW-66). */
  public restCards() {
    if (!this.cardListenersEnabled) return;
    const hoveredCard = this.cards[this.hoverIndex];
    hoveredCard?.emit("pointerout");
    this.cardLeftHovered = hoveredCard;
    this.hoverIndex = NONE_CARD_IS_HOVER;
    this.sliceCardsToShowHoverIndex();
    this.animator.animateHandExpansion(this, HAND_RESTING_HIDDEN_RATIO);
  }

  private sliceCardsToShowHoverIndex() {
    const xOffset = this.layoutHelper.calculateXOffsetForSlicedCard(this.cards.length);

    for (let i = 0; i < this.cards.length; i++) {
      const card = this.cards[i];
      const originalPosition = card.getOriginalPosition();
      let { x } = originalPosition;

      if (i > this.hoverIndex) x += xOffset;
      this.animator.sliceCard(card, x, originalPosition.y);
    }
  }

  public getCards() {
    return this.cards;
  }

  /** Whether the card is still shown in the hand: a card dropped on the board or hidden while an action waits is not. */
  public holds(card: CardView): boolean {
    return card.active && card.visible && card.parentContainer === this;
  }

  public hideCards() {
    this.hoverIndex = NONE_CARD_IS_HOVER;
    this.sliceCardsToShowHoverIndex();

    this.animator.animateHandExpansion(this, HAND_DRAGGING_HIDDEN_RATIO, HAND_HIDE_DURATION);
  }

  /** Back to its rest after `hideCards`, wherever the dragged card went (VIEW-32). */
  public showCards() {
    this.animator.animateHandExpansion(this, HAND_RESTING_HIDDEN_RATIO);
  }

  /**
   * Phaser keeps as hovered the card the pointer left the game over, and sends no `pointerover` when it comes back to it,
   * so it is made interactive again once the listeners are on (VIEW-66).
   */
  public enableCardListeners() {
    this.cardListenersEnabled = true;
    const card = this.cardLeftHovered;
    this.cardLeftHovered = undefined;
    if (card?.input?.enabled) {
      card.disableInteractive();
      card.setInteractive();
    }
  }

  public disableCardListeners(sliceCards = true) {
    this.cardListenersEnabled = false;
    this.hoverIndex = NONE_CARD_IS_HOVER;
    if (sliceCards) this.sliceCardsToShowHoverIndex();
  }
}

export default HandView;
import type { GameChange, GameChangeEvent } from '@/core/StoreSystem';
import type Battlefield from '@/domain/Battlefield';
import type { PlayerCode } from '@/domain/Player';
import CardController from '@/controllers/CardController';
import CardViewFactory from '@/controllers/CardViewFactory';
import GlobalCardTooltipView from '@/game/cards/tooltip/GlobalCardTooltipView';
import HandController from '@/controllers/HandController';
import PartyController from '@/controllers/PartyController';
import GameHudView from '@/game/hud/GameHudView';
import AnimationSystem from '@/core/AnimationSystem';
import StoreSystem from '@/core/StoreSystem';
import ResourceSystem from '@/core/ResourceSystem';
import ZoneView from '@/game/zone/ZoneView';
import type ZoneSlotView from '@/game/zone/ZoneSlotView';
import type { CombatantCard } from '@/domain/Card';
import type { DeadlyEquipment, Placement, SlotRef } from '@/domain/Placement';
import ZoneViewFactory from '@/game/zone/ZoneViewFactory';
import ZoneLabelsView from '@/game/zone/ZoneLabelsView';
import Phaser, { Scene } from 'phaser';
import * as Constants from '@/core/Constants';
import { getText } from '@/core/Texts';
import type { TextPart } from '@/core/HudSystem';
import HudSystem from '@/core/HudSystem';
import CameraSystem from '@/core/CameraSystem';
import type { BoardCamera } from '@/core/SettingsSystem';
import { watch } from 'vue';
import KeyboardSystem from '@/core/KeyboardSystem';
import SettingsSystem from '@/core/SettingsSystem';
import { useBoardCamera } from '@/core/cameras/BoardCameraStrategyDispatcher';
import ScenerySystem from '@/core/ScenerySystem';
import type { LayerName } from '@/core/GameLayers';
import { createGameLayers } from '@/core/GameLayers';
import type { BattlefieldParts } from '@/core/ScenerySystem';
import GameResultView from '@/game/result/GameResultView';
import CardClickHandler from '@/core/interactions/CardClickHandler';
import { playCombat } from '@/core/visual_effects/CombatAnimations';
import { describeElimination, findNewlyEliminated, playElimination } from '@/core/visual_effects/Elimination';
import { playDeadlyEquip, playPlacement } from '@/core/visual_effects/Placement';
import { findLeaders, hideLeaders, playLeaderIntro } from '@/core/visual_effects/LeaderIntro';
import type { BoardTurn } from '@/core/visual_effects/TurnNotices';
import { describeNotices, playNotice } from '@/core/visual_effects/TurnNotices';
import SessionSystem from '@/core/SessionSystem';
import { playLoadTransition } from '@/core/visual_effects/LoadTransition';
import { BOARD_ORIGIN_HEIGHT_RATIO, REFERENCE_SCREEN, calculateScreenFit, calculateScreenFixedTransform, toLogicalScreen } from '@/core/cameras/CameraCalculations';

class GameScene extends Scene {
    public camera: Phaser.Cameras.Scene2D.Camera;
    public background: Phaser.GameObjects.Image;

    public readonly cameraSystem: CameraSystem;
    public readonly cardController: CardController;
    public readonly handController: HandController;

    private cardTooltipView: GlobalCardTooltipView;
    private hudView: GameHudView;
    private rejectionText?: TextPart;
    private scenery?: BattlefieldParts;
    private layers = new Map<LayerName, Phaser.GameObjects.Layer>();
    private resultView?: GameResultView;
    private isLeaderIntroPending = false;
    /** The round and the turn of the last board queued, which is what the next one is compared with to announce a change (VIEW-15). */
    private queuedTurn: BoardTurn = {};
    private battlefieldContainer: Phaser.GameObjects.Container;
    private zoneLabels?: ZoneLabelsView;
    /** The turn of the board being shown, which the mark of who plays next follows (VIEW-51). */
    private shownPlayerWithTurn?: PlayerCode;
    /** The board being shown, which can be behind the state while the animations of earlier events play (CON-12). */
    private shownBattlefield?: Battlefield;
    public zones: ZoneView[];

    private readonly storeChangeHandlers: Record<GameChange, (event: GameChangeEvent) => void> = {
        GAME_UPDATED: (event) => this.queueZones(event),
        HAND_RESTORED: () => this.renderHand(),
        HAND_CHANGED: () => this.syncHand(),
        GAME_ENDED: () => this.queueResult()
    };

    public constructor() {
        super('Game');

        this.cameraSystem = new CameraSystem();

        this.cardController = new CardController((key) => this.showRejection(key));
        this.handController = new HandController(this);
    }

    public init() {
        const { width, height } = REFERENCE_SCREEN;
        this.layers = createGameLayers(this);
        this.battlefieldContainer = this.add.container(width / 2, height * BOARD_ORIGIN_HEIGHT_RATIO);
        this.getLayer('BOARD').add(this.battlefieldContainer);
        this.cardTooltipView = new GlobalCardTooltipView(this);

        this.cameraSystem.initialize(this);
        useBoardCamera(SettingsSystem.boardCamera.value);
        this.setupBattlefieldCamera();

        this.handController.init();
    }

    public create() {
        AnimationSystem.enqueue(() => playLoadTransition(this));
        this.input.dragDistanceThreshold = Constants.DRAG_DISTANCE_THRESHOLD;
        this.input.dragTimeThreshold = Constants.DRAG_TIME_THRESHOLD;
        this.input.setPollAlways();

        HudSystem.show();
        this.hudView = new GameHudView(this, {
            onPassTurn: () => this.cardController.passTurn(),
            onSurrender: () => this.cardController.surrender(),
            onLeave: () => this.leaveGame()
        });
        this.events.once(Phaser.Scenes.Events.SHUTDOWN, () => this.destroyHudAndResult());
        this.renderAll();
        this.queuedTurn = { round: StoreSystem.getRound(), playerWithTurn: StoreSystem.getPlayerWithTurn()?.code };
        this.isLeaderIntroPending = false;
        if (SessionSystem.takeLeaderIntro()) {
            this.queueLeaderIntro();
        }
        this.resultView = undefined;
        if (StoreSystem.getResult()) {
            this.showResult();
        }

        this.scale.on(Phaser.Scale.Events.RESIZE, this.onResize, this);
        this.events.once(Phaser.Scenes.Events.SHUTDOWN, () => this.scale.off(Phaser.Scale.Events.RESIZE, this.onResize, this));

        const stopListening = StoreSystem.onChange((event) => this.storeChangeHandlers[event.change](event));
        this.events.once(Phaser.Scenes.Events.SHUTDOWN, stopListening);
        const stopWatchingCamera = watch(SettingsSystem.boardCamera, (camera) => this.queueBoardCamera(camera));
        this.events.once(Phaser.Scenes.Events.SHUTDOWN, stopWatchingCamera);
        this.events.once(Phaser.Scenes.Events.SHUTDOWN, () => AnimationSystem.clear());
    }

    /**
     * A camera chosen in the settings waits for the animations that are playing, and then the board being shown is drawn again
     * with it and framed again, which loses a pan or a zoom of the player (VIEW-57).
     */
    private queueBoardCamera(camera: BoardCamera) {
        AnimationSystem.enqueue(async () => {
            useBoardCamera(camera);
            this.renderZones(this.shownBattlefield, this.shownPlayerWithTurn);
            this.setupBattlefieldCamera();
        });
    }

    private setupBattlefieldCamera() {
        const { width, height } = REFERENCE_SCREEN;
        this.cameraSystem.setupBattlefieldCamera(width / 2, height / 2, this.battlefieldContainer);
    }

    /** The hand, the HUD and the panel follow the screen on their own every frame, but the camera has to frame the board again (VIEW-24). */
    private onResize() {
        this.cameraSystem.fitToScreen();
    }

    /** The leaders are placed one after the other before anything else is animated, and the first cards wait for them (VIEW-12, VIEW-8). */
    private queueLeaderIntro() {
        const playerOrder = StoreSystem.getZones().map((zone) => zone.owner.code);
        const leaders = findLeaders(this.zones, playerOrder);
        hideLeaders(leaders);

        this.isLeaderIntroPending = true;
        this.showZoneLabels();
        AnimationSystem.enqueue(async () => {
            await playLeaderIntro(this, leaders);
            this.isLeaderIntroPending = false;
            this.showZoneLabels();
        });
    }

    private syncHand() {
        if (this.isLeaderIntroPending) {
            AnimationSystem.enqueue(async () => this.handController.syncCards(StoreSystem.getPlayerHand()));
        } else {
            this.handController.syncCards(StoreSystem.getPlayerHand());
        }
    }

    private renderAll() {
        this.renderHand();
        this.renderZones();
    }

    private renderHand() {
        this.handController.restoreCards(StoreSystem.getPlayerHand());
    }

    /** The board of an event is drawn when the animations of the earlier events end, so each state is shown in order (CON-12, UI-4). */
    private queueZones({ snapshot, combat, placement }: GameChangeEvent) {
        if (combat) {
            AnimationSystem.enqueue(() => playCombat(this, combat));
        }

        const deadlyEquipment = placement?.deadlyEquipment;
        if (deadlyEquipment) {
            AnimationSystem.enqueue(() => this.playEquipmentDeath(deadlyEquipment));
        }

        AnimationSystem.enqueue(() => this.drawBoardOfEvent(snapshot.battlefield, snapshot.playerWithTurn, placement));

        const next = { round: snapshot.round, playerWithTurn: snapshot.playerWithTurn };
        const players = snapshot.zones.map((zone) => zone.owner);
        for (const text of describeNotices(this.queuedTurn, next, StoreSystem.getPlayer().code, players)) {
            AnimationSystem.enqueue(() => playNotice(this, text));
        }
        this.queuedTurn = next;
    }

    /** The card that died with its equipment is only on the board as it was before the event, which is the one drawn while this plays (VIEW-36). */
    private async playEquipmentDeath({ slot, piece }: DeadlyEquipment) {
        const slotView = this.slotOf(slot);
        const before = slotView?.getCombatant()?.combatant;
        if (!slotView || !before) {
            return;
        }

        CardClickHandler.cancelTargeting();
        const dyingCard = before.equippedWith(piece) as CombatantCard;
        slotView.replaceDyingCard(CardViewFactory.createCombatantView(this, dyingCard));
        await playDeadlyEquip(this, slotView, before);
    }

    /**
     * Draws the board of an event. The cards it put in their slots settle (VIEW-35, VIEW-36), a zone it eliminated fades in its dark red,
     * and its notice follows unless it ended the game (VIEW-11).
     */
    private async drawBoardOfEvent(battlefield: Battlefield, playerWithTurn: PlayerCode | undefined, placement: Placement | undefined) {
        const aliveBefore = this.zones.filter((zoneView) => zoneView.zone.owner.isAlive).map((zoneView) => zoneView.zone.owner.code);
        const equippedBefore = placement?.equipped && this.combatantOf(placement.equipped);
        this.renderZones(battlefield, playerWithTurn);

        if (placement) {
            await playPlacement(this, placement, equippedBefore);
        }

        const eliminated = findNewlyEliminated(aliveBefore, this.zones);
        if (eliminated.length === 0) {
            return;
        }

        const endsTheGame = this.zones.filter((zoneView) => zoneView.zone.owner.isAlive).length <= 1;
        const localPlayer = StoreSystem.getPlayer().code;
        const notices = endsTheGame ? [] : eliminated.map((zoneView) => describeElimination(zoneView.zone.owner, localPlayer));
        await playElimination(this, eliminated, notices);
    }

    /** The result covers the board only after the last animation, so it does not hide it (WIN-4). */
    private queueResult() {
        AnimationSystem.enqueue(async () => this.showResult());
    }

    private renderZones(
        battlefield: Battlefield = StoreSystem.getBattlefield(),
        playerWithTurn: PlayerCode | undefined = StoreSystem.getPlayerWithTurn()?.code
    ) {
        CardClickHandler.cancelTargeting();
        this.zones = [];
        this.zoneLabels = undefined;
        this.shownBattlefield = battlefield;
        this.shownPlayerWithTurn = playerWithTurn;
        this.battlefieldContainer.removeAll(true);

        this.scenery?.surroundings.destroy();
        this.scenery?.darkening?.destroy();
        this.scenery = ScenerySystem.createBattlefield(this, { battlefield });
        this.battlefieldContainer.add(this.scenery.table.container);

        const zoneViews = ZoneViewFactory.createAllZoneViews(this, battlefield, playerWithTurn);
        ResourceSystem.trackBoard(zoneViews.flatMap((zoneView) => this.combatantsOf(zoneView)).map((combatant) => combatant.getImage()));
        for (const zoneView of zoneViews) {
            zoneView.applyScale(this.screenUnitsPerPixel());
            this.zones.push(zoneView);
            this.battlefieldContainer.add(zoneView);
            this.showCombatants(zoneView);
        }

        this.showZoneLabels();
    }

    /** The name of each zone, the health bar of its leader and who plays next are always drawn, around the zones (VIEW-49, VIEW-50, VIEW-51). */
    private showZoneLabels() {
        this.zoneLabels?.destroy();

        const labels = new ZoneLabelsView(this, this.zones, this.shownPlayerWithTurn, !this.isLeaderIntroPending);
        labels.applyScale(this.screenUnitsPerPixel());
        this.battlefieldContainer.add(labels);
        this.zoneLabels = labels;
    }

    /** Units of the board for one px on the screen at the reference size: what keeps its size on the screen at any zoom is scaled by it (VIEW-24). */
    public screenUnitsPerPixel(): number {
        return calculateScreenFit(this.scale) / this.cameraSystem.getCamera().zoom;
    }

    /** The combatant a slot of the board being shown holds, as the state describes it. */
    private combatantOf(ref: SlotRef) {
        return this.slotOf(ref)?.zoneSlot.combatant ?? undefined;
    }

    private slotOf(ref: SlotRef): ZoneSlotView | undefined {
        const zoneView = this.zones.find((zone) => zone.zone.owner.code === ref.player);

        return zoneView?.getSlotAt(ref.position);
    }

    /** Draws the slot above every other slot of the board, but under the labels, so its card is the one on top (VIEW-4). */
    public raiseSlot(slot: ZoneSlotView) {
        const zoneView = this.zones.find((zone) => zone.getSlots().flat().includes(slot));
        if (!zoneView) {
            return;
        }

        zoneView.raiseSlot(slot);
        this.battlefieldContainer.bringToTop(zoneView);
        this.keepLabelsOnTop();
    }

    /** Puts the slots and the zones back in the order they were drawn in (VIEW-4). */
    public restoreBoardOrder() {
        for (const zoneView of this.zones) {
            zoneView.restoreSlotOrder();
            this.battlefieldContainer.bringToTop(zoneView);
        }

        this.keepLabelsOnTop();
    }

    private keepLabelsOnTop() {
        if (this.zoneLabels) {
            this.battlefieldContainer.bringToTop(this.zoneLabels);
        }
    }

    private combatantsOf(zoneView: ZoneView) {
        return zoneView.getSlots().flat().flatMap((slotView) => slotView.zoneSlot.combatant ?? []);
    }

    private showCombatants(zoneView: ZoneView) {
        for (const slotView of zoneView.getSlots().flat()) {
            const combatant = slotView.zoneSlot.combatant;
            if (combatant) {
                slotView.setCard(CardViewFactory.createCombatantView(this, combatant));
            }
        }
    }

    override update(time: number, delta: number): void {
        super.update(time, delta);
        this.handController.update();
        this.updateLabelScales();
        const canAct = this.cardController.canAct();
        this.hudView.refresh(canAct, canAct && StoreSystem.hasNothingLeftToDo());
    }

    private updateLabelScales() {
        const unitsPerPixel = this.screenUnitsPerPixel();
        if (this.zoneLabels && this.zoneLabels.getUnitsPerPixel() !== unitsPerPixel) {
            this.zoneLabels.applyScale(unitsPerPixel);
        }

        for (const zoneView of this.zones) {
            zoneView.applyScale(unitsPerPixel);
        }
    }

    /** Their listeners of the scene and their layers of the keyboard are taken off when the game ends, so the next one starts with none left. */
    private destroyHudAndResult() {
        this.resultView?.destroy();
        this.hudView.destroy();
        KeyboardSystem.removeLayer('DRAG');
    }

    /** Shows the result over the board, or updates it when the winner arrives (WIN-4). */
    private showResult() {
        const result = StoreSystem.getResult()!;

        if (this.resultView) {
            this.resultView.showResult(result);
        } else {
            this.hudView.closeConfirmDialog();
            this.resultView = new GameResultView(this, result);
        }
    }

    /** A spectator leaves the game and the party (SPEC-3). */
    private async leaveGame() {
        const errorKey = await PartyController.leaveGame();
        if (errorKey) {
            this.showRejection(errorKey);
        }
    }

    /** Shows briefly why the server rejected an action (UI-6). */
    public showRejection(key: string) {
        this.rejectionText?.destroy();

        const screen = toLogicalScreen(this.scale, Constants.RENDER_SCALE);
        const { x, y, scale } = calculateScreenFixedTransform(screen.width, screen.height, this.cameraSystem.getCamera().zoom, Constants.RENDER_SCALE);
        const centerX = x + (screen.width / 2) * scale;
        const message = getText(key);
        const rejectionText = HudSystem.createText(this, { level: 'BODY', color: 'REJECTION_TEXT', text: message });
        const { container, layer } = rejectionText;
        container.setPosition(centerX, y + Constants.REJECTION_MESSAGE_TOP_OFFSET * scale);
        layer.setOrigin(0.5, 0.5);
        container.setScale(scale);
        rejectionText.setScrollFactor(0);
        this.getLayer('NOTICES').add(container);

        this.rejectionText = rejectionText;
        this.time.delayedCall(Constants.REJECTION_MESSAGE_DURATION_MS, () => rejectionText.destroy());
    }

    /** The layer of the canvas where what is drawn at that level goes (VIEW-68). */
    public getLayer(name: LayerName): Phaser.GameObjects.Layer {
        return this.layers.get(name)!;
    }

    public getCardTooltipView(): GlobalCardTooltipView {
        return this.cardTooltipView;
    }
}

export { GameScene }
import type Player from '@/domain/Player';
import type { Point2D, Size2D } from '@/domain/Geometry';
import type { GameScene } from '@/scenes/Game';
import GameHudLayout from '@/game/hud/GameHudLayout';
import type { KeyAnswer, KeyName } from '@/core/KeyboardSystem';
import KeyboardSystem from '@/core/KeyboardSystem';
import SettingsSystem from '@/core/SettingsSystem';
import StoreSystem from '@/core/StoreSystem';
import { getText } from '@/core/Texts';
import type { ButtonRole } from '@/game/hud/HudSkin';
import type { ButtonPart, FocusUnderlinePart, MenuButtonPart, PanelPart, TextPart } from '@/core/HudSystem';
import HudSystem from '@/core/HudSystem';
import * as Constants from '@/core/Constants';
import { toLogicalScreen } from '@/core/cameras/CameraCalculations';
import { paletteFill } from '@/game/utils/Palette';
import EffectSettings from '@/core/EffectSettings';
import { pulseWave } from '@/core/visual_effects/ReadyMarkPulse';

type DialogButton = 'YES' | 'NO';

/** The keys that move the focus between the buttons of the confirmation dialog (UI-32). */
const DIALOG_FOCUS_KEYS: readonly KeyName[] = ['FOCUS_NEXT', 'FOCUS_PREVIOUS', 'ARROW_PREVIOUS', 'ARROW_NEXT'];

type HudCallbacks = {
    onPassTurn: () => void;
    onSurrender: () => void;
    onLeave: () => void;
};

/** Shows the round and whose turn it is (UI-3), and the buttons to pass the turn and to surrender. A spectator gets
 * a button to leave instead (UI-8). Surrendering and leaving ask for confirmation (UI-15). */
class GameHudView {
    private readonly scene: GameScene;
    private layout: GameHudLayout;
    private readonly callbacks: HudCallbacks;
    private readonly turnPanel: PanelPart;
    private readonly turnText: TextPart;
    private readonly passTurnButton: ButtonPart;
    private readonly surrenderButton: ButtonPart;
    private readonly leaveButton: ButtonPart;
    private readonly spectatorLabel: TextPart;
    private readonly menuButton: MenuButtonPart;
    private confirmDialog: Phaser.GameObjects.Container | null = null;
    private dialogButtons = new Map<DialogButton, ButtonPart>();
    private dialogActions = new Map<DialogButton, () => void>();
    private focusUnderline: FocusUnderlinePart | null = null;
    private focusedButton: DialogButton = 'NO';
    private focusedSince = 0;
    private stopListening: () => void = () => undefined;
    private enabled = false;
    private endTurnHovered = false;
    private endTurnPulsing = false;
    private spectator = false;
    private zoom: number;
    private screenSize: Size2D;

    public constructor(scene: GameScene, callbacks: HudCallbacks) {
        this.scene = scene;
        this.zoom = this.cameraZoom();
        this.screenSize = this.currentScreenSize();
        this.layout = this.createLayout(this.zoom);
        this.callbacks = callbacks;

        this.turnPanel = HudSystem.getTurnPanel(scene);
        this.turnPanel.layer.setOrigin(0, 0);
        this.turnText = this.createLabel(this.layout.turnTextPosition(), '');
        this.turnText.layer.setPadding(Constants.HUD_BUTTON_PADDING);

        this.passTurnButton = this.createHudButton(
            'PRIMARY',
            this.layout.passTurnButtonAnchor(),
            getText('ui.game.end_turn'),
            () => this.whenEnabled(callbacks.onPassTurn)
        );

        this.surrenderButton = this.createHudButton(
            'DESTRUCTIVE',
            this.layout.surrenderButtonAnchor(),
            getText('ui.game.surrender'),
            () => this.whenEnabled(this.askToSurrender.bind(this))
        );
        this.surrenderButton.layer.setOrigin(0, 1);

        this.passTurnButton.layer.on('pointerover', () => { this.endTurnHovered = true; });
        this.passTurnButton.layer.on('pointerout', () => { this.endTurnHovered = false; });

        this.leaveButton = this.createHudButton(
            'NEUTRAL',
            this.layout.passTurnButtonAnchor(),
            getText('ui.game.leave'),
            this.askToLeave.bind(this)
        );
        this.leaveButton.container.setVisible(false);

        const spectatorAnchor = this.layout.spectatorLabelAnchor(this.leaveButton.layer.height);
        this.spectatorLabel = HudSystem.getSpectatorLabel(scene);
        this.spectatorLabel.layer.setText(getText('ui.game.spectating'));
        this.spectatorLabel.container.setPosition(spectatorAnchor.x, spectatorAnchor.y);
        this.spectatorLabel.layer.setOrigin(1, 1);
        this.spectatorLabel.container.setVisible(false);

        const buttonSide = this.passTurnButton.layer.height;
        this.menuButton = HudSystem.getMenuButton(scene, buttonSide);
        this.menuButton.layer.on('pointerup', () => SettingsSystem.openMenu());

        for (const element of [
            this.turnPanel, this.turnText, this.passTurnButton, this.surrenderButton, this.spectatorLabel, this.menuButton
        ]) {
            element.setScrollFactor(0);
            scene.getLayer('HUD').add(element.container);
        }
        this.leaveButton.setScrollFactor(0);
        scene.getLayer('HUD').add(this.leaveButton.container);
        this.applyZoom();
        this.listenToPreRender();
        KeyboardSystem.pushLayer('GAME', { onKey: this.onGameKey.bind(this) });
    }

    private createLayout(zoom: number): GameHudLayout {
        return new GameHudLayout(toLogicalScreen(this.scene.scale, Constants.RENDER_SCALE), zoom, Constants.RENDER_SCALE);
    }

    private cameraZoom(): number {
        return this.scene.cameraSystem.getCamera().zoom;
    }

    // The scene events outlive a restart, so the listener goes with the HUD
    private listenToPreRender() {
        const sceneEvents = this.scene.events;
        const onPreRender = this.onPreRender.bind(this);
        sceneEvents.on('prerender', onPreRender);
        this.stopListening = () => sceneEvents.off('prerender', onPreRender);
    }

    private onPreRender() {
        this.blinkFocusUnderline();
        this.followScreen();
    }

    /**
     * The underline of the focused button of the dialog blinks from the moment the focus reached it, and stays still without
     * the effect (VIEW-42). Its opacity is 1 when the focus arrives, down to 0 and back to 1 as a smooth wave every
     * `UNDERLINE_BLINK_PERIOD_MS` (VIEW-60).
     */
    // TODO: review where this calculation should live (here, next to `OptionMenu` or in `core/visual_effects/`)
    // once more than this view blinks an underline.
    private blinkFocusUnderline() {
        const isStill = EffectSettings.pulsesAreStill() || !EffectSettings.plays('NON_ESSENTIAL');
        const elapsedMs = this.scene.time.now - this.focusedSince;
        const phase = (elapsedMs % Constants.UNDERLINE_BLINK_PERIOD_MS) / Constants.UNDERLINE_BLINK_PERIOD_MS;
        const alpha = isStill ? 1 : (1 + Math.cos(2 * Math.PI * phase)) / 2;

        this.focusUnderline?.container.setAlpha(alpha);
    }

    private currentScreenSize(): Size2D {
        const { width, height } = this.scene.scale;
        return { width, height };
    }

    /** The HUD keeps its place and size when the camera zooms and when the window changes size (UI-3, VIEW-24). */
    private followScreen() {
        const zoom = this.cameraZoom();
        const screenSize = this.currentScreenSize();
        const hasSizeChanged = screenSize.width !== this.screenSize.width || screenSize.height !== this.screenSize.height;
        if (zoom === this.zoom && !hasSizeChanged) {
            return;
        }

        this.zoom = zoom;
        this.screenSize = screenSize;
        this.layout = this.createLayout(zoom);
        this.applyZoom();
        if (hasSizeChanged) {
            this.closeConfirmDialog();
        }
    }

    /** The HUD stays at the same place and size on the screen at any zoom (UI-3). */
    private applyZoom() {
        const scale = this.layout.scale();
        const turnPosition = this.layout.turnTextPosition();
        const passTurnPosition = this.layout.passTurnButtonAnchor();
        const surrenderPosition = this.layout.surrenderButtonAnchor();
        const spectatorLabelPosition = this.layout.spectatorLabelAnchor(this.leaveButton.layer.height);
        const menuButtonPosition = this.layout.menuButtonAnchor();

        this.turnPanel.container.setScale(scale).setPosition(turnPosition.x, turnPosition.y);
        this.turnText.container.setScale(scale).setPosition(turnPosition.x, turnPosition.y);
        this.passTurnButton.container.setScale(scale).setPosition(passTurnPosition.x, passTurnPosition.y);
        this.surrenderButton.container.setScale(scale).setPosition(surrenderPosition.x, surrenderPosition.y);
        this.leaveButton.container.setScale(scale).setPosition(passTurnPosition.x, passTurnPosition.y);
        this.menuButton.container.setScale(scale).setPosition(menuButtonPosition.x, menuButtonPosition.y);
        this.spectatorLabel.container.setScale(scale).setPosition(spectatorLabelPosition.x, spectatorLabelPosition.y);
        this.applyDialogZoom();
    }

    private applyDialogZoom() {
        const { x, y, scale } = this.layout.dialogTransform();
        this.confirmDialog?.setPosition(x, y).setScale(scale);
    }

    /** Draws the turn indicator and enables the buttons only when the player can act (UI-4). A spectator only gets
     * the button to leave (UI-8). The end turn button pulses when the player has nothing left to do (VIEW-38). */
    public refresh(canAct: boolean, hasNothingLeftToDo = false) {
        this.refreshTurnText();
        this.refreshRole();
        this.pulseEndTurnButton(hasNothingLeftToDo && !EffectSettings.pulsesAreStill());

        if (canAct === this.enabled) {
            return;
        }

        this.enabled = canAct;
        for (const button of [this.passTurnButton, this.surrenderButton]) {
            button.container.setAlpha(canAct ? 1 : HudSystem.accentAlpha('DISABLED'));
        }
        if (!canAct && !this.spectator) {
            this.closeConfirmDialog();
        }
    }

    public destroy() {
        this.stopListening();
        KeyboardSystem.removeLayer('GAME');
        this.closeConfirmDialog();
        this.turnPanel.destroy();
        this.turnText.destroy();
        this.passTurnButton.destroy();
        this.surrenderButton.destroy();
        this.leaveButton.destroy();
        this.spectatorLabel.destroy();
        this.menuButton.destroy();
    }

    /** The pulse depends only on the clock of the scene, so it goes on in phase after the pointer leaves the button (VIEW-38). */
    private pulseEndTurnButton(pulses: boolean) {
        if (!pulses && !this.endTurnPulsing) {
            return;
        }

        this.endTurnPulsing = pulses;
        if (this.endTurnHovered || HudSystem.underPointerShare(this.passTurnButton) > 0) {
            return;
        }

        const whiteShare = pulses ? Constants.END_TURN_PULSE_WHITE_SHARE * pulseWave(this.scene.time.now, Constants.END_TURN_PULSE_PERIOD_MS) : 0;
        this.passTurnButton.layer.setBackgroundColor(HudSystem.buttonFill('PRIMARY', whiteShare));
    }

    private refreshRole() {
        const spectator = StoreSystem.isPlayerSpectator();
        if (spectator === this.spectator) {
            return;
        }

        this.spectator = spectator;
        this.closeConfirmDialog();
        this.passTurnButton.container.setVisible(!spectator);
        this.surrenderButton.container.setVisible(!spectator);
        this.leaveButton.container.setVisible(spectator);
        this.spectatorLabel.container.setVisible(spectator);
    }

    private refreshTurnText() {
        const round = StoreSystem.getRound();
        const roundLabel = round === undefined ? '' : `${getText('ui.game.round')} ${round}`;

        const playerWithTurn = StoreSystem.getPlayerWithTurn();
        const isOwnTurn = playerWithTurn?.code === StoreSystem.getPlayer().code;
        const turnLabel = this.turnLabel(playerWithTurn, isOwnTurn);

        this.turnText.layer.setText([roundLabel, turnLabel].filter(Boolean).join(Constants.HUD_TURN_SEPARATOR));
        this.turnPanel.layer.setSize(this.turnText.layer.width, this.turnText.layer.height);
        this.turnText.setRole({ level: 'BODY', accent: isOwnTurn ? 'LOCAL_TURN' : undefined });
    }

    private turnLabel(playerWithTurn: Player | undefined, isOwnTurn: boolean): string {
        if (!playerWithTurn) {
            return '';
        }

        return isOwnTurn ? getText('ui.game.your_turn') : `${getText('ui.game.turn_of')} ${playerWithTurn.name}`;
    }

    /** The game layer of the keyboard: Space ends the turn as the button does, holding it down does not repeat it, and Escape opens
     * the menu, which a spectator uses too (UI-32, UI-36). */
    private onGameKey(event: KeyboardEvent): KeyAnswer {
        const isEndTurn = KeyboardSystem.matches(event, 'END_TURN');
        const isEscape = KeyboardSystem.matches(event, 'ESCAPE');
        if (isEndTurn && !event.repeat && !this.spectator) {
            this.whenEnabled(this.callbacks.onPassTurn);
        }

        if (isEscape) {
            SettingsSystem.openMenu();
        }

        return isEndTurn || isEscape ? 'USED_AND_STOPPED' : 'NOT_USED';
    }

    /** The confirmation dialog takes the keys that move its focus, press a button and decline, and stops every other key (UI-32). */
    private onDialogKey(event: KeyboardEvent): KeyAnswer {
        const answers = new Map<KeyName, () => void>([
            ['CONFIRM', () => this.dialogActions.get(this.focusedButton)?.()],
            ['ESCAPE', () => this.dialogActions.get('NO')?.()]
        ]);
        for (const key of DIALOG_FOCUS_KEYS) {
            answers.set(key, () => this.focusDialogButton(this.focusedButton === 'NO' ? 'YES' : 'NO'));
        }

        const key = [...answers.keys()].find((candidate) => KeyboardSystem.matches(event, candidate));
        if (key) {
            answers.get(key)!();
        }

        return key ? 'USED_AND_STOPPED' : 'NOT_USED';
    }

    private focusDialogButton(button: DialogButton) {
        const target = this.dialogButtons.get(button)!;
        const underlineY = target.container.y + target.layer.height / 2 + Constants.FOCUS_UNDERLINE_DISTANCE;

        this.focusedButton = button;
        this.focusedSince = this.scene.time.now;
        this.focusUnderline?.container.setPosition(target.container.x, underlineY);
        this.focusUnderline?.layer.setSize(target.layer.width, Constants.FOCUS_UNDERLINE_THICKNESS);
        this.focusUnderline?.container.setAlpha(1);
    }

    private whenEnabled(onClick: () => void) {
        if (this.enabled) {
            onClick();
        }
    }

    private createLabel(position: Point2D, text: string): TextPart {
        const label = HudSystem.createText(this.scene, { level: 'BODY', text });
        label.container.setPosition(position.x, position.y);

        return label;
    }

    private createHudButton(role: ButtonRole, anchor: Point2D, label: string, onClick: () => void): ButtonPart {
        const button = HudSystem.createButton(this.scene, { role, text: label });
        button.container.setPosition(anchor.x, anchor.y);
        button.layer.setOrigin(1, 1);
        button.layer.on('pointerup', onClick);

        return button;
    }

    private askToSurrender() {
        this.askToConfirm('ui.game.surrender_confirm', this.callbacks.onSurrender);
    }

    private askToLeave() {
        this.askToConfirm('ui.game.leave_confirm', this.callbacks.onLeave);
    }

    private askToConfirm(textKey: string, onYes: () => void) {
        if (this.confirmDialog) {
            return;
        }

        const dialog = this.layout.confirmDialog();
        const { veil, panel } = dialog;

        const veilColor = paletteFill('SCREEN_VEIL');
        const veilAlpha = Constants.CONFIRM_VEIL_ALPHA;
        const veilShape = this.scene.add.rectangle(0, 0, veil.width, veil.height, veilColor, veilAlpha);
        veilShape.setOrigin(0, 0);
        veilShape.setInteractive();

        const panelPart = HudSystem.createPanel(this.scene, 'HUD');
        panelPart.container.setPosition(panel.x, panel.y);
        panelPart.layer.setSize(panel.width, panel.height);

        const question = this.createLabel(dialog.question, getText(textKey));
        question.layer.setOrigin(0.5);

        this.dialogActions = new Map<DialogButton, () => void>([
            ['YES', () => this.confirm(onYes)],
            ['NO', () => this.closeConfirmDialog()]
        ]);

        const yes = this.createDialogButton(dialog.yes, getText('ui.game.confirm_yes'), this.dialogActions.get('YES')!);

        const no = this.createDialogButton(dialog.no, getText('ui.game.confirm_no'), this.dialogActions.get('NO')!);

        this.dialogButtons = new Map<DialogButton, ButtonPart>([['YES', yes], ['NO', no]]);

        this.focusUnderline = HudSystem.createFocusUnderline(this.scene);
        this.focusUnderline.layer.setOrigin(0.5, 0);

        this.confirmDialog = this.scene.add.container(0, 0, [
            veilShape, panelPart.container, question.container, yes.container, no.container, this.focusUnderline.container
        ]);
        this.confirmDialog.setScrollFactor(0);
        this.scene.getLayer('DIALOGS').add(this.confirmDialog);
        this.focusDialogButton('NO');
        this.applyDialogZoom();
        KeyboardSystem.pushLayer('DIALOG', { onKey: this.onDialogKey.bind(this) });
    }

    private confirm(onYes: () => void) {
        this.closeConfirmDialog();
        onYes();
    }

    private createDialogButton(position: Point2D, label: string, onClick: () => void): ButtonPart {
        const button = this.createHudButton('NEUTRAL', position, label, onClick);
        button.layer.setOrigin(0.5);
        button.setScrollFactor(0);
        return button;
    }

    /** The result closes the dialog without an answer when its veil starts, since a dialog that is not seen would still take the keys (VIEW-23). */
    public closeConfirmDialog() {
        this.confirmDialog?.destroy();
        this.confirmDialog = null;
        KeyboardSystem.removeLayer('DIALOG');
        this.focusUnderline = null;
    }
}

export default GameHudView;

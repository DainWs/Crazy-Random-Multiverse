import type { PaletteColor } from '@/game/utils/Palette';
import * as Constants from '@/core/Constants';

type PanelRole = 'HUD' | 'NOTICE';
type ButtonRole = 'PRIMARY' | 'DESTRUCTIVE' | 'NEUTRAL';
type TextLevel = 'TITLE' | 'BODY' | 'LABEL' | 'NUMBERS' | 'OVERLAY';
/** The marks of the board the HUD draws over the slots (VIEW-58), each one a kind of drawing. */
type MarkKind =
  | 'OWN_ZONE'
  | 'OWN_ZONE_LINES'
  | 'READY'
  | 'TURN'
  | 'TURN_CROWN'
  | 'SOURCE'
  | 'VALID'
  | 'INVALID'
  | 'FORBIDDEN_ICON'
  | 'ELIMINATED';

type AccentRole = 'LOCAL_TURN' | 'NEXT_PLAYER' | 'SPECTATING' | 'POSITIVE' | 'NEGATIVE' | 'DISABLED' | 'FOCUS' | 'ELIMINATED';

type PanelLook = {
  fill: PaletteColor;
  fillAlpha: number;
  border: PaletteColor | null;
  borderWidth: number;
};

type ButtonLook = {
  fill: PaletteColor;
  fillUnderPointer: PaletteColor;
  border: PaletteColor | null;
  text: PaletteColor;
};

/** The line around the letters of a text that is drawn over the board, where no panel is behind it. */
type OutlineLook = {
  color: PaletteColor;
  thickness: number;
};

type TextLook = {
  fontFamily: string;
  fontSize: string;
  fontStyle?: string;
  color: PaletteColor;
  outline?: OutlineLook;
};

/** The colors of a mark: its line or frame, and the fill or disc it has, when it has one. */
type MarkLook = {
  color: PaletteColor;
  fill?: PaletteColor;
};

type AccentLook = {
  color: PaletteColor;
  alpha: number;
};

/** The pieces the whole HUD is drawn with (`FX-17`). A skin is one more object of this type. */
type HudSkin = {
  panels: Map<PanelRole, PanelLook>;
  buttons: Map<ButtonRole, ButtonLook>;
  texts: Map<TextLevel, TextLook>;
  accents: Map<AccentRole, AccentLook>;
  marks: Map<MarkKind, MarkLook>;
};

const DEFAULT_FONT_FAMILY = Constants.UI_FONT_FAMILY;

const NEUTRAL_BUTTON_LOOK: ButtonLook = { fill: 'HUD_BUTTON', fillUnderPointer: 'HUD_BUTTON_HOVER', border: null, text: 'HUD_TEXT' };
const PRIMARY_BUTTON_LOOK: ButtonLook = { fill: 'HUD_BUTTON_PRIMARY', fillUnderPointer: 'HUD_BUTTON_PRIMARY_HOVER', border: null, text: 'HUD_TEXT' };
const DESTRUCTIVE_BUTTON_LOOK: ButtonLook = { fill: 'HUD_BUTTON', fillUnderPointer: 'HUD_BUTTON_DESTRUCTIVE_HOVER', border: null, text: 'HUD_TEXT' };

const DEFAULT_HUD_SKIN: HudSkin = {
  panels: new Map<PanelRole, PanelLook>([
    ['HUD', { fill: 'PANEL_FILL', fillAlpha: 1, border: 'PANEL_BORDER', borderWidth: Constants.CONFIRM_DIALOG_BORDER_WIDTH }],
    ['NOTICE', { fill: 'PANEL_FILL', fillAlpha: Constants.GAME_RESULT_PANEL_ALPHA, border: null, borderWidth: 0 }]
  ]),
  buttons: new Map<ButtonRole, ButtonLook>([
    ['PRIMARY', PRIMARY_BUTTON_LOOK],
    ['DESTRUCTIVE', DESTRUCTIVE_BUTTON_LOOK],
    ['NEUTRAL', NEUTRAL_BUTTON_LOOK]
  ]),
  texts: new Map<TextLevel, TextLook>([
    ['TITLE', { fontFamily: DEFAULT_FONT_FAMILY, fontSize: Constants.TEXT_SIZE_TITLE, fontStyle: 'bold', color: 'HUD_TEXT' }],
    ['BODY', { fontFamily: DEFAULT_FONT_FAMILY, fontSize: Constants.TEXT_SIZE_BODY, color: 'HUD_TEXT' }],
    ['LABEL', { fontFamily: DEFAULT_FONT_FAMILY, fontSize: Constants.TEXT_SIZE_LABEL, color: 'HUD_TEXT' }],
    ['NUMBERS', { fontFamily: DEFAULT_FONT_FAMILY, fontSize: Constants.TEXT_SIZE_NUMBERS, fontStyle: 'bold', color: 'HUD_TEXT' }],
    [
      'OVERLAY',
      {
        fontFamily: DEFAULT_FONT_FAMILY,
        fontSize: Constants.TEXT_SIZE_BODY,
        color: 'HUD_TEXT',
        outline: { color: 'TEXT_OUTLINE', thickness: Constants.OVERLAY_TEXT_OUTLINE_THICKNESS }
      }
    ]
  ]),
  accents: new Map<AccentRole, AccentLook>([
    ['LOCAL_TURN', { color: 'HUD_TEXT_LOCAL_TURN', alpha: 1 }],
    ['NEXT_PLAYER', { color: 'ZONE_NEXT_LABEL', alpha: 1 }],
    ['SPECTATING', { color: 'HUD_SPECTATOR_TEXT', alpha: 1 }],
    ['POSITIVE', { color: 'RESULT_VICTORY', alpha: 1 }],
    ['NEGATIVE', { color: 'RESULT_DEFEAT', alpha: 1 }],
    ['DISABLED', { color: 'HUD_TEXT', alpha: Constants.HUD_DISABLED_ALPHA }],
    ['FOCUS', { color: 'HUD_FOCUS', alpha: 1 }],
    ['ELIMINATED', { color: 'ELIMINATED_LABEL', alpha: 1 }]
  ]),
  marks: new Map<MarkKind, MarkLook>([
    ['OWN_ZONE', { color: 'SLOT_OWN_BORDER', fill: 'SLOT_OWN_TINT' }],
    ['OWN_ZONE_LINES', { color: 'OWN_ZONE_LINES' }],
    ['READY', { color: 'MARK_READY' }],
    ['TURN', { color: 'MARK_TURN_GLOW' }],
    ['TURN_CROWN', { color: 'MARK_TURN_GLOW', fill: 'TURN_CROWN_DISC' }],
    ['SOURCE', { color: 'MARK_SOURCE' }],
    ['VALID', { color: 'MARK_VALID' }],
    ['INVALID', { color: 'MARK_INVALID' }],
    ['FORBIDDEN_ICON', { color: 'MARK_INVALID', fill: 'FORBIDDEN_ICON_DISC' }],
    ['ELIMINATED', { color: 'ELIMINATED_VEIL_BORDER', fill: 'ELIMINATED_VEIL' }]
  ])
};

export type {
  AccentLook,
  AccentRole,
  ButtonLook,
  ButtonRole,
  HudSkin,
  MarkKind,
  MarkLook,
  OutlineLook,
  PanelLook,
  PanelRole,
  TextLevel,
  TextLook
};
export { DEFAULT_HUD_SKIN };

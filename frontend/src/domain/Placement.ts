import type { EquipmentCard } from "@/domain/Card";
import type { PlayerCode } from "@/domain/Player";
import type { ZonePosition } from "@/domain/Position";

/** A slot of a zone, as an event names it. */
type SlotRef = {
  player: PlayerCode;
  position: ZonePosition;
};

/** The card that received equipment. When it died with it, the piece that killed it: the board of the event no longer has the card (EQUIP-5). */
type EquippedSlot = {
  slot: SlotRef;
  deadlyPiece?: EquipmentCard;
};

/** The cards an event of the board put in their slots: which ones settle (VIEW-35), and which one received equipment (VIEW-36). */
type Placement = {
  settled: SlotRef[];
  equipped?: EquippedSlot;
};

export type { EquippedSlot, Placement, SlotRef };

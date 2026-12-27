import type { EquipmentCard } from "@/domain/Card";
import type { PlayerCode } from "@/domain/Player";
import type { ZonePosition } from "@/domain/Position";

/** A slot of a zone, as an event names it. */
type SlotRef = {
  player: PlayerCode;
  position: ZonePosition;
};

/** The slot of a card that died with the piece of equipment it received, which the board of the event no longer has (EQUIP-5). */
type DeadlyEquipment = {
  slot: SlotRef;
  piece: EquipmentCard;
};

/**
 * The cards an event of the board put in their slots: which ones settle (VIEW-35), and which one received equipment or died with
 * it (VIEW-36).
 */
type Placement = {
  settled: SlotRef[];
  equipped?: SlotRef;
  deadlyEquipment?: DeadlyEquipment;
};

export type { DeadlyEquipment, Placement, SlotRef };

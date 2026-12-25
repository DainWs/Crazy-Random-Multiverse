import type { EventDto } from '@/api/dtos/EventDto';
import type { CancelListenerCallback } from '@/api/models/Listeners';
import type { GameEventCode } from '@/api/models/GameEventCode';
import type { PlayerCode } from '@/domain/Player';
import { toCard, toCardCode } from '@/api/dtos/CardDto';
import { toCombatResult } from '@/api/dtos/CombatResultDto';
import { toGameSnapshot } from '@/api/dtos/GameDto';
import { toPlacement } from '@/api/dtos/PlacementDto';
import { toPlayer } from '@/api/dtos/PlayerDto';
import GameEventFilter from '@/api/GameEventFilter';
import socketEventHandler from '@/api/SocketEventHandler';
import StoreSystem from '@/core/StoreSystem';

/** The events whose source card leaves the hand of its owner (CON-13). */
const PLAYED_CARD_EVENT_CODES: readonly GameEventCode[] = ['PLAYER_PUT_CARD', 'PLAYER_EQUIP_CARD'];

const eventFilter = new GameEventFilter(applyEvent);

/** Keeps the game state of the store equal to the one the server sends in every event, as they arrive (CON-10, CON-12). */
const bind = (): CancelListenerCallback => {
  return socketEventHandler.onAnyGameEvent((event) => eventFilter.receive(event));
}

/** The user no longer has the game whose events were being applied. */
const reset = (): void => {
  eventFilter.reset();
}

function applyEvent(event: EventDto) {
  const localPlayerCode = StoreSystem.getUser().code;
  const snapshot = toGameSnapshot(event.details.game, localPlayerCode);
  const combat = event.code === 'PLAYER_ATTACK_CARD' ? toCombatResult(event.details, snapshot.playerZone.slots.length) : undefined;
  const placement = toPlacement(event.code, event.details, snapshot.playerZone.slots.length);
  StoreSystem.applyGame(snapshot, combat, placement);
  applyHand(event, localPlayerCode);
  applyResult(event);
}

/** Only the events of the local player change their hand: the others never carry a card they could see (CON-13, HAND-3). */
function applyHand(event: EventDto, localPlayerCode: PlayerCode) {
  const { sourcePlayer, sourceCard, targetPlayer, targetCard, hand } = event.details;

  if (event.code === 'GAME_SYNC') {
    StoreSystem.setPlayerHand((hand ?? []).map(toCard));
  } else if (event.code === 'PLAYER_RECEIVE_CARD' && targetCard) {
    StoreSystem.addCardToHand(toCard(targetCard));
  } else if (PLAYED_CARD_EVENT_CODES.includes(event.code) && sourceCard && sourcePlayer?.code === localPlayerCode) {
    StoreSystem.removeCardFromHand(toCardCode(sourceCard.catalogCode));
  } else if (event.code === 'PLAYER_DIE' && targetPlayer?.code === localPlayerCode) {
    StoreSystem.setPlayerHand([]);
  }
}

/** The server decides when the game ends and who wins (WIN-3). */
function applyResult(event: EventDto) {
  const { targetPlayer } = event.details;

  if (event.code === 'GAME_END') {
    StoreSystem.endGame();
  } else if (event.code === 'GAME_END_WITH_WINNER' && targetPlayer) {
    StoreSystem.setWinner(toPlayer(targetPlayer));
  }
}

export { bind, reset };

import type { EventDto } from '@/api/dtos/EventDto';
import type { GameEventCode } from '@/api/models/GameEventCode';
import type { GameCode } from '@/domain/GameConfiguration';

/** The snapshots set the sequence the next events are compared with, instead of being compared (CON-12). */
const SNAPSHOT_EVENT_CODES: readonly GameEventCode[] = ['GAME_SYNC', 'GAME_LOADING'];

/** The first event of a game (CON-9). */
const FIRST_SEQUENCE = 1;

/** Applies the events of a game as they arrive, except the ones its state already reflects (CON-12). */
class GameEventFilter {
  private readonly apply: (event: EventDto) => void;

  private gameCode: GameCode | undefined;
  private lastSequence: number;

  public constructor(apply: (event: EventDto) => void) {
    this.apply = apply;
    this.lastSequence = 0;
  }

  public receive(event: EventDto): void {
    const sequence = event.sequence;

    if (sequence === undefined) {
      // Only the channels outside the contract send events without it, and they cannot be compared
      this.apply(event);
    } else if (this.isNew(event, sequence)) {
      this.gameCode = event.details.game.code;
      this.lastSequence = sequence;
      this.apply(event);
    }
  }

  private isNew(event: EventDto, sequence: number): boolean {
    if (SNAPSHOT_EVENT_CODES.includes(event.code)) {
      return true;
    }

    // A late event of a game the user left must not bring it back
    if (event.details.game.code !== this.gameCode) {
      return sequence === FIRST_SEQUENCE;
    }

    return sequence > this.lastSequence;
  }

  public reset(): void {
    this.gameCode = undefined;
    this.lastSequence = 0;
  }
}

export default GameEventFilter;

import { beforeEach, describe, expect, it } from 'vitest';
import type { EventDto } from '@/api/dtos/EventDto';
import type { GameEventCode } from '@/api/models/GameEventCode';
import GameEventFilter from '@/api/GameEventFilter';

describe('GameEventFilter', () => {
  const createEvent = (sequence: number | undefined, code: GameEventCode = 'TURN_CHANGE', gameCode = 'game-1'): EventDto => {
    return { code, sequence, details: { game: { code: gameCode, zones: [] } } };
  };

  let applied: EventDto[];
  let filter: GameEventFilter;

  const appliedSequences = () => {
    return applied.map((event) => event.sequence);
  };
  const appliedGames = () => {
    return applied.map((event) => event.details.game.code);
  };

  beforeEach(() => {
    applied = [];
    filter = new GameEventFilter((event) => applied.push(event));
  });

  describe('receive', () => {
    // CON-12
    it('applies the events in the order they arrive', () => {
      filter.receive(createEvent(1));
      filter.receive(createEvent(2));

      expect(appliedSequences()).toEqual([1, 2]);
    });

    // CON-12
    it('applies an event without waiting for a missing one', () => {
      filter.receive(createEvent(1));

      filter.receive(createEvent(3));

      expect(appliedSequences()).toEqual([1, 3]);
    });

    // CON-12
    it('discards an event older than the last one', () => {
      filter.receive(createEvent(1));
      filter.receive(createEvent(3));

      filter.receive(createEvent(2));

      expect(appliedSequences()).toEqual([1, 3]);
    });

    // CON-12
    it('discards an event that was already applied', () => {
      filter.receive(createEvent(1));

      filter.receive(createEvent(1));

      expect(appliedSequences()).toEqual([1]);
    });

    it('applies an event without sequence', () => {
      filter.receive(createEvent(undefined));

      expect(appliedSequences()).toEqual([undefined]);
    });
  });

  describe('with snapshots', () => {
    // CON-12
    it.each<{ code: GameEventCode }>([{ code: 'GAME_SYNC' }, { code: 'GAME_LOADING' }])('applies $code of a new game', ({ code }) => {
      filter.receive(createEvent(5, code));

      expect(appliedSequences()).toEqual([5]);
    });

    // CON-12
    it('discards the events not greater than the snapshot', () => {
      filter.receive(createEvent(5, 'GAME_SYNC'));

      filter.receive(createEvent(3));
      filter.receive(createEvent(5));

      expect(appliedSequences()).toEqual([5]);
    });

    // CON-12
    it('applies the events after the snapshot', () => {
      filter.receive(createEvent(5, 'GAME_SYNC'));

      filter.receive(createEvent(6));

      expect(appliedSequences()).toEqual([5, 6]);
    });

    // CON-12
    it('applies a snapshot that arrives again', () => {
      filter.receive(createEvent(5, 'GAME_SYNC'));

      filter.receive(createEvent(5, 'GAME_SYNC'));

      expect(appliedSequences()).toEqual([5, 5]);
    });
  });

  describe('with another game', () => {
    // CON-9
    it('starts over at sequence 1', () => {
      filter.receive(createEvent(1));
      filter.receive(createEvent(2));

      filter.receive(createEvent(1, 'GAME_CREATED', 'game-2'));

      expect(appliedGames()).toEqual(['game-1', 'game-1', 'game-2']);
    });

    // CON-12
    it('discards an event that is not its first one', () => {
      filter.receive(createEvent(1));

      filter.receive(createEvent(2, 'TURN_CHANGE', 'game-2'));

      expect(appliedGames()).toEqual(['game-1']);
    });

    // CON-12
    it('continues from the sequence of its snapshot', () => {
      filter.receive(createEvent(1));

      filter.receive(createEvent(7, 'GAME_SYNC', 'game-2'));
      filter.receive(createEvent(8, 'TURN_CHANGE', 'game-2'));

      expect(appliedSequences()).toEqual([1, 7, 8]);
    });
  });

  describe('reset', () => {
    // CON-12
    it('discards a late event of the game it followed', () => {
      filter.receive(createEvent(1));

      filter.reset();
      filter.receive(createEvent(2));

      expect(appliedSequences()).toEqual([1]);
    });

    // CON-9
    it('applies the first event of the next game', () => {
      filter.receive(createEvent(1));
      filter.receive(createEvent(2));

      filter.reset();
      filter.receive(createEvent(1, 'GAME_CREATED', 'game-2'));

      expect(appliedGames()).toEqual(['game-1', 'game-1', 'game-2']);
    });
  });
});

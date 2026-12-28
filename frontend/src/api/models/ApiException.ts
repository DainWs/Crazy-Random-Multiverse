import type { InvalidDeckDto } from '@/api/dtos/DeckDto';
import type { ExceptionCodeDto } from '@/api/dtos/ExceptionDto';
import type { Listener } from '@/api/models/Listeners';
import type { DeckRejection } from '@/domain/Deck';
import { toDeckRejection } from '@/api/dtos/DeckDto';
import { notifyListeners } from '@/api/models/Listeners';

const HTTP_BAD_REQUEST = 400;

const EXCEPTION_KEYS = {
  USER_NOT_FOUND: 'exception.user.not_found',
  GAME_NOT_FOUND: 'exception.game.not_found',
  WRONG_GAME: 'exception.access_denied.wrong_game',
  DECK_NOT_FOUND: 'exception.deck.not_found',
  INVALID_DECK: 'exception.deck.invalid',
  SERVER_UNREACHABLE: 'exception.server_unreachable',
  UNEXPECTED: 'exception.unexpected',
} as const;

class ApiException extends Error {
  public readonly key: string;

  public constructor(key: string) {
    super(key);
    this.name = 'ApiException';
    this.key = key;
  }
}

/** The request got no response: the server is down or the network is cut (UI-24). The key is the client's own (CON-18 does not list it). */
class ServerUnreachableError extends ApiException {
  public constructor() {
    super(EXCEPTION_KEYS.SERVER_UNREACHABLE);
    this.name = 'ServerUnreachableError';
  }
}

/** The file of a deck does not follow the format, and the server says what is wrong in it (CON-40). */
class InvalidDeckException extends ApiException {
  public readonly rejection: DeckRejection;

  public constructor(rejection: DeckRejection) {
    super(EXCEPTION_KEYS.INVALID_DECK);
    this.name = 'InvalidDeckException';
    this.rejection = rejection;
  }
}

const sessionExpiredListeners = new Set<Listener<void>>();

/** Called when the server rejects a request because the session no longer exists (USER-8). */
const onSessionExpired = (listener: Listener<void>): (() => void) => {
  sessionExpiredListeners.add(listener);
  return () => sessionExpiredListeners.delete(listener);
};

/** Accepted requests are 2xx and rejected ones are a 400 with an exception key (CON-18); any other status is an unexpected failure. */
const readRejection = async (response: Response): Promise<ExceptionCodeDto | undefined> => {
  if (response.ok) {
    return undefined;
  }

  if (response.status === HTTP_BAD_REQUEST) {
    return await response.json();
  }

  throw new Error(`Unexpected response status ${response.status}`);
};

const checkResponse = async (response: Response): Promise<void> => {
  const rejection = await readRejection(response);
  if (rejection) {
    if (rejection.key === EXCEPTION_KEYS.USER_NOT_FOUND) {
      notifyListeners(sessionExpiredListeners, 'session expired listener', undefined);
    }

    throw toApiException(rejection);
  }
};

function toApiException(rejection: ExceptionCodeDto): ApiException {
  if (isInvalidDeck(rejection)) {
    return new InvalidDeckException(toDeckRejection(rejection));
  }

  return new ApiException(rejection.key);
}

function isInvalidDeck(rejection: ExceptionCodeDto): rejection is InvalidDeckDto {
  return rejection.key === EXCEPTION_KEYS.INVALID_DECK;
}

/** The exception key of a failed request, which is what the player is shown (CON-18, UI-24). */
const toExceptionKey = (error: unknown): string => (error instanceof ApiException ? error.key : EXCEPTION_KEYS.UNEXPECTED);

/** Returns the exception key if the request failed, or undefined if it was accepted. */
const attemptRequest = async (request: () => Promise<void>): Promise<string | undefined> => {
  try {
    await request();
    return undefined;
  } catch (error) {
    return toExceptionKey(error);
  }
};

export {
  ApiException,
  EXCEPTION_KEYS,
  InvalidDeckException,
  ServerUnreachableError,
  attemptRequest,
  checkResponse,
  onSessionExpired,
  readRejection,
  toExceptionKey
};

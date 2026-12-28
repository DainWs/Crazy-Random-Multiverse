import { describe, expect, it } from 'vitest';
import {
  ApiException,
  InvalidDeckException,
  ServerUnreachableError,
  attemptRequest,
  checkResponse,
  onSessionExpired,
  readRejection,
  toExceptionKey
} from '@/api/models/ApiException';
import { vi } from 'vitest';

describe('checkResponse', () => {
  // CON-18
  it('accepts a successful response', async () => {
    const response = { ok: true, status: 200 } as Response;

    await expect(checkResponse(response)).resolves.toBeUndefined();
  });

  it('throws an ApiException for a 400 response', async () => {
    const response = { ok: false, status: 400, json: async () => ({ key: 'exception.party.is_full' }) } as Response;

    await expect(checkResponse(response)).rejects.toThrow(ApiException);
  });

  it('exposes the key of a 400 response', async () => {
    const response = { ok: false, status: 400, json: async () => ({ key: 'exception.party.locked' }) } as Response;

    const error = await checkResponse(response).catch((thrown: unknown) => thrown);

    expect((error as ApiException).key).toBe('exception.party.locked');
  });

  // CON-40
  it('exposes the problems of a rejected deck', async () => {
    const problems = [{ cardCode: '7', cardName: null, reason: 'exception.deck.problem.missing_image' }];
    const body = { key: 'exception.deck.invalid', problems, problemCount: 21 };
    const response = { ok: false, status: 400, json: async () => body } as Response;

    const error = await checkResponse(response).catch((thrown: unknown) => thrown);

    expect((error as InvalidDeckException).rejection).toEqual({
      problems: [{ cardCode: '7', cardName: undefined, reason: 'exception.deck.problem.missing_image' }],
      problemCount: 21
    });
  });

  it('throws a generic error for an unexpected status', async () => {
    const response = { ok: false, status: 500 } as Response;

    await expect(checkResponse(response)).rejects.toThrow('Unexpected response status 500');
  });
});

describe('readRejection', () => {
  // CON-18
  it('returns undefined for a successful response', async () => {
    const response = { ok: true, status: 200 } as Response;

    await expect(readRejection(response)).resolves.toBeUndefined();
  });

  it('returns the key of a 400 response', async () => {
    const response = { ok: false, status: 400, json: async () => ({ key: 'exception.party.is_full' }) } as Response;

    await expect(readRejection(response)).resolves.toEqual({ key: 'exception.party.is_full' });
  });

  it('throws a generic error for an unexpected status', async () => {
    const response = { ok: false, status: 500 } as Response;

    await expect(readRejection(response)).rejects.toThrow('Unexpected response status 500');
  });
});

describe('onSessionExpired', () => {
  const rejected = (key: string) => ({ ok: false, status: 400, json: async () => ({ key }) }) as Response;

  // USER-8
  it('notifies when the server says the session does not exist', async () => {
    const listener = vi.fn();
    const stop = onSessionExpired(listener);

    await checkResponse(rejected('exception.user.not_found')).catch(() => undefined);
    stop();

    expect(listener).toHaveBeenCalledTimes(1);
  });

  it('does not notify for any other rejection', async () => {
    const listener = vi.fn();
    const stop = onSessionExpired(listener);

    await checkResponse(rejected('exception.party.is_full')).catch(() => undefined);
    stop();

    expect(listener).not.toHaveBeenCalled();
  });
});

describe('toExceptionKey', () => {
  // CON-18, UI-24
  it.each([
    { description: 'a rejection', error: new ApiException('exception.party.locked'), expected: 'exception.party.locked' },
    { description: 'no response', error: new ServerUnreachableError(), expected: 'exception.server_unreachable' },
    { description: 'any other failure', error: new Error('boom'), expected: 'exception.unexpected' }
  ])('returns the key of $description', ({ error, expected }) => {
    expect(toExceptionKey(error)).toBe(expected);
  });
});

describe('attemptRequest', () => {
  it('returns undefined when the request is accepted', async () => {
    expect(await attemptRequest(async () => undefined)).toBeUndefined();
  });

  it('returns the key when the request fails', async () => {
    const rejected = () => Promise.reject(new ApiException('exception.party.is_full'));

    expect(await attemptRequest(rejected)).toBe('exception.party.is_full');
  });
});

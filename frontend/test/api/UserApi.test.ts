import { beforeEach, describe, expect, it, vi } from 'vitest';
import { register, findAccount, updateAccount, createParty, joinParty, getPartyList } from '@/api/UserApi';
import User from '@/domain/User';
import { ApiException } from '@/api/models/ApiException';
import Party from '@/domain/Party';

describe('UserApi', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('register creates user from POST response', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({ id: 'usr-1', username: 'PlayerOne', ai: false })
    } as Response);

    const user = await register();

    expect(fetch).toHaveBeenCalledWith('/register', { method: 'POST' });
    expect(user).toBeInstanceOf(User);
    expect(user.code).toBe('usr-1');
    expect(user.name).toBe('PlayerOne');
  });

  // CON-18
  it('findAccount returns undefined when the user is not found', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: false,
      status: 400,
      json: async () => ({ key: 'exception.user.not_found' })
    } as Response);

    await expect(findAccount()).resolves.toBeUndefined();
  });

  it('findAccount throws the key of any other rejection', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: false,
      status: 400,
      json: async () => ({ key: 'exception.request.malformed' })
    } as Response);

    await expect(findAccount()).rejects.toThrow(new ApiException('exception.request.malformed'));
  });

  it('findAccount fetches user profile', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({ id: 'usr-3', username: 'Existing', ai: false })
    } as Response);

    const user = await findAccount();

    expect(fetch).toHaveBeenCalledWith('/user');
    expect(user?.code).toBe('usr-3');
  });

  it('updateAccount sends PUT request with UserDto', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({ ok: true } as Response);
    const user = new User('usr-4', 'UpdatedName');

    await updateAccount(user);

    expect(fetchSpy).toHaveBeenCalledWith('/user', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ id: 'usr-4', username: 'UpdatedName', ai: false }),
    });
  });

  it('createParty creates and returns a Party', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        code: 'party-1',
        name: 'My Party',
        gameMode: 'CLASSIC',
        userCount: 1,
        maxUsers: 4,
        owner: { id: 'usr-1', username: 'One', ai: false },
        users: [{ id: 'usr-1', username: 'One', ai: false }],
      })
    } as Response);

    const party = await createParty();

    expect(party).toBeInstanceOf(Party);
    expect(party.code).toBe('party-1');
    expect(party.users).toEqual([new User('usr-1', 'One')]);
    expect(fetchSpy).toHaveBeenCalledWith('/party', expect.objectContaining({
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
    }));
  });

  it('joinParty encodes party code and returns Party', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        code: 'party+123',
        name: 'Joined Party',
        gameMode: 'CLASSIC',
        userCount: 2,
        maxUsers: 4,
        owner: { id: 'usr-1', username: 'One', ai: false },
        users: [{ id: 'usr-1', username: 'One', ai: false }, { id: 'usr-2', username: 'Two', ai: false }],
      })
    } as Response);

    const party = await joinParty('party+123');

    expect(fetch).toHaveBeenCalledWith(expect.stringMatching(/\/party\/.*\/join/), { method: 'POST' });
    expect(party.code).toBe('party+123');
  });

  it('getPartyList maps parties list to minimal party entities', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        parties: [
          {
            code: 'p1',
            name: 'Party 1',
            gameMode: 'CLASSIC',
            userCount: 2,
            maxUsers: 4,
            owner: { id: 'usr-1', username: 'One', ai: false },
            users: [{ id: 'usr-1', username: 'One', ai: false }, { id: 'usr-2', username: 'Two', ai: false }],
          }
        ]
      })
    } as Response);

    const parties = await getPartyList();

    expect(fetch).toHaveBeenCalledWith('/party/list');
    expect(parties).toHaveLength(1);
    expect(parties[0].code).toBe('p1');
    expect(parties[0].users).toHaveLength(0); // toMinimalParty does not populate users list
  });
});

import { beforeEach, describe, expect, it, vi } from 'vitest';
import { partyMemberApi, partyOwnerApi, userApi } from '@/api';
import { ApiException } from '@/api/models/ApiException';
import Party from '@/domain/Party';
import User from '@/domain/User';
import partyController from '@/controllers/PartyController';
import SessionSystem from '@/core/SessionSystem';

vi.mock('@/api', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api')>()),
  userApi: { createParty: vi.fn(), joinParty: vi.fn(), getPartyList: vi.fn() },
  partyMemberApi: { leaveParty: vi.fn() },
  partyOwnerApi: { startPartyGame: vi.fn(), kickoutUser: vi.fn(), updateParty: vi.fn(), addAi: vi.fn() }
}));

describe('PartyController', () => {
  const owner = new User('usr-1', 'One');
  const member = new User('usr-2', 'Two');
  let party: Party;

  const createParty = (overrides: Partial<Party> = {}) => {
    return Object.assign(new Party('party-1'), { owner, userCount: 2, ...overrides });
  };

  beforeEach(() => {
    vi.clearAllMocks();
    party = createParty();
    vi.spyOn(SessionSystem, 'enterParty').mockImplementation(() => undefined);
    vi.spyOn(SessionSystem, 'leaveParty').mockImplementation(() => true);
  });

  describe('createParty', () => {
    // PARTY-1
    it('enters the party the server created', async () => {
      vi.mocked(userApi.createParty).mockResolvedValueOnce(party);

      const errorKey = await partyController.createParty();

      expect(errorKey).toBeUndefined();
      expect(SessionSystem.enterParty).toHaveBeenCalledWith(party);
    });

    // UI-18
    it('returns the key of a rejection', async () => {
      vi.mocked(userApi.createParty).mockRejectedValueOnce(new ApiException('exception.party.user_already_in_party'));

      const errorKey = await partyController.createParty();

      expect(errorKey).toBe('exception.party.user_already_in_party');
      expect(SessionSystem.enterParty).not.toHaveBeenCalled();
    });

    it('returns the unexpected key for any other failure', async () => {
      vi.mocked(userApi.createParty).mockRejectedValueOnce(new Error('Unexpected response status 500'));

      expect(await partyController.createParty()).toBe('exception.unexpected');
    });
  });

  describe('joinParty', () => {
    // PARTY-5
    it('joins with the trimmed code and enters the party', async () => {
      vi.mocked(userApi.joinParty).mockResolvedValueOnce(party);

      await partyController.joinParty('  party-1 ');

      expect(userApi.joinParty).toHaveBeenCalledWith('party-1');
      expect(SessionSystem.enterParty).toHaveBeenCalledWith(party);
    });

    // UI-18
    it('returns the key of a rejection', async () => {
      vi.mocked(userApi.joinParty).mockRejectedValueOnce(new ApiException('exception.party.is_full'));

      expect(await partyController.joinParty('party-1')).toBe('exception.party.is_full');
    });
  });

  describe('loadParties', () => {
    // UI-14
    it('returns the parties of the server', async () => {
      vi.mocked(userApi.getPartyList).mockResolvedValueOnce([party]);

      expect(await partyController.loadParties()).toEqual({ parties: [party] });
    });

    // UI-24
    it('returns the key of a failure and no parties', async () => {
      vi.mocked(userApi.getPartyList).mockRejectedValueOnce(new ApiException('exception.server_unreachable'));

      expect(await partyController.loadParties()).toEqual({ errorKey: 'exception.server_unreachable' });
    });
  });

  describe('getTitle', () => {
    // UI-14, UI-19
    it('writes "Partida de" before the name of the party', () => {
      expect(partyController.getTitle(createParty({ name: 'One' }))).toBe('Partida de One');
    });
  });

  describe('isFull', () => {
    // PARTY-5
    it.each([
      { userCount: 3, maxUsers: 4, expected: false },
      { userCount: 4, maxUsers: 4, expected: true }
    ])('is $expected with $userCount members out of $maxUsers', ({ userCount, maxUsers, expected }) => {
      expect(partyController.isFull(createParty({ userCount, maxUsers }))).toBe(expected);
    });
  });

  describe('getMembers', () => {
    const third = new User('usr-3', 'Three');

    // UI-19, CON-38
    it('puts the owner first and keeps the order the others joined', () => {
      const joined = createParty({ owner: member, users: [owner, member, third] });

      expect(partyController.getMembers(joined)).toEqual([member, owner, third]);
    });
  });

  describe('kickMember', () => {
    // PARTY-6
    it('asks the server to kick the member', async () => {
      vi.mocked(partyOwnerApi.kickoutUser).mockResolvedValueOnce(undefined);

      await partyController.kickMember(party, member);

      expect(partyOwnerApi.kickoutUser).toHaveBeenCalledWith('party-1', 'usr-2');
    });

    // UI-23
    it('returns the key of a rejection', async () => {
      vi.mocked(partyOwnerApi.kickoutUser).mockRejectedValueOnce(new ApiException('exception.party.locked'));

      expect(await partyController.kickMember(party, member)).toBe('exception.party.locked');
    });
  });

  describe('addAi', () => {
    // AI-2
    it('asks the server to add an AI to the party', async () => {
      vi.mocked(partyOwnerApi.addAi).mockResolvedValueOnce(undefined);

      await partyController.addAi(party);

      expect(partyOwnerApi.addAi).toHaveBeenCalledWith('party-1');
    });

    // AI-2, UI-23
    it('returns the key of a rejection', async () => {
      vi.mocked(partyOwnerApi.addAi).mockRejectedValueOnce(new ApiException('exception.party.ai_unavailable'));

      expect(await partyController.addAi(party)).toBe('exception.party.ai_unavailable');
    });
  });

  describe('canSeeAddAi', () => {
    // UI-23
    it.each([
      { condition: 'the owner with AIs', viewer: owner, isAiAvailable: true, expected: true },
      { condition: 'the owner without AIs', viewer: owner, isAiAvailable: false, expected: false },
      { condition: 'another member', viewer: member, isAiAvailable: true, expected: false }
    ])('is $expected for $condition', ({ viewer, isAiAvailable, expected }) => {
      expect(partyController.canSeeAddAi(createParty({ isAiAvailable }), viewer)).toBe(expected);
    });
  });

  describe('canAddAi', () => {
    // UI-23
    it.each([
      { condition: 'a free place', overrides: { userCount: 2, maxUsers: 4 }, expected: true },
      { condition: 'a full party', overrides: { userCount: 4, maxUsers: 4 }, expected: false },
      { condition: 'a locked party', overrides: { userCount: 2, maxUsers: 4, isLocked: true }, expected: false }
    ])('is $expected with $condition', ({ overrides, expected }) => {
      expect(partyController.canAddAi(createParty(overrides))).toBe(expected);
    });
  });

  describe('canChangeCapacity', () => {
    // PARTY-2, UI-16
    it.each([
      { maxUsers: 4, step: 1, overrides: {}, expected: true },
      { maxUsers: 4, step: -1, overrides: {}, expected: true },
      { maxUsers: 2, step: -1, overrides: {}, expected: false },
      { maxUsers: 10, step: 1, overrides: {}, expected: false },
      { maxUsers: 4, step: 1, overrides: { isLocked: true }, expected: false }
    ])('is $expected to add $step place to $maxUsers with $overrides', ({ maxUsers, step, overrides, expected }) => {
      expect(partyController.canChangeCapacity(createParty({ maxUsers, ...overrides }), step)).toBe(expected);
    });
  });

  describe('changeCapacity', () => {
    // PARTY-2
    it('sends the new capacity with the mode of the party', async () => {
      vi.mocked(partyOwnerApi.updateParty).mockResolvedValueOnce(undefined);

      await partyController.changeCapacity(createParty({ gameMode: 'CLASSIC', maxUsers: 4 }), 2);

      expect(partyOwnerApi.updateParty).toHaveBeenCalledWith(expect.objectContaining({ code: 'party-1', maxUsers: 6, gameMode: 'CLASSIC' }));
    });

    // UI-23
    it('returns the key of a rejection', async () => {
      vi.mocked(partyOwnerApi.updateParty).mockRejectedValueOnce(new ApiException('exception.party.max_users_out_of_range'));

      expect(await partyController.changeCapacity(party, -3)).toBe('exception.party.max_users_out_of_range');
    });
  });

  describe('leaveGame', () => {
    // SPEC-3
    it('leaves the game after the server accepts', async () => {
      vi.spyOn(SessionSystem, 'leaveGame').mockImplementation(() => undefined);
      vi.spyOn(SessionSystem, 'party', 'get').mockReturnValue({ value: party } as typeof SessionSystem.party);
      vi.mocked(partyMemberApi.leaveParty).mockResolvedValueOnce(undefined);

      await partyController.leaveGame();

      expect(partyMemberApi.leaveParty).toHaveBeenCalledWith('party-1');
      expect(SessionSystem.leaveGame).toHaveBeenCalledTimes(1);
    });

    it('stays in the game when the server rejects', async () => {
      vi.spyOn(SessionSystem, 'leaveGame').mockImplementation(() => undefined);
      vi.spyOn(SessionSystem, 'party', 'get').mockReturnValue({ value: party } as typeof SessionSystem.party);
      vi.mocked(partyMemberApi.leaveParty).mockRejectedValueOnce(new ApiException('exception.party.not_found'));

      const errorKey = await partyController.leaveGame();

      expect(errorKey).toBe('exception.party.not_found');
      expect(SessionSystem.leaveGame).not.toHaveBeenCalled();
    });
  });

  describe('leaveParty', () => {
    // PARTY-6
    it('leaves the session party after the server accepts', async () => {
      vi.mocked(partyMemberApi.leaveParty).mockResolvedValueOnce(undefined);

      await partyController.leaveParty(party);

      expect(partyMemberApi.leaveParty).toHaveBeenCalledWith('party-1');
      expect(SessionSystem.leaveParty).toHaveBeenCalledTimes(1);
    });

    it('keeps the party when the server rejects', async () => {
      vi.mocked(partyMemberApi.leaveParty).mockRejectedValueOnce(new ApiException('exception.party.locked'));

      const errorKey = await partyController.leaveParty(party);

      expect(errorKey).toBe('exception.party.locked');
      expect(SessionSystem.leaveParty).not.toHaveBeenCalled();
    });
  });

  describe('startGame', () => {
    // LOAD-1
    it('asks the server to start the game of the party', async () => {
      vi.mocked(partyOwnerApi.startPartyGame).mockResolvedValueOnce(undefined);

      await partyController.startGame(party);

      expect(partyOwnerApi.startPartyGame).toHaveBeenCalledWith('party-1');
    });

    it('returns the key of a rejection', async () => {
      vi.mocked(partyOwnerApi.startPartyGame).mockRejectedValueOnce(new ApiException('exception.party.not_enough_players'));

      expect(await partyController.startGame(party)).toBe('exception.party.not_enough_players');
    });
  });

  describe('canStartGame', () => {
    // UI-20
    it.each([
      { description: 'the owner with enough members', user: owner, overrides: {}, expected: true },
      { description: 'a member who is not the owner', user: member, overrides: {}, expected: false },
      { description: 'the owner of a party with one member', user: owner, overrides: { userCount: 1 }, expected: false },
      // UI-16
      { description: 'the owner of a locked party', user: owner, overrides: { isLocked: true }, expected: false }
    ])('is $expected for $description', ({ user, overrides, expected }) => {
      expect(partyController.canStartGame(createParty(overrides), user)).toBe(expected);
    });
  });
});

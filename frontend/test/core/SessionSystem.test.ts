import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { GameEventListener, Listener, StatusChangeListener } from '@/api/models/Listeners';
import type { ActiveGame } from '@/domain/ActiveGame';
import type { GameSnapshot } from '@/core/StoreSystem';
import { gameEventApi, gameStateApi, socketService, userApi, userEventApi } from '@/api';
import { ServerUnreachableError } from '@/api/models/ApiException';
import Party from '@/domain/Party';
import User from '@/domain/User';
import SessionSystem from '@/core/SessionSystem';
import StoreSystem from '@/core/StoreSystem';

vi.mock('@/api', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api')>()),
  userApi: { findAccount: vi.fn(), register: vi.fn(), onSessionExpired: vi.fn() },
  socketService: { connect: vi.fn(), disconnect: vi.fn(), onStatusChange: vi.fn(), onError: vi.fn() },
  gameEventApi: { onGameApiEvent: vi.fn(), onGameLoading: vi.fn(), onGameSync: vi.fn() },
  gameStateApi: { bind: vi.fn(), reset: vi.fn() },
  userEventApi: { onPartyInfo: vi.fn(), onUserSynced: vi.fn() }
}));

describe('SessionSystem', () => {
  let statusListener: StatusChangeListener;
  let gameListeners: Map<string, GameEventListener>;
  let gameLoadingListener: Listener<ActiveGame>;
  let gameSyncListener: Listener<ActiveGame>;
  let partyListener: (party: Party) => void;
  let syncedListener: () => void;
  let sessionExpiredListener: () => void;
  let socketErrorListener: () => void;

  const registeredUser = new User('usr-1', 'One');
  const createParty = (members: User[] = [registeredUser]) => {
    const party = new Party('party-1');
    party.users = members;
    return party;
  };
  const createLockedParty = (isLocked: boolean) => {
    const party = createParty();
    party.isLocked = isLocked;
    return party;
  };
  const gameEvent = { code: 'GAME_SYNC', details: {} } as never;
  const activeGame: ActiveGame = { gameCode: 'game-1', leaders: [] };
  const createSnapshot = () => ({ gameConfiguration: { gameCode: 'game-1' }, player: { code: 'usr-1' } }) as GameSnapshot;

  /** The notices are module state, and a test may leave some waiting. */
  const dismissAllNotices = () => {
    while (SessionSystem.notice.value) {
      SessionSystem.dismissNotice();
    }
  };

  beforeEach(() => {
    vi.clearAllMocks();
    dismissAllNotices();
    gameListeners = new Map();
    vi.mocked(userApi.findAccount).mockResolvedValue(registeredUser);
    vi.mocked(socketService.onStatusChange).mockImplementation((listener) => {
      statusListener = listener;
      return () => undefined;
    });
    vi.mocked(gameEventApi.onGameApiEvent).mockImplementation((code, listener) => {
      gameListeners.set(code, listener);
      return () => undefined;
    });
    vi.mocked(gameEventApi.onGameLoading).mockImplementation((listener) => {
      gameLoadingListener = listener;
      return () => undefined;
    });
    vi.mocked(gameEventApi.onGameSync).mockImplementation((listener) => {
      gameSyncListener = listener;
      return () => undefined;
    });
    vi.mocked(userEventApi.onPartyInfo).mockImplementation((listener) => {
      partyListener = listener;
      return () => undefined;
    });
    vi.mocked(userApi.onSessionExpired).mockImplementation((listener) => {
      sessionExpiredListener = listener as () => void;
      return () => undefined;
    });
    vi.mocked(socketService.onError).mockImplementation((listener) => {
      socketErrorListener = listener as () => void;
      return () => undefined;
    });
    vi.mocked(userEventApi.onUserSynced).mockImplementation((listener) => {
      syncedListener = listener as () => void;
      return () => undefined;
    });
  });

  // USER-8, UI-10
  // VIEW-12
  describe('leader intro', () => {
    beforeEach(() => {
      SessionSystem.cancelLeaderIntro();
    });

    it('is not requested before the player confirms', () => {
      expect(SessionSystem.takeLeaderIntro()).toBe(false);
    });

    it('is taken once after being requested', () => {
      SessionSystem.requestLeaderIntro();

      expect([SessionSystem.takeLeaderIntro(), SessionSystem.takeLeaderIntro()]).toEqual([true, false]);
    });

    it('is dropped when a new load starts', () => {
      SessionSystem.requestLeaderIntro();

      SessionSystem.cancelLeaderIntro();

      expect(SessionSystem.takeLeaderIntro()).toBe(false);
    });
  });

  describe('expired session', () => {
    const newUser = new User('usr-2', 'Two');

    beforeEach(async () => {
      await SessionSystem.start();
      statusListener('connecting');
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);
      syncedListener();
      vi.mocked(userApi.register).mockResolvedValue(newUser);
    });

    it('goes to the main menu as a new user, and says why', async () => {
      await sessionExpiredListener();

      expect(StoreSystem.getUser()).toBe(newUser);
      expect(SessionSystem.userState.value).toBe('IDLE');
      expect(SessionSystem.party.value).toBeUndefined();
      expect(SessionSystem.notice.value).toEqual({ key: 'exception.user.not_found' });
    });

    it('connects the socket again with the new session', async () => {
      vi.mocked(socketService.connect).mockClear();

      await sessionExpiredListener();

      expect(socketService.disconnect).toHaveBeenCalledTimes(1);
      expect(socketService.connect).toHaveBeenCalledTimes(1);
    });

    // UI-32
    it('says the server is unreachable after the expiry when it cannot register the new user', async () => {
      vi.mocked(userApi.register).mockRejectedValueOnce(new ServerUnreachableError());

      await sessionExpiredListener();
      SessionSystem.dismissNotice();

      expect(SessionSystem.notice.value).toEqual({ key: 'exception.server_unreachable' });
    });

    it('treats a refused connection with no session as an expired session', async () => {
      vi.mocked(userApi.findAccount).mockResolvedValueOnce(undefined);

      await socketErrorListener();

      expect(StoreSystem.getUser()).toBe(newUser);
    });

    it('does nothing about a refused connection when the session still exists', async () => {
      vi.mocked(userApi.findAccount).mockResolvedValueOnce(registeredUser);

      await socketErrorListener();

      expect(userApi.register).not.toHaveBeenCalled();
    });

    it('does nothing about a refused connection while the server is down', async () => {
      vi.mocked(userApi.findAccount).mockRejectedValueOnce(new ServerUnreachableError());

      await socketErrorListener();

      expect(userApi.register).not.toHaveBeenCalled();
    });
  });

  // UI-10
  describe('game not found', () => {
    beforeEach(async () => {
      await SessionSystem.start();
      SessionSystem.dismissNotice();
      statusListener('connecting');
    });

    it('goes to the main menu and says why when the user has no party', () => {
      gameLoadingListener(activeGame);
      syncedListener();

      SessionSystem.abandonGame('exception.game.not_found');

      expect(SessionSystem.userState.value).toBe('IDLE');
      expect(SessionSystem.notice.value).toEqual({ key: 'exception.game.not_found' });
    });

    it('goes back to the party without a notice when the user has one', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      syncedListener();

      SessionSystem.abandonGame('exception.game.not_found');

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
      expect(SessionSystem.notice.value).toBeUndefined();
    });
  });

  // UI-17
  describe('party list', () => {
    beforeEach(() => {
      SessionSystem.closePartyList();
    });

    it('opens from the main menu', () => {
      SessionSystem.openPartyList();

      expect(SessionSystem.partyListOpen.value).toBe(true);
    });

    it('closes with its button', () => {
      SessionSystem.openPartyList();

      SessionSystem.closePartyList();

      expect(SessionSystem.partyListOpen.value).toBe(false);
    });

    it('closes when the user enters a party', () => {
      SessionSystem.leaveParty();
      SessionSystem.openPartyList();

      SessionSystem.enterParty(createParty());

      expect(SessionSystem.partyListOpen.value).toBe(false);
    });

    it('stays open while the user has no party', () => {
      SessionSystem.leaveParty();
      SessionSystem.openPartyList();

      SessionSystem.leaveParty();

      expect(SessionSystem.partyListOpen.value).toBe(true);
    });
  });

  // UI-32
  describe('notices', () => {
    it('opens the oldest one first', () => {
      SessionSystem.showNotice('ui.notice.kicked');
      SessionSystem.showNotice('ui.notice.game_cancelled');

      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.kicked' });
    });

    it('opens the next one when the open one is dismissed', () => {
      SessionSystem.showNotice('ui.notice.kicked');
      SessionSystem.showNotice('ui.notice.game_cancelled');

      SessionSystem.dismissNotice();

      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.game_cancelled' });
    });

    it('has none open after the last one is dismissed', () => {
      SessionSystem.showNotice('ui.notice.kicked');

      SessionSystem.dismissNotice();

      expect(SessionSystem.notice.value).toBeUndefined();
    });
  });

  // LOAD-4
  describe('cancelled loading', () => {
    beforeEach(async () => {
      await SessionSystem.start();
      statusListener('connecting');
      partyListener(createParty());
      gameLoadingListener(activeGame);
      syncedListener();
    });

    it('goes back to the party and explains it', () => {
      gameListeners.get('GAME_CANCELLED')!(gameEvent);

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.game_cancelled' });
    });

    it('can be dismissed', () => {
      gameListeners.get('GAME_CANCELLED')!(gameEvent);

      SessionSystem.dismissNotice();

      expect(SessionSystem.notice.value).toBeUndefined();
    });

    it('keeps the notice through a reconnection', () => {
      gameListeners.get('GAME_CANCELLED')!(gameEvent);

      statusListener('reconnecting');

      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.game_cancelled' });
    });

    it('does not explain a cancellation when the user has no game loading', () => {
      SessionSystem.dismissNotice();
      gameListeners.get('GAME_START')!(gameEvent);

      gameListeners.get('GAME_CANCELLED')!(gameEvent);

      expect(SessionSystem.notice.value).toBeUndefined();
    });
  });

  // UI-9
  describe('connection notice', () => {
    beforeEach(async () => {
      await SessionSystem.start();
    });

    it('covers the screens while the socket connects', () => {
      statusListener('connecting');

      expect(SessionSystem.connectionNoticeKey.value).toBe('ui.connection.connecting');
    });

    it('covers the screens while the socket is connected but the state is not synced', () => {
      statusListener('connecting');
      statusListener('connected');

      expect(SessionSystem.connectionNoticeKey.value).toBe('ui.connection.connecting');
    });

    it('says it is reconnecting after the connection is lost', () => {
      statusListener('reconnecting');

      expect(SessionSystem.connectionNoticeKey.value).toBe('ui.connection.reconnecting');
    });

    it('says it is reconnecting while the client retries after a failure', () => {
      statusListener('error');

      expect(SessionSystem.connectionNoticeKey.value).toBe('ui.connection.reconnecting');
    });

    it('disappears when the connection is back and the state is synced', () => {
      statusListener('connecting');
      statusListener('connected');
      syncedListener();

      expect(SessionSystem.connectionNoticeKey.value).toBeUndefined();
    });

    it('comes back when the connection is lost after the sync', () => {
      statusListener('connecting');
      statusListener('connected');
      syncedListener();

      statusListener('reconnecting');

      expect(SessionSystem.connectionNoticeKey.value).toBe('ui.connection.reconnecting');
    });
  });

  describe('start', () => {
    // USER-6
    it('stores the existing user', async () => {
      await SessionSystem.start();

      expect(StoreSystem.getUser()).toBe(registeredUser);
    });

    // USER-6
    it('registers a new user when the user is not found', async () => {
      const newUser = new User('usr-2', 'Two');
      vi.mocked(userApi.findAccount).mockResolvedValueOnce(undefined);
      vi.mocked(userApi.register).mockResolvedValueOnce(newUser);

      await SessionSystem.start();

      expect(StoreSystem.getUser()).toBe(newUser);
    });

    it('rethrows a failure without registering', async () => {
      vi.mocked(userApi.findAccount).mockRejectedValueOnce(new Error('exception.request.malformed'));

      await expect(SessionSystem.start()).rejects.toThrow('exception.request.malformed');
      expect(userApi.register).not.toHaveBeenCalled();
    });

    // CON-1
    it('connects the socket', async () => {
      await SessionSystem.start();

      expect(socketService.connect).toHaveBeenCalledTimes(1);
    });

    // CON-10
    it('binds the game state to the events', async () => {
      await SessionSystem.start();

      expect(gameStateApi.bind).toHaveBeenCalledTimes(1);
    });

    // UI-24
    it('shows the main menu with a notice to reload when the server is unreachable', async () => {
      vi.mocked(userApi.findAccount).mockRejectedValueOnce(new ServerUnreachableError());

      await SessionSystem.start();

      expect(SessionSystem.screen.value).toBe('MAIN_MENU');
      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.server_unreachable_at_startup' });
      expect(socketService.connect).not.toHaveBeenCalled();
    });

    it('does not connect the socket when the user cannot be loaded', async () => {
      vi.mocked(userApi.findAccount).mockRejectedValueOnce(new Error('Unexpected response status 500'));

      await expect(SessionSystem.start()).rejects.toThrow();
      expect(socketService.connect).not.toHaveBeenCalled();
    });
  });

  // CON-23
  describe('state on connection', () => {
    beforeEach(async () => {
      await SessionSystem.start();
      statusListener('connecting');
    });

    it('goes idle when only user:synced arrives', () => {
      syncedListener();

      expect(SessionSystem.userState.value).toBe('IDLE');
    });

    it('goes to the party when party:info arrives before user:synced', () => {
      partyListener(createParty());
      syncedListener();

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    it('stores the party received', () => {
      const party = createParty();

      partyListener(party);

      expect(SessionSystem.party.value).toBe(party);
    });

    // LOAD-6
    it('keeps the game announced by GAME_SYNC', () => {
      gameSyncListener(activeGame);

      expect(SessionSystem.activeGame.value).toBe(activeGame);
    });

    it('goes to the game in progress when GAME_SYNC arrives first', () => {
      gameSyncListener(activeGame);
      partyListener(createParty());
      syncedListener();

      expect(SessionSystem.userState.value).toBe('GAME_IN_PROGRESS');
    });

    it('goes to the loading game when GAME_LOADING arrives first', () => {
      gameLoadingListener(activeGame);
      partyListener(createParty());
      syncedListener();

      expect(SessionSystem.userState.value).toBe('GAME_LOADING');
    });

    it('keeps the sync when the socket reports connected after user:synced', () => {
      syncedListener();

      statusListener('connected');

      expect(SessionSystem.screen.value).toBe('MAIN_MENU');
    });

    it('forgets the previous game when the socket connects again', () => {
      gameLoadingListener(activeGame);

      statusListener('connecting');

      expect(SessionSystem.activeGame.value).toBeUndefined();
    });

    it('forgets the previous party when the socket connects again', () => {
      partyListener(createParty());

      statusListener('connecting');

      expect(SessionSystem.party.value).toBeUndefined();
    });

    // UI-17
    it('has no screen before user:synced', () => {
      statusListener('connecting');

      expect(SessionSystem.screen.value).toBeUndefined();
    });

    // UI-17
    it('shows the main menu when only user:synced arrives', () => {
      syncedListener();

      expect(SessionSystem.screen.value).toBe('MAIN_MENU');
    });

    // UI-17
    it('shows the party when party:info arrives before user:synced', () => {
      partyListener(createParty());
      syncedListener();

      expect(SessionSystem.screen.value).toBe('PARTY');
    });

    // UI-17
    it('shows the game when GAME_LOADING arrives before user:synced', () => {
      gameLoadingListener(activeGame);
      partyListener(createParty());
      syncedListener();

      expect(SessionSystem.screen.value).toBe('GAME');
    });

    it('hides the screen again when the socket connects again', () => {
      syncedListener();

      statusListener('connecting');

      expect(SessionSystem.screen.value).toBeUndefined();
    });
  });

  // UI-17
  describe('state after the sync', () => {
    beforeEach(async () => {
      await SessionSystem.start();
      statusListener('connecting');
      syncedListener();
    });

    it('goes to the party when party:info arrives from the main menu', () => {
      partyListener(createParty());

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    it('goes to loading when GAME_LOADING arrives in the party', () => {
      partyListener(createParty());

      gameLoadingListener(activeGame);

      expect(SessionSystem.userState.value).toBe('GAME_LOADING');
    });

    it('goes to the game when GAME_START arrives while loading', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);

      gameListeners.get('GAME_START')!(gameEvent);

      expect(SessionSystem.userState.value).toBe('GAME_IN_PROGRESS');
    });

    it('goes back to the party when GAME_CANCELLED arrives while loading', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);

      gameListeners.get('GAME_CANCELLED')!(gameEvent);

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    it('keeps the loading state when party:info arrives', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);

      partyListener(createParty());

      expect(SessionSystem.userState.value).toBe('GAME_LOADING');
    });

    // LOAD-2
    it('keeps the game announced by GAME_LOADING', () => {
      partyListener(createParty());

      gameLoadingListener(activeGame);

      expect(SessionSystem.activeGame.value).toBe(activeGame);
    });

    // UI-12
    it('abandoning the game while loading goes back to the party', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);

      SessionSystem.abandonGame();

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    // UI-12
    it('abandoning the game without a party goes to the main menu', () => {
      gameLoadingListener(activeGame);

      SessionSystem.abandonGame();

      expect(SessionSystem.userState.value).toBe('IDLE');
    });

    // SPEC-3
    it('goes to the main menu and forgets the party when the spectator leaves the game', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);

      SessionSystem.leaveGame();

      expect([SessionSystem.userState.value, SessionSystem.party.value]).toEqual(['IDLE', undefined]);
    });

    // SPEC-3, UI-17
    it('drops the game state when the spectator leaves the game', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      StoreSystem.applyGame(createSnapshot());

      SessionSystem.leaveGame();

      expect(() => StoreSystem.getPlayer()).toThrowError('Game not initialized');
    });

    // UI-17
    it('drops the game state when the game is abandoned', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      StoreSystem.applyGame(createSnapshot());

      SessionSystem.abandonGame();

      expect(() => StoreSystem.getPlayer()).toThrowError('Game not initialized');
    });

    // CON-12
    it('stops following the events of the game when it is abandoned', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      vi.mocked(gameStateApi.reset).mockClear();

      SessionSystem.abandonGame();

      expect(gameStateApi.reset).toHaveBeenCalledTimes(1);
    });

    // WIN-5
    it('goes back to the party when party:info unlocks it during the game', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);

      partyListener(createLockedParty(false));

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    // WIN-5
    it('stays in the game when party:info arrives with the party locked', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);

      partyListener(createLockedParty(true));

      expect(SessionSystem.userState.value).toBe('GAME_IN_PROGRESS');
    });

    // WIN-5, UI-17
    it('drops the game state when party:info unlocks the party', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);
      StoreSystem.applyGame(createSnapshot());

      partyListener(createLockedParty(false));

      expect(() => StoreSystem.getPlayer()).toThrowError('Game not initialized');
    });

    // UI-17
    it('keeps the game state when the game starts', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      StoreSystem.applyGame(createSnapshot());

      gameListeners.get('GAME_START')!(gameEvent);

      expect(StoreSystem.getPlayer().code).toBe('usr-1');
    });

    // CON-23, UI-17
    it('drops the game state when the socket connects again and the game is gone', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);
      StoreSystem.applyGame(createSnapshot());

      statusListener('reconnecting');
      partyListener(createParty());
      syncedListener();

      expect(() => StoreSystem.getPlayer()).toThrowError('Game not initialized');
    });

    // CON-11
    it('keeps the game state when the socket connects again and the game continues', () => {
      partyListener(createParty());
      gameLoadingListener(activeGame);
      gameListeners.get('GAME_START')!(gameEvent);
      StoreSystem.applyGame(createSnapshot());

      statusListener('reconnecting');
      gameSyncListener(activeGame);
      syncedListener();

      expect(StoreSystem.getPlayer().code).toBe('usr-1');
    });

    it('abandoning the game outside of a game changes nothing', () => {
      partyListener(createParty());

      SessionSystem.abandonGame();

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });

    it('goes to the party when the server confirms entering it', () => {
      const party = createParty();

      SessionSystem.enterParty(party);

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
      expect(SessionSystem.party.value).toBe(party);
    });

    it('goes back to the main menu when leaving the party', () => {
      SessionSystem.enterParty(createParty());

      SessionSystem.leaveParty();

      expect(SessionSystem.userState.value).toBe('IDLE');
      expect(SessionSystem.party.value).toBeUndefined();
    });

    // PARTY-12
    it('goes back to the main menu when party:info no longer lists the user', () => {
      SessionSystem.enterParty(createParty());

      partyListener(createParty([new User('usr-9', 'Nine')]));

      expect(SessionSystem.userState.value).toBe('IDLE');
    });

    // PARTY-12, UI-32
    it('says the user was kicked when party:info no longer lists them', () => {
      SessionSystem.enterParty(createParty());

      partyListener(createParty([new User('usr-9', 'Nine')]));

      expect(SessionSystem.notice.value).toEqual({ key: 'ui.notice.kicked' });
    });

    // PARTY-12
    it('does not say it after the user left by themselves', () => {
      SessionSystem.enterParty(createParty());
      SessionSystem.leaveParty();

      partyListener(createParty([new User('usr-9', 'Nine')]));

      expect(SessionSystem.notice.value).toBeUndefined();
    });

    it('ignores GAME_START outside loading', () => {
      gameListeners.get('GAME_START')!(gameEvent);

      expect(SessionSystem.userState.value).toBe('IDLE');
    });
  });

  describe('state on connection', () => {
    beforeEach(async () => {
      await SessionSystem.start();
      statusListener('connecting');
    });

    it('keeps the state when user:synced repeats without a new connection', () => {
      partyListener(createParty());
      syncedListener();

      syncedListener();

      expect(SessionSystem.userState.value).toBe('IN_PARTY');
    });
  });
});

import type User from '@/domain/User';
import type { Screen, UserState } from '@/domain/User';
import type { ActiveGame } from '@/domain/ActiveGame';
import type { ConnectionStatus } from '@/api/models/ConnectionStatus';
import type Party from '@/domain/Party';
import { computed, shallowRef } from 'vue';
import { gameEventApi, gameStateApi, socketService, userApi, userEventApi } from '@/api';
import { ApiException, EXCEPTION_KEYS, ServerUnreachableError } from '@/api/models/ApiException';
import StoreSystem from '@/core/StoreSystem';

const currentParty = shallowRef<Party | undefined>();
const currentUserState = shallowRef<UserState>('IDLE');
const currentActiveGame = shallowRef<ActiveGame | undefined>();
const currentUser = shallowRef<User | undefined>();
const currentPartyListOpen = shallowRef(false);
const currentNotices = shallowRef<readonly Notice[]>([]);

/** Read-only views for Vue components; computed does not wrap the value in a proxy. */
const party = computed(() => currentParty.value);
const userState = computed(() => currentUserState.value);
const activeGame = computed(() => currentActiveGame.value);
/** Whether the party list is shown instead of the main menu (UI-17). */
const partyListOpen = computed(() => currentPartyListOpen.value);

/** The local user, which Vue components can follow (USER-3). */
const user = computed(() => currentUser.value);

/** The notice that is open: the oldest one that was not dismissed (UI-32). */
const notice = computed(() => currentNotices.value[0]);

/** A message for the user about something that happened outside their screen, such as a cancelled loading (UI-10, LOAD-4).
 * It is not game state and no reconnection clears it. */
type Notice = { key: string };

/** Only one notice is open at a time: one that comes while another is open waits, and opens when the open one is dismissed, in the
 * order they came (UI-32). */
const showNotice = (key: string) => {
  currentNotices.value = [...currentNotices.value, { key }];
}

const dismissNotice = () => {
  currentNotices.value = currentNotices.value.slice(1);
}

const GAME_USER_STATES: readonly UserState[] = ['GAME_LOADING', 'GAME_IN_PROGRESS'];

const SCREEN_BY_USER_STATE: Record<UserState, Screen> = {
  IDLE: 'MAIN_MENU',
  IN_PARTY: 'PARTY',
  GAME_LOADING: 'GAME',
  GAME_IN_PROGRESS: 'GAME'
};

let recoveringSession = false;
let checkingSession = false;

const isSynced = shallowRef(false);
const isUserSynced = computed(() => isSynced.value);

/** The state of the socket, unknown until it is bound at startup. */
const currentConnection = shallowRef<ConnectionStatus | undefined>();

const CONNECTION_NOTICE_KEY_BY_STATUS: Record<ConnectionStatus, string> = {
  connecting: 'ui.connection.connecting',
  connected: 'ui.connection.connecting',
  reconnecting: 'ui.connection.reconnecting',
  disconnected: 'ui.connection.reconnecting',
  error: 'ui.connection.reconnecting'
};

/** The text of the notice that covers every screen while the socket is not usable, or undefined when it is (UI-9). A connected
 * socket still needs the sync to finish (CON-23). */
const connectionNoticeKey = computed(() => {
  const status = currentConnection.value;
  if (status === undefined || (status === 'connected' && isSynced.value)) {
    return undefined;
  }

  return CONNECTION_NOTICE_KEY_BY_STATUS[status];
});

/** The screen to show, or undefined while waiting for user:synced (UI-17). */
const screen = computed(() => (isSynced.value ? SCREEN_BY_USER_STATE[currentUserState.value] : undefined));

/** The state being built from the events sent when a socket is bound, or null outside that window (CON-23). */
let syncingState: UserState | null = null;

/** The game state is kept while the user has a game, and dropped when they no longer do (UI-17). */
const setUserState = (state: UserState) => {
  currentUserState.value = state;
  currentPartyListOpen.value = currentPartyListOpen.value && state === 'IDLE';
  if (!GAME_USER_STATES.includes(state)) {
    StoreSystem.clearGame();
    gameStateApi.reset();
  }
}

const beginSync = () => {
  isSynced.value = false;
  syncingState = 'IDLE';
  currentParty.value = undefined;
  currentActiveGame.value = undefined;
}

const finishSync = () => {
  if (syncingState === null) return;

  setUserState(syncingState);
  syncingState = null;
  isSynced.value = true;
}

/** After the sync, the state follows the events that reach the user (UI-17). */
const followLiveState = (state: UserState, from: readonly UserState[]): boolean => {
  const applies = syncingState === null && from.includes(currentUserState.value);
  if (applies) setUserState(state);
  return applies;
}

const isMember = (candidate: Party) => {
  return candidate.users.some((member) => 
    member.code === StoreSystem.getUser().code);
}

/** The server confirmed the user is in the party, through the response to creating or joining it. */
const enterParty = (confirmed: Party) => {
  currentParty.value = confirmed;
  followLiveState('IN_PARTY', ['IDLE']);
}

let isLeaderIntroRequested = false;

/** The client confirmed `/ready` from the page that will show the board, so the leaders are placed with an animation (VIEW-12). */
const requestLeaderIntro = () => {
  isLeaderIntroRequested = true;
}

/** A new load starts with no intro asked for. */
const cancelLeaderIntro = () => {
  isLeaderIntroRequested = false;
}

/** Whether the board being shown plays the intro, which only the first board after the confirmation does (VIEW-12). */
const takeLeaderIntro = (): boolean => {
  const isRequested = isLeaderIntroRequested;
  isLeaderIntroRequested = false;
  return isRequested;
}

/** The user cannot continue the game, so they go back to the party, or to the main menu if they have none (UI-12). Without a
 * party they are told why (UI-10). */
const abandonGame = (reasonKey?: string) => {
  let state: UserState = 'IDLE';
  if (currentParty.value) {
    state = 'IN_PARTY';
  } else if (reasonKey) {
    showNotice(reasonKey);
  }

  followLiveState(state, ['GAME_LOADING', 'GAME_IN_PROGRESS']);
};

const openPartyList = () => {
  currentPartyListOpen.value = true;
}

const closePartyList = () => {
  currentPartyListOpen.value = false;
}

/** The user of this session, kept for the game and for the screens (CON-24). */
const setLocalUser = (account: User) => {
  StoreSystem.setUser(account);
  currentUser.value = account;
}

/** The server no longer knows the session: the user starts again as a new one and is told (USER-8, UI-10, USER-5). */
const sessionExpired = async (): Promise<void> => {
  if (recoveringSession) {
    return;
  }

  recoveringSession = true;
  currentParty.value = undefined;
  currentActiveGame.value = undefined;
  setUserState('IDLE');
  showNotice(EXCEPTION_KEYS.USER_NOT_FOUND);

  try {
    setLocalUser(await userApi.register());
    bindOnce();
    socketService.disconnect();
    socketService.connect();
  } catch (error) {
    showNotice(error instanceof ApiException ? error.key : EXCEPTION_KEYS.UNEXPECTED);
  } finally {
    recoveringSession = false;
  }
};

/** A refused connection can mean an expired session or a server that is down; only the first needs anything (UI-10). */
const checkSession = async (): Promise<void> => {
  if (recoveringSession || checkingSession) {
    return;
  }

  checkingSession = true;
  try {
    if (!(await userApi.findAccount())) {
      await sessionExpired();
    }
  } catch {
    // The server is down or failed: the client keeps retrying the connection (UI-9)
  } finally {
    checkingSession = false;
  }
};

/** The user left the game as a spectator, which also took them out of the party (SPEC-3). */
const leaveGame = () => {
  currentParty.value = undefined;
  currentActiveGame.value = undefined;
  followLiveState('IDLE', ['GAME_LOADING', 'GAME_IN_PROGRESS']);
}

/** The user is no longer in a party: they left it, or the server says they were kicked (PARTY-12). */
const leaveParty = (): boolean => {
  currentParty.value = undefined;
  return followLiveState('IDLE', ['IN_PARTY']);
}

let listenersBound = false;

const bindListeners = () => {
  listenersBound = true;
  userApi.onSessionExpired(sessionExpired);
  socketService.onError(checkSession);

  // The server sends the state before the connect ack, so the sync must start before the socket reports connected.
  socketService.onStatusChange((status) => {
    currentConnection.value = status;
    if (status === 'connecting' || status === 'reconnecting') beginSync();
  });

  gameEventApi.onGameSync((game) => {
    currentActiveGame.value = game;
    if (syncingState !== null) syncingState = 'GAME_IN_PROGRESS';
  });

  gameEventApi.onGameLoading((game) => {
    currentActiveGame.value = game;
    if (syncingState !== null) syncingState = 'GAME_LOADING';
    else followLiveState('GAME_LOADING', ['IN_PARTY']);
  });

  gameEventApi.onGameApiEvent('GAME_START', () => followLiveState('GAME_IN_PROGRESS', ['GAME_LOADING']));
  gameEventApi.onGameApiEvent('GAME_CANCELLED', () => {
    if (followLiveState('IN_PARTY', ['GAME_LOADING'])) {
      showNotice('ui.notice.game_cancelled');
    }
  });

  userEventApi.onPartyInfo((receivedParty) => {
    if (syncingState === null && !isMember(receivedParty)) {
      if (leaveParty()) {
        showNotice('ui.notice.kicked');
      }
      return;
    }

    currentParty.value = receivedParty;
    if (syncingState === 'IDLE') {
      syncingState = 'IN_PARTY';
    } else {
      const from: UserState[] = receivedParty.isLocked
        ? ['IDLE']
        : ['IDLE', 'GAME_IN_PROGRESS'];

      followLiveState('IN_PARTY', from);
    }
  });

  userEventApi.onUserSynced(finishSync);
}

/** Binds the events of the socket and of the game state, once however the session starts (CON-10). */
const bindOnce = () => {
  if (!listenersBound) {
    bindListeners();
    gameStateApi.bind();
  }
}

/** Without a server there is no user and no socket: the main menu is shown with a notice to reload the page (UI-24). */
const startOffline = () => {
  showNotice('ui.notice.server_unreachable_at_startup');
  setUserState('IDLE');
  isSynced.value = true;
}

const start = async (): Promise<void> => {
  let account: User | undefined;
  try {
    account = await userApi.findAccount();
    if (!account) account = await userApi.register();
  } catch (error) {
    if (!(error instanceof ServerUnreachableError)) throw error;

    userApi.onSessionExpired(sessionExpired);
    startOffline();
    return;
  }

  setLocalUser(account);

  bindListeners();
  gameStateApi.bind();
  socketService.connect();
}

const SessionSystem = {
  party,
  user,
  setLocalUser,
  partyListOpen,
  openPartyList,
  closePartyList,
  userState,
  activeGame,
  isSynced: isUserSynced,
  connectionNoticeKey,
  notice,
  showNotice,
  dismissNotice,
  screen,
  enterParty,
  leaveParty,
  leaveGame,
  abandonGame,
  requestLeaderIntro,
  cancelLeaderIntro,
  takeLeaderIntro,
  start
}

export default SessionSystem;
